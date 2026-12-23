#!/usr/bin/env python3
"""Level 0's furnished rooms: the lived-in furniture, wall pieces and door frames of the homey rooms
(a piano room, a dining room, a laundry and storeroom, a lounge, a conference room and a red-carpet hall).

Every piece is made of boxes on one swatch sheet, like the stray furniture (make_level0_props.py), and
every piece can be crafted (recipes) and mined (it drops itself).

    python3 tools/make_level0_home.py
"""
import json
import os

import numpy as np

from modelkit import (R, ROT, Sheet, box, fill, grain, grid, model, rot, scaled_display, shade_edges, soft_noise, solid, w)

D = "src/main/resources/data/"
S = Sheet("level0_home", grid=8, px=32)


def c(key, col, amt=12, edge=0.15, **kw):
    return S.cell(key, solid(col, amt, edge, **kw))


# --------------------------------------------------------------------------- swatches
oak = c("oak", (168, 118, 70), 14, 0.18)
oak_dark = c("oak_dark", (98, 62, 40), 12, 0.18)
oak_edge = c("oak_edge", (120, 82, 50), 10, 0.1)
ebony = c("ebony", (30, 28, 30), 6, 0.2)
ivory = c("ivory", (230, 224, 204), 8, 0.2)
brass = c("brass", (196, 156, 62), 14, 0.2)
steel = c("steel", (150, 152, 154), 10, 0.2)
rubber = c("rubber", (30, 30, 32), 6, 0.3)
enamel = c("enamel", (224, 222, 212), 8, 0.2)
plaster = c("plaster", (222, 206, 172), 12, 0.12)
hearth = c("hearth", (112, 102, 94), 16, 0.15)
red = c("red", (140, 36, 40), 14, 0.15, felt=0.3)
red_dark = c("red_dark", (96, 24, 28), 12, 0.15, felt=0.3)
navy = c("navy", (36, 50, 88), 12, 0.15, felt=0.3)
wicker_in = c("wicker_in", (70, 48, 28), 10, 0.1)
barrel_edge = c("barrel_edge", (104, 72, 44), 10, 0.1)
safe_body = c("safe_body", (38, 40, 46), 8, 0.2)
plank = c("plank", (176, 146, 100), 16, 0.2)
frame_gold = c("frame_gold", (176, 140, 56), 14, 0.2)
frame_dark = c("frame_dark", (60, 38, 26), 10, 0.2)
mint = c("mint", (178, 214, 196), 8, 0.2)
patch_a = c("patch_a", (150, 104, 62), 14, 0.2)
patch_b = c("patch_b", (118, 130, 96), 14, 0.2)
patch_c = c("patch_c", (176, 70, 56), 14, 0.2)
patch_d = c("patch_d", (222, 206, 160), 14, 0.2)
cream = c("cream", (236, 226, 198), 10, 0.15)


def piano_front(f, rng, p):
    y, x = grid(p)
    a = fill((30, 28, 30), p)
    a[..., :3] += grain(rng, 6, p)
    a[(y > p * 0.62) & (y < p * 0.9) & (x > 3) & (x < p - 3), :3] = (46, 40, 38)         # a panel on the front
    a[(y > p * 0.62) & (y < p * 0.9) & ((x == 3) | (x == p - 4)), :3] = (14, 12, 12)
    a[(y > p * 0.1) & (y < p * 0.14) & (x > 3) & (x < p - 3), :3] = (60, 56, 56)           # the sheen under the lid
    return shade_edges(a, 0.2, p)


def keys_top(f, rng, p):
    y, x = grid(p)
    a = fill((232, 226, 206), p)
    a[..., :3] += grain(rng, 5, p)
    a[(x % (p / 7)) < 1, :3] = (120, 114, 100)                                          # the gaps between keys
    for k in range(7):
        if k % 7 in (2, 6):
            continue
        cx = (k + 1) * p / 7
        a[(y < p * 0.62) & (np.abs(x - cx) < p / 22 + 0.6), :3] = (24, 22, 24)               # the black keys
    return shade_edges(a, 0.15, p)


def keys_front(f, rng, p):
    y, x = grid(p)
    a = fill((232, 226, 206), p)
    a[..., :3] += grain(rng, 5, p)
    a[(x % (p / 7)) < 1, :3] = (130, 124, 110)
    return a


def red_cushion(f, rng, p):
    y, x = grid(p)
    a = fill((140, 36, 40), p)
    a[..., :3] *= (1 + 0.12 * soft_noise(rng, p, 2)[..., None] - 0.06)
    for cx in (p * 0.25, p * 0.75):                                                     # buttoned cushions
        a[(np.abs(x - cx) < 1.2) & (np.abs(y - p * 0.5) < 1.2), :3] = (70, 12, 16)
    a[(np.abs(x - p * 0.5) < 0.7), :3] = (90, 20, 24)
    return shade_edges(a, 0.2, p)


def navy_cushion(f, rng, p):
    y, x = grid(p)
    a = fill((36, 50, 88), p)
    a[..., :3] *= (1 + 0.12 * soft_noise(rng, p, 2)[..., None] - 0.06)
    a[(np.abs(y - p * 0.5) < 0.7), :3] = (24, 34, 64)
    return shade_edges(a, 0.2, p)


def books(f, rng, p):
    y, x = grid(p)
    a = fill((84, 56, 36), p)
    cols = [(150, 40, 40), (40, 80, 120), (60, 110, 60), (170, 140, 60), (110, 60, 110), (200, 190, 160), (60, 50, 44), (140, 90, 50)]
    for row in range(4):
        y0 = int(row * p / 4) + 1
        h = int(p / 4) - 2
        r2 = np.random.default_rng(row * 13 + 5)
        xx = 2
        while xx < p - 2:
            wd = 2 + int(r2.integers(0, 3))
            col = cols[int(r2.integers(0, len(cols)))]
            hh = h - int(r2.integers(0, 3))
            a[y0 + (h - hh):y0 + h, xx:min(p - 2, xx + wd), :3] = col
            xx += wd
        a[y0 + h:y0 + h + 1, :, :3] = (60, 40, 26)                                      # the shelf
    a[:, :2, :3] = (70, 46, 30)
    a[:, p - 2:, :3] = (70, 46, 30)
    a[..., :3] += grain(rng, 8, p)
    return a


def washer_front(f, rng, p):
    y, x = grid(p)
    a = fill((224, 222, 212), p)
    a[..., :3] += grain(rng, 6, p)
    cx, cy = p / 2, p * 0.58
    d = np.hypot(x - cx, y - cy)
    a[d < p * 0.32, :3] = (170, 172, 172)                                                # the door ring
    a[d < p * 0.26, :3] = (46, 60, 76)                                                   # the porthole
    a[(d < p * 0.2) & (y < cy), :3] = (70, 92, 110)
    a[(y < p * 0.2), :3] = (206, 204, 196)                                               # the control strip
    a[(y < p * 0.2) & (np.abs(x - p * 0.3) < 2) & (y > p * 0.06) & (y < p * 0.14), :3] = (60, 60, 60)
    a[(y < p * 0.2) & (np.abs(x - p * 0.7) < 3) & (y > p * 0.06) & (y < p * 0.14), :3] = (90, 150, 90)
    return shade_edges(a, 0.2, p)


def wicker(f, rng, p):
    y, x = grid(p)
    a = fill((184, 142, 82), p)
    wave = ((x + (y // 3 % 2) * 3) % 6 < 3).astype(float)
    a[..., :3] *= (0.84 + 0.2 * wave)[..., None]
    a[(y % 3) < 1, :3] *= 0.8
    a[..., :3] += grain(rng, 10, p)
    return shade_edges(a, 0.15, p)


def barrel(f, rng, p):
    y, x = grid(p)
    a = fill((124, 88, 54), p)
    a[..., :3] *= (0.9 + 0.1 * np.sin(x / p * 28 + soft_noise(rng, p) * 2))[..., None]    # staves
    a[..., :3] += grain(rng, 10, p)
    for hy in (p * 0.12, p * 0.38, p * 0.62, p * 0.88):
        a[np.abs(y - hy) < 1.3, :3] = (56, 56, 60)                                       # the hoops
    return shade_edges(a, 0.12, p)


def tyre_side(f, rng, p):
    y, x = grid(p)
    a = fill((28, 28, 30), p)
    a[..., :3] += grain(rng, 6, p)
    a[(x % 4) < 1, :3] = (18, 18, 20)                                                    # the tread
    return a


def safe_front(f, rng, p):
    y, x = grid(p)
    a = fill((38, 40, 46), p)
    a[..., :3] += grain(rng, 6, p)
    a[(y > 3) & (y < p - 3) & (x > 3) & (x < p - 3), :3] = (46, 48, 56)
    d = np.hypot(x - p * 0.5, y - p * 0.45)
    a[d < p * 0.17, :3] = (150, 152, 154)                                                # the dial
    a[d < p * 0.12, :3] = (90, 92, 96)
    a[(np.abs(x - p * 0.5) < 0.8) & (y < p * 0.45), :3] = (230, 230, 230)
    a[(np.abs(x - p * 0.8) < 1.2) & (y > p * 0.4) & (y < p * 0.6), :3] = (190, 156, 70)       # the handle
    return shade_edges(a, 0.2, p)


def rug(f, rng, p):
    y, x = grid(p)
    a = fill((120, 28, 34), p)
    a[..., :3] *= (1 + 0.15 * soft_noise(rng, p, 2)[..., None] - 0.07)
    m = ((np.abs(((x + y) % 8) - 4) + np.abs(((x - y) % 8) - 4)) < 4)
    a[m, :3] = (200, 160, 80)
    a[(np.abs(x - p / 2) < 2) & (np.abs(y - p / 2) < 2), :3] = (34, 44, 80)
    return a


def fire(f, rng, p):
    y, x = grid(p)
    a = fill((22, 14, 10), p)
    n = soft_noise(rng, p, 3)
    flame = (y > p * 0.45 + n * p * 0.3)
    a[flame, :3] = np.stack([np.full((p, p), 255), 110 + 110 * (y / p), 30 + 0 * y], -1)[flame]
    a[y > p * 0.88, :3] = (70, 36, 22)
    return a


def plaster_arch(f, rng, p):
    y, x = grid(p)
    a = fill((222, 206, 172), p)
    a[..., :3] += grain(rng, 10, p)
    a[(x < 2) | (x > p - 3), :3] *= 0.9
    return shade_edges(a, 0.1, p)


def planks_tex(f, rng, p):
    y, x = grid(p)
    a = fill((176, 146, 100), p)
    a[..., :3] *= (0.92 + 0.08 * np.sin(y / p * 20 + soft_noise(rng, p) * 3))[..., None]
    a[..., :3] += grain(rng, 14, p)
    a[(np.abs(x - p * 0.3) < 0.8) & (np.abs(y - p * 0.6) < 1.5), :3] = (92, 66, 40)        # a knot
    return shade_edges(a, 0.2, p)


def spoke(f, rng, p):
    a = solid((120, 84, 52), 14, 0.2)(f, rng, p)
    return a


# the paintings (six canvases)
def art(kind):
    def draw(f, rng, p):
        y, x = grid(p)
        a = fill((120, 110, 90), p)
        if kind == 0:                                                                    # a landscape: sky, hills, sun
            a[..., :3] = np.stack([150 + 70 * (1 - y / p), 180 + 50 * (1 - y / p), 220 - 20 * (y / p)], -1)
            hill = p * 0.62 + np.sin(x / p * 6) * p * 0.07
            a[y > hill, :3] = (80, 120, 60)
            hill2 = p * 0.78 + np.sin(x / p * 9 + 2) * p * 0.05
            a[y > hill2, :3] = (56, 92, 44)
            a[np.hypot(x - p * 0.75, y - p * 0.25) < p * 0.1, :3] = (250, 230, 140)
        elif kind == 1:                                                                  # a dark portrait
            a[..., :3] = (40, 28, 20)
            a[np.hypot((x - p * 0.5) / 0.7, y - p * 0.38) < p * 0.22, :3] = (214, 180, 150)
            a[(y > p * 0.62) & (np.abs(x - p * 0.5) < p * 0.34 + (y - p * 0.62) * 0.4), :3] = (24, 22, 26)
            a[(y > p * 0.62) & (np.abs(x - p * 0.5) < p * 0.06), :3] = (210, 200, 190)
            a[(np.abs(y - p * 0.36) < 1) & ((np.abs(x - p * 0.43) < 1.4) | (np.abs(x - p * 0.57) < 1.4)), :3] = (30, 24, 20)
        elif kind == 2:                                                                  # the sea
            a[..., :3] = np.stack([120 + 60 * (1 - y / p), 140 + 50 * (1 - y / p), 160 + 40 * (1 - y / p)], -1)
            a[y > p * 0.55, :3] = (50, 80, 110)
            a[(y > p * 0.55) & (np.sin(x / p * 20 + y * 0.8) > 0.6), :3] = (90, 120, 150)
            a[(np.abs(x - p * 0.35) < 1) & (y > p * 0.3) & (y < p * 0.55), :3] = (60, 50, 44)
            a[(y > p * 0.3) & (y < p * 0.52) & (x > p * 0.35) & (x < p * 0.35 + (y - p * 0.3) * 0.9), :3] = (232, 226, 210)
        elif kind == 3:                                                                  # abstract blocks
            a[..., :3] = (216, 206, 180)
            a[(x < p * 0.45) & (y < p * 0.55), :3] = (190, 60, 50)
            a[(x > p * 0.4) & (y > p * 0.4) & (x < p * 0.85) & (y < p * 0.85), :3] = (40, 70, 130)
            a[(x < p * 0.35) & (y > p * 0.6), :3] = (230, 190, 70)
            a[(np.abs(x - p * 0.6) < 1) & (y < p * 0.45), :3] = (30, 30, 30)
        elif kind == 4:                                                                  # a still life
            a[..., :3] = (96, 74, 54)
            a[y > p * 0.68, :3] = (136, 98, 62)
            a[np.hypot(x - p * 0.38, y - p * 0.6) < p * 0.12, :3] = (190, 40, 36)
            a[np.hypot(x - p * 0.58, y - p * 0.62) < p * 0.1, :3] = (220, 190, 70)
            a[(np.abs(x - p * 0.78) < p * 0.07) & (y > p * 0.4) & (y < p * 0.7), :3] = (70, 110, 130)
        else:                                                                            # a red sunset behind black trees
            a[..., :3] = np.stack([220 - 40 * (y / p), 80 + 90 * (1 - y / p), 40 + 30 * (1 - y / p)], -1)
            a[np.hypot(x - p * 0.5, y - p * 0.55) < p * 0.14, :3] = (255, 220, 120)
            a[y > p * 0.78, :3] = (30, 20, 20)
            for tx, th in ((0.18, 0.5), (0.3, 0.38), (0.82, 0.46)):
                a[(np.abs(x - p * tx) < 1) & (y > p * th), :3] = (24, 16, 16)
                a[np.hypot(x - p * tx, y - p * th) < p * 0.07, :3] = (24, 16, 16)
        a[..., :3] += grain(rng, 8, p)
        return shade_edges(a, 0.15, p)
    return draw


ART = [S.cell(f"art{i}", art(i)) for i in range(6)]
pf = S.cell("piano_front", piano_front)
kt = S.cell("keys_top", keys_top)
kf = S.cell("keys_front", keys_front)
rc = S.cell("red_cushion", red_cushion)
nc = S.cell("navy_cushion", navy_cushion)
bks = S.cell("books", books)
wf = S.cell("washer_front", washer_front)
wk = S.cell("wicker", wicker)
brl = S.cell("barrel", barrel)
tys = S.cell("tyre_side", tyre_side)
sf = S.cell("safe_front", safe_front)
rg = S.cell("rug", rug)
fr = S.cell("fire", fire)
pa = S.cell("plaster_arch", plaster_arch)
pk = S.cell("planks", planks_tex)
spoke = S.cell("spoke", spoke)

# --- the Level 0 update stage 3: eight more pieces (a waiting room's chairs and water cooler, a radiator, a bentwood chair, an octagonal table,
# a cabinet-desk, a wardrobe, a wall TV). New swatches go after the old ones so the old models keep their places on the sheet.
def static_tv(f, rng, p):
    a = fill((120, 120, 124), p)
    a[..., :3] += rng.normal(0, 46, (p, p, 1))
    a[::3, :, :3] *= 0.8
    return shade_edges(a, 0.1, p)


def cooler_front(f, rng, p):
    y, x = grid(p)
    a = fill((226, 226, 220), p)
    a[..., :3] += grain(rng, 6, p)
    a[(y > p * 0.32) & (y < p * 0.42) & (x > p * 0.3) & (x < p * 0.45), :3] = (60, 110, 190)       # the cold tap
    a[(y > p * 0.32) & (y < p * 0.42) & (x > p * 0.55) & (x < p * 0.7), :3] = (190, 70, 60)        # the warm tap
    a[(y > p * 0.5) & (y < p * 0.56) & (x > p * 0.3) & (x < p * 0.7), :3] = (150, 150, 150)        # the drip tray
    return shade_edges(a, 0.2, p)


def desk_front(f, rng, p):
    y, x = grid(p)
    a = fill((98, 62, 40), p)
    a[..., :3] += grain(rng, 10, p)
    for y0 in (0.1, 0.38, 0.66):                                                                    # three drawers
        a[(y > p * y0) & (y < p * (y0 + 0.24)) & (x > 2) & (x < p - 3), :3] = (122, 80, 52)
        a[(y > p * (y0 + 0.1)) & (y < p * (y0 + 0.14)) & (x > p * 0.42) & (x < p * 0.58), :3] = (196, 156, 62)
    return shade_edges(a, 0.2, p)


def wardrobe_front(f, rng, p):
    y, x = grid(p)
    a = fill((70, 44, 30), p)
    a[..., :3] += grain(rng, 10, p)
    a[(y > 2) & (y < p - 3) & (x > 2) & (x < p / 2 - 1), :3] = (88, 56, 38)                          # two doors
    a[(y > 2) & (y < p - 3) & (x > p / 2 + 1) & (x < p - 3), :3] = (88, 56, 38)
    a[(y > p * 0.45) & (y < p * 0.55) & ((np.abs(x - p * 0.45) < 1.5) | (np.abs(x - p * 0.55) < 1.5)), :3] = (196, 156, 62)
    return shade_edges(a, 0.2, p)


def radiator_front(f, rng, p):
    y, x = grid(p)
    a = fill((214, 210, 200), p)
    a[..., :3] += grain(rng, 5, p)
    a[(x % 4) == 0, :3] *= 0.78                                                                      # the fins
    return shade_edges(a, 0.15, p)


vinyl = c("vinyl", (44, 98, 104), 10, 0.2)
vinyl_dark = c("vinyl_dark", (30, 70, 76), 10, 0.2)
bottle = c("bottle", (140, 190, 226), 8, 0.2)
bent = c("bent", (52, 34, 26), 8, 0.2)
tvs = S.cell("static_tv", static_tv)
cf = S.cell("cooler_front", cooler_front)
dsf = S.cell("desk_front", desk_front)
wdf = S.cell("wardrobe_front", wardrobe_front)
rdf = S.cell("radiator_front", radiator_front)


# --- the Level 0 update, new areas (20 Dec): mannequins, a chandelier, a monitor rack, a folding chair, a floor decal. [DEFAULT] looks from the reference photos.
def rack_front(f, rng, p):
    y, x = grid(p)
    a = fill((28, 28, 32), p)
    a[..., :3] += grain(rng, 5, p)
    for yy, xx, col in ((0.08, 0.08, (150, 220, 160)), (0.08, 0.55, (230, 235, 240)), (0.4, 0.08, (160, 190, 230)), (0.4, 0.55, (150, 220, 160))):
        a[(y > p * yy) & (y < p * (yy + 0.26)) & (x > p * xx) & (x < p * (xx + 0.37)), :3] = col                      # a small screen
    a[(y > p * 0.74) & (y < p * 0.8) & (x > p * 0.1) & (x < p * 0.9), :3] = (70, 70, 74)                                # a VCR slot
    a[(y > p * 0.86) & (y < p * 0.9) & (x > p * 0.7) & (x < p * 0.76), :3] = (210, 60, 50)                              # its red light
    return shade_edges(a, 0.2, p)


manikin = c("manikin", (214, 200, 176), 10, 0.15)
manikin_dark = c("manikin_dark", (176, 162, 138), 10, 0.15)
fold_wood = c("fold_wood", (170, 112, 56), 12, 0.2)
decal_yellow = c("decal_yellow", (226, 196, 52), 8, 0.1)
rkf = S.cell("rack_front", rack_front)
S.save()

# the red carpet (a block of its own) and the leaded window
from PIL import Image  # noqa: E402


def save_tex(name, arr):
    path = R + f"textures/block/{name}.png"
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8)).save(path)


def red_carpet_tex(p=32):
    rng = np.random.default_rng(77)
    y, x = grid(p)
    a = fill((126, 26, 32), p)
    a[..., :3] *= (1 + 0.12 * soft_noise(rng, p, 2)[..., None] - 0.06)
    a[..., :3] += grain(rng, 10, p)
    m = ((np.abs(((x + y) % 16) - 8) + np.abs(((x - y) % 16) - 8)) < 3)
    a[m, :3] = (150, 40, 44)
    a[(x < 1) | (y < 1), :3] *= 0.9
    return a


def window_tex(p=32):
    rng = np.random.default_rng(78)
    y, x = grid(p)
    a = fill((176, 206, 196), p, 110)                                                    # tinted, see-through glass
    a[..., :3] += grain(rng, 8, p)
    d1 = (np.abs(((x + y) % 8) - 4) < 0.8) | (np.abs(((x - y) % 8) - 4) < 0.8)
    a[d1] = (58, 58, 52, 255)                                                           # the lead lattice
    a[(x < 3) | (x > p - 4) | (y < 3) | (y > p - 4)] = (112, 76, 46, 255)                  # the wooden frame
    return a


save_tex("home_red_carpet", red_carpet_tex())
save_tex("home_leaded_window", window_tex())
w(R + "models/block/home_red_carpet.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "backrooms:block/home_red_carpet"}})
w(R + "models/block/home_leaded_window.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "backrooms:block/home_leaded_window"}})
w(R + "blockstates/home_red_carpet.json", {"variants": {"": {"model": "backrooms:block/home_red_carpet"}}})
w(R + "blockstates/home_leaded_window.json", {"variants": {"": {"model": "backrooms:block/home_leaded_window"}}})
for n in ("home_red_carpet", "home_leaded_window"):
    w(R + f"models/item/{n}.json", {"parent": f"backrooms:block/{n}"})
    w(R + f"items/{n}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{n}"}})


# --------------------------------------------------------------------------- the pieces (north-facing: the front is toward -z, the back against the wall)
def faces(front=None, side=None, top=None, back=None, bottom=None):
    side = side or front
    return {"north": front, "south": back or side, "east": side, "west": side, "up": top or side, "down": bottom or side}


def b(f, t, tex, **kw):
    return box(f, t, tex if isinstance(tex, dict) else faces(tex), **kw)


def piano():
    return [b((0, 8, 6), (16, 20, 16), faces(pf, ebony, ebony)),
            b((0, 0, 6), (16, 8, 16), faces(pf, ebony, ebony)),
            b((1, 8.5, 2.5), (15, 10.5, 6), faces(kf, ebony, kt)),
            b((0, 8, 2.5), (1, 11, 6), ebony), b((15, 8, 2.5), (16, 11, 6), ebony),
            b((0, 0, 3), (2, 8, 6), ebony), b((14, 0, 3), (16, 8, 6), ebony),
            b((7, 0.5, 3), (9, 1.5, 5), brass), b((3, 20, 7), (13, 20.4, 15), ebony)]


def piano_stool():
    els = [b((4, 8, 4), (12, 10, 12), faces(rc, red_dark, rc))]
    for x0, z0 in ((4.5, 4.5), (10, 4.5), (4.5, 10), (10, 10)):
        els.append(b((x0, 0, z0), (x0 + 1.5, 8, z0 + 1.5), oak_dark))
    return els


def dining_table():
    els = [b((0, 12, 0), (16, 14, 16), {"up": oak, "down": oak_dark, "north": oak_edge, "south": oak_edge, "east": oak_edge, "west": oak_edge})]
    for x0, z0 in ((1, 1), (13, 1), (1, 13), (13, 13)):
        els.append(b((x0, 0, z0), (x0 + 2, 12, z0 + 2), oak_dark))
    return els


def dining_chair():
    els = [b((3, 8, 3), (13, 9.5, 13), {"up": oak, "down": oak_dark, "north": oak_edge, "south": oak_edge, "east": oak_edge, "west": oak_edge})]
    for x0, z0 in ((3, 3), (11.5, 3), (3, 11.5), (11.5, 11.5)):
        els.append(b((x0, 0, z0), (x0 + 1.5, 8, z0 + 1.5), oak_dark))
    els += [b((3, 9.5, 11.5), (4.5, 21, 13), oak_dark), b((11.5, 9.5, 11.5), (13, 21, 13), oak_dark),
            b((4.5, 15, 11.8), (11.5, 17, 12.7), oak), b((4.5, 18.5, 11.8), (11.5, 20.5, 12.7), oak)]
    return els


def sofa():
    return [b((0, 0, 3), (16, 6, 16), red_dark), b((0, 6, 3), (16, 9, 14), faces(rc, red, red)),
            b((0, 6, 12), (16, 18, 16), faces(rc, red, red))]


def armchair():
    return [b((0, 0, 2), (16, 6, 16), red_dark), b((3, 6, 3), (13, 9, 14), faces(rc, red, red)),
            b((0, 6, 12), (16, 19, 16), faces(rc, red, red)),
            b((0, 6, 3), (3, 12, 16), faces(red, red, red)), b((13, 6, 3), (16, 12, 16), faces(red, red, red))]


def navy_chair():
    return [b((7.5, 0.5, 2), (8.5, 1.5, 14), rubber), b((2, 0.5, 7.5), (14, 1.5, 8.5), rubber),
            b((7.25, 1.5, 7.25), (8.75, 8, 8.75), steel),
            b((2.5, 8, 2.5), (13.5, 10, 13.5), faces(nc, navy, navy)),
            b((3, 10, 12.5), (13, 22, 14.5), faces(nc, navy, navy)),
            b((2, 10, 4), (3, 13, 11), rubber), b((13, 10, 4), (14, 13, 11), rubber)]


def coffee_table():
    els = [b((1, 6, 1), (15, 8, 15), {"up": oak_dark, "down": oak_dark, "north": oak_edge, "south": oak_edge, "east": oak_edge, "west": oak_edge})]
    for x0, z0 in ((1.5, 1.5), (12.5, 1.5), (1.5, 12.5), (12.5, 12.5)):
        els.append(b((x0, 0, z0), (x0 + 2, 6, z0 + 2), oak_dark))
    return els


def bookshelf():
    return [b((0, 0, 2), (16, 16, 16), faces(bks, oak_dark, oak)), b((-0.3, 15.5, 1.7), (16.3, 16.3, 16), oak_dark)]


def washing_machine():
    return [b((1, 0, 2), (15, 15, 15), faces(wf, enamel, enamel)), b((1, 0, 1.5), (15, 1, 2), steel)]


def wicker_basket():
    return [b((3, 0, 3), (13, 1, 13), wicker_in), b((3, 1, 3), (13, 9, 4), wk), b((3, 1, 12), (13, 9, 13), wk),
            b((3, 1, 4), (4, 9, 12), wk), b((12, 1, 4), (13, 9, 12), wk), b((2.6, 8.6, 2.6), (13.4, 9.6, 3.6), oak),
            b((2.6, 8.6, 12.4), (13.4, 9.6, 13.4), oak)]


def barrel_model():
    return [b((3, 0, 5), (13, 15, 11), brl), b((5, 0, 3), (11, 15, 13), brl),
            b((4.1, 0, 4.1), (11.9, 15, 11.9), brl) | {"rotation": rot("y", 45, [8, 0, 8])}]


def easel(art_i):
    els = [b((3, 0, 4), (4.5, 17, 5.5), oak_dark), b((11.5, 0, 4), (13, 17, 5.5), oak_dark),
           b((7.5, 0, 10), (8.5, 15, 11.5), oak_dark) | {"rotation": rot("x", 22.5, [8, 15, 10])},
           b((3, 4, 5.5), (13, 5.2, 7), oak_dark),
           b((3.5, 5.2, 3.2), (12.5, 17, 4.2), faces(frame_dark, frame_dark, frame_dark)),
           b((4.2, 6, 3), (11.8, 16, 3.3), {"north": ART[art_i], "south": ART[art_i], "east": frame_dark, "west": frame_dark, "up": frame_dark, "down": frame_dark})]
    return els


def bench():
    els = [b((0, 7, 4), (16, 9, 12), {"up": oak, "down": oak_dark, "north": oak_edge, "south": oak_edge, "east": oak_edge, "west": oak_edge})]
    for x0 in (1, 13):
        els.append(b((x0, 0, 5), (x0 + 2, 7, 11), oak_dark))
    return els


def safe():
    return [b((1, 0, 1), (15, 13, 15), faces(sf, safe_body, safe_body)), b((1, 0, 0.5), (15, 1, 1), rubber)]


def tyre():
    return [b((1, 0, 1), (15, 6, 4), faces(tys, tys, rubber)), b((1, 0, 12), (15, 6, 15), faces(tys, tys, rubber)),
            b((1, 0, 4), (4, 6, 12), faces(tys, tys, rubber)), b((12, 0, 4), (15, 6, 12), faces(tys, tys, rubber)),
            b((2.2, 0, 2.2), (4.6, 6, 4.6), tys) | {"rotation": rot("y", 45, [3.4, 0, 3.4])},
            b((11.4, 0, 2.2), (13.8, 6, 4.6), tys) | {"rotation": rot("y", 45, [12.6, 0, 3.4])}]


def wheel():
    els = [b((0, 0, 14), (16, 1.6, 16), spoke), b((0, 14.4, 14), (16, 16, 16), spoke),
           b((0, 1.6, 14), (1.6, 14.4, 16), spoke), b((14.4, 1.6, 14), (16, 14.4, 16), spoke),
           b((6.5, 6.5, 13.5), (9.5, 9.5, 16.5), brass),
           b((7.4, 1.6, 14.6), (8.6, 14.4, 15.4), spoke), b((1.6, 7.4, 14.6), (14.4, 8.6, 15.4), spoke)]
    for sgn in (1, -1):
        els.append(b((7.4, -1, 14.6), (8.6, 17, 15.4), spoke) | {"rotation": rot("z", 45 * sgn, [8, 8, 15])})
    return els


def planks():
    els = []
    for i, x0 in enumerate((2, 6, 10)):
        els.append(b((x0, 0, 11), (x0 + 3.4, 17, 11.9), faces(pk, plank, plank)) | {"rotation": rot("x", -12 - 4 * i, [x0 + 1.7, 0, 16])})
    return els


def rug_model():
    return [b((0, 0, 0), (16, 0.6, 16), {"up": rg, "down": rg, "north": rg, "south": rg, "east": rg, "west": rg})]


def painting(art_i):
    t = {"north": ART[art_i], "south": frame_dark, "east": frame_gold, "west": frame_gold, "up": frame_gold, "down": frame_gold}
    return [b((1.5, 2.5, 14.4), (14.5, 14.5, 16), {"north": frame_gold, "south": frame_dark, "east": frame_gold, "west": frame_gold, "up": frame_gold, "down": frame_gold}),
            b((3, 4, 14), (13, 13, 14.5), {"north": ART[art_i], "south": ART[art_i], "east": frame_dark, "west": frame_dark, "up": frame_dark, "down": frame_dark})]


def fireplace():
    return [b((0, 0, 7), (3, 14, 16), faces(pa, plaster, plaster)), b((13, 0, 7), (16, 14, 16), faces(pa, plaster, plaster)),
            b((3, 11, 7), (13, 14, 16), faces(pa, plaster, plaster)),
            b((3, 9, 7), (5, 11, 16), faces(pa, plaster, plaster)), b((11, 9, 7), (13, 11, 16), faces(pa, plaster, plaster)),
            b((3, 0, 13), (13, 9, 16), faces(fr, hearth, hearth), light=12), b((5, 9, 13), (11, 11, 16), faces(fr, hearth, hearth)),
            b((-0.5, 14, 6), (16.5, 15.5, 16), faces(plaster, plaster, oak_dark)),
            b((1, 15.5, 10), (15, 32, 16), faces(pa, plaster, plaster)),
            b((0, 0, 2), (16, 1.5, 7), faces(hearth, hearth, hearth)),
            b((6, 15.5, 8.5), (7.4, 21, 9.9), faces(cream, cream, cream)), b((6.3, 21, 8.8), (7.1, 22, 9.6), faces(brass, brass, brass), light=14)]


def red_wall_pillar():                                                                   # (unused placeholder to keep the numbering stable)
    return []


def frame_part(kind, part):
    """A doorway's casing, on both faces of the wall: jambs, a lintel on the top piece, and (carved) an arched head with a stepped pediment."""
    t = lambda tex: {"north": tex, "south": tex, "east": tex, "west": tex, "up": tex, "down": tex}
    els = []
    for z0, z1 in ((-1.4, 0.6), (15.4, 17.4)):
        if kind == "patch":
            cols = [patch_a, patch_b, patch_c, patch_d]
            k = (part * 2 + (1 if z0 > 0 else 0)) % 4
            els.append(b((-2.2, 0, z0), (1.0, 16, z1), t(cols[k])))
            els.append(b((15.0, 0, z0), (18.2, 16, z1), t(cols[(k + 1) % 4])))
            if part == 2:
                els.append(b((-2.2, 12.5, z0), (18.2, 16, z1), t(cols[(k + 2) % 4])))
                els.append(b((5, 12.5, z0 - 0.2), (9, 16, z1 + 0.2), t(cols[(k + 3) % 4])))
            continue
        j = plaster if kind == "carved" else mint
        els.append(b((-2.2, 0, z0), (1.0, 16, z1), t(j)))
        els.append(b((15.0, 0, z0), (18.2, 16, z1), t(j)))
        if part == 2:
            els.append(b((-2.2, 12.5, z0), (18.2, 16, z1), t(j)))
            if kind == "carved":
                els.append(b((1.0, 10.2, z0), (3.6, 12.5, z1), t(j)))                    # the arched head: stepped haunches
                els.append(b((12.4, 10.2, z0), (15.0, 12.5, z1), t(j)))
                els.append(b((3.6, 11.4, z0), (12.4, 12.5, z1), t(j)))
                els.append(b((-3.4, 16, z0 - 0.5), (19.4, 17.6, z1 + 0.5), t(j)))        # the cornice
                els.append(b((-1.0, 17.6, z0 - 0.2), (17.0, 19.2, z1 + 0.2), t(j)))
                els.append(b((2.0, 19.2, z0), (14.0, 21.0, z1), t(j)))                   # the pediment's steps
                els.append(b((5.0, 21.0, z0), (11.0, 22.8, z1), t(j)))
                els.append(b((7.0, 22.8, z0), (9.0, 24.4, z1), t(j)))
    lining = patch_b if kind == "patch" else (plaster if kind == "carved" else mint)
    els.append(b((0, 0, 0.6), (0.9, 16, 15.4), t(lining)))
    els.append(b((15.1, 0, 0.6), (16, 16, 15.4), t(lining)))
    if part == 2:
        els.append(b((0.9, 15.2, 0.6), (15.1, 16, 15.4), t(lining)))
    return els



def radiator():
    els = [b((0.5, 2, 11), (15.5, 14, 15), faces(rdf, enamel, enamel)), b((0.5, 14, 11), (15.5, 15, 15), enamel),
           b((1, 5, 15), (2.5, 7, 16), steel), b((13.5, 5, 15), (15, 7, 16), steel)]
    return els


def water_cooler():
    return [b((3, 0, 3), (13, 11, 13), faces(cf, enamel, enamel)), b((5, 11, 5), (11, 16, 11), bottle),
            b((5.5, 0, 2.5), (10.5, 1, 3), steel)]


def waiting_chair():
    els = [b((3, 8, 3), (13, 10, 13), faces(vinyl, vinyl_dark, vinyl)), b((3, 10, 11.5), (13, 19, 13.5), faces(vinyl, vinyl_dark, vinyl))]
    for x0, z0 in ((3, 3), (11.5, 3), (3, 11.5), (11.5, 11.5)):
        els.append(b((x0, 0, z0), (x0 + 1.5, 8, z0 + 1.5), steel))
    els.append(b((3, 10, 3.2), (13, 11, 4.2), steel))
    return els


def bentwood_chair():
    els = [b((3, 8, 3), (13, 9, 13), bent)]
    for x0, z0 in ((3.2, 3.2), (11.3, 3.2), (3.2, 11.3), (11.3, 11.3)):
        els.append(b((x0, 0, z0), (x0 + 1.5, 8, z0 + 1.5), bent))
    els += [b((3.2, 9, 11.3), (4.7, 22, 12.8), bent), b((11.3, 9, 11.3), (12.8, 22, 12.8), bent),
            b((4.7, 18, 11.6), (11.3, 19.5, 12.5), bent), b((6, 12, 11.6), (10, 13, 12.5), bent)]
    return els


def octagonal_table():
    top = {"up": oak, "down": oak_dark, "north": oak_edge, "south": oak_edge, "east": oak_edge, "west": oak_edge}
    return [b((4, 12, 0), (12, 14, 16), top), b((0, 12, 4), (16, 14, 12), top), b((1, 12, 1), (15, 14, 15), top),
            b((6, 0, 6), (10, 12, 10), oak_dark), b((3, 0, 3), (13, 1.5, 13), oak_dark)]


def cabinet_desk():
    return [b((0, 0, 2), (16, 14, 16), faces(dsf, oak_dark, oak)), b((0, 14, 1), (16, 16, 16), {"up": oak, "down": oak_dark, "north": oak_edge,
            "south": oak_edge, "east": oak_edge, "west": oak_edge})]


def wardrobe():
    return [b((0, 0, 2), (16, 16, 16), faces(wdf, oak_dark, oak_dark))]


def wall_tv():
    return [b((1, 3, 13), (15, 13, 16), faces(tvs, rubber, rubber)), b((1.5, 3.5, 12.5), (14.5, 12.5, 13), steel)]

def mannequin_stand():
    m, d = manikin, manikin_dark
    return [b((5.5, 0, 6.5), (7.7, 13, 9.5), d), b((8.3, 0, 6.5), (10.5, 13, 9.5), d), b((5, 13, 6.5), (11, 21, 9.5), m),
            b((4, 20, 6.8), (12, 23, 9.2), m), b((2.6, 10, 7), (4.2, 22, 9), d), b((11.8, 10, 7), (13.4, 22, 9), d),
            b((7.2, 23, 7.4), (8.8, 25, 8.8), d), b((6.6, 25, 6.6), (9.4, 30, 9.4), m)]


def mannequin_sit():
    m, d = manikin, manikin_dark
    return [b((5.5, 0, 1), (7.7, 2.4, 9), d), b((8.3, 0, 1), (10.5, 2.4, 9), d), b((5, 0, 8), (11, 3, 11.5), m), b((5, 3, 9), (11, 13, 11.5), m),
            b((4, 11, 9), (12, 14, 11.3), m), b((2.8, 0, 6), (4.4, 2, 11), d), b((11.6, 3, 4), (13.2, 5, 11.4), d),
            b((7.2, 14, 9.6), (8.8, 16, 10.8), d), b((6.6, 16, 8.8), (9.4, 21, 11.6), m)]


def mannequin_lie():
    m, d = manikin, manikin_dark
    return [b((5.5, 0, 0), (7.7, 2.4, 7), d), b((8.3, 0, 0), (10.5, 2.4, 7), d), b((5, 0, 7), (11, 3.5, 13), m), b((2.6, 0, 6), (4.2, 2, 13), d),
            b((11.8, 0, 6), (13.4, 2, 12), d), b((7.2, 0, 13), (8.8, 2, 14), d), b((6.6, 0, 13.4), (9.4, 4.6, 16), m)]


def chandelier():
    br = brass
    els = [b((7.8, 12, 7.8), (8.2, 16, 8.2), br), b((6, 10, 6), (10, 12, 10), br), b((3.5, 9, 7.6), (12.5, 10.2, 8.4), br), b((7.6, 9, 3.5), (8.4, 10.2, 12.5), br)]
    for x0, z0 in ((3, 7.3), (12, 7.3), (7.3, 3), (7.3, 12)):
        els.append(b((x0, 6.6, z0), (x0 + 1.4, 9, z0 + 1.4), cream, light=15))
    return els


def monitor_rack():
    sides = {"north": rkf, "south": rubber, "east": steel, "west": steel, "up": steel, "down": rubber}
    return [b((1, 0, 5), (15, 16, 14), sides), b((0.5, 0, 4.5), (1.5, 16, 14.5), steel), b((14.5, 0, 4.5), (15.5, 16, 14.5), steel)]


def folding_chair():
    els = [b((3, 8, 3), (13, 9, 13), fold_wood)]
    for x0, z0 in ((3, 3), (11.6, 3), (3, 11.6), (11.6, 11.6)):
        els.append(b((x0, 0, z0), (x0 + 1.4, 8, z0 + 1.4), steel))
    els += [b((3, 9, 11.6), (13, 17, 12.6), fold_wood), b((3, 10, 11.4), (13, 11, 11.6), steel)]
    return els


def floor_decal():
    return [b((7, 0, 3), (9, 0.3, 13), decal_yellow), b((3, 0, 7), (13, 0.3, 9), decal_yellow), b((5, 0, 5), (11, 0.3, 11), decal_yellow)]


# --------------------------------------------------------------------------- blocks: name -> (title, models-by-variant or one model, shape, extra)
lang = json.load(open(R + "lang/en_us.json"))
PIECES = [
    # name, title, element builder (or list per art), ghost?, art variants?
    ("home_piano", "Upright Piano", piano, None),
    ("home_piano_stool", "Piano Stool", piano_stool, None),
    ("home_dining_table", "Dining Table", dining_table, None),
    ("home_dining_chair", "Dining Chair", dining_chair, None),
    ("home_red_sofa", "Red Sofa", sofa, None),
    ("home_red_armchair", "Red Armchair", armchair, None),
    ("home_navy_chair", "Navy Office Chair", navy_chair, None),
    ("home_coffee_table", "Coffee Table", coffee_table, None),
    ("home_bookshelf", "Bookshelf", bookshelf, None),
    ("home_washing_machine", "Washing Machine", washing_machine, None),
    ("home_wicker_basket", "Wicker Basket", wicker_basket, None),
    ("home_barrel", "Wooden Barrel", barrel_model, None),
    ("home_bench", "Wooden Bench", bench, None),
    ("home_safe", "Safe", safe, None),
    ("home_tyre", "Tyre", tyre, None),
    ("home_wagon_wheel", "Wagon Wheel", wheel, None),
    ("home_planks", "Leaning Planks", planks, None),
    ("home_rug", "Patterned Rug", rug_model, None),
    ("home_fireplace", "Arched Fireplace", fireplace, None),
    ("home_radiator", "Radiator", radiator, None),
    ("home_water_cooler", "Water Cooler", water_cooler, None),
    ("home_waiting_chair", "Waiting-Room Chair", waiting_chair, None),
    ("home_bentwood_chair", "Bentwood Chair", bentwood_chair, None),
    ("home_octagonal_table", "Octagonal Table", octagonal_table, None),
    ("home_cabinet_desk", "Cabinet Desk", cabinet_desk, None),
    ("home_wardrobe", "Wardrobe", wardrobe, None),
    ("home_wall_tv", "Wall TV", wall_tv, None),
    ("home_mannequin", "Mannequin", mannequin_stand, None),
    ("home_mannequin_seated", "Seated Mannequin", mannequin_sit, None),
    ("home_mannequin_lying", "Fallen Mannequin", mannequin_lie, None),
    ("home_chandelier", "Chandelier", chandelier, None),
    ("home_monitor_rack", "Monitor Rack", monitor_rack, None),
    ("home_folding_chair", "Folding Chair", folding_chair, None),
    ("home_floor_decal", "Floor Decal", floor_decal, None),
]
ART_PIECES = [("home_painting", "Framed Painting", painting), ("home_easel", "Easel", easel)]
FRAMES = [("home_frame_carved", "Carved Doorway", "carved"), ("home_frame_patchwork", "Patchwork Door Frame", "patch"),
          ("home_frame_mint", "Mint Door Frame", "mint")]


def turn(name, variants_for):
    """blockstate with the four facings (each variant key may carry extra properties)."""
    out = {}
    for key, mdl in variants_for.items():
        for f, y in ROT.items():
            k = f"facing={f}" + ("," + key if key else "")
            out[k] = {"model": mdl} | ({"y": y} if y else {})
    return out


for name, title, fn, _ in PIECES:
    m = model(name, S, fn(), ambient=True)
    w(R + f"blockstates/{name}.json", {"variants": turn(name, {"": m})})
    w(R + f"models/item/{name}.json", {"parent": m, "display": scaled_display(0.8)})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    lang[f"block.backrooms.{name}"] = title
for name, title, fn in ART_PIECES:
    ms = {f"art={i}": model(f"{name}_{i}", S, fn(i)) for i in range(6)}
    w(R + f"blockstates/{name}.json", {"variants": turn(name, ms)})
    w(R + f"models/item/{name}.json", {"parent": ms["art=1"], "display": scaled_display(0.8)})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    lang[f"block.backrooms.{name}"] = title
for name, title, kind in FRAMES:
    ms = {f"part={p}": model(f"{name}_{p}", S, frame_part(kind, p)) for p in range(3)}
    w(R + f"blockstates/{name}.json", {"variants": turn(name, ms)})
    w(R + f"models/item/{name}.json", {"parent": ms["part=2"], "display": scaled_display(0.6)})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    lang[f"block.backrooms.{name}"] = title
lang["block.backrooms.home_red_carpet"] = "Red Carpet"
lang["block.backrooms.home_leaded_window"] = "Leaded Window"
w(R + "lang/en_us.json", lang)


# --------------------------------------------------------------------------- loot tables (each drops itself) and recipes
ALL_NAMES = [n for n, *_ in PIECES] + [n for n, *_ in ART_PIECES] + [n for n, *_ in FRAMES] + ["home_red_carpet", "home_leaded_window"]
for n in ALL_NAMES:
    w(D + f"backrooms/loot_table/blocks/{n}.json", {"type": "minecraft:block", "pools": [
        {"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"backrooms:{n}"}],
         "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


def shaped(name, pattern, key, count=1):
    w(D + f"backrooms/recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": "building", "pattern": pattern, "key": key,
                                           "result": {"id": f"backrooms:{name}", "count": count}})


P, K, WL, RW, NW, BW, I, G, B, PA_, BL = ("minecraft:oak_planks", "minecraft:stick", "minecraft:white_wool", "minecraft:red_wool", "minecraft:blue_wool",
                                          "minecraft:black_wool", "minecraft:iron_ingot", "minecraft:glass_pane", "minecraft:bookshelf", "minecraft:paper", "minecraft:black_dye")
shaped("home_piano", ["###", "#N#", "# #"], {"#": "minecraft:oak_planks", "N": "minecraft:note_block"})
shaped("home_piano_stool", ["R", "#"], {"R": RW, "#": P})
shaped("home_dining_table", ["###", "# #"], {"#": P}, 2)
shaped("home_dining_chair", ["#  ", "###", "# #"], {"#": K}, 2)
shaped("home_red_sofa", ["RRR", "###"], {"R": RW, "#": P})
shaped("home_red_armchair", ["R R", "RRR", "# #"], {"R": RW, "#": P})
shaped("home_navy_chair", ["N", "S", "I"], {"N": NW, "S": K, "I": I})
shaped("home_coffee_table", ["###", "# #"], {"#": "minecraft:dark_oak_planks"}, 2)
shaped("home_bookshelf", ["BB"], {"B": B}, 2)
shaped("home_washing_machine", ["III", "IGI", "III"], {"I": I, "G": G})
shaped("home_wicker_basket", ["S S", "SSS"], {"S": "minecraft:bamboo"})
shaped("home_barrel", ["#I#", "# #", "#I#"], {"#": P, "I": I})
shaped("home_bench", ["###", "# #"], {"#": P}, 2)
shaped("home_safe", ["III", "IBI", "III"], {"I": I, "B": "minecraft:lever"})
shaped("home_tyre", [" B ", "B B", " B "], {"B": BW})
shaped("home_wagon_wheel", [" S ", "SPS", " S "], {"S": K, "P": P})
shaped("home_planks", ["###", "###"], {"#": P})
shaped("home_rug", ["RR"], {"R": RW}, 2)
shaped("home_fireplace", ["BBB", "B B", "BFB"], {"B": "minecraft:bricks", "F": "minecraft:flint_and_steel"})
shaped("home_radiator", ["I I", "III", "III"], {"I": I})
shaped("home_water_cooler", ["G", "I", "I"], {"G": "minecraft:glass", "I": I})
shaped("home_waiting_chair", ["#  ", "###", "I I"], {"#": "minecraft:cyan_wool", "I": I})
shaped("home_bentwood_chair", ["#  ", "###", "# #"], {"#": "minecraft:dark_oak_planks"})
shaped("home_octagonal_table", ["###", "# #", " # "], {"#": P}, 2)
shaped("home_cabinet_desk", ["###", "D D", "D D"], {"#": P, "D": "minecraft:barrel"})
shaped("home_wardrobe", ["###", "# #", "###"], {"#": "minecraft:dark_oak_planks"})
shaped("home_wall_tv", ["III", "IGI", "III"], {"I": I, "G": "minecraft:black_stained_glass_pane"})
shaped("home_mannequin", [" W ", "WWW", " W "], {"W": "minecraft:white_wool"})
shaped("home_mannequin_seated", ["WW", "WW"], {"W": "minecraft:white_wool"})
shaped("home_mannequin_lying", ["WWW"], {"W": "minecraft:white_wool"})
shaped("home_chandelier", ["I", "T", "G"], {"I": "minecraft:iron_nugget", "T": "minecraft:gold_ingot", "G": "minecraft:glowstone_dust"})
shaped("home_monitor_rack", ["III", "GRG", "III"], {"I": I, "G": "minecraft:black_stained_glass_pane", "R": "minecraft:redstone"})
shaped("home_folding_chair", ["#  ", "###", "I I"], {"#": P, "I": I})
shaped("home_floor_decal", ["Y"], {"Y": "minecraft:yellow_dye"}, 2)
shaped("home_painting", ["SSS", "SPS", "SSS"], {"S": K, "P": PA_}, 2)
shaped("home_easel", ["SPS", " S ", "S S"], {"S": K, "P": PA_})
shaped("home_frame_carved", ["#C#", "# #", "# #"], {"#": "minecraft:smooth_sandstone", "C": "minecraft:chiseled_sandstone"})
shaped("home_frame_patchwork", ["#C#", "# #", "# #"], {"#": P, "C": "minecraft:dark_oak_planks"})
shaped("home_frame_mint", ["#C#", "# #", "# #"], {"#": P, "C": "minecraft:lime_dye"})
shaped("home_red_carpet", ["RR"], {"R": RW}, 3)
shaped("home_leaded_window", ["SGS", "GGG", "SGS"], {"S": "minecraft:iron_nugget", "G": G})
print("made", len(ALL_NAMES), "home pieces")
