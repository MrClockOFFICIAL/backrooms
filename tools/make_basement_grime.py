#!/usr/bin/env python3
"""The Level 0 basement's textures: Level 0 itself, gone dark and grimy. The classic chevron
wallpaper, darkened, yellowed and blotched with grime and mould, peeling here and there (and,
for the stained wall, streaked with water running down from the ceiling); the carpet, damp,
matted and filthy; the ceiling tiles, dingy and water-ringed.

    python3 tools/make_basement_grime.py
"""
import numpy as np
from PIL import Image

B = "src/main/resources/assets/backrooms/textures/block/"
N = 256
rng = np.random.default_rng(909)


def load(name):
    return np.asarray(Image.open(B + name + ".png").convert("RGB").resize((N, N), Image.LANCZOS), float)


def save(a, name):
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGB").save(B + name + ".png")


def smooth_noise(scale, octaves=4):
    """Tileable fractal noise in [0, 1]."""
    out = np.zeros((N, N))
    amp, total = 1.0, 0.0
    for o in range(octaves):
        cells = max(2, int(N / scale * 2 ** o))
        g = rng.random((cells, cells))
        img = Image.fromarray((g * 255).astype(np.uint8)).resize((N, N), Image.BICUBIC)
        # make it tile: blend with shifted copies at the seams
        a = np.asarray(img, float) / 255
        out += amp * a
        total += amp
        amp *= 0.5
    out /= total
    return (out - out.min()) / (out.max() - out.min() + 1e-9)


def grime(a, dark=0.52, yellow=0.12, blotch=0.55, seed_scale=40):
    a = a.copy()
    lum = a.mean(axis=2, keepdims=True)
    a = a * (1 - yellow) + lum * yellow * np.array([1.05, 0.95, 0.6])       # yellowed, a little desaturated
    a *= dark
    g = smooth_noise(seed_scale)
    dirt = np.clip((g - (1 - blotch)) / blotch, 0, 1) ** 1.5                 # blotches of grime
    a = a * (1 - dirt[..., None] * 0.55) + np.array([38, 32, 20]) * dirt[..., None] * 0.55
    specks = rng.random((N, N)) < 0.012                                         # mould specks
    a[specks] = a[specks] * 0.4 + np.array([30, 40, 24]) * 0.6
    fine = (rng.random((N, N)) - 0.5) * 18
    return a + fine[..., None]


def peel(a, n=3):
    """A few torn, curled-back patches of wallpaper showing grey plaster."""
    yy, xx = np.mgrid[0:N, 0:N]
    for _ in range(n):
        cx, cy, r = rng.integers(20, N - 20), rng.integers(20, N - 20), rng.integers(18, 34)
        d = np.hypot((xx - cx) * 1.3, yy - cy) + smooth_noise(6, 2) * 26
        hole = d < r
        a[hole] = np.array([92, 90, 84]) + (rng.random((hole.sum(), 1)) - 0.5) * 16
        rim = (d >= r) & (d < r + 3)
        a[rim] = a[rim] * 0.55
    return a


def streaks(a, k=26):
    """Water running down from the top: dark brown streaks, heaviest at the top and the bottom."""
    s = np.zeros((N, N))
    for _ in range(k):
        x, w, length = rng.integers(0, N), rng.integers(2, 9), rng.integers(N // 3, N)
        col = np.zeros(N)
        col[:length] = np.linspace(1, 0.25, length)
        for dx in range(-w, w + 1):
            s[:, (x + dx) % N] = np.maximum(s[:, (x + dx) % N], col * (1 - abs(dx) / (w + 1)))
    s = np.clip(s + np.linspace(0, 0.7, N)[:, None] ** 3, 0, 1)                 # a tide line of damp at the bottom
    return a * (1 - s[..., None] * 0.6) + np.array([46, 36, 18]) * s[..., None] * 0.6


wall = grime(load("level0_wallpaper"))
wall = peel(wall, 2)
save(wall, "basement_wall")

stained = grime(load("level0_wallpaper"), dark=0.45, blotch=0.7)
stained = streaks(stained)
stained = peel(stained, 4)
save(stained, "basement_wall_stained")

floor = grime(load("level0_carpet"), dark=0.42, yellow=0.25, blotch=0.75, seed_scale=30)
wet = np.clip((smooth_noise(50) - 0.55) / 0.15, 0, 1)                          # damp, matted patches
floor *= (1 - wet[..., None] * 0.3)
save(floor, "basement_floor")

ceil = grime(load("level0_ceiling_tile"), dark=0.5, yellow=0.3, blotch=0.5)
yy, xx = np.mgrid[0:N, 0:N]
for _ in range(3):                                                              # water rings
    cx, cy, r = rng.integers(30, N - 30), rng.integers(30, N - 30), rng.integers(14, 40)
    d = np.hypot(xx - cx, yy - cy) + smooth_noise(10, 2) * 8
    ring = (np.abs(d - r) < 2.5)
    inside = d < r
    ceil[inside] = ceil[inside] * 0.85 + np.array([90, 70, 30]) * 0.15
    ceil[ring] *= 0.6
save(ceil, "basement_ceiling")
print("basement: grimy Level 0 wallpaper, carpet and ceiling written")
