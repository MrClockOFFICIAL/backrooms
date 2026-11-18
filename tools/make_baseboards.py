#!/usr/bin/env python3
"""Baseboard versions of every wallpaper, and the wall outlet.

  <paper>_baseboard   the wallpaper with a white (slightly yellowed) baseboard along the
                      bottom 2.5/16: a rounded top lip, a caulk line where it meets the
                      paper, faint grain, and scuffs near the floor
  wall_outlet         an aged duplex outlet plate (drawn 3:5 and stretched to a square;
                      the block model maps it back onto a 3x5 plate)

Requires NumPy and Pillow.

    python3 tools/make_baseboards.py
"""
import numpy as np
from PIL import Image, ImageDraw

from make_texture import periodic_noise

B = "src/main/resources/assets/backrooms/textures/block/"
PAPERS = ["level0_wallpaper", "level0_wallpaper_dots", "level0_wallpaper_floral",
          "level0_wallpaper_floral_stripe", "level0_wallpaper_grasscloth", "level0_wallpaper_damask"]
rng = np.random.default_rng(1600)


def baseboard_band(n):
    """RGB band n wide, h tall, plus its height."""
    h = int(round(n * 2.5 / 16))
    yy = np.arange(h)[:, None] / h * np.ones((1, n))
    base = np.array([252, 251, 246], float)
    shade = 1.0 - 0.03 * yy                                              # a touch darker toward the floor
    grain = periodic_noise(rng, (h, n), 0.6) * 0.012 + np.repeat(periodic_noise(rng, (1, n), 0.3), h, 0) * 0.01
    img = base * (shade + grain)[..., None]
    # the moulded top: highlight on the rounded lip, then a shadowed cove under it
    lip = int(h * 0.12)
    img[:lip] *= np.linspace(1.04, 1.0, lip)[:, None, None]
    img[lip:lip + max(2, h // 22)] *= 0.86
    img[lip + max(2, h // 22):lip + max(4, h // 11)] *= 0.94
    # scuffs and grime near the floor
    scuff = np.clip(periodic_noise(rng, (h, n), 2.5) - 1.4, 0, None) * (yy > 0.55) * 0.18
    img *= (1 - scuff)[..., None]
    img[-max(2, h // 40):] *= 0.8                                        # dark line where it meets the carpet
    return img, h


for name in PAPERS:
    paper = np.asarray(Image.open(B + name + ".png").convert("RGB"), float)
    n = paper.shape[0]
    band, h = baseboard_band(n)
    out = paper.copy()
    out[n - h:] = band
    cl = max(2, n // 256)                                                # caulk line above the board
    out[n - h - cl:n - h] = out[n - h - cl:n - h] * 0.6 + np.array([210, 205, 190]) * 0.4
    out[n - h - 3 * cl:n - h - cl] *= 0.93                               # a faint shadow on the paper
    Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), "RGB").save(B + name + "_baseboard.png", optimize=True)
    print("wrote", B + name + "_baseboard.png")

# ------------------------------------------------------------------ outlet (draw at 3:5, save square)
W, H = 300, 500
im = Image.new("RGB", (W, H), (226, 221, 200))
d = ImageDraw.Draw(im)
d.rectangle([0, 0, W - 1, H - 1], outline=(196, 190, 168), width=10)          # bevelled edge
d.rectangle([10, 10, W - 11, H - 11], outline=(236, 232, 214), width=6)


def receptacle(cy):
    d.rounded_rectangle([60, cy - 75, W - 60, cy + 75], radius=38, fill=(214, 208, 186), outline=(184, 178, 156), width=5)
    d.rectangle([98, cy - 42, 114, cy + 10], fill=(40, 36, 30))              # slots
    d.rectangle([186, cy - 48, 202, cy + 10], fill=(40, 36, 30))
    d.rectangle([134, cy + 18, 166, cy + 37], fill=(40, 36, 30))             # ground hole: flat top,
    d.chord([134, cy + 18, 166, cy + 56], 0, 180, fill=(40, 36, 30))         # round bottom


receptacle(140)
receptacle(H - 140)
d.ellipse([W // 2 - 16, H // 2 - 16, W // 2 + 16, H // 2 + 16], fill=(170, 166, 150), outline=(130, 126, 110), width=3)
d.line([W // 2 - 12, H // 2, W // 2 + 12, H // 2], fill=(100, 96, 84), width=4)  # screw slot
a = np.asarray(im, float)
a *= (1 + periodic_noise(rng, (H, W), 3) * 0.02 + periodic_noise(rng, (H, W), 0.7) * 0.01)[..., None]
a *= 1 - 0.06 * (np.arange(H) / H)[:, None, None]                            # slightly grubbier at the bottom
Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGB").resize((256, 256), Image.LANCZOS).save(B + "wall_outlet.png", optimize=True)
print("wrote", B + "wall_outlet.png")
