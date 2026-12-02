#!/usr/bin/env python3
"""Momo, redesigned (Beta 1.0.01): the bird-human hybrid, in Minecraft's boxes.

One spec, two outputs: the model's geometry (written as Java: src/main/java/.../momo/client/MomoParts.java) and the textures
laid out to match it (textures/entity/momo.png, and momo_eyes.png for the eyes that glow in the dark). Every box gets its own
place on a 128 x 128 texture (drawn at 4 pixels a unit).

Her: an elongated, pale head with huge round grey-white eyes sunk in dark sockets, small black pupils, a small narrow nose and a
stretched, too-wide smile, slightly lopsided; long, messy black hair in uneven strands hanging round and over her face; a long
thin neck; a narrow, plucked-bird body leaning forward, ribs and spine showing, with folded, bony stub wings at the shoulders;
long thin scaled bird legs; big bird feet with long toes and long dark curved claws. About 1.6 blocks tall, hunched.

    python3 tools/make_momo_v2.py
"""
import math

import numpy as np
from PIL import Image

from make_texture import periodic_noise

S = 4
TW = TH = 128
OUT = "src/main/resources/assets/backrooms/textures/"
JAVA = "src/main/java/net/lal/backrooms/momo/client/MomoParts.java"
rng = np.random.default_rng(2025)
img = np.zeros((TH * S, TW * S, 4))

SKIN = np.array([214, 196, 180])       # pale beige-pink, a little grey
BODY = np.array([212, 202, 188])       # plucked-bird skin
HAIR = np.array([16, 14, 14])
LEG = np.array([150, 120, 104])        # scaled, brownish-pink
TALON = np.array([18, 15, 14])

HIP_Y, BODY_H, NECK_L = 14.0, 6.0, 3.0

# ---------------------------------------------------------------- the spec: parts, their poses, their boxes
# a box: (material, x, y, z, w, h, d). The head hangs on the end of the neck, the neck on the body, the body on the hips.
parts = []


def part(name, parent, pose, boxes):
    parts.append(dict(name=name, parent=parent, pose=pose, boxes=boxes))


# the body: a rounded, plucked-bird torso leaning forward from the hips, a full chest and a rump, folded stub wings
part("body", None, (0, HIP_Y, 0.5, 0, 0, 0), [
    ("torso", -3.0, -BODY_H, -3.2, 6, BODY_H, 6.4),
    ("chest", -2.5, -BODY_H + 0.6, -4.2, 5, 4.4, 1),
    ("belly", -2.5, -1.4, -3.6, 5, 1.6, 6.6),
    ("rump", -2.5, -3.2, 3.2, 5, 3.0, 1.4),
])
for side, sx in (("l", 1), ("r", -1)):
    part("wing_" + side, "body", (3.1 * sx, -BODY_H + 0.6, -1.0, 0.35, 0, -0.2 * sx), [
        ("wing", -0.5, 0, -1.0, 1, 3.6, 4.4),
    ])
    part("wing_tip_" + side, "wing_" + side, (0, 3.3, 2.6, 0.55, 0, 0), [
        ("wing", -0.4, 0, -1.0, 0.8, 2.4, 2.4),
    ])
part("neck", "body", (0, -BODY_H + 0.4, -2.2, -0.35, 0, 0), [
    ("neck", -1.1, -NECK_L - 0.6, -1.1, 2.2, NECK_L + 0.6, 2.2),
])
# the head, on the end of the neck: built in layers so it tapers like hers, a domed forehead, broad cheekbones (where the eyes
# sit), a narrower lower face and a small jutting chin. Every layer's front is painted as part of one face (see "face" below).
EYE_X, EYE_Y = 1.6, -5.0
part("head", "neck", (0, -NECK_L, -0.2, 0, 0, 0), [
    ("face", -3.0, -8.7, -3.2, 6.0, 2.7, 5.2),          # forehead, domed
    ("face", -3.3, -6.0, -3.6, 6.6, 3.4, 5.6),          # cheekbones: the widest
    ("face", -2.8, -2.6, -3.4, 5.6, 1.7, 5.0),          # the lower face and the smile
    ("face", -1.8, -0.9, -3.2, 3.6, 0.9, 3.8),          # the jaw
    ("face", -1.3, -1.2, -3.75, 2.6, 1.1, 0.55),        # a small, jutting chin
])
for side, sx in (("l", 1), ("r", -1)):
    cx = EYE_X * sx
    # a bulging eyeball, in three rounded steps, standing out of its dark socket; the pupil small and dead centre
    part("eye_" + side, "head", (0, 0, 0, 0, 0, 0), [
        ("eye", cx - 1.3, EYE_Y - 1.3, -4.2, 2.6, 2.6, 0.65),
        ("eye_mid", cx - 1.0, EYE_Y - 1.0, -4.55, 2.0, 2.0, 0.45),      # (each layer sunk a little into the one behind: no flicker)
        ("eye_tip", cx - 0.75, EYE_Y - 0.75, -4.8, 1.5, 1.5, 0.35),
    ])
part("nose", "head", (0, 0, 0, 0, 0, 0), [("nose", -0.35, -4.0, -4.05, 0.7, 1.4, 0.5)])
# hair: the crown, the long fall at the back, the sides, and bangs in layers over the forehead, then loose strands
part("hair_top", "head", (0, 0, 0, 0, 0, 0), [("hair", -3.5, -9.5, -3.7, 7.0, 1.2, 6.8)])
part("hair_back", "head", (0, 0, 0, 0.1, 0, 0), [("hair_long", -3.7, -9.1, 1.7, 7.4, 14.5, 1.3)])
for side, sx in (("l", 1), ("r", -1)):
    part("hair_side_" + side, "head", (0, 0, 0, 0, 0, 0.03 * sx), [
        ("hair_long", 3.25 if sx > 0 else -4.05, -9.0, -3.8, 0.8, 12.5 if sx > 0 else 12.0, 5.6),
    ])
part("bangs", "head", (0, 0, 0, 0, 0, 0), [
    ("bangs", -3.3, -9.1, -3.45, 6.6, 2.1, 0.35),       # the first layer, close to the forehead
    ("bangs", -3.0, -8.8, -3.8, 6.0, 1.7, 0.3),         # over it, a little shorter
    ("bangs_clump", -3.2, -8.6, -4.05, 1.5, 2.8, 0.3),  # clumps hanging over those, uneven
    ("bangs_clump", -1.5, -8.6, -4.05, 1.1, 2.1, 0.3),
    ("bangs_clump", 0.4, -8.6, -4.05, 1.1, 2.3, 0.3),
    ("bangs_clump", 1.7, -8.6, -4.05, 1.5, 2.9, 0.3),
])
strands = [(-3.05, 9.5, 0.05), (-2.55, 6.0, -0.03), (2.55, 6.0, 0.03), (3.05, 9.5, -0.05)]
for i, (x, length, rz) in enumerate(strands):
    # loose strands down her cheeks, behind the bulge of her eyes (never across them)
    part(f"strand{i}", "head", (x, -8.6, -3.82, 0, 0, rz), [("strand", -0.25, 0, -0.2, 0.5, length, 0.4)])
# legs: a pale plucked thigh, a long scaled shank, a big bird foot with long toes and long dark claws
for side, sx in (("r", -1), ("l", 1)):
    part("thigh_" + side, None, (1.7 * sx, HIP_Y, 0.5, 0, 0, 0), [("thigh", -1.1, -1.0, -1.1, 2.2, 4.2, 2.2)])
    part("shin", "thigh_" + side, (0, 3.0, 0, 0, 0, 0), [("shin", -0.7, 0, -0.7, 1.4, 6.4, 1.4), ("knuckle", -0.85, 5.6, -0.85, 1.7, 0.9, 1.7)])
    part("foot", "shin", (0, 6.3, 0, 0, 0, 0), [])
    for t, yaw in enumerate((-0.45, 0.0, 0.45)):
        part(f"toe{t}", "foot", (0, 0.55, 0, 0, yaw, 0), [("toe", -0.5, -0.5, -4.2, 1.0, 1.0, 4.2)])
        part("claw", f"toe{t}", (0, 0, -4.2, 0.6, 0, 0), [("claw", -0.35, -0.4, -2.6, 0.7, 0.8, 2.6)])
    part("toe_back", "foot", (0, 0.55, 0, 0, 0, 0), [("toe", -0.5, -0.5, 0, 1.0, 1.0, 2.0)])
    part("claw", "toe_back", (0, 0, 2.0, -0.55, 0, 0), [("claw", -0.35, -0.4, 0, 0.7, 0.8, 1.6)])

# ---------------------------------------------------------------- UVs: a shelf packer over the 128 x 128 texture
allboxes = [(pi, b) for pi, p in enumerate(parts) for b in p["boxes"]]
order = sorted(range(len(allboxes)), key=lambda i: -(allboxes[i][1][6] + allboxes[i][1][5]))
uv = {}
cx = cy = shelf = 0
for i in order:
    _, (_, x, y, z, w, h, d) = allboxes[i]
    fw, fh = math.ceil(2 * (d + w)) + 1, math.ceil(d + h) + 1
    if cx + fw > TW:
        cx, cy, shelf = 0, cy + shelf, 0
    uv[i] = (cx, cy)
    cx += fw
    shelf = max(shelf, fh)
assert cy + shelf <= TH, ("texture too small", cy + shelf)


# ---------------------------------------------------------------- painting helpers (pixel space)
def noise(h, w, scale, amp):
    return periodic_noise(rng, (h, w), scale) * amp


def faces(u, v, w, h, d):
    f = {"top": (u + d, v, u + d + w, v + d), "bottom": (u + d + w, v, u + d + w + w, v + d), "right": (u, v + d, u + d, v + d + h),
         "front": (u + d, v + d, u + d + w, v + d + h), "left": (u + d + w, v + d, u + d + w + d, v + d + h),
         "back": (u + d + w + d, v + d, u + d + w + d + w, v + d + h)}
    return {k: tuple(int(round(c * S)) for c in r) for k, r in f.items()}


def fill(rect, color, grain=0.05, scale=1.5):
    x0, y0, x1, y1 = rect
    h, w = y1 - y0, x1 - x0
    if h <= 0 or w <= 0:
        return
    shade = 1 + noise(h, w, scale, grain) + rng.normal(0, grain * 0.4, (h, w))
    img[y0:y1, x0:x1, :3] = np.asarray(color)[None, None, :] * shade[..., None]
    img[y0:y1, x0:x1, 3] = 255


def mottle(rect, amount=0.2, scale=3.0, tint=(128, 132, 140)):
    x0, y0, x1, y1 = rect
    h, w = y1 - y0, x1 - x0
    if h <= 1 or w <= 1:
        return
    m = np.clip(noise(h, w, scale, 1.0), 0, None) * amount
    img[y0:y1, x0:x1, :3] = img[y0:y1, x0:x1, :3] * (1 - m[..., None]) + np.asarray(tint) * m[..., None]


def grime(rect, amount=0.12):
    """Dirt: brownish blotches."""
    mottle(rect, amount, 2.0, (96, 80, 62))


def vgrad(rect, top, bottom):
    x0, y0, x1, y1 = rect
    if y1 <= y0:
        return
    img[y0:y1, x0:x1, :3] *= np.linspace(top, bottom, y1 - y0)[:, None, None]


def strands(rect, n, color=(62, 58, 60)):
    x0, y0, x1, y1 = rect
    if x1 <= x0 or y1 - y0 < 3:
        return
    for _ in range(n):
        x = int(rng.integers(x0, x1))
        a = int(rng.integers(y0, max(y0 + 1, y1 - 2)))
        b = min(y1, a + int(rng.integers(4, max(5, y1 - y0))))
        img[a:b, x, :3] = img[a:b, x, :3] * 0.5 + np.asarray(color) * 0.5


def ragged(rect, depth):
    x0, y0, x1, y1 = rect
    for x in range(x0, x1):
        cut = int(abs(rng.normal(0, depth * 0.6)) + rng.random() * depth * 0.5)
        if cut:
            img[max(y0, y1 - cut):y1, x, 3] = 0


def scales(rect, step=2):
    x0, y0, x1, y1 = rect
    for y in range(y0 + int(rng.integers(0, step + 1)), y1, step * 2):
        img[y:y + 1, x0:x1, :3] *= 0.62
        for x in range(x0, x1, max(2, int(step * 1.5))):
            o = int(rng.integers(0, 2))
            img[y:min(y1, y + step * 2), x + o:x + o + 1, :3] *= 0.8


eye_fronts = []
for i, (p, b) in enumerate(allboxes):
    mat, x, y, z, w, h, d = b
    u, v = uv[i]
    f = faces(u, v, w, h, d)
    if mat in ("torso", "chest", "rump", "belly"):
        for r in f.values():
            fill(r, BODY, 0.05)
            mottle(r, 0.22)
            grime(r)
            for _ in range(int((r[2] - r[0]) * (r[3] - r[1]) / 30)):          # plucked skin: goose-bumps and feather pits
                px, py = int(rng.integers(r[0], max(r[0] + 1, r[2]))), int(rng.integers(r[1], max(r[1] + 1, r[3])))
                img[py, px, :3] *= 0.86
        if mat == "torso":
            for k in ("front", "left", "right"):                             # ribs
                x0, y0, x1, y1 = f[k]
                vgrad(f[k], 1.0, 0.86)
                for j in range(3):
                    ry = y0 + int((1.8 + j * 1.1) * S)
                    for xx in range(x0, x1):
                        c = int(1.4 * math.sin((xx - x0) / max(1, x1 - x0) * math.pi))
                        img[ry - c:ry - c + 1, xx, :3] *= 0.86
                        img[max(0, ry - c - 1), xx, :3] = np.minimum(img[max(0, ry - c - 1), xx, :3] * 1.05, 255)
            x0, y0, x1, y1 = f["back"]                                      # the spine
            mid = (x0 + x1) // 2
            for yy in range(y0 + 2, y1 - 2, 5):
                img[yy:yy + 3, mid - 1:mid + 1, :3] = np.minimum(img[yy:yy + 3, mid - 1:mid + 1, :3] * 1.06, 255)
                img[yy + 3:yy + 4, mid - 1:mid + 1, :3] *= 0.85
    elif mat == "wing":
        for r in f.values():
            fill(r, BODY * 0.93, 0.06)
            mottle(r, 0.25)
            grime(r, 0.18)
            x0, y0, x1, y1 = r                                               # sparse, broken dark quill stubs
            for _ in range(max(1, (x1 - x0) * (y1 - y0) // 60)):
                px, py = int(rng.integers(x0, max(x0 + 1, x1))), int(rng.integers(y0, max(y0 + 1, y1 - 3)))
                img[py:py + 3, px, :3] = (40, 34, 32)
        vgrad(f["front"], 1.0, 0.75)
    elif mat == "neck":
        for r in f.values():
            fill(r, SKIN * 0.94, 0.05)
            mottle(r, 0.25)
            x0, y0, x1, y1 = r
            for yy in range(y0 + 3, y1, 4):                                  # wrinkled rings
                img[yy, x0:x1, :3] *= 0.75
    elif mat == "face":
        for r in f.values():
            fill(r, SKIN, 0.05)
            mottle(r, 0.16)
            grime(r, 0.1)
        x0, y0, x1, y1 = f["front"]
        if x1 > x0 and y1 > y0:
            yy, xx = np.mgrid[y0:y1, x0:x1]
            X = x + (xx - x0 + 0.5) / S                                      # model coordinates on the face (symmetric about 0)
            Y = y + (yy - y0 + 0.5) / S
            face = img[y0:y1, x0:x1, :3]
            for ex in (-EYE_X, EYE_X):
                dd = np.sqrt(((X - ex) / 1.75) ** 2 + ((Y - EYE_Y) / 1.7) ** 2)
                sock = np.clip(1.35 - dd, 0, 1) ** 0.75                      # dark, sunken sockets
                face[:] = face * (1 - 0.88 * sock[..., None]) + np.array([42, 22, 24]) * (0.88 * sock[..., None])
                under = np.exp(-(((X - ex) / 1.2) ** 2 + ((Y - EYE_Y - 1.8) / 0.45) ** 2)) * 0.35
                face *= (1 - under)[..., None]                               # bags under them
            for cx_ in (-2.9, 2.9):                                          # hollow cheeks
                face *= (1 - np.exp(-(((X - cx_) / 0.8) ** 2 + ((Y + 2.6) / 1.4) ** 2)) * 0.3)[..., None]
            # the smile: thin, stretched far too wide, curling up toward the cheeks
            sm = -1.85 - 0.75 * (X / 2.75) ** 2
            lip = (np.abs(Y - sm) < 0.16) & (np.abs(X) < 2.8)
            face[lip] = (34, 10, 12)
            edge = (np.abs(Y - sm) < 0.34) & ~lip & (np.abs(X) < 2.9)
            face[edge] = face[edge] * 0.4 + np.array([150, 72, 78]) * 0.6
            for nx in (-0.28, 0.28):                                         # nostrils
                face[(np.abs(X - nx) < 0.14) & (np.abs(Y + 2.75) < 0.12)] = (30, 12, 14)
            img[y0:y1, x0:x1, :3] = face
    elif mat in ("eye", "eye_mid", "eye_tip"):
        tone = {"eye": 0.86, "eye_mid": 0.93, "eye_tip": 1.0}[mat]
        for k, r in f.items():
            if mat == "eye" and k != "front":
                fill(r, (24, 14, 16), 0.0)                                   # the outer layer sits in the socket: its sides are socket
            else:
                fill(r, np.array([212, 212, 206]) * tone, 0.0)               # smooth: it has to read as a white ball from far off
        ex0, ey0, ex1, ey1 = f["front"]
        if mat == "eye":
            eye_fronts.append((f["front"], w / 2))                           # (only the outer layer glows: the glow ignores depth)
        yy, xx = np.mgrid[ey0:ey1, ex0:ex1]
        rr = np.hypot(xx - (ex0 + ex1) / 2 + 0.5, yy - (ey0 + ey1) / 2 + 0.5) / S
        e = img[ey0:ey1, ex0:ex1, :3]
        R = w / 2
        if mat == "eye":                                                     # the outer layer: the ball's rim in the dark socket
            e *= (1 - 0.25 * np.clip(rr / R, 0, 1) ** 2)[..., None]
            e[rr > R * 0.98] = (24, 14, 16)
            e[(rr > R * 0.86) & (rr <= R * 0.98)] *= 0.6
        if mat == "eye_tip":                                                 # a small black pupil, dead centre, with a grey ring
            e[rr < 0.55] = (110, 112, 110)
            e[rr < 0.36] = (8, 7, 7)
    elif mat in ("bangs", "bangs_clump"):
        for k, r in f.items():
            fill(r, HAIR, 0.16, 0.8)
            strands(r, max(2, (r[2] - r[0]) * 2))
            if k in ("front", "back", "left", "right"):
                ragged(r, (0.7 if mat == "bangs" else 1.0) * S)
    elif mat == "nose":
        for r in f.values():
            fill(r, SKIN * 0.93, 0.04)
        bx0, by0, bx1, by1 = f["bottom"]
        img[by0:by1, bx0:bx0 + 1, :3] = (26, 10, 12)
        img[by0:by1, bx1 - 1:bx1, :3] = (26, 10, 12)
    elif mat in ("hair", "hair_long", "strand"):
        for k, r in f.items():
            fill(r, HAIR, 0.16, 0.8)
            strands(r, max(2, (r[2] - r[0]) * 2))
            if mat != "hair" and k in ("front", "back", "left", "right") and r[3] - r[1] > 8:
                ragged(r, 3.0 * S if mat == "hair_long" else 1.5 * S)
    elif mat == "thigh":
        for r in f.values():
            fill(r, BODY * 0.92, 0.05)
            mottle(r, 0.25)
            grime(r, 0.15)
            vgrad(r, 1.0, 0.82)
    elif mat in ("shin", "knuckle", "toe"):
        for r in f.values():
            fill(r, LEG * (0.92 if mat == "knuckle" else 1.0), 0.07)
            scales(r, 1 if mat == "toe" else 2)
            grime(r, 0.2)
            if mat == "shin":
                vgrad(r, 0.95, 0.78)
    elif mat == "claw":
        for r in f.values():
            fill(r, TALON, 0.1)
        x0, y0, x1, y1 = f["top"]
        img[y0:y1, x0:x0 + 1, :3] = (74, 68, 64)                            # a dull shine along the top

Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGBA").save(OUT + "entity/momo.png", optimize=True)

# her eyes, faint in the dark (a fullbright layer)
glow = np.zeros_like(img)
for (ex0, ey0, ex1, ey1), R in eye_fronts:
    yy, xx = np.mgrid[ey0:ey1, ex0:ex1]
    rr = np.hypot(xx - (ex0 + ex1) / 2 + 0.5, yy - (ey0 + ey1) / 2 + 0.5) / S
    g = glow[ey0:ey1, ex0:ex1]
    # the whole eye in one picture: a round grey-white ball, a grey ring, a small black pupil; nothing outside the circle
    g[..., :3] = np.where((rr < R * 0.86)[..., None], (200, 200, 194), 0)
    g[..., :3] = np.where((rr < 0.58)[..., None], (110, 112, 110), g[..., :3])
    g[..., :3] = np.where((rr < 0.38)[..., None], (6, 5, 5), g[..., :3])
    g[..., 3] = np.where(rr < R * 0.86, 255, 0)
# (the fullbright eye layer is no longer drawn: over her layered, bulging eyes it smeared them; momo_eyes.png is kept, empty)
Image.fromarray(np.zeros_like(glow).astype(np.uint8), "RGBA").save(OUT + "entity/momo_eyes.png", optimize=True)


# ---------------------------------------------------------------- the Java
def f(v):
    s = f"{v:.3f}".rstrip("0").rstrip(".")
    return (s if s not in ("-0", "") else "0") + "f"


lines = []
box_index = 0
for pi, p in enumerate(parts):
    var = "p" + str(pi)
    parent_var = "root" if p["parent"] is None else None
    if p["parent"] is not None:
        # the most recent part with that name is its parent (so each leg's "shin" belongs to its own thigh)
        for qi in range(pi - 1, -1, -1):
            if parts[qi]["name"] == p["parent"]:
                parent_var = "p" + str(qi)
                break
    cubes = "CubeListBuilder.create()"
    for b in p["boxes"]:
        i = box_index
        box_index += 1
        u, v = uv[i]
        _, x, y, z, w, h, d = b
        cubes += f".texOffs({u}, {v}).addBox({f(x)}, {f(y)}, {f(z)}, {f(w)}, {f(h)}, {f(d)})"
    x, y, z, xr, yr, zr = p["pose"]
    pose = f"PartPose.offsetAndRotation({f(x)}, {f(y)}, {f(z)}, {f(xr)}, {f(yr)}, {f(zr)})"
    lines.append(f"        PartDefinition {var} = {parent_var}.addOrReplaceChild(\"{p['name']}\", {cubes}, {pose});")

java = f'''package net.lal.backrooms.momo.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Momo's geometry, written by tools/make_momo_v2.py together with her texture (edit the script, not this file). */
final class MomoParts {{
    private MomoParts() {{}}

    static final int TEX_W = {TW}, TEX_H = {TH};
    static final float HIP_Y = {f(HIP_Y)}, BODY_H = {f(BODY_H)}, NECK_L = {f(NECK_L)};

    @SuppressWarnings("unused")
    static void build(PartDefinition root) {{
{chr(10).join(lines)}
    }}
}}
'''
open(JAVA, "w").write(java)
print("parts", len(parts), "boxes", len(allboxes), "texture rows used", cy + shelf)
