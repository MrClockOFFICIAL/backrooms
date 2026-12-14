#!/usr/bin/env python3
"""Generate the momoling texture (textures/entity/momoling.png).

Follows the UV layout in MomolingModel (64x64 texture units, drawn 4x for detail): a
big square head of pale skin with round bulging eyes ringed in brown, a little nose and
a wide red smile, black hair over the top and hanging down both sides and the back,
a boxy beige body, and chunky scaly legs in a brown-and-grey check with three-toed feet.

    python3 tools/make_momoling.py
"""
import numpy as np
from PIL import Image

S = 4
W = H = 64 * S
rng = np.random.default_rng(77)
img = np.zeros((H, W, 4), np.float64)

SKIN = np.array([176, 166, 156])
BODY = np.array([204, 192, 176])
HAIR = np.array([20, 18, 18])
SCALE_A, SCALE_B = np.array([124, 98, 84]), np.array([92, 72, 62])
TALON = np.array([60, 52, 46])


def faces(u, v, w, h, d):
    f = {
        "top": (u + d, v, u + d + w, v + d),
        "bottom": (u + d + w, v, u + d + w + w, v + d),
        "right": (u, v + d, u + d, v + d + h),
        "front": (u + d, v + d, u + d + w, v + d + h),
        "left": (u + d + w, v + d, u + d + w + d, v + d + h),
        "back": (u + d + w + d, v + d, u + d + w + d + w, v + d + h),
    }
    return {k: tuple(int(round(c * S)) for c in r) for k, r in f.items()}


def fill(rect, color, grain=0.04):
    x0, y0, x1, y1 = rect
    if x1 <= x0 or y1 <= y0:
        return
    shade = 1 + rng.normal(0, grain, (y1 - y0, x1 - x0))
    img[y0:y1, x0:x1, :3] = np.asarray(color, float)[None, None, :] * shade[..., None]
    img[y0:y1, x0:x1, 3] = 255


def box(u, v, w, h, d, color, **kw):
    fs = faces(u, v, w, h, d)
    for r in fs.values():
        fill(r, color, **kw)
    return fs


def hair(fs):
    """Black hair with a few faint lighter strands running down."""
    for r in fs.values():
        x0, y0, x1, y1 = r
        for x in range(x0, x1):
            if rng.random() < 0.3:
                img[y0:y1, x, :3] *= 1 + rng.random() * 1.2
            img[y0:y1, x, :3] = np.clip(img[y0:y1, x, :3], 0, 70)
        for x in range(x0, x1):                       # ragged, uneven ends like Momo's
            if rng.random() < 0.55:
                img[y1 - int(rng.integers(1, 7 * S // 2)):y1, x, 3] = 0


def checker(fs, cell=1.0):
    """Scaly legs, as on Momo: courses of brown scales, a dark mortar line between, offset every other row."""
    c = max(2, int(cell * S))
    for r in fs.values():
        x0, y0, x1, y1 = r
        for y in range(y0, y1):
            row = (y - y0) // (c // 2 or 1)
            for x in range(x0, x1):
                off = (row % 2) * (c // 2)
                k = ((x - x0 + off) // c + row) % 2
                col = SCALE_A if k else SCALE_B
                edge = (y - y0) % (c // 2 or 1) == 0 or (x - x0 + off) % c == 0
                img[y, x, :3] = col * (0.55 if edge else 1.0) * (1 + rng.normal(0, 0.05))
                img[y, x, 3] = 255


# ---- head (u0 v0, 8x8x7): skin, with the face on the front
head = box(0, 0, 8, 8, 7, SKIN, grain=0.025)
for k in ("top", "back", "left", "right"):          # hair covers these anyway
    fill(head[k], HAIR)
fx0, fy0, fx1, fy1 = head["front"]
yy, xx = np.mgrid[0:fy1 - fy0, 0:fx1 - fx0] / S        # face coords in units, 0..8
face = img[fy0:fy1, fx0:fx1]
# soft pink cheeks
for cx in (1.7, 6.3):
    d = np.hypot(xx - cx, yy - 5.0)
    face[..., :3] = np.where((d < 1.3)[..., None], face[..., :3] * [1.12, 0.8, 0.8], face[..., :3])
# a faint shadow round the eye sockets, under the eyes that stick out of them
for cx in (2.0, 6.0):
    d = np.hypot(xx - cx, yy - 3.0)
    face[..., :3] = np.where(((d > 1.5) & (d < 1.8))[..., None], face[..., :3] * 0.86, face[..., :3])
# the smile: wide, curving up at the corners, dark inside with red lips
for x in np.arange(0.9, 7.1, 1 / S):
    t = (x - 4) / 3.1
    yc = 5.75 + 0.75 * (1 - t * t)
    th = 0.22 * (1 - 0.6 * t * t) + 0.1
    px = int(x * S)
    for y in np.arange(yc - th - 0.3, yc + th + 0.3, 1 / S):
        py = int(y * S)
        if not (0 <= py < fy1 - fy0 and 0 <= px < fx1 - fx0):
            continue
        if abs(y - yc) <= th:
            face[py, px, :3] = [95, 22, 28] if abs(y - yc) < th - 0.22 else [176, 62, 62]
        else:
            face[py, px, :3] *= 0.85                    # a faint crease along the lips
# a hairline fringe across the very top
face[: int(0.75 * S), :, :3] = HAIR

# ---- body (30,0 7x7x6): boxy, beige, darker underneath and down the sides
body = box(30, 0, 7, 7, 6, BODY, grain=0.03)
for k in ("front", "back", "left", "right"):
    x0, y0, x1, y1 = body[k]
    img[y0:y1, x0:x1, :3] *= np.linspace(1.04, 0.86, y1 - y0)[:, None, None]
fill(body["bottom"], BODY * 0.75)
for k in ("front", "back", "left", "right"):                                     # gaunt: ribs showing, like Momo's
    x0, y0, x1, y1 = body[k]
    for y in range(y0 + S, y1, int(S * 1.1)):
        img[y:y + max(1, S // 4), x0:x1, :3] *= 0.7

# ---- hair: top cap, back, both sides, fringe
hair(box(0, 15, 9, 2, 9, HAIR))
hair(box(36, 15, 9, 11, 2, HAIR))
hair(box(0, 28, 1, 12, 8, HAIR))
hair(box(18, 28, 1, 12, 8, HAIR))
hair(box(36, 28, 8, 1, 1, HAIR))

# ---- eyes (36,30 and 44,30; 3x3x1): white, big dark iris, ringed brown
for u in (36, 44):
    e = box(u, 30, 3, 3, 1, SKIN * 0.95)
    x0, y0, x1, y1 = e["front"]
    ey, ex = np.mgrid[0:y1 - y0, 0:x1 - x0] + 0.5
    c = (x1 - x0) / 2
    d = np.hypot(ex - c, ey - c)
    eye = img[y0:y1, x0:x1]
    eye[..., :3] = np.where((d < 5.2)[..., None], [236, 236, 230], eye[..., :3])
    eye[..., :3] = np.where((d < 3.7)[..., None], [8, 8, 9], eye[..., :3])
    eye[..., :3] = np.where((d < 3.7)[..., None], [8, 8, 9], eye[..., :3])
    eye[2:4, 3:5, :3] = [255, 255, 255]; eye[7, 8, :3] = [235, 235, 240]   # sparkles: cute
    edge = (d >= 5.2)
    eye[..., :3] = np.where(edge[..., None], [34, 24, 24], eye[..., :3])

# ---- nose (52,30 1x2x1) and neck (56,30 2x2x2)
box(52, 30, 1, 2, 1, SKIN * 0.9)
box(56, 30, 2, 2, 2, SKIN * 0.88)

# ---- legs (36,34 and 44,34; 2x7x2): scaly check
checker(faces(36, 34, 2, 7, 2))
checker(faces(44, 34, 2, 7, 2))
# ---- toes (0,48 / 8,48 / 16,48; 1x1x3), back toe (24,48; 1x1x2), talons (32,48; 1x1x1)
for u in (0, 8, 16):
    checker(faces(u, 48, 1, 1, 3), cell=1.0)
checker(faces(24, 48, 1, 1, 2), cell=1.0)
box(32, 48, 1, 1, 1, TALON)

# ---- the grin slab (0,54 9x2x1): wet red lips, a dark mouth, a row of tiny teeth
m = box(0, 54, 9, 2, 1, np.array([120, 30, 34]), grain=0.05)
x0, y0, x1, y1 = m["front"]
img[y0 + S // 3:y1 - S // 3, x0 + S // 3:x1 - S // 3, :3] = (24, 5, 8)
for x in range(x0 + S, x1 - S, S // 2):                                         # teeth: small, even, wrong
    img[y0 + S // 2:y0 + S // 2 + 3, x:x + 2, :3] = (226, 220, 200)
    img[y1 - S // 2 - 3:y1 - S // 2, x + 1:x + 3, :3] = (214, 208, 188)
# ---- wings (22,54 1x6x3): bare pimpled skin with a few stubs of dark feather
w = box(22, 54, 1, 6, 3, BODY * 0.85)
for r in w.values():
    wx0, wy0, wx1, wy1 = r
    for _ in range(max(1, (wx1 - wx0) * (wy1 - wy0) // 40)):
        img[rng.integers(wy0, max(wy0 + 1, wy1)), rng.integers(wx0, max(wx0 + 1, wx1)), :3] = (46, 40, 40)
# ---- drool (40,48 1x4x1): a pale glistening string
box(40, 48, 1, 4, 1, np.array([226, 232, 230]), grain=0.02)


def wetten(x0, y0, x1, y1, n=30):
    """Wet it: dark pooled creases, thin bluish veins, and glossy streaks running down."""
    for _ in range(n):
        x = int(rng.integers(x0, x1))
        ya = int(rng.integers(y0, y1))
        for i in range(int(rng.integers(3, 14))):
            if ya + i >= y1:
                break
            a = 0.5 * (1 - i / 14)
            img[ya + i, x, :3] = img[ya + i, x, :3] * (1 - a) + np.array([246, 248, 250]) * a
    sh = np.linspace(1.0, 0.82, y1 - y0)[:, None, None]
    img[y0:y1, x0:x1, :3] *= sh


def veins(x0, y0, x1, y1, n=9):
    for _ in range(n):
        x, y = rng.uniform(x0, x1), rng.uniform(y0, y1)
        ang = rng.uniform(0, 6.28)
        for _ in range(int(rng.integers(6, 22))):
            ang += rng.normal(0, 0.5)
            x = min(max(x + np.cos(ang), x0), x1 - 1)
            y = min(max(y + np.sin(ang), y0), y1 - 1)
            img[int(y), int(x), :3] = img[int(y), int(x), :3] * 0.6 + np.array([96, 108, 128]) * 0.4


for k in ("front",):                                                            # the face: waxy, veined, dark under the eyes, wet
    fx0, fy0, fx1, fy1 = head[k]
    veins(fx0, fy0, fx1, fy1, 14)
    wetten(fx0, fy0, fx1, fy1, 40)
    sy = (fy1 - fy0)
    for cx in (2.0, 6.0):                                                        # dark hollows round the eyes
        yy2, xx2 = np.mgrid[0:fy1 - fy0, 0:fx1 - fx0] / S
        d = np.hypot(xx2 - cx, (yy2 - 3.0) * 0.9)
        t = np.clip(1.25 - d / 1.9, 0, 1)[..., None] * 0.42
        img[fy0:fy1, fx0:fx1, :3] *= 1 - t
for k in ("front", "back", "left", "right"):
    bx0, by0, bx1, by1 = body[k]
    veins(bx0, by0, bx1, by1, 6)
    wetten(bx0, by0, bx1, by1, 24)
for u in (36, 44):
    pass
for rr in (faces(36, 34, 2, 7, 2), faces(44, 34, 2, 7, 2)):                     # the legs: slick with it
    for r in rr.values():
        wetten(*r, n=8)

Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGBA").save(
    "src/main/resources/assets/backrooms/textures/entity/momoling.png")
print("wrote momoling.png")
