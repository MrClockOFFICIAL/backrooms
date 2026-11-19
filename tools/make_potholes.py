#!/usr/bin/env python3
"""The Potholes: concrete and asphalt textures (all original), the sodium lamps, the manhole
cover and the Potholes Generator, with their models, blockstates, items, names and tags.

    python3 tools/make_potholes.py
"""
import json
import os

import numpy as np
from PIL import Image

R = "src/main/resources/assets/backrooms/"
B = R + "textures/block/"
N = 128
rng = np.random.default_rng(2077)


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as fh:
        json.dump(obj, fh, indent=1)


def save(a, name):
    os.makedirs(B, exist_ok=True)
    a = np.clip(a, 0, 255).astype(np.uint8)
    Image.fromarray(a, "RGBA" if a.shape[2] == 4 else "RGB").save(B + name + ".png")


def noise(scale, octaves=4, n=N):
    """Tileable fractal value noise in [0, 1]."""
    out = np.zeros((n, n))
    amp, tot = 1.0, 0.0
    for o in range(octaves):
        c = max(2, int(n / scale * 2 ** o))
        g = rng.random((c, c))
        # tile: sample a periodic grid with bilinear interpolation
        xs = np.arange(n) * c / n
        i0 = np.floor(xs).astype(int) % c
        i1 = (i0 + 1) % c
        f = xs - np.floor(xs)
        f = f * f * (3 - 2 * f)
        rows = g[i0][:, i0] * (1 - f)[None, :] + g[i0][:, i1] * f[None, :]
        rows2 = g[i1][:, i0] * (1 - f)[None, :] + g[i1][:, i1] * f[None, :]
        out += amp * (rows * (1 - f)[:, None] + rows2 * f[:, None])
        tot += amp
        amp *= 0.5
    out /= tot
    return (out - out.min()) / (out.max() - out.min() + 1e-9)


def base(col, var=0.08):
    a = np.ones((N, N, 3)) * np.array(col, float)
    a *= (0.92 + noise(24) * 0.16)[..., None]
    a *= (1 + (rng.random((N, N)) - 0.5) * var)[..., None]
    return a


def aggregate(a, density=0.18, light=(150, 146, 138), dark=(28, 28, 30)):
    """Asphalt: stones of aggregate in the binder, light and dark, a pixel or two each."""
    m = rng.random((N, N))
    lit = m < density * 0.45
    dk = (m > 1 - density * 0.55)
    a[lit] = a[lit] * 0.35 + np.array(light) * 0.65 * (0.8 + rng.random((lit.sum(), 1)) * 0.4)
    a[dk] = a[dk] * 0.5 + np.array(dark) * 0.5
    big = rng.random((N, N)) < 0.006                       # a few bigger stones
    for y, x in zip(*np.nonzero(big)):
        c = np.array(light) * (0.7 + rng.random() * 0.4)
        a[y:y + 2, x:x + 2] = a[y:y + 2, x:x + 2] * 0.3 + c * 0.7
    return a


def crack(a, n=3, dark=0.35, branch=0.25):
    """Meandering cracks, with branches; they wrap round the edges so the texture tiles."""
    for _ in range(n):
        x, y = rng.random() * N, rng.random() * N
        ang = rng.random() * 2 * np.pi
        for step in range(int(N * (0.5 + rng.random()))):
            ang += (rng.random() - 0.5) * 0.7
            x, y = (x + np.cos(ang)) % N, (y + np.sin(ang)) % N
            a[int(y), int(x)] *= dark
            a[int(y), (int(x) + 1) % N] *= 0.75
            if rng.random() < branch / 30:
                bx, by, ba = x, y, ang + (rng.random() - 0.5) * 2.4
                for _ in range(rng.integers(6, 24)):
                    ba += (rng.random() - 0.5) * 0.8
                    bx, by = (bx + np.cos(ba)) % N, (by + np.sin(ba)) % N
                    a[int(by), int(bx)] *= dark + 0.15
    return a


def stains(a, k=3, col=(20, 18, 16), strength=0.45, scale=30):
    s = np.clip((noise(scale) - 0.6) / 0.3, 0, 1)
    for _ in range(k - 1):
        s = np.maximum(s, np.clip((noise(scale) - 0.65) / 0.3, 0, 1))
    return a * (1 - s[..., None] * strength) + np.array(col) * s[..., None] * strength


# ------------------------------------------------------------------ asphalt
ASPH = (52, 52, 54)
asphalt = aggregate(base(ASPH))
save(asphalt, "potholes_asphalt")

cracked = aggregate(base(ASPH))
cracked = crack(cracked, 5, branch=0.6)
save(cracked, "potholes_asphalt_cracked")

# alligator cracking: a net of small cracked cells
gator = aggregate(base((58, 57, 58)))
cells = rng.random((N, N))
pts = rng.random((60, 2)) * N
yy, xx = np.mgrid[0:N, 0:N]
d1 = np.full((N, N), 1e9); d2 = np.full((N, N), 1e9)
for px, py in pts:
    for ox in (-N, 0, N):
        for oy in (-N, 0, N):
            d = np.hypot(xx - px - ox, yy - py - oy)
            d2 = np.where(d < d1, d1, np.minimum(d2, d))
            d1 = np.minimum(d1, d)
edge = (d2 - d1) < 1.4
gator[edge] *= 0.35
save(gator, "potholes_asphalt_gator")

patched = aggregate(base((34, 34, 36)), density=0.08)       # a fresher, blacker patch, its edge sealed with tar
patched[:2, :] *= 0.6; patched[-2:, :] *= 0.6; patched[:, :2] *= 0.6; patched[:, -2:] *= 0.6
patched = stains(patched, 2, (12, 12, 12), 0.35)
save(patched, "potholes_asphalt_patched")

worn = aggregate(base((86, 84, 80)), density=0.3, light=(170, 164, 150))   # bleached, the binder worn off the stones
worn = stains(worn, 2, (60, 58, 54), 0.3)
save(worn, "potholes_asphalt_worn")

# a road line: faded yellow paint across asphalt, chipped
line = aggregate(base(ASPH))
paint = np.zeros((N, N), bool)
paint[:, 44:84] = True
paint &= noise(6, 2) > 0.28
line[paint] = line[paint] * 0.3 + np.array([196, 164, 62]) * 0.7 * (0.75 + noise(10)[paint][:, None] * 0.35)
save(line, "potholes_asphalt_line")

# ------------------------------------------------------------------ concrete
CON = (150, 148, 142)
slab = base(CON, 0.1)
slab = stains(slab, 2, (110, 104, 96), 0.25, 40)
pores = rng.random((N, N)) < 0.03
slab[pores] *= 0.75
slab[0:2, :] = slab[0:2, :] * 0.45                    # expansion joints at the edges
slab[:, 0:2] = slab[:, 0:2] * 0.45
save(slab, "potholes_concrete")

ccrack = slab.copy()
ccrack = crack(ccrack, 4, 0.45, 0.4)
save(ccrack, "potholes_concrete_cracked")

oily = slab.copy()
oily = stains(oily, 3, (40, 36, 34), 0.6, 26)
save(oily, "potholes_concrete_stained")

rough = base((128, 126, 120), 0.14)                    # broken concrete subbase, exposed in the holes
rough = aggregate(rough, 0.25, (176, 170, 160), (70, 68, 64))
save(rough, "potholes_subbase")

gravel = np.zeros((N, N, 3))                           # crushed stone road base
gravel[:] = (98, 94, 88)
for _ in range(900):
    x, y, r = rng.integers(0, N), rng.integers(0, N), rng.integers(1, 4)
    c = np.array([110, 106, 100]) * (0.6 + rng.random() * 0.7)
    gravel[max(0, y - r):y + r, max(0, x - r):x + r] = c
    gravel[min(N - 1, y + r - 1), max(0, x - r):x + r] *= 0.6
save(gravel, "potholes_gravel")

rubble = aggregate(base((64, 62, 60)), 0.3)            # the bottom of a pothole: broken asphalt, grit and muck
for _ in range(40):
    x, y, s = rng.integers(0, N - 12), rng.integers(0, N - 12), rng.integers(4, 12)
    rubble[y:y + s, x:x + s] = aggregate(base(ASPH), 0.15)[y:y + s, x:x + s] * (0.8 + rng.random() * 0.3)
    rubble[y + s - 1, x:x + s] *= 0.4
rubble = stains(rubble, 2, (34, 30, 22), 0.5)
save(rubble, "potholes_rubble")

pillar = base((136, 134, 128), 0.08)                   # board-formed: the grain of the planks it was cast in
for x in range(0, N, 16):
    pillar[:, x] *= 0.7
pillar *= (1 + np.sin(np.arange(N) / 1.7)[None, :] * 0.03 + (noise(8, 2) - 0.5) * 0.06)[..., None]
pillar = stains(pillar, 2, (90, 84, 74), 0.3, 50)
save(pillar, "potholes_pillar")

roof = base((92, 90, 86), 0.1)                         # the roof: dark, with rust bleeding from the rebar
roof = stains(roof, 3, (110, 62, 30), 0.35, 30)
for y in range(0, N, 32):
    roof[y:y + 1, :] *= 0.6
save(roof, "potholes_roof")

# ------------------------------------------------------------------ the obelisks
obel = np.ones((N, N, 3)) * np.array([30, 30, 34], float)          # near-black, faintly glossy, veined
v = noise(20, 5)
veins = np.abs(np.sin(v * 18)) < 0.08
obel *= (0.85 + noise(30) * 0.3)[..., None]
obel[veins] = obel[veins] * 0.4 + np.array([92, 92, 104]) * 0.6
obel[:, :] += (np.linspace(10, -6, N))[:, None, None]
save(obel, "potholes_obelisk")
inner = np.ones((N, N, 3)) * np.array([58, 56, 60], float)          # inside: dull, chiselled courses
inner *= (0.88 + noise(16) * 0.24)[..., None]
for y in range(0, N, 32):
    inner[y:y + 2, :] *= 0.55
for y0 in range(0, N, 32):
    off = 0 if (y0 // 32) % 2 == 0 else 32
    for x in range(off, N, 64):
        inner[y0:y0 + 32, x:x + 2] *= 0.55
save(inner, "potholes_obelisk_inner")

# ------------------------------------------------------------------ lamps, the manhole, the generator
lamp = np.ones((N, N, 3)) * np.array([255, 170, 70], float)          # sodium: deep orange, hot in the middle
yy, xx = np.mgrid[0:N, 0:N]
d = np.hypot(xx - N / 2, yy - N / 2) / (N / 2)
lamp *= (1.05 - d[..., None] * 0.35)
lamp[(xx < 8) | (xx > N - 9) | (yy < 8) | (yy > N - 9)] = (40, 40, 42)
save(lamp, "potholes_lamp")

man = np.ones((N, N, 4)) * np.array([62, 58, 54, 0], float)           # a cast-iron manhole cover, round, its grip pattern raised
d = np.hypot(xx - N / 2 + 0.5, yy - N / 2 + 0.5)
disc = d < N / 2 - 2
man[disc, 3] = 255
man[disc, :3] *= (0.9 + noise(10)[disc] * 0.25)[:, None]
grid = (((xx // 8) + (yy // 8)) % 2 == 0) & (d < N / 2 - 14)
man[grid & disc, :3] *= 1.25
ring = disc & (d > N / 2 - 10)
man[ring, :3] *= 0.75
man[disc & (np.abs(d - (N / 2 - 14)) < 1.2), :3] *= 0.5
rust = disc & (noise(8) > 0.72)
man[rust, :3] = man[rust, :3] * 0.5 + np.array([120, 64, 30]) * 0.5
save(man, "potholes_manhole")

gen = asphalt.copy()                                  # the generator: a chunk of road with a cracked, glowing hole in it
gd = np.hypot(xx - N / 2, yy - N / 2) + noise(8, 2) * 18
gen[gd < 34] = (14, 12, 12)
gen[(gd >= 34) & (gd < 40)] *= 0.4
glow = gd < 16
gen[glow] = np.array([255, 150, 60]) * (1 - gd[glow][:, None] / 20)
save(gen, "potholes_generator")

# ------------------------------------------------------------------ models and the rest
CUBES = ["potholes_asphalt", "potholes_asphalt_cracked", "potholes_asphalt_gator", "potholes_asphalt_patched",
         "potholes_asphalt_worn", "potholes_asphalt_line", "potholes_concrete", "potholes_concrete_cracked",
         "potholes_concrete_stained", "potholes_subbase", "potholes_gravel", "potholes_rubble", "potholes_pillar",
         "potholes_roof", "potholes_obelisk", "potholes_obelisk_inner", "potholes_lamp"]
for n in CUBES:
    w(R + f"models/block/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{n}"}})
    w(R + f"blockstates/{n}.json", {"variants": {"": {"model": f"backrooms:block/{n}"}}})
    w(R + f"items/{n}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/{n}"}})
w(R + "models/block/potholes_generator.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {
    "top": "backrooms:block/potholes_generator", "bottom": "backrooms:block/potholes_subbase", "side": "backrooms:block/potholes_asphalt_cracked"}})
w(R + "blockstates/potholes_generator.json", {"variants": {"": {"model": "backrooms:block/potholes_generator"}}})
w(R + "items/potholes_generator.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/potholes_generator"}})
w(R + "models/block/potholes_manhole.json", {"parent": "minecraft:block/block", "textures": {
    "m": "backrooms:block/potholes_manhole", "particle": "backrooms:block/potholes_manhole"},
    "elements": [{"from": [0, 0, 0], "to": [16, 1, 16], "faces": {"up": {"texture": "#m"}, "down": {"texture": "#m"}}}]})
w(R + "blockstates/potholes_manhole.json", {"variants": {"": {"model": "backrooms:block/potholes_manhole"}}})
w(R + "models/item/potholes_manhole.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "backrooms:block/potholes_manhole"}})
w(R + "items/potholes_manhole.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/potholes_manhole"}})

NAMES = {
    "potholes_asphalt": "Asphalt", "potholes_asphalt_cracked": "Cracked Asphalt", "potholes_asphalt_gator": "Alligator-Cracked Asphalt",
    "potholes_asphalt_patched": "Patched Asphalt", "potholes_asphalt_worn": "Worn Asphalt", "potholes_asphalt_line": "Painted Asphalt",
    "potholes_concrete": "Pavement Concrete", "potholes_concrete_cracked": "Cracked Pavement Concrete",
    "potholes_concrete_stained": "Oil-Stained Pavement Concrete", "potholes_subbase": "Broken Concrete Subbase",
    "potholes_gravel": "Road Base Gravel", "potholes_rubble": "Pothole Rubble", "potholes_pillar": "Board-Formed Concrete",
    "potholes_roof": "Potholes Roof Concrete", "potholes_obelisk": "Obelisk Stone", "potholes_obelisk_inner": "Obelisk Masonry",
    "potholes_lamp": "Sodium Lamp", "potholes_generator": "Potholes Generator", "potholes_manhole": "Manhole",
}
lang = json.load(open(R + "lang/en_us.json"))
for k, v in NAMES.items():
    lang["block.backrooms." + k] = v
open(R + "lang/en_us.json", "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
for t in ("wither_immune.json", "dragon_immune.json"):
    p = "src/main/resources/data/minecraft/tags/block/" + t
    dd = json.load(open(p))
    for n in CUBES + ["potholes_manhole"]:
        if "backrooms:" + n not in dd["values"]:
            dd["values"].append("backrooms:" + n)
    open(p, "w").write(json.dumps(dd, indent=1))
print(len(CUBES) + 2, "potholes blocks written")


# ------------------------------------------------------------------ the metal ladder (inside the hollow obelisks)
def ladder_textures():
    M = 32
    yy2, xx2 = np.mgrid[0:M, 0:M]
    # the rails: galvanised steel, brushed lengthwise, scuffed, with a few rust blooms
    rail = np.ones((M, M, 3)) * np.array([150, 154, 158], float)
    rail *= (0.9 + rng.random((1, M)) * 0.2)[..., None]                    # brushing runs along the rail
    rail *= (1 + (rng.random((M, M)) - 0.5) * 0.08)[..., None]
    for _ in range(5):
        cx, cy, r = rng.integers(0, M), rng.integers(0, M), rng.integers(1, 4)
        m = np.hypot(xx2 - cx, yy2 - cy) < r
        rail[m] = rail[m] * 0.4 + np.array([128, 70, 34]) * 0.6
    rail[:, :2] *= 0.75; rail[:, -2:] *= 0.75                               # the edges catch less light
    Image.fromarray(np.clip(rail, 0, 255).astype(np.uint8), "RGB").save(B + "potholes_ladder.png")
    # the rungs: darker steel, knurled for grip, worn shiny in the middle where feet go
    rung = np.ones((M, M, 3)) * np.array([112, 116, 120], float)
    knurl = ((xx2 + yy2) % 4 == 0) | ((xx2 - yy2) % 4 == 0)
    rung[knurl] *= 0.7
    worn = np.abs(xx2 - M / 2) < 7
    rung[worn] = rung[worn] * 0.6 + np.array([186, 190, 194]) * 0.4
    Image.fromarray(np.clip(rung, 0, 255).astype(np.uint8), "RGB").save(B + "potholes_ladder_rung.png")


def ladder_model():
    def box(fr, to, tex, rot=None, faces=("north", "south", "east", "west", "up", "down")):
        e = {"from": fr, "to": to, "faces": {f: {"texture": tex} for f in faces}}
        if rot:
            e["rotation"] = rot
        return e
    els = []
    for x0 in (1.5, 12.5):                                           # the two rails
        els.append(box([x0, 0, 13], [x0 + 2, 16, 14.5], "#rail"))
    for y in (1.5, 5.5, 9.5, 13.5):                                  # four rungs a block, round bars (a square and the same turned 45°)
        els.append(box([3.5, y, 13.15], [12.5, y + 1.2, 14.35], "#rung", faces=("north", "south", "up", "down")))
        els.append(box([3.5, y, 13.15], [12.5, y + 1.2, 14.35], "#rung", {"angle": 45, "axis": "x", "origin": [8, y + 0.6, 13.75]},
                       faces=("north", "south", "up", "down")))
    for x0 in (1.5, 12.5):                                           # brackets standing the rails off the wall, bolted to plates
        for y in (3, 11):
            els.append(box([x0 + 0.5, y, 14.5], [x0 + 1.5, y + 1, 15.6], "#rail"))
            els.append(box([x0 - 0.5, y - 1, 15.6], [x0 + 2.5, y + 2, 16], "#rail", faces=("north", "east", "west", "up", "down")))
            for by in (y - 0.5, y + 1.0):
                els.append(box([x0 + 0.5, by, 15.3], [x0 + 1.5, by + 0.5, 15.6], "#rung", faces=("north", "east", "west", "up", "down")))
    w(R + "models/block/potholes_ladder.json", {"parent": "minecraft:block/block", "ambientocclusion": False,
                                               "textures": {"rail": "backrooms:block/potholes_ladder", "rung": "backrooms:block/potholes_ladder_rung",
                                                            "particle": "backrooms:block/potholes_ladder"}, "elements": els})
    w(R + "blockstates/potholes_ladder.json", {"variants": {f"facing={d}": ({"model": "backrooms:block/potholes_ladder", "y": y} if y else {"model": "backrooms:block/potholes_ladder"})
                                                           for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    w(R + "items/potholes_ladder.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/potholes_ladder"}})
    lang = json.load(open(R + "lang/en_us.json"))
    lang["block.backrooms.potholes_ladder"] = "Metal Ladder"
    open(R + "lang/en_us.json", "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
    p = "src/main/resources/data/minecraft/tags/block/climbable.json"
    w(p, {"replace": False, "values": ["backrooms:potholes_ladder"]})
    for t in ("wither_immune.json", "dragon_immune.json"):
        q = "src/main/resources/data/minecraft/tags/block/" + t
        dd = json.load(open(q))
        if "backrooms:potholes_ladder" not in dd["values"]:
            dd["values"].append("backrooms:potholes_ladder")
        open(q, "w").write(json.dumps(dd, indent=1))


ladder_textures()
ladder_model()
print("metal ladder written")
