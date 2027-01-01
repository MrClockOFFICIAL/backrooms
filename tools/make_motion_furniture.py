#!/usr/bin/env python3
"""Motion's furniture, all of it: kitchens, front rooms, bedrooms, bathrooms, cellars and the castle's halls. 1930s, a little worn.

    python3 tools/make_motion_furniture.py        (after make_level94.py and make_level94_interiors.py, whose furniture these replace)

The front of everything is north (z small). Same blocks, same sizes to walk into; new shapes and pictures.
"""
import json
import math
import zlib

import numpy as np
from PIL import Image, ImageDraw

from modelkit import R, ROT, Sheet, fill, grain, grid, scaled_display, soft_noise, w

S = Sheet("motion_furniture", grid=8, px=64)
lang = json.load(open(R + "lang/en_us.json"))
MATS = set()


def mat(key, col, f=None, amt=9, blot=16):
    """A material: a 16 x 16 unit swatch; a face shows a piece of it, never stretched."""
    def d(_, rng, p):
        y, x = grid(p)
        a = fill(col, p)
        a[..., :3] += grain(rng, amt, p) + ((soft_noise(rng, p, 5) - .5) * blot)[..., None]
        if f: f(a, x / p * 16, y / p * 16, rng)
        return a
    c = S.cell(key, d); MATS.add(tuple(c)); return c


def pic(key, W, H, draw, col=(0, 0, 0)):
    """A picture for one whole face, W x H units."""
    def d(_, rng, p):
        k = 24
        im = Image.new("RGB", (int(W * k), int(H * k)), col)
        draw(ImageDraw.Draw(im), W * k, H * k)
        a = fill((0, 0, 0), p); a[..., :3] = np.asarray(im.resize((p, p), Image.LANCZOS), float) + grain(rng, 6, p); return a
    return S.cell(key, d)


def timber(dark):
    def f(a, x, y, rng):
        n = np.sin(x * 3.1 + np.sin(y * .55 + x * .4) * 1.4) * 9 + np.sin(x * 9 + np.sin(y * .3) * 2) * 5
        a[..., :3] += n[..., None]
        a[(np.abs(np.sin(x * 1.3 + np.sin(y * .5) * .7)) < .05), :3] *= dark
    return f


def bricks(a, x, y, rng):
    r = np.floor(y / 2)
    m = ((y % 2) < .28) | (((x + r % 2 * 2) % 4) < .28)
    a[..., :3] *= (1 + (np.sin(r * 12.9 + np.floor((x + r % 2 * 2) / 4) * 78.2) * .16))[..., None]
    a[m, :3] = (186, 176, 158)


def flowers(petal, leaf):
    def f(a, x, y, rng):
        a[(np.sin(x * 22) + np.sin(y * 22)) > 1.5, :3] *= .9
        for i in range(12):
            cx, cy = (i % 4) * 4 + (i // 4 % 2) * 2 + 1.2, (i // 4) * 5.3 + 1.8
            for dx, dy in ((1.1, .5), (-1, .8)): a[((x - cx - dx) / .75) ** 2 + ((y - cy - dy) / .4) ** 2 < 1, :3] = leaf
            for k in range(5):
                t = k * 1.257
                a[np.hypot(x - cx - math.cos(t) * .55, y - cy - math.sin(t) * .55) < .5, :3] = petal
            a[np.hypot(x - cx, y - cy) < .32, :3] = (232, 200, 110)
    return f


def patch(a, x, y, rng):
    cols = [(196, 92, 86), (226, 206, 160), (92, 128, 158), (120, 150, 104), (232, 226, 206), (206, 150, 80)]
    for i in range(4):
        for j in range(4):
            m = (np.floor(x / 4) == i) & (np.floor(y / 4) == j)
            a[m, :3] = np.array(cols[(i * 2 + j * 3 + i * j) % 6]) * (.92 + .1 * np.sin((x + y) * 5)[m][:, None])
            if (i + j) % 2: a[m & (np.abs(x % 4 - 2) + np.abs(y % 4 - 2) < 1.2), :3] = cols[(i + j * 2 + 3) % 6]
    a[((x % 4) < .22) | ((y % 4) < .22), :3] = (246, 238, 214)


def velvet(a, x, y, rng): a[..., :3] *= (1 + .08 * np.sin(y * 1.7 + np.sin(x * .8)))[..., None]
def staves(a, x, y, rng): timber(.8)(a, x, y, rng); a[(x % 2.6) < .22, :3] *= .45
def lines(a, x, y, rng): a[(x % 1) < .3, :3] *= .8


enamel, mint, chrome = mat("enamel", (238, 234, 220), blot=8), mat("mint", (150, 190, 170), blot=10), mat("chrome", (202, 206, 210), blot=30)
black, iron, gold = mat("black", (36, 34, 35)), mat("iron", (146, 150, 156), blot=34), mat("gold", (208, 164, 66), blot=34)
oak, walnut = mat("oak", (150, 104, 62), timber(.72)), mat("walnut", (92, 58, 38), timber(.66))
brick, marble, porcelain = mat("brick", (152, 80, 62), bricks), mat("marble", (222, 216, 204), blot=24), mat("porcelain", (244, 243, 238), amt=4, blot=6)
green, rust = mat("green_floral", (98, 126, 104), flowers((214, 128, 122), (64, 92, 70))), mat("rust_floral", (150, 72, 52), flowers((226, 176, 120), (98, 44, 36)))
quilt, linen, red = mat("quilt", (230, 220, 196), patch), mat("linen", (240, 236, 222), blot=10), mat("velvet", (150, 28, 36), velvet)
stave, rope, shade = mat("stave", (136, 92, 54), staves), mat("rope", (176, 140, 90), blot=30), mat("shade", (238, 214, 166), lines)
glow, water = mat("glow", (255, 232, 168), blot=6), mat("water", (158, 196, 212), blot=26)
ember = mat("ember", (150, 60, 24), lambda a, x, y, r: a.__setitem__((np.sin(x * 4) * np.sin(y * 5) > .3, slice(0, 3)), (255, 176, 70)))


def fire(d, W, H):
    d.rectangle([0, 0, W, H], fill=(28, 16, 12))
    r = np.random.default_rng(5)
    for y in range(0, int(H), 34): d.line([0, y, W, y], fill=(44, 26, 20), width=4)
    for c, s, n in (((196, 64, 22), 1, 9), ((240, 132, 34), .75, 9), ((255, 210, 96), .48, 8)):
        for i in range(n):
            x = W * (.12 + .76 * i / (n - 1)); h = H * s * (.5 + .4 * r.random()) * (1 - abs(i / (n - 1) - .5) * .8); b = W * .075
            d.polygon([(x - b, H), (x - b * .8, H - h * .45), (x + (r.random() - .5) * 26, H - h), (x + b * .8, H - h * .4), (x + b, H)], fill=c)


def book_rows(rows, seed):
    def f(d, W, H):
        d.rectangle([0, 0, W, H], fill=(48, 30, 20))
        r = np.random.default_rng(seed)
        cols = [(132, 38, 34), (38, 66, 98), (54, 88, 58), (156, 120, 52), (92, 50, 84), (196, 184, 150), (70, 46, 34), (28, 40, 52)]
        for k in range(rows):
            y1 = H * (k + 1) / rows - 8; x = 6
            while x < W - 22:
                bw, bh = r.integers(13, 27), H / rows * (.62 + .24 * r.random())
                c = cols[r.integers(0, 8)]
                if r.random() < .08: x += 30; continue
                if x + bw > W - 4: break
                d.rectangle([x, y1 - bh, x + bw, y1], fill=c); d.line([x + 2, y1 - bh, x + 2, y1], fill=tuple(int(v * 1.35) for v in c), width=3)
                for q in (.16, .78): d.line([x, y1 - bh * (1 - q), x + bw, y1 - bh * (1 - q)], fill=(204, 172, 96), width=3)
                x += bw + 2
            d.rectangle([0, y1, W, y1 + 9], fill=(120, 80, 50))
    return f


def keys(d, W, H):
    d.rectangle([0, 0, W, H], fill=(242, 236, 218))
    n = 21
    for i in range(n + 1): d.line([W * i / n, 0, W * i / n, H], fill=(120, 112, 100), width=2)
    for i in range(n):
        if i % 7 in (0, 1, 3, 4, 5): d.rectangle([W * (i + 1) / n - 5, H * .4, W * (i + 1) / n + 5, H], fill=(22, 20, 20))


def dial(d, W, H, hands=True):
    d.rectangle([0, 0, W, H], fill=(84, 54, 36)); m = min(W, H) / 2; c = (W / 2, H / 2)
    for r, f in ((.94, (196, 154, 66)), (.86, (244, 234, 208))): d.ellipse([c[0] - m * r, c[1] - m * r, c[0] + m * r, c[1] + m * r], fill=f)
    for k in range(60):
        t = k * math.pi / 30; a, b = (.62, .8) if k % 5 == 0 else (.76, .8)
        d.line([c[0] + math.sin(t) * m * a, c[1] - math.cos(t) * m * a, c[0] + math.sin(t) * m * b, c[1] - math.cos(t) * m * b], fill=(30, 26, 24), width=7 if k % 5 == 0 else 2)
    for t, l, q in ((math.radians(95), .42, 9), (math.radians(4), .62, 6)): d.line([c[0], c[1], c[0] + math.sin(t) * m * l, c[1] - math.cos(t) * m * l], fill=(24, 20, 20), width=q)
    d.ellipse([c[0] - 9, c[1] - 9, c[0] + 9, c[1] + 9], fill=(150, 40, 30))


def painting(d, W, H):
    d.rectangle([0, 0, W, H], fill=(142, 188, 220))
    for x, y, r in ((.2, .2, 18), (.27, .17, 24), (.35, .21, 17), (.72, .13, 16), (.79, .15, 20)): d.ellipse([W * x - r * 1.6, H * y - r * .7, W * x + r * 1.6, H * y + r * .7], fill=(238, 240, 238))
    d.ellipse([-W * .3, H * .5, W * .65, H * 1.7], fill=(112, 156, 78)); d.ellipse([W * .3, H * .42, W * 1.3, H * 1.8], fill=(90, 136, 62)); d.ellipse([-W * .2, H * .72, W * 1.2, H * 2], fill=(126, 170, 84))
    d.line([W * .5, H, W * .58, H * .8, W * .5, H * .66, W * .62, H * .5], fill=(218, 204, 172), width=9)
    x, y = W * .63, H * .34
    d.rectangle([x, y, x + 44, y + 36], fill=(240, 222, 168)); d.polygon([(x - 7, y), (x + 22, y - 26), (x + 51, y)], fill=(112, 72, 50)); d.rectangle([x + 16, y + 14, x + 26, y + 36], fill=(150, 46, 38))


def rug(d, W, H):
    for i, c in enumerate(((206, 172, 104), (120, 30, 34), (206, 172, 104), (42, 58, 82), (150, 44, 42), (206, 172, 104), (120, 30, 34))):
        q = i * W * .055; d.ellipse([q, q, W - q, H - q], fill=c) if i > 3 else d.rounded_rectangle([q, q, W - q, H - q], 40, fill=c)
    for k in range(12):
        t = k * math.pi / 6; x, y = W / 2 + math.cos(t) * W * .1, H / 2 + math.sin(t) * H * .1
        d.ellipse([x - 9, y - 9, x + 9, y + 9], fill=(232, 208, 150))
    for k in range(0, int(W), 12):
        for a in (.155, .845): d.line([k, H * a, k + 6, H * a], fill=(230, 210, 160), width=4)


def jars(d, W, H):
    d.rectangle([0, 0, W, H], fill=(46, 30, 20))
    cols = [(206, 96, 40), (150, 28, 48), (106, 134, 50), (222, 184, 74), (96, 40, 84), (196, 60, 44)]
    for k in range(3):
        y1 = H * (k + 1) / 3 - 8
        for i in range(6):
            x, c = W * (.09 + .164 * i), cols[(i * 5 + k * 2) % 6]
            if (i, k) == (4, 1): continue
            d.rounded_rectangle([x - 23, y1 - 92, x + 23, y1], 10, fill=c); d.line([x - 13, y1 - 80, x - 13, y1 - 12], fill=tuple(min(255, v + 70) for v in c), width=6)
            d.rectangle([x - 18, y1 - 108, x + 18, y1 - 90], fill=(190, 188, 178)); d.rectangle([x - 15, y1 - 52, x + 15, y1 - 24], fill=(236, 226, 196))
        d.rectangle([0, y1, W, y1 + 9], fill=(122, 82, 50))


def radio(d, W, H):
    d.rectangle([0, 0, W, H], fill=(104, 66, 42)); d.rounded_rectangle([W * .1, H * .34, W * .9, H * .94], 60, fill=(168, 138, 92))
    for i in range(5): x = W * (.2 + .15 * i); d.rectangle([x - 9, H * .34, x + 9, H * .94], fill=(82, 50, 32))
    d.rounded_rectangle([W * .16, H * .06, W * .84, H * .27], 16, fill=(58, 34, 22)); d.rounded_rectangle([W * .2, H * .09, W * .8, H * .2], 10, fill=(250, 218, 138))
    for i in range(13): d.line([W * (.23 + .045 * i), H * .1, W * (.23 + .045 * i), H * (.15 if i % 3 else .18)], fill=(80, 46, 24), width=3)
    d.line([W * .56, H * .09, W * .56, H * .2], fill=(190, 34, 26), width=5)


def tapestry(d, W, H):
    d.rectangle([0, 0, W, H], fill=(118, 24, 36)); d.rectangle([12, 12, W - 12, H - 40], outline=(210, 168, 72), width=8)
    c = (W / 2, H * .42)
    for r, f in ((.33, (210, 168, 72)), (.26, (38, 52, 92)), (.12, (236, 214, 150))): d.polygon([(c[0], c[1] - H * r * .8), (c[0] + W * r, c[1]), (c[0], c[1] + H * r * .8), (c[0] - W * r, c[1])], fill=f)
    for k in range(5): x = W * (.2 + .15 * k); d.polygon([(x, H * .76), (x + 14, H * .8), (x, H * .84), (x - 14, H * .8)], fill=(210, 168, 72))
    for x in range(4, int(W), 14): d.line([x, H - 34, x, H], fill=(214, 176, 84), width=8)


def gauge(d, W, H):
    d.rectangle([0, 0, W, H], fill=(236, 232, 218)); d.ellipse([W * .5 - H * .4, H * .1, W * .5 + H * .4, H * .9], fill=(250, 248, 238), outline=(70, 70, 72), width=6); d.line([W * .5, H * .5, W * .5 + H * .22, H * .26], fill=(176, 30, 24), width=6)


fire_, books3, books2 = pic("fire", 10, 9, fire), pic("books3", 13, 28, book_rows(4, 3)), pic("plates", 12, 13, book_rows(2, 9))
keys_, clock_, paint_ = pic("keys", 14, 4, keys), pic("clock", 9, 9, dial), pic("painting", 10, 8, painting)
rug_, jars_, radio_, tap_, gauge_ = pic("rug", 20, 20, rug), pic("jars", 13, 21, jars), pic("radio", 11, 14, radio), pic("tapestry", 14, 24, tapestry), pic("gauge", 5, 3, gauge)
S.save()


def B(x0, y0, z0, x1, y1, z1, m, rot=None, light=0, **over):
    """A box; over: other pictures for some of its faces (None: no face there)."""
    dims = {"north": (x1 - x0, y1 - y0), "south": (x1 - x0, y1 - y0), "east": (z1 - z0, y1 - y0), "west": (z1 - z0, y1 - y0), "up": (x1 - x0, z1 - z0), "down": (x1 - x0, z1 - z0)}
    fc = {}
    for k, (dw, dh) in dims.items():
        c = over.get(k, m)
        if c is None: continue
        if tuple(c) in MATS:                                                 # a piece of the swatch the size of the face
            u, v = (min(16, q) / 16 * 2 for q in (dw, dh))
            h = zlib.crc32(f"{x0},{y0},{z0},{k}".encode())
            ou, ov = c[0] + (h % 97) / 97 * (2 - u), c[1] + (h // 97 % 89) / 89 * (2 - v)
            c = [ou, ov, ou + max(u, .06), ov + max(v, .06)]
        fc[k] = {"uv": [round(q, 4) for q in c], "texture": "#t"}
    e = {"from": [round(q, 3) for q in (x0, y0, z0)], "to": [round(q, 3) for q in (x1, y1, z1)], "faces": fc}
    assert all(-16 <= q <= 32 for q in e["from"] + e["to"]), e
    if rot: e["rotation"] = {"axis": rot[0], "angle": rot[1], "origin": list(rot[2])}
    if light: e["light_emission"] = light
    return e


def round_(cx, cz, r, y0, y1, m, axis="y", light=0, **over):
    """An upright eight-sided post, dish or barrel."""
    c = r * math.tan(math.pi / 8)
    return [B(cx - r, y0, cz - c, cx + r, y1, cz + c, m, light=light, **over), B(cx - c, y0 + .01, cz - r, cx + c, y1 - .01, cz + r, m, light=light, **over),
            B(cx - r, y0 + .02, cz - c, cx + r, y1 - .02, cz + c, m, ("y", 45, (cx, 0, cz)), light, **over), B(cx - r, y0 + .03, cz - c, cx + r, y1 - .03, cz + c, m, ("y", -45, (cx, 0, cz)), light, **over)]


def legs(m, y1, xs, zs, t=1.4): return [B(x - t / 2, 0, z - t / 2, x + t / 2, y1, z + t / 2, m) for x in xs for z in zs]


def flat(q):
    return [e for x in q for e in flat(x)] if isinstance(q, list) else [q]


def blk(name, title, els, scale=.8):
    els = flat(els)
    m = f"backrooms:block/{name}"
    w(R + f"models/block/{name}.json", {"parent": "minecraft:block/block", "textures": {"t": S.ref, "particle": S.ref}, "elements": els})
    w(R + f"blockstates/{name}.json", {"variants": {f"facing={f}": {"model": m, **({"y": y} if y else {})} for f, y in ROT.items()}})
    w(R + f"models/item/{name}.json", {"parent": m, "display": scaled_display(scale)})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    lang[f"block.backrooms.{name}"] = title


def seat(m, x0, x1, tall):
    """A stuffed seat: base, cushions, a buttoned back leaning a little, rolled arms, turned feet."""
    n = max(1, round((x1 - x0 - 5) / 9)); cw = (x1 - x0 - 5) / n
    e = [B(x0 + 1, 2, 2.5, x1 - 1, 6, 14, m), B(x0 + 2.2, 5.5, 11, x1 - 2.2, tall, 14, m, ("x", -7, (0, 6, 12.5))), B(x0 + 3, tall - .6, 11.4, x1 - 3, tall + .7, 13.7, m, ("x", -7, (0, 6, 12.5)))]
    for i in range(n):
        a = x0 + 2.5 + i * cw
        e += [B(a + .15, 6, 1.9, a + cw - .15, 8.2, 11.5, m), B(a + .5, 8.2, 2.4, a + cw - .5, 8.7, 11.2, m), B(a + .5, 9, 10.2, a + cw - .5, tall - 1.2, 11.4, m, ("x", -7, (0, 6, 12.5)))]
        e += [B(a + cw * q - .3, tall * s, 9.95, a + cw * q + .3, tall * s + .6, 10.4, gold, ("x", -7, (0, 6, 12.5))) for q in (.3, .7) for s in (.62, .8)]
    for a, s in ((x0, 1), (x1 - 2.6, -1)):
        e += [B(a, 2, 2.6, a + 2.6, 10.4, 13.4, m), B(a - .4, 10.2, 2.2, a + 3, 12, 13.2, m), B(a, 12, 2.6, a + 2.6, 12.6, 12.8, m), B(a + .4, 10.4, 2.05, a + 2.2, 11.8, 2.2, walnut)]
    return e + legs(walnut, 2, (x0 + 1.6, x1 - 1.6), (3.6, 13), 1.5)


# ---- the kitchen
blk("l94_stove", "Enamel Range", [
    B(1, 2.5, 3, 15, 13, 15.5, enamel), B(.6, 13, 2.4, 15.4, 14, 15.8, enamel, up=black), B(1.6, 0, 3.6, 14.4, 2.5, 15, black),
    B(2, 3.4, 2.5, 9, 9.6, 3, enamel), B(3.2, 5, 2.35, 7.8, 8, 2.5, black), B(2.6, 8.8, 1.6, 8.4, 9.3, 2.1, chrome), B(2.8, 8.8, 2, 3.2, 9.3, 2.6, chrome), B(7.8, 8.8, 2, 8.2, 9.3, 2.6, chrome),
    B(9.8, 3.4, 2.5, 14, 6.2, 3, enamel), B(9.8, 6.8, 2.5, 14, 9.6, 3, enamel), B(11.2, 5.4, 2, 12.6, 5.8, 2.5, chrome), B(11.2, 8.8, 2, 12.6, 9.2, 2.5, chrome),
    [B(x - .6, 10.8, 1.7, x + .6, 12, 3, black) for x in (2.8, 4.9, 11.1, 13.2)], B(6.4, 10.4, 2.7, 9.6, 12.4, 3, enamel, north=gauge_),
    B(1, 14, 13.4, 15, 21, 15.8, enamel), B(.6, 21, 11.4, 15.4, 22, 15.8, enamel), B(1.5, 20, 12.4, 14.5, 20.4, 12.8, chrome),
    [round_(x, z, 1.9, 14, 14.35, iron) for x in (4.4, 11.6) for z in (5.4, 10.4)],
    round_(4.4, 10.4, 1.7, 14.35, 17.2, chrome), B(4, 17.2, 10, 4.8, 18, 10.8, black), B(5.8, 16, 10, 7.4, 16.6, 10.8, chrome)], .7)
blk("l94_sink_counter", "Kitchen Sink", [
    B(0, 1.5, 3, 16, 12.6, 16, mint), B(.4, 0, 4, 15.6, 1.5, 16, black), B(0, 12.6, 2.2, 3, 14, 16, enamel), B(13, 12.6, 2.2, 16, 14, 16, enamel), B(3, 12.6, 2.2, 13, 14, 4, enamel), B(3, 12.6, 12, 13, 14, 16, enamel),
    B(3, 10.5, 4, 13, 11, 12, porcelain), B(3, 11, 4, 3.3, 13.9, 12, porcelain), B(12.7, 11, 4, 13, 13.9, 12, porcelain), B(3, 11, 11.7, 13, 13.9, 12, porcelain), B(3, 11, 4, 13, 13.9, 4.3, porcelain), B(3.3, 11.6, 4.3, 12.7, 11.9, 11.7, water),
    B(0, 14, 15, 16, 17, 16, enamel), B(7.4, 14, 13, 8.6, 18.2, 14.2, chrome), B(7.55, 17.4, 8.4, 8.45, 18.3, 13.4, chrome), B(7.55, 16.4, 8.4, 8.45, 17.4, 9.2, chrome), [B(x, 14, 13, x + 1, 15.4, 14, chrome) for x in (5, 10)], [B(x - .6, 15.2, 13.2, x + 1.6, 15.7, 13.8, porcelain) for x in (5, 10)],
    [[B(x, 2.6, 2.5, x + 6.6, 11.6, 3, mint), B(x + .9, 3.5, 2.3, x + 5.7, 10.7, 2.5, enamel)] for x in (.9, 8.5)], B(6.4, 6.4, 1.8, 7, 7.8, 2.4, chrome), B(9, 6.4, 1.8, 9.6, 7.8, 2.4, chrome), round_(2, 13.4, .7, 14, 15.6, glow)])
blk("l94_cupboard", "Kitchen Hutch", [
    B(1, 1.4, 4.4, 15, 12, 15.4, mint), B(1.6, 0, 5, 14.4, 1.4, 15, walnut), B(.5, 12, 3.6, 15.5, 13.2, 15.6, oak),
    [[B(x, 2.2, 3.9, x + 5.9, 8.4, 4.4, mint), B(x + .8, 3, 3.7, x + 5.1, 7.6, 3.9, enamel)] for x in (1.8, 8.3)], [[B(x, 9, 3.9, x + 5.9, 11.4, 4.4, mint), B(x + 2.3, 10, 3.3, x + 3.6, 10.5, 3.9, chrome)] for x in (1.8, 8.3)], [B(x, 5, 3.2, x + .6, 6.4, 3.7, chrome) for x in (6.9, 8.5)],
    B(1, 13.2, 10, 2, 28, 15.4, mint), B(14, 13.2, 10, 15, 28, 15.4, mint), B(2, 13.2, 14.6, 14, 28, 15.4, mint), [B(2, y, 10.4, 14, y + .7, 14.6, mint) for y in (17.6, 22.4)],
    B(.4, 28, 9.4, 15.6, 29.2, 15.6, mint), B(1.4, 29.2, 10.4, 14.6, 30, 15.4, mint),
    [[B(x - 1.7, y, 13.6, x + 1.7, y + 3.4, 14, porcelain), B(x - 1.1, y + .6, 13.45, x + 1.1, y + 2.8, 13.6, water)] for x in (4.2, 8, 11.8) for y in (18.4, 23.2)],
    [B(x - .8, y, 11.2, x + .8, y + 1.5, 12.6, c) for x, y, c in ((4, 18.3, red), (7.4, 18.3, porcelain), (12, 18.3, gold), (5.4, 23.1, porcelain), (10.6, 23.1, mint))], [round_(x, 11.6, 1.2, 13.2, 13.2 + h, c) for x, h, c in ((4, 3.4, gold), (7, 2.8, red), (9.8, 2.2, enamel), (12.4, 1.8, mint))]], .5)
blk("l94_icebox", "Rounded Refrigerator", [
    B(2, 1.6, 3.4, 14, 22, 14.4, enamel), B(2.6, 22, 3.8, 13.4, 23, 14, enamel), B(3.8, 23, 4.8, 12.2, 23.7, 13, enamel), legs(black, 1.6, (3.4, 12.6), (5, 13), 1.2),
    B(2.4, 5.4, 2.6, 13.6, 21.4, 3.4, enamel), B(3, 6, 2.2, 13, 20.8, 2.6, enamel), B(2.4, 1.9, 2.8, 13.6, 4.8, 3.4, enamel), [B(3.4, y, 2.6, 12.6, y + .35, 2.8, chrome) for y in (2.5, 3.2, 3.9)],
    B(11.4, 12, 1.4, 12.4, 16.6, 2.2, chrome), B(11.6, 15.4, 1, 12.2, 16, 1.4, chrome), B(6.4, 18.4, 2, 9.6, 19.4, 2.2, chrome), [B(13.4, y, 2.4, 14.2, y + 1.6, 3.6, chrome) for y in (7.4, 18)]], .6)
blk("l94_round_table", "Dinette Table", [
    round_(8, 8, 7.4, 11.2, 12.4, linen), round_(8, 8, 6.9, 9.4, 11.2, linen), round_(8, 8, 1, 1, 9.6, chrome), round_(8, 8, 4, 0, 1, chrome),
    round_(8, 8, 1.1, 12.4, 14.6, mint), [B(x, 14.6, z, x + .3, 16.8, z + .3, green) for x, z in ((7.6, 7.8), (8.3, 8.2), (7.9, 7.3))], [B(x - .7, y, z - .7, x + .7, y + 1.2, z + .7, c) for x, y, z, c in ((7.4, 16.6, 7.8, red), (8.7, 16.9, 8.4, gold), (8, 17.4, 7.2, porcelain))],
    [[round_(x, z, 1.8, 12.4, 12.7, porcelain)] for x, z in ((3.6, 8), (12.4, 8))]])
# ---- the front room
blk("l94_fireplace", "Brick Fireplace", [
    B(0, 0, 10, 3, 13, 16, brick), B(13, 0, 10, 16, 13, 16, brick), B(3, 10, 10, 13, 13, 16, brick), B(0, 13, 9.4, 16, 15.4, 16, brick), B(3, 0, 15, 13, 10, 16, black, north=fire_, light=12), B(3, 0, 10, 3.2, 10, 15, black), B(12.8, 0, 10, 13, 10, 15, black),
    B(-1, 15.4, 8, 17, 16.8, 16, walnut), B(-.4, 14.7, 8.8, 16.4, 15.4, 16, walnut), B(-1, 0, 6.6, 17, 1, 10, brick), B(3, 0, 10, 13, 1, 15, black),
    [B(4, y, z, 12, y + 1.5, z + 1.5, walnut, light=5, up=ember) for y, z in ((1.6, 11.6), (1.6, 13.3))], B(4.6, 3, 12.4, 11.4, 4.4, 13.8, walnut, light=5, up=ember), [B(x, 1, 10.6, x + .6, 4, 11.2, iron) for x in (4.6, 10.8)], [B(3.4, y, 9.8, 12.6, y + .3, 10.1, iron) for y in (1.4, 4.2)], [B(x, 1.4, 9.8, x + .25, 4.4, 10.1, iron) for x in (3.4, 5.6, 7.9, 10.2, 12.4)],
    B(6, 16.8, 11, 10, 20.6, 13.6, walnut, north=clock_), B(5.4, 20.6, 10.8, 10.6, 21.2, 13.8, walnut), [[B(x, 16.8, 11.6, x + 1.6, 17.3, 13.2, gold), B(x + .5, 17.3, 12.1, x + 1.1, 20.4, 12.7, linen)] for x in (1.4, 13)]], .6)
blk("l94_piano", "Upright Piano", [
    B(0, 1, 8, 16, 21, 15.6, walnut), B(-.4, 21, 7, 16.4, 22, 16, walnut), B(0, 8.4, 3, 16, 9.6, 8, walnut), B(1, 9.6, 3.6, 15, 10.4, 7.4, walnut, up=keys_), B(0, 9.6, 3, 1, 11.4, 8, walnut), B(15, 9.6, 3, 16, 11.4, 8, walnut), B(.8, 10.4, 7.3, 15.2, 12.6, 8, walnut),
    [round_(x, 4.2, .8, 1, 8.4, walnut) for x in (1, 15)], B(0, 0, 3, 2, 1, 16, walnut), B(14, 0, 3, 16, 1, 16, walnut), B(1.4, 2.4, 7.6, 14.6, 7.6, 8, oak), B(1.4, 14, 7.6, 14.6, 20, 8, oak), B(3.6, 13.4, 6.6, 12.4, 14, 8, walnut), [B(x, 14, 6.9, x + 3.8, 18.6, 7.2, linen, ("x", -10, (0, 14, 7))) for x in (4, 8.1)],
    [[B(x, 15.6, 6.4, x + .6, 16.2, 7.6, gold), B(x - .3, 16.2, 6, x + .9, 18, 7.2, linen)] for x in (1.9, 13.5)], [B(x, .9, 6.2, x + 1, 1.4, 8, gold) for x in (6, 7.6, 9.2)]], .6)
blk("l94_bookshelf", "Bookcase", [
    B(1, 0, 9, 2, 30, 15.6, oak), B(14, 0, 9, 15, 30, 15.6, oak), B(2, 0, 14.8, 14, 30, 15.6, walnut), B(1, 0, 8.6, 15, 1.6, 15, oak), [B(2, y, 9.4, 14, y + .8, 14.8, oak) for y in (8.4, 15.6, 22.6)], B(.4, 29.6, 8.4, 15.6, 30.8, 16, oak), B(1.4, 30.8, 9.4, 14.6, 31.6, 16, oak), B(2, 1.6, 10.6, 14, 29.6, 14.8, walnut, north=books3)], .5)
blk("l94_radio", "Console Radio", [
    B(2, 1.4, 4.4, 14, 15, 12, walnut), B(2.8, 15, 4.6, 13.2, 16.6, 11.8, walnut), B(4.2, 16.6, 4.8, 11.8, 17.8, 11.6, walnut), B(6, 17.8, 5, 10, 18.5, 11.4, walnut), B(2.5, 1.8, 4.1, 13.5, 14.8, 4.4, walnut, north=radio_, light=4), B(1.4, 0, 3.8, 14.6, 1.4, 12.4, oak),
    [round_(x, 3.7, .01, 0, 0.02, gold) for x in ()], [B(x - .6, 10.9, 3.2, x + .6, 12.1, 4.1, gold) for x in (4, 12)], [B(x, 1.4, 4, x + .8, 15, 4.5, oak) for x in (1.9, 13.3)]])
blk("l94_armchair", "Wingback Armchair", [seat(green, 1.2, 14.8, 19), [B(a, 11.5, 9.4, a + 1.6, 18.4, 13.6, green, ("x", -7, (0, 6, 12.5))) for a in (1.6, 12.8)], B(4.5, 8.6, 8.2, 11.5, 13, 9.8, rust, ("x", -18, (0, 9, 9)))])
blk("l94_sofa", "Davenport Sofa", [seat(rust, -7, 23, 16), B(-3.6, 8.6, 8, 1.8, 13.4, 9.6, green, ("x", -18, (0, 9, 9))), B(14.4, 8.6, 8, 19.6, 13.4, 9.6, linen, ("x", -18, (0, 9, 9)))], .5)
blk("l94_standing_lamp", "Fringed Lamp", [
    round_(8, 8, 3, 0, .8, gold), round_(8, 8, 1.8, .8, 1.6, gold), round_(8, 8, .55, 1.6, 20, gold), round_(8, 8, .9, 10, 11, gold), round_(8, 8, 5, 20.4, 22.2, shade, light=8), round_(8, 8, 4.3, 22.2, 24.6, shade, light=8), round_(8, 8, 3.2, 24.6, 26.6, shade, light=8), round_(8, 8, 4.95, 19, 20.4, gold), round_(8, 8, 1.4, 19.6, 20.6, glow, light=15), round_(8, 8, .5, 26.6, 27.6, gold), B(10.4, 14.6, 7.9, 10.6, 19.2, 8.1, gold)], .6)
blk("l94_wall_clock", "Wall Clock", [B(3, 3, 14, 13, 13, 16, walnut), B(3.6, 3.6, 13.6, 12.4, 12.4, 14, walnut, north=clock_), B(4, 13, 13.8, 12, 14, 16, walnut), B(6, 14, 14, 10, 14.8, 16, walnut), B(5.4, -5, 14.4, 10.6, 3, 16, walnut), B(6, -4.4, 14.2, 10, 2.6, 14.4, black), B(7.8, -2, 13.9, 8.2, 2.6, 14.1, gold), B(6.9, -3.6, 13.7, 9.1, -1.4, 14.1, gold), B(6, -5.8, 14.6, 10, -5, 16, walnut)])
blk("l94_picture", "Painted Picture", [B(2.8, 3.8, 15.2, 13.2, 12.2, 15.6, paint_), B(1.8, 2.8, 14.8, 14.2, 3.8, 16, gold), B(1.8, 12.2, 14.8, 14.2, 13.2, 16, gold), B(1.8, 3.8, 14.8, 2.8, 12.2, 16, gold), B(13.2, 3.8, 14.8, 14.2, 12.2, 16, gold), [B(x, y, 14.6, x + 1.4, y + 1.4, 15, gold) for x in (1.6, 13) for y in (2.6, 12)]])
blk("l94_rug", "Braided Rug", [B(-3, 0, -3, 19, .5, 19, rope, up=rug_)], .5)
blk("l94_ceiling_lamp", "Ceiling Lamp", [round_(8, 8, 1.8, 15.2, 16, gold), round_(8, 8, .4, 10.4, 15.2, gold), round_(8, 8, 2, 9.6, 10.6, gold), round_(8, 8, 3.4, 8.2, 9.6, porcelain, light=13), round_(8, 8, 4.4, 6.6, 8.2, porcelain, light=13), round_(8, 8, 3.4, 5.6, 6.6, glow, light=15), round_(8, 8, .6, 5, 5.6, gold)])
# ---- the bedroom
blk("l94_bed", "Quilted Bed", [
    B(1, 3.4, 1, 15, 5.4, 30, walnut), B(.9, 5.4, 1, 15.1, 8, 29.6, linen), B(.4, 4.2, .9, 15.6, 8.5, 21.4, quilt), B(.7, 8.5, 1.4, 15.3, 9, 21, quilt), B(.6, 6, 21.4, 15.4, 8.7, 23.4, linen), B(1.4, 8, 24, 7.7, 10, 28.8, linen), B(8.3, 8, 24, 14.6, 10, 28.8, linen), B(2.2, 10, 24.8, 6.9, 10.5, 28.4, linen), B(9.1, 10, 24.8, 13.8, 10.5, 28.4, linen),
    B(1, 4, 29.8, 15, 14, 31, walnut), B(2.6, 14, 29.8, 13.4, 16, 31, walnut), B(5, 16, 29.8, 11, 17, 31, walnut), B(1, 4, -.6, 15, 9.4, .6, walnut), B(3, 9.4, -.6, 13, 10.4, .6, walnut), B(2.6, 6, 29.6, 13.4, 12.6, 29.8, oak), B(2.6, 4.8, -.8, 13.4, 8.4, -.6, oak),
    [[round_(x, z, .9, 0, h, walnut), round_(x, z, 1.1, h, h + 1.2, walnut)] for x in (.9, 15.1) for z, h in ((0, 11), (30.4, 17))]], .4)
blk("l94_dresser", "Chest of Drawers", [
    B(1, 1.6, 5.4, 15, 14, 15.4, walnut), legs(walnut, 1.6, (2, 14), (6.4, 14.4), 1.6), B(.5, 14, 4.8, 15.5, 15, 15.8, walnut), [[B(1.8, y, 4.9, 14.2, y + 3.4, 5.4, oak), [round_(x, 4.6, .01, 0, .02, gold) for x in ()], [B(x - .5, y + 1.3, 4.3, x + .5, y + 2.1, 4.9, gold) for x in (4.4, 11.6)]] for y in (2.1, 6, 9.9)],
    B(2.4, 15, 13.6, 13.6, 25, 14.6, walnut), B(3.2, 15.8, 13.4, 12.8, 24.2, 13.6, chrome), B(4.6, 25, 13.6, 11.4, 26, 14.6, walnut), B(5, 15, 7, 11, 15.15, 11.6, linen), round_(3.4, 8, .8, 15, 17, water), B(12, 15, 8, 14, 15.8, 10, red)], .6)
blk("l94_nightstand", "Nightstand", [
    B(3.4, 3, 3.4, 12.6, 9, 12.8, walnut), legs(walnut, 3, (4, 12), (4, 12.2), 1.1), B(2.8, 9, 2.8, 13.2, 9.9, 13.2, walnut), B(4, 5.2, 3, 12, 8.4, 3.4, oak), B(7.4, 6.4, 2.5, 8.6, 7.2, 3, gold), round_(8, 8.6, 1.9, 9.9, 10.7, porcelain), round_(8, 8.6, 1.3, 10.7, 13.6, mint), round_(8, 8.6, .4, 13.6, 15, gold), round_(8, 8.6, 3.4, 14.8, 16.6, shade, light=8), round_(8, 8.6, 2.6, 16.6, 18.8, shade, light=8), B(3.6, 9.9, 3.6, 6.6, 10.6, 6, rust), B(3.7, 10.6, 3.8, 6.5, 11.1, 5.9, mint)])
# ---- the bathroom
blk("l94_bathtub", "Clawfoot Tub", [
    B(2.4, 2, 1.4, 13.6, 3.4, 26.6, porcelain), B(1.6, 3.2, .8, 2.6, 8.6, 27.2, porcelain), B(13.4, 3.2, .8, 14.4, 8.6, 27.2, porcelain), B(2.6, 3.2, .4, 13.4, 8.6, 1.4, porcelain), B(2.6, 3.2, 26.6, 13.4, 9.6, 27.6, porcelain), B(.9, 8.4, .2, 2.5, 9.3, 27.8, porcelain), B(13.5, 8.4, .2, 15.1, 9.3, 27.8, porcelain), B(2.5, 8.4, -.2, 13.5, 9.3, 1.3, porcelain), B(2.5, 9.4, 26.6, 13.5, 10.3, 28.2, porcelain),
    B(2.6, 7, 1.4, 13.4, 7.2, 26.6, water), [[B(x, 0, z, x + 1.8, .9, z + 2, gold), B(x + .4, .9, z + .4, x + 1.4, 2.6, z + 1.6, gold)] for x in (1.6, 12.6) for z in (2, 23.6)], B(7.4, 9.3, -.1, 8.6, 13, 1, chrome), B(7.5, 12.2, .9, 8.5, 13, 3.6, chrome), B(7.5, 11.4, 2.8, 8.5, 12.2, 3.6, chrome), [B(x, 9.3, .1, x + 1, 11, 1, chrome) for x in (5, 10)], B(3, 9.3, 12, 13, 9.8, 15, oak), B(5, 9.8, 12.8, 7, 10.6, 14.2, rust), B(13.8, 4, 8, 15.4, 9.6, 14, linen)], .4)
blk("l94_pedestal_sink", "Pedestal Sink", [
    round_(8, 9.6, 2.6, 0, 1.2, porcelain), round_(8, 9.6, 1.7, 1.2, 9.4, porcelain), round_(8, 9.6, 2.6, 9, 10.4, porcelain), B(3, 10.4, 4.6, 13, 11.4, 15.6, porcelain), B(2.4, 11.4, 4, 4.2, 13, 16, porcelain), B(11.8, 11.4, 4, 13.6, 13, 16, porcelain), B(4.2, 11.4, 4, 11.8, 13, 5.6, porcelain), B(4.2, 11.4, 12.4, 11.8, 13, 16, porcelain), B(4.2, 11.8, 5.6, 11.8, 12, 12.4, water),
    B(7.5, 13, 13, 8.5, 15, 14, chrome), B(7.5, 14.4, 10.6, 8.5, 15, 13, chrome), [B(x, 13, 13, x + .8, 14.2, 13.8, chrome) for x in (5, 10.2)], B(3.4, 17, 15.2, 12.6, 28, 16, chrome), B(4, 17.6, 15, 12, 27.4, 15.2, water), B(4.6, 28, 15.2, 11.4, 29, 16, chrome), B(4.8, 13, 13.6, 6.8, 13.7, 15, rust)], .7)
blk("l94_toilet", "Toilet", [
    B(5.6, 0, 5.4, 10.4, 1.2, 12.4, porcelain), B(6, 1.2, 6, 10, 5, 12, porcelain), B(4.8, 5, 4, 11.2, 7.2, 12.4, porcelain), B(4.3, 7.2, 3.2, 11.7, 8, 11.4, oak), B(5, 8, 3.8, 11, 8.6, 11.4, oak), B(4.4, 8, 11.4, 11.6, 16.2, 15.6, porcelain), B(3.9, 16.2, 11, 12.1, 17.2, 16, porcelain), B(3.6, 14, 11, 6, 14.6, 11.4, chrome), B(12.8, 8, 13, 15.2, 10.4, 15.4, linen)])
# ---- the cellars
blk("l94_barrel", "Cellar Barrel", [round_(8, 8, 5.4, 0, 14, stave), round_(8, 8, 6.1, 2.6, 11.4, stave), round_(8, 8, 6.5, 4.6, 9.4, stave), [round_(8, 8, r, y, y + .9, iron) for r, y in ((5.75, .8), (6.35, 3.4), (6.35, 9.8), (5.75, 12.3))], round_(8, 8, 4.7, 13.95, 14.1, oak), B(7.3, 14.05, 9.4, 8.7, 14.7, 10.8, walnut)])
blk("l94_preserves_shelf", "Shelf of Preserves", [
    B(1, 0, 8.6, 2, 23, 15.6, oak), B(14, 0, 8.6, 15, 23, 15.6, oak), B(2, 0, 15, 14, 23, 15.6, walnut), [B(2, y, 8.8, 14, y + .8, 15, oak) for y in (0, 7.2, 14.4, 21.4)], B(2, .8, 11.2, 14, 21.4, 15, walnut, north=jars_),
    [[round_(x, 9.9, 1, y, y + 2.8, c), round_(x, 9.9, .8, y + 2.8, y + 3.4, chrome)] for x, y, c in ((3.8, 8, red), (6.6, 8, gold), (11.8, 8, green), (4.6, 15.2, gold), (9.6, 15.2, red))], round_(5, 10, 1.6, 22.2, 25.4, stave), B(9, 22.2, 9.6, 13, 24.6, 13.6, oak)], .6)
blk("l94_workbench", "Workbench", [
    B(0, 11.4, 2, 16, 13, 16, oak), legs(walnut, 11.4, (1.6, 14.4), (3.4, 14.6), 2), B(1, 3, 3, 15, 4, 15, oak), B(0, 13, 15.2, 16, 26, 16, oak), B(1.6, 9.4, 2.4, 14.4, 11.4, 3, walnut), B(11, 10.6, 1.4, 14.6, 14.4, 3.6, iron), B(11.6, 13, 3.6, 14, 14.4, 6, iron), B(12.5, 11.8, -.6, 13.1, 12.4, 1.4, iron),
    B(2, 13, 6, 7.6, 14, 7, walnut), B(6.4, 13, 5, 8, 14.6, 8, iron), B(3, 13, 9.4, 9, 13.2, 11.6, iron), B(2, 13, 9.6, 3.4, 14.4, 11.4, oak), [B(x, 18, 14.8, x + .7, 24, 15.2, m) for x, m in ((2, iron), (4, walnut), (6, iron))], B(8.4, 17.6, 14.8, 14.4, 18.2, 15.2, iron), B(8.4, 18.2, 14.8, 9, 23, 15.2, iron), B(2.6, 4, 5, 7.4, 7.4, 12, rust), round_(11.4, 9, 1.8, 4, 8, iron)], .7)
blk("l94_lantern", "Hanging Lantern", [B(7.7, 13.6, 7.7, 8.3, 16, 8.3, iron), round_(8, 8, 1.4, 12.4, 13.4, iron), round_(8, 8, 2.8, 11.4, 12.4, iron), round_(8, 8, 2, 6, 11.4, glow, light=15), round_(8, 8, 3, 5, 6, iron), round_(8, 8, 2.2, 4, 5, iron), [B(x, 6, z, x + .4, 11.4, z + .4, iron) for x in (5.4, 10.2) for z in (5.4, 10.2)], B(5, 13.4, 7.8, 11, 13.8, 8.2, iron)])
# ---- the castle
blk("l94_throne", "Throne", [
    B(0, 0, 0, 16, 1.4, 16, walnut), B(1, 1.4, 1.4, 15, 6.4, 15.6, gold), B(1.8, 6.4, 1.6, 14.2, 8, 12.6, red), B(2.4, 8, 2, 13.6, 8.6, 12.2, red), B(2, 6.4, 12.6, 14, 28, 15.6, gold), B(3.2, 8.6, 12, 12.8, 26, 12.6, red), B(4.4, 26, 12.2, 11.6, 27, 12.6, red), B(4, 28, 12.8, 12, 30, 15.4, gold), B(6.4, 30, 13, 9.6, 31.8, 15.2, gold), B(7, 28.4, 12.3, 9, 30.4, 12.8, red),
    [[B(a, 6.4, 2, a + 2, 11, 3.6, gold), B(a - .2, 11, 1.4, a + 2.2, 12.6, 12.6, gold), B(a + .3, 12.6, 3, a + 1.7, 13.1, 11.6, red), round_(a + 1, 2.2, 1.3, 12.6, 13.6, gold), round_(a + 1, 14.2, 1.2, 28, 30.4, gold), round_(a + 1, 14.2, .7, 30.4, 31.8, red)] for a in (.4, 13.6)],
    [B(x - .4, y, 11.7, x + .4, y + .8, 12.1, gold) for x in (5.6, 8, 10.4) for y in (12, 16, 20, 24)], B(3, 1.4, -2, 13, 3, 1.4, red)], .5)
blk("l94_banquet_table", "Banquet Table", [
    B(-.4, 11.2, -16, 16.4, 12.5, 32, walnut), B(3.6, 12.5, -16, 12.4, 12.75, 32, red), [[B(x - 1.2, 0, z - 1.6, x + 1.2, 1.2, z + 1.6, walnut), round_(x, z, 1.1, 1.2, 11.2, walnut), round_(x, z, 1.6, 5, 7, walnut)] for x in (3, 13) for z in (-13, 8, 29)], B(7.2, 3, -13, 8.8, 4.4, 29, walnut), [B(3, 3, z - .6, 13, 4.4, z + .6, walnut) for z in (-13, 8, 29)],
    [[round_(x, z, 1.7, 12.5, 12.95, gold), B(x + s * 2.4 - .4, 12.5, z + 1.6, x + s * 2.4 + .4, 14.8, z + 2.4, gold), round_(x + s * 2.4, z + 2, .8, 14.4, 16, gold)] for x, s in ((2.4, 1), (13.6, -1)) for z in (-10, 2, 14, 26)],
    round_(8, 8, 2.6, 12.75, 13.6, gold), [B(8 + dx - .9, 13.6 + dy, 8 + dz - .9, 8 + dx + .9, 15.4 + dy, 8 + dz + .9, m) for dx, dy, dz, m in ((-1, 0, -.6, red), (1, 0, -.4, gold), (0, 0, 1.2, green), (0, 1.4, .1, red))]], .3)
blk("l94_candelabra", "Candelabra", [
    round_(8, 8, 2.8, 0, .8, gold), round_(8, 8, 1.7, .8, 1.8, gold), round_(8, 8, .6, 1.8, 13, gold), round_(8, 8, 1.1, 6.6, 7.8, gold), B(2.6, 11.4, 7.6, 13.4, 12.2, 8.4, gold), B(7.6, 11.4, 2.6, 8.4, 12.2, 13.4, gold),
    [[round_(x, z, 1.1, y, y + .7, gold), round_(x, z, .6, y + .7, y + 4.4, linen), B(x - .3, y + 4.4, z - .3, x + .3, y + 6, z + .3, glow, light=15)] for x, z, y in ((3, 8, 12.2), (13, 8, 12.2), (8, 3, 12.2), (8, 13, 12.2), (8, 8, 13))]], .6)
blk("l94_tapestry", "Tapestry", [B(1, -10, 15.2, 15, 14, 15.8, tap_, up=red, down=red, east=red, west=red), B(-.4, 14, 14.9, 16.4, 15, 15.9, gold), [round_(x, 15.4, .9, 13.6, 15.4, gold) for x in (0, 16)], [B(x, 13.4, 15, x + 1.2, 15.2, 16, red) for x in (2, 5.6, 9.2, 12.8)]], .6)
blk("l94_suit_of_armor", "Suit of Armour", [
    B(2.6, 0, 4, 13.4, 1.4, 13, walnut), [[B(x - 1.3, 1.4, 5, x + 1.3, 2.8, 10, iron), B(x - 1.1, 2.8, 7, x + 1.1, 7, 9.4, iron), B(x - 1.4, 6.6, 6.4, x + 1.4, 8.2, 9.8, iron), B(x - 1.3, 8.2, 6.8, x + 1.3, 12.6, 9.6, iron)] for x in (6.1, 9.9)],
    B(4, 12, 5.8, 12, 14, 10.6, iron), B(4.4, 14, 5.9, 11.6, 15.4, 10.4, black), B(3.8, 15.4, 5.4, 12.2, 22, 10.8, iron), B(5, 16.4, 4.8, 11, 21, 5.4, iron), B(7.7, 15.6, 4.5, 8.3, 21.8, 5, gold), B(6, 22, 6.6, 10, 23, 9.8, iron),
    B(5.2, 23, 5.4, 10.8, 28.4, 10.8, iron), B(5.8, 28.4, 6, 10.2, 29.4, 10.2, iron), B(5.4, 25.6, 5.1, 10.6, 26.3, 5.5, black), B(7.7, 22.8, 5, 8.3, 28.6, 5.5, gold), [B(x, 23.8, 5.2, x + .4, 25, 5.5, black) for x in (6, 6.8, 8.8, 9.6)], B(7.4, 29.4, 6.4, 8.6, 31.8, 11.4, red),
    [[B(x - 1.9, 19.4, 5.8, x + 1.9, 22.6, 10.4, iron), B(x - 1.2, 15.6, 6.9, x + 1.2, 19.4, 9.3, iron), B(x - 1.5, 14.4, 6.6, x + 1.5, 16, 9.6, iron), B(x - 1.2, 11.4, 6.2, x + 1.2, 14.4, 8.8, iron)] for x in (2.4, 13.6)],
    B(13.2, 1.4, 5.2, 14, 31, 6, walnut), B(12.8, 27, 5, 14.4, 28, 6.2, gold), B(13.4, 27.6, 2.6, 13.8, 31.6, 5.2, iron), B(13.4, 28.6, 6, 13.8, 30.6, 8, iron)], .5)
blk("l94_weapon_rack", "Weapon Rack", [
    B(0, 0, 13, 1.6, 24, 16, walnut), B(14.4, 0, 13, 16, 24, 16, walnut), B(1.6, 1, 13.4, 14.4, 3, 16, walnut), B(1.6, 15, 14, 14.4, 17, 16, walnut), B(1.6, 6, 15.2, 14.4, 15, 16, oak),
    [B(3.2, 3, 13.4, 4, 21, 14.2, walnut), B(2.4, 21, 13.6, 4.8, 22, 14, gold), B(3, 22, 13.6, 4.2, 28, 14, iron), B(3.3, 28, 13.6, 3.9, 30, 14, iron)], [B(6.6, 3, 13.4, 7.4, 26, 14.2, walnut), B(7.2, 20, 13.6, 10, 25.6, 14, iron), B(5.4, 21.4, 13.6, 6.6, 24, 14, iron)], [B(11.4, 4, 13.6, 12.6, 18, 14, iron), B(9.9, 18, 13.4, 14.1, 19, 14.2, gold), B(11.6, 19, 13.4, 12.4, 23, 14.2, red), B(11.3, 23, 13.3, 12.7, 24.4, 14.3, gold)]], .6)
blk("l94_coffer", "Castle Coffer", [
    B(1.4, 1, 3.4, 14.6, 8, 12.8, oak), B(1, 0, 3, 15, 1.2, 13.2, walnut), B(1.2, 8, 3.2, 14.8, 10, 13, oak), B(1.4, 10, 4, 14.6, 11.4, 12.2, oak), B(1.6, 11.4, 5.4, 14.4, 12, 10.8, oak), B(1, 7.7, 2.9, 15, 8.3, 13.3, gold),
    [[B(x, .8, 3, x + 1.4, 8, 13.2, gold), B(x, 8.2, 2.9, x + 1.4, 10.2, 13.3, gold), B(x, 10, 3.7, x + 1.4, 11.7, 12.5, gold), B(x, 11.4, 5.1, x + 1.4, 12.3, 11.1, gold)] for x in (2.4, 12.2)], B(6.8, 5.6, 2.6, 9.2, 9, 3.2, gold), B(7.7, 6.2, 2.45, 8.3, 7.4, 2.6, black), [B(x, 4, 7, x + .6, 6, 9.4, iron) for x in (.7, 14.7)]])
w(R + "lang/en_us.json", lang)
print("Motion's furniture written")
