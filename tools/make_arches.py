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
SHAPES = [("ROUND", 8, 8, 0), ("CORNER", 16, 16, 0), ("BASE", 32, 32, 0), ("HAUNCH", 32, 32, 16), ("TOP", 32, 16, 16), ("CHAMFER", -1, 0, 0)]
MATERIALS = [("level0_wallpaper", "level0_wallpaper"), ("level0_wallpaper_dots", "level0_wallpaper_dots"),
             ("level0_wallpaper_floral", "level0_wallpaper_floral"), ("level0_wallpaper_floral_stripe", "level0_wallpaper_floral_stripe"),
             ("level0_wallpaper_grasscloth", "level0_wallpaper_grasscloth"), ("level0_wallpaper_damask", "level0_wallpaper_damask"),
             ("level0_wallpaper_argyle", "level0_wallpaper_argyle"), ("level0_wallpaper_pinstripe", "level0_wallpaper_pinstripe"),
             ("level0_wallpaper_trellis", "level0_wallpaper_trellis"), ("level0_wallpaper_stained", "level0_wallpaper_stained"),
             ("level0_wallpaper_diamond", "level0_wallpaper_diamond"), ("level0_wallpaper_leaf", "level0_wallpaper_leaf"),
             ("level0_wallpaper_gilt", "level0_wallpaper_gilt"), ("level0_wallpaper_silver", "level0_wallpaper_silver"), ("level0_wallpaper_green", "level0_wallpaper_green"), ("level0_wallpaper_cream", "level0_wallpaper_cream"),
             ("pool_tile", "pool_tile"), ("dark_pool_tile", "dark_pool_tile"), ("pt_tile", "pt_tile"), ("pt_acc_cream", "pt_acc_cream"),
             ("pf_plaster", "pf/plaster"), ("pf_teal", "pf/teal"), ("pf_deep", "pf/deep")]
NAMES = {"ROUND": "Round Arch", "CORNER": "Arch Corner", "BASE": "Large Arch Base", "HAUNCH": "Large Arch Haunch", "TOP": "Large Arch Top", "CHAMFER": "Chamfer"}


def solid(shape, x, y, grow=0.0):
    _, r, cx, lift = shape
    if r < 0:                                    # the chamfer: a straight 45 degree cut, solid above the diagonal
        return y + 0.5 >= x + 0.5 + grow
    u, v = x + 0.5 - cx, y + 0.5 + lift
    return u * u + v * v >= (r + grow) * (r + grow)


def boxes(shape, grow=0.0):
    out, prev, start = [], None, 0
    for y in range(17):
        spans = []
        if y < 16:
            x = 0
            while x < 16:
                if not solid(shape, x, y, grow):
                    x += 1
                    continue
                s = x
                while x < 16 and solid(shape, x, y, grow):
                    x += 1
                spans.append((s, x))
        if prev is not None and prev != spans:
            out += [(a, start, b, y) for a, b in prev]
            prev = None
        if prev is None and y < 16:
            prev, start = spans, y
    return out


def facets(shape, thick=1.8):
    """Thin slabs laid along the true circle where it crosses this block, each tilted to the curve: the smooth face
    of the arch. Behind them, the stepped boxes are cut back a little so no step pokes through."""
    import math
    _, r, cx, lift = shape
    if r < 0:                                    # one slab along the diagonal, thickness toward the solid (upper left)
        f = {"texture": "#all"}
        return [{"from": [8 - 10.4, 8, 0], "to": [8 + 10.4, 8 + thick, 16],
                 "rotation": {"axis": "z", "angle": 45, "origin": [8, 8, 8]},
                 "faces": {"north": dict(f, cullface="north"), "south": dict(f, cullface="south"), "up": f, "down": f}}]
    cy = -lift
    pts = []
    n = 160
    for k in range(n + 1):
        a = math.pi * k / n * 2
        x, y = cx + r * math.cos(a), cy + r * math.sin(a)
        if -0.01 <= x <= 16.01 and -0.01 <= y <= 16.01:
            pts.append((x, y, k))
    runs, cur = [], []
    for p in pts:
        if cur and p[2] != cur[-1][2] + 1:
            runs.append(cur)
            cur = []
        cur.append(p)
    if cur:
        runs.append(cur)
    els = []
    for run in runs:
        if len(run) < 2:
            continue
        step = max(1, len(run) // 6)                                           # about six facets a block
        poly = run[::step]
        if poly[-1] != run[-1]:
            poly.append(run[-1])
        for (x0, y0, _), (x1, y1, _) in zip(poly, poly[1:]):
            L = math.hypot(x1 - x0, y1 - y0)
            if L < 0.2:
                continue
            mx, my = (x0 + x1) / 2, (y0 + y1) / 2
            ang = math.degrees(math.atan2(y1 - y0, x1 - x0))
            ux, uy = -math.sin(math.radians(ang)), math.cos(math.radians(ang))      # the slab's thickness goes this way
            if ux * (mx - cx) + uy * (my - cy) < 0:
                ang += 180
            ang = (ang + 180) % 360 - 180
            if ang > 90:
                ang -= 180
                flip = True
            elif ang < -90:
                ang += 180
                flip = True
            else:
                flip = False
            y_lo, y_hi = (my - thick, my) if flip else (my, my + thick)
            f = {"texture": "#all"}
            els.append({"from": [round(mx - L / 2 - 0.25, 3), round(y_lo, 3), 0], "to": [round(mx + L / 2 + 0.25, 3), round(y_hi, 3), 16],
                        "rotation": {"axis": "z", "angle": round(ang, 3), "origin": [round(mx, 3), round(my, 3), 8]},
                        "faces": {"north": dict(f, cullface="north"), "south": dict(f, cullface="south"), "up": f, "down": f}})
    return els


def suffix(name):
    return "arch" if name == "ROUND" else "arch_" + name.lower()


def uvs(e):
    """Explicit UVs for every face, kept inside the texture: pieces that poke a little out of the block (to close
    seams) would otherwise read past the edge of the texture, into its neighbours on the atlas."""
    c = lambda v: round(min(16.0, max(0.0, v)), 3)
    (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
    rect = {"north": (16 - x1, 16 - y1, 16 - x0, 16 - y0), "south": (x0, 16 - y1, x1, 16 - y0),
            "east": (16 - z1, 16 - y1, 16 - z0, 16 - y0), "west": (z0, 16 - y1, z1, 16 - y0),
            "up": (x0, z0, x1, z1), "down": (x0, 16 - z1, x1, 16 - z0)}
    for name, face in e["faces"].items():
        u0, v0, u1, v1 = (c(v) for v in rect[name])
        if u1 - u0 < 0.01:
            u0, u1 = (u0 - 0.5, u0) if u0 >= 0.5 else (u0, u0 + 0.5)
        if v1 - v0 < 0.01:
            v0, v1 = (v0 - 0.5, v0) if v0 >= 0.5 else (v0, v0 + 0.5)
        face["uv"] = [u0, v0, u1, v1]


def model(tex, shape):
    els = []
    for x0, y0, x1, y1 in boxes(shape, grow=1.2):
        f = lambda: {"texture": "#all"}
        els.append({"from": [x0, y0, 0], "to": [x1, y1, 16], "faces": {
            "north": dict(f(), cullface="north"), "south": dict(f(), cullface="south"),
            "east": dict(f(), **({"cullface": "east"} if x1 == 16 else {})),
            "west": dict(f(), **({"cullface": "west"} if x0 == 0 else {})),
            "up": dict(f(), **({"cullface": "up"} if y1 == 16 else {})),
            "down": dict(f(), **({"cullface": "down"} if y0 == 0 else {}))}})
    els += facets(shape)
    for e in els:
        uvs(e)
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
RADII = [3.5, 2.9]
vv = {}
for ri, rad in enumerate(RADII):
    for d in range(4):
        for dy in range(4):
            piece = ri * 16 + d * 4 + dy
            shape = ("VAULT", rad * 16, (d + 0.5) * 16, dy * 16)
            name = f"pr_vault_{piece}"
            w(R + f"models/block/{name}.json", model("pool_tile", shape))
            for f, y in (("east", 0), ("south", 90), ("west", 180), ("north", 270)):
                vv[f"facing={f},piece={piece}"] = dict({"model": f"backrooms:block/{name}"}, **({"y": y} if y else {}))
w(R + "blockstates/pr_vault.json", {"variants": vv})
w(R + "items/pr_vault.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/pr_vault_1"}})
lang["block.backrooms.pr_vault"] = "Tunnel Vault"
names.append("pr_vault")
w(R + "lang/en_us.json", lang)
for t in ("wither_immune.json", "dragon_immune.json"):
    d = json.load(open(D + t))
    for n in names:
        if "backrooms:" + n not in d["values"]:
            d["values"].append("backrooms:" + n)
    w(D + t, d)
print(len(names), "arch pieces;", {s[0]: len(boxes(s)) for s in SHAPES}, "boxes per shape")
