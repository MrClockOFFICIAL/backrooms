#!/usr/bin/env python3
"""The RDD installation and cassettes: floor wiring (black rubber, hazard sleeve, braided armour), the electromagnetic towers,
the research computer (its tower case per tier, a beige CRT monitor, a keyboard), the PA's tape input panel, cassettes and the
Walkman; the portal's yellow glitch window (and the far end's rift blocks, the same glitch), the towers' moving parts' texture,
sounds, recipes, loot tables and names. Run after make_rdd.py (it replaces the computer parts' models and the rift's frames).

    python3 tools/make_rdd_install.py
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, "tools")
from modelkit import R, ROT, Sheet, box, fill, grain, model, rot, scaled_display, shade_edges, soft_noise, solid, w

D = "src/main/resources/data/"
lang = json.load(open(R + "lang/en_us.json"))
pickaxe_path = D + "minecraft/tags/block/mineable/pickaxe.json"
pickaxe = json.load(open(pickaxe_path))


def facing_variants(m, extra=""):
    return {f"facing={f}{extra}": {"model": m} | ({"y": y} if y else {}) for f, y in ROT.items()}


def drops_self(name):
    w(D + f"backrooms/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [
        {"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"backrooms:{name}"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    if f"backrooms:{name}" not in pickaxe["values"]:
        pickaxe["values"].append(f"backrooms:{name}")


def item_block(name, m, scale=None):
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": m}})


def stripes(c1, c2, period=6):
    def d(f, rng, p):
        y, x = np.mgrid[0:p, 0:p]
        a = fill(c1, p)
        a[(((x + y) // (period // 2)) % 2 == 0), :3] = c2
        a[..., :3] += grain(rng, 8, p)
        return shade_edges(a, 0.15, p)
    return d


def braid(c, dark):
    def d(f, rng, p):
        y, x = np.mgrid[0:p, 0:p]
        a = fill(c, p)
        a[((x + y) % 6 < 2) | ((x - y) % 6 < 2), :3] = dark
        a[..., :3] += grain(rng, 10, p)
        return shade_edges(a, 0.2, p)
    return d


def winding(c, dark):
    def d(f, rng, p):
        a = fill(c, p)
        y = np.arange(p)[:, None]
        a[..., :3] *= (0.72 + 0.28 * np.cos(y / 1.6 * math.pi))[..., None]
        a[(y % 6 == 0).repeat(p, 1), :3] = dark
        a[..., :3] += grain(rng, 10, p)
        return a
    return d


def riveted(c, rivet, every=8):
    def d(f, rng, p):
        a = solid(c, 10, 0.25)(f, rng, p)
        for yy in range(3, p, every):
            for xx in (3, p - 4):
                a[yy:yy + 2, xx:xx + 2, :3] = rivet
        return a
    return d


def picture(draw_fn, base):
    """A swatch drawn with PIL at the cell's size (draw_fn(d, p, rng) on an RGBA image)."""
    def d(f, rng, p):
        im = Image.new("RGBA", (p, p), base + (255,))
        draw_fn(ImageDraw.Draw(im), p, rng)
        a = np.array(im).astype(float)
        a[..., :3] += grain(rng, 6, p)
        return a
    return d


# ----------------------------------------------------------------------------- the floor wiring and the towers

S = Sheet("rdd_install", grid=4, px=32)
c = {}
c["rubber"] = S.cell("rubber", solid((34, 33, 32), 6, 0.25))
c["hazard"] = S.cell("hazard", stripes((232, 190, 40), (28, 26, 22), 8))
c["braid"] = S.cell("braid", braid((150, 150, 146), (92, 92, 90)))
c["copper"] = S.cell("copper", solid((196, 112, 62), 14, 0.2))
c["steel"] = S.cell("steel", riveted((70, 72, 74), (40, 41, 42)))
c["steel_l"] = S.cell("steel_l", solid((118, 120, 120), 10, 0.2))
c["coil"] = S.cell("coil", winding((198, 118, 64), (90, 50, 26)))
c["band"] = S.cell("band", stripes((236, 196, 42), (36, 32, 26), 10))
c["vent"] = S.cell("vent", picture(lambda dr, p, r: [dr.rectangle((3, y, p - 4, y + 1), fill=(24, 24, 24)) for y in range(4, p - 3, 4)], (78, 80, 82)))
c["box"] = S.cell("box", picture(lambda dr, p, r: (dr.rectangle((2, 2, p - 3, p - 3), outline=(30, 30, 30)),
                                                   dr.rectangle((5, 5, 12, 12), fill=(232, 190, 40)), dr.polygon([(8, 6), (6, 11), (9, 11), (8, 15)], fill=(20, 20, 20)),
                                                   dr.ellipse((p - 13, 6, p - 6, 13), fill=(200, 60, 30))), (96, 98, 96)))
c["sleeve"] = S.cell("sleeve", solid((64, 64, 60), 6, 0.3))
c["dark"] = S.cell("dark", solid((26, 26, 26), 4, 0.1))
S.save()

LOOKS = [("rdd_wire", c["rubber"], "Insulated Cable"), ("rdd_wire_hazard", c["hazard"], "Hazard-Sleeved Cable"),
         ("rdd_wire_braided", c["braid"], "Braided Armoured Cable")]
for name, tex, title in LOOKS:
    core = model(f"{name}_core", S, [box((5, 0, 5), (11, 3, 11), tex), box((4.5, 0, 4.5), (11.5, 1, 11.5), c["sleeve"])])
    arm = model(f"{name}_arm", S, [box((5.5, 0, 0), (10.5, 2.5, 5), tex), box((5, 0, 1.5), (11, 3, 2.5), c["sleeve"])])
    mp = [{"apply": {"model": core}}]
    for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        mp.append({"when": {d: "true"}, "apply": {"model": arm} | ({"y": y} if y else {})})
    w(R + f"blockstates/{name}.json", {"multipart": mp})
    item = model(f"{name}_item", S, [box((5, 0, 0), (11, 3, 16), tex), box((4.5, 0, 3), (11.5, 3.5, 4), c["sleeve"]), box((4.5, 0, 12), (11.5, 3.5, 13), c["sleeve"])],
                 display=scaled_display(1.3), kind="item")
    item_block(name, item)
    lang[f"block.backrooms.{name}"] = title
    lang[f"item.backrooms.{name}.desc"] = "Lies on the floor and joins up with its neighbours and the machinery: generator, regulator, towers, computer."
    drops_self(name)

# the tower: a plinth with its junction box, two mast sections (the second with its coil stack), the crown
tower = [
    model("rdd_tower_base", S, [box((1, 0, 1), (15, 6, 15), {"north": c["steel"], "south": c["steel"], "east": c["steel"], "west": c["steel"], "up": c["steel_l"], "down": c["dark"]}),
                                box((1.5, 6, 1.5), (14.5, 8, 14.5), c["band"]), box((4, 8, 4), (12, 16, 12), c["steel_l"]),
                                box((5, 1.5, 0.4), (11, 5.5, 1), c["box"]), box((0.5, 0, 0.5), (3, 1.5, 3), c["dark"]), box((13, 0, 13), (15.5, 1.5, 15.5), c["dark"]),
                                box((13, 0, 0.5), (15.5, 1.5, 3), c["dark"]), box((0.5, 0, 13), (3, 1.5, 15.5), c["dark"])]),
    model("rdd_tower_mast", S, [box((5, 0, 5), (11, 16, 11), c["steel_l"]), box((2, 0, 2), (3, 16, 3), c["steel"]), box((13, 0, 2), (14, 16, 3), c["steel"]),
                                box((2, 0, 13), (3, 16, 14), c["steel"]), box((13, 0, 13), (14, 16, 14), c["steel"]),
                                box((2, 7, 2), (14, 8, 3), c["steel"]), box((2, 7, 13), (14, 8, 14), c["steel"]), box((6, 3, 4.6), (10, 6, 5), c["vent"])]),
    model("rdd_tower_coil", S, [box((5, 0, 5), (11, 16, 11), c["steel_l"]), box((3.5, 3, 3.5), (12.5, 13, 12.5), {"north": c["coil"], "south": c["coil"], "east": c["coil"], "west": c["coil"], "up": c["copper"], "down": c["copper"]}),
                                box((3, 2, 3), (13, 3, 13), c["dark"]), box((3, 13, 3), (13, 14, 13), c["dark"]),
                                box((2, 0, 2), (3, 16, 3), c["steel"]), box((13, 0, 13), (14, 16, 14), c["steel"])]),
    model("rdd_tower_crown", S, [box((5, 0, 5), (11, 8, 11), c["steel_l"]), box((2, 7, 2), (14, 9, 14), c["band"]),
                                 box((3, 9, 3), (4, 13, 4), c["steel"]), box((12, 9, 3), (13, 13, 4), c["steel"]), box((3, 9, 12), (4, 13, 13), c["steel"]),
                                 box((12, 9, 12), (13, 13, 13), c["steel"]), box((4, 12, 4), (12, 13, 12), c["steel_l"]), box((6.5, 9, 6.5), (9.5, 12, 9.5), c["copper"])])]
var = {}
for part, m in enumerate(tower):
    for f, y in ROT.items():
        var[f"facing={f},part={part}"] = {"model": m} | ({"y": y} if y else {})
w(R + "blockstates/rdd_magnet_tower.json", {"variants": var})
titem = model("rdd_magnet_tower_item", S, [box((3, 0, 3), (13, 4, 13), c["steel"]), box((3.5, 4, 3.5), (12.5, 5, 12.5), c["band"]), box((6, 5, 6), (10, 26, 10), c["steel_l"]),
                                           box((4, 10, 4), (12, 16, 12), c["coil"]), box((4, 18, 4), (12, 22, 12), c["coil"]), box((5, 26, 5), (11, 27, 11), c["band"])],
               display=scaled_display(0.85), kind="item")
item_block("rdd_magnet_tower", titem)
lang["block.backrooms.rdd_magnet_tower"] = "Electromagnetic Tower"
lang["item.backrooms.rdd_magnet_tower.desc"] = "A field generator, four blocks tall. One stands each side of a device's ring, wired to its regulator."
drops_self("rdd_magnet_tower")

# the ring's cradle: a frame block is a girder bracket on a floor plate (when the cradle's whole, the machine draws it smooth)
rf = model("rdd_ring_frame", S, [box((1, 0, 1), (15, 1.5, 15), c["dark"]), box((2, 1.5, 6), (14, 4, 10), c["steel"]),
                                 box((3, 4, 6.5), (5, 12, 9.5), c["steel_l"]), box((11, 4, 6.5), (13, 12, 9.5), c["steel_l"]),
                                 box((2, 10, 6), (14, 12, 10), c["band"], rot=rot("z", 22.5, [8, 11, 8])),
                                 box((6, 4, 7), (10, 6, 9), c["steel"])])
var = {}
for f, y in ROT.items():
    for formed in ("false", "true"):
        var[f"facing={f},formed={formed}"] = {"model": rf} | ({"y": y} if y else {})
w(R + "blockstates/rdd_ring_frame.json", {"variants": var})
item_block("rdd_ring_frame", rf)
lang["block.backrooms.rdd_ring_frame"] = "Ring Frame"
lang["item.backrooms.rdd_ring_frame.desc"] = ("Eight make a cradle for a device's ring: four on the floor each side, under its lower curve. "
                                              "Not needed, but it holds the ring steadier (a quarter fewer malfunctions).")
drops_self("rdd_ring_frame")

# the towers' moving parts (drawn by the game): copper, steel, the lamps, the emitter, an arc
tt = np.zeros((64, 64, 4), np.uint8)
cells = [(196, 112, 62), (60, 62, 64), (255, 196, 60), (255, 60, 40), (255, 250, 210), (210, 235, 255)]
rng = np.random.default_rng(5)
for i, col in enumerate(cells):
    cx, cy = (i % 4) * 16, (i // 4) * 16
    block = np.full((16, 16, 3), col, float)
    if i < 2:
        block += rng.normal(0, 8, (16, 16, 1))
        block[::4] *= 0.75
    elif i in (2, 3, 4):
        yy, xx = np.mgrid[0:16, 0:16]
        r = np.hypot(xx - 7.5, yy - 7.5) / 8
        block = block * (1 - 0.35 * r[..., None]) + 255 * 0.25 * (1 - r[..., None]).clip(0, 1)
    tt[cy:cy + 16, cx:cx + 16, :3] = block.clip(0, 255)
    tt[cy:cy + 16, cx:cx + 16, 3] = 255
Image.fromarray(tt).save(R + "textures/entity/rdd_tower.png")

# ----------------------------------------------------------------------------- the research computer, its monitor and keyboard

O = Sheet("rdd_office", grid=4, px=32)
beige, beige_d = (200, 188, 156), (150, 138, 110)


def case_front(loaded, base):
    def dr(d, p, r):
        d.rectangle((0, 0, p - 1, p - 1), outline=tuple(int(v * 0.7) for v in base))
        for y in (4, 9):                                                   # drive bays
            d.rectangle((4, y, p - 5, y + 3), fill=tuple(int(v * 0.82) for v in base), outline=tuple(int(v * 0.6) for v in base))
        d.rectangle((4, 15, p - 5, 21), fill=(30, 28, 26))                  # the cassette slot, behind smoked plastic
        if loaded:
            d.rectangle((6, 16, p - 7, 20), fill=(40, 38, 34))
            d.rectangle((8, 17, p - 9, 18), fill=(232, 210, 120))
            d.ellipse((9, 18, 12, 21), fill=(120, 112, 96))
            d.ellipse((p - 13, 18, p - 10, 21), fill=(120, 112, 96))
        d.rectangle((4, 24, 7, 26), fill=(80, 230, 90))                     # power lamp
        d.rectangle((9, 24, 12, 26), fill=(232, 170, 40) if loaded else (90, 70, 30))
        for x in range(16, p - 4, 3):
            d.line((x, 25, x, 28), fill=tuple(int(v * 0.6) for v in base))
    return picture(dr, base)


bases = {1: beige, 2: (160, 160, 156), 3: (220, 224, 226)}
oc = {}
for t, base in bases.items():
    oc[f"front{t}"] = O.cell(f"front{t}", case_front(False, base))
    oc[f"front{t}_l"] = O.cell(f"front{t}_l", case_front(True, base))
    oc[f"side{t}"] = O.cell(f"side{t}", solid(base, 8, 0.2))
oc["vent"] = O.cell("vent", picture(lambda d, p, r: [d.line((4, y, p - 5, y), fill=(110, 100, 80)) for y in range(4, p - 3, 3)], beige))


def crt(on):
    def dr(d, p, r):
        d.rectangle((0, 0, p - 1, p - 1), fill=beige)
        d.rectangle((3, 3, p - 4, p - 6), fill=(26, 24, 20))
        d.rounded_rectangle((4, 4, p - 5, p - 7), radius=3, fill=(40, 30, 12) if on else (20, 24, 22))
        if on:
            for y in range(7, p - 9, 3):
                n = int(r.integers(6, p - 12))
                d.line((7, y, 7 + n, y), fill=(255, 196, 60))
            d.rectangle((7, p - 11, 10, p - 10), fill=(255, 226, 120))
        else:
            d.line((7, 8, 12, 6), fill=(60, 70, 66))
        d.rectangle((p - 9, p - 5, p - 6, p - 3), fill=(80, 230, 90) if on else (60, 60, 50))
        d.text((4, p - 6), "", fill=(0, 0, 0))
    return picture(dr, beige)


oc["crt_off"] = O.cell("crt_off", crt(False))
oc["crt_on"] = O.cell("crt_on", crt(True))
oc["plastic"] = O.cell("plastic", solid(beige, 8, 0.2))
oc["keys"] = O.cell("keys", picture(lambda d, p, r: [d.rectangle((x, y, x + 2, y + 2), fill=(236, 228, 204), outline=(140, 130, 104))
                                                     for y in range(4, p - 6, 5) for x in range(3, p - 4, 4)] + [d.rectangle((8, p - 7, p - 9, p - 4), fill=(236, 228, 204), outline=(140, 130, 104))], beige_d))
oc["panel"] = O.cell("panel", solid((120, 124, 126), 8, 0.25))
O.save()

# the computer parts: a tower case per tier (the old terminal is now the computer itself), with and without a tape in
for t in (1, 2, 3):
    ms = {}
    for loaded in (False, True):
        fr = oc[f"front{t}_l" if loaded else f"front{t}"]
        side = oc[f"side{t}"]
        ms[loaded] = model(f"rdd_computer_{t}" + ("_loaded" if loaded else ""), O, [
            box((4, 0, 1), (12, 15, 15), {"north": fr, "south": side, "east": side, "west": side, "up": oc["vent"], "down": side}),
            box((3.5, 0, 0.5), (12.5, 0.8, 15.5), side)])
    var = {}
    for f, y in ROT.items():
        for loaded in (False, True):
            var[f"facing={f},loaded={'true' if loaded else 'false'}"] = {"model": ms[loaded]} | ({"y": y} if y else {})
    w(R + f"blockstates/rdd_computer_{t}.json", {"variants": var})
    w(R + f"items/rdd_computer_{t}.json", {"model": {"type": "minecraft:model", "model": ms[False]}})
    lang[f"item.backrooms.rdd_part_computer_{t}.desc"] = ("The computer itself: a tower case with a cassette drive. Put a monitor and keyboard by it; "
                                                          "it runs the machine and burns tapes.")
lang["block.backrooms.rdd_computer_1"] = "Basic Computer Tower"
lang["block.backrooms.rdd_computer_2"] = "Industrial Computer Tower"
lang["block.backrooms.rdd_computer_3"] = "Advanced Computer Tower"

for on in (False, True):
    scr = oc["crt_on" if on else "crt_off"]
    model(f"rdd_monitor{'_on' if on else ''}", O, [
        box((5, 0, 6), (11, 1, 12), oc["plastic"]), box((7, 1, 8), (9, 2, 10), oc["plastic"]),
        box((2, 2, 3), (14, 13, 12), {"north": scr, "south": oc["plastic"], "east": oc["plastic"], "west": oc["plastic"], "up": oc["vent"], "down": oc["plastic"]}, light=8 if on else 0),
        box((4, 4, 12), (12, 11, 15), oc["plastic"])])
var = {}
for f, y in ROT.items():
    for on in (False, True):
        var[f"facing={f},on={'true' if on else 'false'}"] = {"model": "backrooms:block/rdd_monitor" + ("_on" if on else "")} | ({"y": y} if y else {})
w(R + "blockstates/rdd_monitor.json", {"variants": var})
item_block("rdd_monitor", "backrooms:block/rdd_monitor")
kb = model("rdd_keyboard", O, [box((1, 0, 4), (15, 1.5, 12), {"up": oc["keys"], "north": oc["plastic"], "south": oc["plastic"], "east": oc["plastic"], "west": oc["plastic"], "down": oc["plastic"]},
                                   rot=None), box((1, 1.5, 10.5), (15, 2, 12), oc["plastic"])])
var = {}
for f, y in ROT.items():
    for on in (False, True):
        var[f"facing={f},on={'true' if on else 'false'}"] = {"model": kb} | ({"y": y} if y else {})
w(R + "blockstates/rdd_keyboard.json", {"variants": var})
item_block("rdd_keyboard", kb)
for n, title, desc in (("rdd_monitor", "Research Monitor", "A beige CRT. Set it by a computer tower and click it to switch the computer on."),
                       ("rdd_keyboard", "Research Keyboard", "Set it by a computer tower: click it to use the computer.")):
    lang[f"block.backrooms.{n}"] = title
    lang[f"item.backrooms.{n}.desc"] = desc
    drops_self(n)

# ----------------------------------------------------------------------------- the PA's tape input panel

P = Sheet("intercom_input", grid=2, px=32)


def panel_front(loaded, air):
    def dr(d, p, r):
        d.rectangle((0, 0, p - 1, p - 1), outline=(70, 72, 74))
        for xy in ((2, 2), (p - 4, 2), (2, p - 4), (p - 4, p - 4)):
            d.rectangle((xy[0], xy[1], xy[0] + 1, xy[1] + 1), fill=(60, 60, 60))
        d.rectangle((6, 6, p - 7, 16), fill=(24, 22, 20))                   # the smoked flap over the deck
        if loaded:
            d.rectangle((8, 8, p - 9, 14), fill=(44, 40, 36))
            d.rectangle((10, 9, p - 11, 10), fill=(232, 210, 120))
            d.ellipse((11, 11, 14, 14), fill=(110, 104, 90))
            d.ellipse((p - 15, 11, p - 12, 14), fill=(110, 104, 90))
        d.rectangle((6, 18, p - 7, 22), fill=(30, 34, 30))                   # the level meter
        if air:
            for x in range(7, 7 + int(r.integers(8, p - 16)), 2):
                d.line((x, 19, x, 21), fill=(90, 230, 90) if x < p - 14 else (240, 180, 40))
        d.ellipse((6, 24, 11, 29), fill=(230, 40, 30) if air else (80, 30, 26))   # ON AIR
        d.rectangle((14, 25, p - 7, 28), fill=(232, 190, 40))
        d.line((15, 26, p - 9, 26), fill=(40, 34, 24))
    return picture(dr, (128, 132, 134))


pc = {"off": P.cell("off", panel_front(False, False)), "loaded": P.cell("loaded", panel_front(True, False)),
      "air": P.cell("air", panel_front(True, True)), "side": P.cell("side", solid((110, 114, 116), 8, 0.25))}
P.save()
var = {}
for key, fr in (("off", pc["off"]), ("loaded", pc["loaded"]), ("air", pc["air"])):
    model(f"intercom_input_{key}", P, [box((3, 2, 12), (13, 14, 16), {"north": fr, "south": pc["side"], "east": pc["side"], "west": pc["side"], "up": pc["side"], "down": pc["side"]},
                                           light=4 if key == "air" else 0)])
for f, y in ROT.items():
    for loaded in ("false", "true"):
        for air in ("false", "true"):
            key = "air" if air == "true" else "loaded" if loaded == "true" else "off"
            var[f"facing={f},loaded={loaded},on_air={air}"] = {"model": f"backrooms:block/intercom_input_{key}"} | ({"y": y} if y else {})
w(R + "blockstates/intercom_input.json", {"variants": var})
item_block("intercom_input", "backrooms:block/intercom_input_off")
lang["block.backrooms.intercom_input"] = "PA Tape Input"
lang["item.backrooms.intercom_input.desc"] = "Put a cassette in it: it plays over every speaker nearby, through the static."

# ----------------------------------------------------------------------------- cassettes and the Walkman (item art)


def icon(name, draw, size=16):
    im = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    draw(ImageDraw.Draw(im))
    im.save(R + f"textures/item/{name}.png")
    w(R + f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"backrooms:item/{name}"}})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})


def tape(d, label, worn=False):
    d.rounded_rectangle((0, 3, 15, 13), radius=1, fill=(36, 34, 32), outline=(16, 15, 14))
    d.rectangle((2, 4, 13, 8), fill=label)
    if label != (226, 220, 200):
        for y in (5, 7):
            d.line((3, y, 12, y), fill=(120, 100, 40))
    else:
        d.line((3, 6, 12, 6), fill=(200, 194, 176))
    d.rectangle((4, 9, 11, 11), fill=(60, 56, 52))
    d.ellipse((4, 9, 6, 11), fill=(170, 160, 140))
    d.ellipse((9, 9, 11, 11), fill=(170, 160, 140))
    d.line((5, 12, 10, 12), fill=(70, 50, 30))
    if worn:
        d.point((13, 11), fill=(90, 86, 80))


icon("blank_cassette", lambda d: tape(d, (226, 220, 200)))
icon("cassette", lambda d: tape(d, (240, 206, 70)))


def walkman(d):
    d.rounded_rectangle((3, 1, 13, 15), radius=1, fill=(150, 152, 150), outline=(70, 72, 70))
    d.rectangle((4, 3, 12, 9), fill=(40, 40, 42))
    d.rectangle((5, 4, 11, 8), fill=(70, 64, 56))
    d.ellipse((5, 5, 7, 7), fill=(170, 160, 140))
    d.ellipse((9, 5, 11, 7), fill=(170, 160, 140))
    d.rectangle((4, 11, 12, 12), fill=(232, 190, 40))
    for x in (4, 7, 10):
        d.rectangle((x, 13, x + 1, 14), fill=(60, 60, 60))
    d.arc((0, 0, 6, 10), 90, 270, fill=(30, 30, 30))                      # the headphones' cord
    d.point((1, 5), fill=(200, 60, 40))


icon("walkman", walkman)
# the Walkman, held: small, at the hip of the hand (the icon's flat, so a thin slab)
wm = json.load(open(R + "models/item/walkman.json"))
wm["display"] = {"thirdperson_righthand": {"rotation": [0, -90, 25], "translation": [0, 2, 0.5], "scale": [0.45, 0.45, 0.45]},
                 "thirdperson_lefthand": {"rotation": [0, 90, -25], "translation": [0, 2, 0.5], "scale": [0.45, 0.45, 0.45]},
                 "firstperson_righthand": {"rotation": [0, -90, 15], "translation": [1.5, 2.5, 1], "scale": [0.6, 0.6, 0.6]},
                 "firstperson_lefthand": {"rotation": [0, 90, -15], "translation": [1.5, 2.5, 1], "scale": [0.6, 0.6, 0.6]}}
w(R + "models/item/walkman.json", wm)

# the boombox: a chunky silver-and-black box with two speaker cones, a tape deck, a dial and a carrying handle
BX = Sheet("boombox", kind="item", grid=4, px=32)


def cone(d, p, r):
    for k, col in enumerate(((20, 20, 22), (52, 52, 56), (24, 24, 26), (90, 90, 96))):
        m = 2 + k * 3
        d.ellipse((m, m, p - 1 - m, p - 1 - m), fill=col)
    for a in range(0, 360, 30):
        x = p / 2 + math.cos(math.radians(a)) * (p / 2 - 2)
        y = p / 2 + math.sin(math.radians(a)) * (p / 2 - 2)
        d.point((x, y), fill=(160, 160, 166))


bc = {"silver": BX.cell("silver", solid((176, 178, 182), 8, 0.2)), "black": BX.cell("black", solid((30, 30, 32), 5, 0.15)),
      "cone": BX.cell("cone", picture(cone, (40, 40, 44))),
      "deck": BX.cell("deck", picture(lambda d, p, r: (d.rectangle((2, 4, p - 3, p - 5), fill=(28, 28, 30), outline=(90, 90, 96)),
                                                       d.rectangle((6, 8, p - 7, 16), fill=(60, 56, 50)), d.ellipse((8, 10, 12, 14), fill=(160, 150, 130)),
                                                       d.ellipse((p - 13, 10, p - 9, 14), fill=(160, 150, 130)),
                                                       [d.rectangle((x, p - 12, x + 3, p - 8), fill=(200, 200, 206)) for x in range(5, p - 6, 5)]), (176, 178, 182))),
      "dial": BX.cell("dial", picture(lambda d, p, r: (d.rectangle((1, 6, p - 2, p - 7), fill=(30, 26, 18)),
                                                       [d.line((x, 10, x, 13), fill=(232, 190, 40)) for x in range(4, p - 4, 3)],
                                                       d.line((p // 2 + 3, 8, p // 2 + 3, p - 9), fill=(230, 60, 40))), (176, 178, 182))),
      "red": BX.cell("red", solid((200, 50, 40), 6, 0.2))}
BX.save()
els = [box((1, 2, 6), (15, 10, 10), {"north": bc["silver"], "south": bc["silver"], "east": bc["silver"], "west": bc["silver"], "up": bc["silver"], "down": bc["black"]}),
       box((1.6, 3, 5.7), (5.6, 7.6, 6), {"north": bc["cone"]}), box((10.4, 3, 5.7), (14.4, 7.6, 6), {"north": bc["cone"]}),
       box((5.9, 3.2, 5.7), (10.1, 6.6, 6), {"north": bc["deck"]}), box((5.9, 7, 5.7), (10.1, 9.4, 6), {"north": bc["dial"]}),
       box((1.6, 3, 9.95), (5.6, 7.6, 10.3), {"south": bc["cone"]}), box((10.4, 3, 9.95), (14.4, 7.6, 10.3), {"south": bc["cone"]}),
       box((3, 10, 7.5), (4, 13, 8.5), bc["black"]), box((12, 10, 7.5), (13, 13, 8.5), bc["black"]), box((3, 12, 7.5), (13, 13, 8.5), bc["black"]),
       box((13.2, 10, 8.5), (13.7, 16, 9), bc["silver"], rot=rot("z", -22.5, [13.5, 10, 8.7])),
       box((12.4, 9.95, 6.3), (14.2, 10.3, 7.2), bc["red"])]
bdisp = {"gui": {"rotation": [20, -30, 0], "translation": [0, -1, 0], "scale": [0.9, 0.9, 0.9]},
         "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
         "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [0.9, 0.9, 0.9]},
         "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [-3, 1.5, -2.5], "scale": [0.9, 0.9, 0.9]},
         "thirdperson_lefthand": {"rotation": [0, 0, 0], "translation": [3, 1.5, -2.5], "scale": [0.9, 0.9, 0.9]},
         "firstperson_righthand": {"rotation": [0, 15, 0], "translation": [-2, 1, -1], "scale": [0.8, 0.8, 0.8]},
         "firstperson_lefthand": {"rotation": [0, -15, 0], "translation": [-2, 1, -1], "scale": [0.8, 0.8, 0.8]}}
model("boombox", BX, els, display=bdisp, kind="item")
w(R + "items/boombox.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/boombox"}})
lang.update({
    "item.backrooms.blank_cassette": "Blank Cassette",
    "item.backrooms.blank_cassette.desc": "Dark plastic, two reels, an empty label. Burn something onto it at a research computer.",
    "item.backrooms.cassette": "Cassette",
    "item.backrooms.cassette.named": "Cassette: %s",
    "item.backrooms.cassette.desc": "Play it on a Walkman, or put it in a PA tape input in Level 0.",
    "item.backrooms.walkman": "Walkman",
    "item.backrooms.walkman.desc": "Headphones only. Cassette in your other hand: use to load it. Use to play or stop; sneak and use to take it out.",
    "item.backrooms.boombox": "Boombox",
    "item.backrooms.boombox.desc": "Carry it about: everyone near hears your tape. Load, play and eject like a Walkman.",
    "item.backrooms.walkman.empty": "No tape in it. Hold a cassette in your other hand.",
    "item.backrooms.walkman.blank": "Hiss. There's nothing on this tape.",
    "item.backrooms.walkman.stopped": "Click. The tape stops.",
    "item.backrooms.walkman.playing": "Playing: %s",
    "cassette.backrooms.service.file": "Burned from an audio file",
    "cassette.backrooms.service.spotify": "Source: Spotify (link only)",
    "cassette.backrooms.service.youtube": "Source: YouTube (link only)",
    "cassette.backrooms.service.apple_music": "Source: Apple Music (link only)",
    "cassette.backrooms.service.backrooms": "An old tape, found in the backrooms",
    "cassette.backrooms.drive_full": "There's already a tape in the drive.",
    "cassette.backrooms.err.no_tape": "ERROR: no cassette in the drive.",
    "cassette.backrooms.err.overwrite": "This tape has something on it already. Confirm to overwrite.",
    "cassette.backrooms.err.unknown": "ERROR: not a file in the cassettes folder, or a Spotify, YouTube or Apple Music link.",
    "cassette.backrooms.err.no_file": "ERROR: that file isn't in the cassettes folder any more.",
    "cassette.backrooms.err.failed": "ERROR: the burn failed.",
    "cassette.backrooms.msg.reading": "Reading source...",
    "cassette.backrooms.msg.burning": "Burning...",
    "cassette.backrooms.msg.done": "Burn complete. Tape verified.",
    "cassette.backrooms.log.burned": "cassette burned: \"%s\" (#%s)",
    "block.backrooms.intercom_input.full": "There's a tape in it already. Use it with an empty hand to take it out.",
    "block.backrooms.intercom_input.blank": "The deck turns. Only hiss comes out of the speakers. It's blank.",
    "block.backrooms.intercom_input.on_air": "ON AIR: %s",
    "subtitles.backrooms.cassette.insert": "Cassette clicks in",
    "subtitles.backrooms.cassette.eject": "Cassette ejects",
    "subtitles.backrooms.computer.burn": "Tape drive whirs",
    "subtitles.backrooms.computer.burn_done": "Computer beeps",
    "subtitles.backrooms.walkman.click": "Walkman clicks",
    "subtitles.backrooms.tape": "A tape plays",
})

# ----------------------------------------------------------------------------- the portal's window, and the far end's rift: a yellow glitch


def glitch_frames(px, frames, seed, rift=False):
    rng = np.random.default_rng(seed)
    out = np.zeros((px * frames, px, 4), np.uint8)
    yy, xx = np.mgrid[0:px, 0:px] / px
    pale, gold, amber = np.array([255, 246, 176]), np.array([242, 196, 48]), np.array([186, 104, 18])
    for f in range(frames):
        t = f / frames
        # a slow, shifting gradient: diagonal bands of pale, gold and amber, warped by drifting noise
        warp = soft_noise(rng, px, 6) * 0.35 + 0.15 * np.sin((xx * 3 + t * 2) * 2 * math.pi)
        g = (np.sin((xx * 1.3 + yy * 0.9 + t + warp) * 2 * math.pi) + 1) / 2
        img = np.where(g[..., None] < 0.5, pale + (gold - pale) * (g[..., None] * 2), gold + (amber - gold) * (g[..., None] * 2 - 1))
        # digital distortion: blocks of pixels pushed sideways, rows torn, a few bars dropped dark or flashed pale
        img = img.copy()
        for _ in range(int(rng.integers(3, 9))):
            by, bh = int(rng.integers(0, px - 4)), int(rng.integers(1, px // 8 + 2))
            img[by:by + bh] = np.roll(img[by:by + bh], int(rng.integers(-px // 4, px // 4)), axis=1)
        for _ in range(int(rng.integers(0, 3))):
            by, bh = int(rng.integers(0, px - 2)), int(rng.integers(1, 3))
            img[by:by + bh] = img[by:by + bh] * (0.35 if rng.random() < 0.5 else 1.3)
        blk = max(2, px // 16)
        for _ in range(int(rng.integers(4, 12))):                            # pixel blocks displaced
            bx, by = int(rng.integers(0, px - blk)), int(rng.integers(0, px - blk))
            sx, sy = int(rng.integers(0, px - blk)), int(rng.integers(0, px - blk))
            img[by:by + blk, bx:bx + blk] = img[sy:sy + blk, sx:sx + blk]
        img = img + (rng.random((px, px, 1)) - 0.5) * 40                     # static
        img[::2] *= 0.88                                                      # scanlines
        spark = rng.random((px, px)) < 0.002
        img[spark] = [255, 255, 235]
        if rng.random() < 0.18:
            img = img * 0.55 + pale * 0.45                                    # a flicker
        a = np.zeros((px, px, 4))
        a[..., :3] = np.clip(img, 0, 255)
        if rift:
            edge = np.minimum.reduce([xx * px, px - 1 - xx * px]) / (px * 0.12)
            a[..., 3] = np.clip(160 + 85 * (1 - np.clip(edge, 0, 1)) + (rng.random((px, px)) - 0.5) * 40, 130, 245)
        else:
            a[..., 3] = 255
        out[f * px:(f + 1) * px] = a.astype(np.uint8)
    return out


def crack_frames(px, frames, seed, window=False):
    """The alpha rift, grown to fill the portal: a jagged blue-white glowing crack down the middle, with a pale-blue halo and a few sparks."""
    rng = np.random.default_rng(seed)
    out = np.zeros((px * frames, px, 4), np.uint8)
    ys = np.arange(px) / px
    xs = (np.arange(px) / px)[None, :]
    for f in range(frames):
        t = f / frames
        ph = rng.random(3) * 6.28
        path = (0.5 + 0.07 * np.sin(ys * 7 + t * 6.28 + ph[0]) + 0.035 * np.sin(ys * 19 - t * 12.56 + ph[1])
                + 0.012 * np.sin(ys * 51 + t * 18.8 + ph[2]) + (rng.random(px) - 0.5) * 0.012)
        width = 0.012 + 0.016 * np.sin(ys * np.pi) ** 0.7                       # thin at the ends, thickest in the middle
        d = np.abs(xs - path[:, None])
        core = np.exp(-(d / width[:, None]) ** 2)
        halo = np.exp(-(d / (width[:, None] * 5)) ** 2) * 0.75
        wide = np.exp(-(d / 0.22) ** 2) * 0.28
        flick = 0.88 + 0.12 * rng.random()
        a = np.zeros((px, px, 4))
        base = np.array([120, 150, 255.])
        white = np.array([238, 248, 255.])
        k = np.clip(core * 1.2, 0, 1)[..., None]
        a[..., :3] = base + (white - base) * k
        a[..., :3] *= (0.55 + 0.45 * np.clip(halo + core, 0, 1))[..., None]
        alpha = np.clip(core * 255 + halo * 210 + wide * 120, 0, 255) * flick
        sp = rng.random((px, px)) < 0.0015
        sp &= (d < 0.14)
        a[sp, :3] = white
        alpha[sp] = 255
        a[..., 3] = alpha * (1.0 if not window else 0.9)
        out[f * px:(f + 1) * px] = np.clip(a, 0, 255).astype(np.uint8)
    return out


Image.fromarray(crack_frames(64, 16, 21, window=True)).save(R + "textures/entity/rdd_window_glitch.png")
for name in ("rdd_rift_in", "rdd_rift_out"):
    Image.fromarray(crack_frames(128, 16, 7 if name.endswith("in") else 8)).save(R + f"textures/block/{name}.png")
    w(R + f"textures/block/{name}.png.mcmeta", {"animation": {"frametime": 2, "interpolate": False}})

# ----------------------------------------------------------------------------- the computer's words

lang.update({
    "rdd.backrooms.os.title": "Research Computer", "rdd.backrooms.os.badge": "DSR  TERMINAL 14", "rdd.backrooms.os.mark": "DEPT. OF SPATIAL RESEARCH",
    "rdd.backrooms.os.start": "START", "rdd.backrooms.os.shutdown": "Shut down",
    "rdd.backrooms.os.app.control": "RDD CONTROL", "rdd.backrooms.os.app.burner": "CASSETTE BURNER", "rdd.backrooms.os.app.info": "CASSETTE INFO",
    "rdd.backrooms.os.app.diag": "DIAGNOSTICS",
    "rdd.backrooms.os.control.drive": "Drive: power sets the stage it reaches; match the field to it.",
    "rdd.backrooms.os.control.power": "POWER", "rdd.backrooms.os.control.field": "FIELD", "rdd.backrooms.os.control.match": "field wanted: %s%%",
    "rdd.backrooms.os.control.input": "INPUT", "rdd.backrooms.os.control.buffer": "BUFFER", "rdd.backrooms.os.control.temp": "TEMP",
    "rdd.backrooms.os.control.link": "LINK: towers %s/2, generator %s", "rdd.backrooms.os.control.emergency": "EMERGENCY STOP",
    "rdd.backrooms.os.control.diag": "DIAGNOSE",
    "rdd.backrooms.os.burner.source": "Source", "rdd.backrooms.os.burner.title_field": "Title",
    "rdd.backrooms.os.burner.hint": "a file below, or a Spotify/YouTube/Apple Music link", "rdd.backrooms.os.burner.title_hint": "(optional)",
    "rdd.backrooms.os.burner.files": "CASSETTES FOLDER", "rdd.backrooms.os.burner.no_files": "No audio files. Put .ogg, .mp3 or .wav files in the backrooms_cassettes folder.",
    "rdd.backrooms.os.burner.drive.empty": "NO CASSETTE", "rdd.backrooms.os.burner.drive.blank": "BLANK CASSETTE DETECTED", "rdd.backrooms.os.burner.drive.burned": "RECORDED CASSETTE",
    "rdd.backrooms.os.burner.burn": "BURN", "rdd.backrooms.os.burner.eject": "EJECT", "rdd.backrooms.os.burner.burning": "Burning \"%s\"... %s%%",
    "rdd.backrooms.os.burner.confirm_title": "OVERWRITE TAPE?", "rdd.backrooms.os.burner.confirm": "This tape already holds \"%s\". Burning will erase it. Continue?",
    "rdd.backrooms.os.info.title": "Title", "rdd.backrooms.os.info.artist": "Artist", "rdd.backrooms.os.info.id": "Tape ID", "rdd.backrooms.os.info.source": "Source",
    "rdd.backrooms.os.info.link": "From", "rdd.backrooms.os.info.length": "Length", "rdd.backrooms.os.info.size": "Size", "rdd.backrooms.os.info.burned": "Burned",
    "rdd.backrooms.os.info.link_note": "Link only: nothing was downloaded from the service. The tape plays back as hiss.",
    "rdd.backrooms.os.diag.frame": "Frame", "rdd.backrooms.os.diag.towers": "Towers", "rdd.backrooms.os.diag.generator": "Generator", "rdd.backrooms.os.diag.heat": "Heat",
    "rdd.backrooms.os.diag.sync": "Coil sync", "rdd.backrooms.os.diag.dest": "Destination", "rdd.backrooms.os.diag.cradle": "Cradle",
    "rdd.backrooms.os.diag.cradle_missing": "Cradle (optional), still to go at:",
    "rdd.backrooms.terminal.no_computer": "No computer tower nearby to connect to.",
    "rdd.backrooms.side.0": "left", "rdd.backrooms.side.1": "right",
    "rdd.backrooms.err.no_tower": "No electromagnetic tower on the %s side of the ring (within %s blocks of it)",
    "rdd.backrooms.err.tower_unwired": "The %s tower (%s, %s, %s) isn't wired to the power regulator",
    "rdd.backrooms.log.powered_down": "powered down from the console", "rdd.backrooms.log.power_dropped": "power cut below what the rift needs: it collapsed",
    "rdd.backrooms.log.field": "field mismatch: the rift tore itself apart",
    "rdd.backrooms.status.off": "Off", "rdd.backrooms.status.dropped": "Rift collapsed (power too low)",
})
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1, ensure_ascii=False)
json.dump(pickaxe, open(pickaxe_path, "w"), indent=1)

# ----------------------------------------------------------------------------- recipes

RD = D + "backrooms/recipe/"


def shaped(name, pattern, key, result, count=1, cat="redstone"):
    w(RD + name + ".json", {"type": "minecraft:crafting_shaped", "category": cat, "pattern": pattern, "key": key, "result": {"id": result, "count": count}})


M, B = "minecraft:", "backrooms:"
shaped("rdd_wire", ["RRR", "CCC", "RRR"], {"R": M + "dried_kelp", "C": M + "copper_ingot"}, B + "rdd_wire", 8)
shaped("rdd_wire_hazard", ["WWW", "WDW", "WWW"], {"W": B + "rdd_wire", "D": M + "yellow_dye"}, B + "rdd_wire_hazard", 8)
shaped("rdd_wire_braided", ["WWW", "WIW", "WWW"], {"W": B + "rdd_wire", "I": M + "iron_ingot"}, B + "rdd_wire_braided", 8)
shaped("rdd_magnet_tower", ["LAL", "CNC", "IWI"], {"L": M + "redstone_lamp", "A": M + "lightning_rod", "C": M + "copper_block", "N": M + "redstone_block",
                                                   "I": M + "iron_block", "W": B + "rdd_wire"}, B + "rdd_magnet_tower")
shaped("rdd_ring_frame", ["IBI", "B B"], {"I": M + "iron_ingot", "B": M + "iron_bars"}, B + "rdd_ring_frame", 4)
shaped("rdd_monitor", ["SSS", "SGS", "SCS"], {"S": M + "smooth_sandstone", "G": M + "tinted_glass", "C": M + "redstone"}, B + "rdd_monitor")
shaped("rdd_keyboard", ["BBB", "SCS"], {"B": M + "stone_button", "S": M + "smooth_sandstone_slab", "C": M + "redstone"}, B + "rdd_keyboard")
shaped("blank_cassette", ["DID", "SKS"], {"D": M + "black_dye", "I": M + "iron_nugget", "S": M + "string", "K": M + "dried_kelp"}, B + "blank_cassette", 2, "misc")
shaped("walkman", ["IBI", "IKI", "ICI"], {"I": M + "iron_ingot", "B": M + "stone_button", "K": M + "redstone", "C": M + "copper_ingot"}, B + "walkman", 1, "misc")
shaped("boombox", ["BIB", "NRN", "III"], {"B": M + "iron_bars", "I": M + "iron_ingot", "N": M + "note_block", "R": M + "redstone"}, B + "boombox", 1, "misc")
# the old pipe cable can't be made any more (the floor wiring replaces it; any already built still counts)
for t in (1, 2, 3):
    p = RD + f"rdd_cable_{t}.json"
    if os.path.exists(p):
        os.remove(p)

# ----------------------------------------------------------------------------- sounds

src = open("tools/make_level1_sounds2.py").read()
exec(src[:src.index("# ---- the wall fittings")])
r = np.random.default_rng(77)


def noise(n):
    return r.standard_normal(n)


t = t_(0.35)                                                             # a tape pushed in: a plastic clack, the mechanism's thunk
x = bp(noise(len(t)), 1500, 6000) * np.exp(-t * 90) + (np.sin(2 * np.pi * 140 * t) * np.exp(-np.maximum(t - 0.12, 0) * 40) * (t > 0.12)) * 0.8
save("item", "cassette_insert", x, 0.8)
t = t_(0.4)                                                              # the eject: a spring's twang, the tape popping up
x = np.sin(2 * np.pi * (900 - 600 * t) * t) * np.exp(-t * 25) * 0.5 + bp(noise(len(t)), 2000, 8000) * np.exp(-t * 60)
save("item", "cassette_eject", x, 0.8)
t = t_(1.0)                                                              # the drive burning: a motor's whir and the tape's hiss
x = (np.sin(2 * np.pi * 220 * t) * 0.3 + np.sin(2 * np.pi * 440 * t) * 0.15) * (0.8 + 0.2 * np.sin(2 * np.pi * 9 * t)) + bp(noise(len(t)), 3000, 9000) * 0.3
save("block", "computer_burn", x * np.minimum(1, np.minimum(t, t[-1] - t) / 0.08), 0.5)
t = t_(0.6)                                                              # done: two beeps
x = np.sign(np.sin(2 * np.pi * 1320 * t)) * ((t < 0.12) | ((t > 0.22) & (t < 0.34))) * 0.4
save("block", "computer_burn_done", bp(x, 400, 6000), 0.6)
t = t_(0.12)
save("item", "walkman_click", bp(noise(len(t)), 2500, 9000) * np.exp(-t * 120) + np.sin(2 * np.pi * 2200 * t) * np.exp(-t * 200) * 0.4, 0.7)

SJ = R + "sounds.json"
sj = json.load(open(SJ))
for key, path, sub in (("item.backrooms.cassette.insert", "backrooms:item/cassette_insert", "cassette.insert"),
                       ("item.backrooms.cassette.eject", "backrooms:item/cassette_eject", "cassette.eject"),
                       ("block.backrooms.computer.burn", "backrooms:block/computer_burn", "computer.burn"),
                       ("block.backrooms.computer.burn_done", "backrooms:block/computer_burn_done", "computer.burn_done"),
                       ("item.backrooms.walkman.click", "backrooms:item/walkman_click", "walkman.click")):
    sj[key] = {"subtitle": "subtitles.backrooms." + sub, "sounds": [path]}
sj["music.backrooms.tape"] = {"subtitle": "subtitles.backrooms.tape", "sounds": [{"name": "fabric-sound-api-v1:empty", "stream": True}]}
json.dump(sj, open(SJ, "w"), indent=1)
print("done")
