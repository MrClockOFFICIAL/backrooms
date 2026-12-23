#!/usr/bin/env python3
"""Four more Level 0 wallpapers for the Level 0 update's finishes (original, procedural, seamless 512x512),
and every derived block for each (same pipeline as make_wallpapers2.py):

  diamond   a green-yellow field of small raised diamonds with a dot in each (the Arcade halls)
  leaf      a pale cream paper with a scatter of tone-on-tone leaves (the Pale halls)
  gilt      a gold damask on a deep cream ground, heavier than the old damask (the Manor)
  silver    a grey damask on a pale grey ground (the Waiting rooms)

    PYTHONPATH=tools python3 tools/make_wallpapers3.py
Then run make_baseboards.py, make_arches.py, make_crawl_holes_and_grate.py and make_outlet_hole.py
(their PAPERS lists include these four) so the baseboard, crown, arch, crawl-hole and outlet pieces exist.
"""
import numpy as np

import make_wallpapers as mw
import make_wallpapers2 as w2

N = mw.N
rng = np.random.default_rng(5050)
mw.rng = rng


def diamond():
    img = mw.paper((172, 178, 96), mottle=0.014)
    x, y = mw.grid()
    P = 64
    u, v = (x % P) - P / 2, (y % P) - P / 2
    d = (np.abs(u) + np.abs(v)) / (P / 2)
    edge = np.abs(d - 0.82) < 0.05
    dot = np.hypot(u, v) < 3.2
    img = mw.blend(img, mw.down(edge.astype(float)), (132, 142, 70), 0.7)
    img = mw.blend(img, mw.down(dot.astype(float)), (196, 190, 120), 0.8)
    mw.save("level0_wallpaper_diamond", img)


def leaf():
    img = mw.paper((226, 218, 188), mottle=0.012)
    x, y = mw.grid()
    for _ in range(46):
        cx, cy, a = rng.uniform(0, N), rng.uniform(0, N), rng.uniform(0, np.pi)
        dx, dy = mw.wrapped(x - cx), mw.wrapped(y - cy)
        c, s = np.cos(a), np.sin(a)
        u, v = dx * c + dy * s, -dx * s + dy * c
        L = rng.uniform(16, 26)
        body = (np.abs(v) < (1 - (u / L) ** 2).clip(0, 1) * L * 0.38) & (np.abs(u) < L)
        vein = (np.abs(v) < 0.7) & (np.abs(u) < L)
        img = mw.blend(img, mw.down(body.astype(float)), (206, 198, 164), 0.55)
        img = mw.blend(img, mw.down(vein.astype(float)), (190, 182, 148), 0.6)
    mw.save("level0_wallpaper_leaf", img)


def _damask(ground, ink, ink2, seed, scale):
    img = mw.paper(ground, mottle=0.012)
    x, y = mw.grid()
    P = scale
    u = (x % P) / P * 2 - 1
    v = (y % (P * 2)) / (P * 2) * 2 - 1
    r = np.hypot(u, v * 1.4)
    petals = np.abs(np.sin(np.arctan2(v, u) * 4)) * 0.55 + 0.18
    medallion = np.abs(r - petals) < 0.07
    inner = r < 0.12
    scroll = np.abs(np.abs(u) - 0.5 - 0.18 * np.sin(v * 7)) < 0.05
    img = mw.blend(img, mw.down((medallion | scroll).astype(float)), ink, 0.75)
    img = mw.blend(img, mw.down(inner.astype(float)), ink2, 0.8)
    return img


def gilt():
    mw.save("level0_wallpaper_gilt", _damask((222, 208, 160), (176, 144, 62), (150, 118, 44), 1, 128))


def green():
    """A flat deep-green painted wall (20 Dec: the attic hall's columns): a slightly mottled satin paint with a few brush streaks."""
    img = mw.paper((66, 106, 74), mottle=0.02, grain=0.01)
    x, y = mw.grid()
    for _ in range(36):                                                    # faint vertical roller streaks
        cx, w = rng.uniform(0, N), rng.uniform(2, 7)
        img = mw.blend(img, mw.down((np.abs(mw.wrapped(x - cx)) < w).astype(float)), (58, 96, 66), 0.18)
    mw.save("level0_wallpaper_green", img)


def silver():
    mw.save("level0_wallpaper_silver", _damask((200, 202, 200), (150, 154, 156), (126, 130, 134), 2, 128))


if __name__ == "__main__":
    diamond(); leaf(); gilt(); silver(); green()
    w2.NEW = {"diamond": "Diamond", "leaf": "Leaf", "gilt": "Gilt Damask", "silver": "Silver Damask", "green": "Green Paint"}
    w2.derived()
