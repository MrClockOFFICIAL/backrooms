#!/usr/bin/env python3
"""Everything the Fisher Mill looks like: textures, block models, blockstates, items,
names and tags. The graffiti is made-up tags and throw-ups (no real words copied).

    python3 tools/make_mill.py
"""
import json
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


save("mill_brick", brick())
save("mill_concrete", concrete())
save("mill_planks", planks())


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
    save(f"mill_graffiti_{k + 1}", graffiti(brick(), k))
for k in range(2):
    save(f"mill_graffiti_{k + 5}", graffiti(concrete(), k + 4))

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


save("mill_rust_iron", rust())
save("mill_tank", rust(base=(150, 58, 40), amount=0.4))
save("mill_motor", rust(base=(78, 92, 104), amount=0.25))
save("mill_panel", rust(base=(112, 116, 112), amount=0.25))
save("mill_wheel", rust(base=(40, 38, 36), amount=0.5))
save("rusted_pipe", rust(base=(120, 60, 40), amount=0.7))
duct = np.ones((64, 64, 3)) * np.array([176, 180, 178]) * (1 + noise(64, 2) * 0.05)[..., None]
duct[::16] *= 0.75
save("mill_duct", duct)
wood = planks(64) * 0.9
wood[8:56:12, 4:60] *= 0.75                                              # cabinet panel lines
save("mill_wood", wood)

# storage-room materials
sack = np.ones((64, 64, 3)) * np.array([198, 184, 152]) * (1 + noise(64, 1) * 0.06)[..., None]
yy, xx = np.mgrid[0:64, 0:64]
sack *= (1 - 0.08 * ((xx + yy) % 2))[..., None]                          # weave
sack[28:36, 10:54] *= np.array([0.75, 0.82, 0.95])                       # a faded stencilled band
sack = sack * (1 - 0.25 * np.clip(noise(64, 2) - 0.3, 0, 1))[..., None]
save("mill_sack", sack)
crate = planks(64) * 1.35
crate[0:3] *= 0.6; crate[-3:] *= 0.6; crate[:, :3] *= 0.6; crate[:, -3:] *= 0.6
for k in range(64): crate[k, max(0, k - 2):k + 2] *= 0.8                 # a diagonal brace
save("mill_crate", crate)
save("mill_steel", rust(base=(128, 132, 132), amount=0.2))
peg = np.ones((64, 64, 3)) * np.array([128, 96, 64]) * (1 + noise(64, 1) * 0.06)[..., None]
peg[2::6, 2::6] = (40, 30, 22)
save("mill_pegboard", peg)
save("mill_drum", rust(base=(52, 78, 104), amount=0.45))
save("mill_belt", np.ones((32, 32, 3)) * np.array([58, 40, 30]) * (1 + noise(32, 1) * 0.1)[..., None])

# bare bulb: glass and a black cord
bulb = np.ones((16, 16, 3)) * np.array([255, 236, 190])
save("mill_bulb_glass", bulb)
save("mill_cord", np.ones((16, 16, 3)) * 30)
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
    Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGBA").save(B + "mill_debris.png", optimize=True)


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
save("mill_crawl_hole", holed(brick()))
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
simple = {"mill_brick": "Mill Brick", "mill_concrete": "Stained Concrete", "mill_planks": "Mill Floorboards",
          "fisher_mill_generator": "Fisher Mill Generator"}
for k in range(4): simple[f"mill_graffiti_{k + 1}"] = f"Graffitied Brick ({k + 1})"
for k in range(2): simple[f"mill_graffiti_{k + 5}"] = f"Graffitied Concrete ({k + 1})"
for b, nm in simple.items():
    w(R + f"models/block/{b}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{b}"}})
    w(R + f"blockstates/{b}.json", {"variants": {"": {"model": f"backrooms:block/{b}"}}})
    item(b)
    names[b] = nm

# stairs from the floorboards, like the carpet stairs
for suffix in ("", "_inner", "_outer"):
    m = json.load(open(R + f"models/block/level0_carpet_stairs{suffix}.json"))
    m["textures"] = {k: "backrooms:block/mill_planks" for k in m["textures"]}
    w(R + f"models/block/mill_stairs{suffix}.json", m)
st = open(R + "blockstates/level0_carpet_stairs.json").read().replace("level0_carpet_stairs", "mill_stairs")
open(R + "blockstates/mill_stairs.json", "w").write(st)
item("mill_stairs")
names["mill_stairs"] = "Mill Stairs"

# crawl holes: the hole on the front, plain wall elsewhere
for b, side in (("crawl_hole", "level0_wallpaper"), ("mill_crawl_hole", "mill_brick")):
    w(R + f"models/block/{b}.json", {"parent": "minecraft:block/orientable", "textures": {
        "front": f"backrooms:block/{b}", "side": f"backrooms:block/{side}", "top": f"backrooms:block/{side}"}})
    facing_state(b)
    item(b)
names["crawl_hole"] = "Crawl Hole"
names["mill_crawl_hole"] = "Crawl Hole (Mill)"

# plywood: a thin sheet against the far side
mdl("plywood", {"p": "backrooms:block/plywood"}, [el([0, 0, 13], [16, 16, 16], "#p")])
facing_state("plywood")
item("plywood")
names["plywood"] = "Plywood"

# pipes and ducts along an axis
for b, rad, tex in (("rusted_pipe", 2.5, "rusted_pipe"), ("mill_duct", 5, "mill_duct")):
    a0, a1 = 8 - rad, 8 + rad
    els = [el([a0, 0, a0], [a1, 16, a1], "#t")]
    if b == "mill_duct":
        els.append(el([a0 - 0.5, 7, a0 - 0.5], [a1 + 0.5, 9, a1 + 0.5], "#t"))   # a seam band
    mdl(b, {"t": f"backrooms:block/{tex}"}, els)
    w(R + f"blockstates/{b}.json", {"variants": {"axis=y": {"model": f"backrooms:block/{b}"},
                                                  "axis=x": {"model": f"backrooms:block/{b}", "x": 90, "y": 90},
                                                  "axis=z": {"model": f"backrooms:block/{b}", "x": 90}}})
    item(b)
names["rusted_pipe"] = "Rusted Pipe"
names["mill_duct"] = "Mill Duct"

mdl("mill_bulb", {"g": "backrooms:block/mill_bulb_glass", "c": "backrooms:block/mill_cord"},
    [el([7.75, 9, 7.75], [8.25, 16, 8.25], "#c"), el([7, 7, 7], [9, 9, 9], "#c"), el([6.5, 2.5, 6.5], [9.5, 7, 9.5], "#g")])
w(R + "blockstates/mill_bulb.json", {"variants": {"": {"model": "backrooms:block/mill_bulb"}}})
item("mill_bulb")
names["mill_bulb"] = "Bare Bulb"
mdl("mill_debris", {"d": "backrooms:block/mill_debris"}, [el([0, 0, 0], [16, 1, 16], "#d")])
w(R + "blockstates/mill_debris.json", {"variants": {"": {"model": "backrooms:block/mill_debris"}}})
item("mill_debris")
names["mill_debris"] = "Debris"

# machines (drawn facing north)
I, Wd, T, M, P, Wh = "#iron", "#wood", "#tank", "#motor", "#panel", "#wheel"
S, C, St, Pg, Dr, Bl, Pp = "#sack", "#crate", "#steel", "#peg", "#drum", "#belt", "#pipe"
TEX = {"iron": "backrooms:block/mill_rust_iron", "wood": "backrooms:block/mill_wood", "tank": "backrooms:block/mill_tank",
       "motor": "backrooms:block/mill_motor", "panel": "backrooms:block/mill_panel", "wheel": "backrooms:block/mill_wheel",
       "sack": "backrooms:block/mill_sack", "crate": "backrooms:block/mill_crate", "steel": "backrooms:block/mill_steel",
       "peg": "backrooms:block/mill_pegboard", "drum": "backrooms:block/mill_drum", "belt": "backrooms:block/mill_belt",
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
    b = "mill_" + k
    mdl(b, TEX, els)
    facing_state(b)
    item(b)
    names[b] = nm

lang = json.load(open(R + "lang/en_us.json"))
lang.update({"block.backrooms." + b: nm for b, nm in names.items()})
w(R + "lang/en_us.json", lang)
for t in ("wither_immune.json", "dragon_immune.json"):
    dd = json.load(open(D + t))
    for b in names:
        if "backrooms:" + b not in dd["values"]:
            dd["values"].append("backrooms:" + b)
    w(D + t, dd)
print(len(names), "mill blocks")
