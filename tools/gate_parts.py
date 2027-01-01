"""The RDD's other pieces: coil towers, scaffolding, bolted feet, the ramp, cables, lights, computers, and the ring's slabs, magnets and cores as single blocks."""
from gatebake import *
from gate_looks import MAT
from gate_tanks import wheel


def tower(t):
    """Four blocks tall. Three coils turn round its mast (groups spin, spin2, spin3)."""
    k = Kit(f"tower_{t}", MAT[t])
    if t == 1:
        k.box(.6, 0, .6, 15.4, 1.6, 15.4, "wood").box(1.6, 1.6, 1.6, 14.4, 3, 14.4, "dark").box(2.6, 3, 2.6, 13.4, 13, 13.4, "body").box(2.2, 12.4, 2.2, 13.8, 13.6, 13.8, "alt")
        for x in (2.2, 13.8):
            for z in (2.2, 13.8): k.bolt("up", x, 3, z, s=1).box(x - .5, 3, z - .5, x + .5, 12.4, z + .5, "dark")
        for i in range(5): k.box(4 + i * 1.7, 4, 2.2, 5 + i * 1.7, 11.4, 2.6, "alt").box(4 + i * 1.7, 4, 13.4, 5 + i * 1.7, 11.4, 13.8, "alt")
        k.box(13.4, 5, 4.4, 14.6, 10, 11.6, "case").box(14.6, 6, 5.4, 14.8, 9, 10.6, dict(east="label")); k.tube([(14, 5, 8), (15, 5, 8), (15, .6, 8), (15.8, .6, 8)], .6, "cable") if False else None
        k.cyl("y", 8, 8, 2.1, 13.6, 52, "wood", sides=8).cyl("y", 8, 8, 3.2, 13.6, 15, "copper", sides=12)
        for y in (17, 29, 41): k.cyl("y", 8, 8, 2.7, y - 1, y + 6, "wind", "dark", 12).cyl("y", 8, 8, 3.1, y - 1.6, y - .9, "wood", sides=12).cyl("y", 8, 8, 3.1, y + 5.9, y + 6.6, "wood", sides=12)
        for a in (45, 135, 225, 315): x, z = 8 + 5.6 * math.cos(math.radians(a)), 8 + 5.6 * math.sin(math.radians(a)); k.box(x - .4, 13.6, z - .4, x + .4, 51, z + .4, "dark")
        for y in (25.4, 37.4, 50.4): k.box(2.8, y, 3.4, 13.2, y + .7, 4.4, "dark").box(2.8, y, 11.6, 13.2, y + .7, 12.6, "dark").box(3.4, y, 3.4, 4.4, y + .7, 12.6, "dark").box(11.6, y, 3.4, 12.6, y + .7, 12.6, "dark")
        k.cyl("y", 8, 8, 3.4, 51.6, 53, "copper", sides=12).cyl("y", 8, 8, 4.6, 53, 54, "copper", sides=16).cyl("y", 8, 8, 5.8, 54, 57, "copper", "copper", 16).cyl("y", 8, 8, 4.6, 57, 58, "copper", sides=16).cyl("y", 8, 8, 1, 58, 61, "brass").cyl("y", 8, 8, 1.5, 60, 62.6, "dead", sides=8, lit="glow")
        rc, w, h, seg = 6.9, 2.2, 1.8, 10
    elif t == 2:
        k.box(.4, 0, .4, 15.6, 2, 15.6, "dark").box(1.4, 2, 1.4, 14.6, 14, 14.6, "body").box(1, 13.4, 1, 15, 14.6, 15, "alt").box(2.4, 3.4, 1.2, 13.6, 6.4, 1.4, dict(north="hazard")).box(2.4, 3.4, 14.6, 13.6, 6.4, 14.8, dict(south="hazard")).box(4.6, 7.6, 1.1, 11.4, 11.6, 1.4, dict(north="label")).box(4.6, 7.6, 14.6, 11.4, 11.6, 14.9, dict(south="label"))
        for i in range(9): k.box(.4, 3.4 + i * 1.05, 3, 1.4, 3.8 + i * 1.05, 13, "steel").box(14.6, 3.4 + i * 1.05, 3, 15.6, 3.8 + i * 1.05, 13, "steel")
        k.bolts("up", [(x, 2, z) for x in (.95, 15.05) for z in (.95, 15.05)], s=.9)
        for i in range(24): k.cyl("y", 8, 8, 2.9 if i % 2 else 2.1, 14.6 + i * 1.58, 16.18 + i * 1.58, "ceramic", sides=12)
        for a in (0, 90, 180, 270): x, z = 8 + 4.6 * math.cos(math.radians(a)), 8 + 4.6 * math.sin(math.radians(a)); k.box(x - .5, 14.6, z - .5, x + .5, 52.6, z + .5, "pipe")
        for y in (26, 38.4, 51): k.cyl("y", 8, 8, 5.3, y, y + .9, "alt", sides=16)
        k.cyl("y", 8, 8, 5, 52.4, 53.6, "alt", sides=16).cyl("y", 8, 8, 5.2, 54.6, 57.4, "steel", "steel", 16).cyl("y", 8, 8, 4, 53.6, 58.4, "steel", "steel", 16).cyl("y", 8, 8, 1.2, 58.4, 60, "ceramic").cyl("y", 8, 8, 1.7, 60, 62.8, "dead", sides=8, lit="glow")
        for a in (45, 135, 225, 315): x, z = 8 + 5.9 * math.cos(math.radians(a)), 8 + 5.9 * math.sin(math.radians(a)); k.cyl("y", x, z, .7, 53, 54.6, "dead", sides=6, lit="amber")
        rc, w, h, seg = 6.8, 2.2, 2.6, 12
    else:
        k.box(.6, 0, .6, 15.4, 1.6, 15.4, "alt").box(1.4, 1.6, 1.4, 14.6, 13, 14.6, "body").box(1, 13, 1, 15, 14.2, 15, "alt").box(2, 2.4, 1.2, 14, 2.9, 1.4, dict(north="dead"), lit="glow").box(2, 2.4, 14.6, 14, 2.9, 14.8, dict(south="dead"), lit="glow").box(3, 4.4, 1.2, 13, 11.6, 1.4, dict(north="vent")).box(3, 4.4, 14.6, 13, 11.6, 14.8, dict(south="vent"))
        k.box(1.2, 4.4, 5, 1.4, 11.4, 11, dict(west="case")).box(14.6, 4.4, 5, 14.8, 11.4, 11, dict(east="label"))
        k.box(5.6, 14.2, 5.6, 10.4, 57, 10.4, "alt")
        for x in (5, 10): 
            for z in (5, 10): k.box(x, 14.2, z, x + 1, 57, z + 1, "steel")
        for n, q in (("north", (7.4, 15, 5.4, 8.6, 56, 5.6)), ("south", (7.4, 15, 10.4, 8.6, 56, 10.6)), ("west", (5.4, 15, 7.4, 5.6, 56, 8.6)), ("east", (10.4, 15, 7.4, 10.6, 56, 8.6))): k.box(*q, {n: "dead"}, lit="glow")
        for y in (25, 38, 51): k.box(4.4, y, 4.4, 11.6, y + 1, 11.6, "body")
        k.box(4, 57, 4, 12, 58.4, 12, "body").cyl("y", 8, 8, 4.6, 58.4, 59.2, "steel", sides=16).cyl("y", 8, 8, 3.6, 59.2, 60, "dead", "alt", 16, lit="glow").cyl("y", 8, 8, 4.6, 60, 61.4, "steel", sides=16).cyl("y", 8, 8, 1.3, 61.4, 63, "dead", sides=8, lit="glow")
        rc, w, h, seg = 6.7, 1.8, 2.4, 8
    for j, (g, y, s) in enumerate((("spin", 20, 8), ("spin2", 32.3, -6.4), ("spin3", 45, 8))):
        k.group(g, pivot=(8, 0, 8), axis="y", speed=s)
        half = rc * math.tan(math.pi / seg)
        for i in range(seg):
            if i % (seg // 2) == seg // 2 - 1: continue                                    # a gap each side: it shows turning
            r = ("y", 360 / seg * i + j * 20, (8, 0, 8)); k.box(8 - half, y - h / 2, 8 - rc, 8 + half, y + h / 2, 8 - rc + w, "wind" if t < 3 else "copper", r)
            k.box(8 - half * 1.02, y - h / 2 - .4, 8 - rc - .2, 8 + half * 1.02, y - h / 2, 8 - rc + w + .1, "dark" if t < 3 else "alt", r).box(8 - half * 1.02, y + h / 2, 8 - rc - .2, 8 + half * 1.02, y + h / 2 + .4, 8 - rc + w + .1, "dark" if t < 3 else "alt", r)
            if t == 3: k.box(8 - half * .8, y - .3, 8 - rc - .12, 8 + half * .8, y + .3, 8 - rc, dict(north="dead"), r, lit="glow")
        k.group("still")
    out = []                                                                       # (a block model reaches only so far: what's long is cut where blocks meet)
    for b in k.b:
        cuts = [c for c in (16, 32, 48) if b.f[1] < c < b.t[1]] if b.t[1] - b.f[1] > 20 else []
        for lo, hi in zip([b.f[1]] + cuts, cuts + [b.t[1]]): out.append(Box((b.f[0], lo, b.f[2]), (b.t[0], hi, b.t[2]), b.mat, b.rot, b.grp, b.lit, b.taper))
    k.b = out
    return k


def frame(t):
    """One block of scaffolding, open at both ends: made to stack."""
    k = Kit(f"frame_{t}", MAT[t]); P = ((2.4, 2.4), (13.6, 2.4), (13.6, 13.6), (2.4, 13.6)); r = {1: 1, 2: 1.1, 3: 1}[t]
    for x, z in P:
        if t == 1: k.cyl("y", x, z, r, 0, 16, "steel" if (x > 8) == (z > 8) else "body", sides=8).cyl("y", x, z, 1.55, 2, 4.2, "dark", sides=8).cyl("y", x, z, 1.55, 12, 14.2, "dark", sides=8)
        else: k.box(x - r, 0, z - r, x + r, 16, z + r, "body" if t == 2 else "alt")
    B = {1: "steel", 2: "alt", 3: "steel"}[t]
    for i in range(4):
        (x0, z0), (x1, z1) = P[i], P[(i + 1) % 4]; al = z0 == z1; c = (x0 if not al else 8, z0 if al else 8); L = 11.2
        for y in (3, 13):
            if al: k.box(2.4, y - .7, c[1] - .7, 13.6, y + .7, c[1] + .7, B) if t > 1 else k.cyl("x", y, c[1], .75, 2.4, 13.6, "steel", sides=6)
            else: k.box(c[0] - .7, y - .7, 2.4, c[0] + .7, y + .7, 13.6, B) if t > 1 else k.cyl("z", c[0], y, .75, 2.4, 13.6, "steel", sides=6)
        d = math.hypot(10, 10) / 2 + .6; w = .5; s = 1 if i % 2 else -1
        for q, o in ((s, 0), (-s, .55)) if t != 3 else ((s, 0),):
            if al: zz = c[1] + (o if c[1] < 8 else -o); k.box(8 - d, 8 - w, zz - .25, 8 + d, 8 + w, zz + .25, "body" if t == 1 else B, ("z", 45 * q, (8, 8, zz)))
            else: xx = c[0] + (o if c[0] < 8 else -o); k.box(xx - .25, 8 - w, 8 - d, xx + .25, 8 + w, 8 + d, "body" if t == 1 else B, ("x", 45 * q, (xx, 8, 8)))
        if t == 2:
            for x, z in (P[i], P[(i + 1) % 4]):
                for y in (3, 13):
                    n = ("north" if z < 8 else "south") if al else ("west" if x < 8 else "east"); e = 1.1; f = z - e if n == "north" else z + e if n == "south" else x - e if n == "west" else x + e
                    if al: g = .16 if n == "south" else -.16; k.box(x - 1.6, y - 1.9, f, x + 1.6, y + 1.9, f + g, "paint" if y == 3 else "body"); k.bolts(n, [(x - .8, y - 1, f + g), (x + .8, y - 1, f + g), (x - .8, y + 1, f + g), (x + .8, y + 1, f + g)], s=.7, h=.3)
                    else: g = .16 if n == "east" else -.16; k.box(f, y - 1.9, z - 1.6, f + g, y + 1.9, z + 1.6, "paint" if y == 3 else "body"); k.bolts(n, [(f + g, y - 1, z - .8), (f + g, y - 1, z + .8), (f + g, y + 1, z - .8), (f + g, y + 1, z + .8)], s=.7, h=.3)
        if t == 3:
            n = ("north" if c[1] < 8 else "south") if al else ("west" if c[0] < 8 else "east")
            if al: f = c[1] + (-1.1 if n == "north" else 1.1); k.box(2.2, 0, f, 2.6, 16, f + (-.12 if n == "north" else .12), {n: "dead"}, lit="glow")
            else: f = c[0] + (-1.1 if n == "west" else 1.1); k.box(f, 0, 13.4, f + (-.12 if n == "west" else .12), 16, 13.8, {n: "dead"}, lit="glow")
    if t == 1: k.box(3, 7.4, 3, 7.8, 8.2, 13, "wood").box(8.2, 7.4, 3, 13, 8.2, 13, "wood").cyl("x", 6.9, 4, .5, 2, 14, "body", sides=6).cyl("x", 6.9, 12, .5, 2, 14, "body", sides=6)
    return k


def foot(t):
    """A bolted foot. What it holds is to the north; with arm, that's a column and not the ring, and it reaches further."""
    k = Kit(f"foot_{t}", MAT[t]); m, a = ("body", "alt") if t < 3 else ("alt", "body")
    k.box(1.4, 0, 4, 14.6, 1.2, 15.6, "dark").box(2, 1.2, 4.6, 14, 1.9, 15, m)
    for x, z in ((3.6, 13), (12.4, 13), (3.6, 9.6), (12.4, 9.6)): k.bolt("up", x, 1.9, z, s=1.9, h=.5, mat="steel").cyl("y", x, z, .45, 2.3, 4, "steel", sides=6).bolt("up", x, 2.4, z, s=1.6, h=.9, mat="bolt")
    k.box(3.6, 1.9, 5.2, 12.4, 15, 6.6, m).box(3.2, 13.6, 4.9, 12.8, 15.4, 6.9, a)
    for x in (4.6, 10.2): k.box(x, 1.9, 6.4, x + 1.2, 13, 7.6, a).box(x + .05, 6.7, 3.4, x + 1.15, 7.9, 15.8, a, ("x", 50, (x, 7.3, 10))) if False else k.box(x, 1.9, 6.4, x + 1.2, 13, 7.6, a).box(x + .1, 6.2, 5.1, x + 1.1, 7.6, 16.1, a, ("x", 52, (x, 6.9, 10.6)))
    k.bolts("south", [(x, y, 6.6) for x in (8,) for y in (5, 8.6, 12)], s=1.2, h=.6)
    if t == 2: k.box(5.8, 1.95, 7.7, 10.2, 2.1, 15, dict(up="hazard"))
    if t == 3: k.box(2, .4, 15.6, 14, .8, 15.75, dict(south="dead"), lit="glow")
    if t == 1: k.box(6.4, 2, 9, 9.6, 3.4, 13, "wood")
    k.group("ring")                                                               # a jaw on the ring's face
    k.box(4.2, 9, 4.2, 11.8, 14.6, 5.3, "rubber").cyl("z", 8, 11.8, 1, 5, 9.4, "steel", sides=8).cyl("z", 8, 11.8, 1.8, 6.8, 7.8, "brass" if t == 1 else "pipe", sides=6)
    k.group("arm")                                                                # arms out to a column's posts
    for x in (2.4, 13.6):
        k.box(x - .7, 3, -3.6, x + .7, 4.4, 5.6, a).box(x - .7, 12.2, -3.6, x + .7, 13.6, 5.6, a).box(x - 1.7, 2.2, -4, x + 1.7, 5.2, -.9, "dark").box(x - 1.7, 11.4, -4, x + 1.7, 14.4, -.9, "dark").bolts("up", [(x, 5.2, -2.4), (x, 14.4, -2.4)], s=1)
    k.box(1.8, 12, 5, 14.2, 13.8, 6.8, a).box(1.8, 2.8, 5, 14.2, 4.6, 6.8, a); k.group("still"); return k


def ramp(t):
    """Two halves of a slope up to the north (low: 0 to 8, high: 8 to 16), and a rail for either side."""
    k = Kit(f"ramp_{t}", MAT[t]); A = math.degrees(math.atan(.5)); L = math.hypot(16, 8)
    for g, y in (("low", 0), ("high", 8)):
        k.group(g); c = (8, y + 4, 8); r = ("x", A, c)
        if t == 1:
            for i in range(4): k.box(.2 + i * 3.95, c[1] - 1.5, 8 - L / 2, 3.95 + i * 3.95, c[1] - .1, 8 + L / 2, "wood", r)
            for i in range(5): z = 8 - L / 2 + 1.6 + i * 3.7; k.box(.8, c[1] - .1, z, 15.2, c[1] + .35, z + .8, "body", r)
        else:
            k.box(0, c[1] - 1, 8 - L / 2, 16, c[1] - .1, 8 + L / 2, "tread", r)
            for i in range(4): z = 8 - L / 2 + 2 + i * 4.4; k.box(2.4, c[1] - .1, z, 13.6, c[1] + .2, z + .6, "steel" if t == 2 else "alt", r)
        for x in (0, 15): k.box(x, c[1] - 2.7, 8 - L / 2 + .2, x + 1, c[1] + .55, 8 + L / 2 - .1, "dark" if t != 2 else "paint", r)
        if t == 3:
            for x, n in ((.9, "east"), (15.1, "west")): k.box(x, c[1] + .1, 8 - L / 2 + .3, x + (.1 if n == "east" else -.1), c[1] + .45, 8 + L / 2 - .3, {n: "dead"}, r, lit="glow")
        if t == 2: k.box(1, c[1] - .08, 8 - L / 2 + .3, 2.2, c[1] + .08, 8 + L / 2 - .3, "hazard", r).box(13.8, c[1] - .08, 8 - L / 2 + .3, 15, c[1] + .08, 8 + L / 2 - .3, "hazard", r)
        for x in (1, 13.6):
            if g == "high": k.box(x, 0, 1, x + 1.4, 13.6, 2.4, "body").box(x, 0, 13, x + 1.4, 7.6, 14.4, "body").box(x - .4, 0, .6, x + 1.8, .7, 2.8, "dark").box(x - .4, 0, 12.6, x + 1.8, .7, 14.8, "dark").box(x + .3, 5.4, 1.4, x + 1.1, 6.4, 15, "alt", ("x", -38, (x, 5.9, 8)))
            else: k.box(x, 0, 1, x + 1.4, 5.8, 2.4, "body").box(x - .4, 0, .6, x + 1.8, .7, 2.8, "dark")
        if g == "high": k.box(1.4, 3, 1.4, 14.6, 4, 2.2, "alt").box(1.4, 9.4, 1.4, 14.6, 10.4, 2.2, "alt")
        for s, x in (("l", .1), ("r", 14.9)):                                        # rails: west and east
            k.group(f"{g}_{s}"); q = k.cyl
            for z in (3, 12.4): h = y + 8 - z / 2; q("y", x + .5, z, .55, h - .6, h + 11, "steel" if t != 2 else "paint", sides=6)
            for up in (6, 11): k.box(x - .05, c[1] + up - .5, 8 - L / 2 + .4, x + 1.05, c[1] + up + .5, 8 + L / 2 - .4, "steel" if t != 2 else "paint", ("x", A, (8, c[1] + up, 8)))
    k.group("still"); return k


def conduit(t):
    """Cables along the floor: arm (to the north edge), knot (where they turn or join), plug (where one meets a machine), up and down."""
    k = Kit(f"conduit_{t}", MAT[t]); C = [(5.6, 1.3, "hose"), (8, 1.5, "cable"), (10.4, 1.2, "cable2")] if t < 3 else [(6.2, .9, "cable2"), (8, 1.1, "cable"), (9.8, .9, "cable")]
    k.mats = k.mats | {"hose": ribs((70, 66, 60), (30, 28, 26), 4, "v") if t == 1 else ribs((86, 90, 96), (30, 32, 36), 3, "v")}
    def bundle(z0, z1, ry=None):
        for x, r, m in C: k.cyl("z", x, r, r, z0, z1, m, sides=8)
    k.group("arm"); bundle(0, 8.4)
    if t == 1: k.box(3.9, .0, 3.4, 11.9, 3.2, 4.8, "tape").box(3.4, 0, 3.7, 12.4, .5, 4.5, "body").bolts("up", [(3.8, .5, 4.1), (12, .5, 4.1)], s=.6, h=.3)
    if t == 2: k.box(3.8, 0, 3, 12, 3.3, 5, "paint").box(3, 0, 3.3, 12.8, .6, 4.7, "alt").bolts("up", [(3.4, .6, 4), (12.4, .6, 4)], s=.8, h=.4).bolts("up", [(6.8, 3.3, 4), (9.2, 3.3, 4)], s=.8, h=.3)
    if t == 3: k.box(3.6, 0, 0, 4.7, 2.2, 8.4, "alt").box(11.3, 0, 0, 12.4, 2.2, 8.4, "alt").box(4.7, 0, 0, 11.3, .3, 8.4, "dark").box(4, 2.2, .2, 4.3, 2.35, 8.2, dict(up="dead"), lit="glow").box(3.9, 1.9, 3.4, 12.1, 2.5, 5, "body")
    k.group("knot")
    if t == 1: k.cyl("y", 8, 8, 4.7, 0, 3.4, "wood", "body", 12).cyl("y", 8, 8, 4.9, .5, 1.1, "dark", sides=12).bolts("up", [(6, 3.4, 6), (10, 3.4, 10), (10, 3.4, 6), (6, 3.4, 10)], s=.9).box(6.8, 3.4, 7.4, 9.2, 3.7, 8.6, "label")
    if t == 2: k.box(3.2, 0, 3.2, 12.8, 3.7, 12.8, "body").box(3.8, 3.7, 3.8, 12.2, 4.1, 12.2, "alt").bolts("up", [(4.8, 4.1, 4.8), (11.2, 4.1, 4.8), (4.8, 4.1, 11.2), (11.2, 4.1, 11.2)], s=.8, h=.35).box(6, 4.1, 6.8, 10, 4.2, 9.2, dict(up="hazard"))
    if t == 3: k.box(3.4, 0, 3.4, 12.6, 2.7, 12.6, "alt").box(4.2, 2.7, 4.2, 11.8, 3, 11.8, "body").box(5, 3, 5, 11, 3.1, 5.3, dict(up="dead"), lit="glow").box(5, 3, 10.7, 11, 3.1, 11, dict(up="dead"), lit="glow")
    k.group("plug")                                                              # a heavy connector, screwed into whatever it meets
    k.box(3.2, 0, 0, 12.8, 4.6, 1.4, "dark" if t != 2 else "alt").box(3.8, .1, 1.4, 12.2, 4.1, 3.2, "body" if t != 1 else "case").bolts("south", [(3.7, .6, 1.4), (12.3, .6, 1.4), (3.7, 4.1, 1.4), (12.3, 4.1, 1.4)], s=.7, h=.5, mat="brass")
    for x, r, m in C: k.cyl("z", x, r + .3, r + .35, 2.6, 4.4, "rubber", sides=8)
    if t == 3: k.box(5, 4.6, .2, 11, 4.75, .8, dict(up="dead"), lit="glow")
    k.group("up")
    for x, r, m in C: k.cyl("y", x, 8, r, 1, 16, m, sides=8)
    k.box(4, 9, 5.6, 12, 10.6, 10.4, "tape" if t < 3 else "body")
    k.group("down")
    for x, r, m in C: k.cyl("y", x, 8, r, 0, 2, m, sides=8)
    k.box(4, 0, 5.4, 12, 1.4, 10.6, "dark"); k.group("still"); return k


def lamp(t):
    k = Kit(f"lamp_{t}", MAT[t])
    if t == 1:
        k.box(3.4, 0, 3.4, 12.6, 1.2, 12.6, "wood").cyl("y", 8, 8, 3.4, 1.2, 2.2, "body", sides=12).cyl("y", 8, 8, .8, 2.2, 6.4, "copper").cyl("y", 8, 8, 1.3, 3.4, 4.2, "brass").cyl("y", 8, 8, 3.6, 6.2, 7, "body", sides=12).cyl("y", 8, 8, 2.9, 7, 7.7, "copper", sides=12)
        k.cyl("y", 8, 8, 2.2, 7.7, 12.4, "dead", sides=12, lit="on").cyl("y", 8, 8, 1.5, 12.4, 13.2, "dead", sides=12, lit="on")
        for i in range(8): a = i * math.pi / 4; k.box(8 + 2.9 * math.cos(a) - .18, 7.6, 8 + 2.9 * math.sin(a) - .18, 8 + 2.9 * math.cos(a) + .18, 13.4, 8 + 2.9 * math.sin(a) + .18, "dark")
        k.cyl("y", 8, 8, 3.15, 9.9, 10.3, "dark", sides=16) if False else None; k.cyl("y", 8, 8, 3.3, 13.4, 14.1, "body", sides=12).cyl("y", 8, 8, 2, 14.1, 14.8, "body", sides=12).box(7.6, 14.8, 6.4, 8.4, 15.8, 7.2, "brass").box(7.6, 14.8, 8.8, 8.4, 15.8, 9.6, "brass").box(7.6, 15.4, 6.4, 8.4, 16, 9.6, "brass")
        k.tube([(8, 2.6, 10.4), (8, 2.6, 13), (8, .6, 13), (8, .6, 16)], .5, "cable")
    elif t == 2:
        k.box(2.6, 0, 2.6, 13.4, 2.6, 13.4, "body").box(3, .5, 2.4, 13, 2.1, 2.6, dict(north="hazard")).box(3, .5, 13.4, 13, 2.1, 13.6, dict(south="hazard")).box(2.4, .5, 3, 2.6, 2.1, 13, dict(west="hazard")).box(13.4, .5, 3, 13.6, 2.1, 13, dict(east="hazard")).bolts("up", [(x, 2.6, z) for x in (3.7, 12.3) for z in (3.7, 12.3)], s=1)
        k.cyl("y", 8, 8, 4.4, 2.6, 4, "alt", sides=16).cyl("y", 8, 8, 3.6, 4, 9.6, "dead", sides=16, lit="on").cyl("y", 8, 8, 2.8, 9.6, 10.6, "dead", sides=16, lit="on")
        for i in range(8): a = i * math.pi / 4 + .39; k.box(8 + 4.3 * math.cos(a) - .22, 4, 8 + 4.3 * math.sin(a) - .22, 8 + 4.3 * math.cos(a) + .22, 10.8, 8 + 4.3 * math.sin(a) + .22, "steel")
        for y in (6, 8.4): 
            for i in range(16): k.box(8 - .9, y, 8 - 4.55, 8 + .9, y + .35, 8 - 4.2, "steel", ("y", 22.5 * i, (8, 0, 8)))
        k.cyl("y", 8, 8, 4.6, 10.8, 11.8, "alt", sides=16).cyl("y", 8, 8, 3, 11.8, 12.4, "alt", sides=16)
    else:
        k.box(4.4, 0, 4.4, 11.6, 1, 11.6, "alt").box(5.4, 1, 5.4, 10.6, 1.5, 10.6, "body").cyl("y", 8, 8, 1.7, 1.5, 15, "dead", "alt", 12, lit="on").cyl("y", 8, 8, 2.2, 15, 16, "body", sides=12)
        for y in (4.4, 7.7, 11): k.cyl("y", 8, 8, 2.05, y, y + .5, "alt", sides=12)
        for x, z in ((5.9, 8), (10.1, 8)): k.box(x - .3, 1.5, z - .5, x + .3, 15.4, z + .5, "steel")
    return k


def keys(k, x0, x1, z0, z1, y, rows, cols, r=None, mat="key"):
    w, d = (x1 - x0) / cols, (z1 - z0) / rows
    for j in range(rows):
        if j == rows - 1: k.box(x0 + w * 2.6, y, z0 + .1, x1 - w * 3, y + .4, z0 + d - .12, mat, r or ()); continue
        for i in range(cols): k.box(x0 + i * w + .08, y, z1 - (j + 1) * d + .1, x0 + (i + 1) * w - .08, y + .42, z1 - j * d - .1, mat if (i * 7 + j * 3) % 17 else "red", r or ())


def computer(t):
    k = Kit(f"computer_{t}", MAT[t], 5)
    if t == 1:
        k.box(1, 0, 5.4, 15, 1.4, 16, "wood").box(1.6, 1.4, 6, 14.4, 13.2, 15.4, "case").box(1.2, 12.6, 5.6, 14.8, 13.8, 15.8, "body").box(1.2, 1.4, 5.6, 2.2, 12.8, 6.4, "body").box(13.8, 1.4, 5.6, 14.8, 12.8, 6.4, "body")
        k.box(2.6, 4.8, 4.6, 10.6, 12.2, 6.2, "dark").box(3.3, 5.5, 4.45, 9.9, 11.5, 4.7, dict(north="screen"), lit=None); k.box(2.4, 11.6, 4.2, 10.8, 12.4, 5, "body").box(2.4, 4.6, 4.2, 10.8, 5.4, 5, "body").box(2.4, 4.6, 4.2, 3.2, 12.4, 5, "body").box(10, 4.6, 4.2, 10.8, 12.4, 5, "body").bolts("north", [(2.8, 5, 4.2), (10.4, 5, 4.2), (2.8, 12, 4.2), (10.4, 12, 4.2)], s=.6, h=.25)
        k.cyl("z", 12.5, 11, 1.1, 5.2, 6, "brass", sides=12).box(11.6, 10.1, 5.1, 13.4, 11.9, 5.2, dict(north="dial"))
        for i in range(2): k.cyl("z", 11.9 + i * 1.3, 8.6, .55, 5, 6, "black").box(11.8 + i * 1.3, 8.6, 4.9, 12 + i * 1.3, 9.1, 5, "white")
        for i, c in enumerate(("green", "amber", "redlit")): k.cyl("z", 11.6 + i * .9, 7, .3, 5.5, 6, c, sides=6)
        k.box(3, 2, 5.7, 13, 4, 6, dict(north="vent", up="body", down="body", east="body", west="body")); k.box(11.4, 5, 5.7, 13.6, 6.2, 6, "label")
        for i in range(3): k.cyl("y", 4 + i * 2, 12, .75, 13.8, 14.4, "body").cyl("y", 4 + i * 2, 12, .6, 14.4, 16, "glow", sides=8)
        k.tube([(12, 13.8, 11), (12, 15, 11), (12, 15, 15), (14.8, 15, 15), (14.8, 2, 15)], .35, "copper", "brass"); k.tube([(13.6, 3, 15.2), (13.6, 3, 16)], .8, "cable")
        k.box(1.4, 0, .2, 14.6, 1, 5, "dark").box(1.2, .4, .1, 1.8, 1.4, 5, "body").box(14.2, .4, .1, 14.8, 1.4, 5, "body"); keys(k, 2, 14, .4, 4.7, 1, 4, 11)
    elif t == 2:
        k.box(.6, .4, 4.4, 15.4, 4.2, 15.6, "case").box(.8, 0, 5, 15.2, .4, 15, "black").box(.4, .4, 4, 15.6, 4.2, 4.5, "case").box(9, 2.6, 3.85, 14.6, 3.7, 4, "alt").box(9.4, 3, 3.75, 14.2, 3.25, 3.9, "black").box(13.4, 2.7, 3.7, 14.2, 2.95, 3.9, "case").box(9, 1, 3.85, 14.6, 2.1, 4, "alt").box(9.4, 1.4, 3.75, 14.2, 1.6, 3.9, "black")
        for i in range(8): k.box(1.6 + i * .7, 1, 3.95, 1.9 + i * .7, 3.6, 4.05, "alt")
        k.box(7.6, 2.9, 3.8, 8.3, 3.3, 4, "green").box(7.6, 2.1, 3.8, 8.3, 2.5, 4, "amber").box(7.5, .9, 3.75, 8.4, 1.6, 4, "alt")
        k.box(5, 4.2, 6.4, 11, 5, 12, "case").box(1.4, 5, 4.6, 14.6, 15.4, 8.4, "case").box(2.4, 5.6, 8.4, 13.6, 14.8, 11.6, "case").box(3.6, 6.4, 11.6, 12.4, 14, 14, "case")
        for i in range(6): k.box(4, 14.75, 8.8 + i * .5, 12, 14.95, 9.05 + i * .5, "black")
        k.box(2.2, 6.4, 4.3, 13.8, 14.6, 4.7, "alt").box(2.7, 6.9, 4.2, 13.3, 14.1, 4.4, dict(north="screen")).box(1.4, 14.5, 4, 14.6, 15.4, 4.8, "case").box(1.4, 5, 4, 14.6, 6.5, 4.8, "case").box(1.4, 6, 4, 2.4, 15, 4.8, "case").box(13.6, 6, 4, 14.6, 15, 4.8, "case").box(12.6, 5.5, 3.8, 13.2, 5.9, 4, "green")
        for i in range(3): k.cyl("z", 3 + i * 1.1, 5.7, .32, 3.7, 4, "alt", sides=6)
        k.box(.4, 0, .2, 11.6, .9, 3.6, "case"); keys(k, .8, 11.2, .5, 3.3, .9, 4, 12); k.box(12.6, 0, .6, 15, .2, 3.4, "rubber").box(13, .2, 1, 14.5, 1, 2.9, "case").box(13.1, 1, 2.1, 13.7, 1.12, 2.8, "key").box(13.8, 1, 2.1, 14.4, 1.12, 2.8, "key").tube([(13.8, .5, 2.9), (13.8, .5, 4)], .15, "case", sides=4)
        k.tube([(3, 3, 15.6), (3, 3, 16)], .8, "cable"); k.box(3, 15.4, 9, 7, 15.55, 13, "tape") if False else None
    else:
        k.box(3, 0, 6, 13, .8, 14, "alt").box(3.6, .8, 6.6, 12.4, 1.1, 13.4, "body").box(7, 1, 10, 9, 9, 11.2, "steel").box(6, 7, 9.2, 10, 11, 10.2, "alt").cyl("x", 8.6, 10.4, .7, 6.4, 9.6, "steel")
        k.box(-1, 4, 8.2, 17, 14.8, 9.2, dict(north="dark", south="body", east="steel", west="steel", up="steel", down="steel")).box(-.6, 4.5, 8.05, 16.6, 14.4, 8.25, dict(north="screen"))
        k.box(1, 5, 9.2, 15, 13.8, 9.5, "vent").box(1, 14.8, 8.4, 15, 15, 9, "alt").box(7.6, 15, 8.4, 8.4, 15.5, 9, "dark").cyl("z", 8, 15.25, .2, 8.2, 8.5, "glow", sides=4)
        k.box(.6, 0, .6, 15.4, .7, 5.2, "alt").box(.9, .7, .9, 15.1, .8, 4.9, "dark"); keys(k, 1.2, 9.6, 1.1, 4.7, .8, 4, 11); 
        for i in range(3): k.box(10.4 + i * 1.4, .8, 1.3, 10.7 + i * 1.4, .9, 4.5, "black").box(10.15 + i * 1.4, .8, 2 + i * .7, 10.95 + i * 1.4, 1.4, 2.6 + i * .7, "steel")
        k.box(.9, .3, .45, 15.1, .5, .6, dict(north="glow")).tube([(8, .5, 14), (8, .5, 16)], .5, "cable2")
    return k


def slab(t):
    """A ring slab on its own (once the ring's finished, GateRing draws it whole)."""
    k = Kit(f"slab_{t}", MAT[t])
    k.box(.3, .8, 2.4, 15.7, 15.2, 13.6, "body" if t != 3 else "body").box(0, 0, 1.8, 16, 1.6, 14.2, "alt").box(0, 14.4, 1.8, 16, 16, 14.2, "alt")
    for z, n, s in ((2.4, "north", -1), (13.6, "south", 1)):
        a, b = sorted((z, z + s * .8)); k.box(2, 3, a, 14, 13, b, "case" if t != 2 else "body"); f = z + s * .8
        k.bolts(n, [(x, y, f) for x in (3, 13) for y in (4, 12)], s=1.2, h=.5)
        if t == 1: a, b = sorted((f, f + s * .4)); k.box(5, 6, a, 11, 10, b, "alt").box(6, 7, a - .1, 10, 9, b + .1, {n: "label"})
        if t == 2: a, b = sorted((f, f + s * .3)); k.box(4.6, 6.4, a, 11.4, 9.6, b, {n: "hazard"} | {m: "alt" for m in ("up", "down", "east", "west")})
        if t == 3: a, b = sorted((f, f + s * .15)); k.box(2.4, 7.6, a, 13.6, 8.4, b, {n: "dead"}, lit="glow")
    for x in (0, 14.6): k.box(x, 1.6, 2, x + 1.4, 14.4, 14, "dark")
    k.tube([(0, 17, 5), (16, 17, 5)], .8, "cable") if False else None
    for z in (5, 8, 11): k.cyl("x", 15.4, z, .9, 0, 16, ("cable", "cable2", "copper")[(z // 3) % 3], sides=8) if t < 3 else k.box(0, 15.9, z - .6, 16, 16.2, z + .6, "steel")
    return k


def magnet(t):
    k = Kit(f"magnet_{t}", MAT[t]); m = "body" if t != 3 else "alt"
    k.box(.4, 0, .4, 15.6, 2.2, 15.6, m).box(.4, 13.8, .4, 15.6, 16, 15.6, m)
    if t == 1:
        k.cyl("y", 8, 8, 5, 2.2, 13.8, "dark", sides=16)
        for i in range(8): k.cyl("y", 8, 8, 6.4 + (.25 if i % 2 else 0), 2.5 + i * 1.4, 3.7 + i * 1.4, "wind", sides=16)
        for x, z in ((1.7, 1.7), (14.3, 1.7), (1.7, 14.3), (14.3, 14.3)): k.cyl("y", x, z, .7, 1, 15, "steel").bolt("up", x, 16, z, s=1.6, h=.6).cyl("y", x, z, 1.1, 2.2, 2.9, "brass").cyl("y", x, z, 1.1, 13.1, 13.8, "brass")
        k.box(4.6, 6, 0, 11.4, 10, 1.6, "wood").cyl("z", 6.2, 8, .6, -.6, .2, "brass").cyl("z", 9.8, 8, .6, -.6, .2, "brass").box(7.2, 6.6, -.1, 8.8, 9.4, .1, dict(north="dead"), lit="glow")
    elif t == 2:
        for z in (4.4, 11.6):
            for i in range(9): k.box(1.6 + .2 * (i % 2), 2.6 + i * 1.23, z - 3.2 + .2 * (i % 2), 14.4 - .2 * (i % 2), 3.7 + i * 1.23, z + 3.2 - .2 * (i % 2), "wind")
        k.box(2.4, 2.2, 7.6, 13.6, 13.8, 8.4, "dead", lit="glow")
        for x in (0, 14.4): 
            for z in (0, 14.4): k.box(x, 2.2, z, x + 1.6, 13.8, z + 1.6, "alt").bolt("up", x + .8, 16, z + .8, s=1.2)
        k.box(3, .5, .1, 13, 1.8, .4, dict(north="hazard")).box(3, 14.2, .1, 13, 15.4, .4, dict(north="label")).tube([(4, 13, .6), (4, 9, .6), (12, 9, .6), (12, 3, .6)], .5, "pipe")
    else:
        for i in range(5): k.box(0, 2.6 + i * 2.3, 0, 16, 3.9 + i * 2.3, 16, "body").box(.8, 3.9 + i * 2.3, .8, 15.2, 4.9 + i * 2.3, 15.2, "dead" if i < 4 else "dark", lit="glow")
        k.box(6, 2.2, -.3, 10, 13.8, .2, "steel").box(7.6, 3, -.45, 8.4, 13, -.25, dict(north="dead"), lit="glow")
        for x in (.8, 13.8): k.box(x, 15.6, 1.4, x + 1.4, 16.3, 14.6, "steel")
    return k


def core(t):
    k = Kit(f"core_{t}", MAT[t]); m = "body" if t != 3 else "alt"
    k.box(0, 0, 0, 16, 2.4, 16, m).box(0, 13.6, 0, 16, 16, 16, m).box(1.4, 2.4, 1.4, 14.6, 3.2, 14.6, "dark").box(1.4, 12.8, 1.4, 14.6, 13.6, 14.6, "dark")
    k.cyl("y", 8, 8, 3, 3.2, 12.8, "dead", sides=12, lit="glow")
    n = {1: 6, 2: 5, 3: 3}[t]
    for i in range(n): y = 4 + i * (8.2 / (n - .2)); k.cyl("y", 8, 8, 4.4, y, y + (.8 if t < 3 else .5), "wind" if t == 1 else "alt" if t == 2 else "steel", sides=16)
    for x in (1.4, 14.6):
        for z in (1.4, 14.6):
            if t == 1: k.cyl("y", x, z, .8, 2.4, 13.6, "copper").cyl("y", x, z, 1.2, 2.4, 3.6, "brass").cyl("y", x, z, 1.2, 12.4, 13.6, "brass")
            elif t == 2: [k.cyl("y", x, z, 1.25 if i % 2 else .9, 2.4 + i * 1.12, 3.52 + i * 1.12, "ceramic") for i in range(10)]
            else: k.box(x - 1, 2.4, z - 1, x + 1, 13.6, z + 1, "body")
            k.bolt("up", x + (.4 if x < 8 else -.4), 16, z + (.4 if z < 8 else -.4), s=1.7, h=.6)
    if t == 2: k.box(2, .5, -.2, 14, 1.9, 0, dict(north="hazard")).box(4, 14.1, -.2, 12, 15.6, 0, dict(north="label"))
    if t == 3: k.box(1, 1, -.15, 15, 1.4, 0, dict(north="dead"), lit="glow").box(1, 14.6, -.15, 15, 15, 0, dict(north="dead"), lit="glow")
    if t == 1: k.box(5, 14, -.3, 11, 15.6, 0, dict(north="label")).tube([(2.4, 8, 1.4), (2.4, 8, .6), (8, 8, .6), (8, 8, 4)], .45, "copper", "brass")
    k.cyl("y", 8, 8, 2, 16, 16.8, "brass" if t == 1 else "steel", sides=12); return k


PARTS = dict(tower=tower, frame=frame, foot=foot, ramp=ramp, conduit=conduit, lamp=lamp, computer=computer, slab=slab, magnet=magnet, core=core)


def make(a):
    n, t = a.rsplit("_", 1); k = PARTS[n](int(t))
    for b in k.b:
        if b.lit == "on": b.lit = "amber"
    return k.bake()


def job(a):
    k = make(a); n = a.rsplit("_", 1)[0]; g = dict(ramp=("low", "low_l"), conduit=("arm", "knot"), foot=("still", "ring")).get(n); q = k.quads(True, groups=g)
    if n == "ramp": q += k.quads(True, O=(0, 0, -16), groups=("high", "high_l"))
    if n == "conduit": q += k.quads(True, groups=("arm", "plug"), M=turn("y", -90), O=(16, 0, 0))
    if n == "frame": q += k.quads(True, O=(0, 16, 0))
    if n == "foot": q += k.quads(True, O=(20, 0, 0), groups=("still", "arm"))
    return draw(q, 420, 212, 24, H=420), f"{a} boxes {len(k.b)} faces {len(k.faces)} tex {k.size}"


if __name__ == "__main__":
    import sys
    from concurrent.futures import ProcessPoolExecutor
    with ProcessPoolExecutor(3) as ex: got = list(ex.map(job, sys.argv[2:] or [f"{n}_{t}" for n in PARTS for t in (1, 2, 3)]))
    for _, s in got: print(s)
    join([g[0] for g in got], 6, sys.argv[1])
