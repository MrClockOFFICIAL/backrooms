#!/usr/bin/env python3
"""The Office Floors (24 Dec), what they are built of: carpets, walls, ceilings, pillars, windows and troffers. Run from the repository root:  python3 tools/make_offices.py

Colours are read off the author's pictures by eye. Every texture that covers a big area has several versions that meet at the edges; the game picks one per block.
"""
import json

import numpy as np
from PIL import Image

R = "src/main/resources/assets/backrooms/"
B = R + "textures/block/"
N = 64
yy, xx = np.mgrid[0:N, 0:N]
EDGE = np.clip(np.minimum(np.minimum(xx, yy), np.minimum(N - 1 - xx, N - 1 - yy)) / 14, 0, 1)
MADE = {}
rng = np.random.default_rng(5)


def seed(s):
    global rng
    rng = np.random.default_rng(s)


def save(a, n):
    a = np.clip(a, 0, 255).round().astype(np.uint8)
    Image.fromarray(a, "RGBA" if a.shape[2] == 4 else "RGB").save(B + n + ".png", optimize=True)


def flat(c):
    return np.zeros((N, N, 3)) + np.array(c, float)


def grain(amt):
    return ((rng.random((N, N)) - .5) * amt)[..., None]


def blotch(scale=14, edge=True):
    a = rng.normal(0, 1, (N // scale + 3, N // scale + 3))
    a = np.asarray(Image.fromarray(a.astype(np.float32)).resize((N, N), Image.BICUBIC))
    return (a * EDGE if edge else a)[..., None]


# ---------------------------------------------------------------------------- floors
def carpet(v, c, g=16, fleck=0, dirty=False):
    seed(v * 31 + int(sum(c)))
    a = flat(c) + grain(g) + blotch(9) * 1.6
    a += (((xx + yy) % 3 == 0) * -3.0)[..., None]                                       # the loops of the pile
    if fleck:
        m = rng.random((N, N))
        a[m < .06] += fleck
        a[m > .95] -= fleck * .8
    if dirty:
        s = np.clip(blotch(12) * 1.3 + .1, 0, 1.4)
        a = a * (1 - .30 * s) + np.array((58, 48, 34)) * .30 * s
        for _ in range(9):                                                               # grit and scraps
            x, y = rng.integers(3, N - 4, 2)
            a[y:y + rng.integers(1, 3), x:x + rng.integers(1, 4)] = np.array((168, 162, 148)) * rng.uniform(.5, 1)
    return a


def pattern(v, dirty=False):
    a = carpet(v, (176, 160, 132), 12, 0, dirty)
    for y in range(0, N, 16):                                                            # a woven brick, half a turn each row
        for x in range(0, N, 32):
            q = (x + (y // 16 % 2) * 16) % N
            a[y:y + 1, :] *= .93
            a[y:y + 16, q:q + 1] *= .88
            a[y + 7:y + 9, (q + 12) % N:(q + 12) % N + 8] *= .90
    return a


def tiles(v, dirty=False):
    a = carpet(v, (84, 84, 88), 14, 0, dirty)
    dark = ((xx // 32 + yy // 32) % 2 == 0)
    a[dark] *= .72
    a[(xx % 32 == 0) | (yy % 32 == 0)] *= .8
    return a


def slab(v):
    seed(900 + v)
    a = flat((134, 132, 126)) + grain(12) + blotch(10) * 6
    for _ in range(3):                                                                   # lines of old glue
        y = rng.integers(6, N - 6)
        a[y:y + 2] = a[y:y + 2] * .7 + np.array((150, 122, 60)) * .3
    return a


# ---------------------------------------------------------------------------- walls
def paint(v, c):
    seed(200 + v + int(sum(c)))
    return flat(c) + grain(4) + blotch(18) * 1.2


def peeling(v, c):
    a = paint(v + 40, c)
    m = blotch(7)[..., 0] + blotch(4)[..., 0] * .6
    off = m > .55
    rim = (m > .42) & ~off
    a[off] = np.array((146, 138, 120)) + (rng.random((N, N, 3))[off] - .5) * 18
    a[rim] = a[rim] * 1.04
    a[(m > .50) & (m <= .55)] *= .62                                                     # the shadow under the curl
    return a


def stained(v, c):
    a = paint(v + 60, c)
    for _ in range(4):
        x = rng.uniform(10, N - 10)
        w = rng.uniform(3, 9)
        s = np.exp(-((xx - x) / w) ** 2) * np.clip(EDGE * 1.4, 0, 1) * rng.uniform(.2, .45)
        a = a * (1 - s[..., None]) + np.array((132, 104, 58)) * s[..., None]
    return a


def based(a, c=(46, 42, 40), h=9):
    a = a.copy()
    a[N - h:] = np.array(c) + (rng.random((h, N, 1)) - .5) * 5
    a[N - h] = np.array(c) * 1.5
    a[N - h - 1] *= .86
    return a


def concrete(v):
    seed(400 + v)
    a = flat((164, 168, 164)) + grain(10) + blotch(9) * 3
    a[::32] *= .92
    return a


def panel(v):
    seed(500 + v)
    a = flat((96, 60, 36))
    for x in range(N):
        a[:, x] += np.sin(x * .9 + rng.uniform(0, .6)) * 5 + rng.normal(0, 3)
    a += grain(8)
    a[:, 0] *= .55
    a[:, 32] *= .7
    return a


# ---------------------------------------------------------------------------- ceilings and lights
def tile(v, stain=False):
    seed(600 + v)
    a = flat((226, 225, 219)) + grain(6)
    m = rng.random((N, N))
    a[m < .05] -= 34
    if stain:
        cx, cy = rng.uniform(22, 42, 2)
        d = np.hypot(xx - cx, (yy - cy) * rng.uniform(.8, 1.3)) + blotch(8, False)[..., 0] * 3
        s = np.clip(1 - np.abs(d - 17) / 4, 0, 1) * .55 + (d < 17) * .22
        a = a * (1 - s[..., None]) + np.array((122, 88, 44)) * s[..., None]
    a[0] = a[:, 0] = np.array((178, 177, 172))
    a[N - 1] = a[:, N - 1] = np.array((200, 199, 194))
    return a


def troffer(style, on):
    """One half of a 2 x 4 light (two in a row make a whole one). style: 0 prismatic lens, 1 louvred, 2 plain, 3 one tube dead."""
    seed(700 + style)
    a = flat((252, 252, 246) if on else (150, 152, 150))
    tube = np.exp(-((yy - 20) / 9.) ** 2) + np.exp(-((yy - 44) / 9.) ** 2)
    a -= ((1 - tube) * (22 if on else 10))[..., None]
    if style == 0:
        a -= (((xx % 4 < 2) ^ (yy % 4 < 2)) * (9.0 if on else 6))[..., None]
    if style == 1:
        a[:, xx[0] % 8 == 0] *= .72
        a[(yy[:, 0] % 21) < 2] *= .72
    if style == 3 and on:
        a[N // 2:] = a[N // 2:] * .52 + 8
    a[:5] = a[N - 5:] = np.array((206, 206, 200)) * (1 if on else .8)
    a[4] = a[N - 5] = np.array((150, 150, 146))
    return a


def window(kind):
    seed(800 + len(kind))
    a = flat((244, 247, 250)) + blotch(20) * .8
    if kind == "frost":
        a = flat((176, 188, 196)) + blotch(6, False) * 5 + grain(12)
    return a


def rain(frames=16):
    """The frosted window with rain running down it: a strip of frames, one under another, that loops."""
    base = window("frost")
    rnd = np.random.default_rng(8181)
    drops = [(rnd.integers(2, N - 2), rnd.integers(0, N), rnd.integers(1, 3), rnd.integers(5, 15)) for _ in range(11)]       # x, y, laps a loop, tail
    out = []
    for f in range(frames):
        a = base.copy()
        for x, y, laps, tail in drops:
            head = y + N * laps * f / frames
            for k in range(tail):
                yy_, x_ = int(head - k) % N, int(x + (1 if (int(head - k) // 9) % 3 == 0 else 0))
                a[yy_, x_] += 30 * (1 - k / tail) if k else 46
                a[yy_, min(N - 1, x_ + 1)] -= 14 * (1 - k / tail)
        out.append(a)
    return np.concatenate(out, 0)


# ---------------------------------------------------------------------------- files
def w(path, obj):
    with open(path, "w") as fh:
        json.dump(obj, fh, indent=1)


def T(n):
    return "backrooms:block/" + n


def item(name, model, title):
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": T(model)}})
    MADE[name] = title


def el(x1, y1, z1, x2, y2, z2, tex, faces="north south east west up down", emit=0, uv=None):
    e = {"from": [x1, y1, z1], "to": [x2, y2, z2], "faces": {f: dict({"texture": "#" + tex}, **({"uv": uv} if uv else {})) for f in faces.split()}}
    if emit:
        e["light_emission"] = emit
        e["shade_direction_override"] = "up"
    return e


def model(name, tex, els):
    w(R + f"models/block/{name}.json", {"parent": "minecraft:block/block", "textures": dict({k: T(v) for k, v in tex.items()}, particle=T(next(iter(tex.values())))), "elements": els})


def cube(name, title, imgs, emit=0, weights=None):
    vs = []
    for k, a in enumerate(imgs):
        n = name if k == 0 else f"{name}_{k + 1}"
        save(a, n)
        if emit:
            model(n, {"all": n}, [el(0, 0, 0, 16, 16, 16, "all", emit=emit)])
        else:
            w(R + f"models/block/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": T(n)}})
        vs.append(dict({"model": T(n)}, **({"weight": weights[k]} if weights else {})))
    w(R + f"blockstates/{name}.json", {"variants": {"": vs if len(vs) > 1 else vs[0]}})
    item(name, name, title)


TURN = (("north", 0), ("east", 90), ("south", 180), ("west", 270))


def facing(name, title):
    w(R + f"blockstates/{name}.json", {"variants": {f"facing={f}": dict({"model": T(name)}, **({"y": y} if y else {})) for f, y in TURN}})
    item(name, name, title)


def main():
    floors = (("blue", "Blue-Grey", (96, 102, 118), 16, 0), ("charcoal", "Charcoal", (62, 62, 66), 14, 0), ("black", "Near-Black", (34, 34, 38), 10, 0), ("speckled", "Speckled", (118, 116, 112), 14, 34))
    for n, t, c, g, f in floors:
        cube(f"office_carpet_{n}", f"{t} Office Carpet", [carpet(v, c, g, f) for v in range(4)])
        cube(f"office_carpet_{n}_dirty", f"Dirty {t} Office Carpet", [carpet(v + 10, c, g, f, True) for v in range(4)])
    for d in (False, True):
        s, t = ("_dirty", "Dirty ") if d else ("", "")
        cube("office_carpet_beige" + s, t + "Patterned Beige Office Carpet", [pattern(v + 20 * d, d) for v in range(3)])
        cube("office_carpet_tiles" + s, t + "Office Carpet Tiles", [tiles(v + 20 * d, d) for v in range(3)])
    cube("office_slab", "Bare Office Slab", [slab(v) for v in range(3)])

    for n, t, c in (("white", "White", (224, 223, 217)), ("beige", "Beige", (206, 192, 162)), ("blue", "Pale Blue", (178, 198, 210))):
        cube(f"office_wall_{n}", f"{t} Office Wall", [paint(v, c) for v in range(3)])
        cube(f"office_wall_{n}_base", f"{t} Office Wall with Baseboard", [based(paint(v, c)) for v in range(2)])
        cube(f"office_wall_{n}_peeling", f"Peeling {t} Office Wall", [peeling(v, c) for v in range(4)])
        cube(f"office_wall_{n}_stained", f"Water-Stained {t} Office Wall", [stained(v, c) for v in range(3)])
        cube(f"office_wall_{n}_dirty_base", f"Dirty {t} Office Wall with Baseboard", [based(stained(v + 9, c)) for v in range(3)])
    cube("office_concrete", "Painted Office Concrete", [concrete(v) for v in range(3)])
    cube("office_panel", "Office Wood Panelling", [panel(v) for v in range(2)])
    cube("office_panel_base", "Office Wood Panelling with Baseboard", [based(panel(v), (52, 30, 18)) for v in range(2)])

    cube("office_ceiling", "Office Ceiling Tile", [tile(v) for v in range(3)])
    cube("office_ceiling_stained", "Stained Office Ceiling Tile", [tile(v + 5, True) for v in range(4)])
    # the lights: the same states as Level 0's, so the switches work them
    TROF = ("prismatic", "louvred", "plain", "half")
    for i, n in enumerate(TROF):
        for on in (True, False):
            t = f"office_troffer_{n}" + ("" if on else "_off")
            save(troffer(i, on), t)
            e = [el(0, 0, 0, 16, 16, 16, "c", "north south east west up"), el(0, 0, 0, 16, .01, 16, "all", "down", 15 if on else 0)]
            model(t, {"all": t, "c": "office_ceiling"}, e)
    for n, t in (("office_troffer", "Office Troffer"), ("office_troffer_flicker", "Flickering Office Troffer")):
        w(R + f"blockstates/{n}.json", {"variants": {f"lit={l},switched_off={o},style={i}": {"model": T(f"office_troffer_{s}" + ("" if l == "true" else "_off"))}
                                                      for l in ("true", "false") for o in ("true", "false") for i, s in enumerate(TROF)}})
        item(n, "office_troffer_prismatic", t)
    # windows: light and nothing else, set back in a deep frame
    save(flat((214, 214, 208)) + grain(4), "office_frame")
    for n, t, emit in (("day", "Office Window", 15), ("frost", "Frosted Office Window", 7)):
        save(window(n) if n == "day" else rain(), "office_window_" + n)
        if n == "frost":
            w(R + "textures/block/office_window_frost.png.mcmeta", {"animation": {"frametime": 3, "interpolate": True}})
        model("office_window_" + n, {"f": "office_frame", "g": "office_window_" + n, "w": "office_wall_white"}, [
            el(0, 0, 9, 16, 16, 10, "g", "north", emit), el(0, 0, 10, 16, 16, 16, "f", "east west up down"), el(0, 0, 10, 16, 16, 16, "w", "south"),
            el(0, 0, 7, .8, 16, 9, "f", "north east"), el(15.2, 0, 7, 16, 16, 9, "f", "north west")] )
        # the lower pane has a sill
        json_ = json.load(open(R + f"models/block/office_window_{n}.json"))
        json_["elements"].append(el(0, -.6, 5.6, 16, .4, 9, "f"))
        w(R + f"models/block/office_window_{n}_sill.json", json_)
        w(R + f"blockstates/office_window_{n}.json", {"variants": {f"facing={f},sill={s}": dict({"model": T(f"office_window_{n}" + ("_sill" if s == "true" else ""))}, **({"y": y} if y else {}))
                                                                     for f, y in TURN for s in ("true", "false")}})
        item("office_window_" + n, "office_window_" + n, t)
    # a round pillar: three square ones turned
    ring = []
    for ang in (0, 22.5, 45, -22.5):
        e = el(8 - 6 * .4142, 0, 2, 8 + 6 * .4142, 16, 14, "all", "north south")
        g = el(2, 0, 8 - 6 * .4142, 14, 16, 8 + 6 * .4142, "all", "west east")
        for q in (e, g):
            if ang:
                q["rotation"] = {"origin": [8, 8, 8], "axis": "y", "angle": ang}
            ring.append(q)
    model("office_pillar_round", {"all": "office_wall_white"}, ring)
    w(R + "blockstates/office_pillar_round.json", {"variants": {"": {"model": T("office_pillar_round")}}})
    item("office_pillar_round", "office_pillar_round", "Round Office Pillar")

    lang = json.load(open(R + "lang/en_us.json"))
    for n, t in MADE.items():
        lang["block.backrooms." + n] = t
    open(R + "lang/en_us.json", "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
    for p in ("wither_immune", "dragon_immune"):
        path = f"src/main/resources/data/minecraft/tags/block/{p}.json"
        d = json.load(open(path))
        d["values"] += ["backrooms:" + n for n in MADE if "backrooms:" + n not in d["values"]]
        open(path, "w").write(json.dumps(d, indent=1))
    print(len(MADE), "blocks")


if __name__ == "__main__":
    main()
