#!/usr/bin/env python3
"""The Dreamworld's blocks: smooth vivid turf, plaster in white, grey, blue and pink, roof tile (grey, black, white) and its stairs,
black windows, the yellow safety stripe, asphalt and road lines, oak wall panelling and floor, cornflower-blue trim, the sheer
cliff stone, beams, curtains, moss sofas, the blue floor path, blue-grey towers, and the daylight lamp.

    python3 tools/make_dreamworld.py

Textures are 32 px, flat and clean (the Dreamworld is bright and slightly too tidy): a little grain, no dirt.
"""
import json
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, "tools")
from modelkit import R, ROT, fill, grain, scaled_display, shade_edges, soft_noise, w

lang = json.load(open(R + "lang/en_us.json"))
P = 32
T = R + "textures/block/"


def save(name, a):
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).save(T + name + ".png")


def rng(name):
    return np.random.default_rng(sum(ord(c) * (i + 7) for i, c in enumerate(name)))


def flat(name, base, grain_amt=5, edge=0.05, mottle=0.04):
    r = rng(name)
    a = fill(base, P)
    a[..., :3] *= 1 + mottle * (soft_noise(r, P, 6)[..., None] - 0.5) * 2
    a[..., :3] += grain(r, grain_amt, P)
    return shade_edges(a, edge, P)


def tile(name, base, rows=4, dark=0.82):
    a = flat(name, base, 6, 0.06)
    for y in range(0, P, P // rows):
        a[y, :, :3] *= dark
        off = (P // 4) if (y // (P // rows)) % 2 else 0
        for x in range(off, P, P // 2):
            a[y:y + P // rows, x, :3] *= dark
    return a


def planks(name, base, vertical=False):
    r = rng(name)
    a = flat(name, base, 7, 0.04)
    step = 8
    for i in range(0, P, step):
        sl = (slice(None), i) if vertical else (i, slice(None))
        a[sl[0], sl[1], :3] *= 0.78
    a[..., :3] *= 0.94 + 0.06 * np.sin((np.arange(P)[:, None, None] if vertical else np.arange(P)[None, :, None]) / 3.1 + r.random() * 6)
    return a


def grass_top(name, base):
    r = rng(name)
    a = fill(base, P)
    a[..., :3] *= 0.94 + 0.12 * soft_noise(r, P, 5)[..., None]
    a[..., :3] += grain(r, 8, P)
    return a


def grass_side(name, base):
    r = rng(name)
    a = flat(name + "_d", (136, 100, 68), 7, 0.0)
    depth = 5 + (r.random(P) * 3).astype(int)
    for x in range(P):
        a[:depth[x], x, :3] = np.array(base) * (0.94 + 0.12 * r.random())
    return a


def cube(name, title, tex=None):
    w(R + f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{tex or name}"}})
    w(R + f"blockstates/{name}.json", {"variants": {"": {"model": f"backrooms:block/{name}"}}})
    item(name, title)


def top_side(name, title, top, side, bottom):
    w(R + f"models/block/{name}.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {
        "top": f"backrooms:block/{top}", "side": f"backrooms:block/{side}", "bottom": f"backrooms:block/{bottom}"}})
    w(R + f"blockstates/{name}.json", {"variants": {"": {"model": f"backrooms:block/{name}"}}})
    item(name, title)


def item(name, title):
    w(R + f"models/item/{name}.json", {"parent": f"backrooms:block/{name}", "display": scaled_display(1.0)})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    lang[f"block.backrooms.{name}"] = title


def stairs(name, title, tex):
    for kind, parent in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
        w(R + f"models/block/{name}{kind}.json", {"parent": f"minecraft:block/{parent}", "textures": {
            "bottom": f"backrooms:block/{tex}", "top": f"backrooms:block/{tex}", "side": f"backrooms:block/{tex}"}})
    v = {}
    for facing, y in {"east": 0, "south": 90, "west": 180, "north": 270}.items():
        for half in ("bottom", "top"):
            for shape, k, extra in (("straight", "", 0), ("inner_left", "_inner", -90), ("inner_right", "_inner", 0), ("outer_left", "_outer", -90), ("outer_right", "_outer", 0)):
                for wl in ("false", "true"):
                    yy = (y + extra) % 360
                    v[f"facing={facing},half={half},shape={shape},waterlogged={wl}"] = {"model": f"backrooms:block/{name}{k}"} | ({"y": yy} if yy else {}) | (
                        {"x": 180, "uvlock": True} if half == "top" else {})
    w(R + f"blockstates/{name}.json", {"variants": v})
    item(name, title)


# ---- the ground
save("dream_grass_top", grass_top("g", (86, 206, 64)))
save("dream_grass_side", grass_side("g", (86, 206, 64)))
save("dream_dirt", flat("dream_dirt", (136, 100, 68), 7, 0.0))
top_side("dream_grass", "Dream Turf", "dream_grass_top", "dream_grass_side", "dream_dirt")
cube("dream_dirt", "Dream Soil")
save("dream_stone", flat("dream_stone", (150, 152, 156), 8, 0.0, 0.08))
cube("dream_stone", "Dream Bedrock")
save("dream_turf_light_top", grass_top("tl", (122, 222, 90)))
save("dream_turf_dark_top", grass_top("td", (62, 168, 58)))
top_side("dream_turf_light", "Light Striped Turf", "dream_turf_light_top", "dream_grass_side", "dream_dirt")
top_side("dream_turf_dark", "Dark Striped Turf", "dream_turf_dark_top", "dream_grass_side", "dream_dirt")
save("dream_cliff", flat("dream_cliff", (176, 176, 172), 3, 0.0, 0.02))
cube("dream_cliff", "Sheer Cliff Stone")

# ---- plaster, roofs, windows
for n, t, c in (("dream_plaster", "White Plaster", (240, 240, 235)), ("dream_plaster_gray", "Grey Plaster", (196, 198, 202)),
                ("dream_plaster_blue", "Blue Plaster", (104, 164, 226)), ("dream_plaster_pink", "Pink Plaster", (236, 166, 194)),
                ("dream_tower", "Blue-Grey Tower Panel", (112, 132, 150)), ("dream_beam", "White Beam", (244, 244, 241))):
    save(n, flat(n, c, 4, 0.03, 0.03))
    cube(n, t)
for n, t, c in (("dream_roof_gray", "Grey Roof Tile", (96, 100, 108)), ("dream_roof_black", "Black Roof Tile", (40, 40, 46)), ("dream_roof_white", "White Roof Tile", (232, 232, 236))):
    save(n, tile(n, c))
    cube(n, t)
stairs("dream_roof_stairs_gray", "Grey Roof Stairs", "dream_roof_gray")
stairs("dream_roof_stairs_black", "Black Roof Stairs", "dream_roof_black")
stairs("dream_roof_stairs_white", "White Roof Stairs", "dream_roof_white")
a = flat("dream_window_black", (20, 20, 25), 3, 0.1, 0.03)
a[3:10, 3:12, :3] += 14
save("dream_window_black", a)
cube("dream_window_black", "Black Window")

# ---- road, safety stripe, paths
save("dream_asphalt", flat("dream_asphalt", (70, 72, 76), 9, 0.0, 0.05))
cube("dream_asphalt", "Road Surface")
save("dream_stripe", flat("dream_stripe", (242, 202, 36), 4, 0.0, 0.02))
cube("dream_stripe", "Yellow Stripe")
save("dream_floor_gray", flat("dream_floor_gray", (170, 172, 176), 4, 0.04, 0.02))
cube("dream_floor_gray", "Walkway Floor")
save("dream_path_blue", flat("dream_path_blue", (84, 152, 224), 5, 0.0, 0.06))
cube("dream_path_blue", "Blue Stream Path")
save("dream_path_dirt", flat("dream_path_dirt", (170, 140, 104), 8, 0.0, 0.05))
cube("dream_path_dirt", "Packed Path")

# ---- the wooden room
save("dream_oak_panel", planks("dream_oak_panel", (184, 138, 84), vertical=True))
cube("dream_oak_panel", "Oak Wall Panel")
save("dream_oak_floor", planks("dream_oak_floor", (156, 112, 68)))
cube("dream_oak_floor", "Oak Floorboards")
save("dream_trim_blue", flat("dream_trim_blue", (66, 106, 196), 4, 0.06, 0.03))
cube("dream_trim_blue", "Cornflower Trim")

# ---- soft things and light
save("dream_curtain", planks("dream_curtain", (246, 246, 250), vertical=True))
cube("dream_curtain", "Curtain")
save("dream_sofa", flat("dream_sofa", (86, 152, 72), 10, 0.05, 0.1))
cube("dream_sofa", "Moss Sofa")
stairs("dream_seat_stairs", "Carriage Seat", "dream_seat")
save("dream_seat", flat("dream_seat", (150, 72, 54), 9, 0.04, 0.08))
a = flat("dream_lamp", (255, 246, 214), 3, 0.0, 0.02)
a[..., :3] = np.clip(a[..., :3] + 6, 0, 255)
save("dream_lamp", a)
cube("dream_lamp", "Daylight Lamp")

w(R + "lang/en_us.json", lang)
print("dreamworld assets written")
