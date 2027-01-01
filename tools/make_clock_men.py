#!/usr/bin/env python3
"""The clock guys' bodies, from the author's pencil sketch (29 Dec): textures/entity/clock_man_{0,1,2}.png (clean, worn, old) and
clock_hourless.png (no L). A 256 x 256 logical map at 4x, laid out as ClockManModel reads it. Run from the repository's root."""
import os
import numpy as np
from PIL import Image, ImageFilter
import clock_hats

OUT = "src/main/resources/assets/backrooms/textures/entity/"
S, N = 4, 32                       # texture pixels per unit; the body is 32 units (half pixels) across
FACE_D = 6                         # how deep the plate inside the rim is
PAPER, LEAD = np.array([240, 236, 226.]), np.array([46, 46, 52.])


def half(i, r):                    # ClockManModel.half: half the width of row i of a circle of radius r
    y = i + .5 - N / 2
    return int(round(max(0., r * r - y * y) ** .5))


def stroke(xx, yy, a, b, wd, aa):
    (x0, y0), (x1, y1) = a, b
    t = np.clip(((xx - x0) * (x1 - x0) + (yy - y0) * (y1 - y0)) / ((x1 - x0) ** 2 + (y1 - y0) ** 2), 0, 1)
    return np.clip((wd - np.hypot(xx - x0 - t * (x1 - x0), yy - y0 - t * (y1 - y0))) / aa, 0, 1)


def plate(back, wear, face, rng):
    n = N * S * 4
    yy, xx = np.mgrid[0:n, 0:n] / n
    r = np.hypot(xx - .5, yy - .5)
    img = np.ones((n, n, 1)) * PAPER
    img *= (1 - .16 * np.clip((r - .30) / .16, 0, 1) ** 2)[..., None]                       # the rim's own shadow
    img *= (1 - .05 * (yy - .5) * 2)[..., None]
    if wear:                                                                                  # stains and rubbed patches
        m = np.zeros((n, n))
        for _ in range(10 * wear):
            x, y, q = rng.uniform(.1, .9), rng.uniform(.2, .95), rng.uniform(.02, .10)
            m += np.exp(-((xx - x) ** 2 + (yy - y) ** 2) / q ** 2) * rng.uniform(.2, 1)
        img *= 1 - np.clip(m, 0, 1.4)[..., None] * np.array([.10, .14, .22]) * (.5 + .4 * wear)
        for _ in range(9 * wear):
            x, y, a, l = rng.uniform(.15, .85), rng.uniform(.15, .85), rng.uniform(0, 6.3), rng.uniform(.03, .12)
            img *= 1 - .3 * stroke(xx, yy, (x, y), (x + l * np.cos(a), y + l * np.sin(a)), .003, .003)[..., None]
    if back:                                                                                  # shaded in, side to side, slanting
        m = np.zeros((n, n))
        for k in range(46):
            x = .02 + k * .0215 + rng.uniform(-.006, .006)
            top, bot = rng.uniform(.03, .10), rng.uniform(.90, .97)
            s = stroke(xx, yy, (x + .13, top), (x - .09, bot), rng.uniform(.006, .011), .006) * rng.uniform(.45, .85)
            m = 1 - (1 - m) * (1 - s)
        m = np.clip(m * .8 + .22, 0, 1) * np.clip((.455 - r) / .02, 0, 1)
        img = img * (1 - m[..., None]) + np.array([74, 74, 80.]) * m[..., None]
    elif face:                                                                                # the L, as drawn: a tall stroke and a short foot
        m = np.maximum(stroke(xx, yy, (.440, .27), (.452, .71), .024, .004), stroke(xx, yy, (.452, .71), (.63, .685), .024, .004))
        img = img * (1 - m[..., None]) + np.array([30, 30, 35.]) * m[..., None]
    return np.asarray(Image.fromarray(np.clip(img, 0, 255).astype(np.uint8)).resize((N * S, N * S), Image.BOX), float)


def make(name, wear, face, seed):
    rng = np.random.default_rng(seed)
    tex = np.zeros((256 * S, 256 * S, 4))

    def rect(x, y, w, h, c):
        tex[int(y * S):int((y + h) * S), int(x * S):int((x + w) * S)] = [*c, 255]
    front, back = plate(False, wear, face, rng), plate(True, wear, face, rng)
    for i in range(N):
        w = half(i, 15.2) * 2
        if not w: continue
        x0, v = N // 2 - w // 2, 7 * i
        rect(0, v, 2 * (w + FACE_D), 7, LEAD)
        for u, src in ((FACE_D, front), (2 * FACE_D + w, back)):
            tex[(v + FACE_D) * S:(v + FACE_D + 1) * S, u * S:(u + w) * S, :3] = src[i * S:(i + 1) * S, x0 * S:(x0 + w) * S]
    rect(80, 0, 78, 16, LEAD * 1.12)                                                          # the rim
    rect(80, 20, 78, 20, LEAD)                                                                # limbs and feet
    rect(80, 44, 78, 12, LEAD * 1.35)                                                         # joints
    rect(80, 60, 78, 12, LEAD * .9)                                                           # stem and bar
    grain = rng.normal(0, 1, (72 * S, 78 * S))
    grain = np.asarray(Image.fromarray((grain * 40 + 128).clip(0, 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(1.2)), float) - 128
    tex[:72 * S, 80 * S:158 * S, :3] += grain[..., None] * (.25 + .25 * wear)
    clock_hats.paint(tex, S, 160)
    os.makedirs(OUT, exist_ok=True)
    Image.fromarray(tex.clip(0, 255).astype(np.uint8), "RGBA").save(OUT + name + ".png", optimize=True)


for k in range(3): make(f"clock_man_{k}", k, True, 100 + k)
make("clock_hourless", 0, False, 113)
