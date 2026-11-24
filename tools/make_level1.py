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


def facing(name, title, els, disp=0.7, sheet=None):
    m = model(name, sheet or S, els)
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

# ----------------------------------------------------------------------------- the Ouroboros Sector: forever under construction

def insulation_tex(r):
    a = fill((214, 212, 204), P)
    a[..., :3] += grain(r, 26, P)
    n = soft_noise(r, P, 3)
    a[..., :3] *= (0.86 + 0.2 * n[..., None])
    lumps = r.random((P, P)) > 0.9
    a[lumps, :3] *= 1.06
    return a


tex("l1_insulation", insulation_tex, 70)
cube_all("l1_insulation", "Sprayed Insulation")


def patched(col_patches, seed_shift):
    def d(r):
        a = concrete(r, (176, 172, 162), 12)
        y, x = grid(P)
        for k in range(3):                                                        # paint patches, scraped and half gone
            cx, cy = r.random() * P, r.random() * P
            rw, rh = 4 + r.random() * 10, 4 + r.random() * 10
            m = (np.abs(x - cx) < rw) & (np.abs(y - cy) < rh) & (r.random((P, P)) > 0.12)
            a[m, :3] = np.array(col_patches[k % len(col_patches)]) * (0.9 + 0.1 * r.random((m.sum(), 1)))
        return a
    return d


tex("l1_patched_wall", patched([(214, 186, 70), (206, 150, 130)], 0), 71)
tex("l1_patched_wall_2", patched([(196, 200, 196), (214, 186, 70)], 1), 72)
cube_all("l1_patched_wall", "Patched Wall")
cube_all("l1_patched_wall_2", "Patched Wall (Scraped)")


def cinder(r):
    a = concrete(r, (150, 150, 146), 16)
    y, x = grid(P)
    a[(y % 16) < 1, :3] *= 0.7                                                    # mortar lines
    off = np.where((y // 16) % 2 == 0, 0, 8)
    a[((x + off) % 16) < 1, :3] *= 0.7
    a[(((x + off) % 16 > 3) & ((x + off) % 16 < 7) | ((x + off) % 16 > 9) & ((x + off) % 16 < 13)) & ((y % 16 > 4) & (y % 16 < 12)), :3] *= 0.88
    return a


tex("l1_cinder_block", cinder, 73)
cube_all("l1_cinder_block", "Cinder Block")
tex("l1_ceiling_dark", lambda r: concrete(r, (40, 40, 42), 10), 74)
w(R + "models/block/l1_ceiling_dark.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {
    "top": "backrooms:block/l1_concrete", "side": "backrooms:block/l1_concrete", "bottom": "backrooms:block/l1_ceiling_dark"}})
simple("l1_ceiling_dark", "Exposed Ceiling")

O = Sheet("l1_ouro", grid=8, px=32)
ins = O.cell("insulation", lambda f, rng, p: insulation_tex(np.random.default_rng(70))[:p, :p] if p == P else solid((214, 212, 204), 26, 0.1)(f, rng, p))
cord = O.cell("cord", solid((240, 240, 236), 4, 0.0))
bulb = O.cell("bulb", lambda f, rng, p: fill((255, 250, 232), p))
pole = O.cell("pole", solid((120, 124, 130), 10, 0.2))
plank = O.cell("plank", solid((170, 130, 80), 18, 0.15, felt=0.08))
grille = O.cell("grille", lambda f, rng, p: (lambda a, y, x: (a.__setitem__(((x % 4) < 1) | ((y % 6) < 1), [70, 72, 76, 255]), a.__setitem__(~(((x % 4) < 1) | ((y % 6) < 1)), [0, 0, 0, 0]), a)[2])(
    fill((0, 0, 0), p), *grid(p)))
yellowp = O.cell("yellow", solid((214, 170, 40), 12, 0.2))
ored = O.cell("red", solid((170, 40, 34), 12, 0.2))
blade = O.cell("blade", lambda f, rng, p: (lambda y, x: (lambda a: (a.__setitem__(np.hypot(x - p / 2, y - p / 2) > p * 0.48, [0, 0, 0, 0]), a.__setitem__(
    (np.hypot(x - p / 2, y - p / 2) > p * 0.4) & (np.hypot(x - p / 2, y - p / 2) <= p * 0.48) & ((np.arctan2(y - p / 2, x - p / 2) * 8 % 1) < 0.5), [90, 92, 96, 255]), a)[2])(
    solid((196, 200, 206), 10, 0.1)(f, rng, p)))(*grid(p)))
odark = O.cell("dark", solid((40, 40, 44), 8, 0.1))
lamp = O.cell("lamp", lambda f, rng, p: fill((255, 246, 210), p))
tank = O.cell("tank", solid((60, 110, 70), 12, 0.25))
tank2 = O.cell("tank2", solid((170, 60, 50), 12, 0.25))
flame = O.cell("flame", lambda f, rng, p: (lambda y, x: (lambda a: (a.__setitem__(np.hypot(x - p / 2, y - p / 2) > p * 0.45, [0, 0, 0, 0]), a)[1])(fill((150, 200, 255), p)))(*grid(p)))
dbr = O.cell("debris", solid((120, 116, 108), 30, 0.1, felt=0.1))
paper = O.cell("paper", solid((220, 214, 200), 10, 0.1))
O.save()

axis_like = lambda name, title, els: (lambda m: (w(R + f"blockstates/{name}.json", {"variants": {"axis=x": {"model": m}, "axis=z": {"model": m, "y": 90}}}),
                                                 w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": m}}),
                                                 lang.__setitem__(f"block.backrooms.{name}", title)))(model(name, O, els))
axis_like("l1_insulated_duct", "Insulated Duct", [box((0, 5, 1), (16, 16, 15), ins), box((0, 4, 3), (16, 5, 13), ins)])
# a rope light, sagging between its hangers: lit and dead
for lit in (True, False):
    name = "l1_string_light" + ("" if lit else "_off")
    els = [box((0, 15, 7.5), (1, 16, 8.5), cord), box((15, 15, 7.5), (16, 16, 8.5), cord)]
    for k, h in enumerate((13, 11, 9.5, 9, 9.5, 11, 13)):
        x0 = 1 + k * 2
        els.append(box((x0, h, 7.5), (x0 + 2, h + 1, 8.5), bulb if lit else cord, light=12 if lit else 0, shade=not lit))
    model(name, O, els)
w(R + "blockstates/l1_string_light.json", {"variants": {f"axis={a},lit={l}": ({"model": "backrooms:block/l1_string_light" + ("" if l == "true" else "_off")} | ({"y": 90} if a == "z" else {}))
                                                       for a in ("x", "z") for l in ("true", "false")}})
w(R + "items/l1_string_light.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/l1_string_light"}})
lang["block.backrooms.l1_string_light"] = "Rope Light"
# scaffolding: four poles, braces, planks on top
sc = [box((0, 0, 0), (1.5, 16, 1.5), pole), box((14.5, 0, 0), (16, 16, 1.5), pole), box((0, 0, 14.5), (1.5, 16, 16), pole), box((14.5, 0, 14.5), (16, 16, 16), pole),
      box((0, 7, 0.25), (16, 8, 1.25), pole), box((0, 7, 14.75), (16, 8, 15.75), pole), box((0.25, 7, 0), (1.25, 8, 16), pole), box((14.75, 7, 0), (15.75, 8, 16), pole),
      box((0, 14.5, 0), (16, 16, 16), plank)]
m = model("l1_scaffold", O, sc)
simple("l1_scaffold", "Scaffolding", {"variants": {"": {"model": m}}}, m)
m = model("l1_debris", O, [box((2, 0, 3), (5, 0.8, 5), dbr), box((9, 0, 2), (12, 0.5, 4), paper), box((6, 0, 10), (8, 1.2, 12), dbr), box((11, 0, 9), (14, 0.4, 13), dbr),
                          box((3, 0, 12), (4, 0.6, 15), ored)])
simple("l1_debris", "Debris", {"variants": {"": {"model": m}}}, m)
facing("l1_grille", "Leaning Grille", [box((0, 0, 12), (16, 15, 13), {"north": grille, "south": grille}, rot("x", 22.5, [8, 0, 12])),
                                        box((0, 0, 12), (16, 1, 13), odark)], sheet=O)
facing("l1_work_light", "Work Light", [box((7.5, 0, 7.5), (8.5, 12, 8.5), pole), box((4, 0, 7.5), (12, 1, 8.5), pole), box((7.5, 0, 4), (8.5, 1, 12), pole),
                                        box((5, 11, 6), (11, 16, 9), yellowp), box((5.5, 11.5, 5.8), (10.5, 15.5, 6), lamp, light=15)], sheet=O)
# the contraptions: a cutting saw on a stand, a welding rig; off and running
for on in (False, True):
    sfx = "_on" if on else ""
    model("l1_cutter" + sfx, O, [box((2, 0, 2), (3, 8, 3), pole), box((13, 0, 2), (14, 8, 3), pole), box((2, 0, 13), (3, 8, 14), pole), box((13, 0, 13), (14, 8, 14), pole),
                                 box((1, 8, 1), (15, 10, 15), yellowp), box((7.6, 10, 3), (8.4, 16 if on else 15, 13), {"east": blade, "west": blade}),
                                 box((6, 10, 9), (10, 13, 12), odark)])
    model("l1_welder" + sfx, O, [box((2, 0, 3), (14, 2, 13), pole), box((3, 2, 4), (7, 15, 8), tank), box((9, 2, 4), (13, 13, 8), tank2),
                                 box((3, 2, 9), (13, 8, 13), odark), box((7.5, 8, 10.5), (8.5, 13, 11.5), pole)]
                                + ([box((7, 13, 9.5), (9, 15, 12.5), flame, light=15, shade=False)] if on else []))
for name, title in (("l1_cutter", "Cutting Saw"), ("l1_welder", "Welding Rig")):
    v = {}
    for f, y in ROT.items():
        for on in ("false", "true"):
            d = {"model": f"backrooms:block/{name}" + ("_on" if on == "true" else "")}
            if y:
                d["y"] = y
            v[f"facing={f},on={on}"] = d
    w(R + f"blockstates/{name}.json", {"variants": v})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/{name}"}})
    lang[f"block.backrooms.{name}"] = title

# ----------------------------------------------------------------------------- the Fabled Sector: old wood and vermilion, overrun by neon and cables

def planks(r, col, board=8, vertical=False, grooves=0.72):
    a = fill(col, P)
    a[..., :3] += grain(r, 14, P)
    y, x = grid(P)
    along, across = (y, x) if vertical else (x, y)
    a[..., :3] *= (0.94 + 0.06 * np.sin(along[..., None] * 0.9 + across[..., None] * 0.13 + r.random() * 6))      # the grain
    a[(across % board) < 1, :3] *= grooves
    for k in range(P // board):                                                     # each board a little different
        a[(across // board) == k, :3] *= 0.9 + 0.2 * r.random()
    return a


tex("l1_fabled_floor", lambda r: planks(r, (92, 70, 52), 4), 80)
tex("l1_beadboard", lambda r: planks(r, (70, 46, 30), 4, vertical=True, grooves=0.6), 81)
tex("l1_fabled_ceiling_under", lambda r: planks(r, (54, 40, 30), 8), 82)


def ochre(r):
    a = concrete(r, (196, 160, 70), 8)
    return a


tex("l1_ochre_wall", ochre, 83)


def post(r):
    a = planks(r, (64, 40, 26), 32, vertical=True)
    y, x = grid(P)
    a[(y > P * 0.42) & (y < P * 0.58), :3] = (178, 44, 30)                         # a vermilion band
    a[(y > P * 0.44) & (y < P * 0.46), :3] = (120, 30, 20)
    return a


tex("l1_fabled_post", post, 84)


def window(r):
    a = fill((222, 220, 196), P)
    a[..., :3] += grain(r, 10, P)
    a[..., 3] = 205                                                                 # frosted, a little see-through
    y, x = grid(P)
    frame = (x < 3) | (x > P - 4) | (y < 3) | (y > P - 4)
    a[frame, :3] = (52, 36, 24)
    a[frame, 3] = 255
    return a


tex("l1_fabled_window", window, 85)
for n, t in (("l1_fabled_floor", "Old Plank Floor"), ("l1_beadboard", "Beadboard Wainscot"), ("l1_ochre_wall", "Ochre Wall"), ("l1_fabled_window", "Frosted Window")):
    cube_all(n, t)
w(R + "models/block/l1_fabled_post.json", {"parent": "minecraft:block/cube_column", "textures": {"end": "backrooms:block/l1_fabled_ceiling_under", "side": "backrooms:block/l1_fabled_post"}})
simple("l1_fabled_post", "Lacquered Post")
w(R + "models/block/l1_fabled_ceiling.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {
    "top": "backrooms:block/l1_fabled_floor", "side": "backrooms:block/l1_fabled_ceiling_under", "bottom": "backrooms:block/l1_fabled_ceiling_under"}})
simple("l1_fabled_ceiling", "Old Wooden Ceiling")

F = Sheet("l1_fabled", grid=8, px=32)
fwood = F.cell("wood", solid((60, 42, 28), 14, 0.15, felt=0.05))
fframe = F.cell("frame", solid((48, 32, 22), 10, 0.15))
fglass = F.cell("glass", lambda f, rng, p: (lambda a: (a.__setitem__((slice(None), slice(None), 3), 210), a)[1])(solid((222, 220, 196), 8, 0.05)(f, rng, p)))
fbrass = F.cell("brass", solid((190, 150, 70), 16, 0.2))
NEON = {"pink": (255, 70, 190), "cyan": (60, 235, 255), "violet": (170, 90, 255), "lime": (150, 255, 80)}
fneon = {k: F.cell("neon_" + k, (lambda col: lambda f, rng, p: fill(col, p))(c)) for k, c in NEON.items()}
CABLE = {"red": (200, 40, 40), "blue": (40, 90, 220), "yellow": (240, 200, 40), "green": (40, 180, 80), "orange": (240, 120, 30)}
fcable = {k: F.cell("cable_" + k, solid(c, 8, 0.1)) for k, c in CABLE.items()}
cardboard = F.cell("cardboard", solid((176, 136, 88), 14, 0.12, felt=0.08))
tape = F.cell("tape", solid((196, 170, 120), 6, 0.05))
F.save()

m = model("l1_joist", F, [box((0, 9, 6), (16, 16, 10), fwood)])
w(R + "blockstates/l1_joist.json", {"variants": {"axis=x": {"model": m}, "axis=z": {"model": m, "y": 90}}})
w(R + "items/l1_joist.json", {"model": {"type": "minecraft:model", "model": m}})
lang["block.backrooms.l1_joist"] = "Ceiling Joist"
# coloured cables, draped along under the ceiling
els = []
for k, (col, z0, sag) in enumerate((("red", 2, 3), ("blue", 5, 5), ("yellow", 8, 2), ("green", 11, 4), ("orange", 13.5, 6))):
    for seg in range(4):
        h = 15 - sag * (1 - ((seg * 4 + 2 - 8) / 8) ** 2)
        els.append(box((seg * 4, h, z0), (seg * 4 + 4, h + 1, z0 + 1), fcable[col]))
m = model("l1_cables", F, els)
w(R + "blockstates/l1_cables.json", {"variants": {"axis=x": {"model": m}, "axis=z": {"model": m, "y": 90}}})
w(R + "items/l1_cables.json", {"model": {"type": "minecraft:model", "model": m}})
lang["block.backrooms.l1_cables"] = "Coloured Cables"
for k in NEON:
    facing(f"l1_neon_{k}", f"Neon Tube ({k.title()})", [box((0, 6.5, 13), (16, 9.5, 15), fneon[k], light=15, shade=False),
                                                         box((2, 6, 15), (3, 10, 16), fframe), box((13, 6, 15), (14, 10, 16), fframe)], sheet=F)
facing("l1_fabled_door", "Old Glazed Door", [box((0, 0, 14.5), (16, 15, 16), fwood), box((0, 15, 14.5), (16, 32, 16), {"north": fglass, "south": fglass, "east": fwood, "west": fwood, "up": fwood, "down": fwood}),
                                             box((0, 15, 14.3), (16, 16, 14.5), fframe), box((7.5, 15, 14.3), (8.5, 32, 14.5), fframe), box((0, 23, 14.3), (16, 24, 14.5), fframe),
                                             box((12, 14, 13.8), (13.5, 15, 14.5), fbrass)], sheet=F)
facing("l1_cardboard", "Cardboard Box", [box((2, 0, 3), (14, 10, 13), cardboard), box((2, 10, 7.5), (14, 10.2, 8.5), tape)], sheet=F)

w(R + "lang/en_us.json", lang)
print("level 1 assets done")
