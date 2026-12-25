#!/usr/bin/env python3
"""The Poolrooms' objects and the furniture of its enclosed rooms [22 Dec]. Run from the repository root:  python3 tools/make_pools4.py

Uses make_studio3.py's boxes-to-parts tools with its own names and textures: every object is a list of boxes in pixels as if it faces north (its front towards z = 0, the wall
behind it at z = 16). Writes the textures, models, blockstates, items, names and data/backrooms/pool_props.json, which net.lal.backrooms.pools.PoolProps reads.
"""
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from PIL import Image
import numpy as np
import make_studio3 as S
from make_studio3 import draw, el, flat, font, framed, move, prop, ring, save, w

R = S.R
S.PRE, S.DIR, S.B = "po_", "po/", R + "textures/block/po/"
S.rng = np.random.default_rng(22)
os.makedirs(S.B, exist_ok=True)


# ------------------------------------------------------------------------------------------------ textures
def textures():
    for n, c, g in (("white", (232, 234, 232), 4), ("cream", (226, 214, 184), 5), ("red", (196, 40, 34), 7), ("blue", (52, 104, 178), 7), ("yellow", (236, 194, 48), 7), ("green", (64, 146, 96), 7),
                    ("orange", (232, 116, 40), 7), ("pink", (228, 140, 168), 6), ("black", (30, 31, 34), 6), ("dark", (62, 66, 70), 6), ("grey", (148, 154, 156), 6), ("steel", (172, 180, 184), 6),
                    ("chrome", (206, 212, 216), 4), ("brass", (164, 130, 66), 8), ("wood", (150, 108, 66), 12), ("paper", (238, 234, 218), 5), ("towel", (216, 226, 228), 16), ("towel_b", (92, 148, 186), 16),
                    ("towel_wet", (142, 160, 166), 12), ("foam_b", (72, 150, 206), 10), ("foam_y", (238, 206, 74), 10), ("foam_r", (218, 78, 70), 10), ("foam_g", (110, 190, 110), 10), ("rubber", (44, 46, 50), 7),
                    ("canvas", (70, 88, 104), 12), ("canvas2", (134, 62, 54), 12), ("glass", (150, 196, 206), 5), ("water", (120, 176, 188), 6), ("soil", (74, 56, 42), 14), ("leaf", (54, 124, 62), 16),
                    ("card", (176, 140, 96), 10), ("concrete", (142, 142, 138), 12), ("lamp", (255, 246, 214), 3), ("lamp_b", (176, 232, 255), 3), ("locker", (86, 130, 150), 6), ("pump", (58, 104, 98), 9),
                    ("pipe", (128, 140, 142), 9), ("partition", (206, 216, 214), 4), ("screen", (24, 34, 44), 3), ("glow", (120, 190, 220), 5), ("grout", (206, 202, 190), 9), ("sheet", (230, 232, 230), 8)):
        save(flat(c, 16, g), n)
    save(Image.open(R + "textures/block/pt_tile.png").convert("RGBA"), "tile")           # (the tiled bench is made of the walls' own tile)

    def clock(h, m):
        def f(d, W, H):
            d.ellipse((W * .03, H * .03, W * .97, H * .97), fill=(244, 246, 242), outline=(44, 90, 140), width=W // 16)
            for k in range(60):
                an = k * math.pi / 30
                r0 = .36 if k % 5 == 0 else .41
                d.line((W * (.5 + r0 * math.cos(an)), H * (.5 + r0 * math.sin(an)), W * (.5 + .435 * math.cos(an)), H * (.5 + .435 * math.sin(an))), fill=(180, 40, 34) if k % 15 == 0 else (30, 34, 38), width=W // (50 if k % 5 == 0 else 110))
            a, b = (h % 12 + m / 60) * math.pi / 6 - math.pi / 2, m * math.pi / 30 - math.pi / 2
            d.line((W * .5, H * .5, W * (.5 + .22 * math.cos(a)), H * (.5 + .22 * math.sin(a))), fill=(20, 22, 26), width=W // 22)
            d.line((W * .5, H * .5, W * (.5 + .34 * math.cos(b)), H * (.5 + .34 * math.sin(b))), fill=(20, 22, 26), width=W // 34)
        return f
    for k, (h, m) in enumerate(((1, 50), (4, 7), (9, 33), (11, 58), (6, 21), (3, 44))):
        draw(f"clock{k}", (0, 0, 0, 0), clock(h, m), (48, 48), g=2)

    def words(n, bg, fg, lines, size=(64, 48), edge=None, pic=None):
        def f(d, W, H):
            if edge:
                d.rectangle((0, 0, W, H), outline=edge, width=W // 22)
            if pic:
                pic(d, W, H)
            y = .10 if not pic else .60
            for t, s in lines:
                q = font(H * s)
                tw = d.textlength(t, font=q)
                while tw > W * .88:
                    s *= .92
                    q = font(H * s)
                    tw = d.textlength(t, font=q)
                d.text(((W - tw) / 2, H * y), t, font=q, fill=fg)
                y += s * 1.22
        draw(n, bg, f, size, g=3)

    def no(kind):
        def f(d, W, H):
            c, m, r = W * .5, H * .32, H * .24
            if kind == "dive":
                d.line((c - r * .7, m - r * .4, c + r * .3, m + r * .3), fill=(20, 24, 30), width=W // 18)
                d.ellipse((c + r * .2, m + r * .1, c + r * .6, m + r * .5), fill=(20, 24, 30))
            else:
                d.ellipse((c - r * .1, m - r * .8, c + r * .3, m - r * .4), fill=(20, 24, 30))
                d.line((c, m - r * .3, c - r * .1, m + r * .2, c + r * .5, m + r * .6), fill=(20, 24, 30), width=W // 20)
                d.line((c - r * .1, m + r * .2, c - r * .6, m + r * .5), fill=(20, 24, 30), width=W // 20)
            d.ellipse((c - r, m - r, c + r, m + r), outline=(196, 30, 26), width=W // 20)
            d.line((c - r * .7, m - r * .7, c + r * .7, m + r * .7), fill=(196, 30, 26), width=W // 20)
        return f
    words("sign_dive", (246, 246, 242), (196, 30, 26), [("NO DIVING", .22)], edge=(196, 30, 26), pic=no("dive"))
    words("sign_run", (246, 246, 242), (196, 30, 26), [("NO RUNNING", .20)], edge=(196, 30, 26), pic=no("run"))
    words("sign_shower", (44, 96, 164), (244, 246, 246), [("PLEASE", .16), ("SHOWER", .24), ("BEFORE", .16), ("SWIMMING", .18)])
    words("sign_deep", (236, 194, 48), (24, 24, 26), [("DEEP", .34), ("WATER", .30)], edge=(24, 24, 26))
    words("sign_staff", (240, 240, 236), (30, 60, 90), [("STAFF", .30), ("ONLY", .30)], edge=(30, 60, 90))
    words("depth_m", (244, 246, 242), (24, 44, 84), [("1.8 m", .46)], (48, 24))
    words("depth_ft", (244, 246, 242), (24, 44, 84), [("6 FT", .46)], (48, 24))
    words("rules", (244, 246, 242), (30, 56, 96), [("POOL RULES", .105), ("1 Shower first.", .066), ("2 No running.", .066), ("3 No diving.", .066), ("4 No glass.", .066), ("5 Stay in your lane.", .066), ("6 Listen for", .066), ("the whistle.", .066), ("7 Do not follow", .066), ("the lights down.", .066)], (64, 88), edge=(30, 56, 96))

    def notices(d, W, H):
        d.rectangle((0, 0, W, H), outline=(120, 84, 48), width=W // 40)
        q = np.random.default_rng(8)
        for k, c in enumerate(((240, 236, 218), (206, 224, 232), (240, 214, 170), (238, 238, 232), (222, 200, 206))):
            x, y = W * (.05 + .185 * k), H * (.1 + .25 * q.random())
            d.polygon((x, y, x + W * .15, y + H * .02, x + W * .145, y + H * .46, x + W * .11, y + H * .52, x - W * .005, y + H * .5), fill=c)
            for t in range(6):
                d.line((x + W * .02, y + H * (.1 + .055 * t), x + W * (.05 + .08 * q.random()), y + H * (.1 + .055 * t)), fill=(96, 98, 104), width=W // 170)
            d.ellipse((x + W * .065, y + H * .02, x + W * .085, y + H * .02 + W * .02), fill=(196, 40, 34))
    draw("notices", (182, 140, 92), notices, (128, 64), g=12)

    def team(d, W, H):
        d.rectangle((0, 0, W, H * .55), fill=(150, 160, 150))
        d.rectangle((0, H * .55, W, H), fill=(118, 142, 142))
        for row, (y, n) in enumerate(((.36, 6), (.56, 5))):
            for k in range(n):
                x = W * (.12 + (.76 / (n - 1)) * k)
                d.rectangle((x - W * .05, H * (y + .09), x + W * .05, H * (y + .34)), fill=(66, 74, 92) if row else (92, 98, 110))
                for q in range(5):
                    v = 172 + 8 * q
                    r_ = W * (.052 - .007 * q)
                    d.ellipse((x - r_ * .9, H * y - r_ * 1.1, x + r_ * .9, H * y + r_ * 1.1), fill=(v, int(v * .88), int(v * .76)))
        d.text((W * .2, H * .86), "SWIM TEAM", font=font(H * .1), fill=(230, 228, 210))
    draw("team", (150, 160, 150), team, (80, 60), g=9)
    draw("thermo", (240, 242, 238), lambda d, W, H: [d.rectangle((W * .44, H * .1, W * .56, H * .8), fill=(214, 220, 220)), d.rectangle((W * .47, H * .34, W * .53, H * .8), fill=(200, 34, 30)), d.ellipse((W * .36, H * .74, W * .64, H * .74 + W * .28), fill=(200, 34, 30)),
                                                      [d.line((W * .6, H * (.12 + .066 * k), W * (.82 if k % 2 else .72), H * (.12 + .066 * k)), fill=(40, 44, 48), width=W // 24) for k in range(10)]], (24, 56))
    draw("phonebox", (196, 40, 34), lambda d, W, H: [d.rectangle((W * .08, H * .05, W * .92, H * .95), outline=(150, 24, 20), width=W // 24), d.text((W * .14, H * .72), "EMERGENCY", font=font(H * .11), fill=(250, 246, 240))], (40, 48))
    draw("stopplate", (236, 194, 48), lambda d, W, H: [d.text((W * .1, H * .02), "EMERGENCY", font=font(H * .14), fill=(20, 20, 20)), d.text((W * .3, H * .80), "STOP", font=font(H * .16), fill=(20, 20, 20))], (48, 48))
    draw("vent", (196, 202, 202), lambda d, W, H: [[d.rectangle((W * .08, H * (.1 + .105 * k), W * .92, H * (.155 + .105 * k)), fill=(48, 54, 58)) for k in range(8)]], (48, 48))
    draw("gauge", (0, 0, 0, 0), lambda d, W, H: [d.ellipse((W * .02, H * .02, W * .98, H * .98), fill=(244, 244, 238), outline=(60, 64, 68), width=W // 12), d.arc((W * .2, H * .2, W * .8, H * .8), 150, 390, fill=(30, 30, 34), width=W // 24), d.arc((W * .2, H * .2, W * .8, H * .8), 340, 390, fill=(200, 34, 30), width=W // 14),
                                                 d.line((W * .5, H * .5, W * .7, H * .3), fill=(200, 34, 30), width=W // 20)], (24, 24), g=2)
    draw("mirror", (176, 194, 198), lambda d, W, H: [d.polygon((W * .1, H, W * .55, 0, W * .72, 0, W * .27, H), fill=(204, 218, 220)), d.polygon((W * .5, H, W * .95, 0, W, 0, W, H * .06, W * .58, H), fill=(194, 210, 214)), d.rectangle((0, H * .78, W, H), fill=(150, 176, 178))], (64, 64), g=2)
    draw("skim", (232, 234, 232), lambda d, W, H: [d.rectangle((W * .08, H * .18, W * .92, H * .82), fill=(22, 34, 42)), [d.line((W * (.08 + .12 * k), H * .18, W * (.08 + .12 * k), H * .82), fill=(120, 134, 138), width=W // 50) for k in range(8)]], (48, 32))
    draw("vend", (28, 34, 44), lambda d, W, H: [d.rectangle((W * .06, H * .05, W * .70, H * .74), fill=(18, 24, 32), outline=(80, 88, 96), width=W // 60),
                                              [[d.rectangle((W * (.11 + .145 * c), H * (.09 + .125 * r_), W * (.20 + .145 * c), H * (.175 + .125 * r_)), fill=((92, 40, 38), (38, 62, 92), (92, 84, 44), (44, 82, 58))[(c + 2 * r_) % 4]) for c in range(4) if (c * 3 + r_) % 5] for r_ in range(5)],
                                              d.rectangle((W * .76, H * .12, W * .94, H * .22), fill=(40, 52, 48)), d.rectangle((W * .78, H * .30, W * .92, H * .46), fill=(60, 66, 72)), d.rectangle((W * .10, H * .80, W * .66, H * .92), fill=(8, 10, 12)), d.text((W * .74, H * .56), "COLD", font=font(H * .05), fill=(120, 130, 140))], (64, 128))
    draw("wetfloor", (240, 200, 44), lambda d, W, H: [d.text((W * .1, H * .10), "WET", font=font(H * .2), fill=(24, 24, 26)), d.text((W * .1, H * .30), "FLOOR", font=font(H * .17), fill=(24, 24, 26)), d.line((W * .3, H * .86, W * .5, H * .62, W * .74, H * .82), fill=(24, 24, 26), width=W // 12), d.ellipse((W * .48, H * .52, W * .62, H * .52 + W * .14), fill=(24, 24, 26))], (32, 56))
    draw("drum", (62, 116, 176), lambda d, W, H: [d.rectangle((W * .1, H * .2, W * .9, H * .74), fill=(240, 240, 234)), d.text((W * .15, H * .24), "CHLORINE", font=font(H * .14), fill=(30, 40, 60)), d.polygon((W * .5, H * .40, W * .68, H * .66, W * .32, H * .66), fill=(240, 190, 40)), d.rectangle((W * .485, H * .48, W * .515, H * .60), fill=(20, 20, 20))], (48, 48))
    draw("radio", (150, 54, 46), lambda d, W, H: [[d.line((W * .06, H * (.2 + .07 * k), W * .46, H * (.2 + .07 * k)), fill=(60, 22, 20), width=W // 60) for k in range(10)], d.rectangle((W * .54, H * .16, W * .94, H * .44), fill=(226, 214, 170)), d.line((W * .7, H * .16, W * .7, H * .44), fill=(196, 40, 34), width=W // 60),
                                                 d.ellipse((W * .56, H * .56, W * .70, H * .56 + W * .14), fill=(214, 206, 190)), d.ellipse((W * .78, H * .56, W * .92, H * .56 + W * .14), fill=(214, 206, 190))], (64, 40))
    draw("phone", (18, 26, 36), lambda d, W, H: [d.rectangle((W * .1, H * .08, W * .9, H * .92), fill=(66, 122, 150)), d.text((W * .2, H * .2), "1", font=font(H * .2), fill=(240, 246, 250)), d.rectangle((W * .2, H * .5, W * .8, H * .56), fill=(196, 224, 236)), d.rectangle((W * .2, H * .64, W * .6, H * .69), fill=(150, 192, 210))], (24, 44))
    draw("logbook", (238, 234, 218), lambda d, W, H: [d.line((W * .5, 0, W * .5, H), fill=(180, 174, 156), width=W // 40), [[d.line((W * (.06 + .5 * s), H * (.14 + .1 * k), W * (.30 + .5 * s + .12 * ((k * 3 + s) % 3) / 2), H * (.14 + .1 * k)), fill=(52, 66, 110), width=W // 80) for k in range(8)] for s in (0, 1)]], (64, 44))
    draw("lockerdoor", (86, 130, 150), lambda d, W, H: [d.rectangle((W * .04, H * .01, W * .96, H * .99), outline=(58, 94, 112), width=W // 26), [d.line((W * .26, H * (.07 + .022 * k), W * .74, H * (.07 + .022 * k)), fill=(48, 78, 94), width=W // 34) for k in range(5)], d.rectangle((W * .74, H * .48, W * .84, H * .55), fill=(196, 204, 208)), d.rectangle((W * .36, H * .22, W * .64, H * .26), fill=(224, 224, 214))], (32, 72))
    draw("lockerin", (40, 60, 70), lambda d, W, H: [d.rectangle((0, H * .2, W, H * .215), fill=(70, 98, 112)), d.line((W * .5, H * .24, W * .5, H * .30), fill=(170, 176, 180), width=W // 20)], (32, 72))
    draw("cubdoor", (206, 216, 214), lambda d, W, H: [d.rectangle((W * .03, H * .01, W * .97, H * .99), outline=(168, 182, 180), width=W // 30), d.ellipse((W * .76, H * .5, W * .86, H * .5 + W * .1), fill=(150, 158, 160))], (32, 64))
    draw("grate", (0, 0, 0, 0), lambda d, W, H: [[d.rectangle((0, H * k / 8, W, H * k / 8 + H / 26), fill=(120, 130, 134, 255)) for k in range(9)], [d.rectangle((W * k / 4, 0, W * k / 4 + W / 40, H), fill=(96, 106, 110, 255)) for k in range(5)], d.rectangle((0, 0, W, H), outline=(146, 156, 160, 255), width=W // 20)], (64, 64))
    draw("drain", (150, 160, 164), lambda d, W, H: [[d.ellipse((W * (.5 + .13 * r_ * math.cos(a) - .035), H * (.5 + .13 * r_ * math.sin(a) - .035), W * (.5 + .13 * r_ * math.cos(a) + .035), H * (.5 + .13 * r_ * math.sin(a) + .035)), fill=(20, 26, 30)) for a in np.arange(0, 6.28, 6.28 / (6 * r_))] for r_ in (1, 2, 3)], (48, 48))
    draw("tilebox", (176, 140, 96), lambda d, W, H: [d.rectangle((W * .08, H * .14, W * .60, H * .60), fill=(236, 238, 232)), [d.line((W * .08, H * (.14 + .115 * k), W * .60, H * (.14 + .115 * k)), fill=(176, 186, 184), width=W // 60) for k in range(5)], [d.line((W * (.08 + .13 * k), H * .14, W * (.08 + .13 * k), H * .60), fill=(176, 186, 184), width=W // 60) for k in range(5)], d.text((W * .1, H * .68), "200 x 200", font=font(H * .15), fill=(60, 44, 28))], (48, 40))
    draw("pad", (222, 220, 206), lambda d, W, H: [[d.line((0, H * k / 2, W, H * k / 2), fill=(176, 172, 156), width=W // 24), d.line((W * k / 2, 0, W * k / 2, H), fill=(176, 172, 156), width=W // 24)] for k in range(3)] + [[d.ellipse((W * (.25 + .5 * i) - W * .03, H * (.25 + .5 * j) - W * .03, W * (.25 + .5 * i) + W * .03, H * (.25 + .5 * j) + W * .03), fill=(160, 154, 138)) for i in range(2)] for j in range(2)], (32, 32), g=7)

    # whole tiles: bare concrete, half-tiled concrete, padding, faded animals
    a = flat((146, 146, 141), 32, 16)
    for _ in range(9):
        x, y = S.rng.integers(0, 31, 2)
        a[y, x] = (96, 96, 92)
    save(a, "bare")
    draw("casing", (58, 104, 98), lambda d, W, H: [d.rectangle((0, 0, W, H), outline=(44, 80, 76), width=W // 16), *[d.ellipse((W * x - W * .05, H * y - W * .05, W * x + W * .05, H * y + W * .05), fill=(120, 150, 146)) for x in (.14, .5, .86) for y in (.14, .86)]], (32, 32), g=9)
    for n, col, pts in (("fish", (226, 128, 84), "fish"), ("duck", (232, 200, 92), "duck"), ("whale", (92, 142, 184), "whale"), ("turtle", (112, 164, 112), "turtle")):
        def f(d, W, H, col=col, k=pts):
            for q in (0, .5):
                d.line((0, H * q, W, H * q), fill=(196, 206, 200), width=W // 30)
                d.line((W * q, 0, W * q, H), fill=(196, 206, 200), width=W // 30)
            e = lambda x, y, r1, r2, c=col: d.ellipse((W * (x - r1), H * (y - r2), W * (x + r1), H * (y + r2)), fill=c)
            if k == "fish":
                e(.44, .5, .26, .17); d.polygon((W * .64, H * .5, W * .88, H * .32, W * .88, H * .68), fill=col); e(.30, .46, .03, .03, (40, 44, 50))
            elif k == "duck":
                e(.52, .60, .28, .18); e(.34, .36, .14, .14); d.polygon((W * .22, H * .34, W * .08, H * .40, W * .22, H * .44), fill=(222, 134, 60)); e(.32, .33, .025, .025, (40, 44, 50))
            elif k == "whale":
                e(.46, .56, .34, .22); d.polygon((W * .74, H * .54, W * .94, H * .30, W * .86, H * .60), fill=col); e(.26, .52, .03, .03, (240, 244, 244)); d.arc((W * .30, H * .14, W * .46, H * .40), 180, 360, fill=col, width=W // 30)
            else:
                e(.5, .52, .27, .19); e(.18, .50, .10, .08, (150, 190, 130)); [e(x, .74, .06, .07, (150, 190, 130)) for x in (.34, .64)]; e(.15, .48, .02, .02, (40, 44, 50))
        draw("animal_" + n, (232, 236, 226), f, (32, 32), g=5)


# ------------------------------------------------------------------------------------------------ shapes
def cyl(cx, cz, r, y1, y2, m, n=8, **k):
    """An upright cylinder: n/2 crossed boxes, cut where a block ends so each part keeps its own piece."""
    out, L, y = [], r * math.tan(math.pi / n), y1
    while y < y2 - 1e-6:
        t = min(y2, (int(y / 16 + 1e-9) + 1) * 16)
        for i in range(n // 2):
            q = i * .012
            out.append(el(cx - r, y + (q if y == y1 else 0), cz - L, cx + r, t - (q if t == y2 else 0), cz + L, m, rot=("y", i * 360 / n, [cx, y, cz]) if i else None, **k))
        y = t
    return out


def pole(cy, cz, r, x1, x2, m):
    """A cylinder lying along x."""
    out, L, x = [], r * math.tan(math.pi / 8), x1
    while x < x2 - 1e-6:
        t = min(x2, (int(x / 16 + 1e-9) + 1) * 16)
        for i in range(4):
            out.append(el(x + (i * .012 if x == x1 else 0), cy - r, cz - L, t - (i * .012 if t == x2 else 0), cy + r, cz + L, m, rot=("x", i * 45, [x, cy, cz]) if i else None))
        x = t
    return out


def torus(cx, cz, r, y, h, m, m2=None, t=2.2):
    """A ring lying flat: eight pieces round."""
    L = r * math.tan(math.pi / 8)
    return [el(cx - L, y + (i % 2) * .02, cz - r, cx + L, y + h - (i % 2) * .02, cz - r + t, m2 if m2 and i % 2 else m, rot=("y", i * 45, [cx, y, cz])) for i in range(8)]


def wall(n, t, els, **k):
    prop(n, t, els, solid=False, group="wall", **k)


def floor(n, t, els, solid=True, group="floor", **k):
    prop(n, t, els, solid=solid, group=group, **k)


def props():
    # ================================================================ on the walls
    for k in range(6):
        wall(f"clock_{k + 1}", f"Pool Clock ({'1:50 4:07 9:33 11:58 6:21 3:44'.split()[k]})", [el(2, 2, 14.7, 14, 14, 14.8, "white", north=f"clock{k}", only="north")] + ring(8, 8, 0, 5.8, 14.8, 16, "blue"))
    wall("thermometer", "Wall Thermometer", [el(6, 2, 15, 10, 14, 16, "white", north="thermo"), el(7.4, 1.2, 14.6, 8.6, 2, 15.6, "chrome")])
    wall("telephone", "Emergency Telephone", [el(3, 2, 12, 13, 14, 16, "red", north="phonebox"), el(4.4, 7, 11, 6.6, 12.8, 12, "black"), el(4, 11.4, 10, 7, 13, 12, "black"), el(4, 6.4, 10, 7, 8, 12, "black"), el(8.4, 8.4, 11.6, 11.8, 12, 12, "chrome"),
         *[el(8.8 + .95 * (i % 3), 8.8 + .95 * (i // 3), 11.4, 9.4 + .95 * (i % 3), 9.4 + .95 * (i // 3), 11.6, "black") for i in range(9)], el(5.2, 3, 11.4, 5.8, 6.4, 12, "black")])
    wall("life_ring", "Life Ring on a Hook", [dict(e, face={}) for e in ring(8, 7.6, 3.6, 6.6, 13.4, 15.6, "white")] + [el(6.4, 10.9, 13.2, 9.6, 14.4, 15.8, "red"), el(6.4, .8, 13.2, 9.6, 4.3, 15.8, "red"), el(1.2, 6, 13.2, 4.7, 9.2, 15.8, "red"), el(11.3, 6, 13.2, 14.8, 9.2, 15.8, "red"), el(7.4, 10.4, 13, 8.6, 11.2, 16, "steel")])
    wall("rescue_hook", "Rescue Hook on a Pole", pole(9, 14.2, .55, 1, 27, "yellow") + [el(x, 7.8, 13.4, x + 1, 10.2, 16, "steel") for x in (5, 20)] + [el(26.8, 8.5, 13.7, 28, 9.5, 14.7, "steel"), el(27.4, 4.4, 13.8, 28.4, 9.5, 14.6, "steel"), el(28.4, 3.6, 13.8, 31, 4.6, 14.6, "steel"), el(30.4, 4.6, 13.8, 31.4, 8.2, 14.6, "steel")])
    wall("extinguisher", "Pool Fire Extinguisher", cyl(8, 13, 2.1, 2, 11, "red") + [el(7.2, 11, 12.2, 8.8, 12.4, 13.8, "black"), el(5.6, 12.4, 12.4, 10.4, 13.1, 13.6, "black"), el(5.2, 5, 12.6, 6, 12.6, 13.4, "black"), el(6.6, 6, 10.7, 9.4, 9, 10.9, "white"), el(5.4, 4, 14.8, 10.6, 5, 16, "steel"), el(5.4, 9, 14.8, 10.6, 10, 16, "steel")])
    wall("emergency_stop", "Emergency Stop Button", [el(4, 4, 14.6, 12, 12, 16, "yellow", north="stopplate")] + ring(8, 8, 0, 1.6, 13.6, 14.6, "black") + ring(8, 8, 0, 2.4, 12.4, 13.6, "red"))
    wall("vent", "Pool Wall Vent", [el(1, 1, 15, 15, 15, 16, "grey", north="vent")] + [el(1.8, 2.2 + 1.55 * k, 14.3, 14.2, 2.7 + 1.55 * k, 15.4, "steel", rot=("x", 25, [8, 2.4 + 1.55 * k, 15])) for k in range(8)])
    wall("pipes", "Pipes with a Valve and a Gauge", [el(3.4, 0, 12.4, 5.6, 16, 14.6, "pipe"), el(10.4, 0, 12.4, 12.6, 16, 14.6, "pipe"), el(5.6, 4, 12.6, 10.4, 6, 14.4, "pipe"), *[el(x - .3, y, 12, x + 2.5, y + 1, 15, "steel") for x in (3.4, 10.4) for y in (2, 13)], el(3, 7, 14.6, 13, 8, 16, "steel")]
         + ring(8, 5, 0, .6, 10.6, 12.6, "steel") + ring(8, 5, 1.6, 2.2, 10, 10.6, "red") + [el(7.7, 3, 10.1, 8.3, 7, 10.5, "red"), el(6, 4.7, 10.1, 10, 5.3, 10.5, "red"), el(11, 9, 11.4, 12, 10, 12.4, "brass"), el(9.6, 7.6, 11.1, 13.4, 11.4, 11.2, "white", north="gauge", only="north")] + ring(11.5, 9.5, 0, 1.9, 11.2, 12, "brass"))
    wall("pipe_wall", "Big Pipe on a Wall", pole(8, 11.6, 3.4, 0, 16, "pipe") + [el(6.6, 3.8, 7.4, 9.4, 12.2, 16, "steel")])
    wall("soap", "Soap Dispenser", [el(5.4, 5, 12.6, 10.6, 13, 16, "white"), el(6, 9, 12.4, 10, 12.4, 12.6, "glass"), el(6.8, 3.8, 12.2, 9.2, 5.4, 14.6, "grey"), el(7.6, 3.2, 12.6, 8.4, 3.8, 13.4, "chrome")])
    wall("paper_towels", "Paper Towel Dispenser", [el(3, 5, 11.6, 13, 14, 16, "steel"), el(4, 4.8, 12.4, 12, 5, 15, "black"), el(5, 1.6, 13.2, 11, 5, 13.4, "paper"), el(7.4, 8.6, 11.4, 8.6, 9.8, 11.6, "black")])
    wall("mirror", "Pool Mirror", [el(1, 0, 15.2, 15, 16, 16, "chrome", north="mirror")])
    hooks = [el(1, 12.4, 15.2, 15, 13.8, 16, "wood"), *[el(x, 11.4, 13.4, x + .8, 12.8, 15.2, "chrome") for x in (3, 7.6, 12.2)]]
    wall("hooks", "Coat Hooks", hooks)
    wall("hooks_towel", "Coat Hooks with a Towel", hooks + [el(2, .6, 13.2, 6.2, 12, 14.6, "towel_b"), el(2.4, 1.6, 12.6, 5.4, 11.8, 13.2, "towel_b")])
    wall("hooks_bag", "Coat Hooks with a Bag", hooks + [el(6, 1.4, 11.4, 13.4, 8.6, 15.2, "canvas"), el(7.4, 8.6, 13, 8, 12.2, 13.6, "canvas2"), el(11.4, 8.6, 13, 12, 12.2, 13.6, "canvas2"), el(7.4, 11.8, 13, 12, 12.4, 13.6, "canvas2"), el(7, 2.4, 10.8, 12.4, 5.6, 11.4, "canvas")])
    wall("lamp", "Pool Wall Lamp", [el(4, 4, 14.4, 12, 12, 16, "steel")] + ring(8, 8, 0, 3.4, 12, 14.4, "lamp", glow=15) + [el(7.6, 4.2, 11.6, 8.4, 11.8, 12.4, "steel"), el(4.2, 7.6, 11.6, 11.8, 8.4, 12.4, "steel")], light=11)
    wall("underwater_light", "Underwater Light", ring(8, 8, 3.6, 5, 14.2, 16, "chrome") + ring(8, 8, 0, 3.7, 14.8, 15.4, "lamp_b", glow=15), light=13)
    wall("skimmer_opening", "Skimmer Opening", [el(2, 4, 15, 14, 12, 16, "white", north="skim"), el(2, 11.4, 14.4, 14, 12.4, 16, "white")])
    for n, t in (("depth_m", "Depth Marker (Metres)"), ("depth_ft", "Depth Marker (Feet)")):
        wall(n, t, [el(3, 5.5, 15.5, 13, 10.5, 16, "white", north=n)])
    wall("rules", "Pool Rules", [el(1, 0, 15.2, 15, 19, 16, "white", north="rules")])
    for n, t in (("dive", "No Diving Sign"), ("run", "No Running Sign"), ("shower", "Please Shower Sign"), ("deep", "Deep Water Sign"), ("staff", "Staff Only Sign")):
        wall("sign_" + n, t, [el(2, 3, 15.4, 14, 13, 16, "white", north="sign_" + n)])
    wall("noticeboard", "Pool Noticeboard", [el(1, 1, 15, 31, 15, 16, "wood", north="notices"), el(7.6, 5.4, 14.4, 11.6, 5.9, 15, "paper", rot=("x", 30, [9, 5.6, 15])), el(24, 3.4, 14.4, 28, 3.9, 15, "paper", rot=("x", 30, [26, 3.6, 15]))])
    wall("shower", "Shower Head and Controls", [el(7.5, 14, 14.6, 8.5, 30, 15.4, "chrome"), el(7.5, 29.2, 9.4, 8.5, 30, 14.6, "chrome"), el(6, 28, 7.6, 10, 29.2, 11.6, "chrome"), el(6.4, 27.8, 8, 9.6, 28, 11.2, "dark"), el(5, 12, 14.8, 11, 15, 16, "chrome"), el(5.4, 12.6, 13.4, 7, 14.2, 14.8, "blue"), el(9, 12.6, 13.4, 10.6, 14.2, 14.8, "red")])
    wall("grab_rail", "Grab Rail", pole(8, 13, .7, 1.6, 14.4, "chrome") + [el(1.6, 7.2, 13, 3, 8.8, 16, "chrome"), el(13, 7.2, 13, 14.4, 8.8, 16, "chrome")])
    wall("photo", "Framed Photo of a Swimming Team", framed(1, 2.4, 15, 13.6, "team", "wood"))
    wall("tap", "Pool Tap", [el(6.8, 8, 13, 9.2, 10.4, 16, "brass"), el(7.3, 8.4, 9.6, 8.7, 9.8, 13, "brass"), el(7.3, 6.4, 9.6, 8.7, 8.4, 11, "brass"), el(7.7, 10.4, 13.8, 8.3, 11.6, 14.4, "brass"), el(5.8, 11.4, 13.4, 10.2, 12.2, 14.8, "red")])
    wall("sink", "Pool Sink", [el(2, 8, 5, 14, 9, 16, "white"), el(2, 9, 5, 14, 12, 6, "white"), el(2, 9, 6, 3, 12, 16, "white"), el(13, 9, 6, 14, 12, 16, "white"), el(3, 9, 15, 13, 12, 16, "white"), el(7.3, 12, 11, 8.7, 13.4, 16, "chrome"), el(6.8, 0, 9, 9.2, 8, 11.4, "white")])
    wall("whistle_hook", "Whistle on a Hook", [el(7.4, 12, 14, 8.6, 13, 16, "steel"), el(6.4, 6, 14.4, 6.8, 12.4, 14.8, "red"), el(9.2, 6, 14.4, 9.6, 12.4, 14.8, "red"), el(6.4, 12.2, 14.4, 9.6, 12.6, 14.8, "red"), el(6.2, 3.6, 14, 9, 6, 15.4, "yellow"), el(9, 4.8, 14.2, 11, 6, 15.2, "yellow")])
    # ================================================================ on the floor
    noodle = lambda y, z, m, x1=1, x2=31: pole(y, z, 1.4, x1, x2, m)
    floor("noodles", "Pool Noodles", noodle(1.4, 4, "foam_b") + noodle(1.4, 8.4, "foam_y", 3, 29) + noodle(3.9, 6.2, "foam_r", 2, 30), solid=False)
    floor("noodle_rack", "Rack of Pool Noodles", [el(1, 0, 5, 15, 1.4, 14, "steel"), el(1, 9, 5, 15, 10, 6, "steel"), el(1, 9, 13, 15, 10, 14, "steel"), el(1, 1.4, 5, 2, 10, 6, "steel"), el(14, 1.4, 5, 15, 10, 6, "steel"), el(1, 1.4, 13, 2, 10, 14, "steel"), el(14, 1.4, 13, 15, 10, 14, "steel")]
          + sum((cyl(x, z, 1.4, 1.4, h, m) for x, z, h, m in ((4, 7.8, 28, "foam_b"), (8, 8, 31, "foam_y"), (11.8, 7.8, 27, "foam_r"), (5.6, 11.2, 30, "foam_g"), (10, 11, 29, "foam_b"))), []), group="wall0")
    board = lambda x, y, z, m: [el(x, y, z, x + 9, y + 1.4, z + 12, m), el(x + 1.6, y + .01, z - 1.4, x + 7.4, y + 1.39, z, m)]
    floor("kickboards", "Kickboards", board(3, 0, 3, "foam_b") + board(4, 1.4, 2.4, "foam_y") + board(2.6, 2.8, 3.2, "foam_r"), solid=False)
    floor("kickboard_rack", "Rack of Kickboards", [el(1, 0, 6, 2, 15, 15, "steel"), el(14, 0, 6, 15, 15, 15, "steel"), el(2, .6, 6, 14, 1.4, 15, "steel"), el(2, 13.6, 14, 14, 14.4, 15, "steel")] + [el(3 + 2.1 * i, 1.4, 4.6, 4.3 + 2.1 * i, 13, 13.8, m) for i, m in enumerate(("foam_b", "foam_r", "foam_y", "foam_b", "foam_g"))], group="wall0")
    flop = lambda x, z, a, m: [el(x, 0, z, x + 2.8, .8, z + 6.6, m, rot=("y", a, [x + 1.4, 0, z + 3.3])), el(x + .3, .8, z + 1.6, x + 2.5, 1.6, z + 2.6, "white", rot=("y", a, [x + 1.4, 0, z + 3.3]))]
    floor("flip_flops", "Flip-flops", flop(4, 5, 6, "blue") + flop(8.6, 4.2, -14, "blue"), solid=False)
    shoe = lambda x, z, a, m: [el(x, 0, z, x + 3, .8, z + 7.4, "white", rot=("y", a, [x + 1.5, 0, z + 3.7])), el(x + .15, .8, z + .2, x + 2.85, 2, z + 7.2, m, rot=("y", a, [x + 1.5, 0, z + 3.7])), el(x + .3, 2, z + 3.4, x + 2.7, 3.6, z + 7.1, m, rot=("y", a, [x + 1.5, 0, z + 3.7])), el(x + .8, 2, z + 1.6, x + 2.2, 2.3, z + 3.4, "white", rot=("y", a, [x + 1.5, 0, z + 3.7]))]
    floor("shoes", "Pair of Shoes", shoe(4, 4.4, 0, "canvas") + shoe(8.6, 4.4, 0, "canvas"), solid=False)
    floor("towel_heap", "Towel in a Heap", [el(3, 0, 4, 13, 1.4, 12.6, "towel", rot=("y", 12, [8, 0, 8])), el(4.2, 1.4, 5, 11, 2.8, 11.4, "towel", rot=("y", -20, [8, 0, 8])), el(5.4, 2.8, 6, 9.8, 3.9, 9.8, "towel", rot=("y", 35, [8, 0, 8])), el(1.4, 0, 8, 5, .7, 12, "towel", rot=("y", 30, [3, 0, 10]))], solid=False)
    floor("towel_wet", "Wet Towel", [el(3, 0, 4, 13, 1, 12.6, "towel_wet", rot=("y", 12, [8, 0, 8])), el(4.2, 1, 5, 11, 2, 11.4, "towel_wet", rot=("y", -20, [8, 0, 8])), el(1, .02, 2, 15, .12, 14.4, "water")], solid=False)
    floor("towel_folded", "Folded Towel", [el(3, 0, 4, 13, 1.2, 12, "towel"), el(3.2, 1.2, 4.2, 12.8, 2.3, 12, "towel"), el(3.4, 2.3, 4.4, 12.6, 3.3, 12, "towel_b")], solid=False)
    floor("bottle", "Water Bottle", cyl(8, 8, 1.3, 0, 5.4, "glass") + [el(7.3, 5.4, 7.3, 8.7, 6.4, 8.7, "blue"), el(6.65, 1.6, 6.65, 9.35, 3.6, 9.35, "white")], solid=False)
    floor("can", "Drinks Can", cyl(8, 8, 1.2, .2, 3.8, "red") + [el(7.2, 3.8, 7.2, 8.8, 4, 8.8, "chrome"), el(7.2, 0, 7.2, 8.8, .2, 8.8, "chrome")], solid=False)
    floor("backpack", "Backpack", [el(3.6, 0, 6, 12.4, 11, 12, "canvas2"), el(4.4, 11, 6.8, 11.6, 12.4, 11.4, "canvas2"), el(4.6, 1, 4.2, 11.4, 6, 6, "canvas2"), el(5, 5.4, 4, 11, 5.8, 4.2, "brass"), el(6.6, 12.4, 8.6, 9.4, 13.6, 9.4, "black"), el(4.6, 2, 12, 5.8, 10.6, 13.2, "black"), el(10.2, 2, 12, 11.4, 10.6, 13.2, "black")], group="search")
    floor("swim_bag", "Swim Bag", pole(4.2, 8, 4.2, 1.6, 14.4, "canvas") + [el(4.6, 8, 5.4, 5.4, 11, 6, "white"), el(10.6, 8, 5.4, 11.4, 11, 6, "white"), el(4.6, 10.6, 5.4, 11.4, 11.4, 6, "white"), el(2, 8.3, 7.7, 14, 8.6, 8.3, "chrome")], group="search")
    gog = [el(3.6, 0, 6.6, 7.2, 1.8, 9.4, "blue"), el(8.8, 0, 6.6, 12.4, 1.8, 9.4, "blue"), el(4.2, .4, 6.4, 6.6, 1.4, 6.6, "glass"), el(9.4, .4, 6.4, 11.8, 1.4, 6.6, "glass"), el(7.2, .6, 7.2, 8.8, 1.2, 8, "black"), el(3, .5, 9, 3.6, 1.2, 12.6, "black"), el(12.4, .5, 9, 13, 1.2, 12.6, "black"), el(3, .5, 12, 13, 1.2, 12.6, "black")]
    floor("goggles", "Pair of Goggles", gog, solid=False)
    duck = lambda y: torus(8, 8.6, 6.4, y, 3.4, "foam_y", t=3.4) + [el(6.4, y + 3, 1.8, 9.6, y + 6.6, 4.4, "foam_y"), el(5.8, y + 5.6, .8, 10.2, y + 9.4, 5, "foam_y"), el(6.8, y + 6.2, 0, 9.2, y + 7.2, .8, "orange"), el(5.7, y + 7.4, 1.6, 5.8, y + 8.4, 2.6, "black"), el(10.2, y + 7.4, 1.6, 10.3, y + 8.4, 2.6, "black"), el(6.6, y + 3, 14, 9.4, y + 5.4, 15.6, "foam_y")]
    floor("duck", "Inflatable Duck", duck(0), solid=False, group="float")
    floor("toys", "Pool Toys", cyl(4.6, 5, 2.2, 0, 3.6, "red") + [el(2.6, 3.6, 4.6, 6.6, 4, 5.4, "white"), el(9, 0, 3, 13.4, 1, 5, "green", rot=("y", 25, [11, 0, 4])), el(10.8, 0, 5, 11.6, .8, 8.6, "green", rot=("y", 25, [11, 0, 4])), el(7.4, 0, 9.4, 11, 3, 13, "foam_b"), el(8, 3, 10, 10.4, 5, 12.4, "foam_y")], solid=False)
    floor("wet_floor_sign", "Wet Floor Sign", [el(4, 0, 4.6, 12, 14.4, 5.2, "yellow", north="wetfloor", south="yellow", rot=("x", 14, [8, 14.4, 5])), el(4, 0, 10.8, 12, 14.4, 11.4, "yellow", south="wetfloor", rot=("x", -14, [8, 14.4, 11])), el(5.4, 13.4, 6, 10.6, 14.6, 10, "yellow")])
    floor("cone", "Traffic Cone", [el(3, 0, 3, 13, 1.2, 13, "orange")] + cyl(8, 8, 3.4, 1.2, 5, "orange") + cyl(8, 8, 2.6, 5, 8, "white") + cyl(8, 8, 1.8, 8, 11, "orange") + cyl(8, 8, 1, 11, 14, "orange"))
    mop = lambda x, z: [el(x, 3, z, x + .9, 30, z + .9, "wood"), el(x - 1.4, 1.4, z - 1, x + 2.3, 5, z + 1.9, "towel")]
    floor("mop_bucket", "Mop and Bucket", [el(2, 1.6, 4, 13, 2.6, 12, "yellow"), el(2, 2.6, 4, 13, 10, 5, "yellow"), el(2, 2.6, 11, 13, 10, 12, "yellow"), el(2, 2.6, 5, 3, 10, 11, "yellow"), el(12, 2.6, 5, 13, 10, 11, "yellow"), el(3, 7, 5, 12, 7.4, 11, "water"), el(9, 10, 4.4, 12.6, 13, 11.6, "grey"), *[el(x, 0, z, x + 1.6, 1.6, z + 1.6, "black") for x in (2.4, 11) for z in (4.4, 10)]] + mop(5, 7.4))
    floor("cleaning_cart", "Cleaning Cart", [el(1, 2, 3, 29, 3.4, 13, "grey"), el(1, 14, 3, 19, 15, 13, "grey"), *[el(x, 3.4, z, x + 1, 27 if x < 2 else 14, z + 1, "steel") for x in (1, 18) for z in (3, 12)], el(1, 26, 4, 2, 27, 12, "steel"), el(20, 3.4, 3.6, 28, 22, 12.4, "yellow"), el(19.6, 22, 3.2, 28.4, 23, 12.8, "steel"),
          *[el(x, 0, z, x + 1.6, 2, z + 1.6, "black") for x in (2, 26) for z in (3.4, 11)], el(3, 3.4, 4, 9, 10, 12, "blue"), el(10, 3.4, 5, 16, 8, 11, "red"), el(4, 15, 5, 6, 20, 7, "white"), el(7, 15, 5, 9, 21, 7, "green"), el(11, 15, 6, 16, 18, 11, "towel")])
    floor("pool_robot", "Pool Vacuum Robot", [el(2, 1.4, 2.6, 14, 6.4, 13.4, "blue"), el(3.4, 6.4, 4, 12.6, 8, 12, "white"), el(1, 0, 3, 2, 5, 13, "rubber"), el(14, 0, 3, 15, 5, 13, "rubber"), el(6.6, 8, 7, 9.4, 9.4, 9.8, "yellow"), *pole(1.6, 2.4, 1.1, 2.2, 13.8, "foam_y")])
    floor("hose_reel", "Hose Reel", [el(2, 0, 3, 3, 13, 4, "steel"), el(2, 0, 12, 3, 13, 13, "steel"), el(13, 0, 3, 14, 13, 4, "steel"), el(13, 0, 12, 14, 13, 13, "steel"), el(2, 12, 4, 3, 13, 12, "steel"), el(13, 12, 4, 14, 13, 12, "steel")] + pole(7, 8, 5.4, 4, 12, "green") + pole(7, 8, 6.4, 3.2, 4, "steel") + pole(7, 8, 6.4, 12, 12.8, "steel") + pole(7, 8, .7, 2.2, 15.4, "chrome"))
    floor("chlorine_drum", "Chlorine Drum", cyl(8, 8, 5.6, 0, 14.6, "blue") + cyl(8, 8, 5.9, 4.4, 5.2, "blue") + cyl(8, 8, 5.9, 9.6, 10.4, "blue") + [el(4.6, 4.8, 2.1, 11.4, 11.6, 2.3, "white", north="drum"), el(9, 14.6, 8, 11, 15.4, 10, "white")])
    def seat(y):
        return [el(3, y + 7.4, 3, 13, y + 8.4, 13, "white"), el(3, y + 8.4, 12, 13, y + 15.4, 13, "white")]
    legs = [el(x, 0, z, x + 1.1, 7.4, z + 1.1, "white") for x in (3, 11.9) for z in (3, 11.9)]
    floor("chair", "Plastic Chair", legs + seat(0) + [el(2.2, 10.4, 4, 3, 11.2, 13, "white"), el(13, 10.4, 4, 13.8, 11.2, 13, "white")])
    floor("chairs_stacked", "Stacked Plastic Chairs", legs + sum((seat(1.8 * k) for k in range(6)), []))
    tower = [el(x, 0, z, x + 1.4, 30, z + 1.4, "white") for x in (1, 13.6) for z in (2, 13)] + [el(1, 23, 2, 15, 24.2, 14.4, "white"), el(1, 24.2, 13, 15, 38, 14.2, "white"), el(1, 29, 2, 2.2, 30, 14, "white"), el(13.8, 29, 2, 15, 30, 14, "white"), *[el(2.4, y, 2.2, 13.6, y + 1, 3.2, "wood") for y in (5, 11, 17)]]
    floor("lifeguard_tower", "Lifeguard's Tower", tower)
    floor("tower_whistle", "Lifeguard's Tower with a Whistle", tower + [el(6.6, 24.2, 6, 8.6, 25.4, 8, "chrome"), el(8.6, 24.2, 6.4, 10, 25, 7.2, "chrome"), el(5, 24.2, 7.4, 6.6, 24.5, 7.8, "red"), el(5, 24.2, 7.8, 5.4, 24.5, 11, "red"), el(5.4, 24.2, 10.6, 9.4, 24.5, 11, "red")])
    floor("starting_block", "Starting Block", [el(4, 0, 6, 12, 8, 14, "white"), el(2, 8, 3, 14, 9.4, 15, "blue", rot=("x", -6, [8, 8, 14])), el(6.4, 3, 5.6, 9.6, 6, 6, "black"), el(3, 9, 14.6, 13, 9.8, 15.4, "chrome")])
    floor("lane_rope_reel", "Lane Rope Reel", [el(1, 0, 2, 2.2, 20, 3.4, "steel"), el(1, 0, 12.6, 2.2, 20, 14, "steel"), el(29.8, 0, 2, 31, 20, 3.4, "steel"), el(29.8, 0, 12.6, 31, 20, 14, "steel")] + pole(12, 8, .9, 1, 31, "chrome") + sum((pole(12, 8, 5.2, 4 + 3 * k, 6.9 + 3 * k, ("foam_r", "white", "foam_b")[k % 3]) for k in range(8)), []))
    floor("cover_roller", "Pool Cover Roller", [el(1, 0, 3, 2, 12, 13, "steel"), el(30, 0, 3, 31, 12, 13, "steel")] + pole(8, 8, 5.6, 2.4, 29.6, "foam_b") + [el(4, .1, 0, 28, .5, 5, "foam_b")])
    floor("plant", "Plastic Plant", cyl(8, 8, 3.8, 0, 6, "white") + [el(5, 6, 5, 11, 6.4, 11, "soil")] + [el(7.6, 6.4, 7.6, 8.4, 20, 8.4, "leaf")] + [el(8 - 1.3, 14 + 1.2 * (k % 3), 1, 8 + 1.3, 14.5 + 1.2 * (k % 3), 8, "leaf", rot=("y", k * 51.4, [8, 14, 8])) for k in range(7)] + [el(8 - 1, 9.4, 2.6, 8 + 1, 9.8, 8, "leaf", rot=("y", k * 72 + 20, [8, 9, 8])) for k in range(5)], solid=False)
    floor("vending", "Dark Vending Machine", [el(.5, 1, 1.4, 15.5, 31, 16, "dark", north="vend"), el(1.4, 0, 2.4, 14.6, 1, 15, "black"), el(1, 9, 1, 11.2, 30, 1.4, "glass", only="up down east west"), el(1.6, 3.6, .8, 10.6, 6.6, 1.4, "black")], group="wall0")
    floor("barrier", "Crowd Barrier", [el(1, 1, 7.4, 2, 17, 8.6, "steel"), el(30, 1, 7.4, 31, 17, 8.6, "steel"), el(1, 16, 7.4, 31, 17, 8.6, "steel"), el(1, 3, 7.4, 31, 4, 8.6, "steel"), *[el(4 + 3 * k, 4, 7.7, 4.6 + 3 * k, 16, 8.3, "steel") for k in range(9)], el(2, 0, 3, 3, 1, 13, "steel"), el(29, 0, 3, 30, 1, 13, "steel")])
    floor("step_ladder", "Step Ladder", [el(x, 0, 2.6, x + 1, 27, 3.6, "yellow", rot=("x", 12, [8, 27, 7])) for x in (2, 13)] + [el(x, 0, 12.6, x + 1, 15.8, 13.6, "steel") for x in (2, 13)] + [el(3, y, 2.4 + .22 * y, 13, y + .8, 5.6 + .22 * y, "grey") for y in (4, 9.4)] + [el(3, y, 2.4 + .22 * y, 13, y + .8, 5.6 + .22 * y, "grey") for y in (16.4, 21.4)] + [el(2, 26, 6, 14, 27, 12, "yellow"), *[el(x, 16, 11.6, x + 1, 26, 12.4, "steel") for x in (2, 13)]])
    floor("laundry_cart", "Laundry Cart of Towels", [el(1, 3, 3, 31, 4, 14, "steel"), el(1, 4, 3, 31, 15, 3.8, "canvas"), el(1, 4, 13.2, 31, 15, 14, "canvas"), el(1, 4, 3.8, 1.8, 15, 13.2, "canvas"), el(30.2, 4, 3.8, 31, 15, 13.2, "canvas"), *[el(x, 0, z, x + 2, 3, z + 1.4, "black") for x in (2, 28) for z in (3.4, 12)], el(3, 11, 4.4, 14, 15.6, 12.6, "towel"), el(15, 11, 4.6, 29, 14.6, 12.4, "towel"), el(8, 14, 5, 20, 15.9, 11, "towel_b")])
    floor("radio", "Old Radio", [el(2.4, 0, 6, 13.6, 7, 10.4, "canvas2", north="radio"), el(3.6, 7, 7.8, 4.4, 9, 8.6, "chrome"), el(11.6, 7, 7.8, 12.4, 9, 8.6, "chrome"), el(3.6, 8.4, 7.8, 12.4, 9.2, 8.6, "chrome"), el(13, 7, 9.4, 13.4, 14, 9.8, "chrome", rot=("z", -24, [13.2, 7, 9.6]))], group="radio")
    floor("phone", "Dropped Phone", [el(6.2, 0, 4.6, 10, .7, 11.6, "black", up="phone", rot=("y", 24, [8, 0, 8]))], solid=False, light=2, group="phone")
    floor("bench", "Changing Bench", [el(0, 6.6, 4, 16, 8, 7.4, "wood"), el(0, 6.6, 8.4, 16, 8, 11.8, "wood"), el(2, 0, 4.6, 3.2, 6.6, 11.2, "steel"), el(12.8, 0, 4.6, 14, 6.6, 11.2, "steel")])
    tiled = [el(0, 0, 3, 16, 7, 16, "tile"), el(0, 7, 2, 16, 8, 16, "white")]
    fold = [el(3, 8, 4, 13, 9.2, 12, "towel"), el(3.2, 9.2, 4.2, 12.8, 10.3, 12, "towel"), el(3.4, 10.3, 4.4, 12.6, 11.3, 12, "towel_b")]
    floor("tile_bench", "Tiled Bench", tiled)
    floor("tile_bench_towel", "Tiled Bench with a Towel", tiled + fold)
    floor("shoe_row", "Row of Shoes", shoe(1.6, 5, 0, "canvas2") + shoe(5, 5, 0, "canvas2") + shoe(9.2, 5, 0, "canvas") + shoe(12.4, 5, 0, "canvas"), solid=False)
    # ---- furniture of the new rooms
    lock = [el(0, 0, 3, 1, 32, 16, "locker"), el(15, 0, 3, 16, 32, 16, "locker"), el(1, 0, 3, 15, 1, 16, "locker"), el(1, 31, 3, 15, 32, 16, "locker"), el(1, 1, 15, 15, 31, 16, "locker", north="lockerin")]
    floor("locker", "Pool Locker", [el(0, 0, 2.6, 16, 32, 16, "locker", north="lockerdoor"), el(12, 15.4, 2, 13.2, 17.4, 2.6, "chrome")], group="wall0")
    floor("locker_open", "Open Pool Locker", lock + [el(0, .6, -0.0, .8, 31.4, 3, "locker"), el(.8, .6, 0, 1.6, 31.4, 1, "locker")], group="wall0")
    floor("partition", "Cubicle Partition", [el(0, 2, 7.2, 16, 30, 8.8, "partition"), el(0, 0, 7.4, .9, 32, 8.6, "steel"), el(15.1, 0, 7.4, 16, 32, 8.6, "steel"), el(0, 30, 7.2, 16, 31, 8.8, "steel")], group="panel")
    floor("counter", "Counter", [el(0, 0, 3, 16, 14.6, 15, "cream"), el(0, 14.6, 1.6, 16, 16, 16, "wood")], group="wall0")
    goods = [el(2, 3.4, 5, 7, 8, 13, "towel"), el(9, 3.4, 5, 14, 7, 12, "canvas2"), el(2, 13.4, 5, 6, 16.6, 10, "blue"), el(8, 13.4, 5, 14, 18, 13, "card"), el(2, 23.4, 5, 8, 27, 13, "towel_b"), el(10, 23.4, 6, 13, 27.4, 9, "foam_y")]
    floor("shelf", "Shelf of Lost Things", [el(0, 0, 4, 1, 32, 16, "steel"), el(15, 0, 4, 16, 32, 16, "steel"), *[el(1, y, 4, 15, y + 1, 16, "steel") for y in (2.4, 12.4, 22.4, 31)]] + goods, group="search")
    floor("bin", "Bin of Lost Things", [el(2, 0, 2, 14, 1, 14, "blue"), el(2, 1, 2, 14, 11, 3, "blue"), el(2, 1, 13, 14, 11, 14, "blue"), el(2, 1, 3, 3, 11, 13, "blue"), el(13, 1, 3, 14, 11, 13, "blue"), el(3, 7, 3, 13, 9.4, 13, "towel"), el(4, 9.4, 4, 8, 11.6, 9, "canvas2"), el(8, 9.4, 7, 12, 11, 12, "foam_y")], group="search")
    floor("desk", "Lifeguard's Desk", [el(0, 13.4, 1, 32, 15, 15, "wood"), el(1, 0, 2, 11, 13.4, 14, "wood"), el(29.6, 0, 2, 31, 13.4, 14, "wood"), *[el(2, y, 1.6, 10, y + 3.4, 2, "cream") for y in (1.2, 5.2, 9.2)], *[el(5.4, y + 1.4, 1.2, 6.6, y + 2, 1.6, "chrome") for y in (1.2, 5.2, 9.2)]], group="wall0")
    floor("logbook", "Open Logbook", [el(3, 0, 4.6, 13, .5, 11.6, "blue"), el(3.4, .5, 5, 12.6, 1.1, 11.2, "paper", up="logbook"), el(12.8, 0, 3, 13.4, .6, 9, "red", rot=("y", 20, [13, 0, 6]))], solid=False, group="logbook")
    floor("cot", "First-Aid Cot", [el(1, 5, 2, 31, 6, 14, "steel"), el(1.6, 6, 2.6, 30.4, 9, 13.4, "sheet"), el(2, 9, 3.6, 8, 10.8, 12.4, "white"), *[el(x, 0, z, x + 1, 5, z + 1, "steel") for x in (1.4, 29.6) for z in (2.4, 12.6)], el(20, 9, 2.4, 30, 9.6, 13.6, "blue")])
    floor("medicine_cabinet", "First-Aid Cabinet", [el(1, 1, 6, 15, 28, 16, "white"), el(1.6, 1.6, 5.6, 7.8, 27.4, 6, "glass"), el(8.2, 1.6, 5.6, 14.4, 27.4, 6, "glass"), el(6.6, 13, 5.2, 7.4, 16, 5.6, "chrome"), el(8.6, 13, 5.2, 9.4, 16, 5.6, "chrome"), el(6.8, 28, 9, 9.2, 30.6, 9.6, "red"), el(6.2, 28.8, 9, 9.8, 29.8, 9.6, "red")], group="wall0")
    floor("tile_boxes", "Boxes of Tiles", [el(0, 0, 0, 16, 1, 3, "wood"), el(0, 0, 6.5, 16, 1, 9.5, "wood"), el(0, 0, 13, 16, 1, 16, "wood"), el(0, 1, 0, 16, 2, 16, "wood"), el(.6, 2, .6, 7.8, 7, 15.4, "card", north="tilebox", south="tilebox"), el(8.2, 2, .6, 15.4, 7, 15.4, "card", north="tilebox", south="tilebox"), el(.6, 7, .6, 7.8, 12, 15.4, "card", north="tilebox", south="tilebox"), el(8.4, 7, 1.4, 15, 9, 14, "white")])
    floor("grout_bucket", "Bucket of Grout", cyl(8, 8, 4.4, 0, 8, "white") + [el(5.4, 8, 5.4, 10.6, 8.3, 10.6, "grout"), el(9, 6.4, 7.6, 9.8, 15, 8.4, "wood", rot=("z", -14, [9.4, 8, 8]))])
    floor("tile_cutter", "Tile Cutter", [el(1, 0, 5, 15, 1.6, 11, "red"), el(1, 4.4, 7.6, 15, 5.2, 8.4, "chrome"), el(1, 1.6, 7.2, 2, 5.6, 8.8, "dark"), el(14, 1.6, 7.2, 15, 5.6, 8.8, "dark"), el(6.4, 3.8, 7, 8.4, 6, 9, "dark"), el(7, 5.6, 7.6, 7.8, 13, 8.4, "black", rot=("z", 30, [7.4, 5.6, 8])), el(3, 1.6, 5.4, 9, 2.2, 10.6, "white")])
    floor("small_pump", "Pool Pump", [el(1, 0, 3, 31, 2, 14, "concrete")] + pole(8, 8.4, 5.6, 2, 14, "pump") + pole(8, 8.4, 6.4, 13, 14.6, "steel") + pole(8, 8.4, 4, 14.6, 27, "dark") + [el(5, 13, 6, 9.8, 15.9, 10.8, "pipe"), el(27, 6, 6.4, 29, 10, 10.4, "steel")], group="pump")
    floor("filter_tank", "Filter Tank", cyl(8, 8, 7.2, 2, 27, "cream") + cyl(8, 8, 5, 27, 30, "cream") + [el(3, 0, 3, 13, 2, 13, "concrete"), el(6.8, 30, 6.8, 9.2, 32, 9.2, "pipe"), el(4.6, 14, .4, 7.6, 17, .6, "white", north="gauge"), el(6.4, 5, 0, 9.6, 8, 1.4, "pipe")])
    floor("grating", "Catwalk Grating", [el(0, 14.6, 0, 16, 16, 16, "steel", up="grate", down="grate", only="up down"), *[el(a, 14.6, 0, a + .8, 16, 16, "steel") for a in (0, 15.2)], *[el(.8, 14.6, z, 15.2, 16, z + .8, "steel") for z in (0, 15.2)]], group="grating")
    floor("lane_rope", "Lane Rope", sum((pole(8, 8, 1.5, 1 + 3 * k, 3.4 + 3 * k, ("foam_r", "white", "foam_b", "white", "foam_r")[k]) for k in range(5)), []) + [el(0, 7.8, 7.8, 16, 8.2, 8.2, "steel")], solid=False, group="rope")
    floor("hatch", "Shut Door", [el(0, 0, 12, 16, 32, 14, "partition", north="cubdoor"), el(0, 0, 11.6, 1, 32, 16, "steel"), el(15, 0, 11.6, 16, 32, 16, "steel"), el(1, 31, 11.6, 15, 32, 16, "steel")], group="wall0")
    floor("grille", "Pool Grille", [el(0, 0, 13, 16, 1.4, 15, "steel"), el(0, 30.6, 13, 16, 32, 15, "steel"), *[el(1 + 2.6 * k, 1.4, 13.4, 2 + 2.6 * k, 30.6, 14.6, "steel") for k in range(6)], el(0, 15, 13, 16, 16, 15, "steel")], group="wall0")
    # ================================================================ in the water
    floor("noodle_adrift", "Noodle Adrift", noodle(1.4, 8, "foam_g", 1, 30), solid=False, group="float")
    floor("ring_adrift", "Inflatable Ring", torus(8, 8, 7.4, 0, 3, "foam_r", "white", t=3.2), solid=False, group="float")
    floor("goggles_sunk", "Sunken Goggles", [dict(e, rot=("y", 31, [8, 0, 8])) for e in gog], solid=False, group="sunk")
    floor("coin", "Coin on the Pool Floor", [el(7, 0, 7, 9, .4, 9, "brass", rot=("y", 20, [8, 0, 8]))], solid=False, group="sunk")
    floor("key", "Sunken Key", [el(5, 0, 7.6, 9, .5, 8.4, "brass"), el(9, 0, 6.8, 11.4, .5, 9.2, "brass"), el(5, 0, 8.4, 5.7, .5, 9.6, "brass"), el(6.4, 0, 8.4, 7.1, .5, 9.4, "brass")], solid=False, group="sunk")
    floor("drain_cover", "Drain Cover", [el(2, 0, 2, 14, 1, 14, "steel", up="drain")], solid=False, group="sunk")


def over(els):
    """Boxes that reach out past their own block stay part of it, instead of making more parts."""
    return [e if e["rot"] or (min(e["a"][0], e["a"][2]) >= 0 and max(e["b"][0], e["b"][2]) <= 16 and e["a"][1] >= 0) else dict(e, rot=("y", 0, [8, 0, 8])) for e in els]


def floors():
    """What came with the six floors [23 Dec]."""
    draw("menu", (34, 44, 42), lambda d, W, H: [d.rectangle((0, 0, W, H), outline=(150, 108, 66), width=W // 30), d.text((W * .30, H * .07), "MENU", font=font(H * .15), fill=(240, 236, 214)),
         [d.text((W * (.07 if k < 4 else .54), H * (.30 + .155 * (k % 4))), t, font=font(H * .088), fill=(232, 226, 206) if k % 3 else (170, 206, 200)) for k, t in enumerate(
             ("Warm Blue  2.10", "Lane Four  1.75", "Second Rinse  3", "Still Water  0", "Half Lap  2.40", "Tile Cream  1.90", "The Usual  --", "Echo  4.05"))]], (128, 64), g=5)
    draw("score", (20, 24, 26), lambda d, W, H: [d.rectangle((0, 0, W, H), outline=(90, 96, 100), width=W // 60), [d.rectangle((W * .05, H * (.1 + .155 * k), W * .95, H * (.2 + .155 * k)), fill=(34, 40, 42)) for k in range(6)],
         [d.text((W * .07, H * (.095 + .155 * k)), str(k + 1), font=font(H * .10), fill=(104, 112, 112)) for k in range(6)]], (144, 96), g=4)
    draw("score_polo", (20, 24, 26), lambda d, W, H: [d.rectangle((0, 0, W, H), outline=(90, 96, 100), width=W // 60), d.text((W * .08, H * .08), "HOME", font=font(H * .13), fill=(210, 212, 204)), d.text((W * .66, H * .08), "AWAY", font=font(H * .13), fill=(210, 212, 204)),
         d.text((W * .10, H * .26), "07", font=font(H * .34), fill=(236, 74, 48)), d.text((W * .68, H * .26), "07", font=font(H * .34), fill=(236, 74, 48)), d.text((W * .36, H * .66), "3:14", font=font(H * .24), fill=(240, 180, 62)), d.text((W * .43, H * .10), "Q3", font=font(H * .14), fill=(240, 180, 62))], (144, 96), g=4)
    for k, t in enumerate(("114", "114", "411", "141")):
        draw(f"hoteldoor{k}", (92, 58, 40), lambda d, W, H, t=t: [d.rectangle((W * .03, H * .01, W * .97, H * .99), outline=(62, 38, 26), width=W // 22), [d.rectangle((W * .16, H * a, W * .84, H * b), outline=(70, 44, 30), width=W // 30) for a, b in ((.08, .16), (.28, .5), (.56, .92))],
             d.text((W * .34, H * .19), t, font=font(H * .075), fill=(214, 182, 104))], (32, 64), g=7)
    floor("globe", "Hanging Globe Light", [dict(e, face={}) for e in cyl(8, 8, 5, 1, 11, "lamp")] + cyl(8, 8, 2, 11, 12.4, "brass") + [el(7.6, 12.4, 7.6, 8.4, 16, 8.4, "black")], solid=False, light=14, group="hang")
    floor("cable", "Lamp Cable", [el(7.6, 0, 7.6, 8.4, 16, 8.4, "black")], solid=False, group="hang")
    floor("rope_climb", "Climbing Rope", cyl(8, 8, 1.1, 0, 16, "canvas2"), solid=False, group="hang")
    floor("rope_knot", "End of a Climbing Rope", cyl(8, 8, 1.1, 5, 16, "canvas2") + cyl(8, 8, 2.4, 1.4, 5.4, "canvas2"), solid=False, group="hang")
    floor("chandelier", "Chandelier", over([el(7.5, 8, 7.5, 8.5, 32, 8.5, "brass")] + torus(8, 8, 14, 6, 1.6, "brass", t=1.6) + [e for i in range(8) for e in [el(7.2, 7.6, -5.4, 8.8, 11, -3.8, "lamp", rot=("y", 45 * i, [8, 7.6, 8])), el(7.6, 6.4, -4, 8.4, 7.2, 8, "brass", rot=("y", 45 * i, [8, 7.6, 8]))]] + cyl(8, 8, 2.4, 4, 8, "brass")), solid=False, light=13, group="hang")
    floor("rail_low", "Low Rail", [el(7, 0, 7, 9, 9, 9, "steel"), el(0, 7.6, 7.3, 16, 9, 8.7, "steel"), el(7.3, 7.6, 0, 8.7, 9, 16, "steel")])
    floor("rail_hand", "Pool Handrail", [el(7.2, 0, 1.4, 8.8, 14, 3, "chrome"), el(7.2, 0, 13, 8.8, 14, 14.6, "chrome"), el(7.2, 13, 0, 8.8, 14.6, 16, "chrome"), el(7.4, 7, 1.6, 8.6, 8, 14.4, "chrome")])
    leaf = lambda y, L, a, tilt, m="leaf": el(6.4, y, 8 - L, 9.6, y + .5, 8, m, rot=("y", a, [8, y, 8]))
    floor("palm", "Plastic Palm", cyl(8, 8, 6, 0, 9, "white") + [el(4.6, 8, 4.6, 11.4, 9.2, 11.4, "soil")] + cyl(8, 8, 1.7, 9, 42, "card") + [leaf(42 + .7 * (k % 4), 14 + 2 * (k % 3), 45 * k, 0) for k in range(8)] + [leaf(45 + .5 * (k % 2), 8, 22.5 + 45 * k, 0) for k in range(8)])
    floor("fern", "Plastic Fern", cyl(8, 8, 4.4, 0, 6, "cream") + [el(4.8, 5.4, 4.8, 11.2, 6.4, 11.2, "soil")] + [el(7, 6.4 + 1.3 * (k % 4), 0, 9, 6.9 + 1.3 * (k % 4), 8, "leaf", rot=("y", 30 * k, [8, 6.4, 8])) for k in range(12)] + [el(7.7, 6, 7.7, 8.3, 14, 8.3, "leaf")])
    floor("umbrella", "Pool Umbrella", over(cyl(8, 8, 3.6, 0, 2, "white") + [el(7.4, 2, 7.4, 8.6, 38, 8.6, "white")] + [e for j, (r, y) in enumerate(((15, 32), (11, 34), (6.4, 36))) for e in cyl(8, 8, r, y, y + 2, "orange" if j % 2 else "white")]), solid=False)
    floor("cafe_table", "Cafe Table", cyl(8, 8, 4, 0, 1, "black") + [el(7.2, 1, 7.2, 8.8, 13, 8.8, "black")] + cyl(8, 8, 7.4, 13, 14.2, "white") + cyl(5.6, 6, 1.3, 14.2, 16, "cream"))
    floor("cafe_chair", "Cafe Chair", [el(x, 0, z, x + .8, 8, z + .8, "black") for x in (3, 12.2) for z in (3, 12.2)] + [el(3, 8, 3, 13, 9, 13, "wood"), el(3, 9, 12.2, 3.8, 18, 13, "black"), el(12.2, 9, 12.2, 13, 18, 13, "black"), el(3, 14, 12.3, 13, 17.4, 12.9, "wood")])
    floor("round_table", "Round Table", over(cyl(8, 8, 5, 0, 1.4, "wood") + cyl(8, 8, 1.4, 1.4, 12.4, "wood") + cyl(8, 8, 13, 12.4, 14, "sheet") + cyl(8, 8, 1.6, 14, 15, "brass") + [el(7.5, 15, 7.5, 8.5, 19, 8.5, "white")]))
    floor("coffee_machine", "Coffee Machine", [el(1, 0, 4, 15, 2, 15, "dark"), el(1, 2, 10, 15, 13, 15, "chrome"), el(1, 9, 5, 15, 13, 10, "chrome"), el(1.4, 13, 5.4, 14.6, 14, 14.6, "dark"), *[el(x, 7.4, 6.4, x + 2, 9, 8.4, "black") for x in (4, 10)], *[el(x, 7.6, 2.6, x + .8, 8.4, 6.4, "black") for x in (4.6, 10.6)], *cyl(5, 7.6, 1.2, 2, 4.4, "white"), el(11, 2, 6.4, 13, 4.4, 8.6, "white")])
    floor("till", "Old Till", [el(2, 0, 3, 14, 5, 14, "cream"), el(2.6, 5, 7, 13.4, 10, 13, "cream"), el(4, 10, 9, 12, 13, 11, "dark"), *[el(3.4 + 2.2 * i, 5, 3.6 + 1.7 * j, 4.8 + 2.2 * i, 5.8, 4.7 + 1.7 * j, "red" if (i, j) == (3, 1) else "white") for i in range(4) for j in range(2)], el(3, 1, 2.6, 13, 4, 3, "grey")])
    wall("menu_board", "Menu Board", [el(0, 0, 15, 32, 16, 16, "wood", north="menu")])
    wall("scoreboard", "Dead Scoreboard", [el(0, 0, 14, 48, 32, 16, "dark", north="score")])
    wall("scoreboard_polo", "Stopped Scoreboard", [el(0, 0, 14, 48, 32, 16, "dark", north="score_polo")], light=6)
    wall("hoop", "Basketball Hoop", over([el(-7, 2, 15, 23, 22, 16, "white"), el(3, 6, 14.7, 13, 13, 15, "red"), el(4, 7, 14.5, 12, 12, 15, "white"), el(7, 4.6, 13, 9, 6.4, 15, "red"), el(3.4, 5, 5, 4.4, 6, 14, "red"), el(11.6, 5, 5, 12.6, 6, 14, "red"), el(3.4, 5, 4.4, 12.6, 6, 5.4, "red"), el(3.4, 5, 12.4, 12.6, 6, 13.4, "red"), *[el(4.4 + 2.2 * k, -1, z, 5 + 2.2 * k, 5, z + .3, "sheet") for k in range(4) for z in (5.4, 12.2)]]))
    for k in range(4):
        floor(f"hotel_door_{k + 1}", f"Hotel Door {('114', '114', '411', '141')[k]}", [el(0, 0, 13, 1.4, 32, 16, "wood"), el(14.6, 0, 13, 16, 32, 16, "wood"), el(1.4, 30.6, 13, 14.6, 32, 16, "wood"), el(1.4, 0, 14, 14.6, 30.6, 15.6, "wood", north=f"hoteldoor{k}"), el(12, 14, 12.6, 13.4, 15.4, 14, "brass")], group="wall0")
    floor("goggle_rack", "Rack of Goggles", [el(0, 0, 12, 16, 1.4, 16, "steel"), el(0, 0, 14.6, 1, 31, 16, "steel"), el(15, 0, 14.6, 16, 31, 16, "steel"), *[el(1, y, 14.8, 15, y + .8, 15.6, "steel") for y in (6, 14, 22, 30)], *[el(1.6 + 3.4 * k, y - 4, 12.6, 4.2 + 3.4 * k, y - 2.4, 14.4, "sheet") for k in range(4) for y in (14, 22, 30)], *[el(2.6 + 3.4 * k, y - 2.4, 13.6, 3.2 + 3.4 * k, y + .8, 14.8, "grey") for k in range(4) for y in (14, 22, 30)]], group="wall0")
    floor("cap_rack", "Rack of Swim Caps and Flip-Flops", [el(0, 0, 6, 16, 1.4, 16, "steel"), *[el(0, y, 6, 16, y + 1, 16, "steel") for y in (10, 20, 30)], el(0, 0, 15, 16, 31, 16, "steel"), *[e for k in range(3) for y in (11, 21) for e in cyl(3 + 5 * k, 10.6, 2, y, y + 3.4, "sheet")], *[el(1 + 5 * k, 1.4, 8, 3 + 5 * k, 2.2, 14, "sheet") for k in range(3)], *[el(3.3 + 5 * k, 1.4, 8, 5.3 + 5 * k, 2.2, 14, "grey") for k in range(3)]], group="wall0")
    floor("cream_stand", "Stand of Sun Cream", cyl(8, 8, 5, 0, 1.2, "white") + [el(7.4, 1.2, 7.4, 8.6, 30, 8.6, "white")] + [e for y in (6, 14, 22) for e in cyl(8, 8, 6.4, y, y + .8, "white") + [el(7, y + .8, 2.6, 9, y + 5.4, 4, "sheet", rot=("y", 45 * i, [8, y, 8])) for i in range(8)]])
    floor("spotlight", "Spotlight on a Stand", [el(7.4, 0, 1, 8.6, 1, 15, "black"), el(1, 0, 7.4, 15, 1, 8.6, "black"), el(7.4, 1, 7.4, 8.6, 21, 8.6, "black"), el(3.4, 20, 7, 4.4, 28, 9, "black"), el(11.6, 20, 7, 12.6, 28, 9, "black"), el(3.4, 20, 7, 12.6, 21, 9, "black"), el(4.6, 21.6, 3, 11.4, 28.4, 12, "dark"), el(5, 22, 2.6, 11, 28, 3, "lamp")], light=12)
    floor("polo_goal", "Floating Goal", [el(0, 0, 2, 48, 1.6, 4, "white"), el(0, 0, 2, 1.8, 15.6, 4, "white"), el(46.2, 0, 2, 48, 15.6, 4, "white"), el(0, 14, 2, 48, 15.6, 4, "white"), el(0, 0, 4, 1.6, 1.4, 15, "foam_b"), el(46.4, 0, 4, 48, 1.4, 15, "foam_b"), el(1.6, 0, 13.6, 46.4, 1.4, 15, "foam_b"), *[el(3.4 + 3.2 * k, 1.4, 14, 3.7 + 3.2 * k, 14, 14.3, "sheet") for k in range(14)], *[el(1.8, 3 + 2.8 * k, 14, 46.2, 3.3 + 2.8 * k, 14.3, "sheet") for k in range(4)]], solid=False, group="float")
    floor("polo_ball", "Water Polo Ball", cyl(8, 8, 3, 0, 5, "foam_y") + cyl(8, 8, 2, -.0, 5.6, "yellow"), solid=False, group="float")
    floor("physio_ball", "Physio Ball", cyl(8, 8, 5, 0, 13, "blue", n=8) + cyl(8, 8, 6.6, 2.4, 10.6, "blue"), solid=True)
    floor("hoist_chair", "Pool Hoist", move([el(4, 0, 6, 12, 1.4, 16, "white"), *cyl(8, 12, 2, 1.4, 26, "white"), el(7.2, 24, -14, 8.8, 26, 12, "white"), el(7.6, 12, -12, 8.4, 24, -11.2, "chrome"), el(3, 6, -15, 13, 7.4, -5, "blue"), el(3, 7.4, -6.4, 13, 17, -5, "blue"), el(3, 11, -15, 4, 12, -6, "chrome"), el(12, 11, -15, 13, 12, -6, "chrome"), el(4, 1, -16, 12, 2, -13, "white")], dz=16))
    floor("stove", "Sauna Stove", [el(2, 0, 4, 14, 1.4, 16, "black"), el(2, 1.4, 4, 14, 12, 16, "dark"), el(4, 3, 3.6, 12, 8, 4, "black"), *[el(2.6 + 2.8 * i, 12, 4.8 + 2.8 * j, 5 + 2.8 * i, 13.6 + .6 * ((i + j) % 3), 7.2 + 2.8 * j, "concrete") for i in range(4) for j in range(4)], *[el(a, 11, b, c, 15, d, "wood") for a, b, c, d in ((1, 3, 1.8, 16), (14.2, 3, 15, 16), (1.8, 3, 14.2, 3.8))]], light=4)
    floor("ladle_bucket", "Bucket and Ladle", cyl(8, 8, 4, 0, 7, "wood") + [el(5.2, 5.6, 5.2, 10.8, 6, 10.8, "water"), el(9, 5, 7.6, 9.8, 16, 8.4, "wood", rot=("z", -22, [9.4, 5, 8]))])
    floor("sauna_bench", "Sauna Bench", [*[el(0, 7 + 0, 2 + 3.6 * k, 16, 8, 5 + 3.6 * k, "wood") for k in range(4)], el(1, 0, 3, 2.4, 7, 15, "wood"), el(13.6, 0, 3, 15, 7, 15, "wood")])
    for k, n in ((1, 5), (2, 3), (3, 2)):
        r = 7.4 / n
        pipes = [e for i in range(n) for e in cyl(16 / n * (i + .5), 11, r, 0, 16, "brass" if k != 2 else "chrome")]
        floor(f"organ_{k}", f"Organ Pipes {k}", pipes)
        floor(f"organ_{k}_top", f"Ends of Organ Pipes {k}", [e for i in range(n) for e in cyl(16 / n * (i + .5), 11, r, 0, 4 + (i * 5 % 11), "brass" if k != 2 else "chrome")])
        floor(f"organ_{k}_mouth", f"Mouths of Organ Pipes {k}", pipes + [el(16 / n * (i + .5) - r * .5, 6, 10.8 - r, 16 / n * (i + .5) + r * .5, 9, 11 - r * .8, "black") for i in range(n)])
    floor("judge_cards", "Judges' Cards", [el(3, 0, 6, 13, 1, 11, "wood"), el(3.6, 1, 8, 8, 8, 8.4, "paper"), el(8.6, 1, 8, 12.8, 8, 8.4, "paper")], solid=False)
    floor("price_tag", "Faded Price Card", [el(4, 0, 7, 12, 7, 7.6, "paper", rot=("x", -14, [8, 0, 7]))], solid=False)


def cubes():
    lang = {"bare": "Bare Concrete", "casing": "Pump Casing", "pad": "Padded Wall", "animal_fish": "Faded Fish Tile", "animal_duck": "Faded Duck Tile", "animal_whale": "Faded Whale Tile", "animal_turtle": "Faded Turtle Tile"}
    for n, t in lang.items():
        w(R + f"models/block/po_{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "backrooms:block/po/" + n}})
        w(R + f"blockstates/po_{n}.json", {"variants": {"": {"model": f"backrooms:block/po_{n}"}}})
        w(R + f"items/po_{n}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/po_{n}"}})
        S.MADE["po_" + n] = t
    # doors: a cubicle's, and one that only opens from one side (and shuts behind you)
    from PIL import Image
    im = Image.open(S.B + "cubdoor.png").convert("RGB")
    im.crop((0, 0, 32, 32)).save(S.B + "cub_top.png")
    im.crop((0, 32, 32, 64)).save(S.B + "cub_bottom.png")
    for n, t in (("po_door", "Cubicle Door"), ("po_door_oneway", "Door That Shuts Behind You")):
        v = {}
        for half in ("lower", "upper"):
            for hinge in ("left", "right"):
                for o in (False, True):
                    h = "bottom" if half == "lower" else "top"
                    m = f"po_door_{h}_{hinge}{'_open' if o else ''}"
                    w(R + f"models/block/{m}.json", {"parent": f"minecraft:block/door_{h}_{hinge}{'_open' if o else ''}", "textures": {"bottom": "backrooms:block/po/cub_bottom", "top": "backrooms:block/po/cub_top"}})
                    for i, f in enumerate(("east", "south", "west", "north")):
                        y = (i * 90 + ((90 if hinge == "left" else 270) if o else 0)) % 360
                        for pw in ("true", "false"):
                            v[f"facing={f},half={half},hinge={hinge},open={'true' if o else 'false'},powered={pw}"] = dict({"model": f"backrooms:block/{m}"}, **({"y": y} if y else {}))
        w(R + f"blockstates/{n}.json", {"variants": v})
        w(R + f"models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "backrooms:block/po/cub_top"}})
        w(R + f"items/{n}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{n}"}})
        S.MADE[n] = t


def main():
    textures()
    props()
    floors()
    cubes()
    w("src/main/resources/data/backrooms/pool_props.json", S.PROPS)
    lang = json.load(open(R + "lang/en_us.json"))
    for n, t in S.MADE.items():
        lang["block.backrooms." + n] = t
    open(R + "lang/en_us.json", "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
    for p in ("wither_immune", "dragon_immune"):
        path = f"src/main/resources/data/minecraft/tags/block/{p}.json"
        d = json.load(open(path))
        d["values"] += ["backrooms:" + n for n in S.MADE if "backrooms:" + n not in d["values"]]
        open(path, "w").write(json.dumps(d, indent=1))
    print(len(S.MADE), "blocks,", len(S.PROPS), "objects, most parts", max(len(p["parts"]) for p in S.PROPS))


if __name__ == "__main__":
    main()
