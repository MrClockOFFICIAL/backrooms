#!/usr/bin/env python3
"""Generate the momoling texture (textures/entity/momoling.png).

A momoling wears Momo's own geometry (MomoParts, 128x128) in a smaller, chubbier, softer version: this
script takes Momo's texture (momo.png, from make_momo_v2.py) and softens it: paler, warmer, less contrast,
pink cheeks, and eyes drawn flat and round (the model flattens the eye layers so they do not pop out):
a dark socket, a white round eye, a big black pupil and a sparkle.

    python3 tools/make_momo_v2.py && python3 tools/make_momoling.py
"""
import numpy as np
from PIL import Image

OUT = "src/main/resources/assets/backrooms/textures/entity/"
img = np.asarray(Image.open(OUT + "momo.png").convert("RGBA"), np.float64).copy()
S = img.shape[1] // 128

# ---- soften: pale and warm the skin and scales, lift the hair a little, cut the contrast
rgb = img[..., :3]
lum = rgb.mean(axis=2, keepdims=True)
light = np.clip((lum - 60) / 80, 0, 1)
rgb[:] = rgb * (1 - 0.22 * light) + np.array([240, 222, 214]) * 0.22 * light          # lighter parts toward warm cream
rgb[:] = rgb * (1 - 0.14 * (1 - light)) + np.array([74, 62, 64]) * 0.14 * (1 - light)  # darker parts: a softer black
rgb[:] = np.clip((rgb - 128) * 0.92 + 128 + 6, 0, 255)


def front(u, v, w, h, d):
    return int((u + d) * S), int((v + d) * S), int((u + d + w) * S), int((v + d + h) * S)


def disc(x0, y0, x1, y1, cx, cy, r):
    yy, xx = np.mgrid[0:y1 - y0, 0:x1 - x0]
    return np.hypot((xx + 0.5) / S - cx, (yy + 0.5) / S - cy) < r


# ---- eyes: (sclera, middle, pupil) layers for each eye, as in MomoParts
EYES = {
    "l": ((118, 38, 2.6, 2.6, 0.65), (52, 45, 2, 2, 0.45), (113, 45, 1.5, 1.5, 0.35)),
    "r": ((0, 45, 2.6, 2.6, 0.65), (58, 45, 2, 2, 0.45), (118, 45, 1.5, 1.5, 0.35)),
}
for side, (sc, mid, pu) in EYES.items():
    x0, y0, x1, y1 = front(*sc)                         # the white: a round white on a soft dark socket
    w, h = (x1 - x0) / S, (y1 - y0) / S
    img[y0:y1, x0:x1, :3] = (84, 68, 66)
    img[y0:y1, x0:x1, 3] = 255
    m = disc(x0, y0, x1, y1, w / 2, h / 2, w * 0.5)
    img[y0:y1, x0:x1, :3][m] = (244, 242, 238)
    x0, y0, x1, y1 = front(*mid)                        # the big black pupil, round, the rest cut away
    w, h = (x1 - x0) / S, (y1 - y0) / S
    img[y0:y1, x0:x1, 3] = 0
    m = disc(x0, y0, x1, y1, w / 2, h / 2, w * 0.34)
    img[y0:y1, x0:x1, :3][m] = (14, 12, 14)
    img[y0:y1, x0:x1, 3][m] = 255
    x0, y0, x1, y1 = front(*pu)                         # a sparkle, the rest cut away
    w, h = (x1 - x0) / S, (y1 - y0) / S
    img[y0:y1, x0:x1, 3] = 0
    m = disc(x0, y0, x1, y1, w * 0.32, h * 0.3, w * 0.22)
    img[y0:y1, x0:x1, :3][m] = (255, 255, 255)
    img[y0:y1, x0:x1, 3][m] = 255

# ---- brighten the dark sockets and shadows on the forehead and cheek layers: a soft, pale face
for box in ((79, 0, 6.6, 3.4, 5.6), (78, 20, 6, 2.7, 5.2)):
    x0, y0, x1, y1 = front(*box)
    reg = img[y0:y1, x0:x1]
    l = reg[..., :3].mean(axis=2, keepdims=True)
    dark = np.clip((130 - l) / 80, 0, 1) * (reg[..., 3:4] > 0)
    reg[..., :3] = reg[..., :3] * (1 - 0.7 * dark) + np.array([226, 202, 192]) * 0.7 * dark

# ---- pink cheeks on the cheek layer (79,0 6.6x3.4x5.6)
x0, y0, x1, y1 = front(79, 0, 6.6, 3.4, 5.6)
for cx in (0.9, 5.7):
    m = disc(x0, y0, x1, y1, cx, 2.2, 0.85)
    img[y0:y1, x0:x1, :3][m] = img[y0:y1, x0:x1, :3][m] * 0.55 + np.array([238, 142, 150]) * 0.45

Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGBA").save(OUT + "momoling.png")
print("wrote momoling.png")
