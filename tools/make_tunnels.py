#!/usr/bin/env python3
"""What the tunnels under the clock town are made of, the metal lump that opens the way in, and the machine under the Base.

    python3 tools/make_tunnels.py [sheet.png]

Writes textures/block/town_duct_*.png and friends with their models, blockstates, item definitions and names (net.lal.backrooms.clock.TunnelBlocks,
TownGate, ClockBlocks). Everything is drawn here from nothing.
"""
import json
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

R = "src/main/resources/assets/backrooms/"
T = R + "textures/block/"
B = "backrooms:block/"
P = 32
lang = json.load(open(R + "lang/en_us.json"))
ROT = {"north": 0, "east": 90, "south": 180, "west": 270}
made = []


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(obj, open(path, "w"), indent=1)


def rng(name): return np.random.default_rng(sum(ord(c) * (i + 7) for i, c in enumerate(name)) + 3012)


def save(name, a, meta=None):
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).save(T + name + ".png")
    made.append(name)
    if meta: w(T + name + ".png.mcmeta", {"animation": meta})


def noise(r, k, h=P, wd=P):
    """Smooth, and it meets itself at the edges."""
    g = r.random((k, k))
    g = np.pad(g, ((0, 1), (0, 1)), mode="wrap")
    y, x = np.linspace(0, k, h, endpoint=False), np.linspace(0, k, wd, endpoint=False)
    yi, xi = y.astype(int), x.astype(int)
    fy, fx = (y - yi)[:, None], (x - xi)[None]
    fy, fx = fy * fy * (3 - 2 * fy), fx * fx * (3 - 2 * fx)
    a, b, c, d = g[yi][:, xi], g[yi][:, xi + 1], g[yi + 1][:, xi], g[yi + 1][:, xi + 1]
    return (a * (1 - fx) + b * fx) * (1 - fy) + (c * (1 - fx) + d * fx) * fy


def base(name, col, amp=16, grain=5):
    r = rng(name)
    n = (noise(r, 4) - .5) * amp + (noise(r, 8) - .5) * amp * .6 + (r.random((P, P)) - .5) * grain
    return np.array(col, float)[None, None] + n[..., None]


def item(n, title, mdl=None):
    w(R + f"items/{n}.json", {"model": {"type": "minecraft:model", "model": B + (mdl or n)}})
    lang["block.backrooms." + n] = title


def cube(n, title, a):
    save(n, a)
    w(R + f"models/block/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": B + n}})
    w(R + f"blockstates/{n}.json", {"variants": {"": {"model": B + n}}})
    item(n, title)


def family(n, title, a):
    cube(n, title, a)
    t = {"bottom": B + n, "top": B + n, "side": B + n}
    for k, p in (("_slab", "slab"), ("_slab_top", "slab_top")): w(R + f"models/block/{n}{k}.json", {"parent": "minecraft:block/" + p, "textures": t})
    w(R + f"blockstates/{n}_slab.json", {"variants": {"type=bottom": {"model": B + n + "_slab"}, "type=top": {"model": B + n + "_slab_top"}, "type=double": {"model": B + n}}})
    item(n + "_slab", title + " Slab")
    s = n + "_stairs"
    for k, p in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")): w(R + f"models/block/{s}{k}.json", {"parent": "minecraft:block/" + p, "textures": t})
    v = {}
    for f, y0 in (("east", 0), ("south", 90), ("west", 180), ("north", 270)):
        for half in ("bottom", "top"):
            for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
                y = y0
                if half == "bottom" and shape.endswith("left"): y -= 90
                if half == "top" and shape.endswith("right"): y += 90
                m = {"model": B + s + ("" if shape == "straight" else "_" + shape.split("_")[0])}
                if half == "top": m["x"] = 180
                if y % 360: m["y"] = y % 360
                if len(m) > 1: m["uvlock"] = True
                v[f"facing={f},half={half},shape={shape}"] = m
    w(R + f"blockstates/{s}.json", {"variants": v})
    item(s, title + " Stairs")


def el(x0, y0, z0, x1, y1, z1, tex, emit=0, uv=None, rot=None, skip=()):
    f = {}
    for d in ("north", "south", "east", "west", "up", "down"):
        if d in skip: continue
        f[d] = {"texture": "#" + tex}
        if uv: f[d]["uv"] = uv
    e = {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": f}
    if emit: e["light_emission"] = emit
    if rot: e["rotation"] = rot
    return e


def model(n, tex, els): w(R + f"models/block/{n}.json", {"parent": "minecraft:block/block", "textures": tex | {"particle": next(iter(tex.values()))}, "elements": els})


def facing(n, title, tex, els, extra=None):
    """On the wall behind it: modelled looking north, its back at z = 16."""
    model(n, tex, els)
    w(R + f"blockstates/{n}.json", {"variants": {f"facing={f}": {"model": B + n} | ({"y": y} if y else {}) for f, y in ROT.items()}})
    item(n, title)


def axis(n, title, tex, els):
    model(n, tex, els)
    w(R + f"blockstates/{n}.json", {"variants": {"axis=z": {"model": B + n}, "axis=x": {"model": B + n, "y": 90}}})
    item(n, title)


# ------------------------------------------------------------------ concrete

CON, OLD = (126, 124, 117), (99, 97, 90)


def poured(name, col=CON, streaks=5, seams=True, pits=14):
    r = rng(name)
    a = base(name, col, 20, 7)
    if seams:
        a[0] *= .76; a[1] *= 1.07
        for x in (7, 24): a[7, x] *= .55; a[7, x + 1] *= .8; a[23, x] *= .55; a[23, x + 1] *= .8                       # the tie holes
    for _ in range(pits):
        y, x = r.integers(2, P, 2)
        a[y, x] *= .8
    for _ in range(streaks):                                                                    # what has run down it
        x, y, l, k = r.integers(0, P), r.integers(0, 14), r.integers(8, 26), r.random() * .12 + .06
        for i in range(l):
            if y + i < P: a[y + i, x % P] *= 1 - k * (1 - i / l)
            if r.random() < .12: x += r.integers(-1, 2)
    return a


def cracks(a, name, n=2, dark=.45):
    r = rng(name + "crack")
    for _ in range(n):
        x, y = float(r.integers(4, 28)), 0.
        while y < P:
            a[int(y) % P, int(x) % P] *= dark
            a[int(y) % P, int(x + 1) % P] *= 1.1
            y += 1
            x += r.normal(0, .9)
    return a


def rust(a, name, x0, n, y0=6):
    r = rng(name + "rust")
    for _ in range(n):
        x, l = x0 + r.integers(-3, 4), r.integers(8, 24)
        for i in range(l):
            if y0 + i < P: a[y0 + i, x % P] = a[y0 + i, x % P] * .55 + np.array((128, 66, 30)) * .45 * (1 - i / l) + a[y0 + i, x % P] * .45 * (i / l)
    return a


family("town_duct_concrete", "Tunnel Concrete", poured("town_duct_concrete"))
cube("town_duct_stain", "Stained Tunnel Concrete", rust(poured("town_duct_stain", streaks=12), "s", 15, 6))
cube("town_duct_crack", "Cracked Tunnel Concrete", cracks(poured("town_duct_crack"), "c"))
a = poured("town_duct_band", streaks=2)
r = rng("band")
worn = noise(r, 7) + r.random((P, P)) * .35
band = np.zeros((P, P), bool); band[9:23] = True
keep = band & (worn < 1.02)
a[keep] = a[keep] * .25 + np.array((176, 138, 44)) * .75
a[9] *= .8; a[22] *= .8
cube("town_duct_band", "Painted Tunnel Concrete", a)
cube("town_duct_wet", "Wet Tunnel Concrete", poured("town_duct_wet", OLD, 16))
a = poured("town_duct_lime", OLD, 6)
k = np.clip((noise(rng("lime"), 5) * .6 + noise(rng("lime2"), 16, P, P) * .4 - np.linspace(.42, .74, P)[:, None]) * 4, 0, .62)[..., None]
a = a * (1 - k) + np.array((190, 187, 174)) * k                                                   # what the damp has left behind, from the top down
cube("town_duct_lime", "Limed Tunnel Concrete", a)
a = base("town_duct_floor", (108, 106, 100), 14, 9)
a[0] *= .7; a[:, 0] *= .7; a[1, 1:] *= 1.06
cube("town_duct_floor", "Tunnel Floor Slabs", a)
a = base("town_duct_floor_wet", (78, 80, 78), 26, 5)
a[0] *= .7; a[:, 0] *= .7
m = noise(rng("pud"), 4) > .52
a[m] = a[m] * .55 + np.array((54, 66, 72)) * .4
a[m & (noise(rng("glint"), 9) > .74)] += 34
cube("town_duct_floor_wet", "Wet Tunnel Floor", a)
a = base("town_duct_grate", (74, 76, 78), 8, 4)
for y in range(P):
    for x in range(P):
        if x % 8 in (0, 1): a[y, x] = (112, 114, 116)
        elif y % 4 != 0: a[y, x] = (18, 18, 20)
a[0] = a[0] * .4 + 60; a[:, 0] = (128, 130, 132)
cube("town_duct_grate", "Tunnel Floor Grating", a)

# ------------------------------------------------------------------ brick


def bricks(name, cols, mortar, course=8, length=16, out=.0, damp=0., worn=0.):
    r = rng(name)
    a = base(name, mortar, 10, 9)
    for row in range(P // course):
        off = (length // 2) * (row % 2)
        for i in range(P // length):
            c = np.array(cols[r.integers(0, len(cols))], float) * (r.random() * .22 + .88)
            for y in range(row * course + 1, (row + 1) * course):
                for k in range(1, length):
                    x = (off + i * length + k) % P
                    e = 1.12 if y == row * course + 1 else .84 if y == (row + 1) * course - 1 else 1
                    if k == length - 1: e *= .86
                    a[y, x] = c * e + (r.random() - .5) * 13
            if r.random() < worn:                                                               # the face of it has come away
                cx, cy = (off + i * length + r.integers(3, 12)) % P, row * course + 4
                for y in range(P):
                    for x in range(P):
                        if (min(abs(x - cx), P - abs(x - cx)) / 5) ** 2 + ((y - cy) / 3) ** 2 < 1 + r.random() * .3: a[y, x] = np.array(mortar) * (.62 + r.random() * .2)
    if damp:
        n = noise(rng(name + "d"), 4) * .6 + noise(rng(name + "e"), 9) * .4
        k = np.clip((n - (1 - damp)) * 5, 0, 1)[..., None]
        a = a * (1 - k * .42) + np.array((40, 52, 38)) * k * .3
    return a


RED = [(134, 74, 54), (122, 66, 50), (146, 84, 60), (112, 62, 50), (128, 80, 62)]
SOOT = [(82, 54, 44), (72, 48, 42), (92, 60, 46), (64, 46, 42)]
family("town_duct_brick", "Tunnel Brick", bricks("town_duct_brick", RED, (112, 102, 90)))
cube("town_duct_damp", "Damp Tunnel Brick", bricks("town_duct_damp", RED, (96, 90, 80), damp=.62))
cube("town_duct_worn", "Worn Tunnel Brick", bricks("town_duct_worn", RED, (112, 102, 90), worn=.45))
family("town_duct_deep", "Old Tunnel Brick", bricks("town_duct_deep", SOOT, (62, 54, 48)))
cube("town_duct_deep_damp", "Damp Old Brick", bricks("town_duct_deep_damp", SOOT, (56, 50, 46), damp=.7))
for n, k in (("town_duct_patch", .5), ("town_duct_patch_more", .34)):                              # the concrete has come off the brick that was there first
    c, b = poured(n), bricks(n + "b", RED, (108, 98, 86))
    m = noise(rng(n), 3) * .7 + noise(rng(n + "2"), 8) * .3
    hole = m > k
    edge = hole & ~(np.roll(hole, 1, 0) & np.roll(hole, -1, 0) & np.roll(hole, 1, 1) & np.roll(hole, -1, 1))
    c[hole] = b[hole] * .92
    c[edge] *= .6
    cube(n, "Broken Tunnel Concrete", c)
a = np.zeros((P, P, 3))                                                                          # floor: bricks on their edges, herringbone
r = rng("herring")
for y in range(P):
    for x in range(P):
        u, v = x // 4, y // 4
        d = (u - v) % 4
        if d < 2: idx, ex, ey = (u - d, v), (x - (u - d) * 4), y % 4
        else: idx, ex, ey = (u, v - (3 - d)), x % 4, y - (v - (3 - d)) * 4
        q = np.random.default_rng(abs(hash((idx[0] % 8, idx[1] % 8))) % 9999)
        c = np.array(RED[q.integers(0, 5)]) * .78 * (q.random() * .2 + .9)
        a[y, x] = c * (.62 if ex == 0 or ey == 0 else 1) + (r.random() - .5) * 9
cube("town_duct_herring", "Tunnel Brick Floor", a)


def metal(name, col, amp=14, grain=6):
    a = base(name, col, amp, grain)
    a *= (1 + (noise(rng(name + "b"), 16, P, P) - .5) * .12)[..., None]
    return a


BR, BRD = (150, 112, 52), (104, 78, 40)
a = metal("town_duct_brass", BR, 26)
for k in range(P): a[0, k] *= .6; a[k, 0] *= .6; a[31, k] *= .74; a[k, 31] *= .74; a[1, k] *= 1.2; a[k, 1] *= 1.15
for x, y in ((4, 4), (27, 4), (4, 27), (27, 27), (15, 4), (15, 27)):
    a[y:y + 2, x:x + 2] *= 1.35; a[y + 2, x:x + 3] *= .6
m = noise(rng("verdi"), 6) > .7
a[m] = a[m] * .62 + np.array((74, 110, 92)) * .38
cube("town_duct_brass", "Riveted Brass", a)
a = metal("town_duct_brass_floor", BRD, 18)
for y in range(P):
    for x in range(P):
        if (x + y) % 8 == 0 and (x // 4 + y // 4) % 2 == 0 or (x - y) % 8 == 0 and (x // 4 + y // 4) % 2 == 1: a[y, x] *= 1.42
a[0] *= .55; a[:, 0] *= .55
cube("town_duct_brass_floor", "Brass Tread Plate", a)
a = bricks("town_duct_rib", SOOT, (62, 54, 48))                                                    # a brass band up the wall
bd = metal("rib", BR, 22)
a[:, 9:23] = bd[:, 9:23]; a[:, 9] *= .6; a[:, 22] *= .55; a[:, 10] *= 1.2
for y in (4, 12, 20, 28): a[y:y + 2, 12:14] *= 1.4; a[y:y + 2, 18:20] *= 1.4; a[y + 2, 12:14] *= .6; a[y + 2, 18:20] *= .6
cube("town_duct_rib", "Brass-Banded Brick", a)

# the number of the layer, on its own kind of wall
DIG = {"1": "010110010010111", "2": "111001111100111", "3": "111001111001111", "4": "101101111001001", "5": "111100111001111", "6": "111100111101111", "7": "111001010010010", "8": "111101111101111"}
for n in "12345678":
    k = int(n)
    a = poured("mark" + n, streaks=4) if k <= 2 else poured("mark" + n, OLD) if k == 3 else bricks("mark" + n, RED if k < 7 else SOOT, (100, 92, 80))
    ink = (176, 138, 44) if k <= 2 else (188, 182, 166)
    r = rng("ink" + n)
    if k > 5:                                                                                     # a cast plate
        a[4:28, 8:24] = metal("pl" + n, BR, 20)[4:28, 8:24]
        a[4, 8:24] *= 1.3; a[27, 8:24] *= .5; a[4:28, 8] *= 1.2; a[4:28, 23] *= .5
        ink = (38, 28, 18)
    for y in range(5):
        for x in range(3):
            if DIG[n][y * 3 + x] != "1": continue
            for i in range(4):
                for j in range(4):
                    if k > 5 or r.random() > .14: a[6 + y * 4 + i, 10 + x * 4 + j] = np.array(ink) * (r.random() * .14 + .9)
    cube("town_duct_level_" + n, "Level " + n + " Mark", a)

# ------------------------------------------------------------------ things on the walls and along the ceiling

lag = metal("town_duct_lagging", (150, 144, 128), 22, 9)                                             # wrapped pipe: canvas and bands
for x in (0, 1, 16, 17): lag[:, x] *= .7
save("town_duct_lagging", lag)
st = metal("town_duct_steel", (104, 108, 110), 16)
save("town_duct_steel", st)
rd = metal("town_duct_red", (128, 48, 36), 22)
save("town_duct_red", rd)
bp = metal("town_duct_brass_pipe", (168, 122, 56), 20)
bp[::16] *= .7
save("town_duct_brass_pipe", bp)
gl = np.zeros((P, P, 3)); gl[:] = (255, 236, 190)
save("town_duct_glow", gl)
ga = np.zeros((P, P, 3)); ga[:] = (255, 190, 104)
save("town_duct_glow_warm", ga)
dk = metal("town_duct_black", (34, 32, 32), 8)
save("town_duct_black", dk)


def tube(x0, y0, x1, y1, t, z0=0, z1=16, skip=()):
    """A round-looking pipe along z: a plus of two boxes."""
    d = (x1 - x0) * .22
    return [el(x0 + d, y0, z0, x1 - d, y1, z1, t, skip=skip), el(x0, y0 + d, z0, x1, y1 - d, z1, t, skip=skip)]


axis("town_duct_pipe", "Lagged Pipe", {"a": B + "town_duct_lagging", "b": B + "town_duct_steel"},
     tube(3, 4, 13, 14, "a") + tube(2, 3, 14, 15, "b", 7, 9) + [el(7, 14, 7.3, 9, 16, 8.7, "b")])
axis("town_duct_pipes", "Tunnel Pipes", {"a": B + "town_duct_steel", "b": B + "town_duct_red", "c": B + "town_duct_black"},
     tube(1, 9, 6, 14, "a") + tube(6.5, 10, 10.5, 14, "b") + tube(11, 11, 14, 14, "a") + [el(.5, 14, 7, 15.5, 15, 9, "c"), el(1.5, 14, 7, 2.5, 16, 9, "c"), el(13, 14, 7, 14, 16, 9, "c")])
axis("town_duct_brass_pipe", "Brass Pipe", {"a": B + "town_duct_brass_pipe", "b": B + "town_duct_black"},
     tube(4, 6, 12, 14, "a") + tube(3, 5, 13, 15, "a", 6.5, 9.5) + [el(7, 14, 7.3, 9, 16, 8.7, "b")])
axis("town_duct_brass_pipes", "Brass Pipes", {"a": B + "town_duct_brass_pipe", "b": B + "town_duct_black"},
     tube(1, 10, 5, 14, "a") + tube(6, 9, 11, 14, "a") + tube(12, 11, 15, 14, "a") + [el(.5, 14, 7, 15.5, 15, 9, "b"), el(7, 15, 7, 9, 16, 9, "b")])


def bulkhead(glass, emit): return [el(3.5, 4.5, 14.5, 12.5, 11.5, 16, "m"), el(4.5, 5.5, 11.5, 11.5, 10.5, 14.5, glass, emit)] + [el(x, 5, 11, x + .7, 11, 14.6, "m") for x in (5.4, 7.65, 9.9)] + [el(4, 7.65, 11, 12, 8.35, 14.6, "m")]


facing("town_duct_lamp", "Bulkhead Lamp", {"m": B + "town_duct_steel", "g": B + "town_duct_glow"}, bulkhead("g", 15))
facing("town_duct_lamp_dead", "Dead Bulkhead Lamp", {"m": B + "town_duct_steel", "g": B + "town_duct_black"}, bulkhead("g", 0))
gas = lambda e: [el(6, 3, 15, 10, 11, 16, "m"), el(7.4, 5, 10.5, 8.6, 6.2, 15, "m"), el(6.5, 5.8, 9.5, 9.5, 6.8, 12.5, "m"), el(7, 6.8, 10, 9, 10.6, 12, "g", e), el(6.3, 10.6, 9.3, 9.7, 11.6, 12.7, "m"), el(7.3, 11.6, 10.3, 8.7, 12.4, 11.7, "m")]
facing("town_duct_gas", "Brass Tunnel Lamp", {"m": B + "town_duct_brass_pipe", "g": B + "town_duct_glow_warm"}, gas(15))
facing("town_duct_gas_dead", "Dead Brass Lamp", {"m": B + "town_duct_brass_pipe", "g": B + "town_duct_black"}, gas(0))
wheel = [el(7, 7, 11, 9, 9, 16, "p"), el(3, 7.3, 10.6, 13, 8.7, 11.4, "r"), el(7.3, 3, 10.6, 8.7, 13, 11.4, "r"), el(4, 12, 10.4, 12, 13.4, 11.6, "r"), el(4, 2.6, 10.4, 12, 4, 11.6, "r"), el(2.6, 4, 10.4, 4, 12, 11.6, "r"), el(12, 4, 10.4, 13.4, 12, 11.6, "r"),
         el(5, 0, 13, 11, 16, 16, "p")]
facing("town_duct_valve", "Tunnel Valve", {"p": B + "town_duct_steel", "r": B + "town_duct_red"}, wheel)
facing("town_duct_valve_brass", "Brass Valve", {"p": B + "town_duct_brass_pipe", "r": B + "town_duct_black"}, wheel)
f = np.zeros((P, P, 3)); f[:] = (222, 216, 196)
yy, xx = np.mgrid[0:P, 0:P] - 15.5
d = np.hypot(xx, yy); f[d > 15] = (90, 68, 34)
for i in range(11):
    t = np.radians(-130 + 26 * i)
    for q in np.linspace(11, 14, 8): f[int(15.5 - np.cos(t) * q), int(15.5 + np.sin(t) * q)] = (30, 28, 26) if i < 8 else (170, 30, 24)
for q in np.linspace(0, 11, 24): f[int(15.5 - np.cos(.7) * q), int(15.5 + np.sin(.7) * q)] = (24, 22, 20)
save("town_duct_dial", f)
g = [el(4, 4, 13, 12, 12, 16, "m"), el(3.4, 5, 13.4, 12.6, 11, 16, "m"), {"from": [4.7, 4.7, 12.7], "to": [11.3, 11.3, 13], "faces": {"north": {"texture": "#d", "uv": [0, 0, 16, 16]}}}, el(7, 0, 14, 9, 4, 16, "m")]
facing("town_duct_gauge", "Pressure Gauge", {"m": B + "town_duct_brass_pipe", "d": B + "town_duct_dial"}, g)
facing("town_duct_box", "Junction Box", {"m": B + "town_duct_steel", "k": B + "town_duct_black", "r": B + "town_duct_red"},
       [el(3, 3, 12.5, 13, 13, 16, "m"), el(3.6, 3.6, 12, 12.4, 12.4, 12.5, "m"), el(11, 7, 11.4, 11.8, 9, 12, "k"), el(5, 13, 13.5, 6.5, 16, 15, "k"), el(9, 13, 13.5, 10.5, 16, 15, "k"), el(5, 10, 11.8, 6.4, 11, 12, "r", 6)])
facing("town_duct_vent", "Steam Valve", {"m": B + "town_duct_steel", "k": B + "town_duct_black", "r": B + "town_duct_red"},
       [el(2, 3, 14, 14, 11, 16, "m"), el(3, 4, 13.6, 13, 10, 14, "k"), el(3, 5, 13.2, 13, 5.7, 13.7, "m"), el(3, 6.7, 13.2, 13, 7.4, 13.7, "m"), el(3, 8.4, 13.2, 13, 9.1, 13.7, "m"), el(6, 11, 13.5, 10, 16, 16, "r")])

model("town_duct_gear", {"m": B + "town_duct_brass_pipe", "k": B + "town_duct_black"}, [el(6, 6, 9, 10, 10, 16, "m"), el(4, 4, 14, 12, 12, 16, "k")])      # only the axle: the client turns the wheel on it
w(R + "blockstates/town_duct_gear.json", {"variants": {f"facing={f},size={k}": {"model": B + "town_duct_gear"} | ({"y": y} if y else {}) for f, y in ROT.items() for k in range(4)}})
item("town_duct_gear", "Turning Wheel")

# ------------------------------------------------------------------ the machine under the Base

a = metal("town_gate_steel", (72, 76, 78), 12)
a[0] *= .5; a[:, 0] *= .5; a[1] *= 1.25; a[:, 1] *= 1.2
for x, y in ((4, 4), (27, 4), (4, 27), (27, 27)): a[y:y + 2, x:x + 2] *= 1.5
cube("town_gate_steel", "Gate Steel", a)
b = metal("coil", (142, 82, 44), 10)
for y in range(P): b[y] *= .62 if y % 4 == 0 else 1.18 if y % 4 == 1 else 1
b[:3] = metal("c2", (54, 56, 60))[:3]; b[29:] = metal("c2", (54, 56, 60))[29:]
cube("town_gate_coil", "Gate Coil", b)
save("town_gate_white", np.full((P, P, 3), (214, 226, 255), float))
HAZ = metal("haz", (180, 146, 40), 14)
for y in range(P):
    for x in range(P):
        if (x + y) % 16 < 8: HAZ[y, x] = (30, 29, 28)
save("town_gate_hazard", HAZ)


def switch(n, title, els, props):
    t = {"m": B + "town_gate_steel", "k": B + "town_duct_black", "r": B + "town_duct_red", "h": B + "town_gate_hazard", "g": B + "town_duct_glow", "b": B + "town_duct_brass_pipe"}
    v = {}
    for on in (0, 1):
        model(n + ("_on" if on else ""), t, els(on))
        for f, y in ROT.items(): v[f"facing={f},{props}={'true' if on else 'false'}"] = {"model": B + n + ("_on" if on else "")} | ({"y": y} if y else {})
    w(R + f"blockstates/{n}.json", {"variants": v})
    item(n, title)


switch("town_gate_breaker", "Base Breaker", lambda on: [el(2, 0, 12, 14, 16, 16, "m"), el(3, 1, 11.5, 13, 15, 12, "h"), el(4.5, 2.5, 11.2, 11.5, 13.5, 11.6, "k"), el(5, 9 if on else 4, 8.5, 11, 11 if on else 6, 11.3, "r"), el(6, 13.8, 11, 7.4, 14.8, 11.6, "g" if on else "k", 15 if on else 0),
                                                   el(8.6, 13.8, 11, 10, 14.8, 11.6, "k" if on else "r", 0 if on else 10)], "on")
switch("town_gate_lever", "Main Lever", lambda on: [el(2, 0, 2, 14, 10, 14, "m"), el(1, 0, 1, 15, 2, 15, "h"), el(4, 10, 4, 12, 11, 12, "k"),
                                                el(7, 9, 7, 9, 22, 9, "b", rot={"origin": [8, 9, 8], "axis": "x", "angle": -45 if on else 45}), el(6, 21, 6, 10, 25, 10, "r", rot={"origin": [8, 9, 8], "axis": "x", "angle": -45 if on else 45}),
                                                el(3, 7, 1.7, 5, 9, 2, "g" if on else "k", 15 if on else 0)], "on")

lang["block.backrooms.town_gate_lever.no_power"] = "It goes down and comes back up. There's no power."
lang["block.backrooms.town_gate_lever.breakers"] = "It goes down and comes back up. Three lamps over it are red."
lang["block.backrooms.town_gate_lever.breakers_two"] = "It goes down and comes back up. Two lamps over it are red."
lang["block.backrooms.town_gate_lever.breakers_one"] = "It goes down and comes back up. One lamp over it is red."

# ------------------------------------------------------------------ the lump

FR = 16
fr = []
r = rng("alloy")
n1, n2, n3 = noise(r, 3), noise(r, 6), noise(r, 13)
v1, v2 = np.abs(noise(rng("v1"), 4) - .5), np.abs(noise(rng("v2"), 6) - .5)
body = np.array((38, 37, 44))[None, None] * (.72 + n1 * .4 + n2 * .35)[..., None] + ((n3 - .5) * 16)[..., None]
body[(n3 > .78)] += 26                                                                           # it catches the light in flakes
crack = np.minimum(v1, v2 * 1.25)
for i in range(FR):
    t = i / FR * 2 * np.pi
    a = body.copy()
    k = np.clip(1 - crack / .045, 0, 1) * (.72 + .28 * np.sin(t + n1 * 9))
    glow = np.clip(1 - crack / .12, 0, 1) * (.32 + .14 * np.sin(t + n1 * 9))
    a = a + glow[..., None] * np.array((92, 78, 168))
    a = a * (1 - k[..., None]) + np.array((232, 226, 255)) * k[..., None]
    fr.append(a)
save("shielded_anomalous_alloy", np.concatenate(fr), {"frametime": 4, "interpolate": True})
save("anomalous_light", np.full((P, P, 3), (236, 230, 255), float))
# broken pieces round a core of light: they don't quite meet
r = rng("lump")
els = [el(5, 5, 5, 11, 11, 11, "l", 15)]
bits = [(0, 0, 1, 9, 7, 9), (8, .5, 0, 16, 6, 8), (1, 0, 8, 8, 8, 16), (7.6, 0, 8.4, 15.5, 9, 15.6), (.6, 7.5, .4, 7.4, 14, 7.8), (8, 6.6, 1, 15, 12.5, 7.6), (1.5, 8.6, 8.4, 9, 15.4, 15), (9.6, 9.6, 8.2, 14.6, 14.4, 14.4), (5, 12.6, 4, 11, 16, 9.8)]
for i, q in enumerate(bits):
    e = el(*q, "a")
    e["rotation"] = {"origin": [(q[0] + q[3]) / 2, (q[1] + q[4]) / 2, (q[2] + q[5]) / 2], "axis": "yxz"[i % 3], "angle": [0, 22.5, -22.5][i % 3] * (.5 if i % 2 else 1) or 0}
    e["rotation"]["angle"] = float(round(e["rotation"]["angle"] / 22.5) * 22.5)
    els.append(e)
w(R + "models/block/shielded_anomalous_alloy.json", {"parent": "minecraft:block/block", "textures": {"a": B + "shielded_anomalous_alloy", "l": B + "anomalous_light", "particle": B + "shielded_anomalous_alloy"}, "elements": els})
w(R + "blockstates/shielded_anomalous_alloy.json", {"variants": {"": [{"model": B + "shielded_anomalous_alloy", "y": y} if y else {"model": B + "shielded_anomalous_alloy"} for y in (0, 90, 180, 270)]}})
item("shielded_anomalous_alloy", "Shielded Anomalous Alloy")

# what it leaves: only a picture for the bag, the tear itself is drawn by the client (clock/client/Tear.java; its views by tools/make_tear.py)
a = np.zeros((P, P, 4))
r = rng("tear")
for y in range(1, 31):
    t = y / 31
    half = 6.2 * np.sin(np.pi * t) ** .7 + r.random() * 1.6 - .8
    for x in range(P):
        k = abs(x - 15.5 - np.sin(t * 7) * 1.4)
        if k < half: a[y, x] = (*(np.array((120, 156, 206)) * (1 - t) + np.array((196, 176, 128)) * t + r.random(3) * 12), 255) if k < half - 1.3 else (240, 236, 255, 255)
Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).save(T + "clock_crack.png")
w(R + "models/block/clock_crack.json", {"textures": {"particle": B + "anomalous_light"}, "elements": []})
w(R + "models/item/clock_crack.json", {"parent": "minecraft:item/generated", "textures": {"layer0": B + "clock_crack"}})
w(R + "items/clock_crack.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/clock_crack"}})
w(R + "blockstates/clock_crack.json", {"variants": {"": {"model": B + "clock_crack"}}})
lang["block.backrooms.clock_crack"] = "Tear"

json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1, ensure_ascii=False)
if len(sys.argv) > 1:
    ims = [Image.open(T + n + ".png").convert("RGB").crop((0, 0, P, P)).resize((144, 144), 0) for n in made]
    o = Image.new("RGB", (10 * 150, (len(ims) + 9) // 10 * 150), (20, 20, 20))
    for i, m in enumerate(ims): o.paste(m, (i % 10 * 150, i // 10 * 150))
    o.save(sys.argv[1])
