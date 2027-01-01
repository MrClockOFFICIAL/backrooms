#!/usr/bin/env python3
"""The redone Potholes' materials (run after make_potholes.py, whose plain cubes these replace), and its new blocks: the wet road, the storm
drains, the caves, the older road, the covers, and both kinds of street lamp.

Every surface has several faces with the same edges, so the lot shows no repeat: cracks, stains and stones fade out before a face ends.

    python3 tools/make_potholes_remodel.py [preview.png]
"""
import glob
import json
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, "tools")
from concretekit import EDGE, P, T, X, Y, boards, ground, rng, streaks, wrap
from modelkit import R, Sheet, box, model, rot, solid, w

SHOW, NAMES = [], {}
ROUND = np.clip((15.5 - np.hypot(X - 15.5, Y - 15.5)) / 8, 0, 1)                       # stains end round, not square


def blot(a, r, amount, cells=5):
    m = np.clip((wrap(r, cells) - .38) * 3, 0, 1) * ROUND
    return a * (1 - amount * m)[..., None]


def save(name, a):
    Image.fromarray(np.dstack([np.clip(a, 0, 255), np.full((P, P), 255.0)]).astype(np.uint8)).save(T + name + ".png")


def item(name, ref, label):
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": ref}})
    NAMES["block.backrooms." + name] = label


def surface(name, label, n, make, turn=False, sides=None):
    for f in glob.glob(T + name + "_[0-9].png") + glob.glob(R + f"models/block/{name}_[0-9].json"): os.remove(f)
    out = []
    for k in range(n):
        tex = name if k == 0 else f"{name}_{k}"
        save(tex, make(k, rng(f"{name}{k}")))
        SHOW.append(tex)
        t = f"backrooms:block/{tex}"
        w(R + f"models/block/{tex}.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {"top": t, "bottom": sides or t, "side": sides or t}} if sides
          else {"parent": "minecraft:block/cube_all", "textures": {"all": t}})
        out += [{"model": t} | ({"y": q} if q else {}) for q in (0, 90, 180, 270)] if turn else [{"model": t}]
    w(R + f"blockstates/{name}.json", {"variants": {"": out}})
    item(name, f"backrooms:block/{name}", label)


# ------------------------------------------------------------------------------------------------ the road

def tar(kind, tone=(56, 55, 56), stones=.16, light=(148, 142, 132)):
    """Asphalt: stones of two sizes in the binder. The stones are the kind's own, so every face of it has the same edges."""
    r = rng(kind)
    a = ground(kind, tone, .14, .05)
    m = r.random((P, P))
    a[m < stones] = a[m < stones] * .45 + np.array(light) * .55 * r.uniform(.6, 1.05, ((m < stones).sum(), 1))
    a[m > .92] *= .6
    for _ in range(12):
        x, y = r.integers(1, P - 2), r.integers(1, P - 2)
        a[y:y + 2, x:x + 2] = np.array(light) * r.uniform(.5, .85)
        a[y + 2, x:x + 2] *= .6
    return a


def loose(a, r, n):
    """A few stones that aren't where the others are, away from the edges."""
    for _ in range(n):
        x, y = r.integers(5, P - 6), r.integers(5, P - 6)
        a[y, x] = np.array([150, 144, 134]) * r.uniform(.5, 1)
        a[y + 1, x] *= .7
    return a


def crack(a, r, n=1, wide=False, dark=.38):
    for _ in range(n):
        x, y, t = r.uniform(8, P - 8), r.uniform(8, P - 8), r.uniform(0, 6.3)
        for way in (0, np.pi):
            u, v, q = x, y, t + way
            for _ in range(22):
                q += r.normal(0, .35); u += np.cos(q) * .8; v += np.sin(q) * .8
                if not (2 < u < P - 3 and 2 < v < P - 3): break
                i, j = int(v), int(u)
                a[i, j] *= dark
                if wide: a[i, j + 1] *= .6
                a[i - 1, j] *= 1.1
    return a


def road(k, r):
    a = loose(tar("potholes_asphalt"), r, 6)
    if k in (1, 4): a = blot(a, r, .22)
    if k == 2: a = crack(a, r)
    if k == 3: a = a * (1 + .12 * np.clip((wrap(r, 3) - .5) * 3, 0, 1) * EDGE)[..., None]
    return a


def cells(r, n, wide):
    """A net of cracks that tiles."""
    pts = r.random((n, 2)) * P
    d = np.sort(np.stack([np.min([np.hypot(X - x - a, Y - y - b) for a in (-P, 0, P) for b in (-P, 0, P)], 0) for x, y in pts]), 0)
    return d[1] - d[0] < wide, d[0]


def gator(k, r):
    a = tar("potholes_asphalt_gator", (60, 58, 58))
    net, mid = cells(rng("gatornet"), 26, 1.15)
    a *= (1.08 - mid / 40)[..., None]
    a[net] *= .32
    a[np.roll(net, 1, 0) & ~net] *= 1.16
    if k: a = blot(a, r, .25)
    if k == 2:                                                                       # pieces of it gone
        m = np.hypot(X - 16, Y - 15) < 4.5 + np.sin(np.arctan2(Y - 15, X - 16) * 3)
        a[m] = a[m] * .35 + np.array([70, 62, 52]) * .5
    return a


def patched(k, r):
    a = tar("potholes_asphalt_patched", (36, 36, 38), .07, (104, 102, 98))
    return blot(a, r, .3) if k else a


def worn(k, r):
    a = tar("potholes_asphalt_worn", (84, 80, 75), .3, (168, 160, 146))
    return crack(a, r) if k == 1 else blot(a, r, .16) if k else a


def paint(kind, tint):
    def make(k, r):
        a = tar(kind)
        m = (np.abs(X - 15.5) < 5.6) & (wrap(rng(kind + "chips"), 11) > (.3, .42, .36)[k])
        a[m] = a[m] * .3 + np.array(tint) * .62 * (.8 + .35 * wrap(r, 6)[m][:, None])
        return a
    return make


def slab(k, r, kind="potholes_concrete", tone=(140, 137, 129)):
    a = ground(kind, tone, .12, .045)
    joint = np.minimum.reduce([X, Y])
    a[joint == 0] *= .5
    a[joint == 1] *= 1.08
    if k in (1, 3): a = blot(a, r, .14)
    if k == 2: a = crack(a, r, 1, dark=.55)
    return a


def slab_cracked(k, r):
    a = crack(slab(0, r), r, 2, True, .4)
    if k:                                                                            # a corner gone, its stones showing
        m = np.hypot(X - 24, Y - 23) < 5 + 1.3 * np.sin(np.arctan2(Y - 23, X - 24) * 4 + k)
        a[m] *= .66
        a[m & (wrap(r, 13) > .6)] *= 1.35
    return a


def slab_stained(k, r):
    m = np.clip((wrap(r, 5) - .3) * 3, 0, 1) * ROUND
    return slab(0, r) * (1 - .62 * m)[..., None] + np.array([26, 22, 19]) * (.3 * m)[..., None]


def gravel(k, r, kind="potholes_gravel", tone=(104, 98, 88), n=150, big=2.7):
    q = rng(kind)
    a = ground(kind, np.array(tone) * .55)
    for _ in range(n):
        x, y, s, t = q.uniform(0, P), q.uniform(0, P), q.uniform(1, big), np.array(tone) * q.uniform(.7, 1.25)
        for ox in (-P, 0, P):
            for oy in (-P, 0, P):
                d = np.hypot(X - x - ox, (Y - y - oy) * q.uniform(1, 1.02))
                a[d < s] = t * (1.12 - .1 * (Y - y - oy)[d < s][:, None] / s)
                a[(d >= s) & (d < s + .8) & (Y > y + oy)] *= .7
    return blot(a, r, .2) if k else a


def subbase(k, r):
    a = gravel(0, r, "potholes_subbase", (122, 118, 108), 46, 4.6)
    if k == 1:                                                                       # a stump of bar, and what it wept
        a[13:16, 8:22] = np.array([78, 54, 42]) * (1 + .3 * (X[13:16, 8:22] % 3 == 0))[..., None]
        a[16, 8:22] *= .5
    return blot(a, r, .2) if k == 2 else a


def rubble(k, r):
    a = gravel(0, r, "potholes_rubble", (74, 70, 64), 60, 4.2)
    q = rng(f"slabs{k}")
    for _ in range(3):                                                               # pieces of the road, lying in it
        x, y, s, t = q.uniform(9, P - 9), q.uniform(9, P - 9), q.uniform(3, 5.5), q.uniform(0, 3)
        u, v = (X - x) * np.cos(t) + (Y - y) * np.sin(t), (Y - y) * np.cos(t) - (X - x) * np.sin(t)
        m = (np.abs(u) < s) & (np.abs(v) < s * .7)
        a[m] = tar("potholes_asphalt")[m] * 1.12
        a[(np.abs(u) < s + 1) & (np.abs(v) < s * .7 + 1) & ~m & (v > 0)] *= .5
    return a


surface("potholes_asphalt", "Asphalt", 5, road, True)
surface("potholes_asphalt_cracked", "Cracked Asphalt", 4, lambda k, r: crack(tar("potholes_asphalt"), r, 2 + k % 2, True), True)
surface("potholes_asphalt_gator", "Alligator-Cracked Asphalt", 3, gator, True)
surface("potholes_asphalt_patched", "Patched Asphalt", 2, patched, True)
surface("potholes_asphalt_worn", "Worn Asphalt", 3, worn, True)
surface("potholes_asphalt_line", "Painted Asphalt", 3, paint("potholes_asphalt", (206, 172, 74)))
surface("potholes_concrete", "Pavement Concrete", 4, slab)
surface("potholes_concrete_cracked", "Cracked Pavement Concrete", 3, slab_cracked)
surface("potholes_concrete_stained", "Oil-Stained Pavement Concrete", 3, slab_stained)
surface("potholes_gravel", "Road Base Gravel", 2, gravel, True)
surface("potholes_subbase", "Broken Concrete Subbase", 3, subbase)
surface("potholes_rubble", "Pothole Rubble", 3, rubble, True)


# ------------------------------------------------------------------------------------------------ pillars, roof, earth, obelisks

def pillar(k, r):
    """Cast against upright planks."""
    a = boards(ground("potholes_pillar", (132, 128, 120), .09), "potholes_pillar").transpose(1, 0, 2).copy()
    if k in (1, 3): a = streaks(a, r, 2, .24, (.7, .9, 1.1))
    if k == 2: a = blot(a, r, .16)
    return a


def roof(k, r):
    a = boards(ground("potholes_roof", (86, 82, 76), .1), "potholes_roof", 16)
    if k == 1: a = a * (1 - np.clip((wrap(r, 5) - .35) * 2.4, 0, 1)[..., None] * ROUND[..., None] * np.array([.06, .24, .36]))
    return blot(a, r, .25) if k == 2 else a


def earth(k, r):
    a = gravel(0, r, "potholes_earth", (84, 68, 52), 26, 2.2)
    a = a * .45 + ground("potholes_earth2", (70, 56, 43), .3, .09) * .6
    return blot(a, r, .2) if k else a


def obelisk(k, r):
    """Black stone, ground smooth, with thin pale veins. The veins run on from block to block."""
    q = rng("potholes_obelisk")
    a = ground("potholes_obelisk", (27, 26, 31), .3, .05)
    v = np.abs(np.sin((X * 2 + Y) * np.pi / P + 2.4 * wrap(q, 3) * EDGE))
    a += (np.clip(1 - v / .05, 0, 1) * .5)[..., None] * np.array([80, 76, 92])
    if k == 1: a += (np.exp(-((X - Y * .6 - 6 - 2 * np.sin(Y / 4)) / .7) ** 2) * EDGE * .8)[..., None] * np.array([74, 72, 90])
    if k == 2:
        for _ in range(5): a[r.integers(6, P - 6), r.integers(6, P - 6)] += np.array([90, 86, 110])
    return a


def masonry(k, r):
    a = ground("potholes_obelisk_inner", (56, 53, 58), .16, .06)
    for y in range(0, P, 16):
        a[y] *= .4; a[y + 1] *= 1.2
        x = (y // 16) * 16 + 7
        a[y:y + 16, x % P] *= .45
        a[y:y + 16, (x + 1) % P] *= 1.15
        a[y:y + 16] *= 1 + rng(f"course{y}").uniform(-.08, .08)
    chis = (X + Y * 2 + (wrap(rng("chis"), 5) * 6).astype(int)) % 7 == 0
    a[chis] *= .88
    return blot(a, r, .2) if k else a


surface("potholes_pillar", "Board-Formed Concrete", 4, pillar)
surface("potholes_roof", "Potholes Roof Concrete", 3, roof)
surface("potholes_earth", "Packed Earth", 2, earth, True)
surface("potholes_obelisk", "Obelisk Stone", 3, obelisk)
surface("potholes_obelisk_inner", "Obelisk Masonry", 2, masonry)


def brick(k, r):
    """Old sooty brick, four courses to a block."""
    a = ground("potholes_brick", (120, 74, 60), .16, .06)
    q = rng("bricks")
    for j in range(4):
        for i in range(2):
            u, v = (X - i * 16 - (8 if j % 2 else 0)) % P, Y - j * 8
            m = (u < 16) & (v >= 0) & (v < 8)
            a[m] *= q.uniform(.72, 1.18)
            a[m & ((u == 0) | (v == 0))] = np.array([104, 98, 90]) * .8
            a[m & (v == 1) & (u > 0)] *= 1.14
    return blot(a, r, .4) if k else a


def planks(k, r):
    """Shuttering: rough boards, muddy."""
    a = boards(ground("potholes_boards", (134, 108, 76), .14, .07), "potholes_boards")
    for x in (3, 28): a[3::8, x] *= .4
    return blot(a, r, .35) if k else a


surface("potholes_brick", "Sooty Brick", 3, brick)
surface("potholes_boards", "Shuttering Boards", 2, planks)


# ------------------------------------------------------------------------------------------------ below

def drain_wall(k, r):
    """Rings of cast concrete, furred with what the water left."""
    a = ground("potholes_drain_wall", (112, 116, 110), .14, .05)
    a[:, 0] *= .5; a[:, 1] *= 1.1
    a[0] *= .8
    if k in (1, 3): a = streaks(a, r, 3, .3, (1, .8, .95))
    if k == 2: a = blot(a, r, .25)
    if k == 3: a = a * (1 - np.clip((Y - 18) / 14, 0, 1)[..., None] * EDGE[..., None] * np.array([.3, .16, .3]))
    return a


def drain_floor(k, r):
    a = ground("potholes_drain_floor", (92, 92, 84), .2, .07)
    a = a * (1 - np.clip((wrap(rng("silt"), 4) - .45) * 2, 0, 1)[..., None] * np.array([.18, .26, .38]))
    return loose(blot(a, r, .2) if k else a, r, 5)


def cave(k, r):
    """Washed-out ground: earth in beds, with stones in it."""
    a = ground("potholes_cave", (104, 86, 66), .22, .07)
    a *= (1 + .13 * np.sin((Y + 3 * np.sin(X * 2 * np.pi / P)) * 2 * np.pi / 16))[..., None]
    q = rng(f"cave stones{k}")
    for _ in range(9):
        x, y, s = q.uniform(3, P - 4), q.uniform(3, P - 4), q.uniform(.8, 1.9)
        d = np.hypot((X - x) * .8, Y - y)
        a[d < s] = np.array([122, 112, 98]) * q.uniform(.75, 1.1)
        a[(d >= s) & (d < s + 1) & (Y > y)] *= .6
    return blot(a, r, .25) if k else a


def setts(k, r):
    """The older road: small stone setts, worn round, dark in the joints."""
    a = ground("potholes_old_road", (98, 88, 80), .15, .06)
    q = rng("setts")
    for j in range(4):
        for i in range(4):
            x, y = i * 8 + (4 if j % 2 else 0), j * 8
            u, v = (X - x) % P, Y - y
            m = (u < 8) & (v >= 0) & (v < 8)
            e = np.minimum(np.minimum(u, 7 - u), np.minimum(v, 7 - v))
            a[m] *= q.uniform(.82, 1.16)
            a[m & (e == 0)] *= .42
            a[m & (e == 1) & (v < 3)] *= 1.18
    if k == 1: a = a * (1 - np.clip((wrap(r, 3) - .5) * 3, 0, 1)[..., None] * EDGE[..., None] * np.array([.35, .3, .25]))
    return a


def old_line(k, r):
    a = setts(0, r)
    m = (np.abs(X - 15.5) < 4) & (wrap(rng("oldline"), 9) > .38)
    a[m] = a[m] * .45 + np.array([204, 196, 176]) * .45
    return a


def flags(k, r):
    a = ground("potholes_old_pavement", (118, 108, 96), .14, .06)
    for v in (0, 16): a[v] *= .45; a[v + 1] *= 1.15
    a[:16, 0] *= .45; a[16:, 16] *= .45
    return crack(a, r, 1, dark=.55) if k == 1 else blot(a, r, .16) if k else a


surface("potholes_drain_wall", "Storm Drain Concrete", 4, drain_wall)
surface("potholes_drain_floor", "Storm Drain Floor", 3, drain_floor, True)
surface("potholes_cave", "Washed-Out Ground", 3, cave)
surface("potholes_old_road", "Old Setts", 2, setts)
surface("potholes_old_line", "Painted Old Setts", 1, old_line)
surface("potholes_old_pavement", "Old Paving Flags", 3, flags)

# the road under water: half a block of it, so the water over it is knee deep
t = "backrooms:block/potholes_asphalt_worn"
w(R + "models/block/potholes_wet_road.json", {"parent": "minecraft:block/slab", "textures": {"bottom": t, "top": t, "side": "backrooms:block/potholes_asphalt"}})
w(R + "blockstates/potholes_wet_road.json", {"variants": {"": {"model": "backrooms:block/potholes_wet_road"}}})
item("potholes_wet_road", "backrooms:block/potholes_wet_road", "Sunken Asphalt")

# ------------------------------------------------------------------------------------------------ iron things

s = Sheet("potholes_iron", grid=4)
iron = s.cell("iron", solid((66, 63, 62), 16, .2, ((84, 62, 50), .7)))
rust = s.cell("rust", solid((88, 64, 50), 18, .25, ((62, 52, 48), .6)))
steel = s.cell("steel", solid((112, 112, 106), 12, .2, ((98, 78, 62), .8)))
black = s.cell("black", solid((34, 34, 36), 10, .2))
hole = s.cell("hole", solid((9, 8, 8), 4, 0))


def glass(tint, hot):
    def d(f, r, p):
        y, x = np.mgrid[0:p, 0:p]
        a = np.full((p, p, 4), 255.0)
        k = np.exp(-(((x - p / 2 + .5) / (p * .34)) ** 2 + ((y - p / 2 + .5) / (p * .34)) ** 2))[..., None]
        a[..., :3] = np.array(tint) * (1 - k) + np.array(hot) * k
        a[:, ::8, :3] *= .86
        return a
    return d


def cover(f, r, p):
    """A cast cover: a ring, and raised studs."""
    y, x = np.mgrid[0:p, 0:p]
    d = np.hypot(x - p / 2 + .5, y - p / 2 + .5)
    a = np.full((p, p, 4), 255.0)
    a[..., :3] = np.array([74, 70, 68]) * (1 + r.normal(0, .06, (p, p)))[..., None]
    a[((x // 3 + y // 3) % 2 == 0) & (d < 11), :3] *= 1.35
    a[((x // 3 + y // 3) % 2 == 1) & (d < 11), :3] *= .72
    a[(d > 11) & (d < 12.5), :3] *= .45
    a[d > 14.5, :3] *= .55
    m = r.random((p, p)) > .93
    a[m, :3] = np.array([84, 64, 52])
    return a


sodium, warm = s.cell("sodium", glass((232, 122, 34), (255, 226, 150))), s.cell("warm", glass((214, 168, 92), (255, 240, 200)))
lid = s.cell("lid", cover)
way = s.cell("way", lambda f, r, p: cover(f, r, p) * np.array([.92, 1.02, .96, 1]))
s.save()

FACING = {"north": 0, "east": 90, "south": 180, "west": 270}

# a cover on a ladder shaft: shut, a lid level with the road; open, stood on its edge
rim = [box([0, 13, 0], [16, 16, 1.5], iron), box([0, 13, 14.5], [16, 16, 16], iron), box([0, 13, 1.5], [1.5, 16, 14.5], iron), box([14.5, 13, 1.5], [16, 16, 14.5], iron)]
shut = model("potholes_cover", s, rim + [box([1.5, 13.6, 1.5], [14.5, 15.6, 14.5], {"up": lid, "down": lid, "north": iron, "south": iron, "east": iron, "west": iron}),
                                         box([7, 15.6, 2.6], [9, 15.9, 3.4], hole, faces=["up"])])
opened = model("potholes_cover_open", s, rim + [box([1.5, 16, 13.6], [14.5, 29, 15.6], {"north": lid, "south": lid, "up": iron, "down": iron, "east": iron, "west": iron})])
w(R + "blockstates/potholes_cover.json", {"variants": {"open=false": {"model": shut}, "open=true": {"model": opened}}})
item("potholes_cover", shut, "Shaft Cover")

# the manholes that lead somewhere else: round, on their own frame, a little proud of the road
import math
ring = []
for k in range(4):
    h = 7.2 * math.tan(math.pi / 8)
    if k % 2 == 0:
        ring.append(box([8 - h, 0, .8], [8 + h, 1.1, 15.2] if k == 0 else [8 + h, 1.1, 15.2], iron) if k == 0 else box([.8, 0, 8 - h], [15.2, 1.1, 8 + h], iron))
    else:
        ring.append(box([8 - h, 0, .8], [8 + h, 1.09, 15.2], iron, rot("y", 45 if k == 1 else -45, [8, 0, 8])))
m = model("potholes_manhole", s, ring + [box([2.6, 1.1, 2.6], [13.4, 1.5, 13.4], way), box([5, 1.5, 7.6], [6.4, 1.8, 8.4], black), box([9.6, 1.5, 7.6], [11, 1.8, 8.4], black)])
w(R + "blockstates/potholes_manhole.json", {"variants": {"": {"model": m}}})
item("potholes_manhole", m, "Manhole")

# the lot's lamps: a tall steel post, an arm, a hooded sodium head. The older road's: cast iron, a lantern of four panes
post = model("potholes_post", s, [box([6.6, 0, 6.6], [9.4, 16, 9.4], steel)])
foot = model("potholes_post_foot", s, [box([6.6, 0, 6.6], [9.4, 16, 9.4], steel), box([4.6, 0, 4.6], [11.4, 1, 11.4], iron), box([5.8, 1, 5.8], [10.2, 5, 10.2], rust)]
             + [box([a, 1, b], [a + 1, 1.8, b + 1], black) for a in (4.9, 10.1) for b in (4.9, 10.1)])
head = model("potholes_post_lamp", s, [box([6.6, 0, 6.6], [9.4, 9, 9.4], steel), box([6.8, 8, -4], [9.2, 10.2, 9.4], steel),
             box([4.6, 7.6, -13], [11.4, 11, -1.5], iron), box([5.6, 11, -11.5], [10.4, 12, -3], iron),
             box([5.2, 6.8, -12.2], [10.8, 7.6, -2.6], sodium, shade=False, light=15)])
w(R + "blockstates/potholes_post.json", {"variants": {f"foot={f}": {"model": foot if f == "true" else post} for f in ("true", "false")}})
w(R + "blockstates/potholes_post_lamp.json", {"variants": {f"facing={d}": {"model": head} | ({"y": y} if y else {}) for d, y in FACING.items()}})
item("potholes_post", foot, "Street Lamp Post")
item("potholes_post_lamp", head, "Street Lamp Head")
dark = json.loads(json.dumps(json.load(open(R + "models/block/potholes_post_lamp.json"))))
for e in dark["elements"]:
    if e.pop("light_emission", None):
        e.pop("shade_direction_override", None)
        for v in e["faces"].values(): v["uv"] = hole
w(R + "models/block/potholes_post_lamp_dark.json", dark)
w(R + "blockstates/potholes_post_lamp.json", {"variants": {f"facing={d},lit={l}": {"model": head if l == "true" else head + "_dark"} | ({"y": y} if y else {}) for d, y in FACING.items() for l in ("true", "false")}})
# too bright to look at: two crossed sheets of light round a lit head (the item and the fallen ones go without)
_y, _x = np.mgrid[0:32, 0:32]
_d = np.hypot(_x - 15.5, _y - 15.5) / 15.5
Image.fromarray(np.dstack([np.ones((32, 32, 3)) * np.array((255, 176, 84), float), np.clip(1 - _d, 0, 1) ** 2 * 190]).astype(np.uint8)).save(T + "potholes_halo.png")
lit = json.load(open(R + "models/block/potholes_post_lamp.json"))
lit["textures"]["h"] = {"sprite": "backrooms:block/potholes_halo", "force_translucent": True}
for a_, b_, f_ in (([-5, -7, -7.4], [21, 19, -7.4], ("north", "south")), ([8, -7, -16], [8, 19, 6], ("east", "west"))):
    lit["elements"].append({"from": a_, "to": b_, "shade_direction_override": "up", "light_emission": 15, "faces": {q: {"uv": [0, 0, 16, 16], "texture": "#h"} for q in f_}})
w(R + "models/block/potholes_post_lamp_lit.json", lit)
w(R + "blockstates/potholes_post_lamp.json", {"variants": {f"facing={d},lit={l}": {"model": head + ("_lit" if l == "true" else "_dark")} | ({"y": y} if y else {}) for d, y in FACING.items() for l in ("true", "false")}})
w(R + "blockstates/potholes_post_down.json", {"variants": {f"facing={d},piece={k}": {"model": m2, "x": 270} | ({"y": (y + 180) % 360} if (y + 180) % 360 else {}) for d, y in FACING.items() for k, m2 in enumerate((post, foot, head, head + "_dark"))}})
item("potholes_post_down", post, "Fallen Street Lamp")
op = model("potholes_old_post", s, [box([6.9, 0, 6.9], [9.1, 16, 9.1], black), box([6.3, 7, 6.3], [9.7, 8.4, 9.7], black)])
of = model("potholes_old_post_foot", s, [box([6.9, 0, 6.9], [9.1, 16, 9.1], black), box([4.5, 0, 4.5], [11.5, 2, 11.5], black), box([5.4, 2, 5.4], [10.6, 7, 10.6], black), box([6, 7, 6], [10, 9, 10], black)])
oh = model("potholes_old_lamp", s, [box([6.9, 0, 6.9], [9.1, 2.4, 9.1], black), box([5.2, 2.4, 5.2], [10.8, 3.4, 10.8], black),
           box([5.5, 3.4, 5.5], [10.5, 10.4, 10.5], warm, shade=False, light=14, faces=["north", "south", "east", "west"]),
           *[box([a, 3.4, b], [a + .8, 10.6, b + .8], black) for a in (5, 10.2) for b in (5, 10.2)],
           box([4.4, 10.4, 4.4], [11.6, 11.4, 11.6], black), box([5.8, 11.4, 5.8], [10.2, 13, 10.2], black), box([7.4, 13, 7.4], [8.6, 14.6, 8.6], black)])
w(R + "blockstates/potholes_old_post.json", {"variants": {f"foot={f}": {"model": of if f == "true" else op} for f in ("true", "false")}})
w(R + "blockstates/potholes_old_lamp.json", {"variants": {"": {"model": oh}}})
item("potholes_old_post", of, "Old Lamp Post")
item("potholes_old_lamp", oh, "Old Lamp Lantern")
# the panel lamps in the roof and on the pillars: a caged orange tube in a steel tray
panel = model("potholes_lamp", s, [box([0, 0, 0], [16, 16, 16], iron), *[box([2, 2, -.01], [14, 14, 0], sodium, shade=False, light=15, faces=["north"])],
              box([2, 2, 16], [14, 14, 16.01], sodium, shade=False, light=15, faces=["south"]), box([-.01, 2, 2], [0, 14, 14], sodium, shade=False, light=15, faces=["west"]),
              box([16, 2, 2], [16.01, 14, 14], sodium, shade=False, light=15, faces=["east"]), box([2, -.01, 2], [14, 0, 14], sodium, shade=False, light=15, faces=["down"]),
              box([2, 16, 2], [14, 16.01, 14], sodium, shade=False, light=15, faces=["up"])])
w(R + "blockstates/potholes_lamp.json", {"variants": {"": {"model": panel}}})
item("potholes_lamp", panel, "Sodium Lamp")

p = R + "lang/en_us.json"
lang = json.load(open(p))
lang.update(NAMES)
open(p, "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
for t in ("wither_immune", "dragon_immune"):
    p = f"src/main/resources/data/minecraft/tags/block/{t}.json"
    d = json.load(open(p))
    d["values"] += [v for v in (k.replace("block.backrooms.", "backrooms:") for k in NAMES) if v not in d["values"]]
    open(p, "w").write(json.dumps(d, indent=1))

if len(sys.argv) > 1:                                                                 # every material as a wall of its own faces
    kinds = [n for n in SHOW if not n[-1].isdigit()]
    im = Image.new("RGB", (6 * 204, (len(kinds) + 5) // 6 * 204), (20, 20, 20))
    for i, n in enumerate(kinds):
        fs = [Image.open(T + f + ".png").convert("RGB") for f in SHOW if f == n or f[:-2] == n]
        q = rng("show" + n)
        for a in range(4):
            for b in range(4): im.paste(fs[q.integers(0, len(fs))].resize((48, 48), 0), (i % 6 * 204 + a * 48, i // 6 * 204 + b * 48))
    im.save(sys.argv[1])
print(len(NAMES), "blocks")
