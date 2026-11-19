#!/usr/bin/env python3
"""The Level 0 basement's textures: Level 0 itself, gone dark and grimy. The classic chevron
wallpaper, darkened, yellowed and blotched with grime and mould, peeling here and there (and,
for the stained wall, streaked with water running down from the ceiling); the carpet, damp,
matted and filthy; the ceiling tiles, dingy and water-ringed.

Every texture tiles seamlessly (its grime runs on across the edges into the next block, so
nothing stops dead at a block's edge), the blotches are small, and each block comes in
several variants with their grime in different places, picked at random per block by the
blockstate (and turned at random, for the floor and ceiling), so no pattern repeats block to
block.

    python3 tools/make_basement_grime.py
"""
import json

import numpy as np
from PIL import Image

R = "src/main/resources/assets/backrooms/"
B = R + "textures/block/"
N = 256
VARIANTS = 6
rng = np.random.default_rng(909)


def load(name):
    return np.asarray(Image.open(B + name + ".png").convert("RGB").resize((N, N), Image.LANCZOS), float)


def save(a, name):
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGB").save(B + name + ".png")


def tile_noise(cells, octaves=3):
    """Fractal value noise in [0, 1] that wraps at the edges: it tiles."""
    out = np.zeros((N, N))
    amp, tot = 1.0, 0.0
    for o in range(octaves):
        c = cells * 2 ** o
        g = rng.random((c, c))
        xs = np.arange(N) * c / N
        i0 = np.floor(xs).astype(int) % c
        i1 = (i0 + 1) % c
        f = xs - np.floor(xs)
        f = f * f * (3 - 2 * f)
        top = g[i0][:, i0] * (1 - f)[None, :] + g[i0][:, i1] * f[None, :]
        bot = g[i1][:, i0] * (1 - f)[None, :] + g[i1][:, i1] * f[None, :]
        out += amp * (top * (1 - f)[:, None] + bot * f[:, None])
        tot += amp
        amp *= 0.5
    out /= tot
    return (out - out.min()) / (out.max() - out.min() + 1e-9)


YY, XX = np.mgrid[0:N, 0:N]
# how far into the block: 0 at the edges, 1 from 48 pixels in. Every variant's grime is the same where this is 0,
# so whichever variants end up side by side, their blotches carry on across the seam.
EDGE = np.clip(np.minimum(np.minimum(XX, N - 1 - XX), np.minimum(YY, N - 1 - YY)) / 48.0, 0, 1)
EDGE = EDGE * EDGE * (3 - 2 * EDGE)
SHARED = {}


def edged(key, own):
    """This variant's field in the middle, the field every variant shares at the edges."""
    if key not in SHARED:
        SHARED[key] = own
    return SHARED[key] * (1 - EDGE) + own * EDGE


def wrapped_dist(cx, cy, sx=1.0):
    """Distance to (cx, cy) on the torus, so a blob near an edge carries on over it."""
    dx = np.minimum(np.abs(XX - cx), N - np.abs(XX - cx)) * sx
    dy = np.minimum(np.abs(YY - cy), N - np.abs(YY - cy))
    return np.hypot(dx, dy)


def grime(a, key, dark=0.52, yellow=0.12, amount=0.38, cells=8):
    """Darken and yellow it, then small blotches of grime (tileable, so they cross the edges)."""
    a = a.copy()
    lum = a.mean(axis=2, keepdims=True)
    a = a * (1 - yellow) + lum * yellow * np.array([1.05, 0.95, 0.6])
    a *= dark
    g = edged(key, tile_noise(cells))
    dirt = np.clip((g - (1 - amount)) / amount, 0, 1) ** 1.6
    a = a * (1 - dirt[..., None] * 0.5) + np.array([38, 32, 20]) * dirt[..., None] * 0.5
    specks = rng.random((N, N)) < 0.01
    a[specks] = a[specks] * 0.45 + np.array([30, 40, 24]) * 0.55
    a += ((rng.random((N, N)) - 0.5) * 16)[..., None]
    return a


def peel(a, n):
    """A few small torn patches showing grey plaster (they wrap round the edges too)."""
    edge_noise = tile_noise(16, 2)
    for _ in range(n):
        cx, cy, r = rng.integers(60, N - 60), rng.integers(60, N - 60), rng.integers(6, 13)
        d = wrapped_dist(cx, cy, 1.3) + edge_noise * 14
        hole = d < r
        a[hole] = np.array([92, 90, 84]) + (rng.random((hole.sum(), 1)) - 0.5) * 14
        a[(d >= r) & (d < r + 2.5)] *= 0.55
    return a


def streaks(a, k=14):
    """Water run down the wall: brown streaks running the full height of the block (so stacked blocks
    meet seamlessly), fading in and out along their length with tileable noise, wrapping side to side."""
    s = np.zeros((N, N))
    along = edged("streak-along", tile_noise(4, 2))
    for _ in range(k):
        x, w, strength = rng.integers(0, N), rng.integers(2, 6), 0.4 + rng.random() * 0.5
        for dx in range(-w, w + 1):
            col = strength * (1 - abs(dx) / (w + 1)) * (0.55 + 0.45 * along[:, (x + dx) % N])
            s[:, (x + dx) % N] = np.maximum(s[:, (x + dx) % N], col)
    s = edged("streaks", s)
    return a * (1 - s[..., None] * 0.55) + np.array([46, 36, 18]) * s[..., None] * 0.55


def rings(a, n):
    for _ in range(n):
        cx, cy, r = rng.integers(70, N - 70), rng.integers(70, N - 70), rng.integers(10, 24)
        d = wrapped_dist(cx, cy) + tile_noise(20, 2) * 6
        inside = d < r
        a[inside] = a[inside] * 0.88 + np.array([90, 70, 30]) * 0.12
        a[np.abs(d - r) < 1.8] *= 0.62
    return a


paper, carpet, tile = load("level0_wallpaper"), load("level0_carpet"), load("level0_ceiling_tile")
names = {}
for v in range(VARIANTS):
    suffix = "" if v == 0 else f"_{v}"
    save(peel(grime(paper, "wall"), rng.integers(0, 3)), "basement_wall" + suffix)
    save(peel(streaks(grime(paper, "stained", dark=0.46, amount=0.5)), rng.integers(1, 4)), "basement_wall_stained" + suffix)
    f = grime(carpet, "floor", dark=0.42, yellow=0.25, amount=0.45, cells=10)
    wet = np.clip((edged("wet", tile_noise(9)) - 0.6) / 0.15, 0, 1)
    save(f * (1 - wet[..., None] * 0.28), "basement_floor" + suffix)
    save(rings(grime(tile, "ceiling", dark=0.5, yellow=0.3, amount=0.35), rng.integers(0, 3)), "basement_ceiling" + suffix)

# models: one per variant; blockstates pick among them at random (the floor and ceiling turned too)
for name in ("basement_wall", "basement_wall_stained", "basement_floor", "basement_ceiling"):
    turn = False                     # turning a block would break its edges' match with its neighbours
    variants = []
    for v in range(VARIANTS):
        suffix = "" if v == 0 else f"_{v}"
        with open(R + f"models/block/{name}{suffix}.json", "w") as fh:
            json.dump({"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{name}{suffix}"}}, fh, indent=1)
        for y in ((0, 90, 180, 270) if turn else (0,)):
            m = {"model": f"backrooms:block/{name}{suffix}"}
            if y:
                m["y"] = y
            variants.append(m)
    with open(R + f"blockstates/{name}.json", "w") as fh:
        json.dump({"variants": {"": variants}}, fh, indent=1)
print(f"basement: grimy Level 0, {VARIANTS} variants of each block, all tiling")
