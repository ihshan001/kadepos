#!/usr/bin/env python3
"""
Check call sites against declarations, for machines with no Android SDK.

check_sources.py answers "does this file parse, and is every name imported?".
That is not the mistake a large refactor makes. The mistake a large refactor
makes is passing an argument that no longer exists, or leaving a required new
parameter unfilled -- and both are invisible to an import checker while being
fatal to `kotlinc`.

This script builds a parameter table from the repository's own top-level
functions, then checks every call to a function of that name:

  * an unknown named argument              Foo(coloour = 1)
  * too many arguments for the signature   Foo(1, 2) when Foo takes one
  * a required parameter never supplied    Foo(a = 1) when b has no default
  * a trailing lambda with no lambda slot  Foo { } when Foo takes no function type

Answers that cannot be decided are skipped rather than guessed: overloaded
names, calls to functions this repository does not declare (library code), and
calls that pass a spread operator.

    python3 tools/check_calls.py             # whole repository
    python3 tools/check_calls.py app/.../Foo.kt

Requirements: pip install tree-sitter tree-sitter-kotlin
Exit status is 1 when any problem is found.
"""
import sys
from collections import defaultdict

try:
    import tree_sitter_kotlin as tsk
    from tree_sitter import Language, Parser
except ImportError:
    sys.exit("pip install tree-sitter tree-sitter-kotlin")

PARSER = Parser(Language(tsk.language()))


def text(node):
    return node.text.decode()


def walk(node):
    yield node
    for child in node.children:
        yield from walk(child)


def find(node, kind):
    return [n for n in walk(node) if n.type == kind]


def params_of(fn):
    """Parameters of a function_declaration, in order.

    Each entry is (name, has_default, is_lambda, is_vararg). Order matters:
    a trailing lambda binds to the *last* parameter when that parameter is a
    function type, not to the first open slot.
    """
    out = []
    # Direct children only: find() recurses, and a nested local function's
    # parameters would otherwise be attributed to this declaration.
    for fp in [c for c in fn.children if c.type == "function_value_parameters"]:
        # A default value is a sibling of `parameter` inside the parameter
        # list, not a child of it: `parameter(identifier, :, type) = value`.
        last = None
        for p in fp.children:
            if p.type == "parameter":
                ident = [c for c in p.children if c.type == "identifier"]
                if not ident:
                    continue
                body = text(p)
                # Any function type fills a trailing lambda slot, including
                # receiver lambdas (`content: @Composable ColumnScope.() -> Unit`),
                # which the parser nests inside the annotation rather than
                # exposing as a bare function_type child.
                out.append((
                    ident[0].text.decode(),
                    False,
                    "->" in body.split(":", 1)[-1],
                    "vararg" in body,
                ))
                last = len(out) - 1
            elif p.type == "=" and last is not None:
                n, _, lam, va = out[last]
                out[last] = (n, True, lam, va)
    return out


def _has_receiver(fn):
    """True for `fun Type.name(...)`: a receiver precedes the name."""
    name = None
    for c in fn.children:
        if c.type == "identifier":
            name = c
            break
        if c.type == "function_value_parameters":
            return False
    if name is None:
        return False
    return any(c.type in ("user_type", "nullable_type", "generic_type")
               for c in fn.children if c.end_point[1] <= name.start_point[1])


def collect(root, path, table, duplicates):
    for fn in find(root, "function_declaration"):
        ident = None
        for child in fn.children:
            if child.type == "identifier":
                ident = child.text.decode()
                break
            if child.type == "function_value_parameters":
                break
        if not ident:
            continue
        # Extension functions are called on a receiver (`price.money()`), which
        # this script does not model; treating them as free functions would
        # make every `money(x)` in the repository resolve to the wrong target.
        if any(c.type in ("user_type", "nullable_type", "generic_type")
               and c.start_point[1] < fn.child_by_field_name("name").start_point[1]
               if fn.child_by_field_name("name") else False
               for c in fn.children):
            continue
        if _has_receiver(fn):
            continue
        # Only top-level declarations: a member is reached through a receiver,
        # so an unqualified call of the same name is a different function.
        # The declaration itself may sit inside wrappers such as a modifier
        # list, so walk up until a definitively enclosing node is found.
        owner, node = None, fn.parent
        while node is not None:
            if node.type in ("class_body", "function_body", "block",
                             "lambda_literal", "source_file"):
                owner = node.type
                break
            node = node.parent
        if owner != "source_file":
            continue
        if ident in table:
            duplicates.add(ident)
        table[ident] = (params_of(fn), path)


def check_call(node, table, duplicates, path, problems):
    callee = node.children[0]
    if callee.type != "identifier":
        return
    name = text(callee)
    if name not in table or name in duplicates:
        return
    params, _ = table[name]

    # Only this call's own argument list: `find` recurses, and a nested call
    # inside the arguments would otherwise contribute its arguments too.
    args = [c for c in node.children if c.type == "value_arguments"]
    named, positional, spread = [], 0, False
    for va in args:
        for a in va.children:
            if a.type != "value_argument":
                continue
            if "..." in text(a):
                spread = True
            ident = [c for c in a.children if c.type == "identifier"]
            is_named = len(a.children) > 1 and a.children[1].type == "="
            if ident and is_named:
                named.append(ident[0].text.decode())
            else:
                positional += 1

    # A trailing lambda is a child of the call when it sits on the same line,
    # and a following sibling when it starts on a later line:
    #     PageScreen(\n  topBar = {}\n) {\n ... }
    trailing_lambda = any(c.type in ("annotated_lambda", "lambda_literal")
                          for c in node.children)
    if not trailing_lambda and node.parent is not None:
        sibs = node.parent.children
        i = sibs.index(node)
        for nxt in sibs[i + 1:]:
            if nxt.type in ("annotated_lambda", "lambda_literal"):
                trailing_lambda = True
            break

    if spread:
        return
    line = node.start_point[0] + 1

    names = [p[0] for p in params]
    lambda_idx = [i for i, p in enumerate(params) if p[2]]

    for n in named:
        if n not in names:
            problems.append(f"{path}:{line}: `{name}` has no parameter `{n}` "
                            f"(takes {', '.join(names) or 'nothing'})")

    if trailing_lambda and not lambda_idx:
        problems.append(f"{path}:{line}: `{name}` takes no trailing lambda")

    filled = set(named)

    if trailing_lambda and lambda_idx:
        # Kotlin binds a trailing lambda to the last parameter when it is a
        # function type; otherwise to the nearest open function-type slot.
        if lambda_idx[-1] == len(params) - 1:
            slot = lambda_idx[-1]
        else:
            slot = min(lambda_idx, key=lambda i: (names[i] in filled, i))
        filled.add(names[slot])

    free = [p[0] for p in params if p[0] not in filled][:positional]
    filled.update(free)

    supplied = len(named) + positional + (1 if trailing_lambda else 0)
    if supplied > len(params) and not any(p[3] for p in params):
        problems.append(f"{path}:{line}: `{name}` given too many arguments, "
                        f"signature takes {len(params)}")

    missing = [p[0] for p in params
               if p[0] not in filled and not p[1] and not p[3]]
    if missing:
        problems.append(f"{path}:{line}: `{name}` called without required "
                        f"parameter(s) {', '.join(missing)}")


def main(argv):
    if len(argv) > 1:
        files = [f for f in argv[1:] if f.endswith(".kt")]
    else:
        import subprocess
        out = subprocess.run(["git", "ls-files", "*.kt"], capture_output=True, text=True).stdout
        files = [f for f in out.split("\n") if f]

    trees = {}
    for f in files:
        try:
            trees[f] = PARSER.parse(open(f, "rb").read())
        except OSError:
            continue

    table, duplicates = {}, set()
    for f, tree in trees.items():
        collect(tree.root_node, f, table, duplicates)

    problems = []
    for f, tree in trees.items():
        for node in walk(tree.root_node):
            if node.type == "call_expression":
                check_call(node, table, duplicates, f, problems)

    # De-duplicate: the same call can be reached by more than one walk.
    for p in dict.fromkeys(problems):
        print(p)
    print(f"\nchecked {len(files)} file(s), {len(table)} declaration(s), {len(problems)} problem(s)")
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
