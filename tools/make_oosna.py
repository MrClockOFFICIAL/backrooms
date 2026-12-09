#!/usr/bin/env python3
"""Oosna (the Lattice): his skin and the separate ember glow of the slit on his belly.

    python3 tools/make_oosna.py

Writes src/main/resources/assets/backrooms/textures/entity/oosna.png and oosna_glow.png (128 x 128 logical, drawn at 8x).
The (name, u, v, w, h, d) table mirrors OosnaModel.createLayer. The texture is made by this script; do not hand-edit the PNGs.
"""
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

R = "src/main/resources/assets/backrooms/"
S = 8
N = 128 * S
rng = np.random.default_rng(909)

PARTS = [
    ("head", 0, 0, 6, 7, 5), ("hair", 0, 12, 6, 3, 5), ("neck", 24, 0, 2, 2, 2),
    ("chest", 0, 22, 9, 8, 4), ("abdomen", 28, 22, 6, 5, 4), ("pelvis", 50, 22, 7, 4, 4), ("trap", 0, 36, 4, 2, 4),
    ("upper_arm", 0, 44, 2, 10, 2), ("forearm", 10, 44, 2, 10, 2), ("hand", 20, 44, 2, 3, 3), ("finger", 32, 44, 1, 3, 1), ("stub", 40, 44, 3, 4, 3),
    ("thigh", 0, 58, 3, 11, 3), ("shin", 14, 58, 3, 9, 3), ("foot", 28, 58, 3, 2, 6),
    ("tentacle", 0, 76, 4, 11, 4), ("strand", 30, 76, 1, 5, 1),
]


def faces(u, v, w, h, d):
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
            "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


def noise(h, w, scale, seed):
    r = np.random.default_rng(seed)
    g = r.random((max(2, h // scale + 2), max(2, w // scale + 2))).astype(np.float32)
    im = Image.fromarray((g * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC)
    return np.asarray(im, dtype=np.float32) / 255


def fbm(h, w, seed):
    return 0.5 * noise(h, w, 24, seed) + 0.3 * noise(h, w, 8, seed + 1) + 0.2 * noise(h, w, 3, seed + 2)


def line(x, c, wd):
    return np.clip(1 - np.abs(x - c) / wd, 0, 1)


SKIN = np.array([238, 230, 222], np.float32)
CLOTH = np.array([214, 206, 194], np.float32)
FLESH = np.array([216, 206, 200], np.float32)
HAIR = np.array([96, 84, 72], np.float32)


def paint(part, face, ww, hh, seed):
    h, w = hh * S, ww * S
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    u, v = xx / max(1, w - 1), yy / max(1, h - 1)
    f = fbm(h, w, seed)
    base = SKIN
    if part in ("pelvis", "thigh", "shin"):
        base = CLOTH
    elif part in ("tentacle", "strand"):
        base = FLESH
    elif part == "hair":
        base = HAIR
    a = np.zeros((h, w, 3), np.float32)
    a[:] = base
    lum = 0.92 + 0.16 * f
    if part in ("tentacle", "strand"):
        st = noise(h, max(2, w // 2), 40, seed + 7)
        st = np.asarray(Image.fromarray((st * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC), dtype=np.float32) / 255
        lum = 0.78 + 0.34 * st * (0.6 + 0.4 * f)                             # long pale striations
        a *= lum[..., None]
        sheen = np.clip(line(u, 0.3, 0.08) * 0.5 + line(u, 0.72, 0.05) * 0.25, 0, 1) * (0.4 + 0.6 * noise(h, w, 30, seed + 5))
        a += (np.array([250, 246, 244], np.float32) - a) * sheen[..., None] * 0.45
        peel = np.clip((noise(h, w, 6, seed + 11) - 0.72) * 8, 0, 1)         # ragged peeling patches
        a += (np.array([176, 150, 150], np.float32) - a) * peel[..., None] * 0.6
        a *= (1 - 0.5 * np.clip(1 - np.abs(v - 0.5) * 2, 0, 1) * 0.0)[..., None]
        a *= (1 - 0.18 * line(v, 0.0, 0.1) - 0.18 * line(v, 1.0, 0.08))[..., None]        # a faint ring at each joint
        a = tentacle_skin(a, xx, yy, h, w, seed)
        if part == "strand":
            a *= (1 - 0.5 * v)[..., None]
        return np.clip(a, 0, 255)
    a *= lum[..., None]
    if part in ("pelvis", "thigh", "shin"):                                # worn cloth: a weave, creases, wear
        weave = 0.93 + 0.07 * np.sin(xx * 1.7) * np.sin(yy * 1.7)
        a *= weave[..., None]
        a *= (1 - 0.35 * line(v, 0.12, 0.06) * (part != "pelvis") - 0.3 * line(v, 0.45, 0.05) * (part == "thigh") - 0.3 * line(v, 0.08, 0.06) * (part == "shin"))[..., None]
        worn = np.clip((noise(h, w, 10, seed + 3) - 0.62) * 6, 0, 1)
        a += (np.array([168, 160, 150], np.float32) - a) * worn[..., None] * 0.6
        if part == "pelvis" and face in ("front", "back", "left", "right"):
            a += (np.array([176, 168, 156], np.float32) - a) * line(v, 0.04, 0.12)[..., None] * 0.7     # the waistband
        if part == "shin" and face in ("front", "back", "left", "right"):
            torn = np.clip((v - 0.8 + 0.12 * noise(h, w, 4, seed + 4)) * 14, 0, 1)    # a ragged cuff: skin showing through
            a += (SKIN * 0.88 - a) * torn[..., None]
        return np.clip(a, 0, 255)
    # skin: veins, bruising, bone highlights
    a = skin_grain(a, xx, yy, h, w, seed)
    ridge = 1 - np.abs(noise(h, w, 10, seed + 21) - 0.5) * 2
    veins = np.clip((ridge - 0.9) * 10, 0, 1)
    a += (np.array([170, 176, 200], np.float32) - a) * veins[..., None] * 0.4
    bruise = np.clip((noise(h, w, 14, seed + 31) - 0.7) * 5, 0, 1)
    a += (np.array([196, 176, 190], np.float32) - a) * bruise[..., None] * 0.3
    if part in ("upper_arm", "forearm", "hand", "finger", "foot", "stub"):
        a += (np.array([190, 188, 190], np.float32) - a) * (line(v, 0.0, 0.07) + line(v, 1.0, 0.05))[..., None].clip(0, 1) * 0.3   # knuckles and joints
    if part == "chest":
        if face in ("front", "left", "right"):
            for i in range(6):                                              # ribs: curved dark grooves with a pale ridge above
                c = 0.16 + 0.125 * i + (0.05 * np.cos((u - 0.5) * np.pi) if face == "front" else 0.0)
                g = 0.5 + 0.5 * np.clip(1 - np.abs(u - 0.5) * (1.4 if face == "front" else 0.4), 0, 1)
                a *= (1 - 0.28 * line(v, c, 0.032) * g)[..., None]
                a += (np.array([248, 240, 232], np.float32) - a) * (line(v, c - 0.05, 0.026) * 0.3 * g)[..., None]
            if face == "front":
                a *= (1 - 0.2 * line(u, 0.5, 0.018) * (v > 0.1) * (v < 0.8))[..., None]                       # the sternum
                a += (np.array([248, 240, 232], np.float32) - a) * (line(v, 0.06, 0.04) * (np.abs(u - 0.5) > 0.1) * 0.4)[..., None]   # collarbones
                for cu in (0.24, 0.76):
                    a *= (1 - 0.22 * np.clip(1 - np.hypot((u - cu) * 5, (v - 0.34) * 3) , 0, 1))[..., None] * np.array([1, 0.96, 0.95], np.float32)
        if face == "back":
            for i in range(5):                                              # the spine's bumps and the shoulder blades
                m = np.clip(1 - np.hypot((u - 0.5) * 3, (v - 0.12 - 0.17 * i) * 4), 0, 1)
                a += (np.array([248, 240, 232], np.float32) - a) * m[..., None] * 0.5
            for cu in (0.22, 0.78):
                a *= (1 - 0.15 * np.clip(1 - np.hypot((u - cu) * 4, (v - 0.3) * 3), 0, 1))[..., None]
    if part == "abdomen":
        a *= (1 - 0.12 * np.clip(v - 0.55, 0, 1) * 2)[..., None]                                                  # sunken below the ribs
        if face == "front":                                                 # the slit: a closed vertical lens, raised dark lips, cracks
            cx, rx, ry = 0.5, 0.15, 0.46
            d = ((u - cx) / rx) ** 2 + ((v - 0.5) / ry) ** 2
            inner = np.clip(1 - d, 0, 1)
            lip = np.clip(1 - np.abs(d - 1.05) / 0.35, 0, 1)
            a += (np.array([196, 170, 168], np.float32) - a) * lip[..., None] * 0.9
            a += (np.array([150, 132, 130], np.float32) - a) * np.clip(inner * 3, 0, 1)[..., None]
            a += (np.array([188, 156, 152], np.float32) - a) * (line(u, cx, 0.018) * (np.abs(v - 0.5) < 0.38))[..., None] * 0.7   # the seam
            cr = np.clip((noise(h, w, 5, seed + 41) - 0.68) * 8, 0, 1) * np.clip(1.6 - d, 0, 1)
            a += (np.array([176, 148, 146], np.float32) - a) * cr[..., None] * 0.6
    if part == "pelvis":
        pass
    if part == "head":
        a = head(a, face, u, v, h, w, seed)
    if part == "hair":
        a = hair(a, u, v, h, w, seed)
    if part == "stub" and face == "bottom":
        a += (np.array([206, 176, 172], np.float32) - a) * (1 - 0.3 * noise(h, w, 4, seed))[..., None] * 0.9     # the raw end
    if part == "stub":
        a += (np.array([204, 182, 178], np.float32) - a) * (line(v, 0.78, 0.07) * 0.8)[..., None]                    # the scar round it
    if part == "hand" or part == "finger":
        a *= (1 - 0.12 * np.clip((v - 0.8) * 5, 0, 1) * (part == "finger"))[..., None]   # dark nail tips
    if part == "foot":
        for k in (0.2, 0.4, 0.6, 0.8):
            a *= (1 - 0.3 * line(u, k, 0.02) * (v > 0.5))[..., None]
    return np.clip(a, 0, 255)


def hair(a, u, v, h, w, seed):
    """Real-looking hair: thousands of fine strands (a 1-texel-wide streak each), clumped, with a sheen and lighter and darker strands."""
    r = np.random.default_rng(seed + 77)
    cols = max(8, w // 2)
    strand = r.random(cols).astype(np.float32)                              # one value per strand
    clump = noise(1, cols, 6, seed + 78)[0]                                 # slow variation across strands
    ys = np.arange(h, dtype=np.float32)[:, None]
    xs = np.arange(w, dtype=np.float32)[None, :] / w * cols
    phase = clump[np.clip(xs.astype(int), 0, cols - 1)] * 6                 # the strands drift and kink down their length
    xi = np.clip((xs + 1.2 * np.sin(ys / (S * 2.2) + phase)).astype(int), 0, cols - 1)
    sv = strand[xi] * 0.6 + clump[xi] * 0.4
    long = noise(h, w, 12, seed + 80)
    tone = 0.65 + 0.7 * sv * (0.7 + 0.3 * long)
    sheen = np.clip(1 - np.abs(((ys / h) % 0.5) - 0.18) / 0.1, 0, 1) * (0.4 + 0.6 * noise(h, w, 16, seed + 81))
    base = np.array([112, 96, 82], np.float32)                              # ash brown
    out = base * tone[..., None]
    out = out + np.array([70, 58, 48], np.float32) * (sheen * 0.35)[..., None]
    fine = noise(h, w, 1, seed + 82)
    out *= (0.88 + 0.24 * fine)[..., None]                                  # fine grain on top
    grey = (r.random(cols)[xi] > 0.93).astype(np.float32)                   # a few grey strands
    out += (np.array([130, 124, 118], np.float32) - out) * (grey * 0.45)[..., None]
    return np.clip(out, 0, 255)


def skin_grain(a, xx, yy, h, w, seed):
    """Fine skin: pores, mottling, creases, scars, goose-flesh and small dry flakes, so the body is not smooth."""
    fine = noise(h, w, 1, seed + 91)
    pores = np.clip((noise(h, w, 2, seed + 92) - 0.8) * 9, 0, 1)
    mottle = noise(h, w, 28, seed + 93)
    blotch = np.clip((noise(h, w, 16, seed + 94) - 0.62) * 4, 0, 1)
    flake = np.clip((noise(h, w, 3, seed + 95) - 0.86) * 10, 0, 1)
    ridge = 1 - np.abs(noise(h, w, 14, seed + 96) - 0.5) * 2
    crease = np.clip((ridge - 0.93) * 14, 0, 1)
    a = a * (0.94 + 0.12 * fine)[..., None]
    a = a * (0.95 + 0.1 * mottle)[..., None]
    a = a + (np.array([214, 168, 164], np.float32) - a) * (blotch * 0.2)[..., None]          # faint flushed patches
    a = a * (1 - 0.22 * pores)[..., None]
    a = a + (np.array([250, 246, 240], np.float32) - a) * (flake * 0.35)[..., None]
    a = a * (1 - 0.2 * crease)[..., None]
    return a


def tentacle_skin(a, xx, yy, h, w, seed):
    fine = noise(h, w, 1, seed + 97)
    scale = np.clip((noise(h, w, 4, seed + 98) - 0.55) * 4, 0, 1)
    bumps = 0.92 + 0.14 * np.abs(np.sin(xx * 0.9)) * np.abs(np.sin(yy * 0.55))                 # tiny raised scales
    a = a * (0.9 + 0.2 * fine)[..., None] * bumps[..., None]
    return a + (np.array([250, 244, 240], np.float32) - a) * (scale * 0.12)[..., None]


def head(a, face, u, v, h, w, seed):
    if face == "top":
        return hair(a, u, v, h, w, seed)
    if face in ("back",):
        m = (v < 0.88 + 0.06 * noise(h, w, 4, seed + 2)).astype(np.float32)
        hr = hair(a, u, v, h, w, seed + 3)
        return a * (1 - m[..., None]) + hr * m[..., None]
    if face in ("left", "right"):
        edge = 0.42 + 0.25 * noise(h, w, 4, seed + 6) + 0.12 * np.abs(u - 0.5)
        m = (v < edge).astype(np.float32)
        hr = hair(a, u, v, h, w, seed + 5)
        a = a * (1 - m[..., None]) + hr * m[..., None]
        return a
    # the front: a messy fringe, narrow dark eyes under heavy brows, a long nose, a wide lopsided grin
    img = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8))
    d = ImageDraw.Draw(img)
    X = lambda t: t * w
    Y = lambda t: t * h
    fringe = 0.2 + 0.13 * noise(h, w, 3, seed + 9) + 0.08 * np.sin(u * 20)
    m = (v < fringe)
    arr = np.asarray(img).astype(np.float32)
    hr = hair(a, u, v, h, w, seed + 8)
    arr = arr * (1 - m[..., None]) + hr * m[..., None]
    img = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8))
    d = ImageDraw.Draw(img)
    shadow = Image.new("L", (w, h), 0)
    sd = ImageDraw.Draw(shadow)
    for cx in (0.28, 0.72):                                                 # sunk eye sockets
        sd.ellipse([X(cx - 0.17), Y(0.30), X(cx + 0.17), Y(0.50)], fill=110)
    sd.ellipse([X(0.12), Y(0.60), X(0.30), Y(0.82)], fill=60)               # hollow cheeks
    sd.ellipse([X(0.70), Y(0.60), X(0.88), Y(0.82)], fill=60)
    shadow = shadow.filter(ImageFilter.GaussianBlur(S * 0.7))
    sh = np.asarray(shadow, dtype=np.float32) / 255
    arr = np.asarray(img).astype(np.float32) * (1 - 0.55 * sh[..., None]) + np.array([60, 48, 60], np.float32) * 0.55 * sh[..., None]
    img = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8))
    d = ImageDraw.Draw(img)
    for cx, tilt in ((0.27, 1), (0.73, -1)):                                # heavy brows, slanted a little
        d.line([X(cx - 0.17), Y(0.30 + 0.025 * tilt), X(cx + 0.17), Y(0.30 - 0.025 * tilt)], fill=(128, 114, 102), width=int(S * 0.9))
        d.rectangle([X(cx - 0.12), Y(0.40), X(cx + 0.12), Y(0.455)], fill=(86, 80, 86))                    # narrow grey eyes
        d.line([X(cx - 0.12), Y(0.40), X(cx + 0.12), Y(0.40)], fill=(150, 138, 140), width=max(1, S // 3))
    d.line([X(0.5), Y(0.45), X(0.52), Y(0.60)], fill=(196, 176, 172), width=max(1, S // 2))                 # the nose bridge
    # the grin: a wide, lopsided curve, a dark mouth under it, a row of pale teeth
    pts_top = [(X(0.10 + 0.82 * t), Y(0.78 - 0.12 * np.sin(np.pi * t) + 0.07 * (1 - t) - 0.05 * t)) for t in np.linspace(0, 1, 40)]
    pts_bot = [(x, y + Y(0.10 * np.sin(np.pi * t) + 0.02)) for (x, y), t in zip(pts_top, np.linspace(0, 1, 40))]
    d.polygon(pts_top + pts_bot[::-1], fill=(112, 100, 102))
    teeth = [(x, y + Y(0.015)) for (x, y) in pts_top]
    for i in range(1, 39, 2):
        x0, y0 = teeth[i]
        d.rectangle([x0 - S * 0.5, y0, x0 + S * 0.3, y0 + Y(0.05 * np.sin(np.pi * i / 39) + 0.02)], fill=(226, 218, 196))
    d.line(pts_top, fill=(176, 150, 150), width=max(1, int(S * 0.5)))
    d.line([X(0.06), Y(0.74), X(0.12), Y(0.80)], fill=(190, 166, 166), width=max(1, S // 3))                # creases from the grin's ends
    d.line([X(0.94), Y(0.72), X(0.88), Y(0.78)], fill=(190, 166, 166), width=max(1, S // 3))
    return np.asarray(img).astype(np.float32)


img = np.zeros((N, N, 4), np.float32)
for i, (name, u, v, w, h, d) in enumerate(PARTS):
    for j, (face, (x, y, ww, hh)) in enumerate(faces(u, v, w, h, d).items()):
        rgb = paint(name, face, ww, hh, 100 * i + j)
        img[y * S:(y + hh) * S, x * S:(x + ww) * S, :3] = rgb
        img[y * S:(y + hh) * S, x * S:(x + ww) * S, 3] = 255
Image.fromarray(img.astype(np.uint8), "RGBA").save(R + "textures/entity/oosna.png")

# the glow: only the belly slit, faint ember at the lips, hot at the seam; everything else black (drawn additively)
glow = np.zeros((N, N, 4), np.uint8)
u0, v0, w, h, d = [p for p in PARTS if p[0] == "abdomen"][0][1:]
x, y, ww, hh = faces(u0, v0, w, h, d)["front"]
H, W = hh * S, ww * S
yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
uu, vv = xx / (W - 1), yy / (H - 1)
dd = ((uu - 0.5) / 0.15) ** 2 + ((vv - 0.5) / 0.46) ** 2
core = np.clip(1 - dd, 0, 1)
ember = np.stack([255 * np.clip(core * 1.3, 0, 1), 110 * core ** 1.4, 20 * core ** 2], -1)
cr = np.clip((noise(H, W, 5, 541) - 0.68) * 8, 0, 1) * np.clip(1.6 - dd, 0, 1)
ember += np.stack([200 * cr, 70 * cr, 10 * cr], -1)
seam = line(uu, 0.5, 0.012) * (np.abs(vv - 0.5) < 0.38)
ember += np.stack([255 * seam, 190 * seam, 80 * seam], -1)
region = np.clip(ember, 0, 255).astype(np.uint8)
glow[y * S:(y + hh) * S, x * S:(x + ww) * S, :3] = region
glow[y * S:(y + hh) * S, x * S:(x + ww) * S, 3] = 255
Image.fromarray(glow, "RGBA").save(R + "textures/entity/oosna_glow.png")
print("wrote oosna.png, oosna_glow.png")
