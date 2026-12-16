#!/usr/bin/env python3
"""The Bacteria's texture (128x128) and spawn egg.

The model (BacteriaModel) samples four 64x64 regions of the sheet:
    (0,0)    head skin: glossy wet black with a green-brown tint, lumpy mottling, long wet highlights
    (64,0)   braided limbs: twisted strands (also the hoops and the knot), a little glossier on the ridges
    (0,64)   the insides of the hollow growths: nearly black, ridged, a faint green-brown wet sheen
    (64,64)  claws and joints: dark horn
It is kept dark on purpose (it 'eats light'): the brightest pixels are only the wet highlights.

    python3 tools/make_bacteria_texture.py
"""
import numpy as np
from PIL import Image

from make_texture import periodic_noise

T = "src/main/resources/assets/backrooms/textures/"
rng = np.random.default_rng(73)
N = 64


def noise(scale, seed_shift=0):
    return periodic_noise(rng, (N, N), scale)


def tint(tone, g=1.0, b=0.82, r=0.92):
    """Greyscale tone to a black with a green-brown cast."""
    return np.stack([tone * r, tone * g, tone * b], -1)


def head():
    lump = noise(5) * 6 + noise(2) * 5
    mottle = np.clip(noise(3), 0, None) * 12                       # brown-green patches
    base = 9 + lump + mottle
    # long, wet highlights running down the lumps
    streak = np.clip(np.repeat(noise(0.9)[::4], 4, axis=0), 0, None) * 12
    spec = np.clip(periodic_noise(rng, (N, N), 4) - 1.0, 0, None) ** 1.3 * 90
    tone = base + streak + spec
    img = tint(tone, g=1.04, b=0.78, r=0.97)
    img[..., 0] += np.clip(noise(3), 0, None) * 4               # a brown note in the patches
    return img


def limbs():
    y, x = np.mgrid[0:N, 0:N]
    twist = np.sin((x * 0.9 + y * 0.55) * 0.9) * 0.5 + 0.5       # diagonal rope
    twist2 = np.sin((x * 0.9 - y * 0.55) * 0.9) * 0.5 + 0.5
    rope = twist * 0.65 + twist2 * 0.35
    tone = 8 + rope * 15 + noise(4) * 3 + np.clip(noise(6), 0, None) * 8
    spec = np.clip(rope - 0.82, 0, None) * 160 * (0.5 + np.clip(noise(2), 0, 1))
    return tint(tone + spec, g=1.03, b=0.8, r=0.95)


def hollows():
    y, x = np.mgrid[0:N, 0:N]
    ridge = np.sin(y * 0.8 + noise(3) * 2) * 0.5 + 0.5
    tone = 4 + ridge * 6 + np.clip(noise(5), 0, None) * 6
    img = tint(tone, g=1.1, b=0.7, r=0.9)
    # the lid's underside (30..64, 20..64) is a wet membrane: a touch lighter, green-brown
    img[20:, 30:] = tint(10 + np.clip(noise(4), 0, None)[20:, 30:] * 10 + ridge[20:, 30:] * 4, g=1.12, b=0.7, r=1.0)
    return img


def claws():
    tone = 12 + noise(5) * 4 + np.clip(noise(3), 0, None) * 8
    spec = np.clip(periodic_noise(rng, (N, N), 5) - 1.1, 0, None) * 110
    return tint(tone + spec, g=0.95, b=0.72, r=1.05)


sheet = np.zeros((128, 128, 3))   # (soft-capped below: nothing on it is bright)
sheet[0:64, 0:64] = head()
sheet[0:64, 64:128] = limbs()
sheet[64:128, 0:64] = hollows()
sheet[64:128, 64:128] = claws()
sheet = 120 * np.tanh(sheet * 1.7 / 120)        # a little lift so the green-brown sheen reads, still capped dark
Image.fromarray(np.clip(sheet, 0, 255).astype(np.uint8), "RGB").save(T + "entity/bacteria.png", optimize=True)
print("wrote", T + "entity/bacteria.png", "max channel", int(sheet.max()), "mean", round(float(sheet.mean()), 1))

# ------------------------------------------------------------------ spawn egg: black, with tangled pale strands
m = 32
yy, xx = np.mgrid[0:m, 0:m] + 0.5
egg = ((xx - 16) / 10.5) ** 2 + ((yy - 17.5) / 13) ** 2 * np.where(yy < 17.5, 1.0, 1.25)
inside = egg < 1
e = np.zeros((m, m, 4))
shade = np.clip(1.1 - 0.4 * egg - 0.25 * (xx - 12) / 20, 0.4, 1.1)
e[..., :3] = np.array([26, 25, 28]) * shade[..., None]
for k in range(5):
    x = rng.uniform(9, 23)
    for y in range(8, 29):
        x += rng.normal(0, 0.8)
        xi = int(x)
        if 0 <= xi < m and inside[y, xi]:
            e[y, xi, :3] = (88, 86, 92)
e[..., 3] = inside * 255
Image.fromarray(np.clip(e, 0, 255).astype(np.uint8), "RGBA").save(T + "item/bacteria_spawn_egg.png", optimize=True)
print("wrote", T + "item/bacteria_spawn_egg.png")

