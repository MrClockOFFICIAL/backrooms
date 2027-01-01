"""Shared bits for building block and item models out of boxes, on a sheet of material swatches.

A Sheet is a G x G grid of P-pixel swatches (optionally several animation frames tall); each face
of a box maps onto one whole swatch. Boxes can be moved, turned a quarter turn, or toppled, so one
piece of furniture can be drawn standing, sunk into the floor, knocked over, or half through a wall.
"""
import json
import math
import os
import zlib

import numpy as np
from PIL import Image

R = "src/main/resources/assets/backrooms/"


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as fh:
        json.dump(obj, fh, indent=1)


class Sheet:
    def __init__(self, name, kind="block", grid=4, px=32, frames=1, frametime=2):
        self.name, self.kind, self.g, self.p, self.frames, self.frametime = name, kind, grid, px, frames, frametime
        self.img = np.zeros((px * grid * frames, px * grid, 4), np.uint8)
        self.cells = {}

    @property
    def ref(self):
        return f"backrooms:{self.kind}/{self.name}"

    def cell(self, key, draw):
        """draw(frame, rng, p) -> p x p x 4 array. Returns the swatch's uv rect."""
        i = len(self.cells)
        assert i < self.g * self.g, (self.name, "out of swatches")
        cx, cy = i % self.g, i // self.g
        for f in range(self.frames):
            rng = np.random.default_rng(zlib.crc32((self.name + key).encode()))
            a = np.clip(draw(f, rng, self.p), 0, 255).astype(np.uint8)
            y0 = f * self.p * self.g + cy * self.p
            self.img[y0:y0 + self.p, cx * self.p:(cx + 1) * self.p] = a
        u = 16 / self.g
        self.cells[key] = [cx * u, cy * u, (cx + 1) * u, (cy + 1) * u]
        return self.cells[key]

    def save(self):
        path = R + f"textures/{self.kind}/{self.name}.png"
        os.makedirs(os.path.dirname(path), exist_ok=True)
        Image.fromarray(self.img).save(path)
        meta = path + ".mcmeta"
        if self.frames > 1:
            w(meta, {"animation": {"frametime": self.frametime, "interpolate": True}})
        elif os.path.exists(meta):
            os.remove(meta)


# ----------------------------------------------------------------------------- drawing

def grid(p):
    return np.mgrid[0:p, 0:p].astype(float)


def fill(rgb, p, a=255):
    out = np.zeros((p, p, 4))
    out[..., :3] = rgb
    out[..., 3] = a
    return out


def grain(rng, amt, p):
    return (rng.random((p, p, 1)) - 0.5) * amt


def soft_noise(rng, p, scale=4):
    n = rng.random((max(2, p // scale), max(2, p // scale)))
    return np.asarray(Image.fromarray((n * 255).astype(np.uint8)).resize((p, p), Image.BICUBIC), float) / 255


def shade_edges(a, amt, p):
    y, x = grid(p)
    e = np.minimum.reduce([x, y, p - 1 - x, p - 1 - y])
    a[..., :3] *= (1 - amt * (e < max(1, p // 16)))[..., None]
    return a


def solid(col, amt=14, edge=0.15, spots=None, felt=0.0):
    """A plain material; `felt` adds the fuzzy, hand-made grain of something crafted from felt and clay."""
    def d(f, rng, p):
        a = fill(col, p)
        a[..., :3] += grain(rng, amt, p)
        if spots:
            n = soft_noise(rng, p)
            a[..., :3] = np.where((n > spots[1])[..., None], np.array(spots[0]) + grain(rng, amt, p), a[..., :3])
        if felt:
            fib = rng.random((p, p))
            a[..., :3] *= (1 + felt * (soft_noise(rng, p, 2)[..., None] - 0.5) + felt * 0.6 * (fib[..., None] - 0.5))
        return shade_edges(a, edge, p)
    return d


# ----------------------------------------------------------------------------- boxes

FACES = ["north", "south", "east", "west", "up", "down"]


def box(f, t, uv, rot=None, faces=None, shade=True, light=0):
    fc = {}
    for d in (faces or FACES):
        r = uv.get(d) if isinstance(uv, dict) else uv
        if r is None:
            continue
        fc[d] = {"uv": r, "texture": "#t"}
    e = {"from": [round(v, 3) for v in f], "to": [round(v, 3) for v in t], "faces": fc}
    if rot:
        e["rotation"] = rot
    if not shade:
        e["shade_direction_override"] = "up"
    if light:
        e["light_emission"] = light
    return e


def rot(axis, angle, origin):
    return {"axis": axis, "angle": angle, "origin": origin}


def moved(els, dx=0, dy=0, dz=0):
    out = []
    for e in els:
        e = json.loads(json.dumps(e))
        e["from"] = [e["from"][0] + dx, e["from"][1] + dy, e["from"][2] + dz]
        e["to"] = [e["to"][0] + dx, e["to"][1] + dy, e["to"][2] + dz]
        if "rotation" in e:
            o = e["rotation"]["origin"]
            e["rotation"]["origin"] = [o[0] + dx, o[1] + dy, o[2] + dz]
        out.append(e)
    return out


def toppled(els, lift=0.0):
    """Knocked over forward (onto its front, toward north): a quarter turn about x, then set down on the floor."""
    out = []
    for e in els:
        e = json.loads(json.dumps(e))
        (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
        e["from"], e["to"] = [x0, z0 - 8, 8 - y1], [x1, z1 - 8, 8 - y0]
        m = {"up": "north", "north": "down", "down": "south", "south": "up"}
        e["faces"] = {m.get(k, k): v for k, v in e["faces"].items()}
        e.pop("rotation", None)
        out.append(e)
    low = min(e["from"][1] for e in out)
    return moved(out, dy=-low + lift)


def clamp_els(els):
    """Model coordinates must stay within -16..32."""
    for e in els:
        e["from"] = [max(-16, min(32, v)) for v in e["from"]]
        e["to"] = [max(-16, min(32, v)) for v in e["to"]]
    return els


def model(path_name, sheet, elements, display=None, ambient=True, kind="block"):
    m = {"textures": {"t": sheet.ref, "particle": sheet.ref}, "elements": clamp_els(elements)}
    if display:
        m["display"] = display
    if not ambient:
        m["ambientocclusion"] = False
    w(R + f"models/{kind}/{path_name}.json", m)
    return f"backrooms:{kind}/{path_name}"


BLOCK_DISPLAY = {
    "gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.625, 0.625, 0.625]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.25, 0.25, 0.25]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.5, 0.5, 0.5]},
    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.375, 0.375, 0.375]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.4, 0.4, 0.4]},
    "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 0, 0], "scale": [0.4, 0.4, 0.4]},
}


def scaled_display(s):
    d = json.loads(json.dumps(BLOCK_DISPLAY))
    for k in d:
        d[k]["scale"] = [v * s for v in d[k]["scale"]]
    return d


ROT = {"north": 0, "east": 90, "south": 180, "west": 270}


