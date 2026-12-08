#!/usr/bin/env python3
"""The Male Deathmoth (Motion's night moth): dusty grey fur, a pale head with two dark eyes, and wide
wings with a big eye painted on each. Writes textures/entity/deathmoth.png (64 x 64 units).

    python3 tools/make_deathmoth.py
"""
import numpy as np
from PIL import Image, ImageDraw

R = "src/main/resources/assets/backrooms/"
S = 4
rng = np.random.default_rng(1208)
im = np.zeros((64 * S, 64 * S, 4))
im[..., 3] = 255


def fill(x, y, w, h, col, amt=26):
    a = np.zeros((h * S, w * S, 3))
    a[:] = col
    a += (rng.random((h * S, w * S, 1)) - 0.5) * amt
    im[y * S:(y + h) * S, x * S:(x + w) * S, :3] = np.clip(a, 0, 255)


fill(0, 0, 40, 20, (110, 104, 98))                  # body fur
fill(0, 20, 18, 9, (190, 184, 170))                 # head
fill(18, 20, 6, 8, (60, 56, 52))                    # antennae
fill(0, 30, 64, 34, (126, 118, 108), 40)            # wings (the unfolded sheet)
pil = Image.fromarray(im.astype(np.uint8))
d = ImageDraw.Draw(pil)
for x0 in (2, 22):                                   # an eye painted on each wing's top face
    cx, cy = (x0 + 8) * S, 40 * S
    d.ellipse([cx - 6 * S, cy - 5 * S, cx + 6 * S, cy + 5 * S], fill=(228, 214, 168))
    d.ellipse([cx - 3 * S, cy - 3 * S, cx + 3 * S, cy + 3 * S], fill=(24, 20, 20))
    d.ellipse([cx - 1 * S, cy - 2 * S, cx, cy - 1 * S], fill=(240, 240, 240))
d.rectangle([4 * S, 24 * S, 6 * S, 26 * S], fill=(20, 18, 18))     # head: two dark eyes (front face)
d.rectangle([10 * S, 24 * S, 12 * S, 26 * S], fill=(20, 18, 18))
pil.save(R + "textures/entity/deathmoth.png")
print("deathmoth.png written")
