#!/usr/bin/env python3
"""The clock town's things to carry (clock/TownTalk, TownBunker, TownWorks): a letter, a door key, a bag of flour, fence boards, the tower's second hand,
the three parts the bunker's ring is missing, the gaps they go in and the stand the hand lies on. All boxes, nothing flat. Deterministic.

    python3 tools/make_clock_items.py
"""
import json

import numpy as np

from modelkit import R, Sheet, box, fill, grid, model, rot, scaled_display, solid, w

NS = "backrooms:"
lang = json.load(open(R + "lang/en_us.json"))
D = "src/main/resources/data/backrooms/recipe/"


def metal(col, amt=12, rust=None):
    """Brushed metal: fine lines along it, a bright edge above and a dark one below."""
    def d(f, rng, p):
        a = fill(col, p)
        a[..., :3] += (rng.random((p, 1, 1)) - .5) * amt * 1.6 + (rng.random((p, p, 1)) - .5) * amt * .6
        a[:2, :, :3] *= 1.16
        a[-2:, :, :3] *= .74
        if rust:
            y, x = grid(p)
            n = rng.random((p // 4, p // 4)).repeat(4, 0).repeat(4, 1)
            a[..., :3] = np.where((n > .74)[..., None], np.array(rust) + (rng.random((p, p, 1)) - .5) * 20, a[..., :3])
        return a
    return d


def paper(f, rng, p):
    a = solid((232, 222, 196), 8, .06)(f, rng, p)
    y, x = grid(p)
    for r in range(3):                                                                     # an address nobody could read
        yy = int(p * (.52 + r * .12))
        n = int(p * (.34 - r * .06))
        for i in range(n):
            if rng.random() > .2:
                a[yy + int(rng.random() > .7), int(p * .34) + i, :3] = (52, 50, 78)
    a[int(p * .08):int(p * .3), int(p * .74):int(p * .92), :3] = (150, 62, 52)                 # a stamp: a dial
    a[int(p * .13):int(p * .25), int(p * .78):int(p * .88), :3] = (236, 226, 202)
    return a


def flap(f, rng, p):
    a = solid((224, 212, 184), 8, .06)(f, rng, p)
    y, x = grid(p)
    e = np.abs(np.abs(x - p / 2) * 1.1 - (p * .56 - y)) < 1.1
    a[e, :3] *= .72
    c = np.hypot(x - p / 2, y - p * .56) < p * .11
    a[c, :3] = (150, 34, 30)
    return a


def sack(label):
    def d(f, rng, p):
        a = fill((214, 198, 160), p)
        y, x = grid(p)
        a[..., :3] += (((x + y) % 2) * 7 - 3 + (rng.random((p, p)) - .5) * 12)[..., None]
        if label:
            r = np.hypot(x - p / 2, y - p * .52)
            a[(r > p * .24) & (r < p * .29), :3] = (70, 92, 122)
            for t in range(12):
                q = t * np.pi / 6
                a[int(p * .52 + np.sin(q) * p * .2), int(p / 2 + np.cos(q) * p * .2), :3] = (70, 92, 122)
            for i in range(int(p * .15)): a[int(p * .52) - i, p // 2, :3] = (70, 92, 122)
            for i in range(int(p * .1)): a[int(p * .52), p // 2 + i, :3] = (70, 92, 122)
        return a
    return d


def wood(f, rng, p):
    a = fill((176, 134, 86), p)
    y, x = grid(p)
    a[..., :3] += (np.sin(y * .9 + np.sin(x * .13) * 2.2) * 10 + (rng.random((p, p)) - .5) * 12)[..., None]
    for _ in range(2):
        cx, cy = rng.random(2) * p
        a[np.hypot((x - cx) * .6, y - cy) < p * .07, :3] = (112, 78, 46)
    return a


def display(first=(0, 0, 0), size=.62, gui=(30, 225, 0), up=2):
    d = scaled_display(size / .625)
    d["gui"] = {"rotation": list(gui), "translation": [0, 0, 0], "scale": [size * 1.35] * 3}
    d["firstperson_righthand"] = {"rotation": list(first), "translation": [0, up, 0], "scale": [size] * 3}
    d["firstperson_lefthand"] = dict(d["firstperson_righthand"])
    d["fixed"] = {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [size * 1.3] * 3}
    return d


def item(name, title, sheet, els, **k):
    m = model(name, sheet, els, display=display(**k), kind="item")
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": m}})
    lang[f"item.backrooms.{name}"] = title


# ------------------------------------------------------------------ what the residents hand you

s = Sheet("town_things", "item", 4, 32)
P, F, E = s.cell("paper", paper), s.cell("flap", flap), s.cell("edge", solid((206, 194, 164), 8, 0))
BR, BD, ST = s.cell("brass", metal((190, 148, 62))), s.cell("brass_dark", metal((126, 92, 38), 12, (92, 70, 40))), s.cell("steel", metal((112, 116, 122)))
SK, SL, FL = s.cell("sack", sack(False)), s.cell("sack_label", sack(True)), s.cell("flour", solid((244, 240, 228), 8, 0))
WD, WE, ROPE = s.cell("wood", wood), s.cell("wood_end", solid((198, 160, 110), 22, .1)), s.cell("rope", solid((170, 140, 92), 34, 0))
RED, BLUE, TAG = s.cell("red", metal((158, 36, 30), 10)), s.cell("blued", metal((44, 58, 92), 10)), s.cell("tag", solid((226, 214, 184), 8, .1))
s.save()

item("town_letter", "Somebody's letter", s, [
    box([2, 3.6, 7.6], [14, 12.2, 8.4], {"north": F, "south": P, "east": E, "west": E, "up": E, "down": E}),
    box([7, 6.6, 7.2], [9, 8.6, 7.6], RED)], gui=(12, 160, 0), first=(0, 200, 0))

ring = []
for i in range(8):                                                                             # the bow: a ring of eight pieces
    a = i * 45
    ring.append(box([7.0, 12.6, 7.5], [9.0, 13.6, 8.5], BR, rot("z", 45 if a % 90 else 0, [8, 11, 8])) if a in (0, 45) else None)
key = [box([5.8, 13, 7.5], [10.2, 14, 8.5], BR), box([5.8, 9, 7.5], [10.2, 10, 8.5], BR), box([5, 9.8, 7.5], [6, 13.2, 8.5], BR), box([10, 9.8, 7.5], [11, 13.2, 8.5], BR),
       box([7.4, 1.6, 7.4], [8.6, 9.4, 8.6], BR), box([7, 8, 7], [9, 8.8, 9], BD), box([8.4, 1.8, 7.6], [11, 3, 8.4], BR), box([8.4, 4, 7.6], [10.2, 5, 8.4], BR), box([10.2, 1.2, 7.6], [11, 3.4, 8.4], BR),
       box([4.6, 5.4, 7.9], [7, 9.8, 8.1], TAG, rot("z", -22.5, [6, 9.6, 8]))]
item("town_key", "Town door key", s, key, gui=(20, 200, -45), first=(0, 90, 0))

item("town_flour", "Bag of flour", s, [
    box([3.5, 0, 4.5], [12.5, 10, 11.5], {"north": SL, "south": SL, "east": SK, "west": SK, "up": SK, "down": SK}),
    box([3, 1, 4.1], [13, 7, 11.9], {"north": SL, "south": SL, "east": SK, "west": SK, "up": SK, "down": SK}),
    box([5, 10, 6], [11, 11.6, 10], SK), box([4.8, 11.2, 5.8], [11.2, 12, 10.2], ROPE), box([4.2, 12, 5.4], [11.8, 13.6, 10.6], {"north": SK, "south": SK, "east": SK, "west": SK, "up": FL, "down": SK})])

boards = []
for i, (y, turn) in enumerate(((0, 0), (1.6, 0), (3.2, 3), (4.8, -4))):
    for k in range(2 if i < 3 else 1):
        z = 4.2 + k * 4.2
        boards.append(box([-1 + i * .4, y, z], [17 - i * .5, y + 1.4, z + 3.8], {"up": WD, "down": WD, "north": WD, "south": WD, "east": WE, "west": WE}, rot("y", turn, [8, y, 8])))
boards += [box([3, -.2, 3.9], [4, 6.6, 12.4], ROPE), box([12, -.2, 3.9], [13, 5, 12.4], ROPE)]
item("town_boards", "Fence boards", s, boards, size=.5)

# the tower's second hand: a long red needle with a counterweight, the boss in the middle
hand = [box([7.5, 6, 7.6], [8.5, 31, 8.4], RED), box([7.2, 6, 7.7], [8.8, 18, 8.3], RED), box([7.7, 30.6, 7.7], [8.3, 32, 8.3], ST),
        box([7.3, -8, 7.6], [8.7, 6, 8.4], RED), box([5.6, -12, 7.4], [10.4, -7, 8.6], RED), box([6.4, -13.4, 7.4], [9.6, -12, 8.6], RED), box([6.4, -7, 7.4], [9.6, -5.8, 8.6], RED),
        box([6, 4, 7], [10, 8, 9], BR), box([6.6, 3.4, 7.1], [9.4, 8.6, 8.9], BR), box([5.4, 4.6, 7.1], [10.6, 7.4, 8.9], BR), box([7.2, 5.2, 6.4], [8.8, 6.8, 9.6], BD)]
item("town_second_hand", "The tower's second hand", s, hand, gui=(0, 0, -45), size=.38, first=(0, 90, 0), up=0)

# ------------------------------------------------------------------ the bunker's three missing parts

spring = []
for i in range(7):                                                                             # a flat coil wound tight: one square inside the other
    r, h = 7 - i * .95, .55
    y0, y1 = 5.6, 10.4
    spring += [box([8 - r, y0, 8 - r], [8 + r, y1, 8 - r + h], BLUE), box([8 - r, y0, 8 + r - h - .95 * .5], [8 + r, y1, 8 + r - .95 * .5], BLUE),
               box([8 - r, y0, 8 - r], [8 - r + h, y1, 8 + r - .5], BLUE), box([8 + r - h, y0, 8 - r + .95], [8 + r, y1, 8 + r - .5], BLUE)]
spring += [box([7, 4.6, 7], [9, 11.4, 9], BR), box([13.4, 6, 14], [16.2, 10, 14.6], BLUE), box([15.4, 5.4, 13.6], [16.4, 10.6, 15], BR)]
item("clock_ring_spring", "Ring mainspring", s, spring, gui=(40, 225, 0))

wheel = []
for i in range(4):
    a = i * 22.5
    wheel += [box([7.2, 1.4, 7.4], [8.8, 14.6, 8.6], BR, rot("z", a, [8, 8, 8])), box([1.4, 7.2, 7.4], [14.6, 8.8, 8.6], BR, rot("z", a, [8, 8, 8]))]
for a in (0, 22.5, 45, -22.5):
    wheel += [box([5.8, 12, 7.5], [10.2, 13.2, 8.5], BR, rot("z", a, [8, 8, 8])), box([5.8, 2.8, 7.5], [10.2, 4, 8.5], BR, rot("z", a, [8, 8, 8])),
              box([2.8, 5.8, 7.5], [4, 10.2, 8.5], BR, rot("z", a, [8, 8, 8])), box([12, 5.8, 7.5], [13.2, 10.2, 8.5], BR, rot("z", a, [8, 8, 8]))]
wheel += [box([7, 7, 6.4], [9, 9, 9.6], BD),
          box([7, 16, 8.7], [9, 19, 9.9], BLUE), box([3.6, 15.2, 8.8], [12.4, 16.6, 9.8], BLUE), box([2.8, 12.6, 8.8], [4, 16, 9.8], BLUE), box([12, 12.6, 8.8], [13.2, 16, 9.8], BLUE),
          box([4, 12.4, 8.0], [5, 13.4, 9.8], RED), box([11, 12.4, 8.0], [12, 13.4, 9.8], RED)]
item("clock_ring_escapement", "Ring escapement", s, wheel, gui=(15, 205, 0), size=.52)

bal = []
for a in (0, 22.5, 45, -22.5):
    bal += [box([5.4, 13.4, 7], [10.6, 14.8, 9], BR, rot("z", a, [8, 8, 8])), box([5.4, 1.2, 7], [10.6, 2.6, 9], BR, rot("z", a, [8, 8, 8])),
            box([1.2, 5.4, 7], [2.6, 10.6, 9], BR, rot("z", a, [8, 8, 8])), box([13.4, 5.4, 7], [14.8, 10.6, 9], BR, rot("z", a, [8, 8, 8]))]
bal += [box([2, 7.3, 7.5], [14, 8.7, 8.5], BR), box([7.2, 7.2, 4], [8.8, 8.8, 12], ST), box([-.2, 7.2, 7.2], [1.4, 8.8, 8.8], BD), box([14.6, 7.2, 7.2], [16.2, 8.8, 8.8], BD), box([7.2, 14.6, 7.2], [8.8, 16.2, 8.8], BD), box([7.2, -.2, 7.2], [8.8, 1.4, 8.8], BD)]
for i in range(3):                                                                             # its hairspring
    r = 1.8 + i * 1.1
    bal += [box([8 - r, 8 - r, 9.4], [8 + r, 8 - r + .35, 9.9], BLUE), box([8 - r, 8 + r - .35, 9.4], [8 + r, 8 + r, 9.9], BLUE), box([8 - r, 8 - r, 9.4], [8 - r + .35, 8 + r, 9.9], BLUE), box([8 + r - .35, 8 - r + .9, 9.4], [8 + r, 8 + r, 9.9], BLUE)]
item("clock_ring_balance", "Ring balance wheel", s, bal, gui=(15, 205, 0), size=.52)

# ------------------------------------------------------------------ the places they go, and the stand

b = Sheet("town_fittings", "block", 4, 32)
BR, BD, ST = b.cell("brass", metal((176, 134, 52), 14, (112, 84, 40))), b.cell("brass_dark", metal((104, 78, 34), 12, (76, 60, 38))), b.cell("steel", metal((84, 88, 94), 12))
RED, BLUE, VEL, DK = b.cell("red", metal((158, 36, 30), 10)), b.cell("blued", metal((44, 58, 92), 10)), b.cell("velvet", solid((58, 30, 44), 12, .1, felt=.4)), b.cell("hole", solid((22, 20, 18), 8, 0))
b.save()
frame = [box([0, 0, 0], [16, 2, 16], BR), box([0, 14, 0], [16, 16, 16], BR), box([0, 2, 0], [2, 14, 16], BR), box([14, 2, 0], [16, 14, 16], BR), box([2, 2, 7], [14, 14, 9], DK),
         box([0, 0, -.4], [3, 3, 0], BD), box([13, 0, -.4], [16, 3, 0], BD), box([0, 13, -.4], [3, 16, 0], BD), box([13, 13, -.4], [16, 16, 0], BD),
         box([0, 0, 16], [3, 3, 16.4], BD), box([13, 0, 16], [16, 3, 16.4], BD), box([0, 13, 16], [3, 16, 16.4], BD), box([13, 13, 16], [16, 16, 16.4], BD)]
def both(els):
    out = list(els)
    for e in els:                                                                              # the same behind
        q = json.loads(json.dumps(e))
        q["from"][2], q["to"][2] = 16 - e["to"][2], 16 - e["from"][2]
        q["faces"] = {{"north": "south", "south": "north"}.get(k, k): v for k, v in q["faces"].items()}
        out.append(q)
    return out
marks = [
    both([box([7, 7, 3], [9, 9, 7], BD), box([4, 4, 6.4], [12, 4.6, 7], BLUE), box([4, 4, 6.4], [4.6, 12, 7], BLUE), box([4, 11.4, 6.4], [10, 12, 7], BLUE)]),          # where the spring was torn off its arbor
    both([box([7.2, 7.2, 4], [8.8, 8.8, 7], ST), box([5, 11, 5.6], [11, 11.8, 7], BD), box([7.4, 11, 4.6], [8.6, 14, 7], BD)]),                                         # an axle and an empty bracket
    both([box([7.4, 7.4, 3.4], [8.6, 8.6, 7], ST), box([2, 7.2, 5.4], [5, 8.8, 7], BD), box([11, 7.2, 5.4], [14, 8.8, 7], BD), box([6.8, 6.8, 6], [9.2, 9.2, 7], RED)])]  # two jewels with nothing between them
for k, m in enumerate(marks): model(f"clock_ring_gap_{k}", b, frame + m)
w(R + "blockstates/clock_ring_gap.json", {"variants": {f"kind={k}": {"model": NS + f"block/clock_ring_gap_{k}"} for k in range(3)}})
w(R + "items/clock_ring_gap.json", {"model": {"type": "minecraft:model", "model": NS + "block/clock_ring_gap_0"}})
lang["block.backrooms.clock_ring_gap"] = "Gap in the ring"
lang["block.backrooms.clock_ring_gap.0"] = "A torn end of blued steel. A spring was wound round here."
lang["block.backrooms.clock_ring_gap.1"] = "A bare axle under an empty bracket. Something rocked here, tooth by tooth."
lang["block.backrooms.clock_ring_gap.2"] = "Two jewels with nothing between them. Something swung here."

stand = [box([1, 0, 4], [15, 1.4, 12], BR), box([1.6, 1.4, 4.6], [14.4, 2, 11.4], VEL),
         box([-14, 3.6, 7.5], [22, 4.4, 8.5], RED), box([22, 3.7, 7.7], [28, 4.3, 8.3], RED), box([-15.6, 3.4, 5.8], [-11, 4.6, 10.2], RED), box([6, 3, 6], [10, 5, 10], BR), box([7.2, 4.6, 7.2], [8.8, 5.8, 8.8], BD),
         box([2.4, 2, 6.8], [3.4, 3.7, 9.2], BR), box([12.6, 2, 6.8], [13.6, 3.7, 9.2], BR)]
model("town_second_hand_stand", b, stand)
w(R + "blockstates/town_second_hand_stand.json", {"variants": {"": {"model": NS + "block/town_second_hand_stand"}}})
w(R + "items/town_second_hand_stand.json", {"model": {"type": "minecraft:model", "model": NS + "block/town_second_hand_stand"}})
lang["block.backrooms.town_second_hand_stand"] = "Exhibit 1"

# the axle behind the Twelve, bare and with the hand on it
arbor = [box([1, 0, 1], [15, 3, 15], BD), box([3, 3, 3], [13, 5, 13], BR), box([5.6, 5, 9], [10.4, 16, 13], BD), box([6.4, 10, 1.4], [9.6, 13.2, 9.4], ST), box([5.4, 9, 6.6], [10.6, 14.2, 9], BR),
         box([4.2, 8, 13], [11.8, 15.4, 13.8], BR), box([1.6, 3, 1.6], [3, 3.8, 3], ST), box([13, 3, 1.6], [14.4, 3.8, 3], ST), box([1.6, 3, 13], [3, 3.8, 14.4], ST), box([13, 3, 13], [14.4, 3.8, 14.4], ST)]
on = arbor + [box([7.3, 11, .6], [8.7, 32, 1.4], RED), box([7.2, 0, .6], [8.8, 11, 1.4], RED), box([5.6, -3, .4], [10.4, 2, 1.6], RED), box([6, 9.6, .2], [10, 13.6, 1.8], BR)]
model("town_spindle", b, arbor)
model("town_spindle_on", b, on)
w(R + "blockstates/town_spindle.json", {"variants": {"fitted=false": {"model": NS + "block/town_spindle"}, "fitted=true": {"model": NS + "block/town_spindle_on"}}})
w(R + "items/town_spindle.json", {"model": {"type": "minecraft:model", "model": NS + "block/town_spindle"}})
lang["block.backrooms.town_spindle"] = "Bare Axle"

# a crate of parts, and the crate without them
c = Sheet("town_parts_crate", "block", 4, 32)
WD, WE, BR, BD, ST, BLUE = c.cell("wood", wood), c.cell("wood_end", solid((150, 112, 72), 22, .1)), c.cell("brass", metal((190, 148, 62))), c.cell("brass_dark", metal((126, 92, 38), 12, (92, 70, 40))), c.cell("steel", metal((112, 116, 122))), c.cell("blued", metal((44, 58, 92), 10))
c.save()
crate = [box([1.4, 0, 1.4], [14.6, 1, 14.6], WD), box([1, .4, 1], [15, 6, 2], WD), box([1, .4, 14], [15, 6, 15], WD), box([1, .4, 2], [2, 6, 14], WD), box([14, .4, 2], [15, 6, 14], WD),
         box([.8, 2.6, .8], [15.2, 3.6, 1], WE), box([.8, 2.6, 15], [15.2, 3.6, 15.2], WE)]
def cog(x, y, z, r, tone, tilt=0, axis="x"):
    o = [x, y, z]
    q = []
    for k in range(2):
        a = 45 * k
        q += [box([x - r, y, z - r * .42], [x + r, y + .8, z + r * .42], tone, rot("y", a, o)), box([x - r * .42, y + .01, z - r], [x + r * .42, y + .81, z + r], tone, rot("y", a, o))]
    return q + [box([x - .6, y - .3, z - .6], [x + .6, y + 1.3, z + .6], BD)]
rest = [box([2, 1, 2], [14, 2.6, 14], BD)] + cog(5.2, 2.8, 5, 2.9, BR) + cog(10.6, 3.4, 9.6, 3.3, ST) + cog(5, 3.8, 11, 2.2, BR) + cog(11, 2.9, 4.6, 2.3, BLUE) + cog(8, 4.6, 7.4, 2.0, BR) + [
    box([3, 5.2, 7.4], [13, 5.8, 8], ST, rot("y", 22.5, [8, 5, 8])), box([11.6, 4.4, 11], [12.6, 8, 12], BLUE, rot("x", 22.5, [12, 5, 11]))]
model("town_parts_crate", c, crate + rest)
model("town_parts_crate_empty", c, crate)
Y = {"north": 0, "east": 90, "south": 180, "west": 270}
w(R + "blockstates/town_parts_crate.json", {"variants": {f"facing={f},full={'true' if n else 'false'}": {"model": NS + "block/town_parts_crate" + ("" if n else "_empty"), **({"y": r} if r else {})} for f, r in Y.items() for n in (1, 0)}})
w(R + "items/town_parts_crate.json", {"model": {"type": "minecraft:model", "model": NS + "block/town_parts_crate"}})
lang["block.backrooms.town_parts_crate"] = "Crate of Parts"

# the ring's own words are about the bunker now
lang["block.backrooms.clock_ring"] = "Brass ring"
lang["block.backrooms.clock_ring_core"] = "Clock core"
lang["block.backrooms.clock_ring.no_signal"] = "It ticks once, and stops."
lang["block.backrooms.clock_ring.already"] = "It's running."
lang["block.backrooms.clock_ring.incomplete"] = "There are gaps in the ring."
lang["block.backrooms.clock_ring.no_power"] = "The ring is whole, and dark. The generator behind it is empty."
lang.pop("block.backrooms.clock_ring.no_computer", None)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1)

# parts from clock parts, which the town's own workshops leave lying about [DEFAULT]
C, A = "backrooms:clock_part", "backrooms:scrap_alloy"
def shaped(name, pattern, key): w(D + name + ".json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern, "key": key, "result": {"id": NS + name, "count": 1}})
print("clock items done")
