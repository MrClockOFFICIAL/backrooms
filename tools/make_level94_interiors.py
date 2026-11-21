#!/usr/bin/env python3
"""Level 94's insides: the fixtures of the little houses (kitchens, parlours, bedrooms, bathrooms),
of the cellars dug into the hills, and of the floating castle's rooms; and the rope ladder that
hangs from the castle down to the ground. All of it in the same soft, hand-made look as the town.

    python3 tools/make_level94_interiors.py
"""
import json

import numpy as np
from PIL import Image, ImageDraw

from modelkit import R, ROT, Sheet, box, fill, grain, grid, model, scaled_display, shade_edges, soft_noise, solid, w

lang = json.load(open(R + "lang/en_us.json"))
T = Sheet("l94_interior", grid=8, px=32)


def c(key, col, **kw):
    return T.cell(key, solid(col, kw.get("amt", 16), kw.get("edge", 0.15), felt=kw.get("felt", 0.22), spots=kw.get("spots")))


enamel = c("enamel", (236, 234, 222), amt=8, edge=0.2, felt=0.08)
mint = c("mint", (176, 214, 196), amt=8, edge=0.2, felt=0.1)
chrome = c("chrome", (206, 210, 214), amt=22, edge=0.25, felt=0.05)
black = c("black", (34, 32, 32))
wood = c("wood", (132, 88, 56))
dark = c("darkwood", (84, 54, 36))
brick = T.cell("brick", lambda f, rng, p: (lambda a, y, x: (a.__setitem__(((y % 8 >= 7) | (((x + ((y // 8) % 2) * 8) % 16) < 1), slice(0, 3)), (190, 182, 166)), a)[1])(
    solid((156, 84, 64), 20, 0.1)(f, rng, p), *grid(p)))


def fire(f, rng, p):
    y, x = grid(p)
    a = fill((40, 20, 10), p)
    n = soft_noise(np.random.default_rng(f + 3), p, 3)
    flame = (y > p * 0.35 + n * p * 0.3)
    a[flame, :3] = np.stack([np.full((p, p), 255), 120 + 120 * (y / p), 30 + 0 * y], -1)[flame]
    a[y > p * 0.85, :3] = (90, 50, 30)
    return a


T.frames = 1
fire_c = T.cell("fire", fire)
water = c("water", (170, 200, 214), amt=8, felt=0.05)
quilt = T.cell("quilt", lambda f, rng, p: (lambda a, y, x: (a.__setitem__((((x // 8) + (y // 8)) % 2 == 0, slice(0, 3)), (214, 120, 120)), a)[1])(
    solid((236, 222, 190), 10, 0.15, felt=0.35)(f, rng, p), *grid(p)))
pillow = c("pillow", (246, 244, 236), felt=0.2)


def books(f, rng, p):
    y, x = grid(p)
    a = fill((84, 54, 36), p)
    cols = [(150, 40, 40), (40, 80, 120), (60, 110, 60), (170, 140, 60), (110, 60, 110), (200, 190, 160)]
    for row in range(3):
        y0 = row * p / 3 + 2
        xx = 1
        r2 = np.random.default_rng(row * 7 + 1)
        while xx < p - 2:
            wd = 2 + r2.integers(0, 3)
            h = p / 3 - 4 - r2.integers(0, 3)
            col = cols[r2.integers(0, len(cols))]
            m = (x >= xx) & (x < xx + wd) & (y >= y0 + (p / 3 - 3 - h)) & (y < y0 + p / 3 - 3)
            a[m, :3] = col
            xx += wd + 0.5
        a[np.abs(y - (row + 1) * p / 3 + 1.5) < 1.2, :3] = (110, 72, 46)
    return shade_edges(a, 0.15, p)


book_c = T.cell("books", books)
keys = T.cell("piano_keys", lambda f, rng, p: (lambda a, y, x: (a.__setitem__((((x % 4) < 1) | ((y < p * 0.55) & ((x % 8) > 4)), slice(0, 3)), (20, 20, 20)), a)[1])(
    solid((240, 236, 222), 6, 0.1)(f, rng, p), *grid(p)))


def clock_face(f, rng, p):
    y, x = grid(p)
    a = fill((92, 60, 38), p)
    r = np.hypot(x - p / 2, y - p / 2)
    a[r < p * 0.42, :3] = (240, 232, 210)
    for k in range(12):
        th = k / 12 * 2 * np.pi
        a[np.hypot(x - p / 2 - np.sin(th) * p * 0.34, y - p / 2 + np.cos(th) * p * 0.34) < 1.1, :3] = 40
    a[(np.abs(x - p / 2) < 0.8) & (y > p * 0.22) & (y < p / 2), :3] = 30
    a[(np.abs(y - p / 2) < 0.8) & (x > p / 2) & (x < p * 0.7), :3] = 30
    return a


clock_c = T.cell("clock", clock_face)


def painting(f, rng, p):
    """A little painted landscape: round green hills under a blue sky, a white house, a sun. Made up, of course."""
    y, x = grid(p)
    a = fill((150, 190, 230), p)
    hills = y > p * 0.55 + 4 * np.sin(x / 4)
    a[hills, :3] = (104, 158, 72)
    a[(np.abs(x - p * 0.62) < 3) & (y > p * 0.48) & (y < p * 0.62), :3] = (240, 236, 220)
    a[np.hypot(x - p * 0.25, y - p * 0.25) < 3, :3] = (250, 220, 110)
    a[(x < 2) | (x > p - 3) | (y < 2) | (y > p - 3), :3] = (180, 140, 60)
    a[..., :3] += grain(rng, 14, p)
    return a


paint_c = T.cell("painting", painting)
rug_c = T.cell("rug", lambda f, rng, p: (lambda a, y, x: (a.__setitem__(((np.minimum.reduce([x, y, p - 1 - x, p - 1 - y]) % 6) < 2, slice(0, 3)), (214, 180, 110)), a)[1])(
    solid((150, 60, 52), 12, 0.05, felt=0.45)(f, rng, p), *grid(p)))
red_c = c("red_carpet", (160, 30, 34), felt=0.45)
gold = c("gold", (214, 178, 80), amt=20, edge=0.25, felt=0.05)
iron = c("iron", (150, 154, 160), amt=20, edge=0.25, felt=0.05)
stone_c = c("stone", (220, 216, 206))


def tapestry(f, rng, p):
    y, x = grid(p)
    a = fill((120, 30, 40), p)
    a[..., :3] += grain(rng, 14, p)
    a[(np.abs(x - p / 2) + np.abs(y - p * 0.45)) < p * 0.22, :3] = (214, 178, 80)       # a gold diamond
    a[(np.abs(x - p / 2) + np.abs(y - p * 0.45)) < p * 0.12, :3] = (240, 236, 220)
    a[(y > p - 4) & ((x % 4) < 2), :3] = (214, 178, 80)                                  # a fringe
    return a


tap_c = T.cell("tapestry", tapestry)
rope = c("rope", (176, 140, 90), amt=24, felt=0.4)
barrel = T.cell("barrel", lambda f, rng, p: (lambda a, y, x: (a.__setitem__(((np.abs(y - p * 0.2) < 1.5) | (np.abs(y - p * 0.8) < 1.5), slice(0, 3)), (70, 70, 74)), a)[1])(
    solid((140, 96, 58), 18, 0.15, felt=0.3)(f, rng, p), *grid(p)))


def jars(f, rng, p):
    y, x = grid(p)
    a = fill((84, 54, 36), p)
    cols = [(220, 120, 60), (170, 40, 60), (110, 150, 60), (230, 200, 90)]
    for row in range(2):
        for k in range(4):
            cx, cy = 4 + k * 8, row * p / 2 + p / 4
            m = (np.abs(x - cx) < 3) & (np.abs(y - cy) < 5)
            a[m, :3] = cols[(k + row) % 4]
            a[m & (y < cy - 3), :3] = (200, 200, 196)
        a[np.abs(y - (row + 1) * p / 2 + 1) < 1.2, :3] = (110, 72, 46)
    return a


jar_c = T.cell("jars", jars)
glow = T.cell("glow", lambda f, rng, p: fill((255, 226, 150), p))
lampshade = c("shade", (236, 214, 170), felt=0.3)
T.save()


def blk(name, title, els, scale=0.8, extra_states=None):
    m = model(name, T, els)
    v = {}
    for f, y in ROT.items():
        d = {"model": m}
        if y:
            d["y"] = y
        v[f"facing={f}"] = d
    w(R + f"blockstates/{name}.json", {"variants": v})
    w(R + f"models/item/{name}.json", {"parent": m, "display": scaled_display(scale)})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    lang[f"block.backrooms.{name}"] = title


legs4 = lambda mat, h, x0=2, x1=13: [box((x, 0, z), (x + 1.5, h, z + 1.5), mat) for x, z in ((x0, x0), (x1, x0), (x0, x1), (x1, x1))]

# --- the kitchen
blk("l94_stove", "Enamel Range", [
    box((1, 0, 2), (15, 14, 15), {"north": enamel, "south": enamel, "east": enamel, "west": enamel, "up": black, "down": enamel}),
    box((3, 2, 1.5), (13, 9, 2), chrome), box((4, 10.5, 1.5), (12, 11.5, 2), chrome),
    box((2, 14, 12.5), (14, 20, 15), enamel), box((3, 18, 12.25), (13, 19, 12.5), chrome)]
    + [box((x, 14, z), (x + 3, 14.4, z + 3), black) for x, z in ((3, 4), (10, 4), (3, 8.5), (10, 8.5))])
blk("l94_sink_counter", "Kitchen Sink", [
    box((0, 0, 2), (16, 14, 16), {"north": mint, "south": mint, "east": mint, "west": mint, "up": enamel, "down": mint}),
    box((3, 13, 4), (13, 14.2, 12), water), box((2, 14, 3), (14, 14.5, 4), enamel),
    box((7.25, 14, 12.5), (8.75, 19, 14), chrome), box((7.25, 17.5, 9.5), (8.75, 19, 14), chrome),
    box((3, 4, 1.5), (7.5, 11, 2), enamel), box((8.5, 4, 1.5), (13, 11, 2), enamel)])
blk("l94_cupboard", "Kitchen Hutch", [
    box((1, 0, 4), (15, 12, 15), mint), box((1.5, 12, 4.5), (14.5, 14, 14.5), mint),
    box((1, 14, 11), (15, 28, 15), {"north": book_c, "south": mint, "east": mint, "west": mint, "up": mint, "down": mint}),
    box((0.5, 28, 10.5), (15.5, 29, 15.5), mint), box((6.5, 6, 3.5), (9.5, 7, 4), chrome)], 0.5)
# --- the parlour
blk("l94_fireplace", "Brick Fireplace", [
    box((0, 0, 10), (16, 16, 16), {"north": brick, "south": brick, "east": brick, "west": brick, "up": brick, "down": brick}),
    box((-2, 0, 8), (18, 2, 16), brick), box((-1, 16, 9), (17, 17.5, 16), wood),
    box((3, 2, 9.9), (13, 10, 10), {"north": fire_c}, light=13), box((4, 2, 11), (12, 3.5, 13), dark)], 0.6)
blk("l94_piano", "Upright Piano", [
    box((0, 0, 7), (16, 20, 15), dark), box((0.5, 9, 3), (15.5, 10, 7), {"up": keys, "north": dark, "south": dark, "east": dark, "west": dark, "down": dark}),
    box((0, 0, 4), (1, 9, 7), dark), box((15, 0, 4), (16, 9, 7), dark), box((2, 11, 6.5), (14, 16, 7), wood)], 0.6)
blk("l94_bookshelf", "Bookcase", [
    box((1, 0, 9), (15, 30, 15), {"north": book_c, "south": wood, "east": wood, "west": wood, "up": wood, "down": wood}),
    box((0.5, 30, 8.5), (15.5, 31, 15.5), wood)], 0.5)
blk("l94_wall_clock", "Wall Clock", [box((3, 2, 14), (13, 14, 16), {"north": clock_c, "south": dark, "east": dark, "west": dark, "up": dark, "down": dark}),
                                     box((7, -6, 15), (9, 2, 15.6), gold)])
blk("l94_picture", "Painted Picture", [box((2, 3, 15), (14, 13, 16), {"north": paint_c, "south": dark, "east": gold, "west": gold, "up": gold, "down": gold})])
blk("l94_rug", "Braided Rug", [box((-2, 0, -2), (18, 0.6, 18), {"up": rug_c, "down": rug_c, "north": rug_c, "south": rug_c, "east": rug_c, "west": rug_c})], 0.6)
blk("l94_ceiling_lamp", "Ceiling Lamp", [box((7.5, 10, 7.5), (8.5, 16, 8.5), chrome),
                                         box((4, 6, 4), (12, 10, 12), lampshade), box((5.5, 5, 5.5), (10.5, 6, 10.5), glow, light=15)])
# --- the bedroom
blk("l94_bed", "Quilted Bed", [
    box((1, 3, 0), (15, 7, 30), {"up": quilt, "north": quilt, "south": quilt, "east": quilt, "west": quilt, "down": wood}),
    box((2, 7, 24), (14, 9, 29), pillow), box((0.5, 0, 29.5), (15.5, 14, 31), dark), box((0.5, 0, -0.5), (15.5, 10, 1), dark)]
    + [box((x, 0, z), (x + 1.5, 3, z + 1.5), dark) for x, z in ((1, 1), (13.5, 1), (1, 28), (13.5, 28))], 0.4)
blk("l94_dresser", "Chest of Drawers", [
    box((1, 0, 5), (15, 14, 15), {"north": book_c if False else wood, "south": wood, "east": wood, "west": wood, "up": wood, "down": wood}),
    box((0.5, 14, 4.5), (15.5, 15, 15.5), dark)]
    + [box((6.5, y, 4.5), (9.5, y + 1, 5), gold) for y in (2.5, 6.5, 10.5)]
    + [box((1.5, y, 4.7), (14.5, y + 0.4, 5), dark) for y in (4.5, 8.5, 12.5)])
blk("l94_nightstand", "Nightstand", [box((3, 0, 3), (13, 9, 13), wood), box((2.5, 9, 2.5), (13.5, 10, 13.5), dark),
                                    box((6.5, 10, 6.5), (9.5, 11, 9.5), chrome), box((7.5, 11, 7.5), (8.5, 15, 8.5), chrome),
                                    box((5, 15, 5), (11, 19, 11), lampshade), box((6, 14.5, 6), (10, 15, 10), glow, light=12)])
# --- the bathroom
blk("l94_bathtub", "Clawfoot Tub", [
    box((1, 2, 0), (15, 9, 28), {"north": enamel, "south": enamel, "east": enamel, "west": enamel, "up": water, "down": enamel}),
    box((2, 8.5, 1), (14, 9.2, 27), water),
    box((7, 9, 26), (9, 13, 27.5), chrome)]
    + [box((x, 0, z), (x + 2, 2, z + 2), gold) for x, z in ((1.5, 1), (12.5, 1), (1.5, 25), (12.5, 25))], 0.4)
blk("l94_pedestal_sink", "Pedestal Sink", [box((6, 0, 7), (10, 10, 11), enamel), box((3, 10, 5), (13, 13, 14), enamel),
                                          box((4, 12.5, 6), (12, 13.1, 13), water), box((7.5, 13, 12.5), (8.5, 16, 13.5), chrome),
                                          box((4, 14, 14.5), (12, 24, 15.5), chrome)])
blk("l94_toilet", "Toilet", [box((5, 0, 4), (11, 7, 11), enamel), box((4, 7, 3), (12, 8, 11), enamel),
                            box((4, 7, 11), (12, 16, 15), enamel), box((11.5, 13, 11.5), (13, 14, 12.5), chrome)])
# --- the hill cellars
blk("l94_barrel", "Cellar Barrel", [box((2, 0, 2), (14, 14, 14), {"north": barrel, "south": barrel, "east": barrel, "west": barrel, "up": wood, "down": wood})])
blk("l94_preserves_shelf", "Shelf of Preserves", [box((1, 0, 8), (15, 22, 15), {"north": jar_c, "south": wood, "east": wood, "west": wood, "up": wood, "down": wood})], 0.6)
blk("l94_workbench", "Workbench", [box((0, 11, 1), (16, 13, 15), wood)] + legs4(dark, 11, 1, 13) + [
    box((2, 13, 3), (6, 14, 8), iron), box((9, 13, 5), (14, 13.8, 7), iron), box((11, 13, 9), (12, 14.5, 14), dark)])
blk("l94_lantern", "Hanging Lantern", [box((7.5, 12, 7.5), (8.5, 16, 8.5), iron), box((5, 4, 5), (11, 12, 11), {"north": glow, "south": glow, "east": glow, "west": glow,
                                                                                                            "up": iron, "down": iron}, light=14),
                                       box((4.5, 11.5, 4.5), (11.5, 12.5, 11.5), iron)])
# --- the castle
blk("l94_throne", "Throne", [box((1, 0, 1), (15, 7, 15), red_c), box((1, 7, 12), (15, 30, 15), gold), box((3, 10, 11.5), (13, 26, 12), red_c),
                             box((0, 7, 2), (2, 12, 14), gold), box((14, 7, 2), (16, 12, 14), gold),
                             box((2, 30, 12.5), (4, 32, 14.5), gold), box((12, 30, 12.5), (14, 32, 14.5), gold)], 0.5)
blk("l94_banquet_table", "Banquet Table", [box((0, 11, -16), (16, 12.5, 32), {"up": red_c, "down": wood, "north": wood, "south": wood, "east": red_c, "west": red_c})]
    + [box((x, 0, z), (x + 2, 11, z + 2), dark) for x, z in ((1, -15), (13, -15), (1, 29), (13, 29), (1, 7), (13, 7))]
    + [box((7, 12.5, z), (9, 15, z + 2), gold) for z in (-10, 0, 10, 20)], 0.3)
blk("l94_candelabra", "Candelabra", [box((6, 0, 6), (10, 1, 10), gold), box((7.5, 1, 7.5), (8.5, 14, 8.5), gold), box((3, 13, 7.5), (13, 14, 8.5), gold)]
    + [box((x, 14, 7.25), (x + 1.5, 18, 8.75), enamel) for x in (3, 7.25, 11.5)]
    + [box((x + 0.4, 18, 7.6), (x + 1.1, 19.5, 8.4), glow, light=14) for x in (3, 7.25, 11.5)], 0.6)
blk("l94_tapestry", "Tapestry", [box((1, -10, 15.2), (15, 14, 16), {"north": tap_c, "south": tap_c, "east": tap_c, "west": tap_c}),
                                  box((0, 14, 14.8), (16, 15, 16), gold)])
blk("l94_suit_of_armor", "Suit of Armour", [
    box((5, 0, 6), (7.5, 12, 10), iron), box((8.5, 0, 6), (11, 12, 10), iron), box((4, 12, 5), (12, 22, 11), iron),
    box((1.5, 13, 6.5), (4, 22, 9.5), iron), box((12, 13, 6.5), (14.5, 22, 9.5), iron), box((5, 22, 5), (11, 29, 11), iron),
    box((6, 25, 4.8), (10, 26, 5), black), box((7.5, 29, 6), (8.5, 32, 10), red_c), box((14.5, 0, 7.5), (15.5, 30, 8.5), dark),
    box((13.5, 26, 7.5), (16, 30, 8.5), iron)], 0.5)
blk("l94_weapon_rack", "Weapon Rack", [box((0, 0, 13), (16, 2, 16), dark), box((0, 14, 13), (16, 16, 16), dark),
                                       box((0, 0, 14), (1, 22, 15), dark), box((15, 0, 14), (16, 22, 15), dark)]
    + [box((x, 1, 13.5), (x + 1, 20, 14.5), wood) for x in (3, 7.5, 12)] + [box((x - 1, 18, 12.5), (x + 2, 23, 13.5), iron) for x in (3, 7.5, 12)], 0.6)
blk("l94_coffer", "Castle Coffer", [box((1, 0, 3), (15, 9, 13), {"north": wood, "south": wood, "east": wood, "west": wood, "up": red_c, "down": wood}),
                                    box((1, 9, 3), (15, 12, 13), red_c), box((0.5, 0, 2.5), (1.5, 12, 13.5), gold), box((14.5, 0, 2.5), (15.5, 12, 13.5), gold),
                                    box((7, 6, 2.5), (9, 9, 3), gold)])
# --- the rope ladder down from the castle
m = model("l94_rope_ladder", T, [box((2, 0, 7.5), (3, 16, 8.5), rope), box((13, 0, 7.5), (14, 16, 8.5), rope)]
          + [box((2, y, 7.6), (14, y + 1, 8.4), wood) for y in (2, 7, 12)])
w(R + "blockstates/l94_rope_ladder.json", {"variants": {f"facing={f}": dict({"model": m}, **({"y": y} if y else {})) for f, y in ROT.items()}})
w(R + "models/item/l94_rope_ladder.json", {"parent": m, "display": scaled_display(0.8)})
w(R + "items/l94_rope_ladder.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/l94_rope_ladder"}})
lang["block.backrooms.l94_rope_ladder"] = "Rope Ladder"
w(R + "lang/en_us.json", lang)
print("interiors done")
