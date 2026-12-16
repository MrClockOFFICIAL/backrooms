#!/usr/bin/env python3
"""Level 0.11 "Water Damage" (the Level 0 update): the blocks of Level 0 after the water got in. Rising-damp wallpaper (a low and a
high block, so the stain climbs two blocks), peeling chevron showing plaster, mouldy dotted paper over dark wainscoting,
green-mould plaster, stained yellow concrete; bare concrete, terracotta, mossy carpet and wet shiny concrete floors; a
stained drop ceiling, a stained popcorn ceiling, and a collapsed ceiling with joists; and the ankle-deep water film.
Every texture tiles; each block has four variants picked at random by its blockstate (nothing is turned, so the edges
keep matching, as with the basement's grime).

    python3 tools/make_level0_water.py
"""
import json

import numpy as np
from PIL import Image

R = "src/main/resources/assets/backrooms/"
B = R + "textures/block/"
N = 256
V = 4
rng = np.random.default_rng(1111)
YY, XX = np.mgrid[0:N, 0:N]


def load(name):
    return np.asarray(Image.open(B + name + ".png").convert("RGB").resize((N, N), Image.LANCZOS), float)


def save(a, name):
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGB").save(B + name + ".png")


def tnoise(cells, octaves=3):
    out, amp, tot = np.zeros((N, N)), 1.0, 0.0
    for o in range(octaves):
        c = cells * 2 ** o
        g = rng.random((c, c))
        xs = np.arange(N) * c / N
        i0 = np.floor(xs).astype(int) % c
        i1 = (i0 + 1) % c
        f = xs - np.floor(xs)
        f = f * f * (3 - 2 * f)
        top = g[i0][:, i0] * (1 - f)[None, :] + g[i0][:, i1] * f[None, :]
        bot = g[i1][:, i0] * (1 - f)[None, :] + g[i1][:, i1] * f[None, :]
        out += amp * (top * (1 - f)[:, None] + bot * f[:, None])
        tot += amp
        amp *= 0.5
    out /= tot
    return (out - out.min()) / (out.max() - out.min() + 1e-9)


def hnoise(cells, octaves=2):
    """Noise along x only (one row), wrapping: the stain's edge height."""
    return tnoise(cells, octaves)[0]


# the same across a block's left and right edges for every variant, so stains carry on from block to block
EDGE_X = np.clip(np.minimum(XX, N - 1 - XX) / 40.0, 0, 1)
EDGE_X = EDGE_X * EDGE_X * (3 - 2 * EDGE_X)
SHARED = {}


def shared(key, own):
    if key not in SHARED:
        SHARED[key] = own
    return SHARED[key] * (1 - EDGE_X[0]) + own * EDGE_X[0]


def blend(a, col, amt):
    return a * (1 - amt[..., None]) + np.array(col, float) * amt[..., None]


def specks(a, amount=0.012, col=(40, 34, 22)):
    m = rng.random((N, N)) < amount
    a[m] = a[m] * 0.5 + np.array(col) * 0.5
    return a + ((rng.random((N, N)) - 0.5) * 12)[..., None]


def damp(a, low):
    """Rising damp: brown water stains climbing from the bottom of the wall, darkest at the bottom; the low block is stained
    most of the way up, the high block only to a tide line near the bottom (they meet at the seam)."""
    own = hnoise(6) * 0.3
    edge = shared("damp", own)                                  # 0..0.3 of extra rise
    top_low = 0.55 + edge                                       # fraction of the block's height the stain reaches
    prof = np.where(low, 1.0, 0.0)
    if low:
        h = np.clip(top_low + 0.0, 0, 1)
        top_frac = np.full(N, 1.0)                              # at the seam with the high block the stain is at its darkest edge
        reach = h
        depthf = 1 - YY / N                                     # 1 at the bottom (y = N-1 is the bottom in texture rows, flip below)
    # texture rows run top to bottom: the bottom of the block is the last row
    from_bottom = (N - 1 - YY) / N
    if low:
        reach = np.clip(0.75 + edge[None, :] * 0.8, 0, 1)
        s = np.clip(1 - from_bottom / reach, 0, 1) ** 0.6 * 0.9 + 0.1 * (from_bottom < reach)
        s = np.where(from_bottom < reach, s, 0)
        s = np.maximum(s, np.clip((from_bottom - 0.85) / 0.15, 0, 1) * 0)            # (the top row of this block meets the high block's bottom)
        s = np.where(from_bottom >= 0.93, 0.35 * (1 - (from_bottom - 0.93) / 0.07) + 0.0, s) if False else s
    else:
        reach = np.clip(0.18 + edge[None, :] * 0.7, 0, 1)
        s = np.where(from_bottom < reach, np.clip(1 - from_bottom / reach, 0, 1) ** 0.8 * 0.7, 0)
    s = s * (0.8 + 0.4 * tnoise(10, 3)) + 0.0
    line = (np.abs(from_bottom - reach) < 0.012) * 0.45 * (from_bottom < 0.99)       # the tide line, a darker rim
    s = np.clip(s + line, 0, 0.95)
    a = blend(a, (84, 58, 26), s * 0.8)
    a = a * (1 - 0.18 * s[..., None])
    return specks(a)


def peeling(a):
    plaster = np.array([196, 190, 176]) + (tnoise(18, 2)[..., None] - 0.5) * 22
    strips = np.zeros((N, N))
    for _ in range(rng.integers(3, 6)):                         # long strips torn down from the top
        x, w, ln = rng.integers(0, N), rng.integers(10, 26), rng.integers(80, N)
        wob = (tnoise(6, 2)[0] - 0.5) * 8
        for dx in range(w):
            col = (x + dx + int(wob[dx * 4 % N])) % N
            end = ln - abs(dx - w / 2) * 3
            strips[: max(0, int(end)), col] = 1
    strips = np.maximum(strips, (tnoise(5, 3) > 0.74).astype(float))
    edge = (strips > 0) & (np.roll(strips, 3, axis=1) == 0) | (strips > 0) & (np.roll(strips, -3, axis=0) == 0)
    a = np.where((strips > 0)[..., None], plaster, a)
    a[edge] *= 0.7
    a = blend(a, (110, 92, 60), np.clip(tnoise(8, 3) - 0.55, 0, 1) * 1.2)
    return specks(a)


def mould(a, amount, col=(52, 78, 36)):
    m = np.clip((tnoise(9, 4) - (1 - amount)) / amount, 0, 1) ** 1.3
    a = blend(a, col, m * 0.75)
    return specks(a, 0.02, (30, 48, 26))


def wainscot():
    a = np.zeros((N, N, 3))
    plank = N // 4
    for i in range(4):                                          # four dark boards across, a rail on top
        shade = np.array([70, 46, 30]) * rng.uniform(0.85, 1.1)
        g = tnoise(14, 2)[:, i * plank:(i + 1) * plank, None] * 0.18
        a[:, i * plank:(i + 1) * plank] = shade * (1 + g)
        a[:, i * plank:i * plank + 2] *= 0.5
    a[: N // 8] *= 0.78                                          # the rail's shadow line
    a[N // 8 - 3: N // 8] *= 0.55
    return mould(a, 0.28, (46, 66, 34))


def concrete_stained(base):
    a = base.copy()
    lum = a.mean(axis=2, keepdims=True)
    a = a * 0.35 + lum * 0.65 * np.array([1.0, 0.92, 0.55]) * 0.9                       # grimy yellow concrete
    a = a * (0.85 + 0.3 * tnoise(8, 3)[..., None])
    s = np.clip((tnoise(5, 3) - 0.5) / 0.3, 0, 1)
    a = blend(a, (50, 40, 24), s * 0.55)
    for _ in range(8):                                          # streaks
        x, w = rng.integers(0, N), rng.integers(2, 6)
        k = 0.3 + rng.random() * 0.4
        for dx in range(-w, w + 1):
            a[:, (x + dx) % N] *= 1 - k * (1 - abs(dx) / (w + 1)) * (0.5 + 0.5 * tnoise(4, 2)[:, 0])[:, None]
    return specks(a, 0.015)


def floor_concrete(base):
    a = concrete_stained(base)
    return a * 0.9


def terracotta():
    a = np.zeros((N, N, 3))
    t = N // 4
    for i in range(4):
        for j in range(4):
            shade = np.array([170, 88, 52]) * rng.uniform(0.86, 1.1)
            a[j * t:(j + 1) * t, i * t:(i + 1) * t] = shade * (1 + (tnoise(6, 2)[:t, :t, None] - 0.5) * 0.2)
            a[j * t:(j + 1) * t, i * t:i * t + 2] *= 0.55
            a[j * t:j * t + 2, i * t:(i + 1) * t] *= 0.55
    return blend(specks(a), (80, 60, 40), np.clip(tnoise(7, 3) - 0.6, 0, 1))


def mossy_carpet(base):
    a = base * 0.55
    m = np.clip((tnoise(12, 4) - 0.42) / 0.3, 0, 1)
    a = blend(a, (58, 92, 40), m * 0.85)
    return specks(a, 0.03, (40, 70, 30))


def rotten(base):
    # carpet gone soft: dark, stained brown, slightly mossy, with a few darker boards showing through
    a = base * 0.5
    m = np.clip((tnoise(7, 3) - 0.35) / 0.3, 0, 1)
    a = blend(a, (64, 46, 28), m * 0.8)
    b = np.clip((tnoise(14, 2) - 0.6) / 0.15, 0, 1)
    a = blend(a, (36, 26, 16), b * 0.7)
    return specks(a, 0.035, (30, 40, 22))


def wet(base):
    a = concrete_stained(base) * 0.75
    sheen = tnoise(3, 2)
    a = a + (sheen[..., None] - 0.4) * np.array([38, 40, 44])                    # a dull reflection
    puddle = np.clip((tnoise(5, 3) - 0.5) / 0.15, 0, 1)
    return blend(a, (70, 78, 80), puddle * 0.5)


def ceiling_stained(base):
    a = base.copy()
    for _ in range(rng.integers(1, 4)):
        cx, cy, r = rng.integers(60, N - 60), rng.integers(60, N - 60), rng.integers(20, 55)
        d = np.hypot(np.minimum(np.abs(XX - cx), N - np.abs(XX - cx)), np.minimum(np.abs(YY - cy), N - np.abs(YY - cy))) + tnoise(16, 2) * 14
        inner = np.clip(1 - d / r, 0, 1)
        a = blend(a, (150, 118, 62), inner * 0.7)
        a[np.abs(d - r) < 2.0] *= 0.7
    return specks(a, 0.01)


def popcorn(base):
    a = np.full((N, N, 3), 206.0) * np.array([1.0, 0.96, 0.84])
    lumps = tnoise(64, 1)
    a = a * (0.8 + 0.4 * lumps[..., None])
    a = blend(a, (140, 108, 56), np.clip(tnoise(5, 3) - 0.45, 0, 1) * 1.3)
    return specks(a, 0.02, (110, 90, 60))


def joists():
    a = np.zeros((N, N, 3))
    a[:] = np.array([36, 30, 24])                               # the dark void between
    for i in range(2):                                          # two joists running across, planks above, ducts' hint
        y0 = 30 + i * 128
        g = tnoise(12, 2)[y0:y0 + 62, :, None] * 0.2
        a[y0:y0 + 62] = np.array([96, 72, 46]) * (1 + g)
        a[y0:y0 + 3] *= 0.5
        a[y0 + 59:y0 + 62] *= 0.5
    a = blend(a, (60, 80, 40), np.clip(tnoise(6, 3) - 0.62, 0, 1))
    return specks(a, 0.03)


def water_film():
    a = np.zeros((N, N, 4))
    base = np.array([44, 52, 50]) + (tnoise(4, 3)[..., None] - 0.5) * np.array([26, 28, 30])
    ring = np.zeros((N, N))
    for _ in range(rng.integers(1, 4)):
        cx, cy, r = rng.integers(40, N - 40), rng.integers(40, N - 40), rng.integers(8, 34)
        d = np.hypot(np.minimum(np.abs(XX - cx), N - np.abs(XX - cx)), np.minimum(np.abs(YY - cy), N - np.abs(YY - cy)))
        ring = np.maximum(ring, np.abs(d - r) < 1.2)
    a[..., :3] = base + ring[..., None] * 24
    a[..., 3] = 168
    return a


paper, dots, carpet, tile, conc = load("level0_wallpaper"), load("level0_wallpaper_dots"), load("level0_carpet"), load("level0_ceiling_tile"), load("fisher_mill_concrete")
# the wallpapers are tinted dull so the damp reads against them
dull = lambda a: a * 0.88
BUILD = {
    "water_damp_low": lambda: damp(dull(paper), True),
    "water_damp_high": lambda: damp(dull(paper), False),
    "water_peeling": lambda: peeling(dull(paper)),
    "water_mould_dots": lambda: mould(dull(dots) * 0.85, 0.34),
    "water_wainscot": wainscot,
    "water_mould_plaster": lambda: mould(np.full((N, N, 3), 150.0) * np.array([0.86, 0.9, 0.7]) * (0.9 + 0.2 * tnoise(10, 3)[..., None]), 0.6, (46, 82, 38)),
    "water_concrete_stained": lambda: concrete_stained(conc),
    "water_floor_concrete": lambda: floor_concrete(conc),
    "water_floor_terracotta": terracotta,
    "water_floor_mossy": lambda: mossy_carpet(carpet),
    "water_floor_wet": lambda: wet(conc),
    "water_floor_rotten": lambda: rotten(carpet),
    "water_ceiling_stained": lambda: ceiling_stained(tile),
    "water_ceiling_popcorn": lambda: popcorn(tile),
    "water_ceiling_joists": joists,
}
NAMES = {"water_damp_low": "Damp Wallpaper (low)", "water_damp_high": "Damp Wallpaper (high)", "water_peeling": "Peeling Wallpaper",
         "water_mould_dots": "Mouldy Dotted Wallpaper", "water_wainscot": "Dark Wainscoting", "water_mould_plaster": "Green Mould Plaster",
         "water_concrete_stained": "Stained Yellow Concrete", "water_floor_concrete": "Bare Concrete Floor", "water_floor_terracotta": "Terracotta Floor",
         "water_floor_mossy": "Mossy Carpet", "water_floor_wet": "Wet Concrete", "water_floor_rotten": "Rotten Carpet", "water_ceiling_stained": "Stained Ceiling Tile",
         "water_ceiling_popcorn": "Stained Popcorn Ceiling", "water_ceiling_joists": "Collapsed Ceiling", "water_film": "Floodwater Film"}


def write(path, obj):
    with open(path, "w") as fh:
        json.dump(obj, fh, indent=1)


lang = json.load(open(R + "lang/en_us.json"))
for name, build in BUILD.items():
    SHARED.clear()
    variants = []
    for v in range(V):
        suffix = "" if v == 0 else f"_{v}"
        save(build(), name + suffix)
        write(R + f"models/block/{name}{suffix}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{name}{suffix}"}})
        variants.append({"model": f"backrooms:block/{name}{suffix}"})
    write(R + f"blockstates/{name}.json", {"variants": {"": variants}})
    write(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/{name}"}})
    lang["block.backrooms." + name] = "Level 0.11 " + NAMES[name]

variants = []                                                   # the film: a 2-pixel layer, no collision
for v in range(V):
    suffix = "" if v == 0 else f"_{v}"
    Image.fromarray(np.clip(water_film(), 0, 255).astype(np.uint8), "RGBA").save(B + "water_film" + suffix + ".png")
    write(R + f"models/block/water_film{suffix}.json", {"parent": "minecraft:block/block", "ambientocclusion": False,
          "textures": {"all": f"backrooms:block/water_film{suffix}", "particle": f"backrooms:block/water_film{suffix}"},
          "elements": [{"from": [0, 0, 0], "to": [16, 2, 16], "faces": {"up": {"texture": "#all"}, "north": {"texture": "#all", "uv": [0, 14, 16, 16]},
                                                                      "south": {"texture": "#all", "uv": [0, 14, 16, 16]}, "east": {"texture": "#all", "uv": [0, 14, 16, 16]},
                                                                      "west": {"texture": "#all", "uv": [0, 14, 16, 16]}}}]})
    variants.append({"model": f"backrooms:block/water_film{suffix}"})
write(R + "blockstates/water_film.json", {"variants": {"": variants}})
write(R + "items/water_film.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/water_film"}})
lang["block.backrooms.water_film"] = "Level 0.11 " + NAMES["water_film"]
open(R + "lang/en_us.json", "w").write(json.dumps(lang, indent=1, ensure_ascii=False))

# ------------------------------------------------------------------ the painted arrows (ref 16): a wall decal, four variants:
# 0 a big black curved arrow bending to the right, 1 to the left (mirrored), 2 and 3 the same, crossed out in red
from PIL import ImageDraw
M = 128


def arrow(flip, crossed):
    img = Image.new("RGBA", (M * 4, M * 4), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    pts = []
    for i in range(41):                                          # a quadratic curve from the lower left, swinging up and over to the right
        t = i / 40
        x = (1 - t) ** 2 * 70 + 2 * (1 - t) * t * 60 + t * t * 400
        y = (1 - t) ** 2 * 440 + 2 * (1 - t) * t * 40 + t * t * 200
        pts.append((x, y))
    d.line(pts, fill=(14, 14, 12, 255), width=34, joint="curve")
    (x0, y0), (x1, y1) = pts[-3], pts[-1]
    import math
    a = math.atan2(y1 - y0, x1 - x0)
    tip = (x1 + 40 * math.cos(a), y1 + 40 * math.sin(a))
    L = [(tip[0], tip[1])] + [(x1 + 56 * math.cos(a + k) , y1 + 56 * math.sin(a + k)) for k in (2.5, -2.5)]
    d.polygon(L, fill=(14, 14, 12, 255))
    for _ in range(7):                                           # drips
        x = rng.choice([p[0] for p in pts[::2]])
        yy = [p[1] for p in pts if abs(p[0] - x) < 12]
        y = yy[0] + 14 if yy else 200
        d.line([(x, y), (x, y + rng.integers(20, 90))], fill=(14, 14, 12, 255), width=int(rng.integers(3, 7)))
    if crossed:
        d.line([(60, 120), (440, 420)], fill=(120, 18, 14, 255), width=22)
        d.line([(440, 110), (70, 430)], fill=(120, 18, 14, 255), width=22)
    img = img.resize((M, M), Image.LANCZOS)
    if flip:
        img = img.transpose(Image.FLIP_LEFT_RIGHT)
    a = np.asarray(img).copy()
    a[..., 3] = (a[..., 3] * (0.85 + 0.15 * tnoise(8, 2)[::2, ::2][:M, :M])).astype(np.uint8)
    return Image.fromarray(a, "RGBA")


vs = {}
for v, (flip, crossed) in enumerate(((False, False), (True, False), (False, True), (True, True))):
    arrow(flip, crossed).save(B + f"water_arrow_{v}.png")
    write(R + f"models/block/water_arrow_{v}.json", {"parent": "minecraft:block/block", "textures": {"t": f"backrooms:block/water_arrow_{v}", "particle": f"backrooms:block/water_arrow_{v}"},
          "elements": [{"from": [0, 0, 15.9], "to": [16, 16, 15.9], "faces": {"north": {"texture": "#t", "uv": [0, 0, 16, 16]}}}]})
    for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        vs[f"facing={f},variant={v}"] = dict({"model": f"backrooms:block/water_arrow_{v}"}, **({"y": y} if y else {}))
write(R + "blockstates/water_arrow.json", {"variants": vs})
write(R + "items/water_arrow.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/water_arrow_0"}})
lang = json.load(open(R + "lang/en_us.json"))
lang["block.backrooms.water_arrow"] = "Painted Arrow"
open(R + "lang/en_us.json", "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
BUILD["water_arrow"] = None

# the loose sheets (the Clock Dimension's model and texture, a block of their own so they read the Water Damage papers)
write(R + "blockstates/water_paper.json", {"variants": {"": {"model": "backrooms:block/clock_paper"}}})
write(R + "items/water_paper.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/clock_paper"}})
lang = json.load(open(R + "lang/en_us.json"))
lang["block.backrooms.water_paper"] = "Loose Sheet"
open(R + "lang/en_us.json", "w").write(json.dumps(lang, indent=1, ensure_ascii=False))

for p in ("data/minecraft/tags/block/wither_immune.json", "data/minecraft/tags/block/dragon_immune.json"):
    path = "src/main/resources/" + p
    d = json.load(open(path))
    for n in [k for k in BUILD if BUILD[k]] + ["water_film", "water_arrow"]:
        if "backrooms:" + n not in d["values"]:
            d["values"].append("backrooms:" + n)
    open(path, "w").write(json.dumps(d, indent=1))
print(len(BUILD) + 1, "blocks")
