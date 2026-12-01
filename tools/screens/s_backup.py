import sys, os; sys.path.insert(0, os.path.dirname(__file__))
from soft import *
from parts import draw_cart, scrim

# =============================================================== BACKUP (ref)
im, d = canvas()
status_bar(d)
top_bar(d, "Books", back=True, y=54)

card(im, (20, 96, 373, 236), 20); d = ImageDraw.Draw(im)
tile(d, 40, 118, 48, C["rose_bg"], C["rose"], icon=g_shield, r=16)
txt(d, (104, 122), "Not backed up yet", 18, True, C["text"])
txt(d, (104, 152), "If this phone is lost or reset, your data", 12.5, False, C["text2"])
txt(d, (104, 170), "goes with it.", 12.5, False, C["text2"])
rr(d, (40, 192, 353, 226), 17, fill=hx(C["primary"]))
g_upload(d, 128, 209, 7, "#FFFFFF")
txt(d, (150, 209), "Back up to Google Drive", 14, True, "#FFFFFF", anchor="lm")

section_label(d, 24, 258, "Back up")
card(im, (20, 278, 373, 396), 20); d = ImageDraw.Draw(im)
for i, (ic, title, sub) in enumerate((
        (g_upload, "Back up to Google Drive", "Connect your Google account \u2014 private to you"),
        (g_download, "Save a backup file", "Files, Drive, WhatsApp or email \u00b7 last \u2026"))):
    ry = 278 + 4 + i * 56
    tile(d, 36, ry + 10, 36, C["primary_soft"], C["primary"], icon=ic, r=12)
    txt(d, (84, ry + 12), title, 14.5, True, C["text"])
    txt(d, (84, ry + 34), sub, 11.5, False, C["text2"])
    g_chevron(d, 352, ry + 26, 5, "#C8CAD4", 2)
    if i == 0: d.line([dp(84), dp(ry + 56), dp(340), dp(ry + 56)], fill=hx(C["divider"]), width=dp(1))

section_label(d, 24, 418, "Restore")
card(im, (20, 438, 373, 556), 20); d = ImageDraw.Draw(im)
for i, (ic, title, sub) in enumerate((
        (g_download, "Restore from a file", "Pick a .khazana backup file"),
        (g_cloud, "Restore from Google Drive", "Pick one of your Google Drive backups"))):
    ry = 438 + 4 + i * 56
    tile(d, 36, ry + 10, 36, C["primary_soft"], C["primary"], icon=ic, r=12)
    txt(d, (84, ry + 12), title, 14.5, True, C["text"])
    txt(d, (84, ry + 34), sub, 11.5, False, C["text2"])
    g_chevron(d, 352, ry + 26, 5, "#C8CAD4", 2)
    if i == 0: d.line([dp(84), dp(ry + 56), dp(340), dp(ry + 56)], fill=hx(C["divider"]), width=dp(1))

section_label(d, 24, 578, "Automatic")
card(im, (20, 598, 373, 716), 20); d = ImageDraw.Draw(im)
for i, (ic, title, sub, on) in enumerate((
        (g_clock, "Daily restore point", "Keeps the last 7 days on this phone", True),
        (g_upload, "Daily Google Drive backup", "Back up to Drive once to turn this on", False))):
    ry = 598 + 4 + i * 56
    dim = not on and i == 1
    tile(d, 36, ry + 10, 36, C["primary_soft"], C["primary"], icon=ic, r=12)
    txt(d, (84, ry + 12), title, 14.5, not dim, C["text3"] if dim else C["text"])
    txt(d, (84, ry + 34), sub, 11.5, False, C["text3"] if dim else C["text2"])
    switch(d, 340, ry + 26, on)
    if i == 0: d.line([dp(84), dp(ry + 56), dp(340), dp(ry + 56)], fill=hx(C["divider"]), width=dp(1))
print(save(im, "09-backup"))

# =============================================================== PAYMENT SHEET
im, d = canvas()
draw_cart(im)
d = scrim(im, 118)
rr(d, (0, 470, 393, 873), 28, fill=hx(C["card"]))
rr(d, (172, 482, 221, 487), 3, fill=hx("#D9DAE1"))
txt(d, (20, 506), "How did they pay?", 21, True, C["text"])
txt(d, (20, 540), "Pick Cash, UPI or Card. Add a customer", 13.5, False, C["text2"])
txt(d, (20, 560), "above to keep their bills and dues.", 13.5, False, C["text2"])
rr(d, (20, 592, 373, 638), 23, fill=hx(C["primary"]))
txt(d, (196, 615), "Next", 15, True, "#FFFFFF", anchor="mm")
g_arrow(d, 236, 615, 6, "#FFFFFF")
txt(d, (24, 754), "Payment method", 11, True, C["section"])
modes = [("Cash", g_receipt, True), ("Card", g_grid, False), ("QR Pay", g_scan, False), ("Transfer", g_wallet, False)]
x = 20
for name, ic, sel in modes:
    w = 14 + font(12, True).getlength(name) / SCALE + 26
    if sel:
        rr(d, (x, 774, x + w, 816), 21, fill=hx(C["primary"]))
        ic(d, x + 16, 795, 6.5, "#FFFFFF")
        txt(d, (x + 30, 795), name, 12, True, "#FFFFFF", anchor="lm")
    else:
        rr(d, (x, 774, x + w, 816), 21, fill=hx(C["card"]), outline=hx(C["outline"]), w=1.5)
        ic(d, x + 16, 795, 6.5, C["text2"])
        txt(d, (x + 30, 795), name, 12, True, C["text"], anchor="lm")
    x += w + 7
print(save(im, "10-payment-sheet"))

# =============================================================== SALE DONE
im, d = canvas()
status_bar(d)
top_bar(d, "KHZ-0001", back=True, y=54)
circle(d, 196, 190, 40, fill=hx(C["green_bg"]))
d.line([dp(180), dp(190), dp(192), dp(202)], fill=hx(C["green"]), width=dp(4))
d.line([dp(192), dp(202), dp(214), dp(178)], fill=hx(C["green"]), width=dp(4))
txt(d, (196, 254), "Sale complete", 24, True, C["text"], anchor="ma")
txt(d, (196, 288), "Rs 650.00", 30, True, C["text"], anchor="ma")
txt(d, (196, 330), "Cash Rs 450 + Card Rs 200", 13, False, C["text2"], anchor="ma")
card(im, (20, 366, 373, 486), 20); d = ImageDraw.Draw(im)
for i, (k, v, tone) in enumerate((("Subtotal", "Rs 650.00", C["text"]),
                                 ("Cash", "Rs 450.00", C["text"]),
                                 ("Card", "Rs 200.00", C["text"]))):
    txt(d, (40, 388 + i * 30), k, 14, False, C["text2"], anchor="lm")
    txt(d, (353, 388 + i * 30), v, 14, True, tone, anchor="rm")
card(im, (20, 500, 373, 556), 20); d = ImageDraw.Draw(im)
tile(d, 36, 513, 30, C["primary_soft"], C["primary"], icon=g_plus, r=15)
txt(d, (80, 528), "Start a new bill", 15, True, C["text"], anchor="lm")
g_chevron(d, 350, 528, 5, C["text2"], 2)
bottom_bar(im, [("Share receipt", False, 0.46, g_share), ("Print", True, 0.54, g_printer)])
print(save(im, "11-sale-complete"))
