#!/usr/bin/env python3
"""Generate the Backrooms Level 0 carpet texture.

Damp, mustard-tan, low loop-pile office carpet: per-tuft colour variation, a
faint sweep direction, and soft darker water stains with slightly darker tide
lines at their edges. Every layer wraps around, so it tiles seamlessly.
Requires NumPy and Pillow.

    python3 tools/make_carpet.py [out.png] [--size 512] [--seed 1993]
"""
import argparse

import numpy as np
from PIL import Image

from make_texture import periodic_noise

BASE = np.array([176, 150, 86], dtype=np.float64)      # mustard-tan pile
WARM = np.array([186, 148, 78], dtype=np.float64)      # oranger tufts
STAIN = np.array([132, 110, 62], dtype=np.float64)     # damp, darker, browner


def build(size=512, seed=1993):
    rng = np.random.default_rng(seed)
    u = size / 512.0

    # --- pile: tufts about 2-3 px across, each a slightly different shade ----
    tuft = periodic_noise(rng, (size, size), 1.1 * u)
    tuft2 = periodic_noise(rng, (size, size), 2.6 * u)
    fine = rng.standard_normal((size, size))
    # loop pile catches light on top and shadows between loops
    light = 1 + 0.055 * tuft + 0.035 * tuft2 + 0.025 * fine
    # faint sweep: the pile was vacuumed in one direction
    streak = periodic_noise(rng, (size, size // 4), 0.9 * u).repeat(4, axis=1)
    light += 0.012 * streak

    warmth = np.clip(0.5 + 0.35 * periodic_noise(rng, (size, size), 1.6 * u), 0, 1)[..., None]
    color = BASE * (1 - warmth * 0.45) + WARM * (warmth * 0.45)

    # --- damp stains ---------------------------------------------------------
    field = periodic_noise(rng, (size, size), 55 * u) + 0.35 * periodic_noise(rng, (size, size), 14 * u)
    t = 1.15
    inside = np.clip((field - t) / 0.35, 0, 1)                 # soft interior
    rim = np.exp(-((field - t) / 0.06) ** 2) * 0.55             # tide line
    wet = np.clip(inside * 0.55 + rim, 0, 1)[..., None]
    color = color * (1 - wet * 0.35) + STAIN * (wet * 0.35)

    # broad, very gentle tonal drift so a large floor doesn't look flat
    drift = 1 + 0.025 * periodic_noise(rng, (size, size), 90 * u)

    img = color * (light * drift)[..., None]
    return Image.fromarray(np.clip(img, 0, 255).round().astype(np.uint8), "RGB")


def main():
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("out", nargs="?",
                    default="src/main/resources/assets/backrooms/textures/block/level0_carpet.png")
    ap.add_argument("--size", type=int, default=512)
    ap.add_argument("--seed", type=int, default=1993)
    a = ap.parse_args()
    build(a.size, a.seed).save(a.out, optimize=True)
    print("wrote", a.out)


if __name__ == "__main__":
    main()
