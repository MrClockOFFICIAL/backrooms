#!/usr/bin/env python3
"""What's left of the people in Momo's den: Minecraft's own skeletons, dead, slumped against the walls or lying where they crawled, some without an arm, a leg or their head,
and pieces of others on the floor. The shape is the game's skeleton (head 8x8x8, body 8x12x4, limbs 2x12x2, 64x32 picture), and the picture is the game's own, taken from the
game when it runs (assets/minecraft/atlases/blocks.json asks for it): nothing of it is copied here. The dried blood
on them is ours, a picture for each laid out like the skeleton's and drawn a hair outside it.  PYTHONPATH=tools python3 tools/make_mill_bones.py"""
import glob, io, json, math, os, sys, zipfile
import numpy as np
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
import make_mill13 as M, make_mill_joints as J
from make_mill_objects import w, R
SKIN = "minecraft:entity/skeleton/skeleton"
AGED = 0x8C7B5E                                                                  # what the game's pale bone is multiplied by; MillBones.AGED is the same
# where blood goes on the 64x32 picture: (left, top, right, bottom, how much of it, does it run down from the top edge or creep up from the bottom one)
MOUTH, CROWN, NECK = [(9, 14, 15, 16, .9, "up")], [(8, 0, 16, 8, .45, "spot"), (0, 8, 8, 13, .6, "down"), (8, 8, 12, 12, .6, "down")], [(0, 13, 8, 16, .8, "up"), (8, 14, 16, 16, .9, "up"), (16, 13, 32, 16, .8, "up"), (16, 0, 24, 8, .7, "spot")]
RIBS, THROAT = [(20, 21, 28, 27, .45, "spot")], [(20, 16, 28, 20, .9, "spot"), (16, 20, 40, 25, .8, "down")]
R_SHOULDER, L_SHOULDER = [(16, 20, 20, 27, .9, "down"), (20, 20, 23, 26, .8, "down"), (37, 20, 40, 26, .8, "down")], [(28, 20, 32, 27, .9, "down"), (25, 20, 28, 26, .8, "down"), (32, 20, 35, 26, .8, "down")]
R_HIP, L_HIP = [(16, 28, 24, 32, .85, "up"), (36, 28, 40, 32, .8, "up")], [(24, 28, 36, 32, .85, "up")]
HAND, ARM_END, LEG_END, SHIN = [(40, 25, 48, 30, .85, "up")], [(40, 18, 48, 22, .9, "down"), (42, 16, 44, 18, 1, "spot")], [(0, 18, 8, 23, .9, "down"), (2, 16, 4, 18, 1, "spot")], [(0, 23, 8, 29, .4, "spot")]
STAINS = {0: MOUTH + RIBS + HAND, 1: R_SHOULDER + CROWN, 2: R_HIP + MOUTH + HAND, 3: THROAT + NECK + SHIN, 4: R_HIP + L_HIP + RIBS + HAND, 5: L_SHOULDER + L_HIP + CROWN + MOUTH, 6: HAND + SHIN + CROWN, 7: R_HIP + L_HIP + HAND + MOUTH,
          8: NECK + MOUTH, 9: ARM_END + LEG_END, 10: THROAT + ARM_END + R_SHOULDER, 11: NECK + CROWN + ARM_END + LEG_END, 12: ARM_END + HAND, 13: NECK + LEG_END}


def stains():
    """Old blood, brown and dark, in pixels as big as the skeleton's; none of it hanging in the gaps between the ribs, which only the game's own picture knows."""
    jar = sorted(glob.glob(os.path.expanduser("~/.gradle/caches/fabric-loom/26.3/minecraft-client.jar")))[0]
    there = np.asarray(Image.open(io.BytesIO(zipfile.ZipFile(jar).read("assets/minecraft/textures/entity/skeleton/skeleton.png"))).convert("RGBA"))[..., 3] > 0
    for k, areas in STAINS.items():
        g = np.random.default_rng(900 + k); wet = np.zeros((32, 64))
        for x0, y0, x1, y1, much, how in areas:
            run = 0
            for x in range(x0, x1):
                run = np.clip(run * .4 + g.uniform(.15, 1.25) * much * .75, 0, 1); n = int(round(run * (y1 - y0)))
                for y in range(y0, y1):
                    if (g.random() < much * .75) if how == "spot" else (y - y0 < n if how == "down" else y1 - y <= n): wet[y, x] = 1
        a = np.zeros((32, 64, 4)); shade = g.uniform(.8, 1.2, (32, 64)); a[..., :3] = np.array([64, 37, 25]) * shade[..., None]; dry = g.random((32, 64)) < .3; a[dry, :3] = np.array([41, 25, 18]) * shade[dry][:, None]
        # age: grime in patches, thicker towards the bottom of each piece, and black cracks wandering through the bone
        low = np.fromiter(((y - (0 if y < 16 else 16)) / 16 for y in range(32) for x in range(64)), float).reshape(32, 64); patch = np.asarray(Image.fromarray((g.random((8, 16)) * 255).astype("uint8")).resize((64, 32), Image.BILINEAR), float) / 255
        grime = (patch * .75 + low * .22 + g.random((32, 64)) * .3 > .8) & (wet == 0); a[grime, :3] = (np.array([66, 58, 44]) * g.uniform(.75, 1.15, (32, 64))[..., None])[grime]
        for _ in range(9):
            x, y = g.integers(0, 64), g.integers(0, 32)
            for _ in range(int(g.integers(3, 8))):
                if not wet[y % 32, x % 64]: a[y % 32, x % 64, :3] = np.array([33, 27, 22]) * g.uniform(.8, 1.2); grime[y % 32, x % 64] = True
                x, y = x + g.integers(-1, 2), y + 1
        grime[10:15, 8:16] = False                                                         # (never over the eyes and mouth: it has to have a face)
        a[..., 3] = 255 * ((wet > 0) | grime) * there; hole = np.zeros((32, 64), bool); hole[0:8, 16:24] = ~there[0:8, 16:24]; a[hole] = (27, 20, 16, 255)       # the game's skull is open underneath: dark in there
        Image.fromarray(a.clip(0, 255).astype("uint8")).save(R + f"textures/block/mill/obj/bones_blood_{k}.png", optimize=True)


def rx(a): c, s = math.cos(math.radians(a)), math.sin(math.radians(a)); return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])
def ry(a): c, s = math.cos(math.radians(a)), math.sin(math.radians(a)); return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
def rz(a): c, s = math.cos(math.radians(a)), math.sin(math.radians(a)); return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])


def part(u, v, a, b, m, pivot, at, grow=0):
    """One of the skeleton's boxes, from a to b, facing north, its picture's corner at u, v; turned by m about pivot, which goes to at. Seen through its gaps, so every side is drawn from within too."""
    u_, v_ = u, v; a, b, at = np.array(a, float), np.array(b, float), np.array(at, float); W, H, L = b - a; out = []
    y = math.asin(max(-1, min(1, -m[2, 0]))); x, z = (math.atan2(m[2, 1], m[2, 2]), math.atan2(m[1, 0], m[0, 0])) if abs(m[2, 0]) < .9999 else (math.atan2(-m[1, 2], m[1, 1]), 0)
    uv = {"east": (u, v + L, u + L, v + L + H), "north": (u + L, v + L, u + L + W, v + L + H), "west": (u + L + W, v + L, u + 2 * L + W, v + L + H), "south": (u + 2 * L + W, v + L, u + 2 * (L + W), v + L + H),
          "up": (u + L + W, v + L, u + L, v), "down": (u + L + 2 * W, v, u + L + W, v + L)}
    back = {"east": "west", "west": "east", "north": "south", "south": "north", "up": "down", "down": "up"}
    c = (a + b) / 2; mid = at + m @ (c - np.array(pivot, float)); lo, hi = mid - (b - a) / 2 - grow, mid + (b - a) / 2 + grow
    for f, (i, end) in {"east": (0, 1), "west": (0, 0), "up": (1, 1), "down": (1, 0), "south": (2, 1), "north": (2, 0)}.items():
        p, q = lo.copy(), hi.copy(); p[i] = q[i] = (hi if end else lo)[i]; g = [round(k / s, 4) for k, s in zip(uv[f], (4, 2, 4, 2))]; r = [g[2], g[1], g[0], g[3]] if i != 1 else [g[0], g[3], g[2], g[1]]
        out.append({"from": [round(k, 4) for k in p], "to": [round(k, 4) for k in q], "rotation": {"origin": [round(k, 4) for k in mid], "x": round(math.degrees(x), 3), "y": round(math.degrees(y), 3), "z": round(math.degrees(z), 3)},
                    "faces": {f: {"uv": g, "texture": "#bone", "tintindex": 0}, back[f]: {"uv": r, "texture": "#bone", "tintindex": 0}}})
    return out if grow else out + [{**q, "faces": {f: {"uv": v["uv"], "texture": "#blood"} for f, v in q["faces"].items()}} for q in part(u_, v_, a, b, m, pivot, at, .035)]


def head(at, m): return part(0, 0, (-4, 0, -4), (4, 8, 4), m, (0, 0, 0), at)
def body(at, m): return part(16, 16, (-4, 0, -2), (4, 12, 2), m, (0, 0, 0), at)
def arm(at, m): return part(40, 16, (-1, -10, -1), (1, 2, 1), m, (0, 0, 0), at)
def leg(at, m): return part(0, 16, (-1, -12, -1), (1, 0, 1), m, (0, 0, 0), at)


def someone(hip, m, nod, right, left, rleg, lleg, up=1):
    """One skeleton, facing north. Head and limbs are turns of their own from hanging straight (the arms' and head's on top of the body's); None is one that's gone."""
    hip = np.array(hip, float); at = lambda *p: hip + m @ np.array(p, float); e = body(hip, m)
    if nod is not None: e += head(at(0, 12, 0), m @ nod)
    for s, a in ((1, right), (-1, left)): e += arm(at(s * 5, 10, 0), m @ a) if a is not None else []
    for s, l in ((1, rleg), (-1, lleg)): e += leg(at(s * 2, up, 0), l) if l is not None else []
    return e


def out(yaw, lift=0): return ry(yaw) @ rx(90 - lift)                             # a leg along the floor, straight ahead, or swung to a side
def lying(x, z, yaw, y=1, roll=0): return (x, y, z), ry(yaw) @ rx(90) @ ry(roll)


def models():
    down = rx(-90); d = {}
    # slumped: the wall is behind it (z 16)
    d[0] = someone((8, .1, 11), rx(11) @ rz(4), rx(-34) @ rz(8), rx(-4) @ rz(16), rx(24) @ rz(-10), out(-12), out(14))
    d[1] = someone((8, .1, 11), rx(9) @ rz(-13), rx(-26) @ rz(-16), None, rx(10) @ rz(-12), out(-16), out(8))
    d[2] = someone((8, .1, 11), rx(12) @ rz(5), rx(-42) @ ry(12), rx(26) @ rz(8), rx(16) @ rz(-14), None, out(16))
    d[3] = someone((8, .1, 11), rx(10) @ rz(-5), None, rx(-2) @ rz(14), rx(6) @ rz(-20), out(-10), out(20)) + head((5.5, 4, -2.5), ry(24) @ rz(90) @ rx(0))
    d[4] = someone((8, .1, 11.4), rx(8) @ rz(16), rx(-30) @ rz(14), rx(12) @ rz(-4), rx(20) @ rz(-24), None, None)
    d[5] = someone((8, .1, 11), rx(13) @ rz(-2), rx(-4) @ rz(-14), rx(4) @ rz(18), None, out(-20), None)
    # crawling: on its face, an arm out ahead of it; and one that's only the top half
    d[6] = someone((8, 2.05, 10), ry(4) @ down, rx(36) @ rz(10), rx(176) @ rz(8), rx(8) @ rz(-14), ry(4) @ rx(-90) @ rz(-7), ry(-4) @ rx(-90) @ rz(9), 0)
    d[7] = someone((8, 2.05, 13), ry(-6) @ down, rx(44) @ rz(-8), rx(168) @ rz(12), rx(172) @ rz(-16), None, None, 0)
    # pieces
    d[8] = head((8, .02, 8), ry(28))
    d[9] = leg(*lying(3, 13, 142)) + arm(*lying(12.5, 11.5, 58, 1.02))
    d[10] = body((8, 2.05, 13), ry(16) @ rx(-90)) + arm(*lying(13.8, 4, -14))
    d[11] = head((10.6, 4, 9.6), ry(-30) @ rz(90)) + head((4.6, .02, 5.4), ry(36)) + leg(*lying(1.5, 11, -100)) + leg(*lying(12, 14.5, 22, 1.03)) + arm(*lying(14.6, 3.6, 70, 1.05)) + arm((3, 3.2, 13.4), ry(-40) @ rx(72))
    d[12] = arm(*lying(10.5, 13, 28))
    d[13] = head((9.4, 4, 5.4), ry(150) @ rz(-90)) + leg(*lying(2.6, 14, -12))
    return d


def reach(e):
    """The lowest corner of it all, and the one furthest back."""
    low, far = 99, -99
    for q in e:
        a, b, r = np.array(q["from"]), np.array(q["to"]), q["rotation"]; o = np.array(r["origin"]); k = rz(r["z"]) @ ry(r["y"]) @ rx(r["x"])
        for i in range(8): v = o + k @ (np.array([(a, b)[i >> j & 1][j] for j in range(3)]) - o); low, far = min(low, v[1]), max(far, v[2])
    return low, far


def settled(k, e):
    """On the floor, not in it; and those sitting, just off the wall behind them."""
    low, far = reach(e); d = np.array([0, .02 - low, min(0, 15.9 - far) if k < 6 else 0])
    for q in e:
        for c in (q, q["rotation"]):
            for n in ("from", "to", "origin"):
                if n in c: c[n] = [round(float(v), 4) for v in np.array(c[n]) + d]
    return e


def main():
    stains(); m = {k: settled(k, e) for k, e in models().items()}
    for k, e in m.items():
        for q in e: assert all(-16 <= v <= 32 for v in q["from"] + q["to"]), (k, q)
        w(R + f"models/block/mill/bones_{k}.json", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": {"bone": SKIN, "blood": f"backrooms:block/mill/obj/bones_blood_{k}", "particle": "minecraft:block/bone_block_side"}, "elements": e})
    w(R + "blockstates/mill_bones.json", {"variants": {f"facing={f},kind={k}": J.use(f"mill/bones_{k}", 0, y) for k in m for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    p = R + "lang/en_us.json"; lang = json.load(open(p)); lang["block.backrooms.mill_bones"] = "Old Bones"; open(p, "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
    w(R + "items/mill_bones.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/mill/bones_11", "tints": [{"type": "minecraft:constant", "value": AGED}]}})
    for q in ("wither_immune", "dragon_immune"):
        p = M.ROOT + f"/src/main/resources/data/minecraft/tags/block/{q}.json"; t = json.load(open(p))
        if "backrooms:mill_bones" not in t["values"]: t["values"].append("backrooms:mill_bones"); json.dump(t, open(p, "w"), indent=1)
    print({k: len(e) for k, e in m.items()})


if __name__ == "__main__": main()
