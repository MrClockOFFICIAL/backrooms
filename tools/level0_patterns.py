#!/usr/bin/env python3
"""Draws the clean prints of Level 0's wallpapers into tools/level0_papers/ (27-28 Dec: "I want you to rework the patterns too": each redrawn from
scratch on its old idea, the main yellow one after the classic photo). tools/make_level0_paper.py then ages them.
Every tile is one block and repeats without a seam. The green one is a painted wall and the cream one is The Photo's own: neither is drawn here.

    PYTHONPATH=tools python3 tools/level0_patterns.py
"""
import math

import numpy as np
from PIL import Image, ImageDraw

OUT = "tools/level0_papers/"
S = 2048                                        # drawn at this size; all measures below are in 1024ths of a block
K = S / 1024


class Ink:
    """One colour of a print: how thick the ink lies, 0 to 255. Everything drawn comes round again at the tile's edges."""
    def __init__(self):
        self.im = Image.new("L", (S, S), 0)
        self.d = ImageDraw.Draw(self.im)

    def poly(self, pts, tone=255):
        p = np.asarray(pts, float)
        lo, hi = p.min(0), p.max(0)
        for ox in range(-math.ceil(hi[0] / 1024), 2 - math.floor(lo[0] / 1024)):
            for oy in range(-math.ceil(hi[1] / 1024), 2 - math.floor(lo[1] / 1024)):
                q = p + (ox * 1024, oy * 1024)
                if q[:, 0].max() < 0 or q[:, 1].max() < 0 or q[:, 0].min() > 1024 or q[:, 1].min() > 1024: continue
                self.d.polygon([(a * K, b * K) for a, b in q], fill=int(tone))

    def line(self, pts, w0, w1=None, tone=255):
        """A brush line, w0 wide where it starts and w1 where it ends."""
        p = np.asarray(pts, float)
        w1 = w0 if w1 is None else w1
        t = np.gradient(p, axis=0)
        t /= np.linalg.norm(t, axis=1)[:, None] + 1e-9
        n = np.stack([-t[:, 1], t[:, 0]], 1) * (np.linspace(w0, w1, len(p)) / 2)[:, None]
        self.poly(np.concatenate([p + n, (p - n)[::-1]]), tone)

    def dot(self, x, y, r, tone=255, sq=1.):
        a = np.linspace(0, 2 * np.pi, 22)[:-1]
        self.poly(np.stack([x + np.cos(a) * r, y + np.sin(a) * r * sq], 1), tone)

    def leaf(self, x, y, a, ln, wd, tone=230, vein=True, bend=.15, tip=.6):
        """A leaf from its stalk at (x, y), pointing along a: a bellied blade, a midrib and side veins left bare."""
        t = np.linspace(0, 1, 15)
        body = np.sin(np.pi * t ** tip) ** .9 * wd / 2
        mid = np.stack([t * ln, bend * ln * np.sin(t * np.pi * .5) ** 2], 1)
        rot = np.array([[math.cos(a), math.sin(a)], [-math.sin(a), math.cos(a)]])
        at = lambda q: q @ rot + (x, y)
        up, dn = mid + np.stack([0 * t, body], 1), mid - np.stack([0 * t, body], 1)
        self.poly(at(np.concatenate([up, dn[::-1]])), tone)
        self.poly(at(np.concatenate([mid, dn[::-1]])), tone * .74)                 # one half in shade
        if vein and ln > 14:
            self.line(at(mid[1:-2]), max(.8, wd * .07), .5, 30)
            if ln > 26:
                for i in range(3, 12, 2):
                    for s in (-1, 1):
                        e = mid[min(14, i + 2)] + (0, s * body[min(14, i + 2)] * .8)
                        self.line(at(np.array([mid[i], (mid[i] + e) / 2 + (0, s * .4), e])), .9, .5, 60)

    def rose(self, x, y, r, a=0., tone=230):
        """A small blown rose: outer petals, then folds wound in to the heart."""
        for k in range(5):
            b = a + k * 2 * np.pi / 5
            px, py = x + math.cos(b) * r * .52, y + math.sin(b) * r * .52
            self.dot(px, py, r * .56, tone * (.72 + .07 * (k % 3)))
            q = np.linspace(b - .95, b + .95, 9)
            self.line(np.stack([px + np.cos(q) * r * .5, py + np.sin(q) * r * .5], 1), 1.1, .6, 60)
        for k in range(4):
            rr = r * (.52 - k * .12)
            self.dot(x, y, rr, tone * (.95 if k % 2 == 0 else .7))
            q = np.linspace(a + k * 1.9, a + k * 1.9 + 4.2, 14)
            self.line(np.stack([x + np.cos(q) * rr * .93, y + np.sin(q) * rr * .93], 1), 1.3, .5, 40)

    def daisy(self, x, y, r, n=8, a=0., tone=230):
        for k in range(n):
            b = a + k * 2 * np.pi / n
            self.leaf(x + math.cos(b) * r * .22, y + math.sin(b) * r * .22, b, r * .8, r * .42, tone, vein=False, bend=0, tip=1.3)
        self.dot(x, y, r * .24, 40)
        self.dot(x, y, r * .17, tone)

    def scroll(self, x, y, a, r, turn=1, w=7., tone=230, coils=1.35):
        """A volute with a bead at its heart, unrolled out from (x, y)."""
        t = np.linspace(0, coils * 2 * np.pi, 46)
        rr = r * (1 - t / t[-1] * .82)
        cx, cy = x - math.cos(a) * r, y - math.sin(a) * r
        self.line(np.stack([cx + np.cos(a + turn * t) * rr, cy + np.sin(a + turn * t) * rr], 1), w, w * .35, tone)
        self.dot(cx + math.cos(a + turn * t[-1]) * rr[-1], cy + math.sin(a + turn * t[-1]) * rr[-1], w * .55, tone)

    def get(self):
        a = np.asarray(self.im, float) / 255
        return a.reshape(1024, 2, 1024, 2).mean((1, 3))


def curve(*p, n=24):
    """A smooth line through the points given."""
    p = np.asarray(p, float)
    p = np.concatenate([[2 * p[0] - p[1]], p, [2 * p[-1] - p[-2]]])
    out = []
    for i in range(1, len(p) - 2):
        for t in np.linspace(0, 1, n, endpoint=False):
            a, b, c, d = p[i - 1:i + 3]
            out.append(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3))
    return np.array(out + [p[-2]])


yy, xx = np.mgrid[0:1024, 0:1024] + .5
POP = 1.55                                      # 28 Dec: "Make the blocks designs pop a little more. They blend in to the yellow too much." (they were first drawn at 1)
hatch = lambda period, ax=0., ay=1.: .5 + .5 * np.sin((xx * ax + yy * ay) * 2 * np.pi / period)


def save(name, base, layers, size=512):
    base = np.array(base, float)
    img = np.zeros((1024, 1024, 3)) + base
    for mask, col, k in layers:
        col, k = np.clip(base + (np.array(col, float) - base) * POP, 0, 255), min(.92, k * 1.22)      # stronger ink on the same paper
        m = np.clip(mask, 0, 1)[..., None] * k
        img = img * (1 - m) + np.array(col, float) * m
    im = Image.fromarray(np.clip(img, 0, 255).round().astype(np.uint8), "RGB")
    im.resize((size, size), Image.LANCZOS).save(OUT + "level0_wallpaper" + name + ".png", optimize=True)


# ---------------------------------------------------------------------------------------------------------------- the classic
def chevrons():
    """The classic, as it was before the update [28 Dec: "more like the previous version"]: columns of clean double chevrons, dropped by half from
    column to column, and between them a dark band with a chain of tiny pale ones, two lines either side of it."""
    a, chain = Ink(), Ink()
    for c in range(4):
        cx = c * 256 + 128
        for r in range(4):
            y = 50 + r * 256 + 128 * (c % 2)
            for top, thick in ((0, 18.5), (36.5, 15)):
                a.poly([(cx, y + top), (cx + 98, y + top + 53), (cx + 98, y + top + 53 + thick), (cx, y + top + thick), (cx - 98, y + top + 53 + thick), (cx - 98, y + top + 53)])
        for x0, x1 in ((-13, 13), (18, 22), (-22, -18), (28, 29.8), (-29.8, -28)): a.poly([(c * 256 + x0, -2), (c * 256 + x1, -2), (c * 256 + x1, 1026), (c * 256 + x0, 1026)])
        for k in range(32): y, x = 5.5 + k * 32, c * 256; chain.poly([(x, y), (x + 9, y + 7.5), (x + 9, y + 15), (x, y + 7.5), (x - 9, y + 15), (x - 9, y + 7.5)])
    return np.clip(a.get() - chain.get(), 0, 1)


CLASSIC = [(198, 176, 86), .62]                  # a third stronger than it was, no more


def classic():
    save("", (219, 198, 108), [(chevrons() * (1 - .10 * hatch(5.12)), *CLASSIC)], 1024)


def stained():
    rng = np.random.default_rng(12)
    from make_texture import periodic_noise as nz
    warp = 34 * nz(rng, (1024, 1024), 130) + 6 * nz(rng, (1024, 1024), 44) + 1.6 * nz(rng, (1024, 1024), 12)
    tide, wet = np.zeros((1024, 1024)), np.zeros((1024, 1024))
    for cx, cy, R, k in ((360, 330, 250, 1.), (690, 640, 215, .8), (250, 800, 130, .6)):
        dx, dy = (xx - cx + 512) % 1024 - 512, (yy - cy + 512) % 1024 - 512
        r = np.hypot(dx * 1.12, dy * .86) + warp
        for f, g in ((1, 1.), (.86, .5), (.7, .32)):                                # it dried from the outside in, and left a rim each time
            e = R * f - r
            tide = np.maximum(tide, k * g * (np.exp(-(e / 4.5) ** 2) + np.exp(-np.clip(e, 0, None) / 34) * (e > 0) * .42))
        wet = np.maximum(wet, k * np.clip((R - r) / 60, 0, 1))
    # the main paper, exactly, and its stain: the two are mixed along a wall
    save("_stained", (219, 198, 108), [(chevrons() * (1 - .10 * hatch(5.12)), *CLASSIC), (wet, (182, 157, 82), .30), (tide, (130, 98, 46), .40)], 1024)


# ---------------------------------------------------------------------------------------------------------------- the others
def dots():
    a, b = Ink(), Ink()
    P = 128
    for c in range(8):
        for r in range(8):
            x, y = (c + .5) * P, (r + .5 + .5 * (c % 2)) * P
            for k in range(4):
                a.leaf(x, y, k * np.pi / 2 + np.pi / 4, 16, 9, 235, vein=False, bend=0, tip=1.2)
            a.dot(x, y, 3.2, 40)
            for k in range(12):
                b.dot(x + math.cos(k * np.pi / 6) * 30, y + math.sin(k * np.pi / 6) * 30, 1.9)
            for sx, sy in ((0, .5),):
                b.dot(x + sx * P, y + sy * P, 4.4)
                b.dot(x + sx * P, y + sy * P, 2.2, 30)
    save("_dots", (196, 186, 118), [(a.get(), (138, 134, 80), .74), (b.get(), (160, 152, 90), .55)])


def spray(green, bloom, x, y, a, s, rng, kind):
    """A cut sprig: a bowed stem, leaves up both sides of it, and roses or buds."""
    ln = 92 * s
    side = rng.choice([-1, 1])
    stem = curve((x, y), (x + math.cos(a + side * .25) * ln * .5, y + math.sin(a + side * .25) * ln * .5), (x + math.cos(a) * ln, y + math.sin(a) * ln))
    green.line(stem, 3.2 * s, 1.5 * s, 215)
    for i in range(6, 42, 7):
        t = stem[i + 1] - stem[i]
        b = math.atan2(t[1], t[0])
        q = 1 if i // 7 % 2 else -1
        green.leaf(*stem[i], b + q * rng.uniform(.7, 1.05), rng.uniform(24, 34) * s, rng.uniform(11, 15) * s, rng.uniform(170, 240), bend=-q * .16)
    if kind == 0:
        bloom.rose(*stem[-1], 19 * s, rng.uniform(0, 6))
        j = stem[24]
        g = curve(j, j + np.array([math.cos(a - side * .9), math.sin(a - side * .9)]) * 24 * s, j + np.array([math.cos(a - side * .6), math.sin(a - side * .6)]) * 46 * s)
        green.line(g, 2 * s, 1.2 * s, 200)
        bloom.dot(*g[-1], 6.5 * s, 210); green.leaf(*g[-3], a - side * .9, 13 * s, 6 * s, 220, vein=False); green.leaf(*g[-3], a - side * .1, 13 * s, 6 * s, 200, vein=False)
    elif kind == 1:
        bloom.daisy(*stem[-1], 17 * s, 9, rng.uniform(0, 1))
    else:
        for k in (-1, 0, 1):
            e = stem[-1] + np.array([math.cos(a + k * .7), math.sin(a + k * .7)]) * 17 * s
            green.line([stem[-1], e], 1.6 * s, 1.1 * s, 200)
            bloom.dot(*e, 5.2 * s, 225); bloom.dot(e[0] + 1.4 * s, e[1] - 1.4 * s, 2 * s, 90)


def floral():
    rng = np.random.default_rng(31)
    green, bloom, blue = Ink(), Ink(), Ink()
    put = []
    for _ in range(9000):
        x, y = rng.uniform(0, 1024, 2)
        if all(math.hypot((x - a + 512) % 1024 - 512, (y - b + 512) % 1024 - 512) > 118 for a, b in put):
            put.append((x, y))
    for i, (x, y) in enumerate(put):
        a = rng.uniform(0, 2 * np.pi)
        spray(green, blue if i % 3 == 2 else bloom, x - math.cos(a) * 46, y - math.sin(a) * 46, a, rng.uniform(.84, 1.04), rng, i % 3)
    seeds = Ink()
    for _ in range(420):
        x, y = rng.uniform(0, 1024, 2)
        seeds.dot(x, y, rng.uniform(1.2, 2.2), 200)
    save("_floral", (199, 186, 121), [(seeds.get(), (150, 138, 84), .5), (green.get(), (110, 118, 74), .60), (bloom.get(), (176, 104, 88), .58), (blue.get(), (116, 122, 128), .52)])


def floral_stripe():
    rng = np.random.default_rng(32)
    green, bloom, line = Ink(), Ink(), Ink()
    P = 256
    for c in range(4):
        cx, ph = (c + .5) * P, c % 2 * np.pi
        t = np.arange(-20, 1045, 6.)
        vine = np.stack([cx + 21 * np.sin(t / 256 * 2 * np.pi + ph), t], 1)
        green.line(vine, 3.4, tone=210)
        for k in range(16):
            y = k * 64 + 14
            sl = 1 if k % 2 else -1
            x = cx + 21 * math.sin(y / 256 * 2 * np.pi + ph)
            green.leaf(x, y, -np.pi / 2 + sl * rng.uniform(.75, 1.1), rng.uniform(30, 38), 15, rng.uniform(180, 240), bend=sl * .18)
            green.leaf(x, y + 22, -np.pi / 2 - sl * rng.uniform(.9, 1.2), rng.uniform(19, 25), 10, rng.uniform(160, 220), bend=-sl * .18)
        for k in range(8):
            y = k * 128 + 64
            x = cx + 21 * math.sin(y / 256 * 2 * np.pi + ph)
            (bloom.rose if k % 2 else bloom.daisy)(x, y, 19 if k % 2 else 15, a=rng.uniform(0, 6))
        for off, w in ((-64, 3), (-57, 1.2), (57, 1.2), (64, 3), (128, 1.4), (110, .9), (146, .9)):
            line.line([(cx + off, -8), (cx + off, 1032)], w, tone=220)
        for y in range(0, 1024, 16):                                             # a picot edge on the ribbon
            for off in (-70, 70):
                line.dot(cx + off, y + 8, 3.2, 190)
    band = (np.abs((xx % P) - P / 2) < 57).astype(float) * (.7 + .3 * hatch(8))
    save("_floral_stripe", (200, 187, 120), [(band, (209, 198, 136), .6), (line.get(), (150, 138, 84), .56), (green.get(), (112, 118, 74), .62), (bloom.get(), (170, 108, 88), .58)])


def grasscloth():
    """Reeds laid across, uneven and knotted, held by fine cotton threads down the wall."""
    rng = np.random.default_rng(33)
    from make_texture import periodic_noise as nz
    img = np.zeros((1024, 1024))
    y = 0.
    edges = [0.]
    while y < 1010:
        y += rng.uniform(5, 15); edges.append(min(y, 1024))
    edges[-1] = 1024
    wob = 1.8 * nz(rng, (1024, 1024), 60)
    Y = (yy + wob) % 1024
    idx = np.clip(np.searchsorted(edges, Y) - 1, 0, len(edges) - 2)
    e = np.array(edges); lo, hi = e[idx], e[idx + 1]
    t = (Y - lo) / (hi - lo)
    tone = rng.uniform(-.5, .5, len(edges))[idx]
    along = np.stack([nz(rng, (1024,), 24) for _ in range(len(edges))])[idx, xx.astype(int)]
    fibre = nz(rng, (1024, 64), .8).repeat(16, 1)
    img = np.sin(np.pi * t) ** .5 * .55 + tone * .5 + along * .1 + fibre * .09
    knots = np.clip(nz(rng, (1024, 1024), 5) - 2.6, 0, 1) * 1.5
    thread = np.zeros((1024, 1024))
    for x in (92, 263, 430, 604, 771, 948):
        thread = np.maximum(thread, np.exp(-((xx - x - 3 * nz(rng, (1024, 1), 40)) / 2.1) ** 2) * (.5 + .5 * np.sin(yy * 2 * np.pi / 16)))
    save("_grasscloth", (184, 172, 104), [(np.clip(img + .5, 0, 1), (208, 197, 132), .62), (np.clip(.35 - img, 0, 1), (132, 120, 68), .7), (knots, (118, 100, 58), .5), (thread, (222, 214, 164), .5)])


def palmette(a, x, y, s, flip=1, tone=230):
    """The big motif of a damask: a palmette over a fan of acanthus, volutes at its foot, a crown at its head. flip -1 hangs it down."""
    A = lambda b: b if flip > 0 else -b
    P = lambda px, py: (x + px * s, y + py * s * flip)
    for sd in (-1, 1):                                                              # long acanthus round the outside
        for k, (bx, by, ang, ln, wd) in enumerate(((20, 120, .22, 120, 40), (34, 78, .55, 118, 42), (40, 30, .95, 104, 40), (34, -14, 1.35, 82, 32))):
            b = -np.pi / 2 + sd * (np.pi / 2 - ang) * -1 if False else -np.pi / 2 + sd * (1.45 - ang)
            a.leaf(*P(sd * bx, by), A(b), ln * s, wd * s, tone * (.72 + .07 * k), bend=-sd * .22 * flip, tip=.72)
        a.scroll(*P(sd * 16, 146), A(-np.pi / 2 + sd * 1.1), 25 * s, sd * flip, 8 * s, tone)
        a.scroll(*P(sd * 56, 168), A(-np.pi / 2 + sd * 2.2), 17 * s, -sd * flip, 6 * s, tone * .9)
    for k in range(-4, 5):                                                          # the palmette's own fingers
        b = -np.pi / 2 + k * .27
        a.leaf(*P(math.cos(b) * 12, -10 + math.sin(b) * 12), A(b), (132 - 7 * k * k) * s, 27 * s, tone * (1 if k % 2 == 0 else .8), bend=.10 * np.sign(k) * flip, tip=1.35)
    a.dot(*P(0, 0), 27 * s, 25); a.dot(*P(0, 0), 23 * s, tone); a.dot(*P(0, 0), 15 * s, 40)
    for k in range(7):
        b = k * 2 * np.pi / 7 - np.pi / 2
        a.dot(*P(math.cos(b) * 9, math.sin(b) * 9), 4 * s, tone)
    a.line(np.array([P(0, 30), P(0, 176)]), 9 * s, 5 * s, tone)
    for k in range(5):
        a.dot(*P(0, 48 + k * 25), (8 - k * .8) * s, 40); a.dot(*P(0, 48 + k * 25), (5.5 - k * .6) * s, tone)
    for k in (-1, 0, 1):
        a.leaf(*P(k * 7, -150), A(-np.pi / 2 + k * .62), 40 * s, 15 * s, tone * .9, vein=False, bend=0)
    a.dot(*P(0, -152), 7 * s, tone)


def ogee(a, cx, cy, w, h, wd, tone):
    """The pointed-oval frame round a motif, half as wide as w and as high as h, of ribbon with a bead line inside it."""
    t = np.linspace(-1, 1, 61)
    for s in (-1, 1):
        x = cx + s * w * (.5 + .5 * np.cos(t * np.pi)) 
        p = np.stack([x, cy + t * h], 1)
        a.line(p, wd, tone=tone); a.line(p, wd * .42, tone=35); a.line(p, wd * .14, tone=tone)
        for i in range(3, 58, 3):
            q = p[i] - np.array([s * wd * 1.25, 0])
            a.dot(q[0], q[1], wd * .2, tone * .85)


def damask():
    a, frame = Ink(), Ink()
    for c in range(2):
        for r in range(2):
            x, y = 256 + c * 512, 256 + r * 512 + 256 * (c % 2)
            ogee(frame, x, y, 256, 256, 13, 215)
            palmette(a, x, y - 4, .92)
    engraved = .66 + .34 * hatch(8, 0, 1)
    save("_damask", (196, 184, 114), [(np.ones((1024, 1024)) * hatch(4, 0, 1), (188, 176, 106), .4), (frame.get(), (160, 146, 80), .55), (a.get() * engraved, (152, 138, 72), .68)])


def argyle():
    a = Ink()
    u, v = (xx / 256 + yy / 341.3333), (xx / 256 - yy / 341.3333)
    fu, fv = u % 1, v % 1
    one = ((np.floor(u) + np.floor(v)) % 2 == 0).astype(float)
    knit = .5 + .5 * np.sin((xx / 8 + np.abs((yy / 8) % 2 - 1) * .5) * 2 * np.pi)      # the look of a knitted stitch
    rib = hatch(8, 1, .75)
    edge = np.minimum(np.minimum(fu, 1 - fu), np.minimum(fv, 1 - fv))
    rim = np.exp(-((edge - .035) / .010) ** 2)
    lu, lv = np.abs((u + .5) % 1 - .5), np.abs((v + .5) % 1 - .5)
    cross = np.minimum(np.abs(fu - .5), np.abs(fv - .5))
    stitch = np.exp(-(cross / .010) ** 2) * (np.sin(yy * 2 * np.pi / 21.3333) > -.1)
    for r in range(6):
        for c in range(4):
            x, y = c * 256 + 128 * (r % 2), r * 1024 / 6 + 1024 / 12 * 0
            for k in range(4): a.leaf(x, y, k * np.pi / 2, 13, 7, 235, vein=False, bend=0, tip=1.2)
            a.dot(x, y, 2.4, 30)
    save("_argyle", (194, 182, 114), [(one * (.62 + .38 * knit), (172, 160, 92), .62), ((1 - one) * rib, (204, 193, 128), .5), (rim, (156, 143, 80), .42), (stitch, (142, 128, 70), .42), (a.get(), (134, 120, 64), .6)])


def pinstripe():
    a, cord = Ink(), Ink()
    P = 256
    for c in range(4):
        x = c * P + 40
        for off, w in ((0, 9), (12, 2), (18, 1.2), (72, 1.4), (84, 4), (96, 1.4), (146, 1.2), (152, 2), (164, 9)):
            a.line([(x + off, -8), (x + off, 1032)], w, tone=225)
        for y in range(0, 1024, 16):                                             # a twisted cord between each pair of groups
            for cx in (x + 206,):
                cord.leaf(cx - 5, y + 13, -.72, 14, 7.5, 235, vein=False, bend=0, tip=1.)
        for off in (196.5, 215.5):
            cord.line([(x + off, -8), (x + off, 1032)], 1.2, tone=190)
    silk = hatch(4, 1, 0)
    save("_pinstripe", (200, 186, 114), [(silk, (192, 177, 104), .4), (a.get(), (152, 137, 72), .62), (cord.get(), (146, 130, 68), .62)])


def trellis():
    lath, a, b = Ink(), Ink(), Ink()
    rng = np.random.default_rng(35)
    P, Q = 256, 256
    for c in range(5):
        for r in range(5):
            x, y = c * P, r * Q
            for s in (-1, 1):                                                       # bowed laths from crossing to crossing, over and under
                t = np.linspace(0, 1, 26)
                for (x0, y0, x1, y1) in ((x, y, x + s * P / 2, y + Q / 2),):
                    p = np.stack([x0 + (x1 - x0) * t, y0 + (y1 - y0) * (t + .11 * np.sin(2 * np.pi * t))], 1)
                    lath.line(p, 13, tone=215); lath.line(p, 8, tone=95); lath.line(p + (1.5, -1.5), 1.6, tone=215)
                    q = p.copy(); q[:, 0] += s * P / 2; q[:, 1] += Q / 2
                    q[:, 0] = x + s * P / 2 + (x - (x + s * P / 2)) * t
                    lath.line(q, 13, tone=215); lath.line(q, 8, tone=95); lath.line(q + (1.5, -1.5), 1.6, tone=215)
    for c in range(4):
        for r in range(4):
            for ox, oy in ((0, 0), (P / 2, Q / 2)):
                x, y = c * P + ox, r * Q + oy
                lath.dot(x, y, 15, 25); a.daisy(x, y, 17, 8, 0)
                ex, ey = x, y + Q / 2                                                  # the opening under it, with a sprig growing up in it
                for s in (-1, 0, 1):
                    st = curve((ex, ey + 44), (ex + s * 12, ey + 14), (ex + s * 25, ey - 22 - 14 * (s == 0)))
                    b.line(st, 2.4, 1.3, 205)
                    for i in (12, 24, 36):
                        for q in (-1, 1):
                            b.leaf(*st[i], -np.pi / 2 + s * .35 + q * .85, 18, 8, rng.uniform(170, 235), vein=False, bend=-q * .15)
                    a.dot(*st[-1], 5.4, 220); a.dot(st[-1][0] + 1.5, st[-1][1] - 1.5, 2, 70)
    save("_trellis", (192, 182, 110), [(lath.get(), (154, 142, 78), .52), (b.get(), (128, 128, 74), .55), (a.get(), (150, 118, 72), .58)])


def diamond():
    a, l = Ink(), Ink()
    P = 256
    for c in range(-1, 5):
        for k in (-7, 0, 7):
            l.line([(c * P + k * 1.4, -8 * 0), (c * P + k * 1.4 + 1024, 1024)], 2.6 if k else 5, tone=210 if k == 0 else 170)
            l.line([(c * P + k * 1.4 + 1024, 0), (c * P + k * 1.4, 1024)], 2.6 if k else 5, tone=210 if k == 0 else 170)
    for c in range(-3, 0):
        for k in (-7, 0, 7):
            l.line([(c * P + k * 1.4, 0), (c * P + k * 1.4 + 1024, 1024)], 2.6 if k else 5, tone=210 if k == 0 else 170)
            l.line([(c * P + k * 1.4 + 1024, 0), (c * P + k * 1.4, 1024)], 2.6 if k else 5, tone=210 if k == 0 else 170)
    for c in range(4):
        for r in range(4):
            for ox, oy in ((0, 0), (P / 2, P / 2)):
                x, y = c * P + ox, r * P + oy
                l.dot(x, y, 11, 25); a.dot(x, y, 8, 225); a.dot(x, y, 4, 60)                    # a stud at each crossing
                fx, fy = x + P / 2, y                                                               # and a lily in each diamond
                a.leaf(fx, fy + 14, -np.pi / 2, 62, 23, 235, bend=0, tip=.8)
                for s in (-1, 1):
                    a.leaf(fx + s * 5, fy + 14, -np.pi / 2 + s * .62, 47, 15, 210, bend=s * .42, tip=.8)
                    a.leaf(fx + s * 3, fy + 20, np.pi / 2 - s * .7, 22, 9, 200, vein=False, bend=-s * .25)
                    a.scroll(fx + s * 24, fy - 26, -np.pi / 2 + s * .4, 9, s, 4, 210, .9)
                a.line([(fx - 15, fy + 16), (fx + 15, fy + 16)], 6, tone=230); a.leaf(fx, fy + 20, np.pi / 2, 30, 11, 225, vein=False, bend=0)
    save("_diamond", (172, 176, 92), [(hatch(5.12, .5, .5), (165, 169, 85), .4), (l.get(), (130, 138, 64), .5), (a.get(), (124, 131, 60), .58)])


def leaves():
    rng = np.random.default_rng(36)
    far, near, stem = Ink(), Ink(), Ink()
    for layer, count, s0, tone in ((far, 9, 1.0, 190), (near, 8, 1.35, 240)):
        put = []
        for _ in range(4000):
            x, y = rng.uniform(0, 1024, 2)
            if len(put) < count and all(math.hypot((x - a + 512) % 1024 - 512, (y - b + 512) % 1024 - 512) > 250 for a, b in put): put.append((x, y))
        for x, y in put:                                                             # a willow twig, hanging and swept to one side
            a, bow = np.pi / 2 + rng.uniform(-.75, .75), rng.choice([-1, 1])
            L = 200 * s0
            p = curve((x - math.cos(a) * L / 2, y - math.sin(a) * L / 2), (x + bow * 14, y), (x + math.cos(a + bow * .3) * L / 2, y + math.sin(a + bow * .3) * L / 2))
            stem.line(p, 3.4 * s0, 1.2, 200)
            for i in range(3, len(p) - 1, 5):
                t = p[i + 1] - p[i]; b = math.atan2(t[1], t[0]); q = 1 if i // 5 % 2 else -1
                k = math.sin(np.pi * (i + 6) / (len(p) + 10))
                layer.leaf(*p[i], b + q * rng.uniform(.42, .7), 66 * s0 * k, 15 * s0 * k + 3, tone * rng.uniform(.8, 1), bend=-q * .16, tip=.7)
            layer.leaf(*p[-1], b, 42 * s0, 11 * s0, tone, bend=0)
    save("_leaf", (228, 219, 191), [(far.get(), (206, 196, 164), .72), (stem.get(), (184, 170, 134), .5), (near.get(), (188, 176, 138), .66)])


def gilt(name, base, ink, dark, shine):
    """Upright bands of strapwork: urns of acanthus one over another, linked by scrolls, between beaded ribbons."""
    a, r = Ink(), Ink()
    for c in range(2):
        cx = 256 + c * 512
        for k in range(2):
            y = k * 512 + (256 if c else 0) + 180
            palmette(a, cx, y, .80)
            palmette(a, cx, y + 256, .40, -1)
            for s in (-1, 1):
                p = curve((cx + s * 14, y + 170), (cx + s * 96, y + 192), (cx + s * 128, y + 252), (cx + s * 92, y + 316), (cx + s * 20, y + 340))
                a.line(p, 9, tone=225); a.line(p, 3, tone=60)
                for i in range(10, len(p) - 8, 14):
                    t = p[i + 1] - p[i]
                    a.leaf(*p[i], math.atan2(t[1], t[0]) - s * .8, 36, 15, 215, bend=s * .2)
        e = cx + 256
        t = np.arange(-20, 1045, 6.)
        for s in (-1, 1):
            r.line(np.stack([e + s * 15 * np.sin(t / 128 * 2 * np.pi), t], 1), 5, tone=225)
        for k in range(16):
            r.dot(e, k * 64 + 32, 7, 230); r.dot(e, k * 64 + 32, 3, 60)
        for off in (-30, 30):
            r.line([(e + off, -8), (e + off, 1032)], 2.6, tone=215)
    m, q = a.get(), r.get()
    shadow = np.roll(np.maximum(m, q), (3, 3), (0, 1))
    save(name, base, [(shadow, dark, .26), (q, ink, .62), (m * (.72 + .28 * hatch(6, 0, 1)), ink, .72), (np.clip(m - np.roll(m, (3, 2), (0, 1)), 0, 1), shine, .5)])


if __name__ == "__main__":
    classic(); stained(); dots(); floral(); floral_stripe(); grasscloth(); damask(); argyle(); pinstripe(); trellis(); diamond(); leaves()
    gilt("_gilt", (226, 209, 160), (190, 154, 82), (150, 122, 70), (240, 222, 164))
    gilt("_silver", (198, 200, 200), (158, 162, 166), (124, 128, 132), (222, 224, 224))
