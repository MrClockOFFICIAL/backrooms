#!/usr/bin/env python3
"""The blocks of the Poolrooms' six floors [23 Dec]. Run from the repository root:  python3 tools/make_pools5.py

Falling water that is a block (a column, its foam, its film), and the floors' own materials.
"""
import re
import json
import os

import numpy as np
from PIL import Image

R = "src/main/resources/assets/backrooms/"
T = R + "textures/block/pf/"
os.makedirs(T, exist_ok=True)
MADE = {}


def w(path, d):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    open(path, "w").write(json.dumps(d, indent=1))


def save(name, frames, time=2):
    """frames: (n, h, w, 4) floats 0..255; more than one makes an animated texture."""
    a = np.clip(np.concatenate(list(frames), 0), 0, 255).astype(np.uint8)
    Image.fromarray(a, "RGBA").save(T + name + ".png")
    if len(frames) > 1:
        w(T + name + ".png.mcmeta", {"animation": {"frametime": time, "interpolate": len(frames) < 12}})


def smooth(rng, h, wd, sy, sx):
    """Tiling noise, stretched sy by sx, 0..1."""
    f = np.fft.rfft2(rng.random((h, wd)))
    ky, kx = np.fft.fftfreq(h)[:, None] * h, np.fft.rfftfreq(wd)[None] * wd
    n = np.fft.irfft2(f * np.exp(-((ky * sy / h) ** 2 + (kx * sx / wd) ** 2) * 8), (h, wd))
    return (n - n.min()) / (n.max() - n.min())


def fall():
    rng = np.random.default_rng(5)
    n = 32
    a, b = smooth(rng, 32, 32, 9, 1.6), smooth(rng, 32, 32, 5, 1.1)
    fr = []
    for k in range(n):                                    # two layers of streaks, one falling twice as fast as the other
        v = 0.55 * np.roll(a, k, 0) + 0.45 * np.roll(b, 2 * k, 0)
        v = np.clip((v - 0.3) / 0.45, 0, 1)[..., None]
        c = np.array([112, 190, 196]) * (1 - v) + np.array([238, 250, 250]) * v
        fr.append(np.concatenate([c, 118 + 104 * v], -1))
    save("fall", fr, 1)
    fr = []
    p, q = smooth(rng, 32, 32, 3, 3), smooth(rng, 32, 32, 3, 3)
    for k in range(16):                                   # foam: patches that swap over, round and round
        t = 2 * np.pi * k / 16
        v = np.clip((0.5 + 0.5 * np.cos(t) * (p - 0.5) * 2 + 0.5 * np.sin(t) * (q - 0.5) * 2 - 0.32) / 0.4, 0, 1)[..., None]
        fr.append(np.concatenate([np.array([206, 232, 232]) * (1 - v) + 252 * v, 70 + 160 * v], -1))
    save("foam", fr, 3)
    side = lambda f: {"texture": "#t", "uv": [0, 0, 16, 16], "cullface": f}
    w(R + "models/block/pf_fall_column.json", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": {"t": "backrooms:block/pf/fall", "particle": "backrooms:block/pf/fall"},
      "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {f: side(f) for f in ("north", "south", "east", "west")}}]})
    for part, y, t in (("foam", 0.4, "foam"), ("film", 0.6, "fall")):
        w(R + f"models/block/pf_fall_{part}.json", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": {"t": "backrooms:block/pf/" + t, "particle": "backrooms:block/pf/" + t},
          "elements": [{"from": [0, 0, 0], "to": [16, y, 16], "faces": {"up": {"texture": "#t", "uv": [0, 0, 16, 16]}}}]})
    w(R + "blockstates/pf_fall.json", {"variants": {f"part={p}": {"model": "backrooms:block/pf_fall_" + p} for p in ("column", "foam", "film")}})
    w(R + "items/pf_fall.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/pf_fall_column"}})
    MADE["pf_fall"] = "Still Waterfall"



# ------------------------------------------------------------------------------------------------ materials
def noise(seed, cells, n=64):
    return (smooth(np.random.default_rng(seed), n, n, n / cells / 4, n / cells / 4) - 0.5) * 2


def tiles(base, grout, per=8, jitter=4.0, seed=0, stain=0.0, shades=None, n=64, crack=0):
    """Square glazed tile with one-pixel grout; shades: other colours some of the tiles are."""
    r = np.random.default_rng(seed)
    t = n // per
    yy, xx = np.mgrid[0:n, 0:n]
    ti, tj = yy // t, xx // t
    pal = np.array([base] + list(shades or []), float)
    col = pal[r.integers(0, len(pal), (per, per))] * (1 + r.normal(0, jitter / 255, (per, per)))[..., None]
    img = col[ti, tj]
    fy, fx = (yy % t) / t, (xx % t) / t
    img = img * (1 + 0.05 * np.exp(-(((fx - .3) / .5) ** 2 + ((fy - .3) / .5) ** 2)))[..., None]
    img[((yy % t) == 0) | ((xx % t) == 0)] = grout
    if stain:
        img = img * (1 - stain * np.clip(noise(seed + 1, 4), 0, 1))[..., None]
    for k in range(crack):
        x, y, a = r.random() * n, r.random() * n, r.random() * 6.28
        for _ in range(44):
            a += r.normal(0, .35)
            x, y = (x + np.cos(a)) % n, (y + np.sin(a)) % n
            img[int(y), int(x)] *= 0.55
    return img * (1 + noise(seed + 2, 16) * 0.012)[..., None]


def item(n):
    w(R + f"items/{n}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/{n}"}})


def cube(name, title, img, emissive=False):
    save(name[3:], [np.concatenate([img, np.full(img.shape[:2] + (1,), 255.0)], -1)])
    w(R + f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "backrooms:block/pf/" + name[3:]}})
    w(R + f"blockstates/{name}.json", {"variants": {"": {"model": "backrooms:block/" + name}}})
    item(name)
    MADE[name] = title


def stairs_slab(name, title):
    tex = "backrooms:block/pf/" + name[3:]
    t = {"bottom": tex, "side": tex, "top": tex}
    for suffix, parent in (("stairs", "stairs"), ("stairs_inner", "inner_stairs"), ("stairs_outer", "outer_stairs"), ("slab", "slab"), ("slab_top", "slab_top")):
        w(R + f"models/block/{name}_{suffix}.json", {"parent": "minecraft:block/" + parent, "textures": t})
    src = json.load(open(R + "blockstates/pool_tile_stairs.json"))
    w(R + f"blockstates/{name}_stairs.json", json.loads(json.dumps(src).replace("pool_tile_stairs", name + "_stairs")))
    w(R + f"blockstates/{name}_slab.json", {"variants": {"type=bottom": {"model": f"backrooms:block/{name}_slab"}, "type=double": {"model": f"backrooms:block/{name}"}, "type=top": {"model": f"backrooms:block/{name}_slab_top"}}})
    for q, u in (("stairs", "Stairs"), ("slab", "Slab")):
        item(f"{name}_{q}")
        MADE[f"{name}_{q}"] = f"{title} {u}"


def materials():
    n = 64
    yy, xx = np.mgrid[0:n, 0:n]
    # the floors' own: plaster and blue mosaic (picture 2), teal tile (picture 1), tile gone nearly black
    pl = np.array([214, 200, 178.0]) * (1 + noise(20, 10) * 0.05 + noise(21, 22) * 0.05)[..., None]
    for name, title, img in (("pf_plaster", "Rough Plaster", pl),
                             ("pf_mosaic", "Blue Mosaic Tile", tiles((44, 120, 140), (120, 160, 156), 8, 9, 22, shades=[(32, 102, 132), (58, 142, 150), (38, 112, 122), (30, 88, 122)])),
                             ("pf_teal", "Teal Pool Tile", tiles((62, 128, 138), (38, 88, 98), 8, 5, 23, stain=.1)),
                             ("pf_deep", "Black Pool Tile", tiles((30, 46, 58), (16, 26, 34), 8, 7, 24, stain=.2))):
        cube(name, title, img)
        stairs_slab(name, title)
    # what single areas are made of
    c = np.zeros((n, n, 3)) + (112, 30, 38)                                 # a hotel's carpet: gold rings and diamonds on dark red
    d1 = np.abs(((xx + 16) % 32) - 16) + np.abs(((yy + 16) % 32) - 16)
    d2 = np.hypot((xx % 32) - 16, (yy % 32) - 16)
    c[(d1 > 13) & (d1 < 16)] = (176, 134, 66)
    c[(d2 > 5) & (d2 < 7.5)] = (190, 150, 84)
    c[d2 < 2.5] = (40, 58, 84)
    cube("pf_carpet", "Hotel Carpet", c * (1 + np.random.default_rng(3).normal(0, .06, (n, n)))[..., None])

    def boards(col, grout, wd, along, seed):
        r = np.random.default_rng(seed)
        a, b = (yy, xx) if along else (xx, yy)
        k = a // wd
        off = r.integers(0, n, n // wd + 1)[k]
        end = ((b + off) % 32) == 0
        im = np.array(col, float) * (1 + r.normal(0, .07, n // wd + 1)[k] + 0.05 * np.sin((b + off) * .7 + 5 * noise(seed, 5)) * np.random.default_rng(seed + 1).random((n, n)))[..., None]
        im[(a % wd == 0) | end] = grout
        return im
    q = ((xx // 16) + (yy // 16)) % 2 == 0
    cube("pf_parquet", "Parquet", np.where(q[..., None], boards((150, 100, 58), (96, 60, 34), 4, True, 5), boards((142, 94, 54), (92, 58, 32), 4, False, 6)))
    cube("pf_gym", "Gym Floor", boards((206, 160, 100), (176, 130, 78), 8, True, 7))
    cube("pf_gym_line", "Gym Floor Line", boards((176, 48, 42), (150, 40, 36), 8, True, 7))
    cube("pf_sauna", "Sauna Boards", boards((190, 138, 84), (120, 80, 46), 8, True, 8))
    cube("pf_first", "The Oldest Tile", tiles((116, 122, 108), (60, 62, 52), 4, 14, 9, stain=.35, crack=4))
    cube("pf_frost", "Frosted Tile", tiles((206, 226, 238), (170, 198, 216), 8, 3, 10) * .8 + 51 * (1 + noise(11, 9) * .15)[..., None])
    for k, (nm, t, col, g) in enumerate((("red", "Red Mosaic Tile", (172, 52, 44), (208, 196, 176)), ("yellow", "Yellow Mosaic Tile", (222, 172, 62), (214, 204, 180)), ("navy", "Navy Mosaic Tile", (30, 50, 104), (150, 160, 170)),
                                         ("white", "White Mosaic Tile", (232, 232, 222), (190, 190, 180)), ("black", "Black Mosaic Tile", (34, 36, 40), (120, 122, 122)), ("orange", "Orange Mosaic Tile", (214, 112, 50), (212, 200, 180)))):
        cube("pf_" + nm, t, tiles(col, g, 16, 14, 30 + k))
    # painted sky: one flat blue nearly everywhere, and here and there a soft cloud that is gone before the block's edge, so that no pattern shows
    blue, q = np.array([138, 190, 226.0]), np.clip(1 - np.hypot((xx - 31.5) / 30, (yy - 31.5) / 24), 0, 1)
    cube("pf_sky", "Painted Sky", np.zeros((n, n, 3)) + blue)
    for k in range(3):
        puff = np.clip(q * 1.5, 0, 1) ** 1.3 * np.clip(0.55 + noise(40 + k, 5) * 0.9, 0, 1) * 0.6
        save(f"sky_{k}", [np.concatenate([blue + (np.array([246, 248, 248.0]) - blue) * puff[..., None], np.full((n, n, 1), 255.0)], -1)])
        w(R + f"models/block/pf_sky_{k}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/pf/sky_{k}"}})
    w(R + "blockstates/pf_sky.json", {"variants": {"": [{"model": "backrooms:block/pf_sky", "weight": 26}] + [{"model": f"backrooms:block/pf_sky_{k}"} for k in range(3)]}})
    st = np.zeros((n, n, 3)) + (12, 16, 30)
    r = np.random.default_rng(42)
    for _ in range(9):
        y, x = r.integers(1, n - 1, 2)
        st[y, x] = 255
        for a, b in ((0, 1), (1, 0), (0, -1), (-1, 0)):
            st[y + a, x + b] = np.maximum(st[y + a, x + b], (90, 110, 150))
    cube("pf_stars", "Ceiling of Little Lights", st)



# ------------------------------------------------------------------------------------------------ the lift
def mark(d, k, x, y, r, c, w=3):
    """One of the eight marks that stand for floors: a sun, a circle, a square, a wave, two bars, a drop, an eye, a spiral."""
    if k == 0:
        d.ellipse((x - r * .5, y - r * .5, x + r * .5, y + r * .5), outline=c, width=w)
        for a in range(8):
            d.line((x + r * .68 * np.cos(a * np.pi / 4), y + r * .68 * np.sin(a * np.pi / 4), x + r * np.cos(a * np.pi / 4), y + r * np.sin(a * np.pi / 4)), fill=c, width=w)
    elif k == 1:
        d.ellipse((x - r * .8, y - r * .8, x + r * .8, y + r * .8), outline=c, width=w)
    elif k == 2:
        d.rectangle((x - r * .75, y - r * .75, x + r * .75, y + r * .75), outline=c, width=w)
    elif k == 3:
        for q in (-.4, .4):
            d.line([(x + r * t, y + r * (q + .25 * np.sin(t * 2 * np.pi))) for t in np.linspace(-1, 1, 30)], fill=c, width=w)
    elif k == 4:
        for q in (-.4, .4):
            d.line((x + r * q, y - r * .8, x + r * q, y + r * .8), fill=c, width=w)
    elif k == 5:
        d.polygon([(x, y - r)] + [(x + r * .62 * np.cos(t), y + r * .3 + r * .62 * np.sin(t)) for t in np.linspace(-.5, np.pi + .5, 20)], outline=c, width=w)
    elif k == 6:
        d.line([(x + r * t, y - r * .55 * np.cos(t * np.pi / 2)) for t in np.linspace(-1, 1, 24)], fill=c, width=w)
        d.line([(x + r * t, y + r * .55 * np.cos(t * np.pi / 2)) for t in np.linspace(-1, 1, 24)], fill=c, width=w)
        d.ellipse((x - r * .25, y - r * .25, x + r * .25, y + r * .25), fill=c)
    else:
        d.line([(x + r * t / 14 * np.cos(t), y + r * t / 14 * np.sin(t)) for t in np.linspace(0, 13.5, 60)], fill=c, width=w)


def plate(name, x, y0, y1, thick, tex, glow=False):
    """A thin plate on a wall, its front to the north."""
    e = {"from": [x, y0, 16 - thick], "to": [16 - x, y1, 16], "faces": {q: {"texture": "#s", "uv": [0, 0, 2, 2]} for q in ("up", "down", "east", "west")}}
    e["faces"]["north"] = {"texture": "#f", "uv": [0, 0, 16, 16]}
    w(R + f"models/block/{name}.json", {"textures": {"f": "backrooms:block/pf/" + tex, "s": "backrooms:block/pf/steel", "particle": "backrooms:block/pf/steel"}, "elements": [e]})


def lift():
    from PIL import ImageDraw
    n = 64
    yy, xx = np.mgrid[0:n, 0:n]
    r = np.random.default_rng(50)
    st = np.array([150, 156, 158.0]) * (1 + r.normal(0, .035, (n, 1)) + noise(51, 6) * .03)[..., None]                # brushed steel, brushed along
    seam = st.copy()
    seam[:, 0] *= .55
    seam[0] *= .8
    cube("pf_steel", "Brushed Steel", seam)

    def drawn(size, bg, fn):
        im = Image.new("RGB", (size[0] * 4, size[1] * 4), bg)
        fn(ImageDraw.Draw(im), size[0] * 4, size[1] * 4)
        a = np.asarray(im.resize(size, Image.LANCZOS), float)
        return np.concatenate([a, np.full(a.shape[:2] + (1,), 255.0)], -1)

    def panel(d, W, H):
        d.rectangle((0, 0, W - 1, H - 1), outline=(96, 100, 104), width=6)
        for k in range(8):
            x, y = W * (.28 + .44 * (k % 2)), H * (.125 + .25 * (k // 2))
            q = H * .092
            d.ellipse((x - q, y - q, x + q, y + q), fill=(246, 240, 214), outline=(70, 74, 78), width=5)
            mark(d, k, x, y, q * .62, (60, 58, 52), 5)
    save("lift_panel", [drawn((48, 76), (168, 174, 176), panel)])
    plate("pf_lift_panel", 3, 0, 16, 1, "lift_panel")
    for k in range(9):
        def sign(d, W, H, k=k):
            d.rectangle((0, 0, W - 1, H - 1), outline=(90, 94, 98), width=8)
            if k < 8:
                mark(d, k, W / 2, H / 2, H * .34, (255, 196, 92), 9)
            else:                                                   # stuck between two
                mark(d, 3, W / 2, H * .06, H * .34, (255, 196, 92), 9)
                mark(d, 6, W / 2, H * .98, H * .34, (255, 196, 92), 9)
                d.rectangle((0, 0, W - 1, H - 1), outline=(90, 94, 98), width=8)
        save(f"lift_sign_{k}", [drawn((50, 40), (22, 20, 18), sign)])
        plate(f"pf_lift_sign_{k}", 3, 4, 12, 1, f"lift_sign_{k}")

    def button(d, W, H):
        d.rectangle((0, 0, W - 1, H - 1), outline=(96, 100, 104), width=5)
        d.ellipse((W * .2, H * .3, W * .8, H * .7), fill=(255, 226, 150), outline=(80, 84, 88), width=5)
    save("lift_button", [drawn((24, 48), (168, 174, 176), button)])
    plate("pf_lift_button", 6, 4, 12, 1, "lift_button")
    turn = {"north": 0, "east": 90, "south": 180, "west": 270}
    w(R + "blockstates/pf_lift_panel.json", {"variants": {"facing=" + f: {"model": "backrooms:block/pf_lift_panel", "y": a} for f, a in turn.items()}})
    w(R + "blockstates/pf_lift_button.json", {"variants": {"facing=" + f: {"model": "backrooms:block/pf_lift_button", "y": a} for f, a in turn.items()}})
    w(R + "blockstates/pf_lift_sign.json", {"variants": {f"facing={f},mark={k}": {"model": f"backrooms:block/pf_lift_sign_{k}", "y": a} for f, a in turn.items() for k in range(9)}})
    for q, t in (("lift_panel", "Lift Panel"), ("lift_button", "Lift Button")):
        item("pf_" + q)
        MADE["pf_" + q] = t
    w(R + "items/pf_lift_sign.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/pf_lift_sign_0"}})
    MADE["pf_lift_sign"] = "Lift Indicator"
    # its doors: a steel leaf, with a narrow window
    top = seam.copy()
    top[2:-2, 2:4] *= .8
    top[2:-2, -4:-2] *= .8
    top[16:58, 28:36] = (196, 206, 196)
    top[16:58, 28] = top[16:58, 35] = top[16, 28:36] = top[57, 28:36] = (70, 74, 78)
    bot = seam.copy()
    bot[2:-2, 2:4] *= .8
    bot[2:-2, -4:-2] *= .8
    bot[44:, 4:-4] *= .86
    for q, im in (("lift_door_top", top), ("lift_door_bottom", bot)):
        save(q, [np.concatenate([im, np.full((n, n, 1), 255.0)], -1)])
    src = json.dumps(json.load(open(R + "blockstates/po_door.json")))
    w(R + "blockstates/pf_lift_door.json", json.loads(src.replace("block/po_door_", "block/pf_lift_door_")))
    for h in ("bottom", "top"):
        for g in ("left", "right"):
            for o in ("", "_open"):
                w(R + f"models/block/pf_lift_door_{h}_{g}{o}.json", {"parent": f"minecraft:block/door_{h}_{g}{o}", "textures": {"bottom": "backrooms:block/pf/lift_door_bottom", "top": "backrooms:block/pf/lift_door_top"}})
    w(R + "models/item/pf_lift_door.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "backrooms:block/pf/lift_door_top"}})
    w(R + "items/pf_lift_door.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/pf_lift_door"}})
    MADE["pf_lift_door"] = "Lift Door"



# ------------------------------------------------------------------------------------------------ the atriums' own
TURN = {"north": 0, "east": 90, "south": 180, "west": 270}


def atriums():
    n = 64
    rgb = lambda im: np.concatenate([im, np.full((n, n, 1), 255.0)], -1)
    # the board: white, a rough blue strip down the middle; it points north
    b = np.array([236, 238, 234.0]) * (1 + noise(70, 9) * .02)[..., None]
    b[:, 12:52] = np.array([92, 150, 172.0]) * (1 + np.random.default_rng(71).normal(0, .06, (n, 40)))[..., None]
    save("board", [rgb(b)])
    for half, name in (("base", False), ("tip", True)):
        for bent in (False, True):
            y = 10 if bent and name else 13
            faces = {q: {"texture": "#t", "uv": [0, 0, 16, 16] if q in ("up", "down") else [0, 0, 16, 1]} for q in ("up", "down", "north", "south", "east", "west")}
            el = [{"from": [2, y, 0], "to": [14, y + 3, 16], "faces": faces}]
            if not name:
                el.append({"from": [3, 6, 8], "to": [13, 13, 12], "faces": {q: {"texture": "#s", "uv": [0, 0, 10, 7]} for q in faces}})
            w(R + f"models/block/pf_board_{half}{'_bent' if bent else ''}.json", {"parent": "minecraft:block/block", "textures": {"t": "backrooms:block/pf/board", "s": "backrooms:block/pf/steel", "particle": "backrooms:block/pf/board"}, "elements": el})
    w(R + "blockstates/pf_board.json", {"variants": {f"bent={str(b).lower()},facing={f},tip={str(t).lower()}": {"model": f"backrooms:block/pf_board_{'tip' if t else 'base'}{'_bent' if b else ''}", "y": a} for f, a in TURN.items() for t in (False, True) for b in (False, True)}})
    item("pf_board_base")
    w(R + "items/pf_board.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/pf_board_base"}})
    MADE["pf_board"] = "Diving Board"
    base = np.asarray(Image.open(R + "textures/block/pf/white.png").convert("RGB"), float)[:n, :n].copy()
    yy, xx = np.mgrid[0:n, 0:n]
    q = np.hypot(xx - 31.5, yy - 31.5)
    base[q < 15] = (150, 158, 162)
    base[q < 13] = (188, 196, 198)
    for a in range(6):
        base[np.hypot(xx - 31.5 - 8 * np.cos(a * np.pi / 3), yy - 31.5 - 8 * np.sin(a * np.pi / 3)) < 2.2] = (30, 40, 46)
    base[q < 3] = (30, 40, 46)
    cube("pf_spout", "Splash Pad Nozzle", base)
    # the river: streaks that run north
    fr = []
    p, q = smooth(np.random.default_rng(72), 32, 32, 5, 1.6), smooth(np.random.default_rng(73), 32, 32, 3, 2.4)
    for k in range(32):
        v = np.clip((.6 * np.roll(p, -k, 0) + .4 * np.roll(q, -2 * k, 0) - .36) / .4, 0, 1)[..., None]
        fr.append(np.concatenate([np.array([74, 164, 178]) * (1 - v) + np.array([214, 244, 244]) * v, 150 + 70 * v], -1))
    save("river", fr, 1)
    w(R + "models/block/pf_river.json", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": {"t": "backrooms:block/pf/river", "particle": "backrooms:block/pf/river"},
      "elements": [{"from": [0, 0, 0], "to": [16, 12, 16], "faces": {**{"up": {"texture": "#t", "uv": [0, 0, 16, 16]}}, **{f: {"texture": "#t", "uv": [0, 0, 16, 12], "cullface": f} for f in TURN}}}]})
    w(R + "blockstates/pf_river.json", {"variants": {"facing=" + f: {"model": "backrooms:block/pf_river", "y": a} for f, a in TURN.items()}})
    w(R + "items/pf_river.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/pf_river"}})
    MADE["pf_river"] = "Lazy River"
    # the escalator's steps: ridged along the way they go, a yellow line at their edges
    yy, xx = np.mgrid[0:n, 0:n]
    e = np.where((xx % 4 < 2)[..., None], np.array([122, 126, 128.0]), np.array([74, 78, 80.0])) * (1 + noise(74, 8) * .05)[..., None]
    e[:3] = e[-3:] = (196, 168, 66)
    save("escalator", [rgb(e)])
    for part in ("", "_inner", "_outer"):
        w(R + f"models/block/pf_escalator{part}.json", {"parent": "minecraft:block/" + {"": "stairs", "_inner": "inner_stairs", "_outer": "outer_stairs"}[part], "textures": {k: "backrooms:block/pf/escalator" for k in ("top", "bottom", "side")}})
    src = json.dumps(json.load(open(R + "blockstates/pf_plaster_stairs.json")))
    w(R + "blockstates/pf_escalator.json", json.loads(re.sub(r"backrooms:block/pf_plaster_stairs(_inner|_outer)?", lambda m: "backrooms:block/pf_escalator" + (m.group(1) or ""), src)))
    item("pf_escalator")
    MADE["pf_escalator"] = "Stopped Escalator"
    # its rubber handrail, dusty, over a steel side; it rises to the north
    r = np.array([44, 43, 41.0]) * (1 + noise(75, 7) * .08)[..., None] + np.clip(noise(76, 5), 0, 1)[..., None] * 34
    save("rubber", [rgb(r)])
    all6 = lambda t: {q: {"texture": t, "uv": [0, 0, 4, 4]} for q in ("up", "down", "north", "south", "east", "west")}
    el = [{"from": [7, 0, 16 - 4 * (k + 1)], "to": [9, 4 * k + 2, 16 - 4 * k], "faces": all6("#s")} for k in range(4)]
    el.append({"from": [5.5, 6.5, -3.3], "to": [10.5, 9.5, 19.3], "faces": all6("#t"), "rotation": {"origin": [8, 8, 8], "axis": "x", "angle": 45}})
    w(R + "models/block/pf_handrail.json", {"parent": "minecraft:block/block", "textures": {"t": "backrooms:block/pf/rubber", "s": "backrooms:block/pf/steel", "particle": "backrooms:block/pf/rubber"}, "elements": el})
    w(R + "blockstates/pf_handrail.json", {"variants": {"facing=" + f: {"model": "backrooms:block/pf_handrail", "y": a} for f, a in TURN.items()}})
    w(R + "items/pf_handrail.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/pf_handrail"}})
    MADE["pf_handrail"] = "Escalator Handrail"


def main():
    fall()
    materials()
    lift()
    atriums()
    lang = json.load(open(R + "lang/en_us.json"))
    for n, t in MADE.items():
        lang["block.backrooms." + n] = t
    open(R + "lang/en_us.json", "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
    for p in ("wither_immune", "dragon_immune"):
        path = f"src/main/resources/data/minecraft/tags/block/{p}.json"
        d = json.load(open(path))
        d["values"] += ["backrooms:" + n for n in MADE if "backrooms:" + n not in d["values"]]
        open(path, "w").write(json.dumps(d, indent=1))
    print(len(MADE), "blocks")


if __name__ == "__main__":
    main()
