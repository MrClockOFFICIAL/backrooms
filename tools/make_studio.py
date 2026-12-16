#!/usr/bin/env python3
"""The Abandoned Studio (the Level 0 update): white painted walls with a baseboard and a rail, glossy honey floor, grey drop ceiling, panel lights, speakers,
cabinets, a mixing desk, plus the Hollow Suburb ('sub_*', natural colours) and the Red Street ('street_*', normal colours: the red comes from the atmosphere, a client-side tint).
Writes textures, models, blockstates, items, names. Run from the repository root:  python3 tools/make_studio.py
"""
import json

import numpy as np
from PIL import Image, ImageDraw

R = "src/main/resources/assets/backrooms/"
B = R + "textures/block/"
N = 64
rng = np.random.default_rng(2026)


def noisy(a, amt=6):
    return np.clip(a + (rng.random(a.shape[:2]) - 0.5)[..., None] * amt, 0, 255)


def flat(col, amt=5):
    return noisy(np.zeros((N, N, 3)) + np.array(col, float), amt)


def img(a):
    return Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGB")


def wall(kind):
    a = flat((236, 236, 232), 4)
    if kind == "base":
        a[40:] = (226, 226, 222)
        a[40:44] = (200, 200, 196)
        a[:40] *= 0.99
    if kind == "rail":
        a[26:34] = (244, 244, 241)
        a[24:26] = (206, 206, 202)
        a[34:37] = (196, 196, 192)
    return img(a)


def floor():
    a = flat((196, 150, 84), 5)
    for i in range(0, N, 16):                                                  # long planks with the seam between them
        a[i] *= 0.82
    for r in range(4):
        a[r * 16 + 2: r * 16 + 14] *= (0.96 + 0.1 * rng.random())
    a[::16, :] = (110, 78, 40)
    yy = np.linspace(0, 1, N)[:, None, None]
    a = a * (0.93 + 0.1 * np.sin(yy * 20)[..., 0:1])                           # a glossy sheen
    return img(a)


def ceiling():
    a = flat((150, 152, 154), 6)
    a[::32] = (112, 114, 116)
    a[:, ::32] = (112, 114, 116)
    return img(a)


def light():
    a = flat((250, 250, 244), 3)
    a[:3] = a[-3:] = (180, 182, 184)
    a[:, :3] = a[:, -3:] = (180, 182, 184)
    return img(a)


def speaker(face):
    a = flat((22, 22, 24), 5)
    if face:
        im = img(a)
        d = ImageDraw.Draw(im)
        d.ellipse([10, 6, 54, 50], fill=(10, 10, 11), outline=(48, 48, 52))
        d.ellipse([22, 18, 42, 38], fill=(34, 34, 38))
        d.ellipse([29, 25, 35, 31], fill=(60, 60, 64))
        d.ellipse([44, 54, 48, 58], fill=(140, 140, 140))
        return im
    a[:2] = a[-2:] = (44, 44, 48)
    a[:, :2] = a[:, -2:] = (44, 44, 48)
    return img(a)


def cabinet(face):
    a = flat((132, 138, 142), 5)
    im = img(a)
    d = ImageDraw.Draw(im)
    if face:
        d.rectangle([2, 2, 61, 61], outline=(92, 96, 100), width=2)
        d.line([32, 2, 32, 61], fill=(80, 84, 88), width=2)
        d.rectangle([26, 28, 29, 38], fill=(60, 62, 64))
        d.rectangle([35, 28, 38, 38], fill=(60, 62, 64))
    return im


def desk(top):
    a = flat((30, 30, 33), 5)
    im = img(a)
    d = ImageDraw.Draw(im)
    if top:
        for x in range(6, 58, 8):
            d.rectangle([x, 6, x + 3, 40], fill=(60, 60, 64))
            d.rectangle([x, 12 + (x * 7) % 20, x + 3, 16 + (x * 7) % 20], fill=(200, 200, 200))
        for x in range(8, 56, 12):
            d.ellipse([x, 46, x + 6, 52], fill=(190, 40, 30) if x % 24 == 8 else (60, 160, 60))
    return im


def void():
    return img(flat((2, 2, 3), 1))


def tint(a, red):
    if not red:
        return a
    g = a.mean(axis=2, keepdims=True)
    return g * np.array([0.95, 0.12, 0.08]) * 1.1


def pal(red):
    T = lambda c: tint(np.zeros((N, N, 3)) + np.array(c, float), red)
    out = {}
    siding = T((226, 214, 184))
    for r in range(0, N, 8):
        siding[r] *= 0.88
    out["wall"] = img(noisy(siding, 5))
    shingle = T((52, 46, 48))
    for r in range(0, N, 8):
        shingle[r] *= 0.7
        shingle[r:r + 8, ((r // 8) % 2) * 8::16] *= 0.85
    out["roof"] = img(noisy(shingle, 8))
    out["grass"] = img(noisy(T((70, 120, 52)), 14))
    out["path"] = img(noisy(T((150, 148, 140)), 10))
    road = T((40, 40, 44))
    out["road"] = img(noisy(road, 7))
    line = T((40, 40, 44))
    line[28:30, :] = T((230, 190, 40))[28:30, :]
    line[34:36, :] = T((230, 190, 40))[34:36, :]
    out["road_line"] = img(noisy(line, 7))
    out["pavement"] = img(noisy(T((120, 120, 118)), 9))
    out["carpet"] = img(noisy(T((54, 96, 58)), 8))
    out["trim"] = img(noisy(T((240, 238, 232)), 4))
    return out


NAMES = {}
BLOCKS = {}


def cube(name, tex, title):
    BLOCKS[name] = ("cube", tex)
    NAMES[name] = title


def sided(name, front, side, title):
    BLOCKS[name] = ("sided", front, side)
    NAMES[name] = title


def save(im, n):
    im.save(B + n + ".png")


for k, t in (("wall", "Studio Wall"), ("wall_base", "Studio Wall with Baseboard"), ("wall_rail", "Studio Wall with Rail")):
    kind = "" if k == "wall" else k.split("_")[1]
    save(wall(kind), "studio_" + k)
    cube("studio_" + k, "studio_" + k, t)
save(floor(), "studio_floor"); cube("studio_floor", "studio_floor", "Studio Floor")
save(ceiling(), "studio_ceiling"); cube("studio_ceiling", "studio_ceiling", "Studio Ceiling")
save(light(), "studio_light"); cube("studio_light", "studio_light", "Studio Panel Light")
save(speaker(True), "studio_speaker_front"); save(speaker(False), "studio_speaker_side")
sided("studio_speaker", "studio_speaker_front", "studio_speaker_side", "Speaker Cabinet")
save(cabinet(True), "studio_cabinet_front"); save(cabinet(False), "studio_cabinet_side")
sided("studio_cabinet", "studio_cabinet_front", "studio_cabinet_side", "Metal Cabinet")
save(desk(True), "studio_desk_top"); save(desk(False), "studio_desk_side")
BLOCKS["studio_desk"] = ("top", "studio_desk_top", "studio_desk_side"); NAMES["studio_desk"] = "Mixing Desk"
save(void(), "studio_void"); cube("studio_void", "studio_void", "Bottomless Dark")
for prefix, red, label in (("sub", False, "Hollow Suburb "), ("street", False, "Street ")):
    for k, im in pal(red).items():
        save(im, f"{prefix}_{k}")
        cube(f"{prefix}_{k}", f"{prefix}_{k}", label + k.replace("_", " ").title())
# glowing things of the street: a star and a red tree top (the same texture, red)
star = np.zeros((N, N, 3)) + np.array([6, 6, 10.0])
star[28:36, 28:36] = (255, 250, 230)
star[30:34, 22:42] = (255, 250, 230)
star[22:42, 30:34] = (255, 250, 230)
save(img(star), "street_star"); cube("street_star", "street_star", "Star")
leaves = noisy(np.zeros((N, N, 3)) + np.array([52, 100, 40.0]), 40)
save(img(leaves), "street_leaves"); cube("street_leaves", "street_leaves", "Street Leaves")


def w(path, obj):
    with open(path, "w") as fh:
        json.dump(obj, fh, indent=1)


lang = json.load(open(R + "lang/en_us.json"))
for name, spec in BLOCKS.items():
    if spec[0] == "cube":
        w(R + f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "backrooms:block/" + spec[1]}})
        w(R + f"blockstates/{name}.json", {"variants": {"": {"model": f"backrooms:block/{name}"}}})
    elif spec[0] == "top":
        w(R + f"models/block/{name}.json", {"parent": "minecraft:block/cube_column", "textures": {"end": "backrooms:block/" + spec[1], "side": "backrooms:block/" + spec[2]}})
        w(R + f"blockstates/{name}.json", {"variants": {"": {"model": f"backrooms:block/{name}"}}})
    else:                                                                       # a front face that turns with FACING (north = front)
        w(R + f"models/block/{name}.json", {"parent": "minecraft:block/orientable", "textures": {"front": "backrooms:block/" + spec[1], "side": "backrooms:block/" + spec[2], "top": "backrooms:block/" + spec[2]}})
        w(R + f"blockstates/{name}.json", {"variants": {f"facing={f}": dict({"model": f"backrooms:block/{name}"}, **({"y": y} if y else {}))
                                                          for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    if name == "studio_void":
        w(R + f"blockstates/{name}.json", {"variants": {"kind=0": {"model": f"backrooms:block/{name}"}, "kind=1": {"model": f"backrooms:block/{name}"}}})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/{name}"}})
    lang["block.backrooms." + name] = NAMES[name]
open(R + "lang/en_us.json", "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
for p in ("data/minecraft/tags/block/wither_immune.json", "data/minecraft/tags/block/dragon_immune.json"):
    path = "src/main/resources/" + p
    d = json.load(open(path))
    for n in BLOCKS:
        if "backrooms:" + n not in d["values"]:
            d["values"].append("backrooms:" + n)
    open(path, "w").write(json.dumps(d, indent=1))
print(len(BLOCKS), "blocks:", " ".join(BLOCKS))
