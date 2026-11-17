#!/usr/bin/env python3
"""Generate the Backrooms Level 0 ceiling textures.

* level0_ceiling_tile.png  - yellowed mineral-fibre drop-ceiling tile: fissures and
  pinholes, sitting in a half-width T-bar on each edge, so neighbouring blocks
  form a continuous grid.
* level0_light.png         - flush fluorescent troffer: the same T-bar, a metal
  flange, and a prismatic diffuser lit by two tubes.
* level0_light_off.png     - the same panel with the tubes out (flicker "off" frame).

One tile per block. Requires NumPy and Pillow.

    python3 tools/make_ceiling.py [--size 512] [--seed 2019]
"""
import argparse
import os

import numpy as np
from PIL import Image

from make_texture import periodic_noise

OUT = "src/main/resources/assets/backrooms/textures/block"

TILE = np.array([216, 209, 186], dtype=np.float64)    # aged, slightly yellow tile
TBAR = np.array([229, 226, 214], dtype=np.float64)    # painted steel grid
FLANGE = np.array([238, 237, 230], dtype=np.float64)  # troffer frame
DIFFUSER_ON = np.array([244, 246, 238], dtype=np.float64)
DIFFUSER_OFF = np.array([168, 169, 162], dtype=np.float64)


def edge_distance(size):
    i = np.arange(size) + 0.5
    d = np.minimum(i, size - i)
    return np.minimum(d[:, None], d[None, :])


def save(img, name):
    path = os.path.join(OUT, name)
    Image.fromarray(np.clip(img, 0, 255).round().astype(np.uint8), "RGB").save(path, optimize=True)
    print("wrote", path)


def tbar_layer(rng, size, img, bar):
    """Paint the half T-bar on every edge with a recess shadow just inside it."""
    d = edge_distance(size)[..., None]
    grain = 1 + 0.01 * rng.standard_normal((size, size))[..., None]
    on_bar = d < bar
    img = np.where(on_bar, TBAR * grain, img)
    # tile sits a little above the bar's flange: soft shadow just inside the bar
    shade = np.clip((d - bar) / (bar * 0.45), 0, 1)
    img = np.where(on_bar, img, img * (0.80 + 0.20 * shade))
    # bevel highlight on the bar's inner lip
    lip = np.exp(-((d - (bar - 1.2)) / 0.9) ** 2)
    return img * (1 + 0.05 * lip)


def ceiling_tile(rng, size):
    u = size / 512.0
    img = np.broadcast_to(TILE, (size, size, 3)).astype(np.float64).copy()

    shade = np.ones((size, size))
    # fissures: thin wandering cracks from the zero-crossings of stretched noise
    for scale, depth in ((6 * u, 0.20), (3.5 * u, 0.14)):
        n = periodic_noise(rng, (size, size), scale)
        worm = np.exp(-(n / 0.09) ** 2)
        gate = periodic_noise(rng, (size, size), 10 * u) > 0.3   # only in patches
        shade -= depth * worm * gate
    # pinholes
    pins = rng.random((size, size)) < 0.0035
    pins |= np.roll(pins, 1, 0) & (rng.random((size, size)) < 0.5)
    shade -= 0.22 * pins
    # fibre texture and gentle mottling
    shade += 0.030 * periodic_noise(rng, (size, size), 0.8 * u)
    shade += 0.012 * periodic_noise(rng, (size, size), 40 * u)
    img *= shade[..., None]
    return tbar_layer(rng, size, img, bar=12 * u)


def light_panel(rng, size, on):
    u = size / 512.0
    i = np.arange(size) + 0.5
    xx, yy = np.meshgrid(i, i)
    d = edge_distance(size)
    bar, flange = 12 * u, 30 * u

    diffuser = DIFFUSER_ON if on else DIFFUSER_OFF
    img = np.broadcast_to(diffuser, (size, size, 3)).astype(np.float64).copy()

    # prismatic diffuser: a fine grid of little pyramids
    period = 7 * u
    px = np.abs(((xx / period) % 1) - 0.5)
    py = np.abs(((yy / period) % 1) - 0.5)
    prism = (px + py) - 0.5
    img *= (1 + (0.035 if on else 0.05) * prism)[..., None]

    # two tubes behind the diffuser
    tubes = sum(np.exp(-((xx - c * size) / (46 * u)) ** 2) for c in (1 / 3, 2 / 3))
    if on:
        img = img + (np.array([255, 255, 250]) - img) * (0.75 * tubes)[..., None]
        # falloff toward the frame
        inner = np.clip((d - flange) / (70 * u), 0, 1)
        img *= (0.90 + 0.10 * inner)[..., None]
    else:
        img *= (1 - 0.08 * tubes)[..., None]   # dead tubes read as faint grey bars

    # metal flange of the fixture, with a dark seam where the diffuser sits
    on_flange = (d < flange)[..., None]
    img = np.where(on_flange, FLANGE * (1 + 0.008 * rng.standard_normal((size, size)))[..., None], img)
    seam = np.exp(-((d - flange) / (1.3 * u)) ** 2)
    img *= (1 - 0.30 * seam)[..., None]
    return tbar_layer(rng, size, img, bar=bar)


def main():
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--size", type=int, default=512)
    ap.add_argument("--seed", type=int, default=2019)
    a = ap.parse_args()
    rng = np.random.default_rng(a.seed)
    save(ceiling_tile(rng, a.size), "level0_ceiling_tile.png")
    save(light_panel(rng, a.size, on=True), "level0_light.png")
    save(light_panel(rng, a.size, on=False), "level0_light_off.png")


if __name__ == "__main__":
    main()
