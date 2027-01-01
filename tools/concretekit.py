"""What the scripts that make The Collective's concrete share: noise that tiles, formwork boards, streaks, blots."""
import sys
import zlib

import numpy as np

sys.path.insert(0, "tools")
from modelkit import R

P = 32
T = R + "textures/block/"
Y, X = np.mgrid[0:P, 0:P]
EDGE = np.clip(np.minimum.reduce([X, Y, P - 1 - X, P - 1 - Y]) / 5.0, 0, 1)          # 0 at the edges, 1 inside
SIDES = np.clip(np.minimum(X, P - 1 - X) / 5.0, 0, 1)


def rng(name):
    return np.random.default_rng(zlib.crc32(name.encode()))


def wrap(r, cells):
    """Smooth noise, 0 to 1, that tiles with itself."""
    g = r.random((cells, cells))
    t = np.arange(P) * cells / P
    i, f = t.astype(int), t % 1
    f = f * f * (3 - 2 * f)
    a, b = g[np.ix_(i, i)], g[np.ix_(i, (i + 1) % cells)]
    c, d = g[np.ix_((i + 1) % cells, i)], g[np.ix_((i + 1) % cells, (i + 1) % cells)]
    top, low = a + (b - a) * f[None], c + (d - c) * f[None]
    return top + (low - top) * f[:, None]


def ground(kind, tone, spread=.10, grit=.035):
    """What all of a kind's faces share."""
    r = rng(kind)
    v = 1 + spread * (wrap(r, 4) - .5) + spread * .6 * (wrap(r, 9) - .5)
    v += r.normal(0, grit, (P, P))
    pores = r.random((P, P)) > .985
    v[pores] *= .78
    return v[..., None] * np.array(tone, float)


def boards(a, kind, wide=8):
    """The planks of the formwork: a tone each, their grain, a dark joint with a bright lip where the wet concrete crept in."""
    r = rng(kind + "boards")
    for y in range(0, P, wide):
        a[y:y + wide] *= 1 + r.uniform(-.055, .055)
        grain = 1 + .05 * np.interp(np.arange(P), np.linspace(0, P, 9), np.r_[(g := r.uniform(-1, 1, 8)), g[0]])
        for k in range(1, wide): a[y + k] *= np.roll(grain, r.integers(0, 6))[:, None] ** (1 if k % 2 else -.6)
        a[y] *= .72
        a[y + 1] *= 1.07
    return a


def streaks(a, r, n, dark, tint=(1, 1, 1)):
    for _ in range(n):
        x, l, y0, wd = r.integers(6, P - 6), r.integers(10, 26), r.integers(1, 7), r.uniform(.8, 2.4)
        m = np.exp(-((X - x - np.sin(Y / 5.0 + x) * .6) / wd) ** 2) * np.clip((Y - y0) / 2, 0, 1) * np.clip(1 - (Y - y0) / l, 0, 1) * EDGE
        a *= 1 - (dark * m)[..., None] * np.array(tint, float)
    return a


def blot(a, r, amount, cells=3):
    m = np.clip((wrap(r, cells) - .5) * 4, 0, 1) * EDGE
    return a * (1 - amount * m)[..., None]
