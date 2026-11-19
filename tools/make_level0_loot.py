#!/usr/bin/env python3
"""Level 0's loot and its basement (all original pixel art): the cardboard supply box (closed and
opened), Almond Water, crackers, and the basement's concrete floor, walls (plain and
water-stained), ceiling and puddles. Writes textures, models, blockstates, item definitions,
lang entries and the immune tags.

    python3 tools/make_level0_loot.py
"""
import json
import os

import numpy as np
from PIL import Image

R = "src/main/resources/assets/backrooms/"
B = R + "textures/block/"
I = R + "textures/item/"
rng = np.random.default_rng(4471)


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as fh:
        json.dump(obj, fh, indent=1)


def save(px, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(np.clip(px, 0, 255).astype(np.uint8), "RGBA").save(path)


def grain(n, base, amount):
    a = np.ones((n, n, 4)) * np.array(list(base) + [255], float)
    a[..., :3] *= (1 + (rng.random((n, n)) - 0.5) * amount)[..., None]
    return a


def blur(m, k=1):
    out = m.copy()
    for _ in range(k):
        out = (out + np.roll(out, 1, 0) + np.roll(out, -1, 0) + np.roll(out, 1, 1) + np.roll(out, -1, 1)) / 5
    return out


# ------------------------------------------------------------------ the supply box
def cardboard(n=16):
    a = grain(n, (176, 134, 84), 0.12)
    for y in range(0, n, 2):                          # corrugation, faintly
        a[y, :, :3] *= 0.96
    return a


side = cardboard()
side[0, :, :3] *= 0.75; side[-1, :, :3] *= 0.75; side[:, 0, :3] *= 0.8; side[:, -1, :3] *= 0.8
side[1:5, 3:13] = (208, 196, 160, 255)               # a label, no words: just ruled lines
for y in (2, 3):
    side[y, 4:12 - y % 2 * 3, :3] = (110, 104, 96)
side[7:10, 2:5, :3] = (60, 60, 64)                    # a stencilled arrow, "this way up"
side[6, 3, :3] = (60, 60, 64)
save(side, B + "supply_box_side.png")

top = cardboard()
top[7:9, :, :3] = top[7:9, :, :3] * 0.55 + np.array([200, 190, 150]) * 0.45    # packing tape across the flaps
top[:, 0, :3] *= 0.8; top[:, -1, :3] *= 0.8; top[0, :, :3] *= 0.8; top[-1, :, :3] *= 0.8
top[6, :, :3] *= 0.8
save(top, B + "supply_box_top.png")

inside = cardboard()
inside[..., :3] *= 0.55
save(inside, B + "supply_box_inside.png")

flap = cardboard()
flap[:, :, :3] *= 0.92
flap[7:9, :, :3] = flap[7:9, :, :3] * 0.6 + np.array([200, 190, 150]) * 0.4    # torn tape
flap[7:9, ::3, 3] = 0
save(flap, B + "supply_box_flap.png")


def face(tex, uv=None):
    f = {"texture": tex}
    if uv:
        f["uv"] = uv
    return f


def cube(fr, to, faces, rot=None):
    e = {"from": fr, "to": to, "faces": faces}
    if rot:
        e["rotation"] = rot
    return e


TEX = {"s": "backrooms:block/supply_box_side", "t": "backrooms:block/supply_box_top", "i": "backrooms:block/supply_box_inside",
       "f": "backrooms:block/supply_box_flap", "particle": "backrooms:block/supply_box_side"}
closed = [cube([1, 0, 1], [15, 12, 15], {d: face("#s", [1, 4, 15, 16]) for d in ("north", "south", "east", "west")}
               | {"up": face("#t", [1, 1, 15, 15]), "down": face("#s", [1, 1, 15, 15])})]
# opened: four walls (thin), a dark inside, and the four flaps folded out
walls = [
    cube([1, 0, 1], [15, 12, 2], {"north": face("#s", [1, 4, 15, 16]), "south": face("#i"), "up": face("#s", [1, 0, 15, 1]), "east": face("#s"), "west": face("#s")}),
    cube([1, 0, 14], [15, 12, 15], {"south": face("#s", [1, 4, 15, 16]), "north": face("#i"), "up": face("#s", [1, 0, 15, 1]), "east": face("#s"), "west": face("#s")}),
    cube([1, 0, 2], [2, 12, 14], {"west": face("#s", [2, 4, 14, 16]), "east": face("#i"), "up": face("#s", [0, 2, 1, 14])}),
    cube([14, 0, 2], [15, 12, 14], {"east": face("#s", [2, 4, 14, 16]), "west": face("#i"), "up": face("#s", [0, 2, 1, 14])}),
    cube([2, 0, 2], [14, 3, 14], {"up": face("#i"), "down": face("#s")}),
]
flaps = [
    cube([1, 12, -4], [15, 12.5, 1], {"up": face("#f", [1, 0, 15, 5]), "down": face("#f", [1, 0, 15, 5]), "north": face("#f")},
         {"angle": -22.5, "axis": "x", "origin": [8, 12, 1]}),
    cube([1, 12, 15], [15, 12.5, 20], {"up": face("#f", [1, 11, 15, 16]), "down": face("#f", [1, 11, 15, 16]), "south": face("#f")},
         {"angle": 22.5, "axis": "x", "origin": [8, 12, 15]}),
    cube([-4, 12, 1], [1, 12.5, 15], {"up": face("#f", [0, 1, 5, 15]), "down": face("#f", [0, 1, 5, 15]), "west": face("#f")},
         {"angle": 22.5, "axis": "z", "origin": [1, 12, 8]}),
    cube([15, 12, 1], [20, 12.5, 15], {"up": face("#f", [11, 1, 16, 15]), "down": face("#f", [11, 1, 16, 15]), "east": face("#f")},
         {"angle": -22.5, "axis": "z", "origin": [15, 12, 8]}),
]
w(R + "models/block/supply_box.json", {"parent": "minecraft:block/block", "textures": TEX, "elements": closed})
w(R + "models/block/supply_box_open.json", {"parent": "minecraft:block/block", "textures": TEX, "elements": walls + flaps})
ROT = {"north": 0, "east": 90, "south": 180, "west": 270}
variants = {}
for d, y in ROT.items():
    for o in ("false", "true"):
        v = {"model": "backrooms:block/supply_box" + ("_open" if o == "true" else "")}
        if y:
            v["y"] = y
        variants[f"facing={d},open={o}"] = v
w(R + "blockstates/supply_box.json", {"variants": variants})
w(R + "items/supply_box.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/supply_box"}})


# ------------------------------------------------------------------ Almond Water and crackers
def almond_water():
    a = np.zeros((16, 16, 4))
    glass = (190, 215, 225, 120)
    # bottle: neck at the top, body below
    for y in range(16):
        for x in range(16):
            if 2 <= y <= 3 and 6 <= x <= 9:
                a[y, x] = (150, 120, 90, 255)            # a cork
            elif 4 <= y <= 5 and 6 <= x <= 9:
                a[y, x] = glass
            elif 6 <= y <= 14 and 4 <= x <= 11 and not ((y == 6 or y == 14) and x in (4, 11)):
                a[y, x] = glass
    # the water: milky, off-white with a hint of almond
    for y in range(8, 14):
        for x in range(5, 11):
            a[y, x] = (238, 230, 212, 255) if (x + y) % 5 else (226, 214, 190, 255)
    a[8, 5:11] = (250, 246, 236, 255)                 # the surface
    a[7:13, 5] = (255, 255, 255, 200)                 # a glint
    # a label band, blank but for a little almond shape
    a[10:13, 4:12] = (200, 168, 112, 255)
    a[11, 7:9] = (120, 82, 46, 255)
    a[10, 8] = (120, 82, 46, 255)
    # outline
    m = a[..., 3] > 0
    edge = m & ~(np.roll(m, 1, 0) & np.roll(m, -1, 0) & np.roll(m, 1, 1) & np.roll(m, -1, 1))
    a[edge] = (60, 70, 76, 255)
    return a


def crackers():
    a = np.zeros((16, 16, 4))
    # a little stack of square crackers, slightly offset
    for i, (ox, oy) in enumerate(((2, 7), (4, 4), (6, 1))):
        c = grain(9, (214, 170, 96), 0.12)
        c[0, :, :3] *= 0.8; c[-1, :, :3] *= 0.7; c[:, 0, :3] *= 0.8; c[:, -1, :3] *= 0.7
        for y in (2, 4, 6):
            for x in (2, 4, 6):
                c[y, x, :3] = (150, 106, 50)       # docking holes
        a[oy:oy + 9, ox:ox + 9] = c
    return a


save(almond_water(), I + "almond_water.png")
save(crackers(), I + "crackers.png")
for item in ("almond_water", "crackers"):
    w(R + f"models/item/{item}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"backrooms:item/{item}"}})
    w(R + f"items/{item}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{item}"}})


# ------------------------------------------------------------------ the basement
def concrete(n, base, amount, pores=0.03):
    a = grain(n, base, amount)
    blot = blur(rng.random((n, n)), 3)
    a[..., :3] *= (0.9 + (blot - blot.mean()) * 1.4)[..., None]
    m = rng.random((n, n)) < pores
    a[m, :3] *= 0.72
    return a


floor = concrete(16, (118, 116, 110), 0.1)
for i in range(2):                                     # a hairline crack
    x, y = rng.integers(0, 16, 2)
    for _ in range(9):
        floor[y % 16, x % 16, :3] *= 0.7
        x += rng.integers(0, 2); y += rng.integers(-1, 2)
# (basement_floor.png is drawn by tools/make_basement_grime.py: grimy Level 0)

wall = concrete(16, (150, 148, 140), 0.08)
for y in (0, 8):                                       # block courses
    wall[y, :, :3] *= 0.84
for y, x0 in ((0, 0), (8, 8)):
    wall[y:y + 8, x0 % 16, :3] *= 0.84
# (basement_wall.png is drawn by tools/make_basement_grime.py: grimy Level 0)

stained = wall.copy()
drip = blur((rng.random((16, 16)) < 0.18).astype(float), 1)
tide = np.clip(np.linspace(1.0, 0.0, 16)[:, None] + drip * 0.6 - 0.2, 0, 1)
tide = np.clip(tide[::-1] + 0.0, 0, 1)                # darkest at the bottom, running up in streaks
for x in range(16):
    run = rng.integers(3, 14)
    tide[16 - run:, x] = np.maximum(tide[16 - run:, x], 0.55)
stain = np.array([92, 82, 56])
stained[..., :3] = stained[..., :3] * (1 - tide[..., None] * 0.85) + stain * tide[..., None] * 0.85
stained[15, :, :3] *= 0.8
# (basement_wall_stained.png is drawn by tools/make_basement_grime.py: grimy Level 0)

ceil = concrete(16, (104, 102, 98), 0.08)
ceil[:, 7, :3] *= 0.82                                 # a form-board seam
# (basement_ceiling.png is drawn by tools/make_basement_grime.py: grimy Level 0)

puddle = np.zeros((16, 16, 4))
shape = blur(rng.random((16, 16)), 3)
yy, xx = np.mgrid[0:16, 0:16]
blob = shape + (1 - np.hypot(xx - 7.5, yy - 7.5) / 9) * 0.6
m = blob > np.quantile(blob, 0.45)
puddle[m] = (70, 84, 90, 140)
puddle[m & (rng.random((16, 16)) < 0.08)] = (190, 200, 205, 170)      # glints
# (the puddle is drawn by tools/make_basement_grime.py) save(puddle, B + "basement_puddle.png")

for name in ("basement_floor", "basement_wall", "basement_wall_stained", "basement_ceiling"):
    w(R + f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{name}"}})
    w(R + f"blockstates/{name}.json", {"variants": {"": {"model": f"backrooms:block/{name}"}}})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/{name}"}})
w(R + "models/block/basement_puddle.json", {"parent": "minecraft:block/block", "ambientocclusion": False,
                                          "textures": {"p": "backrooms:block/basement_puddle", "particle": "backrooms:block/basement_puddle"},
                                          "elements": [cube([0, 0, 0], [16, 0.25, 16], {"up": face("#p"), "down": face("#p")})]})
# (the puddle is drawn by tools/make_basement_grime.py) w(R + "blockstates/basement_puddle.json", {"variants": {"": {"model": "backrooms:block/basement_puddle"}}})
w(R + "models/item/basement_puddle.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "backrooms:block/basement_puddle"}})
w(R + "items/basement_puddle.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/basement_puddle"}})

# ------------------------------------------------------------------ names and tags
lang = json.load(open(R + "lang/en_us.json"))
lang.update({
    "block.backrooms.supply_box": "Supply Box",
    "item.backrooms.almond_water": "Almond Water",
    "item.backrooms.crackers": "Crackers",
    "block.backrooms.basement_floor": "Basement Floor",
    "block.backrooms.basement_wall": "Basement Wall",
    "block.backrooms.basement_wall_stained": "Water-Stained Basement Wall",
    "block.backrooms.basement_ceiling": "Basement Ceiling",
    "block.backrooms.basement_puddle": "Puddle",
})
open(R + "lang/en_us.json", "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
for t in ("wither_immune.json", "dragon_immune.json"):
    p = "src/main/resources/data/minecraft/tags/block/" + t
    dd = json.load(open(p))
    for n in ("basement_floor", "basement_wall", "basement_wall_stained", "basement_ceiling"):
        if "backrooms:" + n not in dd["values"]:
            dd["values"].append("backrooms:" + n)
    open(p, "w").write(json.dumps(dd, indent=1))
print("supply box, almond water, crackers, basement blocks written")
