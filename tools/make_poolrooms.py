#!/usr/bin/env python3
"""Generate the Poolrooms textures.

  pool_tile             small glossy white tiles (8x8 per block) with grey grout
  dark_pool_tile        the same in deep navy, for the dark poolrooms
  pool_light            a frosted, glowing panel set into the tile
  pool_lamp             the glowing globe of a hanging lamp, plus its metal rod
  dark_pool_lamp        the dim, cold blue globe of the dark poolrooms
  poolrooms_generator   tile with a spiral stair descending into water

Requires NumPy and Pillow.

    python3 tools/make_poolrooms.py
"""
import numpy as np
from PIL import Image

from make_texture import periodic_noise

OUT = "src/main/resources/assets/backrooms/textures/block/"
rng = np.random.default_rng(1977)


def save(name, img):
    mode = "RGBA" if img.shape[2] == 4 else "RGB"
    Image.fromarray(np.clip(img, 0, 255).round().astype(np.uint8), mode).save(OUT + name + ".png", optimize=True)
    print("wrote", OUT + name + ".png")


def tiles(n=512, per=8, base=(236, 238, 230), grout=(150, 156, 150), jitter=5, gloss=0.06):
    """A grid of square glazed tiles: per-tile tint, soft highlight, crisp grout lines."""
    t = n // per
    img = np.zeros((n, n, 3))
    yy, xx = np.mgrid[0:t, 0:t]
    for i in range(per):
        for j in range(per):
            # tiles differ a little in brightness, not in hue
            tint = np.asarray(base, float) * (1 + rng.normal(0, jitter / 255, 1).clip(-2 * jitter / 255, 2 * jitter / 255))
            # a glaze highlight toward one corner, and a slightly darker bevel at the edges
            hl = np.exp(-(((xx - t * 0.32) / (t * 0.45)) ** 2 + ((yy - t * 0.28) / (t * 0.45)) ** 2)) * gloss
            edge = np.clip(np.minimum(np.minimum(xx, yy), np.minimum(t - 1 - xx, t - 1 - yy)) / 3, 0, 1)
            shade = (1 + hl) * (0.94 + 0.06 * edge)
            img[i * t:(i + 1) * t, j * t:(j + 1) * t] = tint * shade[..., None]
    g = max(2, n // 170)
    for k in range(per):
        img[k * t:k * t + g, :] = grout
        img[:, k * t:k * t + g] = grout
    grain = periodic_noise(rng, (n, n), 1.2) * 0.012 + periodic_noise(rng, (n, n), 40) * 0.015
    return img * (1 + grain)[..., None]


# ------------------------------------------------------------------ tiles
save("pool_tile", tiles())
save("dark_pool_tile", tiles(base=(24, 42, 86), grout=(12, 22, 48), jitter=3, gloss=0.18))

# ------------------------------------------------------------------ the flush ceiling light
n = 512
img = tiles(n)
yy, xx = np.mgrid[0:n, 0:n]
inner = (np.abs(xx - n / 2) < n * 0.36) & (np.abs(yy - n / 2) < n * 0.36)
frame = (np.abs(xx - n / 2) < n * 0.4) & (np.abs(yy - n / 2) < n * 0.4) & ~inner
glow = 1 - 0.12 * ((np.abs(xx - n / 2) + np.abs(yy - n / 2)) / n)
img[frame] = (205, 210, 205)
img[inner] = (np.array([252, 252, 244]) * glow[..., None])[inner]
save("pool_light", img)

# ------------------------------------------------------------------ hanging globes (64x64: globe + rod)
def globe(core, rim):
    s = 64
    yy, xx = np.mgrid[0:s, 0:s] + 0.5
    r = np.hypot(xx - s / 2, yy - s / 2) / (s / 2)
    img = np.zeros((s, s, 3))
    for k in range(3):
        img[..., k] = rim[k] + (core[k] - rim[k]) * np.clip(1 - r ** 1.6, 0, 1)
    img += np.exp(-(((xx - s * 0.36) / 8) ** 2 + ((yy - s * 0.34) / 8) ** 2))[..., None] * 25
    # the rod/cap uses the top-left corner (see the model's UVs)
    img[0:8, 0:8] = (150, 152, 150)
    img[0:8, 0:2] = (110, 112, 110)
    return img

save("pool_lamp", globe((255, 252, 236), (236, 226, 196)))
save("dark_pool_lamp", globe((150, 190, 255), (40, 70, 140)))

# ------------------------------------------------------------------ generator: tile with a spiral down into water
img = tiles(512)
yy, xx = np.mgrid[0:512, 0:512] + 0.5
r = np.hypot(xx - 256, yy - 256)
ang = np.arctan2(yy - 256, xx - 256)
water = r < 150
img[water] = (img[water] * 0.35 + np.array([40, 170, 160]) * 0.65)
ripples = water & (np.sin(r / 7 + np.sin(ang * 3) * 1.5) > 0.85)
img[ripples] = img[ripples] * 0.9 + 25
spiral = (np.abs(((ang + r / 40) % (np.pi / 2)) - np.pi / 4) < 0.18) & (r > 40) & (r < 140)
img[spiral] = (240, 242, 236)
img[r < 34] = (226, 230, 222)
frame = (np.minimum(np.minimum(xx, yy), np.minimum(512 - xx, 512 - yy)) < 26)
img[frame] = img[frame] * 0.75
save("poolrooms_generator", img)
