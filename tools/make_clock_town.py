#!/usr/bin/env python3
"""The clock town's own materials (the Clock Dimension since the redo of 29 Dec 2026): stone, brick, brass, roofs, tall doors, lamps, signs.

    PYTHONPATH=tools python3 tools/make_clock_town.py

All drawn here, 32 pixels a block. Block classes: clock/TownBlocks.java.
"""
import json
import math

import numpy as np
from PIL import Image, ImageDraw, ImageFont

from modelkit import R, scaled_display, w

LANG = R + "lang/en_us.json"
lang = json.load(open(LANG))
T = R + "textures/block/"
B = "backrooms:block/"
P = 32
ROT = {"north": 0, "east": 90, "south": 180, "west": 270}
BOLD = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
SERIF = "/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf"


def rng(name): return np.random.default_rng(sum(ord(c) * (i + 13) for i, c in enumerate(name)) + 1312)


def save(name, a): Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).save(T + name + ".png")


def noise(r, k, h=P, wd=P):
    n = r.random((h, wd))
    for _ in range(k): n = (n + np.roll(n, 1, 0) + np.roll(n, 1, 1) + np.roll(n, -1, 0) + np.roll(n, -1, 1)) / 5
    return (n - n.min()) / (n.max() - n.min())


def paint(name, base, amp=5, grain=2.5, k=4, h=P, wd=P, alpha=255):
    r = rng(name)
    a = np.zeros((h, wd, 4)); a[..., 3] = alpha
    a[..., :3] = np.array(base, float) + ((noise(r, k, h, wd) - .5) * 2 * amp + r.normal(0, grain, (h, wd)))[..., None]
    return a


def item(name, title, mdl=None):
    w(R + f"models/item/{name}.json", {"parent": mdl or B + name, "display": scaled_display(1.0)})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    lang[f"block.backrooms.{name}"] = title


def cube(name, title, a=None, top=None, turned=False):
    if a is not None: save(name, a)
    if top:
        w(R + f"models/block/{name}.json", {"parent": "minecraft:block/cube_column", "textures": {"side": B + name, "end": B + top}})
    else:
        w(R + f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": B + name}})
    v = [{"model": B + name} | ({"y": y} if y else {}) for y in (0, 90, 180, 270)] if turned else {"model": B + name}
    w(R + f"blockstates/{name}.json", {"variants": {"": v}})
    item(name, title)


def family(name, title, a=None):
    """A cube with its stairs and slab."""
    cube(name, title, a)
    t = {"bottom": B + name, "side": B + name, "top": B + name}
    s = name + "_stairs"
    for k, p in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")): w(R + f"models/block/{s}{k}.json", {"parent": "minecraft:block/" + p, "textures": t})
    v = {}
    for f, y in (("east", 0), ("south", 90), ("west", 180), ("north", 270)):
        for half in ("bottom", "top"):
            for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
                m = {"straight": "", "i": "_inner", "o": "_outer"}[shape if shape == "straight" else shape[0]]
                q = y
                if shape.endswith("left") and half == "bottom": q -= 90
                if shape.endswith("right") and half == "top": q += 90
                e = {"model": B + s + m} | ({"x": 180} if half == "top" else {}) | ({"y": q % 360} if q % 360 else {})
                if "x" in e or "y" in e: e["uvlock"] = True
                v[f"facing={f},half={half},shape={shape}"] = e
    w(R + f"blockstates/{s}.json", {"variants": v})
    item(s, title + " Stairs")
    s = name + "_slab"
    w(R + f"models/block/{s}.json", {"parent": "minecraft:block/slab", "textures": t})
    w(R + f"models/block/{s}_top.json", {"parent": "minecraft:block/slab_top", "textures": t})
    w(R + f"blockstates/{s}.json", {"variants": {"type=bottom": {"model": B + s}, "type=top": {"model": B + s + "_top"}, "type=double": {"model": B + name}}})
    item(s, title + " Slab")


def el(x0, y0, z0, x1, y1, z1, tex, rot=None, skip=(), uv=None, faces=None, emit=0):
    f = {}
    for side in ("north", "south", "east", "west", "up", "down"):
        if side in skip: continue
        u = (uv or {}).get(side) if isinstance(uv, dict) else uv
        u = u or {"north": [16 - x1, 16 - y1, 16 - x0, 16 - y0], "south": [x0, 16 - y1, x1, 16 - y0], "east": [16 - z1, 16 - y1, 16 - z0, 16 - y0],
                  "west": [z0, 16 - y1, z1, 16 - y0], "up": [x0, z0, x1, z1], "down": [x0, 16 - z1, x1, 16 - z0]}[side]
        f[side] = {"texture": f"#{(faces or {}).get(side, tex)}", "uv": [min(16, max(0, q)) for q in u]}
    e = {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": f}
    if emit: e["light_emission"] = emit
    if rot: e["rotation"] = {"origin": rot[0], "axis": rot[1], "angle": rot[2]}
    return e


def model(name, tex, elements, ao=True):
    w(R + f"models/block/{name}.json", {"parent": "minecraft:block/block", "ambientocclusion": ao,
      "textures": {"particle": B + next(iter(tex.values()))} | {k: B + v for k, v in tex.items()}, "elements": elements})


def turn(m, f): return {"model": B + m} | ({"y": ROT[f]} if ROT[f] else {})


def decor(name, title, tex, elements, ao=True):
    model(name, tex, elements, ao)
    w(R + f"blockstates/{name}.json", {"variants": {f"facing={f}": turn(name, f) for f in ROT}})
    item(name, title)


# ================================================================ walls
def brick(name, title, base, mortar, course=4, length=8, vary=9, soot=0., fam=False):
    r = rng(name)
    a = paint(name, mortar, 4, 3)
    for row in range(P // course):
        for k in range(-1, P // length + 1):
            x0 = k * length + (row % 2) * length // 2
            c = np.array(base, float) + r.normal(0, vary) + r.normal(0, 3, 3)
            for y in range(row * course, row * course + course - 1):
                for x in range(x0, x0 + length - 1):
                    if 0 <= x < P:
                        lit = 1.07 if y == row * course else .93 if y == row * course + course - 2 else 1
                        a[y, x, :3] = c * lit + r.normal(0, 2.5)
    if soot:
        a[..., :3] *= (1 - soot * noise(r, 7))[..., None]
    (family if fam else cube)(name, title, a)


brick("town_red_brick", "Market Brick", (166, 82, 60), (186, 176, 160))
brick("town_buff_brick", "Buff Brick", (204, 176, 126), (196, 186, 166))
brick("town_brown_brick", "School Brick", (134, 82, 60), (170, 158, 142))
brick("town_soot_brick", "Sooty Brick", (112, 78, 66), (92, 84, 78), soot=.55)
brick("town_orange_brick", "Station Brick", (190, 100, 58), (198, 184, 164))
brick("town_glazed_brick", "Glazed White Brick", (232, 236, 234), (196, 204, 204), 4, 8, 3)


def ashlar(name, title, base, vary=4, gap=.8, h=16, l=32, fam=True):
    r = rng(name)
    a = paint(name, base, 5, 2.4, 5)
    for row in range(P // h):
        for k in range(-1, P // l + 1):
            x0 = k * l + (row % 2) * l // 2
            d = r.normal(0, vary)
            for y in range(row * h, row * h + h):
                for x in range(max(0, x0), min(P, x0 + l)):
                    a[y, x, :3] += d
                    if y == row * h + h - 1 or x == x0 + l - 1: a[y, x, :3] *= gap
                    elif y == row * h or x == x0: a[y, x, :3] *= 1.05
    (family if fam else cube)(name, title, a)


ashlar("town_limestone", "Civic Limestone", (226, 222, 208))
ashlar("town_ashlar", "Tower Stone", (176, 164, 142), 7, .72)
ashlar("town_basalt", "Dark Foundation Stone", (84, 82, 82), 6, .7)
ashlar("town_villa", "Estate Stucco", (238, 230, 212), 1, .95)


def boards(name, title, base, n=4, vertical=False, wander=0., vary=9, fam=False):
    r = rng(name)
    a = paint(name, base, 3, 2)
    bw = P // n
    for k in range(n):
        c = r.normal(0, vary)
        for i in range(P):
            off = int(round(wander * math.sin(i / P * 2 * math.pi + k * 1.7)))
            for j in range(bw):
                y = (k * bw + j + off) % P
                g = 1 + .05 * math.sin((i + 9 * k) * .5 + 3 * math.sin(j)) + r.normal(0, .015)
                v = (a[y, i, :3] + c) * g * (.62 if j == bw - 1 else 1.08 if j == 0 else 1)
                a[y, i, :3] = v
    if vertical: a = np.rot90(a).copy()
    (family if fam else cube)(name, title, a)


boards("town_crooked_boards", "Crooked Boards", (112, 84, 60), 4, wander=1.4, vary=12)
boards("town_dark_boards", "Low Town Timber", (72, 54, 42), 4, True, 1., 9)
boards("town_floorboards", "Floorboards", (158, 118, 76), 4, vary=8, fam=True)
boards("town_scaffold_boards", "Scaffold Boards", (190, 160, 112), 3, vary=10, fam=True)
boards("town_painted_boards", "Painted Boards", (210, 206, 190), 4, vary=3)
boards("town_barn_boards", "Barn Boards", (140, 54, 42), 4, True, vary=8)

save("town_daub", paint("town_daub", (222, 206, 172), 7, 3, 5))
for k, title in (("post", "Timbered Wall"), ("cross", "Cross-Timbered Wall"), ("rail", "Railed Timber Wall")):
    n = "town_timber_" + k
    a = paint(n, (222, 206, 172), 7, 3, 5)
    q = Image.new("L", (P, P)); d = ImageDraw.Draw(q)
    d.rectangle((0, 0, P, 3), fill=255); d.rectangle((0, P - 3, P, P), fill=255)
    if k != "rail": d.rectangle((0, 0, 4, P), fill=255)
    if k == "cross": d.line((3, P - 2, P, 2), fill=255, width=5)
    m = np.array(q) > 0
    wd = paint(n + "w", (78, 58, 44), 9, 4, 1)
    a[m] = wd[m]
    e = m & ~np.roll(m, 1, 0); a[e, :3] *= 1.2
    cube(n, title, a)
cube("town_daub", "Daub")

r = rng("army")
a = paint("town_army_concrete", (142, 144, 130), 7, 3, 5)
a[15:17, :, :3] *= .8; a[:, 31, :3] *= .82
for x, y in ((6, 7), (25, 7), (6, 24), (25, 24)): a[y:y + 2, x:x + 2, :3] *= .6
cube("town_army_concrete", "Base Concrete", a)
a = paint("town_breeze", (166, 164, 158), 8, 7, 2)
for y in range(P):
    for x in range(P):
        row = y // 16
        if y % 16 == 15 or (x + 8 * row * 2) % 32 == 31 or (x + 16 * row) % 32 == 0: a[y, x, :3] *= .74
cube("town_breeze", "Breeze Block", a)
a = paint("town_corrugated", (150, 154, 154), 4, 2)
a[..., :3] *= (1 + .16 * np.sin(np.arange(P) / 4 * math.pi))[None, :, None]
n = noise(rng("rust"), 5); m = n > .72; a[m, :3] = a[m, :3] * .5 + np.array((132, 78, 44)) * .5
cube("town_corrugated", "Corrugated Sheet", a)

# ================================================================ brass
def brass(name, base=(182, 138, 62), amp=8):
    r = rng(name)
    a = paint(name, base, amp, 2, 6)
    a[..., :3] *= (1 + .05 * np.sin(np.arange(P) * .9 + 2))[:, None, None]
    return a


def edge(a, k=1):
    a[:k, :, :3] *= 1.22; a[:, :k, :3] *= 1.12; a[-k:, :, :3] *= .66; a[:, -k:, :3] *= .72


a = brass("town_brass"); edge(a)
for x, y in ((3, 3), (27, 3), (3, 27), (27, 27)):
    a[y:y + 3, x:x + 3, :3] *= 1.18; a[y + 2, x:x + 3, :3] *= .7
family("town_brass", "Town Brass", a)
a = brass("town_brass_dark", (104, 80, 44)); edge(a)
family("town_brass_dark", "Tarnished Brass", a)


def gear_mask(n, cx, cy, ro, ri, teeth, rot=0., hub=0., spokes=0, sup=4):
    yy, xx = (np.mgrid[0:n * sup, 0:n * sup] + .5) / sup
    d, t = np.hypot(xx - cx, yy - cy), np.arctan2(yy - cy, xx - cx) + rot
    rim = d < np.where(np.cos(t * teeth) > 0, ro, ro - (ro * .13 + .6))
    m = rim & (d > ri)
    if spokes: m |= (d < ro - 1) & (np.abs(np.sin(t * spokes / 2)) * d < ro * .09 + .4)
    if hub: m |= d < hub
    m &= d > hub * .35
    return m.reshape(n, sup, n, sup).mean((1, 3))


a = brass("town_gear_plate", (120, 92, 50)); edge(a)
for args in ((13, 13, 11, 6.5, 12, 0, 3.2, 5), (25, 25, 7, 3.5, 9, .2, 2, 0)):
    m = gear_mask(P, *args)
    sh = np.roll(np.roll(m, 1, 0), 1, 1)
    a[..., :3] *= (1 - .45 * sh)[..., None]
    a[..., :3] = a[..., :3] * (1 - m[..., None]) + brass("gp", (206, 162, 84))[..., :3] * m[..., None]
cube("town_gear_plate", "Gear Plate", a)
a = paint("town_enamel", (240, 234, 214), 3, 1.4, 6)
cube("town_enamel", "Clock Enamel", a)
a = paint("town_numeral", (34, 32, 34), 4, 2, 4); edge(a)
cube("town_numeral", "Numeral Iron", a)
a = paint("town_iron", (62, 62, 66), 6, 3, 3); edge(a)
family("town_iron", "Town Iron", a)
a = paint("town_dial_glass", (250, 240, 206), 3, 1, 6, alpha=232)
a[:1, :, :3] *= .5; a[:, :1, :3] *= .5
cube("town_dial_glass", "Dial Glass", a)

# ================================================================ the ground
def setts(name, title, base, n, mortar, vary=9, fam=False, round_=.0):
    r = rng(name)
    a = paint(name, mortar, 4, 4, 2)
    s = P // n
    for i in range(n):
        for j in range(n):
            c = np.array(base, float) + r.normal(0, vary)
            ox = (j % 2) * s // 2 if round_ else 0
            for y in range(s):
                for x in range(s):
                    u, v = (x - s / 2 + .5) / (s / 2), (y - s / 2 + .5) / (s / 2)
                    if max(abs(u), abs(v)) > 1 - 1.2 / s or (round_ and abs(u) ** 3 + abs(v) ** 3 > round_): continue
                    a[(j * s + y) % P, (i * s + x + ox) % P, :3] = c * (1.1 - .16 * max(u, v)) + r.normal(0, 3)
    (family if fam else cube)(name, title, a)


setts("town_setts", "Plaza Setts", (172, 160, 142), 4, (120, 112, 100))
setts("town_setts_dark", "Dark Setts", (106, 100, 96), 4, (74, 70, 68))
setts("town_flags", "Pavement Flags", (168, 166, 158), 2, (118, 116, 110), 5, True)
setts("town_cobbles", "Low Town Cobbles", (122, 112, 100), 4, (64, 58, 52), 13, round_=.95)
a = paint("town_kerb", (186, 184, 176), 5, 3); a[:, 0, :3] *= .8; a[0, :, :3] *= .8
cube("town_kerb", "Kerb Stone", a)
a = paint("town_road", (74, 74, 78), 5, 6, 3)
cube("town_road", "Town Road", a, turned=True)
for nm, title, c in (("town_road_line", "Town Road Line", (222, 214, 190)), ("town_road_brass", "Hand Line", (196, 150, 70))):
    b = paint("town_road", (74, 74, 78), 5, 6, 3)
    m = noise(rng(nm), 1) < .86
    b[9:23][m[9:23]] = 0
    q = paint(nm, c, 6, 4); mm = np.zeros((P, P), bool); mm[9:23] = m[9:23]
    b[mm] = q[mm]; b[..., 3] = 255
    cube(nm, title, b)
r = rng("path")
a = paint("town_path", (170, 146, 108), 8, 9, 2)
for _ in range(60):
    x, y = r.integers(0, P, 2); a[y, x, :3] *= r.choice((.75, 1.22)); a[y, (x + 1) % P, :3] *= 1.05
cube("town_path", "Gravel Path", a, turned=True)
a = paint("town_earth", (104, 76, 54), 9, 8, 2)
cube("town_earth", "Town Earth", a, turned=True)
b = paint("town_plough", (98, 70, 48), 5, 6, 2)
b[..., :3] *= (1 + .22 * np.sin(np.arange(P) / 8 * 2 * math.pi))[:, None, None]
cube("town_plough", "Ploughed Field", b)
a = paint("town_bed_stone", (92, 88, 84), 12, 7, 5)
cube("town_bed_stone", "Bed Stone", a, turned=True)
r = rng("hedge")
a = paint("town_hedge", (58, 92, 44), 10, 10, 1)
for _ in range(120):
    x, y = r.integers(0, P, 2); c = r.choice((.6, 1.35)); a[y, x, :3] *= c; a[(y + 1) % P, x, :3] *= c
cube("town_hedge", "Hedge", a)

# ================================================================ roofs
def slates(name, title, base, vary=8, course=8, wide=8):
    r = rng(name)
    a = paint(name, base, 4, 3, 3)
    for row in range(P // course):
        for k in range(-1, P // wide + 1):
            x0 = k * wide + (row % 2) * wide // 2
            c = r.normal(0, vary)
            for y in range(course):
                for x in range(max(0, x0), min(P, x0 + wide)):
                    v = (a[row * course + y, x, :3] + c) * (.84 + .3 * y / course)
                    if x == x0 or y == course - 1: v = v * .62
                    a[row * course + y, x, :3] = v
    family(name, title, a)


slates("town_slate", "Town Slate", (92, 98, 112))
slates("town_clay_tile", "Clay Tile", (178, 92, 62), 12)
slates("town_wood_shingle", "Old Shingle", (108, 88, 70), 14)
a = paint("town_copper", (106, 158, 138), 8, 3, 5); a[:, ::8, :3] *= .7; a[:, 1::8, :3] *= 1.12
family("town_copper", "Green Copper", a)
a = paint("town_tar", (66, 66, 68), 5, 7, 2); a[:, 31, :3] *= .7
family("town_tar", "Tar Roof", a)

# ================================================================ indoors
for nm, title, c in (("cream", "Cream Plaster", (232, 222, 196)), ("green", "Green Plaster", (178, 198, 168)), ("blue", "Blue Plaster", (176, 194, 208)), ("rose", "Rose Plaster", (222, 190, 180)), ("white", "White Plaster", (238, 238, 232))):
    cube("town_plaster_" + nm, title, paint("town_plaster_" + nm, c, 3, 1.6, 6))
def paper(name, title, base, ink, kind):
    a = paint(name, base, 2, 1.4, 5)
    q = Image.new("L", (P * 4, P * 4)); d = ImageDraw.Draw(q)
    if kind == "clocks":
        for cx, cy in ((32, 32), (96, 96)):
            d.ellipse((cx - 22, cy - 22, cx + 22, cy + 22), outline=255, width=6); d.line((cx, cy - 14, cx, cy, cx + 10, cy), fill=255, width=5)
        for cx, cy in ((96, 32), (32, 96)): d.ellipse((cx - 5, cy - 5, cx + 5, cy + 5), fill=200)
    elif kind == "cogs":
        for cx, cy, s in ((32, 32, 20), (96, 96, 20), (96, 32, 11), (32, 96, 11)):
            for k in range(8):
                t = k * math.pi / 4; d.line((cx, cy, cx + math.cos(t) * s, cy + math.sin(t) * s), fill=255, width=7)
            d.ellipse((cx - s * .7, cy - s * .7, cx + s * .7, cy + s * .7), fill=255); d.ellipse((cx - s * .32, cy - s * .32, cx + s * .32, cy + s * .32), fill=0)
    else:
        for x in range(0, P * 4, 32): d.rectangle((x, 0, x + 12, P * 4), fill=190); d.line((x + 20, 0, x + 20, P * 4), fill=255, width=3)
    m = np.array(q.resize((P, P), Image.LANCZOS)).astype(float)[..., None] / 255
    a[..., :3] = a[..., :3] * (1 - m * .8) + np.array(ink) * m * .8
    cube(name, title, a)
paper("town_paper_clocks", "Clock Wallpaper", (222, 208, 176), (150, 112, 70), "clocks")
paper("town_paper_cogs", "Cog Wallpaper", (182, 196, 188), (112, 134, 128), "cogs")
paper("town_paper_stripe", "Striped Wallpaper", (226, 214, 208), (176, 132, 128), "stripe")
paper("town_paper_night", "Dark Clock Wallpaper", (74, 84, 100), (176, 156, 104), "clocks")
a = paint("town_wainscot", (120, 82, 52), 4, 3, 2)
a[:4, :, :3] *= 1.25; a[4, :, :3] *= .55; a[-5:, :, :3] *= .85
for x0 in (2, 18):
    a[8:25, x0, :3] *= .6; a[8:25, x0 + 11, :3] *= 1.25; a[8, x0:x0 + 12, :3] *= .6; a[24, x0:x0 + 12, :3] *= 1.25
cube("town_wainscot", "Town Wainscot", a)


def tiles(name, title, c1, c2, n=2, fam=False, gloss=1.):
    a = paint(name, c1, 3, 2, 5)
    s = P // n
    for i in range(n):
        for j in range(n):
            v = np.array(c2 if (i + j) % 2 else c1, float)
            a[j * s:j * s + s, i * s:i * s + s, :3] += v - np.array(c1, float)
            a[j * s + s - 1, i * s:i * s + s, :3] *= .78; a[j * s:j * s + s, i * s + s - 1, :3] *= .78
    (family if fam else cube)(name, title, a)


tiles("town_check", "Checked Floor", (226, 222, 210), (52, 50, 54), 2)
tiles("town_check_red", "Red Checked Floor", (230, 222, 206), (170, 58, 48), 2)
tiles("town_white_tile", "White Tile", (232, 236, 234), (226, 232, 232), 4)
tiles("town_lino_green", "Green Lino", (150, 172, 148), (142, 164, 140), 2)
tiles("town_marble", "Marble Floor", (222, 216, 204), (198, 190, 176), 1, True)
r = rng("parquet")
a = paint("town_parquet", (150, 102, 60), 3, 3)
for j in range(4):
    for i in range(4):
        s = 8; q = a[j * s:j * s + s, i * s:i * s + s]
        for k in range(4):
            c = r.normal(0, 9)
            t = q[k * 2:k * 2 + 2, :] if (i + j) % 2 else q[:, k * 2:k * 2 + 2]
            t[..., :3] += c
            (q[k * 2 + 1, :] if (i + j) % 2 else q[:, k * 2 + 1])[..., :3] *= .82
cube("town_parquet", "Parquet", a)
a = paint("town_ceiling", (236, 232, 220), 2, 1.6, 6); cube("town_ceiling", "Town Ceiling", a)
a = paint("town_concrete_floor", (150, 148, 142), 6, 4, 5); family("town_concrete_floor", "Workshop Floor", a)
for nm, title, c in (("red", "Red Town Carpet", (142, 44, 42)), ("green", "Green Town Carpet", (64, 92, 66)), ("blue", "Blue Town Carpet", (58, 72, 108))):
    a = paint("town_carpet_" + nm, c, 5, 6, 1); cube("town_carpet_" + nm, title, a)

# ================================================================ shaped things
save("town_steel", paint("town_steel", (170, 172, 172), 4, 2, 3))
save("town_black_iron", paint("town_black_iron", (44, 46, 48), 5, 3, 2))
save("town_glow", paint("town_glow", (255, 226, 158), 2, 1, 4)); save("town_glow_off", paint("town_glow_off", (196, 190, 172), 3, 1, 4))
g = brass("town_brass_trim", (196, 150, 70)); save("town_brass_trim", g)
a = np.zeros((P, P, 4)); a[..., :] = (206, 224, 226, 46); a[:, :2] = a[:, -2:] = (70, 72, 74, 255); a[:2] = a[-2:] = (70, 72, 74, 255)
a[15:17] = (70, 72, 74, 255); a[:, 15:17] = (70, 72, 74, 255); save("town_steel_window", a)
# the sash window: Motion's frame, but with glass you can see a room through
a = np.zeros((P, P, 4)); a[...] = (206, 226, 232, 22)
for y in range(P):
    for x in range(P):
        if (x + y) % 27 in (3, 4) and 5 < y < 27: a[y, x, 3] = 60
save("town_sash_pane", a)
for half in ("lower", "upper"):
    m = json.load(open(R + f"models/block/motion_window_{half}.json")); m["textures"]["g"] = B + "town_sash_pane"
    w(R + f"models/block/town_sash_window_{half}.json", m)
w(R + "blockstates/town_sash_window.json", {"variants": {f"facing={f},half={h}": turn("town_sash_window_" + h, f) for f in ROT for h in ("lower", "upper")}}); item("town_sash_window", "Sash Window", B + "town_sash_window_lower")
decor("town_steel_window", "Steel Window", {"a": "town_steel_window", "f": "town_black_iron"}, [el(0, 0, 7, 16, 16, 9, "a")])
for s in ("town_shop_window",):
    a = np.zeros((P, P, 4)); a[...] = (214, 230, 230, 34)
    for k in range(6): a[4 + k, 6 + k:8 + k] = (255, 255, 255, 90); a[18 + k, 16 + k:19 + k] = (255, 255, 255, 80)
    save(s, a)
decor("town_shop_window", "Shop Window", {"a": "town_shop_window"}, [el(0, 0, 7.5, 16, 16, 8.5, "a")])
# a column, eight-sided; its foot and head
save("town_column", ( lambda a: (a.__setitem__((slice(None), slice(None, None, 4), slice(0, 3)), a[:, ::4, :3] * .8), a)[1])(paint("town_column", (230, 226, 212), 4, 2, 5)))
def octo(r0, y0, y1, tex):
    k = r0 * .4142
    return [el(8 - r0, y0, 8 - k, 8 + r0, y1, 8 + k, tex), el(8 - k, y0, 8 - r0, 8 + k, y1, 8 + r0, tex),
            el(8 - r0, y0, 8 - k, 8 + r0, y1, 8 + k, tex, ([8, 8, 8], "y", 45)), el(8 - k, y0, 8 - r0, 8 + k, y1, 8 + r0, tex, ([8, 8, 8], "y", 45))]
model("town_column", {"a": "town_column"}, octo(6.5, 0, 16, "a"))
model("town_column_foot", {"a": "town_column", "b": "town_limestone"}, octo(6.5, 5, 16, "a") + [el(0, 0, 0, 16, 3, 16, "b")] + octo(7.6, 3, 5, "b"))
model("town_column_head", {"a": "town_column", "b": "town_limestone"}, octo(6.5, 0, 10, "a") + [el(0, 13, 0, 16, 16, 16, "b")] + octo(7.6, 10, 13, "b"))
w(R + "blockstates/town_column.json", {"variants": {f"part={k}": {"model": B + "town_column" + s} for k, s in enumerate(("_foot", "", "_head"))}})
item("town_column", "Civic Column")
# a railing with a gear in every panel
a = np.zeros((P, P, 4)); base = paint("rg", (46, 48, 50), 5, 3, 2)
m = np.zeros((P, P), bool); m[2:5] = m[27:29] = True; m[:, 0:2] = m[:, 30:] = True
a[m] = base[m]; gm = gear_mask(P, 16, 16, 10.5, 6.5, 12, 0, 3, 6) > .5; a[gm] = brass("rgb", (190, 146, 70))[gm]
save("town_railing", a)
decor("town_railing", "Gear Railing", {"a": "town_railing", "f": "town_black_iron"}, [el(0, 0, 14.5, 16, 14.5, 15.5, "a", uv={"north": [0, 1.5, 16, 16], "south": [0, 1.5, 16, 16], "up": [0, 1, 16, 2], "down": [0, 1, 16, 2], "east": [0, 1.5, 1, 16], "west": [0, 1.5, 1, 16]}), el(0, 14, 14, 16, 15.5, 16, "f")])
save("town_catwalk", (lambda a: a)(np.where((np.indices((P, P))[0] % 8 < 2)[..., None] | (np.indices((P, P))[1] % 4 < 1)[..., None], paint("cw", (92, 88, 80), 6, 4, 2), 0)))
model("town_catwalk", {"a": "town_catwalk", "f": "town_black_iron"}, [el(0, 14, 0, 16, 16, 16, "a", faces={k: "f" for k in ("north", "south", "east", "west")})])
w(R + "blockstates/town_catwalk.json", {"variants": {"": {"model": B + "town_catwalk"}}}); item("town_catwalk", "Works Catwalk")
# the street lamps: 0 plain, 1 civic (two globes), 2 the Low Town's gas lamp, 3 the Base's floodlight; parts 0 foot, 1 post, 2 head
def lamp(kind, part, lit):
    g = "g" if lit else "o"
    e = 15 if lit else 0
    f = "b" if kind in (1,) else "f"
    if part == 0: return [el(4.5, 0, 4.5, 11.5, 3, 11.5, f), el(5.5, 3, 5.5, 10.5, 6, 10.5, f), el(6.8, 6, 6.8, 9.2, 16, 9.2, "f")]
    if part == 1: return [el(6.8, 0, 6.8, 9.2, 16, 9.2, "f")] + ([el(6, 9, 6, 10, 10.5, 10, "b")] if kind != 3 else [])
    if kind == 0: return [el(6.8, 0, 6.8, 9.2, 4, 9.2, "f"), el(4.5, 4, 4.5, 11.5, 5, 11.5, "f"), el(5, 5, 5, 11, 12, 11, g, emit=e), el(4, 12, 4, 12, 13, 12, "f"), el(5.5, 13, 5.5, 10.5, 14.5, 10.5, "f"), el(7.2, 14.5, 7.2, 8.8, 16, 8.8, "b")] + [
        el(x, 5, z, x + .8, 12, z + .8, "f") for x in (4.7, 10.5) for z in (4.7, 10.5)]
    if kind == 1: return [el(6.8, 0, 6.8, 9.2, 9, 9.2, "f"), el(1.5, 7, 7.2, 14.5, 8.5, 8.8, "b"), el(7, 9, 7, 9, 13, 9, "b")] + [el(x - 2.8, 8.5, 5.2, x + 2.8, 14, 10.8, g, emit=e) for x in (2.9, 13.1)]
    if kind == 2: return [el(6.8, 0, 6.8, 9.2, 5, 9.2, "f"), el(5.5, 5, 5.5, 10.5, 11, 10.5, g, emit=e, rot=([8, 5, 8], "z", 7.5)), el(4.5, 11, 4.5, 11.5, 12.5, 11.5, "f", rot=([8, 5, 8], "z", 7.5)), el(6.5, 12.5, 6.5, 9.5, 14.5, 9.5, "f", rot=([8, 5, 8], "z", 7.5))]
    return [el(6.8, 0, 6.8, 9.2, 8, 9.2, "f"), el(1, 8, 5, 15, 14, 11, "f"), el(1.6, 8.6, 4.4, 14.4, 13.4, 5, g, emit=e), el(1.6, 8.6, 11, 14.4, 13.4, 11.6, g, emit=e)]
v = {}
tex = {"f": "town_black_iron", "b": "town_brass_trim", "g": "town_glow", "o": "town_glow_off"}
for kind in range(4):
    for part in range(3):
        for lit in (False, True):
            m = f"town_lamp_{kind}_{part}" + ("_lit" if lit else "")
            model(m, tex, lamp(kind, part, lit), False)
            v[f"kind={kind},lit={str(lit).lower()},part={part}"] = {"model": B + m}
w(R + "blockstates/town_lamp.json", {"variants": v}); item("town_lamp", "Town Lamp", B + "town_lamp_0_2_lit")
# a lamp on a ceiling, and one on a wall
for lit in (False, True):
    g, e = ("g", 14) if lit else ("o", 0)
    model("town_ceiling_lamp" + ("_lit" if lit else ""), tex, [el(7.4, 11, 7.4, 8.6, 16, 8.6, "b"), el(4, 10, 4, 12, 11.2, 12, "b"), el(5, 6.5, 5, 11, 10, 11, g, emit=e)], False)
    model("town_wall_lamp" + ("_lit" if lit else ""), tex, [el(6, 4, 14.8, 10, 12, 16, "b"), el(7.2, 6, 11, 8.8, 7.4, 15, "b"), el(5.6, 7.4, 8.6, 10.4, 12.6, 13.4, g, emit=e), el(5, 12.6, 8, 11, 13.6, 14, "b")], False)
w(R + "blockstates/town_ceiling_lamp.json", {"variants": {"lit=false": {"model": B + "town_ceiling_lamp"}, "lit=true": {"model": B + "town_ceiling_lamp_lit"}}}); item("town_ceiling_lamp", "Town Ceiling Lamp", B + "town_ceiling_lamp_lit")
w(R + "blockstates/town_wall_lamp.json", {"variants": {f"facing={f},lit={l}": turn("town_wall_lamp" + ("_lit" if l == "true" else ""), f) for f in ROT for l in ("false", "true")}}); item("town_wall_lamp", "Town Wall Lamp", B + "town_wall_lamp_lit")

# curtains: open (gathered at the sides) or drawn
a = paint("town_curtain", (156, 62, 56), 3, 2, 2); a[..., :3] *= (1 + .2 * np.sin(np.arange(P) * .85))[None, :, None]; save("town_curtain", a)
model("town_curtain_drawn", {"a": "town_curtain"}, [el(0, 0, 14.6, 16, 16, 15.6, "a")])
model("town_curtain_open", {"a": "town_curtain"}, [el(0, 0, 14.6, 3, 16, 15.6, "a"), el(13, 0, 14.6, 16, 16, 15.6, "a")])
w(R + "blockstates/town_curtain.json", {"variants": {f"drawn={d},facing={f}": turn("town_curtain_" + ("drawn" if d == "true" else "open"), f) for f in ROT for d in ("false", "true")}}); item("town_curtain", "Town Curtain", B + "town_curtain_drawn")
# market awnings, striped, sloping down to the front
for nm, c in (("red", (178, 52, 44)), ("green", (62, 116, 74)), ("blue", (58, 88, 142)), ("gold", (204, 156, 60))):
    a = paint("town_awning_" + nm, (236, 228, 208), 3, 2, 3); s = paint("aw" + nm, c, 5, 3, 3)
    m = (np.arange(P) // 4) % 2 == 0; a[:, m] = s[:, m]; save("town_awning_" + nm, a)
    decor("town_awning_" + nm, nm.title() + " Awning", {"a": "town_awning_" + nm, "f": "town_black_iron"}, [el(0, 9, -2, 16, 10, 16, "a", ([8, 9.5, 8], "x", -22.5)), el(0, 2.6, -.4, 16, 6.4, .2, "a")])

# the tall doors: three blocks high
DOORS = {"red": ("Red Town Door", (148, 44, 40)), "green": ("Green Town Door", (52, 92, 64)), "blue": ("Blue Town Door", (50, 72, 116)), "black": ("Black Town Door", (44, 44, 48)),
         "oak": ("Oak Town Door", (142, 100, 60)), "old": ("Old Town Door", (96, 78, 62)), "glass": ("Shop Door", (62, 84, 72)), "white": ("White Town Door", (226, 224, 214)), "steel": ("Steel Town Door", (128, 134, 132))}
def door(nm, title, c):
    H = 96; k = "town_door_" + nm
    a = paint(k, c, 4, 3, 2, H, P)
    if nm in ("oak", "old"): a[..., :3] *= (1 + .07 * np.sin(np.arange(P) * 1.3))[None, :, None]
    a[:2, :, :3] *= .7; a[-3:, :, :3] *= .7; a[:, :2, :3] *= .75; a[:, -2:, :3] *= .75
    def panel(x0, y0, x1, y1):
        a[y0, x0:x1, :3] *= .55; a[y0:y1, x0, :3] *= .6; a[y1 - 1, x0:x1, :3] *= 1.35; a[y0:y1, x1 - 1, :3] *= 1.3
    def glass(x0, y0, x1, y1, bars=()):
        a[y0:y1, x0:x1] = (200, 218, 220, 80)
        a[y0 - 1, x0 - 1:x1 + 1, :3] *= .5; a[y0 - 1:y1 + 1, x0 - 1, :3] *= .5
        for x in bars: a[y0:y1, x] = np.append(np.array(c) * .85, 255)
    if nm == "glass": glass(5, 6, 27, 26); glass(5, 32, 27, 74); panel(5, 80, 27, 92)
    elif nm == "steel":
        glass(10, 34, 22, 46)
        for y in (4, 28, 60, 90): a[y:y + 2, 3:29, :3] *= .8
    elif nm == "old":
        for y in (14, 48, 80): a[y:y + 6, 2:30, :3] *= .66
        for y in (16, 50, 82):
            for x in (5, 15, 25): a[y:y + 2, x:x + 2, :3] = (40, 38, 38)
    else:
        glass(5, 6, 27, 22, (15, 16)); panel(5, 28, 15, 56); panel(17, 28, 27, 56); panel(5, 62, 15, 90); panel(17, 62, 27, 90)
    a[57:63, 26:29] = (206, 162, 84, 255); a[62, 26:29, :3] = (120, 90, 44)
    for p in range(3): save(f"{k}_{p}", a[64 - 32 * p:96 - 32 * p])
    v = {}
    for p in range(3):
        t = {"a": f"{k}_{p}", "f": f"{k}_0"}
        ed = {"east": [0, 0, 1, 16], "west": [0, 0, 1, 16], "up": [0, 0, 16, 1], "down": [0, 15, 16, 16]}
        model(f"{k}_{p}_left", t, [el(0, 0, 13.5, 16, 16, 16, "a", uv=ed | {"north": [16, 0, 0, 16], "south": [0, 0, 16, 16]})])       # handle at the east side
        model(f"{k}_{p}_right", t, [el(0, 0, 13.5, 16, 16, 16, "a", uv=ed | {"north": [0, 0, 16, 16], "south": [16, 0, 0, 16]})])
        for f in ROT:
            for h in ("left", "right"):
                for o in (False, True):
                    # facing: the way you look going in. The leaf stands on the near side of its block; open, it lies along the hinge's side.
                    y = ROT[f]
                    if o: y += 90 if h == "left" else -90
                    m = f"{k}_{p}_{h if not o else ('right' if h == 'left' else 'left')}"
                    y %= 360
                    for lk in ("false", "true"): v[f"facing={f},hinge={h},locked={lk},open={str(o).lower()},third={p}"] = {"model": B + m} | ({"y": y} if y else {})
    w(R + f"blockstates/{k}.json", {"variants": v})
    w(R + f"models/item/{k}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"backrooms:item/{k}"}})
    w(R + f"items/{k}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{k}"}})
    im = Image.new("RGBA", (96, 96)); im.paste(Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)), (32, 0)); im.resize((32, 32), Image.LANCZOS).save(R + f"textures/item/{k}.png")
    lang[f"block.backrooms.{k}"] = title
for k, (t, c) in DOORS.items(): door(k, t, c)

# the gates in the rim: bars that go up by day
a = np.zeros((P, P, 4)); b = paint("gate", (62, 62, 66), 6, 3, 2)
m = np.zeros((P, P), bool)
for x in (2, 13, 24): m[:, x:x + 5] = True
m[4:9] = m[20:25] = True
a[m] = b[m]; save("town_portcullis", a)
model("town_portcullis_shut", {"a": "town_portcullis"}, [el(0, 0, 6, 16, 16, 10, "a")]); model("town_portcullis_open", {"a": "town_portcullis"}, [])
w(R + "blockstates/town_portcullis.json", {"variants": {f"axis={ax},open={o}": {"model": B + "town_portcullis_" + ("open" if o == "true" else "shut")} | ({"y": 90} if ax == "z" else {}) for ax in "xz" for o in ("false", "true")}})
item("town_portcullis", "Gate Bars", B + "town_portcullis_shut")

# plants
def cross(name, title, draw):
    a = np.zeros((P, P, 4)); draw(a, rng(name)); save(name, a)
    w(R + f"models/block/{name}.json", {"parent": "minecraft:block/cross", "textures": {"cross": B + name}})
    w(R + f"blockstates/{name}.json", {"variants": {"": {"model": B + name}}})
    w(R + f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": B + name}})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    lang[f"block.backrooms.{name}"] = title
def stalks(col, head, n, lo, hi):
    def f(a, r):
        for _ in range(n):
            x, h, l = r.uniform(2, 30), r.integers(lo, hi), r.normal(0, .12)
            c = np.array(col) * r.uniform(.8, 1.15)
            for k in range(h):
                X = int(x + l * k)
                if 0 <= X < P: a[P - 1 - k, X] = (*c, 255)
            if head is not None:
                for k in range(6):
                    X = int(x + l * (h + k)) + (k % 2)
                    if 0 <= X < P and h + k < P: a[P - 1 - h - k, X] = (*(np.array(head) * r.uniform(.85, 1.12)), 255)
    return f
cross("town_barley", "Barley", stalks((178, 156, 82), (214, 184, 98), 20, 14, 25))
cross("town_wild_grass", "Field Grass", stalks((104, 140, 58), None, 26, 6, 18))
def cabbages(a, r):
    for cx in (8, 23):
        yy, xx = np.mgrid[0:P, 0:P]
        d = np.hypot((xx - cx) / 7.5, (yy - 25) / 7)
        m = d < 1
        a[m] = np.concatenate([np.array((112, 158, 92)) * (1.25 - .5 * d[m])[:, None] * (1 + .15 * np.sin(np.arctan2(yy - 25, xx - cx)[m] * 7 + d[m] * 9))[:, None], np.full((m.sum(), 1), 255)], 1)
cross("town_cabbage", "Cabbages", cabbages)
def poppies(a, r):
    stalks((92, 130, 54), None, 14, 8, 20)(a, r)
    for _ in range(6):
        x, y = r.integers(3, 27), r.integers(9, 22); c = r.choice(((206, 52, 40), (232, 208, 96), (226, 226, 232), (104, 116, 196)))
        a[y:y + 3, x:x + 3] = (*c, 255); a[y + 1, x + 1] = (60, 48, 40, 255)
cross("town_field_flowers", "Field Flowers", poppies)

# ================================================================ signs: three blocks wide, one of many words
SIGNS = ["BAKERY", "DINER", "GROCER", "HATTER", "TAILOR", "BOOKS", "TOYS", "FLOWERS", "SWEETS", "CHEMIST", "BARBER", "THE SLOW HAND", "BANK", "TOWN HALL", "COURT HOUSE", "POLICE",
         "SCHOOL", "LIBRARY", "HOSPITAL", "CLINIC", "FIRE STATION", "POST OFFICE", "BUS DEPOT", "CLOCK PARTS", "WAREHOUSE", "RAIL YARD", "FOUNDRY", "HOTEL", "THEATRE", "SECOND-HAND", "OFFICES", "BASE"]
STYLE = {"TOWN HALL": 1, "COURT HOUSE": 1, "BANK": 1, "POLICE": 2, "HOSPITAL": 3, "CLINIC": 3, "FIRE STATION": 4, "BASE": 5, "WAREHOUSE": 5, "RAIL YARD": 5, "FOUNDRY": 5, "CLOCK PARTS": 5}
PAL = [((46, 66, 56), (232, 208, 140)), ((222, 216, 200), (50, 46, 42)), ((38, 52, 92), (236, 236, 236)), ((238, 240, 238), (46, 96, 120)), ((150, 40, 34), (244, 226, 180)), ((70, 70, 70), (236, 214, 120))]
ALT = [(46, 66, 56), (110, 44, 42), (44, 58, 92), (92, 66, 44)]
v = {}
for i, t in enumerate(SIGNS):
    bg, fg = PAL[STYLE.get(t, 0)]
    if not STYLE.get(t): bg = ALT[i % 4]
    a = paint("sign" + t, bg, 4, 2, 3, 32, 96)
    a[:3] = brass("sb")[:3].repeat(3, 1)[:, :96]; a[-3:] = a[:3] * np.array((.8, .8, .8, 1)); a[:, :2] = a[:, -2:] = (150, 112, 52, 255)
    q = Image.new("L", (96 * 4, 32 * 4)); d = ImageDraw.Draw(q); s = 76
    while d.textlength(t, ImageFont.truetype(SERIF, s)) > 92 * 4 - 26: s -= 2
    d.text((192, 66), t, 255, ImageFont.truetype(SERIF, s), "mm")
    m = np.array(q.resize((96, 32), Image.LANCZOS)).astype(float)[..., None] / 255
    a[..., :3] = a[..., :3] * (1 - m) + np.array(fg) * m
    for p in range(3):
        save(f"town_sign_{i}_{p}", a[:, p * 32:p * 32 + 32])
        model(f"town_sign_{i}_{p}", {"a": f"town_sign_{i}_{p}", "f": "town_brass_trim"}, [el(0, 1, 14, 16, 15, 16, "f", faces={"north": "a"}, uv={"north": [0, 0, 16, 16]})])
        for f in ROT: v[f"facing={f},kind={i},part={p}"] = turn(f"town_sign_{i}_{p}", f)
w(R + "blockstates/town_sign.json", {"variants": v}); item("town_sign", "Town Sign", B + "town_sign_0_1")
# the avenues' numerals, on a plate
NUM = ["XII", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI"]
v = {}
for i, t in enumerate(NUM):
    a = paint("num" + t, (240, 234, 214), 3, 1.5, 5); yy, xx = np.mgrid[0:P, 0:P]; d = np.hypot(xx - 15.5, yy - 15.5)
    a[d > 15.6] = 0; m = (d > 13.2) & (d <= 15.6); a[m] = brass("nr")[m]
    q = Image.new("L", (128, 128)); g = ImageDraw.Draw(q); s = 62
    while g.textlength(t, ImageFont.truetype(SERIF, s)) > 92: s -= 2
    g.text((64, 64), t, 255, ImageFont.truetype(SERIF, s), "mm")
    m = np.array(q.resize((P, P), Image.LANCZOS)).astype(float)[..., None] / 255
    a[..., :3] = a[..., :3] * (1 - m) + np.array((30, 28, 30)) * m
    save(f"town_number_{i}", a); model(f"town_number_{i}", {"a": f"town_number_{i}"}, [el(0, 0, 15.2, 16, 16, 15.9, "a", skip=("east", "west", "up", "down"), uv=[0, 0, 16, 16])])
    for f in ROT: v[f"facing={f},hour={i}"] = turn(f"town_number_{i}", f)
w(R + "blockstates/town_number.json", {"variants": v}); item("town_number", "Avenue Number", B + "town_number_0")
# a wall clock without hands: the client draws them
a = paint("town_clock", (246, 240, 222), 2, 1, 5); yy, xx = np.mgrid[0:P, 0:P]; d = np.hypot(xx - 15.5, yy - 15.5); t = np.degrees(np.arctan2(xx - 15.5, 15.5 - yy)) % 360
a[d > 15.6] = 0; m = (d > 13) & (d <= 15.6); a[m] = brass("cl")[m]
m = (d > 10.2) & (d < 12.6) & (np.abs((t + 15) % 30 - 15) < 5); a[m] = (30, 28, 30, 255)
save("town_clock", a)
decor("town_clock", "Town Clock", {"a": "town_clock", "b": "town_brass_trim"}, [el(1, 1, 14.4, 15, 15, 15.4, "a", skip=("east", "west", "up", "down"), uv=[0, 0, 16, 16]), el(3, 3, 15.4, 13, 13, 16, "b")])
# clock parts for the Works' and the workshops' walls: a gear standing out of the wall, turned slowly by the client where it matters
a = np.zeros((P, P, 4)); m = gear_mask(P, 15.5, 15.5, 15.5, 9.5, 14, 0, 4.5, 5) > .5; a[m] = brass("wg", (198, 152, 74))[m]; e = m & ~np.roll(m, 1, 0); a[e, :3] *= 1.25; save("town_wall_gear", a)
decor("town_wall_gear", "Wall Gear", {"a": "town_wall_gear", "b": "town_brass_trim"}, [el(0, 0, 13.5, 16, 16, 15, "a", skip=("east", "west", "up", "down"), uv=[0, 0, 16, 16]), el(6.5, 6.5, 12.5, 9.5, 9.5, 16, "b")])

# ================================================================ outside walls with another face indoors: town_wall_<outside>, "in" the paper
OUTSIDE = {"red_brick": "Market Brick", "buff_brick": "Buff Brick", "brown_brick": "School Brick", "soot_brick": "Sooty Brick", "orange_brick": "Station Brick", "glazed_brick": "Glazed Brick", "limestone": "Limestone",
           "ashlar": "Tower Stone", "villa": "Stucco", "crooked_boards": "Crooked Board", "dark_boards": "Timber", "timber_post": "Timbered", "timber_cross": "Cross-Timbered", "timber_rail": "Railed Timber", "daub": "Daub",
           "painted_boards": "Painted Board", "army_concrete": "Base Concrete", "corrugated": "Corrugated", "barn_boards": "Barn Board", "breeze": "Breeze Block"}
INSIDE = ["plaster_cream", "plaster_green", "plaster_blue", "plaster_rose", "plaster_white", "paper_clocks", "paper_cogs", "paper_stripe", "paper_night", "wainscot", "white_tile", "breeze"]
w(R + "models/block/town_wall.json", {"parent": "minecraft:block/block", "textures": {"particle": "#o"}, "elements": [
    {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {f: {"texture": "#i" if f == "south" else "#o", "cullface": f} for f in ("north", "south", "east", "west", "up", "down")}}]})
for o, t in OUTSIDE.items():
    v = {}
    for i, n in enumerate(INSIDE):
        w(R + f"models/block/town_wall_{o}_{i}.json", {"parent": B + "town_wall", "textures": {"o": B + "town_" + o, "i": B + "town_" + n}})
        for f in ROT: v[f"facing={f},in={i}"] = turn(f"town_wall_{o}_{i}", f)
    w(R + f"blockstates/town_wall_{o}.json", {"variants": v})
    item("town_wall_" + o, t + " House Wall", B + f"town_wall_{o}_5")

json.dump(lang, open(LANG, "w"), indent=1, ensure_ascii=False)
print(len([k for k in lang if "backrooms.town_" in k]), "town blocks")

# floors that make a storey's ceiling as well: plaster on their underside
for n in "parquet carpet_red carpet_green carpet_blue lino_green marble check check_red white_tile".split():
    w(R + f"models/block/town_{n}.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {"top": B + "town_" + n, "side": B + "town_" + n, "bottom": B + "town_plaster_white"}})
