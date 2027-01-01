#!/usr/bin/env python3
"""The Parking Lot's settlements: walls of whatever could be carried, bunks and hammocks, flags and tied cloth with the three groups' own marks, a map drawn by hand, a noticeboard,
market stalls, the parcels left under the cloths; and the people themselves (skins). Everything's painted here; the marks are the mod's own.

    python3 tools/make_bases.py        (after make_halls.py)
"""
import json, math, os
import numpy as np
from PIL import Image, ImageDraw, ImageFont
import make_halls as H
from make_halls import P, K, R, ROOT, T, M, FACE, fbm, base, dirt, runs, scuffs, specks, save, model, state, item, turned, box, seed, w

GROUPS = ("wayfinders", "even_trade", "ward")
FIELD = ((186, 214, 44), (158, 74, 38), (214, 222, 218)); INK = ((38, 44, 26), (236, 206, 138), (28, 104, 108))


def mark(d, g, x, y, s, ink=None):
    """A group's own mark, in a square of side s: a ring with a way out of it; two bars, one as long as the other, on a post; nine lamps round a door."""
    c = tuple(ink or INK[g]); W = max(1, round(s * .1))
    if g == 0:
        d.arc([x + s * .12, y + s * .12, x + s * .88, y + s * .88], -20, 290, fill=c, width=W); d.line([x + s * .5, y + s * .52, x + s * .92, y + s * .1], fill=c, width=W)
        d.polygon([(x + s * .98, y + s * .02), (x + s * .7, y + s * .1), (x + s * .9, y + s * .3)], fill=c)
    elif g == 1:
        d.line([x + s * .5, y + s * .1, x + s * .5, y + s * .92], fill=c, width=W); d.line([x + s * .28, y + s * .92, x + s * .72, y + s * .92], fill=c, width=W)
        for q in (.26, .5): d.line([x + s * .1, y + s * q, x + s * .9, y + s * q], fill=c, width=W)
        for q in (.1, .74): d.rectangle([x + s * q, y + s * .5, x + s * (q + .16), y + s * .66], fill=c)
    else:
        d.rectangle([x + s * .38, y + s * .36, x + s * .62, y + s * .72], fill=c)
        for k in range(9): a = math.pi * (1 + k / 8); px, py = x + s * (.5 + .4 * math.cos(a)), y + s * (.6 + .44 * math.sin(a)); d.ellipse([px - s * .055, py - s * .055, px + s * .055, py + s * .055], fill=c)


def cloth(g, W, L, s, y, torn=True, seed_=0):
    """A piece of cloth, hanging: folds down it, a ragged bottom, its mark painted on by hand."""
    n = max(W, L); a = np.zeros((L, W, 4)); a[..., :3] = np.asarray(base(FIELD[g], .1, .06, 4))[:L, :W] if n <= M else np.array(FIELD[g], float)
    im = Image.fromarray(a[..., :3].clip(0, 255).astype("uint8")); d = ImageDraw.Draw(im); mark(d, g, (W - s) / 2, y, s); a[..., :3] = np.asarray(im)
    xx = np.arange(W) / W; f = 1 + .16 * np.sin(xx * 15 + 1 + seed_) + .07 * np.sin(xx * 37); a[..., :3] *= f[None, :, None]; a[..., :3] *= (1.04 - .2 * np.arange(L) / L)[:, None, None]
    a[..., 3] = 255
    if torn:
        e = L - 2 - (np.abs(np.sin(xx * 9 + seed_)) * L * .05 + K.rng.integers(0, 3, W))
        a[np.arange(L)[:, None] > e[None, :]] = 0
    return a


def wall_tin(v):
    a = base((132, 124, 114), .1, .06, 4); x = np.arange(M); a = a * (1 + .24 * np.sin(x / M * 2 * math.pi * 16))[None, :, None]; rust = H.blot(.42, 7); a = a * (1 - rust[..., None]) + np.asarray(base((124, 70, 38), .16, .1, 5)) * (1 + .2 * np.sin(x / M * 2 * math.pi * 16))[None, :, None] * rust[..., None]
    for y in (8, 126, 250): a[y:y + 3] *= .55
    return dirt(a, (58, 52, 46), 60, .3 + .3)


def wall_boards(v):
    a = np.asarray(K.boards((142, 118, 84), M, 8, .2, .14), float)[:M, :M]; r = K.rng
    for _ in range(26): x, y = r.integers(4, M - 4, 2); a[y - 1:y + 2, x - 1:x + 2] = (54, 50, 46)
    for x in (30, 222): a[:, x - 8:x + 8] = a[:, x - 8:x + 8] * .72; a[:, x - 9] *= .4; a[:, x + 8] *= .4
    return dirt(a, (58, 52, 46), 60, .3 + .3)


def wall_doors(v):
    a = np.asarray(base((92, 88, 82), .1, .06, 4), float); r = K.rng
    for k, c in enumerate(((150, 164, 160), (176, 98, 60), (72, 96, 116), (190, 184, 168))):                      # doors off their hinges and lids, edge to edge
        x = k * 64; p = np.asarray(base(c, .08, .06, 4), float)[:, :64]; p[:, :3] *= .5; p[:, -3:] *= .6; a[6:M - 4, x:x + 64] = p[6:M - 4]
        for y0, y1 in ((22, 110), (128, 236)): a[y0:y0 + 2, x + 10:x + 54] *= .62; a[y1:y1 + 2, x + 10:x + 54] *= 1.25; a[y0:y1, x + 10:x + 12] *= .62; a[y0:y1, x + 52:x + 54] *= 1.25
        a[116:124, x + 48:x + 56] = (60, 58, 54)
    return dirt(runs(a, 16, (70, 52, 36)), (58, 52, 46), 60, .6)


def wall_tarp(v):
    a = np.asarray(base((48, 86, 108), .12, .08, 5), float); x = np.arange(M); f = fbm(2, 4); a *= (.78 + .5 * f)[..., None] * (1 + .08 * np.sin(x / 11. + 3 * f))[..., None]
    for y in (10, 246):
        a[y - 4:y + 4] *= 1.18
        for q in range(12, M - 6, 40): yy, xx = np.mgrid[-5:6, -5:6]; m = xx ** 2 + yy ** 2; s = a[y - 5:y + 6, q - 5:q + 6]; s[m <= 20] = (176, 170, 150); s[m <= 5] = (24, 26, 28)
    return dirt(a, (58, 52, 46), 60, .35 + .3)


def bases():
    names = [("Scrap Wall", wall_tin), ("", wall_boards), ("", wall_doors), ("", wall_tarp)]
    H.MURALS.clear(); H.UNDER.clear(); H.MURALS["scrap_wall"] = (lambda v: names[v][1](v), 4, "Scrap Wall"); H.murals()
    seed(601); f = K.flat
    save("base_steel", f((70, 76, 78), 32, .1, 3)); save("base_mat", f((178, 168, 146), 32, .08, 4)); save("base_wood", K.boards((132, 104, 70), 64, 4, .14, .12)[:64, :64])
    for g, c in enumerate(((112, 128, 52), (140, 82, 54), (96, 138, 142))): a = np.asarray(f(c, 64, .1, 4), float).copy(); a[::16] *= .8; a[:, ::16] *= .85; save(f"base_blanket_{g}", a)
    # bunks: the lower one's to lie on, the upper one's somebody else's. Two blocks, head and foot, facing the head (north)
    post = lambda x, z: box([x, 0, z], [x + 1.4, 30, z + 1.4], "base_steel")
    for g in range(3):
        t = {"b": f"base_blanket_{g}"}
        model(f"bunk_head_{g}", [post(0, 0), post(14.6, 0), box([1.4, 5, .3], [14.6, 6, 1.1], "base_steel"), box([1.4, 10, .3], [14.6, 11, 1.1], "base_steel"), box([1.4, 27, .3], [14.6, 28, 1.1], "base_steel"),
            box([0, 5, 1.4], [1.2, 6.4, 16], "base_steel"), box([14.8, 5, 1.4], [16, 6.4, 16], "base_steel"), box([1.2, 5.4, 1.2], [14.8, 8, 16], "base_mat"), box([3, 8, 1.8], [13, 9.6, 6.2], "base_mat"), box([1, 7.4, 8.6], [15, 8.7, 16], "b"),
            box([0, 21, 1.4], [1.2, 22.4, 16], "base_steel"), box([14.8, 21, 1.4], [16, 22.4, 16], "base_steel"), box([1.2, 21.4, 1.2], [14.8, 24, 16], "base_mat"), box([3, 24, 1.8], [13, 25.6, 6.2], "base_mat"), box([1, 23.4, 7.4], [15, 24.8, 16], "b")], t)
        model(f"bunk_foot_{g}", [post(0, 14.6), post(14.6, 14.6), box([1.4, 5, 14.9], [14.6, 6, 15.7], "base_steel"), box([1.4, 27, 14.9], [14.6, 28, 15.7], "base_steel"), box([0, 5, 0], [1.2, 6.4, 14.6], "base_steel"), box([14.8, 5, 0], [16, 6.4, 14.6], "base_steel"),
            box([1.2, 5.4, 0], [14.8, 8, 14.8], "base_mat"), box([1, 7.4, 0], [15, 8.7, 13.8], "b"), box([0, 21, 0], [1.2, 22.4, 14.6], "base_steel"), box([14.8, 21, 0], [16, 22.4, 14.6], "base_steel"), box([1.2, 21.4, 0], [14.8, 24, 14.8], "base_mat"), box([1, 23.4, 0], [15, 24.8, 13.8], "b")]
            + [box([14.9, 9 + q * 4, 4], [15.7, 9.8 + q * 4, 10], "base_steel") for q in range(3)], t)
        # a hammock: a sling of cloth between two posts, lowest in the middle
        sling = lambda zs, flip: [box([2.5 + abs(q - 3.5) * .0, 5 + (7 - q) ** 2 * .22, (q * 2 if not flip else 14 - q * 2)], [13.5, 6 + (7 - q) ** 2 * .22, (q * 2 + 2 if not flip else 16 - q * 2)], "b") for q in range(1, 8)]
        side = lambda flip: [box([x, 6 + (7 - q) ** 2 * .22, (q * 2 if not flip else 14 - q * 2)], [x + 1, 8 + (7 - q) ** 2 * .2, (q * 2 + 2 if not flip else 16 - q * 2)], "b") for q in range(1, 8) for x in (1.8, 13.2)]
        model(f"hammock_head_{g}", [box([7, 0, 0], [9, 22, 2], "base_wood"), box([7.6, 14.6, 1.6], [8.4, 15.4, 3.6], "sacking")] + sling(0, False) + side(False), t); model(f"hammock_foot_{g}", [box([7, 0, 14], [9, 22, 16], "base_wood"), box([7.6, 14.6, 12.4], [8.4, 15.4, 14.4], "sacking")] + sling(0, True) + side(True), t)
    for n, name in (("bunk", "Bunk"), ("hammock", "Hammock")):
        state(n, {f"facing={d},look={g},occupied={o},part={q}": {"model": T(f"{n}_{q}_{g}"), **({"y": y} if y else {})} for d, y in FACE.items() for g in range(3) for o in ("false", "true") for q in ("head", "foot")}); item(n, f"{n}_foot_0", name)
    # the groups' colours: a flag (one wide, two and a half high), and a piece of cloth tied round a pillar, with its ends hanging
    full = lambda n, x0, y0, z, x1, y1: {"from": [x0, y0, z], "to": [x1, y1, z], "faces": {"north": {"uv": [0, 0, 16, 16], "texture": n}, "south": {"uv": [16, 0, 0, 16], "texture": n}}}
    for g in range(3):
        save(f"flag_{g}", cloth(g, 64, 144, 46, 26, True, g)); save(f"cloth_{g}", cloth(g, 64, 64, 34, 12, True, g + 3)); a = cloth(g, 32, 32, 1, 40, False); save(f"band_{g}", a[..., :3])
        model(f"flag_{g}", [box([-1, 14.4, 13.8], [17, 15.6, 15], "base_wood"), full("#c", .5, -16, 14.6, 15.5, 15)], {"c": f"flag_{g}"}, ao=False)
        model(f"cloth_{g}", [box([0, 9.6, 14.6], [16, 13, 16], "b"), box([6, 8.8, 13], [10, 13.6, 15], "b"), full("#c", 1.5, -4.5, 14.3, 14.5, 10)], {"c": f"cloth_{g}", "b": f"band_{g}"}, ao=False)
        # what's left under it: something tied up in the same cloth, a tin, a flask; and the note, that stays
        note = [{"from": [10.4, .06, 9], "to": [14.8, .06, 14.6], "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#note"}}}]
        model(f"parcel_{g}_1", note + [box([2, 0, 3], [9, 4.6, 9.4], "b"), box([4.6, 4.6, 5.2], [6.6, 6.2, 7.2], "b"), box([10.6, 0, 3.4], [13.6, 4.4, 6.4], "base_steel"), box([10.9, 4.4, 3.7], [13.3, 4.8, 6.1], "galv"), box([5, 0, 11], [7.4, 6, 13.4], "galv"), box([5.7, 6, 11.7], [6.7, 7.4, 12.7], "base_steel")], {"b": f"band_{g}"}); model(f"parcel_{g}_0", note)
    turned("flag", {f"look={g}": f"flag_{g}" for g in range(3)}); item("flag", "flag_0", "Settlement Flag"); turned("cloth", {f"look={g}": f"cloth_{g}" for g in range(3)}); item("cloth", "cloth_0", "Tied Cloth")
    state("parcel", {f"facing={d},full={'true' if o else 'false'},look={g}": {"model": T(f"parcel_{g}_{o}"), **({"y": y} if y else {})} for d, y in FACE.items() for g in range(3) for o in (0, 1)}); item("parcel", "parcel_0_1", "Left Supplies")
    r = K.rng; im = Image.new("RGB", (32, 40), (222, 212, 184)); d = ImageDraw.Draw(im)
    for y in range(5, 34, 4): d.line([4, y, int(r.integers(16, 28)), y], fill=(70, 66, 80))
    save("note", np.asarray(im, float))
    state("set", {f"facing={d}": {"model": "backrooms:block/l1_generator", **({"y": y} if y else {})} for d, y in FACE.items()}); w(R + "items/hall_set.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/l1_generator"}}); H.NAMES["set"] = "Humming Generator"
    big_map(); board(); stalls(); people()


def big_map():
    """The Halls, as far as anyone's walked them: eight sheets pinned up together, in three hands, and most of it crossed out."""
    seed(622); r = K.rng; W, L = 384, 256; im = Image.fromarray(np.asarray(np.tile(base((206, 194, 160), .06, .05, 4), (1, 2, 1))[:L, :W]).clip(0, 255).astype("uint8")); d = ImageDraw.Draw(im); hand = ImageFont.truetype(K.BOLD, 11)
    for x in range(0, W, 96): d.line([x, 0, x, L], fill=(150, 138, 108)); d.line([x + 1, 0, x + 1, L], fill=(226, 216, 186))
    d.line([0, 128, W, 128], fill=(150, 138, 108))
    ink = ((52, 50, 60), (150, 44, 34), (40, 74, 120)); wob = lambda *q: [z + r.normal(0, .9) for z in q]
    for _ in range(46): x, y = r.integers(14, W - 60), r.integers(12, L - 40); a, b = r.integers(18, 58), r.integers(14, 40); c = ink[int(r.integers(5) == 0)]; d.line(wob(x, y, x + a, y), fill=c, width=2); d.line(wob(x + a, y, x + a, y + b), fill=c, width=2); d.line(wob(x, y, x, y + b * .6), fill=c, width=2)
    for x in range(20, W - 10, 14):
        for y in range(18, L - 10, 30):
            if r.random() < .62: d.rectangle([x, y, x + 3, y + 3], fill=ink[0])
    pts = [(192, 130)]
    for _ in range(26): x, y = pts[-1]; pts.append((min(W - 20, max(20, x + r.integers(-44, 45))), min(L - 20, max(20, y + r.integers(-30, 31)))))
    d.line(pts, fill=ink[1], width=2)
    for x, y in pts[4::5]: d.line([x - 6, y - 6, x + 6, y + 6], fill=ink[1], width=2); d.line([x - 6, y + 6, x + 6, y - 6], fill=ink[1], width=2)
    mark(d, 0, 178, 112, 34, ink[2]); 
    for t, x, y in (("HERE", 180, 148), ("not here", 40, 40), ("moves?", 292, 66), ("same as 47", 60, 200), ("47", 250, 214), ("47", 122, 84), ("no lights", 300, 180), ("grows", 24, 118), ("DON'T COUNT", 210, 26)): d.text((x, y), t, font=hand, fill=ink[int(r.integers(1, 3))])
    a = np.asarray(im, float)
    for x in range(48, W, 96):
        for y in (5, 133): a[y:y + 5, x:x + 5] = (170, 40, 36)
    save("big_map", a)
    model("big_map", [box([-16, 0, 15], [32, 32, 16], "base_wood"), {"from": [-15, 1, 14.9], "to": [31, 31, 14.9], "faces": {"north": {"uv": [0, 0, 16, 16], "texture": "#big_map"}}}], ao=False); turned("big_map", {"": "big_map"}); item("big_map", "big_map", "Hand-drawn Map of the Halls")


def board():
    seed(631); r = K.rng; im = Image.fromarray(np.asarray(K.flat((150, 112, 72), 256, .12, 5)).clip(0, 255).astype("uint8")).resize((256, 128)); d = ImageDraw.Draw(im); hand = ImageFont.truetype(K.BOLD, 8)
    for k, t in enumerate(("WANTED", "LOST", "JOBS", "RULES", "BUNKS", "DON'T", "FOUND", "WHO?", "MENDING", "MAPS")):
        x, y = 8 + k % 5 * 49 + int(r.integers(-3, 4)), 6 + k // 5 * 60 + int(r.integers(-3, 4)); a, b = max(int(r.integers(34, 42)), int(hand.getlength(t)) + 7), int(r.integers(44, 54)); c = tuple(int(q) for q in np.array(((226, 218, 194), (214, 206, 150), (196, 210, 214))[int(r.integers(3))]) * r.uniform(.88, 1.02))
        d.rectangle([x + 2, y + 2, x + a + 2, y + b + 2], fill=(96, 70, 44)); d.rectangle([x, y, x + a, y + b], fill=c); d.text((x + 3, y + 5), t, font=hand, fill=(60, 40, 40))
        for q in range(18, b - 4, 5): d.line([x + 4, y + q, x + int(r.integers(a // 2, a - 4)), y + q], fill=(96, 92, 100))
        d.ellipse([x + a // 2 - 2, y + 1, x + a // 2 + 2, y + 5], fill=((180, 40, 36), (40, 90, 150), (60, 130, 60))[int(r.integers(3))])
    save("base_board", np.asarray(im, float)); model("board", [box([-8, 1, 14.6], [24, 19, 16], "base_wood"), {"from": [-7, 2, 14.5], "to": [23, 18, 14.5], "faces": {"north": {"uv": [0, 0, 16, 16], "texture": "#base_board"}}}], ao=False); turned("board", {"": "board"}); item("board", "board", "Settlement Noticeboard")


def stalls():
    seed(641); r = K.rng
    for g, (a_, b_) in enumerate((((158, 74, 38), (222, 206, 168)), ((60, 92, 84), (214, 208, 186)), ((178, 140, 52), (90, 60, 44)))):
        a = np.zeros((64, 64, 3)); x = np.arange(64) // 8 % 2; a[:] = np.where(x[None, :, None] == 0, np.array(a_, float), np.array(b_, float)); a *= (.86 + .26 * fbm(3, 4)[:64, :64])[..., None]; save(f"awning_{g}", a)
        e = [box([0, 0, 2], [16, 12, 3.2], "base_wood"), box([0, 0, 12], [16, 11, 13], "base_wood"), box([0, 12, 1], [16, 13.2, 14], "base_wood")]
        roof = [{**box([-.02, 30.4, -3], [16.02, 31.2, 16], "aw"), "rotation": {"origin": [8, 30.6, 8], "axis": "x", "angle": -8}}, box([-.01, 25.6, -3.6], [16.01, 29, -3.2], "aw")]
        ware = [[] for _ in range(3)]
        for k in range(3):
            for q in range(4): x, z = 1.5 + q * 3.6 + r.uniform(0, .8), r.uniform(3, 9.6); h = float(r.uniform(1.4, 4)); s = float(r.uniform(1.6, 2.9)); ware[k].append(box([float(x), 13.2, float(z)], [float(x + s), 13.2 + h, float(z + s)], ("galv", "base_steel", "sacking", "wrap", "table", "red")[int(r.integers(6))]))
        for part, ex in ((0, [box([.2, 0, 1.4], [1.6, 30.5, 2.8], "base_wood"), box([.2, 0, 13], [1.6, 31, 14.4], "base_wood")]), (1, []), (2, [box([14.4, 0, 1.4], [15.8, 30.5, 2.8], "base_wood"), box([14.4, 0, 13], [15.8, 31, 14.4], "base_wood")])): model(f"stall_{g}_{part}", e + roof + ex + ware[part], {"aw": f"awning_{g}"})
    turned("stall", {f"look={g},third={q}": f"stall_{g}_{q}" for g in range(3) for q in range(3)}); item("stall", "stall_0_1", "Market Stall")


# ------------------------------------------------------------------ the people
SKIN = ((226, 178, 146), (142, 94, 66), (198, 144, 104), (88, 58, 42), (238, 200, 172)); HAIR = ((52, 38, 30), (24, 20, 20), (120, 74, 40), (40, 32, 30), (150, 146, 142))
# (a box's faces on a skin: right, front, left, back; then top and bottom)
PART = {"head": (0, 0, 8, 8, 8), "hat": (32, 0, 8, 8, 8), "body": (16, 16, 8, 12, 4), "coat": (16, 32, 8, 12, 4), "arm": (40, 16, 4, 12, 4), "sleeve": (40, 32, 4, 12, 4), "leg": (0, 16, 4, 12, 4), "trouser": (0, 32, 4, 12, 4), "arm2": (32, 48, 4, 12, 4), "sleeve2": (48, 48, 4, 12, 4), "leg2": (16, 48, 4, 12, 4), "trouser2": (0, 48, 4, 12, 4)}


# the marks again, as small as a back is
BACK = (("....XXXX", ".XXX..XX", "XX...X.X", "X...X..X", "X..X...X", "XX....XX", ".XXXXXX."), ("...XX...", "XXXXXXXX", "...XX...", "XXXXXXXX", "X..XX..X", "...XX...", ".XXXXXX."), ("X.X..X.X", "........", ".XXXXXX.", ".X....X.", ".X....X.", ".X..X.X.", ".X....X."))


class Skin:
    def __init__(s, k): s.a = np.zeros((64, 64, 4)); s.r = np.random.default_rng(900 + k)

    def tone(s, c, lo, hi): q = s.r.uniform(lo, hi); return tuple(int(z * q) for z in c)

    def rect(s, x, y, W, L, c, amt=.09):
        n = 1 + (s.r.random((L, W, 1)) - .5) * amt * 2; shade = 1.05 - .16 * np.arange(L)[:, None, None] / max(L, 1); s.a[y:y + L, x:x + W, :3] = np.array(c, float) * n * shade; s.a[y:y + L, x:x + W, 3] = 255

    def part(s, p, c, y0=0, y1=None, ends=True):
        u, v, W, L, D = PART[p]; y1 = L if y1 is None else y1; s.rect(u, v + D + y0, 2 * (W + D), y1 - y0, c)
        for x, q in ((u, .86), (u + D + W, .9)): s.a[v + D + y0:v + D + y1, x:x + D, :3] *= q
        if ends and y0 == 0: s.rect(u + D, v, W, D, tuple(q * 1.05 for q in c))
        if ends and y1 == L: s.rect(u + D + W, v, W, D, tuple(q * .7 for q in c))

    def px(s, p, face, x, y, c):
        u, v, W, L, D = PART[p]; s.a[v + D + y, u + {"r": 0, "f": D, "l": D + W, "b": 2 * D + W}[face] + x] = (*c, 255)


def person(g, k):
    s = Skin(g * 10 + k); skin, hair = SKIN[(k + g) % 5], HAIR[(k * 2 + g) % 5]; long_ = k in (1, 4); beard = k in (0, 3) and g != 2 or k == 3
    s.part("head", skin); s.rect(8, 0, 8, 8, hair)
    for f, W in (("r", 8), ("l", 8), ("b", 8)):
        for x in range(W):
            for y in range(8 if f == "b" and long_ else 5 if f == "b" else (6 if long_ else 3) if (x > 2 if f == "r" else x < 5) else 2): s.px("head", f, x, y, s.tone(hair, .8, 1.15))
    for x in range(8):
        for y in range(2 if x in (0, 7) else 1): s.px("head", "f", x, y, hair)
    dark = tuple(int(q * .55) for q in hair); white = (232, 230, 224); eye = ((74, 52, 36), (44, 66, 88), (62, 80, 52), (40, 30, 26), (90, 76, 40))[k]
    for x, c in ((1, white), (2, eye), (5, eye), (6, white)): s.px("head", "f", x, 4, c)
    for x in (1, 2, 5, 6): s.px("head", "f", x, 3, dark)
    for x in (3, 4): s.px("head", "f", x, 5, tuple(int(q * .86) for q in skin)); s.px("head", "f", x, 6, tuple(int(q) for q in np.array(skin) * (.72, .55, .55)))
    for x in (1, 6): s.px("head", "f", x, 5, tuple(int(q * .84) for q in skin))                                    # (tired)
    if beard:
        for x in range(8):
            for y in (6, 7):
                if not (y == 6 and x in (3, 4)): s.px("head", "f", x, y, s.tone(hair, .8, 1.1))
        for f in "rl":
            for x in range(4) if f == "l" else range(4, 8): s.px("head", f, x, 7, hair)
    under, legs, boots, coat = [((92, 96, 84), (58, 60, 52), (40, 34, 28), FIELD[0]), ((186, 170, 138), (78, 64, 50), (46, 34, 26), ((112, 74, 48), (92, 82, 58), (126, 92, 60), (74, 58, 50), (134, 70, 44))[k]), ((190, 196, 192), (92, 110, 114), (52, 54, 56), (204, 212, 208))][g]
    s.part("body", under)
    for a in ("arm", "arm2"): s.part(a, skin, 8); s.part(a, under, 0, 8)
    for l in ("leg", "leg2"): s.part(l, legs); s.part(l, boots, 9)
    # what's over it: a bright jacket with dark bands and the mark on its back; a long coat, a scarf and an apron; a pale smock with a band round the arm
    s.part("coat", coat, 0, 11)
    for a in ("sleeve", "sleeve2"): s.part(a, coat, 0, 9 if g != 2 else 6, ends=True)
    u, v, W, L, D = PART["coat"]
    if g == 0:
        s.a[v + D + 7:v + D + 9, u:u + 24, :3] = (206, 208, 196); s.a[v + D:v + D + 11, u + D + 3:u + D + 5, :3] *= .55
        for a in ("sleeve", "sleeve2"): uu, vv, _, _, dd = PART[a]; s.a[vv + dd + 5:vv + dd + 7, uu:uu + 16, :3] = (206, 208, 196)
    elif g == 1:
        s.a[v + D:v + D + 11, u + D + 2:u + D + 6, 3] = 0; s.a[v + D:v + D + 2, u:u + 24] = (*FIELD[1], 255)
        for l in ("trouser", "trouser2"): s.part(l, coat, 0, 5, ends=False)
        for x in range(2, 6):
            for y in range(4, 12): s.px("body", "f", x, y, (148, 140, 118))
    else:
        for a in ("sleeve", "sleeve2"): uu, vv, _, _, dd = PART[a]; s.a[vv + dd + 3:vv + dd + 5, uu:uu + 16, :3] = INK[2]
        for l in ("trouser", "trouser2"): s.part(l, coat, 0, 3, ends=False)
        s.a[v + D:v + D + 11, u + D + 4, :3] *= .8
    bx, by = u + 2 * D + W, v + D + (0 if g == 0 else 2)
    for y, row in enumerate(BACK[g]):
        for x, q in enumerate(row):
            if q == "X": s.a[by + y, bx + x] = (*INK[g], 255)
    if g == 0 and k in (0, 2, 4):                                                                              # a hood up, or a cap; a headscarf; a cap and a mask pulled down
        s.rect(40, 0, 8, 8, coat); [s.rect(32 + q * 8, 8, 8, 3 if q == 1 else 8, coat) for q in range(4)]
        if k == 2: s.a[8:16, 32:64, 3] = 0; [s.rect(32 + q * 8, 8, 8, 3, coat) for q in range(4)]
    if g == 1 and k in (1, 3): s.rect(40, 0, 8, 8, FIELD[1]); [s.rect(32 + q * 8, 8, 8, 2, FIELD[1]) for q in range(4)]
    if g == 2 and k in (0, 2, 3):
        s.rect(40, 0, 8, 8, (206, 214, 210)); [s.rect(32 + q * 8, 8, 8, 2, (206, 214, 210)) for q in range(4)]
        if k != 0: s.rect(40, 13, 8, 3, (150, 178, 180))
    os.makedirs(R + "textures/entity/survivor", exist_ok=True); Image.fromarray(s.a.clip(0, 255).astype("uint8")).save(R + f"textures/entity/survivor/{GROUPS[g]}_{k}.png", optimize=True)


def people():
    for g in range(3):
        for k in range(5): person(g, k)


def main():
    H.NAMES.clear(); bases()
    p = R + "lang/en_us.json"; lang = json.load(open(p))
    for k, t in H.NAMES.items(): lang["block.backrooms.hall_" + k] = t
    im = Image.new("RGBA", (128, 128), (0, 0, 0, 0)); d = ImageDraw.Draw(im); d.polygon([(14, 26), (52, 18), (70, 30), (112, 22), (106, 60), (116, 96), (80, 108), (58, 98), (20, 110), (24, 70)], fill=(214, 200, 164)); d.line([(68, 30), (64, 100)], fill=(176, 160, 124), width=3)
    for a in range(5): d.line([(30 + a * 16, 40), (30 + a * 16, 92)], fill=(92, 96, 104), width=2); d.line([(28, 44 + a * 11), (100, 44 + a * 11)], fill=(92, 96, 104), width=2)
    d.line([(36, 88), (62, 66), (62, 50), (90, 46)], fill=(186, 52, 40), width=5); d.line([(84, 40), (96, 52)], fill=(186, 52, 40), width=5); d.line([(96, 40), (84, 52)], fill=(186, 52, 40), width=5)
    im.resize((32, 32), Image.LANCZOS).save(R + "textures/item/map_scrap.png")
    egg = Image.open(R + "textures/item/smiler_spawn_egg.png").convert("RGBA"); e = np.asarray(egg, float).copy(); l = e[..., :3].mean(-1, keepdims=True) / max(e[..., :3].mean(-1).max(), 1); e[..., :3] = np.array([196, 214, 70]) * (.35 + .75 * l)
    Image.fromarray(e.clip(0, 255).astype("uint8")).save(R + "textures/item/survivor_spawn_egg.png")
    for n in ("map_scrap", "survivor_spawn_egg"): w(R + f"models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"backrooms:item/{n}"}}); w(R + f"items/{n}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{n}"}})
    lang.update({"item.backrooms.map_scrap": "Scrap of a Map", "entity.backrooms.survivor": "Survivor", "item.backrooms.survivor_spawn_egg": "Survivor Spawn Egg"})
    open(p, "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
    for q in ("wither_immune", "dragon_immune"):
        p = ROOT + f"/src/main/resources/data/minecraft/tags/block/{q}.json"; d = json.load(open(p)); d["values"] += [x for x in ("backrooms:hall_" + k for k in H.NAMES) if x not in d["values"]]; json.dump(d, open(p, "w"), indent=1)


if __name__ == "__main__":
    main()
