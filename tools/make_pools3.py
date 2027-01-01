#!/usr/bin/env python3
"""The Deep Poolrooms' new look (20-21 Dec redesign, stage 3): one main palette of small square tile, its accent palettes,
true-curve and sloped block shapes, fake skylights, patches of sunlight, a beam of light, and a rippling caustic tile.

Palette (sampled from the reference photos, see docs/plans/deep-poolrooms-redesign.md):
    tile  #e1e0d2   grout #c0bea8   (the main one: soft off-white, a faint warm tint, grout a little darker)
    accents: cream-yellow, mint, pale grey, dark green (rare, for a few places)
Textures are 64 x 64 px per block face with 8 tiles across (the author's pick, 20 Dec); the large tile has 3 across.

    python3 tools/make_pools3.py
"""
import json
import math
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, "tools")
from make_texture import periodic_noise  # noqa: E402

R = "src/main/resources/assets/backrooms/"
D = "src/main/resources/data/"
OUT = R + "textures/block/"
N = 64
rng = np.random.default_rng(2112)
lang = json.load(open(R + "lang/en_us.json"))
ALL_BLOCKS = []          # every block id made here (for the tags)


def w(path, obj):
    import os
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as fh:
        json.dump(obj, fh, indent=1)
        fh.write("\n")


def save(name, img):
    a = np.clip(img, 0, 255).round().astype(np.uint8)
    Image.fromarray(a, "RGBA" if a.shape[2] == 4 else "RGB").save(OUT + name + ".png", optimize=True)


# ----------------------------------------------------------------------------------------------- tiles
def tile_img(base, grout, per=8, n=N, jitter=3.0, stain=0.0, crack=False, seed=0, floor=False):
    r = np.random.default_rng(seed + 7)
    t = n / per
    img = np.zeros((n, n, 3))
    yy, xx = np.mgrid[0:n, 0:n]
    ti, tj = (yy // t).astype(int), (xx // t).astype(int)
    tint = r.normal(0, jitter / 255, (per, per))
    base = np.asarray(base, float)
    grout = np.asarray(grout, float)
    img[:] = base * (1 + tint[ti, tj])[..., None]
    fy, fx = (yy % t) / t, (xx % t) / t
    bevel = np.clip(np.minimum(np.minimum(fx, fy), np.minimum(1 - fx, 1 - fy)) * t / 1.5, 0, 1)     # a faint soft edge
    gloss = np.exp(-(((fx - .3) / .6) ** 2 + ((fy - .3) / .6) ** 2)) * 0.035
    img *= ((1 + gloss) * (0.965 + 0.035 * bevel))[..., None]
    g = ((yy % t) < 1.0) | ((xx % t) < 1.0)                                                            # fine grout: one pixel
    img[g] = grout
    if stain > 0:                                                                                      # faint staining along the grout, in drifting patches
        nz = periodic_noise(np.random.default_rng(seed + 11), (n, n), 6)
        d = np.minimum(np.minimum(yy % t, t - yy % t), np.minimum(xx % t, t - xx % t))
        pattern = np.clip(nz - 0.2, 0, 1.5) * (0.25 + 0.75 * np.exp(-d / 2.2))
        img *= (1 - stain * pattern)[..., None] * np.array([1.0, 0.99, 0.94])
    img *= (1 + periodic_noise(np.random.default_rng(seed + 3), (n, n), 1.0) * 0.008)[..., None]
    if crack:                                                                                          # one hairline across a few tiles
        x, y = 6.0, 10.0
        rr = np.random.default_rng(seed + 5)
        for _ in range(80):
            x += 0.9 + rr.normal(0, 0.25)
            y += 0.55 + rr.normal(0, 0.4)
            if not (0 <= x < n and 0 <= y < n):
                break
            img[int(y), int(x)] *= 0.72
    if floor:
        img *= np.array([0.96, 0.99, 1.0])
    return img


def tile_set(name, title, base, grout, **kw):
    save(name, tile_img(base, grout, **kw))
    lang["block.backrooms." + name] = title


MAIN = (225, 224, 210)
MAIN_G = (192, 190, 168)
tile_set("pt_tile", "Pool Tile", MAIN, MAIN_G, seed=1)
tile_set("pt_tile_stained", "Stained Pool Tile", MAIN, MAIN_G, seed=2, stain=0.16)
tile_set("pt_tile_cracked", "Cracked Pool Tile", MAIN, MAIN_G, seed=3, stain=0.07, crack=True)
tile_set("pt_tile_large", "Large Pool Tile", (228, 227, 214), (194, 192, 172), per=3, seed=4, jitter=2.2)
tile_set("pt_pool_floor", "Pool Floor Tile", (212, 221, 210), (172, 184, 170), seed=5, stain=0.06, floor=True)
tile_set("pt_acc_cream", "Cream Pool Tile", (228, 216, 172), (190, 176, 128), seed=6)
tile_set("pt_acc_mint", "Mint Pool Tile", (196, 226, 208), (150, 184, 164), seed=7)
tile_set("pt_acc_grey", "Grey Pool Tile", (208, 206, 202), (170, 168, 162), seed=8)
tile_set("pt_acc_green", "Dark Green Pool Tile", (84, 122, 102), (56, 88, 72), seed=9)

# coping: a larger stone with a rounded (bullnose) lip: shaded across its width, a seam every 32 px
cop = np.zeros((N, N, 3))
yy, xx = np.mgrid[0:N, 0:N]
across = (xx % 32) / 32.0
lip = 1 - 0.14 * np.clip((across - 0.78) / 0.22, 0, 1) ** 1.6 - 0.05 * np.clip((0.12 - across) / 0.12, 0, 1)
cop[:] = np.array([226, 225, 212])
cop *= lip[..., None] * (1 + periodic_noise(np.random.default_rng(12), (N, N), 1.4) * 0.012)[..., None]
cop[(yy % 32) == 0] = (186, 184, 166)
save("pt_coping", cop)
lang["block.backrooms.pt_coping"] = "Pool Coping"


# ----------------------------------------------------------------------------------------------- glowing things
def soft(mask, k=1.2):
    from numpy.fft import fft2, ifft2
    f = np.fft.fftfreq(mask.shape[0])
    g = np.exp(-(f[:, None] ** 2 + f[None, :] ** 2) * (np.pi * k) ** 2 * 2)
    return np.real(ifft2(fft2(mask.astype(float)) * g))


def hole_mask(kind, n=N):
    """True where the skylight is open (shape in a block's face)."""
    yy, xx = np.mgrid[0:n, 0:n]
    u, v = (xx + 0.5) / n * 16, (yy + 0.5) / n * 16
    if kind == "square":
        return (abs(u - 8) <= 5.5) & (abs(v - 8) <= 5.5)
    if kind == "slit":
        return (abs(u - 8) <= 7) & (abs(v - 8) <= 1.5)
    if kind == "strip":
        return (abs(v - 8) <= 3)
    if kind == "round":
        return (u - 8) ** 2 + (v - 8) ** 2 <= 5.2 ** 2
    if kind == "arch":                                       # a window: straight sides, round top (v grows downward)
        return ((abs(u - 8) <= 4) & (v >= 8) & (v <= 14.5)) | (((u - 8) ** 2 + (v - 8) ** 2 <= 16) & (v < 8))
    raise ValueError(kind)


SKY = ["square", "slit", "strip", "round", "arch"]
SKY_NAMES = {"square": "Skylight", "slit": "Skylight Slit", "strip": "Skylight Strip", "round": "Round Skylight", "arch": "Arched Skylight"}
base_tile = tile_img(MAIN, MAIN_G, seed=1)
for kind in SKY:
    m = hole_mask(kind)
    frame = np.zeros((N, N, 4))
    frame[..., :3] = base_tile
    # the hole is cut out; a soft darker rim on the tile round it, so the opening reads as set into the ceiling
    rim = soft(m, 1.4) - m
    frame[..., :3] *= (1 - 0.18 * np.clip(rim * 3, 0, 1))[..., None]
    frame[..., 3] = np.where(soft(m, 0.35) > 0.5, 0, 255)
    save("pt_sky_" + kind + "_frame", frame)
white = np.zeros((N, N, 3))
white[:] = (252, 253, 250)
save("pt_sky_glow", white)

# a patch of light on a surface (floor, wall, pillar): the shape of the skylight it comes from, soft at the edge, warm
for kind in ("square", "slit", "round", "arch"):
    m = hole_mask(kind)
    a = soft(m, 2.0)
    a = np.clip(a * 1.15, 0, 1) ** 1.2
    img = np.zeros((N, N, 4))
    img[..., 0], img[..., 1], img[..., 2] = 255, 246, 214
    img[..., 3] = a * 205
    save("pt_patch_" + kind, img)

# the shaft: a faint vertical glow, brighter in the middle of the block
beam = np.zeros((N, N, 4))
xx = np.arange(N)
edge = np.clip(1 - abs((xx + .5) / N * 2 - 1), 0, 1) ** 0.8
beam[..., 0], beam[..., 1], beam[..., 2] = 255, 250, 228
beam[..., 3] = (edge[None, :] * 26)[0:N] * np.ones((N, 1))
save("pt_beam", beam)

# caustics: a rippling net of light, 16 frames, over the main tile (a wall or ceiling near bright water)
FR = 16
frames = []
t0 = tile_img(MAIN, MAIN_G, seed=1)
yy, xx = np.mgrid[0:N, 0:N] / N * 2 * math.pi
for f in range(FR):
    ph = 2 * math.pi * f / FR
    a = (np.sin(2 * xx + ph) + np.sin(3 * yy - ph) + np.sin(2 * (xx + yy) + 2 * ph) + np.sin(3 * xx - 2 * yy - ph)) / 4
    net = np.exp(-((np.abs(a) / 0.18) ** 1.5))               # thin bright lines where the waves cross zero
    img = t0 * (0.93 + 0.20 * net[..., None])
    frames.append(img)
save("pt_tile_ripple", np.concatenate(frames, 0))
w(OUT + "pt_tile_ripple.png.mcmeta", {"animation": {"frametime": 3, "interpolate": True, "width": N, "height": N}})
lang["block.backrooms.pt_tile_ripple"] = "Rippling Pool Tile"


# ----------------------------------------------------------------------------------------------- block files
def cube(name):
    w(R + f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{name}"}})
    w(R + f"blockstates/{name}.json", {"variants": {"": {"model": f"backrooms:block/{name}"}}})
    item(name)
    ALL_BLOCKS.append(name)


def item(name, model=None):
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/{model or name}"}})


def stairs_slab(name, tex, title):
    t = {"bottom": f"backrooms:block/{tex}", "side": f"backrooms:block/{tex}", "top": f"backrooms:block/{tex}"}
    for suffix, parent in (("stairs", "stairs"), ("stairs_inner", "inner_stairs"), ("stairs_outer", "outer_stairs"), ("slab", "slab"), ("slab_top", "slab_top")):
        w(R + f"models/block/{name}_{suffix}.json", {"parent": "minecraft:block/" + parent, "textures": t})
    src = json.load(open(R + "blockstates/pool_tile_stairs.json"))
    w(R + f"blockstates/{name}_stairs.json", json.loads(json.dumps(src).replace("pool_tile_stairs", name + "_stairs")))
    w(R + f"blockstates/{name}_slab.json", {"variants": {"type=bottom": {"model": f"backrooms:block/{name}_slab"},
                                                         "type=double": {"model": f"backrooms:block/{tex}"},
                                                         "type=top": {"model": f"backrooms:block/{name}_slab_top"}}})
    item(name + "_stairs")
    item(name + "_slab")
    lang[f"block.backrooms.{name}_stairs"] = title + " Stairs"
    lang[f"block.backrooms.{name}_slab"] = title + " Slab"
    ALL_BLOCKS.extend([name + "_stairs", name + "_slab"])


MATERIALS = ["pt_tile", "pt_tile_stained", "pt_tile_cracked", "pt_tile_large", "pt_pool_floor", "pt_coping", "pt_acc_cream", "pt_acc_mint", "pt_acc_grey", "pt_acc_green"]
for m in MATERIALS + ["pt_tile_ripple"]:
    cube(m)
for m in MATERIALS:
    stairs_slab(m, m, lang["block.backrooms." + m])


# ----------------------------------------------------------------------------------------------- plan shapes (columns, curved walls, coping)
# A profile is a set of pixel columns (x east, z south, 0..16) in its canonical orientation, extruded up h pixels. The circles
# are the curved faces; they are stepped one pixel at a time for the hitbox and drawn as thin tilted slabs for the model.
# circle = (cx, cz, radius, inside_is_solid, quadrant) where quadrant limits it to x>cx / z>cz, or None
PROFILES = {
    # name: (title, height, circles, rect) rect = (x0,z0,x1,z1) the solid square the circles cut
    "column_slim": ("Slender Round Column", 16, [(8, 8, 3.0, True, None)], (0, 0, 16, 16)),
    "column": ("Round Column", 16, [(8, 8, 5.0, True, None)], (0, 0, 16, 16)),
    "column_fat": ("Fat Round Column", 16, [(8, 8, 7.5, True, None)], (0, 0, 16, 16)),
    "curve_out": ("Convex Curved Wall", 16, [(0, 0, 16.0, True, None)], (0, 0, 16, 16)),
    "curve_in": ("Concave Curved Wall", 16, [(16, 16, 16.0, False, None)], (0, 0, 16, 16)),
    "curve_out_small": ("Small Convex Curved Wall", 16, [(0, 0, 8.0, True, None)], (0, 0, 16, 16)),
    "curve_in_small": ("Small Concave Curved Wall", 16, [(8, 8, 8.0, False, None)], (0, 0, 8, 8)),
    "round_edge": ("Rounded Wall Edge", 16, [(8, 8, 8.0, True, "se")], (0, 0, 16, 16)),
    "coping_out": ("Convex Pool Coping", 6, [(0, 0, 16.0, True, None)], (0, 0, 16, 16)),
    "coping_in": ("Concave Pool Coping", 6, [(16, 16, 16.0, False, None)], (0, 0, 16, 16)),
    "slab_out": ("Convex Slab Edge", 8, [(0, 0, 16.0, True, None)], (0, 0, 16, 16)),
    "slab_in": ("Concave Slab Edge", 8, [(16, 16, 16.0, False, None)], (0, 0, 16, 16)),
    # thin vertical slabs: a 4 pixel panel in the middle of the block (no circles), running east-west or north-south
    "panel_x": ("Thin Tile Panel (east-west)", 16, [(8, 8, 100.0, True, None)], (0, 6, 16, 10)),
    "panel_z": ("Thin Tile Panel (north-south)", 16, [(8, 8, 100.0, True, None)], (6, 0, 10, 16)),
    # the same in coping stone: the ribs of the vaults
    "rib_x": ("Thin Coping Rib (east-west)", 16, [(8, 8, 100.0, True, None)], (0, 6, 16, 10)),
    "rib_z": ("Thin Coping Rib (north-south)", 16, [(8, 8, 100.0, True, None)], (6, 0, 10, 16)),
}
PROFILE_ORDER = list(PROFILES)


def p_solid(prof, x, z, grow=0.0):
    _, h, circles, rect = PROFILES[prof]
    px, pz = x + 0.5, z + 0.5
    if not (rect[0] <= px <= rect[2] and rect[1] <= pz <= rect[3]):
        return False
    for cx, cz, r, inside, quad in circles:
        if quad == "se" and not (px > cx and pz > cz):
            continue
        d = math.hypot(px - cx, pz - cz)
        if inside and d > r - grow:
            return False
        if not inside and d < r + grow:
            return False
    return True


def p_boxes(prof, grow=0.0):
    """Solid columns as boxes {x0,z0,x1,z1}: rows of equal spans merged."""
    out, prev, start = [], None, 0
    for z in range(17):
        spans = []
        if z < 16:
            x = 0
            while x < 16:
                if not p_solid(prof, x, z, grow):
                    x += 1
                    continue
                s = x
                while x < 16 and p_solid(prof, x, z, grow):
                    x += 1
                spans.append((s, x))
        if prev is not None and prev != spans:
            out += [(a, start, b, z) for a, b in prev]
            prev = None
        if prev is None and z < 16:
            prev, start = spans, z
    return out


def rbox(cx, cz, along, thick, phi, y0, y1, tex="#all"):
    """A box centred at (cx, cz), `along` long and `thick` deep, its normal at angle phi (degrees, 0 = +x, counter-clockwise on the
    plan seen from above), as a model element: axis aligned, turned about y by a multiple of 22.5 degrees."""
    ang = phi % 180
    k = round(ang / 22.5)
    a = k * 22.5
    swap = False
    if a > 45:
        a -= 90
        swap = True
    if a > 45:
        a -= 90
        swap = not swap
    if swap:
        dx, dz = along, thick            # the normal is along z after the quarter turn
    else:
        dx, dz = thick, along
    f = {"texture": tex}
    el = {"from": [round(cx - dx / 2, 3), y0, round(cz - dz / 2, 3)], "to": [round(cx + dx / 2, 3), y1, round(cz + dz / 2, 3)],
          "faces": {s: dict(f) for s in ("north", "south", "east", "west", "up", "down")}}
    if abs(a) > 1e-6:
        el["rotation"] = {"axis": "y", "angle": a, "origin": [round(cx, 3), 8, round(cz, 3)]}
    return el


def facets(prof, thick=1.7):
    _, h, circles, rect = PROFILES[prof]
    els = []
    for cx, cz, r, inside, quad in circles:
        # angles (degrees) round the circle where the arc lies inside the block (and its quadrant)
        ok = []
        for k in range(3601):
            a = k / 10.0
            x, z = cx + r * math.cos(math.radians(a)), cz + r * math.sin(math.radians(a))
            good = rect[0] - 0.01 <= x <= rect[2] + 0.01 and rect[1] - 0.01 <= z <= rect[3] + 0.01
            if quad == "se":
                good = good and x >= cx - 0.01 and z >= cz - 0.01
            ok.append(good)
        runs, cur = [], None
        for k in range(3601):
            if ok[k] and cur is None:
                cur = k
            if (not ok[k] or k == 3600) and cur is not None:
                runs.append((cur / 10.0, (k - (0 if ok[k] else 1)) / 10.0))
                cur = None
        # a run that wraps round 360 -> 0 joins up
        if len(runs) > 1 and runs[0][0] == 0 and runs[-1][1] >= 359.9:
            runs[0] = (runs[-1][0] - 360, runs[0][1])
            runs.pop()
        for a0, a1 in runs:
            if a1 - a0 < 1:
                continue
            # segments whose normals are multiples of 22.5 degrees: they span [n - 11.25, n + 11.25]
            n = math.ceil((a0 - 11.25) / 22.5)
            while n * 22.5 - 11.25 < a1:
                s0, s1 = max(a0, n * 22.5 - 11.25), min(a1, n * 22.5 + 11.25)
                if s1 - s0 > 0.5:
                    p0 = (cx + r * math.cos(math.radians(s0)), cz + r * math.sin(math.radians(s0)))
                    p1 = (cx + r * math.cos(math.radians(s1)), cz + r * math.sin(math.radians(s1)))
                    mx, mz = (p0[0] + p1[0]) / 2, (p0[1] + p1[1]) / 2
                    ln = math.hypot(p1[0] - p0[0], p1[1] - p0[1]) + 0.5
                    nrm = n * 22.5
                    # the slab's body lies toward the solid side: inside circles toward the centre, outside circles away from it
                    sgn = -1 if inside else 1
                    ox, oz = math.cos(math.radians(nrm)) * sgn * thick / 2, math.sin(math.radians(nrm)) * sgn * thick / 2
                    # push the face onto the true circle (the chord sits a little inside it)
                    e = rbox(mx + ox, mz + oz, ln, thick, nrm, 0, h)
                    els.append(e)
                n += 1
    return els


def uv_for(e):
    for name, face in e["faces"].items():
        face["uv"] = [0, 0, 16, 16] if name in ("up", "down") else [0, 0, 16, 16]


def plan_model(prof, tex):
    _, h, circles, rect = PROFILES[prof]
    els = []
    for x0, z0, x1, z1 in p_boxes(prof, grow=1.4):
        f = lambda: {"texture": "#all"}
        e = {"from": [x0, 0, z0], "to": [x1, h, z1], "faces": {
            "north": dict(f(), **({"cullface": "north"} if z0 == 0 else {})), "south": dict(f(), **({"cullface": "south"} if z1 == 16 else {})),
            "west": dict(f(), **({"cullface": "west"} if x0 == 0 else {})), "east": dict(f(), **({"cullface": "east"} if x1 == 16 else {})),
            "up": dict(f(), **({"cullface": "up"} if h == 16 else {})), "down": dict(f(), cullface="down")}}
        els.append(e)
    els += facets(prof)
    for e in els:
        (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
        c = lambda v: round(min(16.0, max(0.0, v)), 3)
        rect_uv = {"north": (16 - x1, 16 - y1, 16 - x0, 16 - y0), "south": (x0, 16 - y1, x1, 16 - y0), "east": (16 - z1, 16 - y1, 16 - z0, 16 - y0),
                   "west": (z0, 16 - y1, z1, 16 - y0), "up": (x0, z0, x1, z1), "down": (x0, 16 - z1, x1, 16 - z0)}
        for nm, face in e["faces"].items():
            u0, v0, u1, v1 = (c(v) for v in rect_uv[nm])
            if u1 - u0 < 0.05:
                u0, u1 = (max(0, u0 - 0.5), u0) if u0 >= 0.5 else (u0, u0 + 0.5)
            if v1 - v0 < 0.05:
                v0, v1 = (max(0, v0 - 0.5), v0) if v0 >= 0.5 else (v0, v0 + 0.5)
            face["uv"] = [u0, v0, u1, v1]
    return {"parent": "minecraft:block/block", "textures": {"all": f"backrooms:block/{tex}", "particle": f"backrooms:block/{tex}"}, "elements": els}


for prof in PROFILE_ORDER:
    title, h, _, _ = PROFILES[prof]
    tex = "pt_coping" if prof.startswith(("coping", "slab", "rib")) else "pt_tile"
    name = "pt_" + prof
    w(R + f"models/block/{name}.json", plan_model(prof, tex))
    if prof.startswith(("column", "panel", "rib")):
        w(R + f"blockstates/{name}.json", {"variants": {"": {"model": f"backrooms:block/{name}"}}})
    else:
        w(R + f"blockstates/{name}.json", {"variants": {f"facing={f}": dict({"model": f"backrooms:block/{name}"}, **({"y": y} if y else {}))
                                                          for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    item(name)
    lang["block.backrooms." + name] = title
    ALL_BLOCKS.append(name)


# ----------------------------------------------------------------------------------------------- slopes
# a slope rises toward +x in its canonical orientation (facing = east): `rise` pixels over 16; the ceiling pieces hang from the top.
SLOPES = {"ramp": ("Tile Ramp", 16.0, False), "ramp_ceiling": ("Sloped Tile Ceiling", 16.0, True),
          "wedge": ("Shallow Tile Wedge", 16 * math.tan(math.radians(22.5)), False), "wedge_ceiling": ("Shallow Sloped Ceiling", 16 * math.tan(math.radians(22.5)), True)}


def slope_model(name, rise, ceil, tex="pt_tile"):
    els = []
    rr = math.ceil(rise)
    for i in range(16):
        top = min(16, math.ceil(rise * (i + 1) / 16 - 1e-9))
        top = max(top, 1)
        y0, y1 = (16 - top, 16) if ceil else (0, top)
        # keep the stepped body a little under the true surface so the tilted skin is what you see
        inset = 0.9
        if top > 1:
            y0b, y1b = ((16 - top + inset), 16) if ceil else (0, top - inset)
        else:
            y0b, y1b = y0, y1
        els.append({"from": [i, y0b, 0], "to": [i + 1, y1b, 16], "faces": {s: {"texture": "#all", "uv": [0, 0, 16, 16]} for s in ("north", "south", "east", "west", "up", "down")}})
    ang = math.degrees(math.atan2(rise, 16))
    L = math.hypot(16, rise)
    cx, cy = 8, rise / 2
    thick = 1.3
    # top surface goes from (0,0) to (16, rise); shorten the skin a little so its ends stay inside the block
    skin = {"from": [round(cx - L / 2 + 0.6, 3), round(cy - thick, 3), 0], "to": [round(cx + L / 2 - 0.6, 3), round(cy, 3), 16],
            "rotation": {"axis": "z", "angle": round(ang, 3), "origin": [cx, round(cy, 3), 8]},
            "faces": {s: {"texture": "#all", "uv": [0, 0, 16, 16]} for s in ("north", "south", "up", "down")}}
    skin["faces"]["north"]["cullface"] = "north"
    skin["faces"]["south"]["cullface"] = "south"
    if ceil:                                            # mirror in y
        skin["from"][1], skin["to"][1] = 16 - skin["to"][1], 16 - skin["from"][1]
        skin["rotation"]["angle"] = -skin["rotation"]["angle"]
        skin["rotation"]["origin"][1] = 16 - skin["rotation"]["origin"][1]
    for e in els:
        e["faces"]["north"]["cullface"] = "north"
        e["faces"]["south"]["cullface"] = "south"
    els.append(skin)
    return {"parent": "minecraft:block/block", "textures": {"all": f"backrooms:block/{tex}", "particle": f"backrooms:block/{tex}"}, "elements": els}


for key, (title, rise, ceil) in SLOPES.items():
    name = "pt_" + key
    w(R + f"models/block/{name}.json", slope_model(name, rise, ceil))
    w(R + f"blockstates/{name}.json", {"variants": {f"facing={f}": dict({"model": f"backrooms:block/{name}"}, **({"y": y} if y else {}))
                                                      for f, y in (("east", 0), ("south", 90), ("west", 180), ("north", 270))}})
    item(name)
    lang["block.backrooms." + name] = title
    ALL_BLOCKS.append(name)


# ----------------------------------------------------------------------------------------------- skylights, patches, beam
def sky_model(kind):
    f = "backrooms:block/pt_sky_" + kind + "_frame"
    side = "backrooms:block/pt_tile"
    return {"parent": "minecraft:block/block", "ambientocclusion": False,
            "textures": {"side": side, "frame": f, "glow": "backrooms:block/pt_sky_glow", "particle": side},
            "elements": [
                {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {
                    "down": {"texture": "#frame", "cullface": "down"},
                    "up": {"texture": "#side", "cullface": "up"}, "north": {"texture": "#side", "cullface": "north"},
                    "south": {"texture": "#side", "cullface": "south"}, "east": {"texture": "#side", "cullface": "east"},
                    "west": {"texture": "#side", "cullface": "west"}}},
                {"from": [0.5, 3, 0.5], "to": [15.5, 3.2, 15.5], "shade_direction_override": "up", "light_emission": 15, "faces": {"down": {"texture": "#glow"}}}]}


FACING6 = {"down": {}, "up": {"x": 180}, "north": {"x": 270}, "south": {"x": 90}, "west": {"x": 90, "y": 90}, "east": {"x": 90, "y": 270}}
for kind in SKY:
    name = "pt_sky_" + kind
    w(R + f"models/block/{name}.json", sky_model(kind))
    w(R + f"blockstates/{name}.json", {"variants": {f"facing={f}": dict({"model": f"backrooms:block/{name}"}, **rot) for f, rot in FACING6.items()}})
    item(name)
    lang["block.backrooms." + name] = SKY_NAMES[kind]
    ALL_BLOCKS.append(name)

PATCH = {"square": "Light Patch", "slit": "Light Patch (Slit)", "round": "Light Patch (Round)", "arch": "Light Patch (Arch)"}
for kind, title in PATCH.items():
    name = "pt_patch_" + kind
    # a flat sheet on the face of the block it sits on (the model's down face lies on the floor of the block above it... here: on the block's bottom)
    w(R + f"models/block/{name}.json", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": {"all": f"backrooms:block/{name}", "particle": f"backrooms:block/{name}"},
                                         "elements": [{"from": [0, 0.02, 0], "to": [16, 0.04, 16], "shade_direction_override": "up", "light_emission": 12,
                                                       "faces": {"up": {"texture": "#all"}, "down": {"texture": "#all"}}}]})
    w(R + f"blockstates/{name}.json", {"variants": {f"facing={f}": dict({"model": f"backrooms:block/{name}"}, **rot) for f, rot in {
        "up": {}, "down": {"x": 180}, "north": {"x": 90}, "south": {"x": 270}, "east": {"x": 90, "y": 90}, "west": {"x": 90, "y": 270}}.items()}})
    item(name)
    lang["block.backrooms." + name] = title
    ALL_BLOCKS.append(name)

w(R + "models/block/pt_beam.json", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": {"all": "backrooms:block/pt_beam", "particle": "backrooms:block/pt_beam"},
                                   "elements": [{"from": [0.5, 0, 0.5], "to": [15.5, 16, 15.5], "shade_direction_override": "up", "light_emission": 6,
                                                 "faces": {s: {"texture": "#all"} for s in ("north", "south", "east", "west")}}]})
w(R + "blockstates/pt_beam.json", {"variants": {"": {"model": "backrooms:block/pt_beam"}}})
item("pt_beam")
lang["block.backrooms.pt_beam"] = "Light Beam"
ALL_BLOCKS.append("pt_beam")

# ----------------------------------------------------------------------------------------------- stage 5: the faded tile, floor glass, a pipe, the slide
base = np.asarray(Image.open(OUT + "pt_tile.png").convert("RGB")).astype(float)
yy, xx = np.mgrid[0:N, 0:N]
blot = np.clip(0.62 + periodic_noise(np.random.default_rng(909), (N, N), 1.6) * 0.16, 0.25, 0.9)[..., None]
save("pt_tile_faded", base * (1 - blot) + base * np.array([0.72, 0.36, 0.30]) * blot)
lang["block.backrooms.pt_tile_faded"] = "Faded Pool Tile"
cube("pt_tile_faded")

g = np.zeros((N, N, 4))
g[:] = (176, 214, 200, 46)
g[((xx + yy) % 64 < 5) & (yy < 40)] = (232, 246, 240, 84)
edge = (xx < 2) | (yy < 2) | (xx >= N - 2) | (yy >= N - 2)
g[edge] = (120, 168, 152, 150)
save("pt_glass", g)
lang["block.backrooms.pt_glass"] = "Thick Pool Glass"
cube("pt_glass")

r5 = np.random.default_rng(51)
pipe = np.zeros((N, N, 3))
pipe[:] = np.array([150, 160, 158]) * (0.72 + 0.36 * np.sin(np.pi * (xx + 0.5) / N))[..., None]
pipe *= (1 + periodic_noise(r5, (N, N), 1.2) * 0.03)[..., None]
save("pt_pipe", pipe)
lang["block.backrooms.pt_pipe"] = "Pool Pipe"
faces = {s: {"texture": "#all", "uv": [0, 0, 16, 16]} for s in ("north", "south", "east", "west", "up", "down")}
w(R + "models/block/pt_pipe.json", {"parent": "minecraft:block/block", "textures": {"all": "backrooms:block/pt_pipe", "particle": "backrooms:block/pt_pipe"},
                                   "elements": [{"from": [4, 0, 4], "to": [12, 16, 12], "faces": faces}, {"from": [3, 0, 3], "to": [13, 2, 13], "faces": faces}]})
w(R + "blockstates/pt_pipe.json", {"variants": {"axis=y": {"model": "backrooms:block/pt_pipe"}, "axis=x": {"model": "backrooms:block/pt_pipe", "x": 90, "y": 90},
                                               "axis=z": {"model": "backrooms:block/pt_pipe", "x": 90}}})
item("pt_pipe")
ALL_BLOCKS.append("pt_pipe")

w(R + "models/block/pt_slide.json", slope_model("pt_slide", 16.0, False, "pr_slide_blue"))
w(R + "blockstates/pt_slide.json", {"variants": {f"facing={f}": dict({"model": "backrooms:block/pt_slide"}, **({"y": y} if y else {}))
                                                 for f, y in (("east", 0), ("south", 90), ("west", 180), ("north", 270))}})
item("pt_slide")
lang["block.backrooms.pt_slide"] = "Water Slide"
ALL_BLOCKS.append("pt_slide")

# lipped stairs: tile stairs whose treads are thin (3 px) slabs of coping that stand 1 px out over the riser under them. Three shapes, turned
# by the same blockstate table as the plain stairs (facing east, bottom half, "right" corners are the unturned ones).
def lipped(boxes):
    """boxes: (from, to, texture key), in pixels; each face takes the part of the texture it covers."""
    els = []
    for (x0, y0, z0), (x1, y1, z1), tex in boxes:
        cl = lambda a, b: (max(0, min(a, 15)), max(1, min(b, 16)))
        ax, bx = cl(x0, x1)
        ay, by = cl(y0, y1)
        az, bz = cl(z0, z1)
        uv = {"north": (16 - bx, 16 - by, 16 - ax, 16 - ay), "south": (ax, 16 - by, bx, 16 - ay), "east": (16 - bz, 16 - by, 16 - az, 16 - ay),
              "west": (az, 16 - by, bz, 16 - ay), "up": (ax, az, bx, bz), "down": (ax, 16 - bz, bx, 16 - az)}
        faces = {k: {"texture": "#" + tex, "uv": list(v)} for k, v in uv.items()}
        for side, on in (("down", y0 == 0), ("up", y1 == 16), ("east", x1 == 16), ("west", x0 == 0), ("north", z0 == 0), ("south", z1 == 16)):
            if on:
                faces[side]["cullface"] = side
        els.append({"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": faces})
    return {"parent": "minecraft:block/block", "textures": {"tile": "backrooms:block/pt_tile", "lip": "backrooms:block/pt_coping", "particle": "backrooms:block/pt_tile"}, "elements": els}


LIP = {
    "": [((0, 0, 0), (16, 5, 16), "tile"), ((-1, 5, 0), (16, 8, 16), "lip"), ((8, 8, 0), (16, 13, 16), "tile"), ((7, 13, 0), (16, 16, 16), "lip")],
    "_inner": [((0, 0, 0), (16, 5, 16), "tile"), ((0, 5, 0), (16, 8, 16), "lip"), ((8, 8, 0), (16, 13, 16), "tile"), ((0, 8, 8), (8, 13, 16), "tile"),
               ((7, 13, 0), (16, 16, 16), "lip"), ((0, 13, 7), (7, 16, 16), "lip")],
    "_outer": [((0, 0, 0), (16, 5, 16), "tile"), ((-1, 5, -1), (16, 8, 16), "lip"), ((8, 8, 8), (16, 13, 16), "tile"), ((7, 13, 7), (16, 16, 16), "lip")],
}
for suffix, boxes in LIP.items():
    w(R + f"models/block/pt_lipped_stairs{suffix}.json", lipped(boxes))
w(R + "blockstates/pt_lipped_stairs.json", json.loads(json.dumps(json.load(open(R + "blockstates/pool_tile_stairs.json"))).replace("pool_tile_stairs", "pt_lipped_stairs")))
item("pt_lipped_stairs")
lang["block.backrooms.pt_lipped_stairs"] = "Lipped Tile Stairs"
ALL_BLOCKS.append("pt_lipped_stairs")

# arch pieces for the main tile (barrel vaults, round windows and big arches: the mod's arch system)
import subprocess  # noqa: E402,F401 (the arch pieces come from make_arches.py, which lists pt_tile)

w(R + "lang/en_us.json", lang)
for t in ("wither_immune.json", "dragon_immune.json"):
    p = D + "minecraft/tags/block/" + t
    d = json.load(open(p))
    for n in ALL_BLOCKS:
        if "backrooms:" + n not in d["values"]:
            d["values"].append("backrooms:" + n)
    w(p, d)
for kind, suffix in (("block", "stairs"), ("item", "stairs"), ("block", "slab"), ("item", "slab")):
    p = D + f"minecraft/tags/{kind}/{suffix}s.json" if False else D + f"minecraft/tags/{kind}/{suffix if suffix == 'stairs' else 'slabs'}.json"
    d = json.load(open(p))
    for n in ALL_BLOCKS:
        if n.endswith("_" + suffix) and "backrooms:" + n not in d["values"]:
            d["values"].append("backrooms:" + n)
    w(p, d)
json.dump(ALL_BLOCKS, open("/tmp/pt_blocks.json", "w"))
print(len(ALL_BLOCKS), "blocks;", {p: len(p_boxes(p)) for p in PROFILE_ORDER})
