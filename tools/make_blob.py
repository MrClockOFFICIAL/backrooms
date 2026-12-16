#!/usr/bin/env python3
"""Textures for the pulsing blob (slime_blob.png, and slime_blob_glow.png: its veins, glimmering
faintly in the dark) and the thing inside it (slime_walker.png). Glistening white and grey
slime: mottled off-white and cool greys, darker veins, wet sheens; the thing is dark grey
underneath, faceless, coated head to toe in two shells of the same slime. Follows the UV layouts in BlobModel and
SlimeWalkerModel. Requires NumPy and Pillow.

    python3 tools/make_blob.py
"""
import numpy as np
from PIL import Image

from make_texture import periodic_noise

S = 2
OUT = "src/main/resources/assets/backrooms/textures/entity/"
rng = np.random.default_rng(9090)


def nz(h, w, scale):
    return periodic_noise(rng, (h, w), scale)


def veins(h, w, n, length, width=1):
    """A mask of wandering, branching veins."""
    m = np.zeros((h, w))
    for _ in range(n):
        y, x = rng.uniform(0, h), rng.uniform(0, w)
        ang = rng.uniform(0, 2 * np.pi)
        for step in range(length):
            ang += rng.normal(0, 0.35)
            y = (y + np.sin(ang)) % h
            x = (x + np.cos(ang)) % w
            for dy in range(-width + 1, width):
                for dx in range(-width + 1, width):
                    m[int(y + dy) % h, int(x + dx) % w] = 1
            if rng.random() < 0.02:                      # a branch
                m = np.maximum(m, 0)
    return m


def slime(h, w, dark=1.0):
    """White and grey slime: mottled off-white and cool greys, darker grey veins, wet sheens."""
    white = np.array([226, 226, 222], float)
    grey = np.array([132, 134, 136], float)
    t = np.clip(nz(h, w, 3) * 0.6 + 0.5, 0, 1)[..., None]
    col = white * (1 - t) + grey * t
    col *= (0.82 + 0.3 * (nz(h, w, 6) * 0.5 + 0.5))[..., None] * dark
    v = veins(h, w, h * w // 1100, 90)
    col = np.where(v[..., None] > 0, np.array([88, 90, 94]) * dark, col)
    gloss = np.clip(nz(h, w, 16) - 0.6, 0, 1)[..., None] * 1.4          # small wet sheens
    col = col * (1 - gloss) + np.array([250, 250, 252]) * gloss
    specks = rng.random((h, w)) < 0.004
    col[specks] = col[specks] * 0.5 + np.array([255, 255, 255]) * 0.5
    return col, v


# ---- the blob (128 x 128 texture units)
H, W = 128 * S, 128 * S
col, v = slime(H, W)
Image.fromarray(np.clip(col, 0, 255).astype(np.uint8), "RGB").convert("RGBA").save(OUT + "slime_blob.png")
glow = np.zeros((H, W, 4), np.uint8)
glow[v > 0] = (70, 72, 78, 255)                          # a faint pale glimmer in the dark
Image.fromarray(glow, "RGBA").save(OUT + "slime_blob_glow.png")

# ---- the thing (256 x 256 texture units): no face, coated head to toe in mucus.
# Top left (128 x 128): its skin, pale grey and off-white, blotched with dark discolouration, creased and
# cracked, darker and wetter at the joints; the region at (0, 84) is the wet dark skin used by the lumps,
# neck, knuckles, folds. Bottom left: the inner mucus shell. Top right: the outer shell: thin glossy sheets
# and thick clumps with gaps, running down in drips. The wetness is painted (the layer is opaque).
H = W = 256 * S
img = np.zeros((H, W, 4), np.float64)
U = lambda a: int(a * S)
n = 128 * S


def lerp3(a, b, t):
    return np.array(a, float) * (1 - t) + np.array(b, float) * t


def cracks(h, w, count, length):
    """Fine, wandering, mostly short cracks and creases, thinner than a pixel of the unit grid."""
    m = np.zeros((h, w))
    for _ in range(count):
        y, x = rng.uniform(0, h), rng.uniform(0, w)
        ang = rng.uniform(0, 2 * np.pi)
        for _ in range(int(rng.integers(length // 3, length))):
            ang += rng.normal(0, 0.5)
            y = (y + np.sin(ang) * 0.8) % h
            x = (x + np.cos(ang) * 0.8) % w
            m[int(y), int(x)] = 1
    return m


def skin(h, w):
    """Pale grey and off-white skin: big uneven blotches of cold grey, bruise-dark discolouration,
    fine creases, cracks and pores. Nothing repeats and nothing is clean."""
    big = nz(h, w, 2) * 0.5 + 0.5
    mid = nz(h, w, 5) * 0.5 + 0.5
    fine = nz(h, w, 14) * 0.5 + 0.5
    tone = np.clip(big * 0.65 + mid * 0.35, 0, 1)[..., None]
    col = lerp3((196, 194, 188), (112, 114, 120), tone)                          # off-white to cold grey
    col = col * (0.88 + 0.24 * fine[..., None])
    dark = np.clip((nz(h, w, 3) - 0.18) * 2.2, 0, 1) * np.clip(mid * 1.3 - 0.3, 0, 1)
    col = lerp3(col, (58, 58, 66), (dark * 0.75)[..., None])                      # dark discolouration, soft edged
    creases = np.abs(nz(h, w, 8)) < 0.035                                        # wandering fold lines
    col[creases] = col[creases] * 0.55
    ck = cracks(h, w, h * w // 2600, 22) > 0
    col[ck] = np.array([52, 52, 58])
    pores = rng.random((h, w)) < 0.02
    col[pores] = col[pores] * 0.8
    return col


body = skin(n, n)
# each part gets its own shade: pale belly and chest, grey limbs, darker neck-and-head, near-black joints
PART_TONE = [
    ((0, 0, 38, 13), 0.92), ((40, 0, 30, 28), 1.05), ((72, 0, 28, 18), 0.78),
    ((0, 32, 10, 32), 0.9), ((10, 32, 10, 32), 0.82),
    ((20, 32, 36, 20), 0.86), ((62, 32, 36, 18), 0.74), ((0, 64, 60, 14), 0.7),
]
for (u, v, w_, h_), k in PART_TONE:
    body[U(v):U(v + h_), U(u):U(u + w_)] *= k
# the dark, wet skin: knuckles, knees, elbows, neck, folds: near-black grey with a dark red-brown tint in the hollows
wet = skin(U(44), U(44)) * 0.62
wet = wet * (0.8 + 0.4 * (nz(U(44), U(44), 4) * 0.5 + 0.5))[..., None] * np.array([0.92, 0.96, 1.04])
body[U(84):U(128), U(0):U(44)] = wet
# darker wetter patches where it creases: the lower edge of each part's pane pools dark
for (u, v, w_, h_), k in PART_TONE:
    y1 = U(v + h_)
    for y in range(y1 - U(3), y1):
        body[y, U(u):U(u + w_)] *= 0.78
# mucus running down in glossy streaks: thin pale lines with a bright head and a dim tail
for _ in range(420):
    x = int(rng.integers(0, n))
    y0 = int(rng.integers(0, n))
    ln = int(rng.integers(8, 46))
    c = np.array([236, 238, 240]) * rng.uniform(0.7, 1.0)
    for i, y in enumerate(range(y0, min(n, y0 + ln))):
        a = 0.55 * (1 - i / ln) + 0.1
        body[y, x] = body[y, x] * (1 - a) + c * a
body[U(0):U(20), U(104):U(116)] = body[U(0):U(20), U(104):U(116)] * 0.35 + np.array([214, 216, 214]) * 0.65   # drips and fingers
img[:n, :n, :3] = body
img[:n, :n, 3] = 255


def mucus(cover, bright, scale, drips, sheen):
    """A coat of mucus: where `solid`, a pale, milky, slightly blue-grey film (it lets the darker skin read
    through in the thin places, so it is lighter in the thick); glossy streak highlights and small bright
    beads; the lower edge of every patch running down in drips. Elsewhere it is see-through."""
    nzv = nz(n, n, scale) * 0.5 + 0.5
    solid = nzv < cover
    thick = np.clip((cover - nzv) / max(cover, 0.01) * 2.2, 0, 1)[..., None]       # thicker toward the middle of a patch
    film = lerp3((150, 152, 156), (232, 234, 232), thick) * bright
    film = film * (0.9 + 0.2 * (nz(n, n, 9) * 0.5 + 0.5))[..., None]
    rim = solid & ~np.roll(solid, 1, 0) | solid & ~np.roll(solid, 1, 1)             # the edges catch the light
    film[rim] = film[rim] * 0.7 + np.array([250, 252, 255]) * 0.3
    for _ in range(drips):                                                         # drips running down off the patches
        x, y = int(rng.integers(0, n)), int(rng.integers(0, n - 2))
        if not solid[y, x]:
            continue
        ln = int(rng.integers(3, 20))
        for k in range(ln):
            if y + k >= n:
                break
            solid[y + k, x] = True
            film[y + k, x] = np.array([226, 230, 232]) * (1 - 0.3 * k / ln)
            if k == ln - 1 and y + k + 1 < n:                                      # the swollen bead at the tip
                solid[y + k + 1, x] = True
                film[y + k + 1, x] = (250, 252, 255)
    for _ in range(sheen):                                                         # glossy highlight streaks
        x, y = int(rng.integers(0, n)), int(rng.integers(0, n))
        for k in range(int(rng.integers(2, 9))):
            if y + k < n and solid[y + k, x]:
                film[y + k, x] = (253, 254, 255)
    return film, solid


inner, inner_on = mucus(0.80, 0.95, 4, 700, 1400)
img[n:, :n, :3] = inner
img[n:, :n, 3] = np.where(inner_on, 255, 0)
outer, outer_on = mucus(0.42, 1.05, 6, 1300, 1000)
img[:n, n:, :3] = outer
img[:n, n:, 3] = np.where(outer_on, 255, 0)
Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGBA").save(OUT + "slime_walker.png")
print("wrote slime_blob.png, slime_blob_glow.png, slime_walker.png")
