#!/usr/bin/env python3
"""The furniture of Level 0's furnished rooms, built again from its real parts (28 Dec: "Yes, redo all the furnished room pieces too"): the piano room, the
dining room, the store room, the lounge, the study, the waiting and conference rooms, their mannequins, pictures and door casings. All old and used.

It writes over the simple models of make_level0_home.py (blockstates, names, recipes and loot stay there); run it after that and after make_level0_things.py:

    PYTHONPATH=tools python3 tools/make_level0_furniture.py
"""
import math

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

import make_level0_things as T
from make_level0_things import B, C, D, FONT, clouds, flat, grime, img, matrix, metal, noise, over, pull, put, rng, rod, save, tilted, turned

TEX = T.R + "textures/block/"


def lathe(x, z, t, parts, sides=8):
    """A turned leg or post: (from, to, radius) up its length."""
    out = []
    for k, (a, b, r) in enumerate(parts): out += C("y", x, z, r, t, a, b, sides)
    return out


def egg(x, y, z, r, h, t, n=5, sides=8, sq=1.0):
    out = []
    for k in range(n):
        a, b = -1 + 2 * k / n, -1 + 2 * (k + 1) / n; m = (a + b) / 2
        out += C("y", x, z, r * math.sqrt(max(.05, 1 - m * m)), t, y + a * h, y + b * h, sides)
    return out


# ------------------------------------------------------------------------------------------------ materials
def wood(col, vary=.12, scars=8, rings=0, n=128):
    """Varnished boards: long grain along x, a darker knot or two, scratches, and dirt where hands and feet don't reach."""
    g = np.asarray(Image.fromarray((noise(64, 5) * 255).astype("uint8")).resize((n, n), Image.BICUBIC), float) / 255
    y, x = np.mgrid[0:n, 0:n]
    gr = np.sin((y + g * 30 + 4 * np.sin(x / 34)) * .55) * .5 + np.sin((y + g * 44) * 2.1) * .3 + rng.normal(0, .12, (n, 1))
    a = np.array(col, float) * (1 + gr * vary + rng.normal(0, .018, (n, n)))[..., None]
    if rings:
        for _ in range(rings):
            r = np.hypot(x - rng.uniform(20, 108), y - rng.uniform(20, 108)); a = over(a, np.clip(1 - np.abs(r - rng.uniform(9, 13)) / 1.6, 0, 1) * .4, [c * .45 for c in col])
    im = img(a); d = ImageDraw.Draw(im)
    for _ in range(scars):
        p, q, an, ln = *rng.uniform(0, n, 2), rng.normal(.2, .5), rng.uniform(5, 28)
        d.line([(p, q), (p + ln * math.cos(an), q + ln * math.sin(an))], fill=tuple(int(min(255, c * (1.35 if rng.random() < .5 else .6))) for c in col))
    return grime(im, .28, (40, 28, 18))


def cloth(col, weave=.12, worn=.35, stain=(60, 40, 30)):
    y, x = np.mgrid[0:64, 0:64]
    a = flat(col, 64, .16, 5) * (1 - weave * ((x + y) % 2) - weave * .4 * ((x // 2) % 2))[..., None]
    a = over(a, np.clip(clouds(64, 5) * 1.9 - 1.0, 0, 1) * worn, [min(255, c * 1.5 + 24) for c in col])
    return over(a, np.clip(clouds(64, 4) * 1.8 - .95, 0, 1) * .55, stain)


def materials():
    for n, c, k in (("w_oak", (150, 100, 56), 1), ("w_dark", (88, 52, 32), 0), ("w_red", (112, 56, 32), 0), ("w_pale", (170, 140, 98), 0), ("w_grey", (128, 112, 92), 0)): save(n, wood(c, rings=k))
    a = wood((34, 30, 31), .10, 14); save("w_ebony", a)
    for n, c in (("c_red", (132, 32, 36)), ("c_red_dark", (92, 22, 27)), ("c_navy", (44, 58, 96)), ("c_vinyl", (70, 104, 100))): save(n, cloth(c, .03 if n == "c_vinyl" else .10))
    save("plaster", grime(flat((206, 192, 162), 64, .12, 4), .45)); save("plaster_dark", grime(flat((150, 136, 110), 64, .16, 4), .5))
    save("mint", grime(flat((168, 202, 184), 64, .08, 4), .4, (96, 88, 60)))
    for n, c in (("patch_a", (146, 98, 58)), ("patch_b", (112, 126, 92)), ("patch_c", (168, 72, 56)), ("patch_d", (208, 190, 146))): save(n, wood(c, .10, 10, 0, 64))
    save("gilt", grime(metal((178, 142, 62), 64, .25, .2, False), .5, (52, 36, 18)))
    save("skin", grime(flat((214, 194, 166), 64, .07, 3), .35, (120, 88, 58))); save("skin_joint", grime(flat((150, 124, 96), 64, .1, 3), .4))
    save("candle", flat((236, 226, 196), 64, .05, 3)); fl = np.ones((16, 16, 3)) * (255, 226, 150); fl[8:] = (255, 190, 92); save("flame", fl)
    save("iron_rust", over(metal((74, 66, 62), 64, .3, .2, False), np.clip(clouds(64, 5) * 1.9 - .8, 0, 1) * .7, (124, 68, 38)))
    # a woven basket
    y, x = np.mgrid[0:64, 0:64]; up = ((x // 8 + y // 6) % 2) * 1.
    a = np.array((156, 116, 66.)) * (.62 + .42 * np.where(up > 0, np.sin((x % 8 + .5) * np.pi / 8), np.sin((y % 6 + .5) * np.pi / 6)) + .10 * up)[..., None] * (1 + rng.normal(0, .05, (64, 64)))[..., None]; save("wicker", grime(a, .4))
    # barrel staves
    a = wood((126, 88, 54), .1, 5, 0, 64); a = np.asarray(a).transpose(1, 0, 2).copy(); a[:, ::8] *= .4; a[:, 1::8] *= 1.12; save("staves", a)
    # tyre: the tread's blocks, and the wall with its ribs
    a = flat((40, 39, 40), 64, .14, 4); a[:, ::8] *= .35; a[(y + (x // 8 % 2) * 5) % 10 < 2] *= .4; save("tread", over(a, np.clip(clouds(64, 4) * 1.7 - .8, 0, 1) * .5, (112, 98, 78)))
    # bricks and soot
    a = flat((142, 78, 58), 64, .3, 5); row = y // 8
    a *= (1 + .18 * np.sin(row * 5.1 + ((x + (row % 2) * 8) // 16) * 3.7))[..., None]; a[(y % 8 == 0) | ((x + (row % 2) * 8) % 16 == 0)] = (150, 140, 122); save("brick", grime(a, .4, (40, 32, 28)))
    save("brick_soot", over(a, np.full((64, 64), .72), (22, 18, 17)))
    a = np.ones((64, 64, 3)) * (26, 18, 15); c = clouds(64, 9); a = over(a, np.clip(c * 3 - 1.35, 0, 1), (224, 84, 24)); a = over(a, np.clip(c * 4 - 2.5, 0, 1), (255, 206, 104)); save("embers", a)
    save("coals", over(flat((44, 38, 36), 64, .3, 6), np.clip(clouds(64, 6) * 3 - 1.7, 0, 1) * .9, (210, 76, 26)))


# ------------------------------------------------------------------------------------------------ pictures
def spines():
    """Sixteen books, eight across and two down; no titles that are anyone's, only bands and worn gilt."""
    im = Image.new("RGB", (128, 128)); d = ImageDraw.Draw(im)
    cols = [(96, 34, 32), (44, 62, 48), (38, 46, 74), (128, 98, 56), (70, 44, 30), (150, 138, 110), (58, 58, 60), (112, 58, 40), (40, 70, 72), (138, 116, 74), (84, 26, 40), (60, 50, 78), (100, 104, 92), (52, 36, 28), (160, 70, 44), (30, 40, 36)]
    for k, c in enumerate(cols):
        x, y = k % 8 * 16, k // 8 * 64; d.rectangle([x, y, x + 15, y + 63], fill=c); g = (178, 148, 84) if k % 3 else (206, 196, 170)
        for b in ((6, 8), (18, 19), (46, 47), (54, 56)): d.rectangle([x, y + b[0], x + 15, y + b[1]], fill=tuple(int(v * .7) for v in c) if b[0] == 18 else g)
        if k % 2: d.rectangle([x + 4, y + 24, x + 11, y + 40], fill=g); [d.line([(x + 5, y + q), (x + 10, y + q)], fill=tuple(int(v * .5) for v in c)) for q in (27, 30, 33, 37)]
        d.line([(x, y), (x, y + 63)], fill=tuple(int(v * .5) for v in c)); d.line([(x + 6, y), (x + 6, y + 63)], fill=tuple(int(v * 1.25) for v in c))
    save("spines", grime(im, .22)); a = flat((206, 194, 162), 64, .08, 4); a[::3] *= .82; save("pages", a)


def canvas(kind, n=128):
    """Six small oil paintings of ours, made with a loaded brush, then left for sixty years."""
    s = 4; N = n * s; im = Image.new("RGB", (N, N), (120, 104, 78)); d = ImageDraw.Draw(im); q = np.random.default_rng(40 + kind); mixc = lambda a, b, t: tuple(int(p + (r - p) * t) for p, r in zip(a, b))
    def dabs(m, xf, yf, cf, w, h, a=0.):
        for _ in range(m):
            x, y = xf(), yf(); c = cf(x, y); j = q.normal(0, 9); an = a + q.normal(0, .25); L = q.uniform(.5, 1.4) * w
            d.line([(x - L * math.cos(an), y - L * math.sin(an)), (x + L * math.cos(an), y + L * math.sin(an))], fill=tuple(int(np.clip(v + j, 0, 255)) for v in c), width=int(h * q.uniform(.6, 1.3)))
    U = lambda a, b: (lambda: q.uniform(a, b) * N)
    if kind == 0:                                                                       # hills under a low sun
        dabs(1500, U(0, 1), U(0, .62), lambda x, y: mixc((116, 138, 150), (222, 190, 132), y / N / .62), 34, 16)
        d.ellipse([.70 * N, .22 * N, .82 * N, .34 * N], fill=(244, 222, 158))
        for k, (h, c, c2) in enumerate((((.56), (112, 126, 112), (138, 142, 112)), (.66, (92, 106, 64), (140, 128, 66)), (.80, (58, 72, 40), (96, 92, 44)))):
            dabs(1100, U(0, 1), U(h - .06, 1), lambda x, y, h=h, c=c, c2=c2, k=k: mixc(c, c2, q.random()) if y > (h + .05 * math.sin(x / N * (5 + k * 2) + k * 2)) * N else im.getpixel((int(np.clip(x, 0, N - 1)), int(np.clip(y, 0, N - 1)))), 20, 11, .1)
    elif kind == 1:                                                                     # somebody, with no face left to speak of
        dabs(1600, U(0, 1), U(0, 1), lambda x, y: mixc((30, 22, 17), (70, 50, 32), max(0, 1 - math.hypot(x / N - .3, y / N - .3) * 1.6)), 30, 20, .8)
        d.polygon([(.12 * N, N), (.24 * N, .72 * N), (.42 * N, .62 * N), (.58 * N, .62 * N), (.78 * N, .72 * N), (.9 * N, N)], fill=(24, 22, 25)); d.polygon([(.43 * N, .62 * N), (.57 * N, .62 * N), (.5 * N, .82 * N)], fill=(188, 178, 154))
        d.ellipse([.36 * N, .20 * N, .64 * N, .60 * N], fill=(172, 134, 100)); d.pieslice([.33 * N, .14 * N, .67 * N, .50 * N], 170, 370, fill=(40, 28, 22))
        dabs(420, U(.38, .62), U(.30, .58), lambda x, y: mixc((196, 156, 118), (110, 76, 54), np.clip((x / N - .40) * 4, 0, 1)), 13, 12, 1.2)
    elif kind == 2:                                                                     # one boat, going away
        dabs(1300, U(0, 1), U(0, .55), lambda x, y: mixc((88, 100, 108), (188, 178, 152), (y / N / .55) ** 1.5), 36, 18, .1)
        dabs(1700, U(0, 1), U(.54, 1), lambda x, y: mixc((112, 126, 122), (36, 56, 66), (y / N - .54) / .46), 30, 9)
        d.polygon([(.37 * N, .30 * N), (.37 * N, .55 * N), (.53 * N, .55 * N)], fill=(208, 194, 158)); d.line([(.365 * N, .27 * N), (.365 * N, .60 * N)], fill=(50, 38, 30), width=5); d.polygon([(.28 * N, .57 * N), (.56 * N, .57 * N), (.50 * N, .62 * N), (.33 * N, .62 * N)], fill=(60, 40, 30))
        dabs(160, U(.30, .55), U(.62, .78), lambda x, y: (170, 162, 138), 15, 5)
    elif kind == 3:                                                                     # shapes
        dabs(1500, U(0, 1), U(0, 1), lambda x, y: mixc((206, 192, 158), (182, 166, 128), q.random()), 26, 22, .6)
        for x0, y0, x1, y1, c in ((.05, .06, .47, .54, (158, 52, 42)), (.40, .40, .86, .86, (42, 62, 96)), (.06, .64, .33, .93, (196, 150, 58)), (.62, .08, .92, .30, (74, 86, 66))): d.rectangle([x0 * N, y0 * N, x1 * N, y1 * N], fill=c); dabs(460, U(x0, x1), U(y0, y1), lambda x, y, c=c: mixc(c, (190, 176, 140), q.random() * .22), 11, 16, .1)
        d.line([(.56 * N, .02 * N), (.62 * N, .97 * N)], fill=(28, 24, 22), width=9)
    elif kind == 4:                                                                     # fruit, a jug, a dark table
        dabs(1300, U(0, 1), U(0, .7), lambda x, y: mixc((82, 66, 46), (40, 32, 26), x / N), 30, 20, .7); dabs(800, U(0, 1), U(.68, 1), lambda x, y: mixc((122, 80, 46), (62, 40, 26), (y / N - .68) * 3), 40, 12)
        d.polygon([(.66 * N, .30 * N), (.80 * N, .30 * N), (.78 * N, .42 * N), (.88 * N, .60 * N), (.84 * N, .76 * N), (.62 * N, .76 * N), (.58 * N, .60 * N), (.68 * N, .42 * N)], fill=(74, 98, 104)); d.arc([.80 * N, .36 * N, .96 * N, .58 * N], -90, 90, fill=(60, 80, 86), width=12)
        for cx, cy, r, c in ((.30, .66, .12, (156, 44, 34)), (.46, .70, .11, (186, 146, 56)), (.38, .56, .10, (122, 116, 48))):
            d.ellipse([(cx - r) * N, (cy - r) * N, (cx + r) * N, (cy + r) * N], fill=tuple(int(v * .6) for v in c)); dabs(150, lambda cx=cx, r=r: (cx - r * .15 + q.normal(0, r * .34)) * N, lambda cy=cy, r=r: (cy - r * .2 + q.normal(0, r * .34)) * N, lambda x, y, c=c: c, 9, 9, .9)
            d.ellipse([(cx - r * .5) * N, (cy - r * .6) * N, (cx - r * .25) * N, (cy - r * .38) * N], fill=(232, 214, 180))
        dabs(90, U(.63, .69), U(.48, .72), lambda x, y: (128, 150, 150), 8, 8, 1.5)
    else:                                                                               # black trees, and what is behind them
        dabs(1700, U(0, 1), U(0, .85), lambda x, y: mixc((216, 128, 56), (104, 34, 30), min(1, math.hypot(x / N - .5, y / N - .58) * 1.7)), 30, 15)
        d.ellipse([.40 * N, .46 * N, .60 * N, .66 * N], fill=(250, 208, 120)); dabs(700, U(0, 1), U(.80, 1), lambda x, y: (30, 20, 19), 30, 16)
        def tree(x, y, L, an, w):
            if L < 9: return
            x2, y2 = x + L * math.cos(an), y - L * math.sin(an); d.line([(x, y), (x2, y2)], fill=(24, 16, 16), width=max(2, int(w)))
            for k in range(2 + (q.random() < .4)): tree(x2, y2, L * q.uniform(.62, .8), an + q.normal(0, .5), w * .66)
        for x, L in ((.16, 90), (.32, 66), (.84, 100), (.70, 56)): tree(x * N, .86 * N, L, 1.57, 15)
    a = np.asarray(im.resize((n, n), Image.LANCZOS), float); y, x = np.mgrid[0:n, 0:n]
    a = a * (1 + .035 * ((x + y) % 2) - .03 * (x % 2))[..., None]; a = over(a, np.full((n, n), .16), (150, 112, 44))                                   # the canvas, and varnish gone brown
    c = np.abs(clouds(128, 14)[:n, :n] - .5); a = over(a, np.clip(1 - c * 60, 0, 1) * .30, (44, 32, 22)); save(f"art_{kind}", grime(a, .35, (40, 28, 16)))


def pictures():
    spines()
    for k in range(6): canvas(k)
    # the piano's white keys, some gone yellow; the safe's dial; papers; a rug; monitors; the paper label on a rack; glass
    im = Image.new("RGB", (140, 32), (226, 216, 184)); d = ImageDraw.Draw(im)
    for k in range(28): v = int(rng.integers(-16, 8)); d.rectangle([k * 5, 0, k * 5 + 4, 31], fill=(224 + v, 212 + v, 176 + v)); d.line([(k * 5, 0), (k * 5, 31)], fill=(70, 60, 48))
    save("keys", im)
    def dial(d, s):
        d.rectangle([0, 0, 64 * s, 64 * s], fill=(52, 54, 58)); d.ellipse([3 * s, 3 * s, 61 * s, 61 * s], fill=(30, 30, 32))
        for k in range(40): a = k * math.tau / 40; r = 20 if k % 5 else 17; d.line([(32 * s + 26 * s * math.cos(a), 32 * s + 26 * s * math.sin(a)), (32 * s + r * s * math.cos(a), 32 * s + r * s * math.sin(a))], fill=(214, 206, 180), width=s)
        d.ellipse([18 * s, 18 * s, 46 * s, 46 * s], fill=(142, 140, 132)); d.line([(32 * s, 32 * s), (32 * s, 5 * s)], fill=(168, 40, 32), width=2 * s)
    save("dial", grime(T.big(dial, 64, 64), .2))
    #                                                                                 # loose sheets, written on in a hand nobody can read
    a = flat((196, 184, 150), 64, .1, 4); im = img(a).resize((64, 64)); d = ImageDraw.Draw(im)
    for y in range(8, 58, 5):
        x = 6
        while x < 54: L = int(rng.integers(3, 9)); d.line([(x, y + int(rng.integers(-1, 2))), (x + L, y + int(rng.integers(-1, 2)))], fill=(70, 62, 84)); x += L + 3
    save("sheet", im)
    N = 256; im = Image.new("RGB", (N, N), (92, 30, 32)); d = ImageDraw.Draw(im)                                                                       # the rug
    for k, c in ((6, (196, 172, 120)), (12, (38, 42, 66)), (34, (196, 172, 120)), (38, (112, 38, 36)), (56, (38, 42, 66)), (60, (112, 38, 36))): d.rectangle([k, k, N - 1 - k, N - 1 - k], fill=c)
    for k in range(11):
        for p in ((23 + k * 21, 23), (23 + k * 21, N - 24), (23, 23 + k * 21), (N - 24, 23 + k * 21)): x, y = p; d.polygon([(x - 7, y), (x, y - 7), (x + 7, y), (x, y + 7)], fill=(176, 142, 82) if k % 2 else (142, 52, 42)); d.ellipse([x - 2, y - 2, x + 2, y + 2], fill=(38, 42, 66))
    for r, c in ((58, (196, 172, 120)), (52, (38, 42, 66)), (36, (164, 122, 70)), (28, (120, 40, 38)), (12, (206, 184, 134))): d.polygon([(128 - r, 128), (128, 128 - r), (128 + r, 128), (128, 128 + r)], fill=c)
    for x, y in ((80, 80), (176, 80), (80, 176), (176, 176)): d.polygon([(x - 12, y), (x, y - 12), (x + 12, y), (x, y + 12)], fill=(176, 142, 82)); d.polygon([(x - 6, y), (x, y - 6), (x + 6, y), (x, y + 6)], fill=(38, 42, 66))
    a = np.asarray(im.resize((128, 128), Image.LANCZOS), float); y, x = np.mgrid[0:128, 0:128]; a = a * (1 - .10 * (y % 2) - .05 * (x % 2) + rng.normal(0, .04, (128, 128)))[..., None]
    wear = np.asarray(img(np.repeat((clouds(64, 4) * 255)[..., None], 3, 2)).resize((128, 128), Image.BICUBIC), float)[..., 0] / 255
    save("rug", over(over(a, np.clip(wear * 2 - 1.0, 0, 1) * .55, (150, 126, 96)), np.clip(.9 - wear * 2.2, 0, 1) * .5, (44, 30, 24)))
    laid_rug()
    for k in range(4):                                                                                                                                  # four little screens: snow, bars rolling, an empty corridor, nothing
        y, x = np.mgrid[0:48, 0:64]
        if k == 0: v = rng.uniform(20, 170, (48, 64))
        elif k == 1: v = 60 + 60 * (np.sin(y * .5) > .4) + rng.uniform(0, 40, (48, 64))
        elif k == 2: r = np.maximum(np.abs(x - 32) / 32, np.abs(y - 22) / 24); v = 26 + 110 * r + 60 * ((y < 8) & (np.abs(x - 32) < 9)) + rng.uniform(0, 26, (48, 64)); v[(np.abs(np.abs(x - 32) - np.abs(y - 22) * 1.33) < .9)] *= .5; v[r < .22] = 8
        else: v = 10 + rng.uniform(0, 6, (48, 64))
        v = v * (1 - .22 * (y % 2)); save(f"screen_{k}", np.stack([v * .82, v * 1.0, v * .92], -1))


def laid_rug():
    """A rug three blocks by three for LaidRug.java, which cuts it up to fit any size: border all round, and a field that repeats every block."""
    s = 2; b = 64 * s; N = 3 * b; navy, gold, red, sand = (38, 42, 66), (182, 150, 92), (112, 36, 36), (196, 172, 120); im = Image.new("RGB", (N, N), red); d = ImageDraw.Draw(im)
    dia = lambda x, y, r, c: d.polygon([(x - r, y), (x, y - r), (x + r, y), (x, y + r)], fill=c)
    for i in range(3):
        for j in range(3):
            x, y = (i + .5) * b, (j + .5) * b
            for r, c in ((46, sand), (43, navy), (31, (158, 116, 68)), (25, red), (11, sand), (6, navy)): dia(x, y, r * s * .66, c)
            for p, q in ((0, 0), (b, 0), (0, b), (b, b)): X, Y = i * b + p, j * b + q; dia(X, Y, 15 * s, gold); dia(X, Y, 11 * s, navy); dia(X, Y, 4 * s, (158, 52, 42))
            for p, q in ((.5, 0), (0, .5), (.5, 1), (1, .5)): dia((i + p) * b, (j + q) * b, 5 * s, sand); dia((i + p) * b, (j + q) * b, 3 * s, red)
    w = 21 * s
    for k, c in ((0, red), (2 * s, sand), (3 * s, navy), (w - 3 * s, sand), (w - 2 * s, red)):
        for q in ((k, k, N - 1 - k, w - 1), (k, N - w, N - 1 - k, N - 1 - k), (k, k, w - 1, N - 1 - k), (N - w, k, N - 1 - k, N - 1 - k)): d.rectangle(q, fill=c) if k < w - 3 * s else None
    for k, c in ((w - 3 * s, sand), (w - 2 * s, red)): d.rectangle([k, k, N - 1 - k, N - 1 - k], outline=c, width=2 * s if c == red else s)
    m = 10.5 * s
    for k in range(12):                                                                              # four to a block, so that any length of it joins up
        t = (k + .5) * 16 * s
        for x, y in ((t, m), (t, N - m), (m, t), (N - m, t)):
            if (k in (0, 11)) and (x, y) in ((t, m), (t, N - m)): continue
            dia(x, y, 6 * s, gold if k % 2 else (150, 54, 42)); dia(x, y, 2.4 * s, navy)
    a = np.asarray(im.resize((192, 192), Image.LANCZOS), float); y, x = np.mgrid[0:192, 0:192]; a = a * (1 - .10 * (y % 2) - .05 * (x % 2) + rng.normal(0, .045, (192, 192)))[..., None]
    c = np.tile(clouds(64, 4), (3, 3)); a = over(a, np.clip(c * 2 - 1.05, 0, 1) * .42, (150, 126, 96)); save("rug_laid", over(a, np.clip(.85 - c * 2.2, 0, 1) * .45, (44, 30, 24)))


def window():
    """Old leaded glass: small green-white panes, each a little different, bubbles, the lead dull and lumpy between."""
    n = 128; y, x = np.mgrid[0:n, 0:n]; a = np.zeros((n, n, 4)); base = np.array((174, 204, 176.)); u, v = (x + y) // 32, (x - y) // 32
    tint = np.sin(u % 4 * 2.3 + v % 4 * 4.1); a[..., :3] = base * (.9 + .10 * tint)[..., None] * (1 + .07 * (clouds(128, 6)[:n, :n] - .5) * 2)[..., None]; a[..., 3] = 96 + 26 * np.sin(u % 4 * 5.2 + v % 4 * 1.7)
    for _ in range(26): p, q, r = *rng.uniform(4, 124, 2), rng.uniform(.8, 2.2); m = np.abs(np.hypot(x - p, y - q) - r) < .7; a[m, :3] = 232; a[m, 3] = 150
    dist = np.minimum(np.minimum((x + y) % 32, 32 - (x + y) % 32), np.minimum((x - y) % 32, 32 - (x - y) % 32)) / 1.42; lead = dist < 2.1; a[lead] = [*(76, 78, 78), 255]; hi = dist < .8; a[hi] = [*(118, 120, 118), 255]
    e = np.minimum(np.minimum(x, n - 1 - x), np.minimum(y, n - 1 - y)) < 5; a[e] = [*(82, 60, 40), 255]; a[e, :3] *= (1 + rng.normal(0, .08, e.sum()))[:, None]
    Image.fromarray(a.clip(0, 255).astype("uint8"), "RGBA").resize((64, 64), Image.LANCZOS).save(TEX + "home_leaded_window.png", optimize=True)


# ------------------------------------------------------------------------------------------------ the music room
def piano():
    e = [B(.2, .8, 6.6, 15.8, 19.4, 15.8, "w_ebony"), B(0, 19.4, 5.8, 16, 20.2, 16, "w_ebony"), B(0, 0, 4.4, 1.5, 9.2, 7.0, "w_ebony"), B(14.5, 0, 4.4, 16, 9.2, 7.0, "w_ebony"), B(.6, 0, 6.2, 15.4, 1.0, 15.6, "w_ebony")]
    e += [B(0, 8.0, 2.4, 16, 8.7, 6.8, "w_ebony"), B(0, 8.7, 2.4, 1.2, 10.8, 6.8, "w_ebony"), B(14.8, 8.7, 2.4, 16, 10.8, 6.8, "w_ebony"), B(1.2, 8.7, 2.5, 14.8, 9.0, 2.9, "w_ebony")]
    keys = B(1.2, 8.7, 2.9, 14.8, 9.35, 6.0, "keys", "ds"); keys["faces"]["up"]["uv"] = [0, 0, 16, 16]; keys["faces"]["north"]["uv"] = [0, 12, 16, 16]; e += [keys, B(1.2, 9.0, 6.0, 14.8, 11.0, 6.7, "w_ebony"), B(1.2, 9.36, 5.8, 14.8, 9.5, 6.0, "c_red_dark")]
    w = 13.6 / 28
    for k in range(27):
        if k % 7 in (0, 1, 3, 4, 5): x = 1.2 + (k + 1) * w; e.append(B(x - .14, 9.3, 4.2, x + .14, 9.72, 5.9, "black", "d"))
    e += tilted([B(1.2, 11.0, 6.0, 14.8, 13.6, 6.35, "w_ebony")], (8, 11, 6.3), x=-14)                                                              # the fallboard, folded back
    e += [B(1.4, 13.6, 6.3, 14.6, 18.8, 6.62, "w_ebony", "s"), B(5.4, 14.2, 6.1, 10.6, 18.2, 6.32, "w_ebony", "s"), B(1.2, 2.0, 6.3, 14.8, 7.4, 6.62, "w_ebony", "s")]
    e += tilted([B(4.0, 12.7, 5.2, 12.0, 13.0, 6.2, "w_ebony"), D("n", 4.9, 13.0, 7.9, 17.0, 5.7, "sheet"), D("n", 8.1, 13.0, 11.1, 17.0, 5.72, "sheet", (16, 0, 0, 16))], (8, 13, 5.8), x=8)
    for x in (2.6, 13.4): e += C("z", x, 15.6, .5, "brass", 5.5, 6.3, 8, ends="a") + C("y", x, 5.0, .55, "brass", 14.9, 15.3, 8) + C("y", x, 5.0, .36, "candle", 15.3, 17.6 if x < 8 else 16.4, 8) + rod((x, 15.0, 5.0), (x, 15.6, 5.7), .16, "brass", 4)
    for x in (6.6, 8, 9.4): e += [B(x - .4, .7, 4.0, x + .4, .95, 6.4, "brass")]
    for x in (.8, 15.2): e += C("x", .5, 5.2, .5, "brass", x - .3, x + .3, 8)
    return e


def button_seat(x0, z0, x1, z1, y0, y1, t, dark, n=3):
    """A stuffed seat: its sides swell, its top is sewn down in dimples with buttons."""
    e = [B(x0, y0, z0, x1, y1 - .5, z1, t), B(x0 + .5, y1 - .5, z0 + .5, x1 - .5, y1, z1 - .5, t, "d"), B(x0 - .15, y0 + (y1 - y0) * .25, z0 - .15, x1 + .15, y0 + (y1 - y0) * .6, z1 + .15, t)]
    for i in range(n):
        for j in range(n): x, z = x0 + (x1 - x0) * (i + .5) / n, z0 + (z1 - z0) * (j + .5) / n; e += [B(x - .5, y1, z - .5, x + .5, y1 + .03, z + .5, dark, "d")] + C("y", x, z, .22, t, y1, y1 + .14, 4)
    return e


def piano_stool():
    e = button_seat(3.4, 3.8, 12.6, 12.2, 8.4, 10.2, "c_red", "c_red_dark") + [B(3.8, 7.4, 4.2, 12.2, 8.4, 11.8, "w_dark")] + C("x", 7.9, 8, .5, "brass", 2.6, 3.8, 8) + C("x", 7.9, 8, .8, "w_dark", 2.0, 2.6, 8)
    for x, z in ((4.7, 5), (11.3, 5), (4.7, 11), (11.3, 11)): e += lathe(x, z, "w_dark", ((0, .8, .5), (.8, 3.2, .34), (3.2, 3.7, .6), (3.7, 6.2, .5), (6.2, 7.4, .72)))
    return e


# ------------------------------------------------------------------------------------------------ tables and chairs
def dining_table():
    """The tops of several run on as one long table, so each stands on a turned post of its own with four feet."""
    e = [B(0, 12.9, 0, 16, 13.9, 16, "w_oak"), B(.5, 12.4, .5, 15.5, 12.9, 15.5, "w_dark", "u"), B(5.5, 11.6, 5.5, 10.5, 12.4, 10.5, "w_dark")]
    e += lathe(8, 8, "w_dark", ((2.2, 3.4, 1.7), (3.4, 4.0, 1.2), (4.0, 7.2, 1.9), (7.2, 7.8, 1.3), (7.8, 10.6, 1.1), (10.6, 11.6, 1.8)))
    for k in range(4):
        a = k * math.pi / 2 + math.pi / 4; x, z = math.cos(a), math.sin(a); e += rod((8 + x, 3.1, 8 + z), (8 + 5.2 * x, 1.5, 8 + 5.2 * z), .62, "w_dark", 8, "b") + rod((8 + 5.0 * x, 1.6, 8 + 5.0 * z), (8 + 6.6 * x, .7, 8 + 6.6 * z), .5, "w_dark", 8, "b") + C("y", 8 + 6.6 * x, 8 + 6.6 * z, .7, "w_dark", 0, 1.0, 8)
    return e


def dining_chair():
    e = [B(2.9, 8.3, 2.8, 13.1, 9.0, 12.8, "w_oak"), B(3.5, 9.0, 3.4, 12.5, 9.6, 12.0, "c_red_dark"), B(3.5, 7.3, 3.4, 12.5, 8.3, 4.0, "w_dark"), B(3.4, 7.3, 4, 4.0, 8.3, 12, "w_dark"), B(12.0, 7.3, 4, 12.6, 8.3, 12, "w_dark")]
    for x in (3.8, 12.2): e += lathe(x, 3.8, "w_dark", ((0, .6, .5), (.6, 2.4, .42), (2.4, 2.9, .66), (2.9, 6.4, .5), (6.4, 8.3, .66))) + rod((x, 0, 13.4), (x, 8.5, 12.2), .52, "w_dark", 8, "a") + rod((x, 3.6, 3.8), (x, 3.2, 12.8), .28, "w_dark", 8)
    e += rod((3.8, 3.4, 8), (12.2, 3.4, 8), .28, "w_dark", 8)
    back = [B(3.3, 8.5, 11.8, 4.3, 21.4, 12.7, "w_dark"), B(11.7, 8.5, 11.8, 12.7, 21.4, 12.7, "w_dark"), B(4.3, 18.8, 11.95, 11.7, 21.0, 12.55, "w_oak"), B(3.0, 20.8, 11.7, 13.0, 21.7, 12.8, "w_oak"), B(4.3, 11.2, 11.95, 11.7, 12.2, 12.55, "w_oak"), B(6.9, 12.2, 12.1, 9.1, 18.8, 12.45, "w_oak")]
    for x in (5.6, 10.4): back += C("y", x, 12.25, .28, "w_dark", 12.2, 18.8, 8, ends="")
    return e + tilted(back, (8, 8.6, 12.2), x=7)


def bentwood():
    """A cafe chair of steamed rod: a round seat, a hoop for a back with another inside it, a ring between the legs."""
    e = C("y", 8, 7.8, 5.2, "w_red", 8.6, 9.3, 16) + C("y", 8, 7.8, 4.2, "wicker", 9.3, 9.36, 16)
    for x, z in ((4.4, 4.2), (11.6, 4.2)): e += rod((x + (8 - x) * .12, 8.7, z), (x - (8 - x) * .12, 0, z - .6), .48, "w_red", 8, "b")
    arc = lambda r, h, y0, m=9: [(8 - r * math.cos(k * math.pi / m), y0 + h * math.sin(k * math.pi / m), 12.4 + .13 * (h * math.sin(k * math.pi / m))) for k in range(m + 1)]
    for r, h, y0, t in ((4.4, 7.4, 14.4, .48), (2.5, 6.0, 12.4, .34)):
        p = arc(r, h, y0); q = [(p[0][0] + (.2 if r > 4 else .3), 9.0, 12.0)] + p + [(p[-1][0] - (.2 if r > 4 else .3), 9.0, 12.0)]; e += T.bent(q, t, "w_red", 8)
    for x in (4.0, 12.0): e += rod((x, 9.2, 12.0), (x + (x - 8) * .10, 0, 13.6), .48, "w_red", 8, "b")
    ring = [(8 + 3.9 * math.cos(k * math.tau / 10), 4.2, 8.1 + 4.4 * math.sin(k * math.tau / 10)) for k in range(11)]
    return e + T.bent(ring, .28, "w_red", 8)


def waiting_chair():
    e = [B(2.7, 8.2, 2.8, 13.3, 10.0, 12.6, "c_vinyl"), B(3.1, 10.0, 3.2, 12.9, 10.4, 12.2, "c_vinyl", "d"), B(2.9, 7.8, 3.2, 13.1, 8.2, 12.4, "black")]
    e += tilted([B(2.7, 11.0, 12.0, 13.3, 19.0, 13.4, "c_vinyl"), B(3.1, 11.4, 11.6, 12.9, 18.6, 12.0, "c_vinyl", "s"), B(5.0, 13.6, 11.55, 6.6, 15.4, 11.6, "fabric_torn", "s")], (8, 11, 12.6), x=9)
    for x in (2.2, 13.8):
        e += T.bent([(x, .4, 13.2), (x, 7.4, 12.6), (x, 13.4, 11.8), (x, 13.8, 4.2), (x, 13.2, 3.2), (x, .4, 2.8)], .42, "chrome", 8, cap="chrome") + [B(x - .6, 13.9, 4.4, x + .6, 14.5, 11.4, "black")]
        e += C("y", x, 13.2, .58, "rubber", 0, .5, 8) + C("y", x, 2.8, .58, "rubber", 0, .5, 8) + rod((x, 12.4, 12.0), (x, 17.2, 13.4), .36, "chrome", 8, "b")
    return e + rod((2.2, 7.4, 4), (13.8, 7.4, 4), .32, "chrome") + rod((2.2, 7.4, 11.6), (13.8, 7.4, 11.6), .32, "chrome")


def navy_chair():
    e = []
    for k in range(5):
        a = k * math.tau / 5 + .5; x, z = 8 + 5.8 * math.cos(a), 8 + 5.8 * math.sin(a); e += rod((8, 2.6, 8), (x, 1.7, z), .5, "chrome", 4, "b") + rod((x - .4 * math.sin(a), .7, z + .4 * math.cos(a)), (x + .4 * math.sin(a), .7, z - .4 * math.cos(a)), .7, "rubber", 8, "ab")
    e += C("y", 8, 8, 1.0, "dark", 1.8, 4.2, 8) + C("y", 8, 8, .6, "chrome", 4.2, 7.2, 8, ends="") + [B(5, 7.2, 5, 11, 7.8, 11, "dark")] + button_seat(2.6, 2.6, 13.4, 13.0, 7.8, 10.4, "c_navy", "black", 3)
    b = [B(3.0, 11.4, 12.4, 13.0, 23.0, 13.8, "c_navy"), B(3.4, 11.8, 11.8, 12.6, 22.6, 12.4, "c_navy", "s"), B(7.0, 7.4, 13.0, 9.0, 12.4, 13.7, "dark")]
    for x in (5.2, 8, 10.8):
        for y in (14.4, 17.2, 20): b += [B(x - .5, y - .5, 11.77, x + .5, y + .5, 11.8, "black", "s")] + C("z", x, y, .22, "c_navy", 11.62, 11.8, 4, ends="a")
    e += tilted(b, (8, 10, 13), x=9)
    for x in (1.9, 14.1): e += T.bent([(x, 8.4, 9.6), (x, 13.0, 9.8), (x, 13.2, 4.6), (x, 8.6, 4.8)], .4, "chrome", 8) + [B(x - .7, 13.2, 4.4, x + .7, 14.0, 10.2, "rubber")] + rod((x, 8.6, 4.8), (8 + (x - 8) * .5, 7.6, 6), .3, "chrome", 8) + rod((x, 8.4, 9.6), (8 + (x - 8) * .5, 7.6, 10), .3, "chrome", 8)
    return e


def folding_chair():
    """A steel folding chair: two bent frames that cross, a dished seat, a stencilled back."""
    e = [B(3.4, 8.6, 3.0, 12.6, 9.1, 12.2, "grey"), B(3.8, 9.1, 3.4, 12.2, 9.2, 11.8, "grey", "d")] + tilted([B(3.4, 8.4, 2.2, 12.6, 8.8, 3.2, "grey")], (8, 8.8, 3.1), x=-30)
    for x in (2.8, 13.2): e += rod((x, .3, 2.0), (x, 18.2, 13.4), .42, "steel", 8) + rod((x + (.7 if x < 8 else -.7), .3, 13.6), (x + (.7 if x < 8 else -.7), 9.2, 5.0), .38, "steel", 8) + C("y", x, 2.0, .6, "rubber", 0, .6, 8) + C("y", x + (.7 if x < 8 else -.7), 13.6, .56, "rubber", 0, .6, 8) + C("x", 5.4, 5.4, .3, "chrome", x - .5, x + .5, 8)
    return e + rod((2.8, 18.1, 13.3), (13.2, 18.1, 13.3), .42, "steel") + rod((3.5, 2.2, 11.8), (12.5, 2.2, 11.8), .28, "steel") + rod((2.8, 2.4, 3.3), (13.2, 2.4, 3.3), .28, "steel") + tilted([B(3.0, 13.4, 11.2, 13.0, 17.6, 11.6, "grey"), B(3.4, 13.8, 11.0, 12.6, 17.2, 11.2, "grey", "s")], (8, 15.4, 11.5), x=16)


def coffee_table():
    e = [B(.6, 6.9, .6, 15.4, 7.7, 15.4, "w_oak"), B(1.0, 7.7, 1.0, 15.0, 7.9, 15.0, "w_oak", "d"), B(1.8, 5.6, 1.8, 14.2, 6.9, 14.2, "w_dark"), B(2.2, 2.0, 2.2, 13.8, 2.5, 13.8, "w_dark")] + pull(8, 6.2, 1.8, .9)
    for x in (2.4, 13.6):
        for z in (2.4, 13.6): e += lathe(x, z, "w_dark", ((0, .7, .5), (.7, 2.0, .66), (2.0, 2.5, .9), (2.5, 4.6, .5), (4.6, 5.0, .8), (5.0, 6.9, .9)))
    e += [B(4.4, 2.5, 4.6, 9.8, 2.9, 11.8, "pages"), B(4.3, 2.9, 4.5, 9.9, 3.0, 11.9, "c_navy")] + tilted([B(4.8, 3.0, 5.0, 9.8, 3.4, 11.4, "pages"), B(4.7, 3.4, 4.9, 9.9, 3.5, 11.5, "c_red_dark")], (7, 3, 8), y=17)      # magazines
    return e + C("y", 11.4, 5.0, 1.5, "chrome", 7.9, 8.1, 8) + C("y", 11.4, 5.0, 1.0, "white_paint", 8.1, 9.4, 8, ends="") + C("y", 11.4, 5.0, .9, "w_dark", 8.1, 9.0, 8) + rod((12.3, 9.1, 5), (12.9, 8.7, 5), .16, "white_paint", 4) + rod((12.9, 8.7, 5), (12.3, 8.3, 5), .16, "white_paint", 4)


def octagonal():
    """The study's table: eight sides, a cabinet for a foot with doors and one open bay, and papers all over the top."""
    def octo(r, y0, y1, t): return C("y", 8, 8, r, t, y0, y1, 8)
    e = octo(8.0, 13.0, 13.9, "w_red") + octo(7.4, 12.5, 13.0, "w_dark") + octo(5.7, 1.0, 12.5, "w_red") + octo(6.0, 0, 1.0, "w_dark")
    for k in range(8):
        if k == 2: continue
        a = k * 45; p = [B(6.2, 2.0, 2.0, 9.8, 11.6, 2.3, "w_red", "s"), B(6.8, 2.8, 1.85, 9.2, 10.8, 2.0, "w_dark", "s"), B(9.3, 6.6, 1.6, 9.6, 7.4, 2.0, "brass", "s")]; e += turned(p, matrix(0, a, 0), (8, 0, 8))
    bay = [B(5.9, 1.6, 2.0, 10.1, 11.8, 2.25, "black", "s"), B(5.8, 6.4, 1.7, 10.2, 6.8, 2.3, "w_red", "s")] + [book(6.1 + k * .72, 6.75 + k * .72, 6.8, 10.2 + (k * 7 % 3) * .4, 1.75, 2.2, k * 3 + 1) for k in range(5)]
    for x in (6.6, 8.0, 9.2): bay += C("y", x, 1.9, .45, "c_red_dark" if x < 7 else "ivory", 1.7, 3.6, 8) + C("y", x, 1.9, .3, "dark", 3.6, 4.0, 8)
    e += turned(bay, matrix(0, 90, 0), (8, 0, 8))
    for k in range(9): x, z, a = rng.uniform(4.2, 11.8), rng.uniform(4.2, 11.8), rng.uniform(-70, 70); e += turned([D("u", x - 1.3, z - 1.7, x + 1.3, z + 1.7, 13.92 + k * .015, "sheet")], matrix(0, a, 0), (x, 13.9, z))
    e += tilted([B(4.8, 14.06, 8.6, 7.6, 14.7, 11.2, "pages"), B(4.7, 14.7, 8.5, 7.7, 14.8, 11.3, "c_red_dark")], (6, 14, 10), y=24)
    return e


# ------------------------------------------------------------------------------------------------ soft furniture
def sofa_part(x0, x1, arm=None):
    """One length of the sofa; several stand side by side, with arms only at the ends."""
    e = [B(x0, 1.6, 3.0, x1, 6.2, 15.6, "c_red_dark"), B(x0, 6.2, 2.6, x1, 9.2, 12.0, "c_red"), B(x0 + .3, 9.2, 3.0, x1 - .3, 9.7, 11.8, "c_red", "d"), B(x0, 6.4, 2.35, x1, 8.6, 2.6, "c_red", "s")]
    bk = [B(x0, 8.6, 12.0, x1, 18.0, 15.0, "c_red"), B(x0 + .3, 9.6, 11.4, x1 - .3, 17.6, 12.0, "c_red", "s"), B(x0, 18.0, 12.4, x1, 18.7, 14.6, "c_red")]
    m = (x0 + x1) / 2; w = (x1 - x0)
    for x in (m - w * .27, m, m + w * .27):
        for y in (12.2, 15.4): bk += [B(x - .5, y - .5, 11.36, x + .5, y + .5, 11.4, "c_red_dark", "s")] + C("z", x, y, .22, "c_red", 11.2, 11.4, 4, ends="a")
    e += tilted(bk, (8, 8.6, 13), x=6)
    e += [B(x0, 5.8, 2.9, x1, 6.1, 3.0, "gilt", "s")]
    return e


def sofa():
    e = sofa_part(0, 16)
    for x in (1.2, 14.8): e += lathe(x, 4.2, "w_dark", ((0, .5, .5), (.5, 1.6, .75))) + lathe(x, 14.4, "w_dark", ((0, 1.6, .6),))
    return e


def armchair():
    e = sofa_part(2.8, 13.2)
    for x0, x1 in ((0, 3.0), (13.0, 16)):
        m = (x0 + x1) / 2; e += [B(x0 + .2, 1.6, 2.6, x1 - .2, 11.0, 15.4, "c_red")] + C("z", m, 11.4, 1.75, "c_red", 2.3, 15.2, 8, ends="ab") + C("z", m, 11.4, 1.1, "c_red_dark", 2.12, 2.3, 8, ends="a") + C("z", m, 11.4, .3, "gilt", 1.95, 2.15, 8, ends="a")
        for z in (4, 14): e += lathe(m, z, "w_dark", ((0, .5, .5), (.5, 1.6, .75)))
    return e


# ------------------------------------------------------------------------------------------------ things to put things in
def book(x0, x1, y0, y1, z0, z1, k):
    e = B(x0, y0, z0, x1, y1, z1, "spines"); u, v = k % 8 * 2, k // 8 % 2 * 8
    for f in e["faces"]: e["faces"][f]["uv"] = [u + .1, v + .1, u + 1.9, v + 7.9]
    e["faces"]["up"] = {"uv": [4, 4, 5, 8], "texture": "#pages"}; e["faces"].pop("down"); e["faces"].pop("south", 0)
    return e


def bookshelf():
    e = [B(0, 0, 2.4, 1, 16, 16, "w_dark"), B(15, 0, 2.4, 16, 16, 16, "w_dark"), B(1, 0, 15.2, 15, 16, 16, "w_dark"), B(-.2, 0, 2.0, 16.2, .9, 16, "w_dark"), B(1, 7.7, 2.8, 15, 8.4, 15.2, "w_dark"), B(-.2, 15.4, 2.0, 16.2, 16, 16, "w_dark")]
    for y, top in ((.9, 7.0), (8.4, 14.8)):
        x = 1.15
        while x < 13.6:
            w = rng.uniform(.7, 1.4); h = rng.uniform(4.2, top - y); z = 3.4 + rng.uniform(0, 1.2)
            if rng.random() < .10: x += rng.uniform(.8, 1.8); continue
            q = book(x, min(14.8, x + w - .06), y, y + h, z, z + 7.6, int(rng.integers(0, 16)))
            if rng.random() < .10 and x > 2.4: q = tilted([q], (x, y, z), z=9)[0]; x += .7
            e.append(q); x += w
    return e


def cabinet_desk():
    e = [B(-.1, 14.4, 1.0, 16.1, 15.4, 16.0, "w_oak"), B(.3, 13.9, 1.5, 15.7, 14.4, 15.8, "w_dark"), B(.4, 1.0, 2.6, 6.2, 13.9, 15.6, "w_oak"), B(9.8, 1.0, 2.6, 15.6, 13.9, 15.6, "w_oak"), B(6.2, 2.4, 14.6, 9.8, 13.9, 15.2, "w_dark"), B(.2, 0, 2.2, 6.4, 1.0, 15.8, "w_dark"), B(9.6, 0, 2.2, 15.8, 1.0, 15.8, "w_dark"), B(6.2, 11.6, 2.4, 9.8, 13.7, 12, "w_oak")]
    for x in (3.3, 12.7):
        for k, (y0, y1) in enumerate(((1.5, 5.4), (5.8, 9.4), (9.8, 13.5))): z = 2.1 - (1.7 if x > 8 and k == 1 else 0); e += [B(x - 2.6, y0, z, x + 2.6, y1, 2.6, "w_oak", "s"), B(x - 2.1, y0 + .5, z - .15, x + 2.1, y1 - .5, z, "w_oak", "s")] + pull(x, (y0 + y1) / 2, z - .15, .8)
    e += pull(8, 12.6, 2.4, .7) + [B(3.4, 15.4, 4.4, 12.0, 15.5, 10.6, "c_navy", "d")] + tilted([D("u", 5.6, 5.0, 8.4, 9.0, 15.53, "sheet")], (7, 15.5, 7), y=9) + tilted([D("u", 8.0, 5.4, 10.8, 9.4, 15.55, "sheet")], (9, 15.5, 7), y=-14)
    return e + C("y", 13.6, 5.4, .8, "dark", 15.4, 16.9, 8) + rod((13.5, 16.4, 5.4), (14.4, 19.2, 5.9), .12, "w_red", 4) + rod((13.7, 16.4, 5.3), (13.1, 18.9, 4.9), .12, "brass", 4) + [book(1.2, 3.0, 15.4, 19.6, 11, 15.2, 2), book(3.0, 4.2, 15.4, 19.0, 11.4, 15.2, 9)]


def wardrobe():
    """Two panelled doors under a cornice, one of them not quite closed, with nothing to be seen inside; a drawer beneath."""
    e = [B(.3, 1.2, 3.0, 15.7, 26.0, 15.9, "w_dark"), B(-.2, 0, 2.4, 16.2, 1.4, 16, "w_dark"), B(-.3, 26.0, 2.2, 16.3, 26.8, 16, "w_dark"), B(-.7, 26.8, 1.8, 16.7, 27.8, 16, "w_dark"), B(.5, 6.4, 2.95, 15.5, 25.6, 3.0, "black", "s"), B(.6, 1.8, 2.5, 15.4, 5.8, 3.0, "w_oak", "s")] + pull(4.6, 3.8, 2.5, .9) + pull(11.4, 3.8, 2.5, .9)
    door = lambda x0, x1, kx: [B(x0, 6.4, 2.4, x1, 25.6, 3.0, "w_oak"), B(x0 + 1.1, 7.6, 2.2, x1 - 1.1, 14.6, 2.4, "w_dark", "s"), B(x0 + 1.6, 8.1, 2.05, x1 - 1.6, 14.1, 2.2, "w_oak", "s"), B(x0 + 1.1, 16.0, 2.2, x1 - 1.1, 24.4, 2.4, "w_dark", "s"), B(x0 + 1.6, 16.5, 2.05, x1 - 1.6, 23.9, 2.2, "w_oak", "s")] + C("z", kx, 15.3, .42, "brass", 1.5, 2.4, 8, ends="a") + [B(kx - .15, 13.8, 2.3, kx + .15, 14.4, 2.42, "brass", "s")]
    e += door(.5, 7.95, 7.3) + tilted(door(8.05, 15.5, 8.7), (15.5, 10, 3.0), y=-9)
    for x in (.9, 15.1): e += lathe(x, 2.5, "w_dark", ((1.4, 2.2, .7), (2.2, 24.6, .42), (24.6, 26.0, .7)))
    return e


def basket():
    e = C("y", 8, 8, 4.4, "wicker", 0, .6, 8) + C("y", 8, 8, 4.0, "dark", .62, .7, 8)
    for k in range(4):                                                                                    # walls that lean out, so you can see down into it
        for j in range(8):
            r = 4.3 + k * .28; h = r * math.tan(math.pi / 8) + .12; e += turned([B(8 - h, .5 + k * 2.0, 8 - r - .22, 8 + h, 2.5 + k * 2.0, 8 - r + .22, "wicker", "" if k == 3 else "u")], matrix(0, j * 45, 0), (8, 0, 8))
    rim = [(8 + 5.3 * math.cos(k * math.tau / 12), 8.6, 8 + 5.3 * math.sin(k * math.tau / 12)) for k in range(13)]; e += T.bent(rim, .42, "w_oak", 4)
    for s in (-1, 1): e += T.bent([(8 + s * 5.3, 8.6, 6.4), (8 + s * 5.8, 10.6, 7), (8 + s * 5.8, 10.6, 9), (8 + s * 5.3, 8.6, 9.6)], .3, "w_oak", 4)
    cl = [B(5.0, 4.6, 5.2, 10.8, 6.6, 10.6, "c_navy"), B(5.6, 6.2, 5.8, 9.2, 7.6, 9.4, "ivory_dark"), B(7.6, 6.0, 7.2, 11.0, 7.4, 10.8, "c_red_dark")]                                                          # yesterday's washing
    return e + tilted(cl[:1], (8, 5, 8), y=20, z=5) + tilted(cl[1:2], (7, 7, 7), y=-24, x=9) + tilted(cl[2:], (9, 7, 9), y=33, z=-8)


def barrel():
    e = []
    for y0, y1, r in ((.2, 2.2, 4.35), (2.2, 5, 4.75), (5, 10, 5.0), (10, 12.8, 4.75), (12.8, 14.6, 4.35)): e += C("y", 8, 8, r, "staves", y0, y1, 16)
    for y0, y1, r in ((.9, 1.8, 4.5), (3.9, 4.7, 4.95), (10.3, 11.1, 4.95), (13.0, 13.9, 4.5)): e += C("y", 8, 8, r, "iron_rust", y0, y1, 16, ends="")
    for k in range(8): e += turned([B(8 - 1.75, 14.6, 3.6, 8 + 1.75, 15.2, 4.1, "staves")], matrix(0, k * 45, 0), (8, 0, 8))
    return e + C("y", 8, 8, 4.0, "w_grey", 14.4, 14.75, 16) + C("z", 8, 7.4, .55, "w_dark", 2.6, 3.2, 8, ends="a")


def bench():
    e = [B(0, 8.0, 3.8, 16, 9.0, 6.5, "w_oak"), B(0, 8.0, 6.7, 16, 9.0, 9.3, "w_oak"), B(0, 8.0, 9.5, 16, 9.0, 12.2, "w_oak"), B(1.4, 5.6, 7.5, 14.6, 6.8, 8.5, "w_dark")]
    for x in (2.2, 13.8):
        e += [B(x - .7, 7.0, 4.2, x + .7, 8.0, 11.8, "w_dark")]
        for s in (-1, 1): e += tilted([B(x - .6, 0, 8 + s * 2.2 - .8, x + .6, 7.4, 8 + s * 2.2 + .8, "w_dark")], (x, 7.4, 8 + s * 2.2), x=-s * 12)
        for z in (5.1, 8, 10.9): e += C("y", x, z, .24, "iron_rust", 9.0, 9.06, 4)
    return e


def safe():
    e = [B(1.2, .8, 2.2, 14.8, 12.8, 15, "olive"), B(1.0, 12.4, 2.0, 15.0, 13.0, 15.2, "olive"), B(1.0, .6, 2.0, 15, 1.2, 15.2, "olive"), B(2.2, 1.8, 1.5, 13.8, 11.8, 2.2, "olive"), B(3.0, 2.6, 1.3, 13.0, 11.0, 1.5, "olive", "s"), B(2.95, 2.55, 1.42, 13.05, 11.05, 1.48, "gilt", "s")]
    e += C("z", 8, 8.4, 1.6, "chrome", .9, 1.3, 16, ends="a") + [D("n", 6.8, 7.2, 9.2, 9.6, .84, "dial")] + C("z", 8, 8.4, .5, "chrome", .2, .9, 8, ends="a")
    for k in range(3): a = k * math.tau / 3 + .5; e += rod((8, 4.6, .8), (8 + 1.9 * math.cos(a), 4.6 + 1.9 * math.sin(a), .8), .22, "brass", 8, "b") + C("z", 8 + 1.9 * math.cos(a), 4.6 + 1.9 * math.sin(a), .4, "brass", .45, 1.15, 8)
    e += C("z", 8, 4.6, .6, "brass", .4, 1.3, 8, ends="a")
    for y in (3.4, 10.2): e += C("y", 14.1, 1.8, .5, "steel", y - .9, y + .9, 8)
    for x, z in ((2.4, 3.4), (13.6, 3.4), (2.4, 13.8), (13.6, 13.8)): e += C("y", x, z, .8, "dark", 0, .8, 8)
    return e


def tyre():
    """Lying on its side: a round tread, shoulders, walls that dip to the bead, and a hole you can see down."""
    e = []
    for k in range(16):
        s = []; w = lambda r: r * math.tan(math.pi / 16) + .03
        s += [B(8 - w(7.0), 1.2, 1.0, 8 + w(7.0), 4.8, 2.2, "tread")] + [B(8 - w(6.6), .4, 1.5, 8 + w(6.6), 5.6, 2.8, "rubber"), B(8 - w(5.8), .1, 2.4, 8 + w(5.8), 5.9, 3.8, "rubber"), B(8 - w(4.6), .6, 3.6, 8 + w(4.6), 5.4, 4.3, "rubber")]
        e += turned(s, matrix(0, k * 22.5, 0), (8, 0, 8))
    return e


def wheel():
    e = []
    for k in range(16): w = 7.9 * math.tan(math.pi / 16) + .05; e += turned([B(8 - w, 14.6, 13.6, 8 + w, 15.6, 15.4, "w_grey"), B(8 - w - .05, 15.6, 13.5, 8 + w + .05, 15.9, 15.5, "iron_rust")], matrix(0, 0, k * 22.5), (8, 8, 14.5))
    for k in range(10):
        if k == 3: continue                                                                               # one is gone
        a = k * math.tau / 10; e += rod((8 + 1.2 * math.cos(a), 8 + 1.2 * math.sin(a), 14.5), (8 + 6.8 * math.cos(a), 8 + 6.8 * math.sin(a), 14.5), .42, "w_grey", 8)
    e += C("z", 8, 8, 1.7, "w_dark", 12.8, 15.9, 8) + C("z", 8, 8, 1.85, "iron_rust", 13.0, 13.6, 8) + C("z", 8, 8, .8, "iron_rust", 12.4, 12.8, 8, ends="a")
    return tilted(e, (8, 0, 15.9), x=4)


def planks():
    e = []
    for x, w, h, a, b, t in ((1.6, 3.2, 17.2, 13, 2, "w_pale"), (5.2, 2.6, 15.0, 15, -4, "w_grey"), (8.2, 3.6, 19.0, 12, 1, "w_pale"), (11.6, 2.4, 13.2, 17, 7, "w_oak")):
        p = [B(x, 0, 11.4, x + w, h, 12.2, t), B(x + .3, 1.6, 11.36, x + .7, 2.0, 11.4, "iron_rust", "s"), B(x + w - .8, h - 2, 11.36, x + w - .4, h - 1.6, 11.4, "iron_rust", "s"), B(x + .2, h, 11.5, x + w * .55, h + .7, 12.1, t)]
        e += tilted(p, (x + w / 2, 0, 11.8), x=a, z=b)
    return e + tilted([B(3, 0, 8.4, 5.6, .8, 15.0, "w_grey")], (4, 0, 12), y=62)


def rug():
    e = B(0, 0, .5, 16, .45, 15.5, "rug", "d"); e["faces"]["up"]["uv"] = [0, 0, 16, 16]
    for f in ("north", "south", "east", "west"): e["faces"][f]["uv"] = [0, 0, 16, .5]
    fr = [B(k * .8 + .1, 0, -.1 if s else 15.5, k * .8 + .45, .2, .5 if s else 16.1, "candle", "d") for k in range(20) for s in (0, 1)]
    return [e] + fr


# ------------------------------------------------------------------------------------------------ the fire, the walls
def fireplace():
    e = [B(-.4, 0, 1.6, 16.4, 1.3, 7.2, "plaster_dark"), B(0, 1.3, 7.4, 2.8, 13.0, 16, "plaster"), B(13.2, 1.3, 7.4, 16, 13.0, 16, "plaster"), B(2.8, 11.2, 7.4, 13.2, 13.0, 16, "plaster"), B(2.8, 0, 14.6, 13.2, 11.2, 15.8, "brick_soot", "s"), B(2.8, 0, 7.6, 3.4, 11.2, 14.6, "brick_soot"), B(12.6, 0, 7.6, 13.2, 11.2, 14.6, "brick_soot"), B(3.4, .9, 7.4, 12.6, 1.3, 14.6, "brick_soot")]
    for x0 in (.4, 13.6): e += [B(x0, 1.3, 6.9, x0 + 2.0, 2.4, 7.4, "plaster"), B(x0 + .3, 2.4, 7.1, x0 + 1.7, 11.0, 7.4, "plaster"), B(x0, 11.0, 6.9, x0 + 2.0, 12.2, 7.4, "plaster")]
    for k in range(9):                                                                                    # the arch's stones
        a = math.pi * (k + .5) / 9; x, y = 8 - 4.9 * math.cos(a), 7.4 + 4.0 * math.sin(a); e += tilted([B(x - .62, y - .8, 7.0, x + .62, y + .8, 8.6, "plaster" if k != 4 else "plaster_dark")], (x, y, 8), z=math.degrees(math.pi / 2 - a))
    e += [B(-.4, 13.0, 6.6, 16.4, 13.8, 16, "plaster"), B(-.8, 13.8, 5.8, 16.8, 14.8, 16, "w_dark"), B(1, 14.8, 10.0, 15, 32, 16, "plaster"), B(.6, 14.8, 9.6, 15.4, 15.8, 16, "plaster")]
    for x in (5, 6.5, 8, 9.5, 11): e += rod((x, 2.4, 9.0), (x, 2.4, 13.2), .2, "iron_rust", 4) + rod((x, 1.3, 9.0), (x, 4.0, 8.8), .2, "iron_rust", 4, "b")
    e += rod((4.4, 3.2, 8.9), (11.6, 3.2, 8.9), .2, "iron_rust", 4)
    glow = [B(4.6, 2.5, 9.6, 11.4, 3.2, 13.0, "embers", "d")] + tilted([B(4.4, 3.2, 10.6, 11.2, 4.6, 12.0, "coals")], (8, 4, 11), y=12, z=6) + tilted([B(5.2, 4.2, 10.4, 11.4, 5.4, 11.6, "coals")], (8, 5, 11), y=-22, z=-9)
    for x, h in ((6.0, 6.6), (7.6, 8.4), (9.2, 7.2)): glow += tilted([B(x - .5, 4.4, 11.0, x + .5, h, 11.6, "flame")], (x, 4.4, 11.3), z=float(rng.uniform(-14, 14)), y=45) + tilted([B(x - .25, h, 11.1, x + .25, h + 1.2, 11.5, "flame")], (x, 4.4, 11.3), z=float(rng.uniform(-14, 14)), y=45)
    for q in glow: q["light_emission"] = 13
    e += glow
    for x, h in ((3.2, 3.4), (12.9, 2.0)):
        e += lathe(x, 8.4, "brass", ((14.8, 15.2, 1.0), (15.2, 16.4, .35), (16.4, 16.8, .8))) + C("y", x, 8.4, .42, "candle", 16.8, 16.8 + h, 8); f = C("y", x, 8.4, .2, "flame", 16.9 + h, 17.9 + h, 4)
        for q in f: q["light_emission"] = 15
        e += f
    return e + [B(6.4, 14.8, 8.0, 9.6, 18.6, 9.4, "w_dark"), D("n", 7.0, 15.7, 9.0, 17.9, 7.98, "dial")] + rod((14.6, 1.3, 5.4), (15.4, 9.6, 7.0), .16, "iron_rust", 4, "b") + C("y", 14.6, 5.4, .5, "iron_rust", 1.3, 2.0, 4)


def frame_box(x0, y0, x1, y1, z, d, kind):
    """A picture's frame: an outer moulding, a hollow, a gilt slip; corners carry a little block."""
    a, b = ("w_dark", "gilt") if kind % 2 else ("gilt", "gilt"); e = []
    for w, z0, t in ((0, z - d, a), (.9, z - d * .55, "w_dark" if kind % 2 == 0 else "w_red"), (1.4, z - d * .75, b)):
        n = (.9, .5, .3)[(0, .9, 1.4).index(w)]; X0, Y0, X1, Y1 = x0 + w, y0 + w, x1 - w, y1 - w
        e += [B(X0, Y1 - n, z0, X1, Y1, z, t), B(X0, Y0, z0, X1, Y0 + n, z, t), B(X0, Y0 + n, z0, X0 + n, Y1 - n, z, t, "ud"), B(X1 - n, Y0 + n, z0, X1, Y1 - n, z, t, "ud")]
    for x in (x0, x1):
        for y in (y0, y1): e += [B(x + (-.15 if x == x0 else -1.05), y + (-.15 if y == y0 else -1.05), z - d - .15, x + (1.05 if x == x0 else .15), y + (1.05 if y == y0 else .15), z - .05, a)]
    return e


def painting(k):
    e = frame_box(1.4, 2.4, 14.6, 14.6, 15.95, 1.5, k) + [D("n", 3.0, 4.0, 13.0, 13.0, 15.3, f"art_{k}"), B(1.5, 2.5, 15.9, 14.5, 14.5, 15.98, "w_dark", "n")]
    return tilted(e, (8, 14.5, 15.9), z=(0, 1.6, 0, -2.4, 0, 1.0)[k])


def easel(k):
    e = tilted([B(3.0, 0, 4.4, 4.0, 18.2, 5.2, "w_oak"), B(12.0, 0, 4.4, 13.0, 18.2, 5.2, "w_oak"), B(2.6, 4.6, 3.0, 13.4, 5.3, 5.4, "w_oak"), B(4.0, 9.0, 4.6, 12.0, 9.8, 5.1, "w_oak"), B(4.0, 16.4, 4.6, 12.0, 17.2, 5.1, "w_oak"), B(7.4, 5.3, 4.5, 8.6, 20.0, 5.0, "w_oak"), B(6.6, 16.9, 3.0, 9.4, 17.6, 4.6, "w_oak"), B(3.4, 5.3, 3.4, 12.6, 16.9, 4.3, "candle"), D("n", 3.4, 5.3, 12.6, 16.9, 3.38, f"art_{k}")], (8, 0, 5), x=9)
    e += rod((8, 16.0, 7.4), (8, .2, 13.0), .5, "w_oak", 4, "b") + C("x", 17.0, 7.5, .3, "brass", 7.0, 9.0, 8)
    return e + C("y", 5.2, 4.0, .5, "chrome", 5.5, 6.4, 8) + [B(9.6, 5.5, 3.2, 12.6, 5.75, 3.6, "w_red")]


def casing(kind, part):
    """A door's casing on both faces of the wall, with its mouldings; the carved one has a shell over an arch, and a broken pediment."""
    a, b = {"carved": ("plaster", "plaster_dark"), "mint": ("mint", "mint"), "patch": (None, None)}[kind]; e = []
    for s, z in ((-1, .6), (1, 15.4)):
        P = lambda x0, y0, d0, x1, y1, d1, t: B(x0, y0, min(z + s * d0, z + s * d1), x1, y1, max(z + s * d0, z + s * d1), t)
        for j, (x0, x1) in enumerate(((-2.2, 1.0), (15.0, 18.2))):
            if kind == "patch":
                cols = ["patch_a", "patch_b", "patch_c", "patch_d"]; h = [0, 4.6, 7.8, 13.2, 16]
                for k in range(4): t = cols[(k * 3 + part * 2 + j + (s > 0)) % 4]; o = (k * 7 + j * 3) % 3 * .15; e += [P(x0 - o, h[k], 0, x1 + o * (j == 1), h[k + 1] - .06, 1.7 + o, t)]; e += [P(x0 + 1.4, (h[k] + h[k + 1]) / 2 - .2, 1.7, x0 + 1.8, (h[k] + h[k + 1]) / 2 + .2, 1.95 + o, "iron_rust")]
                continue
            out, inn = (x0, x1) if j == 0 else (x1, x0); m = 1 if j == 0 else -1; q = lambda p, w: (min(out + m * p, out + m * (p + w)), max(out + m * p, out + m * (p + w)))
            for p, w, d in ((0, .7, 1.9), (.7, 1.6, 1.3), (2.3, .9, 1.7)): X = q(p, w); e += [P(X[0], 0 if part else 2.2, 0, X[1], 16, d, a)]
            if kind == "carved": X = q(1.05, .9); e += [P(X[0], y + .2, 1.3, X[1], y + 1.6, 1.65, b) for y in range(4 if part == 0 else 0, 16, 2)]
            if part == 0: e += [P(x0 - .2, 0, 0, x1 + .2, 2.0, 2.2, a), P(x0 - .1, 2.0, 0, x1 + .1, 2.5, 2.0, a)]
        if part == 2:
            if kind == "patch": e += [P(-2.3, 12.7, 0, 5.2, 16.2, 2.0, "patch_c"), P(5.2, 12.5, 0, 11.4, 16, 1.8, "patch_d"), P(11.4, 12.8, 0, 18.4, 16.3, 2.1, "patch_a")]
            else:
                e += [P(-2.2, 12.5, 0, 18.2, 13.2, 1.95, a), P(-2.2, 13.2, 0, 18.2, 15.2, 1.45, a), P(-2.4, 15.2, 0, 18.4, 16, 2.2, a)]
                for x in (-1.9, 15.3): e += [P(x, 13.0, 1.4, x + 2.6, 15.3, 2.3, a), P(x + .7, 13.6, 2.3, x + 1.9, 14.8, 2.6, b)]
            if kind == "carved":
                for k in range(9):
                    t = math.pi * (k + .5) / 9; x, y = 8 - 6.6 * math.cos(t), 10.0 + 2.6 * math.sin(t); e += tilted([P(x - 1.25, y - .3, 0, x + 1.25, y + .9, 1.6, a)], (x, y, z), z=math.degrees(math.atan2(2.6 * math.cos(t), 6.6 * math.sin(t))))
                e += [P(-3.2, 16, 0, 19.2, 16.8, 2.6, a), P(-2.8, 16.8, 0, 18.8, 17.4, 2.1, b)]
                for m in (-1, 1): e += tilted([P(8 + min(m * 2.2, m * 11.4), 17.4, 0, 8 + max(m * 2.2, m * 11.4), 18.7, 2.4, a)], (8 + m * 11.4, 17.4, z), z=-m * 24)
                for k in range(7): t = math.pi * (k + .5) / 7; e += [q for q in rod((8, 17.6, z + s * .9), (8 - 2.9 * math.cos(t), 17.6 + 4.6 * math.sin(t), z + s * 1.0), .55, b if k % 2 else a, 8, "b")]
                e += C("z", 8, 17.9, 1.0, a, min(z, z + s * 2.2), max(z, z + s * 2.2), 8)
    lin = {"patch": "w_grey", "carved": "plaster", "mint": "mint"}[kind]; e += [B(0, 0, .6, .9, 16, 15.4, lin), B(15.1, 0, .6, 16, 16, 15.4, lin), B(.9, 0, 9.2, 1.4, 16, 10.0, lin), B(14.6, 0, 9.2, 15.1, 16, 10.0, lin)]
    if part == 2: e += [B(.9, 15.2, .6, 15.1, 16, 15.4, lin), B(1.4, 14.7, 9.2, 14.6, 15.2, 10.0, lin)]
    return e


# ------------------------------------------------------------------------------------------------ people who aren't, and the rest
def taper(a, b, rs):
    """A limb whose thickness changes along it."""
    p = lambda t: tuple(u + (v - u) * t for u, v in zip(a, b)); n = len(rs); out = []
    for k, r in enumerate(rs): out += rod(p(k / n), p((k + 1.04) / n), r, "skin", 8, "ab")
    return out


def leg(a, b, c): return taper(a, b, (1.12, 1.16, 1.06, .92)) + egg(*b, .86, .82, "skin", 4) + taper(b, c, (.80, .88, .78, .60)) + egg(*a, 1.12, 1.0, "skin", 4)


def arm(a, b, c):
    n = [(q - p) for p, q in zip(b, c)]; L = math.sqrt(sum(v * v for v in n)); h = tuple(q + v / L * 1.5 for q, v in zip(c, n)); w = tuple(q - v / L * .1 for q, v in zip(c, n))
    return egg(*a, .86, .9, "skin", 5) + taper(a, b, (.74, .72, .62)) + egg(*b, .60, .58, "skin", 3) + taper(b, c, (.60, .56, .44)) + rod(w, tuple(q + v / L * .16 for q, v in zip(c, n)), .52, "skin_joint", 8, "ab") + rod(c, h, .46, "skin", 8, "b")


def foot(x, z, y=0., way=-1, up=0.):
    e = [B(x - .55, y, z - 1.5, x + .55, y + .55, z + .9, "skin"), B(x - .5, y + .55, z - .6, x + .5, y + 1.0, z + .8, "skin"), B(x - .42, y, z - 1.9, x + .42, y + .42, z - 1.5, "skin")]
    return tilted(e, (x, y, z + .8), x=up) if up else e


def body(head_turn=0, nod=0):
    """A shop's figure from the hips up, plain and smooth, its middle at x 8, z 8, its hips at 0: each slice has round sides and a flat front."""
    e = []; prof = ((-1.0, 1.95, 1.2), (-.3, 2.4, 1.45), (.7, 2.45, 1.5), (1.6, 2.2, 1.4), (2.6, 1.92, 1.25), (3.6, 1.9, 1.22), (4.6, 2.1, 1.3), (5.6, 2.35, 1.42), (6.7, 2.55, 1.48), (7.8, 2.6, 1.4), (8.6, 2.2, 1.15), (9.1, 1.5, .95), (9.5, 0, 0))
    for (y0, w, d), (y1, _, _) in zip(prof, prof[1:]): e += C("y", 8 - w + d, 8, d, "skin", y0, y1, 8) + C("y", 8 + w - d, 8, d, "skin", y0, y1, 8) + [B(8 - w + d, y0, 8 - d, 8 + w - d, y1, 8 + d, "skin")]
    e += [B(6.6, 2.05, 6.72, 9.4, 2.17, 9.28, "skin_joint")] + C("y", 8, 8, .72, "skin", 9.3, 11.4, 8) + C("y", 8, 8, .80, "skin_joint", 9.5, 9.66, 8)
    h = []
    for y0, y1, w, d, z in ((10.9, 11.4, .70, .75, 7.6), (11.4, 11.9, 1.0, 1.1, 7.65), (11.9, 12.5, 1.22, 1.38, 7.75), (12.5, 13.2, 1.34, 1.52, 7.9), (13.2, 13.9, 1.40, 1.62, 8.0), (13.9, 14.5, 1.34, 1.54, 8.05), (14.5, 14.95, 1.10, 1.26, 8.1), (14.95, 15.25, .70, .84, 8.1)): h += C("y", 8, z - d + w, w, "skin", y0, y1, 8) + C("y", 8, z + d - w, w, "skin", y0, y1, 8)
    h += tilted([B(7.8, 12.35, 6.15, 8.2, 13.2, 6.5, "skin")], (8, 13.2, 6.4), x=-10)                 # a nose; nobody gave it eyes
    return e + turned(turned(h, matrix(nod, 0, 0), (8, 11, 8)), matrix(0, head_turn, 0), (8, 0, 8))


def mannequin():
    e = turned(body(14), np.eye(3), (0, 0, 0), (0, 14.6, 0)) + leg((6.75, 14.4, 8), (6.6, 7.9, 7.8), (6.5, 1.0, 8.2)) + leg((9.25, 14.4, 8), (9.5, 8.0, 7.4), (9.6, 1.0, 8.0)) + foot(6.5, 8.0) + foot(9.6, 7.8)
    e += arm((5.0, 22.3, 8), (4.1, 17.8, 8.4), (4.3, 13.8, 7.2)) + arm((11.0, 22.3, 8), (12.1, 18.0, 7.8), (12.0, 15.2, 5.0))
    return e + C("y", 8, 8, 4.4, "steel", 0, .3, 16) + rod((8.2, .3, 9.6), (8.2, 12.6, 9.4), .2, "chrome", 8)


def mannequin_sit():
    e = turned(body(-24, 16), matrix(-5, 0, 0), (8, 0, 8), (0, 1.5, 2.6))
    e += leg((6.75, 1.5, 10.0), (6.3, 5.0, 4.9), (6.1, .8, 1.7)) + foot(6.1, 1.5) + leg((9.25, 1.4, 10.0), (9.9, 1.2, 4.4), (10.3, .9, -.8)) + foot(10.3, -1.6, .3, up=78)
    return e + arm((5.0, 9.2, 11.4), (3.6, 5.0, 11.8), (3.3, 1.2, 10.4)) + arm((11.0, 9.2, 11.4), (12.3, 5.4, 9.8), (10.7, 3.0, 6.9))


def mannequin_lie():
    """On its back with one knee up; an arm has come off beside it."""
    e = turned(turned(body(38), matrix(90, 0, 0), (8, 0, 8)), np.eye(3), (0, 0, 0), (0, 1.5, 0))
    e = turned(e, np.eye(3), (0, 0, 0), (0, 0, -7.35))
    e += leg((6.75, 1.5, .8), (6.2, 6.0, -3.2), (6.0, .8, -6.0)) + foot(6.0, -6.2) + leg((9.25, 1.4, .8), (10.4, 1.3, -4.6), (11.6, 1.0, -9.6)) + foot(11.6, -10.2, .4, up=70)
    return e + arm((5.0, 1.5, 8.4), (3.4, .9, 4.8), (4.2, .7, 1.2)) + egg(10.8, 1.5, 8.4, .7, .7, "dark", 3) + turned(arm((13.2, .8, 8.6), (14.6, .7, 4.8), (13.6, .7, 1.0)), matrix(0, 12, 0), (13.4, 0, 5))


def chandelier():
    e = C("y", 8, 8, 1.3, "brass", 15.4, 16, 8) + lathe(8, 8, "brass", ((8.4, 9.0, .5), (9.0, 10.2, 1.2), (10.2, 11.0, .7), (11.0, 11.8, 1.0), (11.8, 12.6, .45))) + egg(8, 8.2, 8, .7, .7, "brass", 3) + C("y", 8, 8, .16, "chain", 12.6, 15.4, 4, ends="")
    for k in range(6):
        a = k * math.tau / 6; c, s = math.cos(a), math.sin(a); p = lambda r, y: (8 + r * c, y, 8 + r * s)
        e += T.bent([p(.8, 9.8), p(2.4, 8.6), p(4.0, 8.4), p(5.0, 9.6)], .26, "brass", 4) + C("y", 8 + 5 * c, 8 + 5 * s, .8, "brass", 9.6, 9.9, 8) + C("y", 8 + 5 * c, 8 + 5 * s, .34, "candle", 9.9, 11.3, 8)
        f = egg(8 + 5 * c, 11.9, 8 + 5 * s, .36, .6, "flame", 3, 4) if k != 4 else []
        for q in f: q["light_emission"] = 15
        e += f + rod(p(5.0, 9.5), (8 + 5 * math.cos(a + math.tau / 6) , 9.5, 8 + 5 * math.sin(a + math.tau / 6)), .06, "water_glass", 4) + [B(8 + 5 * c - .2, 8.5, 8 + 5 * s - .2, 8 + 5 * c + .2, 9.4, 8 + 5 * s + .2, "water_glass")]
    return e


def monitor_rack():
    e = [B(x, 0, z, x + .8, 16, z + .8, "dark") for x in (.4, 14.8) for z in (4.4, 13.6)] + [B(.6, y, 4.6, 15.4, y + .5, 14.2, "steel") for y in (.4, 7.9)] + [B(.6, 15.4, 4.4, 15.4, 16, 14.4, "dark")]
    for k in range(4):
        x, y = 1.4 + (k % 2) * 6.8, .9 + (k // 2) * 7.5; e += [B(x, y, 5.4, x + 6.4, y + 5.9, 10.0, "beige" if k != 1 else "black"), B(x + .9, y + .7, 10.0, x + 5.5, y + 5.1, 13.4, "dark"), B(x + .3, y + 1.4, 5.2, x + 6.1, y + 5.7, 5.4, "black", "s"), D("n", x + .7, y + 1.8, x + 5.7, y + 5.4, 5.18, f"screen_{k}")]
        e[-1]["light_emission"] = 0 if k == 3 else 10
        e += C("z", x + 4.6, y + .7, .28, "dark", 5.0, 5.4, 8, ends="a") + C("z", x + 5.5, y + .7, .28, "dark", 5.0, 5.4, 8, ends="a") + [B(x + .7, y + .5, 5.3, x + 1.2, y + .9, 5.4, "shell", "s")]
    return e + T.bent([(4, 2, 13.4), (4.4, .9, 14.6), (9, .5, 14.8), (12, 3, 14.6), (13.2, 9.6, 13.4)], .24, "black", 4)


def decal():
    """An arrow of yellow floor tape, laid by hand, its ends curling up, worn through where people walked."""
    p = []
    for a, b, w in (((8, 13.4), (8, 4.4), 1.0), ((8.2, 3.3), (4.4, 7.4), .95), ((7.8, 3.3), (11.6, 7.4), .95)):
        L = math.hypot(b[0] - a[0], b[1] - a[1]); m = ((a[0] + b[0]) / 2, (a[1] + b[1]) / 2); an = math.degrees(math.atan2(b[0] - a[0], b[1] - a[1])); q = B(m[0] - w, 0, m[1] - L / 2, m[0] + w, .12 + .03 * len(p), m[1] + L / 2, "tape", "d"); p += turned([q], matrix(0, an, 0), (m[0], 0, m[1]))
    return p + tilted([B(7.0, .0, 13.2, 9.0, .12, 14.4, "tape")], (8, 0, 13.2), x=-24)


def main():
    materials(); pictures(); window(); save("tape", over(flat((206, 164, 38), 64, .1, 5), np.clip(clouds(64, 6) * 2 - 1.05, 0, 1) * .8, (104, 84, 50)))
    for n, fn, p in (("piano", piano, "w_ebony"), ("piano_stool", piano_stool, "c_red"), ("dining_table", dining_table, "w_oak"), ("dining_chair", dining_chair, "w_oak"), ("red_sofa", sofa, "c_red"), ("red_armchair", armchair, "c_red"), ("navy_chair", navy_chair, "c_navy"),
                     ("coffee_table", coffee_table, "w_oak"), ("bookshelf", bookshelf, "w_dark"), ("wicker_basket", basket, "wicker"), ("barrel", barrel, "staves"), ("bench", bench, "w_oak"), ("safe", safe, "olive"), ("tyre", tyre, "rubber"), ("wagon_wheel", wheel, "w_grey"),
                     ("planks", planks, "w_pale"), ("rug", rug, "rug"), ("fireplace", fireplace, "plaster"), ("waiting_chair", waiting_chair, "c_vinyl"), ("bentwood_chair", bentwood, "w_red"), ("octagonal_table", octagonal, "w_red"), ("cabinet_desk", cabinet_desk, "w_oak"),
                     ("wardrobe", wardrobe, "w_dark"), ("mannequin", mannequin, "skin"), ("mannequin_seated", mannequin_sit, "skin"), ("mannequin_lying", mannequin_lie, "skin"), ("chandelier", chandelier, "brass"), ("monitor_rack", monitor_rack, "dark"), ("folding_chair", folding_chair, "grey"), ("floor_decal", decal, "tape")):
        put("home_" + n, fn(), particle=p)
    for k in range(6): put(f"home_painting_{k}", painting(k), particle="gilt"); put(f"home_easel_{k}", easel(k), particle="w_oak")
    for n, k, p in (("carved", "carved", "plaster"), ("patchwork", "patch", "patch_a"), ("mint", "mint", "mint")):
        for part in range(3): put(f"home_frame_{n}_{part}", casing(k, part), particle=p)
    print(len(T.COUNT), "models; most parts:", sorted(T.COUNT.items(), key=lambda q: -q[1])[:12])


if __name__ == "__main__": main()
