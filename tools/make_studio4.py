#!/usr/bin/env python3
"""More of the Abandoned Studio (23 Dec): the objects of its working rooms, big halls and strange rooms, and many more posters and things on walls.
Run after make_studio3.py, from the repository root:  python3 tools/make_studio4.py

Uses make_studio3.py's boxes-to-parts tools: every object is a list of boxes in pixels as if it faces north. It adds to data/backrooms/studio_props.json (which make_studio3.py
writes afresh). Every poster, sign and record sleeve here is made up: no real brands, songs or people.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import ImageFont

sys.path.insert(0, os.path.dirname(__file__))
import make_studio3 as S
from make_studio3 import el, flat, framed, move, prop, ring, save

S.rng = np.random.default_rng(23)
draw = S.draw


def font(s, serif=False):
    for p in ("/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf" if serif else "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",):
        if os.path.exists(p):
            return ImageFont.truetype(p, max(6, int(s)))
    return S.font(s)


def fit(d, box, text, fill, serif=False, h=None):
    """A line of text as big as fits a box (x0, y0, x1, y1), in its middle."""
    x0, y0, x1, y1 = box
    s = h or (y1 - y0)
    while s > 6:
        b = d.textbbox((0, 0), text, font=font(s, serif))
        if b[2] - b[0] <= x1 - x0 and b[3] - b[1] <= y1 - y0:
            break
        s *= .94
    d.text(((x0 + x1 - b[2] - b[0]) / 2, (y0 + y1 - b[3] - b[1]) / 2), text, font=font(s, serif), fill=fill)


# ------------------------------------------------------------------------------------------------ textures
def textures():
    for n, c, g in (("lacquer", (14, 14, 16), 3), ("ivory", (238, 234, 220), 3), ("drumred", (142, 26, 30), 8), ("skin", (232, 230, 220), 5), ("cymbal", (202, 164, 70), 12), ("velvet", (120, 18, 26), 14), ("velvet2", (92, 12, 20), 12),
                    ("ply", (188, 156, 112), 12), ("lumber", (162, 124, 80), 14), ("acbody", (222, 221, 212), 5), ("acold", (204, 198, 176), 8), ("acdark", (60, 62, 64), 5), ("lampshade", (240, 214, 160), 6), ("chairgreen", (74, 92, 70), 12),
                    ("chairgreen2", (62, 78, 59), 12), ("glasslens", (20, 26, 40), 3), ("barn", (30, 30, 32), 6), ("hot", (255, 246, 214), 2), ("phone", (40, 38, 38), 5), ("guitar", (178, 84, 30), 10), ("neck", (84, 52, 32), 8), ("ice", (170, 214, 236), 4)):
        save(flat(c, g=g), n)
    draw("keys", (240, 238, 228), lambda d, W, H: [[d.line((W * k / 28, 0, W * k / 28, H), fill=(120, 118, 112), width=W // 300) for k in range(29)],
                                                  [d.rectangle((W * (k + .68) / 28, 0, W * (k + 1.3) / 28, H * .6), fill=(16, 16, 18)) for k in range(28) if k % 7 not in (2, 6)]], (112, 16), g=2)

    def spines(seed, cols):
        q = np.random.default_rng(seed)

        def f(d, W, H):
            for row in range(3):
                y0, y1 = H * (row / 3 + .035), H * ((row + 1) / 3 - .02)
                x = W * .03
                while x < W * .95:
                    wd = W * q.uniform(.035, .075)
                    if q.random() < .06:
                        x += wd
                        continue
                    top = y0 + (y1 - y0) * q.uniform(0, .10)
                    c = cols[q.integers(len(cols))]
                    d.rectangle((x, top, min(W * .97, x + wd * .92), y1), fill=c)
                    d.rectangle((x + wd * .15, top + (y1 - top) * .16, min(W * .96, x + wd * .77), top + (y1 - top) * .5), fill=(234, 230, 214))
                    x += wd
                d.rectangle((0, y1, W, H * (row + 1) / 3 + H * .015), fill=(96, 98, 100))
        return f
    draw("spines1", (28, 27, 26), spines(1, [(150, 60, 44), (196, 170, 96), (58, 74, 96), (40, 40, 44), (120, 118, 110), (206, 202, 190)]), (96, 144), g=5)
    draw("spines2", (28, 27, 26), spines(2, [(214, 210, 196), (222, 216, 200), (196, 192, 176), (180, 60, 48)]), (96, 144), g=5)
    draw("reel", (0, 0, 0, 0), lambda d, W, H: [d.ellipse((W * .02, H * .02, W * .98, H * .98), fill=(190, 192, 194, 255)), d.ellipse((W * .14, H * .14, W * .86, H * .86), fill=(66, 42, 30, 255)), d.ellipse((W * .34, H * .34, W * .66, H * .66), fill=(200, 202, 204, 255)),
                                                [d.ellipse((W * (.5 + .25 * math.cos(a)) - W * .07, H * (.5 + .25 * math.sin(a)) - W * .07, W * (.5 + .25 * math.cos(a)) + W * .07, H * (.5 + .25 * math.sin(a)) + W * .07), fill=(30, 30, 32, 255)) for a in (0, 2.094, 4.189)],
                                                d.ellipse((W * .45, H * .45, W * .55, H * .55), fill=(30, 30, 32, 255))], (64, 64), g=3)
    draw("scope", (60, 66, 70), lambda d, W, H: [d.rounded_rectangle((W * .05, H * .1, W * .58, H * .9), W * .04, fill=(14, 34, 22)), [d.line((W * .05, H * y, W * .58, H * y), fill=(24, 60, 38), width=1) for y in (.3, .5, .7)],
                                                 d.line([(W * (.07 + .5 * k / 40), H * (.5 - .26 * math.sin(k * .7) * math.exp(-((k - 20) / 14) ** 2))) for k in range(41)], fill=(96, 255, 140), width=W // 60),
                                                 [d.ellipse((W * x - W * .035, H * y - W * .035, W * x + W * .035, H * y + W * .035), fill=(200, 200, 196)) for x in (.68, .80, .92) for y in (.25, .5, .75)]], (64, 40), g=2)

    def peg(d, W, H):
        for x in range(24):
            for y in range(12):
                d.ellipse((W * (x + .5) / 24 - W * .004, H * (y + .5) / 12 - W * .004, W * (x + .5) / 24 + W * .004, H * (y + .5) / 12 + W * .004), fill=(70, 50, 34))
        steel, red = (150, 152, 154), (170, 40, 34)
        for k, x in enumerate((.06, .13, .20, .27)):
            d.rectangle((W * x, H * .12, W * x + W * .025, H * .38), fill=red if k % 2 else (40, 90, 150))
            d.rectangle((W * x + W * .009, H * .38, W * x + W * .016, H * (.62 + .06 * k)), fill=steel)
        d.line((W * .40, H * .15, W * .40, H * .8), fill=(120, 84, 50), width=W // 50)
        d.rectangle((W * .355, H * .10, W * .455, H * .24), fill=steel)
        d.arc((W * .52, H * .12, W * .66, H * .40), 0, 360, fill=(24, 24, 24), width=W // 60)
        d.arc((W * .54, H * .16, W * .64, H * .36), 0, 360, fill=(24, 24, 24), width=W // 70)
        d.polygon((W * .72, H * .2, W * .76, H * .2, W * .79, H * .5, W * .84, H * .85, W * .81, H * .85, W * .765, H * .55, W * .73, H * .85, W * .70, H * .85, W * .74, H * .5), fill=red)
        d.rectangle((W * .89, H * .14, W * .93, H * .86), fill=(210, 190, 60))
    draw("pegs", (150, 112, 74), peg, (96, 48), g=6)

    def louvre(d, W, H, y0, y1, n, c=(96, 98, 98)):
        for k in range(n):
            y = H * (y0 + (y1 - y0) * k / n)
            d.rectangle((W * .07, y, W * .93, y + H * (y1 - y0) / n * .5), fill=c)
    draw("ac_window", (214, 208, 188), lambda d, W, H: [louvre(d, W, H, .10, .90, 9, (128, 124, 110)), d.rectangle((W * .74, H * .06, W * .96, H * .94), fill=(196, 190, 168), outline=(120, 116, 100), width=W // 60),
                                                       [d.ellipse((W * .80, H * y - W * .05, W * .90, H * y + W * .05), fill=(60, 58, 54)) for y in (.28, .56)], d.rectangle((W * .80, H * .76, W * .90, H * .84), fill=(70, 220, 110))], (64, 44), g=5)
    draw("ac_split", (232, 232, 226), lambda d, W, H: [d.line((0, H * .34, W, H * .34), fill=(200, 200, 194), width=H // 60), d.rectangle((W * .05, H * .74, W * .95, H * .90), fill=(66, 68, 70)), [d.line((W * .05, H * y, W * .95, H * y), fill=(150, 150, 148), width=H // 50) for y in (.79, .85)],
                                                      d.text((W * .80, H * .40), "61", font=font(H * .26), fill=(70, 200, 230))], (128, 48), g=2)
    draw("ac_tower", (220, 219, 210), lambda d, W, H: [louvre(d, W, H, .05, .30, 8), d.rectangle((W * .2, H * .36, W * .8, H * .46), fill=(22, 26, 28)), d.text((W * .30, H * .355), "61", font=font(H * .085), fill=(90, 230, 250)),
                                                      [d.ellipse((W * x - W * .05, H * .51 - W * .05, W * x + W * .05, H * .51 + W * .05), fill=(170, 168, 160)) for x in (.3, .5, .7)], louvre(d, W, H, .60, .95, 9, (150, 149, 142))], (48, 128), g=4)

    def acfan(d, W, H):
        d.ellipse((W * .06, H * .06, W * .94, H * .94), fill=(36, 38, 40), outline=(120, 122, 122), width=W // 30)
        for k in range(5):
            a = k * 1.2566
            d.pieslice((W * .12, H * .12, W * .88, H * .88), math.degrees(a), math.degrees(a) + 38, fill=(86, 88, 90))
        for q in (.16, .26, .36, .44):
            d.ellipse((W * (.5 - q), H * (.5 - q), W * (.5 + q), H * (.5 + q)), outline=(190, 190, 186), width=W // 80)
        d.ellipse((W * .42, H * .42, W * .58, H * .58), fill=(150, 152, 150))
    draw("ac_fan", (206, 206, 198), acfan, (64, 64), g=4)

    def paperwall(d, W, H):
        for k in range(8):
            d.rectangle((W * k / 8, 0, W * (k + .5) / 8, H), fill=(206, 190, 150))
        for k in range(8):
            for j in range(12):
                cx, cy = W * (k + .25) / 8, H * (j + .5 + .5 * (k % 2)) / 12
                d.ellipse((cx - W * .018, cy - W * .018, cx + W * .018, cy + W * .018), fill=(170, 110, 84))
        d.rectangle((0, H * .94, W, H), fill=(232, 226, 208))
    draw("flat_paper", (216, 202, 166), paperwall, (32, 96), g=5)

    def window(d, W, H):
        paperwall(d, W, H)
        d.rectangle((W * .06, H * .24, W * .94, H * .64), fill=(240, 238, 228))
        d.rectangle((W * .12, H * .265, W * .88, H * .615), fill=(132, 182, 222))
        d.ellipse((W * .2, H * .31, W * .62, H * .37), fill=(240, 246, 250))
        d.polygon((W * .12, H * .615, W * .12, H * .54, W * .4, H * .50, W * .7, H * .55, W * .88, H * .52, W * .88, H * .615), fill=(96, 144, 78))
        d.rectangle((W * .47, H * .265, W * .53, H * .615), fill=(240, 238, 228))
        d.rectangle((W * .12, H * .435, W * .88, H * .45), fill=(240, 238, 228))
    draw("flat_window", (216, 202, 166), window, (32, 96), g=4)

    def persian(d, W, H):
        for k, c in enumerate(((130, 34, 34), (34, 44, 82), (196, 164, 104), (130, 34, 34))):
            q = .04 + .05 * k
            d.rectangle((W * q, H * q, W * (1 - q), H * (1 - q)), fill=c)
        for k in range(5):
            q = .10 + .045 * k
            d.polygon((W * .5, H * (.18 + q * .4), W * (.82 - q * .5), H * .5, W * .5, H * (.82 - q * .4), W * (.18 + q * .5), H * .5), fill=((34, 44, 82), (196, 164, 104))[k % 2])
        for k in range(24):
            for x in (.065, .935):
                d.rectangle((W * x - W * .008, H * (.05 + .0385 * k), W * x + W * .008, H * (.068 + .0385 * k)), fill=(214, 190, 140))
    draw("persian", (196, 164, 104), persian, (96, 96), g=12)
    draw("curtain", (118, 16, 24), lambda d, W, H: [[d.rectangle((W * k / 8, 0, W * (k + .35) / 8, H), fill=(84, 8, 16)), d.rectangle((W * (k + .6) / 8, 0, W * (k + .8) / 8, H), fill=(146, 30, 38))] for k in range(8)], (64, 64), g=6)
    draw("curtain_hem", (118, 16, 24), lambda d, W, H: [[d.rectangle((W * k / 8, 0, W * (k + .35) / 8, H), fill=(84, 8, 16)), d.rectangle((W * (k + .6) / 8, 0, W * (k + .8) / 8, H), fill=(146, 30, 38))] for k in range(8)] + [d.rectangle((0, H * .82, W, H), fill=(196, 152, 62))]
         + [[d.line((W * k / 24, H * .86, W * k / 24, H), fill=(140, 100, 36), width=W // 100) for k in range(24)]], (64, 64), g=6)

    def score(d, W, H):
        for page in (0, 1):
            for st in range(5):
                y = H * (.10 + .175 * st)
                for k in range(5):
                    d.line((W * (.04 + .5 * page), y + H * .018 * k, W * (.46 + .5 * page), y + H * .018 * k), fill=(110, 110, 110), width=1)
                for k in range(9):
                    x, yy = W * (.07 + .5 * page + .042 * k), y + H * .018 * ((k * 7 + st * 3) % 5)
                    d.ellipse((x - W * .009, yy - W * .007, x + W * .009, yy + W * .007), fill=(20, 20, 20))
                    d.line((x + W * .008, yy, x + W * .008, yy - H * .07), fill=(20, 20, 20), width=max(1, W // 200))
        d.line((W * .5, 0, W * .5, H), fill=(180, 178, 166), width=W // 100)
    draw("score", (238, 234, 218), score, (96, 64), g=3)
    draw("crt", (18, 20, 22), lambda d, W, H: [d.rounded_rectangle((W * .06, H * .08, W * .94, H * .92), W * .08, fill=(58, 66, 62)), d.polygon((W * .2, H * .12, W * .5, H * .12, W * .3, H * .7, W * .1, H * .7), fill=(78, 86, 82))], (48, 40), g=3)
    draw("crt_lit", (18, 20, 22), lambda d, W, H: [d.rounded_rectangle((W * .06, H * .08, W * .94, H * .92), W * .08, fill=(150, 176, 190)), d.rectangle((W * .10, H * .62, W * .90, H * .84), fill=(92, 104, 112)), d.ellipse((W * .42, H * .30, W * .58, H * .50), fill=(40, 46, 52)),
                                                  d.rectangle((W * .38, H * .48, W * .62, H * .80), fill=(40, 46, 52))], (48, 40), g=14)
    posters()
    walls()


def posters():
    P = {}

    def poster(name, title, size=(64, 80), bg=(220, 214, 198), g=6, **k):
        def deco(fn):
            draw("p_" + name, bg, fn, size, g=g)
            P[name] = (title, size)
            return fn
        return deco
    ink, cream = (28, 26, 30), (238, 230, 208)

    @poster("air", "Poster: Do You Like Air Conditioning?", bg=(166, 208, 222))
    def _(d, W, H):
        for k, t in enumerate(("DO YOU", "LIKE AIR", "CONDITIONING?")):
            fit(d, (W * .06, H * (.05 + .13 * k), W * .94, H * (.16 + .13 * k)), t, (20, 50, 78))
        d.rounded_rectangle((W * .14, H * .52, W * .86, H * .74), W * .03, fill=(238, 238, 232), outline=(90, 110, 120), width=W // 60)
        for k in range(4):
            d.rectangle((W * .19, H * (.555 + .036 * k), W * .68, H * (.570 + .036 * k)), fill=(120, 130, 134))
        d.ellipse((W * .73, H * .58, W * .81, H * .58 + W * .08), fill=(60, 70, 74))
        for k in range(5):
            x = W * (.2 + .15 * k)
            d.line([(x + W * .025 * math.sin(t * .9), H * (.77 + .02 * t)) for t in range(9)], fill=(240, 250, 252), width=W // 40)

    @poster("dates", "Poster: Every Night", bg=(24, 24, 28))
    def _(d, W, H):
        fit(d, (W * .08, H * .05, W * .92, H * .16), "EVERY NIGHT", (232, 196, 60))
        for k in range(9):
            d.text((W * .10, H * (.21 + .072 * k)), f"{k + 1:02d}", font=font(H * .05), fill=(150, 148, 142))
            d.text((W * .30, H * (.21 + .072 * k)), "THIS TOWN" if k != 6 else "NOT HERE", font=font(H * .05), fill=(232, 230, 222) if k != 6 else (200, 60, 50))
        fit(d, (W * .1, H * .88, W * .9, H * .95), "no refunds  no exits", (150, 148, 142))

    @poster("jazz", "Poster: Quartet for Five", bg=(232, 176, 64))
    def _(d, W, H):
        for x, y, r, c in ((.30, .34, .20, (206, 70, 48)), (.62, .28, .13, (34, 74, 98)), (.66, .52, .19, (238, 230, 208)), (.32, .60, .10, (28, 26, 30))):
            d.ellipse((W * (x - r), H * y - W * r, W * (x + r), H * y + W * r), fill=c)
        d.polygon((W * .1, H * .72, W * .8, H * .10, W * .86, H * .13, W * .16, H * .75), fill=ink)
        d.rectangle((W * .62, H * .30, W * .67, H * .74), fill=ink)
        fit(d, (W * .07, H * .78, W * .93, H * .88), "QUARTET FOR FIVE", ink)
        fit(d, (W * .07, H * .89, W * .60, H * .95), "bring a chair", ink)

    @poster("opera", "Poster: The Long Aria", bg=(96, 20, 28))
    def _(d, W, H):
        d.ellipse((W * .22, H * .14, W * .78, H * .62), fill=(236, 226, 204))
        d.rectangle((W * .22, H * .14, W * .5, H * .38), fill=(236, 226, 204))
        for x in (.38, .62):
            d.ellipse((W * (x - .08), H * .30, W * (x + .08), H * .37), fill=(96, 20, 28))
        d.ellipse((W * .42, H * .45, W * .58, H * .57), fill=(24, 8, 10))
        fit(d, (W * .06, H * .69, W * .94, H * .80), "THE LONG ARIA", (232, 200, 120), True)
        fit(d, (W * .12, H * .84, W * .88, H * .90), "in one act, still going", (214, 180, 150), True)

    @poster("moon", "Poster: Lunar Broadcast", bg=(18, 24, 48))
    def _(d, W, H):
        q = np.random.default_rng(3)
        for _ in range(60):
            x, y = q.random(2)
            d.ellipse((W * x, H * y, W * x + W * .012, H * y + W * .012), fill=(220, 224, 236))
        d.ellipse((W * .18, H * .16, W * .82, H * .16 + W * .64), fill=(226, 224, 208))
        for x, y, r in ((.36, .30, .06), (.58, .38, .09), (.44, .50, .05), (.64, .24, .04)):
            d.ellipse((W * (x - r), H * y - W * r, W * (x + r), H * y + W * r), fill=(196, 194, 180))
        for k in range(3):
            d.arc((W * (.30 - .06 * k), H * (.62 - .03 * k), W * (.70 + .06 * k), H * (.84 + .03 * k)), 200, 340, fill=(236, 120, 70), width=W // 40)
        fit(d, (W * .08, H * .82, W * .92, H * .91), "LUNAR BROADCAST", (236, 120, 70))

    @poster("stairs", "Poster: Going Up?", bg=(210, 206, 196))
    def _(d, W, H):
        for k in range(8):
            x0, y0 = W * (.10 + .09 * k), H * (.74 - .065 * k)
            d.rectangle((x0, y0, x0 + W * .10, H * .78), fill=(70 + 14 * k, 78 + 12 * k, 92 + 9 * k))
        for k in range(8):
            x0, y0 = W * (.82 - .09 * k), H * (.10 + .035 * k)
            d.rectangle((x0, H * .08, x0 + W * .10, y0 + H * .03), fill=(200 - 12 * k, 90, 60))
        fit(d, (W * .1, H * .83, W * .9, H * .93), "GOING UP?", ink)

    @poster("loud", "Poster: Protect Your Ears", bg=(238, 206, 40))
    def _(d, W, H):
        d.ellipse((W * .24, H * .10, W * .76, H * .10 + W * .60), fill=ink)
        d.ellipse((W * .34, H * .18, W * .66, H * .18 + W * .38), fill=(238, 206, 40))
        d.ellipse((W * .43, H * .26, W * .57, H * .26 + W * .16), fill=ink)
        d.line((W * .14, H * .58, W * .86, H * .10), fill=(196, 36, 30), width=W // 14)
        fit(d, (W * .06, H * .64, W * .94, H * .75), "PROTECT", ink)
        fit(d, (W * .06, H * .76, W * .94, H * .86), "YOUR EARS", ink)
        fit(d, (W * .06, H * .89, W * .94, H * .95), "they can hear you too", ink)

    @poster("lift", "Poster: Lift With Your Legs", bg=(228, 226, 218))
    def _(d, W, H):
        d.rectangle((0, 0, W, H * .15), fill=(44, 108, 72))
        fit(d, (W * .06, H * .02, W * .94, H * .13), "WORK SAFELY", (240, 240, 234))
        for x, bad in ((.27, True), (.73, False)):
            c = (190, 50, 40) if bad else (44, 108, 72)
            d.ellipse((W * (x - .06), H * .26, W * (x + .06), H * .26 + W * .12), fill=c)
            pts = ((x, .38), (x + .12, .46), (x + .02, .58), (x + .02, .70)) if bad else ((x, .36), (x, .52), (x + .13, .58), (x, .70))
            d.line([(W * a, H * b) for a, b in pts], fill=c, width=W // 18)
            d.rectangle((W * (x + .10), H * (.60 if bad else .44), W * (x + .22), H * (.70 if bad else .54)), fill=(166, 128, 84))
        fit(d, (W * .06, H * .76, W * .94, H * .85), "LIFT WITH YOUR LEGS", ink)
        fit(d, (W * .06, H * .87, W * .94, H * .94), "not theirs", (110, 108, 104))

    @poster("testcard", "Poster: Test Card", bg=(20, 20, 20))
    def _(d, W, H):
        for k, c in enumerate(((220, 220, 216), (214, 206, 40), (50, 200, 206), (50, 184, 62), (196, 52, 190), (196, 44, 40), (44, 56, 190))):
            d.rectangle((W * (.06 + .126 * k), H * .07, W * (.06 + .126 * (k + 1)), H * .58), fill=c)
        for k in range(6):
            v = 230 - 42 * k
            d.rectangle((W * (.06 + .147 * k), H * .60, W * (.06 + .147 * (k + 1)), H * .70), fill=(v, v, v))
        fit(d, (W * .08, H * .75, W * .92, H * .84), "PLEASE STAND BY", (230, 230, 226))
        fit(d, (W * .08, H * .86, W * .92, H * .93), "since channel 41", (150, 150, 148))

    @poster("heard", "Flyer: Have You Heard This?", bg=(236, 234, 224), g=5)
    def _(d, W, H):
        fit(d, (W * .06, H * .05, W * .94, H * .15), "HAVE YOU HEARD", ink)
        fit(d, (W * .06, H * .16, W * .94, H * .27), "THIS?", (190, 44, 36))
        for k in range(26):
            a = abs(math.sin(k * 1.3) * math.cos(k * .37)) * .14 + .01
            d.rectangle((W * (.10 + .031 * k), H * (.46 - a), W * (.12 + .031 * k), H * (.46 + a)), fill=ink)
        fit(d, (W * .1, H * .64, W * .9, H * .70), "it goes like this but slower", (90, 88, 84))
        for k in range(7):
            if k in (1, 2, 5):
                continue
            d.rectangle((W * (.03 + .135 * k), H * .78, W * (.155 + .135 * k), H * .99), outline=(150, 148, 140), width=W // 120)
            d.line((W * (.09 + .135 * k), H * .81, W * (.09 + .135 * k), H * .96), fill=(90, 90, 90), width=W // 70)
        for k in (1, 2, 5):
            d.rectangle((W * (.03 + .135 * k), H * .775, W * (.165 + .135 * k), H), fill=(168, 164, 150))

    @poster("torn", "What Is Left of a Poster", bg=(0, 0, 0, 0))
    def _(d, W, H):
        d.polygon((W * .04, H * .03, W * .92, H * .02, W * .95, H * .20, W * .70, H * .34, W * .78, H * .44, W * .42, H * .40, W * .30, H * .58, W * .05, H * .50), fill=(46, 92, 116, 255))
        d.polygon((W * .92, H * .97, W * .62, H * .98, W * .72, H * .84, W * .96, H * .76), fill=(46, 92, 116, 255))
        d.text((W * .10, H * .08), "DON'T", font=font(H * .14), fill=(238, 230, 208, 255))
        d.text((W * .10, H * .24), "LO", font=font(H * .14), fill=(238, 230, 208, 255))
        d.line([(W * .70, H * .34), (W * .78, H * .44), (W * .42, H * .40), (W * .30, H * .58), (W * .05, H * .50)], fill=(228, 224, 212, 255), width=W // 30)

    @poster("hands", "Poster: A Big Hand", bg=(208, 88, 100))
    def _(d, W, H):
        for x, s in ((.32, -1), (.68, 1)):
            d.rounded_rectangle((W * (x - .13), H * .36, W * (x + .13), H * .66), W * .06, fill=cream)
            for k in range(5 if s < 0 else 6):                                             # (one of them has a finger too many)
                a = x - .12 + .05 * k
                d.rounded_rectangle((W * a, H * (.17 + .02 * abs(k - 2)), W * (a + .038), H * .42), W * .018, fill=cream)
        fit(d, (W * .06, H * .74, W * .94, H * .85), "A BIG HAND", ink)
        fit(d, (W * .06, H * .87, W * .94, H * .94), "for everybody", ink)

    @poster("sale", "Poster: New Records, Old Songs", bg=(60, 130, 120))
    def _(d, W, H):
        d.ellipse((W * .10, H * .20, W * .74, H * .20 + W * .64), fill=ink)
        for q in (.26, .22, .18):
            d.ellipse((W * (.42 - q), H * .20 + W * (.32 - q), W * (.42 + q), H * .20 + W * (.32 + q)), outline=(70, 70, 74), width=W // 120)
        d.ellipse((W * .31, H * .20 + W * .21, W * .53, H * .20 + W * .43), fill=(236, 120, 70))
        d.polygon([(W * (.76 + .19 * math.cos(k * math.pi / 8) * (1 if k % 2 else .78)), H * .60 + W * .19 * math.sin(k * math.pi / 8) * (1 if k % 2 else .78)) for k in range(16)], fill=(240, 214, 70))
        fit(d, (W * .64, H * .565, W * .88, H * .635), "2 for 3", ink)
        fit(d, (W * .06, H * .05, W * .94, H * .15), "NEW RECORDS", cream)
        fit(d, (W * .06, H * .80, W * .94, H * .92), "OLD SONGS", cream)

    @poster("eye", "Poster: Watch This Space", bg=(236, 232, 220))
    def _(d, W, H):
        c = H * .40
        d.polygon([(W * (.5 + .44 * math.cos(a)), c + W * .24 * math.sin(a) * abs(math.sin(a)) ** .3) for a in np.linspace(0, 2 * math.pi, 60)], fill=ink)
        d.ellipse((W * .29, c - W * .21, W * .71, c + W * .21), fill=(210, 206, 194))
        d.ellipse((W * .37, c - W * .13, W * .63, c + W * .13), fill=(196, 60, 44))
        d.ellipse((W * .44, c - W * .06, W * .56, c + W * .06), fill=ink)
        fit(d, (W * .06, H * .74, W * .94, H * .84), "WATCH THIS SPACE", ink)

    @poster("howto", "Poster: How to Clap", bg=(224, 220, 206))
    def _(d, W, H):
        fit(d, (W * .06, H * .04, W * .94, H * .14), "HOW TO CLAP", (40, 70, 130))
        for k in range(4):
            x, y = W * (.07 + .45 * (k % 2)), H * (.19 + .37 * (k // 2))
            d.rectangle((x, y, x + W * .41, y + H * .28), outline=(40, 70, 130), width=W // 80)
            gap = (.12, .05, 0, .16)[k]
            for s in (-1, 1):
                cx = x + W * (.205 + s * (gap + .03))
                d.rounded_rectangle((cx - W * .028, y + H * .06, cx + W * .028, y + H * .22), W * .02, fill=(216, 160, 120))
            d.text((x + W * .01, y + H * .285), ("1. ready", "2. nearly", "3. now", "4. wait")[k], font=font(H * .045), fill=ink)

    @poster("big", "Tall Poster: One Night Only, Again", (64, 136), (30, 28, 34))
    def _(d, W, H):
        d.polygon((W * .5, H * .10, W * .10, H * .70, W * .90, H * .70), fill=(238, 214, 120))
        d.ellipse((W * .30, H * .60, W * .70, H * .68), fill=(250, 240, 196))
        d.rectangle((W * .485, H * .47, W * .515, H * .64), fill=ink)
        d.ellipse((W * .45, H * .43, W * .55, H * .48), fill=ink)
        for k, t in enumerate(("ONE NIGHT", "ONLY", "again")):
            fit(d, (W * .06, H * (.74 + .08 * k), W * .94, H * (.81 + .08 * k)), t, (238, 230, 208) if k < 2 else (208, 88, 70))

    @poster("tower", "Tall Poster: The Transmitter", (64, 136), (214, 104, 62))
    def _(d, W, H):
        for k in range(9):
            q = .30 - .03 * k
            y0, y1 = H * (.74 - .06 * k), H * (.68 - .06 * k)
            d.line((W * (.5 - q), y0, W * (.5 + q - .03), y1), fill=ink, width=W // 50)
            d.line((W * (.5 + q), y0, W * (.5 - q + .03), y1), fill=ink, width=W // 50)
        d.line((W * .20, H * .74, W * .49, H * .16), fill=ink, width=W // 30)
        d.line((W * .80, H * .74, W * .51, H * .16), fill=ink, width=W // 30)
        for k in range(4):
            d.ellipse((W * .5 - W * (.10 + .10 * k), H * .16 - W * (.10 + .10 * k), W * .5 + W * (.10 + .10 * k), H * .16 + W * (.10 + .10 * k)), outline=cream, width=W // 60)
        fit(d, (W * .06, H * .79, W * .94, H * .87), "IT CARRIES", cream)
        fit(d, (W * .06, H * .88, W * .94, H * .94), "further than you think", ink)

    @poster("wide", "Wide Picture: The Orchestra", (136, 64), (120, 106, 84))
    def _(d, W, H):
        d.rectangle((0, 0, W, H * .4), fill=(92, 80, 62))
        for row in range(4):
            for k in range(16 - row):
                x, y = W * (.05 + .06 * k + .03 * (row % 2)), H * (.30 + .15 * row)
                d.ellipse((x - W * .014, y - W * .016, x + W * .014, y + W * .016), fill=(206, 190, 160))
                d.rectangle((x - W * .020, y + W * .016, x + W * .020, y + W * .062), fill=(38, 32, 26))
        d.rectangle((W * .45, H * .86, W * .55, H), fill=(38, 32, 26))
        for x, y in ((.47, .60), (.77, .45)):                                                # two of them have turned round
            d.ellipse((W * x - W * .013, H * y - W * .015, W * x + W * .013, H * y + W * .015), fill=(50, 40, 32))

    @poster("sea", "Wide Picture: The Sea", (136, 64), (156, 178, 184))
    def _(d, W, H):
        d.rectangle((0, H * .52, W, H), fill=(64, 100, 112))
        for k in range(12):
            y = H * (.56 + .035 * k)
            d.line([(W * t / 30, y + H * .008 * math.sin(t * 1.3 + k * 2)) for t in range(31)], fill=(110, 142, 150), width=W // 260)
        d.rectangle((W * .70, H * .36, W * .725, H * .53), fill=(228, 224, 212))
        d.rectangle((W * .695, H * .33, W * .73, H * .37), fill=(190, 60, 48))

    @poster("oval", "Poster: Nobody", (128, 192), (232, 230, 226), 4)
    def _(d, W, H):                                                                          # the rarest one: a gold frame with nobody in it
        gold = (158, 128, 52)
        d.rectangle((W * .035, H * .025, W * .965, H * .975), outline=gold, width=W // 90)
        d.ellipse((W * .20, H * .25, W * .80, H * .73), fill=gold)
        d.ellipse((W * .235, H * .273, W * .765, H * .707), fill=(98, 92, 112))
        d.ellipse((W * .30, H * .33, W * .62, H * .60), fill=(116, 110, 130))
        for a in range(0, 360, 30):
            x, y = W * (.5 + .335 * math.cos(math.radians(a))), H * (.49 + .265 * math.sin(math.radians(a)))
            d.ellipse((x - W * .018, y - W * .018, x + W * .018, y + W * .018), fill=gold)
        fit(d, (W * .10, H * .09, W * .90, H * .19), "NOBODY", gold, True)
        fit(d, (W * .16, H * .80, W * .84, H * .87), "the last album", (52, 44, 110), True)
    S.POSTERS = P


def walls():
    ink = (28, 26, 30)
    q = np.random.default_rng(11)

    def sleeve(d, x, y, s, k):
        cols = ((200, 70, 50), (40, 80, 120), (232, 190, 70), (60, 120, 90), (226, 220, 204), (30, 30, 34), (150, 80, 130), (236, 150, 110))
        a, b, c = cols[k % 8], cols[(k * 3 + 2) % 8], cols[(k * 5 + 4) % 8]
        d.rectangle((x, y, x + s, y + s), fill=a)
        t = k % 6
        if t == 0:
            d.ellipse((x + s * .2, y + s * .2, x + s * .8, y + s * .8), fill=b)
        elif t == 1:
            for i in range(5):
                d.rectangle((x, y + s * (.1 + .18 * i), x + s, y + s * (.18 + .18 * i)), fill=b if i % 2 else c)
        elif t == 2:
            d.polygon((x, y + s, x + s * .5, y + s * .2, x + s, y + s), fill=b)
        elif t == 3:
            d.rectangle((x + s * .35, y + s * .15, x + s * .65, y + s), fill=b)
            d.ellipse((x + s * .36, y + s * .08, x + s * .64, y + s * .36), fill=c)
        elif t == 4:
            for i in range(4):
                d.arc((x + s * .1 * i, y + s * .1 * i, x + s * (1 - .1 * i), y + s * (1 - .1 * i)), 180, 360, fill=b, width=max(2, int(s * .05)))
        else:
            d.line((x, y, x + s, y + s), fill=b, width=int(s * .2))
        d.rectangle((x + s * .08, y + s * .86, x + s * .6, y + s * .92), fill=c)
    draw("sleeves", (226, 224, 216), lambda d, W, H: [sleeve(d, W * (.02 + .245 * (k % 4)), H * (.03 + .49 * (k // 4)), W * .225, k) for k in range(8)], (128, 64), g=4)
    draw("sleeve_one", (226, 224, 216), lambda d, W, H: sleeve(d, 0, 0, W, 9), (48, 48), g=4)

    def photo(n):
        def f(d, W, H):
            d.rectangle((0, H * .62, W, H), fill=(96, 92, 84))
            for k in range(n):
                x = W * ((k + 1) / (n + 1))
                h = .30 + .04 * ((k * 5) % 3)
                d.ellipse((x - W * .05, H * h - W * .06, x + W * .05, H * h + W * .06), fill=(188, 180, 164))
                d.rectangle((x - W * .075, H * h + W * .06, x + W * .075, H * .86), fill=(40, 38, 36))
        return f
    draw("photo_band", (166, 160, 146), photo(4), (80, 56), g=14)
    draw("photo_one", (166, 160, 146), lambda d, W, H: [d.ellipse((W * .28, H * .16, W * .72, H * .62), fill=(188, 180, 164)), d.ellipse((W * .10, H * .60, W * .90, H * 1.3), fill=(40, 38, 36))], (48, 56), g=16)

    def calendar(d, W, H):
        d.rectangle((0, 0, W, H * .42), fill=(120, 160, 180))
        d.polygon((0, H * .42, W * .35, H * .14, W * .6, H * .32, W * .8, H * .2, W, H * .42), fill=(72, 100, 84))
        d.text((W * .06, H * .43), "MONTH 13", font=font(H * .07), fill=(180, 40, 36))
        for k in range(41):
            x, y = W * (.04 + .135 * (k % 7)), H * (.53 + .077 * (k // 7))
            d.text((x, y), str(k + 1), font=font(H * .045), fill=ink)
            if k < 23:
                d.line((x, y, x + W * .09, y + H * .055), fill=(180, 40, 36), width=max(1, W // 110))
    draw("calendar", (240, 238, 230), calendar, (64, 88), g=3)
    draw("diffuser", (120, 80, 46), lambda d, W, H: [d.rectangle((W * (k % 8) / 8, H * (k // 8) / 8, W * (k % 8 + 1) / 8, H * (k // 8 + 1) / 8), fill=tuple(int(v * m) for v in (176, 122, 74))) for k, m in enumerate(q.uniform(.55, 1.12, 64))], (64, 64), g=8)

    def patch(d, W, H):
        for r in range(6):
            y = H * (.10 + .15 * r)
            d.rectangle((W * .03, y - H * .055, W * .97, y - H * .035), fill=(206, 202, 188))
            for k in range(20):
                x = W * (.055 + .047 * k)
                d.ellipse((x - W * .012, y - W * .006, x + W * .012, y + W * .018), fill=(10, 10, 10), outline=(170, 150, 90), width=max(1, W // 260))
        for a, b, c in (((2, 1), (7, 3), (190, 50, 40)), ((11, 0), (5, 4), (60, 110, 180)), ((14, 2), (18, 5), (230, 200, 60)), ((9, 1), (16, 1), (60, 150, 80))):
            x0, y0, x1, y1 = W * (.055 + .047 * a[0]), H * (.10 + .15 * a[1]), W * (.055 + .047 * b[0]), H * (.10 + .15 * b[1])
            d.line([(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t + H * .20 * math.sin(math.pi * t)) for t in np.linspace(0, 1, 16)], fill=c, width=W // 60)
    draw("patch", (44, 46, 50), patch, (128, 64), g=3)
    draw("sign_quiet", (238, 236, 226), lambda d, W, H: [d.rectangle((0, 0, W, H), outline=(180, 40, 34), width=W // 24), fit(d, (W * .08, H * .12, W * .92, H * .55), "QUIET", (180, 40, 34)), fit(d, (W * .08, H * .62, W * .92, H * .86), "it is listening back", ink)], (80, 40), g=3)
    for n, a in (("sign_a", "STUDIO A"), ("sign_b", "STUDIO B"), ("sign_c", "STUDIO C")):
        draw(n, (44, 48, 56), lambda d, W, H, a=a: [fit(d, (W * .06, H * .16, W * .74, H * .84), a, (236, 234, 226)), d.polygon((W * .80, H * .24, W * .94, H * .5, W * .80, H * .76), fill=(232, 176, 60))], (96, 28), g=3)
    draw("sign_smoke", (238, 236, 228), lambda d, W, H: [d.rectangle((W * .22, H * .44, W * .78, H * .54), fill=ink), d.ellipse((W * .12, H * .12, W * .88, H * .88), outline=(196, 36, 30), width=W // 11), d.line((W * .24, H * .24, W * .76, H * .76), fill=(196, 36, 30), width=W // 11)], (40, 40), g=3)

    def lyrics(d, W, H):
        for k, (x, y, r) in enumerate(((.03, .06, 0), (.35, .02, 0), (.68, .09, 0), (.10, .54, 0), (.46, .50, 0), (.72, .56, 0))):
            d.rectangle((W * x, H * y, W * (x + .25), H * (y + .42)), fill=((236, 232, 214), (240, 238, 232), (232, 222, 170))[k % 3], outline=(180, 176, 160), width=1)
            for t in range(7):
                d.line((W * (x + .02), H * (y + .05 + .05 * t), W * (x + .08 + .14 * q.random()), H * (y + .05 + .05 * t)), fill=(80, 80, 90) if t != 3 or k != 4 else (190, 40, 36), width=max(1, W // 170))
            d.rectangle((W * (x + .09), H * (y - .02), W * (x + .16), H * (y + .02)), fill=(220, 210, 160))
    draw("lyrics", (0, 0, 0, 0), lyrics, (128, 64), g=3)
    draw("dial_phone", (40, 38, 38), lambda d, W, H: [d.ellipse((W * .16, H * .42, W * .84, H * .42 + W * .68), fill=(214, 210, 196)), [d.ellipse((W * (.5 + .24 * math.cos(a)) - W * .05, H * .42 + W * (.34 + .24 * math.sin(a)) - W * .05, W * (.5 + .24 * math.cos(a)) + W * .05, H * .42 + W * (.34 + .24 * math.sin(a)) + W * .05), fill=(30, 28, 28)) for a in np.linspace(.6, 5.6, 10)]], (40, 56), g=3)
    draw("keysboard", (150, 112, 74), lambda d, W, H: [[d.ellipse((W * (.10 + .16 * (k % 6)) - W * .02, H * (.12 + .30 * (k // 6)) - W * .02, W * (.10 + .16 * (k % 6)) + W * .02, H * (.12 + .30 * (k // 6)) + W * .02), fill=(60, 60, 60)) for k in range(18)],
                                                      [[d.line((W * (.10 + .16 * (k % 6)), H * (.14 + .30 * (k // 6)), W * (.10 + .16 * (k % 6)), H * (.32 + .30 * (k // 6))), fill=(200, 180, 100), width=W // 34), d.rectangle((W * (.10 + .16 * (k % 6)), H * (.27 + .30 * (k // 6)), W * (.135 + .16 * (k % 6)), H * (.31 + .30 * (k // 6))), fill=(200, 180, 100))] for k in (0, 2, 3, 7, 10, 14, 15)]], (64, 48), g=6)
    draw("dart", (0, 0, 0, 0), lambda d, W, H: [d.ellipse((W * .02, H * .02, W * .98, H * .98), fill=(24, 24, 26, 255)), [d.pieslice((W * .12, H * .12, W * .88, H * .88), 18 * k, 18 * k + 18, fill=((226, 214, 180, 255), (30, 30, 32, 255))[k % 2]) for k in range(20)],
                                                [d.ellipse((W * (.5 - r), H * (.5 - r), W * (.5 + r), H * (.5 + r)), outline=c, width=W // 40) for r, c in ((.38, (40, 130, 70, 255)), (.24, (190, 40, 36, 255)))], d.ellipse((W * .45, H * .45, W * .55, H * .55), fill=(190, 40, 36, 255))], (64, 64), g=4)
    draw("lightbox", (250, 240, 206), lambda d, W, H: [d.rectangle((0, 0, W, H), outline=(60, 60, 60), width=W // 30), fit(d, (W * .06, H * .10, W * .94, H * .46), "NOW SHOWING", ink), fit(d, (W * .06, H * .52, W * .94, H * .90), "NOT H NG", (180, 40, 34))], (96, 40), g=2)
    draw("wavepic", (22, 24, 30), lambda d, W, H: [d.rectangle((W * (.03 + .0118 * k), H * (.5 - a), W * (.037 + .0118 * k), H * (.5 + a)), fill=(232, 120, 70)) for k, a in enumerate(np.abs(np.sin(np.arange(80) * .31) * np.sin(np.arange(80) * .07 + .4)) * .40 + .012)], (128, 48), g=3)


# ------------------------------------------------------------------------------------------------ shapes
def cyl(cx, cz, r, y0, y1, m, n=8, **k):
    """An upright drum: n / 2 bars turned about its middle."""
    L, out = r * math.tan(math.pi / n), []
    for i in range(n // 2):
        e = el(cx - r, y0, cz - L, cx + r, y1 + i * .006, cz + L, m, rot=("y", i * 360 / n, [cx, y0, cz]), **k)
        e["ring"] = True
        out.append(e)
    return out


def bare(x1, y1, x2, y2, pic, z=15.75):
    """Paper on the wall, with no frame."""
    return [el(x1, y1, z, x2, y2, 16, "paper", north=pic)]


def props():
    wall = lambda n, t, els, **k: prop(n, t, els, solid=False, group="wall", **k)
    # ---- posters: framed ones, and paper stuck up with tape
    loose = {"air", "dates", "heard", "torn", "lift", "loud", "howto", "big", "tower", "sale", "oval"}
    for n, (title, (pw, ph)) in S.POSTERS.items():
        W, H = (16, 32) if ph > 1.4 * pw else (32, 16) if pw > 1.6 * ph else (16, 16)
        h = H - 1.4
        wd = min(W - 1.4, h * pw / ph)
        h = wd * ph / pw
        x, y = (W - wd) / 2, (H - h) / 2
        if n == "torn":
            wall("poster_torn", title, [el(x, y, 15.8, x + wd, y + h, 15.81, "p_torn", north="p_torn", only="north")])
        elif n in loose:
            tape = [el(a, b, 15.7, a + 1.6, b + .8, 15.75, "tape_strip") for a in (x - .3, x + wd - 1.3) for b in (y + h - .5,)]
            wall("poster_" + n, title, bare(x, y, x + wd, y + h, "p_" + n) + tape)
        else:
            wall("poster_" + n, title, framed(x - .4, y - .4, x + wd + .4, y + h + .4, "p_" + n, {"opera": "brass", "sea": "wood", "wide": "wood", "jazz": "wood", "moon": "steel"}.get(n, "black")))
    # ---- other things on walls
    wall("album_wall", "Record Sleeves", [el(1, 1, 15.4, 31, 15.6, 16, "white", north="sleeves")])
    wall("album_one", "Record Sleeve in a Frame", framed(2.4, 2.4, 13.6, 13.6, "sleeve_one"))
    wall("photo_band", "Photograph of a Band", framed(1.5, 3, 14.5, 12.6, "photo_band"))
    wall("photo_one", "Photograph of Somebody", framed(3.6, 2.4, 12.4, 13.2, "photo_one", "brass"))
    wall("calendar", "Wall Calendar", bare(4, 2, 12, 13, "calendar", 15.6))
    wall("lyrics", "Pages Taped to the Wall", [el(1, 1, 15.8, 31, 15.6, 15.81, "lyrics", north="lyrics", only="north")])
    wall("diffuser", "Wooden Diffuser", [el(0, 0, 15, 16, 16, 16, "wood", north="diffuser")] + [el(2 * ((k * 5) % 8), 2 * (k // 4), 15 - .5 * (1 + (k * 7) % 5), 2 * ((k * 5) % 8) + 2, 2 * (k // 4) + 2, 15, "lumber" if k % 3 else "wood") for k in range(32)])
    wall("patch_bay", "Patch Bay", [el(1, 1, 14.6, 31, 15, 16, "steel", north="patch")])
    wall("sign_quiet", "Quiet Sign", bare(3, 5, 13, 10.5, "sign_quiet", 15.5))
    for k, t in (("a", "A"), ("b", "B"), ("c", "C")):
        wall("sign_studio_" + k, f"Sign to Studio {t}", [el(1, 5.5, 15.2, 15, 10, 16, "black", north="sign_" + k)])
    wall("sign_smoke", "No Smoking Sign", bare(4.5, 4.5, 11.5, 11.5, "sign_smoke", 15.6))
    wall("wall_phone", "Wall Telephone", [el(5, 2.6, 13.4, 11, 11.4, 16, "phone", north="dial_phone"), el(3.6, 10.6, 12.6, 12.4, 12.8, 14.8, "phone"), el(3.6, 9, 12.4, 5.6, 11, 15, "phone"), el(10.4, 9, 12.4, 12.4, 11, 15, "phone"), el(4.4, 0, 14.4, 5, 9, 15, "black")])
    wall("key_rack", "Key Rack", [el(2, 4, 15.2, 14, 13, 16, "wood", north="keysboard")])
    wall("dartboard", "Dartboard", [el(2, 2, 15, 14, 14, 15.01, "dart", north="dart", only="north"), el(4, 4, 15.1, 12, 12, 16, "black"), el(9.4, 9, 12.4, 9.7, 9.3, 15, "steel"), el(9.1, 8.7, 11.6, 10, 9.6, 12.6, "red"), el(1, .4, 12.6, 1.3, .7, 16, "steel"), el(.7, .1, 11.8, 1.6, 1, 12.8, "k_green")])
    wall("light_box", "Light-Up Sign", [el(1, 3, 13.4, 31, 14, 16, "black"), el(1.6, 3.6, 13.3, 30.4, 13.4, 13.4, "hot", north="lightbox", glow=13)], light=7)
    wall("wave_picture", "Picture of a Sound", framed(1, 3, 31, 13.6, "wavepic"))
    wall("tapestry", "Rug on the Wall", [el(0, 2, 15.2, 32, 32, 16, "velvet", north="persian"), el(0, 31, 14.6, 32, 32, 15.2, "wood")])
    guitar = [el(4.4, 1, 13.2, 11.6, 6.6, 15.4, "guitar"), el(5, 6.6, 13.2, 11, 10.6, 15.4, "guitar"), el(4, 2.2, 13.4, 12, 5.4, 15.2, "guitar"), el(7, 5, 12.6, 9, 24, 13.4, "neck"), el(6.6, 24, 12.6, 9.4, 28, 13.6, "black"), el(6, 2.4, 12.8, 10, 3.2, 13.2, "chrome")] + [el(7.35 + .4 * i, 2.8, 12.4, 7.42 + .4 * i, 26, 12.5, "chrome") for i in range(4)] + [
        el(6.4, 4.6, 13, 9.6, 5.4, 13.2, "black"), el(5.6, 24.6, 13.6, 10.4, 25.6, 16, "steel")]
    wall("guitar", "Guitar on a Hook", guitar)
    note = lambda c, g: [el(4, 2, 14.4, 7.4, 4.6, 15, c, glow=g), el(6.6, 4.6, 14.4, 7.4, 13, 15, c, glow=g), el(6.6, 12.2, 14.4, 12.6, 13, 15, c, glow=g), el(11.8, 4, 14.4, 12.6, 12.2, 15, c, glow=g), el(9.2, 1.6, 14.4, 12.6, 4.2, 15, c, glow=g), el(8, 7, 15, 8.8, 8, 16, "black")]
    wall("neon_note", "Neon Note", note("led_r", 15), light=6)
    wall("neon_note_off", "Neon Note (Dead)", note("bulb_off", 0))
    wall("shelf_trophies", "Shelf of Awards", [el(0, 3, 9.6, 32, 4, 16, "wood"), el(3, .6, 14.6, 4, 3, 16, "steel"), el(28, .6, 14.6, 29, 3, 16, "steel")] + [e for i, (x, m, h) in enumerate(((4, "brass", 9), (11, "steel", 6), (18, "brass", 7), (26, "brass", 11))) for e in
                                                  (el(x, 4, 11.4, x + 3.4, 5.4, 14.8, "black"), el(x + 1.2, 5.4, 12.6, x + 2.2, 4 + h * .6, 13.6, m), el(x + .4, 4 + h * .6, 11.8, x + 3, 4 + h, 14.4, m))])
    wall("wall_fan", "Wall Fan", [el(7, 6, 13, 9, 10, 16, "acbody"), *ring(8, 8, 0, 6.6, 11, 11.3, "acdark"), el(3, 3, 10.7, 13, 13, 10.71, "ac_fan", north="ac_fan", only="north")])
    # ---- air conditioners
    wall("ac_split", "Air Conditioner", [el(1, 5, 11.4, 31, 14.6, 16, "acbody", north="ac_split")])
    wall("ac_window", "Old Air Conditioner", [el(1.4, 2.4, 9, 14.6, 12.6, 16, "acold", north="ac_window"), el(3, .6, 12, 4, 2.4, 16, "steel"), el(12, .6, 12, 13, 2.4, 16, "steel")])
    prop("ac_tower", "Standing Air Conditioner", [el(2.4, 0, 4, 13.6, 30, 14, "acbody", north="ac_tower"), el(2, 0, 3.6, 14, 1, 14.4, "acdark"), el(4.8, 16.6, 3.9, 11.2, 19.2, 4, "acdark", north="led_g", only="up")], group="floor")
    prop("ac_outdoor", "Air Conditioner's Other Half", [el(.6, 1, 3, 15.4, 14.6, 13.4, "acold", north="ac_fan"), el(1.4, 0, 4, 3, 1, 12.6, "rubber"), el(13, 0, 4, 14.6, 1, 12.6, "rubber")], group="floor")
    # ---- instruments
    kit = ring(16, 8.8, 0, 8.4, 6, 15, "drumred") + ring(16, 8.8, 7.4, 8.7, 5.6, 6.6, "chrome") + ring(16, 8.8, 0, 7.5, 5.7, 5.95, "skin") + [el(8, 0, 9, 9, 3, 10, "chrome"), el(23, 0, 9, 24, 3, 10, "chrome")]
    for cx, cz, r, y0, y1 in ((12, 12, 3.6, 17.4, 22), (20, 12, 4, 17.2, 22), (26, 21, 5, 4, 15), (8, 22, 4.2, 10.6, 14)):
        kit += cyl(cx, cz, r, y0, y1, "drumred") + cyl(cx, cz, r + .2, y1, y1 + .5, "skin") + cyl(cx, cz, r + .3, y1 - .8, y1 - .1, "chrome")
    kit += [el(7.7, 0, 21.7, 8.3, 10.6, 22.3, "chrome"), el(5, 0, 21.6, 11, .7, 22.4, "chrome"), el(25.6, 0, 16.4, 26.4, 5, 17.2, "chrome"), el(21.6, 0, 22.6, 22.4, 5, 23.4, "chrome"), el(29.4, 0, 23, 30.2, 5, 23.8, "chrome")]
    for cx, cz, h, r in ((4.6, 15.6, 18, 3.6), (5.4, 6, 27, 5), (26.6, 7, 29, 5.2)):
        kit += [el(cx - .3, 0, cz - .3, cx + .3, h + .8, cz + .3, "chrome"), el(cx - 3, 0, cz - .3, cx + 3, .6, cz + .3, "chrome")] + cyl(cx, cz, r, h, h + .3, "cymbal")
    kit += cyl(16, 27, 3.8, 8.4, 10.4, "lacquer") + [el(15.5, 0, 26.5, 16.5, 8.4, 27.5, "chrome"), el(12.6, 0, 26.6, 19.4, .7, 27.4, "chrome")]
    prop("drum_kit", "Drum Kit", kit, group="floor")
    lid = [el(1.4, 18.6, 9, 30.6, 19.3, 34, "lacquer", rot=("z", 27, [1.4, 18.6, 20])), el(24, 18, 20, 24.6, 29.4, 20.6, "brass")]
    grand = [el(1, 11, 7, 31, 18, 22, "lacquer"), el(1, 11, 22, 28, 18, 30, "lacquer"), el(1, 11, 30, 22, 18, 38, "lacquer"), el(1, 11, 38, 14, 18, 44, "lacquer"), el(2.4, 17.2, 9, 27, 18.05, 21, "cymbal", up="cymbal"), el(2.4, 17.2, 21, 20, 18.05, 37, "cymbal"),
             el(1, 11, 1, 31, 13, 7, "lacquer"), el(3, 13, 1.2, 29, 14, 6.4, "ivory", up="keys"), el(1, 13, 1, 3, 15.6, 7, "lacquer"), el(29, 13, 1, 31, 15.6, 7, "lacquer"), el(9, 18, 8, 23, 23.4, 8.6, "lacquer", north="score")]
    grand += [el(x, 0, z, x + 1.8, 11, z + 1.8, "lacquer") for x, z in ((3, 4), (27.2, 4), (7, 38))] + [el(14.6, 1.4, 8, 17.4, 11, 9, "lacquer"), el(14.2, .8, 5.8, 17.8, 1.6, 9, "brass")]
    prop("grand_piano", "Grand Piano", grand + lid, group="floor")
    prop("piano_bench", "Piano Bench", move([el(1, 7, 4, 15, 9, 12, "lacquer"), el(1.4, 9, 4.4, 14.6, 10, 11.6, "padding")] + [el(x, 0, z, x + 1, 7, z + 1, "lacquer") for x in (1.6, 13.4) for z in (4.6, 10.4)], dx=8), group="floor")
    prop("music_stand", "Music Stand", [el(7.6, .4, 7.6, 8.4, 17, 8.4, "black"), el(4, 0, 7.5, 12, .6, 8.5, "black"), el(7.5, 0, 4, 8.5, .6, 12, "black"), dict(el(2, 16, 7, 14, 24, 7.6, "black", south="black", north="score"), rot=("x", 22, [8, 16, 7.4]))], group="floor", solid=False)
    prop("music_stand_empty", "Empty Music Stand", [el(7.6, .4, 7.6, 8.4, 17, 8.4, "black"), el(4, 0, 7.5, 12, .6, 8.5, "black"), el(7.5, 0, 4, 8.5, .6, 12, "black"), el(2, 16, 7, 14, 24, 7.6, "black", rot=("x", 22, [8, 16, 7.4]))], group="floor", solid=False)
    prop("timpani", "Kettledrum", cyl(8, 8, 6.4, 6, 12.6, "cymbal") + cyl(8, 8, 4.4, 3, 6, "cymbal") + cyl(8, 8, 6.7, 12.6, 13.6, "skin") + [el(1, 0, 7.4, 2.2, 12, 8.6, "chrome"), el(13.8, 0, 7.4, 15, 12, 8.6, "chrome"), el(1, 0, 7.4, 15, 1, 8.6, "chrome")], group="floor")
    prop("cello_case", "Cello Case", [el(3, .4, 9.6, 13, 11, 15.4, "case"), el(4, 11, 10, 12, 18, 15.2, "case"), el(5.6, 18, 10.6, 10.4, 28, 14.8, "case"), el(7, 13, 8.8, 9, 15.4, 9.8, "chrome")], group="wall0")
    prop("bass_drum", "Bass Drum on a Stand", ring(8, 12, 0, 7.6, 4, 12, "wood") + ring(8, 12, 0, 7, 3.8, 3.99, "skin") + [el(1, 0, 5, 2, 9, 11, "chrome"), el(14, 0, 5, 15, 9, 11, "chrome"), el(1, 0, 7, 15, 1, 9, "chrome")], group="floor")
    # ---- the working rooms
    prop("gobo", "Acoustic Screen", [el(.6, 1.4, 6, 31.4, 30, 10, "wood", north="wood", south="wood"), el(2, 2.8, 5.6, 30, 28.6, 6, "foam", north="foam_front"), el(2, 2.8, 10, 30, 28.6, 10.4, "foam", south="foam_front"), el(2, 0, 3, 4, 1.4, 13, "wood"), el(28, 0, 3, 30, 1.4, 13, "wood")], group="floor")
    for n, t in (("1", "Tape Shelves"), ("2", "Tape Shelves (Labelled Alike)")):
        prop("tape_shelf_" + n, t, [el(0, 0, 4, 16, 46, 12, "dark", north="spines" + n, south="spines" + n)], group="floor")
    prop("tape_shelf_empty", "Empty Tape Shelves", [el(0, 0, 4, .8, 46, 12, "dark"), el(15.2, 0, 4, 16, 46, 12, "dark"), el(.8, 0, 7.8, 15.2, 46, 8.2, "dark")] + [el(.8, y, 4, 15.2, y + .8, 12, "steel") for y in (0, 15, 30, 45.2)], group="floor")
    prop("tape_machine", "Tape Machine", [el(1, 0, 3, 15, 14, 14.6, "steel"), el(1, 14, 5, 15, 28, 14, "mx_dark"), el(1.4, 14.6, 4.6, 14.6, 27.4, 5, "metal"), el(1.6, 19, 4.2, 8, 25.4, 4.21, "reel", north="reel", only="north"), el(8, 19, 4.2, 14.4, 25.4, 4.21, "reel", north="reel", only="north"),
                                         el(6, 15.4, 3.8, 10, 18, 4.6, "sp_frame"), el(2, 15.6, 4.3, 4.6, 17.6, 4.6, "sp_frame", north="vu", glow=7), el(11.4, 15.6, 4.3, 14, 17.6, 4.6, "sp_frame", north="vu", glow=7), el(3, 2, 2.8, 13, 12, 3, "metal")], group="floor")
    bench = [el(0, 11, 2, 32, 12.6, 15, "lumber"), el(1, 0, 3, 2.6, 11, 4.6, "wood"), el(29.4, 0, 3, 31, 11, 4.6, "wood"), el(1, 0, 13, 2.6, 11, 14.6, "wood"), el(29.4, 0, 13, 31, 11, 14.6, "wood"), el(1, 3, 3.6, 31, 4, 14, "lumber"),
             el(3, 12.6, 8.6, 12, 18.6, 14.6, "steel", north="scope", glow=0), el(15, 12.6, 9, 22, 14.4, 13, "mx_dark"), el(16, 14.4, 10, 17, 15.2, 11, "k_red"), el(19, 14.4, 10, 20, 15.2, 11, "k_blue"), el(24, 12.6, 5, 25, 13.2, 9, "steel"), el(25, 12.6, 4.6, 27.6, 13.6, 5.6, "k_red"),
             el(14, 12.6, 4, 19, 13, 7, "mx_deck"), el(29, 12.6, 11, 29.8, 24, 11.8, "sp_frame"), el(22, 23.4, 11, 29.8, 24, 11.8, "sp_frame"), el(20.6, 21.4, 9.6, 24, 23.8, 13, "sp_frame"), el(5, 4, 5, 14, 9, 12, "cardboard", north="box_front"), el(18, 4, 5, 28, 8.4, 12.6, "case", north="case_front")]
    prop("workbench", "Repair Bench", bench, group="wall0")
    wall("pegboard", "Tool Board", [el(0, 0, 15.2, 32, 16, 16, "wood", north="pegs")])
    # ---- the big halls
    prop("podium", "Conductor's Podium", [el(0, 0, 0, 16, 4, 16, "lumber"), el(.4, 4, .4, 15.6, 4.4, 15.6, "velvet")], group="floor")
    prop("theatre_seat", "Theatre Seat", [el(1.4, 5.6, 2.6, 14.6, 8.4, 11.6, "velvet"), el(1.4, 6, 11.6, 14.6, 20, 14, "velvet"), el(1.2, 19.4, 11.8, 14.8, 21, 14.4, "wood"), el(0, 0, 5, 1.4, 11.6, 13, "dark"), el(14.6, 0, 5, 16, 11.6, 13, "dark"), el(0, 11.6, 3.6, 1.4, 12.6, 13, "wood"), el(14.6, 11.6, 3.6, 16, 12.6, 13, "wood")], group="floor")
    prop("theatre_seat_up", "Theatre Seat, Folded", [el(1.4, 6, 8.6, 14.6, 15, 11.4, "velvet2"), el(1.4, 6, 11.6, 14.6, 20, 14, "velvet"), el(1.2, 19.4, 11.8, 14.8, 21, 14.4, "wood"), el(0, 0, 5, 1.4, 11.6, 13, "dark"), el(14.6, 0, 5, 16, 11.6, 13, "dark"), el(0, 11.6, 3.6, 1.4, 12.6, 13, "wood"), el(14.6, 11.6, 3.6, 16, 12.6, 13, "wood")], group="floor")
    for n, t, tex in (("curtain", "Stage Curtain", "curtain"), ("curtain_hem", "Stage Curtain's Hem", "curtain_hem")):
        prop(n, t, [el(2 * i, 0, 6 + (i % 2) * 1.6, 2 * i + 2, 16, 9.6 + (i % 2) * 1.6, "curtain") for i in range(8)] if n == "curtain" else [el(0, 3, 6, 16, 16, 11, "curtain", north=tex, south=tex), el(0, 0, 6.4, 16, 3, 10.6, "cymbal")], group="hang")
    prop("tv_camera", "Television Camera", cyl(8, 9, 5.6, 0, 2, "sp_frame") + [el(6.8, 2, 7.8, 9.2, 17, 10.2, "steel"), el(5.4, 17, 6, 10.6, 18.6, 12, "sp_frame"), el(4, 18.6, 4, 12, 27, 14, "mx_dark"), el(5.4, 20, .8, 10.6, 25.2, 4, "sp_frame"), el(6, 20.6, .7, 10, 24.6, .8, "glasslens"),
                                                               el(5, 27, 7, 11, 29.6, 13, "sp_frame"), el(11, 27.4, 5, 12, 28.4, 6, "led_off"), el(4.6, 21, 14, 6, 22, 15.8, "sp_frame"), el(3, 23, 7, 4, 25, 11, "metal")], group="floor")
    prop("tv_camera_on", "Television Camera (On)", cyl(8, 9, 5.6, 0, 2, "sp_frame") + [el(6.8, 2, 7.8, 9.2, 17, 10.2, "steel"), el(5.4, 17, 6, 10.6, 18.6, 12, "sp_frame"), el(4, 18.6, 4, 12, 27, 14, "mx_dark"), el(5.4, 20, .8, 10.6, 25.2, 4, "sp_frame"), el(6, 20.6, .7, 10, 24.6, .8, "glasslens"),
                                                                     el(5, 27, 7, 11, 29.6, 13, "sp_frame"), el(11, 27.4, 5, 12, 28.4, 6, "led_r", glow=15), el(4.6, 21, 14, 6, 22, 15.8, "sp_frame"), el(3, 23, 7, 4, 25, 11, "metal")], light=2, group="floor")
    lampels = lambda lit: [el(7.6, .4, 7.6, 8.4, 25, 8.4, "chrome"), el(3, 0, 7.5, 13, .6, 8.5, "chrome"), el(7.5, 0, 3, 8.5, .6, 13, "chrome"), el(3.6, 24, 5, 12.4, 31.6, 11, "barn"), el(4.4, 24.8, 4.8, 11.6, 30.8, 5, "hot" if lit else "bulb_off", glow=15 if lit else 0), el(2.6, 24, 1.6, 3.6, 31.6, 5, "barn"), el(12.4, 24, 1.6, 13.4, 31.6, 5, "barn")]
    prop("studio_light", "Studio Light on a Stand", lampels(True), light=13, group="floor", solid=False)
    prop("studio_light_off", "Studio Light on a Stand (Off)", lampels(False), group="floor", solid=False)
    prop("ceiling_light", "Hanging Studio Light", [el(7.4, 11, 7.4, 8.6, 16, 8.6, "sp_frame"), el(3.6, 3, 5, 12.4, 11, 12, "barn"), el(4.4, 3.8, 4.8, 11.6, 10.2, 5, "hot", glow=15), el(3, 2, 1.8, 13, 3, 5, "barn"), el(3, 11, 1.8, 13, 12, 5, "barn")], light=11, group="ceiling", solid=False)
    brace = [el(7, 0, 9, 9, 47, 10, "lumber"), el(1, 0, 9, 2.4, 48, 10, "lumber"), el(13.6, 0, 9, 15, 48, 10, "lumber"), el(7, .2, 10, 9, 1.6, 15.6, "lumber"), el(6, 1.6, 12.6, 10, 4, 15.4, "sofa2")]
    for n, t in (("paper", "Set Wall"), ("window", "Set Wall with a Painted Window")):
        prop("set_" + n, t, [el(0, 0, 8, 16, 48, 9, "ply", north="flat_" + n)] + brace, group="floor")
    prop("floor_lamp", "Floor Lamp", cyl(8, 8, 4, 0, 1, "brass") + [el(7.6, 1, 7.6, 8.4, 22, 8.4, "brass")] + cyl(8, 8, 4.6, 21, 28, "lampshade", glow=13), light=11, group="floor", solid=False)
    prop("armchair", "Armchair", [el(1, 1.4, 2, 15, 6.4, 15, "chairgreen2"), el(3, 6.4, 2.4, 13, 8.6, 11, "chairgreen"), el(.4, 5, 2, 3, 11, 15, "chairgreen"), el(13, 5, 2, 15.6, 11, 15, "chairgreen"), el(1.4, 6, 11, 14.6, 17.6, 15.4, "chairgreen2")] + [el(x, 0, z, x + 1.2, 1.4, z + 1.2, "wood") for x in (1.6, 13.2) for z in (2.6, 13)], group="floor")
    prop("coffee_table", "Low Table", [el(1, 6, 3, 31, 7.2, 13, "wood"), el(2, 0, 4, 3.2, 6, 5.2, "wood"), el(28.8, 0, 4, 30, 6, 5.2, "wood"), el(2, 0, 10.8, 3.2, 6, 12, "wood"), el(28.8, 0, 10.8, 30, 6, 12, "wood"), el(9, 7.2, 6, 15, 7.5, 10.4, "paper", up="sheet"), el(20, 7.2, 6.6, 22, 9.4, 8.6, "white")], group="floor")
    tv = lambda pic, g: [el(1.4, 0, 3, 14.6, 5, 13, "wood"), el(1, 5, 2.4, 15, 16, 14, "wood"), el(2, 6, 2.2, 11.4, 15, 2.4, "black", north=pic, glow=g), el(12, 12.4, 1.8, 13.6, 14, 2.4, "chrome"), el(12, 9.4, 1.8, 13.6, 11, 2.4, "chrome"), el(7.8, 16, 7, 8.2, 24, 7.4, "chrome", rot=("z", 22, [8, 16, 7.2])), el(7.8, 16, 7, 8.2, 24, 7.4, "chrome", rot=("z", -28, [8, 16, 7.2]))]
    prop("old_tv", "Old Television", tv("crt", 0), group="floor")
    prop("old_tv_on", "Old Television (On)", tv("crt_lit", 13), light=7, group="floor")
    rug = lambda x, z, X, Z: [el(x, .05, z, X, .5, Z, "velvet", up="persian")]
    prop("rug", "Patterned Rug", rug(1, 1, 31, 47), group="floor", solid=False)
    prop("microphone_hanging", "Hanging Microphone", [el(7.9, 5, 7.9, 8.1, 16, 8.1, "black"), el(7, 1, 7, 9, 5, 9, "steel"), el(6.6, .4, 6.6, 9.4, 2.6, 9.4, "sp_grille")], group="ceiling", solid=False)


def main():
    save(flat((226, 216, 168), 16, 6), "tape_strip")
    textures()
    props()
    path = "src/main/resources/data/backrooms/studio_props.json"
    old = json.load(open(path))
    mine = {p["name"] for p in S.PROPS}
    S.w(path, [p for p in old if p["name"] not in mine] + S.PROPS)
    lang = json.load(open(S.R + "lang/en_us.json"))
    for n, t in S.MADE.items():
        lang["block.backrooms." + n] = t
    open(S.R + "lang/en_us.json", "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
    for p in ("wither_immune", "dragon_immune"):
        q = f"src/main/resources/data/minecraft/tags/block/{p}.json"
        d = json.load(open(q))
        d["values"] += ["backrooms:" + n for n in S.MADE if "backrooms:" + n not in d["values"]]
        open(q, "w").write(json.dumps(d, indent=1))
    print(len(S.MADE), "more objects,", len(S.POSTERS), "of them posters; most parts", max(len(p["parts"]) for p in S.PROPS))


if __name__ == "__main__":
    main()
