#!/usr/bin/env python3
"""Fifty blood stains for Momo's den: different sizes (24 one block, 12 two blocks wide, 8 two
blocks tall, 6 two by two), each made of a few of: splashes with droplets thrown off them,
smears, handprints dragged down the wall, finger trails, drips, arcs of flung droplets, wiped
streaks and spatter, in fresh red, dark or dried brown. Like the graffiti, each block of a stain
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
SHADES = {"fresh": [(150, 12, 12), (120, 8, 8), (95, 6, 6)],
          "dark": [(92, 6, 8), (70, 4, 6), (52, 3, 4)],
          "dried": [(96, 30, 18), (78, 22, 14), (60, 18, 12)]}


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


def piece(i, wb, hb):
    for attempt in range(20):                            # redraw any that come out too faint to see
        img = draw(i, wb, hb)
        if (np.asarray(img)[..., 3] > 0).sum() >= 120 * wb * hb:
            return img
    return img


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
        img = piece(i, wb, hb)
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
