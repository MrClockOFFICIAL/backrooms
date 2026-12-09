"""Clockwork Suburbs blocks (Beta 1.1): untinted green grass and foliage, a street lamp pole and lantern.
Writes textures, models, blockstates, items and lang lines under src/main/resources/assets/backrooms/. Deterministic; touches no sounds."""
import json, os
import numpy as np
from PIL import Image

R = "src/main/resources/assets/backrooms/"
rng = np.random.default_rng(1109)
lang = json.load(open(R + "lang/en_us.json"))


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(obj, open(path, "w"), indent=1)


def tex(name, arr):
    os.makedirs(R + "textures/block", exist_ok=True)
    Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGB").save(R + f"textures/block/{name}.png")


def noise_img(base, var, n=16):
    a = np.zeros((n, n, 3), np.float32)
    a[:] = base
    a += rng.normal(0, var, (n, n, 1))
    return a


def standard(name, title, model):
    w(R + f"models/block/{name}.json", model)
    w(R + f"blockstates/{name}.json", {"variants": {"": {"model": f"backrooms:block/{name}"}}})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/{name}"}})
    lang[f"block.backrooms.{name}"] = title


# grass: bright lawn green, blade streaks; the side is dirt under a ragged green fringe
top = noise_img((88, 160, 52), 9)
for _ in range(40):
    x, y = rng.integers(0, 16, 2)
    top[y, x] = (118, 190, 70) if rng.random() < 0.5 else (62, 128, 40)
tex("suburb_grass_top", top)
dirt = noise_img((122, 88, 58), 8)
for _ in range(14):
    x, y = rng.integers(0, 16, 2)
    dirt[y, x] = (96, 68, 44)
tex("suburb_dirt", dirt)
side = dirt.copy()
for x in range(16):
    h = 3 + int(rng.integers(0, 3))
    for y in range(h):
        side[y, x] = top[(y + x) % 16, x]
tex("suburb_grass_side", side)
standard("suburb_grass", "Lawn", {"parent": "minecraft:block/cube_bottom_top", "textures": {
    "top": "backrooms:block/suburb_grass_top", "bottom": "backrooms:block/suburb_dirt", "side": "backrooms:block/suburb_grass_side"}})

# foliage: dense, dappled green (opaque)
leaf = noise_img((54, 118, 40), 10)
for _ in range(60):
    x, y = rng.integers(0, 16, 2)
    leaf[y, x] = (84, 156, 54) if rng.random() < 0.55 else (34, 84, 30)
tex("suburb_foliage", leaf)
standard("suburb_foliage", "Foliage", {"parent": "minecraft:block/cube_all", "textures": {"all": "backrooms:block/suburb_foliage"}})

# lamp: dark steel pole, and a lantern with a glowing housing
metal = noise_img((52, 56, 60), 3)
metal[:, ::4] += 8
tex("street_lamp_metal", metal)
glow = noise_img((255, 240, 196), 4)
glow[0, :] = glow[15, :] = glow[:, 0] = glow[:, 15] = (150, 140, 110)
tex("street_lamp_glow", glow)


def box(f, t, tx):
    return {"from": f, "to": t, "faces": {d: {"uv": [0, 0, 16, 16], "texture": "#" + tx} for d in ("north", "south", "east", "west", "up", "down")}}


standard("street_lamp_pole", "Lamp Pole", {"textures": {"m": "backrooms:block/street_lamp_metal", "particle": "backrooms:block/street_lamp_metal"},
                                           "elements": [box([6, 0, 6], [10, 16, 10], "m"), box([5, 0, 5], [11, 2, 11], "m")]})
standard("street_lamp", "Street Lamp", {"textures": {"m": "backrooms:block/street_lamp_metal", "g": "backrooms:block/street_lamp_glow", "particle": "backrooms:block/street_lamp_metal"},
                                        "elements": [box([6, 0, 6], [10, 3, 10], "m"), box([4, 3, 4], [12, 11, 12], "g"), box([3, 11, 3], [13, 13, 13], "m"), box([6, 13, 6], [10, 15, 10], "m")]})

# the utility tunnels: panelled concrete walls, a grated floor, caged ceiling lights and a steel pipe run
wall = noise_img((96, 99, 102), 4)
wall[7:9, :] = (62, 64, 68)
wall[:, 7:9] = (62, 64, 68)
wall[0, :] = wall[:, 0] = (80, 82, 86)
tex("tunnel_wall", wall)
floor = noise_img((58, 60, 63), 3)
for y in range(16):
    for x in range(16):
        if (x + y) % 4 == 0 or (x - y) % 4 == 0: floor[y, x] = (38, 40, 43)
tex("tunnel_floor", floor)
lamp = noise_img((255, 248, 214), 3)
lamp[0:2, :] = lamp[14:16, :] = lamp[:, 0:2] = lamp[:, 14:16] = (74, 76, 80)
lamp[7:9, 2:14] = (150, 146, 126)
lamp[2:14, 7:9] = (150, 146, 126)
tex("tunnel_light", lamp)
pipe = noise_img((112, 118, 124), 3)
pipe[:, 6:10] += 14
pipe[:, 0:2] = pipe[:, 14:16] = (70, 74, 80)
pipe[3:5, :] = (150, 74, 40)
pipe[11:13, :] = (150, 74, 40)
tex("tunnel_pipe", pipe)
for n, t in (("tunnel_wall", "Tunnel Wall"), ("tunnel_floor", "Tunnel Floor"), ("tunnel_light", "Tunnel Light")):
    standard(n, t, {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{n}"}})
pm = {"textures": {"m": "backrooms:block/tunnel_pipe", "particle": "backrooms:block/tunnel_pipe"}, "elements": [box([4, 4, 0], [12, 12, 16], "m")]}
w(R + "models/block/tunnel_pipe_z.json", pm)
w(R + "models/block/tunnel_pipe_x.json", pm)
w(R + "blockstates/tunnel_pipe.json", {"variants": {"axis=z": {"model": "backrooms:block/tunnel_pipe_z"}, "axis=x": {"model": "backrooms:block/tunnel_pipe_x", "y": 90}}})
w(R + "items/tunnel_pipe.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/tunnel_pipe_z"}})
lang["block.backrooms.tunnel_pipe"] = "Tunnel Pipe"
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1)
