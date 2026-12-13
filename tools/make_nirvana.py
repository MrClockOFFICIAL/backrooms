#!/usr/bin/env python3
"""Nirvana (hemp, smoking and vaping): every texture, model, state, item definition, recipe, loot table, language line and sound, all
original. Item art is painted at 4x and shrunk to 32 x 32 for soft, lit edges; blocks are 32 x 32 too. Nothing here is copied from the
jar the author supplied (its assets are all rights reserved), only the list of things the author asked for.

    python3 tools/make_nirvana.py
"""
import json, os, subprocess, tempfile, wave
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

R = "src/main/resources/assets/backrooms/"
D = "src/main/resources/data/backrooms/"
rng = np.random.default_rng(420)
DYES = ["white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"]
DYE_RGB = {"white": (240, 240, 240), "orange": (240, 130, 30), "magenta": (200, 80, 190), "light_blue": (90, 170, 230), "yellow": (240, 210, 50), "lime": (125, 200, 30),
           "pink": (240, 150, 175), "gray": (80, 85, 90), "light_gray": (160, 160, 150), "cyan": (30, 140, 150), "purple": (130, 50, 180), "blue": (55, 70, 170),
           "brown": (120, 80, 50), "green": (85, 110, 30), "red": (170, 45, 40), "black": (35, 35, 40)}
FLAV = [("watermelon_ice", "Watermelon Ice", (255, 90, 110), "minecraft:melon_slice"), ("blue_razz_ice", "Blue Razz Ice", (70, 120, 255), "minecraft:blue_dye"),
        ("sour_apple", "Sour Apple", (140, 220, 60), "minecraft:apple"), ("glow_berry", "Glow Berry", (255, 170, 60), "minecraft:glow_berries"),
        ("cherry_blossom", "Cherry Blossom", (255, 170, 200), "minecraft:pink_petals"), ("cool_mint", "Cool Mint", (120, 255, 220), "minecraft:snowball")]


def wj(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(obj, open(path, "w"), indent=1)


def wpng(im, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    im.save(path)


# ------------------------------------------------------------------------------------------------ painting kit (4x supersample)
S = 4


class Art:
    def __init__(self, n=32):
        self.n = n * S
        self.im = Image.new("RGBA", (self.n, self.n), (0, 0, 0, 0))

    def shape(self, fn, c1, c2=None, axis=1, light=True, outline=True):
        """fn(draw) draws white on a mask. The shape gets a gradient c1 -> c2 along axis (0 = x, 1 = y), a rim light and a dark outline."""
        m = Image.new("L", (self.n, self.n), 0)
        fn(ImageDraw.Draw(m))
        a = np.asarray(m, float) / 255.0
        c2 = c2 or c1
        g = np.linspace(0, 1, self.n)
        t = g[None, :] * np.ones((self.n, 1)) if axis == 0 else g[:, None] * np.ones((1, self.n))
        col = np.array(c1, float)[None, None, :] * (1 - t[..., None]) + np.array(c2, float)[None, None, :] * t[..., None]
        if light:                                   # a soft highlight on the upper left, shade on the lower right
            ys, xs = np.mgrid[0:self.n, 0:self.n]
            lt = 1 + 0.18 * (1 - (xs + ys) / (2.0 * self.n)) - 0.1
            col = col * lt[..., None]
        layer = np.zeros((self.n, self.n, 4))
        layer[..., :3] = np.clip(col, 0, 255)
        layer[..., 3] = a * 255
        base = np.asarray(self.im, float)
        if outline:
            edge = np.asarray(m.filter(ImageFilter.MaxFilter(S * 2 + 1)), float) / 255.0 - a
            dark = np.zeros_like(base)
            dark[..., :3] = np.clip(col * 0.35, 0, 255)
            dark[..., 3] = np.clip(edge, 0, 1) * 230
            base = self._over(base, dark)
        self.im = Image.fromarray(self._over(base, layer).astype(np.uint8))
        return a

    @staticmethod
    def _over(b, t):
        ta = t[..., 3:4] / 255.0
        ba = b[..., 3:4] / 255.0
        oa = ta + ba * (1 - ta)
        rgb = (t[..., :3] * ta + b[..., :3] * ba * (1 - ta)) / np.maximum(oa, 1e-6)
        return np.concatenate([rgb, oa * 255], axis=-1)

    def stroke(self, pts, col, w=1.0, alpha=255):
        lay = Image.new("RGBA", (self.n, self.n), (0, 0, 0, 0))
        ImageDraw.Draw(lay).line([(x * S, y * S) for x, y in pts], fill=tuple(col) + (alpha,), width=max(1, int(w * S)))
        self.im = Image.alpha_composite(self.im, lay)

    def dots(self, pts, col, r=0.6, alpha=255):
        lay = Image.new("RGBA", (self.n, self.n), (0, 0, 0, 0))
        d = ImageDraw.Draw(lay)
        for x, y in pts:
            d.ellipse([(x - r) * S, (y - r) * S, (x + r) * S, (y + r) * S], fill=tuple(col) + (alpha,))
        self.im = Image.alpha_composite(self.im, lay)

    def done(self):
        return self.im.resize((self.n // S, self.n // S), Image.LANCZOS)


def P(x, y):
    return (x * S, y * S)


def leaf(art, cx, cy, ang, ln, wd, c1=(70, 150, 50), c2=(35, 100, 30)):
    ca, sa = np.cos(ang), np.sin(ang)

    def f(d):
        pts = []
        for i in range(25):
            t = i / 24
            w = wd * np.sin(np.pi * t) ** 0.8 * (1 - 0.25 * t)
            pts.append((t * ln, w))
        up = [(cx + x * ca - y * sa, cy + x * sa + y * ca) for x, y in pts]
        dn = [(cx + x * ca + y * sa, cy + x * sa - y * ca) for x, y in reversed(pts)]
        d.polygon([P(*p) for p in up + dn], fill=255)
    art.shape(f, c1, c2, axis=1)
    art.stroke([(cx, cy), (cx + ca * ln * 0.92, cy + sa * ln * 0.92)], (25, 80, 25), 0.5, 160)


def hemp_leaf(art, cx, cy, size=1.0, spread=1.0, c1=(80, 160, 55), c2=(35, 100, 30)):
    for a in (-90, -55, -125, -20, -160, 10, 170):
        L = size * (12 if a in (-90,) else 10 if abs(a + 90) < 50 else 7)
        leaf(art, cx, cy, np.radians(a * spread + (-90 * (1 - spread))), L, size * 1.6, c1, c2)


def bud(art, cx, cy, sc=1.0):
    def f(d):
        for i, (dx, dy, r) in enumerate([(0, 0, 6), (-3, 3, 4.5), (3, 3, 4.5), (-2, -4.5, 4), (2.5, -4.2, 4), (0, 6, 4), (-4.5, -1, 3.5), (4.5, -1, 3.5)]):
            d.ellipse([P(cx + (dx - r) * sc, cy + (dy - r) * sc), P(cx + (dx + r) * sc, cy + (dy + r) * sc)], fill=255)
    art.shape(f, (125, 190, 60), (45, 110, 35), axis=1)
    r = np.random.default_rng(5)
    for _ in range(11):
        x, y = cx + r.uniform(-6, 6) * sc, cy + r.uniform(-6, 6) * sc
        art.stroke([(x, y), (x + r.uniform(-1.5, 1.5), y + r.uniform(-1.5, 1.5))], (235, 135, 40), 0.55)
    art.dots([(cx + r.uniform(-6, 6) * sc, cy + r.uniform(-6, 6) * sc) for _ in range(16)], (235, 250, 215), 0.3, 200)


def rrect(d, x0, y0, x1, y1, r, fill=255):
    d.rounded_rectangle([P(x0, y0), P(x1, y1)], radius=r * S, fill=fill)


def rot_poly(cx, cy, pts, ang):
    c, s = np.cos(ang), np.sin(ang)
    return [P(cx + x * c - y * s, cy + x * s + y * c) for x, y in pts]


ITEMS = {}


def item(name):
    def deco(fn):
        a = Art()
        fn(a)
        ITEMS[name] = a.done()
        return fn
    return deco


@item("hemp")
def _(a):
    hemp_leaf(a, 16, 24, 1.15)
    a.stroke([(16, 24), (16, 30)], (50, 100, 35), 1.0)


@item("hemp_seeds")
def _(a):
    def f(d):
        d.polygon([P(8, 12), P(24, 12), P(26, 28), P(6, 28)], fill=255)
        d.polygon([P(10, 8), P(22, 8), P(24, 13), P(8, 13)], fill=255)
    a.shape(f, (200, 170, 110), (150, 118, 70), axis=1)
    a.stroke([(8, 12.5), (24, 12.5)], (110, 80, 45), 0.8)
    a.stroke([(9, 8.5), (23, 8.5)], (225, 200, 150), 0.6)
    r = np.random.default_rng(3)
    a.dots([(r.uniform(9, 23), r.uniform(15, 26)) for _ in range(18)], (70, 55, 40), 0.9)
    a.dots([(r.uniform(9, 23), r.uniform(15, 26)) for _ in range(14)], (130, 105, 75), 0.55)


@item("hemp_cloth")
def _(a):
    def f(d):
        d.polygon([P(4, 9), P(26, 6), P(28, 24), P(6, 27)], fill=255)
    a.shape(f, (222, 205, 160), (172, 152, 110), axis=1)
    for i in range(1, 9):
        a.stroke([(4 + i * 2.5 + 0.2 * i, 8.5), (6 + i * 2.5 + 0.2 * i, 26.5)], (160, 140, 98), 0.45, 120)
    for j in range(1, 8):
        a.stroke([(5, 8.5 + j * 2.4), (27, 6.5 + j * 2.4)], (240, 225, 185), 0.45, 110)
    a.stroke([(5, 25), (27, 22.6)], (140, 120, 80), 0.9, 180)


@item("weed")
def _(a):
    bud(a, 16, 16, 1.25)


def paper_roll(a, tip=True):
    ang = np.radians(-45)

    def f(d):
        d.polygon(rot_poly(16, 16, [(-13, -2.2), (9, -3.6), (13, 3.2), (-13, 2.2)], ang), fill=255)
    a.shape(f, (250, 247, 235), (205, 200, 185), axis=1)
    a.stroke([(5, 22), (21, 8.5)], (190, 185, 170), 0.45, 150)
    # twisted end and the ember
    a.dots([(8, 25), (6.5, 26.5)], (220, 215, 195), 1.0)
    if tip:
        a.dots([(23.5, 7.5)], (255, 150, 40), 1.7)
        a.dots([(24, 7)], (255, 230, 120), 0.9)
        a.dots([(25.5, 5.5), (26.5, 4)], (160, 160, 160), 0.7, 130)
    # green showing through
    a.stroke([(11, 20), (19, 13)], (110, 160, 80), 1.1, 90)


@item("joint")
def _(a):
    paper_roll(a)


@item("roach")
def _(a):
    """What is left of a joint: a stub of burnt paper and the filter, ash on the end."""
    ang = np.radians(-45)
    a.shape(lambda d: d.polygon(rot_poly(16, 16, [(-6, -2.3), (2, -2.6), (3, 2.6), (-6, 2.3)], ang), fill=255), (176, 150, 108), (120, 94, 64), axis=1)
    a.shape(lambda d: d.polygon(rot_poly(16, 16, [(2, -2.8), (6.5, -2.4), (6.5, 2.4), (3, 2.8)], ang), fill=255), (70, 62, 56), (40, 36, 34), axis=1, outline=False)
    a.dots([(20.5, 11.5), (21.5, 12.7)], (150, 146, 140), 0.9)
    a.stroke([(11, 18), (16, 13)], (96, 130, 70), 0.7, 110)


def pipe(a, fill=None):
    def f(d):
        d.polygon([P(8, 11), P(20, 11), P(21, 25), P(10, 27), P(7, 18)], fill=255)
        d.polygon([P(20, 18), P(29, 22), P(29, 25), P(20, 24)], fill=255)
    a.shape(f, (150, 98, 58), (80, 50, 30), axis=0)
    a.stroke([(9, 14), (9.5, 24)], (200, 150, 100), 0.9, 160)
    a.stroke([(22, 21), (28, 24)], (40, 30, 24), 1.0, 220)
    a.stroke([(8, 12), (20, 12)], (60, 38, 22), 1.2)
    if fill:
        def g(d):
            d.ellipse([P(8.5, 6), P(19.5, 13.5)], fill=255)
        a.shape(g, fill[0], fill[1], axis=1)
        r = np.random.default_rng(8)
        a.dots([(r.uniform(10, 18), r.uniform(7, 12)) for _ in range(10)], fill[2], 0.5)
    else:
        a.shape(lambda d: d.ellipse([P(9, 9), P(19, 13.5)], fill=255), (35, 24, 18), (20, 12, 10), outline=False)


ITEMS["old_pipe"] = (lambda a: (pipe(a), a.done())[1])(Art())
ITEMS["stuffed_pipe"] = (lambda a: (pipe(a, ((110, 175, 60), (50, 115, 35), (235, 135, 40))), a.done())[1])(Art())
ITEMS["suspicious_pipe"] = (lambda a: (pipe(a, ((120, 90, 180), (60, 40, 110), (255, 235, 120))), a.done())[1])(Art())


@item("bong")
def _(a):
    a.shape(lambda d: (rrect(d, 12, 4, 20, 26, 3.5), d.polygon([P(12, 20), P(20, 20), P(24, 28), P(8, 28)], fill=255)), (205, 235, 240), (150, 195, 205), axis=0)
    a.shape(lambda d: d.polygon([P(10.5, 18), P(21.5, 18), P(23.4, 27), P(8.6, 27)], fill=255), (70, 150, 215), (40, 100, 170), axis=1, outline=False)
    a.stroke([(14, 6), (14, 17)], (255, 255, 255), 1.1, 150)
    a.shape(lambda d: (d.polygon([P(20, 17), P(27, 12), P(28, 15), P(20, 20)], fill=255)), (150, 170, 175), (100, 120, 125), axis=0)
    a.shape(lambda d: d.ellipse([P(24.5, 8.5), P(30, 14)], fill=255), (95, 100, 105), (60, 62, 66), axis=1)
    a.dots([(27, 11)], (120, 190, 70), 1.4)
    a.dots([(12.5, 23), (15.5, 21), (18, 24), (14, 26)], (210, 240, 255), 0.55, 210)


@item("herbal_salve")
def _(a):
    a.shape(lambda d: rrect(d, 5, 13, 27, 27, 3), (172, 178, 176), (110, 118, 116), axis=1)
    a.shape(lambda d: rrect(d, 4, 9, 28, 15, 2.4), (195, 200, 198), (130, 138, 136), axis=1)
    a.shape(lambda d: rrect(d, 8, 16.5, 24, 24.5, 1.6), (88, 160, 80), (50, 112, 55), axis=1, outline=False)
    hemp_leaf(a, 16, 23.2, 0.33, c1=(210, 245, 190), c2=(170, 220, 150))
    a.stroke([(5.5, 11), (26.5, 11)], (240, 244, 242), 0.7, 170)


@item("weed_brownie")
def _(a):
    def f(d):
        d.polygon([P(4, 11), P(22, 8), P(29, 13), P(27, 25), P(8, 28), P(3, 22)], fill=255)
    a.shape(f, (110, 70, 45), (62, 38, 26), axis=1)
    a.shape(lambda d: d.polygon([P(4, 11), P(22, 8), P(29, 13), P(10, 16)], fill=255), (150, 98, 62), (105, 68, 45), axis=1, outline=False)
    r = np.random.default_rng(9)
    a.dots([(r.uniform(6, 26), r.uniform(10, 16)) for _ in range(9)], (84, 150, 60), 0.9)
    a.dots([(r.uniform(6, 26), r.uniform(10, 16)) for _ in range(8)], (45, 30, 22), 0.7)
    a.dots([(r.uniform(8, 24), r.uniform(17, 26)) for _ in range(9)], (84, 55, 38), 0.8)
    a.stroke([(5, 13), (21, 10)], (190, 140, 95), 0.7, 130)


@item("deerstalker")
def _(a):
    a.shape(lambda d: d.pieslice([P(5, 9), P(27, 33)], 180, 360, fill=255), (156, 128, 88), (110, 84, 54), axis=1)
    a.shape(lambda d: (d.polygon([P(3, 21), P(13, 21), P(13, 26), P(3, 25)], fill=255), d.polygon([P(19, 21), P(29, 21), P(29, 25), P(19, 26)], fill=255)), (120, 92, 60), (86, 62, 40), axis=1)
    a.shape(lambda d: d.polygon([P(8, 21), P(24, 21), P(24, 24), P(8, 24)], fill=255), (92, 66, 42), (70, 50, 32), axis=1, outline=False)
    r = np.random.default_rng(10)
    for i in range(7):
        a.stroke([(8 + i * 2.6, 12), (8 + i * 2.6 + 4, 20)], (92, 70, 46), 0.45, 130)
        a.stroke([(8 + i * 2.6 + 4, 12), (8 + i * 2.6, 20)], (190, 165, 120), 0.4, 90)
    a.shape(lambda d: d.ellipse([P(14.5, 6), P(17.5, 9)], fill=255), (80, 56, 36), (60, 40, 26), axis=1)
    a.stroke([(10, 11), (13, 8.5)], (210, 190, 150), 0.6, 150)


def glass(a, x0, y0, x1, y1, fill, r=2.5, tint=(225, 245, 250)):
    a.shape(lambda d: rrect(d, x0, y0, x1, y1, r), tint, (170, 205, 215), axis=0)
    a.shape(lambda d: rrect(d, x0 + 1.2, y0 + (y1 - y0) * 0.3, x1 - 1.2, y1 - 1.2, max(r - 1, 1)), fill[0], fill[1], axis=1, outline=False)
    a.stroke([(x0 + 2, y0 + 2), (x0 + 2, y1 - 3)], (255, 255, 255), 0.9, 150)


@item("distillate")
def _(a):
    a.shape(lambda d: rrect(d, 12, 4, 20, 10, 1.2), (150, 105, 66), (96, 66, 40), axis=1)
    glass(a, 8, 10, 24, 29, ((250, 190, 55), (190, 115, 25)), 4)
    a.dots([(14, 18), (18, 22), (13, 25)], (255, 235, 150), 0.6, 210)


def cart_body(a, x, color, y0=8, y1=22, full=True):
    glass(a, x - 3.5, y0, x + 3.5, y1, (color, tuple(int(c * 0.6) for c in color)) if full else ((235, 245, 248), (200, 220, 226)), 2.2)
    a.shape(lambda d: rrect(d, x - 3.2, y1 - 0.5, x + 3.2, y1 + 3.5, 0.8), (205, 208, 212), (140, 146, 152), axis=0)
    a.shape(lambda d: rrect(d, x - 2.2, y0 - 2.8, x + 2.2, y0 + 0.8, 0.9), (205, 208, 212), (140, 146, 152), axis=0)


@item("empty_510_cart")
def _(a):
    cart_body(a, 16, (0, 0, 0), 6, 24, full=False)
    a.stroke([(16, 10), (16, 22)], (150, 175, 185), 0.5, 140)


@item("510_cart")
def _(a):
    cart_body(a, 16, (245, 185, 60), 6, 24)
    a.dots([(15, 14), (17.5, 18)], (255, 240, 170), 0.6, 210)


@item("510_battery")
def _(a):
    a.shape(lambda d: rrect(d, 12, 5, 20, 29, 2.2), (120, 128, 138), (58, 64, 74), axis=0)
    a.shape(lambda d: rrect(d, 13.6, 2, 18.4, 6.5, 1), (205, 208, 212), (140, 146, 152), axis=0)
    a.shape(lambda d: rrect(d, 13.7, 17, 18.3, 21.5, 1.4), (70, 70, 74), (45, 45, 50), axis=1, outline=False)
    a.dots([(16, 12)], (90, 255, 140), 1.2)
    a.stroke([(13.7, 8), (13.7, 26)], (215, 222, 230), 0.7, 130)


@item("510_pen")
def _(a):
    a.shape(lambda d: rrect(d, 12, 13, 20, 30, 2.2), (120, 128, 138), (58, 64, 74), axis=0)
    a.dots([(16, 24)], (90, 255, 140), 1.1)
    a.stroke([(13.7, 15), (13.7, 28)], (215, 222, 230), 0.7, 130)
    glass(a, 12.5, 2, 19.5, 13.5, ((245, 185, 60), (150, 100, 35)), 2)
    a.shape(lambda d: rrect(d, 13.8, 0.2, 18.2, 3, 0.8), (205, 208, 212), (140, 146, 152), axis=0)


@item("dispo_cart")
def _(a):
    a.shape(lambda d: rrect(d, 8, 9, 24, 27, 5), (248, 250, 250), (205, 212, 218), axis=0)
    a.shape(lambda d: rrect(d, 12.5, 4, 19.5, 11, 1.6), (225, 230, 234), (170, 178, 186), axis=0)
    a.shape(lambda d: rrect(d, 11, 13, 21, 22, 2), (150, 225, 215), (60, 170, 175), axis=1, outline=False)
    a.dots([(16, 17.5)], (255, 255, 255), 1.3, 230)
    a.stroke([(10.5, 14), (10.5, 24)], (255, 255, 255), 0.8, 170)


def bar(a, col):
    dark = tuple(int(c * 0.55) for c in col)
    a.shape(lambda d: rrect(d, 9, 7, 23, 30, 5), tuple(min(255, c + 25) for c in col), dark, axis=0)
    a.shape(lambda d: rrect(d, 12, 2, 20, 8.5, 1.8), (232, 236, 240), (175, 182, 190), axis=0)
    a.shape(lambda d: d.ellipse([P(11.5, 14), P(20.5, 22.5)], fill=255), (255, 255, 255), (225, 232, 240), axis=1, outline=False)
    a.shape(lambda d: (d.ellipse([P(12.6, 17.5), P(16.4, 21.2)], fill=255), d.ellipse([P(15, 16.2), P(19.4, 21.2)], fill=255)), (255, 255, 255), (225, 232, 240), axis=1, outline=False)
    a.stroke([(11, 9.5), (11, 27)], (255, 255, 255), 0.9, 120)
    a.dots([(16, 27.5)], (90, 255, 150), 0.65)


@item("thc_minecart")
def _(a):
    a.shape(lambda d: d.polygon([P(3, 18), P(29, 18), P(26, 28), P(6, 28)], fill=255), (150, 156, 164), (80, 86, 94), axis=1)
    a.stroke([(4.5, 20), (27.5, 20)], (205, 212, 220), 0.7, 150)
    a.shape(lambda d: d.rectangle([P(8, 5), P(24, 18)], fill=255), (110, 175, 60), (50, 115, 35), axis=1)
    a.stroke([(16, 5.5), (16, 17.5)], (40, 90, 30), 0.6, 160)
    a.stroke([(8.5, 11.5), (23.5, 11.5)], (40, 90, 30), 0.6, 160)
    r = np.random.default_rng(14)
    a.dots([(r.uniform(9, 23), r.uniform(6, 17)) for _ in range(9)], (238, 140, 46), 0.55)
    a.dots([(9, 29), (23, 29)], (45, 48, 54), 1.7)


for fid, fname, col, _ing in FLAV:
    a = Art()
    bar(a, col)
    ITEMS["nimbus_bar_" + fid] = a.done()

# ------------------------------------------------------------------------------------------------ block textures (32 x 32)
N = 32


def fbm(w, h, scale, r):
    small = r.random((h // scale + 2, w // scale + 2))
    return np.asarray(Image.fromarray((small * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC), float) / 255.0


def burlap(rgb, tintmul=None):
    r = np.random.default_rng(77)
    yy, xx = np.mgrid[0:N, 0:N]
    weave = ((xx // 2 + yy // 2) % 2).astype(float)
    over = np.where(((xx // 4 + yy // 4) % 2) == 0, np.sin((xx % 4) * np.pi / 3.0), np.sin((yy % 4) * np.pi / 3.0))
    lum = 0.78 + 0.12 * weave + 0.1 * over + 0.08 * (r.random((N, N)) - 0.5) + 0.1 * (fbm(N, N, 6, r) - 0.5)
    a = np.clip(np.array(rgb, float)[None, None, :] * lum[..., None], 0, 255)
    return Image.fromarray(a.astype(np.uint8), "RGB").convert("RGBA")


def woven(rgb, end=False):
    r = np.random.default_rng(78)
    yy, xx = np.mgrid[0:N, 0:N]
    if end:
        ring = np.sin((np.hypot(xx - 15.5, yy - 15.5)) * 1.1)
        lum = 0.85 + 0.12 * ring + 0.06 * (r.random((N, N)) - 0.5)
    else:
        basket = ((xx // 8 + yy // 8) % 2)
        strand = np.where(basket == 0, np.sin((xx % 8) * np.pi / 7.0), np.sin((yy % 8) * np.pi / 7.0))
        lum = 0.74 + 0.22 * strand + 0.07 * (r.random((N, N)) - 0.5)
    a = np.clip(np.array(rgb, float)[None, None, :] * lum[..., None], 0, 255)
    return Image.fromarray(a.astype(np.uint8), "RGB").convert("RGBA")


HEMP_RGB = (205, 178, 128)


def tint(rgb):
    return tuple(int(h * c / 255 * 1.15) for h, c in zip(HEMP_RGB, rgb))


def tintc(color):
    c = DYE_RGB[color]
    return tuple(int(min(255, (x * 0.8 + 255 * 0.2) * 0.86)) for x in c)


def planks_tex(base, dark, seed, w=N):
    r = np.random.default_rng(seed)
    yy, xx = np.mgrid[0:N, 0:w]
    plank = yy // 8
    grain = np.sin((xx * 0.5 + fbm(w, N, 8, r) * 6 + plank * 3) * 1.4) * 0.5 + 0.5
    lum = 0.8 + 0.2 * grain + 0.06 * (r.random((N, w)) - 0.5)
    lum[(yy % 8) == 7] *= 0.6
    lum[(yy % 8) == 0] *= 1.12
    a = np.clip(np.array(base, float)[None, None, :] * lum[..., None], 0, 255)
    return a


def crate(top_fill, planks, seed, bud_color):
    side = planks_tex(planks, None, seed)
    yy, xx = np.mgrid[0:N, 0:N]
    frame = (xx < 3) | (xx >= N - 3) | (yy < 3) | (yy >= N - 3) | (np.abs(xx - yy) < 2) | (np.abs(xx - (N - 1 - yy)) < 2)
    side[frame] = side[frame] * 0.62
    side[frame & ((xx % 3) == 0) & ((yy < 3) | (yy >= N - 3) | (xx < 3) | (xx >= N - 3))] += 30
    front = Image.fromarray(np.clip(side, 0, 255).astype(np.uint8), "RGB").convert("RGBA")
    d = ImageDraw.Draw(front)
    d.rectangle([5, 12, 26, 19], fill=(224, 214, 186))
    d.rectangle([5, 12, 26, 12], fill=(245, 238, 215))
    d.rectangle([5, 19, 26, 19], fill=(150, 140, 115))
    for i in range(7, 25, 3):
        d.line([i, 15, i + 1, 16], fill=(88, 70, 40))
    d.rectangle([13, 14, 18, 17], fill=bud_color)
    topim = planks_tex(planks, None, seed + 1)
    topim[(yy < 3) | (yy >= N - 3) | (xx < 3) | (xx >= N - 3)] *= 0.6
    top = Image.fromarray(np.clip(topim, 0, 255).astype(np.uint8), "RGB").convert("RGBA")
    if top_fill is not None:                         # a layer of the goods showing between the slats
        r = np.random.default_rng(seed + 9)
        td = ImageDraw.Draw(top)
        td.rectangle([4, 4, N - 5, N - 5], fill=top_fill[0])
        for _ in range(70):
            x, y = r.integers(5, N - 5), r.integers(5, N - 5)
            td.ellipse([x - 1.6, y - 1.6, x + 1.6, y + 1.6], fill=tuple(int(c * r.uniform(0.7, 1.15)) for c in top_fill[1]))
        for _ in range(30):
            x, y = r.integers(5, N - 6), r.integers(5, N - 6)
            td.point((x, y), fill=(235, 140, 45))
    return front, Image.fromarray(np.clip(side, 0, 255).astype(np.uint8), "RGB").convert("RGBA"), top


def thc_tex():
    r = np.random.default_rng(6)
    yy, xx = np.mgrid[0:N, 0:N]
    base = fbm(N, N, 3, r)
    lum = 0.55 + 0.6 * base + 0.14 * (r.random((N, N)) - 0.5)
    rgb = np.stack([60 + 90 * lum, 100 + 120 * lum, 30 + 40 * lum], axis=-1) * 0.9
    rgb[((xx % 16) < 1) | ((yy % 16) < 1)] *= 0.55
    for _ in range(46):
        x, y = r.integers(0, N), r.integers(0, N)
        rgb[y, x] = (238, 140, 46) if r.random() < 0.6 else (245, 250, 230)
    return Image.fromarray(np.clip(rgb, 0, 255).astype(np.uint8), "RGB").convert("RGBA")


def plant_art(stage=None, wild=False, bloom=None):
    a = Art()
    if bloom == "lower":
        for ang, ln in ((-70, 13), (-110, 13), (-30, 9), (-150, 9)):
            leaf(a, 16, 30, np.radians(ang), ln, 3.2, (95, 165, 85), (45, 110, 55))
        a.stroke([(16, 31), (16, 8)], (50, 110, 55), 1.5)
        for y in (24, 16):
            leaf(a, 16, y, np.radians(-35), 8, 2.4, (95, 165, 85), (45, 110, 55))
            leaf(a, 16, y - 2, np.radians(-145), 8, 2.4, (95, 165, 85), (45, 110, 55))
    elif bloom == "upper":
        a.stroke([(16, 31), (16, 14)], (50, 110, 55), 1.5)
        for ang in range(0, 360, 60):
            leaf(a, 16, 11, np.radians(ang), 9, 3.1, (205, 150, 235), (140, 80, 190))
        a.dots([(16, 11)], (255, 225, 110), 2.2)
        a.dots([(15, 10), (17.4, 11.5)], (255, 250, 190), 0.8)
        leaf(a, 16, 27, np.radians(-30), 7, 2.2, (95, 165, 85), (45, 110, 55))
    elif wild:
        a.stroke([(16, 31), (16, 10)], (60, 110, 40), 1.4)
        for sy in (28, 22, 16):
            hemp_leaf(a, 16, sy, 0.62, 1.0)
        for ang, ln in ((-60, 11), (-120, 11), (-20, 8), (-160, 8)):
            leaf(a, 16, 31, np.radians(ang), ln, 2.2, (80, 150, 55), (40, 100, 35))
    else:
        h = {0: 9, 1: 19, 2: 30}[stage]
        a.stroke([(16, 31), (16, 31 - h)], (62, 112, 40), 1.1 + stage * 0.35)
        if stage == 0:
            hemp_leaf(a, 12, 27, 0.4, 1.0)
            hemp_leaf(a, 20, 26, 0.4, 1.0)
        else:
            steps = [(27, 0.5), (22, 0.62), (17, 0.7)] if stage == 1 else [(29, 0.55), (24, 0.7), (19, 0.8), (14, 0.8), (9, 0.7)]
            for i, (sy, sz) in enumerate(steps):
                hemp_leaf(a, 16 + (3 if i % 2 else -3), sy, sz, 1.0)
            if stage == 2:
                a.dots([(15, 4), (17, 4.5), (16, 7)], (200, 235, 130), 1.6)
                a.stroke([(16, 3), (16, 10)], (110, 170, 60), 2.0)
    return a.done()


# ------------------------------------------------------------------------------------------------ writing everything
def write_item_textures():
    for k, im in ITEMS.items():
        wpng(im, R + f"textures/item/{k}.png")
    wpng(plant_art(wild=True), R + "textures/item/wild_hemp.png")
    wpng(plant_art(bloom="upper"), R + "textures/item/bliss_bloom.png")


def write_block_textures():
    B = R + "textures/block/"
    for s in range(3):
        wpng(plant_art(stage=s), B + f"hemp_{s}.png")
    wpng(plant_art(wild=True), B + "wild_hemp.png")
    wpng(plant_art(bloom="lower"), B + "bliss_bloom_bottom.png")
    wpng(plant_art(bloom="upper"), B + "bliss_bloom_top.png")
    wpng(thc_tex(), B + "thc.png")
    f, s, t = crate(None, (172, 128, 78), 21, (110, 170, 70))
    wpng(f, B + "hemp_crate_front.png"); wpng(s, B + "hemp_crate_side.png"); wpng(t, B + "hemp_crate_top.png")
    f, s, t = crate(((76, 128, 40), (110, 170, 55)), (150, 112, 70), 31, (90, 160, 55))
    wpng(f, B + "weed_crate_front.png"); wpng(s, B + "weed_crate_side.png"); wpng(t, B + "weed_crate_top.png")
    wpng(burlap(HEMP_RGB), B + "hemp_burlap.png")
    wpng(woven(HEMP_RGB), B + "woven_burlap.png")
    wpng(woven(HEMP_RGB, True), B + "woven_burlap_end.png")
    for c in DYES:
        t = tintc(c)
        wpng(burlap(tuple(int(x * 1.0) for x in t)), B + f"{c}_hemp_burlap.png")
        wpng(woven(t), B + f"{c}_woven_burlap.png")
        wpng(woven(t, True), B + f"{c}_woven_burlap_end.png")


def write_effect_icons():
    for name, col, glyph in (("peace", (150, 215, 140), "p"), ("buzz", (200, 225, 245), "b"), ("high", (190, 200, 96), "h")):
        a = Art(18)
        a.shape(lambda d: d.ellipse([P(1.5, 1.5), P(16.5, 16.5)], fill=255), col, tuple(int(c * 0.6) for c in col), axis=1)
        if glyph == "h":                      # a curl of smoke
            a.stroke([(5, 13), (8, 10), (7, 7), (10, 4.5), (12, 7), (11, 10), (14, 12)], (245, 248, 225), 1.2, 230)
            a.stroke([(5, 14.5), (13, 14.5)], (225, 232, 200), 0.8, 180)
        elif glyph == "p":
            for ang in (-90, -50, -130):
                leaf(a, 9, 12, np.radians(ang), 6.5 if ang == -90 else 5, 1.3, (240, 255, 235), (190, 235, 180))
        else:
            for i, (x, y, r) in enumerate(((6, 11, 3.2), (10.5, 8.5, 4), (13, 11.2, 2.8))):
                a.dots([(x, y)], (255, 255, 255), r)
        wpng(a.done(), R + f"textures/mob_effect/{name}.png")


def write_equipment():
    tex = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    r = np.random.default_rng(12)
    px = tex.load()
    yy, xx = np.mgrid[0:32, 0:64]
    for y in range(32):
        for x in range(64):
            if y < 16 and not (8 <= x < 40 and y < 8 or x < 32 and 8 <= y < 16 or 32 <= x < 64 and 8 <= y < 16 or 40 <= x < 56 and y < 8):
                pass
    def fill(x0, y0, x1, y1, base):
        for y in range(y0, y1):
            for x in range(x0, x1):
                chk = ((x // 2 + y // 2) % 2) * 14
                diag = 10 if (x + y) % 6 == 0 else 0
                n = int(r.integers(-6, 7))
                px[x, y] = (base[0] + chk + diag + n, base[1] + chk + diag + n, base[2] + chk // 2 + diag + n, 255)
    fill(0, 0, 32, 16, (140, 112, 76))           # head cube (8 x 8 x 8, doubled for the cap's thickness): top, bottom, sides
    fill(32, 0, 64, 16, (140, 112, 76))
    for x in range(0, 32):
        px[x, 8] = (70, 52, 34, 255)
        px[x, 9] = (88, 66, 44, 255)
    for x in range(8, 16):
        for y in range(8, 14):                    # the front peak and the ear flap
            px[x, y] = (96, 70, 44, 255)
    for x in range(16, 32):
        px[x, 14] = (80, 58, 38, 255)
    wpng(tex, R + "textures/entity/equipment/humanoid/deerstalker.png")
    wj(R + "equipment/deerstalker.json", {"layers": {"humanoid": [{"texture": "backrooms:deerstalker"}]}})


def block_name(n):
    return n.replace("_", " ").title()


def write_models_and_states():
    BM, BS, IT = R + "models/block/", R + "blockstates/", R + "items/"
    IM = R + "models/item/"

    def item_def(name, model):
        wj(IT + f"{name}.json", {"model": {"type": "minecraft:model", "model": model}})

    def flat_item(name):
        wj(IM + f"{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"backrooms:item/{name}"}})
        item_def(name, f"backrooms:item/{name}")

    for k in ITEMS:
        if k in ("joint", "bong"):             # 3D now: tools/make_weed_models.py draws them (eight burn stages; the glass beaker)
            continue
        flat_item(k)
    flat_item("wild_hemp"); flat_item("bliss_bloom")
    # the hemp crop: 8 ages over 3 pictures
    for s in range(3):
        wj(BM + f"hemp_{s}.json", {"parent": "minecraft:block/crop", "render_type": "cutout", "textures": {"crop": f"backrooms:block/hemp_{s}"}})
    wj(BS + "hemp.json", {"variants": {f"age={a}": {"model": f"backrooms:block/hemp_{[0, 0, 0, 1, 1, 1, 2, 2][a]}"} for a in range(8)}})
    wj(BM + "wild_hemp.json", {"parent": "minecraft:block/cross", "render_type": "cutout", "textures": {"cross": "backrooms:block/wild_hemp"}})
    wj(BS + "wild_hemp.json", {"variants": {"": {"model": "backrooms:block/wild_hemp"}}})
    wj(BM + "potted_wild_hemp.json", {"parent": "minecraft:block/flower_pot_cross", "render_type": "cutout", "textures": {"plant": "backrooms:block/wild_hemp"}})
    wj(BS + "potted_wild_hemp.json", {"variants": {"": {"model": "backrooms:block/potted_wild_hemp"}}})
    for half in ("bottom", "top"):
        wj(BM + f"bliss_bloom_{half}.json", {"parent": "minecraft:block/cross", "render_type": "cutout", "textures": {"cross": f"backrooms:block/bliss_bloom_{half}"}})
    wj(BS + "bliss_bloom.json", {"variants": {"half=lower": {"model": "backrooms:block/bliss_bloom_bottom"}, "half=upper": {"model": "backrooms:block/bliss_bloom_top"}}})
    item_def("hemp_crate", "backrooms:block/hemp_crate"); item_def("weed_crate", "backrooms:block/weed_crate")
    for c in ("hemp", "weed"):
        wj(BM + f"{c}_crate.json", {"parent": "minecraft:block/orientable", "textures": {"top": f"backrooms:block/{c}_crate_top", "front": f"backrooms:block/{c}_crate_front", "side": f"backrooms:block/{c}_crate_side"}})
        wj(BS + f"{c}_crate.json", {"variants": {f"facing={f}": {"model": f"backrooms:block/{c}_crate", "y": y} for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    wj(BM + "thc.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "backrooms:block/thc"}})
    wj(BS + "thc.json", {"variants": {"": {"model": "backrooms:block/thc"}}}); item_def("thc", "backrooms:block/thc")
    for n in ["hemp"] + DYES:
        b = f"{n}_hemp_burlap" if n != "hemp" else "hemp_burlap"
        wj(BM + f"{b}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{b}"}})
        wj(BS + f"{b}.json", {"variants": {"": {"model": f"backrooms:block/{b}"}}}); item_def(b, f"backrooms:block/{b}")
        w = f"{n}_woven_burlap" if n != "hemp" else "woven_burlap"
        wj(BM + f"{w}.json", {"parent": "minecraft:block/cube_column", "textures": {"end": f"backrooms:block/{w}_end", "side": f"backrooms:block/{w}"}})
        wj(BS + f"{w}.json", {"variants": {"axis=y": {"model": f"backrooms:block/{w}"}, "axis=x": {"model": f"backrooms:block/{w}", "x": 90, "y": 90},
                                           "axis=z": {"model": f"backrooms:block/{w}", "x": 90}}}); item_def(w, f"backrooms:block/{w}")


def burlap_ids():
    out = []
    for n in ["hemp"] + DYES:
        out.append(f"{n}_hemp_burlap" if n != "hemp" else "hemp_burlap")
        out.append(f"{n}_woven_burlap" if n != "hemp" else "woven_burlap")
    return out


def drop_table(name, entries, extra=None):
    wj(D + f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": entries})


def simple_drop(name, item_id=None):
    drop_table(name, [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": item_id or f"backrooms:{name}"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}])


def write_loot():
    for b in burlap_ids() + ["hemp_crate", "weed_crate", "thc"]:
        simple_drop(b)
    seeds = lambda lo, hi: {"type": "minecraft:item", "name": "backrooms:hemp_seeds", "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]}
    mature = {"condition": "minecraft:block_state_property", "block": "backrooms:hemp", "properties": {"age": "7"}}
    drop_table("hemp", [
        {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "backrooms:hemp_seeds"}]},
        {"rolls": 1, "conditions": [mature], "entries": [seeds(1, 3)]},
        {"rolls": 1, "conditions": [mature], "entries": [{"type": "minecraft:item", "name": "backrooms:hemp", "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 2}}]}]},
        {"rolls": 1, "conditions": [mature, {"condition": "minecraft:random_chance", "chance": 0.5}], "entries": [{"type": "minecraft:item", "name": "backrooms:weed"}]}])
    drop_table("wild_hemp", [{"rolls": 1, "entries": [seeds(1, 2)]}, {"rolls": 1, "conditions": [{"condition": "minecraft:random_chance", "chance": 0.35}], "entries": [{"type": "minecraft:item", "name": "backrooms:hemp"}]}])
    drop_table("potted_wild_hemp", [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "minecraft:flower_pot"}]}, {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "backrooms:wild_hemp"}]}])
    drop_table("bliss_bloom", [{"rolls": 1, "conditions": [{"condition": "minecraft:block_state_property", "block": "backrooms:bliss_bloom", "properties": {"half": "lower"}}, {"condition": "minecraft:survives_explosion"}],
                                "entries": [{"type": "minecraft:item", "name": "backrooms:bliss_bloom"}]}])


def shaped(name, pattern, key, result, count=1):
    wj(D + f"recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern, "key": key, "result": {"id": f"backrooms:{result}", "count": count}})


def shapeless(name, ings, result, count=1):
    wj(D + f"recipe/{name}.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": ings, "result": {"id": f"backrooms:{result}", "count": count}})


def write_recipes():
    b = lambda x: f"backrooms:{x}"
    shaped("hemp_cloth", ["HH", "HH"], {"H": b("hemp")}, "hemp_cloth", 2)
    shaped("hemp_burlap", ["CC", "CC"], {"C": b("hemp_cloth")}, "hemp_burlap", 4)
    shaped("woven_burlap", ["BB", "BB"], {"B": b("hemp_burlap")}, "woven_burlap", 4)
    for c in DYES:
        shapeless(f"{c}_hemp_burlap", [b("hemp_burlap"), f"minecraft:{c}_dye"], f"{c}_hemp_burlap")
        shapeless(f"{c}_woven_burlap", [b("woven_burlap"), f"minecraft:{c}_dye"], f"{c}_woven_burlap")
    shaped("hemp_crate", ["HHH", "HPH", "HHH"], {"H": b("hemp"), "P": "minecraft:oak_planks"}, "hemp_crate")
    shaped("weed_crate", ["WWW", "WPW", "WWW"], {"W": b("weed"), "P": "minecraft:oak_planks"}, "weed_crate")
    shaped("thc", ["WGW", "GWG", "WGW"], {"W": b("weed"), "G": "minecraft:gunpowder"}, "thc")
    shapeless("thc_minecart", [b("thc"), "minecraft:minecart"], "thc_minecart")
    shapeless("hemp_from_crate", [b("hemp_crate")], "hemp", 8)
    shapeless("weed_from_crate", [b("weed_crate")], "weed", 8)
    shapeless("joint", [b("weed"), "minecraft:paper"], "joint")
    shaped("old_pipe", ["PP", " S"], {"P": "minecraft:oak_planks", "S": "minecraft:stick"}, "old_pipe")
    shapeless("stuffed_pipe", [b("old_pipe"), b("weed")], "stuffed_pipe")
    shapeless("suspicious_pipe", [b("stuffed_pipe"), "minecraft:fermented_spider_eye"], "suspicious_pipe")
    shaped("bong", ["N", "G", "G"], {"N": "minecraft:iron_nugget", "G": "minecraft:glass_bottle"}, "bong")
    shapeless("herbal_salve", [b("hemp"), b("hemp"), "minecraft:honey_bottle"], "herbal_salve")
    shapeless("weed_brownie", ["minecraft:cocoa_beans", "minecraft:wheat", b("weed")], "weed_brownie", 2)
    shaped("deerstalker", ["LCL", "C C"], {"L": "minecraft:leather", "C": b("hemp_cloth")}, "deerstalker")
    shapeless("distillate", [b("weed"), "minecraft:glass_bottle", "minecraft:blaze_powder"], "distillate", 2)
    shaped("empty_510_cart", ["N", "P", "N"], {"N": "minecraft:iron_nugget", "P": "minecraft:glass_pane"}, "empty_510_cart", 2)
    shaped("510_battery", ["I", "R", "I"], {"I": "minecraft:iron_ingot", "R": "minecraft:redstone"}, "510_battery")
    shaped("dispo_cart", ["N", "D", "R"], {"N": "minecraft:iron_nugget", "D": b("distillate"), "R": "minecraft:redstone"}, "dispo_cart")
    for fid, _n, _c, ing in FLAV:
        shapeless(f"nimbus_bar_{fid}", [b("510_battery"), b("distillate"), b("distillate"), ing], f"nimbus_bar_{fid}")


def lang_entries():
    L = {}
    names = {"hemp": "Hemp", "hemp_seeds": "Hemp Seeds", "hemp_cloth": "Hemp Cloth", "weed": "Weed Bud", "joint": "Joint", "roach": "Roach", "old_pipe": "Old Pipe", "stuffed_pipe": "Stuffed Pipe",
             "suspicious_pipe": "Suspicious Pipe", "bong": "Bong", "herbal_salve": "Herbal Salve", "weed_brownie": "Weed Brownie", "deerstalker": "Deerstalker",
             "distillate": "Distillate", "empty_510_cart": "Empty 510 Cart", "510_cart": "510 Cart", "510_battery": "510 Battery", "510_pen": "510 Pen", "dispo_cart": "Dispo Cart", "thc_minecart": "Minecart with THC"}
    for k, v in names.items():
        L[f"item.backrooms.{k}"] = v
    for fid, fn, _c, _i in FLAV:
        L[f"item.backrooms.nimbus_bar_{fid}"] = f"Nimbus Bar ({fn})"
    L["block.backrooms.hemp"] = "Hemp"
    L["block.backrooms.wild_hemp"] = "Wild Hemp"
    L["block.backrooms.potted_wild_hemp"] = "Potted Wild Hemp"
    L["block.backrooms.bliss_bloom"] = "Bliss Bloom"
    L["block.backrooms.hemp_crate"] = "Hemp Crate"
    L["block.backrooms.weed_crate"] = "Weed Crate"
    L["block.backrooms.thc"] = "THC"
    L["block.backrooms.hemp_burlap"] = "Hemp Burlap"
    L["block.backrooms.woven_burlap"] = "Woven Burlap"
    for c in DYES:
        t = c.replace("_", " ").title()
        L[f"block.backrooms.{c}_hemp_burlap"] = f"{t} Hemp Burlap"
        L[f"block.backrooms.{c}_woven_burlap"] = f"{t} Woven Burlap"
    L["entity.backrooms.thc_minecart"] = "Minecart with THC"
    L["effect.backrooms.peace"] = "Peace"
    L["effect.backrooms.buzz"] = "Buzz"
    L["effect.backrooms.high"] = "High"
    L["message.backrooms.tolerance"] = "Tolerance"
    L["message.backrooms.bong_empty"] = "Nothing to pack the bowl with."
    L["message.backrooms.head_rush"] = "Head rush."
    L["message.backrooms.charged"] = "Recharged."
    L["message.backrooms.screwed"] = "Screwed together."
    L["message.backrooms.screw_on"] = "Hold a battery in your other hand to screw this on."
    L["message.backrooms.vape_empty"] = "Nothing left in it."
    L["message.backrooms.pen_dead"] = "The battery is flat."
    L["message.backrooms.bar_dead"] = "The bar's battery is flat."
    L["tooltip.backrooms.battery"] = "Battery: %s%%"
    L["tooltip.backrooms.hits"] = "Hits: %s / %s"
    L["tooltip.backrooms.recharge"] = "Hold redstone in your other hand and use to recharge."
    L["tooltip.backrooms.refill"] = "Hold distillate in your other hand and use to fill."
    L["tooltip.backrooms.screw_cart"] = "Hold a battery in your other hand and use to screw it on."
    L["tooltip.backrooms.pen_unscrew"] = "Sneak and use to unscrew the cart."
    L["tooltip.backrooms.disposable"] = "Disposable: no battery to worry about."
    L["tooltip.backrooms.rings"] = "Sneak while you exhale to blow a ring."
    for s, t in (("bong", "bong"), ("smoking", "smoking"), ("salve", "salve"), ("vape_pull", "vape pull"), ("vape_exhale", "vape exhale")):
        L[f"subtitles.backrooms.{s}"] = t.capitalize()
    L["subtitles.backrooms.thc_puff"] = "THC puffs"
    return L


def write_lang():
    p = R + "lang/en_us.json"
    d = json.load(open(p))
    d.update(lang_entries())
    json.dump(d, open(p, "w"), indent=1, ensure_ascii=False)


# ------------------------------------------------------------------------------------------------ sounds
SR = 44100


def write_sounds():
    r = np.random.default_rng(99)

    def noise(n):
        return r.standard_normal(n)

    def bp(x, lo, hi):
        f = np.fft.rfft(x)
        fr = np.fft.rfftfreq(len(x), 1 / SR)
        f[(fr < lo) | (fr > hi)] = 0
        return np.fft.irfft(f, len(x))

    def tt(sec):
        return np.arange(int(sec * SR)) / SR

    def save(name, x, gain=0.8):
        x = x / (np.max(np.abs(x)) + 1e-9) * gain
        os.makedirs(R + "sounds/nirvana", exist_ok=True)
        with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as fh:
            path = fh.name
        with wave.open(path, "wb") as wv:
            wv.setnchannels(1); wv.setsampwidth(2); wv.setframerate(SR)
            wv.writeframes((x * 32767).astype(np.int16).tobytes())
        subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", path, "-c:a", "libvorbis", "-q:a", "4", R + f"sounds/nirvana/{name}.ogg"], check=True)
        os.unlink(path)

    t = tt(1.9)                      # bong: a flame crackle, then water bubbling hard, then a long inhale
    bub = np.zeros(len(t))
    for s in np.linspace(0.15, 1.5, 22):
        i, n = int(s * SR), 2400
        k = np.arange(n) / SR
        f0 = r.uniform(300, 700)
        bub[i:i + n] += np.sin(2 * np.pi * (f0 + 900 * k) * k) * np.exp(-k * 38) * r.uniform(0.4, 1)
    save("bong", bub + bp(noise(len(t)), 600, 3500) * 0.12 * (t > 0.1) * (t < 1.6) + bp(noise(len(t)), 100, 900) * 0.2 * (t > 1.5) * np.exp(-(t - 1.5) * 3) * (t > 1.5))
    t = tt(1.4)                      # smoking: a soft draw and the crackle of burning leaf
    x = bp(noise(len(t)), 300, 2600) * np.sin(np.pi * np.clip(t / 1.1, 0, 1)) ** 2 * 0.5
    for s in r.uniform(0.0, 1.1, 18):
        i = int(s * SR); n = 500
        x[i:i + n] += noise(n) * np.exp(-np.arange(n) / SR * 600) * 0.5
    save("smoking", x)
    t = tt(0.9)                      # salve: lid unscrewing and a soft squish
    x = bp(noise(len(t)), 800, 5000) * np.abs(np.sin(2 * np.pi * 26 * t)) * (t < 0.4) * 0.35
    k = np.maximum(t - 0.45, 0)
    x += bp(noise(len(t)), 100, 1200) * np.exp(-k * 14) * (t > 0.45) * 0.8
    save("salve", x)
    t = tt(0.8)                      # vape pull: a quiet bubbling coil
    x = bp(noise(len(t)), 900, 7000) * np.sin(np.pi * np.clip(t / 0.75, 0, 1)) * 0.3 + np.sin(2 * np.pi * (1800 + 400 * np.sin(2 * np.pi * 9 * t)) * t) * 0.04 * np.sin(np.pi * np.clip(t / 0.75, 0, 1))
    save("vape_pull", x, 0.6)
    t = tt(1.2)                      # vape exhale: a long hushed breath
    save("vape_exhale", bp(noise(len(t)), 500, 6000) * np.exp(-t * 2.6) * np.minimum(1, t / 0.08), 0.55)
    t = tt(1.0)                      # THC: a soft whump and a hiss
    x = np.sin(2 * np.pi * 70 * t * np.exp(-t * 3)) * np.exp(-t * 6) + bp(noise(len(t)), 800, 8000) * np.exp(-t * 3.5) * 0.45
    save("thc_puff", x, 0.85)
    p = R + "sounds.json"
    d = json.load(open(p))
    for key, f, att in (("item.backrooms.bong", "bong", 16), ("item.backrooms.smoking", "smoking", 16), ("item.backrooms.salve", "salve", 16), ("item.backrooms.vape_pull", "vape_pull", 16),
                        ("item.backrooms.vape_exhale", "vape_exhale", 16), ("block.backrooms.thc_puff", "thc_puff", 32)):
        d[key] = {"subtitle": f"subtitles.backrooms.{f}", "sounds": [{"name": f"backrooms:nirvana/{f}", "attenuation_distance": att}]}
    json.dump(d, open(p, "w"), indent=1)


if __name__ == "__main__":
    write_item_textures()
    write_block_textures()
    write_effect_icons()
    write_equipment()
    write_models_and_states()
    write_loot()
    write_recipes()
    write_lang()
    write_sounds()
    print("nirvana: done")
