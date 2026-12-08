#!/usr/bin/env python3
"""The Wallflower (the Collective's very rare ambusher): a tall faceless figure, pale and water-stained, drawn near-white and tinted at render time to the colour of the block it copies,
with a faint vertical stripe and no features at all except two shallow hollows where a face would be.
Writes textures/entity/wallflower.png (64x40).

    python3 tools/make_wallflower.py
"""
import numpy as np
from PIL import Image

R = "src/main/resources/assets/backrooms/"
rng = np.random.default_rng(7)
W, H = 64, 40
a = np.zeros((H, W, 4))
base = np.array([232, 230, 224.0])                                # near-white: the renderer tints it with the colour of the block it copies
a[..., :3] = base
a[..., 3] = 255
a[..., :3] += (rng.random((H, W, 1)) - 0.5) * 14
for x in range(0, W, 4):                                           # wallpaper stripes
    a[:, x, :3] *= 0.93
for _ in range(14):                                                # damp stains
    x, y, r = rng.integers(0, W), rng.integers(0, H), rng.integers(2, 5)
    yy, xx = np.ogrid[:H, :W]
    m = (xx - x) ** 2 + (yy - y) ** 2 < r * r
    a[m, :3] *= 0.82
a[6:9, 6:8, :3] *= 0.4                                             # head front (u 6..12, v 6..15): two hollows
a[6:9, 10:12, :3] *= 0.4
Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGBA").save(R + "textures/entity/wallflower.png")
print("wrote wallflower.png")
