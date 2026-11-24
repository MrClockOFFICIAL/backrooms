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
