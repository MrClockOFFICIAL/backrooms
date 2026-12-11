#!/usr/bin/env python3
"""The Lodger (secret; Level 0 ceilings): thin, pale, many-jointed. Skin is a cold off-white with faint grey veining, long tendon streaks and
damp-looking grey blotches; the head has hollow dark sockets and a long thin mouth on the front face. Writes textures/entity/lodger.png
(64x64 model map, drawn at 4x then scaled so the grain stays crisp). The UV layout mirrors LodgerModel.java.

    python3 tools/make_lodger.py
"""
import numpy as np
from PIL import Image, ImageFilter

R = "src/main/resources/assets/backrooms/"
S = 4
N = 64 * S
rng = np.random.default_rng(23)


def noise(h, w, scale, seed):
    r = np.random.default_rng(seed)
    base = r.random((max(2, h // scale + 2), max(2, w // scale + 2))).astype(np.float32)
    im = Image.fromarray((base * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC).filter(ImageFilter.GaussianBlur(max(1, scale // 3)))
    return np.asarray(im, dtype=np.float32) / 255.0


base = np.zeros((N, N, 3), np.float32)
tone = 0.80 + 0.12 * noise(N, N, 24, 1) - 0.10 * noise(N, N, 6, 2)
streak = noise(N, N // 6, 3, 3)
streak = np.asarray(Image.fromarray((streak * 255).astype(np.uint8)).resize((N, N), Image.BICUBIC), dtype=np.float32) / 255.0
tone -= 0.08 * streak
vein = np.clip(1 - np.abs(noise(N, N, 14, 4) - 0.5) * 18, 0, 1)
tone -= 0.12 * vein
for c, m in enumerate((0.93, 0.94, 1.0)):                    # cold, slightly blue
    base[..., c] = tone * m
img = np.clip(base * 255, 0, 255).astype(np.uint8)
im = Image.fromarray(img, "RGB")
px = im.load()


def box(u, v, w, h, col):
    for y in range(v * S, (v + h) * S):
        for x in range(u * S, (u + w) * S):
            px[x, y] = col


# head (4x7x4 at 16,0): front face is at u+d..u+d+w, v+d..v+d+h = (20,4) size 4x7
dark = (24, 22, 26)
box(20 * 1, 6, 1, 1, dark)           # eyes: two hollow sockets, one pixel each, tall
box(23, 6, 1, 1, dark)
box(20, 7, 1, 1, dark)
box(23, 7, 1, 1, dark)
box(20, 9, 4, 1, (60, 40, 44))      # the mouth, wide and thin
box(21, 9, 2, 1, dark)
# hands: dark nails at the tips
box(16 + 1, 16 + 1 + 4, 2, 1, (60, 56, 60))
im = im.resize((64, 64), Image.NEAREST) if False else im
im.save(R + "textures/entity/lodger.png")
print("wrote lodger.png", im.size)
