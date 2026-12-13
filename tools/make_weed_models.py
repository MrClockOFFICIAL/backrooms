#!/usr/bin/env python3
"""The Joint (eight stages, burning down from the lit end, one stage per hit) and the Bong (a clear glass beaker with a slide and a
bowl), as small 3D item models with their own texture sheets. They replace the flat pictures from tools/make_nirvana.py: the item
definitions here choose the joint's model by the stage the item carries (custom_model_data float 0 = fresh .. 7 = the last hit).

    python3 tools/make_weed_models.py
"""
import json
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from modelkit import Sheet, box, rot, fill, grain, soft_noise, shade_edges, grid, w, R

FACES = ["north", "south", "east", "west", "up", "down"]
DEF = R + "items/"
STAGES = 8


def display(kind):
    """Display transforms. The joint is held between the fingers, diagonal in a slot; the bong stands."""
    if kind == "joint":
        return {
            "gui": {"rotation": [0, 0, 42], "translation": [0, -0.5, 0], "scale": [0.95, 0.95, 0.95]},
            "ground": {"rotation": [0, 0, 90], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
            "fixed": {"rotation": [0, 0, 45], "translation": [0, 0, 0], "scale": [0.9, 0.9, 0.9]},
            "thirdperson_righthand": {"rotation": [0, 90, 0], "translation": [0, 3, 1.5], "scale": [0.5, 0.5, 0.5]},
            "thirdperson_lefthand": {"rotation": [0, -90, 0], "translation": [0, 3, 1.5], "scale": [0.5, 0.5, 0.5]},
            "firstperson_righthand": {"rotation": [-20, 30, 55], "translation": [-2, 4, 2], "scale": [0.42, 0.42, 0.42]},
            "firstperson_lefthand": {"rotation": [-20, -30, -55], "translation": [-2, 4, 2], "scale": [0.42, 0.42, 0.42]},
        }
    return {
        "gui": {"rotation": [20, -35, 0], "translation": [0, 0, 0], "scale": [0.8, 0.8, 0.8]},
        "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.45, 0.45, 0.45]},
        "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [0.8, 0.8, 0.8]},
        "thirdperson_righthand": {"rotation": [10, 45, 0], "translation": [0, 1.5, 1.5], "scale": [0.42, 0.42, 0.42]},
        "thirdperson_lefthand": {"rotation": [10, -45, 0], "translation": [0, 1.5, 1.5], "scale": [0.42, 0.42, 0.42]},
        "firstperson_righthand": {"rotation": [0, -15, 0], "translation": [0.5, 3.5, 0], "scale": [0.48, 0.48, 0.48]},
        "firstperson_lefthand": {"rotation": [0, 15, 0], "translation": [0.5, 3.5, 0], "scale": [0.48, 0.48, 0.48]},
    }


def put(name, sheet, elements, disp):
    w(R + f"models/item/{name}.json", {"textures": {"t": "backrooms:item/" + sheet.name, "particle": "backrooms:item/" + sheet.name},
                                       "elements": elements, "display": disp, "gui_light": "side"})
    return {"type": "minecraft:model", "model": f"backrooms:item/{name}"}


def all_faces(r):
    return {f: r for f in FACES}


# =========================================================================================== the joint

def joint():
    S = Sheet("joint_3d", kind="item", grid=4, px=32)

    def paper(f, rng, p):
        a = fill((228, 214, 176), p)
        y, x = grid(p)
        a[..., :3] += grain(rng, 10, p)
        a[..., :3] *= (1 + 0.05 * np.sin(y * 1.7 + x * 0.3))[..., None]                       # the crinkle of rolling paper
        g = soft_noise(rng, p, 3)
        a[..., :3] = np.where((g > 0.8)[..., None], a[..., :3] * np.array([0.88, 0.95, 0.78]), a[..., :3])   # green showing through
        a[(x == 0) | (x == p - 1), :3] *= 0.9
        return a
    pap = S.cell("paper", paper)

    def paper_burnt(f, rng, p):
        a = paper(f, rng, p)
        y, x = grid(p)
        a[..., :3] *= (0.55 + 0.45 * np.clip(y / p, 0, 1))[..., None]                           # browned toward the lit end (top of the swatch)
        return a
    burnt = S.cell("burnt", paper_burnt)

    def filt(f, rng, p):
        a = fill((190, 150, 98), p)
        y, x = grid(p)
        a[..., :3] += grain(rng, 14, p)
        a[..., :3] *= (1 + 0.1 * np.sin(x * 1.3))[..., None]                                    # the roll's ridges
        return shade_edges(a, 0.2, p)
    fil = S.cell("filter", filt)

    def filt_end(f, rng, p):
        a = fill((205, 170, 120), p)
        y, x = grid(p)
        r = np.hypot(x - p / 2, y - p / 2)
        a[r < p * 0.3, :3] = (120, 88, 56)
        a[r < p * 0.17, :3] = (96, 70, 44)                                                       # the hole of the roll
        return a
    fend = S.cell("filter_end", filt_end)

    def ember(f, rng, p):
        a = fill((255, 150, 40), p)
        y, x = grid(p)
        a[..., :3] += grain(rng, 40, p)
        a[(soft_noise(rng, p, 3) > 0.6), :3] = (255, 220, 110)
        return a
    emb = S.cell("ember", ember)

    def ash(f, rng, p):
        a = fill((168, 166, 160), p)
        a[..., :3] += grain(rng, 30, p)
        a[(soft_noise(rng, p, 3) > 0.6), :3] = (90, 88, 86)
        return a
    ashc = S.cell("ash", ash)
    twist = S.cell("twist", lambda f, rng, p: (lambda a: (a.__setitem__(Ellipsis, a), a)[1])(np.concatenate([fill((196, 180, 140), p)[..., :3] + grain(rng, 16, p), np.full((p, p, 1), 255.0)], -1)))
    S.save()

    models = []
    for k in range(STAGES):
        top = 3 + 12.0 * (1 - k / STAGES)                      # where the paper ends (filter 0..3, paper 3..15)
        els = []
        els.append(box((6.25, 0, 6.25), (9.75, 3, 9.75), {"north": fil, "south": fil, "east": fil, "west": fil, "up": fil, "down": fend}))
        els.append(box((6.4, 0, 6.4), (9.6, 0.02, 9.6), {"down": fend}))
        # the paper: a cone, wide at the lit end, in segments
        y0 = 3.0
        segs = 8
        for s in range(segs):
            a0 = 3.0 + 12.0 * s / segs
            a1 = 3.0 + 12.0 * (s + 1) / segs
            if a0 >= top - 1e-6:
                break
            a1 = min(a1, top)
            wd = 3.5 + 1.7 * ((a0 + a1) / 2 - 3) / 12.0     # 3.5 wide at the filter end to 5.2 at the lit end
            h = wd / 2
            tex = burnt if (k > 0 and a1 > top - 3.2) else pap
            els.append(box((8 - h, a0, 8 - h), (8 + h, a1, 8 + h), {"north": tex, "south": tex, "east": tex, "west": tex, "up": tex, "down": tex}))
        wtop = 3.5 + 1.7 * (top - 3) / 12.0
        hh = wtop / 2
        if k == 0:                                             # not lit yet: a twisted tip
            els.append(box((8 - hh * 0.55, top, 8 - hh * 0.55), (8 + hh * 0.55, top + 0.9, 8 + hh * 0.55), all_faces(twist)))
            els.append(box((8 - hh * 0.25, top + 0.9, 8 - hh * 0.25), (8 + hh * 0.25, top + 1.5, 8 + hh * 0.25), all_faces(twist)))
        else:                                                  # lit: a coal, a little ash
            els.append(box((8 - hh * 0.95, top, 8 - hh * 0.95), (8 + hh * 0.95, top + 0.7, 8 + hh * 0.95), all_faces(emb), light=8))
            els.append(box((8 - hh * 0.8, top + 0.7, 8 - hh * 0.8), (8 + hh * 0.8, top + 1.3, 8 + hh * 0.8), all_faces(ashc)))
        models.append(put(f"joint_{k}", S, els, display("joint")))
    w(DEF + "joint.json", {"model": {"type": "minecraft:range_dispatch", "property": "minecraft:custom_model_data", "index": 0,
                                     "entries": [{"threshold": float(k), "model": models[k]} for k in range(1, STAGES)], "fallback": models[0]}})


# =========================================================================================== the bong

def bong():
    S = Sheet("bong_3d", kind="item", grid=4, px=32)

    def glass(alpha, edge=1.0):
        def d(f, rng, p):
            a = fill((222, 236, 240), p, alpha)
            y, x = grid(p)
            a[..., :3] += grain(rng, 6, p)
            hl = (np.abs(x - p * 0.22) < 1.2) & (y > 2) & (y < p - 3)                           # a bright streak down one side
            a[hl, :3] = 250
            a[hl, 3] = np.minimum(255, alpha + 90)
            e = np.minimum.reduce([x, y, p - 1 - x, p - 1 - y])
            a[e < 1, 3] = np.minimum(255, alpha + 80 * edge)                                      # glass is thicker at its edges
            return a
        return d
    gl = S.cell("glass", glass(70))
    glr = S.cell("rim", glass(120, 1.6))

    def water(f, rng, p):
        a = fill((130, 190, 215), p, 120)
        y, x = grid(p)
        a[..., :3] += grain(rng, 8, p)
        a[(y < 2), :3] = (220, 240, 248)
        a[(y < 2), 3] = 200
        return a
    wat = S.cell("water", water)

    def herb(f, rng, p):
        a = fill((92, 138, 52), p)
        a[..., :3] += grain(rng, 40, p)
        a[(soft_noise(rng, p, 3) > 0.6), :3] = (150, 90, 40)
        a[(soft_noise(rng, p, 2) > 0.72), :3] = (190, 120, 150)
        return a
    hrb = S.cell("herb", herb)

    def steel(f, rng, p):
        a = fill((150, 156, 162), p)
        y, x = grid(p)
        a[..., :3] += grain(rng, 12, p)
        a[(np.abs(x - 5) < 1.2), :3] = 215
        return shade_edges(a, 0.25, p)
    stl = S.cell("steel", steel)
    S.save()

    els = []
    # a clear glass beaker: wide flat base, straight sides narrowing in steps to a tall neck
    steps = [(0.0, 1.0, 11.0), (1.0, 2.0, 10.4), (2.0, 3.0, 9.6), (3.0, 4.0, 8.6), (4.0, 5.0, 7.5), (5.0, 6.0, 6.2), (6.0, 7.0, 5.0)]
    for y0, y1, wd in steps:
        h = wd / 2
        els.append(box((8 - h, y0, 8 - h), (8 + h, y1, 8 + h), all_faces(gl)))
    els.append(box((6.0, 7.0, 6.0), (10.0, 14.6, 10.0), all_faces(gl)))                         # the neck
    els.append(box((5.4, 14.6, 5.4), (10.6, 16.0, 10.6), {**all_faces(glr)}))                    # a flared rim
    # water in the base and the foot of the neck
    els.append(box((3.4, 0.5, 3.4), (12.6, 3.4, 12.6), all_faces(wat)))
    els.append(box((6.4, 3.4, 6.4), (9.6, 5.6, 9.6), all_faces(wat)))
    # the slide (downstem) coming out of the base at 45 degrees, up and out to the left, with the bowl on it
    stem = box((-2.5, 3.3, 7.1), (4.5, 4.9, 8.9), all_faces(gl), rot=rot("z", 45, (8.0, 4.0, 8.0)))
    stem2 = box((7.6, 2.4, 7.2), (9.8, 3.6, 8.8), all_faces(gl))                                  # where it goes through the wall
    els += [stem, stem2]
    els.append(box((1.3, 8.9, 6.9), (3.5, 10.7, 9.1), all_faces(glr)))                           # the bowl
    els.append(box((1.7, 10.1, 7.3), (3.1, 10.8, 8.7), all_faces(hrb)))                          # herb in it
    els.append(box((0.9, 10.7, 6.5), (3.9, 11.4, 9.5), all_faces(glr)))                          # the bowl's lip
    els.append(box((4.0, 5.9, 7.0), (5.3, 6.9, 9.0), all_faces(stl)))                            # a steel collar on the slide
    w(DEF + "bong.json", {"model": put("bong", S, els, display("bong"))})


if __name__ == "__main__":
    joint()
    bong()
    print("wrote the joint (8 stages) and the bong")
