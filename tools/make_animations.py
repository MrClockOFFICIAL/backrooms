#!/usr/bin/env python3
"""The Animations (Level 94's night things), three of them, in the faded grey-and-sepia of an old
cartoon reel, with film grain: the Grinner (a pale round face, pie-cut eyes, a huge painted grin),
the Sack (a stitched burlap head with button eyes and a stitched smile), and the Inkblot (all ink,
with a white mask round its eyes and a white grin). All three have a little bowler hat, a small body,
noodle arms and legs, big white gloves and big round shoes. Plus Level 94's film grain and vignette,
and the Animation spawn egg.

    python3 tools/make_animations.py
"""
import json

import numpy as np
from PIL import Image, ImageDraw

R = "src/main/resources/assets/backrooms/"
S = 4                      # texture pixels per model unit (64 x 64 units -> 256 px)
N = 64 * S


def faces(u, v, w, h, d):
    """Rects (in units) of a cube's faces on the texture: top, bottom, right, front, left, back."""
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
            "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


def paint(img, rect, col, rng, amt=18):
    x, y, w, h = rect
    a = np.zeros((h * S, w * S, 4))
    a[..., :3] = col
    a[..., 3] = 255
    a[..., :3] += (rng.random((h * S, w * S, 1)) - 0.5) * amt
    img[y * S:(y + h) * S, x * S:(x + w) * S] = np.clip(a, 0, 255)


def cube(img, u, v, w, h, d, col, rng, front=None):
    for k, r in faces(u, v, w, h, d).items():
        paint(img, r, col, rng)
    if front is not None:
        x, y, ww, hh = faces(u, v, w, h, d)["front"]
        img[y * S:(y + hh) * S, x * S:(x + ww) * S] = front(ww * S, hh * S)


def sepia(img, rng):
    rgb = img[..., :3]
    g = rgb.mean(-1, keepdims=True)
    rgb = rgb * 0.35 + g * 0.65                                              # mostly drained of colour, like old film
    rgb = rgb * np.array([1.06, 1.0, 0.86])                                  # warmed to sepia
    rgb += (rng.random(rgb.shape[:2] + (1,)) - 0.5) * 26                     # grain
    img[..., :3] = np.clip(rgb, 0, 255)
    return img


def face_grinner(w, h):
    im = Image.new("RGBA", (w, h), (232, 222, 200, 255))
    d = ImageDraw.Draw(im)
    for cx in (w * 0.32, w * 0.68):                                          # tall oval eyes with pie-cut pupils
        d.ellipse([cx - w * 0.12, h * 0.14, cx + w * 0.12, h * 0.5], fill=(250, 248, 240), outline=(20, 18, 16), width=3)
        d.ellipse([cx - w * 0.08, h * 0.22, cx + w * 0.08, h * 0.47], fill=(16, 14, 12))
        d.pieslice([cx - w * 0.08, h * 0.22, cx + w * 0.08, h * 0.47], 200, 250, fill=(250, 248, 240))
    d.chord([w * 0.12, h * 0.38, w * 0.88, h * 0.95], 0, 180, fill=(20, 16, 14))     # the huge grin
    for k in range(7):
        x0 = w * 0.18 + k * w * 0.09
        d.rectangle([x0, h * 0.665, x0 + w * 0.07, h * 0.75], fill=(246, 242, 230))
    d.arc([w * 0.08, h * 0.32, w * 0.92, h * 0.98], 0, 180, fill=(20, 16, 14), width=3)
    return np.asarray(im, float)


def face_sack(w, h):
    im = Image.new("RGBA", (w, h), (186, 158, 112, 255))
    d = ImageDraw.Draw(im)
    for y in range(0, h, 4):
        d.line([(0, y), (w, y)], fill=(170, 142, 98), width=1)
    for cx in (w * 0.3, w * 0.7):                                            # button eyes, cross-stitched on
        d.ellipse([cx - w * 0.1, h * 0.2, cx + w * 0.1, h * 0.4], fill=(28, 24, 22))
        d.line([(cx - w * 0.04, h * 0.26), (cx + w * 0.04, h * 0.34)], fill=(200, 190, 170), width=2)
        d.line([(cx + w * 0.04, h * 0.26), (cx - w * 0.04, h * 0.34)], fill=(200, 190, 170), width=2)
    d.arc([w * 0.15, h * 0.4, w * 0.85, h * 0.85], 10, 170, fill=(40, 30, 24), width=4)   # a stitched smile, too wide
    for k in range(9):
        x = w * 0.2 + k * w * 0.075
        d.line([(x, h * 0.7), (x, h * 0.82)], fill=(40, 30, 24), width=2)
    return np.asarray(im, float)


def face_ink(w, h):
    im = Image.new("RGBA", (w, h), (24, 22, 22, 255))
    d = ImageDraw.Draw(im)
    d.ellipse([w * 0.1, h * 0.1, w * 0.9, h * 0.55], fill=(236, 230, 214))   # the white mask round the eyes
    for cx in (w * 0.33, w * 0.67):
        d.ellipse([cx - w * 0.09, h * 0.18, cx + w * 0.09, h * 0.48], fill=(16, 14, 12))
        d.pieslice([cx - w * 0.09, h * 0.18, cx + w * 0.09, h * 0.48], 210, 255, fill=(236, 230, 214))
    d.chord([w * 0.2, h * 0.55, w * 0.8, h * 0.92], 0, 180, fill=(236, 230, 214))
    for k in range(6):
        x = w * 0.24 + k * w * 0.1
        d.line([(x, h * 0.73), (x + w * 0.02, h * 0.9)], fill=(24, 22, 22), width=2)
    return np.asarray(im, float)


VARIANTS = [
    {"head": (232, 222, 200), "face": face_grinner, "body": (28, 26, 26), "limb": (28, 26, 26), "hat": (24, 22, 22), "shoe": (70, 50, 38)},
    {"head": (186, 158, 112), "face": face_sack, "body": (150, 124, 88), "limb": (60, 52, 44), "hat": (96, 70, 48), "shoe": (40, 34, 30)},
    {"head": (24, 22, 22), "face": face_ink, "body": (80, 78, 76), "limb": (24, 22, 22), "hat": (40, 38, 38), "shoe": (24, 22, 22)},
    # the Animated King (Motion's castle): a pale, kindly grin, a gold crown, a purple robe
    {"head": (236, 224, 196), "face": face_grinner, "body": (104, 44, 120), "limb": (226, 214, 190), "hat": (222, 178, 44), "shoe": (150, 40, 40)},
]
NAMES = ["animation_0", "animation_1", "animation_2", "animated_king"]

for i, v in enumerate(VARIANTS):
    rng = np.random.default_rng(940 + i)
    img = np.zeros((N, N, 4))
    cube(img, 0, 0, 10, 10, 10, v["head"], rng, v["face"])                  # head
    cube(img, 40, 0, 2, 2, 2, (20, 18, 16), rng)                            # nose: a shiny black button
    cube(img, 40, 4, 6, 3, 6, v["hat"], rng)                                # the bowler's crown
    cube(img, 0, 20, 10, 1, 10, v["hat"], rng)                              # and its brim
    # the body: shorts with two big buttons on the front
    def body_front(w, h, v=v):
        im = Image.new("RGBA", (w, h), tuple(int(c) for c in v["body"]) + (255,))
        d = ImageDraw.Draw(im)
        d.rectangle([0, h * 0.55, w, h], fill=(int(v["body"][0] * 0.7 + 40), int(v["body"][1] * 0.7 + 30), int(v["body"][2] * 0.7 + 20), 255))
        for cx in (w * 0.3, w * 0.7):
            d.ellipse([cx - w * 0.1, h * 0.62, cx + w * 0.1, h * 0.75], fill=(236, 230, 214))
        return np.asarray(im, float)
    cube(img, 0, 32, 6, 8, 4, v["body"], rng, body_front)
    cube(img, 20, 32, 2, 6, 2, v["limb"], rng)                              # upper arm
    cube(img, 28, 32, 2, 6, 2, v["limb"], rng)                              # forearm
    cube(img, 36, 32, 4, 4, 4, (244, 242, 236), rng)                        # the big white glove
    cube(img, 40, 46, 5, 1, 5, (232, 228, 220), rng)                        # its cuff
    cube(img, 0, 46, 2, 5, 2, v["limb"], rng)
    cube(img, 8, 46, 2, 4, 2, v["limb"], rng)
    cube(img, 16, 46, 4, 2, 6, v["shoe"], rng)                              # big round shoes
    img = sepia(img, rng)
    Image.fromarray(img.astype(np.uint8)).save(R + f"textures/entity/{NAMES[i]}.png")

# film grain (tiles), and a vignette, for Level 94's old-film look
rng = np.random.default_rng(94)
g = np.zeros((256, 256, 4))
n = rng.random((256, 256))
g[..., :3] = (n[..., None] * 255)
g[..., 3] = np.abs(n - 0.5) * 2 * 90
scratch = rng.random(256) > 0.985
for x in np.nonzero(scratch)[0]:
    g[:, x, :3] = 240
    g[:, x, 3] = 60
Image.fromarray(g.astype(np.uint8)).save(R + "textures/gui/film_grain.png")
yy, xx = np.mgrid[0:256, 0:256]
r = np.hypot((xx - 127.5) / 128, (yy - 127.5) / 128)
vg = np.zeros((256, 256, 4))
vg[..., :3] = (30, 20, 10)
vg[..., 3] = np.clip((r - 0.65) / 0.55, 0, 1) ** 1.6 * 200
Image.fromarray(vg.astype(np.uint8)).save(R + "textures/gui/film_vignette.png")

# the spawn egg: cream and black, like the Grinner
egg = Image.open(R + "textures/item/momo_spawn_egg.png").convert("RGBA")
a = np.asarray(egg, float)
lum = a[..., :3].mean(-1, keepdims=True) / 255
a[..., :3] = np.where(lum > 0.5, np.array([232, 222, 200]) * lum, np.array([30, 26, 24]) + lum * 60)
Image.fromarray(a.astype(np.uint8)).save(R + "textures/item/animation_spawn_egg.png")
json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "backrooms:item/animation_spawn_egg"}}, open(R + "models/item/animation_spawn_egg.json", "w"), indent=1)
json.dump({"model": {"type": "minecraft:model", "model": "backrooms:item/animation_spawn_egg"}}, open(R + "items/animation_spawn_egg.json", "w"), indent=1)
print("animations done")
