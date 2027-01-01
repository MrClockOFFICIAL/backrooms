#!/usr/bin/env python3
"""Motion's Robo-Men (tin wind-up guards), the Animated King and the Deathmoths: their shapes and their pictures.

    python3 tools/make_motion_creatures.py

Writes textures/entity/{robo_man,animated_king,deathmoth}.png and the generated MotionShapes.java (never edit that by hand).
A part is (name, parent, pivot, turn, [boxes]); a box is (x, y, z, w, h, d, paint, puff). y goes down; the feet are at 24.
"""
import math
import numpy as np
from PIL import Image

OUT = "src/main/resources/assets/backrooms/textures/entity/"
JAVA = "src/main/java/net/lal/backrooms/level94/client/MotionShapes.java"
S, U = 8, 128                                                             # pixels to a unit; units across the sheet
rng = np.random.default_rng(1227)


def soft(h, w, cell):
    g = rng.random((h // cell + 2, w // cell + 2)) - .5
    im = Image.fromarray((g * 255).astype(np.float32)).resize((w + cell, h + cell), Image.BICUBIC)
    return np.asarray(im)[:h, :w] / 255


def grid(a):
    h, w = a.shape[:2]
    return np.mgrid[0:h, 0:w] / S + .5 / S


def tin(col, worn=.5):
    def f(a, face):
        h, w = a.shape[:2]
        y, x = grid(a)
        a[..., :3] = col
        a[..., :3] += (soft(h, w, 12) * 26 + (rng.random((h, 1)) - .5) * 7)[..., None]                 # brushed across
        e = np.minimum(np.minimum(x, w / S - x), np.minimum(y, h / S - y))
        a[e < .22, :3] *= .72                                                                        # the folded seam
        a[(e >= .22) & (e < .4), :3] *= 1.16
        r = soft(h, w, 7) + soft(h, w, 18)
        rust = (r > .62 - worn * .1) | ((y > h / S - .9) & (r > .3))
        a[rust, :3] = a[rust, :3] * .45 + np.array((116, 66, 38)) * .55
        for cx in (.7, w / S - .7):
            for cy in (.7, h / S - .7):
                if w / S > 3 and h / S > 3:
                    d = np.hypot(x - cx, y - cy)
                    a[d < .3, :3] = (178, 176, 168); a[(d >= .3) & (d < .42), :3] = (52, 52, 56)
    return f


def over(base, face_at, paint):
    def f(a, face):
        base(a, face)
        if face in face_at:
            y, x = grid(a)
            paint(a, x, y, a.shape[1] / S, a.shape[0] / S)
    return f


def disc(a, x, y, cx, cy, r, col, ry=None):
    a[((x - cx) / r) ** 2 + ((y - cy) / (ry or r)) ** 2 < 1, :3] = col


def visor(a, x, y, w, h):
    m = (abs(x - w / 2) < w * .42) & (abs(y - h * .45) < 1.15)
    a[m, :3] = (26, 22, 24)
    for cx in (w * .3, w * .7):
        for r, c in ((.95, (120, 14, 12)), (.72, (214, 38, 26)), (.4, (255, 150, 110))):
            disc(a, x, y, cx, h * .45, r, c)
    m = (abs(x - w / 2) < w * .27) & (y > h * .74) & (y < h * .93)                                 # a grille for a mouth
    a[m, :3] = (58, 58, 62)
    a[m & (np.floor(x * 2.5) % 2 == 0), :3] = (196, 194, 186)


def chest(a, x, y, w, h):
    m = (abs(x - w / 2) < w * .4) & (y > h * .12) & (y < h * .88)
    a[m, :3] *= .8
    for cx, ang in ((w * .3, -.9), (w * .7, .5)):                                                  # two gauges
        disc(a, x, y, cx, h * .35, 1.35, (60, 58, 58)); disc(a, x, y, cx, h * .35, 1.1, (236, 226, 196))
        t = (x - cx) * math.cos(ang) + (y - h * .35) * math.sin(ang)
        n = -(x - cx) * math.sin(ang) + (y - h * .35) * math.cos(ang)
        a[(abs(n) < .12) & (t > -.1) & (t < .9), :3] = (180, 30, 22)
    for k in range(5):
        disc(a, x, y, w * (.26 + .12 * k), h * .66, .36, [(206, 44, 30), (232, 178, 46), (44, 104, 178), (60, 150, 74), (206, 44, 30)][k])
    a[(abs(x - w / 2) < w * .3) & (abs(y - h * .8) < .22), :3] = (40, 40, 44)


def cloth(col, fold=.22, amt=10):
    def f(a, face):
        h, w = a.shape[:2]
        y, x = grid(a)
        a[..., :3] = col
        k = 1 + fold * np.sin(x * 2.1 + np.sin(y * .5) * .5) * (.4 + .6 * y / (h / S)) if face not in ("top", "bottom") else 1
        a[..., :3] *= np.broadcast_to(k, (h, w))[..., None]
        a[..., :3] += (soft(h, w, 5) * amt + (rng.random((h, w)) - .5) * 9)[..., None]
        if face not in ("top", "bottom"): a[..., :3] *= (1.05 - .16 * y / (h / S))[..., None]
    return f


def ermine(a, face):
    cloth((238, 232, 218), .05, 22)(a, face)
    y, x = grid(a)
    for gx in np.arange(.9, a.shape[1] / S, 2.3):
        for k, gy in enumerate(np.arange(.7, a.shape[0] / S, 1.7)):
            cx = gx + (k % 2) * 1.1
            a[(abs(x - cx) < .2 * (1.4 - (y - gy))) & (y > gy - .2) & (y < gy + .6), :3] = (28, 24, 26)


def gold(a, face):
    h, w = a.shape[:2]
    y, x = grid(a)
    a[..., :3] = (222, 170, 52)
    a[..., :3] *= (1.12 - .3 * y / (h / S) + soft(h, w, 9) * .25)[..., None]
    e = np.minimum(np.minimum(x, w / S - x), np.minimum(y, h / S - y))
    a[e < .2, :3] *= .74


def flat(col, amt=10):
    def f(a, face):
        h, w = a.shape[:2]
        a[..., :3] = col
        a[..., :3] += (soft(h, w, 10) * amt + (rng.random((h, w)) - .5) * 6)[..., None]
        if face == "bottom": a[..., :3] *= .82
    return f


def king_face(a, x, y, w, h):
    ink = (20, 17, 18)
    for s in (-1, 1):
        cx = w / 2 + s * 1.9
        disc(a, x, y, cx, 3.9, 1.12, ink, 1.85)
        wedge = ((x - cx) > .1) & ((y - 3.5) < -.15) & ((x - cx) ** 2 / 1.0 + (y - 3.9) ** 2 / 2.9 < 1) & ((x - cx) > (3.7 - y) * .1)
        a[wedge, :3] = (246, 238, 218)
        a[(abs(np.hypot((x - cx) / 1.35, (y - 2.6) / 1.25) - 1) < .13) & (y < 1.95), :3] = ink            # brows
        disc(a, x, y, w / 2 + s * 3.9, 6.4, .85, (226, 150, 128))
    mouth = (((x - w / 2) / 3.5) ** 2 + ((y - 6.3) / 2.75) ** 2 < 1) & (y > 6.3 + .1 * (x - w / 2) ** 2 * .35)
    a[mouth, :3] = ink
    teeth = mouth & (y < 7.35 + .035 * (x - w / 2) ** 2)
    a[teeth, :3] = (248, 240, 220)
    a[teeth & (abs((x * 1.1) % 1) < .09), :3] = (120, 108, 96)
    a[mouth & (((x - w / 2) / 1.5) ** 2 + ((y - 9.1) / .75) ** 2 < 1), :3] = (178, 54, 48)


def fur(col, tip=None, long=1.0):
    def f(a, face):
        h, w = a.shape[:2]
        y, x = grid(a)
        a[..., :3] = col
        n = np.repeat(rng.random((h // 5 + 1, w)), 5, 0)[:h] - .5
        a[..., :3] += (n * 46 * long + soft(h, w, 10) * 24)[..., None]
        if tip is not None:
            b = (np.sin(y * 2.4 if face not in ("top", "bottom") else y * 2.4) > .35)
            a[b, :3] = a[b, :3] * .5 + np.array(tip) * .5
        if face == "bottom": a[..., :3] *= .72
    return f


def eye(a, face):
    h, w = a.shape[:2]
    y, x = grid(a)
    a[..., :3] = (22, 14, 16)
    a[((np.floor(x * 3) + np.floor(y * 3)) % 2 == 0), :3] = (50, 24, 24)
    disc(a, x, y, w / S * .3, h / S * .28, .32, (214, 190, 170))


def comb(a, face):
    """A feathery antenna, lying flat: a stalk with fine teeth either side."""
    y, x = grid(a)
    w, h = a.shape[1] / S, a.shape[0] / S
    t = y / h
    half = (w / 2 - .1) * np.sin(np.clip(t, .02, 1) * math.pi) ** .6
    a[..., :3] = (74, 62, 52)
    a[..., 3] = np.where((abs(x - w / 2) < .18) | ((abs(x - w / 2) < half) & ((y * 2 + abs(x - w / 2) * .8) % 1 < .5)), 255, 0)


def wing(hind, part):
    """A wing, lying flat; the body is at its right-hand edge (the other side's is mirrored). part: 0 the inner half, 1 the outer."""
    L, W, D = (18, 9, 14) if not hind else (13, 7, 13)
    def f(a, face):
        if face not in ("top", "bottom"): a[..., 3] = 0; return
        h, w = a.shape[:2]
        y, x = grid(a)
        r = (w / S - x) + (W if part else 0)                                                    # how far out from the body
        if hind:
            lo, hi = -1 + r * .12, 5 + 7.6 * np.sin(np.clip(r / L, 0, 1) * math.pi) ** .7
        else:
            lo, hi = 5.2 - 5 * np.sin(np.clip(r / L, 0, 1) * math.pi / 2 * 1.25), 9 + 3.6 * np.sin(np.clip(r / L, 0, 1) * math.pi * .62)
        ends = 1 - np.clip((r - (L - 3.4)) / 3.4, 0, 1) ** 2
        mid = (lo + hi) / 2
        lo, hi = mid + (lo - mid) * np.sqrt(np.clip(ends, 0, 1)), mid + (hi - mid) * np.sqrt(np.clip(ends, 0, 1))
        inside = (y > lo) & (y < hi + .35 * np.sin(r * 3.4)) & (r < L)
        t = np.clip((y - lo) / np.maximum(hi - lo, .1), 0, 1)
        a[..., :3] = (132, 116, 96)
        a[..., :3] += (np.sin(t * 9 + r * .35) * 13)[..., None]
        for at, c in ((.3, (72, 58, 48)), (.62, (196, 178, 146)), (.8, (88, 72, 60))):              # wavy bands across
            m = abs(r / L - at - .03 * np.sin(y * 1.9)) < .025
            a[m, :3] = a[m, :3] * .35 + np.array(c) * .65
        a[(t < .06) | (t > .93) | (r > L - .6), :3] = (62, 50, 44)
        v = np.abs(np.sin(np.arctan2(y - mid, r + 1.5) * 13)) < .09
        a[v, :3] *= .8
        cx, cy, R = (L * .47, 6.4, 2.3) if not hind else (L * .52, 7.2, 1.9)                         # the eye on it
        d = np.hypot(r - cx, y - cy)
        for q, c in ((R * 1.18, (48, 36, 32)), (R, (216, 184, 112)), (R * .72, (122, 62, 40)), (R * .5, (16, 12, 14))):
            a[d < q, :3] = c
        a[np.hypot(r - cx - R * .16, y - cy + R * .2) < R * .13, :3] = (244, 238, 220)
        a[..., :3] += (soft(h, w, 6) * 18 + (rng.random((h, w)) - .5) * 14)[..., None]
        if face == "bottom": a[..., :3] = a[..., :3] * .78
        a[..., 3] = np.where(inside, 255, 0)
        a[:] = a[::-1].copy()                                                                   # (the front edge is the picture's bottom edge)
    return f, W if not part else L - W, D


steel, dark, brass, red = tin((142, 150, 156)), tin((92, 98, 106)), tin((186, 146, 74), .2), tin((168, 42, 34), .4)
robo = [
    ("body", None, (0, 0, 0), None, [(-5, 1, -3, 10, 9, 6, over(steel, ("front",), chest)), (-3, 10, -2, 6, 2, 4, dark), (-4, 12, -2.5, 8, 2, 5, steel), (-2, -.5, -2, 4, 2, 4, dark)]),
    ("key", "body", (0, 5, 3), None, [(-.5, -.5, 0, 1, 1, 3, brass), (-4, -1.5, 3, 3, 3, 1, brass), (1, -1.5, 3, 3, 3, 1, brass), (-1, -.5, 3, 2, 1, 1, brass)]),
    ("head", None, (0, 0, 0), None, [(-4, -8, -4, 8, 8, 8, over(steel, ("front",), visor)), (-3, -9, -3, 6, 1, 6, dark), (-4.5, -7, -4.6, 9, 1, 1, dark), (-5, -5, -1, 1, 3, 3, red), (4, -5, -1, 1, 3, 3, red),
                                     (-.5, -13, -.5, 1, 4, 1, dark), (-1, -15, -1, 2, 2, 2, red)]),
]
for n, s in (("arm_r", -1), ("arm_l", 1)):
    robo += [(n, None, (6.5 * s, 3, 0), None, [(-2, -2, -2, 4, 4, 4, red), (-1.5, 2, -1.5, 3, 4, 3, dark), (-2, 5, -2, 4, 5, 4, steel), (-1, 10, -1, 2, 1, 2, dark), (-1.5, 11, -2, 3, 3, 1, brass), (-1.5, 11, 1, 3, 3, 1, brass)])]
for n, s in (("leg_r", -1), ("leg_l", 1)):
    robo += [(n, None, (2.3 * s, 14, 0), None, [(-1.5, 0, -1.5, 3, 3, 3, dark), (-2, 3, -2, 4, 5, 4, steel), (-2, 8, -4, 4, 2, 6, red)])]

robe, cape, skin, glove = cloth((104, 40, 116)), cloth((158, 30, 36)), flat((240, 224, 188)), flat((244, 238, 224))
king = [
    ("robe", None, (0, 0, 0), None, [(-5, 3, -3.5, 10, 8, 7, robe), (-6, 11, -4.5, 12, 6, 9, robe), (-7, 17, -5.5, 14, 5, 11, robe), (-7.5, 21, -6, 15, 3, 12, ermine), (-1, 3, -3.8, 2, 18, 1, gold), (-5.5, 10, -4, 11, 2, 8, gold)]),
    ("collar", None, (0, 0, 0), None, [(-6.5, 1.5, -4.5, 13, 3, 9, ermine)]),
    ("cape", None, (0, 3, 4), (.12, 0, 0), [(-7, 0, 0, 14, 19, 1, cape), (-7.5, 18, -.5, 15, 3, 2, ermine)]),
    ("head", None, (0, 1.5, 0), None, [(-5, -10, -5, 10, 10, 10, over(skin, ("front",), king_face)), (-1, -5, -7, 2, 2, 2, flat((24, 20, 22))), (-6, -6, -1.5, 1, 3, 3, skin), (5, -6, -1.5, 1, 3, 3, skin)]),
    ("crown", "head", (0, -10, 0), (-.05, 0, .06), [(-4.5, -3, -4.5, 9, 3, 9, gold), (-3.5, -4, -3.5, 7, 2, 7, cape), (-4.8, -.8, -4.8, 9, 1, 9, ermine)]
     + [(x, -6, z, 2, 3, 1, gold) for x in (-4.5, -1, 2.5) for z in (-4.5, 3.5)] + [(x, -6, -1, 1, 3, 2, gold) for x in (-4.5, 3.5)]
     + [(x + .5, -7, z, 1, 1, 1, c) for (x, c) in ((-4.5, flat((190, 34, 40))), (-1, flat((40, 90, 180))), (2.5, flat((44, 140, 70)))) for z in (-4.5, 3.5)]),
]
for n, s in (("arm_r", -1), ("arm_l", 1)):
    king += [(n, None, (6 * s, 4, 0), None, [(-2, -1.5, -2, 4, 4, 4, robe), (-1.5, 2, -1.5, 3, 5, 3, robe), (-2.5, 6, -2.5, 5, 2, 5, ermine), (-2, 8, -2, 4, 3, 4, glove)]
             + [(x, 11, -1.5, 1, 2, 2, glove) for x in (-2, -.5, 1)])]
king += [("sceptre", "arm_r", (0, 10, -1), (1.5, 0, 0), [(-.5, -12, -.5, 1, 20, 1, gold), (-1.5, -15, -1.5, 3, 3, 3, flat((190, 34, 40), 30)), (-1, -16, -1, 2, 1, 2, gold), (-1, -12.5, -1, 2, 1, 2, gold)])]
for n, s in (("foot_r", -1), ("foot_l", 1)):
    king += [(n, None, (3 * s, 22, -4), None, [(-2, 0, -4, 4, 2, 5, flat((44, 26, 22)))])]

pale, grey, belly = fur((198, 186, 162), None, .8), fur((104, 92, 80)), fur((122, 106, 88), (62, 50, 44))
leg = flat((52, 42, 38))
moth = [
    ("body", None, (0, 17, 0), None, [(-3, -3, -3, 6, 6, 7, grey), (-3.5, -3.5, -4.5, 7, 6, 3, pale), (-2.5, -3.6, -1, 5, 1, 4, pale)]),
    ("tail", "body", (0, .3, 4), (-.18, 0, 0), [(-2.5, -2.5, 0, 5, 5, 4, belly), (-2, -2, 4, 4, 4, 4, belly), (-1.5, -1.5, 8, 3, 3, 3, belly), (-1, -1, 11, 2, 2, 1, pale)]),
    ("head", "body", (0, -.5, -4), None, [(-2, -2, -3, 4, 4, 3, grey), (-3, -1.8, -3.2, 2, 3, 3, eye), (1, -1.8, -3.2, 2, 3, 3, eye), (-.5, 1.5, -3.5, 1, 2, 1, leg)]),
]
for n, s in (("r", -1), ("l", 1)):
    moth += [("ant_" + n, "head", (1.2 * s, -2, -2.4), (.55, -.45 * s, 0), [(-2, 0, -8, 4, 0, 8, comb, .02)])]
    for w in ("fore", "hind"):
        f0, l0, d0 = wing(w == "hind", 0); f1, l1, d1 = wing(w == "hind", 1)
        z = -5 if w == "fore" else 1
        moth += [(f"{w}_{n}", "body", (2.5 * s, -2.6 + (0 if w == "fore" else .5), 0), None, [(-l0 if s < 0 else 0, 0, z, l0, 0, d0, f0, .04)]),
                 (f"{w}_{n}_tip", f"{w}_{n}", (l0 * s, 0, 0), None, [(-l1 if s < 0 else 0, 0, z, l1, 0, d1, f1, .04)])]
    for k, (z, ry) in enumerate(((-2, .5), (.5, 0), (3, -.5))):
        moth += [(f"leg_{n}{k}", "body", (2 * s, 2.4, z), (0, ry * s, .5 * s), [(-5 if s < 0 else 0, 0, -.5, 5, 1, 1, leg)]),
                 (f"leg_{n}{k}_low", f"leg_{n}{k}", (5 * s, .5, 0), (0, 0, -.55 * s), [(-.5, 0, -.5, 1, 4, 1, leg)])]


def faces(u, v, w, h, d):
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
            "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


def make(name, parts):
    boxes, seen = [], {}
    for p in parts:
        for b in p[4]:
            left = p[0].endswith(("_l", "_l_tip")) or p[0].startswith("leg_l")                      # (the left side is the right one, mirrored)
            boxes.append((b, left, (b[3:6], b[6]) if not name == "deathmoth" or "wing" not in b[6].__qualname__ else (b[3:6], p[0].replace("_l", "_r"))))
    spots, x, y, row = {}, 0, 0, 0
    for b, _, key in sorted(boxes, key=lambda t: -(t[0][4] + t[0][5])):
        if key in spots: continue
        w, h = 2 * (b[3] + b[5]), b[4] + b[5]
        if x + w > U: x, y, row = 0, y + row, 0
        assert y + h <= U, (name, "the sheet is full")
        spots[key] = (x, y); x += w; row = max(row, h)
    img = np.zeros((U * S, U * S, 4), np.float64)
    for b, left, key in boxes:
        if key in seen: continue
        seen[key] = 1
        for f, (fx, fy, fw, fh) in faces(*spots[key], *b[3:6]).items():
            if fw * fh == 0: continue
            a = np.zeros((fh * S, fw * S, 4)); a[..., 3] = 255
            b[6](a, f)
            if left and "wing" in b[6].__qualname__: a = a[:, ::-1]
            img[fy * S:(fy + fh) * S, fx * S:(fx + fw) * S] = a
    Image.fromarray(np.clip(img, 0, 255).astype(np.uint8)).save(OUT + name + ".png")
    out, i = [f"    static LayerDefinition {name}() {{", "        MeshDefinition mesh = new MeshDefinition();", "        PartDefinition root = mesh.getRoot();"], 0
    fl = lambda q: f"{float(q):g}f"
    for n, par, at, turn, bs in parts:
        cubes = ""
        for b in bs:
            _, left, key = boxes[i]; i += 1
            u, v = spots[key]
            puff = f", new CubeDeformation(0, {b[7]}f, 0)" if len(b) > 7 else ""
            cubes += f"\n                .texOffs({u}, {v}).mirror({'true' if left else 'false'}).addBox({', '.join(fl(q) for q in b[:6])}{puff})"
        pose = f"PartPose.offsetAndRotation({', '.join(fl(q) for q in (*at, *turn))})" if turn else f"PartPose.offset({', '.join(fl(q) for q in at)})"
        out.append(f"        PartDefinition {n} = {par or 'root'}.addOrReplaceChild(\"{n}\", CubeListBuilder.create(){cubes}, {pose});")
    return "\n".join(out + [f"        return LayerDefinition.create(mesh, {U}, {U});", "    }"])


body = "\n\n".join(make(n, p) for n, p in (("robo_man", robo), ("animated_king", king), ("deathmoth", moth)))
open(JAVA, "w").write(f'''package net.lal.backrooms.level94.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Generated by tools/make_motion_creatures.py: the shapes of the Robo-Men, the King and the Deathmoths. Do not edit. */
@SuppressWarnings("unused")
final class MotionShapes {{
{body}
}}
''')
print("Motion's creatures written")
