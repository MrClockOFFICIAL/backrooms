#!/usr/bin/env python3
"""Black mould decals (block black_mould, four ages, each fainter): textures, models, blockstate, item.

    PYTHONPATH=tools python3 tools/make_bacteria_mould.py
"""
import json
import os

import numpy as np
from PIL import Image

A = "src/main/resources/assets/backrooms/"
rng = np.random.default_rng(2024)
N = 16


def blotch(seed):
    r = np.random.default_rng(seed)
    base = r.random((N, N))
    # a few soft blobs: blur by averaging shifted copies, tile-wrapped
    acc = np.zeros((N, N))
    for dy in (-2, -1, 0, 1, 2):
        for dx in (-2, -1, 0, 1, 2):
            acc += np.roll(np.roll(base, dy, 0), dx, 1)
    acc /= 25
    fine = r.random((N, N))
    return acc * 0.8 + fine * 0.2


field = blotch(11)
for age in range(4):
    # patches where the field is low (fainter and sparser with age), ragged edges
    mask = np.clip((0.465 - 0.03 * age - field) / 0.05, 0, 1)
    alpha = (mask * (235 - age * 55)).astype(np.uint8)
    tone = (10 + 14 * np.random.default_rng(5 + age).random((N, N)) * mask).astype(np.uint8)
    img = np.zeros((N, N, 4), np.uint8)
    img[..., 0] = tone
    img[..., 1] = np.minimum(255, tone + 4)
    img[..., 2] = np.maximum(0, tone - 3)
    img[..., 3] = alpha
    os.makedirs(A + "textures/block", exist_ok=True)
    Image.fromarray(img, "RGBA").save(A + f"textures/block/black_mould_{age}.png")
    model = {"parent": "minecraft:block/block", "textures": {"t": f"backrooms:block/black_mould_{age}", "particle": f"backrooms:block/black_mould_{age}"},
             "elements": [{"from": [0, 0.1, 0], "to": [16, 0.1, 16], "faces": {"up": {"texture": "#t"}}}]}
    json.dump(model, open(A + f"models/block/black_mould_{age}.json", "w"), indent=1)

variants = {}
for age in range(4):
    variants[f"age={age}"] = [{"model": f"backrooms:block/black_mould_{age}", "y": y} for y in (0, 90, 180, 270)]
json.dump({"variants": variants}, open(A + "blockstates/black_mould.json", "w"), indent=1)
json.dump({"model": {"type": "minecraft:model", "model": "backrooms:block/black_mould_0"}}, open(A + "items/black_mould.json", "w"), indent=1)

lang = json.load(open(A + "lang/en_us.json"))
lang["block.backrooms.black_mould"] = "Black Mould"
json.dump(lang, open(A + "lang/en_us.json", "w"), indent=1, ensure_ascii=False)
open(A + "lang/en_us.json", "a").write("\n")
print("black mould written")
