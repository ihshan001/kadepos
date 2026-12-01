"""Contact sheets for the v2 design set.

Three outputs, because 22 screens at phone resolution is unreadable in one image:

  00-all.png       every screen, 5 across (index)
  00-sheet-a.png   screens 1-12  (2x6, near full size — readable)
  00-sheet-b.png   screens 13-22 (2x5)
"""
import sys, os, glob
sys.path.insert(0, os.path.dirname(__file__))
from soft import hx, FB
from PIL import Image, ImageDraw, ImageFont

SRC = "docs/screens/v2"
files = sorted(f for f in glob.glob(f"{SRC}/*.png")
               if not os.path.basename(f).startswith("00-"))


def title_of(path):
    return os.path.basename(path)[:-4].split("-", 1)[1].replace("-", " ").title()


def compose(sel, cols, tw, gap=22, label_h=30, out="00-all.png"):
    th = int(tw * 2399 / 1080)
    rows = (len(sel) + cols - 1) // cols
    W = cols * tw + gap * (cols + 1)
    H = rows * (th + label_h) + gap * (rows + 1)
    sheet = Image.new("RGB", (W, H), hx("#FFFFFF"))
    d = ImageDraw.Draw(sheet)
    f = ImageFont.truetype(FB, max(13, tw // 18))
    for i, p in enumerate(sel):
        r, c = divmod(i, cols)
        x = gap + c * (tw + gap)
        y = gap + r * (th + label_h + gap)
        sheet.paste(Image.open(p).convert("RGB").resize((tw, th), Image.LANCZOS), (x, y))
        d.rounded_rectangle([x, y, x + tw, y + th], radius=14, outline=hx("#D8D9E0"), width=2)
        d.text((x + tw // 2, y + th + 15), title_of(p), font=f,
               fill=hx("#1E1E1E"), anchor="mm")
    sheet.save(f"{SRC}/{out}", "PNG")
    return out, sheet.size


print(compose(files, 5, 250, gap=18, out="00-all.png"))
print(compose(files[:12], 4, 300, out="00-sheet-a.png"))
print(compose(files[12:], 4, 300, out="00-sheet-b.png"))
