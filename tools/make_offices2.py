#!/usr/bin/env python3
"""The Office Floors (23 Dec), step 2: what stands, hangs and lies about in them. Run after make_offices.py, from the repository root:  python3 tools/make_offices2.py

Uses make_studio3.py's boxes and parts (a prop faces north, its front towards z = 0 and the wall behind it at z = 16). Writes the textures, models, blockstates, items, names and
data/backrooms/office_props.json, which net.lal.backrooms.offices.OfficeProps reads. Every name, notice and logo here is made up.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(__file__))
import make_studio3 as S
from make_studio3 import el, flat, move, prop, save, w

R = S.R
S.PRE, S.DIR, S.B = "of_", "of/", R + "textures/block/of/"
S.rng = np.random.default_rng(41)
os.makedirs(S.B, exist_ok=True)
S.MADE.clear()
S.PROPS.clear()
draw = S.draw
RN = np.random.default_rng(43)


def cyl(cx, cz, r, y0, y1, m, n=8, **k):
    L, out = r * math.tan(math.pi / n), []
    for i in range(n // 2):
        e = el(cx - r, y0, cz - L, cx + r, y1 + i * .006, cz + L, m, rot=("y", i * 360 / n, [cx, y0, cz]), **k)
        e["ring"] = True
        out.append(e)
    return out


# ------------------------------------------------------------------------------------------------ textures
def crt(kind):
    def f(d, W, H):
        if kind == "off":
            d.rectangle((0, 0, W, H), fill=(34, 40, 38))
            d.polygon((0, 0, W * .5, 0, 0, H * .6), fill=(48, 56, 53))
            return
        d.rectangle((0, 0, W, H), fill={"blue": (24, 44, 178), "login": (44, 108, 122), "saver": (6, 8, 14), "doc": (232, 234, 238)}[kind[:3] if kind.startswith("doc") else kind])
        if kind == "blue":
            for k, n in enumerate((.5, 0, .8, .74, .6, 0, .82, .3)):
                if n:
                    d.rectangle((W * .08, H * (.12 + k * .1), W * (.08 + n), H * (.16 + k * .1)), fill=(214, 220, 244))
        elif kind == "login":
            d.rectangle((W * .22, H * .28, W * .78, H * .74), fill=(196, 198, 196))
            d.rectangle((W * .22, H * .28, W * .78, H * .36), fill=(20, 40, 120))
            for y in (.44, .56):
                d.rectangle((W * .4, H * y, W * .72, H * (y + .07)), fill=(250, 250, 250))
                d.rectangle((W * .26, H * (y + .02), W * .37, H * (y + .05)), fill=(70, 70, 70))
        elif kind == "saver":
            for k in range(34):
                x, y = RN.random(2)
                d.ellipse((W * x, H * y, W * x + W * .025, H * y + W * .025), fill=(220, 224, 235))
        else:
            d.rectangle((0, 0, W, H * .1), fill=(30, 50, 130))
            m = 2 + (int(kind[3:] or 1) - 1) * 2                                                    # lines so far, and the cursor after them
            for k in range(m):
                d.rectangle((W * .12, H * (.17 + k * .066), W * (.86 if k % 4 != 3 else .5), H * (.195 + k * .066)), fill=(60, 60, 66))
            d.rectangle((W * .12, H * (.16 + m * .066), W * .15, H * (.2 + m * .066)), fill=(10, 10, 10))
    draw("crt_" + kind, (0, 0, 0), f, (32, 32), 3)


def drawers(n, base, labels, size=(32, 64)):
    def f(d, W, H):
        k = len(labels)
        for i, t in enumerate(labels):
            y0, y1 = H * i / k + H * .012, H * (i + 1) / k - H * .012
            d.rectangle((W * .05, y0, W * .95, y1), fill=tuple(int(c * 1.05) for c in base), outline=tuple(int(c * .6) for c in base), width=W // 40)
            d.rectangle((W * .36, y0 + (y1 - y0) * .16, W * .64, y0 + (y1 - y0) * .46), fill=(238, 236, 224), outline=(110, 108, 100), width=W // 60)
            if t:
                d.text((W * .5, y0 + (y1 - y0) * .31), t, fill=(40, 40, 44), font=S.font(int(H * .055)), anchor="mm")
            d.rectangle((W * .34, y0 + (y1 - y0) * .62, W * .66, y0 + (y1 - y0) * .72), fill=(150, 150, 150))
    draw(n, tuple(int(c * .8) for c in base), f, size, 5)


def binders(n, seed, size=(64, 64)):
    def f(d, W, H):
        r = np.random.default_rng(seed)
        for s in range(4):
            y1 = H * (s + 1) / 4
            d.rectangle((0, y1 - H * .03, W, y1), fill=(120, 116, 106))
            x = W * .02
            while x < W * .92:
                b = W * (.05 + r.random() * .05)
                if r.random() < .82:
                    c = [(40, 58, 104), (120, 34, 34), (36, 82, 60), (232, 230, 222), (54, 54, 58), (186, 158, 92)][r.integers(6)]
                    t = y1 - H * (.17 + r.random() * .04)
                    d.rectangle((x, t, x + b * .92, y1 - H * .03), fill=c)
                    d.rectangle((x + b * .2, t + H * .03, x + b * .72, t + H * .08), fill=(236, 234, 226))
                x += b
    draw(n, (30, 28, 26), f, size, 6)


def sign(n, bg, lines, fg, size=(64, 32), border=None, scale=.5):
    def f(d, W, H):
        if border:
            d.rectangle((W * .02, W * .02, W * .98, H - W * .02), outline=border, width=W // 40)
        for i, t in enumerate(lines):
            d.text((W * .5, H * (i + .5) / len(lines)), t, fill=fg, font=S.font(int(H * scale / len(lines) * 1.5)), anchor="mm")
    draw(n, bg, f, size, 3)


def textures():
    for n, c in dict(beige=(214, 205, 180), beige2=(192, 182, 156), black=(30, 30, 32), grey=(128, 130, 132), light=(200, 202, 202), white=(236, 236, 232), steel=(150, 154, 158), wood=(150, 108, 66),
                     dark_wood=(82, 48, 30), top=(196, 178, 148), red=(168, 34, 30), blue=(56, 84, 132), cloth=(98, 106, 118), cloth2=(126, 108, 92), leather=(52, 32, 26), leaf=(58, 98, 48), leaf2=(74, 118, 58),
                     dead=(136, 112, 70), soil=(58, 44, 34), card=(178, 142, 96), card2=(160, 124, 80), paper=(238, 236, 228), brass=(186, 152, 80), porcelain=(242, 244, 242), foam=(74, 74, 78), stall=(150, 158, 150),
                     tape=(206, 190, 150), mug=(226, 222, 210), coffee=(44, 26, 16), cord=(196, 188, 166), pipe=(140, 138, 132), duct=(172, 176, 178)).items():
        save(flat(c), n)
    draw("bottle", (150, 190, 216), lambda d, W, H: [d.rectangle((0, H * k / 6, W, H * k / 6 + H * .03), fill=(122, 166, 198)) for k in range(6)], (16, 16))
    for k in ("off", "blue", "login", "saver", "doc", "doc2", "doc3", "doc4", "doc5", "doc6"):
        crt(k)
    draw("keys", (206, 198, 174), lambda d, W, H: [d.rectangle((W * (.03 + x * .064), H * (.1 + y * .18), W * (.082 + x * .064), H * (.24 + y * .18)), fill=(232, 226, 206), outline=(150, 142, 120)) for x in range(15) for y in range(5)], (32, 16), 3)
    draw("dial", (206, 198, 174), lambda d, W, H: [d.rectangle((W * (.2 + x * .22), H * (.14 + y * .2), W * (.36 + x * .22), H * (.28 + y * .2)), fill=(70, 68, 62)) for x in range(3) for y in range(4)], (16, 16), 3)
    for k, l in (("a", ("A1", "A2", "A3", "A4")), ("b", ("B5", "B6", "B7", "B8")), ("c", ("K-L", "M", "N", "O-R")), ("d", ("", "B6", "B6", "B6"))):
        drawers("files_" + k, (206, 194, 160), l)
    drawers("lateral", (176, 178, 176), ("", "", ""), (64, 64))
    binders("binders_1", 5)
    binders("binders_2", 9)

    def boxes(d, W, H):
        for y in range(4):
            d.rectangle((0, H * (y + 1) / 4 - H * .025, W, H * (y + 1) / 4), fill=(124, 126, 126))
            for x in range(3):
                if (x * 7 + y * 5) % 6:
                    a, b = W * (x / 3 + .02), H * (y / 4 + .06)
                    d.rectangle((a, b, a + W * .29, H * (y + 1) / 4 - H * .025), fill=(184, 148, 102), outline=(130, 100, 62), width=W // 80)
                    d.rectangle((a + W * .08, b + H * .05, a + W * .21, b + H * .1), fill=(236, 232, 220))
    draw("archive", (34, 32, 30), boxes)
    draw("mailslots", (104, 78, 50), lambda d, W, H: [[d.rectangle((W * (x / 6 + .012), H * (y / 8 + .012), W * ((x + 1) / 6 - .012), H * ((y + 1) / 8 - .03)), fill=(42, 32, 24)),
                                                       (x * 5 + y * 3) % 4 and d.rectangle((W * (x / 6 + .025), H * ((y + 1) / 8 - .062), W * ((x + 1) / 6 - .025), H * ((y + 1) / 8 - .035)), fill=(230, 226, 214)),
                                                       d.rectangle((W * (x / 6 + .03), H * ((y + 1) / 8 - .026), W * ((x + 1) / 6 - .03), H * ((y + 1) / 8 - .004)), fill=(224, 218, 196))] for x in range(6) for y in range(8)])

    def rack(d, W, H):
        r = np.random.default_rng(12)
        for y in range(20):
            a = H * y / 20
            d.rectangle((W * .08, a + H * .006, W * .92, a + H * .044), fill=(38, 40, 44) if y % 5 else (62, 64, 70))
            for x in range(10):
                if r.random() < .4:
                    d.rectangle((W * (.14 + x * .075), a + H * .016, W * (.17 + x * .075), a + H * .03), fill=[(80, 240, 110), (90, 200, 255), (255, 170, 50), (80, 240, 110)][r.integers(4)])
    draw("rack", (18, 18, 20), rack, (32, 64), 2)

    def vend(on):
        def f(d, W, H):
            d.rectangle((W * .06, H * .05, W * .7, H * .78), fill=(224, 228, 220) if on else (36, 38, 42))
            r = np.random.default_rng(3)
            for y in range(6):
                d.rectangle((W * .06, H * (.155 + y * .12), W * .7, H * (.17 + y * .12)), fill=(120, 122, 124) if on else (58, 60, 62))
                for x in range(5):
                    if r.random() < (.75 if on else .3):
                        c = [(196, 60, 44), (232, 184, 60), (70, 120, 180), (110, 150, 80)][r.integers(4)]
                        d.rectangle((W * (.09 + x * .12), H * (.075 + y * .12), W * (.18 + x * .12), H * (.155 + y * .12)), fill=c if on else tuple(int(v * .28) for v in c))
            d.rectangle((W * .77, H * .2, W * .93, H * .3), fill=(150, 240, 160) if on else (24, 30, 26))
            for y in range(4):
                for x in range(3):
                    d.rectangle((W * (.77 + x * .056), H * (.34 + y * .035), W * (.81 + x * .056), H * (.362 + y * .035)), fill=(200, 200, 200))
            d.rectangle((W * .8, H * .52, W * .9, H * .535), fill=(20, 20, 20))
            d.rectangle((W * .1, H * .83, W * .66, H * .93), fill=(18, 18, 20))
        return f
    for k in (0, 1):
        draw("vending" + ("_on" if k else ""), (116, 36, 34), vend(k), (32, 64), 3)

    def cork(seed, words):
        def f(d, W, H):
            r = np.random.default_rng(seed)
            for t in words:
                x, y = W * (.05 + r.random() * .6), H * (.06 + r.random() * .5)
                b, h = W * (.24 + r.random() * .08), H * (.28 + r.random() * .1)
                d.rectangle((x, y, x + b, y + h), fill=[(244, 242, 232), (246, 232, 150), (190, 220, 236), (244, 206, 206)][r.integers(4)])
                for q, line in enumerate(t):
                    d.text((x + b / 2, y + h * (q + .7) / (len(t) + .4)), line, fill=(40, 40, 46), font=S.font(int(H * .062)), anchor="mm")
                d.ellipse((x + b / 2 - W * .012, y, x + b / 2 + W * .012, y + W * .024), fill=(200, 40, 40))
        return f
    draw("cork_1", (176, 132, 84), cork(4, (("PLEASE", "CLEAN THE", "MICROWAVE"), ("LUNCH", "12:00 - 12:00"), ("LOST:", "ONE", "WINDOW"))), (128, 96), 7)
    draw("cork_2", (176, 132, 84), cork(8, (("FLOOR", "MEETING", "TODAY"), ("FLOOR", "MEETING", "TODAY"), ("FLOOR", "MEETING", "TODAY"), ("NEW LIFT", "RULES"))), (128, 96), 7)

    def board(d, W, H):
        d.rectangle((0, 0, W, H), fill=(240, 242, 242))
        d.ellipse((W * .5, H * .2, W * .9, H * .8), fill=(224, 228, 234))                  # half wiped
        d.line((W * .1, H * .8, W * .22, H * .5, W * .3, H * .6, W * .44, H * .22), fill=(60, 90, 180), width=W // 70)
        d.line((W * .08, H * .12, W * .08, H * .86, W * .5, H * .86), fill=(50, 50, 60), width=W // 90)
        d.text((W * .7, H * .3), "Q5", fill=(180, 60, 60), font=S.font(int(H * .2)), anchor="mm")
        d.text((W * .7, H * .56), "stay late", fill=(168, 176, 190), font=S.font(int(H * .11)), anchor="mm")
    draw("wboard", (240, 242, 242), board, (128, 64), 3)
    draw("directory", (24, 24, 28), lambda d, W, H: [d.text((W * .5, H * .08), "DIRECTORY", fill=(238, 238, 232), font=S.font(int(H * .075)), anchor="mm")]
         + [[d.text((W * .1, H * (.2 + k * .095)), f"{k + 1:02d}", fill=(220, 220, 214), font=S.font(int(H * .06)), anchor="lm"), k % 3 != 2 and d.text((W * .3, H * (.2 + k * .095)), "M. Hollis", fill=(220, 220, 214), font=S.font(int(H * .06)), anchor="lm")] for k in range(8)], (64, 96), 2)
    draw("logo", (222, 222, 218), lambda d, W, H: [d.ellipse((W * .4, H * .14, W * .6, H * .14 + W * .2), outline=(120, 124, 130), width=W // 40), d.rectangle((W * .3, H * .78, W * .7, H * .82), fill=(150, 152, 156))], (64, 32), 3)
    for n, c in (("exit_g", (30, 150, 76)), ("exit_r", (196, 32, 28))):
        sign(n, c, ("EXIT",), (250, 252, 246), (64, 32), None, .52)
    draw("cab_ext", (214, 214, 208), lambda d, W, H: [d.rectangle((W * .12, H * .1, W * .88, H * .84), fill=(120, 140, 148)), d.rectangle((W * .38, H * .3, W * .62, H * .82), fill=(196, 30, 26)), d.rectangle((W * .44, H * .2, W * .56, H * .3), fill=(30, 30, 30))], (32, 48), 3)
    sign("pull", (196, 30, 26), ("FIRE", "PULL"), (246, 246, 240), (32, 32), None, .7)
    draw("clock", (244, 242, 234), lambda d, W, H: [[d.line((W * (.5 + .4 * math.sin(k * math.pi / 6)), H * (.5 - .4 * math.cos(k * math.pi / 6)), W * (.5 + .46 * math.sin(k * math.pi / 6)), H * (.5 - .46 * math.cos(k * math.pi / 6))), fill=(30, 30, 34), width=W // 30) for k in range(12)],
                                                    d.line((W * .5, H * .5, W * .5, H * .16), fill=(20, 20, 24), width=W // 24), d.line((W * .5, H * .5, W * .72, H * .6), fill=(20, 20, 24), width=W // 18)], (32, 32), 2)
    for k, t in enumerate(("B6", "214", "214", "0", "13F", "   ")):
        sign(f"plate_{k + 1}", (58, 62, 72), (t,), (232, 232, 226), (32, 16), None, .55)
    for n, t in (("women", "WOMEN"), ("men", "MEN"), ("janitor", "JANITOR")):
        sign("sign_" + n, (40, 70, 118), (t,), (240, 240, 236), (64, 24), (240, 240, 236), .4)
    for k in range(1, 7):
        sign(f"floor_{k}", (176, 174, 168), (str(k),), (60, 66, 84), (48, 48), None, .62)
    sign("floor_13", (176, 174, 168), ("13",), (60, 66, 84), (48, 48), None, .6)

    def poster(n, word, sub, c1, c2, fn):
        def f(d, W, H):
            d.rectangle((0, 0, W, H), fill=(18, 18, 20))
            for q in range(24):
                k = q / 24
                d.rectangle((W * .08, H * (.07 + .56 * k), W * .92, H * (.07 + .56 * (k + 1 / 24))), fill=tuple(int(a + (b - a) * k) for a, b in zip(c1, c2)))
            fn(d, W, H)
            d.text((W * .5, H * .75), word, fill=(236, 232, 220), font=S.font(int(H * .1)), anchor="mm")
            d.text((W * .5, H * .87), sub, fill=(170, 168, 160), font=S.font(int(H * .046)), anchor="mm")
        draw("poster_" + n, (18, 18, 20), f, (96, 80), 3)
    poster("team", "TEAMWORK", "You are never the last one here.", (120, 160, 200), (220, 190, 150), lambda d, W, H: [d.ellipse((W * (.2 + k * .14), H * .42, W * (.26 + k * .14), H * .5), fill=(30, 34, 44)) or d.rectangle((W * (.19 + k * .14), H * .5, W * (.27 + k * .14), H * .63), fill=(30, 34, 44)) for k in range(5)])
    poster("focus", "FOCUS", "Do not look at the window.", (30, 40, 60), (90, 110, 130), lambda d, W, H: d.rectangle((W * .42, H * .18, W * .58, H * .48), fill=(236, 240, 244)))
    poster("stairs", "PERSEVERANCE", "There is always another floor.", (196, 180, 150), (90, 80, 76), lambda d, W, H: [d.rectangle((W * (.2 + k * .07), H * (.6 - k * .05), W * .8, H * .63), fill=(60 + k * 8, 54 + k * 8, 52 + k * 8)) for k in range(9)])
    poster("time", "PUNCTUALITY", "It is already nine o'clock.", (236, 214, 160), (196, 120, 80), lambda d, W, H: d.ellipse((W * .38, H * .18, W * .62, H * .48), outline=(40, 30, 30), width=W // 60))
    draw("painting", (150, 146, 130), lambda d, W, H: [d.rectangle((0, H * .55, W, H), fill=(122, 118, 96)), d.rectangle((0, H * .52, W, H * .57), fill=(136, 134, 116)), d.ellipse((W * .62, H * .3, W * .7, H * .42), fill=(172, 166, 146))], (64, 48), 7)
    draw("photo", (120, 110, 92), lambda d, W, H: [d.ellipse((W * (.16 + k * .26), H * .3, W * (.34 + k * .26), H * .52), fill=(222, 196, 172)) or d.rectangle((W * (.12 + k * .26), H * .54, W * (.38 + k * .26), H), fill=[(60, 80, 120), (140, 60, 60), (80, 110, 80)][k]) for k in range(3)], (24, 18), 3)
    sign("nameplate", (186, 152, 80), ("M. HOLLIS",), (30, 26, 20), (48, 12), None, .4)
    draw("vent", (222, 222, 216), lambda d, W, H: [d.rectangle((W * .1, H * (.1 + k * .1), W * .9, H * (.145 + k * .1)), fill=(84, 86, 88)) for k in range(8)], (32, 32), 3)
    draw("speaker", (228, 228, 222), lambda d, W, H: [d.ellipse((W * (.16 + x * .1), H * (.16 + y * .1), W * (.2 + x * .1), H * (.2 + y * .1)), fill=(50, 50, 52)) for x in range(7) for y in range(7) if (x - 3) ** 2 + (y - 3) ** 2 < 11], (32, 32), 2)
    draw("litter", (0, 0, 0, 0), lambda d, W, H: [d.polygon([(W * (cx + .13 * math.cos(a + q)), H * (cy + .17 * math.sin(a + q))) for q in (.6, 2.5, 3.75, 5.65)], fill=(238 - k * 5, 236 - k * 5, 226 - k * 6, 255)) for k, (cx, cy, a) in enumerate(((.24, .26, .3), (.66, .2, 1.4), (.78, .62, 2.2), (.36, .7, .9), (.52, .46, 2.9)))], (64, 64), 5)
    draw("plaster", (0, 0, 0, 0), lambda d, W, H: [d.polygon([(W * (cx + s * math.cos(q)), H * (cy + s * math.sin(q))) for q in (0, 1.3, 2.4, 3.9, 5.1)], fill=(226, 222, 208, 255)) for cx, cy, s in RN.random((26, 3)) * (.94, .94, .05) + (.03, .03, .012)], (64, 64), 6)
    draw("shards", (0, 0, 0, 0), lambda d, W, H: [d.polygon([(W * (cx + s * math.cos(t + q)), H * (cy + s * math.sin(t + q))) for q in (0, 1.9, 3.6)], fill=(196, 220, 224, 255)) for cx, cy, s, t in RN.random((22, 4)) * (.9, .9, .07, 6) + (.05, .05, .02, 0)], (64, 64), 5)
    draw("stain", (0, 0, 0, 0), lambda d, W, H: [d.ellipse((W * (cx - s), H * (cy - s * .8), W * (cx + s), H * (cy + s * .8)), fill=(52, 42, 32, 255)) for cx, cy, s in ((.45, .5, .26), (.62, .42, .18), (.36, .66, .14), (.78, .7, .05), (.2, .3, .04))], (64, 64), 8)
    draw("blinds", (226, 224, 212), lambda d, W, H: [d.rectangle((0, H * k / 16, W, H * k / 16 + H * .014), fill=(158, 156, 146)) for k in range(16)], (32, 64), 3)
    draw("tile", (226, 224, 214), lambda d, W, H: [d.ellipse((W * x, H * y, W * x + W * .02, H * y + W * .02), fill=(186, 184, 174)) for x, y in RN.random((140, 2))], (32, 32), 4)
    draw("mirror", (156, 172, 176), lambda d, W, H: [d.polygon((0, H * .7, W * .7, 0, W, 0, 0, H), fill=(182, 198, 202)), d.rectangle((0, 0, W, H), outline=(110, 112, 114), width=W // 30)], (32, 32), 2)
    draw("arrow_up", (190, 192, 192), lambda d, W, H: d.ellipse((W * .24, H * .24, W * .76, H * .76), fill=(236, 232, 210), outline=(90, 90, 90), width=W // 24) or d.polygon((W * .5, H * .34, W * .64, H * .6, W * .36, H * .6), fill=(60, 60, 60)), (32, 32), 2)
    draw("indicator", (20, 20, 22), lambda d, W, H: [d.text((W * (.12 + k * .15), H * .5), str(k + 1), fill=(255, 176, 60) if k == 3 else (96, 70, 36), font=S.font(int(H * .7)), anchor="mm") for k in range(6)], (64, 16), 2)


# ------------------------------------------------------------------------------------------------ the pieces
def desk(top="top", x1=32):
    return [el(0, 11, 1, x1, 12.4, 16, top), el(.6, 0, 1.6, 1.8, 11, 15.4, "beige2"), el(x1 - 10, 0, 2, x1 - .6, 11, 15, "beige", north="lateral"), el(1.8, 3, 14, x1 - 10, 11, 14.8, "beige2")]


def computer(kind, x=5, y=12.4):
    glow = {} if kind == "off" else dict(glow=12)
    return [el(x + 2.4, y, 7.6, x + 8.6, y + .8, 13, "beige2"), el(x, y + .8, 6.6, x + 11, y + 9.4, 9, "beige"), el(x + 1, y + 1.4, 9, x + 10, y + 8.8, 14.6, "beige2"),
            el(x + 1, y + 2, 6.4, x + 10, y + 8.6, 6.62, "beige", north="crt_" + kind, **glow), el(x - .4, y, 2.2, x + 9.4, y + .7, 5.2, "beige2", up="keys"), el(x + 10.6, y, 2.8, x + 12, y + .7, 5, "beige"),
            el(x + 10.8, y + 1, 6.4, x + 10.9, y + 1.1, 6.5, "beige")]


def phone(x, y=12.4, z=4):
    return [el(x, y, z, x + 4.4, y + 1.1, z + 4.6, "beige", up="dial"), el(x - .1, y + 1.1, z + .2, x + 1.3, y + 2, z + 4.4, "beige2"), el(x - .8, y, z + 1, x - .1, y + .4, z + 6, "cord")]


def tray(x, y=12.4):
    return [el(x, y, 8, x + 6, y + .3, 14.6, "black"), el(x, y, 8, x + .3, y + 2.6, 14.6, "black"), el(x + 5.7, y, 8, x + 6, y + 2.6, 14.6, "black"), el(x, y + 2.3, 8, x + 6, y + 2.6, 14.6, "black"), el(x + .5, y + .3, 8.2, x + 5.5, y + 1, 14.2, "paper")]


def mug(x, z=5, y=12.4):
    return [el(x, y, z, x + 1.5, y + 1.9, z + 1.5, "mug", up="coffee"), el(x + 1.5, y + .5, z + .5, x + 2.1, y + 1.4, z + 1, "mug")]


def plant(leaf, leaf2, n, h):
    out = [el(4.4, 0, 4.4, 11.6, 6.4, 11.6, "white", up="soil"), el(4, 5.8, 4, 12, 6.8, 12, "white", up="soil"), el(7.6, 6.8, 7.6, 8.4, h - 4, 8.4, "wood")]
    for k in range(n):
        y = 8 + (h - 12) * k / n
        out.append(el(7.2, y, 1.2, 8.8, y + .35, 8, leaf if k % 2 else leaf2, rot=("xyz", (28 + (k * 7) % 22, k * 137.5 % 360, 0), [8, y, 8])))
    return out


def cooler(empty):
    return [el(3, 0, 3.4, 13, 15.4, 14, "white"), el(4.6, 8.4, 3.2, 11.4, 13, 3.5, "grey"), el(5.6, 10.8, 2.2, 6.6, 12, 3.4, "blue"), el(9.4, 10.8, 2.2, 10.4, 12, 3.4, "red"), el(4.8, 8, 1.8, 11.2, 8.5, 3.4, "light")] \
        + cyl(8, 8.8, 4, 17, 27 if not empty else 18.2, "bottle" if not empty else "light") + ([] if empty else cyl(8, 8.8, 2, 15.4, 17, "bottle")) + [el(13, 4, 6, 14.4, 12, 7.6, "light")]


def chairs():
    seat = lambda c, y=7.4: [el(2.8, y, 3, 13.2, y + 2, 13, c), el(3.2, y + 4, 12.6, 12.8, y + 14, 14.4, c)]
    base = [el(7.3, 2, 7.4, 8.7, 7.4, 8.8, "steel")] + [el(7.4, .9, 1.6, 8.6, 2, 8, "black", rot=("y", a, [8, 1, 8])) for a in range(0, 360, 72)]
    prop("chair", "Office Chair", seat("cloth") + base + [el(7.4, 8.6, 13.4, 8.6, 12, 14.6, "black"), el(1.6, 7.8, 5, 2.6, 12, 12, "black"), el(13.4, 7.8, 5, 14.4, 12, 12, "black")], group="floor")
    prop("chair_down", "Office Chair on Its Side", [el(2, 4, 3, 4, 14, 13, "cloth"), el(6.4, 4.2, 12.4, 15.6, 13.4, 14, "cloth"), el(1, 8, 7.4, 2, 9.4, 8.8, "steel"), el(4, 8.6, 13, 7, 9.8, 14.2, "black"), el(0, .6, 7.2, 1, 15.6, 8.8, "black"), el(0, 7.4, 1, 1, 9, 15, "black"), el(3, 0, 5, 7.4, 1, 12, "black")], group="floor")
    prop("chair_stack", "Stacking Chair", [el(3, 7.4, 3.4, 13, 8.6, 13, "blue"), el(3.2, 11, 13, 12.8, 17.6, 14, "blue")] + [el(x, 0, z, x + .9, 7.4 if z < 8 else 16, z + .9, "steel") for x in (3, 12.1) for z in (3.6, 13)], group="floor")
    leather = lambda c, x1, x2: [el(x1, 1, 2, x2, 7.4, 14, c), el(x1, 7.4, 12, x2, 15.8, 15.6, c), el(x1, 7.4, 2, x1 + 2.6, 11, 12, c), el(x2 - 2.6, 7.4, 2, x2, 11, 12, c), el(x1 + 2.6, 7.4, 2.4, x2 - 2.6, 8.8, 12, c), el(x1 + .5, 0, 3, x1 + 1.5, 1, 4, "black"), el(x2 - 1.5, 0, 3, x2 - .5, 1, 4, "black")]
    prop("armchair", "Office Armchair", leather("cloth2", .6, 15.4), group="floor")
    prop("sofa", "Office Sofa", leather("cloth2", .6, 31.4) + [el(15.9, 7.41, 2.3, 16.1, 8.85, 12, "black")], group="floor")
    prop("chair_leather", "Leather Chair", seat("leather", 7.8) + base + [el(3.4, 21.6, 12.8, 12.6, 24.6, 14.8, "leather"), el(1.2, 8, 4.6, 2.8, 12.4, 12, "leather"), el(13.2, 8, 4.6, 14.8, 12.4, 12, "leather")], group="floor")
    prop("bench", "Bench", [el(1, 6, 3, 31, 7.6, 13, "wood")] + [el(x, 0, 4, x + 1.4, 6, 12, "steel") for x in (3, 27.6)], group="floor")


def props():
    chairs()
    d = desk()
    prop("desk", "Office Desk", d, group="floor")
    for k, t in (("off", "Off"), ("blue", "Blue Screen"), ("login", "Login"), ("saver", "Screensaver")):
        prop("desk_crt_" + k, f"Desk with a Computer ({t})", d + computer(k) + phone(22) + ([] if k == "saver" else tray(25.4)) + (mug(18.6) if k in ("blue", "saver") else []), light=0 if k == "off" else 5, group="desk")
    photo = lambda x: [el(x, 12.4, 8, x + 4.4, 16, 8.5, "black", north="photo", rot=("x", 12, [x, 12.4, 8]))]
    plate = lambda x: [el(x, 12.4, 1.8, x + 7, 13.8, 2.6, "brass", north="nameplate")]
    prop("desk_same", "Desk with a Family Photo", d + computer("off") + photo(20.6) + mug(26.4) + plate(21), group="desk")
    for k in range(1, 7):                                                           # (longer each time somebody comes back)
        prop("desk_left_on" + ("" if k == 1 else f"_{k}"), "Desk with an Unfinished Document" + ("" if k == 1 else f" ({k})"), desk("wood") + computer("doc" if k == 1 else f"doc{k}") + mug(19) + phone(23) + [el(27.8, 12.4, 10, 30.4, 13, 13, "black"), el(28.8, 13, 11, 29.4, 21, 11.6, "brass"), el(25.4, 20.6, 7, 30, 22, 12, "leaf", down="paper", glow=8)], light=9, group="desk")
    prop("desk_papers", "Desk Left in a Hurry", d + tray(24.6) + [el(4, 12.4, 4, 10, 12.7, 12, "paper", rot=("y", 17, [7, 12.4, 8])), el(8, 12.4, 5, 14, 12.6, 13, "paper", rot=("y", -31, [11, 12.4, 9])), el(16, 12.4, 6, 19.4, 13.5, 7.2, "black")] + phone(19.4, z=8), group="desk")
    prop("desk_exec", "Executive Desk", [el(0, 11, 0, 48, 12.8, 16, "dark_wood"), el(1, 0, 1, 14, 11, 15, "dark_wood"), el(34, 0, 1, 47, 11, 15, "dark_wood"), el(14, 2, 12, 34, 11, 13, "dark_wood")] + [el(x, y, .6, x + 4, y + .7, 1, "brass") for x in (5.5, 38.5) for y in (2.6, 6, 9)]
         + [el(18, 12.8, 4, 30, 13.1, 12, "leather"), el(6, 12.8, 6, 7, 20, 7, "brass"), el(3.6, 20, 4, 9.4, 21.6, 9, "leaf", down="paper", glow=10)] + move(phone(38), 0, .4), light=8, group="desk")
    prop("table", "Meeting Table", [el(0, 11, 0, 48, 12.6, 32, "wood")] + [el(x, 0, 11, x + 4, 11, 21, "black") for x in (8, 36)] + move(phone(21.6, 12.6, 13), 0, 0, 0), group="floor")
    prop("table_round", "Break Room Table", cyl(8, 8, 7.8, 11, 12.2, "white") + [el(7.2, 1, 7.2, 8.8, 11, 8.8, "steel")] + cyl(8, 8, 4, 0, 1, "black"), group="floor")
    prop("table_coffee", "Low Table with Magazines", [el(0, 6, 2, 32, 7.2, 14, "wood")] + [el(x, 0, z, x + 1.2, 6, z + 1.2, "steel") for x in (1, 29.8) for z in (3, 11.8)] + [el(6, 7.2, 4, 12, 7.6, 12, "blue", rot=("y", 12, [9, 7, 8])), el(17, 7.2, 5, 23, 7.9, 12, "red", rot=("y", -20, [20, 7, 8])), el(17.4, 7.9, 5, 23.2, 8.2, 12, "paper", rot=("y", -8, [20, 7, 8]))], group="floor")
    # ---- storage
    for k in "abcd":
        prop("files_" + k, "Tall Filing Cabinet", [el(.4, 0, 1, 15.6, 30, 15.8, "beige", north="files_" + k)], group="files")
    prop("lateral", "Lateral Files", [el(0, 0, 3, 32, 15, 16, "light", north="lateral"), el(0, 15, 2.6, 32, 15.8, 16, "grey")], group="floor")
    for k in (1, 2):
        prop(f"shelf_{k}", "Shelf of Binders", [el(0, 0, 7, 16, 31.4, 16, "beige2", north=f"binders_{k}"), el(0, 31.4, 6.6, 16, 32, 16, "beige")], group="floor")
    prop("shelf_archive", "Archive Shelf", [el(0, 0, 0, 16, 31.4, 16, "grey", north="archive", south="archive"), el(0, 31.4, 0, 16, 32, 16, "steel")], group="files")
    prop("cupboard", "Supply Cabinet", [el(.4, 0, 4, 15.6, 30, 16, "grey"), el(.9, 1, 3.7, 7.9, 29.4, 4, "light"), el(8.1, 1, 3.7, 15.1, 29.4, 4, "light"), el(7, 13, 3.2, 7.5, 17, 3.7, "black"), el(8.5, 13, 3.2, 9, 17, 3.7, "black")], group="floor")
    prop("locker", "Locker", [el(.4, 0, 4, 15.6, 30, 16, "blue"), el(1, .8, 3.7, 7.8, 29.6, 4, "blue"), el(8.2, .8, 3.7, 15, 29.6, 4, "blue")] + [el(x, 23 + k * 1.4, 3.6, x + 4, 23.6 + k * 1.4, 3.72, "black") for x in (2.4, 9.6) for k in range(3)], group="floor")
    box = lambda x, y, z, s, c="card": [el(x, y, z, x + s, y + s * .7, z + s * .8, c), el(x + s * .4, y + .02, z - .06, x + s * .6, y + s * .7 + .06, z + s * .8 + .06, "tape")]
    prop("box", "Storage Box", box(2, 0, 3, 12), group="floor")
    prop("boxes", "Storage Boxes", box(.6, 0, 3, 14.6) + box(2.6, 10.3, 3.6, 11.4, "card2") + box(4, 18.4, 5, 8), group="floor")
    prop("mail_slots", "Mail Slots", [el(0, 0, 5, 32, 14, 16, "wood"), el(0, 14, 7, 32, 32, 16, "wood", north="mailslots")], group="floor")
    prop("mail_trolley", "Parcel Trolley", [el(1, 4, 2, 31, 5.2, 14, "blue"), el(29.6, 5.2, 2, 30.6, 17, 3, "steel"), el(29.6, 5.2, 13, 30.6, 17, 14, "steel"), el(29.6, 16, 2, 30.6, 17, 14, "steel")] + [el(x, 0, z, x + 3, 4, z + 1.4, "black") for x in (3, 26) for z in (2.6, 12)] + box(3, 5.2, 3, 12) + box(16, 5.2, 4, 10, "card2") + box(5, 13.7, 4.6, 8), group="floor")
    prop("trolley", "Trolley", [el(1, 3.4, 2.4, 15, 4.4, 13.6, "steel"), el(1, 11, 2.4, 15, 12, 13.6, "steel")] + [el(x, 1.6, z, x + .8, 15.4 if x > 8 else 12, z + .8, "steel") for x in (1, 14.2) for z in (2.4, 12.8)] + [el(14.2, 14.6, 2.4, 15, 15.4, 13.6, "steel")] + [el(x, 0, z, x + 1.6, 1.6, z + .8, "black") for x in (.8, 13.8) for z in (2.4, 12.8)], group="floor")
    # ---- kit
    prop("copier", "Copier", [el(1, 0, 2, 25, 13, 15, "light"), el(1, 13, 2, 25, 15.4, 15, "beige"), el(2, 15.4, 3, 18, 17.4, 14.6, "light"), el(18.6, 15.4, 3, 24.4, 16, 8, "grey"), el(19.4, 16, 3.6, 22.6, 16.1, 5.8, "leaf2", glow=10), el(25, 8, 4, 31, 8.8, 13, "beige2"), el(25.4, 8.8, 5, 30.4, 9.2, 12.4, "paper")]
         + [el(2, 2 + k * 3.6, 1.6, 24, 5 + k * 3.6, 2, "beige2") for k in range(3)], light=2, group="copier")
    prop("printer", "Printer on a Stand", [el(1.4, 0, 3, 14.6, 10, 15, "wood"), el(1.8, 10, 3.4, 14.2, 15, 14.6, "beige"), el(3.4, 15, 5, 12.6, 15.4, 10, "beige2"), el(4, 15.2, 10, 12, 19, 10.4, "paper"), el(3.6, 11, 2.2, 12.4, 11.4, 3.6, "paper")], group="copier")
    prop("fax", "Fax Machine", [el(1, 0, 3, 15, 9, 15, "wood"), el(2, 9, 4, 14, 12, 14, "beige", up="beige"), el(2.4, 12, 5, 4.6, 13.2, 13, "beige2"), el(7, 12, 5, 12, 12.3, 9, "beige2", up="dial"), el(5.6, 11.6, 13, 13, 15, 13.4, "paper")], group="floor")
    prop("shredder", "Shredder", [el(3, 0, 4, 13, 10, 13, "black"), el(2.4, 10, 3.4, 13.6, 13, 13.6, "grey"), el(4, 13, 7.8, 12, 13.06, 8.6, "black"), el(5, 9.8, 3.2, 11, 10.4, 4, "paper")], group="floor")
    prop("cooler", "Water Cooler", cooler(False), group="cooler")
    prop("cooler_empty", "Water Cooler (Empty)", cooler(True), group="cooler")
    for k, t in (("", "Vending Machine (Dead)"), ("_on", "Vending Machine")):
        prop("vending" + k, t, [el(0, 0, 2, 16, 31.4, 16, "red"), el(.4, .8, 1.7, 15.6, 31, 2, "black", north="vending" + k, **(dict(glow=12) if k else {}))], light=9 if k else 0, group="vending")
    counter = lambda n: [el(0, 0, 3, n, 13, 16, "white"), el(0, 13, 2, n, 14.4, 16, "grey")] + [el(x + .5, 1, 2.7, x + 15.5, 12.4, 3, "light") for x in range(0, n, 16)] + [el(x + 12.6, 9, 2.2, x + 13.4, 12, 2.7, "steel") for x in range(0, n, 16)]
    prop("counter", "Kitchenette Counter", counter(16), group="floor")
    prop("counter_sink", "Kitchenette Sink", counter(16) + [el(3, 14.4, 4.6, 13, 14.5, 12.6, "steel"), el(7.4, 14.4, 13, 8.6, 20, 14.2, "steel"), el(7.4, 19, 8.6, 8.6, 20, 13, "steel")], group="floor")
    prop("counter_microwave", "Counter with a Microwave", counter(16) + [el(1.4, 14.4, 5, 14.6, 22.4, 15, "white"), el(2, 15.2, 4.8, 10.6, 21.6, 5, "black"), el(11.4, 15.6, 4.8, 13.8, 19.6, 5, "beige", north="dial")], group="floor")
    prop("counter_coffee", "Counter with a Coffee Machine", counter(16) + [el(4, 14.4, 6, 12, 15.4, 14, "black"), el(4, 15.4, 11, 12, 23, 14, "black"), el(4, 20.6, 6, 12, 23.4, 14, "black"), el(5.6, 15.4, 6.6, 10.4, 19.2, 10.8, "coffee")] + move(mug(1, 6, 14.4)), group="floor")
    prop("fridge", "Fridge", [el(.6, 0, 3, 15.4, 30, 16, "white"), el(.8, .8, 2.4, 15.2, 19, 3, "white"), el(.8, 19.8, 2.4, 15.2, 29.4, 3, "white"), el(1.6, 12, 1.6, 2.4, 18, 2.4, "steel"), el(1.6, 20.6, 1.6, 2.4, 25, 2.4, "steel"), el(8, 21, 2.2, 12, 26, 2.4, "paper")], group="floor")
    prop("coat_stand", "Coat Stand", [el(7.4, 1, 7.4, 8.6, 29, 8.6, "dark_wood")] + [el(7.5, .1, 2, 8.5, 1.1, 14, "dark_wood", rot=("y", a, [8, .5, 8])) for a in (0, 90)] + [el(7.6, 25, 4, 8.4, 25.8, 12, "dark_wood", rot=("y", a, [8, 25, 8])) for a in (45, 135)] + [el(8.6, 9, 5, 12, 25, 11, "cloth")], group="floor")
    prop("bin", "Waste Bin", cyl(8, 8, 4, 0, 9.6, "black"), group="floor")
    prop("bin_full", "Overflowing Recycling Bin", [el(3, 0, 3, 13, 12, 13, "blue")] + [el(3 + k * 1.6, 11 + (k * 5) % 3, 4 + (k * 3) % 5, 8 + k * 1.6, 11.3 + (k * 5) % 3, 10 + (k * 3) % 5, "paper", rot=("z", (k * 37) % 45 - 22, [8, 12, 8])) for k in range(5)], group="floor")
    prop("plant", "Office Plant", plant("leaf", "leaf2", 22, 26), group="floor")
    prop("plant_dead", "Dead Office Plant", plant("dead", "dead", 7, 22) + [el(3, .05, 2, 5, .3, 5, "dead"), el(11, .05, 12, 13, .3, 14, "dead")], group="floor")
    prop("lamp_pole", "Pole Lamp", cyl(8, 8, 4, 0, 1, "black") + [el(7.6, 1, 7.6, 8.4, 27, 8.4, "steel")] + cyl(8, 8, 4.4, 24, 30, "beige"), group="floor")
    prop("rack", "Server Rack", [el(.2, 0, .6, 15.8, 32, 15.8, "black"), el(.8, .6, .4, 15.2, 31.6, .6, "black", north="rack", glow=8)], light=3, group="rack")
    prop("reception", "Reception Desk", [el(0, 0, 3, 48, 15.8, 6, "dark_wood"), el(0, 15.8, 1, 48, 17, 8, "white"), el(0, 11, 6, 48, 12.2, 16, "top"), el(0, 0, 6, 1, 11, 16, "dark_wood"), el(47, 0, 6, 48, 11, 16, "dark_wood"), el(8, 4, 2.8, 40, 12, 3, "wood")] + move(phone(30, 12.2, 9)), group="floor")
    prop("radiator", "Radiator", [el(k + .15, 2, 12.6, k + .85, 13, 15.2, "white") for k in range(16)] + [el(0, 3, 13.4, 16, 4, 14.4, "white"), el(0, 11, 13.4, 16, 12, 14.4, "white"), el(0, 0, 13.6, .8, 3, 14.2, "white")], group="wall0")
    # ---- walls
    whole = lambda a, b, c, e_, pic, frame="black", z=15, **k: [el(a, b, z, c, e_, 16, frame), el(a + .7, b + .7, z - .12, c - .7, e_ - .7, z, frame, north=pic, **k)]
    prop("corkboard_1", "Office Corkboard", whole(1, 2, 31, 25, "cork_1", "wood"), solid=False, group="wall")
    prop("corkboard_2", "Office Corkboard", whole(1, 2, 31, 25, "cork_2", "wood"), solid=False, group="wall")
    prop("whiteboard", "Office Whiteboard", whole(0, 0, 48, 24, "wboard", "steel") + [el(6, -0.0, 13.6, 42, .8, 15, "steel"), el(12, .8, 14, 15, 1.4, 14.6, "red")], solid=False, group="wall")
    prop("screen", "Projector Screen", [el(0, 28, 13.4, 48, 31, 16, "white"), el(1.4, 1, 14.4, 46.6, 28, 14.7, "white"), el(1, .4, 14, 47, 1.2, 15, "black")], solid=False, group="wall")
    prop("directory", "Floor Directory", whole(1, 0, 15, 22, "directory", "steel"), solid=False, group="wall")
    prop("logo", "Company Sign", whole(0, 0, 32, 16, "logo", "steel"), solid=False, group="wall")
    prop("painting", "Painting of Nothing in Particular", whole(0, 0, 32, 23, "painting", "brass"), solid=False, group="wall")
    for n, t in (("team", "Teamwork"), ("focus", "Focus"), ("stairs", "Perseverance"), ("time", "Punctuality")):
        prop("poster_" + n, f"Motivational Poster ({t})", whole(0, 0, 24, 20, "poster_" + n), solid=False, group="wall")
    for n, t in (("g", "Green"), ("r", "Red")):
        lit = [el(1.4, 5, 7, 14.6, 11.6, 9, "white", north="exit_" + n, south="exit_" + n, glow=14)]
        prop("exit_" + n, f"Hanging Exit Sign ({t})", lit + [el(4, 11.6, 7.7, 4.6, 16, 8.3, "steel"), el(11.4, 11.6, 7.7, 12, 16, 8.3, "steel")], solid=False, light=6, group="ceiling")
        prop("exit_wall_" + n, f"Exit Sign ({t})", [el(1.4, 5, 14.4, 14.6, 11.6, 16, "white", north="exit_" + n, glow=14)], solid=False, light=6, group="wall")
    prop("extinguisher", "Fire Extinguisher Cabinet", [el(3, 0, 13, 13, 15, 16, "light", north="cab_ext")], solid=False, group="wall")
    prop("pull", "Fire Alarm Pull Station", [el(5.4, 4, 14.4, 10.6, 9.4, 16, "red", north="pull"), el(6.4, 5, 14, 9.6, 5.8, 14.4, "white")], solid=False, group="wall")
    prop("clock", "Office Clock", [el(3.6, 3.6, 15, 12.4, 12.4, 16, "black"), el(4.2, 4.2, 14.8, 11.8, 11.8, 15, "black", north="clock")], solid=False, group="wall")
    for k in range(1, 7):
        prop(f"plate_{k}", "Room Number", [el(5, 6, 15.5, 11, 9, 16, "black", north=f"plate_{k}")], solid=False, group="wall")
        prop(f"floor_{k}", f"Floor Number ({k})", [el(2, 2, 15.9, 14, 14, 16, "grey", only="north", north=f"floor_{k}")], solid=False, group="wall")
    prop("floor_13", "Floor Number (13)", [el(2, 2, 15.9, 14, 14, 16, "grey", only="north", north="floor_13")], solid=False, group="wall")
    for n, t in (("women", "Women"), ("men", "Men"), ("janitor", "Janitor")):
        prop("sign_" + n, f"Door Sign ({t})", [el(2.6, 6, 15.4, 13.4, 10, 16, "blue", north="sign_" + n)], solid=False, group="wall")
    prop("mirror", "Restroom Mirror", [el(1, 1, 15.4, 15, 15, 16, "steel", north="mirror")], solid=False, group="wall")
    prop("sink", "Restroom Sink", [el(1.6, 9, 5, 14.4, 13, 16, "porcelain"), el(3, 13, 6, 13, 13.06, 13, "light"), el(7.4, 13, 13, 8.6, 16, 14.2, "steel"), el(7.4, 15.2, 9.6, 8.6, 16, 13, "steel"), el(7, 0, 12, 9, 9, 15, "steel")], group="wall0")
    prop("toilet", "Toilet", [el(4.4, 0, 4, 11.6, 6, 13, "porcelain"), el(3.4, 6, 2, 12.6, 7.6, 12.4, "porcelain", up="light"), el(2.6, 7, 12, 13.4, 15.4, 16, "porcelain"), el(3.4, 7.6, 2, 12.6, 8.4, 12, "white")], group="wall0")
    prop("dryer", "Hand Dryer", [el(3.4, 3, 11.6, 12.6, 12, 16, "white"), el(6.4, 2, 11, 9.6, 3, 13, "steel"), el(7, 7, 11, 9, 9, 11.6, "steel")], solid=False, group="wall")
    prop("stall", "Stall Partition", [el(7.4, 3, 0, 8.6, 30, 16, "stall"), el(7.5, 0, 7.4, 8.5, 3, 8.6, "steel")], group="floor")
    prop("stall_door", "Stall Door", [el(1, 3, 7.4, 15, 30, 8.4, "stall"), el(0, 0, 7, 1, 32, 8.8, "stall"), el(12.4, 15, 6.8, 13.6, 17, 7.4, "steel")], group="floor")
    prop("cleaning", "Mop and Bucket", [el(3, 0, 4, 11, 7, 12, "tape"), el(3.6, 6, 4.6, 10.4, 6.1, 11.4, "grey"), el(9, 3, 8, 9.8, 30, 8.8, "wood", rot=("z", -8, [9, 3, 8])), el(7, 1, 6, 10, 6, 10, "paper")], group="floor")
    prop("blind", "Blind", [el(0, 15, 13.6, 16, 16, 15.6, "white"), el(0, 0, 14.6, 16, 15, 15, "white", north="blinds", south="blinds")], solid=False, group="wall")
    prop("blind_half", "Blind (Half Down)", [el(0, 15, 13.6, 16, 16, 15.6, "white"), el(0, 8, 14.6, 16, 15, 15, "white", north="blinds", south="blinds")], solid=False, group="wall")
    prop("blind_broken", "Blind (Hanging)", [el(0, 15, 13.6, 16, 16, 15.6, "white"), el(0, 4, 14.4, 16, 14.4, 14.8, "white", north="blinds", south="blinds", rot=("z", 22.5, [1, 15, 14.6]))], solid=False, group="wall")
    # ---- ceilings (hung under the tiles: y = 16 is the tiles' underside)
    prop("vent", "Air Vent", [el(1, 15.4, 1, 15, 16, 15, "light", down="vent")], solid=False, group="ceiling")
    prop("smoke", "Smoke Detector", cyl(8, 8, 2.4, 14.6, 16, "white") + [el(9, 14.5, 8.6, 9.4, 14.7, 9, "red", glow=15)], solid=False, group="ceiling")
    prop("sprinkler", "Sprinkler Head", cyl(8, 8, 1.6, 15.6, 16, "steel") + [el(7.6, 14, 7.6, 8.4, 15.6, 8.4, "brass"), el(7, 13.8, 7, 9, 14, 9, "brass")], solid=False, group="ceiling")
    prop("speaker", "Ceiling Speaker", [el(2.4, 15.5, 2.4, 13.6, 16, 13.6, "white", down="speaker")], solid=False, group="ceiling")
    prop("sag", "Sagging Ceiling Tile", [el(0, 11, .2, 15.8, 11.8, 15.8, "tile", rot=("z", 22.5, [0, 15.4, 8]))], solid=False, group="ceiling")
    prop("duct", "Duct", [el(0, 3, 3, 16, 13, 13, "duct"), el(7, 2.6, 2.6, 9, 13.4, 13.4, "steel")], solid=False, group="ceiling")
    prop("pipes", "Pipes", [el(0, 9, 3, 16, 11, 5, "pipe"), el(0, 10, 7, 16, 11.4, 8.4, "red"), el(0, 8, 11, 16, 10.6, 13.6, "pipe")], solid=False, group="ceiling")
    # ---- on the floor
    for n, t in (("litter", "Scattered Paper"), ("plaster", "Plaster Flakes"), ("shards", "Broken Glass"), ("stain", "Carpet Stain")):
        prop(n, t, [el(0, .08, 0, 16, .1, 16, n, only="up", up=n)], solid=False, group="flat")
    prop("tile_down", "Fallen Ceiling Tile", [el(1, .1, 2, 14, .9, 9, "tile", up="tile"), el(5, .4, 8, 15, 1.2, 14.6, "tile", up="tile", rot=("y", 14, [10, 0, 11]))], solid=False, group="flat")
    prop("blind_down", "Fallen Blind", [el(0, .1, 5, 16, .8, 6, "white"), el(1, .1, 6, 15, .5, 14, "white", up="blinds", rot=("y", 6, [8, 0, 10]))], solid=False, group="flat")
    prop("carpet_roll", "Rolled-Up Carpet", [dict(e) for e in [el(0, 0, 5, 16, 8, 13, "blue"), el(0, 1.6, 3.6, 16, 6.4, 14.4, "blue"), el(0, .6, 4, 16, 7.4, 14, "cloth")]], group="floor")
    prop("call", "Lift Call Button", [el(5, 2, 15.4, 11, 11, 16, "steel"), el(6.6, 7, 14.9, 9.4, 9.6, 15.5, "white", glow=8), el(6.6, 3.4, 14.9, 9.4, 6, 15.5, "white")], solid=False, group="wall")
    S.draw("lift_sign", (14, 12, 12), lambda d, W, H: [d.polygon((W * .1, H * .7, W * .3, H * .7, W * .2, H * .25), fill=(210, 60, 30)), d.text((W * .66, H * .5), "2", fill=(230, 70, 34), font=S.font(int(H * .8)), anchor="mm")], (32, 16), 2)
    prop("indicator", "Lift Indicator", [el(3, 4, 15, 13, 9, 16, "steel", north="lift_sign", glow=9)], solid=False, light=2, group="wall")
    prop("indicator_dead", "Dead Lift Indicator", [el(3, 4, 15, 13, 9, 16, "steel"), el(4, 4.8, 14.9, 12, 8.2, 15.2, "black")], solid=False, group="wall")
    prop("cord", "Loose Wires", [el(7.6, 2, 7.6, 8, 16, 8, "black"), el(8.6, 6, 8.2, 9, 16, 8.6, "red"), el(6.8, 9, 7, 7.2, 16, 7.4, "blue")], solid=False, group="ceiling")


def doors():
    """Four doors that open: wood with a narrow window, dark red, glass, and the stairwells' fire door."""
    def leaf(n, c, fn):
        im = Image.new("RGBA", (128, 256), tuple(c) + (255,))
        d = ImageDraw.Draw(im)
        fn(d)
        im = im.resize((32, 64), Image.LANCZOS)
        a = np.asarray(im, float).copy()
        a[..., :3] += ((S.rng.random((64, 32)) - .5) * 7)[..., None]
        save(a[:32], n + "_top")
        save(a[32:], n + "_bottom")

    def edge(d, c):
        d.rectangle((0, 0, 127, 255), outline=c + (255,), width=5)

    def handle(d):
        d.rectangle((104, 132, 118, 138), fill=(180, 180, 176, 255))
        d.ellipse((108, 126, 120, 144), fill=(196, 196, 190, 255))
    grain = lambda d, c: [d.line((x, 0, x + (x * 7) % 9 - 4, 256), fill=c + (255,), width=2) for x in range(4, 128, 9)]
    leaf("door_wood", (152, 104, 62), lambda d: [grain(d, (138, 92, 54)), edge(d, (110, 72, 42)), d.rectangle((86, 26, 106, 112), fill=(188, 206, 208, 255), outline=(96, 62, 36, 255), width=4), handle(d)])
    leaf("door_red", (104, 30, 28), lambda d: [edge(d, (74, 20, 20)), d.rectangle((16, 18, 112, 112), outline=(82, 22, 22, 255), width=4), d.rectangle((16, 150, 112, 236), outline=(82, 22, 22, 255), width=4), handle(d)])
    leaf("door_glass", (150, 154, 158), lambda d: [d.rectangle((14, 14, 113, 122), fill=(0, 0, 0, 0)), d.rectangle((14, 142, 113, 236), fill=(0, 0, 0, 0)), d.line((24, 100, 70, 26), fill=(226, 236, 238, 255), width=5), handle(d)])
    leaf("door_fire", (120, 128, 134), lambda d: [edge(d, (92, 98, 104)), d.rectangle((84, 24, 104, 104), fill=(200, 212, 212, 255), outline=(60, 64, 68, 255), width=4), d.rectangle((10, 138, 118, 150), fill=(196, 40, 34, 255)), d.rectangle((20, 180, 108, 232), fill=(150, 156, 160, 255))])
    leaf("door_roof", (118, 74, 52), lambda d: [edge(d, (84, 50, 36)), d.rectangle((10, 128, 118, 140), fill=(150, 150, 148, 255))] + [d.ellipse((x, y, x + r, y + r), fill=(150, 90, 56, 255)) for x, y, r in ((20, 30, 26), (70, 60, 18), (30, 190, 34), (84, 210, 22), (60, 14, 14))])
    for n, t in (("roof", "Rusted Door"), ("wood", "Office Door"), ("red", "Dark Red Office Door"), ("glass", "Glass Office Door"), ("fire", "Stairwell Fire Door")):
        name = "of_door_" + n
        v = {}
        for half in ("lower", "upper"):
            for hinge in ("left", "right"):
                for op in (False, True):
                    m = f"{name}_{'bottom' if half == 'lower' else 'top'}_{hinge}{'_open' if op else ''}"
                    w(R + f"models/block/{m}.json", {"parent": f"minecraft:block/door_{'bottom' if half == 'lower' else 'top'}_{hinge}{'_open' if op else ''}", "textures": {"top": f"backrooms:block/of/door_{n}_top", "bottom": f"backrooms:block/of/door_{n}_bottom"}})
                    for f, y in (("east", 0), ("south", 90), ("west", 180), ("north", 270)):
                        q = (y + (0 if not op else 90 if hinge == "left" else 270)) % 360
                        v[f"facing={f},half={half},hinge={hinge},open={str(op).lower()}"] = dict({"model": "backrooms:block/" + m}, **({"y": q} if q else {}))
        w(R + f"blockstates/{name}.json", {"variants": v})
        w(R + f"blockstates/{name}_shut.json", {"variants": v})
        w(R + f"items/{name}_shut.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/" + name}})
        if n != "roof":                                                                 # (there is no locked one: the only rusted door opens)
            S.MADE[name + "_shut"] = t + " (Locked)"
        im = Image.new("RGBA", (32, 64))
        for k, h in enumerate(("top", "bottom")):
            im.paste(Image.open(S.B + f"door_{n}_{h}.png").convert("RGBA"), (0, 32 * k))
        ic = Image.new("RGBA", (32, 32))
        ic.paste(im.resize((16, 32), Image.LANCZOS), (8, 0))
        ic.save(R + f"textures/item/{name}.png")
        w(R + f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "backrooms:item/" + name}})
        w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/" + name}})
        S.MADE[name] = t


def built():
    """Cubicle walls (a post, and an arm to each side they join) and the carpet that has sunk."""
    save(flat((156, 158, 160), 32, 16), "fabric_grey")
    save(flat((206, 194, 146), 32, 16), "fabric_cream")
    save(flat((58, 60, 64), 32, 6), "cap")
    for col, t in (("grey", "Grey"), ("cream", "Yellowed")):
        for top in (False, True):
            n = f"of_partition_{col}" + ("_top" if top else "")
            tex = {"a": f"backrooms:block/of/fabric_{col}", "c": "backrooms:block/of/cap", "particle": f"backrooms:block/of/fabric_{col}"}

            def box(a, b, t_, skip=()):
                return {"from": a, "to": b, "faces": {f: {"texture": t_} for f in S.FACES if f not in skip}}
            h = 7 if top else 16
            post = [box([6.5, 0, 6.5], [9.5, h, 9.5], "#a", ("up", "down"))]
            arm = [box([6.75, 0, 0], [9.25, h, 6.5], "#a", ("up", "down", "south", "north"))]
            if top:
                post.append(box([6.25, 7, 6.25], [9.75, 8, 9.75], "#c"))
                arm.append(box([6.25, 7, 0], [9.75, 8, 6.25], "#c", ("south", "north")))
            else:
                post.append(box([6.4, 0, 6.4], [9.6, 1.6, 9.6], "#c", ("down",)))
                arm.append(box([6.6, 0, 0], [9.4, 1.6, 6.4], "#c", ("down", "south", "north")))
            w(R + f"models/block/{n}_post.json", {"parent": "minecraft:block/block", "textures": tex, "elements": post})
            w(R + f"models/block/{n}_arm.json", {"parent": "minecraft:block/block", "textures": tex, "elements": arm})
            w(R + f"models/block/{n}_item.json", {"parent": "minecraft:block/block", "textures": tex, "elements": post + arm})
            w(R + f"items/{n}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/{n}_item"}})
            w(R + f"blockstates/{n}.json", {"multipart": [{"apply": {"model": f"backrooms:block/{n}_post"}}] + [{"when": {f: "true"}, "apply": dict({"model": f"backrooms:block/{n}_arm"}, **({"y": y} if y else {}))} for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))]})
            S.MADE[n] = f"{t} Cubicle Wall" + (" Top" if top else "")
    save(flat((176, 160, 138), 64, 26), "sunk")
    v = {}
    for k in range(8):
        w(R + f"models/block/of_sunk_{k}.json", {"parent": "minecraft:block/block", "textures": {"a": "backrooms:block/of/sunk", "particle": "backrooms:block/of/sunk"},
                                                "elements": [{"from": [0, 0, 0], "to": [16, 16 - k, 16], "faces": {f: dict({"texture": "#a"}, **({"cullface": f} if f != "up" or k == 0 else {})) for f in S.FACES}}]})
        v[f"depth={k}"] = {"model": f"backrooms:block/of_sunk_{k}"}
    w(R + "blockstates/of_sunk.json", {"variants": v})
    w(R + "items/of_sunk.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/of_sunk_3"}})
    S.MADE["of_sunk"] = "Sunken Carpet"


def lifts():
    """The lifts: their doors (three blocks across, two high), the car, the call button, the indicator over the doors, the plate of buttons; and the painted view from The Window."""
    def steel(size, fn=None):
        W, H = size
        a = np.zeros((H, W, 3)) + 158 + (S.rng.random((1, W)) - .5)[..., None] * 16 + (S.rng.random((H, W)) - .5)[..., None] * 5
        im = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8))
        if fn:
            fn(ImageDraw.Draw(im))
        return im
    front = steel((96, 64), lambda d: [d.line((47, 0, 47, 64), fill=(54, 56, 58), width=2), d.line((0, 0, 0, 64), fill=(90, 92, 94), width=2), d.line((95, 0, 95, 64), fill=(90, 92, 94), width=2), d.line((0, 0, 96, 0), fill=(90, 92, 94), width=2),
                                       d.rectangle((0, 60, 96, 64), fill=(112, 114, 116))])
    v = {}
    for c in range(3):
        for h in (False, True):
            t = f"lift_door_{c}_{'high' if h else 'low'}"
            front.crop((32 * c, 0 if h else 32, 32 * c + 32, 32 if h else 64)).save(S.B + t + ".png")
            back = f"lift_door_{2 - c}_{'high' if h else 'low'}"
            tex = {"a": "backrooms:block/of/" + t, "b": "backrooms:block/of/" + back, "particle": "backrooms:block/of/" + t}
            w(R + f"models/block/of_{t}.json", {"parent": "minecraft:block/block", "textures": tex, "elements": [{"from": [0, 0, 7], "to": [16, 16, 9], "faces": {
                "south": {"texture": "#a"}, "north": {"texture": "#b"}, "east": {"texture": "#a", "uv": [0, 0, 2, 16]}, "west": {"texture": "#a", "uv": [0, 0, 2, 16]}, "up": {"texture": "#a", "uv": [0, 0, 16, 2]}}}]})
            x = {0: (0, 1.5), 2: (14.5, 16)}.get(c)
            w(R + f"models/block/of_{t}_open.json", {"textures": tex} if x is None else {"parent": "minecraft:block/block", "textures": tex, "elements": [{"from": [x[0], 0, 7], "to": [x[1], 16, 9], "faces": {f: {"texture": "#a", "uv": [0, 0, 2, 16]} for f in ("north", "south", "east", "west")}}]})
            for o in (False, True):
                v[f"col={c},high={str(h).lower()},open={str(o).lower()}"] = {"model": f"backrooms:block/of_{t}" + ("_open" if o else "")}
    w(R + "blockstates/of_lift_door.json", {"variants": v})
    w(R + "items/of_lift_door.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/of_lift_door_1_low"}})
    S.MADE["of_lift_door"] = "Lift Door"
    # the car, for the entity's own drawing: one picture, 64 x 128: floor, ceiling, walls, the plate of buttons
    sheet = Image.new("RGB", (128, 128), (120, 120, 120))
    fl = Image.fromarray(np.clip(np.zeros((64, 64, 3)) + np.array((70, 66, 64)) + (S.rng.random((64, 64)) - .5)[..., None] * 18, 0, 255).astype(np.uint8))
    sheet.paste(fl, (0, 0))
    ce = steel((64, 64), lambda d: [d.rectangle((8 + 26 * a, 8 + 26 * b, 28 + 26 * a, 28 + 26 * b), fill=(250, 248, 236), outline=(120, 120, 118)) for a in (0, 1) for b in (0, 1)])
    sheet.paste(ce, (64, 0))
    wa = Image.fromarray(np.clip(np.zeros((64, 64, 3)) + np.array((126, 94, 62)) + (S.rng.random((1, 64)) - .5)[..., None] * 26 + (S.rng.random((64, 64)) - .5)[..., None] * 6, 0, 255).astype(np.uint8))
    d = ImageDraw.Draw(wa)
    for x in (0, 21, 42, 63):
        d.line((x, 0, x, 64), fill=(84, 60, 38))
    d.rectangle((0, 58, 64, 64), fill=(96, 98, 100))
    d.rectangle((0, 34, 64, 36), fill=(176, 178, 180))
    d.line((0, 37, 64, 37), fill=(70, 50, 32))
    sheet.paste(wa, (0, 64))
    pl = steel((32, 64), lambda d: [d.rectangle((0, 0, 31, 63), outline=(90, 92, 94)), d.rectangle((6, 4, 25, 13), fill=(20, 8, 8))] + [d.ellipse((5 + 13 * (k % 2), 18 + 12 * (k // 2), 13 + 13 * (k % 2), 26 + 12 * (k // 2)), fill=(236, 226, 186), outline=(70, 70, 70)) for k in range(6)]
               + [d.ellipse((12, 54, 20, 62), fill=(176, 40, 34), outline=(70, 20, 20))])
    dd = ImageDraw.Draw(pl)
    for k in range(6):
        dd.text((9.5 + 13 * (k % 2), 22.5 + 12 * (k // 2)), str(k + 1), fill=(30, 30, 30), font=S.font(7), anchor="mm")
    sheet.paste(pl, (64, 64))
    os.makedirs(R + "textures/entity", exist_ok=True)
    sheet.save(R + "textures/entity/office_lift.png")
    # what's across the way: another office building at night, one window lit, and somebody in it who is looking this way
    W, H = 256, 64
    im = Image.new("RGB", (W * 2, H * 2), (16, 18, 24))
    d = ImageDraw.Draw(im)
    d.rectangle((20, 0, W * 2 - 26, H * 2), fill=(46, 48, 52))
    for fl_ in range(3):
        y = 6 + fl_ * 44
        for k in range(15):
            x = 32 + k * 29
            d.rectangle((x, y, x + 22, y + 32), fill=(20, 24, 30) if (k * 7 + fl_ * 5) % 11 else (54, 56, 50), outline=(66, 68, 72))
    x, y = 32 + 8 * 29, 6 + 44
    d.rectangle((x, y, x + 22, y + 32), fill=(214, 206, 160), outline=(90, 90, 84))
    d.rectangle((x + 1, y + 1, x + 21, y + 3), fill=(250, 248, 220))
    d.ellipse((x + 8.6, y + 9, x + 13.4, y + 15), fill=(16, 16, 18))
    d.rectangle((x + 7, y + 15, x + 15, y + 31), fill=(16, 16, 18))
    im = im.resize((W, H), Image.LANCZOS)
    v = {}
    for k in range(8):
        for h in (False, True):
            n = f"view_{k}_{'high' if h else 'low'}"
            q = im.crop((32 * k, 0 if h else 32, 32 * k + 32, 32 if h else 64))
            e = ImageDraw.Draw(q)
            e.rectangle((0, 0 if h else 29, 31, 2 if h else 31), fill=(176, 178, 176))
            if k % 4 == 0: e.rectangle((0, 0, 1, 31), fill=(176, 178, 176))
            if k % 4 == 3: e.rectangle((30, 0, 31, 31), fill=(176, 178, 176))
            q.save(S.B + n + ".png")
            w(R + f"models/block/of_{n}.json", {"parent": "minecraft:block/block", "textures": {"v": "backrooms:block/of/" + n, "w": "backrooms:block/of/white", "particle": "backrooms:block/of/" + n},
                                                "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "light_emission": 9, "faces": dict({f: {"texture": "#w", "cullface": f} for f in ("east", "west", "south", "up", "down")}, north={"texture": "#v", "cullface": "north"})}]})
            for f, r in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
                v[f"facing={f},high={str(h).lower()},variant={k}"] = dict({"model": f"backrooms:block/of_{n}"}, **({"y": r} if r else {}))
    w(R + "blockstates/of_window_view.json", {"variants": v})
    w(R + "items/of_window_view.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/of_view_0_low"}})
    S.MADE["of_window_view"] = "Office Window"


def main():
    textures()
    props()
    doors()
    built()
    lifts()
    sys.modules.setdefault("make_offices2", sys.modules[__name__])                         # (it draws with this file's own helpers)
    import make_offices3
    make_offices3.main()
    w("src/main/resources/data/backrooms/office_props.json", S.PROPS)
    lang = json.load(open(R + "lang/en_us.json"))
    for n, t in S.MADE.items():
        lang["block.backrooms." + n] = t
    open(R + "lang/en_us.json", "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
    for p in ("wither_immune", "dragon_immune"):
        q = f"src/main/resources/data/minecraft/tags/block/{p}.json"
        d = json.load(open(q))
        have = set(d["values"])
        d["values"] += ["backrooms:" + n for n in S.MADE if "backrooms:" + n not in have]
        open(q, "w").write(json.dumps(d, indent=1))
    print(len(S.MADE), "blocks,", len(S.PROPS), "objects, most parts", max(len(p["parts"]) for p in S.PROPS))


if __name__ == "__main__":
    main()
