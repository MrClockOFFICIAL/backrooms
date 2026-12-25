#!/usr/bin/env python3
"""The Abandoned Studio redesign (22 Dec), step 5: its objects. Run after make_studio2.py, from the repository root:  python3 tools/make_studio3.py

A prop is a list of boxes in pixels, drawn as if it faces north (its front towards z = 0, the wall behind it at z = 16), as wide and as tall as it likes: boxes are cut at block
edges into parts. The script writes the textures, the models, the blockstates, the items, the names, and data/backrooms/studio_props.json, which the game reads for each
part's place and hitbox (net.lal.backrooms.studio.StudioProps), so model and hitbox cannot drift apart.
"""
import json
import math
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

R = "src/main/resources/assets/backrooms/"
B = R + "textures/block/st/"
os.makedirs(B, exist_ok=True)
rng = np.random.default_rng(3)
MADE, PROPS = {}, []
PRE, DIR = "studio_", "st/"                                                             # (tools/make_pools4.py borrows this script's tools, with its own)


def w(path, obj):
    with open(path, "w") as fh:
        json.dump(obj, fh, indent=1)


def T(n):
    return "backrooms:block/" + (n if n.startswith(PRE) else DIR + n)


# ------------------------------------------------------------------------------------------------ textures
def save(a, n):
    if isinstance(a, Image.Image):
        a = np.asarray(a.convert("RGBA"), float)
    a = np.clip(a, 0, 255).round().astype(np.uint8)
    im = Image.fromarray(a, "RGBA" if a.shape[2] == 4 else "RGB")
    if im.mode == "RGBA" and im.getextrema()[3][0] == 255:
        im = im.convert("RGB")
    im.save(B + n + ".png", optimize=True)


def flat(c, n=32, g=6):
    return np.zeros((n, n, 3)) + np.array(c, float) + ((rng.random((n, n)) - .5) * g)[..., None]


def draw(n, bg, fn, size=None, g=4, ss=4):
    """fn(d, s) draws at 0..1 coordinates scaled by s; supersampled, then a little noise."""
    wd, ht = size or (64, 64)
    im = Image.new("RGBA", (wd * ss, ht * ss), tuple(bg) + ((255,) if len(bg) == 3 else ()))
    fn(ImageDraw.Draw(im), wd * ss, ht * ss)
    im = im.resize((wd, ht), Image.LANCZOS)
    a = np.asarray(im, float).copy()
    a[..., :3] += ((rng.random((ht, wd)) - .5) * g)[..., None]
    if len(bg) == 4 and bg[3] == 0:
        a[..., 3] = np.where(a[..., 3] > 110, 255, 0)
    save(a, n)


def font(s):
    return ImageFont.load_default(size=max(6, int(s)))


def textures():
    for n, c, g in (("black", (24, 24, 25), 7), ("dark", (42, 42, 44), 7), ("tolex", (30, 30, 31), 14), ("steel", (150, 152, 154), 7), ("chrome", (196, 198, 200), 5), ("brass", (150, 112, 52), 8), ("white", (228, 228, 225), 4),
                    ("plastic", (222, 220, 210), 4), ("grey", (128, 129, 130), 6), ("red", (170, 26, 22), 6), ("green", (30, 120, 60), 6), ("wood", (112, 72, 42), 12), ("cardboard", (166, 128, 84), 9), ("sofa", (92, 58, 44), 12), ("sofa2", (76, 47, 36), 12),
                    ("paper", (232, 230, 218), 5), ("water", (170, 200, 214), 5), ("bulb", (255, 238, 196), 3), ("bulb_off", (150, 146, 136), 4), ("case", (34, 36, 42), 9), ("foam", (52, 52, 56), 14), ("cloth1", (70, 76, 92), 12), ("cloth2", (118, 40, 44), 12), ("cloth3", (52, 60, 48), 12)):
        save(flat(c, g=g), n)
    for n, c, g in (("sp_baffle", (31, 31, 33), 9), ("sp_frame", (17, 17, 18), 3), ("sp_roll", (52, 52, 55), 3), ("sp_cone1", (40, 40, 42), 5), ("sp_cone2", (33, 33, 35), 5), ("sp_cone3", (26, 26, 28), 5), ("sp_cap", (66, 66, 70), 4),
                    ("sp_throat", (5, 5, 6), 1), ("sp_corner", (92, 94, 97), 6), ("rubber", (14, 14, 14), 4), ("mx_deck", (50, 53, 58), 4), ("mx_dark", (24, 25, 28), 4), ("mx_slot", (4, 4, 5), 1), ("k_red", (188, 44, 34), 3), ("k_blue", (56, 104, 176), 3),
                    ("k_grey", (204, 204, 198), 3), ("k_green", (70, 150, 84), 3), ("k_white", (240, 240, 234), 2), ("led_g", (70, 230, 96), 2), ("led_r", (240, 54, 36), 2), ("led_off", (40, 52, 42), 2), ("padding", (22, 22, 24), 7)):
        save(flat(c, 16, g), n)
    draw("sp_back", (28, 28, 29), lambda d, W, H: [d.rectangle((W * .3, H * .52, W * .7, H * .74), fill=(10, 10, 10), outline=(120, 120, 122), width=W // 50), [d.ellipse((W * x - W * .05, H * .63 - W * .05, W * x + W * .05, H * .63 + W * .05), fill=(176, 150, 80)) for x in (.42, .58)]], (32, 48))
    draw("vu", (214, 190, 112), lambda d, W, H: [d.rectangle((0, 0, W, H), outline=(20, 20, 20), width=W // 16), d.arc((W * .1, H * .22, W * .9, H * 1.5), 205, 300, fill=(30, 30, 30), width=W // 24), d.arc((W * .1, H * .22, W * .9, H * 1.5), 300, 335, fill=(190, 30, 20), width=W // 16), d.line((W * .5, H * .95, W * .34, H * .3), fill=(20, 10, 10), width=W // 26)], (32, 24))
    a = flat((168, 170, 172), g=8)
    a[:, ::8] -= 10
    save(a, "metal")

    def grille(d, W, H):
        for k in range(0, W, W // 32):
            d.line((k, 0, k, H), fill=(36, 36, 38), width=W // 90)
        for k in range(0, H, W // 32):
            d.line((0, k, W, k), fill=(14, 14, 15), width=W // 90)
    draw("sp_grille", (24, 24, 25), grille)

    def board(kind):
        def f(d, W, H):
            d.rectangle((0, 0, W, H), outline=(150, 152, 154), width=W // 40)
            blue, black, redc = (42, 58, 130), (50, 50, 54), (170, 40, 36)
            if kind == "list":
                for k, t in enumerate(("1  COUNT IN", "2  same again", "3  slower", "4  slower", "5", "6  same again")):
                    d.text((W * .1, H * (.08 + k * .145)), t, font=font(H * .11), fill=blue if k != 4 else redc)
            elif kind == "numbers":
                for k, t in enumerate(("41 41 41 42", "41 41 41 41", "41 41 40 41")):
                    d.text((W * .12, H * (.16 + k * .24)), t, font=font(H * .16), fill=black)
            elif kind == "word":
                d.text((W * .30, H * .34), "QUIET", font=font(H * .26), fill=blue)
                d.ellipse((W * .2, H * .24, W * .82, H * .74), outline=redc, width=W // 60)
            else:
                for k in range(5):
                    d.line((W * (.15 + .1 * k), H * .3, W * (.4 + .1 * k), H * (.5 + .04 * k)), fill=(214, 216, 220), width=W // 24)
        return f
    for k in ("blank", "list", "numbers", "word"):
        draw("board_" + k, (238, 239, 238), board(k), (96, 64), g=2)

    # ---- things on walls
    def outlet(n, holes, plug=False):
        def f(d, W, H):
            d.rounded_rectangle((W * .02, H * .02, W * .98, H * .98), W * .08, fill=(236, 234, 226), outline=(176, 174, 166), width=W // 40)
            for k in range(holes):
                cy = H * ((k + .5) / holes)
                d.rounded_rectangle((W * .2, cy - H * .36 / holes, W * .8, cy + H * .36 / holes), W * .1, fill=(222, 220, 212), outline=(190, 188, 180), width=W // 60)
                for x in (.38, .62):
                    d.rectangle((W * x - W * .03, cy - H * .16 / holes, W * x + W * .03, cy + H * .06 / holes), fill=(30, 30, 30))
                d.ellipse((W * .46, cy + H * .12 / holes, W * .54, cy + H * .12 / holes + W * .08), fill=(30, 30, 30))
        draw(n, (236, 234, 226), f, (32, 32 * max(1, holes)) if holes < 3 else (32, 64))
    outlet("outlet1", 1)
    outlet("outlet2", 2)
    for n, k, up in (("switch_on", 1, True), ("switch_off", 1, False)):
        def f(d, W, H, up=up):
            d.rounded_rectangle((W * .02, H * .02, W * .98, H * .98), W * .1, fill=(238, 236, 228), outline=(176, 174, 166), width=W // 36)
            d.rectangle((W * .32, H * .28, W * .68, H * .72), fill=(204, 202, 194))
            d.rectangle((W * .36, H * (.30 if up else .5), W * .64, H * (.5 if up else .70)), fill=(250, 249, 244))
            for y in (.12, .88):
                d.ellipse((W * .46, H * y - W * .04, W * .54, H * y + W * .04), fill=(160, 158, 150))
        draw(n, (238, 236, 228), f, (32, 48))
    draw("thermostat", (232, 230, 220), lambda d, W, H: [d.rectangle((W * .12, H * .16, W * .88, H * .52), fill=(150, 164, 140)), d.text((W * .2, H * .14), "62", font=font(H * .34), fill=(30, 40, 30)),
                                                          d.ellipse((W * .2, H * .64, W * .4, H * .84), fill=(190, 188, 178)), d.ellipse((W * .6, H * .64, W * .8, H * .84), fill=(190, 188, 178))], (48, 32))
    draw("jack", (236, 234, 226), lambda d, W, H: [d.rectangle((W * .3, H * .36, W * .7, H * .64), fill=(30, 30, 30)), d.rectangle((W * .42, H * .64, W * .58, H * .72), fill=(30, 30, 30))], (32, 32))

    def xlr(d, W, H):
        for k in range(4):
            x, y = W * (.27 + .46 * (k % 2)), H * (.27 + .46 * (k // 2))
            d.ellipse((x - W * .18, y - W * .18, x + W * .18, y + W * .18), fill=(26, 26, 28), outline=(200, 200, 202), width=W // 50)
            for t in range(3):
                an = t * 2.094 - .5
                d.ellipse((x + math.cos(an) * W * .08 - W * .025, y + math.sin(an) * W * .08 - W * .025, x + math.cos(an) * W * .08 + W * .025, y + math.sin(an) * W * .08 + W * .025), fill=(190, 170, 110))
    draw("xlr", (168, 170, 172), xlr, (48, 48))
    draw("alarm", (178, 24, 20), lambda d, W, H: [d.text((W * .2, H * .06), "FIRE", font=font(H * .2), fill=(250, 250, 250)), d.rectangle((W * .16, H * .42, W * .84, H * .70), fill=(240, 240, 236)), d.text((W * .2, H * .44), "PULL", font=font(H * .18), fill=(178, 24, 20)),
                                                  d.rectangle((W * .16, H * .78, W * .84, H * .86), fill=(120, 14, 12))], (32, 40))
    draw("intercom", (206, 204, 196), lambda d, W, H: [[d.line((W * .15, H * (.1 + .05 * k), W * .85, H * (.1 + .05 * k)), fill=(80, 80, 78), width=W // 40) for k in range(8)], d.ellipse((W * .2, H * .6, W * .44, H * .6 + W * .24), fill=(60, 60, 60)),
                                                       d.ellipse((W * .56, H * .6, W * .8, H * .6 + W * .24), fill=(150, 30, 26))], (32, 48))
    for lit in (0, 1):
        draw("onair" + ("_lit" if lit else ""), (232, 34, 22) if lit else (74, 22, 20), lambda d, W, H: [d.rectangle((0, 0, W, H), outline=(30, 30, 30), width=W // 24), d.text((W * .12, H * .16), "ON AIR", font=font(H * .56), fill=(255, 236, 220) if lit else (120, 84, 80))], (64, 24))

    def sun(d, W, H, bg=(38, 74, 142)):
        d.rectangle((0, 0, W, H), fill=(224, 218, 200))
        d.rectangle((W * .05, H * .05, W * .95, H * .95), fill=bg)
        c, m = W / 2, H / 2
        for k in range(24):
            an = k * math.pi / 12
            L = W * (.42 if k % 2 == 0 else .33)
            wob = .10 if k % 2 == 0 else .07
            d.polygon([(c + math.cos(an - wob) * W * .2, m + math.sin(an - wob) * W * .2), (c + math.cos(an) * L, m + math.sin(an) * L), (c + math.cos(an + wob) * W * .2, m + math.sin(an + wob) * W * .2)], fill=(236, 176, 40) if k % 2 == 0 else (214, 128, 34))
        d.ellipse((c - W * .22, m - W * .22, c + W * .22, m + W * .22), fill=(246, 200, 66), outline=(150, 96, 26), width=W // 70)
        d.ellipse((c - W * .17, m - W * .17, c + W * .17, m + W * .17), outline=(70, 110, 170), width=W // 60)
        for s in (-1, 1):
            d.ellipse((c + s * W * .075 - W * .034, m - W * .075, c + s * W * .075 + W * .034, m - W * .02), fill=(250, 248, 236), outline=(80, 50, 20), width=W // 110)
            d.ellipse((c + s * W * .075 - W * .014, m - W * .062, c + s * W * .075 + W * .014, m - W * .030), fill=(30, 40, 80))
            d.ellipse((c + s * W * .115 - W * .025, m + W * .02, c + s * W * .115 + W * .025, m + W * .055), fill=(228, 134, 60))
        d.polygon((c, m - W * .02, c - W * .02, m + W * .035, c + W * .02, m + W * .035), fill=(206, 146, 40))
        d.arc((c - W * .10, m - W * .05, c + W * .10, m + W * .125), 20, 160, fill=(130, 50, 24), width=W // 40)
    draw("sun", (224, 218, 200), sun, (96, 96), g=5)

    def placard(d, W, H):
        sun(d, W, H, (92, 60, 34))
        d.rectangle((0, 0, W, H), outline=(150, 112, 52), width=W // 18)
    draw("placard", (92, 60, 34), placard, (64, 64), g=8)

    def gig(d, W, H):
        d.rectangle((W * .06, H * .05, W * .94, H * .95), fill=(206, 96, 52))
        d.text((W * .12, H * .08), "TONIGHT", font=font(W * .20), fill=(30, 24, 22))
        d.ellipse((W * .24, H * .28, W * .76, H * .28 + W * .52), fill=(30, 24, 22))
        d.ellipse((W * .42, H * .28 + W * .18, W * .58, H * .28 + W * .34), fill=(206, 96, 52))
        d.text((W * .12, H * .70), "ONE NIGHT", font=font(W * .14), fill=(238, 226, 200))
        d.text((W * .12, H * .81), "doors 41:00", font=font(W * .12), fill=(238, 226, 200))
    draw("gig", (222, 214, 196), gig, (64, 88), g=8)

    def motiv(d, W, H):
        d.rectangle((W * .10, H * .10, W * .90, H * .62), fill=(120, 142, 156))
        d.polygon((W * .10, H * .62, W * .40, H * .26, W * .58, H * .46, W * .70, H * .36, W * .90, H * .62), fill=(78, 92, 98))
        d.text((W * .14, H * .68), "PATIENCE", font=font(W * .15), fill=(214, 212, 200))
        d.text((W * .16, H * .82), "it will be your turn", font=font(W * .07), fill=(170, 168, 158))
    draw("motiv", (26, 26, 28), motiv, (64, 80), g=6)
    draw("blankframe", (216, 214, 204), lambda d, W, H: d.rectangle((W * .1, H * .1, W * .9, H * .9), fill=(228, 226, 218), outline=(200, 198, 188), width=W // 60), (48, 64))
    for n, c in (("gold", (206, 160, 52)), ("platinum", (190, 194, 200))):
        def f(d, W, H, c=c):
            d.rectangle((W * .05, H * .05, W * .95, H * .95), fill=(24, 24, 28))
            for k in range(10):
                q = W * (.38 - k * .026)
                e = 1 - .07 * (k % 2)
                d.ellipse((W * .5 - q, H * .42 - q, W * .5 + q, H * .42 + q), fill=tuple(int(v * e) for v in c))
            d.ellipse((W * .40, H * .42 - W * .1, W * .60, H * .42 + W * .1), fill=(170, 60, 50))
            d.ellipse((W * .48, H * .42 - W * .02, W * .52, H * .42 + W * .02), fill=(20, 20, 20))
            d.rectangle((W * .3, H * .87, W * .7, H * .93), fill=c)
        draw("record_" + n, (30, 30, 34), f, (64, 64))

    def cork(d, W, H):
        d.rectangle((0, 0, W, H), outline=(110, 76, 44), width=W // 40)
        q = np.random.default_rng(5)
        for k, c in enumerate(((236, 232, 214), (214, 222, 150), (232, 200, 190), (240, 240, 236), (180, 206, 222), (236, 232, 214))):
            x, y = W * (.05 + .155 * k), H * (.10 + .32 * q.random())
            d.rectangle((x, y, x + W * .14, y + H * .44), fill=c)
            for t in range(6):
                d.line((x + W * .015, y + H * (.10 + .05 * t), x + W * (.04 + .08 * q.random()), y + H * (.10 + .05 * t)), fill=(90, 90, 90), width=W // 160)
            d.ellipse((x + W * .06, y + H * .02, x + W * .08, y + H * .02 + W * .02), fill=(190, 30, 30))
    draw("cork", (176, 130, 82), cork, (128, 64), g=14)
    for k, t in enumerate(("12", "12A", "21", "120")):
        draw(f"plate{k + 1}", (48, 50, 54), lambda d, W, H, t=t: d.text((W * (.5 - .13 * len(t)), H * .14), t, font=font(H * .66), fill=(232, 232, 228)), (48, 24))
    draw("exitsign", (18, 104, 54), lambda d, W, H: d.text((W * .14, H * .06), "EXIT", font=font(H * .78), fill=(214, 246, 222)), (64, 32))
    draw("breaker", (134, 138, 140), lambda d, W, H: [d.rectangle((W * .06, H * .04, W * .94, H * .96), outline=(92, 96, 98), width=W // 40), d.rectangle((W * .8, H * .44, W * .87, H * .56), fill=(40, 40, 40)), d.polygon((W * .5, H * .16, W * .38, H * .34, W * .62, H * .34), fill=(220, 180, 40))], (48, 64))

    def clock(d, W, H):
        d.ellipse((W * .03, H * .03, W * .97, H * .97), fill=(238, 238, 232), outline=(40, 40, 42), width=W // 14)
        for k in range(12):
            an = k * math.pi / 6
            d.line((W * (.5 + .36 * math.cos(an)), H * (.5 + .36 * math.sin(an)), W * (.5 + .41 * math.cos(an)), H * (.5 + .41 * math.sin(an))), fill=(30, 30, 30), width=W // 40)
        d.line((W * .5, H * .5, W * .36, H * .34), fill=(20, 20, 20), width=W // 24)
        d.line((W * .5, H * .5, W * .52, H * .16), fill=(20, 20, 20), width=W // 34)
    draw("clock", (0, 0, 0, 0), clock, (48, 48), g=2)
    draw("tv", (12, 13, 15), lambda d, W, H: d.polygon((W * .1, H * .9, W * .4, H * .1, W * .52, H * .1, W * .22, H * .9), fill=(24, 26, 29)), (96, 56), g=3)
    a = flat((50, 50, 54), 64, 8)
    for y in range(64):
        a[y] += 16 * math.sin(y / 64 * 2 * math.pi * 8) if y % 1 == 0 else 0
    save(a, "foam_front")
    draw("glassmirror", (150, 156, 158), lambda d, W, H: [d.rectangle((0, H * .6, W, H), fill=(128, 126, 118)), d.polygon((W * .15, H, W * .55, 0, W * .7, 0, W * .3, H), fill=(172, 178, 180))], (64, 64), g=3)

    def casef(d, W, H):
        d.rectangle((0, 0, W, H), outline=(172, 174, 176), width=W // 14)
        d.line((0, H * .38, W, H * .38), fill=(172, 174, 176), width=W // 26)
        for x in (.28, .72):
            d.rectangle((W * x - W * .07, H * .30, W * x + W * .07, H * .46), fill=(140, 142, 144))
        for x in (0, W):
            for y in (0, H):
                d.ellipse((x - W * .13, y - W * .13, x + W * .13, y + W * .13), fill=(196, 198, 200))
    draw("case_front", (32, 34, 40), casef)
    draw("box_front", (166, 128, 84), lambda d, W, H: [d.rectangle((W * .44, 0, W * .56, H), fill=(190, 160, 110)), d.text((W * .1, H * .6), "TAPES", font=font(H * .16), fill=(60, 40, 26))], g=9)
    draw("tape_top", (36, 36, 38), lambda d, W, H: [d.rectangle((W * .08, H * .1, W * .92, H * .62), fill=(232, 226, 204)), d.rectangle((W * .22, H * .28, W * .78, H * .52), fill=(30, 30, 30)), [d.ellipse((W * x - W * .06, H * .4 - W * .06, W * x + W * .06, H * .4 + W * .06), fill=(236, 236, 230)) for x in (.33, .67)]], (32, 20))
    draw("sheet", (234, 232, 222), lambda d, W, H: [d.line((W * .14, H * (.12 + .08 * k), W * (.6 + .25 * ((k * 3) % 4) / 4), H * (.12 + .08 * k)), fill=(120, 120, 126), width=W // 40) for k in range(9)], (32, 44))
    draw("label", (60, 90, 150), lambda d, W, H: d.rectangle((0, H * .3, W, H * .7), fill=(236, 236, 236)), (16, 16))
    draw("meshgate", (0, 0, 0, 0), lambda d, W, H: [[d.line((k * W / 8, 0, k * W / 8, H), fill=(120, 122, 124, 255), width=W // 50) for k in range(9)], [d.line((0, k * H / 16, W, k * H / 16), fill=(120, 122, 124, 255), width=W // 50) for k in range(17)]], (64, 128))
    draw("mesh", (0, 0, 0, 0), lambda d, W, H: [[d.line((k * W / 8, 0, k * W / 8, H), fill=(120, 122, 124, 255), width=W // 40) for k in range(9)], [d.line((0, k * H / 8, W, k * H / 8), fill=(120, 122, 124, 255), width=W // 40) for k in range(9)]], (64, 64))


# ------------------------------------------------------------------------------------------------ boxes and parts
def el(x1, y1, z1, x2, y2, z2, m, **face):
    """A box; face textures (north=..., all others m) cover the whole face. rot=(axis, angle, origin) turns it; glow=n lights it."""
    e = dict(a=[x1, y1, z1], b=[x2, y2, z2], m=m, rot=face.pop("rot", None), glow=face.pop("glow", 0), only=face.pop("only", None))
    e["face"] = face
    return e


def move(els, dx=0, dy=0, dz=0):
    out = []
    for e in els:
        f = dict(e, a=[e["a"][0] + dx, e["a"][1] + dy, e["a"][2] + dz], b=[e["b"][0] + dx, e["b"][1] + dy, e["b"][2] + dz])
        if e["rot"]:
            ax, an, o = e["rot"]
            f["rot"] = (ax, an, [o[0] + dx, o[1] + dy, o[2] + dz])
        out.append(f)
    return out


def uvs(e, f, a, b):
    A, Z = e["a"], e["b"]
    W, H, D = (max(1e-6, Z[i] - A[i]) for i in range(3))
    if f in ("north", "south"):
        u = ((Z[0] - b[0]) / W, (Z[0] - a[0]) / W) if f == "north" else ((a[0] - A[0]) / W, (b[0] - A[0]) / W)
        v = ((Z[1] - b[1]) / H, (Z[1] - a[1]) / H)
    elif f in ("west", "east"):
        u = ((a[2] - A[2]) / D, (b[2] - A[2]) / D) if f == "west" else ((Z[2] - b[2]) / D, (Z[2] - a[2]) / D)
        v = ((Z[1] - b[1]) / H, (Z[1] - a[1]) / H)
    else:
        u = ((a[0] - A[0]) / W, (b[0] - A[0]) / W)
        v = ((a[2] - A[2]) / D, (b[2] - A[2]) / D)
        if e.get("spin"):
            u, v = u, v
    return [round(16 * q, 4) for q in (u[0], v[0], u[1], v[1])]


FACES = ("north", "south", "east", "west", "up", "down")


def piece(e, c, tex, scale=1.0, shift=(0, 0, 0)):
    """The part of a box in cell c (None: all of it, scaled for an item), as a model element."""
    if c is None:
        a, b = e["a"], e["b"]
        fa = [a[i] * scale + shift[i] for i in range(3)]
        fb = [b[i] * scale + shift[i] for i in range(3)]
    elif e["rot"]:
        a, b = e["a"], e["b"]
        fa, fb = ([p[i] - 16 * c[i] for i in range(3)] for p in (a, b))
    else:
        a = [max(e["a"][i], 16 * c[i]) for i in range(3)]
        b = [min(e["b"][i], 16 * c[i] + 16) for i in range(3)]
        fa, fb = ([p[i] - 16 * c[i] for i in range(3)] for p in (a, b))
    o = {"from": [round(v, 4) for v in fa], "to": [round(v, 4) for v in fb], "faces": {}}
    for f in FACES:
        if e["only"] and f not in e["only"].split():
            continue
        t = e["face"].get(f)
        name = t or e["m"]
        key = "t" + str(list(tex).index(name)) if name in tex else None
        if key is None:
            tex[name] = 1
            key = "t" + str(list(tex).index(name))
        if t:
            uv = uvs(e, f, a, b)
        else:                                                                          # plain stuff: as big as the face, from a corner of the texture
            i, j = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}[f]
            uv = [0, 0, round(min(16, max(.5, b[i] - a[i])), 3), round(min(16, max(.5, b[j] - a[j])), 3)]
        o["faces"][f] = {"texture": "#" + key, "uv": uv}
    if e["rot"]:
        ax, an, org = e["rot"]
        org = [org[i] * scale + shift[i] for i in range(3)] if c is None else [org[i] - 16 * c[i] for i in range(3)]
        o["rotation"] = dict({"x": an[0], "y": an[1], "z": an[2]} if ax == "xyz" else {"axis": ax, "angle": an}, origin=[round(v, 4) for v in org])
    if e["glow"]:
        o["light_emission"] = e["glow"]
        o["shade_direction_override"] = "up"
    return o


def write_model(name, els):
    pass



# ------------------------------------------------------------------------------------------------ round things out of boxes
def euler(x, first, an):
    """The game turns about x, then y, then z. The angles that come to the same as a turn about {first} and then about x."""
    c, s, C, S_ = math.cos(math.radians(an)), math.sin(math.radians(an)), math.cos(math.radians(x)), math.sin(math.radians(x))
    A = np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]] if first == "z" else [[c, 0, s], [0, 1, 0], [-s, 0, c]])
    M = np.array([[1, 0, 0], [0, C, -S_], [0, S_, C]]) @ A
    return tuple(round(math.degrees(v), 4) for v in (math.atan2(M[2, 1], M[2, 2]), -math.asin(max(-1, min(1, M[2, 0]))), math.atan2(M[1, 0], M[0, 0])))


def tilt(els, deg, o):
    """Everything tipped about x round a point: the only way to tip something that is already turned about z."""
    out = []
    for e in els:
        f = dict(e)
        if e["rot"]:
            ax, an, c = e["rot"]
            assert ax == "z", ax
            # turned round its own centre c, then the lot round o: the same as turned both ways round c, moved to where c lands
            t = math.radians(deg)
            y, z = c[1] - o[1], c[2] - o[2]
            d = [0, y * math.cos(t) - z * math.sin(t) - y, y * math.sin(t) + z * math.cos(t) - z]
            f["a"], f["b"] = [e["a"][i] + d[i] for i in range(3)], [e["b"][i] + d[i] for i in range(3)]
            f["rot"] = ("xyz", euler(deg, "z", an), [c[i] + d[i] for i in range(3)])
        else:
            f["rot"] = ("x", deg, list(o))
        out.append(f)
    return out


def tiltx(els, deg, o):
    """The same for plain boxes and ones turned about y (a knob): the turn stays, the point moves."""
    out, t = [], math.radians(deg)
    for e in els:
        f = dict(e)
        if e["rot"]:
            _, an, c = e["rot"]
            y, z = c[1] - o[1], c[2] - o[2]
            d = [0, y * math.cos(t) - z * math.sin(t) - y, y * math.sin(t) + z * math.cos(t) - z]
            f["a"], f["b"] = [e["a"][i] + d[i] for i in range(3)], [e["b"][i] + d[i] for i in range(3)]
            f["rot"] = ("xyz", euler(deg, "y", an), [c[i] + d[i] for i in range(3)])
        else:
            f["rot"] = ("x", deg, list(o))
        out.append(f)
    return out


def ring(cx, cy, r1, r2, z1, z2, m, n=8, only="north south up down", **k):
    """A ring (or, from r1 = 0, a disc) of n bars facing north: from radius r1 to r2, from depth z1 back to z2."""
    out, L = [], r2 * math.tan(math.pi / n)
    if r1 == 0:
        for i in range(n // 2):
            out.append(el(cx - r2, cy - L, z1 - i * .008, cx + r2, cy + L, z2, m, only="north west east", rot=("z", i * 360 / n, [cx, cy, z1]), **k))
    else:
        for i in range(n):
            out.append(el(cx - L, cy + r1, z1 - (i % 2) * .008, cx + L, cy + r2, z2, m, only=only, rot=("z", i * 360 / n, [cx, cy, z1]), **k))
    for e in out:
        e["ring"] = True
    return out


def driver(cx, cy, r, z, back, cap="sp_cap"):
    """A loudspeaker in the baffle at depth z: a bolted frame, a rubber roll standing out, the cone stepping down into the box and the cap in the middle of it."""
    e = ring(cx, cy, r * .90, r, z - .45, z + .3, "sp_frame")
    e += ring(cx, cy, r * .78, r * .91, z - .25, z + .5, "sp_roll")
    e += ring(cx, cy, r * .62, r * .79, z + .35, z + back * .5, "sp_cone1", only="north down")
    e += ring(cx, cy, r * .46, r * .63, z + back * .32, z + back * .75, "sp_cone2", only="north down")
    e += ring(cx, cy, r * .30, r * .47, z + back * .58, z + back * .95, "sp_cone3", only="north down")
    e += ring(cx, cy, 0, r * .32, z + back * .48, z + back, cap)
    for i in range(8 if r > 3 else 4):
        an = math.radians((i + .5) * (45 if r > 3 else 90))
        x, y, q = cx + math.cos(an) * r * .95, cy + math.sin(an) * r * .95, .14 + r * .02
        e.append(el(x - q, y - q, z - .62, x + q, y + q, z - .4, "chrome", only="north up down east west"))
    return e


def baffle(x1, y1, x2, y2, z, holes, m="sp_baffle"):
    """The front board, with a hole for each driver (cx, cy, r) or horn mouth (x1, y1, x2, y2): rows of board between and beside them. Holes must not share a height unless side by side."""
    ys = sorted({y1, y2} | {v for h in holes for v in ((h[1] - h[2], h[1] + h[2]) if len(h) == 3 else (h[1], h[3]))})
    out = []
    for lo, hi in zip(ys, ys[1:]):
        if hi - lo < 1e-6:
            continue
        cut = sorted((h[0] - h[2], h[0] + h[2]) if len(h) == 3 else (h[0], h[2]) for h in holes if (h[1] - h[2] if len(h) == 3 else h[1]) < hi - 1e-6 and (h[1] + h[2] if len(h) == 3 else h[3]) > lo + 1e-6)
        x = x1
        for a, b in cut:
            if a - x > 1e-6:
                out.append(el(x, lo, z, a, hi, z + .5, m))
            x = b
        if x2 - x > 1e-6:
            out.append(el(x, lo, z, x2, hi, z + .5, m))
    for h in holes:                                                                      # the corners round a round hole: four slanted pieces
        if len(h) == 3:
            cx, cy, r = h
            L = r * math.tan(math.pi / 8)
            for i in range(4):
                e = el(cx - L, cy + r, z + .03, cx + L, cy + r * 1.41, z + .4, m, only="north down", rot=("z", 45 + 90 * i, [cx, cy, z]))
                e["ring"] = True
                out.append(e)
    return out


def horn(x1, y1, x2, y2, z, deep):
    """A flared horn: four steps in to a dark throat, with a fin down the middle."""
    e, n = [], 4
    w_, h_ = x2 - x1, y2 - y1
    for i in range(n):
        f0, f1 = i / n * .84, (i + 1) / n * .84
        a, b, c, d = x1 + w_ / 2 * f0, y1 + h_ / 2 * f0 * .8, x1 + w_ / 2 * f1, y1 + h_ / 2 * f1 * .8
        zz = z + deep * (i / n) ** .8
        m = "sp_frame" if i == 0 else f"sp_cone{min(3, i)}"
        A, D = x2 - (a - x1), y2 - (b - y1)
        C, G = x2 - (c - x1), y2 - (d - y1)
        e += [el(a, b, zz, A, d, z + deep, m), el(a, G, zz, A, D, z + deep, m), el(a, d, zz, c, G, z + deep, m), el(C, d, zz, A, G, z + deep, m)]
    e.append(el(x1 + w_ * .4, y1 + h_ * .3, z + deep - .2, x2 - w_ * .4, y2 - h_ * .3, z + deep, "sp_throat"))
    e.append(el((x1 + x2) / 2 - .15, y1 + h_ * .16, z + .5, (x1 + x2) / 2 + .15, y2 - h_ * .16, z + deep, "sp_frame"))
    return e


def port(cx, cy, r, z):
    return ring(cx, cy, r * .74, r, z - .25, z + 1.6, "sp_frame") + ring(cx, cy, 0, r * .76, z + 1.5, z + 1.7, "sp_throat")


def box(x1, y1, z1, x2, y2, z2, t=.7, handles=True, feet=False, back=True):
    """The cabinet: five boards open at the front, metal corners, and a handle let into each side."""
    e = [el(x1, y1, z1, x1 + t, y2, z2, "tolex"), el(x2 - t, y1, z1, x2, y2, z2, "tolex"), el(x1 + t, y1, z1, x2 - t, y1 + t, z2, "tolex"), el(x1 + t, y2 - t, z1, x2 - t, y2, z2, "tolex"),
         el(x1 + t, y1 + t, z2 - t, x2 - t, y2 - t, z2, "tolex", south="sp_back")]
    for x in (x1, x2):
        for y in (y1, y2):
            for z in (z1, z2):
                a, b = (x - .15, x + 1.1) if x == x1 else (x - 1.1, x + .15)
                c, d = (y - .15, y + 1.1) if y == y1 else (y - 1.1, y + .15)
                f, g = (z - .15, z + 1.1) if z == z1 else (z - 1.1, z + .15)
                e.append(el(max(0, a), max(0, c), max(0, f), a + 1.25 if a >= 0 else b, d, g, "sp_corner"))
    if handles:
        my, mz = (y1 + y2) / 2 + (y2 - y1) * .12, (z1 + z2) / 2
        for x, s in ((x1, -1), (x2, 1)):
            e += [el(min(x, x + s * .12), my - 1.3, mz - 2.4, max(x, x + s * .12), my + 1.3, mz + 2.4, "sp_frame"), el(min(x, x + s * .55), my + .3, mz - 1.8, max(x, x + s * .55), my + .9, mz + 1.8, "chrome")]
    if feet:
        e += [el(x, y1 - .8, z, x + 1.6, y1, z + 1.6, "rubber") for x in (x1 + .6, x2 - 2.2) for z in (z1 + .8, z2 - 2.4)]
    return e


def cabinet(kind, y, feet=False, x1=2, x2=14, z1=2.6, z2=13.4):
    """The Studio's loudspeaker boxes. big: 21 high, a horn over a 15-inch driver and two ports; mid: 13 high, a driver over a slot horn; bass: 14 high, one big driver."""
    cx, z = (x1 + x2) / 2, z1 + .9
    if kind == "big":
        h = 21
        hs = [(cx, y + 7.2, 4.9), (cx - 4, y + 14.6, cx + 4, y + 19.4)]
        e = driver(cx, y + 7.2, 4.9, z, 5) + horn(cx - 4, y + 14.6, cx + 4, y + 19.4, z - .2, 4.5)
        hs += [(cx - 3.9, y + 13.2, .8), (cx + 3.9, y + 13.2, .8)]
        e += port(cx - 3.9, y + 13.2, .8, z) + port(cx + 3.9, y + 13.2, .8, z)
    elif kind == "mid":
        h = 13
        hs = [(cx, y + 7.8, 4.1), (cx - 3.6, y + 1.2, cx + 3.6, y + 3.4)]
        e = driver(cx, y + 7.8, 4.1, z, 4) + horn(cx - 3.6, y + 1.2, cx + 3.6, y + 3.4, z - .2, 3)
    else:
        h = 14
        hs = [(cx, y + 7, 5)]
        e = driver(cx, y + 7, 5, z, 5)
    e += baffle(x1 + .7, y + .7, x2 - .7, y + h - .7, z, hs)
    e += box(x1, y, z1, x2, y + h, z2, feet=feet)
    e.append(el(cx + 2.4 if kind == "bass" else cx - 1.2, y + h - 1.35, z - .12, cx + 4.6 if kind == "bass" else cx + 1.2, y + h - .85, z, "brass"))
    return e


TURN = (("north", 0), ("east", 90), ("south", 180), ("west", 270))


def prop(name, title, els, solid=True, light=0, group="", sit=None, window=None):
    """window: only the cells from (x0, y0, z0) up to, not including, (x1, y1, z1), as an object of their own: a piece of something too big for one."""
    name = PRE + name
    cells = set()
    for e in els:
        if e["rot"]:
            m = [(e["a"][i] + e["b"][i]) / 2 for i in range(3)] if e["rot"][0] != "xyz" and not e.get("ring") else e["rot"][2]
            e["cell"] = tuple(max(0, int(v // 16)) for v in m)
            cells.add(e["cell"])
            continue
        lo = [int((e["a"][i] + 1e-6) // 16) for i in range(3)]
        hi = [int((e["b"][i] - 1e-6) // 16) for i in range(3)]
        for x in range(lo[0], hi[0] + 1):
            for y in range(lo[1], hi[1] + 1):
                for z in range(lo[2], hi[2] + 1):
                    cells.add((x, y, z))
    cells = sorted((c for c in cells if window is None or all(window[i] <= c[i] < window[i + 3] for i in range(3))), key=lambda c: (c[1], c[0], c[2]))
    org = window[:3] if window else (0, 0, 0)
    assert tuple(org) == cells[0] and all(min(c) >= 0 for c in cells) and len(cells) <= 12, (name, cells)
    parts, variants = [], {}
    for k, c in enumerate(cells):
        tex, out, box = {}, [], None
        for e in els:
            if e["rot"]:
                if e["cell"] != c:
                    continue
                lo, hi = [e["a"][i] - 16 * c[i] for i in range(3)], [e["b"][i] - 16 * c[i] for i in range(3)]
                if e["rot"][1] and not e["face"].get("hit", True):
                    lo = None
                out.append(piece(e, c, tex))
            else:
                lo = [max(e["a"][i], 16 * c[i]) - 16 * c[i] for i in range(3)]
                hi = [min(e["b"][i], 16 * c[i] + 16) - 16 * c[i] for i in range(3)]
                if any(hi[i] - lo[i] <= 1e-6 for i in range(3)) and not all(hi[i] - lo[i] >= 0 for i in range(3)):
                    continue
                if any(hi[i] < lo[i] - 1e-6 for i in range(3)) or sum(hi[i] - lo[i] <= 1e-6 for i in range(3)) > 1:
                    continue
                if any(hi[i] - lo[i] <= 1e-6 for i in range(3)) and any(e["b"][i] - e["a"][i] > 1e-6 and hi[i] - lo[i] <= 1e-6 for i in range(3)):
                    continue
                out.append(piece(e, c, tex))
            if lo is not None:
                lo, hi = [min(16, max(0, v)) for v in lo], [min(16, max(0, v)) for v in hi]
                box = [lo, hi] if box is None else [[min(p, q) for p, q in zip(box[0], lo)], [max(p, q) for p, q in zip(box[1], hi)]]
        mn = f"{name}_{k}" if len(cells) > 1 else name
        w(R + f"models/block/{mn}.json", {"parent": "minecraft:block/block", "textures": dict({"t" + str(i): T(t) for i, t in enumerate(tex)}, particle=T(next(iter(tex)))), "elements": out})
        for i in range(3):                                                             # nothing thinner than a pixel to point at
            if box[1][i] - box[0][i] < 1:
                m = min(15.5, max(.5, (box[0][i] + box[1][i]) / 2))
                box[0][i], box[1][i] = m - .5, m + .5
        parts.append([c[i] - org[i] for i in range(3)] + [round(v, 3) for v in box[0] + box[1]])
        for f, y in TURN:
            key = f"facing={f}" + (f",part={k}" if len(cells) > 1 else "")
            variants[key] = dict({"model": T(mn)}, **({"y": y} if y else {}))
    if len(cells) > 1:
        for k in range(len(cells), 12):                                                # states that no object has
            for f, _ in TURN:
                variants[f"facing={f},part={k}"] = {"model": T(f"{name}_0")}
    w(R + f"blockstates/{name}.json", {"variants": variants})
    # the item: the whole thing, made to fit one block
    lo = [min(e["a"][i] for e in els) for i in range(3)]
    hi = [max(e["b"][i] for e in els) for i in range(3)]
    s = min(1.0, 16 / max(hi[i] - lo[i] for i in range(3)))
    shift = [8 - s * (lo[i] + hi[i]) / 2 for i in range(3)]
    tex = {}
    out = [piece(e, None, tex, s, shift) for e in els]
    w(R + f"models/block/{name}_item.json", {"parent": "minecraft:block/block", "textures": dict({"t" + str(i): T(t) for i, t in enumerate(tex)}, particle=T(next(iter(tex)))), "elements": out})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": T(name + "_item")}})
    MADE[name] = title
    PROPS.append({"name": name, "group": group, "solid": solid, "light": light, "parts": parts})


def framed(x1, y1, x2, y2, pic, frame="black", z=15):
    """A picture in a frame on the wall."""
    return [el(x1, y1, z, x2, y2, 16, frame), el(x1 + .8, y1 + .8, z - .15, x2 - .8, y2 - .8, z, frame, north=pic)]


def props():
    # ---- speakers [23 Dec, the author: "full 3d models for the speakers and mixers"]: no painted fronts, everything is a shape
    leg = lambda y: [el(7.55, y - .4, 7.6, 8.45, y + .4, 14.6, "sp_frame", rot=("xyz", (38, a, 0), [8, y, 8])) for a in (0, 120, 240)]
    stand = lambda y0, y1: [el(7.35, y0, 7.35, 8.65, y1, 8.65, "brass"), el(6.9, y0 + (y1 - y0) * .45, 6.9, 9.1, y0 + (y1 - y0) * .45 + 1.2, 9.1, "sp_frame"), el(9.1, y0 + (y1 - y0) * .45 + .3, 7.6, 10, y0 + (y1 - y0) * .45 + .9, 8.4, "chrome"), el(6, y1 - .5, 6, 10, y1, 10, "sp_frame")]
    prop("speaker_pole", "Speaker on a Pole", cabinet("big", .8, True) + stand(21.8, 28) + cabinet("mid", 28), group="speaker")
    prop("speaker_stack", "Stacked Speakers", cabinet("big", .8, True) + cabinet("mid", 21.8), group="speaker")
    prop("speaker_low", "Low Speaker", cabinet("bass", .8, True), group="speaker")
    prop("speaker_stand", "Speaker on a Tripod", [el(7.4, 2.5, 7.4, 8.6, 23, 8.6, "sp_frame"), el(6.8, 5.4, 6.8, 9.2, 7, 9.2, "sp_frame"), el(6.8, 15, 6.8, 9.2, 16.4, 9.2, "sp_frame"), el(9.2, 15.4, 7.6, 10.2, 16, 8.4, "chrome"), el(5.8, 22.4, 5.8, 10.2, 23, 10.2, "sp_frame")]
         + [el(7.6, 5.4, 8, 8.4, 6.2, 14.6, "sp_frame", rot=("xyz", (44, a, 0), [8, 5.8, 8])) for a in (0, 120, 240)] + cabinet("mid", 23), group="speaker")
    hexa = []
    for k in range(6):                                                                      # six walls round it: the front one holds four small drivers, the ones beside it are cloth
        for y0, y1 in ((1.4, 16), (16, 29.4)):
            if k:
                hexa.append(el(4.35, y0, 1.6, 11.65, y1, 2.4, "tolex", north="sp_grille" if k in (1, 5) else "tolex", rot=("y", -k * 60, [8, 8, 8])))
    for y0, y1 in ((.6, 1.4), (29.4, 30.2)):
        for k in range(3):
            hexa.append(el(4.1, y0, 1.25, 11.9, y1 + k * .01, 14.75, "sp_frame", rot=("y", k * 60, [8, 8, 8])))
    hexa.append(el(6, .1, 6, 10, .6, 10, "rubber"))
    hs = [(8, 5 + 6.8 * i, 2.7) for i in range(4)]
    hexa += baffle(4.35, 1.4, 11.65, 29.4, 1.9, hs)
    for h in hs:
        hexa += driver(*h, 1.9, 2.6)
    prop("speaker_column", "Speaker Column", hexa, group="speaker")
    wedge = driver(5.2, 5.2, 3.3, .9, 3) + horn(9.6, 3, 14, 7.4, .7, 2.6) + baffle(1.7, .7, 14.3, 9.6, .9, [(5.2, 5.2, 3.3), (9.6, 3, 14, 7.4)]) + [el(1, 0, 0, 1.7, 10.3, 4.2, "tolex"), el(14.3, 0, 0, 15, 10.3, 4.2, "tolex"), el(1.7, 0, 0, 14.3, .7, 4.2, "tolex"), el(1.7, 9.6, 0, 14.3, 10.3, 4.2, "tolex")]
    prop("speaker_monitor", "Stage Monitor", tilt(move(wedge, 0, 2.8, 1.6), 42, [8, 2.8, 1.6]) + [el(1.05, 0, 1.7, 14.95, 2.7, 3, "tolex"), el(1.05, 0, 3, 14.95, .9, 7.6, "tolex"), el(1.05, 0, 7.6, 14.95, 3, 9.5, "tolex"), el(1.05, 0, 9.5, 14.95, 5, 11, "tolex"),
         el(1.05, 0, 11, 14.95, 7.6, 13.6, "tolex", south="sp_back"), el(5.4, 5.4, 13.6, 10.6, 6.2, 14.2, "chrome"), el(6, 3.4, 13.6, 7, 4.4, 13.9, "chrome")], group="speaker")
    inside = [el(9.6, 3, 10.2, 12, 6, 11.6, "sp_corner"), el(9.9, 5.8, 10, 11.2, 6.6, 10.9, "brass")]
    frame = [el(0, 0, 0, 12.4, .9, .8, "black"), el(0, 13.1, 0, 12.4, 14, .8, "black"), el(0, .9, 0, .9, 13.1, .8, "black"), el(11.5, .9, 0, 12.4, 13.1, .8, "black"), el(.9, .9, .3, 11.5, 13.1, .5, "sp_grille", north="sp_grille", south="sp_grille")]
    wire = [el(8.3, 5.4, 3.2, 8.7, 5.8, 8, "k_red"), el(7.4, 5, 3, 7.8, 5.4, 8, "black")]
    prop("speaker_open", "Speaker with Its Grille Off", cabinet("bass", .8, True) + inside + wire + [dict(e, rot=("x", -11, [6, 0, 1.6])) for e in move(frame, 1.8, 0, .2)], group="speaker")
    dial = lambda x, y, z, k: ring(x, y, 0, .62, z - .7, z, "k_grey" if k % 3 else "k_red") + [el(x - .1, y, z - .82, x + .1, y + .58, z - .7, "mx_slot")]
    head = box(1, .8, 3.4, 15, 13.4, 13, feet=True) + [el(1.7, 9.6, 4, 14.3, 12.7, 4.6, "metal"), el(1.7, 1.5, 4.5, 14.3, 9.6, 5, "sp_grille", north="sp_grille"), el(1.7, 9.3, 3.8, 14.3, 9.6, 4.6, "brass"), el(4, 13.4, 7.6, 12, 14.4, 8.8, "sp_frame"), el(4, 14.3, 7.5, 12, 14.9, 8.9, "rubber")]
    for k in range(7):
        head += dial(3 + 1.45 * k, 11.2, 4, k)
    prop("amp", "Amplifier", head + [el(12.9, 10.9, 3.6, 13.5, 11.5, 4, "led_r", glow=15), el(2.2, 1.9, 4.3, 5.4, 2.7, 4.5, "brass")], light=3, group="speaker")
    # a small mixer on folding legs
    small, chans = [el(1, 0, 0, 15, 2.2, 12, "mx_dark"), el(1.5, 2.2, .5, 14.5, 2.6, 11.5, "mx_deck"), el(.5, 0, 0, 1, 3, 12, "wood"), el(15, 0, 0, 15.5, 3, 12, "wood")], 8
    for c in range(chans):
        x = 2.6 + c * 1.54
        for r_, m in enumerate(("k_red", "k_blue", "k_grey")):
            small.append(el(x - .36, 2.6, 9.9 - r_ * 1.5, x + .36, 3.3, 10.6 - r_ * 1.5, m))
        y = 1.3 + .4 * ((c * 5 + 1) % 7)
        small += [el(x - .1, 2.6, 1.2, x + .1, 2.64, 5.4, "mx_slot"), el(x - .4, 2.6, y, x + .4, 3.2, y + .8, "k_white")]
    cross = [el(x, 7.3, .5, x + 1, 8.5, 15.5, "steel", rot=("x", a, [8, 8, 8])) for x, a in ((2.5, 50), (12.5, 50), (3.7, -50), (11.3, -50))] + [el(2.5, .2, z, 13.5, 1.1, z + .9, "steel") for z in (3, 12.1)] + [el(2, 13.4, z, 14, 14.2, z + .9, "steel") for z in (3, 12.1)]
    prop("mixer", "Small Mixer on a Stand", cross + [dict(e, rot=("x", -8, [8, 15, 3])) for e in move(small, 0, 14.8, 2.4)], group="floor")
    # ---- furniture
    legs = [el(x, 0, 6.6, x + 1, 30, 7.6, "steel") for x in (2, 29)] + [el(x, 0, 2.5, x + 1, 1, 12, "steel") for x in (2, 29)]
    for k, t in (("blank", "Whiteboard"), ("list", "Whiteboard (a List)"), ("numbers", "Whiteboard (Numbers)"), ("word", "Whiteboard (a Word)")):
        prop("whiteboard_" + k, t, legs + [el(1, 11, 6, 31, 31, 7, "white", north="board_" + k), el(4, 10, 4.8, 28, 10.6, 6.4, "chrome")], group="floor")
    seat = lambda: [el(3, 7.4, 3, 13, 8.2, 12, "dark"), el(3, 11, 12.4, 13, 16, 13.2, "dark")]
    chair = [el(3, 0, 12.4, 3.8, 16, 13.2, "steel"), el(12.2, 0, 12.4, 13, 16, 13.2, "steel"), el(3.2, -.2, 7.4, 3.9, 11, 8.1, "steel", rot=("x", 32, [3.5, 4, 7.8])), el(12.1, -.2, 7.4, 12.8, 11, 8.1, "steel", rot=("x", 32, [12.5, 4, 7.8]))]
    prop("chair", "Folding Chair", seat() + chair, group="floor")
    prop("chair_leaning", "Folding Chair, Leaning", [el(3 + i * 1.0, 0, 11.4 - i * 1.7, 13 + i, 15.6, 12.4 - i * 1.7, m, rot=("x", 14, [8, 0, 11.4 - i * 1.7])) for i, m in ((0, "dark"), (1, "steel"))], group="wall0")
    prop("chairs_stacked", "Folded Chairs", [el(2, .4 + 1.5 * i, 2 + (i % 2) * .7, 14, 1.5 + 1.5 * i, 13 + (i % 2) * .7, "dark" if i % 2 else "steel") for i in range(6)], group="floor")
    prop("sofa", "Old Sofa", [el(0, 1.4, 3, 32, 7, 15, "sofa2"), el(3, 7, 3.4, 15.8, 9.4, 11, "sofa"), el(16.2, 7, 3.4, 29, 9.4, 11, "sofa"), el(0, 7, 3, 3, 11.5, 15, "sofa"), el(29, 7, 3, 32, 11.5, 15, "sofa"), el(3, 7, 11, 29, 15.6, 15, "sofa2")]
         + [el(x, 0, z, x + 1.4, 1.4, z + 1.4, "wood") for x in (1, 29.6) for z in (4, 13)], group="wall0")
    rail = [el(1, 0, 7.5, 2, 28, 8.5, "chrome"), el(30, 0, 7.5, 31, 28, 8.5, "chrome"), el(1, 27.2, 7.5, 31, 28, 8.5, "chrome"), el(1, 0, 3, 2, .8, 13, "chrome"), el(30, 0, 3, 31, .8, 13, "chrome")]
    prop("clothes_rail", "Clothes Rail", rail + [el(6 + 4.6 * i, 8 + (i * 5) % 7, 4, 7.6 + 4.6 * i, 26.4, 12, c) for i, c in enumerate(("cloth1", "black", "cloth2", "cloth3"))] + [el(6.6 + 4.6 * i, 26.2, 7.8, 7 + 4.6 * i, 27.4, 8.2, "chrome") for i in range(5)], group="floor")

    def rack(full):
        e = [el(x, 0, z, x + .9, 47, z + .9, "steel") for x in (.4, 30.7) for z in (3, 14.2)]
        for y in (3, 19, 35, 46):
            e.append(el(.4, y, 3, 31.6, y + .7, 15.1, "dark"))
        for y, half, L, an in ((3.7, 7.6, 16.6, 63.5), (19.7, 7.6, 16.6, 63.5), (35.7, 5.1, 15.4, 71)):
            for q in (-1, 1):
                e.append(el(15.75, y + half - L, 14.6, 16.25, y + half + L, 14.9, "steel", rot=("z", q * an, [16, y + half, 14.7])))
        if full:
            e += [el(3, 3.7, 4.5, 15, 12.5, 14, "case", north="case_front"), el(17, 3.7, 4.5, 28, 11.5, 14, "cardboard", north="box_front"), el(18, 19.7, 5, 29, 28, 14, "case", north="case_front"), el(3, 19.7, 5.5, 11, 26, 13, "cardboard", north="box_front"),
                  el(4, 35.7, 5, 14, 42.5, 13, "cardboard", north="box_front")]
        return e
    prop("rack", "Steel Shelving", rack(False), group="wall0")
    prop("rack_full", "Steel Shelving with Cases", rack(True), group="wall0")
    prop("flight_case", "Flight Case", [el(1, 0, 2, 15, 11, 14, "case", north="case_front", south="case_front")], group="floor")
    prop("flight_cases", "Stacked Flight Cases", [el(0.5, 0, 2, 15.5, 11, 14, "case", north="case_front", south="case_front"), el(1.5, 11, 3, 14, 19, 13.5, "case", north="case_front", south="case_front")], group="floor")
    prop("box", "Cardboard Box", [el(2, 0, 3, 13.5, 9, 13, "cardboard", north="box_front")], group="floor")
    # ---- antennas, a mic, small things
    def antenna(tilt, spin):
        e = [el(7.5, 0, 7.5, 8.5, 46, 8.5, "steel"), el(5, 0, 5, 11, 1, 11, "dark")]
        for y, L, t in ((42, 44, tilt), (28, 38, -tilt * .6)):
            o = [8, y, 8]
            e.append(el(8 - L / 2 + 4, y - .4, 7.6, 8 + L / 2 - 4, y + .4, 8.4, "chrome", rot=("z", t, o)))
            for i in range(6):
                x = 8 - L / 2 + 5 + i * (L - 10) / 5
                dy = math.sin(math.radians(t)) * (x - 8)
                e.append(el(x - .25, y + dy - .25, 8 - 9 + i * .8, x + .25, y + dy + .25, 8 + 9 - i * .8, "chrome", rot=("y", spin, [x, y + dy, 8])))
        return e
    prop("antenna", "TV Antenna", antenna(8, 6), group="floor", solid=False)
    prop("antenna_bent", "Bent TV Antenna", antenna(-22, 24), group="floor", solid=False)
    prop("mic", "Microphone on a Stand", [el(5, 0, 5, 11, .8, 11, "dark"), el(7.6, .8, 7.6, 8.4, 22, 8.4, "chrome"), el(7, 22, 6, 9, 24.4, 10, "black"), el(6.8, 21.8, 3.8, 9.2, 24.6, 6, "steel"), el(5.6, 20.6, 1.6, 10.4, 25.8, 1.9, "black"), el(7.8, 20, 1.8, 8.2, 21, 8, "black")], group="floor", solid=False)
    prop("bottle", "Empty Water Bottle", [el(7, 0, 7, 9, 4.6, 9, "water", north="label"), el(7.5, 4.6, 7.5, 8.5, 5.6, 8.5, "white")], group="floor", solid=False)
    prop("tape_desk", "Cassette on a Desk", [el(5.8, 0, 12.7, 10.2, .75, 15.4, "black", up="tape_top")], group="desk", solid=False)
    prop("paper", "Paper on the Floor", [el(4.6, .05, 3.6, 11.2, .15, 12.4, "paper", up="sheet", rot=("y", 17, [8, 0, 8]))], group="floor", solid=False)
    prop("tape", "Cassette", [el(5.4, 0, 6.2, 10.6, .9, 9.6, "black", up="tape_top", rot=("y", -21, [8, 0, 8]))], group="floor", solid=False)
    # ---- on walls (the wall is at z = 16)
    P = lambda n, t, x1, y1, x2, y2, tex, m="plastic", d=1.0, **k: prop(n, t, [el(x1, y1, 16 - d, x2, y2, 16, m, north=tex)] + k.pop("more", []), solid=False, group="wall", **k)
    P("outlet", "Studio Outlet", 6, 3, 10, 9, "outlet2", d=.5)
    P("outlet_single", "Studio Single Outlet", 6, 4, 10, 8, "outlet1", d=.5)
    prop("outlet_plug", "Studio Outlet with a Plug", [el(6, 3, 15.5, 10, 9, 16, "plastic", north="outlet2"), el(6.9, 3.4, 13.4, 9.1, 5.6, 15.5, "black"), el(7.6, .3, 13.8, 8.4, 3.6, 14.6, "black"), el(7.6, .05, 0, 8.4, .5, 14.6, "black")], solid=False, group="wall")
    P("thermostat", "Studio Thermostat", 5, 6, 11, 10, "thermostat")
    P("phone_jack", "Phone Jack", 6.5, 4, 9.5, 7, "jack", d=.5)
    P("xlr", "Microphone Sockets", 5, 4, 11, 10, "xlr", "steel", .6)
    P("fire_alarm", "Fire Alarm Pull", 5.5, 5, 10.5, 11, "alarm", "red", 1.4)
    P("intercom", "Studio Intercom", 5.5, 4, 10.5, 12, "intercom", d=1.2)
    P("on_air", "ON AIR Light", 2, 4, 14, 9, "onair", "black", 2.4)
    prop("on_air_lit", "ON AIR Light (Lit)", [el(2, 4, 13.6, 14, 9, 16, "black"), el(2.2, 4.2, 13.5, 13.8, 8.8, 13.6, "red", north="onair_lit", glow=15)], solid=False, light=7, group="wall")
    prop("poster_sun", "Poster of the Smiling Sun", framed(1, 1, 15, 15, "sun"), solid=False, group="wall")
    prop("poster_gig", "Old Gig Flyer", framed(2, 0, 14, 16, "gig", "wood"), solid=False, group="wall")
    prop("poster_patience", "Faded Poster", framed(2, .5, 14, 15.5, "motiv"), solid=False, group="wall")
    prop("poster_blank", "Empty Frame", framed(3, 1, 13, 14, "blankframe", "wood"), solid=False, group="wall")
    prop("record_gold", "Gold Record", framed(2, 2, 14, 14, "record_gold", "black"), solid=False, group="wall")
    prop("record_platinum", "Platinum Record", framed(2, 2, 14, 14, "record_platinum", "steel"), solid=False, group="wall")
    prop("corkboard", "Corkboard", [el(1, 1, 15.2, 31, 15, 16, "wood", north="cork")], solid=False, group="wall")
    for k in range(4):
        P(f"door_plate_{k + 1}", f"Door Number {('12', '12A', '21', '120')[k]}", 4.5, 6, 11.5, 9.5, f"plate{k + 1}", "dark", .4)
    prop("exit_sign", "Studio Exit Sign", [el(2, 5, 14.4, 14, 11, 16, "white"), el(2.4, 5.4, 14.3, 13.6, 10.6, 14.4, "green", north="exitsign", glow=12)], solid=False, light=4, group="wall")
    prop("junction_box", "Junction Box", [el(5, 5, 13.6, 11, 11, 16, "steel"), el(5.6, 5.6, 13.4, 10.4, 10.4, 13.6, "metal")], solid=False, group="wall")
    prop("extinguisher", "Fire Extinguisher", [el(6, 2, 11.6, 10, 11, 15.6, "red", north="red"), el(6.8, 11, 12.4, 9.2, 12.4, 14.8, "black"), el(5.4, 12.4, 13, 10.6, 13.2, 14.2, "black"), el(5.2, 5, 13.2, 6, 12.6, 14, "black"), el(6.4, 6, 11.5, 9.6, 9, 11.6, "white")], solid=False, group="wall")
    P("breaker_box", "Breaker Box", 2.5, 1, 13.5, 15, "breaker", "steel", 2.2)
    prop("clock", "Studio Clock", [el(3, 3, 15.1, 13, 13, 15.2, "clock", north="clock", only="north"), el(4.4, 4.4, 15.2, 11.6, 11.6, 16, "black")], solid=False, group="wall")
    prop("foam", "Acoustic Foam", [el(0, 0, 14.6, 16, 16, 16, "foam", north="foam_front")], solid=False, group="wall")
    prop("tv", "Dark Television", [el(1, 1, 13.6, 31, 15.8, 14.6, "black", north="tv"), el(12, 5, 14.6, 20, 11, 16, "dark")], solid=False, group="wall")
    prop("headphones", "Headphones on a Hook", [el(7.6, 11, 13.4, 8.4, 11.8, 16, "steel"), el(5, 10.6, 13.6, 11, 11.4, 14.6, "black"), el(4.6, 5, 13.6, 5.4, 11, 14.6, "black"), el(10.6, 5, 13.6, 11.4, 11, 14.6, "black"), el(4, 3, 12.6, 6, 7, 15.4, "dark"), el(10, 3, 12.6, 12, 7, 15.4, "dark")], solid=False, group="wall")
    coil = [el(8 - .5 + 3.6 * math.cos(t * math.pi / 5) - .5, 6 + 3.6 * math.sin(t * math.pi / 5) - .9, 13.6, 8 + 3.6 * math.cos(t * math.pi / 5) + .8, 6 + 3.6 * math.sin(t * math.pi / 5) + .9, 15.4, "black") for t in range(10)]
    prop("cable_coil", "Coiled Cable on a Hook", coil + [el(7.5, 9.4, 13, 8.5, 10.4, 16, "steel")], solid=False, group="wall")
    prop("smoke_detector", "Smoke Detector", [el(5, 14.4, 5, 11, 16, 11, "white"), el(7.4, 13.9, 7.4, 8.6, 14.4, 8.6, "red")], solid=False, light=0, group="ceiling")
    bulbs = [(x, 1.0) for x in (4, 10.4, 16.8, 23.2)] + [(x, 14) for x in (4, 10.4, 16.8, 23.2)]
    prop("mirror_bulbs", "Dressing Mirror", [el(1, 0, 14.6, 31, 16, 16, "wood"), el(5, 2.6, 14.4, 27, 13.4, 14.6, "white", north="glassmirror")] + [el(x, y - .2, 13.2, x + 1.8, y + 1.4, 14.6, "bulb" if i not in (1, 4, 6) else "bulb_off", glow=15 if i not in (1, 4, 6) else 0) for i, (x, y) in enumerate(bulbs)], solid=False, light=9, group="wall")
    prop("cage_gate", "Equipment Cage Gate", [el(0, 0, 7.4, 1, 32, 8.6, "steel"), el(15, 0, 7.4, 16, 32, 8.6, "steel"), el(1, 31, 7.4, 15, 32, 8.6, "steel"), el(1, 0, 7.4, 15, 1, 8.6, "steel"), el(1, 1, 8, 15, 31, 8, "meshgate", north="meshgate", south="meshgate", only="north south"),
                                              el(12.6, 15, 6.4, 14.8, 17.4, 7.6, "brass"), el(13, 17.4, 6.8, 14.4, 19, 7.2, "chrome")], group="floor")
    # ---- what turns (drawn by the block entity renderer): modelled round the middle of the block
    blade = lambda k, a, L, n, m: el(8 - n, 7.6, 8 - L, 8 + n, 8.2, 8 - a, m, rot=("y", k * 72, [8, 8, 8]))
    prop("fan_big_rotor", "Industrial Fan Blades", [blade(k, 1.5, 23, .75, "steel") for k in range(5)] + [el(6.6, 6.8, 6.6, 9.4, 9, 9.4, "dark"), el(7.4, 6.2, 7.4, 8.6, 6.8, 8.6, "brass")], solid=False, group="hidden")
    prop("fan_rotor", "Ceiling Fan Blades", [blade(k, 3, 20, 2.1, "dark") for k in range(5)] + [el(5.6, 6.6, 5.6, 10.4, 9.2, 10.4, "dark"), el(6.6, 5.8, 6.6, 9.4, 6.6, 9.4, "grey")], solid=False, group="hidden")
    prop("placard_board", "Placard Board", [el(2, 2, 7.6, 14, 14, 8.4, "brass", north="placard", south="placard", rot=("z", 45, [8, 8, 8]))], solid=False, group="hidden")
    prop("fan_big", "Industrial Fan", [el(7.5, 1, 7.5, 8.5, 16, 8.5, "dark"), el(6, 15, 6, 10, 16, 10, "dark")], solid=False, group="turning")
    prop("fan", "Ceiling Fan", [el(7.4, 9, 7.4, 8.6, 16, 8.6, "dark"), el(5.6, 14.4, 5.6, 10.4, 16, 10.4, "dark")], solid=False, group="turning")
    prop("placard", "Hanging Placard", [el(7.9, 8, 7.9, 8.1, 16, 8.1, "black")], solid=False, group="turning")


# ------------------------------------------------------------------------------------------------ cables, mirrors, doors, mesh, the desk
def cables():
    n = 64
    def pic(name, curves):
        im = Image.new("L", (n * 4, n * 4), 0)
        d = ImageDraw.Draw(im)
        for pts in curves:
            d.line([(x * n * 4, y * n * 4) for x, y in pts], fill=255, width=11, joint="curve")
        a = np.zeros((n, n, 4))
        m = np.asarray(im.resize((n, n), Image.LANCZOS)) > 90
        a[..., :3] = 20
        up = np.roll(m, 1, 0)
        a[m & ~up] = (74, 74, 78, 0)
        a[..., 3] = m * 255
        save(a, name)
    ts = np.linspace(0, 1, 40)
    def wave(k):
        return [(.5 + (.10 * k) * math.sin(math.pi * t) ** 2 * math.sin(2 * math.pi * t) * 2, t) for t in ts]
    arc = [(.5 + .5 * (1 - math.cos(t * math.pi / 2)), .5 * math.sin(t * math.pi / 2)) for t in ts]                              # north edge middle to east edge middle
    for k, q in enumerate((0, 1.2, -1.6)):
        pic(f"cable_line_{k}", [wave(q)])
    pic("cable_arc", [arc])
    loop = [(.5 + .26 * math.sin(2 * math.pi * t) * math.sin(math.pi * t), t + .16 * math.sin(2 * math.pi * t)) for t in ts]
    pic("cable_loop", [loop])
    pic("cable_end", [[(.5 + .04 * math.sin(5 * t), t * .5) for t in ts]])
    pic("cable_cross", [wave(1.0), [(y, x) for x, y in wave(-1.0)]])
    pic("cable_tee", [wave(0), [(.5 + .5 * t, .5 + .06 * math.sin(math.pi * t)) for t in ts]])
    for t in ("line_0", "line_1", "line_2", "arc", "loop", "end", "cross", "tee"):
        w(R + f"models/block/studio_cable_{t}.json", {"parent": "minecraft:block/block", "textures": {"c": T("cable_" + t), "particle": T("black")}, "ambientocclusion": False,
                                                       "elements": [{"from": [0, y, 0], "to": [16, y, 16], "faces": {f: {"texture": "#c", "uv": [0, 0, 16, 16] if f == "up" else [0, 16, 16, 0]} for f in ("up", "down")}} for y in (.25, .75)]})
    v = {}
    M = lambda t, y=0: dict({"model": T("studio_cable_" + t)}, **({"y": y} if y else {}))
    for k in range(16):
        N, E, S, W = (k >> i & 1 for i in range(4))
        c = N + E + S + W
        if c == 2 and (N and S or E and W):
            y = 0 if N else 90
            o = [dict(M("line_0", y), weight=2), dict(M("line_1", y), weight=4), dict(M("line_2", y), weight=4), dict(M("loop", y), weight=1), dict(M("line_1", y + 180), weight=3)]
        elif c == 2:
            o = M("arc", 0 if N and E else 90 if E and S else 180 if S and W else 270)
        elif c == 3:
            o = M("tee", 0 if not W else 90 if not N else 180 if not E else 270)
        elif c == 4 or c == 0:
            o = M("cross")
        else:
            o = M("end", 0 if N else 90 if E else 180 if S else 270)
        b = lambda q: "true" if q else "false"
        v[f"east={b(E)},north={b(N)},south={b(S)},west={b(W)}"] = o
    w(R + "blockstates/studio_cable.json", {"variants": v})
    w(R + "models/item/studio_cable.json", {"parent": "minecraft:item/generated", "textures": {"layer0": T("cable_loop")}})
    w(R + "items/studio_cable.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/studio_cable"}})
    MADE["studio_cable"] = "Black Cable"


def mirrors():
    """Four rows high, on the wall over the baseboard. It cannot really reflect: it is a dark, faint, blurred painting of a pale room, ragged and stained at the bottom."""
    n = 64
    q = np.random.default_rng(11)
    X = np.arange(n * 2) / (n * 2)
    H = n * 4
    y = np.arange(H) / H
    base = np.zeros((H, n * 2, 3))
    for c in range(3):
        base[..., c] = np.interp(y, [0, .16, .22, .55, .66, .70, 1], [(70, 72, 71)[c], (84, 86, 85)[c], (132, 134, 132)[c], (146, 148, 145)[c], (138, 139, 135)[c], (112, 92, 72)[c], (96, 74, 54)[c]])[:, None]
    im = Image.fromarray(np.clip(base + q.normal(0, 5, (H, n * 2, 1)), 0, 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(5))
    a = np.asarray(im, float).copy()
    for cx, wd, y0, y1 in ((.3, .07, .52, .80), (.78, .045, .58, .74)):                    # the dark shapes of speakers, far back in it
        m = np.exp(-((X - cx) / wd) ** 6)[None, :] * (1 / (1 + np.exp(-(y - y0) * 60)) * 1 / (1 + np.exp((y - y1) * 60)))[:, None]
        a *= 1 - .7 * m[..., None]
    clean = a.copy()
    edge = .80 + .05 * np.interp(np.arange(n * 2), np.linspace(0, n * 2, 14), np.r_[q.normal(0, 1, 13), 0]) + .012 * q.normal(0, 1, n * 2)
    edge[-1] = edge[0]
    st = y[:, None] > edge[None, :]
    blot = np.asarray(Image.fromarray((q.random((12, 6)) * 255).astype(np.uint8)).resize((n * 2, H), Image.BICUBIC), float) / 255
    dirty = np.stack([22 + 60 * blot ** 2, 18 + 40 * blot ** 2, 15 + 24 * blot ** 2], -1)
    a = np.where(st[..., None], dirty + q.normal(0, 4, (H, n * 2, 1)), a)
    rim = np.abs(y[:, None] - edge[None, :]) < .006
    a[rim] = (178, 178, 172)
    fig = clean.copy()
    fx = X - .25
    def blob(cx, cy, rx, ry, k=.92):
        nonlocal fig
        m = np.clip(1.4 - ((X[None, :] - cx) / rx) ** 2 - ((y[:, None] - cy) / ry) ** 2, 0, 1)
        fig = fig * (1 - k * np.minimum(1, m * 1.6))[..., None]
    blob(.25, .335, .05, .04)
    blob(.25, .50, .095, .13)
    blob(.215, .70, .035, .14)
    blob(.285, .70, .035, .14)
    def cut(src, tag):
        for col in range(2):
            for row in range(4):
                t = src[row * n:(row + 1) * n, col * n:(col + 1) * n].copy()
                if col == 0:
                    t[:, :4] = (226, 226, 223)
                    t[:, 4] = (120, 120, 118)
                if row == 0:
                    t[:3] = (232, 232, 229)
                    t[3] = (100, 100, 98)
                save(t, f"mirror{tag}_{col}_{row}")
    cut(a, "")
    fig = np.where(st[..., None], a, fig)
    cut(fig, "f")
    v = {}
    for tag in ("", "f"):
        for col in range(2):
            for row in range(4):
                n_ = f"studio_mirror{tag}_{col}_{row}"
                w(R + f"models/block/{n_}.json", {"parent": "minecraft:block/orientable", "textures": {"front": T(f"mirror{tag}_{col}_{row}"), "side": "backrooms:block/studio_wall", "top": "backrooms:block/studio_wall"}})
                for f, yy in TURN:
                    v[f"facing={f},figure={'true' if tag else 'false'},row={row},second={'true' if col else 'false'}"] = dict({"model": T(n_)}, **({"y": yy} if yy else {}))
    w(R + "blockstates/studio_mirror.json", {"variants": v})
    w(R + "items/studio_mirror.json", {"model": {"type": "minecraft:model", "model": T("studio_mirror_0_1")}})
    MADE["studio_mirror"] = "Studio Mirror"


def lettered(top, tex):
    """A door's half with its picture the right way round on both sides."""
    t = "#top" if top else "#bottom"
    faces = {"west": {"uv": [0, 0, 16, 16], "texture": t, "cullface": "west"}, "east": {"uv": [0, 0, 16, 16], "texture": t},
             "north": {"uv": [0, 0, 1, 16], "texture": t, "cullface": "north"}, "south": {"uv": [0, 0, 1, 16], "texture": t, "cullface": "south"}}
    faces["up" if top else "down"] = {"uv": [0, 0, 1, 16], "texture": t, "cullface": "up" if top else "down"}
    return {"ambientocclusion": False, "textures": dict(tex, particle=t), "elements": [{"from": [0, 0, 0], "to": [3, 16, 16], "faces": faces}]}


def doors():
    def door(n, c, glass, bar):
        def f(d, W, H):
            d.rectangle((0, 0, W, H), outline=tuple(int(v * .72) for v in c), width=W // 20)
            d.rectangle((W * .08, H * .04, W * .92, H * .96), outline=tuple(int(v * .9) for v in c), width=W // 40)
            if glass:
                d.rectangle((W * .64, H * .12, W * .80, H * .42), fill=(52, 58, 62), outline=(120, 120, 118), width=W // 40)
            if bar:
                d.rectangle((W * .10, H * .52, W * .90, H * .57), fill=(176, 178, 180), outline=(90, 90, 92), width=W // 60)
                d.text((W * .16, H * .16), "FIRE DOOR", font=font(W * .13), fill=(230, 226, 214))
                d.text((W * .16, H * .24), "keep shut", font=font(W * .11), fill=(230, 226, 214))
            else:
                d.ellipse((W * .82, H * .50, W * .92, H * .50 + W * .10)      # the game's doors are hinged on the picture's left, so the knob goes right
                         , fill=(150, 150, 150), outline=(70, 70, 70), width=W // 60)
        draw(n, c, f, (64, 128))
        im = Image.open(B + n + ".png").convert("RGB")
        im.crop((0, 0, 64, 64)).save(B + n + "_top.png")
        im.crop((0, 64, 64, 128)).save(B + n + "_bottom.png")
        os.remove(B + n + ".png")
    door("door", (206, 205, 199), True, False)
    door("door_fire", (138, 40, 34), False, True)
    for n, t, title in (("studio_door", "door", "Studio Door"), ("studio_door_locked", "door", "Studio Door (Locked)"), ("studio_door_fire", "door_fire", "Studio Fire Door")):
        v = {}
        for half in ("lower", "upper"):
            for hinge in ("left", "right"):
                for o in (False, True):
                    m = f"{n}_{'bottom' if half == 'lower' else 'top'}_{hinge}{'_open' if o else ''}"
                    tex = {"bottom": T(t + "_bottom"), "top": T(t + "_top")}
                    if n == "studio_door_fire":                       # it has writing on it: the game's own door shape would show that backwards on one side
                        w(R + f"models/block/{m}.json", lettered(half == "upper", tex))
                    else:
                        w(R + f"models/block/{m}.json", {"parent": f"minecraft:block/door_{'bottom' if half == 'lower' else 'top'}_{hinge}{'_open' if o else ''}", "textures": tex})
                    for i, f in enumerate(("east", "south", "west", "north")):
                        y = (i * 90 + ((90 if hinge == "left" else 270) if o else 0)) % 360
                        for pw in ("true", "false"):
                            v[f"facing={f},half={half},hinge={hinge},open={'true' if o else 'false'},powered={pw}"] = dict({"model": T(m)}, **({"y": y} if y else {}))
        w(R + f"blockstates/{n}.json", {"variants": v})
        w(R + f"models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": T(t + "_top")}})
        w(R + f"items/{n}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{n}"}})
        MADE[n] = title


def mesh_and_desk():
    base = "minecraft:block/template_glass_pane_"
    for k in ("post", "side", "side_alt", "noside", "noside_alt"):
        w(R + f"models/block/studio_mesh_{k}.json", {"parent": base + k, "textures": {"pane": T("mesh"), "edge": T("steel")}})
    M = lambda k, y=0: dict({"model": T("studio_mesh_" + k)}, **({"y": y} if y else {}))
    w(R + "blockstates/studio_mesh.json", {"multipart": [{"apply": M("post")}, {"when": {"north": "true"}, "apply": M("side")}, {"when": {"east": "true"}, "apply": M("side", 90)}, {"when": {"south": "true"}, "apply": M("side_alt")}, {"when": {"west": "true"}, "apply": M("side_alt", 90)},
                                                          {"when": {"north": "false"}, "apply": M("noside")}, {"when": {"east": "false"}, "apply": M("noside_alt")}, {"when": {"south": "false"}, "apply": M("noside_alt", 90)}, {"when": {"west": "false"}, "apply": M("noside", 270)}]})
    w(R + "models/item/studio_mesh.json", {"parent": "minecraft:item/generated", "textures": {"layer0": T("mesh")}})
    w(R + "items/studio_mesh.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/studio_mesh"}})
    MADE["studio_mesh"] = "Equipment Cage Mesh"
    def one(name, els, parent=True):
        tex = {}
        o = [piece(e, None, tex) for e in els]                                          # (not cut at the block's edge: the wooden ends stand a little outside it)
        w(R + f"models/block/{name}.json", {"parent": "minecraft:block/block", "textures": dict({"t" + str(i): T(t) for i, t in enumerate(tex)}, particle=T(next(iter(tex)))), "elements": o})
    # the mixing desk keeps its id: a console in sections, each six channels wide, the player's side north. Wood at the ends of a run (LEFT, RIGHT as the engineer sees it).
    body = [el(0, 7.4, 3.4, 16, 8.6, 14.6, "mx_dark"), el(0, 2, 12.6, 16, 7.4, 13.6, "mx_dark"), el(1, 0, 6, 2.2, 7.4, 13, "sp_frame"), el(13.8, 0, 6, 15, 7.4, 13, "sp_frame"), el(.4, 0, 4, 2.8, .8, 14.4, "sp_frame"), el(13.2, 0, 4, 15.6, .8, 14.4, "sp_frame"),
            el(0, 8.2, 1.2, 16, 9.6, 3.4, "padding"), el(0, 8.6, 13.4, 16, 16, 15.4, "mx_dark")]
    deck = [el(0, 8.6, 3.4, 16, 9.4, 13.6, "mx_dark"), el(0, 9.4, 3.4, 16, 9.7, 13.6, "mx_deck")]
    bridge = [el(0, 12.4, 12.7, 16, 15.8, 13.6, "mx_dark")]
    for c in range(6):
        x = 1.5 + c * 2.6
        y = 4.1 + .33 * ((c * 5 + 2) % 7)
        deck += [el(x - .12, 9.7, 3.9, x + .12, 9.74, 7.4, "mx_slot"), el(x - .5, 9.7, y, x + .5, 10.4, y + .95, "k_white"), el(x - .5, 10.4, y + .4, x + .5, 10.44, y + .55, "mx_slot")]
        deck += [el(x - .35, 9.7, 7.9, x + .35, 9.95, 8.4, "k_red" if c in (1, 4) else "k_grey")]
        for r_, m in enumerate(("k_grey", "k_green", "k_blue", "k_red")):
            z = 9.1 + r_ * 1.15
            for a in (0, 45):
                deck.append(el(x - .4, 9.7, z - .4, x + .4, 10.45 + a * .0004, z + .4, m, rot=("y", a, [x, 10, z]) if a else None))
            deck.append(el(x - .07, 10.46, z - .42, x + .07, 10.52, z, "mx_slot"))
        if c < 5:
            deck.append(el(x + 1.26, 9.7, 3.6, x + 1.34, 9.72, 13.4, "mx_dark"))
    for k in range(4):
        x = .5 + 3.9 * k
        bridge += [el(x, 12.8, 12.3, x + 3.3, 15.3, 12.7, "sp_frame"), el(x + .25, 13.05, 12.2, x + 3.05, 15.05, 12.3, "sp_frame", north="vu", glow=9)]
    for k in range(12):
        bridge.append(el(.7 + 1.24 * k, 12.45, 12.5, 1.2 + 1.24 * k, 12.7, 12.72, "led_g" if k % 5 in (0, 3) else "led_off", glow=12 if k % 5 in (0, 3) else 0))
    one("studio_desk", body + tiltx(deck, -13, [8, 8.6, 3.4]) + bridge)
    cheek = lambda x: [el(x, 0, 3, x + .8, 9.4, 15.6, "wood"), el(x, 9.4, 9.4, x + .8, 13, 15.6, "wood"), el(x, 13, 12, x + .8, 16, 15.6, "wood"), el(x, 7.6, .8, x + .8, 9.8, 3, "wood")]
    one("studio_desk_left", cheek(15.4))
    one("studio_desk_right", cheek(-.2))
    parts = []
    for f, y in TURN:
        r_ = {"y": y} if y else {}
        parts += [{"when": {"facing": f}, "apply": dict({"model": T("studio_desk")}, **r_)}] + [{"when": {"facing": f, k: "true"}, "apply": dict({"model": T("studio_desk_" + k)}, **r_)} for k in ("left", "right")]
    w(R + "blockstates/studio_desk.json", {"multipart": parts})
    one("studio_desk_item", body + tiltx(deck, -13, [8, 8.6, 3.4]) + bridge + cheek(15.4) + cheek(-.2))
    w(R + "items/studio_desk.json", {"model": {"type": "minecraft:model", "model": T("studio_desk_item")}})
    # the first Studio's speaker: one full block, now a real box with a real driver
    one("studio_speaker", driver(8, 9.2, 5.5, .9, 5) + horn(2.6, 1, 13.4, 3.4, .7, 3) + baffle(.7, .7, 15.3, 15.3, .9, [(8, 9.2, 5.5), (2.6, 1, 13.4, 3.4)]) + box(.15, .15, .15, 15.85, 15.85, 15.85))
    # the switch: an object of its own because it has two states
    v = {}
    for on in (1, 0):
        t = "on" if on else "off"
        tex = {}
        o = [piece(el(6, 5, 15.4, 10, 11, 16, "plastic", north="switch_" + t), (0, 0, 0), tex), piece(el(7.4, 7.6 if on else 7, 14.6, 8.6, 9 if on else 8.4, 15.4, "white"), (0, 0, 0), tex)]
        w(R + f"models/block/studio_switch_{t}.json", {"parent": "minecraft:block/block", "textures": dict({"t" + str(i): T(q) for i, q in enumerate(tex)}, particle=T("plastic")), "elements": o})
        for f, y in TURN:
            v[f"facing={f},powered={'true' if on else 'false'}"] = dict({"model": T("studio_switch_" + t)}, **({"y": y} if y else {}))
    w(R + "blockstates/studio_switch.json", {"variants": v})
    w(R + "items/studio_switch.json", {"model": {"type": "minecraft:model", "model": T("studio_switch_on")}})
    MADE["studio_switch"] = "Studio Light Switch"


def main():
    textures()
    props()
    cables()
    mirrors()
    doors()
    mesh_and_desk()
    os.makedirs("src/main/resources/data/backrooms", exist_ok=True)
    w("src/main/resources/data/backrooms/studio_props.json", PROPS)
    lang = json.load(open(R + "lang/en_us.json"))
    for n, t in MADE.items():
        lang["block.backrooms." + n] = t
    open(R + "lang/en_us.json", "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
    for p in ("wither_immune", "dragon_immune"):
        path = f"src/main/resources/data/minecraft/tags/block/{p}.json"
        d = json.load(open(path))
        d["values"] += ["backrooms:" + n for n in MADE if "backrooms:" + n not in d["values"]]
        open(path, "w").write(json.dumps(d, indent=1))
    print(len(MADE), "blocks,", len(PROPS), "props, most parts", max(len(p["parts"]) for p in PROPS))


if __name__ == "__main__":
    main()
