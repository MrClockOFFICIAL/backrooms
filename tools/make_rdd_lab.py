#!/usr/bin/env python3
"""The device's ring and window (textures the ring renderer draws with), the 'formed' and 'hidden' states of its blocks, and the
lab equipment: platform, control equipment (live screens and gauges), power and cooling, and lab materials.

    python3 tools/make_rdd_lab.py   (after tools/make_rdd.py)
"""
import glob
import json
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, "tools")
from modelkit import R, ROT, Sheet, box, fill, grain, model, rot, scaled_display, shade_edges, soft_noise, solid, w

D = "src/main/resources/data/"
lang = json.load(open(R + "lang/en_us.json"))
rng = np.random.default_rng(5)

# ----------------------------------------------------------------------------- the ring's textures (4 x 4 cells of 32 px)
P = 32


def cellimg(fn):
    a = np.clip(fn(rng, P), 0, 255).astype(np.uint8)
    return a


def mat(col, amt=12, edge=0.2, spots=None):
    return lambda r, p: solid(col, amt, edge, spots=spots)(0, r, p)


def rivets(col, rc):
    def f(r, p):
        a = solid(col, 8, 0.25)(0, r, p)
        for x in (4, p - 6):
            for y in (4, p - 6):
                a[y:y + 2, x:x + 2, :3] = rc
        return a
    return f


def stripes(c1, c2):
    def f(r, p):
        y, x = np.mgrid[0:p, 0:p]
        a = fill(c1, p)
        a[((x + y) // 6) % 2 == 0, :3] = c2
        a[..., :3] += grain(r, 8, p)
        return a
    return f


def windings(c, dark):
    def f(r, p):
        a = fill(c, p)
        y = np.arange(p)[:, None]
        a[..., :3] *= (0.75 + 0.25 * np.cos(y / 2.0 * math.pi))[..., None]
        a[(y % 4 == 0).repeat(p, 1), :3] = dark
        return a
    return f


def glowc(c):
    def f(r, p):
        y, x = np.mgrid[0:p, 0:p]
        d = np.hypot(x - p / 2, y - p / 2) / (p / 2)
        a = fill(c, p)
        a[..., :3] = np.array(c) * (1.15 - 0.4 * d[..., None]).clip(0.5, 1.15)
        return a.clip(0, 255)
    return f


TIER = {
    1: [mat((118, 102, 88), 26, 0.25, ((150, 90, 52), 0.7)), windings((190, 112, 66), (60, 40, 30)), mat((44, 40, 36), 8), glowc((255, 200, 120)),
        mat((150, 88, 50), 10), mat((96, 92, 86), 24, 0.35, ((70, 60, 52), 0.6)), windings((196, 118, 70), (70, 44, 30)), rivets((110, 100, 90), (60, 55, 50))],
    2: [rivets((124, 130, 136), (84, 90, 96)), mat((96, 102, 108), 8), mat((40, 42, 46), 6), glowc((255, 200, 110)),
        stripes((222, 186, 40), (38, 38, 40)), rivets((104, 110, 116), (60, 64, 70)), windings((196, 120, 74), (60, 44, 34)), rivets((130, 136, 142), (70, 74, 80))],
    3: [mat((214, 218, 224), 4, 0.3), mat((170, 178, 188), 4, 0.25), mat((40, 48, 60), 4), glowc((150, 215, 255)),
        mat((90, 170, 255), 6, 0.1), mat((196, 202, 210), 4, 0.35), mat((120, 130, 150), 6), rivets((205, 210, 218), (150, 158, 170))],
}
os.makedirs(R + "textures/entity", exist_ok=True)
for t, cells in TIER.items():
    img = np.zeros((P * 4, P * 4, 4), np.uint8)
    for k, fn in enumerate(cells):
        cx, cy = k % 4, k // 4
        img[cy * P:(cy + 1) * P, cx * P:(cx + 1) * P] = cellimg(fn)
    Image.fromarray(img).save(R + f"textures/entity/rdd_ring_t{t}.png")

# ----------------------------------------------------------------------------- the window: a clear view of the far side, a frame per strip


def corridor(t, S):
    """Looking down a Level 0 corridor: yellow walls, carpet, a ceiling of lights, a doorway at the end."""
    y, x = np.mgrid[0:S, 0:S].astype(float)
    cx, cy = S / 2 + math.sin(t * 2 * math.pi) * 2, S * 0.54
    dx, dy = (x - cx) / (S / 2), (y - cy) / (S / 2)
    depth = np.maximum(np.abs(dx), np.abs(dy) * 1.3) + 1e-3
    img = np.zeros((S, S, 3))
    wall = np.abs(dx) >= np.abs(dy) * 1.3
    floor, ceil = (~wall) & (dy > 0), (~wall) & (dy < 0)
    z = 1 / depth
    img[wall] = (218, 200, 124)
    img[wall & ((z * 2.2) % 1 < 0.06)] = (190, 170, 100)                   # wallpaper seams marching away
    img[floor] = (178, 152, 98)
    img[ceil] = (230, 226, 206)
    img[ceil & ((z * 1.6) % 1 < 0.22) & (np.abs(dx) < 0.3 * depth + 0.05)] = (255, 255, 236)
    img[depth < 0.12] = (40, 34, 20)                                        # the dark far end
    img *= (0.3 + 0.7 * np.clip(depth * 1.6, 0, 1))[..., None]
    return img


def outside(t, S):
    y, x = np.mgrid[0:S, 0:S].astype(float)
    img = np.zeros((S, S, 3))
    img[:] = (np.array([128, 176, 232]) * (0.75 + 0.25 * (y / S))[..., None])
    hill = S * 0.6 + np.sin(x / 17) * 7 + np.sin(x / 6.5) * 2
    img[y > hill] = (86, 148, 68)
    img[(y > hill) & (y < hill + 3)] = (70, 120, 56)
    for k, (tx, ty) in enumerate(((0.25, 0.55), (0.7, 0.57))):
        trunk = (np.abs(x - S * tx) < 2) & (y > S * ty - 4) & (y < S * ty + 10)
        img[trunk] = (90, 66, 40)
        img[np.hypot(x - S * tx, y - (S * ty - 8)) < 9] = (60, 120, 50)
    img[np.hypot(x - S * 0.8, y - S * 0.2) < 7] = (255, 246, 210)
    cloud = np.sin(x / 9 + t * 6.28) * 3
    img[(np.abs(y - S * 0.25 - cloud) < 3) & (x < S * 0.6)] = (240, 244, 250)
    return img


def window(view, name, S=128, FR=16):
    out = np.zeros((S * FR, S, 4), np.uint8)
    for f in range(FR):
        t = f / FR
        img = view(t, S)
        img[::2] *= 0.94                                                      # faint interference lines
        band = int((t * S * 1.7) % S)
        img[band:band + 3] *= 1.25                                            # a slow roll bar
        img += (rng.random((S, S, 1)) - 0.5) * 18
        img = img * 0.88 + np.array([255, 230, 150]) * 0.12                   # a faint yellow cast
        a = np.zeros((S, S, 4))
        a[..., :3] = np.clip(img, 0, 255)
        a[..., 3] = 255
        out[f * S:(f + 1) * S] = a.astype(np.uint8)
    Image.fromarray(out).save(R + f"textures/entity/{name}.png")


window(corridor, "rdd_window_in")
window(outside, "rdd_window_out")

# ----------------------------------------------------------------------------- the ring's blocks hide when formed; the machine's rift is drawn by the machine
for path in glob.glob(R + "blockstates/rdd_*_[123].json"):
    name = os.path.basename(path)[:-5]
    if not any(name.startswith(f"rdd_{p}_") for p in ("casing", "coil", "core", "regulator", "control")):
        continue
    d = json.load(open(path))
    v = d["variants"]
    if any("formed=" in k for k in v):
        continue
    nv = {}
    for k, m in v.items():
        for f in ("false", "true"):
            key = (k + "," if k else "") + f"formed={f}"
            nv[key] = m
    d["variants"] = nv
    w(path, d)
w(R + "models/block/rdd_hidden.json", {"textures": {"particle": "backrooms:block/rdd_t1"}, "elements": []})
rs = json.load(open(R + "blockstates/rdd_rift.json"))
if not any("hidden=" in k for k in rs["variants"]):
    nv = {}
    for k, m in rs["variants"].items():
        nv[k + ",hidden=false"] = m
        nv[k + ",hidden=true"] = {"model": "backrooms:block/rdd_hidden"}
    rs["variants"] = nv
    w(R + "blockstates/rdd_rift.json", rs)

# ----------------------------------------------------------------------------- the lab equipment
S = Sheet("rdd_lab", grid=8, px=32)
c = {}
c["steel"] = S.cell("steel", solid((120, 126, 132), 8, 0.25))
c["steel_dark"] = S.cell("steel_dark", solid((66, 70, 76), 6, 0.2))
c["beige"] = S.cell("beige", solid((204, 196, 168), 8, 0.2))
c["black"] = S.cell("black", solid((24, 26, 28), 4, 0.1))


def grate(f, r, p):
    a = fill((90, 94, 98), p, 255)
    y, x = np.mgrid[0:p, 0:p]
    holes = ((x % 6) > 1) & ((y % 6) > 1)
    a[holes, 3] = 0
    a[..., :3] += grain(r, 10, p)
    return a


c["grate"] = S.cell("grate", grate)


def lightstrip(f, r, p):
    a = solid((70, 74, 80), 6, 0.2)(f, r, p)
    a[p // 2 - 2:p // 2 + 2, :, :3] = (255, 214, 120)
    return a


c["strip"] = S.cell("strip", lightstrip)


def hazard(f, r, p):
    y, x = np.mgrid[0:p, 0:p]
    a = fill((226, 190, 40), p)
    a[((x + y) // 6) % 2 == 0, :3] = (36, 36, 38)
    a[..., :3] += grain(r, 8, p)
    return shade_edges(a, 0.2, p)


c["hazard"] = S.cell("hazard", hazard)


def vented(f, r, p):
    a = solid((120, 126, 132), 8, 0.25)(f, r, p)
    for row in range(6, p - 5, 4):
        a[row:row + 2, 5:p - 5, :3] = (40, 42, 46)
    return a


c["vented"] = S.cell("vented", vented)


def riveted(f, r, p):
    a = solid((116, 122, 128), 8, 0.3)(f, r, p)
    for k in range(3, p, 7):
        for e in (3, p - 5):
            a[e:e + 2, k:k + 2, :3] = (70, 74, 80)
            a[k:k + 2, e:e + 2, :3] = (70, 74, 80)
    return a


c["riveted"] = S.cell("riveted", riveted)


def glass(f, r, p):
    a = fill((170, 200, 205), p, 90)
    y, x = np.mgrid[0:p, 0:p]
    wire = ((x % 8) == 0) | ((y % 8) == 0)
    a[wire, :3] = (110, 116, 120)
    a[wire, 3] = 230
    edge = (x < 2) | (y < 2) | (x > p - 3) | (y > p - 3)
    a[edge, :3] = (100, 106, 112)
    a[edge, 3] = 255
    a[(np.abs(x - y - 6) < 2), 3] = 140
    return a


c["glass"] = S.cell("glass", glass)


def housing(f, r, p):
    a = solid((200, 206, 214), 4, 0.3)(f, r, p)
    y, x = np.mgrid[0:p, 0:p]
    a[np.abs(np.hypot(x - p / 2, y - p / 2) - p * 0.3) < 1.5, :3] = (90, 170, 255)
    a[(np.abs(x - p / 2) < 1) | (np.abs(y - p / 2) < 1), :3] = (150, 156, 166)
    return a


c["housing"] = S.cell("housing", housing)


def transformer(f, r, p):
    a = solid((84, 104, 90), 8, 0.2)(f, r, p)
    for col in range(4, p - 3, 5):
        a[3:p - 3, col:col + 2, :3] = (60, 76, 64)
    a[p - 9:p - 4, 8:p - 8, :3] = (226, 190, 40)
    return a


c["transformer"] = S.cell("transformer", transformer)


def pdu(f, r, p):
    a = solid((128, 132, 136), 8, 0.25)(f, r, p)
    for row in range(5, p - 5, 6):
        for col in range(5, p - 5, 6):
            a[row:row + 3, col:col + 2, :3] = (30, 30, 32)
            a[row, col:col + 2, :3] = (220, 60, 50) if (row + col) % 3 else (80, 200, 90)
    return a


c["pdu"] = S.cell("pdu", pdu)


def switches(f, r, p):
    a = solid((110, 114, 118), 8, 0.25)(f, r, p)
    for row in (7, 18):
        for col in range(5, p - 4, 6):
            a[row:row + 6, col:col + 3, :3] = (40, 40, 42)
            a[row + (0 if (col // 6) % 2 else 3):row + (3 if (col // 6) % 2 else 6), col:col + 3, :3] = (210, 210, 214)
    a[p - 5:p - 3, 4:p - 4, :3] = (226, 190, 40)
    return a


c["switches"] = S.cell("switches", switches)
c["pipe"] = S.cell("pipe", solid((70, 120, 160), 10, 0.25))
c["pipe_end"] = S.cell("pipe_end", solid((50, 90, 120), 8, 0.4))
c["tray"] = S.cell("tray", lambda f, r, p: (lambda a: (a.__setitem__((slice(None), slice(None), slice(0, 3)), a[..., :3]), a)[1])(grate(f, r, p)))
S.save()

# animated pieces: their own sheets
ANIM = {}


def anim(name, frames, draw, px=32, ft=2):
    A = Sheet(name, grid=1, px=px, frames=frames, frametime=ft)
    ANIM[name] = A.cell("f", draw)
    A.save()
    return A


def crt_draw(f, r, p):
    a = fill((10, 22, 12), p)
    rr = np.random.default_rng(f)
    for row in range(4, p - 4, 4):
        n = int(rr.integers(4, p - 8)) if row < 4 + (f % 8) * 4 else 0
        a[row:row + 2, 4:4 + n, :3] = (76, 255, 106)
    if f % 2 == 0:
        a[4 + (f % 8) * 4:6 + (f % 8) * 4, 4 + (p // 2):4 + p // 2 + 2, :3] = (180, 255, 190)
    a[::2, :, :3] *= 0.8
    return shade_edges(a, 0.45, p)


crt = anim("rdd_lab_crt", 8, crt_draw, ft=6)


def gauge_draw(f, r, p):
    a = solid((200, 196, 180), 6, 0.2)(0, r, p)
    y, x = np.mgrid[0:p, 0:p]
    for (gx, gy, ph) in ((p * 0.3, p * 0.35, 0), (p * 0.7, p * 0.35, 2), (p * 0.5, p * 0.75, 4)):
        d = np.hypot(x - gx, y - gy)
        a[d < 6.5, :3] = (238, 236, 226)
        a[(d >= 6.5) & (d < 7.5), :3] = (40, 40, 40)
        ang = math.radians(200 - 140 * (0.5 + 0.45 * math.sin((f + ph) * 0.8) + 0.05 * math.sin(f * 3.1 + ph)))
        for s in np.linspace(0, 5.5, 12):
            px_, py_ = int(gx + s * math.cos(ang)), int(gy - s * math.sin(ang))
            a[py_, px_, :3] = (200, 30, 30)
    return a


gauge = anim("rdd_lab_gauges", 16, gauge_draw, ft=3)


def scope_draw(f, r, p):
    a = fill((8, 18, 10), p)
    y, x = np.mgrid[0:p, 0:p]
    a[(x % 8 == 0) | (y % 8 == 0), :3] = (20, 50, 26)
    for xx in range(2, p - 2):
        yy = int(p / 2 + math.sin(xx / 3.5 + f * 0.8) * p * 0.22 * (0.6 + 0.4 * math.sin(f * 0.3)))
        a[yy:yy + 2, xx, :3] = (110, 255, 140)
    return shade_edges(a, 0.45, p)


scope = anim("rdd_lab_scope", 16, scope_draw, ft=2)


def warn_draw(f, r, p):
    on = f % 2 == 0
    a = glowc((255, 80, 40) if on else (90, 26, 16))(r, p)
    return a


warn = anim("rdd_lab_warning", 2, warn_draw, ft=10)


def beacon_draw(f, r, p):
    y, x = np.mgrid[0:p, 0:p]
    a = fill((120, 70, 10), p)
    beam = ((x + f * p / 8) % p) < p * 0.35
    a[beam, :3] = (255, 190, 60)
    return a


beacon = anim("rdd_lab_beacon", 8, beacon_draw, ft=2)


def fan_draw(f, r, p):
    a = solid((96, 100, 106), 6, 0.3)(0, r, p)
    y, x = np.mgrid[0:p, 0:p]
    d = np.hypot(x - p / 2 + 0.5, y - p / 2 + 0.5)
    ang = np.arctan2(y - p / 2, x - p / 2) + f * (math.pi / 8)
    blades = (np.sin(ang * 4) > 0.35) & (d < p * 0.42) & (d > 3)
    a[d < p * 0.45, :3] = (30, 32, 36)
    a[blades, :3] = (150, 156, 164)
    a[np.abs(d - p * 0.45) < 1, :3] = (60, 64, 70)
    for g in range(4, p, 5):
        a[g, :, :3] = np.where((d[g] < p * 0.45)[..., None], (70, 74, 80), a[g, :, :3])
    return a


fan = anim("rdd_lab_fan", 8, fan_draw, ft=1)


def m(name, els, sheet=S):
    return model(name, sheet, els)


def fv(mm):
    return {f"facing={f}": {"model": mm} | ({"y": y} if y else {}) for f, y in ROT.items()}


ALL = {}


def block(name, title, desc, mm, states=None):
    w(R + f"blockstates/{name}.json", states or {"variants": {"": {"model": mm}}})
    w(R + f"models/item/{name}.json", {"parent": mm, "display": scaled_display(1.0)})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    lang[f"block.backrooms.{name}"] = title
    lang[f"item.backrooms.rdd_part_{name[4:]}.desc"] = desc
    ALL[name] = mm


def full(name, cell_):
    return m(name, [box((0, 0, 0), (16, 16, 16), cell_)])


def faces(front, side, top=None):
    return {"north": front, "south": side, "east": side, "west": side, "up": top or side, "down": side}


block("lab_machine_foundation", "Machine Foundation", "A reinforced base for heavy equipment.", m("lab_machine_foundation", [box((0, 0, 0), (16, 16, 16), faces(c["riveted"], c["riveted"], c["steel_dark"]))]))
block("lab_machine_foundation_lit", "Lit Machine Foundation", "A foundation with a light strip set into its sides.", m("lab_machine_foundation_lit", [box((0, 0, 0), (16, 16, 16), faces(c["strip"], c["strip"], c["steel_dark"]), light=10)]))
grating = m("lab_grating", [box((0, 13, 0), (16, 16, 16), c["grate"])])
block("lab_grating", "Catwalk Grating", "Steel grating for walkways and platforms.", grating, {"variants": fv(grating)})
ramp = m("lab_grate_ramp", [box((0, 0, 0), (16, 2, 16), c["grate"], rot=None)] + [box((0, 2, z), (16, 2 + z / 2, z + 4), c["grate"]) for z in (0, 4, 8, 12)])
block("lab_grate_ramp", "Grate Ramp", "A low ramp of stepped grating up onto a platform.", ramp, {"variants": fv(ramp)})
# steps: vanilla stair shapes, in grating
st_b = m("lab_grate_steps", [box((0, 0, 0), (16, 8, 16), c["grate"]), box((8, 8, 0), (16, 16, 16), c["grate"])])
st_i = m("lab_grate_steps_inner", [box((0, 0, 0), (16, 8, 16), c["grate"]), box((8, 8, 0), (16, 16, 16), c["grate"]), box((0, 8, 8), (8, 16, 16), c["grate"])])
st_o = m("lab_grate_steps_outer", [box((0, 0, 0), (16, 8, 16), c["grate"]), box((8, 8, 8), (16, 16, 16), c["grate"])])
v = {}
for facing, y in {"east": 0, "south": 90, "west": 180, "north": 270}.items():
    for half in ("bottom", "top"):
        for shape, mm, extra in (("straight", st_b, 0), ("inner_left", st_i, -90), ("inner_right", st_i, 0), ("outer_left", st_o, -90), ("outer_right", st_o, 0)):
            for wl in ("false", "true"):
                yy = (y + extra) % 360
                e = {"model": mm} | ({"y": yy} if yy else {}) | ({"x": 180, "uvlock": True} if half == "top" else {})
                v[f"facing={facing},half={half},shape={shape},waterlogged={wl}"] = e
block("lab_grate_steps", "Grate Steps", "Steps of steel grating.", st_b, {"variants": v})
rail = m("lab_safety_railing", [box((0, 14, 14.5), (16, 15.5, 16), c["hazard"]), box((0, 7, 14.8), (16, 8, 15.8), c["steel"])] + [box((x, 0, 14.5), (x + 1.5, 14, 16), c["steel"]) for x in (0, 14.5)])
block("lab_safety_railing", "Safety Railing", "A hazard-yellow railing along a platform's edge.", rail, {"variants": fv(rail)})
crt_m = m("lab_crt_monitor", [box((1, 0, 3), (15, 2, 15), c["beige"]), box((2, 2, 2), (14, 13, 15), faces(c["beige"], c["beige"])), box((3, 4, 1.2), (13, 12, 2), ANIM["rdd_lab_crt"], light=10)] , crt)
# models referencing two sheets need both textures: rebuild with a combined texture map
def two(name, els_main, els_anim, A, light=0):
    mm = {"textures": {"t": S.ref, "a": A.ref, "particle": S.ref}, "elements": els_main + [dict(e, faces={k: dict(v_, texture="#a") for k, v_ in e["faces"].items()}) for e in els_anim]}
    w(R + f"models/block/{name}.json", mm)
    return f"backrooms:block/{name}"


crt_m = two("lab_crt_monitor", [box((1, 0, 3), (15, 2, 15), c["beige"]), box((2, 2, 2), (14, 13, 15), faces(c["beige"], c["beige"]))],
            [box((3, 4, 1.4), (13, 12, 2), {"north": [0, 0, 16, 16]}, light=10)], crt)
block("lab_crt_monitor", "CRT Monitor", "Green text scrolling on a curved screen.", crt_m, {"variants": fv(crt_m)})
g_m = two("lab_gauge_panel", [box((0, 0, 12), (16, 16, 16), faces(c["steel"], c["steel"]))], [box((1, 1, 11.4), (15, 15, 12), {"north": [0, 0, 16, 16]}, light=4)], gauge)
block("lab_gauge_panel", "Analog Gauge Panel", "Three needles that never quite settle.", g_m, {"variants": fv(g_m)})
o_m = two("lab_oscilloscope", [box((2, 0, 3), (14, 9, 14), faces(c["steel_dark"], c["steel"]))], [box((3, 2, 2.4), (10, 8, 3), {"north": [0, 0, 16, 16]}, light=8)], scope)
block("lab_oscilloscope", "Oscilloscope", "A green trace, waving.", o_m, {"variants": fv(o_m)})
sw = m("lab_switch_panel", [box((0, 0, 12), (16, 16, 16), faces(c["switches"], c["steel"]))])
block("lab_switch_panel", "Switch Panel", "Rows of toggle switches. Somebody labelled them, then scratched the labels off.", sw, {"variants": fv(sw)})
wl_m = two("lab_warning_light", [box((5, 0, 5), (11, 2, 11), c["steel_dark"])], [box((5.5, 2, 5.5), (10.5, 7, 10.5), {k: [0, 0, 16, 16] for k in ("north", "south", "east", "west", "up")}, light=15)], warn)
block("lab_warning_light", "Warning Light", "Blinks red, slowly.", wl_m, {"variants": fv(wl_m)})
bc_m = two("lab_rotating_beacon", [box((4, 0, 4), (12, 2, 12), c["steel_dark"])], [box((4.5, 2, 4.5), (11.5, 9, 11.5), {k: [0, 0, 16, 16] for k in ("north", "south", "east", "west", "up")}, light=15)], beacon)
block("lab_rotating_beacon", "Rotating Beacon", "An amber beacon, turning.", bc_m, {"variants": fv(bc_m)})
pdu_m = m("lab_power_distribution_unit", [box((1, 0, 4), (15, 16, 16), faces(c["pdu"], c["steel"], c["vented"]))])
block("lab_power_distribution_unit", "Power Distribution Unit", "Breakers, fuses, warning lamps.", pdu_m, {"variants": fv(pdu_m)})
tr_m = m("lab_transformer", [box((1, 0, 1), (15, 13, 15), faces(c["transformer"], c["transformer"], c["steel_dark"]))] + [box((x, 13, 6), (x + 2, 15, 8), c["beige"]) for x in (3, 7, 11)])
block("lab_transformer", "Transformer", "Hums at mains frequency.", tr_m, {"variants": fv(tr_m)})
tray_m = m("lab_cable_tray", [box((0, 12, 0), (16, 13, 16), c["grate"]), box((0, 13, 0), (1, 16, 16), c["steel"]), box((15, 13, 0), (16, 16, 16), c["steel"]),
                              box((3, 13, 0), (6, 15, 16), c["black"]), box((7, 13, 0), (10, 14.5, 16), c["black"]), box((11, 13, 0), (13, 15, 16), c["black"])])
block("lab_cable_tray", "Cable Tray", "Thick cables, run neatly along the ceiling.", tray_m, {"variants": fv(tray_m)})
cu_m = two("lab_cooling_unit", [box((0, 0, 0), (16, 16, 16), faces(c["vented"], c["vented"], c["vented"]))], [box((1, 1, -0.2), (15, 15, 0.5), {"north": [0, 0, 16, 16]}), box((1, 15.5, 1), (15, 16.2, 15), {"up": [0, 0, 16, 16]})], fan)
block("lab_cooling_unit", "Cooling Unit", "A fan, always turning.", cu_m, {"variants": fv(cu_m)})
pipe = m("lab_coolant_pipe", [box((4, 0, 4), (12, 16, 12), {"north": c["pipe"], "south": c["pipe"], "east": c["pipe"], "west": c["pipe"], "up": c["pipe_end"], "down": c["pipe_end"]}),
                              box((3.5, 6, 3.5), (12.5, 10, 12.5), c["steel_dark"])])
block("lab_coolant_pipe", "Coolant Pipe", "Cold to the touch.", pipe, {"variants": {"axis=y": {"model": pipe}, "axis=x": {"model": pipe, "x": 90, "y": 90}, "axis=z": {"model": pipe, "x": 90}}})
block("lab_metal_panel", "Industrial Metal Panel", "Plain steel plate.", full("lab_metal_panel", c["steel"]))
block("lab_metal_panel_vented", "Vented Metal Panel", "Steel plate, louvred.", full("lab_metal_panel_vented", c["vented"]))
block("lab_metal_panel_riveted", "Riveted Metal Panel", "Steel plate, riveted at the seams.", full("lab_metal_panel_riveted", c["riveted"]))
block("lab_reinforced_glass", "Reinforced Glass", "Wired safety glass.", full("lab_reinforced_glass", c["glass"]))
block("lab_containment_housing", "Containment Housing", "A sealed housing with a blue ring inset.", m("lab_containment_housing", [box((0, 0, 0), (16, 16, 16), c["housing"], light=4)]))
block("lab_hazard_plating", "Hazard Plating", "Yellow and black.", full("lab_hazard_plating", c["hazard"]))

# loot, pickaxe, recipes
pickaxe = json.load(open(D + "minecraft/tags/block/mineable/pickaxe.json"))
RD = D + "backrooms/recipe/"
M = "minecraft:"
I, RS, C, G = M + "iron_ingot", M + "redstone", M + "copper_ingot", M + "glass_pane"


def recipe(name, pattern, key, count=1):
    w(RD + name + ".json", {"type": "minecraft:crafting_shaped", "category": "building", "pattern": pattern, "key": key, "result": {"id": f"backrooms:{name}", "count": count}})


for name in ALL:
    w(D + f"backrooms/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [
        {"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"backrooms:{name}"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    if f"backrooms:{name}" not in pickaxe["values"]:
        pickaxe["values"].append(f"backrooms:{name}")
w(D + "minecraft/tags/block/mineable/pickaxe.json", pickaxe)
recipe("lab_metal_panel", ["II", "II"], {"I": I}, 8)
recipe("lab_metal_panel_vented", ["P", "B"], {"P": "backrooms:lab_metal_panel", "B": M + "iron_bars"}, 2)
recipe("lab_metal_panel_riveted", ["PN", "NP"], {"P": "backrooms:lab_metal_panel", "N": M + "iron_nugget"}, 2)
recipe("lab_reinforced_glass", ["GIG", "IGI", "GIG"], {"G": M + "glass", "I": M + "iron_bars"}, 5)
recipe("lab_hazard_plating", ["PY", "BP"], {"P": "backrooms:lab_metal_panel", "Y": M + "yellow_dye", "B": M + "black_dye"}, 2)
recipe("lab_containment_housing", ["PQP", "QLQ", "PQP"], {"P": "backrooms:lab_metal_panel", "Q": M + "quartz", "L": M + "light_blue_dye"}, 4)
recipe("lab_machine_foundation", ["PPP", "SSS"], {"P": "backrooms:lab_metal_panel_riveted", "S": M + "smooth_stone"}, 6)
recipe("lab_machine_foundation_lit", ["F", "L"], {"F": "backrooms:lab_machine_foundation", "L": M + "glowstone_dust"}, 1)
recipe("lab_grating", ["BBB"], {"B": M + "iron_bars"}, 6)
recipe("lab_grate_steps", ["G  ", "GG ", "GGG"], {"G": "backrooms:lab_grating"}, 4)
recipe("lab_grate_ramp", ["  G", " GG"], {"G": "backrooms:lab_grating"}, 3)
recipe("lab_safety_railing", ["YYY", "I I"], {"Y": M + "yellow_dye", "I": I}, 6)
recipe("lab_crt_monitor", ["III", "IGI", "IRI"], {"I": I, "G": M + "glass", "R": RS}, 1)
recipe("lab_gauge_panel", ["PCP", "PRP"], {"P": "backrooms:lab_metal_panel", "C": M + "clock", "R": RS}, 2)
recipe("lab_oscilloscope", ["PGP", "PRP"], {"P": "backrooms:lab_metal_panel", "G": M + "glass_pane", "R": M + "redstone_torch"}, 1)
recipe("lab_switch_panel", ["LLL", "PRP"], {"L": M + "lever", "P": "backrooms:lab_metal_panel", "R": RS}, 2)
recipe("lab_warning_light", [" R ", "GLG", " I "], {"R": M + "red_dye", "G": G, "L": M + "redstone_lamp", "I": I}, 2)
recipe("lab_rotating_beacon", [" O ", "GLG", " I "], {"O": M + "orange_dye", "G": G, "L": M + "redstone_lamp", "I": I}, 2)
recipe("lab_power_distribution_unit", ["PRP", "PCP", "PRP"], {"P": "backrooms:lab_metal_panel", "R": RS, "C": M + "copper_block"}, 1)
recipe("lab_transformer", ["CIC", "CRC", "PPP"], {"C": C, "I": I, "R": M + "redstone_block", "P": "backrooms:lab_metal_panel"}, 1)
recipe("lab_cable_tray", ["G", "C"], {"G": "backrooms:lab_grating", "C": "backrooms:rdd_cable_1"}, 4)
recipe("lab_cooling_unit", ["PBP", "BFB", "PBP"], {"P": "backrooms:lab_metal_panel_vented", "B": M + "iron_bars", "F": M + "breeze_rod"}, 1)
recipe("lab_coolant_pipe", ["PLP"], {"P": "backrooms:lab_metal_panel", "L": M + "light_blue_dye"}, 4)
w(R + "lang/en_us.json", lang)
print("rdd lab done:", len(ALL), "blocks")
