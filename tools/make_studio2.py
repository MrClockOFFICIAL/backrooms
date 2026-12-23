#!/usr/bin/env python3
"""The Abandoned Studio redesign (22 Dec), step 2: the blocks the five reference images (references/studio/) are built of, and better versions of the
old wall, floor and ceiling textures (same ids). Run after tools/make_studio.py, from the repository root:  python3 tools/make_studio2.py

Colours are read off the images by eye. Floors, walls and carpet have several versions of each texture that all meet at the edges, picked by the
game at random per block, so a big floor does not show a repeating pattern.
"""
import json

import numpy as np
from PIL import Image


R = "src/main/resources/assets/backrooms/"
B = R + "textures/block/"
N = 64
yy, xx = np.mgrid[0:N, 0:N]
EDGE = np.clip(np.minimum(np.minimum(xx, yy), np.minimum(N - 1 - xx, N - 1 - yy)) / 14, 0, 1)        # 0 at the edges, 1 inside
MADE = {}
rng = None


def seed(s):
    global rng
    rng = np.random.default_rng(s)


def save(a, n):
    a = np.clip(a, 0, 255).round().astype(np.uint8)
    Image.fromarray(a, "RGBA" if a.shape[2] == 4 else "RGB").save(B + n + ".png", optimize=True)


def flat(c):
    return np.zeros((N, N, 3)) + np.array(c, float)


def grain(amt):
    return ((rng.random((N, N)) - .5) * amt)[..., None]


def blotch(scale=14):
    """A soft, uneven patch that is nothing at the edges, so any two versions meet."""
    a = rng.normal(0, 1, (N // scale + 3, N // scale + 3))
    im = Image.fromarray(a.astype(np.float32)).resize((N, N), Image.BICUBIC)
    return (np.asarray(im) * EDGE)[..., None]


# ------------------------------------------------------------------------------------------------ walls
def wall(v, base=(231, 231, 228)):
    seed(100 + v)
    a = flat(base) + blotch(16) * 1.1 + blotch(7) * .5 + grain(2.6)
    if v == 3:                                                                                            # a hairline crack in the plaster, now and then
        x, y = 22.0, 12.0
        for _ in range(38):
            a[int(y) % N, int(x) % N] -= 26
            x += rng.normal(.25, .8)
            y += 1
    return a


def baseboard(a):
    """Image 03: a tall white board, a dark line under its ledge, a small foot."""
    a = a.copy()
    a[26:] = np.array((235, 235, 233)) + grain(2)[26:]
    a[24:26] = (246, 246, 244)
    a[26:29] = (214, 214, 212)
    a[38:40] = (58, 58, 58)
    a[40] = (205, 205, 203)
    a[57:59] = (196, 196, 194)
    a[59:] = (228, 228, 226)
    a[63] = (150, 148, 144)
    return a


def rail(a):
    a = a.copy()
    a[26:36] = np.array((238, 238, 236)) + grain(2)[26:36]
    a[25] = (248, 248, 246)
    a[36:38] = (186, 186, 184)
    a[38:40] = (216, 216, 214)
    return a


def cornice(a):
    a = a.copy()
    for y, c in ((0, 214), (1, 240), (5, 206), (6, 240), (13, 190), (14, 226), (15, 236), (22, 200), (23, 222)):
        a[y] = c
    for y0, y1, c0, c1 in ((2, 5, 244, 232), (7, 13, 242, 220), (16, 22, 238, 222)):
        for y in range(y0, y1):
            a[y] = c0 + (c1 - c0) * (y - y0) / (y1 - y0)
    return a


def wall_plain(v):
    """Image 01: grey-white, with faint upright stripes broken into short lengths."""
    seed(140 + v)
    a = flat((214, 213, 207)) + grain(2.4)
    for k in range(8):
        x = k * 8
        for part in range(4):
            a[part * 16:part * 16 + 15, x:x + 4] += (2.2 if (k + part) % 2 else -2.6)
            a[part * 16:part * 16 + 15, x] -= 2.6
    return a + blotch(16) * 1.6


# ------------------------------------------------------------------------------------------------ floors and ceilings
def boards(v, base, dark, contrast=1.0, knots=True, rows=8):
    """Boards along x. Each row's grain and shade are the same at both ends in every version; inside, versions differ in tone, knots and where a board ends."""
    h = N // rows
    a = flat(base)
    seed(7)                                                                                              # what all versions share
    tone = rng.normal(0, .035, rows)
    streak = np.stack([np.convolve(np.r_[r, r, r], np.ones(3) / 3, "same")[h:2 * h] for r in rng.normal(0, 1, (rows, h))])
    seed(200 + v)
    inner = np.clip(np.minimum(xx, N - 1 - xx) / 10, 0, 1)
    for r in range(rows):
        y0 = r * h
        t = np.full(N, tone[r])
        j0 = None
        if rng.random() < .16:                                                                            # a board ends inside this block and another begins
            j0 = int(rng.integers(10, N - 10))
            t[j0:] += rng.normal(0, .06) * inner[0, j0:]
        else:
            t += rng.normal(0, .03) * inner[0]
        s = streak[r][:, None] * .028 + np.stack([np.convolve(rng.normal(0, 1, N + 16), np.ones(17) / 17, "valid") for _ in range(h)]) * .16 * inner[:h]
        a[y0:y0 + h] *= (1 + (t[None, :] + s) * contrast)[..., None]
        if j0 is not None:
            a[y0:y0 + h, j0] = a[y0:y0 + h, j0] * .4 + np.array(dark) * .6
        if knots and rng.random() < .14:
            kx, ky = rng.integers(14, N - 14), y0 + rng.integers(2, h - 2)
            d = np.hypot((xx - kx) / 2.2, yy - ky)
            m = np.clip(1 - d / 2.3, 0, 1)
            m[:y0 + 1] = 0
            m[y0 + h:] = 0
            a = a * (1 - .5 * m[..., None]) + np.array(dark) * (.5 * m[..., None])
        a[y0] = a[y0] * .45 + np.array(dark) * .55                                                        # the seam between rows, a hair of light under it
        a[y0 + 1] *= 1.035
    return a + grain(3)


def carpet(v):
    """Images 01: brown-black, speckled."""
    seed(260 + v)
    a = flat((56, 49, 43)) + grain(10)
    n = rng.random((N, N))
    a[n < .10] -= 16
    a[n > .93] += 17
    a[n > .985] += 22
    return a + blotch(18) * 1.6


def tile(c, line, pits):
    seed(300 + int(c[0]))
    a = flat(c) + grain(3)
    n = rng.random((N, N))
    a[n < pits] -= 13
    a[(xx < 1) | (yy < 1) | (xx > N - 2) | (yy > N - 2)] = line
    e = ((xx == 1) | (yy == 1)) & (xx > 0) & (yy > 0)
    a[e] -= 12
    return a


def panel(c, soft):
    seed(330)
    a = flat(c) + grain(2)
    d = np.minimum(np.minimum(xx, yy), np.minimum(N - 1 - xx, N - 1 - yy))
    a[d < 5] *= (1 - soft * (5 - d[d < 5]) / 5)[:, None]
    a[d < 2] = (150, 152, 152)
    return a


# ------------------------------------------------------------------------------------------------ windows, niche, wall things
def red():
    seed(400)
    a = flat((196, 22, 16))
    a += (np.sin(yy / N * 2 * np.pi) * 8)[..., None] * np.array((1, .3, .3))
    return a + blotch(10) * np.array((13, 4, 3)) + grain(5) * np.array((1, .3, .3))


def dim():
    seed(401)
    a = flat((92, 90, 104))
    for k in range(8):                                                                                   # upright bars of slightly brighter nothing
        a[:, k * 8 + 2:k * 8 + 5] += 13
    return a + grain(3)


def white():
    seed(402)
    return flat((250, 250, 246)) + grain(2)


def niche(top):
    a = flat((168, 152, 128))
    if top:                                                                                              # dark above, a strip of light, falling away
        y = np.arange(N)
        lum = np.where(y < 20, .42, 1.0 + .5 * np.exp(-((y - 26) / 4.5) ** 2) - .0025 * (y - 26))
        a = a * lum[:, None, None]
        a[23:29] = (255, 250, 232)
    else:
        a = a * (0.905 - .0045 * np.arange(N))[:, None, None]
    seed(410 + top)
    return a + grain(3)


def vent():
    a = flat((176, 176, 174))
    for r in range(18, 46, 3):
        a[r, 6:30] = a[r, 34:58] = (52, 52, 52)
        a[r + 1, 6:30] = a[r + 1, 34:58] = (92, 92, 92)
    a[16:18, 4:60] = a[46:48, 4:60] = (206, 206, 204)
    return a


def control():
    a = np.zeros((N, N, 4))
    a[:] = (28, 34, 36, 74)
    m = ((xx + yy) % 64 > 40) & ((xx + yy) % 64 < 46)
    a[m] = (150, 158, 160, 60)
    return a


def capwood():
    seed(420)
    a = boards(1, (104, 68, 38), (52, 32, 18), rows=1, knots=False)
    a[0] = a[2]
    return a


# ------------------------------------------------------------------------------------------------ models
def w(path, obj):
    with open(path, "w") as fh:
        json.dump(obj, fh, indent=1)


def T(n):
    return "backrooms:block/" + n


def cube(name, title, imgs, emit=0):
    """A full cube with one or more versions of its texture; emit: how brightly its own face glows, whatever the light on it."""
    vs = []
    for k, a in enumerate(imgs):
        n = name if k == 0 else f"{name}_{k + 1}"
        save(a, n)
        w(R + f"models/block/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": T(n)}} if not emit else
          {"parent": "minecraft:block/block", "textures": {"all": T(n), "particle": T(n)}, "elements": [el(0, 0, 0, 16, 16, 16, "all", emit=emit)]})
        vs.append({"model": T(n)})
    w(R + f"blockstates/{name}.json", {"variants": {"": vs if len(vs) > 1 else vs[0]}})
    item(name, name, title)


def item(name, model, title):
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": T(model)}})
    MADE[name] = title


def el(x1, y1, z1, x2, y2, z2, tex, faces="north south east west up down", emit=0, uv=None):
    e = {"from": [x1, y1, z1], "to": [x2, y2, z2], "faces": {}}
    for f in faces.split():
        e["faces"][f] = {"texture": "#" + tex}
        if uv:
            e["faces"][f]["uv"] = uv
    if emit:
        e["light_emission"] = emit
        e["shade_direction_override"] = "up"
    return e


def model(name, tex, els, parent="minecraft:block/block"):
    w(R + f"models/block/{name}.json", {"parent": parent, "textures": dict({k: T(v) for k, v in tex.items()}, particle=T(next(iter(tex.values())))), "elements": els})


TURN = (("north", 0), ("east", 90), ("south", 180), ("west", 270))


def facing(name, title, extra=None):
    vs = {}
    for f, y in TURN:
        for k, m in (extra or {"": name}).items():
            vs[f"facing={f}" + ("," + k if k else "")] = dict({"model": T(m)}, **({"y": y} if y else {}))
    w(R + f"blockstates/{name}.json", {"variants": vs})
    item(name, next(iter((extra or {"": name}).values())), title)


def main():
    cube("studio_wall", "Studio Wall", [wall(0), wall(1), wall(2), wall(0), wall(1), wall(2), wall(3)])
    cube("studio_wall_base", "Studio Wall with Baseboard", [baseboard(wall(v)) for v in range(2)])
    cube("studio_wall_rail", "Studio Wall with Rail", [rail(wall(v)) for v in range(2)])
    cube("studio_wall_cornice", "Studio Wall with Moulding", [cornice(wall(v)) for v in range(2)])
    cube("studio_wall_plain", "Studio Office Wall", [wall_plain(v) for v in range(3)])
    cube("studio_floor", "Studio Floor", [boards(v, (172, 112, 62), (82, 48, 24), 1.15) for v in range(6)])
    cube("studio_floor_warm", "Studio Brown Floor", [boards(v + 10, (142, 104, 66), (66, 45, 27), 1.0, False) for v in range(6)])
    cube("studio_floor_pale", "Studio Pale Floor", [boards(v + 20, (212, 172, 134), (150, 112, 82), .7, False) for v in range(6)])
    cube("studio_carpet", "Studio Carpet", [carpet(v) for v in range(4)])
    cube("studio_ceiling", "Studio Ceiling", [tile((138, 139, 140), (104, 105, 106), .05)])
    cube("studio_tile_white", "Studio White Ceiling Tile", [tile((226, 225, 218), (170, 169, 164), .035)])
    cube("studio_tile_missing", "Missing Ceiling Tile", [flat((0, 0, 0))])
    cube("studio_light", "Studio Panel Light", [panel((253, 253, 249), .05)], 15)
    cube("studio_light_dim", "Studio Weak Panel Light", [panel((226, 226, 208), .16)], 13)
    cube("studio_light_off", "Studio Dead Panel Light", [panel((128, 129, 127), .12)])

    # partitions: a post and an arm to each side it joins
    save(capwood(), "studio_cap_wood")
    for n, title, cap in (("studio_partition", "Studio Partition", False), ("studio_partition_cap", "Studio Partition Top", True)):
        tex = {"a": "studio_wall", "c": "studio_cap_wood"}
        if cap:
            post = [el(5, 0, 5, 11, 6.5, 11, "a", "north south east west"), el(4.5, 6.5, 4.5, 11.5, 8, 11.5, "c")]
            arm = [el(5, 0, 0, 11, 6.5, 5, "a", "north east west"), el(4.5, 6.5, 0, 11.5, 8, 4.5, "c", "north east west up down")]
        else:
            post, arm = [el(5, 0, 5, 11, 16, 11, "a")], [el(5, 0, 0, 11, 16, 5, "a", "north east west up down")]
        model(n + "_post", tex, post)
        model(n + "_arm", tex, arm)
        model(n + "_item", tex, post + arm + [dict(e, **{"from": [e["from"][0], e["from"][1], 16 - e["to"][2]], "to": [e["to"][0], e["to"][1], 16 - e["from"][2]],
                                                        "faces": {("south" if f == "north" else f): v for f, v in e["faces"].items()}}) for e in arm])
        w(R + f"blockstates/{n}.json", {"multipart": [{"apply": {"model": T(n + "_post")}}] + [
            {"when": {f: "true"}, "apply": dict({"model": T(n + "_arm")}, **({"y": y} if y else {}))} for f, y in TURN]})
        item(n, n + "_item", title)

    # windows: a glowing pane set back in the wall, white bars in front of it (half a bar at each edge, so neighbours make whole ones)
    for k, a, emit, title in (("red", red(), 15, "Red Window"), ("dim", dim(), 11, "Dim Window"), ("white", white(), 15, "Bright Window")):
        n = "studio_window_" + k
        save(a, n)
        bars = [el(0, 0, 4, .8, 16, 6, "f"), el(15.2, 0, 4, 16, 16, 6, "f"), el(.8, 0, 4, 15.2, .8, 6, "f", "north up down"), el(.8, 15.2, 4, 15.2, 16, 6, "f", "north up down")]
        model(n, {"g": n, "f": "studio_wall"}, [el(0, 0, 6, 16, 16, 7, "g", "north", emit), el(0, 0, 7, 16, 16, 16, "f", "south east west up down")] + bars)
        facing(n, "Studio " + title)
    for n, top, title in (("studio_niche", 0, "Studio Lit Niche"), ("studio_niche_top", 1, "Studio Lit Niche Top")):
        save(niche(top), n)
        model(n, {"g": n, "f": "studio_wall"}, [el(0, 0, 13, 16, 16, 14, "g", "north", 13), el(0, 0, 14, 16, 16, 16, "f", "south east west up down")])
        facing(n, title)
    save(control(), "studio_glass_control")
    w(R + "models/block/studio_glass_control.json", {"parent": "minecraft:block/cube_all", "textures": {"all": T("studio_glass_control")}})
    w(R + "blockstates/studio_glass_control.json", {"variants": {"": {"model": T("studio_glass_control")}}})
    item("studio_glass_control", "studio_glass_control", "Control Room Glass")
    save(vent(), "studio_vent")
    model("studio_vent", {"v": "studio_vent"}, [el(1, 4, 15, 15, 12, 16, "v", "north east west up down")])
    facing("studio_vent", "Studio Wall Vent")
    # conduit, seen from the room (a north-facing front is looked at from the north, so the viewer's left is +x)
    save(flat((206, 206, 204)), "studio_conduit")
    c, H, V = {"p": "studio_conduit"}, lambda a, b: el(a, 7.4, 14.6, b, 8.6, 16, "p", "north east west up down"), lambda a, b: el(7.4, a, 14.6, 8.6, b, 16, "p", "north east west up down")
    runs = {"vertical": [V(0, 16)], "horizontal": [H(0, 16)], "up_left": [V(7.4, 16), H(8.6, 16)], "up_right": [V(7.4, 16), H(0, 7.4)], "down_left": [V(0, 8.6), H(8.6, 16)], "down_right": [V(0, 8.6), H(0, 7.4)]}
    for k, els in runs.items():
        model("studio_conduit_" + k, c, els)
    facing("studio_conduit", "Studio Conduit", {f"run={k}": "studio_conduit_" + k for k in runs})

    lang = json.load(open(R + "lang/en_us.json"))
    for n, t in MADE.items():
        lang["block.backrooms." + n] = t
    open(R + "lang/en_us.json", "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
    for p in ("wither_immune", "dragon_immune"):
        path = f"src/main/resources/data/minecraft/tags/block/{p}.json"
        d = json.load(open(path))
        d["values"] += ["backrooms:" + n for n in MADE if "backrooms:" + n not in d["values"]]
        open(path, "w").write(json.dumps(d, indent=1))
    print(len(MADE), "blocks:", " ".join(MADE))


main()
