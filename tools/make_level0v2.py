#!/usr/bin/env python3
"""Beta 1.0 Level 0 pieces: the wooden cap on half-height partition walls, a roll-up garage door
(for the rare indoor streets) and a cluttered laboratory bench (research towards the RDD).

    python3 tools/make_level0v2.py
"""
import json
import sys

import numpy as np

sys.path.insert(0, "tools")
from modelkit import R, ROT, Sheet, box, model, scaled_display, solid, w

S = Sheet("level0_v2", grid=4, px=32)
oak = S.cell("oak", solid((168, 132, 84), 10, 0.2, felt=0.02))
oak_dark = S.cell("oak_dark", solid((128, 98, 60), 8, 0.2))


def door(f, rng, p):
    a = solid((214, 210, 196), 6, 0.1)(f, rng, p)
    y = np.arange(p)[:, None]
    a[(y % 4 == 0).repeat(p, 1), :3] = (150, 146, 136)
    return a


gdoor = S.cell("door", door)
steel = S.cell("steel", solid((120, 124, 128), 8, 0.15))
top = S.cell("benchtop", solid((40, 44, 46), 5, 0.1))


def papers(f, rng, p):
    a = solid((40, 44, 46), 5, 0.1)(f, rng, p)
    for _ in range(5):
        x, y = rng.integers(2, p - 12, 2)
        a[y:y + 10, x:x + 8, :3] = (226, 222, 204)
        for r in range(y + 2, y + 9, 2):
            a[r, x + 1:x + 7, :3] = (90, 90, 96)
    return a


ptop = S.cell("papers", papers)
glass = S.cell("glass", solid((150, 200, 190), 8, 0.2))
S.save()

cap = model("level0_partition_cap", S, [box((0, 0, 0), (16, 3, 16), oak), box((-0.2, 0, -0.2), (16.2, 0.6, 16.2), oak_dark)])
w(R + "blockstates/level0_partition_cap.json", {"variants": {f"facing={f}": {"model": cap} | ({"y": y} if y else {}) for f, y in ROT.items()}})
gd = model("level0_garage_door", S, [box((0, 0, 14), (16, 16, 16), {"north": gdoor, "south": gdoor, "east": steel, "west": steel, "up": steel, "down": steel})])
w(R + "blockstates/level0_garage_door.json", {"variants": {f"facing={f}": {"model": gd} | ({"y": y} if y else {}) for f, y in ROT.items()}})
bench = model("rdd_lab_bench", S, [
    box((0, 12, 0), (16, 14, 16), {"up": ptop, "down": steel, "north": steel, "south": steel, "east": steel, "west": steel}),
    box((1, 0, 1), (3, 12, 3), steel), box((13, 0, 1), (15, 12, 3), steel), box((1, 0, 13), (3, 12, 15), steel), box((13, 0, 13), (15, 12, 15), steel),
    box((2, 4, 2), (14, 5, 14), steel),
    box((10, 14, 3), (12, 17, 5), glass), box((4, 14, 10), (7, 15, 13), steel)])
w(R + "blockstates/rdd_lab_bench.json", {"variants": {f"facing={f}": {"model": bench} | ({"y": y} if y else {}) for f, y in ROT.items()}})
lang = json.load(open(R + "lang/en_us.json"))
for name, m, title, disp in [("level0_partition_cap", cap, "Partition Cap", 1.0), ("level0_garage_door", gd, "Garage Door", 1.0), ("rdd_lab_bench", bench, "Laboratory Bench", 1.0)]:
    w(R + f"models/item/{name}.json", {"parent": m, "display": scaled_display(disp)})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    lang[f"block.backrooms.{name}"] = title
w(R + "lang/en_us.json", lang)
print("level0 v2 done")
