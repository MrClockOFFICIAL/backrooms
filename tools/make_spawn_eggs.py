#!/usr/bin/env python3
"""Spawn egg art, items, models and names for every mob that did not have an egg (the older six keep their own art). Each egg is a
16 x 16 egg in two colours with a lit edge and speckles.

    python3 tools/make_spawn_eggs.py
"""
import json, os
import numpy as np
from PIL import Image

R = "src/main/resources/assets/backrooms/"
EGGS = {  # id: (display name, base colour, spot colour)
    "wallflower": ("Wallflower", (150, 150, 146), (60, 62, 66)),
    "robo_man": ("Robo-Man", (150, 160, 170), (230, 130, 40)),
    "animated_king": ("Animated King", (225, 185, 60), (110, 50, 150)),
    "deathmoth": ("Male Deathmoth", (120, 90, 60), (235, 220, 185)),
    "clock_man": ("Clock Guy", (190, 150, 70), (30, 30, 34)),
    "momoling": ("Momoling", (190, 120, 120), (130, 25, 30)),
    "slime_blob": ("Pulsing Blob", (110, 190, 80), (40, 100, 45)),
    "slime_walker": ("Fisher Mill Lifeform", (130, 140, 70), (25, 28, 22)),
    "lodger": ("Lodger", (205, 200, 190), (50, 46, 44)),
    "oosna": ("Oosna", (40, 38, 52), (150, 90, 210)),
    "still_life": ("Still Life", (206, 170, 142), (58, 60, 72)),
    "partygoer": ("Partygoer", (232, 196, 70), (150, 36, 40)),
    "partypooper": ("Partypooper", (58, 62, 56), (150, 190, 200)),
}
rng = np.random.default_rng(4040)
lang = json.load(open(R + "lang/en_us.json"))
yy, xx = np.mgrid[0:16, 0:16]
for k, (name, base, spot) in EGGS.items():
    # an egg: wider toward the bottom
    cy, cx = 8.2, 7.5
    ry = 7.2
    rx = 4.8 + 1.6 * (yy - 1) / 14.0
    inside = ((yy - cy) / ry) ** 2 + ((xx - cx) / rx) ** 2 <= 1
    edge = inside & (((yy - cy) / (ry - 1.1)) ** 2 + ((xx - cx) / (rx - 1.1)) ** 2 > 1)
    img = np.zeros((16, 16, 4), np.uint8)
    light = 1.12 - 0.35 * ((xx - 3) + (yy - 2)) / 20.0
    col = np.array(base, float)[None, None, :] * light[..., None]
    sp = (rng.random((16, 16)) < 0.2) | (((xx * 3 + yy * 5) % 11) == 0)
    col[sp & (yy > 3)] = np.array(spot, float)
    col[edge] *= 0.55
    img[..., :3] = np.clip(col, 0, 255).astype(np.uint8)
    img[..., 3] = np.where(inside, 255, 0)
    os.makedirs(R + "textures/item", exist_ok=True)
    Image.fromarray(img, "RGBA").save(R + f"textures/item/{k}_spawn_egg.png")
    json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"backrooms:item/{k}_spawn_egg"}}, open(R + f"models/item/{k}_spawn_egg.json", "w"), indent=1)
    json.dump({"model": {"type": "minecraft:model", "model": f"backrooms:item/{k}_spawn_egg"}}, open(R + f"items/{k}_spawn_egg.json", "w"), indent=1)
    lang[f"item.backrooms.{k}_spawn_egg"] = f"{name} Spawn Egg"
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1, ensure_ascii=False)
