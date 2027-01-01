"""Builds machinery out of boxes and bakes it: every face gets its own patch of texture, with the material drawn at one scale all over,
worn edges, grime where things meet, and the shade each part throws on the next (tools/make_gate.py uses it for the RDD).

A Kit holds boxes (in sixteenths of a block, front to the north). bake() paints them; json_model() writes what stands still as a block
model; mesh() writes what moves (and the finished ring) for net.lal.backrooms.gate.client.GateMesh; draw() makes a picture without the game.
"""
import json, math, os, struct, zlib
os.environ.setdefault("OPENBLAS_NUM_THREADS", "1")
import numpy as np
from PIL import Image

R = "src/main/resources/assets/backrooms/"
FACES = ("north", "south", "east", "west", "up", "down")
NOR = dict(north=(0, 0, -1), south=(0, 0, 1), east=(1, 0, 0), west=(-1, 0, 0), up=(0, 1, 0), down=(0, -1, 0))
rng0 = np.random.default_rng(1911)


def _tile(n, s):
    a = rng0.random((s, s)); b = np.asarray(Image.fromarray((np.tile(a, (3, 3)) * 255).astype(np.uint8)).resize((n * 3, n * 3), Image.BICUBIC), float) / 255
    return b[n:2 * n, n:2 * n]


NOISE = {s: _tile(256, s) for s in (8, 16, 32, 64, 128)}
GRAIN = rng0.random((256, 256))


def noise(s, u, v, o): return NOISE[s][(v.astype(int) + o * 37) % 256, (u.astype(int) + o * 91) % 256]


def grain(u, v, o): return GRAIN[(v.astype(int) + o * 53) % 256, (u.astype(int) + o * 17) % 256]


def turn(axis, deg):
    c, s = math.cos(math.radians(deg)), math.sin(math.radians(deg))
    return np.array({"x": [[1, 0, 0], [0, c, -s], [0, s, c]], "y": [[c, 0, s], [0, 1, 0], [-s, 0, c]], "z": [[c, -s, 0], [s, c, 0], [0, 0, 1]]}[axis])


class Box:
    __slots__ = ("f", "t", "rot", "mat", "grp", "lit", "taper", "M", "O", "seed")

    def __init__(self, f, t, mat, rot=(), grp="still", lit=None, taper=0):
        self.f, self.t = np.minimum(f, t).astype(float), np.maximum(f, t).astype(float)
        self.mat = mat if isinstance(mat, dict) else {n: mat for n in FACES}
        self.rot, self.grp, self.lit, self.taper = list(rot), grp, lit, taper
        M, O = np.eye(3), np.zeros(3)
        for ax, deg, o in self.rot:                                                # applied one after the other
            T = turn(ax, deg); o = np.array(o, float); M, O = T @ M, T @ (O - o) + o
        self.M, self.O = M, O

    def world(self, p):
        if self.taper: p = p.copy(); p[..., 0] = p[..., 0] * p[..., 1] / self.taper
        return p @ self.M.T + self.O

    def local(self, p): return (p - self.O) @ self.M


class Kit:
    def __init__(self, name, mats, px=4):
        self.name, self.mats, self.px, self.b, self.grp, self.info, self.faces = name, mats, px, [], "still", {}, []
        self._rot = []

    # ---- shapes ---------------------------------------------------------------------------------------------------------------
    def group(self, g, **info):
        """What follows belongs to this group. info: pivot (sixteenths), axis, speed, amp: how GateMesh moves it."""
        self.grp = g; self.info.setdefault(g, info); return self

    def box(self, x0, y0, z0, x1, y1, z1, mat, rot=(), lit=None, taper=0):
        r = [rot] if rot and isinstance(rot[0], str) else list(rot)
        self.b.append(Box((x0, y0, z0), (x1, y1, z1), mat, r + self._rot, self.grp, lit, taper)); return self

    def under(self, *rot): self._rot = list(rot); return self                     # everything after is turned by these as well

    def cyl(self, axis, a, b, r, p0, p1, mat, cap=None, sides=8, lit=None, off=0):
        """A round thing lying along an axis; (a, b) is its middle in the other two (x: y,z  y: x,z  z: x,y)."""
        k, half = sides // 2, r * math.tan(math.pi / sides)
        for i in range(k):
            e = .01 * i * (1 if r > 1 else .5)                                      # (so the ends don't lie in one plane and flicker)
            m = mat if isinstance(mat, dict) else {n: mat for n in FACES}
            if axis == "y": o = (a, 0, b); q = (a - half, p0 + e, b - r, a + half, p1 - e, b + r); drop = ("east", "west"); ends = ("up", "down")
            elif axis == "x": o = (0, a, b); q = (p0 + e, a - r, b - half, p1 - e, a + r, b + half); drop = ("north", "south"); ends = ("east", "west")
            else: o = (a, b, 0); q = (a - half, b - r, p0 + e, a + half, b + r, p1 - e); drop = ("east", "west"); ends = ("north", "south")
            m = {n: None if n in drop else cap or m[n] if n in ends else m[n] for n in FACES}
            self.box(*q, m, (axis, 180 / k * i + off, o) if i or off else (), lit)
        return self

    def tube(self, pts, r, mat, joint=None, sides=6):
        """Pipe or cable through points, each stretch along one axis or slanting in one plane; a joint at every bend."""
        for p, q in zip(pts, pts[1:]):
            p, q = np.array(p, float), np.array(q, float); d = q - p; n = np.abs(d) > 1e-6
            if n.sum() == 1:
                i = int(np.argmax(n)); o = [k for k in range(3) if k != i]; lo, hi = min(p[i], q[i]), max(p[i], q[i])
                self.cyl("xyz"[i], p[o[0]], p[o[1]], r, lo, hi, mat, sides=sides)
            else:
                L = float(np.linalg.norm(d)); c = (p + q) / 2; i = int(np.argmin(np.abs(d))); x, y = [(1, 2), (2, 0), (0, 1)][i]
                ang = math.degrees(math.atan2(d[y], d[x])); f, t = c - r * .9, c + r * .9; f[x], t[x] = c[x] - L / 2, c[x] + L / 2
                self.box(*f, *t, mat, ("xyz"[i], ang, tuple(c)))
        for p in pts[1:-1]: k = r * 1.12; self.box(p[0] - k, p[1] - k, p[2] - k, p[0] + k, p[1] + k, p[2] + k, joint or mat)
        return self

    def bolt(self, face, x, y, z, s=.9, h=.45, mat="bolt"):
        """A hex head standing on a surface."""
        k = s / 2; n = NOR[face]; i = int(np.argmax(np.abs(n))); c = [x, y, z]
        for a in (0, 60, 120) if s >= 1.6 else (30,):
            f, t = [v - k for v in c], [v + k for v in c]
            f[i], t[i] = sorted((c[i], c[i] + n[i] * (h + a * .0004)))
            if s >= 1.6: j = (i + 1) % 3; f[j], t[j] = c[j] - k * .577, c[j] + k * .577
            self.box(*f, *t, mat, ("xyz"[i], a, (x, y, z)))
        return self

    def bolts(self, face, pts, **k):
        for p in pts: self.bolt(face, *p, **k)
        return self

    # ---- painting -------------------------------------------------------------------------------------------------------------
    def _face(self, b, n):
        f, t = b.f, b.t; i = int(np.argmax(np.abs(NOR[n]))); w = [t[k] - f[k] for k in range(3)]
        su, sv = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}[n]
        U, V = w[su], w[sv]
        o = f.copy(); o[i] = t[i] if n in ("east", "south", "up") else f[i]; du, dv = np.zeros(3), np.zeros(3)
        if n in ("north", "east"): o[su] = t[su]; du[su] = -1
        else: du[su] = 1
        if n == "up": dv[sv] = 1
        else: o[sv] = t[sv]; dv[sv] = -1
        return o, du, dv, U, V

    def bake(self, extra=(), ao=1.0, reach=7.0, fine=1.3):
        """extra: boxes that shade these but aren't part of them."""
        D = self.px; self.faces = []
        for k, b in enumerate(self.b):
            b.seed = zlib.crc32(f"{self.name}{k}".encode()) % 9973
            for n in FACES:
                m = b.mat.get(n)
                if m is None: continue
                o, du, dv, U, V = self._face(b, n)
                if U < 1e-6 or V < 1e-6: continue
                nu, nv = max(1, round(U * D)), max(1, round(V * D)); gu, gv = np.meshgrid((np.arange(nu) + .5) / nu * U, (np.arange(nv) + .5) / nv * V)
                N = b.M @ np.array(NOR[n], float)
                self.faces.append(dict(b=b, n=n, m=m, N=N, U=U, V=V, gu=gu, gv=gv, nu=nu, nv=nv, c=[b.world(o + du * U * x + dv * V * y) for x, y in ((0, 0), (0, 1), (1, 1), (1, 0))]))
        for f in self.faces:                                                      # shade is worked out at points a little apart, and smoothed between them
            su, sv = max(1, min(f["nu"], math.ceil(f["U"] * fine))), max(1, min(f["nv"], math.ceil(f["V"] * fine))); f["su"], f["sv"] = su, sv
            s, t_ = np.meshgrid((np.arange(su) + .5) / su, (np.arange(sv) + .5) / sv); s, t_ = s[..., None], t_[..., None]; c = f["c"]
            f["P"] = (c[0] * (1 - s) + c[3] * s) * (1 - t_) + (c[1] * (1 - s) + c[2] * s) * t_
        at = {id(b): i for i, b in enumerate(self.b)}
        P = np.concatenate([f["P"].reshape(-1, 3) for f in self.faces]); N = np.concatenate([np.repeat(f["N"][None], f["su"] * f["sv"], 0) for f in self.faces])
        own = np.concatenate([np.full(f["su"] * f["sv"], at[id(f["b"])]) for f in self.faces]); g = [b.grp for b in self.b]
        FC = np.array([(f["c"][0] + f["c"][2]) / 2 for f in self.faces]); FR = np.array([math.dist(f["c"][0], f["c"][2]) / 2 for f in self.faces]); F0 = np.concatenate([[0], np.cumsum([f["su"] * f["sv"] for f in self.faces])]); IDX = np.arange(len(P))
        r = np.random.default_rng(7); K = 18; z = r.normal(size=(K, 3)); z /= np.linalg.norm(z, axis=1)[:, None]
        hid = np.zeros(len(P), bool); sh = np.zeros((len(P), K), np.float32)
        grp_of = np.array([hash(x) % 100003 for x in g])
        for j, q in enumerate(list(self.b) + list(extra)):
            half = (q.t - q.f) / 2; mid = q.world((q.f + q.t) / 2); rad = np.linalg.norm(half)
            fi = np.nonzero(np.sum((FC - mid) ** 2, 1) < (rad + reach + FR) ** 2)[0]
            if not len(fi): continue
            near = np.concatenate([IDX[s:e] for s, e in zip(F0[fi], F0[fi + 1])]); near = near[np.sum((P[near] - mid) ** 2, 1) < (rad + reach) ** 2]
            if j < len(self.b): near = near[(own[near] != j) & ((q.grp == "still") | (grp_of[own[near]] == grp_of[j]))]      # (what moves throws no fixed shade on what doesn't)
            if not len(near): continue
            lp, ln, c = q.local(P[near] + N[near] * .04).astype(np.float32), (N[near] @ q.M).astype(np.float32), ((q.f + q.t) / 2).astype(np.float32)
            if q.taper: lp[:, 0] *= q.taper / np.maximum(lp[:, 1], 1)
            lp = lp - c; al = np.abs(lp); ok = np.all(al < half + reach, 1) & (np.sum(ln * np.clip(-lp, -half - lp, half - lp), 1) > 0)       # close enough, and not all behind the face
            in_ = np.all(al < half + .02, 1); hid[near[in_]] = True; near, lp, ln = near[ok], lp[ok], ln[ok]
            if not len(near): continue
            d = z[None].astype(np.float32) @ q.M.astype(np.float32) + ln[:, None] * 1.02; d /= np.linalg.norm(d, axis=2)[..., None] + 1e-6       # a spread of ways out, thickest straight up
            with np.errstate(divide="ignore", invalid="ignore"):
                iv = 1 / np.where(np.abs(d) < 1e-5, 1e-5, d); a, e = (-half - lp[:, None]) * iv, (half - lp[:, None]) * iv
                t0 = np.minimum(a, e).max(2); t1 = np.maximum(a, e).min(2)
            hit = (t1 > np.maximum(t0, 0)) & (t0 < reach); sh[near] = np.maximum(sh[near], np.where(hit, 1 - np.clip(t0, 0, reach) / reach, 0))
        occ = sh.mean(1); i = 0; keep = []
        for f in self.faces:
            k = f["su"] * f["sv"]; h, o = hid[i:i + k].reshape(f["sv"], f["su"]), occ[i:i + k].reshape(f["sv"], f["su"]); i += k
            if h.all() or (h.mean() > .97 and f["m"] not in ("glow",)): continue
            f["occ"] = np.asarray(Image.fromarray(o.astype(np.float32)).resize((f["nu"], f["nv"]), Image.BILINEAR), float); keep.append(f)
        self.faces = keep
        for f in self.faces: f["img"] = self._paint(f, f["m"], ao)
        for f in self.faces:                                                      # what glows is painted twice: dead, and lit
            if f["b"].lit and f["m"] == "dead": f["on"] = self._paint(f, f["b"].lit, 0)
        self._pack(); return self

    def _paint(self, f, m, ao):
        D, b = self.px, f["b"]; fn = self.mats[m]; u, v = f["gu"] * D, f["gv"] * D
        c = np.array(fn(u, v, f["U"] * D, f["V"] * D, b.seed % 251), float)
        if c.ndim == 1: c = np.broadcast_to(c, u.shape + (3,)).copy()
        if ao:
            e = np.minimum(np.minimum(f["gu"], f["U"] - f["gu"]), np.minimum(f["gv"], f["V"] - f["gv"]))
            if min(f["U"], f["V"]) > .8 and not getattr(fn, "whole", False):          # edges: rubbed bright on the outside, never in a corner
                w = getattr(fn, "wear", .3) * (e < .3) * np.clip(1 - f["occ"] * 2.2, 0, 1) * (.35 + noise(32, u, v, b.seed % 97)); c = c * (1 + w[..., None]) + 34 * w[..., None]
            k = 1 - ao * np.clip(f["occ"] * 1.35, 0, .82); c = c * k[..., None] * np.array([1, .985 + .015 * 1, .97]) ** (f["occ"][..., None] * 3)
        if f["n"] == "down": c = c * .9
        return np.clip(c, 0, 255)

    def _pack(self):
        items = []
        for f in self.faces: items += [(f, "img")] + ([(f, "on")] if "on" in f else [])
        items.sort(key=lambda a: (-a[0]["nv"], -a[0]["nu"])); area = sum((f["nu"] + 2) * (f["nv"] + 2) for f, _ in items); S = 64
        while True:
            if S * S >= area * 1.02 and max(f["nu"] for f, _ in items) + 2 <= S:
                x = y = row = 0; ok = True; at = []
                for f, k in items:
                    w, h = f["nu"] + 2, f["nv"] + 2
                    if x + w > S: x, y, row = 0, y + row, 0
                    if y + h > S: ok = False; break
                    at.append((x, y)); x += w; row = max(row, h)
                if ok: break
            S *= 2
        S2 = -(-max(y + f["nv"] + 2 for (f, _), (x, y) in zip(items, at)) // 16) * 16; self.size, self.tall = S, S2; self.tex = np.zeros((S2, S, 4), np.uint8)
        for (f, k), (x, y) in zip(items, at):
            self.tex[y:y + f["nv"] + 2, x:x + f["nu"] + 2, :3] = np.pad(f[k], ((1, 1), (1, 1), (0, 0)), "edge"); self.tex[y:y + f["nv"] + 2, x:x + f["nu"] + 2, 3] = 255
            f["uv" if k == "img" else "uvon"] = (x + 1, y + 1, x + 1 + f["nu"], y + 1 + f["nv"])

    def save_texture(self, burnt=False, folder="block"):
        p = R + f"textures/{folder}/gate/{self.name}.png"; os.makedirs(os.path.dirname(p), exist_ok=True)
        put = lambda a, p: Image.fromarray(a[..., :3]).quantize(256, Image.MEDIANCUT, dither=Image.Dither.NONE).save(p, optimize=True)
        put(self.tex, p)
        if burnt:
            a = self.tex.astype(float); y, x = np.mgrid[0:a.shape[0], 0:a.shape[1]]; g = a[..., :3].mean(-1, keepdims=True); n = noise(32, x, y, 5)[..., None] * .7 + noise(128, x, y, 9)[..., None] * .3
            a[..., :3] = (a[..., :3] * .28 + g * .22 + np.array([5, 3, 2])) * (.45 + .9 * n); put(a.clip(0, 255).astype(np.uint8), p[:-4] + "_burnt.png")
        return self

    # ---- writing --------------------------------------------------------------------------------------------------------------
    def json_model(self, name, on=False, groups=("still",), cell=None, scale=1.0, about=(8, 0, 8), move=(0, 0, 0), tex=None, display=None, lo=(0, 0, 0), hi=(0, 0, 0), simple=False):
        """cell: only the boxes whose middle is in this block (x, y, z), written as if it were the block at 0 0 0."""
        els = []; s = (16 / self.size, 16 / self.tall) * 2; about, shift = np.array(about, float), np.array(move, float) - (16 * np.array(cell, float) if cell else 0)
        by = {}
        for f in self.faces: by.setdefault(id(f["b"]), []).append(f)
        for b in self.b:
            if id(b) not in by or groups and b.grp not in groups or simple and (len(b.rot) > 1 or b.taper): continue
            if cell is not None:                                                    # a box belongs to the block its middle is in (or the nearest there is)
                m = b.world((b.f + b.t) / 2)
                if any(min(max(int(m[k] // 16), lo[k]), hi[k]) != cell[k] for k in range(3)): continue
            q = lambda v: [round(float(c), 3) for c in (np.array(v) - about) * scale + about + shift]
            fc = {}
            for f in by[id(b)]:
                uv = f["uvon"] if on and "uvon" in f else f["uv"]; fc[f["n"]] = {"uv": [round(c * q_, 4) for c, q_ in zip(uv, s)], "texture": "#t"}
            e = {"from": q(b.f), "to": q(b.t), "faces": fc}
            if b.rot:
                assert len(b.rot) == 1, (self.name, "a block model's box can be turned only once"); ax, deg, o = b.rot[0]
                e["rotation"] = {"axis": ax, "angle": round((deg + 180) % 360 - 180, 3), "origin": q(o)}
            if on and b.lit: e["light_emission"] = 14
            for k in e["from"] + e["to"]: assert -16 <= k <= 32, (self.name, name, e["from"], e["to"])
            els.append(e)
        t = tex or f"backrooms:block/gate/{self.name}"
        m = {"ambientocclusion": False, "textures": {"t": t, "particle": t}, "elements": els}
        if display: m["display"] = display
        p = R + f"models/block/{name}.json"; os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(m, open(p, "w"), separators=(",", ":")); return f"backrooms:block/{name}"

    def mesh(self, groups=None):
        """What GateMesh reads: for each group its name, how it moves, and its quads (in blocks)."""
        gs = {}
        for f in self.faces:
            if groups is None or f["b"].grp in groups: gs.setdefault(f["b"].grp, []).append(f)
        out = [struct.pack(">i", len(gs))]; n = 0
        for g, fs in gs.items():
            i = self.info.get(g, {}); nm = g.encode(); pv = i.get("pivot", (0, 0, 0))
            out.append(struct.pack(">H", len(nm)) + nm + struct.pack(">6fi", *[v / 16 for v in pv], "xyz".index(i.get("axis", "y")), i.get("speed", 0), i.get("amp", 0) / 16, len(fs))); n += len(fs)
            for f in fs:
                u, uo = f["uv"], f.get("uvon", f["uv"]); q = [struct.pack(">3f?", *f["N"], "on" in f)]
                for c, (a, b) in zip(f["c"], ((0, 1), (0, 3), (2, 3), (2, 1))): q.append(struct.pack(">7f", *(c / 16), u[a] / self.size, u[b] / self.tall, uo[a] / self.size, uo[b] / self.tall))
                out.append(b"".join(q))
        p = R + f"meshes/gate/{self.name}.bin"; os.makedirs(os.path.dirname(p), exist_ok=True); open(p, "wb").write(b"".join(out)); return n

    # ---- looking --------------------------------------------------------------------------------------------------------------
    def quads(self, on=False, M=np.eye(3), O=(0, 0, 0), groups=None):
        return [([M @ c + np.array(O) for c in f["c"]], M @ f["N"], f["on"] if on and "on" in f else f["img"], on and "on" in f) for f in self.faces if groups is None or f["b"].grp in groups]


def draw(quads, size=700, yaw=215, pitch=24, zoom=None, mid=None, bg=(98, 104, 112), H=None):
    H = H or size; P = np.concatenate([np.array(q[0]) for q in quads]); a, b = math.radians(yaw), math.radians(pitch); mid = np.array(mid if mid is not None else (P.min(0) + P.max(0)) / 2)
    C = np.array([[math.cos(a), 0, -math.sin(a)], [-math.sin(a) * math.sin(b), math.cos(b), -math.cos(a) * math.sin(b)], [math.sin(a) * math.cos(b), math.sin(b), math.cos(a) * math.cos(b)]])
    V = (P - mid) @ C.T; sc = zoom or min(size / (np.ptp(V[:, 0]) + 2), H / (np.ptp(V[:, 1]) + 2)); off = np.array([0, 0]) if zoom else -(V.min(0) + V.max(0))[:2] / 2
    img = np.ones((H, size, 3)) * bg; zb = np.full((H, size), -1e9)
    for c, n, tx, lit in quads:
        if (C @ n)[2] <= 1e-6: continue
        q = [(C @ (np.array(p) - mid)) for p in c]; lu, lv = np.linalg.norm(q[3] - q[0]), np.linalg.norm(q[1] - q[0]); nu, nv = max(2, int(lu * sc * 1.5)), max(2, int(lv * sc * 1.5))
        s, t = np.meshgrid((np.arange(nu) + .5) / nu, (np.arange(nv) + .5) / nv); s, t = s[..., None], t[..., None]
        W = (q[0] * (1 - s) + q[3] * s) * (1 - t) + (q[1] * (1 - s) + q[2] * s) * t
        px = tx[(t[..., 0] * tx.shape[0]).astype(int), (s[..., 0] * tx.shape[1]).astype(int)] * (1 if lit else .6 + .4 * max(0, n[1]) + .2 * abs(n[2]))
        x, y = (size / 2 + (W[..., 0] + off[0]) * sc).astype(int), (H / 2 - (W[..., 1] + off[1]) * sc).astype(int); ok = (x >= 0) & (x < size) & (y >= 0) & (y < H); x, y, z, px = x[ok], y[ok], W[..., 2][ok], px[ok]
        k = np.argsort(z); x, y, z, px = x[k], y[k], z[k], px[k]; g = z > zb[y, x]; zb[y[g], x[g]] = z[g]; img[y[g], x[g]] = px[g]
    return Image.fromarray(img.clip(0, 255).astype(np.uint8))


# ---- materials: fn(u, v, w, h, seed) with u, v in texels ------------------------------------------------------------------------
def metal(c, rust=None, much=.0, streak=.12, blot=.16, wear=.35, brushed=0.):
    c = np.array(c, float)
    def d(u, v, w, h, s):
        a = c * (1 - blot + 2 * blot * (noise(16, u, v, s) * .6 + noise(64, u, v, s + 3) * .4))[..., None]
        if brushed: a = a * (1 - brushed / 2 + brushed * grain(u * 0 + 3, v, s))[..., None]
        if streak: a = a * (1 - streak * noise(64, u * 2, v / 7, s + 1))[..., None]
        a = a + (grain(u, v, s) - .5)[..., None] * 11
        scr = (noise(128, u * .25 + v, v * 2, s + 11) > .93) & (noise(16, u, v, s + 5) > .5); a[scr] = a[scr] * 1.25 + 10
        if rust is not None:
            e = np.minimum(np.minimum(u, w - u), np.minimum(v, h - v)); m = noise(32, u, v, s + 7) * .62 + noise(128, u, v, s + 2) * .3 + .16 * np.exp(-e / 4) + .1 * v / max(h, 1)
            k = np.clip((m - (1 - much)) * 7, 0, 1)[..., None]; a = a * (1 - k) + np.array(rust) * (.62 + .7 * noise(128, u, v, s + 4))[..., None] * k
        return a
    d.wear = wear; return d


def ribs(c, dark, n=4, along="u", **k):
    base = metal(c, **k)
    def d(u, v, w, h, s):
        a = base(u, v, w, h, s); x = v if along == "u" else u; return a * (.58 + .55 * np.abs(np.sin(x * math.pi / n)))[..., None] + np.array(dark) * ((x.astype(int) % n) == 0)[..., None] * .15
    d.wear = 0; return d


def slats(c, dark, n=6):
    base = metal(c)
    def d(u, v, w, h, s):
        a = base(u, v, w, h, s); i = (u > 3) & (u < w - 3) & (v > 3) & (v < h - 3); k = (v.astype(int) % n)
        a[i & (k < n // 2)] = dark; a[i & (k == n // 2)] *= 1.35; return a
    d.wear = .3; return d


def hazard(c, dark, worn=.3, n=9):
    m = metal((124, 120, 114))
    def d(u, v, w, h, s):
        a = np.where((((u + v) // n) % 2 == 0)[..., None], np.array(dark, float), np.array(c, float)) * (.82 + .3 * noise(32, u, v, s))[..., None]; k = noise(64, u, v, s + 3) < worn
        a[k] = m(u, v, w, h, s)[k]; return a
    d.wear = .5; return d


def tread(c, **k):
    base = metal(c, **k)
    def d(u, v, w, h, s):
        a = base(u, v, w, h, s); x, y = u.astype(int) % 12, v.astype(int) % 12; p = ((np.abs(x - y) <= 1) & (x > 0) & (x < 6)) | ((np.abs((x - 6) + (y - 6) - 5) <= 1) & (x >= 6) & (y >= 6) & (x < 12)); q = np.roll(p, 1, 0)
        a[q & ~p] *= .62; a[p] = a[p] * 1.32 + 12; return a
    d.wear = .3; return d


def wood(c):
    def d(u, v, w, h, s):
        if h > w: u, v = v, u
        a = np.array(c, float) * (.72 + .36 * noise(64, u / 6, v * 2.2, s) + .16 * noise(128, u / 3, v * 3, s + 2))[..., None]; return a + (grain(u, v, s) - .5)[..., None] * 9
    d.wear = .16; return d


def glow(c, hot=.35):
    c = np.array(c, float)
    def d(u, v, w, h, s):
        e = np.minimum(np.minimum(u, w - u) / max(w, 1), np.minimum(v, h - v) / max(h, 1)) * 2; return c * (.8 + .25 * e)[..., None] + 255 * hot * np.clip(e, 0, 1)[..., None]
    d.whole = True; return d


def fire(u, v, w, h, s):
    n = noise(32, u, v, s) * .6 + noise(64, u, v, s + 3) * .4; k = np.clip(1.25 - v / max(h, 1) * -.4 - n * 1.1, 0, 1)[..., None]
    return np.array([255, 96, 18]) * (1 - k) + np.array([255, 214, 110]) * k
fire.whole = True


def flat(c, amt=8):
    def d(u, v, w, h, s): return np.array(c, float) + (grain(u, v, s) - .5)[..., None] * amt
    return d


def dial(face, ink, red=None):
    def d(u, v, w, h, s):
        x, y = u - w / 2, v - h / 2; r = np.hypot(x, y) / (min(w, h) / 2); t = np.degrees(np.arctan2(-y, x)) % 360; a = np.zeros(u.shape + (3,)); a[:] = (38, 36, 34); a[r < .94] = face
        on = (t < 225) | (t > 315); a[on & (r > .66) & (r < .84) & ((t % 30) < 7)] = ink
        if red is not None: a[(r > .74) & (r < .9) & ((t < 20) | (t > 315))] = red
        a[(r < .94) & (r > .86)] *= .8; return a
    d.whole = True; return d


def picture(im):
    """A drawn plate or screen, stretched over the whole face."""
    im = np.asarray(im.convert("RGB"), float)
    def d(u, v, w, h, s): return im[np.clip((v / h * im.shape[0]).astype(int), 0, im.shape[0] - 1), np.clip((u / w * im.shape[1]).astype(int), 0, im.shape[1] - 1)]
    d.whole = True; return d


def join(path_pairs, cols, out, label=None):
    """A contact sheet of pictures."""
    W, H = path_pairs[0].size; im = Image.new("RGB", (W * cols, H * -(-len(path_pairs) // cols)))
    for i, p in enumerate(path_pairs): im.paste(p, (i % cols * W, i // cols * H))
    im.save(out)
