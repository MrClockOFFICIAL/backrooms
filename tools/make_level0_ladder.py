#!/usr/bin/env python3
"""A metal ladder for Level 0's crawlspaces (the Level 0 update): 3D modelled, galvanised steel. Two round-looking rails (an
octagonal section made of a straight and a turned box), four round rungs per block, a quarter of a block apart, and flat standoff brackets that bolt the rails to the wall. Facing north: the wall is behind it (south side).

    PYTHONPATH=tools python3 tools/make_level0_ladder.py
"""
import json

from modelkit import R, ROT, Sheet, box, model, scaled_display, solid, w

D = "src/main/resources/data/"
S = Sheet("level0_ladder", grid=2, px=32)
steel = S.cell("steel", solid((150, 154, 158), 7, 0.15))
steel_hi = S.cell("steel_hi", solid((196, 200, 204), 5, 0.1))
steel_dark = S.cell("steel_dark", solid((92, 96, 100), 6, 0.2))
bolt = S.cell("bolt", solid((60, 62, 66), 5, 0.3))
S.save()


def tube(x0, x1, y0, y1, z0, z1, axis, tex=steel):
    """A round-ish bar: a straight box and one turned 45 degrees about its axis (an octagonal section)."""
    cx, cy, cz = (x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2
    return [box((x0, y0, z0), (x1, y1, z1), tex),
            box((x0, y0, z0), (x1, y1, z1), steel_hi, rot={"axis": axis, "angle": 45, "origin": [cx, cy, cz]})]


def ladder():
    els = []
    for x in (2.2, 12.2):                                           # the two rails, full height, standing 3 px off the wall
        els += tube(x, x + 1.6, -0.01, 16.01, 11.2, 12.8, "y")
    for i in range(4):                                              # rungs: round bars between the rails, one every 4 px (a quarter block)
        y = 1.2 + i * 4.0
        els += tube(3.8, 12.2, y, y + 1.6, 11.2, 12.8, "x")
    for y0 in (1.5, 11.5):                                          # standoff brackets: a flat tab back to the wall from each rail, with a bolt
        for x in (2.0, 12.0):
            els.append(box((x, y0, 12.8), (x + 2.0, y0 + 2.4, 16), steel_dark))
            els.append(box((x + 0.6, y0 + 0.8, 15.7), (x + 1.4, y0 + 1.6, 16.1), bolt))
    return els


m = model("level0_metal_ladder", S, ladder(), ambient=True)
variants = {f"facing={f}": {"model": m} | ({"y": y} if y else {}) for f, y in ROT.items()}
w(R + "blockstates/level0_metal_ladder.json", {"variants": variants})
w(R + "models/item/level0_metal_ladder.json", {"parent": m, "display": scaled_display(0.9)})
w(R + "items/level0_metal_ladder.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/level0_metal_ladder"}})
lang = json.load(open(R + "lang/en_us.json"))
lang["block.backrooms.level0_metal_ladder"] = "Metal Ladder"

# the clock town's brass one [BRIEF 31 Dec: "make a new brass ladder based on the metal one"]: the same rails and rungs in brass, with a turned
# collar where each rung goes in, and little cogs for brackets
S = Sheet("town_brass_ladder", grid=2, px=32)
steel = S.cell("brass", solid((186, 138, 58), 9, 0.2))
steel_hi = S.cell("brass_hi", solid((226, 182, 92), 7, 0.12))
steel_dark = S.cell("bronze", solid((126, 86, 42), 8, 0.25))
bolt = S.cell("rivet", solid((240, 206, 126), 5, 0.1))
S.save()


def brass():
    els = []
    for x in (2.2, 12.2): els += tube(x, x + 1.6, -0.01, 16.01, 11.2, 12.8, "y", steel)
    for i in range(4):
        y = 1.2 + i * 4.0
        els += tube(3.8, 12.2, y, y + 1.6, 11.2, 12.8, "x", steel)
        for x in (1.85, 11.85): els.append(box((x, y - 0.3, 10.85), (x + 2.3, y + 1.9, 13.15), steel_dark))
        for x in (3.95, 11.45): els.append(box((x, y - 0.12, 11.08), (x + 0.6, y + 1.72, 12.92), steel_hi))
    for y0 in (3.5, 11.5):
        for x in (3.0, 13.0):
            els.append(box((x - 0.45, y0 - 0.45, 12.8), (x + 0.45, y0 + 0.45, 15.2), steel_dark))
            for a in (0, 45): els.append(box((x - 1.5, y0 - 1.5, 15.2), (x + 1.5, y0 + 1.5, 16), steel, rot={"axis": "z", "angle": a, "origin": [x, y0, 15.6]} if a else None))
            els.append(box((x - 0.5, y0 - 0.5, 14.9), (x + 0.5, y0 + 0.5, 15.3), bolt))
    return els


m = model("town_brass_ladder", S, brass(), ambient=True)
w(R + "blockstates/town_brass_ladder.json", {"variants": {f"facing={f}": {"model": m} | ({"y": y} if y else {}) for f, y in ROT.items()}})
w(R + "models/item/town_brass_ladder.json", {"parent": m, "display": scaled_display(0.9)})
w(R + "items/town_brass_ladder.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/town_brass_ladder"}})
lang["block.backrooms.town_brass_ladder"] = "Brass Ladder"
w(R + "lang/en_us.json", lang)
w(D + "backrooms/loot_table/blocks/level0_metal_ladder.json", {"type": "minecraft:block", "pools": [
    {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "backrooms:level0_metal_ladder"}], "condition": {"type": "minecraft:survives_explosion"}}]})
w(D + "backrooms/recipe/level0_metal_ladder.json", {"type": "minecraft:crafting_shaped", "category": "building", "pattern": ["I I", "III", "I I"],
                                                    "key": {"I": "minecraft:iron_ingot"}, "result": {"id": "backrooms:level0_metal_ladder", "count": 3}})
tag = D + "minecraft/tags/block/climbable.json"
t = json.load(open(tag))
for n in ("backrooms:level0_metal_ladder", "backrooms:town_brass_ladder"):
    if n not in t["values"]: t["values"].append(n)
w(tag, t)
print("made the metal ladder and the brass one")
