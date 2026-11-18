#!/usr/bin/env python3
"""Generate Momo's entity texture and spawn egg.

The texture follows the UV layout in MomoModel (64x64 texture units) and is drawn at
4x that resolution (256x256) for detail. Momo is an original design: a gaunt, pale
figure in a stained, once-yellow nightgown, with long black hair over a hollow-eyed
face and long grey-tipped fingers. Requires NumPy and Pillow.

    python3 tools/make_momo.py
"""
import numpy as np
from PIL import Image

from make_texture import periodic_noise

S = 4                      # pixels per texture unit
W = H = 64 * S
OUT = "src/main/resources/assets/backrooms/textures/"
rng = np.random.default_rng(1404)
img = np.zeros((H, W, 4), np.float64)

SKIN = np.array([200, 196, 182])
HAIR = np.array([17, 15, 15])
GOWN = np.array([182, 170, 128])


def noise(h, w, scale, amp):
    return periodic_noise(rng, (h, w), scale) * amp


def faces(u, v, w, h, d):
    """Pixel rectangles (x0, y0, x1, y1) of a Minecraft box's six UV faces."""
    f = {
        "top": (u + d, v, u + d + w, v + d),
        "bottom": (u + d + w, v, u + d + w + w, v + d),
        "right": (u, v + d, u + d, v + d + h),
        "front": (u + d, v + d, u + d + w, v + d + h),
        "left": (u + d + w, v + d, u + d + w + d, v + d + h),
        "back": (u + d + w + d, v + d, u + d + w + d + w, v + d + h),
    }
    return {k: tuple(int(round(c * S)) for c in r) for k, r in f.items()}


def fill(rect, color, grain=0.05, scale=1.5):
    x0, y0, x1, y1 = rect
    h, w = y1 - y0, x1 - x0
    if h <= 0 or w <= 0:
        return
    shade = 1 + noise(h, w, scale, grain) + rng.normal(0, grain * 0.4, (h, w))
    img[y0:y1, x0:x1, :3] = np.asarray(color)[None, None, :] * shade[..., None]
    img[y0:y1, x0:x1, 3] = 255


def box(u, v, w, h, d, color, **kw):
    for r in faces(u, v, w, h, d).values():
        fill(r, color, **kw)
    return faces(u, v, w, h, d)


def vgrad(rect, top, bottom):
    """Multiply a face by a vertical brightness ramp."""
    x0, y0, x1, y1 = rect
    ramp = np.linspace(top, bottom, y1 - y0)[:, None, None]
    img[y0:y1, x0:x1, :3] *= ramp


def ragged_bottom(rect, depth):
    """Cut an uneven, strand-like lower edge (transparent pixels)."""
    x0, y0, x1, y1 = rect
    for x in range(x0, x1):
        cut = int(abs(rng.normal(0, depth * 0.6)) + rng.random() * depth * 0.5)
        if cut:
            img[y1 - cut:y1, x, 3] = 0


def streaks(rect, color, n, amp=1.0):
    """Hair strands: thin vertical lighter lines."""
    x0, y0, x1, y1 = rect
    for _ in range(n):
        x = rng.integers(x0, x1)
        a = rng.integers(y0, y1 - 2)
        b = min(y1, a + rng.integers(4, max(5, (y1 - y0))))
        img[a:b, x, :3] = img[a:b, x, :3] * (1 - 0.6 * amp) + np.asarray(color) * 0.6 * amp


def stains(rect, n, color=(110, 92, 58), size=(3, 9)):
    x0, y0, x1, y1 = rect
    yy, xx = np.mgrid[y0:y1, x0:x1]
    for _ in range(n):
        cx, cy = rng.uniform(x0, x1), rng.uniform(y0, y1)
        r = rng.uniform(*size)
        m = np.exp(-(((xx - cx) ** 2 + (yy - cy) ** 2) / (r * r))) * rng.uniform(0.25, 0.55)
        img[y0:y1, x0:x1, :3] = img[y0:y1, x0:x1, :3] * (1 - m[..., None]) + np.asarray(color) * m[..., None]


# ---------------------------------------------------------------- head (face)
head = box(0, 0, 6, 7, 6, HAIR, grain=0.15)          # sides/back/top are under the hair anyway
x0, y0, x1, y1 = head["front"]
fill(head["front"], SKIN, grain=0.04)
vgrad(head["front"], 1.02, 0.86)
fy = lambda t: y0 + int(t * S)
fx = lambda t: x0 + int(t * S)
yy, xx = np.mgrid[y0:y1, x0:x1]
# sunken cheeks and temples
for cx in (0.9, 5.1):
    m = np.exp(-(((xx - fx(cx)) / (1.2 * S)) ** 2 + ((yy - fy(4.6)) / (1.4 * S)) ** 2)) * 0.25
    img[y0:y1, x0:x1, :3] *= (1 - m)[..., None]
# hollow black eyes: large, slightly uneven, with dark rings and streaks running down
for ex, ey, rx, ry in ((1.55, 3.2, 0.95, 1.15), (4.45, 3.1, 1.0, 1.05)):
    ring = np.exp(-(((xx - fx(ex)) / (1.5 * S)) ** 2 + ((yy - fy(ey)) / (1.35 * S)) ** 2))
    img[y0:y1, x0:x1, :3] *= (1 - 0.6 * ring)[..., None]
    eye = (((xx - fx(ex)) / (rx * S)) ** 2 + ((yy - fy(ey)) / (ry * S)) ** 2) < 1
    img[y0:y1, x0:x1, :3][eye] = (3, 2, 2)
    # a pinprick of reflected light, off-centre so the gaze feels fixed on you
    img[fy(ey) - 1:fy(ey) + 1, fx(ex) + (1 if ex < 3 else -2):fx(ex) + (2 if ex < 3 else -1), :3] = (215, 212, 205)
    for k in range(2):                        # dark streaks down the cheeks
        sx = fx(ex) + rng.integers(-2, 3)
        img[fy(ey + ry):fy(min(6.6, ey + ry + 1.6 + rng.random())), sx:sx + 1, :3] *= 0.45
# faint nose shadow and a thin, too-wide mouth, slightly open in the middle
img[fy(4.1):fy(4.8), fx(2.9):fx(3.15), :3] *= 0.75
mouth_y = fy(5.5)
for x in range(fx(0.7), fx(5.3)):
    rel = (x - fx(3.0)) / (2.3 * S)
    sag = int(round(rel * rel * 3))
    gap = 3 if abs(rel) < 0.35 else 2 if abs(rel) < 0.6 else 1
    img[mouth_y + sag:mouth_y + sag + gap, x, :3] = (26, 12, 14)
# hairline across the forehead
img[y0:fy(1.6), x0:x1, :3] = HAIR * (0.9 + 0.2 * rng.random((fy(1.6) - y0, x1 - x0, 1)))

# ---------------------------------------------------------------- hair
for u, v, w, h, d, n in ((24, 0, 7, 2, 7, 25), (0, 14, 7, 13, 2, 30), (18, 14, 1, 10, 6, 20),
                         (32, 14, 1, 10, 6, 20), (46, 14, 1, 8, 1, 4), (50, 14, 1, 7, 1, 4)):
    f = box(u, v, w, h, d, HAIR, grain=0.18, scale=0.8)
    for k in ("front", "back", "left", "right"):
        streaks(f[k], (48, 42, 40), n)
        if h >= 7:
            ragged_bottom(f[k], 2.2 * S if h > 9 else 1.2 * S)

# ---------------------------------------------------------------- nightgown
torso = box(0, 31, 6, 8, 3, GOWN, grain=0.06)
for k in ("front", "back", "left", "right"):
    stains(torso[k], 3)
    vgrad(torso[k], 1.0, 0.9)
# neckline: a little skin and collarbone at the top of the front
x0, y0, x1, y1 = torso["front"]
img[y0:y0 + S, x0 + S:x1 - S, :3] = SKIN * 0.92
img[y0 + S:y0 + S + 2, x0 + S:x1 - S, :3] *= 0.7

skirt = box(18, 31, 7, 5, 4, GOWN * 0.95, grain=0.07)
for k in ("front", "back", "left", "right"):
    stains(skirt[k], 4)
    vgrad(skirt[k], 1.0, 0.72)
    ragged_bottom(skirt[k], 1.3 * S)

# ---------------------------------------------------------------- arms and legs
for u in (40, 48):
    arm = box(u, 31, 2, 15, 2, SKIN * 0.97, grain=0.05)
    for k in ("front", "back", "left", "right"):
        x0, y0, x1, y1 = arm[k]
        vgrad(arm[k], 1.0, 0.82)
        img[y0 + 6 * S:y0 + 7 * S, x0:x1, :3] *= 0.85            # elbow
        hand = (x0, y1 - 4 * S, x1, y1)
        img[hand[1]:hand[3], x0:x1, :3] *= 0.78                    # greyer hands
        for x in range(x0, x1, 2):                                 # long fingers
            img[hand[1] + S:hand[3], x, :3] *= 0.75
        img[y1 - 2:y1, x0:x1, :3] = (30, 26, 26)                   # dark fingertips
    x0, y0, x1, y1 = arm["bottom"]
    img[y0:y1, x0:x1, :3] = (34, 30, 30)

for u in (0, 8):
    leg = box(u, 48, 2, 9, 2, SKIN * 0.9, grain=0.06)
    for k in ("front", "back", "left", "right"):
        x0, y0, x1, y1 = leg[k]
        vgrad(leg[k], 0.95, 0.7)
        img[y1 - 2 * S:y1, x0:x1, :3] *= 0.45                      # filthy bare feet
    x0, y0, x1, y1 = leg["bottom"]
    img[y0:y1, x0:x1, :3] = (40, 34, 30)

Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGBA").save(OUT + "entity/momo.png", optimize=True)
print("wrote", OUT + "entity/momo.png")

# ---------------------------------------------------------------- spawn egg (32x32)
n = 32
yy, xx = np.mgrid[0:n, 0:n] + 0.5
egg = ((xx - 16) / 10.5) ** 2 + ((yy - 17.5) / (13 if True else 1)) ** 2 * np.where(yy < 17.5, 1.0, 1.25)
inside = egg < 1
e = np.zeros((n, n, 4), np.float64)
shade = np.clip(1.08 - 0.35 * egg - 0.25 * (xx - 12) / 20, 0.55, 1.1)
e[..., :3] = np.array([206, 200, 182]) * shade[..., None]
hair = (yy < 13) | ((np.abs(xx - 16) > 6.5) & (yy < 24))
e[..., :3] = np.where((hair & inside)[..., None], np.array([22, 19, 19]) * (0.8 + 0.4 * shade[..., None]), e[..., :3])
for ex in (12.5, 19.5):
    eye = ((xx - ex) / 1.7) ** 2 + ((yy - 16) / 1.4) ** 2 < 1
    e[..., :3][eye & inside] = (5, 4, 4)
e[..., 3] = inside * 255
edge = inside & ~(np.pad(inside, 1)[2:, 1:-1] & np.pad(inside, 1)[:-2, 1:-1] & np.pad(inside, 1)[1:-1, 2:] & np.pad(inside, 1)[1:-1, :-2])
e[..., :3][edge] *= 0.55
Image.fromarray(np.clip(e, 0, 255).astype(np.uint8), "RGBA").save(OUT + "item/momo_spawn_egg.png", optimize=True)
print("wrote", OUT + "item/momo_spawn_egg.png")
