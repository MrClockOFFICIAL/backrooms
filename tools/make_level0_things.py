#!/usr/bin/env python3
"""Level 0's fittings, lights, appliances and furniture, built again from their real parts (28 Dec: "Redo ... some of the appliances"): outlets, light
switches, thermostats, the intercom speaker, the ceiling panels and the hanging tube, the water cooler, wall TV, washing machine and radiator, and the
stacking chair, office chair, folding table, desk, filing cabinet and floor lamp. Every one is old: yellowed plastic, chipped enamel, rust, grime.

It writes over the simpler models of make_fixtures.py, make_intercom.py, make_level0_lights.py, make_level0_hanging_tube.py, make_level0_props.py and
make_level0_home.py (blockstates, names and sounds stay theirs), so run it after them:

    PYTHONPATH=tools python3 tools/make_level0_things.py
"""
import json
import math
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

import make_mill13 as M
import make_mill_objects as K
from make_mill13 import BOLD, R, clouds, flat, metal, noise, over
from make_mill_objects import B, C, D, bent, rod

rng = np.random.default_rng(2812)
M.rng = K.rng = M.P.rng = rng
OUT = R + "textures/block/level0/"
os.makedirs(OUT, exist_ok=True)
FONT = lambda s: ImageFont.truetype(BOLD, s)


def save(name, a):
    a = a if isinstance(a, Image.Image) else Image.fromarray(np.asarray(a, float).clip(0, 255).astype("uint8"))
    a.save(OUT + name + ".png", optimize=True)


def img(a): return Image.fromarray(np.asarray(a, float).clip(0, 255).astype("uint8"))


def grime(a, k=.4, col=(92, 74, 46), blobs=4):
    """Dirt in the hollows and along the edges."""
    a = np.asarray(a, float)
    n, m = a.shape[:2]
    y, x = np.mgrid[0:n, 0:m]
    edge = np.clip(1 - np.minimum(np.minimum(x, m - 1 - x) / m, np.minimum(y, n - 1 - y) / n) * 11, 0, 1)
    c = np.asarray(Image.fromarray((clouds(64, blobs) * 255).astype("uint8")).resize((m, n), Image.BICUBIC), float) / 255
    return over(a, np.clip(np.clip(c * 1.7 - .75, 0, 1) * k + edge * k * .8 * c * 1.4, 0, 1), col)


def big(fn, w, h, s=4):
    """A picture drawn at four times the size and brought down smooth."""
    im = Image.new("RGB", (w * s, h * s))
    fn(ImageDraw.Draw(im), s)
    return np.asarray(im.resize((w, h), Image.LANCZOS), float)


# ------------------------------------------------------------------------------------------------ materials, 64 pixels to a block
def materials():
    for n, c, wear, dust in (("steel", (150, 152, 150), .14, .2), ("chrome", (178, 182, 184), .1, .14), ("dark", (48, 48, 50), .16, .2), ("black", (27, 27, 29), .06, .16), ("grey", (128, 136, 128), .3, .18),
                             ("olive", (112, 116, 90), .32, .18), ("enamel", (212, 208, 192), .2, .22), ("brass", (150, 120, 62), .16, .2), ("rad", (206, 200, 180), .4, .24), ("white_paint", (220, 218, 206), .18, .16)):
        save(n, metal(c, 64, wear, dust, False))
    for n, c in (("ivory", (244, 238, 216)), ("ivory_dark", (214, 206, 180)), ("beige", (222, 214, 188)), ("shell", (188, 104, 52)), ("shell_dark", (146, 78, 40)), ("lid", (172, 172, 162))):
        save(n, grime(flat(c, 64, .05, 4), .3))
    y, x = np.mgrid[0:64, 0:64]
    f = flat((66, 80, 104), 64, .16, 4) * (1 - .2 * ((x + y) % 2) - .1 * ((x // 2 + y // 2) % 2))[..., None]
    f = over(f, np.clip(clouds(64, 4) * 1.8 - .8, 0, 1) * .45, (44, 42, 42))
    save("fabric", f)
    t = clouds(64, 5)
    f = over(over(f, (t > .69) * 1., (38, 34, 34)), (t > .72) * 1., (184, 160, 96))                      # the foam showing through
    save("fabric_torn", f)
    # a wood-print laminate with a cup ring and scratches, and its dark edge band
    g = np.asarray(Image.fromarray((noise(64, 5) * 255).astype("uint8")).resize((128, 128), Image.BICUBIC), float) / 255
    y, x = np.mgrid[0:128, 0:128]
    grain = np.sin((y + g * 26 + 3 * np.sin(x / 30)) * .62) * .5 + np.sin((y + g * 40) * 1.9) * .25
    a = np.array([176, 138, 88]) * (1 + grain * .10 + rng.normal(0, .02, (128, 128)))[..., None]
    r = np.hypot(x - 84, y - 46)
    a = over(a, np.clip(1 - np.abs(r - 14) / 1.8, 0, 1) * .5, (86, 58, 34))
    im = img(a)
    d = ImageDraw.Draw(im)
    for _ in range(9):
        p, q, an, ln = *rng.uniform(0, 128, 2), rng.normal(.3, .5), rng.uniform(8, 34)
        d.line([(p, q), (p + ln * math.cos(an), q + ln * math.sin(an))], fill=(206, 176, 128) if rng.random() < .6 else (112, 82, 50))
    save("laminate", grime(im, .3))
    save("band", grime(flat((78, 56, 38), 64, .1, 4), .3, (150, 140, 120)))
    save("rubber", over(flat((34, 32, 32), 64, .12, 4), np.clip(clouds(64, 5) * 1.6 - .7, 0, 1) * .4, (112, 102, 88)))
    # pleated cloth, scorched where the bulb is nearest, and the same lit from inside
    y, x = np.mgrid[0:64, 0:64]
    pl = .80 + .24 * np.abs(np.sin(x * np.pi / 8)) ** .6
    a = flat((214, 194, 150), 64, .06, 4) * pl[..., None]
    save("pleat", over(a, np.clip(clouds(64, 4) * 1.7 - .9, 0, 1) * .5, (126, 92, 48)))
    tr = np.zeros((64, 64, 4))
    tr[..., :3] = flat((96, 158, 188), 64, .05, 4)
    tr[..., 3] = 150
    tr[::11, :, :3] *= 1.25
    tr[1::11, :, :3] *= .8
    save("water_glass", tr)
    save("tube_on", np.ones((16, 16, 3)) * (252, 253, 244))
    e = np.ones((64, 64, 3)) * (252, 253, 244)
    for k in range(9): e[:, k] = e[:, 63 - k] = np.array([112, 104, 96.]) + (np.array([252, 253, 244]) - (112, 104, 96)) * (k / 9)
    save("tube_end", e)                                                                                      # a tube goes black at its ends as it dies
    ch = Image.new("RGBA", (32, 128), (0, 0, 0, 0))
    d = ImageDraw.Draw(ch)
    for k in range(5): d.ellipse([9, k * 26 - 2, 22, k * 26 + 21], outline=(126, 124, 118, 255), width=4)
    for k in range(5): d.rectangle([14, k * 26 + 17, 17, k * 26 + 28], fill=(92, 88, 82, 255))
    save("chain", ch)


# ------------------------------------------------------------------------------------------------ pictures that go on their faces
def screw(d, s, x, y, r, a=.6):
    d.ellipse([(x - r - 1) * s, (y - r - 1) * s, (x + r + 1) * s, (y + r + 1) * s], fill=(120, 106, 74))
    d.ellipse([(x - r) * s, (y - r) * s, (x + r) * s, (y + r) * s], fill=(168, 164, 152))
    d.line([((x - r * .8 * math.cos(a)) * s, (y - r * .8 * math.sin(a)) * s), ((x + r * .8 * math.cos(a)) * s, (y + r * .8 * math.sin(a)) * s)], fill=(58, 52, 44), width=int(1.6 * s))


def pictures():
    # the face of one receptacle: two slots and the round-bottomed ground, each with its lip and its dark; one of them has burnt
    for name, burnt in (("socket", 0),):
        def sock(d, s):
            d.rectangle([0, 0, 96 * s, 80 * s], fill=(226, 214, 176))
            for x, h in ((28, 30), (64, 24)):
                d.rectangle([(x - 2) * s, (14) * s, (x + 10) * s, (18 + h) * s], fill=(188, 172, 128))
                d.rectangle([x * s, 16 * s, (x + 7) * s, (16 + h) * s], fill=(18, 15, 13))
                d.rectangle([(x + 1) * s, (h - 2) * s, (x + 4) * s, (14 + h) * s], fill=(126, 96, 50))          # the brass inside
            d.pieslice([37 * s, 46 * s, 60 * s, 70 * s], 0, 180, fill=(18, 15, 13)); d.rectangle([37 * s, 50 * s, 60 * s, 59 * s], fill=(18, 15, 13))
        a = grime(big(sock, 96, 80), .4)
        if burnt:
            y, x = np.mgrid[0:80, 0:96]
            a = over(a, np.clip(1.15 - np.hypot(x - 32, y - 26) / 40, 0, 1) ** 1.3 * .85, (26, 18, 14))
        save(name, a)

    def plate(d, s):
        d.rectangle([0, 0, 96 * s, 152 * s], fill=(224, 212, 174))
        d.rectangle([5 * s, 5 * s, 91 * s, 147 * s], outline=(238, 230, 200), width=2 * s)
        d.line([(5 * s, 147 * s), (91 * s, 147 * s), (91 * s, 5 * s)], fill=(182, 166, 122), width=2 * s)
    p = big(plate, 96, 152)
    save("plate", grime(p, .5))
    # thumbs have been at this one, all round the lever
    y, x = np.mgrid[0:152, 0:96]
    q = over(grime(p, .45), np.clip(1.2 - np.hypot((x - 48) / 40, (y - 78) / 50) + (np.asarray(Image.fromarray((clouds(64, 6) * 255).astype("uint8")).resize((96, 152)), float) / 255 - .5) * .9, 0, 1) * .34, (84, 64, 40))
    im = img(q); d = ImageDraw.Draw(im)
    d.rectangle([37, 53, 58, 99], fill=(150, 134, 96)); d.rectangle([39, 55, 57, 97], fill=(30, 25, 20))
    save("switch_plate", im)

    # the thermostats: a wide old plastic body, its screen, buttons, a row of vents
    def digits(d, s, text, x, y, w, h, t, col):
        seg = {"7": "abc", "2": "abged", "M": "", "O": "abcdef"}
        for ch in text:
            if ch == "M":
                d.line([(x * s, (y + h) * s), (x * s, y * s), ((x + w / 2) * s, (y + h * .5) * s), ((x + w) * s, y * s), ((x + w) * s, (y + h) * s)], fill=col, width=t * s, joint="curve")
            else:
                pts = {"a": (x, y, x + w, y), "b": (x + w, y, x + w, y + h / 2), "c": (x + w, y + h / 2, x + w, y + h), "d": (x, y + h, x + w, y + h), "e": (x, y + h / 2, x, y + h), "f": (x, y, x, y + h / 2), "g": (x, y + h / 2, x + w, y + h / 2)}
                for k in seg[ch]:
                    a = pts[k]; d.line([(a[0] * s, a[1] * s), (a[2] * s, a[3] * s)], fill=col, width=t * s)
            x += w * 1.55
        return x

    for name, text in (("screen", "72"), ("screen_momo", "MOMO")):
        def lcd(d, s):
            d.rectangle([0, 0, 160 * s, 68 * s], fill=(142, 158, 112))
            for dx, col in ((2, (122, 138, 96)), (0, (28, 36, 24))):
                if text == "72":
                    x = digits(d, s, text, 52 + dx, 14 + dx, 22, 38, 5, col); d.ellipse([(x - 6 + dx) * s, (12 + dx) * s, (x + 2 + dx) * s, (20 + dx) * s], outline=col, width=2 * s)
                    d.text(((8 + dx) * s, (50 + dx) * s), "SET 72", font=FONT(9 * s), fill=col); d.text(((8 + dx) * s, (8 + dx) * s), "HOLD", font=FONT(8 * s), fill=col)
                else: digits(d, s, text, 12 + dx, 13 + dx, 23, 42, 5, col)
        a = big(lcd, 160, 68); y, x = np.mgrid[0:68, 0:160]
        a = a * (1 - .28 * np.clip(1 - np.minimum(y, x) / 9, 0, 1))[..., None]                                 # the shadow of the bezel
        a[(x + y * 1.6 > 176) & (x + y * 1.6 < 196)] *= 1.09
        save(name, a)
    im = img(grime(flat((206, 192, 152), 128, .04, 4)[:104], .45)); d = ImageDraw.Draw(im)
    for k in range(7): d.line([(38 + k * 8, 6), (38 + k * 8, 15)], fill=(120, 106, 74), width=3); d.line([(40 + k * 8, 6), (40 + k * 8, 15)], fill=(228, 218, 184))
    for k, t in enumerate(("COOL", "OFF", "HEAT")): d.text((28 + k * 36, 96), t, font=FONT(8), fill=(92, 78, 54), anchor="mm")
    save("thermo", im)

    # a PA speaker's cloth, sagging, behind its slats
    y, x = np.mgrid[0:96, 0:128]
    a = flat((92, 82, 64), 128, .1, 4)[:96] * (.86 + .2 * ((x + y) % 3 > 0))[..., None]
    a *= (1.1 - .5 * np.clip(1 - np.abs(np.hypot(x - 64, y - 48) - 34) / 10, 0, 1))[..., None]                    # the cone showing through it
    save("speaker_cloth", grime(a, .4, (40, 32, 24)))

    # fronts: the dials of the washing machine, the drawers' labels, the cooler's badge
    im = img(grime(flat((206, 204, 192), 128, .03, 4)[:32], .4)); d = ImageDraw.Draw(im)
    for x0, words in ((8, ("COTTONS", "RINSE", "SPIN")), (62, ("COLD", "WARM", "HOT"))):
        for k, t in enumerate(words): d.text((x0 + 22, 6 + k * 8), t, font=FONT(7), fill=(70, 78, 92))
        for k in range(12): q = k * math.pi / 6; d.point((x0 + 10 + 9 * math.cos(q), 15 + 9 * math.sin(q)), fill=(60, 60, 64))
    d.ellipse([112, 11, 119, 18], fill=(110, 34, 26)); save("wash_panel", im)
    y, x = np.mgrid[0:128, 0:128]; r = np.hypot(x - 63.5, y - 63.5)
    a = np.ones((128, 128, 3)) * (30, 34, 38); t = np.arctan2(y - 63.5, x - 63.5)
    a[(np.sin(t * 9 + r * .35) > .72) & (r > 20)] = (58, 62, 64)                                                # the drum's ribs and holes, through the glass
    a[((x % 8) < 2) & ((y % 8) < 2) & (r > 18)] = (12, 13, 15)
    wash = clouds(128, 5); a = over(a, ((y > 78 + 10 * np.sin(x / 11.)) * (.45 + .5 * wash)), (116, 60, 58)); a = over(a, (y > 92 + 8 * np.sin(x / 7. + 1)) * (.5 + .4 * wash), (170, 164, 146))
    a = over(a, np.clip(1 - np.abs(r - 44 + (x - y) * .05) / 5, 0, 1) * ((x + y) < 104) * .55, (196, 208, 212)); save("wash_glass", a)
    for k, t in enumerate(("A - F", "G - M", "N - S", "?")):
        im = img(grime(flat((226, 218, 192), 64, .04, 3)[:24], .35)); d = ImageDraw.Draw(im); d.text((32, 12), t, font=FONT(15), fill=(48, 44, 52), anchor="mm"); save(f"label_{k}", im)
    # static, eight pictures of it, with the tube's curve and a bar rolling down
    fr = []
    for k in range(8):
        y, x = np.mgrid[0:72, 0:96]; g = rng.random((72, 96)) * .8 + .12
        g = np.where(rng.random((72, 1)) < .06, g * .5 + .5, g) * (1 - .35 * ((y % 2) == 1)) * (1 + .5 * np.exp(-((y - k * 9) / 6.) ** 2))
        v = np.clip(1.12 - ((x - 48) / 62.) ** 2 - ((y - 36) / 48.) ** 2, 0, 1)
        fr.append(np.stack([g * 196 * v, g * 206 * v, g * 220 * v], -1))
    save("static", np.concatenate([np.concatenate([f, np.zeros((24, 96, 3))]) for f in fr])); json.dump({"animation": {"frametime": 2}}, open(OUT + "static.png.mcmeta", "w"))
    # taps' badges and the water cooler's front: a recess with a grille to drain into
    im = img(grime(flat((204, 200, 184), 128, .04, 4), .5, (104, 84, 52), 5)); d = ImageDraw.Draw(im)
    for k in range(9): d.line([(24, 98 + k * 3), (104, 98 + k * 3)], fill=(126, 122, 108))
    save("cooler_front", im)


# ------------------------------------------------------------------------------------------------ the ceiling lights: each drawn over the ceiling tile
def ceiling():
    n = 512
    T = R + "textures/block/"
    tile = np.asarray(Image.open(T + "level0_ceiling_tile.png").convert("RGB"), float)
    y, x = np.mgrid[0:n, 0:n] + .5
    up = lambda a: np.asarray(Image.fromarray((a * 255).astype("uint8")).resize((n, n), Image.BICUBIC), float) / 255
    dirt, fine = up(clouds(128, 4)), up(clouds(128, 9))
    paint = flat((214, 212, 200), n, .02, 6)
    inset = lambda m: np.minimum(np.minimum(x, n - x), np.minimum(y, n - y)) - m
    for on in (True, False):
        tail = "" if on else "_off"
        lit = np.array([255, 255, 247.]) if on else np.array([158, 158, 148.])
        # 0: the prismatic plastic panel, its two tubes behind it, yellowed, with what has died in it lying along the bottom
        e = inset(30)
        glow = sum(np.exp(-((x - c) / 62) ** 2) for c in (166, 346)) * np.clip(np.minimum(y - 20, n - 20 - y) / 60, 0, 1) ** .5
        lens = lit * (.86 + .14 * np.clip(glow, 0, 1))[..., None] if on else lit * (.92 + .10 * glow)[..., None]
        px, py = (x % 8) / 8 - .5, (y % 8) / 8 - .5
        lens = lens * (1 - (.045 if on else .11) * (np.abs(px) + np.abs(py)) - (.03 if on else .07) * (px + py))[..., None]
        old = np.clip(1 - e / 90, 0, 1) * .55 + np.clip(dirt * 1.8 - .9, 0, 1) * .5
        lens = lens * (1 - old[..., None] * np.array([.05, .10, .30]))
        g = np.random.default_rng(5)
        im = img(lens).convert("RGBA"); d = ImageDraw.Draw(im, "RGBA")
        for _ in range(26):                                                                                   # flies
            a, b = g.uniform(44, n - 44), n - 44 - abs(g.normal(0, 60)); an, l = g.uniform(0, 3.14), g.uniform(2.5, 5.5)
            d.ellipse([a - l * .5, b - l * .5, a + l * .5, b + l * .5], fill=(66, 54, 36, 190)); d.line([(a - l * math.cos(an), b - l * math.sin(an)), (a + l * math.cos(an), b + l * math.sin(an))], fill=(66, 54, 36, 170), width=2)
        lens = np.asarray(im.convert("RGB").filter(ImageFilter.GaussianBlur(.8)), float)
        frame = paint * (1 - .34 * np.clip(fine * 1.9 - 1.0, 0, 1))[..., None]
        out = np.where((e > 0)[..., None], lens, frame)
        out = out * (1 - .55 * np.exp(-(e / 2.6) ** 2) - .35 * np.exp(-(inset(3) / 2.5) ** 2))[..., None]
        rust = np.clip(fine * 3 - 2.05, 0, 1) * (e < 0); out = over(out, rust * .8, (124, 78, 44))
        save("../level0_light" + tail, out)
        # 1: an open square tray with four bare tubes; 2: a round downlight, ribbed glass in a ring; 3: a long slot
        e = inset(40); tray = np.array([222, 222, 212.] if on else [160, 160, 150.]) * (1 - .16 * np.clip(dirt * 1.7 - .7, 0, 1) - .12 * np.clip(1 - e / 46, 0, 1))[..., None]
        out = np.where((e > 0)[..., None], tray, tile)
        for c in (110, 207, 305, 402):
            k = (np.abs(x - c) < 22) & (inset(56) > 0); out[k] *= .80                                        # each tube's own dark behind it
            k = (np.abs(x - c) < 13) & (inset(62) > 0); u = (x[k] - c) / 13
            t = lit * (.90 + .10 * np.sqrt(1 - u ** 2))[:, None]; ends = np.clip(1 - inset(62)[k] / 34, 0, 1)[:, None] * (.75 if c == 305 else .4); out[k] = t * (1 - ends) + np.array([96, 86, 76]) * ends
            for v in (62, n - 62): k = (np.abs(x - c) < 19) & (np.abs(y - v) < 9); out[k] = (198, 196, 184)
        out *= (1 - .6 * np.exp(-(e / 3) ** 2))[..., None]; save("../level0_light_s1" + tail, out); cut("s1" + tail, out, e > 0)
        r = np.hypot(x - n / 2, y - n / 2); t = np.arctan2(y - n / 2, x - n / 2)
        glass = lit * (1 - .10 * (r / 150) ** 2 - (.04 if on else .10) * (np.sin(r * .55) > .3))[..., None]; glass = glass * (1 - np.clip(dirt * 1.7 - .8, 0, 1)[..., None] * np.array([.06, .12, .3]))
        ring = np.array([206, 204, 192]) * (1 + .13 * np.cos(t - 4) * np.clip((r - 150) / 20, 0, 1))[..., None]
        out = np.where((r < 182)[..., None], ring, tile); out = np.where((r < 150)[..., None], glass, out)
        out *= (1 - .5 * np.exp(-((r - 150) / 3) ** 2) - .45 * np.exp(-((r - 183) / 4) ** 2))[..., None]; save("../level0_light_s2" + tail, out); cut("s2" + tail, out, r < 183)
        w, l = np.abs(y - n / 2), np.minimum(x, n - x); out = tile.copy()
        k = (w < 48) & (l > 20); out[k] = (np.array([84, 82, 76]) * (1 + .2 * (fine[k][:, None] - .5)))
        k = (w < 24) & (l > 38); out[k] = lit * (1 - .12 * (w[k] / 24) ** 2 - .05 * ((x[k] % 14) < 2))[:, None]
        out *= (1 - .5 * np.exp(-((w - 48) / 3) ** 2) * (l > 20) - .5 * np.exp(-((l - 20) / 3) ** 2) * (w < 48))[..., None]; save("../level0_light_s3" + tail, out); cut("s3" + tail, out, (w < 48) & (l > 20))


def cut(name, a, m):
    """The light alone, with nothing round it."""
    save("lamp_" + name, Image.fromarray(np.dstack([a.clip(0, 255), m * 255.]).astype("uint8"), "RGBA"))


def cube(tex):
    return {"from": [0, 0, 0], "to": [16, 16, 16], "shade_direction_override": "up", "faces": {k: {"uv": [0, 0, 16, 16], "texture": "#" + tex, "cullface": k} for k in ("down", "up", "north", "south", "west", "east")}}


def lip(x0, z0, x1, z1, y, t="white_paint", glow=0):
    """Something standing down out of the ceiling."""
    e = B(x0, y, z0, x1, 0, z1, t, "u"); e["shade_direction_override"] = "up"
    if glow: e["light_emission"] = glow
    return e


def light(style, on):
    e, g = [cube("face")], 15 if on else 0
    if style:
        e[0].pop("shade_direction_override"); q = D("d", 0, 0, 16, 16, -.02, "face", (0, 0, 16, 16)); q["shade_direction_override"] = "up"
        for f in q["faces"].values(): f["texture"] = "#lamp"
        for f in e[0]["faces"].values(): f["texture"] = "#tile"
        e.append(q)
    if style == 0:
        e += [lip(.1, .1, 15.9, .8, -.35), lip(.1, 15.2, 15.9, 15.9, -.35), lip(.1, .8, .8, 15.2, -.35), lip(15.2, .8, 15.9, 15.2, -.35)]
        e += [lip(3.4, .3, 4.4, 1.3, -.5, "steel"), lip(11.6, .3, 12.6, 1.3, -.5, "steel")]                      # the two catches it hangs open by
    elif style == 1:
        e += [lip(1, 1, 15, 1.4, -.5), lip(1, 14.6, 15, 15, -.5), lip(1, 1.4, 1.4, 14.6, -.5), lip(14.6, 1.4, 15, 14.6, -.5)]
        for c in (3.44, 6.47, 9.53, 12.56): e += [lip(c - .4, 2.2, c + .4, 13.8, -.3, "tube_on" if on else "lid", g), lip(c - .22, 2.2, c + .22, 13.8, -.46, "tube_on" if on else "lid", g), lip(c - .6, 1.7, c + .6, 2.2, -.7), lip(c - .6, 13.8, c + .6, 14.3, -.7)]
    elif style == 2:
        for k in range(16):                                                                                  # the ring, in sixteen short pieces
            a = k * math.tau / 16; r = 5.2; q = lip(8 - .45, 8 - 1.06, 8 + .45, 8 + 1.06, -.45); q["rotation"] = {"origin": [8, 0, 8], "axis": "y", "angle": 0}
            q["from"][0] += r; q["to"][0] += r; q["rotation"] = {"origin": [8, 0, 8], "x": 0, "y": round(math.degrees(a) - (360 if a > math.pi else 0), 2), "z": 0}; e.append(q)
    else:
        e += [lip(.6, 6.5, 15.4, 6.9, -.5, "dark"), lip(.6, 9.1, 15.4, 9.5, -.5, "dark"), lip(.6, 6.9, 1.1, 9.1, -.5, "dark"), lip(14.9, 6.9, 15.4, 9.1, -.5, "dark")]
    return e


ANGLES = [0, 22.5, -22.5, 45, -45]


def hanging(angle):
    """A steel batten and its one tube on two chains, one of them slipped; the flex trails up beside it."""
    s, c, mid = math.sin(math.radians(angle)), math.cos(math.radians(angle)), 11.4 - abs(math.sin(math.radians(angle))) * 2.4
    turn = {"origin": [8, mid, 8], "axis": "z", "angle": angle}
    e = [B(.6, mid + .3, 6.9, 15.4, mid + 1.5, 9.1, "white_paint"), B(1, mid + 1.5, 7.3, 15, mid + 1.9, 8.7, "white_paint", "d"),
         B(1, mid - 1.3, 7.3, 1.6, mid + .3, 8.7, "ivory"), B(14.4, mid - 1.3, 7.3, 15, mid + .3, 8.7, "ivory")]
    tube = C("x", mid - .65, 8, .5, "tube_on", 2.6, 13.4, 8, ends="") + C("x", mid - .65, 8, .5, "tube_end", 1.6, 2.6, 8, ends="") + C("x", mid - .65, 8, .5, "tube_end", 13.4, 14.4, 8, ends="")
    for q in tube: q["light_emission"] = 15; q["shade_direction_override"] = "up"
    for k, q in enumerate(tube[4:]):
        for f in q["faces"].values(): f["uv"] = [0, 0, 3, 16] if k < 4 else [13, 0, 16, 16]
    e = turned(e + tube, matrix(0, 0, angle), (8, mid, 8))
    for x in (-5.4, 5.4):
        ax, ay = 8 + x * c - 1.9 * s, mid + x * s + 1.9 * c
        for p, q in (((ax - .5, 0), 0), ((0, 0), 1)):
            h = max(.3, 16 - ay); uv = (0, 0, 16, min(16, h * 1.6))
            e.append(D("s", ax - .5, ay, ax + .5, 16, 8, "chain", uv, True) if q == 0 else D("e", 7.5, ay, 8.5, 16, ax, "chain", uv, True))
    e += bent([(8 + 1.2 * c, mid + 1.9, 8.2), (8.8, min(15, mid + 3.2), 8.9), (9.6, 16, 8.4)], .16, "black", 4)
    return e


# ------------------------------------------------------------------------------------------------ turning whole things about
def matrix(x, y, z):
    a, b, c = (math.radians(v) for v in (x, y, z))
    X = np.array([[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]])
    Y = np.array([[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]])
    Z = np.array([[math.cos(c), -math.sin(c), 0], [math.sin(c), math.cos(c), 0], [0, 0, 1]])
    return Z @ Y @ X


def angles(m):
    y = math.asin(max(-1, min(1, -m[2, 0])))
    if abs(math.cos(y)) > 1e-6: return [math.degrees(v) for v in (math.atan2(m[2, 1], m[2, 2]), y, math.atan2(m[1, 0], m[0, 0]))]
    return [math.degrees(math.atan2(-m[1, 2], m[1, 1])), math.degrees(y), 0.]


def turned(els, m, about, shift=(0, 0, 0)):
    """The same parts, turned as one and moved: each keeps its shape and is given the turn that puts it there."""
    out, about, shift = [], np.array(about, float), np.array(shift, float)
    for e in els:
        e = json.loads(json.dumps(e)); f, t = np.array(e["from"], float), np.array(e["to"], float); r = e.get("rotation"); mid = (f + t) / 2; own = np.eye(3)
        if r:
            own = matrix(*[r.get("angle", 0) if r.get("axis") == k else r.get(k, 0) if "axis" not in r else 0 for k in "xyz"]); o = np.array(r["origin"], float); mid = own @ (mid - o) + o
        mid = m @ (mid - about) + about + shift; a = angles(m @ own); h = (t - f) / 2
        e["from"], e["to"] = [round(float(v), 3) for v in mid - h], [round(float(v), 3) for v in mid + h]; e.pop("rotation", None)
        if max(map(abs, a)) > .01: e["rotation"] = {"origin": [round(float(v), 3) for v in mid], **{k: round(v, 3) for k, v in zip("xyz", a)}}
        for q in e["faces"].values(): q.pop("cullface", None)
        out.append(e)
    return out


def tilted(els, about, x=0, y=0, z=0): return turned(els, matrix(x, y, z), about)


# ------------------------------------------------------------------------------------------------ on the walls (the wall is at z 16; they face north)
def head(x, y, z, r=.2): return C("z", x, y, r, "steel", z - .12, z, 8, ends="a")


def outlet(shake=None):
    e = [B(6.4, 3.4, 15.62, 9.6, 8.6, 16, "ivory", "s"), B(6.55, 3.55, 15.45, 9.45, 8.45, 15.62, "ivory", "s"), D("n", 6.55, 3.55, 9.45, 8.45, 15.44, "plate")]
    for k, y in enumerate((7.15, 4.85)):
        e += [B(7.15, y - .62, 15.2, 8.85, y + .62, 15.45, "ivory", "s"), B(7.0, y - .42, 15.21, 9.0, y + .42, 15.45, "ivory", "s"), D("n", 7.15, y - .62, 8.85, y + .62, 15.19, "socket")]
    e += head(8, 6, 15.44, .17)
    return turned(e, matrix(0, 0, shake[0]), (8, 6, 16), (shake[1], shake[2], -.12)) if shake else e


def switch(on):
    e = [B(6.6, 2.9, 15.66, 9.4, 7.1, 16, "ivory", "s"), B(6.75, 3.05, 15.48, 9.25, 6.95, 15.66, "ivory", "s"), D("n", 6.75, 3.05, 9.25, 6.95, 15.47, "switch_plate")]
    lever = [B(7.76, 4.72, 14.35, 8.24, 5.28, 15.5, "ivory"), B(7.70, 4.66, 14.1, 8.30, 5.34, 14.5, "ivory")]
    return e + tilted(lever, (8, 5, 15.5), x=(1 if on else -1) * 24) + head(8, 6.5, 15.47, .16) + head(8, 3.5, 15.47, .16)


def thermostat(screen):
    e = [B(5.0, 5.6, 15.6, 11.0, 10.4, 16, "ivory_dark", "s"), B(5.2, 5.8, 14.7, 10.8, 10.2, 15.6, "ivory", "s"), B(5.4, 6.0, 14.45, 10.6, 10.0, 14.7, "ivory", "s"), D("n", 5.4, 6.0, 10.6, 10.0, 14.44, "thermo")]
    e += [B(6.0, 7.55, 14.28, 10.0, 7.75, 14.45, "dark", "s"), B(6.0, 9.25, 14.28, 10.0, 9.45, 14.45, "dark", "s"), B(6.0, 7.75, 14.28, 6.2, 9.25, 14.45, "dark", "s"), B(9.8, 7.75, 14.28, 10.0, 9.25, 14.45, "dark", "s"), D("n", 6.2, 7.75, 9.8, 9.25, 14.40, screen)]
    e[-1]["light_emission"] = 5
    for x in (6.6, 8, 9.4): e += [B(x - .4, 6.72, 14.2, x + .4, 7.16, 14.45, "ivory_dark", "s")]
    return e + [B(10.8, 7.2, 14.95, 10.95, 8.4, 15.25, "dark", "s")]


def speaker():
    e = [B(3, 4, 13.4, 13, 12, 16, "beige", "s"), D("n", 3.6, 4.6, 12.4, 11.4, 13.38, "speaker_cloth")]
    e += [B(2.8, 11.3, 12.7, 13.2, 12.2, 16, "beige", "s"), B(2.8, 3.8, 12.7, 13.2, 4.7, 16, "beige", "s"), B(2.8, 4.7, 12.7, 3.7, 11.3, 14, "beige", "s"), B(12.3, 4.7, 12.7, 13.2, 11.3, 14, "beige", "s")]
    for k in range(6): e += tilted([B(3.7, 5.2 + k * 1.05, 12.9, 12.3, 5.36 + k * 1.05, 13.4, "ivory_dark")], (8, 5.28 + k * 1.05, 13.15), x=-28)
    e += [B(7, 12.2, 14.4, 9, 13.6, 16, "steel", "s"), B(11.0, 4.0, 12.55, 12.0, 4.5, 12.7, "steel", "s")] + head(3.3, 11.75, 12.7) + head(12.7, 11.75, 12.7) + head(3.3, 4.25, 12.7)
    return e + bent([(8.4, 13.4, 15.2), (8.9, 14.6, 15.4), (8.6, 16, 15.7)], .17, "black", 4)


def wall_tv():
    e = [B(6, 5, 15.2, 10, 11, 16, "steel", "s"), B(2.2, 4.4, 14.2, 13.8, 11.8, 15.2, "black", ""), B(1, 3, 12.9, 15, 13, 14.2, "black", "")]
    e += [B(1, 12.1, 12.3, 15, 13, 12.9, "dark", "s"), B(1, 3, 12.3, 15, 4.6, 12.9, "dark", "s"), B(1, 4.6, 12.3, 2, 12.1, 12.9, "dark", "s"), B(14, 4.6, 12.3, 15, 12.1, 12.9, "dark", "s")]
    e += [D("n", 2, 4.6, 14, 12.1, 12.75, "static", (0, 0, 16, 12))]
    e[-1]["light_emission"] = 11
    for k in range(9): e.append(B(2.2 + k * .5, 3.4, 12.22, 2.45 + k * .5, 4.2, 12.3, "black", "s"))
    for x in (9.4, 10.4, 11.4): e.append(B(x, 3.6, 12.15, x + .6, 4.0, 12.3, "steel", "s"))
    q = B(13.2, 3.65, 12.2, 13.5, 3.95, 12.3, "shell", "s"); q["light_emission"] = 12
    return e + [q] + bent([(11, 4.4, 15.4), (11.6, 2, 15.6), (11.3, 0, 15.7)], .18, "black", 4)


# ------------------------------------------------------------------------------------------------ appliances
def cooler():
    e = [B(3.2, .6, 3.4, 12.8, 10.6, 12.8, "enamel", ""), D("n", 3.2, .6, 12.8, 10.6, 3.38, "cooler_front"), B(3, 0, 3.2, 13, .6, 13, "dark"), B(3, 10.6, 3.0, 13, 11.3, 13, "lid")]
    e += [B(4.4, 6.0, 3.3, 11.6, 6.3, 3.4, "dark", "s"), B(4.2, 2.2, 1.9, 11.8, 2.8, 3.4, "lid", "s")] + [B(4.6 + k * .75, 2.8, 2.1, 4.95 + k * .75, 2.95, 3.4, "dark", "s") for k in range(9)]
    for x, t in ((6.2, "shell"), (9.8, "fabric")):                                                            # hot and cold
        e += C("z", x, 7.6, .55, "chrome", 2.2, 3.4, 8, ends="a") + [B(x - .3, 6.5, 2.3, x + .3, 7.4, 2.9, "chrome"), B(x - .55, 8.0, 1.6, x + .55, 8.4, 3.0, t)]
    e += C("y", 8, 7.9, 2.2, "lid", 11.3, 11.9, 8, ends="b")
    for y0, y1, r in ((11.8, 12.4, 2.2), (12.4, 13.2, 3.2), (13.2, 14.6, 4.1), (14.7, 16.4, 4.1), (16.5, 18.2, 4.1), (18.3, 19.8, 4.1), (19.8, 20.5, 3.6)): e += C("y", 8, 7.9, r, "water_glass", y0, y1, 8, ends="b" if y1 > 19.8 else "")
    e += C("x", 7.6, 6.2, 1.0, "white_paint", 12.8, 14.0, 8, ends="b")[:0] + C("y", 13.7, 6.4, .8, "ivory", 5.4, 10.4, 8) + [B(12.8, 8.8, 5.8, 13.6, 9.3, 7.0, "dark")]       # the tube of paper cups on its side
    return e


def washer():
    e = [B(1, .8, 2.4, 15, 14.4, 15, "enamel", "s"), B(1, .8, 15, 15, 14.4, 15.1, "enamel", "n"), B(.8, 14.4, 2.0, 15.2, 15, 15.2, "white_paint"), B(1, 11.6, 2.0, 15, 14.4, 2.4, "enamel", "s"), D("n", 1.2, 11.7, 14.8, 14.3, 1.98, "wash_panel")]
    for x, z in ((2, 3.4), (14, 3.4), (2, 14), (14, 14)): e += C("y", x, z, .6, "rubber", 0, .8, 8)
    e += C("z", 12.89, 13.08, .72, "chrome", 1.3, 2.0, 8, ends="a") + C("z", 7.15, 13.08, .72, "chrome", 1.3, 2.0, 8, ends="a") + [B(12.75, 13.05, 1.1, 13.03, 13.75, 1.3, "dark"), B(6.45, 12.94, 1.1, 7.15, 13.22, 1.3, "dark")]
    e += C("z", 8, 6.3, 4.6, "chrome", 1.7, 2.4, 16, ends="a") + C("z", 8, 6.3, 4.0, "rubber", 1.62, 1.72, 16, ends="a") + C("z", 8, 6.3, 3.5, "black", 1.2, 1.64, 16, ends="a")
    e += [D("n", 5.0, 3.3, 11.0, 9.3, 1.02, "wash_glass"), B(12.0, 5.5, 1.1, 12.9, 7.1, 1.8, "chrome"), B(3.2, 5.2, 1.5, 3.9, 7.4, 2.4, "steel")]
    e += [B(11.0, 1.2, 2.25, 14.0, 2.8, 2.4, "ivory_dark", "s")] + bent([(4, 12, 15.2), (4, 9, 15.7), (4.6, 3, 15.6), (4.2, 0, 15.7)], .4, "rubber", 8)
    return e


def radiator():
    e = []
    for k in range(9):                                                                                         # cast in sections, two columns each, joined top and bottom
        x = 1.5 + k * 1.62
        for z in (11.9, 14.1): e += C("y", x, z, .62, "rad", 3.2, 13.6, 4, ends="")
        e += [B(x - .72, 13.2, 11.1, x + .72, 14.3, 14.9, "rad"), B(x - .5, 14.3, 11.6, x + .5, 14.8, 14.4, "rad", "d"), B(x - .72, 2.6, 11.1, x + .72, 3.7, 14.9, "rad"), B(x - .3, 8.0, 12.0, x + .3, 8.7, 14.0, "rad")]
    for x in (1.5, 14.46): e += [B(x - .5, 0, 11.4, x + .5, 2.6, 12.4, "rad"), B(x - .5, 0, 13.6, x + .5, 2.6, 14.6, "rad")]
    e += C("x", 3.2, 13, .45, "brass", 15.1, 15.7, 8) + C("y", 15.5, 13, .4, "steel", 0, 3.6, 8) + C("y", 15.5, 13, .75, "black", 3.7, 4.5, 8)
    return e + [B(4.5, 12.4, 14.9, 5.5, 13.1, 16, "steel"), B(10.9, 12.4, 14.9, 11.9, 13.1, 16, "steel")]


# ------------------------------------------------------------------------------------------------ furniture
def chair():
    """A stacking chair: a moulded shell with a lip round it, on a frame of bent chrome tube."""
    e = [B(3.0, 7.9, 3.2, 13.0, 8.5, 12.4, "shell"), B(2.5, 8.2, 3.4, 3.1, 9.2, 12.6, "shell"), B(12.9, 8.2, 3.4, 13.5, 9.2, 12.6, "shell")]
    e += tilted([B(3.0, 7.75, 2.2, 13.0, 8.3, 3.7, "shell")], (8, 8.2, 3.6), x=-28) + tilted([B(3.0, 7.9, 12.0, 13.0, 8.5, 13.8, "shell")], (8, 8.2, 12.2), x=-42)
    back = [B(2.9, 9.0, 13.0, 13.1, 17.0, 13.6, "shell"), B(2.4, 9.8, 12.5, 3.0, 16.4, 13.5, "shell"), B(13.0, 9.8, 12.5, 13.6, 16.4, 13.5, "shell"), B(3.6, 17.0, 13.0, 12.4, 17.6, 13.6, "shell"), B(6.2, 15.2, 12.96, 9.8, 16.1, 13.64, "shell_dark")]
    e += tilted(back, (8, 9, 13.3), x=11)
    for x in (3.4, 12.6):
        e += bent([(x, .3, 2.4), (x, 7.6, 3.6), (x, 7.6, 12.2), (x + (.2 if x > 8 else -.2), .3, 14.2)], .42, "chrome", 8, cap="chrome")
        e += C("y", x, 2.4, .55, "rubber", 0, .5, 8) + C("y", x + (.2 if x > 8 else -.2), 14.2, .55, "rubber", 0, .5, 8)
    return e + rod((3.4, 7.3, 5), (12.6, 7.3, 5), .32, "chrome") + rod((3.4, 7.3, 10.8), (12.6, 7.3, 10.8), .32, "chrome")


def office_chair():
    """Five legs on castors, a gas strut under its boot, a worn seat and back, arms."""
    e = []
    for k in range(5):
        a = k * math.tau / 5 + .3; x, z = 8 + 6.2 * math.cos(a), 8 + 6.2 * math.sin(a)
        e += rod((8, 2.6, 8), (x, 1.7, z), .5, "dark", 4, "b") + rod((x - .42 * math.sin(a), .72, z + .42 * math.cos(a)), (x + .42 * math.sin(a), .72, z - .42 * math.cos(a)), .72, "rubber", 8, "ab") + C("y", x, z, .2, "chrome", 1.2, 1.8, 4, ends="")
    e += C("y", 8, 8, 1.1, "dark", 1.8, 4.4, 8) + C("y", 8, 8, .7, "chrome", 4.4, 6.6, 8, ends="") + [B(5.2, 6.6, 5.2, 10.8, 7.3, 10.8, "dark")] + rod((10.6, 6.9, 7), (13.4, 6.5, 6.4), .2, "dark", 4, "b")
    e += [B(2.9, 7.3, 2.9, 13.1, 8.0, 13.1, "black"), B(2.5, 8.0, 2.7, 13.5, 9.6, 13.0, "fabric"), B(3.1, 9.6, 3.3, 12.9, 10.1, 12.6, "fabric_torn", "d")] + tilted([B(2.8, 8.0, 2.0, 13.2, 9.4, 3.4, "fabric")], (8, 9, 3.2), x=-20)
    e += tilted([B(7.1, 7.4, 13.0, 8.9, 14.0, 13.7, "dark"), B(3.2, 12.0, 12.6, 12.8, 21.4, 13.6, "black"), B(2.9, 12.3, 11.4, 13.1, 21.0, 12.7, "fabric"), B(3.7, 13.0, 11.0, 12.3, 16.2, 11.5, "fabric", "s"), B(3.6, 21.0, 11.5, 12.4, 21.7, 12.6, "fabric")], (8, 9, 13), x=7)
    for x in (1.7, 14.3): e += [B(x - .35, 8.6, 9.0, x + .35, 13.4, 10.0, "black"), B(x - .7, 13.4, 4.6, x + .7, 14.2, 11.2, "rubber"), B(min(x, 8) if x < 8 else 12.6, 8.0, 9.0, 3.4 if x < 8 else x, 8.6, 10.0, "black")]
    return e


def table():
    """A folding table: its laminate worn at the corners, a banded edge, tube legs with their locking stays."""
    e = [B(0, 11.4, 0, 16, 12.2, 16, "band", "u"), B(0, 12.2, 0, 16, 12.21, 16, "laminate", "dnsew"), B(.7, 10.7, .7, 15.3, 11.4, 1.3, "steel"), B(.7, 10.7, 14.7, 15.3, 11.4, 15.3, "steel")]
    for x, s in ((1.7, 1), (14.3, -1)):
        e += rod((x, .4, 1.6), (x, 11, 1.6), .42, "steel", 8) + rod((x, .4, 14.4), (x, 11, 14.4), .42, "steel", 8) + rod((x, 1.9, 1.6), (x, 1.9, 14.4), .34, "steel", 8) + rod((x, 6.2, 8), (x + s * 4.4, 10.9, 8), .22, "dark", 4) + rod((x, 6.2, 1.6), (x, 6.2, 14.4), .3, "steel", 8)
        for z in (1.6, 14.4): e += C("y", x, z, .58, "rubber", 0, .7, 8)
    return e


def pull(x, y, z, w=1.6): return [B(x - w, y - .1, z - .7, x + w, y + .25, z - .45, "chrome"), B(x - w, y - .1, z - .5, x - w + .3, y + .25, z, "chrome"), B(x + w - .3, y - .1, z - .5, x + w, y + .25, z, "chrome")]


def desk():
    """A steel office desk: one pedestal of three drawers, the bottom one not quite shut, a shallow one over the knees."""
    e = [B(-.5, 11.6, 0, 16.5, 12.5, 16, "band", "u"), B(-.5, 12.5, 0, 16.5, 12.51, 16, "laminate", "dnsew"), B(-.3, 11.1, .4, 16.3, 11.6, 15.8, "grey", "u")]
    e += [B(9.4, 1, 1.4, 16, 11.1, 15.4, "grey", "u"), B(9.8, 0, 2.2, 15.6, 1, 15, "dark", "u"), B(0, 0, 1.4, 1.2, 11.1, 15.4, "grey", "u"), B(1.2, 3.4, 14.4, 9.4, 11.1, 15.0, "grey", "u")]
    e += [B(9.7, 7.9, .95, 15.7, 10.8, 1.4, "grey", "s"), B(9.7, 4.8, .95, 15.7, 7.6, 1.4, "grey", "s"), B(9.7, 1.3, -.3, 15.7, 4.5, .15, "grey", ""), B(10.1, 1.5, .15, 15.3, 4.0, 1.4, "dark", "ns"), B(1.4, 9.4, 1.0, 9.2, 11.0, 1.4, "grey", "s"), B(1.4, 9.4, 1.4, 9.2, 9.7, 12, "dark", "n")]
    e += pull(12.7, 9.2, .95) + pull(12.7, 6.1, .95) + pull(12.7, 2.9, -.3) + pull(5.3, 10.1, 1.0, 1.2) + C("z", 14.9, 10.2, .28, "brass", .8, .95, 8, ends="a")
    for x, z in ((.6, 2.2), (.6, 14.6)): e += C("y", x, z, .5, "rubber", 0, .3, 4)
    return e


def cabinet():
    """Four deep drawers, each with its pull, its label and its thumb catch; the third has rolled open and its hangers show."""
    e = [B(2.5, .6, 2.0, 13.5, 20.2, 14.6, "olive", "n"), B(2.5, .6, 2.0, 13.5, 20.2, 2.02, "dark", "s"), B(2.3, 20.2, 1.4, 13.7, 20.7, 14.8, "olive"), B(2.8, 0, 2.6, 13.2, .6, 14.4, "dark", "u")]
    for k in range(4):
        y, z = 1.0 + (3 - k) * 4.8, 1.45 - (2.6 if k == 2 else 0)
        e += [B(2.8, y, z, 13.2, y + 4.5, z + .55, "olive"), B(3.2, y + .4, z - .08, 12.8, y + 4.1, z, "olive", "s")] + pull(8, y + 1.5, z - .08, 1.5)
        e += [B(6.4, y + 2.7, z - .22, 9.6, y + 3.9, z - .08, "chrome", "s"), D("n", 6.65, y + 2.85, 9.35, y + 3.75, z - .23, f"label_{k}"), B(11.2, y + 2.4, z - .3, 12.0, y + 2.9, z - .08, "chrome", "s")]
        if k == 2: e += [B(3.1, y + .3, z + .5, 3.3, y + 3.4, 2.1, "olive"), B(12.7, y + .3, z + .5, 12.9, y + 3.4, 2.1, "olive"), B(3.3, y + .3, z + .5, 12.7, y + .5, 2.1, "olive")] + [B(3.5, y + .6, z + .8 + j * .42, 12.5, y + 3.5 + .25 * (j % 2), z + .95 + j * .42, "ivory" if j % 3 else "shell") for j in range(4)]
    return e + C("z", 12.3, 19.6, .32, "brass", 1.2, 1.45, 8, ends="a")


def lamp():
    """A weighted foot, a brass stem in three lengths with collars, a pleated shade gone crooked, a pull chain."""
    e = C("y", 8, 8, 3.6, "dark", 0, .7, 16) + C("y", 8, 8, 2.6, "brass", .7, 1.2, 16, ends="b") + C("y", 8, 8, 1.1, "brass", 1.2, 2.2, 8, ends="b") + C("y", 8, 8, .42, "brass", 2.2, 21.6, 8, ends="")
    for y in (8.4, 14.8): e += C("y", 8, 8, .72, "brass", y, y + .5, 8)
    top = C("y", 8, 8, .8, "ivory", 21.2, 22.6, 8)
    bulb = C("y", 8, 8, 1.1, "tube_on", 22.6, 24.6, 8)
    for q in bulb: q["light_emission"] = 15; q["shade_direction_override"] = "up"
    n = 8
    shade = []
    for k in range(n):
        y0, y1 = 20.6 + k * .95, 20.6 + (k + 1) * .95; r = 5.0 - k * .30
        ring = C("y", 8, 8, r, "pleat", y0, y1, 16, ends="b" if k == n - 1 else "a")
        for q in ring:
            q["light_emission"] = 11
            for f in ("up", "down"):
                if f in q["faces"] and k: q["faces"][f]["texture"] = "#pleat"
            for f in ("north", "south", "east", "west"):
                if f in q["faces"]: q["faces"][f]["uv"] = [2, k * 16 / n, 6, (k + 1) * 16 / n]
            if k: q["faces"].pop("down", None)
            if k == 0: q["faces"].pop("down", None)
        shade += ring
    shade += C("y", 8, 8, 5.15, "band", 20.4, 20.75, 16, ends="") + C("y", 8, 8, 2.95, "band", 28.05, 28.35, 16, ends="") + C("y", 8, 8, .4, "brass", 28.2, 29.2, 8)
    return e + top + bulb + tilted(shade, (8, 24, 8), x=3, z=-6) + rod((9.0, 21.6, 7.2), (9.1, 17.4, 7.1), .09, "brass", 4) + C("y", 9.1, 7.1, .3, "brass", 16.8, 17.4, 4)


# ------------------------------------------------------------------------------------------------ writing them down
COUNT = {}


def put(name, e, tex=None, particle=None, display=None, ao=True, extra=None):
    for q in e: assert all(-16 <= v <= 32 for v in q["from"] + q["to"]), (name, q["from"], q["to"])
    used = sorted({f["texture"][1:] for q in e for f in q["faces"].values()})
    m = {"parent": "minecraft:block/block", "textures": {**{t: (tex or {}).get(t, "backrooms:block/level0/" + t) for t in used}}, "elements": e}
    m["textures"]["particle"] = m["textures"][particle or used[0]]
    if not ao: m["ambientocclusion"] = False
    if display: m["display"] = display
    if extra: m.update(extra)
    p = R + f"models/block/{name}.json"
    json.dump(m, open(p, "w"), indent=None, separators=(",", ":")); COUNT[name] = len(e)


SMALL = {"gui": {"rotation": [12, 158, 0], "translation": [0, 2, 0], "scale": [1.7, 1.7, 1.7]}, "fixed": {"rotation": [0, 180, 0], "scale": [1.2, 1.2, 1.2]}, "ground": {"scale": [.6, .6, .6]},
         "firstperson_righthand": {"rotation": [0, 135, 0], "scale": [.6, .6, .6]}, "thirdperson_righthand": {"rotation": [75, 180, 0], "translation": [0, 2, 0], "scale": [.5, .5, .5]}}


def main():
    materials(); pictures(); ceiling()
    put("wall_outlet", outlet(), particle="ivory", display=SMALL)
    put("wall_outlet_shake_a", outlet((3.2, .14, .06)), particle="ivory"); put("wall_outlet_shake_b", outlet((-3.4, -.12, -.08)), particle="ivory")
    for on in (1, 0): put("light_switch" + ("" if on else "_off"), switch(on), particle="ivory", display=SMALL if on else None)
    put("thermostat", thermostat("screen"), particle="ivory", display=SMALL); put("thermostat_momo", thermostat("screen_momo"), particle="ivory")
    put("intercom_speaker", speaker(), particle="beige")
    for style in range(4):
        for on in (True, False):
            n = "level0_light" + (f"_s{style}" if style else "") + ("" if on else "_off"); put(n, light(style, on), {"face": "backrooms:block/" + n, "tile": "backrooms:block/level0_ceiling_tile", "lamp": "backrooms:block/level0/lamp" + n[12:]}, particle="tile" if style else "face")
    for k, a in enumerate(ANGLES): put(f"level0_hanging_tube_t{k}", hanging(a), particle="white_paint")
    put("home_wall_tv", wall_tv(), particle="black"); put("home_water_cooler", cooler(), particle="enamel"); put("home_washing_machine", washer(), particle="enamel"); put("home_radiator", radiator(), particle="rad")
    for name, fn, p in (("chair", chair, "shell"), ("office_chair", office_chair, "fabric"), ("folding_table", table, "laminate"), ("office_desk", desk, "grey"), ("filing_cabinet", cabinet, "olive"), ("floor_lamp", lamp, "brass")):
        e = fn(); lean = 22.5 if len(name) % 2 else -22.5
        put(f"level0_{name}_standing", e, particle=p)
        put(f"level0_{name}_clipped", turned(e, matrix(0, lean, 0), (8, 0, 8), (0, 0, 7)), particle=p)                 # half into the wall behind it, at a skew
        put(f"level0_{name}_sunk", turned(e, np.eye(3), (0, 0, 0), (0, -7, 0)), particle=p)                           # half into the carpet
        put(f"level0_{name}_toppled", fallen(e, name), particle=p)
    print(len(COUNT), "models; most parts:", sorted(COUNT.items(), key=lambda q: -q[1])[:6])


def fallen(e, name):
    """Knocked over onto its front, resting on the carpet."""
    q = turned(e, matrix(-90, 0, 0), (8, 8, 8)); lo, hi = [], []
    for k in q:
        f, t = np.array(k["from"]), np.array(k["to"]); r = k.get("rotation"); m = matrix(r["x"], r["y"], r["z"]) if r else np.eye(3); c, h = (f + t) / 2, np.abs(m) @ ((t - f) / 2); lo.append(c - h); hi.append(c + h)
    lo, hi = np.min(lo, 0), np.max(hi, 0)
    return turned(q, np.eye(3), (0, 0, 0), (0, -lo[1], 8 - (lo[2] + hi[2]) / 2))


if __name__ == "__main__": main()
