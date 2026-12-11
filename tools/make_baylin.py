#!/usr/bin/env python3
"""Baylin: a 128 x 128 humanoid skin with outer layers (hair, jacket, sleeves, jeans), and his spawn egg. The model is the vanilla humanoid
layout built at twice the size and drawn at half (see BaylinRenderer), so every face has twice the pixels. Painted from the author's
photos by description only (messy ginger-brown hair, a faded charcoal canvas work jacket with a corduroy collar, brass zip, zip chest
pocket, a small patch, a white embroidered logo, slash pockets, double-stitched seams and a buttoned cuff and hem; faded blue bootcut
jeans with white stitched back pockets; brown square-toe boots). No photograph is used in the texture.

    python3 tools/make_baylin.py
"""
import numpy as np
from PIL import Image, ImageDraw, ImageFont

R = "src/main/resources/assets/backrooms/"
rng = np.random.default_rng(2612)
T = Image.new("RGBA", (128, 128), (0, 0, 0, 0))


def noise(w, h, scale):
    small = rng.random((max(2, h // scale + 2), max(2, w // scale + 2)))
    im = Image.fromarray((small * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC)
    return np.asarray(im, float) / 255.0


def fabric(w, h, base, var=10, fade=16, weave=2.0, alpha=255):
    n = noise(w, h, 5) - 0.5
    fine = rng.random((h, w)) - 0.5
    a = np.ones((h, w, 3)) * np.array(base, float)
    a += fade * n[..., None] + var * 0.5 * fine[..., None]
    if weave:
        yy, xx = np.mgrid[0:h, 0:w]
        a += (((xx + yy) % 2) * 2 - 1)[..., None] * weave
    out = np.dstack([np.clip(a, 0, 255), np.full((h, w), alpha)]).astype(np.uint8)
    return Image.fromarray(out, "RGBA")


def box(ox, oy, w, h, d):
    """Texture rectangles (x, y, w, h) of a box's six faces, in the vanilla layout."""
    return {"top": (ox + d, oy, w, d), "bottom": (ox + d + w, oy, w, d), "right": (ox, oy + d, d, h), "front": (ox + d, oy + d, w, h),
            "left": (ox + d + w, oy + d, d, h), "back": (ox + 2 * d + w, oy + d, w, h)}


def put(rect, im):
    x, y, w, h = rect
    assert im.size == (w, h), (im.size, rect)
    T.paste(im, (x, y))


SKIN = (228, 188, 162); SKIN_D = (205, 160, 134); SKIN_L = (240, 204, 180)
HAIR = (172, 124, 76); HAIR_L = (210, 164, 100); HAIR_D = (128, 90, 54)
SHIRT = (46, 46, 50)
JACKET = (64, 64, 60); JACKET_L = (84, 84, 78); JACKET_D = (50, 50, 48)
COLLAR = (84, 78, 70)
JEANS = (66, 104, 150); JEANS_L = (104, 142, 184); JEANS_D = (46, 78, 118)
BOOT = (132, 88, 52); BOOT_L = (170, 122, 76); BOOT_D = (92, 58, 34)
BRASS = (196, 166, 76); STITCH = (30, 30, 28); WHITE = (236, 236, 232)
SEAM = (52, 52, 50)         # a stitch line on the jacket: only a shade darker than the cloth

# ============================================================== head (base 0,0; hair layer 64,0), 16 x 16 x 16
H = box(0, 0, 16, 16, 16)
HH = box(64, 0, 16, 16, 16)
for f in ("top", "bottom", "right", "front", "left", "back"):
    put(H[f], fabric(H[f][2], H[f][3], SKIN, 8, 10, 0))
# base hair under the hat layer: the top, the upper sides and back
put(H["top"], fabric(16, 16, HAIR_D, 18, 10, 0))
for f, n in (("right", 7), ("left", 7), ("back", 12)):
    im = fabric(16, 16, HAIR_D, 18, 10, 0)
    skin = fabric(16, 16 - n, SKIN, 8, 10, 0)
    im.paste(skin, (0, n))
    put(H[f], im)
# the face
fi = fabric(16, 16, SKIN, 8, 8, 0)
d = ImageDraw.Draw(fi)
d.rectangle((0, 0, 15, 3), fill=HAIR_D + (255,))                        # under the fringe
d.rectangle((1, 11, 14, 15), fill=SKIN_D + (255,)) if False else None
for x in range(1, 15):                                                  # jaw shading
    d.point((x, 15), fill=SKIN_D + (255,))
d.rectangle((1, 9, 2, 11), fill=(236, 168, 150, 70))                    # cheeks
d.rectangle((13, 9, 14, 11), fill=(236, 168, 150, 70))
# eyes: white, a blue-grey iris, a dark lid line; level brows, a little lower on the right (a smirk)
for ex, flip in ((3, 0), (9, 1)):
    d.rectangle((ex, 7, ex + 3, 8), fill=(238, 238, 236, 255))
    ix = ex + (2 if not flip else 1)
    d.rectangle((ix, 7, ix + 1, 8), fill=(98, 124, 150, 255))
    d.point((ix, 7), fill=(30, 36, 44, 255))
    d.line((ex, 6, ex + 3, 6), fill=(70, 50, 38, 255))
d.line((3, 5, 6, 5), fill=(150, 108, 66, 255)); d.line((9, 5, 12, 5), fill=(150, 108, 66, 255))
d.point((9, 4), fill=(150, 108, 66, 255))
# the nose: a light bridge, a shaded side, nostrils
d.line((7, 8, 7, 10), fill=SKIN_L + (255,)); d.line((9, 8, 9, 11), fill=SKIN_D + (255,))
d.point((7, 11), fill=(176, 122, 104, 255)); d.point((9, 11), fill=(176, 122, 104, 255)); d.line((8, 11, 8, 11), fill=SKIN_D + (255,))
# the mouth: a closed, slightly crooked smile
d.line((5, 13, 10, 13), fill=(168, 100, 92, 255)); d.line((6, 14, 9, 14), fill=(200, 134, 120, 255))
d.point((11, 12), fill=(186, 118, 106, 255)); d.point((4, 13), fill=(190, 120, 108, 255))
d.point((11, 13), fill=SKIN_D + (255,))
put(H["front"], fi)
# ears on the side faces
for f in ("right", "left"):
    im = Image.new("RGBA", (16, 16))
    pass
for f in ("right", "left"):
    r = H[f]
    patch = fabric(3, 4, SKIN_D, 6, 4, 0)
    T.paste(patch, (r[0] + (6 if f == "right" else 7), r[1] + 7))
# the hair layer: strands, an uneven fringe, longer at the back, thicker on top, a tuft
def strand_layer(w, h, depth_fn, base=HAIR):
    im = fabric(w, h, base, 24, 18, 0, alpha=0)
    arr = np.asarray(im).copy()
    for x in range(w):
        dep = depth_fn(x)
        for y in range(h):
            if y <= dep:
                c = np.array(base, float) + (rng.random() - 0.5) * 22
                if (x + y // 2) % 3 == 0:
                    c = c * 0.55 + np.array(HAIR_L) * 0.45
                if (x * 7 + y) % 5 == 0:
                    c = c * 0.7 + np.array(HAIR_D) * 0.3
                arr[y, x, :3] = np.clip(c, 0, 255)
                arr[y, x, 3] = 255
    return Image.fromarray(arr, "RGBA")


fr = rng.integers(3, 7, 16)
put(HH["top"], strand_layer(16, 16, lambda x: 99))
put(HH["front"], strand_layer(16, 16, lambda x: int(fr[x])))
put(HH["right"], strand_layer(16, 16, lambda x: 5 + (x % 4 == 0) * 2 if x > 2 else 8))
put(HH["left"], strand_layer(16, 16, lambda x: 5 + (x % 4 == 1) * 2 if x < 13 else 8))
bk = rng.integers(9, 13, 16)
put(HH["back"], strand_layer(16, 16, lambda x: int(bk[x])))
# two tufts standing up on top (their own small boxes, 4 x 4 x 4 at 112,32 and 112,44)
for oy in (32, 44):
    tb = box(112, oy, 4, 4, 4)
    for f, r in tb.items():
        put(r, strand_layer(r[2], r[3], lambda x: 99, HAIR_L))

# ============================================================== body base (32,32) and jacket layer (32,64): 16 x 24 x 8
B = box(32, 32, 16, 24, 8)
J = box(32, 64, 16, 24, 8)
for f, r in B.items():
    put(r, fabric(r[2], r[3], SHIRT, 8, 10))
# jeans at the hips, visible under the jacket's hem: front, sides, back
for f in ("front", "back", "right", "left"):
    r = B[f]
    jeans = fabric(r[2], 6, JEANS, 12, 14)
    T.paste(jeans, (r[0], r[1] + 18))
# back pockets, white double stitching
bk = B["back"]
dj = ImageDraw.Draw(T)
for px0 in (bk[0] + 1, bk[0] + 9):
    dj.rectangle((px0, bk[1] + 19, px0 + 5, bk[1] + 23), outline=JEANS_D + (255,))
    dj.line((px0 + 1, bk[1] + 20, px0 + 4, bk[1] + 20), fill=(220, 216, 204, 255))
    dj.line((px0 + 1, bk[1] + 21, px0 + 3, bk[1] + 22), fill=(220, 216, 204, 255))
    dj.line((px0 + 4, bk[1] + 21, px0 + 2, bk[1] + 22), fill=(220, 216, 204, 255))
# jacket: faded canvas, lighter worn patches at the elbows, shoulders and hem
for f, r in J.items():
    w, h = r[2], r[3]
    if f in ("top", "bottom"):
        put(r, fabric(w, h, JACKET, 10, 14))
        continue
    h2 = 19 if f in ("front", "back", "right", "left") else h
    im = fabric(w, h, JACKET, 12, 22)
    arr = np.asarray(im).copy()
    arr[h2:, :, 3] = 0
    im = Image.fromarray(arr, "RGBA")
    d = ImageDraw.Draw(im)
    # the hem band, gathered, with a stitched edge
    d.rectangle((0, 16, w - 1, 18), fill=JACKET_D + (255,))
    d.line((0, 16, w - 1, 16), fill=SEAM + (255,))
    for x in range(1, w, 2):
        d.point((x, 17), fill=(54, 54, 50, 255))
    put(r, im)
# the collar: corduroy, upstanding, ribbed
for f in ("front", "back", "right", "left"):
    r = J[f]
    w = r[2]
    col = Image.new("RGBA", (w, 3))
    cd = ImageDraw.Draw(col)
    for x in range(w):
        cd.line((x, 0, x, 2), fill=(COLLAR[0] + (6 if x % 2 else -6), COLLAR[1] + (6 if x % 2 else -6), COLLAR[2] + (6 if x % 2 else -6), 255))
    if f == "front":                                                      # the neck opening: shirt shows at the centre
        cd.rectangle((6, 0, 9, 1), fill=(0, 0, 0, 0))
        cd.rectangle((7, 2, 8, 2), fill=(0, 0, 0, 0)) if False else None
    T.paste(col, (r[0], r[1]))
top = J["top"]
ring = fabric(top[2], top[3], COLLAR, 8, 6, 0)
rd = ImageDraw.Draw(ring)
rd.rectangle((4, 2, 11, 5), fill=(0, 0, 0, 0))                           # the hole the neck comes through
for x in range(top[2]):
    rd.line((x, 0, x, 1), fill=(COLLAR[0] + 4 * (x % 2), COLLAR[1] + 4 * (x % 2), COLLAR[2] + 4 * (x % 2), 255)) if x % 3 == 0 else None
put(top, ring)
# the front: zip, chest pocket with its zip, patch, embroidery, slash pockets
fr_ = J["front"]; im = T.crop((fr_[0], fr_[1], fr_[0] + 16, fr_[1] + 24))
d = ImageDraw.Draw(im)
d.line((7, 3, 7, 16), fill=(44, 44, 40, 255)); d.line((8, 3, 8, 16), fill=(120, 110, 84, 255))
for y in range(3, 17, 2):
    d.point((8, y), fill=BRASS + (255,))
d.rectangle((7, 4, 8, 6), fill=BRASS + (255,))                          # the zip pull
# embroidered logo, wearer's right chest (viewer's left): a white word, a red arrow over the i, a small white spider
for x in (1, 2, 4, 5, 6):
    d.point((x, 7), fill=(222, 222, 216, 255))
for x in range(1, 7):
    d.point((x, 8), fill=(210, 210, 204, 255)) if x != 3 else None
d.point((3, 5), fill=(206, 44, 44, 255)); d.point((3, 6), fill=(206, 44, 44, 255)); d.point((2, 6), fill=(206, 44, 44, 255)); d.point((4, 6), fill=(206, 44, 44, 255))
for p in ((3, 10), (3, 11), (2, 10), (4, 10), (1, 11), (5, 11), (2, 12), (4, 12), (1, 13), (5, 13)):
    d.point(p, fill=(214, 214, 208, 255))
# the zip chest pocket (viewer's right): a slanted welt with a zip and brass pull, then the label beneath
d.line((10, 5, 14, 4), fill=SEAM + (255,)); d.line((10, 6, 14, 5), fill=JACKET_L + (255,)); d.line((10, 7, 14, 6), fill=SEAM + (255,))
d.point((14, 5), fill=BRASS + (255,)); d.point((13, 5), fill=BRASS + (255,))
d.rectangle((10, 9, 13, 12), fill=(228, 226, 218, 255))                  # the small woven label
d.rectangle((11, 10, 12, 11), fill=(224, 126, 38, 255)); d.point((12, 10), fill=(236, 236, 230, 255))
d.line((10, 12, 13, 12), fill=(120, 36, 40, 255))
# slash pockets low at the sides, double-stitched seams down the front panels
d.line((1, 13, 4, 17), fill=SEAM + (255,)); d.line((2, 13, 5, 17), fill=JACKET_L + (255,))
d.line((14, 13, 11, 17), fill=SEAM + (255,)); d.line((13, 13, 10, 17), fill=JACKET_L + (255,))
T.paste(im, (fr_[0], fr_[1]))
# the back: a yoke seam across the shoulders, double stitched, and a faded patch
bk_ = J["back"]; im = T.crop((bk_[0], bk_[1], bk_[0] + 16, bk_[1] + 24))
d = ImageDraw.Draw(im)
d.line((0, 8, 15, 8), fill=SEAM + (255,)); d.line((0, 9, 15, 9), fill=JACKET_L + (255,)); d.line((0, 10, 15, 10), fill=SEAM + (255,))
d.line((8, 10, 8, 16), fill=(52, 52, 48, 255))
for _ in range(60):
    x, y = int(rng.integers(0, 16)), int(rng.integers(3, 16))
    d.point((x, y), fill=(86, 86, 80, 255))
T.paste(im, (bk_[0], bk_[1]))
# the sides: a buckled waist tab with a brass button
for f in ("right", "left"):
    r = J[f]
    d = ImageDraw.Draw(T)
    d.rectangle((r[0] + 2, r[1] + 15, r[0] + 5, r[1] + 16), fill=JACKET_L + (255,))
    d.point((r[0] + 5, r[1] + 15), fill=BRASS + (255,)); d.point((r[0] + 5, r[1] + 16), fill=BRASS + (255,))

# ============================================================== arms: base shirt + skin hands (80,32 / 64,96); jacket sleeves (80,64 / 96,96)
for (bx, by, sx, sy, mirror) in ((80, 32, 80, 64, False), (64, 96, 96, 96, True)):
    A = box(bx, by, 8, 24, 8)
    S = box(sx, sy, 8, 24, 8)
    for f, r in A.items():
        im = fabric(r[2], r[3], SHIRT, 8, 10)
        if f in ("right", "front", "left", "back"):
            T.paste(fabric(r[2], 3, SKIN, 8, 8, 0), (0, 21), None) if False else None
            hand = fabric(r[2], 3, SKIN, 8, 8, 0)
            im.paste(hand, (0, 21))
            hd = ImageDraw.Draw(im)
            hd.line((1, 22, r[2] - 2, 22), fill=SKIN_D + (255,)) if f in ("front", "back") else None
        if f == "bottom":
            im = fabric(r[2], r[3], SKIN, 8, 8, 0)
        put(r, im)
    for f, r in S.items():
        w, h = r[2], r[3]
        if f == "bottom":
            put(r, Image.new("RGBA", (w, h)))
            continue
        im = fabric(w, h, JACKET, 12, 22)
        d = ImageDraw.Draw(im)
        if f != "top":
            arr = np.asarray(im).copy(); arr[20:, :, 3] = 0; im = Image.fromarray(arr, "RGBA"); d = ImageDraw.Draw(im)
            d.rectangle((0, 16, w - 1, 19), fill=JACKET_D + (255,))                 # the cuff
            d.line((0, 16, w - 1, 16), fill=SEAM + (255,)); d.line((0, 19, w - 1, 19), fill=SEAM + (255,))
            for x in range(0, w, 2):
                d.point((x, 18), fill=(56, 56, 52, 255))
            # the double-stitched seam down the sleeve, worn lighter patches at the elbow
            if f in ("front", "back"):
                d.line((2, 0, 2, 15), fill=SEAM + (255,)); d.line((3, 0, 3, 15), fill=JACKET_L + (255,))
                d.line((w - 3, 0, w - 3, 15), fill=SEAM + (255,))
                for _ in range(26):
                    d.point((int(rng.integers(0, w)), int(rng.integers(8, 13))), fill=(88, 88, 82, 255))
            if f in ("left", "right"):
                d.line((w // 2, 0, w // 2, 15), fill=SEAM + (255,))
            if f == "front" or (f == "right" and not mirror) or (f == "left" and mirror):
                d.rectangle((w - 3, 17, w - 2, 18), fill=BRASS + (255,))              # the cuff button
        else:
            d.line((0, 0, w - 1, 0), fill=SEAM + (255,))
        put(r, im)

# ============================================================== legs: base jeans + boots (0,32 / 32,96); jeans layer (0,64 / 0,96)
for (bx, by, sx, sy) in ((0, 32, 0, 64), (32, 96, 0, 96)):
    L = box(bx, by, 8, 24, 8)
    P = box(sx, sy, 8, 24, 8)
    for f, r in L.items():
        w, h = r[2], r[3]
        if f == "top":
            put(r, fabric(w, h, JEANS, 10, 12)); continue
        if f == "bottom":
            put(r, fabric(w, h, (40, 30, 26), 8, 6, 0)); continue
        im = fabric(w, h, JEANS, 12, 18)
        d = ImageDraw.Draw(im)
        # the boot, from the knee-height of a bootcut: brown leather, a stitched welt, a darker sole
        boot = fabric(w, 5, BOOT, 14, 20, 0)
        im.paste(boot, (0, 19))
        d.line((0, 19, w - 1, 19), fill=BOOT_D + (255,))
        d.line((0, 23, w - 1, 23), fill=(48, 34, 26, 255))
        if f == "front":
            d.rectangle((0, 21, w - 1, 22), fill=BOOT_L + (255,))                  # the sheen on the toe
            d.line((1, 20, w - 2, 20), fill=(190, 140, 90, 255))
        for x in range(1, w, 2):
            d.point((x, 22), fill=BOOT_D + (255,))
        put(r, im)
    for f, r in P.items():
        w, h = r[2], r[3]
        if f in ("top", "bottom"):
            put(r, Image.new("RGBA", (w, h))); continue
        im = fabric(w, h, JEANS, 12, 26)
        arr = np.asarray(im).copy(); arr[19:, :, 3] = 0
        # whiskers and knee fading
        for _ in range(70):
            x, y = int(rng.integers(0, w)), int(rng.integers(0, 6))
            arr[y, x, :3] = np.clip(np.array(JEANS_L) + rng.integers(-8, 8), 0, 255)
        for _ in range(70):
            x, y = int(rng.integers(0, w)), int(rng.integers(8, 13))
            arr[y, x, :3] = np.clip(np.array(JEANS_L) * 0.9 + rng.integers(-8, 8), 0, 255)
        im = Image.fromarray(arr, "RGBA")
        d = ImageDraw.Draw(im)
        d.line((0, 18, w - 1, 18), fill=(188, 202, 214, 255))                      # the frayed lighter hem
        d.line((0, 17, w - 1, 17), fill=JEANS_D + (255,))
        if f in ("left", "right"):
            d.line((w // 2, 0, w // 2, 16), fill=(150, 176, 204, 255))              # the outer seam
        if f == "front":
            d.line((1, 0, 1, 6), fill=JEANS_D + (255,))
        put(r, im)

T.save(R + "textures/entity/baylin.png")

# ---- spawn egg: a charcoal egg with ginger speckles
rr = np.random.default_rng(7)
egg = np.zeros((16, 16, 4), np.uint8)
yy, xx = np.mgrid[0:16, 0:16]
m = ((xx - 7.5) / 5.4) ** 2 + ((yy - 8.5) / 7.0) ** 2 <= 1
egg[m] = (66, 66, 62, 255)
sp = m & (rr.random((16, 16)) < 0.25)
egg[sp] = (170, 122, 74, 255)
edge = m & ~(((xx - 7.5) / 4.6) ** 2 + ((yy - 8.5) / 6.2) ** 2 <= 1)
egg[edge] = (40, 40, 38, 255)
Image.fromarray(egg).save(R + "textures/item/baylin_spawn_egg.png")
print("wrote baylin.png (128x128), baylin_spawn_egg.png")
