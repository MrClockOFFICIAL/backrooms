#!/usr/bin/env python3
"""Momo as the sculpture has her: a smooth mesh and its skin (see tools/make_lifeform.py, whose shapes and file format it uses).

A long pale face with bulging eyes in black rims, two holes for a nose and a mouth like a V from ear to ear; wet black hair to her hips; a thin neck and
shoulders with no arms, going into a plucked bird's body on two scaly legs. Her eyes, jaw and hair have bones of their own.

Writes assets/backrooms/meshes/momo.bin, textures/entity/momo_real.png.

    PYTHONPATH=tools python3 tools/make_momo_real.py
"""
import numpy as np
from PIL import Image

import make_lifeform as L
from make_lifeform import cone, mixc, noise, rough, shade, skin, smin, texels, thread

T = 4                                                       # texels along each patch
C = np.array([0, 20.6, -2.6])                               # the middle of her head, level with her eyes
R = np.random.default_rng(2016)


def smax(a, b, k):
    return -smin(-a, -b, k)


def egg(p, c, r):
    """Roughly how far outside an egg."""
    r = np.asarray(r, float)
    q = (p - np.asarray(c, float)) / r
    k = np.linalg.norm(q, axis=-1)
    g = np.linalg.norm(q / r, axis=-1) + 1e-6
    return np.where(k < .3, (k - 1) * r.min(), k * (k - 1) / g)


def ease(x, a, b):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


# ------------------------------------------------------------------ her head (q is from C)


MX = 2.6


def grin(x):
    """How high her mouth's line is at x."""
    t = np.abs(x) / MX
    return -4.1 + 2.0 * (np.sqrt(t * t + .05) - .2236) / (1.0247 - .2236)


def chain(q, pts, r):
    d = np.full(q.shape[:-1], 1e9)
    for i in range(len(pts) - 1):
        d = np.minimum(d, cone(q, pts[i], pts[i + 1], r[i], r[i + 1]))
    return d


jx = np.linspace(-MX * .9, MX * .9, 21)
JAW = np.stack([jx, grin(jx) - .22, -1.95 + 1.75 * np.abs(jx / MX) ** 1.7], -1)
JAWR = 1.0 - .62 * np.abs(jx / MX) ** 1.6


def skull(q):
    d = egg(q, (0, .9, .7), (3.05, 3.5, 3.5))
    d = smin(d, egg(q, (0, -.7, -.3), (3.0, 2.7, 2.75)), 1)
    d = smin(d, cone(q, (0, -1.5, -.75), (0, -4.2, -1.55), 2.35, .92), 1.1)
    d = smin(d, egg(q, (0, -2.0, -2.35), (1.15, 1.7, 1.0)), 1.5)             # where a nose would be, it only swells
    return np.where(q[..., 2] < 2.5, smin(d, chain(q, JAW, JAWR), .7), d)      # her jaw goes down in a V, as wide as her mouth


def front(x, y):
    """How far forward the bare head comes at x, y."""
    q = np.stack([x, y, np.full(np.shape(x), -9.)], -1).astype(float)
    for _ in range(60):
        q[..., 2] += np.clip(skull(q), -.5, 2) * .8
    return q[..., 2]


EX, ER = 1.62, .9
EZ = float(front(np.array(EX), np.array(0.))) + .42
EYES = [np.array([s * EX, 0, EZ]) for s in (-1, 1)]
mx = np.linspace(-MX, MX, 25)
MOUTH = np.stack([mx, grin(mx), front(mx, grin(mx))], -1)
LIP = np.stack([mx * .97, grin(mx) - .42, front(mx * .97, grin(mx) - .42)], -1)
NOSE = [np.array([s * .36, -2.52, float(front(np.array(s * .36), np.array(-2.52)))]) for s in (-1, 1)]


def face(q):
    d = skull(q)
    near = q[..., 2] < 1.5
    f = d[near]
    n = q[near]
    t = np.abs(mx) / MX
    f = smin(f, chain(n, LIP + (0, 0, .16), .3 - .2 * t ** 3), .35)              # the lower lip, a roll of it
    f = smin(f, chain(n, MOUTH + (0, .34, .22), .26 - .16 * t ** 3), .5)
    for e in EYES:
        r = np.linalg.norm((n - e)[:, :2], axis=-1)
        ring = np.hypot(r - ER * 1.1, n[:, 2] - e[2] + .02) - .2                # the lids: a swollen ring
        f = smin(f, ring, .5)
        f = smax(f, -(np.linalg.norm(n - e, axis=-1) - ER * .95), .1)
    for k, s in zip(NOSE, (-1, 1)):
        f = smin(f, np.linalg.norm((n - k - (s * .1, .1, .25)) / (1, 1.1, 1), axis=-1) - .42, .5)
        f = smax(f, -cone(n, k + (0, .02, -.45), k + (0, .06, .1), .24, .16, (.85, 1.15, 1)), .16)
    f = smax(f, -chain(n, MOUTH + (0, 0, -.14), .2 - .08 * t ** 2), .3)          # a crease for the mouth; it's cut open in head()
    d[near] = f
    return d


def cap(q):
    """The hair on her head: a skin over the skull with her face left out, parted in the middle."""
    d = egg(q, (0, .85, .8), (3.38, 3.8, 3.8))
    hole = np.maximum(np.hypot(q[..., 0] / 2.62, (q[..., 1] + 1.6) / 4.55) * 2.6 - 2.6, q[..., 2] - .1)
    d = smax(d, -hole, .3)
    d = smax(d, -.9 - q[..., 1] * .6 - .5, .3)
    part = np.maximum(np.abs(q[..., 0]) - .05, 4.35 - q[..., 1])
    return smax(d, -part, .25)


def mane(q):
    """And the mass of it hanging down her back and past her cheeks, under the loose strands."""
    d = cone(q, (0, .6, 2.6), (0, -9.4, 3.1), 2.5, 1.9, (1.12, 1, .42))
    for s in (-1, 1):
        d = smin(d, cone(q, (s * 2.95, 1.1, 1.0), (s * 3.0, -4.2, .7), .95, .95, (.62, 1, 1.2)), .6)
        d = smin(d, cone(q, (s * 3.0, -4.2, .7), (s * 2.7, -9.6, -.2), .95, .3, (.7, 1, 1.15)), .6)
    return d


# ------------------------------------------------------------------ the parts, each with its corners, patches, bones and colours


BONES = [("body", None, (0, 10.4, 1.6)), ("chest", "body", (0, 11.6, .2)), ("neck", "chest", (0, 12.8, -.2)), ("head", "neck", (0, 18.2, -1.5)),
         ("jaw", "head", tuple(C + (0, -.9, .2))),
         ("eye_r", "head", tuple(C + EYES[0])), ("eye_l", "head", tuple(C + EYES[1]))]
for nm, x, z in (("hair_r", -3, 0), ("hair_l", 3, 0), ("hair_b", 0, 3)):
    BONES += [(nm, "head", (x, C[1] - .8, C[2] + z)), (nm + "2", nm, (x, C[1] - 5.4, C[2] + z))]
for s, nm in ((-1, "r"), (1, "l")):
    BONES += [("thigh_" + nm, "body", (s * 2.3, 11, .5)), ("shin_" + nm, "thigh_" + nm, (s * 2.9, 7.7, 1.2)), ("foot_" + nm, "shin_" + nm, (s * 2.85, 1.05, 0))]
NAMES = [b[0] for b in BONES]
AT = {b[0]: np.array(b[2], float) for b in BONES}
PARTS = []


def bones(n, **w):
    """The same few bones for n corners: name=weight, each a number or one per corner."""
    b, v = np.zeros((n, 3), int), np.zeros((n, 3))
    for i, (k, x) in enumerate(w.items()):
        b[:, i], v[:, i] = NAMES.index(k), x
    return b, v / v.sum(1, keepdims=True)


def part(pos, nrm, quads, bw, paint):
    p, m = texels(pos, nrm, quads, T)
    PARTS.append((pos, nrm, quads, *bw, L.rgba(paint(p, m))))


def shaped(field, lo, hi, cell):
    pos, quads = skin(field, lo, hi, cell)
    nrm = L.normals(field, pos, cell * .4)
    return L.pull(field, pos, nrm), nrm, quads


def filth(p, m, c, a, much=1.):
    """What she's been living in: brown rubbed into the folds, runs of it, smears, black specks, a little mould, cracks and old scratches."""
    c = mixc(c, (74, 56, 40), np.clip((1 - a) * 1.5 - .12, 0, 1) * .75 * much)
    c = mixc(c, (104, 80, 56), np.clip((rough(p, 2.6, 4) - .46) * 4, 0, 1) * .62 * much)
    run = rough(p * np.array([1, .13, 1]), .62, 0)
    c = mixc(c, (66, 48, 36), np.clip((run - .56) * 7, 0, 1) * np.clip(1 - np.abs(m[..., 1]), 0, 1) * np.clip(rough(p, 2.9, 2) * 4 - 1.5, 0, 1) * .75 * much)
    c = mixc(c, (92, 98, 66), np.clip((rough(p, 1.7, 3) - .62) * 7, 0, 1) * .5 * much)
    smear = rough(p @ np.array([[.9, .35, .2], [-.3, .9, -.2], [-.2, .1, 1]]) * (.55, .2, .55), .8, 3)
    c = mixc(c, (54, 41, 32), np.clip((smear - .5) * 5, 0, 1) * np.clip(rough(p, 4.2, 1) * 4 - 1.5, 0, 1) * .8 * much)                 # wiped across her
    grit = rough(p, .5, 4)
    c = mixc(c, (58, 45, 36), np.clip((grit - .5) * 4, 0, 1) * np.clip(rough(p, 2.1, 0) * 4 - 1.7, 0, 1) * .6 * much)                 # and gritty in patches
    c = mixc(c, (70, 46, 40), thread(p, 1.5, .02, 2) * np.clip(rough(p, 2.4, 1) * 4 - 1.6, 0, 1) * .75 * much)
    cut = thread(p @ np.array([[.8, .5, 0], [-.5, .8, .2], [0, -.2, 1]]) * (1, .25, 1), .9, .025, 3)
    return mixc(c, (92, 34, 30), cut * np.clip((noise(p, 1.9, 0) - .66) * 9, 0, 1) * .8 * much)


def flesh(p, m, field, reach=1.2):
    """Bare skin like old painted rubber: sallow and pale, blotched, darker in every fold."""
    c = np.zeros(p.shape) + np.array([208, 180, 150.])
    c = mixc(c, (176, 142, 128), np.clip((rough(p, 3.4, 0) - .45) * 3, 0, 1) * .55)
    c = mixc(c, (214, 198, 170), np.clip((rough(p, 2.2, 2) - .55) * 4, 0, 1) * .5)
    c = mixc(c, (150, 106, 104), thread(p, 2.3, .03, 1) * .22 * np.clip(rough(p, 4, 3) * 2.4 - .6, 0, 1))
    a = shade(field, p, m, reach)
    return c, a


def paint_face(p, m):
    q = p - C
    c, a = flesh(p, m, lambda x: face(x - C), .9)
    x, y = q[..., 0], q[..., 1]
    ahead = np.clip(-m[..., 2] * 2 + .4, 0, 1) * (q[..., 2] < 0)
    c = mixc(c, (196, 132, 118), ahead * .45 * np.exp(-((np.abs(x) - 2.1) / .8) ** 2 - ((y + 1.9) / .9) ** 2))      # flushed cheeks
    for e in EYES:
        r = np.linalg.norm(q - e, axis=-1)
        low = np.clip(.62 - (y / np.maximum(r, .1)) * .45, .15, 1)
        w = rough(p, 1.1, 1) * .5 + .75
        c = mixc(c, (136, 78, 84), np.exp(-(np.maximum(r - 1.05, 0) / (.5 * w + .3 * low)) ** 2) * .7 * np.clip(low + .25, 0, 1))        # bruised round them
        c = mixc(c, (34, 24, 28), ease(r, 1.62, 1.16))                                                             # and black at the rims
        c = mixc(c, (8, 6, 8), ease(r, 1.26, 1.02))
    dy = y - grin(x)
    side = np.clip(1.06 - np.abs(x) / MX, 0, 1)
    in_lip = ease(dy, .05, -.1) * ease(dy, -.98, -.55) * np.clip(side * 6, 0, 1) * ahead
    c = mixc(c, (142, 82, 80), in_lip * .8)                                                                    # one pink lip, below
    c = mixc(c, (146, 84, 86), ahead * np.exp(-((dy - .18) / .16) ** 2) * .5 * np.clip(side * 5, 0, 1))
    md = chain(q, MOUTH, np.zeros(len(MOUTH)))
    corner = np.exp(-((np.abs(x) - MX - .12) / .42) ** 2 - ((y - grin(MX) - .22) / .5) ** 2)
    c = mixc(c, (112, 52, 54), corner * .7 * ahead)                                                               # creased and raw at the ends
    c = mixc(c, (96, 58, 54), np.exp(-((dy - .55 - .5 * (np.abs(x) / MX)) / .13) ** 2) * ahead * .35 * ease(np.abs(x), 1.2, 2.1))
    c = filth(p, m, c, a, .85 * np.ones(a.shape))
    for e in EYES:                                                             # black that has run from her eyes, down over her cheeks
        fall = np.clip((e[1] - .75 - y) / 3.4, 0, 1)
        for dx, wd, ln in ((-.5, .13, .55), (-.12, .2, 1.), (.3, .11, .7), (.62, .15, .4)):
            wob = .16 * np.sin(y * 2.1 + dx * 9) + .3 * fall * np.sign(e[0]) * -.6
            c = mixc(c, (26, 18, 19), np.clip(1 - np.abs(x - e[0] - dx - wob) / (wd * (1.15 - .6 * fall / ln)).clip(.03), 0, 1) ** .7 * (y < e[1] - .7) * ease(fall, ln, ln * .55) * ahead * .8)
    for e in EYES:
        r = np.linalg.norm(q - e, axis=-1)
        c = mixc(c, (16, 12, 14), ease(r, 1.75, 1.1) * .97)
    st = np.clip(1.25 - np.abs(dy) / (.5 + .9 * rough(p * (1, .3, 1), .8, 2)), 0, 1)
    c = mixc(c, (62, 26, 22), st * np.clip(rough(p * (1, .35, 1), .9, 3) * 3.4 - 1.15, 0, 1) * ahead * .8)                       # something dried round her mouth
    chin = np.clip((grin(x) - .3 - y) / 1.2, 0, 1) * np.clip((rough(p * (1, .1, 1), .5, 1) - .5) * 7, 0, 1)
    c = mixc(c, (70, 24, 21), chin * ahead * np.clip(1.9 - np.abs(x), 0, 1) * .8)                                          # and run off her chin
    c = c * (.36 + .64 * a[..., None])
    inside = ease(np.abs(dy + .02), .15, .06) * ease(np.abs(x), MX + .1, MX - .25) * (q[..., 2] < .6) * ahead
    c = mixc(c, (22, 6, 8), inside)
    for k in NOSE:
        c = mixc(c, (28, 12, 12), ease(np.hypot((x - k[0]) / .85, (y - k[1]) / 1.2), .24, .15) * (q[..., 2] < -1.5))
    shine = np.clip((m @ (np.array([-.25, .55, -.8])) - .94) * 14, 0, 1)
    c = mixc(c, (250, 236, 214), shine * .35 * (1 - inside))
    return c + (R.random(p.shape[:-1])[..., None] - .5) * 5


def paint_eye(e):
    def f(p, m):
        d = (p - C - e) / ER
        r = np.arccos(np.clip(-d[..., 2] / np.maximum(np.linalg.norm(d, axis=-1), 1e-6), -1, 1))                      # from the middle of what she looks with
        c = np.zeros(p.shape) + np.array([198, 192, 166.])
        c = mixc(c, (146, 138, 116), ease(r, .5, 1.25) * .8)
        c = mixc(c, (132, 40, 34), np.maximum(thread(d + e, .55, .05, 1), thread(d + e, .9, .035, 4)) * ease(r, .62, 1.05) * .85)      # bloodshot
        c = mixc(c, (150, 92, 88), thread(p, .8, .05, 2) * ease(r, .75, 1.25) * .5)
        c = mixc(c, (112, 112, 100), ease(r, .74, .68) * .75)                    # a grey ring
        c = mixc(c, (9, 8, 10), ease(r, .5, .45))                               # and a round black pupil
        c = c * (.62 + .38 * ease(-d[..., 1], .95, -.5))[..., None]
        c = mixc(c, (14, 10, 12), ease(r, 1.28, 1.5))
        c = mixc(c, (252, 252, 250), ease(np.hypot(d[..., 0] + .3, d[..., 1] - .36), .15, .09) * (d[..., 2] < 0))       # wet
        return c
    return f


def black(p, streak):
    c = np.zeros(p.shape) + np.array([20, 16, 18.])
    c = mixc(c, (62, 52, 52), np.clip((streak - .58) * 5, 0, 1) * .8)
    return mixc(c, (6, 5, 7), np.clip((.42 - streak) * 5, 0, 1))


def grease(p, c):
    """Dust and dried mud caught in her hair, worse towards the ends."""
    low = ease(p[..., 1] - C[1], 1, -10)
    c = mixc(c, (70, 56, 42), np.clip((rough(p, 1.6, 2) - .56 + .14 * low) * 5, 0, 1) * .55)
    return mixc(c, (112, 98, 78), np.clip((noise(p, .2, 0) - .84) * 9, 0, 1) * .4)


def paint_hair(p, m):
    q = p - C
    ang = np.arctan2(q[..., 0], q[..., 2] - .8)
    k = np.stack([ang * 9, np.zeros_like(ang), q[..., 1] * .16], -1)
    return grease(p, black(p, .6 * noise(k, 1, 1) + .4 * noise(k * (2.3, 1, 1), 1, 3))) * (.5 + .5 * np.clip(m[..., 1] + 1, 0, 1))[..., None]


def hang(pos, root):
    """What moves each corner of hair: her head at the top, then the lock it's in, further and further down."""
    y = pos[:, 1] - C[1]
    a, b = ease(y, -.2, -3), ease(y, -4.2, -7)
    names = np.array([["hair_r", "hair_l", "hair_b"][i] for i in root])
    bn, w = np.zeros((len(pos), 3), int), np.stack([1 - a, a * (1 - b), a * b], 1)
    bn[:, 0] = NAMES.index("head")
    bn[:, 1] = [NAMES.index(n) for n in names]
    bn[:, 2] = [NAMES.index(n + "2") for n in names]
    return bn, w


def lock_of(x, z):
    return np.where((z > 1.6) & (np.abs(x) < 2.7), 2, np.where(x < 0, 0, 1))


def strands():
    """Loose wet strands, each a thin three-sided string, over all of that; and a ragged fringe."""
    P, N, Q, B, tone = [], [], [], [], []

    def string(pts, w0, w1, root, t):
        pts = np.asarray(pts, float)
        i0 = sum(map(len, P))
        for i, a in enumerate(pts):
            d = pts[min(i + 1, len(pts) - 1)] - pts[max(i - 1, 0)]
            d /= np.linalg.norm(d) + 1e-9
            out = a * (1, 0, 1) - (0, 0, .6)
            out -= d * (out @ d); out /= np.linalg.norm(out) + 1e-9
            sd = np.cross(d, out)
            f = i / (len(pts) - 1)
            w = (w0 + (w1 - w0) * f) * (1 if f < 1 else .3)
            dirs = np.stack([out * .55, -out * .35 + sd, -out * .35 - sd])
            P.append(a + dirs * w); N.append(dirs / np.linalg.norm(dirs, axis=1, keepdims=True))
            B.append([root] * 3)
            if i:
                for k in range(3):
                    j = (k + 1) % 3
                    Q.append([i0 + (i - 1) * 3 + k, i0 + (i - 1) * 3 + j, i0 + i * 3 + j, i0 + i * 3 + k]); tone.append(t)

    def over(phi, th, up=.12):
        """A place on her hair: phi round from her face (0) to the back (pi), th down from the top."""
        r = np.array([3.38, 3.8, 3.8]) + up
        return np.array([0, .85, .8]) + r * (np.sin(phi) * np.sin(th), np.cos(th), -np.cos(phi) * np.sin(th))

    for i in range(150):                                                    # the long ones
        s = -1 if i % 2 else 1
        phi = R.uniform(.98, np.pi) if i > 66 else R.uniform(.82, 1.5)
        th1 = 1.75 - .2 * (phi < 1.2)
        pts = [over(s * phi, t, .1 + R.uniform(0, .16)) for t in np.linspace(R.uniform(.12, .5), th1, 6)]
        x, y, z = pts[-1]
        end = R.uniform(-10.6, -7.6) if phi > 1.6 else R.uniform(-13.2, -7.5)
        steps = 8
        tx, tz = x * R.uniform(.7 if phi < 1.5 else .85, 1.04), z - (.9 if phi < 1.5 else -.35) * R.uniform(.3, 1.2)
        wav = R.uniform(0, 6)
        for k in range(1, steps + 1):
            f = k / steps
            pts.append((x + (tx - x) * f + .13 * np.sin(wav + f * 7), y + (end - y) * f, z + (tz - z) * f + .13 * np.cos(wav * 2 + f * 6)))
        string(pts, R.uniform(.13, .4) if phi > 1.2 else R.uniform(.09, .24), R.uniform(.04, .1), int(lock_of(np.array(x), np.array(z))), R.random())
    for x0, n, to in ((-2.35, 6, .5), (-1.55, 4, 1.5), (-.75, 5, 1.15), (.05, 2, 1.0), (.85, 3, 2.0), (1.6, 5, 1.5), (2.35, 6, .3)):                   # the fringe, in clumps with bare forehead between
        for i in range(n):
            x = x0 + R.normal(0, .17)
            y1 = to + R.uniform(-.25, 1.1)
            pts = []
            for f in np.linspace(0, 1, 9):
                y = 4.45 + (y1 - 4.45) * f
                xx = x * (.35 + .65 * f ** .6) + .1 * np.sin(f * 5 + i)
                z = min(float(front(np.array(xx), np.array(min(y, 4.2)))), .9 - 2.2 * f) - .13 - .1 * (i % 3)
                pts.append((xx, y, z))
            string(pts, R.uniform(.12, .24), .04, 3, R.random())
    P, N, Q, B, tone = np.concatenate(P), np.concatenate(N), np.array(Q), np.concatenate(B), np.array(tone)
    bw = hang(P + C, np.where(B == 3, 0, B))
    fr = B == 3
    bw[0][fr], bw[1][fr] = 3, (1, 0, 0)
    PARTS_ARGS = (P + C, N, Q[:, ::-1])
    part(*PARTS_ARGS, bw, lambda p, m: grease(p, black(p, np.clip(tone[:, None, None] * .55 + .45 * noise(p * (3, .5, 3), 1, 2) + .04, 0, 1))))


def head():
    f = lambda p: face(p - C)
    pos, nrm, quads = shaped(f, C + (-3.6, -5.8, -4.6), C + (3.6, 4.9, 4.7), .23)
    mid = pos[quads].mean(1) - C
    quads = quads[cap(mid) > -.35]                                             # (not what's under her hair)
    # her mouth is cut open along its line: the corners nearest it are moved onto it, and the lower lip gets corners of its own
    q = pos - C
    ahead = (q[:, 2] < front(np.clip(q[:, 0], -MX, MX), grin(q[:, 0])) + .8) & (np.abs(q[:, 0]) < MX + .1)
    dy = q[:, 1] - grin(q[:, 0])
    dy[np.abs(dy) < 1e-4] = 1e-4
    on = np.zeros(len(pos), bool)
    for k in range(4):
        a, b = quads[:, k], quads[:, (k + 1) % 4]
        x = ahead[a] & ahead[b] & (dy[a] * dy[b] < 0) & ~on[a] & ~on[b]
        on[np.where(np.abs(dy[a]) < np.abs(dy[b]), a, b)[x]] = True
    pos[on, 1] -= dy[on]
    q = pos - C
    q[on, 2] = np.minimum(q[on, 2], front(q[on, 0], q[on, 1]) + .12)
    pos = q + C
    dy = np.where(on, 0, dy)
    sg = np.where(on[quads] | ~ahead[quads], 0, np.sign(dy)[quads])
    span = np.flatnonzero((sg.max(1) > 0) & (sg.min(1) < 0))                   # one corner over the line and the opposite one under it: cut in two along it
    k = sg[span].argmax(1)
    ring = lambda o: quads[span, (k + o) % 4]
    up, dn = np.stack([ring(3), ring(0), ring(1), ring(1)], 1), np.stack([ring(1), ring(2), ring(3), ring(3)], 1)
    quads[span] = up
    quads = np.concatenate([quads, dn])
    side = np.where(on[quads] | ~ahead[quads], 0, np.sign(dy)[quads]).sum(1)
    under = ahead[quads].all(1) & ((side < 0) | ((side == 0) & (dy[quads].sum(1) < 0)))
    twin = np.flatnonzero(on)
    new = np.arange(len(pos)); new[twin] = len(pos) + np.arange(len(twin))
    quads = np.where(under[:, None], new[quads], quads)
    pos, nrm = np.concatenate([pos, pos[twin]]), np.concatenate([nrm, nrm[twin]])
    lower = np.concatenate([(dy < 0) & ~on, np.ones(len(twin), bool)])
    q = pos - C
    j = lower * np.clip(1 - np.clip(np.abs(q[:, 0]) / MX, 0, 1) ** 4, 0, 1) * ease(q[:, 2], 1.0, -1.1)
    part(pos, nrm, quads, bones(len(pos), head=1 - j, jaw=j), paint_face)
    g = lambda p: smax(egg(p, C + (0, -3.1, -1.2), (2.75, 2.0, 2.5)), face(p - C) + .16, .1)                  # and nothing but dark behind it
    pos, nrm, quads = shaped(g, C + (-3.2, -5.6, -4.4), C + (3.2, -.8, 1.7), .36)
    j = ease(pos[:, 1] - C[1] - grin(pos[:, 0]), .2, -.45) * np.clip(1 - np.clip(np.abs(pos[:, 0]) / MX, 0, 1) ** 4, 0, 1)
    part(pos, nrm, quads, bones(len(pos), head=1 - j, jaw=j), lambda p, m: mixc(np.zeros(p.shape) + np.array([22, 6, 7.]), (52, 14, 14), np.clip((rough(p, .9, 1) - .5) * 4, 0, 1) * .6))
    for e, nm in zip(EYES, ("eye_r", "eye_l")):
        g = lambda p, e=e: np.linalg.norm(p - C - e, axis=-1) - ER
        pos, nrm, quads = shaped(g, C + e - 1.2, C + e + 1.2, .2)
        part(pos, nrm, quads, bones(len(pos), **{nm: 1}), paint_eye(e))
    pos, nrm, quads = shaped(lambda p: cap(p - C), C + (-4, -3, -4.2), C + (4, 5.3, 5.3), .42)
    part(pos, nrm, quads, bones(len(pos), head=1), paint_hair)
    pos, nrm, quads = shaped(lambda p: mane(p - C), C + (-4.6, -12, -3.4), C + (4.6, 3.6, 5), .5)
    part(pos, nrm, quads, hang(pos, lock_of(pos[:, 0], pos[:, 2] - C[2])), paint_hair)
    strands()


def body():
    b = L.Body()
    for n, p, at in BONES:
        if n in ("body", "chest", "neck", "head") or n[:4] in ("thig", "shin", "foot"):
            b.bone(n, p, at)
    # a plucked bird, leaning forward: a barrel with a round breast, up into shoulders that end there and down behind to a stub of a tail
    b.add("body", (0, 10.8, 2.6), (0, 11.2, .6), 2.75, 2.75, 2, (1, 1, 1))
    b.add("body", (0, 9.9, 4.6), (0, 10.3, 6.1), 1.35, .55, 1.6, (1.1, .8, 1))
    b.add("chest", (0, 9.7, -.9), (0, 11.4, -.6), 2.1, 2.0, 1.8, (1.1, 1, .95))
    b.add("chest", (0, 11.9, .6), (0, 13.2, .3), 2.3, 1.5, 1.8, (1.1, 1, .95))
    b.add("chest", (-2.0, 12.5, .4), (2.0, 12.5, .4), 1.05, 1.05, 1.4)
    for s in (-1, 1):
        b.path("chest", [(s * .5, 12.75, -1.9, .2), (s * 1.4, 13.15, -1.3, .2), (s * 2.4, 13.1, -.2, .2)], .5)
        for i in range(4):                                                     # ribs, showing through
            z = -.6 + i * 1.25
            b.path("chest" if i < 2 else "body", [(s * 2.05, 13.0 - .12 * i, z + .5, .2), (s * (3.0 - .06 * i), 11.4, z + .2, .26), (s * (2.6 - .05 * i), 9.4, z - .3, .22)], .3)
        b.path("neck", [(s * .95, 12.6, -1.6, .25), (s * .7, 14.6, -1.75, .25), (s * 1.0, 17.4, -1.9, .22)], .5)
    b.path("neck", [(0, 12.2, .1, 1.75), (0, 13.8, -.4, 1.3), (0, 17.6, -1.4, 1.25)], 1.2)
    for i in range(8):
        b.add("body" if i < 4 else "chest" if i < 6 else "neck", (0, 13.35 + (i > 4) * (i - 4) * .75, 4.0 - i * .62), (0, 13.4 + (i > 4) * (i - 4) * .75, 3.8 - i * .62), .44, .42, .4)
    for s, nm in ((-1, "r"), (1, "l")):
        hip, knee, foot = (AT[k + nm] for k in ("thigh_", "shin_", "foot_"))
        b.path("thigh_" + nm, [(*hip, 1.95), (*(hip * .5 + knee * .5 + (s * .15, 0, .1)), 1.6), (*knee, 1.08)], 1.3)       # a drumstick
        b.path("shin_" + nm, [(*knee, 1.08), (*(knee * .8 + foot * .2), .86), (*(knee * .4 + foot * .6), .74), (*foot, .86)], .8)
        for i, (ang, ln) in enumerate(((-.66, 2.9), (-.22, 3.5), (.2, 3.6), (.62, 3.0), (2.75, 1.6))):
            ang = ang * s + .1 * s
            d = np.array([np.sin(ang), 0, -np.cos(ang)])
            q = foot + d * .3
            j1, j2, end = q + d * ln * .42 + (0, .08, 0), q + d * ln * .82 + (0, -.28, 0), q + d * ln + (0, -.5, 0)
            g = "f%s%d" % (nm, i)
            b.path("foot_" + nm, [(*q, .72), (*j1, .56), (*(j1 * .5 + j2 * .5 + (0, -.02, 0)), .43), (*j2, .5), (*end, .34)], .3, g)
            b.path("foot_" + nm, [(*(end - d * .1 + (0, .12, 0)), .33), (*(end + d * .8 + (0, .3, 0)), .28), (*(end + d * 1.55 + (0, .02, 0)), .19), (*(end + d * 2.0 + (0, -.4, 0)), .05)], .12, g)
    pos, nrm, quads = shaped(b.field, (-7, -.3, -6.6), (7, 18.6, 7.4), .32)
    pos[:, 1] = np.maximum(pos[:, 1], 0)
    bn, w = L.weigh(b, pos, .55)
    bn = np.array([NAMES.index(x[0]) for x in b.bones])[bn]

    def paint(p, m):
        c, a = flesh(p, m, b.field, 1.4)
        c = mixc(c, (196, 160, 138), .35 * np.ones(p.shape[:-1]))
        c = mixc(c, (196, 146, 128), np.clip((noise(p, .3, 2) - .66) * 6, 0, 1) * .3 * (p[..., 1] > 7))                   # a little gooseflesh, where feathers were
        side = np.where(p[..., 0] < 0, -1, 1)
        knee, foot = AT["shin_l"], AT["foot_l"]
        low = ease(p[..., 1] + .5 * rough(p, .8, 2), 8.1, 7.0)
        lg = np.zeros(p.shape) + np.array([172, 122, 104.])                        # scaly, pink going to brown
        lg = mixc(lg, (118, 82, 70), np.clip((rough(p, 1.3, 1) - .42) * 4, 0, 1) * .6)
        x = np.abs(p[..., 0]) - 2.85
        plate = ease(-m[..., 2], .15, .45) * (p[..., 1] > 1.3)
        u = p[..., 1] / .62
        edge = np.clip(1 - np.abs(u - np.round(u)) / .13, 0, 1)
        lg = mixc(lg, (206, 158, 134), plate * (1 - edge) * .5)                    # broad plates down the front
        lg = mixc(lg, (70, 44, 40), plate * edge * .8)
        cell = noise(p, .42, 3)
        lg = mixc(lg, (84, 56, 50), (1 - plate) * np.clip(1 - np.abs(cell - .5) / .07, 0, 1) * .6)       # and small scales everywhere else
        c = c + (lg - c) * low[..., None]
        fx, fz = p[..., 0] - side * 2.85, p[..., 2]
        claw = np.zeros(p.shape[:-1])
        for ang, ln in ((-.66, 2.9), (-.22, 3.5), (.2, 3.6), (.62, 3.0), (2.75, 1.6)):
            an = ang * side + .1 * side
            al, ac = fx * np.sin(an) - fz * np.cos(an) - .3, fx * np.cos(an) + fz * np.sin(an)
            claw = np.maximum(claw, ease(al, ln - .12, ln + .12) * (np.abs(ac) < .5))
            ring = np.clip(1 - np.abs(((al / ln * 5) % 1) - .5) / .12, 0, 1) * (al > .5) * (np.abs(ac) < .7) * (m[..., 1] > .1)
            c = mixc(c, (84, 54, 48), ring * .6 * (p[..., 1] < 1.7))
        c = mixc(c, (30, 24, 25), claw * (p[..., 1] < 1.5))
        c = mixc(c, (150, 146, 144), claw * np.clip(m[..., 1] - .75, 0, 1) * 1.6 * (p[..., 1] < 1.5))
        c = filth(p, m, c * .9, a, 1.45 * (1 - claw))
        c = mixc(c, (58, 42, 30), ease(p[..., 1] + 1.6 * rough(p, 1.2, 0), 5.2, 1.2) * .72 * (1 - .85 * claw))                       # muddy to the knees
        return c * (.34 + .66 * a[..., None]) + (R.random(p.shape[:-1])[..., None] - .5) * 5

    part(pos, nrm, quads, (bn, w), paint)


def build():
    head()
    body()
    off = np.cumsum([0] + [len(x[0]) for x in PARTS])
    pos, nrm = (np.concatenate([x[i] for x in PARTS]) for i in (0, 1))
    quads = np.concatenate([x[2] + o for x, o in zip(PARTS, off)])
    bn, w = (np.concatenate([x[i] for x in PARTS]) for i in (3, 4))
    col = np.concatenate([x[5] for x in PARTS])
    used = np.unique(quads)
    new = np.zeros(len(pos), int); new[used] = np.arange(len(used))
    pos, nrm, bn, w, quads = pos[used], nrm[used], bn[used], w[used], new[quads]
    assert len(pos) < 65536
    H = L.sheet(col, 128, T, "momo_real")
    BB = [(n, NAMES.index(p) if p else -1, tuple(map(float, a))) for n, p, a in BONES]
    L.write("momo", BB, pos, nrm, quads, bn, w, T, 128, H, np.zeros(len(quads), bool), np.zeros((len(pos), 2)))
    return pos, nrm, quads, col, (w * (bn == NAMES.index("jaw"))).sum(1)


def view(mesh, turn, mid, scale, size, tip=0., bright=1., n=T):
    """A flat picture of her from any side, for looking at her without the game."""
    pos, nrm, quads, col = mesh
    p, m = texels(pos, nrm, quads, n)
    p, m, c = p.reshape(-1, 3) - mid, m.reshape(-1, 3), col.reshape(-1, 4)[:, :3].astype(float)
    cs, sn, ct, st = np.cos(turn), np.sin(turn), np.cos(tip), np.sin(tip)
    M = np.array([[1, 0, 0], [0, ct, -st], [0, st, ct]]) @ np.array([[cs, 0, sn], [0, 1, 0], [-sn, 0, cs]])
    p, m = p @ M.T, m @ M.T
    ok = m[:, 2] < .25
    p, m, c = p[ok], m[ok], c[ok]
    c = c * np.clip(.62 + .5 * (m @ np.array([-.3, .6, -.74])), .35, 1.15)[:, None] * bright
    W, Hh = size
    x, y = W / 2 - p[:, 0] * scale, Hh / 2 - p[:, 1] * scale
    im, zb = np.zeros((Hh, W, 3)), np.full((Hh, W), 1e9)
    k = max(2, int(np.ceil(.085 * scale * T / n * 2.3)))
    for dx in range(k):
        for dy in range(k):
            ix, iy = (x + dx - k / 2).astype(int), (y + dy - k / 2).astype(int)
            g = (ix >= 0) & (ix < W) & (iy >= 0) & (iy < Hh)
            f = iy[g] * W + ix[g]
            o = np.lexsort((p[g, 2] + .02 * np.hypot(dx - k / 2, dy - k / 2), f))
            ff, first = np.unique(f[o], return_index=True)
            z, cc = p[g, 2][o][first], c[g][o][first]
            n = z < zb.ravel()[ff]
            zb.ravel()[ff[n]] = z[n]
            im.reshape(-1, 3)[ff[n]] = cc[n]
    im[zb > 1e8] = -1
    return im


if __name__ == "__main__":
    build()
