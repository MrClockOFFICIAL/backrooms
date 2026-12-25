#!/usr/bin/env python3
"""Level 9223372036854775807's lifts: the steel and concrete of a freestanding core, its doors, button, plate and floor display, and the tally somebody scratched. (The staircase itself: make_stair64.py.)"""
import json, math
import numpy as np
from PIL import Image, ImageDraw
import make_stair64 as S

S.rng = np.random.default_rng(64)
R, w, T, ROOT = S.R, S.w, S.T, S.ROOT
FACE = {"north": 0, "east": 90, "south": 180, "west": 270}


def steel(n, base, across=False):
    """Brushed: long scratches one way, a slow sheen the other, and fingermarks."""
    line = S.rng.normal(0, 5, n)
    a = base + np.repeat(line[None], n, 0) + S.rng.normal(0, 2, (n, n)) + 16 * (S.noise(n, 4) - .5)
    a += (np.linspace(10, -14, n))[:, None]
    return a.T if across else a


def put(a, x0, y0, x1, y1, v): a[y0:y1, x0:x1] = v


def textures():
    a = steel(64, 132)
    for y in (2, 61): a[y] -= 34; a[y + 1] += 14
    for x in (0, 63): a[:, x] -= 26
    S.save("lift_steel", a)
    d = steel(64, 150)
    S.save("lift_leaf", d)
    e = steel(64, 150)
    e[:, 31:33] = 22; e[:, 30] += 22; e[:, 33] += 12                  # where the two leaves meet
    S.save("lift_leaf_mid", e)
    f = 46 + S.rng.normal(0, 3, (64, 64))
    for y in range(4, 64, 8):
        for x in range(4, 64, 8): f[y - 1:y + 2, x - 1:x + 2] += 16; f[y + 1, x - 1:x + 2] -= 22
    f += 12 * (S.noise(64, 4) - .5)
    S.save("lift_floor", f)
    for n, v in (("lift_lamp", 236), ("lift_lamp_off", 66)):
        l = S.concrete(64, 92, .8, 6)
        put(l, 6, 6, 58, 58, 40); put(l, 8, 8, 56, 56, v)
        l[8:56, 31:33] = 40
        S.save(n, l)
    p = steel(64, 118)
    for x in (0, 1, 62, 63): p[:, x] -= 40
    p[:2] -= 40; p[62:] -= 40
    im = Image.fromarray(p.clip(0, 255).astype("uint8")); g = ImageDraw.Draw(im)
    for r in range(6):
        for c in range(3):
            x, y = 14 + c * 18, 8 + r * 9
            g.ellipse((x - 4, y - 3, x + 4, y + 4), fill=40); g.ellipse((x - 3, y - 3, x + 3, y + 3), fill=196 if (r, c) != (0, 1) else 250)
    S.save("lift_panel", np.asarray(im, float))
    for n, v in (("lift_call", 255), ("lift_call_off", 58)):
        q = steel(32, 122); im = Image.fromarray(q.clip(0, 255).astype("uint8")); g = ImageDraw.Draw(im)
        g.ellipse((8, 8, 23, 23), fill=30); g.ellipse((10, 10, 21, 21), fill=v)
        if v > 99: g.ellipse((13, 13, 18, 18), fill=190)
        S.save(n, np.asarray(im, float))
    S.save("lift_glass", 14 + S.rng.normal(0, 1.5, (16, 16)))
    t = S.concrete(64, 140, 1, 10, 0, 3)                                # the tally: fives, getting worse
    im = Image.fromarray(t.clip(0, 255).astype("uint8")); g = ImageDraw.Draw(im)
    rnd = np.random.default_rng(5)
    for r in range(5):
        x = 5 + rnd.integers(0, 3)
        while x < 54 - r * 5:
            y = 6 + r * 11 + rnd.integers(-1, 2)
            for k in range(4): g.line((x + k * 2, y, x + k * 2 + rnd.integers(-1, 2), y + 7), fill=int(216 - rnd.integers(0, 40)))
            g.line((x - 1, y + 6, x + 8, y + 1), fill=212)
            x += 12
    S.save("tally", np.asarray(im, float))


def box(a, b, tex, faces=None, uv=None):
    f = {}
    for n in ("north", "south", "east", "west", "up", "down"):
        t = (faces or {}).get(n, tex)
        if t: f[n] = {"texture": "#" + t, **({"uv": uv} if uv and n in ("north", "south") else {})}
    return {"from": a, "to": b, "faces": f}


def wide(b):
    """Wider than its block: every face says which part of the picture it has, or it would take its neighbours' in the atlas."""
    for k, f in b["faces"].items(): f["uv"] = [0, 2, 1.5, 8] if k in ("east", "west") else [0, 2, 16, 8]
    return b


def model(n, tex, el): w(R + f"models/block/stair/{n}.json", {"parent": "minecraft:block/block", "textures": {**{k: T(v) for k, v in tex.items()}, "particle": T(next(iter(tex.values())))}, "elements": el})


def turned(name, m): w(R + f"blockstates/ls_{name}.json", {"variants": {f"facing={f}": {"model": T(m), **({"y": y} if y else {})} for f, y in FACE.items()}})


def item(name, m): w(R + f"items/ls_{name}.json", {"model": {"type": "minecraft:model", "model": T(m)}})


def main():
    textures()
    full = ([0, 0, 0], [16, 16, 16])
    for n, front in (("lift_wall", "lift_steel"), ("tally", "tally")):
        model(n, {"c": "pillar", "f": front}, [box(*full, "c", {"north": "f"})]); turned(n, n); item(n, n)
    model("lift_floor", {"c": "pillar", "f": "lift_floor"}, [box(*full, "c", {"up": "f"})])
    w(R + "blockstates/ls_lift_floor.json", {"variants": {"": {"model": T("lift_floor")}}}); item("lift_floor", "lift_floor")
    for n in ("lift_lamp", "lift_lamp_off"): model(n, {"c": "pillar", "f": n}, [box(*full, "c", {"down": "f"})])
    w(R + "blockstates/ls_lift_lamp.json", {"variants": {"lit=true": {"model": T("lift_lamp")}, "lit=false": {"model": T("lift_lamp_off")}}}); item("lift_lamp", "lift_lamp")
    # the doors: two leaves over three blocks, drawn as you face them from outside (north); open, they're slivers at the sides
    v = {}
    for col in range(3):
        for hi in (0, 1):
            model(f"lift_door_{col}_{hi}", {"l": "lift_leaf_mid" if col == 1 else "lift_leaf"}, [box([0, 0, 6], [16, 16, 10], "l")])
            x = {0: (14.5, 16), 1: None, 2: (0, 1.5)}[col]
            model(f"lift_door_{col}_{hi}_open", {"l": "lift_leaf"}, [box([x[0], 0, 6], [x[1], 16, 10], "l")] if x else [])
            for f, y in FACE.items():
                for o in ("false", "true"):
                    v[f"col={col},facing={f},high={'true' if hi else 'false'},open={o}"] = {"model": T(f"lift_door_{col}_{hi}" + ("_open" if o == "true" else "")), **({"y": y} if y else {})}
    w(R + "blockstates/ls_lift_door.json", {"variants": v}); item("lift_door", "lift_door_1_0")
    whole = [0, 0, 16, 16]
    for n in ("lift_call", "lift_call_off"): model(n, {"f": n, "s": "lift_steel"}, [box([5, 4, 15], [11, 10, 16], "s", {"north": "f"}, whole)])
    w(R + "blockstates/ls_lift_call.json", {"variants": {f"facing={f},lit={l}": {"model": T("lift_call" + ("" if l == "true" else "_off")), **({"y": y} if y else {})} for f, y in FACE.items() for l in ("true", "false")}})
    item("lift_call", "lift_call")
    model("lift_panel", {"f": "lift_panel", "s": "lift_steel"}, [box([4, 1, 15], [12, 13, 16], "s", {"north": "f"}, whole)]); turned("lift_panel", "lift_panel"); item("lift_panel", "lift_panel")
    model("lift_display", {"f": "lift_glass", "s": "lift_steel"}, [wide(box([-6, 5, 14.5], [22, 11, 16], "s")), wide(box([-5, 6, 14.3], [21, 10, 14.5], "f"))]); turned("lift_display", "lift_display"); item("lift_display", "lift_display")
    names = {"lift_wall": "Lift Wall", "lift_floor": "Lift Floor", "lift_lamp": "Lift Ceiling Light", "lift_door": "Lift Door", "lift_call": "Lift Call Button", "lift_panel": "Lift Button Plate", "lift_display": "Lift Display", "tally": "Tally on a Pillar"}
    p = R + "lang/en_us.json"; lang = json.load(open(p))
    for k, t in names.items(): lang["block.backrooms.ls_" + k] = t
    open(p, "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
    for q in ("wither_immune", "dragon_immune"):
        p = ROOT + f"/src/main/resources/data/minecraft/tags/block/{q}.json"; d = json.load(open(p))
        d["values"] += [x for x in ("backrooms:ls_" + k for k in names) if x not in d["values"]]
        json.dump(d, open(p, "w"), indent=1)


main()
