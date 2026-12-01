import sys, os; sys.path.insert(0, os.path.dirname(__file__))
from soft import *
from screens_util import group_card, field_card

# =============================================================== CASH DRAWER
im, d = canvas()
status_bar(d)
top_bar(d, "Cash drawer", back=True, y=54)
card(im, (20, 100, 373, 224), 20); d = ImageDraw.Draw(im)
txt(d, (40, 118), "EXPECTED IN DRAWER", 10.5, True, C["section"])
txt(d, (40, 136), "Rs 18,420", 30, True, C["text"])
rr(d, (252, 132, 353, 160), 14, fill=hx(C["green_bg"]))
txt(d, (302, 146), "Balanced", 10.5, True, C["green"], anchor="mm")
d.line([dp(40), dp(172), dp(353), dp(172)], fill=hx(C["divider"]), width=dp(1))
for i, (k, v) in enumerate((("Opening float", "5,000"), ("Cash sales", "17,240"), ("Cash out", "\u22123,820"))):
    x = 40 + i * 106
    txt(d, (x, 186), k, 10.5, False, C["text3"])
    txt(d, (x, 202), v, 14.5, True, C["text"])
section_label(d, 24, 246, "Movements")
mov = [("Petty \u2014 tea and snacks", "\u2212450", C["rose"]),
       ("Owner top-up", "+2,000", C["green"]),
       ("Printer paper", "\u22121,650", C["rose"]),
       ("Sale ARP-0001", "+2,480", C["green"])]
for i, (note, amt, tone) in enumerate(mov):
    y = 266 + i * 66
    card(im, (20, y, 373, y + 54), 20); d = ImageDraw.Draw(im)
    tile(d, 36, y + 9, 36, C["green_bg"] if tone == C["green"] else C["rose_bg"],
         tone, icon=g_plus if tone == C["green"] else g_minus, r=12)
    txt(d, (84, y + 27), note, 14, False, C["text"], anchor="lm")
    txt(d, (353, y + 27), amt, 14.5, True, tone, anchor="rm")
rr(d, (20, 789, 373, 841), 26, fill=hx(C["primary"]))
txt(d, (196, 815), "Close shift & count", 15.5, True, "#FFFFFF", anchor="mm")
print(save(im, "17-cash-drawer"))

# =============================================================== SETTINGS
im, d = canvas()
status_bar(d)
txt(d, (20, 54), "Settings", 21, True, C["text"])
search_field(d, (20, 96, 373, 140), "Search settings")
section_label(d, 24, 160, "Shop")
y = field_card(im, 180, [("Business name", "Devi Bangles", "field"),
                         ("Address", "142 Main St, Kalmunai", "field"),
                         ("Currency", "Rs.", "field"),
                         ("Tax rate", "0%", "field")])
section_label(d, 24, y + 16, "Bill footer")
y = field_card(im, y + 36, [("Name on bill", "Devi Bangles", "field"),
                            ("Thank you message", "Come again!", "field")])
section_label(d, 24, y + 16, "Data")
y = field_card(im, y + 36, [("Backup now", None, "field"),
                            ("Google Drive", "On", "field"),
                            ("Restore from backup", None, "field")])
tab_bar(im, [("Home", g_home, False), ("Products", g_box, False), ("SCAN", None, False),
             ("Sales", g_receipt, False), ("Manage", g_grid, False)])
print(save(im, "18-settings"))

# =============================================================== PRINTER
im, d = canvas()
status_bar(d)
top_bar(d, "Printer", back=True, y=54)
card(im, (20, 100, 373, 184), 20); d = ImageDraw.Draw(im)
tile(d, 36, 114, 48, C["green_bg"], C["green"], icon=g_printer, r=16)
txt(d, (104, 120), "Connected", 17, True, C["green"])
txt(d, (104, 146), "Xprinter XP-58", 13, False, C["text"])
txt(d, (104, 164), "Bluetooth \u00b7 paper OK", 11.5, False, C["text3"])
circle(d, 344, 138, 5, fill=hx(C["green"]))
section_label(d, 24, 206, "Paper")
y = field_card(im, 226, [("Width", "58 mm", "field"),
                         ("Characters per line", "32", "field"),
                         ("Cut after print", "Off", "field")])
section_label(d, 24, y + 16, "Paired printers")
card(im, (20, y + 36, 373, y + 150), 20); d = ImageDraw.Draw(im)
for i, (n, st, on) in enumerate((("Xprinter XP-58", "Paired \u00b7 online", True),
                                 ("MPT-II", "Not connected", False))):
    ry = y + 40 + i * 56
    txt(d, (36, ry + 14), n, 14.5, True, C["text"])
    txt(d, (36, ry + 36), st, 11.5, False, C["green"] if on else C["text3"])
    circle(d, 344, ry + 26, 12, fill=hx(C["primary"] if on else "#F4F4F7"))
    if on: d.line([dp(339), dp(ry+26), dp(343), dp(ry+30)], fill=hx("#FFFFFF"), width=dp(2)); d.line([dp(343), dp(ry+30), dp(350), dp(ry+21)], fill=hx("#FFFFFF"), width=dp(2))
rr(d, (20, 789, 373, 841), 26, fill=hx(C["primary"]))
txt(d, (196, 815), "Print a test receipt", 15.5, True, "#FFFFFF", anchor="mm")
print(save(im, "19-printer"))

# =============================================================== SCANNER
im, d = canvas(bg="#101116")
status_bar(d, time_s="5:19", dark=False)
g_back(d, 26, 66, 6, "#FFFFFF"); txt(d, (46, 54), "Scan", 21, True, "#FFFFFF")
for cx, cy, sx, sy in ((70, 250, 1, 1), (323, 250, -1, 1), (70, 470, 1, -1), (323, 470, -1, -1)):
    d.line([dp(cx), dp(cy), dp(cx + sx * 40), dp(cy)], fill=hx("#8B93FF"), width=dp(3))
    d.line([dp(cx), dp(cy), dp(cx), dp(cy + sy * 40)], fill=hx("#8B93FF"), width=dp(3))
d.line([dp(70), dp(360), dp(323), dp(360)], fill=hx("#8B93FF"), width=dp(2))
txt(d, (196, 520), "Point at a barcode", 17, True, "#FFFFFF", anchor="ma")
txt(d, (196, 548), "It scans on its own", 13, False, "#8E90A0", anchor="ma")
rr(d, (20, 640, 373, 690), 25, fill=hx("#1C1D24"))
txt(d, (44, 665), "890123456\u2026", 14, False, "#8E90A0", anchor="lm")
rr(d, (300, 650, 363, 680), 15, fill=hx(C["primary"]))
txt(d, (331, 665), "Find", 13, True, "#FFFFFF", anchor="mm")
for i, (lab, cx) in enumerate((("Torch", 88), ("Keyboard", 196), ("Cancel", 304))):
    circle(d, cx, 758, 26, fill=hx("#1C1D24"))
    txt(d, (cx, 758), lab[0], 14, True, "#FFFFFF", anchor="mm")
    txt(d, (cx, 800), lab, 10, False, "#8E90A0", anchor="mm")
print(save(im, "20-scanner"))

# =============================================================== SIGN IN
im, d = canvas()
status_bar(d)
circle(d, 196, 180, 40, fill=hx(C["primary_soft"]))
txt(d, (196, 180), "D", 26, True, C["primary"], anchor="mm")
txt(d, (196, 252), "Devi Bangles", 24, True, C["text"], anchor="mm")
txt(d, (196, 286), "Who is using the till?", 14, False, C["text2"], anchor="mm")
card(im, (20, 318, 373, 434), 20); d = ImageDraw.Draw(im)
tile(d, 36, 332, 44, C["primary"], "#FFFFFF", glyph="I", r=14)
txt(d, (92, 338), "Ihshan Perera", 15, True, C["text"])
txt(d, (92, 360), "Owner", 11.5, False, C["text2"])
rr(d, (92, 382, 146, 404), 11, fill=hx(C["primary_soft"]))
txt(d, (119, 393), "PIN 4 digits", 9.5, True, C["primary"], anchor="mm")
d.line([dp(36), dp(418), dp(340), dp(418)], fill=hx(C["divider"]), width=dp(1))
tile(d, 36, 436, 44, C["slate_bg"], C["slate"], glyph="N", r=14)
txt(d, (92, 442), "Nimali Perera", 15, False, C["text"])
txt(d, (92, 464), "Cashier", 11.5, False, C["text3"])
txt(d, (196, 522), "Enter PIN", 12.5, False, C["text3"], anchor="ma")
for i in range(4):
    circle(d, 152 + i * 28, 550, 7, fill=hx(C["primary"] if i < 2 else "#DCDDE3"))
keys = ["1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", "DEL"]
for i, k in enumerate(keys):
    if not k: continue
    cx, cy = 118 + (i % 3) * 78, 610 + (i // 3) * 62
    circle(d, cx, cy, 27, fill=hx(C["card"]))
    if k == "DEL":
        d.line([dp(cx-6), dp(cy+5), dp(cx+6), dp(cy+5)], fill=hx(C["text"]), width=dp(2))
        for j in range(3): d.line([dp(cx-5+j*5), dp(cy+5), dp(cx-3+j*5), dp(cy-2)], fill=hx(C["text"]), width=dp(1.6))
    else:
        txt(d, (cx, cy), k, 21, True, C["text"], anchor="mm")
print(save(im, "21-sign-in"))

# =============================================================== ITEM EDITOR
im, d = canvas()
status_bar(d)
top_bar(d, "Edit item", back=True, y=54)
card(im, (20, 100, 373, 244), 20, fill="#F4F4F7"); d = ImageDraw.Draw(im)
circle(d, 196, 158, 30, fill=hx(C["primary_soft"]))
g_box(d, 196, 158, 12, C["primary"])
rr(d, (146, 198, 246, 226), 14, fill=hx(C["card"]))
txt(d, (196, 212), "Change photo", 11.5, True, C["primary"], anchor="mm")
y = field_card(im, 258, [("Product name", "Ear Rings", "field"),
                         ("Barcode", "8901234567890", "field"),
                         ("Selling price", "Rs 650.00", "field"),
                         ("Cost price", "Rs 420.00", "field"),
                         ("Stock on hand", "51", "field"),
                         ("Low stock alert", "10", "field")])
card(im, (20, y + 16, 373, y + 70), 20); d = ImageDraw.Draw(im)
txt(d, (36, y + 43), "Track stock for this item", 14.5, False, C["text"], anchor="lm")
switch(d, 336, y + 43, True)
rr(d, (20, 789, 373, 841), 26, fill=hx(C["primary"]))
txt(d, (196, 815), "Save changes", 15.5, True, "#FFFFFF", anchor="mm")
print(save(im, "22-item-editor"))
