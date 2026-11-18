#!/usr/bin/env python3
"""Generate the five extra Level 0 wallpapers (the classic chevron is make_texture.py).

All are seamless 512x512 tiles in the same family of faded olive-mustard, drawn
procedurally (originals in common wallpaper styles):

  dots           a half-drop grid of tiny diamonds
  floral         scattered sprigs: thin stems, grey-green leaves, dusty rose buds
  floral_stripe  narrow trailing-flower stripes between wide plain stripes
  grasscloth     fine irregular vertical fibres
  damask         a symmetric tone-on-tone medallion in a half-drop repeat

Requires NumPy and Pillow.

    python3 tools/make_wallpapers.py
"""
import numpy as np
from PIL import Image

from make_texture import periodic_noise

N = 512
SS = 2                                    # supersampling for smooth edges
OUT = "src/main/resources/assets/backrooms/textures/block/"
rng = np.random.default_rng(526)


def paper(base, mottle=0.012, grain=0.012):
    """Aged paper: a flat colour with soft mottling and fine grain (all wrap-around)."""
    shade = 1 + periodic_noise(rng, (N, N), 70) * mottle + periodic_noise(rng, (N, N), 12) * mottle * 0.6
    shade += rng.standard_normal((N, N)) * grain
    return np.asarray(base, np.float64)[None, None, :] * shade[..., None]


def blend(img, mask, color, strength=1.0):
    m = np.clip(mask, 0, 1)[..., None] * strength
    return img * (1 - m) + np.asarray(color, np.float64) * m


def down(a):
    return a.reshape(N, SS, N, SS).mean(axis=(1, 3))


def grid():
    c = (np.arange(N * SS) + 0.5) / SS
    return np.meshgrid(c, c)     # x, y in tile pixels


def wrapped(d, period=N):
    return (d + period / 2) % period - period / 2


def save(name, img):
    Image.fromarray(np.clip(img, 0, 255).round().astype(np.uint8), "RGB").save(OUT + name + ".png", optimize=True)
    print("wrote", OUT + name + ".png")


# ------------------------------------------------------------------ dots

def dots():
    img = paper((196, 186, 118))
    x, y = grid()
    period = 32
    col = np.floor(x / period)
    yo = y + (col % 2) * period / 2                       # half-drop
    dx = wrapped(x - (col + 0.5) * period, period)
    dy = (yo % period) - period / 2
    diamond = (np.abs(dx) + np.abs(dy)) < 3.2
    img = blend(img, down(diamond.astype(float)), (142, 144, 92), 0.85)
    save("level0_wallpaper_dots", img)


# ------------------------------------------------------------------ helpers for drawing strokes

def stroke(mask, pts, width):
    """Draw a polyline of (x, y) tile coords into a supersampled mask, wrapping at edges."""
    H = mask.shape[0]
    for (x0, y0), (x1, y1) in zip(pts[:-1], pts[1:]):
        steps = int(max(abs(x1 - x0), abs(y1 - y0)) * SS * 2) + 1
        for t in np.linspace(0, 1, steps):
            cx, cy = (x0 + (x1 - x0) * t) * SS, (y0 + (y1 - y0) * t) * SS
            r = width * SS / 2
            for ox in range(int(-r) - 1, int(r) + 2):
                for oy in range(int(-r) - 1, int(r) + 2):
                    if ox * ox + oy * oy <= r * r:
                        mask[int(cy + oy) % H, int(cx + ox) % H] = 1


def blob(mask, cx, cy, rx, ry, angle=0.0):
    """Filled ellipse (wrapping)."""
    H = mask.shape[0]
    R = int(max(rx, ry) * SS) + 2
    ca, sa = np.cos(angle), np.sin(angle)
    oy, ox = np.mgrid[-R:R + 1, -R:R + 1] / SS
    u = (ox * ca + oy * sa) / rx
    v = (-ox * sa + oy * ca) / ry
    inside = u * u + v * v <= 1
    ys = (np.arange(-R, R + 1) + int(cy * SS)) % H
    xs = (np.arange(-R, R + 1) + int(cx * SS)) % H
    mask[np.ix_(ys, xs)] = np.maximum(mask[np.ix_(ys, xs)], inside)


def sprig(stems, leaves, buds, blue, cx, cy, scale, rng_):
    """A small flowering sprig: curved stem, a few leaves, a cluster of buds at the tip."""
    ang = rng_.uniform(0, 2 * np.pi)
    length = rng_.uniform(18, 30) * scale
    bend = rng_.uniform(-0.9, 0.9)
    pts = []
    for t in np.linspace(0, 1, 8):
        a = ang + bend * t
        pts.append((cx + np.cos(a) * length * t, cy + np.sin(a) * length * t))
    stroke(stems, pts, 1.1)
    for k in range(4 + int(rng_.integers(0, 3))):
        t = rng_.uniform(0.15, 0.9)
        px, py = pts[int(t * 7)]
        side = 1 if k % 2 else -1
        la = ang + bend * t + side * 1.0
        blob(leaves, px + np.cos(la) * 3.2 * scale, py + np.sin(la) * 3.2 * scale, 3.4 * scale, 1.4 * scale, la)
    tx, ty = pts[-1]
    target = blue if rng_.random() < 0.25 else buds
    for k in range(4 + int(rng_.integers(0, 3))):
        blob(target, tx + rng_.normal(0, 2.0 * scale), ty + rng_.normal(0, 2.0 * scale), 1.5 * scale, 1.5 * scale)


# ------------------------------------------------------------------ floral

def floral():
    img = paper((200, 188, 124))
    shape = (N * SS, N * SS)
    stems, leaves, buds, blue = (np.zeros(shape) for _ in range(4))
    cell = 48
    for gy in range(N // cell + 1):
        for gx in range(N // cell + 1):
            for k in range(3):
                cx = (gx * cell + rng.uniform(0, cell)) % N
                cy = (gy * cell + rng.uniform(0, cell)) % N
                sprig(stems, leaves, buds, blue, cx, cy, 1.15, rng)
    img = blend(img, down(leaves), (140, 146, 96), 0.75)
    img = blend(img, down(stems), (120, 122, 80), 0.8)
    img = blend(img, down(buds), (184, 128, 108), 0.8)
    img = blend(img, down(blue), (128, 136, 140), 0.75)
    save("level0_wallpaper_floral", img)


# ------------------------------------------------------------------ floral stripe

def floral_stripe():
    img = paper((198, 188, 122))
    x, y = grid()
    period = 64
    xb = wrapped(x, period)                               # 0 at the centre of each floral band
    ax = np.abs(xb)
    lines = ((ax > 9) & (ax < 10.5)) | ((ax > 13) & (ax < 14))
    wide = (ax > 18).astype(float)
    img = img * (1 + 0.04 * down(wide))[..., None]        # the plain stripes are a shade lighter
    img = blend(img, down(lines.astype(float)), (150, 148, 96), 0.7)
    img = blend(img, down((ax < 8.5).astype(float)), (182, 172, 110), 0.5)
    shape = (N * SS, N * SS)
    stems, leaves, buds, blue = (np.zeros(shape) for _ in range(4))
    for b in range(N // period):
        cx = b * period
        pts = [(cx + 3.5 * np.sin(yy / 18 + b), yy) for yy in np.linspace(0, N, 120)]
        stroke(stems, pts, 1.0)
        for yy in range(int(rng.integers(0, 16)), N, 16):
            side = 1 if (yy // 16) % 2 else -1
            sx = cx + 3.5 * np.sin(yy / 18 + b)
            blob(leaves, sx + side * 3.5, yy, 2.8, 1.2, side * 0.6)
            if (yy // 16) % 3 == 0:
                target = blue if rng.random() < 0.3 else buds
                for k in range(4):
                    blob(target, sx - side * 3 + rng.normal(0, 1.4), yy + 4 + rng.normal(0, 1.4), 1.3, 1.3)
    img = blend(img, down(leaves), (136, 144, 94), 0.75)
    img = blend(img, down(stems), (118, 120, 80), 0.8)
    img = blend(img, down(buds), (180, 124, 106), 0.8)
    img = blend(img, down(blue), (126, 134, 140), 0.75)
    save("level0_wallpaper_floral_stripe", img)


# ------------------------------------------------------------------ grasscloth

def grasscloth():
    img = paper((190, 182, 116), mottle=0.02)
    fibres = np.zeros((N, N))
    # vertical fibres: noise that is fine across and long down (rows repeated), wrap-around both ways
    for rows, scale_x, amp in ((128, 0.5, 0.02), (64, 1.2, 0.018), (32, 2.5, 0.012)):
        fibres += np.repeat(periodic_noise(rng, (rows, N), scale_x), N // rows, axis=0) * amp
    slubs = np.repeat(periodic_noise(rng, (N, N // 8), 2), 8, axis=1) * 0.006     # thicker threads
    tint = np.clip(np.repeat(periodic_noise(rng, (N // 4, N), 3), 4, axis=0), 0, None)[..., None] * np.array([-2, 1, -2])
    save("level0_wallpaper_grasscloth", img * (1 + fibres + slubs)[..., None] + tint)


# ------------------------------------------------------------------ damask

def spiral(mask, cx, cy, r0, turns, width, direction=1):
    pts = []
    for t in np.linspace(0, 1, 60):
        a = direction * t * turns * 2 * np.pi
        r = r0 * (1 - 0.85 * t)
        pts.append((cx + np.cos(a) * r, cy + np.sin(a) * r))
    stroke(mask, pts, width)


def damask_cell(C=128):
    """One medallion drawn on its right half and mirrored, like printed damask."""
    m = np.zeros((C * SS, C * SS))
    mid = C / 2
    # stem and tulip crown
    stroke(m, [(mid, 108), (mid, 40)], 3.0)
    for k, (dx, dy, rx, ry, a) in enumerate(((0, 30, 5, 12, 0), (6, 34, 4, 11, 0.45), (11, 40, 3.5, 9, 0.9))):
        blob(m, mid + dx, dy, rx, ry, a)
    blob(m, mid, 50, 9, 6)
    # acanthus leaves sweeping out and curling up, getting smaller toward the tip
    path = [(mid + 4, 78), (mid + 16, 70), (mid + 28, 64), (mid + 38, 54), (mid + 42, 42), (mid + 38, 32)]
    for k, ((x0, y0), (x1, y1)) in enumerate(zip(path[:-1], path[1:])):
        a = np.arctan2(y1 - y0, x1 - x0)
        blob(m, (x0 + x1) / 2, (y0 + y1) / 2, 8 - k, 3.6 - 0.4 * k, a)
        blob(m, (x0 + x1) / 2 + np.cos(a + 1.4) * 4, (y0 + y1) / 2 + np.sin(a + 1.4) * 4, 3.5 - 0.4 * k, 1.6, a + 0.9)
    spiral(m, mid + 34, 30, 7, 1.3, 1.8, -1)
    # lower leaves and a scroll at the base
    for k, (cx, cy, rx, ry, a) in enumerate(((mid + 12, 100, 10, 3.5, 0.35), (mid + 24, 108, 7, 3, 0.7))):
        blob(m, cx, cy, rx, ry, a)
    spiral(m, mid + 34, 100, 8, 1.2, 1.8, 1)
    # berries
    for bx, by in ((mid + 20, 46), (mid + 24, 50), (mid + 19, 52), (mid + 44, 74), (mid + 47, 79)):
        blob(m, bx, by, 2.2, 2.2)
    # a ring of tiny dots framing it (the ogee)
    for t in np.linspace(-0.95, 0.95, 15):
        a = t * np.pi / 2
        blob(m, mid + np.sin(a) * 58, C / 2 - np.cos(a) * 0 + t * 60, 1.3, 1.3)
    m = np.maximum(m, m[:, ::-1])                      # mirror left-right
    return m


def damask():
    img = paper((200, 190, 118), mottle=0.015)
    C = 128
    cell = damask_cell(C)
    big = np.zeros((N * SS, N * SS))
    for col in range(N // C):
        for row in range(N // C):
            y0 = (row * C + (col % 2) * C // 2) * SS
            ys = (np.arange(C * SS) + y0) % (N * SS)
            xs = np.arange(C * SS) + col * C * SS
            big[np.ix_(ys, xs)] = np.maximum(big[np.ix_(ys, xs)], cell)
    m = down(big)
    img = blend(img, m, (166, 158, 90), 0.75)
    save("level0_wallpaper_damask", img)


if __name__ == "__main__":
    dots()
    floral()
    floral_stripe()
    grasscloth()
    damask()
