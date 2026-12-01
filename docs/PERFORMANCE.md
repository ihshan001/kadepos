# Performance — what was fixed and how to prove it

Target: **never below 60fps**, ideally 90.

This document separates what has been *changed*, what has been *proven*, and
what still has to be measured on a device. Those are three different things and
conflating them is how performance work turns into wishful thinking.

---

## Already fixed

### `452ecb3` — the O(n²) per-frame scan
`hasVariantOptions()` did `products.filter{}` **inside every grid card**. On a
650-product catalogue with 6 visible cards that is 3,900 comparisons per frame,
351,000 per second at 90Hz, all inside composition. Replaced with an index built
once per catalogue change. `Modifier.shadow()` removed from the per-card Add
button, and two index-keyed lazy lists keyed by entity id.

### This pass

| Fix | Why it costs frames |
|---|---|
| **`@Immutable` on all 16 Room entities** | Any parameter inferred *unstable* makes its composable non-skippable. Every product/sale row is a parameter of a card; without this the grid re-runs all visible cards on every frame. |
| **Card shadow → `graphicsLayer{}`** (`Surfaces.kt`) | `Modifier.shadow` was invalidating on every recomposition of the call site. Folding it into one `graphicsLayer` block makes shadow a draw-time property: promoted once, never re-measured on scroll. |
| **Cart bar + Scan button → `graphicsLayer{}`** (`AppShell.kt`) | Both float *over* the scrolling grid. As a single cached layer they stop re-rasterising while the grid scrolls underneath. |
| **2 unkeyed `items()` keyed** (`SalesHistoryScreen`) | Index keys defeat item reuse: any change re-composes every visible sibling. |
| **3 `filter{}` hoisted into `remember`** | `SignInScreen` re-filtered the whole staff list on every PIN digit. `SuppliersPurchases` re-filtered purchase history on every keystroke in the sheet. `ProductsScreen` re-scanned the catalogue per keystroke in the editor. |
| **R8 + resource shrinking on release** | The 60/90fps target is measured on release. An unshrunk release pays class-loading and reflective-lookup cost at first paint. |
| **No ripple; scale feedback instead** | A ripple keeps animating for ~400ms after the finger lifts. On a till tapped twenty times a minute that alone reads as "not smooth". |

Net: a grep for `.clickable(` across `app/src/main/java` returns exactly one hit
— the implementation inside `Pressable.kt`. `tools/perf-check.py` enforces it.

---

## How to actually prove 60fps

**None of the above has been measured.** There is no device, emulator, JVM or
Android SDK in the environment where these changes were made. Everything above is
a source change validated by a parser.

Three things are needed, all of which need a machine with a JDK + Android SDK:

### 1. Build release
```bash
./gradlew assembleRelease
```
Debug builds are **not** representative. R8 is off, and Compose's debug tooling
alone is enough to miss 60fps.

### 2. Measure frames
`tools/fps-check.sh` drives `dumpsys gfxinfo` and computes p50/p90/p99 plus the
percentage of frames over 16.67ms:

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
./tools/fps-check.sh com.aistudio.lkpos.wkyvbc 30
```

It prints a PASS/FAIL for both 60fps (p99 ≤ 16.67ms) and 90fps (p90 ≤ 11.11ms),
and the `Number Slow UI thread` count, which is the one that tells you whether the
cost is composition or drawing.

### 3. Perfetto for anything that still misses
```bash
adb shell perfetto -o /data/misc/perfetto-traces/trace -t 10s \
  sched freq idle am wm gfx view binder_driver \
  -c /system/etc/perfetto/.../default.cfg
```
Look for `Choreographer#doFrame` over 16ms, then follow into `Recomposer` if it is
composition, or `RenderThread` if it is drawing.

---

## The known remaining risks

These are the things most likely to still miss 60fps on a low-end device, in
order of likelihood. None of them can be confirmed without a device.

1. **`Surface`/shadow on many cards.** Even via `graphicsLayer`, a shadow on every
   card in a grid is real GPU work. If low-end devices struggle, the design's own
   answer is to use a hairline border instead of a shadow for list rows — the
   reference screenshots use shadows on *panels*, not on every row.

2. **Product images.** Coil decodes off the main thread, but a 2-column grid of
   large decodes can still stall the frame. Check `crossfade(false)` on
   `AsyncImage` — a crossfade on every first paint is a common hidden cost.

3. **`ModalBottomSheet`** is Material and animates on a tween, not the spring in
   `ui/theme/Motion.kt`. It is also a separate window, which costs a frame on
   open. Moving to a custom in-layout sheet solves both.

4. **130+ text fields.** `OutlinedTextField` is comparatively heavy. Not in the
   scroll path, so it affects input latency rather than frame rate.

5. **Room queries on the main thread.** Everything observed through
   `collectAsStateWithLifecycle` is off-thread, but any `.first()` / `getXById`
   called directly from a composable is not. Worth a grep:
   ```bash
   grep -rn "repository\.\(get\|find\)" app/src/main/java/com/example/ui
   ```

## Regression guard

`tools/perf-check.py` parses every Kotlin file with tree-sitter and fails on:

- a collection `.filter{}` inside a `@Composable` that is **not** inside
  `remember{}`
- a bare `.clickable()` (means the Material ripple is back)
- `Modifier.shadow()` inside a lazy list

Run it in CI before the build. It is a parser, not a profiler — it catches the
specific mistakes this app has already made, not new ones.
