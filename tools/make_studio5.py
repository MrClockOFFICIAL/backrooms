#!/usr/bin/env python3
"""The Abandoned Studio's three levels (23 Dec): objects of the foley room, mastering suite, tape duplication room, radio booth and lighting store, the Loading Dock, the Backlot and
the Rigging, and what lies about on the bottom level. Run after make_studio4.py, from the repository root:  python3 tools/make_studio5.py

It adds to data/backrooms/studio_props.json. Every house, sign and label here is made up.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(__file__))
import make_studio3 as S
import make_studio4 as F
from make_studio3 import el, flat, prop, save
from make_studio4 import cyl

S.rng = np.random.default_rng(29)
R = np.random.default_rng(31)
draw = S.draw


def noise(img, g):
    a = np.asarray(img).astype(np.int16).copy()
    n = R.integers(-g, g + 1, a.shape[:2])[..., None]
    a[..., :3] = np.clip(a[..., :3] + n, 0, 255)
    return a.astype(np.uint8)


# ------------------------------------------------------------------------------------------------ house fronts: painted flats, eight blocks wide and six high, in four pieces
def house(kind):
    W, H = 256, 192
    base, trim, door, roof = {"a": ((150, 74, 58), (226, 218, 200), (44, 84, 66), (70, 62, 60)), "b": ((214, 204, 170), (250, 246, 236), (140, 44, 38), (92, 70, 58)),
                              "c": ((112, 136, 140), (236, 234, 226), (196, 150, 54), (54, 60, 68)), "d": ((186, 150, 120), (92, 60, 44), (52, 60, 98), (112, 62, 48))}[kind]
    im = Image.new("RGB", (W, H), base)
    d = ImageDraw.Draw(im)
    dark = tuple(int(c * .82) for c in base)
    if kind in "ad":                                                                   # bricks
        for y in range(0, H, 8):
            d.line((0, y, W, y), fill=dark)
            for x in range((y // 8 % 2) * 8, W, 16):
                d.line((x, y, x, y + 8), fill=dark)
    else:                                                                              # boards
        for y in range(0, H, 10):
            d.line((0, y, W, y), fill=dark, width=2)
    d.rectangle((0, 0, W, 20), fill=roof)
    for x in range(0, W, 12):
        d.arc((x, 6, x + 12, 26), 0, 180, fill=tuple(int(c * .7) for c in roof), width=2)
    d.rectangle((0, 20, W, 25), fill=trim)

    def window(x, y, w, h, lit):
        d.rectangle((x - 5, y - 5, x + w + 5, y + h + 7), fill=trim)
        d.rectangle((x, y, x + w, y + h), fill=(232, 204, 130) if lit else (52, 66, 82))
        if not lit:
            d.polygon((x, y + h, x + w * .55, y, x + w * .8, y, x + w * .25, y + h), fill=(74, 92, 110))
        else:
            d.polygon((x, y, x + w * .3, y, x, y + h), fill=(196, 150, 110))
            d.polygon((x + w, y, x + w * .7, y, x + w, y + h), fill=(196, 150, 110))
        d.line((x + w / 2, y, x + w / 2, y + h), fill=trim, width=3)
        d.line((x, y + h / 2, x + w, y + h / 2), fill=trim, width=3)
    k = "abcd".index(kind)
    for n, x in enumerate((26, 108, 190)):
        window(x, 42, 40, 44, n == k % 3)
    dx = (104, 28, 184, 104)[k]
    d.rectangle((dx - 6, 108, dx + 50, H), fill=trim)
    d.rectangle((dx, 114, dx + 44, H), fill=door)
    for a, b in ((8, 122), (26, 122), (8, 156), (26, 156)):
        d.rectangle((dx + a, b, dx + a + 11, b + 26), outline=tuple(int(c * .7) for c in door), width=2)
    d.ellipse((dx + 36, 150, dx + 41, 155), fill=(220, 196, 110))
    for x in (26, 108, 190):
        if abs(x - dx) > 30:
            window(x, 118, 40, 44, False)
    d.rectangle((0, H - 6, W, H), fill=dark)
    a = noise(im, 6)
    for s in range(4):
        save(a[:, s * 64:(s + 1) * 64], f"house_{kind}_{s}")


def textures():
    for n, c, g in (("gravel", (128, 124, 118), 40), ("sandtray", (206, 188, 140), 14), ("leaves", (134, 92, 44), 44), ("shoeblack", (24, 22, 22), 5), ("shoebrown", (104, 62, 34), 8), ("shoered", (166, 34, 40), 6),
                    ("shoewhite", (224, 222, 214), 6), ("shoeblue", (44, 70, 120), 6), ("monitorbox", (40, 34, 30), 6), ("cone", (22, 22, 24), 4), ("shutterbar", (150, 154, 156), 8), ("hazard", (204, 168, 40), 10),
                    ("galv", (134, 138, 140), 10), ("tilewhite", (206, 204, 196), 14), ("bin", (70, 84, 78), 8), ("postred", (166, 36, 32), 8), ("lampgreen", (38, 54, 48), 6), ("lampglow", (255, 232, 176), 3)):
        save(flat(c, g=g), n)

    def leaves(d, W, H):
        for _ in range(60):
            x, y = R.uniform(0, W), R.uniform(0, H)
            c = [(168, 104, 40), (120, 70, 30), (180, 140, 60), (110, 100, 44)][R.integers(4)]
            d.ellipse((x - W * .07, y - H * .035, x + W * .07, y + H * .035), fill=c)
    draw("leaves", (96, 66, 36), leaves, (32, 32), g=8)

    def stones(d, W, H):
        for _ in range(170):
            x, y, r, c = R.uniform(0, W), R.uniform(0, H), R.uniform(.02, .055) * W, int(R.uniform(84, 176))
            d.ellipse((x - r, y - r, x + r, y + r), fill=(c, c - 3, c - 8))
    draw("gravel", (92, 88, 84), stones, (32, 32), g=8)

    def decks(seed):
        q = np.random.default_rng(seed)

        def f(d, W, H):
            for k in range(8):
                y0, y1 = H * (k / 8 + .008), H * ((k + 1) / 8 - .008)
                h = y1 - y0
                d.rectangle((W * .02, y0, W * .98, y1), fill=(58, 60, 64), outline=(24, 24, 26), width=max(1, W // 60))
                d.rectangle((W * .08, y0 + h * .18, W * .52, y0 + h * .82), fill=(20, 20, 22))
                d.rectangle((W * .12, y0 + h * .28, W * .48, y0 + h * .72), fill=(224, 216, 190))
                for x in (.22, .38):
                    d.ellipse((W * x - h * .13, y0 + h * .36, W * x + h * .13, y0 + h * .62), fill=(36, 34, 34))
                for j in range(6):
                    on = j < q.integers(2, 6)
                    d.rectangle((W * (.58 + j * .06), y0 + h * .24, W * (.62 + j * .06), y0 + h * .4), fill=((80, 230, 110) if j < 4 else (240, 70, 50)) if on else (30, 40, 34))
                d.rectangle((W * .58, y0 + h * .56, W * .70, y0 + h * .76), fill=(150, 152, 154))
                d.ellipse((W * .80, y0 + h * .56, W * .80 + h * .22, y0 + h * .78), fill=(230, 40, 36))
        return f
    draw("decks1", (30, 30, 32), decks(1), (48, 144), g=3)
    draw("decks2", (30, 30, 32), decks(2), (48, 144), g=3)

    def cans(lit):
        def f(d, W, H):
            for k in range(3):
                y = H * (k + .5) / 3
                r = W * .36
                d.ellipse((W * .5 - r, y - r, W * .5 + r, y + r), fill=(26, 26, 28), outline=(70, 70, 74), width=W // 24)
                d.ellipse((W * .5 - r * .72, y - r * .72, W * .5 + r * .72, y + r * .72), fill=(255, 240, 196) if lit else (60, 66, 72))
                for j in (.52, .32):
                    d.ellipse((W * .5 - r * j, y - r * j, W * .5 + r * j, y + r * j), outline=(255, 214, 130) if lit else (96, 104, 110), width=W // 40)
        return f
    draw("fresnels", (0, 0, 0, 0), cans(False), (32, 96), g=2)
    draw("fresnels_lit", (0, 0, 0, 0), cans(True), (32, 96), g=2)
    draw("grate", (0, 0, 0, 0), lambda d, W, H: [[d.line((k * W / 8, 0, k * W / 8, H), fill=(92, 96, 98, 255), width=W // 22) for k in range(9)],
                                                 [d.line((0, k * H / 4, W, k * H / 4), fill=(120, 124, 126, 255), width=W // 20) for k in range(5)]], (32, 32), g=4)

    def slats(d, W, H):
        for k in range(24):
            y = H * k / 24
            d.rectangle((0, y, W, y + H / 24), fill=(150, 154, 156))
            d.rectangle((0, y + H / 24 * .72, W, y + H / 24), fill=(98, 102, 106))
            d.line((0, y + 1, W, y + 1), fill=(182, 186, 188))
        d.rectangle((0, H * .94, W, H), fill=(70, 72, 76))
        d.rectangle((W * .44, H * .86, W * .56, H * .89), fill=(40, 40, 42))
        for _ in range(26):
            x, y = R.uniform(0, W), R.uniform(0, H)
            d.line((x, y, x + R.uniform(-9, 9), y + R.uniform(4, 40)), fill=(134, 118, 100), width=2)
    draw("shutter", (150, 154, 156), slats, (96, 96), g=5)
    for n in range(1, 5):
        draw(f"bay{n}", (204, 168, 40), lambda d, W, H, n=n: F.fit(d, (W * .1, H * .1, W * .9, H * .9), str([3, 7, 7, 12][n - 1]), (24, 24, 24)), (32, 32), g=5)

    def tree(d, W, H):
        for _ in range(130):
            a, r = R.uniform(0, 6.283), R.uniform(0, 1) ** .5
            x, y, s, c = W * (.5 + .34 * r * math.cos(a)), H * (.34 + .27 * r * math.sin(a)), W * R.uniform(.08, .16), int(R.uniform(60, 128))
            d.ellipse((x - s, y - s, x + s, y + s), fill=(int(c * .55), c, int(c * .42), 255))
        d.rectangle((W * .44, H * .56, W * .56, H), fill=(92, 66, 44, 255))
    draw("flat_tree", (0, 0, 0, 0), tree, (32, 96), g=4)
    top, low = np.array((104, 152, 206)), np.array((226, 226, 214))                     # a painted sky, two blocks to a shade, pale at the bottom
    for k in range(6):
        c = tuple(int(v) for v in low + (top - low) * (k / 5))
        for n, cloud in ((f"sky{k}", False), (f"sky{k}c", True)):
            def f(d, W, H, c=c, cloud=cloud):
                for j in range(5):
                    y = R.uniform(0, H)
                    d.line((0, y, W, y + R.uniform(-3, 3)), fill=tuple(min(255, int(v + R.uniform(-4, 5))) for v in c), width=W // 14)
                if cloud:
                    for _ in range(6):
                        x, y, r = R.uniform(.25, .75) * W, R.uniform(.4, .65) * H, R.uniform(.12, .24) * W
                        d.ellipse((x - r, y - r * .55, x + r, y + r * .55), fill=(240, 240, 236))
            draw(n, c, f, (32, 32), g=2)
    for k in "abcd":
        house(k)


# ------------------------------------------------------------------------------------------------ objects
def shoe(x, z, m, flip=False, h=2.2, up=0):
    a, b = (z, z + 7) if not flip else (z + 1.5, z + 8.5)
    return [el(x, up, a, x + 2.8, up + .7, b, "shoeblack"), el(x + .1, up + .7, a + .2, x + 2.7, up + 1.7, b - .2, m), el(x + .1, up + 1.7, b - 3.6 if not flip else a + .2, x + 2.7, up + 1.7 + h, b - .2 if not flip else a + 3.6, m)]


def stagelamp(lit):
    g = 15 if lit else 0
    return cyl(8, 8, 5, 0, 1.2, "sp_frame") + [el(7.4, 1.2, 7.4, 8.6, 14, 8.6, "steel"), el(2.6, 13, 7, 3.6, 22, 9, "sp_frame"), el(12.4, 13, 7, 13.4, 22, 9, "sp_frame"), el(2.6, 13, 7, 13.4, 14, 9, "sp_frame"),
                                               el(3.8, 15, 3.4, 12.2, 23.4, 13, "barn"), el(4.8, 16, 3.1, 11.2, 22.4, 3.4, "hot" if lit else "glasslens", glow=g),
                                               el(3, 23.4, .8, 13, 23.8, 3.4, "barn"), el(3, 14.6, .8, 13, 15, 3.4, "barn")]


def props():
    wood = "lumber"
    for n, t, m in (("gravel", "Foley Tray (Gravel)", "gravel"), ("sand", "Foley Tray (Sand)", "sandtray"), ("planks", "Foley Tray (Loose Boards)", None), ("leaves", "Foley Tray (Dry Leaves)", "leaves")):
        rim = [el(0, 0, 0, 16, 3, 1, wood), el(0, 0, 15, 16, 3, 16, wood), el(0, 0, 1, 1, 3, 15, wood), el(15, 0, 1, 16, 3, 15, wood)]
        fill = [el(1, 0, 1, 15, 2, 15, m, up=m)] if m else [el(1 + 2.8 * k, 0, 1, 3.6 + 2.8 * k, 1.6 + (k % 2) * .5, 15, "ply") for k in range(5)]
        prop("tray_" + n, t, rim + fill, group="floor")
    prop("shoes_1", "Odd Shoes", shoe(1.2, 4, "shoebrown") + shoe(5, 4.6, "shoered", h=4.4) + shoe(9.4, 3.4, "shoeblack") + shoe(12.8, 4.4, "shoewhite", h=1.2), solid=False, group="floor")
    prop("shoes_2", "Odd Shoes, One Turned Round", shoe(1.0, 4, "shoeblue", h=1.2) + shoe(4.8, 4, "shoebrown", h=5.4) + shoe(9, 3, "shoered", True) + shoe(12.6, 4.6, "shoeblack", h=3.4), solid=False, group="floor")
    prop("shoes_3", "Three Odd Shoes", shoe(1.2, 4.2, "shoewhite") + shoe(6, 3.6, "shoeblack", h=6) + shoe(11.4, 4.4, "shoeblue", h=1.4), solid=False, group="floor")
    frame = [el(0, 0, 5, 1.6, 34, 11, wood), el(14.4, 0, 5, 16, 34, 11, wood), el(1.6, 32, 5, 14.4, 34, 11, wood), el(0, 0, 1, 1.6, 1.6, 15, wood), el(14.4, 0, 1, 16, 1.6, 15, wood)]
    prop("foley_door", "Door in a Frame", frame + [el(1.6, .4, 7, 14.4, 32, 9, "ply"), el(3.4, 4, 6.7, 12.6, 14, 7, "wood"), el(3.4, 18, 6.7, 12.6, 29, 7, "wood"), el(12, 15.4, 5.6, 13.2, 16.6, 10.4, "brass")], group="floor")
    prop("mastering_chair", "Engineer's Chair", [el(2, 0, 7.2, 14, 1, 8.8, "sp_frame"), el(7.2, 0, 2, 8.8, 1, 14, "sp_frame"), el(7.2, 1, 7.2, 8.8, 8, 8.8, "steel"), el(2.6, 8, 2.6, 13.4, 10.6, 13, "shoeblack"),
                                                  el(3, 11, 12, 13, 25, 14, "shoeblack"), el(7, 9, 13, 9, 13, 14.6, "sp_frame"), el(1.4, 13, 5, 2.8, 14, 12, "sp_frame"), el(13.2, 13, 5, 14.6, 14, 12, "sp_frame"),
                                                  el(1.6, 9, 9, 2.6, 13, 10, "sp_frame"), el(13.4, 9, 9, 14.4, 13, 10, "sp_frame")], group="floor")
    big = [el(1, 0, 2, 31, 47, 15, "monitorbox")]
    for cy, r in ((11.5, 8.6), (30, 8.6)):
        for k, (q, m, z) in enumerate(((r, "sp_frame", 1.5), (r * .86, "cone", 1.2), (r * .34, "sp_frame", .9))):
            for i in range(4):
                L = q * math.tan(math.pi / 8)
                e = el(16 - q, cy - L, z, 16 + q, cy + L, 2.1 - i * .004, m, rot=("z", i * 45, [16, cy, z]))
                big.append(dict(e, ring=True) if False else e)
    big += [el(5, 41, 1.3, 27, 45.4, 2, "sp_frame"), el(7, 42, 1.1, 25, 44.4, 1.3, "cone"), el(28, 2, 1.7, 29.4, 3.4, 2, "led_r", glow=9)]
    big = [e for e in big if not e["rot"]] + [el(16 - q, cy - q * .72, z, 16 + q, cy + q * .72, 2, m) for cy, r in ((11.5, 8.6), (30, 8.6)) for q, m, z in ((r, "sp_frame", 1.5), (r * .86, "cone", 1.2), (r * .34, "sp_frame", .9))] \
        + [el(16 - q * .72, cy - q, z + .02, 16 + q * .72, cy + q, 2, m) for cy, r in ((11.5, 8.6), (30, 8.6)) for q, m, z in ((r, "sp_frame", 1.5), (r * .86, "cone", 1.2), (r * .34, "sp_frame", .9))]
    prop("monitor_huge", "Huge Studio Monitor", big, group="speaker")
    for n in "12":
        prop("deck_wall_" + n, "Wall of Cassette Decks" + (" (Fast)" if n == "2" else ""), [el(0, 0, 6, 16, 48, 15, "mx_dark"), el(.3, .5, 5.6, 15.7, 47.5, 6, "mx_dark", north="decks" + n, glow=6)], light=3, group="floor")
    prop("radio_desk", "Announcer's Desk", [el(0, 11, 1, 32, 12.6, 15, "wood"), el(1, 0, 2, 3, 11, 14, "wood"), el(29, 0, 2, 31, 11, 14, "wood"), el(3, 3, 12, 29, 11, 13, "wood"),
                                             el(14.6, 12.6, 10, 17.4, 13.4, 12.6, "sp_frame"), el(15.6, 13.4, 11, 16.4, 23, 11.8, "steel"), el(15.6, 22.4, 6, 16.4, 23.2, 11.8, "steel"), el(14.4, 18.4, 4.6, 17.6, 24, 7.6, "sp_grille"),
                                             el(14.2, 19.6, 4.4, 17.8, 20.4, 7.8, "steel"), el(4, 12.6, 5, 10, 14.6, 12, "mx_dark"), el(5, 14.6, 6, 6, 15.2, 7, "led_r", glow=10), el(7, 14.6, 6, 8, 15.2, 7, "k_blue"), el(21, 12.6, 4, 28, 12.8, 12, "paper"),
                                             ], group="wall0x")
    for lit in (False, True):
        s = "_on" if lit else ""
        prop("stage_lamp" + s, "Stage Lamp" + (" (On)" if lit else ""), stagelamp(lit), light=14 if lit else 0, group="floor", solid=True)
        prop("lamp_rack" + s, "Rack of Stage Lamps" + (" (On)" if lit else ""), [el(0, 0, 4, 1, 47, 15, "steel"), el(15, 0, 4, 16, 47, 15, "steel")] + [el(1, y, 4, 15, y + .8, 15, "steel") for y in (0, 15.6, 31.2, 46)]
             + [el(3, y + 2.4, 6, 13, y + 12.4, 14, "barn") for y in (0, 15.6, 31.2)] + [el(0, 0, 5.4, 16, 46, 5.5, "fresnels", only="north", north="fresnels_lit" if lit else "fresnels", glow=15 if lit else 0)], light=13 if lit else 0, group="floor")
    # ---- the Loading Dock
    prop("shutter", "Roller Shutter", [el(0, 0, 6, 48, 46, 8, "shutterbar", north="shutter", south="shutter"), el(0, 44, 3, 48, 48, 13, "galv"), el(0, 0, 4, 1.6, 44, 10, "galv"), el(46.4, 0, 4, 48, 44, 10, "galv")], group="floor")
    prop("shutter_up", "Roller Shutter (Up)", [el(0, 12, 3, 48, 16, 13, "galv"), el(1.6, 8, 6, 46.4, 12, 8, "shutterbar"), el(0, 0, 4, 1.6, 12, 10, "galv"), el(46.4, 0, 4, 48, 12, 10, "galv")], group="floor")
    prop("flight_tall", "Tall Flight Case", [el(1, 1.6, 1, 15, 31, 15, "case"), el(.6, 1.4, .6, 15.4, 2.4, 15.4, "steel"), el(.6, 15.6, .6, 15.4, 17, 15.4, "steel"), el(.6, 30.4, .6, 15.4, 31.4, 15.4, "steel"), el(2, 0, 2, 4, 1.4, 4, "black"),
                                             el(12, 0, 2, 14, 1.4, 4, "black"), el(2, 0, 12, 4, 1.4, 14, "black"), el(12, 0, 12, 14, 1.4, 14, "black"), el(5, 22, .5, 11, 26, 1, "tape_strip")], group="floor")
    prop("dolly", "Dolly", [el(1, 2, 1, 15, 3.4, 15, "ply"), el(1.6, 0, 1.6, 3.6, 2, 3.6, "black"), el(12.4, 0, 1.6, 14.4, 2, 3.6, "black"), el(1.6, 0, 12.4, 3.6, 2, 14.4, "black"), el(12.4, 0, 12.4, 14.4, 2, 14.4, "black")], group="floor")
    for n in range(1, 5):
        prop(f"bay_number_{n}", f"Bay Number {[3, 7, 7, 12][n - 1]}" + (" (Again)" if n == 3 else ""), [el(3, 3, 15.5, 13, 13, 16, "hazard", north=f"bay{n}")], solid=False, group="wall")
    # ---- the Backlot
    for k, t in (("a", "Brick House Front"), ("b", "Cream House Front"), ("c", "Grey House Front"), ("d", "Tan House Front")):
        for s in range(4):
            tex = f"house_{k}_{3 - s}"                                                   # (seen from the front, a thing's +x is to the left)
            door = {"a": (1, 2), "b": (0,), "c": (2, 3), "d": (1, 2)}[k]
            els = [el(0, 0, 4, 32, 96, 5, "ply", north=tex), el(2, 0, 5, 3.6, 95, 6.6, wood), el(28.4, 0, 5, 30, 95, 6.6, wood)] + [el(3.6, y, 5, 28.4, y + 1.6, 6.6, wood) for y in (1, 32, 63, 93)]
            els += [el(15, y, 6.6 + (30 - y) / 4 if False else 6.6, 16.6, y + 8, 6.6 + max(1.6, 9.2 - y / 5), wood) for y in (0, 8, 16, 24)] + [el(14, 0, 13, 17.6, 3, 15.8, "sofa2")]
            prop(f"house_{k}_{s}", t + f" ({s + 1} of 4)", els, group="floor")
    prop("street_lamp", "Street Lamp", [el(5.6, 0, 5.6, 10.4, 3, 10.4, "lampgreen"), el(7.2, 3, 7.2, 8.8, 46, 8.8, "lampgreen"), el(5, 46, 5, 11, 47, 11, "lampgreen"), el(5.6, 47, 5.6, 10.4, 56, 10.4, "lampglow", glow=15), el(4.6, 56, 4.6, 11.4, 57.4, 11.4, "lampgreen"),
                                         el(6.6, 57.4, 6.6, 9.4, 59, 9.4, "lampgreen")], light=14, group="floor")
    prop("fake_tree", "Painted Tree", [el(0, 0, 7, 16, 48, 7.1, "flat_tree", only="north south", north="flat_tree", south="flat_tree"), el(7.2, 0, 7.2, 8.8, 24, 8.6, wood), el(7.2, 0, 8.6, 8.8, 1.6, 15, wood), el(6, 1.6, 12, 10, 4, 15, "sofa2")], group="floor")
    prop("letter_box", "Letter Box", [el(3.6, 0, 4, 12.4, 2, 12.8, "black"), el(4, 2, 4.4, 12, 20, 12.4, "postred"), el(3.4, 20, 3.8, 12.6, 22, 13, "postred"), el(5.4, 15.4, 4.2, 10.6, 16.6, 4.5, "black"), el(6, 9, 4.2, 10, 13, 4.4, "paper")], group="floor")
    prop("dustbin", "Dustbin", [el(3.4, 0, 3.4, 12.6, 13, 12.6, "bin"), el(2.8, 13, 2.8, 13.2, 14.4, 13.2, "bin"), el(6.4, 14.4, 7.4, 9.6, 15.4, 8.6, "steel")], group="floor")
    for k in range(6):
        for c in ("", "c"):
            prop(f"sky_{k}{c}", "Painted Sky" + (" with a Cloud" if c else "") + f" ({k + 1})", [el(0, 0, 0, 16, 16, 16, "ply", north=f"sky{k}{c}")], group="cloth")
    # ---- the Rigging
    prop("catwalk", "Catwalk", [el(0, 14, 0, 16, 16, 16, "galv", only="up down", up="grate", down="grate"), el(0, 14, 0, 16, 16, .8, "galv"), el(0, 14, 15.2, 16, 16, 16, "galv"), el(0, 14, 7.6, 16, 15.6, 8.4, "galv")], group="hung")
    rail = [el(0, 14.8, 0, 16, 16, 1.2, "hazard"), el(0, 7.4, .3, 16, 8.4, 1, "galv"), el(0, 0, .3, 1, 15, 1.1, "galv"), el(0, 0, .2, 16, 1.8, .7, "galv")]
    prop("catwalk_rail", "Catwalk Rail", rail, group="hung")
    prop("catwalk_corner", "Catwalk Rail (Corner)", rail + [el(14.8, 14.8, 1.2, 16, 16, 16, "hazard"), el(15, 7.4, 1, 15.7, 8.4, 16, "galv"), el(15.3, 0, .7, 15.8, 1.8, 16, "galv")], group="hung")
    prop("catwalk_rod", "Catwalk Hanger", [el(.2, 0, .2, 1, 16, 1, "galv")], solid=False, group="hung")
    # ---- the bottom level
    prop("tile_fallen", "Fallen Ceiling Tile", [el(2, 0, 1, 9, .8, 14, "tilewhite"), el(9.4, 0, 3, 15, .7, 15, "tilewhite"), el(10, 0, .6, 12.6, .6, 2.4, "tilewhite")], solid=False, group="floor")
    prop("tiles_heap", "Heap of Ceiling Tiles", [el(0, 0, 2, 14, .8, 15, "tilewhite"), el(3, .8, 0, 16, 1.6, 11, "tilewhite"), el(1, 1.6, 5, 11, 2.4, 16, "tilewhite"), el(6, 2.4, 3, 15, 3.1, 10, "tilewhite")], solid=False, group="floor")
    prop("cable_hanging", "Hanging Cable", [el(7.6, 3, 7.6, 8.4, 16, 8.4, "black"), el(8.4, 3, 7.6, 11, 3.8, 8.4, "black"), el(4.6, 7, 9.4, 5.2, 16, 10, "k_red"), el(10, 9, 5, 10.5, 16, 5.5, "k_blue")], solid=False, group="ceiling")
    prop("chair_fallen", "Chair on Its Side", [el(2, 1, 3, 3.6, 13, 13, "steel"), el(3.6, 11.4, 3, 14, 13, 4.2, "steel"), el(3.6, 11.4, 11.8, 14, 13, 13, "steel"), el(3.6, 1, 3, 12, 2.2, 4.2, "steel"), el(3.6, 1, 11.8, 12, 2.2, 13, "steel"),
                                                el(2, 0, 3, 13, 1.2, 13, "sp_frame")], group="floor")


def main():
    path = "src/main/resources/data/backrooms/studio_props.json"
    F.S.PROPS.clear()
    F.S.MADE.clear()
    textures()
    props()
    old = json.load(open(path))
    mine = {p["name"] for p in S.PROPS}
    for p in S.PROPS:
        if p["group"] == "wall0x":
            p["group"] = "floor"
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
    print(len(S.MADE), "more objects; most parts", max(len(p["parts"]) for p in S.PROPS))


if __name__ == "__main__":
    main()
