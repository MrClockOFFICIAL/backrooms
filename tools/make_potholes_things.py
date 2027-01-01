#!/usr/bin/env python3
"""What stands about in the Potholes: the abandoned roadworks (a digger, a roller, a light tower, a skip, pipes, a cable drum, a site toilet, cones,
barriers, fences, signs), the cars that fell in, and the bus shelter in one of the obelisks' rooms. No makers' names on anything.

    python3 tools/make_potholes_things.py

Each is built whole, in pixels (x across, y up, z from its front back), and cut into the blocks it crosses; tilted pieces belong to the block
their middle is in. What stops you in each block is written to ``potholes/LotShapes.java``.
"""
import json
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, "tools")
from modelkit import R, Sheet, box, clamp_els, rot, scaled_display, soft_noise, solid, w

S = Sheet("potholes_things", grid=6, px=32)
NAMES, SHAPES = {}, {}
ROT = {"north": 0, "east": 90, "south": 180, "west": 270}


def painted(col, chips=.72, under=(92, 66, 50), amt=9, streak=.2):
    """Paint that has been out a long time: faded, chipped to the rust at its worst, grimed downward."""
    def d(f, r, p):
        a = np.full((p, p, 4), 255.0)
        n, g = soft_noise(r, p, 4), soft_noise(r, p, 9)
        a[..., :3] = np.array(col) * (.86 + .24 * g)[..., None] + (r.random((p, p, 1)) - .5) * amt
        m = n > chips
        a[m, :3] = np.array(under) * r.uniform(.8, 1.15, (m.sum(), 1))
        cols = 1 - streak * (r.random(p) > .8) * r.random(p)
        a[..., :3] *= cols[None, :, None]
        return a
    return d


def stripes(a1, a2, wide=8, slant=1):
    def d(f, r, p):
        y, x = np.mgrid[0:p, 0:p]
        a = np.full((p, p, 4), 255.0)
        a[..., :3] = np.where((((x + slant * y) // wide) % 2 == 0)[..., None], np.array(a1), np.array(a2)) * (.84 + .2 * soft_noise(r, p, 6))[..., None]
        a[soft_noise(r, p, 3) > .84, :3] *= .55
        return a
    return d


def glass(f, r, p):
    y, x = np.mgrid[0:p, 0:p]
    a = np.full((p, p, 4), 255.0)
    a[..., :3] = np.array([44, 52, 56]) * (1 + .5 * (((x + y) % 40) < 9))[..., None] * (.8 + .3 * soft_noise(r, p, 5))[..., None]
    a[y > p * .8, :3] = a[y > p * .8, :3] * .5 + np.array([92, 80, 64]) * .5
    return a


def track(f, r, p):
    y, x = np.mgrid[0:p, 0:p]
    a = np.full((p, p, 4), 255.0)
    a[..., :3] = np.array([52, 48, 46]) * (.85 + .3 * r.random((p, p)))[..., None]
    a[(x % 8) < 2, :3] *= .5
    a[(x % 8) == 2, :3] *= 1.4
    return a


def lamp(f, r, p):
    y, x = np.mgrid[0:p, 0:p]
    a = np.full((p, p, 4), 255.0)
    k = np.exp(-(((x - p / 2) / 11) ** 2 + ((y - p / 2) / 11) ** 2))[..., None]
    a[..., :3] = np.array([226, 214, 178]) * (1 - k) + np.array([255, 252, 238]) * k
    a[(x % 8 == 0) | (y % 8 == 0), :3] *= .72
    return a


def sign(kind):
    def d(f, r, p):
        from PIL import ImageDraw
        im = Image.new("RGBA", (p * 4, p * 4), (0, 0, 0, 0))
        g, q = ImageDraw.Draw(im), p * 4
        if kind == "dig":                                                          # a warning: a heap, and a spade stuck in it
            g.rectangle([2, 2, q - 3, q - 3], fill=(206, 122, 44, 255)); g.rectangle([8, 8, q - 9, q - 9], outline=(40, 34, 30, 255), width=4)
            g.pieslice([30, 66, 98, 130], 180, 360, fill=(34, 30, 28, 255)); g.line([84, 22, 58, 74], fill=(34, 30, 28, 255), width=7); g.line([74, 18, 92, 28], fill=(34, 30, 28, 255), width=8)
        elif kind == "way":                                                        # an arrow round something that isn't there
            g.rectangle([2, 2, q - 3, q - 3], fill=(206, 122, 44, 255)); g.line([22, 64, 90, 64], fill=(34, 30, 28, 255), width=14); g.polygon([(76, 36), (112, 64), (76, 92)], fill=(34, 30, 28, 255))
        else:                                                                      # no entry: a bar
            g.ellipse([2, 2, q - 3, q - 3], fill=(150, 46, 38, 255)); g.rectangle([24, 52, q - 25, 76], fill=(212, 204, 190, 255))
        a = np.asarray(im.resize((p, p), Image.LANCZOS), float).copy()
        a[..., :3] *= (.8 + .25 * soft_noise(r, p, 5))[..., None]
        a[..., 3] = np.where(a[..., 3] > 120, 255, 0)
        return a
    return d


C = {}


def mesh(r, p):
    y, x = np.mgrid[0:p, 0:p]
    a = np.zeros((p, p, 4))
    m = (x % 8 == 0) | (y % 8 == 0)
    a[m] = [112, 112, 108, 255]
    a[m & (r.random((p, p)) > .8)] = [96, 70, 54, 255]
    return a


def pane(r, p):
    """Shelter glass, scratched, with the corners gone."""
    y, x = np.mgrid[0:p, 0:p]
    a = np.zeros((p, p, 4))
    e = np.minimum.reduce([x, y, p - 1 - x, p - 1 - y])
    a[e < 1] = [120, 126, 122, 255]
    m = ((x + y * 2) % 23 == 0) & (r.random((p, p)) > .35)
    a[m] = [150, 158, 154, 255]
    return a


for k, f in {
    "yellow": painted((196, 148, 52)), "yellow2": painted((164, 122, 44), .66), "steel": painted((104, 102, 98), .7), "dark": painted((44, 42, 42), .86), "rust": painted((104, 72, 52), .55, (72, 54, 44)),
    "track": track, "glass": glass, "rubber": solid((30, 29, 30), 10, .2), "orange": painted((206, 98, 44), .9, (150, 74, 40)), "white": painted((208, 202, 190), .82, (150, 140, 124)),
    "stripe": stripes((204, 104, 48), (206, 200, 188)), "chevron": stripes((186, 58, 44), (206, 200, 188), 10), "concrete": painted((136, 132, 124), .8, (106, 102, 94)), "inside": solid((20, 19, 19), 6, 0),
    "wood": painted((132, 104, 72), .8, (96, 74, 52)), "cable": stripes((36, 34, 36), (24, 22, 24), 3, 0), "lamp": lamp, "amber": solid((236, 156, 52), 8, .1), "blue": painted((74, 104, 124), .8, (112, 106, 96)),
    "green": painted((74, 92, 78), .74), "dig": sign("dig"), "way": sign("way"), "stop": sign("stop"), "mesh": lambda f, r, p: mesh(r, p),
    "bench": painted((96, 88, 74), .75), "pane": lambda f, r, p: pane(r, p), "paper": painted((170, 160, 138), .7, (120, 108, 88))}.items(): C[k] = S.cell(k, f)
S.save()


# ------------------------------------------------------------------------------------------------ building and cutting

def b(x0, y0, z0, x1, y1, z1, mat, turn=None, light=0, faces=None, whole=False):
    """whole: the picture is stretched over the whole side it's on (signs); otherwise it lies on it at its own size."""
    return dict(f=[x0, y0, z0], t=[x1, y1, z1], mat=mat, turn=turn, light=light, faces=faces, whole=whole)


def uvs(f, t, F, T_, cell, whole):
    """The part of a swatch on each side of a piece (f, t) of a box (F, T_)."""
    u0, v0, u1, v1 = cell
    k = (u1 - u0) / 16
    (a0, b0, c0), (a1, b1, c1), out = f, t, {}
    def r(ua, ub, va, vb, U, V):
        if whole: return [u0 + ua / U * 16 * k, v0 + va / V * 16 * k, u0 + ub / U * 16 * k, v0 + vb / V * 16 * k]
        def m(p, q):
            n = min(16, q - p); s = p % 16
            if s + n > 16: s = 16 - n
            return s, s + n
        (p, q), (g, h) = m(ua, ub), m(va, vb)
        return [u0 + p * k, v0 + g * k, u0 + q * k, v0 + h * k]
    W, H, L = (T_[i] - F[i] or 1 for i in range(3))
    side = lambda u, uu, U: r(u, uu, T_[1] - b1, T_[1] - b0, U, H)
    out["south"], out["north"] = side(a0 - F[0], a1 - F[0], W), side(T_[0] - a1, T_[0] - a0, W)
    out["west"], out["east"] = side(c0 - F[2], c1 - F[2], L), side(T_[2] - c1, T_[2] - c0, L)
    out["up"], out["down"] = r(a0 - F[0], a1 - F[0], c0 - F[2], c1 - F[2], W, L), r(a0 - F[0], a1 - F[0], T_[2] - c1, T_[2] - c0, W, L)
    return out


def cut(els, W, H, L):
    """{(i, j, k): elements}"""
    out = {}
    lim = (W, H, L)
    for e in els:
        f, t = e["f"], e["t"]
        def put(cell, a, c, uv, turn, faces):
            o = [v * 16 for v in cell]
            q = box([a[i] - o[i] for i in range(3)], [c[i] - o[i] for i in range(3)], uv, turn, faces, shade=not e["light"], light=e["light"])
            out.setdefault(cell, []).append(q)
        if e["turn"]:
            mid = tuple(int(max(0, min(lim[i] - 1, (f[i] + t[i]) / 2 // 16))) for i in range(3))
            ax, an, og = e["turn"]
            put(mid, f, t, uvs(f, t, f, t, C[e["mat"]], e["whole"]), rot(ax, an, [og[i] - mid[i] * 16 for i in range(3)]), e["faces"])
            continue
        cuts = []
        for i in range(3):
            c = [f[i]] + [16 * n for n in range(1, lim[i]) if f[i] < 16 * n < t[i]] + [t[i]]
            cuts.append(list(zip(c, c[1:])))
        for x in cuts[0]:
            for y in cuts[1]:
                for z in cuts[2]:
                    a, c = (x[0], y[0], z[0]), (x[1], y[1], z[1])
                    cell = tuple(int(max(0, min(lim[i] - 1, (a[i] + c[i]) / 2 // 16))) for i in range(3))
                    keep = [d for d in (e["faces"] or ["north", "south", "east", "west", "up", "down"])
                            if not (d == "west" and x[0] > f[0] or d == "east" and x[1] < t[0] or d == "down" and y[0] > f[1] or d == "up" and y[1] < t[1] or d == "north" and z[0] > f[2] or d == "south" and z[1] < t[2])]
                    if keep: put(cell, a, c, uvs(a, c, f, t, C[e["mat"]], e["whole"]), None, keep)
    return out


def bounds(els):
    a = [min(max(0, min(e["from"][i], 16)) for e in els) for i in range(3)]
    c = [max(max(0, min(e["to"][i], 16)) for e in els) for i in range(3)]
    return [round(v, 1) for v in a + c]


def thing(name, label, W, H, L, els, shapes=True, lit=False):
    import glob
    for f in glob.glob(R + f"models/block/{name}_p*.json"): os.remove(f)
    parts, var = cut(els, W, H, L), {}
    SHAPES[name] = [None] * (W * H * L)
    for n in range(W * H * L):
        c = (n % W, n // (W * L), n // W % L)
        m = f"{name}_p{n}"
        w(R + f"models/block/{m}.json", {"textures": {"t": S.ref, "particle": S.ref}, "elements": clamp_els(parts.get(c, []))})
        if c in parts: SHAPES[name][n] = bounds(parts[c]) if shapes else [0, 0, 0, 0, 0, 0]
        for d, y in ROT.items(): var[f"facing={d},part={n}"] = {"model": f"backrooms:block/{m}"} | ({"y": y} if y else {})
    w(R + f"blockstates/{name}.json", {"variants": var})
    # in the hand: the whole of it, shrunk
    k = 16 / max(W * 16, H * 16, L * 16)
    small = []
    for e in els:
        q = box([v * k for v in e["f"]], [v * k for v in e["t"]], uvs(e["f"], e["t"], e["f"], e["t"], C[e["mat"]], True), rot(e["turn"][0], e["turn"][1], [v * k for v in e["turn"][2]]) if e["turn"] else None, e["faces"], shade=not e["light"], light=e["light"])
        small.append(q)
    w(R + f"models/item/{name}.json", {"textures": {"t": S.ref, "particle": S.ref}, "elements": small, "display": scaled_display(1)})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    NAMES["block.backrooms." + name] = label


# ------------------------------------------------------------------------------------------------ the things

def wheel(x0, x1, y, z, r, mat="rubber", hub="steel"):
    """Eight-sided, across x."""
    h = r * .414
    og = [(x0 + x1) / 2, y, z]
    out = [b(x0, y - r, z - h, x1, y + r, z + h, mat), b(x0 + .02, y - h, z - r, x1 - .02, y + h, z + r, mat)]
    out += [b(x0 + .04, y - r, z - h, x1 - .04, y + r, z + h, mat, ("x", a, og)) for a in (45, -45)]
    return out + [b(x0 - .4, y - r * .45, z - r * .45, x1 + .4, y + r * .45, z + r * .45, hub, ("x", 45, og), faces=["east", "west"])]


def digger():
    e = []
    for x in (2, 34):
        e += [b(x, 1.5, 58, x + 12, 13, 108, "track"), b(x, 3, 54, x + 12, 11, 58, "track"), b(x, 3, 108, x + 12, 11, 112, "track")]
        side = x - .6 if x == 2 else x + 12
        e += [b(side, 4, z, side + .6, 10, z + 6, "steel") for z in range(60, 106, 9)]
    e += [b(14, 6, 66, 34, 12, 100, "dark"), b(16, 12, 72, 32, 17, 94, "steel"), b(5, 17, 62, 43, 20, 111, "dark"),
          b(6, 20, 78, 42, 34, 108, "yellow"), b(7, 21, 108, 41, 32, 111.5, "yellow2"), b(24, 34, 86, 40, 36, 104, "yellow2"), b(35, 36, 96, 38, 43, 99, "rust"),
          *[b(42, 23, z, 42.5, 31, z + 5, "dark") for z in range(82, 104, 7)],
          # the cab
          b(6, 20, 58, 22, 27, 78, "yellow"), b(6, 44, 58, 22, 46.5, 79, "yellow2"), *[b(x, 27, z, x + 1.6, 44, z + 1.6, "yellow2") for x in (6, 20.4) for z in (58, 76.4)],
          b(6.5, 27, 59.6, 7, 44, 76.4, "glass"), b(21, 27, 59.6, 21.5, 44, 76.4, "glass"), b(7.6, 27, 58.4, 20.4, 44, 58.9, "glass"), b(9, 24, 68, 18, 30, 74, "dark"), b(9, 30, 73, 18, 39, 75, "dark"),
          # the arm: boom, stick, rams, bucket
          b(27, 17, 62, 35, 30, 76, "yellow2"), b(27.5, 38, 34, 34.5, 45.5, 70, "yellow", ("x", 22.5, [31, 41.7, 52])), b(28.3, 10, 21, 33.7, 50, 27, "yellow", ("x", 22.5, [31, 30, 24])),
          b(29.6, 47, 26, 32.4, 49.4, 52, "steel", ("x", 22.5, [31, 48, 39])), b(30, 14, 29, 32, 38, 31, "steel", ("x", 22.5, [31, 26, 30])),
          b(19, 1, 4, 20.5, 14, 17, "rust"), b(41.5, 1, 4, 43, 14, 17, "rust"), b(20.5, 0, 4, 41.5, 1.5, 17, "rust"), b(20.5, 1.5, 15.5, 41.5, 14, 17, "rust"), *[b(x, 0, 1, x + 2, 1.4, 4, "steel") for x in range(21, 41, 5)]]
    return e


def roller():
    e = wheel(3, 29, 10, 11, 10, "steel", "rust") + wheel(2, 9, 8, 51, 8) + wheel(23, 30, 8, 51, 8)
    e += [b(1, 9, 9, 3, 12, 30, "yellow2"), b(29, 9, 9, 31, 12, 30, "yellow2"), b(1, 12, 20, 31, 15, 30, "yellow2"), b(4, 10, 28, 28, 24, 62, "yellow"), b(6, 24, 50, 26, 26, 61, "yellow2"),
          b(10, 24, 40, 22, 27, 48, "dark"), b(10, 27, 47, 22, 35, 49, "dark"), b(14, 24, 31, 18, 31, 33, "dark"), b(12, 30, 29.6, 20, 31.2, 34, "rubber"),
          *[b(x, 24, z, x + 1.5, 46, z + 1.5, "steel") for x in (4, 26.5) for z in (30, 58)], b(2, 46, 27, 30, 48, 62, "yellow2"), b(5, 14, 62, 27, 22, 62.6, "dark")]
    return e


def tower():
    e = [b(1, 5, 2, 15, 15, 14, "yellow2"), b(0, 4, 1, 16, 5, 15, "dark"), b(2, 7, 1.5, 14, 13, 2, "dark"), *wheel(-.5, 1.5, 3, 8, 3), *wheel(14.5, 16.5, 3, 8, 3), b(7, 1, -2, 9, 4.6, 2, "steel"),
         b(6.5, 15, 6.5, 9.5, 40, 9.5, "steel"), b(7, 40, 7, 9, 58, 9, "steel"), b(0, 56, 7, 16, 58, 9, "steel")]
    for x in (0, 8.6):
        e += [b(x, 58, 6, x + 7.4, 63.6, 10, "dark"), b(x + .6, 58.6, 5.7, x + 6.8, 63, 6, "lamp", light=15, whole=True), b(x, 50, 6, x + 7.4, 55.6, 10, "dark"), b(x + .6, 50.6, 5.7, x + 6.8, 55, 6, "lamp", light=15, whole=True)]
    return e


def skip():
    e = [b(3, 1, 6, 29, 2.4, 42, "rust"), b(1.4, 2.4, 6, 3, 20, 42, "green"), b(29, 2.4, 6, 30.6, 20, 42, "green"),
         b(3, 8, .4, 29, 9.8, 20, "green", ("x", 45, [16, 9, 9])), b(3, 8, 28, 29, 9.8, 47.6, "green", ("x", -45, [16, 9, 39])), b(.6, 19, 1, 3, 21, 47, "steel"), b(29, 19, 1, 31.4, 21, 47, "steel"),
         *[b(x, 4, z, x + 1.4, 19, z + 2, "steel") for x in (0, 30.6) for z in (10, 23, 36)],
         b(4, 2.4, 9, 28, 13, 40, "concrete"), b(7, 13, 12, 20, 16, 22, "concrete", ("y", 22.5, [13, 14, 17])), b(12, 13, 26, 25, 17, 36, "concrete", ("y", -22.5, [18, 14, 31])), b(6, 15, 18, 8, 17, 40, "wood", ("x", 22.5, [7, 16, 29]))]
    return e


def pipes():
    e = []
    def pipe(x, y, z0, z1, r=7.4):
        h = r * .414 + .01
        for a in range(0, 360, 45):
            t = np.radians(a); cx, cy = x + (r - 1) * np.cos(t), y + (r - 1) * np.sin(t)
            if a % 90 == 0: e.append(b(cx - (1 if a % 180 == 0 else h), cy - (h if a % 180 == 0 else 1), z0, cx + (1 if a % 180 == 0 else h), cy + (h if a % 180 == 0 else 1), z1, "concrete"))
            else: e.append(b(cx - 1, cy - h, z0 + .05, cx + 1, cy + h, z1 - .05, "concrete", ("z", 45 if a in (45, 225) else -45, [cx, cy, (z0 + z1) / 2])))
    for z in (0, 24.2):
        pipe(8, 9.4, z, z + 23.6); pipe(24, 9.4, z, z + 23.6)
    pipe(16, 22.6, 0, 23.6)
    e += [b(0, 0, 6, 32, 2, 10, "wood"), b(0, 0, 38, 32, 2, 42, "wood")]
    return e


def drum():
    e = []
    for x in (0, 13): e += wheel(x, x + 3, 15, 16, 15, "wood", "steel")
    return e + wheel(3, 13, 15, 16, 10.5, "cable", "cable")


def toilet():
    return [b(0, 0, 0, 16, 1.5, 16, "dark"), b(.5, 1.5, .8, 1.6, 30, 15.4, "blue"), b(14.4, 1.5, .8, 15.5, 30, 15.4, "blue"), b(1.6, 1.5, 14.4, 14.4, 30, 15.4, "blue"), b(0, 30, 0, 16, 32, 16, "white"),
            b(2, 2, .4, 14, 29.5, 1.2, "blue"), b(3.4, 21, 0, 12.6, 26, .5, "white"), b(11.4, 14, -.2, 12.8, 16.6, .5, "dark"), *[b(3.4, y, .1, 12.6, y + .7, .5, "dark") for y in (4, 5.6, 7.2)]]


def shelter():
    e = [b(x, 0, z, x + 2, 38, z + 2, "green") for x in (0, 30, 62) for z in (18, 29)]
    e += [b(-1, 38, 6, 65, 40.5, 32, "green"), b(0, 37, 8, 64, 38, 9, "white"), b(2, 5, 29.6, 30, 36, 30.2, "pane"), b(32, 5, 29.6, 62, 36, 30.2, "pane"), b(.6, 5, 20, 1.2, 36, 29, "pane"),
          b(62.8, 5, 20, 63.4, 36, 29, "paper"), b(8, 8, 22, 56, 9.6, 28, "bench"), *[b(x, 0, 24, x + 2, 8, 26, "steel") for x in (12, 31, 50)],
          b(2, 0, 2.5, 3.6, 42, 4.1, "steel"), b(-2.4, 34, 3, 8, 44, 3.6, "blue", whole=True)]
    return e


thing("potholes_digger", "Abandoned Digger", 3, 3, 7, digger())
thing("potholes_roller", "Abandoned Road Roller", 2, 3, 4, roller())
thing("potholes_light_tower", "Site Light Tower", 1, 4, 1, tower())
thing("potholes_skip", "Rubble Skip", 2, 2, 3, skip())
thing("potholes_pipes", "Stack of Drain Pipes", 2, 2, 3, pipes())
thing("potholes_drum", "Cable Drum", 1, 2, 2, drum())
thing("potholes_toilet", "Site Toilet", 1, 2, 1, toilet())
thing("potholes_shelter", "Bus Shelter", 4, 3, 2, shelter())
cone = [b(2.5, 0, 2.5, 13.5, 1.2, 13.5, "orange"), b(5, 1.2, 5, 11, 4.6, 11, "orange"), b(5.6, 4.6, 5.6, 10.4, 7.4, 10.4, "white"), b(6.2, 7.4, 6.2, 9.8, 11, 9.8, "orange"), b(6.8, 11, 6.8, 9.2, 13.4, 9.2, "white"), b(7.2, 13.4, 7.2, 8.8, 15.4, 8.8, "orange")]
thing("potholes_cone", "Road Cone", 1, 1, 1, cone)
thing("potholes_cone_down", "Fallen Road Cone", 1, 1, 1, [dict(f=[e["f"][0], e["f"][2] - 2.4, 16 - e["t"][1]], t=[e["t"][0], e["t"][2] - 2.4, 16 - e["f"][1]], mat=e["mat"], turn=None, light=0, faces=None, whole=False) for e in cone])
thing("potholes_barrier", "Road Barrier", 1, 1, 1, [b(0, 9, 7.2, 16, 14, 8.4, "stripe"), b(0, 4, 7.4, 16, 6.4, 8.2, "white"), *[b(x, 0, 6.8, x + 1.4, 15, 8.8, "steel") for x in (1, 13.6)], *[b(x - .6, 0, 2, x + 2, 1, 14, "steel") for x in (1, 13.6)],
                                                         b(6.4, 14, 6.6, 9.6, 14.6, 9, "dark"), b(6.7, 14.6, 6.9, 9.3, 17.4, 8.7, "amber")])
thing("potholes_fence", "Site Fence", 1, 2, 1, [b(0, 1, 7.8, 16, 31, 8, "mesh", faces=["north", "south"]), b(0, 30.6, 7.3, 16, 32, 8.7, "steel"), b(0, 1, 7.3, 16, 2.2, 8.7, "steel"), b(0, 1, 7.3, 1.2, 32, 8.7, "steel"), b(14.8, 1, 7.3, 16, 32, 8.7, "steel"),
                                                     b(-1.4, 0, 3, 3.4, 2.4, 13, "concrete")])
for k, lab in (("dig", "Roadworks Sign"), ("way", "Diversion Sign")):
    thing(f"potholes_sign_{k}", lab, 1, 2, 1, [b(1, 6, 7, 15, 20, 7.6, k, whole=True), b(2.4, 0, 7.7, 3.6, 19, 8.7, "dark"), b(12.4, 0, 7.7, 13.6, 19, 8.7, "dark"),
                                                   b(2.2, 0, 3, 3.8, 1, 13, "dark"), b(12.2, 0, 3, 13.8, 1, 13, "dark")])
thing("potholes_road_sign", "Road Sign", 1, 3, 1, [b(7.2, 0, 7.6, 8.8, 44, 9.2, "steel"), b(1, 30, 6.8, 15, 44, 7.5, "stop", whole=True)])

# ------------------------------------------------------------------------------------------------ the cars that fell in: the Parking Lot's dead cars, rusted and dusted, any way up

for col in ("red", "blue", "white", "black"):
    src = json.load(open(R + f"blockstates/l1_car_{col}.json"))["variants"]
    var = {}
    for n in range(8):
        m = json.load(open(R + f"models/block/l1_car_{col}_p{n}.json"))
        for key, ref in m["textures"].items():
            tex = ref.split("/")[-1]
            out = f"potholes_wreck_{tex}"
            if not os.path.exists(R + f"textures/block/{out}.png") or out not in SHAPES.get("done", []):
                a = np.asarray(Image.open(R + f"textures/block/{tex}.png").convert("RGBA"), float).copy()
                r = np.random.default_rng(7)
                h, wd = a.shape[:2]
                g = np.asarray(Image.fromarray((r.random((max(2, h // 12), max(2, wd // 12))) * 255).astype(np.uint8)).resize((wd, h), Image.BICUBIC), float) / 255
                grey = a[..., :3].mean(-1, keepdims=True)
                a[..., :3] = a[..., :3] * .5 + grey * .22 + np.array([92, 78, 62]) * .24
                m2 = np.clip((g - .62) * 3.2, 0, 1) * (.35 + .65 * r.random((h, wd)))                  # rust in a bloom of specks, not in patches
                a[..., :3] = a[..., :3] * (1 - .8 * m2[..., None]) + np.array([104, 68, 46]) * .8 * m2[..., None]
                a[..., :3] *= (1 - .22 * (r.random(wd) > .82) * r.random(wd))[None, :, None]              # and grime run down
                Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).save(R + f"textures/block/{out}.png")
                SHAPES.setdefault("done", []).append(out)
            m["textures"][key] = f"backrooms:block/{out}"
        w(R + f"models/block/potholes_wreck_{col}_p{n}.json", m)
        for pose, x in (("wheels", 0), ("roof", 180), ("nose", 90)):
            for d, y in ROT.items(): var[f"facing={d},part={n},pose={pose}"] = {"model": f"backrooms:block/potholes_wreck_{col}_p{n}"} | ({"x": x} if x else {}) | ({"y": y} if y else {})
    w(R + f"blockstates/potholes_wreck_{col}.json", {"variants": var})
    w(R + f"items/potholes_wreck_{col}.json", json.load(open(R + f"items/l1_car_{col}.json")))
    NAMES[f"block.backrooms.potholes_wreck_{col}"] = "Fallen Car"
SHAPES.pop("done", None)

J = "src/main/java/net/lal/backrooms/potholes/LotShapes.java"
with open(J, "w") as fh:
    fh.write("package net.lal.backrooms.potholes;\n\n/** Made by tools/make_potholes_things.py: what stops you in each block of the lot's big things ({x, y, z, x, y, z}; null: nothing of it is there). */\nfinal class LotShapes {\n")
    fh.write("    static double[][] of(String name) {\n        return switch (name) {\n")
    for n, parts in SHAPES.items():
        fh.write(f'            case "{n}" -> new double[][]{{' + ", ".join("null" if q is None else "{" + ", ".join(str(v) for v in q) + "}" for q in parts) + "};\n")
    fh.write('            default -> throw new IllegalArgumentException(name);\n        };\n    }\n\n    private LotShapes() {}\n}\n')

p = R + "lang/en_us.json"
lang = json.load(open(p)); lang.update(NAMES)
open(p, "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
for t in ("wither_immune", "dragon_immune"):
    p = f"src/main/resources/data/minecraft/tags/block/{t}.json"
    d = json.load(open(p))
    d["values"] += [v for v in (k.replace("block.backrooms.", "backrooms:") for k in NAMES) if v not in d["values"]]
    open(p, "w").write(json.dumps(d, indent=1))
print(len(NAMES), "things")
