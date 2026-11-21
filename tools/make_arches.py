#!/usr/bin/env python3
"""Block models, blockstates, items, names and tags for the round-arch pieces.

Each piece is the solid part of a block with a circle cut out of it, stepped one pixel
at a time (the same rule as ArchBlock.Shape, so the model matches the hitbox). The
canonical model has its opening toward +x (facing=east); the blockstate turns it.

    python3 tools/make_arches.py
"""
import json

R = "src/main/resources/assets/backrooms/"
D = "src/main/resources/data/minecraft/tags/block/"
SHAPES = [("ROUND", 8, 8, 0), ("CORNER", 16, 16, 0), ("BASE", 32, 32, 0), ("HAUNCH", 32, 32, 16), ("TOP", 32, 16, 16)]
MATERIALS = [("level0_wallpaper", "level0_wallpaper"), ("level0_wallpaper_dots", "level0_wallpaper_dots"),
             ("level0_wallpaper_floral", "level0_wallpaper_floral"), ("level0_wallpaper_floral_stripe", "level0_wallpaper_floral_stripe"),
             ("level0_wallpaper_grasscloth", "level0_wallpaper_grasscloth"), ("level0_wallpaper_damask", "level0_wallpaper_damask"),
             ("level0_wallpaper_argyle", "level0_wallpaper_argyle"), ("level0_wallpaper_pinstripe", "level0_wallpaper_pinstripe"),
             ("level0_wallpaper_trellis", "level0_wallpaper_trellis"), ("level0_wallpaper_stained", "level0_wallpaper_stained"),
             ("pool_tile", "pool_tile"), ("dark_pool_tile", "dark_pool_tile")]
NAMES = {"ROUND": "Round Arch", "CORNER": "Arch Corner", "BASE": "Large Arch Base", "HAUNCH": "Large Arch Haunch", "TOP": "Large Arch Top"}


def solid(shape, x, y):
    _, r, cx, lift = shape
    u, v = x + 0.5 - cx, y + 0.5 + lift
    return u * u + v * v >= r * r


def boxes(shape):
    out, prev, start = [], None, 0
    for y in range(17):
        spans = []
        if y < 16:
            x = 0
            while x < 16:
                if not solid(shape, x, y):
                    x += 1
                    continue
                s = x
                while x < 16 and solid(shape, x, y):
                    x += 1
                spans.append((s, x))
        if prev is not None and prev != spans:
            out += [(a, start, b, y) for a, b in prev]
            prev = None
        if prev is None and y < 16:
            prev, start = spans, y
    return out


def suffix(name):
    return "arch" if name == "ROUND" else "arch_" + name.lower()


def model(tex, shape):
    els = []
    for x0, y0, x1, y1 in boxes(shape):
        f = lambda: {"texture": "#all"}
        els.append({"from": [x0, y0, 0], "to": [x1, y1, 16], "faces": {
            "north": dict(f(), cullface="north"), "south": dict(f(), cullface="south"),
            "east": dict(f(), **({"cullface": "east"} if x1 == 16 else {})),
            "west": dict(f(), **({"cullface": "west"} if x0 == 0 else {})),
            "up": dict(f(), **({"cullface": "up"} if y1 == 16 else {})),
            "down": dict(f(), **({"cullface": "down"} if y0 == 0 else {}))}})
    return {"parent": "minecraft:block/block", "textures": {"all": f"backrooms:block/{tex}", "particle": f"backrooms:block/{tex}"},
            "elements": els}


def w(path, obj):
    with open(path, "w") as fh:
        fh.write(json.dumps(obj, indent=1) + "\n")


lang = json.load(open(R + "lang/en_us.json"))
names = []
for mat, tex in MATERIALS:
    base_name = lang.get("block.backrooms." + mat, mat)
    for shape in SHAPES:
        b = f"{mat}_{suffix(shape[0])}"
        names.append(b)
        w(R + f"models/block/{b}.json", model(tex, shape))
        w(R + f"blockstates/{b}.json", {"variants": {f"facing={f}": dict({"model": f"backrooms:block/{b}"}, **({"y": y} if y else {}))
                                                      for f, y in (("east", 0), ("south", 90), ("west", 180), ("north", 270))}})
        w(R + f"items/{b}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/{b}"}})
        lang["block.backrooms." + b] = f"{base_name} {NAMES[shape[0]]}"
w(R + "lang/en_us.json", lang)
for t in ("wither_immune.json", "dragon_immune.json"):
    d = json.load(open(D + t))
    for n in names:
        if "backrooms:" + n not in d["values"]:
            d["values"].append("backrooms:" + n)
    w(D + t, d)
print(len(names), "arch pieces;", {s[0]: len(boxes(s)) for s in SHAPES}, "boxes per shape")
