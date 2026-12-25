#!/usr/bin/env python3
"""Level 9223372036854775807: the staircase's treads (free-angle wedges cut into blocks), their exact collision (written to longstair/StepTable.java: generated, don't edit), the concrete, and the block files.

The stair: 72 steps a turn, half a block each, so a quarter turn is 18 steps and 9 blocks and then repeats, turned by 90 degrees. Block layer T of a quarter (0-8) holds the treads whose tops are at T + 1/2
(step 2T+1) and T + 1 (step 2T+2). Step k's middle is at (k + 1/2) * 5 degrees, x towards z, round the corner of four blocks."""
import json, math, os
import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
R = ROOT + "/src/main/resources/assets/backrooms/"
JAVA = ROOT + "/src/main/java/net/lal/backrooms/longstair/StepTable.java"
RI, RO, WIDE, TH, STEP = 14.0, 17.0, 1.5, 7, math.radians(5)
rng = np.random.default_rng(9223372036854775807)


def w(path, o):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(o, open(path, "w"), indent=1)


# ------------------------------------------------------------------ the concrete

def noise(n, cells):
    g = rng.random((cells, cells))
    g = np.pad(g, ((0, 1), (0, 1)), mode="wrap")
    t = np.arange(n) * cells / n
    i = t.astype(int); f = t - i; f = f * f * (3 - 2 * f)
    a = g[i][:, i] * (1 - f) + g[i][:, i + 1] * f
    b = g[i + 1][:, i] * (1 - f) + g[i + 1][:, i + 1] * f
    return a * (1 - f[:, None]) + b * f[:, None]


def concrete(n, base, rough=1.0, holes=0, speck=0.0, stains=0):
    a = base + rough * (14 * (noise(n, 4) - .5) + 10 * (noise(n, 8) - .5) + 7 * (noise(n, 32) - .5) + rng.normal(0, 2.2, (n, n)))
    if speck:
        a += np.where(rng.random((n, n)) < .16, -speck, 0) + np.where(rng.random((n, n)) < .1, speck * .8, 0)
    for _ in range(holes):
        x, y = rng.integers(0, n, 2)
        a[y, x] -= 38
        a[(y + 1) % n, x] += 9
    for _ in range(stains):
        x, wd, top = rng.integers(0, n), rng.integers(1, 4), rng.integers(0, n // 2)
        for k in range(wd):
            ln = rng.integers(n // 4, n // 2)
            a[top:top + ln, (x + k) % n] -= np.linspace(16, 0, len(a[top:top + ln]))
    return a


def save(name, a):
    g = np.clip(a, 0, 255)
    rgb = np.stack([g * 1.0, g * .995, g * .975], -1)                 # nearly, not quite, colourless
    p = R + "textures/block/stair/" + name + ".png"
    os.makedirs(os.path.dirname(p), exist_ok=True)
    Image.fromarray(rgb.clip(0, 255).astype("uint8")).save(p)


def textures():
    n = 128                                                            # the tread: its top in the upper half, its underside in the lower, 3 blocks by 1.5
    for v in range(3):
        a = concrete(n, 158, .9, 26, 9)
        a[64:] = concrete(n, 74, .8, 30)[64:]                          # nothing lights it from below
        u = np.linspace(0, 1, n)
        a[:64] += (u * 20 - 8)[None]                                   # the void's side is the bright one
        a[64:] += (u * 30 - 10)[None]
        a[0:2] += 16; a[61:64] -= 14                                   # worn edges
        a[:64, -3:] += 22; a[:64, :2] -= 10
        save(f"tread_{v}", a)
    e = concrete(64, 118, .9, 12)
    save("tread_side", e)
    save("tread_outer", concrete(64, 205, .7, 10))
    save("tread_inner", concrete(64, 60, .7, 8))
    wall = concrete(64, 128, 1, 6, 0, 4)
    for y in (0, 16, 32, 48):                                          # the marks of the boards it was cast in
        wall[y] -= 20; wall[(y + 1) % 64] += 6
    save("wall", wall)
    save("wall_stained", concrete(64, 116, 1.6, 8, 0, 14))
    save("pillar", concrete(64, 140, 1, 10, 0, 3))
    f = concrete(64, 122, 1.1, 5, 5)
    save("floor", f)
    save("ceiling", concrete(64, 96, 1, 12))
    white = concrete(64, 214, .35, 0)
    save("plaster", white)
    save("rail", concrete(64, 20, .3, 0))


# ------------------------------------------------------------------ the treads

def tread(k):
    a = (k + .5) * STEP
    return a, ((RI + RO) / 2 * math.cos(a), (RI + RO) / 2 * math.sin(a))


def inside(k, x, z):
    a, (cx, cz) = tread(k)
    dx, dz = x - cx, z - cz
    r, t = dx * math.cos(a) + dz * math.sin(a), -dx * math.sin(a) + dz * math.cos(a)
    return abs(r) <= (RO - RI) / 2 and abs(t) <= WIDE / 2


def mask(k, i, j):
    m = 0
    for a in range(8):
        for b in range(8):
            if inside(k, i + (a + .5) / 8, j + (b + .5) / 8):
                m |= 1 << (a * 8 + b)
    return m


def layers():
    out = []
    for t in range(9):
        cells = []
        for i in range(-6, 19):
            for j in range(-3, 19):
                lo, hi = mask(2 * t + 1, i, j), mask(2 * t + 2, i, j)
                hosts = []
                for s, k in enumerate((2 * t + 1, 2 * t + 2)):
                    a, _ = tread(k)
                    for half, r in enumerate((RI + .75, RI + 2.25)):
                        if (math.floor(r * math.cos(a)), math.floor(r * math.sin(a))) == (i, j):
                            hosts.append((k, half, r * math.cos(a) - i, r * math.sin(a) - j, a, s))
                if lo or hi or hosts:
                    cells.append((i, j, lo, hi, hosts))
        out.append(cells)
    return out


# ------------------------------------------------------------------ the sweeping balustrade (the author's picture 03), along the outside of the first steps up

SLATS, RR, THICK, OVER, UNDER = 6, 17.2, .3, 1.0, .9                    # slats a step, how far out, how thick, how far over the treads and under them


def slats(t):
    """Every upright slice of it in block layer t of a quarter: (x, z) of its middle, its angle, from what height to what (within the layer), and whether it's the handrail."""
    out = []
    for n in range(-14 * SLATS, 34 * SLATS):
        a = (n + .5) / SLATS * STEP
        h = (n + .5) / SLATS / 2
        for lo, hi, rail in ((h - UNDER, h + OVER, False), (h + OVER, h + OVER + .11, True)):
            y0, y1 = max(lo, t), min(hi, t + 1)
            if y1 - y0 > .001:
                out.append((RR * math.cos(a), RR * math.sin(a), a, y0 - t, y1 - t, rail, n))
    return out


def railed(t, cells):
    """The layer's cells with the balustrade added: the same ones first, then its own."""
    by = {}
    for q in slats(t):
        by.setdefault((math.floor(q[0]), math.floor(q[1])), []).append(q)
    out = []
    for c in cells + [(i, j, 0, 0, []) for i, j in sorted(by) if (i, j) not in {(q[0], q[1]) for q in cells}]:
        m, y0, y1 = 0, 1.0, 0.0
        for a in range(8):
            for b in range(8):
                x, z = c[0] + (a + .5) / 8, c[1] + (b + .5) / 8
                if abs(math.hypot(x, z) - RR) > THICK / 2 + .03:
                    continue
                h = math.atan2(z, x) / STEP / 2
                h = min((h + e for e in (0, 36, -36)), key=lambda v: abs(v - t))
                lo, hi = max(h - UNDER, t) - t, min(h + OVER + .11, t + 1) - t
                if hi > lo:
                    m |= 1 << (a * 8 + b); y0, y1 = min(y0, lo), max(y1, hi)
        mine = by.get((c[0], c[1]), [])
        if c[2] or c[3] or c[4] or m or mine:
            out.append(c + (mine, m, int(y0 * 16) if m else 0, math.ceil(y1 * 16) if m else 0))
    return out


def slat(i, j, q):
    x, z, a, y0, y1, rail, n = q
    r = lambda v: round(v, 4)
    half, long = (THICK / 2 + (.05 if rail else 0)) * 16, RR * STEP / SLATS * 8 + .35
    cx, cz = (x - i) * 16, (z - j) * 16
    u = (n * 3.9) % 12
    side = {"uv": [r(u), r(16 - y1 * 16), r(u + 4), r(16 - y0 * 16)], "texture": "#rail" if rail else "#plaster"}
    f = {"east": side, "west": side}
    end = {"uv": [0, r(16 - y1 * 16), 4, r(16 - y0 * 16)], "texture": side["texture"]}
    f["north"] = f["south"] = end
    if y1 < 1 or rail: f["up"] = {"uv": [0, 0, 5, 5], "texture": side["texture"]}
    if y0 > 0: f["down"] = {"uv": [0, 0, 5, 5], "texture": side["texture"]}
    return {"from": [r(cx - half), r(y0 * 16), r(cz - long)], "to": [r(cx + half), r(y1 * 16), r(cz + long)], "rotation": {"axis": "y", "angle": r(-math.degrees(a)), "origin": [r(cx), 0, r(cz)]}, "faces": f}


def newel():
    """The curl it starts from: a drum with a black cap."""
    e = []
    for k in range(6):
        for rad, y0, y1, t in ((11, 0, 17.6, "plaster"), (12, 17.6, 19.4, "rail")):
            w = rad * math.tan(math.pi / 12)
            face = {"uv": [2, 0, 8, 16], "texture": "#" + t}
            cap = {"uv": [2, 2, 14, 6], "texture": "#" + t}
            y = 0 if k == 0 else .01 * k                                   # (so that no two of the caps lie in one plane)
            e.append({"from": [round(8 - rad, 3), y0, round(8 - w, 3)], "to": [8 + rad, round(y1 + (y if t == "rail" else 0), 3), round(8 + w, 3)], "rotation": {"axis": "y", "angle": 30 * k, "origin": [8, 0, 8]},
                      "faces": {"east": face, "west": face, "up": cap, "down": cap}})
    return e


def element(k, half, x, z, a, s):
    y1 = 8 * (s + 1); y0 = y1 - TH
    u0, u1 = half * 8, half * 8 + 8
    v = 0.0
    f = {"up": {"uv": [u0, 0, u1, 8], "texture": f"#t{k % 3}"}, "down": {"uv": [u0, 8, u1, 16], "texture": f"#t{k % 3}"},
         "north": {"uv": [0, 0, 16, 5], "texture": "#side"}, "south": {"uv": [0, 6, 16, 11], "texture": "#side"}}
    f["east" if half else "west"] = {"uv": [0, 0, 16, 5], "texture": "#outer" if half else "#inner"}
    r = lambda q: round(q, 4)
    return {"from": [r(x * 16 - 12), y0, r(z * 16 - WIDE * 8)], "to": [r(x * 16 + 12), y1, r(z * 16 + WIDE * 8)],
            "rotation": {"axis": "y", "angle": r(-math.degrees(a)), "origin": [r(x * 16), y0, r(z * 16)]}, "faces": f}


T = lambda n: "backrooms:block/stair/" + n


def main():
    textures()
    ls = layers()
    n = max(len(c) for c in ls)
    tex = {"t0": T("tread_0"), "t1": T("tread_1"), "t2": T("tread_2"), "side": T("tread_side"), "outer": T("tread_outer"), "inner": T("tread_inner"), "particle": T("tread_side")}
    w(R + "models/block/stair/none.json", {"textures": {"particle": T("tread_side")}, "elements": []})
    variants = {}
    for t, cells in enumerate(ls):
        for c in range(n):
            m = "backrooms:block/stair/none"
            if c < len(cells) and cells[c][4]:
                w(R + f"models/block/stair/step_{t}_{c}.json", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": tex, "elements": [element(*h) for h in cells[c][4]]})
                m = f"backrooms:block/stair/step_{t}_{c}"
            ms = {"both": m}                                           # and with one of the two treads that share the block gone
            for s, part in enumerate(("low", "high")):
                own = [h for h in cells[c][4] if h[5] == s] if c < len(cells) else []
                ms[part] = "backrooms:block/stair/none"
                if own:
                    w(R + f"models/block/stair/step_{t}_{c}_{part}.json", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": tex, "elements": [element(*h) for h in own]})
                    ms[part] = f"backrooms:block/stair/step_{t}_{c}_{part}"
            for q in range(4):
                for part, pm in ms.items():
                    variants[f"cell={c},layer={t},part={part},quarter={q}"] = dict({"model": pm}, **({"y": 90 * q} if q else {}))
    w(R + "blockstates/ls_step.json", {"variants": variants})
    # a whole tread by itself, for while it's off its place
    for v in range(3):
        side, end = {"uv": [0, 0, 16, 5], "texture": "#side"}, lambda n: {"uv": [0, 0, 16, 5], "texture": "#" + n}
        w(R + f"models/block/stair/tread_{v}.json", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": tex, "elements": [{"from": [-16, 0, -4], "to": [32, TH, 20],
          "faces": {"up": {"uv": [0, 0, 16, 8], "texture": f"#t{v}"}, "down": {"uv": [0, 8, 16, 16], "texture": f"#t{v}"}, "north": side, "south": side, "east": end("outer"), "west": end("inner")}}]})
    w(R + "blockstates/ls_tread.json", {"variants": {f"kind={v}": {"model": f"backrooms:block/stair/tread_{v}"} for v in range(3)}})
    w(R + "items/ls_tread.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/stair/tread_0"}})
    rl = [railed(t, c) for t, c in enumerate(ls)]
    rn = max(len(c) for c in rl)
    tex = dict(tex, plaster=T("plaster"), rail=T("rail"))
    variants = {}
    for t, cells in enumerate(rl):
        for c in range(rn):
            m = "backrooms:block/stair/none"
            if c < len(cells) and (cells[c][4] or cells[c][5]):
                w(R + f"models/block/stair/railed_{t}_{c}.json", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": tex,
                                                                     "elements": [element(*h) for h in cells[c][4]] + [slat(cells[c][0], cells[c][1], q) for q in cells[c][5]]})
                m = f"backrooms:block/stair/railed_{t}_{c}"
            for q in range(4):
                variants[f"cell={c},layer={t},quarter={q}"] = dict({"model": m}, **({"y": 90 * q} if q else {}))
    w(R + "blockstates/ls_step_railed.json", {"variants": variants})
    w(R + "items/ls_step_railed.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/stair/plaster"}})
    w(R + "models/block/stair/newel.json", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": {"plaster": T("plaster"), "rail": T("rail"), "particle": T("plaster")}, "elements": newel()})
    w(R + "blockstates/ls_newel.json", {"variants": {"": {"model": "backrooms:block/stair/newel"}}})
    w(R + "items/ls_newel.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/stair/newel"}})
    for name, faces in (("wall", "wall"), ("wall_stained", "wall_stained"), ("pillar", "pillar"), ("floor", "floor"), ("ceiling", "ceiling"), ("plaster", "plaster")):
        w(R + f"blockstates/ls_{name}.json", {"variants": {"": {"model": f"backrooms:block/stair/{name}"}}})
        w(R + f"models/block/stair/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": T(faces)}})
        w(R + f"items/ls_{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/stair/{name}"}})
    host = next(c for c, q in enumerate(ls[0]) if q[4])
    w(R + "items/ls_step.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/stair/step_0_{host}"}})
    rows = [f"            {{{t}, {c}, {q[0]}, {q[1]}, 0x{q[2]:x}L, 0x{q[3]:x}L}}," for t, cells in enumerate(ls) for c, q in enumerate(cells)]
    rails = [f"            {{{t}, {c}, {q[0]}, {q[1]}, 0x{q[2]:x}L, 0x{q[3]:x}L, 0x{q[6]:x}L, {q[7]}, {q[8]}}}," for t, cells in enumerate(rl) for c, q in enumerate(cells)]
    os.makedirs(os.path.dirname(JAVA), exist_ok=True)
    open(JAVA, "w").write("package net.lal.backrooms.longstair;\n\n/** Made by tools/make_stair64.py; don't edit. One quarter turn's blocks: layer, cell, x, z, and which eighths of the block (x * 8 + z) the lower and the upper tread cover. */\nfinal class StepTable {\n    private StepTable() {}\n\n"
                          f"    static final int CELLS = {n};\n    static final long[][] ROWS = {{\n" + "\n".join(rows) + "\n    };\n\n"
                          f"    /** The same with the balustrade: then which eighths it covers, and from what height to what (sixteenths). */\n    static final int RAILED_CELLS = {rn};\n    static final long[][] RAILED = {{\n" + "\n".join(rails) + "\n    };\n}\n")
    names = {"tread": "Loose Concrete Step", "step": "Floating Concrete Step", "step_railed": "Concrete Step with a Balustrade", "newel": "Balustrade Newel", "wall": "Shaft Wall", "wall_stained": "Stained Shaft Wall", "pillar": "Shaft Pillar", "floor": "Starting Room Floor", "ceiling": "Starting Room Ceiling", "plaster": "White Plaster"}
    p = R + "lang/en_us.json"
    lang = json.load(open(p))
    for k, t in names.items(): lang["block.backrooms.ls_" + k] = t
    open(p, "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
    for q in ("wither_immune", "dragon_immune"):
        p = ROOT + f"/src/main/resources/data/minecraft/tags/block/{q}.json"
        d = json.load(open(p))
        d["values"] += [v for v in ("backrooms:ls_" + k for k in names) if v not in d["values"]]
        json.dump(d, open(p, "w"), indent=1)
    print(rn, "with the balustrade;", n, "cells a layer at most;", len(rows), "in a quarter")


if __name__ == "__main__":
    main()
