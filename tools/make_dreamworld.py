#!/usr/bin/env python3
"""The Dreamworld's blocks: natural-looking turf, soil and stone; plaster, roof tile (grey, black, white) and its stairs; windows,
the safety stripe, asphalt; oak panelling; plants (short and tall grass, poppy, cornflower, wildflower, the dreambloom); a whole
wood set (dreamwood log, stripped log, planks, stairs, slab, fence, leaves, sapling); walkway railings; and lights (a hanging lamp,
a lamp-post head, a strip light, glow panels).

    python3 tools/make_dreamworld.py

Textures are made of several layers of soft noise plus per-pixel colour jitter, so nothing is a flat colour: every block has
grain, mottling and a little hue drift, like a painted-and-weathered set.
"""
import json
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, "tools")
from modelkit import R, scaled_display, soft_noise, w

lang = json.load(open(R + "lang/en_us.json"))
T = R + "textures/block/"


def save(name, a):
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).save(T + name + ".png")


def rng(name):
    return np.random.default_rng(sum(ord(c) * (i + 7) for i, c in enumerate(name)))


def layers(r, p, amounts=((2, 0.5), (4, 0.3), (8, 0.2))):
    """Soft noise at several scales, centred on zero (-1..1)."""
    n = np.zeros((p, p))
    for scale, amt in amounts:
        n += amt * (soft_noise(r, p, scale) - 0.5) * 2
    return n


def surface(name, base, p=32, lum=0.10, hue=7, speck=0.04, mottle=((2, 0.5), (4, 0.3), (8, 0.2)), edge=0.0):
    """A natural surface: luminance drift over several scales, per-pixel hue jitter, and light/dark specks."""
    r = rng(name)
    a = np.zeros((p, p, 4))
    a[..., 3] = 255
    base = np.array(base, float)
    n = layers(r, p, mottle)
    a[..., :3] = base * (1 + lum * n[..., None] * 1.6)
    a[..., :3] += r.normal(0, hue, (p, p, 3)) * np.array([1.0, 0.9, 1.1])
    s = r.random((p, p))
    a[..., :3] *= np.where(s < speck, 0.82, np.where(s > 1 - speck, 1.12, 1.0))[..., None]
    if edge:
        a[0, :, :3] *= 1 - edge
        a[:, 0, :3] *= 1 - edge
        a[-1, :, :3] *= 1 - edge * 1.3
        a[:, -1, :3] *= 1 - edge * 1.3
    return a


def turf_top(name, base, p=32, patch=(0, 0, 0)):
    r = rng(name)
    a = surface(name, base, p, lum=0.14, hue=7, speck=0.07, mottle=((3, 0.4), (6, 0.4), (12, 0.2)))
    # blade streaks: short vertical runs lighter or darker than their neighbours
    for _ in range(p * 3):
        x, y, h = r.integers(0, p), r.integers(0, p), r.integers(2, 5)
        f = 1 + r.choice([-0.22, -0.12, 0.12, 0.2])
        for k in range(h):
            a[(y + k) % p, x, :3] *= f
    a[..., :3] += np.array(patch)
    return a


def turf_side(name, base, p=32):
    r = rng(name + "side")
    a = surface(name + "_soil", (126, 94, 66), p, lum=0.14, hue=8, speck=0.08)
    depth = 6 + (layers(r, 1 if False else p, ((3, 1.0),))[0] * 2 + r.random(p) * 4).astype(int)
    for x in range(p):
        d = max(3, int(depth[x]))
        for y in range(d):
            shade = 1 + 0.18 * (r.random() - 0.5) - 0.12 * (y / d)
            a[y, x, :3] = np.array(base) * shade + r.normal(0, 5, 3)
        if d + 1 < p:
            a[d, x, :3] = a[d, x, :3] * 0.75 + np.array(base) * 0.25 * 0.6
    return a


def tile_roof(name, base, p=32, rows=4):
    r = rng(name)
    a = surface(name, base, p, lum=0.06, hue=5, speck=0.05)
    rh = p // rows
    for row in range(rows):
        off = (p // 4) if row % 2 else 0
        for x0 in range(off - p // 2, p, p // 2):
            tone = 1 + r.uniform(-0.12, 0.10)
            xs = slice(max(0, x0), min(p, x0 + p // 2))
            if xs.start >= xs.stop:
                continue
            a[row * rh:(row + 1) * rh, xs, :3] *= tone
            a[row * rh:(row + 1) * rh, xs.start, :3] *= 0.8
        a[row * rh, :, :3] *= 0.72
        if row * rh + 1 < p:
            a[row * rh + 1, :, :3] *= 1.10
    return a


def planks_tex(name, base, p=32, vertical=False, n=4):
    r = rng(name)
    a = surface(name, base, p, lum=0.07, hue=5, speck=0.03, mottle=((8, 0.6), (3, 0.4)))
    step = p // n
    for i in range(n):
        tone = 1 + r.uniform(-0.09, 0.09)
        sl = (slice(None), slice(i * step, (i + 1) * step)) if vertical else (slice(i * step, (i + 1) * step), slice(None))
        a[sl[0], sl[1], :3] *= tone
        line = (slice(None), i * step) if vertical else (i * step, slice(None))
        a[line[0], line[1], :3] *= 0.70
        # grain along the board
        for _ in range(7):
            u, length = r.integers(0, p), r.integers(5, 14)
            v = r.integers(i * step + 1, (i + 1) * step)
            for k in range(length):
                yy, xx = ((u + k) % p, v) if vertical else (v, (u + k) % p)
                a[yy, xx, :3] *= 0.9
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


def item(name, title, model=None):
    w(R + f"models/item/{name}.json", {"parent": model or f"backrooms:block/{name}", "display": scaled_display(1.0)})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    lang[f"block.backrooms.{name}"] = title


def flat_item(name, title, tex):
    """A plant's item: the texture itself, held like a flower."""
    w(R + f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"backrooms:block/{tex}"}})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    lang[f"block.backrooms.{name}"] = title


def stairs(name, title, tex, top=None):
    for kind, parent in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
        w(R + f"models/block/{name}{kind}.json", {"parent": f"minecraft:block/{parent}", "textures": {
            "bottom": f"backrooms:block/{top or tex}", "top": f"backrooms:block/{top or tex}", "side": f"backrooms:block/{tex}"}})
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


def cross(name, title, tex=None):
    w(R + f"models/block/{name}.json", {"parent": "minecraft:block/cross", "textures": {"cross": f"backrooms:block/{tex or name}"}})
    w(R + f"blockstates/{name}.json", {"variants": {"": {"model": f"backrooms:block/{name}"}}})
    flat_item(name, title, tex or name)


# =============================================================== the ground
save("dream_grass_top", turf_top("g", (108, 148, 80)))
save("dream_grass_side", turf_side("g", (108, 148, 80)))
save("dream_dirt", surface("dream_dirt", (126, 94, 66), lum=0.14, hue=8, speck=0.08))
top_side("dream_grass", "Dream Turf", "dream_grass_top", "dream_grass_side", "dream_dirt")
cube("dream_dirt", "Dream Soil")
save("dream_stone", surface("dream_stone", (146, 148, 150), lum=0.14, hue=6, speck=0.09))
cube("dream_stone", "Dream Bedrock")
save("dream_turf_light_top", turf_top("tl", (124, 162, 92)))
save("dream_turf_dark_top", turf_top("td", (84, 118, 66)))
top_side("dream_turf_light", "Light Striped Turf", "dream_turf_light_top", "dream_grass_side", "dream_dirt")
top_side("dream_turf_dark", "Dark Striped Turf", "dream_turf_dark_top", "dream_grass_side", "dream_dirt")
save("dream_cliff", surface("dream_cliff", (176, 172, 164), lum=0.08, hue=4, speck=0.04, mottle=((16, 0.7), (6, 0.3))))
cube("dream_cliff", "Sheer Cliff Stone")

# =============================================================== plaster, roofs, windows
for n, t, c in (("dream_plaster", "White Plaster", (236, 231, 220)), ("dream_plaster_gray", "Grey Plaster", (190, 191, 192)),
                ("dream_plaster_blue", "Blue Plaster", (116, 158, 200)), ("dream_plaster_pink", "Pink Plaster", (224, 170, 182)),
                ("dream_tower", "Blue-Grey Tower Panel", (116, 130, 146)), ("dream_beam", "White Beam", (238, 235, 227))):
    save(n, surface(n, c, lum=0.06, hue=4, speck=0.05, mottle=((10, 0.5), (3, 0.5)), edge=0.04))
    cube(n, t)
for n, t, c in (("dream_roof_gray", "Grey Roof Tile", (98, 100, 106)), ("dream_roof_black", "Black Roof Tile", (44, 44, 50)), ("dream_roof_white", "White Roof Tile", (222, 220, 214))):
    save(n, tile_roof(n, c))
    cube(n, t)
stairs("dream_roof_stairs_gray", "Grey Roof Stairs", "dream_roof_gray")
stairs("dream_roof_stairs_black", "Black Roof Stairs", "dream_roof_black")
stairs("dream_roof_stairs_white", "White Roof Stairs", "dream_roof_white")
a = surface("dream_window_black", (22, 24, 30), lum=0.15, hue=2, speck=0.02)
a[3:9, 3:13, :3] += 22
save("dream_window_black", a)
cube("dream_window_black", "Black Window")

# =============================================================== road, stripe, paths
save("dream_asphalt", surface("dream_asphalt", (72, 73, 76), lum=0.12, hue=5, speck=0.14))
cube("dream_asphalt", "Road Surface")
save("dream_stripe", surface("dream_stripe", (232, 190, 44), lum=0.07, hue=6, speck=0.08))
cube("dream_stripe", "Yellow Stripe")
a = surface("dream_floor_gray", (176, 176, 174), lum=0.06, hue=4, speck=0.05, edge=0.05)
a[15:17, :, :3] *= 0.9
a[:, 15:17, :3] *= 0.9
save("dream_floor_gray", a)
cube("dream_floor_gray", "Walkway Floor")
save("dream_path_blue", surface("dream_path_blue", (92, 150, 206), lum=0.09, hue=6, speck=0.06, mottle=((3, 0.6), (6, 0.4))))
cube("dream_path_blue", "Blue Stream Path")
save("dream_path_dirt", surface("dream_path_dirt", (164, 138, 104), lum=0.12, hue=8, speck=0.10))
cube("dream_path_dirt", "Packed Path")

# =============================================================== the wooden room
save("dream_oak_panel", planks_tex("dream_oak_panel", (176, 134, 84), vertical=True))
cube("dream_oak_panel", "Oak Wall Panel")
save("dream_oak_floor", planks_tex("dream_oak_floor", (150, 108, 68)))
cube("dream_oak_floor", "Oak Floorboards")
save("dream_trim_blue", surface("dream_trim_blue", (74, 108, 184), lum=0.07, hue=5, speck=0.04, edge=0.05))
cube("dream_trim_blue", "Cornflower Trim")

# =============================================================== soft things
save("dream_curtain", planks_tex("dream_curtain", (240, 238, 234), vertical=True, n=8))
cube("dream_curtain", "Curtain")
save("dream_sofa", surface("dream_sofa", (92, 140, 78), lum=0.16, hue=8, speck=0.10, mottle=((2, 0.6), (4, 0.4))))
cube("dream_sofa", "Moss Sofa")
save("dream_seat", surface("dream_seat", (146, 78, 58), lum=0.12, hue=7, speck=0.08))
stairs("dream_seat_stairs", "Carriage Seat", "dream_seat")

# =============================================================== plants (16 px, drawn blade by blade)
def plant(name, painter, seed=0):
    r = np.random.default_rng(sum(ord(c) for c in name) + seed)
    a = np.zeros((16, 16, 4))
    painter(a, r)
    save(name, a)


def px(a, x, y, col, jitter=6, r=None):
    if 0 <= x < 16 and 0 <= y < 16:
        c = np.array(col, float) + (r.normal(0, jitter, 3) if r is not None else 0)
        a[y, x, :3] = c
        a[y, x, 3] = 255


def blades(a, r, count, tall, base=(80, 124, 62), tip=(132, 166, 92)):
    for _ in range(count):
        x = r.integers(0, 16)
        hgt = r.integers(max(3, tall - 5), tall + 1)
        lean = r.choice([-1, 0, 0, 1])
        for k in range(hgt):
            t = k / max(1, hgt - 1)
            col = np.array(base) * (1 - t) + np.array(tip) * t
            px(a, x + int(lean * k / 4), 15 - k, col, 7, r)


plant("dream_short_grass", lambda a, r: blades(a, r, 14, 8), 1)
plant("dream_tall_grass", lambda a, r: blades(a, r, 18, 16, (76, 118, 58), (140, 170, 92)), 2)


def stem(a, r, x, top, col=(84, 140, 60)):
    for y in range(top, 16):
        px(a, x + (1 if y % 5 == 0 and y > top + 4 else 0), y, col, 5, r)
    for lx, ly in ((x - 2, 12), (x + 2, 10)):
        px(a, lx, ly, col, 5, r)
        px(a, lx + (1 if lx > x else -1) * 0, ly - 1, (110, 168, 76), 5, r)


def poppy(a, r):
    stem(a, r, 8, 7)
    for dx in range(-3, 4):
        for dy in range(-3, 4):
            if dx * dx + dy * dy <= 10:
                px(a, 8 + dx, 5 + dy, (206, 52, 40), 14, r)
    for dx, dy in ((0, 0), (1, 0), (0, 1), (-1, 0)):
        px(a, 8 + dx, 5 + dy, (40, 24, 28), 4, r)


plant("dream_poppy", poppy, 3)


def cornflower(a, r):
    stem(a, r, 7, 6, (92, 146, 70))
    for ang in range(0, 360, 36):
        for rad in (2.5, 3.4):
            x, y = int(round(7 + np.cos(np.radians(ang)) * rad)), int(round(5 + np.sin(np.radians(ang)) * rad))
            px(a, x, y, (84, 122, 214) if rad < 3 else (110, 150, 232), 10, r)
    px(a, 7, 5, (150, 90, 170), 5, r)
    px(a, 8, 5, (60, 60, 140), 5, r)


plant("dream_cornflower", cornflower, 4)


def wildflower(a, r):
    for bx, by in ((4, 9), (9, 6), (12, 10)):
        stem(a, r, bx, by + 1)
        for dx, dy in ((0, 0), (-1, 0), (1, 0), (0, -1), (0, 1)):
            px(a, bx + dx, by + dy, (244, 212, 64), 12, r)
        px(a, bx, by, (210, 140, 40), 4, r)


plant("dream_wildflower", wildflower, 5)


def dreambloom(a, r):
    stem(a, r, 8, 5, (96, 150, 118))
    for cx_, cy_, c in ((8, 4, (206, 160, 226)), (5, 7, (232, 180, 216)), (11, 7, (190, 170, 236))):
        for dx in range(-2, 3):
            for dy in range(-1, 3):
                if abs(dx) + max(0, dy - 1) <= 2 and not (dy == 2 and abs(dx) > 1):
                    px(a, cx_ + dx, cy_ + dy, c, 9, r)
        px(a, cx_, cy_ + 3, (252, 238, 200), 3, r)


plant("dream_dreambloom", dreambloom, 6)
cross("dream_short_grass", "Dream Grass")
cross("dream_tall_grass", "Tall Dream Grass")
cross("dream_poppy", "Field Poppy")
cross("dream_cornflower", "Meadow Cornflower")
cross("dream_wildflower", "Yellow Wildflower")
cross("dream_dreambloom", "Dreambloom")

# =============================================================== dreamwood
def bark(name):
    r = rng(name)
    a = surface(name, (170, 140, 132), lum=0.10, hue=5, speck=0.04, mottle=((2, 0.3), (6, 0.7)))
    for x in range(32):
        a[:, x, :3] *= 1 + 0.16 * np.sin(x * 0.9 + 1.7) + 0.06 * r.standard_normal()
    for _ in range(26):
        x, y, h = r.integers(0, 32), r.integers(0, 32), r.integers(4, 11)
        for k in range(h):
            a[(y + k) % 32, x, :3] *= 0.72
    return a


def rings(name, base):
    r = rng(name)
    a = surface(name, base, lum=0.05, hue=4, speck=0.02)
    yy, xx = np.mgrid[0:32, 0:32]
    d = np.hypot(xx - 15.5, yy - 15.5)
    a[..., :3] *= (1 + 0.10 * np.sin(d * 1.1))[..., None]
    a[d < 1.6, :3] *= 0.8
    a[0, :, :3] *= 0.85
    a[:, 0, :3] *= 0.85
    return a


save("dream_log_side", bark("dream_log_side"))
save("dream_log_end", rings("dream_log_end", (216, 186, 156)))
a = surface("dream_stripped_log_side", (214, 184, 156), lum=0.08, hue=5, speck=0.03, mottle=((8, 0.5), (3, 0.5)))
for x in range(32):
    a[:, x, :3] *= 1 + 0.07 * np.sin(x * 0.8)
save("dream_stripped_log_side", a)
save("dream_stripped_log_end", rings("dream_stripped_log_end", (222, 192, 162)))
save("dream_planks", planks_tex("dream_planks", (214, 182, 150)))
w(R + "models/block/dream_log.json", {"parent": "minecraft:block/cube_column", "textures": {"end": "backrooms:block/dream_log_end", "side": "backrooms:block/dream_log_side"}})
w(R + "models/block/dream_stripped_log.json", {"parent": "minecraft:block/cube_column", "textures": {"end": "backrooms:block/dream_stripped_log_end", "side": "backrooms:block/dream_stripped_log_side"}})
for n, t in (("dream_log", "Dreamwood Log"), ("dream_stripped_log", "Stripped Dreamwood Log")):
    w(R + f"blockstates/{n}.json", {"variants": {"axis=y": {"model": f"backrooms:block/{n}"}, "axis=x": {"model": f"backrooms:block/{n}", "x": 90, "y": 90},
                                                 "axis=z": {"model": f"backrooms:block/{n}", "x": 90}}})
    item(n, t)
cube("dream_planks", "Dreamwood Planks")
stairs("dream_wood_stairs", "Dreamwood Stairs", "dream_planks")
# slab
for kind, parent in (("", "slab"), ("_top", "slab_top")):
    w(R + f"models/block/dream_wood_slab{kind}.json", {"parent": f"minecraft:block/{parent}", "textures": {
        "bottom": "backrooms:block/dream_planks", "top": "backrooms:block/dream_planks", "side": "backrooms:block/dream_planks"}})
w(R + "blockstates/dream_wood_slab.json", {"variants": {"type=bottom": {"model": "backrooms:block/dream_wood_slab"}, "type=top": {"model": "backrooms:block/dream_wood_slab_top"},
                                                         "type=double": {"model": "backrooms:block/dream_planks"}}})
item("dream_wood_slab", "Dreamwood Slab")
# fence
w(R + "models/block/dream_wood_fence_post.json", {"parent": "minecraft:block/fence_post", "textures": {"texture": "backrooms:block/dream_planks"}})
w(R + "models/block/dream_wood_fence_side.json", {"parent": "minecraft:block/fence_side", "textures": {"texture": "backrooms:block/dream_planks"}})
w(R + "models/block/dream_wood_fence_inventory.json", {"parent": "minecraft:block/fence_inventory", "textures": {"texture": "backrooms:block/dream_planks"}})
w(R + "blockstates/dream_wood_fence.json", {"multipart": [
    {"apply": {"model": "backrooms:block/dream_wood_fence_post"}},
    {"when": {"north": "true"}, "apply": {"model": "backrooms:block/dream_wood_fence_side", "uvlock": True}},
    {"when": {"east": "true"}, "apply": {"model": "backrooms:block/dream_wood_fence_side", "y": 90, "uvlock": True}},
    {"when": {"south": "true"}, "apply": {"model": "backrooms:block/dream_wood_fence_side", "y": 180, "uvlock": True}},
    {"when": {"west": "true"}, "apply": {"model": "backrooms:block/dream_wood_fence_side", "y": 270, "uvlock": True}}]})
item("dream_wood_fence", "Dreamwood Fence", "backrooms:block/dream_wood_fence_inventory")


# leaves: pale green clumps with gaps and a few blossoms
def leaves():
    r = rng("dream_leaves")
    a = surface("dream_leaves", (106, 148, 84), lum=0.2, hue=8, speck=0.12, mottle=((2, 0.5), (4, 0.5)))
    hole = layers(r, 32, ((2, 0.6), (3, 0.4))) + r.normal(0, 0.25, (32, 32))
    a[hole > 0.62, 3] = 0
    s = r.random((32, 32))
    blossom = (s > 0.975) & (a[..., 3] > 0)
    a[blossom, :3] = np.array([238, 190, 206]) + r.normal(0, 8, (int(blossom.sum()), 3))
    return a


save("dream_leaves", leaves())
cube("dream_leaves", "Dreamwood Leaves")


def sapling(a, r):
    for k in range(9):
        px(a, 8, 15 - k, (140, 108, 96), 5, r)
    for cx_, cy_ in ((8, 4), (5, 6), (11, 6), (8, 8), (4, 9), (12, 9)):
        for dx in range(-2, 3):
            for dy in range(-1, 2):
                if abs(dx) + abs(dy) <= 2:
                    px(a, cx_ + dx, cy_ + dy, (108, 150, 84), 10, r)
    px(a, 6, 5, (238, 190, 206), 4, r)


plant("dream_sapling", sapling, 7)
cross("dream_sapling", "Dreamwood Sapling")

# =============================================================== railings (a pane with an open-work texture: rail, balusters)
def railing():
    r = rng("dream_railing")
    a = np.zeros((16, 16, 4))
    metal = np.array([200, 202, 204], float)
    for x in range(16):
        for y in (0, 1, 2):          # the top rail
            a[y, x, :3] = metal * (1.08 - 0.07 * y) + r.normal(0, 4, 3)
            a[y, x, 3] = 255
        for y in (9, 10):            # the mid rail
            a[y, x, :3] = metal * 0.94 + r.normal(0, 4, 3)
            a[y, x, 3] = 255
    for x in (1, 4, 7, 10, 13):      # balusters
        for y in range(3, 16):
            a[y, x, :3] = metal * 0.88 + r.normal(0, 4, 3)
            a[y, x, 3] = 255
    for y in (13, 14, 15):           # the foot
        for x in range(16):
            a[y, x, :3] = metal * 0.80 + r.normal(0, 4, 3)
            a[y, x, 3] = 255
    return a


save("dream_railing", railing())
edge = np.zeros((16, 16, 4))
edge[..., :3] = (200, 202, 204)
edge[..., 3] = 255
save("dream_railing_top", edge)
for part in ("post", "side", "side_alt", "noside", "noside_alt"):
    w(R + f"models/block/dream_railing_{part}.json", {"parent": f"minecraft:block/template_glass_pane_{part}", "textures": {
        "pane": "backrooms:block/dream_railing", "edge": "backrooms:block/dream_railing_top"}})
w(R + "blockstates/dream_railing.json", {"multipart": [
    {"apply": {"model": "backrooms:block/dream_railing_post"}},
    {"when": {"north": "true"}, "apply": {"model": "backrooms:block/dream_railing_side"}},
    {"when": {"east": "true"}, "apply": {"model": "backrooms:block/dream_railing_side", "y": 90}},
    {"when": {"south": "true"}, "apply": {"model": "backrooms:block/dream_railing_side_alt"}},
    {"when": {"west": "true"}, "apply": {"model": "backrooms:block/dream_railing_side_alt", "y": 90}},
    {"when": {"north": "false"}, "apply": {"model": "backrooms:block/dream_railing_noside"}},
    {"when": {"east": "false"}, "apply": {"model": "backrooms:block/dream_railing_noside_alt"}},
    {"when": {"south": "false"}, "apply": {"model": "backrooms:block/dream_railing_noside_alt", "y": 90}},
    {"when": {"west": "false"}, "apply": {"model": "backrooms:block/dream_railing_noside", "y": 270}}]})
w(R + "models/item/dream_railing.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "backrooms:block/dream_railing"}})
w(R + "items/dream_railing.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/dream_railing"}})
lang["block.backrooms.dream_railing"] = "Walkway Railing"

# =============================================================== lights
save("dream_lamp_metal", surface("dream_lamp_metal", (150, 118, 80), p=16, lum=0.14, hue=6, speck=0.08))
glow = surface("dream_lamp_glass", (255, 232, 168), p=16, lum=0.05, hue=3, speck=0.03)
save("dream_lamp_glass", glow)
a = surface("dream_lamp", (248, 238, 210), lum=0.04, hue=3, speck=0.02, mottle=((6, 1.0),))
a[:2, :, :3] *= 0.9
a[-2:, :, :3] *= 0.9
a[:, :2, :3] *= 0.9
a[:, -2:, :3] *= 0.9
save("dream_lamp", a)
cube("dream_lamp", "Daylight Panel")
a = surface("dream_glow_green", (196, 230, 168), lum=0.06, hue=4, speck=0.03, mottle=((6, 1.0),))
a[:2, :, :3] *= 0.88
a[-2:, :, :3] *= 0.88
a[:, :2, :3] *= 0.88
a[:, -2:, :3] *= 0.88
save("dream_glow_green", a)
cube("dream_glow_green", "Green Glow Panel")


def el(x0, y0, z0, x1, y1, z1, tex, emit=0):
    face = {"texture": f"#{tex}"}
    e = {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": {f: dict(face, uv=[0, 0, 16, 16]) for f in ("north", "south", "east", "west", "up", "down")}}
    if emit:
        e["light_emission"] = emit
    return e


def lamp_model(name, elements):
    w(R + f"models/block/{name}.json", {"textures": {"particle": "backrooms:block/dream_lamp_metal", "metal": "backrooms:block/dream_lamp_metal",
                                                       "glass": "backrooms:block/dream_lamp_glass"}, "elements": elements})
    w(R + f"blockstates/{name}.json", {"variants": {f"facing={f}": {"model": f"backrooms:block/{name}"} for f in ("north", "south", "east", "west")}})
    item(name, {"dream_hanging_lamp": "Hanging Lamp", "dream_post_lamp": "Lamp Post Head", "dream_strip_light": "Strip Light"}[name])


lamp_model("dream_hanging_lamp", [el(7.5, 12, 7.5, 8.5, 16, 8.5, "metal"), el(5, 11, 5, 11, 12, 11, "metal"), el(5.5, 5.5, 5.5, 10.5, 11, 10.5, "glass", 15),
                                  el(5, 4.5, 5, 11, 5.5, 11, "metal")])
lamp_model("dream_post_lamp", [el(6, 0, 6, 10, 3, 10, "metal"), el(4.5, 3, 4.5, 11.5, 11, 11.5, "glass", 15), el(4, 11, 4, 12, 12, 12, "metal"), el(6, 12, 6, 10, 14, 10, "metal")])
lamp_model("dream_strip_light", [el(1, 14, 5, 15, 16, 11, "metal"), el(2, 13, 6, 14, 14, 10, "glass", 15)])

D0 = "src/main/resources/data/"

# a soft warm breeze: gently filtered noise swelling slowly, with a faint low chord underneath; loops (cross-faded ends). Never heard by ear.
import os, subprocess, tempfile, wave
_SR = 32000
_OUT = R + "sounds/ambient/dreamworld/"
os.makedirs(_OUT, exist_ok=True)
_r = np.random.default_rng(88)
_n = _SR * 30
_t = np.arange(_n) / _SR


def _filt(x, lo, hi):
    X = np.fft.rfft(x)
    f = np.fft.rfftfreq(len(x), 1 / _SR)
    return np.fft.irfft(X / (1 + (lo / np.maximum(f, 1)) ** 2) / (1 + (f / hi) ** 4), len(x))


_breeze = _filt(_r.standard_normal(_n), 120, 700) * (0.5 + 0.5 * np.sin(2 * np.pi * _t / 15 + 1) ** 2)
_breeze += 0.5 * _filt(_r.standard_normal(_n), 300, 1400) * (0.3 + 0.7 * np.sin(2 * np.pi * _t / 10) ** 2) * 0.4
_pad = sum(np.sin(2 * np.pi * f * _t + i) * a for i, (f, a) in enumerate(((110, 1.0), (164.8, 0.6), (220, 0.5), (277.2, 0.25)))) * (0.5 + 0.5 * np.sin(2 * np.pi * _t / 30))
_breeze = _breeze / np.max(np.abs(_breeze)) * 0.8 + _pad / np.max(np.abs(_pad)) * 0.12
_f = _SR * 3
_breeze[:_f] = _breeze[:_f] * np.linspace(0, 1, _f) + _breeze[-_f:] * np.linspace(1, 0, _f)
_breeze = _breeze[:-_f]
_breeze = _breeze / np.max(np.abs(_breeze)) * 0.6
with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as _fh:
    _p = _fh.name
with wave.open(_p, "wb") as _wv:
    _wv.setnchannels(1)
    _wv.setsampwidth(2)
    _wv.setframerate(_SR)
    _wv.writeframes((_breeze * 32767).astype(np.int16).tobytes())
subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", _p, "-c:a", "libvorbis", "-q:a", "5", _OUT + "breeze.ogg"], check=True)
os.remove(_p)
_S = R + "sounds.json"
_d = json.load(open(_S))
_d["ambient.backrooms.dreamworld.breeze"] = {"subtitle": "subtitles.backrooms.dreamworld.breeze", "sounds": [{"name": "backrooms:ambient/dreamworld/breeze", "stream": True, "attenuation_distance": 48}]}
json.dump(_d, open(_S, "w"), indent=1)
lang["subtitles.backrooms.dreamworld.breeze"] = "Soft breeze"

# a sheet of paper lying in the grass (the Dreamworld's papers; take it to read it)
_r = rng("dream_paper")
_a = np.zeros((16, 16, 4), dtype=np.float32)
_a[..., :3] = (236, 230, 214)
_a[..., 3] = 255
_a[..., :3] *= 1 + 0.03 * _r.standard_normal((16, 16, 1))
for _y in range(3, 14, 2):
    _a[_y, 3:13, :3] = (150, 146, 140)
save("dream_paper", _a)
w(R + "models/block/dream_paper.json", {"textures": {"particle": "backrooms:block/dream_paper", "p": "backrooms:block/dream_paper"}, "elements": [
    {"from": [3, 0, 2], "to": [13, 0.4, 14], "faces": {"up": {"texture": "#p", "uv": [3, 2, 13, 14]}, "down": {"texture": "#p", "uv": [3, 2, 13, 14]},
                                                       "north": {"texture": "#p", "uv": [0, 0, 1, 1]}, "south": {"texture": "#p", "uv": [0, 0, 1, 1]},
                                                       "east": {"texture": "#p", "uv": [0, 0, 1, 1]}, "west": {"texture": "#p", "uv": [0, 0, 1, 1]}}}]})
w(R + "blockstates/dream_paper.json", {"variants": {"": {"model": "backrooms:block/dream_paper"}}})
item("dream_paper", "Paper on the Ground")
w(D0 + "backrooms/loot_table/blocks/dream_paper.json", {"type": "minecraft:block", "pools": []})

w(R + "lang/en_us.json", lang)
print("dreamworld assets written")

# =============================================================== data: drops, recipes, tags
D = "src/main/resources/data/"


def drop(name, item=None, count=1, double=False):
    entry = {"type": "minecraft:item", "name": f"backrooms:{item or name}"}
    if double:
        entry["functions"] = [{"function": "minecraft:set_count", "count": 2, "conditions": [{
            "condition": "minecraft:block_state_property", "block": f"backrooms:{name}", "properties": {"type": "double"}}]}]
    w(D + f"backrooms/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [entry],
                                                                                                 "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


for n in ("dream_log", "dream_stripped_log", "dream_planks", "dream_wood_stairs", "dream_wood_fence", "dream_leaves", "dream_sapling", "dream_short_grass",
          "dream_tall_grass", "dream_poppy", "dream_cornflower", "dream_wildflower", "dream_dreambloom"):
    drop(n)
drop("dream_wood_slab", double=True)


def recipe(name, body):
    w(D + f"backrooms/recipe/{name}.json", body)


recipe("dream_planks", {"type": "minecraft:crafting_shapeless", "category": "building", "ingredients": ["backrooms:dream_log"], "result": {"id": "backrooms:dream_planks", "count": 4}})
recipe("dream_planks_stripped", {"type": "minecraft:crafting_shapeless", "category": "building", "ingredients": ["backrooms:dream_stripped_log"], "result": {"id": "backrooms:dream_planks", "count": 4}})
recipe("dream_wood_stairs", {"type": "minecraft:crafting_shaped", "category": "building", "pattern": ["P  ", "PP ", "PPP"], "key": {"P": "backrooms:dream_planks"},
                              "result": {"id": "backrooms:dream_wood_stairs", "count": 4}})
recipe("dream_wood_slab", {"type": "minecraft:crafting_shaped", "category": "building", "pattern": ["PPP"], "key": {"P": "backrooms:dream_planks"},
                            "result": {"id": "backrooms:dream_wood_slab", "count": 6}})
recipe("dream_wood_fence", {"type": "minecraft:crafting_shaped", "category": "building", "pattern": ["PSP", "PSP"], "key": {"P": "backrooms:dream_planks", "S": "minecraft:stick"},
                             "result": {"id": "backrooms:dream_wood_fence", "count": 3}})
tags = {"stairs": ["backrooms:dream_wood_stairs"], "slabs": ["backrooms:dream_wood_slab"]}
for kind, vals in tags.items():
    p = D + f"minecraft/tags/block/{kind}.json"
    cur = json.load(open(p))
    for v in vals:
        if v not in cur["values"]:
            cur["values"].append(v)
    w(p, cur)
for kind, vals in tags.items():
    p = D + f"minecraft/tags/item/{kind}.json"
    cur = json.load(open(p))
    for v in vals:
        if v not in cur["values"]:
            cur["values"].append(v)
    w(p, cur)
w(D + "minecraft/tags/block/fences.json", {"values": ["backrooms:dream_wood_fence"]})
