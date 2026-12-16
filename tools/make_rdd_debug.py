#!/usr/bin/env python3
"""The three RDD debug blocks (creative only): a hazard-striped cube with the tier on it, in each tier's colour.

    python3 tools/make_rdd_debug.py
"""
import json
import os

from PIL import Image, ImageDraw

R = "src/main/resources/assets/backrooms/"
B = R + "textures/block/"
COLS = [(196, 120, 60), (150, 150, 158), (226, 232, 240)]
NAMES = ["Rudimentary", "Intermediate", "Advanced"]


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as fh:
        json.dump(obj, fh, indent=1)


d = json.load(open(R + "lang/en_us.json"))
for t in (1, 2, 3):
    img = Image.new("RGB", (16, 16), COLS[t - 1])
    px = img.load()
    for y in range(16):
        for x in range(16):
            if (x + y) % 8 < 4 and (y < 3 or y > 12):
                px[x, y] = (30, 30, 30)
            elif (x + y) % 8 < 4 and (x < 2 or x > 13):
                px[x, y] = (230, 190, 30)
    dr = ImageDraw.Draw(img)
    for i in range(t):                                   # the tier, in bars
        dr.rectangle([4 + i * 3, 5, 5 + i * 3, 10], fill=(20, 20, 20))
    img.save(B + f"rdd_debug_{t}.png")
    n = f"rdd_debug_{t}"
    w(R + f"models/block/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{n}"}})
    w(R + f"blockstates/{n}.json", {"variants": {"": {"model": f"backrooms:block/{n}"}}})
    w(R + f"items/{n}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/{n}"}})
    d[f"block.backrooms.{n}"] = f"RDD Debug Block ({NAMES[t - 1]}, Creative)"
json.dump(d, open(R + "lang/en_us.json", "w"), indent=1, ensure_ascii=False)
