#!/usr/bin/env python3
"""The real Basement's blocks (all original): wood panelling, bare concrete piers of the Vaults,
and the Vaults' old brick. Each tiles, and comes with its model, blockstate, item and name.

    PYTHONPATH=tools python3 tools/make_basement_real.py
"""
import json
import os

import numpy as np
from PIL import Image

from make_texture import periodic_noise

R = "src/main/resources/assets/backrooms/"
B = R + "textures/block/"
N = 64
rng = np.random.default_rng(1217)


def noise(s):
    return periodic_noise(rng, (N, N), s)


def save(a, name):
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGB").save(B + name + ".png", optimize=True)


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as fh:
        json.dump(obj, fh, indent=1)


# panelling: vertical boards, dark, damp-stained near the bottom
a = np.zeros((N, N, 3))
for x in range(N):
    board = x // 8
    tone = 0.8 + 0.2 * ((board * 37) % 7) / 7
    a[:, x] = np.array([92, 66, 42]) * tone
a *= (1 + 0.25 * noise(1.2))[..., None]
a[:, ::8] *= 0.55                                                   # the seams
a[(rng.random((N, N)) < 0.01)] *= 0.6
a *= np.linspace(1.0, 0.8, N)[:, None, None]
save(a, "basement_panelling")

# pier: poured concrete with form-tie holes and a stained foot
c = np.ones((N, N, 3)) * np.array([128, 126, 120]) * (1 + 0.18 * noise(2))[..., None]
c[(rng.random((N, N)) < 0.03)] *= 0.8
for y in (16, 48):
    for x in (16, 48):
        c[y - 1:y + 2, x - 1:x + 2] = (50, 48, 46)
c[N - 12:] *= np.linspace(1.0, 0.7, 12)[:, None, None]
save(c, "basement_pier")

# vault brick: small old brick, soot-dark
b = np.zeros((N, N, 3))
for row in range(N // 8):
    off = 8 if row % 2 else 0
    for x in range(N):
        k = ((x + off) // 16)
        b[row * 8:row * 8 + 8, x] = np.array([104, 58, 44]) * (0.75 + 0.25 * (((k * 13 + row * 7) % 9) / 9))
    b[row * 8] = (60, 56, 52)
    for x in range(off, N + off, 16):
        b[row * 8:row * 8 + 8, x % N] = (60, 56, 52)
b *= (1 + 0.2 * noise(2))[..., None] * 0.8
save(b, "basement_vault_brick")

lang = {}
for name, nice in (("basement_panelling", "Basement Panelling"), ("basement_pier", "Basement Pier"), ("basement_vault_brick", "Vault Brick")):
    w(R + f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{name}"}})
    w(R + f"blockstates/{name}.json", {"variants": {"": {"model": f"backrooms:block/{name}"}}})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/{name}"}})
    lang[f"block.backrooms.{name}"] = nice
p = R + "lang/en_us.json"
d = json.load(open(p))
d.update(lang)
json.dump(d, open(p, "w"), indent=1, ensure_ascii=False)
for tag in ():
    tp = f"src/main/resources/data/minecraft/tags/block/{tag}.json"
    t = json.load(open(tp))
    for name in lang:
        v = "backrooms:" + name.split(".")[-1]
        if v not in t["values"]:
            t["values"].append(v)
    json.dump(t, open(tp, "w"), indent=2)
print("ok")

# ---- the pull-chain lamp: a bulb on a cord, dark and lit
def lamp():
    tex = np.zeros((16, 16, 4), np.uint8)
    tex[:] = (0, 0, 0, 0)
    tex[:, 7:9] = (30, 28, 26, 255)                       # the cord
    tex[8:13, 5:11] = (200, 190, 150, 255)               # the bulb
    tex[13:15, 6:10] = (200, 190, 150, 255)
    tex[5:8, 6:10] = (70, 64, 58, 255)                    # the socket
    Image.fromarray(tex, "RGBA").save(B + "pull_chain_lamp.png")
    lit = tex.copy()
    lit[8:15, 5:11][lit[8:15, 5:11][..., 3] > 0] = (255, 244, 190, 255)
    Image.fromarray(lit, "RGBA").save(B + "pull_chain_lamp_lit.png")
    for name, t in (("pull_chain_lamp", "pull_chain_lamp"), ("pull_chain_lamp_lit", "pull_chain_lamp_lit")):
        w(R + f"models/block/{name}.json", {"parent": "minecraft:block/block", "textures": {"all": f"backrooms:block/{t}", "particle": f"backrooms:block/{t}"},
          "elements": [{"from": [8, 0, 8], "to": [8, 16, 8], "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": 45},
                        "faces": {"north": {"texture": "#all"}, "south": {"texture": "#all"}}},
                       {"from": [8, 0, 8], "to": [8, 16, 8], "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": -45},
                        "faces": {"north": {"texture": "#all"}, "south": {"texture": "#all"}}}]})
    w(R + "blockstates/pull_chain_lamp.json", {"variants": {"lit=false": {"model": "backrooms:block/pull_chain_lamp"}, "lit=true": {"model": "backrooms:block/pull_chain_lamp_lit"}}})
    w(R + "items/pull_chain_lamp.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/pull_chain_lamp"}})
    d = json.load(open(R + "lang/en_us.json"))
    d["block.backrooms.pull_chain_lamp"] = "Pull-Chain Lamp"
    json.dump(d, open(R + "lang/en_us.json", "w"), indent=1, ensure_ascii=False)


lamp()
