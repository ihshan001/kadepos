import sys, os; sys.path.insert(0, os.path.dirname(__file__))
from soft import *
from parts import draw_cart, scrim

# =============================================================== PRODUCTS
im, d = canvas()
status_bar(d)
txt(d, (20, 54), "Products", 21, True, C["text"])
for cx, ic in ((255, g_list), (303, g_upload)):
    circle(d, cx, 65, 18, fill=hx(C["card"])); ic(d, cx, 65, 7.5, C["text2"])
circle(d, 351, 65, 18, fill=hx(C["primary"])); g_plus(d, 351, 65, 8, "#FFFFFF")

search_field(d, (20, 100, 373, 144), "Search products or scan code",
             trailing=lambda x, y: g_scan(d, x, y, 7, C["text2"]))
rr(d, (20, 156, 178, 196), 20, fill=hx(C["card"]))
g_grid(d, 40, 176, 7, C["text2"])
txt(d, (58, 176), "All categories", 14, True, C["text"], anchor="lm")
g_chevron(d, 162, 176, 5, C["text"], 2)
rr(d, (288, 156, 373, 196), 20, fill=hx("#EFEFF3"))
rr(d, (291, 159, 331, 193), 17, fill=hx(C["card"]))
g_list(d, 311, 176, 7, C["primary"])
g_grid(d, 351, 176, 7, C["text3"])

card(im, (20, 210, 373, 284), 20); d = ImageDraw.Draw(im)
tile(d, 40, 227, 40, C["primary_soft"], C["primary"], icon=g_box)
txt(d, (94, 230), "Ear Rings", 15.5, True, C["text"])
txt(d, (94, 254), "Rs 650.00", 15, False, C["text2"])
rr(d, (240, 232, 320, 264), 16, fill=hx("#F4F4F7"))
g_minus(d, 255, 248, 6.5, C["text2"], 2)
txt(d, (280, 248), "1", 15, True, C["text"], anchor="mm")
g_plus(d, 305, 248, 6.5, C["primary"], 2)

for i, (name, price, bg, fg) in enumerate((
        ("Gold Chain", "Rs 4,200.00", C["amber_bg"], C["amber"]),
        ("Bangle Set", "Rs 2,850.00", C["rose_bg"], C["rose"]),
        ("Silver Ring", "Rs 1,100.00", C["sky_bg"], C["sky"]),
        ("Necklace", "Rs 6,400.00", C["green_bg"], C["green"]))):
    y = 296 + i * 74
    card(im, (20, y, 373, y + 62), 20); d = ImageDraw.Draw(im)
    tile(d, 40, y + 11, 40, bg, fg, glyph=name[0])
    txt(d, (94, y + 13), name, 15, True, C["text"])
    txt(d, (94, y + 36), price, 14, False, C["text3"])
    circle(d, 340, y + 31, 16, fill=hx("#FDECEC")); g_plus(d, 340, y + 31, 7, C["rose"], 2.2)

cart_pill(im, 700, "Rs 650.00")
tab_bar(im, [("Home", g_home, False), ("Products", g_box, True),
             ("SCAN", None, False), ("Sales", g_receipt, False),
             ("Manage", g_grid, False)])
print(save(im, "02-products"))

# =============================================================== BILL DETAIL
im, d = canvas()
status_bar(d)
top_bar(d, "KHZ-0001", back=True, y=54)

card(im, (20, 100, 373, 244), 20); d = ImageDraw.Draw(im)
txt(d, (196, 128), "Rs 650.00", 34, True, C["text"], anchor="ma")
g_clock(d, 112, 190, 7, C["text3"])
txt(d, (126, 182), "Dec 1, 2026 \u00b7 5:19 AM", 13.5, False, C["text2"])
rr(d, (122, 208, 190, 236), 14, fill=hx(C["primary_soft"]))
txt(d, (146, 222), "Split", 12.5, True, C["primary"], anchor="lm")
rr(d, (200, 208, 272, 236), 14, fill=hx("#F2F2F5"))
txt(d, (224, 222), "1 item", 12.5, True, C["text"], anchor="lm")

card(im, (20, 254, 373, 329), 20); d = ImageDraw.Draw(im)
tile(d, 40, 271, 40, C["amber_bg"], C["amber"], glyph="E")
txt(d, (94, 274), "Ear Rings", 15, True, C["text"])
txt(d, (94, 297), "1 \u00d7 Rs 650.00", 13, False, C["text2"])
txt(d, (353, 290), "Rs 650.00", 15, True, C["text"], anchor="rm")

card(im, (20, 339, 373, 460), 20); d = ImageDraw.Draw(im)
for i, (k, v, bold) in enumerate((("Subtotal", "Rs 650.00", False),
                                  ("Cash", "Rs 450.00", False),
                                  ("Card", "Rs 200.00", False))):
    txt(d, (40, 362 + i * 33), k, 14.5, False, C["text2"], anchor="lm")
    txt(d, (353, 362 + i * 33), v, 14.5, True, C["text"], anchor="rm")

card(im, (20, 470, 373, 526), 20); d = ImageDraw.Draw(im)
tile(d, 36, 483, 30, C["primary_soft"], C["primary"], icon=g_dots, r=15)
txt(d, (80, 498), "More actions", 15, True, C["text"], anchor="lm")
g_chevron(d, 350, 498, 5, C["text2"], 2)

section_label(d, 24, 558, "History")
card(im, (20, 578, 373, 650), 20); d = ImageDraw.Draw(im)
tile(d, 40, 595, 40, C["green_bg"], C["green"], icon=g_plus, r=20)
txt(d, (94, 598), "Owner", 15, True, C["text"])
txt(d, (94, 621), "Dec 1, 2026, 5:19 AM", 12.5, False, C["text2"])
txt(d, (353, 614), "Rs 650.00", 15, True, C["text"], anchor="rm")

bottom_bar(im, [("Share receipt", False, 0.46, g_share), ("Print", True, 0.54, g_printer)])
print(save(im, "03-bill-detail"))

# =============================================================== MORE ACTIONS
im, d = canvas()
status_bar(d)
top_bar(d, "KHZ-0001", back=True, y=54)
rr(d, (20, 100, 373, 160), 20, fill=hx(C["card"]))
txt(d, (196, 130), "Rs 650.00", 26, True, C["text"], anchor="mm")
rr(d, (20, 180, 373, 852), 28, fill=hx(C["card"]))
rr(d, (172, 192, 221, 197), 3, fill=hx("#D9DAE1"))
txt(d, (36, 218), "More actions", 19, True, C["text"])
acts = [(g_receipt, "Print on A4 / A5", C["slate"], C["slate_bg"]),
        (g_box, "Print parcel kit", C["sky"], C["sky_bg"]),
        (g_grid, "Duplicate bill", C["teal"], C["teal_bg"]),
        (g_share, "Send bill link", C["violet"], C["violet_bg"]),
        (g_arrow, "Return or exchange", C["amber"], C["amber_bg"]),
        (g_list, "Credit / debit note", C["green"], C["green_bg"]),
        (g_tag, "Correct this invoice", C["primary"], C["primary_soft"]),
        (g_trash, "Cancel invoice", C["rose"], C["rose_bg"]),
        (g_trash, "Delete bill", C["rose"], C["rose_bg"])]
y = 262
for i, (ic, lab, fg, bg) in enumerate(acts):
    if i == 7:
        d.line([dp(56), dp(y - 8), dp(340), dp(y - 8)], fill=hx(C["divider"]), width=dp(1))
    tile(d, 36, y, 36, bg, fg, icon=ic, r=12)
    red = fg == C["rose"]
    txt(d, (84, y + 18), lab, 15.5, False, C["rose"] if red else C["text"], anchor="lm")
    if i < 8:
        d.line([dp(84), dp(y + 44), dp(340), dp(y + 44)], fill=hx(C["divider"]), width=dp(1))
    y += 60
print(save(im, "04-more-actions"))

# =============================================================== SPLIT PAYMENT
im, d = canvas()
draw_cart(im)
d = scrim(im, 122)
rr(d, (0, 330, 393, 873), 28, fill=hx(C["card"]))
rr(d, (172, 342, 221, 347), 3, fill=hx("#D9DAE1"))
txt(d, (20, 362), "Split payment", 21, True, C["text"])
txt(d, (20, 396), "Bill total Rs 650.00", 13.5, False, C["text2"])
modes = [("Cash", "450", True), ("Card", "200", True), ("QR Pay", "0", False),
         ("Transfer", "0", False), ("Pay Later", "0", False)]
y = 422
for name, val, sel in modes:
    rr(d, (20, y, 373, y + 44), 16, fill=hx(C["card"]),
       outline=hx(C["primary"] if sel else "#EEEFF3"), w=1.6)
    ic = {"Cash": g_receipt, "Card": g_grid, "QR Pay": g_scan,
          "Transfer": g_wallet, "Pay Later": g_clock}[name]
    ic(d, 46, y + 22, 7, C["primary"] if sel else C["text2"])
    txt(d, (68, y + 22), name, 14.5, True, C["text"], anchor="lm")
    rr(d, (196, y + 10, 288, y + 34), 12, fill=hx("#F4F4F7"))
    txt(d, (242, y + 22), "Rest \u00b7 Rs 180", 10.5, True, C["primary"], anchor="mm")
    txt(d, (353, y + 22), val, 17, val != "0", C["text"], anchor="rm")
    y += 52
rr(d, (20, y + 2, 373, y + 42), 14, fill=hx("#EFF0FC"))
txt(d, (36, y + 22), "Left to split: Rs 180.00", 13.5, True, C["primary"], anchor="lm")
rr(d, (20, y + 54, 373, y + 104), 25, fill=hx("#AEB3E2"))
txt(d, (196, y + 79), "Use this split", 15, True, "#F7F7FF", anchor="mm")
print(save(im, "05-split-payment"))
