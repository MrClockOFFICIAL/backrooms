#!/usr/bin/env python3
"""RDD build blueprints, one per tier: the ring from the front (which block goes where), the floor plan from above (regulator,
generator, wiring, towers, control, computer, cradle), and the parts list. Drawn from the same rules the game checks
(RddMultiblock: ring = 3.3 <= distance from the middle < 4.7, coils at the four diagonals, core at the crown).

    python3 tools/make_rdd_blueprints.py      (writes docs/rdd/*.png and the in-game guide's pictures)
"""
import math
import os
from PIL import Image, ImageDraw, ImageFont

OUT = "docs/rdd/"
GUI = "src/main/resources/assets/backrooms/textures/gui/guide/"
os.makedirs(OUT, exist_ok=True)
os.makedirs(GUI, exist_ok=True)

INNER, OUTER = 3.3, 4.7
COILS = {(1, 1), (7, 1), (1, 7), (7, 7)}
CORE = (4, 8)


def ring(i, j):
    d = math.hypot(i - 4, j - 4)
    return INNER <= d < OUTER


def opening(i, j):
    return math.hypot(i - 4, j - 4) < INNER


NAMES = {
    1: dict(casing="Scrap Frame Casing", coil="Basic Displacement Coil", core="Unstable Reality Core", reg="Basic Power Regulator",
            gen="Basic Generator", ctl="Basic Control Assembly", comp="Basic Computer Tower", fuel="coal or charcoal"),
    2: dict(casing="Reinforced Frame Casing", coil="Reinforced Displacement Coil", core="Stabilized Reality Core", reg="Intermediate Power Regulator",
            gen="Industrial Generator", ctl="Intermediate Control Assembly", comp="Industrial Computer Tower", fuel="coal, coal blocks or lava"),
    3: dict(casing="Precision Frame Casing", coil="Advanced Displacement Coil", core="Perfectly Stabilized Reality Core", reg="Quantum Power Regulator",
            gen="High-Capacity Generator", ctl="Precision Control Assembly", comp="Advanced Computer Tower", fuel="coal blocks, lava or Almond Water"),
}
TIER_COL = {1: ((150, 98, 60), (196, 120, 60)), 2: ((92, 108, 128), (120, 170, 210)), 3: ((52, 56, 66), (90, 220, 230))}
C = dict(core=(250, 200, 60), open=(255, 236, 140), reg=(200, 70, 60), gen=(90, 90, 96), ctl=(220, 140, 40), comp=(232, 222, 196),
         kb=(200, 190, 160), wire=(30, 30, 30), tower=(196, 112, 62), cradle=(110, 112, 116), floor=(235, 232, 224), grid=(205, 200, 190))

casing_n = sum(1 for i in range(9) for j in range(9) if ring(i, j)) - len(COILS) - 1
open_n = sum(1 for i in range(9) for j in range(9) if opening(i, j))

try:
    F = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 15)
    FB = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 22)
    FS = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 12)
except OSError:
    F = FB = FS = ImageFont.load_default()


def cell(d, x, y, s, col, label=None, font=None):
    d.rectangle((x, y, x + s - 1, y + s - 1), fill=col, outline=(40, 40, 40))
    if label:
        tw = d.textlength(label, font=font or FS)
        d.text((x + (s - tw) / 2, y + s / 2 - 7), label, fill=(0, 0, 0) if sum(col) > 300 else (255, 255, 255), font=font or FS)


def front(t, s=34):
    """The ring from the front, with a tower each side (the opening's middle bottom is where you walk through)."""
    cas, coil = TIER_COL[t]
    w, h = (9 + 6) * s + 40, 9 * s + 70
    im = Image.new("RGB", (w, h), C["floor"])
    d = ImageDraw.Draw(im)
    d.text((20, 8), "FRONT VIEW (standing at the front; the ring is upright, 9 x 9)", fill=(0, 0, 0), font=F)
    ox, oy = 20 + 3 * s, 34
    for j in range(9):
        for i in range(9):
            x, y = ox + (8 - i) * s, oy + (8 - j) * s                          # as seen standing at the front
            if (i, j) == CORE: cell(d, x, y, s, C["core"], "Cr")
            elif (i, j) in COILS: cell(d, x, y, s, coil, "Co")
            elif ring(i, j): cell(d, x, y, s, cas, "Ca")
            elif opening(i, j): d.rectangle((x, y, x + s - 1, y + s - 1), fill=C["open"])
            else: d.rectangle((x, y, x + s - 1, y + s - 1), outline=C["grid"])
    for tx in (ox + 10 * s, ox - 3 * s):                                      # towers: 2 out on one side, 3 out on the other
        for k in range(4):
            cell(d, tx, oy + (8 - k) * s, s, C["tower"], "T" if k == 0 else None)
    d.line((ox - 3 * s, oy + 9 * s, ox + 13 * s, oy + 9 * s), fill=(60, 60, 60), width=3)
    d.text((ox + 2 * s, oy + 9 * s + 6), "floor (the bottom row can be sunk into it)", fill=(60, 60, 60), font=FS)
    return im


def plan(t, s=30):
    """From above: x along the ring, z toward the front (the regulator's side)."""
    cas, coil = TIER_COL[t]
    xs, zs = range(-3, 14), range(-4, 3)
    w, h = len(xs) * s + 40, len(zs) * s + 60
    im = Image.new("RGB", (w, h), C["floor"])
    d = ImageDraw.Draw(im)
    d.text((20, 8), "FLOOR PLAN (from above, north up; the ring is the row marked Ca)", fill=(0, 0, 0), font=F)
    ox, oy = 20, 34
    wires = {(2, -2), (12, -2), (12, -1), (12, 0), (1, -1), (0, -1), (-1, -1), (-1, 0)} | {(x, -3) for x in range(2, 13)}
    things = {(2, -1): ("Rg", C["reg"]), (4, -2): ("Gn", C["gen"]), (-2, 0): ("T", C["tower"]), (11, 0): ("T", C["tower"]),
              (-2, -1): ("Ct", C["ctl"]), (-2, -3): ("PC", C["comp"]), (-1, -3): ("Kb", C["kb"])}
    cradle = {(x, z) for x in (1, 2, 6, 7) for z in (-1, 1)}
    for zi, z in enumerate(zs):                                                # north (the front) at the top, as a map in the game
        for xi, x in enumerate(xs):
            X, Y = ox + xi * s, oy + zi * s
            if (x, z) in things: cell(d, X, Y, s, things[(x, z)][1], things[(x, z)][0])
            elif z == 0 and 0 <= x <= 8: cell(d, X, Y, s, cas, "Ca")
            elif (x, z) in wires: cell(d, X, Y, s, C["wire"], "w")
            elif (x, z) in cradle: cell(d, X, Y, s, C["cradle"], "Rf")
            else: d.rectangle((X, Y, X + s - 1, Y + s - 1), outline=C["grid"])
    d.text((ox, oy + len(zs) * s + 4), "front at the top  |  all at the ring's bottom-row height; Rf one block higher", fill=(60, 60, 60), font=FS)
    return im


def sheet(t):
    n = NAMES[t]
    fr, pl = front(t), plan(t)
    w = max(fr.width, pl.width) + 380
    h = fr.height + pl.height + 70
    im = Image.new("RGB", (w, h), (246, 243, 236))
    d = ImageDraw.Draw(im)
    d.text((20, 14), f"Reality Displacement Device: Tier {t} blueprint", fill=(90, 30, 20), font=FB)
    im.paste(fr, (10, 52))
    im.paste(pl, (10, 60 + fr.height))
    x = max(fr.width, pl.width) + 30
    y = 60
    d.text((x, y), "PARTS", fill=(0, 0, 0), font=FB); y += 34
    parts = [("Ca", f"{casing_n} x {n['casing']}"), ("Co", f"4 x {n['coil']}"), ("Cr", f"1 x {n['core']}"), ("Rg", f"1 x {n['reg']}"),
             ("Gn", f"1 x {n['gen']}"), ("Ct", f"1 x {n['ctl']}"), ("PC", f"1 x {n['comp']}"), ("", "1 x Research Monitor (on the PC)"),
             ("Kb", "1 x Research Keyboard"), ("T", "2 x Electromagnetic Tower"), ("w", "19 x floor wire (any kind)"),
             ("Rf", "8 x Ring Frame (optional; 1 up)")]
    for code, txt in parts:
        d.text((x, y), f"{code:>3}", fill=(90, 30, 20), font=F)
        d.text((x + 40, y), txt, fill=(0, 0, 0), font=FS if len(txt) > 34 else F)
        y += 24
    y += 10
    d.text((x, y), "RULES", fill=(0, 0, 0), font=FB); y += 34
    rules = ["Ring: 9 x 9, upright, opening clear", "Coils: the 4 diagonals; core: top middle", "Regulator: touching the ring",
             "Control + computer: within 4 blocks", "Towers: one each side, within 3", "Wire: regulator to both towers", "  and to the generator",
             f"Fuel: {n['fuel']}", "All parts the same tier (or one apart)"]
    for r_ in rules:
        d.text((x, y), r_, fill=(0, 0, 0), font=FS)
        y += 20
    return im


for t in (1, 2, 3):
    im = sheet(t)
    im.save(OUT + f"rdd_tier{t}_blueprint.png")
    # the in-game guide's copies: small enough for a book page
    g = im.copy()
    g.thumbnail((512, 384))
    page = Image.new("RGB", (512, 384), (246, 243, 236))
    page.paste(g, ((512 - g.width) // 2, (384 - g.height) // 2))
    page.save(GUI + f"rdd_tier{t}.png")
print("casing", casing_n, "opening", open_n)
