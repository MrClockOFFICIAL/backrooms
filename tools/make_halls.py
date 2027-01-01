#!/usr/bin/env python3
"""The Parking Lot's Halls: concrete, block, corrugated sheet, wet floors, pillars with stencilled letters and numbers, upright tubes, pipes, trays, and what's been left standing
about. Colours are the measured ones in docs/level1/recreations; every picture is painted here, none is cut from a photograph. Run it again after changing it; nothing it writes
is edited by hand.

    python3 tools/make_halls.py
"""
import json, math, os
import numpy as np
from PIL import Image, ImageDraw, ImageFont
import make_mill13 as K
import make_pipes as P
from make_pipes import clouds, noise, over, box, tube, facet, w
from make_mill13 import fbm, base, height, line, blockwork, scuffs, specks, runs, dirt, crack, bare, grit, smudged, M

R, ROOT, FACE, BOLD = P.R, P.ROOT, P.FACE, K.BOLD
STENCIL = ImageFont.truetype(BOLD, 46)
NAMES = {}


def T(m): return "backrooms:block/halls/" + m


P.T = K.T = T


def seed(n): P.rng = K.rng = np.random.default_rng(n); return K.rng


def save(name, a):
    p = R + "textures/block/halls/" + name + ".png"; os.makedirs(os.path.dirname(p), exist_ok=True)
    Image.fromarray(np.asarray(a, float).clip(0, 255).astype("uint8")).save(p, optimize=True)


def model(n, e, tex=None, ao=True):
    t = sorted({f["texture"][1:] for x in e for f in x["faces"].values()})
    w(R + f"models/block/halls/{n}.json", {"parent": "minecraft:block/block", "ambientocclusion": ao, "textures": {**{q: T((tex or {}).get(q, q)) for q in t}, "particle": T((tex or {}).get(t[0], t[0]))}, "elements": e})


def state(n, v): w(R + f"blockstates/hall_{n}.json", {"variants": v})
def item(n, m, name): w(R + f"items/hall_{n}.json", {"model": {"type": "minecraft:model", "model": T(m)}}); NAMES[n] = name


def turned(n, props):
    state(n, {",".join(x for x in (f"facing={f}", s) if x): {"model": T(m), **({"y": y} if y else {})} for s, m in props.items() for f, y in FACE.items()})


def axis(n, props):
    """Models run along x."""
    state(n, {",".join(x for x in (f"axis={a}", s) if x): {"model": T(m), **({"y": 90} if a == "z" else {})} for s, m in props.items() for a in "xz"})


FIRST = {}


def joined(a, key, v, sides):
    if v == 0: FIRST[key] = a.copy(); return a
    q = np.minimum(np.arange(M), M - 1 - np.arange(M)) / 26.; q = np.minimum(q[:, None], q[None, :]) if sides == 4 else np.repeat(q[None, :], M, 0)
    q = np.clip(q + .5 * (fbm(8, 3) - .5), 0, 1); q[:, 0] = q[:, -1] = 0
    if sides == 4: q[0] = q[-1] = 0
    return a * q[..., None] + FIRST[key] * (1 - q[..., None])


def blot(share, soft=9, c=4, o=5): f = fbm(c, o); return np.clip((f - np.quantile(f, 1 - share)) * soft, 0, 1)


# ------------------------------------------------------------------ 4 x 4 block pictures
def concrete(v):
    """Rendered grey concrete, poured in lifts; water has come down it."""
    a = base((142, 144, 143), .09, .035, 2.4)
    for x in (0, 128): a[:, x] *= .74; a[:, (x + 1) % M] *= 1.05
    for y in (64, 192):
        for x in (30, 98, 158, 226): yy, xx = np.mgrid[0:M, 0:M]; d = np.hypot(yy - y, xx - x); a = over(a, np.clip(3.4 - d, 0, 1) * .55, (70, 70, 68))
    a = specks(a, 120, ((92, 92, 90), (110, 110, 106)), 2, .7); a = scuffs(a, 6, (84, 84, 82)); a = dirt(a, (70, 69, 66), 44, .6)
    if v == 1: a = crack(a, 3, False)
    if v == 2: a = runs(a, 12, (82, 80, 74), (60, 230), .5); a = runs(a, 4, (124, 86, 52), strong=.35)
    if v == 3: a = bare(a, .07, (112, 110, 105)); a = over(a, blot(.18) * np.clip(1.2 - height() / 130, 0, 1) * .6, (52, 53, 49))
    return joined(a, "c", v, 2)


def white(v):
    """White paint on smooth concrete: scuffed at the bottom, lifting here and there."""
    a = base((204, 206, 204), .04, .02, 1.8); a = scuffs(a, 10, (120, 120, 118)); a = specks(a, 60, ((130, 128, 122),), 2, .6); a = dirt(a, (112, 109, 102), 40, .6)
    if v == 1: a = bare(a, .05, (142, 142, 138)); a = crack(a, 1, False)
    if v == 2: a = runs(a, 9, (150, 144, 130), strong=.4)
    if v == 3: a = bare(a, .13, (140, 140, 136)); a = over(a, blot(.12) * np.clip(1.3 - height() / 110, 0, 1) * .5, (74, 76, 70))
    return joined(a, "w", v, 2)


def cinder(v):
    """Grey blocks 32 by 16 px (half a metre by a quarter), mortar squeezed out of the joints."""
    a = base((128, 129, 127), .07, .06, 5); yy, xx = np.mgrid[0:M, 0:M]; r = yy // 16; j = (yy % 16 >= 14) | ((xx + (r % 2) * 16) % 32 >= 30)
    for yb in range(0, M, 16):
        for xb in range(0, M, 32): q = np.ix_(range(yb, yb + 14), [(xb + (yb // 16 % 2) * 16 + i) % M for i in range(30)]); a[q] *= 1 + K.rng.normal(0, .055)
    a = over(a, j * (.55 + .4 * fbm(16, 2)), (168, 167, 162)); a[np.roll(j, 1, 0) & ~j] *= .8; a = specks(a, 260, ((84, 84, 82), (150, 150, 146)), 2, .6); a = dirt(a, (78, 76, 72), 36, .5)
    if v == 1: a = crack(a, 2)
    if v == 2: a = runs(a, 9, (86, 84, 78), strong=.45)
    if v == 3: a = over(a, blot(.3, 7) * .75, (150, 150, 146))
    return joined(a, "b", v, 2)


def ribbed(v):
    """Corrugated white sheet: a rib every quarter block."""
    x = np.arange(M) % 16; s = np.interp(x, [0, 3, 5, 10, 12, 15], [.70, .78, 1.04, 1.06, .92, .72]); a = base((190, 193, 194), .05, .02, 1.6) * s[None, :, None]
    a[62:65] *= .8; a[190:193] *= .8; a = runs(a, 6 + 3 * v, (128, 100, 70), strong=.3 + .08 * v); a = dirt(a, (100, 98, 92), 40, .65); a = scuffs(a, 5 + v, (120, 120, 118))
    return joined(a, "r", v, 2)


def floor(v):
    """Power-floated slab under dust; damp in places."""
    a = base((160, 157, 150), .09, .05, 2.6); a = smudged(a, (122, 119, 112), (182, 180, 174)); a = specks(a, 100, ((90, 90, 88), (170, 170, 166)), 2, .6); a = scuffs(a, 6, (92, 92, 90), M)
    if v == 1: d = blot(.45, 12, 3); a = over(a, d * .55, (74, 75, 73)); a = over(a, np.exp(-((d - .5) * 5) ** 2) * .22, (168, 166, 158))
    if v == 2: a = crack(a, 3, False); a = grit(a, 260, .4)
    if v == 3: a = over(a, blot(.10, 14, 6) * .7, (44, 43, 42)); a = scuffs(a, 22, (58, 57, 56), M)
    return joined(a, "f", v, 4)


def ceiling(v):
    a = base((156, 155, 150), .07, .03, 2)
    for y in range(0, M, 32): a[y] *= .86; a[(y + 1) % M] *= 1.05; a[y:y + 32] *= 1 + K.rng.normal(0, .02)
    a = specks(a, 90, ((80, 80, 78),), 2, .7)
    if v: a = over(a, blot(.2, 6) * .5, (74, 72, 66)); a = over(a, blot(.06, 9) * .5, (128, 98, 62))
    return joined(a, "e", v, 4)


def gild_floor(v):
    """A warehouse floor, pale; paler strips filled in where walls once stood."""
    a = base((186, 168, 138), .07, .04, 2.4); a = smudged(a, (152, 132, 102), (204, 193, 172)); a = specks(a, 90, ((112, 104, 92), (214, 209, 198)), 2, .5); a = scuffs(a, 5, (118, 110, 98), M)
    yy, xx = np.mgrid[0:M, 0:M]; edge = lambda q, lo, hi: np.clip(np.minimum(q - lo, hi - q) / 2., 0, 1)
    if v == 1: a = over(a, edge(xx + 5 * (fbm(6, 3) - .5), M * .36, M * .52) * .75, (212, 208, 198))
    if v == 2: a = over(a, edge(yy + 5 * (fbm(6, 3) - .5), M * .6, M * .76) * .75, (212, 208, 198))
    if v == 3: a = crack(a, 2, False); a = over(a, blot(.12, 12, 4) * .4, (120, 111, 98))
    return joined(a, "gf", v, 4)


def vault_floor(v):
    a = base((152, 137, 107), .10, .05, 3); a = smudged(a, (114, 101, 77), (180, 164, 131)); a = scuffs(a, 9, (80, 71, 55), M)
    if v == 1: a = over(a, blot(.3, 9, 3) * .5, (74, 66, 51))
    if v == 2: a = crack(a, 2, False); a = grit(a, 300, .5)
    if v == 3: a = over(a, blot(.1, 14, 6) * .7, (44, 39, 31))
    return joined(a, "vf", v, 4)


def vault_wall(v):
    """Old brown render: what walls up half the arches."""
    a = base((170, 153, 121), .10, .05, 2.6); a = smudged(a, (136, 121, 93), (194, 178, 146))
    for x in range(0, M, 64): a[:, x] *= .92
    if v == 1: a = crack(a, 2, False)
    if v == 2: a = over(a, blot(.1, 10, 4) * .7, (96, 90, 80))
    yy = np.arange(M)[:, None]; a = a * (1 - .3 * np.clip((yy - M * .8) / (M * .2), 0, 1) ** 1.5)[..., None]
    return joined(a, "vw", v, 2)


def site_floor(v):
    """A floor under years of plaster dust."""
    a = base((176, 167, 155), .10, .05, 3); a = smudged(a, (128, 118, 107), (208, 200, 191)); a = grit(a, 420 + 200 * v, .7); a = specks(a, 160, ((214, 208, 200), (92, 84, 76)), 3, .8)
    if v: a = over(a, blot(.18, 10, 4) * .6, (212, 205, 197))
    return joined(a, "sf", v, 4)


def site_wall(v):
    """Scraped plaster: 0 dabs of filler, 1 a strip of yellow foam, 2 torn back in big patches, 3 pale with old black paint above."""
    a = base((130, 121, 109), .12, .06, 3); a = smudged(a, (96, 87, 77), (160, 151, 139)); a = specks(a, 60, ((206, 200, 191), (72, 64, 57)), 3, .7); yy, xx = np.mgrid[0:M, 0:M]; r = K.rng
    if v == 1: a = over(a, np.clip(np.minimum(xx - M * .56, M * .78 - xx + 6 * (fbm(9, 3) - .5)) / 3., 0, 1) * np.clip((yy - M * .22 + 30 * (fbm(6, 3) - .5)) / 4., 0, 1) * .9, (186, 158, 104))
    if v == 2: a = over(a, blot(.34, 22, 3) * .95, (196, 189, 178)); a = over(a, blot(.16, 26, 4) * .9, (186, 150, 82)); a = over(a, blot(.08, 24, 6) * .9, (92, 58, 44))
    if v == 3: a = over(a, np.ones((M, M)) * .6, (190, 183, 172))
    for _ in range(26 if v < 2 else 8):
        x, y, d = r.integers(12, M - 12), r.integers(8, M - 8), r.uniform(4, 9); a = over(a, np.clip((d - np.hypot((xx - x) * 1.2, yy - y) + 5 * (fbm(18, 2) - .5)) / 2., 0, 1) * .85, (211, 205, 196))
    top = {0: .12, 1: .24, 2: .2, 3: .27}[v]; a = over(a, np.clip((M * top - yy + 26 * (fbm(5, 4) - .5)) / 4., 0, 1) * .93, (26, 22, 21))
    if v: return a
    return a


def red_planks(v):
    """Rough boards, red-brown, laid flat."""
    a = np.zeros((M, M, 3)); r = K.rng
    for y in range(0, M, 32): c = np.array((96, 52, 31)) * r.uniform(.82, 1.14); a[y:y + 32] = c; a[y:y + 2] *= .35; x = int(r.integers(0, M)); a[y:y + 32, x:x + 2] *= .4
    g = np.repeat(fbm(40, 2)[:, :1], M, 1) * .7 + fbm(10, 4) * .3; return joined(scuffs(a * (1 + .34 * (g - .5))[..., None], 7, (58, 30, 18), M), "rp", v, 2)


def clean_white(v):
    """White paint kept up better than the garage's."""
    a = base((226, 225, 219), .05, .03, 2.4); a = smudged(a, (206, 204, 196), (238, 237, 232)); a = scuffs(a, 3 + 2 * v, (186, 182, 172), M); yy = np.arange(M)[:, None]
    a = a * (1 - .16 * np.clip((yy - M * .88) / (M * .12), 0, 1) ** 1.4)[..., None]
    if v == 2: a = over(a, blot(.05, 14, 6) * .6, (188, 184, 174))
    return joined(a, "cw", v, 2)


def pale(v):
    """The Corridors' walls: concrete cast against boards, painted white with a little blue in it."""
    a = base((220, 231, 241), .06, .04, 2.6); a = smudged(a, (192, 205, 218), (236, 244, 250)); yy = np.arange(M)[:, None]
    for x in range(0, M, 32): a[:, x:x + 1] *= .9; a[:, x + 1:x + 2] *= 1.03; a[:, x:x + 32] *= K.rng.uniform(.975, 1.02)
    a[M // 2 - 1:M // 2 + 1] *= .86
    if v == 1: a = crack(a, 2, False)
    if v == 2: a = over(a, blot(.07, 20, 5) * .8, (138, 146, 153))
    a = a * (1 - .2 * np.clip((yy - M * .86) / (M * .14), 0, 1) ** 1.4)[..., None]
    return joined(a, "pw", v, 2)


def pale_floor(v):
    a = base((120, 129, 135), .08, .05, 3); a = smudged(a, (98, 106, 111), (142, 151, 158)); a = scuffs(a, 6, (82, 88, 92), M)
    if v == 1: a = crack(a, 1, False)
    if v == 2: a = over(a, blot(.12, 12, 4) * .5, (84, 90, 94))
    return joined(a, "pf", v, 4)


def bricks(v):
    a = np.zeros((M, M, 3)) + np.array((112, 106, 98)); r = K.rng
    for j in range(M // 16):
        for i in range(-1, M // 32 + 1):
            x0 = i * 32 + (j % 2) * 16; c = np.array((142, 78, 60)) * r.uniform(.74, 1.12) * np.array((1, r.uniform(.94, 1.06), 1)); a[j * 16 + 2:j * 16 + 16, max(x0 + 2, 0):max(x0 + 32, 0)] = c
    a *= (1 + .22 * (fbm(26, 3) - .5) + .1 * (fbm(5, 3) - .5))[..., None]; return over(a, blot(.1, 9, 4) * .4, (176, 166, 152)) if v else a


def padding(v):
    """Rubber quilting, buttoned."""
    yy, xx = np.mgrid[0:M, 0:M]; q = 32; u, w = (xx % q) / q * 2 - 1, (yy % q) / q * 2 - 1; h = np.sqrt(np.clip((1 - u ** 4) * (1 - w ** 4), 0, 1))
    a = np.array((166, 158, 140)) * (.5 + .56 * h)[..., None] * (1 + .10 * (fbm(6, 4) - .5))[..., None]; a *= (1 - .10 * w * h)[..., None]
    return scuffs(a, 4, (110, 102, 88), M)


def old_floor(v):
    """Painted boards three hundred years old: the paint walked through to the wood in long streaks."""
    a = np.zeros((M, M, 3)); r = K.rng
    for x in range(0, M, 12):
        c = np.array((124, 107, 66)) * r.uniform(.84, 1.1); a[:, x:x + 12] = c; a[:, x:x + 1] *= .5; y = int(r.integers(0, M)); a[y:y + 1, x:x + 12] *= .55
    q = np.repeat(fbm(5, 4)[:, ::1][:1, :], M, 0) * .65 + fbm(4, 4) * .35; a = over(a, np.clip((q - np.quantile(q, .62)) * 9, 0, 1) * .8, (146, 126, 86)); a = over(a, np.clip((q - np.quantile(q, .9)) * 9, 0, 1) * .8, (92, 72, 46))
    a = a * (1 + .10 * (fbm(22, 2) - .5))[..., None]; return joined(scuffs(a, 6, (66, 56, 38), M), "of", v, 4)


MURALS = {"concrete": (concrete, 4, "Hall Concrete"), "white": (white, 4, "White Painted Concrete"), "cinder": (cinder, 4, "Rough Cinder Block"), "ribbed": (ribbed, 4, "Corrugated White Wall"),
          "floor": (floor, 4, "Hall Floor"), "ceiling": (ceiling, 2, "Hall Ceiling"), "gild_floor": (gild_floor, 4, "Warehouse Floor"), "vault_floor": (vault_floor, 4, "Vault Floor"), "vault_wall": (vault_wall, 3, "Vault Render"),
          "site_floor": (site_floor, 2, "Building Site Floor"), "old_floor": (old_floor, 2, "Worn Painted Boards"), "site_wall": (site_wall, 4, "Scraped Plaster"), "red_planks": (red_planks, 2, "Rough Red Boards"), "clean_white": (clean_white, 3, "White Warehouse Paint"),
          "pale": (pale, 3, "Corridor Wall"), "pale_floor": (pale_floor, 3, "Corridor Floor"), "brick": (bricks, 2, "Corridor Brick"), "padding": (padding, 1, "Rubber Padding")}
UNDER = {"floor": "ceiling_0", "gild_floor": "roof_dark", "vault_floor": "vault_wall_0", "site_floor": "roof_dark", "old_floor": "slats", "pale_floor": "pale_0"}                 # what each floor looks like from below


# ------------------------------------------------------------------ the Garden
GREENS = ((47, 55, 29), (62, 74, 36), (77, 87, 51), (84, 100, 48), (96, 102, 68), (70, 92, 40))


def blades(a, n, cols, long=(5, 13), wide=2):
    """Short blades and fallen leaves lying every way, painted over and over; they run off one side and on again at the other."""
    H, W = a.shape[:2]; im = Image.fromarray(a.clip(0, 255).astype("uint8")); d = ImageDraw.Draw(im); r = K.rng
    for _ in range(n):
        x, y, l, t = r.uniform(0, W), r.uniform(0, H), r.uniform(*long), r.uniform(0, 2 * math.pi); c = np.array(cols[int(r.integers(len(cols)))]) * r.uniform(.72, 1.25); dx, dy = math.cos(t) * l / 2, math.sin(t) * l / 2
        for ox in ((0, W) if x < 14 else (0, -W) if x > W - 14 else (0,)):
            for oy in ((0, H) if y < 14 else (0, -H) if y > H - 14 else (0,)): d.line((x + ox - dx, y + oy - dy, x + ox + dx, y + oy + dy), fill=tuple(int(q) for q in c.clip(0, 255)), width=int(r.integers(1, wide + 1)))
    return np.asarray(im, float)


def garden_floor(v):
    a = blades(base((46, 56, 28), .12, .08, 3), 7000, GREENS); a *= (.92 + .5 * fbm(3, 5))[..., None] * np.array((.98, 1.24, .86))
    if v == 1: q = blot(.3, 8, 5)[..., None] * .75; a = a * (1 - q) + blades(base((38, 44, 24), .1, .06, 3), 3000, GREENS[:3], (3, 7), 3) * q
    if v == 2: q = blot(.12, 14, 6)[..., None]; a = a * (1 - q) + base((120, 122, 100), .08, .05, 3) * q                    # concrete showing through
    if v == 3: a = blades(a, 260, ((122, 104, 52), (142, 128, 66), (96, 74, 40)), (3, 6), 3)
    return joined(a, "gf", v, 4)


def sunlit_floor(v): return joined(blades(base((126, 138, 62), .08, .06, 3), 7000, ((166, 176, 88), (190, 196, 112), (208, 208, 146), (150, 168, 74), (120, 138, 60))) * (.86 + .28 * fbm(4, 4))[..., None], "gs", v, 4)


def moss(v):
    """Old concrete gone green, darkest at the foot of it."""
    a = concrete(0) * .5 + base((120, 122, 88), .09, .05, 2.6) * .5; q = blot(.34 + .1 * v, 4, 4); up = (np.arange(M) / M)[:, None]; a = over(a, np.clip(q * .75 + np.clip(up * 1.6 - .95, 0, 1) * .6, 0, .85), (72, 82, 46))
    return joined(runs(a, 7, (74, 78, 50)), "gm", v, 2)


def sun_wall(v):
    a = base((166, 152, 100), .08, .05, 2.6); a = scuffs(a, 8, (132, 120, 78)); a = over(a, blot(.2, 5) * .4, (122, 114, 72)); a = over(a, blot(.08, 12, 6) * .6, (192, 184, 140))
    return joined(a, "gw", v, 2)


def leaf(d, x, y, l, t, c, wrap):
    """One leaf: a point, two shoulders, a stem end; lit on one half."""
    dx, dy = math.cos(t), math.sin(t); px, py = -dy, dx; wide = l * .36
    for ox in wrap[0]:
        for oy in wrap[1]:
            X, Y = x + ox, y + oy; tip, end, a, b = (X + dx * l, Y + dy * l), (X, Y), (X + dx * l * .4 + px * wide, Y + dy * l * .4 + py * wide), (X + dx * l * .4 - px * wide, Y + dy * l * .4 - py * wide)
            d.polygon((end, a, tip), fill=tuple(int(q) for q in np.clip(np.array(c) * 1.12, 0, 255)) + (255,)); d.polygon((end, b, tip), fill=tuple(int(q) for q in np.clip(np.array(c) * .8, 0, 255)) + (255,))


def ivy(n, W, H, count, size, where=None, stems=0, cols=GREENS, wrap=True):
    r = K.rng; im = Image.new("RGBA", (W, H), (0, 0, 0, 0)); d = ImageDraw.Draw(im); off = ((0, W, -W), (0, H, -H)) if wrap else ((0,), (0,))
    for _ in range(stems):
        x = r.uniform(W * .15, W * .85); d.line([(x + 3 * math.sin(q / H * 2 * math.pi + x), q) for q in range(0, H + 4, 4)], fill=(58, 48, 30, 255), width=2)
    k = 0
    for _ in range(count * 30):
        if k >= count: break
        x, y = r.uniform(0, W), r.uniform(0, H)
        if where is not None and r.random() > where(x / W, y / H): continue
        leaf(d, x, y, r.uniform(*size), r.uniform(.15, .85) * math.pi if r.random() < .75 else r.uniform(0, 2 * math.pi), np.array(cols[int(r.integers(len(cols)))]) * r.uniform(.8, 1.25), off); k += 1
    p = R + "textures/" + n + ".png"; os.makedirs(os.path.dirname(p), exist_ok=True); im.save(p, optimize=True); return np.asarray(im)


MURALS.update({"garden_floor": (garden_floor, 4, "Garden Floor"), "sunlit_floor": (sunlit_floor, 2, "Sunlit Garden Floor"), "moss": (moss, 2, "Overgrown Concrete"), "sun_wall": (sun_wall, 2, "Garden Wall")})
UNDER.update({"garden_floor": "moss_0", "sunlit_floor": "moss_0"})


def murals():
    for i, (m, (fn, n, name)) in enumerate(MURALS.items()):
        seed(100 + i); st = {}
        for v in range(n): save(f"{m}_{v}", fn(v))
        for v in range(4):
            for a in range(4):
                for b in range(4):
                    u, y = a * 4, 12 - b * 4; q, r = [u, y, u + 4, y + 4], [u + 4, y, u, y + 4]; k = f"{m}_{v % n}_{a}{b}"
                    f = {"south": q, "north": r, "west": q, "east": r, "up": [u, b * 4, u + 4, b * 4 + 4], "down": [u, b * 4 + 4, u + 4, b * 4]}; st[f"a={a},b={b},v={v}"] = {"model": T(k)}
                    if v >= n: continue
                    tex = {"t": T(f"{m}_{v}"), "particle": T(f"{m}_{v}")}
                    if m in UNDER: tex["c"] = T(UNDER[m]); tex["s"] = T("concrete_0")
                    w(R + f"models/block/halls/{k}.json", {"parent": "minecraft:block/block", "textures": tex, "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {
                        d: {"uv": z, "texture": "#t" if m not in UNDER or d == "up" else "#c" if d == "down" else "#s", "cullface": d} for d, z in f.items()}}]})
        state(m, st); item(m, f"{m}_0_00", name)


# ------------------------------------------------------------------ floor paint and water
def lines():
    seed(131)
    for n, col in (("line", (214, 214, 206)), ("line_yellow", (190, 158, 62))):
        a = np.zeros((64, 64, 4)); a[..., :3] = K.flat(col, 64, .06, 5); worn = clouds(64, 8) + .35 * noise(64, 32); a[..., 3] = np.where(worn > np.quantile(worn, .3), 235, 60); a[:, :26, 3] = a[:, 38:, 3] = 0; save(n, a)
        model(n, [{"from": [0, .15, 0], "to": [16, .15, 16], "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#" + n}}}], ao=False)
        state(n, {"axis=z": {"model": T(n)}, "axis=x": {"model": T(n), "y": 90}}); item(n, n, {"line": "Worn White Line", "line_yellow": "Worn Yellow Line"}[n])


def water():
    """Standing water, black and shining, a picture for each way its edges can go: which sides it goes on past (n, e, s, w). Lit ones carry a tube's reflection."""
    r = seed(132); n = 64; yy, xx = np.mgrid[0:n, 0:n] + .5; wob = (clouds(n, 4) - .5) * 14 + (noise(n, 12) - .5) * 5; sheen = clouds(n, 3); streak = (noise(n, 10) - .5) * 12; rip = np.clip((np.repeat(noise(n, 16)[:, :1], n, 1) * .6 + noise(n, 14) * .4 - .3) * 2.2, 0, 1)
    st = {}
    for k in range(16):
        d = np.full((n, n), 40.)
        for i, e in enumerate((yy, n - xx, n - yy, xx)):
            if not k >> i & 1: d = np.minimum(d, e - 9)
        for (i, j), c in {(0, 1): (n, 0), (1, 2): (n, n), (2, 3): (0, n), (3, 0): (0, 0)}.items():                # round the corners off
            if not k >> i & 1 and not k >> j & 1: rad = 26; cx, cy = abs(c[0] - 9 - rad), abs(c[1] - 9 - rad); far = np.hypot(xx - cx, yy - cy); inside = (np.sign(xx - cx) == (1 if c[0] else -1)) & (np.sign(yy - cy) == (1 if c[1] else -1)); d = np.where(inside, np.minimum(d, rad - far), d)
        fade = np.minimum.reduce([np.minimum(yy, n - yy), np.minimum(xx, n - xx)]) / 8; d = d + wob * np.clip(fade, 0, 1)
        for lit in (0, 1, 2):
            a = np.zeros((n, n, 4)); a[..., :3] = np.array((30, 31, 31)) + 26 * np.clip((sheen - .5) * 3, 0, 1)[..., None]
            body = np.clip(d / 2.5, 0, 1); rim = np.exp(-((d + 1.5) / 2.2) ** 2); a[..., 3] = np.maximum(body * 214, rim * 120); a[..., :3] = np.where((body < .5)[..., None], np.array((66, 66, 63)), a[..., :3])
            if not lit: save(f"water_{k}", a)
            else: u, v = (xx, yy) if lit == 1 else (yy, xx); g = np.exp(-((u - 32 + (streak if lit == 1 else streak.T)) / 7.) ** 2 - ((v - 32) / 17.) ** 2) * np.clip((rip if lit == 1 else rip.T) * 1.5, 0, 1) + .28 * np.exp(-((xx - 32) ** 2 + (yy - 32) ** 2) / 420.); a[..., :3] = (232, 238, 242); a[..., 3] = body * np.clip(g, 0, 1) * 235; save(f"glint_{k}_{lit}", a)
            model(f"water_{k}_{lit}", [{"from": [0, .2, 0], "to": [16, .2, 16], "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#t"}}}] + ([{"from": [0, .3, 0], "to": [16, .3, 16], "light_emission": 14, "shade_direction_override": "up", "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#g"}}}] if lit else []), {"t": f"water_{k}", **({"g": f"glint_{k}_{lit}"} if lit else {})}, ao=False)
            b = lambda i: str(bool(k >> i & 1)).lower()
            st[f"east={b(1)},north={b(0)},shine={lit},south={b(2)},west={b(3)}"] = {"model": T(f"water_{k}_{lit}")}
    state("water", st); item("water", "water_0_0", "Standing Water")


# ------------------------------------------------------------------ pillars: 2 x 2 blocks, 5 high
def pillars():
    r = seed(133); W, H = 128, 320
    kinds = {0: "plain", 1: "flaked", 2: "white", 3: "block", 4: "red", 5: "blue", 6: "green"}
    yy, xx = np.mgrid[0:H, 0:W]; up = H - 1 - yy
    def tall(col, broad, fine, grain): a = np.concatenate([base(col, broad, fine, grain), base(col, broad, fine, grain)])[:H, :W]; return a
    def field(c=4): return np.concatenate([fbm(c, 5), fbm(c, 5)])[:H, :W]
    for k, n in kinds.items():
        for s in range(2):                                                                                        # two different sides
            a = tall({0: (146, 147, 145), 1: (172, 174, 172), 2: (206, 207, 204), 3: (128, 128, 125)}.get(k, (150, 151, 148)), .08, .04, 2.6)
            for y in (106, 212): a[y] *= .8; a[y + 1] *= 1.05
            if k == 1:
                f = field(14) + .35 * np.exp(-((up - 170) / 90.) ** 2); m = f > np.quantile(f, .91); a[m] = a[m] * .3 + np.array((86, 85, 80)) * .7; f = field(5); m = f > np.quantile(f, .93); a[m] = np.array((120, 119, 114)) * (.9 + .2 * K.rng.random((m.sum(), 1)))
            if k > 3:                                                                                             # painted once, to over your head, and wearing off
                worn = field(16) + .22 * field(4); m = (up < 172 + 3 * field(3)) & (worn > np.quantile(worn, .14)); a[m] = np.array({4: (150, 50, 42), 5: (48, 88, 138), 6: (62, 112, 78)}[k]) * (.82 + .34 * field(7))[m][:, None]; a[(up >= 171) & (up < 174)] *= .85
            if k == 3:
                j = (yy % 32 >= 29) | ((xx + (yy // 32 % 2) * 32) % 64 >= 61); a[j] = a[j] * .5 + np.array((170, 168, 162)) * .5; a[np.roll(j, 1, 0) & ~j] *= .82
            f = field(6); a = a * (1 - (np.clip(1 - (up + 30 * (f - .5)) / 46., 0, 1) ** 1.4 * .55))[..., None]
            for _ in range(7):
                x, ln, wd = r.uniform(0, W), int(r.integers(60, 260)), r.uniform(1, 4)
                for y in range(ln): x += r.normal(0, .1); q = np.clip(1.2 - np.abs(np.arange(W) - x) / wd, 0, 1) * (1 - y / ln) * .35; a[y] = a[y] * (1 - q[:, None]) + np.array((92, 84, 70)) * q[:, None]
            for x in (0, 1, W - 2, W - 1): a[:, x] *= (.78, .92, .92, .78)[(0, 1, W - 2, W - 1).index(x)]
            for _ in range(5):
                y, x, q = int(r.integers(0, H)), int(r.choice([0, W - 1])), int(r.integers(3, 9)); a[(abs(yy - y) + abs(xx - x) * 1.3) < q] *= .66
            if k == 1:                                                                                            # yellow strips up the corners, to a bit over a metre
                worn = field(18); m = ((xx < 9) | (xx >= W - 9)) & (up < 84) & (worn > .36); a[m] = np.array((176, 146, 52)) * (.8 + .35 * field(9))[m][:, None]; m = ((xx == 9) | (xx == W - 10)) & (up < 84); a[m] *= .7
            save(f"pillar_{n}_{s}", a)
        st_top = f"pillar_{n}_0"
        for y in range(5):
            for c in range(4):                                                                                    # which quarter: x + 2z
                X, Z = c % 2, c // 2; v = [64 / 320 * 16 * (4 - y), 64 / 320 * 16 * (5 - y)]
                def uv(i): return [i * 8, round(v[0], 3), i * 8 + 8, round(v[1], 3)]
                f = {}
                f["north" if Z == 0 else "south"] = {"uv": uv((1 - X) if Z == 0 else X), "texture": "#a", "cullface": "north" if Z == 0 else "south"}
                f["west" if X == 0 else "east"] = {"uv": uv(Z if X == 0 else 1 - Z), "texture": "#b", "cullface": "west" if X == 0 else "east"}
                m = f"pillar_{n}_{y}{c}"; w(R + f"models/block/halls/{m}.json", {"parent": "minecraft:block/block", "textures": {"a": T(f"pillar_{n}_0"), "b": T(f"pillar_{n}_1"), "particle": T(st_top)}, "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": f}]})
    state("pillar", {f"kind={k},part={c},row={y}": {"model": T(f"pillar_{n}_{y}{c}")} for k, n in kinds.items() for y in range(5) for c in range(4)}); item("pillar", "pillar_flaked_00", "Garage Pillar")
    # round ones, one block across; the light one and the dark one
    seed(134)
    for k, col in enumerate(((186, 187, 184), (104, 104, 102))):
        a = base(col, .08, .04, 2.4)[:, :64]; a = np.concatenate([a, a[:64]])
        for y in (50, 178): a[y] *= .78
        save(f"round_{k}", a)
        for foot in range(2):
            e = []; h = 7 * math.tan(math.pi / 16)
            for i, ang in enumerate((0, 22.5, 45, -22.5)):
                for g in (0, 1):
                    lo, hi = ([8 - 7, 0, 8 - h], [8 + 7, 16, 8 + h]) if g == 0 else ([8 - h, 0, 1], [8 + h, 16, 15]); s = (i * 2 + g) * 2
                    fs = ("west", "east") if g == 0 else ("north", "south"); el = {"from": [round(q, 3) for q in lo], "to": [round(q, 3) for q in hi], "faces": {q: {"uv": [s % 14, 0, s % 14 + 2, 3.2], "texture": "#t"} for q in fs}}
                    if ang: el["rotation"] = {"origin": [8, 8, 8], "axis": "y", "angle": ang}
                    e.append(el)
            if foot: e.append(box([.6, 0, .6], [15.4, .6, 15.4], "t"))
            model(f"round_{k}_{foot}", e, {"t": f"round_{k}"})
    state("round_pillar", {f"dark={str(bool(k)).lower()},foot={str(bool(f)).lower()}": {"model": T(f"round_{k}_{f}")} for k in range(2) for f in range(2)}); item("round_pillar", "round_0_1", "Round Concrete Pillar")


def stencil(txt, worn, size, col=(34, 34, 33)):
    f = ImageFont.truetype(BOLD, size); im = Image.new("L", (64, 64), 0); d = ImageDraw.Draw(im); b = d.textbbox((0, 0), txt, font=f); d.text((32 - (b[0] + b[2]) / 2, 32 - (b[1] + b[3]) / 2), txt, font=f, fill=255)
    m = np.asarray(im, float) / 255; m[:, 31:33] *= .25                                                            # the stencil's bridge
    n = clouds(64, 10) + .4 * noise(64, 32); m = m * np.clip((n - np.quantile(n, .45 if worn else .08)) * 9, 0, 1); a = np.zeros((64, 64, 4)); a[..., :3] = col; a[..., 3] = m * 225; return a


def labels():
    seed(135); e = lambda: [{"from": [0, 0, 15.9], "to": [16, 16, 15.9], "faces": {"north": {"uv": [0, 0, 16, 16], "texture": "#t"}}}]
    lt = {}
    for i, c in enumerate("ABCDEFGH"):
        for q in range(2): save(f"letter_{c.lower()}_{q}", stencil(c, q, 46)); model(f"letter_{c.lower()}_{q}", e(), {"t": f"letter_{c.lower()}_{q}"}, False); lt[f"letter={i},worn={'true' if q else 'false'}"] = f"letter_{c.lower()}_{q}"
    turned("letter", lt); item("letter", "letter_f_0", "Stencilled Letter"); nm = {}
    for i in range(100): save(f"number_{i}", stencil(str(i), i % 7 == 3, 34)); model(f"number_{i}", e(), {"t": f"number_{i}"}, False); nm[f"number={i}"] = f"number_{i}"
    turned("number", nm); item("number", "number_9", "Stencilled Number")


# ------------------------------------------------------------------ swatches, and everything made of boxes and round pipes
def swatches():
    seed(136); f = K.flat
    for n, c, worn in (("red", (150, 52, 40), .2), ("cream_pipe", (188, 188, 182), .12), ("grey_pipe", (122, 124, 124), .25), ("galv", (138, 143, 145), .12), ("steel", (92, 95, 97), .3), ("black", (34, 34, 35), .1), ("brass", (164, 128, 62), .1)): save(n, K.metal(c, 64, worn, .1, False))
    a = np.zeros((64, 64, 3)); a[:] = (246, 249, 252); a[:, :6] = a[:, -6:] = (206, 216, 224); save("tube_on", a); save("tube_off", f((120, 122, 124), 64, .06, 3)); save("fitting", f((196, 198, 198), 64, .05, 3))
    save("sacking", over(f((168, 164, 154), 64, .16, 7), ((np.arange(64)[:, None] % 4 == 0) | (np.arange(64)[None] % 4 == 0)) * .16, (90, 86, 78))); save("wrap", f((202, 204, 202), 64, .14, 4)); save("rubble", f((134, 131, 124), 64, .4, 14)); save("rust", K.metal((98, 66, 46), 64, .6, .2, False))
    save("kerb", f((156, 156, 152), 64, .1, 5)); save("table", f((190, 186, 172), 64, .05, 3)); save("plastic", f((40, 41, 43), 64, .06, 3)); save("timber", K.boards((150, 122, 84), 64, 4, .3, .2))
    lou = f((178, 180, 178), 64, .05, 3); lou[::8] *= .45; lou[1::8] *= .7; save("louvre", lou)
    h = f((166, 40, 34), 64, .06, 4); yy, xx = np.mgrid[0:64, 0:64]; d = np.hypot(yy - 31.5, xx - 31.5); h[(d > 11) & (d < 27)] = f((186, 74, 60), 64, .1, 6)[(d > 11) & (d < 27)]; h[(d > 11) & (d < 27) & (d % 4 < 1)] *= .6; h[d < 5] = (60, 60, 60); save("reel", h)
    save("cable", f((24, 24, 26), 64, .1, 3))


def things():
    # a tube standing on a wall or a pillar (1.25 m: out of the top of its block), and one flat under the ceiling
    yy, xx = np.mgrid[0:64, 0:64] + .5; g = np.exp(-(np.abs(xx - 32) / 9.) ** 1.3) * np.clip((1 - np.abs(yy - 32) / 32) * 1.9, 0, 1) ** 1.2 * np.clip((1 - np.abs(xx - 32) / 32) * 2, 0, 1); a = np.zeros((64, 64, 4)); a[..., :3] = (238, 244, 252); a[..., 3] = np.clip(g * 1.25, 0, 1) * 235; save("bloom", a)
    glow = {"from": [-15, -15, 14.1], "to": [31, 32, 14.1], "light_emission": 15, "shade_direction_override": "up", "faces": {"north": {"uv": [0, 0, 16, 16], "texture": "#bloom"}}}
    on = lambda e, lit: [{**q, "light_emission": 15, "shade_direction_override": "up"} if lit and any(f["texture"] == "#tube_on" for f in q["faces"].values()) else q for q in e]
    for lit in (0, 1):
        t = "tube_on" if lit else "tube_off"; model(f"upright_{lit}", ([glow] if lit else []) + on([box([6.2, -1, 14.2], [9.8, 19, 16], "fitting"), box([7, 0, 12.6], [9, 18, 14.2], t), box([6.6, -.6, 12.4], [9.4, .4, 14.4], "plastic"), box([6.6, 17.6, 12.4], [9.4, 18.6, 14.4], "plastic")], lit), ao=not lit)
        model(f"batten_{lit}", on([box([0, 14.6, 6], [16, 16, 10], "fitting"), box([.6, 13, 6.4], [15.4, 14.6, 7.6], t), box([.6, 13, 8.4], [15.4, 14.6, 9.6], t)], lit), ao=not lit)
    turned("upright_tube", {"lit=false": "upright_0", "lit=true": "upright_1"}); item("upright_tube", "upright_1", "Upright Tube"); axis("batten", {"lit=false": "batten_0", "lit=true": "batten_1"}); item("batten", "batten_1", "Ceiling Batten")
    model("bulkhead_0", [box([4, 13.5, 4], [12, 16, 12], "galv"), box([5, 12.4, 5], [11, 13.5, 11], "tube_off")]); model("bulkhead_1", on([box([4, 13.5, 4], [12, 16, 12], "galv"), box([5, 12.4, 5], [11, 13.5, 11], "tube_on")], 1), ao=False)
    state("bulkhead", {"lit=false": {"model": T("bulkhead_0")}, "lit=true": {"model": T("bulkhead_1")}}); item("bulkhead", "bulkhead_1", "Bulkhead Light")
    # pipes under the ceiling: thin ones with a hanger, and a sprinkler head on some
    for n, t, r, name in (("red_pipe", "red", 1.3, "Red Sprinkler Pipe"), ("cream_pipe", "cream_pipe", 1.1, "Thin White Pipe"), ("fat_pipe", "grey_pipe", 3.2, "Fat Grey Pipe")):
        y = 11 if r < 3 else 9
        for head in (0, 1):
            e = tube("x", y, 8, r, t, sides=16 if r > 3 else 8)
            if head and r < 3: e += tube("y", 8, 8, .7, t, y - 3.2, y) + [box([6.8, y - 3.8, 6.8], [9.2, y - 3.3, 9.2], "brass"), box([7.6, y, 7.6], [8.4, 16, 8.4], "steel")]
            if head and r > 3: e += tube("x", y, 8, r + .7, "steel", 6, 9.5, 16, True) + [box([7.4, y + r, 7.4], [8.2, 16, 8.2], "steel")]
            model(f"{n}_{head}", e)
        axis(n, {"head=false": f"{n}_0", "head=true": f"{n}_1"}); item(n, f"{n}_1", name)
    e = [z for q, (y, rr) in enumerate(((10, 1.2), (12.6, .9), (10.4, 1.5), (12.8, .8), (10, 1.1))) for z in tube("x", y, 1.8 + q * 3.1, rr, "red")]
    model("pipes_0", e); model("pipes_1", e + [box([7, 7.6, 0], [9, 8.4, 16], "galv"), box([7.6, 8, .4], [8.4, 16, 1.2], "steel"), box([7.6, 8, 14.8], [8.4, 16, 15.6], "steel")]); axis("pipe_bundle", {"head=false": "pipes_0", "head=true": "pipes_1"}); item("pipe_bundle", "pipes_1", "Bundle of Red Pipes")
    e = [box([0, 9, 2], [16, 12, 2.7], "galv"), box([0, 9, 13.3], [16, 12, 14], "galv")] + [box([x, 9, 2.7], [x + 1.2, 9.6, 13.3], "galv") for x in (1, 5, 9, 13)] + [box([0, 9.6, 3.4 + i * 1.9], [16, 10.6 + (i % 3) * .35, 4.7 + i * 1.9], "cable") for i in range(5)]
    model("tray_0", e); model("tray_1", e + [box([7.6, 9, 1.4], [8.4, 16, 2], "steel"), box([7.6, 9, 14], [8.4, 16, 14.6], "steel")]); axis("tray", {"head=false": "tray_0", "head=true": "tray_1"}); item("tray", "tray_1", "Cable Tray, Full")
    model("drop", tube("y", 13, 8, 1.3, "red") + [box([11, 6, 5.4], [16, 7.4, 10.6], "steel")]); turned("pipe_drop", {"": "drop"}); item("pipe_drop", "drop", "Red Pipe, Down a Wall")
    # what's on the walls and floors
    model("reel", [box([1.5, 2, 11], [14.5, 15, 16], "red"), {"from": [1.5, 2, 10.9], "to": [14.5, 15, 10.9], "faces": {"north": {"uv": [0, 0, 16, 16], "texture": "#reel"}}}, box([6.5, 7, 9], [9.5, 10, 11], "steel"), box([12, 0, 11.5], [13.4, 4, 12.9], "cable")]); turned("hose_reel", {"": "reel"}); item("hose_reel", "reel", "Fire Hose Reel")
    model("kerb", [box([0, 0, 3], [16, 5, 13], "kerb")]); axis("kerb", {"": "kerb"}); item("kerb", "kerb", "Concrete Kerb")
    sack = lambda x, y, z, a, b, t="sacking": [box([x, y + .5, z], [x + a, y + 3, z + b], t), box([x + .8, y, z + .6], [x + a - .8, y + 3.6, z + b - .6], t)]
    model("sack", sack(1, 0, 3, 14, 9) + [box([14.6, 1, 6], [16, 2.2, 9], "sacking")]); model("sacks", sum((sack(.5 + (i % 2) * .8, i * 3.4, .5 + (i % 3) * .4, 14, 7.4, "wrap" if i % 2 else "sacking") + sack(.8, i * 3.4, 8.2, 14, 7.4, "wrap") for i in range(4)), [])); turned("sack", {"": "sack"}); turned("sack_stack", {"": "sacks"}); item("sack", "sack", "Filled Sack"); item("sack_stack", "sacks", "Stack of Sacks")
    r = seed(137); e = [box([float(x), 0, float(z)], [float(x + a), float(h), float(z + b)], "rubble") for x, z, a, b, h in zip(r.uniform(0, 12, 14), r.uniform(0, 12, 14), r.uniform(1, 4, 14), r.uniform(1, 4, 14), r.uniform(.4, 3, 14))]; model("rubble", e); turned("rubble", {"": "rubble"}); item("rubble", "rubble", "Broken Concrete")
    e = []
    for i in range(12): z = float(r.uniform(2, 14)); b = tube("x", float(r.uniform(.5, 2.4)), z, .35, "rust", float(r.uniform(-4, 5)), float(r.uniform(10, 20))); [x.update(rotation={"origin": [8, 1, 8], "axis": "y", "angle": float(r.choice([-22.5, 0, 22.5, 45]))}) for x in b[:2]]; e += b[:2]
    model("rebar", e); turned("rebar", {"": "rebar"}); item("rebar", "rebar", "Bent Rebar")
    leg = lambda x, z, h, t: box([x, 0, z], [x + .9, h, z + .9], t)
    model("ftable", [box([0, 11.4, 1], [16, 12.4, 15], "table"), leg(1.4, 2, 11.4, "steel"), leg(1.4, 13, 11.4, "steel"), box([1.4, 3, 2.9], [2.3, 3.8, 13], "steel")]); turned("folding_table", {"": "ftable"}); item("folding_table", "ftable", "Folding Table")
    model("fchair", [box([3, 7, 3.4], [13, 7.9, 12.6], "plastic"), box([3, 11, 12.6], [13, 16, 13.4], "plastic"), leg(3, 3.4, 7, "steel"), leg(12.1, 3.4, 7, "steel"), box([3, 0, 12.6], [3.9, 16, 13.5], "steel"), box([12.1, 0, 12.6], [13, 16, 13.5], "steel")]); turned("folding_chair", {"": "fchair"}); item("folding_chair", "fchair", "Folding Chair")
    model("louvre", [box([0, 1, 2], [16, 15, 14], "louvre"), box([1, 0, 3], [3, 1, 13], "steel"), box([13, 0, 3], [15, 1, 13], "steel"), box([0, 15, 2], [16, 15.6, 14], "steel")]); turned("louvred_unit", {"": "louvre"}); item("louvred_unit", "louvre", "Louvred Unit")


def steps():
    """Stairs and half steps of the same concrete."""
    seed(138); a = base((140, 141, 140), .09, .05, 2.6)[:64, :64]; a = specks(np.tile(a, (4, 4, 1)), 60, ((90, 90, 88),), 2, .6)[:64, :64]; save("step", a); r = a.copy() * .86; r[:5] *= 1.16; r[56:] *= .8; save("riser", r)
    tex = {"bottom": T("step"), "top": T("step"), "side": T("riser"), "particle": T("step")}
    for n, par in (("stairs", "stairs"), ("stairs_inner", "inner_stairs"), ("stairs_outer", "outer_stairs"), ("slab", "slab"), ("slab_top", "slab_top")): w(R + f"models/block/halls/{n}.json", {"parent": f"minecraft:block/{par}", "textures": tex})
    w(R + "models/block/halls/slab_double.json", {"parent": "minecraft:block/cube_all", "textures": {"all": T("step")}})
    d = json.load(open(R + "blockstates/l1_concrete_stairs.json")); q = json.dumps(d).replace("backrooms:block/l1_concrete_stairs", T("stairs")); w(R + "blockstates/hall_stairs.json", json.loads(q)); item("stairs", "stairs", "Hall Stairs")
    state("slab", {"type=bottom": {"model": T("slab")}, "type=top": {"model": T("slab_top")}, "type=double": {"model": T("slab_double")}}); item("slab", "slab", "Hall Slab")


def ways():
    """A ramp shallow enough to drive up (a quarter of a block a block), drawn climbing north; and a rail along an edge."""
    L = 8 / math.cos(math.atan(.25))
    for q in range(4):
        c = q * 4 + 2; e = [{"from": [0, round(c - 4.2, 3), round(8 - L, 3)], "to": [16, c, round(8 + L, 3)], "rotation": {"origin": [8, c, 8], "axis": "x", "angle": 14.036},
                             "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#step"}, "east": {"uv": [0, 0, 16, 4], "texture": "#riser"}, "west": {"uv": [0, 0, 16, 4], "texture": "#riser"}, "down": {"uv": [0, 0, 16, 16], "texture": "#step"}}}]
        if q: e.append(box([0, 0, 0], [16, q * 4, 16], "step"))
        model(f"ramp_{q}", e)
    turned("ramp", {f"step={q}": f"ramp_{q}" for q in range(4)}); item("ramp", "ramp_1", "Concrete Ramp")
    model("rail", tube("x", 15, 1.2, .8, "galv") + tube("x", 8.5, 1.2, .6, "galv") + tube("y", 1.2, 1.2, .8, "galv") + tube("y", 14.8, 1.2, .8, "galv") + [box([0, 0, .8], [16, 2.4, 1.6], "galv")]); turned("rail", {"": "rail"}); item("rail", "rail", "Steel Rail")


# ------------------------------------------------------------------ the other sectors: the vaults, and the warehouse's high roof
def under(r):
    """How high above the floor the underside of a vault is, so far from the middle of the nearest column."""
    xs, ys = (.42, .6, .85, 1.15, 1.6, 2.1, 2.8, 3.6, 4.4, 5.2), (1.9, 2.5, 3.1, 3.6, 4.05, 4.35, 4.6, 4.78, 4.9, 5.0); return float(np.interp(r, xs, ys)) if r > .42 else 0.


def sectors():
    r = seed(140)
    a = base((40, 36, 31), .15, .08, 3); save("roof_dark", a); a = base((58, 47, 32), .12, .06, 3)
    for y in range(0, M, 16): a[y:y + 6] *= .4
    save("slats", a)
    a = base((166, 149, 117), .12, .06, 3); yy, xx = np.mgrid[0:M, 0:M]; save("vault", smudged(a, (134, 118, 89), (188, 171, 138)))
    a = base((158, 141, 110), .12, .06, 3); save("shaft", smudged(a, (118, 103, 78), (182, 165, 132))); save("collar", base((104, 91, 69), .12, .06, 3)); save("tan", chipped((158, 146, 124)))
    st = {}
    for a in range(8):
        for b in range(8):
            for row in range(3):                                                                                     # rows 2 to 4 of the storey
                lo, n = row + 2, 4; e = []; h = np.zeros((n, n))
                for i in range(n):
                    for j in range(n):
                        dx = min(abs(a + (i + .5) / n - .5), 8 - abs(a + (i + .5) / n - .5)); dz = min(abs(b + (j + .5) / n - .5), 8 - abs(b + (j + .5) / n - .5)); h[i, j] = under(math.hypot(dx, dz))
                for i in range(n):
                    j = 0
                    while j < n:
                        k = j
                        while k + 1 < n and abs(h[i, k + 1] - h[i, j]) < .004: k += 1
                        y0 = max(h[i, j] - lo, 0)
                        if y0 < .99:
                            x0, x1, z0, z1 = i * 4, i * 4 + 4, j * 4, k * 4 + 4; Y = round(y0 * 16, 2); f = {}
                            uv = lambda p, q, w, l: [round(p % 16, 2), round(q % 16, 2), round(p % 16 + w, 2), round(q % 16 + l, 2)]
                            if y0 > 0: f["down"] = {"uv": uv(a * 16 % 64 / 4 + x0 / 4, b * 16 % 64 / 4 + z0 / 4, 1, (z1 - z0) / 4), "texture": "#vault"}
                            top = lambda other: min(1., max(0., other - lo))
                            for d, (ii, jj) in {"west": (i - 1, j), "east": (i + 1, j), "north": (i, j - 1), "south": (i, k + 1)}.items():
                                o = h[ii, jj] if 0 <= ii < n and 0 <= jj < n else 9                                    # (its neighbour's, if it's lower than that)
                                if o > h[i, j] + .001: f[d] = {"uv": uv((b * 4 + z0 / 4) % 16 if d in ("west", "east") else (a * 4 + x0 / 4) % 16, (4 - row) * 4 % 16, 1, round((16 - Y) / 4, 2)), "texture": "#vault"}
                            if f: e.append({"from": [x0, Y, z0], "to": [x1, 16, z1], "faces": f})
                        j = k + 1
                m = f"vault_{a}{b}_{row}"
                if e: model(m, e)
                st[f"a={a},b={b},row={row}"] = {"model": T(m) if e else "minecraft:block/air"}
    state("vault", st); item("vault", "vault_10_1", "Vault")
    for k in range(3):                                                                                                 # a round column: 0 the foot, 1 with the collar, 2 plain
        e = []
        for (rad, y0, y1, t) in [(7.2, 0, 16, "shaft")] + ([(7.9, 11.5, 15.5, "collar")] if k == 1 else []):
            h = rad * math.tan(math.pi / 16)
            for i, ang in enumerate((0, 22.5, 45, -22.5)):
                for g in (0, 1):
                    lo, hi = ([8 - rad, y0, 8 - h], [8 + rad, y1, 8 + h]) if g == 0 else ([8 - h, y0, 8 - rad], [8 + h, y1, 8 + rad]); u = (i * 2 + g) * 2 % 14; q = {"west": 0, "east": 0} if g == 0 else {"north": 0, "south": 0}
                    f = {d: {"uv": [u, y0 / 4, u + 2, y1 / 4], "texture": "#" + t} for d in q}
                    if t == "collar" and ang == 0: f["up"] = {"uv": [0, 0, 4, 1], "texture": "#collar"}; f["down"] = f["up"]
                    el = {"from": [round(z, 3) for z in lo], "to": [round(z, 3) for z in hi], "faces": f, "shade_direction_override": "up"}
                    if ang: el["rotation"] = {"origin": [8, 8, 8], "axis": "y", "angle": ang}
                    e.append(el)
        model(f"shaft_{k}", e)
    state("shaft", {f"part={k}": {"model": T(f"shaft_{k}")} for k in range(3)}); item("shaft", "shaft_1", "Vault Column")
    model("tan_column", [box([3, 0, 3], [13, 16, 13], "tan")]); state("tan_column", {"": {"model": T("tan_column")}}); item("tan_column", "tan_column", "Chipped Tan Column")
    on = lambda e: [{**q, "light_emission": 15, "shade_direction_override": "up"} if any(f["texture"] == "#tube_on" for f in q["faces"].values()) else q for q in e]
    rods = lambda y: [box([.5, y, 7.7], [1, 16, 8.2], "steel"), box([15, y, 7.7], [15.5, 16, 8.2], "steel")]
    for lit in (0, 1): model(f"panel_{lit}", on(rods(5) + [box([-2, 3, 3], [18, 5, 13], "fitting"), box([-1.4, 2.6, 3.6], [17.4, 3, 12.4], "tube_on" if lit else "tube_off")]), ao=False)
    axis("panel", {"lit=false": "panel_0", "lit=true": "panel_1"}); item("panel", "panel_1", "Hanging Panel Light"); model("rods", rods(0)); axis("rods", {"": "rods"}); item("rods", "rods", "Hanging Rods")
    model("round_duct", tube("x", 8, 8, 14, "grey_pipe", sides=16) + tube("x", 8, 8, 14.6, "steel", 7.4, 8.6, 16)); axis("round_duct", {"": "round_duct"}); item("round_duct", "round_duct", "Great Round Duct")
    model("truss", [box([0, 13, 6], [16, 16, 10], "roof_dark"), box([0, 1, 6], [16, 3, 10], "roof_dark"), {**box([-1, 7.2, 7.4], [17, 8.6, 8.6], "roof_dark"), "rotation": {"origin": [8, 8, 8], "axis": "z", "angle": 45}}]); axis("truss", {"": "truss"}); item("truss", "truss", "Roof Truss")


# ------------------------------------------------------------------ the Corridors: push doors, paintings, the barber's chairs, and thread
ART = 6
def art(k):
    """Six paintings of nothing in particular."""
    r = K.rng; h, wd = 96, 128; yy, xx = np.mgrid[0:h, 0:wd] / float(h); f = lambda c, o: fbm(c, o)[:h, :wd]; mix = lambda a, m, c: a * (1 - np.clip(m, 0, 1)[..., None]) + np.array(c, float) * np.clip(m, 0, 1)[..., None]
    if k == 0:                                                                                     # a corridor, painted from the end of it
        a = np.zeros((h, wd, 3)) + (150, 160, 168); d = np.maximum(np.abs(xx - .667) / .667, np.abs(yy - .5) / .5); a *= (.35 + .8 * d)[..., None]; a = mix(a, (yy > .5) * (np.abs(xx - .667) < (yy - .5) * 1.33) * .55, (86, 88, 84)); a = mix(a, (np.hypot(xx - .667, yy - .5) < .05) * 1., (236, 214, 150))
    elif k == 1:                                                                                   # a field under a low sun
        a = np.zeros((h, wd, 3)) + (206, 168, 112); a = mix(a, (yy < .5) * (1 - yy * 1.5), (122, 138, 148)); a = mix(a, (yy > .56 + .05 * f(4, 3)) * 1., (108, 104, 52)); a = mix(a, (np.hypot(xx - .95, yy - .5) < .09) * .9, (244, 214, 150))
    elif k == 2:                                                                                   # a table, with one glass
        a = np.zeros((h, wd, 3)) + (78, 62, 58); a = mix(a, (yy > .62) * 1., (142, 104, 66)); a = mix(a, (np.abs(xx - .7) < .06 + .02 * (yy < .5)) * (yy > .36) * (yy < .74) * .7, (196, 212, 214)); a = mix(a, (np.abs(xx - .7) < .05) * (yy > .55) * (yy < .72) * .8, (122, 40, 36))
    elif k == 3:                                                                                   # stripes that don't quite meet
        a = np.zeros((h, wd, 3)) + (214, 206, 186); [a.__setitem__((slice(None), slice(int(x), int(x) + int(r.integers(5, 15)))), np.array(c, float)) for x, c in zip(range(6, 120, 19), ((168, 60, 44), (44, 74, 96), (196, 154, 62), (62, 86, 66), (30, 30, 34), (168, 60, 44)))]
    elif k == 4:                                                                                   # the sea at night
        a = np.zeros((h, wd, 3)) + (26, 38, 56); a = mix(a, (yy > .55) * (f(9, 4) > .52) * .5, (92, 118, 136)); a = mix(a, (np.abs(xx - .5) < .02 + .1 * (yy - .55)) * (yy > .55) * .6, (206, 210, 196)); a = mix(a, (np.hypot(xx - .5, yy - .24) < .07) * 1., (226, 226, 206))
    else:                                                                                          # a house with no door
        a = np.zeros((h, wd, 3)) + (146, 168, 176); a = mix(a, (yy > .72) * 1., (94, 112, 70)); a = mix(a, (np.abs(xx - .667) < .3) * (yy > .42) * (yy < .76) * 1., (212, 200, 176)); a = mix(a, (np.abs(xx - .667) < (yy - .16) * 1.3) * (yy < .42) * (yy > .16) * 1., (120, 56, 46)); a = mix(a, (np.abs(np.abs(xx - .667) - .15) < .05) * (yy > .52) * (yy < .64) * 1., (52, 62, 72))
    a = a * (1 + .22 * (f(26, 2) - .5) + .16 * (f(7, 3) - .5))[..., None]; o = np.zeros((M, M, 3)) + (120, 100, 78); o[:h * 2, :wd * 2] = np.asarray(Image.fromarray(a.clip(0, 255).astype('uint8')).resize((wd * 2, h * 2), Image.BICUBIC), float) * (1 + .1 * (fbm(60, 2)[:h * 2, :wd * 2] - .5))[..., None]; return o


def passages():
    seed(150)
    for k in range(ART): save(f"art_{k}", art(k))
    save("frame", base((70, 50, 34), .16, .08, 3)[:64, :64]); save("door_grey", smudged(base((79, 85, 87), .06, .04, 3), (62, 67, 69), (98, 104, 106))[:64, :64]); save("chrome", base((172, 178, 182), .10, .05, 3)[:32, :32]); save("vinyl", smudged(base((210, 207, 174), .05, .04, 3), (180, 174, 140), (226, 223, 196))[:64, :64]); save("yarn", np.repeat(np.repeat(np.array([[(176, 44, 40), (198, 62, 54)], [(154, 34, 34), (184, 50, 46)]], float), 8, 0), 8, 1)); save("timber", base((158, 128, 88), .16, .08, 3)[:64, :64])
    # a leaf of a pair of steel doors: hung on the left as you come at it, two high; open, it has swung in
    st = {}
    for left in (0, 1):
        for top in (0, 1):
            hx = 0 if left else 13.4
            leaf = [box([0, 0, 7], [16, 16 if not top else 15.4, 9], "door_grey")] + ([box([1.5, 14.4, 5.6], [14.5, 15.8, 6.6], "chrome"), box([1.5, 14.4, 6.6], [2.6, 15.8, 7], "chrome"), box([13.4, 14.4, 6.6], [14.5, 15.8, 7], "chrome"), box([1.5, 14.4, 9.4], [14.5, 15.8, 10.4], "chrome"), box([0, 0, 6.8], [16, 4, 7], "chrome")] if not top else [box([5, 3, 6.9], [11, 11, 9.1], "tube_off"), box([0, 15.4, 5.6], [16, 16, 10.4], "fitting")])
            model(f"push_{left}{top}_0", leaf)
            turn = lambda b: (lambda f, t: box([f[2] - 7 if left else 16 - (t[2] - 7), f[1], f[0] + 7 if left else 7 + (16 - t[0])], [t[2] - 7 if left else 16 - (f[2] - 7), t[1], t[0] + 7 if left else 7 + (16 - f[0])], b["faces"]["up"]["texture"][1:]))(b["from"], b["to"])
            model(f"push_{left}{top}_1", [turn(b) for b in leaf])
            for o in (0, 1):
                for d, y in FACE.items(): st[f"facing={d},left={'true' if left else 'false'},open={'true' if o else 'false'},upper={'true' if top else 'false'}"] = {"model": T(f"push_{left}{top}_{o}"), **({"y": y} if y else {})}
    state("push_door", st); item("push_door", "push_10_0", "Push Door")
    st = {}
    for k in range(ART):
        pic = {"texture": "#a", "uv": [0, 0, 16, 12]}; tex = {"a": f"art_{k}"}
        wall_ = [box([.4, 1, 14.6], [15.6, 14.4, 16], "frame"), {"from": [1.4, 2, 14.5], "to": [14.6, 13.4, 14.5], "faces": {"north": pic}}]
        lean = [{**box([-7, 0, 12.6], [23, 24, 13.8], "frame"), "rotation": {"origin": [8, 0, 13], "axis": "x", "angle": 10}}, {"from": [-5.4, 1.6, 12.5], "to": [21.4, 22.4, 12.5], "rotation": {"origin": [8, 0, 13], "axis": "x", "angle": 10}, "faces": {"north": pic}}]
        flat = [box([.4, 0, 1.4], [15.6, 1.2, 14.6], "frame"), {"from": [1.4, 1.25, 2.4], "to": [14.6, 1.25, 13.6], "faces": {"up": pic}}]
        for pose, e in enumerate((wall_, lean, flat)):
            model(f"painting_{k}_{pose}", e, {**tex, "frame": "frame"})
            for d, y in FACE.items(): st[f"art={k},facing={d},pose={pose}"] = {"model": T(f"painting_{k}_{pose}"), **({"y": y} if y else {})}
    state("painting", st); item("painting", "painting_0_0", "Unsigned Painting")
    model("barber", tube("y", 8, 8, 5.4, "chrome", 0, 1.2, 16, True) + tube("y", 8, 8, 1.6, "chrome", 1.2, 6) + [box([2.4, 6, 3], [13.6, 9, 13], "vinyl"), box([2.4, 9, 11], [13.6, 20, 14], "vinyl"), box([4.6, 20.6, 11.4], [11.4, 25, 13.4], "vinyl"), box([7.4, 19, 12], [8.6, 21, 13], "chrome"), box([.6, 11, 3.4], [2.6, 12.4, 12.6], "vinyl"), box([13.4, 11, 3.4], [15.4, 12.4, 12.6], "vinyl"), box([1.2, 7, 11], [2.2, 11, 12.2], "chrome"), box([13.8, 7, 11], [14.8, 11, 12.2], "chrome"), box([3.4, 2.4, -3.4], [12.6, 3.4, -.6], "chrome"), box([4, 3, -1], [5, 7, 3.4], "chrome"), box([11, 3, -1], [12, 7, 3.4], "chrome")]); turned("barber_chair", {"": "barber"}); item("barber_chair", "barber", "Barber's Chair")
    down = lambda e, n: [{**b, "from": [b["from"][0], max(b["from"][1] - n, 0), b["from"][2]], "to": [b["to"][0], b["to"][1] - n, b["to"][2]]} for b in e if b["to"][1] > n]
    leg = lambda x, z, h, t: box([x, 0, z], [x + .9, h, z + .9], t)
    model("sunk_chair", down([box([3, 9, 3.4], [13, 9.9, 12.6], "timber"), box([3, 13, 12.6], [13, 19, 13.4], "timber"), leg(3, 3.4, 9, "timber"), leg(12.1, 3.4, 9, "timber"), box([3, 0, 12.6], [3.9, 19, 13.5], "timber"), box([12.1, 0, 12.6], [13, 19, 13.5], "timber")], 6)); turned("sunk_chair", {"": "sunk_chair"}); item("sunk_chair", "sunk_chair", "Chair, Halfway Down")
    st = lambda x, a, t, w_=1.6: {**box([x, 0, 13], [x + w_, 30, 13 + w_], t), "rotation": {"origin": [8, 0, 14], "axis": "z", "angle": a}}
    model("timbers", [st(4, 5, "timber"), st(7, -4, "timber"), st(9.6, 8, "timber", 1.1), box([11.4, 0, 11.4], [16, 3, 15], "sacking")]); turned("timbers", {"": "timbers"}); item("timbers", "timbers", "Timbers and a Broom")
    q = "minecraft:block/block"; parts = [{"apply": {"model": T("thread_dot")}}]
    model("thread_dot", [box([7.4, 0, 7.4], [8.6, .5, 8.6], "yarn")]); model("thread_arm", [box([7.6, 0, 0], [8.4, .4, 7.4], "yarn")])
    for d, y in {"north": 0, "east": 90, "south": 180, "west": 270}.items(): parts.append({"when": {d: "true"}, "apply": {"model": T("thread_arm"), **({"y": y} if y else {})}})
    w(R + "blockstates/hall_thread.json", {"multipart": parts}); item("thread", "thread_dot", "Thread")
    a = np.zeros((32, 32, 4)); yy, xx = np.mgrid[0:32, 0:32]; m = np.hypot(xx - 15.5, yy - 15.5) < 12; sh = 1.1 - .035 * np.hypot(xx - 11, yy - 10); st_ = np.where(((xx + yy) // 2) % 3 == 0, .76, 1.) * np.where(xx > yy, 1, np.where(((xx - yy) // 2) % 3 == 0, .8, 1.)); a[..., :3] = np.array((190, 52, 46)) * (sh * st_)[..., None]; a[..., 3] = m * 255; a[24:27, 24:31] = (170, 44, 40, 255)
    P_ = R + "textures/item/yarn_ball.png"; Image.fromarray(a.clip(0, 255).astype("uint8")).save(P_); w(R + "models/item/yarn_ball.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "backrooms:item/yarn_ball"}}); w(R + "items/yarn_ball.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/yarn_ball"}}); EXTRA["item.backrooms.yarn_ball"] = "Ball of Yarn"


EXTRA = {"death.attack.backrooms.rooted": "%1$s stayed in the Garden", "death.attack.backrooms.rooted.player": "%1$s stayed in the Garden"}
# ------------------------------------------------------------------ crates, what's in them, and the racks they stand on in the warehouse
WORDS = ("RATIONS", "MEDICAL", "PARTS", "OF ELBOWS", "NOT YET", "KEEP")
def crate_side(k):
    """Ply between battens, with a number, a word, and which way up."""
    from PIL import ImageDraw, ImageFont
    r = seed(160 + k); a = K.boards((138, 131, 115), 128, 4, .12, .14)[:128, :128].astype(float); a = np.pad(a, ((0, max(0, 128 - a.shape[0])), (0, max(0, 128 - a.shape[1])), (0, 0)), mode="wrap")
    im = Image.new("L", (256, 256), 0); d = ImageDraw.Draw(im); F = lambda n: ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", n)
    d.text((38, 40), f"{int(r.integers(10, 99))}-{int(r.integers(100, 999))}", font=F(30), fill=255)
    w_ = Image.new("L", (256, 60), 0); ImageDraw.Draw(w_).text((128, 30), WORDS[k], font=F(38 if len(WORDS[k]) < 8 else 31), fill=255, anchor="mm"); im.paste(255, (0, 90), w_.rotate(5, expand=False, resample=Image.BICUBIC))
    for q in range(2): x = 126 + q * 22; d.polygon([(x, 178), (x + 9, 164), (x + 18, 178)], fill=255); d.rectangle([x + 6, 178, x + 12, 200], fill=255)                # this way up
    d.rectangle([124, 204, 166, 207], fill=255); d.polygon([(178, 166), (194, 166), (190, 184), (182, 184)], fill=255); d.rectangle([184, 184, 188, 200], fill=255); d.rectangle([178, 200, 194, 203], fill=255)     # glass
    d.pieslice([200, 164, 226, 190], 180, 360, fill=255); d.rectangle([212, 177, 214, 202], fill=255)                                                     # and an umbrella
    m = np.asarray(im.resize((128, 128), Image.LANCZOS), float) / 255; m *= .62 + .38 * (fbm(24, 3)[:128, :128] > .42); a = a * (1 - m[..., None] * .88) + np.array((160, 42, 32) if k != 3 else (36, 34, 32)) * m[..., None] * .88
    e = np.zeros((128, 128), bool); e[:12] = e[-12:] = True; e[:, :12] = e[:, -12:] = True; b = K.boards((188, 178, 160), 128, 1, .08, .1)[:128, :128]; a[e] = b[e]
    for q in (12, 115): a[q, 12:116] *= .62; a[12:116, q] *= .62
    for y in (5, 122):
        for x in range(6, 128, 19): a[y:y + 2, x:x + 2] = (84, 78, 70)
    return a


def crates():
    for k in range(6): save(f"crate_{k}", crate_side(k))
    seed(170); b = K.boards((150, 142, 126), 64, 4, .12, .16)[:64, :64]; save("crate_lid", b); save("crate_in", b * .55); a = np.asarray(base((186, 160, 96), .1, .05, 3)[:64, :64]).copy(); r = K.rng
    im = Image.fromarray(a.clip(0, 255).astype("uint8")); from PIL import ImageDraw; d = ImageDraw.Draw(im)
    for q in range(260): x, y, t, l = r.uniform(-4, 68), r.uniform(-4, 68), r.uniform(0, 3.2), r.uniform(4, 13); c = tuple(int(z) for z in np.array((206, 178, 104)) * r.uniform(.6, 1.15)); d.line([x, y, x + l * math.cos(t), y + l * math.sin(t)], fill=c)
    save("straw", np.asarray(im, float)); f = K.flat; save("tape_orange", f((224, 129, 58), 32, .08, 3)); save("rack_steel", f((58, 84, 116), 64, .1, 3)); save("rack_board", K.boards((146, 128, 98), 64, 4, .1, .12)[:64, :64])
    st = {}
    for size, (x, h, z) in enumerate(((3.5, 8, 4.5), (1, 11, 2.5), (0, 15, .5))):
        X, Z = 16 - x, 16 - z
        side = lambda f, t: {"uv": [0, 0, 16, 16], "texture": t}
        for k in range(6):
            shut = [{"from": [x, 0, z], "to": [X, h - 1, Z], "faces": {**{n: side(n, "#c") for n in ("north", "south", "east", "west")}, "down": side(0, "#crate_lid")}}, box([x - .3 if x else 0, h - 1, z - .3], [X + .3 if x else 16, h, Z + .3], "crate_lid"), box([x + .8, h - 2.6, z - .06], [x + 2.4, h + .04, z + 1], "tape_orange"), box([X - 2.4, h - 2.6, z - .06], [X - .8, h + .04, z + 1], "tape_orange")]
            t = 1.0; wall = lambda a, b, skip: {"from": a, "to": b, "faces": {**{n: side(n, "#c") for n in ("north", "south", "east", "west")}, "up": side(0, "#crate_lid"), "down": side(0, "#crate_lid")}}
            inn = lambda a, b, face: {"from": a, "to": b, "faces": {face: side(0, "#crate_in")}}
            open_ = [wall([x, 0, z], [X, h - 1, z + t], 0), wall([x, 0, Z - t], [X, h - 1, Z], 0), wall([x, 0, z + t], [x + t, h - 1, Z - t], 0), wall([X - t, 0, z + t], [X, h - 1, Z - t], 0),
                     inn([x + t, 0, z + t], [X - t, h - 1.1, z + t + .02], "south"), inn([x + t, 0, Z - t - .02], [X - t, h - 1.1, Z - t], "north"), inn([x + t, 0, z + t], [x + t + .02, h - 1.1, Z - t], "east"), inn([X - t - .02, 0, z + t], [X - t, h - 1.1, Z - t], "west"),
                     box([x + t, 0, z + t], [X - t, h * .56, Z - t], "straw"), {**box([x + .4, 0, Z + .1], [X - .4, h, Z + .9], "crate_lid"), "rotation": {"origin": [8, 0, Z], "axis": "x", "angle": -10}}]
            for o, e in enumerate((shut, open_)):
                model(f"crate_{size}_{k}_{o}", e, {"c": f"crate_{k}"})
                for d_, y in FACE.items(): st[f"facing={d_},look={k},open={'true' if o else 'false'},size={size}"] = {"model": T(f"crate_{size}_{k}_{o}"), **({"y": y} if y else {})}
    state("crate", st); item("crate", "crate_1_0_0", "Stencilled Crate")
    post = lambda x, z: box([x, 0, z], [x + 1.2, 16, z + 1.2], "rack_steel")
    model("rack", [post(0, 0), post(14.8, 0), post(0, 14.8), post(14.8, 14.8), box([0, 13.6, .2], [16, 15.2, 1], "rack_steel"), box([0, 13.6, 15], [16, 15.2, 15.8], "rack_steel"), box([0, 15.2, 0], [16, 16, 16], "rack_board")]); axis("rack", {"": "rack"}); item("rack", "rack", "Warehouse Rack")
    goods(); bleeding()


def goods():
    """What's in the crates, drawn small."""
    from PIL import ImageDraw
    def it(n, name, draw):
        im = Image.new("RGBA", (128, 128), (0, 0, 0, 0)); draw(ImageDraw.Draw(im)); im = im.resize((32, 32), Image.LANCZOS); a = np.asarray(im, float).copy(); a[..., :3] *= (1 + .16 * (np.random.default_rng(len(n)).random((32, 32, 1)) - .5)); a[..., 3] = np.where(a[..., 3] > 110, 255, 0)
        Image.fromarray(a.clip(0, 255).astype("uint8")).save(R + f"textures/item/{n}.png"); w(R + f"models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"backrooms:item/{n}"}}); w(R + f"items/{n}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{n}"}}); EXTRA[f"item.backrooms.{n}"] = name
    def robot(d):
        d.rectangle([40, 20, 88, 56], fill=(150, 170, 176)); d.rectangle([32, 60, 96, 104], fill=(186, 62, 48)); d.ellipse([48, 30, 60, 42], fill=(250, 220, 110)); d.ellipse([68, 30, 80, 42], fill=(250, 220, 110)); d.rectangle([62, 6, 66, 20], fill=(90, 96, 100)); d.ellipse([57, 0, 71, 12], fill=(210, 70, 50))
        for x in (16, 98): d.rectangle([x, 64, x + 14, 96], fill=(150, 170, 176))
        for x in (42, 70): d.rectangle([x, 104, x + 18, 124], fill=(120, 138, 144))
        d.rectangle([46, 70, 82, 90], fill=(222, 206, 160)); [d.line([50 + q * 8, 74, 50 + q * 8, 86], fill=(60, 50, 44), width=3) for q in range(4)]
    def mouse(d): d.ellipse([22, 60, 88, 100], fill=(126, 120, 116)); d.ellipse([74, 62, 112, 94], fill=(136, 130, 126)); d.ellipse([78, 50, 96, 68], fill=(188, 150, 146)); d.line([24, 84, 8, 98, 4, 112], fill=(188, 150, 146), width=5); [d.line([x, 66, x + 4, 50], fill=(188, 150, 146), width=4) for x in (40, 54, 66)]; d.line([96, 74, 104, 82], fill=(30, 28, 28), width=3); d.line([104, 74, 96, 82], fill=(30, 28, 28), width=3)
    def straw(d):
        r = np.random.default_rng(4)
        for q in range(90): x, y, t = r.uniform(14, 100), r.uniform(44, 106), r.uniform(-.7, .7); d.line([x, y, x + 34 * math.cos(t), y + 34 * math.sin(t)], fill=tuple(int(z) for z in np.array((214, 184, 104)) * r.uniform(.65, 1.1)), width=4)
    def nails(d): d.rectangle([34, 40, 94, 112], fill=(128, 136, 140)); d.ellipse([34, 30, 94, 50], fill=(70, 74, 78)); d.rectangle([34, 62, 94, 90], fill=(196, 160, 70)); [d.line([44 + q * 9, 40, 40 + q * 11, 12 + (q * 7) % 13], fill=(170, 174, 176), width=5) for q in range(6)]
    def toy(d): d.rectangle([18, 54, 104, 84], fill=(60, 104, 146)); d.rectangle([40, 32, 84, 56], fill=(60, 104, 146)); d.rectangle([46, 38, 78, 54], fill=(190, 210, 214)); [(d.ellipse([x, 74, x + 26, 100], fill=(36, 34, 34)), d.ellipse([x + 8, 82, x + 18, 92], fill=(200, 190, 160))) for x in (26, 74)]
    def shards(d): [d.polygon(p, fill=c, outline=(228, 244, 246)) for p, c in (([(20, 104), (44, 22), (58, 100)], (164, 204, 210)), ([(54, 108), (78, 44), (96, 104)], (188, 222, 226)), ([(84, 100), (112, 62), (116, 108)], (150, 192, 200)), ([(8, 112), (30, 78), (44, 114)], (196, 228, 230)))]
    def jar(d): d.rectangle([42, 14, 86, 30], fill=(48, 48, 50)); d.rounded_rectangle([30, 30, 98, 116], 12, fill=(150, 176, 64)); d.rounded_rectangle([30, 30, 98, 56], 10, fill=(196, 206, 190)); d.polygon([(64, 62), (84, 98), (44, 98)], fill=(232, 196, 52)); d.rectangle([62, 72, 66, 86], fill=(30, 30, 30)); d.rectangle([62, 89, 66, 93], fill=(30, 30, 30))
    def ice(d): d.polygon([(64, 14), (112, 40), (64, 66), (16, 40)], fill=(236, 248, 252)); d.polygon([(16, 40), (64, 66), (64, 118), (16, 90)], fill=(176, 214, 232)); d.polygon([(112, 40), (64, 66), (64, 118), (112, 90)], fill=(202, 230, 242))
    def charge(d): [d.rounded_rectangle([26 + q * 26, 34, 50 + q * 26, 116], 6, fill=(168, 58, 44)) for q in range(3)]; d.rectangle([22, 58, 106, 70], fill=(40, 38, 36)); d.rectangle([22, 88, 106, 98], fill=(40, 38, 36)); d.line([64, 34, 70, 18, 88, 10], fill=(214, 196, 150), width=6)
    def bandage(d): d.rounded_rectangle([20, 40, 92, 104], 20, fill=(232, 226, 210)); d.ellipse([66, 40, 116, 104], fill=(214, 206, 188)); d.ellipse([82, 60, 100, 84], fill=(120, 108, 92)); d.rectangle([34, 64, 60, 72], fill=(70, 128, 92)); d.rectangle([43, 55, 51, 81], fill=(70, 128, 92))
    def pack(d): d.rounded_rectangle([26, 26, 102, 118], 16, fill=(74, 88, 58)); d.rounded_rectangle([34, 70, 94, 112], 10, fill=(94, 108, 72)); d.arc([46, 6, 82, 44], 180, 360, fill=(50, 58, 40), width=8); d.rectangle([26, 50, 102, 58], fill=(50, 58, 40)); d.rectangle([58, 46, 70, 64], fill=(196, 176, 110)); d.rectangle([58, 84, 70, 90], fill=(196, 176, 110))
    def flask(d): d.rectangle([50, 8, 78, 26], fill=(62, 64, 66)); d.rounded_rectangle([38, 26, 90, 120], 14, fill=(166, 174, 178)); d.rectangle([44, 34, 52, 112], fill=(210, 216, 218)); d.rectangle([38, 62, 90, 92], fill=(226, 214, 184)); d.ellipse([54, 66, 74, 88], fill=(172, 122, 74))
    for a in (("tin_robot", "Tin Robot", robot), ("dead_mouse", "Dead Mouse", mouse), ("packing_straw", "Packing Straw", straw), ("tin_of_nails", "Tin of Nails", nails), ("old_toy", "Old Toy Car", toy), ("glass_shards", "Glass Shards", shards), ("chemical_jar", "Jar of Something", jar), ("nitrogen_cube", "Cube of Solid Nitrogen", ice), ("blasting_charge", "Blasting Charge", charge), ("bandage", "Bandage", bandage), ("backpack", "Backpack", pack), ("almond_water_flask", "Almond Water (Metal Bottle)", flask)): it(*a)


def bleeding():
    from PIL import ImageDraw
    im = Image.new("RGBA", (144, 144), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    for x, y, q in ((62, 20, 1.), (104, 70, .55), (28, 78, .5)): d.polygon([(x, y), (x + 26 * q, y + 48 * q), (x - 26 * q, y + 48 * q)], fill=(168, 26, 30, 255)); d.ellipse([x - 29 * q, y + 30 * q, x + 29 * q, y + 88 * q], fill=(168, 26, 30, 255)); d.ellipse([x - 17 * q, y + 46 * q, x - 5 * q, y + 66 * q], fill=(232, 120, 116, 255))
    im = im.resize((18, 18), Image.LANCZOS); a = np.asarray(im).copy(); a[..., 3] = np.where(a[..., 3] > 100, 255, 0); Image.fromarray(a).save(R + "textures/mob_effect/bleeding.png"); EXTRA["effect.backrooms.bleeding"] = "Bleeding"
    D = ROOT + "/src/main/resources/data/backrooms/recipe/"
    for n, of, k, to, c in (("scrap_from_robot", "backrooms:tin_robot", 1, "backrooms:scrap_alloy", 1), ("glass_from_shards", "backrooms:glass_shards", 4, "minecraft:glass", 1), ("nuggets_from_nails", "backrooms:tin_of_nails", 1, "minecraft:iron_nugget", 5), ("hay_from_straw", "backrooms:packing_straw", 9, "minecraft:hay_block", 1)):
        w(D + n + ".json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [of] * k, "result": {"id": to, "count": c}})
    w(D + "bandage.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": ["minecraft:string", "minecraft:paper", "minecraft:string"], "result": {"id": "backrooms:bandage", "count": 1}})


def chipped(col):
    a = base(col, .10, .05, 3); f = fbm(8, 5); m = f > np.quantile(f, .86); a[m] = a[m] * .45 + np.array((108, 98, 82)) * .55; return a


def garden():
    """What grows in the Garden: ivy flat on walls and hanging free, banks of leaves, small trees, tufts, and the sun coming in through the roof."""
    seed(180); B = "block/halls/"; both = lambda t, sw=(0, 0, 16, 16): {"north": {"uv": list(sw), "texture": t}, "south": {"uv": [sw[2], sw[1], sw[0], sw[3]], "texture": t}}
    st = {}
    for v in range(4):                                                                                        # flat on whatever's behind it; the thinner ones fray out downwards
        ivy(B + f"ivy_{v}", 64, 64, (210, 150, 90, 60)[v], (7, 13), None if v < 2 else lambda x, y, v=v: (1 - y) ** (1.2 if v == 2 else .6), (3, 3, 2, 2)[v])
        model(f"ivy_{v}", [{"from": [0, 0, 15.6], "to": [16, 16, 15.6], "faces": both("#t")}, {"from": [0, 0, 14.4], "to": [16, 16, 14.4], "faces": both("#t", (16, 0, 0, 16))}], {"t": f"ivy_{v}"}, ao=False)
        for f, y in FACE.items(): st[f"facing={f},look={v}"] = {"model": T(f"ivy_{v}"), **({"y": y} if y else {})}
    state("ivy", st); item("ivy", "ivy_0", "Ivy")
    st = {}
    for v in range(2):                                                                                        # hanging: a stretch of it, and its end
        for tip in (0, 1):
            ivy(B + f"strand_{v}_{tip}", 64, 64, (64, 38)[v] if not tip else (40, 24)[v], (7, 12), lambda x, y, tip=tip: math.exp(-((x - .5) / .2) ** 2) * ((1 - y) ** .8 if tip else 1), 1 + (v == 0))
            q = [{"from": [0, 0, 8], "to": [16, 16, 8], "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": g}, "faces": both("#t")} for g in (22.5, -45 if v else 45)]
            model(f"strand_{v}_{tip}", q, {"t": f"strand_{v}_{tip}"}, ao=False)
            st[f"look={v},tip={str(bool(tip)).lower()}"] = {"model": T(f"strand_{v}_{tip}")}
    state("strand", st); item("strand", "strand_0_1", "Hanging Ivy")
    for n, cols in (("leaves", GREENS), ("sunlit_leaves", ((150, 158, 74), (186, 188, 104), (208, 208, 146), (120, 134, 58)))):
        ivy(B + n, 64, 64, 420, (7, 13), cols=cols)
        model(n, [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {d: {"uv": [0, 0, 16, 16], "texture": "#t"} for d in ("up", "down", "north", "south", "east", "west")}}], {"t": n}); state(n, {"": {"model": T(n)}}); item(n, n, {"leaves": "Bank of Ivy", "sunlit_leaves": "Sunlit Ivy"}[n])
    st = {}
    for v in range(4):                                                                                        # drifts of dark leaves, a hand deep; the picture's curved paths run between them
        ivy(B + f"drift_{v}", 64, 64, 95, (7, 12), cols=GREENS[:3] + ((40, 50, 24),))
        model(f"drift_{v}", [{"from": [0, h, 0], "to": [16, h, 16], "faces": {"up": {"uv": u, "texture": "#t"}}} for h, u in ((.4, [0, 0, 16, 16]), (1.1, [16, 16, 0, 0]), (1.8, [4, 0, 20 - 4, 16]))], {"t": f"drift_{v}"}, ao=False); st[f"look={v}"] = {"model": T(f"drift_{v}")}
    state("drift", st); item("drift", "drift_1", "Drift of Leaves")
    st = {}
    for v in range(4):                                                                                        # tufts, ferns
        im = Image.new("RGBA", (64, 64)); d = ImageDraw.Draw(im); r = K.rng
        for _ in range((26, 18, 30, 14)[v]):
            x = r.uniform(14, 50); h = r.uniform(16, 40 if v < 2 else 54); lean = r.uniform(-16, 16); c = tuple(int(q) for q in np.clip(np.array(GREENS[int(r.integers(1, 6))]) * r.uniform(.85, 1.3), 0, 255)) + (255,)
            pts = [(x + lean * (k / 6) ** 2, 63 - h * k / 6) for k in range(7)]; d.line(pts, fill=c, width=2)
            if v == 3: [leaf(d, px, py, 6, a, c[:3], ((0,), (0,))) for px, py in pts[2:] for a in (.2, math.pi - .2)]
        im.save(R + f"textures/block/halls/tuft_{v}.png")
        model(f"tuft_{v}", [{"from": [0, 0, 8], "to": [16, 16, 8], "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": g}, "faces": both("#t")} for g in (45, -45)], {"t": f"tuft_{v}"}, ao=False); st[f"look={v}"] = {"model": T(f"tuft_{v}")}
    state("tuft", st); item("tuft", "tuft_3", "Garden Tuft")
    b = base((86, 70, 48), .16, .1, 3)[:64, :64]; b *= (.8 + .4 * np.repeat(noise(64, 22)[:1], 64, 0))[..., None]; save("trunk", b)
    model("trunk", [box([5.6, 0, 5.6], [10.4, 16, 10.4], "t"), box([4.6, 0, 6.6], [11.4, 3, 9.4], "t")], {"t": "trunk"}); state("trunk", {"": {"model": T("trunk")}}); item("trunk", "trunk", "Thin Trunk")
    # the gap in the roof, and the light falling in slantwise under it, a storey high: five pieces, each further over
    a = K.flat((255, 246, 206), 32, .02, 3); save("skygap", a); model("skygap", [{"from": [0, 0, 0], "to": [16, 16, 16], "light_emission": 15, "shade_direction_override": "up", "faces": {d: {"uv": [0, 0, 16, 16], "texture": "#t"} for d in ("up", "down", "north", "south", "east", "west")}}], {"t": "skygap"}); state("skygap", {"": {"model": T("skygap")}}); item("skygap", "skygap", "Gap of Daylight")
    st = {}
    for row in range(5):
        n = 32; a = np.zeros((n, n, 4)); a[..., :3] = (255, 240, 184); x = np.arange(n) / n; y = (np.arange(n)[:, None] / n + 4 - row) / 5; a[..., 3] = 58 * (1 - .8 * y) * (.93 + .07 * np.sin(x * 2 * math.pi)); save(f"sunbeam_{row}", a)
        o = round(math.tan(math.radians(22.5)) * 16 * (2 - row) * -1, 3)
        e = [{"from": [q + o, -.7, 0], "to": [q + o, 16.7, 16], "rotation": {"origin": [q + o, 8, 8], "axis": "z", "angle": -22.5}, "light_emission": 15, "shade_direction_override": "up", "faces": {f: {"uv": [0, 0, 16, 16], "texture": "#t"} for f in ("east", "west")}} for q in (8,)]
        model(f"sunbeam_{row}", e, {"t": f"sunbeam_{row}"}, ao=False)
        for ax in "xz": st[f"axis={ax},row={row}"] = {"model": T(f"sunbeam_{row}"), **({"y": 90} if ax == "z" else {})}
    state("sunbeam", st); item("sunbeam", "sunbeam_2", "Shaft of Sun")
    # what grows on you, and round what you see; and on what's left standing where you were
    for k, n in enumerate((26, 90, 260)): ivy(f"entity/garden/sprouts_{k}", 128, 128, n, (6, 12), wrap=False)
    save("rooted", blades(base((52, 62, 32), .1, .06, 3)[:64, :64], 500, GREENS)); model("rooted", [box([2, 0, 2], [14, 2, 14], "t"), box([4, 2, 4], [12, 4, 12], "t")], {"t": "rooted"}); state("rooted", {f"facing={f}": {"model": T("rooted")} for f in FACE}); item("rooted", "rooted", "Rooted Shape")
    im = Image.new("RGBA", (512, 288)); d = ImageDraw.Draw(im); r = K.rng
    for _ in range(46):                                                                                        # vines, from the edges in
        side = int(r.integers(4)); L = r.uniform(.25, 1); x, y = (r.uniform(0, 512), 0) if side == 0 else (r.uniform(0, 512), 288) if side == 1 else (0, r.uniform(0, 288)) if side == 2 else (512, r.uniform(0, 288)); t = (math.pi / 2, -math.pi / 2, 0, math.pi)[side] + r.uniform(-.9, .9)
        for k in range(int(26 * L)):
            nx, ny = x + math.cos(t) * 4, y + math.sin(t) * 4; d.line((x, y, nx, ny), fill=(50, 46, 26, 255), width=2); x, y = nx, ny; t += r.normal(0, .22)
            if k % 2 == 0: leaf(d, x, y, r.uniform(7, 14) * (1 - k / 40), t + r.choice((-1, 1)) * r.uniform(.6, 1.4), np.array(GREENS[int(r.integers(6))]) * r.uniform(.7, 1.1), ((0,), (0,)))
    os.makedirs(R + "textures/gui", exist_ok=True); im.save(R + "textures/gui/garden_vines.png", optimize=True)


def main():
    ways(); steps(); murals(); sectors(); passages(); crates(); lines(); water(); pillars(); labels(); swatches(); things(); garden()
    p = R + "lang/en_us.json"; lang = json.load(open(p))
    for k, t in NAMES.items(): lang["block.backrooms.hall_" + k] = t
    lang.update(EXTRA)
    open(p, "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
    for q in ("wither_immune", "dragon_immune"):
        p = ROOT + f"/src/main/resources/data/minecraft/tags/block/{q}.json"; d = json.load(open(p)); d["values"] += [x for x in ("backrooms:hall_" + k for k in NAMES) if x not in d["values"]]; json.dump(d, open(p, "w"), indent=1)


if __name__ == "__main__":
    main()
