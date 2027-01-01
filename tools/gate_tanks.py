"""The RDD's generators and pumps: two blocks wide (x -16 to 16), front to the north."""
from gatebake import *
from gate_looks import MAT


def wheel(k, x, y, z0, z1, r, rim, spokes, mat, hub, n=12, ax="z"):
    """A spoked wheel, standing."""
    w = r * math.tan(math.pi / n)
    for i in range(n):
        a = 360 / n * i
        if ax == "z": k.box(x - w, y + r - rim, z0, x + w, y + r, z1, mat, ("z", a, (x, y, 0)))
        else: k.box(z0, y + r - rim, x - w, z1, y + r, x + w, mat, ("x", a, (0, y, x)))
    for i in range(spokes):
        a = 360 / spokes * i + 8; m = (z0 + z1) / 2
        if ax == "z": k.box(x - .45, y, m - .35, x + .45, y + r - rim + .1, m + .35, mat, ("z", a, (x, y, 0)))
        else: k.box(m - .35, y, x - .45, m + .35, y + r - rim + .1, x + .45, mat, ("x", a, (0, y, x)))
    k.cyl(ax, x if ax == "z" else y, y if ax == "z" else x, 1.2, z0 - .3, z1 + .3, hub)


def gauge(k, g, x, y, z, r, mat="brass"):
    """A round gauge facing north, with a needle GateMesh turns by how much is left."""
    k.group("still").cyl("z", x, y, r, z, z + 1.1, mat); k.box(x - r * .8, y - r * .8, z - .08, x + r * .8, y + r * .8, z, dict(north="dial"))
    k.group(g, pivot=(x, y, 0), axis="z").box(x - .14, y - .2, z - .2, x + .14, y + r * .62, z - .1, "needle"); k.group("still").cyl("z", x, y, .3, z - .26, z, "black", sides=4)


def generator1():
    k = Kit("generator_1", MAT[1])
    for z in (2.2, 11.4): k.box(-15.6, 0, z, 15.6, 1.7, z + 2.6, "wood")
    for x in (-14.5, -3, 6, 13): k.box(x - 1, 1.7, 1.6, x + 1, 2.3, 14.6, "dark").bolts("up", [(x, 2.3, 2.9), (x, 2.3, 13.3)])
    # the boiler: an oil drum on its side, with a fire door cut in it
    k.cyl("x", 8, 8.4, 5.3, 2.6, 15, "drum", "drum", 16)
    for x in (3, 7, 11, 14.2): k.cyl("x", 8, 8.4, 5.62, x, x + .6, "dark", sides=16)
    k.cyl("x", 8, 8.4, 4.3, 15, 15.4, "body", sides=12)
    for i in range(6): a = i * math.pi / 3; k.bolt("east", 15.4, 8 + 3.3 * math.cos(a), 8.4 + 3.3 * math.sin(a))
    for x in (5, 13): k.box(x - .8, 2.3, 4, x + .8, 4.6, 12.8, "dark")
    k.box(5, 3.6, 1.8, 11.4, 9.8, 5, "dark").box(5.9, 4.5, 1.6, 10.5, 8.7, 1.8, dict(north="dead"), lit="fire")
    for i in range(6): k.box(6.1 + i * .82, 4.3, .9, 6.5 + i * .82, 8.9, 1.5, "black")
    k.box(5.5, 8.7, .8, 10.9, 9.3, 1.7, "body").box(5.5, 3.9, .8, 10.9, 4.5, 1.7, "body").box(5.4, 3.9, .8, 6, 9.3, 1.7, "body").box(10.4, 3.9, .8, 11, 9.3, 1.7, "body").box(11, 5, 1, 11.7, 5.9, 2.2, "steel").box(11, 7.4, 1, 11.7, 8.3, 2.2, "steel").box(4.4, 6.2, .5, 6.2, 6.8, .9, "brass")
    k.bolts("north", [(5.75, 4.2, .8), (10.7, 4.2, .8), (5.75, 9, .8), (10.7, 9, .8)], s=.6, h=.25).box(5.6, 2.5, .8, 10.8, 3.4, 3.4, "alt")
    k.cyl("y", 12.6, 10, 1.6, 12, 15.4, "dark").cyl("y", 12.6, 10, 2, 15.1, 15.9, "body").cyl("y", 12.6, 10, 2.1, 12.6, 13.2, "body")
    k.cyl("y", 9, 8.4, .9, 13, 14.2, "brass").cyl("y", 9, 8.4, .5, 14.2, 15.3, "brass").box(6.4, 15, 8.1, 9.8, 15.5, 8.7, "brass").cyl("y", 6.8, 8.4, .6, 13.8, 15, "dark", sides=6)
    k.tube([(5.2, 12.8, 9.6), (5.2, 14.4, 9.6), (-.4, 14.4, 9.6), (-.4, 10, 11.2)], .62, "copper", "brass"); k.tube([(3.4, 12, 5.6), (3.4, 13, 4), (3.4, 13, 3.4)], .4, "copper", "brass")
    gauge(k, "needle", 3.4, 12.9, 2.3, 2)
    # the engine: a cylinder, its rod, and the flywheel
    k.box(-3.4, 2.3, 8.4, 2.4, 5.4, 13.8, "dark").cyl("x", 7.6, 11, 2.3, -2.6, 2.2, "case", "body", 12).cyl("x", 7.6, 11, 2.7, -3.1, -2.4, "steel", sides=12).cyl("x", 7.6, 11, 2.7, 1.7, 2.4, "steel", sides=12)
    for i in range(6): a = i * math.pi / 3 + .3; k.bolt("west", -3.1, 7.6 + 2.2 * math.cos(a), 11 + 2.2 * math.sin(a), s=.6)
    k.box(-1.6, 9.8, 9.6, 1, 11.2, 12.4, "alt")
    k.group("slide", axis="x", amp=1.5, speed=9).cyl("x", 7.6, 11, .55, -7.6, -2.6, "steel").box(-8.2, 6.7, 10, -7, 8.5, 12, "brass"); k.group("still")
    for y in (6.1, 8.7): k.box(-10, y, 10.2, -3.1, y + .4, 11.8, "steel")
    k.box(-10.4, 2.3, 9.8, -9.4, 9.4, 12.2, "dark").box(-7.4, 2.3, 4.4, -5.6, 6.8, 6.4, "dark").cyl("z", -6.5, 7.6, 1.3, 4.2, 6.6, "brass")
    k.group("spin", pivot=(-6.5, 7.6, 0), axis="z", speed=9); wheel(k, -6.5, 7.6, 1.6, 3.2, 5.4, 1.1, 6, "paint", "steel", 16); k.box(-8, 10.6, 1.3, -5, 12, 3.5, "body").cyl("z", -6.5, 7.6, .6, 3, 9.8, "steel").box(-7, 5.6, 9, -6, 8.2, 9.8, "steel"); k.group("still")
    # the dynamo, driven by a belt
    k.cyl("z", -13, 5, 2.7, 5, 12.6, "windv", "dark", 12).cyl("z", -13, 5, 3, 4.6, 5.8, "case", sides=12).cyl("z", -13, 5, 3, 11.8, 13, "case", sides=12).box(-15.4, 2.3, 5.4, -10.6, 3.2, 12.4, "dark").box(-14.2, 7.6, 7.4, -11.8, 9, 10.6, "wood")
    for x, m in ((-13.7, "cable2"), (-12.3, "cable")): k.cyl("y", x, 9, .45, 9, 10, "brass", sides=6); k.tube([(x, 9.8, 9), (x, 11.2, 9), (x, 11.2, 13.4), (x, 2.8, 13.4)], .32, m)
    k.group("spin2", pivot=(-13, 5, 0), axis="z", speed=27).cyl("z", -13, 5, 1.5, 1.8, 3.1, "steel", "body", 12).cyl("z", -13, 5, 1.8, 3.1, 3.4, "steel", sides=12).box(-13.3, 5, 1.6, -12.7, 6.3, 1.9, "red"); k.group("still").cyl("z", -13, 5, .5, 3, 4.8, "steel")
    ang = math.degrees(math.asin((5.4 - 1.5) / math.hypot(6.5, 2.6))); base = math.degrees(math.atan2(2.6, 6.5)); L = math.hypot(6.5, 2.6)
    for s in (1, -1):
        a = math.radians(base + s * ang + 90 * s); p = (-13 + 1.55 * math.cos(a), 5 + 1.55 * math.sin(a), 2.4); q = (-6.5 + 5.45 * math.cos(a), 7.6 + 5.45 * math.sin(a), 2.4); c = [(m + n) / 2 for m, n in zip(p, q)]; l = math.dist(p, q) / 2
        k.box(c[0] - l, c[1] - .16, 1.9, c[0] + l, c[1] + .16, 2.9, "rubber", ("z", base + s * ang, tuple(c)))
    k.box(11.9, 2.3, 13, 15.4, 5.6, 15.6, "wood").box(12.3, 5.6, 13.4, 15, 6.4, 15.2, "coal"); k.box(-2.6, 11.4, .0 + 9, -1.4, 12.8, 9.4, "label")
    return k


def generator2():
    k = Kit("generator_2", MAT[2])
    k.box(-16, 0, 1.4, 16, 1, 14.6, "dark").box(-15.6, 1, 2, 15.6, 3.2, 14, "body").box(-15, 1.2, 1.8, 15, 2.8, 2, dict(north="hazard")).box(-15, 1.2, 14, 15, 2.8, 14.2, dict(south="hazard"))
    for x in (-15, 15):
        for z in (2.4, 13.6): k.box(x - .7, 3.2, z - .4, x + .7, 4.4, z + .4, "steel")
    # engine block, head, covers, manifold
    k.box(-.4, 3.2, 5, 10, 8.6, 11.6, "paint").box(-.8, 3.2, 4.4, 10.4, 4, 12.2, "dark").box(0, 8.6, 5.4, 9.6, 10, 11.2, "body")
    for i in range(4):
        x = .5 + i * 2.35; k.box(x, 10, 6, x + 1.9, 11.4, 10.6, "case").box(x + .2, 11.4, 6.4, x + 1.7, 11.7, 10.2, "case").bolt("up", x + .95, 11.7, 7.2, s=.6).bolt("up", x + .95, 11.7, 9.4, s=.6)
        k.tube([(x + .9, 9.4, 5.4), (x + .9, 9.4, 3.9)], .55, "dark"); k.tube([(x + 1.4, 11, 10.6), (x + 1.4, 11, 12), (x + 1.4, 6.4, 12)], .2, "steel", sides=4); k.box(x + .1, 4.6, 4.7, x + 1.8, 7.6, 5, "alt").bolt("north", x + .95, 6.1, 4.7, s=.7)
    k.cyl("x", 9.4, 3.7, .85, .4, 10.4, "dark"); k.tube([(10.4, 9.4, 3.7), (11.2, 9.4, 3.7), (11.2, 13.9, 3.7), (11.2, 13.9, 8)], .75, "dark", "dark"); k.cyl("x", 13.9, 8.6, 1.75, -.6, 10.4, "steel", "alt", 12)
    for x in (.6, 4.8, 9): k.cyl("x", 13.9, 8.6, 1.95, x, x + .5, "alt", sides=12)
    k.box(9.8, 13.1, 7.9, 11.8, 14.7, 9.3, "dark").cyl("y", -1.5, 8.6, .8, 13.4, 16, "dark").cyl("x", 7.4, 13, 1.5, 1.4, 6.4, "case", "black", 12); k.tube([(4, 8.6, 13), (4, 9.4, 13), (4, 9.4, 11)], .5, "rubber")
    k.cyl("y", 8.6, 4.2, .75, 4, 7.4, "steel", "black").box(-.2, 5.2, 11.6, 1.2, 7.8, 12.8, "steel")
    # the radiator and its fan
    k.box(12.6, 3.2, 2.6, 15.4, 14, 13.6, "alt").box(12.4, 13.4, 2.4, 15.6, 14.6, 13.8, "body").cyl("y", 14, 8.1, .8, 14.6, 15.3, "brass")
    for i in range(17): k.box(15.4, 4.2 + i * .53, 3.4, 15.9, 4.45 + i * .53, 12.8, "steel")
    for i in range(9): k.box(12.8 + i * .28, 4, 2.3, 12.95 + i * .28, 13, 2.6, "steel")
    k.box(12.2, 4, 3.6, 12.6, 13, 12.6, dict(west="dark", up="body", down="body", north="body", south="body"))
    k.group("spin", pivot=(0, 8.5, 8.1), axis="x", speed=30)
    for i in range(6): k.box(11.3, 8.5, 7.2, 11.6, 12.6, 9, "red", [("y", 28, (11.45, 0, 8.1)), ("x", 60 * i, (0, 8.5, 8.1))])
    k.cyl("x", 8.5, 8.1, 1, 10.6, 12, "steel"); k.group("still")
    k.group("spin2", pivot=(0, 5.6, 5), axis="x", speed=30).cyl("x", 5.6, 5.4, 1.2, 10.4, 11, "steel", sides=12).box(11, 5.4, 4.4, 11.1, 5.8, 6.4, "red"); k.group("still"); k.box(10.5, 5.6, 6.2, 10.9, 8.4, 6.6, "rubber")
    # the alternator
    k.cyl("x", 7.4, 8.2, 4.4, -1.8, -.4, "paint", "paint", 16).cyl("x", 7.4, 8.2, 3.9, -8.6, -1.6, "body", "alt", 16)
    for i in range(8): k.cyl("x", 7.4, 8.2, 4.35, -7.9 + i * .78, -7.6 + i * .78, "alt", sides=16)
    k.box(-7.6, 11, 6.4, -3, 13, 10, "alt").box(-7.2, 11.3, 6.2, -3.4, 12.7, 6.4, dict(north="label")).box(-7, 3.2, 5.4, -3, 4.6, 11, "dark")
    for i in range(3): k.tube([(-7.4 - .1, 12, 7.2 + i), (-9.6, 12, 7.2 + i)], .35, ("cable", "cable2", "tape")[i])
    # the control cabinet
    k.box(-15.6, 3.2, 3, -9.4, 15, 13.4, "body").box(-15.9, 14.6, 2.7, -9.1, 15.3, 13.7, "alt").box(-15.2, 3.8, 2.7, -9.8, 14.2, 3, "case").box(-15.7, 5, 4.6, -15.55, 12, 12, dict(west="vent"))
    gauge(k, "needle", -13.9, 12.6, 2.5, 1.25, "black"); gauge(k, "needle2", -11.1, 12.6, 2.5, 1.25, "black")
    for i, c in enumerate(("green", "amber", "redlit")): k.cyl("z", -14.5 + i * 1.3, 10.4, .42, 2.3, 2.7, "dead", sides=6, lit=c)
    k.box(-11.3, 9.8, 2.6, -10.1, 11, 2.7, "tape").cyl("z", -10.7, 10.4, .5, 1.8, 2.6, "red")
    for i in range(4): k.box(-14.9 + i * 1.2, 8, 2.5, -14.3 + i * 1.2, 9.2, 2.7, "black").box(-14.75 + i * 1.2, 8.5, 2.1, -14.45 + i * 1.2, 9, 2.6, "steel")
    k.box(-14.8, 4.4, 2.5, -10.2, 7.2, 2.7, dict(north="vent", south=None) | {n: "alt" for n in ("east", "west", "up", "down")}).box(-10.2, 7.6, 2.3, -9.95, 9.4, 2.7, "steel").bolts("north", [(-15, 14, 2.7), (-10, 14, 2.7), (-15, 4, 2.7), (-10, 4, 2.7)], s=.5, h=.2)
    k.cyl("y", 12, 4, .9, 0, 0, "steel") if False else None; k.cyl("y", -8.4, 12.2, .9, 3.2, 4, "red"); k.tube([(-9.4, 4.4, 9), (-8.8, 4.4, 9), (-8.8, 3.4, 9)], .4, "cable")
    return k


def generator3():
    k = Kit("generator_3", MAT[3])
    k.box(-16, 0, 1, 16, 2.4, 15, "alt").box(-15.4, 2.4, 1.6, 15.4, 3, 14.4, "dark").box(-15, .9, .8, 15, 1.4, 1, dict(north="dead"), lit="glow").box(-15, .9, 15, 15, 1.4, 15.2, dict(south="dead"), lit="glow")
    # the core housing on the left, finned
    k.box(9, 3, 2, 15.6, 14.4, 14, "body").box(8.6, 13.6, 1.6, 16, 14.8, 14.4, "alt").box(9.4, 14.8, 3, 15.2, 15.2, 13, "vent")
    for i in range(10): k.box(9.6 + i * .6, 3.6, 14, 9.85 + i * .6, 13, 15, "steel")
    for i in range(12): k.box(15.6, 3.8 + i * .78, 3, 16, 4.1 + i * .78, 13, "steel")
    k.box(9.6, 4, 1.7, 15, 13, 2, "dark").box(10, 9.6, 1.55, 14.6, 12.4, 1.7, dict(north="dead"), lit="read").box(10, 8.6, 1.5, 14.6, 8.9, 1.7, dict(north="dead"), lit="glow")
    for i in range(3): k.box(10.1 + i * 1.6, 6.6, 1.4, 11.3 + i * 1.6, 7.8, 1.7, "key")
    k.box(10, 4.6, 1.5, 14.6, 5.8, 1.7, dict(north="label")); gauge(k, "needle", 0, 0, 0, 0) if False else None
    k.box(-15.6, 3, 2, -11.6, 14.4, 14, "body").box(-16, 13.6, 1.6, -11.2, 14.8, 14.4, "alt")
    for i in range(12): k.box(-16, 3.8 + i * .78, 3, -15.6, 4.1 + i * .78, 13, "steel")
    for y in (4.6, 7.2, 9.8): k.cyl("z", -13.6, y, 1, 1.2, 2, "steel", sides=12).cyl("z", -13.6, y, .65, .9, 1.3, "dead", sides=8, lit="glow")
    # rails, ribs, and the rotor between them
    for y, z in ((13.8, 2.6), (13.8, 12.4), (3, 2.6), (3, 12.4)): k.box(-11.6, y, z, 9, y + .9, z + 1, "steel")
    for i in range(5): x = -8.6 + i * 3.9; k.box(x, 3, 2.3, x + .7, 14.6, 2.9, "alt").box(x, 3, 13.1, x + .7, 14.6, 13.7, "alt").box(x, 14.3, 2.3, x + .7, 14.9, 13.7, "alt").bolt("north", x + .35, 13.2, 2.3, s=.6).bolt("north", x + .35, 4, 2.3, s=.6)
    for i in range(4): x = -6.6 + i * 3.9; k.cyl("x", 8.7, 8, 4.9, x, x + .5, "dead", "dark", 16, lit="glow")
    k.group("spin", pivot=(0, 8.7, 8), axis="x", speed=24).cyl("x", 8.7, 8, 1.5, -11.6, 9, "steel", sides=12)
    for i in range(5):
        x = -10 + i * 3.9; k.cyl("x", 8.7, 8, 2.1, x, x + 1.5, "copper", sides=12)
        for j in range(12): k.box(x + .55, 10.4, 7.35, x + .85, 13.3, 8.65, "copper", [("y", 32, (x + .7, 0, 8)), ("x", 30 * j + i * 9, (0, 8.7, 8))])
        k.cyl("x", 8.7, 8, 4.75, x + .6, x + .8, "alt", sides=16) if False else None
    k.group("still"); return k


def pump1():
    k = Kit("pump_1", MAT[1])
    for z in (2, 11.4): k.box(-15.6, 0, z, 15.6, 1.7, z + 2.6, "wood")
    # a barrel, hooped
    for i in range(18): k.box(6.6, 1.7, 1.75, 9.4 - .75, 14, 3, "wood", ("y", 20 * i, (7.8, 0, 8)))
    k.cyl("y", 7.8, 8, 5.4, 1.9, 13.2, "wood", "wood", 12)
    for y in (2.6, 6.6, 11.8): k.cyl("y", 7.8, 8, 6.62, y, y + .8, dict(north="dark", south="dark", up="dark", down="dark", east="dark", west="dark"), sides=18); k.box(7, y - .1, 1, 8.4, y + .9, 1.5, "body").bolt("north", 7.7, y + .4, 1, s=.6)
    k.box(3, 13.2, 7.1, 12.6, 13.9, 8.9, "wood").cyl("y", 10.4, 5.6, 1.2, 13.2, 14.4, "copper"); k.cyl("y", 5.2, 10.4, 1.4, 13.2, 15, "copper").cyl("y", 5.2, 10.4, 1.7, 14.8, 15.4, "brass")
    k.tube([(11.3, 3.6, 1.6), (11.3, 3.6, .7), (11.3, 11, .7), (11.3, 11, 1.8)], .45, "brass", "brass"); k.cyl("y", 11.3, .7, .34, 4.3, 10.3, "dead", sides=8, lit="water") if False else k.box(11, 4.4, .1, 11.6, 10.2, .3, dict(north="dead", east="dead", west="dead"), lit="water")
    # the pump: an iron column, a rocking beam and two rods
    k.box(-10.6, 1.7, 4, -1, 2.6, 12, "dark").bolts("up", [(-10, 2.6, 4.8), (-10, 2.6, 11.2), (-1.7, 2.6, 4.8), (-1.7, 2.6, 11.2)])
    for x in (-8.6, -3): k.cyl("y", x, 8, 1.75, 2.6, 8.2, "paint", sides=12).cyl("y", x, 8, 2.2, 7.6, 8.4, "body", sides=12).cyl("y", x, 8, 2.2, 2.6, 3.3, "body", sides=12).cyl("y", x, 8, .9, 8.4, 9, "brass")
    k.box(-6.5, 2.6, 6.9, -5.1, 12.6, 9.1, "dark").cyl("z", -5.8, 12.6, 1.1, 6.4, 9.6, "brass")
    k.group("rock", pivot=(-5.8, 12.6, 8), axis="z", amp=9, speed=9).box(-9.8, 12, 7.3, -1.8, 13.2, 8.7, "alt").box(-10.4, 11.6, 7, -9.2, 13.6, 9, "dark").box(-2.4, 11.6, 7, -1.2, 13.6, 9, "dark").box(-7, 11.5, 7.2, -4.6, 13.8, 8.8, "steel")
    k.group("slide", axis="y", amp=-.6, speed=9).cyl("y", -8.6, 8, .4, 7, 12, "steel"); k.group("slide2", axis="y", amp=.6, speed=9).cyl("y", -3, 8, .4, 7, 12, "steel"); k.group("still")
    # what drives it: a small motor and a crank wheel
    k.cyl("x", 5.4, 5.2, 2.2, -15.4, -11.8, "windv", "case", 12).box(-15, 1.7, 3.4, -12, 3.4, 7, "dark").cyl("x", 5.4, 5.2, 2.5, -15.6, -14.8, "case", sides=12).cyl("x", 5.4, 5.2, 2.5, -12.4, -11.6, "case", sides=12)
    k.group("spin", pivot=(0, 5.4, 5.2), axis="x", speed=9); wheel(k, 5.2, 5.4, -11.4, -10.7, 3.1, .7, 5, "steel", "brass", 12, "x"); k.group("still")
    k.tube([(-3, 5, 6.4), (-3, 5, 3), (3, 5, 3)], .7, "copper", "brass"); k.tube([(-8.6, 4.4, 9.6), (-8.6, 4.4, 13.4), (4.6, 4.4, 13.4)], .7, "copper", "brass"); k.tube([(-8.6, 8, 9.6), (-8.6, 8, 14), (-14, 8, 14), (-14, 1.8, 14)], .7, "copper", "brass")
    k.cyl("y", 0, 3, .4, 5.6, 6.6, "brass"); wheel(k, 0, 6.9, 2.4, 2.9, 1.4, .35, 4, "red", "brass", 8); gauge(k, "needle", -5.8, 6.2, 3.6, 1.9); k.cyl("z", -5.8, 6.2, .5, 4.6, 7, "copper"); k.box(-4.6, 9.4, 6.6, -7, 11, 6.9, dict(north="label"))
    return k


def pump2():
    k = Kit("pump_2", MAT[2])
    k.box(-16, 0, 1.4, 16, 1, 14.6, "dark").box(-15.6, 1, 2, 15.6, 2.4, 14, "body").box(-15, 1.1, 1.8, 15, 2.3, 2, dict(north="hazard")).box(-15, 1.1, 14, 15, 2.3, 14.2, dict(south="hazard"))
    # the reservoir
    k.cyl("y", 8.6, 8, 5.9, 2.4, 14, "steel", "body", 16).cyl("y", 8.6, 8, 6.4, 2.4, 3.2, "alt", sides=16).cyl("y", 8.6, 8, 6.4, 12.8, 13.4, "alt", sides=16).cyl("y", 8.6, 8, 6.4, 13.5, 14.2, "alt", sides=16).cyl("y", 8.6, 8, 1.6, 14.2, 15.4, "red")
    for i in range(12): a = i * math.pi / 6; k.bolt("up", 8.6 + 5.8 * math.cos(a), 14.2, 8 + 5.8 * math.sin(a), s=.7)
    k.box(7.6, 4, 1.3, 9.6, 12, 2.2, "alt").box(8.1, 4.6, 1.1, 9.1, 11.4, 1.3, dict(north="dead"), lit="water").bolts("north", [(7.85, 4.3, 1.3), (9.35, 4.3, 1.3), (7.85, 11.7, 1.3), (9.35, 11.7, 1.3)], s=.4, h=.2)
    for i in range(6): k.box(9.1, 5 + i * 1.1, 1.05, 9.5, 5.15 + i * 1.1, 1.3, "black")
    k.box(11.2, 6, 2.4, 13, 8, 3.6, "case").box(11.4, 6.3, 2.3, 12.8, 7.7, 2.4, dict(north="dead"), lit="read")
    # volute, motor, fan
    k.cyl("x", 6.4, 8, 4, -4.4, -1.6, "pipe", "pipe", 16).cyl("x", 6.4, 8, 2.4, -1.7, -.6, "pipe", "alt", 12).box(-4.3, 6.4, 8, -1.7, 12, 11.9, "pipe").box(-4.6, 11.6, 7.8, -1.4, 12.4, 12.2, "alt")
    for i in range(8): a = i * math.pi / 4; k.bolt("east", -1.6, 6.4 + 3.3 * math.cos(a), 8 + 3.3 * math.sin(a), s=.7)
    k.tube([(-3, 12.4, 10), (-3, 14.4, 10), (-10, 14.4, 10), (-10, 14.4, 13.4), (-10, 2, 13.4)], 1, "pipe", "pipe"); k.tube([(-.6, 6.4, 8), (2.8, 6.4, 8)], 1.2, "pipe"); k.cyl("x", 6.4, 8, 1.9, .4, 1, "alt", sides=12).cyl("x", 6.4, 8, 1.9, 1.05, 1.65, "alt", sides=12)
    k.cyl("x", 6.4, 8, 1, -5.8, -4.4, "steel").box(-6.2, 2.4, 5.6, -4.8, 4, 10.4, "dark").cyl("x", 6.4, 8, 3.2, -13.4, -5.8, "paint", "paint", 16)
    for i in range(12): k.box(-12.8, 9.4, 7.85, -6.6, 10.4, 8.15, "paint", ("x", 30 * i + 15, (0, 6.4, 8)))
    k.box(-11.4, 9, 6.4, -8, 11.4, 9.6, "alt").box(-11, 9.4, 6.2, -8.4, 11, 6.4, dict(north="label")); k.box(-12, 2.4, 5, -7, 3.8, 11, "dark")
    k.cyl("x", 6.4, 8, 3.6, -15.6, -13.4, dict(north="alt", south="alt", up="alt", down="alt", east="alt", west="dark"), "dark", 16)
    k.group("spin", pivot=(0, 6.4, 8), axis="x", speed=30)
    for i in range(7): k.box(-16.05, 6.4, 7.3, -15.8, 9.5, 8.7, "steel", [("y", 25, (-15.9, 0, 8)), ("x", 360 / 7 * i, (0, 6.4, 8))])
    k.cyl("x", 6.4, 8, .8, -16.2, -15.6, "red"); k.group("still")
    gauge(k, "needle", -8.4, 13, 4, 1.5, "black"); k.tube([(-8.4, 13, 5), (-8.4, 13, 9)], .3, "copper"); k.box(-6, 3, 2.3, -.6, 5.8, 3.2, "case")
    for i, c in enumerate(("green", "amber")): k.cyl("z", -5.2 + i * 1.3, 4.9, .4, 1.9, 2.3, "dead", sides=6, lit=c)
    k.cyl("z", -1.6, 4.4, .7, 1.7, 2.3, "red"); wheel(k, .7, 9.4, 7.7, 8.3, 1.7, .4, 4, "red", "brass", 10); k.cyl("y", .7, 8, .4, 7.4, 9, "brass"); return k


def pump3():
    k = Kit("pump_3", MAT[3])
    k.box(-16, 0, 1, 16, 2.4, 15, "alt").box(-15, .9, .8, 15, 1.4, 1, dict(north="dead"), lit="water").box(-15, .9, 15, 15, 1.4, 15.2, dict(south="dead"), lit="water").box(-15.6, 13.4, 1.6, 15.6, 14.8, 14.4, "body").box(-15, 14.8, 3, 15, 15.2, 13, "vent")
    for x in (-15.4, -5.4, 4.2, 14.4):
        for z in (2, 13): k.box(x, 2.4, z, x + 1, 13.4, z + 1, "steel")
    for j, x in enumerate((-10, 9.8)):                                                 # two columns of coolant, each with a screw turning in it
        k.cyl("y", x, 8, 4.4, 2.4, 3.4, "body", sides=16).cyl("y", x, 8, 4.4, 12.4, 13.4, "body", sides=16).cyl("y", x, 8, 1.3, 3.4, 12.4, "dead", sides=8, lit="water")
        for i in range(8): a = i * math.pi / 4 + .39; k.box(x + 3.7 * math.cos(a) - .2, 3.4, 8 + 3.7 * math.sin(a) - .2, x + 3.7 * math.cos(a) + .2, 12.4, 8 + 3.7 * math.sin(a) + .2, "steel")
        k.group("spin" if j == 0 else "spin2", pivot=(x, 0, 8), axis="y", speed=14 if j == 0 else -14)
        for i in range(15): k.box(x + .9, 3.7 + i * .57, 7.3, x + 3.3, 4 + i * .57, 8.7, "copper", ("y", i * 48, (x, 0, 8)))
        k.group("still")
    k.box(-4.4, 2.4, 2.6, 4.2, 13.4, 13.4, "dark").box(-3.9, 3, 2.2, 3.7, 12.8, 2.6, "case").box(-3.2, 9.4, 2, 3, 12.2, 2.2, dict(north="dead"), lit="read").box(-3.2, 8.4, 2, 3, 8.7, 2.2, dict(north="dead"), lit="water").box(-3.2, 3.6, 2, 3, 4.8, 2.2, dict(north="label"))
    for i in range(3): k.cyl("z", -2.2 + i * 2.1, 6.6, .75, 1.6, 2.2, "steel", sides=12).box(-2.3 + i * 2.1, 6.6, 1.5, -2.1 + i * 2.1, 7.3, 1.6, "white")
    for y in (5, 11): k.tube([(-6.6, y, 11), (-4.4, y, 11)], .8, "steel"); k.tube([(4.2, y, 11), (6.4, y, 11)], .8, "steel")
    k.tube([(-3, 6, 13.4), (-3, 6, 14.6), (3, 6, 14.6), (3, 6, 13.4)], .7, "steel", "alt"); return k


TANKS = {"generator_1": generator1, "generator_2": generator2, "generator_3": generator3, "pump_1": pump1, "pump_2": pump2, "pump_3": pump3}

def job(n):
    import time
    t = time.time(); k = TANKS[n]().bake(); return draw(k.quads(True), 620, 205, 22, H=400), f"{n} boxes {len(k.b)} faces {len(k.faces)} tex {k.size} {time.time() - t:.0f}s"


if __name__ == "__main__":
    import sys
    from concurrent.futures import ProcessPoolExecutor
    with ProcessPoolExecutor(3) as ex: got = list(ex.map(job, sys.argv[2:] or TANKS))
    for _, s in got: print(s)
    join([g[0] for g in got], 2, sys.argv[1])
