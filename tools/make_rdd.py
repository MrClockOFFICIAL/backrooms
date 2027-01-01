#!/usr/bin/env python3
"""The Reality Displacement Device: models and textures for every part in its three tiers (scrap copper and CRT green;
riveted steel and amber; precision white and blue), the animated rift (glimpses of the far side, warped and scanlined),
the research pieces, item art, recipes, loot tables and names.

    python3 tools/make_rdd.py

Run tools/make_rdd_install.py after it: that replaces the computer parts' models (now tower cases) and the rift's frames
(now a yellow glitch), and drops the old cable's recipes.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, "tools")
from modelkit import R, ROT, Sheet, box, fill, grain, model, rot, scaled_display, shade_edges, soft_noise, solid, w

D = "src/main/resources/data/"
lang = json.load(open(R + "lang/en_us.json"))

# ----------------------------------------------------------------------------- swatches


def stripes(c1, c2, period=6, slope=1):
    def d(f, rng, p):
        y, x = np.mgrid[0:p, 0:p]
        a = fill(c1, p)
        a[(((x + slope * y) // (period // 2 or 1)) % 2 == 0), :3] = c2
        a[..., :3] += grain(rng, 8, p)
        return shade_edges(a, 0.15, p)
    return d


def winding(c, dark):
    def d(f, rng, p):
        a = fill(c, p)
        y = np.arange(p)[:, None]
        a[..., :3] *= (0.75 + 0.25 * np.cos(y / 2.0 * math.pi))[..., None]
        a[(y % 4 == 0).repeat(p, 1), :3] = dark
        a[..., :3] += grain(rng, 10, p)
        return a
    return d


def riveted(c, rivet, every=8):
    def d(f, rng, p):
        a = solid(c, 8, 0.25)(f, rng, p)
        for yy in range(3, p, every):
            for xx in (3, p - 4):
                a[yy:yy + 2, xx:xx + 2, :3] = rivet
        for xx in range(3, p, every):
            for yy in (3, p - 4):
                a[yy:yy + 2, xx:xx + 2, :3] = rivet
        return a
    return d


def screen(c, bg, kind):
    def d(f, rng, p):
        a = fill(bg, p)
        y, x = np.mgrid[0:p, 0:p]
        for row in range(4, p - 4, 4):
            n = rng.integers(4, p - 8)
            a[row:row + 2, 4:4 + n, :3] = c
        if kind == 2:  # a gauge needle
            a[(np.abs((x - p / 2) - (y - p * 0.8) * 0.6) < 1) & (y > p * 0.45), :3] = c
        if kind == 3:  # a waveform
            yy = (p / 2 + np.sin(x / 3) * p / 6).astype(int)
            a[yy.clip(0, p - 1), np.arange(p)[None, :].repeat(1, 0)[0], :3] = c
        a[(y % 2 == 0), :3] *= 0.8
        b = shade_edges(a, 0.4, p)
        return b
    return d


def glow(c):
    def d(f, rng, p):
        y, x = np.mgrid[0:p, 0:p]
        r = np.hypot(x - p / 2, y - p / 2) / (p / 2)
        a = fill(c, p)
        a[..., :3] = np.array(c) * (1.2 - 0.6 * r[..., None]).clip(0.4, 1.2)
        return a.clip(0, 255)
    return d


def vent(c, dark):
    def d(f, rng, p):
        a = solid(c, 8, 0.2)(f, rng, p)
        for row in range(5, p - 4, 4):
            a[row:row + 2, 4:p - 4, :3] = dark
        return a
    return d


TIERS = {
    1: dict(metal=(112, 98, 86), metal2=(84, 74, 66), copper=(190, 112, 66), dark=(46, 40, 36), screen=(76, 255, 106), sbg=(8, 20, 10),
            glowc=(255, 196, 120), trim=(150, 88, 50)),
    2: dict(metal=(122, 128, 134), metal2=(92, 98, 104), copper=(196, 120, 74), dark=(40, 42, 46), screen=(255, 179, 71), sbg=(24, 14, 4),
            glowc=(255, 220, 140), trim=(222, 186, 40)),
    3: dict(metal=(222, 226, 230), metal2=(184, 190, 198), copper=(150, 190, 230), dark=(40, 48, 60), screen=(143, 211, 255), sbg=(6, 14, 26),
            glowc=(120, 200, 255), trim=(90, 170, 255)),
}

models = {}


def tier_sheet(t, burnt=False):
    c = dict(TIERS[t])
    if burnt:
        for k in ("metal", "metal2", "copper", "glowc", "screen", "trim"):
            c[k] = tuple(int(v * 0.35) for v in c[k])
    S = Sheet(f"rdd_t{t}" + ("_burnt" if burnt else ""), grid=4, px=32)
    cell = {}
    if t == 1:
        cell["casing"] = S.cell("casing", solid(c["metal"], 22, 0.25, spots=((c["trim"]), 0.72)))
    elif t == 2:
        cell["casing"] = S.cell("casing", riveted(c["metal"], c["metal2"]))
    else:
        cell["casing"] = S.cell("casing", solid(c["metal"], 4, 0.3))
    cell["metal"] = S.cell("metal", solid(c["metal2"], 10, 0.2))
    cell["dark"] = S.cell("dark", solid(c["dark"], 6, 0.1))
    cell["wind"] = S.cell("wind", winding(c["copper"], c["dark"]))
    cell["glow"] = S.cell("glow", glow(c["glowc"]))
    cell["screen"] = S.cell("screen", screen(c["screen"], c["sbg"], t))
    cell["vent"] = S.cell("vent", vent(c["metal2"], c["dark"]))
    cell["hazard"] = S.cell("hazard", stripes(c["trim"], c["dark"], 8) if t == 2 else solid(c["trim"], 8, 0.2))
    cell["panel"] = S.cell("panel", riveted(c["metal2"], c["dark"], 10))
    cell["copper"] = S.cell("copper", solid(c["copper"], 12, 0.2))
    cell["fire"] = S.cell("fire", glow((255, 140, 40)) if not burnt else solid((30, 26, 24)))
    cell["cold"] = S.cell("cold", solid((30, 26, 24), 6, 0.2))
    S.save()
    return S, cell


def faces(front, side, top=None):
    return {"north": front, "south": side, "east": side, "west": side, "up": top or side, "down": side}


def part_models(t, burnt=False):
    S, c = tier_sheet(t, burnt)
    sfx = f"_{t}" + ("_burnt" if burnt else "")
    out = {}
    out["casing"] = model("rdd_casing" + sfx, S, [box((0, 0, 0), (16, 16, 16), c["casing"])])
    # the coil: a fat winding on a plate, caps and (above tier 1) a glowing ring
    coil = [box((0, 0, 0), (16, 2, 16), c["metal"]), box((0, 14, 0), (16, 16, 16), c["metal"]),
            box((2.5, 2, 2.5), (13.5, 14, 13.5), faces(c["wind"], c["wind"], c["dark"]))]
    if t == 1:
        coil += [box((1, 2, 1), (2.5, 14, 2.5), c["metal"]), box((13.5, 2, 13.5), (15, 14, 15), c["metal"]), box((6, 13, 0.5), (10, 15, 2.5), c["copper"])]
    else:
        coil += [box((2, 7, 2), (14, 9, 14), c["glow"], light=10 if not burnt else 0)] + [box((x, 2, z), (x + 2, 14, z + 2), c["panel"]) for x in (0, 14) for z in (0, 14)]
    out["coil"] = model("rdd_coil" + sfx, S, coil)
    # the core: a cage round a glowing heart
    core = [box((0, 0, 0), (16, 2, 16), c["metal"]), box((0, 14, 0), (16, 16, 16), c["metal"]),
            box((5, 4, 5), (11, 12, 11), c["glow"], light=15 if not burnt else 0)]
    core += [box((x, 2, z), (x + 2, 14, z + 2), c["metal"] if t > 1 else c["copper"]) for x in (0, 14) for z in (0, 14)]
    if t == 3:
        core += [box((3, 7.5, 3), (13, 8.5, 13), c["glow"], light=12 if not burnt else 0)]
    out["core"] = model("rdd_core" + sfx, S, core)
    # the regulator: a cabinet with a panel of dials
    out["regulator"] = model("rdd_regulator" + sfx, S, [box((1, 0, 2), (15, 15, 15), faces(c["panel"], c["metal"], c["vent"])),
                                                        box((3, 6, 1.2), (13, 13, 2), c["screen"], light=6),
                                                        box((3, 2, 1), (6, 4, 2), c["hazard"]), box((10, 2, 1), (13, 4, 2), c["hazard"])])
    # the control assembly: a desk console, sloped top full of switches
    out["control"] = model("rdd_control" + sfx, S, [box((0, 0, 3), (16, 10, 16), faces(c["panel"], c["metal"], c["metal"])),
                                                    box((0, 9, 3), (16, 11, 15), c["dark"], rot=rot("x", -22.5, [8, 10, 9])),
                                                    box((2, 11, 6), (5, 12.5, 8), c["hazard"], rot=rot("x", -22.5, [8, 10, 9])),
                                                    box((7, 11, 6), (9, 12, 8), c["glow"], rot=rot("x", -22.5, [8, 10, 9]), light=8),
                                                    box((11, 11, 6), (14, 12.5, 8), c["copper"], rot=rot("x", -22.5, [8, 10, 9])),
                                                    box((3, 11, 10), (13, 12, 13), c["screen"], rot=rot("x", -22.5, [8, 10, 9]), light=6)])
    # the computer: a CRT (tier 1), twin monitors (tier 2), a slim panel on a stand (tier 3)
    if t == 1:
        comp = [box((1, 0, 3), (15, 3, 15), c["metal"]), box((2, 3, 2), (14, 14, 15), faces(c["metal"], c["metal"])),
                box((3, 5, 1.2), (13, 13, 2), c["screen"], light=10), box((4, 1, 1), (12, 2.5, 3), c["dark"])]
    elif t == 2:
        comp = [box((0, 0, 4), (16, 3, 16), c["panel"]), box((0, 3, 4), (8, 12, 14), c["metal"]), box((8, 3, 4), (16, 12, 14), c["metal"]),
                box((1, 4, 3.2), (7, 11, 4), c["screen"], light=10), box((9, 4, 3.2), (15, 11, 4), c["screen"], light=10),
                box((1, 12, 6), (15, 14, 12), c["hazard"])]
    else:
        comp = [box((5, 0, 6), (11, 1, 12), c["metal"]), box((7, 1, 8), (9, 6, 10), c["metal"]),
                box((0, 5, 7), (16, 15, 9), faces(c["screen"], c["casing"]), light=12)]
    out["computer"] = model("rdd_computer" + sfx, S, comp)
    # the generator: a boxy engine with a fire window (lit or not), vents and exhaust
    for lit in (False, True):
        gen = [box((0, 0, 0), (16, 13, 16), faces(c["panel"], c["vent"], c["metal"])),
               box((4, 3, -0.2), (12, 9, 0.5), c["fire"] if lit else c["cold"], light=14 if lit else 0),
               box((11, 13, 10), (14, 16, 13), c["dark"]), box((1, 13, 1), (9, 14, 9), c["hazard"])]
        out["generator_lit" if lit else "generator"] = model("rdd_generator" + sfx + ("_lit" if lit else ""), S, gen)
    # cable: a core and arms (multipart)
    jacket = c["dark"] if t < 3 else c["casing"]
    out["cable_core"] = model("rdd_cable_core" + sfx, S, [box((5, 5, 5), (11, 11, 11), jacket)])
    out["cable_arm"] = model("rdd_cable_arm" + sfx, S, [box((5.5, 5.5, 0), (10.5, 10.5, 5), jacket), box((5, 5, 1.5), (11, 11, 2.5), c["copper"])])
    return out


def facing_variants(m, extra=""):
    return {f"facing={f}{extra}": {"model": m} | ({"y": y} if y else {}) for f, y in ROT.items()}


NAMES = {1: ("Scrap Frame Casing", "Basic Displacement Coil", "Basic Power Regulator", "Basic Computer Interface", "Unstable Reality Core",
             "Basic Control Assembly", "Basic Generator", "Basic Insulated Cable"),
         2: ("Reinforced Frame Casing", "Reinforced Displacement Coil", "Intermediate Power Regulator", "Intermediate Computer Interface",
             "Stabilized Reality Core", "Intermediate Control Assembly", "Industrial Generator", "Reinforced Insulated Cable"),
         3: ("Precision Frame Casing", "Advanced Displacement Coil", "Quantum Power Regulator", "Advanced Computer Interface",
             "Perfectly Stabilized Reality Core", "Precision Control Assembly", "High-Capacity Generator", "Advanced Insulated Cable")}
PARTS = ["casing", "coil", "regulator", "computer", "core", "control", "generator", "cable"]
DESC = {
    "casing": ["Hammered together from whatever metal was lying about. It hums when the coils run.",
               "Riveted plate, rated for the loads the old frames buckled under.",
               "Machined to a tolerance nobody on the old projects could hold."],
    "coil": ["Copper wound by hand round a scrap core. Expect it to wear.", "Factory-wound, in phase for twice as long.", "Large, symmetrical, and very quiet. Too quiet."],
    "regulator": ["Keeps the power roughly steady. Roughly.", "Industrial regulation; the sparks are mostly gone.", "Holds the draw to within a hair. Burns a Reality Fragment to do it."],
    "computer": ["A green-screen terminal patched into the coils. Runs the machine.", "Twin amber CRTs, gauges, calibration readouts. Runs the machine.",
                 "A precise blue diagnostic display. Runs the machine."],
    "core": ["An experimental energy containment device. Its output appears to fluctuate according to unknown dimensional conditions.",
             "A containment core with its worst habits trained out of it.",
             "A highly sophisticated containment component capable of maintaining a precisely controlled dimensional displacement."],
    "control": ["Switches, buttons and a lot of tape.", "A proper control desk, with comparators where the guesswork used to be.", "Precision controls. Everything you press does exactly one thing."],
    "generator": ["Burns coal and charcoal into power.", "Burns coal, coal blocks and lava.", "Burns coal, coal blocks, lava and, somehow, Almond Water."],
    "cable": ["Copper in wool. Joins a generator to the regulator.", "Copper in rubber. Joins a generator to the regulator.", "Shielded in anomalous alloy. Joins a generator to the regulator."],
}

pickaxe = json.load(open(D + "minecraft/tags/block/mineable/pickaxe.json"))


def drops_self(name):
    w(D + f"backrooms/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [
        {"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"backrooms:{name}"}], "condition": {"type": "minecraft:survives_explosion"}}]})
    if f"backrooms:{name}" not in pickaxe["values"]:
        pickaxe["values"].append(f"backrooms:{name}")


for t in (1, 2, 3):
    m = part_models(t)
    burnt = part_models(1, True) if t == 1 else None
    for i, p in enumerate(PARTS):
        name = f"rdd_{p}_{t}"
        if p == "casing":
            w(R + f"blockstates/{name}.json", {"variants": {"": {"model": m["casing"]}}})
            item_model = m["casing"]
        elif p == "generator":
            v = {}
            for f, y in ROT.items():
                for lit in ("false", "true"):
                    v[f"facing={f},lit={lit}"] = {"model": m["generator_lit" if lit == "true" else "generator"]} | ({"y": y} if y else {})
            w(R + f"blockstates/{name}.json", {"variants": v})
            item_model = m["generator"]
        elif p == "cable":
            mp = [{"apply": {"model": m["cable_core"]}}]
            for d, (x, y) in {"north": (0, 0), "south": (0, 180), "east": (0, 90), "west": (0, 270), "up": (270, 0), "down": (90, 0)}.items():
                mp.append({"when": {d: "true"}, "apply": {"model": m["cable_arm"]} | ({"x": x} if x else {}) | ({"y": y} if y else {}), "uvlock": False})
            w(R + f"blockstates/{name}.json", {"multipart": mp})
            item_model = m["cable_core"]
        elif t == 1 and p in ("coil", "regulator", "core"):
            v = {}
            for f, y in ROT.items():
                for wear in range(4):
                    v[f"facing={f},wear={wear}"] = {"model": (burnt if wear == 3 else m)[p]} | ({"y": y} if y else {})
            w(R + f"blockstates/{name}.json", {"variants": v})
            item_model = m[p]
        else:
            w(R + f"blockstates/{name}.json", {"variants": facing_variants(m[p])})
            item_model = m[p]
        w(R + f"models/item/{name}.json", {"parent": item_model, "display": scaled_display(1.0)})
        w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
        lang[f"block.backrooms.{name}"] = NAMES[t][i]
        lang[f"item.backrooms.rdd_part_{p}_{t}.desc"] = DESC[p][t - 1]
        drops_self(name)

# ----------------------------------------------------------------------------- the rift: one animated picture, cut into 5 x 7 pieces

FR, P = 16, 128


def corridor(rng, t):
    """A glimpse down a yellow corridor, shifting."""
    y, x = np.mgrid[0:P, 0:P].astype(float)
    cx = P / 2 + math.sin(t * 2 * math.pi) * 10
    cy = P * 0.52
    dx, dy = (x - cx) / (P / 2), (y - cy) / (P / 2)
    depth = np.maximum(np.abs(dx), np.abs(dy) * 1.25) + 1e-3
    img = np.zeros((P, P, 3))
    wall = np.abs(dx) >= np.abs(dy) * 1.25
    floor, ceil = (~wall) & (dy > 0), (~wall) & (dy < 0)
    stripes_ = ((1 / depth * 3 + t * 6) % 1 < 0.5)
    img[wall] = np.array([214, 196, 120])
    img[wall & stripes_] = np.array([196, 176, 100])
    img[floor] = np.array([176, 150, 96])
    img[ceil] = np.array([226, 222, 200])
    lights = ceil & ((1 / depth * 2 + t * 4) % 1 < 0.15) & (np.abs(dx) < 0.25)
    img[lights] = np.array([255, 255, 230])
    img *= (0.35 + 0.65 * np.clip(depth * 1.4, 0, 1))[..., None]                   # dark in the distance
    return img


def outside(rng, t):
    y, x = np.mgrid[0:P, 0:P].astype(float)
    img = np.zeros((P, P, 3))
    sky = np.array([120, 170, 230]) * (0.7 + 0.3 * (y / P))[..., None]
    img[:] = sky
    hill = P * 0.62 + np.sin(x / 13 + t * 6) * 6 + np.sin(x / 5) * 2
    img[y > hill] = np.array([88, 150, 70])
    sun = np.hypot(x - P * 0.75, y - P * 0.25) < 9
    img[sun] = np.array([255, 245, 200])
    return img


def rift_frames(view, seed):
    rng = np.random.default_rng(seed)
    out = np.zeros((P * FR, P, 4), np.uint8)
    for f in range(FR):
        t = f / FR
        img = view(rng, t)
        # warp: rows slide sideways in a slow wave, and now and then a band tears
        y = np.arange(P)
        shift = (np.sin(y / 9 + t * 2 * math.pi) * 4 + np.sin(y / 3.7 + t * 6 * math.pi) * 1.5).astype(int)
        if rng.random() < 0.35:
            b0 = rng.integers(0, P - 10)
            shift[b0:b0 + rng.integers(3, 10)] += rng.integers(-18, 18)
        img = np.stack([np.roll(img[r], shift[r], axis=0) for r in range(P)])
        # tinted yellow, washed with static, scanlined, glowing at the edges
        tint = np.array([255, 226, 120])
        img = img * 0.7 + tint * 0.3
        img += (rng.random((P, P, 1)) - 0.5) * 50
        img[::2] *= 0.82
        if rng.random() < 0.2:
            img = img * 0.4 + tint * 0.6                                            # a flicker: the glimpse washes out
        yy, xx = np.mgrid[0:P, 0:P]
        edge = np.minimum.reduce([xx, P - 1 - xx]) / (P * 0.12)
        alpha = np.clip(150 + 90 * (1 - np.clip(edge, 0, 1)) + (rng.random((P, P)) - 0.5) * 40, 120, 245)
        a = np.zeros((P, P, 4))
        a[..., :3] = np.clip(img, 0, 255)
        a[..., 3] = alpha
        out[f * P:(f + 1) * P] = a.astype(np.uint8)
    return out


for name, view in (("rdd_rift_in", corridor), ("rdd_rift_out", outside)):
    Image.fromarray(rift_frames(view, 7)).save(R + f"textures/block/{name}.png")
    w(R + f"textures/block/{name}.png.mcmeta", {"animation": {"frametime": 2, "interpolate": False}})

U = 16 / 7
variants = {}
for outward in ("false", "true"):
    tex = "backrooms:block/" + ("rdd_rift_out" if outward == "true" else "rdd_rift_in")
    for part in range(35):
        i, j = part // 7, part % 7
        uv = [round(U + i * U, 4), round((6 - j) * U, 4), round(U + (i + 1) * U, 4), round((7 - j) * U, 4)]
        mname = f"rdd_rift_{'out' if outward == 'true' else 'in'}_{part}"
        w(R + f"models/block/{mname}.json", {"ambientocclusion": False, "textures": {"t": tex, "particle": tex}, "elements": [
            {"from": [0, 0, 7.5], "to": [16, 16, 8.5], "shade_direction_override": "up", "light_emission": 12,
             "faces": {"north": {"uv": uv, "texture": "#t"}, "south": {"uv": [uv[2], uv[1], uv[0], uv[3]], "texture": "#t"}}}]})
        for axis, y in (("x", 0), ("z", 90)):
            variants[f"axis={axis},outward={outward},part={part}"] = {"model": f"backrooms:block/{mname}"} | ({"y": y} if y else {})
w(R + "blockstates/rdd_rift.json", {"variants": variants})
w(R + "models/item/rdd_rift.json", {"parent": "backrooms:block/rdd_rift_in_17"})
w(R + "items/rdd_rift.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/rdd_rift"}})
lang["block.backrooms.rdd_rift"] = "Displacement Rift"

# ----------------------------------------------------------------------------- research pieces

S, c = tier_sheet(1)
RS = Sheet("rdd_research", grid=4, px=32)
r_metal = RS.cell("metal", solid((120, 124, 128), 8, 0.2))
r_dark = RS.cell("dark", solid((40, 44, 46), 5, 0.1))


def papers(f, rng, p):
    a = solid((40, 44, 46), 5, 0.1)(f, rng, p)
    for _ in range(5):
        x, y = rng.integers(2, p - 12, 2)
        a[y:y + 10, x:x + 8, :3] = (226, 222, 204)
        for rr in range(y + 2, y + 9, 2):
            a[rr, x + 1:x + 7, :3] = (90, 90, 96)
    return a


r_papers = RS.cell("papers", papers)
r_green = RS.cell("green", screen((76, 255, 106), (8, 20, 10), 1))
r_blue = RS.cell("blue", screen((143, 211, 255), (6, 14, 26), 3))
r_glass = RS.cell("glass", solid((150, 200, 190), 8, 0.2))
r_frag = RS.cell("frag", glow((200, 140, 255)))
r_empty = RS.cell("empty", solid((60, 50, 70), 6, 0.2))
r_beige = RS.cell("beige", solid((206, 196, 160), 8, 0.15))
r_hazard = RS.cell("hazard", stripes((222, 186, 40), (40, 42, 46), 8))
RS.save()

legs = [box((x, 0, z), (x + 2, 12, z + 2), r_metal) for x in (1, 13) for z in (1, 13)]
bench = {}
for searched in (False, True):
    els = [box((0, 12, 0), (16, 14, 16), faces(r_metal, r_metal, r_papers if not searched else r_dark))] + legs + [box((2, 4, 2), (14, 5, 14), r_metal)]
    if not searched:
        els += [box((10, 14, 3), (12, 17, 5), r_glass), box((3, 14, 9), (7, 15, 13), r_beige)]
    els += [box((1, 14, 10), (5, 15, 14), r_dark)]
    bench[searched] = model("rdd_lab_bench" + ("_searched" if searched else ""), RS, els)
v = {}
for f, y in ROT.items():
    for t in (1, 2, 3):
        for s in ("false", "true"):
            v[f"facing={f},searched={s},tier={t}"] = {"model": bench[s == "true"]} | ({"y": y} if y else {})
w(R + "blockstates/rdd_lab_bench.json", {"variants": v})
term = model("rdd_terminal", RS, [box((1, 0, 4), (15, 3, 14), r_beige), box((2, 3, 3), (14, 14, 15), faces(r_beige, r_beige)),
                                  box((3, 5, 2.2), (13, 13, 3), r_green, light=10), box((2, 0, 0), (14, 2, 3), r_dark)])
v = {}
for f, y in ROT.items():
    for d in range(16):
        v[f"doc={d},facing={f}"] = {"model": term} | ({"y": y} if y else {})
w(R + "blockstates/rdd_terminal.json", {"variants": v})
rc = model("rdd_research_computer", RS, [box((0, 0, 2), (16, 9, 16), faces(r_metal, r_metal, r_dark)), box((1, 9, 6), (15, 16, 15), faces(r_blue, r_metal), light=10),
                                         box((2, 8, 2), (14, 9.5, 5), r_hazard), box((3, 2, 1.2), (13, 7, 2), r_papers)])
w(R + "blockstates/rdd_research_computer.json", {"variants": facing_variants(rc)})
cont = {}
for ch in range(4):
    els = [box((1, 0, 1), (15, 2, 15), r_metal), box((1, 14, 1), (15, 16, 15), r_metal)] + [box((x, 2, z), (x + 1.5, 14, z + 1.5), r_metal) for x in (1, 13.5) for z in (1, 13.5)]
    els += [box((2.5, 2, 2.5), (13.5, 14, 13.5), r_glass)]
    for k in range(ch):
        els += [box((5 + k * 2.5, 4 + k * 2.5, 6), (7.5 + k * 2.5, 8 + k * 2.5, 9), r_frag, light=12)]
    if ch == 0:
        els += [box((6, 2, 6), (10, 3, 10), r_empty)]
    cont[ch] = model(f"rdd_containment_unit_{ch}", RS, els)
v = {}
for f, y in ROT.items():
    for ch in range(4):
        v[f"charges={ch},facing={f}"] = {"model": cont[ch]} | ({"y": y} if y else {})
w(R + "blockstates/rdd_containment_unit.json", {"variants": v})
for name, mm, title in (("rdd_lab_bench", bench[False], "Laboratory Bench"), ("rdd_terminal", term, "Research Terminal"),
                        ("rdd_research_computer", rc, "Research Computer"), ("rdd_containment_unit", cont[3], "Containment Unit")):
    w(R + f"models/item/{name}.json", {"parent": mm, "display": scaled_display(1.0)})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    lang[f"block.backrooms.{name}"] = title
lang["item.backrooms.rdd_part_lab_bench.desc"] = "Somebody's workbench, left in a hurry."
lang["item.backrooms.rdd_part_terminal.desc"] = "Still logged in."
lang["item.backrooms.rdd_part_research_computer.desc"] = "Use a schematic on it, and stay close while it reads."
lang["item.backrooms.rdd_part_containment_unit.desc"] = "Holds Reality Fragments."
drops_self("rdd_research_computer")
# the old lab bench model from make_level0v2.py is replaced
for old in ("models/block/rdd_lab_bench.json",):
    pass

# ----------------------------------------------------------------------------- items


def icon(name, draw):
    rng = np.random.default_rng(abs(hash(name)) % 2**32)
    a = np.zeros((16, 16, 4), np.uint8)
    draw(a, rng)
    Image.fromarray(a).save(R + f"textures/item/{name}.png")
    w(R + f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"backrooms:item/{name}"}})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})


def ingot(col, hi):
    def d(a, rng):
        for yy in range(5, 12):
            x0 = 2 + (11 - yy) // 2
            a[yy, x0:x0 + 10] = (*col, 255)
        a[5, 4:12] = (*hi, 255)
        a[6, 3:11] = (*hi, 255)
        a[11, 2:12] = (*[int(v * 0.6) for v in col], 255)
    return d


def board(col, trace):
    def d(a, rng):
        a[3:13, 2:14] = (*col, 255)
        for _ in range(7):
            yy, xx = rng.integers(4, 12), rng.integers(3, 12)
            a[yy, xx:xx + 3] = (*trace, 255)
        a[5:7, 6:9] = (30, 30, 30, 255)
        a[9:11, 9:12] = (30, 30, 30, 255)
    return d


def blob(col, dark):
    def d(a, rng):
        y, x = np.mgrid[0:16, 0:16]
        m = np.hypot(x - 7.5, (y - 7.5) * 1.2) < 5.5
        a[m] = (*col, 255)
        a[(np.hypot(x - 6, y - 6) < 2)] = (*[min(255, v + 50) for v in col], 255)
        a[m & (y > 10)] = (*dark, 255)
    return d


def shard(col, hi):
    def d(a, rng):
        pts = [(8, 1), (12, 7), (9, 14), (5, 10), (4, 5)]
        y, x = np.mgrid[0:16, 0:16]
        from matplotlib.path import Path as MP
        inside = MP(pts).contains_points(np.c_[x.ravel(), y.ravel()]).reshape(16, 16)
        a[inside] = (*col, 255)
        a[(np.abs(x - y * 0.4 - 4) < 1) & inside] = (*hi, 255)
    return d


def paper(col, ink, seal=None):
    def d(a, rng):
        a[2:14, 3:13] = (*col, 255)
        for yy in range(4, 12, 2):
            a[yy, 4:4 + rng.integers(4, 9)] = (*ink, 255)
        if seal:
            a[10:13, 9:12] = (*seal, 255)
    return d


def module(col):
    def d(a, rng):
        a[3:13, 3:13] = (70, 74, 80, 255)
        a[4:12, 4:12] = (40, 42, 46, 255)
        a[6:10, 6:10] = (*col, 255)
        for xx in range(4, 12, 2):
            a[13, xx] = (200, 170, 60, 255)
    return d


try:
    import matplotlib  # noqa
    has_mpl = True
except ImportError:
    has_mpl = False

items = [("reinforced_alloy", ingot((150, 140, 132), (200, 192, 186)), "Reinforced Alloy", "Iron and copper, worked together into something that doesn't buckle."),
         ("circuit_board", board((40, 110, 50), (210, 170, 60)), "Circuit Board", "Etched copper on green board. Hand-soldered."),
         ("rubber", blob((50, 50, 44), (30, 30, 26)), "Rubber", "Kelp and slime, cured. It insulates well and smells worse."),
         ("advanced_circuit", board((30, 40, 90), (140, 210, 255)), "Advanced Circuit", "Dense, gold-traced, and fussy about static."),
         ("anomalous_alloy", ingot((120, 90, 150), (190, 160, 230)), "Anomalous Alloy", "It is very slightly warmer than the room, always."),
         ("reality_fragment", shard((200, 140, 255), (250, 230, 255)) if has_mpl else blob((200, 140, 255), (150, 90, 210)), "Reality Fragment",
          "A sliver of somewhere else. It weighs slightly more when nobody is holding it."),
         ("rdd_document", paper((226, 222, 204), (90, 90, 96)), "Research Paper", "Found on a lab bench. Right-click to read."),
         ("rdd_schematic_1", paper((200, 220, 240), (40, 70, 140), (76, 200, 106)), "Schematic: Rudimentary Displacement Assembly",
          "Analyse it in a research computer to unlock the rudimentary parts."),
         ("rdd_schematic_2", paper((200, 220, 240), (40, 70, 140), (255, 179, 71)), "Schematic: Intermediate Displacement Assembly",
          "Analyse it in a research computer to unlock the intermediate parts."),
         ("rdd_schematic_3", paper((200, 220, 240), (40, 70, 140), (143, 211, 255)), "Schematic: Advanced Displacement Assembly",
          "Analyse it in a research computer to unlock the advanced parts."),
         ("rdd_module_speed", module((255, 220, 80)), "Upgrade Module: Activation Speed", "Fit to a machine's computer: activation takes a quarter less time."),
         ("rdd_module_duration", module((120, 220, 120)), "Upgrade Module: Rift Duration", "Fit to a machine's computer: the rift holds half as long again."),
         ("rdd_module_efficiency", module((120, 180, 255)), "Upgrade Module: Power Efficiency", "Fit to a machine's computer: it draws a quarter less power."),
         ("rdd_module_reliability", module((255, 140, 120)), "Upgrade Module: Reliability", "Fit to a machine's computer: half the chance of a malfunction.")]
for name, draw, title, desc in items:
    icon(name, draw)
    lang[f"item.backrooms.{name}"] = title
    lang[f"item.backrooms.{name}.desc"] = desc

# ----------------------------------------------------------------------------- recipes (the brief's, with nether stars as Reality Fragments and echo shards as Anomalous Alloy)

RD = D + "backrooms/recipe/"


def shaped(name, pattern, key, result, count=1):
    w(RD + name + ".json", {"type": "minecraft:crafting_shaped", "category": "redstone", "pattern": pattern,
                            "key": {k: v for k, v in key.items()}, "result": {"id": result, "count": count}})


def shapeless(name, ings, result, count=1):
    w(RD + name + ".json", {"type": "minecraft:crafting_shapeless", "category": "redstone", "ingredients": ings, "result": {"id": result, "count": count}})


M = "minecraft:"
B = "backrooms:"
I, C, RS_, G = M + "iron_ingot", M + "copper_ingot", M + "redstone", M + "gold_ingot"
RA, CB, RU, AC, AA, RF = B + "reinforced_alloy", B + "circuit_board", B + "rubber", B + "advanced_circuit", B + "anomalous_alloy", B + "reality_fragment"
# materials
shapeless("reinforced_alloy", [I, I, C, C], RA, 2)
shaped("circuit_board", ["CRC", "DGD"], {"C": C, "R": RS_, "D": M + "green_dye", "G": G}, CB, 2)
shapeless("rubber", [M + "dried_kelp", M + "dried_kelp", M + "slime_ball"], RU, 4)
shaped("advanced_circuit", ["QGQ", "BDB", "QLQ"], {"Q": M + "quartz", "G": G, "B": CB, "D": M + "diamond", "L": M + "glowstone_dust"}, AC, 2)
shapeless("anomalous_alloy", [RA, RA, RA, RA, M + "amethyst_block", M + "ender_pearl"], AA, 2)
# tier 1
shaped("rdd_casing_1", ["ICI", "C C", "ICI"], {"I": I, "C": C}, B + "rdd_casing_1", 8)
shaped("rdd_coil_1", ["CIC", "CRC", " I "], {"C": C, "I": I, "R": RS_}, B + "rdd_coil_1")
shaped("rdd_regulator_1", ["IRI", "CIC", " R "], {"I": I, "C": C, "R": RS_}, B + "rdd_regulator_1")
shaped("rdd_computer_1", ["IGI", "RPR", " I "], {"I": I, "G": M + "glass_pane", "R": RS_, "P": M + "paper"}, B + "rdd_computer_1")
shaped("rdd_core_1", ["ARA", "AXA", " R "], {"A": M + "amethyst_shard", "R": RS_, "X": M + "amethyst_block"}, B + "rdd_core_1")
shaped("rdd_control_1", ["BIB", "RIR", "I I"], {"B": "#minecraft:buttons", "I": I, "R": RS_}, B + "rdd_control_1")
shaped("rdd_generator_1", ["III", "CFC", "IRI"], {"I": I, "C": C, "F": M + "furnace", "R": M + "redstone_block"}, B + "rdd_generator_1")
shaped("rdd_cable_1", ["CW", "WC"], {"C": C, "W": "#minecraft:wool"}, B + "rdd_cable_1", 4)
# tier 2
shaped("rdd_casing_2", ["RIR", "I I", "RIR"], {"R": RA, "I": I}, B + "rdd_casing_2", 8)
shaped("rdd_coil_2", ["CBC", "RCR", "CB "], {"C": C, "B": CB, "R": RA}, B + "rdd_coil_2")
shaped("rdd_regulator_2", ["RXR", "BRB", " X "], {"R": RA, "X": M + "redstone_block", "B": CB}, B + "rdd_regulator_2")
shaped("rdd_computer_2", ["GBG", "AKB"], {"G": M + "glass", "B": CB, "A": M + "amethyst_block", "K": B + "rdd_computer_1"}, B + "rdd_computer_2")
shaped("rdd_core_2", ["XAX", "XUX", " A "], {"X": AA, "A": M + "amethyst_block", "U": B + "rdd_core_1"}, B + "rdd_core_2")
shaped("rdd_control_2", ["KRK", "BRB", " R "], {"K": M + "comparator", "R": RA, "B": CB}, B + "rdd_control_2")
shaped("rdd_generator_2", ["RCR", "RGR", " C "], {"R": RA, "C": M + "copper_block", "G": B + "rdd_generator_1"}, B + "rdd_generator_2")
shaped("rdd_cable_2", ["UCU", "CR "], {"U": RU, "C": M + "copper_block", "R": RS_}, B + "rdd_cable_2", 4)
# tier 3
shaped("rdd_casing_3", ["QXQ", "I I", "QXQ"], {"Q": M + "quartz_block", "X": AA, "I": I}, B + "rdd_casing_3", 8)
shaped("rdd_coil_3", ["XAX", "CXC", "XA "], {"X": AA, "A": AC, "C": M + "copper_block"}, B + "rdd_coil_3")
shaped("rdd_regulator_3", ["XAX", "AFX"], {"X": AA, "A": AC, "F": RF}, B + "rdd_regulator_3")
shaped("rdd_computer_3", ["ADA", "AKA", " D "], {"A": AC, "D": M + "diamond_block", "K": B + "rdd_computer_2"}, B + "rdd_computer_3")
shaped("rdd_core_3", ["FFF", "FKF", " F "], {"F": RF, "K": B + "rdd_core_2"}, B + "rdd_core_3")
shaped("rdd_control_3", ["XKX", "AXA", "XK "], {"X": AA, "K": M + "comparator", "A": AC}, B + "rdd_control_3")
shaped("rdd_generator_3", ["XFX", "XGX", " F "], {"X": AA, "F": RF, "G": B + "rdd_generator_2"}, B + "rdd_generator_3")
shaped("rdd_cable_3", ["XAX", "AC "], {"X": AA, "A": AC, "C": M + "copper_block"}, B + "rdd_cable_3", 4)
# the research computer, and the upgrade modules
shaped("rdd_research_computer", ["IGI", "RBR", "III"], {"I": I, "G": M + "glass_pane", "R": RS_, "B": M + "book"}, B + "rdd_research_computer")
for kind, extra in (("speed", M + "sugar"), ("duration", M + "clock"), ("efficiency", M + "gold_block"), ("reliability", M + "comparator")):
    shapeless(f"rdd_module_{kind}", [CB, CB, RA, extra], B + f"rdd_module_{kind}")
# the old electromagnetic block's recipe goes: the device replaces it (rifts already made keep working)
em = RD + "electromagnetic_sensitive_block.json"
if os.path.exists(em):
    os.remove(em)

w(D + "minecraft/tags/block/mineable/pickaxe.json", pickaxe)

# ----------------------------------------------------------------------------- words

L = {
    "repaired": "%s mended.", "fuel_refused": "This generator won't burn that (%s).", "fuel_full": "The generator is full.",
    "generator_status": "Power %s / %s, %s waiting in fuel", "bench_empty": "Nothing else on this bench.",
    "found_schematic": "You find a schematic among the papers.", "found_paper": "You find some papers.",
    "research_level": "Research completed: tier %s of 3.", "containment_empty": "The unit is empty.",
    "already_researched": "You've already researched %s.", "research_needs": "You need to research %s first.",
    "analysing": "Analysing the schematic... stay close.", "analysing_pct": "Analysing... %s%%", "analysis_interrupted": "Analysis interrupted.",
    "research_complete": "Research complete: you can now build %s parts.", "tier.1": "Rudimentary", "tier.2": "Intermediate", "tier.3": "Advanced",
    "locked": "You haven't researched %s technology yet.",
    "part.casing": "frame casing", "part.coil": "displacement coil", "part.regulator": "power regulator", "part.computer": "computer interface",
    "part.core": "reality core", "part.control": "control assembly", "part.generator": "generator", "part.cable": "insulated cable",
    "err.no_frame": "No frame found. Build a %s x %s frame of casing (coils in the corners, the core top centre) within %s blocks of this computer.",
    "err.blocked": "The opening is blocked at %s, %s, %s.", "err.missing": "Needs a %s at %s, %s, %s.",
    "err.too_far": "The %s must be within %s blocks of the frame.", "err.no_regulator": "No power regulator touching the frame.",
    "err.no_generator": "No generator connected to the regulator (by cable or directly).",
    "err.mixed": "Some parts are two generations apart and won't work together.", "err.burnt": "%s at %s, %s, %s has burnt out. Mend it with an iron ingot.",
    "err.no_destination": "Level 0 isn't there to connect to.", "err.no_room": "No safe place on the other side to open into.",
    "travel_in": "Through the rift: humming, carpet, yellow. It holds for %s more seconds.",
    "travel_out": "Back through: air, and sky. The rift holds for %s more seconds.",
    "modules_full": "Two modules is all it takes.", "module_already": "That module is already fitted.", "module_fitted": "Fitted: %s.",
    "incompatible": "Dimensional displacement unavailable. Current environment is incompatible.", "shocked": "The frame bites!",
    "status.idle": "Ready.", "status.running": "Running.", "status.open": "Rift open.", "status.failed": "Last run failed. See the log.",
    "status.emergency": "Emergency shutdown.", "status.invalid": "Structure incomplete.", "status.overheated": "Overheated. Let it cool.",
    "status.incompatible": "Incompatible environment.", "status.too_hot": "Too hot to start. Let it cool.", "status.no_power": "Not enough power. Fuel the generator.",
    "log.emergency": "emergency shutdown", "log.broken": "aborted: structure compromised", "log.power": "power failure, machine shut down",
    "log.overheat": "overheated, shut down", "log.sync": "coil synchronisation failed", "log.core": "core instability, activation aborted",
    "log.opened": "rift open to %s at %s, %s, %s for %ss", "log.early": "rift collapsed early", "log.closed": "rift closed on schedule",
    "log.burnt": "%s burnt out", "log.worn": "%s showing wear", "log.interference": "dimensional interference",
    "screen.title": "Reality Displacement Device", "screen.activate": "Activate", "screen.shutdown": "Emergency Stop",
    "screen.head.1": "RDD-1 TERMINAL v0.3", "screen.head.2": "RDD-2 INDUSTRIAL CONTROL", "screen.head.3": "RDD-3 DIAGNOSTIC SUITE",
    "screen.invalid": "STRUCTURE CHECK FAILED", "screen.power": "POWER", "screen.stability": "STABILITY", "screen.sync": "COIL SYNC",
    "screen.heat": "HEAT", "screen.progress": "ACTIVATION", "screen.dest": "DESTINATION: %s", "screen.rift_left": "RIFT CLOSES IN %s:%s",
    "screen.timings": "ACTIVATION %ss / RIFT %ss", "screen.modules": "MODULES: %s", "screen.log": "EXPERIMENT LOG",
    "stage.0": "Idle", "stage.1": "Stage 1: initialisation", "stage.2": "Stage 2: coil synchronisation", "stage.3": "Stage 3: dimensional instability",
    "stage.4": "Stage 4: rift formation", "stage.5": "Stage 5: rift open",
    "module.SPEED": "speed", "module.DURATION": "duration", "module.EFFICIENCY": "efficiency", "module.RELIABILITY": "reliability",
}
for k, v in L.items():
    lang[f"rdd.backrooms.{k}"] = v
w(R + "lang/en_us.json", lang)
print("rdd assets done")
