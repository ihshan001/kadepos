"""KadePOS design system, measured from real device captures.

Tokens sampled pixel-by-pixel from 1080x2400 screenshots.
Scale 2.748 px/dp -> canvas 393 x 873 dp -> 1080 x 2400 px, matching the device.
"""
from PIL import Image, ImageDraw, ImageFont, ImageFilter
import os

SCALE = 1080 / 393.0
W_DP, H_DP = 393, 873

def dp(v): return int(round(v * SCALE))
def px(v): return v / SCALE

FR = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
FB = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
def font(sz, bold=False):
    return ImageFont.truetype(FB if bold else FR, dp(sz))
def hx(h):
    h = h.lstrip("#"); return tuple(int(h[i:i+2], 16) for i in (0, 2, 4))

C = dict(
    bg="#F6F6F6", card="#FFFFFF",
    primary="#4953CF", primary_dark="#3A43B5", primary_soft="#E8E9FB",
    text="#1E1E1E", text2="#6A6D7C", text3="#9A9DA8", section="#8A8D99",
    divider="#F0F0F3", outline="#E2E3EA",
    green="#2E9E5B", green_bg="#E5F6EC",
    amber="#D99A2B", amber_bg="#FEF6E9",
    rose="#E5484D", rose_bg="#FDE8E8",
    sky="#2F80ED", sky_bg="#E6F1FE",
    violet="#8B5CF6", violet_bg="#F1ECFE",
    teal="#159C93", teal_bg="#E3F6F4",
    slate="#5A5F6E", slate_bg="#EDEEF2",
)

def canvas(bg=None):
    im = Image.new("RGB", (dp(W_DP), dp(H_DP)), hx(bg or C["bg"]))
    return im, ImageDraw.Draw(im)

def rr(d, box, r, fill=None, outline=None, w=1.5, width=None):
    if width is not None: w = width
    x0, y0, x1, y1 = [dp(v) for v in box]
    d.rounded_rectangle([x0, y0, x1, y1], radius=dp(r), fill=fill,
                        outline=outline, width=max(1, dp(w)) if outline else 0)

def txt(d, xy, s, size=15, bold=False, color=None, anchor="la"):
    d.text((dp(xy[0]), dp(xy[1])), s, font=font(size, bold),
           fill=hx(color or C["text"]), anchor=anchor)

def gap_text(d, xy, s, size=15, bold=False, color=None, anchor="la", sp=0):
    x, y = xy
    fnt = font(size, bold)
    if anchor[0] in ("m", "r"):
        total = sum(d.textlength(ch, font=fnt) + dp(sp) for ch in s) - dp(sp)
        if anchor[0] == "m": x -= px(total) / 2
        else: x -= px(total)
    for ch in s:
        d.text((dp(x), dp(y)), ch, font=fnt, fill=hx(color or C["section"]),
               anchor="l" + ("m" if anchor[1] == "m" else "a"))
        x += px(d.textlength(ch, font=fnt)) + sp

def shadow(im, box, r, blur=18, alpha=14, dy=4):
    layer = Image.new("RGBA", im.size, (0, 0, 0, 0))
    x0, y0, x1, y1 = [dp(v) for v in box]
    ImageDraw.Draw(layer).rounded_rectangle(
        [x0, y0 + dp(dy), x1, y1 + dp(dy)], radius=dp(r), fill=(0, 0, 0, alpha))
    layer = layer.filter(ImageFilter.GaussianBlur(dp(blur) / 2))
    im.paste(layer, (0, 0), layer)

def card(img, box, r=20, fill=None, sh=True, alpha=14):
    if sh: shadow(img, box, r, alpha=alpha)
    d = ImageDraw.Draw(img)
    rr(d, box, r, fill=hx(fill or C["card"]))
    return d

def circle(d, cx, cy, r, fill=None, outline=None, w=1.5, width=None):
    ww = width if width is not None else w
    d.ellipse([dp(cx - r), dp(cy - r), dp(cx + r), dp(cy + r)], fill=fill,
              outline=outline, width=max(1, dp(ww)) if outline else 0)

def tile(d, x, y, s, bg, fg, glyph=None, size=None, icon=None, r=14):
    rr(d, (x, y, x + s, y + s), r, fill=hx(bg))
    cx, cy = x + s / 2, y + s / 2
    if glyph: txt(d, (cx, cy), glyph, size or s * 0.42, True, fg, anchor="mm")
    if icon: icon(d, cx, cy, s * 0.26, fg)

def status_bar(d, time_s="5:19", dark=True):
    col = C["text"] if dark else "#FFFFFF"
    txt(d, (20, 16), time_s, 13, True, col)
    for i in range(3):
        circle(d, 66 + i * 14, 22, 4.2, fill=hx(col))
    txt(d, (114, 16), "\u00b7\u00b7\u00b7", 13, True, col)
    for i, h in enumerate((3.5, 6, 8.5, 11)):
        rr(d, (268 + i * 5.5, 28 - h, 271.5 + i * 5.5, 28), 1, fill=hx(col))
    d.arc([dp(297), dp(14), dp(311), dp(28)], 200, 340, fill=hx(col), width=dp(1.8))
    rr(d, (317, 17, 340, 30), 3.5, fill=hx(col))
    rr(d, (319, 19, 331, 28), 2, fill=hx(C["bg"]))
    rr(d, (341, 21, 343.5, 26), 1.5, fill=hx(col))
    txt(d, (372, 16), "56%", 12.5, False, col, anchor="ra")

def top_bar(d, title, back=False, badge=None, y=54):
    if back:
        g_back(d, 24, y + 12, 6); tx = 44
    else:
        tx = 20
    txt(d, (tx, y), title, 21, True, C["text"])
    x = tx + font(21, True).getlength(title) / SCALE + 10
    if badge is not None:
        circle(d, x + 9, y + 11, 9, fill=hx(C["primary_soft"]))
        txt(d, (x + 9, y + 11), str(badge), 11, True, C["primary"], anchor="mm")
    return y + 34

def search_field(d, box, placeholder, trailing=None):
    rr(d, box, (box[3] - box[1]) / 2, fill=hx(C["card"]))
    cy = (box[1] + box[3]) / 2
    g_search(d, box[0] + 20, cy, 7, C["text3"])
    txt(d, (box[0] + 36, cy), placeholder, 14.5, False, C["text3"], anchor="lm")
    if trailing: trailing(box[2] - 20, cy)

def seg_control(d, box, labels, sel=0):
    rr(d, box, (box[3] - box[1]) / 2, fill=hx("#EFEFF3"))
    n = len(labels); iw = (box[2] - box[0]) / n
    rr(d, (box[0] + 3, box[1] + 3, box[0] + iw - 3, box[3] - 3),
       (box[3] - box[1]) / 2 - 3, fill=hx(C["card"]))
    for i, lab in enumerate(labels):
        txt(d, (box[0] + iw * (i + 0.5), (box[1] + box[3]) / 2), lab, 14, i == sel,
            C["primary"] if i == sel else C["text2"], anchor="mm")

def section_label(d, x, y, s):
    gap_text(d, (x, y), s.upper(), 11, True, C["section"], sp=1.1)

def pill_button(d, box, label, filled=True, icon=None, size=15):
    r = (box[3] - box[1]) / 2
    if filled:
        rr(d, box, r, fill=hx(C["primary"])); col = "#FFFFFF"
    else:
        rr(d, box, r, fill=hx(C["card"]), outline=hx(C["outline"]), w=1.5)
        col = C["primary"]
    cy = (box[1] + box[3]) / 2; cx = (box[0] + box[2]) / 2
    wl = font(size, True).getlength(label) / SCALE
    wic = 22 if icon else 0
    ix = cx - (wl + wic) / 2
    if icon:
        icon(d, ix + 6, cy, 7, col); ix += wic
    txt(d, (ix, cy), label, size, True, col, anchor="lm")

def bottom_bar(img, buttons, y=789, h=52):
    d = ImageDraw.Draw(img)
    n = len(buttons); m, gap = 20, 12
    avail = W_DP - m * 2 - gap * (n - 1)
    ws = [avail * b[2] for b in buttons]
    x = m
    for i, b in enumerate(buttons):
        icon = b[3] if len(b) > 3 else None
        pill_button(d, (x, y, x + ws[i], y + h), b[0], b[1], icon)
        x += ws[i] + gap

def tab_bar(img, items, y=790, h=60, raised=True):
    d = ImageDraw.Draw(img)
    shadow(img, (16, y, W_DP - 16, y + h), h / 2, blur=22, alpha=26, dy=6)
    d = ImageDraw.Draw(img)
    rr(d, (16, y, W_DP - 16, y + h), h / 2, fill=hx(C["card"]))
    n = len(items); iw = (W_DP - 32) / n
    for i, (label, icon_fn, sel) in enumerate(items):
        cx = 16 + iw * (i + 0.5)
        if label == "SCAN" and raised: continue
        col = C["primary"] if sel else C["text3"]
        icon_fn(d, cx, y + 22, 8, col)
        txt(d, (cx, y + h - 13), label, 10.5, sel, col, anchor="mm")
    if raised:
        cx = W_DP / 2
        circle(d, cx, y + h / 2 - 2, 30, fill=hx(C["card"]))
        circle(d, cx, y + h / 2 - 2, 26, fill=hx(C["primary"]))
        g_scan(d, cx, y + h / 2 - 2, 9, "#FFFFFF")

def cart_pill(img, y, total, h=56, label="View cart"):
    d = ImageDraw.Draw(img)
    x0, x1 = 20, W_DP - 20
    shadow(img, (x0, y, x1, y + h), h / 2, blur=20, alpha=40, dy=6)
    d = ImageDraw.Draw(img)
    rr(d, (x0, y, x1, y + h), h / 2, fill=hx(C["primary"]))
    cy = y + h / 2
    circle(d, x0 + 30, cy, 16, fill=hx("#FFFFFF"))
    g_box(d, x0 + 30, cy, 8, C["primary"])
    txt(d, (x0 + 56, cy), label, 15.5, True, "#FFFFFF", anchor="lm")
    rr(d, (x1 - 128, y + 10, x1 - 12, y + h - 10), (h - 20) / 2, fill=hx("#FFFFFF"))
    txt(d, (x1 - 74, cy), total, 15, True, C["primary"], anchor="mm")
    g_chevron(d, x1 - 32, cy, 5.5, C["primary"], 2)

def g_search(d, cx, cy, s=8, col=None):
    c = hx(col or C["text3"])
    d.ellipse([dp(cx-s), dp(cy-s), dp(cx+s), dp(cy+s)], outline=c, width=dp(1.9))
    d.line([dp(cx+s*0.72), dp(cy+s*0.72), dp(cx+s*1.7), dp(cy+s*1.7)], fill=c, width=dp(1.9))

def g_chevron(d, cx, cy, s=6, col=None, w=1.9):
    c = hx(col or "#B8BAC6")
    d.line([dp(cx-s*0.4), dp(cy-s*0.8), dp(cx+s*0.45), dp(cy)], fill=c, width=dp(w))
    d.line([dp(cx+s*0.45), dp(cy), dp(cx-s*0.4), dp(cy+s*0.8)], fill=c, width=dp(w))

def g_back(d, cx, cy, s=8, col=None):
    g_chevron(d, cx, cy, -s*1.5, col or C["text"], w=2.2)

def g_pause(d, cx, cy, s=8, col=None):
    c = hx(col or C["text2"])
    rr(d, (cx-s*0.55, cy-s*0.8, cx-s*0.1, cy+s*0.8), 1.5, fill=c)
    rr(d, (cx+s*0.1, cy-s*0.8, cx+s*0.55, cy+s*0.8), 1.5, fill=c)

def g_arrow(d, cx, cy, s=7, col=None):
    c = hx(col or C["primary"])
    d.line([dp(cx-s), dp(cy), dp(cx+s*0.85), dp(cy)], fill=c, width=dp(1.9))
    d.line([dp(cx+s*0.15), dp(cy-s*0.62), dp(cx+s*0.85), dp(cy)], fill=c, width=dp(1.9))
    d.line([dp(cx+s*0.15), dp(cy+s*0.62), dp(cx+s*0.85), dp(cy)], fill=c, width=dp(1.9))

def g_scan(d, cx, cy, s=9, col=None):
    c = hx(col or "#FFFFFF")
    for ax, ay in ((-1,-1),(1,-1),(-1,1),(1,1)):
        d.line([dp(cx+ax*s*0.45), dp(cy+ay*s), dp(cx+ax*s), dp(cy+ay*s)], fill=c, width=dp(2))
        d.line([dp(cx+ax*s), dp(cy+ay*s*0.45), dp(cx+ax*s), dp(cy+ay*s)], fill=c, width=dp(2))
    d.line([dp(cx-s*0.5), dp(cy), dp(cx+s*0.5), dp(cy)], fill=c, width=dp(2))

def g_box(d, cx, cy, s=8, col=None):
    c = hx(col or C["text"])
    d.polygon([(dp(cx),dp(cy-s)),(dp(cx+s*0.9),dp(cy-s*0.5)),(dp(cx+s*0.9),dp(cy+s*0.5)),
               (dp(cx),dp(cy+s)),(dp(cx-s*0.9),dp(cy+s*0.5)),(dp(cx-s*0.9),dp(cy-s*0.5))],
              outline=c, width=dp(1.6))

def g_plus(d, cx, cy, s=8, col=None, w=2.1):
    c = hx(col or C["text"])
    d.line([dp(cx-s), dp(cy), dp(cx+s), dp(cy)], fill=c, width=dp(w))
    d.line([dp(cx), dp(cy-s), dp(cx), dp(cy+s)], fill=c, width=dp(w))

def g_minus(d, cx, cy, s=8, col=None, w=2.1):
    d.line([dp(cx-s), dp(cy), dp(cx+s), dp(cy)], fill=hx(col or C["text"]), width=dp(w))

def g_home(d, cx, cy, s=9, col=None):
    c = hx(col or C["text3"])
    d.line([dp(cx-s), dp(cy-s*0.05), dp(cx), dp(cy-s*0.95)], fill=c, width=dp(1.9))
    d.line([dp(cx), dp(cy-s*0.95), dp(cx+s), dp(cy-s*0.05)], fill=c, width=dp(1.9))
    d.rectangle([dp(cx-s*0.66), dp(cy), dp(cx+s*0.66), dp(cy+s*0.9)], outline=c, width=dp(1.7))

def g_list(d, cx, cy, s=9, col=None):
    c = hx(col or C["text3"])
    for k in range(3):
        d.line([dp(cx-s), dp(cy-s*0.62+k*s*0.62), dp(cx+s), dp(cy-s*0.62+k*s*0.62)], fill=c, width=dp(1.9))

def g_grid(d, cx, cy, s=8, col=None):
    c = hx(col or C["text3"])
    for gx in (-1, 1):
        for gy in (-1, 1):
            rr(d, (cx+gx*s*0.55-s*0.42, cy+gy*s*0.55-s*0.42,
                   cx+gx*s*0.55+s*0.42, cy+gy*s*0.55+s*0.42), 2, fill=c)

def g_receipt(d, cx, cy, s=8, col=None):
    c = hx(col or C["text3"])
    rr(d, (cx-s*0.7, cy-s, cx+s*0.7, cy+s), 2, outline=c, w=1.6)
    for k in range(3):
        d.line([dp(cx-s*0.35), dp(cy-s*0.45+k*s*0.5), dp(cx+s*0.35), dp(cy-s*0.45+k*s*0.5)],
               fill=c, width=dp(1.4))

def g_trash(d, cx, cy, s=8, col=None):
    c = hx(col or C["text"])
    d.rectangle([dp(cx-s*0.6), dp(cy-s*0.5), dp(cx+s*0.6), dp(cy+s)], outline=c, width=dp(1.6))
    d.line([dp(cx-s*0.9), dp(cy-s*0.75), dp(cx+s*0.9), dp(cy-s*0.75)], fill=c, width=dp(1.6))

def g_cloud(d, cx, cy, s=9, col=None):
    c = hx(col or C["text3"])
    d.ellipse([dp(cx-s*0.9), dp(cy-s*0.35), dp(cx+s*0.15), dp(cy+s*0.55)], outline=c, width=dp(1.6))
    d.ellipse([dp(cx-s*0.25), dp(cy-s*0.85), dp(cx+s*0.7), dp(cy+s*0.4)], outline=c, width=dp(1.6))
    d.line([dp(cx-s*0.85), dp(cy+s*0.55), dp(cx+s*0.62), dp(cy+s*0.55)], fill=c, width=dp(1.6))

def g_upload(d, cx, cy, s=8, col=None):
    c = hx(col or C["primary"])
    d.line([dp(cx), dp(cy+s*0.5), dp(cx), dp(cy-s*0.7)], fill=c, width=dp(1.9))
    d.line([dp(cx-s*0.5), dp(cy-s*0.2), dp(cx), dp(cy-s*0.7)], fill=c, width=dp(1.9))
    d.line([dp(cx), dp(cy-s*0.7), dp(cx+s*0.5), dp(cy-s*0.2)], fill=c, width=dp(1.9))
    d.arc([dp(cx-s*0.85), dp(cy+s*0.15), dp(cx+s*0.85), dp(cy+s*1.15)], 0, 180, fill=c, width=dp(1.7))

def g_download(d, cx, cy, s=8, col=None):
    c = hx(col or C["primary"])
    d.line([dp(cx), dp(cy-s*0.7), dp(cx), dp(cy+s*0.5)], fill=c, width=dp(1.9))
    d.line([dp(cx-s*0.5), dp(cy), dp(cx), dp(cy+s*0.5)], fill=c, width=dp(1.9))
    d.line([dp(cx), dp(cy+s*0.5), dp(cx+s*0.5), dp(cy)], fill=c, width=dp(1.9))
    d.arc([dp(cx-s*0.85), dp(cy+s*0.15), dp(cx+s*0.85), dp(cy+s*1.15)], 0, 180, fill=c, width=dp(1.7))

def g_shield(d, cx, cy, s=9, col=None):
    c = hx(col or C["rose"])
    d.polygon([(dp(cx-s*0.85),dp(cy-s*0.75)),(dp(cx+s*0.85),dp(cy-s*0.75)),
               (dp(cx+s*0.8),dp(cy+s*0.15)),(dp(cx),dp(cy+s)),(dp(cx-s*0.8),dp(cy+s*0.15))],
              outline=c, width=dp(1.7))

def g_share(d, cx, cy, s=8, col=None):
    c = hx(col or C["primary"])
    a, b, e = (cx+s*0.85, cy-s*0.65), (cx-s*0.85, cy), (cx+s*0.85, cy+s*0.65)
    for p in (a, b, e): circle(d, p[0], p[1], s*0.3, fill=c)
    circle(d, cx-s*0.05, cy, s*0.22, fill=c)

def g_printer(d, cx, cy, s=8, col=None):
    c = hx(col or "#FFFFFF")
    rr(d, (cx-s*0.95, cy-s*0.35, cx+s*0.95, cy+s*0.45), 2, fill=c)
    rr(d, (cx-s*0.55, cy-s*0.9, cx+s*0.55, cy-s*0.3), 1.5, fill=c)
    rr(d, (cx-s*0.55, cy+s*0.5, cx+s*0.55, cy+s*0.95), 1.5, fill=c)

def g_bell(d, cx, cy, s=9, col=None):
    c = hx(col or C["text3"])
    d.pieslice([dp(cx-s), dp(cy-s), dp(cx+s), dp(cy+s)], 180, 360, fill=c)
    d.rectangle([dp(cx-s), dp(cy), dp(cx+s), dp(cy+s*0.45)], fill=c)
    circle(d, cx, cy+s*0.72, s*0.28, fill=c)

def g_clock(d, cx, cy, s=8, col=None):
    c = hx(col or C["text3"])
    d.ellipse([dp(cx-s), dp(cy-s), dp(cx+s), dp(cy+s)], outline=c, width=dp(1.6))
    d.line([dp(cx), dp(cy-s*0.5), dp(cx), dp(cy)], fill=c, width=dp(1.6))
    d.line([dp(cx), dp(cy), dp(cx+s*0.45), dp(cy+s*0.25)], fill=c, width=dp(1.6))

def g_dots(d, cx, cy, s=7, col=None):
    c = hx(col or C["text3"])
    for k in range(3): circle(d, cx-s*0.7+k*s*0.7, cy, s*0.16, fill=c)

def g_user(d, cx, cy, s=8, col=None):
    c = hx(col or C["text3"])
    circle(d, cx, cy-s*0.35, s*0.42, outline=c, width=dp(1.7))
    d.arc([dp(cx-s*0.85), dp(cy+s*0.05), dp(cx+s*0.85), dp(cy+s*1.5)], 180, 360, fill=c, width=dp(1.7))

def g_tag(d, cx, cy, s=8, col=None):
    c = hx(col or C["text3"])
    d.polygon([(dp(cx-s*0.9),dp(cy-s*0.55)),(dp(cx-s*0.05),dp(cy-s*0.55)),
               (dp(cx+s*0.9),dp(cy+s*0.15)),(dp(cx+s*0.05),dp(cy+s*0.9)),
               (dp(cx-s*0.9),dp(cy+s*0.9))], fill=c)

def g_wallet(d, cx, cy, s=8, col=None):
    c = hx(col or C["text3"])
    rr(d, (cx-s, cy-s*0.65, cx+s, cy+s*0.65), 2.5, outline=c, width=dp(1.6))
    circle(d, cx+s*0.45, cy, s*0.18, fill=c)

def g_chart(d, cx, cy, s=8, col=None):
    c = hx(col or C["text3"])
    for i, h in enumerate((0.5, 0.9, 0.65)):
        d.rectangle([dp(cx-s*0.8+i*s*0.75), dp(cy+s*0.7-h*s*1.4),
                     dp(cx-s*0.8+i*s*0.75+s*0.36), dp(cy+s*0.7)], fill=c)

def g_heart(d, cx, cy, s=7, col=None, filled=False):
    c = hx(col or C["rose"])
    d.ellipse([dp(cx-s*0.95), dp(cy-s*0.8), dp(cx), dp(cy+s*0.1)],
              fill=c if filled else None, outline=None if filled else c,
              width=0 if filled else dp(1.5))
    d.ellipse([dp(cx), dp(cy-s*0.8), dp(cx+s*0.95), dp(cy+s*0.1)],
              fill=c if filled else None, outline=None if filled else c,
              width=0 if filled else dp(1.5))
    d.polygon([(dp(cx-s*0.92),dp(cy-s*0.12)),(dp(cx+s*0.92),dp(cy-s*0.12)),(dp(cx),dp(cy+s))],
              fill=c if filled else None)

def switch(d, cx, cy, on, w=40):
    h = w * 0.58
    rr(d, (cx-w/2, cy-h/2, cx+w/2, cy+h/2), h/2, fill=hx(C["primary"] if on else "#DCDDE3"))
    circle(d, cx + (w/2-h/2-2) * (1 if on else -1), cy, h/2-2.5, fill=hx("#FFFFFF"))

def save(im, name):
    os.makedirs("docs/screens/v2", exist_ok=True)
    p = f"docs/screens/v2/{name}.png"
    im.save(p, "PNG")
    return p
