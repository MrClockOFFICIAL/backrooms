"""Creatures built from boxes, the way Minecraft builds its own, but from many small ones: 32 pixels to a block, a few flat colours each.

A Model has bones (the game's rigs move them) and boxes, each fixed to one bone. write() paints every face, packs the faces into one picture and saves
assets/backrooms/meshes/<name>.bin (read by BoxMesh.java). Sixteenths of a block, y up from the ground, the front at -z.
"""
import struct
import numpy as np
from PIL import Image

from make_lifeform import ROOT

PX = .5                                                     # one pixel, in sixteenths: 32 to a block
FACES = {"front": ((0, 0, -1), (1, 0, 0), (0, -1, 0)), "back": ((0, 0, 1), (-1, 0, 0), (0, -1, 0)), "left": ((1, 0, 0), (0, 0, 1), (0, -1, 0)),
         "right": ((-1, 0, 0), (0, 0, -1), (0, -1, 0)), "top": ((0, 1, 0), (1, 0, 0), (0, 0, -1)), "bottom": ((0, -1, 0), (1, 0, 0), (0, 0, 1))}


def unit(v):
    v = np.asarray(v, float)
    return v / np.linalg.norm(v)


def turn(x=0., y=0., z=0.):
    """Round x, then y, then z."""
    cx, sx, cy, sy, cz, sz = np.cos(x), np.sin(x), np.cos(y), np.sin(y), np.cos(z), np.sin(z)
    return np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]) @ np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])


class Model:
    def __init__(self, bones, palette, seed=1):
        self.bones = bones                                  # (name, parent's name or None, joint)
        self.names = [b[0] for b in bones]
        self.at = {b[0]: np.array(b[2], float) for b in bones}
        self.palette = np.array(palette, float)
        self.boxes = []
        self.r = np.random.default_rng(seed)

    def box(self, bone, lo, hi, paint, rot=None, film=False, extra=(0, 0), about=None):
        """about: what it is turned round, if not its own middle."""
        lo, hi = np.minimum(lo, hi).astype(float), np.maximum(lo, hi).astype(float)
        grow = .004 + .011 * (len(self.boxes) % 9)           # no two faces ever in the same place
        c = (lo + hi) / 2
        if about is not None:
            c = rot @ (c - about) + about
        self.boxes.append(dict(bone=self.names.index(bone), c=c, h=(hi - lo) / 2, g=grow, rot=np.eye(3) if rot is None else rot, paint=paint, film=film, extra=extra))
        return self.boxes[-1]

    def limb(self, bone, a, b, w, d, paint, before=0., after=0., film=False, fwd=(0, 0, -1), extra=(0, 0)):
        """A box along a to b, w wide and d deep, a little longer at each end."""
        a, b = np.asarray(a, float), np.asarray(b, float)
        up = unit(a - b)
        side = unit(np.cross(up, -np.asarray(fwd, float)))
        ln = np.linalg.norm(a - b)
        a, b = a + up * before, b - up * after
        c, h = (a + b) / 2, np.array([w / 2, (ln + before + after) / 2, d / 2])
        x = self.box(bone, c - h, c + h, paint, np.stack([side, up, np.cross(side, up)], 1), film, extra)
        return x

    def inside(self, p, skip, grow=0.):
        """Which points are in some other box."""
        on = np.zeros(p.shape[:-1], bool)
        for i, b in enumerate(self.boxes):
            if i == skip or b["film"]:
                continue
            on |= (np.abs((p - b["c"]) @ b["rot"]) < b["h"] + grow).all(-1)
        return on

    def build(self):
        """Every face: its corners, which way it faces, and its pixels."""
        out = []
        for i, b in enumerate(self.boxes):
            for name, (n, u, v) in FACES.items():
                n, u, v = (np.array(k, float) for k in (n, u, v))
                hu, hv, hn = (abs(k) @ b["h"] for k in (u, v, n))
                w, h = max(1, round(2 * hu / PX)), max(1, round(2 * hv / PX))
                x, y = np.meshgrid((np.arange(w) + .5) / w * 2 - 1, (np.arange(h) + .5) / h * 2 - 1)
                lp = n * hn + x[..., None] * u * hu + y[..., None] * v * hv
                R = b["rot"]
                p, m = b["c"] + lp @ R.T, R @ n
                f = dict(face=name, i=np.arange(h)[:, None] * np.ones((1, w), int), j=np.arange(w)[None] * np.ones((h, 1), int), w=w, h=h, x=x, y=y, local=lp, half=b["h"])
                c = np.asarray(b["paint"](p, np.broadcast_to(m, p.shape), f), float)
                if not b["film"]:
                    uu, vv = R @ u, R @ v
                    dark = sum(self.inside(p + m * d + uu * a + vv * e, i).astype(float) * k for d, a, e, k in ((.5, 0, 0, .3), (1.5, 0, 0, .14), (.7, 1.1, 0, .14), (.7, -1.1, 0, .14), (.7, 0, 1.1, .14), (.7, 0, -1.1, .14)))
                    c = c[..., :3] * (1 - getattr(b["paint"], "dark", .55) * dark[..., None])
                    pal = self.palette[getattr(b["paint"], "pal", slice(None))]             # (a painter may keep to some of the colours)
                    d = ((c[..., None, :] - pal) ** 2 * (.9, 1.2, .8)).sum(-1)
                    c = np.concatenate([pal[d.argmin(-1)], np.full(c.shape[:2] + (1,), 255.)], -1)
                H = hn + b["g"]
                U, V = u * (hu + b["g"]), v * (hv + b["g"])
                q = np.array([n * H - U - V, n * H + U - V, n * H + U + V, n * H - U + V]) @ R.T + b["c"]
                out.append(dict(q=q, n=m, px=c, box=i, bone=b["bone"], film=b["film"], extra=b["extra"]))
        self.faces = out
        return self

    def write(self, name, *pictures):
        """pictures: (file, which faces' pixels) pairs, all laid out alike."""
        F = self.faces
        W = 128
        while True:                                         # tallest first, row by row
            x = y = row = 0
            for f in sorted(F, key=lambda f: (-f["px"].shape[0], -f["px"].shape[1])):
                h, w = f["px"].shape[:2]
                if x + w > W:
                    x, y, row = 0, y + row, 0
                f["at"] = x, y
                x, row = x + w, max(row, h)
            H = 32
            while H < y + row:
                H *= 2
            if H <= W:
                break
            W *= 2
        for file, pixels in pictures:
            im = np.zeros((H, W, 4), np.uint8)
            for f in F:
                c = pixels(f)
                if c is not None:
                    (x, y), (h, w) = f["at"], c.shape[:2]
                    im[y:y + h, x:x + w] = np.clip(np.round(c), 0, 255)
            Image.fromarray(im).save(ROOT + "textures/entity/" + file + ".png", optimize=True)
        with open(ROOT + "meshes/" + name + ".bin", "wb") as o:
            o.write(struct.pack(">iii", len(self.bones), len(self.boxes), len(F)))
            for nm, par, at in self.bones:
                b = nm.encode()
                o.write(struct.pack(">b", len(b)) + b + struct.pack(">bfff", self.names.index(par) if par else -1, *at))
            for f in F:
                h, w = f["px"].shape[:2]
                x, y = f["at"]
                o.write(struct.pack(">Bb", f["bone"], int(f["film"])) + struct.pack(">ff", *f["extra"]) + struct.pack(">fff", *f["n"]) + f["q"].astype(">f4").tobytes()
                        + struct.pack(">ffff", x / W, y / H, (x + w) / W, (y + h) / H))
        print(name, len(self.boxes), "boxes,", len(F), "faces,", W, "x", H)

    def view(self, turn=0., mid=(0, 0, 0), scale=10., size=(400, 600), tip=0., corners=None, bone=None, back=(70, 72, 78)):
        """A flat picture from any side, as it looks in the game. corners: every face's corners and normal, moved; bone: {name: (3x3, about)} turned."""
        W, H = size
        im, zb = np.zeros((H, W, 3)) + back, np.full((H, W), 1e9)
        M = np.array([[1, 0, 0], [0, np.cos(tip), -np.sin(tip)], [0, np.sin(tip), np.cos(tip)]]) @ np.array([[np.cos(turn), 0, np.sin(turn)], [0, 1, 0], [-np.sin(turn), 0, np.cos(turn)]])
        for k in sorted(range(len(self.faces)), key=lambda k: self.faces[k]["film"]):
            f = self.faces[k]
            q, n = (f["q"], f["n"]) if corners is None else (corners[k * 4:k * 4 + 4, :3], corners[k * 4, 3:6])
            if bone and self.names[f["bone"]] in bone:
                R, at = bone[self.names[f["bone"]]]
                q, n = (q - at) @ R.T + at, R @ n
            q, n = (q - np.asarray(mid)) @ M.T, M @ n
            if n[2] > 0 and f["film"]:
                continue
            s = np.stack([W / 2 + q[:, 0] * scale, H / 2 - q[:, 1] * scale], 1)
            a, b = s[1] - s[0], s[3] - s[0]
            det = a[0] * b[1] - a[1] * b[0]
            if abs(det) < 1e-3:
                continue
            lo, hi = np.maximum(np.floor(s.min(0)).astype(int), 0), np.minimum(np.ceil(s.max(0)).astype(int) + 1, (W, H))
            if (hi <= lo).any():
                continue
            X, Y = np.meshgrid(np.arange(lo[0], hi[0]) + .5 - s[0, 0], np.arange(lo[1], hi[1]) + .5 - s[0, 1])
            u, v = (X * b[1] - Y * b[0]) / det, (Y * a[0] - X * a[1]) / det
            z = q[0, 2] + u * (q[1, 2] - q[0, 2]) + v * (q[3, 2] - q[0, 2])
            at = np.s_[lo[1]:hi[1], lo[0]:hi[0]]
            ok = (u >= 0) & (u < 1) & (v >= 0) & (v < 1) & (z < zb[at])
            h, w = f["px"].shape[:2]
            c = f["px"][np.clip((v * h).astype(int), 0, h - 1), np.clip((u * w).astype(int), 0, w - 1)]
            al = c[..., 3:] / 255
            ok &= al[..., 0] > .05
            g = .62 + .4 * max(0, n @ (M @ np.array([.2, 1, -.7]) / 1.24)) + .06
            im[at][ok] = (im[at] * (1 - al) + c[..., :3] * g * al)[ok]
            if not f["film"]:
                zb[at][ok] = z[ok]
        return np.clip(im, 0, 255).astype(np.uint8)
