#!/usr/bin/env python3
"""Static guard against the Compose patterns that cost frames.

This is NOT a substitute for measuring. It catches the specific mistakes that
have already cost this app frames, so they cannot silently come back.

    ./tools/perf-check.py            # exit 1 if anything is found
"""
import pathlib, re, sys
from tree_sitter import Language, Parser
import tree_sitter_kotlin

ROOT = pathlib.Path("app/src/main/java")
LANG = Language(tree_sitter_kotlin.language())
PARSER = Parser(LANG)
problems = []

def add(path, line, msg):
    problems.append(f"{path}:{line}: {msg}")

def node_text(src, node):
    return src[node.start_byte:node.end_byte].decode("utf8", "replace")


def walk(node):
    yield node
    for c in node.children:
        yield from walk(c)


for f in ROOT.rglob("*.kt"):
    src = f.read_bytes()
    tree = PARSER.parse(src)
    rel = str(f)
    lines = src.decode("utf8", "replace").split("\n")

    # --- collect the byte ranges of every lambda block passed to remember(...)
    remembered = []
    for n in walk(tree.root_node):
        if n.type == "call_expression":
            # `child_by_field_name("function")` is None for a plain call like
            # `remember(...)` — the grammar stores it as the first child. Both
            # shapes have to be handled or every remember is missed.
            fn = n.child_by_field_name("function") or (n.children[0] if n.children else None)
            if fn is not None and node_text(src, fn) == "remember":
                # `remember(a, b) { ... }` parses as a call_expression whose
                # trailing lambda is a SIBLING node, not a child — which is why
                # checking only children found nothing.
                found = False
                for c in n.children:
                    if c.type in ("lambda_literal", "annotated_lambda"):
                        remembered.append((c.start_byte, c.end_byte))
                        found = True
                if not found:
                    parent = n.parent
                    if parent is not None:
                        sibs = list(parent.children)
                        try:
                            idx = sibs.index(n)
                        except ValueError:
                            idx = -1
                        if idx >= 0:
                            for nxt in sibs[idx + 1: idx + 3]:
                                if nxt.type in ("lambda_literal", "annotated_lambda"):
                                    remembered.append((nxt.start_byte, nxt.end_byte))
                                    break
                                if nxt.type not in ("comment",):
                                    break

    def in_remember(byte):
        return any(a <= byte <= b for a, b in remembered)

    # --- only look inside @Composable functions
    composable = []
    for n in walk(tree.root_node):
        if n.type == "function_declaration":
            mods = [c for c in n.children if c.type == "modifiers"]
            head_txt = node_text(src, n)[:200]
            if "@Composable" in head_txt:
                composable.append((n.start_byte, n.end_byte))

    def in_composable(byte):
        return any(a <= byte <= b for a, b in composable)

    for n in walk(tree.root_node):
        if n.type not in ("call_expression", "navigation_expression"):
            continue
        text = node_text(src, n)
        line_no = text and src[:n.start_byte].count(b"\n") + 1

        # 1. collection.filter{} outside remember inside a composable
        if n.type == "call_expression":
            fn = n.child_by_field_name("function")
            if fn is None and n.children:
                fn = n.children[0]  # navigation_expression: products.filter
            if fn is not None and node_text(src, fn).endswith(".filter"):
                recv = node_text(src, fn).rsplit(".filter", 1)[0]
                if recv.split(".")[-1] in {
                    "products", "sales", "items", "entities", "customers",
                    "children", "catalogue", "filtered", "all", "list", "rows",
                    "suppliers", "expenses", "staff", "purchases", "salesList",
                } or recv.split(".")[-1].endswith("List"):
                    if in_composable(n.start_byte) and not in_remember(n.start_byte):
                        add(rel, line_no,
                            f"{recv}.filter{{}} outside remember{{}} — re-runs every recomposition")

        # 2. Material ripple
        if ".clickable(" in text and "Pressable.kt" not in rel:
            add(rel, line_no, "bare .clickable() — use Modifier.pressable() (no ripple)")

        # 3. shadow inside a lazy list
        if ".shadow(" in text:
            window = "\n".join(lines[line_no - 1:line_no + 4])
            if "LazyColumn" in window or "LazyVerticalGrid" in window or "items(" in window:
                add(rel, line_no, "Modifier.shadow() in a scrolling list — use graphicsLayer{}")

if problems:
    print(f"{len(problems)} performance problem(s):\n")
    for p in problems:
        print("  " + p)
    sys.exit(1)
print("perf-check: no known anti-patterns found")
