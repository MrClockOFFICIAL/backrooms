#!/usr/bin/env python3
"""The End Is Near (25 Dec): the closed bookshop in Level 0. Run from the repository root:  python3 tools/make_end_shop.py

What it is built of, its signs' letters, and everything that stands in it (make_studio3.py's boxes and parts). Writes textures, models, blockstates, items, names and
data/backrooms/end_props.json. The shop has no name; every word on its papers is made up here.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(__file__))
import make_home as H
import make_studio3 as S
from make_studio3 import el, flat, move, prop, save, w

R = S.R
S.PRE, S.DIR, S.B = "es_", "es/", R + "textures/block/es/"
S.rng = np.random.default_rng(91)
H.RN = np.random.default_rng(92)
RN = np.random.default_rng(93)
os.makedirs(S.B, exist_ok=True)
S.MADE.clear()
S.PROPS.clear()
cyl, draw, base, carpet, soft, TURN = H.cyl, S.draw, H.base, H.carpet, H.soft, H.TURN
N = 64
yy, xx = np.mgrid[0:N, 0:N]
LIB = "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf"
SANS = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
GREEN, BLUE, TEAL, BACK = (126, 134, 128), (52, 66, 118), (84, 120, 136), (98, 96, 124)
WOOD, WHITE, BAND = (196, 146, 88), (226, 222, 208), (216, 172, 66)


def item(n, model): w(R + f"items/{n}.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/" + model}})


def cube(m, tex, **sides):
    if sides: w(R + f"models/block/{m}.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {"side": S.T(tex), "top": S.T(sides["top"]), "bottom": S.T(sides["bottom"])}})
    else: w(R + f"models/block/{m}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": S.T(tex)}})


def simple(n, title, *imgs, **sides):
    """A plain cube; with more than one picture the game picks between them."""
    vs = []
    for q, a in enumerate(imgs):
        t = n + (f"_{q}" if q else "")
        save(a, t)
        cube("es_" + t, t, **sides)
        vs.append({"model": "backrooms:block/es_" + t})
    w(R + f"blockstates/es_{n}.json", {"variants": {"": vs if len(vs) > 1 else vs[0]}})
    item("es_" + n, "es_" + n)
    S.MADE["es_" + n] = title


# ------------------------------------------------------------------------------------------------ carpets
def loops(c):
    a = carpet(c, 26, 7)
    a += (((yy % 4) < 1) * -5)[..., None]
    return a


def kids():
    a = loops(BLUE)
    for _ in range(26):                                                                    # tan and pale blue scraps, all square to the room, over thin scribbles
        x, y, ww, hh = int(RN.integers(0, N)), int(RN.integers(0, N)), int(RN.integers(3, 10)), int(RN.integers(3, 8))
        c = np.array([(168, 146, 112), (104, 122, 160), (30, 38, 74), (72, 88, 134)][int(RN.integers(0, 4))], float)
        for i in range(hh):
            for j in range(ww):
                p, q = (y + i) % N, (x + j) % N
                a[p, q] = a[p, q] * .35 + c * .65 + RN.normal(0, 6)
    for _ in range(22):
        x, y = int(RN.integers(0, N)), int(RN.integers(0, N))
        for k in range(int(RN.integers(6, 16))):
            a[(y + (k // 3 if x % 2 else k)) % N, (x + (k if x % 2 else k // 3)) % N] = (112, 130, 170)
    return a


def floors():
    simple("carpet", "Shop Carpet", *[loops(GREEN) for _ in range(3)])
    simple("carpet_worn", "Worn Shop Carpet", *[loops(GREEN) * (1.03 + .05 * soft(16, .5)) + 2 for _ in range(2)])
    k = [kids() for _ in range(4)]
    simple("carpet_kids", "Children's Section Carpet", *k)
    simple("carpet_trim", "Teal Carpet Strip", loops(TEAL))
    simple("carpet_back", "Purple Shop Carpet", *[loops(BACK) + ((((xx + 2 * yy) // 8) % 5 == q) * 9)[..., None] for q in (0, 2)])
    out = {}
    for kind, (a, b) in enumerate(((k[0], loops(TEAL)), (loops(TEAL), loops(GREEN)))):    # the strip's edge where it runs slantwise: a on the north-east half
        m = (xx > yy)[..., None]
        save(np.where(m, a, b), f"carpet_slant_{kind}")
        cube(f"es_carpet_slant_{kind}", f"carpet_slant_{kind}")
        for f in TURN: out[f"facing={f},kind={kind}"] = H.turned(f"es_carpet_slant_{kind}", f)
    w(R + "blockstates/es_carpet_slant.json", {"variants": out})
    item("es_carpet_slant", "es_carpet_slant_1")
    S.MADE["es_carpet_slant"] = "Slanted Carpet Edge"
    a = base((132, 130, 124), 9, 4)
    simple("concrete", "Stockroom Concrete", a, base((126, 124, 119), 9, 5))


# ------------------------------------------------------------------------------------------------ walls
def marks(k):
    """A white wall that things were pulled off: their pale or grey outlines, and the screw holes."""
    a = base(WHITE, 5, 2.5)
    if k in (0, 1):                                                                        # where slatwall was: faint bars
        x0, x1 = (8, 60) if k == 0 else (0, 48)
        for y in range(4, 62, 7): a[y:y + 4, x0:x1] *= .93
    if k == 2: a[10:58, 6:40] *= .9; a[10:58, 6:7] *= .86
    if k == 3: a[0:40, 20:23] *= .84; a[0:40, 50:53] *= .84
    for _ in range(3 + 2 * k):
        x, y = int(RN.integers(2, N - 3)), int(RN.integers(2, N - 3))
        a[y:y + 2, x:x + 2] = (92, 86, 78)
        if RN.random() < .5: a[y + 2:y + 9, x] *= .86
    return a


def lit(c, lo, hi):
    """A wall with a lamp over it: brighter toward the top."""
    k = lo + (hi - lo) * (1 - yy / N)
    return base(c, 5, 2) * k[..., None]


def slat(c=WOOD):
    a = H.boards(c, 64, 5, .9) if False else base(c, 7, 3)
    a += (np.sin(xx / 5 + np.sin(yy / 23) * 2) * 3)[..., None]
    for y in range(6, N, 13):
        a[y] *= .5; a[y + 1] *= .34; a[y - 1] *= 1.08
    return a


def walls():
    simple("wall", "Shop Wall", base(WHITE, 5, 2.5))
    simple("wall_marks", "Shop Wall with Marks", *[marks(k) for k in range(4)])
    simple("band", "Yellow Shop Wall", base(BAND, 6, 3))
    simple("band_patch", "Yellow Shop Wall, Painted Over", base((222, 214, 190), 6, 5))
    simple("soffit", "Soffit", base((232, 208, 146), 5, 2))
    simple("soffit_end", "Lit Soffit", lit((246, 214, 122), .9, 1.04))
    simple("slatwall", "Slatwall", slat())
    simple("pillar_green", "Green Pillar", base((122, 146, 92), 5, 2.5))
    simple("pillar_lavender", "Lavender Pillar", base((146, 146, 178), 5, 2.5))
    simple("breeze", "Painted Breeze Block", brick())
    save(base((232, 208, 146), 5, 2), "soffit_x")
    h = 8 * math.sqrt(2)
    slant = [el(8 - h, 0, 7.4, 8 + h, 16, 8.6, "soffit", rot=("y", 45, [8, 8, 8]))]
    tex = {}
    shut = [el(16 - 2 * k, 0, 2 * k, 16, .4, 2 * k + 2, "ceiling") for k in range(1, 8)]
    for low in (0, 1):
        els = [S.piece(e, (0, 0, 0), tex) for e in slant + (shut if low else [])]
        w(R + "models/block/es_soffit_slant" + ("_low" if low else "") + ".json", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": dict({f"t{i}": S.T(k) for i, k in enumerate(tex)}, particle=S.T("soffit")), "elements": els})
    w(R + "blockstates/es_soffit_slant.json", {"variants": {f"facing={f},low={l}": H.turned("es_soffit_slant" + ("_low" if l == "true" else ""), f) for f in TURN for l in ("true", "false")}})
    item("es_soffit_slant", "es_soffit_slant")
    S.MADE["es_soffit_slant"] = "Slanted Soffit"


def brick():
    a = base((186, 188, 182), 7, 3)
    for y in (0, 32): a[y:y + 2] *= .8
    a[0:32, 0:2] *= .8; a[32:, 32:34] *= .8
    return a


def ceiling():
    a = base((206, 204, 194), 6, 2)
    for _ in range(90): a[int(RN.integers(0, N)), int(RN.integers(0, N))] *= .72
    for v in (0, N - 1): a[v] = a[v] * .5 + 104; a[:, v] = a[:, v] * .5 + 104
    simple("ceiling", "Shop Ceiling", a)
    for on in (1, 0):                                                                      # a 2 x 4 fitting: two blocks long, its frame round the outside
        for part in (0, 1):
            t = base((206, 204, 194), 4, 1)
            im = np.zeros((N, N, 3)) + ((255, 253, 240) if on else (134, 136, 132))
            for y in range(0, N, 4): im[y] *= .965
            for x in range(0, N, 4): im[:, x] *= .965
            if on: im *= (1 - .1 * np.abs(np.sin(xx / N * math.pi * 2)))[..., None]
            else: im *= (1 - .12 * (np.abs(xx % 32 - 16) < 5))[..., None]
            t[:, 6:58] = im[:, 6:58]
            if part == 0: t[:4] = (176, 174, 166)
            else: t[-4:] = (176, 174, 166)
            t[:, 5] = t[:, 58] = (150, 148, 140)
            save(t, f"troffer_{part}" + ("" if on else "_off"))
            m = f"es_troffer_{part}" + ("" if on else "_off")
            faces = {f: {"texture": "#c", "uv": [0, 0, 16, 16]} for f in ("north", "south", "east", "west", "up")}
            faces["down"] = {"texture": "#l", "uv": [0, 0, 16, 16]}
            e = {"from": [0, 0, 0], "to": [16, 16, 16], "faces": faces}
            if on: e.update(light_emission=15, shade_direction_override="up")
            w(R + f"models/block/{m}.json", {"parent": "minecraft:block/block", "textures": {"c": S.T("ceiling"), "l": S.T(f"troffer_{part}" + ("" if on else "_off")), "particle": S.T("ceiling")}, "elements": [e]})
    w(R + "blockstates/es_troffer.json", {"variants": {f"facing={f},lit={str(l).lower()},part={p}": H.turned(f"es_troffer_{p}" + ("" if l else "_off"), f) for f in TURN for l in (True, False) for p in (0, 1)}})
    item("es_troffer", "es_troffer_0")
    S.MADE["es_troffer"] = "Shop Ceiling Light"


# ------------------------------------------------------------------------------------------------ letters
GLYPHS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789!?&.-'_"
NAMES = {"!": "exclamation", "?": "question", "&": "and", ".": "dot", "-": "dash", "'": "apostrophe", "_": "underscore"}


def rects(ch):
    """A letter as a few rectangles, in half pixels of a block (x to the right, y up)."""
    f = ImageFont.truetype(LIB, 200)
    top, bot = f.getbbox("H")[1], f.getbbox("H")[3]
    b = f.getbbox(ch)
    scale = 28 / (bot - top)
    im = Image.new("L", (400, 420), 0)
    ImageDraw.Draw(im).text((100 - b[0], 60 - top), ch, font=f, fill=255)
    wide = max(3, min(29, round((b[2] - b[0]) * scale)))
    y1 = 60 - top + max(bot, b[3])
    crop = im.crop((100, 60 if b[1] >= top else 60 - top + b[1], 100 + b[2] - b[0], 60 + (bot - top) + max(0, b[3] - bot)))
    crop = im.crop((100, 60, 100 + b[2] - b[0], 60 + max(bot, b[3]) - top))
    tall = max(1, round((max(bot, b[3]) - top) * scale))
    g = np.asarray(crop.resize((wide, tall), Image.LANCZOS)) > 120
    done, out = np.zeros_like(g), []
    for y in range(tall):
        for x in range(wide):
            if not g[y, x] or done[y, x]: continue
            x2 = x
            while x2 + 1 < wide and g[y, x2 + 1] and not done[y, x2 + 1]: x2 += 1
            y2 = y
            while y2 + 1 < tall and g[y2 + 1, x:x2 + 1].all() and not done[y2 + 1, x:x2 + 1].any(): y2 += 1
            done[y:y2 + 1, x:x2 + 1] = True
            out.append((x, 28 - y2 - 1, x2 + 1, 28 - y))
    return wide, out


def letters():
    save(base((38, 34, 32), 8, 2), "letter")
    var, lo = {}, 99
    cases = []
    for i, ch in enumerate(GLYPHS):
        wide, rs = rects(ch)
        for pose in range(6):                                                              # as it should be; a small one from some other sign; hanging crooked; lying on the floor
            s, drop = .55 if pose in (1, 5) else 1, 8 if pose > 3 else 0
            els = []
            for x1, y1, x2, y2 in rs:                                                      # facing north: seen from the north, right is west
                a, b = 8 - (x2 - wide / 2) / 2 * s, 8 - (x1 - wide / 2) / 2 * s
                c, d = (8 + (y - 14) / 2 * s + (1.4 if pose in (1, 5) else 0) - drop for y in (y1, y2))
                if pose == 3: e = {"from": [a, .05, 16 - d], "to": [b, 1.4, 16 - c]}
                else: e = {"from": [a, c, 14.2], "to": [b, d, 15.7]}
                e = {k: [round(v, 3) for v in q] for k, q in e.items()}
                e["faces"] = {f: {"texture": "#t", "uv": [0, 0, 8, 8]} for f in ("north", "south", "east", "west", "up", "down")}
                if pose == 2: e["rotation"] = {"axis": "z", "angle": -17, "origin": [8, 13, 15]}
                if pose == 3: e["rotation"] = {"axis": "y", "angle": 22.5 + 7 * (i % 5), "origin": [8, 0, 8]}
                els.append(e)
            m = f"es_letter_{i}_{pose}"
            w(R + f"models/block/{m}.json", {"parent": "minecraft:block/block", "textures": {"t": S.T("letter"), "particle": S.T("letter")}, "elements": els})
            for f in TURN: var[f"facing={f},glyph={i},pose={pose}"] = H.turned(m, f)
        cases.append({"when": str(i), "model": {"type": "minecraft:model", "model": f"backrooms:block/es_letter_{i}_0"}})
        # any letter into any other, eight out of a block of planks and a black dye to begin with
        name = ch.lower() if ch.isalnum() else NAMES[ch]
        w(f"src/main/resources/data/backrooms/recipe/sign_letter_{name}.json", {"type": "minecraft:stonecutting", "ingredient": "backrooms:sign_letter",
          "result": {"id": "backrooms:sign_letter", "count": 1, "components": {"minecraft:block_state": {"glyph": str(i)}, "minecraft:item_name": {"text": "Sign Letter " + ch}}}})
    w("src/main/resources/data/backrooms/recipe/sign_letter.json", {"type": "minecraft:crafting_shapeless", "category": "building", "ingredients": ["#minecraft:planks", "#minecraft:planks", "minecraft:black_dye"],
      "result": {"id": "backrooms:sign_letter", "count": 8}})
    w(R + "blockstates/sign_letter.json", {"variants": var})
    w(R + "blockstates/es_sign.json", {"variants": {"": {"model": "minecraft:block/air"}}})                    # (the changing sign draws itself)
    w(R + "items/sign_letter.json", {"model": {"type": "minecraft:select", "property": "minecraft:block_state", "block_state_property": "glyph", "cases": cases, "fallback": cases[0]["model"]}})
    S.MADE["sign_letter"] = "Sign Letter"


# ------------------------------------------------------------------------------------------------ pictures on things
def text(d, W, H_, lines, colour=(20, 18, 16)):
    """(words, middle x, top y, height) at 0..1, squeezed to fit."""
    for t, x, y, h in lines:
        f = ImageFont.truetype(SANS, max(8, int(h * H_)))
        b = f.getbbox(t)
        while b[2] - b[0] > W * .9:
            f = ImageFont.truetype(SANS, f.size - 2); b = f.getbbox(t)
        d.text((x * W - (b[0] + b[2]) / 2, y * H_ - b[1]), t, font=f, fill=colour)


YELLOW, PINK, PALE = (240, 220, 70), (236, 110, 160), (240, 238, 226)
PAPERS = [("sale", "For Sale Sign", None, None), ("go", "Everything Must Go Notice", PINK, ["EVERYTHING", "MUST", "GO"]), ("returns", "No Returns Notice", YELLOW, ["NO", "RETURNS"]),
          ("last", "Last Day Notice", PINK, ["LAST", "DAY"]), ("final", "All Sales Final Notice", YELLOW, ["ALL SALES", "FINAL"]), ("years", "Thank You Notice", PALE, ["THANK YOU", "FOR", "12 YEARS"]),
          ("closing", "Sorry, We're Closing Sign", PALE, ["SORRY,", "WE'RE", "CLOSING"])]


def pictures():
    save(base(WOOD, 7, 3) + (np.sin(xx / 4 + np.sin(yy / 19) * 2.2) * 4)[..., None], "wood")
    save(base((176, 126, 72), 7, 3) + (np.sin(xx / 4 + np.sin(yy / 17) * 2) * 4)[..., None], "wood_dark")
    save(base((214, 172, 118), 6, 3), "board")
    save(slat(), "slat")
    for n, c in {"black": (30, 29, 30), "steel": (140, 142, 144), "beige": (208, 200, 178), "cream": (228, 222, 204), "white": (236, 234, 228), "grey": (112, 112, 110), "tag": (246, 190, 40), "red": (170, 48, 44),
                 "blue": (56, 88, 152), "green": (86, 130, 74), "yellow": (232, 196, 70), "leaf": (96, 142, 74), "trunk": (128, 90, 56), "card": (182, 142, 94), "carddark": (156, 118, 76), "cord": (226, 224, 214),
                 "pink": (214, 120, 150), "orange": (214, 122, 48), "cork": (178, 138, 92), "rubber": (44, 43, 44), "purple": (110, 88, 140)}.items(): save(flat(c, 32, 7), n)
    draw("tagged", (246, 190, 40), lambda d, W, h: text(d, W, h, [("FOR SALE", .5, .2, .22), ("LOT 14", .5, .55, .2)]))
    def sale(d, W, h):
        d.rectangle((0, 0, W, h * .27), fill=(24, 22, 20))
        text(d, W, h, [("FOR SALE", .5, .06, .17)], YELLOW)
        text(d, W, h, [("ALL", .5, .31, .11), ("FIXTURES &", .5, .45, .13), ("EQUIPMENT", .5, .61, .13), ("ASK AT THE DESK", .5, .81, .07)])
        d.rectangle((2, 2, W - 3, h - 3), outline=(24, 22, 20), width=6)
    draw("p_sale", YELLOW, sale, (96, 128))
    for n, _, bg, ls in PAPERS[1:]:
        def f(d, W, h, ls=ls):
            k = .8 / len(ls)
            text(d, W, h, [(t, .5, .12 + k * i, k * .72) for i, t in enumerate(ls)])
            d.rectangle((3, 3, W - 4, h - 4), outline=(30, 26, 24), width=4)
        draw("p_" + n, bg, f, (64, 80))
    draw("screen", (14, 22, 34), lambda d, W, h: d.rectangle((0, h * .1, W, h * .12), fill=(18, 30, 46)), g=2)
    def keys(d, W, h):
        for i in range(4):
            for j in range(5): d.rounded_rectangle((W * (.08 + j * .18), h * (.1 + i * .22), W * (.22 + j * .18), h * (.27 + i * .22)), 6, fill=(226, 222, 208) if j < 4 else (176, 60, 52))
    draw("keys", (74, 74, 76), keys)
    draw("lens", (18, 18, 20), lambda d, W, h: d.ellipse((W * .3, h * .3, W * .7, h * .7), fill=(46, 48, 58)))
    draw("grille", (196, 194, 184), lambda d, W, h: [d.rectangle((W * .06, h * (.06 + i * .11), W * .94, h * (.12 + i * .11)), fill=(62, 62, 60)) for i in range(8)])
    def holes(d, W, h):
        for i in range(12):
            for j in range(12):
                x, y = (i + .5) / 12, (j + .5) / 12
                if (x - .5) ** 2 + (y - .5) ** 2 < .2: d.ellipse((W * x - 6, h * y - 6, W * x + 6, h * y + 6), fill=(52, 52, 52))
    draw("speaker", (222, 220, 210), holes)
    def rug(d, W, h):
        for i, c in enumerate(((170, 48, 44), (232, 196, 70), (56, 88, 152), (86, 130, 74), (228, 222, 204))): d.ellipse((W * i * .1, h * i * .1, W * (1 - i * .1), h * (1 - i * .1)), fill=c)
    draw("rug", (0, 0, 0, 0), rug, (128, 128))
    def clock(d, W, h):
        d.ellipse((W * .14, h * .08, W * .86, h * .8), fill=(236, 232, 218), outline=(40, 40, 40), width=8)
        d.line((W * .5, h * .44, W * .5, h * .17), fill=(20, 20, 20), width=9); d.line((W * .5, h * .44, W * .42, h * .24), fill=(20, 20, 20), width=12)
    draw("clock", (120, 122, 120), clock)
    def cards(d, W, h):
        for i in range(6):
            y = h * (.06 + i * .155)
            for x in (.08, .54):
                d.rectangle((W * x, y, W * (x + .38), y + h * .12), fill=(222, 208, 164))
                d.line((W * (x + .04), y + h * .05, W * (x + .3), y + h * .05), fill=(70, 62, 52), width=4)
                d.line((W * (x + .02), y + h * .065, W * (x + .34), y + h * .035), fill=(176, 40, 40), width=6)       # every name crossed out
    draw("cards", (70, 74, 76), cards)
    def notices(d, W, h):
        for x, y, a, b, c in ((.06, .1, .3, .5, PALE), (.4, .06, .62, .4, YELLOW), (.68, .14, .94, .62, PALE), (.34, .5, .6, .9, PINK), (.08, .62, .28, .92, PALE)):
            d.rectangle((W * x, h * y, W * a, h * b), fill=c)
            for k in range(4): d.line((W * (x + .03), h * (y + .08 + k * .06), W * (a - .04), h * (y + .08 + k * .06)), fill=(110, 104, 96), width=4)
    draw("notices", (178, 138, 92), notices, (128, 64))
    draw("staff", (228, 224, 212), lambda d, W, h: text(d, W, h, [("STAFF", .5, .18, .28), ("ONLY", .5, .54, .28)]), (64, 32))
    draw("book", (92, 34, 36), lambda d, W, h: d.rectangle((W * .1, h * .1, W * .9, h * .9), outline=(196, 158, 84), width=5))
    draw("price", (232, 230, 220), lambda d, W, h: text(d, W, h, [("0.00", .5, .3, .4)]))


def jumping():
    """The one shelf that's a little wrong: its wood is the others' wood, except that now and then it isn't where it was. Mostly it sits still."""
    from PIL import Image
    for n in ("wood", "wood_dark", "board"):
        a = np.array(Image.open(R + f"textures/block/es/{n}.png").convert("RGB")).astype(int)
        h = a.shape[0]
        torn = a.copy()
        for k in range(4): torn[k * h // 4:(k + 1) * h // 4] = np.roll(a[k * h // 4:(k + 1) * h // 4], (k * 37 + 11) % h, axis=1)
        frames = [a, np.roll(a, h // 16, axis=0), np.clip(torn * 1.12 + 6, 0, 255), np.roll(a, -h // 10, axis=1) * .82]
        Image.fromarray(np.concatenate(frames).astype("uint8")).save(R + f"textures/block/es/{n}_wrong.png")
        w(R + f"textures/block/es/{n}_wrong.png.mcmeta", {"animation": {"frames": [{"index": 0, "time": 46}, {"index": 1, "time": 1}, {"index": 0, "time": 3}, {"index": 2, "time": 1}, {"index": 3, "time": 2}, {"index": 0, "time": 71}, {"index": 1, "time": 2}, {"index": 2, "time": 1}]}})
    draw("tag_64", (246, 190, 40), lambda d, W, h: text(d, W, h, [("9223372036", .5, .14, .4), ("854775807", .5, .52, .4)]), (128, 64))


# ------------------------------------------------------------------------------------------------ things
def tag(x, y, z): return el(x, y, z - .12, x + 2.6, y + 2.6, z, "tag", only="north south east west up down", north="tagged")


def bay(x, z0, z1, h, n, front, back=True, gone=(), top=3.4):
    """One bay of bookshelf, a block wide: sides, n shelves (without those gone), a plain board along the top. front: the side it's open to, 'n' or 's'."""
    out = [el(x, 0, z0, x + .8, h, z1, "wood"), el(x + 15.2, 0, z0, x + 16, h, z1, "wood"), el(x + .8, 0, z0 + .6, x + 15.2, 1.6, z1 - .6, "wood_dark")]
    if back: out.append(el(x + .8, 1.6, z1 - .6 if front == "n" else z0, x + 15.2, h, z1 if front == "n" else z0 + .6, "board"))
    step = (h - top - 1.6) / n
    for k in range(n):
        if k not in gone: out.append(el(x + .8, 1.6 + step * k, z0 + .3, x + 15.2, 2.3 + step * k, z1 - .3, "wood"))
    if top: out.append(el(x + .8, h - top, z0 if front == "n" else z0 + .6, x + 15.2, h, z1 if front == "s" else z1 - .6, "wood"))
    return out


def run(h, n, gone=(), top=3.4): return bay(0, .2, 8, h, n, "n", gone=gone, top=top) + bay(0, 8, 15.8, h, n, "s", gone=gone[:1], top=top)


def tent(wide, narrow, h, m="slat", steps=6):
    out = []
    for k in range(steps):
        r = (wide + (narrow - wide) * (k + .5) / steps) / 2
        d = r * .55 + 1.2
        out.append(el(8 - r, .6 + (h - .6) * k / steps, 8 - d, 8 + r, .6 + (h - .6) * (k + 1) / steps, 8 + d, m))
    return [el(8 - wide / 2, 0, 8 - wide * .3 - 1.4, 8 + wide / 2, .6, 8 + wide * .3 + 1.4, "black")] + out


def desk():
    """The service desk: 8 blocks long and 3 deep, facing north. A low straight end for the screen, then a taller curve; the front is one sweep. Cut into three objects."""
    out = []
    def front(x): return 30 - 28 * math.sin(math.pi * min(1, max(0, (x - 0) / 128))) ** .8 if x > 40 else 30 - 28 * math.sin(math.pi * 40 / 128) ** .8 - (0 if x > 40 else 0)
    step = 2
    for x in range(0, 128, step):
        low = x < 40
        z = 2 if low else front(x + step / 2)
        h = 14.5 if low else 18.5
        deep = 14 if low else 9
        out.append(el(x, 0, z + 1.2, x + step, 1.6, z + deep, "black"))
        out.append(el(x, 1.6, z, x + step, h, z + (1.4 if not low else 1.4), "wood", ))
        out.append(el(x, h, z - .8, x + step, h + 1.4, z + deep, "wood_dark"))
        out.append(el(x, 1.6, z + deep - 1, x + step, 10, z + deep - .4, "board"))
        if not low: out.append(el(x, 12.4, z + 1.4, x + step, 13.4, z + deep + 5, "board"))
    out += [el(0, 0, 2, 1, 14.5, 16, "wood"), el(39, 1.6, 2, 40.4, 14.5, front(41) + 9, "wood"), el(39, 14.5, front(41) - .4, 40.4, 18.5, front(41) + 9, "wood"), el(127, 0, front(127), 128, 18.5, front(127) + 9, "wood")]
    out.append(tag(96, 12, front(97) + .02))
    return [dict(e, a=[128 - e["b"][0]] + e["a"][1:], b=[128 - e["a"][0]] + e["b"][1:]) for e in out]


def shelves():
    G = "shelf"
    prop("shelf_wall", "Bookshelf against a Wall", bay(0, 6, 16, 46, 7, "n"), group=G)
    prop("shelf_wall_b", "Bookshelf against a Wall, Tagged", bay(0, 6, 16, 46, 7, "n", gone=(4,)) + [tag(9, 43, 6)], group=G)
    prop("shelf_run", "Bookshelves Back to Back", run(30, 5), group=G)
    prop("shelf_run_b", "Bookshelves Back to Back, Tagged", run(30, 5, gone=(3,)) + [tag(2, 27, .2)], group=G)
    prop("shelf_run_gone", "Bookshelves with Their Shelves Out", run(30, 5, gone=(1, 2, 4)) + [el(2, 1.7, 1, 14, 2.4, 7.4, "board")], group=G)
    prop("shelf_wrong", "Bookshelf", [dict(e, m=e["m"] + "_wrong") for e in run(30, 5, gone=(1, 3))] + [el(2, 26.7, .08, 7.6, 29.5, .2, "tag", only="north south east west up down", north="tag_64")], solid=False, group=G)
    prop("shelf_low", "Low Children's Shelf", run(15, 2, top=1.2), group=G)
    prop("shelf_bare", "Bare Shelf Uprights", [el(0, 0, 7, 1, 40, 9, "steel"), el(15, 0, 7, 16, 40, 9, "steel"), el(0, 0, 2, 1, 1, 14, "steel"), el(15, 0, 2, 16, 1, 14, "steel"), el(1, 38, 7.4, 15, 39, 8.6, "steel"), el(1, 6, 3, 15, 6.7, 13, "board")], group=G)
    prop("shelf_end", "Slatwall Shelf End", [el(.6 + k * .5, k * 5, 14.8, 15.4 - k * .5, k * 5 + 5, 15.9, "slat") for k in range(6)] + [tag(6.7, 24, 14.8)], group="end")
    prop("display_end", "Slatwall Display", tent(15, 9, 29) + [tag(7, 24, 3.2)], group="display")
    prop("display_dark", "Slatwall Display with a Dark Frame", [dict(e, m="slat") for e in tent(13, 7, 26)] + [el(8 - q, 0, 2.6, 8 - q + 1, 26, 3.4, "black") for q in (7.4, -6.4)] + [el(1, 25.6, 3, 15, 26.4, 13, "black")], group="display")
    prop("display_tower", "Display Tower", [el(1, 0, 1, 15, 1.4, 15, "black")] + [e for k in range(5) for e in (el(1.6, 1.4 + k * 9, 1.6, 14.4, 2.2 + k * 9, 14.4, "wood"),)] + [el(x, 1.4, z, x + 1, 39, z + 1, "wood_dark") for x in (1.6, 13.4) for z in (1.6, 13.4)] + [tag(6, 36, 1.6)], group="display")
    prop("table_books", "Bare Book Table", [el(0, 10, 0, 32, 11.4, 16, "wood"), el(2, 0, 2, 30, 3, 14, "wood_dark")] + [el(x, 3, z, x + 2, 10, z + 2, "wood") for x in (2, 28) for z in (2, 12)] + [el(8, 11.4, 4, 24, 15.6, 12, "wood"), tag(3, 7, 2)], group="display")
    prop("rack_magazine", "Empty Magazine Rack", [el(0, 0, 13, 32, 30, 14.4, "wood")] + [e for k in range(5) for e in (el(.6, 2 + k * 5.6, 5 + k * 1.6, 31.4, 2.7 + k * 5.6, 13, "wood"), el(.6, 2.7 + k * 5.6, 5 + k * 1.6, 31.4, 5 + k * 5.6, 5.4 + k * 1.6, "wood_dark"))], group="display")
    prop("boards", "Shelf Boards Leaning on a Wall", [el(1 + (k * 3) % 5, 0, 13.4 - k * 1.5, 13 + (k * 3) % 4, 27 + (k * 5) % 6, 14.3 - k * 1.5, ("board", "wood")[k % 2], rot=("x", -9 - k * 1.2, [8, 0, 14])) for k in range(5)], group="mess")
    prop("boards_pile", "Pile of Shelf Boards", [el(1 + k % 3, k * 1.1, 1 + (k * 5) % 4, 30 + k % 3 - 1, k * 1.1 + 1, 11 + (k * 5) % 4, ("board", "wood", "wood_dark")[k % 3]) for k in range(7)], group="mess")
    prop("slat_panel", "Slatwall Panel", [el(0, 0, 15, 16, 32, 16, "slat")] + [el(x, y, 11, x + .5, y + .5, 15, "steel") for x, y in ((4, 24), (11, 17.6), (5, 11))], group="wall")
    prop("slat_loose", "Loose Slatwall Panel", [el(1, 0, 12.6, 15, 30, 13.6, "slat", rot=("x", -8, [8, 0, 13]))], group="mess")


def things():
    top = 15.9
    out = desk()
    for k, (a, b) in enumerate(((0, 2), (2, 4), (4, 6), (6, 8))): deskpart(k, a, b, out)
    crt = [el(4, 0, 4, 12, 1, 12, "beige"), el(6.4, 1, 6.4, 9.6, 2, 9.6, "beige"), el(1.6, 2, 2, 14.4, 13.4, 6, "beige"), el(2.8, 3, 6, 13.2, 12.4, 14, "cream"), el(2.7, 3.4, 1.9, 13.3, 12.4, 2, "screen", only="north", north="screen"),
           el(12, 2.3, 1.8, 13, 2.8, 2, "green", glow=12), el(10.4, 10.2, 1.7, 13.2, 13, 1.85, "tag", north="tagged")]
    prop("crt", "Shop Computer", crt, light=4, group="crt")
    prop("printer", "Receipt Printer", [el(4, 0, 4, 12, 6, 13, "beige"), el(5, 6, 5, 11, 9.4, 5.2, "white"), el(4.6, 5.9, 4.6, 11.4, 6.2, 7, "black")], group="desk")
    phone = [el(3, 0, 3, 13, 2.4, 13, "cream"), el(6, 2.4, 4, 12.4, 2.8, 11, "keys", up="keys")]
    prop("phone", "Desk Phone", phone + [el(3.2, 2.4, 3, 5.6, 4.6, 13, "cream"), el(3, 1.6, 2.6, 5.8, 4.8, 5.2, "cream"), el(3, 1.6, 10.8, 5.8, 4.8, 13.4, "cream")], group="phone")
    prop("phone_off", "Desk Phone off the Hook", phone + [el(0, 0, -0 + 1, 2.4, 2.2, 11, "cream")], group="phone")
    prop("bags", "Carrier Bags", [el(2 + k * .3, k * .8, 3 + (k % 2), 13 + k * .3, k * .8 + .7, 13 + (k % 2), ("white", "cream")[k % 2]) for k in range(5)], group="desk")
    prop("counter", "Checkout Counter", [el(0, 0, 3, 32, 1.6, 15, "black"), el(0, 1.6, 2, 32, 14.4, 16, "wood"), el(0, 14.4, 1, 32, 15.9, 16, "wood_dark"), tag(5, 10, 2)], group="counter")
    till = [el(2, 0, 3, 14, 4, 15, "grey"), el(3, 4, 6, 13, 6, 14, "beige"), el(3.4, 6, 6.4, 9, 6.4, 13, "keys", up="keys"), el(9.6, 6, 9, 10.6, 10, 10, "grey"), el(7.6, 9.4, 8.6, 12.8, 13, 10.4, "grey", north="price")]
    prop("till", "Till", till, group="till")
    prop("till_open", "Till with Its Drawer Open", till + [el(2.6, .6, 0, 13.4, 1, 3, "black"), el(2.6, .6, 0, 13.4, 3.4, .5, "grey")] + [el(x, 1, .5, x + .3, 2.8, 3, "steel") for x in (2.6, 5.2, 7.8, 10.4, 13.1)], group="till")
    post = cyl(8, 8, 4.4, 0, 1, "black") + [el(7.4, 1, 7.4, 8.6, 15, 8.6, "steel"), el(6.8, 13, 6.8, 9.2, 15.6, 9.2, "black")]
    prop("queue_end", "Queue Post", post + [el(0, 12.6, 7.8, 6.8, 14.8, 8.2, "blue")], group="queue")
    prop("queue_post", "Queue Post with Belts", post + [el(0, 12.6, 7.8, 6.8, 14.8, 8.2, "blue"), el(9.2, 12.6, 7.8, 16, 14.8, 8.2, "blue")], group="queue")
    prop("queue_belt", "Queue Belt", [el(0, 12.6, 7.8, 16, 14.8, 8.2, "blue")], group="queue")
    # the children's section
    for c in ("red", "blue", "yellow"):
        prop("chair_" + c, "Small Chair", [el(4, 6, 4, 12, 7, 12, c), el(4, 7, 11, 12, 14, 12, c)] + [el(x, 0, z, x + 1, 6, z + 1, "wood") for x in (4, 11) for z in (4, 11)], group="kids")
    prop("table_low", "Low Table", cyl(8, 8, 7.6, 7.4, 8.6, "yellow") + cyl(8, 8, 1.4, .8, 7.4, "wood") + cyl(8, 8, 4, 0, .8, "wood"), group="kids")
    prop("rug", "Round Rug", [el(0, .06, 0, 48, .5, 48, "rug", only="up", up="rug")], solid=False, group="flat")
    prop("beanbag", "Beanbag", cyl(8, 8, 6.4, 0, 4, "purple") + cyl(8, 8, 5, 4, 6.4, "purple") + cyl(8, 9, 3, 6.4, 8.4, "purple"), group="kids")
    tree = [el(6, 0, 7, 10, 34, 9, "trunk"), el(3, 0, 6.6, 13, 2, 9.4, "trunk"), el(2, 26, 7.2, 14, 28, 8.8, "trunk")]
    tree += [el(0, 30, 7.4, 16, 42, 8.6, "leaf"), el(2, 42, 7.4, 14, 47, 8.6, "leaf"), el(.5, 27.6, 6.9, 7, 34, 7.4, "green"), el(9, 34, 6.9, 15, 40, 7.4, "green")]
    prop("tree", "Cut-out Reading Tree", tree, group="kids")
    # signs
    for n, title, _, _ in PAPERS:
        x, y = (1, 0) if n == "sale" else (3, 2)
        prop("paper_" + n, title, [el(x, y, 15.6, 16 - x, 16 - y if n != "sale" else 16, 15.9, "cream", north="p_" + n)], solid=False, group="paper")
    prop("tags", "Tag Stickers", [el(4, 9, 15.7, 7, 12, 15.9, "tag", north="tagged"), el(9.4, 3, 15.7, 12.4, 6, 15.9, "tag", north="tagged")], solid=False, group="paper")
    prop("sign_stand", "Sign Stand", [el(2, 0, 4.4, 14, 15.8, 5, "white", north="p_final", rot=("x", 10, [8, 15, 5])), el(2, 0, 11, 14, 15.8, 11.6, "white", south="p_go", rot=("x", -10, [8, 15, 11]))], group="floor")
    prop("sign_hanging", "Hanging Sign with No Words Left", [el(1, 2, 7.4, 31, 9, 8.6, "blue"), el(5, 9, 7.8, 5.3, 16, 8.1, "steel"), el(26, 9, 7.8, 26.3, 16, 8.1, "steel"), el(5, 4.4, 7.3, 9, 6, 7.4, "carddark")], solid=False, group="up")
    # the ceiling
    prop("camera", "Security Camera", cyl(8, 8, 3.6, 14.6, 16, "white") + cyl(8, 8, 3, 13, 14.6, "black") + cyl(8, 8, 2, 12, 13, "black"), solid=False, group="camera")
    prop("speaker", "Ceiling Speaker", [el(3, 15.6, 3, 13, 16, 13, "white", down="speaker")], solid=False, group="up")
    prop("sprinkler", "Sprinkler", [el(7.4, 14, 7.4, 8.6, 16, 8.6, "steel"), el(6.6, 13.6, 6.6, 9.4, 14, 9.4, "steel")], solid=False, group="up")
    prop("vent", "Air Grille", [el(0, 15.4, 3, 32, 16, 13, "white", down="grille")], solid=False, group="up")
    # the floor
    prop("cable", "Loose Cable", [el(2, .05, 3, 11, .7, 3.6, "cord"), el(10.4, .05, 3.6, 11, .7, 9, "cord"), el(5, .05, 8.4, 10.4, .7, 9, "cord"), el(5, .05, 9, 5.6, .7, 13, "cord"), el(5, .05, 13, 9, 1.4, 14.4, "cord")], solid=False, group="flat")
    prop("price_gun", "Dropped Price Gun", [el(4, .05, 6, 11, 2.4, 9, "orange"), el(5, .05, 9, 7, 2, 13, "orange"), el(10.6, .05, 6.4, 12, 1.6, 8.6, "white")], solid=False, group="flat")
    prop("book", "Book Lying Face Down", [el(4, .05, 5, 8, .9, 11.4, "red", up="book", rot=("z", -7, [8, .5, 8])), el(8, .05, 5, 12, .9, 11.4, "red", up="book", rot=("z", 7, [8, .5, 8]))], solid=False, group="flat")
    prop("tape_roll", "Roll of Tape", cyl(8, 8, 2.4, 0, 1.6, "card") + cyl(8, 8, 1.3, 1.6, 1.7, "black"), solid=False, group="flat")
    prop("basket", "Shopping Basket", [el(2, 0, 4, 14, .8, 12, "red"), el(2, .8, 4, 14, 7, 4.6, "red"), el(2, .8, 11.4, 14, 7, 12, "red"), el(2, .8, 4.6, 2.6, 7, 11.4, "red"), el(13.4, .8, 4.6, 14, 7, 11.4, "red"), el(3, 6.4, 7.6, 13, 7.2, 8.4, "black")], group="floor")
    prop("bracket", "Fallen Shelf Bracket", [el(3, .05, 7, 13, .7, 8, "steel"), el(3, .05, 8, 4, .7, 12, "steel")], solid=False, group="flat")
    # the stockroom
    rack = [el(x, 0, z, x + 1, 46, z + 1, "steel") for x in (0, 31) for z in (2, 14)] + [el(0, y, 2, 32, y + .8, 15, "steel") for y in (3, 16.5, 30, 44)]
    prop("rack", "Steel Shelving", rack, group="metal")
    prop("rack_last", "Steel Shelving with One Book", rack + [el(14, 17.3, 6, 18.4, 18.6, 12, "red", up="book")], group="last")
    prop("boxes_flat", "Flattened Boxes", [el(1 + k % 3, k * .5, 1 + (k * 2) % 4, 27 + k % 4, k * .5 + .45, 13 + k % 3, ("card", "carddark")[k % 2]) for k in range(9)], group="mess")
    prop("box", "Empty Box", [el(2, 0, 3, 14, .6, 13, "card"), el(2, .6, 3, 2.6, 9, 13, "card"), el(13.4, .6, 3, 14, 9, 13, "card"), el(2.6, .6, 3, 13.4, 9, 3.6, "card"), el(2.6, .6, 12.4, 13.4, 9, 13, "card")], group="mess")
    prop("pallet_jack", "Pallet Jack", [el(2, 1.4, 10, 6, 3, 44, "orange"), el(10, 1.4, 10, 14, 3, 44, "orange"), el(2, 1.4, 5, 14, 9, 10, "orange"), el(7.4, 9, 6, 8.6, 27, 7.2, "black"), el(4, 26, 6, 12, 27.6, 7.2, "black"), el(5, 0, 5.6, 11, 3, 8.6, "rubber")], group="metal")
    prop("switch", "Shop Light Switch", [el(5.4, 4, 15.2, 10.6, 11, 16, "white"), el(7.2, 6.4, 14.4, 8.8, 9, 15.2, "cream")], solid=False, group="switch")
    prop("camera_eye", "Security Camera Eye", [el(7, 12.2, 5.4, 9, 13.6, 7, "steel"), el(7.3, 12.4, 5.2, 8.7, 13.4, 5.4, "lens")], solid=False, group="hidden")
    prop("time_clock", "Time Clock", [el(3, 2, 10, 13, 14, 16, "grey", north="clock"), el(5, 2, 9, 11, 3.4, 10, "black")], group="wallthing")
    prop("card_rack", "Card Rack", [el(2, 0, 14, 14, 16, 16, "grey", north="cards")], group="wallthing")
    prop("noticeboard", "Staff Noticeboard", [el(0, 1, 15, 32, 15, 16, "wood", north="notices")], group="board")
    prop("desk_manager", "Manager's Desk", [el(0, 11, 1, 32, 12.4, 15, "wood_dark"), el(1, 0, 2, 9, 11, 14, "grey"), el(29.6, 0, 2, 31, 11, 14, "grey"), el(2, 7.4, 1.8, 8, 10.4, 2, "steel"), el(2, 3.6, 1.8, 8, 6.6, 2, "steel"), el(20, 12.4, 5, 27, 12.6, 12, "white")], group="drawer")
    prop("chair_manager", "Office Chair", [el(3, 7, 3, 13, 9, 13, "rubber"), el(3.4, 10, 12, 12.6, 20, 13.4, "rubber"), el(7.4, 2, 7.4, 8.6, 7, 8.6, "steel"), el(2, .6, 7.4, 14, 1.8, 8.6, "black"), el(7.4, .6, 2, 8.6, 1.8, 14, "black"), el(7.4, 9, 12.6, 8.6, 10.6, 13.6, "steel")], group="metal")
    door()


def deskpart(k, a, b, els):
    cut = []
    for e in els:
        lo, hi = max(e["a"][0], a * 16), min(e["b"][0], b * 16)
        if hi - lo > 1e-6: cut.append(dict(e, a=[lo - a * 16] + e["a"][1:], b=[hi - a * 16] + e["b"][1:]))
    z0 = min(int((e["a"][2] + 1e-6) // 16) for e in cut)
    if not any(e["a"][0] < 16 and e["a"][1] < 16 and e["a"][2] < 16 for e in cut): cut.append(el(0, 0, 15.9, .1, .1, 16, "black"))
    prop(f"desk_{k}", "Service Desk", cut, group="counter")


def door():
    """The STAFF ONLY door: shut (it only opens from inside, or once the shop has closed), and open."""
    leaf = [el(0, 0, 6.6, 16, 31.6, 8.6, "grey"), el(1.4, 0, 6.4, 14.6, 5, 8.8, "steel"), el(3, 19, 6.3, 13, 24, 6.6, "white", north="staff"), el(12.6, 13.4, 5.6, 14.2, 15, 9.6, "steel"), el(3, 19, 8.6, 13, 24, 8.8, "white")]
    prop("door", "Staff Only Door", leaf, group="door")
    prop("door_open", "Staff Only Door, Open", [el(0, 0, 0, 1.8, 31.6, 16, "grey"), el(0, 0, 1.4, 2, 5, 14.6, "steel")], group="door")
    glass = R + "textures/block/es/pane.png"
    im = Image.new("RGBA", (64, 64), (0, 0, 0, 0)); d = ImageDraw.Draw(im); d.line((8, 60, 40, 4), fill=(240, 252, 252, 90), width=3); im.save(glass)
    for top in (0, 1):                                                                      # the glass doors: a steel frame round clear glass, a push bar across
        im = Image.new("RGBA", (64, 64), (0, 0, 0, 0)); d = ImageDraw.Draw(im); m = (150, 152, 152, 255)
        d.rectangle((0, 0, 7, 63), fill=m); d.rectangle((56, 0, 63, 63), fill=m)
        d.rectangle((0, 0, 63, 7) if top else (0, 48, 63, 63), fill=m)
        if not top: d.rectangle((6, 4, 57, 9), fill=(96, 98, 98, 255))
        d.line((14, 60, 44, 10), fill=(226, 240, 240, 255), width=2)
        im.save(R + f"textures/block/es/glass_door_{'top' if top else 'bottom'}.png")
    im = Image.new("RGBA", (32, 32), (0, 0, 0, 0)); d = ImageDraw.Draw(im); d.rectangle((8, 1, 23, 30), fill=(150, 152, 152, 255)); d.rectangle((11, 4, 20, 22), fill=(206, 224, 224, 255)); d.rectangle((10, 16, 21, 17), fill=(96, 98, 98, 255))
    im.save(R + "textures/item/es_glass_door.png")
    t = json.load(open(R + "blockstates/studio_door.json"))
    w(R + "blockstates/es_glass_door.json", json.loads(json.dumps(t).replace("studio_door", "es_glass_door")))
    for m in {v["model"].split("studio_door")[1] for v in t["variants"].values()}:
        q = json.load(open(R + "models/block/studio_door" + m + ".json"))
        q["textures"] = {"top": S.T("glass_door_top"), "bottom": S.T("glass_door_bottom")}
        w(R + f"models/block/es_glass_door{m}.json", q)
    w(R + "models/item/es_glass_door.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "backrooms:item/es_glass_door"}})
    w(R + "items/es_glass_door.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/es_glass_door"}})
    S.MADE["es_glass_door"] = "Glass Shop Door"


def main():
    floors(); walls(); ceiling(); letters(); pictures(); shelves(); things(); jumping()
    w("src/main/resources/data/backrooms/end_props.json", S.PROPS)
    lang = json.load(open(R + "lang/en_us.json"))
    for n, t in S.MADE.items(): lang["block.backrooms." + n] = t
    open(R + "lang/en_us.json", "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
    for p in ("wither_immune", "dragon_immune"):
        q = f"src/main/resources/data/minecraft/tags/block/{p}.json"
        d = json.load(open(q))
        have = set(d["values"])
        d["values"] += ["backrooms:" + n for n in S.MADE if "backrooms:" + n not in have and n != "sign_letter"]
        open(q, "w").write(json.dumps(d, indent=1))
    print(len(S.MADE), "blocks,", len(S.PROPS), "objects, most parts", max(len(p["parts"]) for p in S.PROPS))


if __name__ == "__main__":
    main()
