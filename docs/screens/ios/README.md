# iOS-style redesign — KadePOS

A full redesign of the app in Apple's visual language, built on the iOS system
palette and HIG conventions.

**These are mockups, not renders.** Drawn with PIL from the tokens below. No
JVM or Android SDK is available in this environment, so nothing was compiled.

## Why this exists

Two requests:
1. the design should feel like an Apple app — cool, smooth, not "stuck"
2. the APK scrolls at ~2fps and needs to hit 60/90fps

(2) was a real bug, fixed separately in `452ecb3` — see *Performance* below.

## The design system

Follows Apple's system colours so the app reads as native on iOS and coherent on
Android:

| Token | Value | Role |
|---|---|---|
| `bg` | `#F2F2F7` | systemGroupedBackground — the canvas |
| `surface` | `#FFFFFF` | secondarySystemGroupedBackground — cards, rows |
| `fill` | `#E9E9EB` | tertiarySystemFill — search field, segmented control |
| `sep` | `#E5E5EA` | hairline separators |
| `label` | `#000000` | primary text |
| `label2` | `#3C3C43` @ 60% | secondary text |
| `label3` | `#8E8E93` | systemGray — tertiary text, icons |
| `blue` | `#007AFF` | systemBlue — the only accent that means "action" |
| `green` | `#34C759` | success |
| `orange` | `#FF9500` | warning |
| `red` | `#FF3B30` | destructive |

Icon tints in grouped lists cycle through the system palette (blue, green,
orange, purple, pink, teal, indigo) — exactly how iOS Settings reads.

### Type

DejaVu stands in for SF Pro in the mockups. In the app: **SF Pro on iOS,
Inter or Roboto on Android, falling back to the system font.** Sizes:

| Role | Size | Weight |
|---|---|---|
| Large title | 28–34 | Bold |
| Section header | 12–13 | Regular, uppercase, grey |
| List row | 15–17 | Regular |
| Row value | 15 | Regular, grey |
| Caption | 11–13 | Regular, grey |

### Motion — the part that makes it feel Apple

The "stuck" feeling is often animation, not layout. These are the transitions
the redesign specifies:

- **Spring, not linear.** `spring(dampingRatio = 0.8, stiffness = 300)` for
  sheet presentation, chip selection and button press. Linear curves read as
  "stuck" even at 120fps.
- **Sheets** slide up with the spring and a scrim that fades 0→120 alpha over
  200ms.
- **Press feedback** is a 0.97 scale + 40ms ease-out, not a colour swap.
- **No ripple.** Material's ripple is the single most un-iOS thing in the app;
  replace it with scale + opacity.
- **Lists never animate layout.** A changing row should fade its content, never
  push the rest of the list around — that is what makes scroll feel like it
  stutters.

## Performance — what was actually wrong

The 2fps report was a genuine bug, fixed in `452ecb3`:

| Cause | Cost at 650 products |
|---|---|
| `hasVariantOptions()` did `products.filter{}` inside every grid card | 3,900 comparisons **per frame**, 351,000/s at 90Hz |
| `Modifier.shadow()` on the per-card Add button | 6 RenderNodes + separate layers per frame |
| Two lazy lists keyed by index | any row change re-composed all visible siblings |

All three are gone. The variant index is built once per catalogue change, the
card shadow is dropped, and both lists are keyed by entity id.

**Still to verify on device:** I cannot run a profiler here. The algorithmic
fix is certain to help; whether it reaches a locked 90fps depends on the phone.

## Screens

| # | File | Screen |
|---|---|---|
| 00 | `00-all.png` | Contact sheet |
| 01 | `01-sell.png` | Sell — large title, inset search, capsule cart |
| 02 | `02-more.png` | More — grouped inset list, coloured icon tiles |
| 03 | `03-orders.png` | Orders — segmented control, grouped rows |
| 04 | `04-items.png` | Items — stock counts as trailing values |
| 05 | `05-checkout.png` | Payment — 2×2 method tiles, big amount |
| 06 | `06-reports.png` | Reports — chart in a card, payment breakdown |
| 07 | `07-cart.png` | Cart sheet — iOS stepper, grouped totals |
| 08 | `08-scan.png` | Scanner — dark, corners only, no chrome |
| 09 | `09-sign-in.png` | Sign in — profile picker + numeric keypad |
| 10 | `10-onboarding.png` | Onboarding — grouped choice list, checkmarks |
| 11 | `11-sale-complete.png` | Sale complete |
| 12 | `12-alerts.png` | Things needing attention |
| 13 | `13-credit-book.png` | Credit book — who owes you |
| 14 | `14-suppliers.png` | Suppliers |
| 15 | `15-expenses.png` | Expenses |
| 16 | `16-staff.png` | Staff — people + iOS switches |
| 17 | `17-cash-register.png` | Cash drawer — shift and movements |
| 18 | `18-settings.png` | Settings — grouped fields, DATA section |
| 19 | `19-printer.png` | Printer setup |
| 20 | `20-cloud.png` | Backup & Cloud |
| 21 | `21-product-editor.png` | Edit item |

## What this is *not*

- Not compiled. Not rendered on a device.
- Not the full app: alerts, credit book, suppliers, expenses, staff, register,
  settings, printer, cloud and the ~30 dialogs are not drawn.
- **Not a port of the existing Compose screens.** These are new compositions,
  which was the point — the previous design was judged flat.
