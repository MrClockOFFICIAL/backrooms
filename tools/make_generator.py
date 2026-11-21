#!/usr/bin/env python3
"""Generate the Backrooms Generator block texture.

A dark steel frame around a patch of the Level 0 wallpaper, with a black doorway
cut into it whose edges glow yellow, as if the wall has come loose from reality.
Run after tools/make_texture.py (it reuses the wallpaper). Requires NumPy, Pillow.

    python3 tools/make_generator.py [--size 512]
"""
import argparse

import numpy as np
from PIL import Image

from make_texture import periodic_noise

T = "src/main/resources/assets/backrooms/textures/block/"


def main():
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--size", type=int, default=512)
    a = ap.parse_args()
    n = a.size
    rng = np.random.default_rng(404)
    wall = Image.open(T + "level0_wallpaper.png").convert("RGB")
    wall = np.asarray(wall.crop((0, 0, wall.width // 2, wall.height // 2)).resize((n, n), Image.LANCZOS), np.float64)

    i = np.arange(n) + 0.5
    x, y = np.meshgrid(i, i)
    u = n / 512.0
    d = np.minimum(np.minimum(x, n - x), np.minimum(y, n - y))

    img = wall.copy()
    # doorway: a tall black opening with a soft yellow halo
    dx = np.abs(x - n / 2) - 70 * u
    dy = np.maximum((140 * u) - y, y - (430 * u))
    door = np.maximum(dx, dy)                     # <0 inside
    halo = np.exp(-np.clip(door, 0, None) / (14 * u))[..., None]
    img = img * (1 - 0.35 * halo) + np.array([255, 226, 110]) * (0.35 * halo)
    inside = (door < 0)[..., None]
    depth = np.clip(-door / (60 * u), 0, 1)[..., None]
    img = np.where(inside, np.array([60, 52, 22]) * (1 - depth) + np.array([6, 5, 3]) * depth, img)

    # steel frame with rivets
    frame = (d < 34 * u)[..., None]
    steel = 70 + 10 * periodic_noise(rng, (n, n), 3 * u)[..., None]
    bevel = np.clip(1 - np.abs(d - 17 * u) / (17 * u), 0, 1)[..., None]
    img = np.where(frame, steel * (0.8 + 0.4 * bevel) * np.array([1.0, 0.98, 0.9]), img)
    for cx in (17 * u, n - 17 * u):
        for cy in np.linspace(17 * u, n - 17 * u, 6):
            for px, py in ((cx, cy), (cy, cx)):
                r = np.hypot(x - px, y - py)
                img = np.where((r < 6 * u)[..., None], np.array([150, 146, 132]) * (1 - r / (12 * u))[..., None] + 30, img)
    Image.fromarray(np.clip(img, 0, 255).round().astype(np.uint8), "RGB").save(T + "backrooms_generator.png", optimize=True)
    print("wrote", T + "backrooms_generator.png")


if __name__ == "__main__":
    main()
