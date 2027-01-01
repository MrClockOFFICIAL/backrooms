#!/usr/bin/env python3
"""What can be seen through a tear (clock/client/Tear.java): textures/entity/clock/tear_{town,den,home,light}.png.

    python3 tools/make_tear.py

tear_town and tear_den are the mod's own places, from pictures of them taken in the game straight ahead with a field of view of 110 degrees
(tools/clock/tear_town.png, tear_den.png: TownPhotosClientTest with CLOCK_SHOTS=tear). tear_home is painted here: hills, trees, a sky.
Each is squeezed towards its edges by the same curve as Tear.squeeze, so that one picture goes all the way round to the side.
"""
import os

import numpy as np
from PIL import Image

O = "src/main/resources/assets/backrooms/textures/entity/clock/"
N, WIDE = 384, .7
t = (np.arange(N) + .5) / N * 2 - 1
slope = t / .98 / np.sqrt(np.maximum(1e-4, 1 - (t / .98).clip(-.999, .999) ** 2)) / WIDE


def squeeze(im, fov=110):
    """The picture is a square with that field of view; beyond its edge it's its own mirror image."""
    a = np.asarray(im.convert("RGB"), float)
    h, w = a.shape[:2]
    s = min(h, w)
    a = a[(h - s) // 2:(h + s) // 2, (w - s) // 2:(w + s) // 2]
    p = .5 + slope / (2 * np.tan(np.radians(fov / 2)))
    p = np.abs((p + 1) % 2 - 1)
    i = (p * (s - 1)).astype(int)
    out = a[i][:, i]
    k = np.hypot(*np.meshgrid(t, t)).clip(0, 1.2)[..., None]
    return out * (1 - .25 * k ** 3)


def home():
    """A morning over hills, from nothing but numbers."""
    s = 512
    r = np.random.default_rng(3012)
    a = np.zeros((s, s, 3))
    y, x = np.mgrid[0:s, 0:s] / s
    a[:] = np.array((108, 164, 232)) * (1 - y[..., None] * 1.4).clip(0, 1) + np.array((236, 226, 198)) * (y[..., None] * 1.4).clip(0, 1)
    d = np.maximum(abs(x - .68), abs(y - .24))
    a[d < .035] = (255, 250, 214)
    a += (np.clip(1 - np.hypot(x - .68, y - .24) / .3, 0, 1) ** 2)[..., None] * 60
    for _ in range(9):                                                                             # clouds, flat and square
        cx, cy, cw = r.random(), r.random() * .28 + .04, r.random() * .13 + .05
        for _ in range(6):
            u, v, w = cx + (r.random() - .5) * cw * 1.6, cy + (r.random() - .5) * .018, cw * (r.random() * .6 + .3)
            m = (abs(x - u) < w / 2) & (abs(y - v) < .009)
            a[m] = a[m] * .25 + np.array((255, 255, 255)) * .75
    for i, (base, amp, col) in enumerate((((.50), .05, (116, 150, 168)), ((.55), .06, (92, 142, 104)), ((.63), .05, (84, 146, 66)), ((.76), .05, (92, 160, 58)))):
        px = [16, 10, 7, 5][i]
        step = np.floor(x[0] * s / px) * px / s
        h = base + amp * (np.sin(step * (7 + i * 3) + i * 2.1) * .6 + np.sin(step * (17 + i * 5) + i) * .3)
        h = np.round(h * s / 6) * 6 / s
        m = y > h[None]
        n = r.random((s // 6 + 1, s // 6 + 1)).repeat(6, 0).repeat(6, 1)[:s, :s]
        shade = (.86 + n * .2 - np.clip((y - h[None]) * .9, 0, .3))[..., None]
        a[m] = (np.array(col) * shade)[m]
        for _ in range([0, 34, 22, 7][i]):                                                         # trees
            tx = r.random()
            k = int(tx * s) // px * px
            top, w = h[min(k, s - 1)], [0, .012, .022, .05][i]
            g = np.array((58, 104, 44)) * (.8 + r.random() * .4)
            a[(abs(x - tx) < w * .16) & (y < top + .005) & (y > top - w * 1.1)] = (92, 68, 42)
            for q in range(3):
                m = (abs(x - tx) < w * (1 - q * .28)) & (y < top - w * (.9 + q * .55)) & (y > top - w * (1.6 + q * .55))
                a[m] = (g * (.88 + n * .24)[..., None])[m]
    return Image.fromarray(a.clip(0, 255).astype(np.uint8))


for n in ("town", "den"):
    f = f"tools/clock/tear_{n}.png"
    if os.path.exists(f): Image.fromarray(squeeze(Image.open(f)).clip(0, 255).astype(np.uint8)).save(O + f"tear_{n}.png")
Image.fromarray(squeeze(home()).clip(0, 255).astype(np.uint8)).save(O + "tear_home.png")
for n in ("town", "den"):
    if not os.path.exists(O + f"tear_{n}.png"): Image.open(O + "tear_home.png").save(O + f"tear_{n}.png")
u = np.linspace(0, 1, 32)
im = np.zeros((32, 32, 4))
im[..., :3] = 255
im[..., 3] = 255 * (1 - u) ** 1.8
im[:, :3, 3] = 255
Image.fromarray(im.astype(np.uint8)).save(O + "tear_light.png")
