#!/usr/bin/env python3
"""The Fisher Mill's rusted chests, the ward candle, and the things in the chests (all original pixel art).

    python3 tools/make_fisher_mill_items.py
"""
import json
import os

import numpy as np
from PIL import Image, ImageDraw

R = "src/main/resources/assets/backrooms/"
B = R + "textures/block/"
I = R + "textures/item/"
rng = np.random.default_rng(1950)


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as fh:
        json.dump(obj, fh, indent=1)


def rgba(px):
    return Image.fromarray(np.clip(px, 0, 255).astype(np.uint8), "RGBA")


def grain(n, base, amount, rust=0.0):
    a = np.ones((n, n, 4)) * np.array(list(base) + [255], float)
    a[..., :3] *= (1 + (rng.random((n, n)) - 0.5) * amount)[..., None]
    if rust:
        m = (rng.random((n, n)) < rust)
        a[m, :3] = a[m, :3] * 0.4 + np.array([130, 62, 28]) * 0.6
    return a


# ---- the chest: rusted green steel, riveted, with a latch
os.makedirs(B, exist_ok=True)
side = grain(32, (78, 92, 72), 0.18, rust=0.22)
side[0], side[-1], side[:, 0], side[:, -1] = (40, 44, 38, 255), (40, 44, 38, 255), (40, 44, 38, 255), (40, 44, 38, 255)
for x, y in ((3, 3), (28, 3), (3, 28), (28, 28), (16, 3), (16, 28)):
    side[y:y + 2, x:x + 2] = (150, 150, 140, 255)
side[15:17, 1:31] *= np.array([0.55, 0.55, 0.55, 1])                       # the lid seam
rgba(side).save(B + "fisher_mill_chest.png")
latch = grain(8, (160, 150, 120), 0.2, rust=0.3)
rgba(latch).save(B + "fisher_mill_chest_latch.png")
inside = grain(16, (34, 30, 26), 0.3)
rgba(inside).save(B + "fisher_mill_chest_inside.png")

T = {"s": "backrooms:block/fisher_mill_chest", "l": "backrooms:block/fisher_mill_chest_latch", "i": "backrooms:block/fisher_mill_chest_inside", "particle": "backrooms:block/fisher_mill_chest"}


def box(fr, to, tex, rot=None, faces=("north", "south", "east", "west", "up", "down")):
    e = {"from": fr, "to": to, "faces": {f: {"texture": tex} for f in faces}}
    if rot:
        e["rotation"] = rot
    return e


closed = [box([1, 0, 2], [15, 8, 14], "#s"), box([1, 8, 2], [15, 13, 14], "#s"), box([7, 6, 1.5], [9, 10, 2], "#l")]
opened = [box([1, 0, 2], [15, 8, 14], "#s"), box([2, 7.9, 3], [14, 8, 13], "#i", faces=("up",)),
          box([1, 8, 2], [15, 13, 14], "#s", rot={"origin": [8, 8, 14], "axis": "x", "angle": 45}),
          box([7, 6, 1.5], [9, 8, 2], "#l")]
w(R + "models/block/fisher_mill_rusted_chest.json", {"parent": "minecraft:block/block", "textures": T, "elements": closed})
w(R + "models/block/fisher_mill_rusted_chest_open.json", {"parent": "minecraft:block/block", "textures": T, "elements": opened})
rot = {"north": 0, "east": 90, "south": 180, "west": 270}
w(R + "blockstates/fisher_mill_rusted_chest.json", {"variants": {
    f"facing={f},open={o}": dict({"model": "backrooms:block/fisher_mill_rusted_chest" + ("_open" if o == "true" else "")}, **({"y": y} if y else {}))
    for f, y in rot.items() for o in ("false", "true")}})
w(R + "items/fisher_mill_rusted_chest.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/fisher_mill_rusted_chest"}})

# ---- the ward candle: yellowed wax in an iron dish, a carved mark
wax = grain(16, (226, 206, 150), 0.1)
for y in range(3, 14, 3):
    wax[y, 6:10] = (150, 120, 70, 255)                                      # scratched marks
wax[0:2] = (255, 230, 140, 255)
rgba(wax).save(B + "ward_candle_wax.png")
rgba(grain(16, (60, 56, 54), 0.25, rust=0.2)).save(B + "ward_candle_dish.png")
flame = np.zeros((16, 16, 4))
flame[4:12, 6:10] = (255, 200, 80, 255)
flame[6:10, 7:9] = (255, 250, 210, 255)
rgba(flame).save(B + "ward_candle_flame.png")
TC = {"w": "backrooms:block/ward_candle_wax", "d": "backrooms:block/ward_candle_dish", "f": "backrooms:block/ward_candle_flame", "particle": "backrooms:block/ward_candle_wax"}
cand = [box([4, 0, 4], [12, 1, 12], "#d"), box([3, 1, 7.5], [4, 3, 8.5], "#d"), box([6, 1, 6], [10, 9, 10], "#w"),
        box([7.75, 9, 7.75], [8.25, 10, 8.25], "#d"),
        {"from": [6.5, 9.5, 8], "to": [9.5, 12.5, 8], "faces": {"north": {"texture": "#f"}, "south": {"texture": "#f"}}, "shade_direction_override": "up"},
        {"from": [8, 9.5, 6.5], "to": [8, 12.5, 9.5], "faces": {"east": {"texture": "#f"}, "west": {"texture": "#f"}}, "shade_direction_override": "up"}]
w(R + "models/block/ward_candle.json", {"parent": "minecraft:block/block", "textures": TC, "elements": cand})
w(R + "blockstates/ward_candle.json", {"variants": {"": {"model": "backrooms:block/ward_candle"}}})
w(R + "items/ward_candle.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/ward_candle"}})
w("src/main/resources/data/backrooms/loot_table/blocks/ward_candle.json", {"type": "minecraft:block", "pools": [
    {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "backrooms:ward_candle"}], "condition": {"type": "minecraft:survives_explosion"}}]})

# ---- item icons (16x16)
os.makedirs(I, exist_ok=True)


def icon(name, draw):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    draw(ImageDraw.Draw(im))
    im.save(I + name + ".png")
    w(R + f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"backrooms:item/{name}"}})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})


def bread(d):
    d.ellipse([1, 5, 14, 12], fill=(150, 104, 52), outline=(84, 56, 26))
    d.line([(4, 6), (6, 9)], fill=(110, 74, 34)); d.line([(8, 6), (10, 9)], fill=(110, 74, 34))
    d.point([(3, 10), (11, 7), (12, 10)], fill=(92, 120, 70))                # a little mould


def peaches(d):
    d.rectangle([3, 3, 12, 14], fill=(150, 152, 150), outline=(70, 70, 72))
    d.rectangle([3, 6, 12, 11], fill=(232, 150, 60))
    d.ellipse([6, 7, 9, 10], fill=(250, 196, 110))
    d.line([(3, 3), (12, 3)], fill=(190, 190, 186)); d.point([(10, 12), (5, 4)], fill=(130, 64, 30))


def medicine(d):
    d.rectangle([6, 1, 9, 3], fill=(60, 50, 40))
    d.rectangle([5, 4, 10, 4], fill=(96, 60, 30))
    d.rectangle([4, 5, 11, 14], fill=(120, 70, 30), outline=(70, 40, 16))
    d.rectangle([5, 8, 10, 11], fill=(226, 218, 196))
    d.line([(6, 9), (9, 9)], fill=(150, 30, 30)); d.line([(6, 10), (8, 10)], fill=(90, 90, 90))


def respirator(d):
    d.ellipse([3, 5, 12, 13], fill=(170, 160, 136), outline=(80, 74, 64))
    d.ellipse([1, 8, 5, 12], fill=(70, 74, 70), outline=(30, 30, 30))
    d.ellipse([10, 8, 14, 12], fill=(70, 74, 70), outline=(30, 30, 30))
    d.line([(1, 4), (4, 6)], fill=(60, 50, 40)); d.line([(14, 4), (11, 6)], fill=(60, 50, 40))


for n, f in (("old_bread", bread), ("canned_peaches", peaches), ("old_medicine", medicine), ("respirator", respirator)):
    icon(n, f)

lang = json.load(open(R + "lang/en_us.json"))
lang.update({"block.backrooms.fisher_mill_rusted_chest": "Rusted Chest", "block.backrooms.ward_candle": "Ward Candle",
             "item.backrooms.old_bread": "Old Bread", "item.backrooms.canned_peaches": "Canned Peaches",
             "item.backrooms.old_medicine": "Old Medicine", "item.backrooms.respirator": "Dust Respirator"})
w(R + "lang/en_us.json", lang)
for t in ("wither_immune.json", "dragon_immune.json"):
    p = "src/main/resources/data/minecraft/tags/block/" + t
    d = json.load(open(p))
    if "backrooms:fisher_mill_rusted_chest" not in d["values"]:
        d["values"].append("backrooms:fisher_mill_rusted_chest")
    w(p, d)
print("chest, ward candle and 4 items written")
