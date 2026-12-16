#!/usr/bin/env python3
"""The Geek Bars: fourteen flavours of 3D disposable vape, each a body model plus a live screen. The screen is two overlay models chosen by the
item's custom_model_data floats: [0] puffs left (0..10 segments) and [1] battery (0..4 bars). tools/make_nirvana.py makes the names and recipes;
src NirvanaItems keeps the floats in step with the item's hits and charge. All art is drawn here (nothing from any other mod).

    python3 tools/make_geek_bars.py
"""
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from modelkit import Sheet, box, fill, grain, soft_noise, shade_edges, grid, w, R

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
FLAVS = [("pulse_x_watermelon_ice", (255, 90, 110), "pulse_x"), ("pulse_blue_razz_ice", (70, 120, 255), "pulse"), ("pulse_juicy_peach_ice", (255, 170, 110), "pulse"),
         ("pulse_white_gummy_ice", (235, 235, 245), "pulse"), ("pulse_miami_mint", (110, 230, 200), "pulse"), ("pulse_strawberry_banana", (255, 120, 150), "pulse"),
         ("pulse_tropical_rainbow_blast", (255, 190, 60), "pulse"), ("pulse_fcuking_fab", (255, 60, 200), "pulse"), ("pulse_sour_apple_ice", (140, 220, 60), "pulse"),
         ("pulse_pink_lemonade", (255, 160, 200), "pulse"), ("pulse_meta_moon", (150, 110, 255), "pulse"), ("lemon_hubba", (255, 230, 70), "hubba"),
         ("blue_razz_hubba", (60, 100, 240), "hubba"), ("strawberry_watermelon_hubba", (255, 80, 100), "hubba")]
# width, height of the body, depth, in sixteenths
SHAPES = {"hubba": (5.0, 11.0, 3.0), "pulse": (6.0, 12.0, 3.4), "pulse_x": (6.6, 12.8, 3.8)}
FACES = ["north", "south", "east", "west", "up", "down"]
DEF, IM = R + "items/", R + "models/item/"

DISPLAY = {
    "gui": {"rotation": [-15, -35, 0], "translation": [0, 0, 0], "scale": [1.05, 1.05, 1.05]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.55, 0.55, 0.55]},
    "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [1.0, 1.0, 1.0]},
    "thirdperson_righthand": {"rotation": [0, 90, 20], "translation": [0, 2.5, 1], "scale": [0.45, 0.45, 0.45]},
    "thirdperson_lefthand": {"rotation": [0, -90, -20], "translation": [0, 2.5, 1], "scale": [0.45, 0.45, 0.45]},
    "firstperson_righthand": {"rotation": [0, -20, 10], "translation": [-1, 4, 1], "scale": [0.55, 0.55, 0.55]},
    "firstperson_lefthand": {"rotation": [0, 20, -10], "translation": [-1, 4, 1], "scale": [0.55, 0.55, 0.55]},
}


def put(name, sheet, elements):
    w(IM + f"{name}.json", {"textures": {"t": "backrooms:item/" + sheet.name, "particle": "backrooms:item/" + sheet.name},
                            "elements": elements, "display": DISPLAY, "gui_light": "front"})
    return {"type": "minecraft:model", "model": f"backrooms:item/{name}"}


def all_faces(r):
    return {f: r for f in FACES}


def mix(c, d, t):
    return tuple(int(c[i] * (1 - t) + d[i] * t) for i in range(3))


# ------------------------------------------------------------------ the shared screen sheet (lit and dark segments)
def screen_sheet():
    S = Sheet("geek_screen", kind="item", grid=2, px=16)

    def flat(rgb, amt=6):
        def f(fr, rng, p):
            a = fill(rgb, p)
            a[..., :3] += grain(rng, amt, p)
            return a
        return f
    cells = {"on": S.cell("on", flat((120, 255, 170), 8)), "off": S.cell("off", flat((24, 40, 34), 3)),
             "bat_on": S.cell("bat_on", flat((255, 250, 235), 5)), "bat_off": S.cell("bat_off", flat((34, 36, 40), 3))}
    S.save()
    return S, cells


# ------------------------------------------------------------------ one flavour's sheet
def flavour_sheet(fid, col, shape):
    S = Sheet("geek_" + fid, kind="item", grid=4, px=32)
    dark = mix(col, (0, 0, 0), 0.55)
    light = mix(col, (255, 255, 255), 0.4)

    def front(f, rng, p):
        a = fill(col, p)
        y, x = grid(p)
        t = (y / p)[..., None]
        a[..., :3] = a[..., :3] * (1 - 0.45 * t) + np.array(light) * 0.0
        a[..., :3] += grain(rng, 6, p)
        sw = np.sin((x + y * 0.6) / p * 6.0)                                   # a soft wave across the label
        a[..., :3] *= (1 + 0.08 * sw)[..., None]
        a[(y > p * 0.18) & (y < p * 0.26) & (x > p * 0.12) & (x < p * 0.88), :3] = (250, 250, 250)         # the brand strip
        a[(y > p * 0.82) & (y < p * 0.9) & (x > p * 0.2) & (x < p * 0.8), :3] = light                       # flavour strip
        return shade_edges(a, 0.2, p)
    fr = S.cell("front", front)

    def back(f, rng, p):
        a = fill(mix(col, (30, 30, 34), 0.5), p)
        a[..., :3] += grain(rng, 6, p)
        y, x = grid(p)
        a[(y % 6 == 2) & (x > p * 0.2) & (x < p * 0.8), :3] = (225, 225, 225)                                # small print
        return shade_edges(a, 0.2, p)
    bk = S.cell("back", back)

    def side(f, rng, p):
        a = fill(mix(col, (0, 0, 0), 0.28), p)
        a[..., :3] += grain(rng, 6, p)
        return shade_edges(a, 0.22, p)
    sd = S.cell("side", side)

    def cap(f, rng, p):
        a = fill((226, 230, 234), p)
        a[..., :3] += grain(rng, 8, p)
        return shade_edges(a, 0.2, p)
    cp = S.cell("cap", cap)

    def dark_c(f, rng, p):
        a = fill((22, 26, 30), p)
        a[..., :3] += grain(rng, 4, p)
        return a
    dk = S.cell("dark", dark_c)

    def hole(f, rng, p):
        a = fill((226, 230, 234), p)
        y, x = grid(p)
        a[np.hypot(x - p / 2, y - p / 2) < p * 0.28, :3] = (30, 32, 36)
        return a
    ho = S.cell("hole", hole)
    S.save()
    return S, dict(front=fr, back=bk, side=sd, cap=cp, dark=dk, hole=ho)


def body(fid, col, shape, C):
    wd, h, dp = SHAPES[shape]
    x0, x1 = 8 - wd / 2, 8 + wd / 2
    z0, z1 = 8 - dp / 2, 8 + dp / 2
    y0 = 1.5
    y1 = y0 + h
    els = []
    # the body, with the label front (south) and a plain back (north)
    els.append(box((x0, y0, z0), (x1, y1, z1), {"south": C["front"], "north": C["back"], "east": C["side"], "west": C["side"], "up": C["cap"], "down": C["cap"]}))
    # the rounded look: a slimmer ridge on each side and a rim at top and bottom
    els.append(box((x0 + 0.3, y0 - 0.5, z0 + 0.3), (x1 - 0.3, y0, z1 - 0.3), {f: C["cap"] for f in FACES}))
    els.append(box((x0 + 0.3, y1, z0 + 0.3), (x1 - 0.3, y1 + 0.6, z1 - 0.3), {f: C["cap"] for f in FACES}))
    # the mouthpiece
    mw, md = wd * 0.52, dp * 0.55
    els.append(box((8 - mw / 2, y1 + 0.6, 8 - md / 2), (8 + mw / 2, y1 + 2.0, 8 + md / 2), {"south": C["cap"], "north": C["cap"], "east": C["cap"], "west": C["cap"], "up": C["hole"], "down": C["cap"]}))
    # the screen's glass: a dark panel on the front
    sx0, sx1 = x0 + 0.7, x1 - 0.7
    sy0, sy1 = y0 + h * 0.42, y0 + h * 0.74
    els.append(box((sx0, sy0, z1), (sx1, sy1, z1 + 0.06), {"south": C["dark"], "up": C["dark"], "down": C["dark"], "east": C["dark"], "west": C["dark"]}))
    return els, (sx0, sx1, sy0, sy1, z1 + 0.06)


def juice(N, geom, cells):
    sx0, sx1, sy0, sy1, zf = geom
    els = []
    n = 10
    wid = (sx1 - sx0 - 0.6)
    seg = wid / n
    for i in range(n):
        c = cells["on"] if i < N else cells["off"]
        x = sx0 + 0.3 + i * seg
        els.append(box((x + 0.05, sy1 - 1.5, zf), (x + seg - 0.05, sy1 - 0.4, zf + 0.04), {"south": c}, shade=False, light=6 if i < N else 0))
    return els


def battery(N, geom, cells):
    sx0, sx1, sy0, sy1, zf = geom
    els = []
    cx = (sx0 + sx1) / 2
    bw = min(3.4, (sx1 - sx0) - 1.0)
    bx0 = cx - bw / 2
    els.append(box((bx0, sy0 + 0.45, zf), (bx0 + bw, sy0 + 0.55, zf + 0.04), {"south": cells["bat_on"]}, shade=False))
    els.append(box((bx0, sy0 + 1.35, zf), (bx0 + bw, sy0 + 1.45, zf + 0.04), {"south": cells["bat_on"]}, shade=False))
    els.append(box((bx0, sy0 + 0.45, zf), (bx0 + 0.1, sy0 + 1.45, zf + 0.04), {"south": cells["bat_on"]}, shade=False))
    els.append(box((bx0 + bw - 0.1, sy0 + 0.45, zf), (bx0 + bw, sy0 + 1.45, zf + 0.04), {"south": cells["bat_on"]}, shade=False))
    cell_w = (bw - 0.6) / 4
    for i in range(4):
        c = cells["bat_on"] if i < N else cells["bat_off"]
        els.append(box((bx0 + 0.3 + i * cell_w + 0.05, sy0 + 0.6, zf), (bx0 + 0.3 + (i + 1) * cell_w - 0.05, sy0 + 1.3, zf + 0.04), {"south": c}, shade=False, light=4 if i < N else 0))
    return els


def main():
    SC, cells = screen_sheet()
    # screen overlays are the same for every body; they depend on the shape's geometry, so one set per shape
    geoms = {}
    for sh in SHAPES:
        wd, h, dp = SHAPES[sh]
        x0, x1 = 8 - wd / 2, 8 + wd / 2
        y0 = 1.5
        geoms[sh] = (x0 + 0.7, x1 - 0.7, y0 + h * 0.42, y0 + h * 0.74, 8 + dp / 2 + 0.06)
        for n in range(11):
            put(f"geek_juice_{sh}_{n}", SC, juice(n, geoms[sh], cells))
        for n in range(5):
            put(f"geek_battery_{sh}_{n}", SC, battery(n, geoms[sh], cells))
    for fid, col, sh in FLAVS:
        S, C = flavour_sheet(fid, col, sh)
        els, geom = body(fid, col, sh, C)
        put(f"geek_bar_{fid}", S, els)
        dispatch = lambda idx, prefix, top: {"type": "minecraft:range_dispatch", "property": "minecraft:custom_model_data", "index": idx, "fallback": {"type": "minecraft:model", "model": f"backrooms:item/{prefix}_0"},
                                              "entries": [{"threshold": float(k), "model": {"type": "minecraft:model", "model": f"backrooms:item/{prefix}_{k}"}} for k in range(1, top + 1)]}
        w(DEF + f"geek_bar_{fid}.json", {"model": {"type": "minecraft:composite", "models": [
            {"type": "minecraft:model", "model": f"backrooms:item/geek_bar_{fid}"}, dispatch(0, f"geek_juice_{sh}", 10), dispatch(1, f"geek_battery_{sh}", 4)]}})
    print("wrote", len(FLAVS), "geek bars")


main()
