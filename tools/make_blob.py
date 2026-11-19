#!/usr/bin/env python3
"""Textures for the pulsing blob (slime_blob.png, and slime_blob_glow.png: its veins, glimmering
faintly in the dark) and the thing inside it (slime_walker.png). Glistening white and grey
slime: mottled off-white and cool greys, darker veins, wet sheens; the thing is dark grey
underneath, faceless, coated head to toe in two shells of the same slime. Follows the UV layouts in BlobModel and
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

# ---- the thing (256 x 256 texture units): no face, coated head to toe in slime, layer on layer.
# Top left (128 x 128): its body, dark grey under white slime. Bottom left: the inner shell of slime
# over every part, nearly whole. Top right: the outer shell, sheets and clumps with gaps, drips running down.
H = W = 256 * S
img = np.zeros((H, W, 4), np.float64)
U = lambda a: int(a * S)
n = 128 * S
body, _ = slime(n, n, dark=0.42)
for _ in range(260):                                     # streaks of slime running down
    x = rng.integers(0, n)
    y0 = rng.integers(0, n)
    ln = rng.integers(6, 40)
    c = np.array([214, 214, 210]) * rng.uniform(0.75, 1.1)
    for y in range(y0, min(n, y0 + ln)):
        body[y, x] = body[y, x] * 0.3 + c * 0.7
        if x + 1 < n and rng.random() < 0.3:
            body[y, x + 1] = body[y, x + 1] * 0.5 + c * 0.5
body[U(0):U(20), U(104):U(116)] = body[U(0):U(20), U(104):U(116)] * 0.3 + np.array([226, 226, 222]) * 0.7    # drips and fingers
img[:n, :n, :3] = body
img[:n, :n, 3] = 255


def shell(cover, bright, scale, drips):
    """A sheet of slime with gaps: `cover` of it there, the rest see-through (to the layer under it),
    the lower edges of each patch running down in drips."""
    col, _ = slime(n, n, dark=bright)
    solid = (nz(n, n, scale) * 0.5 + 0.5) < cover
    for _ in range(drips):                               # drips running down off the edges of the patches
        x, y = rng.integers(0, n), rng.integers(0, n - 2)
        if not solid[y, x]:
            continue
        for k in range(rng.integers(3, 18)):
            if y + k >= n:
                break
            solid[y + k, x] = True
            if rng.random() < 0.25 and x + 1 < n:
                solid[y + k, x + 1] = True
    gloss = (rng.random((n, n)) < 0.01) & solid
    col[gloss] = (250, 250, 252)
    return col, solid


inner, inner_on = shell(0.86, 0.92, 4, 900)
img[n:, :n, :3] = inner
img[n:, :n, 3] = np.where(inner_on, 255, 0)
outer, outer_on = shell(0.5, 1.08, 6, 1600)
img[:n, n:, :3] = outer
img[:n, n:, 3] = np.where(outer_on, 255, 0)
Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGBA").save(OUT + "slime_walker.png")
print("wrote slime_blob.png, slime_blob_glow.png, slime_walker.png")
