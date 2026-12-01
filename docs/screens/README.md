# Screen mockups — KadePOS

21 mockups drawn from the app's **real** structure and the **real** "Kade Blue"
tokens in `ui/theme/Color.kt`.

## What these are — and are not

These are **mockups drawn with PIL**, not screenshots of the running app.

`01-sell-pos` has been **rebuilt against a real device capture** of the app
(1080×2400, 394dp wide). Every vertical offset in it is measured from that
screenshot, not estimated: header 60–96dp, hero 103–187dp, search 199–255dp,
chips 267–311dp, grid from 383dp with a 250dp pitch, cart bar 702–770dp,
nav bar 800dp. That is why it is taller than the other mockups — the remaining
screens are still estimates at a nominal 412dp.

They are not renders. There is no JVM, Android SDK or Gradle in the environment
that generated them, so nothing was compiled or executed. What *is* real:

- **colours** — every value is read from `Color.kt` (brand `#0464FA`, canvas
  `#F3F7FE`, tile washes, status washes)
- **structure** — the composition of each screen mirrors the actual Compose
  code: `PageScreen` + `KadeTopBar`, the hero pair → search → chips → grid →
  cart-bar order in `SellScreen.kt`, the `Money` / `Stock & Team` sections in
  `HubMenuScreen`, the 4-up payment grid in checkout, the `All`/`Low`/`Out`
  segmented control in inventory
- **copy** — strings, labels and subtitles are taken from the source

What is **not** real: exact pixel metrics (radii, padding, type sizes are
approximations — the design file's layer list would settle them), and the
product photography (drawn placeholders).

## Why they exist

The repo has two Roborazzi screenshot tests but **no committed baselines**, and
CI never runs them — so no screen in this project had ever actually been looked
at. These mockups are a stand-in for that missing visual review, and a spec for
any rewrite.

## Files

| # | File | Screen |
|---|---|---|
| 00 | `00-all-screens.png` | Contact sheet — all 21 |
| 01 | `01-sell-pos.png` | Sell / POS — the design reference screen |
| 02 | `02-more-hub.png` | More — hub with Money / Stock & Team sections |
| 03 | `03-orders.png` | Orders — sales history |
| 04 | `04-inventory.png` | Inventory — All / Low / Out |
| 05 | `05-cart-sheet.png` | Current bill bottom sheet |
| 06 | `06-checkout.png` | Payment — Cash / Card / Credit / Split |
| 07 | `07-reports.png` | Reports — takings, 7-day chart, by payment |
| 08 | `08-credit-book.png` | Credit book — who owes you |
| 09 | `09-suppliers.png` | Suppliers — with purchases tab |
| 10 | `10-expenses.png` | Expenses — monthly |
| 11 | `11-staff.png` | Staff — people + permissions |
| 12 | `12-cash-register.png` | Cash drawer — shift and movements |
| 13 | `13-settings.png` | Settings — Shop / Bills / Rules |
| 14 | `14-sale-complete.png` | Sale complete — print / share |
| 15 | `15-alerts.png` | Things needing attention |
| 16 | `16-printer.png` | Printer setup |
| 17 | `17-cloud-backup.png` | Backup & Cloud |
| 18 | `18-product-editor.png` | Edit product |
| 19 | `19-scan.png` | Camera scanner |
| 20 | `20-onboarding.png` | Onboarding wizard |
| 21 | `21-sign-in.png` | Sign in — staff + PIN |

## Missing

Not drawn: the 30-odd dialogs (`HoldSaleDialog`, `DiscountDialog`,
`VariantPickerDialog`, `CustomerPickerDialog`, `QuickRestockDialog`,
`CashMovementDialog`, `StaffEditorDialog`, `ConnectAccountDialog`, …), the
remaining 6 onboarding steps, and the tablet/desktop layouts.

## Regenerating

The generator lives in `/tmp` for this session only. To keep it, copy
`toolkit.py` and the `s_*.py` scripts into `tools/mockups/`.
