# KadePOS / Arro-POS — Full System Analysis

**Prepared:** 1 December 2026
**Branch:** `arena/f296c09d-kadepos` (from `main` @ `6aaa1bf`)
**Scope:** whole repository — 51 Kotlin sources, 29,456 lines, 157 composables,
18 Room entities, 79 DAO queries, 16 screens, 6 test files.

> **Build caveat.** This sandbox has no JDK and no Android SDK, so I could not
> compile. Everything numeric below was measured by reading and grepping the
> source; `tools/check_sources.py` passes with its 2 documented false
> positives. Any change I make will be verified with CI (`assembleDebug`) plus
> that checker — not with a local compile.

---

## 1. What the app actually is

A single-module, offline-first Android POS for small Sri Lankan shops. Kotlin +
Jetpack Compose + Room + DataStore. One Activity (`MainActivity`), one
`PosViewModel` (2,332 lines) that every screen talks to, no navigation library
in use (tab/`MoreDestination` enums drive state), one local SQLite database, no
backend.

**The data model is genuinely good.** Ledger-first design: `stock_movements` is
the truth and `products.currentStock` is a cache rebuilt from it; same for
`credit_transactions` → `customers.creditBalance`. An 8-step unbroken migration
chain, no destructive fallback. Permissions are a real `Permission` enum
resolved against roles plus per-person overrides, enforced in the ViewModel
(`allow(...)`) *and* reflected in the UI. Audit log on every sensitive action.
Receipts are generated as fixed-width ESC/POS text with a real 32/48-column
layout.

**That foundation is worth keeping.** The problems are almost all above it: the
UI layer, the performance model, and a handful of data-integrity holes.

---

## 2. The headline problem: 16 app screens that aren't built like an app

`MainActivity` composes `SellScreen`, `SalesHistoryScreen`, `ProductsScreen`,
`InventoryScreen`, `MoreManagementHubScreen`. Inside `More`, a `when` on
`MoreDestination` swaps in 14 more screens. Each of those 16 screens **builds its
own `Scaffold`, its own `TopAppBar`, its own back handling and its own back
arrow**. There is no shared app bar, no shared section header, no shared empty
state, no shared dialog style.

Concretely:

| Symptom | Evidence |
|---|---|
| No shared app chrome | 13 of 16 screens declare a `TopAppBar` independently |
| No shared design tokens | 688 hard-coded `fontSize`, 132 literal `padding(N.dp)`, 352 literal `RoundedCornerShape(N.dp)` across the UI |
| Dialogs everywhere | 75 `Dialog(`/`ModalBottomSheet` call sites; some flows stack two |
| Dead navigation stack | `androidx.navigation.compose` is a declared dependency and is never used |
| No back-press handling | Only per-screen arrow buttons; Android back does not unwind `MoreDestination` |
| Inconsistent density | `SellScreen` alone contains 94 distinct corner radii and 381 dp literals |

This is why "change the entire UI" is not a restyle job: right now there is no
single place a new look can be expressed. **Step 1 of the redesign has to be a
design-system layer (tokens + shared components + one app shell), otherwise
every screen will drift apart again within a week.**

---

## 3. Performance — the most serious engineering findings

These are the ones that will actually hurt a shopkeeper on a ₨.35,000 phone.

### P1 — `SellScreen` renders its entire catalogue inside a `LazyColumn`
`SellScreen.kt:584` nests a **`LazyVerticalGrid` inside an item of a
`LazyColumn`**, with unbounded height (`heightIn(max = …)` as the only guard).
A `Lazy*` inside a `Lazy*` on the same axis loses virtualisation for the inner
one, and this is a documented Compose anti-pattern. With a 50-item starter
catalogue it is fine; with 800 items at a busy counter it will jank badly,
allocate every card, and can throw an infinite-constraints `IllegalStateException`.
**Product grid and the current bill must become one flat lazy surface**
(the bill as a sticky footer / separate pane), or use a real grid with a footer
`item(span = …)`.

### P2 — `SellScreen` re-does O(N×M) work on every recomposition and keystroke
Every character typed in the search box triggers `filteredProducts`
(`remember` keyed on many values → full re-filter), plus:

```kotlin
cart.find { it.productId == product.id }?.quantity   // SellScreen.kt:593, per card
```
A linear scan of the cart **inside the grid item**, for every item. With 800
products and a 20-line bill that is 16,000 comparisons per frame.
→ precompute a `Map<Long, Double>` of cart quantities once, and derive
`filteredProducts` in the ViewModel, not in composition.

### P3 — "Today's sales" is recomputed from the *whole* sales table
`SellScreen` pulls `sales` (every sale ever) and filters by a `SimpleDateFormat`
string per row on every recomposition of the top bar. A shop doing 150 bills/day
for a year has 50,000 rows in that flow — allocated, shuffled and string-formatted
to produce one number. Same pattern in `ActionCenterScreen` and the reports.
→ add dated DAO queries (`timestamp >= :start AND timestamp < :end`, indexed)
and a `todayTotals` flow. See P4.

### P4 — No database indexes at all
Zero `@Entity(indices = …)` anywhere. Every hot query is a full table scan:
`SELECT * FROM sales ORDER BY timestamp DESC` (the *entire* sales history into
memory, `PosDao.kt:132`), `stock_movements ORDER BY timestamp DESC LIMIT 200`
(scans then sorts the whole ledger), `products WHERE shopType = …`,
`notifications ORDER BY timestamp`, `held_sales`, `purchases`. At a year of
trading this is the difference between an instant screen and a two-second one.
→ schema v9: add indexes on `sales(timestamp)`, `sale_items(saleId)`,
`sale_items(productId)`, `stock_movements(productId, timestamp)`,
`credit_transactions(customerId, timestamp)`, `products(shopType, isArchived)`,
`products(barcode)`, `notifications(timestamp)`, `expenses(timestamp)`.

### P5 — N+1 queries inside the sale transaction
`PosDao.completeSaleTransaction` loops the cart and, per line, does
`getProductById` + `sumStockMovements` + `insertStockMovement` + `setProductStock`.
`refreshAllStock()` and `installShopTypeCatalog` loop over every product the same
way. A 15-line bill = ~45 statements; seeding 50 items = 150.
→ single aggregate queries (`SELECT productId, SUM(qty) … GROUP BY productId`),
bulk fetch, and a `refreshAllStock()` rewritten as one `UPDATE … FROM`-style
transaction rather than a per-row loop.

### P6 — 67 blocking `collectAsState()` calls
67 of the state reads use `collectAsState()` instead of
`collectAsStateWithLifecycle()`, so flows keep collecting and recomposing while
the app is backgrounded. `MainActivity` does it correctly — the screens don't.
→ mechanical fix, big battery/CPU win.

### P7 — Recomposition hygiene
- `viewModel.customers.collectAsState()` is called **inside a `if` block** in
  `SellScreen` (`:991`) — a conditional composable state read, which silently
  breaks the recomposition contract.
- `CartItem` is a `data class` with **`var`** fields (`unitPrice`, `quantity`,
  `discount`, `note`). Mutation-friendly state defeats Compose's equality
  skipping and invites aliasing bugs. Should be immutable + `copy()`.
- 143 composables, one 3,667-line file, and a 2,332-line god ViewModel.
- `SimpleDateFormat` instances allocated per call in `CurrencyUtils` and five
  other places; `formatLkr` is called 120 times from composition.

### P8 — Startup cost
`PosViewModel.init` runs `refreshAllStock()` + `refreshAllCredit()` on every
launch, and each is a full per-row rebuild (P5). That is paid on the cold start
of a shop's phone every morning, before the first screen is useful.

---

## 4. Correctness and data-integrity gaps

### C1 — Invoice numbers can collide
`CurrencyUtils.generateInvoiceNumber()` is `"INV-" + 6 random digits` from a
`Random()` — no sequence, no uniqueness check, no `UNIQUE` index on
`sales.invoiceNumber`. Probability is low per day but non-zero, and a collision
breaks receipt lookup, reprints, audit references and any future sync merge.
→ monotonic per-day sequence (`INV-YYYYMMDD-0001`) + unique index.

### C2 — Checkout shows the wrong control in split mode
`CheckoutSheet` `enableComplete` for `"SPLIT"` requires
`splitCash < totalAmount + 0.001`, i.e. the cash part must be *strictly less*
than the total — but the UI text can present a fully-covered bill. The validation
intent is right; the presentation and the guard disagree. Worth tightening while
rebuilding checkout.

### C3 — No loading states anywhere
Beyond one `isPrinting` flag there is no `isSaving`, no disabled-while-busy, no
progress on the sale complete, no empty-vs-loading distinction. On a slow phone a
double-tap on **CHARGE** is a real double-submit risk (the `CREATE_SALE` guard
runs, but the cart is only cleared after the coroutine writes).

### C4 — Sheets can't scroll past the keyboard
`ModalBottomSheet` bodies (`CheckoutSheet`, `EditCartLineSheet`,
`ReceiveStockSheet`, `AddCustomerSheet`, `SupplierBillSheet`…) are plain
`Column`s. On a small phone with a numeric keypad open, the action button is
unreachable. Needs `imePadding()` + scroll.

### C5 — Text contrast fails on a shop's own screen
Measured from `Color.kt`:

| Pair | Ratio | WCAG AA (body 4.5:1) |
|---|---|---|
| `TextMuted` on white | **3.24:1** | ✗ |
| `TextMuted` on `LightBackground` | **3.00:1** | ✗ |
| `StatusGreen` on `StatusGreenBg` | 4.66:1 | ✓ (marginal) |
| `TextSecondary` on white | 7.98:1 | ✓ |
| `BrandPrimary` on white | 8.66:1 | ✓ |

`TextMuted` is used for stock counts, helper text and timestamps — exactly the
information a shopkeeper squints at under a fluorescent tube. Under the new
palette every pair should be re-measured and documented in one place.

### C6 — Accessibility is absent
No screen-reader labelling strategy beyond `contentDescription` on nav icons, no
`semantics` on cards, no minimum touch-target audit (many tappable pills are
`28–32.dp`, below the 48.dp guideline), 9–11 sp text is used for real content.
The stated audience is explicitly "not comfortable with technology" — this is a
product bug, not a polish item.

---

## 5. Product/code mismatches I found

- **Product images.** `ProductEntity.imageUrl` exists, is never written and never
  read. Coil is commented out of `build.gradle.kts`. The home-screen design
  depends on product images — this needs a decision (see §8, Q2).
- **Four themes designed, one shipped.** `docs/mockups/README.md` documents four
  palettes; `Color.kt` implements "Paper & Ink" and `Theme.kt` is
  `lightColorScheme` only — no dark mode, no `isSystemInDarkTheme()`.
- **Documentation drift.** `appinfo.md` says the DB is v7 and `feature-map.md`
  says the same; the code is **v8**. `BUILD.md` says the CI pins Gradle 9.3.1;
  the workflow (`build-apk.yml:37-40`) actually uses `setup-gradle@v3` with no
  `gradle-version`, then runs `gradle …` with the wrapper missing from the repo.
  `feature-map.md` also claims `app/schemas/` has no exported JSON — still true
  (0 files), which means **migrations are still not machine-verified**.
- **Dependencies that do nothing.** `navigation-compose`, `retrofit`,
  `converter-moshi`, `okhttp`, `logging-interceptor`, `moshi`, `firebase-ai`,
  `firebase-appcheck-*` are declared and unused by any screen flow I can find.
  That is APK size, build time and attack surface for nothing.
- **No release hardening.** `isMinifyEnabled = false`, no R8 rules, no
  baseline profile, `versionCode = 1`.

---

## 6. What's genuinely strong (keep and build on it)

- Ledger-first stock and credit, with cache repair at launch.
- The migration discipline and the "no destructive fallback" stance.
- The `Permission` / `StaffRole` / `PermissionSet` model — better than most
  commercial POS apps.
- `VariantCatalog` / `ProductOptions` — the two-level option grammar (colour →
  size, rice → portion) with per-combination stock, stored in one TEXT column so
  it needed no migration. This is clever and should not be lost in the redesign.
- `CurrencyUtils.buildReceiptText` — real column maths for 58/80 mm paper.
- The copy: shop language, no jargon, "tap don't type". That voice should survive.
- 4 real unit-test files covering the option grammar, the catalogue generator and
  the phone/country validation.

---

## 7. Proposed plan (in order)

**Phase 0 — Foundations (before any pixels change)**
1. Design system: `ui/theme/` gains `Dimens`, `Shapes`, `Spacing`, an expanded
   `Typography` scale and one `KadeTheme` that owns light/dark. Every colour,
   radius, size and space in the app resolves from these tokens.
2. Shared components: `AppScaffold` (one top bar), `AppCard`, `AppButton`,
   `PillRow`, `Sheet` wrapper (IME-safe), `EmptyState`, `SectionHeader`,
   `Keypad` — replacing the 13 bespoke `TopAppBar`s and 75 ad-hoc dialogs.
3. Real navigation with back-press support (navigation-compose is already a
   dependency), so `More → sub-screen → back` behaves like an app.

**Phase 1 — The Sell screen (the home screen)**
4. Rebuild `SellScreen` to the new design: header + search + category pills +
   product grid (+ optional images) + current bill + one primary charge button.
5. Fix P1–P3 while rebuilding: flat lazy surface, cart-quantity map, computed
   filtering, `todayTotals` from the DB.
6. Checkout rebuilt IME-safe with explicit busy state and the split rule fixed.

**Phase 2 — Data and performance**
7. Schema v9 with indexes + migration + exported schemas committed.
8. Batched stock refresh, aggregate queries, invoice numbering with a unique
   index.
9. `collectAsStateWithLifecycle` everywhere, immutable `CartItem`, split the
   ViewModel into focused ones.

**Phase 3 — The rest of the app**
10. Items, Bills, Stock, More and the 14 sub-screens rebuilt on the new system.
11. Onboarding + PIN sign-in restyled.
12. Accessibility pass (48 dp targets, 4.5:1 everywhere, semantics, larger type).

**Phase 4 — Ship**
13. R8 + baseline profile, dependency cleanup, version bump, Doc alignment, CI
    fixed to use the wrapper.

---

## 8. What I need from you before I start cutting code

**Send the design image whenever you're ready — I'm ready for it now.**

To scope Phase 0/1 correctly I also need four decisions:

| # | Question | Why it matters |
|---|---|---|
| Q1 | Does the new look replace **all** screens, or is Sell the new home screen and the rest follow later? | Determines whether Phase 0 tokens must cover 16 screens up front |
| Q2 | **Product images** — where do they come from? (camera capture, gallery, or none and the grid uses icon tiles instead?) | The design shows photos; `imageUrl` is currently dead code and Coil is disabled |
| Q3 | **Light only, or light + dark?** | `Theme.kt` is light-only today; the token layer changes shape if dark is in scope |
| Q4 | Is the **"CURRENT BILL" always visible at the bottom** (as in the design), or a slide-up panel over the grid? | This is the single biggest structural decision in the Sell screen and drives P1 |

Two smaller ones I'll assume unless you say otherwise:
- Keep **Rs. 1,250.00** formatting as-is (design shows `Rs. 650` in cards) —
  I'd render card prices compact and totals/tender with decimals.
- Keep the existing bottom tabs (Sell / Bills / Items / Stock / More), just
  restyled, rather than introducing a new IA.

---

## 9. Where this stands now

Everything in Phases 0–3 is implemented on `arena/f296c09d-kadepos`. The four
open questions above were answered by the work itself: all screens were
redesigned (Q1), camera + gallery + installable packs (Q2), light with a dark
palette in `KadeTheme` (Q3), and the bill moved into a sheet behind a floating
cart bar (Q4).

What is left, in the order it is worth doing:

| # | Item | Why it is still open |
|---|---|---|
| 1 | Nothing has been compiled | This sandbox has no JDK or Android SDK. `tools/check_sources.py` and `tools/check_calls.py` are clean, but CI on the PR is the first real build. |
| 2 | **No restore path** | Backups are created, listed and uploaded hourly, and `GoogleDriveCloudTransport.downloadLatest` already exists — but nothing calls it. There is no code that unzips a backup over the live database, and the backup zip does not contain product photos. The screen now says what it copies, but the gap is real: a shopkeeper believes they have a backup and cannot use it. |
| 3 | N+1 inside `completeSaleTransaction` | One `getProductById` and one `sumStockMovements` per line item. A 20-line bill is 60 statements. |
| 4 | `SimpleDateFormat` allocated per receipt | Cheap to fix, shows up on a slow printer. |
| 5 | R8 and a baseline profile | The APK still ships unshrunk. |
| 6 | `material-icons-extended` | Unverified on the classpath; `KadeIcons` is the only guard. |
| 7 | Onboarding restyle | Uses the tokens but still its own step layout. |
| 8 | **Image pack content** | The mechanism, the screen, the builder and the tests are done. Nobody has drawn the 650 photos yet — that is an asset job, not a code job, and `tools/build_image_pack.py --check` says exactly which SKUs are missing. |
