# KadePOS Design System

The app's look lives in exactly two packages. A screen that follows these rules
cannot drift from the design, because it has no colours, sizes or radii of its
own to drift with.

```
ui/theme/     ← values: colours, dimensions, type scale, shapes
ui/design/    ← components built from those values
```

Screens in `ui/screens/` **consume** both and define neither.

---

## 1. Rules

| Rule | Why |
|---|---|
| Never write `Color(0x…)` in a screen | One palette, somewhere to change it. The only file with hex values is `theme/Color.kt`. |
| Never write a literal `fontSize = …` | Use `KadeText.*` or `MaterialTheme.typography.*`. The scale has one size per role. |
| Never write `padding(13.dp)` | Use `Spacing.*` for inside a component and `Screen.gutter` for the screen edge. |
| Never write `RoundedCornerShape(17.dp)` | Use `Shapes.*`. |
| Never build a `Scaffold` + `TopAppBar` | Use `PageScreen` + `KadeTopBar`. It supplies the status-bar inset, the background, and Android back handling. |
| Nothing tappable below 48dp | `Sizes.minTouchTarget`. Enforced by review, not by the compiler. |
| Nothing below 12sp | The floor of the type scale. |

---

## 2. Colour

`theme/Color.kt` defines the tokens; `KadeColors` packages them as a value and
`LocalKadeColors.current` reads the active set. Components should prefer
`LocalKadeColors.current.x` so they follow the theme; screens that already
import a constant are fine.

### The palette — "Kade Blue"

| Token | Value | Used for |
|---|---|---|
| `BrandPrimary` | `#0464FA` | Primary actions, prices, selection, links |
| `BrandPrimaryDark` | `#0450C0` | Pressed states, text on tinted surfaces |
| `BrandSurface` | `#EEF4FF` | Selected rows, tinted chips, filled backgrounds |
| `BrandGradientStart` → `BrandGradientEnd` | `#0264F9` → `#0B86FC` | Every primary button, the cart bar, the raised Scan disc |
| `LightBackground` | `#F3F7FE` | The app canvas |
| `LightSurface` | `#FFFFFF` | Cards and sheets |
| `LightSurfaceVariant` | `#EEF3FC` | Inset wells, steppers, unselected segments |
| `LightBorder` | `#E4EBF6` | Hairlines and outlines |
| `TextPrimary` | `#0E1726` | Names, headings, figures |
| `TextSecondary` | `#56637A` | Supporting copy, units |
| `TextMuted` | `#62708A` | Timestamps, helper text |
| `StatusGreen` | `#04795A` | In stock, paid, success |
| `StatusAmber` | `#A85B05` | Running low, credit, caution |
| `StatusRed` | `#C32218` | Out of stock, destructive, errors |
| `OnlineGreen` | `#04BA88` | The "Online" dot (a shape, never text) |
| `FavouriteRed` | `#FF3B5C` | A filled favourite heart |

### Product tiles

Photographs are usually shot on white, so each product sits on a pale wash:

`TileBlue · TileGreen · TileYellow · TileRose · TileLilac · TilePeach · TileMint · TilePink`

`tileColorFor(product.id)` picks one deterministically, so a card is the same
colour on every launch, and a shop with no photos still gets a grid with rhythm.

### Contrast (measured, WCAG 2.1)

| Pair | Ratio | Grade |
|---|---|---|
| `TextPrimary` on white | 17.96:1 | AAA |
| `TextSecondary` on white | 6.07:1 | AA |
| `TextMuted` on white | 5.00:1 | AA |
| `TextMuted` on `LightBackground` | 4.65:1 | AA |
| `BrandPrimary` on white | 5.30:1 | AA |
| White on `BrandGradientEnd` | 5.01:1 | AA |
| White on `BrandGradientStart` | 3.55:1 | AA large-text only (bold 16sp+) |
| `StatusGreen` on `StatusGreenBg` | 4.74:1 | AA |
| `StatusAmber` on `StatusAmberBg` | 4.60:1 | AA |
| `StatusRed` on `StatusRedBg` | 5.17:1 | AA |

The old palette's `TextMuted` was **3.24:1** — it failed, and it was used for
stock counts. That is why the token changed.

---

## 3. Dimensions

```kotlin
Spacing.xxs 2   Spacing.xs 4   Spacing.sm 8   Spacing.md 12
Spacing.lg 16   Spacing.xl 20  Spacing.xxl 24 Spacing.huge 32

Screen.gutter             16   // the screen's side margin
Screen.bottomBarClearance 168  // clears cart bar + nav
Screen.sectionGap         18

Shapes.xs 10  Shapes.sm 14  Shapes.md 18  Shapes.card 22
Shapes.lg 26  Shapes.xl 32  Shapes.pill (fully round)

Sizes.button 56     Sizes.buttonSmall 48   Sizes.field 56
Sizes.heroAction 84 Sizes.productMedia 132 Sizes.minTouchTarget 48
Sizes.navBar 64     Sizes.scanButton 60    Sizes.cartBar 72
Sizes.icon 22       Sizes.iconSm 16        Sizes.avatar 44
```

---

## 4. Type

`KadeText` holds the named roles — 21 of them. Nothing outside `theme/Type.kt`
should build a `TextStyle` from scratch.

| Style | Size / weight | Role |
|---|---|---|
| `KadeText.displayLarge` | 40 / ExtraBold | Splash and empty-state figures |
| `KadeText.display` | 34 / ExtraBold | The largest running figure |
| `KadeText.money` | 28 / Bold | Money entry |
| `KadeText.headline` | 26 / ExtraBold | A screen's hero line |
| `KadeText.priceLarge` | 24 / ExtraBold | Cart total, checkout figure |
| `KadeText.screenTitle` | 22 / ExtraBold | Screen titles |
| `KadeText.shopName` | 20 / ExtraBold | Shop name in the Sell header |
| `KadeText.topBar` | 19 / ExtraBold | Top-bar title |
| `KadeText.section` | 17 / Bold | "Products", section headers |
| `KadeText.price` | 17 / ExtraBold | Product price on a card |
| `KadeText.button` | 16 / Bold | Primary button label |
| `KadeText.rowTitle` | 15 / SemiBold | List row title |
| `KadeText.body` | 14 | Body copy and unstyled `Text` |
| `KadeText.productName` | 14 / SemiBold | Product card name (2 lines) |
| `KadeText.buttonSmall` | 14 / Bold | Small button label |
| `KadeText.rowSubtitle` | 13 | List row subtitle |
| `KadeText.rowSubtitleStrong` | 13 / SemiBold | List row subtitle, emphasised |
| `KadeText.caption` | 12 | Helper text — the floor |
| `KadeText.captionStrong` | 12 / SemiBold | Emphasised helper text |
| `KadeText.badge` | 12 / Bold | Status pill text |
| `KadeText.label` | 11 / Bold, tracked | "TOTAL AMOUNT" style labels |

> Only `label` is 11sp, and it is a BOLD ALL-CAPS marker rather than reading
> copy. Body copy never goes below 12sp.

### The two tiers, and the trap between them

There are two ways to get a style, and they are **not** interchangeable by
accident — but they are now guaranteed to agree:

1. `KadeText.<role>` — explicit, preferred.
2. `MaterialTheme.typography.<slot>` — what a component uses when you pass it no
   style, or what `Text()` resolves to when it has no `style` argument.

Tier 2 is the trap. `Text("...")` with no `style` does **not** get a neutral
default; it gets `MaterialTheme.typography.bodyLarge`. If that slot is not a
design token, every unstyled `Text` in the app silently renders at a size nobody
chose. So `Typography` is defined as a straight mapping of the roles above:

| M3 slot | Role | Note |
|---|---|---|
| `displayLarge` | `displayLarge` | |
| `displayMedium` | `display` | |
| `displaySmall` | `money` | no 30sp role exists |
| `headlineLarge` | `money` | |
| `headlineMedium` | `priceLarge` | |
| `headlineSmall` | `screenTitle` | |
| `titleLarge` | `shopName` | |
| `titleMedium` | `button` | 16sp Bold |
| `titleSmall` | `productName` | |
| `bodyLarge` | `body` | **14sp** — was Material's 16sp |
| `bodyMedium` | `body` | |
| `bodySmall` | `caption` | |
| `labelLarge` | `buttonSmall` | **inside `Button`** — bold, 14sp |
| `labelMedium` | `captionStrong` | |
| `labelSmall` | `label` | |

Two of these deliberately changed behaviour:

- `bodyLarge` used to be Material's 16sp. Eight call sites inherit it and they
  are all body copy, so they now sit on the 14sp role like everything else.
- `labelLarge` is the slot Material styles `Button` content with. It is now
  `buttonSmall` (14sp **Bold**), where Material's default was 14sp regular. M3
  buttons read heavier than they did; that is the design image. Verify on a
  device.

If a slot needs a size no role has, **add a role** — do not add a size here.

---

## 5. Components

### Shell

| Component | Use |
|---|---|
| `PageScreen(header, topBar, bottomBar, contentBottomPadding, onBack)` | Every screen. Owns background, status-bar inset and back handling. |
| `KadeTopBar(title, subtitle, onBack, actions)` | Standard screen header. |
| `ShopHeader(...)` | The Sell screen's rich header (menu, brand tile, shop name, status, search, alerts, avatar). |
| `KadeNavBar { }` + `KadeNavItem(...)` | The floating white navigation. `raised = true` gives the centre Scan disc. |
| `FloatingCartBar(itemCount, totalText, actionLabel, onClick)` | The blue cart pill. Owned by `MainActivity`, drawn over every tab. |

### Surfaces

`KadeCard` (white, 22dp, soft shadow, no border) · `KadeSectionHeader` ·
`KadeTextLink` · `KadeDivider` · `IconDisc` · `MediaTile`

### Controls

`KadePrimaryButton` (gradient pill, `loading` and `enabled`) ·
`KadeSecondaryButton` · `HeroActionCard` (the two big Sell actions) ·
`KadeFilterChip` · `StatusPill` + `PillTone` · `QuantityStepper`

### Images

`ProductImagePicker(currentPath, onPicked)` — camera and gallery, copying the
result into `filesDir/product_images/` so it survives and is included in the
Drive backup. An empty path means "no photo" and the card falls back to a drawn
placeholder.

---

## 6. The Sell screen

```
ShopHeader                                  menu · brand · shop · search · bell · avatar
┌──────────────┐ ┌──────────────┐
│   Quick Add  │ │    Walk In   │           HeroActionCard × 2
└──────────────┘ └──────────────┘
[ ⌕ Search products, barcode or category…      ⟛ ]   KadeSearchField
( All ) ( ★ Favourites ) ( Rice ) ( Drinks ) …        KadeFilterChip row
Products                                  See all    section header
┌──────────┐ ┌──────────┐
│  photo   │ │  photo   │                           ProductGridCard × 2, span 1 each
│ name     │ │ name     │
│ Rs. price│ │ Rs. price│
│ [ 51 pc ]│ │ [ 45 pc ]│
└──────────┘ └──────────┘
        ┌───────────────────────────────┐
        │ 🛒³ Total Rs. 3,490 [View cart]│          FloatingCartBar
        └───────────────────────────────┘
  ⌂ POS   📄 Orders   ( ⟛ )   📦 Inventory   ⋯ More    KadeNavBar, centre raised
```

**Structural notes**

- The whole screen is **one** `LazyVerticalGrid`. Section rows use
  `item(span = { GridItemSpan(maxLineSpan) })`. The old version nested a
  `LazyVerticalGrid` inside a `LazyColumn`, which disables virtualisation for
  the inner list.
- Cart quantities are a `Map<Long, Double>` built once per cart change. The old
  version ran `cart.find { }` inside every card.
- Today's takings come from `viewModel.todaySummary` — one indexed SQL
  aggregate. The old version filtered the entire sales history in composition.
- The bill lives in `CartSheet`, opened from the floating bar. That is what
  gives the grid the whole screen.

---

## 7. Adding a screen

```kotlin
@Composable
fun ThingsScreen(onBack: () -> Unit) {
    PageScreen(
        onBack = onBack,                     // Android back works automatically
        topBar = { KadeTopBar(title = "Things", onBack = onBack) }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = Screen.gutter),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            items(things) { thing ->
                KadeCard {
                    Row(modifier = Modifier.padding(Spacing.lg)) { /* … */ }
                }
            }
        }
    }
}
```

That is the whole pattern: `PageScreen`, `KadeTopBar`, `LazyColumn`, `KadeCard`,
tokens. No `Scaffold`, no `TopAppBar`, no hex, no literal dp.

---

## 8. Checking the system, not trusting it

The repo has no JVM in CI worth relying on, so the design system is guarded by
two static checkers that need only Python. Run both before opening a PR.

```bash
python3 tools/tokenize_design.py --check        # literal sizes/radii/paddings left in screens
python3 tools/tokenize_design.py --typography   # Material slots still are design roles
python3 tools/check_sources.py                  # parses, and every cross-file import resolves
```

`--write` applies the mechanical half of `--check`. It rewrites call sites, so
**read the diff**: a token rewrite can corrupt an argument list while still
parsing.

### What `--typography` is for

It is the guard for the trap in §4. It parses `theme/Type.kt` and fails if any
`Typography(slot = …)` assignment is not literally `KadeText.<role>`, or if the
named role does not exist, or if any of the 15 slots is unmapped.

Without it, the failure mode is invisible: someone adds

```kotlin
bodyLarge = kadeText(16, FontWeight.Normal),
```

and every `Text()` in the app that has no `style` argument silently moves to
16sp. Nothing errors, nothing looks broken in review, and the app quietly has
two type scales again.

Current status:

```
TYPOGRAPHY: every Material slot names a KadeText role
WOULD REWRITE: 0 file(s)
checked 70 file(s), 1 problem(s)   # the known false positive in SetupValidationTest.kt
```
