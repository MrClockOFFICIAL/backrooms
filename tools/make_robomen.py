#!/usr/bin/env python3
"""The Robo-Men (Motion's castle guards): stiff, boxy, dented grey steel with a red visor slit,
a chest plate with a rivet grid and a little antenna. Writes textures/entity/robo_man.png.

    python3 tools/make_robomen.py
"""
import numpy as np
from PIL import Image

R = "src/main/resources/assets/backrooms/"
S = 4
N = 64 * S


def faces(u, v, w, h, d):
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
            "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


def cube(img, rng, u, v, w, h, d, col, front=None):
    for k, (x, y, ww, hh) in faces(u, v, w, h, d).items():
        a = np.zeros((hh * S, ww * S, 4))
        a[..., :3] = col
        a[..., 3] = 255
        a[..., :3] += (rng.random((hh * S, ww * S, 1)) - 0.5) * 22          # brushed-metal grain
        a[:S // 2, :, :3] *= 1.12                                           # a lit top edge
        a[-S // 2:, :, :3] *= 0.8                                           # and a shaded bottom
        if k == "front" and front:
            front(a)
        img[y * S:(y + hh) * S, x * S:(x + ww) * S] = np.clip(a, 0, 255)


def visor(a):
    h, w = a.shape[:2]
    a[int(h * .38):int(h * .52), int(w * .12):int(w * .88), :3] = (205, 28, 24)
    a[int(h * .42):int(h * .46), int(w * .2):int(w * .8), :3] = (255, 120, 90)


def plate(a):
    h, w = a.shape[:2]
    a[int(h * .15):int(h * .6), int(w * .2):int(w * .8), :3] *= 0.75
    for yy in range(3):
        for xx in range(3):
            cy, cx = int(h * (.22 + yy * .15)), int(w * (.28 + xx * .22))
            a[cy:cy + 3, cx:cx + 3, :3] = (190, 188, 180)
    a[int(h * .7):int(h * .76), int(w * .3):int(w * .7), :3] = (205, 28, 24)    # a status light bar


rng = np.random.default_rng(1203)
img = np.zeros((N, N, 4))
steel, dark = (128, 134, 140), (74, 78, 84)
cube(img, rng, 0, 0, 8, 8, 8, steel, visor)
cube(img, rng, 32, 0, 1, 4, 1, (60, 60, 64))
cube(img, rng, 16, 16, 8, 12, 4, steel, plate)
cube(img, rng, 40, 16, 4, 12, 4, dark)
cube(img, rng, 0, 16, 4, 12, 4, dark)
Image.fromarray(img.astype(np.uint8)).save(R + "textures/entity/robo_man.png")
print("robo_man.png written")
