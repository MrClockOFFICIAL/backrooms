#!/usr/bin/env python3
"""Emergency lights, the battery cabinet and the stencilled signs: models, textures, block states, loot, names.

    python3 tools/make_fittings.py [--look OUT.png]
"""
import loot_format
import json, math, os, sys
import numpy as np
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from gatebake import Kit, metal, glow, flat, draw, hazard, picture
from make_doors import MATS, RUST
from make_facility import A, D, put, lang, tag, emblem

T = "backrooms:block/facility/"
UP = {"up": {}, "down": {"x": 180}, "north": {"x": 90}, "south": {"x": 90, "y": 180}, "west": {"x": 90, "y": 270}, "east": {"x": 90, "y": 90}}
WALL = {"south": {}, "west": {"y": 90}, "north": {"y": 180}, "east": {"y": 270}}


def runner():
    """An exit sign of our own: somebody hurrying through a doorway, and an arrow."""
    k = 4; im = Image.new("RGB", (28 * k, 14 * k), (28, 126, 66)); d = ImageDraw.Draw(im); w = (236, 246, 236)
    P = lambda *q: [(x * k, y * k) for x, y in q]
    d.rectangle((*P((17, 1.6))[0], *P((26, 12.6))[0]), outline=w, width=3)                                      # the doorway
    d.ellipse((*P((11.2, 1.4))[0], *P((13.8, 4))[0]), fill=w)
    for a in ([(11.8, 4.4), (9.8, 8.2)], [(9.8, 8.2), (12.4, 9.8), (11.4, 12.6)], [(9.8, 8.2), (7.8, 10.4), (4.8, 10.6)], [(11.4, 5), (14, 6.6), (15.8, 5.4)], [(11.2, 5), (8.4, 4.8), (7.2, 7)]): d.line(P(*a), fill=w, width=6, joint="curve")
    d.line(P((19, 7), (24, 7)), fill=w, width=5); d.polygon(P((22.4, 4.6), (25, 7), (22.4, 9.4)), fill=w)
    return im.resize((28 * 2, 14 * 2), Image.LANCZOS)


def plate(style):
    """A sign's face, 64 x 40: painted steel, worn at its edges, with a band and a small mark."""
    r = np.random.default_rng(sum(map(ord, style))); W, H = 64, 40
    paint, band = {"yellow": ((222, 176, 40), (30, 28, 24)), "red": ((176, 44, 38), (236, 228, 216)), "green": ((34, 118, 66), (232, 240, 228)), "steel": ((160, 164, 166), (60, 66, 70))}[style]
    im = Image.new("RGB", (W, H), paint); d = ImageDraw.Draw(im); d.rectangle((1, 1, W - 2, H - 2), outline=band)
    if style == "yellow":
        for x in range(-8, W + 8, 8):
            d.polygon([(x, 6), (x + 4, 6), (x + 8, 2), (x + 4, 2)], fill=band); d.polygon([(x, H - 3), (x + 4, H - 3), (x + 8, H - 7), (x + 4, H - 7)], fill=band)
    else: d.rectangle((1, 1, W - 2, 5), fill=band); d.rectangle((1, H - 6, W - 2, H - 2), fill=band)
    e = emblem(5 if style == "yellow" else 7, paint if style != "yellow" else band).convert("RGBA")
    if style != "yellow": im.paste(e, (W // 2 - 3, 0), e)
    q = np.asarray(im, float); q = q + r.normal(size=(H, W, 1)) * 5
    yy, xx = np.mgrid[:H, :W]; edge = np.minimum(np.minimum(xx, W - 1 - xx), np.minimum(yy, H - 1 - yy)); chip = r.random((H, W)) < .5 * np.exp(-edge / 1.1)
    q[chip] = q[chip] * .3 + np.array((128, 126, 122)) * .7
    for _ in range(3):
        x, y, l = r.integers(4, W - 4), r.integers(4, H - 12), r.integers(4, 12)
        for i in range(l): q[min(H - 1, y + i), x] = q[min(H - 1, y + i), x] * (.55 + .4 * i / l) + np.array((92, 58, 36)) * (.45 - .4 * i / l)
    for x in (3, W - 4):
        for y in (9, H - 10): q[y - 1:y + 1, x - 1:x + 1] = (86, 90, 94)
    return Image.fromarray(np.clip(q, 0, 255).astype(np.uint8))


M = dict(MATS)
M.update(plate=metal((132, 134, 134), RUST, .06, wear=.3, brushed=.25), cab=metal((86, 98, 92), RUST, .08, wear=.4), rib=metal((74, 78, 82), wear=.3), rubber=flat((34, 34, 36), 6), off=flat((56, 24, 20), 4), g0=flat((34, 46, 34), 4),
         g1=glow((92, 232, 110)), tube0=flat((176, 172, 160), 5), tube1=glow((255, 236, 196), .5), lens0=flat((150, 132, 96), 6), lens1=glow((255, 190, 92), .5), label=flat((206, 200, 184), 5), exit1=picture(runner()),
         exit0=picture(Image.fromarray((np.asarray(runner(), float) * .42).astype(np.uint8))), casing=metal((196, 196, 188), RUST, .05, streak=.12, wear=.15), shell=flat((44, 45, 47), 5), glass=flat((14, 16, 17), 2), lens=flat((22, 26, 40), 4), glint=glow((120, 140, 190)), rec=glow((255, 40, 30)), slate=metal((112, 118, 122), RUST, .14, streak=.2, wear=.35), sheet=metal((158, 162, 164), RUST, .04, brushed=.3, wear=.2), flange=metal((128, 132, 134), RUST, .08, wear=.3), wheel=metal((168, 44, 36), (86, 60, 46), .12, wear=.6), haz=hazard((214, 168, 40), (30, 28, 26)))


def beacon(red):
    k = Kit("red_beacon" if red else "amber_beacon", M, 8); k.cyl("y", 8, 8, 4, 0, 1.4, "plate"); k.cyl("y", 8, 8, 3.4, 1.4, 2.4, "rubber")
    for x, z in ((4.7, 4.7), (11.3, 4.7), (4.7, 11.3), (11.3, 11.3)): k.box(x - .25, 2.2, z - .25, x + .25, 8.6, z + .25, "rib")
    for y in (5.2, 8.4):
        for a in (4.45, 11.05): k.box(4.7, y, a, 11.3, y + .4, a + .5, "rib"); k.box(a, y + .02, 4.7, a + .5, y + .38, 11.3, "rib")
    k.box(5.6, 8.5, 5.6, 10.4, 8.95, 10.4, "rib"); return k


def strip(lit):
    k = Kit("emergency_strip" + "_on" * lit, M, 8); k.box(0, 0, 6, 16, 1.2, 10, "plate"); k.box(0, 1.2, 6.4, 1.4, 2.6, 9.6, "steel"); k.box(14.6, 1.2, 6.4, 16, 2.6, 9.6, "steel")
    k.box(1.4, 1.2, 7, 14.6, 2.5, 9, "tube1" if lit else "tube0", lit=None)
    for x in (4.5, 8, 11.5): k.box(x - .2, 1.2, 6.5, x + .2, 2.8, 9.5, "rib")
    return k


def caged(lit):
    k = Kit("emergency_bulkhead" + "_on" * lit, M, 8); k.box(4, 0, 3, 12, 1.4, 13, "plate"); k.box(4.8, 1.4, 3.8, 11.2, 3.8, 12.2, "lens1" if lit else "lens0")
    for z in (3.5, 6, 9.6, 12.1): k.box(4.3, 1.4, z, 11.7, 4.6, z + .4, {"up": "rib", "north": "rib", "south": "rib", "east": "rib", "west": "rib", "down": None})
    k.box(7.7, 3.9, 3.5, 8.3, 4.7, 12.5, "rib")
    for x in (4.5, 11.5):
        for z in (3.2, 12.8): k.bolt("up", x, 1.4, z, .7, .25)
    return k



def exit_sign(lit):
    k = Kit("facility_exit" + "_on" * lit, M, 8); k.box(1, 4, 0, 15, 12, 2.4, {**{f: "plate" for f in ("north", "east", "west", "up", "down")}, "south": "exit1" if lit else "exit0"})
    k.box(1, 12, 0, 15, 12.5, 3, "steel"); k.box(1, 3.5, 0, 15, 4, 3, "steel"); return k


def battery(n):
    k = Kit(f"battery_cabinet_{n}", M, 8); k.box(0, 0, 0, 16, 16, 15, "cab"); k.box(1, 1, 15, 15, 15, 15.6, "cab"); k.box(1.6, 9.4, 15.6, 14.4, 14.4, 15.8, "plate"); k.box(2, 2, 15.6, 9.4, 8.4, 15.7, "haz"); k.box(2.7, 2.7, 15.7, 8.7, 7.7, 15.75, "label")
    for i in range(4): k.box(2.6 + i * 2.2, 11, 15.8, 4.2 + i * 2.2, 13.4, 16, "g1" if i < n else "off" if n == 0 and i == 0 else "g0")
    k.cyl("z", 12.6, 12.2, 1.1, 15.8, 16, "rubber"); k.box(11, 3, 15.6, 13.6, 7.4, 16, "steel")
    for y in range(4): k.box(10.6, 3.4 + y, 15.95, 14, 3.7 + y, 16, "rib")
    return k


def sign(s): return Kit("stencil_sign_" + s, M | {"face": picture(plate(s))}, 8).box(0, 3, 0, 16, 13, .8, {**{f: "plate" for f in ("north", "east", "west", "up", "down")}, "south": "face"})


def ringy(k, r0, r1, y0, y1, mat, n=16):
    hw = r1 * math.tan(math.pi / n) + .02
    for i in range(n): k.box(8 - hw, y0, 8 + r0, 8 + hw, y1 - .004 * (i % 2), 8 + r1, mat, [("y", 360 / n * i, (8, 0, 8))])


def hatch():
    k = Kit("pressure_hatch", M, 8)
    k.box(0, 0, 0, 16, 5, 1.6, "plate"); k.box(0, 0, 14.4, 16, 5, 16, "plate"); k.box(0, 0, 1.6, 1.6, 5, 14.4, "plate"); k.box(14.4, 0, 1.6, 16, 5, 14.4, "plate")
    for a, b in ((1.6, 4.2), (2.9, 2.9), (4.2, 1.6)):                                                             # the corners of the square, filled in up to the round
        for sx in (0, 1):
            for sz in (0, 1):
                x0, x1, z0, z1 = 1.6, 1.6 + a, 1.6, 1.6 + b
                if sx: x0, x1 = 16 - x1, 16 - x0
                if sz: z0, z1 = 16 - z1, 16 - z0
                k.box(x0, .4 + a * .02, z0, x1, 4.6 + a * .02, z1, "rib")
    for x in (.8, 8, 15.2):
        for z in (.8, 15.2): k.bolt("up", x, 5, z, .9, .3); k.bolt("up", z, 5, x if x != 8 else 8, .9, .3)
    k.box(5.2, 3.4, .4, 6.8, 5.4, 2, "steel"); k.box(9.2, 3.4, .4, 10.8, 5.4, 2, "steel")                                # where the hinge sits
    k.group("lid"); k.cyl("y", 8, 8, 6.5, 1.7, 3.5, "plate", sides=16); ringy(k, 4.7, 6.3, 3.5, 3.9, "steel"); ringy(k, 4.7, 6.3, 1.3, 1.7, "steel"); k.cyl("x", 4.2, 1.6, .55, 5, 11, "steel")
    k.box(5.4, 3.5, 1.4, 6.6, 4.3, 3.6, "steel"); k.box(9.4, 3.5, 1.4, 10.6, 4.3, 3.6, "steel")
    for a in range(0, 360, 45): x, z = 8 + 5.5 * math.sin(math.radians(a + 22)), 8 + 5.5 * math.cos(math.radians(a + 22)); k.bolt("up", x, 3.9, z, 1, .3)
    k.group("wheel", pivot=(8, 0, 8), axis="y", speed=540)
    for y0, y1, h0, h1 in ((4.4, 5.1, 3.5, 5.3), (.2, .8, 0, 1.7)):
        ringy(k, 2.7, 3.5, y0, y1, "wheel", 14); k.cyl("y", 8, 8, .9, h0, h1, "steel")
        for a in (0, 60, 120): k.box(5, y0 + .1, 7.6, 11, y1 - .1, 8.4, "wheel", [("y", a, (8, 0, 8))])
    return k


def shutter_box():
    k = Kit("roller_shutter", M, 8); k.box(0, 1, 2, 16, 16, 14, "slate"); k.box(0, 0, 2.4, 16, 1, 6, "rib"); k.box(0, 0, 10, 16, 1, 13.6, "rib"); k.box(0, 13.4, 1.7, 16, 14.6, 14.3, "steel"); k.box(0, 1.2, 1.7, 16, 2.4, 14.3, "steel")
    for x in (2, 8, 14): k.bolt("south", x, 14, 14.3, .9, .3); k.bolt("north", x, 14, 1.7, .9, .3)
    return k


def curtain():
    """The shutter's own sheet: slats, the bottom bar, the guides, the chain (the renderer knows where each is)."""
    r = np.random.default_rng(9); a = np.zeros((64, 64, 4)); a[..., 3] = 255; n = r.normal(size=(64, 64))
    for y in range(32): a[y, :, :3] = np.array((146, 150, 152)) * (1.08, 1.0, .9, .62)[y % 4]
    a[32:40, :, :3] = (92, 96, 100); a[32, :, :3] = 128; a[38:40, :, :3] = (40, 40, 42)
    for x in range(64):
        if (x // 5) % 2 == 0: a[34:37, x, :3] = (212, 166, 40)
        else: a[34:37, x, :3] = (32, 30, 28)
    a[40:56, :6, :3] = (104, 108, 112); a[40:56, 0, :3] = 140; a[40:56, 5, :3] = 66; a[40:64, 16:19] = 0
    for y in range(40, 64):
        q = y % 4
        if q in (0, 2): a[y, 16:19] = (126, 128, 130, 255)
        elif q == 1: a[y, 16] = a[y, 18] = (108, 110, 112, 255)
        else: a[y, 17] = (90, 92, 94, 255)
    a[:40, :, :3] += n[:40, :, None] * 4
    for _ in range(14):                                                                                             # streaks, and scuffs by the bottom
        x, y, l = r.integers(0, 64), r.integers(0, 24), r.integers(4, 14); a[y:y + l, x, :3] = a[y:y + l, x, :3] * .84 + np.array((86, 56, 36)) * .16
    p = A + "textures/entity/roller_shutter.png"; Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGBA").save(p, optimize=True)


def duct_wall():
    """One side of a duct, for the floor of it: a pan pressed out of sheet, with the flange round its edge and a crease from corner to corner."""
    k = Kit("ventilation_duct_wall", M, 8); k.box(0, .5, 0, 16, 1, 16, "sheet")
    k.box(0, 0, 0, 16, .52, 1.2, "flange"); k.box(0, 0, 14.8, 16, .52, 16, "flange"); k.box(0, 0, 1.2, 1.2, .5, 14.8, "flange"); k.box(14.8, 0, 1.2, 16, .5, 14.8, "flange")
    for x, z in ((.6, 5), (.6, 11), (15.4, 5), (15.4, 11), (5, .6), (11, .6), (5, 15.4), (11, 15.4)): k.box(x - .3, -.0, z - .3, x + .3, .02, z + .3, "bolt")
    return k


def grate(n, ajar=False):
    k = Kit(f"ventilation_grate_{n}", M, 8); k.box(0, 0, 0, 16, 1.4, 1.6, "flange"); k.box(0, 0, 14.4, 16, 1.4, 16, "flange"); k.box(0, 0, 1.6, 1.6, 1.4, 14.4, "flange"); k.box(14.4, 0, 1.6, 16, 1.4, 14.4, "flange")
    for i in range(8): z = 2.4 + i * 1.6; k.box(1.6, .1, z - .12, 14.4, 1.5, z + .12, "sheet", [("x", 32, (8, .8, z))])
    k.box(7.6, .1, 1.6, 8.4, .6, 14.4, "rib")
    for i, (x, z) in enumerate(((.8, .8), (15.2, 15.2), (15.2, .8), (.8, 15.2))):
        if i < n: k.cyl("y", x, z, .55, 1.4, 1.8, "bolt"); k.box(x - .45, 1.8, z - .08, x + .45, 1.83, z + .08, "rubber")
        else: k.box(x - .4, 1.4, z - .4, x + .4, 1.42, z + .4, "rubber")
    return k


def step16(look):
    curtain(); k = shutter_box(); m = model(k); look.append(k); none = {"model": "backrooms:block/industrial_door"}
    put(A + "blockstates/roller_shutter.json", {"variants": {f"facing={f},v={v}": ({"model": m, **r} if v == 0 else none) for f, r in WALL.items() for v in range(5)}}); item("roller_shutter", m)
    k = hatch().bake(); k.save_texture(folder="entity"); k.mesh(); look.append(k); m = "facility/pressure_hatch"
    k.json_model(m, groups=("still", "lid", "wheel"), tex="backrooms:block/" + m, display=None); Image.fromarray(k.tex[..., :3]).save(A + f"textures/block/{m}.png", optimize=True)
    put(A + "blockstates/pressure_hatch.json", {"variants": {"": none}}); item("pressure_hatch", "backrooms:block/" + m); drops("pressure_hatch")
    k = duct_wall(); m = model(k); look.append(k); back = {"up": "down", "down": "up", "north": "south", "south": "north", "east": "west", "west": "east"}
    put(A + "blockstates/ventilation_duct.json", {"multipart": [{"when": {d: "false"}, "apply": {"model": m, **UP[back[d]]}} for d in UP]}); drops("ventilation_duct")
    j = json.load(open(A + "models/block/facility/ventilation_duct_wall.json")); e = []                                    # for the hand: the four walls of a straight piece
    for i in range(4):
        for b in j["elements"]:
            if b.get("rotation"): continue
            f, t = b["from"], b["to"]; sw = lambda v: [v[0], v[1], v[2]] if i == 0 else [16 - v[0], 16 - v[1], v[2]] if i == 1 else [v[1], 16 - v[0], v[2]] if i == 2 else [16 - v[1], v[0], v[2]]
            p, q = sw(f), sw(t); names = [dict(zip(("down", "up", "west", "east"), x)) for x in (("down", "up", "west", "east"), ("up", "down", "east", "west"), ("west", "east", "up", "down"), ("east", "west", "down", "up"))][i]
            e.append({"from": [min(a, c) for a, c in zip(p, q)], "to": [max(a, c) for a, c in zip(p, q)], "faces": {names.get(n, n): {k2: v for k2, v in f2.items() if k2 != "cullface"} for n, f2 in b["faces"].items()}})
    put(A + "models/block/facility/ventilation_duct.json", {**{a: b for a, b in j.items() if a != "elements"}, "elements": e}); item("ventilation_duct", "backrooms:block/facility/ventilation_duct")
    v = {}
    for n in range(5):
        k = grate(n); m = model(k)
        if n == 3: look.append(k)
        for f in UP: v[f"facing={f},open=false,screws={n}"] = {"model": m, **UP[f]}; v[f"facing={f},open=true,screws={n}"] = {"model": m, **(UP["south"] if f in ("up", "down") else {})}
    put(A + "blockstates/ventilation_grate.json", {"variants": v}); item("ventilation_grate", m); drops("ventilation_grate")
    lang({"block.backrooms.roller_shutter": "Roller Shutter", "item.backrooms.roller_shutter": "Roller Shutter", "block.backrooms.pressure_hatch": "Pressure Hatch", "block.backrooms.ventilation_duct": "Ventilation Duct", "block.backrooms.ventilation_grate": "Ventilation Grate",
          "door.backrooms.shutter_room": "There isn't an opening under it.", "door.backrooms.screws": "Screws left: %s", "door.backrooms.screwed": "It's screwed on (%s left). A crowbar would do it."})
    P = "backrooms:"; tag("backrooms/tags/block/reinforced", [P + "roller_shutter"]); tag("backrooms/tags/block/anomalous_proof", [P + "pressure_hatch"])
    tag("minecraft/tags/block/mineable/pickaxe", [P + x for x in ("roller_shutter", "pressure_hatch", "ventilation_duct", "ventilation_grate", "red_beacon", "amber_beacon", "emergency_strip_light", "emergency_bulkhead_light", "facility_exit_sign", "battery_cabinet", "stencil_sign_yellow", "stencil_sign_red", "stencil_sign_green", "stencil_sign_steel")])
    tag("minecraft/tags/block/needs_diamond_tool", [P + "pressure_hatch"]); tag("minecraft/tags/block/needs_iron_tool", [P + "roller_shutter"])


def camera():
    k = Kit("facility_camera", M, 8)
    k.box(5, 3, .96, 11, 9, 1.7, "plate"); k.box(6, 3.6, 1.7, 10, 8.4, 2.2, "steel"); k.box(7.2, 4, 2.2, 8.8, 5, 9, "steel"); k.cyl("y", 8, 8, 1.1, 3.8, 5.3, "rib")
    for x in (5.7, 10.3):
        for y in (3.7, 8.3): k.bolt("south", x, y, 1.7, .8, .3)
    k.group("hang"); k.box(5, 14.3, 5, 11, 15.04, 11, "plate"); k.cyl("y", 8, 8, 1.6, 13.7, 14.3, "steel"); k.cyl("y", 8, 8, .8, 10.8, 13.7, "steel")
    k.group("yoke"); k.box(4.7, 5.2, 6.8, 11.3, 5.8, 9.2, "steel"); k.box(4.7, 5.8, 6.8, 5.2, 10.4, 9.2, "steel"); k.box(10.8, 5.8, 6.8, 11.3, 10.4, 9.2, "steel"); k.box(4.7, 10.4, 6.8, 11.3, 11, 9.2, "steel")
    k.group("head"); k.box(5.7, 6.3, 4.2, 10.3, 9.7, 11.8, "casing"); k.box(5.4, 9.7, 3.9, 10.6, 10.1, 13.4, "casing"); k.box(5.4, 8.6, 11.8, 5.7, 9.7, 13.2, "casing"); k.box(10.3, 8.6, 11.8, 10.6, 9.7, 13.2, "casing")
    k.cyl("z", 8, 8, 1.35, 11.8, 13, "rubber"); k.cyl("z", 8, 8, 1.0, 13, 13.12, "lens"); k.cyl("z", 8, 8, .35, 13.12, 13.18, "glint"); k.box(9.4, 6.7, 11.8, 10, 7.3, 12, "rec")
    for z in (5, 6, 7): k.box(5.62, 7, z, 10.38, 9, z + .4, "rib")
    k.box(6.6, 5.9, 4.6, 9.4, 6.3, 7, "rubber"); return k


def monitor():
    k = Kit("facility_monitor", M, 8); k.box(0, 0, 1, 16, 16, 6, "shell"); k.box(2.5, 2.5, 0, 13.5, 13.5, 1, "shell"); k.box(1, 1, 6, 15, 15, 6.6, "glass")
    k.box(0, 0, 6, 16, 1.15, 7, "shell"); k.box(0, 14.85, 6, 16, 16, 7, "shell"); k.box(0, 1.15, 6, 1.15, 14.85, 7, "shell"); k.box(14.85, 1.15, 6, 16, 14.85, 7, "shell")
    for i in range(4): k.box(10.6 + i * .8, .35, 7, 11 + i * .8, .75, 7.1, "rib")
    k.box(14.2, .4, 7, 14.6, .8, 7.1, "g1")
    for y in range(4, 13, 2): k.box(1.2, y, 5.9, 14.8, y + .02, 5.95, "rib")
    return k


def intercom(lit):
    k = Kit("facility_intercom" + "_on" * lit, M, 8); k.box(4, 2, 0, 12, 14, 1.6, "plate"); k.box(4.6, 2.6, 1.6, 11.4, 13.4, 2, "cab")
    k.box(5.4, 8, 2, 10.6, 12.8, 2.06, "rubber")
    for i in range(6): k.box(5.4, 8.2 + i * .78, 2, 10.6, 8.55 + i * .78, 2.5, "steel")
    k.box(5.6, 4, 2, 8.8, 7, 2.3, "rib"); k.box(5.9, 4.3, 2.3, 8.5, 6.7, 2.55 if lit else 2.9, "strip"); k.box(9.6, 5.9, 2, 10.6, 6.9, 2.3, "g1" if lit else "g0"); k.cyl("z", 10.1, 4.6, .55, 2, 2.6, "wheel"); k.box(5.6, 3, 2, 8.8, 3.6, 2.05, "label")
    for x in (4.5, 11.5):
        for y in (2.5, 13.5): k.bolt("south", x, y, 1.6, .6, .3)
    return k


def mesh(k, name, title, groups, move=(0, 0, 0)):
    """Something drawn from its mesh: that, and a still one for the hand."""
    k.bake(); k.save_texture(folder="entity"); k.mesh(); m = "facility/" + name
    k.json_model(m, groups=groups, move=move, tex="backrooms:block/" + m, display=None); Image.fromarray(k.tex[..., :3]).save(A + f"textures/block/{m}.png", optimize=True)
    put(A + f"blockstates/{name}.json", {"variants": {"": {"model": "backrooms:block/industrial_door"}}}); drops(name); lang({"block.backrooms." + name: title}); return "backrooms:block/" + m


def sheet(style):
    """A big door's panels, 128 x 128, 32 dots to a block: plate, border, hazard paint, upright, edge, lock, and the small door (the renderer knows where each is)."""
    face, bar = {"bolted": ("dark", "steel"), "facility": ("char", "charl"), "chevron": ("brownd", "brown"), "bulkhead": ("redd", "red"), "blast": ("matt", "mattl")}[style]
    a = np.zeros((128, 128, 3)); g = lambda m, w, h, s: np.asarray(MATS[m](*np.meshgrid(np.arange(w) + .5, np.arange(h) + .5), w, h, s), float)
    a[:64, :64] = g(face, 64, 64, 3); a[64:80, :64] = g(bar, 64, 16, 5); a[80:96, :64] = g("haz" if style != "bulkhead" else "hazr", 64, 16, 7); a[:64, 64:80] = g(bar, 16, 64, 9); a[:64, 80:100] = g(face, 20, 64, 11) * .8
    a[64:80, 64:96] = g("light", 32, 16, 13); a[80:128, 64:96] = g(bar, 32, 48, 15)
    def dent(x0, y0, x1, y1, up=1.22, dn=.62): a[y0, x0:x1] *= up; a[y0:y1, x0] *= up; a[y1 - 1, x0:x1] *= dn; a[y0:y1, x1 - 1] *= dn
    def bolt(x, y): a[y - 1:y + 2, x - 1:x + 2] = (92, 95, 98); a[y - 1, x - 1:x + 1] = (150, 153, 155); a[y + 1, x - 1:x + 2] = (48, 50, 52)
    for x in (0, 32):                                                                                                   # the plates' joins, and a rivet by each corner
        for y in (0, 32):
            dent(x, y, x + 32, y + 32, 1.12, .7)
            if style != "facility":
                for u in (4, 27):
                    for v in (4, 27): bolt(x + u, y + v)
    if style == "chevron":
        for y in range(64):
            for x in range(64):
                if (abs(x - 32) * .8 + y) % 32 < 5: a[y, x] = a[y, x] * .45 + np.array((98, 32, 28)) * .55
    if style == "bulkhead":
        for y in range(8, 24):
            if y % 5 < 2: a[y, 38:58] *= .4
    for y0 in (64, 80): a[y0] *= 1.3; a[y0 + 15] *= .55
    a[:64, 64] *= 1.3; a[:64, 79] *= .55
    for x in range(8, 64, 16): bolt(x, 72)
    for y in range(8, 64, 16): bolt(72, y)
    dent(64, 64, 96, 80)
    for x in (68, 91):
        for y in (67, 76): bolt(x, y)
    a[70:74, 74:86] = (40, 42, 44)
    dent(64, 80, 96, 128); dent(67, 83, 93, 104, .6, 1.2); dent(67, 107, 93, 125, .6, 1.2); a[102:112, 88:91] = (150, 152, 154); a[102:112, 90] = (90, 92, 94)
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).convert("RGBA").save(A + f"textures/entity/frame_{style}.png", optimize=True)


def controller():
    k = Kit("frame_controller", M, 8); k.box(0, 0, 0, 16, 16, 15, "plate"); k.box(1.5, 1.5, 15, 14.5, 14.5, 15.6, "cab"); k.box(3, 8.6, 15.6, 13, 13.2, 15.9, "rubber")
    for i in range(4): k.box(3.6 + i * 2.4, 9.2 + i % 2, 15.9, 5.2 + i * 2.4, 12.6 - i % 2, 16, "rib")
    k.box(3, 3, 15.6, 6.4, 7, 15.9, "haz"); k.box(3.6, 3.6, 15.9, 5.8, 6.4, 16, "strip"); k.box(8, 5.6, 15.6, 9.2, 6.8, 16, "g1"); k.box(10, 5.6, 15.6, 11.2, 6.8, 16, "rec"); k.box(8, 3.2, 15.6, 12.6, 4.4, 15.8, "label")
    for x in (.8, 15.2):
        for y in (.8, 15.2): k.bolt("south", x, y, 15, 1, .4)
    return k


def cell():
    k = Kit("cell_controller", M, 8); k.box(1, 2, 0, 15, 14, 1.8, "cab"); k.box(1.6, 4.8, 1.8, 14.4, 13.2, 2.4, "rubber"); k.box(2.2, 5.3, 2.4, 13.8, 12.7, 2.42, "glass")
    for i, m in enumerate(("g1", "rec", "off")): k.box(2.4 + i * 1.8, 2.9, 1.8, 3.6 + i * 1.8, 4.1, 2.3, m)
    k.box(8.4, 2.8, 1.8, 13.8, 4.2, 2, "label"); k.box(1, 13.4, 1.8, 15, 14, 2.6, "rib")
    for x in (1.6, 14.4): k.bolt("south", x, 2.7, 1.8, .7, .3); k.box(x - .5, 14, .4, x + .5, 15.2, 1.2, "rib")
    return k


def kit():
    """The kit's rolled drawing, as an item: a sheet with the cell on it, seen from above."""
    a = np.zeros((32, 32, 4)); a[4:28, 3:29] = (38, 74, 112, 255); a[4, 3:29, :3] = (70, 110, 150); a[27, 3:29, :3] = (22, 48, 78); w = (206, 222, 234, 255); d = (120, 158, 190, 255)
    a[8:24, 14:26][[0, -1]] = w; a[8:24, 14] = a[8:24, 25] = w; a[11, 6:15] = a[20, 6:15] = w; a[11:21, 6] = w; a[14:18, 6] = a[14:18, 14] = d; a[8, 17:22] = (120, 220, 235, 255); a[22, 5:11] = d; a[24:26, 5:9] = d; a[13:16, 23] = (220, 168, 50, 255)
    a[4:28, 28] = (188, 190, 186, 255); a[3:29, 29] = (146, 150, 148, 255); a[3:29, 2] = (146, 150, 148, 255)
    Image.fromarray(a.astype(np.uint8), "RGBA").save(A + "textures/item/cell_kit.png", optimize=True); put(A + "models/item/cell_kit.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "backrooms:item/cell_kit"}}); put(A + "items/cell_kit.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/cell_kit"}})


def step19(look):
    k = cell(); m = model(k); look.append(k); state("cell_controller", {f"facing={f}": {"model": m, **r} for f, r in WALL.items()}); item("cell_controller", m); drops("cell_controller"); kit(); tag("minecraft/tags/block/mineable/pickaxe", ["backrooms:cell_controller"])
    lang({"block.backrooms.cell_controller": "Containment Cell Control", "item.backrooms.cell_kit": "Containment Cell Kit", **{"cell.backrooms." + a: b for a, b in {
        "sealed": "SEALED", "inside": "INSIDE: %d", "not_sealed": "NOT SEALED", "short_walls": "- WALLS OR DOORS OPEN", "short_window": "- NO WINDOW", "short_airlock": "- NO AIRLOCK", "short_lock": "- NO CODE OR CARD LOCK", "short_light": "- NO EMERGENCY LIGHT", "short_camera": "- NO CAMERA",
        "need_walls": "It isn't closed in: anomalous-proof blocks on every side, floor and ceiling too, and its doors shut.", "need_window": "It needs an observation window in a wall.", "need_airlock": "It needs an airlock: two doors joined to each other with the linking tool, one of them the cell's.",
        "need_lock": "It needs a keypad with a code set, or a card reader, on one of the airlock's doors.", "need_light": "It needs an emergency light inside.", "need_camera": "It needs a camera inside.",
        "log": "Containment cell. Creatures inside: %s", "log_in": "Day %1$s, %2$s: %3$s, inside", "log_out": "Day %1$s, %2$s: %3$s, no longer inside", "log_door": "Day %1$s, %2$s: door opened by %3$s", "log_sealed": "Day %1$s, %2$s: sealed", "log_open": "Day %1$s, %2$s: not sealed",
        "no_room": "It needs clear space %1$s wide, %2$s deep and %3$s high.", "lack": "Still needed: %s", "built": "Built. Set a code on the keypad in the airlock.", "nothing": "There's nothing in a sealed cell near here to write about.", "person": "%s isn't something to be studied. Let them out.", "gone": "It isn't in the cell any more.", "report": "Report: %s"}.items()}})


def step18(look):
    for s in ("bolted", "facility", "chevron", "bulkhead", "blast"): sheet(s)
    k = controller(); m = model(k); look.append(k); state("frame_controller", {f"facing={f}": {"model": m, **r} for f, r in WALL.items()}); item("frame_controller", m); drops("frame_controller"); put(A + "blockstates/frame_panel.json", {"variants": {"": {"model": "backrooms:block/industrial_door"}}})
    tag("backrooms/tags/block/anomalous_proof", ["backrooms:frame_controller", "backrooms:frame_panel", "backrooms:observation_window"]); tag("minecraft/tags/block/mineable/pickaxe", ["backrooms:frame_controller"]); tag("minecraft/tags/block/needs_diamond_tool", ["backrooms:frame_controller"])
    lang({"block.backrooms.frame_controller": "Frame Controller", "block.backrooms.frame_panel": "Blast Door Panel", **{"door.backrooms." + a: b for a, b in {
        "frame_none": "Set it in a frame of anomalous-proof blocks round an opening from %1$s by %1$s to %2$s by %3$s.", "frame_big": "The opening's too big: %2$s by %3$s at most.", "frame_small": "The opening's too small: %1$s by %1$s at least.", "frame_gap": "The frame isn't anomalous-proof all the way round.",
        "frame_plates": "%1$s by %2$s. Steel plates still to go in: %3$s", "frame_clear": "Somebody's standing in it.", "frame_done": "The panels are in.", "frame_shut": "Shut it first.", "frame_way": "It opens: %s", "way_sideways": "split sideways", "way_lift": "lifting", "way_split": "split up and down", "way_two_stage": "lifting, with a small door in it",
        "frame_style": "Style: %s", "style_blast": "blast door", "style_bulkhead": "bulkhead", "style_chevron": "chevron", "style_facility": "facility", "style_bolted": "bolted"}.items()}})


def step17(look):
    k = camera(); item("facility_camera", mesh(k, "facility_camera", "Security Camera", ("still", "yoke", "head")), True); look.append(k)
    k = monitor(); m = model(k); look.append(k); state("facility_monitor", {f"facing={f}": {"model": m, **r} for f, r in WALL.items()}); item("facility_monitor", m, True); drops("facility_monitor"); v = {}
    for lit in (False, True): k = intercom(lit); m = model(k); look.append(k); v.update({f"facing={f},lit={str(lit).lower()}": {"model": m, **r} for f, r in WALL.items()})
    state("facility_intercom", v); item("facility_intercom", "backrooms:block/facility/facility_intercom", True); drops("facility_intercom")
    r = np.random.default_rng(5); n = r.random((64, 64)) ** 1.5 * 255; Image.fromarray(np.dstack([n] * 3).astype(np.uint8)).save(A + "textures/entity/monitor_snow.png", optimize=True)
    lang({"block.backrooms.facility_monitor": "Security Monitor", "block.backrooms.facility_intercom": "Intercom", **{"door.backrooms." + a: b for a, b in {"camera_pans": "It pans.", "camera_fixed": "It stays where it's pointing.", "camera_off": "That camera's off this screen.", "camera_most": "That's as many cameras as it takes.",
          "monitor_none": "No camera. Join one to it with a linking tool.", "monitor_round": "The cameras come round by themselves.", "monitor_stay": "It stays on this camera.", "monitor_beside": "They have to be side by side, facing the same way.", "monitor_one": "One screen.", "monitor_apart": "Screens of their own.",
          "talk_none": "Nothing on the line. Join it to another with a linking tool.", "talk_buzz": "It buzzes at the other end.", "talk_open": "The line's open.", "talk_off": "That one's off the line.", "talk_says": "[Intercom] %s: %s"}.items()}})
    tag("minecraft/tags/block/mineable/pickaxe", ["backrooms:" + x for x in ("facility_camera", "facility_monitor", "facility_intercom")])


def model(k, light=0, wall=False):
    k.bake(); n = "facility/" + k.name; k.json_model(n, tex="backrooms:block/" + n, display=None); Image.fromarray(k.tex[..., :3]).save(A + f"textures/block/{n}.png", optimize=True); return "backrooms:block/" + n


def state(name, f): put(A + f"blockstates/{name}.json", {"variants": f})


DISPLAY = {"gui": {"rotation": [30, 225, 0], "scale": [.9] * 3}, "ground": {"translation": [0, 3, 0], "scale": [.4] * 3}, "fixed": {"scale": [.8] * 3}, "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [.4] * 3},
           "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [.5] * 3}, "firstperson_lefthand": {"rotation": [0, 225, 0], "scale": [.5] * 3}}
FLAT = {**DISPLAY, "gui": {"rotation": [12, -18, 0], "scale": [1] * 3, "translation": [0, 0, 0]}, "firstperson_righthand": {"rotation": [0, -15, 0], "translation": [0, 3, 0], "scale": [.6] * 3}, "firstperson_lefthand": {"rotation": [0, 15, 0], "translation": [0, 3, 0], "scale": [.6] * 3}}


def item(name, m, flat=False, move=0):
    put(A + f"models/item/facility_{name}.json", {"parent": m, "display": {**(FLAT if flat else DISPLAY)}}); put(A + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/facility_{name}"}})


def drops(name): put(D + f"backrooms/loot_table/blocks/{name}.json", loot_format.new({"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "backrooms:" + name}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]}))


def main():
    look = []
    for red in (True, False):
        k = beacon(red); m = model(k); look.append(k); state(k.name, {f"facing={f}": {"model": m, **r} for f, r in UP.items()}); item(k.name, m); drops(k.name)
    for name, make, turns in (("emergency_strip_light", strip, UP), ("emergency_bulkhead_light", caged, UP), ("facility_exit_sign", exit_sign, WALL)):
        v = {}
        for lit in (False, True):
            k = make(lit); m = model(k); look.append(k)
            for f in UP: v[f"facing={f},lit={str(lit).lower()}"] = {"model": m, **turns.get(f, {})}
        state(name, v); item(name, m, turns is WALL); drops(name)
    v = {}
    for n in range(5):
        k = battery(n); m = model(k); v.update({f"charge={n},facing={f}": {"model": m, **r} for f, r in WALL.items()})
        if n == 2: look.append(k); item("battery_cabinet", m, True)
    state("battery_cabinet", v); drops("battery_cabinet")
    for s in ("yellow", "red", "green", "steel"):
        k = sign(s); m = model(k); look.append(k); state(k.name, {f"facing={f}": {"model": m, **r} for f, r in WALL.items()}); item(k.name, m, True)
    # the beam: bright at the lamp, gone at the end, soft at its sides; the last two columns plain white
    N = 32; y, x = np.mgrid[:N, :N]; a = np.clip(1 - x / 30, 0, 1) ** 1.6 * np.clip(1 - np.abs((y + .5) / N * 2 - 1) ** 2, 0, 1); a[:, 30:] = 1
    Image.fromarray(np.dstack([np.full((N, N, 3), 255), a * 255]).astype(np.uint8), "RGBA").save(A + "textures/entity/beacon_light.png", optimize=True)
    lang({"block.backrooms.red_beacon": "Red Beacon", "block.backrooms.amber_beacon": "Amber Beacon", "block.backrooms.emergency_strip_light": "Emergency Strip Light", "block.backrooms.emergency_bulkhead_light": "Emergency Bulkhead Light",
          "block.backrooms.facility_exit_sign": "Facility Exit Sign", "block.backrooms.battery_cabinet": "Battery Cabinet", **{f"block.backrooms.stencil_sign_{s}": f"{n} Stencil Sign" for s, n in (("yellow", "Yellow"), ("red", "Red"), ("green", "Green"), ("steel", "Steel"))},
          "door.backrooms.sign": "Sign: %s", "door.backrooms.battery_on": "On, %s%% charged. Lights: %s.", "door.backrooms.battery_off": "Switched off, %s%% charged. Lights: %s.", "door.backrooms.battery_unlinked": "Not joined to the battery any more.",
          **{"signwords.backrooms." + a: b for a, b in {"title": "What the sign says", "line": "Line", "ready": "Ready-made words", "done": "Done"}.items()}})
    step16(look); step17(look); step18(look); step19(look)
    if "--look" in sys.argv:
        W = 300; o = Image.new("RGB", (W * 7, W * ((len(look) + 6) // 7)))
        for i, k in enumerate(look): o.paste(draw(k.quads(), W, yaw=28, pitch=24, bg=(120, 118, 112)), (i % 7 * W, i // 7 * W))
        o.save(sys.argv[sys.argv.index("--look") + 1])


if __name__ == "__main__": main()
