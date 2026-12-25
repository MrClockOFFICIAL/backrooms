#!/usr/bin/env python3
"""The Bacteria's texture (128 x 128 units, eight pixels to each) and spawn egg.

The model (BacteriaModel) samples four quarters of the sheet:
    (0,0)    the head: dark olive-brown rock, with a few pale worn patches where the author's picture has them
             (the front's middle is at (20, 14), ten of the picture's pixels to about one unit)
    (64,0)   bare wire: dark, scuffed to a pale grey-brown along the strands
    (0,64)   the neck's rust
    (64,64)  black wire: the forearms, claws and legs

    python3 tools/make_bacteria_texture.py
"""
import numpy as np
from PIL import Image

from make_texture import periodic_noise

T = "src/main/resources/assets/backrooms/textures/"
rng = np.random.default_rng(73)
Q, S = 64 * 8, 8


def n(scale):
    return periodic_noise(rng, (Q, Q), scale)


def mix(img, m, c):
    m = np.clip(m, 0, 1)[..., None]
    return img * (1 - m) + np.array(c, float) * m


def head():
    img = np.ones((Q, Q, 3)) * (58, 52, 40)
    img = mix(img, 0.5 + n(26) * 0.35, (40, 35, 27))
    img = mix(img, n(14) * 0.4 - 0.1, (84, 78, 62))
    img = mix(img, n(40) * 0.5 - 0.35, (46, 48, 22))
    yy, xx = np.mgrid[0:Q, 0:Q] / S
    px, py = 146 + (xx - 20) / 0.102, 40 + (yy - 14) / 0.102                       # where this is in the picture
    for x, y, rx, ry, c, k in ((128, 55, 13, 4.5, (150, 140, 118), 0.9), (117, 53, 9, 4, (100, 92, 74), 0.7), (115, 85, 5, 7, (104, 97, 78), 0.7),
                               (165, 97, 13, 5, (168, 156, 122), 0.95), (176, 90, 8, 6, (110, 102, 80), 0.7), (150, 70, 26, 14, (72, 66, 50), 0.5),
                               (168, 78, 14, 12, (28, 26, 18), 0.7), (132, 112, 9, 4, (110, 84, 48), 0.7), (152, 104, 22, 5, (26, 23, 18), 0.7)):
        d = np.hypot((px - x) / rx, (py - y) / ry) + n(5) * 0.16
        img = mix(img, (1.25 - d) * 1.6 * k, c)
    return img + (n(3) * 4 + rng.standard_normal((Q, Q)) * 2)[..., None]


def wire(dark, pale, amount):
    yy, xx = np.mgrid[0:Q, 0:Q] / S
    rope = np.sin((xx * 1.0 + yy * 0.7 + n(30) * 0.4) * 2 * np.pi) * 0.5 + 0.5      # strands wound round it
    img = np.ones((Q, Q, 3)) * dark
    img = img * (0.62 + 0.55 * rope[..., None])
    img = mix(img, (n(18) * 0.6 - amount) * (0.5 + 0.5 * rope), pale)
    return img + (n(3) * 3 + rng.standard_normal((Q, Q)) * 1.5)[..., None]


def rust():
    img = wire((66, 44, 34), (110, 74, 56), 0.2)
    return mix(img, n(22) * 0.6 - 0.1, (38, 30, 25))


sheet = np.zeros((2 * Q, 2 * Q, 3))
sheet[:Q, :Q] = head()
sheet[:Q, Q:] = wire((58, 49, 39), (142, 130, 110), 0.25)
sheet[Q:, :Q] = rust()
sheet[Q:, Q:] = wire((30, 27, 21), (70, 64, 50), 0.5)
Image.fromarray(np.clip(sheet, 0, 255).astype(np.uint8), "RGB").save(T + "entity/bacteria.png", optimize=True)
print("wrote", T + "entity/bacteria.png", "mean", round(float(sheet.mean()), 1))

# ------------------------------------------------------------------ spawn egg: black, with tangled pale strands
m = 32
yy, xx = np.mgrid[0:m, 0:m] + 0.5
egg = ((xx - 16) / 10.5) ** 2 + ((yy - 17.5) / 13) ** 2 * np.where(yy < 17.5, 1.0, 1.25)
inside = egg < 1
e = np.zeros((m, m, 4))
shade = np.clip(1.1 - 0.4 * egg - 0.25 * (xx - 12) / 20, 0.4, 1.1)
e[..., :3] = np.array([26, 25, 28]) * shade[..., None]
for k in range(5):
    x = rng.uniform(9, 23)
    for y in range(8, 29):
        x += rng.normal(0, 0.8)
        xi = int(x)
        if 0 <= xi < m and inside[y, xi]:
            e[y, xi, :3] = (88, 86, 92)
e[..., 3] = inside * 255
Image.fromarray(np.clip(e, 0, 255).astype(np.uint8), "RGBA").save(T + "item/bacteria_spawn_egg.png", optimize=True)
print("wrote", T + "item/bacteria_spawn_egg.png")

