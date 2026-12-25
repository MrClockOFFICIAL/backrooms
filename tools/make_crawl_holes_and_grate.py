#!/usr/bin/env python3
"""The Fisher Mill's crawl hole in each of Level 0's ten wallpapers, drawn on the very wallpaper and
baseboard textures the walls use (so the pattern runs on from the wall round it without a break),
and the rusted sewer grate in the mills' flooded basements. Models, blockstates, names.

    python3 tools/make_crawl_holes_and_grate.py
"""
import json

import numpy as np
from PIL import Image

R = "src/main/resources/assets/backrooms/"
B = R + "textures/block/"
N = 512
PAPERS = ["level0_wallpaper", "level0_wallpaper_dots", "level0_wallpaper_floral", "level0_wallpaper_floral_stripe", "level0_wallpaper_grasscloth",
          "level0_wallpaper_damask", "level0_wallpaper_argyle", "level0_wallpaper_pinstripe", "level0_wallpaper_trellis", "level0_wallpaper_stained",
          "level0_wallpaper_diamond", "level0_wallpaper_leaf", "level0_wallpaper_gilt", "level0_wallpaper_silver", "level0_wallpaper_green", "level0_wallpaper_cream"]
rng = np.random.default_rng(77)


def w(path, obj):
    with open(path, "w") as fh:
        json.dump(obj, fh, indent=1)


# the hole: a ragged dark opening at the bottom of the wall, with crumbled plaster round its rim
yy, xx = np.mgrid[0:N, 0:N]
ang = np.arctan2(yy - N * 0.98, xx - N * 0.5)
rad = N * 0.46 * (1 + 0.09 * np.sin(ang * 7 + 1.3) + 0.06 * np.sin(ang * 13 + 0.4) + 0.04 * np.sin(ang * 23))
d = np.hypot((xx - N * 0.5) / 1.05, (yy - N * 0.98) / 0.95)
noise = rng.random((N // 8, N // 8))
noise = np.asarray(Image.fromarray((noise * 255).astype(np.uint8)).resize((N, N), Image.BICUBIC), float) / 255
hole = d < rad + (noise - 0.5) * N * 0.05
rim = (d < rad + N * 0.035 + (noise - 0.5) * N * 0.06) & ~hole
depth = np.clip(1 - d / rad, 0, 1)

for i, name in enumerate(PAPERS):
    base = np.asarray(Image.open(B + name + "_baseboard.png").convert("RGB").resize((N, N), Image.LANCZOS), float)
    a = base.copy()
    plaster = np.array([188, 182, 168]) * (0.8 + rng.random((N, N, 1)) * 0.3)
    a[rim] = a[rim] * 0.25 + plaster[rim] * 0.75                            # broken plaster round the edge
    inside = np.array([20, 16, 12]) + (np.array([46, 38, 28]) * (1 - depth[..., None]) ** 2)
    a[hole] = inside[hole]
    suffix = "" if i == 0 else f"_{i}"
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).save(B + f"crawl_hole{suffix}.png")
    w(R + f"models/block/crawl_hole{suffix}.json", {"parent": "minecraft:block/orientable", "textures": {
        "front": f"backrooms:block/crawl_hole{suffix}", "side": f"backrooms:block/{name}_baseboard", "top": f"backrooms:block/{name}"}})

ROT = {"north": 0, "east": 90, "south": 180, "west": 270}


def variant(model, y):
    v = {"model": model}
    if y:
        v["y"] = y
    return v


w(R + "blockstates/crawl_hole.json", {"variants": {f"facing={f},paper={i}": variant("backrooms:block/crawl_hole" + ("" if i == 0 else f"_{i}"), y)
                                                   for f, y in ROT.items() for i in range(len(PAPERS))}})
w(R + "blockstates/fisher_mill_crawl_hole.json", {"variants": {f"facing={f},paper={i}": variant("backrooms:block/fisher_mill_crawl_hole", y)
                                                        for f, y in ROT.items() for i in range(len(PAPERS))}})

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
print("crawl holes in 10 wallpapers, and the sewer grate, written")
