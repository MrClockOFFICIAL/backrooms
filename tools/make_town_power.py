#!/usr/bin/env python3
"""The generator under the clock town's Base [BRIEF 31 Dec: "the generator room should have a new looking generator"]: a coal-fired set in army
green and brass, two blocks wide, front to the north. A boiler with a fire door; two standing pistons on a crank; a great brass cog that drives a
small one and the dynamo; a governor whose balls go round; a clock's face to say how much power there is. (The kit is gatebake.py, as for the RDD.)

    python3 tools/make_town_power.py [--look FILE]
"""
import os, sys
os.chdir(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")); sys.path.insert(0, "tools")
import json
import modelkit as K
from gatebake import *
from gate_looks import MAT
from gate_tanks import gauge, wheel

N = "town_generator"
OLIVE = metal((88, 98, 66), (124, 78, 44), .2, .16, wear=.45)
ARMY = MAT[2] | dict(body=OLIVE, paint=metal((112, 122, 84), (124, 78, 44), .12, .14, wear=.4), alt=metal((66, 74, 52), (110, 70, 42), .22, wear=.4), dark=metal((46, 48, 46), wear=.4), brass=metal((198, 150, 64), (92, 120, 92), .1, .1, wear=.55),
                     bronze=metal((142, 98, 48), (84, 112, 92), .16, .1, wear=.45), hazard=hazard((206, 164, 52), (40, 40, 38), .34), dial=dial((232, 224, 200), (30, 26, 22), (170, 40, 28)),
                     coal=metal((30, 30, 33), streak=0, blot=.4, wear=.5))


def cog(k, x, y, z0, z1, r, teeth, mat, hub, spokes=6, rim=1.0, off=0):
    """A spoked cog, standing, facing north."""
    wheel(k, x, y, z0, z1, r, rim, spokes, mat, hub, 16)
    w = r * math.pi / teeth * .5
    for i in range(teeth): k.box(x - w, y + r - .15, z0 + .1, x + w, y + r + .85, z1 - .1, mat, ("z", 360 / teeth * i + off, (x, y, 0)))


def generator():
    k = Kit(N, ARMY)
    # the bed: two girders and a chequered plate
    for z in (1.6, 12.4): k.box(-16, 0, z, 16, 1.6, z + 2, "dark")
    k.box(-15.6, 1.6, 1.4, 15.6, 2.4, 14.6, "tread").box(-15.6, 1.5, 1.2, 15.6, 2.3, 1.4, dict(north="hazard")).box(-15.6, 1.5, 14.6, 15.6, 2.3, 14.8, dict(south="hazard"))
    for x in (-15, 15): k.bolts("up", [(x, 2.4, 2.4), (x, 2.4, 13.6)])
    # the boiler, lying down, banded with brass
    k.cyl("x", 8.6, 8.8, 5.4, 1.2, 15, "body", "paint", 18)
    for x in (1.6, 6.3, 11, 14.2): k.cyl("x", 8.6, 8.8, 5.75, x, x + .7, "brass", sides=18)
    k.cyl("x", 8.6, 8.8, 4.4, 15, 15.5, "alt", sides=14).cyl("x", 8.6, 8.8, 1.3, 15.5, 16, "brass", sides=10)
    for i in range(8): a = i * math.pi / 4; k.bolt("east", 15.5, 8.6 + 3.5 * math.cos(a), 8.8 + 3.5 * math.sin(a))
    for x in (3.6, 12.6): k.box(x - .9, 2.4, 4, x + .9, 4.8, 13.4, "dark")
    # the fire door
    k.box(3.6, 3.4, 1.9, 11, 10.4, 5.4, "alt").box(4.7, 4.5, 1.7, 9.9, 9.1, 1.9, dict(north="dead"), lit="fire")
    for i in range(6): k.box(4.9 + i * .9, 4.3, 1.1, 5.35 + i * .9, 9.3, 1.6, "black")
    for b in ((4.1, 9, 10.5, 9.8), (4.1, 3.8, 10.5, 4.6), (4.1, 3.8, 4.9, 9.8), (9.7, 3.8, 10.5, 9.8)): k.box(b[0], b[1], .9, b[2], b[3], 1.9, "brass")
    k.bolts("north", [(4.5, 4.2, .9), (10.1, 4.2, .9), (4.5, 9.4, .9), (10.1, 9.4, .9)], s=.6, h=.25).box(10.5, 5, 1, 11.2, 5.9, 2.4, "steel").box(10.5, 7.7, 1, 11.2, 8.6, 2.4, "steel").box(3.5, 6.2, .5, 4.4, 7.3, 1, "steel")
    k.box(4.2, 2.5, .6, 10.4, 3.4, 3.6, "alt").box(12, 2.4, 1.7, 15.4, 5.4, 4.8, "alt").box(12.4, 5.4, 2.1, 15, 6.2, 4.4, "coal").box(12.6, 3, 1.55, 14.8, 4.9, 1.7, dict(north="hazard"))
    # the chimney, over the back of the boiler
    k.cyl("y", 12.4, 10, 1.9, 12.6, 26.4, "dark", sides=10).cyl("y", 12.4, 10, 2.5, 13.2, 14.4, "brass", sides=10).cyl("y", 12.4, 10, 2.2, 19.4, 20.2, "brass", sides=10).cyl("y", 12.4, 10, 2.6, 25.4, 26.8, "brass", "black", 10)
    # the dome, its safety valve, the pipe to the engine
    k.cyl("y", 5, 8.8, 2, 13.6, 16.2, "brass", sides=12).cyl("y", 5, 8.8, 1.3, 16.2, 17, "brass", sides=12).cyl("y", 5, 8.8, .45, 17, 18.4, "steel", sides=6)
    k.tube([(5, 15.2, 10.6), (5, 15.2, 12.6), (-2.6, 15.2, 12.6), (-2.6, 13.6, 12.6), (-2.6, 13.6, 10.4)], .7, "bronze", "brass"); k.tube([(-2.6, 15.2, 12.6), (-6.2, 15.2, 12.6), (-6.2, 13.6, 12.6), (-6.2, 13.6, 10.4)], .7, "bronze", "brass")
    # the clock that says how much
    k.box(7.6, 13.6, 5, 9.2, 15.4, 6.4, "alt"); gauge(k, "needle", 8.4, 17.2, 4.6, 2.9); k.cyl("z", 8.4, 17.2, 3.3, 5, 6.2, "bronze", "alt", 16)
    # two cylinders, standing on their columns; the rods run down to a crank
    for i, x in enumerate((-2.6, -6.2)):
        k.cyl("y", x, 9.6, 1.55, 10.4, 15, "paint", "brass", 12).cyl("y", x, 9.6, 1.85, 10, 10.8, "brass", sides=12).cyl("y", x, 9.6, 1.85, 14.4, 15.2, "brass", sides=12).cyl("y", x, 9.6, .5, 15.2, 16, "steel", sides=6)
        for z in (7.6, 11.1): k.box(x - .45, 2.4, z, x + .45, 10, z + .5, "alt")
        k.group("slide" if i == 0 else "slide2", axis="y", amp=1.3, speed=8 if i == 0 else -8).cyl("y", x, 9.6, .45, 5.6, 10.4, "steel", sides=6).box(x - .9, 5, 8.6, x + .9, 6.2, 10.6, "bronze"); k.group("still")
    k.cyl("x", 3.6, 9.6, .7, -9, 0, "steel", sides=8)
    for x in (-8.6, -4.8, -.6): k.box(x - .5, 2.4, 8.4, x + .5, 4.8, 10.8, "dark")
    # the great cog in front, and the little one it drives
    gx, gy = -5.4, 8.4
    k.box(gx - .9, 2.4, 5.4, gx + .9, 9.6, 6.6, "alt").bolts("north", [(gx - .5, 3.2, 5.4), (gx + .5, 3.2, 5.4)], s=.5)
    k.group("spin", pivot=(gx, gy, 0), axis="z", speed=4); cog(k, gx, gy, 2.6, 4.2, 5, 24, "brass", "bronze"); k.cyl("z", gx, gy, .6, 2, 5.8, "steel", sides=8); k.group("still")
    sx, sy = -12.75, 6.45
    k.group("spin2", pivot=(sx, sy, 0), axis="z", speed=-12); cog(k, sx, sy, 2.7, 4.1, 1.75, 8, "bronze", "steel", 4, .8, 11); k.cyl("z", sx, sy, .5, 2.2, 6.2, "steel", sides=6); k.group("still")
    # the dynamo behind the little cog, with its windings showing
    k.cyl("z", sx, sy, 3, 6, 7.2, "paint", "paint", 14).cyl("z", sx, sy, 2.5, 7.2, 12.4, "windv", sides=14).cyl("z", sx, sy, 3, 12.4, 13.6, "paint", "paint", 14).box(sx - 2.4, 2.4, 6.4, sx + 2.4, 3.8, 13.2, "dark")
    for i in range(6): a = i * math.pi / 3; k.bolt("north", sx + 2.4 * math.cos(a), sy + 2.4 * math.sin(a), 6, s=.6)
    # the switch box over it, and what goes to the breakers
    k.box(-15.6, 10.2, 6.6, -10, 15.4, 12.6, "body").box(-15.8, 15.4, 6.4, -9.8, 16, 12.8, "alt").box(-15.1, 10.7, 6.4, -10.5, 14.9, 6.6, "paint").box(-14.9, 13, 6.25, -10.7, 14.7, 6.4, dict(north="vent"))
    for i, c in enumerate(("green", "amber", "redlit")): k.cyl("z", -14.2 + i * 1.4, 11.9, .45, 5.9, 6.4, "dead", sides=6, lit=c)
    k.box(-14.4, 9.2, 8, -13.4, 10.3, 9, "dark").box(-12, 9.2, 8, -11, 10.3, 9, "dark")
    for i, c in enumerate(("cable", "cable2", "tape")): k.tube([(-10, 14 - i * 1.1, 11.6), (-9.2, 14 - i * 1.1, 11.6), (-9.2, 14 - i * 1.1, 14), (-9.2, 2.8, 14)] if i == 0 else [(-10, 14 - i * 1.1, 11.6 - i * .9), (-9.2 + i * .7, 14 - i * 1.1, 11.6 - i * .9), (-9.2 + i * .7, 14 - i * 1.1, 14), (-9.2 + i * .7, 2.8, 14)], .33, c)
    # the governor
    k.cyl("y", 1, 5.6, .9, 2.4, 9.6, "alt", sides=8).cyl("y", 1, 5.6, 1.2, 9.4, 10.2, "brass", sides=8)
    k.group("spin3", pivot=(1, 0, 5.6), axis="y", speed=16).cyl("y", 1, 5.6, .35, 10, 15.6, "steel", sides=6).cyl("y", 1, 5.6, .7, 15.2, 16.1, "brass", sides=8)
    for s in (-1, 1): k.box(.8, 11.9, 5.4, 1.2, 15.4, 5.8, "steel", ("z", 38 * s, (1, 15.4, 5.6))).box(1 + s * 2.1 - .75, 11.7, 4.85, 1 + s * 2.1 + .75, 13.2, 6.35, "brass").box(min(1, 1 + s * 2), 11.2, 5.45, max(1, 1 + s * 2), 11.5, 5.75, "steel", ("z", 22 * s, (1, 11.2, 5.6)))
    k.group("still"); return k


def main():
    k = generator().bake()
    if "--look" in sys.argv:
        a = [draw(k.quads(on), size=900, yaw=y, pitch=p) for on, y, p in ((True, 205, 18), (False, 155, 24), (True, 180, 4), (False, 20, 24))]
        W = max(i.width for i in a); H = max(i.height for i in a); s = Image.new("RGB", (2 * W, 2 * H))
        for i, im in enumerate(a): s.paste(im, (i % 2 * W, i // 2 * H))
        return s.save(sys.argv[sys.argv.index("--look") + 1])
    import make_gate as G
    k.save_texture(); v = {}
    for m, cell in (("true", (0, 0, 0)), ("false", (-1, 0, 0))):
        for on in (False, True): v |= G.face(k.json_model(f"{N}_{'a' if m == 'true' else 'b'}{'_on' if on else ''}", on, ("still",), cell, lo=(-1, 0, 0)), f",lit={str(on).lower()},main={m}")
    i = k.json_model(f"{N}_item", True, None, scale=.56, about=(0, 0, 8), move=(8, 0, 0), display=K.scaled_display(.92), simple=True); k.mesh([g for g in k.info if g != "still"])
    G.w(R + f"blockstates/{N}.json", {"variants": v}); G.w(R + f"items/{N}.json", {"model": {"type": "minecraft:model", "model": i}})
    p = R + "lang/en_us.json"; lang = json.load(open(p)); lang[f"block.backrooms.{N}"] = "Base Generator"; json.dump(lang, open(p, "w"), indent=1, ensure_ascii=False)
    print("the Base's generator done")


if __name__ == "__main__": main()
