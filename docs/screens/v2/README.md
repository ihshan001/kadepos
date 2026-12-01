# KadePOS — design system v2

Built from the reference app screenshots the user supplied. Every value below
was **sampled pixel-by-pixel** from a 1080×2400 capture, not eyeballed.

Scale: **2.748 px/dp → 393 × 873 dp**. All mockups render at the device's
native 1080 × 2400.

## Tokens

| Token | Value | Role |
|---|---|---|
| `bg` | `#F6F6F6` | app canvas |
| `card` | `#FFFFFF` | every card, sheet, field |
| `primary` | `#4953CF` | indigo — buttons, active pills, links |
| `primary_soft` | `#E8E9FB` | indigo tint behind icons and chips |
| `text` | `#1E1E1E` | primary text |
| `text2` | `#6A6D7C` | secondary text, row subtitles |
| `text3` | `#9A9DA8` | tertiary, placeholders, inactive tabs |
| `section` | `#8A8D99` | SECTION LABELS (11dp, bold, letterspaced) |
| `divider` | `#F0F0F3` | hairline between rows |
| `outline` | `#E2E3EA` | 1.5dp border on outline pills |

Accent set — each with a pastel background and a saturated foreground:

| | fg | bg |
|---|---|---|
| green | `#2E9E5B` | `#E5F6EC` |
| amber | `#D99A2B` | `#FEF6E9` |
| rose | `#E5484D` | `#FDE8E8` |
| sky | `#2F80ED` | `#E6F1FE` |
| violet | `#8B5CF6` | `#F1ECFE` |
| teal | `#159C93` | `#E3F6F4` |
| slate | `#5A5F6E` | `#EDEEF2` |
| coral | `#F1685A` | — (add-button fill) |

## Geometry (measured)

| Element | Value |
|---|---|
| Page margin | 20 dp |
| Card radius | **20 dp**; sheets 28 dp; tiles 12–14 dp |
| Card gap | 10 dp |
| Card shadow | y+4, blur 18, black @ 5.5% |
| Row height (grouped) | 54 dp |
| Icon tile | 36 dp (rows), 40 dp (list items), 48 dp (hero) |
| Section label | 11 dp bold, `+1.1` letterspacing, uppercase |
| Pills / buttons | fully rounded (`r = h/2`), height 42–56 dp |
| Primary CTA | height 52 dp |
| Floating tab bar | inset 16 dp, height 60 dp, raised 52 dp centre disc |
| Cart pill | inset 20 dp, height 56 dp, white amount chip inside |

## Components

- **Grouped card** — one white card, N rows, hairline dividers inset to x=84
  (they start at the text, not the tile).
- **Row** — 36 dp pastel tile, bold title, grey subtitle, optional trailing
  value or chevron. Destructive rows go rose and drop the tile tint to `rose_bg`.
- **Pastel tile** — rounded square, tinted bg, saturated glyph. This is the
  single most recognisable element of the language.
- **Segmented control** — grey track, white thumb, indigo selected label.
- **Outline pill vs filled pill** — outline for secondary, filled indigo for the
  one primary action. Never two filled pills side by side.
- **Sheet** — 28 dp top corners, grabber, scrim at ~47% black, title 21 dp bold.
- **Switch** — indigo when on (not green, not Material blue).
- **Section labels** are letterspaced uppercase in grey — not bold black.

## Motion — this is what fixes "2fps"

Layout was never the problem. The perf bug (`452ecb3`) was O(n²) work per frame.
But the *feel* also needs:

- **Sheets spring up** — `dampingRatio 0.85, stiffness 380`. The reference app's
  sheets settle with a slight overshoot.
- **Pill press** = scale 0.96 + 40 ms. No ripple anywhere.
- **Tab selection** moves the indigo tint, it does not swap icons.
- **Lists** animate content opacity, never row height.
- **Cards never animate their shadow** — shadow is static.

## Screens

| # | File | Screen |
|---|---|---|
| 00 | `00-all.png` | Index — all 22 |
| 00a | `00-sheet-a.png` | Sheets 01–12, readable |
| 00b | `00-sheet-b.png` | Sheets 13–22, readable |
| 01 | `01-cart.png` | Cart / bill builder |
| 02 | `02-products.png` | Products grid + floating cart |
| 03 | `03-bill-detail.png` | Bill detail (the reference screen) |
| 04 | `04-more-actions.png` | More actions sheet |
| 05 | `05-split-payment.png` | Split payment sheet |
| 06 | `06-home.png` | Home dashboard |
| 07 | `07-sales.png` | Sales list |
| 08 | `08-manage.png` | Manage (grouped destination list) |
| 09 | `09-backup.png` | Books / backup (the reference screen) |
| 10 | `10-payment-sheet.png` | "How did they pay?" sheet |
| 11 | `11-sale-complete.png` | Sale complete |
| 12 | `12-low-stock.png` | Low stock / restock list |
| 13 | `13-credit-book.png` | Credit book |
| 14 | `14-suppliers.png` | Suppliers |
| 15 | `15-expenses.png` | Expenses |
| 16 | `16-staff.png` | Staff + permission switches |
| 17 | `17-cash-drawer.png` | Cash drawer / shift |
| 18 | `18-settings.png` | Settings |
| 19 | `19-printer.png` | Printer setup |
| 20 | `20-scanner.png` | Scanner (dark) |
| 21 | `21-sign-in.png` | Sign in / PIN |
| 22 | `22-item-editor.png` | Edit item |

Reference screens the user supplied: **03**, **09** and the cart family are
rebuilt near-exactly. The rest extend the same system to screens they did not
send.

## Honest limits

- **PIL drawings, not app renders.** No JVM or Android SDK in this environment,
  so nothing is compiled or run.
- **DejaVu, not the reference font.** The reference uses a geometric grotesque
  with tight tracking; DejaVu is wider, so labels sit slightly looser here.
  Implementation should use **Inter** with `letterSpacing = -0.01em` at titles.
- 22 screens. Not drawn: the 7-step onboarding tour, split-charge and discount
  dialogs, customer picker, receipt preview, and ~25 other dialogs.
- Emoji and some glyphs are approximated with vectors.

## Regenerating

```bash
for f in tools/screens/s_*.py; do python3 "$f"; done   # redraw every screen
python3 tools/screens/sheets.py                        # rebuild the 3 sheets
```

The PNGs in this folder are the **only** design set in the repository. The
earlier drafts (the original 21 mockups and the short-lived iOS-styled pass) have
been deleted — they described a design that is no longer being built and were
actively misleading.

## Source

`tools/screens/soft.py` — tokens, primitives, 40+ vector glyphs
`tools/screens/parts.py` — reusable screen bodies (cart) + scrim
`tools/screens/s_*.py` — per-screen compositions
`tools/screens/sheet.py` — contact sheet
