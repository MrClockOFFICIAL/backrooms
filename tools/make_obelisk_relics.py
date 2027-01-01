#!/usr/bin/env python3
"""The hollow obelisks' strange things (all original pixel art): the reliquary (a casket of
obelisk stone, closed and opened), eight glowing glyphs (made-up shapes, no real script), the
sodium ember, and the relics: the Wayfinding Shard, the Humming Stone, the Stillwater Vial,
the Hollow Feather and the Sodium Ember. Models, blockstates, item definitions, names, tags.

    python3 tools/make_obelisk_relics.py
"""
import json
import math
import os

import numpy as np
from PIL import Image, ImageDraw

R = "src/main/resources/assets/backrooms/"
B = R + "textures/block/"
I = R + "textures/item/"
rng = np.random.default_rng(4242)


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as fh:
        json.dump(obj, fh, indent=1)


def save(a, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGBA").save(path)


def outline(a, col=(20, 18, 24, 255)):
    m = a[..., 3] > 0
    edge = m & ~(np.roll(m, 1, 0) & np.roll(m, -1, 0) & np.roll(m, 1, 1) & np.roll(m, -1, 1))
    a[edge] = col
    return a


# ------------------------------------------------------------------ glyphs: made-up marks, glowing pale blue
def glyph(seed):
    g = np.random.default_rng(seed)
    S = 64
    im = Image.new("L", (S, S), 0)
    d = ImageDraw.Draw(im)
    cx, cy = S / 2, S / 2
    strokes = g.integers(3, 6)
    for _ in range(strokes):
        kind = g.integers(0, 4)
        if kind == 0:                                     # a straight stroke
            a = g.random() * math.pi
            l = 14 + g.random() * 12
            ox, oy = (g.random() - 0.5) * 18, (g.random() - 0.5) * 18
            d.line([(cx + ox - math.cos(a) * l, cy + oy - math.sin(a) * l), (cx + ox + math.cos(a) * l, cy + oy + math.sin(a) * l)], fill=255, width=4)
        elif kind == 1:                                   # an arc
            r = 8 + g.random() * 14
            st = g.integers(0, 360)
            d.arc([cx - r, cy - r, cx + r, cy + r], st, st + 90 + g.integers(0, 180), fill=255, width=4)
        elif kind == 2:                                   # a ring
            r = 3 + g.random() * 5
            ox, oy = (g.random() - 0.5) * 30, (g.random() - 0.5) * 30
            d.ellipse([cx + ox - r, cy + oy - r, cx + ox + r, cy + oy + r], outline=255, width=3)
        else:                                             # a bent stroke
            pts = [(cx + (g.random() - 0.5) * 40, cy + (g.random() - 0.5) * 40) for _ in range(3)]
            d.line(pts, fill=255, width=4)
    core = np.asarray(im, float) / 255
    glow = np.asarray(im.resize((16, 16), Image.BILINEAR).resize((S, S), Image.BILINEAR), float) / 255
    a = np.zeros((S, S, 4))
    a[..., 0] = 120 + 120 * core
    a[..., 1] = 200 + 55 * core
    a[..., 2] = 255
    a[..., 3] = np.clip(core * 255 + glow * 90, 0, 255)
    return a


GLYPHS = 8
for k in range(GLYPHS):
    save(glyph([100, 166, 131, 103, 104, 105, 106, 107][k]), B + f"obelisk_glyph_{k}.png")
    w(R + f"models/block/obelisk_glyph_{k}.json", {"parent": "minecraft:block/block", "ambientocclusion": False,
        "textures": {"g": f"backrooms:block/obelisk_glyph_{k}", "particle": f"backrooms:block/obelisk_glyph_{k}"},
        "elements": [{"from": [1, 1, 15.6], "to": [15, 15, 15.6], "shade_direction_override": "up",
                      "faces": {"north": {"uv": [1, 1, 15, 15], "texture": "#g"}}}]})
ROT = {"north": 0, "east": 90, "south": 180, "west": 270}
w(R + "blockstates/obelisk_glyph.json", {"variants": {f"facing={f},glyph={k}": ({"model": f"backrooms:block/obelisk_glyph_{k}", "y": y} if y else
                                                                                {"model": f"backrooms:block/obelisk_glyph_{k}"})
                                                       for f, y in ROT.items() for k in range(GLYPHS)}})
w(R + "models/item/obelisk_glyph.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "backrooms:block/obelisk_glyph_0"}})
w(R + "items/obelisk_glyph.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/obelisk_glyph"}})

# ------------------------------------------------------------------ the reliquary
S = 32
stone = np.ones((S, S, 4)) * np.array([34, 34, 40, 255], float)
stone[..., :3] *= (0.85 + rng.random((S, S)) * 0.3)[..., None]
veins = np.abs(np.sin(np.linspace(0, 9, S)[None, :] + np.linspace(0, 5, S)[:, None] * 1.7)) < 0.06
stone[veins, :3] = stone[veins, :3] * 0.4 + np.array([96, 96, 110]) * 0.6
save(stone, B + "obelisk_reliquary.png")
lid = stone.copy()
g = glyph(7)
g = np.asarray(Image.fromarray(g.astype(np.uint8), "RGBA").resize((S, S), Image.LANCZOS), float)
al = g[..., 3:4] / 255
lid[..., :3] = lid[..., :3] * (1 - al) + g[..., :3] * al
save(lid, B + "obelisk_reliquary_lid.png")
dark = stone.copy(); dark[..., :3] *= 0.35
save(dark, B + "obelisk_reliquary_inside.png")


def cube(fr, to, faces, rot=None):
    e = {"from": fr, "to": to, "faces": faces}
    if rot:
        e["rotation"] = rot
    return e


def all6(tex, up=None):
    f = {d: {"texture": tex} for d in ("north", "south", "east", "west", "down")}
    f["up"] = {"texture": up or tex}
    return f


T = {"s": "backrooms:block/obelisk_reliquary", "l": "backrooms:block/obelisk_reliquary_lid", "i": "backrooms:block/obelisk_reliquary_inside",
     "particle": "backrooms:block/obelisk_reliquary"}
base = [cube([2, 0, 3], [14, 1, 13], all6("#s")), cube([2.5, 1, 3.5], [13.5, 6, 12.5], all6("#s", "#i"))]
closed = base + [cube([2, 6, 3], [14, 9, 13], all6("#s", "#l"))]
opened = base + [cube([2, 6, 0.5], [14, 9, 10.5], all6("#s", "#l"), {"angle": -22.5, "axis": "z", "origin": [2, 6, 5]})]
w(R + "models/block/obelisk_reliquary.json", {"parent": "minecraft:block/block", "textures": T, "elements": closed})
w(R + "models/block/obelisk_reliquary_open.json", {"parent": "minecraft:block/block", "textures": T, "elements": opened})
w(R + "blockstates/obelisk_reliquary.json", {"variants": {f"facing={f},open={o}": dict({"model": "backrooms:block/obelisk_reliquary" + ("_open" if o == "true" else "")},
                                                                                       **({"y": y} if y else {}))
                                                          for f, y in ROT.items() for o in ("false", "true")}})
w(R + "items/obelisk_reliquary.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/obelisk_reliquary"}})

# ------------------------------------------------------------------ the ember (the block, and the item)
e = np.zeros((16, 16, 4))
yy, xx = np.mgrid[0:16, 0:16]
d = np.hypot(xx - 7.5, yy - 7.5)
e[..., 0] = 255
e[..., 1] = np.clip(230 - d * 18, 120, 230)
e[..., 2] = np.clip(140 - d * 20, 30, 140)
e[..., 3] = 255
save(e, B + "obelisk_ember.png")
w(R + "models/block/obelisk_ember.json", {"parent": "minecraft:block/block", "ambientocclusion": False,
    "textures": {"e": "backrooms:block/obelisk_ember", "particle": "backrooms:block/obelisk_ember"},
    "elements": [cube([6.5, 6.5, 6.5], [9.5, 9.5, 9.5], {f: {"texture": "#e"} for f in ("north", "south", "east", "west", "up", "down")}),
                 cube([6.5, 6.5, 6.5], [9.5, 9.5, 9.5], {f: {"texture": "#e"} for f in ("north", "south", "east", "west", "up", "down")},
                      {"angle": 45, "axis": "y", "origin": [8, 8, 8]}),
                 cube([6.5, 6.5, 6.5], [9.5, 9.5, 9.5], {f: {"texture": "#e"} for f in ("north", "south", "east", "west", "up", "down")},
                      {"angle": 45, "axis": "x", "origin": [8, 8, 8]})]})
w(R + "blockstates/obelisk_ember.json", {"variants": {"": {"model": "backrooms:block/obelisk_ember"}}})
w(R + "items/obelisk_ember.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/obelisk_ember"}})

# ------------------------------------------------------------------ the relics (items)
def shard():
    a = np.zeros((16, 16, 4))
    pts = [(8, 1), (11, 5), (10, 13), (7, 15), (5, 9), (6, 4)]
    im = Image.new("L", (16, 16), 0)
    ImageDraw.Draw(im).polygon(pts, fill=255)
    m = np.asarray(im) > 0
    shade = (xx - yy * 0.3) / 16
    a[m] = np.stack([150 + shade[m] * 60, 120 + shade[m] * 50, 210 + shade[m] * 30, np.full(m.sum(), 255)], -1)
    a[3:12, 8, :3] = (230, 220, 255)                 # a bright facet
    a[7, 6:8, :3] = (200, 190, 240)
    return outline(a, (52, 36, 80, 255))


def hum():
    a = np.zeros((16, 16, 4))
    m = np.hypot((xx - 7.5) / 6.5, (yy - 8) / 5.5) < 1
    a[m] = (58, 56, 62, 255)
    a[m, :3] *= (0.8 + rng.random(m.sum()) * 0.3)[:, None]
    for r0 in (2.2, 4.2):                             # glowing rings cut into it
        ring = m & (np.abs(np.hypot((xx - 7.5) / 1.2, yy - 8) - r0) < 0.6)
        a[ring] = (255, 170, 70, 255)
    return outline(a)


def vial():
    a = np.zeros((16, 16, 4))
    for y in range(16):
        for x in range(16):
            if 2 <= y <= 3 and 7 <= x <= 8:
                a[y, x] = (90, 90, 96, 255)                       # a stone stopper
            elif 4 <= y <= 5 and 7 <= x <= 8:
                a[y, x] = (200, 220, 230, 140)
            elif 6 <= y <= 14 and 5 <= x <= 10 and not (y == 14 and x in (5, 10)):
                a[y, x] = (200, 220, 230, 120)
    for y in range(8, 14):                                        # the water: perfectly clear and still, faintly blue
        a[y, 6:10] = (150, 200, 230, 210)
    a[8, 6:10] = (230, 245, 255, 230)
    return outline(a, (40, 52, 64, 255))


def feather():
    """A long pale feather on the diagonal, its vanes see-through at the edges (it's hollow)."""
    a = np.zeros((16, 16, 4))
    for t in range(13):
        x, y = 2 + t, 14 - t
        half = [0, 1, 2, 2, 3, 3, 3, 3, 3, 2, 2, 1, 0][t]
        for s in range(1, half + 1):
            for (vx, vy) in ((x - s, y - s + 1), (x + s - 1, y + s)):
                if 0 <= vx < 16 and 0 <= vy < 16:
                    edge = s == half
                    a[vy, vx] = (196, 200, 222, 140) if edge else (224, 226, 240, 235)
        a[y, x] = (250, 250, 255, 255)                            # the quill
    a[15, 0:2] = (180, 170, 150, 255)                             # its tip
    return outline(a, (70, 72, 96, 255))


def ember_item():
    a = np.zeros((16, 16, 4))
    d2 = np.hypot(xx - 7.5, yy - 7.5)
    m = d2 < 5
    a[m] = np.stack([np.full(m.sum(), 255), np.clip(235 - d2[m] * 22, 110, 235), np.clip(150 - d2[m] * 25, 20, 150), np.full(m.sum(), 255)], -1)
    halo = (d2 >= 5) & (d2 < 6.5)
    a[halo] = (255, 150, 60, 110)
    return a


for name, fn in (("wayfinding_shard", shard), ("humming_stone", hum), ("stillwater_vial", vial), ("hollow_feather", feather), ("sodium_ember", ember_item)):
    save(fn(), I + name + ".png")
    w(R + f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"backrooms:item/{name}"}})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})

lang = json.load(open(R + "lang/en_us.json"))
lang.update({
    "block.backrooms.obelisk_reliquary": "Reliquary", "block.backrooms.obelisk_glyph": "Glowing Glyph", "block.backrooms.obelisk_ember": "Sodium Ember",
    "item.backrooms.wayfinding_shard": "Wayfinding Shard", "item.backrooms.humming_stone": "Humming Stone",
    "item.backrooms.stillwater_vial": "Stillwater Vial", "item.backrooms.hollow_feather": "Hollow Feather", "item.backrooms.sodium_ember": "Sodium Ember",
})
open(R + "lang/en_us.json", "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
for t in ("wither_immune.json", "dragon_immune.json"):
    p = "src/main/resources/data/minecraft/tags/block/" + t
    dd = json.load(open(p))
    for n in ("obelisk_reliquary", "obelisk_glyph"):
        if "backrooms:" + n not in dd["values"]:
            dd["values"].append("backrooms:" + n)
    open(p, "w").write(json.dumps(dd, indent=1))
print("obelisk relics written")
