#!/usr/bin/env python3
"""Two more ceilings for Level 0's open space (28 Dec): a tile with a brown water stain, in three shapes, and the ceiling half a block low (a slab of the tile).

    python3 tools/make_level0_ceilings.py
"""
import json, os
import numpy as np
from PIL import Image

A = "src/main/resources/assets/backrooms/"
D = "src/main/resources/data/minecraft/tags/"


def put(path, o):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(o, open(path, "w"), indent=2)


def noise(rng, n, step):
    g = rng.random((n // step + 1, n // step + 1)); im = Image.fromarray((g * 255).astype(np.uint8)).resize((n, n), Image.BICUBIC)
    return np.asarray(im, float) / 255


tile = np.asarray(Image.open(A + "textures/block/level0_ceiling_tile.png").convert("RGB"), float)
n = tile.shape[0]
y, x = np.mgrid[0:n, 0:n] / n
for i in range(3):
    rng = np.random.default_rng(880 + i)
    a = tile.copy()
    for k in range(1 + i % 2 + 1):
        cx, cy, r = rng.uniform(.3, .7), rng.uniform(.3, .7), rng.uniform(.13, .24)
        d = np.hypot(x - cx, (y - cy) * rng.uniform(.8, 1.25)) / r + .5 * (noise(rng, n, max(1, n // 6)) - .5) + .18 * (noise(rng, n, max(1, n // 16)) - .5)
        inside, ring = np.clip((1 - d) * 5, 0, 1), np.exp(-((d - 1) / .07) ** 2)
        m = (.26 * inside + .55 * ring)[..., None]                 # pale brown in the middle, the tide line darkest
        a = a * (1 - m) + a * np.array((.70, .52, .30)) * m
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).save(A + f"textures/block/level0_ceiling_stained{i}.png", optimize=True)
    put(A + f"models/block/level0_ceiling_stained{i}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/level0_ceiling_stained{i}"}})
put(A + "blockstates/level0_ceiling_stained.json", {"variants": {"": [{"model": f"backrooms:block/level0_ceiling_stained{i}"} for i in range(3)]}})
put(A + "items/level0_ceiling_stained.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/level0_ceiling_stained0"}})
# what's seen through a missing tile: next to nothing
dark = np.random.default_rng(899).integers(7, 13, (16, 16, 1)).repeat(3, 2)
Image.fromarray(dark.astype(np.uint8)).save(A + "textures/block/level0_ceiling_dark.png", optimize=True)
put(A + "models/block/level0_ceiling_dark.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "backrooms:block/level0_ceiling_dark"}})
put(A + "blockstates/level0_ceiling_dark.json", {"variants": {"": {"model": "backrooms:block/level0_ceiling_dark"}}})
put(A + "items/level0_ceiling_dark.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/level0_ceiling_dark"}})
t = {k: "backrooms:block/level0_ceiling_tile" for k in ("bottom", "side", "top")}
put(A + "models/block/level0_ceiling_slab.json", {"parent": "minecraft:block/slab", "textures": t})
put(A + "models/block/level0_ceiling_slab_top.json", {"parent": "minecraft:block/slab_top", "textures": t})
put(A + "blockstates/level0_ceiling_slab.json", {"variants": {"type=bottom": {"model": "backrooms:block/level0_ceiling_slab"}, "type=double": {"model": "backrooms:block/level0_ceiling_tile"}, "type=top": {"model": "backrooms:block/level0_ceiling_slab_top"}}})
put(A + "items/level0_ceiling_slab.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/level0_ceiling_slab"}})
f = A + "lang/en_us.json"; raw = open(f).read(); lang = json.loads(raw)
new = {"block.backrooms.level0_ceiling_stained": "Stained Ceiling Tile", "block.backrooms.level0_ceiling_dark": "Dark Above the Ceiling", "block.backrooms.level0_ceiling_slab": "Low Ceiling Tile"}
if any(k not in lang for k in new):
    lang.update(new); open(f, "w").write(json.dumps(lang, indent=1, ensure_ascii=False) + ("\n" if raw.endswith("\n") else ""))
for tag, names in (("block/slabs", ["level0_ceiling_slab"]), ("item/slabs", ["level0_ceiling_slab"]), ("block/dragon_immune", ["level0_ceiling_slab", "level0_ceiling_stained", "level0_ceiling_dark"]), ("block/wither_immune", ["level0_ceiling_slab", "level0_ceiling_stained", "level0_ceiling_dark"])):
    o = json.load(open(D + tag + ".json"))
    for q in names:
        if "backrooms:" + q not in o["values"]: o["values"].append("backrooms:" + q)
    json.dump(o, open(D + tag + ".json", "w"), indent=1)
print("ok")
