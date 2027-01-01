#!/usr/bin/env python3
"""Textures for the Clockwork Suburbs' cars (clock/client/CarModel.java): suburb_car_0..4.png, 256 x 160; and the town bus, suburb_car_5.png, 512 x 512.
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

# the bus (CarModel.createBus): body (0,0) 44x46x124, floor (0,180) 42x1x122, roof (0,310) 36x3x90, seats (340,0) and (340,24), wheel (340,60)
t = np.zeros((512, 512, 4), np.uint8)
green, cream, dark, brass = (44, 84, 66, 255), (226, 214, 180, 255), (24, 26, 28, 255), (196, 158, 74, 255)
w, h, d = 44, 46, 124
box(t, 0, 0, w, h, d, cream, green, dark)
side = {"right": (0, d), "front": (d, w), "left": (d + w, d), "back": (2 * d + w, w)}
for n, (x, wide) in side.items():
    a = t[d:d + h, x:x + wide]
    a[0:20] = cream
    a[20:22] = brass
    a[40:42] = brass
    if wide == d:
        for k in range(7): a[5:18, 5 + k * 17:5 + k * 17 + 13] = 0                       # windows you see through
        door = 5 if n == "left" else d - 17
        a[4:44, door:door + 12] = dark
        a[6:40, door + 1:door + 5] = a[6:40, door + 7:door + 11] = 0
    else:
        a[4:19, 4:wide - 4] = 0
        lamp = (255, 240, 190, 255) if n == "front" else (190, 20, 20, 255)
        a[32:37, 4:11] = a[32:37, wide - 11:wide - 4] = lamp
        a[0:3, 12:32] = dark
        a[1:2, 14:30:2] = (250, 220, 120, 255)
box(t, 0, 180, 42, 1, 122, (70, 60, 50, 255), dark, dark)
box(t, 0, 310, 36, 3, 90, cream, brass, cream)
box(t, 340, 0, 12, 6, 12, (120, 40, 36, 255), (96, 32, 30, 255))
box(t, 340, 24, 12, 20, 3, (120, 40, 36, 255), (110, 36, 34, 255))
box(t, 340, 60, 4, 12, 12, dark, (30, 30, 32, 255))
noise(t, 6)
Image.fromarray(t, "RGBA").save(R + "suburb_car_5.png")
print("cars done")
