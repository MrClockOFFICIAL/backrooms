#!/usr/bin/env python3
"""Fifty blood stains for Momo's den: different sizes (24 one block, 12 two blocks wide, 8 two
blocks tall, 6 two by two), each made as a real mark is: hands put flat on the wall or
pulled down it, a wet sleeve wiped along, thin runs ending in a bead, fine spatter thrown one way;
all of it dried brown years ago and flaking. Like the graffiti, each block of a stain
is a decal tile, drawn at one of eight offsets within its block so stains don't sit square on
the block grid.

Writes textures/block/blood/bt_NNN.png, models/block/blood/bt_NNN_O.json, the blockstate
fisher_mill_blood_stain.json, its item, and src/main/java/net/lal/backrooms/fisher_mill/BloodPieces.java.
Requires NumPy and Pillow.

    python3 tools/make_blood.py
"""
import json
import math
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

R = "src/main/resources/assets/backrooms/"
TEX = R + "textures/block/blood/"
MOD = R + "models/block/blood/"
T = 64                                                  # pixels per block
rng = np.random.default_rng(1313)
OFFSETS = [(0, 0), (5, 3), (-6, -2), (3, -5), (-4, 5), (7, -1), (-2, -6), (6, 6)]
SIZES = [(1, 1)] * 24 + [(2, 1)] * 12 + [(1, 2)] * 8 + [(2, 2)] * 6
SHADES = {"dark": [(84, 30, 22), (62, 20, 16), (44, 13, 11)],
          "dried": [(98, 48, 32), (74, 34, 24), (54, 23, 17)],
          "fresh": [(90, 38, 27), (68, 27, 20), (48, 17, 14)]}                 # none of it is fresh any more


def blob(d, cx, cy, r, col, wobble=0.35):
    pts = []
    k = rng.integers(10, 18)
    base = rng.uniform(0, 6.28)
    for i in range(k):
        a = base + i / k * 2 * math.pi
        rr = r * (1 + rng.uniform(-wobble, wobble))
        pts.append((cx + math.cos(a) * rr, cy + math.sin(a) * rr))
    d.polygon(pts, fill=col)


def splash(d, cx, cy, r, cols):
    blob(d, cx, cy, r, cols[1])
    blob(d, cx + rng.uniform(-r, r) * 0.3, cy + rng.uniform(-r, r) * 0.3, r * 0.6, cols[0])
    for _ in range(int(8 + r * 0.6)):                    # droplets thrown off, streaking outward
        a, dist = rng.uniform(0, 6.28), r * rng.uniform(1.1, 2.4)
        x, y = cx + math.cos(a) * dist, cy + math.sin(a) * dist
        s = max(1.0, r * rng.uniform(0.04, 0.12))
        d.line([(cx + math.cos(a) * r * 0.9, cy + math.sin(a) * r * 0.9), (x, y)], fill=cols[1], width=max(1, int(s * 0.6)))
        d.ellipse([x - s, y - s, x + s, y + s], fill=cols[1])
    drips(d, cx - r * 0.6, cx + r * 0.6, cy + r * 0.6, r * 2.5, cols, n=rng.integers(1, 4))


def drips(d, x0, x1, y0, maxlen, cols, n=4, width=None):
    for _ in range(int(n)):
        x = rng.uniform(x0, x1)
        ln = rng.uniform(maxlen * 0.25, maxlen)
        w = width or rng.integers(2, 4)
        pts = [(x + math.sin(t * 0.3) * 0.6, y0 + t) for t in np.linspace(0, ln, 12)]
        d.line(pts, fill=cols[2], width=int(w))
        e = w * 0.9
        d.ellipse([pts[-1][0] - e, pts[-1][1] - e * 0.6, pts[-1][0] + e, pts[-1][1] + e * 1.4], fill=cols[2])


def smear(d, x0, x1, y, h, cols):
    for k in range(int(rng.integers(4, 9))):
        yy = y + rng.uniform(-h / 2, h / 2)
        pts, x = [], x0 + rng.uniform(0, (x1 - x0) * 0.15)
        end = x1 - rng.uniform(0, (x1 - x0) * 0.2)
        while x < end:
            pts.append((x, yy + math.sin(x * 0.05 + k) * h * 0.15))
            x += 4
        if len(pts) > 1:
            d.line(pts, fill=cols[k % 3], width=int(rng.integers(2, max(3, int(h / 3)))))
    drips(d, x0, x1, y + h / 2, h * 2, cols, n=rng.integers(0, 5))


def hand(d, cx, cy, s, cols, drag):
    palm = cols[1]
    d.ellipse([cx - s * 0.5, cy - s * 0.35, cx + s * 0.5, cy + s * 0.5], fill=palm)
    for k, (dx, ln, ang) in enumerate(((-0.5, 0.55, -0.5), (-0.25, 0.8, -0.12), (0.02, 0.88, 0), (0.28, 0.8, 0.12), (0.55, 0.6, 0.45))):
        x, y = cx + dx * s, cy - s * 0.25
        d.line([(x, y), (x + math.sin(ang) * ln * s, y - math.cos(ang) * ln * s)], fill=palm, width=max(2, int(s * 0.17)))
    if drag:                                             # dragged down the wall
        for x in np.linspace(cx - s * 0.45, cx + s * 0.45, 6):
            d.line([(x, cy + s * 0.3), (x + rng.uniform(-2, 2), cy + s * 0.3 + drag * rng.uniform(0.6, 1))], fill=cols[2], width=max(1, int(s * 0.08)))


def fingers(d, cx, cy, s, cols):
    for k in range(int(rng.integers(3, 5))):
        x = cx + (k - 1.5) * s * 0.18
        pts = [(x + math.sin(t * 0.08 + k) * s * 0.06, cy + t) for t in np.linspace(0, s, 14)]
        d.line(pts, fill=cols[k % 2 + 1], width=max(2, int(s * 0.07)))


def castoff(d, x0, y0, x1, y1, bend, cols):
    n = int(rng.integers(8, 18))
    for i in range(n):
        t = i / (n - 1)
        x = x0 + (x1 - x0) * t
        y = y0 + (y1 - y0) * t - math.sin(t * math.pi) * bend
        s = 1 + 4 * (1 - t) * rng.uniform(0.6, 1)
        d.ellipse([x - s, y - s * 0.7, x + s * 1.6, y + s * 0.7], fill=cols[1])


def spatter(d, cx, cy, r, cols):
    for _ in range(int(r * 2.2)):
        a, dist = rng.uniform(0, 6.28), r * rng.uniform(0, 1) ** 0.6
        s = rng.uniform(0.6, 2.4)
        x, y = cx + math.cos(a) * dist, cy + math.sin(a) * dist
        d.ellipse([x - s, y - s, x + s, y + s], fill=cols[int(rng.integers(0, 3))])


def wipe(d, cx, cy, r, cols):
    a0 = rng.uniform(0, 6.28)
    for k in range(6):
        rr = max(3.0, r - k * 2.2)
        box = [cx - rr, cy - rr, cx + rr, cy + rr]
        d.arc(box, math.degrees(a0), math.degrees(a0) + rng.uniform(80, 160), fill=cols[k % 3], width=5)


# ---- drawn as marks a hand, a sleeve or a drip leaves, not as splashes: each is a map of how much is there
def noise(h, w, c, g=None):
    return np.asarray(Image.fromarray(((g or rng).random((max(2, h // c), max(2, w // c))) * 255).astype("uint8")).resize((w, h), Image.BICUBIC), float) / 255


def blurred(im, r): return np.asarray(im.filter(ImageFilter.GaussianBlur(r)), float) / 255


def hand(h, w, cx, cy, size, turn, pull=0.0):
    """A hand put flat on the wall: the heel, the pads and the joints of the fingers touch, the hollows don't. Pulled down, it leaves four or five streaks."""
    im = Image.new("L", (w, h), 0)
    d = ImageDraw.Draw(im)
    c, s = math.cos(turn), math.sin(turn)
    at = lambda x, y: (cx + (x * c - y * s) * size, cy + (x * s + y * c) * size)
    def pad(x, y, rx, ry, v=230):
        d.polygon([at(x + rx * math.cos(a), y + ry * math.sin(a)) for a in np.linspace(0, math.tau, 14)[:-1]], fill=v)
    pad(-.17, .3, .16, .2); pad(.17, .3, .15, .22); pad(0, .03, .33, .11); pad(.02, .24, .2, .12, 130)
    for x, a, ln in ((-.28, -.24, .42), (-.1, -.08, .56), (.09, .05, .6), (.27, .19, .5)):
        for k in range(3):
            q = .12 + ln * (k + .5) / 3; pad(x + math.sin(a) * q, -.08 - math.cos(a) * q, .062 - .006 * k, ln / 6.6, 235 - 15 * k)
    for k in range(2): pad(.38 + .13 * k, .06 - .11 * k, .075, .1)
    m = blurred(im, size * .028)
    if pull:
        lo = np.asarray(im, float) / 255
        run = m.copy()
        for q in range(1, int(pull)): run = np.maximum(run, np.roll(lo, q, 0) * (1 - q / pull) ** .7 * .85)
        m = np.maximum(m, run * (.35 + .9 * np.repeat(noise(1, w, 2)[:1], h, 0)))
    return m


def smear(h, w, x0, y0, x1, y1, wide):
    """Something wet wiped along the wall: dense where it began, thinning into threads."""
    yy, xx = np.mgrid[0:h, 0:w].astype(float)
    dx, dy = x1 - x0, y1 - y0
    L = math.hypot(dx, dy)
    t = ((xx - x0) * dx + (yy - y0) * dy) / L / L
    side = ((xx - x0) * -dy + (yy - y0) * dx) / L + 3 * np.sin(t * 5)
    thread = np.interp(side.ravel(), np.linspace(-wide, wide, 90), rng.random(90)).reshape(h, w)
    edge = np.clip(1.25 - np.abs(side) / wide, 0, 1)
    return np.clip(edge * (1.25 - t * 1.05) * (.35 + 1.1 * thread) - .12, 0, 1) * (t > -.06 * thread - .02) * (t < 1)


def runs(h, w, x0, x1, y0, longest, n):
    """Drips: thin, not quite straight, stopping at a bead."""
    im = Image.new("L", (w, h), 0)
    d = ImageDraw.Draw(im)
    for _ in range(int(n)):
        x, y, ln = rng.uniform(x0, x1), y0 + rng.uniform(-3, 3), longest * rng.uniform(.25, 1)
        wd = rng.uniform(1.1, 2.3)
        for k in range(int(ln)):
            x += rng.normal(0, .12)
            d.ellipse([x - wd / 2, y + k, x + wd / 2, y + k + 1.4], fill=int(215 - 90 * k / ln))
        d.ellipse([x - wd * .75, y + ln - 1, x + wd * .75, y + ln + 2.4], fill=235)
    return blurred(im, .5)


def spatter(h, w, cx, cy, spread, n, way):
    """Fine drops, thrown one way: ovals along the way they flew."""
    im = Image.new("L", (w * 2, h * 2), 0)
    d = ImageDraw.Draw(im)
    for _ in range(int(n)):
        q = rng.exponential(spread); a = way + rng.normal(0, .5); x, y = cx + math.cos(a) * q, cy + math.sin(a) * q; r_ = min(3.0, .4 + rng.exponential(.5)); st = 1 + rng.random() * 1.6
        d.polygon([((x + r_ * st * math.cos(b) * math.cos(a) - r_ * math.sin(b) * math.sin(a)) * 2, (y + r_ * st * math.cos(b) * math.sin(a) + r_ * math.sin(b) * math.cos(a)) * 2) for b in np.linspace(0, math.tau, 9)[:-1]], fill=int(rng.uniform(140, 240)))
    return np.asarray(im.resize((w, h), Image.LANCZOS), float) / 255


def piece(i, wb, hb):
    w, h = wb * T, hb * T
    a = np.zeros((h, w))
    k = rng.integers(0, 10)
    size = T * .46
    if wb == 1 and hb == 1:
        if k < 4: a = hand(h, w, w * .5, h * .5, size * rng.uniform(.85, 1.05), rng.uniform(-.6, .6))
        elif k < 6: a = smear(h, w, w * .1, h * rng.uniform(.3, .6), w * .95, h * rng.uniform(.4, .8), T * .16)
        elif k < 8: a = runs(h, w, w * .2, w * .8, h * .12, h * .74, rng.integers(2, 5))
        else: a = spatter(h, w, w * .25, h * .6, T * .2, 60, rng.uniform(-.7, .2))
    elif hb == 1:
        if k < 4: a = smear(h, w, w * .06, h * .4, w * .96, h * rng.uniform(.35, .75), T * .24)
        elif k < 7: a = np.maximum(hand(h, w, w * .24, h * .5, size, -.35), hand(h, w, w * .72, h * .55, size * .97, .3))
        else: a = np.maximum(spatter(h, w, w * .1, h * .7, T * .5, 130, -.3), runs(h, w, w * .1, w * .5, h * .5, h * .4, 3))
    elif wb == 1:
        if k < 6: a = hand(h, w, w * .5, h * .27, size, rng.uniform(-.2, .2), pull=h * rng.uniform(.4, .62))
        else: a = np.maximum(runs(h, w, w * .15, w * .85, h * .14, h * .75, 7), smear(h, w, w * .08, h * .1, w * .92, h * .16, T * .12))
    else:
        if k < 4: a = np.maximum(hand(h, w, w * .3, h * .27, size, -.2, pull=h * .55), hand(h, w, w * .72, h * .33, size, .22, pull=h * .4))
        elif k < 7: a = np.maximum(smear(h, w, w * .1, h * .22, w * .93, h * .8, T * .4), runs(h, w, w * .15, w * .6, h * .4, h * .5, 6))
        else: a = np.maximum(np.maximum(smear(h, w, w * .12, h * .3, w * .9, h * .42, T * .3), runs(h, w, w * .15, w * .7, h * .42, h * .5, 7)), spatter(h, w, w * .6, h * .35, T * .4, 120, -.4))
    a = np.clip(a * (.55 + .7 * noise(h, w, 4)) * (.7 + .5 * noise(h, w, 14)), 0, 1)
    c = np.array(SHADES[["dark", "dried", "fresh"][int(rng.integers(0, 3))]], float)
    q = np.clip(a * 1.5, 0, 1)[..., None]
    col = c[0] * (1 - q) + c[2] * q
    return Image.fromarray(np.dstack([col, np.where(a > .07, 40 + a * 215, 0)]).clip(0, 255).astype("uint8"))



def draw(i, wb, hb):
    w, h = wb * T, hb * T
    im = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    cols = [c + (int(rng.integers(205, 240)),) for c in SHADES[rng.choice(list(SHADES), p=[0.35, 0.4, 0.25])]]
    m = 6                                                 # keep clear of the edges (the offsets move it about)
    size = rng.uniform(0.25, 1.0) if (wb, hb) == (1, 1) else rng.uniform(0.6, 1.0)
    cx, cy = w / 2 + rng.uniform(-w, w) * 0.1, h / 2 + rng.uniform(-h, h) * 0.1
    s = min(w, h) * size
    kinds = ["splash", "smear", "hand", "drips", "fingers", "castoff", "spatter", "wipe"]
    if hb == 2 and wb == 1: kinds = ["hand_drag", "drips", "fingers", "splash", "smear"]
    if wb == 2 and hb == 1: kinds = ["smear", "castoff", "hand", "splash", "wipe", "spatter"]
    main = kinds[i % len(kinds)]
    extra = rng.choice(["spatter", "drips", "none", "none", "splash"])
    for k in [main, extra]:
        if k == "splash": splash(d, cx, cy * 0.85, s * 0.28, cols)
        elif k == "smear": smear(d, m + w * 0.05, w - m - w * 0.05, cy, max(8, s * 0.35), cols)
        elif k == "hand": hand(d, cx, cy, s * 0.42, cols, s * rng.uniform(0, 0.5))
        elif k == "hand_drag": hand(d, cx, h * 0.25, w * 0.45, cols, h * rng.uniform(0.4, 0.6))
        elif k == "drips": drips(d, m + w * 0.1, w - m - w * 0.1, m, (h - 2 * m) * rng.uniform(0.5, 0.95), cols, n=rng.integers(3, 3 + 4 * wb), width=None)
        elif k == "fingers": fingers(d, cx, m + h * 0.05, (h - 2 * m) * 0.85, cols)
        elif k == "castoff": castoff(d, m + w * 0.05, cy + s * 0.2, w - m - w * 0.05, cy - s * 0.1, s * 0.3, cols)
        elif k == "spatter": spatter(d, cx, cy, s * 0.45, cols)
    
    a = np.asarray(im.filter(ImageFilter.GaussianBlur(0.5)), float)
    # dried edges: darker where it thins out; a little grain
    alpha = a[..., 3] / 255
    edge = (alpha > 0.05) & (alpha < 0.7)
    a[..., :3][edge] *= 0.7
    a[..., :3] *= (1 + rng.normal(0, 0.06, a.shape[:2]))[..., None]
    a[..., 3] = np.where(alpha > 0.35, np.clip(a[..., 3] * 1.1, 0, 245), 0)         # cutout: hard edge
    a[:m // 2, :, 3] = a[-(m // 2):, :, 3] = 0
    a[:, :m // 2, 3] = a[:, -(m // 2):, 3] = 0
    return Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGBA")


DRY = np.random.default_rng(77)


def dry(img):
    """What years do to it: thin where it was thin, darker at the rims, and flaking off in patches."""
    a = np.asarray(img, float).copy()
    h, w = a.shape[:2]
    def soft(c): return np.asarray(Image.fromarray((DRY.random((max(2, h // c), max(2, w // c))) * 255).astype("uint8")).resize((w, h), Image.BICUBIC), float) / 255
    al = a[..., 3] / 255
    inner = np.asarray(Image.fromarray((al * 255).astype("uint8")).filter(ImageFilter.GaussianBlur(2.2)), float) / 255
    rim = np.clip((al > .4) * (1 - inner) * 1.8, 0, 1)
    a[..., :3] *= (.85 + .35 * soft(9) - .25 * rim)[..., None]
    a[..., 3] = 255 * np.clip(al * (.45 + .75 * soft(5)), 0, .95) * (soft(3) * .6 + soft(8) * .4 > .24)
    return Image.fromarray(a.clip(0, 255).astype("uint8"))


def main():
    os.makedirs(TEX, exist_ok=True)
    os.makedirs(MOD, exist_ok=True)
    for dd in (TEX, MOD):
        for f in os.listdir(dd):
            os.remove(dd + f)
    order = list(SIZES)
    rng.shuffle(order)
    pieces, tile, sheet = [], 0, []
    for i, (wb, hb) in enumerate(order):
        img = dry(piece(i, wb, hb))
        pieces.append((wb, hb, tile))
        for r_ in range(hb):
            for c in range(wb):
                img.crop((c * T, r_ * T, c * T + T, r_ * T + T)).save(TEX + f"bt_{tile:03d}.png", optimize=True)
                tile += 1
        sheet.append(img)
    variants = {}
    rot = {"north": 0, "east": 90, "south": 180, "west": 270}
    for t in range(tile):
        for o, (dx, dy) in enumerate(OFFSETS):
            z = 15.92 - o * 0.012
            m = {"parent": "minecraft:block/block", "textures": {"b": f"backrooms:block/blood/bt_{t:03d}", "particle": f"backrooms:block/blood/bt_{t:03d}"},
                 "elements": [{"from": [-dx, dy, z], "to": [-dx + 16, dy + 16, z], "faces": {"north": {"texture": "#b", "uv": [0, 0, 16, 16]}}}]}
            json.dump(m, open(MOD + f"bt_{t:03d}_{o}.json", "w"))
            for f, y in rot.items():
                variants[f"facing={f},offset={o},tile={t}"] = dict({"model": f"backrooms:block/blood/bt_{t:03d}_{o}"}, **({"y": y} if y else {}))
    json.dump({"variants": variants}, open(R + "blockstates/fisher_mill_blood_stain.json", "w"))
    json.dump({"model": {"type": "minecraft:model", "model": "backrooms:block/blood/bt_000_0"}}, open(R + "items/fisher_mill_blood_stain.json", "w"))
    # a contact sheet of all fifty, on a wall-grey background
    cw = 2 * T + 16
    cols_n = 10
    rows_n = math.ceil(len(sheet) / cols_n)
    cs = Image.new("RGBA", (cols_n * cw, rows_n * cw), (150, 150, 146, 255))
    for i, img in enumerate(sheet):
        x, y = (i % cols_n) * cw + 8, (i // cols_n) * cw + 8
        ImageDraw.Draw(cs).rectangle([x - 1, y - 1, x + img.width, y + img.height], outline=(120, 120, 118, 255))
        cs.alpha_composite(img, (x, y))
    cs.convert("RGB").save("samples/blood_all.png")
    rows = ",\n".join("            {%d, %d, %d}" % p for p in pieces)
    offs = ", ".join("{%d, %d}" % o for o in OFFSETS)
    java = f"""package net.lal.backrooms.fisher_mill;

/** Generated by tools/make_blood.py: the blood stains, {{width, height, first tile}} (tiles run row by row from the top left). */
public final class BloodPieces {{
    public static final int TILES = {tile};
    /** Where a stain sits within its blocks, {{right, up}} in pixels (1/16 block). */
    public static final int[][] OFFSETS = {{{offs}}};
    public static final int[][] PIECES = {{
{rows}
    }};

    /** Which stain a tile belongs to. */
    public static int pieceOf(int tile) {{
        for (int i = PIECES.length - 1; i >= 0; i--) if (tile >= PIECES[i][2]) return i;
        return 0;
    }}

    private BloodPieces() {{}}
}}
"""
    open("src/main/java/net/lal/backrooms/fisher_mill/BloodPieces.java", "w").write(java)
    print(f"{len(pieces)} stains, {tile} tiles")


if __name__ == "__main__":
    main()
