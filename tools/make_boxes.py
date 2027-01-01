#!/usr/bin/env python3
"""The boxes on the walls by the doors: the panel, the keypad, the card reader; and the linking tool. Their backs are at z 0, their fronts to the south.
Groups: still; "button", "k0".."k9", "kc", "ke" (go in when they're pressed); "lamp_g", "lamp_r", "lamp_a" (the light, one colour each: only the one that's lit is drawn), "lamp_o" (it out).

    python3 tools/make_boxes.py [--look OUT.png]
"""
import os, sys
import numpy as np
from PIL import Image
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from gatebake import Kit, metal, glow, flat, draw, hazard
from make_doors import MATS, RUST
from make_facility import A, put, lang, STEEL, STEEL_D, STEEL_L


GLYPH = {"0": "XXX X.X X.X X.X XXX", "1": ".X. XX. .X. .X. XXX", "2": "XXX ..X XXX X.. XXX", "3": "XXX ..X .XX ..X XXX", "4": "X.X X.X XXX ..X ..X", "5": "XXX X.. XXX ..X XXX", "6": "XXX X.. XXX X.X XXX", "7": "XXX ..X .X. .X. .X.",
         "8": "XXX X.X XXX X.X XXX", "9": "XXX X.X XXX ..X XXX", "c": "XXX X.. X.. X.. XXX", "e": "..X ..X X.X XXX X.."}


def keycap(ch, base=(188, 186, 178), ink=(34, 34, 36)):
    g = GLYPH[ch].split()
    def f(u, v, w, h, s):
        q = np.broadcast_to(np.array(base, float), u.shape + (3,)).copy(); n = max(1, int(h // 7)); x, y = ((u - (w - 3 * n) / 2) // n).astype(int), ((v - (h - 5 * n) / 2) // n).astype(int)
        on = (x >= 0) & (x < 3) & (y >= 0) & (y < 5); m = np.array([[c == "X" for c in r] for r in g]); k = np.zeros(u.shape, bool); k[on] = m[y[on], x[on]]; q[k] = ink; return q
    f.wear = 0; return f


M = dict(MATS); M.update({"key_" + c: keycap(c, *(((176, 62, 50), (236, 226, 214)) if c == "c" else ((70, 128, 82), (226, 236, 222)) if c == "e" else ())) for c in GLYPH})
M.update(plate=metal((132, 134, 134), RUST, .06, wear=.3, brushed=.25), key=metal((168, 166, 158), wear=.2), knob=metal((150, 40, 34), wear=.3), green=glow((92, 232, 110)), redl=glow((255, 62, 44)), amb=glow((255, 176, 50)), off=flat((40, 42, 40), 4), lcd=flat((22, 26, 20), 3),
         slot=flat((8, 8, 9), 2), blue=metal((58, 84, 112), wear=.3), grip=flat((44, 44, 46), 9), label=flat((206, 200, 184), 5))


def lamps(k, x, y, z, s=1.):
    k.group("still"); k.box(x - s - .35, y - s - .35, z, x + s + .35, y + s + .35, z + .35, "dark")
    for g, m in (("lamp_o", "off"), ("lamp_g", "green"), ("lamp_r", "redl"), ("lamp_a", "amb")): k.group(g); k.box(x - s, y - s, z, x + s, y + s, z + .75, m)
    k.group("still")


def shell(k, w, h, d):
    x0, x1, y0, y1 = 8 - w / 2, 8 + w / 2, 8 - h / 2, 8 + h / 2
    k.box(x0, y0, 0, x1, y1, d, "plate")
    for x in (x0 + 1, x1 - 1):
        for y in (y0 + 1, y1 - 1): k.bolt("south", x, y, d, .75, .2)
    k.cyl("y", 8, 1, .7, y1, min(16, y1 + 4), "light"); k.box(7, y1 + 1, 0, 9, y1 + 1.8, 2, "steel")                      # where the cable goes up
    return x0, x1, y0, y1


def panel():
    k = Kit("box_panel", M, 8); shell(k, 6, 9, 2.2)
    k.box(6.1, 5, 2.2, 9.9, 8.8, 2.55, "haz"); k.cyl("z", 8, 6.9, 1.6, 2.5, 2.75, "dark")
    k.group("button"); k.cyl("z", 8, 6.9, 1.3, 2.7, 3.5, "knob"); lamps(k, 8, 10.6, 2.2, .8)
    k.box(6.3, 4.1, 2.2, 9.7, 4.6, 2.28, "label"); return k


def keypad():
    k = Kit("box_keypad", M, 8); shell(k, 8, 12, 2.2)
    k.box(5, 10.5, 2.2, 9.5, 12.7, 2.5, "dark"); k.box(5.3, 10.8, 2.5, 9.2, 12.4, 2.56, "lcd"); lamps(k, 10.6, 11.6, 2.2, .55)
    k.box(4.9, 2.8, 2.2, 11.1, 10.1, 2.35, "dark")
    for i, c in enumerate("123456789c0e"):
        x, y = 6 + i % 3 * 2, 9.2 - i // 3 * 1.8; k.group("k" + c); k.box(x - .85, y - .75, 2.35, x + .85, y + .75, 2.95, {**{f: "key" for f in ("north", "east", "west", "up", "down")}, "south": "key_" + c})
    return k.group("still")


def reader():
    k = Kit("box_reader", M, 8); shell(k, 6, 9, 2.2); k.box(5.8, 4.6, 2.2, 7.2, 11.4, 3, "plate"); k.box(8.4, 4.6, 2.2, 10.2, 11.4, 3, "plate"); k.box(7.2, 4.6, 2.2, 8.4, 11.4, 2.3, "slot"); lamps(k, 9.3, 10.4, 3, .5)
    k.box(8.8, 6, 3, 9.8, 8.6, 3.06, "blue"); return k


def status():
    k = Kit("box_status", M, 8); k.box(3, 6, 0, 13, 10, 1.6, "plate")
    for x in (3.7, 12.3): k.bolt("south", x, 8, 1.6, .75, .2)
    k.box(4.6, 6.6, 1.6, 11.4, 9.4, 2, "dark")
    for g, m in (("lamp_o", "off"), ("lamp_g", "green"), ("lamp_r", "redl"), ("lamp_a", "amb")): k.group(g); k.box(5, 6.9, 2, 11, 9.1, 2.8, m)
    k.group("still"); k.box(4.6, 9.4, 1.6, 11.4, 9.8, 3.4, "steel")                                          # a little hood
    return k


def lockdown():
    k = Kit("box_lockdown", M, 8); shell(k, 10, 10, 2.2); k.box(4.2, 4.2, 2.2, 11.8, 11.8, 2.4, "haz"); k.cyl("z", 8, 8, 3, 2.4, 2.8, "dark")
    k.group("button"); k.cyl("z", 8, 8, 2.4, 2.8, 4.2, "redl")
    k.group("cover")                                                                                          # a clear lid is a frame with bars across: you see the button through it
    k.box(4, 12.2, 2.2, 12, 13, 5.4, "steel"); k.box(4, 3.6, 2.2, 12, 4.3, 5.4, "steel")
    for x in (4, 11.4): k.box(x, 4.3, 2.2, x + .6, 12.2, 5.4, "steel")
    for x in (5.9, 7.8, 9.7): k.box(x, 4.3, 5, x + .4, 12.2, 5.3, "steel")
    k.box(4.6, 8, 5, 11.4, 8.4, 5.3, "steel"); k.box(7, 3.1, 4.4, 9, 3.6, 5.6, "knob"); return k.group("still")


def programmer():
    k = Kit("card_programmer", M, 8); k.box(1, 0, 1, 15, 4, 15, "plate"); k.box(2, 4, 1.6, 14, 9, 7, "plate"); k.box(3, 4.8, 7, 10.6, 8.4, 7.2, "dark"); k.box(3.3, 5.1, 7.2, 10.3, 8.1, 7.25, "lcd")
    k.box(11.4, 7.2, 7, 12.8, 8.2, 7.3, "amb"); k.box(11.4, 5.4, 7, 12.8, 6.4, 7.3, "green")
    k.box(3, 4, 9, 9.4, 4.5, 13.6, "dark")
    for i in range(3):
        for j in range(3): k.box(3.4 + j * 2, 4.5, 9.4 + i * 1.4, 4.9 + j * 2, 4.9, 10.4 + i * 1.4, "key")
    k.box(10.4, 4, 8.6, 14, 5, 14.4, "steel"); k.box(11, 5, 9.4, 13.4, 5.05, 14.4, "slot"); k.box(11.3, 5, 11.6, 13.1, 5.15, 14.9, "blue")
    for x in (2, 14):
        for z in (2, 14): k.bolt("up", x, z, 4, .8, .2)
    return k


def cards():
    """Keycards, 32 x 32: a rounded card with the emblem, a stripe in its level's colour and the number."""
    from make_facility import emblem
    from PIL import ImageDraw
    col = [None, (232, 228, 218), (78, 134, 198), (224, 178, 58), (217, 114, 46), (194, 58, 52)]
    for n in range(6):
        im = Image.new("RGBA", (32, 32)); d = ImageDraw.Draw(im); d.rounded_rectangle((3, 6, 28, 25), 2, (36, 38, 40)); d.rounded_rectangle((3, 6, 28, 24), 2, (206, 204, 196) if n else (176, 176, 170))
        d.line((4, 7, 27, 7), (232, 230, 222)); d.line((4, 23, 27, 23), (160, 158, 150)); d.rectangle((13, 7, 18, 8), (60, 62, 64))
        if n:
            d.rectangle((4, 17, 27, 21), col[n]); d.line((4, 17, 27, 17), tuple(min(255, c + 26) for c in col[n])); g = GLYPH[str(n)].split()
            for y in range(5):
                for x in range(3):
                    if g[y][x] == "X": d.rectangle((20 + x * 2, 9 + int(y * 1.5), 21 + x * 2, 9 + int(y * 1.5) + 1), (40, 42, 44))
            for x in range(6, 17, 2): d.line((x, 14, x, 15), (96, 98, 98))
        else: d.rectangle((4, 18, 27, 20), (58, 60, 62))
        e = emblem(8, (70, 76, 82)) if n else None
        if e is not None:
            e = e if isinstance(e, Image.Image) else Image.fromarray(e); e = e.convert("RGBA"); im.paste(e, (5, 9), e)
        name = f"keycard_{n}" if n else "keycard_blank"; im.save(A + f"textures/item/{name}.png", optimize=True)
        put(A + f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"backrooms:item/{name}"}}); put(A + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})


def tool():
    k = Kit("linking_tool", M, 8); k.box(6.6, 1, 7, 9.4, 9, 9, "grip"); k.box(5.6, 9, 6.6, 10.4, 14, 9.4, "blue"); k.box(6.2, 10.6, 9.4, 9.8, 13.4, 9.5, "lcd"); k.box(6.8, 12, 9.5, 8.2, 12.3, 9.52, "green"); k.box(6.8, 11.2, 9.5, 9.2, 11.5, 9.52, "amb")
    for x in (6.6, 9.4): k.cyl("y", x, 8, .35, 14, 16, "light")
    k.box(7.3, 5, 9, 8.7, 6.4, 9.3, "knob"); return k


ALL = {"panel": (panel, "door_panel_box"), "keypad": (keypad, "door_keypad"), "reader": (reader, "door_reader"), "status": (status, "airlock_light"), "lockdown": (lockdown, "lockdown_control"), "tool": (tool, "linking_tool")}
FLAT = {"gui": {"rotation": [18, -28, 0], "scale": [1.35] * 3, "translation": [0, 0, 0]}, "ground": {"translation": [0, 3, 0], "scale": [.6] * 3}, "fixed": {"rotation": [0, 0, 0], "scale": [1.3] * 3},
        "firstperson_righthand": {"rotation": [0, -15, 0], "translation": [0, 3, 0], "scale": [.7] * 3}, "firstperson_lefthand": {"rotation": [0, 15, 0], "translation": [0, 3, 0], "scale": [.7] * 3},
        "thirdperson_righthand": {"rotation": [70, 0, 0], "translation": [0, 3, 1], "scale": [.55] * 3}, "thirdperson_lefthand": {"rotation": [70, 0, 0], "translation": [0, 3, 1], "scale": [.55] * 3}}

if __name__ == "__main__":
    ims = []
    for n, (f, item) in ALL.items():
        k = f().bake(); k.save_texture(folder="entity"); q = k.mesh()
        show = [b.grp for b in k.b if not (b.grp.startswith("lamp") and b.grp != "lamp_r")]
        m = k.json_model("tmp_box", groups=tuple(set(show)), move=(0, 0, 0 if n == "tool" else 6), tex=f"backrooms:item/door/{item}", display=FLAT)
        os.makedirs(A + "models/item/door", exist_ok=True); os.replace(A + "models/block/tmp_box.json", A + f"models/item/door/{item}.json")
        Image.fromarray(k.tex[..., :3]).save(A + f"textures/item/door/{item}.png", optimize=True); put(A + f"items/{item}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/door/{item}"}})
        print(n, q, k.size, k.tall); ims.append(draw(k.quads(groups=set(show)), 420, yaw=28, pitch=12, bg=(120, 118, 112)))
    k = programmer().bake(); k.json_model("facility/card_programmer", tex="backrooms:block/facility/card_programmer"); Image.fromarray(k.tex[..., :3]).save(A + "textures/block/facility/card_programmer.png", optimize=True); ims.append(draw(k.quads(), 420, yaw=28, pitch=32, bg=(120, 118, 112)))
    put(A + "blockstates/card_programmer.json", {"variants": {f"facing={f}": {"model": "backrooms:block/facility/card_programmer", **({"y": y} if y else {})} for f, y in (("south", 0), ("west", 90), ("north", 180), ("east", 270))}})
    put(A + "items/card_programmer.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/facility/card_programmer"}}); cards()
    lang({"block.backrooms.door_reader": "Card Reader", "block.backrooms.airlock_light": "Airlock Status Light", "block.backrooms.lockdown_control": "Lockdown Control", "block.backrooms.card_programmer": "Card Programmer", "item.backrooms.keycard_blank": "Blank Keycard",
          **{f"item.backrooms.keycard_{i}": f"Level {i} Keycard" for i in range(1, 6)}, "keycard.backrooms.unwritten": "Not written: use it at a card programmer", "keycard.backrooms.of": "Issued by %s",
          **{"door.backrooms." + a: b for a, b in {"card": "It wants a card.", "swipe": "Hold a keycard to it.", "card_whose": "It doesn't know this card.", "card_level": "It wants a level %s card.", "card_code": "Card accepted. Now the code.", "card_added": "It takes %s's cards now.", "card_hold": "Hold a keycard to write it.",
             "card_theirs": "Somebody else's card can't be written over.", "card_done": "Written: level %s.", "cycling": "The airlock is going round.", "lockdown": "It's in lockdown.", "airlock_on": "They're an airlock now: only one opens at a time.", "airlock_off": "They aren't an airlock any more.", "link_no": "Those two can't be joined.",
             "link_clear": "Nothing picked.", "lockdown_unlinked": "Not joined to the control any more.", "lockdown_on": "Lockdown. Joined to it: %s.", "lockdown_off": "Lockdown lifted. The doors stay shut."}.items()},
          "keypad.backrooms.card": "CARD FIRST", **{"reader.backrooms." + a: b for a, b in {"title": "Card reader", "least": "Level %s and up", "card": "A card is enough", "both": "A card, then the code", "redstone_on": "Redstone can open it: yes", "redstone_off": "Redstone can open it: no",
             "nobody": "It takes only your cards. Sneak-use it with somebody else's to add them.", "others": "It also takes the cards of:"}.items()}, **{"programmer.backrooms." + a: b for a, b in {"title": "Card programmer", "name": "Name on the card", "base": "Base it's for", "write": "Write the card"}.items()}})
    if "--look" in sys.argv:
        o = Image.new("RGB", (420 * len(ims), 420)); [o.paste(i, (j * 420, 0)) for j, i in enumerate(ims)]; o.save(sys.argv[sys.argv.index("--look") + 1])
