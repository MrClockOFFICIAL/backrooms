#!/usr/bin/env python3
"""The Animations (Motion's night things), after the author's photo: tall sea-green figures, pale and glowing down the middle,
dark at the edges, with a square head and no face at all. One picture for all of them (each one's shade is
a tint: AnimationRenderer). Plus Motion's film grain and vignette pictures, and the Animation spawn egg.

    python3 tools/make_animations.py
"""
import json

import numpy as np
from PIL import Image

R = "src/main/resources/assets/backrooms/"
W, H = 512, 1024                                                       # four strips, each 256 high: see AnimationModel
rng = np.random.default_rng(1227)


def cloud(h, w, cell):
    g = rng.random((h // cell + 3, w // cell + 3)) - .5
    im = Image.fromarray(g.astype(np.float32)).resize((w + cell * 2, h + cell * 2), Image.BICUBIC)
    return np.asarray(im)[:h, :w]


STOPS = [(0, (14, 36, 38)), (.3, (34, 84, 78)), (.55, (74, 164, 140)), (.78, (134, 222, 188)), (1, (206, 250, 230))]


def teal(k):
    k = np.clip(k, 0, 1)
    return np.stack([np.interp(k, [a for a, _ in STOPS], [c[i] for _, c in STOPS]) for i in range(3)], -1)


def strip(glow):
    """One strip: u goes round from the back (0) to the front (.5) and back; v goes down. glow(u, v) is 0 dark to 1 pale."""
    v, u = np.mgrid[0:256, 0:W].astype(float)
    u, v = (u + .5) / W, (v + .5) / 256
    k = glow(u, v) + cloud(256, W, 60) * .16 + cloud(256, W, 18) * .06
    rgb = teal(k) + (rng.random((256, W, 1)) - .5) * 9                        # a little grain, like the photo
    return rgb, u, v


def bell(x, w):
    return np.exp(-(x / w) ** 2)


# the head: a pale blur down the middle of the face, a shade off centre, dark round the edges and behind
head, u, v = strip(lambda u, v: .2 + .8 * bell(u - .508, .058) * (.4 + .6 * bell(v - .5, .4)) + .2 * bell(u - .5, .15))
# no eyes, no face [the author, 27 Dec]
# the body: light comes down the middle and spreads over the belly; its left side is in shadow
body, _, _ = strip(lambda u, v: .1 + .86 * bell(u - .53 - .03 * np.sin(v * 5), .085 + .04 * v) * (.75 + .25 * bell(v - .75, .35)) + .12 * bell(u - .5, .2))
# the top half of a limb, then the bottom half: paler and paler to the point
upper, _, _ = strip(lambda u, v: .1 + .74 * bell(u - .52, .115) * (1 - .3 * np.sin(v * np.pi)) + .1 * bell(u - .5, .25))
lower, _, _ = strip(lambda u, v: .1 + .74 * bell(u - .52, .115) + .1 * bell(u - .5, .25) + .55 * np.clip((v - .55) / .45, 0, 1) ** 1.6)
rgb = np.concatenate([head, body, upper, lower])
Image.fromarray(np.clip(rgb, 0, 255).astype(np.uint8)).convert("RGBA").save(R + "textures/entity/animation.png")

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

# the spawn egg: sea-green, with dark spots
egg = Image.open(R + "textures/item/momo_spawn_egg.png").convert("RGBA")
a = np.asarray(egg, float)
lum = a[..., :3].mean(-1, keepdims=True) / 255
a[..., :3] = np.where(lum > 0.5, np.array([120, 214, 178]) * lum, np.array([8, 24, 24]) + lum * 50)
Image.fromarray(a.astype(np.uint8)).save(R + "textures/item/animation_spawn_egg.png")
json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "backrooms:item/animation_spawn_egg"}}, open(R + "models/item/animation_spawn_egg.json", "w"), indent=1)
json.dump({"model": {"type": "minecraft:model", "model": "backrooms:item/animation_spawn_egg"}}, open(R + "items/animation_spawn_egg.json", "w"), indent=1)
print("animations done")
