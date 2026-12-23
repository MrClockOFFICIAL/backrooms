#!/usr/bin/env python3
"""The Still Lifes' own skins: ordinary, invented people, drawn here from nothing (no real person's skin, no real brand).

    python3 tools/make_still_life_skins.py [contact_sheet.png]

Also the folded clothes' icon, and a copy of the author's own skins (sent with "Ship them all") if they are in the local folder and not in the mod yet.
"""
import json, os, sys, zlib
import numpy as np
from PIL import Image

A = "src/main/resources/assets/backrooms/"
OUT = A + "still_life/skins/"
os.makedirs(OUT, exist_ok=True)

FACES = "right front left back top bottom".split()


class Skin:
    def __init__(s, name, slim):
        s.a = np.zeros((64, 64, 4), np.uint8)
        s.slim = slim
        s.r = np.random.default_rng(zlib.crc32(name.encode()))
        w = 3 if slim else 4
        s.parts = {"head": (0, 0, 8, 8, 8), "hat": (32, 0, 8, 8, 8), "body": (16, 16, 8, 12, 4), "jacket": (16, 32, 8, 12, 4), "ra": (40, 16, w, 12, 4), "rs": (40, 32, w, 12, 4),
                   "la": (32, 48, w, 12, 4), "ls": (48, 48, w, 12, 4), "rl": (0, 16, 4, 12, 4), "rp": (0, 32, 4, 12, 4), "ll": (16, 48, 4, 12, 4), "lp": (0, 48, 4, 12, 4)}

    def face(s, part, f):
        u, v, w, h, d = s.parts[part]
        return {"right": (u, v + d, d, h), "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h), "top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d)}[f]

    def fill(s, part, col, y0=0, y1=99, faces="right front left back".split(), noise=0.05, x0=0, x1=99, tb=False):
        """Rows y0..y1 of the four sides, with a soft light from above and a grain of its own."""
        for f in list(faces) + (["top", "bottom"] if tb else []):
            x, y, w, h = s.face(part, f)
            for j in range(max(0, y0), min(h, y1)) if f not in ("top", "bottom") else range(h):
                for i in range(max(0, x0), min(w, x1)) if f not in ("top", "bottom") else range(w):
                    k = 1 + s.r.uniform(-noise, noise) + (0.05 - 0.10 * j / h if f not in ("top", "bottom") else 0.04 if f == "top" else -0.12) - (0.05 if f in ("right", "left") else 0)
                    s.a[y + j, x + i] = [*np.clip(np.array(col) * k, 0, 255).astype(int), 255]

    def dot(s, part, f, x, y, col):
        u, v, w, h = s.face(part, f)
        if 0 <= x < w and 0 <= y < h:
            s.a[v + y, u + x] = [*col, 255]

    def rect(s, part, f, x, y, w, h, col):
        for j in range(h):
            for i in range(w):
                s.dot(part, f, x + i, y + j, col)

    def seam(s, part, y, col, faces="right front left back".split()):
        for f in faces:
            s.rect(part, f, 0, y, s.face(part, f)[2], 1, col)


def dark(c, k=0.75):
    return tuple(int(v * k) for v in c)


SKIN = {"pale": (236, 196, 170), "fair": (222, 176, 144), "tan": (196, 146, 108), "olive": (182, 138, 100), "brown": (134, 90, 62), "deep": (92, 62, 46)}
HAIR = {"black": (30, 26, 26), "brown": (74, 48, 30), "dark": (48, 34, 26), "red": (150, 62, 28), "blond": (196, 156, 88), "grey": (142, 140, 136), "white": (224, 222, 214)}


def person(name, slim, skin, hair, eyes, cut, lip=None, brows=True):
    """Bare, with a head: hair cut 'short', 'side', 'long', 'bob', 'bald', 'bun', 'crop'."""
    s = Skin(name, slim)
    k, hc = SKIN[skin], HAIR[hair]
    for p in ("head", "body", "ra", "la", "rl", "ll"):
        s.fill(p, k, tb=True, noise=0.025)
    if cut != "bald":
        x, y, w, h = s.face("head", "top")
        for j in range(8):
            for i in range(8):
                s.a[y + j, x + i] = [*np.clip(np.array(hc) * s.r.uniform(0.9, 1.12), 0, 255).astype(int), 255]
        down = {"short": 4, "crop": 3, "side": 4, "bun": 5, "bob": 7, "long": 8}[cut]
        s.fill("head", hc, 0, down, ["back"], 0.1)
        s.fill("head", hc, 0, min(down, 4 if cut in ("short", "side", "crop", "bun") else 8), ["right", "left"], 0.1)
        if cut in ("bob", "long"):                                          # the face shows at the front edge of the sides
            for j in range(3, 8):
                s.dot("head", "right", 7, j, k); s.dot("head", "left", 0, j, k)
        s.fill("head", hc, 0, 1, ["front"], 0.1)
        fringe = {"short": [0, 7], "crop": [], "side": [0, 1, 2, 3, 7], "bun": [0, 7], "bob": [0, 1, 6, 7], "long": [0, 1, 7]}[cut]
        for i in fringe:
            s.dot("head", "front", i, 1, dark(hc, 0.95))
        if cut in ("bob", "long"):
            for j in range(2, 7 if cut == "bob" else 8):
                s.dot("head", "front", 0, j, hc); s.dot("head", "front", 7, j, dark(hc, 0.9))
            s.fill("hat", hc, 0, 7 if cut == "bob" else 8, ["right", "back", "left"], 0.1)
            for j in range(0, 8):
                for i in range(5, 8): s.a[8 + j, 32 + i] = 0
                for i in range(0, 3): s.a[8 + j, 48 + i] = 0
        if cut == "long":
            s.fill("jacket", hc, 0, 3, ["back"], 0.1, 1, 7)
        if cut == "bun":
            s.rect("hat", "back", 2, 1, 4, 3, hc)
    else:
        for i in range(8):
            for f in ("right", "left", "back"): s.dot("head", f, i, 4, dark(hc, 0.95))
    white = (240, 240, 238)
    for a, b in ((1, 2), (6, 5)):
        s.dot("head", "front", a, 4, white); s.dot("head", "front", b, 4, eyes)
        if brows:
            s.dot("head", "front", a, 3, dark(k, 0.72) if hair == "white" else dark(hc, 0.95)); s.dot("head", "front", b, 3, dark(k, 0.72) if hair == "white" else dark(hc, 0.95))
    for i in (3, 4): s.dot("head", "front", i, 5, dark(k, 0.87))
    for i in (2, 3, 4, 5) if lip is None else (3, 4): s.dot("head", "front", i, 6, lip or dark(k, 0.62))
    return s


def shirt(s, col, sleeve=11, collar=None, part=("body", "ra", "la")):
    s.fill(part[0], col, tb=True)
    for p in part[1:]:
        s.fill(p, col, 0, sleeve, tb=False)
        x, y, w, h = s.face(p, "top"); s.a[y:y + h, x:x + w] = [*dark(col, 1.0), 255]
        s.seam(p, sleeve - 1, dark(col, 0.82))
    if collar:
        for x in (2, 3, 4, 5): s.dot(part[0], "front", x, 0, collar)


def trousers(s, col, shoes, belt=None, sole=(30, 28, 28), cuff=None, to=10):
    for p in ("rl", "ll"):
        s.fill(p, col, 0, to, tb=True)
        s.fill(p, shoes, 10, 12, noise=0.04)
        s.seam(p, 11, sole)
        x, y, w, h = s.face(p, "bottom"); s.a[y:y + h, x:x + w] = [*sole, 255]
        if cuff: s.seam(p, 9, cuff)
        s.rect(p, "front", 1 if p == "rl" else 2, 1, 1, 8, dark(col, 0.9))
    if belt:
        s.seam("body", 11, belt)
        s.dot("body", "front", 3, 11, (198, 180, 110)); s.dot("body", "front", 4, 11, (170, 150, 90))


def tie(s, col, part="body", to=8):
    s.rect(part, "front", 3, 1, 2, 1, dark(col, 0.8))
    for y in range(2, to): s.dot(part, "front", 3 + y % 2 * 0, y, col); s.dot(part, "front", 4, y, dark(col, 0.85))


def blazer(s, col, inside, buttons=None, open_=2):
    """A jacket on the outer layer, open at the front over what's under it."""
    s.fill("jacket", col, tb=False)
    for p in ("rs", "ls"):
        s.fill(p, col, 0, 11)
        x, y, w, h = s.face(p, "top"); s.a[y:y + h, x:x + w] = [*col, 255]
        s.seam(p, 10, dark(col, 0.78))
    u, v, w, h = s.face("jacket", "front")
    for y in range(0, 12):
        gap = open_ if y < 5 else 1 if y < 8 else 0
        for x in range(4 - gap, 4 + gap): s.a[v + y, u + x] = 0
        if gap:
            s.dot("jacket", "front", 3 - gap, y, dark(col, 0.8)); s.dot("jacket", "front", 4 + gap, y, dark(col, 0.8))
    for y in (8, 10): s.dot("jacket", "front", 4, y, buttons or dark(col, 0.6))
    s.rect("jacket", "front", 1, 8, 2, 1, dark(col, 0.82)); s.rect("jacket", "front", 5, 8, 2, 1, dark(col, 0.82))


def badge(s, part, x, y, col=(235, 235, 230)):
    s.rect(part, "front", x, y, 2, 1, col); s.dot(part, "front", x, y + 1, (90, 120, 160)); s.dot(part, "front", x + 1, y + 1, col)


def cap(s, col, peak=None, band=None):
    s.fill("hat", col, 0, 3, tb=False, noise=0.04)
    x, y, w, h = s.face("hat", "top"); s.a[y:y + h, x:x + w] = [*col, 255]
    if band: s.seam("hat", 2, band)
    s.rect("hat", "front", 0, 2, 8, 1, peak or dark(col, 0.6))


WHITE = (232, 232, 228)
SKINS = {}


def make(name, slim=False):
    def deco(f):
        SKINS[name] = (slim, f)
        return f
    return deco


@make("office_shirt_tie")
def _(n, sl):
    s = person(n, sl, "fair", "brown", (74, 104, 140), "side"); shirt(s, WHITE, collar=(250, 250, 248)); tie(s, (120, 34, 40)); trousers(s, (58, 60, 72), (36, 30, 28), (34, 28, 24)); badge(s, "body", 6, 3); return s


@make("office_blazer", True)
def _(n, sl):
    s = person(n, sl, "tan", "dark", (72, 50, 34), "bob", (158, 84, 76)); shirt(s, (226, 220, 208)); trousers(s, (44, 50, 74), (28, 26, 30)); blazer(s, (52, 60, 92), WHITE, (190, 170, 110)); return s


@make("office_cardigan", True)
def _(n, sl):
    s = person(n, sl, "pale", "blond", (96, 130, 96), "bun", (176, 96, 90)); shirt(s, (214, 206, 226)); trousers(s, (98, 92, 88), (70, 48, 36)); blazer(s, (122, 142, 112), WHITE, (232, 226, 206), 2)
    for y in range(1, 11, 2): s.seam("rs", y, (112, 131, 102)); s.seam("ls", y, (112, 131, 102))
    return s


@make("office_vest")
def _(n, sl):
    s = person(n, sl, "brown", "black", (48, 32, 24), "crop"); shirt(s, (178, 198, 218), collar=(200, 216, 232)); trousers(s, (72, 66, 58), (44, 32, 26), (40, 30, 24))
    s.fill("jacket", (104, 78, 58), 1, 11); s.rect("jacket", "front", 3, 1, 2, 3, (178, 198, 218)); tie(s, (52, 74, 60), to=5)
    u, v, w, h = s.face("jacket", "front"); s.a[v + 1:v + 5, u + 3:u + 5] = 0
    for y in range(2, 11, 3): s.seam("jacket", y, (92, 68, 50), ["right", "left", "back"])
    return s


@make("office_rolled_sleeves")
def _(n, sl):
    s = person(n, sl, "olive", "black", (60, 42, 30), "short"); shirt(s, (150, 176, 206), 6, (168, 192, 220)); trousers(s, (160, 142, 108), (94, 62, 40), (76, 50, 34))
    s.rect("body", "front", 5, 3, 2, 2, (136, 162, 194)); s.rect("body", "front", 5, 2, 1, 2, (30, 40, 90))
    for i in (2, 3, 4, 5): s.dot("head", "front", i, 7, (120, 88, 62))
    s.seam("la", 9, (40, 40, 44)); return s


@make("office_grey_suit")
def _(n, sl):
    s = person(n, sl, "fair", "grey", (90, 104, 116), "short"); shirt(s, (238, 238, 234), collar=(250, 250, 250)); tie(s, (62, 72, 112)); trousers(s, (112, 112, 116), (32, 28, 28)); blazer(s, (122, 122, 128), WHITE)
    for x in (0, 1, 2, 5, 6, 7): s.dot("hat", "front", x, 4, (50, 44, 40)) if x in (0, 7) else None
    for x in (1, 2, 5, 6): s.dot("hat", "front", x, 5, (58, 50, 44)); s.dot("hat", "front", x, 3, (58, 50, 44))
    s.dot("hat", "front", 3, 4, (58, 50, 44)); s.dot("hat", "front", 4, 4, (58, 50, 44)); return s


@make("office_blouse", True)
def _(n, sl):
    s = person(n, sl, "deep", "black", (44, 28, 22), "bun", (128, 52, 56)); shirt(s, (196, 150, 60)); s.dot("body", "front", 3, 0, (92, 62, 46)); s.dot("body", "front", 4, 0, (92, 62, 46)); s.dot("body", "front", 3, 1, (176, 132, 50))
    for p in ("rl", "ll"): s.fill(p, (50, 46, 54), 0, 6, tb=True); s.fill(p, SKIN["deep"], 6, 10, noise=0.02); s.fill(p, (30, 26, 30), 10, 12)
    s.fill("body", (50, 46, 54), 10, 12); badge(s, "body", 1, 4); return s


@make("cleaner")
def _(n, sl):
    s = person(n, sl, "tan", "dark", (66, 44, 30), "short"); shirt(s, (92, 132, 140), 5, (74, 110, 118)); trousers(s, (70, 100, 108), (210, 208, 200), sole=(160, 158, 150))
    s.fill("jacket", (206, 200, 178), 3, 12, ["front"], 0.04, 1, 7); s.rect("jacket", "front", 2, 7, 4, 3, (188, 182, 160)); s.fill("ra", (226, 192, 70), 8, 12, tb=False); s.fill("la", (226, 192, 70), 8, 12)
    for p in ("ra", "la"): x, y, w, h = s.face(p, "bottom"); s.a[y:y + h, x:x + w] = [210, 176, 60, 255]
    return s


@make("security_guard")
def _(n, sl):
    s = person(n, sl, "brown", "black", (44, 30, 22), "crop"); shirt(s, (36, 42, 60), collar=(50, 58, 80)); tie(s, (18, 20, 28)); trousers(s, (28, 32, 46), (20, 20, 22), (16, 16, 18)); cap(s, (30, 36, 54), (14, 14, 18), (60, 66, 84))
    s.dot("hat", "front", 3, 1, (212, 196, 120)); s.dot("hat", "front", 4, 1, (212, 196, 120)); s.rect("body", "front", 5, 3, 2, 2, (210, 194, 118)); s.dot("rl", "right", 1, 1, (90, 90, 96)); s.dot("rl", "right", 1, 2, (60, 60, 66)); return s


@make("delivery_driver")
def _(n, sl):
    s = person(n, sl, "fair", "red", (92, 122, 84), "short"); shirt(s, (120, 74, 44), 5, (142, 92, 58)); trousers(s, (106, 66, 42), (52, 44, 40), (48, 34, 26)); cap(s, (126, 78, 46))
    s.rect("body", "front", 1, 3, 2, 2, (232, 190, 84)); s.rect("body", "back", 2, 3, 4, 3, (232, 190, 84)); s.rect("body", "back", 3, 4, 2, 1, (120, 74, 44))
    for i in (1, 2, 3, 4, 5, 6): s.dot("head", "front", i, 7, (150, 80, 48))
    return s


@make("maintenance")
def _(n, sl):
    s = person(n, sl, "olive", "grey", (80, 74, 60), "crop"); shirt(s, (150, 150, 146)); trousers(s, (54, 78, 122), (112, 82, 50), sole=(60, 44, 30))
    s.fill("body", (54, 78, 122), 4, 12); s.rect("body", "front", 2, 5, 4, 3, (46, 68, 108)); s.rect("jacket", "front", 1, 0, 1, 5, (48, 70, 112)); s.rect("jacket", "front", 6, 0, 1, 5, (48, 70, 112)); s.dot("jacket", "front", 1, 4, (206, 190, 120)); s.dot("jacket", "front", 6, 4, (206, 190, 120))
    for i in range(1, 7): s.dot("head", "front", i, 6 if i in (2, 3, 4, 5) else 7, (122, 118, 112))
    for i in (3, 4): s.dot("head", "front", i, 7, SKIN["olive"])
    return s


def phones(s, col=(34, 34, 38)):
    for p, f in (("jacket", "front"), ("jacket", "back")):
        for x in range(1, 7): s.dot(p, f, x, 0, col)
    s.rect("jacket", "front", 1, 1, 2, 2, col); s.rect("jacket", "front", 5, 1, 2, 2, col); s.dot("jacket", "front", 1, 2, (120, 40, 40)); s.dot("jacket", "front", 6, 2, (120, 40, 40))


@make("sound_engineer")
def _(n, sl):
    s = person(n, sl, "pale", "brown", (96, 84, 60), "side"); shirt(s, (60, 62, 60), 5); phones(s); trousers(s, (74, 82, 104), (190, 186, 178), sole=(226, 224, 216), cuff=(92, 100, 124))
    for i in range(1, 7): s.dot("head", "front", i, 7, (92, 62, 40))
    for i in (1, 2, 5, 6): s.dot("head", "front", i, 6, (92, 62, 40))
    return s


@make("sound_engineer_2", True)
def _(n, sl):
    s = person(n, sl, "deep", "black", (46, 30, 22), "bob", (120, 54, 52)); shirt(s, (104, 60, 78), 11); phones(s, (222, 220, 212)); trousers(s, (40, 42, 48), (170, 60, 52)); return s


@make("musician")
def _(n, sl):
    s = person(n, sl, "fair", "dark", (84, 100, 72), "long"); shirt(s, (28, 26, 30), 4)
    # an invented band: THE PALE KETTLES, as far as eight pixels go: a kettle in a ring
    for x, y in ((3, 3), (4, 3), (2, 4), (5, 4), (2, 5), (5, 5), (3, 6), (4, 6)): s.dot("body", "front", x, y, (206, 200, 176))
    s.dot("body", "front", 3, 5, (176, 60, 44)); s.dot("body", "front", 4, 4, (176, 60, 44)); s.dot("body", "front", 4, 5, (176, 60, 44)); s.rect("body", "front", 2, 8, 4, 1, (150, 146, 128))
    trousers(s, (52, 56, 70), (30, 28, 30), (60, 56, 52)); s.dot("rl", "front", 2, 4, SKIN["fair"]); s.dot("rl", "front", 1, 4, (90, 94, 108)); s.seam("ra", 9, (40, 34, 30)); return s


@make("musician_2", True)
def _(n, sl):
    s = person(n, sl, "tan", "red", (70, 54, 40), "bob", (142, 50, 60)); shirt(s, (216, 208, 188), 4)
    for y in range(1, 11, 3): s.seam("body", y, (68, 96, 110)); s.seam("ra", y, (68, 96, 110)) if y < 4 else None; s.seam("la", y, (68, 96, 110)) if y < 4 else None
    s.fill("jacket", (84, 62, 48), 0, 10, ["right", "left", "back"]); s.fill("jacket", (84, 62, 48), 0, 10, ["front"], 0.05, 0, 2); s.fill("jacket", (84, 62, 48), 0, 10, ["front"], 0.05, 6, 8)
    trousers(s, (60, 72, 100), (120, 40, 36)); return s


@make("dancer", True)
def _(n, sl):
    s = person(n, sl, "brown", "dark", (52, 34, 24), "bun", (142, 66, 62)); shirt(s, (44, 92, 118)); trousers(s, (40, 84, 108), (232, 230, 224), sole=(200, 196, 188))
    for p in ("ra", "la"): s.rect(p, "right" if p == "ra" else "left", 1, 0, 1, 11, WHITE); s.rect(p, "right" if p == "ra" else "left", 3, 0, 1, 11, WHITE)
    for p in ("rl", "ll"): s.rect(p, "right" if p == "rl" else "left", 1, 0, 1, 10, WHITE); s.rect(p, "right" if p == "rl" else "left", 3, 0, 1, 10, WHITE)
    s.rect("body", "front", 3, 0, 1, 11, (206, 206, 200)); s.rect("body", "front", 2, 0, 4, 1, (34, 76, 98)); return s


@make("figure_in_black")
def _(n, sl):
    s = person(n, sl, "pale", "black", (40, 36, 36), "short"); c = (24, 23, 26); shirt(s, c, 12); trousers(s, (20, 19, 22), (16, 15, 17), sole=(10, 10, 11)); s.fill("jacket", (28, 27, 30), 0, 12)
    s.fill("hat", c, 0, 8, ["right", "left", "back"]); x, y, w, h = s.face("hat", "top"); s.a[y:y + h, x:x + w] = [*c, 255]; s.rect("hat", "front", 0, 0, 8, 2, c); s.rect("hat", "front", 0, 2, 1, 6, c); s.rect("hat", "front", 7, 2, 1, 6, c)
    s.fill("ra", c, 11, 12); s.fill("la", c, 11, 12); return s


@make("pirate")
def _(n, sl):
    s = person(n, sl, "tan", "dark", (70, 92, 90), "long"); shirt(s, (228, 220, 196)); trousers(s, (70, 48, 40), (44, 32, 26)); blazer(s, (128, 176, 156), WHITE, (212, 180, 90), 3)
    s.fill("body", (150, 48, 44), 9, 12); s.rect("rp", "right", 1, 0, 2, 5, (150, 48, 44))
    for p in ("rl", "ll"): s.fill(p, (44, 32, 26), 6, 12)
    for p in ("rs", "ls"): s.seam(p, 9, (212, 180, 90)); s.seam(p, 10, (212, 180, 90))
    s.fill("hat", (38, 32, 30), 0, 3); x, y, w, h = s.face("hat", "top"); s.a[y:y + h, x:x + w] = [38, 32, 30, 255]; s.seam("hat", 0, (206, 176, 92))
    for i in range(1, 7): s.dot("head", "front", i, 7, (58, 42, 32))
    for i in (0, 1, 6, 7): s.dot("head", "front", i, 6, (58, 42, 32))
    s.dot("head", "front", 2, 5, (58, 42, 32)); s.dot("head", "front", 5, 5, (58, 42, 32)); return s


@make("old_man")
def _(n, sl):
    s = person(n, sl, "pale", "white", (98, 124, 142), "bald"); shirt(s, (226, 222, 210), 6)
    for y in range(0, 12, 2):
        s.seam("body", y, (78, 104, 140))
        if y < 6: s.seam("ra", y, (78, 104, 140)); s.seam("la", y, (78, 104, 140))
    trousers(s, (128, 116, 92), (84, 62, 44), (66, 48, 34)); w = HAIR["white"]
    for y in (6, 7):
        for i in range(8): s.dot("head", "front", i, y, dark(w, 1 - 0.05 * (i % 3)))
        for f in ("right", "left"):
            for i in range(4, 8) if f == "right" else range(0, 4): s.dot("head", f, i, y, w)
    for i in (0, 1, 6, 7): s.dot("head", "front", i, 5, w)
    for i in (3, 4): s.dot("head", "front", i, 6, (150, 92, 84))
    return s


@make("red_blazer", True)
def _(n, sl):
    s = person(n, sl, "pale", "red", (84, 122, 104), "long", (168, 52, 52)); shirt(s, (240, 236, 228)); trousers(s, (36, 34, 40), (24, 22, 26)); blazer(s, (176, 34, 40), WHITE, (120, 20, 26)); s.dot("jacket", "front", 6, 2, (222, 206, 140)); return s


@make("white_top", True)
def _(n, sl):
    s = person(n, sl, "fair", "dark", (76, 56, 40), "long", (182, 104, 100)); shirt(s, (238, 238, 236), 5); s.dot("body", "front", 3, 0, SKIN["fair"]); s.dot("body", "front", 4, 0, SKIN["fair"]); trousers(s, (112, 132, 164), (228, 226, 220), sole=(196, 192, 186)); return s


sheet = []
for name, (slim, f) in SKINS.items():
    s = f(name, slim)
    im = Image.fromarray(s.a, "RGBA")
    im.save(OUT + name + ".png")
    sheet.append((name, slim, im))

# the author's own (they are not made here; this only brings them over once)
LOCAL = "run/config/backrooms_still_life_skins/"
for src, dst in (("test_suit", "black_suit"), ("test_skin_2", "red_grin"), ("test_skin_3", "blank_eyes"), ("test_skin_4", "solid_black")):
    if not os.path.exists(OUT + dst + ".png") and os.path.exists(LOCAL + src + ".png"):
        Image.open(LOCAL + src + ".png").convert("RGBA").save(OUT + dst + ".png")
    if os.path.exists(OUT + dst + ".png"):
        sheet.append((dst, False, Image.open(OUT + dst + ".png").convert("RGBA")))

# the folded clothes: the shirt on top of the trousers, in greys the game colours in
shirt_i, trouser_i = np.zeros((16, 16, 4), np.uint8), np.zeros((16, 16, 4), np.uint8)
def g(a, x, y, w, h, v):
    a[y:y + h, x:x + w] = [v, v, v, 255]
g(trouser_i, 2, 10, 12, 3, 205); g(trouser_i, 2, 12, 12, 1, 150); g(trouser_i, 2, 13, 12, 1, 120); g(trouser_i, 13, 10, 1, 3, 165)
g(shirt_i, 2, 5, 12, 5, 235); g(shirt_i, 2, 9, 12, 1, 165); g(shirt_i, 3, 4, 10, 1, 250); g(shirt_i, 6, 4, 4, 1, 150); g(shirt_i, 5, 5, 1, 3, 190); g(shirt_i, 10, 5, 1, 3, 190); g(shirt_i, 7, 5, 2, 1, 175); g(shirt_i, 2, 7, 3, 1, 205); g(shirt_i, 11, 7, 3, 1, 205); g(shirt_i, 13, 5, 1, 4, 195)
Image.fromarray(shirt_i, "RGBA").save(A + "textures/item/still_life_clothes_top.png")
Image.fromarray(trouser_i, "RGBA").save(A + "textures/item/still_life_clothes_bottom.png")
os.makedirs(A + "textures/entity", exist_ok=True)
Image.new("RGBA", (16, 16), (0, 0, 0, 0)).save(A + "textures/entity/still_life_none.png")
json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "backrooms:item/still_life_clothes_bottom", "layer1": "backrooms:item/still_life_clothes_top"}}, open(A + "models/item/still_life_clothes.json", "w"), indent=1)
json.dump({"model": {"type": "minecraft:model", "model": "backrooms:item/still_life_clothes", "tints": [{"type": "backrooms:still_life_cloth", "part": 1}, {"type": "backrooms:still_life_cloth", "part": 0}]}},
          open(A + "items/still_life_clothes.json", "w"), indent=1)

lang = json.load(open(A + "lang/en_us.json"))
lang.update({
    "entity.backrooms.still_life": "Still Life", "item.backrooms.still_life_clothes": "Still Life's Clothes", "item.backrooms.still_life_clothes.desc": "Clothes copied from %s",
    "commands.backrooms.still_life.unknown": "There is no skin or player called %s", "commands.backrooms.still_life.spawned": "Put a Still Life here: %s, copied from %s",
    "commands.backrooms.still_life.preview": "%s: as it was on one side, and what it becomes on the other", "commands.backrooms.still_life.sheet": "Laid out %s Still Lifes, no two alike",
    "commands.backrooms.still_life.none": "No skins of your own yet. Put 64x64 PNG skins in %s", "commands.backrooms.still_life.list": "%s skins of your own: %s", "commands.backrooms.still_life.bad": "Left out: %s"})
json.dump(lang, open(A + "lang/en_us.json", "w"), indent=1, ensure_ascii=False)

if len(sys.argv) > 1:
    # flat front and back views of every one
    K, cols = 6, 9
    W, Hh = 16 * K * 2 + 20, 32 * K + 20
    o = Image.new("RGB", (W * cols, Hh * ((len(sheet) + cols - 1) // cols)), (150, 140, 110))
    for n, (name, slim, im) in enumerate(sheet):
        aw = 3 if slim else 4
        for back in (0, 1):
            v = Image.new("RGBA", (16, 32))
            for lay in (0, 1):
                def bit(u, vv, w, h, d, x, y):
                    c = im.crop((u + d + (w + d) * back, vv + d, u + d + (w + d) * back + w, vv + d + h)); v.paste(c, (15 - x - w + 1 if back else x, y), c)
                bit(32 * lay, 0, 8, 8, 8, 4, 0); bit(16, 16 + 16 * lay, 8, 12, 4, 4, 8); bit(40, 16 + 16 * lay, aw, 12, 4, 4 - aw, 8); bit(32 + 16 * lay, 48, aw, 12, 4, 12, 8); bit(0, 16 + 16 * lay, 4, 12, 4, 4, 20); bit(16 - 16 * lay, 48, 4, 12, 4, 8, 20)
            v = v.resize((16 * K, 32 * K), 0)
            o.paste(v, (n % cols * W + 8 + back * (16 * K + 4), n // cols * Hh + 10), v)
    o.save(sys.argv[1])
