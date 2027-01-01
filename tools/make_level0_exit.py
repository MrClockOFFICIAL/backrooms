#!/usr/bin/env python3
"""The Exit (the Level 0 update): an ordinary grey commercial door with a push bar and a thin line of daylight round its edges (three blocks: the
lower and upper door, and a glowing green EXIT sign over it). Writes textures, models, blockstate, item and name.

    python3 tools/make_level0_exit.py
"""
import json

import numpy as np
from PIL import Image, ImageDraw

R = "src/main/resources/assets/backrooms/"
B = R + "textures/block/"
N = 128
rng = np.random.default_rng(777)


def noisy(a, amt=7):
    return np.clip(a + (rng.random(a.shape[:2]) - 0.5)[..., None] * amt, 0, 255)


def door(part):
    """part 0: the lower half, 1: the upper half. Grey painted steel, a daylight line round the edges, a push bar across the lower half."""
    a = np.zeros((N, N, 3)) + np.array([118, 122, 124])
    a = noisy(a, 9)
    a[:, :6] = np.array([232, 238, 226])                    # daylight: a thin pale line down both sides (and across the top of the upper half)
    a[:, N - 6:] = np.array([232, 238, 226])
    if part == 1:
        a[:6] = np.array([232, 238, 226])
    else:
        a[N - 3:] = np.array([232, 238, 226])
    a[:, 6:9] *= 0.7
    a[:, N - 9:N - 6] *= 0.7                                # the frame's shadow
    im = Image.fromarray(a.astype(np.uint8), "RGB")
    d = ImageDraw.Draw(im)
    if part == 0:
        d.rectangle([14, 34, N - 15, 46], fill=(176, 178, 180))      # the push bar
        d.rectangle([14, 44, N - 15, 46], fill=(92, 94, 96))
        d.rectangle([10, 34, 16, 50], fill=(70, 72, 74))
        d.rectangle([N - 17, 34, N - 11, 50], fill=(70, 72, 74))
        d.rectangle([N - 44, 70, N - 20, 84], fill=(60, 60, 62))     # a lock plate
    else:
        d.rectangle([22, 24, N - 23, 52], outline=(88, 90, 92), width=2)       # a pressed panel
    return im


LETTERS = {"E": ["111", "100", "110", "100", "111"], "X": ["101", "101", "010", "101", "101"], "I": ["111", "010", "010", "010", "111"], "T": ["111", "010", "010", "010", "010"]}


def sign():
    im = Image.new("RGB", (N, N), (118, 122, 124))
    d = ImageDraw.Draw(im)
    d.rectangle([4, 30, N - 5, 98], fill=(14, 60, 28), outline=(10, 36, 18), width=3)
    x = 12
    for ch in "EXIT":
        for r, row in enumerate(LETTERS[ch]):
            for c, v in enumerate(row):
                if v == "1":
                    d.rectangle([x + c * 8, 42 + r * 10, x + c * 8 + 6, 42 + r * 10 + 8], fill=(150, 255, 170))
        x += 28
    a = np.asarray(im).astype(float)
    glow = np.asarray(Image.fromarray(np.asarray(im).astype(np.uint8)).filter(__import__("PIL.ImageFilter", fromlist=["x"]).GaussianBlur(5)), float)
    a = np.clip(a + glow * 0.35 * np.array([0.3, 1.0, 0.4]), 0, 255)
    return Image.fromarray(noisy(a, 5).astype(np.uint8), "RGB")


def side():
    return Image.fromarray(noisy(np.zeros((N, N, 3)) + np.array([104, 108, 110]), 8).astype(np.uint8), "RGB")


def glow():
    """The white behind the door: pure white, a touch brighter at the middle, with a little soft grain."""
    yy, xx = np.mgrid[0:N, 0:N]
    a = 245 + 10 * (1 - (np.hypot(xx - N / 2, yy - N / 2) / (N * 0.75)).clip(0, 1))
    a = np.repeat(a[..., None], 3, 2) * np.array([1.0, 1.0, 0.985])
    return Image.fromarray(np.clip(noisy(a, 4), 0, 255).astype(np.uint8), "RGB")


def w(path, obj):
    with open(path, "w") as fh:
        json.dump(obj, fh, indent=1)


door(0).save(B + "exit_door_lower.png")
door(1).save(B + "exit_door_upper.png")
sign().save(B + "exit_sign.png")
side().save(B + "exit_side.png")
glow().save(B + "exit_glow.png")
w(R + "models/block/exit_open.json", {"ambientocclusion": False, "textures": {"all": "backrooms:block/exit_glow", "particle": "backrooms:block/exit_glow"},
    "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "shade_direction_override": "up", "light_emission": 15, "faces": {d: {"texture": "#all", "cullface": d}
                  for d in ("north", "south", "east", "west", "up", "down")}}]})
vs = {}
for part, front in enumerate(("exit_door_lower", "exit_door_upper", "exit_sign")):
    for real in ("true", "false"):
        pass
    w(R + f"models/block/exit_part_{part}.json", {"parent": "minecraft:block/cube", "textures": {
        "particle": "backrooms:block/exit_side", "down": "backrooms:block/exit_side", "up": "backrooms:block/exit_side", "north": f"backrooms:block/{front}",
        "south": "backrooms:block/exit_side", "west": "backrooms:block/exit_side", "east": "backrooms:block/exit_side"}})
    for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for real in ("true", "false"):
            for op in ("true", "false"):
                m = "backrooms:block/exit_open" if op == "true" and part < 2 else f"backrooms:block/exit_part_{part}"
                vs[f"facing={f},part={part},real={real},open={op}"] = dict({"model": m}, **({"y": y} if y else {}))
w(R + "blockstates/exit_door.json", {"variants": vs})
w(R + "items/exit_door.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/exit_part_0"}})
lang = json.load(open(R + "lang/en_us.json"))
lang["block.backrooms.exit_door"] = "Door"
lang["advancements.backrooms.you_got_out.title"] = "You got out."
lang["advancements.backrooms.you_got_out.description"] = "Find the way out."
open(R + "lang/en_us.json", "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
for p in ("data/minecraft/tags/block/wither_immune.json", "data/minecraft/tags/block/dragon_immune.json"):
    path = "src/main/resources/" + p
    d = json.load(open(path))
    if "backrooms:exit_door" not in d["values"]:
        d["values"].append("backrooms:exit_door")
    open(path, "w").write(json.dumps(d, indent=1))
import os
os.makedirs("src/main/resources/data/backrooms/advancement", exist_ok=True)
w("src/main/resources/data/backrooms/advancement/you_got_out.json", {
    "parent": "minecraft:story/root",
    "display": {"icon": {"id": "minecraft:iron_door"}, "title": {"translate": "advancements.backrooms.you_got_out.title"},
                "description": {"translate": "advancements.backrooms.you_got_out.description"}, "frame": "goal", "show_toast": True,
                "announce_to_chat": False, "hidden": True},
    "criteria": {"got_out": {"trigger": "minecraft:impossible"}}})
print("ok")
