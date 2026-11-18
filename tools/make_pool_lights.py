#!/usr/bin/env python3
"""The poolrooms' extra lights: a long ceiling strip, a lens set into the floor tiles, and
a round underwater light set into the side of a pool. Textures, models, blockstates,
items, names and tags.

    python3 tools/make_pool_lights.py
"""
import json

import numpy as np
from PIL import Image

from make_texture import periodic_noise

R = "src/main/resources/assets/backrooms/"
B = R + "textures/block/"
D = "src/main/resources/data/minecraft/tags/block/"
rng = np.random.default_rng(515)


def save(name, a):
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGB").save(B + name + ".png", optimize=True)
    print("wrote", B + name + ".png")


n = 64
yy, xx = np.mgrid[0:n, 0:n] + 0.5
# strip housing: light grey enamel; diffuser: bright, slightly cool white, brighter in the middle
housing = np.ones((n, n, 3)) * np.array([206, 210, 212]) * (1 + periodic_noise(rng, (n, n), 2) * 0.02)[..., None]
save("pool_strip_housing", housing)
diff = np.ones((n, n, 3)) * np.array([246, 252, 255]) * (0.92 + 0.08 * np.cos((yy / n - 0.5) * np.pi))[..., None]
save("pool_strip_diffuser", diff)

tile = np.asarray(Image.open(B + "pool_tile.png").convert("RGB").resize((256, 256)), float)
m = tile.shape[0]
yy, xx = np.mgrid[0:m, 0:m] + 0.5
# floor light: a square lens in a steel frame, warm white
fl = tile.copy()
frame = (np.abs(xx - m / 2) < m * 0.3) & (np.abs(yy - m / 2) < m * 0.3)
lens = (np.abs(xx - m / 2) < m * 0.25) & (np.abs(yy - m / 2) < m * 0.25)
fl[frame] = (170, 176, 180)
glow = 1 - 0.25 * np.maximum(np.abs(xx - m / 2), np.abs(yy - m / 2)) / (m * 0.25)
fl[lens] = (np.array([255, 246, 220]) * glow[..., None])[lens]
save("pool_floor_light", fl)
# underwater light: a round lens in a steel ring, aqua white
wl = tile.copy()
r = np.hypot(xx - m / 2, yy - m / 2)
wl[r < m * 0.34] = (160, 168, 172)
wl[r < m * 0.29] = (np.array([220, 250, 255]) * (1 - 0.3 * r / (m * 0.29))[..., None])[r < m * 0.29]
save("pool_wall_light", wl)


def w(path, obj):
    with open(path, "w") as fh:
        fh.write(json.dumps(obj, indent=1) + "\n")


def faces(tex):
    return {f: {"texture": tex} for f in ("north", "south", "east", "west", "up", "down")}


w(R + "models/block/pool_strip_light.json", {
    "textures": {"housing": "backrooms:block/pool_strip_housing", "diffuser": "backrooms:block/pool_strip_diffuser",
                 "particle": "backrooms:block/pool_strip_housing"},
    "elements": [{"from": [0.5, 14, 5.5], "to": [15.5, 16, 10.5], "faces": dict(faces("#housing"), up={"texture": "#housing", "cullface": "up"})},
                 {"from": [1, 13, 6], "to": [15, 14, 10], "faces": faces("#diffuser")}],
    "display": {"gui": {"rotation": [30, 45, 0], "translation": [0, -6, 0], "scale": [0.8, 0.8, 0.8]}}})
w(R + "blockstates/pool_strip_light.json", {"variants": {"axis=x": {"model": "backrooms:block/pool_strip_light"},
                                                          "axis=z": {"model": "backrooms:block/pool_strip_light", "y": 90}}})
for b in ("pool_floor_light", "pool_wall_light"):
    w(R + f"models/block/{b}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{b}"}})
    w(R + f"blockstates/{b}.json", {"variants": {"": {"model": f"backrooms:block/{b}"}}})
for b in ("pool_strip_light", "pool_floor_light", "pool_wall_light"):
    w(R + f"items/{b}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/{b}"}})
lang = json.load(open(R + "lang/en_us.json"))
lang.update({"block.backrooms.pool_strip_light": "Pool Strip Light", "block.backrooms.pool_floor_light": "Pool Floor Light",
             "block.backrooms.pool_wall_light": "Pool Underwater Light"})
w(R + "lang/en_us.json", lang)
for t in ("wither_immune.json", "dragon_immune.json"):
    dd = json.load(open(D + t))
    for b in ("pool_strip_light", "pool_floor_light", "pool_wall_light"):
        if "backrooms:" + b not in dd["values"]:
            dd["values"].append("backrooms:" + b)
    w(D + t, dd)
