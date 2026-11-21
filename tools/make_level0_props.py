#!/usr/bin/env python3
"""Furniture left behind in Level 0, where it doesn't belong: stacking chairs, office chairs,
folding tables, metal desks, filing cabinets and floor lamps. Each comes four ways: standing,
clipped halfway through a wall at a skew, sunk into the carpet, or knocked over.

    python3 tools/make_level0_props.py
"""
import json

import numpy as np

from modelkit import (R, ROT, Sheet, box, grain, grid, fill, model, moved, rot, scaled_display, shade_edges, soft_noise, solid,
                      toppled, w)

STYLES = ["standing", "clipped", "sunk", "toppled"]

S = Sheet("level0_props", grid=4, px=32)
metal = S.cell("metal", solid((150, 150, 148), 12, 0.2))
dark = S.cell("dark", solid((52, 52, 54), 10, 0.2))
seat = S.cell("seat", solid((176, 162, 128), 14, 0.15, spots=((150, 138, 104), 0.75)))        # old beige plastic, stained


def laminate(f, rng, p):
    y, x = grid(p)
    a = fill((198, 176, 132), p)
    a[..., :3] *= (0.92 + 0.08 * np.sin(x / p * 9 + soft_noise(rng, p) * 3))[..., None]      # wood-effect laminate
    a[..., :3] += grain(rng, 10, p)
    return shade_edges(a, 0.2, p)


lam = S.cell("laminate", laminate)
edge = S.cell("edge", solid((92, 72, 50), 10, 0.1))
fabric = S.cell("fabric", solid((86, 96, 112), 18, 0.15, felt=0.3))
olive = S.cell("olive", solid((122, 124, 100), 12, 0.15, spots=((104, 86, 62), 0.82)))


def drawers(f, rng, p):
    y, x = grid(p)
    a = fill((122, 124, 100), p)
    a[..., :3] += grain(rng, 12, p)
    for k in range(4):                                                     # four drawer fronts, each with a pull and a label slot
        y0 = k * p / 4
        a[(np.abs(y - y0) < 0.8), :3] = 70
        hy = y0 + p / 8
        a[(np.abs(y - hy) < p / 40 + 0.5) & (np.abs(x - p / 2) < p / 6), :3] = (180, 180, 176)
        a[(np.abs(y - (hy - p / 18)) < p / 40 + 0.4) & (np.abs(x - p / 2) < p / 12), :3] = (220, 214, 196)
    return shade_edges(a, 0.15, p)


drw = S.cell("drawers", drawers)


def desk_front(f, rng, p):
    y, x = grid(p)
    a = fill((132, 138, 128), p)
    a[..., :3] += grain(rng, 10, p)
    for k in range(3):
        y0 = k * p / 3
        a[np.abs(y - y0) < 0.8, :3] = 70
        a[(np.abs(y - (y0 + p / 6)) < 1) & (np.abs(x - p / 2) < p / 5), :3] = (190, 190, 186)
    return shade_edges(a, 0.15, p)


dfront = S.cell("desk_front", desk_front)
grey = S.cell("grey", solid((132, 138, 128), 10, 0.15))


def shade_tex(f, rng, p):
    y, x = grid(p)
    a = fill((222, 208, 172), p)
    a[..., :3] += grain(rng, 8, p) - (soft_noise(rng, p)[..., None] * 18)
    a[(y % (p / 4)) < 1, :3] *= 0.9
    return a


shade = S.cell("shade", shade_tex)
wheel = S.cell("wheel", solid((30, 30, 32), 6, 0.3))
S.save()


def chair():
    els = []
    for x0, z0 in ((3, 3), (12, 3), (3, 12), (12, 12)):
        els.append(box((x0, 0, z0), (x0 + 1, 8, z0 + 1), metal))
    els.append(box((2.5, 8, 2.5), (13.5, 9.5, 13.5), seat))
    els.append(box((3, 9.5, 12.5), (4, 17, 13.5), metal))
    els.append(box((12, 9.5, 12.5), (13, 17, 13.5), metal))
    els.append(box((2.5, 13, 12.75), (13.5, 18, 13.75), seat))
    return els


def office_chair():
    els = [box((7.5, 0.5, 2), (8.5, 1.5, 14), dark), box((2, 0.5, 7.5), (14, 1.5, 8.5), dark)]
    for x, z in ((1.5, 7.25), (13.5, 7.25), (7.25, 1.5), (7.25, 13.5)):
        els.append(box((x, 0, z), (x + 1.5, 1, z + 1.5), wheel))
    els += [box((7.25, 1.5, 7.25), (8.75, 8, 8.75), metal),
            box((2.5, 8, 2.5), (13.5, 10, 13.5), fabric),
            box((7, 10, 12.5), (9, 12, 13.5), dark),
            box((3, 12, 12.5), (13, 21, 14.5), fabric),
            box((2, 10, 4), (3, 13, 11), dark), box((13, 10, 4), (14, 13, 11), dark),
            box((2, 13, 4), (3, 13.75, 11), dark), box((13, 13, 4), (14, 13.75, 11), dark)]
    return els


def table():
    els = [box((0, 11, 0), (16, 12.25, 16), {"up": lam, "down": metal, "north": edge, "south": edge, "east": edge, "west": edge})]
    for x0, z0 in ((1, 1), (14, 1), (1, 14), (14, 14)):
        els.append(box((x0, 0, z0), (x0 + 1, 11, z0 + 1), metal))
    els.append(box((1, 3, 7.5), (15, 3.75, 8.5), metal))
    return els


def desk():
    return [box((-0.5, 11, 0), (16.5, 12.5, 16), {"up": lam, "down": grey, "north": edge, "south": edge, "east": edge, "west": edge}),
            box((9.5, 0, 1), (16, 11, 15), {"north": dfront, "south": grey, "east": grey, "west": grey, "up": grey, "down": grey}),
            box((0, 0, 1), (1.5, 11, 15), grey),
            box((1.5, 4, 14), (9.5, 11, 15), grey)]


def filing_cabinet():
    return [box((2.5, 0, 1.5), (13.5, 20, 14.5), {"north": drw, "south": olive, "east": olive, "west": olive, "up": olive, "down": olive}),
            box((2.25, 20, 1.25), (13.75, 20.5, 14.75), olive)]


def floor_lamp():
    return [box((5, 0, 5), (11, 1, 11), dark),
            box((7.5, 1, 7.5), (8.5, 22, 8.5), metal),
            box((4.5, 20, 4.5), (11.5, 27, 11.5), shade),
            box((5, 27, 5), (11, 27.5, 11), shade)]


PROPS = {"chair": chair, "office_chair": office_chair, "folding_table": table, "office_desk": desk, "filing_cabinet": filing_cabinet,
         "floor_lamp": floor_lamp}
NAMES = {"chair": "Stacking Chair", "office_chair": "Office Chair", "folding_table": "Folding Table", "office_desk": "Office Desk",
         "filing_cabinet": "Filing Cabinet", "floor_lamp": "Floor Lamp"}


def skewed(els, angle=22.5):
    out = []
    for e in els:
        e = json.loads(json.dumps(e))
        if "rotation" not in e:
            e["rotation"] = rot("y", angle, [8, 0, 8])
        out.append(e)
    return out


lang = json.load(open(R + "lang/en_us.json"))
for name, fn in PROPS.items():
    base = fn()
    styles = {"standing": base,
              "clipped": moved(skewed(base, 22.5 if len(name) % 2 else -22.5), dz=7),       # half into the wall behind it, at a skew
              "sunk": moved(base, dy=-7),                                     # half sunk into the carpet
              "toppled": toppled(base)}                                       # knocked over onto its front
    models = {st: model(f"level0_{name}_{st}", S, els) for st, els in styles.items()}
    variants = {}
    for f, y in ROT.items():
        for st in STYLES:
            v = {"model": models[st]}
            if y:
                v["y"] = y
            variants[f"facing={f},style={st}"] = v
    w(R + f"blockstates/level0_{name}.json", {"variants": variants})
    # the item: the standing one, a little smaller in the hand
    w(R + f"models/item/level0_{name}.json", {"parent": models["standing"], "display": scaled_display(0.8)})
    w(R + f"items/level0_{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/level0_{name}"}})
    lang[f"block.backrooms.level0_{name}"] = NAMES[name]
    print("made", name)
w(R + "lang/en_us.json", lang)
