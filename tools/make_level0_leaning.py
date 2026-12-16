#!/usr/bin/env python3
"""Leaning pillars for Level 0's pillar hall (the Level 0 update): a wallpapered block whose faces are shifted a few pixels, so a stack of them
leans a few degrees. Visual only: the block's collision stays a straight full cube. Papers: 0 classic, 1 leaf. Offsets -4..+4 px on x and z.

    python3 tools/make_level0_leaning.py
"""
import json
import os

R = "src/main/resources/assets/backrooms/"
D = "src/main/resources/data/"
TEX = ["level0_wallpaper", "level0_wallpaper_leaf"]
os.makedirs(R + "models/block", exist_ok=True)
variants = {}
for p, tex in enumerate(TEX):
    for ix in range(9):
        for iz in range(9):
            ox, oz = ix - 4, iz - 4
            name = f"level0_leaning_{p}_{ix}_{iz}"
            faces = {s: {"uv": [0, 0, 16, 16], "texture": "#t"} for s in ("north", "south", "east", "west", "up", "down")}
            m = {"textures": {"t": f"backrooms:block/{tex}", "particle": f"backrooms:block/{tex}"},
                 "elements": [{"from": [ox, 0, oz], "to": [16 + ox, 16, 16 + oz], "faces": faces}]}
            json.dump(m, open(R + f"models/block/{name}.json", "w"), indent=1)
            variants[f"paper={p},dx={ix},dz={iz}"] = {"model": f"backrooms:block/{name}"}
json.dump({"variants": variants}, open(R + "blockstates/level0_leaning_pillar.json", "w"), indent=1)
json.dump({"model": {"type": "minecraft:model", "model": "backrooms:block/level0_leaning_0_4_4"}}, open(R + "items/level0_leaning_pillar.json", "w"), indent=1)
lang = json.load(open(R + "lang/en_us.json"))
lang["block.backrooms.level0_leaning_pillar"] = "Leaning Pillar"
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1)
os.makedirs(D + "backrooms/loot_table/blocks", exist_ok=True)
json.dump({"type": "minecraft:block", "pools": []}, open(D + "backrooms/loot_table/blocks/level0_leaning_pillar.json", "w"), indent=1)
print("made", len(variants), "leaning pillar models")
