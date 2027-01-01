#!/usr/bin/env python3
"""Level Fun (24 Dec): what it is built of and what stands in it. Run from the repository root:  python3 tools/make_fun.py

Walls are one block (lf_wall), as Liminal Home's are: a finish on each side, four rows, and three states of wear. Writing and murals are single blocks whose picture spreads over three. Objects are made with
make_studio3.py's boxes and parts. Writes textures, models, blockstates, items, names, data/backrooms/fun_props.json and fun_writing.json. Every picture and every word is made up here.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(__file__))
import make_home as H
import make_studio3 as S
from make_studio3 import el, flat, move, prop, save, w

R = S.R
S.PRE, S.DIR, S.B = "lf_", "lf/", R + "textures/block/lf/"
S.rng = np.random.default_rng(71)
H.RN = np.random.default_rng(72)
RN = np.random.default_rng(73)
os.makedirs(S.B, exist_ok=True)
S.MADE.clear()
S.PROPS.clear()
cyl, draw, base, carpet, soft, TURN, turned, face = H.cyl, S.draw, H.base, H.carpet, H.soft, H.TURN, H.turned, H.face
N = 64
yy, xx = np.mgrid[0:N, 0:N]
FINISH = ["orange", "orange_red", "yellow", "yellow_red", "peach", "blue", "green", "pink", "stripes", "paper", "foam", "neon", "tile", "pads", "music", "vinyl"]
COL = {"red": (206, 44, 46), "blue": (48, 104, 200), "yellow": (244, 206, 58), "green": (58, 160, 86), "orange": (238, 126, 40), "pink": (236, 116, 168), "purple": (128, 74, 176), "white": (238, 236, 228), "black": (24, 23, 26), "steel": (164, 168, 172),
       "wood": (176, 122, 70), "gold": (214, 170, 62), "dark": (70, 44, 34), "cream": (244, 226, 190), "blood": (112, 16, 16), "wax": (206, 170, 40), "grey": (112, 112, 116), "brass": (190, 150, 74), "glow": (160, 255, 190)}
BALL = ["red", "blue", "yellow", "green"]


def worn(a, k, seed=0):
    """The same thing after a long time: 1 faded, 2 dull, peeling and stained."""
    if k == 0: return a
    a = np.asarray(a, float).copy()
    g = a[..., :3].mean(axis=2, keepdims=True)
    s = (.68, .42)[k - 1]
    c = (g + (a[..., :3] - g) * s) * (.9, .7)[k - 1] + np.array(((6, 4, 0), (8, 5, 0))[k - 1])
    n = soft(16, 1)[..., 0] if a.shape[0] == N else np.zeros(a.shape[:2])
    c -= np.clip(n * (5, 14)[k - 1], 0, 40)[..., None] * np.array((.6, .8, 1))
    if k == 2 and a.shape[0] == N:
        m = soft(8, 1)[..., 0] > 1.25
        c[m] = c[m] * .55 + np.array((150, 138, 112)) * .45
    a[..., :3] = c
    return a


def put(n, img, k=0): save(worn(img, k), n + ("" if k == 0 else f"_w{k}"))


def item(n, model): w(R + f"items/{n}.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/" + model}})


def cube(m, tex): w(R + f"models/block/{m}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "backrooms:block/lf/" + tex}})


def simple(n, title, img, more=0, wear=True, props=None):
    """A plain cube in three states of wear, with a few versions of each the game picks between."""
    out = {}
    for k in range(3 if wear else 1):
        vs = []
        for q in range(more + 1):
            t = f"{n}_{q}" if q else n
            put(t, img(), k)
            m = "lf_" + t + (f"_w{k}" if k else "")
            cube(m, m[3:])
            vs.append({"model": "backrooms:block/" + m})
        out[f"wear={k}" if wear else ""] = vs if more else vs[0]
    w(R + f"blockstates/lf_{n}.json", {"variants": out})
    item("lf_" + n, "lf_" + n)
    S.MADE["lf_" + n] = title


# ------------------------------------------------------------------------------------------------ walls
def pic(fn, bg, size=N, ss=4):
    im = Image.new("RGB", (size * ss, size * ss), tuple(int(v) for v in bg))
    fn(ImageDraw.Draw(im), size * ss)
    return np.asarray(im.resize((size, size), Image.LANCZOS), float)


def balloon(d, x, y, s, c, string=True):
    if string: d.line((x, y + s, x - s * .2, y + s * 2.4), fill=(250, 246, 236), width=max(1, int(s * .08)))
    d.ellipse((x - s * .8, y - s, x + s * .8, y + s), fill=c)
    d.ellipse((x - s * .45, y - s * .65, x - s * .15, y - s * .25), fill=tuple(min(255, int(v + 60)) for v in c))
    d.polygon((x - s * .15, y + s * 1.15, x + s * .15, y + s * 1.15, x, y + s * .95), fill=c)


def wall(n, row):
    c = {"orange": (226, 122, 50), "yellow": (232, 196, 92), "peach": (236, 178, 132), "blue": (92, 140, 196), "green": (120, 172, 96), "pink": (226, 140, 160)}
    if n in c: return base(c[n], 6, 2)
    if n in ("orange_red", "yellow_red"):
        top, red = c[n.split("_")[0]], (184, 48, 42)
        a = base(red if row < 2 else top, 6, 2)
        if row == 2: a[-6:] = (244, 232, 200); a[-7] *= .7
        return a
    if n == "stripes":
        a = base((236, 130, 48), 5)
        a[:, 32:] = base((240, 204, 96), 5)[:, 32:]
        return a
    if n == "paper":
        k = row
        def f(d, W):
            for q, (x, y) in enumerate(((.22, .25), (.72, .62), (.7, .08), (.2, .82))): balloon(d, W * x, W * y, W * .09, COL[BALL[(q + k) % 4]])
        return pic(f, (246, 232, 200)) + ((RN.random((N, N)) - .5) * 5)[..., None]
    if n == "foam":
        a = np.zeros((N, N, 3))
        for p in range(2):
            for q in range(2): a[p * 32:p * 32 + 32, q * 32:q * 32 + 32] = COL[BALL[(p + 2 * q + row) % 4]]
        a = a * .92 + ((RN.random((N, N)) - .5) * 12)[..., None]
        for v in (0, 32): a[v] *= .6; a[:, v] *= .6
        return a
    if n == "neon":
        def f(d, W):
            hues = ((255, 60, 170), (70, 255, 130), (70, 190, 255), (255, 236, 70), (255, 130, 40))
            for _ in range(26):
                x, y = RN.random(2) * W; d.ellipse((x, y, x + 5, y + 5), fill=hues[int(RN.integers(0, 5))])
            for q in range(3):
                x, y, s = *(RN.random(2) * W * .7 + W * .05), W * .13
                h = hues[int(RN.integers(0, 5))]
                if q == 0: d.ellipse((x, y, x + s * 1.6, y + s * 1.6), outline=h, width=5)
                elif q == 1: d.polygon((x, y + s * 1.5, x + s, y, x + s * 2, y + s * 1.5), outline=h, width=5)
                else: d.line([(x + v * s * .4, y + math.sin(v * 1.6) * s * .5 + s * .5) for v in range(6)], fill=h, width=5)
        return pic(f, (14, 11, 22))
    if n == "tile":
        a = base((232, 232, 224), 4)
        for v in range(0, N, 16): a[v] *= .78; a[:, v] *= .78
        return a
    if n == "pads":
        a = base(COL[BALL[row % 4]], 6) * .95
        v = np.abs(xx % 32 - 15.5) / 16
        a *= (1.06 - .3 * v ** 6)[..., None]
        a[-2:] *= .6; a[:, ::32] *= .55
        return a
    if n == "music":
        def f(d, W):
            for q in range(3):
                x, y = W * (.2 + .3 * q), W * (.3 + .3 * ((q + row) % 2))
                d.ellipse((x - W * .05, y - W * .035, x + W * .05, y + W * .035), fill=(16, 16, 20)); d.line((x + W * .045, y, x + W * .045, y - W * .2), fill=(16, 16, 20), width=6)
                if q % 2: d.line((x + W * .045, y - W * .2, x + W * .11, y - W * .13), fill=(16, 16, 20), width=6)
        return pic(f, (236, 176, 64)) + ((RN.random((N, N)) - .5) * 5)[..., None]
    a = base((36, 122, 66), 7, 3)                                                       # vinyl: soft panels, stitched
    v = np.abs(yy % 32 - 15.5) / 16
    a *= (1.1 - .38 * v ** 4)[..., None]
    a[::32] *= .5
    a[1::32, ::3] *= .75
    return a


def skirt(a, n):
    if n in ("foam", "tile", "pads", "vinyl", "neon"): return a
    a = a.copy()
    a[N - 9:] = np.array((118, 74, 44) if n != "blue" else (238, 234, 222), float) + ((RN.random((9, N)) - .5) * 5)[..., None]
    a[N - 9] *= .7
    a[N - 1] *= .6
    return a


def walls():
    parts = []
    for k, n in enumerate(FINISH):
        for row in range(4):
            a = wall(n, row)
            if row == 0: a = skirt(a, n)
            for e in range(3):
                t = f"wall_{n}_{row}" + (f"_w{e}" if e else "")
                save(worn(a, e), t)
                m = "lf_side_" + t[5:]
                face(m, "backrooms:block/lf/" + t)
                for ax, one, two in (("z", "north", "south"), ("x", "west", "east")):
                    s = dict(axis=ax, row=str(row), wear=str(e))
                    parts.append({"when": dict(s, a=str(k)), "apply": turned(m, one)})
                    parts.append({"when": dict(s, b=str(k)), "apply": turned(m, two)})
                    for q in (("east", "west") if ax == "z" else ("north", "south")): parts.append({"when": dict(s, a=str(k)), "apply": turned(m, q)})
    save(flat((196, 176, 140), N, 5), "cap")
    w(R + "models/block/lf_wall_caps.json", {"parent": "minecraft:block/block", "textures": {"a": "backrooms:block/lf/cap", "particle": "backrooms:block/lf/cap"},
                                             "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {f: {"texture": "#a", "cullface": f} for f in ("up", "down")}}]})
    parts.append({"apply": {"model": "backrooms:block/lf_wall_caps"}})
    w(R + "blockstates/lf_wall.json", {"multipart": parts})
    cube("lf_wall_item", "wall_orange_red_2")
    item("lf_wall", "lf_wall_item")
    S.MADE["lf_wall"] = "Party Wall"


# ------------------------------------------------------------------------------------------------ floors and ceilings
def floors():
    def arcade():
        def f(d, W):
            hues = ((255, 64, 160), (60, 230, 130), (64, 170, 255), (255, 220, 60), (255, 130, 50))
            for _ in range(60):
                x, y = RN.random(2) * W; d.ellipse((x, y, x + 4, y + 4), fill=hues[int(RN.integers(0, 5))])
            for q in range(4):
                x, y = W * (.12 + .5 * (q % 2)) + RN.random() * 20, W * (.12 + .5 * (q // 2)) + RN.random() * 20
                h, s = hues[int(RN.integers(0, 5))], W * .1
                if q % 3 == 0: d.line([(x + v * s * .45, y + math.sin(v * 1.7) * s * .5 + s * .6) for v in range(7)], fill=h, width=9)
                elif q % 3 == 1: d.polygon((x, y + s * 2, x + s, y, x + s * 2, y + s * 2), outline=h, width=8)
                else: d.ellipse((x, y, x + s * 2, y + s * 2), outline=h, width=8)
        return pic(f, (26, 20, 48)) + ((RN.random((N, N)) - .5) * 16)[..., None]
    simple("carpet_arcade", "Arcade Carpet", arcade, 4)

    def loud():
        def f(d, W):
            for q in range(7):
                x, y, s = *(RN.random(2) * W * .8), W * (.07 + .07 * RN.random())
                d.ellipse((x, y, x + s * 2, y + s * 2), fill=((240, 180, 50), (70, 40, 130), (226, 90, 40))[q % 3]); d.ellipse((x + s * .5, y + s * .5, x + s * 1.5, y + s * 1.5), fill=(178, 30, 36))
        return pic(f, (178, 30, 36)) + ((RN.random((N, N)) - .5) * 18)[..., None]
    simple("carpet_loud", "Loud Red Carpet", loud, 3)
    simple("carpet_orange", "Orange Carpet", lambda: carpet((206, 108, 44)), 2)
    simple("carpet_blue", "Blue Party Carpet", lambda: carpet((50, 74, 142)), 2)
    simple("carpet_green", "Green Party Carpet", lambda: carpet((44, 122, 62)), 2)
    def checked():                                                                       # red and white, two to a block
        a = np.array(wall("tile", 0), float) * np.array((.9, .88, .84)); h = a.shape[0] // 2
        for y0, x0 in ((0, 0), (h, h)): a[y0:y0 + h, x0:x0 + h] = a[y0:y0 + h, x0:x0 + h] * np.array((.74, .16, .16))
        return a
    simple("kitchen_tile", "Kitchen Tile", checked, 1)
    simple("black_mat", "Black Rubber Mat", lambda: base((30, 29, 33), 8, 3), 1)
    simple("ceiling", "Party Ceiling", lambda: base((232, 214, 176), 7, 2), 1)
    simple("ceiling_dark", "Dark Ceiling", lambda: base((44, 40, 48), 7, 3), 1)

    def grid():
        a = base((222, 212, 188), 7, 2)
        for _ in range(150): x, y = RN.integers(2, N - 2, 2); a[y, x] -= 26
        a[:2] = a[:, :2] = (180, 170, 146)
        return a
    simple("ceiling_tile", "Party Ceiling Tile", grid, 1)
    # floor squares and foam tiles in six colours; the walls and floor of inflatables; foam to climb on
    six = ["red", "blue", "yellow", "green", "orange", "purple"]
    for n, title, fn in (("squares", "Coloured Floor Square", lambda c: carpet(c, 14, 3)), ("foam", "Foam Tile", lambda c: puzzle(c)), ("inflate", "Inflatable", lambda c: puffed(c)), ("block", "Foam Block", lambda c: padded(c))):
        v = {}
        for k, h in enumerate(six):
            for e in range(3):
                t = f"{n}_{h}"
                put(t, fn(COL[h]), e)
                m = "lf_" + t + (f"_w{e}" if e else "")
                cube(m, m[3:])
                v[f"hue={k},wear={e}"] = {"model": "backrooms:block/" + m}
        w(R + f"blockstates/lf_{n}.json", {"variants": v})
        item("lf_" + n, f"lf_{n}_red")
        S.MADE["lf_" + n] = title
    # a carpet with roads on it: four blocks by four
    def roads(d, W):
        q = W / 8
        d.rectangle((0, 0, W, W), fill=(74, 150, 78))
        for x, y, c in ((.4, .5, (208, 60, 50)), (5, .6, (60, 110, 190)), (5.2, 5.2, (240, 190, 60)), (.5, 5.4, (150, 90, 170))): d.rectangle((x * q, y * q, (x + 1.8) * q, (y + 1.5) * q), fill=c); d.polygon((x * q, y * q, (x + 1.8) * q, y * q, (x + .9) * q, (y - .5) * q), fill=(90, 50, 40))
        for v in (3, ):
            d.rectangle((v * q, 0, (v + 1.6) * q, W), fill=(88, 88, 92)); d.rectangle((0, v * q, W, (v + 1.6) * q), fill=(88, 88, 92))
            for s in range(16): d.rectangle(((v + .75) * q, s * q / 2, (v + .85) * q, s * q / 2 + q * .25), fill=(238, 232, 210)); d.rectangle((s * q / 2, (v + .75) * q, s * q / 2 + q * .25, (v + .85) * q), fill=(238, 232, 210))
        d.ellipse((2.9 * q, 2.9 * q, 4.7 * q, 4.7 * q), fill=(88, 88, 92)); d.ellipse((3.5 * q, 3.5 * q, 4.1 * q, 4.1 * q), fill=(74, 150, 78))
        d.ellipse((6.2 * q, 2.0 * q, 7.6 * q, 2.7 * q), fill=(70, 150, 210))
    big = pic(roads, (0, 0, 0), 256, 3) + ((RN.random((256, 256)) - .5) * 14)[..., None]
    v = {}
    for k in range(16):
        for e in range(3):
            put(f"road_{k}", big[k // 4 * 64:k // 4 * 64 + 64, k % 4 * 64:k % 4 * 64 + 64], e)
            m = f"road_{k}" + (f"_w{e}" if e else "")
            cube("lf_" + m, m)
            v[f"tile={k},wear={e}"] = {"model": "backrooms:block/lf_" + m}
    w(R + "blockstates/lf_road.json", {"variants": v})
    item("lf_road", "lf_road_5")
    S.MADE["lf_road"] = "Road Carpet"


def puzzle(c):
    a = base(c, 8, 1) * .95
    for v in (0, 32):
        a[v] *= .62; a[:, v] *= .62
    return a


def puffed(c):
    a = base(c, 5, 1)
    v = np.abs(xx % 32 - 15.5) / 16
    a = a * (1.14 - .42 * v ** 3)[..., None]
    a[:, 0] *= .7
    return np.clip(a, 0, 255)


def padded(c):
    a = base(c, 6, 1)
    m = np.minimum(np.minimum(xx, 63 - xx), np.minimum(yy, 63 - yy))
    return a * np.clip(.62 + m / 12, 0, 1)[..., None]


# ------------------------------------------------------------------------------------------------ what Play Rooms are made of
def play():
    def tube():
        def f(d, W):
            for x in (.0, .5): d.rectangle((W * x, 0, W * (x + .035), W), fill=(16, 96, 58))
            for x, y, q in ((.2, .22, .05), (.72, .4, .035), (.36, .7, .06), (.84, .84, .04), (.62, .1, .025)): d.ellipse((W * (x - q), W * (y - q * 1.5), W * (x + q), W * (y + q * 1.5)), fill=(226, 255, 236))
            for x in (.12, .62): d.rectangle((W * x, 0, W * (x + .1), W), fill=(62, 214, 128))
        return pic(f, (34, 168, 96))
    simple("tube", "Glowing Tunnel Wall", tube, 0, wear=False)
    def balls(dark):
        def f(d, W):
            pts = sorted(((float(RN.random()), float(RN.random()), int(RN.integers(0, 4))) for _ in range(46)), key=lambda q: q[1])
            for x, y, c in pts:
                for ox in (-1, 0, 1):
                    for oy in (-1, 0, 1):
                        X, Y, s = (x + ox) * W, (y + oy) * W, W * .125
                        d.ellipse((X - s, Y - s, X + s, Y + s), fill=tuple(int(v * .72 * dark) for v in COL[BALL[c]])); d.ellipse((X - s * .92, Y - s, X + s * .8, Y + s * .72), fill=tuple(int(v * dark) for v in COL[BALL[c]]))
                        d.ellipse((X - s * .5, Y - s * .7, X - s * .1, Y - s * .3), fill=tuple(int(min(255, v + 80) * dark) for v in COL[BALL[c]]))
        return pic(f, tuple(int(v * dark) for v in (60, 30, 40)))
    v = {}
    for k, n in enumerate(("balls", "balls_deep")):                                      # the ones on top, and the ones where the light has gone
        for q in range(3):
            save(balls((1, .3)[k]), f"{n}_{q}")
            cube(f"lf_{n}_{q}", f"{n}_{q}")
        v[f"deep={'true' if k else 'false'}"] = [{"model": f"backrooms:block/lf_{n}_{q}"} for q in range(3)]
    w(R + "blockstates/lf_balls.json", {"variants": v})
    item("lf_balls", "lf_balls_0")
    S.MADE["lf_balls"] = "Party Balls"
    simple("shaft", "Dark Padding", lambda: base((24, 20, 30), 5, 2), 0, wear=False)
    # a net to climb: on the side of the block it faces away from; and one lying flat that doesn't hold
    v = {}
    w(R + "models/block/lf_net.json", {"parent": "minecraft:block/block", "textures": {"a": "backrooms:block/lf/net", "particle": "backrooms:block/lf/net"}, "elements": [{"from": [0, 0, 15], "to": [16, 16, 15], "faces": {f: {"uv": [0, 0, 16, 16], "texture": "#a"} for f in ("north", "south")}}]})
    for f in TURN: v[f"facing={f}"] = turned("lf_net", f)
    w(R + "blockstates/lf_net.json", {"variants": v}); item("lf_net", "lf_net"); S.MADE["lf_net"] = "Climbing Net"
    w(R + "models/block/lf_net_flat.json", {"parent": "minecraft:block/block", "textures": {"a": "backrooms:block/lf/net", "particle": "backrooms:block/lf/net"}, "elements": [{"from": [0, 15, 0], "to": [16, 15, 16], "faces": {f: {"uv": [0, 0, 16, 16], "texture": "#a"} for f in ("up", "down")}}]})
    w(R + "blockstates/lf_net_flat.json", {"variants": {"": {"model": "backrooms:block/lf_net_flat"}}}); item("lf_net_flat", "lf_net_flat"); S.MADE["lf_net_flat"] = "Safety Net"
    # slides: a slope in two halves of a block's height, with low sides
    v = {}
    for k, h in enumerate(("yellow", "red", "blue")):
        els = [{"from": [0, 0, q], "to": [16, 16 - q, q + 1], "faces": {f: {"texture": "#a"} for f in ("up", "south", "east", "west", "down")}} for q in range(16)]
        w(R + f"models/block/lf_slide_{h}.json", {"parent": "minecraft:block/block", "textures": {"a": "backrooms:block/lf/" + h, "particle": "backrooms:block/lf/" + h}, "elements": els})
        for f, y in (("south", 0), ("west", 90), ("north", 180), ("east", 270)): v[f"facing={f},hue={k}"] = dict({"model": f"backrooms:block/lf_slide_{h}"}, **({"y": y} if y else {}))
    for k in (3, 4, 5):
        for f, y in (("south", 0), ("west", 90), ("north", 180), ("east", 270)): v[f"facing={f},hue={k}"] = v[f"facing={f},hue=0"]
    w(R + "blockstates/lf_slide.json", {"variants": v}); item("lf_slide", "lf_slide_yellow"); S.MADE["lf_slide"] = "Slide"


def items():
    def paper(n, title, bg, fn):
        im = Image.new("RGBA", (256, 256), (0, 0, 0, 0)); fn(ImageDraw.Draw(im)); im.resize((32, 32), Image.LANCZOS).save(R + f"textures/item/lf_{n}.png")
        w(R + f"models/item/lf_{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"backrooms:item/lf_{n}"}})
        w(R + f"items/lf_{n}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/lf_{n}"}})
        ITEMS[f"lf_{n}"] = title
    paper("invitation", "Invitation", 0, lambda d: [d.polygon((20, 60, 236, 40, 240, 210, 26, 226), fill=(246, 226, 180, 255)), d.polygon((20, 60, 236, 40, 132, 140), fill=(232, 120, 50, 255)), d.ellipse((112, 112, 156, 156), fill=(200, 40, 44, 255))])
    paper("ticket", "Ticket", 0, lambda d: [d.polygon((20, 90, 226, 60, 238, 160, 32, 194), fill=(206, 44, 46, 255)), d.line((60, 100, 74, 174), fill=(250, 220, 130, 255), width=8), d.ellipse((122, 92, 176, 146), fill=(250, 214, 70, 255))])
    paper("rave_fuel", "Rave Fuel", 0, lambda d: [d.rounded_rectangle((86, 30, 170, 232), 18, fill=(250, 60, 160, 255)), d.rectangle((86, 92, 170, 170), fill=(90, 255, 140, 255)), d.polygon((132, 96, 104, 140, 126, 140, 118, 168, 154, 122, 130, 122), fill=(20, 20, 30, 255)), d.rectangle((104, 18, 152, 34), fill=(200, 204, 208, 255))])
    paper("cake_slice", "Slice of Party Cake", 0, lambda d: [d.polygon((24, 120, 200, 70, 236, 120, 236, 196, 24, 196), fill=(244, 226, 190, 255)), d.polygon((24, 120, 200, 70, 236, 120), fill=(96, 222, 116, 255)), d.rectangle((24, 150, 236, 164), fill=(96, 222, 116, 255))])
    paper("cookie", "Party Cookie", 0, lambda d: [d.ellipse((36, 36, 220, 220), fill=(214, 164, 96, 255)), [d.ellipse((x, y, x + 30, y + 28), fill=c) for x, y, c in ((70, 74, (150, 90, 220, 255)), (138, 66, (90, 230, 130, 255)), (164, 128, (150, 90, 220, 255)), (104, 124, (90, 230, 130, 255)), (76, 164, (150, 90, 220, 255)), (138, 172, (90, 230, 130, 255)))]])
    paper("crisps", "Bag of Crisps", 0, lambda d: [d.polygon((58, 30, 198, 30, 206, 226, 50, 226), fill=(250, 150, 40, 255)), d.rectangle((58, 26, 198, 46), fill=(200, 204, 208, 255)), d.rectangle((50, 212, 206, 230), fill=(200, 204, 208, 255)), d.ellipse((84, 84, 172, 172), fill=(250, 224, 90, 255)), d.ellipse((106, 108, 118, 126), fill=(30, 26, 30, 255)), d.ellipse((138, 108, 150, 126), fill=(30, 26, 30, 255)), d.arc((102, 104, 154, 156), 20, 160, fill=(30, 26, 30, 255), width=7)])
    paper("cupcake", "Party Cupcake", 0, lambda d: [d.polygon((70, 130, 186, 130, 168, 226, 88, 226), fill=(70, 200, 210, 255)), d.ellipse((54, 70, 202, 146), fill=(150, 90, 220, 255)), d.ellipse((84, 40, 172, 106), fill=(176, 116, 236, 255)), d.ellipse((114, 24, 144, 54), fill=(90, 255, 140, 255))])
    paper("sweets", "Party Sweets", 0, lambda d: [q for x, y, c in ((60, 80, (250, 60, 160, 255)), (150, 100, (90, 255, 140, 255)), (90, 160, (250, 214, 70, 255))) for q in (d.polygon((x - 34, y - 10, x, y + 18, x - 34, y + 46), fill=c), d.polygon((x + 86, y - 10, x + 52, y + 18, x + 86, y + 46), fill=c), d.ellipse((x - 6, y - 12, x + 58, y + 48), fill=c))])
    paper("cake_stained", "Slice of Stained Cake", 0, lambda d: [d.polygon((24, 120, 200, 70, 236, 120, 236, 196, 24, 196), fill=(226, 196, 150, 255)), d.polygon((24, 120, 200, 70, 236, 120), fill=(236, 226, 214, 255)), d.rectangle((24, 146, 236, 172), fill=(112, 12, 14, 255)), d.line((90, 170, 90, 214), fill=(112, 12, 14, 255), width=14)])
    paper("pizza_slice", "Cold Pizza", 0, lambda d: [d.polygon((30, 50, 226, 50, 128, 236), fill=(238, 190, 80, 255)), d.rectangle((26, 36, 230, 62), fill=(190, 126, 60, 255)), d.ellipse((78, 78, 118, 118), fill=(180, 44, 34, 255)), d.ellipse((130, 92, 168, 130), fill=(180, 44, 34, 255))])
    paper("punch", "Cup of Punch", 0, lambda d: [d.polygon((66, 60, 190, 60, 172, 232, 84, 232), fill=(206, 44, 46, 255)), d.ellipse((66, 44, 190, 78), fill=(240, 120, 140, 255))])
    paper("kazoo", "Party Horn", 0, lambda d: [d.polygon((24, 196, 40, 214, 150, 110, 130, 90), fill=(244, 206, 58, 255)), d.arc((120, 30, 230, 140), 90, 420, fill=(48, 104, 200, 255), width=22)])
    paper("smoke_mask", "Partypooper's Mask", 0, lambda d: [d.ellipse((40, 60, 216, 214), fill=(70, 72, 76, 255)), d.ellipse((64, 84, 118, 138), fill=(150, 190, 200, 255)), d.ellipse((138, 84, 192, 138), fill=(150, 190, 200, 255)), d.ellipse((94, 146, 162, 214), fill=(40, 42, 46, 255))])
    paper("map_scrap", "Map Scrap", 0, lambda d: [d.polygon((30, 44, 206, 26, 236, 190, 150, 210, 120, 232, 40, 214), fill=(222, 212, 184, 255)), d.line((70, 90, 70, 150, 130, 150, 130, 110, 186, 110), fill=(70, 70, 76, 255), width=8), d.line((70, 90, 110, 90), fill=(70, 70, 76, 255), width=8), d.polygon((186, 88, 220, 112, 186, 134), fill=(176, 44, 40, 255)), d.ellipse((60, 176, 84, 200), outline=(70, 70, 76, 255), width=6)])
    paper("present", "Present", 0, lambda d: [d.rectangle((44, 80, 212, 226), fill=(40, 38, 44, 255)), d.rectangle((116, 80, 140, 226), fill=(226, 186, 84, 255)), d.rectangle((44, 136, 212, 158), fill=(226, 186, 84, 255)), d.ellipse((78, 36, 128, 84), outline=(226, 186, 84, 255), width=14), d.ellipse((128, 36, 178, 84), outline=(226, 186, 84, 255), width=14)])


ITEMS = {}


def smoke():
    """The Afterparty's: soft grey with a little purple in it, thin near its edges; the lowest layer starts a third of the way up."""
    import numpy as np
    rng = np.random.default_rng(77)
    n = 64
    a = np.zeros((n, n))
    for f, k in ((2, 1.0), (4, .6), (8, .35), (16, .15)):
        g = rng.random((f, f)); yy, xx = np.mgrid[0:n, 0:n] / n * f
        i, j = yy.astype(int), xx.astype(int); u, v = yy - i, xx - j; u, v = u * u * (3 - 2 * u), v * v * (3 - 2 * v)
        a += k * ((g[i % f, j % f] * (1 - u) + g[(i + 1) % f, j % f] * u) * (1 - v) + (g[i % f, (j + 1) % f] * (1 - u) + g[(i + 1) % f, (j + 1) % f] * u) * v)
    a = (a - a.min()) / (a.max() - a.min())
    for thin in (0, 1):
        im = np.zeros((n, n, 4), np.uint8)
        im[..., 0] = 150 + 34 * a; im[..., 1] = 142 + 34 * a; im[..., 2] = 156 + 36 * a; im[..., 3] = (54 + 50 * a) if thin else (112 + 66 * a)
        im = Image.fromarray(im, "RGBA"); im.save(R + f"textures/block/lf/smoke_{thin}.png")
    v = {}
    for low in (0, 1):
        for thin in (0, 1):
            y = 4.8 if low else 0
            faces = {f: {"texture": "#s", "uv": [0, 0, 16, 16 - (y if f not in ("up", "down") else 0)]} for f in S.FACES}
            for f in faces:
                if f != "down" or not low: faces[f]["cullface"] = f
            t = {"sprite": f"backrooms:block/lf/smoke_{thin}", "force_translucent": True}
            w(R + f"models/block/lf_smoke_{low}{thin}.json", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": {"s": t, "particle": t}, "elements": [{"from": [0, y, 0], "to": [16, 16, 16], "shade_direction_override": "up", "faces": faces}]})
            v[f"low={str(bool(low)).lower()},thin={str(bool(thin)).lower()}"] = {"model": f"backrooms:block/lf_smoke_{low}{thin}"}
    w(R + "blockstates/lf_smoke.json", {"variants": v})
    S.MADE["lf_smoke"] = "Afterparty Smoke"
    item("lf_smoke", "lf_smoke_00")


def looks():
    """What your own eyes do: the smoke (three strengths), the rush, the crash and the heavy one."""
    for n, (blur, sat, pulse, swim) in {"fun_smoke_0": (.45, .9, 0, .3), "fun_smoke_1": (.9, .75, 0, .7), "fun_smoke_2": (1.5, .6, 0, 1.2), "fun_rush": (.12, 1.45, 1, .15), "fun_crash": (.5, .55, 0, .6), "fun_crash_heavy": (1.0, .35, 0, 1.1)}.items():
        u = [{"name": k, "type": "float", "value": v} for k, v in (("Blur", blur), ("Sat", sat), ("Pulse", pulse), ("Swim", swim))]
        w(R + f"post_effect/{n}.json", {"targets": {"swap": {}}, "passes": [
            {"vertex_shader": "minecraft:core/screenquad", "fragment_shader": "backrooms:post/fun", "inputs": [{"sampler_name": "In", "target": "minecraft:main", "bilinear": True}], "output": "swap", "uniforms": {"FunConfig": u}},
            {"vertex_shader": "minecraft:core/screenquad", "fragment_shader": "minecraft:post/blit", "inputs": [{"sampler_name": "In", "target": "swap"}], "output": "minecraft:main", "uniforms": {"BlitConfig": [{"name": "ColorModulate", "type": "vec4", "value": [1.0, 1.0, 1.0, 1.0]}]}}]})


# ------------------------------------------------------------------------------------------------ lights
def lights():
    """STYLE 0 a tray of tubes, 1 a warm bowl, 2 one bare strip, 3 a purple tube."""
    for st in range(4):
        for on in (True, False):
            hot = ((255, 240, 206), (255, 214, 150), (244, 246, 236), (150, 90, 255))[st] if on else (150, 142, 124)
            t = f"glass_{st}_{'on' if on else 'off'}"
            save(flat(hot, 32, 3), t)
            em = {"light_emission": 15, "shade_direction_override": "up"} if on else {}
            tex = {"c": "backrooms:block/lf/" + ("ceiling_dark" if st == 3 else "ceiling_tile" if st == 0 else "ceiling"), "g": "backrooms:block/lf/" + t, "r": "backrooms:block/lf/white"}
            tex["particle"] = tex["c"]
            els = [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {f: {"texture": "#c", "cullface": f} for f in S.FACES}}]
            if st == 0: els += [dict({"from": [.8, -.2, .8], "to": [15.2, 0, 15.2], "faces": {"down": {"texture": "#g"}}}, **em)]
            elif st == 1: els += [dict({"from": [3, -1, 3], "to": [13, 0, 13], "faces": {f: {"texture": "#r"} for f in S.FACES if f != "up"}}), dict({"from": [4, -4, 4], "to": [12, -1, 12], "faces": {f: {"texture": "#g"} for f in S.FACES if f != "up"}}, **em)]
            else: els += [dict({"from": [0, -2, 6], "to": [16, 0, 10], "faces": {f: {"texture": "#g"} for f in S.FACES if f != "up"}}, **em)]
            for e in els[1:]:
                (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
                for f, q in e["faces"].items(): q["uv"] = [x0, z0, x1, z1] if f in ("up", "down") else [x0, 0, x1, max(1, y1 - y0)] if f in ("north", "south") else [z0, 0, z1, max(1, y1 - y0)]
            w(R + f"models/block/lf_light_{st}_{'on' if on else 'off'}.json", {"parent": "minecraft:block/block", "textures": tex, "elements": els})
    for f in (False, True):
        n = "lf_light" + ("_flicker" if f else "")
        S.MADE[n] = "Party Light" + (" (Failing)" if f else "")
        src = json.load(open(R + "blockstates/office_troffer" + ("_flicker" if f else "") + ".json"))
        out = {}
        for key in src["variants"]:
            q = dict(x.split("=") for x in key.split(",") if "=" in x)
            st = int(q.get("style", 0))
            out[key] = {"model": f"backrooms:block/lf_light_{st if st < 4 else 0}_{'on' if q.get('lit', 'true') == 'true' else 'off'}"}
        w(R + f"blockstates/{n}.json", {"variants": out})
        item(n, "lf_light_1_on")


# ------------------------------------------------------------------------------------------------ doors
def doors():
    def leaf(n, c, fn):
        im = Image.new("RGBA", (128, 256), tuple(c) + (255,))
        fn(ImageDraw.Draw(im))
        a = np.asarray(im.resize((32, 64), Image.LANCZOS), float).copy()
        a[..., :3] += ((RN.random((64, 32)) - .5) * 5)[..., None]
        save(a[:32], n + "_top")
        save(a[32:], n + "_bottom")
        i = Image.new("RGBA", (64, 64))
        i.paste(im.resize((32, 64), Image.LANCZOS), (16, 0))
        i.save(R + f"textures/item/lf_{n}.png")
    knob = lambda d: d.ellipse((104, 126, 120, 142), fill=(212, 172, 90, 255), outline=(90, 70, 40, 255), width=2)
    def party(c2):
        def f(d):
            d.rectangle((8, 8, 120, 248), outline=c2 + (255,), width=6)
            for q, (x, y) in enumerate(((40, 60), (84, 90), (56, 170), (90, 200))): balloon(d, x, y, 15, COL[BALL[q]], q < 2)
            knob(d)
        return f
    leaf("door_red", (190, 44, 42), party((240, 206, 80)))
    leaf("door_blue", (52, 98, 182), party((246, 232, 200)))
    leaf("door_yellow", (240, 200, 66), party((206, 60, 46)))
    leaf("door_green", (70, 150, 84), party((246, 206, 90)))
    leaf("door_steel", (150, 152, 152), lambda d: [d.rectangle((40, 30, 88, 90), fill=(30, 34, 36, 255), outline=(100, 102, 102, 255), width=5), d.rectangle((6, 196, 122, 250), fill=(176, 178, 178, 255))])
    leaf("door_exit", (118, 122, 118), lambda d: [d.rectangle((8, 8, 120, 248), outline=(96, 100, 96, 255), width=4), d.rectangle((14, 128, 114, 142), fill=(150, 40, 36, 255)), d.rectangle((14, 142, 114, 146), fill=(70, 20, 18, 255))])
    def grand(d):
        d.rectangle((10, 10, 118, 246), outline=(216, 172, 66, 255), width=6)
        for y0, y1 in ((24, 112), (132, 232)): d.rectangle((26, y0, 102, y1), outline=(216, 172, 66, 255), width=4)
        d.ellipse((92, 118, 114, 140), fill=(226, 186, 84, 255), outline=(110, 80, 30, 255), width=2)
    leaf("door_grand", (134, 22, 30), grand)
    # the one painted by a child: a face, a sun, balloons, all of it wrong
    def painted(d):
        for q in range(9): d.line((0, q * 30 + 4, 128, q * 30 + (q % 3) * 9), fill=((250, 150, 50), (246, 214, 70), (240, 100, 60))[q % 3] + (255,), width=26)
        d.ellipse((24, 26, 104, 106), fill=(250, 220, 70, 255), outline=(40, 24, 20, 255), width=4)
        d.ellipse((44, 50, 54, 66), fill=(30, 20, 20, 255)); d.ellipse((76, 48, 86, 64), fill=(30, 20, 20, 255)); d.arc((38, 50, 92, 96), 10, 170, fill=(30, 20, 20, 255), width=6)
        for q, (x, y) in enumerate(((30, 160), (66, 176), (98, 152))): balloon(d, x, y, 15, COL[BALL[q]])
        knob(d)
    def backstage(d):
        for y0, y1 in ((20, 116), (136, 236)): d.rectangle((22, y0, 106, y1), outline=(70, 46, 32, 255), width=4)
        d.polygon([(64 + (22 if q % 2 == 0 else 9) * math.sin(q * math.pi / 5), 66 - (22 if q % 2 == 0 else 9) * math.cos(q * math.pi / 5)) for q in range(10)], fill=(206, 168, 70, 255))
        knob(d)
    leaf("door_backstage", (98, 66, 46), backstage)
    leaf("door_painted", (246, 160, 60), painted)
    for n, t in (("red", "Red Party Door"), ("blue", "Blue Party Door"), ("yellow", "Yellow Party Door"), ("green", "Green Party Door"), ("steel", "Kitchen Door"), ("grand", "Party Doors"), ("exit", "Exit Door"), ("painted", "Painted Door"), ("backstage", "Dressing-Room Door")):
        name, v = "lf_door_" + n, {}
        for half in ("lower", "upper"):
            for hinge in ("left", "right"):
                for op in (False, True):
                    b = "bottom" if half == "lower" else "top"
                    m = f"{name}_{b}_{hinge}{'_open' if op else ''}"
                    w(R + f"models/block/{m}.json", {"parent": f"minecraft:block/door_{b}_{hinge}{'_open' if op else ''}", "textures": {"top": f"backrooms:block/lf/door_{n}_top", "bottom": f"backrooms:block/lf/door_{n}_bottom"}})
                    for f, y in (("east", 0), ("south", 90), ("west", 180), ("north", 270)):
                        q = (y + (0 if not op else 90 if hinge == "left" else 270)) % 360
                        v[f"facing={f},half={half},hinge={hinge},open={str(op).lower()}"] = dict({"model": "backrooms:block/" + m}, **({"y": q} if q else {}))
        w(R + f"blockstates/{name}.json", {"variants": v})
        w(R + f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"backrooms:item/{name}"}})
        w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/" + name}})
        S.MADE[name] = t


# ------------------------------------------------------------------------------------------------ writing and murals
WRITING = """COME IN|WE SAVED YOU A SEAT|YOU ARE NOT LATE|STAY FOR CAKE|IT IS ALWAYS SOMEBODY'S BIRTHDAY|NOBODY LEAVES EARLY|THE MUSIC IS FOR YOU|WE HEARD YOU COMING|TAKE YOUR SHOES OFF|SIT WITH US|BLOW THEM OUT
YOU LOOK HUNGRY|EVERYONE IS HERE NOW|ONE MORE GAME|DON'T BE SHY|WE MADE THIS FOR YOU|WHO LET YOU IN|THE DOOR IS THIS WAY|NOT THAT WAY|KEEP DANCING|YOU CAN REST LATER|SMILE|SMILE BIGGER|YOU DROPPED THIS
HIDE AND SEEK|WE COUNTED TO A HUNDRED|FOUND YOU|YOU ARE GETTING WARMER|MORE BALLOONS|SAVE SOME FOR US|IT WASN'T JAM|YOUR FRIENDS ARE EATING|WE LIKE THE QUIET ONES|RUN IF YOU LIKE|WE WILL WAIT
HAPPY BIRTHDAY TO|WE FORGOT THE NAME|IS IT YOU|MAKE A WISH|NOT THAT WISH|THE CAKE IS BIGGER INSIDE|LOOK UNDER THE TABLE|DON'T LOOK UNDER THE TABLE|WE CLEANED UP FOR YOU|WHERE IS YOUR HAT|HOLD STILL|SAY CHEESE
WE NEVER RUN OUT|TWO SLICES EACH|IT'S A SURPRISE|CLOSE YOUR EYES|NO PEEKING|LAST ONE IN|YOU WERE HERE BEFORE|WE KEPT YOUR PLATE|THE BALL PIT IS SAFE|HE IS IN THE BALL PIT|LET'S ALL HOLD HANDS|SHE SAID SHE'D STAY
THE LIGHTS ARE TIRED|PLEASE EAT|PLEASE|IT ISN'T OVER|WE DON'T SLEEP EITHER|THANK YOU FOR COMING|COME BACK SOON|YOU FORGOT YOUR PRESENT|OPEN IT|OPEN IT NOW|THE EXIT IS A GAME|WARM WARM COLD|ALMOST
WE CAN SEE YOUR FEET|THAT WASN'T US|YOU'RE IT|PASS IT ON""".replace("\n", "|").split("|")


def writing():
    f0 = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 60)
    colours = [(196, 30, 34), (40, 80, 176), (24, 22, 26), (222, 96, 30), (34, 122, 66), (120, 40, 130), (236, 200, 60)]
    v = {}
    for k, t in enumerate(WRITING):
        rng = np.random.default_rng(900 + k)
        words, lines = t.split(), [""]
        for q in words:
            if len(lines[-1]) + len(q) > 13 and lines[-1]: lines.append("")
            lines[-1] = (lines[-1] + " " + q).strip()
        lines.append("= )")
        c = colours[int(rng.integers(0, 7))]
        s = 768 if False else 640
        im = Image.new("RGBA", (s, s), (0, 0, 0, 0))
        size = min(s / (max(len(q) for q in lines) * .74 + .6), s / (len(lines) * 1.15 + .2), 150)
        y = (s - len(lines) * size * 1.12) / 2
        for q in lines:                                                               # a letter at a time, by a hand that doesn't write much
            x = (s - len(q) * size * .74) / 2
            for ch in q:
                g = Image.new("RGBA", (int(size * 1.7),) * 2, (0, 0, 0, 0))
                z = size * rng.uniform(.84, 1.12)
                ImageDraw.Draw(g).text((size * .85, size * .85), ch, font=f0.font_variant(size=int(z)), fill=c + (255,), anchor="mm")
                g = g.rotate(rng.uniform(-9, 9), Image.BICUBIC)
                im.alpha_composite(g, (max(0, int(x - size * .48 + rng.uniform(-2, 2))), max(0, int(y - size * .3 + rng.uniform(-size * .06, size * .06)))))
                x += size * .74
            y += size * 1.12
        a = np.asarray(im.resize((160, 160), Image.LANCZOS), float).copy()
        n = np.kron(rng.random((40, 40)), np.ones((4, 4)))
        a[..., 3] = np.where((a[..., 3] > 105) & (n > .05), 255, 0)
        for x in rng.integers(20, 140, 3):                                            # it ran
            col = np.nonzero(a[:, x, 3])[0]
            if len(col): a[col[-1]:col[-1] + int(rng.integers(5, 24)), x] = c + (255,)
        save(a, f"writing_{k}")
        spread(f"writing_{k}", v, f"text={k}")
    w(R + "blockstates/lf_writing.json", {"variants": v})
    item("lf_writing", "lf_writing_0")
    S.MADE["lf_writing"] = "Party Writing"
    w("src/main/resources/data/backrooms/fun_writing.json", [t + " = )" for t in WRITING])


def spread(n, v, key):
    """A picture three blocks by three on the wall behind the middle one."""
    w(R + f"models/block/lf_{n}.json", {"parent": "minecraft:block/block", "textures": {"a": "backrooms:block/lf/" + n, "particle": "backrooms:block/lf/" + n},
                                        "elements": [{"from": [-16, -16, 15.9], "to": [32, 32, 15.9], "faces": {"north": {"uv": [0, 0, 16, 16], "texture": "#a"}}}]})
    for f in TURN: v[f"facing={f},{key}"] = turned("lf_" + n, f)


def murals():
    """Flat pictures at a child's height, as in the author's photographs, but none of theirs: twenty of them."""
    K = (30, 24, 26)
    sun = lambda d, x, y, s, up=1: [d.polygon([(x + math.cos(a) * s * (1.5 if q % 2 else 1.05), y + math.sin(a) * s * (1.5 if q % 2 else 1.05)) for q in range(24) for a in (q * math.pi / 12,)], fill=(250, 190, 50)), d.ellipse((x - s, y - s, x + s, y + s), fill=(252, 216, 80)),
                                    d.ellipse((x - s * .4, y - s * .35, x - s * .22, y - s * .05), fill=K), d.ellipse((x + s * .22, y - s * .35, x + s * .4, y - s * .05), fill=K), d.arc((x - s * .6, y - s * .5, x + s * .6, y + s * .62), 15, 165, fill=K, width=int(s * .1))]
    def kid(d, x, y, s, c, hat=None):                                                   # a child as children draw them: no face but the smile
        d.ellipse((x - s * .32, y - s, x + s * .32, y - s * .36), fill=(246, 206, 164)); d.polygon((x - s * .2, y - s * .36, x + s * .2, y - s * .36, x + s * .42, y + s * .45, x - s * .42, y + s * .45), fill=c)
        for q in (-1, 1): d.line((x + q * s * .2, y - s * .2, x + q * s * .62, y - s * .5), fill=c, width=int(s * .14)); d.line((x + q * s * .16, y + s * .45, x + q * s * .18, y + s), fill=(60, 60, 90), width=int(s * .14))
        d.arc((x - s * .2, y - s * .85, x + s * .2, y - s * .46), 10, 170, fill=K, width=max(2, int(s * .05)))
        if hat: d.polygon((x - s * .24, y - s * .9, x + s * .24, y - s * .9, x, y - s * 1.5), fill=hat)
    C = COL
    def m0(d, W): sun(d, W * .5, W * .36, W * .2); [kid(d, W * x, W * .78, W * .14, C[c]) for x, c in ((.2, "red"), (.5, "blue"), (.8, "green"))]
    def m1(d, W): [balloon(d, W * x, W * y, W * .1, C[c]) for x, y, c in ((.25, .3, "red"), (.5, .2, "yellow"), (.75, .34, "blue"), (.4, .55, "green"), (.66, .6, "pink"))]
    def m2(d, W): d.rectangle((W * .2, W * .5, W * .8, W * .86), fill=C["pink"]); d.rectangle((W * .3, W * .28, W * .7, W * .5), fill=C["cream"]); [(d.rectangle((W * x, W * .14, W * x + W * .02, W * .28), fill=C["blue"]), d.ellipse((W * x - 6, W * .07, W * x + W * .035, W * .14), fill=C["yellow"])) for x in (.36, .46, .56, .64)]; d.arc((W * .35, W * .54, W * .65, W * .78), 10, 170, fill=K, width=14)
    def m3(d, W): [kid(d, W * (.12 + .19 * q), W * .62, W * .17, C[BALL[q % 4]], C[BALL[(q + 1) % 4]]) for q in range(5)]
    def m4(d, W):
        for q, c in enumerate(("red", "orange", "yellow", "green", "blue", "purple")): d.arc((W * (.08 + q * .05), W * (.25 + q * .05), W * (.92 - q * .05), W * (1.2 - q * .05)), 180, 360, fill=C[c], width=int(W * .05))
        sun(d, W * .5, W * .72, W * .1)
    def m5(d, W): d.ellipse((W * .2, W * .3, W * .8, W * .9), fill=(250, 214, 70)); [d.ellipse((W * x, W * .45, W * x + W * .07, W * .57), fill=K) for x in (.36, .57)]; d.chord((W * .32, W * .5, W * .68, W * .82), 0, 180, fill=K); d.polygon((W * .34, W * .33, W * .66, W * .33, W * .5, W * .04), fill=C["red"])
    def m6(d, W): d.rectangle((W * .1, W * .45, W * .8, W * .8), fill=C["blue"]); [d.ellipse((W * x, W * .74, W * x + W * .16, W * .9), fill=K) for x in (.2, .55)]; d.rectangle((W * .8, W * .56, W * .92, W * .8), fill=C["blue"]); [d.rectangle((W * (.15 + q * .16), W * .5, W * (.27 + q * .16), W * .64), fill=C["cream"]) for q in range(4)]; [d.arc((W * (.17 + q * .16), W * .5, W * (.25 + q * .16), W * .62), 10, 170, fill=K, width=8) for q in range(4)]
    def m7(d, W): [d.polygon((W * (.02 + q * .16), W * .2, W * (.16 + q * .16), W * .2, W * (.09 + q * .16), W * .44), fill=C[BALL[q % 4]]) for q in range(6)]; [kid(d, W * x, W * .75, W * .16, C["orange"]) for x in (.3, .7)]
    def m8(d, W): [d.ellipse((W * (x - .13), W * (y - .13), W * (x + .13), W * (y + .13)), fill=C[c]) for x, y, c in ((.5, .3, "yellow"), (.32, .5, "red"), (.68, .5, "red"), (.4, .7, "red"), (.6, .7, "red"))]; d.ellipse((W * .4, W * .42, W * .6, W * .62), fill=C["yellow"]); d.line((W * .5, W * .76, W * .5, W * .99), fill=C["green"], width=22)
    def m9(d, W): d.polygon((W * .1, W * .9, W * .5, W * .2, W * .9, W * .9), fill=C["red"]); [d.polygon((W * (.5 + x * .1), W * .2 , W * (.5 + x * .8), W * .9, W * (.5 + x * .8 + .13), W * .9), fill=C["cream"]) for x in (-.4, -.1, .2)]; d.rectangle((W * .44, W * .66, W * .56, W * .9), fill=K); d.polygon((W * .5, W * .08, W * .5, W * .2, W * .64, W * .14), fill=C["blue"])
    def m10(d, W): [d.ellipse((W * x, W * y, W * x + W * .1, W * y + W * .1), fill=C[BALL[(int(x * 50) + int(y * 30)) % 4]]) for y in (.55, .64, .73, .82) for x in np.arange(.06 + (.05 if y in (.64, .82) else 0), .86, .1)]; kid(d, W * .5, W * .56, W * .2, C["blue"])
    def m11(d, W): d.ellipse((W * .25, W * .4, W * .75, W * .85), fill=(150, 100, 60)); d.ellipse((W * .3, W * .14, W * .7, W * .54), fill=(170, 116, 70)); [d.ellipse((W * x, W * .1, W * x + W * .16, W * .26), fill=(150, 100, 60)) for x in (.24, .6)]; [d.ellipse((W * x, W * .27, W * x + W * .05, W * .33), fill=K) for x in (.4, .55)]; d.arc((W * .38, W * .28, W * .62, W * .48), 10, 170, fill=K, width=12)
    def m12(d, W): d.rectangle((W * .05, W * .5, W * .95, W * .58), fill=C["red"]); [d.rectangle((W * x, W * .58, W * x + W * .04, W * .9), fill=C["wood"]) for x in (.12, .84)]; [kid(d, W * (.14 + q * .24), W * .42, W * .13, C[BALL[q]], C["yellow"]) for q in range(4)]; d.rectangle((W * .42, W * .4, W * .58, W * .5), fill=C["pink"])
    def m13(d, W): [d.arc((W * (.1 + .07 * q), W * (.1 + .07 * q), W * (.9 - .07 * q), W * (.9 - .07 * q)), q * 40, q * 40 + 300, fill=C[BALL[q % 4]], width=30) for q in range(5)]
    def m14(d, W): kid(d, W * .5, W * .6, W * .3, C["yellow"], C["red"]); [balloon(d, W * x, W * .22, W * .09, C["red"]) for x in (.16, .84)]
    def m15(d, W): [(d.rectangle((W * x, W * y, W * (x + s), W * .9), fill=C[c]), d.rectangle((W * (x + s * .42), W * y, W * (x + s * .58), W * .9), fill=C["yellow"]), d.ellipse((W * (x + s * .2), W * (y - .1), W * (x + s * .5), W * y), outline=C["yellow"], width=12), d.ellipse((W * (x + s * .5), W * (y - .1), W * (x + s * .8), W * y), outline=C["yellow"], width=12)) for x, y, s, c in ((.06, .5, .32, "red"), (.42, .36, .26, "blue"), (.72, .62, .22, "green"))]
    def m16(d, W): d.rectangle((0, W * .72, W, W), fill=(96, 170, 84)); d.polygon((W * .3, W * .5, W * .7, W * .5, W * .5, W * .26), fill=C["red"]); d.rectangle((W * .33, W * .5, W * .67, W * .78), fill=C["cream"]); d.rectangle((W * .45, W * .6, W * .55, W * .78), fill=C["blue"]); sun(d, W * .84, W * .17, W * .08); [kid(d, W * x, W * .76, W * .1, C[c]) for x, c in ((.15, "blue"), (.82, "red"))]
    def m17(d, W): [kid(d, W * (.5 + .34 * math.cos(q * 1.047)), W * (.52 + .3 * math.sin(q * 1.047)), W * .12, C["yellow"]) for q in range(6)]; kid(d, W * .5, W * .52, W * .14, C["blue"])   # five yellow ones and one more, round one that is blue
    def m18(d, W): d.rectangle((W * .3, W * .1, W * .7, W * .95), fill=C["orange"]); d.rectangle((W * .35, W * .15, W * .65, W * .95), fill=K); d.ellipse((W * .44, W * .3, W * .56, W * .42), fill=(250, 214, 70))
    def m19(d, W): d.ellipse((W * .08, W * .25, W * .92, W * .8), fill=(110, 190, 226)); [d.ellipse((W * x, W * y, W * x + W * .16, W * y + W * .1), fill=C[c]) for x, y, c in ((.2, .42, "orange"), (.5, .34, "red"), (.6, .6, "yellow"), (.3, .62, "pink"))]
    v = {}
    for k, fn in enumerate((m0, m1, m2, m3, m4, m5, m6, m7, m8, m9, m10, m11, m12, m13, m14, m15, m16, m17, m18, m19)):
        im = Image.new("RGBA", (576, 576), (0, 0, 0, 0))
        fn(ImageDraw.Draw(im), 576)
        a = np.asarray(im.resize((96, 96), Image.LANCZOS), float).copy()
        a[..., :3] += ((RN.random((96, 96)) - .5) * 10)[..., None]
        a[..., 3] = np.where((a[..., 3] > 120) & (np.kron(RN.random((48, 48)), np.ones((2, 2))) > .012), 255, 0)
        for e in range(3):
            t = f"mural_{k}" + (f"_w{e}" if e else "")
            b = worn(a, e)
            if e == 2: b[..., 3] = np.where(np.kron(RN.random((24, 24)), np.ones((4, 4))) > .08, b[..., 3], 0)
            save(b, t)
            spread(t, v, f"pic={k},wear={e}")
    w(R + "blockstates/lf_mural.json", {"variants": v})
    item("lf_mural", "lf_mural_0")
    S.MADE["lf_mural"] = "Party Mural"


# ------------------------------------------------------------------------------------------------ objects
def textures():
    for n, c in COL.items(): save(H.grain(c, 6) if n in ("wood", "dark") else flat(c, 32, 5), n)
    draw("icing", COL["cream"], lambda d, W, H_: [d.ellipse((W * q / 6 - 20, H_ * .55, W * q / 6 + 24, H_ * .95), fill=COL["pink"]) for q in range(7)])
    draw("sponge_red", (226, 196, 150), lambda d, W, H_: [d.rectangle((0, H_ * .35, W, H_ * .62), fill=(118, 14, 16)), [d.rectangle((W * x, H_ * .6, W * x + W * .05, H_ * (.7 + x * .25)), fill=(118, 14, 16)) for x in (.1, .4, .66, .84)]])
    draw("apron", (226, 222, 210), lambda d, W, H_: [d.polygon([(W * x, H_ * y) for x, y in ((.2, .25), (.5, .2), (.62, .45), (.55, .8), (.3, .9), (.36, .55))], fill=(118, 18, 18)), d.ellipse((W * .7, H_ * .6, W * .86, H_ * .74), fill=(136, 26, 22))])
    draw("bunting", (0, 0, 0, 0), lambda d, W, H_: [[d.polygon((W * k / 8, H_ * .1, W * (k + 1) / 8, H_ * .1, W * (k + .5) / 8, H_ * .75), fill=COL[BALL[k % 4]] + (255,)) for k in range(8)], d.line((0, H_ * .1, W, H_ * .1), fill=(240, 240, 236, 255), width=5)], size=(128, 32))
    f = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 90)
    def happy(t):
        def fn(d, W, H_):
            for k, ch in enumerate(t):
                x = W * (k + .5) / len(t)
                d.rectangle((x - W * .46 / len(t), H_ * .12, x + W * .46 / len(t), H_ * .9), fill=COL[["red", "blue", "green", "purple"][k % 4]] + (255,)); d.text((x, H_ * .5), ch, font=f, fill=(250, 244, 226), anchor="mm")
            d.line((0, H_ * .1, W, H_ * .1), fill=(240, 240, 236, 255), width=6)
        return fn
    draw("happy", (0, 0, 0, 0), happy("HAPPY BIRTHDAY"), size=(256, 48))
    draw("odd", (0, 0, 0, 0), happy("APHPY RTHBIDY="), size=(256, 48))
    draw("exit", (30, 120, 60), lambda d, W, H_: d.text((W * .5, H_ * .5), "EXIT", font=f, fill=(240, 250, 240), anchor="mm"), size=(64, 32))
    def notice(bg, ink, head, *rows, face=False):
        def fn(d, W, H_):
            d.rectangle((6, 6, W - 6, H_ - 6), outline=ink, width=8)
            d.text((W * .5, H_ * .17), head, font=f.font_variant(size=int(H_ * .15)), fill=ink, anchor="mm")
            for k, t in enumerate(rows): d.text((W * .5, H_ * (.36 + k * .12)), t, font=f.font_variant(size=int(H_ * .085)), fill=ink, anchor="mm")
            if face: balloon(d, W * .5, H_ * .7, W * .14, COL["red"])
        return fn
    draw("poster_a", (244, 214, 90), notice(COL["yellow"], (150, 24, 30), "PARTY!", "WHEN: TODAY", "WHERE: HERE", face=True), size=(64, 64))
    draw("poster_b", (240, 236, 220), notice(COL["white"], (30, 60, 130), "MISSING", "one guest", "last seen having fun", "", "REWARD:", "CAKE"), size=(64, 64))
    draw("poster_c", (120, 190, 226), notice(COL["blue"], (30, 30, 40), "HATS", "are not", "optional", "", "", "= )"), size=(64, 64))
    draw("schedule", (238, 232, 212), notice(COL["cream"], (40, 40, 60), "TODAY", "1:00  PARTY", "2:00  PARTY", "3:00  CAKE", "4:00  PARTY", "5:00  YOU"), size=(64, 64))
    for side, tx in (("l", .1), ("r", .9)):
        draw("exit_" + side, (30, 120, 60), lambda d, W, H_, tx=tx: [d.text((W * (.58 if tx < .5 else .42), H_ * .5), "EXIT", font=f.font_variant(size=72), fill=(240, 250, 240), anchor="mm"), d.polygon([(W * (tx - .07 if tx < .5 else tx + .07), H_ * .5), (W * (tx + .05 if tx < .5 else tx - .05), H_ * .25), (W * (tx + .05 if tx < .5 else tx - .05), H_ * .75)], fill=(240, 250, 240))], size=(64, 32))
    draw("crack", (0, 0, 0, 0), lambda d, W, H_: [d.line([(W * x, H_ * y) for x, y in pts], fill=(24, 20, 18, 255), width=wd, joint="curve") for pts, wd in ((((.02, .4), (.2, .48), (.34, .4), (.5, .54), (.68, .46), (.98, .6)), 20), (((.34, .4), (.4, .2), (.52, .04)), 12), (((.5, .54), (.46, .74), (.6, .97)), 13), (((.68, .46), (.8, .28), (.95, .22)), 9))])
    draw("spots", (240, 236, 226), lambda d, W, H_: [d.ellipse((W * (x / 4 + (y % 2) / 8) - 26, H_ * (y / 4 + .1) - 26, W * (x / 4 + (y % 2) / 8) + 26, H_ * (y / 4 + .1) + 26), fill=COL[BALL[(x + y) % 4]]) for x in range(5) for y in range(4)])
    draw("bprint", (240, 238, 232), lambda d, W, H_: [balloon(d, W * x, H_ * y, W * .1, COL[c]) for x, y, c in ((.2, .2, "red"), (.6, .14, "blue"), (.85, .5, "yellow"), (.4, .55, "green"), (.12, .75, "purple"), (.68, .8, "orange"))])
    draw("awning", (150, 26, 30), lambda d, W, H_: [d.rectangle((W * q / 4, 0, W * (q + .5) / 4, H_), fill=(24, 22, 24)) for q in range(4)])
    K = (14, 13, 15, 255)
    def player(kind):                                                                    # somebody playing, all in black, drawn from the outline: nobody in particular
        def fn(d, W, H_):
            P = lambda x, y: (W * x, H_ * y)
            def limb(*q, t=.05): d.line([P(*k) for k in q], fill=K, width=int(W * t), joint="curve"); [d.ellipse((W * (x - t / 2), H_ * (y - t / 2), W * (x + t / 2), H_ * (y + t / 2)), fill=K) for x, y in q]
            def head(x, y, brim=True):
                d.ellipse((W * (x - .055), H_ * (y - .065), W * (x + .055), H_ * (y + .065)), fill=K)
                if brim: d.rectangle((W * (x - .1), H_ * (y - .055), W * (x + .1), H_ * (y - .035)), fill=K); d.rectangle((W * (x - .055), H_ * (y - .115), W * (x + .055), H_ * (y - .04)), fill=K)
            if kind == "bass":
                head(.36, .17); d.polygon([P(.3, .24), P(.45, .25), P(.47, .56), P(.29, .56)], fill=K); limb((.33, .54), (.28, .76), (.3, .97), t=.075); limb((.43, .54), (.47, .76), (.43, .97), t=.075)
                d.ellipse((W * .5, H_ * .42, W * .74, H_ * .66), fill=K); d.ellipse((W * .46, H_ * .58, W * .79, H_ * .92), fill=K); limb((.62, .5), (.6, .06), t=.04); limb((.6, .06), (.65, .1), t=.05); limb((.62, .9), (.62, .99), t=.02)
                limb((.42, .28), (.52, .36), (.6, .2)); limb((.36, .3), (.44, .5), (.58, .56))
            if kind == "horn":
                head(.4, .24); d.polygon([P(.3, .3), P(.46, .3), P(.42, .62), P(.28, .6)], fill=K); limb((.31, .58), (.24, .78), (.28, .97), t=.075); limb((.39, .58), (.46, .76), (.42, .97), t=.075)
                limb((.46, .24), (.78, .1), t=.028); d.polygon([P(.74, .14), P(.72, .09), (W * .92, H_ * -.0), P(.96, .14)], fill=K); limb((.43, .33), (.56, .36), (.6, .2)); limb((.36, .33), (.52, .42), (.66, .18)); d.ellipse((W * .54, H_ * .15, W * .68, H_ * .26), outline=K, width=int(W * .02))
            if kind == "drums":
                head(.5, .2, False); d.polygon([P(.4, .27), P(.6, .27), P(.58, .6), P(.42, .6)], fill=K); d.ellipse((W * .32, H_ * .56, W * .68, H_ * .96), fill=K); d.rectangle((W * .12, H_ * .54, W * .3, H_ * .74), fill=K); d.rectangle((W * .7, H_ * .5, W * .88, H_ * .7), fill=K)
                limb((.16, .74), (.12, .97), t=.02); limb((.84, .7), (.88, .97), t=.02); limb((.08, .4), (.3, .36), t=.022); limb((.19, .38), (.19, .97), t=.016); limb((.72, .3), (.94, .34), t=.022); limb((.83, .32), (.84, .6), t=.016)
                limb((.42, .3), (.28, .4), (.2, .22), t=.045); limb((.58, .3), (.74, .38), (.7, .12), t=.045); limb((.2, .22), (.12, .3), t=.014); limb((.7, .12), (.82, .06), t=.014)
            if kind == "singer":
                head(.46, .2, False); d.polygon([P(.38, .27), P(.55, .27), P(.52, .52), P(.66, .84), P(.28, .84), P(.41, .52)], fill=K); limb((.4, .82), (.4, .97), t=.05); limb((.54, .82), (.55, .97), t=.05)
                limb((.52, .3), (.62, .38), (.6, .24), t=.045); limb((.4, .3), (.24, .26), (.16, .1), t=.045); limb((.6, .22), (.62, .97), t=.018); d.ellipse((W * .565, H_ * .165, W * .635, H_ * .245), fill=K); limb((.54, .97), (.7, .97), t=.02)
            for x, y in ((.1, .3), (.9, .3)) if kind in ("bass", "singer") else ((.12, .12), (.86, .42)):
                d.ellipse((W * (x - .035), H_ * (y + .05), W * (x + .025), H_ * (y + .095)), fill=K); d.line((W * (x + .02), H_ * (y + .07), W * (x + .02), H_ * (y - .05)), fill=K, width=int(W * .012)); d.line((W * (x + .02), H_ * (y - .05), W * (x + .06), H_ * y), fill=K, width=int(W * .016))
        return fn
    for q in ("bass", "horn", "drums", "singer"): draw("sil_" + q, (0, 0, 0, 0), player(q), size=(64, 64))
    draw("cloud", (0, 0, 0, 0), lambda d, W, H_: [d.ellipse((W * x, H_ * y, W * (x + a), H_ * (y + b)), fill=(236, 240, 242, 255)) for x, y, a, b in ((.05, .4, .35, .5), (.25, .12, .4, .7), (.5, .25, .32, .6), (.65, .45, .3, .42), (.2, .5, .6, .42))], size=(64, 32))
    draw("mat", (0, 0, 0, 0), lambda d, W, H_: [d.ellipse((W * q, H_ * q, W * (1 - q), H_ * (1 - q)), fill=COL[c] + (255,)) for q, c in ((.02, "blue"), (.1, "purple"), (.22, "yellow"), (.34, "red"), (.42, "white"))] + [d.ellipse((W * (.5 + .34 * math.cos(k * 1.047)) - 9, H_ * (.5 + .34 * math.sin(k * 1.047)) - 9, W * (.5 + .34 * math.cos(k * 1.047)) + 9, H_ * (.5 + .34 * math.sin(k * 1.047)) + 9), fill=(250, 250, 240, 255)) for k in range(6)], size=(64, 64))
    draw("burst", (0, 0, 0, 0), lambda d, W, H_: [d.polygon([(W * x, H_ * y) for x, y in ((.2, .3), (.4, .42), (.62, .2), (.6, .44), (.86, .5), (.6, .58), (.66, .8), (.46, .62), (.26, .74), (.34, .54))], fill=COL["red"] + (255,)), d.line((W * .46, H_ * .6, W * .3, H_ * .95), fill=(230, 226, 214, 255), width=6)])
    draw("confetti", (0, 0, 0, 0), lambda d, W, H_: [d.rectangle((x * W, y * H_, x * W + 14, y * H_ + 9), fill=COL[BALL[k % 4]] + (255,)) for k, (x, y) in enumerate(RN.random((46, 2)) * .92)])
    draw("spill", (0, 0, 0, 0), lambda d, W, H_: [d.ellipse((W * x, H_ * y, W * (x + s), H_ * (y + s * .8)), fill=(196, 60, 90, 255)) for x, y, s in ((.2, .25, .45), (.45, .4, .4), (.12, .55, .2), (.7, .2, .13))])
    draw("smear", (0, 0, 0, 0), lambda d, W, H_: [d.polygon([(W * x, H_ * y) for x, y in ((.1, .4), (.35, .28), (.9, .36), (.97, .44), (.6, .5), (.4, .66), (.15, .6))], fill=(92, 12, 12, 255)), [d.ellipse((W * x, H_ * y, W * x + 14, H_ * y + 12), fill=(92, 12, 12, 255)) for x, y in ((.7, .6), (.8, .22), (.3, .8))]])
    draw("hand", (0, 0, 0, 0), lambda d, W, H_: [d.ellipse((W * .3, H_ * .42, W * .68, H_ * .8), fill=(92, 12, 12, 255)), [d.line((W * (.36 + q * .09), H_ * .5, W * (.3 + q * .12), H_ * .16), fill=(92, 12, 12, 255), width=int(W * .07)) for q in range(4)], d.line((W * .62, H_ * .62, W * .82, H_ * .46), fill=(92, 12, 12, 255), width=int(W * .08))])
    draw("crumb_cake", (0, 0, 0, 0), lambda d, W, H_: [d.ellipse((W * .2, H_ * .3, W * .8, H_ * .75), fill=(222, 180, 130, 255)), d.ellipse((W * .3, H_ * .4, W * .6, H_ * .66), fill=(236, 116, 168, 255)), [d.ellipse((W * x, H_ * y, W * x + 16, H_ * y + 12), fill=(222, 180, 130, 255)) for x, y in ((.1, .2), (.85, .3), (.7, .8), (.15, .8))]])
    draw("pizza", (0, 0, 0, 0), lambda d, W, H_: [d.ellipse((4, 4, W - 4, H_ - 4), fill=(196, 132, 62, 255)), d.ellipse((W * .08, H_ * .08, W * .92, H_ * .92), fill=(238, 190, 80, 255)), [d.ellipse((W * x, H_ * y, W * x + W * .15, H_ * y + H_ * .15), fill=(180, 44, 34, 255)) for x, y in ((.2, .3), (.5, .16), (.64, .5), (.36, .62), (.42, .4))]])
    draw("net", (0, 0, 0, 0), lambda d, W, H_: [[d.line((q * W / 4 - W, 0, q * W / 4, H_), fill=(228, 224, 210, 255), width=11), d.line((q * W / 4, 0, q * W / 4 - W, H_), fill=(228, 224, 210, 255), width=11)] for q in range(9)])
    draw("game", (18, 16, 34), lambda d, W, H_: [d.ellipse((W * .36, H_ * .3, W * .64, H_ * .58), fill=(250, 214, 60)), [d.rectangle((W * x, H_ * .8, W * x + W * .1, H_ * .86), fill=(90, 220, 255)) for x in (.1, .3, .5, .7)], [d.ellipse((W * x, H_ * y, W * x + 8, H_ * y + 8), fill=(255, 255, 255)) for x, y in ((.1, .2), (.8, .15), (.7, .4), (.2, .6))]])
    draw("ticket", (150, 24, 30), lambda d, W, H_: [d.rectangle((W * .1, H_ * .1, W * .9, H_ * .9), outline=(226, 186, 84), width=10), d.text((W * .5, H_ * .5), "TICKETS", font=f.font_variant(size=52), fill=(250, 230, 170), anchor="mm")], size=(64, 32))
    draw("sheet_music", (244, 240, 226), lambda d, W, H_: [[d.line((W * .08, H_ * y + q * 8, W * .92, H_ * y + q * 8), fill=(60, 60, 60), width=2) for q in range(5)] for y in (.15, .4, .65)])
    draw("drink", (214, 60, 90), lambda d, W, H_: [d.ellipse((W * x, H_ * y, W * x + 20, H_ * y + 20), fill=(240, 120, 140)) for x, y in ((.2, .3), (.6, .5), (.4, .7))])


def bal(x, y, z, c, s=1.0, floor=0.0, string=True):
    out = cyl(x, z, 2.2 * s, y - .6 * s, y, c) + cyl(x, z, 3.4 * s, y, y + 2 * s, c) + cyl(x, z, 4.1 * s, y + 2 * s, y + 6.4 * s, c) + cyl(x, z, 3.2 * s, y + 6.4 * s, y + 8 * s, c) + cyl(x, z, 1.7 * s, y + 8 * s, y + 8.8 * s, c)
    return out + ([el(x - .12, floor, z - .12, x + .12, y, z + .12, "white")] if string else [])


def legs(x0, z0, x1, z1, y, m, s=1.4): return [el(x, 0, z, x + s, y, z + s, m) for x in (x0, x1 - s) for z in (z0, z1 - s)]


def cake(x, z, y, stained=False, lit=True, s=1.0):
    k = "sponge_red" if stained else "icing"
    e = cyl(x, z, 5.4 * s, y, y + 4 * s, k) + cyl(x, z, 5.6 * s, y + 3.9 * s, y + 4.5 * s, "cream" if not stained else "blood")
    for q in range(5):
        a, b = x + 3.4 * s * math.cos(q * 1.257), z + 3.4 * s * math.sin(q * 1.257)
        e += [el(a - .25, y + 4.5 * s, b - .25, a + .25, y + 6.6 * s, b + .25, BALL[q % 4])] + ([el(a - .2, y + 6.6 * s, b - .2, a + .2, y + 7.5 * s, b + .2, "yellow", glow=15)] if lit else [])
    return e


def props():
    def cloth(c, x1=32): return [el(0, 11.4, 0, x1, 12.4, 16, c), el(0, 5, 0, x1, 11.4, .5, c), el(0, 5, 15.5, x1, 11.4, 16, c), el(0, 5, .5, .5, 11.4, 15.5, c), el(x1 - .5, 5, .5, x1, 11.4, 15.5, c)] + legs(1.4, 1.4, x1 - 1.4, 14.6, 11.4, "wood")
    def plate(x, z, c="white"): return cyl(x, z, 2.3, 12.4, 12.9, c, 6)
    def cup(x, z, c): return [el(x - .8, 12.4, z - .8, x + .8, 14.8, z + .8, c)]
    def hat(x, z, c, y=12.4): return [el(x - 1.6 + q * .4, y + q * 1.2, z - 1.6 + q * .4, x + 1.6 - q * .4, y + q * 1.2 + 1.2, z + 1.6 - q * .4, c if q % 2 else "yellow") for q in range(4)]
    laid = lambda c: [e for x in (4, 12, 20, 28) for z in (3.4, 12.6) for e in plate(x, z)] + [e for x in (7.6, 23.6) for z in (4, 12) for e in cup(x, z, c)] + hat(16, 8, c)
    for c, t in (("red", "Red"), ("blue", "Blue"), ("orange", "Orange"), ("green", "Green"), ("white", "White"), ("spots", "Spotted"), ("bprint", "Balloon Print")):
        prop(f"table_{c}", f"Party Table, {t}", cloth(c) + laid("blue" if c in ("red", "orange") else "red"), group="table")
    prop("table_cake", "Party Table with a Cake", cloth("blue") + cake(16, 8, 12.4) + plate(5, 4) + plate(27, 12) + plate(5, 12) + plate(27, 4), light=9, group="cake")
    prop("table_cake_cut", "Party Table with a Cake, Eaten", cloth("orange") + cake(16, 8, 12.4, lit=False)[:8] + plate(5, 4) + plate(27, 12) + hat(8, 11, "red"), group="cake")
    prop("table_stained", "Party Table with a Stained Cake", cloth("white") + cake(16, 8, 12.4, True) + plate(5, 4) + plate(27, 12) + [el(20, 12.41, 4, 26, 12.5, 9, "blood")], light=9, group="stained")
    prop("table_food", "Party Table with Food", cloth("green") + [el(3, 12.4, 3, 12, 12.7, 13, "white"), el(3.4, 12.71, 3.4, 11.6, 12.8, 12.6, "yellow", up="pizza"), el(19, 12.4, 4, 25, 15.6, 12, "white"), el(19.6, 15.2, 4.6, 24.4, 15.7, 11.4, "drink")] + cup(28, 5, "red") + cup(29, 9, "red") + cup(27.6, 12, "blue") + plate(15.4, 12), group="food")
    prop("table_bare", "Bare Party Table", [el(0, 11.4, 0, 32, 12.4, 16, "wood")] + legs(1.4, 1.4, 30.6, 14.6, 11.4, "steel"), group="table")
    prop("table_tipped", "Overturned Party Table", [el(0, 0, 6, 32, 16, 7, "orange")] + [el(x, y, 7, x + 1.4, y + 1.4, 16, "wood") for x in (1.4, 29) for y in (1, 13)], group="mess")
    prop("table_round", "Small Party Table", cyl(8, 8, 7.8, 11.4, 12.4, "red") + cyl(8, 8, 7.4, 6, 11.4, "red") + [el(7, 0, 7, 9, 6, 9, "steel")] + cake(8, 8, 12.4, s=.8), light=8, group="cake")
    prop("table_round_bare", "Small Bare Table", cyl(8, 8, 7.8, 11.4, 12.4, "yellow") + [el(7, 0, 7, 9, 11.4, 9, "steel")] + cyl(8, 8, 4, 0, 1, "steel"), group="table")
    for c, t in (("red", "Red"), ("blue", "Blue"), ("yellow", "Yellow"), ("green", "Green"), ("wood", "Wooden")):
        m = "wood" if c == "wood" else "steel"
        prop(f"chair_{c}", f"{t} Party Chair", legs(2.4, 2.4, 13.6, 13.6, 7.2, m, 1.2) + [el(2.2, 7.2, 2.2, 13.8, 8.4, 13.8, c), el(2.2, 8.4, 12.8, 3.4, 18, 13.8, m), el(12.6, 8.4, 12.8, 13.8, 18, 13.8, m), el(3.2, 12, 12.9, 12.8, 18.4, 13.7, c)], group="chair")
    prop("chair_down", "Fallen Party Chair", [el(2.2, 2.2, 6, 13.8, 13.8, 7.2, "red"), el(2.2, 2.2, 7.2, 3.4, 3.4, 14, "steel"), el(12.6, 2.2, 7.2, 13.8, 3.4, 14, "steel"), el(2.2, 12.6, 7.2, 3.4, 13.8, 14, "steel"), el(12.6, 12.6, 7.2, 13.8, 13.8, 14, "steel"), el(3.2, 0, 0, 12.8, 1.6, 6.4, "red")], group="mess")
    prop("stool", "Little Stool", cyl(8, 8, 5, 6, 7.4, "yellow") + legs(4, 4, 12, 12, 6, "steel", 1), group="chair")
    prop("picnic", "Indoor Picnic Table", [el(0, 11, 9, 32, 12.2, 23, "bprint"), el(0, 6.6, 1, 32, 7.8, 6, "orange"), el(0, 6.6, 26, 32, 7.8, 31, "orange")] + [el(x, 0, 8, x + 1.6, 11, 9.6, "steel") for x in (3, 27.4)] + [el(x, 0, 22.4, x + 1.6, 11, 24, "steel") for x in (3, 27.4)] + [el(x, 5.4, 2, x + 1.6, 6.6, 30, "steel") for x in (3, 27.4)] + [e for x in (7, 25) for z in (12, 20) for e in cyl(x, z, 2.2, 12.2, 12.7, "white", 6)], group="table")
    prop("bench", "Party Bench", [el(0, 7, 2, 32, 8.4, 12, "wood")] + legs(1.6, 2.6, 30.4, 11.4, 7, "steel"), group="chair")
    # ---- balloons, streamers, things hung up
    prop("balloons_a", "Party Balloons", bal(5, 18, 6, "red") + bal(11, 21, 9, "blue") + bal(7, 25, 12, "yellow") + [el(6, 0, 7, 10, 2, 11, "gold")], solid=False, group="balloons")
    prop("balloons_b", "Party Balloons, Orange", bal(5, 20, 7, "orange") + bal(11, 17, 6, "pink") + bal(9, 26, 11, "green") + [el(6, 0, 7, 10, 2, 11, "gold")], solid=False, group="balloons")
    for c in ("red", "blue", "yellow"): prop(f"balloon_{c}", f"One {c.title()} Balloon", bal(8, 19, 8, c, 1.2), solid=False, group="balloons")
    prop("balloon_floor", "Balloon on the Floor", bal(8, .8, 8, "green", 1.1, string=False), solid=False, group="balloons")
    prop("balloon_black", "Black Balloon", bal(8, 19, 8, "black", 1.2), solid=False, group="balloons")
    prop("balloons_up", "Balloons Against the Ceiling", move(bal(5, 0, 5, "red", string=False) + bal(12, 0, 10, "yellow", string=False) + bal(4, 0, 12, "blue", string=False), dy=7), solid=False, group="up")
    arch = []
    for q in range(17):
        a = math.pi * q / 16
        x, y = 24 + 19.5 * math.cos(a), (14 + 29 * math.sin(a)) if 0 < q < 16 else 14
        arch += [e for e in cyl(x, 8, 4.6, y, y + 7.6, ["red", "orange", "yellow", "blue"][q % 4], 6)]
    for x in (4.5, 43.5): arch += cyl(x, 8, 4.4, 0, 7, "blue", 6) + cyl(x, 8, 4.6, 7, 14, "red", 6)
    prop("arch", "Balloon Arch", [dict(e, face=dict(e["face"], hit=True)) for e in arch], solid=False, group="arch")
    prop("bunting", "Bunting", [el(0, 6, 15.4, 32, 14, 15.5, "bunting", only="north")], solid=False, group="wall")
    prop("happy", "Happy Birthday Banner", [el(0, 3, 15.4, 48, 13, 15.5, "white", only="north", north="happy")], solid=False, group="wall")
    prop("odd", "Banner, Put Up Wrong", [el(0, 3, 15.4, 48, 13, 15.5, "white", only="north", north="odd")], solid=False, group="wall")
    prop("streamers", "Paper Streamers", [el(7.7 + math.sin(q * .9) * 2.4, 15 - q * 1.5, 7.4, 8.4 + math.sin(q * .9) * 2.4, 16.6 - q * 1.5, 8.6, c) for q in range(10) for c in ("red",)] + [el(3.6 + math.cos(q) * 1.6, 15 - q * 1.5, 11, 4.2 + math.cos(q) * 1.6, 16 - q * 1.5, 12.2, "yellow") for q in range(8)] + [el(12 + math.cos(q) * 1.4, 15 - q * 1.5, 4, 12.6 + math.cos(q) * 1.4, 16 - q * 1.5, 5.2, "blue") for q in range(9)], solid=False, group="up")
    prop("pinata", "Pinata", [el(7.8, 12, 7.8, 8.2, 16, 8.2, "white"), el(3, 5, 5, 12, 10, 11, "pink"), el(1.4, 8, 6, 5, 12, 10, "yellow")] + [el(x, 1, z, x + 1.8, 5, z + 1.8, "blue") for x in (3.4, 9.8) for z in (5.2, 9)] + [el(12, 7, 7.4, 14, 11, 8.6, "green")], solid=False, group="up")
    prop("string_lights", "String of Lights", [el(0, 13, 7.8, 16, 13.4, 8.2, "black")] + [el(x, 11, 7.3, x + 1.4, 13, 8.7, c, glow=14) for x, c in ((1, "red"), (5, "yellow"), (9, "green"), (13, "blue"))], solid=False, light=7, group="up")
    prop("disco", "Mirror Ball", [el(7.7, 11, 7.7, 8.3, 16, 8.3, "black")] + cyl(8, 8, 2.6, 2, 3.4, "steel") + cyl(8, 8, 4.4, 3.4, 8.8, "white") + cyl(8, 8, 2.8, 8.8, 10.6, "steel"), solid=False, light=6, group="up")
    prop("exit_sign", "Exit Sign", [el(1.6, 4, 14, 14.4, 11, 16, "green", north="exit", glow=13)], solid=False, light=6, group="sign")
    # ---- presents, food
    def gift(x, z, s, a, b): return [el(x, 0, z, x + s, s * .8, z + s, a), el(x + s * .42, -.0, z - .06, x + s * .58, s * .8 + .06, z + s + .06, b), el(x - .06, 0, z + s * .42, x + s + .06, s * .8 + .06, z + s * .58, b), el(x + s * .3, s * .8, z + s * .4, x + s * .7, s * .8 + 1, z + s * .6, b)]
    prop("presents_a", "Presents", gift(1, 2, 7, "red", "yellow") + gift(9, 5, 6, "blue", "white") + gift(3, 10, 5, "green", "red"), group="present")
    prop("presents_b", "More Presents", gift(1, 1, 10, "orange", "blue") + gift(8, 11.4, 4, "pink", "white") + gift(11.4, 3, 4.4, "yellow", "red"), group="present")
    prop("present_big", "Big Present", gift(1, 1, 14, "purple", "yellow"), group="present")
    prop("present_yours", "Present with Your Name on It", gift(3, 3, 10, "black", "gold"), group="yours")
    prop("party_hats", "Party Hats", hat(5, 6, "red", 0) + hat(11, 10, "blue", 0), solid=False, group="low")
    prop("kazoo_box", "Box of Party Horns", [el(3, 0, 4, 13, 4, 12, "red"), el(3.6, 4, 4.6, 12.4, 4.2, 11.4, "dark")] + [el(x, 4, 7, x + .8, 7, 7.8, c) for x, c in ((5, "yellow"), (7, "blue"), (9.4, "green"))], group="horns")
    # ---- the entrance
    gold = [el(2, 0, 2, 30, 5, 30, "dark"), el(4, 5, 4, 28, 10, 28, "dark"), el(10, 10, 3.8, 22, 10.1, 4, "gold")] + [el(x, 10, 12, x + 4, 26, 18, "gold") for x in (11, 17)] + [el(10, 26, 11, 22, 44, 19, "gold"), el(6, 28, 12, 10, 44, 18, "gold"), el(22, 40, 12, 26, 58, 18, "gold"), el(9, 45, 9, 23, 58, 22, "gold"), el(12, 52, 8.8, 14, 55, 9, "black"), el(18, 52, 8.8, 20, 55, 9, "black"), el(11.6, 47, 8.8, 20.4, 48.4, 9, "black"), el(11, 48.4, 8.8, 12.4, 50, 9, "black"), el(19.6, 48.4, 8.8, 21, 50, 9, "black")] + [el(11 + q, 58 + q * 1.5, 11 + q, 21 - q, 59.5 + q * 1.5, 20 - q, "gold") for q in range(4)]
    prop("statue_a", "Golden Statue", gold, window=(0, 0, 0, 2, 2, 2), group="statue")
    prop("statue_b", "Golden Statue, Upper Half", gold, window=(0, 2, 0, 2, 4, 2), group="statue")
    prop("ticket_machine", "Ticket Machine", [el(2, 0, 3, 14, 26, 15, "red"), el(3, 26, 4, 13, 30, 14, "gold"), el(3, 17, 2.8, 13, 24, 3, "red", north="ticket", glow=8), el(5, 11, 2.7, 11, 13, 3, "black"), el(4, 5, 2.6, 12, 9, 3, "gold")], light=5, group="tickets")
    prop("rope_post", "Rope Post", cyl(8, 8, 3.4, 0, 1, "gold") + [el(7.4, 1, 7.4, 8.6, 15, 8.6, "gold"), el(6.8, 15, 6.8, 9.2, 17, 9.2, "gold")], group="rope")
    prop("counter", "Prize Counter", [el(0, 0, 3, 16, 14, 15, "blue"), el(0, 14, 1, 16, 15.6, 16, "yellow"), el(0, 3, 2.9, 16, 5, 3, "yellow")], group="counter")
    prop("prizes", "Shelf of Prizes", [el(0, 0, 8, 16, 32, 16, "dark")] + [el(.8, y, 7.4, 15.2, y + 1, 15, "wood") for y in (1, 10, 19, 28)] + [e for y, q in ((2, 0), (11, 1), (20, 2)) for x in (2, 7, 11.4) for e in [el(x, y, 9, x + 3.2, y + 4, 12, BALL[(q + int(x)) % 4]), el(x + .5, y + 4, 9.4, x + 2.7, y + 6.4, 11.6, BALL[(q + int(x)) % 4])]], group="tall")
    # ---- play
    prop("arcade", "Arcade Cabinet", [el(1, 0, 3, 15, 12, 16, "purple"), el(1, 12, 1, 15, 14, 16, "black"), el(1, 14, 8, 15, 27, 16, "purple"), el(2.4, 15, 7.8, 13.6, 26, 8, "black", north="game", glow=13), el(1, 27, 4, 15, 31, 16, "yellow", glow=6), el(4, 14, 3, 5, 16, 4, "red"), el(8, 14, 3, 9.4, 14.6, 4.4, "red"), el(11, 14, 3, 12.4, 14.6, 4.4, "blue")], light=6, group="arcade")
    prop("arcade_off", "Arcade Cabinet, Dead", [el(1, 0, 3, 15, 12, 16, "purple"), el(1, 12, 1, 15, 14, 16, "black"), el(1, 14, 8, 15, 27, 16, "purple"), el(2.4, 15, 7.8, 13.6, 26, 8, "black"), el(1, 27, 4, 15, 31, 16, "yellow"), el(4, 14, 3, 5, 16, 4, "red")], group="arcade")
    prop("rocking_horse", "Spring Horse", [el(6.6, 0, 6.6, 9.4, 6, 9.4, "steel"), el(5, 6, 1, 11, 11, 14, "yellow"), el(6, 11, 0, 10, 18, 4, "yellow"), el(6.4, 15, -.0, 9.6, 17, .1, "black"), el(3, 13, 3, 13, 14, 4, "red"), el(5.4, 11, 7, 10.6, 12.4, 13, "red")], group="toy")
    prop("trampoline", "Trampoline", [el(1, 5, 1, 31, 6, 31, "black"), el(0, 4.6, 0, 32, 6.4, 2.4, "blue"), el(0, 4.6, 29.6, 32, 6.4, 32, "blue"), el(0, 4.6, 2.4, 2.4, 6.4, 29.6, "blue"), el(29.6, 4.6, 2.4, 32, 6.4, 29.6, "blue")] + legs(2, 2, 30, 30, 5, "steel", 1.2), group="trampoline")
    prop("roller", "Padded Rollers", [el(1, 0, 6, 3, 30, 10, "red"), el(13, 0, 6, 15, 30, 10, "red")] + [el(3, y, 6.4, 13, y + 3.4, 9.6, c) for y, c in ((2, "yellow"), (8, "blue"), (14, "yellow"), (20, "blue"), (26, "yellow"))], group="tall")
    prop("punch_bag", "Hanging Bag", [el(7.6, 24, 7.6, 8.4, 32, 8.4, "black")] + cyl(8, 8, 4.4, 4, 24, "red") + cyl(8, 8, 4.6, 12, 14, "yellow"), group="hang")
    prop("beanbag", "Bean Bag", cyl(8, 8, 7, 0, 5, "purple") + cyl(8, 9, 5.4, 5, 8, "purple"), group="chair")
    # ---- music
    prop("jukebox", "Jukebox", [el(1, 0, 4, 15, 20, 15, "dark"), el(2, 20, 5, 14, 26, 15, "red", glow=9), el(2.6, 12, 3.8, 13.4, 19, 4, "yellow", glow=13), el(3, 2, 3.8, 13, 10, 4, "black"), el(1, 10.4, 3.4, 15, 11.6, 4, "gold")], light=9, group="music")
    prop("speaker", "Party Speaker", [el(2, 0, 3, 14, 28, 15, "black")] + cyl(8, 9, 0.1, 0, .2, "black") + [el(4, 3, 2.8, 12, 11, 3, "grey"), el(5, 14, 2.8, 11, 20, 3, "grey"), el(6, 22, 2.8, 10, 26, 3, "grey")], group="music")
    prop("microphone", "Microphone on a Stand", cyl(8, 8, 3.6, 0, .8, "black") + [el(7.6, .8, 7.6, 8.4, 24, 8.4, "steel"), el(7, 24, 7, 9, 27, 9, "black")], group="music")
    prop("drum", "Toy Drum", cyl(8, 8, 5.4, 0, 8, "red") + cyl(8, 8, 5.6, 7, 8.4, "white") + cyl(8, 8, 5.6, 0, 1, "yellow"), group="low")
    prop("music_stand", "Music Stand", cyl(8, 8, 3, 0, .8, "black") + [el(7.6, .8, 7.6, 8.4, 17, 8.4, "black"), el(2, 16, 7.4, 14, 25, 8.2, "black", north="sheet_music")], group="music")
    # ---- the kitchen
    prop("k_table", "Kitchen Table", [el(0, 13, 0, 32, 14.4, 16, "steel"), el(1, 4, 1, 31, 5, 15, "steel")] + legs(1, 1, 31, 15, 13, "steel") + [el(4, 14.4, 3, 14, 15.2, 13, "steel"), el(4.6, 15, 3.6, 13.4, 15.3, 12.4, "blood"), el(20, 14.4, 5, 29, 14.9, 7, "steel")], group="kitchen")
    prop("k_cakes", "Kitchen Table with Cakes", [el(0, 13, 0, 32, 14.4, 16, "steel"), el(1, 4, 1, 31, 5, 15, "steel")] + legs(1, 1, 31, 15, 13, "steel") + cake(8, 8, 14.4, True, False) + cake(23, 8, 14.4, True, False), group="stained")
    prop("k_oven", "Big Oven", [el(0, 0, 2, 32, 30, 16, "steel"), el(2, 16, 1.8, 30, 27, 2, "black"), el(4, 18, 1.7, 28, 25, 1.8, "orange", glow=10), el(2, 4, 1.8, 30, 13, 2, "black"), el(3, 28, 1.4, 29, 29, 2, "red")], light=8, group="kitchen")
    prop("k_sink", "Kitchen Sink", [el(0, 0, 2, 16, 13, 16, "steel"), el(0, 13, 2, 16, 14.4, 5, "steel"), el(0, 13, 13, 16, 18, 16, "steel"), el(2, 13, 5, 14, 13.2, 13, "blood"), el(7.4, 18, 9, 8.6, 21, 14, "steel")], group="kitchen")
    prop("k_fridge", "Walk-in Fridge", [el(0, 0, 3, 32, 32, 16, "steel"), el(2, 1, 2.6, 30, 31, 3, "white"), el(26, 12, 1.4, 28, 20, 2.6, "black"), el(8, 10, 2.5, 14, 17, 2.6, "white", north="hand")], group="kitchen")
    prop("k_rack", "Kitchen Rack", [el(x, 0, z, x + 1, 30, z + 1, "steel") for x in (0, 15) for z in (4, 15)] + [el(0, y, 4, 16, y + .8, 16, "steel") for y in (4, 13, 22)] + cyl(5, 10, 3, 4.8, 9, "steel") + cyl(11, 10, 3.4, 13.8, 17, "steel") + [el(3, 22.8, 6, 13, 26, 14, "cream"), el(9, 4.8, 7, 14, 7, 13, "blood")], group="kitchen")
    prop("k_hooks", "Aprons on Hooks", [el(0, 26, 15, 32, 28, 16, "wood")] + [e for x in (2, 12, 22) for e in [el(x, 8, 14.4, x + 8, 25, 14.6, "apron"), el(x + 3.6, 24, 14, x + 4.4, 27, 15, "steel")]], solid=False, group="wall")
    prop("k_cuffs", "Handcuffs on a Rail", [el(0, 24, 14.6, 16, 25, 15.4, "steel")] + [el(x, y0, 14.6, x + w_, y1, 15.2, "steel") for x, y0, y1, w_ in ((4, 14, 24, .5), (2.6, 9, 14, .7), (5.4, 9, 14, .7), (2.6, 9, 9.7, 3.5), (2.6, 13.4, 14, 3.5), (11, 17, 24, .5), (9.6, 12, 17, .7), (12.4, 12, 17, .7), (9.6, 12, 12.7, 3.5))], solid=False, group="wall")
    # ---- what's on the floor and the walls
    fl = lambda n, t, m: prop(n, t, [el(0, .05, 0, 16, .15, 16, m, only="up")], solid=False, group="floor")
    fl("confetti", "Confetti", "confetti"); fl("spill", "Spilled Drink", "spill"); fl("crumbs", "Trampled Cake", "crumb_cake"); fl("smear", "Red Stain", "smear")
    prop("smear_wall", "Red Stain on a Wall", [el(0, 0, 15.8, 16, 16, 15.9, "smear", only="north")], solid=False, group="wall1")
    prop("hand_wall", "Hand Print", [el(3, 3, 15.8, 13, 13, 15.9, "hand", only="north")], solid=False, group="wall1")
    for k, t in (("a", "Party Poster"), ("b", "Missing Guest Poster"), ("c", "Hat Poster")): prop("poster_" + k, t, [el(2, 1, 15.8, 14, 15, 15.9, "white", only="north", north="poster_" + k)], solid=False, group="wall1")
    prop("schedule", "Party Schedule", [el(0, 0, 15.4, 16, 16, 16, "wood"), el(.8, .8, 15.2, 15.2, 15.2, 15.4, "cream", only="north", north="schedule")], solid=False, group="wall1")
    for k, t in (("l", "Left"), ("r", "Right")): prop("exit_sign_" + k, "Exit Sign Pointing " + t, [el(1.6, 4, 15, 14.4, 11, 16, "green", north="exit_" + k, glow=13)], solid=False, light=6, group="sign")
    prop("smoke_crack", "Crack in the Ceiling", [el(0, 15.8, 0, 16, 15.9, 16, "crack", only="down")], solid=False, group="up")
    prop("bounce_sag", "Sagging Bounce House Roof", [el(0, 13, 0, 16, 16, 16, "blue"), el(2, 10.6, 1, 14, 13, 15, "blue"), el(4, 9.2, 3, 12, 10.6, 13, "yellow")], group="inflate")
    # ---- the Music Room's stage, the party for two, and what else was missing
    for k, t in (("bass", "Bass Player"), ("horn", "Trumpet Player"), ("drums", "Drummer"), ("singer", "Singer")): prop("sil_" + k, "Painted " + t, [el(0, 0, 15.8, 32, 32, 15.9, "black", only="north", north="sil_" + k)], solid=False, group="wall")
    prop("awning", "Striped Awning", [el(0, 13.6 - q * 1.5, 14.5 - q * 1.5, 16, 15.2 - q * 1.5, 16, "awning") for q in range(6)] + [el(0, 2.6, 6.4, 16, 6.2, 7.2, "awning")], solid=False, group="up")
    prop("stage_step", "Carpeted Step", [el(0, 0, 0, 16, 8, 16, "blue")], group="stage")
    prop("table_fold", "Folding Table", [el(0, 11.4, 1, 32, 12.4, 15, "white")] + [el(x, 0, z, x + 1, 11.4, z + 1, "steel") for x in (3, 28) for z in (2, 13)] + [el(3, 5, 3, 4, 6, 13, "steel"), el(28, 5, 3, 29, 6, 13, "steel")] + plate(9, 8) + plate(23, 8) + cup(12.6, 5, "red") + cup(19.6, 11, "red"), group="table")
    prop("chair_fold", "Folding Chair", legs(3, 3, 13, 13, 7, "steel", .9) + [el(2.8, 7, 2.8, 13.2, 7.8, 13, "white"), el(3, 7.8, 12.4, 3.9, 17, 13.2, "steel"), el(12.1, 7.8, 12.4, 13, 17, 13.2, "steel"), el(3.2, 12.4, 12.5, 12.8, 17, 13.1, "white")], group="chair")
    prop("balloons_red", "Three Red Balloons", move(bal(5, 0, 5, "red", string=False) + bal(12, 1, 9, "red", string=False) + bal(5, 0, 13, "red", string=False), dy=6) + [el(x - .1, 0, z - .1, x + .1, 6, z + .1, "white") for x, z in ((5, 5), (12, 9), (5, 13))], solid=False, group="up")
    prop("cloud", "Painted Cloud", [el(0, 2, 15.8, 32, 16, 15.9, "white", only="north", north="cloud")], solid=False, group="wall")
    prop("ball_red", "Red Ball", cyl(8, 8, 2, 0, .8, "red") + cyl(8, 8, 3.2, .8, 5, "red") + cyl(8, 8, 2, 5, 5.8, "red"), solid=False, group="mess")
    prop("balloon_burst", "Burst Balloon", [el(2, .05, 2, 14, .15, 14, "burst", only="up")], solid=False, group="floor")
    prop("pizza_box", "Pizza Box", [el(2, 0, 3, 14, 1.4, 15, "white"), el(2.8, 1.4, 3.8, 13.2, 1.6, 14.2, "yellow", up="pizza"), el(2, 1.4, 14.2, 14, 13, 15, "white")], solid=False, group="mess")
    prop("goody_bag", "Goody Bag", [el(5, 0, 6, 11, 8, 10, "pink"), el(5.6, 8, 6.6, 7, 9.6, 9.4, "yellow"), el(8.4, 8, 6.6, 10.6, 9, 9.4, "green"), el(6.4, 8, 6, 6.8, 11, 6.4, "white"), el(9.2, 8, 6, 9.6, 11, 6.4, "white"), el(6.4, 11, 6, 9.6, 11.4, 6.4, "white")], solid=False, group="present")
    # ---- the Kitchen's middle
    prop("k_chair", "Chair with Straps", [el(5, 0, 5, 11, 1.4, 11, "steel"), el(7, 1.4, 7, 9, 7, 9, "steel"), el(2.6, 7, 2, 13.4, 9.4, 14, "white"), el(3, 9.4, 12.4, 13, 24, 15, "white"), el(5, 24, 12.8, 11, 29, 15, "white"), el(1, 11.4, 3, 3, 12.6, 13, "steel"), el(13, 11.4, 3, 15, 12.6, 13, "steel"), el(.6, 11, 4.6, 3.4, 13.4, 6, "steel"), el(12.6, 11, 4.6, 15.4, 13.4, 6, "steel"), el(4, 9.45, 4, 12, 9.5, 12, "smear", only="up"), el(3, 1, 0, 13, 2.4, 4, "steel")], group="kitchen")
    prop("k_lamp", "Surgical Light", [el(7, 8, 7, 9, 16, 9, "steel"), el(1, 6, 1, 15, 8, 15, "white")] + [el(x, 5.4, z, x + 4, 6, z + 4, "cream", glow=15) for x in (2.4, 9.6) for z in (2.4, 9.6)], solid=False, light=14, group="up")
    prop("k_pans", "Hanging Pans", [el(0, 13, 13, 32, 14, 14, "steel")] + [e for x, q in ((4, 3), (12, 2.4), (20, 3.4), (28, 2.6)) for e in (el(x - .4, 7, 13.2, x + .4, 13, 13.8, "steel"), el(x - q, 7 - 2 * q, 13, x + q, 7, 14.4, "black"))], solid=False, group="wall")
    prop("k_cupcakes", "Trays of Cupcakes", [el(0, 13, 0, 32, 14.4, 16, "steel"), el(1, 4, 1, 31, 5, 15, "steel")] + legs(1, 1, 31, 15, 13, "steel") + [e for x in (4, 10, 16, 22, 28) for z in (4.5, 11.5) for e in (el(x - 1.4, 14.4, z - 1.4, x + 1.4, 16, z + 1.4, "wood"), el(x - 1.7, 16, z - 1.7, x + 1.7, 17.2, z + 1.7, "pink"), el(x - .5, 17.2, z - .5, x + .5, 18, z + .5, "blood"))], group="kitchen")
    # ---- to play on, under black light, and in the way
    prop("ring_seat", "Ring Seat", [el(16 + 11 * math.cos(q * .5236) - 3.4, 0, 16 + 11 * math.sin(q * .5236) - 3.4, 16 + 11 * math.cos(q * .5236) + 3.4, 6 + q % 2 * .1, 16 + 11 * math.sin(q * .5236) + 3.4, BALL[q % 4]) for q in range(12)], group="inflate")
    prop("circle_mat", "Circle Mat", [el(0, .05, 0, 32, .5, 32, "white", only="up", up="mat")], solid=False, group="floor")
    prop("bridge", "Rope Bridge", [el(q * 4 + .3, 13.6, 0, q * 4 + 3.6, 15, 16, "wood") for q in range(4)] + [el(0, 25, z, 16, 25.8, z + .8, "white") for z in (0, 15.2)] + [el(x, 15, z, x + .6, 25, z + .6, "white") for x in (1.6, 9.6) for z in (0, 15.4)], group="up")
    prop("laser_wall", "Laser Tag Barrier", [el(0, 0, 5, 32, 20, 11, "black"), el(.6, 3, 4.8, 31.4, 4, 5, "green", glow=12), el(.6, 16, 4.8, 31.4, 17, 5, "pink", glow=12), el(.6, 3, 11, 31.4, 4, 11.2, "green", glow=12), el(.6, 16, 11, 31.4, 17, 11.2, "pink", glow=12), el(13, 7, 4.8, 19, 13, 5, "yellow", glow=10)], light=4, group="play")
    prop("barricade_b", "Barricade of Chairs and Boxes", [e for x, y, c in ((1, 0, "red"), (3, 13, "blue"), (17, 0, "yellow"), (31, 2, "green"), (20, 25, "red")) for e in (el(x, y + 7, 3, x + 12, y + 8.4, 14, c), el(x, y + 8.4, 13, x + 12, y + 18, 14, c), el(x, y, 3, x + 1.2, y + 7, 4.2, "steel"), el(x + 10.8, y, 3, x + 12, y + 7, 4.2, "steel"), el(x, y, 12.8, x + 1.2, y + 7, 14, "steel"), el(x + 10.8, y, 12.8, x + 12, y + 7, 14, "steel"))] + [el(12, 0, 5, 20, 12, 15, "wood"), el(34, 10, 4, 47, 22, 15, "wood"), el(0, 24, 5, 14, 35, 15, "wood"), el(33, 22, 6, 46, 33, 14, "cream"), el(2, 35, 7, 46, 40, 11, "blue"), el(0, 14, 7, 48, 19, 10, "yellow")], group="barricade")
    # ---- somebody's camp
    prop("lantern", "Camp Lantern", [el(5.4, 0, 5.4, 10.6, 1.4, 10.6, "black"), el(6, 1.4, 6, 10, 6, 10, "cream", glow=15), el(5.4, 6, 5.4, 10.6, 7.4, 10.6, "black")], light=13, group="camp")
    prop("sleeping_bag", "Sleeping Bag", [el(2, 0, 1, 14, 2.6, 31, "blue"), el(3, 2.6, 23, 13, 4, 30, "white"), el(2, 2.6, 12, 14, 3.4, 13, "yellow")], group="camp")
    prop("crate", "Packed Crate", [el(1, 0, 1, 15, 11, 15, "wood"), el(2, 11, 2, 14, 12.4, 14, "cream"), el(4, 12.4, 4, 7, 15, 7, "steel"), el(9, 12.4, 8, 11.6, 16, 10.6, "orange")], group="camp")
    prop("camp_map", "Map of the Halls, by Hand", [el(0, 2, 15.6, 16, 14, 15.8, "cream", only="north", north="sheet_music")], solid=False, group="wall1")
    prop("barricade", "Barricade", [el(0, 0, 5, 26, 14, 6.6, "wood"), el(1, 14, 7, 31, 15.2, 16, "wood"), el(24, 0, 8, 38, 13, 9.6, "orange"), el(36, 2, 3, 48, 30, 4.4, "wood"), el(4, 15.2, 6, 16, 27, 7.4, "red"), el(14, 15.2, 10, 40, 24, 11.4, "wood"), el(8, 24, 5, 36, 26, 7, "steel"), el(2, 27, 8, 30, 38, 9.4, "blue"), el(28, 26, 6, 47, 39, 7.4, "wood"), el(0, 38, 5, 48, 40, 7, "wood"), el(1, 0, 10, 3, 38, 12, "steel"), el(45, 0, 10, 47, 40, 12, "steel")], group="barricade")


def data():
    """The dimension: no sky, no hour, a warm haze."""
    D = "src/main/resources/data/backrooms/"
    for kind in ("dimension", "dimension_type"):
        t = open(D + kind + "/liminal_home.json").read().replace("backrooms:liminal_home", "backrooms:level_fun")
        d = json.loads(t)
        if kind == "dimension": d["generator"]["settings"]["layers"] = [{"block": "minecraft:bedrock", "height": 1}, {"block": "minecraft:smooth_quartz", "height": 93}]
        else:
            d.update(height=128, logical_height=128, ambient_light=.19)
            d["attributes"].update(LOOK)
        w(D + kind + "/level_fun.json", d)
    b = json.load(open(D + "worldgen/biome/liminal_home.json"))
    b["attributes"].update({k: v for k, v in LOOK.items() if k != "minecraft:visual/sky_light_color"})
    w(D + "worldgen/biome/level_fun.json", b)
    q = "src/main/resources/data/minecraft/tags/block/climbable.json"
    d = json.load(open(q))
    if "backrooms:lf_net" not in d["values"]: d["values"].append("backrooms:lf_net")
    w(q, d)


LOOK = {"minecraft:visual/fog_color": "#8a5a34", "minecraft:visual/fog_start_distance": 12.0, "minecraft:visual/fog_end_distance": 72.0, "minecraft:visual/ambient_light_color": "#68503a", "minecraft:visual/block_light_tint": "#ffdfae", "minecraft:visual/sky_color": "#000000"}


def main():
    data()
    walls()
    floors()
    textures()
    lights()
    doors()
    writing()
    murals()
    props()
    play()
    items()
    smoke()
    looks()
    w("src/main/resources/data/backrooms/fun_props.json", S.PROPS)
    lang = json.load(open(R + "lang/en_us.json"))
    for n, t in S.MADE.items(): lang["block.backrooms." + n] = t
    for n, t in ITEMS.items(): lang["item.backrooms." + n] = t
    open(R + "lang/en_us.json", "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
    for p in ("wither_immune", "dragon_immune"):
        q = f"src/main/resources/data/minecraft/tags/block/{p}.json"
        d = json.load(open(q))
        have = set(d["values"])
        d["values"] += ["backrooms:" + n for n in S.MADE if "backrooms:" + n not in have]
        open(q, "w").write(json.dumps(d, indent=1))
    print(len(S.MADE), "blocks,", len(S.PROPS), "objects,", len(WRITING), "messages, most parts", max(len(p["parts"]) for p in S.PROPS))


if __name__ == "__main__":
    main()
