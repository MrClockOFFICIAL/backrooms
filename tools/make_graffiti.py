#!/usr/bin/env python3
"""The Fisher Mill's graffiti decals: 100 pieces, all original, made-up words and phrases.

Each piece is a transparent layer of spray paint (so it goes over brick, concrete or sheet
metal alike), from one block up to 4 wide by 2 tall, cut into one texture per block. Styles:
bubble throw-ups, chrome pieces on a cloud, blocky 3D letters, hollow outlines, marker tags
and hand-styles, stencils, doodles, splatters and roller strokes, and layers on top of each
other: old faded tags under new pieces, grey buff patches painted over, tags across throw-ups.

Writes:
  textures/block/graffiti/gt_NNN.png, models/block/graffiti/gt_NNN.json (one per tile)
  blockstates/graffiti_decal.json, the item, the name
  src/main/java/net/lal/backrooms/fisher_mill/GraffitiPieces.java (each piece's size and first tile)
  samples/graffiti_all.jpg (every piece on a concrete wall, for the README)

    python3 tools/make_graffiti.py
"""
import json
import math
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

R = "src/main/resources/assets/backrooms/"
TEX = R + "textures/block/graffiti/"
MOD = R + "models/block/graffiti/"
T = 64            # texture pixels per block
S = 128           # drawing pixels per block (drawn big, scaled down)
rng = np.random.default_rng(2049)

F = "/usr/share/fonts/"
FONTS = {
    "bubble": [F + "opentype/inter/Inter-Black.otf", F + "opentype/inter/InterDisplay-Black.otf", F + "opentype/inter/Inter-ExtraBold.otf"],
    "block": [F + "truetype/dejavu/DejaVuSans-Bold.ttf", F + "truetype/jetbrains-mono/JetBrainsMono-Bold.ttf", F + "truetype/freefont/FreeSansBold.ttf"],
    "tag": [F + "truetype/freefont/FreeSansBoldOblique.ttf", F + "opentype/inter/Inter-BlackItalic.otf", F + "truetype/dejavu/DejaVuSansMono-BoldOblique.ttf",
            F + "truetype/freefont/FreeSerifBoldItalic.ttf"],
    "stencil": [F + "truetype/dejavu/DejaVuSansMono-Bold.ttf", F + "truetype/freefont/FreeMonoBold.ttf"],
}


def font(kind, size):
    for path in rng.permutation(FONTS[kind]):
        try:
            return ImageFont.truetype(str(path), int(size))
        except OSError:
            continue
    return ImageFont.load_default(int(size))


WORDS = ["FSHR", "DUST", "MLL", "KAYO", "RUST", "ZEPH", "VOID", "OKRA", "SOKO", "VEXA", "NUBI", "TROV", "MOLT", "GRIM", "FLUX",
         "ORBO", "PIKE", "LUMA", "BRAK", "SNIB", "DOZE", "WISP", "KNOT", "FUME", "HUSK", "GLUM", "RAZE", "OMEN", "ZILO", "YOKE",
         "KIBO", "SLUG", "TEMO", "VANT", "QUIB", "DRAB", "FOGG", "MIRK", "NOVA", "PLUX"]
PHRASES = ["WAS HERE", "KEEP OUT", "NO EXIT", "WAKE UP", "DONT LOOK UP", "GO HOME", "LISTEN", "STAY OUT", "WHO'S THERE",
           "1949", "RUN", "LOST", "HELLO?", "NOBODY HOME", "TOO QUIET", "MILL RATS", "FLOUR POWER", "TURN BACK", "STILL HERE",
           "NOT ALONE", "BEHIND YOU", "ONE WAY", "LOOK DOWN", "COUNT THE FLOORS", "NO WAY OUT", "FLOOR 11", "DONT STOP",
           "ALWAYS NIGHT", "CLOSED 1949", "HOLD YOUR BREATH", "SHE WATCHES", "ECHO", "UP NOT DOWN"]
CREWS = ["FMQ", "DSK", "NBQ", "TFO", "KLB", "OTR", "MLR", "SBK"]


def hexc(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


# fill top, fill bottom, outline, shadow
PALETTES = [("#f4f4ee", "#c4d6f2", "#111114", "#2a58d0"), ("#ffd23a", "#ff6418", "#18181a", "#7a1fb0"),
            ("#82f0ff", "#2a86ff", "#101018", "#ff3c9c"), ("#ff80cc", "#c01e86", "#121214", "#18cf88"),
            ("#bcff5c", "#34ae38", "#0d0d0f", "#f2f2ec"), ("#ff4c3a", "#a01212", "#efefe6", "#202024"),
            ("#ffffff", "#8a8a96", "#101012", "#3050c4"), ("#3a3a3a", "#060606", "#f4f4f0", "#cc2222"),
            ("#ffe9a8", "#e0a020", "#2a1608", "#1e8a8a"), ("#d0a6ff", "#6a2ad0", "#0e0a14", "#ffd040"),
            ("#a6ffe9", "#1fae8a", "#06140f", "#ff6a3a"), ("#ff9e5a", "#d0401a", "#1a0e08", "#3ad0ff")]
SPRAY = [hexc(c) for c in ("#111114", "#f2f2ee", "#d42020", "#2a6ad8", "#28a050", "#f0c020", "#e050b0", "#ff7a20", "#8a40e0", "#3ad0d0")]


# ------------------------------------------------------------------ helpers on RGBA layers
def blank(w, h):
    return Image.new("RGBA", (w, h), (0, 0, 0, 0))


def over(dst, src, xy=(0, 0)):
    dst.alpha_composite(src, xy)
    return dst


def solid(mask, colour, alpha=255):
    layer = Image.new("RGBA", mask.size, colour + (0,))
    layer.putalpha(mask.point(lambda v: v * alpha // 255))
    return layer


def gradient(mask, top, bottom):
    w, h = mask.size
    yy = np.linspace(0, 1, h)[:, None, None]
    arr = np.array(top, float) * (1 - yy) + np.array(bottom, float) * yy
    arr = np.repeat(arr, w, axis=1)
    img = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGB").convert("RGBA")
    img.putalpha(mask)
    return img


def shift(m, dx, dy):
    out = Image.new("L", m.size, 0)
    out.paste(m, (int(dx), int(dy)))
    return out


def dilate(m, r):
    return m.filter(ImageFilter.MaxFilter(max(3, int(r)) | 1))


def wear(layer, amount):
    """Peel and fade: knock holes in the paint with noise."""
    if amount <= 0:
        return layer
    w, h = layer.size
    n = np.asarray(Image.fromarray((rng.random((h // 8 + 1, w // 8 + 1)) * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC), float) / 255
    a = np.asarray(layer.getchannel("A"), float) * np.clip((n - amount * 0.6) / 0.4 + 0.3, 0, 1)
    out = layer.copy()
    out.putalpha(Image.fromarray(a.astype(np.uint8)))
    return out


def letters_mask(word, kind, box, tilt=8, squeeze=0.86, jitter=0.05):
    """A mask of the word's letters crowded into box (x, y, w, h)."""
    x0, y0, bw, bh = box
    px = bh * 0.9
    while True:
        f = font(kind, px)
        widths = [max(1, f.getbbox(ch)[2] - f.getbbox(ch)[0]) if ch != " " else px * 0.35 for ch in word]
        total = sum(wd * squeeze for wd in widths)
        if total <= bw or px < 10:
            break
        px *= 0.93
    W, H = int(x0 + bw + bh), int(y0 + bh * 2)
    mask = Image.new("L", (W, H), 0)
    x = x0 + (bw - total) / 2
    for ch, wd in zip(word, widths):
        if ch != " ":
            cell = Image.new("L", (int(px * 2), int(px * 2)), 0)
            ImageDraw.Draw(cell).text((px, px), ch, font=f, fill=255, anchor="mm")
            cell = cell.rotate(rng.uniform(-tilt, tilt), resample=Image.BICUBIC)
            dy = rng.uniform(-jitter, jitter) * bh
            mask.paste(255, (int(x + wd / 2 - px), int(y0 + bh / 2 - px + dy)), cell)
        x += wd * squeeze
    return mask


def crop_to(m, size):
    out = Image.new("L", size, 0)
    out.paste(m.crop((0, 0) + size), (0, 0))
    return out


# ------------------------------------------------------------------ the styles
def throwup(size, word, pal, box=None, round_=1.0, drips=4, shine=True):
    w, h = size
    box = box or (w * 0.06, h * 0.12, w * 0.88, h * 0.76)
    top, bottom, line, shade = (hexc(c) for c in pal)
    m = crop_to(letters_mask(word, "bubble", box), size)
    m = dilate(m, S / 22 * round_).filter(ImageFilter.GaussianBlur(S / 26 * round_)).point(lambda v: 255 if v > 110 else 0)
    o = dilate(m, S / 16)
    d3 = S / 22
    out = blank(w, h)
    over(out, solid(o.filter(ImageFilter.GaussianBlur(S / 16)), shade, 70))              # overspray halo
    over(out, solid(shift(o, d3, d3), shade))                                            # 3D shadow
    over(out, solid(o, line))
    over(out, gradient(m, top, bottom))
    if shine:
        rim = Image.fromarray(np.clip(np.asarray(m, int) - np.asarray(shift(m, S / 50, S / 50), int), 0, 255).astype(np.uint8))
        over(out, solid(rim, (255, 255, 255), 210))
    dr = ImageDraw.Draw(out)
    mm = np.asarray(m) > 0
    cols = np.where(mm.any(0))[0]
    for _ in range(drips if len(cols) else 0):
        cx = int(rng.choice(cols))
        cy = int(np.where(mm[:, cx])[0][-1])
        ln = rng.uniform(S * 0.08, S * 0.3)
        dr.line([(cx, cy - 2), (cx, cy + ln)], fill=bottom + (255,), width=max(3, S // 40))
        dr.ellipse([cx - S / 45, cy + ln - S / 45, cx + S / 45, cy + ln + S / 45], fill=bottom + (255,))
    for _ in range(3 if shine and len(cols) else 0):
        cx = int(rng.choice(cols))
        cy = int(np.where(mm[:, cx])[0][0]) + S // 12
        dr.ellipse([cx - S / 40, cy - S / 40, cx + S / 40, cy + S / 40], fill=(255, 255, 255, 230))
    return out


def cloud(size, colour=(245, 245, 240), line=(16, 16, 18)):
    """A puffy cloud of paint behind a piece."""
    w, h = size
    m = Image.new("L", size, 0)
    d = ImageDraw.Draw(m)
    for _ in range(14):
        cx, cy = rng.uniform(w * 0.15, w * 0.85), rng.uniform(h * 0.25, h * 0.75)
        r = rng.uniform(h * 0.15, h * 0.32)
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=255)
    out = blank(w, h)
    over(out, solid(dilate(m, S / 20), line))
    over(out, solid(m, colour))
    return out


def blocky(size, word, pal, depth=6):
    """Straight-edged block letters extruded in 3D."""
    w, h = size
    top, bottom, line, shade = (hexc(c) for c in pal)
    m = crop_to(letters_mask(word, "block", (w * 0.05, h * 0.15, w * 0.9, h * 0.7), tilt=3, squeeze=0.95, jitter=0.02), size)
    m = dilate(m, S / 30)
    out = blank(w, h)
    for k in range(depth, 0, -1):
        over(out, solid(dilate(shift(m, k * S / 60, k * S / 60), S / 40), shade))
    over(out, solid(dilate(m, S / 22), line))
    over(out, gradient(m, top, bottom))
    # a highlight bar through the letters
    band = Image.new("L", size, 0)
    ImageDraw.Draw(band).rectangle([0, h * 0.3, w, h * 0.36], fill=255)
    over(out, solid(Image.fromarray(np.minimum(np.asarray(band), np.asarray(m))), (255, 255, 255), 120))
    return out


def hollow(size, word, colour):
    """Just the outline of bubble letters, a quick fill-in never finished."""
    w, h = size
    m = crop_to(letters_mask(word, "bubble", (w * 0.06, h * 0.15, w * 0.88, h * 0.7)), size)
    m = dilate(m, S / 24).filter(ImageFilter.GaussianBlur(S / 30)).point(lambda v: 255 if v > 110 else 0)
    ring = Image.fromarray(np.clip(np.asarray(dilate(m, S / 22), int) - np.asarray(m, int), 0, 255).astype(np.uint8))
    out = solid(ring, colour)
    if rng.random() < 0.5:                                         # a few streaks of fill, abandoned
        dr = ImageDraw.Draw(out)
        fill = SPRAY[rng.integers(0, len(SPRAY))]
        for _ in range(4):
            y = rng.uniform(h * 0.3, h * 0.7)
            dr.line([(rng.uniform(0, w * 0.4), y), (rng.uniform(w * 0.4, w), y + rng.uniform(-10, 10))], fill=fill + (150,), width=S // 14)
        out = Image.composite(out, blank(w, h), dilate(m, S / 22))
    return out


def tag(size, word, colour, weight=None, box=None):
    """A hand-style tag: leaning, loopy, with an underline swoosh."""
    w, h = size
    box = box or (w * 0.08, h * 0.2, w * 0.84, h * 0.55)
    m = crop_to(letters_mask(word, "tag", box, tilt=14, squeeze=0.8, jitter=0.1), size)
    m = dilate(m, weight or S / 55)                                  # a marker's width, at least
    out = solid(m, colour)
    dr = ImageDraw.Draw(out)
    x0, y0, bw, bh = box
    yb = y0 + bh * 1.02
    pts = [(x0 + bw * i / 8, yb + math.sin(i * 1.6 + rng.uniform(0, 3)) * bh * 0.08) for i in range(9)]
    dr.line(pts, fill=colour + (255,), width=max(2, S // 40))
    if rng.random() < 0.7:                                          # a crown, a star or a halo over it
        cx, cy = x0 + bw * rng.uniform(0.2, 0.8), y0 - bh * 0.05
        r = bh * 0.15
        if rng.random() < 0.5:
            dr.line([(cx - r, cy + r), (cx - r, cy - r * 0.2), (cx - r * 0.3, cy + r * 0.3), (cx, cy - r),
                     (cx + r * 0.3, cy + r * 0.3), (cx + r, cy - r * 0.2), (cx + r, cy + r)], fill=colour + (255,), width=max(2, S // 50))
        else:
            dr.ellipse([cx - r * 1.4, cy - r * 0.5, cx + r * 1.4, cy + r * 0.5], outline=colour + (255,), width=max(2, S // 50))
    return out


def stencil(size, text, colour):
    """Stencilled lettering, with the stencil's bridges and soft overspray."""
    w, h = size
    m = crop_to(letters_mask(text, "stencil", (w * 0.05, h * 0.2, w * 0.9, h * 0.6), tilt=0, squeeze=1.0, jitter=0), size)
    m = dilate(m, S / 45)
    a = np.asarray(m).copy()
    for y in range(int(h * 0.25), int(h * 0.75), max(6, S // 10)):
        a[y:y + max(2, S // 40)] = 0                                 # the bridges
    m = Image.fromarray(a)
    out = blank(w, h)
    over(out, solid(m.filter(ImageFilter.GaussianBlur(S / 25)), colour, 90))
    over(out, solid(m, colour))
    return out


def doodle(size, colour):
    w, h = size
    out = blank(w, h)
    d = ImageDraw.Draw(out)
    c = colour + (255,)
    lw = max(3, S // 25)
    cx, cy, r = w / 2, h / 2, min(w, h) * 0.32
    kind = rng.integers(0, 8)
    if kind == 0:      # a smiley with x eyes
        d.ellipse([cx - r, cy - r, cx + r, cy + r], outline=c, width=lw)
        for ex in (-0.35, 0.35):
            x, y, e = cx + ex * r, cy - 0.25 * r, r * 0.15
            d.line([(x - e, y - e), (x + e, y + e)], fill=c, width=lw)
            d.line([(x - e, y + e), (x + e, y - e)], fill=c, width=lw)
        d.arc([cx - r * 0.5, cy - r * 0.1, cx + r * 0.5, cy + r * 0.6], 20, 160, fill=c, width=lw)
    elif kind == 1:    # an eye
        d.ellipse([cx - r * 1.3, cy - r * 0.6, cx + r * 1.3, cy + r * 0.6], outline=c, width=lw)
        d.ellipse([cx - r * 0.35, cy - r * 0.35, cx + r * 0.35, cy + r * 0.35], fill=c)
    elif kind == 2:    # an arrow
        d.line([(cx - r * 1.2, cy + r * 0.6), (cx + r, cy - r * 0.4)], fill=c, width=lw * 2)
        d.polygon([(cx + r * 1.3, cy - r * 0.6), (cx + r * 0.4, cy - r * 0.7), (cx + r * 0.9, cy + r * 0.1)], fill=c)
    elif kind == 3:    # a crown
        d.line([(cx - r, cy + r * 0.5), (cx - r, cy - r * 0.4), (cx - r * 0.4, cy + r * 0.1), (cx, cy - r * 0.7),
                (cx + r * 0.4, cy + r * 0.1), (cx + r, cy - r * 0.4), (cx + r, cy + r * 0.5), (cx - r, cy + r * 0.5)], fill=c, width=lw)
    elif kind == 4:    # a star
        pts = [(cx + r * (1 if i % 2 == 0 else 0.45) * math.sin(i * math.pi / 5), cy - r * (1 if i % 2 == 0 else 0.45) * math.cos(i * math.pi / 5)) for i in range(10)]
        d.polygon(pts, outline=c, width=lw)
    elif kind == 5:    # a spiral
        pts = [(cx + math.cos(t) * r * t / 12, cy + math.sin(t) * r * t / 12) for t in np.linspace(0, 12, 120)]
        d.line(pts, fill=c, width=lw)
    elif kind == 6:    # a big X
        d.line([(cx - r, cy - r), (cx + r, cy + r)], fill=c, width=lw * 2)
        d.line([(cx - r, cy + r), (cx + r, cy - r)], fill=c, width=lw * 2)
    else:              # a ghost
        d.ellipse([cx - r * 0.8, cy - r, cx + r * 0.8, cy + r * 0.4], outline=c, width=lw)
        d.line([(cx - r * 0.8, cy - r * 0.2), (cx - r * 0.8, cy + r), (cx - r * 0.3, cy + r * 0.7), (cx, cy + r),
                (cx + r * 0.3, cy + r * 0.7), (cx + r * 0.8, cy + r), (cx + r * 0.8, cy - r * 0.2)], fill=c, width=lw)
        for ex in (-0.3, 0.3):
            d.ellipse([cx + ex * r - r * 0.12, cy - r * 0.45, cx + ex * r + r * 0.12, cy - r * 0.2], fill=c)
    return out


def splatter(size, colour, n=None):
    w, h = size
    out = blank(w, h)
    d = ImageDraw.Draw(out)
    c = colour + (255,)
    for _ in range(n or rng.integers(3, 8)):
        x, y, r = rng.uniform(0, w), rng.uniform(0, h * 0.8), rng.uniform(S * 0.03, S * 0.12)
        d.ellipse([x - r, y - r, x + r, y + r], fill=c)
        for _ in range(rng.integers(4, 10)):
            a, dd = rng.uniform(0, 2 * math.pi), rng.uniform(r, r * 2.5)
            rr = rng.uniform(1, r * 0.3)
            d.ellipse([x + math.cos(a) * dd - rr, y + math.sin(a) * dd - rr, x + math.cos(a) * dd + rr, y + math.sin(a) * dd + rr], fill=c)
        d.line([(x, y), (x, y + rng.uniform(S * 0.1, S * 0.5))], fill=c, width=max(2, int(r * 0.4)))
    return out


def roller(size, colour, buff=False):
    """Paint-roller strokes, or a grey buff patch over older paint."""
    w, h = size
    out = blank(w, h)
    d = ImageDraw.Draw(out)
    if buff:
        x0, y0 = rng.uniform(0, w * 0.2), rng.uniform(0, h * 0.2)
        x1, y1 = rng.uniform(w * 0.6, w), rng.uniform(h * 0.6, h)
        d.rectangle([x0, y0, x1, y1], fill=colour + (235,))
        for x in np.arange(x0, x1, S * 0.3):                          # roller lap marks
            d.line([(x, y0), (x, y1)], fill=tuple(int(c * 0.9) for c in colour) + (235,), width=max(2, S // 30))
    else:
        for _ in range(rng.integers(1, 3)):
            y = rng.uniform(h * 0.2, h * 0.8)
            d.line([(0, y), (w, y + rng.uniform(-h * 0.2, h * 0.2))], fill=colour + (255,), width=int(S * 0.3))
    return wear(out, 0.3)


# ------------------------------------------------------------------ making the 100 pieces
OFFSETS = [(0, 0), (5, 3), (-6, -2), (3, -5), (-4, 5), (7, -1), (-2, -6), (6, 6), (0, 0)]
SIZES = [(1, 1)] * 38 + [(2, 1)] * 26 + [(3, 1)] * 10 + [(2, 2)] * 12 + [(3, 2)] * 8 + [(4, 2)] * 6


# ------------------------------------------------------------------ writing by hand: every letter is strokes of a can or a marker, not a font
GLYPH = {
    "A": [[(0, 1), (.28, .45), (.5, 0), (.74, .5), (1, 1.02)], [(.12, .66), (.92, .58)]], "B": [[(.08, 0), (.04, 1)], [(.05, .03), (.7, .04), (.8, .26), (.15, .47), (.85, .6), (.86, .9), (.03, 1)]],
    "C": [[(.95, .14), (.55, -.02), (.08, .4), (.2, .9), (.6, 1.02), (.98, .84)]], "D": [[(.1, 0), (.06, 1)], [(-.05, .03), (.6, .05), (.98, .45), (.75, .88), (0, 1)]],
    "E": [[(.95, 0), (.1, .04), (.06, 1), (1, .95)], [(.08, .5), (.75, .45)]], "F": [[(1, -.02), (.1, .04), (.05, 1.05)], [(.08, .48), (.72, .44)]],
    "G": [[(.92, .1), (.5, -.02), (.05, .42), (.25, .95), (.75, .98), (.95, .58), (.5, .56)]], "H": [[(.06, 0), (.03, 1)], [(.95, -.04), (.92, 1.02)], [(.04, .54), (.95, .46)]],
    "I": [[(.5, 0), (.46, 1)]], "J": [[(.2, 0), (.95, 0)], [(.65, 0), (.62, .8), (.35, 1.02), (.02, .78)]], "K": [[(.08, 0), (.04, 1)], [(.95, -.04), (.1, .52), (1, 1.08)]],
    "L": [[(.1, 0), (.05, .98), (.95, .94)]], "M": [[(0, 1), (.1, 0), (.5, .62), (.9, -.02), (1, 1)]], "N": [[(.04, 1), (.08, 0), (.9, 1), (.95, -.03)]],
    "O": [[(.55, 0), (.05, .4), (.2, .95), (.7, .98), (.98, .5), (.7, .04), (.4, .02)]], "P": [[(.08, 0), (.04, 1.05)], [(.02, .05), (.75, .02), (.92, .28), (.6, .52), (.06, .54)]],
    "Q": [[(.55, 0), (.05, .4), (.2, .92), (.7, .95), (.98, .5), (.7, .04), (.4, .02)], [(.55, .66), (1.05, 1.12)]], "R": [[(.08, 0), (.04, 1)], [(.02, .04), (.8, .04), (.85, .32), (.1, .52), (1, 1.05)]],
    "S": [[(.92, .1), (.45, -.02), (.08, .24), (.5, .48), (.94, .74), (.5, 1.02), (.02, .88)]], "T": [[(-.05, .05), (1.05, -.02)], [(.52, .02), (.48, 1.05)]],
    "U": [[(.05, 0), (.06, .7), (.45, 1.02), (.88, .72), (.94, -.03)]], "V": [[(0, 0), (.48, 1.03), (1.02, -.05)]], "W": [[(0, 0), (.24, 1), (.5, .35), (.76, 1), (1.04, -.05)]],
    "X": [[(0, 0), (1, 1.03)], [(1.02, -.03), (-.02, 1)]], "Y": [[(0, 0), (.5, .5)], [(1.03, -.05), (.3, 1.08)]], "Z": [[(.02, .04), (.98, 0), (.02, .98), (1.05, .95)]],
    "0": [[(.5, 0), (.1, .45), (.45, 1), (.9, .55), (.5, 0)]], "1": [[(.25, .22), (.55, 0), (.5, 1)]], "4": [[(.7, 1.03), (.72, 0), (.02, .66), (1, .62)]],
    "9": [[(.88, .3), (.45, .52), (.12, .25), (.55, 0), (.9, .25), (.7, 1.03)]], "?": [[(.1, .2), (.5, 0), (.88, .25), (.5, .55), (.48, .74)], [(.47, .97), (.5, 1)]], "'": [[(.5, 0), (.42, .2)]],
}
CAN = [hexc(c) for c in ("#151516", "#151516", "#1a1b1e", "#151516", "#202226", "#1e4431", "#284f39", "#7e2a32", "#8e3434", "#64262f", "#2f4f80", "#3c628f", "#3a7080", "#a8683c", "#8f9296")]
MURAL = [("#5d8f4e", "#a9b95c", "#17181a", "#c08a5a"), ("#9fc0cc", "#dfe4e2", "#17181c", "#c25c34"), ("#7c2f3a", "#c08a90", "#17181a", "#d8d6cf"), ("#2e6f7d", "#8fc3c6", "#141517", "#7a2c38"),
         ("#c65f34", "#e0a070", "#17171a", "#9cc2d0"), ("#cfcdc6", "#f0eee8", "#17181a", "#2f5f9e"), ("#33589a", "#93b2d8", "#141518", "#d8d6cf")]


def curve(pts, n=14):
    """A line drawn in one go through the points."""
    if len(pts) < 3:
        return pts
    p = [pts[0]] + list(pts) + [pts[-1]]
    out = []
    for a, b, c, d in zip(p, p[1:], p[2:], p[3:]):
        for k in range(n):
            t = k / n
            out.append(tuple(.5 * (2 * b[i] + (c[i] - a[i]) * t + (2 * a[i] - 5 * b[i] + 4 * c[i] - d[i]) * t * t + (3 * b[i] - a[i] - 3 * c[i] + d[i]) * t ** 3) for i in (0, 1)))
    return out + [pts[-1]]


def written(text, box, lean=.12, shake=.05, down=False):
    """The strokes of a word in a box; ``down`` puts the letters one under another."""
    x0, y0, bw, bh = box
    out = []
    n = max(1, len(text))
    y = 0.0
    for k, ch in enumerate(text):
        if ch not in GLYPH:
            continue
        cw, chh = (bw, bh / n) if down else (bw / n, bh)
        big = rng.uniform(.82, 1.1) * (1.12 if k == 0 and not down else 1)
        gx, gy = (x0 + bw * rng.uniform(0, .1), y0 + chh * k) if down else (x0 + cw * k, y0 + chh * (1 - big) * rng.uniform(.2, .9) + bh * .05 * math.sin(k * 1.3))
        w_, h_ = (cw * .84, chh * .8) if down else (cw * .82 * (.5 if ch in "I1'" else 1), chh * big)
        for s in GLYPH[ch]:
            pts = [(gx + (px + rng.normal(0, shake)) * w_ + (1 - py) * h_ * lean, gy + (py + rng.normal(0, shake * .7)) * h_) for px, py in s]
            out.append(curve(pts) if ch not in "AEFHIKLMNTVWXYZ147" or rng.random() < .3 else pts)
    return out


def lay(size, strokes, colour, wide, fuzz=True, drips=.25, alpha=235):
    """Paint along the strokes: a dense middle, a soft edge, a mist of specks, and runs where the can stood still."""
    w, h = size
    m = Image.new("L", (w, h), 0)
    d = ImageDraw.Draw(m)
    for s in strokes:
        n = len(s)
        for k, (a, b) in enumerate(zip(s, s[1:])):
            t = wide * (.78 + .34 * math.sin(math.pi * (k + 1) / n) + .1 * math.sin(k * .9))
            steps = max(1, int(math.dist(a, b) / 2))
            for q in range(steps + 1):
                x, y = a[0] + (b[0] - a[0]) * q / steps, a[1] + (b[1] - a[1]) * q / steps
                d.ellipse([x - t / 2, y - t / 2, x + t / 2, y + t / 2], fill=255)
        if rng.random() < drips and s:
            x, y = s[-1] if rng.random() < .5 else s[int(rng.integers(0, n))]
            run = h * rng.uniform(.06, .24)
            d.line([(x, y), (x + rng.normal(0, 1), y + run)], fill=230, width=max(2, int(wide * .28)))
            d.ellipse([x - wide * .22, y + run - wide * .25, x + wide * .22, y + run + wide * .25], fill=240)
    a = np.asarray(m.filter(ImageFilter.GaussianBlur(wide * (.16 if fuzz else .06))), float) / 255
    a = np.clip(a * 1.5 - .12, 0, 1)
    if fuzz:
        mist = np.asarray(m.filter(ImageFilter.GaussianBlur(wide * .9)), float) / 255
        a = np.maximum(a, (rng.random((h, w)) < mist * .22) * .55)
    a *= .86 + .14 * np.asarray(Image.fromarray((rng.random((h // 6 + 1, w // 6 + 1)) * 255).astype("uint8")).resize((w, h), Image.BILINEAR), float) / 255
    out = np.zeros((h, w, 4), np.uint8)
    out[..., :3] = colour
    out[..., 3] = (a * alpha).clip(0, 255)
    return Image.fromarray(out)


def swoosh(box):
    x0, y0, bw, bh = box
    y = y0 + bh * 1.12
    return curve([(x0 - bw * .04, y + bh * .06), (x0 + bw * .4, y - bh * .03), (x0 + bw * 1.02, y - bh * .1), (x0 + bw * .55, y + bh * .1)])


def fit(text, w, h, x=None, y=None):
    """A box for a word that keeps its letters about as wide as they are high."""
    lh = min(h, w / max(1, len(text)) * 1.35)
    bw = min(w, lh * len(text) * .8)
    return ((rng.uniform(0, max(1, w - bw)) if x is None else x), (rng.uniform(0, max(1, h - lh)) if y is None else y), bw, lh)


def scrawl(size, text, colour, area=None, wide=None, down=False):
    """A quick one-line tag."""
    w, h = size
    ax, ay, aw, ah = area or (w * .06, h * .1, w * .86, h * .74)
    if down:
        b = (ax, ay, aw, ah)
    else:
        q = fit(text, aw, ah)
        b = (ax + q[0], ay + q[1], q[2], q[3])
    s = written(text, b, lean=0 if down else rng.uniform(-.05, .3), down=down)
    if not down and rng.random() < .35:
        s.append(swoosh(b))
    return lay(size, s, colour, wide or S * rng.uniform(.034, .062), drips=rng.choice([0, .12, .35]))


def hollow_word(size, text, colour, area=None, fat=.2, wide=None):
    """Fat letters drawn as one outline and never filled in."""
    w, h = size
    ax, ay, aw, ah = area or (w * .1, h * .16, w * .78, h * .66)
    n = len(text)
    r = min(aw / n, ah) * fat
    m = Image.new("L", (w, h), 0)
    out = blank(w, h)
    for k, ch in enumerate(text):
        g = Image.new("L", (w, h), 0)
        d = ImageDraw.Draw(g)
        for s in written(ch, (ax + aw / n * k, ay, aw / n * .82, ah * rng.uniform(.88, 1)), lean=.05, shake=.03):
            for a, b in zip(s, s[1:]):
                steps = max(1, int(math.dist(a, b) / 2))
                for q in range(steps + 1):
                    x, y = a[0] + (b[0] - a[0]) * q / steps, a[1] + (b[1] - a[1]) * q / steps
                    d.ellipse([x - r, y - r, x + r, y + r], fill=255)
        t = wide or S * .036
        inner = np.asarray(g.filter(ImageFilter.GaussianBlur(3)), float) / 255
        outer = np.asarray(dilate(g, t * .55).filter(ImageFilter.GaussianBlur(3)), float) / 255
        edge = np.clip((outer > .5) * 1. - (np.asarray(g.filter(ImageFilter.MinFilter(int(t * .55) * 2 + 1)).filter(ImageFilter.GaussianBlur(2)), float) / 255 > .5), 0, 1)
        old = np.asarray(m, float) / 255 * (inner < .5)                    # a letter covers the one before it
        m = Image.fromarray((np.maximum(old, edge) * 255).astype("uint8"))
    a = np.asarray(m.filter(ImageFilter.GaussianBlur(1.2)), float) / 255
    mist = np.asarray(m.filter(ImageFilter.GaussianBlur(6)), float) / 255
    a = np.maximum(np.clip(a * 1.4, 0, 1), (rng.random((h, w)) < mist * .15) * .5)
    o = np.zeros((h, w, 4), np.uint8)
    o[..., :3] = colour
    o[..., 3] = a * 232
    return over(out, Image.fromarray(o)) or out


def mural(size, text, pal):
    """A big painted piece: swollen interlocking letters in two colours, a black line round them, a pale one outside it, bubbles, and older paint underneath."""
    w, h = size
    fill, light, line, back = [hexc(c) for c in pal]
    n = len(text)
    out = blank(w, h)
    g = Image.new("L", (w, h), 0)
    d = ImageDraw.Draw(g)
    for _ in range(int(5 + w / S * 3)):                                        # what it's painted over
        x, y, r = rng.uniform(w * .12, w * .88), rng.uniform(h * .25, h * .75), h * rng.uniform(.12, .27)
        d.ellipse([x - r, y - r, x + r, y + r], fill=255)
    over(out, solid(g.filter(ImageFilter.GaussianBlur(3)), back, 225))
    aw = w * .8 / n
    r = min(aw, h * .6) * .19
    face = np.zeros((h, w))
    ink = np.zeros((h, w))
    for k, ch in enumerate(text):
        g = Image.new("L", (w, h), 0)
        d = ImageDraw.Draw(g)
        for s in written(ch, (w * .1 + aw * k, h * rng.uniform(.17, .24), aw * .9, h * .56), lean=rng.uniform(-.1, .2), shake=.05):
            for a, b in zip(s, s[1:]):
                steps = max(1, int(math.dist(a, b) / 2))
                for q in range(steps + 1):
                    x, y = a[0] + (b[0] - a[0]) * q / steps, a[1] + (b[1] - a[1]) * q / steps
                    d.ellipse([x - r, y - r, x + r, y + r], fill=255)
        one = np.asarray(g, float) / 255
        rim = np.asarray(dilate(g, S * .035), float) / 255
        face = np.maximum(face * (rim < .5), one)
        ink = np.maximum(ink * (one < .5), rim)
    whole = Image.fromarray((ink * 255).astype("uint8"))
    over(out, solid(dilate(shift(whole, int(S * .06), int(S * .07)), S * .02), line, 240))       # its shadow
    over(out, solid(dilate(whole, S * .035), hexc("#d9d7d0"), 235))
    over(out, solid(whole, line, 245))
    f = Image.fromarray((face * 255).astype("uint8"))
    over(out, gradient(f, light, fill))
    spots = Image.new("L", (w, h), 0)
    d = ImageDraw.Draw(spots)
    for _ in range(int(w / S * 7)):
        x, y, q = rng.uniform(w * .1, w * .9), rng.uniform(h * .2, h * .8), S * rng.uniform(.03, .1)
        d.ellipse([x - q, y - q, x + q, y + q], fill=255)
    over(out, solid(Image.fromarray((np.asarray(spots, float) / 255 * face * 255).astype("uint8")), back, 210))
    shine = np.clip(face - np.asarray(shift(f, int(S * .03), int(S * .03)), float) / 255, 0, 1)
    over(out, solid(Image.fromarray((shine * 200).astype("uint8")), hexc("#eceae4"), 210))
    runs = [[(x, y), (x, y + h * rng.uniform(.05, .2))] for x, y in ((rng.uniform(w * .15, w * .85), h * rng.uniform(.68, .78)) for _ in range(int(w / S * 3)))]
    over(out, lay(size, runs, fill, S * .02, fuzz=False, drips=0))
    return out


def scribble(size, colour):
    """A face, a heart, an arrow, a crown, an eye, a figure of eight or just somebody trying the can."""
    w, h = size
    r = min(w, h) * rng.uniform(.24, .34)
    cx, cy = w * rng.uniform(.42, .58), h * rng.uniform(.42, .56)
    ring = lambda q, x=cx, y=cy, sq=1.0: curve([(x + q * math.cos(a) * rng.uniform(.92, 1.08), y + q * sq * math.sin(a) * rng.uniform(.92, 1.08)) for a in np.linspace(-1.2, 5.4, 9)])
    k = rng.integers(0, 7)
    if k == 0:
        s = [ring(r), [(cx - r * .4, cy - r * .35), (cx - r * .38, cy - r * .1)], [(cx + r * .35, cy - r * .38), (cx + r * .36, cy - r * .1)],
             curve([(cx - r * .55, cy + r * .25), (cx, cy + r * .6), (cx + r * .55, cy + r * .2)])]
    elif k == 1:
        s = [curve([(cx, cy + r), (cx - r, cy - r * .1), (cx - r * .55, cy - r * .8), (cx, cy - r * .3), (cx + r * .6, cy - r * .85), (cx + r, cy - r * .1), (cx, cy + r * 1.02)])]
    elif k == 2:
        s = [[(cx - r, cy + r * .2), (cx + r, cy - r * .1)], [(cx + r * .4, cy - r * .6), (cx + r, cy - r * .1), (cx + r * .5, cy + r * .5)]]
    elif k == 3:
        s = [[(cx - r, cy + r * .5), (cx - r, cy - r * .5), (cx - r * .45, cy + r * .1), (cx, cy - r * .7), (cx + r * .45, cy + r * .1), (cx + r, cy - r * .5), (cx + r, cy + r * .5), (cx - r, cy + r * .52)]]
    elif k == 4:
        s = [ring(r, sq=.55), ring(r * .28), [(cx - r * .7, cy - r * .7), (cx - r * .8, cy - r)], [(cx, cy - r * .8), (cx, cy - r * 1.1)], [(cx + r * .7, cy - r * .7), (cx + r * .85, cy - r)]]
    elif k == 5:
        s = [curve([(cx + rng.normal(0, r * .6), cy + rng.normal(0, r * .45)) for _ in range(9)])]
    else:
        s = [ring(r * .95), ring(r * .95, cx + r * .1, cy - r * .06)]
    return lay(size, s, colour, S * rng.uniform(.035, .055), drips=.3)


def word():
    return WORDS[rng.integers(0, len(WORDS))]


def phrase(max_len=99):
    ok = [p for p in PHRASES if len(p) <= max_len]
    return ok[rng.integers(0, len(ok))]


def can():
    return CAN[rng.integers(0, len(CAN))]


def lines_of(p, rows):
    parts, out = p.split(" "), []
    while parts:
        t = parts.pop(0)
        while parts and len(t) + len(parts[0]) < 7 and len(parts) > rows - len(out) - 1:
            t += " " + parts.pop(0)
        out.append(t)
    return out[:rows]


def piece(i, wb, hb):
    """Mostly quick tags on top of older ones; now and then an outline nobody filled; on the big walls, a few real murals."""
    size = (wb * S, hb * S)
    w, h = size
    out = blank(w, h)
    if wb == 1 and hb == 2:                                                    # a word down a column
        over(out, scrawl(size, WORDS[(i * 7) % len(WORDS)], can(), area=(w * .26, h * .05, w * .42, h * .86), wide=S * rng.uniform(.04, .06), down=True))
        return wear(out, rng.choice([0, .12, .25]))
    for _ in range(int(rng.integers(0, 2 + wb * hb // 2))):                    # older ones, nearly gone
        over(out, wear(scrawl(size, word(), can(), area=(rng.uniform(0, w * .4), rng.uniform(0, h * .5), w * rng.uniform(.3, .55), h * .4), wide=S * .034), rng.uniform(.35, .6)))
    k = rng.random()
    if wb * hb == 1:
        if k < .56:
            over(out, scrawl(size, word() if rng.random() < .75 else phrase(6), can()))
        elif k < .72:
            over(out, hollow_word(size, word()[:2], can(), area=(w * .16, h * .2, w * .66, h * .56), fat=.17))
        else:
            over(out, scribble(size, can()))
    elif hb == 1:
        if k < .55:
            over(out, scrawl(size, word() if rng.random() < .5 else phrase(4 + 4 * wb), can()))
        elif k < .8:
            over(out, hollow_word(size, word()[:3 + (wb > 2)], can(), area=(w * .1, h * .14, w * .78, h * .66)))
        else:
            c = can()
            over(out, scrawl(size, word(), c, area=(w * .04, h * .06, w * .5, h * .42)))
            over(out, scrawl(size, word(), can(), area=(w * .4, h * .44, w * .54, h * .4)))
    else:
        if k < .4:
            over(out, mural(size, word()[:3 + (wb > 2)], MURAL[rng.integers(0, len(MURAL))]))
        elif k < .62:
            over(out, hollow_word(size, word()[:3 + (wb > 2)], can(), area=(w * .1, h * .14, w * .76, h * .66), wide=S * .05))
        elif k < .82:
            c, ls = can(), lines_of(phrase(), 3)
            for q, t in enumerate(ls):
                over(out, scrawl(size, t, c, area=(w * .05, h * (.05 + q * .88 / len(ls)), w * .85, h * .74 / len(ls)), wide=S * .055))
        else:
            for q in range(4 + wb):
                over(out, scrawl(size, word(), can(), area=(rng.uniform(0, w * .5), h * (.02 + (q % 4) * .24), w * .46, h * .22)))
            over(out, scribble(size, can()))
    if rng.random() < .3 * wb:                                                 # and somebody small on top
        tw = rng.uniform(.25, .45)
        over(out, scrawl(size, CREWS[rng.integers(0, len(CREWS))], can(), area=(rng.uniform(0, w * (1 - tw)), h * rng.uniform(.5, .74), w * tw, h * .22), wide=S * .03))
    return wear(out, rng.choice([0, 0, .1, .22]))


def main():
    os.makedirs(TEX, exist_ok=True)
    os.makedirs(MOD, exist_ok=True)
    for f in os.listdir(TEX):
        os.remove(TEX + f)
    for f in os.listdir(MOD):
        os.remove(MOD + f)
    pieces, tile = [], 0
    order = list(SIZES)
    rng.shuffle(order)                                    # never change this line or SIZES: mills already built hold these tile numbers
    order += [(1, 2)] * 24                                # words down the columns, after all the others for the same reason
    sheet_cells = []
    for i, (wb, hb) in enumerate(order):
        img = piece(i, wb, hb).resize((wb * T, hb * T), Image.LANCZOS)
        pieces.append((wb, hb, tile))
        for r in range(hb):
            for c in range(wb):
                img.crop((c * T, r * T, c * T + T, r * T + T)).save(TEX + f"gt_{tile:03d}.png", optimize=True)
                tile += 1
        sheet_cells.append(img)
    # models: a paint layer a hair in front of the wall (facing north: the wall is to the south), in one of
    # several offsets so pieces don't sit square on the block grid (dx to the right as you face it, dy up, pixels);
    # each offset sits at a slightly different depth so overlapping pieces don't flicker
    variants = {}
    rot = {"north": 0, "east": 90, "south": 180, "west": 270}
    for t in range(tile):
        for o, (dx, dy) in enumerate(OFFSETS):
            z = 16.9 if o == 8 else 15.9 - o * 0.015      # the last is for a column, whose side is a pixel back
            x0, y0 = -dx, dy                                              # facing north, your right is -x
            m = {"parent": "minecraft:block/block", "textures": {"g": f"backrooms:block/graffiti/gt_{t:03d}", "particle": f"backrooms:block/graffiti/gt_{t:03d}"},
                 "elements": [{"from": [x0, y0, z], "to": [x0 + 16, y0 + 16, z], "faces": {"north": {"texture": "#g", "uv": [0, 0, 16, 16]}}}]}
            json.dump(m, open(MOD + f"gt_{t:03d}_{o}.json", "w"))
            for f, y in rot.items():
                variants[f"facing={f},offset={o},tile={t}"] = dict({"model": f"backrooms:block/graffiti/gt_{t:03d}_{o}"}, **({"y": y} if y else {}))
    json.dump({"variants": variants}, open(R + "blockstates/graffiti_decal.json", "w"))
    json.dump({"model": {"type": "minecraft:model", "model": "backrooms:block/graffiti/gt_000_0"}}, open(R + "items/graffiti_decal.json", "w"))
    lang = json.load(open(R + "lang/en_us.json"))
    lang["block.backrooms.graffiti_decal"] = "Graffiti"
    json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1)
    for t in ("wither_immune.json", "dragon_immune.json"):
        p = "src/main/resources/data/minecraft/tags/block/" + t
        d = json.load(open(p))
        if "backrooms:graffiti_decal" not in d["values"]:
            d["values"].append("backrooms:graffiti_decal")
        json.dump(d, open(p, "w"), indent=1)
    # the Java table of pieces
    rows = ",\n".join("            {%d, %d, %d}" % p for p in pieces)
    offs = ", ".join("{%d, %d}" % o for o in OFFSETS)
    java = f"""package net.lal.backrooms.fisher_mill;

/** Generated by tools/make_graffiti.py: the graffiti pieces, {{width, height, first tile}} (tiles run row by row from the top left). */
public final class GraffitiPieces {{
    public static final int TILES = {tile};
    /** Where a piece sits within its blocks, {{right, up}} in pixels (1/16 block). */
    public static final int[][] OFFSETS = {{{offs}}};
    public static final int[][] PIECES = {{
{rows}
    }};

    private GraffitiPieces() {{}}
}}
"""
    open("src/main/java/net/lal/backrooms/fisher_mill/GraffitiPieces.java", "w").write(java)
    # a sheet of every piece on a concrete wall, for the README
    conc = Image.new("RGB", (T, T), (196, 193, 184))
    cols, cell = 10, T * 4 + 8
    rows_n = (len(sheet_cells) + cols - 1) // cols
    sheet = Image.new("RGB", (cols * cell, rows_n * (T * 2 + 8)), (30, 30, 34))
    for i, img in enumerate(sheet_cells):
        bg = Image.new("RGB", img.size)
        for x in range(0, img.size[0], T):
            for y in range(0, img.size[1], T):
                bg.paste(conc, (x, y))
        bg.paste(img, (0, 0), img)
        sheet.paste(bg, ((i % cols) * cell + 4, (i // cols) * (T * 2 + 8) + 4))
    sheet.save("samples/graffiti_all.jpg", quality=85)
    print(len(pieces), "pieces,", tile, "tiles")


if __name__ == "__main__":
    main()
