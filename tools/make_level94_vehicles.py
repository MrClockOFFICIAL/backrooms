#!/usr/bin/env python3
"""Level 94's vehicles, full size: 1930s sedans (2 blocks wide, 5 long, about 1.7 tall) and milk vans
(2 wide, 6 long, 2 tall). Each is drawn whole, as one model, then sliced into a model per block it
covers, so it stands as a multi-block thing; every slice is turned with the vehicle's facing.

    python3 tools/make_level94_vehicles.py
"""
import json

import numpy as np

from modelkit import R, ROT, Sheet, box, fill, grain, grid, scaled_display, shade_edges, solid, w

S = Sheet("l94_vehicles", grid=8, px=32)


def c(key, col, **kw):
    return S.cell(key, solid(col, kw.get("amt", 12), kw.get("edge", 0.18), felt=kw.get("felt", 0.12)))


CAR = {"maroon": (122, 30, 38), "green": (40, 84, 58), "cream": (226, 214, 176), "black": (40, 40, 44), "blue": (52, 74, 118)}
body = {k: c("car_" + k, v) for k, v in CAR.items()}
chrome = c("chrome", (206, 210, 214), amt=26, edge=0.3, felt=0.05)
black = c("black", (34, 34, 36))
white = c("white", (240, 240, 234))
glass = S.cell("glass", lambda f, rng, p: (lambda a, y, x: (a.__setitem__((((x + y) % 24) < 3, slice(0, 3)), 210), a.__setitem__((slice(None), slice(None), 3), 170), a)[2])(
    solid((120, 160, 190), 8, 0.25, felt=0.05)(f, rng, p), *grid(p)))


def tyre(f, rng, p):
    y, x = grid(p)
    a = fill((28, 28, 28), p)
    r = np.hypot(x - p / 2 + 0.5, y - p / 2 + 0.5)
    a[(r > p * 0.28) & (r < p * 0.4), :3] = 236                            # whitewall
    a[r < p * 0.16, :3] = (190, 192, 196)                                   # the hubcap
    a[r > p * 0.48, 3] = 0
    return a


tyr = S.cell("tyre", tyre)


def van_side(f, rng, p):
    y, x = grid(p)
    a = fill((242, 240, 232), p)
    a[..., :3] += grain(rng, 8, p)
    a[(y > p * 0.8) & (y < p * 0.88), :3] = (70, 120, 180)
    bottle = ((np.abs(x - p / 2) < p * 0.16) & (y > p * 0.32) & (y < p * 0.7)) | ((np.abs(x - p / 2) < p * 0.07) & (y > p * 0.2) & (y < p * 0.33))
    a[bottle, :3] = 252
    a[bottle & ((np.abs(np.abs(x - p / 2) - p * 0.16) < 1) | (np.abs(y - p * 0.7) < 1)), :3] = (70, 120, 180)
    alm = (((x - p / 2) / (p * 0.09)) ** 2 + ((y - p * 0.52) / (p * 0.055)) ** 2) < 1
    a[alm, :3] = (170, 116, 70)
    return shade_edges(a, 0.1, p)


vside = S.cell("van_side", van_side)
def crates_tex(f, rng, p):
    y, x = grid(p)
    a = solid((150, 110, 70), 14, 0.1)(f, rng, p)
    a[((x % 6) > 1) & ((y % 8) > 2), :3] = (246, 246, 240)                 # bottles of Almond Milk in the crates
    return a


crates = S.cell("crates", crates_tex)
lamp = S.cell("lamp", lambda f, rng, p: fill((255, 240, 190), p))
# the Fisher Mill's forklift: faded industrial yellow, scabbed with rust
def rusty(f, rng, p):
    a = solid((196, 160, 58), 18, 0.2, felt=0.1)(f, rng, p)
    from modelkit import soft_noise
    n = soft_noise(rng, p, 3)
    a[n > 0.66, :3] = (120, 70, 40)
    a[n > 0.8, :3] = (86, 46, 28)
    return a
fk_yellow = S.cell("fk_yellow", rusty)
fk_steel = c("fk_steel", (92, 94, 96), amt=20, edge=0.25)
fk_seat = c("fk_seat", (40, 36, 34), amt=10)
S.save()


def car_boxes(b):
    """The whole car, in pixels: 32 wide (x), 80 long (z, the front at z = 0), up to 28 tall."""
    e = [((2, 4, 2), (30, 13, 78), b),                                      # the body
         ((5, 13, 3), (27, 18, 30), b),                                     # the long hood
         ((9, 4, 0.5), (23, 17, 2), chrome),                                # the grille
         ((3, 13, 30), (29, 25, 64), {"north": glass, "south": glass, "east": glass, "west": glass, "up": b, "down": b}),   # the cabin
         ((2.5, 25, 30), (29.5, 27, 64.5), b),                              # its roof
         ((5, 13, 64), (27, 20, 77), b),                                    # the trunk
         ((0.5, 5, 4), (5, 13, 22), b), ((27, 5, 4), (31.5, 13, 22), b),    # front fenders
         ((0.5, 5, 56), (5, 13, 72), b), ((27, 5, 56), (31.5, 13, 72), b),  # rear fenders
         ((0.5, 3.5, 22), (4, 5, 56), black), ((28, 3.5, 22), (31.5, 5, 56), black),   # running boards
         ((3.5, 13, 2), (8.5, 18, 6), {"north": lamp, "south": chrome, "east": chrome, "west": chrome, "up": chrome, "down": chrome}),
         ((23.5, 13, 2), (28.5, 18, 6), {"north": lamp, "south": chrome, "east": chrome, "west": chrome, "up": chrome, "down": chrome}),
         ((1, 3, 0), (31, 5, 1.5), chrome), ((1, 3, 78.5), (31, 5, 80), chrome),       # bumpers
         ((10, 8, 77), (22, 20, 79.5), {"south": tyr, "north": black, "east": black, "west": black, "up": black, "down": black})]   # the spare
    for z0 in (6, 59):                                                      # the wheels
        for x0, x1 in ((0, 4), (28, 32)):
            e.append(((x0, 0, z0), (x1, 11, z0 + 11), {"east": tyr, "west": tyr, "north": black, "south": black, "up": black, "down": black}))
    return e


def van_boxes():
    """The milk van: 32 wide, 96 long, 32 tall; snub-nosed cab, tall box body with Almond Milk on the side, crates of bottles in the back."""
    e = [((4, 4, 2), (28, 15, 16), white), ((9, 4, 0.5), (23, 14, 2), chrome),
         ((2, 4, 16), (30, 27, 34), {"north": glass, "east": glass, "west": glass, "south": white, "up": white, "down": white}),
         ((2, 4, 16), (30, 14, 34), white),
         ((1.5, 27, 15.5), (30.5, 28.5, 34.5), white),
         ((1, 4, 34), (31, 32, 94), {"east": vside, "west": vside, "north": white, "south": crates, "up": white, "down": white}),
         ((1, 3, 0), (31, 5, 1.5), chrome), ((1, 3, 94), (31, 5, 96), chrome),
         ((3.5, 14, 1.5), (8.5, 18, 5), {"north": lamp, "south": chrome, "east": chrome, "west": chrome, "up": chrome, "down": chrome}),
         ((23.5, 14, 1.5), (28.5, 18, 5), {"north": lamp, "south": chrome, "east": chrome, "west": chrome, "up": chrome, "down": chrome})]
    for z0 in (5, 73):
        for x0, x1 in ((0, 4), (28, 32)):
            e.append(((x0, 0, z0), (x1, 12, z0 + 12), {"east": tyr, "west": tyr, "north": black, "south": black, "up": black, "down": black}))
    return e


def forklift_boxes():
    """The mill's forklift: 32 wide, 48 long (the forks out front, z 0..17), 32 tall to the top of the mast."""
    y, st, bl, seat = fk_yellow, fk_steel, black, fk_seat
    e = [((7, 0.5, 0), (11, 2, 18), st), ((21, 0.5, 0), (25, 2, 18), st),            # the forks, lowered
         ((6, 0.5, 15), (26, 10, 17.5), st),                                          # the carriage
         ((5, 0, 17), (8, 32, 19.5), st), ((24, 0, 17), (27, 32, 19.5), st),          # the mast's rails
         ((5, 29, 17), (27, 31, 19.5), st), ((5, 14, 17), (27, 15.5, 19.5), st),
         ((3, 3, 19.5), (29, 14, 46), y),                                             # the body
         ((4, 14, 36), (28, 20, 47), y),                                              # the counterweight, at the back
         ((11, 14, 27), (21, 16, 34), seat), ((11, 16, 32), (21, 24, 34.5), seat),    # the seat
         ((14, 14, 21), (18, 22, 24), bl), ((12, 22, 21), (20, 23, 23), bl),          # the steering column and wheel
         ((4, 14, 20), (6, 31, 22), bl), ((26, 14, 20), (28, 31, 22), bl),            # the overhead guard's posts
         ((4, 14, 37), (6, 31, 39), bl), ((26, 14, 37), (28, 31, 39), bl),
         ((4, 31, 20), (28, 32, 39), bl)]
    for z0 in (20, 36):
        for x0, x1 in ((0, 4), (28, 32)):
            e.append(((x0, 0, z0), (x1, 9, z0 + 9), {"east": tyr, "west": tyr, "north": bl, "south": bl, "up": bl, "down": bl}))
    return e


def slice_parts(boxes, cells_x, cells_z):
    """One list of elements per block the vehicle covers, part = j * cells_x + i, in that block's own coordinates."""
    parts = []
    for j in range(cells_z):
        for i in range(cells_x):
            cx0, cz0 = i * 16, j * 16
            els = []
            for (f, t, uv) in boxes:
                x0, x1 = max(f[0], cx0), min(t[0], cx0 + 16)
                z0, z1 = max(f[2], cz0), min(t[2], cz0 + 16)
                if x1 - x0 < 0.01 or z1 - z0 < 0.01:
                    continue
                faces = ["up", "down"]
                if abs(x0 - f[0]) < 1e-6: faces.append("west")
                if abs(x1 - t[0]) < 1e-6: faces.append("east")
                if abs(z0 - f[2]) < 1e-6: faces.append("north")
                if abs(z1 - t[2]) < 1e-6: faces.append("south")
                els.append(box((x0 - cx0, f[1], z0 - cz0), (x1 - cx0, t[1], z1 - cz0), uv, faces=faces))
            parts.append(els)
    return parts


lang = json.load(open(R + "lang/en_us.json"))


def vehicle(name, title, boxes, cx, cz):
    parts = slice_parts(boxes, cx, cz)
    variants = {}
    for p, els in enumerate(parts):
        m = f"backrooms:block/{name}_p{p}"
        w(R + f"models/block/{name}_p{p}.json", {"textures": {"t": S.ref, "particle": S.ref}, "elements": els})
        for f, y in ROT.items():
            d = {"model": m}
            if y:
                d["y"] = y
            variants[f"facing={f},part={p}"] = d
    w(R + f"blockstates/{name}.json", {"variants": variants})
    # the item: the whole thing, shrunk to fit
    whole = [box(f, t, uv) for (f, t, uv) in boxes]
    lo = [min(e["from"][k] for e in whole) for k in range(3)]
    hi = [max(e["to"][k] for e in whole) for k in range(3)]
    sc = 44 / max(h - l for l, h in zip(lo, hi))                            # the longest side 44 px, centred on the block: within -16..32
    for e in whole:
        for key in ("from", "to"):
            e[key] = [8 + (v - (lo[k] + hi[k]) / 2) * sc if k != 1 else (v - lo[1]) * sc for k, v in enumerate(e[key])]
    w(R + f"models/item/{name}.json", {"textures": {"t": S.ref, "particle": S.ref}, "elements": whole, "display": scaled_display(0.9)})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    lang[f"block.backrooms.{name}"] = title


for k, cell in body.items():
    vehicle(f"l94_car_{k}", f"Old Car ({k.title()})", car_boxes(cell), 2, 5)
vehicle("l94_milk_van", "Milk Van", van_boxes(), 2, 6)
vehicle("fisher_mill_big_forklift", "Rusted Forklift", forklift_boxes(), 2, 3)
w(R + "lang/en_us.json", lang)
print("vehicles done")
