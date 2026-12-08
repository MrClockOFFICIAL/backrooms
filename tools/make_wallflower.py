#!/usr/bin/env python3
"""The Wallflower (the Collective's very rare ambusher): a gaunt, stooped, faceless figure (from the author's three reference
pictures, 8 Dec). The skin is painted in layers: a base with grain, long muscle and tendon streaks, a network of faint veins,
blotches and damp stains, edge shading, bone highlights at the joints, ribs, sternum and collarbones on the chest, spine and
shoulder blades on the back, skull seams on the head (no eyes, no mouth), toe lines on the feet, and dark nails that go
red at the tips. It is drawn light and neutral because the renderer tints it part of the way to the colour of the block it copies.
Writes textures/entity/wallflower.png (256x256 for a 64x64 model map). The UV layout mirrors WallflowerModel.java.

    python3 tools/make_wallflower.py
"""
import numpy as np
from PIL import Image, ImageFilter

R = "src/main/resources/assets/backrooms/"
S = 4
N = 64 * S
rng = np.random.default_rng(11)

# (name, u, v, w, h, d) as in the model
PARTS = [
    ("head", 0, 0, 5, 8, 5), ("neck", 20, 0, 2, 3, 2),
    ("chest", 0, 16, 7, 8, 4), ("abdomen", 24, 16, 5, 6, 3),
    ("upper_arm", 0, 30, 2, 9, 2), ("forearm", 10, 30, 2, 10, 2), ("hand", 20, 30, 3, 3, 2), ("finger", 30, 30, 1, 4, 1),
    ("rib", 40, 0, 7, 1, 1), ("back_spine", 40, 4, 1, 18, 1),
    ("thigh", 0, 44, 3, 8, 3), ("shin", 14, 44, 2, 8, 2), ("foot", 24, 44, 3, 2, 6),
]


def faces(u, v, w, h, d):
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
            "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


def noise(h, w, scale, seed):
    """Smooth value noise in 0..1 (a blurred random field)."""
    r = np.random.default_rng(seed)
    base = r.random((max(2, h // scale + 2), max(2, w // scale + 2))).astype(np.float32)
    im = Image.fromarray((base * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC).filter(ImageFilter.GaussianBlur(max(1, scale // 3)))
    return np.asarray(im, dtype=np.float32) / 255.0


def fbm(h, w, seed):
    return 0.55 * noise(h, w, 24, seed) + 0.3 * noise(h, w, 8, seed + 1) + 0.15 * noise(h, w, 3, seed + 2)


def line(v, centre, width):
    """1 on a thin horizontal band around `centre` (v is 0..1 down the face)."""
    return np.clip(1 - np.abs(v - centre) / width, 0, 1)


def paint(part, face, ww, hh, seed):
    h, w = hh * S, ww * S
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    u, v = xx / max(1, w - 1), yy / max(1, h - 1)
    a = np.zeros((h, w, 3), np.float32)
    skin = np.array([216, 212, 205], np.float32)
    a[:] = skin
    f = fbm(h, w, seed)
    lum = 0.82 + 0.3 * f                                              # blotches and grain
    streak = noise(h, w, 4, seed + 7)
    if part in ("upper_arm", "forearm", "thigh", "shin", "neck"):     # long muscle and tendon streaks
        s = noise(h, max(2, w // 3), 6, seed + 9)
        s = np.asarray(Image.fromarray((s * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC), dtype=np.float32) / 255
        lum *= 0.88 + 0.22 * s
        lum *= 1 - 0.18 * np.clip(np.sin((u * 3.5 + 0.2 * f) * np.pi), 0, 1) * (0.5 + 0.5 * v)   # a ridge down the middle
    # veins: thin dark ridges of a noise field
    ridge = 1 - np.abs(noise(h, w, 10, seed + 21) - 0.5) * 2
    veins = np.clip((ridge - 0.9) * 10, 0, 1)
    a += (np.array([150, 156, 172], np.float32) - a) * (veins[..., None] * 0.55)
    a *= lum[..., None]
    # damp stains, heavier toward the bottom
    stain = np.clip(noise(h, w, 14, seed + 31) - 0.45, 0, 1) * 2.2 * (0.35 + v)
    a *= (1 - 0.32 * stain)[..., None]
    # edge shading
    edge = np.minimum.reduce([u, 1 - u, v, 1 - v])
    a *= (0.78 + 0.22 * np.clip(edge * 6, 0, 1))[..., None]

    def darken(mask, amt):
        nonlocal a
        a *= (1 - amt * mask)[..., None]

    def lighten(mask, amt):
        nonlocal a
        a += (255 - a) * (amt * mask)[..., None]

    if part == "chest":
        if face in ("front", "left", "right"):
            span = 1.0
            for i in range(6):                                          # ribs, each a curved dark groove with a pale ridge above it
                c = 0.2 + 0.13 * i + (0.045 * np.cos((u - 0.5) * np.pi) if face == "front" else 0.0)
                darken(line(v, c, 0.03) * (0.4 + 0.6 * np.clip(1 - np.abs(u - 0.5) * (1.5 if face == "front" else 0.4), 0, 1)), 0.55)
                lighten(line(v, c - 0.045, 0.025), 0.3)
            if face == "front":
                darken(line(u, 0.5, 0.025) * (v > 0.12) * (v < 0.78), 0.4)   # sternum
                lighten(line(v, 0.08, 0.04) * (np.abs(u - 0.5) > 0.12), 0.35)  # collarbones
                darken(np.clip(v - 0.8, 0, 1) * 4, 0.35)                   # the hollow under the ribs
        if face == "back":
            for i in range(5):                                           # the spine's bumps
                c = 0.14 + 0.18 * i
                m = np.clip(1 - np.hypot((u - 0.5) * 3, (v - c) * 4), 0, 1)
                lighten(m, 0.55)
                darken(np.clip(1 - np.hypot((u - 0.5) * 3, (v - c - 0.06) * 6), 0, 1), 0.4)
            darken(line(u, 0.22, 0.1) * (v > 0.2) * (v < 0.7), 0.3)         # shoulder blades
            darken(line(u, 0.78, 0.1) * (v > 0.2) * (v < 0.7), 0.3)
    elif part == "abdomen":
        darken(np.clip(1 - np.abs(u - 0.5) * 3, 0, 1) * 0.4, 0.4)           # sunken belly
        lighten(line(v, 0.92, 0.06), 0.35)                                   # the hip bones
    elif part == "head":
        # a smooth skull: seams, a brow ridge's shadow and hollow cheeks, but no eyes and no mouth
        if face == "front":
            darken(line(v, 0.38, 0.12) * 0.6, 0.18)
            darken(np.clip(1 - np.abs(u - 0.5) * 2.4, 0, 1) * np.clip(v - 0.6, 0, 1), 0.25)
            lighten(line(v, 0.5, 0.05) * np.clip(1 - np.abs(u - 0.5) * 4, 0, 1), 0.15)   # a faint ridge where a nose would be
        if face in ("front", "left", "right", "back", "top"):
            darken(line(u, 0.5 + 0.1 * np.sin(v * 9), 0.012), 0.35)          # a skull seam
        darken(np.clip(v - 0.7, 0, 1) * 2.5, 0.3)                            # the jaw falls into shadow
        if face == "top":
            lighten(np.clip(1 - np.hypot(u - 0.5, v - 0.5) * 2, 0, 1), 0.2)
    elif part in ("upper_arm", "forearm", "thigh", "shin"):
        # bone highlights at the joints: the elbow, wrist, knee and ankle knobs
        end = {"upper_arm": 0.93, "forearm": 0.93, "thigh": 0.93, "shin": 0.93}[part]
        lighten(line(v, end, 0.07), 0.45)
        darken(line(v, end - 0.1, 0.03), 0.3)
        lighten(line(v, 0.05, 0.06), 0.3)
    elif part == "hand":
        for k in (0.25, 0.5, 0.75):
            darken(line(u, k, 0.03), 0.35)                                   # the knuckles
    elif part == "finger":
        a[:] = np.array([120, 112, 108], np.float32) * (0.85 + 0.3 * f[..., None])
        tip = np.clip((v - 0.6) / 0.4, 0, 1)
        a += (np.array([150, 40, 36], np.float32) - a) * tip[..., None] * 0.85   # a dark nail, red at the tip
    elif part == "foot":
        for k in (0.2, 0.4, 0.6, 0.8):
            darken(line(u, k, 0.02) * (v > 0.45), 0.3)                        # toes
    return np.clip(a, 0, 255)


img = np.zeros((N, N, 4), np.float32)
for i, (name, u, v, w, h, d) in enumerate(PARTS):
    for j, (face, (x, y, ww, hh)) in enumerate(faces(u, v, w, h, d).items()):
        rgb = paint(name, face, ww, hh, 100 * i + j)
        img[y * S:(y + hh) * S, x * S:(x + ww) * S, :3] = rgb
        img[y * S:(y + hh) * S, x * S:(x + ww) * S, 3] = 255
Image.fromarray(img.astype(np.uint8), "RGBA").save(R + "textures/entity/wallflower.png")
print("wrote wallflower.png")
