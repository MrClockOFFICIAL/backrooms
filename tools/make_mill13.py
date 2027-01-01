#!/usr/bin/env python3
"""The remastered Fisher Mill's own blocks: its white, old and bare walls and dusty floors (4 x 4 blocks to a picture, one storey high), painted stairs, columns, windows, yellow
rails, signs, spouts and litter. Colours are the "Use" column of docs/fisher_mill_research/materials.md; no photograph is used. Every sign's words are written for the mod, or
are the plain warnings seen in the real place; there are no company names. Run it again after changing it; nothing it writes is edited by hand.

    python3 tools/make_mill13.py
"""
import json, math, os
import numpy as np
from PIL import Image, ImageDraw, ImageFont
import make_pipes as P
from make_pipes import N, clouds, noise, over, cracks, streaks, box, tube, w

P.rng = rng = np.random.default_rng(1313)
R, ROOT = P.R, P.ROOT
BOLD = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
FACE = P.FACE


def T(m): return "backrooms:block/mill/" + m


P.T = T                                                                     # the helpers' models point at this set's pictures


def save(name, a):
    p = R + "textures/block/mill/" + name + ".png"; os.makedirs(os.path.dirname(p), exist_ok=True)
    Image.fromarray(np.asarray(a, float).clip(0, 255).astype("uint8")).save(p, optimize=True)


def model(n, e, ao=True):
    tex = sorted({f["texture"][1:] for x in e for f in x["faces"].values()})
    w(R + f"models/block/mill/{n}.json", {"parent": "minecraft:block/block", "ambientocclusion": ao, "textures": {**{t: T(t) for t in tex}, "particle": T(tex[0])}, "elements": e})


def state(n, v): w(R + f"blockstates/mill_{n}.json", v if "multipart" in v else {"variants": v})
def item(n, m): w(R + f"items/mill_{n}.json", {"model": {"type": "minecraft:model", "model": T(m)}})


def turned(n, props):
    out = {}
    for s, m in props.items():
        for f, y in FACE.items(): out[",".join(x for x in (f"facing={f}", s) if x)] = {"model": T(m), **({"y": y} if y else {})}
    state(n, out)


def hexc(h): return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))
def flat(col, n=32, v=.05, grain=3.0): return np.array(col, float)[None, None] * (1 + v * (clouds(n, 4) - .5) * 2 + rng.normal(0, grain / 255, (n, n)))[..., None]


WHITE, HALL, GREY = hexc("#CFCBC0"), hexc("#645A4E"), hexc("#8E8981")
YELLOW, KERB, RED, CREAM, OCHRE = hexc("#D8B224"), hexc("#B9921F"), hexc("#A3171B"), hexc("#C9C1A4"), hexc("#BFA45A")
COL, OCT, SPOUT, SHEET = hexc("#BDBEB8"), hexc("#D2CDBE"), hexc("#9A6048"), hexc("#9A9894")


# ------------------------------------------------------------------ walls and floors, one storey to a picture
M = 256                                                                     # a picture: 4 blocks of 64, one storey high


def fbm(c=3, o=6): return sum(noise(M, min(c * 2 ** k, M)) * .5 ** k for k in range(o)) / sum(.5 ** k for k in range(o))
def base(col, broad, fine, grain): return np.array(col, float)[None, None] * (1 + broad * (fbm(2, 4) - .5) * 2 + fine * (fbm(12, 4) - .5) * 2 + rng.normal(0, grain / 255, (M, M)))[..., None]
def height(): return (M - 1 - np.arange(M))[:, None] * np.ones((1, M))        # above the floor


def line(a, pts, dark, wide=1.0, tint=None):
    """A thin soft line through these points (wrapping round), a mark on what's there."""
    big = Image.new("L", (M * 3, M * 3), 0); d = ImageDraw.Draw(big)
    d.line([((x + M) , (y + M)) for x, y in pts], fill=255, width=max(1, round(wide)))
    m = np.asarray(big, float) / 255; k = sum(m[i * M:i * M + M, j * M:j * M + M] for i in range(3) for j in range(3)).clip(0, 1)
    if wide < 1: k = k * wide
    return over(a, k * dark, tint if tint else (58, 52, 46))


def blockwork(a, show=.16, broken=.55):
    """Blocks 32 across and 16 up under many coats of paint: a joint shows as a short grey mark here and there, and hardly at all between."""
    n = fbm(10, 3); lo, hi = np.quantile(n, [broken, .97]); seen = np.clip((n - lo) / (hi - lo), 0, 1)
    yy, xx = np.mgrid[0:M, 0:M]; row = yy // 16; j = (yy % 16 == 15) | ((xx + (row % 2) * 16) % 32 == 31)
    for yb in range(0, M, 16):
        for xb in range(-16, M, 32): q = np.ix_(range(yb, yb + 16), [(xb + (yb // 16 % 2) * 16 + i) % M for i in range(32)]); a[q] *= 1 + rng.normal(0, .007)
    a = over(a, j * (.03 + show * 1.9 * seen), (92, 84, 74))
    a[np.roll(j, 1, 0) & ~j] *= 1.015
    return a


def scuffs(a, k, col=(70, 64, 58), low=150):
    for _ in range(k):
        x, y, t = rng.uniform(0, M), M - rng.uniform(4, low), rng.normal(0, .16); c = rng.normal(0, .012); p = [(x, y)]
        for _ in range(int(rng.integers(8, 70))): t += c; p.append((p[-1][0] + 2 * math.cos(t), p[-1][1] + 2 * math.sin(t)))
        a = line(a, p, rng.uniform(.12, .4), 1, col)
    return a


def specks(a, k, cols=((60, 54, 48), (120, 84, 60), (40, 36, 34)), big=2, soft=.7):
    for _ in range(k):
        y, x, h, q = int(rng.integers(0, M)), int(rng.integers(0, M)), int(rng.integers(1, big + 1)), int(rng.integers(1, big + 1)); f = rng.uniform(.2, soft); c = np.array(cols[int(rng.integers(0, len(cols)))], float)
        for i in range(h):
            for j in range(q): a[(y + i) % M, (x + j) % M] = a[(y + i) % M, (x + j) % M] * (1 - f) + c * f
    return a


def runs(a, k, col, long=(40, 180), strong=.5):
    """What's run down the wall: from a point, thinning out, with soft sides."""
    m = np.zeros((M, M))
    for _ in range(k):
        x, y, ln, wd = rng.uniform(0, M), rng.uniform(-10, M * .5), int(rng.integers(*long)), rng.uniform(1.2, 5); xs = np.arange(M)
        for q in range(ln):
            yy = int(y + q)
            if 0 <= yy < M: x += rng.normal(0, .12); d = np.abs((xs - x + M / 2) % M - M / 2); m[yy] = np.maximum(m[yy], np.clip(1.3 - d / wd, 0, 1) * (1 - q / ln) ** .7 * min(1, (q + 1) / 14) * strong)
    return over(a, m * (.75 + .5 * (fbm(24, 2) - .5)), col)


def dirt(a, col, high, much):
    h = height() + 26 * (fbm(6, 4) - .5) * 2
    return over(a, np.clip(1 - h / high, 0, 1) ** 1.5 * much, col)


def crack(a, k, stepped=True):
    """Cracks: along the joints in blockwork, else wandering."""
    for _ in range(k):
        x, y = int(rng.integers(0, 8)) * 32 + 15, int(rng.integers(0, 6)) * 16; p = [(x, y)]; d = int(rng.choice([-1, 1]))
        if stepped:
            for _ in range(int(rng.integers(4, 11))): y += 16; p.append((x + rng.normal(0, .6), y)); x += 16 * d; p.append((x, y + rng.normal(0, .6)))
        else:
            t = rng.uniform(0, 6.3)
            for _ in range(int(rng.integers(20, 80))): t += rng.normal(0, .35); x += 3 * math.cos(t); y += 3 * math.sin(t); p.append((x, y))
        a = line(a, p, .72, 1, (48, 44, 40)); a = line(a, [(q + 1, r + 1) for q, r in p], .25, 1, (235, 230, 220))
    return a


def bare(a, much, under, sharp=22):
    """Paint gone: what's under it, a shadow at the top edge of the hole and a pale lip at the bottom."""
    f = fbm(4, 6); m = f > np.quantile(f, 1 - much); u = base(under, .1, .1, 5); a = np.where(m[..., None], u, a)
    a[m & ~np.roll(m, 1, 0)] *= .62; a[m & ~np.roll(m, 1, 1)] *= .78; a[~m & np.roll(m, 1, 0)] = a[~m & np.roll(m, 1, 0)] * .6 + 235 * .4
    return a


FIRST = {}


def joined(a, key, v, sides):
    """Fades into the set's first picture at the edges, so any two can stand side by side."""
    if v == 0: FIRST[key] = a.copy(); return a
    q = np.minimum(np.arange(M), M - 1 - np.arange(M)) / 26.; q = np.minimum(q[:, None], q[None, :]) if sides == 4 else np.repeat(q[None, :], M, 0)
    q = np.clip(q + .5 * (fbm(8, 3) - .5), 0, 1); q[:, 0] = q[:, -1] = 0
    if sides == 4: q[0] = q[-1] = 0
    q = q[..., None]; return a * q + FIRST[key] * (1 - q)


def white(v):
    """After the lower corridor: thick cream-white paint, smooth, with short grey marks where a joint shows, scuffs, specks, and dust along the bottom."""
    a = blockwork(base((214, 208, 196), .035, .02, 1.6)); a = scuffs(a, 9); a = specks(a, 60)
    a = over(a, np.clip((fbm(3, 4) - .56) * 5, 0, 1) * .16, (150, 138, 120)); a = dirt(a, (104, 92, 76), 34, .55)
    if v == 0: a = crack(a, 1)
    if v == 1: a = crack(a, 2); a = bare(a, .055, (128, 122, 112)); a = scuffs(a, 14)
    if v == 2: a = runs(a, 9, (136, 82, 44), strong=.5); a = runs(a, 7, (96, 82, 64), strong=.35)
    if v == 3: a = bare(a, .16, (138, 131, 120)); a = crack(a, 1); a = runs(a, 4, (104, 92, 74), strong=.35)
    return joined(a, "w", v, 2)


def damp(v):
    """The same wall, down in the basement: a tide mark, paint blown off below it, black mould at the foot, and water running down."""
    a = blockwork(base((168, 163, 150), .08, .035, 2.2), .24, .4); a = scuffs(a, 5); a = specks(a, 90)
    h = height() + 44 * (fbm(5, 4) - .5) * 2; tide = (118, 150, 92, 176)[v]
    a = over(a, np.clip((tide - h) / 12, 0, 1) * .5, (112, 104, 86)); a = over(a, np.exp(-((h - tide) / 3.2) ** 2) * .5, (94, 74, 50))
    f = fbm(5, 6) + np.clip((tide - h) / 260, -.3, .3); m = f > np.quantile(f, (.80, .70, .86, .55)[v]); u = base((112, 107, 98), .12, .1, 5); a = np.where(m[..., None], u, a)
    a[m & ~np.roll(m, 1, 0)] *= .55; a[m & ~np.roll(m, 1, 1)] *= .75; e = ~m & np.roll(m, 1, 0); a[e] = a[e] * .6 + 205 * .4
    g = fbm(9, 5); a = over(a, np.clip((g - np.quantile(g, .62)) * 9, 0, 1) * np.clip(1.15 - h / 105, 0, 1) * .85, (34, 36, 30))
    a = runs(a, (6, 5, 12, 8)[v], (62, 54, 42), strong=.5)
    if v == 2: a = runs(a, 9, (116, 72, 42), long=(80, 240), strong=.55)
    if v == 3: a = crack(a, 2); a = over(a, np.clip((fbm(3, 5) - .55) * 7, 0, 1) * .4, (66, 78, 54))
    return joined(dirt(a, (54, 46, 36), 40, .8), "d", v, 2)


def old(v):
    """The tower below floor 5: brown-black, coming away in sheets."""
    a = blockwork(base((70, 58, 47), .16, .08, 3), .3, .3); a = bare(a, .34, (112, 101, 84)); a = bare(a, .13, (158, 149, 130)); a = specks(a, 90, soft=.8); a = dirt(a, (26, 22, 18), 80, .85)
    if v == 1: g = fbm(7, 5); a = over(a, np.clip((g - np.quantile(g, .5)) * 8, 0, 1) * .8, (28, 32, 25)); g = fbm(14, 4); a = over(a, np.clip((g - np.quantile(g, .85)) * 8, 0, 1) * .4, (94, 106, 84))
    if v == 2: a = runs(a, 16, (104, 62, 36), long=(60, 230), strong=.6)
    if v == 3: a = crack(a, 3); a = bare(a, .07, (112, 82, 68))
    return joined(a, "o", v, 2)


def grey(v):
    """Bare concrete, poured against boards: Stair C and the landings."""
    a = base((150, 146, 138), .09, .035, 2.6)
    for y in range(31, M, 32): a[y] *= .90; a[(y + 1) % M] *= 1.04; a[y - 31:y + 1] *= 1 + rng.normal(0, .018)
    a = specks(a, 170, ((84, 80, 74), (110, 104, 96)), 3, .8); a = scuffs(a, 6); a = runs(a, 6, (96, 90, 80), strong=.35); a = dirt(a, (86, 78, 66), 40, .5)
    if v == 1: a = crack(a, 3, False)
    if v == 2: a = runs(a, 8, (132, 80, 44), strong=.55)
    if v == 3: a = bare(a, .06, (118, 108, 96)); a = crack(a, 1, False)
    return joined(a, "g", v, 2)


def smudged(a, dark, pale):
    """Trodden and brushed: long soft smears one way, dark and pale."""
    n = noise(M, 6, 26) * .6 + noise(M, 14, 60) * .4; a = over(a, np.clip((n - .55) * 4, 0, 1) * .3, dark); a = over(a, np.clip((.42 - n) * 4, 0, 1) * .22, pale)
    return a


def grit(a, k, light=.12):
    """Crumbs of rubble and flaked paint, each with its shadow."""
    m = fbm(3, 4); m = np.clip((m - np.quantile(m, .3)) * 6, 0, 1)
    for _ in range(k):
        y, x = int(rng.integers(0, M)), int(rng.integers(0, M))
        if rng.random() > m[y, x]: continue
        h, q = int(rng.integers(1, 4)), int(rng.integers(1, 5)); c = np.array((196, 190, 178) if rng.random() < light else (98, 90, 80) if rng.random() < .5 else (46, 42, 38), float) * rng.uniform(.8, 1.15)
        for i in range(h):
            for j in range(q): a[(y + i) % M, (x + j) % M] = c * (1.1 - .14 * i)
        for j in range(q): a[(y + h) % M, (x + j + 1) % M] *= .55
    return a


def floor(v, col, key):
    """After the same corridor: smooth concrete under years of brown dust, smeared about, with crumbs of paint."""
    c = np.array(col, float); a = base(col, .10, .05, 2.4); a = smudged(a, tuple(c * .68), tuple(c * 1.32)); a = specks(a, 90, (tuple(c * .5), tuple(c * 1.5), (170, 164, 152)), 2, .7); a = scuffs(a, 5, tuple(c * .5), M)
    if v == 0: a = crack(a, 1, False)
    if v == 1: a = grit(a, 420, .75)
    if v == 2: g = fbm(3, 5); m = np.clip((g - np.quantile(g, .55)) * 14, 0, 1); a = over(a, m * .5, tuple(c * .42)); a = over(a, np.exp(-((g - np.quantile(g, .55)) * 60) ** 2) * .22, tuple(c * 1.4))
    if v == 3: a = grit(a, 2600, .06); a = crack(a, 2, False)
    return joined(a, key, v, 4)


def mud(v):
    """Wet earth: trodden into ridges, shining where it's wettest, stones and bits of root in it."""
    f = fbm(6, 6); g = (np.roll(f, 1, 0) - np.roll(f, -1, 0)) + .7 * (np.roll(f, 1, 1) - np.roll(f, -1, 1)); a = np.array((72, 56, 41), float)[None, None] * (1 + .5 * (f - .5) + 7 * g + rng.normal(0, 3 / 255, (M, M)))[..., None]
    lowest = f < np.quantile(f, (.1, .16, .3, .05)[v]); a[lowest] = a[lowest] * .3 + np.array((40, 36, 32)) * .7; a = over(a, (f < np.quantile(f, .04)) * .5, (92, 92, 88))
    a = grit(a, (240, 500, 160, 900)[v], .02)
    return joined(a, "m", v, 4)


def ceiling():
    """The slab over your head: painted once, and thin pale lines where the boards it was cast on met."""
    a = base((160, 151, 138), .07, .02, 1.6)
    for x in range(0, M, 32): a[:, x:x + 32] *= 1 + rng.normal(0, .02); a = over(a, (np.arange(M) == x)[None, :] * (.22 + .35 * noise(M, 5)), (206, 198, 184)); a[:, (x + 1) % M] *= .93
    a = over(a, np.clip((fbm(3, 5) - .56) * 6, 0, 1) * .3, (116, 98, 78)); a = scuffs(a, 5, (104, 94, 82), M)
    return specks(a, 60)


def murals():
    for v in range(4):
        save(f"white_{v}", white(v)); save(f"old_{v}", old(v)); save(f"grey_{v}", grey(v)); save(f"floor_{v}", floor(v, (108, 98, 87), "f")); save(f"old_floor_{v}", floor(v, (78, 68, 58), "of"))
        save(f"damp_{v}", damp(v)); save(f"damp_floor_{v}", floor(v, (74, 69, 60), "df")); save(f"trodden_mud_{v}", mud(v))
    save("ceiling", ceiling()); save("old_ceiling", ceiling() * np.array((.52, .47, .41)))
    for m in ("white", "old", "grey", "floor", "old_floor", "damp", "damp_floor", "trodden_mud"):
        st = {}; fl = "floor" in m or m == "trodden_mud"
        for v in range(4):
            for a in range(4):
                for b in range(4):
                    u, y = a * 4, 12 - b * 4; q, r = [u, y, u + 4, y + 4], [u + 4, y, u, y + 4]
                    f = {"south": q, "north": r, "west": q, "east": r, "up": [u, b * 4, u + 4, b * 4 + 4], "down": [u, b * 4 + 4, u + 4, b * 4]}
                    tex = {"t": T(f"{m}_{v}"), "particle": T(f"{m}_{v}")}
                    if fl: tex["c"] = T("old_ceiling" if m != "floor" else "ceiling"); tex["s"] = T("grey_0")
                    k = f"{m}_{v}_{a}{b}"
                    w(R + f"models/block/mill/{k}.json", {"parent": "minecraft:block/block", "textures": tex, "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {
                        n: {"uv": z, "texture": "#t" if not fl or n == "up" else "#c" if n == "down" else "#s", "cullface": n} for n, z in f.items()}}]})
                    st[f"a={a},b={b},v={v}"] = {"model": T(k)}
        state(m, st); item(m, f"{m}_0_00")


# ------------------------------------------------------------------ metal and wood: dusty grey, dull red and black, with the rust at the edges and the runs, as in the stills
def metal(col, n=64, worn=.35, dust=.22, edges=True, broad=.08):
    """Painted steel nobody has touched for years: paint lifted off in flakes with the older, paler coat round every bare place, rust in the bare steel and running down from it,
    scratches, grime low down and a pale film of flour."""
    global M; keep = M; M = n
    a = base(col, broad * 1.5, .07, 2.8); e = np.minimum.reduce([np.arange(n)[:, None] * np.ones((1, n)), np.arange(n)[::-1][:, None] * np.ones((1, n)), np.arange(n)[None] * np.ones((n, 1)), np.arange(n)[::-1][None] * np.ones((n, 1))]) / n
    f = fbm(5, 5); f = (f - f.min()) / (f.max() - f.min()); lift = f + (np.clip(.09 - e, 0, 1) * 4.5 if edges else 0) + (noise(n, n // 3) - .5) * .12; k = 1.0 - worn * .75
    coat = np.clip((lift - k + .055) * 26, 0, 1); chip = np.clip((lift - k) * 30, 0, 1); a = a * (1 - .10 * np.clip((lift - k + .16) * 9, 0, 1))[..., None]
    run = chip.copy()                                                          # rust runs down from the bare places, in threads
    thread = np.clip(np.repeat(noise(n, n // 2)[:1], n, 0) * 2.2 - .9, 0, 1)
    for q in range(1, n // 3): run = np.maximum(run, np.roll(chip, q, 0) * (1 - q / (n / 3)) * thread)
    a = over(a, run * .55, (104, 66, 42)); pale = np.array(col, float) * .45 + np.array((176, 172, 158)) * .55; a = over(a, coat * .75, tuple(pale)); a = over(a, chip * .94, (58, 45, 38))
    a = over(a, chip * np.clip(noise(n, n // 3) * 2 - .8, 0, 1) * .8, (122, 72, 42)); a = over(a, chip * (noise(n, n // 2) > .74) * .5, (150, 98, 58))
    for _ in range(max(2, n // 14)):                                           # scratches down to the primer
        x, y, t, L = rng.random() * n, rng.random() * n, rng.normal(0, .5) + (rng.random() < .3) * 1.5, rng.uniform(.08, .3) * n; u = np.arange(0, L, .7); xs, ys = ((x + u * np.cos(t)) % n).astype(int), ((y + u * np.sin(t)) % n).astype(int); a[ys, xs] = a[ys, xs] * .45 + pale * .55
    h = np.arange(n)[:, None] / n * np.ones((1, n)); a = over(a, np.clip(fbm(4, 4) * 1.4 - .75 + h * .55, 0, 1) * .42, (58, 50, 42))
    a = over(a, np.clip(fbm(3, 5) * 1.5 - .4 - h * .25, 0, 1) * dust, (170, 163, 150)); a = specks(a, n // 5, soft=.45); M = keep
    return a


def boards(col, n=64, rows=4, seam=.35, grey=.35):
    """Old boards, going grey: long grain, a dark gap and two nail heads to each."""
    a = np.zeros((n, n, 3)); h = n // rows
    for k in range(rows):
        g = np.repeat(noise(n, n // 2)[:, :1], n, 1)[:h] * .5 + noise(n, 8)[:h] * .2 + np.repeat(noise(n, n)[:, :1], n, 1)[:h] * .3
        a[k * h:(k + 1) * h] = np.array(col, float) * rng.uniform(.86, 1.1) * (.74 + .52 * g)[..., None]; a[(k + 1) * h - 1] *= seam; a[k * h] *= .8
        for x in (3, n - 5): a[k * h + h // 2:k * h + h // 2 + 2, x:x + 2] = (52, 44, 38)
    return over(a, np.clip(clouds(n, 4) * 1.4 - .4, 0, 1) * grey, (132, 126, 116))


def sheeting(v, n=128):
    """Corrugated sheet, four pictures of it."""
    a = flat(SHEET, n, .07, 2.5) * .92; a *= (1 + .15 * np.sin(np.arange(n) * math.tau / 8))[None, :, None]
    global M; keep = M; M = n; a = runs(a, 5 + v, (104, 74, 54), (30, 100), .4); a = runs(a, 4, (70, 66, 60), (30, 110), .35)
    h = np.arange(n)[:, None] * np.ones((1, n)); a = over(a, np.clip((h - n + 14 + 16 * fbm(6, 4)) / 16, 0, 1) * .35, (92, 66, 48)); a = over(a, np.clip(fbm(3, 5) * 1.6 - .5, 0, 1) * .25, (160, 154, 142)); M = keep
    for x in range(4, n, 32): a[3:5, x:x + 2] = (58, 50, 44)
    return a


def props():
    """The older props, drawn again (tools/make_fisher_mill.py has their first versions: run this after it)."""
    def old_one(name, a): Image.fromarray(np.asarray(a, float).clip(0, 255).astype("uint8")).save(R + f"textures/block/{name}.png", optimize=True)
    for n, c, wear, dust in (("rust_iron", (78, 68, 61), .5, .2), ("tank", (120, 60, 50), .3, .2), ("motor", (84, 90, 94), .28, .26), ("panel", (118, 120, 115), .22, .2), ("wheel", (48, 46, 44), .3, .2), ("steel", (128, 129, 126), .2, .2),
                             ("cabinet", (92, 98, 84), .26, .24), ("drum", (62, 78, 92), .36, .24), ("green", (66, 88, 72), .28, .2), ("yellow", (188, 156, 52), .3, .16), ("fork", (178, 124, 46), .36, .18)):
        old_one("fisher_mill_" + n, metal(c, 64, wear, dust))
    old_one("rusted_pipe", metal((104, 66, 52), 64, .42, .24, False)); d = metal((166, 168, 164), 64, .14, .2, False); d[::16] *= .72; d[1::16] *= 1.06; old_one("fisher_mill_duct", d)
    old_one("fisher_mill_wood", boards((104, 82, 62), 64, 4)); c = boards((124, 100, 74), 64, 4, .3, .3)
    for s in (slice(0, 6), slice(58, 64)): f = boards((114, 92, 68), 64, 1, .5, .3); c[:, s] = f.transpose(1, 0, 2)[:, s]
    c[:, 6] *= .5; c[:, 57] *= .5; c[:2] *= .7; c[-2:] *= .6; old_one("fisher_mill_crate", c)
    k = np.zeros((64, 64, 4)); q = clouds(64, 4)                              # grit and chips, thick in the middle and none at the edges
    for _ in range(260):
        x, y = rng.normal(32, 12, 2)
        if not (1 < x < 61 and 1 < y < 61): continue
        z = 1 + int(rng.random() < .35) + int(rng.random() < .1); t = np.array([(118, 112, 104), (86, 80, 73), (142, 136, 126), (96, 72, 58)][rng.integers(0, 4)]) * rng.uniform(.75, 1.05); k[int(y):int(y) + z, int(x):int(x) + z] = (*t, 255)
    old_one("fisher_mill_debris", k)


# ------------------------------------------------------------------ plain pictures
def swatches():
    def rusty(col, much, n=64): return metal(col, n, much, .16, False)
    save("yellow", rusty(YELLOW, .42)); save("kerb", rusty(KERB, .45)); save("steel", rusty((92, 90, 86), .45)); save("teal", rusty(hexc("#2F7F86"), .3)); save("green", rusty(hexc("#2E7A55"), .3))
    save("cream_pipe", rusty((206, 198, 172), .35)); save("black_pipe", rusty((38, 37, 36), .3)); save("duct", rusty((198, 196, 188), .3)); save("spout", rusty(SPOUT, .25)); save("band", rusty((214, 208, 194), .3))
    save("red", rusty(RED, .25)); save("brown_tread", metal((92, 80, 68), 64, .45, .18, False))
    global M; keep = M; M = 64
    a = specks(scuffs(base((204, 204, 197), .04, .02, 1.6), 1), 9); a[:, :3] *= .88; a[:, -3:] *= .88; save("column", a)
    save("octagon", specks(base((214, 209, 195), .05, .02, 1.6), 8)); save("tread", over(specks(smudged(base((132, 125, 114), .08, .04, 2.4), (92, 84, 74), (164, 158, 147)), 26), (np.arange(64)[:, None] > 57) * np.ones((64, 64)) * .35, (72, 66, 58)))
    save("floor_slab", specks(smudged(base((150, 144, 134), .07, .03, 2.2), (112, 104, 94), (176, 170, 160)), 30)); M = keep
    b = flat(COL, 64, .06); h = (63 - np.arange(64))[:, None] / 2 * np.ones((64, 64)); save("column_foot", over(b, np.clip(1 - (h + 9 * clouds(64, 5)) / 20, 0, 1) * .6, (96, 86, 74)))
    b = flat(OCT, 64, .06); m = (clouds(64, 5) + (12 - h) * .02) > .74; b = over(b, m * 1., (120, 114, 104)); save("octagon_foot", over(b, np.clip(1 - (h + 9 * clouds(64, 5)) / 20, 0, 1) * .55, (96, 86, 74)))
    # risers: two to a block, 8 pixels each
    def riser(col, chip, n=64):
        a = flat(col, n, .07) * (.86 + .14 * np.minimum(1, np.minimum(np.arange(n) % 32, 31 - np.arange(n) % 32) / 5))[:, None, None]; yy, xx = np.mgrid[0:n, 0:n]; mid = 1 - np.abs(xx - n / 2) / (n / 2)
        return over(over(a, np.clip(clouds(n, 4) * 1.5 - .5, 0, 1) * .35, (120, 108, 92)), ((clouds(n, 6) + .35 * mid) > chip) * 1., (112, 108, 100))
    save("riser_white", riser((196, 198, 194), .82)); save("riser_cream", riser(CREAM, .86)); save("riser_ochre", riser(OCHRE, .9))
    for side in (0, 1):
        a = riser((196, 198, 194), .84); s = slice(40, 64) if side else slice(0, 24); a[:, s] = over(flat(RED, 64, .12), np.clip(clouds(64, 5) * 1.6 - .6, 0, 1) * .4, (92, 60, 52))[:, s]
        for _ in range(60): y, x = rng.integers(0, 64, 2); a[y, x] = (112, 108, 100)
        save(f"riser_red_{side}", a)
    t = boards((112, 84, 62), 64, 4, .25, .3)                                 # timber slats of a bin
    save("timber", t)
    v = boards((88, 62, 44), 64, 4, .4, .25).transpose(1, 0, 2); save("vat", v)
    for k in range(4): save("sheet" + (f"_{k}" if k else ""), sheeting(k))
    s = metal((190, 188, 181), 64, .16, .2, False); s[::8] *= .55; s[1::8] *= .8; s[2::8] *= 1.05; save("slats", s)
    r = metal(hexc("#8E6446"), 64, .25, .2, False); r *= (.72 + .36 * (np.arange(64) % 8 < 4))[:, None, None]; save("ribs", r)
    m = np.zeros((32, 32, 4)); yy, xx = np.mgrid[0:32, 0:32]; line = ((xx + yy * 2) % 16 < 2) | ((xx - yy * 2) % 16 < 2); m[line] = (104, 96, 86, 255); m[:2] = m[-2:] = (92, 84, 74, 255); save("mesh", m)


# ------------------------------------------------------------------ windows
def windows():
    n = 128
    for v in range(4):
        a = np.zeros((n, n, 4)); yy, xx = np.mgrid[0:n, 0:n]
        bar = (xx % 64 < 4) | (xx % 64 > 59) | (yy % 64 < 4) | (yy % 64 > 59)
        for j in range(2):
            for i in range(2):
                y, x = j * 64, i * 64; pane = np.zeros((n, n), bool); pane[y + 4:y + 60, x + 4:x + 60] = True
                dirt = clouds(n, 6); gone = np.zeros((n, n), bool)
                if v > 0 and rng.random() < (0, .35, .6, .85)[v]:
                    # long straight shards left standing in the frame, points inwards, and one side knocked out to the putty
                    im = Image.new("1", (n, n)); pts = []; t = rng.random() * 6; end = t + math.tau; bare_at = rng.random() * math.tau; tip = False
                    while t < end:
                        edge = 30 / max(abs(math.cos(t)), abs(math.sin(t))); near = abs((t - bare_at + math.pi) % math.tau - math.pi) < .9
                        q = edge * (1.05 if near or not tip else rng.uniform(.3, .75)) * (1 if near or tip else rng.uniform(.82, 1.02)); pts.append((x + 32 + q * math.cos(t), y + 32 + q * math.sin(t))); tip = not tip; t += rng.uniform(.18, .55)
                    ImageDraw.Draw(im).polygon(pts, fill=1); gone = np.asarray(im) & pane
                glass = pane & ~gone; rim = glass & (np.roll(gone, 1, 0) | np.roll(gone, 1, 1))
                a[glass] = np.dstack([92 + 60 * dirt, 97 + 56 * dirt, 93 + 46 * dirt, 130 + 95 * dirt])[glass]; a[rim] = (158, 168, 166, 235)
        f = metal((74, 70, 64), n, .3, .25, False); a[bar, :3] = f[bar]; a[bar, 3] = 255
        save(f"window_{v}", a)
        model(f"window_{v}", [{"from": [0, 0, 1.4], "to": [16, 16, 1.4], "faces": {q: {"uv": [0, 0, 16, 16] if q == "north" else [16, 0, 0, 16], "texture": f"#window_{v}"} for q in ("north", "south")}}] +
              [box([0, 0, .6], [16, .6, 2.2], "steel"), box([7.7, 0, .8], [8.3, 16, 2], "steel"), box([0, 7.7, .8], [16, 8.3, 2], "steel")])
    turned("window", {f"v={v}": f"window_{v}" for v in range(4)}); item("window", "window_1")
    # what's beyond: a town at night, a long way off and out of focus, 4 blocks wide and high
    y = np.linspace(0, 1, N)[:, None]; a = np.dstack([np.repeat(16 + 34 * y ** 2, N, 1), np.repeat(20 + 36 * y ** 2, N, 1), np.repeat(32 + 34 * y ** 1.6, N, 1)])
    yy, xx = np.mgrid[0:N, 0:N]
    for _ in range(34):
        cx, cy, r = rng.integers(0, N), rng.normal(N * .78, 9), rng.uniform(1.2, 3.4); c = [(255, 176, 84), (255, 206, 140), (180, 200, 230)][rng.integers(0, 3)]
        d = np.hypot((xx - cx + N / 2) % N - N / 2, yy - cy); a = over(a, np.clip(1.2 - d / r, 0, 1) * rng.uniform(.25, .7), c)
    save("glow", a)
    st = {}
    for q in range(4):
        for b in range(4):
            u, z = q * 4, 12 - b * 4
            w(R + f"models/block/mill/glow_{q}{b}.json", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": {"t": T("glow"), "particle": T("glow")},
              "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "shade_direction_override": "up", "faces": {n: {"uv": [u, z, u + 4, z + 4], "texture": "#t", "cullface": n} for n in ("north", "south", "east", "west", "up", "down")}}]})
            st[f"a={q},b={b}"] = {"model": T(f"glow_{q}{b}")}
    state("glow", st); item("glow", "glow_00")


# ------------------------------------------------------------------ stairs (drawn climbing north)
def stairs():
    def solid(name, riser, tread, side="tread"):
        half = lambda a, b, front: {"from": a, "to": b, "faces": {"north": {"uv": [0, 0, 16, 16], "texture": "#side"}, "south": {"uv": [0, 0, 16, 16 if front == 2 else 8 * front], "texture": "#riser"},
                "east": {"uv": [0, 0, 16, 8], "texture": "#side"}, "west": {"uv": [0, 0, 16, 8], "texture": "#side"}, "up": {"uv": [0, 0, 16, 8], "texture": "#tread"}, "down": {"uv": [0, 0, 16, 16], "texture": "#side"}}}
        lo, hi = half([0, 0, 0], [16, 8, 16], 1), half([0, 8, 0], [16, 16, 8], 1)
        lo["faces"]["south"]["uv"] = hi["faces"]["south"]["uv"] = [0, 0, 16, 16]
        lo["faces"]["up"]["uv"] = [0, 0, 16, 16]
        w(R + f"models/block/mill/{name}.json", {"parent": "minecraft:block/block", "textures": {"riser": T(riser), "tread": T(tread), "side": T(side), "particle": T(tread)}, "elements": [lo, hi]})
    solid("stairs_red_0", "riser_red_0", "tread"); solid("stairs_red_1", "riser_red_1", "tread"); solid("stairs_cream", "riser_cream", "tread"); solid("stairs_ochre", "riser_ochre", "brown_tread", "brown_tread")
    solid("stairs_bare", "floor_slab", "floor_slab", "floor_slab")
    model("stairs_steel", [box([0, 6.6, 7.4], [16, 8, 16], "brown_tread"), box([0, 14.6, -.6], [16, 16, 8], "brown_tread")])
    Y = {"north": 0, "east": 90, "south": 180, "west": 270}
    for n, m in (("bare_stairs", "stairs_bare"), ("cream_stairs", "stairs_cream"), ("ochre_stairs", "stairs_ochre"), ("steel_stairs", "stairs_steel")):
        state(n, {f"facing={f},half={h},shape={s}": {"model": T(m), **({"y": y} if y else {})} for f, y in Y.items() for h in ("bottom", "top") for s in ("straight", "inner_left", "inner_right", "outer_left", "outer_right")}); item(n, m)
    state("painted_stairs", {f"facing={f},half={h},right={r},shape={s}": {"model": T(f"stairs_red_{int(r == 'true')}"), **({"y": y} if y else {})} for f, y in Y.items() for h in ("bottom", "top") for r in ("true", "false")
                             for s in ("straight", "inner_left", "inner_right", "outer_left", "outer_right")}); item("painted_stairs", "stairs_red_1")


# ------------------------------------------------------------------ columns
def columns():
    def eight(r, y0, y1, t):
        """An eight-sided column: four slabs through the middle, two of them turned."""
        h = r * math.tan(math.pi / 8); out = []
        for turn in (0, 45):
            for a, b, f in (([8 - r, y0, 8 - h], [8 + r, y1, 8 + h], ("east", "west")), ([8 - h, y0, 8 - r], [8 + h, y1, 8 + r], ("north", "south"))):
                e = {"from": a, "to": b, "faces": {k: {"uv": [4, 16 - min(16, y1), 12, 16 - max(0, y0)], "texture": "#" + t} for k in f}}
                if turn: e["rotation"] = {"origin": [8, 8, 8], "axis": "y", "angle": 45}
                out.append(e)
        return out
    square = lambda r, y0, y1, t: [box([8 - r, y0, 8 - r + 1.4], [8 + r, y1, 8 + r - 1.4], t, ("up", "down")), box([8 - r + 1.4, y0, 8 - r], [8 + r - 1.4, y1, 8 + r], t, ("up", "down"))]
    flare = lambda f, t, r: sum((f(r + g, y, y + 2.2, t) for g, y in ((0, 0), (0, 2), (.0, 4), (.8, 6), (2, 8), (3.6, 10))), [])
    for n, f, r, t in (("column", square, 7, "column"), ("octagon_column", eight, 7.6, "octagon"), ("round_column", None, 7, "octagon")):
        if n == "round_column": f = lambda r, y0, y1, t: tube("y", 8, 8, r, t, y0, y1, 16)
        model(n + "_0", f(r, 0, 16, t + "_foot")); model(n + "_1", f(r, 0, 16, t))
        cap = [box([-5, 12, -5], [21, 16, 21], t)]
        model(n + "_2", flare(f, t, r) + cap)
        state(n, {f"part={p}": {"model": T(f"{n}_{p}")} for p in range(3)}); item(n, n + "_1")


# ------------------------------------------------------------------ rails, ladders, trims, pipes
def rails():
    kerb = [box([0, 2, 11], [16, 8, 13], "kerb"), box([2, 0, 11.6], [4, 7, 16], "kerb"), box([12, 0, 11.6], [14, 7, 16], "kerb")]
    model("kerb_0", kerb); model("kerb_1", [box([0, 9, 6], [16, 14, 7], "yellow"), box([0, 13, 4], [16, 14, 9], "yellow"), box([0, 9, 4], [16, 10, 9], "yellow")])
    turned("kerb_rail", {"high=false": "kerb_0", "high=true": "kerb_1"}); item("kerb_rail", "kerb_0")
    rung = [box([2, 0, 13], [3.2, 16, 14.2], "yellow"), box([12.8, 0, 13], [14, 16, 14.2], "yellow")] + [box([3, y, 13.2], [13, y + .9, 14], "yellow") for y in (1.5, 5.5, 9.5, 13.5)]
    hoop = [box([.4, 7, 0], [1, 8.4, 14], "yellow"), box([15, 7, 0], [15.6, 8.4, 14], "yellow"), box([.4, 7, -.6], [15.6, 8.4, 0], "yellow")] + [box([x, 0, z], [x + .6, 16, z + .6], "yellow") for x, z in ((.4, 4), (15, 4), (4, -.6), (11.4, -.6))]
    model("ladder_0", rung); model("ladder_1", rung + hoop); turned("ladder", {"caged=false": "ladder_0", "caged=true": "ladder_1"}); item("ladder", "ladder_0")
    model("trim_a", [box([0, 0, 6], [2, 16, 10], "yellow")]); model("trim_b", [box([14, 0, 6], [16, 16, 10], "yellow")]); model("trim_top", [box([0, 14, 6], [16, 16, 10], "yellow")])
    st = json.loads(open(R + "blockstates/fisher_mill_door_trim.json").read().replace("fisher_mill_door_trim_post_", "mill/trim_").replace("fisher_mill_door_trim_top", "mill/trim_top")); state("yellow_trim", st); item("yellow_trim", "trim_top")
    for n, t, r in (("teal_pipe", "teal", 1.8), ("green_pipe", "green", 1.4), ("cream_pipe", "cream_pipe", 2.2), ("black_pipe", "black_pipe", 1.5), ("ribbed_tube", "ribs", 3.6), ("white_duct", "duct", 5)):
        for ax in "xyz": model(f"{n}_{ax}", tube(ax, 8, 8, r, t, cap=True) + (tube(ax, 8, 8, r + .5, t, 7, 9) if r > 2 else []))
        state(n, {f"axis={ax}": {"model": T(f"{n}_{ax}")} for ax in "xyz"}); item(n, n + "_y")
    def slope(name, t, r, band):
        """A pipe down through the block at 45 degrees: high at the back (south), low in front."""
        L = 11.4; e = tube("z", 8, 8, r, t, 8 - L, 8 + L, 8)
        if band: e += tube("z", 8, 8, r + .35, "band", 3, 5.2, 8) + tube("z", 8, 8, r + .35, "band", 11, 13.2, 8)
        keep = []
        for q in e:                                                            # only what's square to the slope can be turned with it: a square pipe, then
            if "rotation" in q: continue
            q = dict(q); q["rotation"] = {"origin": [8, 8, 8], "axis": "x", "angle": -45}; keep.append(q)
        k = r * .82
        keep = [dict(box([8 - r, 8 - k * .55, 8 - L], [8 + r, 8 + k * .55, 8 + L], t), rotation={"origin": [8, 8, 8], "axis": "x", "angle": -45}), dict(box([8 - r * .55, 8 - r, 8 - L], [8 + r * .55, 8 + r, 8 + L], t), rotation={"origin": [8, 8, 8], "axis": "x", "angle": -45}),
                dict(box([8 - r * .8, 8 - r * .8, 8 - L], [8 + r * .8, 8 + r * .8, 8 + L], t), rotation={"origin": [8, 8, 8], "axis": "x", "angle": -45})]
        if band: keep += [dict(box([8 - r - .3, 8 - r - .3, a], [8 + r + .3, 8 + r + .3, a + 1.4], "band"), rotation={"origin": [8, 8, 8], "axis": "x", "angle": -45}) for a in (2, 12)]
        model(name, keep); turned(name, {"": name}); item(name, name)
    slope("spout", "spout", 2.6, True); slope("cream_spout", "cream_pipe", 2.4, False); slope("sloping_duct", "duct", 5.4, False)
    model("mesh", [{"from": [0, 0, 8], "to": [16, 16, 8], "faces": {f: {"uv": [0, 0, 16, 16], "texture": "#mesh"} for f in ("north", "south")}}, box([0, 0, 7.4], [.8, 16, 8.6], "steel"), box([15.2, 0, 7.4], [16, 16, 8.6], "steel")]); turned("mesh", {"": "mesh"}); item("mesh", "mesh")
    for n in ("sheet_1", "sheet_2", "sheet_3"): w(R + f"models/block/mill/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": T(n)}})
    for n in ("timber", "vat", "sheet"): w(R + f"models/block/mill/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": T(n)}}); state(n, {"": [{"model": T("sheet" + k)} for k in ("", "_1", "_2", "_3")] if n == "sheet" else {"model": T(n)}}); item(n, n)
    # a roller shutter: a whole row of slats, the torn bottom edge of one that's half up, and the drum it rolls on
    sl = lambda y0, y1, dx=0, x0=0, x1=16: box([x0, y0, 7 + dx], [x1, y1, 8 + dx], "slats")
    model("shutter_0", [sl(0, 16)]); model("shutter_1", [sl(9, 16), sl(4, 9, .5, 0, 11), dict(box([1, -1, 7.6], [8, 5, 8.4], "slats"), rotation={"origin": [8, 4, 8], "axis": "x", "angle": 22.5}), dict(box([11, 3, 7.2], [16, 10, 8], "slats"), rotation={"origin": [14, 9, 8], "axis": "z", "angle": 22.5})])
    model("shutter_2", tube("x", 8, 8, 6, "slats", 0, 16, 16) + [sl(0, 8)]); turned("shutter", {f"part={k}": f"shutter_{k}" for k in range(3)}); item("shutter", "shutter_0")


# ------------------------------------------------------------------ signs
SIGNS = [str(k) for k in range(1, 16)] + ["drive", "closed", "permit", "hopper", "exit", "exit_arrow", "dust", "disc", "fire_box", "ribbon", "caution_strip", "stop_belt", "plate", "name_0", "name_1", "name_2", "name_3", "no_flame"]


def words(d, lines, x0, y0, x1, y1, col, big=40):
    size = big
    while size > 5:
        f = ImageFont.truetype(BOLD, size); hs = [d.textbbox((0, 0), t, font=f) for t in lines]
        if max(b[2] - b[0] for b in hs) <= x1 - x0 - 1 and len(lines) * size * 1.12 <= y1 - y0: break
        size -= 1
    y = y0 + (y1 - y0 - len(lines) * size * 1.12) / 2
    for t, b in zip(lines, hs): d.text((x0 + (x1 - x0 - (b[2] - b[0])) / 2 - b[0], y), t, font=f, fill=col); y += size * 1.12


def signs():
    n = 64
    for i, k in enumerate(SIGNS):
        n = 128 if k == "plate" else 64
        im = Image.new("RGBA", (n, n), (0, 0, 0, 0)); d = ImageDraw.Draw(im); wear = .7
        if k == "1": d.ellipse([8, 8, 55, 55], fill=(24, 24, 24, 255)); words(d, ["1"], 12, 10, 52, 50, (226, 224, 216, 255), 42)
        elif k == "7": d.rectangle([10, 10, 53, 53], fill=(222, 218, 206, 255), outline=(60, 58, 54, 255), width=2); words(d, ["7"], 12, 10, 52, 52, (28, 28, 28, 255), 42)
        elif k.isdigit(): words(d, [k], 4, 4, 60, 58, (34, 33, 32, 255) if int(k) % 2 else (154, 30, 28, 255), 46)
        elif k == "drive": d.rectangle([1, 14, 62, 50], fill=(26, 25, 24, 255)); d.rectangle([4, 17, 59, 27], fill=(214, 178, 40, 255)); words(d, ["CAUTION"], 6, 16, 58, 28, (20, 20, 20, 255), 10); words(d, ["DRIVE SLOW", "SOUND HORN"], 4, 28, 60, 49, (226, 222, 208, 255), 10)
        elif k == "closed": d.rectangle([4, 14, 59, 50], fill=(224, 220, 206, 255), outline=(150, 40, 34, 255), width=1); words(d, ["KEEP THIS", "DOOR", "CLOSED"], 7, 15, 57, 49, (150, 34, 30, 255), 11)
        elif k == "permit": d.rectangle([2, 6, 61, 58], fill=(222, 216, 196, 255)); d.rectangle([2, 6, 61, 18], fill=(214, 178, 40, 255)); words(d, ["CAUTION"], 4, 6, 60, 18, (20, 20, 20, 255), 11); words(d, ["CONFINED SPACE", "DO NOT ENTER", "WITHOUT PERMIT"], 5, 20, 59, 56, (30, 28, 26, 255), 12)
        elif k == "hopper": d.rectangle([4, 16, 59, 48], fill=(222, 218, 206, 255)); words(d, ["HOPPER", "KEEP LID", "CLOSED"], 6, 17, 58, 47, (32, 30, 28, 255), 11)
        elif k == "exit": d.rectangle([10, 22, 53, 42], fill=(222, 218, 206, 255)); words(d, ["EXIT"], 12, 22, 52, 42, (164, 24, 26, 255), 17)
        elif k == "exit_arrow": words(d, ["EXIT", "ONLY"], 4, 4, 60, 38, (164, 24, 26, 255), 18); d.polygon([(6, 50), (20, 40), (20, 46), (58, 46), (58, 54), (20, 54), (20, 60)], fill=(164, 24, 26, 255))
        elif k == "dust": d.rectangle([2, 8, 61, 56], fill=(206, 172, 44, 255), outline=(24, 24, 24, 255), width=2); words(d, ["DANGER", "ASBESTOS", "DO NOT", "BREATHE DUST"], 5, 10, 59, 54, (24, 24, 24, 255), 12)
        elif k == "disc": d.ellipse([16, 16, 47, 47], fill=(170, 26, 28, 255))
        elif k == "fire_box": d.rectangle([10, 8, 53, 56], fill=(158, 24, 24, 255), outline=(92, 14, 14, 255), width=2); d.rectangle([16, 24, 47, 50], fill=(48, 44, 42, 255)); words(d, ["FIRE"], 14, 9, 50, 23, (226, 220, 206, 255), 12)
        elif k == "ribbon":
            for q in range(0, 64): x = 30 + 3 * math.sin(q * .16); d.line([(x, q), (x + 4 - 1.5 * math.sin(q * .3), q)], fill=(190 + int(20 * math.sin(q * .4)), 20, 26, 255))
            d.ellipse([26, 2, 40, 10], fill=(196, 22, 28, 255)); wear = 1
        elif k == "caution_strip":
            for x in range(0, 64): y = 22 + 7 * math.sin(x / 64 * math.pi); d.line([(x, y), (x, y + 8)], fill=(222, 186, 34, 255) if (x // 8) % 2 else (28, 27, 25, 255))
            wear = 1
        elif k == "stop_belt": d.rectangle([2, 12, 61, 52], fill=(224, 220, 206, 255), outline=(150, 40, 34, 255), width=2); words(d, ["KEEP CLEAR OF", "MOVING BELTS"], 5, 14, 59, 50, (150, 34, 30, 255), 12)
        elif k == "plate":                                                                                                                    # the brass plate by the main stair
            d.rounded_rectangle([2, 18, 125, 110], 6, fill=(150, 114, 52, 255), outline=(74, 54, 26, 255), width=3); d.rectangle([9, 25, 118, 103], outline=(98, 72, 34, 255), width=2); wear = 1
            for x, y in ((14, 30), (113, 30), (14, 98), (113, 98)): d.ellipse([x - 2, y - 2, x + 2, y + 2], fill=(206, 176, 104, 255))
            words(d, ["FISHER"], 20, 27, 108, 57, (44, 32, 18, 255), 26); words(d, ["FLOUR MILL"], 13, 54, 115, 82, (44, 32, 18, 255), 20); words(d, ["EST. 1911"], 20, 83, 108, 101, (44, 32, 18, 255), 12)
        elif k == "no_flame": d.rectangle([2, 8, 61, 56], fill=(224, 220, 206, 255), outline=(150, 40, 34, 255), width=3); words(d, ["FLOUR DUST"], 6, 11, 58, 24, (30, 28, 26, 255), 11); words(d, ["NO", "OPEN FLAME"], 6, 25, 58, 53, (160, 28, 26, 255), 15)
        elif k.startswith("name"):                                                                                                            # the mill's name in old paint, four blocks long
            big = Image.new("RGBA", (n * 4, n), (0, 0, 0, 0)); words(ImageDraw.Draw(big), ["FISHER FLOUR MILL"], 4, 6, 252, 58, (46, 58, 84, 255), 60); im = big.crop((int(k[-1]) * n, 0, int(k[-1]) * n + n, n))
        a = np.asarray(im, float).copy(); m = a[..., 3] > 100; a[..., 3] = m * 255
        dirt = 1 - .30 * np.clip((clouds(n, 6) - .4) * 2.4, 0, 1) - .05 * noise(n, 32); a[..., :3] *= dirt[..., None]
        if wear < 1: worn = noise(n, 32) * .6 + clouds(n, 10) * .6 > .92; a[worn & m & ((np.arange(n)[:, None] % 2) == 0), 3] = 0 if k[:4] == "name" or k.isdigit() and k not in ("1", "7") else 255; a[worn & m, :3] = a[worn & m, :3] * .5 + 70
        save("sign_" + k, a)
        model("sign_" + k, [{"from": [0, 0, 15.9], "to": [16, 16, 15.9], "faces": {"north": {"uv": [0, 0, 16, 16], "texture": "#sign_" + k}}}])
    turned("sign", {f"sign={i}": "sign_" + k for i, k in enumerate(SIGNS)}); item("sign", "sign_7")


# ------------------------------------------------------------------ what's on the floor
LITTER = ["papers", "sheets", "flakes", "flakes_thick", "caution", "puddle", "rubble", "scribble"]


def litter():
    n = 64; yy, xx = np.mgrid[0:n, 0:n]
    for i, k in enumerate(LITTER):
        im = Image.new("RGBA", (n, n), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
        if k in ("papers", "sheets"):
            for _ in range(7 if k == "papers" else 16):
                cx, cy, an = rng.integers(10, 54), rng.integers(10, 54), rng.random() * 3.1; hw, hh = (8, 11) if k == "papers" else (6, 8); c = int(rng.integers(176, 222))
                q = [(cx + x * math.cos(an) - y * math.sin(an), cy + x * math.sin(an) + y * math.cos(an)) for x, y in ((-hw, -hh), (hw, -hh), (hw, hh), (-hw, hh))]
                d.polygon(q, fill=(c, c - 5, c - 22, 255), outline=(c - 60, c - 64, c - 76, 255))
                for t in range(-hh + 3, hh - 2, 3): d.line([(cx + x * math.cos(an) - t * math.sin(an), cy + x * math.sin(an) + t * math.cos(an)) for x in (-hw + 2, hw - 3)], fill=(c - 70, c - 72, c - 76, 255))
        elif k.startswith("flakes"):
            for _ in range(70 if k == "flakes" else 210):
                x, y = rng.normal(32, 13, 2); z = 1 + rng.exponential(1.1)
                if not (4 < x < 60 and 4 < y < 60): continue
                z = min(z, 5); c = int(rng.integers(132, 186)); t0 = rng.random() * 6; d.polygon([(x + z * rng.uniform(.5, 1) * math.cos(t0 + q * math.tau / 5), y + z * rng.uniform(.5, 1) * math.sin(t0 + q * math.tau / 5)) for q in range(5)], fill=(c, c - 5, c - 16, 255))
        elif k == "caution":
            x, y, t = 0., 30., 0.
            for q in range(150):
                t += rng.normal(0, .12) - .02 * (y - 32) * .1; x += .5; y += math.sin(t) * .6
                if x > 62: break
                d.ellipse([x, y - 2, x + 3, y + 2], fill=(222, 186, 34, 255) if (q // 9) % 2 else (30, 28, 26, 255))
        elif k == "rubble":
            for _ in range(46): x, y, s = rng.integers(2, 56), rng.integers(2, 56), rng.integers(2, 8); c = np.array([(150, 144, 134), (134, 86, 64), (110, 104, 96)][rng.integers(0, 3)]) * rng.uniform(.7, 1.1); d.polygon([(x, y + 1), (x + s, y), (x + s + 1, y + s - 1), (x + 1, y + s)], fill=(*[int(v) for v in c], 255), outline=(*[int(v * .5) for v in c], 255))
        elif k == "scribble":
            pts = []; x, y, t = 32., 32., 0.
            for q in range(300): t += rng.normal(.12, .5); x += math.cos(t) * 2.4; y += math.sin(t) * 2.4; x += (32 - x) * .03; y += (32 - y) * .03; pts.append((x, y))
            d.line(pts, fill=(168, 26, 28, 255), width=2)
        a = np.asarray(im, float).copy()
        if k == "puddle":
            m = clouds(n, 3) + .5 * (1 - np.hypot(xx - 32, yy - 32) / 30) > .72; a = np.zeros((n, n, 4)); a[m] = (30, 28, 26, 170); r = m & ~np.roll(np.roll(m, 2, 0), 1, 1); a[r] = (92, 96, 100, 190)
        elif k != "scribble": a[..., :3] *= (1 - .3 * clouds(n, 6))[..., None]
        save("litter_" + k, a)
        h = {"rubble": .5}.get(k, .15 + .02 * i)
        model("litter_" + k, [{"from": [0, h, 0], "to": [16, h, 16], "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#litter_" + k}}}] +
              ([box([3, 0, 4], [7, 2.6, 8], "octagon_foot"), box([9, 0, 9], [13, 3.4, 12], "tread"), box([10, 0, 2], [12.6, 1.8, 5], "column_foot"), box([2, 0, 11], [4.6, 1.5, 14], "tread")] if k == "rubble" else []))
    state("litter", {f"litter={i}": [{"model": T("litter_" + k), **({"y": y} if y else {})} for y in (0, 90, 180, 270)] for i, k in enumerate(LITTER)}); item("litter", "litter_papers")


# ------------------------------------------------------------------ the power, and the machines when they run
RUNNING = {"roller_mill": 6, "belt_wheel": 2, "sifter": 5, "purifier": 5, "motor": 3, "bag_packer": 5}


def power():
    n = 32; yy, xx = np.mgrid[0:n, 0:n]
    def strip(name, frames, t=1):
        save(name, np.concatenate(frames)); w(R + f"textures/block/mill/{name}.png.mcmeta", {"animation": {"frametime": t}})
    g = flat((150, 118, 66), n, .22, 14); g[rng.random((n, n)) < .2] *= .72; save("grain", over(g, np.clip((clouds(n, 5) - .6) * 5, 0, 1) * .6, (92, 80, 58)))
    belt = flat((52, 46, 42), n, .12, 5); belt[(yy % 8) < 1] = (116, 104, 88); belt[:, :2] = belt[:, -2:] = (34, 30, 28)
    save("belt", belt); strip("belt_run", [np.roll(belt, -k, 0) for k in range(0, 8, 2)])
    roll = flat((150, 146, 138), n, .1, 6); roll[((xx + yy) % 8) < 2] = (92, 88, 84); strip("roll_run", [np.roll(roll, k, 0) for k in range(0, 8, 2)])
    src = np.asarray(Image.open(R + "textures/block/fisher_mill_wheel.png").convert("RGB").resize((n, n), Image.NEAREST), float)
    spoke = np.tile(src, (3, 3, 1)); Y, X = np.mgrid[-48:48, -48:48] + .5; rad = np.hypot(X, Y)
    for q in range(3): spoke[(np.abs(X * math.sin(q * math.pi / 3) - Y * math.cos(q * math.pi / 3)) < 1.6) & (rad < 14)] = (150, 138, 122)
    spoke[(rad > 12.5) & (rad < 15)] = (134, 122, 106); spoke[rad < 3.2] = (178, 166, 148)
    spun = [np.asarray(Image.fromarray(spoke.astype("uint8")).rotate(-k * 15, resample=Image.BILINEAR), float)[32:64, 32:64] for k in range(4)]
    strip("wheel_run", spun)
    red = flat((128, 42, 34), n, .2, 6); save("engine", over(red, np.clip((clouds(n, 5) - .58) * 6, 0, 1) * .8, (84, 58, 44)))
    save("breaker_box", over(flat((104, 110, 104), n, .1, 4), np.clip((clouds(n, 5) - .62) * 6, 0, 1) * .8, (112, 66, 40)))
    lamp = np.zeros((n, n, 3)); lamp[:] = (46, 12, 10); save("lamp_off", lamp); lamp[:] = (214, 48, 30); save("lamp_on", lamp)
    # the conveyor along the gallery: a belt on a steel frame
    for run in (0, 1):
        b = "belt_run" if run else "belt"
        e = box([1, 9, 0], [15, 11, 16], b); e["faces"].pop("north", None); e["faces"].pop("south", None)
        e["faces"]["up"]["uv"] = [0, 0, 16, 16]
        model(f"conveyor_{run}", [e, box([0, 7, 0], [1, 12, 16], "steel"), box([15, 7, 0], [16, 12, 16], "steel"), box([0, 0, 6], [1, 7, 8], "steel"), box([15, 0, 6], [16, 7, 8], "steel"), box([2, 4, 7], [14, 6, 9], "roll_run" if run else "steel")])
    turned("conveyor", {f"running={'true' if k else 'false'}": f"conveyor_{k}" for k in (0, 1)}); item("conveyor", "conveyor_0")
    # the old generator: a red engine on a steel bed, its flywheel at one end, an exhaust going up
    for run in (0, 1):
        wheel = "wheel_run" if run else "wheel_still"
        model(f"dynamo_{run}", [box([0, 0, 1], [16, 3, 15], "steel"), box([4, 3, 3], [15, 11, 13], "engine"), box([5, 11, 5], [8, 14, 11], "engine"), box([10, 11, 5], [13, 14, 11], "engine"), box([0, 2, 2], [3, 14, 14], wheel), box([13, 11, 11], [15, 24, 13], "steel"),
                                box([6, 6, 2], [12, 10, 3], "breaker_box"), box([7, 8, 1.6], [8, 9, 2], "lamp_on" if run else "lamp_off")])
    save("wheel_still", spun[0]); turned("dynamo", {f"on={'true' if k else 'false'}": f"dynamo_{k}" for k in (0, 1)}); item("dynamo", "dynamo_0")
    for on in (0, 1):
        y = 9 if on else 4
        model(f"breaker_{on}", [box([3, 1, 12], [13, 15, 16], "breaker_box"), box([7, 4, 11.4], [9, 11, 12], "steel"), box([5.5, y, 9.5], [10.5, y + 1.6, 11.4], "engine"), box([4, 12.4, 11.6], [5.4, 13.8, 12], "lamp_on" if on else "lamp_off"), box([7.4, 15, 13], [8.6, 16, 14.2], "steel")])
    turned("breaker", {f"on={'true' if k else 'false'}": f"breaker_{k}" for k in (0, 1)}); item("breaker", "breaker_0")
    w(R + "models/block/mill/grain.json", {"parent": "minecraft:block/cube_all", "textures": {"all": T("grain")}}); state("grain", {"": {"model": T("grain")}}); item("grain", "grain")
    tex = {"bottom": T("floor_slab"), "top": T("floor_slab"), "side": T("floor_slab")}
    for a, b in (("bottom", "slab"), ("top", "slab_top"), ("double", "cube_bottom_top")): w(R + f"models/block/mill/floor_slab_{a}.json", {"parent": "minecraft:block/" + b, "textures": tex})
    state("floor_slab", {f"type={a}": {"model": T("floor_slab_" + a)} for a in ("bottom", "top", "double")}); item("floor_slab", "floor_slab_bottom")
    # the milling machines, running: the same machines, with their wheels turning, and a roll or a belt going round on the front
    for k, y in RUNNING.items():
        m = json.load(open(R + f"models/block/fisher_mill_{k}.json"))
        m["textures"].update(wheel=T("wheel_run"), belt=T("belt_run"), roll=T("roll_run"))
        m["elements"] += [{"from": a, "to": b, "faces": {f: {"uv": [0, 0, 16, 16], "texture": "#roll" if k == "roller_mill" else "#belt"} for f in ("north", "south", "up", "down", "east", "west")}}
                          for a, b in ([([3, y, .4], [13, y + 2, 2]), ([3, y + 3, .4], [13, y + 5, 2])] if k == "roller_mill" else [([0 if k == "motor" else 15.2, y, 6], [1.2 if k == "motor" else 16, y + 8, 10])])]
        w(R + f"models/block/mill/running_{k}.json", m)
        q = R + f"blockstates/fisher_mill_{k}.json"; d = json.load(open(q))["variants"]; still = {",".join(z for z in v.split(",") if not z.startswith("running")): x for v, x in d.items() if "running=true" not in v}; out = {}
        for v, x in still.items():
            out[v + ",running=false"] = x; first = dict(x[0] if isinstance(x, list) else x); first["model"] = T("running_" + k); out[v + ",running=true"] = first
        json.dump({"variants": out}, open(q, "w"), indent=1)


NAMES = {"damp": "Damp Painted Block", "damp_floor": "Damp Mill Floor", "trodden_mud": "Trodden Mill Mud", "bare_stairs": "Bare Concrete Stairs", "dynamo": "Old Generator", "breaker": "Floor Breaker", "conveyor": "Grain Conveyor", "grain": "Hardened Grain", "floor_slab": "Dusty Mill Floor Slab", "white": "White-Painted Mill Wall", "old": "Old Peeling Mill Wall", "grey": "Bare Mill Concrete", "floor": "Dusty Mill Floor", "old_floor": "Old Mill Floor", "window": "Steel Factory Window", "glow": "Night Outside",
         "painted_stairs": "Red-Ended Stairs", "cream_stairs": "Chipped Cream Stairs", "ochre_stairs": "Ochre Stairs", "steel_stairs": "Open Steel Stairs", "column": "Square Mill Column", "octagon_column": "Octagonal Mill Column",
         "round_column": "Round Mill Column", "kerb_rail": "Yellow Kerb Rail", "ladder": "Yellow Ladder", "yellow_trim": "Yellow Door Frame", "teal_pipe": "Teal Pipe", "green_pipe": "Green Pipe", "cream_pipe": "Cream Pipe",
         "black_pipe": "Black Pipe", "ribbed_tube": "Ribbed Tube", "white_duct": "Fat White Duct", "spout": "Diagonal Spout", "cream_spout": "Cream Diagonal Spout", "sloping_duct": "Sloping White Duct", "mesh": "Mesh Screen",
         "timber": "Slatted Timber Bin", "vat": "Timber Vat", "sheet": "Corrugated Sheet", "shutter": "Roller Shutter", "sign": "Mill Sign", "litter": "Mill Litter"}


def main():
    murals(); props(); swatches(); windows(); stairs(); columns(); rails(); signs(); litter(); power()
    p = R + "lang/en_us.json"; lang = json.load(open(p))
    for k, t in NAMES.items(): lang["block.backrooms.mill_" + k] = t
    lang["death.attack.backrooms.machinery"] = "%1$s was pulled into the machinery"; lang["death.attack.backrooms.machinery.player"] = "%1$s was pulled into the machinery while running from %2$s"
    open(p, "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
    def tag(q, keys):
        p = ROOT + f"/src/main/resources/data/minecraft/tags/block/{q}.json"; d = json.load(open(p)); d["values"] += [x for x in ("backrooms:mill_" + k for k in keys) if x not in d["values"]]; json.dump(d, open(p, "w"), indent=1)
    tag("wither_immune", NAMES); tag("dragon_immune", NAMES); tag("climbable", ["ladder"]); tag("stairs", [k for k in NAMES if k.endswith("stairs")]); tag("slabs", ["floor_slab"])


if __name__ == "__main__":
    main()
