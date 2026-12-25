#!/usr/bin/env python3
"""The three people seen in the Studio (all original; nobody in particular): textures for StudioFigureRenderer's body, whose layout is mirrored here.
One in plain dark clothes with a sheet of paper, drawn four times finer than the blocks round them; one in black; and one that is black all over.

    python3 tools/make_studio_figures.py   (from the repository root)"""
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

OUT = "src/main/resources/assets/backrooms/textures/entity/"
K = 8                                                                          # pixels per texture unit
# part: (u, v, w, h, d)
BOX = {"head": (0, 0, 5, 7, 6), "neck": (22, 0, 3, 2, 3), "hair": (34, 0, 5.6, 5, 5.6), "torso": (0, 14, 7, 11, 4), "arm": (22, 14, 2.6, 7, 2.8), "fore": (34, 14, 2.2, 5, 2.4),
       "hand": (44, 14, 2, 2, 2), "thigh": (0, 30, 3.2, 7, 3.6), "shin": (16, 30, 2.8, 5, 3.2), "shoe": (30, 30, 3, 1.4, 5), "paper": (0, 48, 8.2, 11, .1)}


def rect(n, face):
    u, v, w, h, d = BOX[n]
    x, y, W, H = {"up": (u + d, v, w, d), "down": (u + d + w, v, w, d), "left": (u, v + d, d, h), "front": (u + d, v + d, w, h), "right": (u + d + w, v + d, d, h), "back": (u + d + w + d, v + d, w, h)}[face]
    return [round(q * K) for q in (x, y, x + W, y + H)]


def make(name, cloth, skin, hair, seed, faint):
    r = np.random.default_rng(seed)
    im = Image.new("RGB", (64 * K, 64 * K), cloth)
    g = ImageDraw.Draw(im)
    for n in BOX:
        c = {"head": skin, "neck": skin, "hand": skin, "hair": hair, "shoe": tuple(int(q * .5) for q in cloth), "thigh": tuple(int(q * .82) for q in cloth), "shin": tuple(int(q * .82) for q in cloth), "paper": (236, 234, 226)}.get(n, cloth)
        u, v, w, h, d = BOX[n]
        g.rectangle([int(u * K), int(v * K), int((u + 2 * (w + d)) * K) + 1, int((v + d + h) * K) + 1], fill=c)
    # what a face has, in shadow: nothing you could say you recognised
    x0, y0, x1, y1 = rect("head", "front")
    W, H = x1 - x0, y1 - y0
    dark = tuple(int(q * (.55 if faint else .7)) for q in skin)
    for sx in (.3, .7):
        g.ellipse([x0 + W * (sx - .13), y0 + H * .42, x0 + W * (sx + .13), y0 + H * .52], fill=dark)
    g.rectangle([x0 + W * .45, y0 + H * .46, x0 + W * .55, y0 + H * .68], fill=tuple(int(q * .86) for q in skin))
    g.rectangle([x0 + W * .34, y0 + H * .78, x0 + W * .66, y0 + H * .81], fill=dark)
    for side in ("left", "right"):                                                 # an ear, and the jaw's shadow
        x0, y0, x1, y1 = rect("head", side)
        g.ellipse([x0 + (x1 - x0) * .42, y0 + H * .42, x0 + (x1 - x0) * .6, y0 + H * .66], fill=dark)
    # the coat: a seam down the front, pockets, a collar, creases
    x0, y0, x1, y1 = rect("torso", "front")
    g.line([(x0 + x1) // 2, y0, (x0 + x1) // 2, y1], fill=tuple(int(q * .55) for q in cloth), width=2)
    g.polygon([(x0 + (x1 - x0) * .3, y0), (x0 + (x1 - x0) * .7, y0), ((x0 + x1) // 2, y0 + 18)], fill=tuple(int(q * 1.5) for q in cloth))
    for sx in (.08, .62):
        g.line([x0 + (x1 - x0) * sx, y0 + 58, x0 + (x1 - x0) * (sx + .28), y0 + 58], fill=tuple(int(q * .5) for q in cloth), width=2)
    for n in ("torso", "arm", "fore", "thigh", "shin"):
        for f in ("left", "front", "right", "back"):
            x0, y0, x1, y1 = rect(n, f)
            for _ in range(5 if n == "torso" else 3):
                y = r.integers(y0, max(y0 + 1, y1))
                a = r.integers(-6, 7)
                g.line([x0, y, x1, y + a], fill=tuple(int(q * r.uniform(.68, .86)) for q in cloth), width=int(r.integers(1, 3)))
    x0, y0, x1, y1 = rect("paper", "front")
    for f in ("front", "back"):
        a, b, c, d = rect("paper", f)
        for k in range(13):
            y = b + 7 + k * 6
            if y < d - 4 and k % 5 != 4:
                g.line([a + 6, y, a + 6 + int((c - a - 12) * r.uniform(.55, 1)), y], fill=(150, 150, 154), width=1)
    a = np.asarray(im, float)
    a += r.normal(0, 3.2 if faint else 1.6, a.shape[:2])[..., None]
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).save(OUT + name, optimize=True)


make("studio_figure_paper.png", (47, 49, 56), (196, 164, 142), (44, 34, 28), 5, True)
make("studio_figure_black.png", (11, 11, 12), (24, 23, 23), (8, 8, 8), 9, False)
make("studio_figure_thin.png", (5, 5, 6), (5, 5, 6), (5, 5, 6), 13, False)
