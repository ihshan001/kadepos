import sys, os; sys.path.insert(0, os.path.dirname(__file__))
from soft import *
from parts import scrim

def group_card(im, y, rows, h_row=54, pad=12):
    """A grouped white card of rows: (icon, bg, fg, title, sub, trailing)."""
    n = len(rows)
    card(im, (20, y, 373, y + n * h_row + 8), 20)
    d = ImageDraw.Draw(im)
    for i, r in enumerate(rows):
        ic, bg, fg, title, sub, trail, danger = r
        ry = y + 4 + i * h_row
        tile(d, 36, ry + 9, 36, bg, fg, icon=ic, r=12)
        txt(d, (84, ry + (23 if sub else 16)), title, 14.5, True,
            C["rose"] if danger else C["text"])
        if sub: txt(d, (84, ry + 40), sub, 11.5, False, C["text2"])
        if trail == "chevron": g_chevron(d, 352, ry + h_row / 2 - 4, 5, "#C8CAD4", 2)
        elif trail: txt(d, (352, ry + h_row / 2 - 4), trail, 13.5, False, C["text3"], anchor="rm")
        if i < n - 1:
            d.line([dp(84), dp(ry + h_row), dp(340), dp(ry + h_row)], fill=hx(C["divider"]), width=dp(1))
    return y + n * h_row + 8

# =============================================================== HOME
im, d = canvas()
status_bar(d)
txt(d, (20, 52), "Devi Bangles", 21, True, C["text"])
txt(d, (20, 82), "Kalmunai \u00b7 Open", 12.5, False, C["text3"])
for cx, ic in ((299, g_bell), (345, g_chart)):
    circle(d, cx, 66, 18, fill=hx(C["card"])); ic(d, cx, 66, 7.5, C["text2"])

card(im, (20, 108, 373, 236), 20); d = ImageDraw.Draw(im)
txt(d, (40, 126), "TODAY'S SALES", 10.5, True, C["section"])
txt(d, (40, 146), "Rs 28,450", 30, True, C["text"])
rr(d, (252, 140, 353, 168), 14, fill=hx(C["green_bg"]))
txt(d, (302, 154), "+12% vs yesterday", 10.5, True, C["green"], anchor="mm")
d.line([dp(40), dp(182), dp(353), dp(182)], fill=hx(C["divider"]), width=dp(1))
for i, (v, k) in enumerate((("24", "Bills"), ("61", "Items"), ("Rs 1,185", "Average"))):
    x = 40 + i * 106
    txt(d, (x, 196), v, 17, True, C["text"])
    txt(d, (x, 220), k, 10.5, False, C["text3"])

txt(d, (20, 258), "Quick actions", 15.5, True, C["text"])
qs = [(g_plus, "New bill", C["primary"], C["primary_soft"]),
      (g_scan, "Scan", C["teal"], C["teal_bg"]),
      (g_receipt, "Sales", C["amber"], C["amber_bg"]),
      (g_chart, "Reports", C["violet"], C["violet_bg"])]
for i, (ic, lab, fg, bg) in enumerate(qs):
    x = 20 + i * 90
    card(im, (x, 288, x + 78, 376), 18); d = ImageDraw.Draw(im)
    tile(d, x + 21, 302, 36, bg, fg, icon=ic, r=12)
    txt(d, (x + 39, 356), lab, 11.5, True, C["text"], anchor="mm")

txt(d, (20, 396), "Needs attention", 15.5, True, C["text"])
txt(d, (353, 400), "See all", 12.5, True, C["primary"], anchor="ra")
y = group_card(im, 412, [
    (g_box, C["amber_bg"], C["amber"], "9W LED Bulb is low", "4 left \u00b7 sold 12 today", "chevron", False),
    (g_box, C["rose_bg"], C["rose"], "AA Alkaline is out", "0 left \u00b7 was 81", "chevron", False),
    (g_wallet, C["violet_bg"], C["violet"], "Nimal owes Rs 5,200", "12 days since payment", "chevron", False)], h_row=58)
txt(d, (20, y + 18), "Recent bills", 15.5, True, C["text"])
txt(d, (353, y + 22), "See all", 12.5, True, C["primary"], anchor="ra")
group_card(im, y + 40, [
    (g_receipt, C["primary_soft"], C["primary"], "KHZ-0001 \u00b7 Walk-in", "5:19 AM \u00b7 Cash + Card", "Rs 650", False),
    (g_receipt, C["slate_bg"], C["slate"], "KHZ-0000 \u00b7 Nimal", "Yesterday \u00b7 Credit", "Rs 2,480", False)], h_row=54)

tab_bar(im, [("Home", g_home, True), ("Products", g_box, False), ("SCAN", None, False),
             ("Sales", g_receipt, False), ("Manage", g_grid, False)])
print(save(im, "06-home"))

# =============================================================== SALES
im, d = canvas()
status_bar(d)
txt(d, (20, 54), "Sales", 21, True, C["text"])
for cx, ic in ((303, g_search), (351, g_chart)):
    circle(d, cx, 65, 18, fill=hx(C["card"])); ic(d, cx, 65, 7.5, C["text2"])
seg_control(d, (20, 100, 373, 142), ("Today", "Week", "All"), 0)
section_label(d, 24, 162, "Today")
txt(d, (353, 158), "Rs 28,450", 13.5, True, C["text"], anchor="ra")
bills = [("KHZ-0001", "Walk-in", "5:19 AM", "Rs 650.00", "Split", C["primary"], C["primary_soft"]),
         ("KHZ-0000", "Nimal Fernando", "Yesterday", "Rs 2,480.00", "Credit", C["amber"], C["amber_bg"]),
         ("INV-0024", "Fathima Rizwan", "Yesterday", "Rs 5,900.00", "Cash", C["green"], C["green_bg"]),
         ("INV-0023", "Walk-in", "Yesterday", "Rs 1,650.00", "Card", C["sky"], C["sky_bg"]),
         ("INV-0022", "Kumara Silva", "Nov 29", "Rs 3,120.00", "Cash", C["green"], C["green_bg"]),
         ("INV-0021", "Walk-in", "Nov 29", "Rs 380.00", "Cash", C["green"], C["green_bg"])]
for i, (code, who, when, amt, mode, fg, bg) in enumerate(bills):
    y = 182 + i * 74
    card(im, (20, y, 373, y + 62), 20); d = ImageDraw.Draw(im)
    tile(d, 36, y + 11, 40, bg, fg, icon=g_receipt if i else g_box)
    txt(d, (90, y + 12), code, 14.5, True, C["text"])
    txt(d, (90, y + 34), who + " \u00b7 " + when, 11.5, False, C["text3"])
    txt(d, (353, y + 16), amt, 14.5, True, C["text"], anchor="ra")
    rr(d, (300, y + 36, 353, y + 56), 10, fill=hx(bg))
    txt(d, (326, y + 46), mode, 10, True, fg, anchor="mm")
print(save(im, "07-sales"))

# =============================================================== MANAGE
im, d = canvas()
status_bar(d)
txt(d, (20, 54), "Manage", 21, True, C["text"])
circle(d, 351, 65, 18, fill=hx(C["card"])); g_bell(d, 351, 65, 8, C["text2"])
card(im, (20, 100, 373, 168), 20); d = ImageDraw.Draw(im)
tile(d, 36, 116, 40, C["primary_soft"], C["primary"], glyph="D", r=20)
txt(d, (90, 118), "Devi Bangles", 16, True, C["text"])
txt(d, (90, 140), "Ihshan \u00b7 Owner", 12.5, False, C["text2"])
g_chevron(d, 352, 134, 5, "#C8CAD4", 2)
section_label(d, 24, 186, "Money")
y = group_card(im, 206, [
    (g_wallet, C["amber_bg"], C["amber"], "Credit book", "4 customers owe you", "Rs 12,340", False),
    (g_receipt, C["sky_bg"], C["sky"], "Expenses", "December", "Rs 34,700", False),
    (g_box, C["violet_bg"], C["violet"], "Cash drawer", "Open \u00b7 shift 08:00", "chevron", False)])
section_label(d, 24, y + 16, "Stock")
y = group_card(im, y + 34, [
    (g_box, C["amber_bg"], C["amber"], "Low stock", "6 items need restocking", "chevron", False),
    (g_tag, C["teal_bg"], C["teal"], "Suppliers", "3 suppliers", "chevron", False),
    (g_list, C["slate_bg"], C["slate"], "Purchases", "2 bills due", "chevron", False)])
section_label(d, 24, y + 16, "Shop")
group_card(im, y + 34, [
    (g_user, C["violet_bg"], C["violet"], "Staff", "2 people", "chevron", False),
    (g_cloud, C["primary_soft"], C["primary"], "Backup", "Not backed up yet", "chevron", False),
    (g_printer, C["slate_bg"], C["slate"], "Printer", "Xprinter XP-58", "chevron", False)])
tab_bar(im, [("Home", g_home, False), ("Products", g_box, False), ("SCAN", None, False),
             ("Sales", g_receipt, False), ("Manage", g_grid, True)])
print(save(im, "08-manage"))
