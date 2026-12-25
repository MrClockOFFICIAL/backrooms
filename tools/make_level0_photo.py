#!/usr/bin/env python3
"""The Photo's own materials (24 Dec, after the author's photograph): the cream paper with its columns of small grey leaves in arrowheads,
its low skirting board and plain top, the tan carpet, the plain ceiling, the bare strip lights, the thin rail low on the walls, and a wall with one olive end.

Run it before make_arches.py, make_crawl_holes_and_grate.py and make_outlet_hole.py (they read the paper it makes).

    PYTHONPATH=tools python3 tools/make_level0_photo.py
"""
import json

import numpy as np
from PIL import Image

import make_level0_floors as floors
import make_wallpapers as mw
import make_wallpapers2 as w2
from make_texture import periodic_noise

R = "src/main/resources/assets/backrooms/"
T = R + "textures/block/"
N = 512
CREAM = (250, 247, 192)
rng = np.random.default_rng(2412)
mw.rng = np.random.default_rng(2413)


def save(name, img):
    Image.fromarray(np.clip(img, 0, 255).round().astype(np.uint8), "RGB").save(T + name + ".png", optimize=True)


def cream():
    img = mw.paper(CREAM, mottle=0.012, grain=0.012)
    x, y = mw.grid()
    band = 0.5 + 0.5 * np.cos((x % 128) / 128 * 2 * np.pi)                         # plain, lighter stripes between the columns
    img = mw.blend(img, mw.down(np.clip(band * 1.6 - 0.9, 0, 1)), (255, 253, 206), 0.55)
    ink = np.zeros_like(x)
    P, Q = 128, 512 / 6
    for col in range(4):
        cx = (col + 0.5) * P
        for row in range(6):
            cy = (row + (0.5 if col % 2 else 0)) * Q
            for side in (-1, 1):
                for deep, n in enumerate((9, 8, 5)):                                 # an arrowhead of broken specks, three deep, its arms running down beside the plain bar under it
                    for k in range(n):
                        t = (k + rng.uniform(0, 0.8)) / 9
                        lx = cx + side * (3 + 52 * t ** 0.8 - deep * 3) + rng.uniform(-4, 4)
                        ly = cy - 40 + 70 * t + deep * 11 + rng.uniform(-5, 5)
                        a = side * rng.uniform(0.2, 1.5)
                        dx, dy = mw.wrapped(x - lx), mw.wrapped(y - ly)
                        u, v = dx * np.cos(a) + dy * np.sin(a), -dx * np.sin(a) + dy * np.cos(a)
                        rr = rng.uniform(3.4, 5.6)
                        ink = np.maximum(ink, ((u / (rr * 1.3)) ** 2 + (v / (rr * 0.8)) ** 2 < 1) * rng.uniform(0.4, 1))
    img = mw.blend(img, mw.down(ink), (150, 150, 146), 0.44)
    save("level0_wallpaper_cream", img)
    # its lowest block: a low cream skirting board with a dark line over it, no more; and nothing at all at the top
    low, h = img.copy(), 44
    low[N - h:] = np.array([232, 224, 160]) * (1 + periodic_noise(rng, (h, N), 5)[..., None] * 0.015)
    low[N - h:N - h + 5] *= 0.72
    low[N - 5:] *= 0.7
    save("level0_wallpaper_cream_baseboard", low)
    save("level0_wallpaper_cream_crown", img)


def ceiling():
    img = np.array([222, 214, 146.]) * (1 + periodic_noise(rng, (N, N), 50) * 0.012 + rng.standard_normal((N, N)) * 0.02)[..., None]
    save("level0_ceiling_plain", img)
    return img


def strips(tile):
    """A bare lens in the ceiling, four times as long as it is wide; along x, and along z."""
    yy, xx = np.mgrid[0:N, 0:N]
    for on in (True, False):
        img = tile.copy()
        frame = (np.abs(yy - N / 2) < 74) & (xx > 6) & (xx < N - 6)
        lens = (np.abs(yy - N / 2) < 62) & (xx > 16) & (xx < N - 16)
        img[frame] = (206, 200, 160)
        img[lens] = (255, 255, 246) if on else (158, 158, 140)
        for style, a in ((4, img), (5, img.transpose(1, 0, 2))):
            name = f"level0_light_s{style}" + ("" if on else "_off")
            save(name, a)
            json.dump(json.loads(open(R + "models/block/level0_light.json").read().replace("backrooms:block/level0_light", "backrooms:block/" + name)),
                      open(R + f"models/block/{name}.json", "w"), indent=2)
    for blk in ("level0_light", "level0_flickering_light"):
        p = R + f"blockstates/{blk}.json"
        d = json.load(open(p))
        for style in (4, 5):
            for lit in ("true", "false"):
                for off in ("false", "true"):
                    d["variants"][f"lit={lit},switched_off={off},style={style}"] = {"model": f"backrooms:block/level0_light_s{style}" + ("" if lit == "true" else "_off")}
        json.dump(d, open(p, "w"), indent=2)


def pieces():
    save("level0_wall_rail", (np.array([176, 160, 96.]) * (1 + periodic_noise(rng, (64, 64), 4) * 0.03)[..., None]))
    save("level0_wall_olive", np.array([168, 158, 34.]) * (1 + periodic_noise(rng, (N, N), 60) * 0.02 + rng.standard_normal((N, N)) * 0.012)[..., None])
    turn = {"north": 0, "east": 90, "south": 180, "west": 270}
    tex = {"r": "backrooms:block/level0_wall_rail", "particle": "backrooms:block/level0_wall_rail"}
    box = lambda a, b: {"from": a, "to": b, "faces": {f: {"texture": "#r", "uv": [0, 0, 16, 1]} for f in ("north", "south", "east", "west", "up", "down")}}
    # the walls are 6 thick, down the middle of their block: 5 in from its edge, so what hangs on them stands 5 past its own
    rail = box([0, 3.6, 20.2], [16, 4.6, 21])
    # (facing north: the wall is behind it, to the south; the corner has the other wall to the east, the left of somebody looking at it)
    cream, low, olive = "backrooms:block/level0_wallpaper_cream", "backrooms:block/level0_wallpaper_cream_baseboard", "backrooms:block/level0_wall_olive"
    plate = lambda a, b, t: {"from": a, "to": b, "faces": {f: {"texture": t} for f in ("north", "east", "west", "up", "down")}}
    models = {"level0_wall_rail": {"parent": "minecraft:block/block", "textures": tex, "elements": [rail]},
              "level0_wall_rail_corner": {"parent": "minecraft:block/block", "textures": tex, "elements": [box([0, 3.6, 20.2], [21, 4.6, 21]), box([20.2, 3.6, 0], [21, 4.6, 20.2])]},
              "level0_small_outlet": {"parent": "minecraft:block/block", "textures": {"p": "backrooms:block/level0_small_outlet", "particle": "backrooms:block/level0_small_outlet"},
                                      "elements": [{"from": [6.2, 3.2, 20.6], "to": [9.8, 8.8, 21], "faces": dict({f: {"texture": "#p", "uv": [0, 0, 16, 1]} for f in ("east", "west", "up", "down")}, north={"texture": "#p", "uv": [0, 0, 16, 16]})}]},
              "level0_wall_olive": {"parent": "minecraft:block/block", "textures": {"c": cream, "o": olive, "particle": cream},
                                    "elements": [{"from": [5, 0, 0], "to": [11, 16, 16], "faces": {"north": {"texture": "#o"}, "south": {"texture": "#c"}, "east": {"texture": "#c"}, "west": {"texture": "#c"}}}]}}
    # the thin wall, for each set of sides it reaches; no faces where one piece meets another
    piece = {1: ([5, 0, 0], [11, 16, 5]), 2: ([11, 0, 5], [16, 16, 11]), 4: ([5, 0, 11], [11, 16, 16]), 8: ([0, 0, 5], [5, 16, 11])}
    side, across = {1: "north", 2: "east", 4: "south", 8: "west"}, {1: ("east", "west"), 4: ("east", "west"), 2: ("north", "south"), 8: ("north", "south")}
    variants = {}
    for m in range(1, 16):
        el = [{"from": [5, 0, 5], "to": [11, 16, 11], "faces": {side[b]: {"texture": "#c"} for b in piece if not m & b}}]
        for b, (lo, hi) in piece.items():
            if m & b:
                el.append({"from": lo, "to": hi, "faces": dict({f: {"texture": "#c"} for f in across[b]}, **{side[b]: {"texture": "#c", "cullface": side[b]}})})
        el = [e for e in el if e["faces"]]
        for l, t in ((0, cream), (1, low)):
            name = f"level0_thin_wall_{m}" + ("_low" if l else "")
            json.dump({"parent": "minecraft:block/block", "textures": {"c": t, "particle": cream}, "elements": el}, open(R + f"models/block/{name}.json", "w"), indent=1)
            variants[f"low={l},sides={m}"] = {"model": "backrooms:block/" + name}
    json.dump({"variants": variants}, open(R + "blockstates/level0_thin_wall.json", "w"), indent=1)
    json.dump({"model": {"type": "minecraft:model", "model": "backrooms:block/level0_thin_wall_10"}}, open(R + "items/level0_thin_wall.json", "w"), indent=2)
    out = np.ones((96, 64, 3)) * (226, 216, 158)
    yy, xx = np.mgrid[0:96, 0:64]
    out[(xx < 2) | (xx > 61) | (yy < 2) | (yy > 93)] *= 0.8
    for cy in (28, 68):
        out[(np.hypot(xx - 32, (yy - cy) * 1.1) < 17)] *= 0.93
        for cx in (25, 39):
            out[(np.abs(xx - cx) < 2) & (np.abs(yy - cy + 3) < 6)] = (52, 46, 30)
        out[np.hypot(xx - 32, yy - cy - 9) < 3] = (52, 46, 30)
    save("level0_small_outlet", out)
    names = {"level0_wall_rail": "Wall Rail", "level0_wall_rail_corner": "Wall Rail Corner", "level0_wall_olive": "Olive-Ended Wall", "level0_ceiling_plain": "Plain Ceiling", "level0_small_outlet": "Small Outlet", "level0_thin_wall": "Thin Wall"}
    lang = json.load(open(R + "lang/en_us.json"))
    for n, title in names.items():
        lang["block.backrooms." + n] = "Backrooms Level 0 " + title
        if n == "level0_thin_wall":
            continue
        json.dump(models.get(n, {"parent": "minecraft:block/cube_all", "textures": {"all": "backrooms:block/" + n}}), open(R + f"models/block/{n}.json", "w"), indent=2)
        v = {"": {"model": "backrooms:block/" + n}} if n not in models else {f"facing={f}": dict({"model": "backrooms:block/" + n}, **({"y": a} if a else {})) for f, a in turn.items()}
        json.dump({"variants": v}, open(R + f"blockstates/{n}.json", "w"), indent=2)
        json.dump({"model": {"type": "minecraft:model", "model": "backrooms:block/" + n}}, open(R + f"items/{n}.json", "w"), indent=2)
    open(R + "lang/en_us.json", "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
    for t in ("wither_immune", "dragon_immune"):
        p = f"src/main/resources/data/minecraft/tags/block/{t}.json"
        d = json.load(open(p))
        d["values"] += ["backrooms:" + n for n in names if "backrooms:" + n not in d["values"]]
        open(p, "w").write(json.dumps(d, indent=1))


if __name__ == "__main__":
    cream()
    strips(ceiling())
    floors.carpet((168, 152, 92), (172, 152, 88), (134, 118, 70), 2412, "level0_carpet_tan")
    floors.NAMES = {"level0_carpet_tan": "Tan Carpet"}
    floors.derived()
    w2.NEW = {"cream": "Cream Leaves"}
    w2.derived()
    pieces()
