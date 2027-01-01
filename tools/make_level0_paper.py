#!/usr/bin/env python3
"""Level 0's sixteen wallpapers as real old paper: the same designs and colours (kept clean in tools/level0_papers/),
printed in worn ink on a grainy sheet, hung in strips one block wide with a seam between them, bubbled, creased and yellowed.
Also the baseboard textures (the boards themselves are unchanged), and the picture for the crown molding and for the
stains and lifted seams that client/OldPaper.java lays over some of the walls.

    PYTHONPATH=tools python3 tools/make_level0_paper.py
"""
import glob
import os
import sys

import numpy as np
from PIL import Image

from make_texture import periodic_noise as noise

T = "src/main/resources/assets/backrooms/textures/block/"
MASTERS = "tools/level0_papers/"


def unit(a, lo=2, hi=98):
    p, q = np.percentile(a, [lo, hi])
    return np.clip((a - p) / (q - p + 1e-9), 0, 1)


def slope(h):
    """Light from above and a little to the left, on a wrapped height map."""
    return (np.roll(h, 1, 0) - np.roll(h, -1, 0)) * .8 + (np.roll(h, 1, 1) - np.roll(h, -1, 1)) * .45


def blur(a, s):
    f = [np.fft.fftfreq(n) for n in a.shape]
    r2 = f[0][:, None] ** 2 + f[1][None, :] ** 2
    return np.real(np.fft.ifft2(np.fft.fft2(a) * np.exp(-2 * (np.pi * s) ** 2 * r2)))


def aged(name):
    im = np.asarray(Image.open(MASTERS + name + ".png").convert("RGB"), float)
    n = im.shape[0]
    u = n / 512
    rng = np.random.default_rng(abs(hash(name)) % 1 + sum(map(ord, name)))
    keep = im.mean((0, 1))
    ground = np.stack([blur(im[..., c], 40 * u) for c in range(3)], -1)
    ink = im - ground                                                          # what is printed, lighter or darker than the sheet
    amount = unit(np.abs(blur(ink.mean(-1), .7 * u)), 20, 99)
    # the ink: spread a little into the paper, out of line by a hair, thin where the fibres stood up, rubbed away in patches
    spread = np.stack([blur(ink[..., c], .55 * u) for c in range(3)], -1)
    ghost = np.roll(spread, (round(1.6 * u), round(-1.2 * u)), (0, 1))
    pores = unit(noise(rng, (n, n), 1.1 * u))
    rub = np.clip((unit(noise(rng, (n, n), 26 * u)) - .62) * 3.2, 0, 1) * np.clip((unit(noise(rng, (n, n), 2.2 * u)) - .3) * 2.2, 0, 1)
    worn = np.clip(1.12 - .55 * np.clip((pores - .72) * 4, 0, 1) - .72 * rub, 0, 1.1)[..., None]
    out = ground * .5 + keep * .5 + spread * worn + ghost * .16
    # the sheet: long fibres, a laid grain, and the relief of whatever is under it
    fibre = noise(rng, (n, n // 4), .8 * u).repeat(4, 1) + noise(rng, (n // 6 * 1 or 1, n), .8 * u).repeat(6, 0)[:n] if n % 6 == 0 else noise(rng, (n, n // 4), .8 * u).repeat(4, 1)
    grit = rng.standard_normal((n, n))
    yy, xx = np.mgrid[0:n, 0:n] / n
    bubbles = np.clip(noise(rng, (n, n), 17 * u) - .75, 0, None)
    waves = noise(rng, (n, n), 38 * u)
    height = bubbles * 1.5 * u + waves * .8 * u + noise(rng, (n, n), 5 * u) * .13 * u + noise(rng, (n, n), 1.5 * u) * .06 * u + amount * .5 * u
    light = 1 + slope(height) * .16 + fibre * .010 + grit * .015
    # creases: a few thin folds where it was hung badly
    for _ in range(3):
        x0, y0, a, ln = rng.random(), rng.random(), rng.normal(np.pi / 2, .5), rng.uniform(.12, .34)
        dx, dy = (xx - x0 + .5) % 1 - .5, (yy - y0 + .5) % 1 - .5
        along, off = dx * np.cos(a) + dy * np.sin(a), -dx * np.sin(a) + dy * np.cos(a) + .012 * np.sin(18 * (dx + dy))
        fade = np.clip(1 - np.abs(along) / ln, 0, 1) ** .6
        light += fade * (np.exp(-((off - .0022) / .0018) ** 2) * .03 - np.exp(-((off + .0014) / .002) ** 2) * .055)
    out *= light[..., None]
    # yellowing: the sheet has gone brown in soft clouds, and where the paste came through beside the seams
    cloud = unit(noise(rng, (n, n), 60 * u))
    seam = np.minimum(xx, 1 - xx) * 512                                        # in 512ths from the joint between two strips
    glue = np.exp(-(seam / (9 + 7 * noise(rng, (n, 1), 14 * u))) ** 2) * np.clip(.55 + .5 * noise(rng, (n, 1), 9 * u), 0, 1.2)
    brown = np.clip((cloud - .45) * .32, 0, 1) + glue * .24
    out *= 1 - brown[..., None] * np.array([.16, .27, .52])
    speck = np.clip((noise(rng, (n, n), 1.3 * u) - 3.0) * 1.5, 0, 1) + np.clip((noise(rng, (n, n), 2.4 * u) - 3.2) * 2, 0, 1)
    out *= 1 - np.clip(speck, 0, 1)[..., None] * np.array([.28, .36, .46])     # foxing
    # the joint: one strip's edge in shadow, the other's catching the light, neither quite straight or shut
    wob = .5 * noise(rng, (n, 1), 20 * u)
    open_ = np.clip(.5 + .7 * noise(rng, (n, 1), 11 * u), .10, .9)
    sx = ((xx + .5) % 1 - .5) * 512 - wob
    out *= (1 - .34 * open_ * np.exp(-(sx / 1.0) ** 2))[..., None]
    out *= (1 + .13 * open_ * np.exp(-((sx - 2.3) / 1.2) ** 2))[..., None]
    out *= (1 - .07 * np.exp(-np.clip(-sx, 0, None) / 6) * (sx < 0))[..., None]
    if name in ("level0_wallpaper", "level0_wallpaper_stained"): out = out * .30 + (im * (1 + .03 * (cloud[..., None] - .5) * 2) + grit[..., None] * 2.2) * .70      # the classic is a clean, flat paper [28 Dec: "more like the previous version"]
    out *= (keep.mean() / out.mean()) * .985                                   # as light as it was: the rooms keep their colour
    return np.clip(out, 0, 255).astype(np.uint8)


def boards():
    """The same papers over their old white (or dark wood) baseboards. The cream one has a skirting of its own (make_level0_photo.py)."""
    dark = {"level0_wallpaper_gilt": (62, 42, 30), "level0_wallpaper_silver": (54, 40, 32)}
    for f in sorted(glob.glob(MASTERS + "*.png")):
        name = os.path.basename(f)[:-4]
        paper = np.asarray(Image.open(T + name + ".png").convert("RGB"), float)
        n = paper.shape[0]
        old = np.asarray(Image.open(T + name + "_baseboard.png").convert("RGB").resize((n, n), Image.LANCZOS), float)
        h = round(n * (2.5 if name != "level0_wallpaper_cream" else 1.45) / 16) + 1
        out = paper.copy()
        out[n - h:] = old[n - h:]                                              # the board itself stays as it was
        out[n - h - round(n * .02):n - h] *= np.linspace(1, .84, round(n * .02))[:, None, None]
        Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), "RGB").save(T + name + "_baseboard.png", optimize=True)


def molding():
    """The crown molding, unrolled: four blocks long, and from the ceiling (top) down its face to the wall (bottom)."""
    w, h = 1024, 96
    rng = np.random.default_rng(1908)
    yy, xx = np.mgrid[0:h, 0:w]
    v = yy / h
    c = np.zeros((h, w, 3)) + np.array([236, 229, 206.])
    cloud = unit(noise(rng, (h, w), 40))
    c *= 1 - (np.clip(cloud - .35, 0, 1) * .55)[..., None] * np.array([.10, .16, .34])
    brush = noise(rng, (h, w // 8), .9).repeat(8, 1)
    c *= (1 + brush * .012 + rng.standard_normal((h, w)) * .012)[..., None]
    # dust lying in the hollows and along the top of each bead, dirt run down from the ceiling
    for at, wd, k in ((.10, .035, .30), (.17, .03, .26), (.62, .035, .30), (.86, .03, .26), (.985, .02, .42)):
        c *= 1 - (np.exp(-((v - at) / wd) ** 2) * k * np.clip(.75 + .45 * noise(rng, (1, w), 22), .2, 1.4))[..., None] * np.array([.75, .85, 1.])
    run = np.clip(noise(rng, (1, w), 2.2) - 1.7, 0, 1) * np.clip(1.15 - v * rng.uniform(.6, 1.1), 0, 1)
    c *= 1 - np.clip(run, 0, 1)[..., None] * np.array([.30, .38, .52])
    # hairline cracks across it, one butt joint, and paint gone to bare wood in chips
    for x in rng.integers(0, w, 9):
        path = x + np.cumsum(blur(rng.normal(0, 1.1, (h, 1)), 2)[:, 0])
        c *= 1 - (np.exp(-((xx - path[:, None]) / .8) ** 2) * .30)[..., None]
    c *= 1 - (np.exp(-((xx - 611) / 1.0) ** 2) * .62)[..., None]
    c *= 1 + (np.exp(-((xx - 613.4) / 1.0) ** 2) * .08)[..., None]
    flake = noise(rng, (h, w), 4.2) + .55 * noise(rng, (h, w), 1.3) + .7 * np.exp(-((v - .93) / .12) ** 2) + .5 * np.exp(-((v - .04) / .06) ** 2) + .55 * noise(rng, (1, w), 60)
    chip = np.clip((flake - 3.05) * 5, 0, 1)
    edge = np.clip((flake - 2.86) * 6, 0, 1) - chip
    wood = np.array([140, 108, 72.]) * (1 + .12 * noise(rng, (h, w // 16), 1.).repeat(16, 1) + .05 * rng.standard_normal((h, w)))[..., None]
    c = c * (1 - chip[..., None]) + wood * chip[..., None]
    c *= 1 - (np.clip(edge, 0, 1) * .25 * (np.roll(chip, 2, 0) > .3))[..., None]
    c *= 1 + (np.clip(edge, 0, 1) * .06)[..., None]
    return np.clip(c, 0, 255).astype(np.uint8)


def skirting():
    """The baseboards, unrolled: four blocks long; the painted one above, the dark wood one below. From the wall over the top to the floor."""
    w, h = 1024, 96
    out = []
    for dark in (False, True):
        rng = np.random.default_rng(1911 + dark)
        yy, xx = np.mgrid[0:h, 0:w]
        v = yy / h
        c = np.zeros((h, w, 3)) + (np.array([74, 50, 35.]) if dark else np.array([243, 238, 221.]))
        brush = noise(rng, (h, w // 8), .9).repeat(8, 1)
        c *= (1 + brush * (.05 if dark else .012) + rng.standard_normal((h, w)) * .012)[..., None]
        if dark: c *= (1 + .10 * noise(rng, (h, w // 32), 1.2).repeat(32, 1))[..., None]
        cloud = unit(noise(rng, (h, w), 40))
        c *= 1 - (np.clip(cloud - .4, 0, 1) * .4)[..., None] * np.array([.10, .15, .30])
        # dust on the top edge and in the groove; dirt over the quarter-round and up from the floor, where the mop and the shoes get
        for at, wd, k in ((.05, .05, .30), (.215, .022, .34), (.745, .02, .42)):
            c *= 1 - (np.exp(-((v - at) / wd) ** 2) * k * np.clip(.75 + .45 * noise(rng, (1, w), 22), .2, 1.4))[..., None] * np.array([.75, .85, 1.])
        low = np.clip((v - .52) / .48, 0, 1) ** 1.6 * np.clip(.55 + .35 * noise(rng, (1, w), 45) + .22 * noise(rng, (h, w), 7), 0, 1.3)
        c *= 1 - low[..., None] * np.array([.24, .31, .43])
        # black heel marks, scratches
        for _ in range(26):
            x0, y0, ln, sl, k = rng.uniform(0, w), rng.uniform(.34, .72) * h, rng.uniform(8, 46), rng.uniform(-.16, .16), rng.uniform(.12, .5)
            dx = (xx - x0 + w / 2) % w - w / 2
            c *= 1 - (np.exp(-((yy - y0 - dx * sl) / rng.uniform(.7, 2.2)) ** 2) * np.clip((ln - np.abs(dx)) / 6, 0, 1) * k)[..., None]
        # one butt joint; paint knocked off along the edges
        c *= 1 - (np.exp(-((xx - 417) / 1.) ** 2) * .55 * (v < .74))[..., None]
        flake = noise(rng, (h, w), 4.) + .55 * noise(rng, (h, w), 1.3) + .8 * np.exp(-((v - .13) / .05) ** 2) + .7 * np.exp(-((v - .76) / .06) ** 2) + .5 * noise(rng, (1, w), 60)
        chip, edge = np.clip((flake - 3.0) * 5, 0, 1), np.clip((flake - 2.8) * 6, 0, 1)
        wood = np.array([150, 112, 76.]) * (1 + .12 * noise(rng, (h, w // 16), 1.).repeat(16, 1) + .05 * rng.standard_normal((h, w)))[..., None]
        c = c * (1 - chip[..., None]) + wood * chip[..., None]
        c *= 1 - ((edge - chip).clip(0, 1) * .22 * (np.roll(chip, 2, 0) > .3))[..., None]
        out.append(c)
    return np.clip(np.concatenate(out), 0, 255).astype(np.uint8)


def marks():
    """Eight marks to lay over a block of wall (4 x 2): water runs, tide rings, a hand-high smear, mildew, scuffs. Brown on clear."""
    n = 256
    sheet = np.zeros((2 * n, 4 * n, 4))
    yy, xx = np.mgrid[0:n, 0:n] / n
    for i in range(8):
        rng = np.random.default_rng(300 + i)
        nz = lambda s: noise(rng, (n, n), s)
        inside = np.clip(np.minimum(np.minimum(xx, 1 - xx), np.minimum(yy, 1 - yy)) * 9, 0, 1)
        col = np.array([104, 78, 34.])
        if i < 3:                                                              # runs, from the top of the block down
            a = np.zeros((n, n))
            for _ in range(3 + i * 2):
                x0, w_, ln = rng.uniform(.18, .82), rng.uniform(.012, .05), rng.uniform(.35, .95)
                path = x0 + .016 * noise(rng, (n, 1), 34)
                d = np.abs(xx - path) / (w_ * (1 - .35 * yy / ln).clip(.3))
                body = np.clip(1 - d, 0, 1) ** .6 * .26 + np.exp(-((d - .85) / .2) ** 2) * .22
                a = np.maximum(a, body * (yy < ln) * np.clip((ln - yy) * 3, 0, 1) * np.clip(1.1 - yy * .55, 0, 1))
            a *= np.clip(np.minimum(xx, 1 - xx) * 9, 0, 1)
        elif i < 6:                                                            # tide rings: a pale middle and a hard brown rim, dried two or three times
            a = np.zeros((n, n))
            cx, cy = rng.uniform(.42, .58), rng.uniform(.42, .58)
            r = np.hypot((xx - cx) * rng.uniform(.9, 1.3), yy - cy) + .030 * nz(40) + .008 * nz(13) + .0015 * nz(4)
            for R, k in ((.33, .62), (.27, .34), (.20, .26)):
                a = np.maximum(a, np.exp(-((r - R) / .008) ** 2) * k + np.clip(1 - r / R, 0, 1) ** .25 * (r < R) * .13 + np.exp(-np.clip(R - r, 0, 9) / .035) * (r < R) * k * .4)
        elif i == 6:                                                           # mildew
            a = np.clip((nz(5) + .8 * nz(17) - 1.35) * .8, 0, .62) * np.clip(1.25 - np.hypot(xx - .5, yy - .5) * 2.6, 0, 1)
            col = np.array([46, 50, 34.])
        else:                                                                  # where hands and backs have rubbed along it
            a = np.clip(.26 + .13 * noise(rng, (n, n // 8), 1.4).repeat(8, 1) + .1 * nz(20), 0, .5) * np.exp(-((yy - .5 + .05 * np.sin(xx * 5)) / .16) ** 2)
            col = np.array([72, 58, 38.])
        a = a * (inside if i >= 3 else np.clip(inside + (yy < .5), 0, 1) * np.clip(np.minimum(xx, 1 - xx) * 9, 0, 1))
        cell = np.zeros((n, n, 4))
        cell[..., :3] = col * (1 + .06 * nz(3))[..., None]
        cell[..., 3] = np.clip(a * (1 + .12 * nz(1.2)), 0, 1) * 255
        sheet[i // 4 * n:i // 4 * n + n, i % 4 * n:i % 4 * n + n] = cell
    return np.clip(sheet, 0, 255).astype(np.uint8)


if __name__ == "__main__":
    for f in sorted(glob.glob(MASTERS + "*.png")):
        name = os.path.basename(f)[:-4]
        Image.fromarray(aged(name), "RGB").save(T + name + ".png", optimize=True)
    boards()
    Image.fromarray(molding(), "RGB").save(T + "level0_molding.png", optimize=True)
    Image.fromarray(skirting(), "RGB").save(T + "level0_skirting.png", optimize=True)
    Image.fromarray(marks(), "RGBA").save(T + "level0_paper_marks.png", optimize=True)
