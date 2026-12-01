#!/usr/bin/env python3
"""Everything the Fisher Mill looks like: textures, block models, blockstates, items,
names and tags. The graffiti is made-up tags and throw-ups (no real words copied).

    python3 tools/make_fisher_mill.py
"""
import json
import os
import math

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

from make_texture import periodic_noise

R = "src/main/resources/assets/backrooms/"
B = R + "textures/block/"
D = "src/main/resources/data/minecraft/tags/block/"
rng = np.random.default_rng(1949)


def save(name, a):
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGB").save(B + name + ".png", optimize=True)
    print("wrote", B + name + ".png")


def noise(n, scale):
    return periodic_noise(rng, (n, n), scale)


# ------------------------------------------------------------------ walls and floors
def brick(n=128):
    img = np.zeros((n, n, 3))
    rows = 8
    rh = n // rows
    for i in range(rows):
        off = (rh * 2) if i % 2 else 0
        for j in range(-1, 5):
            x0 = j * (n // 4) + off // 2
            col = np.array([118, 62, 46]) * rng.uniform(0.75, 1.1) + rng.normal(0, 6, 3)
            img[i * rh:(i + 1) * rh, max(0, x0):max(0, min(n, x0 + n // 4))] = col
    mortar = np.zeros((n, n), bool)
    for i in range(rows):
        mortar[i * rh:i * rh + 2, :] = True
        off = (rh * 2) if i % 2 else 0
        for j in range(5):
            x = j * (n // 4) + off // 2
            if 0 <= x < n: mortar[i * rh:(i + 1) * rh, x:x + 2] = True
    img[mortar] = (120, 112, 100)
    soot = np.clip(noise(n, 3) * 0.5 + 0.2, 0, 1)[..., None]
    img = img * (1 - 0.45 * soot)
    efflo = np.clip(noise(n, 2) - 1.0, 0, 1)[..., None]                   # white salt bloom
    img = img * (1 - efflo * 0.5) + np.array([200, 196, 186]) * efflo * 0.5
    return img * (1 + noise(n, 0.6) * 0.05)[..., None]


def concrete(n=128):
    base = 132 + noise(n, 4) * 14 + noise(n, 0.8) * 6
    img = np.stack([base, base * 0.98, base * 0.94], -1)
    for y in range(0, n, n // 4):                                       # form-board lines
        img[y:y + 1] *= 0.85
    stain = np.clip(np.repeat(periodic_noise(rng, (n // 4, n), 1.2), 4, axis=0)[:n] - 0.3, 0, None)   # water streaks
    img *= (1 - 0.18 * np.clip(stain, 0, 1))[..., None]
    paint = noise(n, 2.5) > 0.6                                          # flaking pale green paint
    img[paint] = img[paint] * 0.4 + np.array([150, 170, 150]) * 0.6
    return img


def planks(n=128):
    img = np.zeros((n, n, 3))
    bw = n // 6
    for i in range(6):
        tone = rng.uniform(0.7, 1.05)
        grain = 1 + 0.12 * np.sin(np.arange(n)[:, None] * 0.9 + rng.uniform(0, 6) + noise(n, 1)[:, :bw] * 2)
        img[:, i * bw:(i + 1) * bw] = np.array([96, 70, 46]) * tone * grain[..., None]
        img[:, i * bw:i * bw + 1] *= 0.5
        j = rng.integers(0, n)
        img[j:j + 1, i * bw:(i + 1) * bw] *= 0.55                       # board ends
    img[:, 6 * bw:] = img[:, 6 * bw - 1:6 * bw]
    dust = np.clip(noise(n, 1.5) - 0.45, 0, 1)[..., None] * 0.35          # a little flour dust
    return img * (1 - dust) + np.array([196, 190, 176]) * dust


save("fisher_mill_brick", brick())
save("fisher_mill_concrete", concrete())
save("fisher_mill_planks", planks())


# ------------------------------------------------------------------ graffiti (made-up tags)
def font(size):
    try:
        return ImageFont.load_default(size)
    except TypeError:
        return ImageFont.load_default()


TAGS = ["FSHR", "DUST", "MLL", "KAYO", "RUST", "ZEPH", "VOID", "OKRA"]
PAINTS = [((60, 170, 70), (20, 20, 20)), ((200, 40, 40), (245, 245, 245)), ((70, 130, 220), (20, 20, 40)),
          ((230, 210, 60), (30, 30, 30)), ((20, 20, 20), (200, 200, 200)), ((220, 120, 200), (30, 10, 30))]


def graffiti(base, k):
    n = base.shape[0]
    im = Image.fromarray(np.clip(base, 0, 255).astype(np.uint8), "RGB")
    d = ImageDraw.Draw(im)
    fill, line = PAINTS[k % len(PAINTS)]
    word = TAGS[k % len(TAGS)]
    f = font(int(n * 0.36))
    d.text((n * 0.06, n * 0.3), word, font=f, fill=fill, stroke_width=max(2, n // 40), stroke_fill=line)
    # a scrawled tag and some drips
    for _ in range(3):
        x, y = rng.integers(5, n - 20), rng.integers(5, n - 20)
        pts = [(x + i * 6, y + math.sin(i * 1.3) * 6) for i in range(6)]
        d.line(pts, fill=PAINTS[(k + 2) % len(PAINTS)][1], width=2)
    for _ in range(6):
        x = rng.integers(10, n - 10)
        y = rng.integers(int(n * 0.55), int(n * 0.7))
        d.line([(x, y), (x, y + rng.integers(6, 20))], fill=fill, width=2)
    a = np.asarray(im.filter(ImageFilter.GaussianBlur(0.6)), float)
    return a * (1 + noise(n, 1) * 0.04)[..., None]


for k in range(4):
    save(f"fisher_mill_graffiti_{k + 1}", graffiti(brick(), k))
for k in range(2):
    save(f"fisher_mill_graffiti_{k + 5}", graffiti(concrete(), k + 4))

# ------------------------------------------------------------------ plywood: grain, stains, nail heads
n = 128
yy, xx = np.mgrid[0:n, 0:n]
grain = np.sin(yy * 0.15 + noise(n, 3) * 3 + np.sin(xx * 0.03) * 2)
ply = np.stack([176 + grain * 12, 140 + grain * 10, 96 + grain * 8], -1)
ply *= (1 - 0.3 * np.clip(noise(n, 2.5) - 0.4, 0, 1))[..., None]        # water stains
for cx, cy in [(6, 6), (n - 7, 6), (6, n - 7), (n - 7, n - 7), (n // 2, 6), (n // 2, n - 7)]:
    ply[np.hypot(xx - cx, yy - cy) < 2] = (70, 66, 60)
ply[:2, :] *= 0.7; ply[-2:, :] *= 0.7; ply[:, :2] *= 0.7; ply[:, -2:] *= 0.7
save("plywood", ply)


# ------------------------------------------------------------------ metals and paint
def rust(n=64, base=(70, 58, 50), amount=0.6):
    img = np.ones((n, n, 3)) * np.array(base) * (1 + noise(n, 2) * 0.08)[..., None]
    r = np.clip(noise(n, 2.2) * 0.6 + amount - 0.3, 0, 1)[..., None]
    rust_col = np.array([140, 64, 30]) * (1 + noise(n, 0.5) * 0.15)[..., None]
    return img * (1 - r) + rust_col * r


save("fisher_mill_rust_iron", rust())
save("fisher_mill_tank", rust(base=(150, 58, 40), amount=0.4))
save("fisher_mill_motor", rust(base=(78, 92, 104), amount=0.25))
save("fisher_mill_panel", rust(base=(112, 116, 112), amount=0.25))
save("fisher_mill_wheel", rust(base=(40, 38, 36), amount=0.5))
save("rusted_pipe", rust(base=(120, 60, 40), amount=0.7))
duct = np.ones((64, 64, 3)) * np.array([176, 180, 178]) * (1 + noise(64, 2) * 0.05)[..., None]
duct[::16] *= 0.75
save("fisher_mill_duct", duct)
wood = planks(64) * 0.9
wood[8:56:12, 4:60] *= 0.75                                              # cabinet panel lines
save("fisher_mill_wood", wood)

# storage-room materials
sack = np.ones((64, 64, 3)) * np.array([198, 184, 152]) * (1 + noise(64, 1) * 0.06)[..., None]
yy, xx = np.mgrid[0:64, 0:64]
sack *= (1 - 0.08 * ((xx + yy) % 2))[..., None]                          # weave
sack[28:36, 10:54] *= np.array([0.75, 0.82, 0.95])                       # a faded stencilled band
sack = sack * (1 - 0.25 * np.clip(noise(64, 2) - 0.3, 0, 1))[..., None]
save("fisher_mill_sack", sack)
crate = planks(64) * 1.35
crate[0:3] *= 0.6; crate[-3:] *= 0.6; crate[:, :3] *= 0.6; crate[:, -3:] *= 0.6
for k in range(64): crate[k, max(0, k - 2):k + 2] *= 0.8                 # a diagonal brace
save("fisher_mill_crate", crate)
save("fisher_mill_steel", rust(base=(128, 132, 132), amount=0.2))
peg = np.ones((64, 64, 3)) * np.array([128, 96, 64]) * (1 + noise(64, 1) * 0.06)[..., None]
peg[2::6, 2::6] = (40, 30, 22)
save("fisher_mill_pegboard", peg)
save("fisher_mill_drum", rust(base=(52, 78, 104), amount=0.45))
save("fisher_mill_belt", np.ones((32, 32, 3)) * np.array([58, 40, 30]) * (1 + noise(32, 1) * 0.1)[..., None])

# bare bulb: glass and a black cord
bulb = np.ones((16, 16, 3)) * np.array([255, 236, 190])
save("fisher_mill_bulb_glass", bulb)
save("fisher_mill_cord", np.ones((16, 16, 3)) * 30)
def debris(n=32):
    # mostly bare: a scatter of concrete chips, flaked paint and a smear of flour, the rest see-through
    img = np.zeros((n, n, 4))
    dust = noise(n, 1.0)
    img[dust > 0.55] = [188, 182, 168, 150]
    for _ in range(22):
        x, y, k = rng.integers(0, n), rng.integers(0, n), rng.integers(1, 3)
        c = [(120, 118, 112), (84, 80, 74), (150, 146, 136), (110, 64, 40)][rng.integers(0, 4)]
        v = rng.uniform(0.8, 1.1)
        img[y:y + k, x:x + k] = [c[0] * v, c[1] * v, c[2] * v, 255]
    Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGBA").save(B + "fisher_mill_debris.png", optimize=True)


debris()


# ------------------------------------------------------------------ crawl holes: a ragged dark hole low in the wall
def holed(base):
    n = base.shape[0]
    yy, xx = np.mgrid[0:n, 0:n] + 0.5
    edge = 0.38 + 0.06 * np.sin(np.arctan2(yy - n, xx - n / 2) * 9) + 0.03 * noise(n, 1)
    r = np.hypot((xx - n / 2) / (n * 0.9), (yy - n * 0.98) / (n * 0.8))
    img = base.copy()
    img[r < edge + 0.04] = img[r < edge + 0.04] * 0.6 + np.array([200, 196, 186]) * 0.4    # broken edge, plaster
    img[r < edge] = np.array([10, 9, 8]) + (r[r < edge] / edge[r < edge])[:, None] * 18
    return img


paper = np.asarray(Image.open(B + "level0_wallpaper.png").convert("RGB").resize((128, 128)), float)
save("crawl_hole", holed(paper))
save("fisher_mill_crawl_hole", holed(brick()))
gen = brick()
yy, xx = np.mgrid[0:128, 0:128]
wheel = np.abs(np.hypot(xx - 64, yy - 64) - 34) < 5
for k in range(8):
    a = k * math.pi / 4
    wheel |= (np.abs((xx - 64) * math.sin(a) - (yy - 64) * math.cos(a)) < 3) & (np.hypot(xx - 64, yy - 64) < 36)
gen[wheel] = (226, 220, 200)
save("fisher_mill_generator", gen)

# ------------------------------------------------------------------ models
def w(path, obj):
    with open(path, "w") as fh:
        fh.write(json.dumps(obj, indent=1) + "\n")


def el(fr, to, tex, rot=None):
    e = {"from": fr, "to": to, "faces": {f: {"texture": tex} for f in ("north", "south", "east", "west", "up", "down")}}
    if rot:
        e["rotation"] = rot
    return e


GUI = {"gui": {"rotation": [30, 225, 0], "scale": [0.625, 0.625, 0.625]}}


def mdl(name, textures, elements, display=True):
    m = {"parent": "minecraft:block/block", "textures": dict(textures, particle=list(textures.values())[0]), "elements": elements}
    w(R + f"models/block/{name}.json", m)


ROT = {"north": 0, "east": 90, "south": 180, "west": 270}


def facing_state(name, model=None):
    model = model or name
    w(R + f"blockstates/{name}.json", {"variants": {f"facing={f}": dict({"model": f"backrooms:block/{model}"}, **({"y": y} if y else {}))
                                                     for f, y in ROT.items()}})


def item(name, model=None):
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/{model or name}"}})


names = {}
simple = {"fisher_mill_brick": "Mill Brick", "fisher_mill_concrete": "Stained Concrete", "fisher_mill_planks": "Mill Floorboards",
          "fisher_mill_generator": "Fisher Mill Generator"}
for k in range(4): simple[f"fisher_mill_graffiti_{k + 1}"] = f"Graffitied Brick ({k + 1})"
for k in range(2): simple[f"fisher_mill_graffiti_{k + 5}"] = f"Graffitied Concrete ({k + 1})"
for b, nm in simple.items():
    w(R + f"models/block/{b}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{b}"}})
    w(R + f"blockstates/{b}.json", {"variants": {"": {"model": f"backrooms:block/{b}"}}})
    item(b)
    names[b] = nm

# stairs from the floorboards, like the carpet stairs
for suffix in ("", "_inner", "_outer"):
    m = json.load(open(R + f"models/block/level0_carpet_stairs{suffix}.json"))
    m["textures"] = {k: "backrooms:block/fisher_mill_planks" for k in m["textures"]}
    w(R + f"models/block/fisher_mill_stairs{suffix}.json", m)
st = open(R + "blockstates/level0_carpet_stairs.json").read().replace("level0_carpet_stairs", "fisher_mill_stairs")
open(R + "blockstates/fisher_mill_stairs.json", "w").write(st)
item("fisher_mill_stairs")
names["fisher_mill_stairs"] = "Mill Stairs"

# crawl holes: the hole on the front, plain wall elsewhere
for b, side in (("crawl_hole", "level0_wallpaper"), ("fisher_mill_crawl_hole", "fisher_mill_brick")):
    w(R + f"models/block/{b}.json", {"parent": "minecraft:block/orientable", "textures": {
        "front": f"backrooms:block/{b}", "side": f"backrooms:block/{side}", "top": f"backrooms:block/{side}"}})
    facing_state(b)
    item(b)
names["crawl_hole"] = "Crawl Hole"
names["fisher_mill_crawl_hole"] = "Crawl Hole (Mill)"

# plywood: a thin sheet against the far side
mdl("plywood", {"p": "backrooms:block/plywood"}, [el([0, 0, 13], [16, 16, 16], "#p")])
facing_state("plywood")
item("plywood")
names["plywood"] = "Plywood"

# pipes and ducts along an axis
for b, rad, tex in (("rusted_pipe", 2.5, "rusted_pipe"), ("fisher_mill_duct", 5, "fisher_mill_duct")):
    a0, a1 = 8 - rad, 8 + rad
    els = [el([a0, 0, a0], [a1, 16, a1], "#t")]
    if b == "fisher_mill_duct":
        els.append(el([a0 - 0.5, 7, a0 - 0.5], [a1 + 0.5, 9, a1 + 0.5], "#t"))   # a seam band
    mdl(b, {"t": f"backrooms:block/{tex}"}, els)
    w(R + f"blockstates/{b}.json", {"variants": {"axis=y": {"model": f"backrooms:block/{b}"},
                                                  "axis=x": {"model": f"backrooms:block/{b}", "x": 90, "y": 90},
                                                  "axis=z": {"model": f"backrooms:block/{b}", "x": 90}}})
    item(b)
names["rusted_pipe"] = "Rusted Pipe"
names["fisher_mill_duct"] = "Mill Duct"

mdl("fisher_mill_bulb", {"g": "backrooms:block/fisher_mill_bulb_glass", "c": "backrooms:block/fisher_mill_cord"},
    [el([7.75, 9, 7.75], [8.25, 16, 8.25], "#c"), el([7, 7, 7], [9, 9, 9], "#c"), el([6.5, 2.5, 6.5], [9.5, 7, 9.5], "#g")])
w(R + "blockstates/fisher_mill_bulb.json", {"variants": {"": {"model": "backrooms:block/fisher_mill_bulb"}}})
item("fisher_mill_bulb")
names["fisher_mill_bulb"] = "Bare Bulb"
mdl("fisher_mill_debris", {"d": "backrooms:block/fisher_mill_debris"}, [el([0, 0, 0], [16, 1, 16], "#d")])
w(R + "blockstates/fisher_mill_debris.json", {"variants": {"": {"model": "backrooms:block/fisher_mill_debris"}}})
item("fisher_mill_debris")
names["fisher_mill_debris"] = "Debris"

# machines (drawn facing north)
I, Wd, T, M, P, Wh = "#iron", "#wood", "#tank", "#motor", "#panel", "#wheel"
S, C, St, Pg, Dr, Bl, Pp = "#sack", "#crate", "#steel", "#peg", "#drum", "#belt", "#pipe"
TEX = {"iron": "backrooms:block/fisher_mill_rust_iron", "wood": "backrooms:block/fisher_mill_wood", "tank": "backrooms:block/fisher_mill_tank",
       "motor": "backrooms:block/fisher_mill_motor", "panel": "backrooms:block/fisher_mill_panel", "wheel": "backrooms:block/fisher_mill_wheel",
       "sack": "backrooms:block/fisher_mill_sack", "crate": "backrooms:block/fisher_mill_crate", "steel": "backrooms:block/fisher_mill_steel",
       "peg": "backrooms:block/fisher_mill_pegboard", "drum": "backrooms:block/fisher_mill_drum", "belt": "backrooms:block/fisher_mill_belt",
       "pipe": "backrooms:block/rusted_pipe"}
MACH = {
    "roller_mill": ("Rusted Roller Mill", [el([1, 0, 1], [15, 8, 15], I), el([2, 8, 2], [14, 14, 14], Wd), el([4, 14, 4], [12, 16, 12], Wd),
                                           el([15, 2, 4], [16, 10, 12], Wh), el([15, 3, 3], [16, 9, 13], Wh), el([15.2, 5, 7], [16.5, 7, 9], I),
                                           el([3, 3, 0.6], [13, 7, 1], I)]),
    "blower": ("Rusted Blower", [el([1, 0, 2], [2, 6, 3], I), el([14, 0, 2], [15, 6, 3], I), el([1, 0, 13], [2, 6, 14], I), el([14, 0, 13], [15, 6, 14], I),
                                 el([1, 6, 2], [15, 7, 14], I), el([2, 7, 3], [8, 13, 13], I), el([8, 7, 4], [15, 12, 12], M),
                                 el([8.5, 6.5, 3.5], [14.5, 12.5, 12.5], M), el([4, 13, 6], [6, 16, 10], I)]),
    "sifter": ("Old Sifter", [el([0, 0, 1], [16, 16, 15], Wd), el([3, 4, 0.5], [5, 5, 1], I), el([11, 4, 0.5], [13, 5, 1], I),
                              el([3, 10, 0.5], [5, 11, 1], I), el([11, 10, 0.5], [13, 11, 1], I)]),
    "gearbox": ("Seized Gearbox", [el([1, 0, 3], [11, 10, 13], I), el([11, 1, 2], [13, 12, 14], Wh), el([11, 0, 3], [13, 13, 13], Wh),
                                   el([13, 5, 7], [16, 7, 9], I), el([3, 10, 5], [9, 12, 11], I)]),
    "tank": ("Rusted Silencer Tank", [el([4, 0, 3], [12, 16, 13], T), el([3, 0, 4], [13, 16, 12], T)]),
    "hopper": ("Flour Hopper", [el([2, 12, 2], [14, 16, 14], I), el([4, 8, 4], [12, 12, 12], I), el([6, 5, 6], [10, 8, 10], I),
                                el([7, 0, 7], [9, 5, 9], I)]),
    "panel": ("Dead Electrical Panel", [el([3, 2, 12], [13, 14, 16], P), el([3.5, 2.5, 11.6], [12.5, 13.5, 12], P),
                                        el([10.5, 7, 11.2], [11.5, 9, 11.6], I), el([7, 14, 13], [9, 16, 15], I)]),
    "purifier": ("Rusted Purifier", [el([0, 0, 2], [16, 10, 14], Wd), el([1, 10, 3], [15, 12, 13], Wd), el([2, 4, 1.6], [14, 6, 2], I),
                                     el([1, 0, 1.5], [2, 3, 2], I), el([14, 0, 1.5], [15, 3, 2], I), el([6, 12, 6], [10, 16, 10], I)]),
    "bag_packer": ("Seized Bagging Machine", [el([3, 8, 3], [13, 16, 13], I), el([7, 5, 5], [9, 8, 7], I), el([5, 0, 2], [11, 6, 8], S),
                                              el([3, 0, 11], [4, 8, 13], I), el([12, 0, 11], [13, 8, 13], I), el([2, 0, 2], [14, 0.5, 14], I)]),
    "motor": ("Dead Electric Motor", [el([2, 0, 3], [14, 2, 13], I), el([3, 2, 4], [13, 9, 12], M), el([2.5, 3, 5], [13.5, 8, 11], M),
                                      el([13, 5, 7.5], [16, 6, 8.5], I), el([5, 9, 6], [9, 10, 10], P)]),
    "elevator": ("Bucket Elevator Leg", [el([3, 0, 4], [13, 16, 12], Wd), el([5, 6, 3.5], [11, 11, 4], Wd), el([7.5, 7.5, 3], [8.5, 9.5, 3.5], I),
                                         el([2.5, 0, 7], [3, 16, 9], I), el([13, 0, 7], [13.5, 16, 9], I)]),
    "dust_collector": ("Dust Collector", [el([3, 8, 3], [13, 16, 13], St), el([5, 4, 5], [11, 8, 11], St), el([7, 0, 7], [9, 4, 9], St),
                                          el([0, 12, 6], [3, 15, 10], St)]),
    "scale": ("Platform Scale", [el([1, 0, 1], [15, 2, 15], I), el([12, 2, 12], [14, 14, 14], I), el([4, 12, 12.5], [14, 13.5, 13.5], I),
                                 el([5, 10, 12], [7, 12, 14], I), el([11, 13, 11.5], [15, 16, 14.5], P)]),
    "belt_wheel": ("Belt Wheel", [el([1, 0, 6], [3, 10, 10], I), el([13, 0, 6], [15, 10, 10], I), el([3, 1, 7], [13, 15, 9], Wh),
                                  el([2, 3, 7], [14, 13, 9], Wh), el([3, 7, 4], [13, 9, 12], I), el([5, 15, 7.2], [11, 16, 8.8], Bl)]),
    "pipe_rack": ("Pipe Rack", [el([0, 0, 2], [1, 16, 14], I), el([15, 0, 2], [16, 16, 14], I), el([0, 4, 2], [16, 5, 14], I), el([0, 10, 2], [16, 11, 14], I),
                                el([0, 5, 3], [16, 7, 5], Pp), el([0, 5, 6], [16, 7, 8], Pp), el([0, 5, 10], [16, 7, 12], Pp),
                                el([0, 11, 3], [16, 13, 5], Pp), el([0, 11, 7], [16, 13, 9], Pp), el([0, 7, 6.5], [16, 8.5, 8], Pp)]),
    "tool_rack": ("Tool Rack", [el([0, 1, 15], [16, 15, 16], Pg), el([2, 4, 14.5], [3, 12, 15], St), el([1.5, 11, 14.5], [3.5, 13, 15], St),
                                el([6, 4, 14.5], [7, 11, 15], Wd), el([5, 10, 14.5], [8, 12, 15], St), el([10, 5, 14.6], [15, 9, 15], St),
                                el([13, 9, 14.5], [15, 11, 15], Wd)]),
    "workbench": ("Old Workbench", [el([0, 12, 0], [16, 14, 16], Wd), el([1, 0, 1], [3, 12, 3], Wd), el([13, 0, 1], [15, 12, 3], Wd),
                                    el([1, 0, 13], [3, 12, 15], Wd), el([13, 0, 13], [15, 12, 15], Wd), el([1, 3, 1], [15, 4, 15], Wd),
                                    el([1, 14, 1], [5, 16, 4], I), el([8, 14, 5], [14, 14.6, 6], St), el([9, 14, 9], [15, 16, 14], T)]),
    "shelf": ("Steel Shelving", [el([0, 0, 2], [1, 16, 3], St), el([15, 0, 2], [16, 16, 3], St), el([0, 0, 13], [1, 16, 14], St), el([15, 0, 13], [16, 16, 14], St),
                                 el([0, 1, 2], [16, 2, 14], St), el([0, 7, 2], [16, 8, 14], St), el([0, 13, 2], [16, 14, 14], St),
                                 el([2, 2, 4], [5, 6, 7], T), el([7, 2, 3], [14, 6, 12], C), el([3, 8, 5], [9, 12, 12], C), el([11, 8, 4], [14, 11, 7], Dr),
                                 el([2, 14, 4], [8, 16, 10], S)]),
    "crate": ("Old Crate", [el([1, 0, 1], [15, 14, 15], C)]),
    "drum": ("Oil Drum", [el([3, 0, 3], [13, 15, 13], Dr), el([2.5, 0.5, 4], [13.5, 14.5, 12], Dr), el([4, 0.5, 2.5], [12, 14.5, 13.5], Dr)]),
    "sacks": ("Flour Sacks", [el([0, 0, 1], [8, 4, 9], S), el([8, 0, 0], [16, 4, 8], S), el([1, 0, 9], [9, 4, 16], S), el([9, 0, 8], [16, 4, 15], S),
                              el([3, 4, 3], [11, 8, 11], S), el([6, 4, 8], [14, 8, 15], S)]),
}
for k, (nm, els) in MACH.items():
    b = "fisher_mill_" + ("dead_generator" if k == "generator" else k)
    mdl(b, TEX, els)
    facing_state(b)
    item(b)
    names[b] = nm

# ------------------------------------------------------------------ fittings, offices, doors, lamps (second batch)
def paint(base, n=64, rust_amt=0.25):
    return rust(n, base=base, amount=rust_amt)


save("fisher_mill_yellow", paint((212, 172, 40), rust_amt=0.2))
save("fisher_mill_green", paint((62, 92, 70), rust_amt=0.25))
save("fisher_mill_cabinet", paint((96, 100, 74), rust_amt=0.15))
save("fisher_mill_fork", paint((214, 140, 30), rust_amt=0.35))


def clock_face(n=64):
    im = Image.new("RGB", (n, n), (40, 38, 36))
    d = ImageDraw.Draw(im)
    c = n / 2
    d.ellipse([c - 19, c - 19, c + 19, c + 19], fill=(70, 66, 60))
    d.ellipse([c - 17, c - 17, c + 17, c + 17], fill=(226, 220, 200))
    for k in range(12):
        a = k * math.pi / 6
        d.line([(c + math.sin(a) * 13, c - math.cos(a) * 13), (c + math.sin(a) * 16, c - math.cos(a) * 16)], fill=(30, 30, 30), width=2)
    for frac, length, wdt in ((4.28 / 12, 9, 3), (17 / 60, 14, 2)):          # stopped at 4:17
        a = frac * 2 * math.pi
        d.line([(c, c), (c + math.sin(a) * length, c - math.cos(a) * length)], fill=(20, 20, 20), width=wdt)
    a = np.asarray(im, float)
    return a * (1 - 0.25 * np.clip(noise(n, 2) - 0.4, 0, 1))[..., None]      # grime


save("fisher_mill_clock", clock_face())


def calendar(n=64):
    im = Image.new("RGB", (n, n), (222, 214, 190))
    d = ImageDraw.Draw(im)
    d.rectangle([0, 0, n, 15], fill=(150, 60, 50))
    d.text((3, 2), "MARCH", font=font(9), fill=(240, 236, 220))
    d.text((42, 3), "1949", font=font(8), fill=(240, 236, 220))
    for row in range(5):
        for col in range(7):
            x, y = 3 + col * 8.5, 19 + row * 8.5
            d.rectangle([x, y, x + 7, y + 7], outline=(150, 140, 120))
    d.ellipse([3 + 4 * 8.5 - 1, 19 + 2 * 8.5 - 1, 3 + 4 * 8.5 + 9, 19 + 2 * 8.5 + 9], outline=(190, 30, 30), width=1)   # the 18th
    a = np.asarray(im, float)
    return a * (1 - 0.3 * np.clip(noise(n, 2) - 0.35, 0, 1))[..., None]


save("fisher_mill_calendar", calendar())


def dial(n=64):
    im = Image.new("RGB", (n, n), (70, 74, 70))
    d = ImageDraw.Draw(im)
    for k in range(4):
        x = 4 + k * 15
        d.ellipse([x, 4, x + 11, 15], fill=(220, 214, 196), outline=(20, 20, 20))
        a = rng.uniform(-1.2, 1.2)
        d.line([(x + 5.5, 9.5), (x + 5.5 + math.sin(a) * 5, 9.5 - math.cos(a) * 5)], fill=(160, 20, 20), width=1)
        for j, colr in enumerate([(40, 140, 60), (180, 40, 30), (220, 190, 50)]):
            d.rectangle([x + 1 + j * 4, 22, x + 3 + j * 4, 25], fill=colr)
    for k in range(10):
        x = 3 + k * 6
        d.rectangle([x, 34, x + 3, 44], fill=(30, 30, 30))
        d.rectangle([x, 34 + rng.integers(0, 8), x + 3, 37 + rng.integers(0, 8)], fill=(150, 150, 140))
    return np.asarray(im, float) * (1 - 0.25 * np.clip(noise(n, 2) - 0.4, 0, 1))[..., None]


save("fisher_mill_dial", dial())
save("fisher_mill_lamp_off", np.ones((16, 16, 3)) * np.array([120, 116, 104]))
save("fisher_mill_lamp_on", np.ones((16, 16, 3)) * np.array([255, 214, 140]))


# trim bands on the walls: a dark painted kick plate at the bottom, a painted band at the top
def band(img, top, h, colour):
    n = img.shape[0]
    out = img.copy()
    rows = slice(0, h) if top else slice(n - h, n)
    out[rows] = np.array(colour) * (1 + noise(n, 2)[rows] * 0.06)[..., None]
    edge = h if top else n - h - 1
    out[edge:edge + 1] *= 0.55
    return out


save("fisher_mill_concrete_base", band(concrete(), False, 26, (64, 72, 66)))
save("fisher_mill_concrete_top", band(concrete(), True, 14, (196, 186, 150)))
save("fisher_mill_brick_top", band(brick(), True, 14, (196, 186, 150)))


# ------------------------------------------------------------------ bubble-letter throw-ups (made-up words), like real graffiti
BOLD = "/usr/share/fonts/opentype/inter/Inter-ExtraBold.otf"


def _font(size):
    try:
        return ImageFont.truetype(BOLD, size)
    except OSError:
        return font(size)


def _shift(m, dx, dy):
    out = Image.new("L", m.size, 0)
    out.paste(m, (dx, dy))
    return out


def _hex(h):
    h = h.lstrip("#")
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], float)


# fill top, fill bottom, outline, 3D shadow
THROW_PALETTES = [("#f4f4ee", "#c4d6f2", "#111114", "#2a58d0"), ("#ffd23a", "#ff6418", "#18181a", "#7a1fb0"),
                  ("#82f0ff", "#2a86ff", "#101018", "#ff3c9c"), ("#ff80cc", "#c01e86", "#121214", "#18cf88"),
                  ("#bcff5c", "#34ae38", "#0d0d0f", "#f2f2ec"), ("#ff4c3a", "#a01212", "#efefe6", "#202024"),
                  ("#ffffff", "#8a8a96", "#101012", "#3050c4"), ("#3a3a3a", "#060606", "#f4f4f0", "#cc2222")]


def throwup(base, word, palette, size=0.5, tilt=9, drips=5):
    """A fat, rounded, outlined bubble-letter piece with a 3D shadow, shine and drips, on the base texture."""
    n = base.shape[0]
    S = n * 2
    top, bottom, line, shade = (_hex(c) for c in palette)
    # fit the word: crowded together, each letter tipped a little
    px = int(S * size)
    while True:
        f = _font(px)
        widths = [f.getbbox(ch)[2] - f.getbbox(ch)[0] for ch in word]
        total = sum(w * 0.88 for w in widths)
        if total <= S * 0.74 or px < 20:
            break
        px -= 4
    mask = Image.new("L", (S, S), 0)
    x = (S - total) / 2 - S * 0.02
    for ch, wd in zip(word, widths):
        layer = Image.new("L", (S, S), 0)
        ImageDraw.Draw(layer).text((S / 2, S / 2), ch, font=f, fill=255, anchor="mm")
        layer = layer.rotate(rng.uniform(-tilt, tilt), resample=Image.BICUBIC)
        dy = int(rng.uniform(-S * 0.05, S * 0.05))
        mask.paste(255, (int(x + wd / 2 - S / 2), dy), layer)
        x += wd * 0.88
    # puff it up and round every corner: that's what makes it bubbly
    r = max(3, S // 48) | 1
    m = mask.filter(ImageFilter.MaxFilter(r)).filter(ImageFilter.GaussianBlur(S / 60)).point(lambda v: 255 if v > 110 else 0)
    outline = m.filter(ImageFilter.MaxFilter(max(3, S // 32) | 1))
    d3 = max(3, S // 28)
    shadow = _shift(outline, d3, d3)
    M, O, Sh = (np.asarray(im, float)[..., None] / 255 for im in (m, outline, shadow))
    yy = np.linspace(0, 1, S)[:, None, None]
    fill = top * (1 - yy) + bottom * yy
    # shine: a bright rim along the top-left of every letter, and a few highlight dots
    rim = np.clip(M - np.asarray(_shift(m, S // 60 + 1, S // 60 + 1), float)[..., None] / 255, 0, 1)
    img = Image.fromarray(np.clip(base, 0, 255).astype(np.uint8), "RGB").resize((S, S), Image.NEAREST)
    a = np.asarray(img, float)
    over = np.asarray(img.filter(ImageFilter.GaussianBlur(S / 40)), float)    # a soft halo of overspray
    halo = np.asarray(outline.filter(ImageFilter.GaussianBlur(S / 30)), float)[..., None] / 255 * 0.25
    a = a * (1 - halo) + shade * halo
    a = a * (1 - Sh) + shade * Sh
    a = a * (1 - O) + line * O
    a = a * (1 - M) + fill * M
    a = a * (1 - rim * 0.85) + np.array([255, 255, 255]) * rim * 0.85
    pic = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGB")
    dr = ImageDraw.Draw(pic)
    mm = np.asarray(m) > 0
    cols = np.where(mm.any(0))[0]
    for _ in range(4):                                                          # shine dots
        if len(cols) == 0:
            break
        cx = int(rng.choice(cols))
        cy = int(np.where(mm[:, cx])[0][0]) + S // 22
        dr.ellipse([cx - S // 70, cy - S // 70, cx + S // 70, cy + S // 70], fill=(255, 255, 255))
    for _ in range(drips):                                                      # drips off the bottom
        if len(cols) == 0:
            break
        cx = int(rng.choice(cols))
        cy = int(np.where(mm[:, cx])[0][-1])
        ln = int(rng.uniform(S * 0.04, S * 0.16))
        colr = tuple(int(c) for c in bottom)
        dr.line([(cx, cy - 2), (cx, cy + ln)], fill=colr, width=max(2, S // 70))
        dr.ellipse([cx - S // 90 - 1, cy + ln - S // 90, cx + S // 90 + 1, cy + ln + S // 90], fill=colr)
    out = np.asarray(pic.resize((n, n), Image.LANCZOS), float)
    return out


# the sliding door: corrugated sheet metal covered in made-up throw-ups, 2 x 3 blocks
def sliding_door(wd=64, ht=96, style=1):
    xx = np.arange(wd)
    ribs = 1 + 0.18 * np.sin(xx * math.pi / 2)[None, :]
    img = np.ones((ht, wd, 3)) * np.array([150, 152, 150]) * ribs[..., None]
    im = Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGB")
    d = ImageDraw.Draw(im)
    if style == 1:      # a big colourful throw-up: blobs and fat strokes
        cols = [(225, 110, 40), (120, 190, 220), (110, 60, 140), (25, 25, 28), (235, 235, 230)]
        for _ in range(9):
            c = cols[rng.integers(0, len(cols))]
            x, y, rx, ry = rng.integers(0, wd), rng.integers(0, ht), rng.integers(8, 22), rng.integers(8, 20)
            d.ellipse([x - rx, y - ry, x + rx, y + ry], fill=c)
        for _ in range(5):
            c = cols[rng.integers(0, len(cols))]
            pts = [(rng.integers(0, wd), rng.integers(0, ht)) for _ in range(4)]
            d.line(pts, fill=c, width=int(rng.integers(3, 6)))
    a = np.asarray(im, float) * ribs[..., None]
    a *= (1 - 0.3 * np.clip(periodic_noise(rng, (ht, wd), 2) - 0.3, 0, 1))[..., None]
    if style == 4:      # Momo's den: a desperate warning, brushed on in red, dripping
        im2 = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGB")
        d2 = ImageDraw.Draw(im2)
        f2 = ImageFont.truetype("/usr/share/fonts/opentype/inter/Inter-Black.otf", 16) if os.path.exists("/usr/share/fonts/opentype/inter/Inter-Black.otf") else font(16)
        for k, word in enumerate(("PLEASE", "NO", "DONT", "OPEN")):
            y = 8 + k * 21
            d2.text((wd / 2 + rng.uniform(-2, 2), y + 8), word, font=f2, fill=(170, 18, 14), anchor="mm")
            for _ in range(4):                                                  # drips
                x = int(rng.uniform(10, wd - 10))
                d2.line([(x, y + 14), (x, y + 14 + rng.integers(3, 10))], fill=(150, 14, 10), width=1)
        a = np.asarray(im2, float)
    elif style >= 2:      # bubble-letter throw-ups sprayed across the sheet
        words = [("SOKO", "ZEPH"), ("OKRA", "VEXA")][style - 2]
        a[0:64] = throwup(a[0:64], words[0], THROW_PALETTES[(style * 3) % 8], size=0.6)
        a[32:96] = throwup(a[32:96], words[1], THROW_PALETTES[(style * 3 + 2) % 8], size=0.6)
    a[:, :2] *= 0.45; a[:, -2:] *= 0.45; a[:2] *= 0.45; a[-2:] *= 0.45      # frame
    a[ht // 2 - 4:ht // 2 + 4, wd - 12:wd - 9] = (40, 38, 36)                # handle
    return a


def tape(wd=64, ht=96):
    im = Image.new("RGBA", (wd, ht), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    # two strips across the door in an X, one torn off half way
    for (x0, y0, x1, y1) in ((2, 30, 62, 66), (4, 70, 34, 50)):
        d.line([(x0, y0), (x1, y1)], fill=(20, 10, 10, 255), width=11)
        d.line([(x0, y0), (x1, y1)], fill=(232, 36, 28, 255), width=8)
        steps = 8
        for k in range(steps):
            t = (k + 0.5) / steps
            cx, cy = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t
            d.rectangle([cx - 1, cy - 1, cx + 1, cy + 1], fill=(240, 240, 235, 255))
    d.polygon([(30, 50), (36, 46), (38, 54), (33, 57)], fill=(200, 30, 30, 255))         # a ragged torn end
    return np.asarray(im, float)


tp = tape()
DOOR_VARIANTS = 5
for v in range(DOOR_VARIANTS):
    door = sliding_door(style=v)
    if v == 0:                                                              # bare: just more rust
        streak = np.repeat(periodic_noise(rng, (12, 64), 1.2), 8, axis=0)          # rust running down from the rail
        streak = streak * np.linspace(1.0, 0.5, 96)[:, None]
        m = (np.clip(streak - 0.15, 0, 1) * 0.85)[..., None]
        ribs = (1 + 0.18 * np.sin(np.arange(64) * math.pi / 2))[None, :, None]
        door = door * (1 - m) + np.array([112, 60, 34]) * ribs * m
    for part in range(6):
        col, row = part % 2, part // 2
        y0 = (2 - row) * 32
        Image.fromarray(np.clip(door[y0:y0 + 32, col * 32:col * 32 + 32], 0, 255).astype(np.uint8), "RGB").save(B + f"fisher_mill_sliding_door_{v}_{part}.png")
for part in range(6):
    col, row = part % 2, part // 2
    y0 = (2 - row) * 32
    Image.fromarray(np.clip(tp[y0:y0 + 32, col * 32:col * 32 + 32], 0, 255).astype(np.uint8), "RGBA").save(B + f"fisher_mill_door_tape_{part}.png")
for part in range(6):                                                       # the old single-sheet files
    for old in (B + f"fisher_mill_sliding_door_{part}.png", R + f"models/block/fisher_mill_sliding_door_{part}.json", R + f"models/block/fisher_mill_sliding_door_{part}_taped.json"):
        if os.path.exists(old):
            os.remove(old)


def fallen_tape(n=32):
    im = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    for pts in ([(3, 22), (10, 18), (16, 21), (24, 17)], [(14, 8), (20, 12), (27, 9)], [(5, 6), (9, 10)]):
        d.line(pts, fill=(200, 30, 30, 255), width=3)
    for x, y in ((8, 19), (19, 19), (21, 11)):
        d.point((x, y), fill=(240, 240, 235, 255))
    return im


fallen_tape().save(B + "fisher_mill_fallen_tape.png")
icon = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
di = ImageDraw.Draw(icon)
di.ellipse([2, 3, 9, 15], fill=(196, 120, 120, 255), outline=(90, 40, 40, 255))        # lungs
di.ellipse([9, 3, 16, 15], fill=(196, 120, 120, 255), outline=(90, 40, 40, 255))
for x, y in ((4, 6), (12, 9), (6, 12), (14, 5), (8, 2), (11, 13)):
    di.point((x, y), fill=(250, 250, 250, 255))
os.makedirs(R + "textures/mob_effect", exist_ok=True)
icon.save(R + "textures/mob_effect/fisher_mills_disease.png")

# ---- models
for b, nm in (("fisher_mill_concrete_base", "Stained Concrete (Kick Plate)"), ("fisher_mill_concrete_top", "Stained Concrete (Top Band)"),
              ("fisher_mill_brick_top", "Mill Brick (Top Band)")):
    w(R + f"models/block/{b}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{b}"}})
    w(R + f"blockstates/{b}.json", {"variants": {"": {"model": f"backrooms:block/{b}"}}})
    item(b)
    names[b] = nm

mdl("fisher_mill_yellow_pipe", {"t": "backrooms:block/fisher_mill_yellow"}, [el([6.5, 0, 6.5], [9.5, 16, 9.5], "#t")])
w(R + "blockstates/fisher_mill_yellow_pipe.json", {"variants": {"axis=y": {"model": "backrooms:block/fisher_mill_yellow_pipe"},
                                                        "axis=x": {"model": "backrooms:block/fisher_mill_yellow_pipe", "x": 90, "y": 90},
                                                        "axis=z": {"model": "backrooms:block/fisher_mill_yellow_pipe", "x": 90}}})
item("fisher_mill_yellow_pipe")
names["fisher_mill_yellow_pipe"] = "Yellow Pipe"

# sliding door panels (and taped ones), facing north: the sheet against the south side
variants = {}
for v in range(DOOR_VARIANTS):
    for part in range(6):
        name = f"fisher_mill_sliding_door_{v}_{part}"
        tx = {"d": f"backrooms:block/{name}", "i": "backrooms:block/fisher_mill_rust_iron"}
        base = [el([0, 0, 13.5], [16, 16, 16], "#d")]
        mdl(name, tx, base)
        t = np.asarray(Image.open(B + f"fisher_mill_door_tape_{part}.png"))
        taped = base + ([{"from": [0, 0, 13.4], "to": [16, 16, 13.4], "faces": {"north": {"texture": "#t"}}}] if t[..., 3].any() else [])
        mdl(name + "_taped", dict(tx, t=f"backrooms:block/fisher_mill_door_tape_{part}"), taped)
        for f, y in ROT.items():
            for stuck in ("false", "true"):
                for tpd in ("false", "true"):
                    variants[f"facing={f},part={part},stuck={stuck},taped={tpd},variant={v}"] = dict(
                        {"model": f"backrooms:block/{name}" + ("_taped" if tpd == "true" else "")}, **({"y": y} if y else {}))
w(R + "blockstates/fisher_mill_sliding_door.json", {"variants": variants})
item("fisher_mill_sliding_door", "fisher_mill_sliding_door_1_2")
names["fisher_mill_sliding_door"] = "Sliding Door"

mdl("fisher_mill_door_rail", {"i": "backrooms:block/fisher_mill_rust_iron"},
    [el([0, 12, 13], [16, 14, 15], "#i"), el([3, 12, 15], [5, 15, 16], "#i"), el([11, 12, 15], [13, 15, 16], "#i"),
     el([7, 9, 13.5], [9, 12, 14.5], "#i")])
facing_state("fisher_mill_door_rail")
item("fisher_mill_door_rail")
names["fisher_mill_door_rail"] = "Door Rail"

mdl("fisher_mill_fallen_tape", {"d": "backrooms:block/fisher_mill_fallen_tape"}, [el([0, 0, 0], [16, 0.5, 16], "#d")])
w(R + "blockstates/fisher_mill_fallen_tape.json", {"variants": {"": {"model": "backrooms:block/fisher_mill_fallen_tape"}}})
item("fisher_mill_fallen_tape")
names["fisher_mill_fallen_tape"] = "Torn Warning Tape"

w(R + "models/block/asbestos_air.json", {"textures": {"particle": "backrooms:block/fisher_mill_debris"}})
w(R + "blockstates/asbestos_air.json", {"variants": {"": {"model": "backrooms:block/asbestos_air"}}})
item("asbestos_air", "fisher_mill_fallen_tape")
names["asbestos_air"] = "Asbestos Air"

Y = {"y": "backrooms:block/fisher_mill_yellow"}
mdl("fisher_mill_door_trim_post_a", Y, [el([0, 0, 6], [2, 16, 10], "#y")])
mdl("fisher_mill_door_trim_post_b", Y, [el([14, 0, 6], [16, 16, 10], "#y")])
mdl("fisher_mill_door_trim_top", Y, [el([0, 14, 6], [16, 16, 10], "#y")])
mp = []
for axis, rot in (("z", {}), ("x", {"y": 90})):
    for prop, m in (("post_a", "post_a"), ("post_b", "post_b"), ("top", "top")):
        mp.append({"when": {"axis": axis, prop: "true"}, "apply": dict({"model": f"backrooms:block/fisher_mill_door_trim_{m}"}, **rot)})
w(R + "blockstates/fisher_mill_door_trim.json", {"multipart": mp})
item("fisher_mill_door_trim", "fisher_mill_door_trim_post_a")
names["fisher_mill_door_trim"] = "Doorway Trim"

for lit in ("off", "on"):
    mdl(f"fisher_mill_industrial_lamp_{lit}", {"g": "backrooms:block/fisher_mill_green", "c": "backrooms:block/fisher_mill_cord", "b": f"backrooms:block/fisher_mill_lamp_{lit}"},
        [el([7.5, 11, 7.5], [8.5, 16, 8.5], "#c"), el([3, 7, 3], [13, 8.5, 13], "#g"), el([4, 8.5, 4], [12, 10, 12], "#g"),
         el([6, 10, 6], [10, 11, 10], "#g"), el([6.5, 5.5, 6.5], [9.5, 7, 9.5], "#b")])
w(R + "blockstates/fisher_mill_industrial_lamp.json", {"variants": {"lit=false": {"model": "backrooms:block/fisher_mill_industrial_lamp_off"},
                                                            "lit=true": {"model": "backrooms:block/fisher_mill_industrial_lamp_on"}}})
item("fisher_mill_industrial_lamp", "fisher_mill_industrial_lamp_off")
names["fisher_mill_industrial_lamp"] = "Industrial Lamp"

Yl, G, Ck, Cal, Dl, Fk, Cb = "#yellow", "#green", "#clock", "#calendar", "#dial", "#fork", "#cabinet"
TEX.update({"yellow": "backrooms:block/fisher_mill_yellow", "green": "backrooms:block/fisher_mill_green", "clock": "backrooms:block/fisher_mill_clock",
            "calendar": "backrooms:block/fisher_mill_calendar", "dial": "backrooms:block/fisher_mill_dial", "fork": "backrooms:block/fisher_mill_fork",
            "cabinet": "backrooms:block/fisher_mill_cabinet"})
MACH2 = {
    "pipe_shelf": ("Shelf of Pipe Fittings", [el([0, 0, 2], [1, 16, 3], St), el([15, 0, 2], [16, 16, 3], St), el([0, 0, 13], [1, 16, 14], St), el([15, 0, 13], [16, 16, 14], St),
                                              el([0, 1, 2], [16, 2, 14], St), el([0, 7, 2], [16, 8, 14], St), el([0, 13, 2], [16, 14, 14], St),
                                              el([0, 2, 4], [16, 4, 6], Pp), el([0, 2, 8], [16, 4, 10], Pp), el([2, 8, 4], [5, 11, 7], Pp),
                                              el([7, 8, 5], [10, 10, 9], Yl), el([11, 8, 4], [14, 11, 7], I), el([1, 14, 3], [16, 15.5, 5], Pp),
                                              el([1, 14, 7], [16, 15.5, 9], Pp), el([4, 14, 10], [8, 16, 13], Dr)]),
    "desk": ("Office Desk", [el([0, 11, 1], [16, 12, 15], Wd), el([10, 0, 2], [15, 11, 14], Wd), el([1, 0, 2], [2, 11, 3], Wd), el([1, 0, 13], [2, 11, 14], Wd),
                             el([3, 12, 4], [8, 12.3, 9], Cal), el([9, 12, 8], [14, 14, 12], M), el([11, 5, 1.6], [14, 6, 2], I)]),
    "filing_cabinet": ("Filing Cabinet", [el([2, 0, 3], [14, 16, 14], Cb), el([6, 3, 2.6], [10, 4, 3], I), el([6, 8, 2.6], [10, 9, 3], I),
                                          el([6, 13, 2.6], [10, 14, 3], I)]),
    "chair": ("Broken Office Chair", [el([3, 8, 3], [13, 9, 13], Wd), el([3, 0, 3], [4, 8, 4], I), el([12, 0, 3], [13, 8, 4], I),
                                      el([3, 0, 12], [4, 8, 13], I), el([12, 0, 12], [13, 8, 13], I), el([3, 9, 11.5], [13, 16, 13], Wd)]),
    "control_desk": ("Control Desk", [el([0, 0, 4], [16, 8, 16], Cb), el([0, 8, 6], [16, 10, 16], Cb), el([0, 10, 9], [16, 12, 16], Cb),
                                      el([0, 12, 12], [16, 14, 16], Cb), el([1, 8.5, 5.6], [15, 10, 6], Dl), el([1, 10.5, 8.6], [15, 12, 9], Dl),
                                      el([1, 12.5, 11.6], [15, 14, 12], Dl)]),
    "boiler": ("Cold Boiler", [el([2, 2, 1], [14, 15, 15], St), el([1, 3, 2], [15, 14, 14], St), el([3, 0, 3], [5, 2, 5], I), el([11, 0, 3], [13, 2, 5], I),
                               el([3, 0, 11], [5, 2, 13], I), el([11, 0, 11], [13, 2, 13], I), el([6, 10, 0.5], [10, 14, 1], Ck),
                               el([7, 15, 7], [9, 16, 9], Pp), el([5, 4, 0.6], [11, 8, 1], I)]),
    "valve": ("Seized Valve", [el([6, 0, 6], [10, 9, 10], Pp), el([3, 9.5, 7.5], [13, 10.5, 8.5], T), el([7.5, 9.5, 3], [8.5, 10.5, 13], T),
                               el([3, 9, 3], [13, 11, 4], T), el([3, 9, 12], [13, 11, 13], T), el([3, 9, 4], [4, 11, 12], T), el([12, 9, 4], [13, 11, 12], T)]),
    "forklift": ("Abandoned Forklift", [el([1, 1, 1], [15, 7, 15], Fk), el([1, 1, 11], [15, 9, 15], Fk), el([5, 7, 7], [11, 9, 11], Bl),
                                        el([5, 9, 10], [11, 13, 11], Bl), el([7, 7, 3], [8, 11, 4], I), el([5, 11, 2.5], [10, 11.5, 4.5], Bl),
                                        el([1, 7, 1], [2, 16, 2], I), el([14, 7, 1], [15, 16, 2], I), el([1, 9, 13], [2, 16, 14], I), el([14, 9, 13], [15, 16, 14], I),
                                        el([1, 15, 1], [15, 16, 14], I), el([0, 0, 2], [1, 4, 6], Wh), el([15, 0, 2], [16, 4, 6], Wh),
                                        el([0, 0, 10], [1, 4, 14], Wh), el([15, 0, 10], [16, 4, 14], Wh)]),
    "forklift_mast": ("Forklift Mast", [el([2, 0, 13], [4, 16, 15], I), el([12, 0, 13], [14, 16, 15], I), el([2, 14, 13], [14, 15, 15], I),
                                        el([3, 1, 11.5], [13, 6, 13], I), el([4, 0, 1], [6, 1.5, 12], I), el([10, 0, 1], [12, 1.5, 12], I)]),
    "outlet": ("Old Outlet Box", [el([5, 3, 14], [11, 10, 16], P), el([6.5, 7, 13.8], [7.5, 8.5, 14], Bl), el([8.5, 7, 13.8], [9.5, 8.5, 14], Bl),
                                  el([6.5, 4.5, 13.8], [7.5, 6, 14], Bl), el([8.5, 4.5, 13.8], [9.5, 6, 14], Bl), el([7, 10, 15], [9, 16, 16], I)]),
    "clock": ("Stopped Clock", [el([3, 3, 15], [13, 13, 16], Ck)]),
    "lever_box": ("Lever Switch", [el([4, 2, 13], [12, 12, 16], P), el([12, 5, 13], [13, 13, 14], I), el([11.5, 13, 12.5], [13.5, 15, 14.5], Bl)]),
    "button_station": ("Start/Stop Station", [el([5, 3, 14], [11, 13, 16], Yl), el([7, 9, 13.3], [9, 11, 14], G), el([7, 5, 13.3], [9, 7, 14], T)]),
    "wall_shelf": ("Wall Shelf", [el([0, 6, 9], [16, 7, 16], Wd), el([2, 3, 15], [3, 6, 16], I), el([13, 3, 15], [14, 6, 16], I),
                                  el([2, 7, 11], [5, 11, 14], Dr), el([7, 7, 10], [13, 10, 15], C), el([13.5, 7, 11], [15.5, 9, 13], Pp)]),
    "calendar": ("Old Calendar", [el([3, 1, 15.5], [13, 15, 16], Cal)]),
}
for k, (nm, els) in MACH2.items():
    b = "fisher_mill_" + ("dead_generator" if k == "generator" else k)
    mdl(b, TEX, els)
    facing_state(b)
    item(b)
    names[b] = nm

# ------------------------------------------------------------------ the stairwell (third batch, from the stairwell photos)
def handstyle(base, word, colour=(18, 18, 20), size=0.28):
    # thin, loopy, leaning hand-style tags in marker/spray, made-up words
    n = base.shape[0]
    im = Image.fromarray(np.clip(base, 0, 255).astype(np.uint8), "RGB")
    layer = Image.new("RGBA", (n * 2, n * 2), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    for row in range(2):
        w2 = WORDS[(rng.integers(0, len(WORDS)) + row) % len(WORDS)] if row else word
        y = n * (0.35 + row * 0.75)
        d.text((n * 0.15, y), w2, font=font(int(2 * n * size)), fill=colour + (255,), stroke_width=2, stroke_fill=colour + (255,))
        x0 = n * 0.2
        pts = [(x0 + i * n * 0.18, y + n * 0.62 + math.sin(i * 1.7) * n * 0.06) for i in range(9)]
        d.line(pts, fill=colour + (255,), width=4)                      # an underline swoosh
        d.ellipse([x0 - 16, y + n * 0.5, x0 + 8, y + n * 0.72], outline=colour + (255,), width=4)
    layer = layer.rotate(rng.uniform(-14, 14), resample=Image.BICUBIC).resize((n, n), Image.LANCZOS)
    im.paste(layer, (0, 0), layer)
    return np.asarray(im, float)


def bubble(base, word, fill=(232, 232, 226), line=(20, 20, 24), dots=(60, 110, 200)):
    # fat white bubble letters with a black outline and blue dots, like the big piece on the stairs
    n = base.shape[0]
    im = Image.fromarray(np.clip(base, 0, 255).astype(np.uint8), "RGB")
    d = ImageDraw.Draw(im)
    f = font(int(n * 0.33))
    d.text((n * 0.06, n * 0.28), word, font=f, fill=fill, stroke_width=max(3, n // 25), stroke_fill=line)
    a = np.asarray(im, float)
    mask = (np.abs(a - np.array(fill)).sum(-1) < 80)
    for _ in range(160):
        x, y = rng.integers(2, n - 4), rng.integers(2, n - 4)
        if mask[y, x]:
            a[y:y + 3, x:x + 3] = dots
    return a * (1 + noise(n, 1) * 0.04)[..., None]


WORDS = ["SOKO", "VEXA", "NUBI", "TROVE", "ZEPH", "KAYO", "MOLT", "OKRA"]
save("fisher_mill_graffiti_7", handstyle(concrete(), "SOKO"))
save("fisher_mill_graffiti_8", handstyle(concrete(), "NUBI", colour=(40, 90, 200)))
save("fisher_mill_graffiti_9", bubble(concrete(), "VEXA"))
save("fisher_mill_graffiti_10", handstyle(concrete(), "MOLT", colour=(46, 130, 70)))
for k in range(4):
    simple[f"fisher_mill_graffiti_{k + 7}"] = f"Graffitied Concrete ({k + 3})"
    b = f"fisher_mill_graffiti_{k + 7}"
    w(R + f"models/block/{b}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{b}"}})
    w(R + f"blockstates/{b}.json", {"variants": {"": {"model": f"backrooms:block/{b}"}}})
    item(b)
    names[b] = simple[b]


def corrugated(n=64):
    xx = np.arange(n)
    ribs = 1 + 0.2 * np.sin(xx * math.pi / 2.5)[None, :]
    a = np.ones((n, n, 3)) * np.array([128, 132, 130]) * ribs[..., None] * (1 + noise(n, 2) * 0.05)[..., None]
    a *= (1 - 0.3 * np.clip(noise(n, 2) - 0.35, 0, 1))[..., None]         # grime and rust streaks
    a[:, ::16] *= 0.7                                                       # sheet seams
    return a


save("fisher_mill_corrugated", corrugated())
save("fisher_mill_corrugated_tagged_1", handstyle(corrugated(), "TROVE", colour=(232, 232, 226), size=0.24))
save("fisher_mill_corrugated_tagged_2", handstyle(corrugated(), "SOKO", colour=(18, 18, 20)))
for b, nm in (("fisher_mill_corrugated", "Corrugated Sheet Metal"), ("fisher_mill_corrugated_tagged_1", "Tagged Sheet Metal (1)"),
              ("fisher_mill_corrugated_tagged_2", "Tagged Sheet Metal (2)")):
    w(R + f"models/block/{b}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{b}"}})
    w(R + f"blockstates/{b}.json", {"variants": {"": {"model": f"backrooms:block/{b}"}}})
    item(b)
    names[b] = nm

# worn concrete steps, scuffed, with old blue paint drips
st = concrete() * 1.05
for _ in range(6):
    x, y = rng.integers(0, 120), rng.integers(0, 120)
    st[y:y + rng.integers(3, 9), x:x + rng.integers(3, 12)] = st[y:y + 1, x:x + 1] * 0.5 + np.array([70, 110, 170]) * 0.5
save("fisher_mill_stair_concrete", st)
for suffix in ("", "_inner", "_outer"):
    m = json.load(open(R + f"models/block/level0_carpet_stairs{suffix}.json"))
    m["textures"] = {k: "backrooms:block/fisher_mill_stair_concrete" for k in m["textures"]}
    w(R + f"models/block/fisher_mill_concrete_stairs{suffix}.json", m)
st_json = open(R + "blockstates/level0_carpet_stairs.json").read().replace("level0_carpet_stairs", "fisher_mill_concrete_stairs")
open(R + "blockstates/fisher_mill_concrete_stairs.json", "w").write(st_json)
item("fisher_mill_concrete_stairs")
names["fisher_mill_concrete_stairs"] = "Worn Concrete Stairs"

# the handrail: a post on the step's edge, and a pipe sloping up at 45 degrees (canonical: going up to the north);
# the top piece of a flight stops at its post, where it meets the guard rail round the opening
for side, x0 in (("left", 1), ("right", 13)):
    for top in (False, True):
        pipe = el([x0, 14, 8 if top else -3.3], [x0 + 2, 16, 19.3], "#y", rot={"origin": [x0 + 1, 15, 8], "axis": "x", "angle": 45})
        mdl(f"fisher_mill_stair_rail_{side}" + ("_top" if top else ""), {"y": "backrooms:block/fisher_mill_yellow"}, [
            el([x0, 0, 7], [x0 + 2, 16, 9], "#y"),                          # the post, up to the top of the rail
            pipe,
        ])
variants = {}
for f, y in ROT.items():
    for side in ("left", "right"):
        for top in ("false", "true"):
            variants[f"facing={f},right={'true' if side == 'right' else 'false'},top={top}"] = dict(
                {"model": f"backrooms:block/fisher_mill_stair_rail_{side}" + ("_top" if top == "true" else "")}, **({"y": y} if y else {}))
w(R + "blockstates/fisher_mill_stair_rail.json", {"variants": variants})
item("fisher_mill_stair_rail", "fisher_mill_stair_rail_left")
# the guard rail round the opening: rail and posts on the very edge (canonical: the opening is to the north),
# at the handrail's height and on its line, overhanging the edge by a hair
mdl("fisher_mill_guard_rail", {"y": "backrooms:block/fisher_mill_yellow"}, [
    el([0, 14, -3], [16, 16, -1], "#y"),
    el([7, 0, -3], [9, 16, -1], "#y"),
])
facing_state("fisher_mill_guard_rail")
item("fisher_mill_guard_rail")
names["fisher_mill_guard_rail"] = "Guard Rail"
names["fisher_mill_stair_rail"] = "Stair Handrail"

THROW_WORDS = ["FSHR", "DUST", "MLL", "KAYO", "RUST", "ZEPH", "VOID", "OKRA", "SOKO", "VEXA"]
for k in range(10):
    base_tex = brick() if k < 4 else concrete()
    save(f"fisher_mill_graffiti_{k + 1}", throwup(base_tex, THROW_WORDS[k], THROW_PALETTES[k % len(THROW_PALETTES)], size=0.5))
save("fisher_mill_corrugated_tagged_1", throwup(corrugated(), "TROV", THROW_PALETTES[6], size=0.42))
save("fisher_mill_corrugated_tagged_2", throwup(corrugated(), "NUBI", THROW_PALETTES[2], size=0.42))


lang = json.load(open(R + "lang/en_us.json"))
lang.update({"block.backrooms." + b: nm for b, nm in names.items()})
lang["effect.backrooms.fisher_mills_disease"] = "Fisher Mill's Disease"
w(R + "lang/en_us.json", lang)
for t in ("wither_immune.json", "dragon_immune.json"):
    dd = json.load(open(D + t))
    for b in names:
        if "backrooms:" + b not in dd["values"]:
            dd["values"].append("backrooms:" + b)
    w(D + t, dd)
print(len(names), "mill blocks")
