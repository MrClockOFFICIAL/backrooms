#!/usr/bin/env python3
"""The Collective's blocks: concrete (board-marked, smooth, stained, cracked, damp, dark), floors, rock, institutional tile and
plaster, the yellow ward, lights (bulbs on wires, fluorescent tubes, emergency lamps, daylight slots), fittings (steel doors,
barriers, panels, vents, drains, railings, benches, radiators, a potted tree, debris, puddles, timber props), the stencilled
sector signs (64 codes), survey notes, the Potholes' stair-shaft, and the steel exit door.

    python3 tools/make_collective.py        (then make_collective_remodel.py and make_collective_parts.py: this alone puts the old plain concrete back)
"""
import json
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, "tools")
from modelkit import R, ROT, Sheet, box, fill, grain, model, scaled_display, shade_edges, soft_noise, solid, w

lang = json.load(open(R + "lang/en_us.json"))
P = 32
T = R + "textures/block/"


def save(name, a):
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).save(T + name + ".png")


def rng(name):
    return np.random.default_rng(abs(hash(name)) % 2 ** 32)


def noise(r, p, scale):
    return soft_noise(r, p, scale)[..., None]


def concrete(name, base, boards=False, stains=0.0, cracks=False, damp=False, dark=False):
    r = rng(name)
    a = fill(base, P)
    a[..., :3] *= (0.9 + 0.2 * noise(r, P, 8))
    a[..., :3] += grain(r, 14, P)
    if boards:                                                       # board-marked: the grain of the formwork planks
        for y in range(0, P, 8):
            a[y, :, :3] *= 0.82
        a[..., :3] *= (0.95 + 0.05 * np.sin(np.arange(P)[None, :, None] / 2.3 + np.arange(P)[:, None, None] / 9))
        for (tx, ty) in ((5, 4), (26, 20)):
            a[ty:ty + 2, tx:tx + 2, :3] *= 0.55                     # tie holes
    if stains:
        n = soft_noise(r, P, 4)
        streak = (np.linspace(1, 0, P)[:, None] * (soft_noise(r, P, 2) > 0.55))
        a[..., :3] *= (1 - stains * (0.5 * (n > 0.62)[..., None] + 0.6 * streak[..., None]))
    if cracks:
        x, y = 4, 2
        for k in range(40):
            if 0 <= x < P and 0 <= y < P:
                a[y, x, :3] *= 0.45
            x += r.integers(-1, 2)
            y += 1 if r.random() < 0.7 else 0
    if damp:
        a[..., :3] *= (0.85 - 0.15 * (soft_noise(r, P, 3) > 0.5))[..., None]
        a[..., 2] *= 1.04
    if dark:
        a[..., :3] *= 0.55
    save(name, shade_edges(a, 0.08, P))


concrete("col_concrete", (150, 150, 146))
concrete("col_concrete_board", (146, 145, 140), boards=True)
concrete("col_concrete_stained", (140, 139, 132), boards=True, stains=0.5)
concrete("col_concrete_cracked", (144, 143, 138), cracks=True, stains=0.2)
concrete("col_concrete_damp", (128, 130, 130), damp=True, stains=0.3)
concrete("col_concrete_dark", (120, 118, 114), boards=True, stains=0.4, dark=True)
concrete("col_floor", (118, 116, 112), stains=0.25)
concrete("col_rock", (96, 90, 82), stains=0.3, dark=False)


def slabs():
    r = rng("slabs")
    a = fill((150, 148, 142), P)
    a[..., :3] += grain(r, 12, P)
    a[0, :, :3] *= 0.6
    a[:, 0, :3] *= 0.6
    a[P // 2, :, :3] *= 0.75
    save("col_floor_slabs", a)


slabs()


def tile(name, c1, c2, size, irregular=False):
    r = rng(name)
    y, x = np.mgrid[0:P, 0:P]
    a = fill(c1, P)
    chk = ((x // size) + (y // size)) % 2 == 0
    a[chk, :3] = c2
    a[..., :3] *= (0.92 + 0.12 * noise(r, P, 6))
    a[(x % size == 0) | (y % size == 0), :3] *= 0.75
    if irregular:
        a[..., :3] *= (0.85 + 0.3 * (soft_noise(r, P, 4)[..., None] > 0.6))
    a[..., :3] += grain(r, 8, P)
    save(name, a)


tile("col_tile", (196, 196, 190), (170, 172, 176), 8, irregular=True)
tile("col_checker_tile", (214, 206, 186), (150, 118, 108), 4)


def plaster(name, col, peel=False, lower=None):
    r = rng(name)
    a = fill(col, P)
    a[..., :3] *= (0.93 + 0.1 * noise(r, P, 5))
    a[..., :3] += grain(r, 6, P)
    if peel:
        n = soft_noise(r, P, 3)
        a[n > 0.72, :3] = (170, 160, 140)
        a[(n > 0.7) & (n <= 0.72), :3] = (120, 110, 90)
    save(name, a)


plaster("col_plaster", (206, 200, 184))
plaster("col_plaster_dark", (120, 118, 112))
plaster("col_yellow_plaster", (226, 204, 132), peel=True)


def ceiling_tile():
    r = rng("ct")
    a = fill((206, 204, 198), P)
    a[..., :3] += grain(r, 10, P)
    a[(r.random((P, P)) < 0.08), :3] *= 0.85
    a[0, :, :3] *= 0.7
    a[:, 0, :3] *= 0.7
    save("col_ceiling_tile", a)


ceiling_tile()


def window():
    a = fill((255, 246, 214), P)
    y, x = np.mgrid[0:P, 0:P]
    frame = (x < 2) | (x > P - 3) | (y < 2) | (y > P - 3) | (x == P // 2) | (y == P // 2)
    a[frame, :3] = (230, 226, 214)
    a[~frame, :3] = np.array([255, 250, 228]) * (0.95 + 0.05 * (y[~frame] / P))[..., None]
    save("col_window", a)


window()
a = fill((255, 252, 236), P)
a[(np.arange(P) % 8 < 1)[:, None].repeat(P, 1), :3] = (220, 216, 200)
save("col_skylight", a)

# ----------------------------------------------------------------------------- fittings on a sheet
S = Sheet("col_fittings", grid=8, px=32)
c = {}
c["steel"] = S.cell("steel", solid((132, 136, 138), 10, 0.25))
c["steel_door"] = S.cell("steel_door", lambda f, r, p: (lambda a: (a.__setitem__((slice(3, 5), slice(3, p - 3), slice(0, 3)), (92, 96, 98)), a.__setitem__((slice(p // 2, p // 2 + 3), slice(p - 8, p - 5), slice(0, 3)), (60, 62, 64)), a)[2])(solid((126, 130, 132), 12, 0.3, spots=((120, 80, 60), 0.75))(f, r, p)))
c["dark_door"] = S.cell("dark_door", solid((32, 34, 36), 6, 0.3))
c["bulb_on"] = S.cell("bulb_on", lambda f, r, p: fill((255, 236, 170), p))
c["bulb_off"] = S.cell("bulb_off", solid((90, 86, 74), 6, 0.2))
c["wire"] = S.cell("wire", solid((30, 30, 30), 4, 0.1))
c["tube_on"] = S.cell("tube_on", lambda f, r, p: fill((250, 252, 255), p))
c["tube_off"] = S.cell("tube_off", solid((150, 152, 156), 4, 0.2))
c["red"] = S.cell("red", lambda f, r, p: fill((255, 70, 50), p))
c["wood"] = S.cell("wood", solid((140, 104, 62), 14, 0.25))
c["timber"] = S.cell("timber", lambda f, r, p: (lambda a: (a.__setitem__((slice(None), slice(None), slice(0, 3)), a[..., :3] * (0.9 + 0.1 * np.sin(np.arange(p)[None, :, None] / 1.7))), a)[1])(solid((120, 90, 56), 16, 0.2)(f, r, p)))
c["timber_end"] = S.cell("timber_end", solid((150, 116, 72), 10, 0.3))
c["leaf"] = S.cell("leaf", solid((60, 110, 54), 22, 0.1))
c["pot"] = S.cell("pot", solid((90, 70, 58), 8, 0.2))
c["white"] = S.cell("white", solid((222, 222, 218), 6, 0.2))
c["debris"] = S.cell("debris", lambda f, r, p: (lambda a: (a.__setitem__((slice(None), slice(None), 3), np.where(soft_noise(r, p, 3) > 0.55, 255, 0)), a)[1])(solid((110, 108, 102), 30, 0.1)(f, r, p)))
c["puddle"] = S.cell("puddle", lambda f, r, p: (lambda a: (a.__setitem__((slice(None), slice(None), 3), np.where(soft_noise(r, p, 4) > 0.45, 170, 0)), a)[1])(fill((60, 72, 80), p)))
c["panel"] = S.cell("panel", lambda f, r, p: (lambda a: (a.__setitem__((slice(6, 10), slice(6, p - 6), slice(0, 3)), (40, 40, 42)), a.__setitem__((slice(p - 8, p - 5), slice(8, 12), slice(0, 3)), (220, 190, 40)), a)[2])(solid((150, 154, 150), 8, 0.3)(f, r, p)))
c["vent"] = S.cell("vent", lambda f, r, p: (lambda a: ([a.__setitem__((slice(k, k + 2), slice(3, p - 3), slice(0, 3)), (36, 36, 38)) for k in range(4, p - 4, 4)], a)[1])(solid((120, 122, 124), 8, 0.3)(f, r, p)))
c["drain"] = S.cell("drain", lambda f, r, p: (lambda a: ([a.__setitem__((slice(None), slice(k, k + 2), slice(0, 3)), (20, 20, 22)) for k in range(4, p - 4, 4)], a)[1])(solid((70, 72, 74), 8, 0.3)(f, r, p)))
c["cot"] = S.cell("cot", solid((88, 104, 70), 10, 0.2))
c["map"] = S.cell("map", lambda f, r, p: (lambda a: ([a.__setitem__((slice(int(y), int(y) + 1), slice(int(x), int(x) + int(l)), slice(0, 3)), (60, 60, 140)) for y, x, l in zip(r.integers(3, p - 3, 9), r.integers(3, p - 12, 9), r.integers(4, 9, 9))], a)[1])(solid((226, 220, 196), 6, 0.3)(f, r, p)))
c["paper"] = S.cell("paper", lambda f, r, p: (lambda a: ([a.__setitem__((slice(y, y + 1), slice(5, 5 + int(r.integers(8, p - 12))), slice(0, 3)), (70, 70, 80)) for y in range(7, p - 5, 3)], a.__setitem__((slice(2, 5), slice(p // 2 - 1, p // 2 + 2), slice(0, 3)), (190, 40, 40)), a)[2])(solid((232, 228, 210), 4, 0.2)(f, r, p)))
c["dark"] = S.cell("dark", lambda f, r, p: fill((8, 8, 8), p))
c["stairs"] = S.cell("stairs", lambda f, r, p: (lambda a: ([a.__setitem__((slice(k, k + 1), slice(None), slice(0, 3)), a[k, :, :3] * 0.5) for k in range(0, p, 5)], a.__setitem__((slice(p // 2, None), slice(None), slice(0, 3)), a[p // 2:, :, :3] * np.linspace(1, 0.1, p - p // 2)[:, None, None]), a)[2])(solid((140, 138, 132), 10, 0.1)(f, r, p)))
c["exit"] = S.cell("exit", lambda f, r, p: (lambda a: (a.__setitem__((slice(3, 9), slice(6, p - 6), slice(0, 3)), (40, 170, 80)), a)[1])(solid((110, 116, 120), 10, 0.3)(f, r, p)))
S.save()


def faces(front, side, top=None):
    return {"north": front, "south": side, "east": side, "west": side, "up": top or side, "down": side}


def fv(m, extra=""):
    return {f"facing={f}{extra}": {"model": m} | ({"y": y} if y else {}) for f, y in ROT.items()}


def item(name, m, title):
    w(R + f"models/item/{name}.json", {"parent": m, "display": scaled_display(1.0)})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    lang[f"block.backrooms.{name}"] = title


def cube(name, title, tex=None, emissive=False):
    tex = tex or name
    m = {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{tex}"}}
    w(R + f"models/block/{name}.json", m)
    w(R + f"blockstates/{name}.json", {"variants": {"": {"model": f"backrooms:block/{name}"}}})
    item(name, f"backrooms:block/{name}", title)


for n, t in (("col_concrete", "Concrete"), ("col_concrete_board", "Board-Marked Concrete"), ("col_concrete_stained", "Stained Concrete"),
             ("col_concrete_cracked", "Cracked Concrete"), ("col_concrete_damp", "Damp Concrete"), ("col_concrete_dark", "Dark Concrete"),
             ("col_floor", "Concrete Floor"), ("col_floor_slabs", "Concrete Paving"), ("col_rock", "Tunnel Rock"), ("col_tile", "Institutional Tile"),
             ("col_checker_tile", "Ward Tile"), ("col_plaster", "Beige Plaster"), ("col_plaster_dark", "Grey Plaster Skirting"),
             ("col_yellow_plaster", "Peeling Yellow Plaster"), ("col_ceiling_tile", "Ceiling Tile"), ("col_window", "Sunlit Window"), ("col_skylight", "Daylight Slot")):
    cube(n, t)

# stairs
for kind, parent in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
    w(R + f"models/block/col_concrete_stairs{kind}.json", {"parent": f"minecraft:block/{parent}", "textures": {
        "bottom": "backrooms:block/col_floor", "top": "backrooms:block/col_floor", "side": "backrooms:block/col_concrete"}})
v = {}
for facing, y in {"east": 0, "south": 90, "west": 180, "north": 270}.items():
    for half in ("bottom", "top"):
        for shape, k, extra in (("straight", "", 0), ("inner_left", "_inner", -90), ("inner_right", "_inner", 0), ("outer_left", "_outer", -90), ("outer_right", "_outer", 0)):
            for wl in ("false", "true"):
                yy = (y + extra) % 360
                v[f"facing={facing},half={half},shape={shape},waterlogged={wl}"] = {"model": f"backrooms:block/col_concrete_stairs{k}"} | ({"y": yy} if yy else {}) | ({"x": 180, "uvlock": True} if half == "top" else {})
w(R + "blockstates/col_concrete_stairs.json", {"variants": v})
item("col_concrete_stairs", "backrooms:block/col_concrete_stairs", "Concrete Stairs")


def m(name, els):
    return model(name, S, els)


# lights
bulb_on = m("col_bulb_on", [box((7.5, 10, 7.5), (8.5, 16, 8.5), c["wire"]), box((6.5, 8, 6.5), (9.5, 10, 9.5), c["steel"]), box((6, 5, 6), (10, 8, 10), c["bulb_on"], light=15, shade=False)])
bulb_off = m("col_bulb_off", [box((7.5, 10, 7.5), (8.5, 16, 8.5), c["wire"]), box((6.5, 8, 6.5), (9.5, 10, 9.5), c["steel"]), box((6, 5, 6), (10, 8, 10), c["bulb_off"])])
w(R + "blockstates/col_bulb.json", {"variants": {f"failing={f},lit={l}": {"model": bulb_on if l == "true" else bulb_off} for f in ("false", "true") for l in ("false", "true")}})
item("col_bulb", bulb_on, "Hanging Bulb")
tube_on = m("col_fluorescent_on", [box((0, 0, 0), (16, 16, 16), {**{k: c["white"] for k in ("north", "south", "east", "west", "up")}, "down": c["white"]}), box((3, -0.5, 2), (13, 0, 5), c["tube_on"], light=15, shade=False), box((3, -0.5, 11), (13, 0, 14), c["tube_on"], light=15, shade=False)])
tube_off = m("col_fluorescent_off", [box((0, 0, 0), (16, 16, 16), c["white"]), box((3, -0.5, 2), (13, 0, 5), c["tube_off"]), box((3, -0.5, 11), (13, 0, 14), c["tube_off"])])
w(R + "blockstates/col_fluorescent.json", {"variants": {f"failing={f},lit={l}": {"model": tube_on if l == "true" else tube_off} for f in ("false", "true") for l in ("false", "true")}})
item("col_fluorescent", tube_on, "Fluorescent Panel")


def deco(name, title, els, states=None):
    mm = m(name, els)
    w(R + f"blockstates/{name}.json", states or {"variants": fv(mm)})
    item(name, mm, title)
    return mm


deco("col_emergency_light", "Emergency Light", [box((4, 6, 13), (12, 10, 16), c["steel"]), box((5, 7, 12.5), (11, 9, 13), c["red"], light=15)])
deco("col_wire", "Ceiling Wire", [box((7.5, 15, 0), (8.5, 16, 16), c["wire"])])
deco("col_steel_door", "Steel Door", [box((0, 0, 13), (16, 16, 16), faces(c["steel_door"], c["steel"]))])
deco("col_steel_door_top", "Steel Door (Top)", [box((0, 0, 13), (16, 16, 16), faces(c["steel"], c["steel"]))])
deco("col_dark_door", "Dark Door", [box((0, 0, 14), (16, 16, 16), c["dark_door"])])
deco("col_crowd_barrier", "Crowd Barrier", [box((0, 13, 7.5), (16, 14, 8.5), c["steel"]), box((0, 2, 7.5), (16, 3, 8.5), c["steel"])] + [box((x, 3, 7.7), (x + 0.6, 13, 8.3), c["steel"]) for x in range(1, 16, 2)]
     + [box((0, 0, 4), (1, 13, 12), c["steel"]), box((15, 0, 4), (16, 13, 12), c["steel"])])
deco("col_electrical_panel", "Electrical Panel", [box((3, 2, 13), (13, 14, 16), faces(c["panel"], c["steel"]))])
deco("col_vent", "Ventilation Grille", [box((2, 2, 15), (14, 14, 16), faces(c["vent"], c["steel"]))])
deco("col_drain", "Floor Drain", [box((3, 0, 3), (13, 0.3, 13), {"up": c["drain"], "down": c["drain"]})])
deco("col_hatch", "Maintenance Hatch", [box((1, 0, 1), (15, 1, 15), faces(c["steel"], c["steel"], c["steel_door"]))])
deco("col_railing", "Railing", [box((0, 14, 14.5), (16, 15.5, 16), c["steel"]), box((0, 7, 14.8), (16, 8, 15.8), c["steel"])] + [box((x, 0, 14.5), (x + 1.5, 14, 16), c["steel"]) for x in (0, 14.5)])
deco("col_bench", "Bench", [box((1, 5, 4), (15, 6.5, 12), c["wood"]), box((1, 6.5, 11), (15, 11, 12), c["wood"])] + [box((x, 0, 5), (x + 1, 5, 11), c["steel"]) for x in (2, 13)])
deco("col_radiator", "Radiator", [box((1, 2, 12), (15, 12, 16), faces(c["vent"], c["white"], c["white"]))])
# the Christmas tree: two blocks tall, tiers of dark needles with tinsel, baubles and little lights, a gold star on top
TS = Sheet("col_tree", grid=4, px=32)
tc = {}


def needles(baubles=(), lights=0, tinsel=False, seed=0):
    def draw(f, r, p):
        a = fill((22, 70, 38), p)
        a[..., :3] += grain(r, 9, p)
        cols = ((14, 52, 28), (34, 98, 52), (62, 132, 74), (86, 156, 92))
        for _ in range(130):                                   # needles: short slanting strokes, lighter at the tips
            x, y, d = int(r.integers(0, p)), int(r.integers(0, p)), int(r.choice([-1, 1]))
            for k in range(int(r.integers(3, 7))):
                a[(y + k) % p, (x + d * (k // 2)) % p, :3] = cols[min(3, k // 2 + int(r.integers(0, 2)))]
        if tinsel:                                             # a gold garland swagged across
            for x in range(p):
                y = int(round(p * 0.5 + 5 * np.sin(x / p * 2 * np.pi * 2 + 0.6)))
                for dy, m in ((0, 1.0), (1, 0.8)):
                    a[(y + dy) % p, x, :3] = np.array((238, 206, 96)) * m
                if x % 3 == 0:
                    a[(y - 1) % p, x, :3] = (255, 244, 170)
        for bx, by, col in baubles:                            # baubles: a round colour with a bright highlight
            for dx in range(-2, 3):
                for dy in range(-2, 3):
                    if dx * dx + dy * dy <= 4:
                        a[(by + dy) % p, (bx + dx) % p, :3] = np.array(col) * (1.0 - 0.12 * (dx + dy > 1))
            a[(by - 1) % p, (bx - 1) % p, :3] = (255, 250, 240)
            a[(by - 3) % p, bx % p, :3] = (200, 190, 120)
        for _ in range(lights):                                # fairy lights
            x, y = int(r.integers(1, p - 1)), int(r.integers(1, p - 1))
            a[y, x, :3] = (255, 240, 160)
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                a[y + dy, x + dx, :3] = np.array(a[y + dy, x + dx, :3]) * 0.5 + np.array((255, 220, 120)) * 0.5
        return shade_edges(a, 0.05, p)
    return draw


R_, G_, B_, Y_ = (196, 28, 40), (226, 178, 52), (50, 90, 190), (240, 232, 214)
tc["need_a"] = TS.cell("need_a", needles(((7, 9, R_), (22, 22, G_), (24, 6, B_), (10, 26, Y_)), 5, True))
tc["need_b"] = TS.cell("need_b", needles(((20, 10, R_), (8, 21, B_), (26, 25, G_)), 8, False))
tc["need_c"] = TS.cell("need_c", needles(((12, 14, G_), (24, 24, R_)), 4, True))
tc["need_d"] = TS.cell("need_d", needles((), 3, False))
tc["trunk"] = TS.cell("trunk", solid((96, 70, 46), 14, 0.2))
tc["pot"] = TS.cell("pot", lambda f, r, p: (lambda a: (a.__setitem__((slice(0, 4), slice(None), slice(0, 3)), (178, 96, 66)), a)[1])(solid((142, 76, 54), 12, 0.2)(f, r, p)))
tc["star"] = TS.cell("star", lambda f, r, p: fill((255, 224, 96), p))
tc["red"] = TS.cell("red", lambda f, r, p: fill((200, 30, 40), p))
tc["gold"] = TS.cell("gold", lambda f, r, p: fill((230, 184, 56), p))
tc["blue"] = TS.cell("blue", lambda f, r, p: fill((52, 96, 196), p))
tc["lamp"] = TS.cell("lamp", lambda f, r, p: fill((255, 238, 150), p))
TS.save()


def mt(name, els):
    return model(name, TS, els)


def bauble(x, y, z, cell, light=0):
    return box((x - 0.9, y, z - 0.9), (x + 0.9, y + 1.8, z + 0.9), tc[cell], light=light)


def tier(y0, y1, hw, cell):
    return box((8 - hw, y0, 8 - hw), (8 + hw, y1, 8 + hw), tc[cell])


# a layered fir three blocks tall (48 px): plates of needles that taper up a thin trunk, a drooping skirt under each, gaps between so the
# trunk and the light show through; baubles and fairy lights hung on the tiers; the star on top.  Built as one profile, cut into three blocks.
TREE_H = 42.0


def tree_radius(yg):
    return max(0.9, 7.4 * (1 - (yg - 4.0) / (TREE_H - 4.0)) ** 0.85)


def tree_part(k, extra=()):
    y0 = 16 * k
    els = []
    if k == 0:
        els.append(box((4.5, 0, 4.5), (11.5, 4, 11.5), tc["pot"]))
    els.append(box((7, max(0, 4 - y0), 7), (9, 16 if k < 2 else 10, 9), tc["trunk"]))
    cells = ["need_a", "need_b", "need_c", "need_d"]
    yg, n = 4.0, 0
    while yg < TREE_H - 2:
        r = tree_radius(yg)
        lo, hi = yg - y0, yg + 1.6 - y0
        if hi > 0 and lo < 16:
            lo, hi = max(lo, 0), min(hi, 16)
            c = cells[n % 4]
            els.append(box((8 - r, lo, 8 - r), (8 + r, hi, 8 + r), tc[c]))
            lo2, hi2 = yg - 1.5 - y0, yg - y0
            if hi2 > 0 and lo2 < 16:                                   # the drooping skirt: four tips under the plate's corners
                lo2, hi2 = max(lo2, 0), min(hi2, 16)
                t = max(0.8, r * 0.34)
                for sx in (-1, 1):
                    for sz in (-1, 1):
                        cx, cz = 8 + sx * (r - t * 0.5), 8 + sz * (r - t * 0.5)
                        els.append(box((cx - t * 0.5, lo2, cz - t * 0.5), (cx + t * 0.5, hi2, cz + t * 0.5), tc[cells[(n + 1) % 4]]))
            # baubles and lights on this tier, hung at the rim
            if r > 2.2 and 0 <= (yg - y0) < 15:
                h = (n * 7 + 3) % 8
                col = ("red", "gold", "blue", "red", "gold", "blue", "red", "gold")[h]
                bx = 8 + (r + 0.4) * (1 if n % 2 == 0 else -1) * (0.4 + 0.6 * ((h % 3) / 2))
                bz = 8 + (r + 0.4) * (-1 if (n // 2) % 2 == 0 else 1) * (1 - 0.5 * ((h % 3) / 2))
                els.append(bauble(max(1.0, min(15.0, bx)), max(0.0, yg - 2.0 - y0), max(1.0, min(15.0, bz)), col))
                if n % 3 == 1:
                    els.append(bauble(max(1.0, min(15.0, 16 - bx)), max(0.0, yg - 1.0 - y0), max(1.0, min(15.0, 16 - bz)), "lamp", 9))
        yg += 3.6
        n += 1
    if k == 2:                                                          # the star: a gold cross of boxes, lit
        els += [box((7, 9, 7), (9, 15, 9), tc["star"], light=15), box((5.2, 11, 7.4), (10.8, 12.4, 8.6), tc["star"], light=15),
                box((7.4, 11, 5.2), (8.6, 12.4, 10.8), tc["star"], light=15)]
    return els


lower = mt("col_potted_tree", tree_part(0))
middle = mt("col_potted_tree_mid", tree_part(1))
upper = mt("col_potted_tree_top", tree_part(2))
for nm, mm_, title in (("col_potted_tree", lower, "Christmas Tree"), ("col_potted_tree_mid", middle, "Christmas Tree (Middle)"), ("col_potted_tree_top", upper, "Christmas Tree (Top)")):
    w(R + f"blockstates/{nm}.json", {"variants": fv(mm_)})
    item(nm, mm_, title)
deco("col_debris", "Debris", [box((1, 0, 1), (15, 0.6, 15), {"up": c["debris"]}), box((4, 0, 6), (7, 2, 9), c["debris"]), box((10, 0, 3), (12, 1.5, 6), c["debris"])])
deco("col_puddle", "Puddle", [box((0, 0, 0), (16, 0.3, 16), {"up": c["puddle"]})])
deco("col_cable_run", "Cable Run", [box((0, 12, 14), (16, 13, 16), c["wire"]), box((0, 13.5, 14.5), (16, 14.5, 16), c["wire"])])
deco("col_cot", "Field Cot", [box((0, 4, 3), (16, 6, 13), c["cot"])] + [box((x, 0, z), (x + 1, 4, z + 1), c["steel"]) for x in (0, 15) for z in (3, 12)])
deco("col_map_board", "Survey Map Board", [box((0, 0, 14), (16, 16, 16), faces(c["map"], c["wood"]))])
deco("col_exit_door", "Stairwell Door", [box((0, 0, 13), (16, 16, 16), faces(c["steel_door"], c["steel"]))])
deco("col_exit_door_top", "Stairwell Door (Top)", [box((0, 0, 13), (16, 16, 16), faces(c["exit"], c["steel"]))])
pil = m("col_timber_post", [box((3, 0, 3), (13, 16, 13), {"north": c["timber"], "south": c["timber"], "east": c["timber"], "west": c["timber"], "up": c["timber_end"], "down": c["timber_end"]})])
w(R + "blockstates/col_timber_post.json", {"variants": {"axis=y": {"model": pil}, "axis=x": {"model": pil, "x": 90, "y": 90}, "axis=z": {"model": pil, "x": 90}}})
item("col_timber_post", pil, "Timber Prop")
shaft = m("col_shaft", [box((0, 0, 0), (16, 1, 16), faces(c["stairs"], c["steel"], c["stairs"]))])
w(R + "blockstates/col_shaft.json", {"variants": {"": {"model": shaft}}})
item("col_shaft", shaft, "Stair-Shaft (Down)")
w(R + "blockstates/col_stair_loop.json", {"variants": {"": {"model": "backrooms:block/rdd_hidden"}}})

# survey notes
note = m("col_survey_note", [box((4, 3, 15.5), (12, 13, 16), {"north": c["paper"], "south": c["paper"]})])
w(R + "blockstates/col_survey_note.json", {"variants": {f"facing={f},note={n}": {"model": note} | ({"y": y} if y else {}) for f, y in ROT.items() for n in range(16)}})
item("col_survey_note", note, "Survey Note")

# sector signs: stencilled codes, one texture each
font = ImageFont.load_default()
v = {}
for code in range(64):
    letter, num = "ABCDEFGH"[code // 8], code % 8
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    txt = f"{letter}-{num}"
    small = Image.new("RGBA", (24, 12), (0, 0, 0, 0))
    ImageDraw.Draw(small).text((1, 0), txt, fill=(30, 30, 28, 235), font=font)
    big = small.resize((72, 36), Image.NEAREST)
    img.paste(big, (-4, 12), big)
    arr = np.array(img).astype(float)
    r_ = rng(f"sign{code}")
    arr[..., 3] *= (0.75 + 0.25 * (r_.random((64, 64)) > 0.2))        # sprayed through a stencil: patchy
    Image.fromarray(arr.astype(np.uint8)).save(T + f"col_sign_{code}.png")
    mn = f"col_sector_sign_{code}"
    w(R + f"models/block/{mn}.json", {"ambientocclusion": False, "textures": {"t": f"backrooms:block/col_sign_{code}", "particle": f"backrooms:block/col_sign_{code}"},
                                      "elements": [{"from": [0, 0, 15.8], "to": [16, 16, 15.9], "faces": {"north": {"uv": [0, 0, 16, 16], "texture": "#t"}}}]})
    for f, y in ROT.items():
        v[f"code={code},facing={f}"] = {"model": f"backrooms:block/{mn}"} | ({"y": y} if y else {})
w(R + "blockstates/col_sector_sign.json", {"variants": v})
item("col_sector_sign", "backrooms:block/col_sector_sign_18", "Sector Sign")

lang["collective.backrooms.arrive_shaft"] = "The stairs go down much further than the shaft is deep. At the bottom: concrete, and a hum."
lang["collective.backrooms.leave"] = "Through the steel door: carpet, yellow wallpaper, the buzz of the lights. Level 0."
w(R + "lang/en_us.json", lang)
print("collective assets done")
