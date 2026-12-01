#!/usr/bin/env python3
"""Verify every `Token.member` reference actually exists.

Why this exists
---------------
`check_sources.py` verifies that *imports* resolve. `check_calls.py` verifies
that *function calls* match their declarations. Neither looks at object members,
so this class of error passes every check in the repo and then fails the build:

    Spacing.mdMinus      -> does not exist in `object Spacing`
    KadeText.chip        -> does not exist in `object KadeText`

That is exactly what shipped to `main` and broke CI. The tokenizer had rewritten
call sites to names from its own mapping table, and the mapping table had drifted
ahead of `Dimens.kt`: two sources of truth for the spacing scale, and only one
of them was compiled.

This closes that gap by treating `theme/` as the single source of truth and
checking every reference against it.

Usage:
    python3 tools/check_tokens.py          # exit 1 if anything is unresolved
"""

import collections
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
THEME = os.path.join(ROOT, "app/src/main/java/com/example/ui/theme")
SRC = os.path.join(ROOT, "app/src/main/java")

# object name -> file declaring it
OBJECTS = {
    "Spacing": "Dimens.kt",
    "Shapes": "Dimens.kt",
    "Sizes": "Dimens.kt",
    "Screen": "Dimens.kt",
    "Elevation": "Dimens.kt",
    "KadeText": "Type.kt",
}


def declared(path, obj):
    """Names of the `val`s inside `object <obj>`.

    Deliberately brace-aware rather than a regex to the first `}`: a KDoc comment
    or a nested expression can close a brace early, and silently truncating the
    member list is how a checker ends up reporting false passes.
    """
    src = open(path, encoding="utf-8").read()
    m = re.search(rf"^\s*object\s+{obj}\b[^{{]*\{{", src, re.M)
    if not m:
        return set()
    i, depth = m.end(), 1
    while i < len(src) and depth:
        if src[i] == "{":
            depth += 1
        elif src[i] == "}":
            depth -= 1
        i += 1
    body = src[m.end():i - 1]
    return set(re.findall(r"^\s*val\s+(\w+)\s*[:=]", body, re.M))


def main():
    members = {}
    problems = []
    for obj, fname in OBJECTS.items():
        path = os.path.join(THEME, fname)
        if not os.path.exists(path):
            problems.append(f"{fname}: missing (declares `object {obj}`)")
            continue
        members[obj] = declared(path, obj)
        if not members[obj]:
            problems.append(f"{fname}: `object {obj}` declares no `val`s")

    refs = collections.defaultdict(set)
    files = 0
    for dirpath, _, names in os.walk(SRC):
        for name in names:
            if not name.endswith(".kt"):
                continue
            files += 1
            path = os.path.join(dirpath, name)
            src = open(path, encoding="utf-8").read()
            for m in re.finditer(
                r"\b(" + "|".join(OBJECTS) + r")\.(\w+)", src
            ):
                obj, member = m.group(1), m.group(2)
                if obj in members and member not in members[obj]:
                    line = src[:m.start()].count("\n") + 1
                    refs[f"{obj}.{member}"].add(f"{os.path.relpath(path, ROOT)}:{line}")

    if refs:
        print(f"{len(refs)} unresolved token reference(s):")
        for ref, sites in sorted(refs.items()):
            where = sorted(sites)
            shown = ", ".join(where[:3]) + (f" (+{len(where)-3} more)" if len(where) > 3 else "")
            print(f"  {ref:<26} {shown}")
        problems.extend(refs.keys())

    print(f"\nchecked {files} file(s), {len(problems)} problem(s)")
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
