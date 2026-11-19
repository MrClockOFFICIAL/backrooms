#!/usr/bin/env python3
"""Textures for the pulsing blob (slime_blob.png, and slime_blob_glow.png: its veins, glimmering
faintly in the dark) and the thing inside it (slime_walker.png). Glistening white and grey
slime: mottled off-white and cool greys, darker veins, wet sheens; the thing is dark grey
underneath and the white slime runs down it in streaks and drips. Follows the UV layouts in BlobModel and
SlimeWalkerModel. Requires NumPy and Pillow.

    python3 tools/make_blob.py
"""
import numpy as np
from PIL import Image

from make_texture import periodic_noise

S = 2
OUT = "src/main/resources/assets/backrooms/textures/entity/"
rng = np.random.default_rng(9090)


def nz(h, w, scale):
    return periodic_noise(rng, (h, w), scale)


def veins(h, w, n, length, width=1):
    """A mask of wandering, branching veins."""
    m = np.zeros((h, w))
    for _ in range(n):
        y, x = rng.uniform(0, h), rng.uniform(0, w)
        ang = rng.uniform(0, 2 * np.pi)
        for step in range(length):
            ang += rng.normal(0, 0.35)
            y = (y + np.sin(ang)) % h
            x = (x + np.cos(ang)) % w
            for dy in range(-width + 1, width):
                for dx in range(-width + 1, width):
                    m[int(y + dy) % h, int(x + dx) % w] = 1
            if rng.random() < 0.02:                      # a branch
                m = np.maximum(m, 0)
    return m


def slime(h, w, dark=1.0):
    """White and grey slime: mottled off-white and cool greys, darker grey veins, wet sheens."""
    white = np.array([226, 226, 222], float)
    grey = np.array([132, 134, 136], float)
    t = np.clip(nz(h, w, 3) * 0.6 + 0.5, 0, 1)[..., None]
    col = white * (1 - t) + grey * t
    col *= (0.82 + 0.3 * (nz(h, w, 6) * 0.5 + 0.5))[..., None] * dark
    v = veins(h, w, h * w // 1100, 90)
    col = np.where(v[..., None] > 0, np.array([88, 90, 94]) * dark, col)
    gloss = np.clip(nz(h, w, 16) - 0.6, 0, 1)[..., None] * 1.4          # small wet sheens
    col = col * (1 - gloss) + np.array([250, 250, 252]) * gloss
    specks = rng.random((h, w)) < 0.004
    col[specks] = col[specks] * 0.5 + np.array([255, 255, 255]) * 0.5
    return col, v


# ---- the blob (128 x 128 texture units)
H, W = 128 * S, 128 * S
col, v = slime(H, W)
Image.fromarray(np.clip(col, 0, 255).astype(np.uint8), "RGB").convert("RGBA").save(OUT + "slime_blob.png")
glow = np.zeros((H, W, 4), np.uint8)
glow[v > 0] = (70, 72, 78, 255)                          # a faint pale glimmer in the dark
Image.fromarray(glow, "RGBA").save(OUT + "slime_blob_glow.png")

# ---- the thing (128 x 128): a dark grey body, the blob's white slime running down it
H, W = 128 * S, 128 * S
col, _ = slime(H, W, dark=0.42)
for _ in range(220):                                     # streaks of slime running down
    x = rng.integers(0, W)
    y0 = rng.integers(0, H)
    ln = rng.integers(6, 40)
    c = np.array([214, 214, 210]) * rng.uniform(0.75, 1.1)
    for y in range(y0, min(H, y0 + ln)):
        col[y, x] = col[y, x] * 0.3 + c * 0.7
        if rng.random() < 0.3 and x + 1 < W:
            col[y, x + 1] = col[y, x + 1] * 0.5 + c * 0.5
U = lambda a: int(a * S)
# drips and fingertips: bright wet slime
col[U(0):U(20), U(104):U(116)] = col[U(0):U(20), U(104):U(116)] * 0.3 + np.array([226, 226, 222]) * 0.7
# the face: the front of the head (box 72,0  7x9x7 -> front at 79..86, 7..16)
fx0, fy0 = U(79), U(7)
face = col[fy0:fy0 + U(9), fx0:fx0 + U(7)]
fy, fx = np.mgrid[0:face.shape[0], 0:face.shape[1]] / S
for cx in (1.9, 5.1):                                    # sunken eye holes, a glint deep in each
    d = np.hypot((fx - cx) / 1.1, (fy - 3.2) / 1.4)
    face[d < 1] = face[d < 1] * 0.1
    g = np.hypot(fx - cx, fy - 3.4) < 0.35
    face[g] = (200, 200, 196)
mouth = (np.abs(fx - 3.5) < 1.6 + 0.3 * np.sin(fy * 3)) & (fy > 5.6) & (fy < 8.6)    # a long, gaping mouth
face[mouth] = face[mouth] * 0.08
col[fy0:fy0 + U(9), fx0:fx0 + U(7)] = face
Image.fromarray(np.clip(col, 0, 255).astype(np.uint8), "RGB").convert("RGBA").save(OUT + "slime_walker.png")
print("wrote slime_blob.png, slime_blob_glow.png, slime_walker.png")
