#!/usr/bin/env python3
"""What Momo leaves for people: block models (the bottle, the crackers, the battery and the chlorine tub are the mod's own item models, made small and stood on the floor,
so that a gift looks exactly like the thing it gives), a note, a printed photo, a tooth, a lock of hair and five wall drawings; their items, blockstates and names."""
import copy, json, math, os, random, shutil
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
A = os.path.join(ROOT, "src/main/resources/assets/backrooms")
R = random.Random(6996)


def save(rel, d):
    p = os.path.join(A, rel)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    json.dump(d, open(p, "w"), indent=1)


# ---------------------------------------------------------------- the texture: 128x128, sixteen materials of 32x32
MATS = ["paper", "paper_back", "pebble", "photo", "photo_back", "tooth", "root", "hair", "hair_dark", "thread", "cracker"]
CELL = 32


def noise(im, box, base, spread):
    for y in range(box[1], box[3]):
        for x in range(box[0], box[2]):
            d = R.randint(-spread, spread)
            im.putpixel((x, y), tuple(max(0, min(255, c + d)) for c in base) + (255,))


def cell(n):
    i = MATS.index(n)
    return i % 4 * CELL, i // 4 * CELL


def atlas():
    im = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    base = {"paper": ((232, 226, 206), 5), "paper_back": ((222, 214, 192), 5), "pebble": ((118, 114, 108), 14), "photo": ((236, 234, 228), 2), "photo_back": ((206, 202, 192), 4),
            "tooth": ((232, 222, 194), 6), "root": ((206, 182, 138), 9), "hair": ((26, 22, 24), 7), "hair_dark": ((13, 11, 13), 4), "thread": ((132, 34, 34), 8), "cracker": ((214, 170, 106), 10)}
    for n, (c, s) in base.items():
        x, y = cell(n)
        noise(im, (x, y, x + CELL, y + CELL), c, s)
    d = ImageDraw.Draw(im)
    x, y = cell("paper")
    for i in range(4, 31, 4):
        d.line((x, y + i, x + 31, y + i), fill=(168, 188, 206, 255))
    d.line((x + 4, y, x + 4, y + 31), fill=(206, 128, 122, 255))
    for i in range(3, 27, 4):                                             # her writing
        px = x + 6
        while px < x + 29 - R.randint(0, 8):
            w = R.randint(2, 5)
            for q in range(w):
                im.putpixel((min(px + q, x + 30), y + i - R.randint(0, 1)), (34, 32, 44, 255))
            px += w + 2
    x, y = cell("photo")                                                  # what is on the photo, small
    pic = photo().resize((26, 20), Image.LANCZOS)
    im.paste(pic, (x + 3, y + 3))
    for n in ("hair", "hair_dark"):
        x, y = cell(n)
        for i in range(0, 32, 2):
            c = R.randint(14, 46)
            d.line((x + i, y, x + i + R.randint(-1, 1), y + 31), fill=(c, c - 3, c, 255))
    im.save(os.path.join(A, "textures/block/momo_gifts.png"))


def photo():
    """The picture itself: a frame from the game (an empty sleeping bag, from above: references/momo_phone/sleeping_bag_original.png), taken with a cheap flash."""
    src = os.path.join(ROOT, "references/momo_phone/sleeping_bag_original.png")
    if not os.path.exists(src):
        return Image.new("RGB", (256, 192), (40, 36, 30))
    im = Image.open(src).convert("RGB")
    w, h = im.size
    cw = min(w, h * 4 // 3)
    im = im.crop(((w - cw) // 2, 0, (w + cw) // 2, cw * 3 // 4)).resize((256, 192), Image.LANCZOS)
    im = im.filter(ImageFilter.GaussianBlur(0.8))
    px = im.load()
    r = random.Random(3)
    for y in range(192):
        for x in range(256):
            q = math.hypot((x - 128) / 150, (y - 100) / 120)
            k = max(0.12, 1.25 - q * 1.05)
            n = r.randint(-9, 9)
            c = px[x, y]
            px[x, y] = tuple(max(0, min(255, int(v * k * t + n))) for v, t in zip(c, (1.06, 0.99, 0.82)))
    return im


# ---------------------------------------------------------------- models
def box(f, t, mats, rot=None):
    """mats: one material, or {face: material}. Four texels a pixel, so a face shows as much of its material as it is big."""
    e = {"from": f, "to": t, "faces": {}}
    dx, dy, dz = (t[i] - f[i] for i in range(3))
    for face, (w, h) in {"north": (dx, dy), "south": (dx, dy), "east": (dz, dy), "west": (dz, dy), "up": (dx, dz), "down": (dx, dz)}.items():
        m = mats if isinstance(mats, str) else mats.get(face, mats["*"])
        if m is None:
            continue
        x, y = cell(m)
        whole = m in ("photo", "paper") and face in ("up", "north")
        u, v = (CELL, CELL) if whole else (min(CELL, max(1, w * 4)), min(CELL, max(1, h * 4)))
        if m == "photo" and whole:
            v = 26
        e["faces"][face] = {"uv": [round(x / 8, 4), round(y / 8, 4), round((x + u) / 8, 4), round((y + v) / 8, 4)], "texture": "#g"}
    if rot:
        e["rotation"] = {"origin": rot[0], "axis": rot[1], "angle": rot[2]}
    return e


def model(name, els, tex="backrooms:block/momo_gifts"):
    save(f"models/block/{name}.json", {"textures": {"g": tex, "particle": tex}, "elements": els})
    return els


def borrowed(item, k, at, turn=None):
    """An item's own model, scaled by k and set down with its lowest point at height at[1] and its middle at at[0], at[2]. turn: extra elements' rotation about y."""
    m = json.load(open(os.path.join(A, f"models/item/{item}.json")))
    els = copy.deepcopy(m["elements"])
    lo = [min(e["from"][i] for e in els) for i in range(3)]
    hi = [max(e["to"][i] for e in els) for i in range(3)]
    mid = [(lo[0] + hi[0]) / 2, lo[1], (lo[2] + hi[2]) / 2]
    f = lambda p: [round((p[i] - mid[i]) * k + at[i], 4) for i in range(3)]
    for e in els:
        e["from"], e["to"] = f(e["from"]), f(e["to"])
        if "rotation" in e:
            e["rotation"]["origin"] = f(e["rotation"]["origin"])
    tex = {}
    for key, path in m["textures"].items():                               # items and blocks are drawn from different sheets: a block model needs its own copy of an item's texture
        folder, n = path.split(":")[1].rsplit("/", 1)
        if folder == "item":
            for end in (".png", ".png.mcmeta"):
                s = os.path.join(A, f"textures/item/{n}{end}")
                if os.path.exists(s):
                    shutil.copyfile(s, os.path.join(A, f"textures/block/momo_gift_{n}{end}"))
            path = f"backrooms:block/momo_gift_{n}"
        tex[key] = path
    return els, tex, (hi[1] - lo[1]) * k, max(hi[0] - lo[0], hi[2] - lo[2]) * k


def flat(els, tex, name):
    save(f"models/block/{name}.json", {"textures": tex, "elements": els})


def states(name, models):
    """models: one per pose, each (model, x rotation)."""
    v = {}
    for pose in range(5):                                                        # (every kind has the five poses the drawings need; the others repeat theirs)
        m, x = models[pose % len(models)]
        for i, f in enumerate(("north", "east", "south", "west")):
            e = {"model": f"backrooms:block/{m}"}
            if x:
                e["x"] = x
            if i:
                e["y"] = i * 90
            v[f"facing={f},pose={pose}"] = e
    save(f"blockstates/{name}.json", {"variants": v})


def item(name, els, grow):
    """The same thing, big enough to hold."""
    els = copy.deepcopy(els)
    lo = [min(e["from"][i] for e in els) for i in range(3)]
    hi = [max(e["to"][i] for e in els) for i in range(3)]
    f = lambda p: [round((p[i] - (lo[i] + hi[i]) / 2) * grow + 8, 4) for i in range(3)]
    for e in els:
        e["from"], e["to"] = f(e["from"]), f(e["to"])
        if "rotation" in e:
            e["rotation"]["origin"] = f(e["rotation"]["origin"])
    third = {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.45] * 3}
    first = {"rotation": [35, 45, 0], "translation": [0, 3, 0], "scale": [0.5] * 3}
    save(f"models/item/{name}.json", {"textures": {"g": "backrooms:block/momo_gifts", "particle": "backrooms:block/momo_gifts"}, "elements": els, "gui_light": "front",
                                      "display": {"gui": {"rotation": [40, 25, 0], "scale": [0.95] * 3}, "ground": {"translation": [0, 2, 0], "scale": [0.4] * 3},
                                                  "fixed": {"rotation": [-90, 0, 0], "scale": [0.9] * 3}, "thirdperson_righthand": third, "thirdperson_lefthand": third,
                                                  "firstperson_righthand": first, "firstperson_lefthand": first}})
    save(f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})


def drawings():
    """Five crude scratched drawings, dark marks on nothing: a stick figure (you), her, a heart, an eye, a door."""
    def scratch(d, pts, w=3):
        for _ in range(3):
            j = [(x + R.uniform(-1.6, 1.6), y + R.uniform(-1.6, 1.6)) for x, y in pts]
            d.line(j, fill=(24, 18, 16, R.randint(150, 235)), width=max(1, w - R.randint(0, 2)))

    def ring(cx, cy, rx, ry, a=0, b=360, n=22):
        return [(cx + rx * math.cos(math.radians(a + (b - a) * i / n)), cy + ry * math.sin(math.radians(a + (b - a) * i / n))) for i in range(n + 1)]

    pics = []
    for i in range(5):
        im = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
        d = ImageDraw.Draw(im)
        if i == 0:
            scratch(d, ring(64, 34, 13, 14)); scratch(d, [(64, 48), (63, 84)]); scratch(d, [(40, 58), (64, 62), (88, 56)]); scratch(d, [(48, 112), (63, 84), (80, 112)])
        elif i == 1:                                                     # very long hair, no mouth, arms too long
            scratch(d, ring(64, 30, 12, 13))
            for x in range(44, 85, 4):
                scratch(d, [(64 + (x - 64) * 0.5, 18), (x, 40), (x + R.randint(-3, 3), R.randint(78, 104))], 2)
            scratch(d, [(64, 44), (64, 90)]); scratch(d, [(64, 56), (34, 80), (30, 112)]); scratch(d, [(64, 56), (94, 80), (98, 112)]); scratch(d, [(54, 120), (64, 90), (74, 120)])
            d.ellipse((57, 26, 61, 30), fill=(24, 18, 16, 240)); d.ellipse((67, 26, 71, 30), fill=(24, 18, 16, 240))
        elif i == 2:
            pts = []
            for a in range(0, 361, 12):
                t = math.radians(a)
                pts.append((64 + 2.4 * 16 * math.sin(t) ** 3, 60 - 2.4 * (13 * math.cos(t) - 5 * math.cos(2 * t) - 2 * math.cos(3 * t) - math.cos(4 * t))))
            scratch(d, pts, 4)
        elif i == 3:
            scratch(d, ring(64, 72, 46, 34, 200, 340)); scratch(d, ring(64, 56, 46, 34, 20, 160)); scratch(d, ring(64, 64, 13, 13), 4)
            for _ in range(12):
                scratch(d, [(58 + R.randint(0, 6), 60 + R.randint(0, 8)), (66 + R.randint(0, 6), 60 + R.randint(0, 8))], 3)
        else:
            scratch(d, [(38, 118), (38, 16), (90, 16), (90, 118)], 4); scratch(d, ring(80, 70, 3, 3)); scratch(d, [(20, 119), (108, 118)])
            for _ in range(30):
                x = R.randint(42, 74); scratch(d, [(x, R.randint(22, 60)), (x + R.randint(-3, 3), R.randint(70, 114))], 2)      # filled in: it's dark behind it
        pics.append(im)
    for i, im in enumerate(pics):
        im.save(os.path.join(A, f"textures/block/momo_drawing_{i}.png"))
        face = {"uv": [0, 0, 16, 16], "texture": "#g"}
        save(f"models/block/momo_gift_drawing_{i}.json", {"ambientocclusion": False, "textures": {"g": f"backrooms:block/momo_drawing_{i}", "particle": f"backrooms:block/momo_drawing_{i}"},
             "elements": [{"from": [1, 1, 15.94], "to": [15, 15, 15.95], "shade_direction_override": "up", "faces": {"north": face}}]})
    states("momo_gift_drawing", [(f"momo_gift_drawing_{i}", 0) for i in range(5)])


def main():
    atlas()
    os.makedirs(os.path.join(A, "textures/gui"), exist_ok=True)
    photo().save(os.path.join(A, "textures/gui/sleeping_photo.png"))

    # the bottle, standing or on its side
    els, tex, h, w = borrowed("almond_water_0", 0.5, (8, 0, 8))
    flat(els, tex, "momo_gift_water")
    side, tex, h, w = borrowed("almond_water_0", 0.5, (8, 8 - h / 2, 16 - w / 2))
    flat(side, tex, "momo_gift_water_side")
    states("momo_gift_water", [("momo_gift_water", 0), ("momo_gift_water_side", 90)])
    # the packet of crackers, a few spilled out of it
    crumbs = [box([4.2, 0, 4.4], [6.4, 0.35, 6.6], "cracker", ([5.3, 0, 5.5], "y", 22.5)), box([9.4, 0, 3.4], [11.6, 0.35, 5.6], "cracker", ([10.5, 0, 4.5], "y", -22.5)),
              box([6.7, 0.1, 3.9], [8.9, 0.45, 6.1], "cracker", ([7.8, 0.1, 5], "x", 22.5)), box([11.4, 0, 6.6], [12.4, 0.35, 7.8], "cracker", ([12, 0, 7], "y", 45))]
    pack, tex, h, w = borrowed("crackers_0", 0.5, (8, 0, 9.5))
    flat(pack + crumbs, {**tex, "g": "backrooms:block/momo_gifts"}, "momo_gift_crackers")
    lying, tex, h, w = borrowed("crackers_0", 0.5, (8, 8 - h / 2, 16 - w / 2))
    flat(lying, tex, "momo_gift_crackers_side")
    states("momo_gift_crackers", [("momo_gift_crackers", 0), ("momo_gift_crackers_side", 90)])
    # a battery on its side, or two standing
    b, tex, h, w = borrowed("battery", 0.42, (8, 8 - 2.1, 16 - 0.84))
    flat(b, tex, "momo_gift_battery")
    one, tex, h, w = borrowed("battery", 0.42, (6.8, 0, 8.3))
    two, _, _, _ = borrowed("battery", 0.42, (9.3, 0, 7.4))
    flat(one + two, tex, "momo_gift_battery_two")
    states("momo_gift_battery", [("momo_gift_battery", 90), ("momo_gift_battery_two", 0)])
    # the tub of tablets, its lid off beside it
    tub, tex, h, w = borrowed("chlorine_tablets", 0.55, (8, 0, 8.5))
    tabs = [box([11.6, 0, 5], [12.8, 0.5, 6.2], "paper_back"), box([4.4, 0, 10.6], [5.6, 0.5, 11.8], "paper_back", ([5, 0, 11], "y", 22.5))]
    flat(tub + tabs, {**tex, "g": "backrooms:block/momo_gifts"}, "momo_gift_chlorine")
    states("momo_gift_chlorine", [("momo_gift_chlorine", 0), ("momo_gift_chlorine", 0)])
    # the note: a sheet lying flat, or folded with a pebble on it
    sheet = model("momo_gift_note", [box([5, 0, 4], [11, 0.12, 12], {"*": "paper_back", "up": "paper"})])
    folded = model("momo_gift_note_folded", [box([5, 0, 5.5], [11, 0.12, 10], {"*": "paper_back", "up": "paper"}),
                                             box([5, 0.12, 5.5], [11, 0.24, 10], "paper_back", ([8, 0.12, 5.5], "x", 22.5)),
                                             box([7, 0.1, 8], [9.2, 1.3, 9.8], "pebble", ([8, 0.5, 9], "y", 22.5)), box([7.4, 1.3, 8.4], [8.8, 1.7, 9.4], "pebble", ([8, 0.5, 9], "y", 22.5))])
    states("momo_gift_note", [("momo_gift_note", 0), ("momo_gift_note_folded", 0)])
    item("momo_note", sheet, 1.7)
    # the photo, face up
    ph = model("momo_gift_photo", [box([5.2, 0, 5.8], [10.8, 0.1, 10.2], {"*": "photo_back", "up": "photo"})])
    states("momo_gift_photo", [("momo_gift_photo", 0), ("momo_gift_photo", 0)])
    item("sleeping_photo", ph, 2.4)
    # one small tooth, lying on its side: a crown with its cusps, and two roots
    t = [box([7.4, 0, 7.4], [8.6, 0.9, 8.4], "tooth"), box([7.4, 0.1, 7.15], [7.85, 0.8, 7.4], "tooth"), box([8.15, 0.1, 7.15], [8.6, 0.8, 7.4], "tooth"),
         box([7.45, 0.2, 8.4], [7.85, 0.7, 9.3], "root", ([7.65, 0.4, 8.4], "y", -10)), box([8.15, 0.2, 8.4], [8.55, 0.7, 9.2], "root", ([8.35, 0.4, 8.4], "y", 10))]
    model("momo_gift_tooth", t)
    states("momo_gift_tooth", [("momo_gift_tooth", 0), ("momo_gift_tooth", 0)])
    item("human_tooth", t, 5)
    # a coil of long black hair, tied with thread, two loose ends
    hair = []
    for r, y, m in ((2.3, 0, "hair"), (2.0, 0.35, "hair_dark"), (1.7, 0.15, "hair")):
        for i in range(16):
            a = i * 22.5
            cx, cz = 8 + r * math.cos(math.radians(a)), 8 + r * 0.8 * math.sin(math.radians(a))
            hair.append(box([round(cx - 0.22, 3), y, round(cz - 0.55, 3)], [round(cx + 0.22, 3), y + 0.4, round(cz + 0.55, 3)], m, ([round(cx, 3), y, round(cz, 3)], "y", -((a + 45) % 90 - 45) if (a // 90) % 2 == 0 else -((a + 45) % 90 - 45))))
    hair += [box([9.9, 0, 7.6], [10.7, 0.95, 8.4], "thread"), box([10.2, 0, 8.4], [10.4, 0.12, 10.6], "thread", ([10.3, 0, 8.4], "y", 22.5)),
             box([7.8, 0, 9.4], [8.05, 0.15, 13], "hair", ([8, 0, 9.4], "y", 22.5)), box([8.4, 0, 9.4], [8.6, 0.15, 12.4], "hair_dark", ([8.5, 0, 9.4], "y", 10))]
    model("momo_gift_hair", hair)
    states("momo_gift_hair", [("momo_gift_hair", 0), ("momo_gift_hair", 0)])
    item("lock_of_hair", hair, 1.7)
    drawings()

    p = os.path.join(A, "lang/en_us.json")
    lang = json.load(open(p))
    lang.update({"item.backrooms.momo_note": "Handwritten Note", "item.backrooms.sleeping_photo": "Photo", "item.backrooms.human_tooth": "Tooth", "item.backrooms.lock_of_hair": "Lock of Black Hair",
                 "block.backrooms.momo_gift_water": "Almond Water", "block.backrooms.momo_gift_crackers": "Crackers", "block.backrooms.momo_gift_battery": "Battery",
                 "block.backrooms.momo_gift_chlorine": "Chlorine Tablets", "block.backrooms.momo_gift_note": "Handwritten Note", "block.backrooms.momo_gift_photo": "Photo",
                 "block.backrooms.momo_gift_tooth": "Tooth", "block.backrooms.momo_gift_hair": "Lock of Black Hair", "block.backrooms.momo_gift_drawing": "Scratched Drawing"})
    json.dump(lang, open(p, "w"), indent=1, ensure_ascii=False)
    print("gifts done")


if __name__ == "__main__":
    main()
