#!/usr/bin/env python3
"""The attic hall's ceiling blocks (20 Dec): a pressed-tin ceiling tile (embossed rosettes in a square grid, painted cream) and a skylight
(a wooden frame round a pane of pale daylight; it glows). Each is a full block. Writes textures, models, blockstates, items and names.

    PYTHONPATH=tools python3 tools/make_level0_attic.py
"""
import json

import numpy as np
from PIL import Image

from make_texture import periodic_noise

R = "src/main/resources/assets/backrooms/"
T = R + "textures/block/"
N = 256


def emboss(h, base, strength=46.0):
    """Light from the upper left: raised parts catch it, the far sides fall into shade."""
    gy, gx = np.gradient(h)
    shade = (-gx - gy) * strength
    return np.clip(base[None, None, :] + shade[..., None], 0, 255)


def tin():
    rng = np.random.default_rng(2020)
    P = 64                                                     # a rosette every 64 px: 4 x 4 to a block
    y, x = np.mgrid[0:N, 0:N].astype(float)
    u, v = (x % P) - P / 2 + 0.5, (y % P) - P / 2 + 0.5
    r = np.hypot(u, v)
    h = np.zeros((N, N))
    h += np.where(r < 22, 0.5 + 0.5 * np.cos(r / 22 * np.pi * 3.0), 0)           # concentric rings
    h += np.where(r < 5, 1.2, 0)                                                  # a boss in the middle
    d = np.minimum(np.minimum(x % P, P - x % P), np.minimum(y % P, P - y % P))     # a raised rim round every square
    h += np.where(d < 3, 0.9, 0) + np.where((d >= 3) & (d < 5), 0.3, 0)
    corner = (np.abs(np.abs(u) - 25) < 4) & (np.abs(np.abs(v) - 25) < 4)           # a small dot in each corner of the square
    h += np.where(corner, 0.8, 0)
    h = (h + periodic_noise(rng, (N, N), 40) * 0.04)
    img = emboss(h, np.array([214, 206, 184], float))
    img *= (1 + periodic_noise(rng, (N, N), 60)[..., None] * 0.02 + rng.standard_normal((N, N, 1)) * 0.01)
    Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGB").save(T + "level0_ceiling_tin.png", optimize=True)


def skylight():
    rng = np.random.default_rng(2021)
    y, x = np.mgrid[0:N, 0:N].astype(float)
    sky = np.zeros((N, N, 3))
    t = y / N
    sky[...] = (np.array([176, 208, 238]) * (1 - t[..., None]) + np.array([222, 236, 248]) * t[..., None])     # pale blue sky, lighter toward the horizon
    clouds = periodic_noise(rng, (N, N), 38) + 0.5 * periodic_noise(rng, (N, N), 16)
    sky += np.clip(clouds - 0.1, 0, 1)[..., None] * np.array([60, 40, 22]) * 1.6
    f = 22                                                      # the frame, and a glazing bar across the middle
    d = np.minimum(np.minimum(x, N - 1 - x), np.minimum(y, N - 1 - y))
    bar = (np.abs(x - N / 2) < 4) | (np.abs(y - N / 2) < 4)
    frame = (d < f) | bar
    wood = np.array([116, 82, 52]) * (1 + periodic_noise(rng, (N, N), 6)[..., None] * 0.1)
    img = np.where(frame[..., None], wood, sky)
    edge = (d >= f) & (d < f + 4)                               # a shadow just inside the frame
    img = np.where(edge[..., None], img * 0.82, img)
    Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGB").save(T + "level0_skylight.png", optimize=True)


def derived():
    names = {"level0_ceiling_tin": "Backrooms Level 0 Pressed-Tin Ceiling", "level0_skylight": "Backrooms Level 0 Skylight"}
    lang = json.load(open(R + "lang/en_us.json"))
    for n, title in names.items():
        json.dump({"variants": {"": {"model": "backrooms:block/" + n}}}, open(R + "blockstates/" + n + ".json", "w"), indent=2)
        json.dump({"parent": "minecraft:block/cube_all", "textures": {"all": "backrooms:block/" + n}}, open(R + "models/block/" + n + ".json", "w"), indent=2)
        json.dump({"model": {"type": "minecraft:model", "model": "backrooms:block/" + n}}, open(R + "items/" + n + ".json", "w"), indent=2)
        lang["block.backrooms." + n] = title
    open(R + "lang/en_us.json", "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
    for p in ("data/minecraft/tags/block/wither_immune.json", "data/minecraft/tags/block/dragon_immune.json"):
        path = "src/main/resources/" + p
        d = json.load(open(path))
        for n in names:
            if "backrooms:" + n not in d["values"]: d["values"].append("backrooms:" + n)
        open(path, "w").write(json.dumps(d, indent=1))


if __name__ == "__main__":
    tin()
    skylight()
    derived()
