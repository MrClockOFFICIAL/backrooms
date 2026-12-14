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
w(R + "lang/en_us.json", lang)
w(D + "backrooms/loot_table/blocks/level0_metal_ladder.json", {"type": "minecraft:block", "pools": [
    {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "backrooms:level0_metal_ladder"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
w(D + "backrooms/recipe/level0_metal_ladder.json", {"type": "minecraft:crafting_shaped", "category": "building", "pattern": ["I I", "III", "I I"],
                                                    "key": {"I": "minecraft:iron_ingot"}, "result": {"id": "backrooms:level0_metal_ladder", "count": 3}})
tag = D + "minecraft/tags/block/climbable.json"
t = json.load(open(tag))
if "backrooms:level0_metal_ladder" not in t["values"]:
    t["values"].append("backrooms:level0_metal_ladder")
w(tag, t)
print("made the metal ladder")
