#!/usr/bin/env python3
"""The camps' items as little 3D models, in the same style as the rest (tools/make_item_models.py):

  * Rope (a coil), Fairy Lights (a coil of wire and coloured bulbs, twinkling), Duct Tape (a roll),
    an Empty Can, Ball Bearings (a little heap, glinting);
  * the Headlamp (a strap and a lamp), the Road Flare (a red stick with a striker cap), a Bottle Bomb (a
    bottle of bolts with a rag stuffed in the neck), the Slingshot (a forked stick and a rubber band);
  * the weapons: the Nail Plank, the Taped Spear (a kitchen knife taped to a broom handle), the Rebar
    Club (rebar with a tape grip and a lump of concrete still on it), the Machete, the Hatchet, the Pipe
    Wrench. All original designs.

    python3 tools/make_camp_items.py
"""
import json
import math

import numpy as np

src = open("tools/make_item_models.py").read()
exec(src[:src.index("\nfor fn in (")])                                       # the helpers, not the items


def c(S, key, col, amt=12, edge=0.15):
    return S.cell(key, solid(col, amt, edge))


def rope():
    S = Sheet("rope_3d")
    r1 = S.cell("rope", lambda f, rng: (lambda a, y, x: (a.__setitem__(((x + y) % 4 < 1.5), [150, 112, 60, 255]), a)[1])(solid((198, 156, 90), 14)(f, rng), *grid()))
    S.save()
    el = []
    for k in range(10):                                                     # a coil: a ring of short segments, stacked
        a = k / 10 * 2 * math.pi
        x, z = 8 + 4.5 * math.cos(a), 8 + 4.5 * math.sin(a)
        for lay in range(3):
            el.append(box((x - 1.2, lay * 1.3, z - 1.2), (x + 1.2, lay * 1.3 + 1.4, z + 1.2), r1))
    el.append(box((11, 0, 11), (15, 1.2, 12.2), r1, rot("y", 22.5, [13, 0.6, 11.6])))     # the loose end
    item_def("rope", model("rope", S, el, display(4, 12, "flat")))


def fairy():
    S = Sheet("fairy_light_string_3d", frames=8, frametime=4)
    wire = c(S, "wire", (40, 70, 40), 8)
    cols = [(255, 220, 150), (255, 90, 80), (120, 255, 120), (110, 160, 255)]
    bulbs = []
    for i, col in enumerate(cols):
        def d(f, rng, col=col, i=i):
            b = 0.55 + 0.45 * (0.5 + 0.5 * math.sin((f / 8 + i / 4) * 2 * math.pi))
            return fill(tuple(v * b for v in col))
        bulbs.append(S.cell(f"bulb{i}", d))
    S.save()
    el = []
    for k in range(12):
        a = k / 12 * 2 * math.pi
        x, z = 8 + 4.5 * math.cos(a), 8 + 4.5 * math.sin(a)
        el.append(box((x - 0.6, 0, z - 0.6), (x + 0.6, 0.8, z + 0.6), wire))
        if k % 2 == 0:
            el.append(box((x - 0.8, 0.8, z - 0.8), (x + 0.8, 2.6, z + 0.8), bulbs[(k // 2) % 4], light=15))
    item_def("fairy_light_string", model("fairy_light_string", S, el, display(3, 12, "flat")))


def duct_tape():
    S = Sheet("duct_tape_3d")
    tape = S.cell("tape", lambda f, rng: (lambda a, y, x: (a.__setitem__((x % 3 < 1), [160, 164, 168, 255]), a)[1])(solid((182, 186, 190), 8)(f, rng), *grid()))
    core = c(S, "core", (150, 120, 80), 10)
    hole = c(S, "hole", (30, 30, 30), 4)
    S.save()
    el = [box((3, 0, 3), (13, 4, 13), {"north": tape, "south": tape, "east": tape, "west": tape, "up": tape, "down": tape}),
          box((5.5, 0, 5.5), (10.5, 4.05, 10.5), {"up": hole, "down": hole}), box((5, 0, 5), (11, 4.02, 5.6), core),
          box((12.9, 0.5, 6), (13.4, 3.5, 12), tape)]
    item_def("duct_tape", model("duct_tape", S, el, display(4, 10, "flat")))


def empty_can():
    S = Sheet("empty_can_3d")
    lab = S.cell("label", lambda f, rng: (lambda a, y, x: (a.__setitem__(np.abs(y - 7.5) > 5, [190, 192, 196, 255]), a)[1])(solid((210, 120, 60), 8)(f, rng), *grid()))
    tin = c(S, "tin", (196, 198, 202), 14)
    inside = c(S, "inside", (90, 92, 96), 6)
    S.save()
    el = [box((5, 0, 5), (11, 9, 11), {"north": lab, "south": lab, "east": lab, "west": lab, "down": tin, "up": inside}),
          box((5, 9, 5), (11, 9.6, 5.6), tin), box((5, 9, 10.4), (11, 9.6, 11), tin), box((5, 9, 5), (5.6, 9.6, 11), tin), box((10.4, 9, 5), (11, 9.6, 11), tin),
          box((6, 9.6, 6), (10, 13, 6.5), tin, rot("x", -22.5, [8, 9.6, 6]))]                 # the lid, bent up
    item_def("empty_can", model("empty_can", S, el, display(13, 6)))


def ball_bearings():
    S = Sheet("ball_bearings_3d", frames=8, frametime=3)

    def steel(f, rng):
        a = solid((170, 174, 180), 10, 0.3)(f, rng)
        y, x = grid()
        g = np.hypot(x - 5 - f * 0.4, y - 5) < 2.2
        a[g, :3] = 245
        return a
    st = S.cell("steel", steel)
    S.save()
    el = []
    pts = [(6, 0, 6), (9, 0, 7), (7.5, 0, 9.5), (10.5, 0, 10), (5, 0, 10), (8, 1.8, 8)]
    for x, y, z in pts:
        el.append(box((x - 1.2, y, z - 1.2), (x + 1.2, y + 2.4, z + 1.2), st))
    item_def("ball_bearings", model("ball_bearings", S, el, display(4, 8, "flat")))


def headlamp():
    S = Sheet("headlamp_3d", frames=8, frametime=4)
    strap = S.cell("strap", lambda f, rng: (lambda a, y, x: (a.__setitem__((y % 4 < 1), [40, 40, 44, 255]), a)[1])(solid((210, 60, 40), 8)(f, rng), *grid()))
    shell = c(S, "shell", (50, 52, 56), 6)
    lens = S.cell("lens", lambda f, rng: fill((255, 250, 210)))
    S.save()
    el = [box((3, 3, 3), (13, 5, 3.8), strap), box((3, 3, 12.2), (13, 5, 13), strap), box((3, 3, 3), (3.8, 5, 13), strap), box((12.2, 3, 3), (13, 5, 13), strap),
          box((6, 2, 1.5), (10, 6, 3.2), shell), box((6.6, 2.6, 1.3), (9.4, 5.4, 1.5), lens, light=15)]
    item_def("headlamp", model("headlamp", S, el, display(6, 12)))


def road_flare():
    S = Sheet("road_flare_3d")
    red = c(S, "red", (200, 32, 26), 8)
    cap = c(S, "cap", (40, 40, 44), 6)
    strike = c(S, "strike", (90, 70, 60), 10)
    S.save()
    el = [box((7, 0, 7), (9, 13, 9), red), box((6.8, 13, 6.8), (9.2, 16, 9.2), cap), box((7.2, 15.9, 7.2), (8.8, 16.1, 8.8), strike),
          box((6.9, 3, 6.9), (9.1, 4, 9.1), cap)]
    item_def("road_flare", model("road_flare", S, el, display(16, 3, "stick")))


def bottle_bomb():
    S = Sheet("bottle_bomb_3d", frames=8, frametime=3)
    gl = S.cell("glass", glass((150, 190, 150), 120))
    bolts = c(S, "bolts", (120, 122, 128), 30, 0.3)
    rag = S.cell("rag", lambda f, rng: (lambda a: (a.__setitem__((slice(None), slice(None), slice(0, 3)), a[..., :3] * (0.9 + 0.1 * math.sin(f / 8 * 2 * math.pi))), a)[1])(solid((214, 200, 170), 20)(f, rng)))
    tape_ = c(S, "tape", (178, 182, 186), 8)
    S.save()
    el = [box((5, 0, 5), (11, 8, 11), {"north": gl, "south": gl, "east": gl, "west": gl, "down": gl, "up": gl}),
          box((5.6, 0.2, 5.6), (10.4, 5.5, 10.4), bolts), box((6.5, 8, 6.5), (9.5, 9, 9.5), gl), box((7, 9, 7), (9, 12, 9), gl),
          box((6.8, 11, 6.8), (9.2, 14, 9.2), rag), box((7.3, 14, 7.6), (8.5, 16, 8.4), rag, rot("z", 22.5, [8, 14, 8])),
          box((4.9, 3, 4.9), (11.1, 4.5, 11.1), tape_)]
    item_def("bottle_bomb", model("bottle_bomb", S, el, display(16, 6)))


def slingshot():
    S = Sheet("slingshot_3d")
    wood = c(S, "wood", (150, 110, 66), 14)
    band = c(S, "band", (190, 60, 40), 6)
    grip = c(S, "grip", (40, 40, 44), 6)
    pouch = c(S, "pouch", (120, 86, 50), 8)
    S.save()
    el = [box((7, 0, 7), (9, 7, 9), grip), box((7, 7, 7), (9, 9, 9), wood),
          box((5, 8, 7.2), (7, 15, 8.8), wood, rot("z", 22.5, [6, 8, 8])), box((9, 8, 7.2), (11, 15, 8.8), wood, rot("z", -22.5, [10, 8, 8])),
          box((3.6, 13.5, 7.7), (12.4, 14.1, 8.3), band), box((6.8, 13, 7.4), (9.2, 14.6, 8.6), pouch)]
    item_def("slingshot", model("slingshot", S, el, display(16, 9, "stick")))


def nail_plank():
    S = Sheet("nail_plank_3d")
    wood = c(S, "wood", (176, 140, 92), 14)
    end = c(S, "end", (130, 96, 60), 10)
    nail = c(S, "nail", (120, 120, 126), 8, 0.3)
    tape_ = c(S, "tape", (178, 182, 186), 8)
    S.save()
    el = [box((6.5, 0, 7), (9.5, 16, 9), {"north": wood, "south": wood, "east": wood, "west": wood, "up": end, "down": end}),
          box((6.3, 0.5, 6.8), (9.7, 5, 9.2), tape_)]
    for k, yy in enumerate((8, 10.5, 13, 15)):
        side = 1 if k % 2 == 0 else -1
        x0 = 9.5 if side > 0 else 4
        el.append(box((x0, yy, 7.7), (x0 + 2.5, yy + 0.5, 8.3), nail))
    item_def("nail_plank", model("nail_plank", S, el, display(16, 6, "stick")))


def taped_spear():
    S = Sheet("taped_spear_3d")
    pole = c(S, "pole", (196, 170, 110), 10)
    blade = c(S, "blade", (210, 214, 220), 14, 0.3)
    tape_ = c(S, "tape", (178, 182, 186), 8)
    handle = c(S, "handle", (30, 30, 32), 6)
    S.save()
    el = [box((7.4, -8, 7.4), (8.6, 10, 8.6), pole), box((7, 9, 7), (9, 13, 9), tape_), box((7.3, 10, 7.5), (8.7, 14, 8.5), handle),
          box((7.2, 14, 7.8), (8.8, 22, 8.2), blade), box((7.5, 22, 7.8), (8.5, 24, 8.2), blade)]
    item_def("taped_spear", model("taped_spear", S, el, display(24, 3, "stick")))


def rebar_club():
    S = Sheet("rebar_club_3d")
    rebar = S.cell("rebar", lambda f, rng: (lambda a, y, x: (a.__setitem__(((y + x * 0.5) % 3 < 1), [70, 50, 40, 255]), a)[1])(solid((120, 84, 62), 12)(f, rng), *grid()))
    conc = c(S, "concrete", (160, 160, 156), 20)
    tape_ = c(S, "tape", (40, 40, 44), 6)
    S.save()
    el = [box((7.3, 0, 7.3), (8.7, 16, 8.7), rebar), box((7, 0, 7), (9, 6, 9), tape_),
          box((5.5, 11, 5.5), (10.5, 16, 10.5), conc), box((6, 16, 6.5), (9.5, 17.5, 10), conc)]
    item_def("rebar_club", model("rebar_club", S, el, display(17, 5, "stick")))


def machete():
    S = Sheet("machete_3d")
    blade = c(S, "blade", (200, 204, 210), 12, 0.3)
    edge = c(S, "edge", (236, 238, 240), 6)
    grip = c(S, "grip", (40, 32, 28), 6)
    rivet = c(S, "rivet", (180, 160, 100), 6)
    S.save()
    el = [box((7.2, 0, 7.6), (8.8, 5, 8.4), grip), box((7.6, 1.5, 7.55), (8.4, 2.3, 8.45), rivet), box((7.6, 3.2, 7.55), (8.4, 4, 8.45), rivet),
          box((6.4, 5, 7.8), (9.2, 15, 8.2), blade), box((6.2, 5, 7.85), (6.5, 15, 8.15), edge), box((6.8, 15, 7.8), (9.2, 16.5, 8.2), blade, rot("z", 22.5, [8, 15, 8]))]
    item_def("machete", model("machete", S, el, display(16, 4, "stick")))


def hatchet():
    S = Sheet("hatchet_3d")
    handle = c(S, "handle", (176, 132, 80), 12)
    head = c(S, "head", (110, 114, 120), 12, 0.3)
    edge = c(S, "edge", (220, 222, 226), 6)
    S.save()
    el = [box((7.3, 0, 7.3), (8.7, 14, 8.7), handle), box((4, 11, 7.2), (10, 15, 8.8), head), box((3.6, 10.5, 7.4), (4.2, 15.5, 8.6), edge),
          box((10, 12, 7.4), (11.5, 14, 8.6), head)]
    item_def("hatchet", model("hatchet", S, el, display(15, 8, "stick")))


def pipe_wrench():
    S = Sheet("pipe_wrench_3d")
    red = c(S, "red", (170, 40, 34), 10)
    steel = c(S, "steel", (150, 154, 160), 12, 0.3)
    teeth = c(S, "teeth", (90, 92, 96), 6)
    S.save()
    el = [box((7, 0, 7.2), (9, 11, 8.8), red), box((6.5, 11, 7), (9.5, 14, 9), steel), box((9.5, 12, 7.2), (12.5, 13.5, 8.8), steel),
          box((6.5, 14, 7.2), (12.5, 15.5, 8.8), steel), box((9.5, 13.5, 7.4), (12.5, 14, 8.6), teeth), box((7.6, 9, 9), (8.4, 11, 9.4), steel)]
    item_def("pipe_wrench", model("pipe_wrench", S, el, display(16, 6, "stick")))


for fn in (rope, fairy, duct_tape, empty_can, ball_bearings, headlamp, road_flare, bottle_bomb, slingshot,
           nail_plank, taped_spear, rebar_club, machete, hatchet, pipe_wrench):
    fn()
    print("made", fn.__name__)

L = R + "lang/en_us.json"
lang = json.load(open(L))
lang.update({"item.backrooms.rope": "Rope", "item.backrooms.fairy_light_string": "Fairy Lights", "item.backrooms.duct_tape": "Duct Tape",
             "item.backrooms.empty_can": "Empty Can", "item.backrooms.ball_bearings": "Ball Bearings", "item.backrooms.headlamp": "Headlamp",
             "item.backrooms.road_flare": "Road Flare", "item.backrooms.bottle_bomb": "Bottle Bomb", "item.backrooms.slingshot": "Slingshot",
             "item.backrooms.nail_plank": "Nail Plank", "item.backrooms.taped_spear": "Taped Spear", "item.backrooms.rebar_club": "Rebar Club",
             "item.backrooms.machete": "Machete", "item.backrooms.hatchet": "Hatchet", "item.backrooms.pipe_wrench": "Pipe Wrench",
             "entity.backrooms.camp_thrown": "Thrown Thing"})
w(L, lang)

# recipes: rope from cloth; fairy lights need found bulbs, so they're found only; a few makeshift weapons
D = "src/main/resources/data/backrooms/recipe/"
w(D + "rope.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": ["backrooms:camp_cloth_thin_slab"], "result": {"id": "backrooms:rope", "count": 2}})
w(D + "nail_plank.json", {"type": "minecraft:crafting_shaped", "category": "equipment", "pattern": ["B", "P", "P"],
                         "key": {"B": "backrooms:ball_bearings", "P": "backrooms:camp_pallet_slab"}, "result": {"id": "backrooms:nail_plank", "count": 1}})
w(D + "taped_spear.json", {"type": "minecraft:crafting_shaped", "category": "equipment", "pattern": ["  K", " T ", "P  "],
                          "key": {"K": "backrooms:machete", "T": "backrooms:duct_tape", "P": "backrooms:camp_lashed_pole"}, "result": {"id": "backrooms:taped_spear", "count": 1}})
w(D + "bottle_bomb.json", {"type": "minecraft:crafting_shapeless", "category": "equipment",
                          "ingredients": ["minecraft:glass_bottle", "backrooms:ball_bearings", "backrooms:duct_tape", "backrooms:camp_cloth_thin_slab"],
                          "result": {"id": "backrooms:bottle_bomb", "count": 1}})
w(D + "patchwork.json", {"type": "minecraft:crafting_shapeless", "category": "building",
                        "ingredients": ["backrooms:duct_tape", "backrooms:camp_cloth", "backrooms:camp_tarp", "backrooms:camp_carpet_scrap"],
                        "result": {"id": "backrooms:camp_patchwork", "count": 4}})
print("recipes")
