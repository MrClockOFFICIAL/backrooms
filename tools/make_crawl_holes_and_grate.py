#!/usr/bin/env python3
"""The rusted sewer grate in the Fisher Mill's basement: picture, model, blockstate, name. (The crawl holes it used to draw too
are made by make_mill_doors.py now, in 3D; that one needs the baseboard textures.)

    python3 tools/make_crawl_holes_and_grate.py
"""
import json

import numpy as np
from PIL import Image

R = "src/main/resources/assets/backrooms/"
B = R + "textures/block/"
rng = np.random.default_rng(77)


def w(path, obj):
    with open(path, "w") as fh:
        json.dump(obj, fh, indent=1)


# the sewer grate: cast iron, rusted, a grid of slots onto blackness
G = 64
g = np.ones((G, G, 3)) * np.array([70, 62, 56], float)
g *= (0.85 + rng.random((G, G, 1)) * 0.3)
rust = np.asarray(Image.fromarray((rng.random((8, 8)) * 255).astype(np.uint8)).resize((G, G), Image.BICUBIC), float) / 255 > 0.55
g[rust] = g[rust] * 0.4 + np.array([128, 66, 30]) * 0.6
for k in range(6, G - 4, 8):                                           # the slots
    g[6:G - 6, k:k + 4] = (10, 9, 8)
g[:3, :] *= 0.6; g[-3:, :] *= 0.6; g[:, :3] *= 0.6; g[:, -3:] *= 0.6   # the frame
Image.fromarray(np.clip(g, 0, 255).astype(np.uint8)).save(B + "sewer_grate.png")
w(R + "models/block/sewer_grate.json", {"parent": "minecraft:block/block", "textures": {"g": "backrooms:block/sewer_grate", "particle": "backrooms:block/sewer_grate"},
                                        "elements": [{"from": [0, 0, 0], "to": [16, 1.5, 16], "faces": {d: {"texture": "#g"} for d in ("up", "down", "north", "south", "east", "west")}}]})
w(R + "blockstates/sewer_grate.json", {"variants": {"waterlogged=false": {"model": "backrooms:block/sewer_grate"}, "waterlogged=true": {"model": "backrooms:block/sewer_grate"}}})
w(R + "items/sewer_grate.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/sewer_grate"}})
lang = json.load(open(R + "lang/en_us.json"))
lang["block.backrooms.sewer_grate"] = "Sewer Grate"
open(R + "lang/en_us.json", "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
for t in ("wither_immune.json", "dragon_immune.json"):
    p = "src/main/resources/data/minecraft/tags/block/" + t
    dd = json.load(open(p))
    if "backrooms:sewer_grate" not in dd["values"]:
        dd["values"].append("backrooms:sewer_grate")
    open(p, "w").write(json.dumps(dd, indent=1))
print("the sewer grate, written")
