#!/usr/bin/env python3
"""The Wallflower (the Collective's very rare ambusher), built from many small boxes with 32 pixels to a block (tools/boxes.py).

Still the author's (three reference pictures, 8 Dec): gaunt, stooped, faceless, all ribs and joints, arms past its knees, the inside of an unfolded block on its back.
Now it's made of what it hides in: cast in one piece like a wall, with the marks of the boards and the holes of the bolts still on it, cracked open at every joint, and rusty
bars where the ribs would be. Drawn light and neutral: the game tints it towards the wall it came out of. Its bones are WallflowerModel's.

    PYTHONPATH=tools python3 tools/make_wallflower.py [picture.png]
"""
import sys

import numpy as np
from PIL import Image

from boxes import Model, turn, unit
from make_box_creatures import flat, on, patches
from make_lifeform import rough, thread

V = np.array
STONE = [(214, 211, 203), (196, 193, 185), (178, 175, 167), (158, 155, 148), (136, 133, 127), (112, 109, 104), (86, 83, 80), (58, 56, 54), (32, 30, 30)]
RUST = [(142, 98, 72), (116, 78, 58), (92, 62, 49), (68, 48, 41), (46, 35, 32)]


def rows(p, f):
    """Which board of the mould a pixel was cast against, and how near its edge it is."""
    k = p[..., 1] / 2.5
    return np.floor(k), np.abs(k - np.round(k)) * 2.5


def stone(p, n, f):
    b, e = rows(p, f)
    tone = np.abs(np.sin(b * 12.99) * 43758.5) % 1
    c = flat(p, STONE[1])
    c = on(c, STONE[2], tone > .62)
    c = on(c, STONE[0], tone < .2)
    c = patches(p * (1, .5, 1), c, STONE[3], 3.0, 1, .57)
    c = patches(p, c, STONE[0], 2.2, 3, .63)
    c = on(c, STONE[4], (e < .25) & (np.abs(n[..., 1]) < .5), .75)                           # where two boards met
    c = on(c, STONE[6], (rough(p, 1.1, 2) > .69) & (np.abs(n[..., 1]) < .8))                    # and the air got in
    return on(c, STONE[7], thread(p * (1, .7, 1), 4.2, .018, 1) > .25)                     # hairline cracks


def joint(p, n, f):
    """Broken: dark inside, paler gravel."""
    c = flat(p, STONE[6])
    c = patches(p, c, STONE[8], 1.3, 1, .5)
    return patches(p, c, STONE[4], .9, 3, .62)


def low(p, n, f):
    return on(stone(p, n, f), STONE[5], p[..., 1] + 3 * rough(p, 1.6, 0) < 5, .6)


def bar(p, n, f):
    c = flat(p, RUST[2])
    c = patches(p, c, RUST[1], 1.4, 0, .5)
    c = patches(p, c, RUST[0], 1.0, 2, .62)
    c = patches(p, c, RUST[4], 1.2, 3, .6)
    k = np.floor((np.abs(p[..., 0]) + p[..., 1] * .5 + p[..., 2]) * 2)
    return on(c, RUST[3], k % 3 == 0)                                                       # (ribbed, as such bars are)


def tip(p, n, f):
    return on(bar(p, n, f), RUST[4], f["y"] > 0)


for k in (stone, joint, low):
    k.pal = list(range(9))
for k in (bar, tip):
    k.pal = list(range(9, 14))
joint.dark = .3


def wallflower():
    B = [("body", None, (0, 18, 0)), ("chest", "body", (0, 24, 0)), ("neck", "chest", (0, 32, 0)), ("head", "neck", (0, 35, 0)),
         ("back_ribs", "chest", (0, 24, 4.8)), ("flap_r", "chest", (7.2, 24, 4.8)), ("flap_l", "chest", (-7.2, 24, 4.8))]
    for s, nm in ((-1, "r"), (1, "l")):
        B += [("arm_" + nm, "chest", (s * 4.5, 30.5, 0)), ("fore_" + nm, "arm_" + nm, (s * 4.5, 21.5, 0)), ("hand_" + nm, "fore_" + nm, (s * 4.5, 11.5, 0))]
        B += [(f"finger{i}_{nm}", "hand_" + nm, (s * 4.5 - 1 + i, 8.5, 0)) for i in range(3)]
        B += [("leg_" + nm, None, (s * 2, 18, 0)), ("shin_" + nm, "leg_" + nm, (s * 2, 10, 0)), ("foot_" + nm, "shin_" + nm, (s * 2, 2, 0))]
    m = Model(B, STONE + RUST, 808)
    # ---- hips and waist: two broken lumps on a bundle of bars
    m.box("body", (-3, 16.6, -1.5), (3, 19, 1.6), stone)
    m.box("body", (-2.2, 18.8, -1.1), (2.2, 20.4, 1.2), stone, turn(z=.05))
    for x, z in ((-1.1, -.5), (-.3, .6), (.5, -.6), (1.2, .4)):
        m.box("body", (x - .25, 20, z - .25), (x + .25, 24.6, z + .25), bar)
    m.box("body", (-1.6, 21.2, -.9), (1.5, 22.4, .9), joint, turn(z=-.08))
    m.box("body", (-1.9, 22.8, -1.1), (1.8, 24.2, 1.1), stone, turn(z=.07))
    # ---- the chest: a slab at the back, bars bent round to the front, nothing inside
    m.box("chest", (-3.4, 24.2, .5), (3.4, 32, 2), stone)
    m.box("chest", (-2.9, 24.6, -.4), (2.9, 31, .7), joint)
    for i in range(6):
        y, w = 30.4 - i * 1.15, 3.5 - .12 * max(0, i - 2)
        for s in (-1, 1):
            m.box("chest", (s * (w - .25), y - .25, -1.6), (s * (w + .25), y + .25, 1.2), bar, turn(x=.12))
            gone = (i, s) in ((3, 1), (5, -1))                                                       # two are snapped off short
            m.box("chest", (s * (w + .1), y - .55, -2.0), (s * (2.2 if gone else .35), y - .05, -1.5), bar, turn(z=s * .09))
    m.box("chest", (-.5, 24.9, -2.2), (.5, 31, -1.6), stone)                                         # breastbone
    m.box("chest", (-4.2, 30.6, -1.7), (4.2, 32.1, 1.9), stone)                                     # shoulders, cast in one with it
    for s in (-1, 1):
        m.box("chest", (s * 3.2, 29.9, -1.3), (s * 5.2, 31.9, 1.5), stone, turn(z=s * -.12))
        m.box("chest", (s * 1.2, 32, -.6), (s * 3.4, 32.7, 1.3), stone, turn(z=s * -.2))
        m.box("chest", (s * 2.0 - .3, 28.2, 1.95), (s * 2.0 + .3, 28.8, 2.05), joint)                    # bolt holes
    for i in range(6):                                                                          # a spine of its own, pushed out through the back
        m.box("chest", (-.45, 24.8 + i * 1.25, 1.9), (.45, 25.5 + i * 1.25, 2.7), stone)
    # ---- a long neck: bars, and three broken rings
    for x, z in ((-.5, -.3), (.5, -.2), (0, .5)):
        m.box("neck", (x - .25, 31.8, z - .25), (x + .25, 35.6, z + .25), bar)
    for y, a in ((32.6, .1), (33.7, -.12), (34.7, .08)):
        m.box("neck", (-1.1, y - .35, -1.0), (1.1, y + .35, 1.1), stone, turn(z=a, x=a))
    # ---- the head: a block nobody finished. Something has pressed on it from inside, once
    m.box("head", (-2.4, 35.2, -2.1), (2.4, 42.6, 2.5), stone)
    m.box("head", (-2.0, 34.6, -1.7), (2.0, 35.6, 1.4), stone)
    m.box("head", (-2.1, 42.4, -1.7), (2.2, 43.3, 2.0), stone, turn(z=.03))
    m.box("head", (-1.9, 35.7, -2.55), (1.9, 41.9, -2.0), stone)                                      # its face: one flat plate
    m.box("head", (-1.8, 40.2, -2.75), (1.8, 40.9, -2.4), stone)                                     # the ghost of a brow
    m.box("head", (-.35, 38, -2.8), (.35, 40.3, -2.4), stone)
    m.box("head", (1.3, 41.4, -2.7), (2.6, 43.0, -.9), joint, turn(z=.5))                                 # a corner is gone
    for y in (37.0, 41.2):
        m.box("head", (-2.46, y - .3, .4), (-2.36, y + .3, 1), joint)
        m.box("head", (2.36, y - .3, .4), (2.46, y + .3, 1), joint)
    m.box("head", (1.0, 42.9, 1.0), (1.45, 45.4, 1.45), tip, turn(z=-.35, x=.2))                            # two ends of bar stick out of the top
    m.box("head", (-1.0, 42.9, .2), (-.55, 44.4, .65), tip, turn(z=.2, x=-.25))
    # ---- arms past its knees
    for s, nm in ((-1, "r"), (1, "l")):
        x = s * 4.5
        m.box("arm_" + nm, (x - .9, 28.6, -.95), (x + .9, 31.2, .95), stone)
        m.box("arm_" + nm, (x - .75, 23.2, -.8), (x + .75, 28.4, .8), stone, turn(z=s * .02))
        for a, b in ((28.0, 29.0), (21.2, 23.6)):
            m.box("arm_" + nm, (x - .25, a, -.45), (x + .25, b, .05), bar)
        m.box("arm_" + nm, (x + s * .1, 21.1, .1), (x + s * .5, 23.8, .5), bar)
        m.box("arm_" + nm, (x - .6, 27.9, -.6), (x + .6, 28.9, .6), joint)
        m.box("fore_" + nm, (x - .7, 20.7, -.75), (x + .7, 22.2, .85), joint)                                # an elbow of rubble
        m.box("fore_" + nm, (x - .85, 16.0, -.85), (x + .85, 21.0, .85), stone)
        m.box("fore_" + nm, (x - .65, 13.4, -.7), (x + .65, 16.4, .7), stone, turn(z=s * -.04))
        m.box("fore_" + nm, (x - .25, 11.2, -.25), (x + .25, 13.8, .25), bar)
        m.box("hand_" + nm, (x - 1.4, 9.4, -.65), (x + 1.4, 11.7, .65), stone)
        m.box("hand_" + nm, (x - 1.3, 8.6, -.5), (x + 1.3, 9.6, .5), joint)
        for i, ln in enumerate((3.9, 4.6, 3.6)):
            fx = x - 1 + i
            m.box(f"finger{i}_{nm}", (fx - .3, 8.6 - ln * .5, -.3), (fx + .3, 9.0, .3), bar)
            m.limb(f"finger{i}_{nm}", (fx, 8.7 - ln * .45, 0), (fx, 8.6 - ln, -.9), .45, .45, tip)
        t = V([x - s * 1.3, 10.6, -.4])
        m.limb("hand_" + nm, t, t + (-s * .6, -2.4, -.9), .5, .5, tip)
        # ---- legs like posts
        x = s * 2
        m.box("leg_" + nm, (x - 1.2, 15.4, -1.25), (x + 1.2, 18.2, 1.25), stone)
        m.box("leg_" + nm, (x - 1.0, 11.4, -1.05), (x + 1.0, 15.6, 1.05), stone, turn(z=s * .03))
        m.box("leg_" + nm, (x - .7, 9.4, -.7), (x + .7, 11.8, .7), joint)
        m.box("shin_" + nm, (x - .95, 9.0, -1.3), (x + .95, 10.9, .6), stone)                               # kneecap
        m.box("shin_" + nm, (x - .9, 4.4, -.9), (x + .9, 9.4, .9), low)
        for q in (-.4, .4):
            m.box("shin_" + nm, (x + q - .25, 1.4, -.25), (x + q + .25, 4.8, .25), bar)
        m.box("foot_" + nm, (x - 1.1, .05, -1.2), (x + 1.1, 1.9, 1.9), low)
        m.box("foot_" + nm, (x - 1.3, .05, -4.3), (x + 1.3, 1.1, .4), low, turn(y=s * -.06))
        for i in range(3):
            m.box("foot_" + nm, (x - 1.15 + i * .8, .05, -5.1 + .25 * abs(i - 1)), (x - .45 + i * .8, .6, -4.1), joint)
    # ---- the inside of the block it unfolded: a mat of bars on the panel, more on each flap, all bent
    r = np.random.default_rng(5)
    m.box("back_ribs", (-.3, 23.4, 4.0), (.3, 41, 4.6), bar)

    def rib(bone, at, d, n):
        ln = (1 - .05 * (n % 8)) * (.55 if n % 5 == 3 else 1)
        a = V([0, 0, -1.])                                                                                 # (towards you, looking at its front)
        p, ang = V(at, float), r.uniform(-.1, .1)
        for k, w in enumerate((6.6, 4.6, 2.9)):
            q = p + (d * w * ln * np.cos(ang), r.uniform(-.7, .45) * w * .3, -w * ln * np.sin(ang))
            m.limb(bone, p, q, .5, .5, bar if k < 2 else tip, .15, .15, fwd=(0, 1, 0))
            p, ang = q, ang + r.uniform(.4, .75)

    for i in range(8):
        for d in (1, -1):
            rib("back_ribs", (0, 25 + 2.1 * i, 4.2), d, i * 2 + (d > 0))
            rib("flap_r" if d > 0 else "flap_l", (d * 7.2, 25 + 2.1 * i, 4.4), d, 20 + i * 2 + (d > 0))
    m.build().write("wallflower", ("wallflower", lambda f: f["px"]))
    return m


if __name__ == "__main__":
    m = wallflower()
    if len(sys.argv) > 1:
        a = [m.view(t, (0, 22, 0), 15, (520, 780), .05) for t in (0, .7, np.pi / 2, np.pi - .5)] + [m.view(.45, (0, 37, 0), 46, (520, 780))]
        Image.fromarray(np.concatenate(a, 1)).save(sys.argv[1])
