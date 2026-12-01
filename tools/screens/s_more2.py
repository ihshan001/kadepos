import sys, os; sys.path.insert(0, os.path.dirname(__file__))
from soft import *
from parts import draw_cart, scrim
from screens_util import group_card, field_card

# =============================================================== LOW STOCK
im, d = canvas()
status_bar(d)
top_bar(d, "Low stock", back=True, y=54)
seg_control(d, (20, 100, 373, 140), ("All", "Low", "Out"), 1)
items = [("9W LED Bulb", "SKU-EL-003", "4", "alert at 10", C["amber"], C["amber_bg"]),
         ("AA Alkaline 4-pack", "SKU-EL-004", "0", "out of stock", C["rose"], C["rose_bg"]),
         ("Power Bank 10000", "SKU-EL-006", "2", "alert at 5", C["amber"], C["amber_bg"]),
         ("Micro USB 1m", "SKU-EL-007", "3", "alert at 10", C["amber"], C["amber_bg"]),
         ("Charger 20W", "SKU-EL-001", "6", "alert at 12", C["amber"], C["amber_bg"])]
for i, (name, sku, qty, note, fg, bg) in enumerate(items):
    y = 158 + i * 74
    card(im, (20, y, 373, y + 62), 20); d = ImageDraw.Draw(im)
    tile(d, 36, y + 11, 40, bg, fg, icon=g_box)
    txt(d, (90, y + 12), name, 14.5, True, C["text"])
    txt(d, (90, y + 34), sku + " \u00b7 " + note, 11.5, False, C["text3"])
    txt(d, (353, y + 22), qty, 18, True, fg, anchor="ra")
    txt(d, (353, y + 44), "left", 10, False, C["text3"], anchor="ra")
print(save(im, "12-low-stock"))

# =============================================================== CREDIT BOOK
im, d = canvas()
status_bar(d)
top_bar(d, "Credit book", back=True, y=54)
card(im, (20, 100, 373, 196), 20); d = ImageDraw.Draw(im)
txt(d, (40, 118), "TOTAL OWED TO YOU", 10.5, True, C["section"])
txt(d, (40, 136), "Rs 12,340", 30, True, C["text"])
txt(d, (40, 174), "4 customers", 12, False, C["text2"])
rr(d, (252, 132, 353, 160), 14, fill=hx(C["amber_bg"]))
txt(d, (302, 146), "Rs 5,200 overdue", 10.5, True, C["amber"], anchor="mm")
ppl = [("Nimal Fernando", "077 123 4567", "5,200", "12 days", C["rose"]),
       ("Fathima Rizwan", "071 998 2211", "3,900", "5 days", C["amber"]),
       ("Kumara Silva", "076 445 8890", "2,240", "3 days", C["text2"]),
       ("Ayesha Nazeer", "077 220 1145", "1,000", "1 day", C["text2"])]
for i, (n, ph, owed, age, tone) in enumerate(ppl):
    y = 210 + i * 74
    card(im, (20, y, 373, y + 62), 20); d = ImageDraw.Draw(im)
    tile(d, 36, y + 11, 40, C["primary_soft"], C["primary"], glyph=n[0], r=20)
    txt(d, (90, y + 12), n, 14.5, True, C["text"])
    txt(d, (90, y + 34), ph, 11.5, False, C["text3"])
    txt(d, (353, y + 12), "Rs " + owed, 14.5, True, C["text"], anchor="ra")
    txt(d, (353, y + 34), age, 11, False, tone, anchor="ra")
print(save(im, "13-credit-book"))

# =============================================================== SUPPLIERS
im, d = canvas()
status_bar(d)
top_bar(d, "Suppliers", back=True, y=54)
seg_control(d, (20, 100, 373, 140), ("Suppliers", "Purchases"), 0)
txt(d, (20, 158), "2 bills due \u00b7 Rs 15,300", 12.5, False, C["text3"])
sup = [("Lanka Electronics", "Anura Perera \u00b7 3 orders", "Rs 24,600", C["sky"], C["sky_bg"]),
       ("Amana Distributors", "Rizwan Ahamed \u00b7 1 order", "Rs 11,400", C["green"], C["green_bg"]),
       ("Colombo Power Tools", "Sunil Mendis \u00b7 2 orders", "Rs 5,200", C["amber"], C["amber_bg"])]
for i, (n, sub, owed, fg, bg) in enumerate(sup):
    y = 182 + i * 74
    card(im, (20, y, 373, y + 62), 20); d = ImageDraw.Draw(im)
    tile(d, 36, y + 11, 40, bg, fg, icon=g_tag)
    txt(d, (90, y + 12), n, 14.5, True, C["text"])
    txt(d, (90, y + 34), sub, 11.5, False, C["text3"])
    txt(d, (353, y + 23), owed, 14, True, C["text"], anchor="rm")
print(save(im, "14-suppliers"))

# =============================================================== EXPENSES
im, d = canvas()
status_bar(d)
top_bar(d, "Expenses", back=True, y=54)
circle(d, 351, 65, 18, fill=hx(C["primary"])); g_plus(d, 351, 65, 8, "#FFFFFF")
card(im, (20, 100, 373, 172), 20); d = ImageDraw.Draw(im)
txt(d, (40, 118), "SPENT THIS MONTH", 10.5, True, C["section"])
txt(d, (40, 136), "Rs 34,700", 30, True, C["text"])
txt(d, (40, 174), "", 10, False, C["text3"])
exp = [("Rent", "December shop rent", "25,000", "1 Dec", C["sky"], C["sky_bg"], "R"),
       ("Utilities", "Electricity \u2014 Nov", "4,850", "1 Dec", C["amber"], C["amber_bg"], "U"),
       ("Transport", "Delivery van fuel", "3,200", "30 Nov", C["green"], C["green_bg"], "T"),
       ("Supplies", "Receipt rolls \u00d7 50", "1,650", "29 Nov", C["violet"], C["violet_bg"], "S")]
for i, (c, note, amt, dt, fg, bg, g) in enumerate(exp):
    y = 188 + i * 74
    card(im, (20, y, 373, y + 62), 20); d = ImageDraw.Draw(im)
    tile(d, 36, y + 11, 40, bg, fg, glyph=g)
    txt(d, (90, y + 12), c, 14.5, True, C["text"])
    txt(d, (90, y + 34), note, 11.5, False, C["text3"])
    txt(d, (353, y + 12), "Rs " + amt, 14, True, C["text"], anchor="ra")
    txt(d, (353, y + 34), dt, 11, False, C["text3"], anchor="ra")
print(save(im, "15-expenses"))

# =============================================================== STAFF
im, d = canvas()
status_bar(d)
top_bar(d, "Staff", back=True, y=54)
section_label(d, 24, 104, "People")
card(im, (20, 124, 373, 240), 20); d = ImageDraw.Draw(im)
for i, (n, role, last, tone) in enumerate((("Zayaan Ihshan", "Owner", "Signed in now", C["primary"]),
                                           ("Nimali Perera", "Cashier", "Last bill 11:42", C["green"]))):
    ry = 128 + i * 56
    tile(d, 36, ry + 10, 36, C["primary_soft"] if i == 0 else C["green_bg"], tone, glyph=n[0], r=18)
    txt(d, (84, ry + 12), n, 14.5, True, C["text"])
    txt(d, (84, ry + 34), role + " \u00b7 " + last, 11.5, False, C["text2"])
    g_chevron(d, 352, ry + 26, 5, "#C8CAD4", 2)
    if i == 0: d.line([dp(84), dp(ry + 56), dp(340), dp(ry + 56)], fill=hx(C["divider"]), width=dp(1))
section_label(d, 24, 262, "Cashier permissions")
perms = [("Take bills and print", True), ("Give discounts", True), ("Manage stock", True),
         ("View reports", False), ("Edit settings", False)]
card(im, (20, 282, 373, 282 + len(perms) * 54 + 8), 20); d = ImageDraw.Draw(im)
for i, (lab, on) in enumerate(perms):
    ry = 286 + i * 54
    txt(d, (36, ry + 27), lab, 14.5, False, C["text"], anchor="lm")
    switch(d, 336, ry + 27, on)
    if i < len(perms) - 1:
        d.line([dp(36), dp(ry + 54), dp(340), dp(ry + 54)], fill=hx(C["divider"]), width=dp(1))
print(save(im, "16-staff"))
