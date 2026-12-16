#!/usr/bin/env python3
"""The placed bong block (all original): a glass bong standing on a surface, with its model, four facings and name.

    python3 tools/make_placed_bong.py
"""
import json
import os

import numpy as np
from PIL import Image

R = "src/main/resources/assets/backrooms/"
rng = np.random.default_rng(420)


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as fh:
        json.dump(obj, fh, indent=1)


tex = np.zeros((16, 16, 4), np.uint8)
for y in range(16):
    for x in range(16):
        shade = 0.85 + 0.15 * np.sin(x * 0.9) + rng.random() * 0.05
        tex[y, x] = (int(150 * shade), int(205 * shade), int(225 * shade), 235)
tex[10:16, :, :3] = (tex[10:16, :, :3] * 0.8).astype(np.uint8)       # the water in the base, a little darker
tex[0, :] = tex[15, :] = (90, 130, 150, 255)
Image.fromarray(tex, "RGBA").save(R + "textures/block/placed_bong.png")


def box(fr, to):
    return {"from": fr, "to": to, "faces": {f: {"texture": "#all"} for f in ("north", "south", "east", "west", "up", "down")}}


w(R + "models/block/placed_bong.json", {"parent": "minecraft:block/block", "textures": {"all": "backrooms:block/placed_bong", "particle": "backrooms:block/placed_bong"},
   "elements": [box([4, 0, 4], [12, 8, 12]), box([6, 8, 6], [10, 15, 10]), box([10, 5, 7], [14, 8, 9]), box([13, 4, 6.5], [15, 9, 9.5])]})
w(R + "blockstates/placed_bong.json", {"variants": {f"facing={d}": {"model": "backrooms:block/placed_bong", "y": y} for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
d = json.load(open(R + "lang/en_us.json"))
d["block.backrooms.placed_bong"] = "Bong"
json.dump(d, open(R + "lang/en_us.json", "w"), indent=1, ensure_ascii=False)
