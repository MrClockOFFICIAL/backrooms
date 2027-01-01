#!/usr/bin/env python3
"""The redone Collective's materials (run after make_collective.py, whose plain cubes these replace).

Every surface has several faces that share their edges and their board lines, so a wall hundreds of blocks long has no visible repeat:
what differs (stains, tie holes, chips, cracks, damp) fades out before the edge of each face.

    python3 tools/make_collective_remodel.py [preview.png]
"""
import json
import sys
import zlib

import numpy as np
from PIL import Image

sys.path.insert(0, "tools")
from modelkit import R, w

from concretekit import *  # noqa: F401,F403 (the ground everything here is made from)
from concretekit import EDGE, P, SIDES, T, X, Y, blot, boards, ground, rng, streaks, wrap



def tie(a, x, y, rust=0.0):
    d = np.hypot(X - x, Y - y)
    a[d < 2.4] *= .86
    a[d < 1.6] *= .5
    a[(d >= 1.6) & (d < 2.4) & (Y > y)] *= 1.2
    if rust:
        m = np.exp(-((X - x) / 1.2) ** 2) * np.clip(1 - (Y - y) / 14, 0, 1) * (Y > y) * rust
        a *= 1 - m[..., None] * np.array([.12, .34, .5])
    return a


def crack(a, r, thick=False):
    x, y, dx = float(r.integers(8, P - 8)), 3.0, r.uniform(-.5, .5)
    while y < P - 4 and 3 < x < P - 4:
        i, j = int(y), int(x)
        a[i, j] *= .5
        a[i, j + 1] *= 1.1 if not thick else .7
        dx += r.normal(0, .35); dx *= .85
        x += dx; y += r.uniform(.5, 1)
    return a


def chip(a, r):
    """A broken patch down to the stones in the mix."""
    cx, cy, s = r.integers(11, P - 11), r.integers(11, P - 11), r.uniform(4, 6.5)
    ang = np.arctan2(Y - cy, X - cx)
    rad = s * (1 + .28 * np.sin(ang * 3 + r.uniform(0, 6)) + .16 * np.sin(ang * 7 + r.uniform(0, 6)))
    d = np.hypot(X - cx, Y - cy)
    inside = d < rad
    a[inside] *= .74
    stones = (wrap(r, 14) > .62) & inside
    a[stones] *= np.array([1.34, 1.28, 1.18])
    a[inside & (d > rad - 1.2) & (Y < cy)] *= .66                                      # the lip's shadow
    a[(d >= rad) & (d < rad + 1) & (Y > cy)] *= 1.12
    return a


def save(name, a):
    img = np.dstack([np.clip(a, 0, 255), np.full((P, P), 255.0)])
    Image.fromarray(img.astype(np.uint8)).save(T + name + ".png")


FACES = {}


def clean(name):
    """Takes away faces an earlier run made and this one doesn't."""
    import glob, os
    for f in glob.glob(T + name + "_[0-9].png") + glob.glob(R + f"models/block/{name}_[0-9].json"): os.remove(f)


def surface(name, n, make, weights=None, turn=False):
    """n faces, chosen by place; `turn` for floors, which may lie any way round."""
    clean(name)
    out = []
    for k in range(n):
        tex = name if k == 0 else f"{name}_{k}"
        a = make(k, rng(f"{name}{k}"))
        save(tex, a)
        w(R + f"models/block/{tex}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{tex}"}})
        e = {"model": f"backrooms:block/{tex}", "weight": (weights or [1] * n)[k]}
        out += [e | ({"y": q} if q else {}) for q in (0, 90, 180, 270)] if turn else [e]
    w(R + f"blockstates/{name}.json", {"variants": {"": out}})
    FACES[name] = (n, weights or [1] * n)


WARM, GREY = (150, 146, 138), (142, 142, 139)


def smooth(k, r):
    a = ground("col_concrete", GREY)
    if k in (1, 3): a = blot(a, r, .10)
    if k in (2, 3): a = streaks(a, r, 2, .13)
    if k == 4: a = tie(a, 16, 16)
    if k == 5: a = crack(a, r)
    return a


def board(k, r):
    a = boards(ground("col_concrete_board", WARM, .08), "col_concrete_board")
    if k in (1, 4): a = tie(tie(a, 8, 12), 24, 12)
    if k in (2, 4): a = streaks(a, r, 2, .16)
    if k == 3: a = blot(a, r, .12)
    if k == 5: a = chip(a, r)
    return a


def runs(a, kind, depth, tint=(1, 1, 1)):
    """Water marks that run on down the wall from block to block: the same places on every face of a kind."""
    r = rng(kind + "runs")
    m = np.zeros((P, P))
    for _ in range(7):
        x, wd = r.uniform(0, P), r.uniform(.7, 3.2)
        d = np.abs((X - x - .7 * np.sin(2 * np.pi * Y / P + x) + P / 2) % P - P / 2)
        m += r.uniform(.25, 1) * np.exp(-(d / wd) ** 2)
    m *= .75 + .5 * wrap(r, 5)
    return a * (1 - depth * np.clip(m, 0, 1.2))[..., None] ** np.array(tint, float)


def stained(k, r):
    a = runs(boards(ground("col_concrete_board", WARM, .08), "col_concrete_board") * .96, "col_concrete_stained", .115)
    if k == 1: a = tie(a, 16, 12, .8)
    if k == 2: a = streaks(a, r, 3, .20, (.45, .85, 1.1))                             # rust, from something in the wall
    if k == 3: a = streaks(a, r, 2, -.12)                                             # lime
    return a


def cracked(k, r):
    a = ground("col_concrete", GREY)
    if k in (1, 2, 5): a = crack(a, r, k == 5)
    if k == 3: a = blot(a, r, .10)
    if k == 4: a = chip(a, r)
    return a


def damp(k, r):
    a = runs(boards(ground("col_concrete_board", WARM, .08), "col_concrete_board") * np.array([.78, .81, .82]), "col_concrete_damp", .26, (1.05, .85, 1.1))
    if k == 1: a = blot(a, r, .12, 2)
    if k == 2: a = streaks(a, r, 2, -.14)
    return a


def dark(k, r):
    a = boards(ground("col_concrete_dark", (88, 86, 82), .10), "col_concrete_dark")
    if k == 1: a = tie(tie(a, 8, 12), 24, 12)
    if k == 2: a = streaks(a, r, 3, .22)
    if k == 3: a = blot(a, r, .10, 2)
    return a


def floor(k, r):
    a = ground("col_floor", (118, 115, 110), .09, .045)
    if k in (1, 3): a = blot(a, r, .14)
    if k == 2: a = crack(a, r)
    if k == 3:
        for _ in range(3):                                                            # scuffs
            x, y = r.integers(8, 24, 2)
            a *= (1 + .10 * np.exp(-((X - x + (Y - y) * .6) / .8) ** 2) * (np.abs(Y - y) < 6) * EDGE)[..., None]
    return a


def slabs(k, r):
    a = ground("col_floor_slabs", (134, 131, 125), .08, .04)
    q = rng(f"slab{k}")
    for y in (0, 16):
        for x in (0, 16): a[y:y + 16, x:x + 16] *= 1 + q.uniform(-.05, .05)
    for z in (0, 16):
        a[z] *= .62; a[:, z] *= .62
        a[z + 1] *= 1.08; a[:, z + 1] *= 1.08
    if k == 1: a = blot(a, r, .16)
    if k == 2: a = crack(a, r)
    return a


surface("col_concrete", 6, smooth, [8, 5, 4, 3, 3, 1])
surface("col_concrete_board", 6, board, [8, 5, 4, 4, 2, 1])
surface("col_concrete_stained", 4, stained, [9, 2, 1, 1])
surface("col_concrete_cracked", 6, cracked, [8, 2, 2, 4, 1, 1])
surface("col_concrete_damp", 3, damp, [6, 3, 1])
surface("col_concrete_dark", 4, dark, [8, 3, 2, 2])
surface("col_floor", 4, floor, [6, 3, 1, 2], turn=True)
surface("col_floor_slabs", 3, slabs, [6, 3, 1])

if len(sys.argv) > 1:                                                                  # a wall of each, lit from above
    r, W, H, K = np.random.default_rng(3), 9, 6, 2
    sheet = Image.new("RGB", (4 * (W * P * K + 16) + 16, 2 * (H * P * K + 16) + 16), (20, 20, 22))
    for i, (name, (n, ws)) in enumerate(FACES.items()):
        wall = Image.new("RGB", (W * P, H * P))
        for y in range(H):
            for x in range(W):
                k = r.choice(n, p=np.array(ws) / sum(ws))
                t = Image.open(T + (name if k == 0 else f"{name}_{k}") + ".png").convert("RGB")
                if name == "col_floor": t = t.rotate(90 * int(r.integers(4)))
                wall.paste(t, (x * P, y * P))
        sheet.paste(wall.resize((W * P * K, H * P * K), Image.NEAREST), (16 + (i % 4) * (W * P * K + 16), 16 + (i // 4) * (H * P * K + 16)))
    sheet.save(sys.argv[1])
