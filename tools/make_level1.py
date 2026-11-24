#!/usr/bin/env python3
"""Level 1: a half-empty, endless concrete parking garage. Bare grey concrete walls with cracks
(clean: no stains), rough board-marked ceilings, big square pillars with the floor's letter painted on,
white parking lines, shallow puddles everywhere, fluorescent tubes (lit and dead), grey ducts, red
sprinkler pipes and cable trays under the ceiling, exit signs (some in a script nobody can read,
made up for the place), plain white doors, working wall outlets, locked maintenance lockers, and
the steel stairwell door between Level 0 and here.

    python3 tools/make_level1.py
"""
import json
import math

import numpy as np
from PIL import Image, ImageDraw, ImageFont

from modelkit import R, ROT, Sheet, box, rot, fill, grain, grid, model, scaled_display, soft_noise, solid, w

P = 32
BT = R + "textures/block/"
lang = json.load(open(R + "lang/en_us.json"))
FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"


def save(name, a):
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).save(BT + name + ".png")


def concrete(rng, base=(128, 128, 124), amt=18, p=P):
    a = fill(base, p)
    a[..., :3] += grain(rng, amt, p)
    n = soft_noise(rng, p, 4)
    a[..., :3] *= (0.96 + 0.08 * n[..., None])
    pores = rng.random((p, p)) > 0.985                                         # a few faint pinholes, no more
    a[pores, :3] *= 0.9
    return a


def cracks(a, rng, count=2, p=P):
    img = Image.new("L", (p * 4, p * 4), 0)
    d = ImageDraw.Draw(img)
    for _ in range(count):
        x, y = rng.random() * p * 4, rng.random() * p * 4
        ang = rng.random() * math.pi * 2
        pts = [(x, y)]
        for _ in range(9):
            ang += (rng.random() - 0.5) * 1.1
            x += math.cos(ang) * p * 0.45
            y += math.sin(ang) * p * 0.45
            pts.append((x, y))
        d.line(pts, fill=255, width=3)
        if rng.random() < 0.7:                                                  # a branch
            bx, by = pts[4]
            d.line([(bx, by), (bx + (rng.random() - 0.5) * p * 2, by + rng.random() * p * 1.5)], fill=255, width=2)
    m = np.asarray(img.resize((p, p), Image.BILINEAR), float) / 255
    a[..., :3] *= (1 - 0.55 * m[..., None])
    return a


def stains(a, rng, p=P):
    y, x = grid(p)
    for _ in range(3):
        cx = rng.random() * p
        wdt = 2 + rng.random() * 4
        top = rng.random() * p * 0.3
        streak = (np.abs(x - cx) < wdt * (1 - (y - top) / (p * 1.2))) & (y > top)
        a[streak, :3] *= 0.84
    return a


def tex(name, draw, seed):
    save(name, draw(np.random.default_rng(seed)))


def simple(name, title, blockstate=None, item_model=None):
    w(R + f"blockstates/{name}.json", blockstate or {"variants": {"": {"model": f"backrooms:block/{name}"}}})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": item_model or f"backrooms:block/{name}"}})
    lang[f"block.backrooms.{name}"] = title


def cube_all(name, title, t=None):
    w(R + f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{t or name}"}})
    simple(name, title)


# ----------------------------------------------------------------------------- concrete

tex("l1_concrete", lambda r: concrete(r, (124, 124, 120)), 1)
tex("l1_wall", lambda r: concrete(r, (138, 137, 132)), 2)
tex("l1_wall_cracked", lambda r: cracks(concrete(r, (136, 135, 130)), r, 3), 3)
tex("l1_wall_crack2", lambda r: cracks(concrete(r, (140, 139, 134)), r, 2), 4)


def ceiling(r):
    a = concrete(r, (112, 112, 110), 14)
    y, x = grid(P)
    a[(y % 8) == 0, :3] *= 0.8                                                  # the marks of the formwork boards
    return a


tex("l1_ceiling", ceiling, 5)


def floor_line(r):
    a = concrete(r, (124, 124, 120))
    y, x = grid(P)
    band = np.abs(x - P / 2 + 0.5) < P * 0.22
    a[band, :3] = a[band, :3] * 0.2 + 180                                        # worn white paint
    worn = r.random((P, P)) > 0.85
    a[band & worn, :3] *= 0.7
    return a


tex("l1_floor_line", floor_line, 6)
for n, t in (("l1_concrete", "Garage Concrete"), ("l1_wall", "Bare Concrete Wall"), ("l1_wall_cracked", "Cracked Concrete Wall"),
             ("l1_wall_crack2", "Fractured Concrete Wall"), ("l1_ceiling", "Garage Ceiling")):
    cube_all(n, t)
w(R + "models/block/l1_floor_line.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {
    "top": "backrooms:block/l1_floor_line", "side": "backrooms:block/l1_concrete", "bottom": "backrooms:block/l1_concrete"}})
simple("l1_floor_line", "Parking Line", {"variants": {"axis=z": {"model": "backrooms:block/l1_floor_line"},
                                                      "axis=x": {"model": "backrooms:block/l1_floor_line", "y": 90}}})
lang["block.backrooms.l1_floor_line"] = "Parking Line"

# stairs and slabs for the ramps and stairwells
import glob
import zipfile as vanilla

_jar = glob.glob(".gradle/loom-cache/minecraftMaven/net/minecraft/minecraft-merged-*/26.3/minecraft-merged-*-26.3.jar")[0]
zf = vanilla.ZipFile(_jar)
stairs_state = json.loads(zf.read("assets/minecraft/blockstates/stone_stairs.json"))
st = json.dumps(stairs_state).replace("minecraft:block/stone_stairs_inner", "backrooms:block/l1_concrete_stairs_inner") \
    .replace("minecraft:block/stone_stairs_outer", "backrooms:block/l1_concrete_stairs_outer").replace("minecraft:block/stone_stairs", "backrooms:block/l1_concrete_stairs")
t = {"bottom": "backrooms:block/l1_concrete", "top": "backrooms:block/l1_concrete", "side": "backrooms:block/l1_concrete"}
w(R + "models/block/l1_concrete_stairs.json", {"parent": "minecraft:block/stairs", "textures": t})
w(R + "models/block/l1_concrete_stairs_inner.json", {"parent": "minecraft:block/inner_stairs", "textures": t})
w(R + "models/block/l1_concrete_stairs_outer.json", {"parent": "minecraft:block/outer_stairs", "textures": t})
simple("l1_concrete_stairs", "Garage Concrete Stairs", json.loads(st))
w(R + "models/block/l1_concrete_slab.json", {"parent": "minecraft:block/slab", "textures": t})
w(R + "models/block/l1_concrete_slab_top.json", {"parent": "minecraft:block/slab_top", "textures": t})
simple("l1_concrete_slab", "Garage Concrete Slab", {"variants": {"type=bottom": {"model": "backrooms:block/l1_concrete_slab"},
                                                                 "type=top": {"model": "backrooms:block/l1_concrete_slab_top"},
                                                                 "type=double": {"model": "backrooms:block/l1_concrete"}}})


# ----------------------------------------------------------------------------- pillars: raw or painted, with the floor's letter

def pillar(col, band=None):
    def d(r):
        a = concrete(r, col, 16)
        if band:
            y, x = grid(P)
            kick = y > P * 0.8
            a[kick, :3] = band                                                  # a painted kick band, striped
            a[kick & ((x + y) % 8 < 4), :3] = (30, 30, 30)
        return a
    return d


tex("l1_pillar", pillar((150, 150, 146)), 7)
tex("l1_pillar_painted", pillar((206, 206, 200), (220, 180, 40)), 8)
w(R + "models/block/l1_pillar.json", {"parent": "minecraft:block/cube_column", "textures": {"end": "backrooms:block/l1_concrete", "side": "backrooms:block/l1_pillar"}})
w(R + "models/block/l1_pillar_painted.json", {"parent": "minecraft:block/cube_column", "textures": {"end": "backrooms:block/l1_concrete", "side": "backrooms:block/l1_pillar_painted"}})
simple("l1_pillar", "Concrete Pillar")
simple("l1_pillar_painted", "Painted Concrete Pillar")
for i, letter in enumerate("ABCD"):
    name = f"l1_pillar_{letter.lower()}"
    rng = np.random.default_rng(20 + i)
    a = pillar((206, 206, 200))(rng)
    S = P * 4
    img = Image.new("L", (S, S), 0)
    d = ImageDraw.Draw(img)
    f = ImageFont.truetype(FONT, int(S * 0.66))
    tw = d.textlength(letter, font=f)
    d.text(((S - tw) / 2, S * 0.08), letter, font=f, fill=255)
    m = np.asarray(img.resize((P, P), Image.LANCZOS), float) / 255
    a[..., :3] = a[..., :3] * (1 - m[..., None]) + np.array([40, 40, 44]) * m[..., None]
    save(name, a)
    w(R + f"models/block/{name}.json", {"parent": "minecraft:block/cube_column", "textures": {"end": "backrooms:block/l1_concrete", "side": f"backrooms:block/{name}"}})
    simple(name, f"Pillar (Floor {letter})")


# ----------------------------------------------------------------------------- puddles: a thin film of standing water

def puddle(r):
    y, x = grid(P)
    a = np.zeros((P, P, 4))
    a[..., 0], a[..., 1], a[..., 2] = 150, 158, 160
    a[..., :3] += grain(r, 8, P)
    n = soft_noise(r, P, 3)
    a[..., 3] = 150 + 60 * n
    shine = (np.abs((x - y) % 16 - 8) < 1) & (n > 0.55)
    a[shine, :3] = 220
    return a


tex("l1_puddle", puddle, 9)
w(R + "models/block/l1_puddle.json", {"parent": "minecraft:block/block", "textures": {"t": "backrooms:block/l1_puddle", "particle": "backrooms:block/l1_puddle"},
                                      "elements": [{"from": [0, 0, 0], "to": [16, 0.4, 16], "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#t"},
                                                                                                    "down": {"uv": [0, 0, 16, 16], "texture": "#t"}}}]})
simple("l1_puddle", "Puddle")

# ----------------------------------------------------------------------------- shaped things

S = Sheet("level1", grid=8, px=32)


def c(key, col, **kw):
    return S.cell(key, solid(col, kw.get("amt", 12), kw.get("edge", 0.15), felt=kw.get("felt", 0.05)))


steel = c("steel", (168, 172, 176), amt=16, edge=0.2)
dark = c("dark", (60, 62, 66))
duct = c("duct", (150, 154, 158), amt=10, edge=0.3)
red = c("red", (178, 38, 34))
white = c("white", (226, 226, 220), amt=8)
def tube_on_tex(f, rng, p):
    a = fill((235, 245, 255), p)
    return a


tube_on = S.cell("tube_on", tube_on_tex)
tube_off = c("tube_off", (150, 156, 160), amt=8)
green = c("green", (40, 140, 70))
plastic = c("plastic", (236, 232, 222), amt=6)
def socket_tex(f, rng, p):
    y, x = grid(p)
    a = solid((236, 232, 222), 6, 0.2)(f, rng, p)
    slots = ((np.abs(x - p * 0.38) < 1.5) | (np.abs(x - p * 0.62) < 1.5)) & (np.abs(y - p * 0.45) < 4)
    a[slots, :3] = 30
    return a


socket = S.cell("socket", socket_tex)
locker = c("locker", (96, 110, 92), amt=14, edge=0.2)
lock = c("lock", (190, 160, 70), amt=16)
steel_door = c("steel_door", (120, 124, 128), amt=14, edge=0.2)


def exit_face(glyphs, arrow):
    def d(f, rng, p):
        Sx = p * 8
        img = Image.new("RGBA", (Sx, Sx), (30, 130, 70, 255))
        dr = ImageDraw.Draw(img)
        dr.rectangle([6, 6, Sx - 7, Sx - 7], outline=(230, 240, 230, 255), width=6)
        if glyphs:                                                              # a script nobody can read (made up for the place)
            for k in range(4):
                x0 = Sx * (0.12 + k * 0.19)
                rr = np.random.default_rng(k + 7)
                pts = [(x0 + rr.random() * Sx * 0.13, Sx * (0.2 + rr.random() * 0.36)) for _ in range(4)]
                dr.line(pts, fill=(240, 250, 240, 255), width=9)
                dr.ellipse([x0 + Sx * 0.03, Sx * 0.5, x0 + Sx * 0.08, Sx * 0.55], fill=(240, 250, 240, 255))
        else:
            fnt = ImageFont.truetype(FONT, int(Sx * 0.3))
            tw = dr.textlength("EXIT", font=fnt)
            dr.text(((Sx - tw) / 2, Sx * 0.14), "EXIT", font=fnt, fill=(240, 250, 240, 255))
        ay = Sx * 0.74
        if arrow < 0:
            dr.polygon([(Sx * 0.2, ay), (Sx * 0.4, ay - Sx * 0.12), (Sx * 0.4, ay + Sx * 0.12)], fill=(240, 250, 240, 255))
            dr.rectangle([Sx * 0.38, ay - Sx * 0.04, Sx * 0.8, ay + Sx * 0.04], fill=(240, 250, 240, 255))
        else:
            dr.polygon([(Sx * 0.8, ay), (Sx * 0.6, ay - Sx * 0.12), (Sx * 0.6, ay + Sx * 0.12)], fill=(240, 250, 240, 255))
            dr.rectangle([Sx * 0.2, ay - Sx * 0.04, Sx * 0.62, ay + Sx * 0.04], fill=(240, 250, 240, 255))
        return np.asarray(img.resize((p, p), Image.LANCZOS), float)
    return d


exit_l = S.cell("exit_l", exit_face(False, -1))
exit_r = S.cell("exit_r", exit_face(False, 1))
glyph_l = S.cell("glyph_l", exit_face(True, -1))
glyph_r = S.cell("glyph_r", exit_face(True, 1))


def door_face(f, rng, p):
    y, x = grid(p)
    a = solid((228, 228, 222), 6, 0.12)(f, rng, p)
    a[(np.abs(x - p * 0.8) < 1.5) & (np.abs(y - p * 0.55) < 1), :3] = (150, 150, 150)
    return a


door_c = S.cell("door", door_face)


def steel_face(f, rng, p):
    y, x = grid(p)
    a = solid((120, 124, 128), 12, 0.2)(f, rng, p)
    a[(y > p * 0.1) & (y < p * 0.22) & (np.abs(x - p / 2) < p * 0.3), :3] = (200, 160, 40)   # a yellow stencilled band
    a[(np.abs(x - p * 0.82) < 1.5) & (np.abs(y - p * 0.55) < 2), :3] = (60, 60, 60)
    return a


steel_face_c = S.cell("steel_face", steel_face)
S.save()


def facing(name, title, els, disp=0.7):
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


def axis_block(name, title, els_x):
    """Modelled along x; turned for z."""
    m = model(name, S, els_x)
    w(R + f"blockstates/{name}.json", {"variants": {"axis=x": {"model": m}, "axis=z": {"model": m, "y": 90}}})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": m}})
    lang[f"block.backrooms.{name}"] = title


# the fluorescent tube fitting: lit and dead, along x
for lit in (True, False):
    name = "l1_tube" + ("" if lit else "_off")
    els = [box((0, 14, 5), (16, 16, 11), steel), box((0.5, 12.5, 6.5), (15.5, 14, 9.5), tube_on if lit else tube_off, light=15 if lit else 0)]
    model(name, S, els)
w(R + "blockstates/l1_tube.json", {"variants": {f"axis={a},lit={l}": ({"model": "backrooms:block/l1_tube" + ("" if l == "true" else "_off")} | ({"y": 90} if a == "z" else {}))
                                                for a in ("x", "z") for l in ("true", "false")}})
w(R + "items/l1_tube.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/l1_tube"}})
lang["block.backrooms.l1_tube"] = "Fluorescent Tube"
axis_block("l1_duct", "Ventilation Duct", [box((0, 9, 3), (16, 16, 13), duct), box((0, 15.5, 7), (16, 16, 9), dark)])
axis_block("l1_sprinkler_pipe", "Sprinkler Pipe", [box((0, 13, 7), (16, 15, 9), red), box((7.5, 15, 7.5), (8.5, 16, 8.5), steel)])
axis_block("l1_cable_tray", "Cable Tray", [box((0, 13, 2), (16, 13.6, 14), steel), box((0, 13.6, 2), (16, 15, 2.6), steel), box((0, 13.6, 13.4), (16, 15, 14), steel),
                                           box((0, 13.6, 4), (16, 14.4, 12), dark)])
for name, title, face in (("l1_exit_sign_left", "Exit Sign (Left)", exit_l), ("l1_exit_sign_right", "Exit Sign (Right)", exit_r),
                          ("l1_glyph_sign_left", "Unreadable Sign (Left)", glyph_l), ("l1_glyph_sign_right", "Unreadable Sign (Right)", glyph_r)):
    facing(name, title, [box((1, 3, 15), (15, 13, 16), {"north": face, "south": dark, "east": dark, "west": dark, "up": dark, "down": dark}, light=8)])
facing("l1_door", "Plain Door", [box((0, 0, 14.5), (16, 32, 16), {"north": door_c, "south": white, "east": white, "west": white, "up": white, "down": white}),
                                 box((-1, 0, 14), (0, 33, 16), white), box((16, 0, 14), (17, 33, 16), white), box((-1, 32, 14), (17, 33, 16), white)])
facing("l1_stair_door", "Stairwell Door", [box((0, 0, 14.5), (16, 32, 16), {"north": steel_face_c, "south": steel_door, "east": steel_door, "west": steel_door,
                                                                             "up": steel_door, "down": steel_door}),
                                           box((-1, 0, 14), (0, 33, 16), dark), box((16, 0, 14), (17, 33, 16), dark), box((-1, 32, 14), (17, 33, 16), dark)])
facing("l1_outlet", "Wall Outlet", [box((5, 4, 15), (11, 12, 16), {"north": socket, "south": plastic, "east": plastic, "west": plastic, "up": plastic, "down": plastic})])
facing("l1_locker", "Maintenance Locker", [box((1, 0, 3), (15, 30, 16), {"north": locker, "south": locker, "east": locker, "west": locker, "up": locker, "down": locker}),
                                           box((3, 14, 2.5), (13, 15, 3), dark), box((11, 15, 2), (13, 18, 3), lock)], 0.5)
facing("l1_generator", "Level 1 Generator", [box((1, 0, 1), (15, 14, 15), {"north": exit_r, "south": steel, "east": steel, "west": steel, "up": steel, "down": steel})])

# ----------------------------------------------------------------------------- the cars: modern, boxy, unbranded, no plates (2 wide, 4 long)
V = Sheet("l1_cars", grid=4, px=32)
CAR = {"red": (168, 34, 32), "blue": (40, 70, 140), "white": (226, 226, 222), "black": (34, 34, 38)}
paint = {k: V.cell("car_" + k, solid(col, 10, 0.2, felt=0.03)) for k, col in CAR.items()}
vglass = V.cell("glass", lambda f, rng, p: (lambda a: (a.__setitem__((slice(None), slice(None), 3), 200), a)[1])(solid((60, 80, 96), 8, 0.25)(f, rng, p)))
vtyre = V.cell("tyre", lambda f, rng, p: (lambda y, x: (lambda a: (a.__setitem__(np.hypot(x - p / 2, y - p / 2) < p * 0.18, [150, 152, 156, 255]), a)[1])(fill((24, 24, 26), p)))(*grid(p)))
vblack = V.cell("black", solid((28, 28, 30), 8, 0.1))
vlight = V.cell("light", lambda f, rng, p: fill((250, 246, 220), p))
vtail = V.cell("tail", lambda f, rng, p: fill((200, 30, 30), p))
V.save()


def car_boxes(b):
    e = [((1.5, 4, 1), (30.5, 15, 63), b),                                       # the body
         ((3.5, 15, 18), (28.5, 25, 52), {"north": vglass, "south": vglass, "east": vglass, "west": vglass, "up": b, "down": b}),
         ((3, 24.5, 19), (29, 26, 51), b),
         ((1, 3, 0), (31, 8, 1.5), vblack), ((1, 3, 62.5), (31, 8, 64), vblack),
         ((3, 10, 0.5), (8, 13, 1.2), vlight), ((24, 10, 0.5), (29, 13, 1.2), vlight),
         ((3, 10, 62.8), (8, 13, 63.6), vtail), ((24, 10, 62.8), (29, 13, 63.6), vtail)]
    for z0 in (8, 46):
        for x0, x1 in ((0.5, 3.5), (28.5, 31.5)):
            e.append(((x0, 0, z0), (x1, 9, z0 + 9), {"east": vtyre, "west": vtyre, "north": vblack, "south": vblack, "up": vblack, "down": vblack}))
    return e


def slice_parts(boxes, cx, cz):
    parts = []
    for j in range(cz):
        for i in range(cx):
            x0c, z0c = i * 16, j * 16
            els = []
            for (f, t, uv) in boxes:
                x0, x1 = max(f[0], x0c), min(t[0], x0c + 16)
                z0, z1 = max(f[2], z0c), min(t[2], z0c + 16)
                if x1 - x0 < 0.01 or z1 - z0 < 0.01:
                    continue
                faces = ["up", "down"]
                if abs(x0 - f[0]) < 1e-6: faces.append("west")
                if abs(x1 - t[0]) < 1e-6: faces.append("east")
                if abs(z0 - f[2]) < 1e-6: faces.append("north")
                if abs(z1 - t[2]) < 1e-6: faces.append("south")
                els.append(box((x0 - x0c, f[1], z0 - z0c), (x1 - x0c, t[1], z1 - z0c), uv, faces=faces))
            parts.append(els)
    return parts


for k, cell in paint.items():
    name = f"l1_car_{k}"
    boxes = car_boxes(cell)
    variants = {}
    for p_, els in enumerate(slice_parts(boxes, 2, 4)):
        m = f"backrooms:block/{name}_p{p_}"
        w(R + f"models/block/{name}_p{p_}.json", {"textures": {"t": V.ref, "particle": V.ref}, "elements": els})
        for f, y in ROT.items():
            d = {"model": m}
            if y:
                d["y"] = y
            variants[f"facing={f},part={p_}"] = d
    w(R + f"blockstates/{name}.json", {"variants": variants})
    whole = [box(f, t, uv) for (f, t, uv) in boxes]
    lo = [min(e["from"][q] for e in whole) for q in range(3)]
    hi = [max(e["to"][q] for e in whole) for q in range(3)]
    sc = 44 / max(h - l for l, h in zip(lo, hi))
    for e in whole:
        for key in ("from", "to"):
            e[key] = [8 + (v - (lo[q] + hi[q]) / 2) * sc if q != 1 else (v - lo[1]) * sc for q, v in enumerate(e[key])]
    w(R + f"models/item/{name}.json", {"textures": {"t": V.ref, "particle": V.ref}, "elements": whole, "display": scaled_display(0.9)})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    lang[f"block.backrooms.{name}"] = f"Abandoned Car ({k.title()})"


# ----------------------------------------------------------------------------- the Gild Sector: warehouse floors, pale columns, steel beams,
# painted partitions, hanging panel lights, and crates

tex("l1_gild_floor", lambda r: concrete(r, (176, 168, 154), 12), 40)
tex("l1_gild_floor_patch", lambda r: concrete(r, (150, 152, 152), 8), 41)


def column_tex(r):
    a = concrete(r, (196, 186, 166), 12)
    y, x = grid(P)
    a[(x < 1) | (x > P - 2), :3] *= 0.88                                        # its edges, worn darker
    return a


tex("l1_column", column_tex, 42)
w(R + "models/block/l1_column.json", {"parent": "minecraft:block/cube_column", "textures": {"end": "backrooms:block/l1_gild_floor", "side": "backrooms:block/l1_column"}})
simple("l1_column", "Warehouse Column")
cube_all("l1_gild_floor", "Warehouse Floor")
cube_all("l1_gild_floor_patch", "Patched Warehouse Floor")
for k, col in (("white", (234, 232, 226)), ("yellow", (236, 214, 120)), ("mint", (150, 214, 186)), ("salmon", (232, 150, 128)), ("sky", (140, 180, 226))):
    tex(f"l1_partition_{k}", lambda r, col=col: concrete(r, col, 6), 50 + len(k))
    cube_all(f"l1_partition_{k}", f"Painted Partition ({k.title()})")

G = Sheet("l1_gild", grid=8, px=32)
gsteel = G.cell("steel", solid((70, 72, 78), 12, 0.25))
gwire = G.cell("wire", solid((40, 40, 42), 6, 0.1))
gpanel_frame = G.cell("frame", solid((210, 210, 206), 8, 0.2))
gpanel_on = G.cell("panel_on", lambda f, rng, p: fill((240, 248, 255), p))
gpanel_off = G.cell("panel_off", solid((150, 156, 160), 8, 0.1))
WOOD = (176, 136, 86)


def crate_face(col, lid=False):
    def d(f, rng, p):
        a = solid(col, 14, 0.12, felt=0.05)(f, rng, p)
        y, x = grid(p)
        a[(y % 8) == 0, :3] *= 0.7                                              # the boards
        frame = (x < 3) | (x > p - 4) | (y < 3) | (y > p - 4)
        a[frame, :3] = np.array(col) * 0.78
        if not lid:
            diag = np.abs(x - y) < 2.2                                          # the cross-brace
            a[diag, :3] = np.array(col) * 0.82
        return a
    return d


CRATES = {"wood": WOOD, "red": (178, 52, 44), "blue": (52, 92, 168), "yellow": (222, 180, 52), "green": (66, 140, 82)}
cside = {k: G.cell("crate_" + k, crate_face(col)) for k, col in CRATES.items()}
ctop = {k: G.cell("crate_top_" + k, crate_face(col, True)) for k, col in CRATES.items()}
cinside = G.cell("crate_inside", solid((70, 52, 34), 10, 0.1))
straw = G.cell("straw", solid((214, 190, 120), 26, 0.1, felt=0.2))
G.save()

# the steel I-beam under the ceiling, along x
m = model("l1_beam", G, [box((0, 14.5, 3), (16, 16, 13), gsteel), box((0, 8.5, 7), (16, 14.5, 9), gsteel), box((0, 7, 3), (16, 8.5, 13), gsteel)])
w(R + "blockstates/l1_beam.json", {"variants": {"axis=x": {"model": m}, "axis=z": {"model": m, "y": 90}}})
w(R + "items/l1_beam.json", {"model": {"type": "minecraft:model", "model": m}})
lang["block.backrooms.l1_beam"] = "Steel Beam"
# the panel light, hung on two wires: lit and dead
for lit in (True, False):
    name = "l1_panel_light" + ("" if lit else "_off")
    model(name, G, [box((1, 7, 3), (15, 9, 13), gpanel_frame), box((1.5, 6.6, 3.5), (14.5, 7, 12.5), gpanel_on if lit else gpanel_off, light=15 if lit else 0),
                    box((3, 9, 7.75), (3.5, 16, 8.25), gwire), box((12.5, 9, 7.75), (13, 16, 8.25), gwire)])
w(R + "blockstates/l1_panel_light.json", {"variants": {f"axis={a},lit={l}": ({"model": "backrooms:block/l1_panel_light" + ("" if l == "true" else "_off")} | ({"y": 90} if a == "z" else {}))
                                                      for a in ("x", "z") for l in ("true", "false")}})
w(R + "items/l1_panel_light.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/l1_panel_light"}})
lang["block.backrooms.l1_panel_light"] = "Panel Light"
# the crates: closed, and pried open (lid off, straw inside)
for k in CRATES:
    name = f"l1_crate_{k}" if k != "wood" else "l1_crate"
    side, top = cside[k], ctop[k]
    closed = model(name, G, [box((0.5, 0, 0.5), (15.5, 15, 15.5), {"north": side, "south": side, "east": side, "west": side, "up": top, "down": top})])
    wall = {"north": side, "south": side, "east": side, "west": side, "up": cinside, "down": top}
    opened = model(name + "_open", G, [box((0.5, 0, 0.5), (15.5, 11, 15.5), {"north": side, "south": side, "east": side, "west": side, "up": straw, "down": top}),
                                       box((0.5, 11, 0.5), (15.5, 15, 1.5), wall), box((0.5, 11, 14.5), (15.5, 15, 15.5), wall),
                                       box((0.5, 11, 1.5), (1.5, 15, 14.5), wall), box((14.5, 11, 1.5), (15.5, 15, 14.5), wall)])
    w(R + f"blockstates/{name}.json", {"variants": {"opened=false": {"model": closed}, "opened=true": {"model": opened}}})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": closed}})
    lang[f"block.backrooms.{name}"] = "Crate" if k == "wood" else f"Crate ({k.title()})"

# ----------------------------------------------------------------------------- the Gothic Sector: round columns flaring into arches

tex("l1_gothic_concrete", lambda r: concrete(r, (150, 146, 136), 10), 60)
cube_all("l1_gothic_concrete", "Vaulted Concrete")
T = Sheet("l1_gothic", grid=4, px=32)
gc = T.cell("concrete", solid((152, 148, 138), 12, 0.08, felt=0.06))
gcollar = T.cell("collar", solid((132, 128, 120), 12, 0.15))
T.save()


def disc(r, y0, y1, uv=gc):
    """A round slice (an octagon of boxes), radius r pixels about the block's centre."""
    k = 0.414 * r
    return [box((8 - r, y0, 8 - k), (8 + r, y1, 8 + k), uv), box((8 - k, y0, 8 - r), (8 + k, y1, 8 + r), uv),
            box((8 - 0.72 * r, y0, 8 - 0.72 * r), (8 + 0.72 * r, y1, 8 + 0.72 * r), uv)]


def flare(r0, r1, steps=4):
    e = []
    for i in range(steps):
        e += disc(r0 + (r1 - r0) * (i + 1) / steps, 16 * i / steps, 16 * (i + 1) / steps)
    return e


parts = [disc(6, 0, 16), disc(6, 0, 12) + disc(7, 12, 16, gcollar), flare(6, 8), flare(8, 11.5), flare(11.5, 15)]
v = {}
for i, els in enumerate(parts):
    m = model(f"l1_gothic_column_{i}", T, els)
    v[f"part={i}"] = {"model": m}
w(R + "blockstates/l1_gothic_column.json", {"variants": v})
w(R + "items/l1_gothic_column.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/l1_gothic_column_1"}})
lang["block.backrooms.l1_gothic_column"] = "Round Column"


def arch_h(t):
    """The arch's underside, in blocks above the floor, t blocks from a column's centre (the span is 8)."""
    return 2.7 + 1.9 * math.sin(math.pi * t / 8)


v = {}
for seg in range(1, 8):
    for upper in (False, True):
        els = []
        for k in range(4):                                                     # four slices across the block, each at its own height
            t = seg - 0.5 + (k + 0.5) / 4
            lo = arch_h(t) * 16 - (64 if upper else 48)
            lo = max(0.0, lo)
            if lo < 15.5:
                els.append(box((k * 4, round(lo, 2), 2), ((k + 1) * 4, 16, 14), gc, faces=["north", "south", "down", "up"] + (["west"] if k == 0 else []) + (["east"] if k == 3 else [])))
        if upper:
            pass
        name = f"l1_gothic_rib_{seg}_{'u' if upper else 'l'}"
        m = model(name, T, els or [box((0, 15.9, 7), (0.1, 16, 9), gc)])
        for ax in ("x", "z"):
            v[f"axis={ax},seg={seg},upper={'true' if upper else 'false'}"] = {"model": m} | ({"y": 90} if ax == "z" else {})
w(R + "blockstates/l1_gothic_rib.json", {"variants": v})
w(R + "items/l1_gothic_rib.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/l1_gothic_rib_2_u"}})
lang["block.backrooms.l1_gothic_rib"] = "Concrete Arch"

w(R + "lang/en_us.json", lang)
print("level 1 assets done")
