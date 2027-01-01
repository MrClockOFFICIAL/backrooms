#!/usr/bin/env python3
"""Oosna as one smooth body instead of boxes (his design is unchanged: tools/make_oosna.py has the old one). Uses the shapes and file format of tools/make_lifeform.py.

Three blocks tall, thin and slouched: a pale, blank face with narrow eyes that look at you, wet strands of hair, ribs, a long arm with long fingers and a stub where
the other was, worn trousers gone at the shins, a closed slit down his belly, and two long tentacles out of his back, made straight and bent in the game.

Writes assets/backrooms/meshes/oosna.bin and textures/entity/oosna_real.png.

    PYTHONPATH=tools python3 tools/make_oosna_real.py [picture.png]
"""
import sys

import numpy as np
from PIL import Image

import make_lifeform as L
from make_lifeform import cone, mixc, noise, rough, shade, smin, texels, thread
from make_momo_real import chain, ease, egg, shaped, smax, view

T = 4
C = np.array([0, 43.2, -2.4])                               # the middle of his head, level with his eyes
R = np.random.default_rng(912)
LINKS, LINK = 14, 6.4                                      # each tentacle: 14 bones, 6.4 apart (5.6 blocks)
BONES = [("pelvis", None, (0, 23.6, .5)), ("spine", "pelvis", (0, 26.6, .7)), ("chest", "spine", (0, 31, .4)), ("neck", "chest", (0, 38, -.1)), ("head", "neck", (0, 40.6, -1.6)),
         ("eye_r", "head", tuple(C + (-1.08, 0, -1.72))), ("eye_l", "head", tuple(C + (1.08, 0, -1.72))),
         ("arm_r", "chest", (-4.9, 36.4, .3)), ("fore_r", "arm_r", (-6.2, 27.6, .7)), ("hand_r", "fore_r", (-6.7, 18.8, -.5)), ("fing_r", "hand_r", (-6.8, 16.0, -.9)),
         ("stub", "chest", (4.9, 36.4, .3))]
for s, nm in ((-1, "r"), (1, "l")):
    BONES += [("thigh_" + nm, "pelvis", (s * 2.0, 22.4, .4)), ("shin_" + nm, "thigh_" + nm, (s * 2.3, 12.4, -.2)), ("foot_" + nm, "shin_" + nm, (s * 2.4, 1.9, .9))]
ROOTS = {}
for s, nm in ((-1, "r"), (1, "l")):
    ROOTS[nm] = np.array([s * 2.1, 34.4, 2.7])
    for k in range(LINKS):
        BONES.append((f"tent_{nm}{k}", "chest" if k == 0 else f"tent_{nm}{k - 1}", tuple(ROOTS[nm] + (0, 0, k * LINK))))
NAMES = [b[0] for b in BONES]
AT = {b[0]: np.array(b[2], float) for b in BONES}
PARTS = []


def bones(n, **w):
    b, v = np.zeros((n, 3), int), np.zeros((n, 3))
    for i, (k, x) in enumerate(w.items()):
        b[:, i], v[:, i] = NAMES.index(k), x
    return b, v / v.sum(1, keepdims=True)


def part(pos, nrm, quads, bw, paint):
    p, m = texels(pos, nrm, quads, T)
    PARTS.append((pos, nrm, quads, *bw, L.rgba(paint(p, m))))


def flesh(p, m, a):
    """Skin that hasn't seen a sun: ash pale, a little yellow, blue veins under it, grime where it folds."""
    c = np.zeros(p.shape) + np.array([205, 194, 180.])
    c = mixc(c, (184, 164, 156), np.clip((rough(p, 3.6, 0) - .45) * 3, 0, 1) * .6)
    c = mixc(c, (222, 216, 202), np.clip((rough(p, 2.4, 2) - .54) * 4, 0, 1) * .55)
    c = mixc(c, (128, 130, 146), thread(p * (1, .6, 1), 2.6, .035, 1) * np.clip(rough(p, 4, 3) * 2.6 - .7, 0, 1) * .5)
    c = mixc(c, (150, 108, 104), np.clip((noise(p, 1.4, 4) - .72) * 6, 0, 1) * .3)
    c = mixc(c, (92, 74, 64), np.clip((1 - a) * 1.5 - .15, 0, 1) * .7)
    c = mixc(c, (112, 96, 80), np.clip((rough(p * (1, .4, 1), 2.1, 3) - .56) * 5, 0, 1) * .5)                                   # smears of dirt
    c = mixc(c, (96, 44, 42), thread(p @ np.array([[.8, .5, 0], [-.5, .8, .2], [0, -.2, 1]]) * (1, .25, 1), 1.0, .022, 3) * np.clip((noise(p, 2.1, 0) - .68) * 9, 0, 1) * .7)       # old scratches
    return c


def lit(c, a, p):
    return c * (.36 + .64 * a[..., None]) + (R.random(p.shape[:-1])[..., None] - .5) * 5


# ------------------------------------------------------------------ his head (q is from C)

EYES = [np.array([-1.08, 0, -1.72]), np.array([1.08, 0, -1.72])]
ER = .74


def face(q):
    x = np.abs(q[..., 0])
    s = np.stack([x, q[..., 1], q[..., 2]], -1)                                                # (the same both sides)
    d = egg(s, (0, 1.35, .75), (2.6, 2.75, 3.2))
    d = smin(d, egg(s, (0, -1.35, -.42), (1.66, 2.5, 2.08)), 1.3)
    d = smin(d, cone(s, (1.2, -.72, -2.0), (2.12, -.3, -.5), .42, .36), .7)                   # cheekbones
    d = smin(d, cone(s, (.45, .95, -2.42), (1.75, .85, -1.75), .36, .34), .55)                 # his brow
    d = smin(d, cone(s, (1.6, -1.95, .1), (.45, -3.5, -1.72), .26, .36), 1.0)                    # the line of his jaw
    d = smin(d, cone(s, (0, -3.4, -1.98), (.28, -3.45, -1.92), .5, .45), .7)                     # chin
    d = smax(d, -egg(s, (2.15, -1.75, -1.75), (.72, 1.25, 1.0)), 1.1)                            # hollow cheeks
    d = smax(d, -egg(s, (1.12, .02, -2.75), (.82, .55, .75)), .5)                              # and eyes
    d = smin(d, chain(s, np.array([(0, .55, -2.45), (0, -.3, -2.88), (0, -1.02, -3.18)]), (.22, .23, .27)), .42)
    d = smin(d, cone(s, (.28, -1.12, -2.8), (.34, -1.16, -2.66), .22, .19), .25)
    d = smax(d, -egg(s, (.2, -1.36, -2.92), (.12, .13, .22)), .08)
    # a mouth like a line: two thin lips, shut
    d = smin(d, chain(s, np.array([(0, -2.12, -2.42), (.55, -2.12, -2.32), (1.12, -2.24, -1.98)]), (.11, .1, .05)), .2)
    d = smin(d, chain(s, np.array([(0, -2.47, -2.36), (.5, -2.45, -2.27), (1.05, -2.32, -1.96)]), (.14, .12, .05)), .2)
    d = smax(d, -chain(s, np.array([(0, -2.3, -2.58), (.55, -2.29, -2.46), (1.35, -2.36, -2.02)]), (.08, .08, .06)), .1)
    # ears
    e = smax(egg(s, (2.62, -.15, .55), (.3, 1.0, .68)), -egg(s, (2.95, -.05, .4), (.26, .6, .36)), .12)
    d = smin(d, e, .2)
    # the lids: a shell over each eye with a narrow gap, heavier above
    u = s - (1.08, 0, -1.72)
    r = np.linalg.norm(u, axis=-1)
    gap = np.maximum(np.abs(u[..., 1] + .06 + .1 * (u[..., 0] - .1)) - .27 * np.clip(1 - (u[..., 0] / .8) ** 2, 0, 1), u[..., 2])
    lid = smax(r - (ER + .13), -gap, .06)
    return smin(d, lid, .22)


def cap(q):
    return np.maximum(egg(q, (0, 1.55, .95), (2.85, 2.95, 3.4)), -(q[..., 1] - 1.7 + 1.45 * ease(q[..., 2], -1.4, 1.6) * 1.7 - .6 * ease(np.abs(q[..., 0]), 1.6, 2.7) * (q[..., 2] < 0)))


def paint_face(p, m):
    q = p - C
    a = shade(lambda x: face(x - C), p, m, .9)
    c = flesh(p, m, a)
    x, y = np.abs(q[..., 0]), q[..., 1]
    fr = ease(q[..., 2], -1.0, -1.8)
    ring = np.hypot((x - 1.1) / 1.15, (y + .12) / .85)
    c = mixc(c, (112, 84, 92), ease(ring, 1.25, .45) * fr * .72)                                # he hasn't slept
    c = mixc(c, (74, 52, 58), ease(ring, .75, .5) * fr * .6)
    lips = ease(np.hypot(x / 1.3, (y + 2.3) / .27), 1.05, .6) * fr
    c = mixc(c, (158, 132, 130), lips * .6)
    c = mixc(c, (44, 30, 32), ease(np.abs(y + 2.29 + .03 * x), .1, .045) * ease(x, 1.4, 1.2) * fr)
    c = mixc(c, (158, 120, 114), ease(np.linalg.norm(q - (0, -1.0, -3.2), axis=-1), .8, .2) * .4)
    c = mixc(c, (96, 78, 66), np.clip(rough(p, .32, 2) * 3 - 1.3, 0, 1) * ease(y, -1.7, -2.7) * fr * .3)     # stubble
    c = mixc(c, (62, 50, 44), thread(p * (.55, 1, 1), .7, .05, 0) * ease(np.abs(y - 1.02 - .1 * x), .3, .1) * fr * ease(x, .3, .55) * ease(x, 2.0, 1.7) * .9)          # thin brows
    return lit(c, a, p)


def paint_eye(e):
    def f(p, m):
        d = (p - C - e) / ER
        r = np.arccos(np.clip(-d[..., 2] / np.maximum(np.linalg.norm(d, axis=-1), 1e-6), -1, 1))
        c = np.zeros(p.shape) + np.array([206, 200, 184.])
        c = mixc(c, (150, 74, 66), thread(d + e, .5, .05, 1) * ease(r, .5, 1.0) * .7)
        c = mixc(c, (78, 80, 74), ease(r, .56, .5))
        c = mixc(c, (124, 124, 108), thread(d * 1.0, .16, .2, 2) * ease(r, .5, .4) * .5)
        c = mixc(c, (7, 6, 8), ease(r, .3, .25))
        c = mixc(c, (40, 34, 32), ease(np.abs(r - .54), .07, .02) * .8)
        c = c * (.5 + .5 * ease(d[..., 1], .42, .05))[..., None]                                # the lid's shadow
        return mixc(c, (250, 250, 248), ease(np.hypot(d[..., 0] + .16, d[..., 1] - .14), .09, .05) * (d[..., 2] < 0))
    return f


def hair_colour(p, t):
    c = np.zeros(p.shape) + np.array([74, 65, 58.])
    c = mixc(c, (112, 100, 88), np.clip((t - .55) * 4, 0, 1))
    return mixc(c, (36, 31, 29), np.clip((.45 - t) * 4, 0, 1))


def strands():
    P, N, Q, tone = [], [], [], []

    def string(pts, w0, w1, t):
        pts = np.asarray(pts, float)
        i0 = sum(map(len, P))
        for i, a in enumerate(pts):
            d = pts[min(i + 1, len(pts) - 1)] - pts[max(i - 1, 0)]
            d /= np.linalg.norm(d) + 1e-9
            out = a - (0, .8, .9)
            out -= d * (out @ d); out /= np.linalg.norm(out) + 1e-9
            sd = np.cross(d, out)
            f = i / (len(pts) - 1)
            w = w0 + (w1 - w0) * f
            dirs = np.stack([out * .55, -out * .35 + sd, -out * .35 - sd])
            P.append(a + dirs * w); N.append(dirs / np.linalg.norm(dirs, axis=1, keepdims=True))
            if i:
                for k in range(3):
                    j = (k + 1) % 3
                    Q.append([i0 + (i - 1) * 3 + k, i0 + (i - 1) * 3 + j, i0 + i * 3 + j, i0 + i * 3 + k]); tone.append(t)

    def over(phi, th, up):
        r = np.array([2.85, 2.95, 3.4]) + up
        return np.array([0, 1.55, .95]) + r * (np.sin(phi) * np.sin(th), np.cos(th), -np.cos(phi) * np.sin(th))

    clump = [(R.uniform(-np.pi, np.pi), R.uniform(-.75, .75), R.uniform(-.2, .3), max(0, R.normal(.1, .3)), R.random()) for _ in range(38)]
    for i in range(620):                                                    # wet clumps, each going its own way, from a crown at the back of his head
        phi, lean, cut, lift, t0 = clump[i % len(clump)]
        phi = phi + R.normal(0, .1)
        f = abs((phi + np.pi) % (2 * np.pi) - np.pi) / np.pi                # (0 his face, 1 the back of his head)
        end = (1.0 if f < .3 else 1.5 if f < .55 else 2.0) + cut + R.uniform(-.12, .12)
        a0, up = R.uniform(.05, .7), R.uniform(.0, .16)
        pts = []
        for k in np.linspace(0, 1, 8):
            t = a0 + (end - a0) * k
            pts.append(over(phi + lean * k * k + .05 * np.sin(i + 5 * k), t, up + lift * k ** 3))
        if f < .33 and t0 < .8:                                             # and some hangs in front of his face
            q0, d = np.array(pts[-1]), R.uniform(.35, 1.0) + .55 * (t0 < .3)
            for k in (1, 2, 3):
                e = q0 + np.array([lean * .5 * k, -d * k * .72, 0])
                e[2] = min(q0[2] - .07, float(-3.0 + .32 * e[0] ** 2 + .1 * max(0, e[1] - .8)) - .05 * k)
                pts.append(tuple(e))
        string(pts, R.uniform(.06, .15), .015, np.clip(t0 * .5 + R.random() * .5, 0, 1))
    P, N, Q, tone = np.concatenate(P), np.concatenate(N), np.array(Q), np.array(tone)
    part(P + C, N, Q[:, ::-1], bones(len(P), head=1), lambda p, m: hair_colour(p, np.clip(tone[:, None, None] * .6 + .4 * noise(p * (3, .5, 3), 1, 2), 0, 1)) * (.62 + .38 * np.clip(m[..., 1:2] + .6, 0, 1)))


def head():
    f = lambda p: face(p - C)
    pos, nrm, quads = shaped(f, C + (-3.2, -4.8, -4.2), C + (3.2, 4.5, 4.4), .19)
    keep = cap(pos[quads].mean(1) - C) > -.3
    part(pos, nrm, quads[keep], bones(len(pos), head=1), paint_face)
    for e, nm in zip(EYES, ("eye_r", "eye_l")):
        pos, nrm, quads = shaped(lambda p, e=e: np.linalg.norm(p - C - e, axis=-1) - ER, C + e - 1, C + e + 1, .17)
        part(pos, nrm, quads, bones(len(pos), **{nm: 1}), paint_eye(e))
    pos, nrm, quads = shaped(lambda p: cap(p - C), C + (-3.4, -2.6, -3.2), C + (3.4, 5, 5), .4)
    part(pos, nrm, quads, bones(len(pos), head=1), lambda p, m: hair_colour(p, .8 * noise(p * (2.4, .6, 2.4), 1, 1)) * (.55 + .4 * np.clip(m[..., 1:2] + .6, 0, 1)))
    strands()


# ------------------------------------------------------------------ the rest of him


def hand(b):
    w, k = AT["hand_r"], AT["fing_r"]
    for i, dz in enumerate((-1.05, -.38, .3, .92)):                          # his palm faces his leg
        root = k + (.12 * abs(i - 1.4), .15 - .12 * abs(i - 1.2), dz)
        ln = (3.0, 3.5, 3.3, 2.6)[i]
        b.path("hand_r", [(*(w + (0, -.4, dz * .5)), .5), (*root, .44)], .5)
        j1, j2, e = root + (.1, -ln * .42, dz * .06 - .14), root + (.32, -ln * .74, dz * .1 - .2), root + (.62, -ln, dz * .1 - .16)
        b.path("fing_r", [(*root, .43), (*j1, .37), (*j2, .33), (*e, .22)], .16, "f%d" % i)
    t = w + (.1, -1.0, -.9)
    b.path("hand_r", [(*t, .48), (*(t + (.25, -1.1, -.75)), .4), (*(t + (.45, -2.3, -1.0)), .24)], .3, "fthumb")


def seam(y):
    return .08 * np.sin(y * 1.6) + .03 * np.sin(y * 4.1)


def flesh_body():
    b = L.Body()
    b.bones = [(n, NAMES.index(p) if p else -1, at) for n, p, at in BONES if not n.startswith("tent") and not n.startswith("eye")]
    keep = [x[0] for x in b.bones]
    b.bones = [(n, keep.index(p) if p else -1, at) for n, p, at in BONES if n in keep]
    b.add("pelvis", (-1.6, 23.6, .5), (1.6, 23.6, .5), 1.9, 1.9, 1.6)
    b.add("spine", (0, 25.4, .8), (0, 28.6, .7), 1.62, 1.75, 1.8, (1.5, 1, .9))
    b.add("chest", (0, 31.2, .35), (0, 34.6, .3), 2.35, 2.75, 2, (1.42, 1, .92))
    b.add("chest", (-3.0, 36.2, .45), (3.0, 36.2, .45), 1.15, 1.15, 1.6)
    for s in (-1, 1):
        b.path("chest", [(s * .45, 36.4, -1.75, .3), (s * 2.2, 36.95, -1.35, .3), (s * 4.5, 37.2, -.1, .34)], .45)          # collarbones
        b.path("chest", [(s * .7, 39.6, .9, .7), (s * 2.6, 37.4, .9, .8), (s * 4.4, 36.9, .5, .7)], 1.3)                  # sloping shoulders
        b.path("chest", [(s * 1.5, 36.2, 2.4, .5), (s * 3.3, 35.6, 2.2, .45), (s * 2.3, 32.4, 2.7, .35)], .7)              # shoulder blades
        for i in range(7):                                                                                                # ribs, round from his back and down to the front
            y, w = 35.3 - i * 1.02, 3.72 - .05 * abs(i - 2) - .1 * max(0, i - 4)
            fx, fy = .75 + .28 * max(0, i - 3), 35.0 - i * .92 - .1 * i
            b.path("chest", [(s * 1.2, y + .7, 2.2, .18), (s * w * .93, y + .15, 1.5, .24), (s * w, y - .35, .3, .26), (s * w * .84, y - 1.05, -1.1, .24), (s * (fx + .9), fy - .95, -1.95, .2), (s * fx, fy - .55, -2.1, .1)], .62)
        b.path("pelvis", [(s * .9, 23.3, -1.6, .35), (s * 2.7, 25.3, -.7, .5), (s * 2.5, 25.5, 1.6, .4)], .7)               # hip bones
        b.path("neck", [(s * .4, 36.8, -1.6, .27), (s * .95, 39.0, -1.35, .26), (s * 1.35, 40.6, -1.2, .1)], .6)
        r = ROOTS["r" if s < 0 else "l"]
        b.add("chest", tuple(r + (s * .1, .3, -1.6)), tuple(r + (0, 0, -.35)), 1.9, 1.55, 1.5)                                     # where the tentacles go in
    b.path("chest", [(0, 36.3, -1.95, .35), (0, 32.2, -2.3, .3)], .6)
    b.path("neck", [(0, 36.6, .5, 1.55), (0, 38.8, -.3, 1.3), (0, 41.4, -1.5, 1.35)], 1.2)
    b.add("neck", (0, 39.0, -1.7), (0, 38.5, -1.6), .36, .3, .5)
    for i in range(13):                                                                                                   # and down his back
        y = 38 - i * 1.12
        b.add("chest" if i < 7 else "spine", (0, y, 2.0 + .75 * np.sin(min(1, i / 6) * 1.57) - .06 * max(0, i - 6)), (0, y - .1, 2.25 + .75 * np.sin(min(1, i / 6) * 1.57) - .08 * max(0, i - 6)), .4, .3, .5)
    a, f, w = AT["arm_r"], AT["fore_r"], AT["hand_r"]
    b.add("arm_r", tuple(a + (.2, .1, 0)), tuple(a + (-.3, -1.2, 0)), 1.3, 1.1, 1.2)
    b.path("arm_r", [(*a, 1.1), (*(a * .6 + f * .4), .98), (*(a * .15 + f * .85), .74), (*f, .82)], .9)
    b.add("arm_r", tuple(f + (0, .1, .65)), tuple(f + (0, -.3, .6)), .45, .4, .5)
    b.path("fore_r", [(*f, .82), (*(f * .75 + w * .25), .92), (*(f * .25 + w * .75), .62), (*w, .6)], .9)
    hand(b)
    a = AT["stub"]
    b.add("stub", tuple(a + (-.2, .1, 0)), tuple(a + (.3, -1.2, 0)), 1.3, 1.12, 1.2)
    b.path("stub", [(*a, 1.1), (a[0] + .65, a[1] - 3.4, .4, 1.05), (a[0] + .78, a[1] - 4.3, .4, .78)], .8)
    for i in range(5):                                                                                                     # its end, gathered and scarred
        g = i * 1.2566
        b.add("stub", (a[0] + .78 + .62 * np.cos(g), a[1] - 4.35, .4 + .62 * np.sin(g)), (a[0] + .8 + .16 * np.cos(g), a[1] - 5.0, .4 + .16 * np.sin(g)), .34, .2, .2, (1, 1, 1), "fend")
    for s, nm in ((-1, "r"), (1, "l")):
        h, k, f = (AT[x + nm] for x in ("thigh_", "shin_", "foot_"))
        b.path("thigh_" + nm, [(*h, 1.75), (*(h * .5 + k * .5), 1.45), (*k, 1.12)], 1.3)
        b.path("shin_" + nm, [(*k, 1.12), (*(k * .7 + f * .3 + (0, 0, .5)), 1.12), (*(k * .2 + f * .8), .7), (*f, .72)], .9)
        b.path("foot_" + nm, [(*(f + (0, -.75, .5)), .82), (*(f + (s * .1, -.55, -1.6)), .78), (*(f + (s * .25, -1.15, -3.4)), .6)], .8)
        for i in range(5):
            x = s * (-.72 + i * .4)
            z = -3.5 - (.35, .5, .4, .2, -.05)[i]
            b.path("foot_" + nm, [(f[0] + x + s * .25, .62, f[2] + z + .5, .4), (f[0] + x * 1.12 + s * .25, .42, f[2] + z - .55, .33 - .02 * i)], .14, "ft%s%d" % (nm, i))
        b.add("foot_" + nm, tuple(f + (-s * .55, .1, 0)), tuple(f + (s * .55, .0, .1)), .42, .42, .4)

    base = b.field

    def field(p):
        """With an old seam up his belly, long healed, and the holes his tentacles come out of."""
        d = base(p)
        for r in ROOTS.values():
            q = p - r
            near = np.all(np.abs(q) < 3.4, axis=-1)
            if near.any():
                u = q[near]
                g, h = np.arctan2(u[:, 1], u[:, 0]), np.hypot(u[:, 0], u[:, 1])
                e = d[near] - .16 * np.sin(g * 9 + h) * np.exp(-((h - 1.7) / .55) ** 2) * (u[:, 2] > -1.5)            # (puckered)
                d[near] = smax(e, -egg(u, (0, 0, .5), (1.25, 1.25, 2.6)), .35)
        q = p - (0, 28.2, -1.0)
        near = np.all(np.abs(q) < (1.4, 3.2, 2.6), axis=-1)
        if near.any():
            u, e = q[near], d[near]
            x = np.abs(u[:, 0] - seam(u[:, 1]))
            half = ease(np.abs(u[:, 1]), 2.7, 2.1)
            d[near] = e + half * (.13 * np.exp(-(x / .1) ** 2) - .05 * np.exp(-((x - .3) / .16) ** 2)) + half * .07 * np.exp(-(x / .45) ** 2) * (np.sin(u[:, 1] * 9) > .75)
        return d

    pos, nrm, quads = shaped(field, (-9, -.2, -5.4), (7.4, 42.2, 5.4), .3)
    pos[:, 1] = np.maximum(pos[:, 1], 0)
    mid = pos[quads].mean(1)
    leg = (mid[:, 1] < 22.6) & (np.abs(mid[:, 0]) < 4.6)
    hidden = (leg & (mid[:, 1] > 8.4)) | (face(mid - C) < -.35)                                  # (not what's in his trousers or his head)
    quads = quads[~hidden]
    bn, w = L.weigh(b, pos, .6)
    bn = np.array([NAMES.index(x[0]) for x in b.bones])[bn]

    def paint(p, m):
        a = shade(field, p, m, 1.2)
        c = flesh(p, m, a)
        x, y, z = p[..., 0], p[..., 1], p[..., 2]
        r = np.minimum(*(np.hypot(np.hypot(x - ROOTS[k][0], y - ROOTS[k][1]), .4 * np.maximum(0, z - ROOTS[k][2])) for k in "rl"))
        c = mixc(c, (150, 124, 118), ease(r, 3.0, 1.7) * (z > 1) * .6)                             # rubbed raw round the tentacles
        c = mixc(c, (20, 14, 16), ease(r, 1.35, .95) * (z > .2) * .97)
        belly = ease(np.abs(y - 28.2), 2.7, 2.2) * (z < 0)
        lx = np.abs(x - seam(y - 28.2))
        c = mixc(c, (222, 212, 200), ease(lx, .5, .15) * belly * .6)                                # the seam: old, white, stitched once
        c = mixc(c, (140, 116, 108), ease(lx, .1, .03) * belly * .7)
        c = mixc(c, (150, 126, 116), ease(lx, .5, .3) * belly * (np.sin((y - 28.2) * 9) > .8) * .7)
        e = np.hypot(x - AT["stub"][0] - .8, z - .4)
        end = (x > 4) & (y > 29) & (y < 33.4)
        c = mixc(c, (172, 148, 138), ease(y, 33.4, 31.9) * end * .6)
        c = mixc(c, (226, 214, 202), thread(p, 1.1, .06, 2) * ease(y, 33.0, 32.2) * end * .7)
        c = mixc(c, (104, 78, 72), ease(e, .3, .1) * ease(y, 32.0, 31.6) * end * .7)
        nail = (x < -5) & (y < 13.6) & (m[..., 2] < .5) & (m[..., 0] < -.2)
        c = mixc(c, (96, 84, 72), nail * .7)
        c = mixc(c, (104, 88, 74), ease(y, 17.5, 12.5) * (x < -5) * .45)                            # filthy fingers
        toe = (y < 1.0) & (z < -3.0) & (m[..., 1] > .35)
        c = mixc(c, (106, 94, 80), toe * .6)
        c = mixc(c, (78, 66, 56), ease(y + 1.4 * rough(p, 1.3, 1), 4.2, .6) * (np.abs(x) < 4.6) * .62)      # and feet
        return lit(c, a, p)

    part(pos, nrm, quads, (bn, w), paint)
    return b


def trousers(b):
    """Worn dark cloth, too big for him, held up by a cord, gone to rags at the shins."""
    c = L.Body()
    c.bones = b.bones
    c.add("pelvis", (-1.7, 23.2, .5), (1.7, 23.2, .5), 2.25, 2.25, 1.6)
    for s, nm in ((-1, "r"), (1, "l")):
        h, k, f = (AT[x + nm] for x in ("thigh_", "shin_", "foot_"))
        c.path("thigh_" + nm, [(*h, 2.0), (*(h * .5 + k * .5), 1.68), (*(k + (0, .2, 0)), 1.42)], 1.1, "l" + nm)
        c.path("shin_" + nm, [(*(k + (0, .2, 0)), 1.42), (*(k * .6 + f * .4 + (0, 0, .5)), 1.5), (*(k * .2 + f * .8 + (0, 0, .4)), 1.4)], 1.1, "l" + nm)

    def field(p):
        d = c.field(p)
        y = p[..., 1]
        fold = np.sin(y * 1.9 + 5 * noise(p, 3.2, 1) + 1.2 * p[..., 0]) * (.10 + .14 * np.exp(-((y - 12.4) / 2.4) ** 2) + .12 * np.exp(-((y - 21.5) / 2) ** 2))
        waist = ease(y, 19.5, 21.5) * (np.abs(p[..., 0]) < 4.5)                                # (his arm hangs beside it)
        d = np.where(waist > 0, smin(d, b.field(p) - .3 * waist + 6 * (1 - waist), .5), d)
        d = d - .75 * fold - .16 * (noise(p, 1.6, 0) - .5)
        ang = np.arctan2(p[..., 2] - .4, np.abs(p[..., 0]) - 2.3)
        hem = 5.6 + 2.6 * noise(np.stack([ang * 1.6 * np.ones_like(y), np.sign(p[..., 0]) * 5, 0 * y], -1), 1, 2) + 1.4 * noise(np.stack([ang * 5, np.sign(p[..., 0]) * 9, 0 * y], -1), 1, 3)
        d = np.maximum(d, hem - y)
        d = np.maximum(d, y - 24.9 - .2 * np.sin(p[..., 0] * .9 + 1))
        inner = c.field(p) + .42
        return np.maximum(d, -np.where((y < 9) | (y > 24.1), inner, 9))                                                   # (open at both ends)

    pos, nrm, quads = shaped(field, (-5.4, 4.6, -4), (5.4, 26, 5), .33)
    bn, w = L.weigh(c, pos, .8)
    bn = np.array([NAMES.index(x[0]) for x in c.bones])[bn]

    def paint(p, m):
        a = shade(field, p, m, 1.4)
        y = p[..., 1]
        t = np.zeros(p.shape) + np.array([66, 61, 58.])
        t = mixc(t, (92, 86, 80), np.clip((rough(p, 2.6, 1) - .5) * 4, 0, 1) * .6)
        t = mixc(t, (44, 40, 40), np.clip((rough(p * (1, .5, 1), 3.1, 3) - .52) * 5, 0, 1) * .7)
        knee = np.exp(-((y - 12.6) / 1.5) ** 2) * ease(p[..., 2], -.4, -1.4)
        t = mixc(t, (118, 108, 98), knee * .6 * np.clip(rough(p, .9, 2) * 2.4 - .5, 0, 1))                                # gone thin at the knees
        t = mixc(t, (92, 80, 66), ease(y + rough(p, 1.4, 0) * 2, 10.5, 6.5) * .6)
        weave = ((np.floor(p[..., 0] * 9) + np.floor(y * 9) + np.floor(p[..., 2] * 9)) % 2) * 9 - 4.5
        cord = ease(np.abs(y - 24.0 - .15 * np.sin(p[..., 0] * 2)), .26, .16)
        t = mixc(t, (142, 124, 96), cord * (.65 + .35 * np.sin((p[..., 0] + p[..., 2]) * 7)))
        t = t + weave[..., None]
        return lit(t, a, p)

    part(pos, nrm, quads, (bn, w), paint)


def tentacles():
    """Made straight out behind him; the game bends them (OosnaRig). Ringed like a worm, thick at the root, ragged at the tip."""
    S, n, ring = 14, 62, LINKS * LINK
    for s, nm in ((-1, "r"), (1, "l")):
        def tube(pts, rad, sides, tone, flat=1.):
            pts = np.asarray(pts, float)
            P, N, Q, U = [], [], [], []
            for i, (c, r) in enumerate(zip(pts, rad)):
                d = pts[min(i + 1, len(pts) - 1)] - pts[max(i - 1, 0)]
                d /= np.linalg.norm(d) + 1e-9
                up = np.array([0, 1, 0]) - d * d[1]; up /= np.linalg.norm(up)
                sd = np.cross(up, d)
                for k in range(sides):
                    g = 2 * np.pi * k / sides
                    v = sd * np.cos(g) + up * np.sin(g) * flat
                    P.append(c + v * r); N.append(v / np.linalg.norm(v))
                    U.append(g)
                if i:
                    for k in range(sides):
                        j = (k + 1) % sides
                        Q.append([(i - 1) * sides + k, (i - 1) * sides + j, i * sides + j, i * sides + k])
            return np.array(P), np.array(N), np.array(Q)

        root = ROOTS[nm]
        z = np.linspace(-.8, ring, n)
        f = np.clip(z / ring, 0, 1)
        fold = 1 + .06 * np.sin(z * 2.35 + .7 * np.sin(z * .4)) * (1 - f * .5) + .05 * np.sin(z * .9 + s)
        rad = (1.72 * (1 - f) ** .72 + .34) * fold
        P, N, Q = tube([root + (0, 0, x) for x in z], rad, S, 0, .86)

        def where(P):
            t = np.clip((P[:, 2] - root[2]) / LINK - .0, 0, LINKS - 1e-3)                # each corner between two bones
            k = np.floor(t - .5).astype(int)
            g = np.clip(t - .5 - k, 0, 1); g = g * g * (3 - 2 * g)
            i0 = NAMES.index(f"tent_{nm}0")
            b0, b1 = np.clip(k, 0, LINKS - 1), np.clip(k + 1, 0, LINKS - 1)
            return np.stack([i0 + b0, i0 + b1, i0 + b0], 1), np.stack([1 - g, g, 0 * g], 1)

        def paint(p, m):
            q = p - root
            zz = q[..., 2]
            f = np.clip(zz / ring, 0, 1)
            c = flesh(p, m, np.ones(p.shape[:-1]))
            c = mixc(c, (150, 130, 132), np.clip(.25 + f * .5 + (rough(p * (1, 1, .35), 1.6, 1) - .5) * 1.6, 0, 1) * .7)
            line = .5 + .5 * np.sin(zz * 2.35 + .7 * np.sin(zz * .4) + np.pi + 1.3 * (noise(p, 1.3, 2) - .5))
            c = mixc(c, (92, 70, 74), line ** 4 * .62)                                 # rings
            c = mixc(c, (226, 214, 202), np.clip(-m[..., 1] - .35, 0, 1) * .8 * (1 - line ** 4))          # paler underneath
            c = mixc(c, (112, 96, 120), thread(p * (1, 1, .3), 1.5, .05, 1) * .5)
            c = mixc(c, (74, 60, 60), np.clip((f - .72) / .28, 0, 1) * .65)
            c = mixc(c, (62, 48, 44), np.clip((rough(p, 1.1, 3) - .6) * 7, 0, 1) * .55)
            return c * (.62 + .38 * np.clip(m[..., 1:2] + .75, 0, 1)) + (R.random(p.shape[:-1])[..., None] - .5) * 6

        part(P, N, Q, where(P), paint)
        for i in range(6):                                                              # the rag at its end
            g = i * 1.05 + s
            o = np.array([np.cos(g), np.sin(g), 0])
            ln = R.uniform(3.2, 6.4)
            pts = [root + (0, 0, ring - 1.2 + ln * t) + o * (.16 + .75 * t ** 1.4 * R.uniform(.7, 1.2)) + (0, -.25 * t * t, 0) for t in np.linspace(0, 1, 6)]
            P, N, Q = tube(pts, np.linspace(.24, .05, 6), 4, 1)
            part(P, N, Q, bones(len(P), **{f"tent_{nm}{LINKS - 1}": 1}), paint)


def build():
    head()
    b = flesh_body()
    trousers(b)
    tentacles()
    off = np.cumsum([0] + [len(x[0]) for x in PARTS])
    pos, nrm = (np.concatenate([x[i] for x in PARTS]) for i in (0, 1))
    quads = np.concatenate([x[2] + o for x, o in zip(PARTS, off)])
    bn, w = (np.concatenate([x[i] for x in PARTS]) for i in (3, 4))
    col = np.concatenate([x[5] for x in PARTS])
    used = np.unique(quads)
    new = np.zeros(len(pos), int); new[used] = np.arange(len(used))
    pos, nrm, bn, w, quads = pos[used], nrm[used], bn[used], w[used], new[quads]
    assert len(pos) < 65536
    H = L.sheet(col, 128, T, "oosna_real")
    BB = [(n, NAMES.index(p) if p else -1, tuple(map(float, a))) for n, p, a in BONES]
    L.write("oosna", BB, pos, nrm, quads, bn, w, T, 128, H, np.zeros(len(quads), bool), np.zeros((len(pos), 2)))
    return pos, nrm, quads, col


def picture(mesh, out):
    """Three views of him, and his face."""
    pos, nrm, quads, col = mesh
    ok = pos[quads].mean(1)[:, 2] < 16                                                # (the tentacles stick out straight behind him)
    m = (pos, nrm, quads[ok], col[ok])
    ims = [view(m, t, np.array([0, 23.5, 0]), 17, (430, 860), 0) for t in (0, .8, np.pi)]
    fine = np.repeat(np.repeat(col[ok], 4, 1), 4, 2)
    hd = pos[quads[ok]].mean(1)[:, 1] > 37
    f = (pos, nrm, quads[ok][hd], fine[hd])
    a = [view(f, t, C + (0, -.4, 0), 42, (430, 430), 0, 1, T * 4) for t in (0, .75)]
    im = np.concatenate(ims + [np.concatenate(a, 0)], 1)
    im[im[..., 0] < 0] = (58, 60, 66)
    Image.fromarray(np.clip(im, 0, 255).astype(np.uint8)).save(out)


if __name__ == "__main__":
    sys.exit("The smooth Oosna, kept as a record: the game now uses the box one (tools/make_box_creatures.py), and can't read this.")
