#!/usr/bin/env python3
"""Recolour The Bacteria's texture for its variants (keeps the same wet, streaky pattern).

  bacteria_skitterer  rust-brown with pale scratches
  bacteria_hulk       black, veined with dark red
  bacteria_shade      ash-pale, faintly blue
  bacteria_blight     sickly green-black with yellow pustules

Run tools/make_bacteria.py first. Requires NumPy and Pillow.

    python3 tools/make_bacteria_variants.py
"""
import numpy as np
from PIL import Image

from make_texture import periodic_noise

T = "src/main/resources/assets/backrooms/textures/entity/"
rng = np.random.default_rng(77)
src = np.asarray(Image.open(T + "bacteria.png").convert("RGB"), float)
lum = src.mean(-1)                       # ~10 (matte) .. ~90 (gloss)
n = lum.shape[0]
blot = periodic_noise(rng, (n, n), 5)    # roughly -2..2
fine = periodic_noise(rng, (n, n), 0.9)


def save(name, img):
    Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGB").save(T + name + ".png", optimize=True)
    print("wrote", T + name + ".png")


# skitterer: rust brown, with thin pale scratch lines
img = np.stack([lum * 1.6 + 30, lum * 1.1 + 16, lum * 0.7 + 8], -1)
scratch = np.abs(np.sin(np.arange(n)[None, :] * 0.9 + fine * 3)) > 0.985
img[scratch] = img[scratch] * 0.4 + np.array([200, 180, 150]) * 0.6
save("bacteria_skitterer", img)

# hulk: black with dark red veins
vein = np.clip(1 - np.abs(blot) * 2.2, 0, 1) ** 3
img = np.stack([lum + vein * 120, lum * 0.95 + vein * 8, lum * 1.0 + vein * 10], -1)
save("bacteria_hulk", img)

# shade: ash-pale, a little blue, gloss turned to a dull sheen
img = np.stack([lum * 0.7 + 120, lum * 0.7 + 124, lum * 0.7 + 134], -1) * (0.92 + 0.08 * np.clip(blot, -1, 1))[..., None]
save("bacteria_shade", img)

# blight: green-black with yellowish pustules
img = np.stack([lum * 0.8 + 6, lum * 1.25 + 20, lum * 0.6 + 4], -1)
spots = (fine > 1.5)
img[spots] = np.array([170, 175, 60]) + (fine[spots] - 1.5)[:, None] * 30
save("bacteria_blight", img)
