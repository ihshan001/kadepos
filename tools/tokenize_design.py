#!/usr/bin/env python3
"""
Rewrites hardcoded type and shape literals onto the design tokens.

The app is supposed to have one shared look. A `fontSize = 13.sp` on a
throwaway screen is how that stops being true: the token layer exists, but
nothing forces anyone through it. This tool is the enforcement, and it runs
before every release.

    python3 tools/tokenize_design.py --check     # report only, exit 1 if any
    python3 tools/tokenize_design.py --write     # rewrite the call sites

What it rewrites
----------------
  fontSize = N.sp (+ a sibling fontWeight = ...)   ->  style = KadeText.x
  RoundedCornerShape(N.dp)                         ->  Shapes.x
  padding / spacedBy / paddingValues literals      ->  Spacing.x

It only touches Text() arguments it can see end to end. A call it cannot
classify is reported, not guessed at: a silently wrong token is worse than an
obvious literal.
"""
import argparse
import collections
import collections as _c
import os
import re
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
THEME_DIR = os.path.join(ROOT, "app/src/main/java/com/example/ui/theme")

# --- the scale ------------------------------------------------------------
# (size, weight) -> token. Must match KadeText in ui/theme/Type.kt.
#
# 11sp and 34sp are here because the copy on screen already needs them; every
# other value is the nearest role, which is what makes the app look like one
# product instead of sixteen.
TYPE = {
    (11, "Bold"): "label",
    (12, "Normal"): "caption",
    (12, "Medium"): "caption",
    (12, "SemiBold"): "captionStrong",
    (12, "Bold"): "badge",
    (12, "ExtraBold"): "badge",
    (13, "Normal"): "rowSubtitle",
    (13, "Medium"): "rowSubtitle",
    (13, "SemiBold"): "rowSubtitleStrong",
    (13, "Bold"): "rowSubtitleStrong",
    (13, "ExtraBold"): "rowSubtitleStrong",
    (14, "Normal"): "body",
    (14, "Medium"): "body",
    (14, "SemiBold"): "productName",
    (14, "Bold"): "buttonSmall",
    (14, "ExtraBold"): "buttonSmall",
    (15, "Normal"): "rowTitle",
    (15, "Medium"): "rowTitle",
    (15, "SemiBold"): "rowTitle",
    (15, "Bold"): "rowTitle",
    (15, "ExtraBold"): "rowTitle",
    (16, "Normal"): "button",
    (16, "Medium"): "button",
    (16, "Bold"): "button",
    (16, "ExtraBold"): "button",
    (17, "Normal"): "section",
    (17, "SemiBold"): "section",
    (17, "Bold"): "section",
    (17, "ExtraBold"): "price",
    (18, "Bold"): "topBar",
    (18, "ExtraBold"): "topBar",
    (18, "Black"): "topBar",
    (19, "Normal"): "topBar",
    (19, "SemiBold"): "topBar",
    (19, "Bold"): "topBar",
    (19, "ExtraBold"): "topBar",
    (20, "Bold"): "shopName",
    (20, "ExtraBold"): "shopName",
    (21, "Bold"): "screenTitle",
    (21, "ExtraBold"): "screenTitle",
    (22, "Bold"): "screenTitle",
    (22, "ExtraBold"): "screenTitle",
    (24, "Bold"): "priceLarge",
    (24, "ExtraBold"): "priceLarge",
    (24, "Black"): "priceLarge",
    (25, "ExtraBold"): "priceLarge",
    (26, "Normal"): "headline",
    (26, "SemiBold"): "headline",
    (26, "Bold"): "headline",
    (26, "ExtraBold"): "headline",
    (28, "Bold"): "money",
    (28, "ExtraBold"): "money",
    (30, "Bold"): "display",
    (30, "ExtraBold"): "display",
    (32, "Bold"): "display",
    (32, "ExtraBold"): "display",
    (34, "Bold"): "display",
    (34, "ExtraBold"): "display",
    (40, "Normal"): "displayLarge",
    (40, "Bold"): "displayLarge",
    (40, "ExtraBold"): "displayLarge",
}

# radius dp -> Shapes member. Values not listed are real outliers and are
# reported rather than rounded into a token they were never meant to be.
RADIUS = {
    4: "hairline", 6: "badge", 8: "tiny", 10: "xs", 12: "chip", 14: "sm",
    16: "input", 18: "md", 20: "panel", 22: "card", 24: "sheet", 26: "lg", 32: "xl",
}

# dp -> Spacing member. 3, 5, 6, 9, 10, 14 and 18 are on here because the app
# already rounds by them; snapping to the nearest neighbour would shift layouts
# for no visible gain. A new value has to come with a token.
SPACING = {
    1: "hairline", 2: "xxs", 3: "xxsPlus", 4: "xs", 5: "xsPlus", 6: "smMinus", 8: "sm",
    7: "smMinusMinus", 9: "smPlus", 10: "mdMinus", 12: "md", 13: "mdPlusMinus",
    14: "mdPlus", 15: "mdPlusPlus", 16: "lg", 18: "lgPlus", 20: "xl",
    24: "xxl", 28: "xxlPlus", 32: "huge",
}

# Only these call shapes are rewritten. `Modifier.padding(10.dp)` could be a
# layout inset rather than a spacing rhythm decision, so bare single-value
# padding is left alone and reported.
PADDING_PATTERNS = [
    # The combined form first, so the single-value patterns below cannot eat
    # half of it and leave `vertical = 10.dp` behind.
    (re.compile(r"padding\(horizontal\s*=\s*(\d+)\.dp\s*,\s*vertical\s*=\s*(\d+)\.dp\)"),
     lambda m: (f"padding(horizontal = Spacing.{SPACING[int(m.group(1))]}, "
                f"vertical = Spacing.{SPACING[int(m.group(2))]})")),
    (re.compile(r"padding\(vertical\s*=\s*(\d+)\.dp\s*,\s*horizontal\s*=\s*(\d+)\.dp\)"),
     lambda m: (f"padding(vertical = Spacing.{SPACING[int(m.group(1))]}, "
                f"horizontal = Spacing.{SPACING[int(m.group(2))]})")),
    (re.compile(r"padding\(horizontal\s*=\s*(\d+)\.dp\)(,?)"),
     lambda m: f"padding(horizontal = Spacing.{SPACING[int(m.group(1))]}){m.group(2)}"),
    (re.compile(r"padding\(vertical\s*=\s*(\d+)\.dp\)(,?)"),
     lambda m: f"padding(vertical = Spacing.{SPACING[int(m.group(1))]}){m.group(2)}"),
    (re.compile(r"padding\(start\s*=\s*(\d+)\.dp\)(,?)"),
     lambda m: f"padding(start = Spacing.{SPACING[int(m.group(1))]}){m.group(2)}"),
    (re.compile(r"padding\(end\s*=\s*(\d+)\.dp\)(,?)"),
     lambda m: f"padding(end = Spacing.{SPACING[int(m.group(1))]}){m.group(2)}"),
    (re.compile(r"spacedBy\((\d+)\.dp\)"), lambda m: f"spacedBy(Spacing.{SPACING[int(m.group(1))]})"),
]

WEIGHTS = ["Thin", "ExtraLight", "Light", "Normal", "Medium", "SemiBold",
           "Bold", "ExtraBold", "Black"]


def kotlin_files():
    out = subprocess.run(["git", "ls-files", "*.kt"], cwd=ROOT,
                         capture_output=True, text=True).stdout
    return [os.path.join(ROOT, f) for f in out.split("\n") if f]


def call_body(text, open_paren):
    """The text between the parentheses of the call whose '(' is at open_paren."""
    depth = 0
    i = open_paren
    while i < len(text):
        c = text[i]
        if c == "(":
            depth += 1
        elif c == ")":
            depth -= 1
            if depth == 0:
                return text[open_paren + 1:i], i
        elif c == '"':
            # skip string literals, including temples inside them
            i += 1
            while i < len(text) and text[i] != '"':
                if text[i] == "\\":
                    i += 1
                i += 1
        i += 1
    return None, None


def split_args(body):
    """Top-level arguments of an argument list, as raw strings."""
    args, depth, current, i = [], 0, [], 0
    while i < len(body):
        c = body[i]
        # A string literal is atomic: commas and brackets inside it mean nothing.
        if c == '"':
            current.append(c)
            i += 1
            while i < len(body):
                ch = body[i]
                current.append(ch)
                if ch == "\\" and i + 1 < len(body):
                    i += 1
                    current.append(body[i])
                elif ch == '"':
                    break
                i += 1
            i += 1
            continue
        if c in "([{":
            depth += 1
        elif c in ")]}":
            depth -= 1
        if c == "," and depth == 0:
            args.append("".join(current))
            current = []
        else:
            current.append(c)
        i += 1
    args.append("".join(current))
    return args


def is_type_arg(arg):
    """True for the `fontSize = ...` / `fontWeight = ...` arguments."""
    stripped = arg.strip()
    return bool(re.match(r"^(fontSize|fontWeight)\s*=", stripped))


def join_args(body, args):
    """Re-join arguments, keeping the call's one-per-line layout."""
    if "\n" not in body:
        return ", ".join(a.strip() for a in args if a.strip())
    # The arguments are indented one level deeper than the closing paren, which
    # is the first thing that appears on its own line in the body.
    closing = re.search(r"\n([ \t]*)$", body)
    close_indent = closing.group(1) if closing else ""
    inner = re.search(r"\n([ \t]*)\S", body)
    arg_indent = inner.group(1) if inner else close_indent + "    "
    out = ["\n"]
    for a in args:
        text = a.strip()
        if text:
            out.append(f"{arg_indent}{text},\n")
    out.append(close_indent)
    return "".join(out)


def nearest_weight(body, pos):
    """The fontWeight governing a fontSize at pos: after it, else before it."""
    after = re.search(r"fontWeight\s*=\s*FontWeight\.(\w+)", body[pos:])
    before = list(re.finditer(r"fontWeight\s*=\s*FontWeight\.(\w+)", body[:pos]))
    if after:
        return after.group(1)
    if before:
        return before[-1].group(1)
    return "Normal"


def migrate_file(path, write):
    src = open(path, encoding="utf-8").read()
    original = src
    report = {}

    # ---- fontSize + sibling fontWeight -> style = KadeText.x -------------
    idx = 0
    while True:
        m = re.compile(r"fontSize\s*=\s*(\d+)\.sp").search(src, idx)
        if not m:
            break
        size = int(m.group(1))
        # find the enclosing call's '(' before this match
        depth = 0
        open_paren = None
        for p in range(m.start(), max(0, m.start() - 4000), -1):
            if src[p] == ")":
                depth += 1
            elif src[p] == "(":
                if depth == 0:
                    open_paren = p
                    break
                depth -= 1
        if open_paren is None:
            idx = m.end()
            report.setdefault("unclassified", []).append(f"{path}: fontSize {size}sp, no enclosing call")
            continue
        head = src[max(0, open_paren - 14):open_paren]
        if "Text" not in head:
            # `style = KadeText.priceLarge.copy(fontSize = 40.sp)` is a bespoke
            # one-off, not a role. Report it; do not silently normalise it into
            # something that was never designed.
            report.setdefault("unclassified", []).append(
                f"{path}: fontSize {size}sp inside a style copy")
            idx = m.end()
            continue
        body, close = call_body(src, open_paren)
        if body is None:
            idx = m.end()
            continue
        rel = m.start() - open_paren - 1
        weight = nearest_weight(body, rel)
        token = TYPE.get((size, weight))
        if token is None:
            report.setdefault("unclassified", []).append(
                f"{path}: {size}sp {weight} has no token")
            idx = m.end()
            continue

        # Rebuild the argument list properly. Appending `style` at the end is
        # the only order that always compiles: Kotlin forbids a positional
        # argument after a named one, so `Text(style = KadeText.x, "Pay")` is
        # an error while `Text("Pay", style = KadeText.x)` is fine.
        args = split_args(body)
        kept = [a for a in args if not is_type_arg(a)]
        kept.append(f"style = KadeText.{token}")
        new_body = join_args(body, kept)
        src = src[: open_paren + 1] + new_body + src[close:]
        report.setdefault("type", collections.Counter())[f"{size}/{weight}->{token}"] += 1
        idx = open_paren + 1 + len(new_body)

    # ---- RoundedCornerShape(N.dp) -> Shapes.x ----------------------------
    def radius_sub(m):
        dp = int(m.group(1))
        token = RADIUS.get(dp)
        if token is None:
            report.setdefault("radius-unmapped", collections.Counter())[dp] += 1
            return m.group(0)
        report.setdefault("radius", collections.Counter())[f"{dp}->{token}"] += 1
        return f"Shapes.{token}"

    src = re.sub(r"RoundedCornerShape\((\d+)\.dp\)", radius_sub, src)

    for pattern, build in PADDING_PATTERNS:
        def spacing_sub(m, build=build):
            dp = int(m.group(1))
            if dp not in SPACING:
                report.setdefault("spacing-unmapped", collections.Counter())[dp] += 1
                return m.group(0)
            report.setdefault("spacing", collections.Counter())[f"{dp}->{SPACING[dp]}"] += 1
            return build(m)

        src = pattern.sub(spacing_sub, src)

    changed = src != original
    if write and changed:
        open(path, "w", encoding="utf-8").write(src)
    return report, changed



# ---------------------------------------------------------------------------
# Typography slots
# ---------------------------------------------------------------------------

TYPE_KT = os.path.join(ROOT, "app/src/main/java/com/example/ui/theme/Type.kt")


def check_typography_slots():
    """Every `Typography(slot = ...)` assignment must be `KadeText.<role>`.

    This is the design system's one silently-failing rule. A `Text()` with no
    `style` does not get a neutral default: Compose resolves it to
    `MaterialTheme.typography.bodyLarge`. So if a slot is built inline —
    `bodyLarge = kadeText(16, ...)` — every unstyled `Text` in the app renders at
    a size nobody chose, and nothing anywhere reports a problem.

    The check is textual on purpose: it needs no compiler, and it fails loudly if
    somebody retypes a slot instead of pointing it at a role.
    """
    src = open(TYPE_KT, encoding="utf-8").read()

    block = re.search(r"val\s+Typography\s*=\s*Typography\s*\((.*?)\n\)", src, re.S)
    if not block:
        return ["Type.kt: could not find `val Typography = Typography(...)`"]

    roles = set(re.findall(r"^\s*val\s+(\w+)\s*=\s*kadeText\(", src, re.M))
    if not roles:
        return ["Type.kt: could not find any `val <role> = kadeText(...)` in KadeText"]

    problems, seen = [], set()
    for slot, value in re.findall(r"(\w+)\s*=\s*([^,\n]+)", block.group(1)):
        if slot in ("defaultFontFamily",):
            continue
        seen.add(slot)
        value = re.sub(r"//.*$", "", value).strip()
        m = re.fullmatch(r"KadeText\.(\w+)", value)
        if not m:
            problems.append(
                f"Type.kt: typography.{slot} = {value!r} is not a KadeText role"
            )
        elif m.group(1) not in roles:
            problems.append(
                f"Type.kt: typography.{slot} names KadeText.{m.group(1)}, which does not exist"
            )

    required = {
        "displayLarge", "displayMedium", "displaySmall",
        "headlineLarge", "headlineMedium", "headlineSmall",
        "titleLarge", "titleMedium", "titleSmall",
        "bodyLarge", "bodyMedium", "bodySmall",
        "labelLarge", "labelMedium", "labelSmall",
    }
    missing = required - seen
    if missing:
        problems.append(f"Type.kt: typography slots not mapped: {sorted(missing)}")
    return problems


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--write", action="store_true")
    ap.add_argument("--check", action="store_true")
    ap.add_argument(
        "--typography", action="store_true",
        help="only verify that every Material typography slot names a KadeText role",
    )
    args = ap.parse_args()
    write = args.write

    totals = collections.defaultdict(collections.Counter)
    problems = []
    if args.typography:
        problems = check_typography_slots()
        if problems:
            print(f"{len(problems)} typography problem(s):")
            for p in problems:
                print(f"  {p}")
            return 1
        print("TYPOGRAPHY: every Material slot names a KadeText role")
        return 0

    changed_files = 0
    for path in kotlin_files():
        if path.startswith(THEME_DIR):
            continue
        report, changed = migrate_file(path, write)
        if changed:
            changed_files += 1
        for k, v in report.items():
            if k in ("unclassified", "already-had-style"):
                problems.extend(v)
            elif isinstance(v, collections.Counter):
                totals[k].update(v)

    print(f"{'REWROTE' if write else 'WOULD REWRITE'}: {changed_files} file(s)")
    for kind in ("type", "radius", "spacing"):
        if totals[kind]:
            print(f"\n{kind}:")
            for k, n in sorted(totals[kind].items()):
                print(f"  {k:<28} x{n}")
    for kind in ("radius-unmapped", "spacing-unmapped"):
        if totals[kind]:
            print(f"\n{kind} (left alone, needs a decision):")
            for k, n in sorted(totals[kind].items()):
                print(f"  {k}dp x{n}")

    if problems:
        print(f"\n{len(problems)} call site(s) the tool will not guess at:")
        for p in problems[:40]:
            print(f"  {p}")
        if len(problems) > 40:
            print(f"  ... and {len(problems) - 40} more")

    if args.typography:
        return 0

    if args.check:
        remaining = totals["type"] or totals["radius"] or totals["radius-unmapped"] or problems
        return 1 if remaining else 0
    return 0


if __name__ == "__main__":
    sys.exit(main())
