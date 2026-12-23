#!/usr/bin/env python3
"""Three more Level 0 floors for the Level 0 update's finishes, each a full block and a slab (the half steps of
the split levels): a wood plank floor (Manor), a mustard carpet (Waiting rooms) and a pale carpet
(Pale halls). Writes textures, models, blockstates, items, names and the slab tags.

    PYTHONPATH=tools python3 tools/make_level0_floors.py
"""
import json
import os

import numpy as np
from PIL import Image

import make_carpet
from make_texture import periodic_noise

R = "src/main/resources/assets/backrooms/"
T = R + "textures/block/"
N = 512
NAMES = {"level0_floor_wood": "Wood Plank Floor", "level0_carpet_mustard": "Mustard Carpet", "level0_carpet_pale": "Pale Carpet", "level0_carpet_store": "Store Carpet"}


def carpet(base, warm, stain, seed, name):
    make_carpet.BASE, make_carpet.WARM, make_carpet.STAIN = (np.array(c, float) for c in (base, warm, stain))
    make_carpet.build(N, seed).save(T + name + ".png", optimize=True)


def wood():
    rng = np.random.default_rng(6061)
    img = np.zeros((N, N, 3))
    plank = 64
    for i in range(N // plank):                                       # eight boards across, each its own shade, with a grain
        shade = np.array([138, 98, 58]) * rng.uniform(0.82, 1.12)
        grain = periodic_noise(rng, (N, plank), 3.0)[..., None] * 0.07 + periodic_noise(rng, (N, plank), 14)[..., None] * 0.03
        img[:, i * plank:(i + 1) * plank] = shade * (1 + grain)
        img[:, i * plank:i * plank + 2] *= 0.55                       # the gap between boards
        for j in range(2):                                            # butt joints
            y = int(rng.integers(0, N))
            img[y:y + 2, i * plank:(i + 1) * plank] *= 0.6
    wear = 1 + 0.05 * periodic_noise(rng, (N, N), 60)[..., None]
    Image.fromarray(np.clip(img * wear, 0, 255).astype(np.uint8), "RGB").save(T + "level0_floor_wood.png", optimize=True)


def derived():
    lang = json.load(open(R + "lang/en_us.json"))
    for n, title in NAMES.items():
        json.dump({"variants": {"": {"model": "backrooms:block/" + n}}}, open(R + "blockstates/" + n + ".json", "w"), indent=2)
        json.dump({"variants": {"type=bottom": {"model": "backrooms:block/" + n + "_slab"}, "type=double": {"model": "backrooms:block/" + n},
                                "type=top": {"model": "backrooms:block/" + n + "_slab_top"}}}, open(R + "blockstates/" + n + "_slab.json", "w"), indent=2)
        json.dump({"parent": "minecraft:block/cube_all", "textures": {"all": "backrooms:block/" + n}}, open(R + "models/block/" + n + ".json", "w"), indent=2)
        for suf, par in (("_slab", "slab"), ("_slab_top", "slab_top")):
            json.dump({"parent": "minecraft:block/" + par, "textures": {k: "backrooms:block/" + n for k in ("bottom", "side", "top")}},
                      open(R + "models/block/" + n + suf + ".json", "w"), indent=2)
        for suf in ("", "_slab"):
            json.dump({"model": {"type": "minecraft:model", "model": "backrooms:block/" + n + suf}}, open(R + "items/" + n + suf + ".json", "w"), indent=2)
        lang["block.backrooms." + n] = "Backrooms Level 0 " + title
        lang["block.backrooms." + n + "_slab"] = "Backrooms Level 0 " + title + " Slab"
    open(R + "lang/en_us.json", "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
    for p, key in (("data/minecraft/tags/block/slabs.json", "backrooms:"), ("data/minecraft/tags/item/slabs.json", "backrooms:"),
                   ("data/minecraft/tags/block/wither_immune.json", "backrooms:"), ("data/minecraft/tags/block/dragon_immune.json", "backrooms:")):
        path = "src/main/resources/" + p
        d = json.load(open(path))
        for n in NAMES:
            for v in ((n + "_slab",) if "slabs" in p else (n, n + "_slab")):
                if key + v not in d["values"]: d["values"].append(key + v)
        open(path, "w").write(json.dumps(d, indent=1))


if __name__ == "__main__":
    wood()
    carpet((196, 170, 70), (206, 160, 60), (150, 120, 50), 2071, "level0_carpet_mustard")
    carpet((206, 198, 176), (212, 200, 170), (168, 158, 134), 2072, "level0_carpet_pale")
    carpet((104, 98, 116), (110, 100, 118), (76, 72, 88), 2073, "level0_carpet_store")      # 20 Dec: the abandoned store's purple-grey commercial carpet
    derived()
