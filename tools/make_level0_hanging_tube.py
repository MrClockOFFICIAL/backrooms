#!/usr/bin/env python3
"""The hanging crooked tube light (the Level 0 update): a bare fluorescent tube on two chains, one chain
slipped so it hangs at a slant. A separate block that sits in the top air cell under the ceiling
tile (the user chose a separate hanging block, 11 Dec). Writes the texture, model, blockstate, item and name.

    PYTHONPATH=tools python3 tools/make_level0_hanging_tube.py
"""
import json

import numpy as np
from PIL import Image

R = "src/main/resources/assets/backrooms/"
NAME = "level0_hanging_tube"
rng = np.random.default_rng(7070)

# a 16x16 sheet: left third chain links, middle the tube (bright), right third the end caps / fixture
img = np.zeros((16, 16, 3), float)
img[:, :6] = (92, 94, 98)
img[::2, :6] *= 0.8
img[:, 6:12] = (250, 252, 240)
img[:, 12:] = (60, 60, 64)
img += rng.normal(0, 4, img.shape)
Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGB").save(R + f"textures/block/{NAME}.png")


def box(frm, to, u0, u1, rot=None):
    face = {"uv": [u0, 0, u1, 16], "texture": "#t"}
    e = {"from": frm, "to": to, "faces": {k: dict(face) for k in ("north", "south", "east", "west", "up", "down")}}
    if rot: e["rotation"] = rot
    return e


ANGLES = [0, 22.5, -22.5, 45, -45]                     # tilt 0..4 (a model element may only turn by these); 1 is the usual hang


def model(angle):
    rot = {"origin": [8, 12, 8], "axis": "z", "angle": angle}
    return {"parent": "minecraft:block/block", "textures": {"t": "backrooms:block/" + NAME, "particle": "backrooms:block/" + NAME},
            "elements": [
                box([1.5, 12, 7.5], [2.5, 16, 8.5], 0, 6),                                     # the left chain
                box([13.5, 14, 7.5], [14.5, 16, 8.5], 0, 6),                                   # the right chain, run out
                box([1, 11, 7], [15, 12.4, 9], 6, 12, rot),                                    # the tube
                box([0, 10.4, 6.5], [1.2, 13.4, 9.5], 12, 16, rot),                            # end caps
                box([14.8, 10.4, 6.5], [16, 13.4, 9.5], 12, 16, rot)]}


for i, ang in enumerate(ANGLES):
    json.dump(model(ang), open(R + f"models/block/{NAME}_t{i}.json", "w"), indent=2)
json.dump({"variants": {f"tilt={i}": {"model": f"backrooms:block/{NAME}_t{i}"} for i in range(len(ANGLES))}}, open(R + f"blockstates/{NAME}.json", "w"), indent=2)
json.dump({"model": {"type": "minecraft:model", "model": f"backrooms:block/{NAME}_t1"}}, open(R + f"items/{NAME}.json", "w"), indent=2)
lang = json.load(open(R + "lang/en_us.json"))
lang["block.backrooms." + NAME] = "Backrooms Level 0 Hanging Tube Light"
open(R + "lang/en_us.json", "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
for p in ("wither_immune.json", "dragon_immune.json"):
    path = "src/main/resources/data/minecraft/tags/block/" + p
    d = json.load(open(path))
    if "backrooms:" + NAME not in d["values"]: d["values"].append("backrooms:" + NAME)
    open(path, "w").write(json.dumps(d, indent=1))
