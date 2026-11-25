#!/usr/bin/env python3
"""The camps' blocks and things (src/main/java/net/lal/backrooms/camp):

  * eight scavenged materials (plywood, grey woven cloth, blue tarp, cardboard, corrugated scrap, pallet
    boards, carpet scraps, taped patchwork), each a full block, a slab, a vertical slab and a thin slab;
  * tent slopes and ridges of cloth and tarp (a 45-degree sheet), and lashed poles (straight, sloped,
    and crossed over a tent's ridge, like the tent in the reference photo);
  * a sleeping bag, the stash (a battered footlocker, open and shut), a battery camping lantern, a candle
    in a jar, a tin-can stove, chem lights in five colours, a burning road flare, fairy lights, a tripwire
    (with and without cans), a hanging rope, and a board of nails;
  * the items, as little 3D models: rope, a string of fairy lights, duct tape, an empty can, ball bearings,
    a headlamp, a road flare, a bottle bomb, a slingshot, and the weapons (nail plank, taped spear, rebar
    club, machete, hatchet, pipe wrench);
  * their loot tables, recipes, tags and names.

    python3 tools/make_camp.py
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, "tools")
import modelkit as K
from modelkit import R, ROT, Sheet, box, fill, grain, grid, model, rot, scaled_display, soft_noise, solid, w

D = "src/main/resources/data/"
lang = json.load(open(R + "lang/en_us.json"))
P = 32


def save_tex(name, a):
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).save(R + f"textures/block/{name}.png")


rng = np.random.default_rng(1307)


def rgba(col):
    a = np.zeros((P, P, 4))
    a[..., :3] = col
    a[..., 3] = 255
    return a


y_, x_ = np.mgrid[0:P, 0:P].astype(float)


def noise(scale=4, seed=0):
    r = np.random.default_rng(seed)
    return K.soft_noise(r, P, scale)


# ----------------------------------------------------------------------------- the materials

def plywood():
    a = rgba((206, 170, 118))
    band = np.sin((y_ + 3 * np.sin(x_ / 5) + 2 * noise(8, 1) * 6) / 2.2)
    a[..., :3] += (band[..., None] * 10) + (noise(4, 2)[..., None] - 0.5) * 22 + rng.normal(0, 5, (P, P, 1))
    knot = np.hypot(x_ - 22, (y_ - 9) * 1.6) < 3
    a[knot, :3] = (150, 110, 64)
    a[(x_ < 1) | (x_ > P - 2) | (y_ < 1) | (y_ > P - 2), :3] *= 0.8                   # the plies at the edge
    a[(np.abs(y_ - 16) < 0.6) & (x_ % 9 < 5), :3] = (120, 90, 56)                      # a stamp, faded
    return a


def cloth():
    """The tent's grey woven cloth: a herringbone weave, like the photo's."""
    a = rgba((128, 130, 128))
    zig = ((x_ // 4) % 2 == 0) ^ (((y_ + (x_ % 4)) // 2) % 2 == 0)
    a[..., :3] += np.where(zig, 14, -12)[..., None] + rng.normal(0, 4, (P, P, 1)) + (noise(6, 3)[..., None] - 0.5) * 18
    return a


def tarp():
    a = rgba((40, 92, 170))
    a[..., :3] += (noise(5, 4)[..., None] - 0.5) * 30 + rng.normal(0, 3, (P, P, 1))
    crease = np.abs((x_ + y_ * 0.6) % 19 - 9) < 0.7
    a[crease, :3] += 30
    a[(x_ < 2) | (x_ > P - 3) | (y_ < 2) | (y_ > P - 3), :3] = (30, 70, 140)          # the hem
    for cx, cy in ((3, 3), (P - 4, 3), (3, P - 4), (P - 4, P - 4)):                    # grommets
        g = np.hypot(x_ - cx, y_ - cy)
        a[g < 1.8, :3] = (200, 200, 196)
        a[g < 0.8, :3] = (40, 40, 40)
    return a


def cardboard():
    a = rgba((176, 136, 88))
    a[..., :3] += (np.sin(x_ * 1.6) * 6)[..., None] + (noise(5, 5)[..., None] - 0.5) * 18 + rng.normal(0, 3, (P, P, 1))
    tape = (np.abs(y_ - 15.5) < 3)
    a[tape, :3] = a[tape, :3] * 0.4 + np.array([200, 170, 120]) * 0.6
    a[(np.abs(x_ - 7) < 4) & (np.abs(y_ - 25) < 2) & ((x_ + y_) % 3 > 0), :3] = (90, 60, 40)   # an arrow, printed: THIS WAY UP
    a[(np.abs(x_ - 4 - (25 - y_)) < 1) & (y_ > 21) & (y_ < 25), :3] = (90, 60, 40)
    return a


def scrap():
    a = rgba((150, 152, 150))
    ridge = np.sin(x_ / P * 2 * np.pi * 4)
    a[..., :3] += (ridge * 26)[..., None] + rng.normal(0, 4, (P, P, 1))
    rust = noise(5, 6) > 0.62
    a[rust, :3] = a[rust, :3] * 0.4 + np.array([150, 80, 40]) * 0.6
    a[(np.abs(y_ - 4) < 0.7) & (x_ % 8 == 3), :3] = (60, 60, 60)                        # screws
    a[(np.abs(y_ - 27) < 0.7) & (x_ % 8 == 3), :3] = (60, 60, 60)
    return a


def pallet():
    a = rgba((40, 30, 22))                                                              # the gaps between boards
    for y0, y1 in ((1, 9), (12, 20), (23, 31)):
        m = (y_ >= y0) & (y_ < y1)
        a[m, :3] = (184, 150, 102)
        a[m, :3] += ((np.sin(x_ / 2.5 + y0) * 8)[..., None] + rng.normal(0, 6, (P, P, 1)))[m]
        a[m & ((y_ == y0) | (y_ == y1 - 1)), :3] *= 0.8
        for nx in (3, P - 4):
            a[(np.abs(x_ - nx) < 0.8) & (np.abs(y_ - (y0 + y1) / 2) < 0.8), :3] = (70, 70, 74)
    a[(x_ > 12) & (x_ < 19) & (y_ > 3) & (y_ < 7), :3] = (60, 50, 40)                  # a burnt-in mark
    return a


def carpet():
    a = rgba((196, 172, 112))
    patch = (x_ // 11 + y_ // 13) % 3
    a[..., :3] += np.stack([np.where(patch == 0, 0, np.where(patch == 1, -18, 10))] * 3, -1)
    a[..., :3] += rng.normal(0, 9, (P, P, 1))
    seam = (x_ % 11 == 0) | (y_ % 13 == 0)
    a[seam & ((x_ + y_) % 2 == 0), :3] = (80, 70, 50)                                   # stitched
    stain = noise(6, 7) > 0.66
    a[stain, :3] *= 0.75
    return a


def patchwork():
    a = rgba((120, 120, 120))
    cols = [(110, 116, 100), (150, 120, 90), (80, 96, 130), (170, 160, 140), (126, 80, 70)]
    for i in range(3):
        for j in range(3):
            m = (x_ >= i * 11 - 1) & (x_ < i * 11 + 11) & (y_ >= j * 11 - 2) & (y_ < j * 11 + 11)
            a[m, :3] = cols[(i * 2 + j) % len(cols)]
    a[..., :3] += rng.normal(0, 5, (P, P, 1))
    tape = (np.abs(x_ - 10.5) < 2) | (np.abs(y_ - 20.5) < 2) | (np.abs(x_ + y_ - 40) < 2) & (x_ > 18)
    a[tape, :3] = (178, 182, 186)
    a[tape & (x_ % 3 == 0), :3] = (160, 164, 168)                                         # duct tape's weave
    return a


MATS = {"camp_plywood": (plywood, "Plywood"), "camp_cloth": (cloth, "Grey Cloth"), "camp_tarp": (tarp, "Blue Tarp"),
        "camp_cardboard": (cardboard, "Cardboard"), "camp_scrap_metal": (scrap, "Corrugated Scrap"), "camp_pallet": (pallet, "Pallet Boards"),
        "camp_carpet_scrap": (carpet, "Carpet Scraps"), "camp_patchwork": (patchwork, "Taped Patchwork")}


def pole_tex():
    a = rgba((96, 62, 34))
    a[..., :3] += (np.sin(y_ / 1.2 + np.sin(x_)) * 8)[..., None] + rng.normal(0, 6, (P, P, 1))
    a[(x_ < 3) | (x_ > P - 4), :3] *= 0.75
    for yb in (16,):                                                                     # a rope lashing, tan
        m = (np.abs(y_ - yb) < 2.5)
        a[m, :3] = (206, 160, 86)
        a[m & ((y_ + x_ * 0.5) % 3 < 1), :3] = (160, 116, 56)
    return a


def pole_end():
    a = rgba((150, 110, 66))
    r = np.hypot(x_ - 15.5, y_ - 15.5)
    a[..., :3] += (np.sin(r * 1.5) * 12)[..., None]
    a[r > 14, :3] = (90, 58, 32)
    return a


for name, (fn, title) in MATS.items():
    save_tex(name, fn())
save_tex("camp_pole", pole_tex())
save_tex("camp_pole_end", pole_end())


def tex(name):
    return f"backrooms:block/{name}"


def bmodel(name, obj):
    w(R + f"models/block/{name}.json", obj)
    return f"backrooms:block/{name}"


def item_from(name, m):
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": m}})


def el(f, t, faces, rot_=None, light=0):
    e = {"from": [round(v, 3) for v in f], "to": [round(v, 3) for v in t], "faces": faces}
    if rot_:
        e["rotation"] = rot_
    if light:
        e["light_emission"] = light
    return e


def allfaces(t, uv=(0, 0, 16, 16), cull=None):
    return {d: {"uv": list(uv), "texture": t} | ({"cullface": cull[d]} if cull and d in cull else {}) for d in K.FACES}


THIN = {"down": ((0, 0, 0), (16, 2, 16)), "up": ((0, 14, 0), (16, 16, 16)), "north": ((0, 0, 0), (16, 16, 2)),
        "south": ((0, 0, 14), (16, 16, 16)), "west": ((0, 0, 0), (2, 16, 16)), "east": ((14, 0, 0), (16, 16, 16))}


def box_uv(f, t, d):
    """Texture uv for face d of box f..t, so a thin sheet's edges sample a strip, not the whole texture."""
    (x0, y0, z0), (x1, y1, z1) = f, t
    return {"north": (16 - x1, 16 - y1, 16 - x0, 16 - y0), "south": (x0, 16 - y1, x1, 16 - y0), "west": (z0, 16 - y1, z1, 16 - y0),
            "east": (16 - z1, 16 - y1, 16 - z0, 16 - y0), "up": (x0, z0, x1, z1), "down": (x0, 16 - z1, x1, 16 - z0)}[d]


def cuboid(f, t, texture, light=0):
    return el(f, t, {d: {"uv": list(box_uv(f, t, d)), "texture": "#t"} for d in K.FACES}, light=light)


def drops_self(name, extra=None):
    w(D + f"backrooms/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [
        {"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"backrooms:{name}"} | ({"functions": extra} if extra else {})],
         "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


def recipe(name, obj):
    w(D + f"backrooms/recipe/{name}.json", obj)


def shaped(name, pattern, key, result, count=1, cat="building"):
    recipe(name, {"type": "minecraft:crafting_shaped", "category": cat, "pattern": pattern, "key": {k: v for k, v in key.items()},
                  "result": {"id": result, "count": count}})


def shapeless(name, ingredients, result, count=1, cat="building"):
    recipe(name, {"type": "minecraft:crafting_shapeless", "category": cat, "ingredients": ingredients, "result": {"id": result, "count": count}})


# ----------------------------------------------------------------------------- the four shapes

for name, (fn, title) in MATS.items():
    t = tex(name)
    full = bmodel(name, {"parent": "minecraft:block/cube_all", "textures": {"all": t}})
    w(R + f"blockstates/{name}.json", {"variants": {"": {"model": full}}})
    item_from(name, full)
    lang[f"block.backrooms.{name}"] = title
    drops_self(name)
    # slab
    s_b = bmodel(name + "_slab", {"parent": "minecraft:block/slab", "textures": {"bottom": t, "side": t, "top": t}})
    s_t = bmodel(name + "_slab_top", {"parent": "minecraft:block/slab_top", "textures": {"bottom": t, "side": t, "top": t}})
    w(R + f"blockstates/{name}_slab.json", {"variants": {"type=bottom": {"model": s_b}, "type=top": {"model": s_t}, "type=double": {"model": full}}})
    item_from(name + "_slab", s_b)
    lang[f"block.backrooms.{name}_slab"] = title + " Slab"
    w(D + f"backrooms/loot_table/blocks/{name}_slab.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
        {"type": "minecraft:item", "name": f"backrooms:{name}_slab", "functions": [
            {"function": "minecraft:set_count", "count": 2, "conditions": [{"condition": "minecraft:block_state_property", "block": f"backrooms:{name}_slab",
                                                                             "properties": {"type": "double"}}]}]}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    # vertical slab: against north, turned
    vf, vt = (0, 0, 0), (16, 16, 8)
    v = bmodel(name + "_vertical_slab", {"textures": {"t": t, "particle": t}, "elements": [cuboid(vf, vt, t)]})
    w(R + f"blockstates/{name}_vertical_slab.json", {"variants": {f"facing={f}": {"model": v} | ({"y": y} if y else {}) for f, y in ROT.items()}})
    w(R + f"models/item/{name}_vertical_slab.json", {"parent": v, "display": K.BLOCK_DISPLAY})
    item_from(name + "_vertical_slab", f"backrooms:item/{name}_vertical_slab")
    lang[f"block.backrooms.{name}_vertical_slab"] = title + " Vertical Slab"
    drops_self(name + "_vertical_slab")
    # thin slab: one model per face
    vs = {}
    for f, (a, b) in THIN.items():
        vs[f"facing={f}"] = {"model": bmodel(f"{name}_thin_slab_{f}", {"textures": {"t": t, "particle": t}, "elements": [cuboid(a, b, t)]})}
    w(R + f"blockstates/{name}_thin_slab.json", {"variants": vs})
    w(R + f"models/item/{name}_thin_slab.json", {"parent": f"backrooms:block/{name}_thin_slab_north", "display": K.BLOCK_DISPLAY})
    item_from(name + "_thin_slab", f"backrooms:item/{name}_thin_slab")
    lang[f"block.backrooms.{name}_thin_slab"] = title + " Thin Slab"
    drops_self(name + "_thin_slab")
    # recipes: shapes from full blocks, and back
    B = {"item": f"backrooms:{name}"}
    shaped(f"{name}_slab", ["###"], {"#": f"backrooms:{name}"}, f"backrooms:{name}_slab", 6)
    shaped(f"{name}_vertical_slab", ["#", "#", "#"], {"#": f"backrooms:{name}"}, f"backrooms:{name}_vertical_slab", 6)
    shapeless(f"{name}_thin_slab", [f"backrooms:{name}_slab"], f"backrooms:{name}_thin_slab", 2)
    shaped(f"{name}_from_slabs", ["#", "#"], {"#": f"backrooms:{name}_slab"}, f"backrooms:{name}")
    shaped(f"{name}_from_vertical_slabs", ["##"], {"#": f"backrooms:{name}_vertical_slab"}, f"backrooms:{name}")
    shaped(f"{name}_from_thin_slabs", ["##", "##"], {"#": f"backrooms:{name}_thin_slab"}, f"backrooms:{name}")


# ----------------------------------------------------------------------------- tent slopes, ridges, poles

L45 = 16 * math.sqrt(2)


def sheet_faces(t):
    return {"up": {"uv": [0, 0, 16, 16], "texture": t}, "down": {"uv": [0, 0, 16, 16], "texture": t},
            "north": {"uv": [0, 0, 16, 1], "texture": t}, "south": {"uv": [0, 0, 16, 1], "texture": t},
            "east": {"uv": [0, 0, 16, 1], "texture": t}, "west": {"uv": [0, 0, 16, 1], "texture": t}}


def pole_faces():
    side = {"uv": [6, 0, 10, 16], "texture": "#p"}
    end = {"uv": [4, 4, 12, 12], "texture": "#e"}
    return side, end


def pole_el(f, t, axis, r=None):
    """A pole along an axis ('x', 'y' or 'z'), its side texture running along it."""
    side, end = pole_faces()
    faces = {}
    for d in K.FACES:
        along = {"x": ("east", "west"), "y": ("up", "down"), "z": ("north", "south")}[axis]
        if d in along:
            faces[d] = end
        else:
            rot_ = 90 if (axis == "x" and d in ("north", "south", "up", "down")) or (axis == "z" and d in ("east", "west")) else 0
            if axis == "z" and d in ("up", "down"):
                rot_ = 0
            faces[d] = side | ({"rotation": rot_} if rot_ else {})
    return el(f, t, faces, r)


PT = {"p": tex("camp_pole"), "e": tex("camp_pole_end"), "particle": tex("camp_pole")}

for mat, title in (("cloth", "Grey Cloth"), ("tarp", "Blue Tarp")):
    t = tex(f"camp_{mat}")
    # a slope rising toward north: a sheet from the bottom of the south side to the top of the north side
    slope = bmodel(f"camp_{mat}_slope", {"textures": {"t": t, "particle": t}, "elements": [
        el((0, 7.5, 8 - L45 / 2), (16, 8.5, 8 + L45 / 2), sheet_faces("#t"), rot("x", 45, [8, 8, 8]))]})
    w(R + f"blockstates/camp_{mat}_slope.json", {"variants": {f"facing={f}": {"model": slope} | ({"y": y} if y else {}) for f, y in ROT.items()}})
    w(R + f"models/item/camp_{mat}_slope.json", {"parent": slope, "display": K.BLOCK_DISPLAY})
    item_from(f"camp_{mat}_slope", f"backrooms:item/camp_{mat}_slope")
    lang[f"block.backrooms.camp_{mat}_slope"] = title + " Tent Slope"
    drops_self(f"camp_{mat}_slope")
    shaped(f"camp_{mat}_slope", ["#  ", " # ", "  #"], {"#": f"backrooms:camp_{mat}_thin_slab"}, f"backrooms:camp_{mat}_slope", 3)
    # the ridge (along z): two half sheets meeting at the top, with the ridge pole on them
    h = L45 / 4
    ridge = bmodel(f"camp_{mat}_ridge", {"textures": {"t": t, "particle": t} | PT, "elements": [
        el((4 - h, 3.5, 0), (4 + h, 4.5, 16), sheet_faces("#t"), rot("z", 45, [4, 4, 8])),
        el((12 - h, 3.5, 0), (12 + h, 4.5, 16), sheet_faces("#t"), rot("z", -45, [12, 4, 8])),
        pole_el((6, 6.5, 0), (10, 10.5, 16), "z")]})
    w(R + f"blockstates/camp_{mat}_ridge.json", {"variants": {"axis=z": {"model": ridge}, "axis=x": {"model": ridge, "y": 90}}})
    w(R + f"models/item/camp_{mat}_ridge.json", {"parent": ridge, "display": K.BLOCK_DISPLAY})
    item_from(f"camp_{mat}_ridge", f"backrooms:item/camp_{mat}_ridge")
    lang[f"block.backrooms.camp_{mat}_ridge"] = title + " Tent Ridge"
    drops_self(f"camp_{mat}_ridge")
    shaped(f"camp_{mat}_ridge", ["# #", " P "], {"#": f"backrooms:camp_{mat}_thin_slab", "P": "backrooms:camp_lashed_pole"}, f"backrooms:camp_{mat}_ridge", 2)

# lashed poles
py = bmodel("camp_lashed_pole", {"textures": PT, "elements": [pole_el((6, 0, 6), (10, 16, 10), "y")]})
w(R + "blockstates/camp_lashed_pole.json", {"variants": {"axis=y": {"model": py}, "axis=z": {"model": py, "x": 90}, "axis=x": {"model": py, "x": 90, "y": 90}}})
item_from("camp_lashed_pole", py)
lang["block.backrooms.camp_lashed_pole"] = "Lashed Pole"
drops_self("camp_lashed_pole")
ps = bmodel("camp_lashed_pole_slope", {"textures": PT, "elements": [pole_el((6, 6, 8 - L45 / 2 - 1), (10, 10, 8 + L45 / 2 + 1), "z", rot("x", 45, [8, 8, 8]))]})
w(R + "blockstates/camp_lashed_pole_slope.json", {"variants": {f"facing={f}": {"model": ps} | ({"y": y} if y else {}) for f, y in ROT.items()}})
w(R + "models/item/camp_lashed_pole_slope.json", {"parent": ps, "display": K.BLOCK_DISPLAY})
item_from("camp_lashed_pole_slope", "backrooms:item/camp_lashed_pole_slope")
lang["block.backrooms.camp_lashed_pole_slope"] = "Sloped Lashed Pole"
drops_self("camp_lashed_pole_slope")
# crossed over the ridge (in the plane across the ridge's axis): each pole carries on past the other, like the photo
pc = bmodel("camp_lashed_pole_cross", {"textures": PT, "elements": [
    pole_el((8 - L45 / 2 - 1, 6, 6), (8 + L45 / 2 + 1, 10, 10), "x", rot("z", 45, [8, 8, 8])),
    pole_el((8 - L45 / 2 - 1, 6, 6), (8 + L45 / 2 + 1, 10, 10), "x", rot("z", -45, [8, 8, 8])),
    pole_el((6, 6.5, 0), (10, 10.5, 16), "z")]})
w(R + "blockstates/camp_lashed_pole_cross.json", {"variants": {"axis=z": {"model": pc}, "axis=x": {"model": pc, "y": 90}}})
w(R + "models/item/camp_lashed_pole_cross.json", {"parent": pc, "display": K.BLOCK_DISPLAY})
item_from("camp_lashed_pole_cross", "backrooms:item/camp_lashed_pole_cross")
lang["block.backrooms.camp_lashed_pole_cross"] = "Crossed Lashed Poles"
drops_self("camp_lashed_pole_cross")
shaped("camp_lashed_pole", ["P", "R", "P"], {"P": "backrooms:camp_pallet_slab", "R": "backrooms:rope"}, "backrooms:camp_lashed_pole", 4)
shapeless("camp_lashed_pole_slope", ["backrooms:camp_lashed_pole"], "backrooms:camp_lashed_pole_slope")
shapeless("camp_lashed_pole_from_slope", ["backrooms:camp_lashed_pole_slope"], "backrooms:camp_lashed_pole")
shapeless("camp_lashed_pole_cross", ["backrooms:camp_lashed_pole", "backrooms:camp_lashed_pole", "backrooms:rope"], "backrooms:camp_lashed_pole_cross")
print("materials, slopes, poles")

# ----------------------------------------------------------------------------- the camp's things (modelkit sheet)

S = Sheet("camp_gear", grid=8, px=32, frames=1)


def c(key, col, amt=10, edge=0.15):
    return S.cell(key, solid(col, amt, edge, felt=0.05))


def drawn(key, fn):
    return S.cell(key, lambda f, r, p: fn(r))


olive = c("olive", (84, 100, 56), 10)
olive_d = c("olive_d", (58, 70, 40), 8)
quilt = drawn("quilt", lambda r: (lambda a: (a.__setitem__(((x_ % 8 < 1) | (y_ % 8 < 1)), [60, 76, 40, 255]), a)[1])(
    np.dstack([np.full((P, P), 90.), np.full((P, P), 110.), np.full((P, P), 62.), np.full((P, P), 255.)]) + np.dstack([r.normal(0, 4, (P, P, 3)), np.zeros((P, P))])))
lining = c("lining", (176, 60, 48), 8)
pillow = c("pillow", (200, 196, 180), 6)
zip_ = c("zip", (40, 40, 40), 4)
steel = c("steel", (78, 92, 66), 10, 0.25)
steel_d = c("steel_d", (50, 58, 44), 8, 0.2)
rope_c = drawn("rope", lambda r: (lambda a: (a.__setitem__(((x_ + y_) % 6 < 2), [150, 112, 60, 255]), a)[1])(rgba((196, 152, 86)) + np.dstack([r.normal(0, 6, (P, P, 3)), np.zeros((P, P))])))
tape = c("tape", (178, 182, 186), 8)
dark = c("dark", (24, 24, 26), 4, 0.02)
metal = c("metal", (170, 172, 176), 12, 0.25)
red = c("red", (190, 40, 36), 10)
amber = S.cell("amber", lambda f, r, p: fill((255, 214, 140), p))
yellow_l = S.cell("flame", lambda f, r, p: (lambda a: (a.__setitem__(np.hypot(x_ - 15.5, (y_ - 20) * 0.6) > 12, [0, 0, 0, 0]), a)[1])(fill((255, 190, 70), p)))
glass_c = S.cell("glass", lambda f, r, p: (lambda a: (a.__setitem__((slice(None), slice(None), 3), 120), a)[1])(solid((220, 230, 226), 6, 0.05)(f, r, p)))
wax = c("wax", (236, 226, 200), 6)
tin = c("tin", (190, 192, 196), 14, 0.3)
label = drawn("label", lambda r: (lambda a: (a.__setitem__(np.abs(y_ - 16) > 10, [190, 192, 196, 255]), a)[1])(rgba((200, 120, 60)) + np.dstack([r.normal(0, 4, (P, P, 3)), np.zeros((P, P))])))
wood = c("wood", (170, 132, 86), 12)
wood_d = c("wood_d", (110, 80, 50), 10)
nail = c("nail", (110, 110, 116), 6)
CHEM = {"green": (110, 255, 90), "blue": (90, 180, 255), "orange": (255, 160, 60), "pink": (255, 110, 200), "yellow": (250, 245, 90)}
chem = {k: S.cell("chem_" + k, lambda f, r, p, col=col: fill(col, p)) for k, col in CHEM.items()}
chem_cap = c("chem_cap", (40, 40, 44), 4)
flare_red = c("flare_red", (200, 30, 24), 8)
flare_hot = S.cell("flare_hot", lambda f, r, p: fill((255, 120, 90), p))
burnt = c("burnt", (40, 34, 30), 6)
bulbs = {k: S.cell("bulb_" + k, lambda f, r, p, col=col: fill(col, p)) for k, col in
         {"warm": (255, 220, 150), "red": (255, 90, 80), "green": (120, 255, 120), "blue": (110, 160, 255)}.items()}
wire = c("wire", (30, 60, 30), 4)
S.save()


def gear(name, els, title=None, disp=1.6):
    m = model(name, S, els)
    if title:
        w(R + f"models/item/{name}.json", {"parent": m, "display": scaled_display(disp)})
        item_from(name, f"backrooms:item/{name}")
        lang[f"block.backrooms.{name}"] = title
    return m


def facing_states(name, m_of, props=None):
    v = {}
    combos = [{}] if not props else [dict(zip(props.keys(), vals)) for vals in __import__("itertools").product(*props.values())]
    for f, y in ROT.items():
        for cmb in combos:
            key = ",".join([f"facing={f}"] + [f"{k}={val}" for k, val in cmb.items()])
            v[key] = {"model": m_of(cmb)} | ({"y": y} if y else {})
    w(R + f"blockstates/{name}.json", {"variants": v})


# the sleeping bag (facing = foot to head, north): the head part has a pillow and the top folded back
foot = gear("sleeping_bag_foot", [box((2, 0, 0), (14, 3, 15), {"up": quilt, "down": olive_d, "north": olive, "south": olive_d, "east": olive, "west": olive}),
                                  box((2.5, 0, 15), (13.5, 2.6, 16), olive_d), box((13.9, 1.2, 0), (14.1, 1.6, 15), zip_)])
head = gear("sleeping_bag_head", [box((2, 0, 4), (14, 3, 16), {"up": quilt, "down": olive_d, "north": olive, "south": olive, "east": olive, "west": olive}),
                                  box((2, 0, 0), (14, 1.2, 4), lining), box((2, 1.2, 4), (14, 2.2, 9), {"up": lining, "north": olive_d, "south": olive, "east": olive, "west": olive}),
                                  box((3.5, 1.2, 0.5), (12.5, 3.6, 4.5), pillow)])
v = {}
for f, y in ROT.items():
    for part, m in (("head", head), ("foot", foot)):
        for occ in ("true", "false"):
            v[f"facing={f},occupied={occ},part={part}"] = {"model": m} | ({"y": y} if y else {})
w(R + "blockstates/sleeping_bag.json", {"variants": v})
w(R + "models/item/sleeping_bag.json", {"parent": head, "display": scaled_display(1.4)})
item_from("sleeping_bag", "backrooms:item/sleeping_bag")
lang["block.backrooms.sleeping_bag"] = "Sleeping Bag"
w(D + "backrooms/loot_table/blocks/sleeping_bag.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "backrooms:sleeping_bag"}],
    "conditions": [{"condition": "minecraft:block_state_property", "block": "backrooms:sleeping_bag", "properties": {"part": "head"}},
                   {"condition": "minecraft:survives_explosion"}]}]})
shaped("sleeping_bag", ["CCC", "KKK"], {"C": "backrooms:camp_cloth", "K": "backrooms:camp_carpet_scrap"}, "backrooms:sleeping_bag", 1, "misc")

# the stash: a dented olive footlocker, rope round it, tape on the corners (shut, and with its lid up)
body = [box((1, 0, 3), (15, 7, 13), steel), box((1, 0, 2.6), (15, 1, 13.4), steel_d), box((7, 4.5, 2.6), (9, 6.5, 3), metal),
        box((0.5, 3, 7), (1, 4, 9), metal), box((15, 3, 7), (15.5, 4, 9), metal),
        box((4, -0.01, 2.8), (5, 7.3, 13.2), rope_c), box((11, -0.01, 2.8), (12, 7.3, 13.2), rope_c),
        box((1, 5, 2.9), (3, 7.1, 5), tape), box((13, 0, 11), (15.1, 2, 13.1), tape)]
shut = gear("camp_stash", body + [box((0.8, 7, 2.8), (15.2, 9.5, 13.2), {"up": steel, "north": steel_d, "south": steel_d, "east": steel_d, "west": steel_d, "down": steel}),
                                  box((4, 9.5, 2.8), (5, 9.8, 13.2), rope_c), box((11, 9.5, 2.8), (12, 9.8, 13.2), rope_c)], "Camp Stash")
opened = gear("camp_stash_open", body + [box((1.2, 6.9, 3.2), (14.8, 7.0, 12.8), dark),
                                         box((0.8, 7, 12.4), (15.2, 16.5, 14.9), {"north": steel_d, "south": steel, "up": steel_d, "east": steel_d, "west": steel_d, "down": steel_d}, rot("x", -22.5, [8, 7, 13.2]))])
facing_states("camp_stash", lambda cmb: opened if cmb["open"] == "true" else shut, {"open": ["false", "true"]})
drops_self("camp_stash")
shaped("camp_stash", ["SRS", "S S", "SSS"], {"S": "backrooms:camp_scrap_metal_slab", "R": "backrooms:rope"}, "backrooms:camp_stash", 1, "misc")

# the battery camping lantern
lan = gear("camp_lantern", [box((5, 0, 5), (11, 2, 11), olive), box((5.5, 2, 5.5), (10.5, 7, 10.5), amber, light=15),
                            box((5, 7, 5), (11, 8.5, 11), olive), box((7.5, 8.5, 7.5), (8.5, 10, 8.5), olive_d), box((6, 10, 7.5), (10, 10.8, 8.5), olive_d),
                            box((5.3, 2, 5.3), (5.8, 7, 5.8), olive_d), box((10.2, 2, 10.2), (10.7, 7, 10.7), olive_d),
                            box((5.3, 2, 10.2), (5.8, 7, 10.7), olive_d), box((10.2, 2, 5.3), (10.7, 7, 5.8), olive_d)], "Camping Lantern")
facing_states("camp_lantern", lambda cmb: lan)
drops_self("camp_lantern")
# a candle in a jar
jar = gear("jar_candle", [box((5.5, 0, 5.5), (10.5, 6, 10.5), {"north": glass_c, "south": glass_c, "east": glass_c, "west": glass_c, "down": glass_c}),
                          box((6.5, 0.1, 6.5), (9.5, 3, 9.5), wax), box((7.8, 3, 7.8), (8.2, 3.6, 8.2), dark),
                          box((7.4, 3.6, 7.4), (8.6, 5.4, 8.6), yellow_l, light=15), box((5.3, 5.5, 5.3), (10.7, 6.2, 10.7), {"north": rope_c, "south": rope_c, "east": rope_c, "west": rope_c})],
           "Candle in a Jar")
facing_states("jar_candle", lambda cmb: jar)
drops_self("jar_candle")
# a tin-can stove: a big can with holes punched round it, flames out of the top, a little grill
stove = gear("can_stove", [box((4, 0, 4), (12, 6, 12), {"north": label, "south": label, "east": label, "west": label, "up": dark, "down": tin}),
                           box((4.5, 1, 3.9), (5.5, 2, 4), dark), box((7.5, 1, 3.9), (8.5, 2, 4), dark), box((10.5, 1, 3.9), (11.5, 2, 4), dark),
                           box((5, 5, 5), (11, 7.5, 11), yellow_l, light=15), box((3.5, 7.5, 3.5), (12.5, 8, 12.5), {"up": metal, "down": metal}),
                           box((3.5, 7.5, 7.5), (12.5, 8, 8.5), metal)], "Tin-Can Stove")
facing_states("can_stove", lambda cmb: stove)
drops_self("can_stove")
# chem lights, one model per face, per colour
CHEM_BOX = {"down": ((3, 0, 7), (13, 1.5, 9)), "up": ((3, 14.5, 7), (13, 16, 9)), "north": ((7, 3, 0), (9, 13, 1.5)),
            "south": ((7, 3, 14.5), (9, 13, 16)), "west": ((0, 3, 7), (1.5, 13, 9)), "east": ((14.5, 3, 7), (16, 13, 9))}
for col in CHEM:
    vs = {}
    for f, (a, b) in CHEM_BOX.items():
        ax = 0 if f in ("down", "up") else 1
        cap_a, cap_b = list(a), list(b)
        if f in ("down", "up"):
            cap_b[0] = a[0] + 1.5
        else:
            cap_b[1] = a[1] + 1.5
        m = gear(f"chem_light_{col}_{f}", [box(a, b, chem[col], light=15, shade=False), box(tuple(cap_a), tuple(v_ + 0.05 for v_ in cap_b), chem_cap)])
        vs[f"facing={f}"] = {"model": m}
    w(R + f"blockstates/chem_light_{col}.json", {"variants": vs})
    w(R + f"models/item/chem_light_{col}.json", {"parent": f"backrooms:block/chem_light_{col}_down", "display": scaled_display(1.8)})
    item_from(f"chem_light_{col}", f"backrooms:item/chem_light_{col}")
    lang[f"block.backrooms.chem_light_{col}"] = f"Chem Light ({col.title()})"
    drops_self(f"chem_light_{col}")
# the burning flare (and burnt out)
fl_on = gear("burning_flare", [box((4, 0, 7), (11, 1.6, 9), flare_red), box((11, 0.1, 7.2), (12.5, 1.5, 8.8), flare_hot, light=15, shade=False)])
fl_off = gear("burnt_flare", [box((4, 0, 7), (11, 1.6, 9), flare_red), box((11, 0.1, 7.2), (12, 1.5, 8.8), burnt)])
facing_states("burning_flare", lambda cmb: fl_off if cmb["age"] == "6" else fl_on, {"age": [str(i) for i in range(7)]})
# fairy lights, along x (the blockstate turns them for z)
fe = [box((0, 8.5, 7.75), (16, 9, 8.25), wire)]
for i, (k, sag) in enumerate((("warm", 0), ("red", -0.6), ("green", -0.8), ("blue", -0.6))):
    x = 2 + i * 4
    fe.append(box((x - 0.6, 7.2 + sag, 7.4), (x + 0.6, 8.6 + sag, 8.6), bulbs[k], light=15, shade=False))
fairy = gear("fairy_lights", fe)
w(R + "blockstates/fairy_lights.json", {"variants": {"axis=x": {"model": fairy}, "axis=z": {"model": fairy, "y": 90}}})
# the tripwire: rope along x, ankle high; with cans hung on it
tw = [box((0, 2.2, 7.6), (16, 2.8, 8.4), rope_c)]
tw_c = tw + [box((4, 0.2, 6.5), (6.5, 2.2, 9), {"north": label, "south": label, "east": label, "west": label, "up": tin, "down": tin}),
             box((10, 0.4, 7), (12.5, 2.2, 9.5), {"north": label, "south": label, "east": label, "west": label, "up": tin, "down": tin}, rot("y", 22.5, [11, 1, 8]))]
m_tw, m_twc = gear("tripwire_rope", tw), gear("tripwire_rope_cans", tw_c)
w(R + "blockstates/tripwire_rope.json", {"variants": {f"axis={a},cans={c_}": {"model": m_twc if c_ == "true" else m_tw} | ({"y": 90} if a == "z" else {})
                                                      for a in ("x", "z") for c_ in ("true", "false")}})
# the hanging rope
hr = gear("hanging_rope", [box((7.4, 0, 7.4), (8.6, 16, 8.6), rope_c)])
w(R + "blockstates/hanging_rope.json", {"variants": {f"facing={f}": {"model": hr} for f in ROT}})
# the spike board
sb = [box((1, 0, 1), (15, 1.5, 15), {"up": wood, "down": wood_d, "north": wood_d, "south": wood_d, "east": wood_d, "west": wood_d})]
for i in range(4):
    for j in range(4):
        x, z = 2.8 + i * 3.4, 2.8 + j * 3.4 + (i % 2) * 0.8
        sb.append(box((x - 0.3, 1.5, z - 0.3), (x + 0.3, 3.4, z + 0.3), nail))
spike = gear("spike_board", sb, "Spike Board")
facing_states("spike_board", lambda cmb: spike)
drops_self("spike_board")
shapeless("spike_board", ["backrooms:camp_pallet_slab", "backrooms:ball_bearings", "backrooms:ball_bearings"], "backrooms:spike_board", 1, "misc")
# loot for the lines: now and then a length of rope (or the lights) back
for blk, it in (("tripwire_rope", "rope"), ("hanging_rope", "rope"), ("fairy_lights", "fairy_light_string")):
    w(D + f"backrooms/loot_table/blocks/{blk}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"backrooms:{it}"}],
                                                                                          "conditions": [{"condition": "minecraft:random_chance", "chance": 0.2}]}]})
w(D + "backrooms/loot_table/blocks/burning_flare.json", {"type": "minecraft:block", "pools": []})
lang["block.backrooms.burning_flare"] = "Burning Flare"
lang["block.backrooms.fairy_lights"] = "Fairy Lights"
lang["block.backrooms.tripwire_rope"] = "Tripwire"
lang["block.backrooms.hanging_rope"] = "Hanging Rope"
print("gear")

# tags
cl = json.load(open(D + "minecraft/tags/block/climbable.json"))
if "backrooms:hanging_rope" not in cl["values"]:
    cl["values"].append("backrooms:hanging_rope")
w(D + "minecraft/tags/block/climbable.json", cl)
for tag, names in (("axe", [n for n in MATS if n in ("camp_plywood", "camp_pallet")]), ("pickaxe", ["camp_scrap_metal"])):
    path = D + f"minecraft/tags/block/mineable/{tag}.json"
    t = json.load(open(path)) if os.path.exists(path) else {"replace": False, "values": []}
    for n in names:
        for suf in ("", "_slab", "_vertical_slab", "_thin_slab"):
            if f"backrooms:{n}{suf}" not in t["values"]:
                t["values"].append(f"backrooms:{n}{suf}")
    if tag == "axe":
        for n in ("camp_lashed_pole", "camp_lashed_pole_slope", "camp_lashed_pole_cross", "spike_board"):
            if f"backrooms:{n}" not in t["values"]:
                t["values"].append(f"backrooms:{n}")
    if tag == "pickaxe" and "backrooms:camp_stash" not in t["values"]:
        t["values"].append("backrooms:camp_stash")
    w(path, t)
sl = json.load(open(D + "minecraft/tags/block/slabs.json"))
for n in MATS:
    if f"backrooms:{n}_slab" not in sl["values"]:
        sl["values"].append(f"backrooms:{n}_slab")
w(D + "minecraft/tags/block/slabs.json", sl)

w(R + "lang/en_us.json", lang)
print("made the camp blocks")
