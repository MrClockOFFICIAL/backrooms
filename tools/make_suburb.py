"""Clockwork Suburbs blocks (Beta 1.1): untinted green grass and foliage, a street lamp pole and lantern.
Writes textures, models, blockstates, items and lang lines under src/main/resources/assets/backrooms/. Deterministic; touches no sounds."""
import json, os
import numpy as np
from PIL import Image

R = "src/main/resources/assets/backrooms/"
rng = np.random.default_rng(1109)
lang = json.load(open(R + "lang/en_us.json"))


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(obj, open(path, "w"), indent=1)


def tex(name, arr):
    os.makedirs(R + "textures/block", exist_ok=True)
    Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGB").save(R + f"textures/block/{name}.png")


def noise_img(base, var, n=16):
    a = np.zeros((n, n, 3), np.float32)
    a[:] = base
    a += rng.normal(0, var, (n, n, 1))
    return a


def standard(name, title, model):
    w(R + f"models/block/{name}.json", model)
    w(R + f"blockstates/{name}.json", {"variants": {"": {"model": f"backrooms:block/{name}"}}})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/{name}"}})
    lang[f"block.backrooms.{name}"] = title


# grass: bright lawn green, blade streaks; the side is dirt under a ragged green fringe
top = noise_img((88, 160, 52), 9)
for _ in range(40):
    x, y = rng.integers(0, 16, 2)
    top[y, x] = (118, 190, 70) if rng.random() < 0.5 else (62, 128, 40)
tex("suburb_grass_top", top)
dirt = noise_img((122, 88, 58), 8)
for _ in range(14):
    x, y = rng.integers(0, 16, 2)
    dirt[y, x] = (96, 68, 44)
tex("suburb_dirt", dirt)
side = dirt.copy()
for x in range(16):
    h = 3 + int(rng.integers(0, 3))
    for y in range(h):
        side[y, x] = top[(y + x) % 16, x]
tex("suburb_grass_side", side)
standard("suburb_grass", "Lawn", {"parent": "minecraft:block/cube_bottom_top", "textures": {
    "top": "backrooms:block/suburb_grass_top", "bottom": "backrooms:block/suburb_dirt", "side": "backrooms:block/suburb_grass_side"}})

# foliage: dense, dappled green (opaque)
leaf = noise_img((54, 118, 40), 10)
for _ in range(60):
    x, y = rng.integers(0, 16, 2)
    leaf[y, x] = (84, 156, 54) if rng.random() < 0.55 else (34, 84, 30)
tex("suburb_foliage", leaf)
standard("suburb_foliage", "Foliage", {"parent": "minecraft:block/cube_all", "textures": {"all": "backrooms:block/suburb_foliage"}})

# lamp: dark steel pole, and a lantern with a glowing housing
metal = noise_img((52, 56, 60), 3)
metal[:, ::4] += 8
tex("street_lamp_metal", metal)
glow = noise_img((255, 240, 196), 4)
glow[0, :] = glow[15, :] = glow[:, 0] = glow[:, 15] = (150, 140, 110)
tex("street_lamp_glow", glow)
tex("street_lamp_glow_off", noise_img((92, 90, 80), 3))


def box(f, t, tx):
    return {"from": f, "to": t, "faces": {d: {"uv": [0, 0, 16, 16], "texture": "#" + tx} for d in ("north", "south", "east", "west", "up", "down")}}


standard("street_lamp_pole", "Lamp Pole", {"textures": {"m": "backrooms:block/street_lamp_metal", "particle": "backrooms:block/street_lamp_metal"},
                                           "elements": [box([6, 0, 6], [10, 16, 10], "m"), box([5, 0, 5], [11, 2, 11], "m")]})
standard("street_lamp", "Street Lamp", {"textures": {"m": "backrooms:block/street_lamp_metal", "g": "backrooms:block/street_lamp_glow", "particle": "backrooms:block/street_lamp_metal"},
                                        "elements": [box([6, 0, 6], [10, 3, 10], "m"), box([4, 3, 4], [12, 11, 12], "g"), box([3, 11, 3], [13, 13, 13], "m"), box([6, 13, 6], [10, 15, 10], "m")]})

lamp_els = [box([6, 0, 6], [10, 3, 10], "m"), box([4, 3, 4], [12, 11, 12], "g"), box([3, 11, 3], [13, 13, 13], "m"), box([6, 13, 6], [10, 15, 10], "m")]
w(R + "models/block/street_lamp_off.json", {"textures": {"m": "backrooms:block/street_lamp_metal", "g": "backrooms:block/street_lamp_glow_off", "particle": "backrooms:block/street_lamp_metal"}, "elements": lamp_els})
w(R + "blockstates/street_lamp.json", {"variants": {"lit=true": {"model": "backrooms:block/street_lamp"}, "lit=false": {"model": "backrooms:block/street_lamp_off"}}})

# the utility tunnels: panelled concrete walls, a grated floor, caged ceiling lights and a steel pipe run
wall = noise_img((96, 99, 102), 4)
wall[7:9, :] = (62, 64, 68)
wall[:, 7:9] = (62, 64, 68)
wall[0, :] = wall[:, 0] = (80, 82, 86)
tex("tunnel_wall", wall)
floor = noise_img((58, 60, 63), 3)
for y in range(16):
    for x in range(16):
        if (x + y) % 4 == 0 or (x - y) % 4 == 0: floor[y, x] = (38, 40, 43)
tex("tunnel_floor", floor)
lamp = noise_img((255, 248, 214), 3)
lamp[0:2, :] = lamp[14:16, :] = lamp[:, 0:2] = lamp[:, 14:16] = (74, 76, 80)
lamp[7:9, 2:14] = (150, 146, 126)
lamp[2:14, 7:9] = (150, 146, 126)
tex("tunnel_light", lamp)
pipe = noise_img((112, 118, 124), 3)
pipe[:, 6:10] += 14
pipe[:, 0:2] = pipe[:, 14:16] = (70, 74, 80)
pipe[3:5, :] = (150, 74, 40)
pipe[11:13, :] = (150, 74, 40)
tex("tunnel_pipe", pipe)
for n, t in (("tunnel_wall", "Tunnel Wall"), ("tunnel_floor", "Tunnel Floor"), ("tunnel_light", "Tunnel Light")):
    standard(n, t, {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{n}"}})
pm = {"textures": {"m": "backrooms:block/tunnel_pipe", "particle": "backrooms:block/tunnel_pipe"}, "elements": [box([4, 4, 0], [12, 12, 16], "m")]}
w(R + "models/block/tunnel_pipe_z.json", pm)
w(R + "models/block/tunnel_pipe_x.json", pm)
w(R + "blockstates/tunnel_pipe.json", {"variants": {"axis=z": {"model": "backrooms:block/tunnel_pipe_z"}, "axis=x": {"model": "backrooms:block/tunnel_pipe_x", "y": 90}}})
w(R + "items/tunnel_pipe.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/tunnel_pipe_z"}})
lang["block.backrooms.tunnel_pipe"] = "Tunnel Pipe"

# ---- more tunnel detail: wall and floor variants, a vent, valve, signs, crates, a dead lamp, a cable tray
def variant(base):
    return base.copy()


def px(a, x, y, c):
    if 0 <= x < 16 and 0 <= y < 16: a[y, x] = c


w_panel = wall.copy()
w_panel[3:13, 3:13] = (66, 70, 76)
w_panel[3, 3:13] = w_panel[12, 3:13] = w_panel[3:13, 3] = w_panel[3:13, 12] = (34, 36, 40)
for x, y in ((4, 4), (11, 4), (4, 11), (11, 11)): px(w_panel, x, y, (150, 150, 154))
for k in range(4): w_panel[5:7, 5 + k * 2] = (22, 22, 24)
px(w_panel, 10, 9, (60, 220, 90)); px(w_panel, 9, 9, (220, 60, 50)); px(w_panel, 8, 9, (230, 200, 60))
tex("tunnel_wall_panel", w_panel)
w_haz = wall.copy()
for y in range(10, 16):
    for x in range(16):
        w_haz[y, x] = (232, 190, 30) if ((x + y) // 3) % 2 == 0 else (28, 28, 30)
tex("tunnel_wall_hazard", w_haz)
w_rust = wall.copy()
for x in rng.choice(16, 6, replace=False):
    for y in range(int(rng.integers(5, 14))):
        w_rust[y, x] = (140 - y * 3, 78 - y * 2, 42)
tex("tunnel_wall_rust", w_rust)
w_moss = wall.copy()
for y in range(8, 16):
    for x in range(16):
        if rng.random() < (y - 6) / 11: w_moss[y, x] = (52 + int(rng.integers(0, 20)), 96 + int(rng.integers(0, 25)), 48)
tex("tunnel_wall_moss", w_moss)
w_vent = wall.copy()
w_vent[3:13, 2:14] = (28, 30, 32)
for y in range(4, 13, 2): w_vent[y, 2:14] = (110, 114, 118)
tex("tunnel_vent", w_vent)
w_valve = wall.copy()
import math
for a_ in range(0, 360, 6):
    px(w_valve, int(round(8 + 5 * math.cos(math.radians(a_)))), int(round(8 + 5 * math.sin(math.radians(a_)))), (190, 40, 36))
w_valve[8, 3:14] = (190, 40, 36); w_valve[3:14, 8] = (190, 40, 36); w_valve[7:10, 7:10] = (90, 20, 20)
tex("tunnel_valve", w_valve)
for n, ar in (("sign_a", -1), ("sign_b", 1)):
    sg = wall.copy()
    sg[3:13, 1:15] = (30, 90, 62)
    sg[3, 1:15] = sg[12, 1:15] = sg[3:13, 1] = sg[3:13, 14] = (230, 230, 226)
    for k in range(-4, 5):
        px(sg, 8 + k, 8, (240, 240, 236))
    for k in range(0, 4):
        px(sg, 8 + ar * (4 - k), 8 - k, (240, 240, 236)); px(sg, 8 + ar * (4 - k), 8 + k, (240, 240, 236))
    tex("tunnel_wall_" + n, sg)
w_warn = wall.copy()
for y in range(2, 13):
    half = (y - 2) // 2
    for x in range(8 - half, 9 + half): px(w_warn, x, y, (236, 196, 28))
for y in range(6, 10): px(w_warn, 8, y, (24, 24, 26))
px(w_warn, 8, 11, (24, 24, 26))
tex("tunnel_wall_warning", w_warn)
f_pud = noise_img((26, 38, 48), 2)
for _ in range(14):
    x, y = rng.integers(0, 16, 2); f_pud[y, x] = (88, 118, 140)
tex("tunnel_puddle", f_pud)
f_drain = floor.copy()
f_drain[3:13, 3:13] = (18, 20, 22)
for x in range(4, 13, 2): f_drain[3:13, x] = (70, 74, 78)
tex("tunnel_drain", f_drain)
f_haz = floor.copy()
for y in range(16):
    for x in range(16): f_haz[y, x] = (214, 176, 28) if ((x + y) // 3) % 2 == 0 else (30, 30, 32)
tex("tunnel_floor_hazard", f_haz)
dead = lamp.copy() * 0.0 + np.array((70, 72, 74), np.float32)
dead[7:9, 2:14] = (50, 52, 54); dead[2:14, 7:9] = (50, 52, 54)
tex("tunnel_light_dead", dead)
crate = noise_img((156, 112, 62), 5)
crate[0:2, :] = crate[14:16, :] = crate[:, 0:2] = crate[:, 14:16] = (104, 70, 38)
for k in range(2, 14): px(crate, k, k, (118, 80, 44)); px(crate, 15 - k, k, (118, 80, 44))
tex("tunnel_crate", crate)
tray = noise_img((46, 48, 52), 2)
tray[:, 0:2] = tray[:, 14:16] = (86, 88, 94)
for x, c in ((4, (200, 50, 40)), (6, (40, 80, 200)), (8, (30, 30, 30)), (10, (230, 200, 40)), (12, (40, 160, 70))): tray[:, x] = c
tex("tunnel_tray", tray)
for n, t in (("wall_panel", "Junction Box"), ("wall_hazard", "Hazard Stripe Wall"), ("wall_rust", "Rusted Tunnel Wall"), ("wall_moss", "Mossy Tunnel Wall"),
             ("vent", "Tunnel Vent"), ("valve", "Valve Wheel"), ("wall_sign_a", "Tunnel Sign (left)"), ("wall_sign_b", "Tunnel Sign (right)"),
             ("wall_warning", "Warning Sign"), ("puddle", "Tunnel Puddle"), ("drain", "Floor Drain"), ("floor_hazard", "Hazard Stripe Floor"),
             ("light_dead", "Dead Tunnel Light"), ("crate", "Maintenance Crate")):
    nn = "tunnel_" + n
    standard(nn, t, {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{nn}"}})
tm = {"textures": {"m": "backrooms:block/tunnel_tray", "particle": "backrooms:block/tunnel_tray"}, "elements": [box([2, 13, 0], [14, 16, 16], "m")]}
w(R + "models/block/tunnel_tray_z.json", tm)
w(R + "models/block/tunnel_tray_x.json", tm)
w(R + "blockstates/tunnel_tray.json", {"variants": {"axis=z": {"model": "backrooms:block/tunnel_tray_z"}, "axis=x": {"model": "backrooms:block/tunnel_tray_x", "y": 90}}})
w(R + "items/tunnel_tray.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/tunnel_tray_z"}})
lang["block.backrooms.tunnel_tray"] = "Cable Tray"

# ---- the "photo" set (Beta 1.1 final stage): 32 x 32 procedural surfaces with layered noise, wear, grime and cracks. They are drawn by code,
# not photographed. Asphalt, sidewalk slabs, worn yellow road paint, stucco, red brick and lap siding; the lawn and foliage are redone to match.
rng2 = np.random.default_rng(2610)
N = 32


def fbm(n=N, octs=(4, 8, 16, 32), amp=1.0):
    out = np.zeros((n, n), np.float32)
    for k, o in enumerate(octs):
        g = rng2.normal(0, 1, (o + 1, o + 1)).astype(np.float32)
        im = Image.fromarray(g, "F").resize((n, n), Image.BICUBIC)
        out += np.asarray(im) * (amp / (k + 1.5))
    return out


def rgb(base, n=N):
    a = np.zeros((n, n, 3), np.float32)
    a[:] = base
    return a


def crack(a, col, length=60):
    x, y = rng2.integers(4, N - 4, 2)
    dx, dy = rng2.choice([-1, 1]), rng2.choice([-1, 0, 1])
    for _ in range(length):
        a[y % N, x % N] = col
        if rng2.random() < 0.5: x += dx
        if rng2.random() < 0.5: y += dy
        if rng2.random() < 0.15: dy = rng2.choice([-1, 0, 1])


def asphalt():
    a = rgb((54, 56, 60)) + fbm(amp=7)[..., None] + rng2.normal(0, 5, (N, N, 1))
    for _ in range(70):                                              # aggregate stones
        x, y = rng2.integers(0, N, 2)
        a[y, x] = rng2.choice([86, 98, 40, 34]) + rng2.normal(0, 4, 3)
    for _ in range(2): crack(a, (24, 24, 26), 26)
    return a


def sidewalk():
    a = rgb((172, 170, 163)) + fbm(amp=5)[..., None] + rng2.normal(0, 2.5, (N, N, 1))
    a[:, 0] -= 26; a[0, :] -= 26; a[:, 1] -= 8; a[1, :] -= 8          # slab joints
    a[:, N // 2] -= 10 * (rng2.random(N) < 0.4)[:, None]
    for _ in range(40):
        x, y = rng2.integers(0, N, 2)
        a[y, x] -= rng2.integers(10, 38)
    crack(a, (110, 108, 102), 14)
    return a


def road_line():
    a = asphalt()
    wear = (fbm(amp=1.0) + rng2.normal(0, 0.5, (N, N))) > -0.6          # worn paint: broken in patches
    paint = rgb((216, 172, 34)) + rng2.normal(0, 6, (N, N, 1))
    a = np.where(wear[..., None], 0.18 * a + 0.82 * paint, a)
    return a


def stucco():
    a = rgb((226, 220, 206)) + fbm(octs=(8, 16, 32), amp=4)[..., None] + rng2.normal(0, 3, (N, N, 1))
    for x in range(N):                                               # rain streaks down from the top
        if rng2.random() < 0.22: a[: int(rng2.integers(6, 22)), x] -= rng2.integers(5, 14)
    return a


def brick():
    a = rgb((176, 168, 156))                                         # mortar
    for row in range(N // 8):
        off = 8 if row % 2 else 0
        for bx in range(-1, 3):
            x0, y0 = bx * 16 + off, row * 8
            c = np.array((150, 66, 48)) + rng2.normal(0, 9, 3) + np.array((rng2.normal(0, 10),) * 3) * np.array((1, 0.5, 0.4))
            for y in range(y0 + 1, y0 + 7):
                for x in range(x0 + 1, x0 + 15):
                    if 0 <= x < N and 0 <= y < N: a[y, x] = c + rng2.normal(0, 4, 3)
    a += fbm(amp=3)[..., None]
    return a


def siding():
    a = rgb((150, 160, 168))
    for y in range(N):
        t = (y % 8) / 7.0
        a[y] += 14 - 34 * t * t                                      # each board lit at its top edge, shadowed under the lap
        if y % 8 == 7: a[y] -= 30
    a += rng2.normal(0, 2.5, (N, N, 1)) + fbm(octs=(2, 4), amp=3)[..., None]
    for x in range(N):
        if rng2.random() < 0.3: a[:, x] -= 3
    return a


def lawn_top():
    a = rgb((70, 130, 44)) + fbm(octs=(4, 8, 16), amp=7)[..., None] * np.array([0.6, 1.0, 0.5]) + rng2.normal(0, 6, (N, N, 1)) * np.array([0.6, 1.0, 0.5])
    for _ in range(140):
        x, y = rng2.integers(0, N, 2)
        a[y, x] = (118, 176, 64) if rng2.random() < 0.5 else (44, 96, 32)
    for _ in range(6):                                               # clover and a dry blade or two
        x, y = rng2.integers(0, N, 2)
        a[y, x] = (160, 150, 70)
    return a


def lawn_side(top):
    d = rgb((112, 82, 56)) + fbm(octs=(8, 16), amp=5)[..., None] + rng2.normal(0, 6, (N, N, 1))
    for x in range(N):
        h = 5 + int(rng2.integers(0, 5))
        for y in range(h): d[y, x] = top[(y + x) % N, x]
    return d


def foliage_tex():
    a = rgb((48, 108, 38)) + fbm(octs=(4, 8, 16, 32), amp=8)[..., None] * np.array([0.7, 1.0, 0.6])
    for _ in range(220):
        x, y = rng2.integers(0, N, 2)
        a[y, x] = (86, 150, 52) if rng2.random() < 0.5 else (28, 70, 26)
    return a


tex("road_asphalt", asphalt()); tex("road_sidewalk", sidewalk()); tex("road_line", road_line())
tex("wall_stucco", stucco()); tex("wall_brick", brick()); tex("wall_siding", siding())
lt = lawn_top(); tex("suburb_grass_top", lt); tex("suburb_grass_side", lawn_side(lt)); tex("suburb_foliage", foliage_tex())
for n, t in (("road_asphalt", "Asphalt"), ("road_sidewalk", "Sidewalk"), ("road_line", "Road Paint"), ("wall_stucco", "Stucco"), ("wall_brick", "Brick Wall"), ("wall_siding", "Lap Siding")):
    standard("suburb_" + n, t, {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{n}"}})

w(R + "models/item/base_key.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "minecraft:block/tripwire_hook"}})
w(R + "items/base_key.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/base_key"}})
lang["item.backrooms.base_key"] = "Base Locker Key"
lang["block.backrooms.locker_locked"] = "The locker is locked."
lang["entity.backrooms.suburb_car"] = "Car"
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1)
