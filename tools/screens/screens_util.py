import sys, os; sys.path.insert(0, os.path.dirname(__file__))
from soft import *

def group_card(im, y, rows, h_row=54):
    n = len(rows)
    card(im, (20, y, 373, y + n * h_row + 8), 20)
    d = ImageDraw.Draw(im)
    for i, (ic, bg, fg, title, sub, trail, danger) in enumerate(rows):
        ry = y + 4 + i * h_row
        if ic: tile(d, 36, ry + 9, 36, bg, fg, icon=ic, r=12)
        tx = 84 if ic else 36
        txt(d, (tx, ry + (23 if sub else 16)), title, 14.5, True,
            C["rose"] if danger else C["text"])
        if sub: txt(d, (tx, ry + 40), sub, 11.5, False, C["text2"])
        if trail == "chevron": g_chevron(d, 352, ry + 25, 5, "#C8CAD4", 2)
        elif trail: txt(d, (352, ry + 27), trail, 13.5, False, C["text3"], anchor="rm")
        if i < n - 1:
            d.line([dp(tx), dp(ry + h_row), dp(340), dp(ry + h_row)],
                   fill=hx(C["divider"]), width=dp(1))
    return y + n * h_row + 8

def field_card(im, y, fields, h_row=50):
    """Rows of label + grey value, like the settings screen."""
    n = len(fields)
    card(im, (20, y, 373, y + n * h_row + 8), 20)
    d = ImageDraw.Draw(im)
    for i, (k, v, kind) in enumerate(fields):
        ry = y + 4 + i * h_row
        txt(d, (36, ry + 25), k, 14.5, False, C["text"], anchor="lm")
        if kind == "switch":
            switch(d, 336, ry + 25, v)
        elif v:
            txt(d, (346, ry + 25), v, 14, False, C["text3"], anchor="rm")
            g_chevron(d, 358, ry + 25, 4.5, "#C8CAD4", 2)
        if i < n - 1:
            d.line([dp(36), dp(ry + h_row), dp(340), dp(ry + h_row)],
                   fill=hx(C["divider"]), width=dp(1))
    return y + n * h_row + 8
