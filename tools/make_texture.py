#!/usr/bin/env python3
"""Generate the Backrooms Level 0 wallpaper texture.

Procedurally recreates the mono-yellow wallpaper: straight vertical stripe bands
with small arrow cut-outs, and stacked double chevrons in the wide panels between
them whose arms run out to meet the stripe lines, staggered column to column.
`row_jagger` can roughen edges into an ikat-style feathering; it is currently
unused because the design calls for clean, straight lines.

Everything is periodic in both directions, so the output tiles seamlessly
across blocks.  Requires NumPy and Pillow.

    python3 tools/make_texture.py [out.png] [--size 2048] [--repeats 8] [--seed 1979]
"""
import argparse

import numpy as np
from PIL import Image

BASE = np.array([219, 197, 108], dtype=np.float64)   # wallpaper yellow
MOTIF = np.array([193, 170, 84], dtype=np.float64)   # darker ochre print


def periodic_noise(rng, shape, scale):
    """Smooth noise that wraps around; `scale` is the feature size in pixels."""
    white = rng.standard_normal(shape)
    freqs = np.meshgrid(*[np.fft.fftfreq(n) for n in shape], indexing="ij")
    r2 = sum(f * f for f in freqs)
    spec = np.fft.fftn(white) * np.exp(-r2 * (np.pi * scale) ** 2 / 2)
    out = np.real(np.fft.ifftn(spec))
    return out / (out.std() + 1e-9)


def row_jagger(rng, mask, ss, amp, bundle_px, drift_scale):
    """Ikat edge: shift each thread bundle sideways and widen it unevenly."""
    h, w = mask.shape
    want = max(1, round(bundle_px * ss))
    rows_per = min((d for d in range(1, h + 1) if h % d == 0), key=lambda d: abs(d - want))
    nb = h // rows_per  # exact divisor keeps the pattern seamless top-to-bottom
    drift = periodic_noise(rng, (nb,), drift_scale / bundle_px) * amp * 0.6
    shift = np.round((drift + rng.normal(0, amp * 0.35, nb)) * ss).astype(int)
    grow_l = np.round(np.abs(rng.normal(0, amp * 0.55, nb)) * ss).astype(int)
    grow_r = np.round(np.abs(rng.normal(0, amp * 0.55, nb)) * ss).astype(int)
    rep = h // nb
    shift, grow_l, grow_r = (np.repeat(a, rep)[:h] for a in (shift, grow_l, grow_r))
    cols = np.arange(w)[None, :]
    rows = np.arange(h)[:, None]
    out = mask[rows, (cols - shift[:, None]) % w]
    out = np.maximum(out, mask[rows, (cols - shift[:, None] + grow_l[:, None]) % w])
    out = np.maximum(out, mask[rows, (cols - shift[:, None] - grow_r[:, None]) % w])
    return out


def chevron(x, y, cx, cy, half_w, slope, thick, period_y):
    """Up-pointing chevron arm band, wrapped vertically and every 512 units across."""
    dy = (y - cy + period_y / 2) % period_y - period_y / 2
    dx = np.abs((x - cx + 256) % 512 - 256)
    v = dy - slope * dx
    return ((v >= 0) & (v <= thick) & (dx <= half_w)).astype(np.float64)


def build(size=2048, seed=1979, ss=3, repeats=8):
    rng = np.random.default_rng(seed)
    u = size / 512.0                    # design is laid out in 512-px units
    n = size * ss
    # the 512-unit design is periodic, so scaling coordinates by `repeats`
    # packs that many copies of it across (and down) one block face
    coords = (np.arange(n) + 0.5) / ss / u * repeats
    x, y = np.meshgrid(coords, coords)  # y grows downward

    col_period = 256.0
    xb = (x + col_period / 2) % col_period - col_period / 2   # 0 at band centre
    ax = np.abs(xb)

    # --- stripe bands -------------------------------------------------------
    band = (ax <= 13).astype(np.float64)
    # small arrow cut-outs running up the middle of the band
    cut = chevron(xb, y, 0, 6, 8.5, 0.9, 6.5, 32)
    band = np.clip(band - np.clip(cut, 0, 1), 0, 1)
    lines = ((ax >= 18.5) & (ax <= 22.0)) | ((ax >= 28.0) & (ax <= 30.0))
    band = np.maximum(band, lines.astype(np.float64))

    # --- chevron motifs ----------------------------------------------------
    # Arms span the whole panel: from the panel centre (128 from a band centre)
    # out to x=28 from the band centre, i.e. into the outer stripe line (28..30),
    # so each chevron joins the lines on both sides of its panel.
    chev = np.zeros_like(x)
    reach = col_period / 2 - 28.0
    for cx, cy in ((128, 50), (384, 50 + 128)):
        for off, t in ((0, 18), (36, 15)):
            chev = np.maximum(chev, chevron(x, y, cx, cy + off, reach, 0.55, t, 256))

    # ikat print is never solid: streaky thread-to-thread density
    streak = periodic_noise(rng, (n, 1), 0.7 * ss)[:, :1] * 0.06
    streak = streak + periodic_noise(rng, (n, n // 8), 1.2 * ss).repeat(8, axis=1) * 0.05
    print_mask = np.maximum(band, chev) * np.clip(0.93 + streak, 0, 1)

    # --- downsample (antialias) ---------------------------------------------
    def down(a):
        return a.reshape(size, ss, size, ss).mean(axis=(1, 3))

    m = down(print_mask)[..., None]
    img = BASE * (1 - m) + MOTIF * m

    # --- aged paper: mottling, fibres, grain (all wrap-around) --------------
    mott = periodic_noise(rng, (size, size), 90 * u) * 0.010
    mott += periodic_noise(rng, (size, size), 14 * u) * 0.006
    fibre = periodic_noise(rng, (size, size // 2), 0.6 * u).repeat(2, axis=1)
    fibre = fibre * 0.006 + periodic_noise(rng, (size // 4, size), 0.5 * u).repeat(4, axis=0) * 0.008
    grain = rng.standard_normal((size, size)) * 0.012
    shade = 1 + mott + fibre + grain
    # slightly warmer/greyer where the paper is darker, like old glue stains
    img = img * shade[..., None]
    img[..., 2] -= np.clip(-mott - 0.008, 0, None)[...] * 250.0

    return Image.fromarray(np.clip(img, 0, 255).round().astype(np.uint8), "RGB")


def main():
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("out", nargs="?",
                    default="src/main/resources/assets/backrooms/textures/block/level0_wallpaper.png")
    ap.add_argument("--size", type=int, default=2048)
    ap.add_argument("--repeats", type=int, default=8,
                    help="pattern repeats per block face (higher = smaller, denser pattern)")
    ap.add_argument("--seed", type=int, default=1979)
    a = ap.parse_args()
    build(a.size, a.seed, repeats=a.repeats).save(a.out, optimize=True)
    print("wrote", a.out)


if __name__ == "__main__":
    main()
