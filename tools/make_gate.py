#!/usr/bin/env python3
"""The Reality Displacement Device's blocks: models, textures, meshes, blockstates, items, loot [ANSWER 31 Dec: "3d and high quality"].

The shapes are in gate_tanks.py (generators, pumps), gate_parts.py (all the other pieces) and gate_ring.py (the finished ring); gate_looks.py
has the materials, gatebake.py paints them. What stands still is a block model; what moves, and the finished ring, is a mesh for GateMesh.

    python3 tools/make_gate.py            (from the project's folder; about 20 seconds)
    python3 tools/make_gate.py tower_1    (only these)
"""
import os, sys
os.chdir(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")); sys.path.insert(0, "tools")
import json
from concurrent.futures import ProcessPoolExecutor
import modelkit as K
import gate_tanks, gate_parts, gate_ring
from gatebake import *

D = "src/main/resources/data/"
ROT = K.ROT
M = "backrooms:block/"


def w(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, "w"), separators=(",", ":"))


def write_block(name, variants, item, multipart=None, only=None):
    w(R + f"blockstates/{name}.json", {"multipart": multipart} if multipart else {"variants": variants})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": item}})
    c = {"type": "minecraft:survives_explosion"}
    if only: c = {"type": "minecraft:all_of", "terms": [c, {"type": "minecraft:match_block", "blocks": "backrooms:" + name, "state": only}]}      # (what's two or four blocks big drops one)
    w(D + f"backrooms/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "backrooms:" + name}], "condition": c}]})


def turned(m, d): return {"model": m} | ({"y": ROT[d]} if ROT[d] else {})


def face(m, e=""): return {f"facing={d}{e}": turned(m, d) for d in ROT}


def tank(a):
    part, t = a.rsplit("_", 1); k = gate_tanks.TANKS[a]().bake(); k.save_texture(); n = f"gate_{a}"; v = {}
    for main, cell in (("true", (0, 0, 0)), ("false", (-1, 0, 0))):
        for on in (False, True): v |= face(k.json_model(f"{n}_{'a' if main == 'true' else 'b'}{'_on' if on else ''}", on, ("still",), cell, lo=(-1, 0, 0)), f",main={main},on={str(on).lower()}")
    i = k.json_model(f"{n}_item", True, None, scale=.62, about=(0, 0, 8), move=(8, 3, 0), display=K.scaled_display(.92), simple=True); k.mesh([g for g in k.info if g != "still"]); write_block(n, v, i, only={"main": "true"})


def part(a):
    p, t = a.rsplit("_", 1); n = f"gate_{'ring' if p == 'slab' else p}_{t}"; disp = K.BLOCK_DISPLAY
    if p == "lamp":
        v = {}
        for c, col in (("off", None), ("green", "green"), ("amber", "amber"), ("red", "redlit")):
            k = gate_parts.PARTS[p](int(t)); k.name = a + ("" if c == "off" else "_" + c)
            for b in k.b:
                if b.lit == "on": b.lit = col
            k.bake(); k.save_texture(); v[c] = k.json_model(f"{n}_{c}", c != "off", display=disp)
        return write_block(n, {f"signal={c}": {"model": m} for c, m in v.items()}, v["amber"])
    k = gate_parts.make(a); k.save_texture(burnt=p in ("magnet", "core"))
    if p == "slab":
        m = k.json_model(n, display=disp); return write_block(n, {"formed=false,axis=x": {"model": m}, "formed=false,axis=z": {"model": m, "y": 90}, "formed=true": {"model": M + "gate_formed_" + t}}, m)
    if p in ("magnet", "core"):
        m = k.json_model(n, p == "core", display=disp); on = k.json_model(n + "_on", True, display=disp); z = k.json_model(n + "_burnt", tex=f"{M}gate/{a}_burnt", display=disp)
        return write_block(n, {"formed=true": {"model": M + "gate_formed_" + t}, "formed=false,burnt=true": {"model": z}, "formed=false,burnt=false": {"model": m}}, on)
    if p == "computer": m = k.json_model(n, True, display=disp); return write_block(n, face(m), m)
    if p == "frame": m = k.json_model(n, True, display=disp); return write_block(n, {"": {"model": m}}, m)
    if p == "tower":
        v = {f"part={y},on={str(on).lower()}": {"model": k.json_model(f"{n}_{y}{'_on' if on else ''}", on, ("still",), (0, y, 0), hi=(0, 3, 0))} for y in range(4) for on in (False, True)}
        i = k.json_model(n + "_item", True, None, scale=.42, about=(8, 32, 8), move=(0, -24, 0), display=K.scaled_display(.9), simple=True); k.mesh([g for g in k.info if g != "still"]); return write_block(n, v, i, only={"part": "0"})
    if p == "foot":
        r, s = k.json_model(n, True, ("still", "ring"), display=disp), k.json_model(n + "_arm", True, ("still", "arm")); return write_block(n, face(r, ",arm=false") | face(s, ",arm=true"), r)
    if p == "ramp":
        mp = []
        for hi, g in (("false", "low"), ("true", "high")):
            m = k.json_model(f"{n}_{g}", True, (g,)); l, r = k.json_model(f"{n}_{g}_left", True, (g + "_l",)), k.json_model(f"{n}_{g}_right", True, (g + "_r",))
            for d in ROT: mp += [{"when": {"high": hi, "facing": d}, "apply": turned(m, d)}, {"when": {"high": hi, "facing": d, "left": "true"}, "apply": turned(l, d)}, {"when": {"high": hi, "facing": d, "right": "true"}, "apply": turned(r, d)}]
        i = k.json_model(n + "_item", True, ("high", "high_l", "high_r"), scale=.8, about=(8, 8, 8), move=(0, -2, 0), display=disp); return write_block(n, None, i, mp)
    if p == "conduit":
        m = {g: k.json_model(f"{n}_{g}", True, (g,)) for g in ("arm", "knot", "plug", "up", "down")}; i = k.json_model(n + "_item", True, ("arm", "knot"), move=(0, 4, 0), display=disp)
        on = "true|plug"; N, S, E, W = "north", "south", "east", "west"
        knot = [{"up": "true"}, {"down": "true"}] + [{a_: on, b_: on} for a_ in (N, S) for b_ in (E, W)] + [{a_: "false", b_: "false"} for a_ in (N, S) for b_ in (E, W)]      # (everywhere but on a straight run)
        mp = [{"when": {"OR": knot}, "apply": {"model": m["knot"]}}] + [{"when": {d: on}, "apply": turned(m["arm"], d)} for d in ROT] + [{"when": {d: "plug"}, "apply": turned(m["plug"], d)} for d in ROT] + [{"when": {d: "true"}, "apply": {"model": m[d]}} for d in ("up", "down")]
        return write_block(n, None, i, mp)


def whole(a):
    t = int(a.rsplit("_", 1)[1]); k = gate_ring.baked(t); k.save_texture(folder="entity"); k.mesh()
    w(R + f"models/block/gate_formed_{t}.json", {"textures": {"particle": f"{M}gate/slab_{t}"}, "elements": []})
    r = np.random.default_rng(t); c = {1: (46, 43, 40), 2: (36, 37, 40), 3: (62, 65, 73)}[t]; y, x = np.mgrid[0:16, 0:16]           # what hangs from the towers: v along it
    im = np.array(c)[None, None] * (.75 + .45 * np.sin((y + x * .5) * math.pi / (2 if t < 3 else 4)) ** 2)[..., None] + (r.random((16, 16)) - .5)[..., None] * 9
    Image.fromarray(im.clip(0, 255).astype(np.uint8)).save(R + f"textures/entity/gate/cable_{t}.png")


def job(a):
    p = a.rsplit("_", 1)[0]; (tank if a in gate_tanks.TANKS else whole if p == "whole" else part)(a); return a


if __name__ == "__main__":
    todo = sys.argv[1:] or ["whole_2", "whole_1", "whole_3"] + list(gate_tanks.TANKS) + [f"{p}_{t}" for p in gate_parts.PARTS for t in (1, 2, 3)]
    with ProcessPoolExecutor(3) as ex: done = list(ex.map(job, todo))
    print("gate blocks done:", len(done))
