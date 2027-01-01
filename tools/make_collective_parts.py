#!/usr/bin/env python3
"""The redone Collective's fittings (run after make_collective.py, whose first models some of these replace) and concrete parts:
doors with frames, hinges and handles, caged lamps, rails, pipes and ducts, ledges, fins, coffers, parapets, floor grating, surveyors' chalk.

Everything on a wall has its back at z = 16 and looks north.

    python3 tools/make_collective_parts.py
"""
import json
import sys

import numpy as np

sys.path.insert(0, "tools")
from modelkit import R, ROT, Sheet, box, fill, model, rot, scaled_display, soft_noise, solid, w

raw = open(R + "lang/en_us.json").read()
lang = json.loads(raw)
INDENT = len(raw.split("\n")[1]) - len(raw.split("\n")[1].lstrip())
ASCII, TAIL = raw.isascii(), "\n" if raw.endswith("\n") else ""
S = Sheet("col_parts", grid=8, px=32)
c = {}


def cell(key, f):
    c[key] = S.cell(key, f)


def painted(col, chips=(96, 70, 52), wear=.70, streak=True):
    """Old paint on steel: chipped to rust, dirtier towards the foot."""
    def d(f, r, p):
        a = solid(col, 7, .12)(f, r, p).astype(float)
        a[..., :3] *= np.linspace(1.03, .90, p)[:, None, None]
        m = (soft_noise(r, p, 11) * .62 + soft_noise(r, p, 5) * .38) > wear + .03
        a[m, :3] = np.array(chips) * r.uniform(.8, 1.15, (m.sum(), 1))
        e = np.zeros_like(m); e[1:] = m[:-1]
        a[e & ~m, :3] *= .8
        if streak:
            for x in r.integers(3, p - 3, 3):
                y0 = int(r.integers(0, p // 2)); a[y0:y0 + 12, x, :3] *= np.linspace(.78, 1, 12)[:len(a[y0:y0 + 12]), None]
        return a
    return d


def conc(tone=(146, 143, 136)):
    def d(f, r, p):
        a = fill(tone, p).astype(float)
        a[..., :3] *= (.93 + .14 * soft_noise(r, p, 5))[..., None] * (1 + r.normal(0, .035, (p, p, 1)))
        a[r.random((p, p)) > .985, :3] *= .75
        return a
    return d


def drawn(base, marks):
    """marks(a, r, p) draws on what base makes."""
    def d(f, r, p):
        a = base(f, r, p).astype(float); marks(a, r, p); return a
    return d


def rivets(a, r, p):
    for x in (2, p - 4):
        for y in range(3, p - 2, 6): a[y:y + 2, x:x + 2, :3] *= .72; a[y, x, :3] *= 1.6


def slots(n, w_=2, dark=.25):
    def m(a, r, p):
        for k in range(n):
            y = 4 + k * (p - 8) // n; a[y:y + w_, 4:p - 4, :3] *= dark; a[y + w_, 4:p - 4, :3] *= 1.18
    return m


def mesh(a, r, p):
    a[..., 3] = 0
    for k in range(0, p, 4): a[k, :, 3] = 255; a[:, k, 3] = 255


cell("door", drawn(painted((108, 116, 112)), rivets))
cell("steel", painted((124, 126, 125), wear=.76))
cell("frame", painted((74, 78, 78), wear=.78))
cell("dark", lambda f, r, p: fill((14, 14, 15), p))
cell("worn", solid((158, 156, 148), 8, .2))                                   # where hands have been
cell("wood", drawn(solid((52, 40, 32), 7, .15), lambda a, r, p: a.__setitem__((slice(None), slice(None), slice(0, 3)), a[..., :3] * (.88 + .12 * np.sin(np.arange(p) / 1.6 + np.sin(np.arange(p) / 5))[None, :, None]))))
cell("tube", lambda f, r, p: fill((246, 250, 244), p))
cell("tube_off", solid((146, 148, 146), 4, .3))
cell("warm", lambda f, r, p: fill((255, 226, 158), p))
cell("warm_off", solid((104, 96, 76), 6, .2))
cell("red", lambda f, r, p: fill((255, 74, 48), p))
cell("mesh", drawn(painted((90, 92, 90), streak=False), mesh))
cell("conc", conc())
cell("conc_low", conc((112, 109, 103)))
cell("conc_edge", drawn(conc((158, 155, 147)), lambda a, r, p: [a.__setitem__((slice(0, int(r.integers(1, 5))), slice(x, x + 3), slice(0, 3)), a[0:1, x:x + 3, :3] * .72) for x in r.integers(0, p - 3, 4)]))
cell("pipe", painted((116, 104, 92), wear=.62))
cell("pipe2", painted((92, 104, 104), wear=.72))
cell("lag", drawn(solid((168, 160, 142), 9, .1), lambda a, r, p: [a.__setitem__((slice(None), slice(x, x + 1), slice(0, 3)), a[:, x:x + 1, :3] * .72) for x in range(0, p, 8)]))
cell("duct", drawn(painted((136, 140, 140), wear=.86), lambda a, r, p: [a.__setitem__((slice(None), slice(x, x + 2), slice(0, 3)), a[:, x:x + 2, :3] * (.75 if x else 1.15)) for x in (0, p - 2)]))
cell("vent", drawn(painted((112, 114, 112), wear=.8), slots(6)))
cell("panel", drawn(painted((122, 132, 124), wear=.8), lambda a, r, p: (a.__setitem__((slice(5, 10), slice(6, 26), slice(0, 3)), (36, 38, 38)), a.__setitem__((slice(14, 20), slice(12, 20), slice(0, 3)), (196, 164, 44)), a.__setitem__((slice(16, 18), slice(15, 17), slice(0, 3)), (30, 28, 24)))))
cell("cable", solid((34, 34, 36), 5, .1))
cell("cable2", solid((78, 44, 38), 6, .1))


def chalk(kind):
    def d(f, r, p):
        a = np.zeros((p, p, 4)); a[..., :3] = (226, 224, 214)
        y, x = np.mgrid[0:p, 0:p].astype(float)
        def stroke(x0, y0, x1, y1, t=1.5):
            l = np.hypot(x1 - x0, y1 - y0); u = np.clip(((x - x0) * (x1 - x0) + (y - y0) * (y1 - y0)) / l ** 2, 0, 1)
            dist = np.hypot(x - x0 - u * (x1 - x0), y - y0 - u * (y1 - y0)); a[(dist < t) & (r.random((p, p)) > .22), 3] = 255
        if kind == "x": stroke(8, 8, 24, 23); stroke(23, 8, 9, 24)                                            # nothing this way
        if kind == "left": stroke(26, 16, 6, 16.6); stroke(6, 16.6, 13, 10); stroke(6, 16.6, 12, 23)
        if kind == "right": stroke(6, 16, 26, 15.4); stroke(26, 15.4, 19, 9.5); stroke(26, 15.4, 20, 22)
        if kind == "up": stroke(16, 26, 15.6, 6); stroke(15.6, 6, 9, 13); stroke(15.6, 6, 22, 12)
        return a
    return d


for k in ("x", "left", "right", "up"): cell("chalk_" + k, chalk(k))
S.save()


def faces(front, side, top=None, back=None):
    return {"north": front, "south": back or side, "east": side, "west": side, "up": top or side, "down": side}


def sub(k, x0, y0, x1, y1):
    """Part of a swatch, in sixteenths of it."""
    u, v, U, V = c[k]; q = (U - u) / 16
    return [u + x0 * q, v + y0 * q, u + x1 * q, v + y1 * q]


def strip(k, x0, x1):
    """A face for something long and thin: the swatch's full length, a sliver of its width."""
    return sub(k, 0, x0, 16, x1)


def m(name, els): return model(name, S, els)


def fv(mm): return {f"facing={f}": {"model": mm} | ({"y": y} if y else {}) for f, y in ROT.items()}


def item(name, mm, title):
    w(R + f"models/item/{name}.json", {"parent": mm, "display": scaled_display(1.0)})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    lang[f"block.backrooms.{name}"] = title


def deco(name, title, els, variants=None):
    mm = m(name, els)
    w(R + f"blockstates/{name}.json", {"variants": variants or fv(mm)})
    item(name, mm, title)
    return mm


def pipe(y, z, d, k, x0=0, x1=16, collar=()):
    """A round pipe along x: two boxes crossing at 45 degrees, which reads as eight sides."""
    h, t = d / 2, d * .2071
    side = {"up": strip(k, 0, 6), "down": strip(k, 10, 16), "north": strip(k, 5, 11), "south": strip(k, 5, 11), "east": sub(k, 4, 4, 12, 12), "west": sub(k, 4, 4, 12, 12)}
    out = [box((x0, y - h, z - t), (x1, y + h, z + t), side), box((x0, y - t, z - h), (x1, y + t, z + h), side),
           box((x0, y - h, z - t), (x1, y + h, z + t), side, rot=rot("x", 45, (8, y, z))), box((x0, y - t, z - h), (x1, y + t, z + h), side, rot=rot("x", 45, (8, y, z)))]
    for x in collar: out.append(box((x, y - h - .5, z - h - .5), (x + 1.5, y + h + .5, z + h + .5), c["frame"]))
    return out


# doors: a frame, a leaf set back in it, hinges, a kick plate, a handle worn bright
def leaf(k, top):
    e = [box((0, 0, 12), (1.5, 16, 16), c["frame"]), box((14.5, 0, 12), (16, 16, 16), c["frame"]),
         box((1.5, 0, 14), (14.5, 14.5 if top else 16, 15.5), faces(c[k], c["frame"]))]
    if top: e += [box((1.5, 14.5, 12), (14.5, 16, 16), c["frame"]), box((1, 9, 13.2), (2.4, 12, 14.2), c["steel"])]
    else: e += [box((2.2, .6, 13.7), (13.8, 4, 14), c["steel"]), box((1, 4.5, 13.2), (2.4, 7.5, 14.2), c["steel"])]
    return e


lever = [box((11.4, 11.5, 13.3), (13.2, 15.5, 14), c["steel"]), box((9.2, 13.4, 12.4), (12.8, 14.4, 13.2), c["worn"]), box((11.8, 13.4, 13), (12.8, 14.4, 13.6), c["worn"])]
deco("col_steel_door", "Steel Door", leaf("door", False) + lever)
deco("col_steel_door_top", "Steel Door (Top)", leaf("door", True) + [box((5, 5, 13.6), (11, 9, 14), c["frame"]), box((5.7, 5.7, 13.5), (10.3, 8.3, 13.6), c["dark"], faces=("north",))])
deco("col_dark_door", "Dark Door", [box((0, 0, 14), (16, 16, 15.5), faces(c["wood"], c["wood"]))] + [box((x0, y0, 13.6), (x1, y1, 14), c["wood"]) for x0, y0, x1, y1 in ((0, 0, 2.5, 16), (13.5, 0, 16, 16), (2.5, 0, 13.5, 2.5), (2.5, 13.5, 13.5, 16))])

# the first room, very small, in a box with no front (and on its floor, another)
for q, col in dict(lr_wall=(196, 178, 140), lr_floor=(146, 112, 86), lr_ceil=(226, 220, 204), lr_box=(118, 80, 48), lr_blue=(74, 100, 150), lr_sheet=(232, 228, 214), lr_dark=(92, 62, 40), lr_sofa=(112, 122, 92), lr_grey=(120, 122, 118), lr_leaf=(76, 112, 62)).items():
    cell(q, solid(col, 6, .1))
lr = [box((1, 0, 2), (15, .6, 14), {f: c["lr_floor" if f == "up" else "lr_box"] for f in ("north", "south", "east", "west", "up", "down")}),
      box((1, 9.4, 2), (15, 10, 14), {f: c["lr_ceil" if f == "down" else "lr_box"] for f in ("north", "south", "east", "west", "up", "down")}),
      box((1, .6, 2), (1.6, 9.4, 14), {f: c["lr_wall" if f == "east" else "lr_box"] for f in ("north", "south", "east", "west")}),
      box((14.4, .6, 2), (15, 9.4, 14), {f: c["lr_wall" if f == "west" else "lr_box"] for f in ("north", "south", "east", "west")}),
      box((1.6, .6, 13.4), (14.4, 9.4, 14), {"north": c["lr_wall"], "south": c["lr_box"]}),
      box((6.6, 9.1, 7), (9.4, 9.4, 8.4), c["warm"], light=15)]
for a, b, q in (((2, .6, 9.6), (4.6, 1.8, 13.2), "lr_blue"), ((2, 1.8, 11.8), (4.6, 2.2, 13.2), "lr_sheet"), ((2, .6, 13), (4.6, 3, 13.4), "lr_dark"), ((5.2, .6, 12.4), (6.2, 1.9, 13.4), "lr_dark"),
                ((7.6, .6, 11.8), (9.8, 2.2, 13.2), "lr_sheet"), ((12.8, .6, 10), (14.2, 5, 12.4), "lr_dark"), ((12.6, 1.9, 5), (14.2, 2.3, 8), "lr_dark"), ((12.8, .6, 5.1), (14, 1.9, 5.6), "lr_dark"),
                ((12.8, .6, 7.4), (14, 1.9, 7.9), "lr_dark"), ((13, 2.3, 5.9), (14.1, 3.6, 7.1), "lr_grey"), ((1.8, .6, 4.4), (3.4, 1.5, 7.4), "lr_sofa"), ((1.8, 1.5, 4.4), (2.4, 2.6, 7.4), "lr_sofa"),
                ((9.6, 1.6, 2.8), (11.8, 1.9, 4.8), "lr_dark"), ((10.5, .6, 3.6), (10.9, 1.6, 4), "lr_dark"), ((2, .6, 2.6), (2.9, 1.3, 3.5), "lr_box"), ((1.9, 1.3, 2.5), (3, 3, 3.6), "lr_leaf"),
                ((6.6, 4.6, 13.2), (8.4, 6.2, 13.4), "lr_dark"), ((6.8, 4.8, 13.1), (8.2, 6, 13.2), "lr_blue")):
    lr.append(box(a, b, c[q]))
lr += [box((7.2, .6, 7.2), (8.8, 1.8, 8.6), {"north": c["warm"], "south": c["lr_box"], "east": c["lr_box"], "west": c["lr_box"], "up": c["lr_box"]})]
lm = m("col_little_room", lr)
w(R + "blockstates/col_little_room.json", {"variants": {k2: q for f, q in fv(lm).items() for k2 in (f,)}})
item("col_little_room", lm, "Little Room")
S.save()
w(R.replace("assets/backrooms", "data/backrooms") + "loot_table/blocks/col_little_room.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "backrooms:col_little_room"}]}]})


# lamps
def caged(tube, light):
    """A fat tube in its fitting: the guard round it is thin, so that it's the light you see."""
    e = [box((0, 14.2, 4), (16, 16, 12), c["steel"]), box((.8, 10.8, 5.6), (15.2, 14.2, 10.4), tube, light=light, shade=not light), box((0, 10.6, 5.2), (.8, 14.2, 10.8), c["frame"]), box((15.2, 10.6, 5.2), (16, 14.2, 10.8), c["frame"])]
    return e + [box((x, 10.4, 5.2), (x + .3, 14.2, 10.8), {k: c["frame"] for k in ("east", "west", "down", "north", "south")}) for x in (5.2, 10.5)]


on, off = m("col_strip_light_on", caged(c["tube"], 15)), m("col_strip_light_off", caged(c["tube_off"], 0))
w(R + "blockstates/col_strip_light.json", {"variants": {f"axis={a},failing={f},lit={l}": {"model": on if l == "true" else off} | ({"y": 90} if a == "z" else {}) for a in "xz" for f in ("false", "true") for l in ("false", "true")}})
item("col_strip_light", on, "Caged Strip Light")
bon, boff = (m(f"col_bulb_{n}", [box((7.7, 9.5, 7.7), (8.3, 16, 8.3), c["cable"]), box((6.8, 15.2, 6.8), (9.2, 16, 9.2), c["frame"]), box((6.9, 8, 6.9), (9.1, 10, 9.1), c["frame"]),
                                box((6.5, 5.2, 6.5), (9.5, 8, 9.5), c[k], light=l), box((7, 4.6, 7), (9, 5.2, 9), c[k], light=l)]) for n, k, l in (("on", "warm", 15), ("off", "warm_off", 0)))
item("col_bulb", bon, "Hanging Bulb")
def bulkhead(k):
    return [box((3.5, 4.5, 14.8), (12.5, 11.5, 16), c["frame"]), box((4.5, 5.5, 12.8), (11.5, 10.5, 14.8), c[k], light=15), box((3.5, 7.6, 12.3), (12.5, 8.4, 12.8), c["steel"])] + [box((x, 4.5, 12.3), (x + .7, 11.5, 12.8), c["steel"]) for x in (4.2, 7.65, 11.1)] + [box((7, 11.5, 15), (9, 16, 16), c["steel"])]
deco("col_bulkhead_light", "Bulkhead Light", bulkhead("warm"))
deco("col_emergency_light", "Emergency Light", bulkhead("red"))

# rails and edges
RAIL = (pipe(15, 15, 1.6, "steel") + pipe(8.5, 15, 1.1, "steel") + [box((x, 0, 14.4), (x + 1.2, 14.4, 15.6), c["steel"]) for x in (.2, 14.6)] + [box((x - .6, 0, 13.7), (x + 1.8, .5, 16), c["frame"]) for x in (.6, 14.8)] + [box((0, .8, 14.8), (16, 3, 15.2), c["frame"])])


def quarter(e):
    """A part, turned a quarter clockwise seen from above."""
    e = json.loads(json.dumps(e))
    (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
    e["from"], e["to"] = [16 - z1, y0, x0], [16 - z0, y1, x1]
    to = {"north": "east", "east": "south", "south": "west", "west": "north"}
    e["faces"] = {to.get(k, k): f for k, f in e["faces"].items()}
    if "rotation" in e:
        x, y, z = e["rotation"]["origin"]
        e["rotation"] = {**e["rotation"], "axis": "z", "origin": [16 - z, y, x]}
    return e


deco("col_railing", "Railing", RAIL)
deco("col_railing_corner", "Corner Railing", RAIL + [quarter(e) for e in RAIL])
deco("col_ledge", "Concrete Ledge", [box((0, 12, 0), (16, 16, 16), {**{k: strip("conc_edge", 0, 4) for k in ("north", "south", "east", "west")}, "up": c["conc"], "down": c["conc_low"]})])
deco("col_fin", "Concrete Fin", [box((5.5, 0, 6), (10.5, 16, 16), {"north": sub("conc_edge", 5, 0, 10, 16), "east": sub("conc", 0, 0, 10, 16), "west": sub("conc", 6, 0, 16, 16), "up": c["conc"], "down": c["conc_low"]})])
deco("col_parapet", "Concrete Parapet", [box((0, 0, 11), (16, 14, 16), faces(c["conc"], c["conc"], back=c["conc"])), box((0, 14, 10.2), (16, 16, 16), {**{k: strip("conc_edge", 0, 2) for k in ("north", "south", "east", "west")}, "up": strip("conc_edge", 6, 12), "down": c["conc_low"]})])
rib = {**{k: strip("conc", 0, 9) for k in ("north", "south", "east", "west")}, "down": c["conc_edge"]}
w(R + "blockstates/col_coffer.json", {"variants": {"": {"model": (cf := m("col_coffer", [box((0, 9, 0), (16, 16, 16), {**{k: strip("conc", 0, 7) for k in ("north", "south", "east", "west")}, "up": c["conc"], "down": c["conc_low"]}),
    box((0, 0, 0), (16, 9, 2), rib), box((0, 0, 14), (16, 9, 16), rib), box((0, 0, 2), (2, 9, 14), rib), box((14, 0, 2), (16, 9, 14), rib)]))}}})
item("col_coffer", cf, "Coffered Ceiling")
deco("col_grating", "Floor Grating", [box((0, 14, 0), (16, 15.8, .8), c["steel"]), box((0, 14, 15.2), (16, 15.8, 16), c["steel"])] + [box((x, 14.2, .8), (x + .5, 15.8, 15.2), c["steel"]) for x in np.arange(.2, 16, 1.5)] + [box((0, 14.4, z), (16, 15, z + .5), c["frame"]) for z in (5, 10.5)])

# what runs along the walls and ceilings
deco("col_pipes", "Wall Pipes", pipe(12.5, 13, 4, "pipe", collar=(3,)) + pipe(7.2, 13.8, 2.6, "pipe2", collar=(11,)) + pipe(3.6, 14.4, 1.6, "lag") + [box((7.4, 1.5, 15.2), (8.6, 15.5, 16), c["frame"])])
deco("col_duct", "Ventilation Duct", [box((0, 5, 2), (16, 15, 14), {"north": c["duct"], "south": c["duct"], "down": c["duct"], "up": c["duct"], "east": c["dark"], "west": c["dark"]}), box((.1, 4.4, 1.4), (1.5, 15.6, 14.6), c["steel"]), box((8, 4.4, 1.2), (8.8, 5, 14.8), c["frame"])] + [box((8, 4.4, z), (8.8, 16, z + .8), c["frame"]) for z in (1.2, 14)])
deco("col_cable_run", "Cable Run", [box((0, 11, 12.4), (16, 11.5, 16), c["mesh"]), box((0, 11, 12.2), (16, 12.6, 12.6), c["steel"])] + [box((0, 11.5, z), (16, 11.5 + h, z + h), c[k]) for z, h, k in ((12.9, .9, "cable"), (13.9, 1.1, "cable2"), (15.1, .8, "cable"))])
deco("col_vent", "Ventilation Grille", [box((2, 2, 15), (14, 14, 16), faces(c["dark"], c["steel"]))] + [box((2, y, 14.4), (14, y + .5, 15.4), c["steel"], rot=rot("x", 22.5, (8, y, 15))) for y in np.arange(3.2, 13, 1.6)]
     + [box((1.4, 1.4, 14.2), (14.6, 2.6, 16), c["frame"]), box((1.4, 13.4, 14.2), (14.6, 14.6, 16), c["frame"]), box((1.4, 2.6, 14.2), (2.6, 13.4, 16), c["frame"]), box((13.4, 2.6, 14.2), (14.6, 13.4, 16), c["frame"])])
deco("col_electrical_panel", "Electrical Panel", [box((3, 2, 13), (13, 14, 16), faces(c["frame"], c["steel"])), box((3.5, 2.5, 12.6), (12.5, 13.5, 13), faces(c["panel"], c["steel"])), box((11.3, 7, 12), (12, 9, 12.6), c["worn"]), box((7, 14, 14.2), (9, 16, 15.8), c["cable"])])

# the surveyors' chalk: which way they went, and where there was nothing
v = {}
for i, k in enumerate(("x", "left", "right", "up")):
    mm = m(f"col_chalk_{k}", [box((0, 0, 15.9), (16, 16, 15.9), c["chalk_" + k], faces=("north",))])
    v |= {f"facing={f},way={i}": {"model": mm} | ({"y": y} if y else {}) for f, y in ROT.items()}
w(R + "blockstates/col_chalk.json", {"variants": v}); item("col_chalk", "backrooms:block/col_chalk_left", "Surveyors' Chalk Mark")

w(R + "blockstates/col_way_up.json", {"variants": {"": {"model": "backrooms:block/pr_drain"}}}); item("col_way_up", "backrooms:block/pr_drain", "Drain Cover (underside)")
with open(R + "lang/en_us.json", "w") as f: f.write(json.dumps(lang, indent=INDENT, ensure_ascii=ASCII) + TAIL)          # (as it was found)
