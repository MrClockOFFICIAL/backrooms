#!/usr/bin/env python3
"""The poolrooms' items as 3D models (same style as tools/make_item_models.py): swim goggles (two tinted
lenses on a strap), an inflatable ring (red and white, with a little valve), a pool noodle (a long foam
tube, its hollow showing at the ends), a lifeguard whistle on its cord, a tub of chlorine tablets, and a
bottle of chlorinated water (pale blue, faintly fizzing; the level drops as you drink).

    python3 tools/make_pool_items.py
"""
import json
import math

import numpy as np

src = open("tools/make_item_models.py").read()
exec(src[:src.index("\nfor fn in (")])


def goggles():
    S = Sheet("swim_goggles_3d", frames=8, frametime=3)

    def lens(f, rng):
        y, x = grid()
        a = fill((70, 170, 230), 190)
        s = (x + y - f * 4) % 24
        a[(s > 2) & (s < 5), :3] = (210, 240, 255)                               # a glint sliding across
        return a
    ln = S.cell("lens", lens)
    rim = S.cell("rim", solid((30, 60, 120), 8))
    strap = S.cell("strap", solid((40, 40, 46), 6))
    S.save()
    el = [box((2, 6, 7), (7, 10, 9), {"north": ln, "south": ln, "east": rim, "west": rim, "up": rim, "down": rim}),
          box((9, 6, 7), (14, 10, 9), {"north": ln, "south": ln, "east": rim, "west": rim, "up": rim, "down": rim}),
          box((7, 7.5, 7.5), (9, 8.5, 8.5), rim), box((0.5, 7, 7.5), (2, 9, 13), strap), box((14, 7, 7.5), (15.5, 9, 13), strap), box((0.5, 7, 13), (15.5, 9, 14), strap)]
    item_def("swim_goggles", model("swim_goggles", S, el, display(9, 15, "flat")))


def ring():
    S = Sheet("inflatable_ring_3d", frames=1)
    red = S.cell("red", solid((226, 54, 44), 8, 0.1))
    white = S.cell("white", solid((246, 246, 240), 6, 0.1))
    valve = S.cell("valve", solid((240, 210, 60), 8))
    S.save()
    el = []
    for k in range(8):                                                           # an octagon of fat segments, red and white
        a = k / 8 * 2 * math.pi
        cx, cz = 8 + math.cos(a) * 5.2, 8 + math.sin(a) * 5.2
        el.append(box((cx - 2.2, 0, cz - 2.2), (cx + 2.2, 3.6, cz + 2.2), red if k % 2 == 0 else white))
    el.append(box((12.6, 3.2, 7.4), (13.6, 4.4, 8.6), valve))
    item_def("inflatable_ring", model("inflatable_ring", S, el, display(4, 15, "flat")))


def noodle():
    S = Sheet("pool_noodle_3d", frames=1)
    foam = S.cell("foam", solid((250, 120, 200), 18, 0.12, spots=((236, 100, 186), 0.6)))

    def end(f, rng):
        y, x = grid()
        a = fill((250, 120, 200))
        a[np.hypot(x - 7.5, y - 7.5) < 3, :3] = (90, 30, 70)
        return a
    e = S.cell("end", end)
    S.save()
    el = [box((6.5, 0, 6.5), (9.5, 16, 9.5), {"north": foam, "south": foam, "east": foam, "west": foam, "up": e, "down": e})]
    item_def("pool_noodle", model("pool_noodle", S, el, display(16, 3, "stick")))


def whistle():
    S = Sheet("lifeguard_whistle_3d", frames=1)
    body = S.cell("body", solid((236, 60, 48), 10))
    cord = S.cell("cord", solid((240, 200, 60), 8))
    dark = S.cell("dark", solid((40, 20, 20), 6))
    S.save()
    el = [box((5, 2, 6), (10, 6, 10), body), box((10, 3.5, 7), (14, 5.5, 9), body), box((13.8, 3.8, 7.4), (14, 5.2, 8.6), dark),
          box((6, 6, 7.5), (7, 9, 8.5), cord), box((3, 9, 7.5), (7, 10, 8.5), cord), box((3, 10, 7.5), (4, 14, 8.5), cord)]
    item_def("lifeguard_whistle", model("lifeguard_whistle", S, el, display(14, 11, "flat")))


def tablets():
    S = Sheet("chlorine_tablets_3d", frames=1)

    def lab(f, rng):
        y, x = grid()
        a = solid((240, 240, 236), 6)(f, rng)
        a[(y > 5) & (y < 10), :3] = (40, 140, 210)
        return a
    tub = S.cell("tub", lab)
    lid = S.cell("lid", solid((40, 140, 210), 8))
    tab = S.cell("tab", solid((236, 240, 236), 10, spots=((210, 220, 214), 0.6)))
    S.save()
    el = [box((4, 0, 4), (12, 9, 12), {"north": tub, "south": tub, "east": tub, "west": tub, "up": lid, "down": lid}),
          box((3.5, 9, 3.5), (12.5, 11, 12.5), lid), box((10, 0, 12.5), (14, 1.5, 15.5), tab)]
    item_def("chlorine_tablets", model("chlorine_tablets", S, el, display(11, 12)))


def chlorinated_water():
    S = Sheet("chlorinated_water_3d", frames=8, frametime=3)
    col = (170, 222, 236)
    full, mid, low = (S.cell(k, liquid_side(col, lv, tint=(230, 240, 245), glass_a=100, bubbles=True)) for k, lv in [("full", 0.84), ("mid", 0.52), ("low", 0.22)])
    top = S.cell("top", glass((236, 242, 245), 130))
    cap = S.cell("cap", solid((40, 140, 210), 10))
    S.save()
    ms = []
    for sd in (full, mid, low):
        ms.append([box((5.5, 0, 5.5), (10.5, 8.5, 10.5), {"north": sd, "south": sd, "east": sd, "west": sd, "up": top, "down": top}),
                   box((6, 8.5, 6), (10, 9.25, 10), top), box((6.9, 9.25, 6.9), (9.1, 11, 9.1), top), box((6.7, 11, 6.7), (9.3, 12.5, 9.3), cap)])
    disp = display(12.5, 5.2)
    item_def("chlorinated_water", use_stages(28, [model(f"chlorinated_water_{k}", S, e, disp) for k, e in enumerate(ms)]))


for fn in (goggles, ring, noodle, whistle, tablets, chlorinated_water):
    fn()
    print("made", fn.__name__)
L = R + "lang/en_us.json"
lang = json.load(open(L))
lang.update({"item.backrooms.swim_goggles": "Swim Goggles", "item.backrooms.inflatable_ring": "Inflatable Ring", "item.backrooms.pool_noodle": "Pool Noodle",
             "item.backrooms.lifeguard_whistle": "Lifeguard Whistle", "item.backrooms.chlorine_tablets": "Chlorine Tablets",
             "item.backrooms.chlorinated_water": "Chlorinated Water"})
w(L, lang)
