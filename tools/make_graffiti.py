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
CREWS = ["FMK", "DSK", "NBC", "TFO", "KGB2", "OTR", "MLR", "SBK"]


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
OFFSETS = [(0, 0), (5, 3), (-6, -2), (3, -5), (-4, 5), (7, -1), (-2, -6), (6, 6)]
SIZES = [(1, 1)] * 38 + [(2, 1)] * 26 + [(3, 1)] * 10 + [(2, 2)] * 12 + [(3, 2)] * 8 + [(4, 2)] * 6


def word():
    return WORDS[rng.integers(0, len(WORDS))]


def phrase(max_len=99):
    ok = [p for p in PHRASES if len(p) <= max_len]
    return ok[rng.integers(0, len(ok))]


def spray():
    return SPRAY[rng.integers(0, len(SPRAY))]


def pal():
    return PALETTES[rng.integers(0, len(PALETTES))]


def piece(i, wb, hb):
    size = (wb * S, hb * S)
    w, h = size
    out = blank(w, h)
    big = wb * hb >= 4
    # the layer underneath: older, faded tags, or a buffed-over patch
    under = rng.random()
    if under < 0.3:
        for _ in range(rng.integers(1, 3 + wb)):
            old = tag(size, word(), spray(), box=(rng.uniform(0, w * 0.5), rng.uniform(0, h * 0.5), w * rng.uniform(0.3, 0.6), h * rng.uniform(0.25, 0.45)))
            over(out, wear(old, 0.5))
    elif under < 0.45:
        over(out, roller(size, (rng.integers(110, 160),) * 3, buff=True))
    # the main thing
    style = rng.integers(0, 10)
    if wb == 1 and hb == 1:
        if style < 3:
            over(out, throwup(size, word()[:rng.integers(2, 5)], pal(), drips=2))
        elif style < 5:
            over(out, tag(size, word(), spray(), weight=rng.choice([None, S / 40]), box=(w * 0.04, h * 0.14, w * 0.92, h * 0.62)))
        elif style < 6:
            over(out, stencil(size, phrase(4) if rng.random() < 0.5 else word(), spray()))
        elif style < 8:
            over(out, doodle(size, spray()))
        elif style < 9:
            over(out, hollow(size, word()[:3], spray()))
        else:
            over(out, splatter(size, spray()))
    elif hb == 1:
        if style < 4:
            over(out, throwup(size, word(), pal()))
        elif style < 5:
            over(out, blocky(size, word(), pal()))
        elif style < 6:
            over(out, hollow(size, word(), spray()))
        elif style < 8:
            over(out, tag(size, phrase(4 + 4 * wb) if rng.random() < 0.6 else word(), spray(), weight=rng.choice([None, S / 40])))
        elif style < 9:
            over(out, stencil(size, phrase(5 * wb), spray()))
        else:
            over(out, roller(size, spray()))
            over(out, tag(size, word(), spray()))
    else:
        if style < 4:
            over(out, cloud(size, (rng.integers(200, 256),) * 3 if rng.random() < 0.6 else spray()))
            over(out, throwup(size, word(), pal(), box=(w * 0.08, h * 0.18, w * 0.84, h * 0.6), drips=6))
        elif style < 6:
            over(out, throwup(size, word(), pal(), box=(w * 0.05, h * 0.1, w * 0.9, h * 0.7), round_=1.3, drips=8))
        elif style < 7:
            over(out, blocky(size, word(), pal(), depth=9))
        elif style < 9:
            # a phrase in big tags, stacked
            p = phrase()
            parts = p.split(" ") if " " in p and hb > 1 else [p]
            c = spray()
            for k, part in enumerate(parts[:hb]):
                over(out, tag(size, part, c, weight=S / 30, box=(w * 0.06, h * (0.08 + k / max(1, len(parts[:hb]))), w * 0.88, h * 0.32)))
        else:
            over(out, hollow(size, word(), spray()))
            over(out, splatter(size, spray(), 4))
    # and on top: a tag across it, a crew name, a few drips or splats
    if rng.random() < (0.55 if big or wb > 1 else 0.25):
        tw = rng.uniform(0.3, 0.6)
        over(out, tag(size, (CREWS[rng.integers(0, len(CREWS))] if rng.random() < 0.4 else word()), spray(),
                      box=(rng.uniform(0, w * (1 - tw)), rng.uniform(h * 0.4, h * 0.7), w * tw, h * 0.22 / hb * 1.4)))
    if rng.random() < 0.2:
        over(out, splatter(size, spray(), 2))
    return wear(out, rng.choice([0, 0, 0.15, 0.3]))


def main():
    os.makedirs(TEX, exist_ok=True)
    os.makedirs(MOD, exist_ok=True)
    for f in os.listdir(TEX):
        os.remove(TEX + f)
    for f in os.listdir(MOD):
        os.remove(MOD + f)
    pieces, tile = [], 0
    order = list(SIZES)
    rng.shuffle(order)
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
            z = 15.9 - o * 0.015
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
    conc = Image.open(R + "textures/block/fisher_mill_concrete.png").convert("RGB").resize((T, T))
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
