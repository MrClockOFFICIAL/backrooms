#!/usr/bin/env python3
"""The hole a loose outlet leaves in Level 0's baseboard when it bursts off: a ragged little opening
where the plate was, scorched round the rim, with a tangle of old wiring hanging out, drawn on each
of the ten baseboard textures. Models, blockstate, item, name.

    python3 tools/make_outlet_hole.py
"""
import json

import numpy as np
from PIL import Image, ImageDraw

R = "src/main/resources/assets/backrooms/"
B = R + "textures/block/"
N = 512
PAPERS = ["level0_wallpaper", "level0_wallpaper_dots", "level0_wallpaper_floral", "level0_wallpaper_floral_stripe", "level0_wallpaper_grasscloth",
          "level0_wallpaper_damask", "level0_wallpaper_argyle", "level0_wallpaper_pinstripe", "level0_wallpaper_trellis", "level0_wallpaper_stained",
          "level0_wallpaper_diamond", "level0_wallpaper_leaf", "level0_wallpaper_gilt", "level0_wallpaper_silver", "level0_wallpaper_green", "level0_wallpaper_cream"]
rng = np.random.default_rng(1009)


def w(path, obj):
    with open(path, "w") as fh:
        json.dump(obj, fh, indent=1)


# where the plate was: x 6.5..9.5, y 3.5..8.5 of the block (v 7.5..12.5 down the face)
cx, cy = N * 0.5, N * (10 / 16)
yy, xx = np.mgrid[0:N, 0:N]
ang = np.arctan2(yy - cy, xx - cx)
rx, ry = N * 0.115, N * 0.155
rad = 1 + 0.12 * np.sin(ang * 5 + 0.7) + 0.08 * np.sin(ang * 11 + 2.1) + 0.05 * np.sin(ang * 19)
d = np.hypot((xx - cx) / rx, (yy - cy) / ry)
noise = np.asarray(Image.fromarray((rng.random((N // 8, N // 8)) * 255).astype(np.uint8)).resize((N, N), Image.BICUBIC), float) / 255
hole = d < rad + (noise - 0.5) * 0.18
rim = (d < rad * 1.32 + (noise - 0.5) * 0.3) & ~hole
scorch = np.clip(1 - (d - rad) / 1.4, 0, 1) * (d >= rad)
depth = np.clip(1 - d / rad, 0, 1)

for i, name in enumerate(PAPERS):
    a = np.asarray(Image.open(B + name + "_baseboard.png").convert("RGB").resize((N, N), Image.LANCZOS), float)
    a *= (1 - 0.55 * scorch[..., None] ** 1.5)                               # sooty round the hole
    plaster = np.array([196, 188, 170]) * (0.75 + rng.random((N, N, 1)) * 0.3)
    a[rim] = a[rim] * 0.3 + plaster[rim] * 0.7                               # broken drywall edge
    inside = np.array([14, 11, 9]) + np.array([40, 32, 24]) * (1 - depth[..., None]) ** 2
    a[hole] = inside[hole]
    img = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8))
    dr = ImageDraw.Draw(img)
    # the old wiring: three insulated wires curling out and down, bare copper at their ends
    for k, (col, sx, bend) in enumerate([((150, 30, 26), -18, -1), ((28, 26, 24), 6, 1), ((214, 206, 188), 22, 0.4)]):
        pts = []
        for t in np.linspace(0, 1, 24):
            x = cx + sx + bend * 70 * np.sin(t * 2.4) + (k - 1) * 10 * t
            y = cy - 20 + t * (N * 0.29) + 14 * np.sin(t * 5 + k)
            pts.append((x, y))
        dr.line(pts, fill=col, width=13)
        dr.line(pts, fill=tuple(int(c * 0.6) for c in col), width=4)
        ex, ey = pts[-1]
        dr.line([(ex, ey), (ex + 6 * (k - 1), ey + 22)], fill=(196, 118, 52), width=6)
    suffix = "" if i == 0 else f"_{i}"
    img.save(B + f"outlet_hole{suffix}.png")
    w(R + f"models/block/outlet_hole{suffix}.json", {"parent": "minecraft:block/orientable", "textures": {
        "front": f"backrooms:block/outlet_hole{suffix}", "side": f"backrooms:block/{name}_baseboard", "top": f"backrooms:block/{name}"}})

ROT = {"north": 0, "east": 90, "south": 180, "west": 270}


def variant(model, y):
    v = {"model": model}
    if y:
        v["y"] = y
    return v


w(R + "blockstates/outlet_hole.json", {"variants": {f"facing={f},paper={i}": variant("backrooms:block/outlet_hole" + ("" if i == 0 else f"_{i}"), y)
                                                    for f, y in ROT.items() for i in range(len(PAPERS))}})
w(R + "items/outlet_hole.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/outlet_hole"}})
lang = json.load(open(R + "lang/en_us.json"))
lang["block.backrooms.outlet_hole"] = "Outlet Hole"
w(R + "lang/en_us.json", lang)
