#!/usr/bin/env python3
"""What the Fisher Mill's added areas are built of: the man-lift, the spiral sack chute, and the foreman's control room (floor lamps, microphone, windows, loudspeakers).
Run after make_mill_giants.py:  PYTHONPATH=tools python3 tools/make_mill_areas.py"""
import json, math, os, sys
import numpy as np
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(__file__))
import make_mill_objects as O, make_mill13 as M, make_mill_joints as J, make_mill_giants as G
from make_mill_objects import B, C, D, put, w, R, save, FONT, bolts
from make_mill13 import metal, flat, over, clouds
O.rng = M.rng = M.P.rng = np.random.default_rng(1911)
FACE = G.FACE
NAMES, ITEM, CAR = {}, {}, []


def name(k, n, item): NAMES[k] = n; ITEM[k] = item


def facing(b, m): w(R + f"blockstates/{b}.json", {"variants": {f"facing={f}": J.use(m, 0, y) for f, y in FACE}})


def pictures():
    for n in range(1, 16):
        im = Image.fromarray(np.asarray(flat((206, 200, 182), 64, .06, 4)).clip(0, 255).astype("uint8")); d = ImageDraw.Draw(im); d.rectangle([1, 1, 62, 62], outline=(92, 88, 80), width=2)
        d.text((32 - d.textlength(str(n), font=FONT(40)) / 2, 8), str(n), font=FONT(40), fill=(30, 29, 28)); save(f"floor_{n}", G.grime(np.asarray(im, float), .35, (110, 96, 74)))
    g = np.zeros((64, 64, 4)); g[..., :3] = (150, 156, 146); g[..., 3] = 26; k = clouds(64, 5); g[k > .62, 3] = 96                                      # old glass, dirty in patches
    save("pane", g); s = metal((132, 134, 134), 64, .16, .2, False); s[:, ::21] *= .86; save("chute", G.grime(s, .35, (88, 66, 46)))


def lift():
    e = [B(0, 0, 3, 16, 16, 16, "g_cast", "udns" if False else ""), B(0, 0, 0, 1.4, 16, 3, "g_green"), B(14.6, 0, 0, 16, 16, 3, "g_green")] + [q for y in (3, 13) for q in bolts("n", [(.7, y), (15.3, y)], 0, "bare", .4)]
    for n, t in (("", "belt"), ("_on", "belt_run")): put("mill/lift_belt" + n, e + [B(2.4, 0, 1.6, 13.6, 16, 2.6, t)])
    w(R + "blockstates/mill_lift_belt.json", {"variants": {f"facing={f},on={o}": J.use("mill/lift_belt" + ("_on" if o == "true" else ""), 0, y) for f, y in FACE for o in ("true", "false")}})
    w(R + "models/block/mill/nothing.json", {"textures": {"particle": O.T("g_cast")}, "elements": []})
    w(R + "blockstates/mill_lift.json", {"variants": {"": J.use("mill/nothing")}})
    put("mill/lift_foot", [B(0, 0, 0, 16, 14.6, 16, "g_concrete", ""), B(0, 14.6, 0, 16, 16, 16, "tread_plate", "d")]); w(R + "blockstates/mill_lift_foot.json", {"variants": {"": J.use("mill/lift_foot")}})
    # a step (the belt's to the east of it), and the handle you hold, a man's height over it
    e = [B(4, -1.4, 2, 15.8, 0, 14, "tread_plate"), B(4, -2.4, 2, 5, -1.4, 14, "yellow"), B(13.6, -8, 3, 16.4, -1.4, 4.4, "iron", "", ("z", -30, (15, -1.4, 3.7))), B(13.6, -8, 11.6, 16.4, -1.4, 13, "iron", "", ("z", -30, (15, -1.4, 12.3))), B(15.2, -7, 2, 17.4, 1.4, 14, "iron")]
    e += C("z", 11.6, 20, .7, "yellow", 4, 12) + [B(11, 19.4, z, 17.4, 20.6, z + 1, "iron") for z in (3.4, 11.6)]
    put("mill/lift_step", e); w(R + "blockstates/mill_lift_step.json", {"variants": {"": J.use("mill/lift_step")}})
    name("mill_lift", "Man-Lift", "mill/lift_belt"); name("mill_lift_belt", "Man-Lift Belt", "mill/lift_belt"); name("mill_lift_foot", "Man-Lift Foot", "mill/lift_foot"); name("mill_lift_step", "Man-Lift Step", "mill/lift_step")


def chute():
    """One block of it, going out north and down one: straight, or (coming from the east) round to the right."""
    r = ("x", -45, (8, 2, 8)); e = [B(1.4, 1.4, -3.4, 14.6, 2.4, 19.4, "chute", "", r), B(.4, 1.4, -3.4, 1.4, 10, 19.4, "chute", "", r), B(14.6, 1.4, -3.4, 15.6, 10, 19.4, "chute", "", r)]
    e += [B(x, 9.6, -3.4, x + 1.6, 10.8, 19.4, "g_cast", "", r) for x in (0, 14.4)] + [B(.6, -.2, z, 15.4, 1.4, z + 1.4, "iron", "", r) for z in (-2, 16.6)]
    put("mill/chute", e); e = []; n = 9; half = 16.6 * math.tan(math.pi / 4 / n)
    for i in range(n):
        a = (i + .5) * 90 / n; y = 10 - 16 * (i + .5) / n; t = ("y", round(-a, 3), (16, y, 0))
        e += [B(16 - half, y - 1.9, 1.4, 16 + half, y, 15.4, "chute", "", t), B(16 - half, y - 1.9, 15.2, 16 + half, y + 7.4, 16.2, "chute", "", t), B(16 - half - .1, y + 7, 14.9, 16 + half + .1, y + 8.2, 16.5, "g_cast", "", t)]
    put("mill/chute_corner", e)
    w(R + "blockstates/mill_chute.json", {"variants": {f"facing={f},corner={c}": J.use("mill/chute" + ("_corner" if c == "true" else ""), 0, y) for f, y in FACE for c in ("true", "false")}}); name("mill_chute", "Sack Chute", "mill/chute")


def control():
    e = [B(1, 1, 14.6, 15, 15, 16, "g_green"), B(2, 5.6, 14, 11, 14, 14.6, "iron", "s")] + bolts("n", [(1.9, 1.9), (14.1, 1.9), (1.9, 14.1), (14.1, 14.1)], 14.6, "bare", .4)
    e += C("z", 13, 11.6, 1.5, "iron", 13.4, 14.6, 12) + C("z", 5, 3.4, 1.3, "brass", 13.6, 14.6, 12) + [D("n", 6.6, 2, 13.6, 4.8, 14.5, "label")]
    put("mill/floor_lamp", e); [put(f"mill/floor_lamp_{n}", [D("n", 2.4, 6, 10.6, 13.6, 13.94, f"floor_{n}")]) for n in range(1, 16)]
    for o in ("off", "green"): put(f"mill/floor_lamp_{o}", C("z", 13, 11.6, 1.1, "lamp_" + o, 12.6, 13.6, 12))
    put("mill/floor_lamp_up", C("z", 5, 3.4, .8, "red", 12.6, 13.6, 8)); put("mill/floor_lamp_in", C("z", 5, 3.4, .8, "red", 13.3, 13.6, 8) + [B(1.6, 1.4, 14.2, 14.4, 5.2, 14.62, "yellow", "s")])
    parts = [{"when": {"facing": f}, "apply": J.use("mill/floor_lamp", 0, y)} for f, y in FACE]
    for f, y in FACE:
        parts += [{"when": {"facing": f, "floor": str(n)}, "apply": J.use(f"mill/floor_lamp_{n}", 0, y)} for n in range(1, 16)] + [{"when": {"facing": f, "on": o}, "apply": J.use("mill/floor_lamp_" + m, 0, y)} for o, m in (("true", "green"), ("false", "off"))]
        parts += [{"when": {"facing": f, "picked": o}, "apply": J.use("mill/floor_lamp_" + m, 0, y)} for o, m in (("true", "in"), ("false", "up"))]
    w(R + "blockstates/mill_floor_lamp.json", {"multipart": parts}); name("mill_floor_lamp", "Floor Lamp", "mill/floor_lamp")
    e = [B(0, 11.6, 0, 16, 13, 16, "pale_wood"), B(1, 0, 1, 2.6, 11.6, 15, "g_green"), B(13.4, 0, 1, 15, 11.6, 15, "g_green"), B(2.6, 3, 13.6, 13.4, 11.6, 14.6, "g_green"), B(3, 13, 6, 13, 16.6, 13, "g_cast"), B(3.6, 13.6, 5.6, 12.4, 16, 6, "louvre")]
    e += C("y", 8, 4, 2.6, "g_cast", 13, 14.2, 16) + C("y", 8, 4, .55, "bare", 14.2, 21) + C("z", 8, 22.4, 1.9, "bare", 2, 5.6, 16) + C("z", 8, 22.4, 2.1, "g_cast", 3.4, 4.2, 16) + [B(6.8, 14.2, 1.2, 9.2, 14.9, 2.6, "red")] + C("y", 11.4, 10, .9, "red", 16.6, 17.4, 8) + C("y", 5, 10, 1, "brass", 16.6, 17.3, 8)
    put("mill/microphone", e); facing("mill_microphone", "mill/microphone"); name("mill_microphone", "Control Room Microphone", "mill/microphone")
    e = [B(0, 0, 7.4, 16, 1, 8.8, "g_green"), B(0, 15, 7.4, 16, 16, 8.8, "g_green"), B(0, 1, 7.4, .7, 15, 8.8, "g_green"), B(15.3, 1, 7.4, 16, 15, 8.8, "g_green"), D("n", .7, 1, 15.3, 15, 8, "pane"), D("s", .7, 1, 15.3, 15, 8.1, "pane")]
    put("mill/pane", e); facing("mill_pane", "mill/pane"); name("mill_pane", "Control Room Window", "mill/pane")
    e = [B(6, 6, 14.6, 10, 10, 16, "iron")] + C("z", 8, 8, 1.2, "iron", 12, 14.6, 8) + C("z", 8, 8, 2.4, "g_cast", 10.4, 13, 16)
    for k in range(5): e += C("z", 8, 8, 2.4 + k * .9, "g_green", 10.4 - (k + 1) * 1.2, 10.4 - k * 1.2, 16)
    e += C("z", 8, 8, 6.4, "g_cast", 3.8, 4.5, 16) + C("z", 8, 8, 5.6, "black", 3.6, 3.8, 16)
    put("mill/speaker", e); facing("mill_speaker", "mill/speaker"); name("mill_speaker", "Loudspeaker", "mill/speaker")


def packing():
    sack = O.sack
    for n, t in (("", "belt"), ("_on", "belt_run")):
        e = [B(0, 9.4, 2.4, 16, 10.8, 13.6, t), B(0, 8, 1, 16, 11.4, 2.4, "g_green"), B(0, 8, 13.6, 16, 11.4, 15, "g_green"), B(1, 0, 2, 2.6, 8, 3.6, "iron"), B(1, 0, 12.4, 2.6, 8, 14, "iron"), B(1, 2.6, 3.6, 2.4, 3.8, 12.4, "iron")]
        e += [q for x in (5, 11) for q in C("z", x, 8.4, .9, "bare", 2.4, 13.6, 8)]
        put("mill/pack_belt" + n, e); put("mill/pack_belt_head" + n, e + C("z", 1.2, 9.6, 1.9, "bare", 1.2, 14.8, 12) + [B(0, 5.4, 15, 5, 10.8, 16, "motor_grey"), B(0, 12, 1, .8, 13, 15, "yellow")])
    w(R + "blockstates/mill_pack_belt.json", {"variants": {f"facing={f},head={h},on={o}": J.use("mill/pack_belt" + ("_head" if h == "true" else "") + ("_on" if o == "true" else ""), 0, (y + 270) % 360) for f, y in FACE for h in ("true", "false") for o in ("true", "false")}})
    for n, t in (("", "bare"), ("_on", "bare")):                                          # the sewing head: a post behind the belt, an arm over it, the needle, a cone of thread
        e = [B(4, 0, 9, 12, 1.2, 16, "g_cast"), B(6.2, 1.2, 11, 9.8, 26, 14.6, "g_green"), B(5, 21, -8, 11, 27, 11, "enamel"), B(5.6, 16.4, -8, 10.4, 21, -3, "enamel"), B(7.8, 13, -6, 8.2, 16.4, -5.6, t), B(6.4, 13.4, -7, 9.6, 14, -4, "bare")]
        e += C("x", 25, 24, 0, "bare", 0, 0) if False else []; e += C("x", 24, 4, 2.7, "g_cast", 11, 12.4, 16) + C("y", 8, 13, 1.7, "cloth_c", 27, 31.4, 12) + C("y", 8, 13, 2.2, "iron", 26.6, 27.1, 12) + [B(4.6, 15, 8.4, 6.2, 19, 11, "controls")]
        put("mill/sewing" + n, e)
    w(R + "blockstates/mill_sewing_head.json", {"variants": {f"facing={f},on={o}": J.use("mill/sewing" + ("_on" if o == "true" else ""), 0, y) for f, y in FACE for o in ("true", "false")}})
    put("mill/sack_one", sack(3.4, 0, 1.6, 9.2, 12.8, 5.2)); facing("mill_sack", "mill/sack_one")
    e = []
    for i in range(3):
        y = i * 5.33
        e += (sack(.2, y, .3, 7.7, 15.4, 5.3, pr=i == 2) + sack(8.1, y, .3, 7.7, 15.4, 5.3, pr=i == 2)) if i % 2 == 0 else (sack(.3, y, .2, 15.4, 7.7, 5.3, pr=False) + sack(.3, y, 8.1, 15.4, 7.7, 5.3, pr=False))
    put("mill/sack_stack", e); facing("mill_sack_stack", "mill/sack_stack")
    for k, n, i in (("mill_pack_belt", "Packing Belt", "pack_belt"), ("mill_sewing_head", "Sack Sewing Head", "sewing"), ("mill_sack", "Flour Sack", "sack_one"), ("mill_sack_stack", "Stacked Flour Sacks", "sack_stack")): name(k, n, "mill/" + i)


def loaf(x, y, z, mold, turn=0):
    o = [x + 2, y, z + 3]; r = ("y", turn, o) if turn else None
    e = [B(x, y, z, x + 4, y + 2, z + 6, "crust", "", r), B(x + .3, y + 2, z + .3, x + 3.7, y + 2.8, z + 5.7, "crust", "d", r)]
    if mold: e += [B(x + .2, y + 2.75, z + .8, x + 3, y + 3.1, z + 4.2, "mold", "", r), B(x - .15, y + .5, z + 2, x + .5, y + 2.2, z + 5.4, "mold", "", r)]
    return e


def kitchen():
    c = flat((132, 98, 62), 64, .18, 6); c = over(c, np.clip(clouds(64, 5) * 2 - .9, 0, 1) * .6, (82, 58, 38)); save("crust", c)
    m = flat((112, 128, 104), 64, .34, 3); m = over(m, np.clip(clouds(64, 9) * 2.4 - 1.1, 0, 1), (206, 210, 196)); save("mold", over(m, np.clip(clouds(64, 7) * 2.6 - 1.5, 0, 1), (46, 60, 52)))
    f = flat((226, 218, 198), 64, .07, 4); save("flour", over(f, np.clip(clouds(64, 5) * 1.8 - .9, 0, 1) * .4, (196, 182, 154)))
    for i, q in enumerate(((228, 220, 200), (206, 184, 142), (176, 140, 96), (150, 128, 88))): save(f"sample_{i}", over(flat(q, 32, .1, 3), np.clip(clouds(32, 4) * 2 - 1, 0, 1) * .4, tuple(int(v * .7) for v in q)))
    for n, o in (("", 0), ("_on", 1)):                                                   # a two-deck oven, with a flue
        e = [B(.2, 0, 2, 15.8, 1.6, 16, "iron"), B(.2, 1.6, 2, 15.8, 15.2, 16, "enamel"), B(0, 15.2, 1.4, 16, 16, 16, "g_cast"), B(10.6, 16, 12.4, 14, 32, 15.8, "galv")]
        for y in (2.4, 8.8): e += [B(1.2, y, 1.2, 12.2, y + 5.4, 2, "g_cast"), B(2, y + 4.4, .3, 11.4, y + 5, .9, "bare"), B(2, y + 4.4, .9, 2.6, y + 5, 1.2, "bare"), B(10.8, y + 4.4, .9, 11.4, y + 5, 1.2, "bare"), D("n", 3.6, y + 1.2, 9.8, y + 3.4, 1.14, "lamp_on" if o else "brown_glass")]
        for y in (4, 7, 10.6): e += C("z", 14, y, .8, "red" if y == 10.6 else "black", 1.1, 2, 8)
        put("mill/oven" + n, e)
    w(R + "blockstates/mill_oven.json", {"variants": {f"facing={f},on={o}": J.use("mill/oven" + ("_on" if o == "true" else ""), 0, y) for f, y in FACE for o in ("true", "false")}})
    base = [B(0, 12.6, 0, 16, 14, 16, "g_marble"), B(0, 11.4, 1, 16, 12.6, 16, "pale_wood"), B(.4, 0, 1.6, 1.8, 11.4, 3, "pale_wood"), B(14.2, 0, 1.6, 15.6, 11.4, 3, "pale_wood"), B(.4, 0, 14, 1.8, 11.4, 15.4, "pale_wood"), B(14.2, 0, 14, 15.6, 11.4, 15.4, "pale_wood"), B(1.8, 3, 3, 14.2, 3.8, 14.6, "pale_wood"), B(3, 9, .7, 13, 11.4, 1, "pale_wood"), B(7, 9.9, .3, 9, 10.5, .7, "brass")]
    bal = [B(3, 14, 6, 13, 15, 11, "pale_wood"), B(7.5, 15, 8, 8.5, 24, 9, "brass"), B(1.6, 23.2, 8.1, 14.4, 23.9, 8.9, "brass", "", ("z", 7, (8, 23.5, 8.5)))]
    for x, y in ((2, 16.2), (14, 17.8)): bal += C("y", x, 8.5, 1.9, "brass", y, y + .4, 12) + [B(x - .1, y + .4, 8.4, x + .1, y + 6, 8.6, "bare")]
    bal += C("y", 2, 8.5, 1.1, "sample_0", 16.6, 17.4, 8) + C("y", 14, 8.5, .8, "bare", 18.2, 19.4, 8) + [q for i, x in enumerate((5, 6.8, 8.4)) for q in C("y", x, 3, .7 - .12 * i, "brass", 14, 15.3 - .3 * i, 8)]
    lo = [B(1.4, 14, 2, 14.6, 14.5, 14, "g_cast")] + loaf(2.2, 14.5, 3, 1) + loaf(7, 14.5, 4.6, 1, 14) + loaf(11, 14.5, 3.4, 0, -9)
    di = [q for i, (x, z) in enumerate(((3.4, 4), (8, 4.4), (12.6, 3.8), (5.6, 9.4), (10.6, 9.8))) for q in C("y", x, z, 1.8, "p_white", 14, 14.7, 12) + C("y", x, z, 1.5, f"sample_{i % 4}", 14.7, 14.95, 12)] + [D("u", 1.4, 12.2, 5, 15, 14.03, "label")]
    bk = [B(4, 14, 5, 9.4, 14.7, 12, "cloth_b"), B(4.3, 14.7, 5.3, 9.2, 14.9, 11.7, "paper"), B(11, 14, 4, 11.6, 14.4, 11, "yellow")] + C("y", 12.6, 12, 1.5, "pane", 14, 18.4, 12) + C("y", 12.6, 12, 1.3, "sample_1", 14.1, 16.6, 12)
    for k, q in enumerate((bal, lo, di, bk)): put(f"mill/test_bench_{k}", base + q)
    for k in range(4):                                                                    # a shelf of jars, each with its label
        e = [B(0, 3, 10, 16, 4, 16, "pale_wood"), B(1.4, 1, 14.6, 2.4, 3, 16, "iron"), B(13.6, 1, 14.6, 14.6, 3, 16, "iron")]
        for i, x in enumerate((2.4, 6.1, 9.9, 13.6)):
            if (i + k * 3) % 7 == 5: continue
            s = (i * 3 + k) % 4; h = 6.4 + (i * 5 + k * 3) % 3; e += C("y", x, 13, 1.55, "pane", 4, 4 + h, 12) + C("y", x, 13, 1.3, f"sample_{s}", 4.1, 4 + h * (.35 + .13 * ((i + k) % 4)), 12) + C("y", x, 13, 1.2, "brass", 4 + h, 4.8 + h, 12) + [D("n", x - 1, 5, x + 1, 7, 11.4, "label")]
        put(f"mill/jars_{k}", e)
    for b, m in (("mill_test_bench", "test_bench_"), ("mill_sample_jars", "jars_")): w(R + f"blockstates/{b}.json", {"variants": {f"facing={f},kind={k}": J.use(f"mill/{m}{k}", 0, y) for f, y in FACE for k in range(4)}})
    for d in range(1, 5):
        h = d * 1.7; put(f"mill/drift_{d}", [B(0, 0, 0, 16, h * .45, 16, "flour", "")] + [B(1.6 + i * 1.5, h * .45 + i * h * .18, 1.2 + i * 1.7, 15 - i * 1.9, h * .45 + (i + 1) * h * .18, 14.6 - i * 1.3, "flour", "d") for i in range(3)])
    w(R + "blockstates/mill_flour_drift.json", {"variants": {f"deep={d}": [dict(J.use(f"mill/drift_{d}", 0, y), **{}) for y in (0, 90, 180, 270)] for d in range(1, 5)}})
    w(R + "blockstates/mill_flour_air.json", {"variants": {"": J.use("mill/nothing")}})
    for k, n, i in (("mill_oven", "Test Oven", "oven"), ("mill_test_bench", "Test Kitchen Bench", "test_bench_1"), ("mill_sample_jars", "Flour Samples", "jars_0"), ("mill_flour_drift", "Drifted Flour", "drift_3"), ("mill_flour_air", "Flour in the Air", "drift_1")): name(k, n, "mill/" + i)


def yards():
    c = G.grime(metal((104, 50, 38), 64, .3, .34, False), .5, (60, 34, 24)); c[:, ::32] *= .7; save("car_side", c)
    im = Image.new("RGBA", (256, 64)); d = ImageDraw.Draw(im)
    for y, t, z in ((2, "FISHER", 30), (33, "FLOUR MILL", 28)): d.text((128 - d.textlength(t, font=FONT(z)) / 2, y), t, font=FONT(z), fill=(214, 204, 184, 255))
    a = np.asarray(im, float).copy(); a[..., 3] = (a[..., 3] > 110) * 255.; q = np.kron(O.rng.random((16, 64)), np.ones((4, 4))) * .5 + np.kron(O.rng.random((32, 128)), np.ones((2, 2))) * .5; a[q > .74, 3] = 0
    for k in range(4): save(f"car_name_{k}", a[:, k * 64:k * 64 + 64])
    b = flat((150, 148, 142), 64, .12, 5)                                                       # concrete blocks, laid in a hurry and never painted
    for y in range(0, 64, 16): b[y:y + 2] = (112, 108, 100); o = 0 if y % 32 else 16; b[y:y + 16, o:o + 2] = b[y:y + 16, o + 32:o + 34] = (112, 108, 100)
    save("infill", G.grime(b, .45, (92, 84, 72)))
    g = G.Giant("grain_car", 10, 4, 4)
    for z in (15, 47): g.box(0, 0, z, 160, 2, z + 2, "rust", hard=False)
    for x in (24, 44, 116, 136):
        g.rod("z", x, 8.6, 1.2, "iron", 12, 52)
        for z in (13, 47.6): g.rod("z", x, 8.6, 6.4, "iron", z, z + 3.4, 16); g.rod("z", x, 8.6, 7.4, "bare", z + (0 if z > 30 else 2.6), z + (.8 if z > 30 else 3.4), 16)
    for x in (18, 110):
        for z in (10, 51): g.box(x, 6, z, x + 32, 11, z + 3, "g_cast", hard=False)
    g.box(0, 12, 8, 160, 14, 56, "g_cast"); g.box(0, 14, 1, 160, 16, 63, "tread_plate")
    for x in (0, 158.6): g.box(x, 9, 26, x + 1.4, 13, 38, "iron", hard=False)
    for x0, x1 in ((0, 60), (100, 160)):
        for z in (2, 60): g.box(x0, 16, z, x1, 60, z + 2, "car_side")
        for x in ((x0, x1 - 2) if x0 == 0 else (x0, (x0 + x1) / 2 - 1, x1 - 2)):                    # (the name's on the first half)
            for z in (.8, 62): g.box(x, 14, z, x + 2, 61, z + 1.2, "rust", hard=False)
    for z in (2, 60): g.box(60, 56, z, 100, 60, z + 2, "car_side", hard=False)
    for x in (0, 158):                                                                          # both ends torn open: you go in at one and out at the other
        g.box(x, 16, 4, x + 2, 60, 19, "car_side"); g.box(x, 16, 45, x + 2, 60, 60, "car_side"); g.box(x, 54, 19, x + 2, 60, 45, "car_side", hard=False); g.box(x, 16, 19, x + 2, 21, 25, "car_side", hard=False); g.box(x, 47, 40, x + 2, 54, 45, "car_side", hard=False)
    g.box(0, 60, 1, 160, 62, 63, "car_side"); g.box(0, 62, 20, 160, 63, 44, "tread_plate", hard=False)
    for z, s in ((-.4, 1), (63.2, 0)): g.box(101, 15, z, 141, 58, z + 1.2, "g_plate", hard=False); g.box(56, 58, z, 146, 59.4, z + 1.2, "iron", hard=False)
    for y in range(18, 58, 7): g.box(150, y, .1, 157, y + 1, .8, "bare", hard=False); g.box(3, y, 63.2, 10, y + 1, 63.9, "bare", hard=False)
    for k in range(4): g.add([D("n", 45 - 14 * k, 34, 59 - 14 * k, 48, 1.9, f"car_name_{k}"), D("s", 3 + 14 * k, 34, 17 + 14 * k, 48, 62.1, f"car_name_{k}")])
    CAR.append(g); data = {g.name: g.write()}
    g = G.Giant("dock_door", 1, 4, 6)
    for z in (0, 90): g.box(0, 0, z, 7, 64, z + 6, "g_green")
    g.box(0, 58, 6, 7, 64, 90, "g_green"); g.box(0, 0, 6, 4, 50, 90, "infill"); g.rod("z", 6, 54, 5, "galv", 6, 90, 16)
    for z0, z1, y in ((6, 34, 38), (34, 61, 42), (61, 90, 33)): g.box(4.4, y, z0, 5.2, 52, z1, "g_band", hard=False)
    for y in (10, 52):
        for z in (3, 93): g.add([q for q in C("x", y, z, 1, "bare", 7, 7.7, 8)])
    CAR.append(g); data[g.name] = g.write(); p = M.ROOT + "/src/main/resources/data/backrooms/mill_giants.json"; t = json.load(open(p)); t.update(data); json.dump(t, open(p, "w"), separators=(",", ":"))
    put("mill/track", [B(-2, 0, 3, 3, .8, 16, "dark_wood"), B(6, 0, 3, 11, .8, 16, "dark_wood"), B(0, .8, 14, 16, 1.2, 16, "rust")] + [B(0, 0, 15, 16, 2, 16, "rust")]); facing("mill_track", "mill/track")
    for h, n in (("false", ""), ("true", "_edge")): put("mill/dock" + n, [B(0, 0, 0, 16, 16, 16, "g_concrete", "")] + ([B(0, 14.4, 15.4, 16, 16.06, 16.2, "yellow")] if n else [])); put("mill/scale_plate" + n, [B(0, 0, 0, 16, 16, 16, "tread_plate", "")] + ([B(0, 15.6, 0, 16, 16.05, 16, "yellow")] if n else []))
    for b, m in (("mill_dock", "dock"), ("mill_scale_plate", "scale_plate")): w(R + f"blockstates/{b}.json", {"variants": {f"head={h}": J.use(f"mill/{m}{n}", 0, 0) for h, n in (("false", ""), ("true", "_edge"))}})
    im = Image.new("RGB", (128, 128), (222, 214, 194)); d = ImageDraw.Draw(im); d.ellipse([2, 2, 125, 125], outline=(60, 54, 46), width=2)      # the scale's face: 0 to 15, a gap at the bottom
    for i in range(46): t = math.radians(225 - i * 6); r0 = 46 if i % 3 == 0 else 52; d.line([64 + r0 * math.cos(t), 64 - r0 * math.sin(t), 64 + 58 * math.cos(t), 64 - 58 * math.sin(t)], fill=(40, 36, 32), width=2 if i % 3 == 0 else 1)
    for i in range(0, 16, 3): t = math.radians(225 - i * 18); s = str(i); d.text((64 + 36 * math.cos(t) - d.textlength(s, font=FONT(14)) / 2, 64 - 36 * math.sin(t) - 8), s, font=FONT(14), fill=(40, 36, 32))
    for y, t, z in ((62, "FISHER", 9), (72, "FLOUR MILL", 9), (92, "TONS", 13)): d.text((64 - d.textlength(t, font=FONT(z)) / 2, y), t, font=FONT(z), fill=(120, 30, 26))
    yy, xx = np.mgrid[0:128, 0:128]; save("weigh_face", np.dstack([G.grime(np.asarray(im, float), .3, (120, 98, 66)), (np.hypot(xx - 63.5, yy - 63.5) < 63.5) * 255.]))
    e = [B(2, 0, 4, 14, 1.4, 14, "iron"), B(3.4, 1.4, 5.4, 12.6, 13, 12.6, "g_green"), B(5, 6, 5, 11, 9, 5.4, "label", "s")] + C("z", 8, 22.4, 9, "g_green", 6.4, 12, 16) + C("z", 8, 22.4, 9.4, "brass", 5.6, 6.4, 16) + [D("n", 0, 14.4, 16, 30.4, 5.5, "weigh_face")]
    put("mill/weigh_dial", e)
    for i in range(16): put(f"mill/weigh_needle_{i}", [B(7.7, 21, 4.9, 8.3, 29.4, 5.1, "red", "", ("z", round(i * 18 - 135, 1), (8, 22.4, 5)))] + C("z", 8, 22.4, .9, "brass", 4.6, 5.3, 8))
    w(R + "blockstates/mill_weigh_dial.json", {"multipart": [q for f, y in FACE for q in [{"when": {"facing": f}, "apply": J.use("mill/weigh_dial", 0, y)}] + [{"when": {"facing": f, "load": str(i)}, "apply": J.use(f"mill/weigh_needle_{i}", 0, y)} for i in range(16)]]})
    for n, t in (("", "belt"), ("_on", "belt_run")): put("mill/tunnel_belt" + n, [B(0, 4.6, 2, 16, 5.6, 14, t), B(0, 0, .6, 16, 6.6, 2, "g_green"), B(0, 0, 14, 16, 6.6, 15.4, "g_green")] + [q for x in (4, 12) for q in C("z", x, 3.4, 1.2, "bare", 2, 14, 8)])
    w(R + "blockstates/mill_tunnel_belt.json", {"variants": {f"facing={f},on={o}": J.use("mill/tunnel_belt" + ("_on" if o == "true" else ""), 0, (y + 270) % 360) for f, y in FACE for o in ("true", "false")}})
    put("mill/low_roof", [B(0, 8, 0, 16, 16, 16, "g_concrete", "")]); put("mill/packed_flour", [B(0, 0, 0, 16, 16, 16, "flour", "")])
    w(R + "blockstates/mill_low_roof.json", {"variants": {"": J.use("mill/low_roof")}}); w(R + "blockstates/mill_flour_hole.json", {"variants": {"": J.use("mill/nothing")}}); w(R + "blockstates/mill_packed_flour.json", {"variants": {"": J.use("mill/packed_flour")}})
    for k, n, i in (("mill_giant_grain_car", "Grain Car", "scale_plate"), ("mill_giant_dock_door", "Bricked-Up Dock Door", "dock"), ("mill_track", "Mill Track", "track"), ("mill_dock", "Dock Platform", "dock_edge"), ("mill_scale_plate", "Truck Scale Plate", "scale_plate_edge"), ("mill_weigh_dial", "Truck Scale Dial", "weigh_dial"),
                    ("mill_tunnel_belt", "Tunnel Belt", "tunnel_belt"), ("mill_low_roof", "Low Concrete Roof", "low_roof"), ("mill_packed_flour", "Packed Flour", "packed_flour"), ("mill_flour_hole", "Dug Flour", "packed_flour")): name(k, n, "mill/" + i)
    p = M.ROOT + "/src/main/resources/data/minecraft/tags/block/mineable/shovel.json"; t = json.load(open(p)) if os.path.exists(p) else {"replace": False, "values": []}
    if "backrooms:mill_packed_flour" not in t["values"]: t["values"].append("backrooms:mill_packed_flour")
    json.dump(t, open(p, "w"), indent=1)


def main():
    pictures(); lift(); chute(); control(); packing(); kitchen(); yards()
    p = R + "lang/en_us.json"; lang = json.load(open(p)); lang.update({"block.backrooms." + k: v for k, v in NAMES.items()}); open(p, "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
    for k, v in ITEM.items(): w(R + f"items/{k}.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/" + v}})
    for q in ("wither_immune", "dragon_immune"):
        p = M.ROOT + f"/src/main/resources/data/minecraft/tags/block/{q}.json"; t = json.load(open(p)); t["values"] += ["backrooms:" + x for x in NAMES if "backrooms:" + x not in t["values"]]; json.dump(t, open(p, "w"), indent=1)


if __name__ == "__main__": main()
