#!/usr/bin/env python3
"""The blocks of the Dreamworld's eleven rarer places (27 Dec 2026), and the texture of its train and balloons.

    PYTHONPATH=tools python3 tools/make_dream_places.py

Runs make_dream_remodel.py first (it borrows its brushes), then draws what's new. All drawn here, 16 pixels a block.
"""
from make_dream_remodel import *            # noqa: F401,F403  (draws the first eight places' blocks too: the same every time)
from make_dream_remodel import json, np, w, R, T, B, LANG, lang


def turned(name, title, tex=None):
    """A cube laid four ways so that it doesn't repeat."""
    cube(name, title, tex)
    w(R + f"blockstates/{name}.json", {"variants": {"": [{"model": B + name}, {"model": B + name, "y": 90}, {"model": B + name, "y": 180}, {"model": B + name, "y": 270}]}})


def bright(name, title, emit):
    """A cube that shines a little by itself, evenly."""
    m = {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": {"particle": B + name, "a": B + name}, "elements": [el(0, 0, 0, 16, 16, 16, "a", emit=emit)]}
    m["elements"][0]["shade_direction_override"] = "up"
    for side, f in m["elements"][0]["faces"].items():
        f["cullface"] = side
    w(R + f"models/block/{name}.json", m)
    w(R + f"blockstates/{name}.json", {"variants": {"": {"model": B + name}}})
    item(name, title)


# ================================================================ the beach
save("dream_sand", pal("dream_sand", [(236, 230, 216), (241, 236, 224), (245, 241, 231), (248, 245, 238)], 2))
turned("dream_sand", "White Sand")
for n, t, body, line in (("dream_door_blue", "Blue Front Door", (56, 112, 186), (34, 76, 140)), ("dream_door_yellow", "Yellow Front Door", (238, 192, 64), (190, 142, 34)),
                         ("dream_door_green", "Green Front Door", (74, 146, 104), (44, 102, 70)), ("dream_door_pink", "Pink Front Door", (226, 142, 168), (184, 98, 126))):
    doors(n, t, body, line, False)
a = blank()
yy, xx = np.mgrid[0:16, 0:16]
a[..., :3] = np.array((255, 250, 234)) - (np.abs(xx - 7.5) / 7.5)[..., None] * np.array((4, 8, 20))
save("dream_doorlight", a)
decor("dream_doorlight", "Light Behind a Door", {"a": "dream_doorlight", "b": "dream_plaster"}, [
    el(0, 0, .5, 16, 16, 2, "b", skip=("north",)), el(0, 0, 0, 16, 16, .5, "a", emit=15, skip=("south",))], ao=False)
model("dream_door_post", {"a": "dream_plaster"}, [el(0, 0, 0, 4, 16, 4, "a")])
model("dream_door_post_left", {"a": "dream_plaster"}, [el(12, 0, 0, 16, 16, 4, "a")])
w(R + "blockstates/dream_door_post.json", {"variants": {f"facing={f}": {"model": B + "dream_door_post" + ("_left" if f == "west" else "")} for f in ("north", "south", "east", "west")}})
item("dream_door_post", "Door Post")
decor("dream_door_lintel", "Door Lintel", {"a": "dream_plaster"}, [el(-4, 0, 0, 20, 4, 4, "a")])

# ================================================================ the sunken meadow
WET = [(92, 140, 60), (106, 158, 68), (122, 176, 78), (80, 124, 54)]


r = rng("dream_shallows")
a = smooth("dream_shallows", (112, 192, 230), 4, 124)
n = wrapnoise(r, 2)
a[n > .74] = (206, 238, 248, 150)                              # light on the ripples
a[n < .2, 3] = 100
save("dream_shallows", a)
TOP = {"from": [0, 9, 0], "to": [16, 9, 16], "shade_direction_override": "up", "faces": {"up": {"texture": "#w", "uv": [0, 0, 16, 16]}, "down": {"texture": "#w", "uv": [0, 0, 16, 16]}}}


def sunk(name, title, paint, h):
    """A plant standing in knee-deep water, and the water."""
    plant(name, paint, title, h)
    m = json.load(open(R + f"models/block/{name}.json"))
    m["textures"]["w"] = B + "dream_shallows"
    m["elements"].append(TOP)
    w(R + f"models/block/{name}.json", m)
    v = [{"model": B + name} | ({"y": y} if y else {}) for y in (0, 90, 180, 270)]
    w(R + f"blockstates/{name}.json", {"variants": {f"facing={f}": v for f in ("north", "south", "east", "west")}})


model("dream_shallows", {"w": "dream_shallows"}, [TOP], ao=False)
w(R + "blockstates/dream_shallows.json", {"variants": {f"facing={f}": {"model": B + "dream_shallows"} for f in ("north", "south", "east", "west")}})
flat("dream_shallows", "Clear Shallows", "dream_shallows")
sunk("dream_sunk_grass", "Drowned Grass", lambda a, r: blades(a, r, 22, 6, 13, WET, .5), 13)
sunk("dream_sunk_yellow", "Drowned Yellow Flowers", lambda a, r: (blades(a, r, 12, 4, 8, WET, .5), heads(a, r, ((4, 5), (11, 3), (8, 9)), [(250, 214, 70), (255, 232, 118)], 1, (98, 146, 60))), 14)
sunk("dream_sunk_pink", "Drowned Pink Flowers", lambda a, r: (blades(a, r, 12, 4, 8, WET, .5), heads(a, r, ((5, 3), (12, 6)), [(240, 140, 178), (250, 178, 204), (228, 116, 160)], 2, (98, 146, 60))), 14)

# ================================================================ the balloons
CLOTH = {"red": (212, 66, 58), "yellow": (244, 196, 70), "blue": (92, 168, 218), "white": (244, 241, 234)}
for k, c in CLOTH.items():
    a = smooth(f"dream_balloon_{k}", c, 2.5)
    a[:, 0, :3] *= .93                                   # seams, up and across
    a[15, :, :3] *= .95
    save(f"dream_balloon_{k}", a)
    cube(f"dream_balloon_{k}", k.capitalize() + " Balloon Cloth")
r = rng("dream_wicker")
a = blank()
for y in range(16):
    for x in range(16):
        over = ((x // 2) + (y // 2)) % 2
        a[y, x, :3] = np.array((176, 128, 72) if over else (144, 100, 52)) * (1.06 if y % 2 == 0 else .9) + r.normal(0, 4)
save("dream_wicker", a)
cube("dream_wicker", "Wicker")
r = rng("dream_rope")
a = blank()
for y in range(16):
    for x in range(16):
        a[y, x, :3] = np.array([(204, 184, 142), (184, 162, 120), (164, 142, 102)][(x + y) % 3]) + r.normal(0, 4)
save("dream_rope", a)
decor("dream_rope", "White Rope", {"a": "dream_rope"}, [el(7.3, 0, 7.3, 8.7, 16, 8.7, "a")], turn=False)

# ================================================================ the hallway in the sky
C0, C1, C2 = (134, 44, 52), (152, 54, 60), (206, 164, 92)
r = rng("dream_carpet")
a = blank()
for y in range(16):
    for x in range(16):
        d = abs((x + .5) % 16 - 8) + abs((y + .5) % 16 - 8)
        c = C2 if 5.4 < d < 6.6 or d < 1.2 else C1 if d < 5.4 else C0
        a[y, x, :3] = np.array(c, float) + r.normal(0, 4)
save("dream_carpet", a)
cube("dream_carpet", "Hotel Carpet")
a = smooth("dream_wallpaper", (238, 226, 198), 1.5)
for x in (0, 1, 8, 9):
    a[:, x, :3] = np.array((226, 210, 174))
for y, x in ((4, 5), (3, 5), (5, 5), (4, 4), (4, 6), (12, 13), (11, 13), (13, 13), (12, 12), (12, 14)):
    a[y, x, :3] = (206, 178, 126)
save("dream_wallpaper", a)
cube("dream_wallpaper", "Hotel Wallpaper")
a = smooth("dream_wainscot", (240, 239, 235), 1.5)
a[0:2, :, :3] = (250, 249, 246)
a[2, :, :3] = (206, 204, 198)
a[4:13, [2, 13], :3] = a[[4, 12], 2:14, :3] = (212, 210, 204)
a[14:, :, :3] = (226, 224, 219)
save("dream_wainscot", a)
cube("dream_wainscot", "White Wainscot")

# ================================================================ the painted sky indoors
r = rng("dream_sky_paint")
a = smooth("dream_sky_paint", (122, 182, 232), 2)
for _ in range(10):                                      # brush marks, long and faint
    y, x, n = r.integers(0, 16), r.integers(0, 16), r.integers(4, 10)
    a[y, (x + np.arange(n)) % 16, :3] += r.choice((-5, 6))
save("dream_sky_paint", a)
bright("dream_sky_paint", "Painted Sky", 11)
a = smooth("dream_cloud_paint", (240, 245, 250), 2)
for _ in range(9):
    y, x, n = r.integers(0, 16), r.integers(0, 16), r.integers(4, 10)
    a[y, (x + np.arange(n)) % 16, :3] -= r.choice((3, 7))
save("dream_cloud_paint", a)
bright("dream_cloud_paint", "Painted Cloud", 11)

save("dream_ceiling", smooth("dream_ceiling", (240, 241, 243), 1.2))
bright("dream_ceiling", "Bright Ceiling", 13)

# ================================================================ the glasshouse
r = rng("dream_glass_mist")
n = wrapnoise(r, 3)
a = blank()
a[..., :3] = (236, 244, 242)
a[..., 3] = 92 + n * 78
for x, y0, ln in ((4, 3, 7), (11, 6, 8), (7, 11, 4)):     # where drops have run down
    a[y0:y0 + ln, x, 3] = 48
a[0] = a[:, 0] = (246, 247, 247, 255)
save("dream_glass_mist", a)
cube("dream_glass_mist", "Misted Glass")

# ================================================================ the classroom
save("dream_class_floor", boards("dream_class_floor", [(206, 168, 112), (214, 178, 122), (198, 160, 104), (222, 186, 130)], (166, 128, 78)))
cube("dream_class_floor", "Classroom Floor")
save("dream_plaster_cream", smooth("dream_plaster_cream", (246, 236, 210)))
cube("dream_plaster_cream", "Cream Wall")
r = rng("dream_chalkboard")
a = smooth("dream_chalkboard", (52, 88, 74), 2)
a[..., :3] += (wrapnoise(r, 3)[..., None] - .4) * 22       # wiped, never quite clean
save("dream_chalkboard", a)
cube("dream_chalkboard", "Chalkboard")
save("dream_birch", boards("dream_birch", [(226, 204, 160), (232, 212, 170), (220, 196, 150)], (198, 172, 126), 2, False))
save("dream_chair_blue", smooth("dream_chair_blue", (96, 160, 206), 3))
decor("dream_cubby", "Classroom Shelf", {"a": "dream_birch", "b": "dream_balloon_blue", "c": "dream_balloon_yellow", "d": "dream_balloon_red"}, [
    el(0, 0, 14, 16, 16, 16, "a"), el(0, 0, 4, 1, 16, 14, "a"), el(15, 0, 4, 16, 16, 14, "a"), el(1, 0, 4, 15, 1, 14, "a"), el(1, 15, 4, 15, 16, 14, "a"), el(1, 7.5, 4, 15, 8.5, 14, "a"),
    el(2, 1, 7, 4, 6, 13, "b"), el(4, 1, 7, 5.5, 6.5, 13, "c"), el(9, 1, 6, 14, 5, 13, "d"), el(9.5, 8.5, 7, 11, 14, 13, "d"), el(11, 8.5, 7, 13, 13.5, 13, "b"), el(2, 8.5, 6, 7, 11, 13, "c")])
decor("dream_desk", "School Desk", {"a": "dream_birch", "m": "dream_lamp_metal"}, [
    el(0, 10.5, 2, 16, 12, 14, "a"), el(1, 7.5, 3, 15, 10.5, 13, "a"), *[el(x, 0, z, x + 1.2, 7.5, z + 1.2, "m") for x in (1.2, 13.6) for z in (3.2, 11.6)]])
decor("dream_chair", "School Chair", {"a": "dream_chair_blue", "m": "dream_lamp_metal"}, [
    el(3, 7, 3, 13, 8, 12, "a"), el(3, 11, 12, 13, 16, 13, "a"), *[el(x, 0, z, x + 1, 7, z + 1, "m") for x in (3.4, 11.6) for z in (3.4, 11)], el(3.6, 7, 12.6, 4.6, 12, 13.4, "m"), el(11.4, 7, 12.6, 12.4, 12, 13.4, "m")])
STAR = ["......#......", "......#......", ".....###.....", ".....###.....", "#############", ".###########.", "..#########..", "...#######...", "...#######...", "..####.####..", "..##.....##.."]
for k, c in (("yellow", (250, 208, 74)), ("blue", (128, 192, 232))):
    a = blank(0)
    a[0:2, 8] = (222, 214, 198, 255)
    for y, row in enumerate(STAR):
        for x, q in enumerate(row):
            if q == "#":
                a[y + 2, x + 2] = (*[min(255, v * (1.05 if x < 6 else .92 if x > 6 else 1)) for v in c], 255)
    save(f"dream_stars_{k}", a)
    s = {"texture": "#a", "uv": [0, 0, 16, 16]}
    decor(f"dream_stars_{k}", f"{k.capitalize()} Paper Star", {"a": f"dream_stars_{k}"}, [
        {"from": [3, 4, 8], "to": [13, 16, 8], "shade_direction_override": "up", "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": g}, "faces": {"north": s, "south": s}} for g in (22.5, -45)], turn=False, ao=False)

# ================================================================ the railway
save("dream_sleeper", smooth("dream_sleeper", (196, 176, 140), 5))
save("dream_rail", smooth("dream_rail", (150, 158, 170), 4))
for part, x0 in (("left", 8), ("mid", None), ("right", 9)):
    els = [el(0, 0, 2, 16, 1, 6, "s"), el(0, 0, 10, 16, 1, 14, "s")]
    if x0 is not None:
        els.append(el(x0 - 1, 1, 0, x0, 2.7, 16, "r"))
    model("dream_rails" + ("" if part == "mid" else "_" + part), {"s": "dream_sleeper", "r": "dream_rail"}, els)
# (one block that knows which side of the track it is: facing west the left rail, facing east the right one, else only sleepers)
w(R + "blockstates/dream_rails.json", {"variants": {"facing=north": {"model": B + "dream_rails"}, "facing=south": {"model": B + "dream_rails"},
                                                    "facing=west": {"model": B + "dream_rails_left"}, "facing=east": {"model": B + "dream_rails_right"}}})
item("dream_rails", "Cloud Railway Track", B + "dream_rails_left")

# ================================================================ the moon and its garden
MOONS = {"dream_moon": [(236, 236, 228), (242, 242, 235), (247, 247, 241), (251, 251, 247)], "dream_moon_dark": [(206, 210, 212), (214, 217, 218), (221, 224, 224), (228, 230, 229)]}
for (n, c), t, e in zip(MOONS.items(), ("Moonstone", "Dark Moonstone"), (13, 12)):
    save(n, pal(n, c, 2))
    bright(n, t, e)
save("dream_moon_turf", pal("dream_moon_turf", [(210, 218, 214), (220, 227, 222), (229, 234, 229), (238, 242, 238)], 1))
turned("dream_moon_turf", "White Turf")
save("dream_white_leaves", leafy("dream_white_leaves", [(196, 206, 206), (212, 221, 219), (227, 233, 231), (240, 244, 242), (250, 251, 250)], .14))
bright("dream_white_leaves", "White Leaves", 7)
m = json.load(open(R + "models/block/dream_white_leaves.json"))
del m["elements"][0]["shade_direction_override"]              # (still darker underneath, so that a tree looks round)
w(R + "models/block/dream_white_leaves.json", m)
ICE = [(196, 210, 202), (212, 223, 215), (226, 234, 228)]
plant("dream_moonflower", lambda a, r: (blades(a, r, 7, 4, 7, ICE), heads(a, r, ((5, 4), (11, 7)), [(252, 252, 246), (244, 244, 255), (255, 250, 226)], 2, (188, 206, 196)), dot(a, 5, 4, (250, 224, 130)),
                                        dot(a, 11, 7, (250, 224, 130))), "Moonflower", 15)
plant("dream_white_grass", lambda a, r: blades(a, r, 18, 5, 11, ICE), "White Grass", 12)

# ================================================================ the train and the loose balloons: 8 x 2 squares (DreamRideRenderers names them)
flame = blank()
for y in range(16):
    flame[y, :, :3] = np.array((255, 236, 150)) * (y / 15) + np.array((255, 158, 60)) * (1 - y / 15)
from PIL import Image as _I
read = lambda n: np.array(_I.open(T + n + ".png").convert("RGBA"), float)
squares = [read("dream_balloon_red"), read("dream_balloon_yellow"), read("dream_balloon_blue"), read("dream_balloon_white"), read("dream_wicker"), read("dream_rope"), flame, read("dream_lamp_metal"),
           read("dream_plaster_cream"), smooth("ride_green", (92, 150, 112)), read("dream_seat"), read("dream_class_floor"), smooth("ride_wheel", (58, 60, 68), 4), smooth("ride_lamp", (255, 248, 220), 1),
           smooth("ride_roof", (70, 122, 176), 2), smooth("ride_brass", (214, 172, 84), 5)]
sheet = np.concatenate([np.concatenate(squares[:8], 1), np.concatenate(squares[8:], 1)], 0)
_I.fromarray(np.clip(sheet, 0, 255).astype(np.uint8)).save(R + "textures/entity/dream_ride.png")

for n in ("dream_train", "dream_balloon"):
    lang[f"entity.backrooms.{n}"] = {"dream_train": "Cloud Train", "dream_balloon": "Balloon"}[n]
import glob
for f in glob.glob(R + "models/block/dream_*.json"):
    m = json.load(open(f))
    hit = [e for e in m.get("elements", []) if e.pop("shade", True) is False]
    for e in hit:
        e["shade_direction_override"] = "up"
    if hit:
        w(f, m)
w(LANG, lang)
print("dream places assets written")
