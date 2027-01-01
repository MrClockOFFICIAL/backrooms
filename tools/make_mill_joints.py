"""Joints for the mill's pipes and rails: a half pipe to each side with a fitting at its end and a knuckle in the middle (so a pipe can bend, tee off, and
end in a wall, the floor or the ceiling); the ends of the slanting spouts; and handrails whose ends meet round every corner of a stair, or loop back on
themselves. Run after make_mill_objects.py."""
import json, sys, os
sys.path.insert(0, os.path.dirname(__file__))
import make_mill_objects as O
from make_mill_objects import B, C, rod, bent, put, w, R, ring

TURN = (("north", 0, 0), ("east", 0, 90), ("south", 0, 180), ("west", 0, 270), ("up", 270, 0), ("down", 90, 0))
SIDES = [t[0] for t in TURN]
def use(m, x=0, y=0): return {"model": "backrooms:block/" + m, **({"x": x} if x else {}), **({"y": y} if y else {})}


def arm(t, r):
    n = 16 if r > 1.6 else 8
    return C("z", 8, 8, r, t, .9, 8, n, ends="") + C("z", 8, 8, r + min(1.1, .5 + r * .2), t, .02, 1, n) + C("z", 8, 8, r + .3, "iron", 1, 1.5, n)


def core(t, r):
    """The knuckle of a fitting: round whichever way you look at it."""
    k = r + .35; h = r * .72; n = 16 if r > 1.6 else 8
    return [q for ax in "xyz" for q in C(ax, 8, 8, k, t, 8 - h, 8 + h, n)]


def square_arm(): return [B(3.2, 3.2, 1, 12.8, 12.8, 8, "galv", "ns"), B(2.6, 2.6, .02, 13.4, 13.4, 1, "galv")] + O.bolts("s", [(3.4, 3.2), (8, 3.2), (12.6, 3.2), (3.4, 12.8), (8, 12.8), (12.6, 12.8)], 1, "dark", .3)
def square_core(): return [B(2.9, 2.9, 2.9, 13.1, 13.1, 13.1, "galv")]


def joints(name, base, straight, a, c):
    """The block's picture: as it was where nothing is joined, else an arm for each side it goes to."""
    put(f"mill/{base}_arm", a); put(f"mill/{base}_core", c); none = {s: "false" for s in SIDES}
    parts = [{"when": {"axis": ax, **none}, "apply": straight[ax]} for ax in "xyz"] + [{"when": {s: "true"}, "apply": use(f"mill/{base}_arm", x, y)} for s, x, y in TURN]
    w(R + f"blockstates/{name}.json", {"multipart": parts + [{"when": {"OR": [{s: "true"} for s in SIDES]}, "apply": use(f"mill/{base}_core")}]})


def pipes():
    for n, t, r in (("spout_pipe", "p_spout", 2.4),):
        for ax in "xyz":
            for k in range(3): put(f"mill/{n}_{ax}{k or ''}", O.round_pipe(ax, t, r, k))
        w(R + f"items/mill_{n}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/mill/{n}_y"}})
    for n, t, r in (("teal_pipe", "p_teal", 1.8), ("green_pipe", "p_green", 1.4), ("cream_pipe", "p_cream", 2.2), ("black_pipe", "p_black", 1.5), ("ribbed_tube", "ribs", 3.6), ("white_duct", "p_white", 5), ("spout_pipe", "p_spout", 2.4)):
        joints("mill_" + n, n, {ax: [{**use(f"mill/{n}_{ax}"), "weight": 4}] + [use(f"mill/{n}_{ax}{k}") for k in (1, 2)] for ax in "xyz"}, arm(t, r), core(t, r))
    lie = lambda m: {"y": use(m), "x": use(m, 90, 90), "z": use(m, 90)}
    joints("rusted_pipe", "rusted_pipe", lie("rusted_pipe"), arm("rust", 2.2), core("rust", 2.2))
    joints("fisher_mill_duct", "duct", lie("fisher_mill_duct"), square_arm(), square_core())


def slopes():
    """A slanting spout in halves, low in front (north) and high at the back; where it ends, the half bends down (or up), left, right, or straight into the wall."""
    p = lambda k: (8, 16 * k, 16 * k)
    for n, t, r, band in (("spout", "p_spout", 2.4, True), ("cream_spout", "p_cream", 2, False), ("sloping_duct", "p_white", 5, False)):
        s = 16 if r > 2 else 8; low = rod(p(-.04), p(.5), r, t, s) + rod(p(.1), p(.22), r + .3, "p_band" if band else t, s, "ab"); high = rod(p(.5), p(1.04), r, t, s) + rod(p(.72), p(.84), r + .3, "p_band" if band else "iron", s, "ab")
        put(f"mill/{n}_low0", low); put(f"mill/{n}_high0", high); put(f"mill/{n}_arm", arm(t, r)); put(f"mill/{n}_core", core(t, r)); parts = []
        for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
            for k, m in (("foot", "low0"), ("head", "high0")): parts.append({"when": {"facing": f, k: "0"}, "apply": use(f"mill/{n}_{m}", 0, y)})
            for k, m in (("foot", "low0"), ("head", "high0")):
                for v, (dx, dy) in {1: (90 if k == "foot" else 270, 0), 2: (0, 270), 3: (0, 90), 4: (0, 0 if k == "foot" else 180)}.items():
                    parts.append({"when": {"facing": f, k: str(v)}, "apply": use(f"mill/{n}_arm", dx, 0 if dx else (y + dy) % 360)})
        parts.append({"when": {"OR": [{"foot": "1|2|3|4"}, {"head": "1|2|3|4"}]}, "apply": use(f"mill/{n}_core")})
        w(R + f"blockstates/mill_{n}.json", {"multipart": parts})


def ceiling_ends():
    """The last length of the pipes under a ceiling, turning up into it: a at the front (north), b at the back."""
    for side, z0, z1, m in (("a", 16, 8, 1), ("b", 0, 8, -1)):
        e = [B(1.4, 12.2, 8 + m * 4 - .6, 14.6, 12.7, 8 + m * 4 + .6, "galv")]
        for k, (x, y, r, t) in enumerate(((3.2, 13.3, .6, "conduit"), (4.8, 13.2, .5, "conduit"), (6.2, 13.3, .6, "conduit"), (8.8, 13.6, 1.2, "p_black"), (12.6, 13.2, .5, "conduit"))):
            z = z1 - m * (k % 3) * 1.1; e += bent([(x, y, z0), (x, y, z + m * 1.1), (x, y + .5, z + m * .3), (x, y + 1.1, z), (x, 16, z)], r, t) + C("y", x, z, r + .5, "iron", 15.5, 15.98)
        e += bent([(10.8, 12.4, z0), (10.8, 12, z1 + m * 4), (10.8, 12.8, z1 + m), (10.8, 16, z1)], .28, "rubber", 4) + C("y", 10.8, z1, .7, "iron", 15.6, 15.98); put(f"mill/fix_conduit_end_{side}", e)
        e = bent([(8, 12.4, z0), (8, 12.4, z1 + m * 1.6), (8, 13.1, z1 + m * .4), (8, 14.4, z1), (8, 16, z1)], 1.9, "p_main", 16) + C("z", 8, 12.4, 2.4, "p_main", *sorted((z1 + m * 3, z1 + m * 5)), 16) + C("y", 8, z1, 3, "p_main", 15.2, 15.98, 16)
        put(f"mill/fix_red_main_end_{side}", e)
    q = R + "blockstates/mill_fixture.json"; d = json.load(open(q))
    for k, n in ((17, "conduit_end_a"), (18, "conduit_end_b"), (19, "red_main_end_a"), (20, "red_main_end_b")):
        for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)): d["variants"][f"facing={f},kind={k}"] = use("mill/fix_" + n, 0, y)
    w(q, d)


# ------------------------------------------------------------------ rails: the way up is north; the top rail is at 15 over the step, the lower at 8
HI, LO, RH, RL = 15, 8, .9, .7
def ball(x, y, z, r): return [q for ax in "xyz" for q in C(ax, *{"x": (y, z), "y": (x, z), "z": (x, y)}[ax], r * 1.22, "yellow", *{"x": (x - r * .7, x + r * .7), "y": (y - r * .7, y + r * .7), "z": (z - r * .7, z + r * .7)}[ax])]
def up(x, z, a, b, r=RH): return C("y", x, z, r, "yellow", a, b)


def rails():
    for side, x in (("left", 2), ("right", 14)):
        n = lambda k: f"mill/rail_{side}_{k}"
        put(n("post"), up(x, 8, .4, 15, .8) + [B(x - 1.5, 0, 6.5, x + 1.5, .5, 9.5, "yellow", "d")] + O.bolts("u", [(x - 1, 7), (x + 1, 7), (x - 1, 9), (x + 1, 9)], .5, "dark", .25) + ball(x, HI, 8, RH) + ball(x, LO, 8, RL))
        slope = lambda z0, z1: [q for y, r in ((HI, RH), (LO, RL)) for q in rod((x, y + 8 - z0, z0), (x, y + 8 - z1, z1), r, "yellow")]
        level = lambda z0, z1: [q for y, r in ((HI, RH), (LO, RL)) for q in C("z", x, y, r, "yellow", z0, z1, ends="")]
        foot = lambda z: [B(x - 1.5, 0, z - 1.5, x + 1.5, .5, z + 1.5, "yellow", "d")]
        kink = slope(18, 8) + ball(x, 5, 18, RH) + ball(x, -2, 18, RL)                                  # the corner posts stand 2 in from the landing's edge, on the landing
        put(n("low0"), slope(16.3, 8)); put(n("low1"), kink + up(x, 18, -2, 5)); put(n("low2"), kink + up(x, 18, -15.9, 5)); put(n("low3"), slope(14, 8) + ball(x, 9, 14, RH) + ball(x, 2, 14, RL) + up(x, 14, 2, 9))
        put(n("high0"), slope(8, -.3)); put(n("high1"), level(-2, 8)); put(n("high2"), slope(8, -2) + ball(x, 25, -2, RH) + ball(x, 18, -2, RL) + up(x, -2, 18, 25))
        put(n("high3"), up(x, 8, 8, 15)); put(n("high4"), level(-2, 8) + ball(x, HI, -2, RH) + ball(x, LO, -2, RL) + up(x, -2, .4, 16) + foot(-2))
    parts = []
    for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for side, right in (("left", "false"), ("right", "true")):
            at = {"facing": f, "right": right}; parts.append({"when": at, "apply": use(f"mill/rail_{side}_post", 0, y)})
            parts += [{"when": {**at, "low": str(k)}, "apply": use(f"mill/rail_{side}_low{k}", 0, y)} for k in range(4)] + [{"when": {**at, "top": "false", "high": str(k)}, "apply": use(f"mill/rail_{side}_high{k}", 0, y)} for k in range(5)]
    w(R + "blockstates/fisher_mill_stair_rail.json", {"multipart": parts})

    # round an opening: the opening is to the north, the rail on the blocks 2 in from their edge. Ends: 0 runs on, 1 meets a stair's rail at a corner post, 2 loops back, 3 meets the rail across it; 4 and 5 are the two halves of a corner
    bars = lambda x0, x1: [q for y, r in ((HI, RH), (LO, RL)) for q in C("x", y, 2, r, "yellow", x0, x1, ends="")]
    base = lambda x: [B(x - 1.6, 0, .4, x + 1.6, .5, 3.6, "yellow", "d")]; knees = lambda x: ball(x, HI, 2, RH) + ball(x, LO, 2, RL)
    put("mill/guard_post", up(8, 2, .4, 15, .8) + base(8) + O.bolts("u", [(7, 1), (9, 1), (7, 3), (9, 3)], .5, "dark", .25) + knees(8))
    for s, e, m in (("left", 0, -1), ("right", 16, 1)):
        o, i = e + 2 * m, e - 2 * m
        put(f"mill/guard_{s}0", bars(*sorted((e, 8)))); put(f"mill/guard_{s}1", bars(*sorted((o, 8))) + up(o, 2, .4, 16) + base(o) + knees(o))
        put(f"mill/guard_{s}2", bars(*sorted((i, 8))) + up(i, 2, LO, HI, .8) + knees(i)); put(f"mill/guard_{s}3", bars(*sorted((o, 8))) + knees(o))
        put(f"mill/guard_{s}4", bars(*sorted((i, 8)))); put(f"mill/guard_{s}5", bars(*sorted((i, 8))) + up(i, 2, .4, 15) + base(i) + knees(i))
    parts = []
    for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        parts.append({"when": {"facing": f}, "apply": use("mill/guard_post", 0, y)})
        parts += [{"when": {"facing": f, "left": str(k)}, "apply": use(f"mill/guard_left{k}", 0, y)} for k in range(4)]
        parts += [{"when": {"facing": f, "corner": "false", "right": str(k)}, "apply": use(f"mill/guard_right{k}", 0, y)} for k in range(4)]
        # a corner: a second rail on the clockwise side, a post where the two meet
        on = {"facing": f, "corner": "true"}; z = (y + 90) % 360
        parts += [{"when": on, "apply": use("mill/guard_right5", 0, y)}, {"when": on, "apply": use("mill/guard_post", 0, z)}, {"when": on, "apply": use("mill/guard_left4", 0, z)}] + [{"when": {**on, "right": str(k)}, "apply": use(f"mill/guard_right{k}", 0, z)} for k in range(4)]
    w(R + "blockstates/fisher_mill_guard_rail.json", {"multipart": parts})
    put("fisher_mill_guard_rail", up(8, 2, .4, 15, .8) + base(8) + knees(8) + bars(0, 16))


def main():
    pipes(); slopes(); ceiling_ends(); rails()
    p = R + "lang/en_us.json"; L = json.load(open(p)); L["block.backrooms.mill_spout_pipe"] = "Spout Pipe"; open(p, "w").write(json.dumps(L, indent=1, ensure_ascii=False))
    for t in ("wither_immune", "dragon_immune"):
        q = "src/main/resources/data/minecraft/tags/block/" + t + ".json"; d = json.load(open(q)); d["values"] += [] if "backrooms:mill_spout_pipe" in d["values"] else ["backrooms:mill_spout_pipe"]; json.dump(d, open(q, "w"), indent=1)


if __name__ == "__main__": main()
