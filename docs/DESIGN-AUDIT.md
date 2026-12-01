# Design & motion audit

What "make everything follow the new design" actually required, what is now
done, and what is **still unverified** — in that order.

Date: 2026-12-01 · branch `arena/3b28ed93-kadepos`

---

## 1. Motion — the honest finding

**Before this pass the app had almost no animation.** A grep for the Compose
animation primitives across 61 Kotlin files found **5 real uses**:

| File | What it animated |
|---|---|
| `MainActivity.kt` | 2× `AnimatedVisibility` (nav slot swap) |
| `SalesTrendsChart.kt` | 1× `AnimatedVisibility`, 1× `animateFloatAsState` (bar growth) |
| `OnboardingFlow.kt` | 1× `AnimatedContent` (step transition) |

Everything else — every card, every chip, every button, every row, every tab —
was a bare `Modifier.clickable`, which in Compose means the **Material ripple**.
That is the single biggest reason the app did not feel like the design it was
being compared against:

- A ripple is a grey circle that expands from the touch point and lingers for
  ~400ms after the finger lifts. On a POS where a cashier taps twenty times a
  minute, the screen is never still.
- The reference design has no ripple. It has a **0.96 scale that springs back**.

### What was added

`ui/theme/Motion.kt` — the spec, with the reasoning for each curve:

| Token | Value | Used for |
|---|---|---|
| `snappy()` | spring d=0.85, k=380 | anything the user drags or picks |
| `sheet()` | spring d=0.90, k=300 | sheets, dialogs |
| `chip()` | spring d=0.80, k=640 | chips, toggles |
| `gentle()` | spring, no bounce | things that must not wobble |
| `pressIn` | 90ms | shrink on touch |
| `pressOut()` | 220ms ease-out | spring back on release |
| `value()` | 320ms tween | numbers counting (never a spring — money must not bounce) |
| `PRESS_SCALE` | 0.96 | every pressable |

`ui/design/Pressable.kt` — `Modifier.pressable(...)`, which is `clickable` with
`indication = null` (no ripple) plus a draw-time scale animation. Scale is a
render transform: it allocates nothing and never triggers layout, so it costs
essentially nothing per frame.

### Applied

**19 files converted**, 2 already-custom call sites left as they were. A grep for
`.clickable(` across `app/src/main/java` now returns exactly **one** hit: the
implementation inside `Pressable.kt` itself.

```
SellScreen · CartSheet · ProductsScreen · ProductEditScreen · SalesHistoryScreen
ExpensesScreen · PrinterSetupScreen · MoreManagementHubScreen · SignInScreen
Buttons · Surfaces · AppShell · CommonUi · MoneySheet · SalesTrendsChart
ProductImagePicker · PurchaseScreen
```

### NOT done, and why it matters

- **The sheet presentation itself is unchanged.** `CartSheet`, `MoneySheet` and
  the dialogs still use whatever `ModalBottomSheet` does by default, which is a
  Material tween, not a spring. Moving them onto `Motion.sheet()` is the next
  visible win.
- **No shared-element or page transitions.** Navigation between screens is still
  a hard cut.
- **None of this has been seen running.** There is no JVM, emulator or device in
  this environment. Springs are the kind of thing you tune by eye; the damping
  values here are reasoned, not measured against a running app.

---

## 2. Hardcoded values — now all in `.env`

Nothing in the app hardcodes a key, product id, secret, account number, scope or
trial length any more.

`app/build.gradle.kts` reads `.env` (via the Secrets plugin) into `BuildConfig`;
`com.example.config.AppConfig` is the **only** thing that reads `BuildConfig`.
One seam to audit.

| Value | Was | Now |
|---|---|---|
| Play product id | `"arro_pos_lifetime"` literal in Kotlin | `REVENUECAT_PRODUCT_ID` |
| Entitlement id | `"pro"` literal in Kotlin | `REVENUECAT_ENTITLEMENT_ID` |
| Offering id | — | `REVENUECAT_OFFERING_ID` |
| Trial length | `trialDays: Int = 14` | `TRIAL_DAYS` |
| Drive scope | `"…/auth/drive.file"` literal | `DRIVE_SCOPE` |
| Drive folder prefix | `"arro-pos-"` literal | `DRIVE_FOLDER_PREFIX` |
| Google account type | `"com.google"` in 3 files | `GOOGLE_ACCOUNT_TYPE` |
| Bank account | — | `BANK_*` (4 values) |
| App name / id | in `strings.xml` + gradle | `APP_NAME` / `APP_ID` |

`AppConfig.missing` returns a human-readable list of what a given build cannot
do, so a build with a missing key says so instead of failing at the point of use.

**Key management that is correct and should stay:**
- `REVENUECAT_PUBLIC_KEY` — *is* public, ships in the APK, that is expected.
- `GOOGLE_WEB_CLIENT_ID` — an identifier, not a secret.
- `BANK_LICENSE_SECRET` — **a real secret**. It has to be in the APK for offline
  verification, which means it is extractable. See the honest limits in
  `docs/SETUP-GOOGLE-REVENUECAT.md` §3.

---

## 3. Design system adoption

### Done
- **Palette** — `Color.kt` now carries the values sampled from the reference
  captures: `#4953CF` indigo on `#F6F6F6`, `#E8E9FB` tints, `#F0F0F3` hairlines.
  Token *names* were kept, so all 61 files inherited the change with no edits.
- **Radii** — cards 20dp (was 18), sheets 28dp, fields 16dp.
- **Section labels** — were 0.8sp tracking in body colour (they disappeared into
  the list). Now 11sp bold uppercase in `TextMuted` with 1.1sp tracking.
- **Form fields** — were `Shapes.chip` (12dp) with a 1dp border. Now 16dp with a
  1.5dp hairline that turns indigo on focus, plus a proper error border.
- **Press feedback** — see §1.

### Partially done
- Raw `RoundedCornerShape(N)` literals survive in **10 places** in
  `ui/screens`. They should all be `Shapes.*`; each is a one-line change.
- Icon tiles exist in the design but there is no shared `IconTile` composable, so
  each screen draws its own. That is the most visible remaining inconsistency.

### Not done — and this is the important part
**I have not rendered a single Compose screen.** Everything above is a source
change validated by a parser (`check_sources.py`, `check_calls.py`,
`check_tokens.py` all clean apart from one pre-existing test-file issue). None of
it is evidence that the app *looks* right.

There are 138 text-field call sites, ~30 dialogs and 18 screens. Auditing that
surface by reading source would produce confident-sounding claims I cannot back
up. The layout of individual screens **has not been verified against the v2
mockups**, and some of it almost certainly does not match.

## What would actually close this out

1. A machine with a JDK + Android SDK so `./gradlew assembleRelease` runs.
2. Roborazzi is already a dependency and `app/src/test/screenshots/` is empty —
   capture one PNG per screen, then diff against `docs/screens/v2/`.
3. A device or emulator with `adb shell dumpsys gfxinfo` to prove the 60/90fps
   target on the release build.
