#!/usr/bin/env python3
"""Every custom item as a little 3D model, with its own textures, animated.

Each item gets one texture sheet (a grid of material swatches; every face of the model maps onto
one swatch), animated frame by frame (an .mcmeta beside it), and one or more element models. Its
item definition picks between the models as it's used:

  * drinks (Almond Water, the Stillwater Vial, Old Medicine): the liquid drops as you drink;
  * food (crackers, old bread, canned peaches): bites go out of it as you eat;
  * Momo's Bell cracks as it's used up, and its clapper sways; Wall Chalk wears down;
  * the Lost Compass's needle spins, lost;
  * the Humming Stone hums (a faint tremble), the Sodium Ember's flame flickers, the Hollow
    Feather drifts;

and the textures move: liquid shimmering, bubbles rising, glows pulsing, the respirator's
filters breathing, mould creeping.

    python3 tools/make_item_models.py
"""
import json
import math
import os
import zlib

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

R = "src/main/resources/assets/backrooms/"
TEX = R + "textures/item/"
MOD = R + "models/item/"
DEF = R + "items/"


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as fh:
        json.dump(obj, fh, indent=1)


# ----------------------------------------------------------------------------- the texture sheet

class Sheet:
    """A G x G grid of P-pixel swatches, F frames tall."""

    def __init__(self, name, grid=4, px=16, frames=1, frametime=2):
        self.name, self.g, self.p, self.frames, self.frametime = name, grid, px, frames, frametime
        self.img = np.zeros((px * grid * frames, px * grid, 4), np.uint8)
        self.cells = {}

    def cell(self, key, draw):
        """draw(frame, rng) -> P x P x 4 float array (0..255). Returns the swatch's uv rect."""
        i = len(self.cells)
        assert i < self.g * self.g, (self.name, "out of swatches")
        cx, cy = i % self.g, i // self.g
        for f in range(self.frames):
            rng = np.random.default_rng(zlib.crc32((self.name + key).encode()))    # the same grain every frame
            a = np.clip(draw(f, rng), 0, 255).astype(np.uint8)
            y0 = f * self.p * self.g + cy * self.p
            self.img[y0:y0 + self.p, cx * self.p:(cx + 1) * self.p] = a
        u = 16 / self.g
        self.cells[key] = [cx * u, cy * u, (cx + 1) * u, (cy + 1) * u]
        return self.cells[key]

    def save(self):
        Image.fromarray(self.img).save(TEX + self.name + ".png")
        meta = TEX + self.name + ".png.mcmeta"
        if self.frames > 1:
            w(meta, {"animation": {"frametime": self.frametime, "interpolate": True}})
        elif os.path.exists(meta):
            os.remove(meta)


P = 16


def grid(p=P):
    return np.mgrid[0:p, 0:p].astype(float)


def fill(rgb, a=255, p=P):
    out = np.zeros((p, p, 4))
    out[..., :3] = rgb
    out[..., 3] = a
    return out


def grain(rng, amt, p=P):
    return (rng.random((p, p, 1)) - 0.5) * amt


def soft_noise(rng, p=P, scale=4):
    n = rng.random((max(2, p // scale), max(2, p // scale)))
    return np.asarray(Image.fromarray((n * 255).astype(np.uint8)).resize((p, p), Image.BICUBIC), float) / 255


def shade_edges(a, amt=0.18, p=P):
    y, x = grid(p)
    e = np.minimum.reduce([x, y, p - 1 - x, p - 1 - y])
    a[..., :3] *= (1 - amt * (e < 1))[..., None]
    return a


# ----------------------------------------------------------------------------- models

FACES = ["north", "south", "east", "west", "up", "down"]


def box(f, t, uv, rot=None, light=0, faces=None, shade=True):
    """An element. uv: one rect for every face, or a dict face -> rect (missing faces are left off)."""
    fc = {}
    for d in (faces or FACES):
        r = uv.get(d) if isinstance(uv, dict) else uv
        if r is None:
            continue
        fc[d] = {"uv": r, "texture": "#t"}
    e = {"from": [round(v, 3) for v in f], "to": [round(v, 3) for v in t], "faces": fc}
    if rot:
        e["rotation"] = rot
    if light:
        e["light_emission"] = light
    if not shade:
        e["shade_direction_override"] = "up"
    return e


def rot(axis, angle, origin):
    return {"axis": axis, "angle": angle, "origin": origin}


def display(h, size, kind="object"):
    """Display transforms for a model about `size` units across, `h` tall, standing on y=0 round x=z=8."""
    s = min(1.0, 13.0 / max(size, h))
    lift = round((8 - h / 2) * s, 2)
    d = {
        "gui": {"rotation": [22, -35, 0], "translation": [0, lift, 0], "scale": [s, s, s]},
        "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
        "fixed": {"rotation": [0, 180, 0], "translation": [0, lift, 0], "scale": [s, s, s]},
        "thirdperson_righthand": {"rotation": [10, 45, 0], "translation": [0, 1.5, 1.5], "scale": [0.42, 0.42, 0.42]},
        "thirdperson_lefthand": {"rotation": [10, -45, 0], "translation": [0, 1.5, 1.5], "scale": [0.42, 0.42, 0.42]},
        "firstperson_righthand": {"rotation": [0, -15, 0], "translation": [0.5, 5.5, 0], "scale": [0.42, 0.42, 0.42]},
        "firstperson_lefthand": {"rotation": [0, 15, 0], "translation": [0.5, 5.5, 0], "scale": [0.42, 0.42, 0.42]},
    }
    if kind == "stick":
        d["thirdperson_righthand"] = {"rotation": [0, 90, -25], "translation": [0, 3, 1], "scale": [0.55, 0.55, 0.55]}
        d["thirdperson_lefthand"] = {"rotation": [0, -90, 25], "translation": [0, 3, 1], "scale": [0.55, 0.55, 0.55]}
        d["firstperson_righthand"] = {"rotation": [0, -15, 15], "translation": [0.5, 5, 0], "scale": [0.45, 0.45, 0.45]}
        d["firstperson_lefthand"] = {"rotation": [0, 15, -15], "translation": [0.5, 5, 0], "scale": [0.45, 0.45, 0.45]}
    if kind == "flat":                                              # lies flat: tip it up to see its face
        d["gui"] = {"rotation": [55, -30, 0], "translation": [0, 0, 0], "scale": [s, s, s]}
        d["firstperson_righthand"] = {"rotation": [35, -15, 0], "translation": [0.5, 6, 0], "scale": [0.42, 0.42, 0.42]}
        d["firstperson_lefthand"] = {"rotation": [35, 15, 0], "translation": [0.5, 6, 0], "scale": [0.42, 0.42, 0.42]}
        d["fixed"] = {"rotation": [-90, 0, 0], "translation": [0, 0, -2], "scale": [s, s, s]}
    return d


def model(name, sheet, elements, disp):
    w(MOD + name + ".json", {"textures": {"t": "backrooms:item/" + sheet.name, "particle": "backrooms:item/" + sheet.name},
                             "elements": elements, "display": disp, "gui_light": "side"})
    return {"type": "minecraft:model", "model": "backrooms:item/" + name}


def item_def(name, m):
    w(DEF + name + ".json", {"model": m})


def use_stages(duration, models):
    """models[0] untouched, then as use goes on, models[1], models[2]..."""
    n = len(models)
    return {"type": "minecraft:range_dispatch", "property": "minecraft:use_duration", "remaining": False, "scale": 1.0 / duration,
            "entries": [{"threshold": k / n, "model": models[k]} for k in range(1, n)], "fallback": models[0]}


def damage_stages(models):
    n = len(models)
    return {"type": "minecraft:range_dispatch", "property": "minecraft:damage", "normalize": True,
            "entries": [{"threshold": k / n, "model": models[k]} for k in range(1, n)], "fallback": models[0]}


def wobble(models):
    """Drifts between the models at random, smoothly: a tremble, a sway, a flicker."""
    n = len(models)
    return {"type": "minecraft:range_dispatch", "property": "minecraft:time", "source": "random", "wobble": True,
            "entries": [{"threshold": k / n, "model": models[k]} for k in range(1, n)], "fallback": models[0]}


# ----------------------------------------------------------------------------- materials

def glass(tint, alpha=110):
    def d(f, rng):
        a = fill(tint, alpha)
        y, x = grid()
        a[..., :3] += grain(rng, 10)
        hl = (np.abs(x - 3) < 0.8) & (y > 1) & (y < 13)                       # a highlight down one side
        a[hl, :3] = 245
        a[hl, 3] = 200
        return shade_edges(a, 0.1)
    return d


def liquid_side(col, level, tint=(225, 228, 215), glass_a=120, foam=None, bubbles=False, frames=8):
    """A bottle's side: glass, with liquid up to `level` (0..1 of the swatch, from the bottom), its surface rippling."""
    def d(f, rng):
        y, x = grid()
        a = fill(tint, glass_a)
        a[..., :3] += grain(rng, 8)
        ph = f / frames * 2 * math.pi
        surf = P * (1 - level) + 0.6 * np.sin(x / P * 2 * math.pi * 1.5 + ph)
        wet = y >= surf
        sh = 0.85 + 0.15 * np.sin(x / 3 + y / 5 + ph)
        lq = np.zeros((P, P, 3)) + np.array(col) * sh[..., None]
        a[wet, :3] = lq[wet]
        a[wet, 3] = 235
        line = wet & (y < surf + 1.2)
        a[line, :3] = np.array(foam or [min(255, c + 40) for c in col])
        if bubbles:
            for k in range(4):
                bx = (3 + k * 3.3) % P
                by = P - ((f / frames * P * 1.0 + k * 5.3) % P)
                m = (np.hypot(x - bx, y - by) < 0.9) & wet
                a[m, :3] = np.array(col) * 1.3 + 30
        hl = (np.abs(x - 3) < 0.7) & (y > 1) & (y < 14)
        a[hl, :3] = a[hl, :3] * 0.4 + 150
        a[hl, 3] = np.maximum(a[hl, 3], 170)
        return shade_edges(a, 0.12)
    return d


def solid(col, amt=14, edge=0.15, spots=None):
    def d(f, rng):
        a = fill(col)
        a[..., :3] += grain(rng, amt)
        if spots:
            n = soft_noise(rng)
            a[..., :3] = np.where((n > spots[1])[..., None], np.array(spots[0]) + grain(rng, amt), a[..., :3])
        return shade_edges(a, edge)
    return d


def label(bg, mark):
    def d(f, rng):
        a = fill(bg)
        a[..., :3] += grain(rng, 10)
        y, x = grid()
        a[(y < 1.5) | (y > P - 2.5), :3] *= 0.8
        mark(a, x, y)
        return a
    return d


# ----------------------------------------------------------------------------- the items

def almond_water():
    S = Sheet("almond_water_3d", frames=8, frametime=3)
    milk = (226, 214, 184)
    full, mid, low = (S.cell(k, liquid_side(milk, lv)) for k, lv in [("full", 0.86), ("mid", 0.55), ("low", 0.25)])
    top = S.cell("top", glass((230, 232, 222), 140))
    cork = S.cell("cork", solid((150, 112, 72), 22))
    corktop = S.cell("corktop", solid((168, 128, 84), 18, spots=((120, 86, 52), 0.7)))

    def mk(a, x, y):                                                       # a little almond on a paper label
        m = (((x - 8) / 3.6) ** 2 + ((y - 8) / 2.3) ** 2) < 1
        a[m, :3] = (176, 120, 72)
        a[m & (x > 8.5) & (y < 8), :3] = (200, 150, 96)
        a[(np.abs(y - 8) < 0.5) & m, :3] = (138, 92, 54)
    lab = S.cell("label", label((236, 228, 206), mk))
    S.save()
    ms = []
    for side in (full, mid, low):
        el = [box((5.5, 0, 5.5), (10.5, 8.5, 10.5), {"north": side, "south": side, "east": side, "west": side, "up": top, "down": top}),
              box((6, 8.5, 6), (10, 9.25, 10), top),
              box((6.9, 9.25, 6.9), (9.1, 11, 9.1), top),
              box((7, 11, 7), (9, 12.75, 9), {"north": cork, "south": cork, "east": cork, "west": cork, "up": corktop, "down": cork}),
              box((5.4, 2.25, 5.4), (10.6, 6, 10.6), {"north": lab, "south": lab, "east": lab, "west": lab})]
        ms.append(el)
    disp = display(12.75, 5.2)
    item_def("almond_water", use_stages(28, [model(f"almond_water_{k}", S, e, disp) for k, e in enumerate(ms)]))


def stillwater_vial():
    S = Sheet("stillwater_vial_3d", frames=12, frametime=3)
    col = (150, 208, 232)
    sides = [S.cell(k, liquid_side(col, lv, tint=(230, 240, 245), glass_a=90)) for k, lv in [("full", 0.9), ("mid", 0.55), ("low", 0.22)]]

    def glow(f, rng):                                                      # the still water's faint light, slowly breathing
        y, x = grid()
        b = 0.75 + 0.25 * math.sin(f / 12 * 2 * math.pi)
        a = fill((170 * b + 40, 225 * b + 20, 245), 240)
        r = np.hypot(x - 7.5, y - 7.5)
        a[..., :3] += (8 - np.minimum(r, 8))[..., None] * 6 * b
        return a
    surf = S.cell("surf", glow)
    top = S.cell("top", glass((235, 242, 245), 130))
    stop = S.cell("stopper", solid((200, 214, 220), 10))
    wax = S.cell("wax", solid((84, 112, 132), 14))
    S.save()
    ms = []
    for k, side in enumerate(sides):
        lv = [9.5, 6, 2.5][k]
        el = [box((6.5, 0, 6.5), (9.5, 10.5, 9.5), {"north": side, "south": side, "east": side, "west": side, "down": top}),
              box((6.75, 0.3, 6.75), (9.25, lv, 9.25), {"up": surf}, light=9, faces=["up"]),
              box((7, 10.5, 7), (9, 11.5, 9), top),
              box((6.75, 11.5, 6.75), (9.25, 13.25, 9.25), stop),
              box((6.6, 10.4, 6.6), (9.4, 11.1, 9.4), wax)]
        ms.append(el)
    disp = display(13.25, 3)
    item_def("stillwater_vial", use_stages(24, [model(f"stillwater_vial_{k}", S, e, disp) for k, e in enumerate(ms)]))


def old_medicine():
    S = Sheet("old_medicine_3d", frames=10, frametime=3)
    col = (104, 58, 26)
    sides = [S.cell(k, liquid_side(col, lv, tint=(120, 70, 30), glass_a=170, foam=(150, 96, 52), bubbles=True, frames=10))
             for k, lv in [("full", 0.8), ("mid", 0.5), ("low", 0.2)]]
    top = S.cell("top", glass((110, 66, 30), 190))
    cap = S.cell("cap", solid((140, 140, 146), 20, spots=((120, 82, 50), 0.72)))   # a tin cap, rusting

    def mk(a, x, y):                                                       # an old pharmacy label: a green band, a pestle mark
        a[(y > 3) & (y < 5.5), :3] = (70, 108, 76)
        m = (np.hypot(x - 8, y - 10) < 3) & (y > 10)
        a[m, :3] = (96, 80, 64)
        a[(np.abs(x - 10) < 0.6) & (y > 6.5) & (y < 10.5), :3] = (96, 80, 64)
        a[..., :3] *= (0.85 + 0.15 * soft_noise(np.random.default_rng(5)))[..., None]
    lab = S.cell("label", label((214, 200, 168), mk))
    S.save()
    ms = []
    for side in sides:
        el = [box((5.25, 0, 6.5), (10.75, 8, 9.5), {"north": side, "south": side, "east": side, "west": side, "up": top, "down": top}),
              box((6.5, 8, 7), (9.5, 9, 9), top),
              box((7.1, 9, 7.1), (8.9, 10.75, 8.9), top),
              box((6.85, 10.75, 6.85), (9.15, 12.5, 9.15), cap),
              box((5.15, 1.5, 6.4), (10.85, 6, 9.6), {"north": lab, "south": lab})]
        ms.append(el)
    disp = display(12.5, 5.5)
    item_def("old_medicine", use_stages(32, [model(f"old_medicine_{k}", S, e, disp) for k, e in enumerate(ms)]))


def crackers():
    S = Sheet("crackers_3d")

    def face(f, rng):
        y, x = grid()
        a = fill((214, 172, 104))
        a[..., :3] += grain(rng, 18) + (soft_noise(rng)[..., None] - 0.5) * 30
        for hx in (4, 8, 12):                                              # the docking holes
            for hy in (4, 8, 12):
                a[np.hypot(x - hx, y - hy) < 0.8, :3] = (160, 116, 60)
        return shade_edges(a, 0.2)
    top = S.cell("face", face)
    edge = S.cell("edge", solid((196, 150, 86), 16, 0.1))
    S.save()
    layers = [((4, 0, 4), (12, 1.2, 12), None),
              ((4.3, 1.25, 3.8), (12.3, 2.45, 11.8), rot("y", 22.5, [8, 2, 8])),
              ((3.8, 2.5, 4.3), (11.8, 3.7, 12.3), rot("y", -22.5, [8, 3, 8]))]
    uv = {"up": top, "down": top, "north": edge, "south": edge, "east": edge, "west": edge}
    ms = [[box(f, t, uv, r) for f, t, r in layers[:n]] for n in (3, 2, 1)]
    # the last one, bitten
    ms.append([box((4, 0, 4), (12, 1.2, 8.5), uv), box((4, 0, 8.5), (8.5, 1.2, 12), uv)])
    disp = display(4, 9, "flat")
    item_def("crackers", use_stages(32, [model(f"crackers_{k}", S, e, disp) for k, e in enumerate(ms)]))


def old_bread():
    S = Sheet("old_bread_3d", frames=8, frametime=8)

    def crust(dark, mould):
        def d(f, rng):
            a = fill(dark)
            a[..., :3] += grain(rng, 20) + (soft_noise(rng)[..., None] - 0.5) * 34
            n = soft_noise(rng, scale=3)
            grow = mould + 0.04 * math.sin(f / 8 * 2 * math.pi)            # the mould creeps, and shrinks back
            m = n > 1 - grow
            fuzz = 0.85 + 0.15 * np.sin(f / 8 * 2 * math.pi + n * 9)
            a[m, :3] = (np.array([120, 136, 104]) * fuzz[..., None])[m]
            a[m & (n > 1 - grow * 0.4), :3] = (190, 198, 170)
            return shade_edges(a, 0.15)
        return d
    top = S.cell("top", crust((150, 98, 52), 0.28))
    side = S.cell("side", crust((168, 116, 64), 0.18))
    bottom = S.cell("bottom", solid((122, 84, 46), 18))

    def crumb(f, rng):
        y, x = grid()
        a = fill((222, 200, 156))
        a[..., :3] += grain(rng, 26)
        holes = rng.random((P, P)) > 0.86
        a[holes, :3] = (186, 160, 116)
        a[(x < 1) | (x > 14) | (y < 1), :3] = (150, 98, 52)                 # the crust round the cut
        return a
    cut = S.cell("crumb", crumb)
    S.save()
    ms = []
    for x1 in (12.5, 10, 7.5):
        e = {"up": top, "down": bottom, "north": side, "south": side, "west": side, "east": cut if x1 < 12.5 else side}
        el = [box((3.5, 0, 5), (x1, 4.25, 11), e),
              box((4, 4.25, 5.5), (min(x1, 12), 5.75, 10.5), {**e, "up": top})]
        if x1 == 12.5:
            el.append(box((5.5, 5.75, 6.5), (10.5, 6.25, 9.5), top))      # the split along the top
        ms.append(el)
    disp = display(6.25, 9)
    item_def("old_bread", use_stages(32, [model(f"old_bread_{k}", S, e, disp) for k, e in enumerate(ms)]))


def canned_peaches():
    S = Sheet("canned_peaches_3d", frames=8, frametime=4)

    def lab(f, rng):
        y, x = grid()
        a = fill((222, 150, 66))
        a[..., :3] += grain(rng, 10)
        a[y < 3, :3] = (88, 116, 70)
        a[y > 13, :3] = (88, 116, 70)
        for cx in (4, 12):                                                 # two peaches on the label
            m = np.hypot(x - cx, y - 8) < 3
            a[m, :3] = (240, 130, 60)
            a[m & (x < cx), :3] = (226, 104, 52)
            a[(np.abs(x - cx - 0.5) < 0.6) & (y > 4) & (y < 5.6), :3] = (96, 120, 60)
        a[..., :3] *= (0.86 + 0.14 * soft_noise(np.random.default_rng(9)))[..., None]   # faded
        return a
    side = S.cell("label", lab)
    tin = S.cell("tin", solid((176, 178, 182), 16, 0.1, spots=((132, 92, 58), 0.8)))

    def syrup(f, rng):
        y, x = grid()
        a = fill((236, 168, 72))
        ph = f / 8 * 2 * math.pi
        a[..., :3] *= (0.9 + 0.1 * np.sin(x / 2.2 + y / 3 + ph))[..., None]
        for cx, cy, rr in ((5, 5, 3.3), (11, 6, 3), (7, 11.5, 3.2), (12.5, 12, 2.4)):     # peach halves in syrup
            m = np.hypot(x - cx, y - cy) < rr
            a[m, :3] = (246, 140, 56)
            a[m & (np.hypot(x - cx - 0.8, y - cy - 0.8) < rr * 0.45), :3] = (226, 110, 46)
        gl = (np.abs((x + y) - (f * 2 % 32)) < 0.8)
        a[gl, :3] = a[gl, :3] * 0.6 + 100
        return a
    syr = S.cell("syrup", syrup)
    S.save()
    ms = []
    for lv in (6.25, 4, 1.75):
        el = [box((5, 0, 5), (11, lv, 11), {"north": side, "south": side, "east": side, "west": side, "down": tin, "up": syr}),
              box((4.8, 0, 4.8), (11.2, 0.5, 11.2), tin),
              # the can's wall above the syrup, open at the top
              box((5, lv, 5), (11, 7.5, 5.4), {"north": side, "south": tin, "up": tin, "east": side, "west": side}),
              box((5, lv, 10.6), (11, 7.5, 11), {"south": side, "north": tin, "up": tin, "east": side, "west": side}),
              box((5, lv, 5.4), (5.4, 7.5, 10.6), {"west": side, "east": tin, "up": tin}),
              box((10.6, lv, 5.4), (11, 7.5, 10.6), {"east": side, "west": tin, "up": tin}),
              box((4.8, 7.2, 4.8), (11.2, 7.6, 11.2), {"north": tin, "south": tin, "east": tin, "west": tin}),
              # the lid, peeled back
              box((5, 7.5, 10.6), (11, 7.9, 16.6), tin, rot("x", 45, [8, 7.6, 10.8]))]
        ms.append(el)
    disp = display(10, 8)
    item_def("canned_peaches", use_stages(32, [model(f"canned_peaches_{k}", S, e, disp) for k, e in enumerate(ms)]))


def respirator():
    S = Sheet("respirator_3d", frames=12, frametime=3)
    rubber = S.cell("rubber", solid((58, 60, 62), 12, 0.2))
    rubber2 = S.cell("rubber2", solid((74, 76, 78), 12, 0.25))

    def filt(f, rng):                                                      # the filter's grille, darkening as it breathes in
        y, x = grid()
        b = 0.75 + 0.25 * math.sin(f / 12 * 2 * math.pi)
        a = fill((150 * b + 30, 128 * b + 24, 70 * b + 18))
        a[..., :3] += grain(rng, 14)
        holes = ((x.astype(int) % 3 == 1) & (y.astype(int) % 3 == 1)) & (np.hypot(x - 7.5, y - 7.5) < 6.5)
        a[holes, :3] = 20 + 30 * (1 - b)
        a[np.hypot(x - 7.5, y - 7.5) > 7.2, :3] = (90, 82, 52)
        return a
    grille = S.cell("filter", filt)
    can = S.cell("can", solid((168, 146, 82), 14, 0.15))
    strap = S.cell("strap", solid((40, 40, 42), 8, 0.3))

    def valve(f, rng):
        y, x = grid()
        b = 0.5 + 0.5 * math.sin(f / 12 * 2 * math.pi + 2)
        a = fill((48, 50, 52))
        slots = (y.astype(int) % 4 == 1) & (x > 3) & (x < 12)
        a[slots, :3] = 20 + 50 * b
        return a
    val = S.cell("valve", valve)
    S.save()
    el = [box((4.5, 2, 7), (11.5, 9, 10), rubber),
          box((5.5, 9, 7.5), (10.5, 11, 10), rubber),
          box((6.5, 5.5, 5.5), (9.5, 10.5, 7), rubber2),                    # over the nose
          box((6.25, 1.5, 5.75), (9.75, 4.75, 7), {"north": val, "south": rubber2, "east": rubber2, "west": rubber2, "up": rubber2, "down": rubber2}),
          box((1.5, 2.25, 5.5), (5, 6.75, 9.5), {"west": grille, "north": can, "south": can, "up": can, "down": can, "east": can}),
          box((11, 2.25, 5.5), (14.5, 6.75, 9.5), {"east": grille, "north": can, "south": can, "up": can, "down": can, "west": can}),
          box((4, 7, 10), (4.6, 8, 15.5), strap), box((11.4, 7, 10), (12, 8, 15.5), strap),
          box((4, 7, 15), (12, 8, 15.6), strap)]
    disp = display(11, 13)
    disp["head"] = {"rotation": [0, 0, 0], "translation": [0, -0.5, -7], "scale": [1, 1, 1]}
    item_def("respirator", model("respirator", S, el, disp))


def momos_bell():
    S = Sheet("momos_bell_3d", frames=8, frametime=5)

    def brass(cracks):
        def d(f, rng):
            y, x = grid()
            a = fill((168, 132, 66))
            a[..., :3] += grain(rng, 16) + (soft_noise(rng)[..., None] - 0.5) * 30
            ph = f / 8 * 2 * math.pi
            gl = np.abs(x - (8 + 6 * math.sin(ph))) < 1.2                  # light sliding over the brass
            a[gl, :3] = a[gl, :3] * 0.6 + 100
            tarn = soft_noise(np.random.default_rng(3), scale=3) > 0.72
            a[tarn, :3] = (88, 104, 82)                                    # verdigris
            if cracks:
                im = Image.new("L", (P * 4, P * 4))
                dr = ImageDraw.Draw(im)
                r2 = np.random.default_rng(cracks)
                for _ in range(cracks * 2):
                    x0, y0 = r2.random() * 64, 64
                    pts = [(x0, y0)]
                    for _ in range(4):
                        x0 += (r2.random() - 0.5) * 18
                        y0 -= r2.random() * 16
                        pts.append((x0, y0))
                    dr.line(pts, fill=255, width=3)
                c = np.asarray(im.resize((P, P), Image.BILINEAR), float) > 70
                a[c, :3] = (40, 30, 18)
            return shade_edges(a, 0.15)
        return d
    bodies = [S.cell(f"brass{c}", brass(c)) for c in (0, 1, 3)]
    inner = S.cell("inner", solid((38, 30, 18), 8))
    wood = S.cell("wood", solid((92, 56, 34), 14, 0.2, spots=((70, 42, 24), 0.75)))
    iron = S.cell("iron", solid((52, 50, 50), 10))
    S.save()
    stages = []
    for bi, body in enumerate(bodies):
        sways = []
        for sx in (-0.7, 0, 0.7):
            b = {"north": body, "south": body, "east": body, "west": body, "up": body, "down": inner}
            el = [box((4, 0, 4), (12, 1.5, 12), b),
                  box((4.75, 1.5, 4.75), (11.25, 4.5, 11.25), b),
                  box((5.5, 4.5, 5.5), (10.5, 6.75, 10.5), b),
                  box((6.5, 6.75, 6.5), (9.5, 7.75, 9.5), b),
                  box((7.25, 7.75, 7.25), (8.75, 13, 8.75), wood),
                  box((6.75, 13, 6.75), (9.25, 14.75, 9.25), wood),
                  box((7.5 + sx, -1.25, 7.5), (8.5 + sx, 0.25, 8.5), iron)]          # the clapper, just showing under the rim
            sways.append(model(f"momos_bell_{bi}_{len(sways)}", S, el, display(14.75, 8)))
        stages.append(wobble([sways[1], sways[0], sways[1], sways[2]]))
    item_def("momos_bell", damage_stages(stages))


def wall_chalk():
    S = Sheet("wall_chalk_3d")

    def chalk(f, rng):
        a = fill((236, 234, 226))
        a[..., :3] += grain(rng, 18) - (soft_noise(rng)[..., None] * 16)
        return a
    c = S.cell("chalk", chalk)

    def tip(f, rng):
        a = chalk(f, rng)
        a[..., :3] *= 0.92
        return a
    t = S.cell("tip", tip)
    paper = S.cell("paper", label((176, 186, 200), lambda a, x, y: a.__setitem__((np.abs(y - 8) < 1, slice(0, 3)), (120, 132, 150))))
    S.save()
    stages = []
    for L in (11, 8.5, 6, 3.5):
        el = [box((7, 0, 7), (9, L, 9), {"north": c, "south": c, "east": c, "west": c, "down": c, "up": t}),
              box((7.25, L, 7.25), (8.75, L + 0.75, 8.75), t)]
        if L > 6:
            el.append(box((6.9, 1, 6.9), (9.1, 4, 9.1), {"north": paper, "south": paper, "east": paper, "west": paper}))
        stages.append(model(f"wall_chalk_{len(stages)}", S, el, display(12, 4, "stick")))
    item_def("wall_chalk", damage_stages(stages))


def lost_compass():
    S = Sheet("lost_compass_3d", grid=6, px=24)
    p = 24

    def dial(angle):
        def d(f, rng):
            y, x = np.mgrid[0:p, 0:p].astype(float)
            a = np.zeros((p, p, 4))
            a[..., :3] = (226, 216, 186)
            a[..., 3] = 255
            a[..., :3] += (rng.random((p, p, 1)) - 0.5) * 12
            r = np.hypot(x - 11.5, y - 11.5)
            a[r > 10.5, :3] = (150, 116, 56)                               # the brass bezel
            for k in range(8):                                             # ticks round the edge
                th = k / 8 * 2 * math.pi
                m = (np.abs(np.arctan2(y - 11.5, x - 11.5) - math.atan2(math.sin(th), math.cos(th))) < 0.08) & (r > 8) & (r < 10.3)
                a[m, :3] = (80, 60, 40)
            # the needle: red half one way, dark half the other
            dx, dy = math.sin(angle), -math.cos(angle)
            t = (x - 11.5) * dx + (y - 11.5) * dy
            n = np.abs((x - 11.5) * dy - (y - 11.5) * dx)
            half = n < (1.6 * (1 - np.abs(t) / 8.5))
            a[half & (t > 0) & (np.abs(t) < 8.5), :3] = (190, 40, 30)
            a[half & (t <= 0) & (np.abs(t) < 8.5), :3] = (50, 52, 60)
            a[r < 1.2, :3] = (120, 100, 60)
            a[..., :3] = a[..., :3] * 0.85 + 30                            # under old, foggy glass
            return a
        return d
    dials = [S.cell(f"dial{k}", dial(k / 16 * 2 * math.pi)) for k in range(16)]
    brass = S.cell("brass", lambda f, rng: shade_edges(np.concatenate([np.full((p, p, 3), (164, 124, 60)) + (rng.random((p, p, 1)) - 0.5) * 30,
                                                                       np.full((p, p, 1), 255)], -1), 0.15, p))

    def lid(f, rng):
        y, x = np.mgrid[0:p, 0:p].astype(float)
        a = np.concatenate([np.full((p, p, 3), (140, 104, 50)) + (rng.random((p, p, 1)) - 0.5) * 26, np.full((p, p, 1), 255)], -1)
        r = np.hypot(x - 11.5, y - 11.5)
        a[(r > 7) & (r < 8), :3] = (110, 80, 36)                          # an engraved ring, worn smooth
        a[r < 2.5, :3] = (110, 80, 36)
        return a
    ld = S.cell("lid", lid)
    S.save()
    disp = display(9, 8.5, "flat")
    ms = []
    for k, dl in enumerate(dials):
        el = [box((4, 0, 4), (12, 1.5, 12), {"up": dl, "down": brass, "north": brass, "south": brass, "east": brass, "west": brass}),
              box((3.75, 1.5, 3.75), (12.25, 2, 4.25), brass), box((3.75, 1.5, 11.75), (12.25, 2, 12.25), brass),
              box((3.75, 1.5, 4.25), (4.25, 2, 11.75), brass), box((11.75, 1.5, 4.25), (12.25, 2, 11.75), brass),
              box((4, 1.5, 3), (12, 2.25, 3.75), brass),
              box((4, 2, 3), (12, 10, 3.6), {"south": ld, "north": brass, "east": brass, "west": brass, "up": brass, "down": brass},
                  rot("x", -22.5, [8, 2, 3.4])),                           # the lid, open, leaning back
              box((7.25, 0.5, 12), (8.75, 1.25, 13.25), brass)]
        ms.append(model(f"lost_compass_{k}", S, el, disp))
    item_def("lost_compass", {"type": "minecraft:range_dispatch", "property": "minecraft:compass", "target": "none", "wobble": True,
                              "entries": [{"threshold": k / 16, "model": ms[k]} for k in range(1, 16)], "fallback": ms[0]})


def glow_crystal(base, core, f, rng, frames, phase=0.0):
    y, x = grid()
    b = 0.6 + 0.4 * math.sin(f / frames * 2 * math.pi + phase)
    a = fill(base, 225)
    a[..., :3] += grain(rng, 12)
    streak = np.abs((x * 0.6 + y) - 10) < 2.4
    a[streak, :3] = a[streak, :3] * (1 - 0.6 * b) + np.array(core) * 0.6 * b
    cen = np.abs(x - 7.5) < 2
    a[cen, :3] = a[cen, :3] * (1 - 0.45 * b) + np.array(core) * 0.45 * b
    return shade_edges(a, 0.2)


def wayfinding_shard():
    S = Sheet("wayfinding_shard_3d", frames=16, frametime=2)
    c1 = S.cell("c1", lambda f, rng: glow_crystal((96, 150, 156), (210, 250, 240), f, rng, 16))
    c2 = S.cell("c2", lambda f, rng: glow_crystal((80, 128, 140), (200, 246, 236), f, rng, 16, 1.6))
    rock = S.cell("rock", solid((70, 68, 66), 18, 0.2))
    S.save()
    el = [box((6.5, 1, 6.5), (9.5, 13, 9.5), c1, rot("z", 22.5, [8, 1, 8]), light=10),
          box((7.25, 13, 7.25), (8.75, 14.5, 8.75), c1, rot("z", 22.5, [8, 1, 8]), light=10),
          box((5, 1, 6.75), (7.25, 8, 9), c2, rot("z", -22.5, [6, 1, 8]), light=8),
          box((8.25, 1, 8.5), (10.25, 7, 10.5), c2, rot("x", 22.5, [9, 1, 9]), light=8),
          box((4.5, 0, 5), (11.5, 1.5, 11), rock)]
    item_def("wayfinding_shard", model("wayfinding_shard", S, el, display(14.5, 7)))


def humming_stone():
    S = Sheet("humming_stone_3d", frames=16, frametime=2)

    def stone(phase):
        def d(f, rng):
            y, x = grid()
            a = fill((92, 90, 98))
            a[..., :3] += grain(rng, 16) + (soft_noise(rng)[..., None] - 0.5) * 36
            b = 0.5 + 0.5 * math.sin(f / 16 * 2 * math.pi + phase)
            veins = np.abs(np.sin(x * 0.9 + np.sin(y * 0.7) * 2.2)) < 0.16           # winding grooves, glowing
            a[veins, :3] = np.array([60, 52, 76]) * (1 - b) + np.array([186, 160, 250]) * b
            return shade_edges(a, 0.12)
        return d
    s1, s2 = S.cell("s1", stone(0)), S.cell("s2", stone(1.3))
    S.save()
    jit = []
    for dx, dz in ((0, 0), (0.18, -0.12), (-0.15, 0.1), (0.1, 0.16)):
        el = [box((4 + dx, 1, 5 + dz), (12 + dx, 6, 11 + dz), s1, light=6),
              box((5 + dx, 0, 6 + dz), (11 + dx, 7, 10 + dz), s2, light=6),
              box((4.5 + dx, 1.5, 4.25 + dz), (11.5 + dx, 5.5, 11.75 + dz), s2, light=6),
              box((3.5 + dx, 2, 6 + dz), (12.5 + dx, 5, 10 + dz), s1, light=6)]
        jit.append(model(f"humming_stone_{len(jit)}", S, el, display(7, 9)))
    item_def("humming_stone", wobble(jit))


def hollow_feather():
    S = Sheet("hollow_feather_3d", frames=12, frametime=3)

    def vane(f, rng):
        y, x = grid()
        a = np.zeros((P, P, 4))
        width = 6.2 * np.sin(np.clip((P - y) / P, 0, 1) * math.pi) ** 0.8
        m = np.abs(x - 7.5) < width
        ph = f / 12 * 2 * math.pi
        hue = 0.5 + 0.5 * np.sin(y / 3 + x / 5 + ph)                        # a pale sheen, sliding up and down it
        col = np.stack([168 - 24 * hue, 176 - 6 * hue, 192 + 26 * hue], -1)
        barbs = (np.sin((y + np.abs(x - 7.5) * 0.8) * 2.2) > 0.6)
        col = col * (1 - 0.12 * barbs[..., None])
        a[m, :3] = col[m]
        a[m, 3] = 235
        edge = m & ~(np.abs(x - 7.5) < width - 1.1)
        col[edge] *= 0.7
        a[m, :3] = col[m]
        notch = (np.abs(y - 9) < 0.5) & (x < 6)
        a[notch, 3] = 0
        a[np.abs(x - 7.5) < 0.5, :3] = (200, 196, 186)
        a[np.abs(x - 7.5) < 0.5, 3] = 255
        return a
    v = S.cell("vane", vane)
    quill = S.cell("quill", solid((214, 206, 188), 8, 0.1))
    S.save()
    sway = []
    for dx in (0, 0.5, -0.5):
        el = [box((7.75 + dx, 0, 7.75), (8.25 + dx, 4, 8.25), quill, rot("z", -22.5, [8, 0, 8])),
              box((3 + dx, 2, 7.95), (13 + dx, 15, 8.05), {"north": v, "south": v}, rot("z", -22.5, [8, 0, 8]), shade=False)]
        sway.append(model(f"hollow_feather_{len(sway)}", S, el, display(14, 9, "stick")))
    item_def("hollow_feather", wobble([sway[0], sway[1], sway[0], sway[2]]))


def sodium_ember():
    S = Sheet("sodium_ember_3d", frames=12, frametime=2)

    def ember(f, rng):
        y, x = grid()
        b = 0.7 + 0.3 * math.sin(f / 12 * 2 * math.pi) + 0.1 * math.sin(f * 2.7)
        n = soft_noise(rng, scale=3)
        a = fill((255, 150 * b + 60, 30 * b + 10))
        a[..., :3] *= (0.75 + 0.35 * n * b)[..., None]
        crust = n < 0.3
        a[crust, :3] = (90, 50, 30)
        return a
    e = S.cell("ember", ember)

    def flame(f, rng):
        y, x = grid()
        a = np.zeros((P, P, 4))
        sway = math.sin(f / 12 * 2 * math.pi) * 1.5
        width = 5 * ((y / P) ** 1.3)
        m = np.abs(x - 7.5 - sway * (1 - y / P)) < width
        a[m, :3] = np.stack([np.full((P, P), 255), 230 - (P - y) * 6, 60 + y * 4], -1)[m]
        a[m, 3] = np.clip(120 + y * 8, 0, 230)[m]
        return a
    fl = S.cell("flame", flame)
    S.save()
    tongues = []
    for h in (3, 4.25, 2.25, 3.75):
        el = [box((6, 0, 6), (10, 3, 10), e, light=15),
              box((6.5, 3, 6.75), (9.5, 4.25, 9.25), e, light=15),
              box((5.25, 0.5, 6.75), (10.75, 2.5, 9.25), e, light=15),
              box((6.75, 4.25, 7.95), (9.25, 4.25 + h, 8.05), {"north": fl, "south": fl}, light=15, shade=False),
              box((7.95, 4.25, 6.75), (8.05, 4.25 + h, 9.25), {"east": fl, "west": fl}, light=15, shade=False)]
        tongues.append(model(f"sodium_ember_{len(tongues)}", S, el, display(8.5, 6)))
    item_def("sodium_ember", wobble(tongues))


def almond_milk():
    S = Sheet("almond_milk_3d", frames=8, frametime=3)
    milk = (246, 243, 234)
    full, mid, low = (S.cell(k, liquid_side(milk, lv, tint=(236, 240, 242), glass_a=110)) for k, lv in [("full", 0.92), ("mid", 0.55), ("low", 0.22)])
    top = S.cell("top", glass((236, 240, 242), 140))
    foil = S.cell("foil", solid((196, 206, 220), 22, 0.2))

    def mk(a, x, y):                                                       # a blue band with an almond on it
        a[..., :3] = (90, 132, 190)
        m = (((x - 8) / 3.4) ** 2 + ((y - 8) / 2.2) ** 2) < 1
        a[m, :3] = (176, 120, 72)
        a[(y < 2) | (y > 13), :3] = (240, 240, 236)
    lab = S.cell("label", label((90, 132, 190), mk))
    S.save()
    ms = []
    for side in (full, mid, low):                                          # a squat, wide-mouthed 1930s milk bottle
        ms.append([box((5, 0, 5), (11, 7.5, 11), {"north": side, "south": side, "east": side, "west": side, "up": top, "down": top}),
                   box((5.5, 7.5, 5.5), (10.5, 9, 10.5), top),
                   box((6.25, 9, 6.25), (9.75, 11, 9.75), top),
                   box((6, 11, 6), (10, 12, 10), foil),
                   box((4.9, 2, 4.9), (11.1, 5, 11.1), {"north": lab, "south": lab, "east": lab, "west": lab})])
    disp = display(12, 6)
    item_def("almond_milk", use_stages(32, [model(f"almond_milk_{k}", S, e, disp) for k, e in enumerate(ms)]))


def tin_whistle():
    S = Sheet("tin_whistle_3d", frames=8, frametime=3)

    def tin(f, rng):
        y, x = grid()
        a = fill((176, 182, 190))
        a[..., :3] += grain(rng, 14)
        gl = np.abs(x - (2 + f * 1.6) % P) < 1.2                            # a glint running along the tin
        a[gl, :3] = 235
        return shade_edges(a, 0.2)
    t = S.cell("tin", tin)
    red = S.cell("red", solid((180, 40, 36), 12))
    hole = S.cell("hole", lambda f, rng: (lambda a, y, x: (a.__setitem__((((x.astype(int) % 5) == 2) & (np.abs(y - 7.5) < 1.5), slice(0, 3)), 30), a)[1])(tin(f, rng), *grid()))
    S.save()
    el = [box((7, 1, 7), (9, 14, 9), {"north": hole, "south": t, "east": t, "west": t, "up": t, "down": t}),
          box((7.25, 14, 6.5), (8.75, 16, 9), red), box((6.75, 0, 6.75), (9.25, 1, 9.25), t)]
    item_def("tin_whistle", model("tin_whistle", S, el, display(16, 3, "stick")))


def film_splicer():
    S = Sheet("film_splicer_3d", frames=8, frametime=2)
    steel = S.cell("steel", solid((150, 154, 160), 14, 0.2))

    def film(f, rng):
        y, x = grid()
        a = fill((40, 34, 30), 240)
        off = f * 2
        frames = ((y + off) % 8) < 6
        a[frames & (np.abs(x - 7.5) < 4), :3] = (200, 180, 140)            # little frames, scrolling through
        a[(np.abs(x - 7.5) > 5.5) & (((y + off) % 3) < 1), :3] = (230, 226, 210)   # sprocket holes
        return a
    fm = S.cell("film", film)
    knob = S.cell("knob", solid((170, 40, 36), 12))
    S.save()
    el = [box((3, 0, 4), (13, 1.5, 12), steel), box((4, 1.5, 6.5), (12, 2, 9.5), {"up": fm, "north": fm, "south": fm, "east": fm, "west": fm}),
          box((4, 2, 5), (5, 6, 6), steel), box((4, 5, 5), (13, 6, 6), steel, rot("z", -22.5, [4.5, 5.5, 5.5])),
          box((11, 6, 4.5), (13, 8, 6.5), knob)]
    item_def("film_splicer", model("film_splicer", S, el, display(8, 10, "flat")))


def clay_mallet():
    S = Sheet("clay_mallet_3d", frames=8, frametime=4)

    def clay(f, rng):
        a = fill((214, 104, 104))
        a[..., :3] += grain(rng, 16) + (soft_noise(rng)[..., None] - 0.5) * 30
        a[..., :3] *= 1 + 0.04 * math.sin(f / 8 * 2 * math.pi)
        return shade_edges(a, 0.15)
    head = S.cell("clay", clay)
    wood = S.cell("wood", solid((150, 110, 70), 14))
    band = S.cell("band", solid((90, 90, 96), 10))
    S.save()
    sq = []
    for k, (sx, sy) in enumerate(((0, 0), (0.4, -0.3), (-0.2, 0.2))):           # the head squashes and springs back, cartoon-soft
        el = [box((7.25, 0, 7.25), (8.75, 11, 8.75), wood),
              box((3 - sx, 11 + sy, 5 + sx), (13 + sx, 17 - sy, 11 - sx), head),
              box((7, 10.5, 7), (9, 11.5, 9), band)]
        sq.append(model(f"clay_mallet_{k}", S, el, display(17, 10, "stick")))
    item_def("clay_mallet", wobble([sq[0], sq[1], sq[0], sq[2]]))


def picnic_basket():
    S = Sheet("picnic_basket_3d")

    def wicker(f, rng):
        y, x = grid()
        a = fill((190, 146, 86))
        a[(((x.astype(int) + (y.astype(int) // 3) * 2) % 4) < 2), :3] *= 0.8
        a[..., :3] += grain(rng, 14)
        return shade_edges(a, 0.15)
    wk = S.cell("wicker", wicker)
    cloth = S.cell("cloth", lambda f, rng: (lambda a, y, x: (a.__setitem__(((((x // 3) + (y // 3)) % 2) == 0, slice(0, 3)), (200, 50, 50)), a)[1])(
        solid((240, 236, 226), 8, 0.1)(f, rng), *grid()))
    bread = S.cell("bread", solid((206, 160, 96), 16))
    S.save()
    ms = []
    for k, lid in enumerate((2.5, 1.5, 0.5)):
        el = [box((3, 0, 4), (13, 7, 12), wk), box((3.5, 7, 4.5), (12.5, 7 + lid, 11.5), cloth),
              box((4, 7, 7.5), (5, 13, 8.5), wk), box((11, 7, 7.5), (12, 13, 8.5), wk), box((4, 12, 7.5), (12, 13, 8.5), wk)]
        if lid > 1:
            el.append(box((9, 7, 5), (12, 9.5, 7), bread))
        ms.append(el)
    disp = display(13, 10)
    item_def("picnic_basket", use_stages(32, [model(f"picnic_basket_{k}", S, e, disp) for k, e in enumerate(ms)]))


def pocket_sunbeam():
    S = Sheet("pocket_sunbeam_3d", frames=12, frametime=2)

    def light(f, rng):
        y, x = grid()
        b = 0.75 + 0.25 * math.sin(f / 12 * 2 * math.pi)
        a = fill((255, 220 * b + 30, 120 * b), 220)
        r = np.hypot(x - 7.5, y - 7.5)
        a[..., :3] += (8 - np.minimum(r, 8))[..., None] * 6
        rays = (np.abs(np.sin(np.arctan2(y - 7.5, x - 7.5) * 4 + f * 0.5)) > 0.9)
        a[rays, :3] = 255
        return a
    lt = S.cell("light", light)
    gl = S.cell("glass", glass((240, 236, 210), 90))
    lid = S.cell("lid", solid((180, 150, 80), 18, 0.2))
    S.save()
    el = [box((6, 1, 6), (10, 8, 10), lt, light=15), box((5, 0, 5), (11, 9, 11), gl),
          box((5.5, 9, 5.5), (10.5, 10.5, 10.5), lid), box((6.5, 10.5, 6.5), (9.5, 11, 9.5), lid)]
    item_def("pocket_sunbeam", model("pocket_sunbeam", S, el, display(11, 6)))


for fn in (tin_whistle, film_splicer, clay_mallet, picnic_basket, pocket_sunbeam, almond_milk, almond_water, stillwater_vial, old_medicine, crackers, old_bread, canned_peaches, respirator, momos_bell, wall_chalk,
           lost_compass, wayfinding_shard, humming_stone, hollow_feather, sodium_ember):
    fn()
    print("made", fn.__name__)
