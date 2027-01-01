#!/usr/bin/env python3
"""The Lattice, redone: its beams' skins (nearly flat, with a fine cast grain), the darker ones that stand in shadow, and its stairs. Sounds, plates and the black block: make_lattice.py (run that first).

    python3 tools/make_lattice_remodel.py
"""
import json
import os

import numpy as np
from PIL import Image, ImageDraw

R, B = "src/main/resources/assets/backrooms/", "backrooms:block/"
rng = np.random.default_rng(4141)
lang = json.load(open(R + "lang/en_us.json"))


def w(path, obj):
    os.makedirs(os.path.dirname(R + path), exist_ok=True)
    json.dump(obj, open(R + path, "w"), indent=1)


def item(name, title):
    w(f"items/{name}.json", {"model": {"type": "minecraft:model", "model": B + name}})
    lang[f"block.backrooms.{name}"] = title


def skin(name, title, col, grain):
    """Cast and rubbed smooth: a fine grain, a few pinholes, no edge to see where one block ends."""
    n = 32
    a = rng.normal(0, 1, (n, n))
    for _ in range(2):
        a = (a + np.roll(a, 1, 0) + np.roll(a, 1, 1) + np.roll(a, (1, 1), (0, 1))) / 4 * 1.5
    a = a / a.std() * grain
    holes = rng.random((n, n)) > .994
    im = np.clip(np.array(col, float) + a[..., None] - holes[..., None] * grain * 5, 0, 255)
    Image.fromarray(np.dstack([im, np.full((n, n), 255)]).round().astype(np.uint8)).save(R + f"textures/block/{name}.png")
    w(f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": B + name}})
    w(f"blockstates/{name}.json", {"variants": {"": {"model": B + name}}})
    item(name, title)


def stairs(name, title, tex):
    for kind, parent in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
        w(f"models/block/{name}{kind}.json", {"parent": f"minecraft:block/{parent}", "textures": {"bottom": B + tex, "top": B + tex, "side": B + tex}})
    v = {}
    for facing, y in {"east": 0, "south": 90, "west": 180, "north": 270}.items():
        for half in ("bottom", "top"):
            for shape, k, ex in (("straight", "", 0), ("inner_left", "_inner", -90), ("inner_right", "_inner", 0), ("outer_left", "_outer", -90), ("outer_right", "_outer", 0)):
                yy = (y + ex + (90 if half == "top" and shape != "straight" else 0)) % 360
                for wl in ("false", "true"):
                    v[f"facing={facing},half={half},shape={shape},waterlogged={wl}"] = {"model": B + name + k} | ({"y": yy} if yy else {}) | (
                        {"x": 180} if half == "top" else {}) | ({"uvlock": True} if yy or half == "top" else {})
    w(f"blockstates/{name}.json", {"variants": v})
    item(name, title)


skin("lattice_black", "Lattice Beam (Black)", (17, 17, 19), .9)
skin("lattice_white", "Lattice Beam (White)", (212, 212, 216), 1.3)
skin("lattice_gray", "Lattice Beam (Gray)", (112, 114, 121), 1.6)
skin("lattice_white_shade", "Lattice Beam (White, in Shadow)", (150, 152, 162), 1.3)
skin("lattice_gray_shade", "Lattice Beam (Gray, in Shadow)", (72, 74, 82), 1.4)
skin("lattice_slat", "Lattice Slat", (200, 200, 205), 1.1)
for c in ("White", "Gray", "Black"):
    stairs(f"lattice_{c.lower()}_stairs", f"Lattice Stairs ({c})", f"lattice_{c.lower()}")



def tex(name, im):
    Image.fromarray(np.dstack([np.clip(im, 0, 255), np.full(im.shape[:2], 255)]).round().astype(np.uint8)).save(R + f"textures/block/{name}.png")


# bowls: turned wood, dull with old food; one, three and a heap
g = rng.normal(0, 6, (32, 32, 1)) + np.sin(np.arange(32) * .9)[:, None, None] * 5
tex("lattice_bowl", np.array((116, 84, 54.)) + g)
tex("lattice_bowl_in", np.array((78, 60, 44.)) + rng.normal(0, 9, (32, 32, 1)))


def bowl(x, y, z, s=5.0, turn=0.0):
    """A bowl: a foot, a floor, four sides that lean out."""
    f = {d: {"texture": "#a", "uv": [0, 0, 8, 4]} for d in ("north", "south", "east", "west", "up", "down")}
    rot = {"origin": [x, y, z], "axis": "y", "angle": turn}
    out = [{"from": [x - s * .55, y, z - s * .55], "to": [x + s * .55, y + 1, z + s * .55], "rotation": rot, "faces": f | {"up": {"texture": "#b", "uv": [0, 0, 8, 8]}}}]
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        a, b = [x - s * .8, y + .6, z - s * .8], [x + s * .8, y + 3.2, z + s * .8]
        i, d = (0, dx) if dx else (2, dz)
        c = (x, 0, z)[i]
        a[i], b[i] = (c + s * .55, c + s * .8) if d > 0 else (c - s * .8, c - s * .55)
        out.append({"from": a, "to": b, "rotation": rot, "faces": f})
    return out


few = [bowl(8, 0, 8, 6, 22.5), bowl(5, 0, 5, 4.6) + bowl(11, 0, 9.5, 5, 22.5) + bowl(5, 3, 5, 4.4, 22.5), []]
for i in range(15):
    few[2] += bowl(3.5 + rng.random() * 9, i // 4 * 3.4, 3.5 + rng.random() * 9, 4 + rng.random() * 1.2, float(rng.choice([-22.5, 0, 22.5, 45])))
for i, e in enumerate(few):
    w(f"models/block/lattice_bowls{i + 1}.json", {"parent": "minecraft:block/block", "textures": {"a": B + "lattice_bowl", "b": B + "lattice_bowl_in", "particle": B + "lattice_bowl"}, "elements": e})
w("blockstates/lattice_bowls.json", {"variants": {f"bowls={i}": ([{"model": B + f"lattice_bowls{i}", "y": y} if y else {"model": B + f"lattice_bowls{i}"} for y in (0, 90, 180, 270)]) for i in (1, 2, 3)}})
item("lattice_bowls", "Bowls")
w("items/lattice_bowls.json", {"model": {"type": "minecraft:model", "model": B + "lattice_bowls2"}})

# what he has scratched in the cage's wall: the clock guys, and lines he kept count with. 3 x 2 blocks.
W, H = 192, 128
im = Image.new("L", (W, H), 0)
dr = ImageDraw.Draw(im)


def scratch(pts, n=3):
    for _ in range(n):
        p = [(x + rng.normal(0, .8), y + rng.normal(0, .8)) for x, y in pts]
        dr.line(p, fill=int(120 + rng.random() * 135), width=1)


def ring(x, y, r):
    t = np.linspace(0, 2 * np.pi * 1.05, 22)
    scratch([(x + np.cos(a) * r * (1 + .05 * np.sin(3 * a)), y + np.sin(a) * r) for a in t], 4)


for x, y, r in ((44, 52, 17), (104, 46, 21), (158, 66, 13)):                 # a bar, a round body with an L of hands, arms, two legs
    scratch([(x - r * 1.3, y - r * 1.5), (x + r * 1.3, y - r * 1.5)], 5)
    scratch([(x, y - r * 1.5), (x, y - r)])
    ring(x, y, r)
    scratch([(x, y - r * .6), (x, y), (x + r * .5, y)], 5)
    scratch([(x - r, y), (x - r * 1.6, y + r)])
    scratch([(x + r, y), (x + r * 1.6, y + r)])
    scratch([(x - r * .4, y + r), (x - r * .7, y + r * 2)])
    scratch([(x + r * .4, y + r), (x + r * .7, y + r * 2)])
for i in range(31):
    x = 12 + i * 5.4 + rng.normal(0, .7)
    if i % 5 == 4:
        scratch([(x - 24, 121), (x - 2, 107)], 2)
    else:
        scratch([(x, 106 + rng.random() * 3), (x + rng.normal(0, 1), 122)], 2)
m = np.asarray(im, float)[..., None] / 255
base = np.array(Image.open(R + "textures/block/lattice_gray.png").convert("RGB"), float)
wall = np.tile(base, (4, 6, 1))
wall = wall * (1 - m) + np.array((186, 184, 180.)) * m
wall -= np.roll(m, 1, 0) * (1 - m) * 34
for k in range(6):
    x, y = k % 3, k // 3
    tex(f"lattice_scratched_{k}", wall[y * 64:y * 64 + 64, x * 64:x * 64 + 64])
    w(f"models/block/lattice_scratched_{k}.json", {"parent": "minecraft:block/orientable", "textures": {"front": B + f"lattice_scratched_{k}", "side": B + "lattice_gray", "top": B + "lattice_gray", "particle": B + "lattice_gray"}})
w("blockstates/lattice_scratched.json", {"variants": {f"part={k}": {"model": B + f"lattice_scratched_{k}", "y": 270} for k in range(6)}})
item("lattice_scratched", "Scratched Lattice Beam")
w("items/lattice_scratched.json", {"model": {"type": "minecraft:model", "model": B + "lattice_scratched_1"}})

# the mirror's back: three boards in a frame, a batten across, a wire
pl = np.zeros((64, 32, 3)) + (104, 82, 60)
pl += rng.normal(0, 5, (64, 32, 1)) + np.repeat(rng.normal(0, 7, (1, 32, 1)), 64, 0)
pl[:, (10, 21)] -= 40
tex("lattice_mirror_back", pl)
tex("lattice_mirror_frame", np.array((62, 45, 32.)) + rng.normal(0, 5, (32, 32, 1)))
F = {d: {"texture": "#f", "uv": [0, 0, 4, 16]} for d in ("north", "south", "east", "west", "up", "down")}
w("models/block/lattice_mirror.json", {"parent": "minecraft:block/block", "textures": {"f": B + "lattice_mirror_frame", "b": B + "lattice_mirror_back", "particle": B + "lattice_mirror_frame"}, "elements": [
    {"from": [2, 1, 1], "to": [14, 30, 2], "faces": F | {"south": {"texture": "#b", "uv": [0, 0, 16, 16]}}},
    *[{"from": a, "to": b, "faces": F} for a, b in (([1, 0, .4], [2.4, 31, 3]), ([13.6, 0, .4], [15, 31, 3]), ([2.4, 0, .4], [13.6, 1.4, 3]), ([2.4, 29.6, .4], [13.6, 31, 3]), ([2.4, 20, 2], [13.6, 22, 2.7]), ([2.4, 8, 2], [13.6, 10, 2.7]))]]})
w("blockstates/lattice_mirror.json", {"variants": {"": {"model": B + "lattice_mirror"}}})
item("lattice_mirror", "Mirror (Turned to the Wall)")

D = "src/main/resources/data/minecraft/tags/block/"
for f in ("wither_immune.json", "dragon_immune.json"):
    t = json.load(open(D + f))
    if "backrooms:lattice_gray" in t["values"]:
        for n in ("white_shade", "gray_shade", "white_stairs", "gray_stairs", "black_stairs", "bowls", "scratched", "mirror"):
            if (v := "backrooms:lattice_" + n) not in t["values"]:
                t["values"].append(v)
        json.dump(t, open(D + f, "w"), indent=1)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1, ensure_ascii=False)
print("lattice remodel assets written")
