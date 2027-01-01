#!/usr/bin/env python3
"""RDD build blueprints, one per tier: the ring from the front (which piece goes where), a floor plan from above, and the parts list.
Drawn from the same rules the game checks (GateRingShape: ring = 3.3 <= distance from the middle < 4.7, magnets at the four diagonals,
core at the crown) and the same layout GateBuild puts up.

    python3 tools/make_gate_blueprints.py      (writes docs/rdd/*.png and the in-game guide's pictures)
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


NAMES = {1: ("Scrap", "Scrap Ring Slab", "Copper-Wound Magnet", "Scrap Displacement Core", "Drum Generator", "Hand-Built Coolant Pump", "Scrap Warning Light", "RDD Terminal", "Hose and Cable", "Pipe Scaffolding", "Scrap Bolted Foot", "Plank Ramp", "Scrap Coil Tower"),
         2: ("Steel", "Steel Ring Slab", "Laboratory Magnet", "Laboratory Displacement Core", "Diesel Generator", "Laboratory Coolant Pump", "Steel Warning Light", "RDD Workstation", "Armoured Conduit", "Steel Scaffolding", "Steel Bolted Foot", "Steel Ramp", "Laboratory Coil Tower"),
         3: ("Precision", "Precision Ring Slab", "Precision Magnet", "Precision Displacement Core", "Precision Generator", "Precision Coolant Pump", "Signal Column", "RDD Control Panel", "Precision Conduit", "Precision Scaffolding", "Precision Bolted Foot", "Precision Ramp", "Precision Coil Tower")}
TIER_COL = {1: ((150, 98, 60), (206, 128, 60)), 2: ((112, 122, 136), (214, 150, 70)), 3: ((62, 66, 76), (150, 160, 176))}
C = dict(core=(250, 200, 60), open=(14, 12, 16), gen=(150, 80, 60), pump=(70, 130, 170), lamp=(250, 210, 90), comp=(226, 218, 196), wire=(44, 44, 48), floor=(235, 232, 224), grid=(205, 200, 190), frame=(168, 172, 178), foot=(120, 96, 70), ramp=(190, 160, 110), tower=(200, 110, 60))
slab_n = sum(1 for i in range(9) for j in range(9) if ring(i, j)) - len(COILS) - 1
open_n = sum(1 for i in range(9) for j in range(9) if opening(i, j))


def fonts(k):
    try: return [ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans" + b + ".ttf", n) for b, n in (("", 15 * k), ("-Bold", 22 * k), ("", 12 * k))]
    except OSError: return [ImageFont.load_default()] * 3


F, FB, FS = fonts(1)


def cell(d, x, y, s, col, label=None):
    d.rectangle((x, y, x + s - 1, y + s - 1), fill=col, outline=(30, 30, 30))
    if label: d.text((x + (s - d.textlength(label, font=F)) / 2, y + s / 2 - 9), label, fill=(0, 0, 0) if sum(col) > 330 else (255, 255, 255), font=F)


def sheet(t):
    n = NAMES[t]; slab, mag = TIER_COL[t]; s = 27
    im = Image.new("RGB", (1030, 760), (246, 243, 236)); d = ImageDraw.Draw(im)
    d.text((20, 14), f"Reality Displacement Device, {n[0].lower()} parts", fill=(90, 30, 20), font=FB)
    ox, oy = 24 + 5 * s, 78                                                        # column 0 of the ring; the towers and the scaffolding stand either side of it
    d.text((24, 54), "FROM THE FRONT", fill=(0, 0, 0), font=F)
    for j in range(9):
        for i in range(-5, 14):
            x, y = ox + i * s, oy + (8 - j) * s
            if i in (-2, 10) and j < 8: cell(d, x, y, s, C["frame"], "F")
            elif i in (-5, 13) and j < 4: cell(d, x, y, s, C["tower"], "T")
            elif not 0 <= i < 9: d.rectangle((x, y, x + s - 1, y + s - 1), outline=C["grid"])
            elif (i, j) == CORE: cell(d, x, y, s, C["core"], "C")
            elif (i, j) in COILS: cell(d, x, y, s, mag, "M")
            elif ring(i, j): cell(d, x, y, s, slab, "S")
            elif opening(i, j): d.rectangle((x, y, x + s - 1, y + s - 1), fill=C["open"])
            else: d.rectangle((x, y, x + s - 1, y + s - 1), outline=C["grid"])
    d.line((14, oy + 9 * s, 24 + 19 * s + 10, oy + 9 * s), fill=(60, 60, 60), width=3)
    d.text((24, oy + 9 * s + 6), "Black: leave it empty, you walk through it. One empty block between F and the ring.", fill=(60, 60, 60), font=FS)
    py = oy + 9 * s + 66
    d.text((24, py - 26), "FROM ABOVE: F AND B GO JUST HERE, THE REST IS ONE WAY TO DO IT", fill=(0, 0, 0), font=F)
    wire = {(6, k) for k in (2, 3, 4)} | {(2, k) for k in (2, 3, 4)} | {(i, 4) for i in range(7, 14)} | {(8 - i, 4) for i in range(7, 14)} | {(13, k) for k in (1, 2, 3)} | {(-5, k) for k in (1, 2, 3)}
    foot = {(i, z) for i in (-2, 2, 6, 10) for z in (-1, 1)}; ramp = {(i, z) for i in (3, 4, 5) for z in (-2, -1, 1, 2)}
    big = {(7, 3): ("G", C["gen"]), (10, 3): ("W", C["pump"])}; one = {(12, 3): ("L", C["lamp"]), (9, 5): ("PC", C["comp"])}
    for z in range(-2, 7):
        for i in range(-5, 14):
            X, Y = ox + i * s, py + (z + 2) * s
            if z == 0 and 0 <= i < 9: cell(d, X, Y, s, slab, "S")
            elif z == 0 and i in (-2, 10): cell(d, X, Y, s, C["frame"], "F")
            elif z == 0 and i in (-5, 13): cell(d, X, Y, s, C["tower"], "T")
            elif (i, z) in foot: cell(d, X, Y, s, C["foot"], "B")
            elif (i, z) in ramp: cell(d, X, Y, s, C["ramp"], "R")
            elif (i, z) in wire: cell(d, X, Y, s, C["wire"], "")
            elif (i, z) in one: cell(d, X, Y, s, one[(i, z)][1], one[(i, z)][0])
            else: d.rectangle((X, Y, X + s - 1, Y + s - 1), outline=C["grid"])
    for (i, z), (k, col) in big.items():
        X, Y = ox + i * s, py + (z + 2) * s; d.rectangle((X, Y, X + 2 * s - 1, Y + s - 1), fill=col, outline=(30, 30, 30)); d.text((X + s - d.textlength(k, font=F) / 2, Y + s / 2 - 9), k, fill=(255, 255, 255), font=F)
    x, y = 566, 54
    d.text((x, y), "PARTS", fill=(0, 0, 0), font=FB); y += 34
    for k, txt, col in (("S", f"{slab_n} x {n[1]}", slab), ("M", f"4 x {n[2]}", mag), ("C", f"1 x {n[3]}", C["core"]), ("F", f"16 x {n[9]}", C["frame"]), ("B", f"8 x {n[10]}", C["foot"]), ("G", f"1 x {n[4]} (two blocks wide)", C["gen"]),
                        ("W", f"1 x {n[5]} (two blocks wide)", C["pump"]), ("L", f"1 x {n[6]}", C["lamp"]), ("PC", f"1 x {n[7]}", C["comp"]), ("", f"{len(wire)} x {n[8]}, or as many as it takes", C["wire"]),
                        ("T", f"2 x {n[12]}, if you like", C["tower"]), ("R", f"12 x {n[11]}, if you like", C["ramp"])):
        cell(d, x, y, 26, col, k); d.text((x + 36, y + 4), txt, fill=(0, 0, 0), font=F); y += 30
    y += 12
    d.text((x, y), "RULES", fill=(0, 0, 0), font=FB); y += 32
    for r_ in ("The ring stands upright, 9 by 9, facing any way.", "It won't start until it's bolted down: every F and every B.", "Everything else joins up: by touching, or by cable.", "Coil towers are up to you. With one each side, joined on,", "the field needle drifts half as fast.",
               "Fuel in G: coal, charcoal, coal blocks or lava.", "Water in W: buckets, or almond water.", "Pieces of different tiers fit together. The weakest one", "decides what the machine can do.", "Keep the room clear. Keep the way out clearer."):
        d.text((x, y), r_, fill=(0, 0, 0), font=F); y += 23
    return im


for t in (1, 2, 3):
    im = sheet(t); im.save(OUT + f"rdd_tier{t}_blueprint.png")
    g = im.copy(); g.thumbnail((512, 384), Image.LANCZOS)
    page = Image.new("RGB", (512, 384), (246, 243, 236)); page.paste(g, ((512 - g.width) // 2, (384 - g.height) // 2)); page.save(GUI + f"rdd_tier{t}.png")
print("slabs", slab_n, "opening", open_n)
