import sys, os, glob; sys.path.insert(0, os.path.dirname(__file__))
from soft import hx, FB
from PIL import Image, ImageDraw, ImageFont

files = sorted(f for f in glob.glob('docs/screens/v2/*.png')
               if not os.path.basename(f).startswith('00-'))
COLS, TW, TH, GAP, LBL = 5, 250, 542, 20, 26
rows = (len(files) + COLS - 1) // COLS
W = COLS * TW + GAP * (COLS + 1)
H = rows * (TH + LBL) + GAP * (rows + 1)
sheet = Image.new("RGB", (W, H), hx("#FFFFFF"))
d = ImageDraw.Draw(sheet)
for i, f in enumerate(files):
    r, c = divmod(i, COLS)
    x = GAP + c * (TW + GAP); y = GAP + r * (TH + LBL + GAP)
    im = Image.open(f).convert("RGB").resize((TW, TH), Image.LANCZOS)
    sheet.paste(im, (x, y))
    d.rounded_rectangle([x, y, x + TW, y + TH], radius=13, outline=hx("#D8D9E0"), width=2)
    name = os.path.basename(f)[:-4].split("-", 1)[1].replace("-", " ").title()
    d.text((x + TW // 2, y + TH + 14), name,
           font=ImageFont.truetype(FB, 15), fill=hx("#1E1E1E"), anchor="mm")
sheet.save("docs/screens/v2/00-all.png", "PNG")
print("sheet", sheet.size, "from", len(files), "screens")
