#!/usr/bin/env python3
"""The mill's doors and what hung about them: the corrugated sliding doors and their yellow steel frames, caution tape, corrugated walls, the basement's
moss, the pictures of Momo, and the crawl hole (in every wallpaper on Level 0's side, brick or white block on the mill's). All in 3D.
The doors' pictures are 128 pixels to a block. Run after make_mill_objects.py; the crawl holes' and frames' states are written here too.

    PYTHONPATH=tools python3 tools/make_mill_doors.py
"""
import json, math

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

import make_graffiti as G
import make_mill_objects as O
from make_mill_objects import B, C, D, R, T, bent, bolts, clouds, flat, metal, over, put, rod, w

rng = np.random.default_rng(1313)
BLK = R + "textures/block/"
N = 128
PAPERS = ["level0_wallpaper"] + ["level0_wallpaper_" + n for n in ("dots", "floral", "floral_stripe", "grasscloth", "damask", "argyle", "pinstripe", "trellis", "stained", "diamond", "leaf", "gilt", "silver", "green", "cream")]
ROT = {"north": 0, "east": 90, "south": 180, "west": 270}


def obj(name, a): O.save(name, a)
def img(path, a): Image.fromarray(np.asarray(a, float).clip(0, 255).astype("uint8")).save(BLK + path + ".png", optimize=True)
def up(a, h, w_): return np.asarray(Image.fromarray((np.clip(a, 0, 1) * 255).astype("uint8")).resize((w_, h), Image.BICUBIC), float) / 255
def soft(h, w_, c, g=rng): return up(g.random((max(2, h // c), max(2, w_ // c))), h, w_)


def raw(path, a_tex, e, ao=True):
    """A model whose pictures are named in full."""
    for q in e: assert all(-16 <= v <= 32 for v in q["from"] + q["to"]), (path, q["from"], q["to"])
    used = {f["texture"][1:] for q in e for f in q["faces"].values()}
    tex = {t: a_tex.get(t, T(t)) for t in sorted(used)}
    w(R + f"models/block/{path}.json", {"parent": "minecraft:block/block", "ambientocclusion": ao, "textures": {**tex, "particle": next(iter(a_tex.values()))}, "elements": e})


# ------------------------------------------------------------------ corrugated sheet
def sheet(h, w_, paint=(), rust=.5, seed=0, foot=.9):
    """Old galvanised sheet: dull, streaked, rusting from the bottom and the bolts, darker in its valleys."""
    g = np.random.default_rng(700 + seed)
    a = np.ones((h, w_, 1)) * np.array((158, 157, 149.)); a *= (.8 + .3 * soft(h, w_, 40, g) + .1 * soft(h, w_, 5, g) - .02)[..., None]
    a *= (.93 + .14 * np.repeat(g.random((1, w_ // 2)), 2, 1)[:, :w_].repeat(h, 0))[..., None]
    pic = Image.fromarray(a.clip(0, 255).astype("uint8")).convert("RGBA")
    for p in paint: pic.alpha_composite(p)
    a = np.asarray(pic.convert("RGB"), float).copy()
    wear = np.clip(soft(h, w_, 9, g) * .6 + soft(h, w_, 3, g) * .6 - .82, 0, 1) * 3; a = over(a, wear * .55, (150, 148, 140))                                  # paint worn off the high places
    yy = np.arange(h)[:, None] / h * np.ones((1, w_)); r = soft(h, w_, 26, g) * .7 + soft(h, w_, 6, g) * .4; k = np.clip((r - (.98 - rust * .36) + np.clip(yy - .72, 0, 1) * foot) * 5, 0, 1)
    thread = np.repeat(up(g.random((2, w_ // 3)), 2, w_)[:1], h, 0); run = k.copy()
    for q in range(2, h // 5, 2): run = np.maximum(run, np.roll(k, q, 0) * (1 - q / (h / 5)) * np.clip(thread * 2 - .9, 0, 1) * (yy > q / h))
    a = over(a, run * .6, (120, 78, 52)); a = over(a, k * .8, (96, 60, 42)); a = over(a, np.clip(k * soft(h, w_, 3, g) * 2 - .8, 0, 1) * .7, (62, 44, 36))
    a = over(a, np.clip(soft(h, w_, 30, g) * 1.5 - .6 + yy * .35 * (foot > 0), 0, 1) * .4, (74, 68, 60))
    for y in (int(h * .36), int(h * .69)):                                                                                                         # where one sheet laps over the next: a line, its bolts, what has run from them
        a[y:y + 2] *= .45; a[y + 2:y + 6] *= .8
        for x in range(N // 8, w_, N // 4):
            c = np.hypot(np.arange(h)[:, None] - (y - 7), np.arange(w_)[None] - x); a[c < 4] *= .55; a[c < 2.4] = (112, 104, 94); n = min(int(g.integers(14, 60)), h - y + 3); a[y - 3:y - 3 + n, max(0, x - 1):x + 2] = over(a[y - 3:y - 3 + n, max(0, x - 1):x + 2], np.linspace(.7, 0, n)[:, None], (92, 56, 38))
    for _ in range(5):                                                                                                                             # knocks
        cy, cx, r = g.integers(h // 4, h), g.integers(0, w_), g.uniform(12, 30); q = np.hypot((np.arange(h)[:, None] - cy) / 1.4, np.arange(w_)[None] - cx) / r; tilt = (np.arange(h)[:, None] - cy) / r
        a *= (1 + np.clip(1 - q, 0, 1) * np.clip(tilt, -1, 1) * .5)[..., None]
    x = np.arange(w_) / (N / 8) % 1; a *= np.where(np.abs(x - .5) < .29, 1.0, .62)[None, :, None]; a *= (1 + .10 * np.cos((x - .42) * math.tau))[None, :, None]                      # eight ribs to a block; the light comes from one side
    return a


def ribs(face, t, x0=0, x1=16, y0=0, y1=16, deep=.75, at=0):
    """Eight ribs standing on a sheet. The picture runs straight across them."""
    out = []
    for k in range(8):
        a, b = 2 * k + .42, 2 * k + 1.58
        if b <= x0 or a >= x1: continue
        a, b = max(a, x0), min(b, x1); lo, hi = at, at + deep; uv = {"n": (16 - b, 16 - y1, 16 - a, 16 - y0), "s": (a, 16 - y1, b, 16 - y0), "w": (a, 16 - y1, b, 16 - y0), "e": (16 - b, 16 - y1, 16 - a, 16 - y0)}[face]
        box = {"n": ((a, y0, lo), (b, y1, hi)), "s": ((a, y0, 16 - hi), (b, y1, 16 - lo)), "w": ((lo, y0, a), (hi, y1, b)), "e": ((16 - hi, y0, a), (16 - lo, y1, b))}[face]
        edge = lambda q: {"uv": [round(q, 2), 16 - y1, round(q + .3, 2), 16 - y0], "texture": "#" + t}
        f = {O.SKIP[face]: {"uv": [round(v, 2) for v in uv], "texture": "#" + t}}
        for s in ("ew" if face in "ns" else "ns"): f[O.SKIP[s]] = edge(max(0, uv[0] - .3))
        out.append({"from": [round(v, 3) for v in box[0]], "to": [round(v, 3) for v in box[1]], "faces": f})
    return out


def lettering(size, lines, colour):
    """Put on with a wide brush by somebody in a hurry, and running."""
    w_, h = size; im = Image.new("RGBA", size)
    for text, y, high, wide in lines: im.alpha_composite(G.scrawl(size, text, colour, area=(w_ * (1 - wide) / 2, h * y, w_ * wide, h * high), wide=7))
    a = np.asarray(im, float).copy(); al = a[..., 3] / 255; run = al.copy(); thread = np.repeat(up(rng.random((2, 64)), 2, w_)[:1], h, 0)
    for q in range(2, 58, 2): run = np.maximum(run, np.roll(al, q, 0) * (thread > .84 + .12 * q / 58))
    a[..., :3] = np.array(colour[:3]) * (.8 + .3 * soft(h, w_, 7))[..., None]; a[..., 3] = 255 * np.clip(run * (.8 + .5 * soft(h, w_, 4)), 0, .97)
    return Image.fromarray(a.clip(0, 255).astype("uint8"))


def caution(h=24, w_=256, word="CAUTION"):
    """A length of caution tape."""
    im = Image.new("RGB", (w_, h), (198, 164, 44)); d = ImageDraw.Draw(im); f = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", int(h * .82))
    for x in range(0, w_, 128): d.text((x + 64, h / 2), word, font=f, fill=(28, 26, 24), anchor="mm")
    a = np.asarray(im, float) * (.72 + .4 * soft(h, w_, 9))[..., None]; return over(a, np.clip(soft(h, w_, 6) * 1.6 - .8, 0, 1) * .5, (120, 108, 84))


def doors():
    W2, H3 = 2 * N, 3 * N; size = (W2, H3); ink = (26, 26, 28)
    paints = [[], [G.mural(size, "GRUB", G.MURAL[1]), G.scrawl(size, "SKIV", ink, area=(26, 250, 190, 70), wide=7)],
              [G.scrawl(size, "OBLO", (48, 74, 132), area=(30, 40, 200, 90), wide=9), G.scrawl(size, "NEK", (128, 40, 42), area=(90, 150, 130, 70), wide=8), G.hollow_word(size, "FUM", ink, area=(24, 230, 205, 105), wide=6)],
              [G.mural(size, "ZAB", G.MURAL[4]), G.scrawl(size, "OUT", (228, 226, 216), area=(60, 262, 150, 80), wide=9)],
              [lettering(size, (("PLEASE", .07, .11, .84), ("NO", .27, .12, .4), ("DONT", .48, .13, .88), ("OPEN", .70, .12, .74)), (128, 16, 14))]]
    for v, paint in enumerate(paints):
        a = sheet(H3, W2, paint, (.75, .4, .5, .4, .6)[v], v)
        for part in range(6): col, row = part % 2, 2 - part // 2; img(f"fisher_mill_sliding_door_{v}_{part}", a[row * N:row * N + N, col * N:col * N + N])
    obj("caution", np.tile(caution(16, 128), (8, 1, 1)))                                 # (a square picture, eight rows of the same)
    # the tape across a shut one: three lengths, one of them hanging
    for part in range(6):
        col, row = part % 2, part // 2; tape = []
        lines = (((33, 41), (-1, 27)), ((33, 20), (-1, 30)), ((33, 26), (18, 25)), ((18, 25), (15.2, 9)))                                                    # on a door 32 wide and 48 high, x growing to the left as you face it
        ox, oy = (16 if col == 0 else 0), row * 16
        for n, (p, q) in enumerate(lines):
            L = math.dist(p, q); c = 18 if L > 20 else 4
            for k in range(c):                                                                          # cut into lengths, each in the block it's in
                a, b = [(p[i] + (q[i] - p[i]) * k / c, p[i] + (q[i] - p[i]) * (k + 1) / c) for i in (0, 1)]; mx, my = (a[0] + a[1]) / 2, (b[0] + b[1]) / 2
                if not (ox <= mx < ox + 16 and oy <= my < oy + 16): continue
                half = L / c / 2 + .06; ang = math.degrees(math.atan2(q[1] - p[1], q[0] - p[0])); x, y, z = mx - ox, my - oy, 12.62 - n * .05; u = k % 6 * 16 / 6
                tape.append({"from": [round(x - half, 3), round(y - .85, 3), z], "to": [round(x + half, 3), round(y + .85, 3), z + .02], "faces": {f: {"uv": [round(u + 16 / 6, 2), 0, round(u, 2), 2], "texture": "#caution"} for f in ("north", "south")}, "rotation": {"origin": [round(x, 3), round(y, 3), z], "x": 0, "y": 0, "z": round(ang, 2)}})
        for v in range(5):
            tex = {"p": f"backrooms:block/fisher_mill_sliding_door_{v}_{part}", "back": f"backrooms:block/fisher_mill_sliding_door_0_{part ^ 1}"}; e = panel(col, row, v)
            raw(f"fisher_mill_sliding_door_{v}_{part}", tex, e); raw(f"fisher_mill_sliding_door_{v}_{part}_taped", tex, e + tape)


def wave(x0, x1, y0, y1):
    """Corrugated sheet: eight waves to a block, each made of steps out from the valley to the crest, the picture running straight across them."""
    out = []
    for k in range(8):
        for lo, hi, z in ((0, 2, 14.9), (.28, 1.72, 14.62), (.46, 1.54, 14.34), (.68, 1.32, 14.12)):
            a, b = max(x0, 2 * k + lo), min(x1, 2 * k + hi)
            if b - a < .05: continue
            uv = lambda p, q: [round(16 - q, 3), 16 - y1, round(16 - p, 3), 16 - y0]; f = {"north": {"uv": uv(a, b), "texture": "#p"}}
            for n, p in (("west", a), ("east", b - .2)):
                if lo: f[n] = {"uv": uv(p, p + .2), "texture": "#p"}
            out.append({"from": [round(a, 3), y0, z], "to": [round(b, 3), y1, z + .3], "faces": f})
    return out


def panel(col, row, v):
    """One block of a door 2 wide and 3 high, as you face it (x grows to your left; column 0 is on your left): a frame of black steel channel with the
    sheet bolted into it, cross rails, a pull handle, straps up to its own wheels, and what years of being dragged about have done to it."""
    left = col == 0; out = 16 if left else 0; ed = 1.7; X0, X1 = (0, 16 - ed) if left else (ed, 16); Y0, Y1 = (1.9 if row == 0 else 0), (16 - ed if row == 2 else 16)
    e = wave(X0, X1, Y0, Y1) + [{"from": [0, 0, 15.3], "to": [16, 16, 15.5], "faces": {"south": {"uv": [0, 0, 16, 16], "texture": "#back"}}}]
    # the channel round it: a web on the outside, a lip front and back
    sx = lambda a, b: (16 - b, 16 - a) if left else (a, b)                                              # measured in from its outer edge
    def E(a, b, y0, y1, z0, z1, t, skip=""): p, q = sx(a, b); return B(p, y0, z0, q, y1, z1, t, skip)
    up_ = "" if row == 2 else "u"; dn = "" if row == 0 else "d"
    e += [E(0, .4, 0, 16, 13.1, 15.8, "dark", up_ + dn), E(.4, ed, 0, 16, 13.1, 13.5, "dark", up_ + dn), E(.4, ed, 0, 16, 15.5, 15.8, "dark", up_ + dn)]
    for y in (3.5, 8, 12.5): e += bolts("n", [(sx(1.05, 1.05)[0], y)], 13.1, "bare", .34)
    seam = "e" if left else "w"
    if row == 0:
        e += [B(0, 0, 13.1, 16, .4, 15.8, "dark", seam), B(0, .4, 13.1, 16, 1.9, 13.5, "dark", seam)] + bolts("n", [(x, 1.15) for x in (2.6, 5.8, 9, 12.2)], 13.1, "bare", .34)
        e += [E(2.2, 5.4, -.02, 3.4, 12.7, 13.1, "iron"), E(2.6, 5, 0, 1, 12, 12.7, "iron")] + bolts("n", [(sx(k, k)[0], 2.6) for k in (2.9, 4.7)], 12.7, "bare", .3)                     # a rubbing shoe at the foot
    if row == 2:
        e += [B(0, 14.3, 13.1, 16, 15.6, 13.5, "dark", seam), B(0, 15.6, 13.1, 16, 16, 15.8, "dark", seam)] + bolts("n", [(x, 14.95) for x in (2.6, 12.2)], 13.1, "bare", .34)
        # a strap bolted down the front, up over the rail to a grooved wheel that rides on it
        p, q = sx(5.2, 7.8); m = (p + q) / 2
        foot = 12.6 if v == 4 else 6.6                                                                   # (short on the den's, clear of what's painted there)
        e += [B(p, foot, 12.7, q, 16, 13.1, "iron", "u"), B(p, 16, 12.7, q, 31, 13.1, "iron", "d")] + bolts("n", [(m, y) for y in (8, 10.6, 13.6) if y > foot], 12.7, "bare", .42)
        for z0, z1, r in ((13.25, 13.55, 2.3), (13.55, 14.45, 1.75), (14.45, 14.75, 2.3)): e += C("z", m, 31.4 - 1.75, r, "iron" if r > 2 else "bare", z0, z1, 16)
        e += C("z", m, 31.4 - 1.75, .75, "dark", 12.4, 13.3) + bolts("n", [(m, 31.4 - 1.75)], 12.4, "bare", .4)
    if row == 1:
        for y in (1.2,): e += [E(ed, 16, y, y + 1.9, 13.5, 13.9, "dark", "")] + bolts("n", [(sx(k, k)[0], y + .95) for k in (3.6, 7.6, 11.6, 14.8)], 13.5, "bare", .32)          # a flat bar across
        if col == 1:                                                                                  # the handle, where your hand goes: a bent bar on two plates, the paint gone off it
            e += [B(4, 4.3, 13.3, 7, 6.5, 13.9, "iron"), B(4, 11.9, 13.3, 7, 14.1, 13.9, "iron")] + bolts("n", [(4.7, 5.4), (6.3, 5.4), (4.7, 13), (6.3, 13)], 13.3, "bare", .28)
            e += bent([(5.5, 5.4, 13.6), (5.5, 5.4, 11.9), (5.5, 5.9, 11.3), (5.5, 12.5, 11.3), (5.5, 13, 11.9), (5.5, 13, 13.6)], .5, "bare")
        else:                                                                                         # the hasp on the other edge, its pin hanging on a chain
            e += [B(11.6, 7.4, 12.9, 16.6, 9.6, 13.1, "iron"), B(12.6, 8, 12, 13.2, 9, 12.9, "bare"), B(14, 8, 12, 14.6, 9, 12.9, "bare")] + bolts("n", [(15.4, 8), (15.4, 9)], 12.9, "bare", .26) + bent([(12.9, 8, 12.2), (12.6, 6.6, 12.7), (12.9, 5.4, 12.8), (12.8, 4.2, 12.9)], .16, "bare", 4) + C("y", 12.8, 12.8, .3, "bare", 2.6, 4.3)
    # patches and damage, not the same on every door
    if (v, part_of(col, row)) in ((0, 3), (2, 0), (3, 5), (1, 2)):
        a, b, c, d = {0: (3, 6.4, 9.4, 12.4), 2: (4.2, 5.4, 11, 11.8), 3: (3.4, 3, 9.6, 6.2), 1: (6, 9.4, 12, 14.2)}[v]
        e += [{**B(a, b, 13.62, c, d, 14.1, "rust" if v % 2 else "galv"), "rotation": {"origin": [(a + c) / 2, (b + d) / 2, 14], "axis": "z", "angle": (3, -4, 5, -2)[v]}}] + bolts("n", [(x, y) for x in (a + .7, c - .7) for y in (b + .7, d - .7)], 13.62, "dark", .3)
    if (v, part_of(col, row)) in ((1, 0), (3, 1), (0, 1), (4, 1)):                                    # the sheet torn loose at the bottom and curling out
        for k in range(3):
            a = (4 + k * 2.1); q = B(a, 1.6, 13.2 - k * .02, a + 2, 6.2 - k * .9, 13.4 - k * .02, "galv"); q["faces"]["north"] = {"uv": [16 - a - 2, 9.8 + k * .9, 16 - a, 14.4], "texture": "#p"}
            q["rotation"] = {"origin": [a, 6.2 - k * .9, 13.9], "axis": "x", "angle": (22.5, 16, 9)[k]}; e.append(q)
    return e


def part_of(col, row): return col + 2 * row


def frames():
    """Steel channel painted yellow, rubbed bare and black where everything that went through has caught it."""
    obj("frame_yellow", metal((188, 156, 44), 64, .34, .14, False, .1)); y = "frame_yellow"
    post = lambda s: [B((a0 if s else 16 - a1), 0, z0, (a1 if s else 16 - a0), 16, z1, y, "") for a0, a1, z0, z1 in ((0, .7, 5.6, 10.4), (.7, 2.2, 5.6, 6.3), (.7, 2.2, 9.7, 10.4))]
    for n, s in (("post_a", 1), ("post_b", 0)):
        x = 1.45 if s else 14.55; put("fisher_mill_door_trim_" + n, post(s) + bolts("n", [(x, 3), (x, 13)], 5.6, "iron", .3) + bolts("s", [(x, 3), (x, 13)], 10.4, "iron", .3) + [B(.7 if s else 14.6, 7.4, 6.3, 1.4 if s else 15.3, 8, 9.7, y)])
    put("fisher_mill_door_trim_top", [B(0, 15.3, 5.6, 16, 16, 10.4, y), B(0, 13.8, 5.6, 16, 15.3, 6.3, y), B(0, 13.8, 9.7, 16, 15.3, 10.4, y), B(7.6, 13.9, 6.3, 8.2, 15.3, 9.7, y)] + bolts("n", [(3, 14.6), (13, 14.6)], 5.6, "iron", .3) + bolts("s", [(3, 14.6), (13, 14.6)], 10.4, "iron", .3))


def floor_tape():
    """Caution tape that has come down and been kicked about: it lies in twists. Three of them."""
    for v in range(3):
        g = np.random.default_rng(60 + v); e = []
        for s in range(2 + (v == 2)):
            x, z, a = g.uniform(-3, 6), g.uniform(1, 15), g.uniform(-.7, .7); pts = []; n = 10 + int(g.integers(0, 7)) - 4 * s
            for k in range(n): pts.append((float(np.clip(x, -12, 28)), .15 + s * .1 + .9 * max(0, math.sin(k * 1.3 + s * 2)) * g.random(), float(np.clip(z, -12, 28)))); a += g.normal(0, .5); x += math.cos(a) * 2; z += math.sin(a) * 2
            for k, (p, q) in enumerate(zip(pts, pts[1:])):
                L = max(.2, math.dist(p, q)); m = [round((p[i] + q[i]) / 2, 3) for i in range(3)]; u = k % 6 * 16 / 6
                e.append({"from": [round(m[0] - L / 2 - .12, 3), m[1], round(m[2] - .85, 3)], "to": [round(m[0] + L / 2 + .12, 3), m[1] + .03, round(m[2] + .85, 3)], "faces": {f: {"uv": [round(u, 2), 0, round(u + 16 / 6, 2), 2], "texture": "#caution"} for f in ("up", "down")},
                          "rotation": {"origin": m, "x": round(float(20 * math.sin(k * 1.1 + v)), 1), "y": round(-math.degrees(math.atan2(q[2] - p[2], q[0] - p[0])), 1), "z": round(math.degrees(math.asin((q[1] - p[1]) / L)), 1)}})
        put("fisher_mill_fallen_tape" + (f"_{v}" if v else ""), e)
    w(R + "blockstates/fisher_mill_fallen_tape.json", {"variants": {"": [{"model": "backrooms:block/fisher_mill_fallen_tape" + n, **({"y": y} if y else {})} for n in ("", "_1", "_2") for y in (0, 90, 180, 270)]}})


def walls():
    """Corrugated wall: a full block with real ribs on its sides."""
    size = (N, N); art = {"": [], "_tagged_1": [G.scrawl(size, "TOV", (38, 88, 130), area=(10, 34, 104, 56), wide=8)], "_tagged_2": [G.hollow_word(size, "NUB", (28, 28, 30), area=(8, 26, 108, 66), wide=6), G.scrawl(size, "ek", (134, 44, 42), area=(70, 88, 44, 30), wide=5)]}
    for k, (n, p) in enumerate(list(art.items()) + [(f"_{q}", []) for q in range(1, 6)]):
        img("fisher_mill_corrugated" + n, sheet(N, N, p, (.3, .3, .3, -.1, .2, -.3, .45, -.5)[k], 20 + k, foot=0)); full = {f: {"uv": [0, 0, 16, 16], "texture": "#p"} for f in ("north", "south", "east", "west")}
        e = [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {**{f: {**v, "cullface": f} for f, v in full.items()}, **{f: {"uv": [0, 0, 16, 2], "texture": "#p", "cullface": f} for f in ("up", "down")}}}]                                                 # the block itself is whole, or you'd see past the edges of its neighbours; the ribs stand out from it
        for f in "nsew": e += ribs(f, "p", deep=.7, at=-.7)
        raw("fisher_mill_corrugated" + n, {"p": "backrooms:block/fisher_mill_corrugated" + n}, e)
    w(R + "blockstates/fisher_mill_corrugated.json", {"variants": {"": [{"model": "backrooms:block/fisher_mill_corrugated" + q, "weight": g} for q, g in (("", 2), ("_1", 3), ("_2", 2), ("_3", 4), ("_4", 1), ("_5", 5))]}})


# ------------------------------------------------------------------ moss
def moss():
    n = 64; g = np.random.default_rng(909); a = np.ones((n, n, 1)) * np.array((60, 70, 40.)); a *= (.62 + .5 * soft(n, n, 12, g) + .32 * soft(n, n, 3, g))[..., None]; a = over(a, np.clip(soft(n, n, 8, g) * 2 - 1.1, 0, 1) * .7, (98, 104, 52)); a = over(a, np.clip(soft(n, n, 10, g) * 2 - 1.3, 0, 1) * .6, (70, 58, 36))
    im = Image.fromarray(a.clip(0, 255).astype("uint8")); d = ImageDraw.Draw(im)
    for _ in range(900): x, y = g.uniform(0, n, 2); q = g.uniform(.6, 1.6); t = g.uniform(0, math.tau); d.line([(x, y), (x + math.cos(t) * 1.5, y + math.sin(t) * 1.5)], fill=tuple(int(min(255, v * q)) for v in (72, 82, 44)))
    a = np.asarray(im, float); obj("moss", a); yy, xx = np.mgrid[0:n, 0:n]; r = np.hypot(xx - 31.5, yy - 31.5) / 32; edge = soft(n, n, 6, g) * .7 + soft(n, n, 3, g) * .4
    obj("moss_mat", np.dstack([a * .85, (edge + .35 - r * .75 > .22) * 255.]))
    for v in range(4): e_ = soft(n, n, 9, g) * .7 + soft(n, n, 3, g) * .45; tail = np.repeat(up(g.random((2, 20)), 2, n)[:1], n, 0); obj(f"moss_wall_{v}", np.dstack([a * .8, ((e_ > .40 + .3 * np.clip(yy / n - .55, 0, 1) + .55 * np.clip(np.maximum(np.abs(xx - 31.5) / 32, (31.5 - yy) / 32) - .5, 0, 1) ** 1.2) | (tail > .74) & (np.abs(xx - 31.5) < 22) & (yy > 14) & (yy < n * (.5 + tail * .5))) * 255.]))
    # the carpet: a mat with cushions growing on it
    for v in range(3):
        g = np.random.default_rng(910 + v); e = [{"from": [0, .12, 0], "to": [16, .12, 16], "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#moss_mat"}}}]
        for _ in range(9):
            x, z = g.normal(8, 3.6, 2); r = g.uniform(.9, 2.4); h = r * g.uniform(.3, .5)
            for q, (k, t) in enumerate(((1, .45), (.8, .8), (.5, 1))): e.append(B(x - r * k, 0, z - r * k, x + r * k, h * t, z + r * k, "moss", "d", ("y", 45 if q % 2 else 0)))
        for _ in range(12): x, z = g.uniform(1, 15, 2); h = g.uniform(.6, 1.6); e.append(B(x - .1, 0, z - .1, x + .1, h, z + .1, "moss", "d", ("y", 45 if g.random() < .5 else 0)))
        put("fisher_mill_moss_carpet" + (f"_{v}" if v else ""), e)
    w(R + "blockstates/fisher_mill_moss_carpet.json", {"variants": {"": [{"model": "backrooms:block/fisher_mill_moss_carpet" + n_, **({"y": y} if y else {})} for n_ in ("", "_1", "_2") for y in (0, 90, 180, 270)]}})
    # on a wall: a skin of it, pads standing off it and threads hanging down
    for v in range(4):
        g = np.random.default_rng(930 + v); e = [D("n", 0, 0, 16, 16, 15.88, f"moss_wall_{v}")]
        for _ in range(13):
            x, y = g.uniform(1, 15), min(15, 16 * g.random() ** .6); r = g.uniform(.6, 1.9); dp = r * g.uniform(.3, .5); e += [B(x - r, max(0, y - r * .8), 16 - dp * .6, x + r, min(16, y + r * .7), 15.98, "moss", "s"), B(x - r * .6, max(0, y - r * .5), 16 - dp, x + r * .6, min(16, y + r * .4), 15.98, "moss", "s")]
            if g.random() < .7: L = g.uniform(1.5, 6); e.append(B(x - .14, max(0, y - r - L), 15.5, x + .14, y, 15.75, "moss"))
        put(f"fisher_mill_moss_drape_{v}", e)
    # hanging: a clump at the top with long strands that sway apart
    for v in range(4):
        g = np.random.default_rng(950 + v); e = []
        for _ in range(7): x, z = g.normal(8, 2.2, 2); r = g.uniform(1, 2.2); e.append(B(x - r, 16 - r * .55, z - r, x + r, 16, z + r, "moss", "u", ("y", 45 if g.random() < .5 else 0)))
        for _ in range(15):
            x, z = np.clip(g.normal(8, 2.6, 2), 2, 14); L = g.uniform(4, 15.5); k = 3; y = 15.6; t = g.uniform(.12, .24)
            for q in range(k):
                x2, z2, y2 = x + g.normal(0, .35), z + g.normal(0, .35), y - L / k; c = t * (1 - q * .25); m = [round((x + x2) / 2, 3), round((y + y2) / 2, 3), round((z + z2) / 2, 3)]
                e.append({**B(m[0] - c, y2 - .05, m[2] - c, m[0] + c, y + .05, m[2] + c, "moss", "u"), "rotation": {"origin": m, "x": round(-math.degrees(math.atan2(z - z2, L / k)), 1) * -1, "y": 0, "z": round(-math.degrees(math.atan2(x - x2, L / k)), 1)}})
                x, z, y = x2, z2, y2
        put(f"fisher_mill_hanging_moss_{v}", e)


# ------------------------------------------------------------------ the pictures of her
def pictures():
    """Photographs of Momo run off on a tired office copier, from the mod's own pictures of her: soft, burnt out, streaked. Taped up, and coming away."""
    shots = (("samples/68_momo_closeup.jpg", (130, 40, 370, 360)), ("samples/65_momo_portrait.jpg", (660, 270, 1040, 777)), ("samples/61_momo_observing_close.jpg", (650, 330, 950, 730)), ("samples/188_momo_and_momolings.jpg", (470, 210, 890, 770)))
    for v, (p, box) in enumerate(shots):
        g = np.random.default_rng(80 + v); im = Image.open(p).convert("L").crop(box).resize((104, 138), Image.LANCZOS); a = np.asarray(im.filter(ImageFilter.GaussianBlur(.5)), float); lo, hi = np.percentile(a, (2, 99)); a = np.clip((a - lo) / (hi - lo), 0, 1)
        yy, xx = np.mgrid[0:138, 0:104]; vig = np.clip(1.25 - np.hypot((xx - 52) / 66, (yy - 62) / 88) ** 2, 0, 1); a = (np.clip(a * 1.35 - .22, 0, 1) ** 1.25) * (.25 + .75 * vig); a += g.normal(0, .055, a.shape); a *= 1 - .3 * (np.repeat(g.random((1, 104)), 138, 0) > .965); a += .10 * np.repeat(up(g.random((9, 2)), 138, 2)[:, :1], 104, 1) - .04
        page = np.ones((176, 128, 1)) * np.array((196, 190, 170.)); page *= (.86 + .2 * soft(176, 128, 20, g))[..., None]; page[14:152, 12:116] = (a * 205 + 18).clip(14, 226)[..., None] * np.array((1, .985, .93))
        page = over(page, np.clip(soft(176, 128, 26, g) * 1.8 - 1.05, 0, 1) * .55, (120, 98, 62)); page = over(page, (np.abs(np.mgrid[0:176, 0:128][0] - 88) < 1.2) * .35, (120, 112, 96)); sq = Image.fromarray(page.clip(0, 255).astype("uint8")).resize((128, 128), Image.LANCZOS); img(f"fisher_mill_momo_poster_{v}", np.asarray(sq, float))
        t = (-3, 2.2, 1.4, -1.6)[v]; tilt = lambda q: {**q, "rotation": {"origin": [8, 8, 15.7], "x": 0, "y": 0, "z": t}}; x0, x1, y0, y1 = 2.6, 13.4, 1, 15.6; cy = 4.2; uv = lambda y: round(16 * (y1 - y) / (y1 - y0), 2)
        e = [tilt({"from": [x0, cy, 15.72], "to": [x1, y1, 15.8], "faces": {"north": {"uv": [0, 0, 16, uv(cy)], "texture": "#p"}, "south": {"uv": [0, 0, 16, uv(cy)], "texture": "#paper"}, **{f: {"uv": [0, 0, 16, .3], "texture": "#paper"} for f in ("up", "down", "east", "west")}}})]
        # the foot of the sheet has come unstuck and leans out
        lean = (24, 14, 34, 18)[v]; h = cy - y0; e.append({"from": [x0, y0, 15.72], "to": [x1, cy, 15.78], "faces": {"north": {"uv": [0, uv(cy), 16, 16], "texture": "#p"}, "south": {"uv": [0, 0, 16, 5], "texture": "#paper"}}, "rotation": {"origin": [8, cy, 15.75], "x": lean, "y": 0, "z": t}})
        for x, y, a_ in ((x0 + .6, y1 - .3, 38), (x1 - .6, y1 - .3, -34)) + (((x0 + .2, 8, 8),) if v % 2 else ()): e.append({"from": [round(x - 1.3, 2), round(y - .5, 2), 15.66], "to": [round(x + 1.3, 2), round(y + .5, 2), 15.7], "faces": {"north": {"uv": [0, 0, 16, 6], "texture": "#old_tape"}}, "rotation": {"origin": [round(x, 2), round(y, 2), 15.68], "x": 0, "y": 0, "z": a_}})
        raw(f"fisher_mill_momo_poster_{v}", {"p": f"backrooms:block/fisher_mill_momo_poster_{v}"}, e)
    a = np.ones((32, 32, 1)) * np.array((186, 168, 112.)) * (.85 + .25 * soft(32, 32, 6))[..., None]; obj("old_tape", a)


# ------------------------------------------------------------------ the crawl hole
H = 512
yy, xx = np.mgrid[0:H, 0:H]
ANG = np.arctan2(yy - H * .98, xx - H * .5)
DIST = np.hypot((xx - H * .5) / 1.02, (yy - H * .98) / 1.02)


def opening(scale, seed, rough=.05):
    """Where the hole is, in a layer of the wall."""
    g = np.random.default_rng(seed); r = H * .455 * scale * (1 + .06 * np.sin(ANG * 7 + 1.3 + seed) + .05 * np.sin(ANG * 13 + .4 * seed) + .03 * np.sin(ANG * 29 + seed)); return DIST - r - (soft(H, H, 26, g) - .5) * H * rough * 1.4 - (soft(H, H, 7, g) - .5) * H * rough * .6


def crawl():
    cut = opening(1, 1); g = np.random.default_rng(5)
    grime = np.clip(1 - np.clip(cut, 0, None) / (H * .13), 0, 1) ** 1.6                          # where everybody's sleeves have rubbed it
    rough = lambda c, f=6: np.ones((H, H, 1)) * np.array(c, float) * (.72 + .3 * soft(H, H, 40, g) + .28 * soft(H, H, f, g))[..., None]
    def front(base, torn):
        a = np.asarray(Image.fromarray(base.clip(0, 255).astype("uint8")).resize((H, H), Image.LANCZOS), float); a = over(a, grime * .5, (66, 52, 34)); lip = np.clip(1 - np.abs(cut - H * .012 * (soft(H, H, 14, g) + .4)) / (H * .014), 0, 1); a = over(a, (cut < H * .022 * soft(H, H, 12, g) * 1.6) * .92, torn)
        for _ in range(9):                                                                        # cracks running off from it
            t = g.uniform(-math.pi * .95, -math.pi * .05); r = H * .44; im = Image.new("L", (H, H)); pts = []; q = t
            for k in range(8): pts.append((H * .5 + math.cos(q) * r, H * .98 + math.sin(q) * r)); r += H * g.uniform(.012, .035); q += g.normal(0, .05)
            ImageDraw.Draw(im).line(pts, fill=150, width=2); a = over(a, np.asarray(im, float) / 255, (60, 48, 34))
        return np.dstack([a, (cut > 0) * 255.])
    def layer(name, a, d, shade): a = a * (1 - shade * np.clip(1 - d / (H * .3), 0, 1))[..., None]; img(name, np.dstack([a, (d > 0) * 255.]))
    # behind the paper: plasterboard's broken edge, then lath, then the dark
    layer("crawl_plaster", over(rough((196, 190, 176)), np.clip(soft(H, H, 30, g) * 1.6 - .8, 0, 1) * .5, (120, 104, 80)), opening(.93, 1), .25)
    lath = rough((112, 84, 54), 5); lath *= np.where((yy % 64) < 50, 1, .22)[..., None]; lath = over(lath, np.clip(soft(H, H, 18, g) * 2.4 - 1.5, 0, 1), (170, 164, 150)); layer("crawl_lath", lath, opening(.86, 1, .07), .4)
    blk = rough((132, 130, 124)); blk = over(blk, ((yy % 256) < 14) * .7, (84, 82, 78)); layer("crawl_block", blk, opening(.93, 1, .06), .25); core = rough((92, 90, 86), 4); layer("crawl_core", core, opening(.85, 1, .08), .4)
    brk = rough((104, 58, 44)); layer("crawl_brick", brk, opening(.93, 1, .06), .3)
    n = 128; t = np.ones((n, n, 1)) * np.array((74, 62, 48.)) * (.6 + .45 * soft(n, n, 18, g) + .3 * soft(n, n, 4, g))[..., None]; img("crawl_tunnel", t * np.linspace(1, .12, n)[:, None, None])                        # top of the picture is by the mouth
    img("crawl_dark", np.ones((16, 16, 3)) * np.array((7, 6, 5)))
    g2 = np.random.default_rng(21)
    def model(name, face, side, top, l1, l2, bits, old):
        tex = {"front": face, "side": side, "top": top, "l1": "backrooms:block/" + l1, "l2": "backrooms:block/" + l2, "tunnel": "backrooms:block/crawl_tunnel", "black": "backrooms:block/crawl_dark"}
        full = lambda t, f: {"uv": [0, 0, 16, 16], "texture": "#" + t, "cullface": f}
        e = [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {"north": full("front", "north"), "south": full("side", "south"), "east": full("side", "east"), "west": full("side", "west"), "up": full("top", "up"), "down": full("top", "down")}}]
        for t, z in (("l1", .9), ("l2", 2.6)): e.append({"from": [0, 0, z], "to": [16, 16, z], "faces": {"north": {"uv": [0, 0, 16, 16], "texture": "#" + t}}})
        in_ = lambda a, b, f, uv, r=0: {"from": a, "to": b, "faces": {f: {"uv": uv, "texture": "#tunnel", **({"rotation": r} if r else {})}}}
        e += [in_([0, .02, -.2], [16, .02, 15.9], "up", [0, 0, 16, 16]), in_([0, 9, 0], [16, 9, 15.9], "down", [0, 16, 16, 0]), in_([.02, 0, 0], [.02, 9, 15.9], "east", [0, 0, 16, 9], 90), in_([15.98, 0, 0], [15.98, 9, 15.9], "west", [0, 0, 16, 9], 270), {"from": [0, 0, 15.8], "to": [16, 9, 15.8], "faces": {"north": {"uv": [0, 0, 16, 16], "texture": "#black"}}}]
        for _ in range(17):                                                                      # what was knocked out of it, on the sill and the floor in front
            x, z, r = g2.uniform(1.4, 14.6), g2.uniform(-2.6, 2.2), g2.uniform(.2, .85); e.append({**B(x - r, 0, z - r * .8, x + r, r * g2.uniform(.5, 1), z + r * .8, bits[int(g2.integers(0, len(bits)))], "d"), "rotation": {"origin": [round(x, 2), 0, round(z, 2)], "x": 0, "y": round(float(g2.uniform(-90, 90)), 1), "z": 0}})
        if old:                                                                                  # ends of lath sticking into it, and tongues of paper curling off
            for x, y, x2, y2 in ((1.6, 4.6, 4.4, 4.3), (14.8, 3, 11.9, 3.5), (13.6, 5.6, 11.6, 5.1), (6.2, 8.6, 6.8, 6.4), (2, 2.1, 3.6, 2.2)): e += rod((x, y, 1.9), (x2, y2, 1.4), .24, "wood", 4)
            for x, y, a, b in ((3.4, 5.9, 40, 52), (8.2, 7.4, 4, -60), (12.4, 6.1, -38, 44)): e.append({"from": [x - 1, y - 1.9, -.05], "to": [x + 1, y, -.05], "faces": {"north": {"uv": [2, 1, 6, 5], "texture": "#side"}, "south": {"uv": [2, 1, 6, 5], "texture": "#l1"}}, "rotation": {"origin": [x, y, -.05], "x": abs(b), "y": 0, "z": a}})
        else:
            for x, y, x2, y2 in ((1.2, 5, 4, 4.4), (14.9, 4.2, 12.4, 4.6), (9, 8.8, 9.3, 6.7)): e += rod((x, y, 2), (x2, y2, 1.5), .17, "rust", 4)
        raw(name, tex, e)
    for i, name in enumerate(PAPERS):
        s = "" if i == 0 else f"_{i}"; img("crawl_hole" + s, front(np.asarray(Image.open(BLK + name + "_baseboard.png").convert("RGB"), float), (206, 200, 184)))
        model("crawl_hole" + s, "backrooms:block/crawl_hole" + s, f"backrooms:block/{name}_baseboard", f"backrooms:block/{name}", "crawl_plaster", "crawl_lath", ("white", "p_white", "wood", "white"), True)
    m = json.load(open(R + "models/block/mill/white_0_30.json")); face = Image.open(BLK + "mill/white_0.png").convert("RGB"); q = face.size[0] / 16; f = m["elements"][0]["faces"]["east"]["uv"]; tile = face.crop([int(min(f[0], f[2]) * q), int(min(f[1], f[3]) * q), int(max(f[0], f[2]) * q), int(max(f[1], f[3]) * q)])
    img("mill/crawl_side", np.asarray(tile, float)); img("mill/crawl_hole", front(np.asarray(tile, float), (150, 147, 140))); img("fisher_mill_crawl_hole", front(np.asarray(Image.open(BLK + "fisher_mill_brick.png").convert("RGB"), float), (118, 72, 56)))
    model("mill/crawl_hole", "backrooms:block/mill/crawl_hole", "backrooms:block/mill/crawl_side", "backrooms:block/mill/crawl_side", "crawl_block", "crawl_core", ("white", "motor_grey", "motor_grey"), False)
    model("fisher_mill_crawl_hole", "backrooms:block/fisher_mill_crawl_hole", "backrooms:block/fisher_mill_brick", "backrooms:block/fisher_mill_brick", "crawl_brick", "crawl_core", ("rust", "motor_grey"), False)
    turn = lambda m, y: {"model": "backrooms:block/" + m, **({"y": y} if y else {})}
    w(R + "blockstates/crawl_hole.json", {"variants": {f"facing={f},paper={i}": turn("crawl_hole" + (f"_{i}" if i else ""), y) for f, y in ROT.items() for i in range(16)}})
    w(R + "blockstates/fisher_mill_crawl_hole.json", {"variants": {f"facing={f},paper={i}": turn("mill/crawl_hole" if i == 1 else "fisher_mill_crawl_hole", y) for f, y in ROT.items() for i in range(16)}})


if __name__ == "__main__":
    doors(); frames(); floor_tape(); walls(); moss(); pictures(); crawl()
    print("doors, frames, tape, corrugated walls, moss, pictures and crawl holes written")
