#!/usr/bin/env python3
"""The facility's security camera (its wall bracket as a block model; the head, which turns, is drawn by its renderer from the
texture made here) and the handheld radio; their recipes, loot table and names.

    python3 tools/make_cameras.py
"""
import json
import sys

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, "tools")
from modelkit import R, ROT, Sheet, box, model, solid, w

D = "src/main/resources/data/"
lang = json.load(open(R + "lang/en_us.json"))
pickaxe_path = D + "minecraft/tags/block/mineable/pickaxe.json"
pickaxe = json.load(open(pickaxe_path))

S = Sheet("security_camera", grid=4, px=16)
c = {}
c["housing"] = S.cell("housing", solid((196, 200, 198), 8, 0.2))
c["dark"] = S.cell("dark", solid((44, 46, 46), 5, 0.15))
c["lens"] = S.cell("lens", solid((70, 120, 160), 10, 0.4))
c["led"] = S.cell("led", solid((230, 40, 30), 4, 0.1))
c["bracket"] = S.cell("bracket", solid((104, 108, 108), 8, 0.25))
S.save()

# the head's texture, for the renderer: the same cells, in a 4 x 4 sheet at textures/entity
Image.open(R + "textures/block/security_camera.png").save(R + "textures/entity/security_camera.png")

# facing north = looking north, out of a wall on its south side
bracket = [box((5, 5, 15), (11, 13, 16), c["bracket"]), box((7, 8, 9), (9, 10, 15), c["bracket"]), box((6.5, 7.5, 8), (9.5, 10.5, 9), c["dark"])]
m = model("security_camera", S, bracket)
w(R + "blockstates/security_camera.json", {"variants": {f"facing={f}": {"model": m} | ({"y": y} if y else {}) for f, y in ROT.items()}})
head = [box((5.5, 4, 1), (10.5, 8, 9), {"north": c["dark"], "south": c["housing"], "east": c["housing"], "west": c["housing"], "up": c["housing"], "down": c["housing"]}),
        box((6.5, 4.8, 0.5), (9.5, 7.2, 1), c["lens"]), box((5, 8, 0.5), (11, 8.5, 9.5), c["housing"])]
item_m = model("security_camera_item", S, bracket + [box(e["from"], e["to"], c["housing"]) for e in []] + head)
w(R + "items/security_camera.json", {"model": {"type": "minecraft:model", "model": item_m}})
w(D + "backrooms/loot_table/blocks/security_camera.json", {"type": "minecraft:block", "pools": [
    {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "backrooms:security_camera"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
if "backrooms:security_camera" not in pickaxe["values"]:
    pickaxe["values"].append("backrooms:security_camera")


def radio(d):
    d.rectangle((3, 5, 12, 15), fill=(52, 54, 50), outline=(24, 24, 22))
    d.rectangle((4, 6, 11, 9), fill=(150, 170, 120))
    for y in (11, 13):
        for x in (5, 7, 9):
            d.point((x, y), fill=(20, 20, 20))
    d.rectangle((10, 11, 11, 14), fill=(180, 60, 40))
    d.line((10, 4, 13, 0), fill=(150, 150, 150))
    d.point((13, 0), fill=(220, 220, 220))


im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
radio(ImageDraw.Draw(im))
im.save(R + "textures/item/radio.png")
w(R + "models/item/radio.json", {"parent": "minecraft:item/handheld", "textures": {"layer0": "backrooms:item/radio"}})
w(R + "items/radio.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/radio"}})

RD = D + "backrooms/recipe/"
M, B = "minecraft:", "backrooms:"
w(RD + "security_camera.json", {"type": "minecraft:crafting_shaped", "category": "redstone", "pattern": ["IOI", "IGI", " R "],
                                "key": {"I": M + "iron_ingot", "O": M + "observer", "G": M + "glass_pane", "R": M + "redstone"},
                                "result": {"id": B + "security_camera", "count": 1}})
w(RD + "radio.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["A  ", "CRC", "CNC"],
                      "key": {"A": M + "lightning_rod", "C": M + "copper_ingot", "R": M + "redstone", "N": M + "note_block"},
                      "result": {"id": B + "radio", "count": 1}})

lang.update({
    "block.backrooms.security_camera": "Security Camera",
    "item.backrooms.security_camera.desc": "Put it on a wall. A research computer within 48 blocks shows what it sees (CAMERAS).",
    "item.backrooms.radio": "Handheld Radio",
    "item.backrooms.radio.desc": "Use it to switch it on. It hisses; something near makes it worse. Sometimes something comes through.",
    "item.backrooms.radio.on": "Radio on",
    "item.backrooms.radio.off": "Radio off",
    "item.backrooms.radio.numbers": "...numbers, through the static",
    "rdd.backrooms.os.app.cameras": "CAMERAS",
    "rdd.backrooms.os.cameras.none": "No cameras linked. Put security cameras on walls within 48 blocks of this computer.",
})
w(R + "lang/en_us.json", lang)
w(pickaxe_path, pickaxe)
print("ok")
