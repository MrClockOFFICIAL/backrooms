#!/usr/bin/env python3
"""Pipe Dreams: the walls (4 x 4 blocks to a picture, so that cracks, rust and missing plaster run over the edges of blocks), and the pipes, all of them round, with what holds
them up, what lights them and what's left of the walls behind. Run it again after changing it; nothing it writes is edited by hand."""
import json, math, os
import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
R = ROOT + "/src/main/resources/assets/backrooms/"
rng = np.random.default_rng(22)
N = 128                                                                    # a picture: 4 blocks of 32
FACE = {"north": 0, "east": 90, "south": 180, "west": 270}                # models are drawn looking north


def w(path, o):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(o, open(path, "w"), indent=1)


def noise(n, cx, cy=None):
    cy = cy or cx
    g = rng.random((cy, cx)); g = np.pad(g, ((0, 1), (0, 1)), mode="wrap")
    ty, tx = np.arange(n) * cy / n, np.arange(n) * cx / n
    i, j = ty.astype(int), tx.astype(int); f, h = ty - i, tx - j
    f = (f * f * (3 - 2 * f))[:, None]; h = h * h * (3 - 2 * h)
    return (g[i][:, j] * (1 - h) + g[i][:, j + 1] * h) * (1 - f) + (g[i + 1][:, j] * (1 - h) + g[i + 1][:, j + 1] * h) * f


def clouds(n, c=4): return (noise(n, c) + .5 * noise(n, c * 2) + .25 * noise(n, c * 4)) / 1.75


def base(col, n=N, rough=1.0, grain=4.0):
    v = 1 + rough * (.34 * (clouds(n) - .5) + .10 * (noise(n, n // 4) - .5)) + rng.normal(0, grain / 255, (n, n))
    return np.array(col, float)[None, None] * v[..., None]


def over(a, m, col):
    m = np.clip(m, 0, 1)[..., None]
    c = np.asarray(col, float)
    return a * (1 - m) + (c if c.ndim == 3 else c[None, None]) * m


def edge(m):
    """The rim of a mask, lit from above: dark under its top edge, light along its bottom one."""
    d = np.roll(m, 1, 0).astype(int) - m.astype(int)
    return (d < 0), (d > 0)


def cracks(a, k, dark=.45, n=N):
    for _ in range(k):
        x, y, t = rng.integers(0, n), rng.integers(0, n), rng.random() * 6.3
        for _ in range(rng.integers(20, 70)):
            t += rng.normal(0, .45); x += math.cos(t); y += math.sin(t)
            a[int(y) % n, int(x) % n] *= dark
            if rng.random() < .25: a[(int(y) + 1) % n, int(x) % n] *= .8
    return a


def streaks(a, k, col, n=N, long=(20, 90), strong=.75):
    for _ in range(k):
        x, y, ln, wd = rng.integers(0, n), rng.integers(0, n), rng.integers(*long), rng.integers(1, 6)
        for q in range(ln):
            f = strong * (1 - q / ln) * (.6 + .4 * rng.random())
            for s in range(wd): i, j = (y + q) % n, (x + s + int(2 * math.sin(q * .09))) % n; a[i, j] = a[i, j] * (1 - f) + np.array(col) * f
    return a


def bricks(a, bw, bh, joint, depth=.62, vary=.22, n=N):
    yy, xx = np.mgrid[0:n, 0:n]
    r = yy // bh; x = xx + (r % 2) * bw // 2
    k = rng.random((n // bh + 1, n // bw + 2))[r, (x // bw) % (n // bw)]
    a = a * (1 + vary * (k - .5))[..., None]
    j = (yy % bh < joint) | (x % bw < joint)
    a[j] *= depth
    a[(yy % bh == joint) & ~j] *= 1.10; a[(yy % bh == bh - 1) & ~j] *= .86
    return a


LIFT = {"plaster": (1.2, 1.2, 1.18), "white": (1.16, 1.15, 1.12), "concrete": (1.12, 1.12, 1.1), "warm": (1.22, 1.12, .9), "paint": (1.1, 1.08, 1.0), "blockwall": (1.12, 1.12, 1.1), "garage": (1.06, 1.06, 1.04)}      # the lamps in the author's images are close to white on the walls
FIRST = {}


def save(name, a):
    kind, _, v = name.rpartition("_")
    if kind in LIFT: a = np.dstack([a[..., :3] * np.array(LIFT[kind]), *([a[..., 3]] if a.shape[2] > 3 else [])])
    if kind in ("floor", "mud") and v.isdigit():                              # its pictures lie side by side on the floor: every one has the first one's edges
        if v == "0": FIRST[kind] = a.copy()
        else: q = np.minimum(np.arange(N), N - 1 - np.arange(N)) / 14.; q = np.clip(np.minimum(q[:, None], q[None, :]) + .5 * (clouds(N, 6) - .5), 0, 1)[..., None]; a = a * q + FIRST[kind] * (1 - q)
    p = R + "textures/block/pipes/" + name + ".png"
    os.makedirs(os.path.dirname(p), exist_ok=True)
    a = np.asarray(a, float).clip(0, 255).astype("uint8")
    Image.fromarray(a).save(p)


def writing(a):
    """Something was stencilled here once. It can't be read."""
    y, x = rng.integers(30, 60), rng.integers(8, 40)
    for _ in range(rng.integers(5, 9)):
        ww = rng.integers(5, 9)
        for _ in range(4):
            if rng.random() < .5: q = rng.integers(0, 14); a[(y + q) % N:(y + q + 2) % N, x % N:(x + ww) % N] *= .72
            else: q = rng.integers(0, ww); a[y:y + 14, (x + q) % N:(x + q + 2) % N] *= .72
        x += ww + 3
    a[y - 2:y + 18] = a[y - 2:y + 18] * .75 + a[y - 2:y + 18].mean((0, 1)) * .25
    return a


def spray(a, k, n=N):
    """Orange and pink marks for whoever digs here next: arrows, crosses, rings and lines, none of them anything."""
    for _ in range(k):
        col = np.array(((255, 92, 26), (255, 92, 26), (240, 62, 150))[rng.integers(0, 3)], float); x, y, kind = rng.integers(10, n - 10), rng.integers(50, 104), rng.integers(0, 4)
        pts = {0: [(-9, 0, 9, 0), (9, 0, 3, -6), (9, 0, 3, 6)], 1: [(-7, -7, 7, 7), (-7, 7, 7, -7)], 2: [(7 * math.cos(t / 2), 7 * math.sin(t / 2), 7 * math.cos(t / 2 + .5), 7 * math.sin(t / 2 + .5)) for t in range(13)], 3: [(0, -12, 0, 10), (-6, -12, 6, -12)]}[kind]
        for x0, y0, x1, y1 in pts:
            for q in np.linspace(0, 1, 26):
                cx, cy = x + x0 + (x1 - x0) * q, y + y0 + (y1 - y0) * q
                for _ in range(7):
                    i, j = int(cy + rng.normal(0, 1.0)) % n, int(cx + rng.normal(0, 1.0)) % n; a[i, j] = a[i, j] * .25 + col * .75
        for _ in range(3):                                                    # where it ran
            j = int(x + rng.integers(-6, 7)) % n
            for q in range(rng.integers(5, 16)): i = (y + 4 + q) % n; a[i, j] = a[i, j] * .5 + col * .5
    return a


def big_textures():
    for v in range(2):
        m = base((52, 45, 38), rough=1.7, grain=5); wet = clouds(N, 4) > .6; m = over(m, wet * .5, (30, 27, 25))
        for c in (22, 34, 86, 98):                                            # a machine has been along here
            for x in range(N):
                y = int(c + 3 * math.sin(x * 2 * math.pi / N + v)); m[(y - 3) % N:(y + 4) % N or N, x] *= .72 if x % 8 < 4 else 1.12
        save(f"mud_{v}", m)
        save(f"dirt_{v}", base((78, 65, 50), rough=1.9, grain=10) * (1 - .22 * (noise(N, 64) > .8))[..., None])
        b = bricks(base((158, 154, 144), rough=.8), 32, 16, 1, .74, .14); b = streaks(b, 4, (112, 106, 96), strong=.45); save(f"blockwall_{v}", spray(b, 1))
        save(f"spray_{v}", spray(streaks(base((150, 146, 136), rough=.9), 4, (104, 98, 88), strong=.5), 7))
        yy, xx = np.mgrid[0:N, 0:N]; col = ((214, 210, 196), (196, 200, 196))[v]; g = base(col, rough=.35, grain=2)
        for r in range(4):
            y = r * 32; g[y] *= .5; g[y + 1] *= 1.12; g[y + 31] *= .72
            for q in range(4):
                x = q * 32
                if r in (1,) or v and r == 2: g[y + 8:y + 25, x + 6:x + 27] = np.array([26, 30, 32]) + 26 * np.clip(1 - abs((xx[y + 8:y + 25, x + 6:x + 27] - x + yy[y + 8:y + 25, x + 6:x + 27] - y) - 30) / 5, 0, 1)[..., None]; g[y + 7, x + 5:x + 28] *= .6; g[y + 25, x + 5:x + 28] *= 1.1
                else: g[y + 7, x + 5:x + 28] *= .8; g[y + 25, x + 5:x + 28] *= 1.07
        g = over(g, np.clip((yy - 78) / 44, 0, 1) ** 1.4 * .85 * (.7 + .5 * clouds(N)), (92, 68, 42)); g = streaks(g, 5, (126, 88, 54), strong=.4); save(f"garage_{v}", g)
    n = 32; r = lambda c, q=1.0: base(c, n, q, 5)
    st = r((84, 70, 60), 1.3); m = clouds(n, 4) > .6; save("girder", over(st, m * .7, (112, 62, 40)))
    save("marker", r((250, 92, 30), .6)); save("machine", r((206, 160, 36), .9)); save("tread", r((40, 40, 42), .8) * (1 - .4 * (np.arange(n) % 8 < 3))[:, None, None]); save("dark_glass", r((30, 36, 40), .6))
    c = r((158, 126, 82), .8) * (1 + .16 * np.sin(np.arange(n) * .8 + 2 * noise(n, 2)[0]))[None, :, None]; save("cloth", c)
    save("red_on", np.ones((16, 16, 3)) * np.array([255, 56, 40])); save("work_on", np.ones((16, 16, 3)) * np.array([255, 250, 230])); save("carton", r((156, 122, 82), .6))
    fr = []                                                                    # rings where the water comes up from below: 12 pictures of 32, one under the other
    yy, xx = np.mgrid[0:64, 0:64]; d = np.hypot(yy - 31.5, xx - 31.5)
    for k in range(12):
        q = np.sin((d / 5.2 - k / 12) * 2 * math.pi) * np.clip(1 - d / 31, 0, 1) ** .8; al = np.clip(np.abs(q) - .25, 0, 1) * 150
        fr.append(np.dstack([np.where(q[..., None] > 0, np.array([226, 206, 166.]), np.array([52, 38, 24.])), al]))
    yy, xx = np.mgrid[0:32, 0:32]; d = np.hypot(yy - 15.5, xx - 15.5) / 16
    for n_, c_ in (("halo_white", (255, 252, 238)), ("halo_warm", (255, 214, 140))): save(n_, np.dstack([np.ones((32, 32, 3)) * np.array(c_, float), np.clip(1 - d, 0, 1) ** 2.2 * 150]))
    gl = []                                                                    # a lamp in moving water: a broken streak, 8 pictures
    for k in range(8):
        a_ = np.zeros((32, 32))
        for y in range(32):
            wd_ = 2.2 + 1.6 * math.sin(y * 1.9 + k * math.pi / 4) + 1.2 * math.sin(y * .83 - k * math.pi / 2); c_ = 15.5 + 1.8 * math.sin(y * 1.3 + k * math.pi / 4)
            a_[y] = np.clip(wd_ + .8 - np.abs(np.arange(32) - c_), 0, 1) * (1 - abs(y - 15.5) / 16) ** .7 * (.55 + .45 * math.sin(y * 2.4 + k * math.pi / 2))
        gl.append(np.dstack([np.ones((32, 32, 3)) * np.array([255, 240, 206.]), np.clip(a_, 0, 1) * 200]))
    save("glint", np.vstack(gl)); w(R + "textures/block/pipes/glint.png.mcmeta", {"animation": {"frametime": 4, "interpolate": True}})
    save("rings", np.vstack(fr)); w(R + "textures/block/pipes/rings.png.mcmeta", {"animation": {"frametime": 3, "interpolate": True}})


def textures():
    for v in range(2):
        c = base((122, 119, 112), rough=1.1); c = cracks(c, 4); c = streaks(c, 5, (74, 70, 64), strong=.5)
        c[rng.random((N, N)) < .006] *= .6; save(f"concrete_{v}", c)
        f = base((104, 102, 98), rough=1.2, grain=5); m = clouds(N, 3) > .60; f = over(f, m * .45, (52, 48, 44)); f = cracks(f, 3, .6); save(f"floor_{v}", f)
        p = base((208, 206, 198), rough=.5, grain=3); p = streaks(p, 7, (150, 128, 96), strong=.45); p = cracks(p, 9, .55)
        m = clouds(N, 3) + .10 * noise(N, 32); m = m > (.66 if v else .60)                              # where the plaster has come off
        hole = bricks(base((112, 106, 98), rough=1.2), 16, 8, 1, .7); p = np.where(m[..., None], hole * .92, p)
        t, b = edge(m); p[b] *= 1.12; p[t] *= .42; p[np.roll(t, 1, 0) & m] *= .6; save(f"plaster_{v}", p)
        b = bricks(base((96, 80, 70), rough=1.2), 16, 8, 1); m = clouds(N, 4) > .63; b = over(b, m * .55, (40, 36, 34)); b = streaks(b, 4, (150, 142, 128), strong=.35); save(f"brick_{v}", b)
        q = bricks(base((186, 180, 164), rough=.7), 16, 8, 1, .80, .12); m = clouds(N, 5) + .1 * noise(N, 32) > .66
        q = np.where(m[..., None], bricks(base((128, 104, 84)), 16, 8, 1, .7), q); q = streaks(q, 11, (122, 62, 30), long=(40, 120)); q = over(q, (np.linspace(0, 1, N)[:, None] * np.ones((1, N))) ** 4 * .5, (62, 54, 44)); save(f"white_{v}", q)
        a = base((168, 148, 110), rough=.9); a = bricks(a, 32, 21, 1, .84, .10); a = streaks(a, 6, (96, 74, 48), strong=.5); a = writing(a); m = clouds(N, 4) > .68; a = over(a, m * .5, (92, 74, 52)); save(f"warm_{v}", a)
        s = base((196, 180, 146), rough=.6); n1 = clouds(N, 4) + .16 * noise(N, 32); m = n1 > (.70 if v else .74); s = np.where(m[..., None], base((92, 66, 44), rough=1.4), s); t, b = edge(m); s[t] *= .55; s[b] *= 1.2
        s = over(s, ((n1 > .62) & ~m) * .4, (150, 124, 86)); save(f"paint_{v}", s)
    n = 32
    def around(col, rough=1.0): return base(col, n, rough, 5)
    wr = around((206, 196, 170), .8); m = clouds(n, 2) > .62; wr = over(wr, m * .5, (150, 118, 78)); save("wrap", wr)
    save("wrap_band", around((168, 156, 130), .6))
    ru = around((116, 62, 38), 1.5); m = clouds(n, 4) > .58; ru = over(ru, m * .8, (70, 48, 40)); ru[rng.random((n, n)) < .07] *= 1.35; save("rust", ru)
    save("steel", around((120, 122, 122), .9)); pl = around((190, 184, 176), .8); m = clouds(n, 4) > .66; pl = over(pl, m * .7, (128, 78, 46)); save("pale", pl)
    save("cable", around((40, 40, 43), .6)); save("cable_grey", around((92, 96, 104), .6)); save("cable_yellow", around((150, 124, 48), .6))
    rl = around((106, 46, 34), 1.2); m = clouds(n, 4) > .62; rl = over(rl, m * .7, (66, 46, 42)); save("rail", rl)
    wd = around((92, 76, 58), .8) * (1 + .18 * np.sin(np.arange(n) * 2.1 + 3 * noise(n, 2, 2)[0]))[None, :, None]; save("wood", wd)
    d = around((98, 101, 102), .7); d[0] *= .5; d[1] *= 1.3; save("duct", d)
    t = np.ones((n, n, 3)) * np.array([252, 250, 240]); t[:2] *= .8; save("tube_on", t); save("tube_off", around((120, 120, 114), .5)); save("fixture", around((150, 150, 146), .6))
    save("bulb_on", np.ones((16, 16, 3)) * np.array([255, 232, 178])); save("bulb_off", base((112, 104, 90), 16, .5)); save("brass", base((146, 112, 52), 16, 1))


# ------------------------------------------------------------------ models

def T(m): return "backrooms:block/pipes/" + m


def facet(a, b, face, t, uv, rot=None):
    e = {"from": [round(q, 4) for q in a], "to": [round(q, 4) for q in b], "faces": {f: {"uv": u, "texture": "#" + t} for f, u in zip(face, uv)}}
    if rot: e["rotation"] = rot
    return e


def tube(axis, p, q, r, t, a=0, b=16, sides=8, cap=False):
    """A round pipe along an axis, its middle at (p, q) of the other two (in the order x, y, z), from a to b."""
    out, h = [], r * math.tan(math.pi / sides)
    turns = (0, 45) if sides == 8 else (0, 22.5, 45, -22.5)
    ax = "xyz".index(axis); o = [k for k in range(3) if k != ax]
    lo, hi = ("west", "down", "north"), ("east", "up", "south")
    for n, ang in enumerate(turns):
        for k in range(2):                                                 # the pair of sides looking along o[k], and back
            A, B = [0, 0, 0], [0, 0, 0]
            A[ax], B[ax] = a, b
            for m, c in ((0, p), (1, q)): g = r if m == k else h; A[o[m]], B[o[m]] = c - g, c + g
            s = (n * 2 + k) * 16 / sides / 1.0 % 14
            wd = max(1.0, min(3, 2 * h)); u = [0, s, 16, s + wd] if ax != 1 else [s, 0, s + wd, 16]
            rot = None
            if ang: org = [8, 8, 8]; org[o[0]], org[o[1]] = p, q; rot = {"origin": org, "axis": axis, "angle": ang}
            e = facet(A, B, (lo[o[k]], hi[o[k]]), t, (u, u), rot)
            if ax == 0 and k == 0 or ax == 2 and k == 1:                   # which way the picture runs on those faces
                for f in e["faces"].values(): f["rotation"] = 0
            if ax == 2 and o[k] == 1:
                for f in e["faces"].values(): f["rotation"] = 90
            if cap:
                for f in (lo[ax], hi[ax]): e["faces"][f] = {"uv": [2, 2, 6, 6], "texture": "#" + t}
            out.append(e)
    return out


def box(a, b, t, skip=()):
    f = {}
    for n in FACE.keys() | {"up", "down"}:
        if n in skip: continue
        i, j = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}[n]
        wd, hg = min(16, b[i] - a[i]), min(16, b[j] - a[j]); f[n] = {"uv": [0, 0, round(wd, 3), round(hg, 3)], "texture": "#" + t}
    return {"from": [round(q, 4) for q in a], "to": [round(q, 4) for q in b], "faces": f}


def model(n, e, parent=True):
    tex = sorted({f["texture"][1:] for x in e for f in x["faces"].values()})
    w(R + f"models/block/pipes/{n}.json", {"parent": "minecraft:block/block", "ambientocclusion": True, "textures": {**{t: T(t) for t in tex}, "particle": T(tex[0])} if tex else {"particle": T("steel")}, "elements": e})


def state(n, v): w(R + f"blockstates/pd_{n}.json", v if "multipart" in v else {"variants": v})


def item(n, m): w(R + f"items/pd_{n}.json", {"model": {"type": "minecraft:model", "model": T(m)}})


def turned(n, props):
    """{state without facing: model}, turned four ways."""
    out = {}
    for s, m in props.items():
        for f, y in FACE.items():
            v = {"model": T(m)}
            if y: v["y"] = y
            out[",".join(x for x in (f"facing={f}", s) if x)] = v
    state(n, out)


MURALS = ("concrete", "floor", "plaster", "brick", "white", "warm", "paint", "mud", "dirt", "blockwall", "spray", "garage")


def murals():
    for m in MURALS:
        st = {}
        for v in range(2):
            for a in range(4):
                for b in range(4):
                    u, y = a * 4, 12 - b * 4; q, r = [u, y, u + 4, y + 4], [u + 4, y, u, y + 4]                # (seen from behind it runs the other way)
                    k = f"{m}_{v}_{a}{b}"
                    f = {"south": q, "north": r, "west": q, "east": r, "up": [u, b * 4, u + 4, b * 4 + 4], "down": [u, b * 4 + 4, u + 4, b * 4]}
                    faces = lambda c=True: {n: {"uv": z, "texture": "#t", **({"cullface": n} if c else {})} for n, z in f.items()}
                    w(R + f"models/block/pipes/{k}.json", {"parent": "minecraft:block/block", "textures": {"t": T(f"{m}_{v}"), "particle": T(f"{m}_{v}")}, "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": faces()}]})
                    st[f"a={a},b={b},v={v}"] = {"model": T(k)}
                    if m == "paint":                                        # the low ceiling: the upper half of a block
                        g = faces(); g["down"].pop("cullface")
                        for n in ("south", "north", "west", "east"): z = list(g[n]["uv"]); z[3] = z[1] + 2; g[n]["uv"] = z
                        w(R + f"models/block/pipes/low_{k}.json", {"parent": "minecraft:block/block", "textures": {"t": T(f"{m}_{v}"), "particle": T(f"{m}_{v}")}, "elements": [{"from": [0, 8, 0], "to": [16, 16, 16], "faces": g}]})
        state(m, st); item(m, f"{m}_0_00")
    state("low_ceiling", {f"a={a},b={b},v={v}": {"model": T(f"low_paint_{v}_{a}{b}")} for v in range(2) for a in range(4) for b in range(4)}); item("low_ceiling", "low_paint_0_00")


def bank():
    """The pipes on one side of a steam tunnel and the railing before them, four blocks high, looking north at the tunnel (which is that way)."""
    x = lambda q, y, r, t, s=8: tube("x", y, q, r, t, sides=s)               # along the tunnel: at height y, q in from the tunnel
    rail = lambda: tube("y", 8, 1.2, .75, "rail")
    parts = {0: x(6, 2.6, 1.7, "rust") + x(6.5, 7, 2.3, "pale") + x(7, 12.4, 2.0, "steel") + x(12.5, 4.5, 2.6, "wrap") + [box([-0.0, 0, 15.2], [16, 16, 16], "rust", ("north", "east", "west", "up", "down"))][:0],
             1: x(9, 11.6, 7.2, "wrap", 16) + x(4.6, 1.6, 1.8, "pale") + x(1.2, 1.0, .7, "rail") + x(1.2, 12, .7, "rail"),
             2: x(7, 9.6, 2.4, "rust") + x(12, 13.6, 1.5, "steel") + x(5.6, 5.6, 1.1, "cable_grey"),
             3: x(4, 2.6, 1.3, "steel") + x(9, 5, 2.6, "pale") + x(13, 1.6, .7, "cable") + x(6, 11, 1.6, "rust") + x(12, 12, 2.2, "wrap") + x(2, 8, .8, "cable") + x(2.6, 13.6, .9, "cable_yellow")}
    props = {}
    for p, e in parts.items():
        post = rail() if p < 3 else []
        band = {0: x(6.5, 7, 2.9, "rust")[:0], 1: tube("x", 11.6, 9, 7.7, "wrap_band", 6.5, 9.5, 16), 2: tube("x", 9.6, 7, 3.1, "rust", 6, 10), 3: []}[p]
        riser = tube("y", 8, 9, 6.6, "wrap", sides=16) if p > 1 else [] if p == 0 else tube("y", 8, 9, 6.6, "wrap", 11.6, 16, 16)
        for v, extra in enumerate(([], post, band, riser + post)):
            model(f"bank_{p}_{v}", e + extra); props[f"look={v},part={p}"] = f"bank_{p}_{v}"
    turned("bank", props); item("bank", "bank_1_1")


OVER = [None,                                                                # what hangs in a block of the ceiling: (across, up within half a block, thickness, which)
        [(2, 5.6, 1.5, "steel"), (5.4, 6.6, .6, "cable"), (7, 6.4, .5, "cable"), (10.4, 4.6, 2.2, "wrap"), (14, 6.4, .8, "rust"), (12.8, 2.2, .5, "cable_grey")],
        [(1.6, 6.8, .5, "cable"), (4.6, 4.2, 2.5, "pale"), (8.6, 6.6, .9, "steel"), (11, 5.2, .5, "cable"), (12.6, 6, .5, "cable_yellow"), (14.8, 3.4, .9, "rust"), (8.6, 2.4, .5, "cable")],
        [(3, 5, 1.0, "rust"), (6, 5, 1.0, "rust"), (9, 5, 1.0, "steel"), (12.4, 5.4, 1.9, "steel"), (1, 6.8, .5, "cable"), (15, 6.8, .5, "cable"), (7.4, 2.4, .5, "cable_grey")],
        [(2, 6.8, .5, "cable"), (3.4, 6.6, .5, "cable"), (4.8, 6.8, .5, "cable_grey"), (6.4, 6.6, .5, "cable"), (10, 5, 1.7, "rust"), (14, 5.2, 1.3, "pale"), (3.4, 3, 1.1, "steel")],
        [(5, 4.4, 3.0, "wrap"), (10, 6.6, .8, "steel"), (12.4, 6.2, .8, "steel"), (14.8, 5.8, .8, "steel"), (10.6, 3, .5, "cable"), (1, 6.6, .5, "cable")],
        [(3, 6.6, .8, "steel"), (5, 6.8, .4, "cable"), (12, 6.8, .4, "cable")],                                      # the dark passage: hardly anything
        [(11, 6, 1.1, "rust"), (4, 6.9, .4, "cable")],                                                               # the warm one
        [(8, 4.6, 2.9, "duct"), (2, 6.8, .5, "cable")]]


def overhead():
    parts = []
    for n, l in enumerate(OVER):
        if not l: continue
        ex = [e for a, y, r, t in l for e in tube("x", y + 8, a, r, t)]; ez = [e for a, y, r, t in l for e in tube("z", a, y, r, t)]   # (those along x hang above those along z, so they cross)
        hx = [box([7.4, min(y - r for _, y, r, _ in l) + 7.5, 0], [8.6, min(y - r for _, y, r, _ in l) + 8.1, 16], "rail")]
        hz = [box([0, min(y - r for _, y, r, _ in l) - .5, 7.4], [16, min(y - r for _, y, r, _ in l) + .1, 8.6], "rail"), box([.6, min(y - r for _, y, r, _ in l), 7.7], [1.1, 16, 8.3], "rail")]
        model(f"over_x_{n}", ex); model(f"over_z_{n}", ez); model(f"hang_x_{n}", hx); model(f"hang_z_{n}", hz)
        for a in "xz":
            parts.append({"when": {f"along_{a}": str(n)}, "apply": {"model": T(f"over_{a}_{n}")}})
            parts.append({"when": {f"along_{a}": str(n), "hung": "true"}, "apply": {"model": T(f"hang_{a}_{n}")}})
    state("overhead", {"multipart": parts}); item("overhead", "over_x_2")


def rest():
    x = lambda q, y, r, t, a=0, b=16, s=8: tube("x", y, q, r, t, a, b, s)
    # on the wall over the ledge; the wall is behind (south)
    model("wall_pipes_0", x(14, 12.4, 1.4, "steel") + x(14.4, 8.8, 1.1, "steel") + x(15, 2.4, .7, "steel")); model("wall_pipes_1", x(14, 12.4, 1.4, "steel") + x(14.4, 8.8, 1.1, "steel") + x(15, 2.4, .7, "steel") + [box([7, 1, 13], [8.2, 15, 16], "rail")])
    turned("wall_pipes", {"band=false": "wall_pipes_0", "band=true": "wall_pipes_1"}); item("wall_pipes", "wall_pipes_1")
    # the squeeze: 0 one pipe at the knee, 1 two of them
    for v, (lo, hi) in enumerate(((x(9.5, 8, 3.4, "pale", s=16) + x(14.6, 14, .7, "steel"), x(14.2, 7, 1.2, "pale") + x(14.8, 15, .8, "steel")),
                                  (x(9.4, 8.6, 4.2, "pale", s=16) + x(14, 1.6, 1, "rust"), x(10.6, 3, 4.0, "pale", s=16) + x(14.8, 11, .75, "steel") + x(14.8, 13, .75, "steel") + x(14.8, 15, .75, "steel")))):
        col = (3.4, 0) if v == 0 else (4.2, 4.0)
        for p, e in ((0, lo), (1, hi)):
            c = tube("x", (8, 8.6)[v], (9.5, 9.4)[v], col[0] + .8, "pale", 6.5, 9, 16) if p == 0 else tube("x", 3, 10.6, 4.8, "pale", 6.5, 9, 16) if v else []
            model(f"low_pipes_{v}{p}_0", e); model(f"low_pipes_{v}{p}_1", e + c + ([box([7, 0, 9], [8.4, 5, 10.4], "rail")] if p == 0 else []))
    turned("low_pipes", {f"band={'true' if b else 'false'},part={p},two={'true' if v else 'false'}": f"low_pipes_{v}{p}_{b}" for v in range(2) for p in range(2) for b in range(2)}); item("low_pipes", "low_pipes_10_1")
    # boards against the wall, and the brick that has come away from over them in steps
    boards = [box([k * 4 + .2, 0, 14.4 - .3 * (k % 2)], [k * 4 + 3.7, 16, 15.4], "wood", ("south",)) for k in range(4)]
    model("boards_0", boards)
    for s in range(1, 4):                                                    # 1: gone at the bottom only ... 3: nearly whole
        e = list(boards)
        for r in range(4):
            wd = max(0, min(16, 16 - (3 - r) * 4 - (3 - s) * 4 + (r % 2) * 1.6))
            if wd: b = box([0, r * 4, 11.6], [wd, r * 4 + 3.8, 16], "brick_0", ("south",)); e.append(b)
        model(f"boards_{s}", e)
    turned("boards", {f"step={s}": f"boards_{s}" for s in range(4)}); item("boards", "boards_2")
    # a beam to walk under, the pipes that stand in the way, and the ends of others
    for a, b in (("x", box([4, 5.6, 0], [15, 16, 16], "beam", ("up",))), ("z", box([0, 5.6, 4], [16, 16, 15], "beam", ("up",)))): model("beam_" + a, [b])
    state("beam", {"axis=x": {"model": T("beam_x")}, "axis=z": {"model": T("beam_z")}}); item("beam", "beam_x")
    up = tube("y", 8, 8, 2.2, "rust", sides=16)
    model("upright_0", up); model("upright_1", up + tube("y", 8, 8, 3, "steel", 7, 10, 16, True)); model("upright_2", up + tube("y", 8, 8, 3.6, "rust", 0, 1.6, 16, True))
    state("upright", {f"look={v}": {"model": T(f"upright_{v}")} for v in range(3)}); item("upright", "upright_1")
    wheel = lambda cx, y, z: tube("y", cx, z, 2.4, "rail", y, y + .7, 8, True) + tube("y", cx, z, .5, "steel", y - 2, y + 1)
    s0 = tube("z", 5, 7, .9, "pale", 7, 16) + tube("y", 5, 7, .9, "pale", 7, 13, 8, True) + tube("y", 5, 7, 1.4, "rust", 12, 13.4, 8, True)
    s1 = x(12, 6, .9, "pale", 0, 16) + tube("z", 6, 6, .8, "pale", 12, 16) + wheel(10, 9.4, 12)
    s2 = tube("y", 4, 12, 1.5, "rust", 0, 7, 8, True) + tube("y", 9, 13, 1.2, "steel", 0, 5, 8, True) + tube("y", 12.6, 11, 1.0, "cable", 0, 8.6, 8, True)
    for v, e in enumerate((s0, s1, s2)): model(f"stub_{v}", e)
    turned("stub", {f"look={v}": f"stub_{v}" for v in range(3)}); item("stub", "stub_1")
    # the lamps
    for on in (0, 1):
        t = "tube_on" if on else "tube_off"; lit = "true" if on else "false"
        case = [box([-4, 12, 5], [20, 13.6, 11], "fixture"), box([-1, 13.6, 7.7], [-.4, 16, 8.3], "rail"), box([16.4, 13.6, 7.7], [17, 16, 8.3], "rail")] + tube("x", 11.4, 6.6, .75, t, -3, 19) + tube("x", 11.4, 9.4, .75, t, -3, 19)
        model(f"strip_{on}", case + (halo(10, "halo_white") if on else []))
        b = tube("y", 8, 8, 1.6, "bulb_on" if on else "bulb_off", 8, 11.4, 8, True) + tube("y", 8, 8, 1.1, "brass", 11.4, 13.4) + tube("y", 8, 8, .35, "cable", 13.4, 16)
        model(f"bulb_{on}", b + (halo(9.6, "halo_warm", .9) if on else []))
    state("strip", {f"axis={a},lit={l}": {"model": T(f"strip_{int(l == 'true')}"), **({"y": 90} if a == "z" else {})} for a in "xz" for l in ("true", "false")}); item("strip", "strip_1")
    state("bulb", {f"lit={l}": {"model": T(f"bulb_{int(l == 'true')}")} for l in ("true", "false")}); item("bulb", "bulb_1")


def halo(y, t, wide=1.0):
    """Two crossed sheets of light round a lamp: too bright to look at."""
    r = 14 * wide; out = []
    for a, b, f in (([8 - r, y - 14, 8], [8 + r, y + 14, 8], ("north", "south")), ([8, y - 14, 8 - r], [8, y + 14, 8 + r], ("east", "west"))):
        out.append({"from": a, "to": b, "shade_direction_override": "up", "light_emission": 15, "faces": {q: {"uv": [0, 0, 16, 16], "texture": "#" + t} for q in f}})
    return out


def places():
    """What's in the dig and in the flooded garage."""
    for a, b in (("x", [box([2, 0, 0], [14, 3, 16], "girder"), box([6.5, 3, 0], [9.5, 13, 16], "girder"), box([2, 13, 0], [14, 16, 16], "girder")]), ("z", [box([0, 0, 2], [16, 3, 14], "girder"), box([0, 3, 6.5], [16, 13, 9.5], "girder"), box([0, 13, 2], [16, 16, 14], "girder")])): model("girder_" + a, b)
    state("girder", {"axis=x": {"model": T("girder_x")}, "axis=z": {"model": T("girder_z")}}); item("girder", "girder_x")          # (the axis is the tunnel's: it lies across it)
    for k in range(1, 9):
        for v in range(2):
            u = [v * 8, 0, v * 8 + 4, 4]; f = {n: {"uv": [u[0], 4 - k / 2, u[2], 4], "texture": "#t"} for n in FACE}; f["up"] = {"uv": u, "texture": "#t"}
            w(R + f"models/block/pipes/heap_{k}_{v}.json", {"parent": "minecraft:block/block", "textures": {"t": T("dirt_0"), "particle": T("dirt_0")}, "elements": [{"from": [0, 0, 0], "to": [16, 2 * k, 16], "faces": f}]})
    state("heap", {f"layers={k}": [{"model": T(f"heap_{k}_{v}"), "y": y} for v in range(2) for y in (0, 90, 180, 270)] for k in range(1, 9)}); item("heap", "heap_4_0")
    lean = {"origin": [8, 0, 8], "axis": "x", "angle": 22.5}
    post = box([6.6, 0, 6.6], [9.4, 17, 9.4], "marker"); tilted = dict(post, rotation=lean)
    foot = box([5.6, 0, 5.6], [10.4, 1.4, 10.4], "tread")
    model("marker_0", [post, foot]); model("marker_1", [tilted, foot]); turned("marker", {"look=0": "marker_0", "look=1": "marker_1"}); item("marker", "marker_0")
    B = lambda a, b, t: box(a, b, t)
    m = [B([-7, 0, -12], [-1, 7, 26], "tread"), B([17, 0, -12], [23, 7, 26], "tread"), B([-1, 4, -10], [17, 15, 25], "machine"), B([0, 15, 4], [16, 28, 20], "dark_glass"), B([-1, 28, 3], [17, 30, 21], "machine"), B([1, 15, 20], [15, 21, 25], "machine"),
         B([-1, 15, 3.6], [1, 28, 5], "machine"), B([15, 15, 3.6], [17, 28, 5], "machine"), B([-6, 1, -16], [22, 9, -13], "girder"), B([1, 6, -14], [3.4, 9, -9], "girder"), B([12.6, 6, -14], [15, 9, -9], "girder")]
    model("machine_0", m); turned("machine", {"": "machine_0"}); w(R + "items/pd_machine.json", {"model": {"type": "minecraft:model", "model": T("machine_0")}})
    lamp = tube("y", 8, 8, 3.4, "fixture", 9, 12, 8, True) + tube("y", 8, 8, 2.6, "work_on", 7, 9, 8, True) + tube("y", 8, 8, .35, "cable", 12, 16)
    model("work_light_1", lamp + halo(8, "halo_white")); model("work_light_0", [json.loads(json.dumps(e).replace("work_on", "bulb_off")) for e in lamp]); state("work_light", {"lit=true": {"model": T("work_light_1")}, "lit=false": {"model": T("work_light_0")}}); item("work_light", "work_light_1")
    model("big_pipe_x", tube("x", 8, 8, 5.6, "steel", sides=16) + tube("x", 8, 8, 6.4, "steel", 0, 1.4, 16)); model("big_pipe_z", tube("z", 8, 8, 5.6, "steel", sides=16) + tube("z", 8, 8, 6.4, "steel", 0, 1.4, 16))
    state("big_pipe", {"axis=x": {"model": T("big_pipe_x")}, "axis=z": {"model": T("big_pipe_z")}}); item("big_pipe", "big_pipe_x")
    red = [B([5, 6, 13], [11, 12, 16], "fixture"), B([6, 7, 11.4], [10, 11, 13], "red_on")]; model("red_lamp", red); turned("red_lamp", {"": "red_lamp"}); item("red_lamp", "red_lamp")
    cl = [box([k * 2, (0, 1.6, .6, 2.4, 1, 0, 2, .8)[k], 7 + (k % 2) * .9 + .4 * math.sin(k)], [k * 2 + 2, 16, 7.7 + (k % 2) * .9 + .4 * math.sin(k)], "cloth") for k in range(8)]
    model("cloth_0", cl); model("cloth_1", [dict(e, **{"from": [e["from"][0], 0, e["from"][2]]}) for e in cl] + tube("x", 15, 8, .5, "steel")); turned("cloth", {"part=0": "cloth_0", "part=1": "cloth_1"}); item("cloth", "cloth_1")
    # a bicycle, side on, one block and a bit long
    def ring(cx, cy, r, t):
        out = []
        for k in range(8):
            an = k * 45; h = r * math.tan(math.pi / 8) + .15
            if k % 2 == 0: ox, oy = round(math.cos(math.radians(an))), round(math.sin(math.radians(an))); out.append(box([cx + ox * r - (h if oy else .35), cy + oy * r - (h if ox else .35), 7.6], [cx + ox * r + (h if oy else .35), cy + oy * r + (h if ox else .35), 8.4], t))
            else: e = box([cx + (r if k in (1, 7) else -r) * 1 - .35, cy - h, 7.6], [cx + (r if k in (1, 7) else -r) * 1 + .35, cy + h, 8.4], t); e["rotation"] = {"origin": [cx, cy, 8], "axis": "z", "angle": 45 if k in (1, 5) else -45}; out.append(e)
        return out
    def bar(x0, y0, x1, y1, t, r=.4):
        ln, an = math.hypot(x1 - x0, y1 - y0), math.degrees(math.atan2(y1 - y0, x1 - x0)); an = (an + 90) % 180 - 90; mx, my = (x0 + x1) / 2, (y0 + y1) / 2
        if abs(an) <= 45: e = box([mx - ln / 2, my - r, 8 - r], [mx + ln / 2, my + r, 8 + r], t); a = an
        else: e = box([mx - r, my - ln / 2, 8 - r], [mx + r, my + ln / 2, 8 + r], t); a = an - 90 if an > 0 else an + 90
        if abs(a) > .5: e["rotation"] = {"origin": [mx, my, 8], "axis": "z", "angle": round(a / 22.5) * 22.5}
        return e
    bike = ring(0, 5.2, 4.8, "tread") + ring(17, 5.2, 4.8, "tread") + [bar(0, 5.2, 5, 11.6, "rail"), bar(0, 5.2, 7.6, 4.8, "rail"), bar(7.6, 4.8, 5.4, 12.6, "rail"), bar(5.6, 11.4, 14.6, 12, "rail"), bar(7.6, 4.8, 14.4, 11.2, "rail"), bar(17, 5.2, 14.4, 13.4, "rail"),
        box([3.4, 13, 7], [7.6, 13.9, 9], "tread"), box([13.4, 14, 5], [14.4, 14.8, 11], "steel")]
    model("bike", bike); turned("bike", {"": "bike"}); item("bike", "bike")
    model("carton_0", [box([2, -3, 2], [13, 6, 14], "carton")]); model("carton_1", [box([1, 0, 1], [15, 12, 15], "carton"), box([3, 12, 3], [12, 19, 13], "carton")]); turned("carton", {"look=0": "carton_0", "look=1": "carton_1"}); item("carton", "carton_1")
    w(R + "models/block/pipes/upwelling.json", {"parent": "minecraft:block/block", "textures": {"t": T("rings"), "particle": T("rings")}, "elements": [{"from": [-16, -.9, -16], "to": [32, -.9, 32], "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#t"}, "down": {"uv": [0, 0, 16, 16], "texture": "#t"}}}]})
    for a, u in (("x", 90), ("z", 0)): w(R + f"models/block/pipes/glint_{a}.json", {"parent": "minecraft:block/block", "textures": {"t": T("glint"), "particle": T("glint")}, "elements": [{"from": [-16, -1.1, -16], "to": [32, -1.1, 32], "shade_direction_override": "up", "light_emission": 15, "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#t", "rotation": u}}}]})
    state("glint", {"axis=x": {"model": T("glint_x")}, "axis=z": {"model": T("glint_z")}}); w(R + "items/pd_glint.json", {"model": {"type": "minecraft:model", "model": T("glint_x")}})
    state("upwelling", {"": {"model": T("upwelling")}}); w(R + "items/pd_upwelling.json", {"model": {"type": "minecraft:model", "model": T("upwelling")}})


def fittings():
    """What can be used or was left behind, and the doors."""
    n = 32; r = lambda c, q=1.0: base(c, n, q, 5)
    save("scale", r((206, 200, 188), .8)); save("red_paint", over(r((150, 34, 28), .9), (clouds(n, 4) > .62) * .7, (90, 52, 42))); save("green_steel", over(r((74, 92, 80), .8), (clouds(n, 4) > .68) * .8, (104, 66, 46)))
    save("canvas", r((112, 100, 66), 1.0)); save("hat", r((232, 178, 44), .5)); save("glove", r((176, 132, 76), .9)); save("flour", np.dstack([np.ones((n, n, 3)) * np.array([232, 226, 210.]) * (.95 + .05 * noise(n, 16)[..., None]), 255 * (clouds(n, 6) > .42)]))
    x_ = lambda y, z, rr, t, a=0, b=16: tube("x", y, z, rr, t, a, b)
    pipes = x_(12.4, 14, 1.4, "steel") + x_(8.8, 14.4, 1.1, "steel") + x_(2.4, 15, .7, "steel")
    joint = pipes + tube("x", 12.4, 14, 2.4, "rust", 5.2, 10.8, 8, True) + tube("x", 12.4, 14, 2.9, "rust", 7.4, 8.6, 8, True) + [box([6.2, 10, 11.2], [7.4, 11, 12.4], "scale"), box([8.8, 9.4, 11.4], [10, 10.6, 12.2], "scale"), box([7.4, 4, 13.2], [8.4, 9.6, 13.8], "scale")]
    model("leak_1", joint); model("leak_0", joint); turned("leak", {"open=true": "leak_1", "open=false": "leak_0"}); item("leak", "leak_1")
    def wheel(a):
        out = tube("z", 8, 8, 1.3, "steel", 9.4, 16, 8, True) + tube("z", 8, 8, 1.0, "rust", 8.4, 9.6, 8, True); R_ = 4.4
        for k in range(8):
            an = math.radians(k * 45 + a); cx, cy = 8 + R_ * math.cos(an), 8 + R_ * math.sin(an); out.append(box([cx - .85, cy - .85, 8.2], [cx + .85, cy + .85, 9.8], "red_paint"))
        for k in range(8):                                                     # (between the knobs, so that it reads as a ring)
            an = math.radians(k * 45 + a + 22.5); cx, cy = 8 + R_ * .95 * math.cos(an), 8 + R_ * .95 * math.sin(an); out.append(box([cx - 1.15, cy - 1.15, 8.6], [cx + 1.15, cy + 1.15, 9.4], "red_paint"))
        e = box([3.8, 7.5, 8.7], [12.2, 8.5, 9.3], "red_paint"); f = box([7.5, 3.8, 8.7], [8.5, 12.2, 9.3], "red_paint")
        for q in (e, f):
            if a: q["rotation"] = {"origin": [8, 8, 9], "axis": "z", "angle": 22.5}
            out.append(q)
        return out + tube("y", 8, 14, 1.5, "rust", 0, 16)
    model("valve_1", wheel(0)); model("valve_0", wheel(22.5)); turned("valve", {"open=true": "valve_1", "open=false": "valve_0"}); item("valve", "valve_1")
    model("fuse_box", [box([3, 2, 12.6], [13, 14, 16], "green_steel"), box([3.6, 2.6, 12.2], [12.4, 13.4, 12.7], "green_steel"), box([11.2, 7, 11.4], [11.9, 9.2, 12.3], "steel"), box([5, 14, 13.6], [6.2, 16, 14.8], "steel"), box([9, 14, 13.6], [10.2, 16, 14.8], "steel")]); turned("fuse_box", {"": "fuse_box"}); item("fuse_box", "fuse_box")
    left = [[box([3, 0, 5], [13, 5, 11], "canvas"), box([3.6, 5, 5.6], [12.4, 5.9, 10.4], "canvas"), box([5, 5.8, 7.6], [5.7, 8, 8.4], "tread"), box([10.3, 5.8, 7.6], [11, 8, 8.4], "tread"), box([5, 7.6, 7.6], [11, 8.3, 8.4], "tread"), box([12.4, 3, 6], [15, 3.8, 6.8], "steel")],
            [box([4, 0, 3.4], [12, .7, 12.6], "hat"), box([4.8, .7, 4.8], [11.2, 3.4, 11.2], "hat"), box([5.6, 3.4, 5.4], [10.4, 4.6, 10.6], "hat"), box([7.4, 4.6, 5.4], [8.6, 5.1, 10.6], "hat")],
            [box([3, 0, 4], [7, 1.3, 9], "glove"), box([3.1, .2, 9], [6.9, 1, 12], "glove"), box([8.4, 0, 6], [12.4, 1.2, 11], "glove"), box([8.6, .2, 2.8], [12.2, 1, 6], "glove"), box([7, .2, 7], [8, 1, 8.6], "glove")]]
    for v, e in enumerate(left): model(f"left_{v}", e)
    turned("left", {f"look={v}": f"left_{v}" for v in range(3)}); item("left", "left_0")
    model("thermos", tube("y", 8, 8, 1.7, "green_steel", 0, 6.4, 8, True) + tube("y", 8, 8, 1.9, "steel", 6.4, 8.6, 8, True) + [box([9.6, 1.6, 7.6], [10.8, 5, 8.4], "steel")]); turned("thermos", {"": "thermos"}); item("thermos", "thermos")
    w(R + "models/block/pipes/flour.json", {"parent": "minecraft:block/block", "textures": {"t": T("flour"), "particle": T("flour")}, "elements": [{"from": [0, .25, 0], "to": [16, .25, 16], "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#t"}}}]})
    state("flour", {"": [{"model": T("flour"), "y": y} for y in (0, 90, 180, 270)]}); w(R + "items/pd_flour.json", {"model": {"type": "minecraft:model", "model": T("flour")}})
    # the steel door
    for half in ("bottom", "top"):
        d = r((82, 98, 88), .7); d = over(d, (clouds(n, 4) > .7) * .8, (112, 70, 48)); d[:, :2] *= .7; d[:, -2:] *= .7; d[(0 if half == "top" else -2):(2 if half == "top" else n)] *= .7
        if half == "top": d[8:20, 11:21] = np.array([26, 30, 32]); d[7, 10:22] *= .6; d[20, 10:22] *= 1.2; d[7:21, 10] *= .7
        else: d[20:28, 6:26] = d[20:28, 6:26] * .82; d[2:6, 25:29] = np.array([150, 150, 146])
        save("door_" + half, d)
    rot = {"east": 0, "south": 90, "west": 180, "north": 270}; v = {}
    for h, hh in (("lower", "bottom"), ("upper", "top")):
        for hinge in ("left", "right"):
            for op in ("false", "true"):
                nme = f"door_{hh}_{hinge}" + ("_open" if op == "true" else ""); w(R + f"models/block/pipes/{nme}.json", {"parent": "minecraft:block/" + nme, "textures": {"bottom": T("door_bottom"), "top": T("door_top")}})
                for f, y in rot.items(): v[f"facing={f},half={h},hinge={hinge},open={op}"] = {"model": T(nme), "y": (y + (0 if op == "false" else 90 if hinge == "left" else 270)) % 360}
    state("door", v); w(R + "items/pd_door.json", {"model": {"type": "minecraft:model", "model": T("door_bottom_left")}})


NAMES = {"leak": "Cracked Joint", "valve": "Valve Wheel", "fuse_box": "Fuse Box", "door": "Steel Tunnel Door", "left": "Left Behind", "thermos": "Thermos", "flour": "Flour", "mud": "Dug Mud", "dirt": "Dug Earth", "blockwall": "Block Wall", "spray": "Marked Concrete", "garage": "Flooded Garage Door", "girder": "Steel Girder", "heap": "Heap of Dirt", "marker": "Marker Post", "machine": "Small Digging Machine", "work_light": "Work Light",
         "big_pipe": "Big Pipe", "red_lamp": "Red Lamp", "cloth": "Hanging Cloth", "bike": "Old Bicycle", "carton": "Soaked Boxes", "upwelling": "Upwelling", "glint": "Light on Water",
         "concrete": "Old Tunnel Concrete", "floor": "Tunnel Floor", "plaster": "Cracked Plaster", "brick": "Sooty Brick", "white": "White-Painted Brick", "warm": "Yellowed Concrete", "paint": "Flaking Paint",
         "low_ceiling": "Low Painted Ceiling", "bank": "Steam Pipes behind a Railing", "overhead": "Overhead Pipes", "wall_pipes": "Pipes along a Wall", "low_pipes": "Pipes at Knee Height", "boards": "Boards behind Broken Brick",
         "beam": "Low Beam", "upright": "Standing Pipe", "stub": "Pipe End", "strip": "Tunnel Strip Light", "bulb": "Bare Bulb"}


def main():
    textures(); big_textures(); save("beam", np.asarray(Image.open(R + "textures/block/pipes/warm_0.png"), float)[64:96, 64:96] * .92)
    murals(); bank(); overhead(); rest(); places(); fittings()
    p = R + "lang/en_us.json"; lang = json.load(open(p))
    for k, t in NAMES.items(): lang["block.backrooms.pd_" + k] = t
    open(p, "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
    for q in ("wither_immune", "dragon_immune"):
        p = ROOT + f"/src/main/resources/data/minecraft/tags/block/{q}.json"; d = json.load(open(p))
        d["values"] += [x for x in ("backrooms:pd_" + k for k in NAMES) if x not in d["values"]]
        json.dump(d, open(p, "w"), indent=1)


if __name__ == "__main__":
    main()
