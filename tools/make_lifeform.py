#!/usr/bin/env python3
"""The Fisher Mill Lifeform and the blob: smooth meshes and their skins.

Each is described as rounded shapes that melt into one another, turned into one closed skin of small four-sided patches, and painted patch by patch from the
same shapes, so nothing is stretched and there are no seams. Every corner knows which bones move it. The game reads the result with net.lal.backrooms.momo.client.SlimeMesh.

Writes assets/backrooms/meshes/{lifeform,blob}.bin, textures/entity/{slime_walker,slime_walker_film,slime_blob,slime_blob_film,slime_blob_glow}.png, and the bones' joints
into the mesh. Units: sixteenths of a block; y is up from the ground, the front is -z. Requires NumPy and Pillow.

    python3 tools/make_lifeform.py [lifeform|blob]
"""
import os
import struct
import sys

import numpy as np
from PIL import Image

ROOT = "src/main/resources/assets/backrooms/"

# ------------------------------------------------------------------ shapes


def smin(a, b, k):
    h = np.maximum(k - np.abs(a - b), 0) / k
    return np.minimum(a, b) - h * h * k * .25


def cone(p, a, b, ra, rb, flat=(1, 1, 1)):
    """A rounded limb from a to b, thicker at one end if wanted; flat squashes it along x, y, z."""
    f = np.asarray(flat, float)
    a, b = np.asarray(a, float), np.asarray(b, float)
    q, d = (p - a) / f, (b - a) / f
    t = np.clip((q @ d) / max(1e-9, d @ d), 0, 1)
    return (np.linalg.norm(q - t[..., None] * d, axis=-1) - (ra + (rb - ra) * t)) * min(f)


class Body:
    def __init__(self):
        self.bones, self.shapes = [], []

    def bone(self, name, parent, at):
        self.bones.append((name, [b[0] for b in self.bones].index(parent) if parent else -1, tuple(map(float, at))))

    def add(self, bone, a, b, ra, rb, k=1.6, flat=(1, 1, 1), group="body"):
        self.shapes.append((bone, a, b, ra, rb, k, flat, group))

    def path(self, bones, pts, k=1.6, group="body"):
        """A run of limbs through (x, y, z, r) points; one bone for all of them, or one for each."""
        for i in range(len(pts) - 1):
            self.add(bones if isinstance(bones, str) else bones[i], pts[i][:3], pts[i + 1][:3], pts[i][3], pts[i + 1][3], k, (1, 1, 1), group)

    def field(self, p, want=False):
        """How far each point is outside it; with want, also how far from each bone's own part."""
        groups, per = {}, np.full((len(self.bones),) + p.shape[:-1], 1e9) if want else None
        names = [b[0] for b in self.bones]
        for bone, a, b, ra, rb, k, flat, g in self.shapes:
            r = max(ra, rb) * max(flat) + 5
            lo, hi = np.minimum(a, b) - r, np.maximum(a, b) + r
            near = np.all((p >= lo) & (p <= hi), axis=-1)
            d = np.full(p.shape[:-1], 1e9)
            if near.any():
                d[near] = cone(p[near], a, b, ra, rb, flat)
            if want:
                i = names.index(bone)
                per[i] = np.minimum(per[i], d)
            groups[g] = smin(groups[g], d, k) if g in groups else d
        out = None
        for g, d in groups.items():
            out = d if out is None else smin(out, d, .3 if g[0] == "f" else 1.2)
        out = np.minimum(out, 50)
        return (out, per) if want else out


# ------------------------------------------------------------------ noise in the solid, so the skin has no seams


def lattice(seed):
    return np.random.default_rng(seed).random((32, 32, 32))


LAT = [lattice(911 + i) for i in range(5)]


def noise(p, size, which=0):
    q = p / size + 100
    i = np.floor(q).astype(int)
    f = q - i
    f = f * f * (3 - 2 * f)
    L, out = LAT[which], 0
    for c in range(8):
        o = np.array([c & 1, c >> 1 & 1, c >> 2])
        w = np.prod(np.where(o, f, 1 - f), axis=-1)
        j = (i + o) % 32
        out = out + w * L[j[..., 0], j[..., 1], j[..., 2]]
    return out


def rough(p, size, which=0):
    return .55 * noise(p, size, which) + .3 * noise(p, size / 2.1, (which + 1) % 5) + .15 * noise(p, size / 4.3, (which + 2) % 5)


def thread(p, size, width, which=0):
    """Thin wandering lines: 1 on one, 0 off it."""
    a = noise(p, size, which) + .25 * noise(p, size / 2.6, (which + 3) % 5) - .125
    return np.clip(1 - np.abs(a - .5) / width, 0, 1)


# ------------------------------------------------------------------ the skin of a shape


def skin(field, lo, hi, cell):
    """One closed skin of four-sided patches (surface nets): corners, patches."""
    lo, hi = np.asarray(lo, float), np.asarray(hi, float)
    n = np.ceil((hi - lo) / cell).astype(int) + 1
    ax = [lo[i] + np.arange(n[i]) * cell for i in range(3)]
    v = np.empty(n)
    for i in range(0, n[1], 12):                                       # in slices, to go easy on memory
        g = np.stack(np.meshgrid(ax[0], ax[1][i:i + 12], ax[2], indexing="ij"), -1)
        v[:, i:i + 12] = field(g)
    s = v < 0
    corner = [np.array([c & 1, c >> 1 & 1, c >> 2]) for c in range(8)]
    m = [s[o[0]:n[0] - 1 + o[0], o[1]:n[1] - 1 + o[1], o[2]:n[2] - 1 + o[2]] for o in corner]
    cnt = sum(x.astype(int) for x in m)
    cells = np.argwhere((cnt > 0) & (cnt < 8))
    val = np.stack([v[tuple((cells + o).T)] for o in corner], 1)
    pos, num = np.zeros((len(cells), 3)), np.zeros(len(cells))
    for a in range(8):
        for b in range(a + 1, 8):
            if bin(a ^ b).count("1") != 1:
                continue
            x = (val[:, a] < 0) != (val[:, b] < 0)
            t = val[x, a] / (val[x, a] - val[x, b])
            pos[x] += corner[a] + t[:, None] * (corner[b] - corner[a])
            num[x] += 1
    pos = lo + (cells + pos / num[:, None]) * cell
    idx = np.full(n, -1)
    idx[tuple(cells.T)] = np.arange(len(cells))
    quads = []
    for d in range(3):
        u, w = (d + 1) % 3, (d + 2) % 3
        e = np.zeros(3, int); e[d] = 1
        eu = np.zeros(3, int); eu[u] = 1
        ew = np.zeros(3, int); ew[w] = 1
        a = s[tuple(slice(0, n[i] - e[i]) for i in range(3))]
        b = s[tuple(slice(e[i], n[i]) for i in range(3))]
        at = np.argwhere(a != b)
        at = at[(at[:, u] > 0) & (at[:, w] > 0)]
        inside = s[tuple(at.T)]
        q = np.stack([idx[tuple((at - x).T)] for x in (eu + ew, ew, 0 * e, eu)], 1)
        q[~inside] = q[~inside][:, ::-1]
        quads.append(q)
    q = np.concatenate(quads)
    return pos, q[(q >= 0).all(1)]


def normals(field, p, h=.35):
    g = np.stack([field(p + h * np.eye(3)[i]) - field(p - h * np.eye(3)[i]) for i in range(3)], -1)
    return g / (np.linalg.norm(g, axis=-1, keepdims=True) + 1e-9)


def pull(field, p, nrm):
    return p - nrm * np.clip(field(p), -1, 1)[:, None]


def texels(pos, nrm, quads, n):
    """Where each texel of each patch is in space: (patches, n, n, 3), and its normal."""
    t = (np.arange(n) + .5) / n
    U, V = np.meshgrid(t, t)
    w = np.stack([(1 - U) * (1 - V), U * (1 - V), U * V, (1 - U) * V], 0)
    p = np.einsum("cij,qck->qijk", w, pos[quads])
    m = np.einsum("cij,qck->qijk", w, nrm[quads])
    return p, m / (np.linalg.norm(m, axis=-1, keepdims=True) + 1e-9)


def sheet(col, cols, n, name):
    """Patches' colours laid out in rows of cols."""
    rows = -(-len(col) // cols)
    H = 1
    while H < rows * n:
        H *= 2
    im = np.zeros((H, cols * n, 4), np.uint8)
    for i, c in enumerate(col):
        y, x = i // cols * n, i % cols * n
        im[y:y + n, x:x + n] = c
    Image.fromarray(im).save(ROOT + "textures/entity/" + name + ".png", optimize=True)
    return H


def shade(field, p, m, reach=2.6):
    """Darker where something else is close: folds, armpits, between the fingers."""
    out = 0
    for k, w in ((.5, .5), (1, .5)):
        d = field(p + m * reach * k)
        out = out + w * np.clip(d / (reach * k), 0, 1)
    return out


def mixc(a, b, t):
    return a + (np.asarray(b, float) - a) * t[..., None]


def slime(field, p, m, mud, dark=0.):
    """The skin under the slime: dirty white and grey, dark veins in it, mud low down, flour on what faces up, wet lights."""
    pale = rough(p, 7.5, 0)
    c = np.zeros(p.shape) + np.array([150, 145, 131.])
    c = mixc(c, (92, 93, 96), np.clip((pale - .4) * 3.2, 0, 1) * .8)
    c = mixc(c, (184, 179, 164), np.clip((rough(p, 4.2, 2) - .55) * 4.5, 0, 1) * .75)
    v = np.maximum(thread(p, 5.5, .035, 1), .7 * thread(p, 3.1, .03, 4))
    c = mixc(c, (50, 49, 60), v * .72 * np.clip(rough(p, 9, 3) * 2.4 - .55, 0, 1))
    st = np.clip((rough(p, 6, 4) - .56) * 6, 0, 1)
    c = mixc(c, (96, 77, 53), st * .7)                                            # old brown stains
    run = rough(p * np.array([1, .16, 1]), 1.7, 0)                                # and dirty water run down it
    c = mixc(c, (84, 72, 56), np.clip((run - .5) * 5, 0, 1) * (1 - np.abs(m[..., 1])) * np.clip(rough(p, 8, 2) * 3 - 1, 0, 1) * .6)
    c = mixc(c, (70, 70, 74), np.clip((noise(p, .9, 4) - .7) * 5, 0, 1) * .5)       # specks
    c = mixc(c, (78, 58, 40), np.clip(mud + (rough(p, 2.6, 1) - .5) * 1.1 * (mud > .02), 0, 1) * .85)
    c = mixc(c, (190, 186, 174), np.clip(m[..., 1] - .45, 0, 1) * np.clip((noise(p, 1.5, 3) - .45) * 4, 0, 1) * .55 * (1 - np.clip(mud, 0, 1)))
    a = shade(field, p, m)
    c = c * (.42 + .58 * a[..., None]) * (1 - dark)
    wet = np.clip((m @ (np.array([-.35, .8, -.48])) - .8) * 6, 0, 1) * np.clip((noise(p, 1.1, 2) - .3) * 3, 0, 1)
    c = mixc(c, (214, 214, 208), wet * .75 * (1 - .8 * np.clip(mud * 1.3, 0, 1)))
    return c + (np.random.default_rng(5).random(p.shape[:-1])[..., None] - .5) * 9


def rgba(c, a=255.):
    a = np.broadcast_to(np.asarray(a, float), c.shape[:-1])
    return np.concatenate([np.clip(c, 0, 255), a[..., None]], -1).round().astype(np.uint8)


def film(p, m, cover):
    """The slime over it, half clear: thicker in clumps and runs, gone in between."""
    q = p * np.array([1, .45, 1])                                                # it runs downwards
    t = rough(q, 4.6, 3) + cover
    a = np.clip((t - .47) * 3.2, 0, 1)
    edge = np.clip(1 - np.abs(t - .56) / .05, 0, 1)
    c = np.zeros(p.shape) + np.array([150, 150, 138.])
    c = mixc(c, (118, 116, 106), np.clip(noise(q, 2.2, 1) * 1.6 - .4, 0, 1))
    c = mixc(c, (226, 226, 220), np.clip((m[..., 1] * .6 + noise(p, 1.2, 0) - .95) * 5, 0, 1))
    al = a * (56 + 74 * noise(q, 3, 2)) + edge * a * 26
    al = np.where(al < 20, 0, al)
    return c, al


def write(name, body, pos, nrm, quads, bones, weights, n, cols, H, filmed, extra):
    os.makedirs(ROOT + "meshes", exist_ok=True)
    with open(ROOT + "meshes/" + name + ".bin", "wb") as f:
        f.write(struct.pack(">iiiiii", len(body), len(pos), len(quads), n, cols * n, H))
        for nm, par, at in body:
            b = nm.encode()
            f.write(struct.pack(">b", len(b)) + b + struct.pack(">bfff", par, *at))
        f.write(pos.astype(">f4").tobytes() + nrm.astype(">f4").tobytes() + bones.astype("i1").tobytes() + weights.astype(">f4").tobytes() + extra.astype(">f4").tobytes())
        f.write(quads.astype(">u2").tobytes() + filmed.astype("i1").tobytes())
    print(name, len(pos), "corners,", len(quads), "patches, skin", cols * n, "x", H, "low", pos[:, 1].min().round(2), "high", pos[:, 1].max().round(2), "size", os.path.getsize(ROOT + "meshes/" + name + ".bin"))


def weigh(body, pos, soft=1.3):
    """Which three bones move each corner, and how much: only its nearest bone and that one's neighbours."""
    _, per = body.field(pos, True)
    n = len(body.bones)
    par = [b[1] for b in body.bones]
    ok = np.eye(n, dtype=bool)
    for i, p in enumerate(par):
        if p >= 0:
            ok[i, p] = ok[p, i] = True
    near = per.argmin(0)
    w = np.exp(-np.clip(per - per.min(0), 0, 40) / soft) * ok[near].T
    top = np.argsort(-w, 0)[:3]
    ww = np.take_along_axis(w, top, 0)
    return top.T, (ww / ww.sum(0)).T


# ------------------------------------------------------------------ the Lifeform


def lifeform():
    b = Body()
    r = np.random.default_rng(77)
    B = b.bone
    B("pelvis", None, (0, 31, 1))
    B("spine", "pelvis", (0, 35, 1.2))
    B("chest", "spine", (0, 43, 0))
    B("neck", "chest", (0.3, 54.5, -6))
    B("head", "neck", (0.8, 56.5, -11))
    A = {}
    for s, side in ((-1, "r"), (1, "l")):
        long = 1.06 if s > 0 else 1                                          # the left arm is the longer one
        sh = np.array([5.6 * s, 52.5 - (1.2 if s > 0 else 0), -3.6])
        el = sh + np.array([7.4 * s, -13.2, .8]) * long                      # held out from the body here, so that nothing sticks to anything; the game hangs them
        wr = el + np.array([6.6 * s, -13.4, -1.8]) * long
        A[side] = sh, el, wr
        B("arm_" + side, "chest", sh); B("fore_" + side, "arm_" + side, el); B("hand_" + side, "fore_" + side, wr)
    L = {}
    for nm, hip, knee, ank in (("r", (-3.4, 30, .4), (-6.6, 16.2, -3.4), (-6.2, 2.4, .6)), ("l", (3.4, 30, .4), (6.6, 16.4, -3.4), (6.2, 2.4, .6)), ("b", (-1, 29.6, 3.6), (-2.6, 17.6, 9.6), (-1.6, 2.2, 14.2))):
        L[nm] = np.array(hip), np.array(knee), np.array(ank)
        B("thigh_" + nm, "pelvis", hip); B("shin_" + nm, "thigh_" + nm, knee); B("foot_" + nm, "shin_" + nm, ank)

    # the trunk: a narrow waist, a slack belly, a cage of ribs, a hump
    b.path("pelvis", [(-2.4, 30.6, 1, 3), (2.4, 30.6, 1, 3)], 2.4)
    b.add("pelvis", (-1.6, 28.9, .8), (1.6, 28.9, .8), 2.3, 2.3, 2.4)            # smooth and shut between the legs
    b.add("pelvis", (0, 32.5, -.6), (0.6, 34.5, -1.2), 3.1, 2.6)
    b.add("spine", (0, 34, 1), (0, 42, .6), 2.9, 2.7, 2.2, (1.15, 1, .9))
    b.add("chest", (0, 43.5, .2), (0, 50.5, -2.2), 3.9, 4.6, 2.4, (1.12, 1, .84))
    b.add("chest", (-3.8, 51.8, -3.4), (3.8, 51, -3.4), 2.7, 2.3, 2.2)          # across the shoulders
    b.add("chest", (0, 50.5, -1.2), (.3, 55, -4), 3.3, 2.5, 2.6)                # the hump, into the neck
    for i in range(5):                                                         # ribs
        y = 43.8 + i * 1.95
        z = -.1 - (y - 43.5) * .32
        for s in (-1, 1):
            b.path("chest", [(0.4 * s, y + 1.5, z + 3.3, .5), (3.6 * s, y + .9, z + 1.7, .55), (4.5 * s, y, z - .8, .55), (2.9 * s, y - .9, z - 3.1, .45), (1 * s, y - 1, z - 3.7, .3)], .55, "ribs")
    for i in range(11):                                                        # the knobs of its spine
        t = i / 10
        y = 32.5 + 22.8 * t
        z = 3.7 + 1.0 * np.sin(t * 3.1) - 6.2 * np.clip(t - .45, 0, 1) ** 1.25 / .5
        b.add("pelvis" if i < 1 else "spine" if i < 5 else "chest", (r.uniform(-.2, .2), y, z), (0, y + .5, z), .95 + .3 * np.sin(t * 3.1), .8, .8)
    # the neck, sagging out forward, and the head hanging off the end of it
    b.path("neck", [(.3, 54.5, -5, 2.5), (.5, 56, -8, 1.95), (.8, 56.8, -11, 1.85)], 1.8)
    for s in (-1, 1):
        b.path("neck", [(1.6 * s, 53, -5.6, .6), (1.2 * s + .4, 54.2, -8.6, .5), (1.1 * s + .7, 54.6, -11, .5)], .7)     # cords in it
    b.add("head", (.8, 57.4, -12), (.8, 56.4, -14.6), 3.5, 3.4, 1.8, (.95, 1, 1.05))
    b.add("head", (.4, 57.9, -10.6), (1.5, 57.3, -13.2), 3, 2.7, 1.8)           # swollen to one side at the back
    b.add("head", (.8, 55, -14.8), (.9, 50.6, -15.6), 3.1, 2.55, 2, (.95, 1, .95))   # long, and no face on it
    b.add("head", (-.3, 49.6, -15), (2, 49.4, -15), 1.7, 1.6, 1.6)                # heavy underneath, where a jaw would be
    b.add("head", (-1, 54.6, -17.2), (2.6, 54.9, -17.2), .55, .55, 1.6)         # a faint ridge where a brow would be
    for x, y0, z, d, w in ((-.6, 48.3, -15.6, 6.6, .6), (1.4, 48.2, -16, 3.2, .5), (2.7, 48.8, -14.6, 4.8, .55), (-1.7, 50.4, -13.6, 2.6, .5)):
        b.path("head", [(x, y0, z, w), (x + .1, y0 - d * .75, z, max(.46, w * .8)), (x + .1, y0 - d, z, w * 1.25)], .8, "drip")

    for side, (sh, el, wr) in A.items():
        s = -1 if side == "r" else 1
        arm, fore, hand = "arm_" + side, "fore_" + side, "hand_" + side
        up, dn = el - sh, wr - el
        b.add(arm, sh + (0, .2, 0), sh + up * .16, 2.35 if s < 0 else 2, 1.7, 2)
        b.path(arm, [(*(sh + up * .12), 1.6), (*(sh + up * .42), 1.55 if s < 0 else 1.4), (*(sh + up * .8), 1.05), (*el, 1.45)])
        b.path(fore, [(*el, 1.4), (*(el + dn * .2), 1.45), (*(el + dn * .6), 1.05), (*wr, .9)])
        ax = dn / np.linalg.norm(dn)
        out = np.cross(ax, (0, 0, 1)); out /= np.linalg.norm(out)              # across the palm
        fwd = np.cross(out, ax)
        palm = wr + ax * 3.2
        for k in (-1, 0, 1):
            b.add(hand, wr + ax * .3, palm + out * k * 1.7, .9, .85, .9, group="hand" + side)
        lens = (9.6, 11.8, 11, 8.6) if s > 0 else (8.8, 10.8, 9.8, 7.8)
        for f, ln in enumerate(lens):
            k = f - 1.5
            base = palm + out * k * 1.5 - ax * .3
            d1 = ax + out * k * .26 + fwd * .1
            d2 = ax + out * k * .14 - fwd * (.32 + .1 * (f % 2))
            mid = base + d1 / np.linalg.norm(d1) * ln * .48
            tip = mid + d2 / np.linalg.norm(d2) * ln * .52
            b.path(hand, [(*base, .74), (*mid, .62), (*tip, .42)], .35, "f%s%d" % (side, f))
            b.add(hand, mid, mid, .8, .8, .4, group="f%s%d" % (side, f))      # a knuckle
        th = wr + ax * 1.2 - s * 0 + fwd * -.2 - out * 1.2 * (1 if s > 0 else 1)
        b.path(hand, [(*(wr + ax * .8), .7), (*(th - out * 1.4 + ax * 1.4), .72), (*(th - out * 2 + ax * 4.6 - fwd * 1), .42)], .5, "t" + side)
        for q, ln in ((.35, 3.8), (.75, 2.8)):                                 # slime hanging from the forearm
            at = el + dn * q + (0, -.8, 0)
            b.path(fore, [(*at, .6), (*(at - (0, ln * .7, 0)), .48), (*(at - (0, ln, 0)), .68)], .9, "drip")

    for nm, (hip, knee, ank) in L.items():
        thin = .74 if nm == "b" else 1
        th, sn, ft = "thigh_" + nm, "shin_" + nm, "foot_" + nm
        d, e = knee - hip, ank - knee
        b.path(th, [(*hip, 2.5 * thin), (*(hip + d * .3 + (0, 0, .3)), 2.35 * thin), (*(hip + d * .8), 1.4 * thin), (*knee, 1.75 * thin)], 1.8)
        b.path(sn, [(*knee, 1.75 * thin), (*(knee + e * .25 + (0, 0, .55)), 1.6 * thin), (*(knee + e * .7), .98 * thin), (*ank, 1.05 * thin)], 1.6)
        f = np.array([0, 0, -1.]) if nm != "b" else np.array([-.5, 0, -.86])
        sd = np.array([-f[2], 0, f[0]])
        heel = ank * (1, 0, 1) + (0, 1.05, 0)
        b.add(ft, ank, heel - f * 1.4, 1.05, .95, 1)
        for k in (-1.5, -.5, .5, 1.5) if nm != "b" else (-1, 0, 1):
            ball = heel + f * 2.8 + sd * k * .95 + (0, -.1, 0)
            tip = ball + f * (3.9 - abs(k) * .7) + sd * k * 1.05 + (0, -.4, 0)
            b.path(ft, [(*heel, .95), (*ball, .82), (*(ball * .4 + tip * .6 + (0, .3, 0)), .68), (*tip, .48)], .5, "toe%s%s" % (nm, k))

    pos, quads = skin(b.field, (-24, -.8, -21), (24, 62.5, 21), .72)
    keep = pos[quads].mean(1)
    nrm = normals(b.field, pos)
    pos = pull(b.field, pos, nrm)
    pos[:, 1] = np.maximum(pos[:, 1], 0)
    bones, weights = weigh(b, pos)
    n, cols = 2, 128
    p, m = texels(pos, nrm, quads, n)
    mud = np.clip((9 - p[..., 1]) / 9, 0, 1) * .9
    hands = np.isin(bones[quads[:, 0], 0], [i for i, x in enumerate(b.bones) if x[0].startswith("hand")])
    mud = np.maximum(mud, hands[:, None, None] * .45)
    c = slime(b.field, p, m, mud)
    H = sheet(rgba(c), cols, n, "slime_walker")
    fc, fa = film(p, m, .02 + .05 * np.clip((p[..., 1] - 30) / 25, 0, 1) - .1 * hands[:, None, None])
    sheet(rgba(fc, fa), cols, n, "slime_walker_film")
    write("lifeform", b.bones, pos, nrm, quads, bones, weights, n, cols, H, fa.max((1, 2)) > 0, np.zeros((len(pos), 2)))


# ------------------------------------------------------------------ the blob


def blob():
    b = Body()
    r = np.random.default_rng(1911)
    b.bone("blob", None, (0, 0, 0))
    A = lambda *a, **k: b.add("blob", *a, **k)
    A((0, 0, 0), (0, 1, 0), 12.5, 12.5, 2, (1, .66, .95))                       # the middle
    A((1.5, 3.6, -1), (1, 4, -1), 7.2, 7.2, 1.8, (1.05, .74, 1))                  # swollen
    for i in range(9):                                                         # the heap round it
        a = i * 2 * np.pi / 9 + r.uniform(-.25, .25)
        d, s = r.uniform(9.5, 11.5), r.uniform(4.6, 6.2)
        A((np.cos(a) * d, .5, np.sin(a) * d), (np.cos(a) * d, r.uniform(2, 3.4), np.sin(a) * d), s, s * .92, 1.3)
    for i in range(13):                                                        # blisters
        a, d = i * 2.4 + .5, r.uniform(2, 10.5)
        y = 9 * np.sqrt(max(.1, 1 - (d / 16) ** 2)) - .8
        s = r.uniform(1.4, 3.1)
        A((np.cos(a) * d, y, np.sin(a) * d), (np.cos(a) * d, y + .3, np.sin(a) * d), s, s, .8)
    for i in range(15):                                                        # a skirt of slime over the mud
        a = i * 2 * np.pi / 15 + r.uniform(-.2, .2)
        d, s = r.uniform(14, 18), r.uniform(3.2, 4.8)
        A((np.cos(a) * d, .1, np.sin(a) * d), (np.cos(a) * (d + 1.5), .1, np.sin(a) * (d + 1.5)), s, s * .8, 1.2, (1, .22, 1))
    for i in range(10):                                                        # roots, wandering out over the floor and forking
        a = i * 2 * np.pi / 10 + r.uniform(-.22, .22)
        x, z, y, rad = np.cos(a) * 9, np.sin(a) * 9, 4.4, r.uniform(2, 2.6)
        pts, ang, forks = [(x, y, z, rad)], a, []
        steps = r.integers(8, 11)
        for k in range(steps):
            ang += r.normal(0, .3) + (a - ang) * .25
            st = r.uniform(2.4, 3.3)
            x, z = x + np.cos(ang) * st, z + np.sin(ang) * st
            y, rad = max(.35, y * .62), rad * .86
            pts.append((x, y + .25 * (k % 2), z, max(.5, rad)))
            if k in (3, 5, 6):
                forks.append((pts[-1], ang + r.choice((-1, 1)) * r.uniform(.6, .9)))
        b.path("blob", pts, 1.2, "root%d" % i)
        for (x, y, z, rd), an in forks:
            q = [(x, y, z, rd * .85)]
            for k in range(r.integers(2, 5)):
                an += r.normal(0, .3)
                x, z = x + np.cos(an) * 2.4, z + np.sin(an) * 2.4
                q.append((x, .35, z, max(.48, rd * .8 * .8 ** (k + 1))))
            b.path("blob", q, 1, "root%d" % i)
    for i in range(6):                                                         # strands, from high on it down to the floor
        a = i * 2 * np.pi / 6 + .35 + r.uniform(-.2, .2)
        d0, d1 = r.uniform(11, 13), r.uniform(21, 25)
        y0 = r.uniform(5.5, 7)
        m = .55
        b.path("blob", [(np.cos(a) * d0, y0, np.sin(a) * d0, .7), (np.cos(a) * (d0 + (d1 - d0) * m), y0 * .42, np.sin(a) * (d0 + (d1 - d0) * m), .52), (np.cos(a + .04) * d1, .2, np.sin(a + .04) * d1, .95)], .6, "f%d" % i)

    ground = lambda p: np.maximum(b.field(p), -.25 - p[..., 1])                 # it stops at the floor
    pos, quads = skin(ground, (-41, -1.2, -41), (41, 13.5, 41), .85)
    nrm = normals(b.field, pos)
    pos = pull(b.field, pos, nrm)
    pos[:, 1] = np.maximum(pos[:, 1], -.1)
    quads = quads[pos[quads][:, :, 1].max(1) > .05]                              # nothing under it, where nobody sees
    used = np.unique(quads)
    new = np.full(len(pos), 0); new[used] = np.arange(len(used))
    pos, nrm, quads = pos[used], nrm[used], new[quads]
    d = np.hypot(pos[:, 0], pos[:, 2])
    swell = np.clip(1 - d / 18, 0, 1) ** .8 * np.clip(pos[:, 1] / 5, .15, 1)      # how much each corner gives on a beat
    n, cols = 2, 128
    p, m = texels(pos, nrm, quads, n)
    dd = np.hypot(p[..., 0], p[..., 2])
    mud = np.clip((1.7 - p[..., 1]) / 1.7, 0, 1) * np.clip((dd - 11) / 12, .1, 1) * .8
    c = slime(b.field, p, m, mud)
    v = np.maximum(thread(p, 7, .045, 2), .8 * thread(p, 4.2, .04, 0)) * np.clip((21 - dd) / 9, 0, 1) * np.clip(p[..., 1] / 2, 0, 1)
    c = mixc(c, (54, 40, 48), v * .7)                                            # veins, from the middle out
    H = sheet(rgba(c), cols, n, "slime_blob")
    fc, fa = film(p, m, .06 - .1 * np.clip((dd - 14) / 8, 0, 1))
    sheet(rgba(fc, fa), cols, n, "slime_blob_film")
    g = v * np.clip((15 - dd) / 9, 0, 1) * 46                                     # (drawn by how clear it is: a black here would show as black)
    sheet(rgba(np.broadcast_to(np.array([168, 146, 158.]), c.shape), np.where(g > 2, g, 0)), cols, n, "slime_blob_glow")
    write("blob", b.bones, pos, nrm, quads, np.zeros((len(pos), 3), int), np.tile([1., 0, 0], (len(pos), 1)), n, cols, H, fa.max((1, 2)) > 0, np.stack([swell, d], 1))


if __name__ == "__main__":
    sys.exit("The smooth Lifeform and blob, kept as a record: the game now uses the box ones (tools/make_box_creatures.py), and can't read these.")
