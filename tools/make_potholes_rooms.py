#!/usr/bin/env python3
"""What's inside the hollow obelisks of the redone Potholes: worn stairs, dust, covers in the walls, a roof that rains, the lot in miniature, the
Folded Road Cone; the seven relics as solid models; and the dust storm's puffs and wall. Run after make_potholes_remodel.py and make_potholes_things.py.

    python3 tools/make_potholes_rooms.py
"""
import json
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, "tools")
from concretekit import P, X, Y, ground, rng, wrap
from make_potholes_remodel import blot, crack, item, surface
from modelkit import R, Sheet, box, model, rot, scaled_display, soft_noise, solid, w
import make_potholes_remodel as M

M.NAMES.clear()
FACING = {"north": 0, "east": 90, "south": 180, "west": 270}


def tread(k, r):
    """The inner stone, worn pale and smooth in the middle by a great many feet."""
    a = ground("obelisk_tread", (62, 60, 66), .16, .06)
    a *= (1 + .5 * np.clip(1 - np.hypot((X - 15.5) / 17, (Y - 15.5) / 17), 0, 1))[..., None]
    return blot(a, r, .3) if k else a


def dust(k, r):
    a = ground("potholes_dust", (150, 106, 62), .14, .09)
    return a * (.9 + .16 * np.sin(Y / P * 2 * np.pi * 3 + 1.6 * np.sin(X / P * 2 * np.pi)))[..., None]


def wet(k, r):
    a = ground("potholes_drizzle", (74, 72, 70), .2, .06)
    m = wrap(r, 5) > .56
    a[m] *= .62
    a[r.random((P, P)) > .985] = (150, 156, 158)
    return a


surface("potholes_obelisk_tread", "Worn Obelisk Tread", 3, tread)
surface("potholes_dust", "Obelisk Dust", 3, dust, turn=True)
surface("potholes_drizzle", "Raining Roof", 3, wet)
t = "backrooms:block/potholes_obelisk_tread"
for n, parent in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
    w(R + f"models/block/potholes_obelisk_stairs{n}.json", {"parent": f"minecraft:block/{parent}", "textures": {k: t for k in ("bottom", "top", "side")}})
var = {}
for f, y0 in {"east": 0, "south": 90, "west": 180, "north": 270}.items():
    for half in ("bottom", "top"):
        for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
            y = y0 - (90 if shape.endswith("left") else 0) + (90 if half == "top" and shape != "straight" else 0)
            v = {"model": "backrooms:block/potholes_obelisk_stairs" + ("" if shape == "straight" else "_" + shape.split("_")[0])}
            if half == "top": v["x"] = 180
            if y % 360: v["y"] = y % 360
            if len(v) > 1: v["uvlock"] = True
            var[f"facing={f},half={half},shape={shape}"] = v
w(R + "blockstates/potholes_obelisk_stairs.json", {"variants": var})
item("potholes_obelisk_stairs", "backrooms:block/potholes_obelisk_stairs", "Worn Obelisk Stairs")

# ------------------------------------------------------------------------------------------------ sheets

S = Sheet("potholes_rooms", grid=5, px=32)


def lit(tint, hot, wide=.3):
    def d(f, r, p):
        y, x = np.mgrid[0:p, 0:p]
        k = np.exp(-(((x - p / 2 + .5) / (p * wide)) ** 2 + ((y - p / 2 + .5) / (p * wide)) ** 2))[..., None]
        a = np.full((p, p, 4), 255.0)
        a[..., :3] = np.array(tint) * (1 - k) + np.array(hot) * k
        return a
    return d


def cover(f, r, p):
    return M.cover(f, r, p)


def tiny(f, r, p):
    a = np.full((p, p, 4), 255.0)
    a[..., :3] = np.array([54, 53, 54]) * (.8 + .4 * r.random((p, p)))[..., None]
    a[p // 2 - 1:p // 2 + 1, ::1, :3] = np.where((np.arange(p) // 3 % 2 == 0)[None, :, None], np.array([168, 136, 62]), a[p // 2 - 1:p // 2 + 1, :, :3])
    return a


def feather(f, r, p):
    y, x = np.mgrid[0:p, 0:p]
    a = np.full((p, p, 4), 255.0)
    a[..., :3] = np.array([196, 192, 204]) * (.72 + .3 * (((x + y) // 2) % 2))[..., None]
    a[(x + y) % 11 == 0, :3] *= .6
    return a


iron, dark = S.cell("iron", solid((66, 63, 62), 16, .2, ((84, 62, 50), .7))), S.cell("dark", solid((12, 11, 12), 5, 0))
warm = S.cell("warm", lit((58, 50, 44), (150, 92, 40), .34))
lid, road = S.cell("lid", cover), S.cell("road", tiny)
stone, pale = S.cell("stone", solid((46, 45, 52), 12, .3, ((62, 60, 70), .7))), S.cell("pale", solid((136, 133, 126), 10, .2))
glow, blue = S.cell("glow", lit((236, 128, 36), (255, 232, 160))), S.cell("blue", lit((66, 132, 178), (196, 240, 255), .4))
orange, white = S.cell("orange", solid((206, 98, 44), 9, .15, ((150, 74, 40), .85))), S.cell("white", solid((208, 202, 190), 9, .15))
sand, sand2 = S.cell("sand", solid((184, 126, 66), 22, .1)), S.cell("sand2", solid((150, 100, 54), 18, .1))
brass, cork = S.cell("brass", solid((168, 130, 62), 14, .3, ((110, 84, 48), .75))), S.cell("cork", solid((128, 92, 60), 20, .1))
shard, shard2 = S.cell("shard", lit((62, 58, 92), (156, 150, 214), .5)), S.cell("shard2", solid((44, 42, 62), 10, .2))
barb, quill = S.cell("barb", feather), S.cell("quill", solid((92, 86, 100), 10, .1))
water = S.cell("water", lit((92, 156, 170), (206, 244, 246), .5))


def pane(f, r, p):
    y, x = np.mgrid[0:p, 0:p]
    a = np.zeros((p, p, 4))
    e = np.minimum.reduce([x, y, p - 1 - x, p - 1 - y])
    a[e < 2] = [176, 196, 200, 255]
    a[(x > 6) & (x < 9) & (y > 4) & (y < 20)] = [222, 238, 240, 255]
    return a


gl = S.cell("pane", pane)
S.save()

# a cover in a wall: iron all round, its lid a little proud
m = model("potholes_wall_cover", S, [box([0, 0, .4], [16, 16, 16], iron), box([1.5, 1.5, 0], [14.5, 14.5, .4], {"north": lid, "up": iron, "down": iron, "east": iron, "west": iron})])
w(R + "blockstates/potholes_wall_cover.json", {"variants": {f"facing={d}": {"model": m} | ({"y": y} if y else {}) for d, y in FACING.items()} | {"facing=down": {"model": m, "x": 90}, "facing=up": {"model": m, "x": 270}}})
item("potholes_wall_cover", m, "Cover in a Wall")

# the lot, a pixel to a block
base = [box([0, 0, 0], [16, 3, 16], road)]


def pit(x, z, n, r=dark):
    return [box([x, 3, z], [x + n, 3.05, z + n - 1], r, faces=["up"]), box([x + 1, 3, z - 1], [x + n - 1, 3.06, z + n], r, faces=["up"])]


post = [box([11, 3, 4], [11.6, 10, 4.6], iron), box([11, 9.4, 2.4], [11.6, 10, 4.6], iron), box([10.7, 9, 1.6], [11.9, 9.5, 2.8], glow, light=15, shade=False)]
pool = [box([8.5, 3.02, 0], [14.5, 3.07, 5], warm, faces=["up"], light=6, shade=False)]
kinds = [base + pit(3, 9, 4) + pit(10, 3, 3), base + pit(3, 9, 5) + pool + post, base + pit(1, 2, 3) + [box([6, 3, 6], [10, 16, 10], pale)],
         base + [box([1, 3, 2], [15, 3.05, 14], dark, faces=["up"]), box([2, 3, 1], [14, 3.06, 15], dark, faces=["up"])],
         base + pit(1, 10, 3) + [box([5, 3, 5], [10, 25, 10], stone), box([6, 25, 6], [9, 27, 9], stone), box([7, 27, 7], [8, 28, 8], stone), box([7, 3, 4.95], [8.4, 5.6, 5], glow, faces=["north"], light=15, shade=False)]]
for k, e in enumerate(kinds): model(f"potholes_tiny_lot_{k}", S, e)
w(R + "blockstates/potholes_tiny_lot.json", {"variants": {f"facing={d},kind={k}": {"model": f"backrooms:block/potholes_tiny_lot_{k}"} | ({"y": y} if y else {}) for d, y in FACING.items() for k in range(5)}})
item("potholes_tiny_lot", "backrooms:block/potholes_tiny_lot_1", "The Lot in Miniature")
m = model("potholes_tiny_pillar", S, [box([6, 0, 6], [10, 16, 10], pale)])
w(R + "blockstates/potholes_tiny_pillar.json", {"variants": {"": {"model": m}}})
item("potholes_tiny_pillar", m, "Miniature Pillar")

# the cone that folds: rings that drop into one another
rings = [(5.4, 1.2, orange), (3.9, 4.6, orange), (3.1, 8, white), (2.4, 11, orange), (1.7, 13.4, white), (1, 15, orange)]
els, y = [], 0
for h, top, c in rings:
    els.append(box([8 - h, y, 8 - h], [8 + h, top, 8 + h], c))
    y = top
els.append(box([7.4, 15, 7.4], [8.6, 15.8, 8.6], glow, light=8, shade=False))
m = model("potholes_set_cone", S, els)
w(R + "blockstates/potholes_set_cone.json", {"variants": {"": {"model": m}}})
item("potholes_set_cone", m, "Folded Road Cone")

# ------------------------------------------------------------------------------------------------ the relics


def relic(name, label, els, scale=1.15):
    w(R + f"models/item/{name}.json", {"textures": {"t": S.ref, "particle": S.ref}, "elements": els, "display": scaled_display(scale)})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    M.NAMES["item.backrooms." + name] = label


O = [8, 8, 8]
relic("wayfinding_shard", "Wayfinding Shard", [box([6.6, 2, 6.8], [9.4, 11, 9.2], shard, rot("z", 22.5, O)), box([7.2, 11, 7.3], [8.8, 14, 8.7], shard, rot("z", 22.5, O)), box([7.6, 14, 7.6], [8.4, 15.4, 8.4], shard, rot("z", 22.5, O)),
      box([5.4, 3, 7], [7, 7.6, 8.6], shard2, rot("z", 22.5, O)), box([8.8, 3.6, 7.6], [10.4, 8.8, 9], shard2, rot("z", 22.5, O)), box([7.7, 5, 6.7], [8.3, 13, 6.8], blue, rot("z", 22.5, O), faces=["north"], light=12, shade=False)])
relic("humming_stone", "Humming Stone", [box([4, 4, 5], [12, 11, 11], stone), box([5, 3, 6], [11, 12, 10], stone), box([3.2, 5, 6], [12.8, 10, 10], stone), box([5.4, 5, 4.2], [10.6, 10, 11.8], stone),
      box([5.8, 7.2, 4.1], [10.2, 7.8, 4.2], blue, faces=["north"], light=13, shade=False), box([7.7, 5.4, 4.1], [8.3, 9.6, 4.2], blue, faces=["north"], light=13, shade=False), box([5.8, 7.2, 11.8], [10.2, 7.8, 11.9], blue, faces=["south"], light=13, shade=False)])
relic("stillwater_vial", "Stillwater Vial", [box([6, 2.6, 6], [10, 7.4, 10], water, light=7, shade=False), box([5.6, 2.2, 5.6], [10.4, 10, 10.4], gl), box([5.4, 1.6, 5.4], [10.6, 2.2, 10.6], pale), box([6.8, 10, 6.8], [9.2, 12.2, 9.2], gl),
      box([6.5, 12, 6.5], [9.5, 12.6, 9.5], pale), box([7, 12, 7], [9, 14.2, 9], cork)])
q = rot("z", -22.5, O)
relic("hollow_feather", "Hollow Feather", [box([7.7, 0, 7.8], [8.3, 15, 8.2], quill, q), *[box([8.3, 4 + i * 1.8, 7.9], [8.3 + w1, 5.7 + i * 1.8, 8.1], barb, q) for i, w1 in enumerate((1.6, 2.6, 3.1, 2.9, 2.2, 1.2))],
      *[box([7.7 - w1, 3.4 + i * 1.8, 7.9], [7.7, 5.1 + i * 1.8, 8.1], barb, q) for i, w1 in enumerate((1.2, 2, 2.5, 2.4, 1.9, 1))], box([7.6, .2, 7.7], [8.4, 1.4, 8.3], dark, q)])
relic("sodium_ember", "Sodium Ember", [box([5.6, 5.6, 5.6], [10.4, 10.4, 10.4], glow, light=15, shade=False), box([5, 6.6, 6.6], [11, 9.4, 9.4], glow, light=15, shade=False), box([6.6, 5, 6.6], [9.4, 11, 9.4], glow, light=15, shade=False),
      box([5.2, 5.2, 8.6], [7.2, 7.4, 10.8], dark), box([8.8, 8.8, 5.2], [10.8, 10.6, 7.4], dark), box([8.6, 5.2, 8.8], [10.8, 7, 10.6], dark)])
relic("storm_glass", "Storm Glass", [box([4, 1, 4], [12, 2.4, 12], brass), box([4, 13.6, 4], [12, 15, 12], brass), *[box([x, 2.4, z], [x + .9, 13.6, z + .9], brass) for x in (4.3, 10.8) for z in (4.3, 10.8)],
      box([5.2, 2.4, 5.2], [10.8, 13.6, 10.8], gl), box([5.5, 2.4, 5.5], [10.5, 4.4, 10.5], sand), box([5.5, 4.4, 5.5], [8.6, 6.2, 10.5], sand), box([5.5, 6.2, 5.5], [7, 8, 10.5], sand2), box([5.5, 8, 6.4], [6.2, 9.8, 9.4], sand2)])
relic("folded_road_cone", "Folded Road Cone", [box([2.6, 6, 2.6], [13.4, 7.2, 13.4], orange), box([4.1, 7.2, 4.1], [11.9, 8.4, 11.9], orange), box([4.9, 7.6, 4.9], [11.1, 9, 11.1], white), box([5.6, 8, 5.6], [10.4, 9.5, 10.4], orange),
      box([6.3, 8.6, 6.3], [9.7, 10, 9.7], white), box([7, 9, 7], [9, 10.6, 9], orange)])

# ------------------------------------------------------------------------------------------------ the storm

r = np.random.default_rng(77)
E = R + "textures/entity/"
n = 128
y, x = np.mgrid[0:n, 0:n]
d = np.hypot(x - n / 2 + .5, y - n / 2 + .5) / (n / 2)
f = soft_noise(r, n, 5) * .5 + soft_noise(r, n, 11) * .3 + soft_noise(r, n, 26) * .2
a = np.zeros((n, n, 4))
k = np.clip((1 - d) * 1.9 + (f - .5) * 1.5, 0, 1) * (d < .98)
a[..., :3] = np.array([118, 82, 46]) * (.5 + .62 * f + .35 * (1 - y / n))[..., None]
a[..., 3] = 255 * k ** 1.3
Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).save(E + "dust_puff.png")
old = np.asarray(Image.open(E + "dust_wall.png").convert("RGBA"), float).copy()
H, W = old.shape[:2]
f = sum(g * np.asarray(Image.fromarray((np.tile(r.random((c, c)), (2, 2)) * 255).astype(np.uint8)).resize((W * 2, H * 2), Image.BICUBIC), float)[H // 2:H // 2 + H, W // 2:W // 2 + W] / 255 for g, c in ((.5, 6), (.3, 14), (.2, 34)))
out = np.dstack([np.array([104, 72, 40]) * (.42 + 1.05 * f)[..., None], np.full((H, W), 255.0)])
Image.fromarray(np.clip(out, 0, 255).astype(np.uint8)).save(E + "dust_wall.png")

p = R + "lang/en_us.json"
lang = json.load(open(p))
lang.update(M.NAMES)
open(p, "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
for tag in ("wither_immune", "dragon_immune"):
    p = f"src/main/resources/data/minecraft/tags/block/{tag}.json"
    j = json.load(open(p))
    j["values"] += [v for v in (k.replace("block.backrooms.", "backrooms:") for k in M.NAMES if k.startswith("block.")) if v not in j["values"] and "dust" not in v and "set_cone" not in v]
    open(p, "w").write(json.dumps(j, indent=1))
print(len(M.NAMES), "names")
