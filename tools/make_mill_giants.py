#!/usr/bin/env python3
"""The Fisher Mill's giant boilers and steam generators: each drawn whole, many blocks long, then cut up into one model a block. What turns (flywheel, field, crank,
rods) is drawn on its own for the game to move. Also the fire door, the switchboard, coal, the steel grating, the fat steam pipe and its leaking joint.
Every name on them is made up. Run after make_mill_joints.py:  PYTHONPATH=tools python3 tools/make_mill_giants.py"""
import json, math, os, sys
import numpy as np
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(__file__))
import make_mill_objects as O, make_mill13 as M, make_mill_joints as J
from make_mill_objects import B, C, D, put, w, R, save, FONT, bolts, handwheel
from make_mill13 import metal, flat, clouds, over
O.rng = M.rng = M.P.rng = np.random.default_rng(6412)
UV = {"east": (2, 1), "west": (2, 1), "north": (0, 1), "south": (0, 1), "up": (0, 2), "down": (0, 2)}


# ------------------------------------------------------------------ pictures
def rivets(a, pts, r=1.6):
    yy, xx = np.mgrid[0:a.shape[0], 0:a.shape[1]]
    for x, y in pts:
        d = np.hypot(xx - x, yy - y); a[d < r + 1] *= .62; k = d < r; a[k] = np.clip(a[k] * 1.9 + 14 - ((yy - y)[k] * 7)[:, None], 0, 255)
    return a


def grime(a, k=.5, c=(40, 32, 26)): return over(a, np.clip(clouds(a.shape[0], 5) * 1.8 - .7, 0, 1) * k, c)


def pictures():
    n = 64; p = grime(metal((74, 58, 52), n, .3, .2, False)); p[0:2] *= .5; p[:, 0:2] *= .5; save("g_plate", rivets(p, [(x, 6) for x in range(6, 64, 10)] + [(6, y) for y in range(16, 64, 10)]))
    p = metal((62, 50, 46), n, .32, .2, False); save("g_band", rivets(p, [(x, y) for x in (16, 48) for y in range(4, 64, 8)]))
    save("g_green", grime(metal((46, 74, 62), n, .22, .16, False), .4)); save("g_cast", grime(metal((58, 60, 60), n, .24, .2, False), .4)); save("g_steel", grime(metal((150, 150, 146), n, .1, .1, False), .35))
    v = O.boards((104, 58, 38), n, 6, .3, .2) if hasattr(O, "boards") else metal((104, 58, 38)); save("g_lag", grime(v, .4)); save("g_concrete", grime(flat((132, 130, 124), n, .1, 5), .5, (84, 78, 70)))
    s = flat((196, 186, 160), n, .08, 4); s[:, ::16] *= .72; s[:, 1::16] *= .86; save("p_lag", grime(s, .5, (112, 88, 60)))                       # canvas lagging, painted over
    c = flat((26, 25, 27), n, .5, 14); g = np.random.default_rng(8); im = Image.fromarray(c.clip(0, 255).astype("uint8")); d = ImageDraw.Draw(im)
    for _ in range(120): x, y = g.uniform(0, n, 2); q = int(g.uniform(20, 66)); r = g.uniform(1.5, 4); d.polygon([(x + r * math.cos(t + g.uniform(-.4, .4)), y + r * math.sin(t)) for t in np.arange(0, 6.2, 1.2)], fill=(q, q, q + 3))
    save("g_coal", np.asarray(im, float)); t = metal((92, 90, 86), n, .3, .2, False); a = np.dstack([t, np.zeros((n, n))]); yy, xx = np.mgrid[0:n, 0:n]; a[(xx % 16 < 3) | (yy % 8 < 2)] = np.dstack([t, np.ones((n, n)) * 255])[(xx % 16 < 3) | (yy % 8 < 2)]; save("g_grate", a)
    m = flat((206, 204, 198), 128, .05, 3); k = np.asarray(Image.fromarray((clouds(128, 5) * 255).astype("uint8")), float) / 255; m = over(m, (np.abs(k - .5) < .018) * .6, (96, 98, 104)); save("g_marble", grime(m, .3, (120, 108, 88)))
    # a boiler's front, seen whole: plates, a ring of rivets, and the maker's plate
    n = 512; yy, xx = np.mgrid[0:n, 0:n] + .5; r = np.hypot(xx - 256, yy - 256); a = grime(np.asarray(Image.fromarray(np.tile(metal((66, 54, 50), 128, .24, .2, False), (4, 4, 1)).clip(0, 255).astype("uint8")), float), .5)
    a[np.abs(r - 214) < 2] *= .5; a[np.abs(yy - 150) < 2] *= .5; a[np.abs(yy - 250) < 2] *= .5
    rivets(a, [(256 + q * math.cos(t), 256 + q * math.sin(t)) for q in (234, 200) for t in np.arange(0, math.tau, math.tau / 56)] + [(x, y) for y in (138, 162) for x in range(90, 430, 20)], 3.4)
    im = Image.fromarray(a.clip(0, 255).astype("uint8")); d = ImageDraw.Draw(im); d.rounded_rectangle([162, 170, 350, 246], 8, fill=(120, 92, 48), outline=(52, 38, 24), width=4)
    for y, tx, z in ((173, "Clock Co.", 27), (203, "Boiler Works", 19), (225, "Seattle WA", 16)): f = FONT(z); d.text((256 - d.textlength(tx, font=f) / 2, y), tx, font=f, fill=(44, 32, 22))
    a = np.asarray(im, float); save("g_front", np.dstack([a, (r < 255) * 255.])); b = grime(a.copy(), .8); b[(yy > 164) & (yy < 252) & (np.abs(xx - 256) < 102)] = (66, 54, 50); save("g_back", np.dstack([b, (r < 255) * 255.]))
    # the generator's face: an iron ring, and the copper of its windings inside it
    a = np.asarray(Image.fromarray(np.tile(metal((50, 76, 66), 128, .2, .16, False), (4, 4, 1)).clip(0, 255).astype("uint8")), float); t = np.arctan2(yy - 256, xx - 256); rivets(a, [(256 + 236 * math.cos(q), 256 + 236 * math.sin(q)) for q in np.arange(0, math.tau, math.tau / 24)], 5)
    z = (r < 214) & (r > 172); cu = np.array((138, 84, 46)) * (.55 + .6 * np.abs(np.sin(t * 36)))[..., None]; a[z] = cu[z]; a[np.abs(r - 214) < 3] = (28, 26, 24); a[np.abs(r - 175) < 3] = (28, 26, 24); a = grime(a, .45)
    save("g_stator", np.dstack([a, ((r < 255) & (r > 172)) * 255.]))
    n = 64; fr = []                                                                                                                             # the fire, eight pictures of it, one under another
    g = np.random.default_rng(4); bed = g.random((9, 9, 8)); yy, xx = np.mgrid[0:n, 0:n]
    for k in range(8):
        f = np.zeros((n, n))
        for q in range(1, 5): f += (np.sin(xx * .11 * q + q * 2 + math.tau * k / 8) + np.sin(yy * .16 * q + math.tau * k * (1 + q % 2) / 8 + q)) / q
        f = (f - f.min()) / (f.max() - f.min()); f = np.clip(f * .8 + yy / n * .55 - .08, 0, 1); fr.append(np.dstack([np.clip(90 + f * 230, 0, 255), np.clip(f * 300 - 70, 0, 235), np.clip(f * 260 - 170, 0, 150)]))
    save("g_fire", np.vstack(fr)); json.dump({"animation": {"frametime": 3, "interpolate": True}}, open(O.OUT + "g_fire.png.mcmeta", "w"))


# ------------------------------------------------------------------ a thing bigger than a block, in sixteenths
class Giant:
    def __init__(self, name, nx, ny, nz): self.name, self.n, self.e, self.solid, self.skip = name, (nx, ny, nz), [], [], set()

    def box(self, x0, y0, z0, x1, y1, z1, t, skip="", hard=True):
        """A box, cut where the blocks meet, its picture running on from block to block."""
        a, b = (x0, y0, z0), (x1, y1, z1); cut = [[a[i]] + [q * 16 for q in range(-3, 30) if a[i] < q * 16 < b[i]] + [b[i]] for i in range(3)]; names = {"n": "north", "s": "south", "e": "east", "w": "west", "u": "up", "d": "down"}; gone = {names[k] for k in skip}
        for i in range(len(cut[0]) - 1):
            for j in range(len(cut[1]) - 1):
                for k in range(len(cut[2]) - 1):
                    f0, f1 = (cut[0][i], cut[1][j], cut[2][k]), (cut[0][i + 1], cut[1][j + 1], cut[2][k + 1]); lo = [math.floor((p + q) / 32) * 16 for p, q in zip(f0, f1)]; X0, Y0, Z0 = (f0[m] - lo[m] for m in range(3)); X1, Y1, Z1 = (f1[m] - lo[m] for m in range(3))
                    uv = {"south": (X0, 16 - Y1, X1, 16 - Y0), "north": (16 - X1, 16 - Y1, 16 - X0, 16 - Y0), "west": (Z0, 16 - Y1, Z1, 16 - Y0), "east": (16 - Z1, 16 - Y1, 16 - Z0, 16 - Y0), "up": (X0, Z0, X1, Z1), "down": (X0, 16 - Z1, X1, 16 - Z0)}
                    out = {"west": i == 0, "east": i == len(cut[0]) - 2, "down": j == 0, "up": j == len(cut[1]) - 2, "north": k == 0, "south": k == len(cut[2]) - 2}
                    fc = {n: {"uv": [round(v, 2) for v in uv[n]], "texture": "#" + t} for n in uv if out[n] and n not in gone}
                    if fc: self.e.append({"from": list(f0), "to": list(f1), "faces": fc})
        if hard: self.solid.append(("box", a, b))

    def tube(self, ax, p, q, r, a, b, t, n=24, th=1.5, hard=True, inside=False, step=16):
        self.e += staves(ax, p, q, r, a, b, t, n, th, inside, step)
        if hard: self.solid.append(("cyl", ax, p, q, r, a, b))

    def disc(self, face, p, q, r, at, t, both=False):
        """A round picture 2r across on a face, cut up block by block. p, q: its middle, across (x or z) and up."""
        us, vs = ([c - r] + [k * 16 for k in range(-3, 30) if c - r < k * 16 < c + r] + [c + r] for c in (p, q))
        for i in range(len(us) - 1):
            for j in range(len(vs) - 1):
                u0, u1, v0, v1 = us[i], us[i + 1], vs[j], vs[j + 1]; f = lambda v, c: (v - c + r) / (2 * r) * 16; fl = face in "en"
                uv = (16 - f(u1, p) if fl else f(u0, p), 16 - f(v1, q), 16 - f(u0, p) if fl else f(u1, p), 16 - f(v0, q)); self.e.append(D(face, u0, v0, u1, v1, at, t, [round(k, 3) for k in uv], both))

    def add(self, e): self.e += e
    def rod(self, ax, p, q, r, t, a, b, s=8, cap=None):
        k = a
        while k < b - .01: m = min(b, k + 16); self.e += C(ax, p, q, r, t, k, m, s, cap=cap, ends=("a" if k == a else "") + ("b" if m >= b - .01 else "")); k = m

    def write(self):
        cells = {}
        for q in self.e:
            q = json.loads(json.dumps(q)); c = tuple(max(0, min(self.n[i] - 1, int((q["from"][i] + q["to"][i]) // 32))) for i in range(3))
            for v in [q["from"], q["to"]] + ([q["rotation"]["origin"]] if "rotation" in q else []):
                for i in range(3): v[i] = round(v[i] - c[i] * 16, 3)
            assert min(q["from"]) >= -16 and max(q["to"]) <= 32, (self.name, c, q); cells.setdefault(c, []).append(q)
        g = np.zeros([4 * k for k in self.n], bool); X, Y, Z = np.meshgrid(*[np.arange(4 * k) * 4 + 2 for k in self.n], indexing="ij")
        for s in self.solid:
            if s[0] == "box": g |= np.logical_and.reduce([(Q > s[1][i] - 1.9) & (Q < s[2][i] + 1.9) for i, Q in enumerate((X, Y, Z))])
            else: i = "xyz".index(s[1]); P = (X, Y, Z); o = [k for k in range(3) if k != i]; g |= (np.hypot(P[o[0]] - s[2], P[o[1]] - s[3]) < s[4] + .5) & (P[i] > s[5]) & (P[i] < s[6])
        out, made = [], {}
        for x in range(self.n[0]):
            for y in range(self.n[1]):
                for z in range(self.n[2]):
                    k = (x, y, z); v = g[4 * x:4 * x + 4, 4 * y:4 * y + 4, 4 * z:4 * z + 4]
                    if k in self.skip or not (v.any() or k in cells): continue
                    key = json.dumps(cells.get(k, []))
                    if key not in made:
                        made[key] = len(made)
                        if k in cells: put(f"mill/giant/{self.name}_{made[key]}", cells[k])
                        else: w(R + f"models/block/mill/giant/{self.name}_{made[key]}.json", {"ambientocclusion": False, "textures": {"particle": O.T("g_cast")}, "elements": []})
                    out.append([x, y, z, made[key], boxes(v.copy())])
        w(R + f"blockstates/mill_giant_{self.name}.json", {"variants": {f"part={i}": J.use(f"mill/giant/{self.name}_{c[3]}") for i, c in enumerate(out)}})
        print(self.name, len(out), "blocks,", len(made), "models,", len(self.e), "pieces"); return {"size": list(self.n), "parts": [[*c[:3], c[4]] for c in out]}


def boxes(v):
    """What's solid in a block, in quarters, as few boxes as come easily."""
    out = []
    while v.any():
        x, y, z = np.argwhere(v)[0]; X, Y, Z = x + 1, y + 1, z + 1
        while Z < 4 and v[x, y, Z]: Z += 1
        while Y < 4 and v[x, Y, z:Z].all(): Y += 1
        while X < 4 and v[X, y:Y, z:Z].all(): X += 1
        v[x:X, y:Y, z:Z] = False; out.append([int(q) for q in (x, y, z, X, Y, Z)])
    return out


def radial(ax, p, q, r0, r1, half, a, b, deg, t, skip=(), uv=None):
    """A bar standing out from an axis at an angle: from r0 to r1, 2 half wide."""
    base = round(deg / 90) * 90; rest = deg - base; u = (round(math.cos(math.radians(base))), round(math.sin(math.radians(base)))); m = (r0 + r1) / 2; c = (p + m * math.cos(math.radians(deg)), q + m * math.sin(math.radians(deg)))
    h = ((r1 - r0) / 2, half) if u[0] else (half, (r1 - r0) / 2); i = "xyz".index(ax); o = [(i + 1) % 3, (i + 2) % 3]; lo, hi = [0, 0, 0], [0, 0, 0]; lo[i], hi[i] = a, b
    for k in (0, 1): lo[o[k]], hi[o[k]] = c[k] - h[k], c[k] + h[k]
    names = (("west", "east"), ("down", "up"), ("north", "south")); outer = names[o[0]][u[0] > 0] if u[0] else names[o[1]][u[1] > 0]; inner = names[o[0]][u[0] < 0] if u[0] else names[o[1]][u[1] < 0]
    e = B(*lo, *hi, t); org = [0, 0, 0]; org[i] = (a + b) / 2; org[o[0]], org[o[1]] = c
    if abs(rest) > .01: e["rotation"] = {"origin": [round(v, 3) for v in org], "axis": ax, "angle": round(rest, 3)}
    for k, n in (("in", inner), ("out", outer)):
        if k in skip: e["faces"].pop(n)
    if "ends" in skip: [e["faces"].pop(n) for n in names[i]]
    if "sides" in skip: [e["faces"].pop(n) for n in list(e["faces"]) if n not in (inner, outer) + names[i]]
    if uv and outer in e["faces"]:
        L, W = uv; f = e["faces"][outer]; wide = min(16, 2 * half); long_ = min(16, b - a); v0 = W % 16.001 if W % 16 + wide <= 16 else 16 - wide; u0 = L % 16 if L % 16 + long_ <= 16 else 0
        axis_u = {"x": outer in ("up", "down", "north", "south"), "y": False, "z": outer in ("west", "east")}[ax]; f["uv"] = [round(k, 2) for k in ((u0, v0, u0 + long_, v0 + wide) if axis_u else (v0, u0, v0 + wide, u0 + long_))]
    return e


def staves(ax, p, q, r, a, b, t, n=24, th=1.5, inside=False, step=16):
    """Something round and big, made like a barrel. p, q: its middle on the two other axes, in the order that turns to the right (y z, z x, x y)."""
    half = r * math.tan(math.pi / n); out = []; cuts = [a] + [k for k in range(-160, 400, step) if a < k < b] + [b]
    for k in range(n):
        for j in range(len(cuts) - 1):
            skip = () if inside else ("in",); e = radial(ax, p, q, r - th, r, half, cuts[j], cuts[j + 1], k * 360 / n, t, skip + ("sides",), (cuts[j], k * 2 * half)); i = "xyz".index(ax); names = (("west", "east"), ("down", "up"), ("north", "south"))[i]
            if j > 0: e["faces"].pop(names[0])
            if j < len(cuts) - 2: e["faces"].pop(names[1])
            out.append(e)
    return out


# ------------------------------------------------------------------ the boiler: 11 long (its front to the east), 5 wide, its flue up to a ceiling 10 up
def boiler():
    g = Giant("boiler", 11, 10, 5); cy, cz = 46, 40
    for x in (26, 126): g.box(x, 0, 8, x + 18, 14, 72, "g_concrete", "d"); g.box(x + 2, 14, 8, x + 16, 26, 22, "g_concrete", "d"); g.box(x + 2, 14, 58, x + 16, 26, 72, "g_concrete", "d")
    g.tube("x", cy, cz, 38, 8, 164, "g_plate"); g.disc("w", cz, cy, 38, 8, "g_back"); g.disc("e", cz, cy, 38, 164, "g_front")
    for x in (7, 60, 111, 158): g.tube("x", cy, cz, 39.6, x, x + 7, "g_band", th=2.2, hard=False)
    g.tube("y", cz, 24, 15, 78, 160, "g_cast", 12, hard=True)
    for y in (84, 118, 152): g.tube("y", cz, 24, 16.4, y, y + 4, "g_band", 12, 2, False)
    g.box(6, 70, 22, 42, 86, 58, "g_cast", "d")                                                                                              # the smoke box the flue stands on
    g.tube("y", cz, 88, 14, 80, 99, "g_plate", 12); g.tube("y", cz, 88, 15.6, 97, 100, "g_band", 12, 16, False, False); g.add([D("u", 78, 30, 98, 50, 100.05, "g_cast")]); g.rod("y", 88, cz, 6, "p_lag", 100, 112, 16); g.rod("y", 88, cz, 8.4, "iron", 107, 109.5, 16)
    g.add([q for k in range(8) for q in bolts("u", [(88 + 11 * math.cos(k * math.pi / 4), cz + 11 * math.sin(k * math.pi / 4))], 100, "dark", .8)])
    g.rod("y", 130, cz, 5, "brass", 82, 92, 16); g.rod("y", 130, cz, 3, "brass", 92, 99); g.box(126, 99, 38.8, 158, 100.6, 41.2, "bare", hard=False); g.rod("y", 155, cz, 4.4, "g_cast", 90, 99, 16)          # the safety valve: a lever with a weight on it
    g.box(60, 84, 34, 72, 86, 46, "g_cast", "d", False); g.add(handwheel("y", 66, cz, 5, 93, "red", "wheel_red")); g.rod("y", 66, cz, 1, "bare", 86, 94)
    for z in (17, 63):                                                                                                                         # water gauges, each a glass between two brass cocks
        g.rod("y", 168.5, z, 1.1, "glass", 44, 62); [g.rod("x", y, z, 1.8, "brass", 164, 170.5) for y in (43, 63)]; [g.rod("y", 168.5, z, 1.9, "brass", y - 2, y + 2) for y in (43, 63)]; g.rod("z", 170.5, 43, .7, "bare", z - 4, z + 4); g.rod("y", 168.5, z, .8, "brass", 34, 41)
    g.box(164, 4, 26, 167, 13, 54, "iron", "w", False); g.box(167, 5.4, 28, 168, 11.6, 52, "dark", "w", False); g.add([B(168, 7.6, 37, 169.4, 9, 43, "bare")])                                                 # the ash door
    g.rod("x", 76, cz, 4, "brass", 163, 169, 16); g.add(handwheel("x", 76, cz, 6.4, 171, "red", "wheel_red")); g.rod("x", 76, cz, 1, "bare", 169, 172)
    for z in (6, 74): g.rod("y", 60 if z < 40 else 100, z, 2.2, "rust", 0, 38); g.rod("x", 38, z, 2.2, "rust", 58 if z < 40 else 98, 154); g.rod("x", 38, z, 3, "iron", 150, 152.5)
    g.skip.add((10, 1, 2)); return g


# ------------------------------------------------------------------ the generator: a steam engine 16 long with a flywheel 8 across and an alternator on its shaft
SY, SZ, WHEEL = 52, 168, 51
def engine():
    g = Giant("engine", 7, 8, 16); cx = 24
    g.box(4, 0, 6, 42, 9, 200, "g_green", "d"); g.box(1, 0, 4, 44, 3, 202, "g_concrete", "d", False); g.box(62, 0, 112, 111, 7, 224, "g_green", "d"); g.box(60, 0, 110, 112, 3, 226, "g_concrete", "d", False)
    g.tube("z", cx, SY, 20, 16, 70, "g_lag", 16); g.disc("n", cx, SY, 20, 12, "g_back")
    for z in (12, 68): g.tube("z", cx, SY, 22, z, z + 6, "g_green", 16, 22 if z > 60 else 3, False)
    for z in (28, 41, 54): g.tube("z", cx, SY, 20.7, z, z + 2, "brass", 16, 1.2, False)
    g.add([q for k in range(12) for z, f in ((12, "n"), (74, "s")) for q in bolts(f, [(cx + 18.6 * math.cos(k * math.pi / 6), SY + 18.6 * math.sin(k * math.pi / 6))], z, "bare", 1)])
    for z in (18, 58): g.box(9, 9, z, 39, 33, z + 12, "g_green", "d")
    g.box(10, 70, 24, 38, 90, 60, "g_green", "d"); g.box(8, 88, 22, 40, 92, 62, "g_cast"); g.add([q for x in (12, 24, 36) for z in (25, 59) for q in bolts("u", [(x, z)], 92, "bare", 1)]); g.rod("y", 24, 40, 6, "p_lag", 92, 96, 16); g.rod("y", 24, 40, 8, "iron", 92, 93.6, 16)
    g.rod("z", 36, 78, 1.2, "g_steel", 60, 130); g.box(34, 74, 126, 38, 80, 132, "bare", hard=False); g.rod("z", 37, 66, .9, "g_steel", 74, 150)                                                                    # valve rods
    g.box(12, 34, 74, 36, 39, 132, "g_green"); g.box(12, 65, 74, 36, 70, 132, "g_green"); g.box(12, 39, 74, 15, 65, 80, "g_green", hard=False); g.box(33, 39, 74, 36, 65, 80, "g_green", hard=False); g.box(13, 9, 122, 35, 34, 132, "g_green", "du")   # what the crosshead slides between
    for x in (13, 33): g.box(x, 39, 127, x + 2, 65, 132, "g_green", hard=False)
    for x0, x1 in ((34, 43), (99, 110)): g.box(x0, 7, SZ - 24, x1, 26, SZ + 24, "g_green", "d"); g.box(x0, 26, SZ - 16, x1, 46, SZ + 16, "g_green", "d"); g.tube("x", SY, SZ, 13, x0 - .5, x1 + .5, "g_cast", 12, 13); g.add(C("y", (x0 + x1) / 2, SZ, 1.6, "brass", 65, 69) + [q for z in (SZ - 14, SZ + 14) for q in bolts("u", [((x0 + x1) / 2, z)], 46, "bare", 1.4)])
    g.rod("x", SY, SZ, 6, "g_steel", 26, 111, 16)
    g.tube("x", SY, SZ, 56, 66, 94, "g_green", 24, 3); g.disc("w", SZ, SY, 56, 66, "g_stator"); g.disc("e", SZ, SY, 56, 94, "g_stator"); g.e += staves("x", SY, SZ, 39, 66, 94, "g_cast", 24, 1, True)
    for x in (65, 93): g.tube("x", SY, SZ, 57.4, x, x + 2, "g_cast", 24, 3, False)
    g.box(67, 0, SZ - 62, 93, 16, SZ - 40, "g_green", "d"); g.box(67, 0, SZ + 40, 93, 16, SZ + 62, "g_green", "d"); g.box(72, 104, SZ - 10, 88, 114, SZ + 10, "g_green", "d", False); g.add([D("e", SZ - 8, 105, SZ + 8, 113, 88.1, "plate_yellow")]); g.tube("y", SZ, 80, 4, 114, 120, "g_cast", 8, hard=False)
    for z in (104, 110, 116): g.rod("y", 104, z, 1.7, "rubber", 6, 28); g.rod("x", 28, z, 1.7, "rubber", 92, 104)
    g.solid.append(("cyl", "x", SY, SZ, 63, 45, 57))                                                                                           # the flywheel, which is drawn turning
    g.rod("y", 14, 66, 1, "bare", 70, 100); g.add(C("y", 14, 66, 3, "brass", 88, 90) + [q for d in (-1, 1) for q in O.bar("z", 66, 74, 14, 98, .7, "brass", ("x", 40 * d, (14, 98, 66)))[:1]] + [q for z in (59, 73) for q in J.ball(14, 93, z, 2.4)])   # the governor
    for z in (20, 90, 150, 190): g.add(C("y", 6.5, z, 1.4, "brass", 9, 13))
    for z in (100, 236): [g.rod("y", x, z, 1.1, "yellow", 0, 18) for x in (43, 59)]; g.rod("x", 17, z, 1, "yellow", 43, 59); g.rod("x", 10, z, .8, "yellow", 43, 59)
    return g


def moving():
    """What turns or slides, each round the middle of a block and small enough for a block's model; the game draws them bigger again."""
    k = 128 / 48; e = staves("x", 8, 8, 23.75, 8 - 6.6 / k, 8 + 6.6 / k, "g_green", 24, 3, True) + staves("x", 8, 8, 23.9, 8 - 4 / k, 8 + 4 / k, "g_steel", 24, .3) + staves("x", 8, 8, 5.2, 8 - 8 / k, 8 + 8 / k, "g_cast", 12, 5.2)
    e += [radial("x", 8, 8, 4.4, 21.4, 1.5, 8 - 3 / k, 8 + 3 / k, d * 60 + 15, "g_green") for d in range(6)] + [radial("x", 8, 8, 19.6, 21.4, 2.6, 8 - 4.4 / k, 8 + 4.4 / k, d * 60 + 15, "g_cast") for d in range(6)]; put("mill/giant/move_0", e)
    k = 2.; e = staves("x", 8, 8, 13, 8 - 11 / k, 8 + 11 / k, "g_cast", 16, 2.4, True) + [radial("x", 8, 8, 3, 11, 1.4, 8 - 6 / k, 8 + 6 / k, d * 60, "g_cast") for d in range(6)]                                       # the field: sixteen poles
    for d in range(16): e += [radial("x", 8, 8, 12.8, 17.4, 1.7, 8 - 10 / k, 8 + 10 / k, d * 22.5, "wire" if os.path.exists(O.OUT + "wire.png") else "brass"), radial("x", 8, 8, 17.4, 18.7, 2.4, 8 - 12 / k, 8 + 12 / k, d * 22.5, "g_steel")]
    put("mill/giant/move_1", e)
    k = 1.5; e = staves("x", 8, 8, 28 / k, 8 - 4 / k, 8 + 4 / k, "g_cast", 24, 28 / k) + [radial("x", 8, 8, 10 / k, 27 / k, 7, 8 - 5 / k, 8 + 5 / k, 270 + s, "g_green") for s in (-24, 24)] + C("x", 8, 8, 6, "g_steel", 8 - 6 / k, 8 + 6 / k, 16) + C("x", 8, 8 + 22 / k, 3, "g_steel", 8 - 12 / k, 8 + 5 / k, 16); put("mill/giant/move_2", e)
    k = 2.; e = [B(6.8, 6.4, -6, 9.2, 9.6, 10, "g_steel"), B(6.8, 6.4, 10, 9.2, 9.6, 26, "g_steel")] + staves("x", 8, 27, 4, 6.2, 9.8, "g_steel", 12, 4) + staves("x", 8, -8, 3.4, 6.2, 9.8, "g_steel", 12, 3.4) + C("x", 8, 27, 2.6, "brass", 6, 10, 8) + C("x", 8, -8, 2, "brass", 6, 10, 8); put("mill/giant/move_3", e)
    e = [B(4.4, 2.2, 3, 11.6, 13.8, 13, "g_cast"), B(3.6, 1.7, 2.4, 12.4, 2.6, 13.6, "brass"), B(3.6, 13.4, 2.4, 12.4, 14.3, 13.6, "brass")] + C("z", 8, 8, 1.9, "g_steel", -15.9, -1) + C("z", 8, 8, 1.9, "g_steel", -1, 3); put("mill/giant/move_4", e)
    w(R + "blockstates/mill_engine_part.json", {"variants": {f"part={i}": J.use(f"mill/giant/move_{i}") for i in range(5)}})


# ------------------------------------------------------------------ what you use
FACE = (("north", 0), ("east", 90), ("south", 180), ("west", 270))
def firebox():
    """The fire door, north; the boiler's front is at 12. fuel 0 to 4, and how far the needle's come up, 0 to 3."""
    ring = staves("z", 8, 6, 14, 8.4, 12.4, "g_cast", 16, 3.4, True) + [q for d in range(12) for q in bolts("n", [(8 + 12.4 * math.cos(d * math.pi / 6 + .26), 6 + 12.4 * math.sin(d * math.pi / 6 + .26))], 8.4, "bare", .7)]
    for s in (-1, 1):                                                                                                                         # its two doors, folded back
        x = 8 + s * 13.4; a, b = sorted((x, x + s * 1.4)); ring += [B(a, -3.4, -1.6, b, 15.4, 8.6, "g_cast"), B(a - .4, -.6, -2, b + .4, 1.2, 9.4, "iron"), B(a - .4, 10.8, -2, b + .4, 12.6, 9.4, "iron")] + C("y", x + s * .4, 9.2, 1, "bare", -4, 16) + C("z", x + s * 1.2, 6, .7, "bare", -4.4, -1)
    ring += C("z", 8, 25.4, 5.6, "brass", 9.4, 12.2, 16) + [D("n", 3.4, 20.8, 12.6, 30, 9.34, "gauge")] + C("y", 8, 11, 1, "brass", 18.6, 21) + [B(2, -9.6, 3, 14, -8.4, 12, "tread_plate")]
    hole = lambda t: [D("n", -3, -5, 19, 17, 12.3, t)]
    put("mill/firebox", ring)
    put("mill/firebox_cold", hole("black")); put("mill/firebox_lit", hole("g_fire") + [B(-1.6, -4, 9, 17.6, -.4, 12.2, "g_fire", "s")])
    for k in range(1, 5): put(f"mill/firebox_coal{k}", [q for j in range(k) for q in (B(-1 + j * .7 + (j % 2) * 5, -5 + j * 1.6, 9 + j * .3, 11 + j * .7 + (j % 2) * 4, -3 + j * 1.7, 12.2, "g_coal", "s"),)])
    for k, a in enumerate((-45, -20, 12, 44)): put(f"mill/firebox_needle{k}", [B(7.7, 25, 8.9, 8.3, 29.2, 9.2, "red", "", ("z", a, (8, 25.4, 9))), B(7.3, 24.7, 8.8, 8.7, 26.1, 9.25, "dark")])
    parts = [{"when": {"facing": f}, "apply": J.use("mill/firebox", 0, y)} for f, y in FACE]
    for f, y in FACE:
        parts += [{"when": {"facing": f, "fuel": "0|1|2|3"}, "apply": J.use("mill/firebox_cold", 0, y)}, {"when": {"facing": f, "fuel": "4"}, "apply": J.use("mill/firebox_lit", 0, y)}] + [{"when": {"facing": f, "heat": str(k)}, "apply": J.use(f"mill/firebox_needle{k}", 0, y)} for k in range(4)] + [{"when": {"facing": f, "fuel": str(k)}, "apply": J.use(f"mill/firebox_coal{k}", 0, y)} for k in (1, 2, 3)]
    w(R + "blockstates/mill_firebox.json", {"multipart": parts})


def board():
    """The switchboard: two marble slabs in an iron frame, dials, and one big knife switch."""
    e = [B(x, 0, 9, x + 1.4, 32, 11.4, "iron") for x in (-8, 22.6)] + [B(-8, 30.6, 8.6, 24, 32, 11.6, "iron"), B(-8, 5, 8.8, 24, 6.4, 11.4, "iron"), B(-6.6, 6.4, 9.4, 8, 18, 10.8, "g_marble"), B(8, 6.4, 9.4, 22.6, 18, 10.8, "g_marble"), B(-6.6, 18.2, 9.4, 8, 30.6, 10.8, "g_marble"), B(8, 18.2, 9.4, 22.6, 30.6, 10.8, "g_marble")]
    for x in (-2, 18): e += C("z", x, 25, 4.2, "brass", 8.2, 9.4, 16) + [D("n", x - 3.6, 21.4, x + 3.6, 28.6, 8.14, "gauge")]
    e += C("z", 8, 25.6, 3, "brass", 8.4, 9.4, 16) + [D("n", 5.4, 23, 10.6, 28.2, 8.34, "gauge"), D("n", 3, 6.8, 13, 9.4, 9.36, "plate_yellow")] + handwheel("z", -2, 12.4, 3.8, 7.6, "red", "wheel_red") + C("z", -2, 12.4, .8, "bare", 7, 9.4)
    for x in (15.6, 19.4): e += [B(x - .8, 16.2, 7.6, x + .8, 17.6, 9.4, "brass"), B(x - .8, 9, 7.6, x + .8, 10.4, 9.4, "brass")]
    e += [B(-7, 0, 11.4, -5.6, 1.4, 18, "iron"), B(21.6, 0, 11.4, 23, 1.4, 18, "iron")] + C("y", 2, 12, .8, "rubber", 0, 14) + C("y", 14, 12, .8, "rubber", 0, 14); put("mill/engine_panel", e)
    put("mill/engine_panel_off", [B(x - .45, 9.6, 2, x + .45, 10.6, 8.6, "brass") for x in (15.6, 19.4)] + [B(15, 9.4, 1.2, 20, 10.8, 2.4, "dark")]); put("mill/engine_panel_on", [B(x - .45, 9.6, 7.2, x + .45, 17.4, 8, "brass") for x in (15.6, 19.4)] + [B(15, 14, 5.8, 20, 15.4, 7.2, "dark")] + [B(7.2, 20.4, 8.6, 8.8, 22, 9.4, "lamp_on")])
    w(R + "blockstates/mill_engine_panel.json", {"multipart": [{"when": {"facing": f}, "apply": J.use("mill/engine_panel", 0, y)} for f, y in FACE] + [{"when": {"facing": f, "on": o}, "apply": J.use("mill/engine_panel_" + n, 0, y)} for f, y in FACE for o, n in (("true", "on"), ("false", "off"))]})


def rest():
    r = np.random.default_rng(5)
    for k in range(1, 5):
        h = 3.2 * k; e = [B(0, 0, 0, 16, h * .55, 16, "g_coal", "d")] + [B(1 + j, h * .55 * 1, 1 + j * .7, 15 - j, h * (.55 + .12 * (j + 1)), 15 - j * .8, "g_coal", "d") for j in range(3)]
        for _ in range(7 + 3 * k): x, z, s = r.uniform(.5, 12.5), r.uniform(.5, 12.5), r.uniform(1.4, 3); y = h * (.5 + .4 * (1 - max(abs(x + s / 2 - 8), abs(z + s / 2 - 8)) / 8)); e.append(B(x, y, z, x + s, y + s * .8, z + s, "g_coal", "", ("y", float(r.choice([-22.5, 22.5, 45, 0])), (x + s / 2, y, z + s / 2))))
        put(f"mill/coal_{k}", e)
    w(R + "blockstates/mill_coal.json", {"variants": {f"heap={k}": [J.use(f"mill/coal_{k}", 0, y) for y in (0, 90, 180, 270)] for k in range(1, 5)}})
    e = [B(0, 11.5, z, 16, 15.2, z + 1, "iron", "ud") for z in (0, 7.5, 15)] + [B(x, 11.5, 0, x + 1, 15.4, 16, "iron", "ns") for x in (0, 15)] + [D("u", 0, 0, 16, 16, 16, "g_grate", both=True), D("u", 0, 0, 16, 16, 15.2, "g_grate", both=True)]; put("mill/grating", e); w(R + "blockstates/mill_grating.json", {"variants": {"": J.use("mill/grating")}})
    for ax in "xyz":
        for k in range(3): put(f"mill/steam_main_{ax}{k or ''}", O.round_pipe(ax, "p_lag", 5.5, k))
    J.joints("mill_steam_main", "steam_main", {ax: [{**J.use(f"mill/steam_main_{ax}"), "weight": 4}] + [J.use(f"mill/steam_main_{ax}{k}") for k in (1, 2)] for ax in "xyz"}, J.arm("p_lag", 5.5), J.core("p_lag", 5.5))
    e = C("y", 8, 8, 5.5, "p_lag", 0, 5, 16) + C("y", 8, 8, 5.5, "p_lag", 11.6, 16, 16) + C("y", 8, 8, 4.6, "rust", 5, 11.6, 16) + C("y", 8, 8, 7.4, "g_cast", 5, 7, 16) + C("y", 8, 8, 7.4, "g_cast", 9.2, 11.2, 16) + C("y", 8, 8, 5.4, "rubber", 7, 9.2, 16)
    e += [q for d in range(8) for q in C("y", 8 + 6.5 * math.cos(d * math.pi / 4 + .39), 8 + 6.5 * math.sin(d * math.pi / 4 + .39), .5, "bare", 4.3, 11.9)] + [B(6, 7.4, 2.2, 10.4, 8.9, 3.2, "black"), D("n", 5.4, 0, 10.6, 5, 2.44, "rust")]; put("mill/steam_joint", e)
    w(R + "blockstates/mill_steam_joint.json", {"variants": {f"facing={f}": J.use("mill/steam_joint", 0, y) for f, y in FACE}})


NAMES = {"mill_giant_boiler": "Giant Boiler", "mill_giant_engine": "Giant Steam Generator", "mill_engine_part": "Engine Part", "mill_firebox": "Fire Door", "mill_engine_panel": "Generator Switchboard", "mill_coal": "Coal Heap",
         "mill_grating": "Steel Grating", "mill_steam_main": "Steam Main", "mill_steam_joint": "Leaking Steam Joint"}
ITEM = {"mill_giant_boiler": "mill/steam_main_y", "mill_giant_engine": "mill/giant/move_0", "mill_engine_part": "mill/giant/move_2", "mill_firebox": "mill/firebox", "mill_engine_panel": "mill/engine_panel", "mill_coal": "mill/coal_4", "mill_grating": "mill/grating", "mill_steam_main": "mill/steam_main_y", "mill_steam_joint": "mill/steam_joint"}


def main():
    os.makedirs(R + "models/block/mill/giant", exist_ok=True)
    for f in os.listdir(R + "models/block/mill/giant"): os.remove(R + "models/block/mill/giant/" + f)
    pictures(); d = {"boiler": boiler().write(), "engine": engine().write()}; json.dump(d, open(M.ROOT + "/src/main/resources/data/backrooms/mill_giants.json", "w"), separators=(",", ":"))
    moving(); firebox(); board(); rest()
    p = R + "lang/en_us.json"; lang = json.load(open(p)); lang.update({"block.backrooms." + k: v for k, v in NAMES.items()}); open(p, "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
    for k, v in ITEM.items(): w(R + f"items/{k}.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/" + v}})
    for q in ("wither_immune", "dragon_immune"):
        p = M.ROOT + f"/src/main/resources/data/minecraft/tags/block/{q}.json"; t = json.load(open(p)); t["values"] += ["backrooms:" + x for x in NAMES if "backrooms:" + x not in t["values"]]; json.dump(t, open(p, "w"), indent=1)


if __name__ == "__main__": main()
