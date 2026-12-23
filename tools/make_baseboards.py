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
          "level0_wallpaper_floral_stripe", "level0_wallpaper_grasscloth", "level0_wallpaper_damask",
          "level0_wallpaper_argyle", "level0_wallpaper_pinstripe", "level0_wallpaper_trellis", "level0_wallpaper_stained",
          "level0_wallpaper_diamond", "level0_wallpaper_leaf", "level0_wallpaper_gilt", "level0_wallpaper_silver", "level0_wallpaper_green"]
rng = np.random.default_rng(1600)


DARK = {"level0_wallpaper_gilt": (62, 42, 30), "level0_wallpaper_silver": (54, 40, 32)}      # the Level 0 update: dark wood boards for the manor and waiting papers


def baseboard_band(n, col=(252, 251, 246)):
    """RGB band n wide, h tall, plus its height."""
    h = int(round(n * 2.5 / 16))
    yy = np.arange(h)[:, None] / h * np.ones((1, n))
    base = np.array(col, float)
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
    band, h = baseboard_band(n, DARK.get(name, (252, 251, 246)))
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

# ------------------------------------------------------------------ light switch plate (drawn 2.5:4, saved square)
W, H = 250, 400
im = Image.new("RGB", (W, H), (234, 229, 210))
d = ImageDraw.Draw(im)
d.rectangle([0, 0, W - 1, H - 1], outline=(200, 194, 172), width=9)
d.rectangle([9, 9, W - 10, H - 10], outline=(242, 238, 222), width=5)
d.rectangle([W // 2 - 34, H // 2 - 70, W // 2 + 34, H // 2 + 70], fill=(206, 200, 178), outline=(170, 164, 142), width=4)  # slot
for cy in (48, H - 48):
    d.ellipse([W // 2 - 13, cy - 13, W // 2 + 13, cy + 13], fill=(176, 172, 156), outline=(130, 126, 110), width=3)
    d.line([W // 2 - 9, cy, W // 2 + 9, cy], fill=(100, 96, 84), width=4)
a = np.asarray(im, float) * (1 + periodic_noise(rng, (H, W), 3) * 0.02)[..., None]
Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGB").resize((128, 128), Image.LANCZOS).save(B + "light_switch.png", optimize=True)
print("wrote", B + "light_switch.png")

# the toggle itself: plain ivory with a soft highlight
t = np.ones((32, 32, 3)) * np.array([246, 242, 228]) * (1 - 0.15 * (np.arange(32) / 32))[:, None, None]
Image.fromarray(np.clip(t, 0, 255).astype(np.uint8), "RGB").save(B + "light_switch_toggle.png", optimize=True)

# ------------------------------------------------------------------ thermostat (drawn 5:4, saved square)
def thermostat(name, momo):
    W, H = 500, 400
    im = Image.new("RGB", (W, H), (214, 204, 176))
    d = ImageDraw.Draw(im)
    d.rounded_rectangle([0, 0, W - 1, H - 1], radius=40, fill=(222, 212, 184), outline=(176, 166, 138), width=10)
    d.rounded_rectangle([60, 70, W - 60, 230], radius=14, fill=(60, 66, 52), outline=(120, 112, 90), width=6)   # bezel
    d.rectangle([80, 90, W - 80, 210], fill=(150, 176, 120) if not momo else (160, 186, 126))               # lcd
    ink = (40, 52, 30)

    def seg(x, y, w, h):
        d.rectangle([x, y, x + w, y + h], fill=ink)

    if not momo:
        x0 = 170
        seg(x0, 105, 60, 12); seg(x0 + 52, 105, 12, 45); seg(x0 + 52, 150, 12, 45)          # 7
        x1 = 260
        seg(x1, 105, 60, 12); seg(x1 + 52, 105, 12, 45); seg(x1, 145, 60, 12); seg(x1, 145, 12, 45); seg(x1, 183, 60, 12)  # 2
        d.ellipse([340, 105, 360, 125], outline=ink, width=5)
        d.text((100, 185), "SET 72", fill=ink)
    else:
        # M O M O in blocky segment letters
        for k, ch in enumerate("MOMO"):
            x = 98 + k * 78
            if ch == "O":
                seg(x, 105, 58, 11); seg(x, 183, 58, 11); seg(x, 105, 11, 89); seg(x + 47, 105, 11, 89)
            else:
                seg(x, 105, 11, 89); seg(x + 47, 105, 11, 89)
                d.polygon([(x + 6, 108), (x + 18, 108), (x + 34, 150), (x + 24, 158)], fill=ink)
                d.polygon([(x + 52, 108), (x + 40, 108), (x + 24, 150), (x + 34, 158)], fill=ink)
    for bx in (150, 250, 350):                                                         # three buttons
        d.rounded_rectangle([bx - 35, 270, bx + 35, 320], radius=10, fill=(200, 190, 162), outline=(150, 140, 112), width=4)
    d.text((W // 2 - 12, 345), "^ v", fill=(120, 110, 90))
    for gy in range(30, 60, 10):                                                       # vent slits
        d.line([150, gy, W - 150, gy], fill=(180, 170, 142), width=4)
    a = np.asarray(im, float) * (1 + periodic_noise(np.random.default_rng(7), (H, W), 3) * 0.02)[..., None]
    a *= 1 - 0.05 * (np.arange(H) / H)[:, None, None]
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGB").resize((256, 256), Image.LANCZOS).save(B + name + ".png", optimize=True)
    print("wrote", B + name + ".png")


thermostat("thermostat", False)
thermostat("thermostat_momo", True)

# ------------------------------------------------------------------ crown molding: the top 2.5/16 of each paper
def crown_band(n):
    h = int(round(n * 2.5 / 16))
    t = np.arange(h) / h                                   # 0 at the ceiling, 1 at the bottom edge
    prof = np.ones(h)
    prof[t < 0.12] = 1.03                                  # flat fillet against the ceiling
    cove = (t >= 0.14) & (t < 0.62)                        # the big concave cove: shadowed at the top, lit below
    prof[cove] = 0.80 + 0.22 * ((t[cove] - 0.14) / 0.48) ** 0.7
    prof[(t >= 0.12) & (t < 0.14)] = 0.78                  # crisp line under the fillet
    prof[(t >= 0.62) & (t < 0.66)] = 0.82                  # step down to the bead
    bead = (t >= 0.66) & (t < 0.84)
    prof[bead] = 0.95 + 0.08 * np.sin((t[bead] - 0.66) / 0.18 * np.pi)
    prof[(t >= 0.84) & (t < 0.9)] = 0.86                   # small cove under the bead
    prof[t >= 0.9] = 0.99                                  # bottom fillet
    base = np.array([250, 249, 243], float)
    grain = periodic_noise(rng, (h, n), 0.6) * 0.01
    img = base * (prof[:, None] + grain)[..., None]
    return img, h


for name in PAPERS:
    paper = np.asarray(Image.open(B + name + ".png").convert("RGB"), float)
    n = paper.shape[0]
    band, h = crown_band(n)
    out = paper.copy()
    out[:h] = band
    cl = max(2, n // 256)
    out[h:h + cl] = out[h:h + cl] * 0.6 + np.array([210, 205, 190]) * 0.4     # caulk line
    out[h + cl:h + 4 * cl] *= np.linspace(0.85, 1.0, 3 * cl)[:, None, None]  # the molding's shadow on the paper
    Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), "RGB").save(B + name + "_crown.png", optimize=True)
    print("wrote", B + name + "_crown.png")

# ------------------------------------------------------------------ door casing: grooves run lengthwise (vertical)
n = 128
x = np.arange(n) / n
prof = np.ones(n)
prof[x < 0.08] = 0.82                                    # shadowed outer edge
prof[(x >= 0.08) & (x < 0.14)] = 1.03                    # small bead
prof[(x >= 0.30) & (x < 0.36)] = 0.85                    # groove
prof[(x >= 0.56) & (x < 0.62)] = 0.85                    # groove
prof[x >= 0.86] = 0.96 + 0.06 * ((x[x >= 0.86] - 0.86) / 0.14)    # bevel toward the opening
img = np.array([251, 250, 245], float) * (prof[None, :] + periodic_noise(rng, (n, n), 0.6) * 0.008)[..., None]
Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGB").save(B + "door_casing.png", optimize=True)
print("wrote", B + "door_casing.png")
lining = np.array([246, 245, 238], float) * (1 + periodic_noise(rng, (n, n), 1.5) * 0.01)[..., None]
Image.fromarray(np.clip(lining, 0, 255).astype(np.uint8), "RGB").save(B + "door_lining.png", optimize=True)
print("wrote", B + "door_lining.png")

# ------------------------------------------------------------------ pitfall wall: damp, stained concrete
n = 256
base = 62 + periodic_noise(rng, (n, n), 4) * 9 + periodic_noise(rng, (n, n), 0.8) * 5
streaks = np.clip(np.repeat(periodic_noise(rng, (n // 8, n), 1.2), 8, axis=0), 0, None) * 10   # water stains running down
pores = (periodic_noise(rng, (n, n), 0.35) > 1.8) * 18
tone = base - streaks - pores
img = np.stack([tone, tone * 0.98, tone * 0.93], -1)
Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGB").save(B + "pitfall_wall.png", optimize=True)
print("wrote", B + "pitfall_wall.png")
