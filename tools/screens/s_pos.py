import sys, os; sys.path.insert(0, os.path.dirname(__file__))
from soft import *
from parts import draw_cart

# =============================================================== CART / BILL
im, d = canvas()
d = draw_cart(im)
rr(d, (20, 620, 373, 660), 20, fill=hx("#EDEEFA"))
txt(d, (30, 634), "Cash Rs 450 + Card Rs 200", 12.5, True, C["primary"])
txt(d, (363, 634), "Edit", 12.5, True, C["text2"], anchor="ra")

rr(d, (20, 789, 135, 841), 26, fill=hx(C["card"]))
g_pause(d, 42, 815, 7, C["primary"])
txt(d, (60, 815), "Hold", 14, True, C["primary"], anchor="lm")
rr(d, (147, 789, 373, 841), 26, fill=hx(C["primary"]))
txt(d, (260, 815), "Charge Rs 650.00", 15.5, True, "#FFFFFF", anchor="mm")
print(save(im, "01-cart"))
