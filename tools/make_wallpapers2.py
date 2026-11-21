#!/usr/bin/env python3
"""Four more Level 0 wallpapers (all original, procedural, seamless 512x512, in the same
faded olive-mustard family as the others), and every derived block for each: the baseboard
and crown molding textures (via make_baseboards.py's lists), and the blockstates, models,
items and names of the paper, its baseboard, crown, door frame and arch pieces, copied from
the damask set.

  argyle      a large faint harlequin of diamonds, with a thin double line through them
  pinstripe   pairs of hairline stripes on a warm ground, a faint tick between
  trellis     a lattice of rounded ogee links, like a garden trellis, tone on tone
  stained     plain mustard paper gone wrong: big brown water stains, tide lines and
              seams lifting

    PYTHONPATH=tools python3 tools/make_wallpapers2.py
"""
import json
import os
import re

import numpy as np
from PIL import Image

import make_wallpapers as mw
from make_texture import periodic_noise

N = mw.N
rng = np.random.default_rng(4040)
mw.rng = rng
R = "src/main/resources/assets/backrooms/"


def argyle():
    img = mw.paper((198, 188, 116), mottle=0.014)
    x, y = mw.grid()
    P = 128
    u, v = (x % P) - P / 2, (y % P) - P / 2
    diamond = (np.abs(u) / (P / 2) + np.abs(v) / (P / 2)) < 1
    alt = ((np.floor(x / P) + np.floor(y / P)) % 2 == 0)
    tone = mw.down((diamond ^ alt).astype(float))
    img = mw.blend(img, tone, (176, 168, 100), 0.55)
    line = (np.abs(((x + y) % P) - P / 2) < 0.9) | (np.abs(((x - y) % P) - P / 2) < 0.9)
    img = mw.blend(img, mw.down(line.astype(float)), (150, 144, 92), 0.6)
    mw.save("level0_wallpaper_argyle", img)


def pinstripe():
    img = mw.paper((204, 192, 120), mottle=0.012)
    x, y = mw.grid()
    P = 48
    xm = x % P
    stripes = ((np.abs(xm - 10) < 0.8) | (np.abs(xm - 14) < 0.8)).astype(float)
    ticks = ((np.abs(xm - 34) < 0.6) & ((y % 24) < 10)).astype(float)
    img = mw.blend(img, mw.down(stripes), (150, 138, 86), 0.8)
    img = mw.blend(img, mw.down(ticks), (165, 155, 95), 0.5)
    mw.save("level0_wallpaper_pinstripe", img)


def trellis():
    img = mw.paper((196, 186, 112), mottle=0.014)
    x, y = mw.grid()
    P = 64
    u, v = (x % P) / P * 2 * np.pi, (y % (P * 2)) / (P * 2) * 2 * np.pi
    a = np.abs(np.sin(v) * 0.5 * P / 2 + (x % P - P / 2))                 # ogee curves
    b = np.abs(-np.sin(v) * 0.5 * P / 2 + (x % P - P / 2))
    link = ((np.abs(a - P * 0.18) < 1.4) | (np.abs(b - P * 0.18) < 1.4)).astype(float)
    img = mw.blend(img, mw.down(link), (164, 156, 92), 0.75)
    mw.save("level0_wallpaper_trellis", img)


def stained():
    img = mw.paper((206, 190, 108), mottle=0.03, grain=0.015)
    x, y = np.meshgrid(np.arange(N), np.arange(N))
    for _ in range(5):                                                     # water stains: soft blotches with darker tide lines
        cx, cy, rr = rng.uniform(0, N), rng.uniform(0, N), rng.uniform(40, 120)
        dx = mw.wrapped(x - cx); dy = mw.wrapped(y - cy)
        warp = periodic_noise(rng, (N, N), 30) * 18
        d = np.hypot(dx, dy * 0.7) + warp
        inside = np.clip(1 - d / rr, 0, 1)
        tide = np.exp(-((d - rr) / 3.0) ** 2)
        img = img * (1 - 0.18 * inside[..., None]) + np.array([120, 92, 50]) * 0.0
        img = mw.blend(img, tide, (128, 98, 54), 0.5)
    for sx in (0, N // 2):                                                 # seams, lifting at the top
        img[:, sx:sx + 2] *= 0.82
        img[: N // 3, sx + 2:sx + 5] *= 1.06
    mw.save("level0_wallpaper_stained", img)


NEW = {"argyle": "Argyle", "pinstripe": "Pinstripe", "trellis": "Trellis", "stained": "Stained"}


def derived():
    files = []
    for d in ("blockstates", "items", "models/block"):
        for f in os.listdir(R + d):
            if f.startswith("level0_wallpaper_damask"):
                files.append((d, f))
    lang = json.load(open(R + "lang/en_us.json"))
    for key, title in NEW.items():
        for d, f in files:
            src = open(R + d + "/" + f).read()
            open(R + d + "/" + f.replace("damask", key), "w").write(src.replace("level0_wallpaper_damask", "level0_wallpaper_" + key))
        for k, v in list(lang.items()):
            if "level0_wallpaper_damask" in k:
                lang[k.replace("damask", key)] = v.replace("(Damask)", f"({title})")
    open(R + "lang/en_us.json", "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
    for t in ("wither_immune.json", "dragon_immune.json"):
        p = "src/main/resources/data/minecraft/tags/block/" + t
        dd = json.load(open(p))
        for v in list(dd["values"]):
            if "level0_wallpaper_damask" in v:
                for key in NEW:
                    nv = v.replace("damask", key)
                    if nv not in dd["values"]: dd["values"].append(nv)
        open(p, "w").write(json.dumps(dd, indent=1))


if __name__ == "__main__":
    argyle(); pinstripe(); trellis(); stained()
    derived()
