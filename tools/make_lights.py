#!/usr/bin/env python3
"""The lights you can carry: the flashlight (off, and on with its lens glowing), its battery, and the
Fisher Mill's old hurricane lantern (a block you can hold or set down). 3D models on one sheet.

    python3 tools/make_lights.py
"""
import json

import numpy as np

from modelkit import R, ROT, Sheet, box, fill, grain, grid, model, scaled_display, solid, w

S = Sheet("lights", grid=4, px=32)


def c(key, col, **kw):
    return S.cell(key, solid(col, kw.get("amt", 12), kw.get("edge", 0.2), felt=kw.get("felt", 0.05)))


body = c("body", (40, 42, 46), amt=10)                                         # a black rubber torch
def grip_tex(f, rng, p):
    a = solid((52, 54, 58), 8, 0.15)(f, rng, p)
    y, x = grid(p)
    a[(x % 4) < 1, :3] = 22                                                     # knurled ridges
    return a


def lens_tex(on):
    def d(f, rng, p):
        y, x = grid(p)
        r = np.hypot(x - p / 2, y - p / 2)
        if on:
            a = np.zeros((p, p, 4))
            a[..., 0], a[..., 1], a[..., 3] = 255, 250, 255
            a[..., 2] = 200 + 55 * np.clip(1 - r / (p * 0.5), 0, 1)
        else:
            a = solid((170, 180, 186), 10, 0.3)(f, rng, p)
        a[r > p * 0.46] = 0
        return a
    return d


def cell_tex(f, rng, p):
    a = solid((226, 180, 40), 10, 0.15)(f, rng, p)
    y, x = grid(p)
    a[y < p * 0.35, :3] = (30, 30, 32)
    return a


def rust_tex(f, rng, p):
    a = solid((96, 84, 72), 18, 0.2, felt=0.15)(f, rng, p)
    a[rng.random((p, p)) > 0.7, :3] = (120, 64, 36)
    return a


def glass_tex(f, rng, p):
    a = solid((230, 210, 160), 8, 0.2)(f, rng, p)
    a[..., 3] = 120
    return a


def flame_tex(f, rng, p):
    y, x = grid(p)
    a = np.zeros((p, p, 4))
    a[..., 0], a[..., 1], a[..., 2] = 255, 180 + 60 * (y / p), 70 + 40 * (y / p)
    a[..., 3] = np.where(np.hypot((x - p / 2) * 1.6, y - p * 0.55) < p * 0.42, 255, 0)
    return a


grip = S.cell("grip", grip_tex)
chrome = c("chrome", (200, 204, 208), amt=20, edge=0.3)
lens_off = S.cell("lens_off", lens_tex(False))
lens_on = S.cell("lens_on", lens_tex(True))
button = c("button", (190, 40, 36))
cell_y = S.cell("cell", cell_tex)
cap = c("cap", (190, 192, 196), amt=16)
rust = S.cell("rust", rust_tex)
glass = S.cell("glass", glass_tex)
flame = S.cell("flame", flame_tex)
S.save()

lang = json.load(open(R + "lang/en_us.json"))


def flashlight(on):
    lens = lens_on if on else lens_off
    e = [box((7, 1, 6.5), (9, 3, 13), body),                                   # the tail cap end
         box((6.75, 1, 3), (9.25, 3.25, 6.5), grip),
         box((6.5, 0.75, 13), (9.5, 3.5, 15.5), chrome),                       # the head, a little wider
         box((6.6, 0.85, 15.5), (9.4, 3.4, 15.7), {"south": lens, "north": chrome, "east": chrome, "west": chrome, "up": chrome, "down": chrome},
             light=15 if on else 0),
         box((7.5, 3, 9), (8.5, 3.6, 10.5), button),
         box((7.25, 1.25, 1.5), (8.75, 2.75, 3), chrome)]
    if on:                                                                     # a soft glow off the lens
        e.append(box((6.2, 0.5, 15.7), (9.8, 3.8, 16.4), {"south": flame, "north": flame}, shade=False, light=15))
    return e


disp = {
    "gui": {"rotation": [30, -135, 0], "translation": [0, 2, 0], "scale": [1.2, 1.2, 1.2]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.6, 0.6, 0.6]},
    "fixed": {"rotation": [0, 90, 0], "translation": [0, 0, 0], "scale": [1.0, 1.0, 1.0]},
    "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 2, 1], "scale": [0.8, 0.8, 0.8]},
    "thirdperson_lefthand": {"rotation": [0, 0, 0], "translation": [0, 2, 1], "scale": [0.8, 0.8, 0.8]},
    "firstperson_righthand": {"rotation": [0, 180, 0], "translation": [1, 3, 0], "scale": [0.9, 0.9, 0.9]},
    "firstperson_lefthand": {"rotation": [0, 180, 0], "translation": [1, 3, 0], "scale": [0.9, 0.9, 0.9]},
}
model("flashlight", S, flashlight(False), display=disp, kind="item")
model("flashlight_on", S, flashlight(True), display=disp, kind="item")
w(R + "items/flashlight.json", {"model": {"type": "minecraft:condition", "property": "minecraft:custom_model_data", "index": 0,
                                          "on_true": {"type": "minecraft:model", "model": "backrooms:item/flashlight_on"},
                                          "on_false": {"type": "minecraft:model", "model": "backrooms:item/flashlight"}}})
lang["item.backrooms.flashlight"] = "Flashlight"

model("battery", S, [box((6, 0, 6), (10, 9, 10), {"north": cell_y, "south": cell_y, "east": cell_y, "west": cell_y, "up": cap, "down": cap}),
                     box((7.25, 9, 7.25), (8.75, 10, 8.75), cap)], display=scaled_display(1.6), kind="item")
w(R + "items/battery.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/battery"}})
lang["item.backrooms.battery"] = "Battery"

# the old hurricane lantern: a rusty base and cap, a glass chimney with a flame in it, a wire cage, a bail handle
els = [box((4.5, 0, 4.5), (11.5, 2.5, 11.5), rust),
       box((5.5, 2.5, 5.5), (10.5, 9, 10.5), glass, light=12),
       box((7, 3, 7), (9, 7, 9), flame, shade=False, light=15),
       box((4.75, 9, 4.75), (11.25, 10.5, 11.25), rust),
       box((6, 10.5, 6), (10, 12, 10), rust)]
for x0, z0 in ((4.75, 4.75), (10.5, 4.75), (4.75, 10.5), (10.5, 10.5)):
    els.append(box((x0, 2.5, z0), (x0 + 0.75, 9, z0 + 0.75), rust))
els += [box((4.25, 12, 7.6), (4.75, 15.5, 8.4), rust), box((11.25, 12, 7.6), (11.75, 15.5, 8.4), rust), box((4.25, 15.5, 7.6), (11.75, 16, 8.4), rust)]
m = model("old_lantern", S, els, ambient=False)
v = {}
for f, y in ROT.items():
    d = {"model": m}
    if y:
        d["y"] = y
    v[f"facing={f}"] = d
w(R + "blockstates/old_lantern.json", {"variants": v})
w(R + "items/old_lantern.json", {"model": {"type": "minecraft:model", "model": m}})
lang["block.backrooms.old_lantern"] = "Old Lantern"

# the unseen light that follows a beam: no model to see
w(R + "blockstates/held_light.json", {"variants": {f"level={n}": {"model": "backrooms:block/held_light"} for n in range(1, 16)}})
w(R + "models/block/held_light.json", {"textures": {"particle": "backrooms:block/lights"}})
lang["block.backrooms.held_light"] = "Flashlight Glow"
w(R + "lang/en_us.json", lang)
print("lights done")
w(R + "items/held_light.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/held_light"}})
