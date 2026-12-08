#!/usr/bin/env python3
"""Level 94: the town that looks hand-made. Everything here is grainy and soft, like felt, clay and
painted card in a stop-motion set: the lawns (mown in stripes), the roads, the little houses (clapboard
in cream, butter yellow, powder blue, pink and white; shingled roofs; mullioned windows), the picket
fences, the stop signs, the siren poles, the 1930s cars and the milk vans, the fountain of Almond
Water, the water tower, the trees, the floating castle and the mirrored cone it stands on, 1930s-50s
furniture, and the odd door in Level 0 that leads here (and its twin, back).

    python3 tools/make_level94.py
"""
import json

import numpy as np
from PIL import Image, ImageDraw

from modelkit import (BLOCK_DISPLAY, R, ROT, Sheet, box, fill, grain, grid, model, moved, rot, scaled_display, shade_edges, soft_noise,
                      solid, w)

P = 32
import zipfile, glob
_jar = glob.glob(".gradle/loom-cache/minecraftMaven/net/minecraft/minecraft-merged-*/26.3/minecraft-merged-*-26.3.jar")[0]
VANILLA_STAIRS = json.loads(zipfile.ZipFile(_jar).read("assets/minecraft/blockstates/oak_stairs.json"))
BT = R + "textures/block/"
lang = json.load(open(R + "lang/en_us.json"))


def save_tex(name, arr, frames=1, frametime=4):
    Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8)).save(BT + name + ".png")
    if frames > 1:
        w(BT + name + ".png.mcmeta", {"animation": {"frametime": frametime, "interpolate": True}})


def crafted(a, rng, amt=0.22):
    """The hand-made look: felt fibres, a little blotchiness, grain."""
    n = soft_noise(rng, P, 3)
    fib = rng.random((P, P))
    a[..., :3] *= (1 + amt * (n[..., None] - 0.5) + amt * 0.7 * (fib[..., None] - 0.5))
    return a


def tex(name, draw, seed=None):
    rng = np.random.default_rng(seed if seed is not None else abs(hash(name)) % 2 ** 31)
    save_tex(name, draw(rng))


def cube(name, title, tex_all=None, top=None, side=None, bottom=None):
    if tex_all:
        w(R + f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{tex_all}"}})
    else:
        w(R + f"models/block/{name}.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {
            "top": f"backrooms:block/{top}", "side": f"backrooms:block/{side}", "bottom": f"backrooms:block/{bottom}"}})
    w(R + f"blockstates/{name}.json", {"variants": {"": {"model": f"backrooms:block/{name}"}}})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/{name}"}})
    lang[f"block.backrooms.{name}"] = title


# ----------------------------------------------------------------------------- ground

def grass_top(col):
    def d(rng):
        a = fill(col, P)
        a[..., :3] += grain(rng, 26, P)
        blades = rng.random((P, P)) > 0.82
        a[blades, :3] *= 1.18
        return crafted(a, rng, 0.3)
    return d


tex("l94_grass_top", grass_top((104, 158, 72)), 1)
tex("l94_grass_dark_top", grass_top((84, 136, 58)), 2)


def dirt(rng):
    a = fill((122, 94, 64), P)
    a[..., :3] += grain(rng, 28, P)
    return crafted(a, rng, 0.3)


tex("l94_dirt", dirt, 3)
for nm, col, sd in (("l94_grass_side", (104, 158, 72), 4), ("l94_grass_dark_side", (84, 136, 58), 5)):
    def side(rng, col=col):
        # all lawn, the way the mown hills look side-on: a little darker toward the bottom
        y, x = grid(P)
        a = fill(col, P)
        a[..., :3] += grain(rng, 24, P)
        blades = rng.random((P, P)) > 0.82
        a[blades, :3] *= 1.15
        a[..., :3] *= (1.04 - 0.1 * (y / P))[..., None]
        return crafted(a, rng, 0.3)
    tex(nm, side, sd)
cube("l94_grass", "Felt Grass", top="l94_grass_top", side="l94_grass_side", bottom="l94_dirt")
cube("l94_grass_dark", "Felt Grass (Mown Stripe)", top="l94_grass_dark_top", side="l94_grass_dark_side", bottom="l94_dirt")
cube("l94_dirt", "Clay Dirt", tex_all="l94_dirt")


def asphalt(rng):
    a = fill((98, 98, 104), P)
    a[..., :3] += grain(rng, 30, P)
    pebbles = rng.random((P, P)) > 0.9
    a[pebbles, :3] += 26
    return crafted(a, rng, 0.18)


tex("l94_road", asphalt, 6)
cube("l94_road", "Painted Road", tex_all="l94_road")


def sidewalk(rng):
    y, x = grid(P)
    a = fill((204, 198, 184), P)
    a[..., :3] += grain(rng, 18, P)
    a[(x < 1) | (y < 1), :3] *= 0.75
    return crafted(a, rng, 0.15)


tex("l94_sidewalk", sidewalk, 7)
cube("l94_sidewalk", "Card Sidewalk", tex_all="l94_sidewalk")

# ----------------------------------------------------------------------------- houses

SIDING = {"cream": (238, 226, 172), "yellow": (238, 212, 116), "blue": (172, 198, 218), "pink": (234, 186, 180), "white": (234, 234, 226),
          "green": (184, 210, 170)}
for k, (nm, col) in enumerate(SIDING.items()):
    def siding(rng, col=col):
        y, x = grid(P)
        a = fill(col, P)
        a[..., :3] += grain(rng, 14, P)
        a[(y % 8) >= 7, :3] *= 0.78                                        # clapboard shadow lines
        a[(y % 8) < 1, :3] *= 1.05
        return crafted(a, rng, 0.16)
    tex(f"l94_siding_{nm}", siding, 10 + k)
    cube(f"l94_siding_{nm}", f"{nm.title()} Clapboard", tex_all=f"l94_siding_{nm}")


def trim(rng):
    a = fill((244, 242, 236), P)
    a[..., :3] += grain(rng, 12, P)
    return crafted(a, rng, 0.12)


tex("l94_trim", trim, 20)
cube("l94_trim", "White Trim", tex_all="l94_trim")

ROOFS = {"brown": (112, 86, 74), "red": (168, 64, 52), "slate": (88, 92, 104)}
for k, (nm, col) in enumerate(ROOFS.items()):
    def shingles(rng, col=col):
        y, x = grid(P)
        a = fill(col, P)
        a[..., :3] += grain(rng, 18, P)
        row = (y // 6).astype(int)
        off = (row % 2) * 4
        a[(y % 6) >= 5, :3] *= 0.65
        a[(((x + off) % 8) < 1) & ((y % 6) < 5), :3] *= 0.75
        return crafted(a, rng, 0.2)
    tex(f"l94_roof_{nm}", shingles, 30 + k)
    cube(f"l94_roof_{nm}", f"{nm.title()} Shingles", tex_all=f"l94_roof_{nm}")
    # stairs, for gables
    base = f"backrooms:block/l94_roof_{nm}"
    for sh, parent in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
        w(R + f"models/block/l94_roof_{nm}_stairs{sh}.json", {"parent": f"minecraft:block/{parent}", "textures": {"bottom": base, "top": base, "side": base}})
    w(R + f"models/block/l94_roof_{nm}_slab.json", {"parent": "minecraft:block/slab", "textures": {"bottom": base, "top": base, "side": base}})
    w(R + f"models/block/l94_roof_{nm}_slab_top.json", {"parent": "minecraft:block/slab_top", "textures": {"bottom": base, "top": base, "side": base}})
    v = json.loads(json.dumps(VANILLA_STAIRS["variants"]).replace("minecraft:block/oak_stairs", f"backrooms:block/l94_roof_{nm}_stairs"))
    w(R + f"blockstates/l94_roof_{nm}_stairs.json", {"variants": v})
    w(R + f"items/l94_roof_{nm}_stairs.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/l94_roof_{nm}_stairs"}})
    lang[f"block.backrooms.l94_roof_{nm}_stairs"] = f"{nm.title()} Shingle Roof"
    w(R + f"blockstates/l94_roof_{nm}_slab.json", {"variants": {"type=bottom": {"model": f"backrooms:block/l94_roof_{nm}_slab"},
                                                                 "type=top": {"model": f"backrooms:block/l94_roof_{nm}_slab_top"},
                                                                 "type=double": {"model": f"backrooms:block/l94_roof_{nm}"}}})
    w(R + f"items/l94_roof_{nm}_slab.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/l94_roof_{nm}_slab"}})
    lang[f"block.backrooms.l94_roof_{nm}_slab"] = f"{nm.title()} Shingle Slab"


def window(rng):
    y, x = grid(P)
    a = fill((96, 120, 150), P, 120)                                        # old glass: you can see in
    a[..., :3] += grain(rng, 10, P)
    a[((x + y) % 18) < 3, :3] += 60                                        # a glint on the glass
    a[((x + y) % 18) < 3, 3] = 170
    frame = (x < 3) | (x > P - 4) | (y < 3) | (y > P - 4) | (np.abs(x - P / 2) < 1.2) | (np.abs(y - P / 3) < 1) | (np.abs(y - 2 * P / 3) < 1)
    a[frame, :3] = 240 + grain(rng, 8, P)[frame]
    a[frame, 3] = 255
    return crafted(a, rng, 0.1)


tex("l94_window", window, 40)
cube("l94_window", "Mullioned Window", tex_all="l94_window")


def house_door(top):
    def d(rng):
        y, x = grid(P)
        a = fill((134, 82, 58), P)
        a[..., :3] += grain(rng, 16, P)
        a[(x < 2) | (x > P - 3), :3] = 240
        if top:
            a[y < 2, :3] = 240
            win = (np.abs(x - P / 2) < 8) & (y > 6) & (y < 22)
            a[win, :3] = (44, 54, 76)
            a[win & ((np.abs(x - P / 2) < 0.8) | (np.abs(y - 14) < 0.8)), :3] = 240
        else:
            for y0 in (4, 18):
                pnl = (np.abs(x - P / 2) < 9) & (y > y0) & (y < y0 + 10)
                a[pnl, :3] *= 0.85
            a[(np.abs(x - 24) < 1.5) & (np.abs(y - 2) < 1.5), :3] = (210, 180, 90)
        return crafted(a, rng, 0.14)
    return d


tex("l94_house_door_top", house_door(True), 41)
tex("l94_house_door", house_door(False), 42)
cube("l94_house_door", "Front Door", top="l94_trim", side="l94_house_door", bottom="l94_trim")
cube("l94_house_door_top", "Front Door (Top)", top="l94_trim", side="l94_house_door_top", bottom="l94_trim")


def brick(rng):
    y, x = grid(P)
    a = fill((156, 84, 64), P)
    a[..., :3] += grain(rng, 22, P)
    row = (y // 8).astype(int)
    mortar = ((y % 8) >= 7) | ((((x + (row % 2) * 8) % 16) < 1))
    a[mortar, :3] = (196, 188, 172)
    return crafted(a, rng, 0.2)


tex("l94_brick", brick, 43)
cube("l94_brick", "Clay Brick", tex_all="l94_brick")


def stone(col, lines=8):
    def d(rng):
        y, x = grid(P)
        a = fill(col, P)
        a[..., :3] += grain(rng, 18, P)
        row = (y // lines).astype(int)
        a[((y % lines) >= lines - 1) | ((((x + (row % 2) * lines) % (2 * lines)) < 1)), :3] *= 0.8
        return crafted(a, rng, 0.16)
    return d


tex("l94_fountain_stone", stone((216, 214, 206)), 50)
cube("l94_fountain_stone", "Fountain Stone", tex_all="l94_fountain_stone")
tex("l94_castle_wall", stone((236, 232, 222), 16), 51)
cube("l94_castle_wall", "Castle Wall", tex_all="l94_castle_wall")


def castle_window(rng):
    y, x = grid(P)
    a = stone((236, 232, 222), 16)(rng)
    arch = (np.abs(x - P / 2) < 6) & (y > 8) & (y < P - 4) | (np.hypot(x - P / 2, y - 9) < 6)
    a[arch, :3] = (40, 44, 64)
    return a


tex("l94_castle_window", castle_window, 52)
cube("l94_castle_window", "Castle Window", tex_all="l94_castle_window")
tex("l94_castle_roof", lambda rng: (lambda a: a)(stone((178, 52, 46), 6)(rng)), 53)
cube("l94_castle_roof", "Castle Roof", tex_all="l94_castle_roof")


# the King's trial (nightmare rooms) and the castle gate
def trial_wall(rng):
    y, x = grid(P)
    a = stone((88, 92, 84), 8)(rng)
    a[(x * 7 + y * 3) % 23 == 0, :3] *= 0.7                   # damp streaks
    a[:, :, :3] *= 0.9 + 0.1 * np.sin(y / 5.0)[..., None]
    return a


def trial_tile(light):
    def d(rng):
        a = fill((236, 232, 222) if light else (26, 24, 26), P)
        a[..., :3] += grain(rng, 14, P)
        y, x = grid(P)
        a[(y % P == 0) | (x % P == 0), :3] *= 0.8
        return crafted(a, rng, 0.12)
    return d


def trial_floor(rng):
    a = fill((22, 20, 24), P)
    a[..., :3] += grain(rng, 10, P)
    return crafted(a, rng, 0.1)


def trial_pillar(rng):
    a = fill((48, 46, 54), P)
    a[..., :3] += grain(rng, 14, P)
    y, x = grid(P)
    a[(y % 8) == 0, :3] *= 0.7
    return crafted(a, rng, 0.14)


def gate_bars(rng):
    """Iron bars: black-iron uprights and two cross-bars, the gaps see-through."""
    y, x = grid(P)
    a = np.zeros((P, P, 4))
    bar = ((x % 4) < 2) | (y < 2) | (y >= P - 2) | (((y - P // 3) % (P // 3)) < 2)
    a[bar] = (46, 46, 52, 255)
    a[bar, :3] += grain(rng, 18, P)[bar]
    return a


for nm, ttl, fn, sd in (("l94_trial_wall", "Trial Wall", trial_wall, 70), ("l94_trial_white", "Trial Tile (White)", trial_tile(True), 71),
                        ("l94_trial_black", "Trial Tile (Black)", trial_tile(False), 72), ("l94_trial_floor", "Trial Floor", trial_floor, 73),
                        ("l94_trial_pillar", "Trial Pillar", trial_pillar, 74), ("l94_gate_bars", "Castle Gate", gate_bars, 75)):
    tex(nm, fn, sd)
    cube(nm, ttl, tex_all=nm)


def mirror(rng):
    y, x = grid(P)
    t = y / P
    a = fill((0, 0, 0), P)
    a[..., 0] = 104 + 80 * t
    a[..., 1] = 160 + 60 * t
    a[..., 2] = 232 + 18 * t                                               # a reflected blue sky, paler down low
    cloud = soft_noise(rng, P, 4) > 0.62
    a[cloud, :3] = a[cloud, :3] * 0.4 + 150
    sheen = np.abs((x - y) % 24 - 4) < 1.5
    a[sheen, :3] = a[sheen, :3] * 0.5 + 125
    a[..., :3] += grain(rng, 10, P)
    return a


tex("l94_mirror", mirror, 54)
cube("l94_mirror", "Mirrored Panel", tex_all="l94_mirror")


def foam(col):
    """Soft play-centre foam: a bright colour, stitched in squares, a little worn."""
    def d(rng):
        y, x = grid(P)
        a = fill(col, P)
        a[..., :3] += grain(rng, 8, P)
        seam = (x % 16 == 0) | (y % 16 == 0)
        a[seam, :3] *= 0.78
        stitch = ((x % 16 == 1) | (y % 16 == 1)) & ((x + y) % 3 == 0)
        a[stitch, :3] = a[stitch, :3] * 0.7 + 70
        crafted(a, rng, 0.14)
        return a
    return d


for nm, col, sd in (("red", (214, 60, 52), 70), ("blue", (60, 112, 214), 71), ("yellow", (240, 200, 60), 72), ("green", (70, 176, 90), 73)):
    tex(f"l94_foam_{nm}", foam(col), sd)
    cube(f"l94_foam_{nm}", f"{nm.title()} Foam", tex_all=f"l94_foam_{nm}")


def ball_pit(rng):
    a = fill((40, 40, 56), P)
    cols = [(224, 64, 56), (60, 120, 224), (246, 206, 60), (70, 184, 96), (236, 120, 196)]
    for _ in range(26):
        cx, cy, r = rng.integers(0, P), rng.integers(0, P), rng.integers(3, 5)
        c = cols[rng.integers(0, len(cols))]
        yy, xx = grid(P)
        m = ((xx - cx) ** 2 + (yy - cy) ** 2) <= r * r
        a[m, :3] = c
        hl = ((xx - cx + 1) ** 2 + (yy - cy + 1) ** 2) <= 1.2
        a[hl, :3] = np.minimum(255, np.array(c) * 0.6 + 140)
    a[..., :3] += grain(rng, 6, P)
    return a


tex("l94_ball_pit", ball_pit, 74)
cube("l94_ball_pit", "Ball Pit", tex_all="l94_ball_pit")


def mountain(alpha):
    """The transparent mountain: pale blue glass with a faint sheen and panel lines, more or less see-through."""
    def draw(rng):
        a = np.zeros((P, P, 4))
        a[..., 0], a[..., 1], a[..., 2] = 200, 224, 246
        y, x = grid(P)
        sheen = np.abs((x - y) % 16 - 3) < 1.5
        a[sheen, :3] = a[sheen, :3] * 0.6 + 100
        a[..., :3] += grain(rng, 4, P)
        a[..., 3] = alpha
        edge = (x % 16 == 0) | (y % 16 == 0)
        a[edge, 3] = min(255, alpha * 1.6)
        return a
    return draw


for stage, alpha in ((1, 40), (2, 95), (3, 150)):
    tex(f"l94_mountain_{stage}", mountain(alpha), 60 + stage)
w(R + "models/block/l94_mountain_0.json", {"textures": {"particle": "backrooms:block/l94_mountain_3"}})
for stage in (1, 2, 3):
    w(R + f"models/block/l94_mountain_{stage}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/l94_mountain_{stage}"}})
w(R + "blockstates/l94_mountain.json", {"variants": {f"stage={k}": {"model": f"backrooms:block/l94_mountain_{k}"} for k in range(4)}})
w(R + "items/l94_mountain.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/l94_mountain_3"}})
lang["block.backrooms.l94_mountain"] = "Transparent Mountain"


def leaves(rng):
    a = fill((86, 146, 64), P)
    a[..., :3] += grain(rng, 30, P)
    bl = soft_noise(rng, P, 3)
    a[..., :3] *= (0.75 + 0.5 * bl)[..., None]
    return crafted(a, rng, 0.3)


tex("l94_leaves", leaves, 60)
cube("l94_leaves", "Felt Leaves", tex_all="l94_leaves")


def bark(rng):
    y, x = grid(P)
    a = fill((104, 76, 52), P)
    a[..., :3] += grain(rng, 20, P)
    a[(np.sin(x * 0.9 + soft_noise(rng, P)[..., 0] * 0 + y * 0.05) > 0.7), :3] *= 0.8
    return crafted(a, rng, 0.2)


tex("l94_log", bark, 61)
cube("l94_log", "Clay Trunk", tex_all="l94_log")


def tank(rng):
    y, x = grid(P)
    a = fill((236, 238, 240), P)
    a[..., :3] += grain(rng, 12, P)
    a[(x % 16) < 1, :3] *= 0.86
    a[(y % 16) < 1, :3] *= 0.9
    return crafted(a, rng, 0.1)


tex("l94_tank", tank, 62)
cube("l94_tank", "Water Tower Tank", tex_all="l94_tank")


def almond_water(rng_unused):
    frames = []
    rng = np.random.default_rng(70)
    base = soft_noise(rng, P, 4)
    for f in range(8):
        y, x = grid(P)
        ph = f / 8 * 2 * np.pi
        a = fill((238, 228, 204), P, 230)
        a[..., :3] *= (0.9 + 0.08 * np.sin(x / 3 + ph) * np.cos(y / 4 - ph) + 0.04 * base)[..., None]
        a[..., :3] += grain(np.random.default_rng(f), 8, P)
        frames.append(a)
    return np.concatenate(frames, 0)


save_tex("l94_almond_water", almond_water(None), 8, 4)
w(R + "models/block/l94_almond_water.json", {"parent": "minecraft:block/block", "textures": {"t": "backrooms:block/l94_almond_water", "particle": "backrooms:block/l94_almond_water"},
                                              "elements": [box((0, 0, 0), (16, 13, 16), {"up": [0, 0, 16, 16], "down": [0, 0, 16, 16]}, faces=["up", "down"])]})
for e in json.load(open(R + "models/block/l94_almond_water.json"))["elements"]:
    pass
w(R + "blockstates/l94_almond_water.json", {"variants": {"": {"model": "backrooms:block/l94_almond_water"}}})
w(R + "items/l94_almond_water.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/l94_almond_water"}})
lang["block.backrooms.l94_almond_water"] = "Fountain of Almond Water"

# ----------------------------------------------------------------------------- shaped things on one sheet each

T = Sheet("l94_things", grid=8, px=32)


def c(key, col, **kw):
    return T.cell(key, solid(col, kw.get("amt", 16), kw.get("edge", 0.15), felt=kw.get("felt", 0.25), spots=kw.get("spots")))


white = c("white", (240, 238, 232))
wood = c("wood", (128, 86, 56))
darkwood = c("darkwood", (86, 56, 38))
pole = c("pole", (110, 84, 60), felt=0.35)
grey = c("grey", (128, 130, 134))
black = c("black", (36, 34, 34))
chrome = c("chrome", (206, 210, 214), amt=24, edge=0.25)
glass = T.cell("glass", lambda f, rng, p: (lambda a: (a.__setitem__((slice(None), slice(None), 3), 150), a)[1])(solid((150, 190, 210), 10, 0.2)(f, rng, p)))
tyre = T.cell("tyre", lambda f, rng, p: (lambda y, x: (lambda a: (a.__setitem__(((np.hypot(x - p / 2, y - p / 2) > p * 0.3) & (np.hypot(x - p / 2, y - p / 2) < p * 0.42), slice(0, 3)), 232), a)[1])(fill((30, 30, 30), p)))(*grid(p)))
red = c("red", (196, 36, 32))
fountain_c = c("fountain", (216, 214, 206))
brass = c("brass", (188, 150, 70), amt=20, edge=0.25)


def sign_face(f, rng, p):
    y, x = grid(p)
    a = fill((200, 34, 30), p)
    a[..., :3] += grain(rng, 12, p)
    ring = (np.maximum(np.abs(x - p / 2 + 0.5), np.abs(y - p / 2 + 0.5)) > p / 2 - 2.5)
    a[ring, :3] = 240
    img = Image.new("L", (p * 4, p * 4))
    d = ImageDraw.Draw(img)
    # S T O P in blocky strokes
    s = p * 4
    xs = [s * 0.12, s * 0.32, s * 0.52, s * 0.72]
    t, b = s * 0.4, s * 0.62
    wd = s * 0.16
    lw = max(2, int(s * 0.035))
    x0 = xs[0]
    d.line([(x0 + wd, t), (x0, t), (x0, (t + b) / 2), (x0 + wd, (t + b) / 2), (x0 + wd, b), (x0, b)], fill=255, width=lw)
    x0 = xs[1]
    d.line([(x0, t), (x0 + wd, t)], fill=255, width=lw)
    d.line([(x0 + wd / 2, t), (x0 + wd / 2, b)], fill=255, width=lw)
    x0 = xs[2]
    d.rectangle([x0, t, x0 + wd, b], outline=255, width=lw)
    x0 = xs[3]
    d.line([(x0, b), (x0, t), (x0 + wd, t), (x0 + wd, (t + b) / 2), (x0, (t + b) / 2)], fill=255, width=lw)
    m = np.asarray(img.resize((p, p), Image.BILINEAR), float) > 90
    a[m, :3] = 240
    return a


stop = T.cell("stop", sign_face)


def horn(f, rng, p):
    y, x = grid(p)
    a = fill((176, 178, 170), p)
    a[..., :3] += grain(rng, 12, p)
    r = np.hypot(x - p / 2, y - p / 2)
    a[r < p * 0.38, :3] = 60
    a[r < p * 0.12, :3] = 30
    return a


hornf = T.cell("horn", horn)
CAR = {"maroon": (122, 30, 38), "green": (40, 84, 58), "cream": (226, 214, 176), "black": (40, 40, 44), "blue": (52, 74, 118)}
carc = {k: c("car_" + k, v, amt=12, edge=0.2, felt=0.15) for k, v in CAR.items()}


def van_side(f, rng, p):
    y, x = grid(p)
    a = fill((242, 240, 232), p)
    a[..., :3] += grain(rng, 10, p)
    a[(y > p * 0.72) & (y < p * 0.8), :3] = (70, 120, 180)                # a blue stripe
    bottle = ((np.abs(x - p / 2) < p * 0.12) & (y > p * 0.3) & (y < p * 0.66)) | ((np.abs(x - p / 2) < p * 0.05) & (y > p * 0.2) & (y < p * 0.32))
    a[bottle, :3] = (250, 250, 248)
    a[bottle & ((np.abs(np.abs(x - p / 2) - p * 0.12) < 1) | (np.abs(y - p * 0.66) < 1)), :3] = (70, 120, 180)
    alm = (((x - p / 2) / (p * 0.07)) ** 2 + ((y - p * 0.5) / (p * 0.045)) ** 2) < 1
    a[alm, :3] = (170, 116, 70)
    return shade_edges(a, 0.15, p)


vanside = T.cell("van_side", van_side)
fabric_floral = T.cell("floral", lambda f, rng, p: (lambda a, y, x: (a.__setitem__(((np.sin(x * 0.7) * np.sin(y * 0.7) > 0.75), slice(0, 3)), (204, 104, 110)), a)[1])(
    solid((122, 150, 132), 14, 0.15, felt=0.4)(f, rng, p), *grid(p)))
sofa_c = c("sofa", (174, 92, 70), felt=0.4)
cloth = T.cell("cloth", lambda f, rng, p: (lambda a, y, x: (a.__setitem__(((((x // 4) + (y // 4)) % 2) == 0, slice(0, 3)), (204, 60, 60)), a)[1])(
    solid((240, 236, 226), 8, 0.1)(f, rng, p), *grid(p)))


def radio_face(f, rng, p):
    y, x = grid(p)
    a = fill((120, 78, 46), p)
    a[..., :3] += grain(rng, 14, p)
    spk = (np.abs(x - p / 2) < p * 0.32) & (y > p * 0.12) & (y < p * 0.6)
    a[spk, :3] = (196, 170, 120)
    a[spk & ((x.astype(int) % 4) < 1), :3] = (110, 76, 46)
    dial = np.hypot(x - p / 2, y - p * 0.78) < p * 0.1
    a[dial, :3] = (230, 210, 150)
    return a


radio = T.cell("radio", radio_face)
fridge = c("fridge", (238, 240, 236), amt=8, edge=0.25, felt=0.1)
shade_c = c("lampshade", (236, 214, 170), felt=0.3)


def door94(f, rng, p):
    y, x = grid(p)
    a = fill((146, 206, 182), p)                                            # a mint-green painted door
    a[..., :3] += grain(rng, 14, p)
    for y0 in (p * 0.55, p * 0.78):
        pnl = (np.abs(x - p / 2) < p * 0.32) & (y > y0) & (y < y0 + p * 0.16)
        a[pnl, :3] *= 0.86
    port = np.hypot(x - p / 2, y - p * 0.28) < p * 0.17
    a[port, :3] = (120, 170, 210)
    a[np.abs(np.hypot(x - p / 2, y - p * 0.28) - p * 0.17) < 1.2, :3] = (200, 160, 70)
    a[np.hypot(x - p * 0.8, y - p * 0.62) < 1.6, :3] = (210, 170, 80)
    return crafted(a, rng, 0.16)


door_c = T.cell("door94", door94)
milk_c = c("milkcrate", (220, 220, 214))
T.save()

# --- picket fence: along x (axis=x); the blockstate turns it for z
els = [box((0, 6, 7.25), (16, 7.5, 8.25), white), box((0, 11, 7.25), (16, 12.5, 8.25), white)]
for px in (1.5, 6.25, 11):
    els += [box((px, 0, 7.5), (px + 3.5, 14, 8.75), white), box((px + 0.75, 14, 7.5), (px + 2.75, 15.5, 8.75), white)]
model("l94_picket_fence", T, els)
w(R + "blockstates/l94_picket_fence.json", {"variants": {"axis=x": {"model": "backrooms:block/l94_picket_fence"},
                                                          "axis=z": {"model": "backrooms:block/l94_picket_fence", "y": 90}}})
w(R + "items/l94_picket_fence.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/l94_picket_fence"}})
lang["block.backrooms.l94_picket_fence"] = "Picket Fence"


def facing_block(name, title, els, disp_scale=1.0):
    m = model(name, T, els)
    v = {}
    for f, y in ROT.items():
        d = {"model": m}
        if y:
            d["y"] = y
        v[f"facing={f}"] = d
    w(R + f"blockstates/{name}.json", {"variants": v})
    w(R + f"models/item/{name}.json", {"parent": m, "display": scaled_display(disp_scale)})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    lang[f"block.backrooms.{name}"] = title


# --- stop sign
facing_block("l94_stop_sign", "Stop Sign", [box((7.4, 0, 7.4), (8.6, 22, 8.6), grey),
                                           box((3.5, 22, 7.6), (12.5, 31, 8.4), {"north": stop, "south": grey, "east": red, "west": red, "up": red, "down": red}),
                                           box((4.75, 20.75, 7.6), (11.25, 22, 8.4), red), box((4.75, 31, 7.6), (11.25, 32, 8.4), red)], 0.6)

# --- siren pole: a wooden pole with a cluster of horn speakers at the top
els = [box((6.5, 0, 6.5), (9.5, 30, 9.5), pole), box((3, 26, 7.25), (13, 27, 8.75), darkwood)]
for dx, face in ((-1, "west"), (1, "east")):
    x0 = 8 + dx * 5
    els.append(box((min(x0, x0 + dx * 4), 26.5, 6), (max(x0, x0 + dx * 4), 30.5, 10), {face: hornf, "north": grey, "south": grey, "up": grey, "down": grey,
                                                                                      ("east" if face == "west" else "west"): grey}))
els.append(box((5.5, 30, 5.5), (10.5, 32, 10.5), {"north": hornf, "south": hornf, "east": grey, "west": grey, "up": grey, "down": grey}))
els.append(box((6, 14, 9.5), (10, 18, 11), grey))                          # the junction box
facing_block("l94_siren_pole", "Siren Pole", els, 0.5)

# --- 1930s cars: long hood, sweeping fenders, running boards, a spare on the back (3 blocks long, along z)


def car_els(body):
    e = []
    e.append(box((3, 3, -14), (13, 8.5, 26), body))                        # the body
    e.append(box((4, 8.5, -12.5), (12, 10.5, 2), body))                    # the long hood
    e.append(box((3.5, 8.5, 2), (12.5, 16, 18), {"north": glass, "south": glass, "east": glass, "west": glass, "up": body, "down": body}))  # the cabin
    e.append(box((3.25, 15.5, 2.5), (12.75, 17, 18.5), body))              # the roof
    e.append(box((2, 2.5, -9), (14, 3.25, 22), black))                     # running boards
    for z0 in (-11, 18):                                                   # fenders over the wheels
        e.append(box((1.5, 4, z0), (3.5, 8, z0 + 6), body))
        e.append(box((12.5, 4, z0), (14.5, 8, z0 + 6), body))
    for z0 in (-10, 19):                                                   # wheels with whitewalls
        e.append(box((1.75, 0, z0), (3.25, 5, z0 + 5), {"east": tyre, "west": tyre, "north": black, "south": black, "up": black, "down": black}))
        e.append(box((12.75, 0, z0), (14.25, 5, z0 + 5), {"east": tyre, "west": tyre, "north": black, "south": black, "up": black, "down": black}))
    e.append(box((5, 3.5, -15), (11, 8, -14), chrome))                     # the grille
    for x0 in (3, 11):
        e.append(box((x0, 8, -14.5), (x0 + 2, 10, -12.5), chrome))         # headlamps
    e.append(box((5.5, 4, 26), (10.5, 9, 27.5), {"south": tyre, "north": black, "east": black, "west": black, "up": black, "down": black}))   # the spare
    e.append(box((3, 2.5, -15.5), (13, 3.5, -14.5), chrome))               # bumpers
    e.append(box((3, 2.5, 26), (13, 3.5, 26.5), chrome))
    return e


# (the cars and the milk van are full size now: see make_level94_vehicles.py)


# --- the milk van: a tall rounded box with Almond Milk painted on the side, crates of bottles in the back
def van_els():
    e = [box((2.5, 3, -12), (13.5, 9, 2), white),                          # the snub nose and cab
         box((3, 9, -9), (13, 16, 2), {"north": glass, "east": glass, "west": glass, "south": white, "up": white, "down": white}),
         box((2.5, 3, 2), (13.5, 20, 26), {"east": vanside, "west": vanside, "north": white, "south": white, "up": white, "down": white}),
         box((2, 2.5, -10), (14, 3.25, 24), black)]
    for z0 in (-9, 19):
        e.append(box((1.75, 0, z0), (3.25, 5, z0 + 5), {"east": tyre, "west": tyre, "north": black, "south": black, "up": black, "down": black}))
        e.append(box((12.75, 0, z0), (14.25, 5, z0 + 5), {"east": tyre, "west": tyre, "north": black, "south": black, "up": black, "down": black}))
    e.append(box((4.5, 4, -12.75), (11.5, 8, -12), chrome))
    e.append(box((3.5, 3.5, 26), (12.5, 18, 26.25), {"south": milk_c}))   # the open back, crates showing
    return e




# --- the fountain's spout: a little fluted finial, with Almond Water spilling from it
facing_block("l94_fountain_spout", "Fountain Spout", [box((6, 0, 6), (10, 8, 10), fountain_c), box((4.5, 8, 4.5), (11.5, 9.5, 11.5), fountain_c),
                                                       box((7, 9.5, 7), (9, 13, 9), fountain_c), box((6.5, 13, 6.5), (9.5, 14, 9.5), brass)], 0.8)
# --- the water tower's legs: plain posts
model("l94_post", T, [box((6, 0, 6), (10, 16, 10), grey)])
w(R + "blockstates/l94_post.json", {"variants": {"": {"model": "backrooms:block/l94_post"}}})
w(R + "items/l94_post.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/l94_post"}})
lang["block.backrooms.l94_post"] = "Painted Post"

# --- 1930s-50s furniture
facing_block("l94_armchair", "Wingback Armchair", [
    box((2, 2, 2), (14, 7, 14), fabric_floral), box((2, 7, 11), (14, 19, 14), fabric_floral),
    box((1, 7, 3), (3.5, 12, 14), fabric_floral), box((12.5, 7, 3), (15, 12, 14), fabric_floral),
    box((1, 15, 11), (3.5, 19, 14.5), fabric_floral), box((12.5, 15, 11), (15, 19, 14.5), fabric_floral)]
    + [box((x, 0, z), (x + 1.5, 2, z + 1.5), darkwood) for x, z in ((2.5, 2.5), (12, 2.5), (2.5, 12), (12, 12))], 0.8)
facing_block("l94_sofa", "Davenport Sofa", [
    box((-6, 2, 2), (22, 7, 14), sofa_c), box((-6, 7, 11), (22, 17, 14), sofa_c),
    box((-7, 2, 2), (-4, 12, 14), sofa_c), box((20, 2, 2), (23, 12, 14), sofa_c)]
    + [box((x, 0, z), (x + 1.5, 2, z + 1.5), darkwood) for x, z in ((-6, 2.5), (20.5, 2.5), (-6, 12), (20.5, 12))], 0.6)
facing_block("l94_radio", "Console Radio", [
    box((2, 0, 4), (14, 15, 12), {"north": radio, "south": wood, "east": wood, "west": wood, "up": wood, "down": wood}),
    box((3, 15, 4.5), (13, 17, 11.5), wood), box((5, 17, 5), (11, 18.5, 11), wood)], 0.8)
facing_block("l94_icebox", "Rounded Refrigerator", [
    box((2, 0, 2), (14, 22, 14), fridge), box((2.5, 22, 2.5), (13.5, 23.5, 13.5), fridge),
    box((11, 12, 1.5), (12.5, 17, 2), chrome), box((2, 1, 1.75), (14, 2, 2), chrome)], 0.6)
facing_block("l94_round_table", "Dinette Table", [
    box((1, 11, 1), (15, 12.5, 15), cloth), box((2, 9.5, 2), (14, 11, 14), cloth),
    box((7, 0, 7), (9, 11, 9), chrome), box((4, 0, 4), (12, 1, 12), chrome)], 0.8)
facing_block("l94_standing_lamp", "Fringed Lamp", [
    box((5, 0, 5), (11, 1, 11), brass), box((7.5, 1, 7.5), (8.5, 22, 8.5), brass),
    box((3.5, 20, 3.5), (12.5, 28, 12.5), shade_c), box((3, 19, 3), (13, 20, 13), shade_c)], 0.6)

# --- the odd door: mint green, round porthole window, in a white frame; two blocks tall
facing_block("l94_door", "Door to Motion", [
    box((1, 0, 13.5), (15, 31, 15.25), {"north": door_c, "south": door_c, "east": white, "west": white, "up": white, "down": white}),
    box((0, 0, 13), (1, 32, 16), white), box((15, 0, 13), (16, 32, 16), white), box((0, 31, 13), (16, 32, 16), white),
    box((11.5, 13.5, 12.5), (13, 15, 13.5), brass)], 0.5)

w(R + "lang/en_us.json", lang)
print("level 94 assets done")
