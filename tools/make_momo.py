#!/usr/bin/env python3
"""Generate Momo's entity texture and spawn egg.

The texture follows the UV layout in MomoModel (64x64 texture units) and is drawn at
4x that resolution (256x256) for detail: sallow, mottled, veined skin; bulging
bloodshot eyes in sockets sunk almost to black, with grime running down from them;
a raw, too-wide smile; a starved body with ribs and spine showing; long wet black
hair; scaly bird legs ending in black talons. A second texture (momo_eyes.png) holds
the parts of her eyes that glow in the dark. Requires NumPy and Pillow.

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

SKIN = np.array([200, 188, 166])     # sallow, greyish
HAIR = np.array([17, 15, 15])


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


def mottle(rect, amount=0.18, scale=3.0, tint=(120, 130, 140)):
    """Bruised, uneven skin: soft blotches pulled toward a cold grey."""
    x0, y0, x1, y1 = rect
    h, w = y1 - y0, x1 - x0
    if h <= 1 or w <= 1:
        return
    m = np.clip(noise(h, w, scale, 1.0), 0, None) * amount
    img[y0:y1, x0:x1, :3] = img[y0:y1, x0:x1, :3] * (1 - m[..., None]) + np.asarray(tint) * m[..., None]


def veins(rect, n, color=(92, 70, 96), length=(8, 22)):
    """Thin, wandering dark veins."""
    x0, y0, x1, y1 = rect
    for _ in range(n):
        x, y = rng.uniform(x0, x1), rng.uniform(y0, y1)
        ang = rng.uniform(0, np.pi * 2)
        for _ in range(int(rng.integers(*length))):
            ix, iy = int(x), int(y)
            if x0 <= ix < x1 and y0 <= iy < y1:
                img[iy, ix, :3] = img[iy, ix, :3] * 0.55 + np.asarray(color) * 0.45
            ang += rng.normal(0, 0.45)
            x += np.cos(ang)
            y += np.sin(ang)


# ---------------------------------------------------------------- head and face
head = box(0, 0, 7, 8, 7, SKIN, grain=0.05)
for k in head:
    mottle(head[k])
    veins(head[k], 4)
x0, y0, x1, y1 = head["front"]
vgrad(head["front"], 1.0, 0.86)
yy, xx = np.mgrid[y0:y1, x0:x1]
U = (xx - x0) / S          # face coordinates in model units, 0..7 across, 0..8 down
V = (yy - y0) / S
face = img[y0:y1, x0:x1, :3]
# hollow cheeks and temples
for cx in (0.6, 6.4):
    hollow = np.exp(-(((U - cx) / 0.9) ** 2 + ((V - 5.0) / 1.6) ** 2)) * 0.35
    face *= (1 - hollow)[..., None]
# sockets sunk almost to black, with raw red lids around the eyes
for cx in (1.9, 5.1):
    d = np.sqrt(((U - cx) / 1.95) ** 2 + ((V - 3.1) / 1.8) ** 2)
    sock = np.clip(1.25 - d, 0, 1) ** 0.8
    face[:] = face * (1 - 0.88 * sock[..., None]) + np.array([24, 10, 12]) * (0.88 * sock[..., None])
    lid = np.exp(-((d - 0.7) / 0.07) ** 2) * 0.35
    face[:] = face * (1 - lid[..., None]) + np.array([90, 18, 22]) * lid[..., None]
img[y0:y1, x0:x1, :3] = face
# grime running down from each eye
for cx in (1.9, 5.1):
    for _ in range(3):
        sx = x0 + int((cx + rng.uniform(-0.9, 0.9)) * S)
        top, bottom = y0 + int(4.4 * S), y0 + int(rng.uniform(5.6, 7.8) * S)
        img[top:bottom, sx:sx + 1, :3] *= np.linspace(0.35, 0.8, bottom - top)[:, None, None]
face = img[y0:y1, x0:x1, :3]
# nostrils (on the face too: the bottom of the nose is rarely seen)
for nx in (3.2, 3.8):
    face[(np.abs(U - nx) < 0.17) & (np.abs(V - 6.55) < 0.14)] = (22, 8, 10)
# the smile: too wide, cut toward the ears, a dark raw gap between deep red lips
for px in range(x1 - x0):
    u = (px + 0.5) / S
    if u < 0.05 or u > 6.95:
        continue
    rel = (u - 3.5) / 3.3
    vline = 7.2 - 1.75 * rel * rel
    row = int(vline * S)
    gap = 3 if abs(rel) < 0.55 else 2 if abs(rel) < 0.85 else 1
    face[row - 2:row, px] = face[row - 2:row, px] * 0.35 + np.array([110, 26, 36]) * 0.65   # upper lip
    face[row:row + gap, px] = (16, 4, 6)                                                       # the gap
    face[row + gap:row + gap + 2, px] = face[row + gap:row + gap + 2, px] * 0.35 + np.array([120, 30, 40]) * 0.65
# hair parted in the middle, plastered to the forehead
part = (V < 1.9) & (np.abs(U - 3.5) > 0.2 + V * 0.75)
face[part] = HAIR * (0.85 + 0.3 * rng.random((int(part.sum()), 1)))
img[y0:y1, x0:x1, :3] = face

# bulging eyes: yellowed, bloodshot, a dark ring and a huge black pupil, no shine
eye_fronts = []
for u in (48, 56):
    eye = box(u, 15, 3, 3, 1, (208, 196, 168), grain=0.04)
    ex0, ey0, ex1, ey1 = eye["front"]
    eye_fronts.append(eye["front"])
    yy, xx = np.mgrid[ey0:ey1, ex0:ex1]
    r = np.hypot(xx - (ex0 + ex1) / 2 + 0.5, yy - (ey0 + ey1) / 2 + 0.5) / S
    e = img[ey0:ey1, ex0:ex1, :3]
    e[r < 1.45] = (212, 200, 172)
    for _ in range(9):                               # blood vessels creeping in from the rim
        a = rng.uniform(0, np.pi * 2)
        for k in np.linspace(1.45, 0.85, 8):
            ix = int((ex0 + ex1) / 2 + np.cos(a) * k * S + rng.normal(0, 0.4)) - ex0
            iy = int((ey0 + ey1) / 2 + np.sin(a) * k * S + rng.normal(0, 0.4)) - ey0
            if 0 <= ix < ex1 - ex0 and 0 <= iy < ey1 - ey0:
                e[iy, ix] = (150, 30, 32)
    e[r < 0.95] = (70, 72, 74)                       # dark grey ring
    e[r < 0.7] = (6, 5, 5)                           # huge black pupil
    e[r >= 1.45] = (120, 24, 28)                     # raw red rim
    for k in ("left", "right", "top", "bottom"):
        fill(eye[k], (176, 120, 112), grain=0.05)

# nose: small, flat, with dark nostrils underneath
nose = box(48, 19, 1, 2, 1, SKIN * 0.94, grain=0.04)
bx0, by0, bx1, by1 = nose["bottom"]
img[by0 + 1:by1 - 1, bx0:bx0 + 2, :3] = (22, 8, 10)
img[by0 + 1:by1 - 1, bx1 - 2:bx1, :3] = (22, 8, 10)
nx0, ny0, nx1, ny1 = nose["front"]
img[ny1 - 3:ny1, nx0:nx1, :3] *= 0.7

# ---------------------------------------------------------------- hair (long, wet, black)
for u, v, w, h, d, n in ((28, 0, 8, 2, 8, 30), (0, 15, 8, 14, 2, 40), (20, 15, 1, 13, 6, 22),
                         (34, 15, 1, 13, 6, 22), (60, 0, 1, 7, 1, 3), (60, 8, 1, 6, 1, 3)):
    f = box(u, v, w, h, d, HAIR, grain=0.15, scale=0.8)
    for k in ("front", "back", "left", "right"):
        streaks(f[k], (58, 54, 56), n)
        if h >= 6:
            ragged_bottom(f[k], 2.5 * S if h > 9 else 1.2 * S)

# ---------------------------------------------------------------- body: starved, ribs and spine
torso = box(0, 34, 5, 7, 5, SKIN * 0.95, grain=0.05)
for k in torso:
    mottle(torso[k], 0.25)
    veins(torso[k], 3)
for k in ("front", "left", "right"):
    x0, y0, x1, y1 = torso[k]
    vgrad(torso[k], 0.95, 0.75)
    for i in range(4):                               # ribs
        ry = y0 + int((2.4 + i * 1.1) * S)
        for x in range(x0, x1):
            curve = int(1.5 * np.sin((x - x0) / max(1, x1 - x0) * np.pi))
            img[ry - curve:ry - curve + 2, x, :3] *= 0.62
            img[ry - curve - 1, x, :3] = np.minimum(img[ry - curve - 1, x, :3] * 1.12, 255)
x0, y0, x1, y1 = torso["back"]
vgrad(torso["back"], 0.95, 0.75)
mid = (x0 + x1) // 2
for y in range(y0 + 2, y1 - 2, 5):                   # knobs of the spine
    img[y:y + 3, mid - 2:mid + 2, :3] = np.minimum(img[y:y + 3, mid - 2:mid + 2, :3] * 1.15, 255)
    img[y + 3:y + 5, mid - 2:mid + 2, :3] *= 0.6
neck = box(28, 34, 2, 4, 2, SKIN * 0.9, grain=0.05)
for k in neck:
    mottle(neck[k], 0.25)
    vgrad(neck[k], 0.8, 1.0)

# ---------------------------------------------------------------- bird legs, toes, talons
LEG = np.array([168, 140, 122])

def scales(rect, step=2):
    x0, y0, x1, y1 = rect
    for y in range(y0 + int(rng.integers(0, step * 2)), y1, step * 2):
        img[y:y + 1, x0:x1, :3] *= 0.6
        for x in range(x0, x1, int(step * 1.5)):
            off = int(rng.integers(0, 2))
            img[y:min(y1, y + step * 2), x + off:x + off + 1, :3] *= 0.8

for u in (40, 48):
    thigh = box(u, 34, 2, 4, 2, SKIN * 0.85, grain=0.05)
    for k in ("front", "back", "left", "right"):
        mottle(thigh[k], 0.25)
        vgrad(thigh[k], 1.0, 0.8)
    shin = box(u, 41, 2, 7, 2, LEG, grain=0.07)
    for k in ("front", "back", "left", "right"):
        scales(shin[k])
        vgrad(shin[k], 0.9, 0.75)
for u, d in ((0, 4), (10, 4), (20, 4), (30, 2)):
    toe = box(u, 50, 1, 1, d, LEG * 0.9, grain=0.07)
    for k in toe:
        scales(toe[k], step=1)
talon = box(36, 50, 1, 1, 2, (14, 12, 12), grain=0.1)
x0, y0, x1, y1 = talon["top"]
img[y0:y1, x0:x0 + 1, :3] = (70, 66, 64)

Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGBA").save(OUT + "entity/momo.png", optimize=True)
print("wrote", OUT + "entity/momo.png")

# ---------------------------------------------------------------- glowing eyes (fullbright layer)
glow = np.zeros((H, W, 4), np.float64)
for ex0, ey0, ex1, ey1 in eye_fronts:
    yy, xx = np.mgrid[ey0:ey1, ex0:ex1]
    r = np.hypot(xx - (ex0 + ex1) / 2 + 0.5, yy - (ey0 + ey1) / 2 + 0.5) / S
    g = glow[ey0:ey1, ex0:ex1]
    g[..., :3] = np.where((r < 1.45)[..., None], (150, 138, 112), 0)   # the whites, dimly lit
    g[..., :3] = np.where((r < 0.95)[..., None], (40, 40, 40), g[..., :3])
    g[..., :3] = np.where((r < 0.7)[..., None], 0, g[..., :3])          # pupils stay black
    g[..., :3] = np.where((r >= 1.45)[..., None], (110, 10, 12), g[..., :3])
    g[..., 3] = 255
Image.fromarray(np.clip(glow, 0, 255).astype(np.uint8), "RGBA").save(OUT + "entity/momo_eyes.png", optimize=True)
print("wrote", OUT + "entity/momo_eyes.png")

# ---------------------------------------------------------------- spawn egg (32x32)
n = 32
yy, xx = np.mgrid[0:n, 0:n] + 0.5
egg = ((xx - 16) / 10.5) ** 2 + ((yy - 17.5) / 13) ** 2 * np.where(yy < 17.5, 1.0, 1.25)
inside = egg < 1
e = np.zeros((n, n, 4), np.float64)
shade = np.clip(1.08 - 0.35 * egg - 0.25 * (xx - 12) / 20, 0.5, 1.1)
e[..., :3] = SKIN * shade[..., None]
hair = (yy < 11) | ((np.abs(xx - 16) > 7.5) & (yy < 27))
e[..., :3] = np.where((hair & inside)[..., None], np.array([18, 16, 16]) * (0.8 + 0.4 * shade[..., None]), e[..., :3])
for ex in (12.3, 19.7):
    r = np.hypot(xx - ex, yy - 15.5)
    e[..., :3][(r < 3.6) & inside] = (24, 10, 12)          # sunken black socket
    e[..., :3][(r < 2.6) & inside] = (208, 196, 168)       # bulging, yellowed eye
    e[..., :3][(r < 1.8) & inside] = (70, 72, 74)
    e[..., :3][(r < 1.3) & inside] = (6, 5, 5)
smile = (np.abs(yy - (23.4 - 0.05 * (xx - 16) ** 2)) < 0.7) & (np.abs(xx - 16) < 9.5) & inside
e[..., :3][smile] = (40, 6, 10)
e[..., 3] = inside * 255
edge = inside & ~(np.pad(inside, 1)[2:, 1:-1] & np.pad(inside, 1)[:-2, 1:-1] & np.pad(inside, 1)[1:-1, 2:] & np.pad(inside, 1)[1:-1, :-2])
e[..., :3][edge] *= 0.5
Image.fromarray(np.clip(e, 0, 255).astype(np.uint8), "RGBA").save(OUT + "item/momo_spawn_egg.png", optimize=True)
print("wrote", OUT + "item/momo_spawn_egg.png")
