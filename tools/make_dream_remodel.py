#!/usr/bin/env python3
"""The Dreamworld's look since the remodel of 27 Dec 2026 (run after make_dreamworld.py: it replaces most of what that one draws).

    PYTHONPATH=tools python3 tools/make_dream_remodel.py

Plain, clean materials as in references/dreamworld: one mossy green on every side of the ground, smooth white, grey, blue and pink
walls, pale blue framed glass, red-brown seats, dark boards. All drawn here, 16 pixels a block.
"""
import json

import numpy as np
from PIL import Image

from modelkit import R, scaled_display, w

LANG = R + "lang/en_us.json"
lang = json.load(open(LANG))
T = R + "textures/block/"
B = "backrooms:block/"


def rng(name):
    return np.random.default_rng(sum(ord(c) * (i + 11) for i, c in enumerate(name)) + 2712)


def save(name, a):
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).save(T + name + ".png")


def blank(alpha=255):
    a = np.zeros((16, 16, 4))
    a[..., 3] = alpha
    return a


def wrapnoise(r, k):
    """Blobby noise that tiles, 0..1."""
    n = r.random((16, 16))
    for _ in range(k):
        n = (n + np.roll(n, 1, 0) + np.roll(n, 1, 1) + np.roll(n, -1, 0) + np.roll(n, -1, 1)) / 5
    return (n - n.min()) / (n.max() - n.min())


def smooth(name, base, amp=2.0, alpha=255):
    """Smooth painted wall: next to nothing on it."""
    r = rng(name)
    a = blank(alpha)
    a[..., :3] = np.array(base, float) + ((wrapnoise(r, 2) - .5) * 2 * amp + r.normal(0, amp * .35, (16, 16)))[..., None]
    return a


def pal(name, colours, k=1, weights=None):
    """Clustered pixels out of a short list of colours, dark to light."""
    r = rng(name)
    n = wrapnoise(r, k) * .72 + r.random((16, 16)) * .28
    order = np.argsort(np.argsort(n.ravel())).reshape(16, 16) / 256
    cum = np.cumsum(weights or [1 / len(colours)] * len(colours))
    a = blank()
    a[..., :3] = np.array(colours, float)[np.minimum(np.searchsorted(cum, order, side="right"), len(colours) - 1)]
    return a


def boards(name, colours, seam, rows=4, joints=True):
    r = rng(name)
    a = blank()
    h = 16 // rows
    for i in range(rows):
        run = 0
        for y in range(i * h, (i + 1) * h):
            c = np.array(colours[r.integers(0, len(colours))], float)
            for x in range(16):
                if run <= 0:
                    c = np.array(colours[r.integers(0, len(colours))], float)
                    run = r.integers(2, 7)
                run -= 1
                a[y, x, :3] = c
        a[(i + 1) * h - 1, :, :3] = np.array(seam, float) + r.normal(0, 4, (16, 1))
        if joints:
            a[i * h:(i + 1) * h - 1, (3 + i * 7) % 16, :3] *= .87
    return a


def lang_(name, title):
    lang[f"block.backrooms.{name}"] = title


def item(name, title, model=None):
    w(R + f"models/item/{name}.json", {"parent": model or B + name, "display": scaled_display(1.0)})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    lang_(name, title)


def flat(name, title, tex):
    w(R + f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": B + tex}})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    lang_(name, title)


def cube(name, title, tex=None):
    w(R + f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": B + (tex or name)}})
    w(R + f"blockstates/{name}.json", {"variants": {"": {"model": B + name}}})
    item(name, title)


def stairs(name, title, tex):
    for kind, parent in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
        w(R + f"models/block/{name}{kind}.json", {"parent": f"minecraft:block/{parent}", "textures": {"bottom": B + tex, "top": B + tex, "side": B + tex}})
    v = {}
    for facing, y in {"east": 0, "south": 90, "west": 180, "north": 270}.items():
        for half in ("bottom", "top"):
            for shape, k, extra in (("straight", "", 0), ("inner_left", "_inner", -90), ("inner_right", "_inner", 0), ("outer_left", "_outer", -90), ("outer_right", "_outer", 0)):
                yy = (y + extra + (90 if half == "top" and shape != "straight" else 0)) % 360
                for wl in ("false", "true"):
                    v[f"facing={facing},half={half},shape={shape},waterlogged={wl}"] = {"model": B + name + k} | ({"y": yy} if yy else {}) | (
                        {"x": 180} if half == "top" else {}) | ({"uvlock": True} if yy or half == "top" else {})
    w(R + f"blockstates/{name}.json", {"variants": v})
    item(name, title)


def slab(name, title, tex):
    for kind, parent in (("", "slab"), ("_top", "slab_top")):
        w(R + f"models/block/{name}{kind}.json", {"parent": f"minecraft:block/{parent}", "textures": {"bottom": B + tex, "top": B + tex, "side": B + tex}})
    v = {}
    for wl in ("false", "true"):
        v[f"type=bottom,waterlogged={wl}"] = {"model": B + name}
        v[f"type=top,waterlogged={wl}"] = {"model": B + name + "_top"}
        v[f"type=double,waterlogged={wl}"] = {"model": B + tex}
    w(R + f"blockstates/{name}.json", {"variants": v})
    item(name, title)


def el(x0, y0, z0, x1, y1, z1, tex, emit=0, rot=None, skip=(), uv=None):
    f = {}
    for side in ("north", "south", "east", "west", "up", "down"):
        if side in skip:
            continue
        u = uv or {"north": [16 - x1, 16 - y1, 16 - x0, 16 - y0], "south": [x0, 16 - y1, x1, 16 - y0], "east": [16 - z1, 16 - y1, 16 - z0, 16 - y0],
                   "west": [z0, 16 - y1, z1, 16 - y0], "up": [x0, z0, x1, z1], "down": [x0, 16 - z1, x1, 16 - z0]}[side]
        f[side] = {"texture": f"#{tex}", "uv": [min(16, max(0, q)) for q in u]}
    e = {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": f}
    if emit:
        e["light_emission"] = emit
    if rot:
        e["rotation"] = {"origin": rot[0], "axis": rot[1], "angle": rot[2]}
    return e


def model(name, tex, elements, ao=True):
    first = next(iter(tex.values()))
    w(R + f"models/block/{name}.json", {"parent": "minecraft:block/block", "ambientocclusion": ao, "textures": {"particle": B + first} | {k: B + v for k, v in tex.items()}, "elements": elements})


def decor(name, title, tex, elements, turn=True, ao=True):
    """A thing that faces a way (north as drawn)."""
    model(name, tex, elements, ao)
    w(R + f"blockstates/{name}.json", {"variants": {f"facing={f}": {"model": B + name} | ({"y": y} if y and turn else {}) for f, y in
                                                    (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    item(name, title)


def cross_tall(name, title, tex, h, tex_h=16, n=2):
    """A plant of crossed cards, up to two blocks high."""
    els = []
    for ang in ((45, -45) if n == 2 else (22.5, -22.5, 67.5)):
        a = ang if abs(ang) <= 45 else ang - 90
        for axis in (("z",) if abs(ang) <= 45 else ("x",)):
            fr, to = ([.5, 0, 8], [15.5, h, 8]) if axis == "z" else ([8, 0, .5], [8, h, 15.5])
            sides = ("north", "south") if axis == "z" else ("east", "west")
            els.append({"from": fr, "to": to, "shade": False, "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": a, "rescale": abs(a) == 45},
                        "faces": {s: {"texture": "#c", "uv": [0, 0, 16, 16]} for s in sides}})
    w(R + f"models/block/{name}.json", {"ambientocclusion": False, "textures": {"particle": B + tex, "c": B + tex}, "elements": els})
    w(R + f"blockstates/{name}.json", {"variants": {"": [{"model": B + name}, {"model": B + name, "y": 90}, {"model": B + name, "y": 180}, {"model": B + name, "y": 270}]}})
    flat(name, title, tex)


# ================================================================ the ground: one green, all the way down
G = [(96, 113, 42), (111, 129, 49), (126, 145, 56), (140, 159, 63), (154, 172, 72)]
save("dream_grass_top", pal("dream_grass", G, 1, [.12, .24, .30, .22, .12]))
for n, t, tex in (("dream_grass", "Dream Turf", "dream_grass_top"),):
    w(R + f"models/block/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": B + tex}})
    w(R + f"blockstates/{n}.json", {"variants": {"": [{"model": B + n}, {"model": B + n, "y": 90}, {"model": B + n, "y": 180}, {"model": B + n, "y": 270}]}})
    item(n, t)
L = [(116, 160, 26), (128, 174, 32), (139, 186, 38), (150, 197, 45)]
save("dream_turf_light_top", pal("dream_lime", L, 1))
cube("dream_turf_light", "Light Striped Turf", "dream_turf_light_top")
save("dream_turf_dark_top", pal("dream_dark", [(92, 112, 38), (103, 124, 43), (113, 135, 48), (123, 146, 53)], 1))
cube("dream_turf_dark", "Dark Striped Turf", "dream_turf_dark_top")
save("dream_dirt", pal("dream_dirt", [(98, 72, 48), (114, 85, 58), (128, 97, 67), (142, 109, 76)]))
save("dream_stone", pal("dream_stone", [(128, 130, 132), (138, 140, 142), (147, 149, 151), (156, 158, 160)], 2))
lang["block.backrooms.dream_cliff"] = "Deep Dream Turf"
save("dream_cliff", pal("dream_cliff", [(62, 78, 32), (70, 87, 35), (78, 96, 39), (86, 105, 43)], 1))
decor("dream_lime_strip", "Mown Lime Strip", {"a": "dream_turf_light_top"}, [el(0, 0, 0, 16, 1, 16, "a")], turn=False)

# ================================================================ walls and roofs
for n, c in (("dream_plaster", (232, 233, 234)), ("dream_beam", (222, 225, 230)), ("dream_plaster_gray", (164, 173, 194)), ("dream_plaster_blue", (38, 148, 176)),
             ("dream_plaster_pink", (172, 104, 158)), ("dream_floor_gray", (208, 210, 213)), ("dream_path_dirt", (222, 207, 188)), ("dream_path_blue", (32, 116, 186)),
             ("dream_stripe", (236, 182, 26)), ("dream_trim_blue", (72, 126, 190))):
    save(n, smooth(n, c))
lang_("dream_path_dirt", "Cream Paving")
stairs("dream_white_stairs", "White Stairs", "dream_plaster")
slab("dream_white_slab", "White Slab", "dream_plaster")
slab("dream_cream_slab", "Cream Slab", "dream_path_dirt")
for n, c in (("dream_roof_gray", (92, 94, 98)), ("dream_roof_black", (40, 40, 46)), ("dream_roof_white", (214, 206, 200))):
    a = smooth(n, c, 3)
    a[7, :, :3] *= .86                                            # one soft line half way up, as if laid in half-courses
    a[15, :, :3] *= .82
    save(n, a)
slab("dream_roof_slab_white", "White Roof Slab", "dream_roof_white")
save("dream_window_black", smooth("dream_window_black", (17, 18, 22), 1.5))

# the towers of the city: rows of blue windows
a = smooth("dream_tower", (118, 142, 172), 2)
for y in range(16):
    for x in range(16):
        if y % 8 in (1, 2, 3, 4, 5) and x % 4 in (0, 1, 2):
            a[y, x, :3] = np.array((150, 188, 226)) * (1.06 - .035 * (y % 8))
save("dream_tower", a)

# the road: grey-brown grains lying mostly one way
r = rng("dream_asphalt")
a = blank()
a[..., :3] = (98, 94, 92)
for _ in range(74):
    y, x, n = r.integers(0, 16), r.integers(0, 16), r.integers(2, 5)
    c = [(76, 73, 73), (116, 110, 104), (88, 88, 84), (126, 121, 116), (104, 96, 90)][r.integers(0, 5)]
    for k in range(n):
        a[(y + k // 2) % 16, (x + k) % 16, :3] = c
save("dream_asphalt", a)
a = pal("dream_gravel_road", [(120, 120, 116), (136, 135, 130), (150, 149, 143), (164, 162, 156)], 1)
save("dream_gravel_road", a)
cube("dream_gravel_road", "Pale Road")

# ================================================================ boards
OAK = [(176, 140, 78), (188, 152, 88), (166, 130, 70), (196, 160, 96)]
save("dream_oak_panel", boards("dream_oak_panel", OAK, (112, 84, 42)))
save("dream_oak_floor", boards("dream_oak_floor", OAK, (118, 88, 46)))
save("dream_dark_boards", boards("dream_dark_boards", [(82, 58, 32), (92, 66, 38), (74, 52, 28)], (48, 33, 18)))
cube("dream_dark_boards", "Dark Ceiling Boards")
RED = [(108, 42, 36), (122, 50, 42), (96, 36, 32), (132, 56, 46)]
save("dream_seat", boards("dream_seat", RED, (62, 22, 20)))
cube("dream_seat_block", "Carriage Bench", "dream_seat")
w(R + "models/block/dream_seat.json", {"parent": "minecraft:block/cube_all", "textures": {"all": B + "dream_seat"}})      # (a double seat slab)
slab("dream_seat_slab", "Carriage Seat Slab", "dream_seat")
a = pal("dream_cobble", [(96, 98, 100), (118, 120, 122), (138, 140, 142), (156, 158, 160)], 1)
for (y, x) in ((3, 0), (3, 1), (4, 2), (4, 3), (3, 4), (2, 5), (1, 5), (0, 5), (4, 5), (5, 6), (6, 7), (6, 8), (5, 9), (4, 10), (3, 11), (3, 12), (2, 13), (1, 14), (7, 10), (8, 11), (9, 12), (9, 13), (9, 14), (8, 15),
               (9, 0), (10, 1), (10, 2), (10, 3), (11, 4), (12, 4), (13, 5), (14, 5), (15, 5), (10, 5), (9, 6), (8, 7), (12, 12), (13, 11), (14, 10), (15, 10), (11, 12), (10, 12)):
    a[y, x, :3] = (74, 76, 78)
save("dream_cobble", a)
cube("dream_cobble", "Grey Footing")
save("dream_bamboo", boards("dream_bamboo", [(214, 176, 62), (226, 190, 76), (202, 164, 54)], (164, 128, 36)))
cube("dream_bamboo", "Yellow Slats")
slab("dream_bamboo_slab", "Yellow Slat Bench", "dream_bamboo")

# ================================================================ green things in the villa
a = pal("dream_sofa", [(62, 106, 92), (78, 126, 108), (96, 146, 124), (118, 168, 142)], 1)
for (y, x) in [(q, p) for q in (0, 5, 10) for p in range(16)] + [(q + 5 * k, (3 + 6 * k + 8 * j) % 16) for k in range(3) for q in range(5) for j in range(2)]:
    a[min(y, 15), x, :3] *= .74
save("dream_sofa", a)
cube("dream_sofa", "Sea-Green Sofa")
stairs("dream_sofa_stairs", "Sea-Green Sofa Seat", "dream_sofa")
slab("dream_sofa_slab", "Sea-Green Sofa Cushion", "dream_sofa")
a = pal("dream_rug", [(120, 178, 30), (128, 188, 34), (136, 197, 40)], 1)
save("dream_rug", a)
decor("dream_rug", "Lime Rug", {"a": "dream_rug"}, [el(0, 0, 0, 16, 1, 16, "a")], turn=False)


def leafy(name, cols, holes):
    r = rng(name)
    a = pal(name, cols, 1)
    n = wrapnoise(r, 1) * .6 + r.random((16, 16)) * .4
    a[n < np.quantile(n, holes), 3] = 0
    return a


save("dream_leaves", leafy("dream_leaves", [(44, 62, 24), (58, 80, 30), (74, 98, 36), (92, 118, 46), (110, 136, 56)], .16))
save("dream_ivy", leafy("dream_ivy", [(38, 56, 26), (50, 72, 32), (64, 88, 40), (80, 106, 48)], .46))
decor("dream_ivy", "Ivy", {"a": "dream_ivy"}, [el(0, 0, 15.2, 16, 16, 15.2, "a", skip=("east", "west", "up", "down")),
                                                el(0, 0, 14.4, 16, 16, 14.4, "a", skip=("east", "west", "up", "down"), uv=[16, 0, 0, 16])], ao=False)
save("dream_trailer", leafy("dream_trailer", [(40, 54, 24), (54, 72, 30), (70, 92, 38), (88, 112, 46)], .40))
els = []
for q, (ang, off) in enumerate(((45, 0), (-45, 0), (0, 3), (0, -3))):
    els.append({"from": [1, 0, 8 + off], "to": [15, 16, 8 + off], "shade": False, "faces": {s: {"texture": "#a", "uv": [1, 0, 15, 16]} for s in ("north", "south")}}
               | ({"rotation": {"origin": [8, 8, 8], "axis": "y", "angle": ang}} if ang else {}))
els.append({"from": [8, 0, 1], "to": [8, 16, 15], "shade": False, "faces": {s: {"texture": "#a", "uv": [1, 0, 15, 16]} for s in ("east", "west")}})
decor("dream_trailer", "Hanging Greenery", {"a": "dream_trailer"}, els, turn=False, ao=False)

# ================================================================ glass
def glass(name, frame, tint, alpha, glint=True, inner=None):
    a = blank(alpha)
    a[..., :3] = tint
    for k in range(16):
        for y, x in ((0, k), (15, k), (k, 0), (k, 15)):
            a[y, x] = (*frame, 255 if alpha < 60 else min(255, alpha + 60))
    if glint:
        for y, x in ((3, 5), (4, 4), (5, 3), (3, 6), (11, 12), (12, 11), (10, 13)):
            a[y, x] = (*[min(255, q + 60) for q in tint], min(255, alpha + 90))
    return a


save("dream_glass", glass("dream_glass", (150, 186, 220), (132, 182, 238), 96, False))
save("dream_glass_frame", glass("dream_glass_frame", (92, 142, 196), (190, 216, 240), 26))
save("dream_glass_rose", glass("dream_glass_rose", (168, 128, 140), (196, 156, 170), 88))
save("dream_glass_top", smooth("dream_glass_top", (92, 142, 196)))
save("dream_glass_rose_top", smooth("dream_glass_rose_top", (168, 128, 140)))
a = glass("dream_globe", (196, 214, 214), (190, 212, 212), 150, False)
a[::4, :, :3] = (224, 234, 232)
save("dream_globe", a)
save("dream_glass_green", glass("dream_glass_green", (150, 196, 60), (164, 210, 84), 130, False))
for n, t in (("dream_glass", "Pale Blue Glass"), ("dream_globe", "Sky Globe Glass"), ("dream_glass_green", "Lime Glass")):
    cube(n, t)


def pane(name, title, tex, top):
    for part in ("post", "side", "side_alt", "noside", "noside_alt"):
        w(R + f"models/block/{name}_{part}.json", {"parent": f"minecraft:block/template_glass_pane_{part}", "textures": {"pane": B + tex, "edge": B + top}})
    m = lambda p: {"model": f"{B}{name}_{p}"}
    w(R + f"blockstates/{name}.json", {"multipart": [
        {"apply": m("post")},
        {"when": {"north": "true"}, "apply": m("side")}, {"when": {"east": "true"}, "apply": m("side") | {"y": 90}},
        {"when": {"south": "true"}, "apply": m("side_alt")}, {"when": {"west": "true"}, "apply": m("side_alt") | {"y": 90}},
        {"when": {"north": "false"}, "apply": m("noside")}, {"when": {"east": "false"}, "apply": m("noside_alt")},
        {"when": {"south": "false"}, "apply": m("noside_alt") | {"y": 90}}, {"when": {"west": "false"}, "apply": m("noside") | {"y": 270}}]})
    flat(name, title, tex)


pane("dream_pane", "Blue-Framed Window", "dream_glass_frame", "dream_glass_top")
pane("dream_pane_rose", "Carriage Window", "dream_glass_rose", "dream_glass_rose_top")

# ================================================================ cloud and mist
a = blank()
r = rng("cloud")
a[..., :3] = np.array((236, 241, 249)) + ((wrapnoise(r, 3) - .5) * 9)[..., None]
save("dream_cloud", a)
model("dream_cloud", {"a": "dream_cloud"}, [el(0, 0, 0, 16, 16, 16, "a", emit=13)], ao=False)
for f in json.load(open(R + "models/block/dream_cloud.json"))["elements"]:
    pass
m = json.load(open(R + "models/block/dream_cloud.json"))
for side, f in m["elements"][0]["faces"].items():
    f["cullface"] = side
m["elements"][0]["shade"] = False
w(R + "models/block/dream_cloud.json", m)
w(R + "blockstates/dream_cloud.json", {"variants": {"": {"model": B + "dream_cloud"}}})
item("dream_cloud", "Cloud")
a[..., 3] = 118
save("dream_mist", a)
m = json.loads(json.dumps(m).replace("dream_cloud", "dream_mist"))
w(R + "models/block/dream_mist.json", m)
w(R + "blockstates/dream_mist.json", {"variants": {"": {"model": B + "dream_mist"}}})
item("dream_mist", "Mist")

# ================================================================ lights
def panel(name, inner, rim):
    a = blank()
    r = rng(name)
    a[..., :3] = np.array(inner) + r.normal(0, 3, (16, 16, 1))
    if rim[1] > rim[0] + 20:
        for x in range(2, 16, 5):
            a[1:15, x, :3] = np.array(inner) * .95
    a[0], a[15], a[:, 0], a[:, 15] = ((*rim, 255),) * 4
    save(name, a)


panel("dream_glow_green", (232, 250, 218), (150, 204, 104))
panel("dream_lamp", (254, 254, 254), (246, 247, 250))
for n, t in (("dream_glow_green", "Green-Rimmed Light"), ("dream_lamp", "Daylight Panel")):
    m = {"parent": "minecraft:block/block", "textures": {"particle": B + n, "a": B + n}, "elements": [el(0, 0, 0, 16, 16, 16, "a", emit=15)]}
    m["elements"][0]["shade"] = False
    m["elements"][0]["light_emission"] = 15
    m["ambientocclusion"] = False
    for side, f in m["elements"][0]["faces"].items():
        f["cullface"] = side
    w(R + f"models/block/{n}.json", m)
save("dream_lamp_metal", smooth("dream_lamp_metal", (84, 82, 84), 5))
model("dream_strip_light", {"a": "dream_lamp", "m": "dream_plaster"}, [el(5, 13, 0, 11, 16, 16, "m"), el(6, 12.4, 0, 10, 13, 16, "a", emit=15)])
w(R + "blockstates/dream_strip_light.json", {"variants": {f"facing={f}": {"model": B + "dream_strip_light"} | ({"y": 90} if f in ("east", "west") else {}) for f in ("north", "south", "east", "west")}})
item("dream_strip_light", "Ceiling Light Strip")
model("dream_post_lamp", {"m": "dream_lamp_metal", "g": "dream_lamp_glass"}, [
    el(5, 1, 5, 11, 8, 11, "g", emit=15), el(5, 0, 5, 11, 1, 11, "m"), el(4.5, 8, 4.5, 11.5, 9, 11.5, "m"), el(6, 9, 6, 10, 11, 10, "m"), el(7.5, 11, 7.5, 8.5, 16, 8.5, "m"),
    *[el(x, 1, z, x + .6, 8, z + .6, "m") for x in (4.8, 10.6) for z in (4.8, 10.6)]])

# ================================================================ things
save("dream_curtain", smooth("dream_curtain", (232, 235, 242), 2.5))
decor("dream_curtain", "Curtain Board", {"a": "dream_curtain", "m": "dream_dark_boards"}, [      # a thin white board hung by its edge, standing a little open
    el(0, 0, 14.6, 15, 16, 15.6, "a", rot=([0, 8, 15], "y", 22.5))])
save("dream_chain", blank(0))
a = blank(0)
for x0 in (2, 10):
    for y in range(16):
        lk = y % 6
        if lk in (0, 3):
            a[y, x0:x0 + 4] = (*((62, 64, 74) if y % 12 < 6 else (50, 52, 62)), 255)
        elif lk in (1, 2):
            a[y, [x0, x0 + 3]] = (70, 72, 84, 255)
        else:
            a[y, x0 + 1:x0 + 3] = (56, 58, 68, 255)
save("dream_chain", a)
ch = []
for ang, u in ((45, 2), (-45, 10)):
    ch.append({"from": [6, 0, 8], "to": [10, 16, 8], "shade": False, "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": ang},
               "faces": {s: {"texture": "#a", "uv": [u, 0, u + 4, 16]} for s in ("north", "south")}})
decor("dream_chain", "Dark Chain", {"a": "dream_chain"}, ch, turn=False, ao=False)
# posts of the walkway and the parasols
model("dream_pole", {"a": "dream_bamboo"}, [el(6, 0, 6, 10, 16, 10, "a")])
w(R + "blockstates/dream_pole.json", {"variants": {f"facing={f}": {"model": B + "dream_pole"} for f in ("north", "south", "east", "west")}})
item("dream_pole", "Yellow Pole")
model("dream_white_post", {"a": "dream_plaster"}, [el(5, 0, 5, 11, 16, 11, "a")])
w(R + "blockstates/dream_white_post.json", {"variants": {f"facing={f}": {"model": B + "dream_white_post"} for f in ("north", "south", "east", "west")}})
item("dream_white_post", "White Post")
# a push button beside a door
save("dream_button", smooth("dream_button", (110, 112, 116), 3))
decor("dream_button", "Door Button", {"a": "dream_button"}, [el(5, 6, 15, 11, 10, 16, "a"), el(6.5, 7.2, 14.5, 9.5, 8.8, 15, "a")])

# doors: the white one with panes, and the red-brown one of the carriages
def doors(name, title, body, line, panes):
    top, bot = blank(), blank()
    r = rng(name)
    for a in (top, bot):
        a[..., :3] = np.array(body) + r.normal(0, 2, (16, 16, 1))
        a[:, 0, :3] = a[:, 15, :3] = np.array(body) * .82
        for y0 in (1, 9):
            for x0 in (2, 9):
                a[y0:y0 + 6, x0:x0 + 5, :3] = np.array(line)
                a[y0 + 1:y0 + 5, x0 + 1:x0 + 4, :3] = np.array(body) * .95
    top[0, :, :3] = np.array(body) * .82
    bot[15, :, :3] = np.array(body) * .8
    if panes:
        for y0 in (1, 9):
            for x0 in (2, 9):
                top[y0 + 1:y0 + 5, x0 + 1:x0 + 4] = (190, 206, 224, 120)
    bot[1:3, 13, :3] = np.array(line) * .5
    save(name + "_top", top)
    save(name + "_bottom", bot)
    v = {}
    for half in ("lower", "upper"):
        tb = "bottom" if half == "lower" else "top"
        for hinge in ("left", "right"):
            for op in ("false", "true"):
                w(R + f"models/block/{name}_{tb}_{hinge}{'_open' if op == 'true' else ''}.json", {
                    "parent": f"minecraft:block/door_{tb}_{hinge}{'_open' if op == 'true' else ''}", "textures": {"top": B + name + "_top", "bottom": B + name + "_bottom"}})
    for facing, y in (("east", 0), ("south", 90), ("west", 180), ("north", 270)):
        for half in ("lower", "upper"):
            tb = "bottom" if half == "lower" else "top"
            for hinge in ("left", "right"):
                for op in ("false", "true"):
                    yy = (y + (0 if op == "false" else 90 if hinge == "left" else 270)) % 360
                    for pw in ("false", "true"):
                        v[f"facing={facing},half={half},hinge={hinge},open={op},powered={pw}"] = {
                            "model": f"{B}{name}_{tb}_{hinge}{'_open' if op == 'true' else ''}"} | ({"y": yy} if yy else {})
    w(R + f"blockstates/{name}.json", {"variants": v})
    ic = np.zeros((16, 16, 4))
    ic[0:8, 4:12] = top[::2, ::2]
    ic[8:16, 4:12] = bot[::2, ::2]
    save(name + "_item", ic)
    flat(name, title, name + "_item")


doors("dream_door_white", "White Dream Door", (198, 202, 210), (150, 156, 168), True)
doors("dream_door_red", "Carriage Door", (104, 36, 34), (68, 20, 20), False)

# ================================================================ plants, drawn blade by blade
def dot(a, x, y, c, j=0, r=None):
    if 0 <= x < 16 and 0 <= y < 16:
        a[y, x] = (*[q + (r.integers(-j, j + 1) if j else 0) for q in c], 255)


def blades(a, r, n, lo, hi, cols, lean=.35):
    for _ in range(n):
        x, h, d = r.integers(0, 16), r.integers(lo, hi + 1), r.uniform(-lean, lean)
        c = cols[r.integers(0, len(cols))]
        for k in range(h):
            f = .72 + .42 * k / max(1, h)
            dot(a, int(round(x + d * k)), 15 - k, [q * f for q in c])


GREENS = [(98, 124, 46), (112, 140, 53), (126, 155, 62), (86, 110, 40)]
PALE = [(146, 164, 98), (160, 176, 112), (134, 152, 88), (172, 186, 124)]


def plant(name, paint, title, h=16, n=2):
    r = rng(name)
    a = np.zeros((16, 16, 4))
    paint(a, r)
    save(name, a)
    cross_tall(name, title, name, h, n=n)


plant("dream_short_grass", lambda a, r: blades(a, r, 17, 5, 10, GREENS), "Short Dream Grass", 11)
plant("dream_tall_grass", lambda a, r: blades(a, r, 24, 9, 15, GREENS), "Tall Dream Grass", 17)
plant("dream_pale_grass", lambda a, r: blades(a, r, 26, 8, 15, PALE), "Pale Dream Grass", 17)


def heads(a, r, pts, cols, size, stem):
    for x, y in pts:
        for k in range(y, 16):
            dot(a, x, k, stem, 6, r)
        for dy in range(-size, size + 1):
            for dx in range(-size - 1, size + 2):
                if abs(dx) * .8 + abs(dy) <= size + .4 + r.random() * .5:
                    dot(a, x + dx, y + dy, cols[r.integers(0, len(cols))], 6, r)


REDS = [(204, 42, 36), (220, 56, 46), (182, 30, 30), (232, 74, 60)]
LEAF = [(60, 106, 40), (72, 122, 46), (86, 138, 54)]


def poppy(a, r):
    blades(a, r, 9, 4, 9, LEAF)
    heads(a, r, ((5, 4), (11, 7)), REDS, 2, (70, 112, 44))
    dot(a, 5, 4, (40, 26, 26)); dot(a, 11, 7, (40, 26, 26))


def bush(a, r):
    for _ in range(120):
        x, y = r.integers(1, 15), r.integers(3, 16)
        dot(a, x, y, LEAF[r.integers(0, 3)], 6, r)
    heads(a, r, ((4, 3), (11, 2), (8, 7), (13, 9), (3, 10)), REDS, 1, (56, 96, 36))


def corn(a, r):
    blades(a, r, 10, 4, 8, [(60, 92, 48), (72, 106, 54)])
    heads(a, r, ((8, 4),), [(38, 52, 214), (54, 74, 236), (28, 36, 178), (82, 104, 248)], 3, (62, 96, 48))
    dot(a, 8, 4, (96, 60, 190))


plant("dream_poppy", poppy, "Dream Poppy", 16)
plant("dream_poppy_bush", bush, "Poppy Bush", 20)
plant("dream_cornflower", corn, "Dream Cornflower", 15)
plant("dream_wildflower", lambda a, r: (blades(a, r, 7, 4, 7, GREENS), heads(a, r, ((5, 8), (11, 6)), [(240, 204, 60), (250, 222, 96)], 1, (92, 122, 48))), "Dream Wildflower", 13)

# pots: five of them
save("dream_pot", smooth("dream_pot", (98, 46, 38), 5))
POTS = {"white": ((240, 240, 236), (226, 226, 222)), "blue": ((64, 168, 220), (88, 190, 236)), "violet": ((176, 96, 196), (200, 126, 216)), "orange": ((236, 138, 40), (246, 166, 64)), "fern": None}
for k, cols in POTS.items():
    r = rng("pot" + k)
    a = np.zeros((16, 16, 4))
    if cols:
        blades(a, r, 5, 5, 8, LEAF)
        heads(a, r, ((8, 4), (5, 8)) if k != "violet" else ((8, 4),), list(cols), 2 if k == "violet" else 1, (64, 104, 40))
    else:
        blades(a, r, 24, 6, 14, LEAF, .7)
    save(f"dream_pot_{k}_plant", a)
    els = [el(5, 0, 5, 11, 6, 11, "p"), el(4.5, 5, 4.5, 11.5, 6.5, 11.5, "p")]
    for ang in (45, -45):
        els.append({"from": [1, 6, 8], "to": [15, 20, 8], "shade": False, "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": ang}, "faces": {s: {"texture": "#c", "uv": [0, 0, 16, 16]} for s in ("north", "south")}})
    decor(f"dream_pot_{k}", {"white": "Potted White Flowers", "blue": "Potted Blue Flowers", "violet": "Potted Violet Flower", "orange": "Potted Orange Flowers", "fern": "Potted Fern"}[k],
          {"p": "dream_pot", "c": f"dream_pot_{k}_plant"}, els, turn=False)

# ================================================================ the slits: a wall you can see through by a finger's width
for n, t, tex in (("dream_slit_oak", "Slit in the Boards", "dream_oak_panel"), ("dream_slit_white", "Slit in the Wall", "dream_plaster")):
    decor(n, t, {"a": tex}, [el(0, 0, 0, 6, 16, 16, "a"), el(10, 0, 0, 16, 16, 16, "a")])

# ================================================================ the wood, and its fence
save("dream_planks", boards("dream_planks", [(196, 172, 116), (206, 182, 126), (186, 162, 106)], (142, 116, 68)))
# Minecraft 26.3 no longer reads "shade": false; an unshaded part says "shade_direction_override": "up"
import glob
for f in glob.glob(R + "models/block/dream_*.json"):
    m = json.load(open(f))
    hit = [e for e in m.get("elements", []) if e.pop("shade", True) is False]
    for e in hit:
        e["shade_direction_override"] = "up"
    if hit:
        w(f, m)
w(LANG, lang)
print("dream remodel assets written")
