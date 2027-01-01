#!/usr/bin/env python3
"""Motion's look since the remodel of 27 Dec 2026: the ground in thin layers, smooth roofs, sash windows, the glass mountain, signs.

    PYTHONPATH=tools python3 tools/make_motion_remodel.py

After the author's two pictures of the original (references/level94/user-supplied/01 and 10): cream houses with brown roofs, a white
picket fence, round hills going from green to dry gold, pale roads with a kerb, dirt paths. All drawn here, 32 pixels a block.
"""
import json

import numpy as np
from PIL import Image, ImageDraw, ImageFont

from modelkit import R, scaled_display, w

LANG = R + "lang/en_us.json"
lang = json.load(open(LANG))
T = R + "textures/block/"
B = "backrooms:block/"
P = 32
ROT = {"north": 0, "east": 90, "south": 180, "west": 270}


def rng(name):
    return np.random.default_rng(sum(ord(c) * (i + 13) for i, c in enumerate(name)) + 94)


def save(name, a):
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).save(T + name + ".png")


def blank(alpha=255, h=P, wd=P):
    a = np.zeros((h, wd, 4))
    a[..., 3] = alpha
    return a


def noise(r, k, h=P, wd=P):
    """Blobby noise that tiles, 0..1."""
    n = r.random((h, wd))
    for _ in range(k):
        n = (n + np.roll(n, 1, 0) + np.roll(n, 1, 1) + np.roll(n, -1, 0) + np.roll(n, -1, 1)) / 5
    return (n - n.min()) / (n.max() - n.min())


def paint(name, base, amp=5, grain=2.5, k=4, alpha=255, h=P, wd=P):
    """Matt paint over card: soft blotches and a fine tooth."""
    r = rng(name)
    a = blank(alpha, h, wd)
    a[..., :3] = np.array(base, float) + ((noise(r, k, h, wd) - .5) * 2 * amp + r.normal(0, grain, (h, wd)))[..., None]
    return a


def item(name, title, model=None):
    w(R + f"models/item/{name}.json", {"parent": model or B + name, "display": scaled_display(1.0)})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    lang[f"block.backrooms.{name}"] = title


def cube(name, title, tex=None):
    w(R + f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": B + (tex or name)}})
    w(R + f"blockstates/{name}.json", {"variants": {"": {"model": B + name}}})
    item(name, title)


def el(x0, y0, z0, x1, y1, z1, tex, emit=0, rot=None, skip=(), uv=None, cull=False, faces=None):
    f = {}
    for side in ("north", "south", "east", "west", "up", "down"):
        if side in skip:
            continue
        u = uv or {"north": [16 - x1, 16 - y1, 16 - x0, 16 - y0], "south": [x0, 16 - y1, x1, 16 - y0], "east": [16 - z1, 16 - y1, 16 - z0, 16 - y0],
                   "west": [z0, 16 - y1, z1, 16 - y0], "up": [x0, z0, x1, z1], "down": [x0, 16 - z1, x1, 16 - z0]}[side]
        f[side] = {"texture": f"#{(faces or {}).get(side, tex)}", "uv": [min(16, max(0, q)) for q in u]}
        if cull:
            at = {"north": z0 <= 0, "south": z1 >= 16, "west": x0 <= 0, "east": x1 >= 16, "down": y0 <= 0, "up": y1 >= 16}[side]
            if at:
                f[side]["cullface"] = side
    e = {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": f}
    if emit:
        e["light_emission"] = emit
    if rot:
        e["rotation"] = {"origin": rot[0], "axis": rot[1], "angle": rot[2]}
    return e


def model(name, tex, elements, ao=True):
    first = next(iter(tex.values()))
    w(R + f"models/block/{name}.json", {"parent": "minecraft:block/block", "ambientocclusion": ao, "textures": {"particle": B + first} | {k: B + v for k, v in tex.items()}, "elements": elements})


def turn(m, f, **kw):
    y = ROT[f]
    return {"model": B + m} | ({"y": y} if y else {}) | kw


def decor(name, title, tex, elements, ao=True):
    """A thing that faces a way (north as drawn)."""
    model(name, tex, elements, ao)
    w(R + f"blockstates/{name}.json", {"variants": {f"facing={f}": turn(name, f) for f in ROT}})
    item(name, title)


# ================================================================ the ground: a block, or any eighth of one
def layers(name, title, tones, tex):
    """tones: None, or how many textures it comes in."""
    v = {}
    for t in range(tones or 1):
        tx = tex(t)
        base = name + (f"_{t}" if tones else "")
        for n in range(1, 9):
            m = f"{base}_l{n}" if n < 8 else base
            h = 2 * n
            if n == 8:
                w(R + f"models/block/{m}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": B + tx}})
            else:
                model(m, {"a": tx}, [el(0, 0, 0, 16, h, 16, "a", cull=True)])
            key = f"layers={n}" + (f",tone={t}" if tones else "")
            v[key] = [{"model": B + m} | ({"y": y} if y else {}) for y in (0, 90, 180, 270)]
    w(R + f"blockstates/{name}.json", {"variants": v})
    item(name, title, B + name + ("_1" if tones else ""))


TONES = [((74, 104, 38), (96, 128, 48)), ((86, 116, 42), (110, 142, 54)), ((102, 126, 46), (128, 150, 58)),
         ((118, 130, 50), (146, 154, 64)), ((134, 130, 56), (162, 154, 74)), ((146, 128, 64), (174, 154, 86))]
for t, (lo, hi) in enumerate(TONES):
    r = rng("motion_turf")                                       # the same blades in every tone, so that one runs into the next
    n = noise(r, 2) * .55 + r.random((P, P)) * .45
    a = blank()
    a[..., :3] = np.array(lo, float) + (np.array(hi, float) - lo) * n[..., None]
    for _ in range(46):                                          # short blades catching the light, and gaps between
        x, y, k = r.integers(0, P), r.integers(0, P), r.integers(2, 5)
        up = r.random() < .6
        for q in range(k):
            a[(y - q) % P, x, :3] = np.array(hi, float) * (1.10 if up else .74)
    save(f"motion_turf_{t}", a)
layers("motion_turf", "Hill Turf", 6, lambda t: f"motion_turf_{t}")

r = rng("motion_road")
a = paint("motion_road", (168, 162, 152), 5, 5, 3)
for _ in range(70):
    a[r.integers(0, P), r.integers(0, P), :3] += r.choice([-22, -14, 16])
save("motion_road", a)
layers("motion_road", "Pale Road", None, lambda t: "motion_road")
a = paint("motion_kerb", (208, 203, 193), 4, 3, 3)
a[:, 0, :3] *= .86
save("motion_kerb", a)
layers("motion_kerb", "Kerb", None, lambda t: "motion_kerb")
a = paint("motion_path", (182, 158, 116), 9, 5, 3)
r = rng("motion_path2")
for _ in range(26):
    y, x = r.integers(0, P, 2)
    a[y, x:x + 2, :3] = np.array((150, 126, 90)) + r.integers(-8, 9)
save("motion_path", a)
layers("motion_path", "Dirt Path", None, lambda t: "motion_path")
a = paint("motion_paving", (198, 190, 174), 4, 3, 3)
a[::16, :, :3] *= .84
a[:16, 15, :3] *= .84
a[16:, 31, :3] *= .84
save("motion_paving", a)
layers("motion_paving", "Paving", None, lambda t: "motion_paving")

# grass standing on it, let down by as many eighths as the ground is short of a whole block
GREENS = [(92, 122, 46), (110, 140, 54), (126, 152, 60), (80, 106, 40)]
GOLDS = [(150, 144, 70), (168, 156, 84), (138, 130, 60), (182, 166, 98)]


def blades(a, r, n, lo, hi, cols, lean=.3):
    for _ in range(n):
        x, h, d = r.integers(0, P), r.integers(lo, hi + 1), r.uniform(-lean, lean)
        c = np.array(cols[r.integers(0, len(cols))], float)
        for k in range(h):
            q = int(round(x + d * k))
            if 0 <= q < P:
                a[P - 1 - k, q] = (*(c * (.72 + .4 * k / h)), 255)


def tuft(name, title, draw, h):
    r = rng(name)
    a = np.zeros((P, P, 4))
    draw(a, r)
    save(name, a)
    v = {}
    for s in range(8):
        els = []
        for ang in (45, -45):
            els.append({"from": [.5, -2 * s, 8], "to": [15.5, h - 2 * s, 8], "shade": False, "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": ang, "rescale": True},
                        "faces": {q: {"texture": "#c", "uv": [0, 0, 16, 16]} for q in ("north", "south")}})
        w(R + f"models/block/{name}_{s}.json", {"ambientocclusion": False, "textures": {"particle": B + name, "c": B + name}, "elements": els})
        v[f"sink={s}"] = [{"model": B + f"{name}_{s}"} | ({"y": y} if y else {}) for y in (0, 90)]
    w(R + f"blockstates/{name}.json", {"variants": v})
    w(R + f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": B + name}})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    lang[f"block.backrooms.{name}"] = title


tuft("motion_tuft", "Hill Grass", lambda a, r: blades(a, r, 34, 6, 15, GREENS), 9)
tuft("motion_dry_tuft", "Dry Hill Grass", lambda a, r: blades(a, r, 40, 9, 25, GOLDS), 12)


def daisies(a, r):
    blades(a, r, 14, 5, 12, GREENS)
    for _ in range(5):
        x, y = r.integers(4, 28), r.integers(10, 20)
        a[y:, x] = (96, 126, 50, 255)
        a[y - 1:y + 2, x - 1:x + 2] = (240, 236, 222, 255)
        a[y, x] = (232, 186, 60, 255)


tuft("motion_daisies", "Hill Daisies", daisies, 10)

# ================================================================ houses
SIDING = {"cream": (242, 226, 178), "white": (236, 233, 222), "butter": (238, 212, 138), "tan": (206, 184, 146), "blue": (172, 194, 204), "rose": (220, 178, 164)}
WHITE = (244, 241, 230)


def siding(c, band=False, edge=None):
    """Clapboards, very low; a white board across (band) or down one side (edge: 'l' or 'r')."""
    a = paint("siding" + c, SIDING[c], 3, 2, 4)
    a[7::8, :, :3] *= .915
    a[0::8, :, :3] *= 1.02
    if band:
        a[24:32, :, :3] = paint("bandw", WHITE, 2, 1.5)[24:32, :, :3]
        a[31, :, :3] *= .84
    if edge:
        s = slice(0, 6) if edge == "l" else slice(26, 32)
        a[:, s, :3] = paint("edgew", WHITE, 2, 1.5)[:, s, :3]
        a[:, 6 if edge == "l" else 25, :3] *= .84
    return a


def walls(name, title, tex, left, right, base=None):
    """A wall cube with a corner form: corner=none, or the way its outer corner points (nw, ne, se, sw)."""
    w(R + f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": B + tex}})
    model(name + "_corner", {"a": tex, "l": left, "r": right}, [el(0, 0, 0, 16, 16, 16, "a", cull=True, faces={"north": "r", "west": "l"})])
    w(R + f"blockstates/{name}.json", {"variants": {"corner=none": {"model": B + name}} | {
        f"corner={c}": {"model": B + name + "_corner"} | ({"y": y} if y else {}) for c, y in (("nw", 0), ("ne", 90), ("se", 180), ("sw", 270))}})
    item(name, title)


for c in SIDING:
    save(f"motion_siding_{c}", siding(c))
    save(f"motion_siding_{c}_l", siding(c, edge="l"))
    save(f"motion_siding_{c}_r", siding(c, edge="r"))
    save(f"motion_band_{c}", siding(c, True))
    save(f"motion_band_{c}_l", siding(c, True, "l"))
    save(f"motion_band_{c}_r", siding(c, True, "r"))
    walls(f"motion_siding_{c}", f"{c.title()} Clapboard", f"motion_siding_{c}", f"motion_siding_{c}_l", f"motion_siding_{c}_r")
    walls(f"motion_band_{c}", f"{c.title()} Clapboard with a Band", f"motion_band_{c}", f"motion_band_{c}_l", f"motion_band_{c}_r")
a = paint("motion_trim", WHITE, 3, 1.6)
save("motion_trim", a)
cube("motion_trim", "White Trim")
a = paint("motion_base", (150, 104, 66), 8, 5, 3)
a[15::16, :, :3] *= .8
save("motion_base", a)
cube("motion_base", "Brown Footing")


def shingles(name, base):
    r = rng(name)
    a = paint(name, base, 5, 4, 3)
    for row in range(4):
        y = row * 8
        off = (row % 2) * 4
        a[y + 7, :, :3] *= .74
        for x in range(off, P + 8, 8):
            a[y:y + 8, x % P, :3] *= .84
            a[y:y + 7, (x + 1) % P:(x + 8) % P or P, :3] += r.normal(0, 7)
    return a


for c, col, title in (("brown", (134, 104, 82), "Brown"), ("red", (128, 66, 54), "Dark Red"), ("slate", (112, 122, 132), "Slate")):
    save(f"motion_roof_{c}", shingles(f"motion_roof_{c}", col))
    n = f"motion_roof_{c}"
    slab = el(0, 6, -3.3137, 16, 8, 19.3137, "a", rot=([8, 8, 8], "x", 45), faces={"down": "t"})
    slab["faces"]["up"]["uv"] = [0, 0, 16, 16]
    model(n, {"a": n, "t": "motion_trim"}, [slab])
    for side, x0, x1 in (("left", -1, .6), ("right", 15.4, 17)):      # a white rake board down the open side (left: the west, looking uphill)
        board = el(x0, 3, -3.3137, x1, 8.3, 19.3137, "t", rot=([8, 8, 8], "x", 45))
        fill = [el(0, 2 * q, 0, 16, 2 * q + 2, 13 - 2 * q, "s", cull=True) for q in range(7)]      # and the wall's own boards under it, down to the wall
        for i, s in enumerate(SIDING): model(f"{n}_{side}_{i}", {"a": n, "t": "motion_trim", "s": f"motion_siding_{s}"}, [slab, board] + fill)
    w(R + f"blockstates/{n}.json", {"variants": {f"boards={i},edge={e},facing={f}": turn(n + ("" if e == "none" else f"_{e}_{i}"), f) for f in ROT for e in ("none", "left", "right") for i in range(6)}})
    item(n, f"{title} Shingle Slope")
a = blank()
for k in range(4):
    a[:, k * 8:k * 8 + 8, :3] = paint(f"aw{k}", (196, 62, 52) if k % 2 else (240, 234, 218), 3, 2)[:, k * 8:k * 8 + 8, :3]
save("motion_awning", a)
slab = el(0, 7.2, -3.3137, 16, 8, 19.3137, "a", rot=([8, 8, 8], "x", 45))
slab["faces"]["up"]["uv"] = slab["faces"]["down"]["uv"] = [0, 0, 16, 16]
decor("motion_awning", "Striped Awning", {"a": "motion_awning"}, [slab])
pipe = "motion_trim"
model("motion_vents", {"a": pipe}, [el(4, -9, 6, 6, 3, 8, "a"), el(10, -7, 6, 12, 5, 8, "a")])
w(R + "blockstates/motion_vents.json", {"variants": {f"facing={f}": turn("motion_vents", f) for f in ROT}})
item("motion_vents", "Roof Vents")

# windows: a sash two blocks tall, dark behind the glass, in a white frame set into the wall
r = rng("pane")
a = blank(196)
a[..., :3] = np.array((26, 30, 34)) + noise(r, 5)[..., None] * 16
yy, xx = np.mgrid[0:P, 0:P]
sh = (np.abs((xx + yy) - 30) < 3) | (np.abs((xx + yy) - 38) < 1.5)
a[sh] = (92, 104, 112, 176)
save("motion_pane", a)


def window(half):
    e = [el(0, 0, 0, 2, 16, 16, "t"), el(14, 0, 0, 16, 16, 16, "t")]
    lo, hi = (1.5, 16) if half == "lower" else (0, 14)
    if half == "lower":
        e += [el(0, 0, -1, 16, 1.5, 16, "t")]
    else:
        e += [el(0, 14, 0, 16, 16, 16, "t")]
    zg = 4 if half == "lower" else 3                               # the upper sash stands a little in front
    e.append(el(2, lo, zg, 14, hi, zg + .4, "g", skip=("up", "down", "east", "west")))
    for x in (5.6, 9.6):
        e.append(el(x, lo, zg - .5, x + .8, hi, zg + .9, "t"))
    e.append(el(2, (lo + hi) / 2 - .4, zg - .5, 14, (lo + hi) / 2 + .4, zg + .9, "t"))
    if half == "upper":
        e.append(el(2, 0, zg - 1, 14, 1.4, zg + 1.6, "t"))
    return e


for half in ("lower", "upper"):
    model(f"motion_window_{half}", {"t": "motion_trim", "g": "motion_pane"}, window(half))
w(R + "blockstates/motion_window.json", {"variants": {f"facing={f},half={h}": turn(f"motion_window_{h}", f) for f in ROT for h in ("lower", "upper")}})
item("motion_window", "Sash Window", B + "motion_window_lower")
model("motion_shopfront", {"t": "motion_trim", "g": "motion_pane"}, [el(0, 0, 6, 16, 16, 6.4, "g", skip=("up", "down", "east", "west"), cull=False), el(0, 0, 5, 16, 1, 8, "t"), el(0, 15, 5, 16, 16, 8, "t"), el(0, 0, 5.4, 1, 16, 7.4, "t")])
w(R + "blockstates/motion_shopfront.json", {"variants": {f"facing={f}": turn("motion_shopfront", f) for f in ROT}})
item("motion_shopfront", "Shop Window")


# ---- doors that open
def door(name, title, col):
    r = rng(name)
    top = paint(name + "t", col, 4, 2)
    bot = paint(name + "b", col, 4, 2)
    dark = np.array(col, float) * .72
    for a, boxes in ((top, ((6, 6, 14, 26), (18, 6, 26, 26))), (bot, ((6, 2, 14, 12), (18, 2, 26, 12), (6, 16, 14, 28), (18, 16, 26, 28)))):
        for x0, y0, x1, y1 in boxes:
            a[y0:y1, x0:x1, :3] = np.array(col, float) * .93
            a[y0, x0:x1, :3] = dark
            a[y0:y1, x0, :3] = dark
            a[y1 - 1, x0:x1, :3] = np.array(col, float) * 1.12
    for y0, y1 in ((6, 16),):                                     # two little lights at the top
        for x0, x1 in ((6, 14), (18, 26)):
            top[y0:y1, x0:x1, :3] = (54, 62, 68)
            top[y0, x0:x1, :3] = dark
    bot[1:4, 27:30, :3] = (214, 178, 92)
    save(name + "_top", top)
    save(name + "_bottom", bot)
    v = {}
    for half in ("lower", "upper"):
        for hinge in ("left", "right"):
            for op in ("", "_open"):
                m = f"{name}_{'bottom' if half == 'lower' else 'top'}_{hinge}{op}"
                w(R + f"models/block/{m}.json", {"parent": f"minecraft:block/door_{'bottom' if half == 'lower' else 'top'}_{hinge}{op}", "textures": {"bottom": B + name + "_bottom", "top": B + name + "_top"}})
        for f, y in {"east": 0, "south": 90, "west": 180, "north": 270}.items():
            for hinge in ("left", "right"):
                for op in (False, True):
                    yy = (y + ((90 if hinge == "left" else -90) if op else 0)) % 360
                    m = f"{name}_{'bottom' if half == 'lower' else 'top'}_{hinge}{'_open' if op else ''}"
                    for pw in ("false", "true"):
                        v[f"facing={f},half={half},hinge={hinge},open={str(op).lower()},powered={pw}"] = {"model": B + m} | ({"y": yy} if yy else {})
    w(R + f"blockstates/{name}.json", {"variants": v})
    item(name, title, B + name + "_bottom_left")


door("motion_door_brown", "Brown House Door", (132, 92, 62))
door("motion_door_red", "Red House Door", (160, 58, 48))
door("motion_door_blue", "Blue House Door", (74, 108, 134))

# ---- insides: papered walls, floors, ceilings
for c, base, mark in (("rose", (228, 206, 190), (206, 142, 134)), ("green", (204, 212, 184), (142, 164, 122)), ("blue", (198, 210, 216), (132, 158, 178)), ("gold", (232, 214, 172), (204, 166, 98))):
    a = paint("paper" + c, base, 3, 2)
    a[:, ::16, :3] = np.array(mark) * .6 + np.array(base) * .4
    for cx, cy in ((8, 8), (24, 24)):
        for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1), (2, 1), (-2, 1), (0, 3), (0, 2)):
            a[cy + dy, cx + dx, :3] = mark
    save(f"motion_paper_{c}", a)
    cube(f"motion_paper_{c}", f"{c.title()} Wallpaper")
a = blank()
r = rng("motion_floor")
for k in range(4):
    base = np.array((172, 124, 78)) + r.normal(0, 8)
    a[k * 8:k * 8 + 8, :, :3] = base + r.normal(0, 3, (8, P, 1)) + np.sin(np.arange(P) * .4 + k)[None, :, None] * 3
    a[k * 8 + 7, :, :3] *= .7
    a[k * 8:k * 8 + 7, (k * 13 + 5) % P, :3] *= .72
save("motion_floor", a)
cube("motion_floor", "House Floorboards")
a = paint("motion_lino", (226, 220, 202), 3, 2)
q = ((yy // 8 + xx // 8) % 2 == 0)
a[q, :3] = paint("motion_lino2", (134, 160, 150), 3, 2)[q, :3]
save("motion_lino", a)
cube("motion_lino", "Kitchen Lino")
a = paint("motion_ceiling", (236, 230, 214), 2, 2)
save("motion_ceiling", a)
cube("motion_ceiling", "House Ceiling")

# ================================================================ the water towers, posts and rails
a = paint("motion_tank", (232, 232, 226), 3, 2)
a[:, 31, :3] *= .9
a[31, :, :3] *= .9
save("motion_tank", a)
cube("motion_tank", "Water Tank")
model("motion_leg", {"a": "motion_tank"}, [el(5.5, 0, 5.5, 10.5, 16, 10.5, "a")])
w(R + "blockstates/motion_leg.json", {"variants": {f"facing={f}": turn("motion_leg", f) for f in ROT}})
item("motion_leg", "Tower Leg")
decor("motion_rail", "White Railing", {"a": "motion_tank"}, [el(0, 13.5, .5, 16, 15, 2, "a"), el(0, 7, .7, 16, 8, 1.7, "a"), el(0, 0, .5, 1.5, 15, 2, "a"), el(14.5, 0, .5, 16, 15, 2, "a"), el(7.2, 0, .7, 8.4, 14, 1.7, "a")])

# ================================================================ the square
decor("motion_bench", "Park Bench", {"a": "motion_floor", "m": "motion_iron"}, [el(-8, 6, 5, 24, 7.2, 7, "a"), el(-8, 6, 7.6, 24, 7.2, 9.6, "a"), el(-8, 6, 10.2, 24, 7.2, 12.2, "a"),
      el(-8, 9, 12.6, 24, 11, 13.6, "a"), el(-8, 12, 13, 24, 14, 14, "a")] + [el(x, 0, 5, x + 1.4, 6, 12.6, "m") for x in (-6, 20.6)] + [el(x, 6, 12.4, x + 1.4, 14.5, 13.4, "m") for x in (-6, 20.6)])
a = paint("motion_iron", (52, 60, 56), 4, 3)
save("motion_iron", a)
a = paint("motion_lampglass", (255, 238, 196), 2, 1)
save("motion_lampglass", a)
model("motion_lamp_post", {"m": "motion_iron"}, [el(6.8, 0, 6.8, 9.2, 16, 9.2, "m"), el(5, 0, 5, 11, 2, 11, "m")])
model("motion_lamp_mid", {"m": "motion_iron"}, [el(6.8, 0, 6.8, 9.2, 16, 9.2, "m")])
model("motion_lamp_head", {"m": "motion_iron", "g": "motion_lampglass"}, [el(6.8, 0, 6.8, 9.2, 3, 9.2, "m"), el(4.6, 3, 4.6, 11.4, 4, 11.4, "m"), el(5, 4, 5, 11, 12, 11, "g", emit=15), el(4, 12, 4, 12, 13, 12, "m"), el(6, 13, 6, 10, 14.5, 10, "m")])
w(R + "blockstates/motion_lamp_post.json", {"variants": {f"part={k}": {"model": B + f"motion_lamp_{m}"} for k, m in enumerate(("post", "mid", "head"))}})
item("motion_lamp_post", "Street Lamp", B + "motion_lamp_head")


# signs over the shops: three blocks wide, six of them, all made up
FONT = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf", 21)
SHOPS = (("BAKERY", (158, 62, 48), (248, 232, 192)), ("TOYS", (52, 96, 142), (250, 220, 110)), ("PICTURES", (36, 34, 40), (244, 206, 96)), ("POST", (58, 98, 72), (244, 236, 214)),
         ("GROCER", (222, 206, 160), (120, 52, 40)), ("RADIOS", (108, 70, 48), (248, 234, 200)))
v = {}
for k, (word, bg, fg) in enumerate(SHOPS):
    a = paint("sign" + word, bg, 4, 2.5, 4, 255, 32, 96)
    im = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8))
    d = ImageDraw.Draw(im)
    fo = FONT
    while d.textlength(word, font=fo) > 84:
        fo = ImageFont.truetype(FONT.path, fo.size - 1)
    x0, y0, x1, y1 = d.textbbox((0, 0), word, font=fo)
    d.text((48 - (x0 + x1) / 2, 16 - (y0 + y1) / 2), word, font=fo, fill=(*fg, 255))
    d.rectangle((1, 1, 94, 30), outline=(*fg, 255))
    for c in range(3):
        n = f"motion_shop_sign_{k}_{c}"
        im.crop((c * 32, 0, c * 32 + 32, 32)).save(T + n + ".png")
        model(n, {"f": n, "m": "motion_iron"}, [el(0, 0, 13, 16, 16, 16, "m", faces={"north": "f"})])
        for f in ROT:
            v[f"facing={f},kind={k},part={c}"] = turn(n, f)
w(R + "blockstates/motion_shop_sign.json", {"variants": v})
item("motion_shop_sign", "Shop Sign", B + "motion_shop_sign_0_1")

# ================================================================ the trees
r = rng("motion_leaves")
for t, cols in ((0, [(66, 98, 40), (84, 120, 48), (102, 138, 58), (52, 80, 34)]), (1, [(98, 116, 44), (120, 136, 54), (140, 150, 66), (80, 96, 38)])):
    n = noise(r, 1)
    a = blank()
    a[..., :3] = np.array(cols, float)[np.minimum((n * 4).astype(int), 3)]
    a[noise(r, 1) < .26, 3] = 0
    a[a[..., 3] == 0, :3] = cols[3]
    save(f"motion_leaves_{t}", a)
    cube(f"motion_leaves_{'green' if t == 0 else 'pale'}", "Tree Leaves" if t == 0 else "Pale Tree Leaves", f"motion_leaves_{t}")
a = paint("motion_bark", (116, 94, 70), 10, 6, 2)
a[:, ::5, :3] *= .8
save("motion_bark", a)
model("motion_trunk", {"a": "motion_bark"}, [el(3.5, 0, 3.5, 12.5, 16, 12.5, "a")])
w(R + "blockstates/motion_trunk.json", {"variants": {f"facing={f}": turn("motion_trunk", f) for f in ROT}})
item("motion_trunk", "Tree Trunk")

# ================================================================ the glass mountain, thin layers too, and the castle on it
v = {}
for s, al in enumerate((0, 26, 58, 96)):
    a = blank(al)
    r = rng("motion_glass")
    n = noise(r, 6)
    a[..., :3] = np.array((190, 220, 238)) + (n[..., None] - .5) * 40
    if s:
        a[(np.abs(n - .62) < .02), 3] = min(255, al + 60)
        a[(np.abs(n - .62) < .02), :3] = (240, 248, 252)
    save(f"motion_glass_{s}", a)
    for n in range(1, 9):
        m = f"motion_glass_{s}_l{n}"
        if s == 0:
            w(R + f"models/block/{m}.json", {"textures": {"particle": B + "motion_glass_1"}, "elements": []})
        else:
            model(m, {"a": f"motion_glass_{s}"}, [el(0, 0, 0, 16, 2 * n, 16, "a", cull=True)], ao=False)
        v[f"layers={n},stage={s}"] = {"model": B + m}
w(R + "blockstates/motion_glass.json", {"variants": v})
item("motion_glass", "Glass Mountain", B + "motion_glass_3_l8")
a = paint("motion_castle", (214, 212, 204), 6, 4, 4)
for row in range(4):
    a[row * 8 + 7, :, :3] *= .86
    for x in ((0, 16) if row % 2 else (8, 24)):
        a[row * 8:row * 8 + 7, x, :3] *= .88
save("motion_castle", a)
cube("motion_castle", "Pale Castle Stone")
a = paint("motion_castle_dark", (170, 172, 172), 6, 4, 4)
a[15::16, :, :3] *= .84
save("motion_castle_dark", a)
cube("motion_castle_dark", "Castle Coping")
model("motion_arrowslit", {"a": "motion_castle", "d": "motion_iron"}, [el(0, 0, 0, 6, 16, 16, "a"), el(10, 0, 0, 16, 16, 16, "a"), el(6, 0, 6, 10, 16, 16, "d")])
w(R + "blockstates/motion_arrowslit.json", {"variants": {f"facing={f}": turn("motion_arrowslit", f) for f in ROT}})
item("motion_arrowslit", "Castle Slit Window")

# ================================================================ the fun-house
for c, col in (("red", (206, 52, 44)), ("blue", (46, 92, 184)), ("yellow", (244, 200, 48)), ("green", (64, 158, 84))):
    a = paint("motion_vinyl_" + c, col, 5, 2)
    a[0, :, :3] *= 1.12
    a[31, :, :3] *= .78
    a[:, 0, :3] *= 1.08
    a[:, 31, :3] *= .8
    save(f"motion_vinyl_{c}", a)
    cube(f"motion_vinyl_{c}", f"{c.title()} Padding")
    a = paint("motion_plastic_" + c, col, 2, 1)
    a[:, 4:8, :3] += 34
    save(f"motion_plastic_{c}", a)
    model(f"motion_pole_{c}", {"a": f"motion_plastic_{c}"}, [el(5.5, 0, 5.5, 10.5, 16, 10.5, "a")])
    w(R + f"blockstates/motion_pole_{c}.json", {"variants": {f"facing={f}": turn(f"motion_pole_{c}", f) for f in ROT}})
    item(f"motion_pole_{c}", f"{c.title()} Padded Pole")
    s = el(0, 6.5, -3.3137, 16, 8, 19.3137, "a", rot=([8, 8, 8], "x", 45))
    s["faces"]["up"]["uv"] = [0, 0, 16, 16]
    rails = [el(x, 7, -3.3137, x + 1.6, 13, 19.3137, "a", rot=([8, 8, 8], "x", 45)) for x in (0, 14.4)]
    for side, rr in (("none", []), ("left", rails[:1]), ("right", rails[1:]), ("both", rails)):
        model(f"motion_slide_{c}_{side}", {"a": f"motion_plastic_{c}"}, [s] + rr)
    w(R + f"blockstates/motion_slide_{c}.json", {"variants": {f"edge={e},facing={f}": turn(f"motion_slide_{c}_{e}", f) for f in ROT for e in ("none", "left", "right", "both")}})
    item(f"motion_slide_{c}", f"{c.title()} Slide", B + f"motion_slide_{c}_both")
a = np.zeros((P, P, 4))
for k in range(0, P, 8):
    a[k, :] = (40, 44, 52, 255)
    a[:, k] = (40, 44, 52, 255)
save("motion_net", a)
decor("motion_net", "Play Net", {"a": "motion_net"}, [el(0, 0, 7.8, 16, 16, 8.2, "a", skip=("up", "down", "east", "west"))])
r = rng("motion_balls")
a = blank()
a[..., :3] = (120, 40, 40)
cols = [(214, 48, 44), (246, 202, 50), (48, 96, 196), (66, 166, 86), (240, 132, 44), (232, 228, 218)]
for i in range(6):
    for j in range(6):
        cx, cy = i * 5.33 + r.uniform(0, 2) + (j % 2) * 2.6, j * 5.33 + r.uniform(0, 2)
        c = np.array(cols[r.integers(0, 6)], float)
        for oy in (-P, 0, P):
            for ox in (-P, 0, P):
                d = np.hypot(xx - cx - ox, yy - cy - oy)
                m = d < 3.6
                a[m, :3] = c * (1.05 - d[m][:, None] * .1)
                a[np.hypot(xx - cx - ox + 1, yy - cy - oy + 1) < .9, :3] = np.minimum(255, c + 90)
m = paint("l94_mirror", (176, 196, 206), 3, 1)                       # a sheet of silvered plastic: pale, brighter up one side, two soft streaks
m[:, :, :3] += ((16 - xx) * .9 + (16 - yy) * .9)[:, :, None]
for o in (18, 27, 44):
    m[np.abs(xx + yy - o) < 1.6, :3] += 22
m[0, :, :3] = m[:, 0, :3] = (120, 134, 144)
save("l94_mirror", m)
save("l94_ball_pit", a)                                             # (the same block as before, drawn afresh)
for n, t, c0, c1 in (("motion_check_blue", "Blue Checker Floor", (44, 82, 150), (232, 226, 210)), ("motion_check_black", "Black Checker Floor", (34, 34, 38), (240, 184, 62))):
    a = paint(n, c0, 4, 2)
    q = ((yy // 16 + xx // 16) % 2 == 0)
    a[q, :3] = paint(n + "2", c1, 4, 2)[q, :3]
    save(n, a)
    cube(n, t)
a = paint("motion_carpet", (176, 38, 40), 6, 5, 2)
a[:, 2:4, :3] = a[:, 28:30, :3] = (226, 182, 84)
save("motion_carpet", a)
model("motion_carpet", {"a": "motion_carpet"}, [el(0, 0, 0, 16, 1, 16, "a")])
w(R + "blockstates/motion_carpet.json", {"variants": {f"facing={f}": turn("motion_carpet", f) for f in ROT}})
item("motion_carpet", "Castle Carpet")

# ---- the ridge where two slopes meet, stairs and slabs
for c, title in (("brown", "Brown"), ("red", "Dark Red"), ("slate", "Slate")):
    n = f"motion_ridge_{c}"
    a, b = el(0, 6, 8 - 11.3137, 16, 8, 8, "a", rot=([8, 8, 8], "x", -45)), el(0, 6, 8, 16, 8, 19.3137, "a", rot=([8, 8, 8], "x", 45))
    for e in (a, b):                                                   # each half climbs from the block's edge to its middle
        e["from"][1], e["to"][1] = 6, 8
    for i, s in enumerate(SIDING): model(n + (f"_{i}" if i else ""), {"a": f"motion_roof_{c}", "t": f"motion_siding_{s}"}, [a, b] + [el(0, q, q + 3, 16, q + 1, 13 - q, "t", cull=True) for q in range(5)])
    w(R + f"blockstates/{n}.json", {"variants": {f"boards={i},facing={f}": turn(n + (f"_{i}" if i else ""), f) for f in ROT for i in range(6)}})
    item(n, f"{title} Roof Ridge")


def stairs(name, title, tex):
    for kind, parent in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
        w(R + f"models/block/{name}{kind}.json", {"parent": f"minecraft:block/{parent}", "textures": {"bottom": B + tex, "top": B + tex, "side": B + tex}})
    v = {}
    for facing, y in {"east": 0, "south": 90, "west": 180, "north": 270}.items():
        for half in ("bottom", "top"):
            for shape, k, ex in (("straight", "", 0), ("inner_left", "_inner", -90), ("inner_right", "_inner", 0), ("outer_left", "_outer", -90), ("outer_right", "_outer", 0)):
                yy = (y + ex + (90 if half == "top" and shape != "straight" else 0)) % 360
                for wl in ("false", "true"):
                    v[f"facing={facing},half={half},shape={shape},waterlogged={wl}"] = {"model": B + name + k} | ({"y": yy} if yy else {}) | (
                        {"x": 180} if half == "top" else {}) | ({"uvlock": True} if yy or half == "top" else {})
    w(R + f"blockstates/{name}.json", {"variants": v})
    item(name, title)


def slab_(name, title, tex):
    for kind, parent in (("", "slab"), ("_top", "slab_top")):
        w(R + f"models/block/{name}{kind}.json", {"parent": f"minecraft:block/{parent}", "textures": {"bottom": B + tex, "top": B + tex, "side": B + tex}})
    v = {}
    for wl in ("false", "true"):
        v |= {f"type=bottom,waterlogged={wl}": {"model": B + name}, f"type=top,waterlogged={wl}": {"model": B + name + "_top"}, f"type=double,waterlogged={wl}": {"model": B + tex}}
    w(R + f"blockstates/{name}.json", {"variants": v})
    item(name, title)


stairs("motion_stairs", "House Stairs", "motion_floor")
stairs("motion_castle_stairs", "Castle Stairs", "motion_castle_dark")
slab_("motion_castle_slab", "Castle Slab", "motion_castle_dark")
slab_("motion_stone_slab", "Fountain Slab", "l94_fountain_stone")
slab_("motion_floor_slab", "Board Slab", "motion_floor")
json.dump(lang, open(LANG, "w"), indent=1, ensure_ascii=False)
print("motion remodel assets written")
