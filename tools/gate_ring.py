"""The finished ring, whole. The middle of the ring is 0 0 0; everything's built at the top and turned round (sixteenths of a block).

Groups: still; spin (the collar round the inside); mag0 to mag3 and core (each can be lit, or burnt); warn0... (the lights); run0... (tier 3's line of light).
"""
from gatebake import *
from gate_looks import MAT

IN, OUT = 56.8, 77.6
DEEP = {1: 10, 2: 12.4, 3: 11.2}
MAGS = (135, -135, 45, -45)                                                        # bottom left, bottom right, top left, top right


def ring(t):
    k = Kit(f"ring_{t}", MAT[t], 3); d = DEEP[t]; n = {1: 16, 2: 16, 3: 24}[t]; pitch = 360 / n; hw = OUT * math.tan(math.pi / n); O = (0, 0, 0)
    at = lambda a: k.under(("z", a, O))
    for i in range(n):                                                             # what shows between the slabs
        at(pitch * i + pitch / 2); k.box(-hw * .8, IN + 1, -d + 1.6, hw * .8, OUT - 1, d - 1.6, dict(north="dark", south="dark", up="dark", down="dark"), taper=OUT)
    for i in range(n):
        at(pitch * i); w = hw - (.5 if t < 3 else .28); near = min(abs((pitch * i - m + 180) % 360 - 180) for m in (*MAGS, 0)) < pitch * .9
        body = ("body", "alt", "case", "body", "paint")[i * 7 % 5] if t == 1 else "body"
        e = d + (i * 7 % 3) * .35 if t == 1 else d
        k.box(-w, IN, -e, w, OUT, e, body, taper=OUT)
        for z, f in ((-1, "north"), (1, "south")):
            q = lambda x0, y0, x1, y1, h, m, base=0, **kw: k.b.append(Box((x0, y0, min(z * (e + base), z * (e + base + h))), (x1, y1, max(z * (e + base), z * (e + base + h))), m, [("z", pitch * i, O)], k.grp, kw.get("lit"), kw.get("taper", 0)))
            if t == 1:
                q(-w * .8, IN + 2.4, w * .74, OUT - 3, .5, ("alt", "body", "dark")[i % 3], taper=OUT)
                k.bolts(f, [(x * y / OUT, y, z * (e + .5)) for x in (-w * .66, w * .6) for y in (IN + 4.4, OUT - 5)], s=1.5, h=.7)
                if i % 4 == 1: q(-4, IN + 7, 4, IN + 13, .5, {f: "label"} | {m: "dark" for m in FACES if m != f}, .5)
                if i % 4 == 3 and not near: k.cyl("z", 0, IN + 10, 4.2, *sorted((z * e, z * (e + 2))), "brass", sides=12); q(-3.3, IN + 6.7, 3.3, IN + 13.3, .12, {f: "dial"}, 2); th = math.radians(pitch * i); k.group(f"dial{i // 4}{f[0]}", pivot=(-(IN + 10) * math.sin(th), (IN + 10) * math.cos(th), 0), axis="z"); q(-.3, IN + 9.4, .3, IN + 13, .15, "needle", 2.2); k.group("still")
                if i % 4 == 2: k.tube([(-w * .5, IN + 5, z * (e + 1.8)), (-w * .5, OUT - 7, z * (e + 1.8)), (w * .5, OUT - 7, z * (e + 1.8)), (w * .5, IN + 5, z * (e + 1.8))], .8, "copper", "brass")
            elif t == 2:
                q(-w, IN, w, IN + 2.6, 1, "alt", taper=OUT); q(-w, OUT - 2.8, w, OUT, 1, "alt", taper=OUT)
                k.bolts(f, [(x * y / OUT, y, z * (e + 1)) for x in (-w * .8, -w * .27, w * .27, w * .8) for y in (IN + 1.3, OUT - 1.4)], s=1.4, h=.6)
                if i % 2: q(-w * .72, IN + 5, w * .72, OUT - 5.4, .7, {f: "hazard"} | {m: "alt" for m in FACES if m != f}, taper=OUT); q(-w * .5, IN + 6.6, w * .5, OUT - 7, .5, "case" if i % 4 == 1 else "body", .7, taper=OUT)
                elif not near: q(-6, IN + 5, 6, OUT - 5.6, 2.2, "alt"); q(-5, IN + 6, 5, OUT - 6.6, .3, {f: "vent"} | {m: "body" for m in FACES if m != f}, 2.2)
                if i % 4 == 1: q(-5, IN + 8.6, 5, IN + 12.4, .2, {f: "label"} | {m: "body" for m in FACES if m != f}, 1.2)
            else:
                q(-w * .93, IN + 1.6, w * .93, IN + 9, .7, "alt", taper=OUT); q(-w * .93, IN + 13.6, w * .93, OUT - 1.6, .7, "alt", taper=OUT)
                k.bolts(f, [(x * y / OUT, y, z * (e + .7)) for x in (-w * .72, w * .72) for y in (IN + 3.6, OUT - 3.4)], s=1, h=.35)
                k.group(f"run{i}"); q(-hw, IN + 10.6, hw, IN + 12, .25, {f: "dead"} | {m: None for m in FACES if m != f}, lit="glow", taper=OUT); k.group("still")
        # the outside rim
        if t == 1: k.box(-w * .9, OUT, -4, w * .9, OUT + .6, 4, "dark")
        if t == 2: [k.box(-w, OUT, z - .6, w, OUT + 1.4, z + .6, "alt") for z in (-9, -3, 3, 9)]
        if t == 3: [k.box(-w * .96, OUT, -8 + j * 3.6, w * .96, OUT + 1.1, -6.4 + j * 3.6, "steel") for j in range(5)]
        if t < 3 and not near:                                                       # straps over the joints
            at(pitch * i + pitch / 2)
            for z in (-1, 1): a, b = sorted((z * (d + .3), z * (d + 1.7))); k.box(-1.7, IN + .6, a, 1.7, OUT - .6, b, "dark" if t == 1 else "alt"); k.bolts("north" if z < 0 else "south", [(0, y, a if z < 0 else b) for y in (IN + 3, IN + 10.4, OUT - 3)], s=1.6, h=.6)
            k.box(-1.7, OUT, -d - 1.7, 1.7, OUT + 1.6, d + 1.7, "dark" if t == 1 else "alt")
    # the collar round the inside, which turns
    c = 24
    k.group("spin", pivot=O, axis="z", speed=2.2)
    for i in range(c):
        at(360 / c * i); h = IN * math.tan(math.pi / c); k.box(-h, IN - 2.6, -3.4, h, IN - 1, 3.4, "steel" if t != 1 else "alt", taper=IN)
        if i % 2: k.box(-1.6, IN - 3.6, -4.6, 1.6, IN - .8, 4.6, "copper" if t < 3 else "alt")
        if t == 3 or i % 4 == 0: k.box(-h * .7, IN - 2.75, -.8, h * .7, IN - 2.6, .8, dict(down="dead"), lit="glow")
    k.group("still")
    for i in range(c):
        at(360 / c * i + 7.5); h = IN * math.tan(math.pi / c)
        for z in (-1, 1): a, b = sorted((z * 4.9, z * (d - 1))); k.box(-h, IN - 1.4, a, h, IN + .4, b, "dark" if t != 3 else "alt", taper=IN)
    # hoses and cables, lying round the outside from magnet to magnet
    N = 60; lay = {1: ((-6.4, 1.7, "copper"), (-1.6, 1.4, "cable"), (2.2, 1.3, "cable2"), (6.4, 1.8, "cable")), 2: ((-7.4, 1.7, "cable"), (-3.2, 1.5, "cable2"), (3.2, 1.5, "cable"), (7.4, 1.7, "pipe")), 3: ((-4.6, 1.1, "cable2"), (4.6, 1.1, "cable"))}[t]
    for j, (z, r, m) in enumerate(lay):
        R0 = OUT + 1.4 + r; bul = lambda a: 1.5 * abs(math.sin(math.radians(a * 2 + 90))) * (1 if t < 3 else 0) * (1 + .5 * math.sin(math.radians(a * 5 + j * 80)))
        for i in range(N):
            a = 360 / N * i
            if min(abs((a - q + 180) % 360 - 180) for q in (0,)) < 9: continue
            b = R0 + bul(a) + .02 * (i % 2); at(a); h = (b + r) * math.tan(math.pi / N) * 1.03
            k.box(-h, b - r, z - r * .62, h, b + r, z + r * .62, m).box(-h, b - r * .62, z - r, h, b + r * .62, z + r, m)
    for i in range(12):
        a = 15 + 30 * i
        if min(abs((a - q + 180) % 360 - 180) for q in (*MAGS, 0)) < 14: continue
        at(a); k.box(-1.2, OUT, -9.6 if t < 3 else -7, 1.2, OUT + 6.4 if t < 3 else OUT + 4.4, 9.6 if t < 3 else 7, "dark" if t != 3 else "alt").bolts("up", [(0, OUT + (6.4 if t < 3 else 4.4), z) for z in (-7, 7)], s=1.4)
    # the magnets: wound round the ring itself
    for j, a in enumerate(MAGS):
        at(a); k.group(f"mag{j}"); lo, hi, z = IN - 3, OUT + 7, d + 3.6
        ew = {1: 13, 2: 14, 3: 12.4}[t]; T = {1: 7, 2: 8, 3: 5}[t]; g = 2 * (ew - 1.6) / T
        for x in (-ew, ew - 2): k.box(x, lo - .2, -z - 1.6, x + 2, hi + 1.4, z + 1.6, "body" if t != 1 else "wood")
        for x in (-ew, ew - 2):
            for zz, f in ((-1, "north"), (1, "south")): k.bolts(f, [(x + 1, y, zz * (z + 1.6)) for y in (lo + 3, (lo + hi) / 2, hi - 2)], s=1.4, h=.7)
        k.box(-ew + 1.6, lo + 1.2, -z + 1.6, ew - 1.6, hi - 1.2, z - 1.6, "dead", lit="glow")
        for i in range(T):
            x = -ew + 1.9 + i * g; r = .3 * (i % 2) if t < 3 else 0; m = "alt" if t == 3 else {n: "windv" if n in ("up", "down") else "wind" for n in FACES}
            k.box(x, lo + r + .2, -z + r, x + g - (.35 if t < 3 else 1.5), hi - r, z - r, m)
        for zz, f in ((-1, "north"), (1, "south")):
            y = (lo + hi) / 2; p = lambda x0, y0, x1, y1, h, m, base=0, lit=None: k.box(x0, y0, min(zz * (z + base), zz * (z + base + h)), x1, y1, max(zz * (z + base), zz * (z + base + h)), m, lit=lit)
            if t == 1: p(-7, y - 5, 7, y + 5, 1.6, "wood"); p(-2.4, y - 3.4, 2.4, y + 3.4, .4, "dead", 1.6, "glow"); [k.cyl("z", x, y, 1.3, min(zz * (z + 1), zz * (z + 4)), max(zz * (z + 1), zz * (z + 4)), "brass", sides=6) for x in (-5, 5)]
            if t == 2: p(-ew, hi - 5, ew, hi - 1.4, 1, {f: "hazard"} | {n: "alt" for n in FACES if n != f}, .4); p(-6, y - 4, 6, y + 3, 1.4, "case"); p(-4.6, y - 2.6, 4.6, y + 1.8, .2, {f: "label"} | {n: "case" for n in FACES if n != f}, 1.4)
            if t == 3: p(-3, lo + 3, 3, hi - 3, 1, "steel"); p(-1, lo + 5, 1, hi - 5, .25, {f: "dead"} | {n: "steel" for n in FACES if n != f}, 1, "glow")
        k.group("still")
    # the core, at the crown
    at(0); k.group("core"); b = OUT + 1; T = {1: 15, 2: 16, 3: 13}[t]
    k.box(-16, b - 6, -d - 3, 16, b + 1.6, d + 3, "alt" if t != 1 else "body").box(-14, b + 1.6, -d - 1, 14, b + 3, d + 1, "dark").box(-14, b + T, -d - 1, 14, b + T + 2.4, d + 1, "body").box(-11, b + T + 2.4, -8, 11, b + T + 3.8, 8, "alt" if t != 1 else "copper")
    k.cyl("x", b + 1.6 + (T - 1.6) / 2 + .8, 0, 4.6, -12, 12, "dead", "dark", 12, lit="glow")
    for i in range({1: 9, 2: 7, 3: 4}[t]):
        m = {1: 9, 2: 7, 3: 4}[t]; x = -11 + i * 22 / (m - 1); k.cyl("x", b + 1.6 + (T - 1.6) / 2 + .8, 0, 5.8, x - .7, x + .7, {1: "wind", 2: "alt", 3: "steel"}[t], sides=16)
    for x in (-12.4, 12.4):
        for z in (-d + .6, d - .6):
            if t == 2: [k.cyl("y", x, z, 1.9 if i % 2 else 1.4, b + 3 + i * (T - 3) / 8, b + 3 + (i + 1) * (T - 3) / 8, "ceramic") for i in range(8)]
            else: k.cyl("y", x, z, 1.4, b + 2.6, b + T + .4, "copper" if t == 1 else "steel")
            k.bolt("up", x, b + T + 2.4, z, s=2, h=.9)
    for zz, f in ((-1, "north"), (1, "south")):
        z = zz * (d + 3); a, c_ = sorted((z, z + zz * .5)); k.box(-7, b - 4.8, a, 7, b + .4, c_, {f: "label" if t != 2 else "hazard"} | {n: "dark" for n in FACES if n != f}); k.bolts(f, [(x, b - 2.2, z) for x in (-14, -10, 10, 14)], s=1.7, h=.7)
    if t == 1: k.tube([(-14, b - 2, 0), (-20, b - 2, 0), (-20, b + 9, 0), (-12, b + 9, 0)], 1.5, "copper", "brass").tube([(14, b - 2, 0), (20, b - 2, 0), (20, b + 9, 0), (12, b + 9, 0)], 1.5, "copper", "brass")
    k.group("still")
    # warning lights
    for i in range(6):
        at((90, -90, 157.5, -157.5, 22.5 + 45 * 0 + 3, -25.5)[i]); k.group(f"warn{i}")
        for zz in (-1, 1): k.cyl("z", 0, OUT - 6, 2.4, min(zz * (d + .4), zz * (d + 2.4)), max(zz * (d + .4), zz * (d + 2.4)), "dark", sides=12); k.cyl("z", 0, OUT - 6, 1.7, min(zz * (d + 2), zz * (d + 4.6)), max(zz * (d + 2), zz * (d + 4.6)), "dead", sides=8, lit="amber" if t != 1 else "redlit")
        k.group("still")
    # beams to the scaffolding
    k.under()
    for s in (-1, 1):
        for y in (-27, 27):
            x = math.sqrt(OUT ** 2 - 27 ** 2) - 3; m = {1: "body", 2: "paint", 3: "steel"}[t]
            for z in (-5.6, 5.6): k.box(*sorted((s * x, s * 91))[:1], y - 1.5, z - 1.2, sorted((s * x, s * 91))[1], y + 1.5, z + 1.2, m)
            a, b = sorted((s * (x - 1), s * (x + 3))); k.box(a, y - 4.4, -8.4, b, y + 4.4, 8.4, "dark" if t != 3 else "alt"); a, b = sorted((s * 87, s * 89.4)); k.box(a, y - 4, -8, b, y + 4, 8, "dark" if t != 3 else "alt").bolts("west" if s > 0 else "east", [(a if s > 0 else b, y + q, z) for q in (-2.8, 2.8) for z in (-5.6 - 1.6, 0, 7.2)], s=1.5, h=.7)
    return k


def baked(t): return ring(t).bake(fine=.75)


def show(t):
    k = baked(t); return draw(k.quads(True), 760, 200, 10, H=760), f"{k.name} boxes {len(k.b)} faces {len(k.faces)} tex {k.size}"


if __name__ == "__main__":
    import sys
    from concurrent.futures import ProcessPoolExecutor
    with ProcessPoolExecutor(3) as ex: got = list(ex.map(show, [int(a) for a in sys.argv[2:]] or [1, 2, 3]))
    for _, s in got: print(s)
    join([g[0] for g in got], 3, sys.argv[1])
