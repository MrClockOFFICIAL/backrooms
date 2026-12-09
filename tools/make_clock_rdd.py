#!/usr/bin/env python3
"""The Clock RDD's parts (clock/ClockRdd.java): the brass Clockwork Ring block, the Clockwork Core (a clock face), and the Clock Part item.
Textures 32 x 32 (blocks) and 16 x 16 (item), models, blockstates, item definitions, recipes and lang. Deterministic."""
import json, os
import numpy as np
from PIL import Image

R = "src/main/resources/assets/backrooms/"
D = "src/main/resources/data/backrooms/recipe/"
rng = np.random.default_rng(2112)
lang = json.load(open(R + "lang/en_us.json"))

def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(obj, open(path, "w"), indent=1)

def save(name, a, mode="RGB", sub="block"):
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), mode).save(R + f"textures/{sub}/{name}.png")

N = 32
def brass(n=N):
    a = np.zeros((n, n, 3), np.float32); a[:] = (176, 134, 52)
    a += rng.normal(0, 7, (n, n, 1))
    for y in range(n): a[y] += np.sin(y * 0.9) * 3                 # brushed lines
    return a

def circle(a, cx, cy, r, col, th=1.0):
    for y in range(N):
        for x in range(N):
            d = np.hypot(x - cx + 0.5, y - cy + 0.5)
            if abs(d - r) <= th: a[y, x] = col

# the ring block: brass plate with a riveted border and a cog
ring = brass()
ring[0:2] = ring[-2:] = ring[:, 0:2] = ring[:, -2:] = (120, 90, 34)
for p in ((3, 3), (28, 3), (3, 28), (28, 28)): ring[p[1]-1:p[1]+1, p[0]-1:p[0]+1] = (222, 190, 110)
circle(ring, 16, 16, 9, (96, 70, 26), 1.5)
for k in range(12):                                                  # cog teeth
    ang = k * np.pi / 6
    x, y = int(16 + np.cos(ang) * 11), int(16 + np.sin(ang) * 11)
    ring[y-1:y+2, x-1:x+2] = (96, 70, 26)
ring[14:18, 14:18] = (222, 190, 110)
save("clock_ring", ring)

# the core: a clock face, twelve ticks and two hands, glowing amber
core = brass()
core[0:2] = core[-2:] = core[:, 0:2] = core[:, -2:] = (110, 80, 30)
face = np.zeros((N, N), bool)
for y in range(N):
    for x in range(N):
        if np.hypot(x - 15.5, y - 15.5) < 12.5: core[y, x] = (238, 222, 170) + rng.normal(0, 4, 3)
circle(core, 16, 16, 12.5, (70, 50, 20), 1.0)
for k in range(12):
    ang = k * np.pi / 6
    for r in (9.5, 10.5, 11.5):
        x, y = int(15.5 + np.sin(ang) * r), int(15.5 - np.cos(ang) * r)
        core[y, x] = (40, 30, 14)
for r in range(0, 9):                                                # hour hand to ten, minute hand to two
    core[int(15.5 - r * 0.5), int(15.5 - r * 0.866 * 0.5)] = (30, 20, 10)
for r in range(0, 11):
    core[int(15.5 - r * 0.5), int(15.5 + r * 0.866)] = (30, 20, 10)
core[14:18, 14:18] = (200, 40, 30)
save("clock_ring_core", core)

# the item: a small cog with a hole
it = np.zeros((16, 16, 4), np.uint8)
for y in range(16):
    for x in range(16):
        d = np.hypot(x - 7.5, y - 7.5)
        ang = np.arctan2(y - 7.5, x - 7.5)
        teeth = 6.5 + (1.4 if int((ang + np.pi) / (np.pi / 4)) % 2 == 0 else 0)
        if 2.2 < d < teeth: it[y, x] = (196 + int(rng.integers(-12, 12)), 150 + int(rng.integers(-10, 10)), 56, 255)
Image.fromarray(it, "RGBA").save(R + "textures/item/clock_part.png")

for n, t in (("clock_ring", "Clockwork Ring"), ("clock_ring_core", "Clockwork Core")):
    w(R + f"models/block/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{n}"}})
    w(R + f"blockstates/{n}.json", {"variants": {"": {"model": f"backrooms:block/{n}"}}})
    w(R + f"items/{n}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/{n}"}})
    lang[f"block.backrooms.{n}"] = t
w(R + "models/item/clock_part.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "backrooms:item/clock_part"}})
w(R + "items/clock_part.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/clock_part"}})
lang["item.backrooms.clock_part"] = "Clock Part"
lang["block.backrooms.clock_ring.no_signal"] = "The ring only answers in the Clock Dimension."
lang["block.backrooms.clock_ring.already"] = "A ring is already open here."
lang["block.backrooms.clock_ring.incomplete"] = "The ring is not whole: fifteen Clockwork Rings round a Clockwork Core, five across and five high."
lang["block.backrooms.clock_ring.no_computer"] = "Nothing answers. A research computer must stand within four blocks."
lang["block.backrooms.clock_ring.no_power"] = "The ring is dark. A research generator within eight blocks needs 200 power."
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1)

w(D + "clock_ring.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["SPS", "S S", "SPS"],
   "key": {"S": "backrooms:scrap_alloy", "P": "backrooms:clock_part"}, "result": {"id": "backrooms:clock_ring", "count": 4}})
w(D + "clock_ring_core.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["PSP", "SCS", "PSP"],
   "key": {"S": "backrooms:scrap_alloy", "P": "backrooms:clock_part", "C": "minecraft:clock"}, "result": {"id": "backrooms:clock_ring_core", "count": 1}})
print("clock rdd assets done")
