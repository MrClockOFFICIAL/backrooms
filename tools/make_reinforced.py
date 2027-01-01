#!/usr/bin/env python3
"""The reinforced blocks: their textures, models, drops, recipes, names and tags, all from the one list here (Java has the same one: facility/Reinforced.java).
Painted from scratch, 32 pixels to a block, in the colours of tools/make_facility.py. One bolt, one rivet, one stripe width for all of them.

    python3 tools/make_reinforced.py [--look OUT.png]
"""
import loot_format
import math, os, sys
import numpy as np
from PIL import Image
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from make_facility import A, D, M, STEEL, STEEL_D, STEEL_L, YELLOW, INK, put, lang, tag, shaped, shapeless, cut, full

N = 32
DYES = dict(white=(0xCF, 0xD1, 0xCE), orange=(0xC9, 0x6A, 0x2A), magenta=(0xA2, 0x4A, 0x94), light_blue=(0x5C, 0x9B, 0xBC), yellow=(0xCF, 0xA6, 0x38), lime=(0x74, 0xA2, 0x34), pink=(0xC2, 0x7C, 0x8E), gray=(0x4E, 0x52, 0x55),
            light_gray=(0x8E, 0x8F, 0x8A), cyan=(0x2C, 0x7C, 0x84), purple=(0x6C, 0x3C, 0x92), blue=(0x38, 0x42, 0x88), brown=(0x6A, 0x48, 0x32), green=(0x50, 0x62, 0x2E), red=(0x8A, 0x34, 0x30), black=(0x22, 0x23, 0x27))
title = lambda s: s.replace("_", " ").title()


# ---- painting ------------------------------------------------------------------------------------------------------------------
def rng(s): return np.random.default_rng(abs(hash_(s)) % 2 ** 32)
def hash_(s): import zlib; return zlib.crc32(s.encode())
Y, X = np.mgrid[0:N, 0:N]


def cloud(r, n, k=N):
    """Soft noise that repeats, about 0 to 1."""
    g = r.random((n, n)); y, x = np.mgrid[0:k, 0:k] * n / k; i, j = y.astype(int), x.astype(int); a, b = y - i, x - j; a, b = a * a * (3 - 2 * a), b * b * (3 - 2 * b)
    return (g[i, j] * (1 - a) + g[(i + 1) % n, j] * a) * (1 - b) + (g[i, (j + 1) % n] * (1 - a) + g[(i + 1) % n, (j + 1) % n] * a) * b


def base(c, r, fine=5, soft=12, brush=0):
    q = np.empty((N, N, 3)); q[:] = c; q += (r.normal(size=(N, N, 1))) * fine + ((cloud(r, 4) - .5) * .6 + (cloud(r, 8) - .5) * .4)[..., None] * soft * 2
    if brush: q += (r.random((N, 1, 1)) - .5) * brush
    return q


def edge(q, x0, y0, x1, y1, hi=26, lo=30):
    """A raised plate: lit from the top left."""
    q[y0, x0:x1] += hi; q[y0:y1, x0] += hi * .7; q[y1 - 1, x0:x1] -= lo; q[y0:y1, x1 - 1] -= lo * .7; return q


def groove(q, x0, y0, x1, y1, d=38):
    q[y0:y1, x0:x1] -= d; return q


def rivet(q, x, y, c=(134, 137, 140), s=3):
    for i in range(s):
        for j in range(s):
            if s > 2 and (i in (0, s - 1)) and (j in (0, s - 1)): continue
            q[(y + i) % N, (x + j) % N] = np.array(c, float) + (34 if i + j < s - 1 else -26 if i + j > s - 1 else 6)
    for j in range(s): q[(y + s) % N, (x + j + (0 if j else 1)) % N] -= 26
    return q


def rust(q, r, much=.3, streak=True):
    n = cloud(r, 5) * .55 + cloud(r, 10) * .3 + cloud(r, 16) * .15; t = np.quantile(n, 1 - much); k = np.clip((n - t) * 14, 0, 1)
    if streak:
        for x in range(N):
            if r.random() < .3:
                y0, l = r.integers(0, N), r.integers(4, 14)
                for i in range(l): k[(y0 + i) % N, x] = max(k[(y0 + i) % N, x], .55 * (1 - i / l))
    c = np.array((122, 70, 40)) + (cloud(r, 9) - .5)[..., None] * np.array((70, 46, 30)) + r.normal(size=(N, N, 1)) * 7
    dark = np.array((74, 42, 28)); c = np.where((n > t + .13)[..., None], c * .6 + dark * .4, c); return q * (1 - k[..., None]) + c * k[..., None]


def steel_plate(r): q = base(STEEL, r, 3, 7, 13); return edge(q, 0, 0, N, N, 16, 20)


def riveted_steel(r):
    q = base(STEEL, r, 3, 8, 11)
    for x0, y0, x1, y1 in ((0, 0, N, 16), (0, 16, N, N)): edge(q, x0, y0, x1, y1, 22, 30)
    for y in (2, 11, 18, 27):
        for x in (3, 11, 19, 27): rivet(q, x - 1, y)
    return q


def diamond_plate(r):
    q = base(STEEL, r, 3, 7, 5); k = np.zeros((N, N)); s = 8
    for i in range(N // s):
        for j in range(N // s):
            cx, cy, a = j * s + s / 2 - .5, i * s + s / 2 - .5, (1 if (i + j) % 2 else -1) * math.pi / 4
            for y in range(int(cy) - 5, int(cy) + 6):
                for x in range(int(cx) - 5, int(cx) + 6):
                    u, v = (x - cx) * math.cos(a) + (y - cy) * math.sin(a), -(x - cx) * math.sin(a) + (y - cy) * math.cos(a)
                    if abs(u) < 4.0 and abs(v) < 1.45 * (1 - (u / 4.4) ** 2): k[y % N, x % N] = 1
    lit, sh = k * (1 - np.roll(np.roll(k, 1, 0), 1, 1)), (1 - k) * np.roll(np.roll(k, 1, 0), 1, 1)
    q += k[..., None] * 16 + lit[..., None] * 30 - sh[..., None] * 34; return q


def bulkhead(r):
    q = base(STEEL_D, r, 3, 8, 9); edge(q, 0, 0, N, N, 34, 34); q[5:27, 5:27] -= 12
    for a in (5, 6): q[a, 5:27] -= 20; q[5:27, a] -= 14
    q[26, 5:27] += 22; q[5:27, 26] += 14
    edge(q, 9, 9, 23, 23, 26, 24); q[9:23, 9:23] += 9
    for x in (1, 28):
        for y in (1, 28): rivet(q, x, y, (150, 153, 156))
    for x in (14, 17): rivet(q, x, 1, s=2); rivet(q, x, 28, s=2)
    return q


def scrap(r):
    q = np.zeros((N, N, 3)); tint = [(108, 112, 118), (126, 122, 114), (92, 100, 104), (118, 108, 100), (100, 106, 98), (132, 132, 132), (88, 90, 98)]
    for i, (x0, y0, x1, y1) in enumerate(((0, 0, 13, 11), (13, 0, 32, 8), (13, 8, 24, 21), (24, 8, 32, 21), (0, 11, 13, 25), (0, 25, 20, 32), (13, 21, 20, 25), (20, 21, 32, 32))):
        p = base(tint[i % 7], r, 4, 14, 12); edge(p, x0, y0, x1, y1, 24, 34); q[y0:y1, x0:x1] = p[y0:y1, x0:x1]
    for x, y in ((2, 2), (9, 7), (15, 2), (27, 3), (15, 17), (28, 10), (2, 13), (9, 21), (3, 28), (15, 28), (22, 23), (28, 28)): rivet(q, x, y, s=2)
    for y in range(11, 25): q[y, 13] = np.array((150, 146, 138)) if y % 2 else np.array((86, 82, 78))                    # a bead of weld
    for x in range(20, 32): q[21, x] = np.array((150, 146, 138)) if x % 2 else np.array((86, 82, 78))
    return q


def caution(r, way=1):
    q = base(STEEL, r, 3, 6, 6); k = ((X * way + Y) % 16 < 8); q[k] = np.array(YELLOW) + (q[k] - np.array(STEEL)); q[~k] = np.array(INK) + (q[~k] - np.array(STEEL))
    w = cloud(r, 7) * .6 + cloud(r, 16) * .4; bare = w > .72; q[bare] = np.array(STEEL_L) - 12 + (r.random((N, N, 1)) * 16)[bare]; return edge(q, 0, 0, N, N, 18, 22)


def courses(r, c, w, h, mortar, vary=16, off=None, bevel=16):
    """Bricks: w by h, every other row half a brick along."""
    q = base(mortar, r, 6, 6)
    for i in range(N // h):
        for j in range(-1, N // w + 1):
            x0 = j * w + (w // 2 if i % 2 else 0); p = np.array(c, float) + r.normal() * vary * np.array((1, .8, .7)); n = r.normal(size=(h, w, 1)) * 6
            for y in range(h - 1):
                for x in range(w - 1): q[i * h + y, (x0 + x) % N] = p + n[y, x] + (bevel if y == 0 or x == 0 else -bevel if y == h - 2 or x == w - 2 else 0)
    return q


def strap(q, r, y=13, h=5, n=(3, 14, 25)):
    """A band of steel across it, bolted through."""
    b = base(STEEL_D, r, 3, 6, 6) + 14; q[y:y + h] = b[y:y + h]; q[y] += 26; q[y + h - 1] -= 26; q[(y + h) % N] -= 40
    for x in n: rivet(q, x, y + 1)
    return rust(q, r, .0, False) if False else q


def tie(q, x, y, r):
    """A tie plate: a square of steel and the end of the rod through it."""
    b = base(STEEL_D, r, 3, 5) + 12; q[y:y + 8, x:x + 8] = b[y:y + 8, x:x + 8]; edge(q, x, y, x + 8, y + 8, 30, 34); q[(y + 8) % N, x:x + 8] -= 34; return rivet(q, x + 2, y + 2, (150, 150, 150), 4)


def bricks(r): return strap(courses(r, (134, 70, 56), 16, 8, (146, 138, 128), 9), r, 13, 6)


def stone_bricks(r):
    q = courses(r, (122, 122, 120), 32, 16, (84, 84, 82), 3, bevel=20); q += (cloud(r, 9)[..., None] - .5) * 24; return strap(q, r, 13, 6)


def deepslate_bricks(r):
    q = courses(r, (74, 75, 80), 16, 16, (42, 42, 46), 4, bevel=14); q += (cloud(r, 9)[..., None] - .5) * 16; return strap(q, r, 13, 6)


CIN = (140, 140, 136)


def cinder(r, bar=True):
    q = courses(r, CIN, 32, 16, (100, 100, 97), 3, bevel=12); q += r.normal(size=(N, N, 1)) * 8; pits = r.random((N, N)) > .93; q[pits] -= 34
    if bar:                                                                                                            # one core knocked open, and the bar in it
        q[18:29, 3:12] = np.array((46, 45, 44)) + r.normal(size=(11, 9, 1)) * 5; q[18:29, 3] -= 14; q[28, 3:12] += 34; q[18:29, 11] += 24
        for y in range(17, 30): q[y, 6:9] = np.array((112, 74, 52)) + (26, 4, -22)[0] * np.array([[1], [.1], [-1]]) + (12 if y % 3 == 0 else 0)
    return q


def cinder_top(r, bar=True):
    q = base(CIN, r, 9, 10); edge(q, 0, 0, N, N, 12, 18)
    for x in (4, 18):
        q[7:25, x:x + 10] = np.array((50, 49, 48)) + r.normal(size=(18, 10, 1)) * 5; q[24, x:x + 10] += 40; q[7:25, x + 9] += 26
        if bar: rivet(q, x + 3, 14, (128, 84, 58), 4)
    return q


def concrete(c):
    def f(r):
        q = base(c, r, 2.6, 6); q[0] -= 9; q[:, 0] -= 7; q[1] += 6; air = r.random((N, N)) > .985; q[air] -= 20
        for x in (7, 23):
            for y in (7, 23):                                                                                          # where the ties went through the form
                for i in range(-2, 3):
                    for j in range(-2, 3):
                        d = math.hypot(i, j)
                        if d < 2.4: q[y + i, x + j] = q[y + i, x + j] * (.52 if d < 1.5 else .74) + (10 if i > 1 else 0)
        return q
    return f


def powder(c):
    def f(r):
        q = base(c, r, 11, 14) * .94 + 8; m = r.random((N, N)) > .955; q[m] = np.array((108, 78, 60)) + r.normal(size=(N, N, 1))[m] * 14; return q
    return f


def planks(r):
    q = np.zeros((N, N, 3))
    for i in range(4):
        c = np.array((150, 116, 72)) + r.normal() * 8; g = (cloud(r, 4) - .5) * 20; p = c + (np.sin((Y + g * .3) * 2.1 + i * 3) * 5)[..., None] + g[..., None] * .5 + r.normal(size=(N, N, 1)) * 4; edge(p, 0, i * 8, N, i * 8 + 8, 13, 34); q[i * 8:i * 8 + 8] = p[i * 8:i * 8 + 8]
        x = (9 + i * 13) % N; q[i * 8:i * 8 + 7, x] -= 34
    for x in (3, 25):                                                                                                  # two straps down it
        b = base(STEEL_D, r, 3, 5) + 14; q[:, x:x + 4] = b[:, x:x + 4]; q[:, x] += 24; q[:, x + 3] -= 26; q[:, (x + 4) % N] -= 24
        for y in (2, 10, 18, 26): rivet(q, x + 1, y + 1, s=2)
    return q


def rebar_concrete(r):
    q = concrete((132, 130, 124))(r); n = cloud(r, 6); k = np.zeros((N, N), bool); k[(n > .56) & (Y < 20) & (X > 10)] = True; q[k] = np.array((98, 92, 84)) + r.normal(size=(N, N, 1))[k] * 14; q[k & ~np.roll(k, 1, 0)] -= 34; q[k & ~np.roll(k, -1, 0)] += 24
    for x in (15, 23):
        for y in range(2, 20):
            if k[y, x]: q[y, x:x + 2] = np.array((128, 76, 44)) + (14 if y % 3 == 0 else -8)
    return q


def padded(r):
    q = np.empty((N, N, 3)); q[:] = (198, 188, 166); u, v = (X % 16 - 7.5) / 8, (Y % 16 - 7.5) / 8; h = (1 - u ** 4) * (1 - v ** 4); q *= (.62 + .4 * h)[..., None]; q += ((-u - v) * 11)[..., None] + r.normal(size=(N, N, 1)) * 3
    for x in (7, 23):
        for y in (7, 23): rivet(q, x, y, (168, 156, 132), 2)
    return q + (cloud(r, 5)[..., None] - .5) * 14


def lead(r):
    q = base((86, 90, 100), r, 4, 14, 4); edge(q, 0, 0, N, N, 16, 24); edge(q, 3, 3, 29, 29, -22, -20)
    for x in (0, 29):
        for y in (0, 14, 29): rivet(q, x, y, (112, 116, 126))
    q[8:24, 15:17] -= 14; q[8:24, 17] += 14; return q


def sandbags(r):
    q = np.empty((N, N, 3)); q[:] = (60, 50, 38)
    for i in range(4):
        for j in range(-1, 3):
            x0 = j * 16 + (8 if i % 2 else 0); c = np.array((160, 140, 104)) + r.normal() * 9
            for y in range(8):
                for x in range(16):
                    u, v = (x - 7.5) / 8, (y - 3.5) / 4.1; e = 1 - abs(u) ** 5 - abs(v) ** 3
                    if e > 0: q[i * 8 + y, (x0 + x) % N] = c * (.6 + .46 * min(1, e * 1.6)) - v * 15 - u * 6 + (7 if (x + y) % 2 else -7) + r.normal() * 4
            for y in range(1, 7): q[i * 8 + y, (x0 + 14) % N] -= 22                                                       # tied at one end
    return q


def glass(c, a, streak=26, seed=1):
    def f(r):
        q = np.empty((N, N, 4)); q[..., :3] = c; q[..., 3] = a
        for o, w in ((9, 2), (13, 1), (40, 3)): k = ((X + Y) >= o) & ((X + Y) < o + w); q[k, :3] += 40; q[k, 3] += streak
        return q
    return f


def wired(r):
    q = glass((184, 206, 200), 46, 20)(r)
    for o in range(0, N * 2, 8):
        for k in ((X + Y) % 8 == 0, (X - Y) % 8 == 0): q[k] = (96, 100, 102, 235)
    k = ((X + Y) % 8 == 0) & ((X - Y) % 8 == 0); q[k] = (150, 154, 156, 255); return q


def frosted(r): q = np.empty((N, N, 4)); q[..., :3] = np.array((206, 216, 216)) + (r.normal(size=(N, N, 1)) * 9) + (cloud(r, 8)[..., None] - .5) * 16; q[..., 3] = 205 + r.normal(size=(N, N)) * 10; return q


def armoured(r):
    q = glass((128, 176, 156), 96, 30)(r)
    for i, d in ((3, 18), (6, 12)): q[i:N - i, i, :3] -= d; q[i:N - i, N - 1 - i, :3] -= d; q[i, i:N - i, :3] -= d; q[N - 1 - i, i:N - i, :3] -= d; q[i:N - i, i, 3] += 40; q[i, i:N - i, 3] += 40; q[i:N - i, N - 1 - i, 3] += 40; q[N - 1 - i, i:N - i, 3] += 40
    return q


def rail(c, bolts=False):
    def f(r):
        q = base(c, r, 3, 6, 8); q[:, :2] += 14
        if bolts:
            for y in range(2, N, 8): rivet(q, 1, y, (150, 153, 156))
        return q
    return f


def grating(r):
    q = np.zeros((N, N, 4)); b = base(STEEL, r, 4, 8)
    for i in range(N):
        if i % 4 == 0: q[:, i, :3] = b[:, i] + 14; q[:, i, 3] = 255; q[:, (i + 1) % N, :3] = b[:, i] - 24; q[:, (i + 1) % N, 3] = 255
    for i in (0, 16): q[i:i + 2, :, :3] = b[i:i + 2] + 24; q[i:i + 2, :, 3] = 255
    q[0] = q[1] = (*np.array(STEEL_L), 255); q[:, 0] = (*np.array(STEEL_L), 255); q[N - 1] = q[:, N - 1] = (*np.array(STEEL_D), 255); return q


def door_part(top):
    def f(r):
        q = np.concatenate([base(STEEL, r, 3, 7, 10), np.full((N, N, 1), 255.)], 2); p = q[..., :3]; p[:, :2] += 18; p[:, -2:] -= 26
        if top:
            p[0:2] += 18; w = wired(r); q[5:25, 8:24] = w[5:25, 8:24]; q[5:25, 8:24, 3] = np.maximum(q[5:25, 8:24, 3], 1)
            for a in (4, 25): q[a, 7:25, :3] = np.array(STEEL_D) + (0 if a == 4 else 30)
            for a in (7, 24): q[4:26, a, :3] = np.array(STEEL_D) + (0 if a == 7 else 30)
            for x in (3, 26):
                for y in (3, 25): rivet(p, x, y)
        else:
            p[-2:] -= 26; edge(p, 5, 4, 27, 27, -20, -22); rivet(p, 2, 27); rivet(p, 26, 27); k = np.array(STEEL_L); q[8:12, 3:9, :3] = k; q[11, 3:9, :3] -= 40; q[7:14, 3:5, :3] = k - 18; q[24:30, 5:27, :3] = np.array(YELLOW) * .9; s = ((X + Y) % 8 < 4)[24:30, 5:27]; q[24:30, 5:27][s] = (*INK, 255)
        return q
    return f


def hatch(r):
    q = riveted_steel(r); q[4:28, 4:28] -= 8; edge(q, 4, 4, 28, 28, 24, 26); edge(q, 11, 13, 21, 19, 30, 30); q[13:19, 11:21] += 14; q[14:18, 13:19] -= 46; return q


# ---- the list ---------------------------------------------------------------------------------------------------------------------
# id: (name, painter, tier "r" or "a", {face: another texture})
SETS = {"reinforced_bricks": ("Reinforced Brick", bricks, "r"), "reinforced_stone_bricks": ("Reinforced Stone Brick", stone_bricks, "r"), "reinforced_deepslate_bricks": ("Reinforced Deepslate Brick", deepslate_bricks, "r"),
        "reinforced_cinder_block": ("Reinforced Cinder Block", cinder, "r"), **{f"{c}_reinforced_concrete": (title(c) + " Reinforced Concrete", concrete(v), "r") for c, v in DYES.items()},
        "steel_plate": ("Steel Plate", steel_plate, "r"), "riveted_steel": ("Riveted Steel", riveted_steel, "r"), "diamond_plate": ("Diamond Plate", diamond_plate, "r"), "caution_steel": ("Caution Steel", caution, "r"),
        "caution_steel_reversed": ("Reversed Caution Steel", lambda r: caution(r, -1), "r"), "rusted_steel_plate": ("Rusted Steel Plate", lambda r: rust(steel_plate(r), r, .5), "r"), "rusted_riveted_steel": ("Rusted Riveted Steel", lambda r: rust(riveted_steel(r), r, .5), "r"),
        "rusted_diamond_plate": ("Rusted Diamond Plate", lambda r: rust(diamond_plate(r), r, .45), "r"), "steel_bulkhead": ("Steel Bulkhead", bulkhead, "a"), "scrap_alloy_block": ("Scrap Alloy", scrap, "a"), "reinforced_planks": ("Reinforced Plank", planks, "r")}
PLURAL = {"reinforced_bricks", "reinforced_stone_bricks", "reinforced_deepslate_bricks", "reinforced_planks"}
WHOLE = {"scrap_alloy_block": "Scrap Alloy Block"}
GLASS = {"reinforced_glass": ("Reinforced Glass", glass((206, 222, 224), 34), "r", (112, 116, 120)), "wired_glass": ("Wired Glass", wired, "r", (112, 116, 120)), "frosted_reinforced_glass": ("Frosted Reinforced Glass", frosted, "r", (150, 154, 158)),
         "tinted_reinforced_glass": ("Tinted Reinforced Glass", glass((36, 34, 42), 214, 10), "r", (60, 62, 68)), "armoured_glass": ("Armoured Glass", armoured, "a", (58, 84, 74))}
PLAIN = {"cinder_block": ("Cinder Block", lambda r: cinder(r, False), ""), "exposed_rebar_concrete": ("Exposed Rebar Concrete", rebar_concrete, "r"), "lead_lined_panel": ("Lead-Lined Panel", lead, "r"), "padded_wall": ("Padded Wall", padded, ""), "sandbags": ("Sandbags", sandbags, "")}


def root(i): return i[:-1] if i in PLURAL else i[:-6] if i == "scrap_alloy_block" else i


def save(name, a):
    a = np.asarray(a).clip(0, 255).astype(np.uint8); p = A + f"textures/block/facility/{name}.png"; os.makedirs(os.path.dirname(p), exist_ok=True); im = Image.fromarray(a); im.save(p, optimize=True); return im


def T(n): return M + "block/facility/" + n
def model(n, o): put(A + f"models/block/facility/{n}.json", o); return M + "block/facility/" + n
def state(n, o): put(A + f"blockstates/{n}.json", o)
def item(n, m): put(A + f"items/{n}.json", {"model": {"type": "minecraft:model", "model": m}})


def drops(n, double=False):
    e = {"type": "minecraft:item", "name": M + n}
    if double: e["functions"] = [{"function": "minecraft:set_count", "conditions": [{"condition": "minecraft:block_state_property", "block": M + n, "properties": {"type": "double"}}], "count": 2, "add": False}]
    put(D + f"backrooms/loot_table/blocks/{n}.json", loot_format.new({"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [e]}]}))


def cube(n, tx): model(n, {"parent": "minecraft:block/cube_all" if len(tx) == 1 else "minecraft:block/cube_bottom_top", "textures": tx}); state(n, {"variants": {"": {"model": T(n)}}}); item(n, T(n)); drops(n)


FACE = {"north": 180, "south": 0, "east": 270, "west": 90}


def slab(n, of, tx):
    for s, p in (("", "slab"), ("_top", "slab_top")): model(n + s, {"parent": "minecraft:block/" + p, "textures": tx})
    state(n, {"variants": {"type=bottom": {"model": T(n)}, "type=top": {"model": T(n + "_top")}, "type=double": {"model": T(of)}}}); item(n, T(n)); drops(n, True)


def stairs(n, tx):
    for s, p in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")): model(n + s, {"parent": "minecraft:block/" + p, "textures": tx})
    v = {}
    for f, r in (("east", 0), ("south", 90), ("west", 180), ("north", 270)):
        for h in ("bottom", "top"):
            for s in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
                y = (r + (270 if s.endswith("left") and h == "bottom" else 90 if s.endswith("right") and h == "top" else 0)) % 360; o = {"model": T(n + ("" if s == "straight" else "_" + s[:5]))}
                if h == "top": o["x"] = 180
                if y: o["y"] = y
                if len(o) > 1: o["uvlock"] = True
                v[f"facing={f},half={h},shape={s}"] = o
    state(n, {"variants": v}); item(n, T(n)); drops(n)


def wall(n, tx):
    for s, p in (("_post", "template_wall_post"), ("_side", "template_wall_side"), ("_side_tall", "template_wall_side_tall"), ("_inventory", "wall_inventory")): model(n + s, {"parent": "minecraft:block/" + p, "textures": {"wall": tx}})
    m = [{"when": {"up": "true"}, "apply": {"model": T(n + "_post")}}]
    for h, s in (("low", "_side"), ("tall", "_side_tall")):
        for f, r in (("north", 0), ("east", 90), ("south", 180), ("west", 270)): m.append({"when": {f: h}, "apply": {"model": T(n + s), **({"y": r} if r else {}), "uvlock": True}})
    state(n, {"multipart": m}); item(n, T(n + "_inventory")); drops(n)


def joined(n, thick, frame):
    """Glass that joins: the pane alone, and a bar along each of the cube's twelve edges where neither side goes on."""
    t = thick; e = .03
    model(n, {"textures": {"g": T(n), "particle": T(n)}, "elements": [{"from": [e] * 3, "to": [16 - e] * 3, "faces": {f: {"uv": [0, 0, 16, 16], "texture": "#g", "cullface": f} for f in ("north", "south", "east", "west", "up", "down")}}]})
    parts = [{"apply": {"model": T(n)}}]; ax = {"west": (0, 0), "east": (0, 1), "down": (1, 0), "up": (1, 1), "north": (2, 0), "south": (2, 1)}; full_ = []
    d = list(ax)
    for i, a in enumerate(d):
        for b in d[i + 1:]:
            if ax[a][0] == ax[b][0]: continue
            lo, hi = [0, 0, 0], [16, 16, 16]
            for q in (a, b): k, s = ax[q]; lo[k], hi[k] = (16 - t, 16) if s else (0, t)
            long = ({0, 1, 2} - {ax[a][0], ax[b][0]}).pop(); el = {"from": lo, "to": hi, "faces": {}}
            for f in d:
                k, s = ax[f]
                if k == long: el["faces"][f] = {"uv": [0, 0, t, t], "texture": "#f", "cullface": f}; continue
                el["faces"][f] = {"uv": [0, 0, t, 16], "texture": "#f", **({"rotation": 90} if long != 1 and not (long == 2 and k == 1) else {}), **({"cullface": f} if f in (a, b) else {})}
            full_.append(el); parts.append({"when": {a: "false", b: "false"}, "apply": {"model": model(f"{n}_{a}_{b}", {"textures": {"f": T(frame), "particle": T(n)}, "elements": [el]})}})
    model(n + "_item", {"parent": "minecraft:block/block", "textures": {"g": T(n), "f": T(frame), "particle": T(n)}, "elements": [{"from": [e] * 3, "to": [16 - e] * 3, "faces": {f: {"uv": [0, 0, 16, 16], "texture": "#g"} for f in d}}] + full_})
    state(n, {"multipart": parts}); item(n, T(n + "_item")); drops(n)


def pane(n, of, frame):
    tx = {"pane": T(of), "edge": T(frame)}
    for s in ("post", "side", "side_alt", "noside", "noside_alt"): model(f"{n}_{s}", {"parent": f"minecraft:block/template_glass_pane_{s}", "textures": tx if "noside" not in s else {"pane": T(of)}})
    P = lambda s, y=0: {"model": T(f"{n}_{s}"), **({"y": y} if y else {})}
    state(n, {"multipart": [{"apply": P("post")}] + [{"when": {f: "true"}, "apply": a} for f, a in (("north", P("side")), ("east", P("side", 90)), ("south", P("side_alt")), ("west", P("side_alt", 90)))]
              + [{"when": {f: "false"}, "apply": a} for f, a in (("north", P("noside")), ("east", P("noside_alt")), ("south", P("noside_alt", 90)), ("west", P("noside", 270)))]})
    model(n, {"parent": "minecraft:item/generated", "textures": {"layer0": T(of)}}); item(n, T(n)); drops(n)


def bx(f, t, tex, skip=(), cull=()):
    q = {"north": (16 - t[0], 16 - t[1], 16 - f[0], 16 - f[1]), "south": (f[0], 16 - t[1], t[0], 16 - f[1]), "west": (f[2], 16 - t[1], t[2], 16 - f[1]), "east": (16 - t[2], 16 - t[1], 16 - f[2], 16 - f[1]), "up": (f[0], f[2], t[0], t[2]), "down": (f[0], 16 - t[2], t[0], 16 - f[2])}
    return {"from": list(f), "to": list(t), "faces": {k: {"uv": [min(16, max(0, c)) for c in v], "texture": tex, **({"cullface": k} if k in cull else {})} for k, v in q.items() if k not in skip}}


def others():
    save("steel_beam", rust(base(STEEL, rng("beam"), 3, 8, 10), rng("beam2"), .06)); b = "#t"                         # an I on its side, end to the top
    save("steel_grating", grating(rng("grating"))); save("reinforced_bars", rust(base(STEEL_D, rng("bars"), 3, 8, 4) + 10, rng("bars2"), .08))
    beam = model("steel_beam", {"parent": "minecraft:block/block", "textures": {"t": T("steel_beam"), "particle": T("steel_beam")}, "elements": [bx((1, 0, 0), (15, 16, 3), b, cull=("up", "down", "north")), bx((1, 0, 13), (15, 16, 16), b, cull=("up", "down", "south")), bx((6.5, 0, 3), (9.5, 16, 13), b, skip=("north", "south"), cull=("up", "down"))]})
    state("steel_beam", {"variants": {"axis=y": {"model": beam}, "axis=x": {"model": beam, "x": 90, "y": 90}, "axis=z": {"model": beam, "x": 90}}}); item("steel_beam", beam); drops("steel_beam")
    g = {"g": T("steel_grating"), "t": T("steel_beam"), "particle": T("steel_beam")}
    def grate(y):
        e = [{"from": [0, y + 2, 0], "to": [16, y + 2, 16], "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#g"}, "down": {"uv": [0, 0, 16, 16], "texture": "#g"}}}, {"from": [0, y + .6, 0], "to": [16, y + .6, 16], "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#g"}, "down": {"uv": [0, 0, 16, 16], "texture": "#g"}}}]
        return e + [bx((0, y, 0), (16, y + 2.1, .6), "#t"), bx((0, y, 15.4), (16, y + 2.1, 16), "#t"), bx((0, y, .6), (.6, y + 2.1, 15.4), "#t"), bx((15.4, y, .6), (16, y + 2.1, 15.4), "#t")]
    model("steel_grating", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": g, "elements": grate(0)}); model("steel_grating_top", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": g, "elements": grate(13.9)})
    state("steel_grating", {"variants": {"top=false": {"model": T("steel_grating")}, "top=true": {"model": T("steel_grating_top")}}}); item("steel_grating", T("steel_grating")); drops("steel_grating")
    B = {"t": T("reinforced_bars"), "particle": T("reinforced_bars")}
    model("reinforced_bars_post", {"textures": B, "elements": [bx((6.5, 0, 6.5), (9.5, 16, 9.5), "#t", cull=("up", "down"))]})
    side = [bx((7, 2, 0), (9, 4, 6.5), "#t", skip=("south",), cull=("north",)), bx((7, 12, 0), (9, 14, 6.5), "#t", skip=("south",), cull=("north",)), bx((7.1, 0, 1.5), (8.9, 16, 3.3), "#t", cull=("up", "down"))]
    model("reinforced_bars_side", {"textures": B, "elements": side}); state("reinforced_bars", {"multipart": [{"apply": {"model": T("reinforced_bars_post")}}] + [{"when": {f: "true"}, "apply": {"model": T("reinforced_bars_side"), **({"y": y} if y else {})}} for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))]})
    ib = [bx((x, 0, 7), (x + 2, 16, 9), "#t") for x in (1, 7, 13)] + [bx((0, y, 7.2), (16, y + 2, 8.8), "#t") for y in (2, 12)]
    model("reinforced_bars", {"parent": "minecraft:block/block", "textures": B, "elements": ib, "gui_light": "front", "display": {"gui": {"rotation": [0, 0, 0], "scale": [.95] * 3}, "ground": {"scale": [.5] * 3}, "fixed": {"scale": [1] * 3}, "firstperson_righthand": {"rotation": [0, -20, 0], "scale": [.6] * 3}, "thirdperson_righthand": {"rotation": [0, 0, 0], "scale": [.5] * 3}}}); item("reinforced_bars", T("reinforced_bars")); drops("reinforced_bars")
    for h, n in ((True, "top"), (False, "bottom")): save("reinforced_door_" + n, door_part(h)(rng("door")))
    tx = {"top": T("reinforced_door_top"), "bottom": T("reinforced_door_bottom")}; v = {}
    for h in ("top", "bottom"):
        for s in ("left", "left_open", "right", "right_open"): model(f"reinforced_door_{h}_{s}", {"parent": f"minecraft:block/door_{h}_{s}", "textures": tx})
    for f, r in (("east", 0), ("south", 90), ("west", 180), ("north", 270)):
        for h, hn in (("lower", "bottom"), ("upper", "top")):
            for s in ("left", "right"):
                for o in (False, True): y = (r + (0 if not o else 90 if s == "left" else 270)) % 360; v[f"facing={f},half={h},hinge={s},open={str(o).lower()}"] = {"model": T(f"reinforced_door_{hn}_{s}{'_open' if o else ''}"), **({"y": y} if y else {})}
    state("reinforced_door", {"variants": v}); save("reinforced_door_item", door_icon()); model("reinforced_door", {"parent": "minecraft:item/generated", "textures": {"layer0": T("reinforced_door_item")}}); item("reinforced_door", T("reinforced_door"))
    put(D + "backrooms/loot_table/blocks/reinforced_door.json", loot_format.new({"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": M + "reinforced_door", "conditions": [{"condition": "minecraft:block_state_property", "block": M + "reinforced_door", "properties": {"half": "lower"}}]}]}]}))
    save("reinforced_trapdoor", hatch(rng("hatch"))); v = {}
    for s in ("bottom", "top", "open"): model("reinforced_trapdoor_" + s, {"parent": "minecraft:block/template_orientable_trapdoor_" + s, "textures": {"texture": T("reinforced_trapdoor")}})
    for f, r in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for h in ("bottom", "top"):
            for o in (False, True): y = (r + (180 if o and h == "top" else 0)) % 360; v[f"facing={f},half={h},open={str(o).lower()}"] = {"model": T("reinforced_trapdoor_" + ("open" if o else h)), **({"x": 180} if o and h == "top" else {}), **({"y": y} if y else {})}
    state("reinforced_trapdoor", {"variants": v}); item("reinforced_trapdoor", T("reinforced_trapdoor_bottom")); drops("reinforced_trapdoor")


def door_icon():
    r = rng("door"); t, b = door_part(True)(r), door_part(False)(rng("door")); im = Image.fromarray(np.concatenate([t, b]).clip(0, 255).astype(np.uint8)).resize((16, 32), Image.BOX); o = Image.new("RGBA", (32, 32)); o.paste(im, (8, 0)); return np.asarray(o)


# ---- recipes: docs/plans/reinforced-blocks-and-doors.md, section 5 -----------------------------------------------------------------
def recipes():
    ring = lambda n, what, mid, out, k=8: shaped(n, ["XXX", "XoX", "XXX"], {"X": what, "o": mid}, out, k, "building")
    V = "minecraft:"
    shaped("reinforced_glass", ["GG", "GG", "S "], {"G": V + "glass", "S": "steel_ingot"}, "reinforced_glass", 4, "building"); shaped("wired_glass", ["GG", "GG", "W "], {"G": V + "glass", "W": "wire_mesh"}, "wired_glass", 4, "building")
    shaped("frosted_reinforced_glass", ["GG", "GG", "Q "], {"G": "reinforced_glass", "Q": V + "quartz"}, "frosted_reinforced_glass", 4, "building"); shaped("tinted_reinforced_glass", [" A ", "AGA", " A "], {"G": "reinforced_glass", "A": V + "amethyst_shard"}, "tinted_reinforced_glass", 2, "building")
    shaped("observation_window", ["RGR", "G G", "RGR"], {"G": "reinforced_glass", "R": "rebar"}, "observation_window", 4, "building"); shaped("armoured_glass", ["GG", "GG", "A "], {"G": "reinforced_glass", "A": "reinforced_alloy"}, "armoured_glass", 4, "building")
    for g in GLASS: shaped(g + "_pane", ["GGG", "GGG"], {"G": g}, g + "_pane", 16, "building")
    ring("reinforced_bricks", V + "bricks", "rebar", "reinforced_bricks"); ring("reinforced_stone_bricks", V + "stone_bricks", "rebar", "reinforced_stone_bricks"); ring("reinforced_deepslate_bricks", V + "deepslate_bricks", "rebar", "reinforced_deepslate_bricks")
    shaped("cinder_block", ["SS", "SS", "G "], {"S": V + "stone", "G": V + "gravel"}, "cinder_block", 4, "building"); ring("reinforced_cinder_block", "cinder_block", "rebar", "reinforced_cinder_block"); ring("reinforced_planks", "#minecraft:planks", "rebar", "reinforced_planks")
    for c in DYES: ring(f"{c}_reinforced_concrete_powder", f"{V}{c}_concrete_powder", "rebar", f"{c}_reinforced_concrete_powder"); cut(f"exposed_rebar_concrete_from_{c}", f"{c}_reinforced_concrete", "exposed_rebar_concrete")
    shaped("steel_plate", ["SS", "SS"], {"S": "steel_ingot"}, "steel_plate", 4, "building")
    for k in ("riveted_steel", "diamond_plate", "caution_steel", "caution_steel_reversed"): cut(k, "steel_plate", k)
    for k in ("steel_plate", "riveted_steel", "diamond_plate"): shapeless("rusted_" + k, [k, V + "water_bucket"], "rusted_" + k, 1, "building")
    shaped("steel_beam", ["S", "S", "S"], {"S": "steel_ingot"}, "steel_beam", 4, "building"); shaped("steel_grating", ["SSS"], {"S": "steel_ingot"}, "steel_grating", 4, "building"); shaped("reinforced_bars", ["S S", " S "], {"S": "steel_ingot"}, "reinforced_bars", 8, "building")
    shaped("steel_bulkhead", ["PP", "PP", "A "], {"P": "steel_plate", "A": "reinforced_alloy"}, "steel_bulkhead", 4, "building"); shaped("scrap_alloy_block", ["XXX"] * 3, {"X": "scrap_alloy"}, "scrap_alloy_block", 1, "building")
    shaped("reinforced_door", ["SS"] * 3, {"S": "steel_ingot"}, "reinforced_door", 3, "building"); shaped("reinforced_trapdoor", ["SSS", " S "], {"S": "steel_ingot"}, "reinforced_trapdoor", 2, "building")
    shaped("padded_wall", ["WW", "WW", "P "], {"W": V + "white_wool", "P": "#minecraft:planks"}, "padded_wall", 4, "building"); shaped("lead_lined_panel", ["PP", "PP", " A"], {"P": "steel_plate", "A": "reinforced_alloy"}, "lead_lined_panel", 4, "building")
    shaped("sandbags", ["SS", "SS", "P "], {"S": V + "sand", "P": V + "paper"}, "sandbags", 4, "building")
    for n in SETS:
        r = root(n); cut(r + "_stairs", n, r + "_stairs"); cut(r + "_slab", n, r + "_slab", 2); cut(r + "_wall", n, r + "_wall")
    for n in ("padded_wall", "sandbags"): cut(SLABS[n], n, SLABS[n], 2)


SLABS = {"padded_wall": "padded_wall_slab", "sandbags": "sandbag_slab"}


def main():
    names, ids, show = {}, {"r": [], "a": [], "": []}, []
    for n, (name, f, tier) in SETS.items():
        show.append(save(n, f(rng(n)))); tx = {"all": T(n)}; side = {"side": T(n), "top": T(n), "bottom": T(n)}
        if n == "reinforced_cinder_block": save(n + "_top", cinder_top(rng("ct"))); side = {"side": T(n), "top": T(n + "_top"), "bottom": T(n + "_top")}; tx = side
        r = root(n); cube(n, tx); stairs(r + "_stairs", side); slab(r + "_slab", n, side); wall(r + "_wall", T(n))
        names.update({n: WHOLE.get(n, name + ("s" if n in PLURAL else "")), r + "_stairs": name + " Stairs", r + "_slab": name + " Slab", r + "_wall": name + " Wall"}); ids[tier] += [n, r + "_stairs", r + "_slab", r + "_wall"]
    for n, (name, f, tier, c) in GLASS.items():
        im = save(n, f(rng(n))); show.append(im.convert("RGB")); save(n + "_frame", rail(c)(rng(n + "f"))); joined(n, 1, n + "_frame"); pane(n + "_pane", n, n + "_frame"); names.update({n: name, n + "_pane": name + " Pane"}); ids[tier] += [n, n + "_pane"]
    save("observation_window", glass((196, 216, 220), 30)(rng("ow"))); save("observation_window_frame", rail(STEEL, True)(rng("owf"))); joined("observation_window", 3, "observation_window_frame"); names["observation_window"] = "Observation Window"; ids["r"].append("observation_window")
    for n, (name, f, tier) in PLAIN.items():
        show.append(save(n, f(rng(n)))); tx = {"all": T(n)}
        if n == "cinder_block": save(n + "_top", cinder_top(rng("ct"), False)); tx = {"side": T(n), "top": T(n + "_top"), "bottom": T(n + "_top")}
        cube(n, tx); names[n] = name; ids[tier].append(n)
        if n in SLABS: slab(SLABS[n], n, {"side": T(n), "top": T(n), "bottom": T(n)}); names[SLABS[n]] = name.rstrip("s") + " Slab"; ids[tier].append(SLABS[n])
    for c, v in DYES.items(): n = f"{c}_reinforced_concrete_powder"; save(n, powder(v)(rng(n))); cube(n, {"all": T(n)}); names[n] = title(c) + " Reinforced Concrete Powder"
    others(); more = {"steel_beam": "Steel Beam", "steel_grating": "Steel Grating", "reinforced_bars": "Reinforced Bars", "reinforced_door": "Reinforced Door", "reinforced_trapdoor": "Reinforced Trapdoor"}; names.update(more); ids["r"] += list(more)
    recipes(); lang({"block.backrooms." + k: v for k, v in names.items()}); full_ = lambda l: [M + x for x in l]
    tag("backrooms/tags/block/reinforced", full_(ids["r"])); tag("backrooms/tags/block/anomalous_proof", full_(ids["a"]) + ["minecraft:obsidian", "minecraft:crying_obsidian", "minecraft:reinforced_deepslate", "minecraft:bedrock"])
    iron = [x for x in ids["r"] + ids["a"] if x != "lead"]; tag("minecraft/tags/block/mineable/pickaxe", full_(iron + ["cinder_block"])); tag("minecraft/tags/block/needs_iron_tool", full_(iron)); tag("minecraft/tags/block/mineable/shovel", full_(["sandbags", "sandbag_slab"] + [f"{c}_reinforced_concrete_powder" for c in DYES]))
    alls = sum(ids.values(), []); tag("minecraft/tags/block/walls", full_(x for x in alls if x.endswith("_wall") and x != "padded_wall")); tag("minecraft/tags/block/stairs", full_(x for x in alls if x.endswith("_stairs"))); tag("minecraft/tags/block/slabs", full_(x for x in alls if x.endswith("_slab")))
    tag("minecraft/tags/block/occludes_vibration_signals", full_(["padded_wall", "padded_wall_slab"])); tag("minecraft/tags/block/dampens_vibrations", full_(["padded_wall", "padded_wall_slab"]))
    print(len(names), "blocks")
    if "--look" in sys.argv:
        o = Image.new("RGB", (8 * 200, -(-len(show) // 8) * 200)); 
        for i, im in enumerate(show): t = Image.new("RGB", (64, 64)); [t.paste(im.convert("RGB"), p) for p in ((0, 0), (32, 0), (0, 32), (32, 32))]; o.paste(t.resize((192, 192), 0), (i % 8 * 200, i // 8 * 200))
        o.save(sys.argv[sys.argv.index("--look") + 1])


if __name__ == "__main__": main()
