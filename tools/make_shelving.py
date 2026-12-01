#!/usr/bin/env python3
"""Steel Shelving: an open grey steel shelving unit, two blocks wide and two tall (four parts,
like a door), after the classic industrial kind: slotted angle posts at each corner, six
shelves with a lip along the front, X bracing on both ends and across the back. Three loads:
empty, half full, and crammed with her hoard (made of the hoard textures).

Writes textures/block/fisher_mill_steel_shelf.png and fisher_mill_steel_post.png, the models (part 0-3 x
load 0-2), the blockstate fisher_mill_steel_shelving.json, its item and its name.

    python3 tools/make_shelving.py
"""
import json
import math

import numpy as np
from PIL import Image

R = "src/main/resources/assets/backrooms/"
rng = np.random.default_rng(2626)


def w(path, obj):
    with open(path, "w") as fh:
        fh.write(json.dumps(obj, indent=1) + "\n")


# ---- textures: painted grey steel; the posts slotted
n = 32
steel = np.ones((n, n, 3)) * np.array([156, 160, 163]) * (1 + rng.normal(0, 0.025, (n, n)))[..., None]
steel *= np.linspace(1.06, 0.94, n)[:, None, None]                    # a soft sheen
for _ in range(10):                                                    # scuffs
    x, y = rng.integers(0, n, 2)
    steel[y, x:x + rng.integers(2, 6)] *= 0.85
holes = steel.copy()
for y in range(2, n, 4):                                               # perforations along the shelf edges
    for x in (3, n - 4):
        holes[y:y + 1, x:x + 1] = (70, 72, 74)
Image.fromarray(np.clip(holes, 0, 255).astype(np.uint8)).save(R + "textures/block/fisher_mill_steel_shelf.png")
post = steel.copy()
for y in range(1, n, 4):                                               # the slots up an angle post
    post[y:y + 2, 12:20] = (60, 62, 64)
    post[y, 12:20] = (110, 112, 115)
Image.fromarray(np.clip(post, 0, 255).astype(np.uint8)).save(R + "textures/block/fisher_mill_steel_post.png")


def box(fr, to, tex, rot=None):
    e = {"from": fr, "to": to, "faces": {f: {"texture": tex} for f in ("north", "south", "east", "west", "up", "down")}}
    if rot:
        e["rotation"] = rot
    return e


def brace_side(x):
    """An X across one end (in the y-z plane, at x), filling the block's height."""
    ln = 18.4
    out = []
    for ang in (45, -45):
        out.append(box([x, 8 - ln / 2, 8.2], [x + 0.6, 8 + ln / 2, 8.8], "#s",
                       {"origin": [x + 0.3, 8, 8.5], "axis": "x", "angle": ang}))
    return out


def brace_back(y0):
    """An X across the back (in the x-y plane), centred at height y0."""
    ln = 21
    return [box([8 - ln / 2, y0 - 0.3, 14.6], [8 + ln / 2, y0 + 0.3, 15.2], "#s",
                {"origin": [8, y0, 14.9], "axis": "z", "angle": ang}) for ang in (45, -45)]


HOARD = ["hoard_doll", "hoard_fabric", "hoard_fabric2", "hoard_glass", "hoard_leather", "hoard_toy", "hoard_toy2", "fisher_mill_crate", "fisher_mill_sack"]


def load_on(shelf_y, amount, seed):
    """Things on one shelf: little boxes, bundles, jars, made of the hoard textures."""
    r = np.random.default_rng(seed)
    out = []
    x = 0.5
    while x < 15:
        wdt = r.uniform(1.5, 4.5)
        if r.random() < amount and x + wdt < 15.6:
            h = r.uniform(1.5, 4.5)
            d0 = r.uniform(3, 6)
            d1 = r.uniform(10, 14)
            out.append(box([round(x, 2), shelf_y + 1, round(d0, 2)], [round(x + wdt, 2), round(shelf_y + 1 + h, 2), round(d1, 2)],
                           "#h%d" % int(r.integers(0, 5))))
        x += wdt + r.uniform(0.2, 1.5)
    return out


# the parts, facing north (the unit's back against the wall to the south). Part 0 is the bottom block on your
# left as you face it (east), 1 bottom right (west), 2 top left, 3 top right. Shelves at unit heights 1, 7, 13, 19, 25, 30.5.
SHELVES = {0: [1, 7, 13], 1: [3, 9, 14.5]}                           # per half (bottom, top), in the block
variants = {}
for part in range(4):
    top, west = part >= 2, part % 2 == 1
    for load in range(3):
        els = []
        px = 0 if west else 14.5                                       # the outer posts
        for z in (2, 13.5):
            els.append(box([px, 0, z], [px + 1.5, 16, z + 1.5], "#p"))
        for sy in SHELVES[1 if top else 0]:
            els.append(box([0, sy, 2], [16, sy + 1, 15], "#s"))          # the shelf
            els.append(box([0, sy + 1, 2], [16, sy + 1.6, 2.5], "#s"))   # its front lip
            if load:
                els += load_on(sy, 0.45 if load == 1 else 0.9, part * 100 + load * 10 + int(sy))
        els += brace_side(0.2 if west else 15.2)
        if top:
            els += brace_back(4)
        m = {"parent": "minecraft:block/block", "textures": {"s": "backrooms:block/fisher_mill_steel_shelf", "p": "backrooms:block/fisher_mill_steel_post",
                                                             "particle": "backrooms:block/fisher_mill_steel_shelf"},
             "elements": els}
        for k in range(5):
            m["textures"]["h%d" % k] = "backrooms:block/" + HOARD[(part + load * 3 + k * 2) % len(HOARD)]
        w(R + f"models/block/fisher_mill_steel_shelving_{part}_{load}.json", m)
        for f, y in {"north": 0, "east": 90, "south": 180, "west": 270}.items():
            variants[f"facing={f},load={load},part={part}"] = dict({"model": f"backrooms:block/fisher_mill_steel_shelving_{part}_{load}"}, **({"y": y} if y else {}))
w(R + "blockstates/fisher_mill_steel_shelving.json", {"variants": variants})
w(R + "items/fisher_mill_steel_shelving.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/fisher_mill_steel_shelving_0_2"}})
lang = json.load(open(R + "lang/en_us.json"))
lang["block.backrooms.fisher_mill_steel_shelving"] = "Steel Shelving"
open(R + "lang/en_us.json", "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
for t in ("wither_immune.json", "dragon_immune.json"):
    p = "src/main/resources/data/minecraft/tags/block/" + t
    d = json.load(open(p))
    if "backrooms:fisher_mill_steel_shelving" not in d["values"]:
        d["values"].append("backrooms:fisher_mill_steel_shelving")
    open(p, "w").write(json.dumps(d, indent=1))
print("steel shelving written")
