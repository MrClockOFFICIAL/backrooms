#!/usr/bin/env python3
"""The Smiler's textures: a face that is only light (two small burning eyes and a long curved smile of real-looking teeth, a few too many), and what's behind it, which is almost
nothing: thin black smoke. Its face is bent round its head in STRIPS strips (SmilerModel), the upper teeth and the eyes apart from the lower teeth, so its mouth can open.
No reference picture is used. And its spawn egg.

    python3 tools/make_smiler.py [preview.png]
"""
import sys

import numpy as np
from PIL import Image
from scipy.ndimage import gaussian_filter

R = "src/main/resources/assets/backrooms/"
rng = np.random.default_rng(616)
K = 32                                      # pixels to one unit of the model
STRIPS, TALL = 15, 14                       # the face, in units
W, H = STRIPS * K, TALL * K
Y, X = np.mgrid[0:H, 0:W].astype(float)
X = (X + .5) / W * 2 - 1


def meet(x): return 322 - 178 * np.abs(x) ** 1.9                            # where the teeth meet: the smile itself
def tall(x): return 74 * (1 - np.abs(x) ** 2.4) + 9


def noise(s, n=1.0):
    a = gaussian_filter(rng.standard_normal((H, W)), s)
    return a / a.std() * n


def row(upper):
    """One row of teeth: rgb 0..1 and how much of each pixel is tooth."""
    rgb, mask = np.zeros((H, W, 3)), np.zeros((H, W))
    # real ones aren't all as wide: two big ones in the middle, then narrower, then the broad back ones, too many of them
    wide = [1.18, .92, 1.0, .86, .9, .98, .98, .92, .86, .8] if upper else [.78, .82, .92, .84, .88, .96, .96, .9, .86, .82]
    edge = np.concatenate([[0], np.cumsum(wide)])
    edge = edge / edge[-1] * .97
    edge = np.sin(edge * 1.18) / np.sin(.97 * 1.18) * .97                   # (they crowd together as the smile goes round)
    streak, stain = noise((26, 1.3), .02), noise(9, .03)
    for side in (-1, 1):
        for k in range(len(wide)):
            a, b = edge[k], edge[k + 1]
            c, w = side * (a + b) / 2, (b - a) / 2 * .985
            j = rng.uniform(-1, 1, 5)
            h = tall(c) * (1.0 if upper else .74) * (1 + .05 * j[0]) * (1.1 if k == 2 and upper else 1)
            slope = -178 * 1.9 * np.abs(c) ** .9 * np.sign(c) / (W / 2)
            y0 = meet(X)
            v = (y0 - Y) / h if upper else (Y - y0 - 3) / h                 # 0 at the biting edge, 1 at the gum
            v = v + .02 * j[1]
            u = (X - c) / w + (v - .3) * (slope * .42 * (-1 if upper else 1) + .05 * j[2])
            narrow = 1 - .09 * np.clip(v, 0, 1) ** 2                      # narrower at the neck
            u = u / narrow
            point = .30 if k == 2 else .06                                  # the eye teeth come to a point
            lo = point * np.abs(u) ** 1.6 + .07 * np.abs(u) ** 9 + .012 * np.sin(9 * u + j[3])
            hi = 1.0 - .13 * np.abs(u) ** 4
            px = w * W / 2
            m = np.clip((1 - np.abs(u)) * px / 1.6, 0, 1) * np.clip((v - lo) * h / 1.6, 0, 1) * np.clip((hi - v) * h / 3.5, 0, 1)
            across = np.sqrt(np.clip(1 - np.clip(np.abs(u), 0, 1) ** 4, 0, 1))
            light = .22 + .78 * across                                      # round, so its sides turn away
            light = light * (.10 + .90 * np.clip((1.02 - v) / .62, 0, 1) ** .8) * (1 - .22 * np.clip((.10 + lo - v) / .10, 0, 1))
            light += .30 * np.exp(-((u + .30) / .13) ** 2) * np.exp(-((v - .50) / .26) ** 2)     # wet
            light *= (1 + streak + stain) * (1 + .05 * j[4]) * (1 - .52 * abs(c) ** 1.7)
            warm = np.clip(v * .85 + .12 * j[3], 0, 1)[..., None]
            col = np.array([1, .975, .90]) * (1 - warm) + np.array([.93, .80, .58]) * warm
            col = col * (1 - .10 * np.clip((.16 - v) / .16, 0, 1)[..., None] * np.array([1.4, .7, 0]))                 # the edge: thin, a little blue
            t = col * np.clip(light, 0, 1.12)[..., None]
            rgb = rgb * (1 - m[..., None]) + t * m[..., None]
            mask = np.maximum(mask, m)
    return np.clip(rgb, 0, 1), mask


def eyes():
    """Small, round, burning: white right through, and a glow that falls off a long way."""
    rgb, a = np.zeros((H, W, 3)), np.zeros((H, W))
    px = (X + 1) / 2 * W
    for side in (-1, 1):
        cx, cy = W / 2 + side * 92, 104 + side * 2
        d = np.hypot((px - cx) * .94, Y - cy)
        core = np.clip((17 - d) / 3, 0, 1)
        glow = .62 * np.exp(-np.clip(d - 15, 0, None) / 9) + .20 * np.exp(-np.clip(d - 15, 0, None) / 34)
        rgb += core[..., None] * 1.0 + (1 - core[..., None]) * glow[..., None] * np.array([.80, .90, 1.0])
        a = np.maximum(a, np.clip(core + glow, 0, 1))
    return rgb, a


def lit(rgb, mask):
    """The teeth, and the faint light they throw on the air."""
    soft = gaussian_filter(rgb * mask[..., None], (11, 11, 0)) * .24 + gaussian_filter(rgb * mask[..., None], (30, 30, 0)) * .22
    out = rgb * mask[..., None] + soft * (1 - mask[..., None]) * np.array([.86, .93, 1])
    return out


def rgba(light):
    """Light on black, as colour and how much of it."""
    a = np.clip(light.max(-1), 0, 1)
    a8 = np.where(a > .012, np.clip(a * 1.35, 0, 1), 0)
    # nothing may be cut off at the edge of the face
    fade = np.clip(np.minimum(np.minimum(Y, H - 1 - Y) / 26, (1 - np.abs(X)) * W / 2 / 7), 0, 1)
    c = np.clip(light / np.maximum(a8, 1e-3)[..., None], 0, 1)
    return (np.dstack([c, a8 * fade]) * 255).round().astype(np.uint8)


er, ea = eyes()
ur, um = row(True)
lr, lm = row(False)
up, low = rgba(np.clip(er + lit(ur, um), 0, 1)), rgba(np.clip(lit(lr, lm), 0, 1))

# the sheet: strip k of the upper face at u = 2k, v = 0, and of the lower at v = 16 (every other column empty: that's the backs of the strips)
S = 32 * K
sheet = np.zeros((S, S, 4), np.uint8)
for k in range(STRIPS):
    sheet[0:H, 2 * k * K:(2 * k + 1) * K] = up[:, k * K:(k + 1) * K]
    sheet[16 * K:16 * K + H, 2 * k * K:(2 * k + 1) * K] = low[:, k * K:(k + 1) * K]
for k in range(STRIPS):                                                     # (two pixels of its neighbour either side, so no seam shows)
    for im, v in ((up, 0), (low, 16 * K)):
        if k < STRIPS - 1: sheet[v:v + H, (2 * k + 1) * K:(2 * k + 1) * K + 2] = im[:, (k + 1) * K:(k + 1) * K + 2]
        if k: sheet[v:v + H, 2 * k * K - 2:2 * k * K] = im[:, k * K - 2:k * K]
Image.fromarray(sheet).save(R + "textures/entity/smiler_face.png", optimize=True)

if len(sys.argv) > 1:                                                       # the face flat, on black
    o = np.zeros((H, W, 3))
    for im in (low, up):
        a = im[..., 3:] / 255
        o = o * (1 - a) + im[..., :3] * a
    Image.fromarray(o.astype(np.uint8)).resize((W * 2, H * 2), Image.LANCZOS).save(sys.argv[1])

# what's behind it: black smoke, thinner towards the edges of every box. How much of it shows is up to the renderer (SmilerRenderer: more, where light falls on it)
n = 256
y, x = np.mgrid[0:n, 0:n]
smoke = gaussian_filter(rng.random((n, n)), 5, mode="wrap")
smoke = np.clip((smoke - smoke.mean()) / smoke.std() * .22 + .55, .08, 1)
body = np.zeros((n, n, 4), np.uint8)
body[..., :3] = (4 + 9 * smoke)[..., None]
body[..., 3] = 255 * smoke
Image.fromarray(body).save(R + "textures/entity/smiler.png", optimize=True)

# spawn egg: black, with a white grin
egg = np.array(Image.open(R + "textures/item/animation_spawn_egg.png").convert("RGBA")).astype(float)
m = egg[..., 3] > 0
lum = egg[..., :3].mean(axis=2) / 255
o = np.zeros_like(egg)
o[..., :3] = 14 + 30 * lum[..., None]
o[(lum > 0.75) & m, :3] = 250
o[..., 3] = egg[..., 3]
new = Image.fromarray(o.clip(0, 255).astype(np.uint8))
path = R + "textures/item/smiler_spawn_egg.png"
if not np.array_equal(np.array(new), np.array(Image.open(path).convert("RGBA"))): print("egg differs: left as it is")
print("smiler done")
