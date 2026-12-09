#!/usr/bin/env python3
"""Textures for the Clockwork Suburbs' cars (clock/client/CarModel.java): suburb_car_0..4.png, 256 x 160.
0 red, 1 blue, 2 silver, 3 green family cars; 4 a police car (white doors on a dark body, a light bar). Laid out for the box unfolds in CarModel:
body (0,0) 32x10x72, cabin (0,84) 26x9x38, roof lights (0,140) and (40,140) 9x3x6, wheels (140,84) 3x8x8."""
import numpy as np
from PIL import Image

R = "src/main/resources/assets/backrooms/textures/entity/"
rng = np.random.default_rng(94)

def noise(img, amt=7):
    n = rng.integers(-amt, amt + 1, img.shape[:2])[..., None]
    img[..., :3] = np.clip(img[..., :3].astype(int) + n, 0, 255)

def box(tex, x, y, w, h, d, top, side, bottom=None):
    """Unfold of an addBox(w, h, d): top (d,0 w x d), bottom (d+w,0), sides below."""
    bottom = side if bottom is None else bottom
    tex[y:y + d, x + d:x + d + w] = top
    tex[y:y + d, x + d + w:x + d + 2 * w] = bottom
    tex[y + d:y + d + h, x:x + d] = side
    tex[y + d:y + d + h, x + d:x + d + w] = side
    tex[y + d:y + d + h, x + d + w:x + 2 * d + w] = side
    tex[y + d:y + d + h, x + 2 * d + w:x + 2 * d + 2 * w] = side

BODY = {0: (170, 40, 38), 1: (45, 80, 150), 2: (170, 174, 180), 3: (50, 110, 70), 4: (28, 30, 38)}
for v in range(5):
    t = np.zeros((160, 256, 4), np.uint8)
    t[..., 3] = 255
    c = np.array(BODY[v] + (255,), np.uint8)
    box(t, 0, 0, 32, 10, 72, c, c, np.array((20, 20, 22, 255), np.uint8))
    glass = np.array((30, 44, 58, 255), np.uint8)
    box(t, 0, 84, 26, 9, 38, c, glass, glass)
    # the cabin's roof is body colour, its sides glass; bumper lights on the body's front and back faces
    d, w, h = 72, 32, 10
    front = (slice(d, d + h), slice(d, d + w))
    back = (slice(d, d + h), slice(2 * d + w, 2 * d + 2 * w))
    for (sl_y, sl_x), col in ((front, (255, 240, 190, 255)), (back, (190, 20, 20, 255))):
        for k in (3, 22):
            t[sl_y.start + 2:sl_y.start + 5, sl_x.start + k:sl_x.start + k + 7] = col
    if v == 4:                                                      # white doors along both sides of the police car
        for xs in (slice(0, d), slice(d + w, 2 * d + w)):
            t[d + 3:d + h - 1, xs.start + 16:xs.start + 56] = (235, 236, 240, 255)
        t[d + 4:d + 6, 0:d] = (30, 70, 150, 255)
    t[140:149, 0:30] = (200, 30, 30, 255)                           # red light block
    t[140:149, 40:70] = (30, 60, 220, 255)                          # blue light block
    t[84:104, 140:168] = (16, 16, 18, 255)                          # wheels
    noise(t, 6)
    Image.fromarray(t, "RGBA").save(R + f"suburb_car_{v}.png")
print("cars done")
