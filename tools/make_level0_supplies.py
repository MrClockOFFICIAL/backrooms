#!/usr/bin/env python3
"""Level 0's stockrooms (28 Dec: "Redo the shelving area, and make it so you can grab cans, bottles, and boxed foods off of the shelves"): dusty bent steel
shelves, everything that can stand on them (and what it looks like once it has gone off), the supply boxes shut and open, and the big stockroom's pallets,
fallen boxes and stepladder. Every brand on them is made up.

The goods' models are both the thing on the shelf and the item in the hand (level0/Goods.java, client/StockedShelf.java draws them where they stand).
Run after make_level0_loot.py and make_level0_things.py:

    PYTHONPATH=tools python3 tools/make_level0_supplies.py
"""
import json
import math
import os

import numpy as np
from PIL import Image, ImageDraw

import make_level0_things as T
from make_level0_things import B, C, D, FONT, R, big, clouds, flat, grime, img, metal, noise, over, put, rod, save, tilted

rng = np.random.default_rng(2912)
T.rng = T.M.rng = T.K.rng = T.M.P.rng = rng
def hand(h):
    """How a thing this tall, standing on the model's floor, is held and shown."""
    k = min(2.6, 13 / h); up = lambda s: round((8 - h / 2) * s, 2); q = {"gui": {"rotation": [14, 202, 0], "translation": [0, min(80, up(k)), 0], "scale": [k] * 3}, "fixed": {"rotation": [0, 180, 0], "translation": [0, up(2), 0], "scale": [2, 2, 2]},
         "ground": {"translation": [0, 3, 0], "scale": [1, 1, 1]}, "firstperson_righthand": {"rotation": [0, 195, 0], "translation": [.5, 7.2, 0], "scale": [.8, .8, .8]}, "thirdperson_righthand": {"rotation": [10, 200, 0], "translation": [0, 5.2, 1], "scale": [.85, .85, .85]}}
    for w in ("firstperson", "thirdperson"): q[w + "_lefthand"] = q[w + "_righthand"]
    return q


def stretch(n=64, blobs=4): return np.asarray(Image.fromarray((clouds(64, blobs) * 255).astype("uint8")).resize((n, n) if isinstance(n, int) else n, Image.BICUBIC), float) / 255


# ------------------------------------------------------------------------------------------------ labels
def fit(d, s, text, cx, y, size, w, fill):
    f = FONT(int(size * s)); k = d.textlength(text, font=f)
    if k > w * s: f = FONT(max(6, int(size * s * w * s / k))); k = d.textlength(text, font=f)
    d.text((cx * s - k / 2, y * s), text, font=f, fill=fill)


def beans(d, s, cx, y, r):
    for k, (a, b) in enumerate(((-.5, .1), (.35, -.3), (.2, .5), (-.3, -.55), (.75, .3))):
        x, q = cx + a * r, y + b * r; d.ellipse([(x - r * .42) * s, (q - r * .25) * s, (x + r * .42) * s, (q + r * .25) * s], fill=(150 - k * 7, 66, 32)); d.ellipse([(x - r * .25) * s, (q - r * .18) * s, (x) * s, (q - r * .05) * s], fill=(204, 116, 70))


def tomato(d, s, cx, y, r):
    d.ellipse([(cx - r) * s, (y - r * .85) * s, (cx + r) * s, (y + r * .9) * s], fill=(196, 44, 32)); d.ellipse([(cx - r * .6) * s, (y - r * .6) * s, (cx - r * .1) * s, (y - r * .2) * s], fill=(236, 120, 92))
    for a in range(5): d.line([(cx * s, (y - r * .7) * s), ((cx + r * .6 * math.cos(a * 1.25 - .4)) * s, (y - r * .7 + r * .34 * math.sin(a * 1.25 - .4)) * s)], fill=(64, 104, 48), width=int(1.4 * s))


def corn(d, s, cx, y, r):
    d.ellipse([(cx - r * .55) * s, (y - r) * s, (cx + r * .55) * s, (y + r) * s], fill=(236, 190, 60))
    for i in range(-2, 3):
        for j in range(-4, 5):
            if (i / 2.6) ** 2 + (j / 5) ** 2 < 1: d.ellipse([(cx + i * r * .2 - r * .08) * s, (y + j * r * .2 - r * .08) * s, (cx + i * r * .2 + r * .08) * s, (y + j * r * .2 + r * .08) * s], fill=(252, 220, 110))
    d.polygon([((cx - r * .7) * s, y * s), ((cx - r * .1) * s, (y + r * 1.1) * s), ((cx - r * .5) * s, (y + r) * s)], fill=(84, 124, 56)); d.polygon([((cx + r * .7) * s, y * s), ((cx + r * .1) * s, (y + r * 1.1) * s), ((cx + r * .5) * s, (y + r) * s)], fill=(98, 140, 62))


def loaf(d, s, cx, y, r):
    d.rounded_rectangle([(cx - r) * s, (y - r * .5) * s, (cx + r) * s, (y + r * .6) * s], int(r * .3 * s), fill=(206, 128, 106)); d.rounded_rectangle([(cx + r * .3) * s, (y - r * .5) * s, (cx + r) * s, (y + r * .6) * s], int(r * .3 * s), fill=(226, 158, 134))


def peach(d, s, cx, y, r):
    for a, c in ((-.4, (236, 150, 62)), (.45, (244, 170, 80))): d.ellipse([(cx + a * r - r * .6) * s, (y - r * .6) * s, (cx + a * r + r * .6) * s, (y + r * .6) * s], fill=c); d.arc([(cx + a * r - r * .3) * s, (y - r * .6) * s, (cx + a * r + r * .5) * s, (y + r * .6) * s], 100, 260, fill=(196, 96, 44), width=int(s))


def lemon(d, s, cx, y, r):
    d.ellipse([(cx - r) * s, (y - r * .7) * s, (cx + r) * s, (y + r * .7) * s], fill=(240, 212, 60)); d.ellipse([(cx - r * .7) * s, (y - r * .5) * s, (cx + r * .7) * s, (y + r * .5) * s], fill=(250, 238, 160))


def hills(d, s, cx, y, r):
    d.polygon([((cx - r * 1.5) * s, (y + r * .6) * s), ((cx - r * .4) * s, (y - r * .7) * s), ((cx + r * .3) * s, (y + r * .1) * s), ((cx + r * .8) * s, (y - r * .4) * s), ((cx + r * 1.5) * s, (y + r * .6) * s)], fill=(60, 110, 150))


def orange(d, s, cx, y, r):
    d.ellipse([(cx - r) * s, (y - r) * s, (cx + r) * s, (y + r) * s], fill=(240, 138, 36)); d.ellipse([(cx - r * .8) * s, (y - r * .8) * s, (cx + r * .8) * s, (y + r * .8) * s], fill=(250, 186, 96))
    for a in range(8): d.line([(cx * s, y * s), ((cx + r * .8 * math.cos(a * math.tau / 8)) * s, (y + r * .8 * math.sin(a * math.tau / 8)) * s)], fill=(240, 138, 36), width=int(s))


def almond(d, s, cx, y, r):
    d.polygon([(cx * s, (y - r) * s), ((cx + r * .62) * s, (y + r * .2) * s), ((cx + r * .3) * s, (y + r * .8) * s), ((cx - r * .3) * s, (y + r * .8) * s), ((cx - r * .62) * s, (y + r * .2) * s)], fill=(176, 120, 70))
    for a in (-.3, 0, .3): d.line([(cx * s, (y - r * .7) * s), ((cx + a * r) * s, (y + r * .7) * s)], fill=(132, 84, 44), width=int(.8 * s))


def rings(d, s, cx, y, r):
    d.pieslice([(cx - r * 1.3) * s, (y - r * .5) * s, (cx + r * 1.3) * s, (y + r * 1.5) * s], 0, 180, fill=(236, 232, 220)); d.ellipse([(cx - r * 1.3) * s, (y + r * .2) * s, (cx + r * 1.3) * s, (y + r * .8) * s], fill=(250, 248, 240))
    for k, (a, b) in enumerate(((-.8, .4), (-.3, .5), (.2, .4), (.7, .5), (0, .6), (-.5, .15), (.45, .15), (.1, -.35), (.5, -.7))): x, q = cx + a * r, y + b * r; d.ellipse([(x - r * .24) * s, (q - r * .16) * s, (x + r * .24) * s, (q + r * .16) * s], outline=((206, 150, 70), (196, 92, 60), (222, 176, 84))[k % 3], width=int(r * .1 * s) + 1)


def pasta(d, s, cx, y, r):
    d.ellipse([(cx - r * 1.3) * s, (y - r * .5) * s, (cx + r * 1.3) * s, (y + r * .9) * s], fill=(240, 236, 226))
    for k in range(17): a, b = k * 2.4, r * .95 * math.sqrt(k / 17); x, q = cx + b * math.cos(a) * 1.05, y + .15 * r + b * math.sin(a) * .5; d.arc([(x - r * .22) * s, (q - r * .2) * s, (x + r * .22) * s, (q + r * .2) * s], k * 50, k * 50 + 210, fill=(246, 176 + k % 3 * 10, 52), width=int(r * .12 * s) + 1)


def raisins(d, s, cx, y, r):
    for k in range(14): a, b = k * 2.4, r * math.sqrt(k / 14); x, q = cx + b * math.cos(a), y + b * math.sin(a) * .8; d.ellipse([(x - r * .2) * s, (q - r * .16) * s, (x + r * .2) * s, (q + r * .16) * s], fill=(74 + k % 3 * 12, 38, 48)); d.arc([(x - r * .14) * s, (q - r * .1) * s, (x + r * .1) * s, (q + r * .1) * s], 180, 330, fill=(140, 92, 100), width=int(.6 * s) + 1)


def biscuits(d, s, cx, y, r):
    for a, b in ((-.45, .25), (.35, .3), (0, -.25)):
        d.rounded_rectangle([(cx + (a - .55) * r) * s, (y + (b - .5) * r) * s, (cx + (a + .55) * r) * s, (y + (b + .5) * r) * s], int(r * .1 * s), fill=(222, 182, 112), outline=(176, 128, 66), width=int(.8 * s))
        for i in (-1, 0, 1):
            for j in (-1, 0, 1): d.ellipse([(cx + (a + i * .3) * r - .5) * s, (y + (b + j * .28) * r - .5) * s, (cx + (a + i * .3) * r + .5) * s, (y + (b + j * .28) * r + .5) * s], fill=(160, 114, 58))


#        id              words                          main colour       second colour     picture
CANS = {"can_beans": (("BAKED", "BEANS"), (56, 92, 128), (232, 220, 186), beans), "can_soup": (("TOMATO", "SOUP"), (176, 48, 38), (238, 228, 204), tomato), "can_corn": (("SWEET", "CORN"), (70, 112, 62), (242, 224, 150), corn),
        "can_meat": (("POTTED", "MEAT"), (196, 152, 66), (92, 40, 32), loaf), "shelf_peaches": (("SLICED", "PEACHES"), (88, 116, 70), (240, 178, 96), peach)}
BOTTLES = {"bottle_fizz": (("LEMON", "FIZZ"), (62, 104, 60), (240, 224, 120), lemon, (92, 128, 60), "tin_cap"), "bottle_water": (("SPRING", "WATER"), (70, 124, 168), (232, 240, 242), hills, (168, 202, 212), "cap_blue"),
           "bottle_orange": (("ORANGE", "DRINK"), (214, 104, 30), (250, 232, 190), orange, (232, 136, 40), "cap_white"), "shelf_almond_water": (("ALMOND", "WATER"), (150, 126, 92), (242, 234, 214), almond, (222, 216, 200), "cap_white")}
BOXES = {"box_rings": (("MORNING", "RINGS"), (206, 74, 44), (248, 226, 150), rings, (3.3, 6.5, 1.9)), "box_macaroni": (("MACARONI", "& CHEESE"), (44, 82, 138), (250, 206, 74), pasta, (3.3, 5.6, 1.5)),
         "box_raisins": (("RAISINS",), (122, 34, 56), (240, 206, 150), raisins, (2.8, 4.4, 1.8)), "shelf_crackers": (("PLAIN", "CRACKERS"), (190, 60, 46), (240, 228, 196), biscuits, (3.3, 5.2, 1.9))}
SPOILT = [n for n in (*CANS, *BOTTLES, *BOXES) if not n.startswith("shelf_")]


def fade(a, k=.16): return over(np.asarray(a, float) * .97, np.full(a.shape[:2], k), (206, 190, 150))


def can_label(n):
    words, main, second, pic = CANS[n]

    def draw(d, s):
        d.rectangle([0, 0, 64 * s, 48 * s], fill=main)
        for cx in (32, 0, 64):                                                                               # its front, and the same again round the back
            d.rectangle([(cx - 13) * s, 0, (cx + 13) * s, 48 * s], fill=second); d.rectangle([(cx - 13) * s, 0, (cx - 12) * s, 48 * s], fill=tuple(int(v * .6) for v in main)); d.rectangle([(cx + 12) * s, 0, (cx + 13) * s, 48 * s], fill=tuple(int(v * .6) for v in main))
            fit(d, s, "HALLWAY", cx, 2, 5, 20, main); d.line([((cx - 9) * s, 8.5 * s), ((cx + 9) * s, 8.5 * s)], fill=main, width=int(.7 * s))
            fit(d, s, words[0], cx, 9.5, 7.5, 22, (52, 36, 28) if n != "can_meat" else (244, 226, 190)); fit(d, s, words[1], cx, 16.5, 8.5, 22, (52, 36, 28) if n != "can_meat" else (244, 226, 190)); pic(d, s, cx, 34, 8)
            fit(d, s, "NET WT 16 OZ", cx, 43.4, 3.4, 20, (52, 36, 28))
        for y in range(6, 42, 3): d.rectangle([17 * s, y * s, (17 + 4 - y % 2) * s - 1, (y + .8) * s], fill=tuple(int(v * .5 + 110) for v in main))     # the small print
    return np.roll(fade(big(draw, 64, 48)), 4, 1)                                                              # so that the front is the side that faces north


def bottle_label(n):
    words, main, second, pic, *_ = BOTTLES[n]

    def draw(d, s):
        d.rectangle([0, 0, 64 * s, 32 * s], fill=second); d.rectangle([0, 0, 64 * s, 3 * s], fill=main); d.rectangle([0, 29 * s, 64 * s, 32 * s], fill=main)
        for cx in (32, 0, 64): pic(d, s, cx, 9.4, 5); fit(d, s, words[0], cx, 14.5, 7, 20, main); fit(d, s, words[1], cx, 20.5, 8, 20, tuple(int(v * .7) for v in main))
    return np.roll(fade(big(draw, 64, 32)), 4, 1)


def box_faces(n):
    words, main, second, pic, (w, h, z) = BOXES[n]; W, H = 64, int(64 * h / w)

    def front(d, s):
        d.rectangle([0, 0, W * s, H * s], fill=main); d.ellipse([-10 * s, H * .42 * s, (W + 10) * s, H * 1.3 * s], fill=second); fit(d, s, "HALLWAY BRAND", 32, 4, 6, 44, second)
        for k, t in enumerate(words): fit(d, s, t, 32, 12 + k * 13, 14, 56, (252, 246, 226))
        pic(d, s, 32, H * .72, 13); fit(d, s, "NET WT 12 OZ", 32, H - 8, 5, 40, (70, 44, 32))

    def side(d, s):
        d.rectangle([0, 0, 40 * s, H * s], fill=main); d.rectangle([4 * s, H * .22 * s, 36 * s, H * .8 * s], fill=(244, 238, 222)); fit(d, s, words[-1], 20, 5, 9, 34, second); fit(d, s, "FACTS", 20, H * .24, 7, 28, (30, 26, 24))
        for y in range(int(H * .36), int(H * .77), 4): d.line([(6 * s, y * s), ((22 + y % 9) * s, y * s)], fill=(70, 62, 56), width=int(s)); d.line([(30 * s, y * s), (34 * s, y * s)], fill=(70, 62, 56), width=int(s))

    def top(d, s):
        d.rectangle([0, 0, 64 * s, 32 * s], fill=main); d.line([(0, 15 * s), (64 * s, 15 * s)], fill=tuple(int(v * .55) for v in main), width=int(1.4 * s)); d.rectangle([22 * s, 10 * s, 42 * s, 16 * s], fill=tuple(int(v * .8) for v in main)); fit(d, s, "BEST BEFORE", 32, 20, 6, 44, second)
    return [fade(big(f, *z)) for f, z in ((front, (W, H)), (side, (40, H)), (top, (64, 32)))]


def rust_down(a):
    """Something has been running out from under the lid."""
    h, w = a.shape[:2]; y, x = np.mgrid[0:h, 0:w]; col = np.interp(np.arange(w), np.linspace(0, w, 17), rng.random(17)) ** 1.6; m = np.clip(col[None] * 1.5 - y / h * 1.1, 0, 1) * .85 + np.clip(stretch((w, h), 5) * 2 - 1.1, 0, 1) * .7
    return over(a, np.clip(m, 0, .95), (96, 52, 26))


def soaked(a, up=.55):
    """Wet from the bottom up, with a tide mark, and mould where it has stayed wet."""
    h, w = a.shape[:2]; y, x = np.mgrid[0:h, 0:w]; edge = h * (1 - up) + np.interp(np.arange(w), np.linspace(0, w, 7), rng.uniform(-.13, .13, 7) * h)[None]; wet = np.clip((y - edge) / 3, 0, 1)
    a = np.asarray(a, float) * (1 - .42 * wet)[..., None]; a = over(a, np.clip(1 - np.abs(y - edge) / 2.4, 0, 1) * .7, (86, 60, 34)); m = np.clip(stretch((w, h), 7) * 3.4 - 1.75, 0, 1) * np.clip(wet + .12, 0, 1)
    return over(over(a, m * .92, (62, 74, 58)), np.clip(m * 2.4 - 1.7, 0, 1) * .8, (188, 196, 180))


def liquid(c, murky=False):
    y, x = np.mgrid[0:64, 0:64]; a = flat(c, 64, .05, 4) * (.84 + .22 * np.sin(x * math.tau / 32) ** 2)[..., None]
    if murky: a = over(over(np.asarray(a) * .82, np.clip(stretch(64, 6) * 1.7 - .35, 0, 1) * .8, (150, 152, 122)), np.clip(y / 64 * 1.5 - .72 + stretch(64, 8) * .3, 0, 1) * .85, (84, 80, 56))
    else: a = over(a, (np.abs(x % 32 - 9) < 1.6) * .5, (255, 255, 250))
    return a


def materials():
    y, x = np.mgrid[0:64, 0:64]
    # shelf steel: painted grey once, dust lying on the flat of it with the rings of what stood there, and the slotted posts
    b = metal((124, 130, 126), 64, .3, .24, False); save("shelf_steel", b)
    dust = over(b, .52 + .34 * stretch(64, 4), (164, 154, 130))
    for _ in range(2):
        p, q, r = rng.uniform(6, 58), rng.uniform(6, 58), rng.uniform(5.4, 6.4); g = np.hypot(x - p, y - q); dust = over(over(dust, (g < r) * .28, (112, 116, 110)), np.clip(1 - np.abs(g - r) / 1.2, 0, 1) * .34, (92, 66, 40))
    save("shelf_dust", dust)
    p = over(metal((118, 126, 122), 64, .34, .2, False), np.clip(stretch(64, 6) * 2 - 1.15, 0, 1) * .8, (118, 66, 34)); im = img(p); d = ImageDraw.Draw(im)
    for k in range(8):
        for u in range(3, 64, 8): d.line([(u, k * 8 + 3), (u, k * 8 + 5)], fill=(44, 42, 38))
    save("shelf_post", im); save("tin", metal((186, 188, 186), 64, .2, .14, False)); save("tin_cap", metal((196, 170, 70), 64, .2, .1, False))
    save("tin_rust", over(metal((168, 164, 156), 64, .3, .2, False), np.clip(stretch(64, 6) * 2.2 - .9, 0, 1) * .85, (112, 62, 32)))
    for n, c in (("cap_blue", (64, 112, 168)), ("cap_white", (226, 224, 214)), ("card_grey", (166, 156, 138)), ("bag", (214, 212, 204))): save(n, grime(flat(c, 64, .05, 4), .25))
    # corrugated card: the flutes just showing through, scuffs, a stain; and its torn edge
    c = flat((176, 136, 88), 128, .05, 4) if False else np.asarray(Image.fromarray(np.asarray(flat((176, 136, 88), 64, .06, 4)).clip(0, 255).astype("uint8")).resize((128, 128), Image.BICUBIC), float)
    yy, xx = np.mgrid[0:128, 0:128]; c = c * (1 + .028 * np.sin(xx * math.tau / 5))[..., None] * (1 + rng.normal(0, .018, (128, 128)))[..., None]; c = over(c, np.clip(stretch(128, 5) * 1.8 - .95, 0, 1) * .4, (112, 78, 44)); im = img(c); d = ImageDraw.Draw(im)
    for _ in range(12): u, v, q = *rng.uniform(0, 128, 2), rng.normal(0, .6); n = rng.uniform(5, 26); d.line([(u, v), (u + n * math.cos(q), v + n * math.sin(q))], fill=(206, 170, 122) if rng.random() < .6 else (136, 98, 58))
    save("carton", im); save("carton_in", np.asarray(im, float) * .62)
    f = np.asarray(im.resize((64, 64)), float); g = 70 + 60 * np.abs(np.sin(x * math.pi / 5 + np.sin(y / 9))); save("carton_edge", np.stack([g * 1.35, g, g * .62], -1).clip(0, 220))
    base = np.asarray(im, float)

    def printed(fn, wet=.0):
        o = Image.fromarray(base.clip(0, 255).astype("uint8")).resize((512, 512), Image.BICUBIC); fn(ImageDraw.Draw(o), 4); a = np.asarray(o.resize((128, 128), Image.LANCZOS), float)
        a = base * .16 + a * .84; e = np.clip(1 - np.minimum(np.minimum(xx, 127 - xx), np.minimum(yy, 127 - yy)) / 9, 0, 1); a = over(a, e * stretch(128, 7) * .7, (120, 84, 48))
        if wet: a = over(np.asarray(a), np.clip((yy - 128 * (1 - wet) + 12 * np.sin(xx / 17)) / 4, 0, 1) * .42, (74, 50, 30))
        return a
    ink = (84, 54, 34)

    def face(d, s):
        fit(d, s, "HALLWAY BRAND", 64, 14, 13, 108, ink); d.rectangle([12 * s, 32 * s, 116 * s, 34 * s], fill=ink); fit(d, s, "ASSORTED FOODS", 64, 38, 11, 100, ink); fit(d, s, "24 x 16 OZ", 40, 56, 9, 60, ink)
        for k in range(2): u = 84 + k * 18; d.polygon([(u * s, 74 * s), ((u + 7) * s, 62 * s), ((u + 14) * s, 74 * s)], fill=ink); d.rectangle([(u + 5) * s, 73 * s, (u + 9) * s, 90 * s], fill=ink)
        d.line([(84 * s, 93 * s), (116 * s, 93 * s)], fill=ink, width=2 * s); fit(d, s, "THIS SIDE UP", 100, 95, 6, 36, ink); fit(d, s, "STORE LEVEL", 38, 74, 7, 48, ink)
        d.rectangle([14 * s, 88 * s, 62 * s, 116 * s], fill=(226, 218, 196)); [d.rectangle([(18 + k * 3.1) * s, 92 * s, (18 + k * 3.1 + (1.2 if k % 3 else 2.2)) * s, 106 * s], fill=(34, 30, 28)) for k in range(13)]; fit(d, s, "0 000 000 0", 38, 107, 6, 40, (34, 30, 28))
    save("carton_face", printed(face, .16))
    dry = lambda d, s: (fit(d, s, "KEEP DRY", 64, 30, 16, 90, ink), d.arc([44 * s, 58 * s, 84 * s, 98 * s], 180, 360, fill=ink, width=3 * s), d.line([(64 * s, 58 * s), (64 * s, 104 * s)], fill=ink, width=2 * s))

    def big(w, h, prints, wet):
        """A side of a box w by h, with its prints [(what, left, top, how wide)] on it, all in sixteenths; the picture is square whatever the side is."""
        W, H, q = int(w * 12), int(h * 12), im.resize((166, 166), Image.BICUBIC).convert("RGB"); o = Image.new("RGB", (W, H)); [o.paste(q, (u, v)) for u in range(0, W, 166) for v in range(0, H, 166)]
        for fn, u, v, k in prints:
            box = (int(u * 12), int(v * 12), int((u + k) * 12), int((v + k * .86) * 12)); c = o.crop(box).resize((512, 512), Image.BICUBIC); fn(ImageDraw.Draw(c), 4); o.paste(c.resize((box[2] - box[0], box[3] - box[1]), Image.LANCZOS), box[:2])
        a = np.asarray(o.resize((256, 256), Image.LANCZOS), float); v, u = np.mgrid[0:256, 0:256]; e = np.clip(1 - np.minimum(np.minimum(u, 255 - u) * w, np.minimum(v, 255 - v) * h) / 256 / 1.1, 0, 1)
        grain = np.asarray(img(stretch(128, 7)[..., None] * (255, 255, 255)).resize((256, 256)), float)[..., 0] / 255; a = over(a, e * grain * .7, (120, 84, 48))
        return over(np.asarray(a, float), np.clip((v - 256 * (1 - wet / h * 11) + 20 * np.sin(u / 34)) / 8, 0, 1) * .42, (74, 50, 30))
    for n, (x0, z0, x1, z1, h) in SIZES.items():
        for side, w in (("face", x1 - x0), ("side", z1 - z0)):
            fn = face if side == "face" else dry; other = dry if side == "face" else face; k = min(w * .92, h * 1.05)
            at = [(fn, (w - k) / 2, (h - k * .86) / 2, k)]
            if h > w * 1.4: at = [(fn, (w - k) / 2, h * .12, k), (other, (w - k) / 2, h * .92 - k * .86, k)]
            if w > h * 1.4: at = [(fn, w * .04, (h - k * .86) / 2, k), (other, w * .96 - k, (h - k * .86) / 2, k)]
            save(f"box_{n}_{side}", big(w, h, at, .12 + .1 * rng.random()))
    save("carton_side", printed(lambda d, s: (fit(d, s, "KEEP DRY", 64, 30, 16, 90, ink), d.arc([44 * s, 58 * s, 84 * s, 98 * s], 180, 360, fill=ink, width=3 * s), d.line([(64 * s, 58 * s), (64 * s, 104 * s)], fill=ink, width=2 * s)), .26))
    save("carton_top", printed(lambda d, s: d.line([(0, 64 * s), (128 * s, 64 * s)], fill=(70, 46, 28), width=int(1.6 * s))))
    tape = flat((196, 160, 104), 64, .04, 4) * (.95 + .08 * np.sin(y / 2.2 + 3 * np.sin(x / 11)))[..., None]; save("box_tape", over(tape, np.clip(stretch(64, 7) * 2 - 1.15, 0, 1) * .5, (238, 216, 170)))
    film = np.zeros((64, 64, 4)); film[..., :3] = 214; film[..., 3] = 34 + 70 * np.clip(np.sin((x + y * .6 + 6 * np.sin(y / 7)) / 3.1), 0, 1) ** 5 + 40 * stretch(64, 6); save("film", Image.fromarray(film.clip(0, 255).astype("uint8"), "RGBA"))
    deck = np.asarray(Image.open(T.OUT + "w_pale.png").convert("RGB").resize((64, 64)), float); save("pallet", over(over(deck * .8, .3, (120, 108, 92)), np.clip(stretch(64, 6) * 2 - 1.2, 0, 1) * .5, (60, 48, 38)))
    save("alu", metal((184, 186, 184), 64, .12, .16, False)); save("dark_in", flat((38, 30, 22), 64, .1, 4))
    for n in CANS:
        a = can_label(n); save(n, grime(a, .22))
        if n in SPOILT: save("bad_" + n, rust_down(grime(a, .3)))
    for n in BOTTLES:
        a = bottle_label(n); save(n, grime(a, .16)); save(n + "_in", liquid(BOTTLES[n][4]))
        if n in SPOILT: save("bad_" + n, rust_down(grime(a, .4)) * .5 + np.asarray(a) * .5); save("bad_" + n + "_in", liquid(BOTTLES[n][4], True))
    for n in BOXES:
        for k, a in zip(("", "_side", "_top"), box_faces(n)):
            save(n + k, grime(a, .2))
            if n in SPOILT: save("bad_" + n + k, soaked(a) if k != "_top" else over(a * .8, np.clip(stretch((64, 32), 6) * 2 - .9, 0, 1) * .8, (62, 74, 58)))


# ------------------------------------------------------------------------------------------------ what stands on them
def wrap(x, z, r, a, b, t, cap=None, ends=""):
    """A round thing with one picture going once round it, its front to the north."""
    e = C("y", x, z, r, t, a, b, 8, cap or t, ends)
    for q in e:
        turn = q.get("rotation", {}).get("angle", 0)
        for f, h in (("south", 0), ("east", 90), ("north", 180), ("west", 270)):
            if f in q["faces"]: k = ((h + turn) / 45) % 8; q["faces"][f]["uv"] = [k * 2, 0, k * 2 + 2, 16]
    return e


def can(n, bad=False, full=1.0, opened=False):
    r, h = (1.56, 4.5) if n != "can_meat" else (1.62, 3.0); t, tin = ("bad_" if bad else "") + n, "tin_rust" if bad else "tin"
    e = C("y", 8, 8, r, tin, 0, .26, 8) + C("y", 8, 8, r, tin, h - .26, h, 8, ends="" if opened else "b" if not bad else "ab")
    if bad:                                                                                                    # blown: its middle and both its ends pushed out
        for k, (a, b, g) in enumerate(((.2, h * .24, .0), (h * .24, h * .5, .16), (h * .5, h * .76, .19), (h * .76, h - .2, .03))):
            q = wrap(8, 8, r - .05 + g, a, b, t, tin, "ab")
            for s in q:
                for f in ("south", "east", "north", "west"):
                    if f in s["faces"]: s["faces"][f]["uv"][1::2] = [round(16 * (1 - b / h), 2), round(16 * (1 - a / h), 2)]
            e += q
        e += C("y", 8, 8, r * .84, tin, h, h + .2, 8) + C("y", 8, 8, r * .6, tin, h + .2, h + .38, 8) + C("y", 8, 8, r * .3, tin, h + .38, h + .46, 8) + D8(8, 9.3, h - .7, r)
        return tilted(e, (8, 0, 8), x=2.2, z=-1.5)
    e += wrap(8, 8, r - .05, .2, h - .2, t)
    if opened:
        e += C("y", 8, 8, r - .12, {"can_beans": "can_beans", "can_soup": "can_soup"}.get(n, n), h * .15, max(.4, h * (.18 + .7 * full)), 8, cap="food_" + n[4:], ends="b") + tilted(C("y", 8, 8 + r, r * .9, "tin", h, h + .1, 8), (8, h, 8 + r * .2), x=-62)
    else: e += C("y", 8, 8, r * .7, tin, h, h + .05, 8, ends="b") + C("y", 8, 8, r * .5, tin, h + .05, h + .09, 8, ends="b")
    return e


def D8(x, z, y, r):
    """What has run down its side."""
    return [B(x - .5, y - 1.5, z - .02, x - .1, y + .3, z + .34, "tin_rust"), B(x + .3, y - .7, z - .1, x + .6, y + .3, z + .26, "tin_rust")]


def bottle(n, bad=False, full=1.0):
    t, l, cap = ("bad_" if bad else "") + n, ("bad_" if bad else "") + n + "_in", BOTTLES[n][5]; r, h = 1.36, 6.6; w = .1 if bad else 0; top = .25 + 4.55 * full
    e = C("y", 8, 8, r - .14, l, 0, .3, 8) + C("y", 8, 8, r + w, l, .28, min(1.35, top), 8) + wrap(8, 8, r + .03 + w, 1.3, 3.75, t) + (C("y", 8, 8, r + w, l, 3.7, min(4.5, top), 8) if top > 3.75 else [])
    clear = "water_glass" if full < 1 else l
    if full < .8: e += C("y", 8, 8, r - .02, "water_glass", 3.7, 4.5, 8)
    e += C("y", 8, 8, r * .8, clear, 4.45, 4.95, 8) + C("y", 8, 8, r * .56, clear, 4.9, 5.35, 8) + C("y", 8, 8, r * .4, clear, 5.3, 6.1, 8)
    if full == 1: e += C("y", 8, 8, .66, cap, 5.95, h, 8) + C("y", 8, 8, .74, cap, 5.9, 6.05, 8)
    return tilted(e, (8, 0, 8), z=1.4) if bad else e


def carton(n, bad=False, opened=False):
    w, h, z = BOXES[n][4]; t = ("bad_" if bad else "") + n; x0, x1, z0, z1 = 8 - w / 2, 8 + w / 2, 8 - z / 2, 8 + z / 2; F = (0, 0, 16, 16)
    def panel(y0, y1, dx=0.0, dz=0.0, lid=True):
        v = (16 * (1 - y1 / h), 16 * (1 - y0 / h)); u = (0, v[0], 16, v[1]); q = {"north": (t, u), "south": (t, u), "east": (t + "_side", u), "west": (t + "_side", u)}
        if lid: q["up"] = (t + "_top", F)
        q["down"] = ("card_grey", F); return {"from": [round(x0 - dx, 3), round(y0, 3), round(z0 - dz, 3)], "to": [round(x1 + dx, 3), round(y1, 3), round(z1 + dz, 3)], "faces": {k: {"uv": [round(a, 2) for a in b], "texture": "#" + s} for k, (s, b) in q.items()}}
    if bad:                                                                                                    # its wet foot has spread, the rest has sunk into it and leans, and the top has come open
        e = [panel(0, h * .22, .16, .2), panel(h * .2, h * .5, .08, .1)] + tilted([panel(h * .48, h * .94)], (8, h * .5, 8), x=5, z=-4.5)
        return e + tilted([B(x0, h * .93, z0 - 1.0, x1, h * .93 + .08, z0 + .25, t + "_top")], (8, h * .93, z0 + .2), x=28, z=-4)
    if not opened: return [panel(0, h)] + [B(x0 + .02, h, 7.9, x1 - .02, h + .05, z1 - .02, t + "_top", "d")]
    return [panel(0, h, lid=False), B(x0 + .15, h - .7, z0 + .15, x1 - .15, h + .35, z1 - .15, "bag")] + tilted([B(x0, h, z0 - .05, x1, h + .07, z0 + .9, t + "_top")], (8, h, z0), x=74) + tilted([B(x0, h, z1 - .9, x1, h + .07, z1 + .05, t + "_top")], (8, h, z1), x=-66)


def food():
    y, x = np.mgrid[0:64, 0:64]
    for n, c, dot in (("beans", (150, 66, 30), (198, 116, 62)), ("soup", (190, 54, 30), (214, 88, 52)), ("corn", (226, 186, 70), (250, 220, 112)), ("meat", (196, 122, 104), (222, 160, 140))):
        im = img(flat(c, 64, .1, 4)); d = ImageDraw.Draw(im)
        for _ in range(60 if n != "soup" else 5): p, q, r = *rng.uniform(0, 64, 2), 4.2 if n == "beans" else 3; d.ellipse([p - r, q - r * .7, p + r, q + r * .7], fill=dot, outline=tuple(int(v * .7) for v in c))
        save("food_" + n, im)


# ------------------------------------------------------------------------------------------------ shelves
BOARDS = (1.6, 9.6)


def boards(bent=False):
    e = []
    for k, y in enumerate(BOARDS):
        top = [B(0, y - .16, 1.2, 16, y, 14.8, "shelf_steel", "uew"), D("u", 0, 1.2, 16, 14.8, y, "shelf_dust", (0, 1.2, 16, 14.8))]
        lip = lambda z, a, b, d=0: [B(a, y - .95 - d, z, b, y - .02 - d, z + .22, "shelf_steel", "ew" if not d else ""), B(a, y - .98 - d, z - .3 if z > 8 else z + .2, b, y - .86 - d, z if z > 8 else z + .5, "shelf_steel", "ew")]
        if bent and k: e += top + lip(14.6, 0, 16) + lip(1.18, 0, 5.2) + lip(1.18, 11.6, 16) + tilted(lip(1.0, 5.0, 8.6), (5.0, y - .5, 1.1), y=8, z=-7) + tilted(lip(1.0, 8.4, 11.8), (11.8, y - .5, 1.1), y=-9, z=8)
        else: e += top + lip(1.18, 0, 16) + lip(14.6, 0, 16)
    return e


def post(x=0):
    """An upright of slotted angle at each side, with its bolts, at the low end of x."""
    e = []
    for z, s in ((.9, 1), (15.1, -1)):
        a, b = sorted((z, z + s * .18)); c, d = sorted((z, z + s * 1.5)); e += [B(x - .75, 0, a, x + .75, 16, b, "shelf_post", "ud"), B(x - .09, 0, c, x + .09, 16, d, "shelf_post", "ud")]
        for y in BOARDS: e += T.K.bolts("n" if s > 0 else "s", [(x - .4, y - .5), (x + .4, y - .5)], z, "steel", .17)
    return e


def end():
    """The end of a run: a crossed pair of flat braces."""
    return rod((.0, .6, 1.6), (.0, 15.6, 14.4), .16, "shelf_steel", 4) + rod((.12, 15.6, 1.6), (.12, .6, 14.4), .16, "shelf_steel", 4)


def small_box(x, y, z, w, h, d, flaps=True):
    e = [B(x, y, z, x + w, y + .15, z + d, "carton_in"), B(x, y, z, x + w, y + h, z + .14, "carton"), B(x, y, z + d - .14, x + w, y + h, z + d, "carton"), B(x, y, z, x + .14, y + h, z + d, "carton"), B(x + w - .14, y, z, x + w, y + h, z + d, "carton")]
    if flaps: e += tilted([B(x, y + h, z - 2, x + w, y + h + .12, z, "carton")], (x, y + h, z), x=38) + tilted([B(x, y + h, z + d, x + w, y + h + .12, z + d + 2, "carton")], (x, y + h, z + d), x=52)
    return e


def junk(k):
    y = BOARDS[0] + .01
    if k == 0: return tilted(small_box(3.4, y, 4.2, 7.6, 3.6, 6.8), (7, y, 7.5), y=11) + tilted([B(4.6, y + .2, 5.4, 6.6, y + 3.4, 7.2, "bag")], (5.6, y, 6), x=9, z=12)
    lying = T.turned(can("can_soup", opened=True, full=0), T.matrix(0, 34, 90), (8, 0, 8), (4.2, y + 1.55, 2.0))
    return tilted([B(1.8, y, 3.2, 11.8, y + .22, 12.4, "carton", ""), B(6.5, y + .2, 3.0, 6.9, y + .26, 12.6, "carton_edge")], (7, y, 8), y=-9) + tilted([B(2.6, y + .24, 4.0, 11.0, y + .44, 11.0, "carton")], (7, y, 8), y=13) + lying


# ------------------------------------------------------------------------------------------------ boxes, and the big stockroom's things
# the other sizes a box comes in: from x and z to x and z, and how tall, in sixteenths. The ones over 16 fill more blocks than one
SIZES = {"small": (3.6, 4.2, 12.4, 11.8, 7.4), "flat": (1.0, 2.2, 15.0, 13.8, 6.4), "slim": (4.2, 4.4, 11.8, 11.6, 29.6), "tall": (1.2, 1.4, 14.8, 14.6, 28.8), "long": (1.0, 1.8, 31.0, 14.2, 12.2), "large": (.8, .8, 31.2, 15.2, 28.0)}


def sized_box(n, opened):
    """The same box in another size: its lid shut and taped, or its flaps up and out."""
    x0, z0, x1, z1, h = SIZES[n]; F = (0, 0, 16, 16); e = []; m = (z0 + z1) / 2; w = min(1.0, (z1 - z0) * .08)
    for f, p, q, at, t in (("n", x0, x1, z0, "face"), ("s", x0, x1, z1, "face"), ("w", z0, z1, x0, "side"), ("e", z0, z1, x1, "side")):
        e.append(D(f, p, 0, q, h, at, f"box_{n}_{t}", F))
        if opened: e.append(D({"n": "s", "s": "n", "w": "e", "e": "w"}[f], p, .3, q, h, at + (.16 if at in (x0, z0) else -.16), "carton_in", F))
    e.append(D("d", x0, z0, x1, z1, 0, "carton", F)); cx = (x0 + x1) / 2
    if not opened:
        e += tilted([B(x0, h - .02, z0, x1, h + .2, m - .02, "carton_top")], (cx, h, z0), x=-.9) + [B(x0, h - .02, m + .02, x1, h + .2, z1, "carton_top")]
        for p, q in ((x0, x1),) if x1 - x0 < 16 else ((x0, 15.98), (15.98, x1)): e.append(B(p - .03, h + .22, m - w, q + .03, h + .28, m + w, "box_tape"))
        d1, d2 = min(3.4, h * .3), min(2.6, h * .24); e += [B(x0 - .05, h - d1, m - w, x0 - .01, h + .27, m + w, "box_tape"), B(x1 + .01, h - d2, m - w, x1 + .05, h + .27, m + w, "box_tape")]
        return e + (tilted([B(x0 - .1, h - 2.0, z0 - .1, x0 + 1.7, h + .12, z0 + 1.7, "carton")], (x0, h, z0), x=9, z=-8) if h > 10 else [])
    e += [D("u", x0 + .1, z0 + .1, x1 - .1, z1 - .1, .35, "carton_in", F)] + [B(p, h - .02, q, p2, h + .02, q2, "carton_edge") for p, q, p2, q2 in ((x0, z0, x1, z0 + .17), (x0, z1 - .17, x1, z1), (x0, z0, x0 + .17, z1), (x1 - .17, z0, x1, z1))]
    k = min(6.2, (z1 - z0) * .46); high = h > 20; j = min(k, 4.6)                                            # a tall one's flaps have fallen open and hang
    e += tilted([B(x0 + .2, h, z0 - k, x1 - .2, h + .18, z0, "carton")], (cx, h, z0), x=-58 if high else 34) + tilted([B(x0 + .2, h, z1, x1 - .2, h + .18, z1 + k, "carton")], (cx, h, z1), x=22 if high else -56)
    e += tilted([B(x0 - j, h, z0 + .2, x0, h + .18, z1 - .2, "carton")], (x0, h, m), z=64 if high else -24) + tilted([B(x1 - j * .2, h, z0 + .2, x1, h + .18, z1 - .2, "carton")] if x1 > 16 else [B(x1, h, z0 + .2, x1 + j, h + .18, z1 - .2, "carton")], (x1, h, m), z=-40 if high else 60 if x1 < 16 else 0)
    for _ in range(5 if x1 < 16 else 9): r = rng.uniform(1.0, 1.9); x, z = rng.uniform(x0 + r + .6, x1 - r - .6), rng.uniform(z0 + r + .4, z1 - r - .4); e += tilted([B(x - r, .4, z - r * .7, x + r, .4 + r * .9, z + r * .7, "bag")], (x, .8, z), *rng.uniform(-30, 30, 3))
    return e


def supply_box(opened):
    a, b, h, F = 1.1, 14.9, 11.4, (0, 0, 16, 16); e = []
    for f, at, t in (("n", a, "carton_face"), ("s", b, "carton_face"), ("w", a, "carton_side"), ("e", b, "carton_side")):
        e.append(D(f, a, 0, b, h, at, t, F))
        if opened: e.append(D({"n": "s", "s": "n", "w": "e", "e": "w"}[f], a, .3, b, h, at + (.16 if at == a else -.16), "carton_in", F))
    e += [D("d", a, a, b, b, 0, "carton", F)]
    if not opened:                                                                                             # two flaps, not quite level, taped over and the tape run down each end; a corner knocked in
        e += tilted([B(a, h - .02, a, b, h + .2, 7.98, "carton_top")], (8, h, a), x=-1.1) + [B(a, h - .02, 8.02, b, h + .2, b, "carton_top")]
        e += [B(a - .03, h + .22, 7.0, b + .03, h + .28, 9.0, "box_tape"), B(a - .05, h - 3.4, 7.0, a - .01, h + .27, 9.0, "box_tape"), B(b + .01, h - 2.7, 7.0, b + .05, h + .27, 9.0, "box_tape")] + tilted([B(b + .02, h - 3.6, 7.05, b + .07, h - 2.7, 8.95, "box_tape")], (b, h - 2.7, 8), z=24)
        return e + tilted([B(a - .1, h - 2.0, a - .1, a + 1.7, h + .12, a + 1.7, "carton")], (a, h, a), x=9, z=-8)
    e += [D("u", a + .1, a + .1, b - .1, b - .1, .35, "carton_in", F)] + [B(x, h - .02, z, x2, h + .02, z2, "carton_edge") for x, z, x2, z2 in ((a, a, b, a + .17), (a, b - .17, b, b), (a, a, a + .17, b), (b - .17, a, b, b))]
    flap = lambda k: B(a + .2, h, a - 6.4, b - .2, h + .18, a, "carton")
    e += tilted([flap(0), B(a + 5.6, h + .19, a - 6.6, a + 7.8, h + .24, a - .4, "box_tape")], (8, h, a), x=34) + T.turned(tilted([flap(1)], (8, h, a), x=52), T.matrix(0, 180, 0), (8, 0, 8))
    for q, an in ((90, 20), (270, 61)): e += T.turned(tilted([B(a + .2, h, a - 4.8, b - .2, h + .18, a, "carton")], (8, h, a), x=an), T.matrix(0, q, 0), (8, 0, 8))
    for _ in range(9): x, z, s = rng.uniform(3, 12), rng.uniform(3, 12), rng.uniform(1.2, 2.2); e += tilted([B(x - s, .4, z - s * .7, x + s, .4 + s * .9, z + s * .7, "bag")], (x, .8, z), *rng.uniform(-35, 35, 3))
    return e


def pallet(load):
    e = [B(x, .7, 0, x + 1.5, 2.1, 16, "pallet") for x in (.2, 7.25, 14.3)] + [B(0, .0, z, 16, .7, z + 2.2, "pallet") for z in (.2, 6.9, 13.6)]
    tops = [(z, 2.1) for z in (.1, 3.4, 6.7, 10.0, 13.5)]
    for k, (z, y) in enumerate(tops):
        if k == 3 and not load: e += [B(0, y, z, 6.4, y + .6, z + 2.4, "pallet")] + tilted([B(9.4, y, z, 16, y + .6, z + 2.4, "pallet")], (15, y, z), y=7, z=-5)
        else: e.append(B(0, y, z, 16, y + .6, z + 2.4, "pallet"))
    if not load: return e
    F = (0, 0, 16, 16)
    def crate(x, y, z, w, h, d, turn=0):
        q = [D("n", x, y, x + w, y + h, z, "carton_face", F), D("s", x, y, x + w, y + h, z + d, "carton_face", F), D("w", z, y, z + d, y + h, x, "carton_side", F), D("e", z, y, z + d, y + h, x + w, "carton_side", F), D("u", x, z, x + w, z + d, y + h, "carton_top", F), B(x - .02, y + h, z + d / 2 - .8, x + w + .02, y + h + .05, z + d / 2 + .8, "box_tape")]
        return tilted(q, (x + w / 2, y, z + d / 2), y=turn) if turn else q
    for x, z, t in ((.6, .6, 0), (8.2, .7, 2), (.7, 8.2, -1.5), (8.3, 8.3, 0)): e += crate(x, 2.72, z, 7.1, 6.2, 7.1, t)
    e += crate(.9, 8.95, .8, 7.1, 6.2, 7.1, 3) + crate(1.0, 8.95, 8.4, 7.1, 6.2, 7.1, -4)
    return e + [D(f, .2, 2.0, 15.8, 8.6, at, "film", (0, 0, 16, 7), True) for f, at in (("n", .35), ("s", 15.7), ("w", .35), ("e", 15.75))]


def fallen_box():
    """One that came off a top shelf and burst: on its side, its flaps open, what was in it across the floor."""
    b = small_box(3.2, 0, 3.6, 9.6, 9.0, 9.4, True); e = tilted(T.turned(b, T.matrix(-90, 0, 0), (8, 0, 8), (0, 4.4, 4.0)), (8, 0, 8), y=17)
    e = [q for q in e]
    for n, x, z, a, up in (("can_beans", 4.6, 3.2, 70, 0), ("can_corn", 9.6, 2.0, 12, 0), ("can_soup", 12.8, 4.4, 0, 1)): e += T.turned(can(n), np.eye(3) if up else T.matrix(0, a, 90), (8, 0, 8), (x - 8, 0 if up else 1.56, z - 8))
    return e


def stepladder():
    e = []
    for x in (3.0, 12.4): e += rod((x, 0, 2.6), (x + .3 * (1 if x < 8 else -1), 25, 8.0), .42, "alu", 4, "ab") + rod((x + .4, 0, 14.6), (x + .5, 24.2, 8.8), .34, "alu", 4, "ab") + [B(x - .6, 0, 2.0, x + .6, .8, 3.3, "rubber"), B(x - .3, 0, 14.0, x + 1.0, .8, 15.2, "rubber")]
    for k in range(5): y = 4.2 + k * 4.4; z = 2.6 + y / 25 * 5.4; e += [B(3.1, y, z - .3, 12.5, y + .32, z + 2.1, "alu"), B(3.1, y - .6, z - .3, 12.5, y, z - .1, "alu")]
    e += [B(2.6, 24.6, 6.0, 13.2, 25.3, 10.6, "shell")] + [q for y in (6, 15) for q in rod((3.4, y, 14.6 - y / 25 * 5.8), (12.9, y, 14.6 - y / 25 * 5.8), .22, "alu", 4)] + rod((3.3, 11, 5.0), (3.5, 11.2, 12.0), .14, "steel", 4) + rod((12.6, 11, 5.0), (12.7, 11.2, 12.0), .14, "steel", 4)
    return e


# ------------------------------------------------------------------------------------------------ the files round them
NAMES = {"can_beans": "Baked Beans", "can_soup": "Tomato Soup", "can_corn": "Sweet Corn", "can_meat": "Potted Meat", "bottle_fizz": "Lemon Fizz", "bottle_water": "Spring Water", "bottle_orange": "Orange Drink", "box_rings": "Morning Rings", "box_macaroni": "Macaroni & Cheese", "box_raisins": "Raisins"}
BLOCKS = {"supply_shelf": "Supply Shelf", "level0_pallet": "Pallet", "level0_pallet_boxes": "Pallet of Boxes", "level0_fallen_box": "Burst Box", "level0_stepladder": "Stepladder"}
BOX_NAMES = {"small": "Small Supply Box", "flat": "Flat Supply Box", "slim": "Tall Thin Supply Box", "tall": "Tall Supply Box", "long": "Long Supply Box", "large": "Big Supply Box"}
TURN = {"north": 0, "east": 90, "south": 180, "west": 270}


def write(p, o):
    os.makedirs(os.path.dirname(R + p), exist_ok=True); json.dump(o, open(R + p, "w"), indent=1)


def main():
    os.makedirs(R + "models/block/goods", exist_ok=True)
    materials(); food(); lang = json.load(open(R + "lang/en_us.json"))
    M = lambda n: {"type": "minecraft:model", "model": "backrooms:block/" + n}
    fns = {**{n: can for n in CANS}, **{n: bottle for n in BOTTLES}, **{n: carton for n in BOXES}}
    for n, fn in fns.items():
        HAND = hand(3.0 if n == "can_meat" else 4.5 if fn is can else 6.6 if fn is bottle else BOXES[n][4][1])
        put("goods/" + n, fn(n), particle=n, display=HAND)
        if n.startswith("shelf_"): continue
        put("goods/bad_" + n, fn(n, True), particle="bad_" + n, display=HAND)
        stages = [("goods/" + n + "_open", dict(opened=True) if fn is not bottle else dict(full=.62))] + ([("goods/" + n + "_low", dict(opened=True, full=.35) if fn is can else dict(full=.28))] if fn is not carton else [])
        for m, kw in stages: put(m, fn(n, **kw), particle=n, display=HAND)
        k = len(stages) + 1; write(f"items/{n}.json", {"model": {"type": "minecraft:range_dispatch", "property": "minecraft:use_duration", "remaining": False, "scale": 1 / 32, "entries": [{"threshold": .02 if j == 1 else j / k, "model": M(stages[j - 1][0])} for j in range(1, k)], "fallback": M("goods/" + n)}})
        write(f"items/bad_{n}.json", {"model": M("goods/bad_" + n)}); lang["item.backrooms." + n] = NAMES[n]
        lang["item.backrooms.bad_" + n] = ("Swollen Can of " + {"can_beans": "Beans", "can_soup": "Soup", "can_corn": "Corn", "can_meat": "Meat"}[n]) if fn is can else ("Cloudy " if fn is bottle else "Damp ") + NAMES[n]
    side = {"gui": {"rotation": [25, 205, 0], "scale": [.62, .62, .62]}, "fixed": {"rotation": [0, 180, 0], "scale": [.6, .6, .6]}, "ground": {"scale": [.4, .4, .4]}, "firstperson_righthand": {"rotation": [0, 135, 0], "scale": [.4, .4, .4]}, "thirdperson_righthand": {"rotation": [75, 200, 0], "translation": [0, 2, 0], "scale": [.38, .38, .38]}}
    put("supply_shelf", boards(), particle="shelf_steel"); put("supply_shelf_bent", boards(True), particle="shelf_steel"); put("supply_shelf_post", post(), particle="shelf_post"); put("supply_shelf_end", end(), particle="shelf_steel")
    for k in range(2): put(f"supply_shelf_junk_{k}", junk(k), particle="carton")
    put("supply_shelf_item", boards() + post(.76) + post(15.24), particle="shelf_steel", display=side)
    for o in (0, 1): put("supply_box" + ("_open" if o else ""), supply_box(o), particle="carton", display=side)
    for n in SIZES:
        x0, z0, x1, z1, h = SIZES[n]; k = 11.5 / max(x1 - x0, h, 11); gui = {"rotation": [25, 205, 0], "translation": [round((x1 + x0 - 16) / 2 * k * .9, 2), round((8 - h / 2) * k * .95, 2), 0], "scale": [round(k * .92, 3)] * 3}
        for o in (0, 1): put(f"supply_box_{n}" + ("_open" if o else ""), sized_box(n, o), particle="carton", display={**side, "gui": gui})
        name = "supply_box_" + n; lang["block.backrooms." + name] = BOX_NAMES[n]; write(f"items/{name}.json", {"model": M(name)}); parts = range(4) if max(x1, h) > 16 else (None,)
        write(f"blockstates/{name}.json", {"variants": {f"facing={f},open={o}" + ("" if q is None else f",part={q}"): {"model": "backrooms:block/" + (name + ("_open" if o == "true" else "") if not q else "supply_box_part"), **({"y": y} if y and not q else {})} for f, y in TURN.items() for o in ("false", "true") for q in parts}})
    write("models/block/supply_box_part.json", {"textures": {"particle": "backrooms:block/level0/carton"}, "elements": []})
    put("level0_pallet", pallet(0), particle="pallet", display=side); put("level0_pallet_boxes", pallet(1), particle="carton_side", display=side); put("level0_fallen_box", fallen_box(), particle="carton", display=side)
    put("level0_stepladder", stepladder(), particle="alu", display={**side, "gui": {"rotation": [20, 215, 0], "translation": [0, -3, 0], "scale": [.5, .5, .5]}})
    for n, t in BLOCKS.items():
        lang["block.backrooms." + n] = t; write(f"items/{n}.json", {"model": M(n + ("_item" if n == "supply_shelf" else ""))})
        if n != "supply_shelf": write(f"blockstates/{n}.json", {"variants": {f"facing={f}": {"model": "backrooms:block/" + n, **({"y": y} if y else {})} for f, y in TURN.items()}})
    write("blockstates/supply_shelf.json", {"variants": {f"bent={b},facing={f}": {"model": "backrooms:block/supply_shelf" + ("_bent" if b == "true" else ""), **({"y": y} if y else {})} for b in ("false", "true") for f, y in TURN.items()}})
    json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1, ensure_ascii=False)
    print(len(T.COUNT), "models; most parts:", sorted(T.COUNT.items(), key=lambda q: -q[1])[:10])


if __name__ == "__main__": main()
