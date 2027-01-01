#!/usr/bin/env python3
"""Oosna, the Fisher Mill Lifeform and the blob, built from many small boxes with 32 pixels to a block (tools/boxes.py).

Their designs, sizes and bones are those of the smooth models before them (make_oosna_real.py, make_lifeform.py), so the game moves them as it did.
Writes meshes/{oosna,lifeform,blob}.bin and their pictures in textures/entity/. Momo stays smooth (make_momo_real.py).

    PYTHONPATH=tools python3 tools/make_box_creatures.py [oosna|lifeform|blob ...]
"""
import sys
import numpy as np

from boxes import Model, turn, unit
from make_lifeform import mixc, noise, rough, thread

V = np.array
SIDES = ((-1, "r"), (1, "l"))


def flat(p, c):
    return np.zeros(p.shape) + np.array(c, float)


def on(c, colour, where, much=1.):
    """Colour on some pixels, all or nothing."""
    return mixc(c, colour, np.asarray(where, float) * much)


def patches(p, c, colour, size, which, over, much=1.):
    return on(c, colour, .8 * noise(p, size, which) + .2 * noise(p, size / 2.5, which) > over, much)


# ================================================================== Oosna


LINKS, LINK = 14, 6.4


def oosna():
    C = V([0, 43.2, -2.4])
    B = [("pelvis", None, (0, 23.6, .5)), ("spine", "pelvis", (0, 26.6, .7)), ("chest", "spine", (0, 31, .4)), ("neck", "chest", (0, 38, -.1)), ("head", "neck", (0, 40.6, -1.6)),
         ("eye_r", "head", (-1.08, 43.2, -4.12)), ("eye_l", "head", (1.08, 43.2, -4.12)),
         ("arm_r", "chest", (-4.9, 36.4, .3)), ("fore_r", "arm_r", (-6.2, 27.6, .7)), ("hand_r", "fore_r", (-6.7, 18.8, -.5)), ("fing_r", "hand_r", (-6.8, 16.0, -.9)), ("stub", "chest", (4.9, 36.4, .3))]
    for s, nm in SIDES:
        B += [("thigh_" + nm, "pelvis", (s * 2.0, 22.4, .4)), ("shin_" + nm, "thigh_" + nm, (s * 2.3, 12.4, -.2)), ("foot_" + nm, "shin_" + nm, (s * 2.4, 1.9, .9))]
    root = {}
    for s, nm in SIDES:
        root[nm] = V([s * 2.1, 34.4, 2.7])
        for k in range(LINKS):
            B.append((f"tent_{nm}{k}", "chest" if k == 0 else f"tent_{nm}{k - 1}", tuple(root[nm] + (0, 0, k * LINK))))
    m = Model(B, [(226, 219, 206), (208, 198, 184), (187, 174, 161), (163, 149, 138), (136, 122, 113), (108, 94, 88), (80, 67, 64), (52, 42, 42), (24, 18, 20),      # skin that never saw a sun
                  (146, 146, 158), (176, 142, 134), (134, 96, 92), (98, 52, 50),                                                                                  # veins, raw places, scratches
                  (92, 86, 80), (74, 69, 65), (58, 54, 52), (43, 40, 40), (30, 28, 29), (148, 130, 100), (108, 94, 72),                                               # cloth, cord
                  (96, 86, 74), (72, 63, 55), (52, 45, 40), (36, 31, 29),                                                                                         # hair
                  (150, 126, 128), (122, 98, 102), (94, 72, 77), (68, 50, 55), (216, 210, 196), (10, 9, 11)], 912)                                                  # tentacles, eyes

    def skin(p, n, f):
        c = flat(p, (208, 198, 184))
        c = patches(p, c, (226, 219, 206), 2.6, 2, .54)
        c = patches(p, c, (187, 174, 161), 2.2, 0, .55)
        c = on(c, (146, 146, 158), (thread(p * (1, .6, 1), 3.2, .022, 1) > .2) & (rough(p, 4, 3) > .5), .75)
        c = patches(p, c, (136, 122, 113), 2.1, 3, .64, .7)
        return on(c, (98, 52, 50), (thread(p * (1, .3, 1), 2.2, .02, 3) > .3) & (noise(p, 3, 0) > .7), .7)

    def grimy(below):
        def paint(p, n, f):
            c = skin(p, n, f)
            return on(c, (108, 94, 88), p[..., 1] + 3 * rough(p, 1.4, 1) < below, .6)
        paint.pal = list(range(9)) + [9, 10]
        return paint

    def rib(p, n, f):
        return on(skin(p, n, f), (163, 149, 138), f["y"] > .3, .6)

    def core(p, n, f):
        c = skin(p, n, f) * .8
        d = np.abs(p[..., 0] - .25 * np.sign(np.sin(p[..., 1] * 2)))
        if f["face"] == "front":                                                 # an old seam down his belly, long shut
            y = p[..., 1]
            c = on(c, (226, 219, 206), (d < .75) & (y < 30.5) & (y > 25), .8)
            c = on(c, (134, 96, 92), (np.abs(p[..., 0] - .25) < .27) & (y < 30.5) & (y > 25))
            c = on(c, (134, 96, 92), (np.abs(p[..., 0] - .25) < .8) & (np.floor(y * 2) % 3 == 0) & (y < 30.5) & (y > 25))
        return c

    def cloth(p, n, f):
        c = flat(p, (58, 54, 52))
        c = patches(p, c, (74, 69, 65), 2.4, 1, .53)
        c = patches(p * (1, .5, 1), c, (43, 40, 40), 2.4, 3, .55)
        c = on(c, (92, 86, 80), (np.abs(p[..., 1] - 12.6) < 1.6) & (n[..., 2] < -.5) & (rough(p, 1.2, 2) > .47))        # gone thin at the knees
        return on(c, (108, 94, 72), p[..., 1] + 3 * rough(p, 1.4, 0) < 9.5, .45)

    def waist(p, n, f):
        c = cloth(p, n, f)
        k = np.floor((p[..., 0] + p[..., 2]) * 2)
        cord = (p[..., 1] > 24.2) & (p[..., 1] < 24.9)
        return on(on(c, (148, 130, 100), cord), (108, 94, 72), cord & (k % 3 == 0))

    def hair(p, n, f):
        k = np.floor(f["local"][..., 0] * 2) * 3.7 + np.floor(f["local"][..., 2] * 2) * 6.1 + f["half"][1] * 17 + f["half"][0] * 5
        u = np.abs(np.sin(k * 12.9898 + 1.3) * 43758.5453) % 1
        s = np.abs(np.sin(k * 3.3 + np.floor(p[..., 1] / 1.5 + u * 4) * 5.1) * 7331.7) % 1
        t = .6 * u + .4 * s
        c = flat(p, (52, 45, 40))
        c = on(c, (36, 31, 29), t < .36)
        c = on(c, (72, 63, 55), t > .58)
        return on(c, (96, 86, 74), t > .82)

    def face(p, n, f):
        q = p - C
        x, y = q[..., 0], q[..., 1]
        a = np.abs(x)
        c = skin(p, n, f)
        if f["face"] == "front":
            c = on(c, (163, 149, 138), (np.abs(a - 1.1) < 1.3) & (np.abs(y) < 1.1), .9)               # he hasn't slept
            c = on(c, (108, 94, 88), (np.abs(a - 1.1) < 1.05) & (np.abs(y) < .8))
            c = on(c, (80, 67, 64), (np.abs(a - 1.1) < 1.05) & (y > .55) & (y < 1.1), .9)
            c = on(c, (187, 174, 161), (np.abs(a - 1.1) < 1) & (y < -1) & (y > -1.6))
        return c

    def chin(p, n, f):
        q = p - C
        x, y = q[..., 0], q[..., 1]
        c = skin(p, n, f)
        if f["face"] == "front":
            c = on(c, (187, 174, 161), (y < -1.8) & (np.abs(x) < 1.6))
            c = on(c, (80, 67, 64), (f["i"] == int(f["h"] * .5)) & (np.abs(x) < 1.1), .8)                       # a mouth like a line
            c = patches(p, c, (136, 122, 113), .9, 2, .6, .6)
        else:
            c = on(c, (163, 149, 138), y > -2.4, .7)                                                   # hollow cheeks
        return c

    def eye(p, n, f):
        c = flat(p, (216, 210, 196))
        if f["face"] == "front":
            c = on(c, (187, 174, 161), f["i"] == 0)
            c = on(c, (10, 9, 11), f["j"] == f["w"] // 2)
        return c

    def worm(k):
        t = k / LINKS

        def paint(p, n, f):
            z = np.floor(p[..., 2] * 2)
            c = flat(p, (150, 126, 128) if t < .4 else (122, 98, 102))
            c = patches(p, c, (187, 174, 161), 2.2, 1, .53 + .12 * t)
            c = patches(p, c, (122, 98, 102) if t < .5 else (94, 72, 77), 1.9, 3, .53)
            c = on(c, (94, 72, 77), z % 4 == 0)                                                          # ringed like a worm
            c = on(c, (68, 50, 55), (z % 4 == 0) & (rough(p, 1.2, 2) > .55))
            c = on(c, (208, 198, 184), (n[..., 1] < -.5) & (z % 4 != 0), .55)                              # paler underneath
            return c * (1 - .22 * max(0, t - .6))
        paint.pal = list(range(9)) + list(range(24, 28))
        return paint

    dry = list(range(24)) + [28, 29]                                            # (only the tentacles have the tentacles' colours)
    for k in (skin, rib, core, cloth, waist, hair, face, chin, eye):
        k.pal = dry

    # ---- the trunk
    m.box("pelvis", (-3.25, 21.25, -1.75), (3.25, 25, 2.75), waist)
    m.box("pelvis", (-2.75, 24.5, -1.25), (2.75, 25.75, 2.25), skin)
    m.box("spine", (-2, 25.25, -1), (2, 30.75, 2), core)
    m.box("chest", (-2.75, 29.75, -1.25), (2.75, 36.5, 2), core)
    for s in (-1, 1):
        for i in range(6):                                                                               # ribs, shorter in front as they go down
            y = 35.6 - i * 1.15
            m.box("chest", (s * (.75 + .3 * max(0, i - 2)), y - .75, -1.95), (s * (3.35 - .1 * max(0, i - 3)), y, -1.0), rib)
            m.box("chest", (s * 2.5, y - .5, -1.6), (s * (3.5 - .1 * max(0, i - 3)), y + .25, 2.0), rib)
        m.box("chest", (s * .4, 36.2, -1.9), (s * 4.4, 36.95, -1.2), skin, turn(z=s * .1))                 # collarbones
        m.box("chest", (s * 3.0, 32.5, 1.75), (s * 4.0, 36, 2.6), skin, turn(z=s * -.18))                    # shoulder blades
        m.box("chest", (s * .75, 36.6, -.7), (s * 4.1, 38, 1.5), skin, turn(z=s * -.3))                       # sloping shoulders
        m.box("pelvis", (s * 2.0, 24.6, -1.6), (s * 3.0, 25.6, -.4), skin, turn(z=s * .4))                  # hip bones
        c = root["r" if s < 0 else "l"]
        m.box("chest", c + (-1.5, -1.5, -.9), c + (1.5, 1.5, -.2), lambda p, n, f: patches(p, flat(p, (134, 96, 92)), (98, 52, 50), 1, 1, .5))
        for a, b in (((-2, 1.2, -1), (2, 2, .2)), ((-2, -2, -1), (2, -1.2, .2)), ((-2, -1.4, -1), (-1.2, 1.4, .35)), ((1.2, -1.4, -1), (2, 1.4, .35))):       # raw round where they come out
            m.box("chest", c + V(a) * (.92, 1, 1), c + V(b) * (.92, 1, 1), lambda p, n, f: patches(p, flat(p, (176, 142, 134)), (150, 126, 128), 1.2, 2, .5))
    m.box("chest", (-.5, 30.75, -2.1), (.5, 36.5, -1), skin)
    m.box("chest", (-4.75, 35.5, -.9), (4.75, 37.25, 1.6), skin)
    for i in range(9):                                                                                   # and down his back
        m.box("chest" if i < 5 else "spine", (-.5, 36.6 - i * 1.3, 1.7), (.5, 37.4 - i * 1.3, 2.6 if i < 6 else 2.4), skin)
    m.limb("neck", (0, 41.2, -1.5), (0, 37, .4), 2.5, 2.25, skin, 0, .3)
    for s in (-1, 1):
        m.limb("neck", (s * 1.2, 41, -2.2), (s * .5, 36.9, -1.4), .5, .5, skin)
    # ---- his head
    m.box("head", C + (-2.5, -1, -1.9), C + (2.5, 3.4, 3.4), face)
    m.box("head", C + (-1.75, -3.9, -1.95), C + (1.75, -.8, 1.4), chin)
    m.box("head", C + (-1, -4.1, -2.2), C + (1, -3.2, -1.4), skin)
    m.box("head", C + (-2.25, -1.4, -2.15), C + (-1.25, -.7, -.6), skin)                                      # cheekbones
    m.box("head", C + (1.25, -1.4, -2.15), C + (2.25, -.7, -.6), skin)
    m.box("head", C + (-.4, -.9, -2.6), C + (.4, .9, -1.7), skin)                                             # his nose
    m.box("head", C + (-.5, -1.5, -3.1), C + (.5, -.5, -1.7), skin)
    for s, nm in SIDES:
        m.box("head", C + (s * 2.3, -1, .1), C + (s * 2.95, .75, 1.1), skin)
        m.box("eye_" + nm, C + (s * 1.1 - .75, -.5, -2.05), C + (s * 1.1 + .75, .5, -1.2), eye)
    # ---- wet hair, never cut or combed
    m.box("head", C + (-2.8, 2.2, -2.0), C + (2.8, 4.25, 3.75), hair)
    m.box("head", C + (-2.1, 4.0, -1.2), C + (2.1, 4.7, 3), hair)
    m.box("head", C + (-2.8, -.4, 1.2), C + (2.8, 3, 3.8), hair)
    for x, w, y, z, t in ((-2.45, .75, -.4, -2.3, .06), (-1.75, .5, 1.1, -2.45, -.1), (-1.15, .5, .7, -2.4, .12), (-.45, .75, 1.5, -2.55, -.05), (.3, .5, .2, -2.5, .1), (.95, .75, 1.3, -2.4, -.12), (1.7, .5, .8, -2.5, .05), (2.4, .75, -.9, -2.3, -.08)):
        m.box("head", C + (x - w / 2, y, z), C + (x + w / 2, 3.6, z + .75), hair, turn(z=t))
    for s in (-1, 1):
        for z, y in ((-1.2, .4 if s < 0 else -.6), (-.3, 1.0), (1.6, -.9), (2.5, -.4), (3.3, -1.0)):
            m.box("head", C + (s * 2.6, y, z - .4), C + (s * 3.1, 3.4, z + .4), hair, turn(x=.06 * s, z=-.05 * s))
    for x, y in ((-2.1, -1.2), (-1.0, -.8), (.1, -1.6), (1.2, -.9), (2.2, -1.3)):
        m.box("head", C + (x - .4, y, 3.3), C + (x + .4, 3.0, 4.05), hair, turn(z=.05 * x))
    for x, z, a, b in ((-1.4, .4, .5, .35), (.6, -.7, -.45, -.3), (1.5, 1.9, .3, -.55), (-.4, 2.4, -.5, .4)):
        m.box("head", C + (x - .25, 3.9, z - .5), C + (x + .25, 5.4, z + .5), hair, turn(a, 0, b))
    # ---- the arm he has, and the stub
    a, e, w, k = (m.at[x] for x in ("arm_r", "fore_r", "hand_r", "fing_r"))
    m.box("arm_r", a + (-1, -1.2, -1.1), a + (1.1, 1.1, 1.1), skin, turn(z=-.14))
    m.limb("arm_r", a, e, 1.75, 1.75, skin, 0, .2)
    m.box("arm_r", e + (-.75, -.7, -.6), e + (.75, .8, 1.1), skin)
    m.limb("fore_r", e, w, 1.5, 1.6, grimy(21.5), .3, .3)
    m.box("hand_r", (w[0] - .5, k[1] - .1, w[2] - 1.5), (w[0] + .5, w[1] + .2, w[2] + 1), grimy(30))
    for dz, ln in ((-1.35, 3.0), (-.6, 3.7), (.15, 3.5), (.9, 2.7)):
        j = k + (.05, .1, dz + .15)
        t = j + (.2, -ln * .52, -.1)
        m.limb("fing_r", j, t, .6, .6, grimy(30), .3, .1)
        m.limb("fing_r", t, j + (.75, -ln, -.1), .5, .5, lambda p, n, f: on(grimy(30)(p, n, f), (80, 67, 64), f["y"] > .4), .1)
    t = w + (.1, -1, -1.4)
    m.limb("hand_r", t, t + (.3, -1.6, -.9), .6, .6, grimy(30), .4)
    a = m.at["stub"]
    end = a + (.8, -4.4, .1)
    m.box("stub", a + (-1.1, -1.2, -1.1), a + (1, 1.1, 1.1), skin, turn(z=.14))
    m.limb("stub", a, end, 2, 2, skin, 0, 0)
    m.limb("stub", end, end + (.1, -.7, 0), 1.4, 1.4, lambda p, n, f: on(patches(p, flat(p, (176, 142, 134)), (208, 198, 184), 1, 1, .5), (134, 96, 92), (f["face"] == "bottom") * (np.abs(f["x"]) < .5) * (np.abs(f["y"]) < .5)))
    # ---- trousers too big for him, gone to rags at the shins, and his feet
    for s, nm in SIDES:
        h, k, t = (m.at[x + nm] for x in ("thigh_", "shin_", "foot_"))
        m.limb("thigh_" + nm, h, k, 3.1, 3.5, cloth, .3, .4)
        low = k * .52 + t * .48
        m.limb("shin_" + nm, k, low, 2.9, 3.1, cloth, .4, 0)
        ax = unit(low - k)
        for x, z, ln in ((-1.1, -1.3, 1.6), (0, -1.3, .8), (1.1, -1.3, 2.2), (-1.2, 0, 1.2), (1.2, .1, .7), (-1, 1.3, 2.4), (.1, 1.3, 1.1), (1, 1.3, 1.7)):
            q = low + (x * s, 0, z)
            m.limb("shin_" + nm, q, q + ax * ln, .9, .5, cloth, .3)
        m.limb("shin_" + nm, k, t, 1.5, 1.75, grimy(5.5), 0, .3)
        m.box("foot_" + nm, (t[0] - 1, .5, t[2] - 1.0), (t[0] + 1, 2.4, t[2] + 1.5), grimy(5.5))
        m.box("foot_" + nm, (t[0] - 1.1, .05, t[2] - 3.5), (t[0] + 1.1, 1.3, t[2] + 1.1), grimy(4.5))
        for i in range(4):
            x = t[0] - s * (.8 - i * .53)
            m.box("foot_" + nm, (x - .22 - .08 * (i == 0), .05, t[2] - (4.5, 4.4, 4.2, 3.9)[i]), (x + .22 + .08 * (i == 0), .75, t[2] - 3.2), grimy(4.5))
    # ---- two tentacles, made straight out behind him
    for s, nm in SIDES:
        c = root[nm]
        for k in range(LINKS):
            w = 3.0 * (1 - k / LINKS) ** .75 + .75
            z = k * LINK
            b = f"tent_{nm}{k}"
            m.box(b, c + (-w / 2, -w * .45, z - (.8 if k == 0 else .2)), c + (w / 2, w * .45, z + LINK + .2), worm(k))
            m.box(b, c + (-w / 2 - .25, -w * .45 - .25, z - .8), c + (w / 2 + .25, w * .45 + .25, z + .8), worm(k))                 # a thicker ring over each joint
            if k < 9:
                m.box(b, c + (-w / 2 - .2, -w * .45 - .2, z + 2.7), c + (w / 2 + .2, w * .45 + .2, z + 3.8), worm(k))
        for i in range(3):                                                                                                     # the rag at its end
            g = i * 2.1 + s
            q = c + (np.cos(g) * .3, np.sin(g) * .3, LINKS * LINK - .4)
            m.limb(f"tent_{nm}{LINKS - 1}", q, q + (np.cos(g) * .9, np.sin(g) * .9, 3 + i), .5, .5, worm(LINKS), 0, 0, fwd=(0, 1, 0))
    m.build().write("oosna", ("oosna_real", lambda f: f["px"]))
    return m


# ================================================================== the slime's two shapes


SLIME = [(236, 234, 224), (216, 213, 202), (196, 192, 181), (175, 171, 161), (153, 149, 142), (130, 126, 122), (106, 102, 100), (82, 77, 78), (56, 51, 54),
         (150, 156, 168), (122, 128, 144), (160, 140, 112), (130, 108, 82), (100, 80, 60), (72, 57, 45), (104, 82, 94), (78, 58, 70)]


def slime(p, mud=0., veins=1.):
    c = flat(p, (196, 192, 181))
    c = patches(p, c, (216, 213, 202), 3.6, 0, .56)
    c = patches(p, c, (236, 234, 224), 2.6, 0, .76)
    c = patches(p, c, (175, 171, 161), 3.2, 1, .64)
    c = patches(p, c, (150, 156, 168), 4.4, 2, .74, .7)
    c = patches(p, c, (160, 140, 112), 4.4, 4, .76, .6)
    c = on(c, (104, 82, 94), thread(p, 5.4, .017 * veins, 1) > .2, .7)
    k = .8 * noise(p, 2.4, 2) + .2 * noise(p, 1, 3)
    mud = np.zeros(p.shape[:-1]) + mud
    c = on(c, (130, 108, 82), k < .95 * mud, .75)
    return on(c, (100, 80, 60), k < .95 * mud - .3, .8)


def wet(p, n, f):
    """Half-clear slime, lying over the rest: thick at its edges, with a few bright pixels."""
    edge = (np.maximum(np.abs(f["x"]) * (f["w"] > 2), np.abs(f["y"]) * (f["h"] > 2)) > 1 - 1.6 / max(f["w"], f["h"]))
    c = flat(p, (206, 210, 204))
    k = rough(p, 2.2, 1)
    c = on(c, (232, 234, 228), k > .56)
    a = np.where(k > .56, 120, 78) + 46 * edge
    shine = (f["i"] == 1) & (f["j"] >= 1) & (f["j"] < 1 + max(1, f["w"] // 4)) & (n[..., 1] > -.5)
    c = on(c, (250, 251, 248), shine)
    return np.concatenate([c, np.where(shine, 200, a)[..., None]], -1)


def lifeform():
    B = [("pelvis", None, (0, 31, 1)), ("spine", "pelvis", (0, 35, 1.2)), ("chest", "spine", (0, 43, 0)), ("neck", "chest", (.3, 54.5, -6)), ("head", "neck", (.8, 56.5, -11))]
    A, L = {}, {}
    for s, nm in SIDES:
        long = 1.06 if s > 0 else 1                                              # the left arm is the longer one
        sh = V([5.6 * s, 52.5 - (1.2 if s > 0 else 0), -3.6])
        el = sh + V([7.4 * s, -13.2, .8]) * long
        wr = el + V([6.6 * s, -13.4, -1.8]) * long
        A[nm] = s, sh, el, wr
        B += [("arm_" + nm, "chest", tuple(sh)), ("fore_" + nm, "arm_" + nm, tuple(el)), ("hand_" + nm, "fore_" + nm, tuple(wr))]
    for nm, hip, knee, ank in (("r", (-3.4, 30, .4), (-6.6, 16.2, -3.4), (-6.2, 2.4, .6)), ("l", (3.4, 30, .4), (6.6, 16.4, -3.4), (6.2, 2.4, .6)), ("b", (-1, 29.6, 3.6), (-2.6, 17.6, 9.6), (-1.6, 2.2, 14.2))):
        L[nm] = V(hip, float), V(knee, float), V(ank, float)
        B += [("thigh_" + nm, "pelvis", hip), ("shin_" + nm, "thigh_" + nm, knee), ("foot_" + nm, "shin_" + nm, ank)]
    m = Model(B, SLIME, 77)
    skin = lambda p, n, f: slime(p, np.clip((9 - p[..., 1]) / 9, 0, 1) * .8)
    dim = lambda p, n, f: slime(p) * .86
    hand = lambda p, n, f: slime(p, .5)
    drip = lambda p, n, f: on(slime(p), (216, 213, 202), f["y"] > .5, .6)
    tilt, hips = turn(-.33), V([0, 43, 0])

    # ---- the trunk: a narrow waist, a slack belly, a cage of ribs, a hump
    m.box("pelvis", (-4.25, 27.5, -1.75), (4.25, 33, 3.75), skin)                  # smooth and shut between the legs
    m.box("pelvis", (-3.25, 31.5, -3), (3.5, 35.5, 2.75), skin)
    m.box("spine", (-3, 34.5, -1.5), (3, 42.5, 3.25), dim)
    m.box("chest", (-4, 41.5, -3), (4, 52, 3), dim, tilt, about=hips)
    for s in (-1, 1):
        for i in range(5):
            y = 42.5 + i * 1.75
            m.box("chest", (s * .75, y, -3.75), (s * 4.4, y + 1, -2), skin, tilt, about=hips)
            m.box("chest", (s * 3.5, y + .25, -3.4), (s * 4.75, y + 1.25, 2.6), skin, tilt, about=hips)
    m.box("chest", (-6, 50.5, -3), (6, 55, 2.5), skin, tilt, about=hips)                     # across the shoulders
    m.box("chest", (-3, 52, -6), (3.25, 56, -1), skin, turn(-.5))                # the hump, into the neck
    for i in range(11):                                                              # the knobs of its spine
        y = 32 + i * 2.2
        bone = "pelvis" if i < 1 else "spine" if i < 5 else "chest"
        if i < 5:
            m.box(bone, (-.75, y - .6, 2.75), (.75, y + .6, 4.4), skin)
        else:
            m.box(bone, (-.75, y - .6, 2.5), (.75, y + .6, 4.1), skin, tilt, about=hips)
    # ---- the neck, sagging out forward, and the head hanging off the end of it: long, and no face on it
    m.limb("neck", (.3, 54.2, -4.5), (.8, 56.8, -11.5), 4, 4, dim, 0, 0, fwd=(0, 1, 0))
    for s in (-1, 1):
        m.limb("neck", (1.7 * s, 52.8, -5.2), (1.2 * s + .6, 54.4, -11), 1, 1, skin, 0, 0, fwd=(0, 1, 0))
    m.box("head", (-2.75, 53.5, -17.5), (4.25, 60.75, -10), skin)
    m.box("head", (-2, 60.25, -16.5), (3.5, 61.4, -11), skin)
    m.box("head", (-1.5, 54.5, -11), (5, 60, -8), skin)                               # swollen to one side at the back
    m.box("head", (-2.0, 48.5, -17.9), (3.75, 54, -12.75), skin)
    m.box("head", (-2.4, 54, -18.2), (3.9, 55, -17), skin)                              # a faint ridge where a brow would be
    m.box("head", (-1.6, 46.75, -17.25), (3.1, 49, -13.5), dim)                          # heavy underneath, where a jaw would be
    for x, z, w, d in ((-.8, -15.6, 1.25, 4.6), (1.4, -16.3, 1, 2.4), (2.4, -14.6, 1.25, 3.4)):
        m.box("head", (x - w / 2, 47 - d * .75, z - w / 2), (x + w / 2, 47.4, z + w / 2), drip)
        m.box("head", (x - w / 2 - .25, 47 - d - .5, z - w / 2 - .25), (x + w / 2 + .25, 47 - d * .75 + .1, z + w / 2 + .25), drip)
    # ---- the arms, and hands with four long fingers
    for nm, (s, sh, el, wr) in A.items():
        arm, fore, hd = "arm_" + nm, "fore_" + nm, "hand_" + nm
        up, dn = el - sh, wr - el
        m.limb(arm, sh, sh + up * .3, 4, 4, skin, 1.5)
        m.limb(arm, sh + up * .2, el, 2.75, 2.75, skin)
        m.limb(arm, el - up * .06, el + up * .06, 3.25, 3.25, dim)
        m.limb(fore, el, el + dn * .6, 2.75, 3, skin, .3)
        m.limb(fore, el + dn * .5, wr, 2, 2, skin, 0, .4)
        ax = unit(dn)
        out = unit(np.cross(ax, (0, 0, 1)))
        fwd = np.cross(out, ax)
        palm = wr + ax * 3.4
        m.limb(hd, wr, palm, 4.75, 1.75, hand, -.3, .3)
        for i, ln in enumerate((9.6, 11.8, 11, 8.6) if s > 0 else (8.8, 10.8, 9.8, 7.8)):
            k = i - 1.5
            base = palm + out * k * 1.4 - ax * .3
            mid = base + unit(ax + out * k * .26 + fwd * .1) * ln * .48
            tip = mid + unit(ax + out * k * .14 - fwd * (.32 + .1 * (i % 2))) * ln * .52
            m.limb(hd, base, mid, 1.1, 1.1, hand, .3, .2)
            m.limb(hd, mid - (mid - base) * .1, mid + (mid - base) * .1, 1.5, 1.5, hand)
            m.limb(hd, mid, tip, .9, .9, hand)
            m.limb(hd, tip, tip + unit(tip - mid) * 1.1, .5, .5, lambda p, n, f: slime(p, .9) * .7)
        th = wr + ax * 1.2 - out * 2
        m.limb(hd, th, th - out * 1.6 + ax * 2.2, 1.2, 1.2, hand, .5)
        m.limb(hd, th - out * 1.6 + ax * 2.2, th - out * 1.8 + ax * 4.6 - fwd, .9, .9, hand, .2)
        for q, ln in ((.35, 3.8), (.75, 2.8)):                                          # slime hanging from the forearm
            at = el + dn * q
            m.box(fore, at + (-.5, -ln - .8, -.5), at + (.5, 0, .5), drip)
        m.limb(arm, sh, sh + up * .32, 5.1, 5.1, wet, 2.1, .3, film=True)
        m.limb(fore, el + dn * .02, el + dn * .5, 3.9, 4.1, wet, 0, 0, film=True)
    # ---- three legs
    for nm, (hip, knee, ank) in L.items():
        thin = .78 if nm == "b" else 1
        d, e = knee - hip, ank - knee
        th, sn, ft = "thigh_" + nm, "shin_" + nm, "foot_" + nm
        m.limb(th, hip, hip + d * .6, 4.5 * thin, 4.75 * thin, skin, .8)
        m.limb(th, hip + d * .5, knee, 3 * thin, 3.25 * thin, skin)
        m.limb(th, knee - d * .09, knee + d * .09, 3.75 * thin, 3.75 * thin, dim)
        m.limb(sn, knee, knee + e * .5, 3 * thin, 3.5 * thin, skin, .3)
        m.limb(sn, knee + e * .4, ank, 2.1 * thin, 2.1 * thin, skin, 0, .5)
        f = V([0, 0, -1.]) if nm != "b" else unit(V([-.5, 0, -.86]))
        sd = V([-f[2], 0, f[0]])
        heel = ank * (1, 0, 1) + (0, 1.0, 0)
        m.limb(ft, heel + f * 3, heel - f * 2, 3.5 * thin, 2.0, skin, fwd=(0, 1, 0))
        for k in (-1.5, -.5, .5, 1.5) if nm != "b" else (-1, 0, 1):
            a = heel + f * 2.7 + sd * k * .85 + (0, -.25, 0)
            m.limb(ft, a + f * (3.7 - abs(k) * .7) + sd * k * .5, a, .95, 1.4, skin, fwd=(0, 1, 0))
        if nm != "b":
            m.limb(th, hip + d * .12, hip + d * .62, 5.6, 5.8, wet, film=True)
        m.limb(sn, knee + e * .02, knee + e * .42, 4.1 * thin, 4.6 * thin, wet, film=True)
    m.box("head", (-3.5, 52.75, -18.6), (5.0, 61.9, -9.25), wet, film=True)
    m.box("head", (-2.7, 47.75, -18.6), (4.4, 53, -12.1), wet, film=True)
    m.box("chest", (-6.75, 49.8, -3.75), (6.75, 55.75, 3.2), wet, tilt, True, about=hips)
    m.box("pelvis", (-4.9, 29, -3.6), (4.9, 34.5, 4.4), wet, film=True)
    m.build().write("lifeform", ("slime_walker", lambda f: None if f["film"] else f["px"]), ("slime_walker_film", lambda f: f["px"] if f["film"] else None))
    return m


def blob():
    m = Model([("blob", None, (0, 0, 0))], SLIME, 1911)
    r = m.r
    tops = []

    def add(c, h, paint, rot=None, film=False):
        c, h = np.asarray(c, float), np.asarray(h, float)
        if rot is None:                                                                # no two tops nearly level where they overlap: they'd flicker
            while any(abs(c[1] + h[1] - t) < .2 and abs(c[0] - x) < h[0] + w and abs(c[2] - z) < h[2] + e for x, z, w, e, t in tops):
                h = h + (0, .06, 0)
            tops.append((c[0], c[2], h[0], h[2], c[1] + h[1]))
        d = np.hypot(c[0], c[2])                                                       # one swell and one place in the beat for all of a box, so that it stays a box
        swell = np.clip(1 - d / 18, 0, 1) ** .8 * np.clip((c[1] + h[1] * .5) / 5, .15, 1)
        m.box("blob", c - h, c + h, paint, rot, film, (swell, d))

    def heap(p, n, f):
        d = np.hypot(p[..., 0], p[..., 2])
        return slime(p, np.clip((1.7 - p[..., 1]) / 1.7, 0, 1) * np.clip((d - 9) / 10, .1, 1) * .8, 1.7)

    def rootp(p, n, f):
        d = np.hypot(p[..., 0], p[..., 2])
        return slime(p, np.clip((d - 16) / 22, 0, 1) * .85)

    # ---- the heap: steps going up
    for c, h, _ in (((-5.6, 1.9, -4.5), (6, 2.1, 6), .06), ((5.4, 2.1, -4.8), (6, 2.3, 5.6), -.08), ((-5, 2.0, 5.2), (6.2, 2.2, 5.6), -.05), ((5.6, 1.8, 5), (6.2, 2, 6), .1),
                    ((-3.8, 3.6, 0), (5.8, 3.4, 7), .12), ((4.2, 3.8, .4), (5.6, 3.5, 6.6), -.1), ((-2, 5.4, -1.8), (5, 3.6, 4.8), -.14), ((3, 5.2, 1.4), (4.6, 3.6, 5), .16), ((.8, 6.6, -.4), (3.8, 3.8, 3.8), .3)):
        add(c, h, heap)
    for i in range(16):                                                                   # lumps round it and blisters on it
        a = i * 2.4 + .3
        d = r.uniform(9.5, 12.5) if i % 2 else r.uniform(3, 9)
        s = r.uniform(1.5, 2.8)
        y = r.uniform(1.2, 3.6) if i % 2 else 9.2 * np.sqrt(max(.1, 1 - (d / 14) ** 2)) - .4
        add((np.cos(a) * d, y, np.sin(a) * d), (s, s * .85, s), heap)
    for i in range(15):                                                                    # a skirt of slime over the mud
        a = i * 2 * np.pi / 15 + r.uniform(-.2, .2)
        d, s = r.uniform(13, 16.5), r.uniform(2.6, 4.2)
        add((np.cos(a) * d, .35, np.sin(a) * d), (s, .4 + .03 * (i % 5), s * .9), heap)

    def piece(a, b, w):
        a, b = np.asarray(a, float), np.asarray(b, float)
        c, ln = (a + b) / 2, np.linalg.norm(b - a)
        k = unit(b - a)
        side = unit(np.cross((0, 1, 0), k))
        R = np.stack([side, np.cross(k, side), k], 1)
        add(c, (w, w * .85, ln / 2 + w * .35), rootp, R)
    for i in range(10):                                                                     # roots, wandering out over the floor and forking
        a = i * 2 * np.pi / 10 + r.uniform(-.22, .22)
        at, rad, ang = V([np.cos(a) * 10, 2.6, np.sin(a) * 10]), r.uniform(1.7, 2.2), a
        for k in range(r.integers(5, 7)):
            ang += r.normal(0, .36) + (a - ang) * .25
            st = r.uniform(3.4, 4.6)
            rad = max(.55, rad * .8)
            to = V([at[0] + np.cos(ang) * st, max(rad * .8, at[1] * .5), at[2] + np.sin(ang) * st])
            piece(at, to, rad)
            at = to
            if k in (1, 3):
                g, q, rd = ang + r.choice((-1, 1)) * r.uniform(.7, 1), at, rad
                for _ in range(r.integers(1, 4)):
                    rd = max(.45, rd * .74)
                    t2 = V([q[0] + np.cos(g) * 3, rd * .8, q[2] + np.sin(g) * 3])
                    piece(q, t2, rd)
                    q, g = t2, g + r.normal(0, .4)
    for i in range(6):                                                                       # strands, from high on it down to the floor
        a = i * 2 * np.pi / 6 + .35 + r.uniform(-.2, .2)
        d0, d1, y0 = r.uniform(9, 10.5), r.uniform(19, 23), r.uniform(5, 6.5)
        p0, p1, p2 = (V([np.cos(a) * d, y, np.sin(a) * d]) for d, y in ((d0, y0), (d0 + (d1 - d0) * .55, y0 * .42), (d1, .3)))
        piece(p0, p1, .5); piece(p1, p2, .4)
        add((p2[0], .3, p2[2]), (1.1, .35, 1.1), rootp)
    for c, h in (((-4, 3.7, -.2), (6.7, 4.1, 7.8)), ((4.4, 3.9, .5), (6.4, 4.2, 7.4)), ((.7, 6.8, -.5), (4.8, 4.5, 4.8))):
        add(c, h, wet, None, True)
    m.build()

    def glow(f):                                                                            # veins that show in the dark, from the middle out (drawn by how clear it is)
        if f["film"]:
            return None
        h, w = f["px"].shape[:2]
        x, y = np.meshgrid((np.arange(w) + .5) / w, (np.arange(h) + .5) / h)
        q = f["q"]
        p = q[0] + x[..., None] * (q[1] - q[0]) + y[..., None] * (q[3] - q[0])
        d = np.hypot(p[..., 0], p[..., 2])
        a = np.where((thread(p, 5.4, .029, 1) > .2) & (p[..., 1] > .8), np.clip((15 - d) / 9, 0, 1) * 60, 0)
        return np.concatenate([flat(p, (168, 146, 158)), np.where(a > 4, np.round(a / 12) * 12, 0)[..., None]], -1)
    m.write("blob", ("slime_blob", lambda f: None if f["film"] else f["px"]), ("slime_blob_film", lambda f: f["px"] if f["film"] else None), ("slime_blob_glow", glow))
    return m


if __name__ == "__main__":
    for k in sys.argv[1:] or ("oosna", "lifeform", "blob"):
        globals()[k]()
