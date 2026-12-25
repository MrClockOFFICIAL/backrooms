"""The Backrooms creative tab's menu items: a labelled plate for each set (tab_header, one picture per set) and a blank slot (tab_gap)."""
import json
import os
from PIL import Image, ImageDraw, ImageFont

R = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "backrooms") + os.sep

GROUPS = [  # id, colour, initials
    ("level0", (214, 190, 90), "0"), ("offices", (150, 176, 196), "Of"), ("liminal_home", (226, 196, 140), "LH"), ("parking_lot", (120, 124, 130), "P"), ("fisher_mill", (170, 92, 66), "FM"), ("potholes", (70, 74, 96), "Po"),
    ("level_fun", (238, 130, 60), "=)"),
    ("motion", (196, 150, 190), "M"), ("dreamworld", (130, 190, 120), "D"), ("collective", (90, 96, 100), "C"), ("lattice", (210, 210, 214), "L"),
    ("rdd", (60, 160, 120), "R"), ("cassettes", (170, 60, 60), "T"), ("camps", (130, 110, 70), "Ca"), ("survival", (90, 150, 210), "S"), ("other", (150, 150, 150), "?"),
]


def w(path, data):
    os.makedirs(os.path.dirname(R + path), exist_ok=True)
    with open(R + path, "w") as f:
        json.dump(data, f, indent=1)


def plate(col, text):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    dark = tuple(int(c * 0.55) for c in col)
    light = tuple(min(255, int(c * 1.25)) for c in col)
    d.rectangle((1, 3, 14, 12), fill=dark + (255,))
    d.rectangle((2, 4, 13, 11), fill=col + (255,))
    d.line((2, 4, 13, 4), fill=light + (255,))
    d.line((1, 2, 14, 2), fill=dark + (255,))
    d.line((3, 13, 12, 13), fill=dark + (255,))
    try:
        f = ImageFont.load_default(size=8)
    except TypeError:
        f = ImageFont.load_default()
    bb = d.textbbox((0, 0), text, font=f)
    d.text((8 - (bb[0] + bb[2]) / 2, 7.5 - (bb[1] + bb[3]) / 2), text, fill=(20, 20, 24, 255), font=f)
    return im


lang_path = R + "lang/en_us.json"
lang = json.load(open(lang_path))
os.makedirs(R + "textures/item", exist_ok=True)
for gid, col, txt in GROUPS:
    plate(col, txt).save(R + f"textures/item/header_{gid}.png")
    w(f"models/item/header_{gid}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"backrooms:item/header_{gid}"}})
    w(f"items/header_{gid}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/header_{gid}"}})
Image.new("RGBA", (16, 16), (0, 0, 0, 0)).save(R + "textures/item/tab_gap.png")
w("models/item/tab_gap.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "backrooms:item/tab_gap"}})
w("items/tab_gap.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/tab_gap"}})
w("models/item/tab_header.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "backrooms:item/header_other"}})
w("items/tab_header.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/tab_header"}})
lang["item.backrooms.tab_header"] = "Set Header"
lang["item.backrooms.tab_gap"] = " "
json.dump(lang, open(lang_path, "w"), indent=1, ensure_ascii=False)
print("tab items written")
