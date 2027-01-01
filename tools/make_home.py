#!/usr/bin/env python3
"""Liminal Home (24 Dec), what it is built of and what stands in it. Run from the repository root:  python3 tools/make_home.py

Walls are one block (lh_wall) whose two sides each have a finish of their own, so a room has its colour on all four walls. Objects are made with make_studio3.py's boxes and parts (a prop
faces north, its front towards z = 0 and the wall behind it at z = 16). Writes textures, models, blockstates, items, names and data/backrooms/home_props.json, which
net.lal.backrooms.home.HomeBlocks and HomeProps read. Everything here is made up; nothing is copied from the reference pictures.
"""
import json
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

sys.path.insert(0, os.path.dirname(__file__))
import make_offices2 as O
import make_studio3 as S
from make_studio3 import el, flat, move, prop, save, w

R = S.R
S.PRE, S.DIR, S.B = "lh_", "lh/", R + "textures/block/lh/"
S.rng = np.random.default_rng(61)
RN = np.random.default_rng(62)
os.makedirs(S.B, exist_ok=True)
S.MADE.clear()
S.PROPS.clear()
cyl, draw = O.cyl, S.draw
N = 64
yy, xx = np.mgrid[0:N, 0:N]
FINISH = ["cream", "white", "terracotta", "damask", "stone", "panel", "blue", "dingy", "siding", "rose", "concrete", "black", "siding_blue", "siding_red", "siding_grey", "yellow"]


# ------------------------------------------------------------------------------------------------ surfaces
def soft(scale, amt):
    """Soft blotches that meet at the edges."""
    a = RN.normal(0, 1, (N // scale, N // scale))
    a = np.tile(a, (3, 3)).astype(np.float32)
    a = np.asarray(Image.fromarray(a).resize((3 * N, 3 * N), Image.BICUBIC))[N:2 * N, N:2 * N]
    return (a * amt)[..., None]


def base(c, g=5, blot=1.5):
    return flat(c, N, g) + soft(16, blot)


def carpet(c, g=20, loops=5):
    a = flat(c, N, g) + soft(8, 2.4)
    return a + ((((xx * 5 + yy * 3) % 7) < 2) * -loops)[..., None]


def boards(c, wide=16, g=5, dark=.72):
    a = np.zeros((N, N, 3))
    for k in range(N // wide):
        off = int(RN.integers(0, N))
        for q in range(2):
            t = np.array(c, float) * RN.uniform(.9, 1.07)
            ys = (np.arange(N // 2) + off + q * N // 2) % N
            a[k * wide:(k + 1) * wide, ys] = t
        line = np.asarray(Image.fromarray(RN.normal(0, 1, (wide, 5)).astype(np.float32)).resize((N, wide), Image.BICUBIC))
        a[k * wide:(k + 1) * wide] += (line * 5)[..., None]
        a[k * wide] *= dark
        for q in (0, N // 2):
            a[k * wide:(k + 1) * wide, (off + q) % N] *= dark
    return a + ((RN.random((N, N)) - .5) * g)[..., None]


def grain(c, g=5):
    """Furniture wood: one long piece, no boards."""
    n = np.asarray(Image.fromarray(RN.normal(0, 1, (N, 4)).astype(np.float32)).resize((N, N), Image.BICUBIC))
    m = np.asarray(Image.fromarray(RN.normal(0, 1, (N // 5, 3)).astype(np.float32)).resize((N, N), Image.BICUBIC))
    return np.array(c, float) + (n * 4 + m * 7)[..., None] + ((RN.random((N, N)) - .5) * g)[..., None]


def wall(n):
    if n == "cream": return base((224, 210, 180), 9, 2)
    if n == "white": return base((226, 224, 218), 5)
    if n == "terracotta": return base((156, 92, 70), 6)
    if n == "blue": return base((142, 152, 168), 5)
    if n == "dingy": return base((206, 196, 146), 8, 5)
    if n == "rose": return base((206, 176, 168), 5)
    if n == "black": return flat((5, 5, 6), N, 2)
    if n == "concrete": return base((148, 146, 140), 14, 5)
    if n == "yellow": return base((206, 190, 122), 6, 3)                                # the plain wall of a hall with a street in it
    if n.startswith("siding"):
        a = base({"siding": (206, 178, 112), "siding_blue": (74, 92, 104), "siding_red": (112, 40, 36), "siding_grey": (168, 170, 166)}[n], 5)
        k = yy % 16
        return a * (1 - (k == 15) * .45 - (k == 14) * .2 + (k == 0) * .06)[..., None]
    if n == "panel":
        a = np.zeros((N, N, 3)) + np.array((98, 62, 38), float)
        g = np.asarray(Image.fromarray(RN.normal(0, 1, (4, 32)).astype(np.float32)).resize((N, N), Image.BICUBIC))
        return (a + (g * 7)[..., None]) * (1 - ((xx % 16) == 0) * .5 - ((xx % 16) == 1) * .15)[..., None]
    if n == "stone":
        im = Image.new("RGB", (N, N), (58, 60, 64))
        d = ImageDraw.Draw(im)
        y = 0
        while y < N:
            h = 8
            x = -int(RN.integers(0, 14))
            while x < N:
                q = int(RN.integers(12, 26))
                v = int(RN.integers(84, 132))
                d.rectangle((x + 1, y + 1, x + q - 1, y + h - 1), fill=(v, v + 2, v + 6))
                x += q
            y += h
        return np.asarray(im, float) + ((RN.random((N, N)) - .5) * 16)[..., None]
    a = base((198, 152, 74), 4)                                                         # damask: a faded mustard paper
    im = Image.new("L", (N * 4, N * 4), 0)
    d = ImageDraw.Draw(im)
    for cx, cy in ((0, 0), (32, 32), (64, 0), (0, 64), (64, 64)):
        X, Y = cx * 4, cy * 4
        d.ellipse((X - 26, Y - 44, X + 26, Y + 44), outline=255, width=6)
        d.ellipse((X - 10, Y - 22, X + 10, Y + 22), fill=255)
        for s in (-1, 1):
            d.arc((X + s * 44 - 30, Y - 34, X + s * 44 + 30, Y + 34), 0, 360, fill=190, width=6)
            d.ellipse((X - 6, Y + s * 60 - 9, X + 6, Y + s * 60 + 9), fill=255)
    m = np.asarray(im.resize((N, N), Image.LANCZOS), float)[..., None] / 255
    return a * (1 - m * .17)


def skirt(a, n):
    """A tall white baseboard, or whatever that finish has."""
    if n in ("black", "concrete", "yellow") or n.startswith("siding"): return a
    c = (74, 46, 28) if n in ("panel", "stone", "damask") else (236, 233, 226)
    a = a.copy()
    a[N - 14:] = np.array(c, float) + ((RN.random((14, N)) - .5) * 4)[..., None]
    a[N - 14] *= .84
    a[N - 11] *= .93
    a[N - 1] *= .7
    return a


def simple(n, title, img, more=0, top=None):
    """A plain cube, with a few versions of itself the game picks between."""
    vs = []
    for k in range(more + 1):
        t = n + (f"_{k}" if k else "")
        save(img(), t)
        w(R + f"models/block/lh_{t}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "backrooms:block/lh/" + t}})
        vs.append({"model": "backrooms:block/lh_" + t})
    w(R + f"blockstates/lh_{n}.json", {"variants": {"": vs if more else vs[0]}})
    w(R + f"items/lh_{n}.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/lh_" + n}})
    S.MADE["lh_" + n] = title


def stairs(n, title, of):
    t = {"bottom": "backrooms:block/lh/" + of, "top": "backrooms:block/lh/" + of, "side": "backrooms:block/lh/" + of}
    v = {}
    for k, p in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
        w(R + f"models/block/lh_{n}{k}.json", {"parent": "minecraft:block/" + p, "textures": t})
    for f, y in (("east", 0), ("south", 90), ("west", 180), ("north", 270)):
        for h in ("bottom", "top"):
            for s in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
                m = {"model": f"backrooms:block/lh_{n}" + ("" if s == "straight" else "_" + s.split("_")[0])}
                q = (y + (270 if s.endswith("left") else 0) + (90 if h == "top" and s != "straight" else 0)) % 360
                if q: m["y"] = q
                if h == "top": m["x"] = 180
                if q or h == "top": m["uvlock"] = True
                v[f"facing={f},half={h},shape={s}"] = m
    w(R + f"blockstates/lh_{n}.json", {"variants": v})
    w(R + f"items/lh_{n}.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/lh_" + n}})
    S.MADE["lh_" + n] = title


TURN = {"north": 0, "east": 90, "south": 180, "west": 270}


def turned(m, f):
    return dict({"model": "backrooms:block/" + m}, **({"y": TURN[f], "uvlock": False} if TURN[f] else {}))


def face(n, tex):
    """One side of a block, on its north."""
    w(R + f"models/block/{n}.json", {"parent": "minecraft:block/block", "textures": {"a": tex, "particle": tex}, "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {"north": {"texture": "#a", "cullface": "north"}}}]})


def walls():
    parts = []
    for k, n in enumerate(FINISH):
        a = wall(n)
        save(a, "wall_" + n)
        save(skirt(wall(n), n), "wall_" + n + "_base")
        for row, t in ((0, "_base"), (1, "")):
            m = f"lh_side_{n}{t}"
            face(m, f"backrooms:block/lh/wall_{n}{t}")
            # axis z: the wall's sides look north (a) and south (b); axis x: west (a) and east (b); its ends take a's finish
            for ax, one, two in (("z", "north", "south"), ("x", "west", "east")):
                ends = ("east", "west") if ax == "z" else ("north", "south")
                parts.append({"when": {"axis": ax, "a": str(k), "row": str(row)}, "apply": turned(m, one)})
                parts.append({"when": {"axis": ax, "b": str(k), "row": str(row)}, "apply": turned(m, two)})
                for e in ends:
                    parts.append({"when": {"axis": ax, "a": str(k), "row": str(row)}, "apply": turned(m, e)})
    save(flat((190, 184, 170), N, 5), "cap")
    w(R + "models/block/lh_wall_caps.json", {"parent": "minecraft:block/block", "textures": {"a": "backrooms:block/lh/cap", "particle": "backrooms:block/lh/cap"},
                                             "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {f: {"texture": "#a", "cullface": f} for f in ("up", "down")}}]})
    parts.append({"apply": {"model": "backrooms:block/lh_wall_caps"}})
    w(R + "blockstates/lh_wall.json", {"multipart": parts})
    w(R + "models/block/lh_wall_item.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "backrooms:block/lh/wall_cream_base"}})
    w(R + "items/lh_wall.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/lh_wall_item"}})
    S.MADE["lh_wall"] = "House Wall"
    # windows: two blocks high, a white casing round them; behind the glass it is night, or somebody has a lamp on, and never anything else
    parts = []
    for kind in ("night", "glow", "day", "small"):
        for hi in (False, True):
            def f(d, W, H, kind=kind, hi=hi):
                d.rectangle((0, 0, W, H), fill=(236, 233, 226))
                c = {"night": (12, 16, 26), "glow": (250, 196, 104), "day": (226, 236, 232), "small": (150, 178, 196)}[kind]
                y0, y1 = (.12, 1) if hi else (0, .84)
                if kind == "small":
                    y0, y1 = (.3, .82) if hi else (2, 2)
                    d.rectangle((0, 0, W, H), fill=(206, 196, 146) if not hi else (236, 233, 226))
                d.rectangle((W * .1, H * y0, W * .9, H * min(1, y1)), fill=c) if y0 < 1 else None
                if y0 < 1:
                    d.line((W * .5, H * y0, W * .5, H * y1), fill=(228, 225, 218), width=int(W * .05))
                    if kind == "night":
                        d.polygon((W * .14, H * (y0 + .06), W * .34, H * (y0 + .06), W * .14, H * (y0 + .4)), fill=(30, 36, 50))
                    if kind != "small":
                        d.line((W * .1, H * (.97 if hi else .03), W * .9, H * (.97 if hi else .03)), fill=(228, 225, 218), width=int(H * .06))
                if not hi and kind != "small":
                    d.rectangle((W * .03, H * .84, W * .97, H * .92), fill=(246, 244, 238))
                    d.line((W * .03, H * .92, W * .97, H * .92), fill=(170, 166, 158), width=2)
            t = f"window_{kind}_{'top' if hi else 'bottom'}"
            draw(t, (236, 233, 226), f, g=3)
            face("lh_" + t, "backrooms:block/lh/" + t)
            for q in TURN:
                parts.append({"when": {"facing": q, "kind": {"night": "0", "glow": "1", "day": "2", "small": "3"}[kind], "high": str(hi).lower()}, "apply": turned("lh_" + t, q)})
    back = {"north": "south", "south": "north", "east": "west", "west": "east"}
    for k, n in enumerate(FINISH):
        for hi in (False, True):
            for q in TURN:
                for f in TURN:
                    if f != q:
                        parts.append({"when": {"facing": q, "back": str(k), "high": str(hi).lower()}, "apply": turned(f"lh_side_{n}" + ("" if hi else ""), f)})
    parts.append({"apply": {"model": "backrooms:block/lh_wall_caps"}})
    w(R + "blockstates/lh_window.json", {"multipart": parts})
    w(R + "models/block/lh_window_item.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "backrooms:block/lh/window_night_top"}})
    w(R + "items/lh_window.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/lh_window_item"}})
    S.MADE["lh_window"] = "House Window"


def floors():
    simple("carpet_beige", "Beige Carpet", lambda: carpet((196, 180, 152)), 3)
    simple("carpet_pale", "Pale Carpet", lambda: carpet((214, 206, 190)), 3)
    simple("carpet_red", "Red Carpet", lambda: carpet((124, 34, 30), 18, 8), 3)
    simple("carpet_olive", "Olive Carpet", lambda: carpet((142, 134, 104)), 3)
    simple("wood_light", "Light Floorboards", lambda: boards((214, 172, 108)), 3)
    simple("wood_dark", "Dark Floorboards", lambda: boards((92, 56, 34)), 3)
    simple("subfloor", "Bare Floor", lambda: boards((186, 160, 122), 32, 16, .6), 1)

    def vinyl(c1, c2, n):
        q = N // n
        im = np.zeros((N, N, 3))
        for a in range(n):
            for b in range(n):
                im[a * q:(a + 1) * q, b * q:(b + 1) * q] = np.array(c1 if (a + b) % 2 else c2, float) * RN.uniform(.97, 1.03)
        im[::q] *= .82
        im[:, ::q] *= .82
        return im + ((RN.random((N, N)) - .5) * 5)[..., None]
    simple("vinyl", "Kitchen Vinyl", lambda: vinyl((206, 196, 172), (188, 176, 150), 4), 2)
    simple("bath_tile", "Bathroom Tile", lambda: vinyl((222, 226, 224), (206, 214, 214), 8), 1)
    simple("concrete", "Garage Floor", lambda: base((150, 148, 142), 15, 7), 2)
    simple("beam", "House Framing", lambda: boards((128, 98, 66), 16, 12, .5), 0)

    def popcorn():
        a = flat((228, 225, 216), N, 9)
        m = RN.random((N, N))
        a[m > .82] += 10
        a[np.roll(m > .82, 1, 0)] -= 13
        return a
    simple("ceiling", "Textured Ceiling", popcorn, 2)
    simple("ceiling_beam", "Beamed Ceiling", lambda: boards((112, 74, 46), 32, 8, .5), 0)

    def drop(stain):
        a = flat((214, 208, 190), N, 7)
        for _ in range(170):
            x, y = RN.integers(2, N - 2, 2)
            a[y, x] -= 26
        if stain:
            d = np.hypot(xx - 34, yy - 30) + soft(8, 5)[..., 0]
            a -= (np.clip(1 - np.abs(d - 18) / 4, 0, 1) * .6 + (d < 18) * .35)[..., None] * np.array((40, 66, 92))
        a[:2] = a[:, :2] = np.array((186, 180, 164))
        return a
    simple("ceiling_drop", "Basement Ceiling Tile", lambda: drop(False), 1)
    simple("ceiling_drop_stained", "Stained Basement Ceiling Tile", lambda: drop(True), 0)
    simple("void", "Nothing", lambda: flat((4, 4, 5), N, 1), 0)
    for n, t, of in (("stairs_beige", "Carpeted Stairs", "carpet_beige"), ("stairs_red", "Red Carpeted Stairs", "carpet_red"), ("stairs_wood", "Wooden Stairs", "wood_light"), ("stairs_dark", "Basement Stairs", "wood_dark")):
        stairs(n, t, of)
    # the ground of a street, and what roofs are made of
    def asphalt(line=False):
        a = base((112, 110, 104), 16, 5)
        m = RN.random((N, N))
        a[m > .93] += 22
        a[m < .06] -= 20
        if line:                                                                         # the half of a double yellow line, worn
            k = (yy > 40) & (yy < 52) & (RN.random((N, N)) > .1)
            a[k] = a[k] * .25 + np.array((214, 176, 62)) * .75
        return a
    simple("asphalt", "Indoor Asphalt", asphalt, 3)
    save(asphalt(True), "asphalt_line")
    w(R + "models/block/lh_asphalt_line.json", {"parent": "minecraft:block/block", "textures": {"a": "backrooms:block/lh/asphalt_line", "b": "backrooms:block/lh/asphalt", "particle": "backrooms:block/lh/asphalt"},
                                                "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {f: {"texture": "#a" if f == "up" else "#b", "cullface": f} for f in S.FACES}}]})
    w(R + "blockstates/lh_asphalt_line.json", {"variants": {"facing=north": {"model": "backrooms:block/lh_asphalt_line", "y": 180}, "facing=south": {"model": "backrooms:block/lh_asphalt_line"},
                                                            "facing=east": {"model": "backrooms:block/lh_asphalt_line", "y": 270}, "facing=west": {"model": "backrooms:block/lh_asphalt_line", "y": 90}}})
    w(R + "items/lh_asphalt_line.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/lh_asphalt_line"}})
    S.MADE["lh_asphalt_line"] = "Indoor Asphalt with a Yellow Line"

    def manhole():
        a = asphalt()
        d = np.hypot(xx - 31.5, yy - 31.5)
        a[d < 27] = np.array((74, 70, 64)) + ((RN.random((N, N)) - .5) * 12)[..., None][d < 27]
        a[(d < 27) & (d > 24.5)] *= .6
        a[(d < 22) & (((xx // 5) + (yy // 5)) % 2 == 0)] *= .8
        return a
    simple("manhole", "Manhole Cover", manhole)

    def pavement():
        a = base((172, 168, 156), 12, 6)
        a[:2] = a[:, :2] = np.array((132, 128, 118))
        return a
    simple("pavement", "Pavement", pavement, 1)

    def grass():
        a = base((96, 116, 62), 12, 9)
        for _ in range(420):
            x, y, h = int(RN.integers(0, N)), int(RN.integers(0, N)), int(RN.integers(2, 6))
            for q in range(h): a[(y + q) % N, x] += RN.uniform(-26, 24)
        return a
    simple("grass", "Indoor Grass", grass, 3)

    def shingle():
        a = np.zeros((N, N, 3))
        for r in range(4):
            x = -int(RN.integers(0, 10)) if r else -4
            while x < N:
                q = int(RN.integers(9, 15))
                a[r * 16:r * 16 + 16, max(0, x):x + q] = np.array((74, 76, 80), float) * RN.uniform(.8, 1.16)
                if 0 <= x < N: a[r * 16:r * 16 + 16, x] *= .6
                x += q
            a[r * 16 + 14:r * 16 + 16] *= .55
        return a + ((RN.random((N, N)) - .5) * 18)[..., None]
    simple("shingle", "Roof Shingles", shingle, 1)
    w(R + "models/block/lh_shingle_slab.json", {"parent": "minecraft:block/slab", "textures": {k: "backrooms:block/lh/shingle" for k in ("bottom", "top", "side")}})
    w(R + "blockstates/lh_shingle_slab.json", {"variants": {"": {"model": "backrooms:block/lh_shingle_slab"}}})
    w(R + "items/lh_shingle_slab.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/lh_shingle_slab"}})
    S.MADE["lh_shingle_slab"] = "Low Roof Shingles"
    simple("gutter", "White Trim", lambda: base((228, 226, 218), 5), 0)
    # carpet that has drifted: layers two pixels thick
    v = {}
    for k in range(1, 9):
        w(R + f"models/block/lh_dune_{k}.json", {"parent": "minecraft:block/block", "textures": {"a": "backrooms:block/lh/carpet_beige", "particle": "backrooms:block/lh/carpet_beige"},
                                                "elements": [{"from": [0, 0, 0], "to": [16, 2 * k, 16], "faces": {f: dict({"texture": "#a"}, **({"cullface": f} if f != "up" or k == 8 else {})) for f in S.FACES}}]})
        v[f"layers={k}"] = {"model": f"backrooms:block/lh_dune_{k}"}
    w(R + "blockstates/lh_dune.json", {"variants": v})
    w(R + "items/lh_dune.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/lh_dune_3"}})
    S.MADE["lh_dune"] = "Drifted Carpet"


def lights():
    """Lights in the ceiling: worked by the switches as Level 0's are. STYLE 0 a downlight, 1 a glass dome, 2 a tray of tubes, 3 a cold tube."""
    v = {}
    under = {0: "ceiling", 1: "ceiling", 2: "ceiling_drop", 3: "ceiling"}
    for st in range(4):
        for on in (True, False):
            hot = {0: (255, 236, 196), 1: (255, 226, 170), 2: (252, 250, 236), 3: (214, 236, 255)}[st] if on else (170, 168, 160)
            t = f"glass_{st}_{'on' if on else 'off'}"
            if st in (2, 3):
                draw(t, hot, lambda d, W, H: [d.rectangle((W * a, 0, W * (a + .12), H), fill=tuple(min(255, int(c * (1.06 if on else .92))) for c in hot)) for a in (.2, .62)], g=3)
            else:
                save(flat(hot, 32, 3), t)
            em = {"light_emission": 15, "shade_direction_override": "up"} if on else {}
            tex = {"c": "backrooms:block/lh/" + under[st], "g": "backrooms:block/lh/" + t, "r": "backrooms:block/lh/trim", "particle": "backrooms:block/lh/ceiling"}
            els = [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {f: {"texture": "#c", "cullface": f} for f in S.FACES}}]
            if st == 0:
                els += [dict({"from": [4, -.3, 4], "to": [12, 0, 12], "faces": {f: {"texture": "#r"} for f in S.FACES if f != "up"}}), dict({"from": [5, -.4, 5], "to": [11, -.3, 11], "faces": {"down": {"texture": "#g"}}}, **em)]
            elif st == 1:
                els += [dict({"from": [3, -1, 3], "to": [13, 0, 13], "faces": {f: {"texture": "#r"} for f in S.FACES if f != "up"}}), dict({"from": [4, -3, 4], "to": [12, -1, 12], "faces": {f: {"texture": "#g"} for f in S.FACES if f != "up"}}, **em),
                        dict({"from": [5.5, -4, 5.5], "to": [10.5, -3, 10.5], "faces": {f: {"texture": "#g"} for f in S.FACES if f != "up"}}, **em)]
            elif st == 2:
                els += [dict({"from": [.6, -.2, .6], "to": [15.4, 0, 15.4], "faces": {"down": {"texture": "#g"}}}, **em)]
            else:
                els += [dict({"from": [0, -1.6, 4], "to": [16, 0, 12], "faces": {f: {"texture": "#g"} for f in S.FACES if f != "up"}}, **em)]
            for e in els[1:]:                                    # (what hangs below the block needs its own place on the picture: worked out by the game it'd be off the edge)
                (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
                for f, q in e["faces"].items():
                    q["uv"] = [x0, z0, x1, z1] if f in ("up", "down") else [x0, 0, x1, max(1, y1 - y0)] if f in ("north", "south") else [z0, 0, z1, max(1, y1 - y0)]
            w(R + f"models/block/lh_light_{st}_{'on' if on else 'off'}.json", {"parent": "minecraft:block/block", "textures": tex, "elements": els})
    save(flat((206, 202, 192), 16, 4), "trim")
    for f in (False, True):
        n = "lh_light" + ("_flicker" if f else "")
        S.MADE[n] = "House Ceiling Light" + (" (Failing)" if f else "")
        src = json.load(open(R + "blockstates/office_troffer" + ("_flicker" if f else "") + ".json"))
        out = {}
        for key in src["variants"]:
            q = dict(x.split("=") for x in key.split(",") if "=" in x)
            st = int(q.get("style", 0))
            out[key] = {"model": f"backrooms:block/lh_light_{st if st < 4 else 0}_{'on' if q.get('lit', 'true') == 'true' else 'off'}"}
        w(R + f"blockstates/{n}.json", {"variants": out})
        w(R + f"items/{n}.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/lh_light_1_on"}})


def rails():
    """A banister that joins its neighbours, white with an oak rail; and the corners that make an opening an arch."""
    save(grain((168, 110, 60)), "oak")
    save(flat((238, 235, 228), 32, 4), "gloss")
    save(boards((126, 44, 34), 16, 6, .8), "oxblood")
    for n, t, rail, post in (("rail", "Banister", "oak", "gloss"), ("rail_red", "Dark Red Banister", "oxblood", "oxblood")):
        tex = {"r": "backrooms:block/lh/" + rail, "p": "backrooms:block/lh/" + post, "particle": "backrooms:block/lh/" + rail}
        bx = lambda a, b, m, skip=(): {"from": a, "to": b, "faces": {f: {"texture": m} for f in S.FACES if f not in skip}}
        w(R + f"models/block/lh_{n}_post.json", {"parent": "minecraft:block/block", "textures": tex, "elements": [bx([6.6, 0, 6.6], [9.4, 14.6, 9.4], "#p"), bx([6, 14.6, 6], [10, 16, 10], "#r")]})
        w(R + f"models/block/lh_{n}_arm.json", {"parent": "minecraft:block/block", "textures": tex, "elements": [bx([6.8, 13, 0], [9.2, 14.4, 6.6], "#r", ("south",)), bx([7, .8, 0], [9, 1.8, 6.6], "#p", ("south",))]
                                               + [bx([7.4, 1.8, z], [8.6, 13, z + 1.2], "#p", ("up", "down")) for z in (.6, 3.6)]})
        w(R + f"models/block/lh_{n}_item.json", {"parent": "minecraft:block/fence_inventory", "textures": {"texture": "backrooms:block/lh/" + rail}})
        w(R + f"items/lh_{n}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/lh_{n}_item"}})
        w(R + f"blockstates/lh_{n}.json", {"multipart": [{"apply": {"model": f"backrooms:block/lh_{n}_post"}}] + [{"when": {f: "true"}, "apply": turned(f"lh_{n}_arm", f)} for f in TURN]})
        S.MADE["lh_" + n] = t
    # fences: pickets with points, and red-brown boards laid flat
    save(boards((122, 58, 36), 16, 10, .6), "fence_red")
    for n, t, m in (("fence_white", "White Picket Fence", "gloss"), ("fence_red", "Red Wooden Fence", "fence_red")):
        tex = {"r": "backrooms:block/lh/" + m, "particle": "backrooms:block/lh/" + m}
        bx = lambda a, b: {"from": a, "to": b, "faces": {f: {"texture": "#r"} for f in S.FACES}}
        white = n == "fence_white"
        w(R + f"models/block/lh_{n}_post.json", {"parent": "minecraft:block/block", "textures": tex, "elements": [bx([6.6, 0, 6.6], [9.4, 14 if white else 16, 9.4])] + ([bx([7.2, 14, 7.2], [8.8, 15.4, 8.8])] if white else [])})
        arm = [bx([7.6, y, 0], [8.6, y + 1.4, 6.6]) for y in (3, 9.6)] + [e for z in (.8, 4) for e in (bx([6.8, .6, z], [7.6, 12.6, z + 2]), bx([6.8, 12.6, z + .5], [7.6, 13.8, z + 1.5]))] if white else [bx([7.4, y, 0], [8.6, y + 2.4, 6.6]) for y in (1, 4.6, 8.2, 11.8)]
        w(R + f"models/block/lh_{n}_arm.json", {"parent": "minecraft:block/block", "textures": tex, "elements": arm})
        w(R + f"models/block/lh_{n}_item.json", {"parent": "minecraft:block/fence_inventory", "textures": {"texture": "backrooms:block/lh/" + m}})
        w(R + f"items/lh_{n}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/lh_{n}_item"}})
        w(R + f"blockstates/lh_{n}.json", {"multipart": [{"apply": {"model": f"backrooms:block/lh_{n}_post"}}] + [{"when": {f: "true"}, "apply": turned(f"lh_{n}_arm", f)} for f in TURN]})
        S.MADE["lh_" + n] = t
    v = {}
    for k, n in enumerate(FINISH):
        els = []
        for q in range(8):                                                              # a quarter circle in eight steps, solid towards the west and the top
            x = 16 - (16 ** 2 - (q * 2 + 1) ** 2) ** .5
            els.append({"from": [0, q * 2, 0], "to": [round(max(.5, x), 2), q * 2 + 2, 16], "faces": {f: dict({"texture": "#a"}, **({"cullface": f} if f in ("north", "south", "west") else {})) for f in S.FACES}})
        els.append({"from": [0, 15.5, 0], "to": [16, 16, 16], "faces": {f: {"texture": "#a"} for f in S.FACES}})
        w(R + f"models/block/lh_arch_{n}.json", {"parent": "minecraft:block/block", "textures": {"a": "backrooms:block/lh/wall_" + n, "particle": "backrooms:block/lh/wall_" + n}, "elements": els})
        for f, y in (("west", 0), ("north", 90), ("east", 180), ("south", 270)):
            v[f"facing={f},paint={k}"] = dict({"model": "backrooms:block/lh_arch_" + n}, **({"y": y} if y else {}))
    w(R + "blockstates/lh_arch.json", {"variants": v})
    w(R + "items/lh_arch.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/lh_arch_cream"}})
    S.MADE["lh_arch"] = "Archway"


# ------------------------------------------------------------------------------------------------ doors
def doors():
    def leaf(n, c, fn):
        im = Image.new("RGBA", (128, 256), tuple(c) + (255,))
        d = ImageDraw.Draw(im)
        fn(d)
        a = np.asarray(im.resize((32, 64), Image.LANCZOS), float).copy()
        a[..., :3] += ((S.rng.random((64, 32)) - .5) * 5)[..., None]
        save(a[:32], n + "_top")
        save(a[32:], n + "_bottom")

    def panel(d, x0, y0, x1, y1, lo, hi):
        d.rectangle((x0, y0, x1, y1), outline=lo + (255,), width=5)
        d.line((x0, y1, x1, y1), fill=hi + (255,), width=4)
        d.line((x1, y0, x1, y1), fill=hi + (255,), width=4)
    knob = lambda d, c=(186, 152, 84): d.ellipse((104, 126, 120, 142), fill=c + (255,), outline=(90, 70, 40, 255), width=2)
    six = lambda d, lo, hi: [panel(d, x, y0, x + 40, y1, lo, hi) for x in (18, 70) for y0, y1 in ((14, 46), (58, 134), (150, 238))]
    leaf("door_white", (234, 231, 224), lambda d: [six(d, (196, 192, 184), (250, 249, 245)), knob(d)])
    leaf("door_oak", (158, 104, 58), lambda d: [[d.line((x, 0, x + (x * 7) % 9 - 4, 256), fill=(144, 92, 50, 255), width=2) for x in range(4, 128, 9)], six(d, (112, 70, 38), (180, 126, 74)), knob(d)])
    leaf("door_closet", (228, 224, 214), lambda d: [[d.line((14, y, 114, y), fill=(188, 184, 172, 255), width=3) for y in range(16, 242, 8) if not 124 < y < 142], knob(d, (200, 200, 196))])
    front = lambda d: [[d.rectangle((22 + 29 * a, 18 + 34 * b, 46 + 29 * a, 46 + 34 * b), fill=(250, 206, 122, 255), outline=(60, 38, 24, 255), width=3) for a in range(3) for b in range(2)],
                       panel(d, 20, 108, 58, 236, (62, 40, 26), (124, 86, 56)), panel(d, 70, 108, 108, 236, (62, 40, 26), (124, 86, 56)), knob(d), d.ellipse((107, 108, 117, 118), fill=(186, 152, 84, 255))]
    leaf("door_front", (92, 60, 40), front)
    leaf("door_glow", (255, 250, 226), lambda d: [six(d, (244, 226, 170), (255, 255, 250)), knob(d)])
    for n, t in (("white", "White Panel Door"), ("oak", "Oak Door"), ("closet", "Closet Door"), ("front", "House Front Door"), ("way_out", "House Front Door"), ("glow", "Glowing Door")):
        tx = "front" if n == "way_out" else n
        name, v = "lh_door_" + n, {}
        for half in ("lower", "upper"):
            for hinge in ("left", "right"):
                for op in (False, True):
                    b = "bottom" if half == "lower" else "top"
                    m = f"{name}_{b}_{hinge}{'_open' if op else ''}"
                    w(R + f"models/block/{m}.json", {"parent": f"minecraft:block/door_{b}_{hinge}{'_open' if op else ''}", "textures": {"top": f"backrooms:block/lh/door_{tx}_top", "bottom": f"backrooms:block/lh/door_{tx}_bottom"}})
                    for f, y in (("east", 0), ("south", 90), ("west", 180), ("north", 270)):
                        q = (y + (0 if not op else 90 if hinge == "left" else 270)) % 360
                        v[f"facing={f},half={half},hinge={hinge},open={str(op).lower()}"] = dict({"model": "backrooms:block/" + m}, **({"y": q} if q else {}))
        w(R + f"blockstates/{name}.json", {"variants": v})
        im = Image.new("RGBA", (32, 64))
        for k, h in enumerate(("top", "bottom")):
            im.paste(Image.open(S.B + f"door_{tx}_{h}.png").convert("RGBA"), (0, 32 * k))
        ic = Image.new("RGBA", (32, 32))
        ic.paste(im.resize((16, 32), Image.LANCZOS), (8, 0))
        ic.save(R + f"textures/item/{name}.png")
        w(R + f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "backrooms:item/" + name}})
        w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/" + name}})
        S.MADE[name] = t


def false_doors():
    """A door in a wall that stays a wall: opened, there is brick behind it."""
    im = Image.new("RGB", (N, N), (120, 112, 102))
    d = ImageDraw.Draw(im)
    for y in range(0, N, 8):
        for x in range(-8 if y % 16 else 0, N, 16):
            v = int(RN.integers(-14, 14))
            d.rectangle((x + 1, y + 1, x + 14, y + 6), fill=(124 + v, 72 + v // 2, 58 + v // 2))
    br = np.asarray(im, float) + ((RN.random((N, N)) - .5) * 14)[..., None]
    a = br.copy(); a[:4] = (236, 233, 226); a[:, :4] = a[:, -4:] = (236, 233, 226)
    save(a, "bricked_top")
    a = br.copy(); a[:, :4] = a[:, -4:] = (236, 233, 226)
    save(a, "bricked_bottom")
    parts = []
    for hi, t in ((True, "top"), (False, "bottom")):
        face("lh_false_brick_" + t, "backrooms:block/lh/bricked_" + t)
        for k, n in enumerate(("white", "closet", "oak", "front")):
            face(f"lh_false_{n}_{t}", f"backrooms:block/lh/door_{n}_{t}")
            for q in TURN:
                parts.append({"when": {"facing": q, "kind": str(k), "high": str(hi).lower(), "open": "false"}, "apply": turned(f"lh_false_{n}_{t}", q)})
        for q in TURN:
            parts.append({"when": {"facing": q, "high": str(hi).lower(), "open": "true"}, "apply": turned("lh_false_brick_" + t, q)})
    for k, n in enumerate(FINISH):
        for hi in (False, True):
            for q in TURN:
                for f in TURN:
                    if f != q:
                        parts.append({"when": {"facing": q, "back": str(k), "high": str(hi).lower()}, "apply": turned(f"lh_side_{n}" + ("" if hi else "_base"), f)})
    parts.append({"apply": {"model": "backrooms:block/lh_wall_caps"}})
    w(R + "blockstates/lh_false.json", {"multipart": parts})
    w(R + "items/lh_false.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/lh_door_white"}})
    S.MADE["lh_false"] = "Door to Nothing"


# ------------------------------------------------------------------------------------------------ objects
def upside(els, h):
    """The same thing hung from the ceiling by its feet."""
    out = []
    for e in els:
        f = dict(e, a=[e["a"][0], 16 * h - e["b"][1], e["a"][2]], b=[e["b"][0], 16 * h - e["a"][1], e["b"][2]])
        if e["rot"]:
            f["rot"] = (e["rot"][0], e["rot"][1], [e["rot"][2][0], 16 * h - e["rot"][2][1], e["rot"][2][2]])
        out.append(f)
    return out


def textures():
    for n, c, g in (("cloth_brown", (112, 78, 54), 14), ("cloth_grey", (96, 98, 104), 12), ("cloth_green", (92, 104, 78), 12), ("leather", (38, 30, 28), 6), ("quilt", (178, 142, 122), 12), ("quilt2", (96, 116, 146), 12), ("sheet", (234, 230, 220), 6),
                    ("steel", (168, 170, 172), 6), ("brass", (178, 146, 80), 8), ("black", (22, 22, 24), 5), ("enamel", (240, 240, 236), 3), ("china", (232, 236, 236), 3), ("counter", (120, 112, 104), 16), ("butcher", (196, 146, 88), 10),
                    ("shade", (252, 226, 164), 5), ("shade_off", (206, 194, 166), 5), ("bulb", (255, 244, 212), 2), ("fire_box", (20, 18, 18), 8), ("green", (44, 92, 52), 22), ("green2", (34, 74, 44), 22), ("pot", (166, 92, 62), 8), ("soil", (64, 46, 34), 12),
                    ("wicker", (182, 146, 96), 26), ("red", (178, 34, 38), 6), ("yellow", (236, 196, 60), 5), ("cake", (240, 214, 214), 5), ("water", (150, 190, 200), 5), ("mirror", (176, 190, 196), 4), ("card", (182, 142, 94), 10), ("towel", (150, 172, 178), 14),
                    ("brick", (124, 78, 62), 16), ("pillow", (222, 214, 198), 8), ("rope", (150, 28, 38), 10), ("fish", (120, 112, 88), 16), ("balloon_r", (206, 48, 52), 4), ("balloon_b", (60, 104, 184), 4), ("balloon_y", (240, 204, 70), 4), ("lavender", (150, 140, 170), 8)):
        save(flat(c, 32, g), n)
    save(boards((150, 98, 54), 16, 6, .85), "oak_wood")
    save(grain((74, 42, 26)), "mahogany")
    save(wall("stone"), "hearth")

    def cab(c, lo, hi):
        def f(d, W, H):
            d.rectangle((0, 0, W, H), fill=c)
            d.rectangle((W * .06, H * .05, W * .94, H * .95), outline=lo, width=3)
            d.rectangle((W * .18, H * .17, W * .82, H * .83), outline=lo, width=4)
            d.line((W * .18, H * .83, W * .82, H * .83), fill=hi, width=3)
            d.ellipse((W * .84, H * .2, W * .9, H * .26), fill=(190, 178, 150))
        return f
    draw("cab_white", (232, 230, 224), cab((232, 230, 224), (196, 194, 188), (250, 249, 246)))
    draw("cab_oak", (176, 116, 62), cab((176, 116, 62), (126, 78, 40), (204, 148, 90)))
    draw("oven", (238, 238, 234), lambda d, W, H: [d.rectangle((W * .1, H * .3, W * .9, H * .78), fill=(26, 26, 30)), d.rectangle((W * .1, H * .2, W * .9, H * .24), fill=(160, 160, 160)), [d.ellipse((W * (.12 + k * .18), H * .05, W * (.2 + k * .18), H * .13), fill=(40, 40, 42)) for k in range(5)]])
    draw("hob", (30, 30, 32), lambda d, W, H: [d.ellipse((W * x, H * y, W * (x + .34), H * (y + .34)), outline=(96, 90, 88), width=4) for x in (.1, .56) for y in (.1, .56)])
    draw("washer", (236, 236, 232), lambda d, W, H: [d.ellipse((W * .2, H * .28, W * .8, H * .88), fill=(150, 154, 160)), d.ellipse((W * .27, H * .35, W * .73, H * .81), fill=(34, 40, 48)), d.rectangle((W * .06, H * .05, W * .5, H * .16), fill=(206, 206, 202)), d.ellipse((W * .74, H * .05, W * .86, H * .17), fill=(120, 122, 126))])
    draw("dryer", (236, 236, 232), lambda d, W, H: [d.rectangle((W * .16, H * .28, W * .84, H * .84), outline=(176, 176, 172), width=6), d.rectangle((W * .74, H * .5, W * .8, H * .62), fill=(120, 122, 126)), d.ellipse((W * .74, H * .05, W * .86, H * .17), fill=(120, 122, 126))])
    draw("fridge_note", (240, 238, 230), lambda d, W, H: [d.rectangle((W * .2, H * .2, W * .7, H * .75), fill=(250, 244, 180)), [d.line((W * .27, H * y, W * .62, H * y), fill=(80, 80, 90), width=4) for y in (.34, .46, .58)]])
    draw("screen_off", (14, 15, 17), lambda d, W, H: d.polygon((0, 0, W * .4, 0, 0, H * .6), fill=(26, 28, 31)))
    draw("screen_menu", (24, 34, 96), lambda d, W, H: [d.text((W * .5, H * .2), "MAIN MENU", font=S.font(H * .13), fill=(244, 240, 210), anchor="mm")] + [d.text((W * .3, H * (.42 + .16 * k)), t, font=S.font(H * .1), fill=(250, 226, 120) if k == 0 else (210, 214, 236), anchor="lm") for k, t in enumerate(("> PLAY AGAIN", "  CHAPTERS", "  STAY"))])
    draw("price", (252, 250, 240), lambda d, W, H: [d.rectangle((W * .03, H * .05, W * .97, H * .95), outline=(190, 40, 40), width=int(H * .05)), d.text((W * .5, H * .52), "$ 1999", font=S.font(H * .5), fill=(190, 40, 40), anchor="mm")])
    draw("yellow_fruit", (232, 196, 64), lambda d, W, H: d.ellipse((W * .2, H * .15, W * .45, H * .35), fill=(246, 222, 130)))
    draw("screen_blue", (206, 220, 240), lambda d, W, H: [d.rectangle((W * .1, H * .12, W * .9, H * .3), fill=(226, 234, 246)), d.rectangle((W * .4, H * .4, W * .62, H * .8), fill=(246, 248, 250))])
    st = (RN.random((4 * 32, 32)) * 190 + 30)[..., None].repeat(3, 2)                     # four frames of snow
    save(st, "screen_snow")
    json.dump({"animation": {"frametime": 2}}, open(S.B + "screen_snow.png.mcmeta", "w"))
    fl = np.zeros((8 * 32, 32, 3))
    for k in range(8):
        im = Image.new("RGB", (32, 32), (22, 14, 12))
        d = ImageDraw.Draw(im)
        for x in range(3, 29, 4):
            h = 9 + int(RN.integers(0, 14))
            d.polygon((x - 4, 32, x + 4, 32, x + int(RN.integers(-2, 3)), 32 - h), fill=(226, 104 + int(RN.integers(0, 50)), 30))
            d.polygon((x - 2, 32, x + 2, 32, x, 32 - h // 2), fill=(254, 218, 110))
        fl[k * 32:(k + 1) * 32] = np.asarray(im.filter(ImageFilter.GaussianBlur(.6)), float)
    save(fl, "fire")
    json.dump({"animation": {"frametime": 3, "interpolate": True}}, open(S.B + "fire.png.mcmeta", "w"))

    def scene(sky, hill, sun):
        def f(d, W, H):
            d.rectangle((0, 0, W, H), fill=(234, 230, 220))
            d.rectangle((W * .12, H * .14, W * .88, H * .86), fill=sky)
            d.ellipse((W * sun, H * .24, W * (sun + .14), H * .38), fill=(250, 236, 200))
            d.polygon((W * .12, H * .62, W * .4, H * .46, W * .66, H * .6, W * .88, H * .5, W * .88, H * .86, W * .12, H * .86), fill=hill)
        return f
    draw("art_1", (234, 230, 220), scene((172, 160, 190), (92, 96, 120), .6))
    draw("art_2", (234, 230, 220), scene((222, 190, 140), (120, 104, 62), .24))
    draw("art_3", (234, 230, 220), lambda d, W, H: [d.rectangle((W * .2, H * .2, W * .8, H * .8), fill=(214, 206, 186)), d.rectangle((W * .4, H * .42, W * .6, H * .7), fill=(140, 96, 70)), d.polygon((W * .36, H * .42, W * .5, H * .3, W * .64, H * .42), fill=(96, 62, 50))])
    draw("art_same", (234, 230, 220), lambda d, W, H: [d.rectangle((W * .14, H * .16, W * .86, H * .84), fill=(196, 180, 152)), d.rectangle((W * .14, H * .62, W * .86, H * .84), fill=(168, 150, 122)), d.rectangle((W * .44, H * .34, W * .58, H * .66), fill=(238, 220, 160))])
    draw("family", (60, 42, 30), lambda d, W, H: [d.rectangle((W * .1, H * .1, W * .9, H * .9), fill=(176, 172, 160))] + [[d.ellipse((W * (x - .07), H * y, W * (x + .07), H * (y + .17)), fill=(150, 146, 136)), d.rectangle((W * (x - .1), H * (y + .17), W * (x + .1), H * .9), fill=(120, 116, 110))] for x, y in ((.28, .3), (.5, .24), (.72, .42))])
    draw("banner", (0, 0, 0, 0), lambda d, W, H: [[d.polygon((W * k / 8, H * .1, W * (k + 1) / 8, H * .1, W * (k + .5) / 8, H * .7), fill=((206, 48, 52), (60, 104, 184), (240, 204, 70), (70, 150, 90))[k % 4] + (255,)) for k in range(8)], d.line((0, H * .1, W, H * .1), fill=(240, 240, 236, 255), width=5)], size=(128, 32))
    draw("card_model", (250, 248, 242), lambda d, W, H: [d.text((W * .5, H * .24), "MODEL HOME", font=S.font(H * .2), fill=(40, 60, 80), anchor="mm"), d.text((W * .5, H * .52), "please do not", font=S.font(H * .15), fill=(60, 60, 60), anchor="mm"), d.text((W * .5, H * .74), "live here", font=S.font(H * .15), fill=(60, 60, 60), anchor="mm")], size=(96, 64))
    draw("stop", (170, 26, 26), lambda d, W, H: d.text((W * .5, H * .5), "STOP", fill=(240, 236, 228), anchor="mm", font=S.font(H * .8)), size=(112, 48))
    draw("garage_glass", (222, 220, 212), lambda d, W, H: [[d.rectangle((W * (.06 + .24 * k), H * (.16 + .34 * r), W * (.24 + .24 * k), H * (.44 + .34 * r)), fill=(44, 50, 54)) for k in range(4) for r in range(2)], d.line((0, H * .02, W, H * .02), fill=(176, 174, 166), width=6)])
    draw("garage_door", (222, 220, 212), lambda d, W, H: [[d.line((0, H * y, W, H * y), fill=(176, 174, 166), width=6) for y in (.02, .5)], [d.rectangle((W * .12, H * (y + .1), W * .88, H * (y + .4)), outline=(196, 194, 186), width=4) for y in (0, .5)]])
    draw("slider", (200, 206, 208), lambda d, W, H: [d.rectangle((0, 0, W, H), fill=(230, 228, 222)), d.rectangle((W * .08, H * .05, W * .92, H * .95), fill=(14, 18, 28)), d.polygon((W * .1, H * .08, W * .5, H * .08, W * .1, H * .6), fill=(34, 40, 54))], size=(64, 128))
    draw("dial", (232, 230, 222), lambda d, W, H: [d.ellipse((W * .2, H * .2, W * .8, H * .8), fill=(210, 206, 194), outline=(130, 126, 116), width=5), d.line((W * .5, H * .5, W * .66, H * .3), fill=(180, 40, 30), width=6)])


def sofa(c, wide=32):
    return [el(0, 1.6, 2, wide, 7, 16, c), el(0, 7, 11.4, wide, 14.6, 16, c), el(0, 7, 2, 3, 10.6, 11.4, c), el(wide - 3, 7, 2, wide, 10.6, 11.4, c)] + [el(3.1 + k * (wide - 6.2) / 2, 7, 2.4, 3.1 + (k + 1) * (wide - 6.2) / 2 - .3, 8.8, 11.4, c) for k in range(2)] \
        + [el(x, 0, z, x + 1.4, 1.6, z + 1.4, "mahogany") for x in (.6, wide - 2) for z in (2.6, 14)]


def legs(x0, z0, x1, z1, h, m, t=1.4):
    return [el(x, 0, z, x + t, h, z + t, m) for x in (x0, x1 - t) for z in (z0, z1 - t)]


def lamp(x, y, z, on, r=3.4, h=4.6):
    return cyl(x, z, 1.7, y, y + .8, "brass") + [el(x - .4, y + .8, z - .4, x + .4, y + 5, z + .4, "brass")] + [dict(e, glow=12 if on else 0) for e in cyl(x, z, r, y + 4.6, y + 4.6 + h, "shade" if on else "shade_off")]


def props():
    onoff = ((True, "", ""), (False, "_off", " (Off)"))
    # ---- sitting
    for n, t, c in (("brown", "Brown", "cloth_brown"), ("grey", "Grey", "cloth_grey"), ("green", "Green", "cloth_green")):
        prop("sofa_" + n, t + " Couch", sofa(c), group="sofa")
        prop("armchair_" + n, t + " Armchair", [el(1, 1.6, 2, 15, 7.4, 15, c), el(1, 7.4, 11, 15, 16, 15, c), el(1, 7.4, 2, 3.4, 10.8, 11, c), el(12.6, 7.4, 2, 15, 10.8, 11, c)] + legs(1.4, 2.4, 14.6, 14.6, 1.6, "mahogany"), group="sofa")
    prop("recliner", "Leather Recliner", cyl(8, 8, 5, 0, 1, "mahogany") + [el(7, 1, 7, 9, 4, 9, "black"), el(1.6, 4, 2, 14.4, 8, 13.6, "leather"), el(2, 8, 11, 14, 21, 14.4, "leather", rot=("x", 12, [8, 8, 12.6])), el(.8, 8, 3, 2.6, 11, 11, "leather"), el(13.4, 8, 3, 15.2, 11, 11, "leather")], group="sofa")
    prop("rocker", "Rocking Chair", [el(2, .6, 1, 3, 1.6, 15, "black"), el(13, .6, 1, 14, 1.6, 15, "black"), el(2, 7, 2, 14, 8, 13, "black"), el(2, 21, 13, 14, 23, 14, "black")] + legs(2, 2.6, 14, 13, 7, "black", 1) + [el(x, 8, 13.1, x + .8, 21, 13.8, "black") for x in (2, 4.8, 7.6, 10.4, 13.2)] + [el(3.4, 8, 10, 12.6, 14, 12.8, "pillow", rot=("x", 10, [8, 8, 12]))], group="chair")
    prop("chair", "Dining Chair", legs(2, 2, 14, 14, 7.4, "oak_wood", 1.2) + [el(2, 7.4, 2, 14, 8.6, 14, "oak_wood"), el(2, 8.6, 12.8, 3.2, 19, 14, "oak_wood"), el(12.8, 8.6, 12.8, 14, 19, 14, "oak_wood"), el(3.2, 16, 13, 12.8, 18.6, 13.8, "oak_wood"), el(3.2, 12, 13, 12.8, 13.6, 13.8, "oak_wood")], group="chair")
    prop("chair_carved", "Old Side Chair", legs(2, 2, 14, 14, 7.4, "mahogany", 1.2) + [el(2, 7.4, 2, 14, 8.8, 14, "red"), el(2, 8.8, 12.8, 3.2, 18, 14, "mahogany"), el(12.8, 8.8, 12.8, 14, 18, 14, "mahogany"), el(2.6, 15, 12.9, 13.4, 19, 13.9, "mahogany"), el(7, 8.8, 13, 9, 15, 13.8, "mahogany")], group="chair")
    prop("chair_wicker", "Wicker Chair", [el(1.6, 0, 2.6, 14.4, 7, 14, "wicker"), el(1.6, 7, 11, 14.4, 18, 14, "wicker"), el(1.6, 7, 2.6, 3.4, 11, 11, "wicker"), el(12.6, 7, 2.6, 14.4, 11, 11, "wicker"), el(3.4, 7, 2.8, 12.6, 8.6, 11, "pillow")], group="chair")
    # ---- living room
    prop("coffee_table", "Coffee Table", [el(0, 6.4, 1, 32, 8, 15, "oak_wood"), el(2, 2.4, 3, 30, 3.2, 13, "oak_wood")] + legs(1, 2, 31, 14, 6.4, "oak_wood", 1.8), group="low")
    for on, s, t in onoff:
        prop("side_lamp" + s, "Side Table with a Lamp" + t, legs(2, 2, 14, 14, 9, "mahogany", 1.2) + [el(1.4, 9, 1.4, 14.6, 10.2, 14.6, "mahogany"), el(2.6, 3, 2.6, 13.4, 3.8, 13.4, "mahogany")] + lamp(8, 10.2, 8, on, 4.4, 6), light=11 if on else 0, group="lamp")
        prop("floor_lamp" + s, "Floor Lamp" + t, cyl(8, 8, 4, 0, .9, "brass") + [el(7.5, .9, 7.5, 8.5, 23, 8.5, "brass")] + [dict(e, glow=12 if on else 0) for e in cyl(8, 8, 5.4, 22, 29, "shade" if on else "shade_off")], light=12 if on else 0, group="lamp")
        prop("sconce" + s, "Wall Lamp" + t, [el(6.4, 3, 14.6, 9.6, 9, 16, "brass"), el(7.4, 5, 11, 8.6, 6, 14.6, "brass")] + [dict(e, glow=12 if on else 0) for e in cyl(8, 11, 2.6, 6, 11, "shade" if on else "shade_off")], solid=False, light=10 if on else 0, group="lamp")
        prop("chandelier" + s, "Dining Room Light" + t, [el(7.6, 9, 7.6, 8.4, 16, 8.4, "brass"), el(2, 8.4, 7.6, 14, 9.2, 8.4, "brass"), el(7.6, 8.4, 2, 8.4, 9.2, 14, "brass")] + [dict(e, glow=13 if on else 0) for x, z in ((2.6, 8), (13.4, 8), (8, 2.6), (8, 13.4)) for e in cyl(x, z, 2.2, 5, 8.6, "bulb" if on else "shade_off")], solid=False, light=13 if on else 0, group="lamp")
        prop("fireplace" + ("" if on else "_cold"), "Stone Fireplace" + ("" if on else " (Cold)"), [el(0, 0, 6, 10, 32, 16, "hearth"), el(38, 0, 6, 48, 32, 16, "hearth"), el(10, 16, 6, 38, 32, 16, "hearth"), el(10, 0, 13, 38, 16, 16, "fire_box"), el(0, 0, 1, 48, 1.4, 6, "hearth"), el(-0, 18, 3, 48, 20, 6, "mahogany"), el(14, 0, 9, 34, 2.4, 12, "mahogany")]
             + ([el(12, 2, 10.4, 36, 14, 10.5, "fire", only="north", glow=14)] if on else []), light=13 if on else 0, group="fire")
    prop("tv_stand", "TV on a Stand (Off)", [el(0, 0, 4, 32, 8, 16, "mahogany"), el(12, 8, 9, 20, 9, 14, "black"), el(1, 9, 10.6, 31, 26, 12, "black", north="screen_off")], group="tv")
    prop("tv_stand_on", "TV on a Stand", [el(0, 0, 4, 32, 8, 16, "mahogany"), el(12, 8, 9, 20, 9, 14, "black"), el(1, 9, 10.6, 31, 26, 12, "black", north="screen_blue", glow=12)], light=9, group="tv")
    crt = lambda on: legs(2, 2, 14, 14, 7.4, "mahogany", 1.2) + [el(1, 7.4, 1.6, 15, 8.6, 15, "red"), el(1.4, 8.6, 2, 14.6, 20, 9, "black", north="screen_snow" if on else "screen_off", **(dict(glow=12) if on else {})), el(3, 9.4, 9, 13, 18.6, 15, "black")]
    prop("tv_old", "Old TV on a Chair (Off)", crt(False), group="tv")
    prop("tv_old_on", "Old TV on a Chair", crt(True), light=8, group="tv")
    prop("speaker", "Tower Speaker", [el(4, 0, 4, 12, 26, 15, "black")] + [e for y in (7, 14, 21) for e in [el(5.4, y - 2.6, 3.7, 10.6, y + 2.6, 4, "cloth_grey"), el(7, y - 1, 3.5, 9, y + 1, 3.8, "steel")]], group="low")
    prop("bookcase", "Bookcase", [el(0, 0, 6, 1, 32, 16, "oak_wood"), el(15, 0, 6, 16, 32, 16, "oak_wood"), el(1, 0, 15, 15, 32, 16, "oak_wood")] + [el(1, y, 6, 15, y + 1, 15, "oak_wood") for y in (0, 8, 16, 24, 31)] + [el(1.4 + k * 2.1, y + 1, 8, 3.2 + k * 2.1, y + 6 + (k * 5 + y) % 2, 14, ("red", "cloth_green", "quilt2", "leather", "pillow")[(k + y // 8) % 5]) for y in (0, 8, 16, 24) for k in range(6) if (k * 7 + y) % 11 != 3], group="low")
    tree = [el(7, 0, 7, 9, 6, 9, "mahogany")]
    for k, (y, r) in enumerate(((4, 7.6), (9, 6.8), (14, 5.8), (19, 4.6), (24, 3.2), (28, 1.8))):
        tree += cyl(8, 8, r, y, y + 3.4, "green" if k % 2 else "green2") + cyl(8, 8, r * .72, y + 3.4, y + 5, "green2")
        for q in range(4):
            a = k * .9 + q * 1.571
            tree.append(el(8 + r * .93 * np.cos(a) - .5, y + .8, 8 + r * .93 * np.sin(a) - .5, 8 + r * .93 * np.cos(a) + .5, y + 1.8, 8 + r * .93 * np.sin(a) + .5, ("balloon_r", "balloon_y", "balloon_b", "bulb")[(k + q) % 4], glow=13))
    prop("xmas_tree", "Christmas Tree", tree + [el(7.2, 31, 7.2, 8.8, 32, 8.8, "yellow", glow=14)], light=9, group="tree")
    gift = lambda x, z, s, c, b: [el(x, 0, z, x + s, s * .7, z + s, c), el(x + s * .42, .02, z - .05, x + s * .58, s * .7 + .1, z + s + .05, b)]
    prop("presents", "Presents", gift(1, 2, 7, "balloon_r", "yellow") + gift(9, 5, 6, "balloon_b", "bulb") + gift(3, 10, 5, "green", "balloon_r"), group="low")
    # ---- pictures and other things on walls
    for k, t in (("1", "Picture of Some Hills"), ("2", "Picture of a Field"), ("3", "Picture of a House"), ("same", "Picture of the Room You're In"), ("family", "Family Portrait")):
        prop("picture_" + k, t, [el(1.6, 3, 15, 14.4, 14, 16, "mahogany", north="family" if k == "family" else "art_" + k)], solid=False, group="picture")
    prop("fish", "Mounted Fish", [el(2, 6, 14, 12, 10, 15.4, "fish"), el(12, 5, 14.4, 15, 11, 15, "fish"), el(5, 10, 14.4, 9, 11.6, 15, "fish"), el(3, 8, 13.8, 3.8, 8.8, 14, "black"), el(4, 5, 15.4, 12, 11, 16, "oak_wood")], solid=False, group="picture")
    prop("mirror", "Hall Mirror", [el(2, 0, 15, 14, 26, 16, "brass", north="brass"), el(3, 1, 14.9, 13, 25, 15, "mirror")], solid=False, group="picture")
    prop("clock", "Wall Clock", [dict(e) for e in [el(4, 4, 15, 12, 12, 16, "mahogany", north="dial")]], solid=False, group="clock")
    prop("thermostat", "House Thermostat", [el(6, 6, 15.2, 10, 10, 16, "enamel", north="dial")], solid=False, group="picture")
    prop("doorbell", "Doorbell", [el(7, 5, 15.4, 9, 9, 16, "brass"), el(7.5, 6.4, 15.1, 8.5, 7.4, 15.4, "bulb", glow=10)], solid=False, light=1, group="doorbell")
    prop("phone", "Wall Phone", [el(5, 3, 14, 11, 13, 16, "pillow"), el(4.6, 4, 12.8, 6.6, 13, 14, "pillow"), el(7.4, 4.4, 13.8, 10.4, 8.6, 14, "steel"), el(5.2, 0, 14.4, 5.8, 4, 15, "pillow")], solid=False, group="phone")
    # ---- kitchen
    for c, t in (("white", "White"), ("oak", "Oak")):
        top = "butcher" if c == "white" else "counter"
        base_ = [el(0, 0, 4, 16, 1.6, 16, "black"), el(0, 1.6, 3, 16, 13.4, 16, "cab_" + c, north="cab_" + c), el(0, 13.4, 2, 16, 15, 16, top)]
        prop("counter_" + c, t + " Kitchen Counter", base_, group="counter")
        prop("sink_" + c, t + " Kitchen Sink", base_ + [el(2.6, 15, 4, 13.4, 15.1, 12.6, "steel"), el(3.4, 15.1, 4.8, 12.6, 15.2, 11.8, "black"), el(7.4, 15, 13, 8.6, 21, 14.2, "steel"), el(7.4, 20, 8, 8.6, 21, 13, "steel")], group="sink")
        prop("cupboard_" + c, t + " Wall Cupboard", [el(0, 0, 8.6, 16, 14, 16, "cab_" + c, north="cab_" + c)], solid=True, group="cupboard")
        prop("island_" + c, t + " Kitchen Island", [el(0, 0, 1, 32, 13.4, 15, "cab_" + c), el(0, 13.4, 0, 32, 15, 16, top)], group="counter")
    prop("stove", "Kitchen Stove", [el(0, 0, 3, 16, 14, 16, "enamel", north="oven"), el(0, 14, 3, 16, 14.6, 16, "enamel", up="hob"), el(0, 14.6, 14.4, 16, 19, 16, "enamel")], group="stove")
    prop("fridge", "House Fridge", [el(.4, 0, 3, 15.6, 31, 16, "enamel"), el(.6, .8, 2.2, 15.4, 20, 3, "enamel"), el(.6, 20.8, 2.2, 15.4, 30.6, 3, "enamel"), el(1.4, 11, 1.2, 2.2, 19, 2.2, "steel"), el(1.4, 21.6, 1.2, 2.2, 27, 2.2, "steel"), el(7, 22, 2, 12, 28, 2.2, "fridge_note")], group="fridge")
    prop("microwave", "Microwave on the Counter", [el(0, 0, 4, 16, 1.6, 16, "black"), el(0, 1.6, 3, 16, 13.4, 16, "cab_white"), el(0, 13.4, 2, 16, 15, 16, "butcher"), el(1.4, 15, 5, 14.6, 23, 15, "black", north="screen_off")], group="counter")
    # ---- dining room
    prop("table", "Dining Table", [el(0, 11.6, 0, 32, 13, 32, "oak_wood")] + legs(1.4, 1.4, 30.6, 30.6, 11.6, "oak_wood", 2), group="table")
    prop("table_set", "Dining Table, Laid", [el(0, 11.6, 0, 32, 13, 32, "mahogany")] + legs(1.4, 1.4, 30.6, 30.6, 11.6, "mahogany", 2) + [e for x, z in ((8, 6), (24, 6), (8, 26), (24, 26)) for e in [el(x - 3, 13, z - 3, x + 3, 13.4, z + 3, "china"), el(x + 4, 13, z - 2, x + 4.5, 13.2, z + 2, "steel")]], group="table")
    prop("china_cabinet", "China Cabinet", [el(0, 0, 5, 32, 12, 16, "mahogany"), el(0, 12, 8, 1.4, 32, 16, "mahogany"), el(30.6, 12, 8, 32, 32, 16, "mahogany"), el(1.4, 12, 15, 30.6, 32, 16, "mahogany"), el(0, 30.6, 7, 32, 32, 16, "mahogany"), el(1.4, 21, 8.6, 30.6, 21.8, 15, "mahogany")] + [el(3 + k * 5, y, 12.6, 6.6 + k * 5, y + 4.4, 13.2, "china") for y in (12, 21.8) for k in range(6)], group="low")
    prop("sliding_door", "Sliding Glass Door", [el(0, 0, 14, 32, 32, 16, "gloss", north="slider"), el(15, 0, 13.4, 17, 32, 14, "gloss"), el(17.6, 12, 13, 18.4, 18, 13.4, "steel")], solid=True, group="picture")
    # ---- bedroom
    for c, t in (("quilt", "Bed"), ("quilt2", "Blue Bed")):
        prop("bed_" + ("pink" if c == "quilt" else "blue"), t, [el(0, 2, 1, 32, 6, 32, "oak_wood"), el(.4, 6, 1.4, 31.6, 10, 31, "sheet"), el(0, 5, 1, 32, 10.6, 22, c), el(0, 0, 31, 32, 16, 32, "oak_wood"), el(2, 10, 24, 15, 12.6, 30.6, "pillow"), el(17, 10, 24, 30, 12.6, 30.6, "pillow")] + legs(.2, 1.2, 31.8, 31.8, 2, "oak_wood", 2), group="bed")
    prop("mattress", "Bare Mattress", [el(0, 0, 0, 16, 3.6, 32, "sheet"), el(2, 3.6, 25, 14, 5.4, 31, "lavender")], group="bed")
    prop("dresser", "Dresser with a Mirror", [el(0, 0, 4, 32, 14, 16, "oak_wood"), el(5, 14, 14.6, 27, 31, 15.6, "oak_wood"), el(6.4, 15, 14.4, 25.6, 29.6, 14.6, "mirror")] + [e for y in (1.4, 5.6, 9.8) for x in (1, 16.4) for e in [el(x, y, 3.6, x + 14.6, y + 3.6, 4, "oak_wood"), el(x + 6.6, y + 1.4, 3.1, x + 8, y + 2.2, 3.6, "brass")]], group="drawers")
    prop("wardrobe", "Wardrobe", [el(0, 0, 4, 32, 31.6, 16, "mahogany")] + [e for x in (.8, 16.4) for e in [el(x, 1.4, 3.6, x + 14.8, 30.4, 4, "mahogany")]] + [el(14, 14, 3, 14.8, 18, 3.6, "brass"), el(17.2, 14, 3, 18, 18, 3.6, "brass")], group="low")
    prop("crib", "Crib", [el(0, 4, 1, 32, 6, 15, "gloss"), el(1, 6, 2, 31, 8, 14, "sheet"), el(0, 17, 1, 32, 18, 2, "gloss"), el(0, 17, 14, 32, 18, 15, "gloss")] + legs(0, 1, 32, 15, 18, "gloss", 1.2) + [el(x, 6, z, x + .7, 17, z + .7, "gloss") for z in (1.2, 14.2) for x in np.arange(3, 30, 3.2)], group="low")
    # ---- bathroom
    prop("toilet", "Toilet", [el(5, 0, 5, 11, 5, 13, "china"), el(3.6, 5, 2, 12.4, 7.4, 12, "china"), el(3.4, 7.4, 1.8, 12.6, 8.2, 12, "enamel"), el(2.6, 6, 12, 13.4, 16, 16, "china"), el(4, 13, 11.6, 6, 13.8, 12, "steel")], group="toilet")
    prop("bathtub", "Bathtub", [el(0, 0, 0, 32, 1.6, 16, "china"), el(0, 1.6, 0, 32, 9.6, 1.6, "china"), el(0, 1.6, 14.4, 32, 9.6, 16, "china"), el(0, 1.6, 1.6, 1.6, 9.6, 14.4, "china"), el(30.4, 1.6, 1.6, 32, 9.6, 14.4, "china"), el(30, 12, 7, 31.4, 13.2, 9, "steel"), el(28, 11.6, 7.4, 30, 12.6, 8.6, "steel"), el(30.8, 9.6, 7.4, 32, 13, 8.6, "steel")], group="sink")
    prop("vanity", "Bathroom Sink", [el(1, 0, 4, 15, 12, 16, "cab_white", north="cab_white"), el(.4, 12, 3, 15.6, 13.6, 16, "china"), el(4, 13.6, 5, 12, 13.7, 11, "water"), el(7.4, 13.6, 13, 8.6, 17, 14, "steel"), el(7.4, 16, 9.6, 8.6, 17, 13, "steel"), el(1.6, 19, 15.4, 14.4, 32, 16, "mirror")], group="sink")
    prop("towels", "Towel Rail", [el(1, 10, 13.6, 15, 10.8, 14.4, "steel"), el(1, 10, 14.4, 1.8, 10.8, 16, "steel"), el(14.2, 10, 14.4, 15, 10.8, 16, "steel"), el(3, 1, 13.2, 11, 11.2, 14.8, "towel")], solid=False, group="picture")
    # ---- laundry and basement
    prop("washer", "House Washing Machine", [el(.4, 0, 2, 15.6, 15, 16, "enamel", north="washer")], group="washer")
    prop("dryer", "House Dryer", [el(.4, 0, 2, 15.6, 15, 16, "enamel", north="dryer")], group="washer")
    prop("laundry_sink", "Laundry Sink", legs(1, 3, 15, 15, 7, "steel", 1) + [el(.6, 7, 2, 15.4, 14, 16, "enamel"), el(2, 14, 3.6, 14, 14.1, 13, "black"), el(7.4, 14, 14, 8.6, 19, 15, "steel"), el(7.4, 18, 9, 8.6, 19, 14, "steel")], group="sink")
    prop("water_heater", "Water Heater", cyl(8, 8, 6.4, 0, 27, "enamel") + [el(4, 27, 7.4, 5, 32, 8.4, "brass"), el(11, 27, 7.4, 12, 32, 8.4, "brass"), el(6, 3, 1.4, 10, 7, 2, "black")], group="heater")
    prop("furnace", "Furnace", [el(1, 0, 2, 15, 26, 16, "steel"), el(4, 26, 5, 12, 32, 13, "steel"), el(2.4, 3, 1.8, 13.6, 12, 2, "black"), el(2.4, 14, 1.8, 13.6, 24, 2, "enamel"), el(6, 7, 1.6, 7, 8, 1.8, "balloon_b", glow=14)], light=2, group="heater")
    prop("boxes", "Moving Boxes", O_box(.6, 0, 1, 14.6) + O_box(2, 10.3, 3, 11), group="box")
    prop("basket", "Laundry Basket", [el(2, 0, 3, 14, 8, 13, "pillow"), el(3, 8, 4, 13, 9.6, 12, "quilt2")], group="low")
    prop("shelf_tools", "Garage Shelves", legs(0, 4, 32, 16, 32, "steel", 1) + [el(0, y, 4, 32, y + .8, 16, "oak_wood") for y in (3, 13, 23)] + [el(3, 3.8, 6, 11, 10, 14, "card"), el(15, 3.8, 6, 20, 9, 11, "red"), el(5, 13.8, 6, 9, 20, 10, "cloth_green"), el(20, 13.8, 6, 30, 19, 14, "card"), el(8, 23.8, 6, 16, 29, 14, "card")], group="low")
    prop("workbench", "Workbench", legs(0, 2, 32, 15, 13, "oak_wood", 2) + [el(0, 13, 1, 32, 15, 16, "oak_wood"), el(24, 15, 3, 29, 19, 9, "steel"), el(5, 15, 6, 12, 15.8, 7, "red")], group="low")
    prop("garage_door", "Garage Door", [el(0, 0, 14.6, 16, 16, 16, "garage_door", north="garage_door")], solid=True, group="picture")
    # ---- sunroom, plants
    pl = lambda n, h: json.loads(json.dumps(O.plant("green", "green2", n, h)).replace("white", "pot").replace("wood", "wood_dark"))      # (the offices' plant, in this level's own pot and stem)
    prop("garage_glass", "Garage Door Windows", [el(0, 0, 14.6, 16, 16, 16, "garage_glass", north="garage_glass")], solid=True, group="picture")
    prop("mailbox", "Mailbox", [el(7, 0, 7, 9, 15, 9, "enamel"), el(5, 15, 2, 11, 21, 14, "oak_wood"), el(5.6, 21, 2, 10.4, 22, 14, "oak_wood"), el(11, 17, 9, 11.5, 22, 10, "red"), el(11, 20, 7, 11.5, 22, 10, "red")], group="box")
    prop("stop_sign", "Stop Sign", [el(7.4, 0, 7.8, 8.6, 42, 8.8, "enamel"), el(5, 30, 7, 11, 44, 7.6, "red"), el(3, 32, 7, 13, 42, 7.6, "red"), el(1, 34, 6.9, 15, 40, 7.7, "red", north="stop", south="stop")], solid=True, group="card")
    prop("shrub", "Shrub", [el(1, 0, 1, 15, 9, 15, "green"), el(2.6, 9, 2, 13, 13, 13.4, "green2"), el(0, 2, 4, 16, 8, 12, "green2")], group="plant")
    prop("fan_hub_big", "Warehouse Fan", [el(7.2, 4, 7.2, 8.8, 16, 8.8, "brass")] + cyl(8, 8, 3.4, 0, 4, "black"), solid=False, group="fan")
    prop("plant", "House Plant", pl(20, 24), group="plant")
    prop("fern", "Fern in a Pot", cyl(8, 8, 3.6, 0, 6, "pot") + [el(7.2, 6, 0, 8.8, 7, 8, "green", rot=("y", a, [8, 6, 8])) for a in range(0, 360, 45)] + [el(7.4, 7, 2, 8.6, 11, 8, "green2", rot=("y", a + 22, [8, 6, 8])) for a in range(0, 360, 60)], group="plant")
    # ---- party, model home, and the rest
    INVITE = [el(3, 13, 21, 10, 13.25, 26, "pillow"), el(5.9, 13.25, 22.9, 7.1, 13.4, 24.1, "balloon_r")]         # an envelope, with somebody's name on it
    prop("cake_table", "Table with a Birthday Cake", INVITE + [el(0, 11.6, 0, 32, 13, 32, "sheet"), el(0, 7, 0, 32, 11.6, .4, "sheet"), el(0, 7, 31.6, 32, 11.6, 32, "sheet")] + legs(1.4, 1.4, 30.6, 30.6, 11.6, "oak_wood", 2) + cyl(16, 16, 6, 13, 17, "cake") + cyl(16, 16, 6.2, 16.4, 17.4, "balloon_r") + [e for k in range(6) for e in [el(16 + 4 * np.cos(k * 1.047) - .3, 17.4, 16 + 4 * np.sin(k * 1.047) - .3, 16 + 4 * np.cos(k * 1.047) + .3, 19.6, 16 + 4 * np.sin(k * 1.047) + .3, "bulb"), el(16 + 4 * np.cos(k * 1.047) - .25, 19.6, 16 + 4 * np.sin(k * 1.047) - .25, 16 + 4 * np.cos(k * 1.047) + .25, 20.6, 16 + 4 * np.sin(k * 1.047) + .25, "yellow", glow=15)]], light=10, group="cake")
    prop("cake_table_plain", "Table with a Birthday Cake", [el(0, 11.6, 0, 32, 13, 32, "sheet"), el(0, 7, 0, 32, 11.6, .4, "sheet"), el(0, 7, 31.6, 32, 11.6, 32, "sheet")] + legs(1.4, 1.4, 30.6, 30.6, 11.6, "oak_wood", 2) + cyl(16, 16, 6, 13, 17, "cake") + cyl(16, 16, 6.2, 16.4, 17.4, "balloon_r") + [e for k in range(6) for e in [el(16 + 4 * np.cos(k * 1.047) - .3, 17.4, 16 + 4 * np.sin(k * 1.047) - .3, 16 + 4 * np.cos(k * 1.047) + .3, 19.6, 16 + 4 * np.sin(k * 1.047) + .3, "bulb"), el(16 + 4 * np.cos(k * 1.047) - .25, 19.6, 16 + 4 * np.sin(k * 1.047) - .25, 16 + 4 * np.cos(k * 1.047) + .25, 20.6, 16 + 4 * np.sin(k * 1.047) + .25, "yellow", glow=15)]], light=10, group="cake")
    bal = lambda x, z, y, c: cyl(x, z, 2.6, y, y + 5.4, c) + [el(x - .1, 0, z - .1, x + .1, y, z + .1, "sheet")]
    prop("balloons", "Balloons", bal(5, 6, 17, "balloon_r") + bal(11, 8, 21, "balloon_b") + bal(7, 12, 24, "balloon_y"), solid=False, group="picture")
    prop("banner", "Party Bunting", [el(0, 6, 15.4, 32, 14, 15.5, "banner", only="north")], solid=False, group="picture")
    prop("rope", "Velvet Rope", [el(1, 0, 7, 2, 14, 9, "brass"), el(14, 0, 7, 15, 14, 9, "brass"), el(2, 9.6, 7.5, 14, 11, 8.5, "rope")], group="low")
    prop("card", "Card on a Stand", legs(5, 6, 11, 10, 10, "steel", .8) + [el(2, 10, 6, 14, 18, 6.8, "enamel", north="card_model", rot=("x", 14, [8, 10, 6]))], group="card")
    prop("poster", "Poster", [el(1, 0, 15.6, 15, 28, 16, "pillow")], solid=False, group="poster")
    prop("projector", "Projector", [el(7.4, 12, 7.4, 8.6, 16, 8.6, "steel"), el(2, 7, 3, 14, 12, 13, "black"), el(9, 8, 2.4, 12, 11, 3, "bulb", glow=13)], solid=False, light=4, group="picture")
    prop("screen", "Projector Screen", [el(0, 0, 14.6, 48, 1.2, 16, "black"), el(0, 1.2, 15, 48, 30.8, 16, "enamel", glow=6), el(0, 30.8, 14, 48, 32, 16, "black")], light=5, group="picture")
    prop("street_lamp", "Indoor Street Lamp", cyl(8, 8, 3, 0, 2, "black") + [el(7.3, 2, 7.3, 8.7, 38, 8.7, "black"), el(5, 38, 5, 11, 39, 11, "black"), el(5.4, 39, 5.4, 10.6, 45, 10.6, "bulb", glow=14), el(4.8, 45, 4.8, 11.2, 46.4, 11.2, "black")], light=13, group="lamp_street")
    prop("shutters", "Window Shutters", [el(0, 0, 15, 2.6, 28, 16, "cloth_green"), el(13.4, 0, 15, 16, 28, 16, "cloth_green")], solid=False, group="picture")
    prop("fan_hub", "Ceiling Fan", [el(7.4, 11, 7.4, 8.6, 16, 8.6, "brass")] + cyl(8, 8, 2.6, 8, 11, "brass") + [dict(e, glow=12) for e in cyl(8, 8, 2.2, 5.4, 8, "bulb")], solid=False, light=11, group="fan")
    prop("fan_hub_off", "Ceiling Fan (Off)", [el(7.4, 11, 7.4, 8.6, 16, 8.6, "brass")] + cyl(8, 8, 2.6, 8, 11, "brass") + cyl(8, 8, 2.2, 5.4, 8, "shade_off"), solid=False, group="fan")
    prop("fan_blades", "Ceiling Fan Blades", [el(7, 9.4, -0, 9, 9.8, 6, "mahogany")] + [el(6.6, 9.4, 0, 9.4, 9.8, 6, "mahogany", rot=("y", a, [8, 9.4, 8])) for a in (72, 144, 216, 288)], solid=False, group="picture")


    prop("doormat", "Doormat", [el(1, 0, 3, 15, .7, 13, "wicker")], solid=False, group="mat")
    prop("price_tag", "Price Tag", [el(7.7, 0, 7.7, 8.3, 9, 8.3, "brass"), el(3.6, 9, 7.8, 12.4, 14, 8.2, "black", north="price", south="price")], solid=False, group="card")
    prop("fruit_bowl", "Table with a Plastic Fruit Bowl", legs(1, 1, 15, 15, 11.4, "oak_wood", 1.6) + [el(0, 11.4, 0, 16, 12.6, 16, "oak_wood")] + cyl(8, 8, 4.6, 12.6, 14.4, "enamel") + cyl(6.4, 7, 1.8, 14, 16, "red") + cyl(9.8, 7.4, 1.7, 14, 15.9, "green") + cyl(8, 10, 1.8, 14, 16.2, "yellow_fruit"), group="table")
    prop("name_plate", "Name Plate", [el(3, 5, 15.4, 13, 10, 16, "pillow")], solid=False, group="poster")
    for n, scr in (("snow", "screen_snow"), ("menu", "screen_menu")):
        prop("tv_stand_" + n, "TV on a Stand (" + {"snow": "Static", "menu": "Menu"}[n] + ")", [el(0, 0, 4, 32, 8, 16, "mahogany"), el(12, 8, 9, 20, 9, 14, "black"), el(1, 9, 10.6, 31, 26, 12, "black", north=scr, glow=12)], light=9, group="tv")
    chair_ = legs(2, 2, 14, 14, 7.4, "oak_wood", 1.2) + [el(2, 7.4, 2, 14, 8.6, 14, "oak_wood"), el(2, 8.6, 12.8, 14, 19, 14, "oak_wood")]
    prop("up_chair", "Chair on the Ceiling", upside(chair_, 2), group="up")
    prop("up_table", "Table on the Ceiling", upside([el(0, 11.6, 0, 32, 13, 32, "oak_wood")] + legs(1.4, 1.4, 30.6, 30.6, 11.6, "oak_wood", 2), 1), group="up")
    prop("up_sofa", "Couch on the Ceiling", upside(sofa("cloth_brown"), 1), group="up")
    prop("up_lamp", "Lamp on the Ceiling", upside(cyl(8, 8, 4, 0, .9, "brass") + [el(7.5, .9, 7.5, 8.5, 23, 8.5, "brass")] + [dict(e, glow=12) for e in cyl(8, 8, 5.4, 22, 29, "shade")], 2), light=12, group="up")
    prop("up_dome", "Ceiling Light on the Floor", cyl(8, 8, 6, 0, 1, "enamel") + [dict(e, glow=14) for e in cyl(8, 8, 5, 1, 4, "bulb")], light=13, group="up")


def big(els, k=2):
    """The same thing, so many times the size."""
    out = []
    for e in els:
        g = dict(e, a=[v * k for v in e["a"]], b=[v * k for v in e["b"]])
        if e["rot"]:
            g["rot"] = (e["rot"][0], e["rot"][1], [v * k for v in e["rot"][2]])
        out.append(g)
    return out


def strange():
    """The strange places [ANSWER 24 Dec]: a painted sky, a ceiling too low, furniture for somebody twice the size, a back garden's things, a doll's house. (After everything else: what came before keeps its grain.)"""
    # eight blocks by eight of summer sky, by somebody with a roller
    M = 256
    Y, X = np.mgrid[0:M, 0:M].astype(float)
    sky = np.zeros((M, M, 3)) + np.array((138, 202, 252.))
    n1 = np.asarray(Image.fromarray(np.tile(RN.normal(0, 1, (8, 8)), (3, 3)).astype(np.float32)).resize((3 * M, 3 * M), Image.BICUBIC))[M:2 * M, M:2 * M]
    sky += n1[..., None] * 4
    puff = np.zeros((M, M))
    for cx, cy, s in ((60, 58, 1.0), (180, 96, 1.25), (96, 176, 1.1), (222, 214, .8), (20, 232, .6)):
        for _ in range(16):
            px, py, r = cx + RN.normal(0, 21 * s), cy + RN.normal(0, 6 * s) - 3, RN.uniform(8, 17) * s
            dx, dy = (X - px + M / 2) % M - M / 2, (Y - py + M / 2) % M - M / 2
            puff = np.maximum(puff, np.clip((r - np.hypot(dx, dy * 1.25)) / 5, 0, 1) * (1 - .24 * np.clip(dy / r, 0, 1)))
    sky = sky * (1 - np.clip(puff * 1.2, 0, 1))[..., None] + (np.array((254, 254, 253.)) * (.84 + .16 * puff)[..., None]) * np.clip(puff * 1.2, 0, 1)[..., None]
    sky += np.sin(X * .9 + np.sin(Y * .05) * 2)[..., None] * 1.6 + (RN.random((M, M)) - .5)[..., None] * 5                                  # (the roller's marks)
    v = {}
    for a in range(8):
        for b in range(8):
            t = f"sky_{a * 8 + b}"
            save(sky[a * 32:a * 32 + 32, b * 32:b * 32 + 32], t)
            w(R + f"models/block/lh_{t}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "backrooms:block/lh/" + t}})
            v[f"tile={a * 8 + b}"] = {"model": "backrooms:block/lh_" + t}
    w(R + "blockstates/lh_sky.json", {"variants": v})
    w(R + "items/lh_sky.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/lh_sky_9"}})
    S.MADE["lh_sky"] = "Painted Sky"
    w(R + "models/block/lh_ceiling_low.json", {"parent": "minecraft:block/slab_top", "textures": {k: "backrooms:block/lh/ceiling" for k in ("bottom", "top", "side")}})
    w(R + "blockstates/lh_ceiling_low.json", {"variants": {"": {"model": "backrooms:block/lh_ceiling_low"}}})
    w(R + "items/lh_ceiling_low.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/lh_ceiling_low"}})
    S.MADE["lh_ceiling_low"] = "Ceiling That's Too Low"
    # ---- for somebody twice the size: what is too big for one object is in halves or quarters
    def quarters(n, title, els, xs, zs, ys=(0, 9), **kw):
        for a in range(len(xs) - 1):
            for b in range(len(zs) - 1):
                for c in range(len(ys) - 1):
                    prop(f"{n}_{'abcd'[a + b * (len(xs) - 1) + c * (len(xs) - 1) * (len(zs) - 1)]}", title, els, window=(xs[a], ys[c], zs[b], xs[a + 1], ys[c + 1], zs[b + 1]), **kw)
    quarters("big_sofa", "Half of an Enormous Couch", big(sofa("cloth_green")), (0, 2, 4), (0, 2), group="huge")
    quarters("big_table", "Quarter of an Enormous Table", big([el(0, 11.6, 0, 32, 13, 32, "oak_wood"), el(1.4, 0, 1.4, 5, 11.6, 5, "oak_wood"), el(22.4, 0, 1.4, 26, 11.6, 5, "oak_wood"), el(1.4, 0, 22.4, 5, 11.6, 26, "oak_wood"), el(22.4, 0, 22.4, 26, 11.6, 26, "oak_wood")]), (0, 2, 4), (0, 2, 4), group="huge")
    prop("big_chair", "Enormous Chair", big([el(0.6, 0, 1, 3, 8, 3.4, "oak_wood"), el(13, 0, 1, 15.4, 8, 3.4, "oak_wood"), el(.6, 0, 12, 3, 8, 14.4, "oak_wood"), el(13, 0, 12, 15.4, 8, 14.4, "oak_wood"), el(.6, 8, 1, 15.4, 9.4, 14.4, "oak_wood"), el(.6, 9.4, 13, 3, 23.6, 14.4, "oak_wood"), el(13, 9.4, 13, 15.4, 23.6, 14.4, "oak_wood"), el(3, 19, 13.2, 13, 23, 14.2, "oak_wood"), el(3, 13, 13.2, 13, 15.4, 14.2, "oak_wood")]), group="huge")
    prop("big_coffee_table", "Enormous Coffee Table", big([el(0, 6.4, 1, 32, 8, 15, "oak_wood")] + legs(1, 2, 31, 14, 6.4, "oak_wood", 1.8)), group="huge")
    lampy = big(cyl(8, 8, 4, 0, .9, "brass") + [el(7.4, .9, 7.4, 8.6, 23, 8.6, "brass")] + [dict(e, glow=12) for e in cyl(8, 8, 5.4, 22, 29, "shade")])
    prop("big_lamp_a", "Foot of an Enormous Lamp", lampy, window=(0, 0, 0, 2, 2, 2), group="huge")
    prop("big_lamp_b", "Top of an Enormous Lamp", lampy, window=(0, 2, 0, 2, 4, 2), light=14, group="huge")
    telly = big([el(0, 0, 6, 32, 8, 16, "mahogany"), el(12, 8, 9, 20, 9, 14, "black"), el(1, 9, 10.6, 31, 26, 12, "black", north="screen_blue", glow=12)])
    prop("big_tv_a", "Half of an Enormous TV", telly, window=(0, 0, 0, 2, 9, 2), light=10, group="huge")
    prop("big_tv_b", "Half of an Enormous TV", telly, window=(2, 0, 0, 4, 9, 2), light=10, group="huge")
    prop("big_picture", "Enormous Picture", big([el(0, 0, 7, 16, 14, 8, "mahogany", north="art_2")]), solid=False, group="huge")
    prop("big_door", "Enormous Door", [el(0, 0, 14, 32, 64, 16, "enamel")] + [el(x, y, 13.4, x + 11, y + h, 14, "enamel") for x in (4, 17) for y, h in ((5, 22), (33, 25))] + cyl(28, 12.6, 1.6, 28, 31, "brass"), group="huge")
    # ---- a wall of these
    prop("tv_cube", "Television", [el(0, 0, 2, 16, 16, 16, "black", north="screen_snow", glow=0), el(1, 1.4, 1.8, 15, 14.6, 2, "black", north="screen_snow", glow=13)], light=7, group="huge")
    # ---- a back garden, all of it plastic
    prop("swing_set", "Swing Set", [el(1, 0, 1, 2.6, 38, 2.6, "red"), el(1, 0, 13.4, 2.6, 38, 15, "red"), el(45.4, 0, 1, 47, 38, 2.6, "red"), el(45.4, 0, 13.4, 47, 38, 15, "red"), el(1, 36, 7, 47, 38, 9, "red"), el(1, 36, 1, 2.6, 38, 15, "red"), el(45.4, 36, 1, 47, 38, 15, "red")]
         + [e for x in (10, 30) for e in (el(x, 9, 5, x + 8, 10, 11, "balloon_y"), el(x + .3, 10, 7.7, x + .8, 36, 8.3, "steel"), el(x + 7.2, 10, 7.7, x + 7.7, 36, 8.3, "steel"))], group="garden")
    prop("paddling_pool", "Paddling Pool", [el(2, 0, 2, 30, 1, 30, "balloon_b"), el(2, 0, 0, 30, 6.4, 3.4, "balloon_b"), el(2, 0, 28.6, 30, 6.4, 32, "balloon_b"), el(0, 0, 2, 3.4, 6.4, 30, "balloon_b"), el(28.6, 0, 2, 32, 6.4, 30, "balloon_b"), el(2, 6.4, .6, 30, 7.4, 2.8, "balloon_y"), el(2, 6.4, 29.2, 30, 7.4, 31.4, "balloon_y"), el(.6, 6.4, 2, 2.8, 7.4, 30, "balloon_y"), el(29.2, 6.4, 2, 31.4, 7.4, 30, "balloon_y"), el(3.4, 4.4, 3.4, 28.6, 4.6, 28.6, "water")], group="garden")
    prop("barbecue", "Barbecue", legs(2, 3, 14, 13, 11, "steel", 1) + [el(1, 11, 2, 15, 15, 14, "black"), el(1, 15, 2, 15, 16, 14, "steel"), el(1.6, 16, 9, 14.4, 23, 14, "black"), el(6, 20, 8.2, 10, 21, 9, "steel")], group="garden")
    prop("lawn_chair", "Lawn Chair", legs(1.6, 2, 14.4, 14, 6, "steel", 1) + [el(1.6, 6, 2, 14.4, 7, 13, "enamel"), el(1.6, 7, 12.4, 14.4, 20, 13.6, "enamel"), el(4, 7.02, 2, 6.4, 7.2, 13, "balloon_b"), el(9.6, 7.02, 2, 12, 7.2, 13, "balloon_b"), el(4, 7, 12.2, 6.4, 20, 12.4, "balloon_b"), el(9.6, 7, 12.2, 12, 20, 12.4, "balloon_b"), el(1, 11, 2, 2.4, 12, 13, "steel"), el(13.6, 11, 2, 15, 12, 13, "steel")], group="garden")
    prop("tree_flat", "Plywood Tree", [el(1, 0, 7, 47, 1.4, 9, "oak_wood"), el(20, 0, 7, 28, 22, 9, "mahogany"), el(6, 18, 7, 42, 34, 8.4, "green"), el(1, 22, 7.2, 47, 31, 8.2, "green"), el(11, 34, 7, 37, 43, 8.4, "green2"), el(16, 43, 7, 32, 47.6, 8.4, "green"), el(22, 0, 9, 24, 12, 15, "oak_wood")], group="garden")
    prop("beach_ball", "Beach Ball", cyl(8, 8, 4, 0, 1, "balloon_r") + cyl(8, 8, 5.6, 1, 3, "enamel") + cyl(8, 8, 6.2, 3, 8, "balloon_b") + cyl(8, 8, 5.6, 8, 10, "enamel") + cyl(8, 8, 4, 10, 11.4, "balloon_r"), solid=False, group="garden")
    prop("sprinkler", "Lawn Sprinkler", [el(5, 0, 7, 11, 1, 9, "steel"), el(7, 0, 5, 9, 1, 11, "steel"), el(7.4, 1, 7.4, 8.6, 6, 8.6, "brass"), el(4, 5.4, 7.6, 12, 6.2, 8.4, "brass"), el(8, 0, 9, 9, .8, 16, "green")], solid=False, group="garden")
    # ---- the smallest of three houses
    lit = lambda x, y, z0, z1: el(x, y, z0, x + 3.4, y + 4, z1, "bulb", glow=13)
    prop("doll_house", "Doll's House", [el(1, 0, 3, 31, 1, 13, "green"), el(2, 1, 4, 30, 14, 12, "enamel"), el(14, 1, 3.7, 18, 8, 4, "red"), el(17, 4, 3.5, 17.5, 4.6, 3.7, "brass")] + [e for x in (4, 9, 20, 25) for y in (2.6, 9) for e in (lit(x, y, 3.8, 4), lit(x, y, 12, 12.2))] + [lit(14.3, 9.4, 3.8, 4)]
         + [el(1, 14, 3, 31, 15.6, 13, "mahogany"), el(1, 15.6, 4.2, 31, 17.2, 11.8, "mahogany"), el(1, 17.2, 5.4, 31, 18.8, 10.6, "mahogany"), el(1, 18.8, 6.6, 31, 20.4, 9.4, "mahogany"), el(23, 16, 7, 26, 24, 9.4, "red")], light=10, group="huge")


def replica():
    """The carpeted basement in the author's photograph [ANSWER 24 Dec, evening]. (Last of all, so what came before keeps its grain.)"""
    cold = lambda g=4: base((142, 200, 255), g)                                          # (blue and light: the light itself has no colour)
    save(base((142, 200, 255), 4), "cold_side")
    simple("cold_wall", "Cold Wall", cold)
    simple("cold_ceiling", "Cold Ceiling", lambda: base((166, 212, 255), 6))
    simple("cold_floor", "Cold Floor", lambda: base((102, 160, 226), 4, 5))
    simple("carpet_cream", "Cream House Carpet", lambda: carpet((226, 208, 188)), 1)
    # a warm white wall with a low skirting board; and one that is cold on the side it faces
    warm = lambda: base((238, 228, 212), 6, 2)
    save(warm(), "wall_warm")
    low = warm()
    low[N - 7:] = np.array((236, 230, 220.)) + ((RN.random((7, N)) - .5) * 4)[..., None]
    low[N - 7] *= .86
    save(low, "wall_warm_base")
    for n, title in (("wall_cold", "House Wall, Cold on One Side"), ("wall_warm", "Warm White House Wall")):
        v = {}
        for row, t in ((0, "_base"), (1, "")):
            m = f"lh_{n}_{row}"
            side = f"backrooms:block/lh/wall_warm{t}"
            w(R + f"models/block/{m}.json", {"parent": "minecraft:block/cube", "textures": dict({f: side for f in ("south", "east", "west", "particle")}, north="backrooms:block/lh/cold_side" if n == "wall_cold" else side, up="backrooms:block/lh/cap", down="backrooms:block/lh/cap")})
            for f in TURN: v[f"facing={f},row={row}"] = turned(m, f)
        w(R + f"blockstates/lh_{n}.json", {"variants": v})
        w(R + f"items/lh_{n}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/lh_{n}_0"}})
        S.MADE["lh_" + n] = title
    save(flat((146, 204, 255), 32, 3), "cold_enamel")
    save(flat((70, 108, 168), 32, 3), "cold_seam")
    save(carpet((172, 144, 116)), "carpet_step")
    save(grain((190, 118, 52)), "oak_orange")
    # a square oak post on a plinth, at the foot of the stairs; and their bottom step, which is round
    post = [el(.4, 0, .4, 7.4, 13, 7.4, "oak_orange"), el(1, 13, 1, 6.8, 14.4, 6.8, "oak_orange"), el(2.1, 14.4, 2.1, 5.7, 25, 5.7, "oak_orange"), el(1.2, 25, 1.2, 6.6, 26.6, 6.6, "oak_orange"), el(2.4, 26.6, 2.4, 5.4, 29.4, 5.4, "oak_orange"), el(2.8, 20, 0, 5, 22.4, 2.1, "oak_orange")]
    half = [12.4 * (1 - (z / 7.6) ** 2) ** .5 for z in range(8)]
    prop("newel", "Newel Post and Rounded Step", post + [el(max(7.5, 20 - q), 0, z, min(32, 20 + q), 4, z + 1, "carpet_step") for z, q in enumerate(half) if q > 1], group="chair")
    # a wall at half a right angle: from one corner of its block to the opposite one, a side longer than the block
    slant = lambda tex, y0=0, y1=16: {"from": [8 - 11.314, y0, 7.4], "to": [8 + 11.314, y1, 8], "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": -45}, "faces": {f: {"texture": tex, "uv": [0, 0, 16, 16]} for f in ("south", "north")}}
    v = {}
    for row, t in ((0, "_base"), (1, ""), (2, "")):
        over = [{"from": [0, 8, 0], "to": [16, 16, 16], "faces": {f: {"texture": "#c"} for f in S.FACES}}] if row == 2 else []
        w(R + f"models/block/lh_wall_slant_{row}.json", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": {"a": "backrooms:block/lh/wall_warm" + t, "c": "backrooms:block/lh/ceiling", "particle": "backrooms:block/lh/wall_warm"}, "elements": [slant("#a")] + over})
        for f, y in (("south", 0), ("west", 90), ("north", 180), ("east", 270)): v[f"facing={f},row={row}"] = dict({"model": f"backrooms:block/lh_wall_slant_{row}"}, **({"y": y} if y else {}))
    w(R + "blockstates/lh_wall_slant.json", {"variants": v})
    w(R + "items/lh_wall_slant.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/lh_wall_warm_0"}})
    S.MADE["lh_wall_slant"] = "Angled House Wall"
    # stairs with four steps to a block, and the four blocks where they fan round to the left
    six = lambda skip=(): {f: {"texture": "#a"} for f in S.FACES if f not in skip}
    tex = {"a": "backrooms:block/lh/carpet_cream", "s": "backrooms:block/lh/wall_warm", "particle": "backrooms:block/lh/carpet_cream"}
    tex = dict(tex, t="backrooms:block/lh/carpet_step", b="backrooms:block/lh/wall_warm_base")
    def step(x0, x1, y0, far, k):
        """A riser, and a lighter lip over it."""
        return [{"from": [x0, y0, 0], "to": [x1, y0 + 3, far], "faces": {f: {"texture": "#t"} for f in S.FACES if f != "down" or not k}}, {"from": [x0, y0 + 3, 0], "to": [x1, y0 + 4, far + .6], "faces": six()}]
    w(R + "models/block/lh_steps.json", {"parent": "minecraft:block/block", "textures": tex, "elements": [e for k in range(4) for e in step(0, 16, 4 * k, 16 - 4 * k, k)]})
    w(R + "blockstates/lh_steps.json", {"variants": {f"facing={f}": turned("lh_steps", f) for f in TURN}})
    w(R + "items/lh_steps.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/lh_steps"}})
    S.MADE["lh_steps"] = "Low Carpeted Steps"
    # ... half as wide, by a wall the other half as thick; and that wall by itself
    for row, m in ((0, "#b"), (1, "#s")):
        side = {"from": [0, 0, 0], "to": [8, 16, 16], "faces": {f: {"texture": m} for f in S.FACES}}
        w(R + f"models/block/lh_steps_half_{row}.json", {"parent": "minecraft:block/block", "textures": tex, "elements": [side] + [e for k in range(4) for e in step(8, 16, 4 * k, 16 - 4 * k, k)]})
        w(R + f"models/block/lh_wall_half_{row}.json", {"parent": "minecraft:block/block", "textures": dict(tex, particle=tex["s"]), "elements": [side]})
    for n, title in (("steps_half", "Low Carpeted Steps by a Wall"), ("wall_half", "Half a House Wall")):
        w(R + f"blockstates/lh_{n}.json", {"variants": {f"row={row}": {"model": f"backrooms:block/lh_{n}_{row}"} for row in (0, 1)}})
        w(R + f"items/lh_{n}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/lh_{n}_1"}})
        S.MADE["lh_" + n] = title
    v = {}
    for part in range(4):                                                                # (they turn about the end of that half wall: half a block in)
        els, ox, oz = [], part % 2 * 16, 16 - part // 2 * 16
        high = lambda x, z: 4 * (1 + max(0, min(3, int(np.degrees(np.arctan2(32 - oz - z, ox + x - 8)) / 22.5))))
        for x in range(16):                                                              # what you stand on
            z0 = 0
            for z in range(1, 17):
                if z == 16 or high(x + .5, z + .5) != high(x + .5, z0 + .5):
                    h = high(x + .5, z0 + .5)
                    els.append({"from": [x, h - 1, z0], "to": [x + 1, h, z], "faces": {"up": {"texture": "#a"}}})
                    z0 = z
        if part < 2:                                                                     # the first riser, straight across
            x0 = 8 if part == 0 else 0
            els += [{"from": [x0, 0, 15], "to": [16, 3, 16], "faces": six(("down",))}, {"from": [x0, 3, 15], "to": [16, 4, 16.6], "faces": six()}]
            for f in els[-2]["faces"].values(): f["texture"] = "#t"
        for k in (1, 2, 3):                                                              # and the others, each along its own line from the corner
            c, q = np.cos(np.radians(22.5 * k)), np.sin(np.radians(22.5 * k))
            on = [t for t in np.arange(0, 46, .05) if ox <= 8 + t * c <= ox + 16 and oz <= 32 - t * q <= oz + 16]
            if len(on) < 4: continue
            m, half = (on[0] + on[-1]) / 2, (on[-1] - on[0]) / 2 + .3
            cx, cz, y = 8 + m * c - ox, 32 - m * q - oz, 4 * k
            turn = {"origin": [round(cx, 3), 8, round(cz, 3)], "axis": "y", "angle": 22.5 * k}
            for y0, y1, z0, z1, t in ((y - 1.2, y + 3, -1, .3, "#t"), (y + 3, y + 4.02, -1.2, .6, "#a")):
                els.append({"from": [round(cx - half, 3), y0, round(cz + z0, 3)], "to": [round(cx + half, 3), y1, round(cz + z1, 3)], "rotation": turn, "faces": {f: {"texture": t, "uv": [0, 0, 16, max(1, y1 - y0)]} for f in S.FACES}})
        if part == 3: els.append(slant("#s"))
        w(R + f"models/block/lh_winder_{part}.json", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": tex, "elements": els})
        v[f"part={part}"] = {"model": f"backrooms:block/lh_winder_{part}"}
    w(R + "blockstates/lh_winder.json", {"variants": v})
    w(R + "items/lh_winder.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/lh_winder_0"}})
    S.MADE["lh_winder"] = "Turning Carpeted Steps"
    prop("cold_cabinet", "Tall White Cabinet", [el(0, 0, 5, 46, 42, 16, "cold_enamel"), el(22.8, 1, 4.9, 23.2, 41, 5, "cold_seam"), el(0, 1, 4.9, 46, 1.4, 5, "cold_seam"), el(20.8, 19, 4.2, 21.4, 23, 5, "cold_seam"), el(24.6, 19, 4.2, 25.2, 23, 5, "cold_seam")], group="washer")
    prop("cold_washer", "Old Washing Machine", [el(.4, 0, 1, 15.6, 15, 15, "cold_enamel"), el(.4, 15, 12, 15.6, 18, 15, "cold_enamel"), el(2, 15, 2, 14, 15.3, 11, "cold_seam"), el(.4, 4, .9, 15.6, 4.3, 1, "cold_seam"), el(3, 16, 11.8, 5, 17.4, 12, "cold_seam")], group="washer")
    prop("cold_counter", "Low White Cabinet", [el(0, 0, 3, 16, 14, 16, "cold_enamel"), el(7.8, 1, 2.9, 8.2, 13, 3, "cold_seam"), el(4, 14, 7, 12, 19, 12, "red")], group="washer")
    # doorways and doors three blocks high: at the photograph's size, one block is two thirds of a metre
    def casing(wide, deep="gloss"):
        return [el(0, 0, 0, 1.8, 46, 2, "gloss"), el(wide - 1.8, 0, 0, wide, 46, 2, "gloss"), el(1.8, 44.2, 0, wide - 1.8, 46, 2, "gloss"), el(0, 46, 0, wide, 48, 16, "wall_warm"),
                el(0, 0, 2, .8, 46, 16, deep), el(wide - .8, 0, 2, wide, 46, 16, deep), el(.8, 45.2, 2, wide - .8, 46, 16, deep)]
    hinges = [el(30.6, y, 12.6, 31.2, y + 3, 15.4, "brass") for y in (7, 21, 36)]
    prop("tall_casing", "Tall Doorway", casing(16), solid=False, group="picture")
    prop("tall_casing_wide", "Tall Double Doorway", casing(32, "cold_enamel") + hinges, solid=False, group="picture")
    def tall(x, out):
        return [el(x, .4, 0, x + 1.4, 45, 15.6, "enamel")] + [el(out, y, z, out + .2, y + h, z + 5, "sheet") for z in (2, 9) for y, h in ((4, 15), (25, 11), (38, 5))] + [el(x - 1.2, 20.6, 1.4, x + 2.6, 22.4, 3.2, "brass")]
    prop("tall_leaf_left", "Tall Door", [dict(e, rot=("y", -45, [2, 22, 15.6])) for e in tall(1.4, 2.8)], solid=False, group="picture")
    prop("tall_leaf_right", "Tall Door", tall(13.2, 13), solid=False, group="picture")
    draw("louvre", (232, 228, 218), lambda d, W, H: [d.rectangle((W * .1, H * y, W * .9, H * (y + .009)), fill=(168, 162, 150)) for y in [.05 + .0205 * k for k in range(44)] if not .5 < y < .56] + [d.rectangle((W * .08, H * y0, W * .92, H * y1), outline=(196, 190, 178), width=3) for y0, y1 in ((.04, .5), (.56, .965))], size=(48, 144))
    prop("tall_closet", "Tall Closet Door", casing(16) + [el(1.8, .4, 1, 14.2, 44.2, 2.4, "enamel", north="louvre"), el(2.6, 20.8, .2, 4, 22.2, 1, "brass")], group="picture")
    prop("smoke_alarm", "Smoke Alarm", cyl(8, 8, 2.6, 15, 16, "enamel"), solid=False, group="picture")


def O_box(x, y, z, s):
    return [el(x, y, z, x + s, y + s * .7, z + s * .9, "card"), el(x + s * .42, y + .02, z - .06, x + s * .58, y + s * .7 + .06, z + s * .9 + .06, "pillow")]


def main():
    walls()
    floors()
    lights()
    rails()
    doors()
    false_doors()
    textures()
    props()
    strange()
    replica()
    w("src/main/resources/data/backrooms/home_props.json", S.PROPS)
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
