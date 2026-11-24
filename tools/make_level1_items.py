#!/usr/bin/env python3
"""Level 1's items as little 3D models, in the same style as the rest (tools/make_item_models.py):

  * Scrap Alloy: a torn, bent panel of odd grey metal with a faint sheen that slides across it;
  * Alloy Pipe: a length of it, taped at the grip;
  * Crowbar: a grey alloy bar, hooked and clawed, bent at the top;
  * Puddle Water: a glass bottle of murky grey-green water with grit swirling in it (the level drops as you drink);

and Hydrolitis's effect icon.

    python3 tools/make_level1_items.py
"""
import math

import numpy as np
from PIL import Image

src = open("tools/make_item_models.py").read()
exec(src[:src.index("\nfor fn in (")])                                       # the helpers, not the items


def alloy(f, rng, frames=8):
    y, x = grid()
    a = fill((150, 154, 160))
    a[..., :3] += grain(rng, 14) + (soft_noise(rng)[..., None] - 0.5) * 18
    s = (x + y - f / frames * 40) % 40                                      # a sheen sliding across it
    a[..., :3] += (np.clip(1 - np.abs(s - 6) / 3, 0, 1) * 40)[..., None]
    return shade_edges(a, 0.2)


def scrap_alloy():
    S = Sheet("scrap_alloy_3d", frames=8, frametime=3)
    al = S.cell("alloy", alloy)
    edge = S.cell("edge", solid((110, 112, 118), 12))
    S.save()
    el = [box((3, 0, 4), (12, 1.2, 12), {"up": al, "down": al, "north": edge, "south": edge, "east": edge, "west": edge}),
          box((10, 0.6, 4), (13.5, 1.6, 9), {"up": al, "down": al, "north": edge, "south": edge, "east": edge, "west": edge}, rot("z", 22.5, [10, 1, 6])),
          box((4, 1.2, 5), (6, 1.6, 7), edge)]
    item_def("scrap_alloy", model("scrap_alloy", S, el, display(4, 11, "flat")))


def alloy_pipe():
    S = Sheet("alloy_pipe_3d", frames=8, frametime=3)
    al = S.cell("alloy", alloy)
    end = S.cell("end", lambda f, rng: (lambda a, y, x: (a.__setitem__(np.hypot(x - 7.5, y - 7.5) < 4.5, [40, 40, 44, 255]), a)[1])(
        solid((140, 144, 150), 10)(f, rng), *grid()))
    tape = S.cell("tape", solid((40, 40, 46), 10))
    S.save()
    el = [box((7, 0, 7), (9, 16, 9), {"north": al, "south": al, "east": al, "west": al, "up": end, "down": end}),
          box((6.8, 0.5, 6.8), (9.2, 5, 9.2), {"north": tape, "south": tape, "east": tape, "west": tape})]
    item_def("alloy_pipe", model("alloy_pipe", S, el, display(16, 3, "stick")))


def crowbar():
    S = Sheet("crowbar_3d", frames=8, frametime=3)
    al = S.cell("alloy", alloy)
    red = S.cell("red", solid((170, 36, 30), 12))
    S.save()
    el = [box((7.3, 1, 7.3), (8.7, 13, 8.7), red),
          box((7.3, 12, 7.3), (8.7, 16, 8.7), al, rot("z", -45, [8, 13, 8])),
          box((7.3, 0, 7.3), (8.7, 2.5, 8.7), al, rot("z", 22.5, [8, 1, 8])),
          box((5, 14.5, 7.3), (6.5, 15.5, 8.7), al)]
    item_def("crowbar", model("crowbar", S, el, display(16, 6, "stick")))


def puddle_water():
    S = Sheet("puddle_water_3d", frames=8, frametime=3)
    murk = (104, 116, 96)

    def side(lv):
        base = liquid_side(murk, lv, tint=(210, 215, 205), glass_a=110)

        def d(f, rng):
            a = base(f, rng)
            y, x = grid()
            lvl = P * (1 - lv)
            g = np.random.default_rng(f + 7).random((P, P)) > 0.9               # grit, swirling
            a[g & (y > lvl), :3] = (60, 62, 52)
            return a
        return d
    full, mid, low = (S.cell(k, side(lv)) for k, lv in [("full", 0.8), ("mid", 0.5), ("low", 0.22)])
    top = S.cell("top", glass((220, 224, 214), 140))
    cork = S.cell("cork", solid((120, 96, 66), 22))
    S.save()
    ms = []
    for sd in (full, mid, low):
        ms.append([box((5.5, 0, 5.5), (10.5, 8.5, 10.5), {"north": sd, "south": sd, "east": sd, "west": sd, "up": top, "down": top}),
                   box((6, 8.5, 6), (10, 9.25, 10), top),
                   box((6.9, 9.25, 6.9), (9.1, 11, 9.1), top),
                   box((7, 11, 7), (9, 12.5, 9), cork)])
    disp = display(12.5, 5.2)
    item_def("puddle_water", use_stages(28, [model(f"puddle_water_{k}", S, e, disp) for k, e in enumerate(ms)]))


for fn in (scrap_alloy, alloy_pipe, crowbar, puddle_water):
    fn()
    print("made", fn.__name__)

# Hydrolitis's icon: a grey-green droplet with a dark speck
y, x = np.mgrid[0:18, 0:18].astype(float)
a = np.zeros((18, 18, 4))
drop = (((x - 9) / 5.2) ** 2 + ((y - 11) / 5.2) ** 2 < 1) | ((np.abs(x - 9) < (y - 2) * 0.55) & (y < 11) & (y > 2))
a[drop] = (122, 140, 110, 255)
a[drop & (x < 8) & (y > 8) & (y < 12), :3] = (170, 188, 160)
a[((x - 10.5) ** 2 + (y - 12.5) ** 2) < 2.2] = (46, 54, 40, 255)
Image.fromarray(a.astype(np.uint8)).save(R + "textures/mob_effect/hydrolitis.png")

import json
L = R + "lang/en_us.json"
lang = json.load(open(L))
lang.update({"item.backrooms.scrap_alloy": "Scrap Alloy", "item.backrooms.alloy_pipe": "Alloy Pipe", "item.backrooms.crowbar": "Crowbar",
             "item.backrooms.puddle_water": "Puddle Water", "effect.backrooms.hydrolitis": "Hydrolitis"})
w(L, lang)


def thermometer():
    S = Sheet("thermometer_3d", frames=8, frametime=4)
    body = S.cell("body", solid((226, 226, 220), 8))
    grey_ = S.cell("grey", solid((70, 72, 78), 8))

    def lcd(f, rng):
        a = fill((150, 176, 140))
        y, x = grid()
        a[(np.abs(y - 8) < 3) & ((x + f) % 5 < 3) & (x > 2) & (x < 13), :3] = (40, 50, 40)     # the digits, refreshing
        return a
    screen = S.cell("lcd", lcd)
    probe = S.cell("probe", solid((200, 204, 210), 12, 0.25))
    S.save()
    el = [box((6, 4, 7), (10, 13, 9), {"north": screen, "south": body, "east": body, "west": body, "up": body, "down": body}),
          box((6, 4, 6.8), (10, 6, 7), grey_), box((7.5, 0, 7.5), (8.5, 4, 8.5), probe), box((7, 13, 7.5), (9, 14, 8.5), grey_)]
    item_def("thermometer", model("thermometer", S, el, display(14, 4, "stick")))


def key_fob():
    S = Sheet("key_fob_3d", frames=8, frametime=3)
    blk = S.cell("black", solid((28, 28, 30), 6))

    def led(f, rng):
        return fill((255, 60, 40) if f < 2 else (90, 20, 16))
    led_ = S.cell("led", led)
    btn = S.cell("button", solid((120, 122, 128), 8))
    ring = S.cell("ring", solid((200, 204, 210), 14, 0.25))
    S.save()
    el = [box((5, 0, 6), (11, 2, 12), blk), box((6, 2, 7), (8, 2.4, 9), btn), box((8.5, 2, 7), (10.5, 2.4, 9), btn), box((7.5, 2, 10), (8.5, 2.4, 11), led_, light=8),
          box((7, 0.5, 12), (9, 1.5, 15), ring)]
    item_def("key_fob", model("key_fob", S, el, display(3, 9, "flat")))


def glow_stick():
    S = Sheet("glow_stick_3d", frames=12, frametime=3)
    tube = S.cell("tube", glass((150, 220, 150), 160))

    def glow(f, rng):
        b = 0.8 + 0.2 * math.sin(f / 12 * 2 * math.pi)
        return fill((120 * b, 255 * b, 110 * b))
    lit = S.cell("glow", glow)
    cap = S.cell("cap", solid((40, 40, 44), 6))
    S.save()
    for name, core in (("glow_stick", None), ("glow_stick_lit", lit)):
        el = [box((7, 1, 7), (9, 14, 9), tube), box((7, 14, 7), (9, 15, 9), cap), box((7.4, 15, 7.9), (8.6, 16, 8.1), cap)]
        if core:
            el.append(box((7.3, 1.2, 7.3), (8.7, 13.8, 8.7), core, light=15, shade=False))
        item_def(name, model(name, S, el, display(16, 2, "stick")))


def pocket_fan():
    S = Sheet("pocket_fan_3d", frames=8, frametime=1)
    shell = S.cell("shell", solid((60, 150, 200), 10))
    def grille_tex(f, rng):
        y, x = grid()
        a = fill((0, 0, 0), 0)
        a[((np.hypot(x - 7.5, y - 7.5) % 3) < 0.8) | (np.abs(x - 7.5) < 0.6)] = [60, 62, 66, 255]
        return a
    grille_ = S.cell("grille", grille_tex)

    def blades(spin):
        def d(f, rng):
            y, x = grid()
            a = fill((240, 240, 236), 0)
            ang = np.arctan2(y - 7.5, x - 7.5) + (f * 0.8 if spin else 0)
            r = np.hypot(x - 7.5, y - 7.5)
            if spin:
                a[(r < 7), :3] = (230, 230, 226)
                a[(r < 7), 3] = 120                                               # a blur
            else:
                m = ((np.sin(ang * 3) > 0.3) & (r < 7)) | (r < 1.5)
                a[m, :3] = (236, 236, 232)
                a[m, 3] = 255
            return a
        return d
    still = S.cell("still", blades(False))
    blur = S.cell("blur", blades(True))
    handle = S.cell("handle", solid((40, 110, 160), 8))
    S.save()
    mods = []
    for on in (False, True):
        b = blur if on else still
        el = [box((7, 0, 7), (9, 7, 9), handle), box((4, 7, 7.5), (12, 15, 8.5), {"north": b, "south": b}),
              box((3.5, 6.5, 7), (12.5, 15.5, 7.4), {"north": grille_}), box((3.5, 6.5, 8.6), (12.5, 15.5, 9), {"south": grille_}),
              box((3.5, 6.5, 7), (4, 15.5, 9), shell), box((12, 6.5, 7), (12.5, 15.5, 9), shell), box((4, 15, 7), (12, 15.5, 9), shell), box((4, 6.5, 7), (12, 7, 9), shell)]
        mods.append(model("pocket_fan" + ("_on" if on else ""), S, el, display(16, 9, "stick")))
    w(DEF + "pocket_fan.json", {"model": {"type": "minecraft:condition", "property": "minecraft:custom_model_data", "index": 0,
                                          "on_true": mods[1], "on_false": mods[0]}})


for fn in (thermometer, key_fob, glow_stick, pocket_fan):
    fn()
    print("made", fn.__name__)
L2 = R + "lang/en_us.json"
lang2 = json.load(open(L2))
lang2.update({"item.backrooms.thermometer": "Thermometer", "item.backrooms.key_fob": "Key Fob", "item.backrooms.glow_stick": "Glow Stick",
              "item.backrooms.glow_stick_lit": "Glow Stick (Lit)", "item.backrooms.pocket_fan": "Pocket Fan"})
w(L2, lang2)
