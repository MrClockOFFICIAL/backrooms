#!/usr/bin/env python3
"""The poolrooms dimension's blocks (1.12): more tiles (cream, mint, a brown-and-beige checker, glowing
white "sunlit" tile, glowing blue underwater tile, rough grotto tile, mid-blue cathedral tile, an atrium
wall of lit balcony windows), the slides (four colours of moulded plastic, and the slide's mouth), drains
(one down to the level below, and the deep drain out of the old pools under Level 0), a pool ladder, a
manhole, and the pool fittings: grab rails, deck chairs, a lifeguard's chair, mushroom and rock fountains,
hot-tub jets, pool balls, lifebuoys, depth markers, showers, drinking fountains, hand dryers, first-aid
boxes, PA speakers, pool clocks, skimmer nets, towel hooks and pump panels. All original designs.

    python3 tools/make_pools2.py
"""
import json
import math
import sys

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, "tools")
from make_texture import periodic_noise  # noqa: E402
from modelkit import R, ROT, Sheet, box, fill, grain, grid, model, scaled_display, solid, w  # noqa: E402

OUT = R + "textures/block/"
rng = np.random.default_rng(1212)
lang = json.load(open(R + "lang/en_us.json"))


def save(name, img):
    Image.fromarray(np.clip(img, 0, 255).round().astype(np.uint8), "RGB" if img.shape[2] == 3 else "RGBA").save(OUT + name + ".png", optimize=True)


def tiles(n=256, per=8, base=(236, 238, 230), grout=(150, 156, 150), jitter=5, gloss=0.06, colors=None):
    t = n // per
    img = np.zeros((n, n, 3))
    yy, xx = np.mgrid[0:t, 0:t]
    for i in range(per):
        for j in range(per):
            b = colors[(i + j) % len(colors)] if colors else base
            tint = np.asarray(b, float) * (1 + rng.normal(0, jitter / 255))
            hl = np.exp(-(((xx - t * 0.32) / (t * 0.45)) ** 2 + ((yy - t * 0.28) / (t * 0.45)) ** 2)) * gloss
            edge = np.clip(np.minimum(np.minimum(xx, yy), np.minimum(t - 1 - xx, t - 1 - yy)) / 3, 0, 1)
            img[i * t:(i + 1) * t, j * t:(j + 1) * t] = tint * ((1 + hl) * (0.94 + 0.06 * edge))[..., None]
    g = max(2, n // 170)
    for k in range(per):
        img[k * t:k * t + g, :] = grout
        img[:, k * t:k * t + g] = grout
    return img * (1 + periodic_noise(rng, (n, n), 1.2) * 0.012)[..., None]


def cube(name, title):
    w(R + f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{name}"}})
    w(R + f"blockstates/{name}.json", {"variants": {"": {"model": f"backrooms:block/{name}"}}})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/{name}"}})
    lang[f"block.backrooms.{name}"] = title


# ------------------------------------------------------------------ tiles
save("pr_tile_cream", tiles(base=(232, 214, 180), grout=(176, 156, 124)))
save("pr_tile_mint", tiles(base=(200, 228, 210), grout=(140, 168, 150)))
save("pr_checker", tiles(per=4, colors=[(122, 86, 58), (214, 196, 160)], grout=(70, 56, 40), gloss=0.1))
save("pr_tile_glow", tiles(base=(255, 252, 238), grout=(226, 222, 206), gloss=0.0, jitter=2))
save("pr_blue_glow", tiles(base=(90, 200, 255), grout=(50, 140, 210), gloss=0.0, jitter=3))
save("pr_tile_blue", tiles(base=(46, 88, 160), grout=(24, 46, 96), gloss=0.15))
g = tiles(base=(30, 48, 90), grout=(14, 24, 50), jitter=10)
n = g.shape[0]
rough = periodic_noise(rng, (n, n), 10)
save("pr_grotto", g * (0.75 + 0.5 * rough)[..., None])
b = tiles(base=(236, 238, 230))
yy, xx = np.mgrid[0:n, 0:n]
win = (np.abs(xx - n / 2) < n * 0.3) & (yy > n * 0.15) & (yy < n * 0.7)
b[win] = (255, 236, 180)
b[(np.abs(xx - n / 2) < n * 0.34) & (np.abs(yy - n * 0.72) < n * 0.03)] = (120, 124, 130)       # a balcony rail's line
save("pr_balcony_light", b)
for name, title in (("pr_tile_cream", "Cream Pool Tile"), ("pr_tile_mint", "Mint Pool Tile"), ("pr_checker", "Checkered Pool Floor"),
                    ("pr_tile_glow", "Sunlit Tile"), ("pr_blue_glow", "Underwater Light Tile"), ("pr_tile_blue", "Blue Pool Tile"),
                    ("pr_grotto", "Grotto Tile"), ("pr_balcony_light", "Lit Balcony Window")):
    cube(name, title)
for k, col in (("red", (214, 52, 44)), ("yellow", (240, 196, 40)), ("blue", (40, 110, 220)), ("green", (60, 180, 90))):
    a = np.ones((64, 64, 3)) * np.array(col, float)
    a += (rng.random((64, 64, 1)) - 0.5) * 8
    a[:, :, :] *= (0.9 + 0.1 * np.cos(np.linspace(0, 2 * np.pi, 64)))[None, :, None]               # moulded, a highlight down it
    save(f"pr_slide_{k}", a)
    cube(f"pr_slide_{k}", f"Water Slide ({k.title()})")

# ------------------------------------------------------------------ shaped things
S = Sheet("pools", grid=8, px=32)


def c(key, col, amt=8, edge=0.15):
    return S.cell(key, solid(col, amt, edge, felt=0.02))


steel = c("steel", (196, 200, 206), 12, 0.25)
white = c("white", (240, 240, 234), 4)
tile = c("tile", (232, 234, 226), 6)
red = c("red", (210, 50, 44))
redd = c("red_dark", (150, 30, 26))
blue = c("blue", (50, 110, 210))
yellow = c("yellow", (240, 200, 50))
green = c("green", (60, 170, 90))
black = c("black", (30, 30, 32), 4)
grey = c("grey", (140, 144, 150), 8)
wood = c("wood", (176, 130, 84), 14)
stripe = S.cell("stripe", lambda f, rng, p: (lambda y, x: (lambda a: (a.__setitem__((x // 4) % 2 == 0, [40, 120, 200, 255]), a)[1])(solid((240, 240, 236), 4, 0.1)(f, rng, p)))(*grid(p)))
stone = c("stone", (120, 118, 112), 26, 0.2)
water = S.cell("water", lambda f, rng, p: (lambda a: (a.__setitem__((slice(None), slice(None), 3), 180), a)[1])(solid((90, 170, 220), 8, 0.0)(f, rng, p)))
dots = S.cell("dots", lambda f, rng, p: (lambda y, x: (lambda a: (a.__setitem__(((x - 8) ** 2 + (y - 8) ** 2 < 14) | ((x - 22) ** 2 + (y - 12) ** 2 < 18) | ((x - 14) ** 2 + (y - 24) ** 2 < 12), [250, 250, 244, 255]), a)[1])(solid((206, 40, 36), 8, 0.1)(f, rng, p)))(*grid(p)))
stem = c("stem", (236, 228, 206), 6)


def grate_tex(f, rng, p):
    y, x = grid(p)
    a = solid((150, 156, 160), 8, 0.2)(f, rng, p)
    a[((x % 6) < 3) & (x > 3) & (x < p - 4) & (y > 3) & (y < p - 4), :3] = (20, 24, 30)
    return a


grate = S.cell("grate", grate_tex)


def deep_tex(f, rng, p):
    y, x = grid(p)
    a = solid((30, 34, 44), 6, 0.2)(f, rng, p)
    r = np.hypot(x - p / 2, y - p / 2)
    ang = np.arctan2(y - p / 2, x - p / 2)
    a[(np.sin(ang * 6 + r * 0.6) > 0.3) & (r < p * 0.45), :3] = (6, 8, 14)
    return a


deep = S.cell("deep", deep_tex)


def drawn(key, draw):
    def d(f, rng, p):
        im = Image.new("RGBA", (p * 4, p * 4), (0, 0, 0, 0))
        draw(ImageDraw.Draw(im), p * 4)
        return np.asarray(im.resize((p, p), Image.LANCZOS), float)
    return S.cell(key, d)


def buoy(d, s):
    d.ellipse((s * 0.04, s * 0.04, s * 0.96, s * 0.96), fill=(236, 60, 44, 255))
    for k in range(4):
        a0 = k * 90 + 20
        d.pieslice((s * 0.04, s * 0.04, s * 0.96, s * 0.96), a0, a0 + 45, fill=(250, 250, 246, 255))
    d.ellipse((s * 0.3, s * 0.3, s * 0.7, s * 0.7), fill=(0, 0, 0, 0))


lifebuoy = drawn("lifebuoy", buoy)


def depth(txt):
    def d(dr, s):
        dr.rectangle((0, 0, s, s), fill=(240, 240, 236, 255))
        dr.rectangle((s * 0.06, s * 0.06, s * 0.94, s * 0.94), outline=(30, 90, 170, 255), width=int(s * 0.04))
        for k, ch in enumerate(txt):                                            # chunky digits, drawn as bars
            x0 = s * (0.14 + k * 0.22)
            segs = {"0": "abcdef", "1": "bc", "2": "abged", "3": "abgcd", "4": "fgbc", ".": "p", "9": "abcfgd"}[ch]
            S7 = {"a": (0.0, 0.0, 1, 0.12), "b": (0.85, 0.0, 1, 0.5), "c": (0.85, 0.5, 1, 1), "d": (0, 0.88, 1, 1), "e": (0, 0.5, 0.15, 1), "f": (0, 0, 0.15, 0.5),
                  "g": (0, 0.44, 1, 0.56), "p": (0.35, 0.85, 0.6, 1)}
            for sg in segs:
                a, b_, cc, dd = S7[sg]
                dr.rectangle((x0 + a * s * 0.16, s * (0.25 + b_ * 0.4), x0 + cc * s * 0.16, s * (0.25 + dd * 0.4)), fill=(30, 90, 170, 255))
        for k in range(3):                                                      # waves under the number
            y = s * (0.76 + k * 0.0)
            dr.arc((s * (0.12 + k * 0.26), y - s * 0.05, s * (0.38 + k * 0.26), y + s * 0.05), 180, 360, fill=(30, 90, 170, 255), width=int(s * 0.03))
    return d


depth_low = drawn("depth_low", depth("0.9"))
depth_high = drawn("depth_high", depth("3.0"))


def clockd(d, s):
    d.ellipse((0, 0, s, s), fill=(250, 250, 246, 255), outline=(30, 90, 170, 255), width=int(s * 0.07))
    for k in range(12):
        a = k / 12 * 2 * math.pi
        d.line((s / 2 + math.sin(a) * s * 0.33, s / 2 - math.cos(a) * s * 0.33, s / 2 + math.sin(a) * s * 0.4, s / 2 - math.cos(a) * s * 0.4), fill=(30, 30, 30, 255), width=int(s * 0.03))
    d.line((s / 2, s / 2, s / 2 - s * 0.18, s / 2 - s * 0.12), fill=(20, 20, 20, 255), width=int(s * 0.05))
    d.line((s / 2, s / 2, s / 2 + s * 0.04, s / 2 - s * 0.32), fill=(20, 20, 20, 255), width=int(s * 0.035))


pclock = drawn("clock", clockd)


def firstaid(d, s):
    d.rectangle((0, 0, s, s), fill=(240, 240, 236, 255))
    d.rectangle((s * 0.38, s * 0.2, s * 0.62, s * 0.8), fill=(40, 160, 80, 255))
    d.rectangle((s * 0.2, s * 0.38, s * 0.8, s * 0.62), fill=(40, 160, 80, 255))


aid = drawn("aid", firstaid)


def speaker(d, s):
    d.ellipse((s * 0.05, s * 0.05, s * 0.95, s * 0.95), fill=(220, 220, 214, 255))
    for r_ in (0.38, 0.28, 0.18):
        d.ellipse((s * (0.5 - r_), s * (0.5 - r_), s * (0.5 + r_), s * (0.5 + r_)), outline=(60, 60, 64, 255), width=int(s * 0.03))


spk = drawn("speaker", speaker)


def panel(d, s):
    d.rectangle((0, 0, s, s), fill=(190, 194, 200, 255))
    for k, col in enumerate(((60, 200, 90), (230, 60, 40), (240, 200, 40))):
        d.ellipse((s * (0.14 + k * 0.26), s * 0.18, s * (0.3 + k * 0.26), s * 0.34), fill=col + (255,))
    d.rectangle((s * 0.15, s * 0.5, s * 0.85, s * 0.6), fill=(40, 40, 44, 255))
    d.rectangle((s * 0.15, s * 0.7, s * 0.4, s * 0.85), fill=(40, 40, 44, 255))


pump = drawn("pump", panel)
towel = {k: c("towel_" + k, col, 14) for k, col in (("red", (210, 70, 60)), ("blue", (70, 130, 210)), ("yellow", (236, 200, 80)))}


def doorway(f, rng, p):
    """The deep doorway: a soft pale-mint glow, brighter toward the middle and the floor, with faint slow streaks like light on water."""
    y, x = np.mgrid[0:p, 0:p] / (p - 1)
    core = np.exp(-((x - 0.5) / 0.42) ** 2)
    streak = 0.5 + 0.5 * np.sin(x * 23 + np.sin(y * 7) * 2.2) * np.exp(-((x - 0.5) / 0.6) ** 2)
    v = 0.74 + 0.2 * core + 0.06 * streak + 0.06 * y
    a = np.zeros((p, p, 4))
    a[..., 0] = 205 * v + 30
    a[..., 1] = 238 * v + 12
    a[..., 2] = 226 * v + 14
    a[..., 3] = 255
    return a


doorway_cell = S.cell("deepdoor", doorway)
S.save()


def facing(name, title, els, disp=0.7, ladder=False):
    m = model(name, S, els)
    v = {}
    for f, y in ROT.items():
        d = {"model": m}
        if y:
            d["y"] = y
        v[f"facing={f}"] = d
    w(R + f"blockstates/{name}.json", {"variants": v})
    w(R + f"models/item/{name}.json", {"parent": m, "display": scaled_display(disp)})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    lang[f"block.backrooms.{name}"] = title


def plain(name, title, els, disp=0.7):
    m = model(name, S, els)
    w(R + f"blockstates/{name}.json", {"variants": {"": {"model": m}}})
    w(R + f"models/item/{name}.json", {"parent": m, "display": scaled_display(disp)})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    lang[f"block.backrooms.{name}"] = title


# grab rail (curved steel, against the wall)
facing("pr_rail", "Grab Rail", [box((2, 2, 13), (3, 14, 14), steel), box((13, 2, 13), (14, 14, 14), steel), box((2, 13, 13), (14, 14, 14), steel),
                                 box((2, 2, 14), (3, 3, 16), steel), box((13, 2, 14), (14, 3, 16), steel), box((2, 13, 14), (3, 14, 16), steel), box((13, 13, 14), (14, 14, 16), steel)])
# pool ladder (climbable): two curved steel rails and rungs
facing("pr_ladder", "Pool Ladder", [box((2, 0, 14), (3, 16, 15), steel), box((13, 0, 14), (14, 16, 15), steel)]
       + [box((3, y, 13.5), (13, y + 1, 15), steel) for y in (2, 7, 12)])
facing("pr_deck_chair", "Deck Chair", [box((2, 4, 1), (14, 5, 15), stripe, ("x", 0, [8, 4, 8]) and None), box((2, 5, 12), (14, 14, 13), stripe, {"axis": "x", "angle": -22.5, "origin": [8, 5, 12]}),
                                         box((2, 0, 2), (3, 4, 3), steel), box((13, 0, 2), (14, 4, 3), steel), box((2, 0, 13), (3, 4, 14), steel), box((13, 0, 13), (14, 4, 14), steel)])
plain("pr_mushroom_fountain", "Mushroom Fountain", [box((6, 0, 6), (10, 9, 10), stem), box((1, 9, 1), (15, 13, 15), dots), box((3, 13, 3), (13, 15, 13), dots)])
plain("pr_rock_fountain", "Rock Fountain", [box((1, 0, 2), (15, 7, 14), stone), box((3, 7, 3), (12, 12, 12), stone), box((5, 12, 5), (10, 15, 10), stone),
                                            box((6, 15, 6), (9, 15.5, 9), water)])
plain("pr_jet", "Hot Tub Jet", [box((0, 0, 0), (16, 16, 16), {"up": grate, "down": tile, "north": tile, "south": tile, "east": tile, "west": tile})])
plain("pr_drain", "Pool Drain", [box((0, 0, 0), (16, 16, 16), {"up": grate, "down": tile, "north": tile, "south": tile, "east": tile, "west": tile})])
plain("pr_deep_drain", "Deep Drain", [box((0, 0, 0), (16, 16, 16), {"up": deep, "down": black, "north": black, "south": black, "east": black, "west": black})])
facing("pr_deep_door", "Deep Doorway", [box((0, 0, 6), (16, 16, 10), doorway_cell, shade=False, light=14)])
plain("pr_manhole", "Manhole", [box((0, 0, 0), (16, 16, 16), {"up": grate, "down": black, "north": grey, "south": grey, "east": grey, "west": grey})])
plain("pr_slide_mouth", "Slide Entrance", [box((0, 0, 0), (16, 2, 16), yellow), box((0, 2, 0), (2, 10, 16), yellow), box((14, 2, 0), (16, 10, 16), yellow),
                                           box((2, 2, 2), (14, 2.2, 14), water)])
for col, cc in (("red", red), ("blue", blue)):
    plain(f"pr_ball_{col}", f"Pool Ball ({col.title()})", [box((4, 0, 4), (12, 8, 12), cc), box((3, 1, 5), (13, 7, 11), cc), box((5, 1, 3), (11, 7, 13), cc), box((5, 8, 5), (11, 8.5, 11), white)])
facing("pr_lifebuoy", "Lifebuoy", [box((1, 1, 15), (15, 15, 16), {"north": lifebuoy, "south": lifebuoy}), box((7.5, 14, 15.5), (8.5, 16, 16), grey)])
facing("pr_depth_low", "Depth Marker (0.9)", [box((2, 4, 15.5), (14, 12, 16), {"north": depth_low, "south": white, "east": white, "west": white, "up": white, "down": white})])
facing("pr_depth_high", "Depth Marker (3.0)", [box((2, 4, 15.5), (14, 12, 16), {"north": depth_high, "south": white, "east": white, "west": white, "up": white, "down": white})])
facing("pr_shower", "Shower", [box((7, 2, 15), (9, 14, 16), steel), box((7, 13, 11), (9, 14, 15), steel), box((5.5, 11, 9.5), (10.5, 13, 12.5), steel), box((7, 4, 14), (9, 6, 15), red)])
facing("pr_drinking_fountain", "Drinking Fountain", [box((3, 6, 9), (13, 11, 16), steel), box((5, 10, 10), (11, 11, 15), black), box((7.5, 11, 11), (8.5, 12, 12), steel),
                                                       box((11, 7, 8), (13, 9, 9), black)])
facing("pr_hand_dryer", "Hand Dryer", [box((3, 5, 11), (13, 13, 16), white), box((5, 5, 10), (11, 6, 12), grey), box((6, 9, 10.8), (10, 11, 11), steel)])
facing("pr_first_aid", "First Aid Box", [box((3, 3, 12), (13, 13, 16), {"north": aid, "south": white, "east": white, "west": white, "up": white, "down": white})])
facing("pr_speaker", "PA Speaker", [box((3, 3, 13), (13, 13, 16), {"north": spk, "south": grey, "east": grey, "west": grey, "up": grey, "down": grey})])
facing("pr_clock", "Pool Clock", [box((2, 2, 15), (14, 14, 16), {"north": pclock, "south": blue, "east": blue, "west": blue, "up": blue, "down": blue})])
facing("pr_skimmer", "Skimmer Net", [box((7.5, 0, 13), (8.5, 15, 14), steel, {"axis": "x", "angle": 22.5, "origin": [8, 0, 13.5]}), box((5, 13, 11), (11, 16, 14), blue, {"axis": "x", "angle": 22.5, "origin": [8, 0, 13.5]})])
facing("pr_towel_hook", "Towel Hooks", [box((1, 12, 15), (15, 13, 16), steel), box((2, 4, 14), (6, 12, 15), towel["red"]), box((6.5, 5, 14), (10.5, 12, 15), towel["blue"]),
                                         box((11, 3, 14), (15, 12, 15), towel["yellow"])])
facing("pr_pump_panel", "Pump Panel", [box((2, 2, 14), (14, 14, 16), {"north": pump, "south": grey, "east": grey, "west": grey, "up": grey, "down": grey})])
facing("pr_lifeguard_chair", "Lifeguard Chair", [box((2, 0, 2), (3, 20, 3), white), box((13, 0, 2), (14, 20, 3), white), box((2, 0, 13), (3, 20, 14), white), box((13, 0, 13), (14, 20, 14), white),
                                                   box((2, 20, 2), (14, 22, 14), red), box((2, 22, 12), (14, 30, 14), red), box((3, 6, 2.5), (13, 7, 3.5), white), box((3, 12, 2.5), (13, 13, 3.5), white)], 0.5)
# lost property: a wire basket, full (towels, a ring, goggles) and emptied
for full in (True, False):
    els = [box((2, 0, 2), (14, 1, 14), steel), box((2, 1, 2), (2.5, 9, 14), steel), box((13.5, 1, 2), (14, 9, 14), steel), box((2.5, 1, 2), (13.5, 9, 2.5), steel),
           box((2.5, 1, 13.5), (13.5, 9, 14), steel)]
    for k in range(3, 9, 2):
        els.append(box((2, k, 1.8), (14, k + 0.4, 2), steel))
    if full:
        els += [box((3, 1, 3), (13, 6, 13), towel["blue"]), box((4, 6, 4), (10, 8, 10), towel["yellow"]), box((8, 6, 7), (13, 9, 12), red), box((3, 6, 9), (7, 7.5, 12), blue)]
    model("pr_lost_property" + ("" if full else "_empty"), S, els)
w(R + "blockstates/pr_lost_property.json", {"variants": {"opened=false": {"model": "backrooms:block/pr_lost_property"}, "opened=true": {"model": "backrooms:block/pr_lost_property_empty"}}})
w(R + "models/item/pr_lost_property.json", {"parent": "backrooms:block/pr_lost_property", "display": scaled_display(0.8)})
w(R + "items/pr_lost_property.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/pr_lost_property"}})
lang["block.backrooms.pr_lost_property"] = "Lost Property Basket"
w(R + "lang/en_us.json", lang)
cl = json.load(open("src/main/resources/data/minecraft/tags/block/climbable.json"))
if "backrooms:pr_ladder" not in cl["values"]:
    cl["values"].append("backrooms:pr_ladder")
json.dump(cl, open("src/main/resources/data/minecraft/tags/block/climbable.json", "w"), indent=1)
print("pools assets done")
