#!/usr/bin/env python3
"""Level 9223372036854775807: what's been left on the stairs (skeletons, ash, packs, rope, a drone, climbing gear), the doors that aren't doors, and what the places behind them are made of. (The staircase itself: make_stair64.py.)"""
import json, os
import numpy as np
from PIL import Image
import make_stair64 as S

S.rng = np.random.default_rng(6464)
rng = S.rng
R, w, T, ROOT = S.R, S.w, S.T, S.ROOT
FACE = {"north": 0, "east": 90, "south": 180, "west": 270}
WEAR = ("fresh", "frosted", "scorched")


def rgb(name, a, tint=(1, 1, 1)):
    a = np.asarray(a, float)
    if a.ndim == 2: a = np.stack([a * t for t in tint], -1)
    p = R + "textures/block/stair/" + name + ".png"
    os.makedirs(os.path.dirname(p), exist_ok=True)
    Image.fromarray(a.clip(0, 255).astype("uint8")).save(p)


def worn(name, a, tint=(1, 1, 1)):
    """As it is, with frost on it, and scorched."""
    n = len(a)
    c = np.stack([a * t for t in tint], -1)
    rgb(name + "_fresh", c)
    f = np.clip(S.noise(n, 8) * 1.5 - .35 + rng.random((n, n)) * .35, 0, .92)[..., None]
    rgb(name + "_frosted", c * (1 - f) + np.array([232, 240, 246]) * f)
    b = np.clip(S.noise(n, 4) * 1.2 - .05 + rng.random((n, n)) * .2, .25, .93)[..., None]
    rgb(name + "_scorched", c * (1 - b) + np.array([26, 23, 21]) * b)


def textures():
    n = 32
    base = lambda v, r=1.0: v + r * (18 * (S.noise(n, 4) - .5) + 12 * (S.noise(n, 16) - .5) + rng.normal(0, 4, (n, n)))
    bone = base(196); bone[rng.random((n, n)) < .04] -= 46
    worn("bone", bone, (1, .965, .86))
    worn("ash", base(92, 2.2) + np.where(rng.random((n, n)) < .1, 50, 0), (1, .985, .96))
    sheet = base(196, 1.6)
    for _ in range(5):                                                                    # cracks
        x, y = rng.integers(0, n), 0
        while y < n: sheet[y, int(x) % n] += 34; x += rng.integers(-1, 2); y += 1
    worn("ice", sheet, (.93, .985, 1.05))
    cloth = base(92, .7); cloth[::2] -= 7; cloth[:, ::2] -= 5
    worn("canvas", cloth, (.98, 1, .84))
    strap = base(54, .6); strap[:, ::3] -= 10
    worn("strap", strap, (1.08, .98, .84))
    rope = base(150, .6)
    for y in range(n):
        for x in range(n):
            if (x + y) % 4 == 0: rope[y, x] -= 44
    worn("rope", rope, (1, .92, .74))
    worn("gearmetal", base(126, .6), (.97, 1, 1.04))
    worn("plastic", base(212, .4), (1, 1, 1))
    # ---- the doors: a leaf two blocks high by one wide (64 x 32), drawn whole
    H, W = 64, 32
    yy, xx = np.mgrid[0:H, 0:W]
    def panel(a, x0, y0, x1, y1, d=20):
        a[y0, x0:x1] -= d; a[y0:y1, x0] -= d; a[y1 - 1, x0:x1] += d * .8; a[y0:y1, x1 - 1] += d * .8
    g = 120 + 14 * np.sin(xx * 1.1 + 2.5 * np.sin(yy * .09 + xx * .2)) + rng.normal(0, 4, (H, W))
    for q in ((5, 5, 15, 27), (17, 5, 27, 27), (5, 33, 15, 58), (17, 33, 27, 58)): panel(g, *q)
    rgb("door_wood", np.stack([g * 1.06, g * .82, g * .58], -1))
    s = 138 + rng.normal(0, 3, (H, W)) + rng.normal(0, 4, (H, 1)) + 14 * np.linspace(1, -1, H)[:, None]
    panel(s, 3, 3, 29, 61, 12); s[50:60, 4:28] += 16
    for y in (8, 32, 56): s[y - 2:y + 3, 0:2] -= 50
    rgb("door_steel", np.stack([s * .93, s, s * 1.03], -1))
    ice = np.clip(S.noise(H, 8)[:, :W] * 1.6 - .3 + rng.random((H, W)) * .25, .1, .95)[..., None]
    rgb("door_last", np.stack([s * .93, s, s * 1.03], -1) * (1 - ice) + np.array([236, 244, 250]) * ice)
    c = 206 + rng.normal(0, 2, (H, W))
    for y in range(6, 58, 4): c[y, 5:27] -= 42; c[y + 1, 5:27] -= 18
    panel(c, 4, 5, 28, 59, 24)
    rgb("door_closet", np.stack([c, c * .985, c * .93], -1))
    f = 82 + rng.normal(0, 3, (H, W))
    for q in ((5, 20, 15, 34), (17, 20, 27, 34), (5, 40, 15, 58), (17, 40, 27, 58)): panel(f, *q, 16)
    f = np.stack([f * .5, f * .92, f * .68], -1)
    f[4:16, 6:26] = (30, 33, 36); f[4:16, 15:17] = (44, 74, 56)
    f[35:38, 11:21] = (190, 152, 74); f[36, 12:20] = (60, 44, 20)
    rgb("door_front", f)
    rgb("door_frame", base(170, .5), (1, .96, .88))
    k = base(182, .5); rgb("door_handle", np.stack([k * 1.12, k * .74, k * .42], -1))
    # ---- behind them
    rgb("nothing_white", np.full((16, 16), 255.)); rgb("nothing_black", np.zeros((16, 16)))
    y, x = np.mgrid[0:32, 0:32]
    m = np.where(((x // 16) + (y // 16)) % 2 == 0, 1, 0)[..., None]
    rgb("wrong_0", m * np.array([248, 0, 248]) + (1 - m) * np.array([0, 0, 0]))
    a = np.repeat(rng.integers(0, 256, (32, 1, 3)), 32, 1).astype(float); a[8:14] = 0; a[20:23] = 255
    rgb("wrong_1", a)
    a = np.kron(rng.integers(0, 2, (8, 8)), np.ones((4, 4)))[..., None] * np.array([90, 255, 120.]); a[:, 13:19] = (255, 255, 255)
    rgb("wrong_2", a)
    a = S.concrete(32, 122, 1.1, 5, 5); a = np.stack([np.roll(a, 3, 1), a, np.roll(a, -4, 1)], -1); a[10:13] = np.roll(a[10:13], 11, 1)
    rgb("wrong_3", a)
    rgb("wrong_going", np.repeat(rng.integers(0, 256, (32, 32, 1)), 3, 2))
    lo = np.asarray(Image.open(R + "textures/block/stair/wall_stained.png").convert("RGB"), float).copy()
    for q in (lo[:, 1], lo[:, 62]): q *= .72
    rgb("loose_0", lo)
    lo2 = lo.copy(); lo2[1] *= .72; rgb("loose_1", lo2)


def el(a, b, t, rot=None):
    a, b = [round(v, 3) for v in a], [round(v, 3) for v in b]
    d = [b[i] - a[i] for i in range(3)]
    uv = lambda p, q: [0, 0, max(1, min(16, round(p, 2))), max(1, min(16, round(q, 2)))]
    e = {"from": a, "to": b, "faces": {k: {"uv": uv(*v), "texture": "#" + t} for k, v in {"north": (d[0], d[1]), "south": (d[0], d[1]), "east": (d[2], d[1]), "west": (d[2], d[1]), "up": (d[0], d[2]), "down": (d[0], d[2])}.items()}}
    if rot: e["rotation"] = {"axis": rot[0], "angle": rot[1], "origin": rot[2]}
    return e


def skull(x, y, z, t="b"):
    """Looking north, chin at y."""
    return [el([x - 2.2, y + 1.4, z - 2.2], [x + 2.2, y + 5, z + 2.4], t), el([x - 1.6, y, z - 2.1], [x + 1.6, y + 1.5, z + .6], t),
            el([x - 1.7, y + 2, z - 2.35], [x - .5, y + 3.3, z - 2.1], "k"), el([x + .5, y + 2, z - 2.35], [x + 1.7, y + 3.3, z - 2.1], "k"), el([x - .35, y + 1.2, z - 2.3], [x + .35, y + 1.9, z - 2.1], "k")]


def sitting():
    """Against whatever is behind it (south), legs out, head down."""
    e = [el([5, 0, 10.5], [11, 2.2, 13.5], "b"), el([7.4, 2, 12.6], [8.6, 11, 13.8], "b", ("x", 8, [8, 2, 13]))]
    for i in range(4):
        y, h = 4.4 + i * 1.7, 2.9 - .2 * abs(i - 1.5)
        e += [el([8 - h, y, 12.6], [8 + h, y + .7, 13.3], "b"), el([8 - h, y, 9.8], [8 - h + .7, y + .7, 12.6], "b"), el([8 + h - .7, y, 9.8], [8 + h, y + .7, 12.6], "b"), el([8 - h, y, 9.6], [8 - .8, y + .7, 10.2], "b"), el([8.8, y, 9.6], [8 + h, y + .7, 10.2], "b")]
    e += [el([4, 11, 12], [12, 11.9, 13], "b")]
    e += [dict(q, rotation={"axis": "x", "angle": -22, "origin": [8, 11.5, 12.5]}) for q in skull(8, 11.6, 11.8)]
    e += [el([3.6, 5.6, 12], [4.6, 11.4, 13], "b"), el([3.5, 5, 6.6], [4.4, 5.9, 12.6], "b", ("x", -38, [4, 5.6, 12.6])), el([11.4, 5.6, 12], [12.4, 11.4, 13], "b"), el([11.6, .1, 8.6], [12.5, 1, 14.4], "b", ("y", 24, [12, 0, 12]))]
    e += [el([5, .8, 4.4], [6.2, 2, 11], "b", ("x", 26, [5.6, 1.2, 11])), el([5, .4, -1.6], [6, 1.4, 5.2], "b"), el([4.8, .1, -2.8], [6.2, 2.9, -1.6], "b"), el([9.8, .2, 4], [11, 1.4, 11], "b", ("y", -9, [10.4, 1, 11])), el([11, .2, -2.6], [12, 1.2, 4.4], "b", ("y", -9, [11.4, 1, 4])), el([11.6, .1, -4], [13, 2.7, -2.8], "b")]
    return e


def lying():
    """On its back along the block, head to the south, one arm out."""
    e = [el([6, .1, 8], [10, 1.8, 11], "b"), el([7.5, .1, 10.6], [8.5, 1, 19.6], "b")]
    for i in range(4):
        z = 12.4 + i * 1.7
        e += [el([5.2, .1, z], [10.8, .7, z + .7], "b"), el([5.2, .7, z], [5.9, 2.7, z + .7], "b"), el([10.1, .7, z], [10.8, 2.7, z + .7], "b"), el([5.2, 2.7, z], [10.8, 3.3, z + .7], "b")]
    e += [el([4.2, .8, 18.8], [11.8, 1.7, 19.7], "b")]
    e += [dict(q, rotation={"axis": "x", "angle": 90, "origin": [8, 2.4, 22.6]}) for q in skull(8, 0, 22.6)]
    e += [el([3.4, .1, 12.6], [4.3, 1, 19.2], "b"), el([3.2, .1, 6.8], [4, .9, 12.4], "b", ("y", -12, [3.6, 0, 12.4])), el([11.8, .1, 18.6], [18, 1, 19.5], "b", ("y", 18, [12, 0, 19])), el([17.4, .1, 15.4], [18.2, .9, 21], "b")]
    for x, a in ((6, -4), (8.9, 9)):
        e += [el([x, .1, 1], [x + 1.1, 1.2, 8.4], "b", ("y", a, [x + .5, 0, 8.4])), el([x + (0 if a < 0 else 1), .1, -6.4], [x + (1 if a < 0 else 2), 1.1, .8], "b", ("y", a / 2, [x + .5, 0, .8]))]
    return e


def ash():
    return [el([1, 0, 2], [15, .8, 14], "a"), el([3, .8, 3.4], [13.4, 1.8, 12.4], "a", ("y", 14, [8, 1, 8])), el([5, 1.8, 5], [11.4, 2.9, 10.6], "a", ("y", -20, [8, 2, 8])), el([6.6, 2.9, 6.6], [9.6, 3.6, 9.4], "a"),
            el([-1, 0, 6], [2, .4, 11], "a", ("y", 12, [0, 0, 8])), el([12.6, .8, 9], [14.8, 1.5, 12.8], "b", ("y", 33, [13.6, 1, 11])), el([4, 1.7, 11], [7.2, 2.3, 11.8], "b", ("y", -24, [5.6, 2, 11.4]))]


def ice():
    return [el([0, 0, 1], [16, .3, 14], "i"), el([2, 0, 0], [13, .28, 16], "i"), el([3, .3, 3], [12, .55, 12], "i", ("y", 17, [8, 0, 8])), el([-1, 0, 5], [3, .25, 10], "i", ("y", -14, [0, 0, 8]))]


def pack(open_):
    e = [el([3.4, 0, 6], [12.6, 11, 12.6], "c"), el([4.4, 1, 3.6], [11.6, 6.4, 6], "c"), el([1.8, 1, 7], [3.4, 6, 11.4], "c"), el([12.6, 1, 7], [14.2, 6, 11.4], "c"),
         el([5, 0, 12.6], [6.2, 11, 13.2], "s"), el([9.8, 0, 12.6], [11, 11, 13.2], "s"), el([6.6, 12.4, 10.4], [9.4, 13.2, 11.2], "s")]
    if open_: e += [el([3.2, 10.6, 12.2], [12.8, 11.6, 19], "c", ("x", 62, [8, 11, 12.6])), el([4.2, 10.4, 6.8], [11.8, 11.05, 11.8], "k")]
    else: e += [el([3, 10.6, 5], [13, 12.6, 12.9], "c"), el([5, 6.4, 5], [6, 12.7, 5.9], "s"), el([10, 6.4, 5], [11, 12.7, 5.9], "s"), el([2.4, 12.6, 7], [13.6, 15, 10], "r")]
    return e


def rope():
    e = []
    for k in range(3):
        y, r = k * 1.5, 5.6 - k * .5
        for i in range(8): e.append(el([8 - r - .8, y, 8 - r * .43], [8 - r + .8, y + 1.6, 8 + r * .43], "r", ("y", 45 * i + 7 * k, [8, 0, 8])))
    return e + [el([12, 0, 2], [21, 1.3, 3.3], "r", ("y", 26, [12, 0, 3]))]


def drone():
    e = [el([5.4, 1, 5], [10.6, 3.4, 11], "p"), el([6.6, .4, 3.4], [9.4, 2.4, 5], "k"), el([6, 3.4, 6.4], [10, 3.9, 9.6], "k")]
    for i, a in enumerate((45, 135, 225, 315)):
        e.append(el([12, 1.8, 7.4], [16.5 if i != 2 else 14, 2.8, 8.6], "p", ("y", a, [8, 2, 8])))
        if i != 2: e += [el([15.4, 1.6, 7.2], [17, 3.6, 8.8], "k", ("y", a, [8, 2, 8])), el([13, 3.6, 7.6], [19.4, 3.8, 8.4], "k", ("y", a, [8, 2, 8]))]
    return e + [el([1, 0, 1], [6, .3, 1.9], "k", ("y", 31, [3, 0, 1])), el([2, 0, 13], [5.4, 1, 14.2], "p", ("y", -40, [3, 0, 13]))]


def gear():
    """An ice axe, a handful of karabiners, crampons."""
    e = [el([2, 0, 7.4], [14.4, .9, 8.4], "s", ("y", 24, [8, 0, 8])), el([13.4, 0, 4.4], [14.8, .8, 11.2], "m", ("y", 24, [8, 0, 8])), el([12, 0, 11], [14.6, .7, 12], "m", ("y", 24, [8, 0, 8]))]
    for x, z, a in ((3, 11, 10), (5, 12.4, 70), (4.4, 9.6, -30)):
        e += [el([x, 0, z], [x + 2.4, .5, z + .5], "m", ("y", a, [x, 0, z])), el([x, 0, z + 1.2], [x + 2.4, .5, z + 1.7], "m", ("y", a, [x, 0, z])), el([x, 0, z], [x + .5, .5, z + 1.7], "m", ("y", a, [x, 0, z])), el([x + 1.9, 0, z], [x + 2.4, .5, z + 1.7], "m", ("y", a, [x, 0, z]))]
    e += [el([9, .8, 1.6], [12, 1.6, 6.4], "s")] + [el([x, 0, z], [x + .5, .8, z + .5], "m") for x in (9, 11.5) for z in (1.8, 3.8, 5.8)]
    return e


def door(look, high):
    """The leaf and its frame, a block of it, facing north. No light under it: it goes right down to the floor."""
    v0, v1 = (0, 8) if high else (8, 16)
    side = lambda f: {"uv": [0, v0, 16, v1] if f == "north" else [16, v0, 0, v1], "texture": "#d"}
    edge = {"uv": [0, 0, 1, 8], "texture": "#d"}
    e = [{"from": [0, 0, 6.8], "to": [16, 16, 9.2], "faces": {"north": side("north"), "south": side("south"), "up": edge, "down": edge}}]
    e += [el([-2, 0, 6], [0, 18 if high else 16, 10], "f"), el([16, 0, 6], [18, 18 if high else 16, 10], "f")]
    if high: e += [el([0, 16, 6], [16, 18, 10], "f")]
    if not high and look != 3 or high and look == 3 and False: e += handle(14)
    if not high and look == 3: e += handle(14)
    return e


def handle(y): return [el([12.6, y - 1, 5.2], [14, y + .4, 6.8], "h"), el([10.4, y - .8, 4.8], [14, y + .2, 5.5], "h"), el([12.6, y - 1, 9.2], [14, y + .4, 10.8], "h"), el([10.4, y - .8, 10.5], [14, y + .2, 11.2], "h")]


def frame():
    """What breathes: the frame again, a hair bigger, two blocks high. (Half a block down, as a model may not go over 32; Doors.grown puts it back.)"""
    return [el([-2.1, -8, 5.8], [0, 26.1, 10.2], "f"), el([16, -8, 5.8], [18.1, 26.1, 10.2], "f"), el([0, 24, 5.8], [16, 26.1, 10.2], "f")]


def model(n, tex, e, **more):
    assert all(-16 <= v <= 32 for q in e for v in q["from"] + q["to"]), n + " is bigger than a model may be"
    w(R + f"models/block/stair/{n}.json", {"parent": "minecraft:block/block", **more, "textures": {**{k: T(v) for k, v in tex.items()}, "particle": T(next(iter(tex.values())))}, "elements": e})


def item(name, m): w(R + f"items/ls_{name}.json", {"model": {"type": "minecraft:model", "model": T(m)}})


def main():
    textures()
    things = {"bones_sit": (sitting(), {"b": "bone"}), "bones_lie": (lying(), {"b": "bone"}), "ash": (ash(), {"a": "ash", "b": "bone"}), "ice": (ice(), {"i": "ice"}), "rope": (rope(), {"r": "rope"}), "drone": (drone(), {"p": "plastic"}), "gear": (gear(), {"m": "gearmetal", "s": "strap"})}
    for n, (e, tex) in things.items():
        v = {}
        for i, q in enumerate(WEAR):
            model(f"{n}_{q}", {**{k: f"{t}_{q}" for k, t in tex.items()}, "k": "rail"}, e)
            for f, y in FACE.items(): v[f"facing={f},wear={i}"] = {"model": T(f"{n}_{q}"), **({"y": y} if y else {})}
        w(R + f"blockstates/ls_{n}.json", {"variants": v}); item(n, n + "_fresh")
    v = {}
    for i, q in enumerate(WEAR):
        for o in (False, True):
            m = f"pack_{q}" + ("_open" if o else "")
            model(m, {"c": f"canvas_{q}", "s": f"strap_{q}", "r": f"rope_{q}", "k": "rail"}, pack(o))
            for f, y in FACE.items(): v[f"facing={f},open={'true' if o else 'false'},wear={i}"] = {"model": T(m), **({"y": y} if y else {})}
    w(R + "blockstates/ls_pack.json", {"variants": v}); item("pack", "pack_fresh")
    v, fv = {}, {}
    model("door_frame", {"f": "door_frame"}, frame())
    for i, q in enumerate(("wood", "steel", "closet", "front")):
        for hi in (0, 1):
            model(f"door_{q}_{hi}", {"d": f"door_{q}", "f": "door_frame", "h": "door_handle"}, door(i, hi))
            model(f"door_{q}_{hi}_open", {"d": "nothing_black", "f": "door_frame"}, [x for x in door(i, hi) if "#h" not in json.dumps(x)])
            for f, y in FACE.items():
                for o in ("false", "true"): v[f"facing={f},high={'true' if hi else 'false'},look={i},open={o}"] = {"model": T(f"door_{q}_{hi}" + ("_open" if o == "true" else "")), **({"y": y} if y else {})}
    lv = {}
    for hi in (0, 1):
        model(f"last_door_{hi}", {"d": "door_last", "f": "door_frame", "h": "door_steel"}, door(1, hi))
        for look in range(4):
            for f, y in FACE.items():
                for o in ("false", "true"): lv[f"facing={f},high={'true' if hi else 'false'},look={look},open={o}"] = {"model": T(f"last_door_{hi}"), **({"y": y} if y else {})}
    w(R + "blockstates/ls_last_door.json", {"variants": lv}); item("last_door", "last_door_0")
    w(R + "blockstates/ls_door.json", {"variants": v}); item("door", "door_wood_0")
    w(R + "blockstates/ls_door_frame.json", {"variants": {f"facing={f}": {"model": T("door_frame"), **({"y": y} if y else {})} for f, y in FACE.items()}}); item("door_frame", "door_frame")
    for n in ("nothing_white", "nothing_black"):
        w(R + f"models/block/stair/{n}.json", {"parent": "minecraft:block/cube_all", "ambientocclusion": False, "textures": {"all": T(n)}})
        w(R + f"blockstates/ls_{n}.json", {"variants": {"": {"model": T(n)}}}); item(n, n)
    for n in ("wrong_0", "wrong_1", "wrong_2", "wrong_3", "wrong_going"): w(R + f"models/block/stair/{n}.json", {"parent": "minecraft:block/cube_all", "ambientocclusion": False, "textures": {"all": T(n)}})
    w(R + "blockstates/ls_wrong.json", {"variants": {f"kind={i}": {"model": T(n)} for i, n in enumerate(("wrong_0", "wrong_1", "wrong_2", "wrong_3", "wrong_going"))}}); item("wrong", "wrong_0")
    for n in ("loose_0", "loose_1"): w(R + f"models/block/stair/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": T(n)}})
    w(R + "blockstates/ls_loose.json", {"variants": {"high=false": {"model": T("loose_0")}, "high=true": {"model": T("loose_1")}}}); item("loose", "loose_0")
    names = {"bones_sit": "Sitting Skeleton", "bones_lie": "Lying Skeleton", "ash": "Pile of Ash", "ice": "Ice on a Step", "pack": "Abandoned Backpack", "rope": "Abandoned Rope", "drone": "Broken Drone", "gear": "Abandoned Climbing Gear", "door": "Door", "door_frame": "Door Frame", "last_door": "The Last Door",
             "nothing_white": "White Nothing", "nothing_black": "Black Nothing", "wrong": "Wrong Block", "loose": "Loose Wall"}
    p = R + "lang/en_us.json"; lang = json.load(open(p))
    for k, t in names.items(): lang["block.backrooms.ls_" + k] = t
    open(p, "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
    for q in ("wither_immune", "dragon_immune"):
        p = ROOT + f"/src/main/resources/data/minecraft/tags/block/{q}.json"; d = json.load(open(p))
        d["values"] += [x for x in ("backrooms:ls_" + k for k in names) if x not in d["values"]]
        json.dump(d, open(p, "w"), indent=1)


main()
