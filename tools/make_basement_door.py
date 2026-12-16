#!/usr/bin/env python3
"""The Basement's one-way iron door: its blockstate is vanilla's iron door (the models and texture are vanilla's), its item and name.

    PYTHONPATH=tools python3 tools/make_basement_door.py   (needs /tmp/vj/assets/minecraft/blockstates/iron_door.json: unzip it from the game jar)
"""
import json
import os

R = "src/main/resources/assets/backrooms/"


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(obj, open(path, "w"), indent=1)


w(R + "blockstates/basement_iron_door.json", json.load(open("/tmp/vj/assets/minecraft/blockstates/iron_door.json")))
w(R + "items/basement_iron_door.json", {"model": {"type": "minecraft:model", "model": "minecraft:item/iron_door"}})
d = json.load(open(R + "lang/en_us.json"))
d["block.backrooms.basement_iron_door"] = "Iron Door"
json.dump(d, open(R + "lang/en_us.json", "w"), indent=1, ensure_ascii=False)
print("ok")
