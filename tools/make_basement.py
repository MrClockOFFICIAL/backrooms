#!/usr/bin/env python3
"""The Fisher Mill's basements and Momo's den (all original): mud, moss, blood, printed pictures
of Momo, her hoard and nest, the padlocked chest, chalk marks, and the den's three items.

    python3 tools/make_basement.py
"""
import json
import math
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

from make_texture import periodic_noise

R = "src/main/resources/assets/backrooms/"
B = R + "textures/block/"
I = R + "textures/item/"
rng = np.random.default_rng(1951)
ROT = {"north": 0, "east": 90, "south": 180, "west": 270}


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as fh:
        json.dump(obj, fh, indent=1)


def noise(n, s):
    return periodic_noise(rng, (n, n), s)


def save(name, a, mode="RGB"):
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), mode).save(B + name + ".png", optimize=True)


def base_tex(name, size=128):
    return np.asarray(Image.open(B + name + ".png").convert("RGB").resize((size, size)), float)


def moss_mask(n, amount, scale=1.6):
    return np.clip((noise(n, scale) + 0.35 * noise(n, 4) - (1 - amount)) * 3, 0, 1)


def mossy(a, amount):
    n = a.shape[0]
    m = moss_mask(n, amount)[..., None]
    moss = np.array([62, 92, 40]) * (1 + noise(n, 3) * 0.25)[..., None]
    damp = a * 0.72                                                   # damp, darker
    return damp * (1 - m) + moss * m


def model(name, textures, elements):
    w(R + f"models/block/{name}.json", {"parent": "minecraft:block/block", "textures": dict(textures, particle=list(textures.values())[0]), "elements": elements})


def el(fr, to, tex, rot=None, faces=("north", "south", "east", "west", "up", "down")):
    e = {"from": fr, "to": to, "faces": {f: {"texture": tex} for f in faces}}
    if rot:
        e["rotation"] = rot
    return e


def item_block(name, model_name=None):
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/{model_name or name}"}})


names = {}

# ---- mud, mossy walls
n = 64
mud = np.ones((n, n, 3)) * np.array([70, 54, 38]) * (1 + noise(n, 2) * 0.25)[..., None]
wet = np.clip(noise(n, 1.5) - 0.35, 0, 1)[..., None]
mud = mud * (1 - wet * 0.5) + np.array([40, 34, 28]) * wet * 0.5            # puddles
mud[(rng.random((n, n)) < 0.02)] = (110, 96, 80)                            # grit
save("mill_mud", mud)
save("mill_mossy_concrete", mossy(base_tex("mill_concrete"), 0.3))
save("mill_mossy_brick", mossy(base_tex("mill_brick"), 0.28))
for b, nm in (("mill_mud", "Mud"), ("mill_mossy_concrete", "Mossy Concrete"), ("mill_mossy_brick", "Mossy Brick")):
    w(R + f"models/block/{b}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{b}"}})
    w(R + f"blockstates/{b}.json", {"variants": {"": {"model": f"backrooms:block/{b}"}}})
    item_block(b)
    names[b] = nm


# ---- wall decals: moss drapes, blood, posters, chalk (each a plane against the wall, facing north)
def decal_set(block, tex_prefix, count, title, glow=False):
    variants = {}
    for v in range(4):
        tex = f"{tex_prefix}_{v % count}"
        model(f"{block}_{v}", {"t": f"backrooms:block/{tex}"},
              [{"from": [0, 0, 15.9], "to": [16, 16, 15.9], "faces": {"north": {"texture": "#t", "uv": [0, 0, 16, 16]}}}])
        for f, y in ROT.items():
            variants[f"facing={f},variant={v}"] = dict({"model": f"backrooms:block/{block}_{v}"}, **({"y": y} if y else {}))
    w(R + f"blockstates/{block}.json", {"variants": variants})
    item_block(block, f"{block}_0")
    names[block] = title


def moss_drape(v):
    n = 64
    a = np.zeros((n, n, 4))
    m = moss_mask(n, 0.5 + 0.1 * v, 1.2 + 0.4 * v)
    yy = np.linspace(0, 1, n)[:, None]
    m *= np.clip((yy if v % 2 == 0 else 1 - yy) * 1.6, 0, 1)                   # creeping up from the floor, or down from above
    g = noise(n, 3)
    col = np.array([52, 86, 34]) * (1 + 0.3 * g)[..., None]
    a[..., :3] = col
    a[..., 3] = (m > 0.25) * 255
    for _ in range(12):                                                        # trailing strands
        x = rng.integers(0, n)
        top = rng.integers(0, n // 2)
        a[top:top + rng.integers(6, 24), x, :] = (46, 70, 30, 255)
    return a


for v in range(4):
    save(f"mill_moss_drape_{v}", moss_drape(v), "RGBA")
decal_set("mill_moss_drape", "mill_moss_drape", 4, "Moss")


def blood(v):
    n = 64
    im = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    dark, red = (70, 6, 6, 235), (110, 12, 10, 225)
    if v == 0:      # a smear
        for k in range(6):
            y = 20 + k * 3
            d.line([(6, y), (58, y + rng.integers(-6, 6))], fill=red if k % 2 else dark, width=4)
    elif v == 1:    # a splash with drips
        d.ellipse([18, 14, 46, 38], fill=red)
        for _ in range(14):
            a, r = rng.uniform(0, 2 * math.pi), rng.uniform(14, 26)
            x, y = 32 + math.cos(a) * r, 26 + math.sin(a) * r
            d.ellipse([x - 2, y - 2, x + 2, y + 2], fill=red)
        for x in (24, 31, 40):
            d.line([(x, 34), (x, 34 + rng.integers(12, 28))], fill=dark, width=2)
    elif v == 2:    # a handprint, dragged down
        d.ellipse([22, 16, 40, 34], fill=dark)
        for k, (dx, ln) in enumerate(((-9, 12), (-4, 16), (1, 17), (6, 15), (12, 9))):
            d.line([(31 + dx, 18), (31 + dx * 1.3, 18 - ln)], fill=dark, width=4)
        for x in range(24, 40, 3):
            d.line([(x, 34), (x, 34 + rng.integers(8, 26))], fill=red, width=2)
    else:           # long drips from above
        for x in range(4, 60, 5):
            ln = rng.integers(10, 60)
            d.line([(x, 0), (x, ln)], fill=red if x % 2 else dark, width=2)
            d.ellipse([x - 2, ln - 2, x + 2, ln + 2], fill=dark)
    return np.asarray(im.filter(ImageFilter.GaussianBlur(0.4)), float)


for v in range(4):
    save(f"mill_blood_stain_{v}", blood(v), "RGBA")
decal_set("mill_blood_stain", "mill_blood_stain", 4, "Blood Stain")


def momo_portrait(v, n=128):
    """A grainy photocopied picture of Momo: pale veined face, curtain of black hair, bulging eyes, the grin."""
    im = Image.new("RGB", (n, n), (30, 28, 26))
    d = ImageDraw.Draw(im)
    if v == 3:      # a figure at the end of a corridor, flash-lit
        d.polygon([(0, n), (n * 0.35, n * 0.45), (n * 0.65, n * 0.45), (n, n)], fill=(70, 64, 54))
        d.rectangle([n * 0.35, n * 0.18, n * 0.65, n * 0.45], fill=(46, 42, 36))
        d.rectangle([n * 0.46, n * 0.24, n * 0.54, n * 0.52], fill=(16, 14, 14))      # hair
        d.ellipse([n * 0.475, n * 0.27, n * 0.525, n * 0.33], fill=(206, 196, 168))   # face
        d.line([(n * 0.47, n * 0.35), (n * 0.44, n * 0.5)], fill=(190, 180, 156), width=2)
        d.line([(n * 0.53, n * 0.35), (n * 0.56, n * 0.5)], fill=(190, 180, 156), width=2)
    else:
        cx, cy = n / 2, n * (0.5 if v != 2 else 0.55)
        fw = n * (0.36 if v == 0 else 0.48)
        d.rectangle([cx - fw * 1.05, cy - fw * 1.25, cx + fw * 1.05, n], fill=(14, 12, 12))     # hair behind
        d.ellipse([cx - fw / 2, cy - fw * 0.75, cx + fw / 2, cy + fw * 0.7], fill=(206, 196, 168))
        for _ in range(10):                                                                 # veins
            x0, y0 = cx + rng.uniform(-fw / 2.5, fw / 2.5), cy + rng.uniform(-fw / 2, fw / 3)
            d.line([(x0, y0), (x0 + rng.uniform(-8, 8), y0 + rng.uniform(-8, 8))], fill=(140, 120, 150), width=1)
        for ex in (-0.2, 0.2):                                                              # bulging eyes
            ex = cx + ex * fw
            d.ellipse([ex - fw * 0.14, cy - fw * 0.22, ex + fw * 0.14, cy + fw * 0.04], fill=(40, 32, 32))
            d.ellipse([ex - fw * 0.1, cy - fw * 0.18, ex + fw * 0.1, cy], fill=(226, 222, 210))
            d.ellipse([ex - fw * 0.035, cy - fw * 0.12, ex + fw * 0.035, cy - fw * 0.05], fill=(10, 10, 10))
        d.arc([cx - fw * 0.36, cy - fw * 0.05, cx + fw * 0.36, cy + fw * 0.46], 10, 170, fill=(150, 40, 40), width=max(2, n // 40))
        d.line([(cx - fw * 0.3, cy + fw * 0.22), (cx + fw * 0.3, cy + fw * 0.22)], fill=(60, 14, 14), width=1)
        for k in range(26):                                                                 # the fringe
            x = cx - fw * 0.55 + k * fw * 1.1 / 26
            d.line([(x, cy - fw * 0.8), (x + rng.uniform(-3, 3), cy - fw * rng.uniform(0.2, 0.45))], fill=(14, 12, 12), width=2)
        if v == 2:      # flash glare
            d.ellipse([cx - fw * 0.15, cy - fw * 0.65, cx + fw * 0.05, cy - fw * 0.5], fill=(240, 236, 220))
    a = np.asarray(im.convert("L"), float)[..., None].repeat(3, -1)             # photocopied: grey, grainy, a little stretched
    a = a * 0.85 + rng.normal(0, 14, a.shape)
    a = a * np.array([1.0, 0.98, 0.92])
    return a


def poster(v):
    n = 64
    a = np.zeros((n, n, 4))
    paper = np.ones((56, 44, 3)) * np.array([214, 208, 192]) * (1 + noise(56, 2)[:, :44, None] * 0.05)
    pic = np.asarray(Image.fromarray(np.clip(momo_portrait(v), 0, 255).astype(np.uint8)).resize((38, 46)), float)
    paper[4:50, 3:41] = pic
    paper *= (1 - 0.35 * np.clip(noise(56, 2)[:, :44] - 0.35, 0, 1))[..., None]      # damp stains
    a[4:60, 10:54, :3] = paper
    a[4:60, 10:54, 3] = 255
    for (y, x) in ((2, 8), (2, 48), (56, 8), (56, 48)):                          # tape on the corners
        a[y:y + 6, x:x + 8] = (200, 196, 160, 210)
    return a


for v in range(4):
    save(f"mill_momo_poster_{v}", poster(v), "RGBA")
decal_set("mill_momo_poster", "mill_momo_poster", 4, "Printed Picture")


def chalk(v):
    n = 32
    im = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    c = (236, 236, 228, 230)
    if v in (0, 1):     # an arrow (left as you face it, or right)
        d.line([(6, 16), (26, 16)], fill=c, width=2)
        tip = 6 if v == 0 else 26
        sgn = 1 if v == 0 else -1
        d.line([(tip, 16), (tip + 7 * sgn, 10)], fill=c, width=2)
        d.line([(tip, 16), (tip + 7 * sgn, 22)], fill=c, width=2)
    elif v == 2:        # an X
        d.line([(8, 8), (24, 24)], fill=c, width=2)
        d.line([(8, 24), (24, 8)], fill=c, width=2)
    else:               # a ring
        d.ellipse([8, 8, 24, 24], outline=c, width=2)
    a = np.asarray(im, float)
    a[..., 3] *= (rng.random((n, n)) > 0.2)                                    # chalky gaps
    return a


for v in range(4):
    save(f"chalk_mark_{v}", chalk(v), "RGBA")
decal_set("chalk_mark", "chalk_mark", 4, "Chalk Mark")

# ---- hanging moss (crossed planes from the ceiling) and moss on the mud
for v in range(4):
    a = np.zeros((32, 32, 4))
    for _ in range(9):
        x = rng.integers(1, 31)
        ln = rng.integers(10, 32)
        a[0:ln, x] = (46 + rng.integers(0, 20), 76 + rng.integers(0, 24), 30, 255)
        a[0:ln // 2, max(0, x - 1)] = (40, 66, 28, 255)
    save(f"mill_hanging_moss_{v}", a, "RGBA")
    model(f"mill_hanging_moss_{v}", {"t": f"backrooms:block/mill_hanging_moss_{v}"},
          [{"from": [0.8, 0, 8], "to": [15.2, 16, 8], "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": 45}, "shade": False,
            "faces": {"north": {"texture": "#t"}, "south": {"texture": "#t"}}},
           {"from": [8, 0, 0.8], "to": [8, 16, 15.2], "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": 45}, "shade": False,
            "faces": {"east": {"texture": "#t"}, "west": {"texture": "#t"}}}])
w(R + "blockstates/mill_hanging_moss.json", {"variants": {f"variant={v}": {"model": f"backrooms:block/mill_hanging_moss_{v}"} for v in range(4)}})
item_block("mill_hanging_moss", "mill_hanging_moss_0")
names["mill_hanging_moss"] = "Hanging Moss"
car = np.zeros((32, 32, 4))
m = moss_mask(32, 0.55, 1.5)
car[..., :3] = np.array([56, 88, 36])
car[..., 3] = (m > 0.3) * 255
save("mill_moss_carpet", car, "RGBA")
model("mill_moss_carpet", {"t": "backrooms:block/mill_moss_carpet"}, [el([0, 0, 0], [16, 0.5, 16], "#t")])
w(R + "blockstates/mill_moss_carpet.json", {"variants": {"": {"model": "backrooms:block/mill_moss_carpet"}}})
item_block("mill_moss_carpet")
names["mill_moss_carpet"] = "Moss on the Mud"


# ---- her hoard, her nest
def flat(col, amount=0.2, size=16):
    a = np.ones((size, size, 3)) * np.array(col) * (1 + (rng.random((size, size)) - 0.5) * amount)[..., None]
    return a


for nm, col in (("hoard_leather", (60, 40, 28)), ("hoard_fabric", (120, 96, 110)), ("hoard_fabric2", (80, 100, 120)),
                ("hoard_glass", (110, 140, 100)), ("hoard_toy", (190, 60, 50)), ("hoard_toy2", (60, 110, 190)),
                ("hoard_doll", (220, 200, 180)), ("nest_twig", (82, 62, 40)), ("nest_rag", (140, 130, 112))):
    save(nm, flat(col, 0.35))
H = {k: f"backrooms:block/{k}" for k in ("hoard_leather", "hoard_fabric", "hoard_fabric2", "hoard_glass", "hoard_toy", "hoard_toy2", "hoard_doll")}
piles = [
    [el([2, 0, 2], [7, 3, 9], "#hoard_leather"), el([8, 0, 5], [13, 3, 12], "#hoard_leather"), el([4, 3, 4], [9, 5, 10], "#hoard_leather"),
     el([10, 0, 1], [14, 2, 4], "#hoard_fabric")],                                                 # shoes
    [el([2, 0, 2], [6, 4, 6], "#hoard_toy"), el([7, 0, 8], [12, 3, 13], "#hoard_toy2"), el([9, 0, 2], [14, 2, 6], "#hoard_doll"),
     el([10, 2, 3], [12, 5, 5], "#hoard_doll"), el([3, 0, 9], [6, 6, 12], "#hoard_fabric2")],        # toys, a doll
    [el([2, 0, 3], [4, 7, 5], "#hoard_glass"), el([6, 0, 6], [8, 6, 8], "#hoard_glass"), el([10, 0, 2], [12, 8, 4], "#hoard_glass"),
     el([3, 0, 10], [13, 2, 13], "#hoard_glass", rot={"origin": [8, 1, 11], "axis": "y", "angle": 22.5})],   # bottles
    [el([0, 0, 1], [10, 3, 9], "#hoard_fabric"), el([5, 0, 6], [15, 4, 15], "#hoard_fabric2"), el([3, 3, 3], [9, 5, 9], "#hoard_fabric")],   # torn clothes
]
for v, els in enumerate(piles):
    model(f"momo_hoard_{v}", H, els)
w(R + "blockstates/momo_hoard.json", {"variants": {f"variant={v}": {"model": f"backrooms:block/momo_hoard_{v}"} for v in range(4)}})
item_block("momo_hoard", "momo_hoard_0")
names["momo_hoard"] = "Momo's Hoard"
NT = {"twig": "backrooms:block/nest_twig", "rag": "backrooms:block/nest_rag"}
for v in range(4):
    els = [el([0, 0, 0], [16, 1, 16], "#rag")]
    for k in range(7):
        x0, z0 = rng.uniform(0, 12), rng.uniform(0, 12)
        els.append(el([x0, 1, z0], [x0 + rng.uniform(3, 6), 2 + rng.uniform(0, 3), z0 + 1], "#twig",
                      rot={"origin": [8, 1, 8], "axis": "y", "angle": float(rng.choice([-45, -22.5, 0, 22.5, 45]))}))
    els.append(el([3, 1, 3], [13, 3, 13], "#rag"))
    model(f"momo_nest_{v}", NT, els)
w(R + "blockstates/momo_nest.json", {"variants": {f"variant={v}": {"model": f"backrooms:block/momo_nest_{v}"} for v in range(4)}})
item_block("momo_nest", "momo_nest_0")
names["momo_nest"] = "Momo's Nest"

# ---- the den chest: the rusted chest, darker, with a padlock (gone once you've knocked it off)
dark = np.asarray(Image.open(B + "mill_chest.png").convert("RGB"), float) * 0.7
save("momo_den_chest", dark)
lock = flat((150, 120, 70), 0.3, 8)
save("momo_den_lock", lock)
T = {"s": "backrooms:block/momo_den_chest", "l": "backrooms:block/momo_den_lock", "i": "backrooms:block/mill_chest_inside"}
body = [el([1, 0, 2], [15, 8, 14], "#s")]
lid = el([1, 8, 2], [15, 13, 14], "#s")
padlock = [el([6, 4, 0.5], [10, 8, 1.5], "#l"), el([7, 8, 0.8], [7.8, 10, 1.2], "#l"), el([8.2, 8, 0.8], [9, 10, 1.2], "#l"), el([7, 9.5, 0.8], [9, 10, 1.2], "#l")]
model("momo_den_chest_locked", T, body + [lid] + padlock)
model("momo_den_chest", T, body + [lid])
model("momo_den_chest_open", T, body + [el([2, 7.9, 3], [14, 8, 13], "#i", faces=("up",)),
                                        el([1, 8, 2], [15, 13, 14], "#s", rot={"origin": [8, 8, 14], "axis": "x", "angle": 45})])
variants = {}
for f, y in ROT.items():
    for locked in ("true", "false"):
        for op in ("true", "false"):
            for hits in range(5):
                m = "momo_den_chest_locked" if locked == "true" else ("momo_den_chest_open" if op == "true" else "momo_den_chest")
                variants[f"facing={f},hits={hits},locked={locked},open={op}"] = dict({"model": f"backrooms:block/{m}"}, **({"y": y} if y else {}))
w(R + "blockstates/momo_den_chest.json", {"variants": variants})
item_block("momo_den_chest", "momo_den_chest_locked")
names["momo_den_chest"] = "Momo's Chest"

# ---- the den's items
os.makedirs(I, exist_ok=True)


def icon(name, draw, title):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    draw(ImageDraw.Draw(im))
    im.save(I + name + ".png")
    w(R + f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"backrooms:item/{name}"}})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    names["item:" + name] = title


def bell(d):
    d.line([(8, 1), (8, 3)], fill=(150, 30, 40))
    d.polygon([(5, 4), (11, 4), (13, 12), (3, 12)], fill=(150, 140, 110), outline=(80, 70, 50))
    d.ellipse([7, 12, 9, 14], fill=(70, 60, 40))
    d.line([(5, 6), (6, 10)], fill=(200, 196, 170))


def chalk_icon(d):
    d.line([(3, 13), (12, 4)], fill=(236, 236, 228), width=3)
    d.line([(3, 13), (5, 11)], fill=(180, 180, 172), width=3)


def compass(d):
    d.ellipse([2, 2, 13, 13], fill=(90, 70, 40), outline=(50, 36, 20))
    d.ellipse([4, 4, 11, 11], fill=(214, 206, 180))
    d.line([(7, 10), (9, 5)], fill=(170, 30, 30), width=1)
    d.point([(8, 8)], fill=(30, 30, 30))


icon("momos_bell", bell, "Momo's Bell")
icon("wall_chalk", chalk_icon, "Wall Chalk")
icon("lost_compass", compass, "Lost Compass")

# ---- a dead diesel generator for the basement's generator rooms (facing north, the control panel on the front)
GT = {"green": "backrooms:block/mill_green", "iron": "backrooms:block/mill_rust_iron", "motor": "backrooms:block/mill_motor",
      "tank": "backrooms:block/mill_tank", "steel": "backrooms:block/mill_steel", "dial": "backrooms:block/mill_dial",
      "panel": "backrooms:block/mill_panel"}
model("mill_generator", GT, [
    el([0, 0, 1], [16, 1, 15], "#iron"),                       # the skid
    el([1, 1, 3], [9, 10, 13], "#green"),                      # the engine
    el([0.5, 2, 4], [1, 9, 12], "#steel"),                     # radiator grille
    el([9, 2, 4], [15, 10, 12], "#motor"),                     # the alternator
    el([2, 10, 4], [8, 12, 12], "#tank"),                      # day tank on top
    el([10, 10, 9], [12, 16, 11], "#steel"),                   # exhaust stack
    el([9.5, 15, 8.5], [12.5, 16, 11.5], "#iron"),             # rain cap
    el([10, 4, 2.4], [14, 9, 4], "#panel"),                    # control box
    el([10.5, 5, 2], [13.5, 8, 2.4], "#dial"),                 # gauges
])
w(R + "blockstates/mill_generator.json", {"variants": {f"facing={f}": dict({"model": "backrooms:block/mill_generator"}, **({"y": y} if y else {}))
                                                       for f, y in {"north": 0, "east": 90, "south": 180, "west": 270}.items()}})
item_block("mill_generator")
names["mill_generator"] = "Dead Generator"

lang = json.load(open(R + "lang/en_us.json"))
for k, v in names.items():
    lang[("item.backrooms." + k[5:]) if k.startswith("item:") else ("block.backrooms." + k)] = v
lang["entity.backrooms.momoling"] = "Momoling"
w(R + "lang/en_us.json", lang)
for t in ("wither_immune.json", "dragon_immune.json"):
    p = "src/main/resources/data/minecraft/tags/block/" + t
    dd = json.load(open(p))
    for k in names:
        if not k.startswith("item:") and "backrooms:" + k not in dd["values"]:
            dd["values"].append("backrooms:" + k)
    w(p, dd)
print(len(names), "basement and den things")
