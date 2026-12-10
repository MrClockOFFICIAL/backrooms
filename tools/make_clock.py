#!/usr/bin/env python3
"""The Clock Dimension's pieces (9 Dec, from the author's sketch of the "clock guys").

    python3 tools/make_clock.py

Writes: textures/block/shielded_anomalous_alloy.png and clock_crack.png (with their models, blockstates, item definitions and names),
textures/entity/clock_man.png (a 64 x 64 logical map drawn at 8x: mirrors ClockManModel), and the sounds block.backrooms.alloy_hum,
block.backrooms.crack_open and entity.backrooms.clock_man.tick (sounds/clock/*.ogg, sounds.json, subtitles).
The sandbox has no audio device: the sounds have never been heard.
"""
import json
import os
import subprocess
import tempfile
import wave

import numpy as np
from PIL import Image, ImageDraw

R = "src/main/resources/assets/backrooms/"
rng = np.random.default_rng(1209)
lang = json.load(open(R + "lang/en_us.json"))


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(obj, open(path, "w"), indent=1)


def block(name, title, im):
    os.makedirs(R + "textures/block", exist_ok=True)
    im.save(R + f"textures/block/{name}.png")
    w(R + f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{name}"}})
    w(R + f"blockstates/{name}.json", {"variants": {"": {"model": f"backrooms:block/{name}"}}})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/{name}"}})
    lang[f"block.backrooms.{name}"] = title


def noise(h, wd, scale, seed):
    r = np.random.default_rng(seed)
    g = r.random((max(2, h // scale + 2), max(2, wd // scale + 2))).astype(np.float32)
    return np.asarray(Image.fromarray((g * 255).astype(np.uint8)).resize((wd, h), Image.BICUBIC), dtype=np.float32) / 255


# ---------------------------------------------------------------- Shielded Anomalous Alloy: a pale steel shell round a violet core
N = 32
yy, xx = np.mgrid[0:N, 0:N].astype(np.float32)
a = np.zeros((N, N, 3), np.float32)
a[:] = np.array([200, 202, 208], np.float32)
a *= (0.9 + 0.16 * noise(N, N, 4, 1))[..., None]
edge = np.minimum(np.minimum(xx, N - 1 - xx), np.minimum(yy, N - 1 - yy))
a[edge < 2] *= 0.74                                                         # a darker frame
a[(edge >= 2) & (edge < 3)] *= 1.06
for cx, cy in ((4, 4), (27, 4), (4, 27), (27, 27)):                         # rivets
    m = (xx - cx) ** 2 + (yy - cy) ** 2 < 2.6
    a[m] = np.array([236, 238, 242], np.float32)
    m2 = (xx - cx - 0.8) ** 2 + (yy - cy - 0.8) ** 2 < 1.4
    a[m2] *= 0.7
d = np.hypot(xx - 15.5, yy - 15.5)
win = (np.abs(xx - 15.5) < 8) & (np.abs(yy - 15.5) < 8)                      # the window: the alloy inside, glowing
core = np.clip(1 - d / 11, 0, 1)
col = np.stack([108 + 140 * core, 66 + 110 * core, 158 + 97 * core], -1) * (0.85 + 0.3 * noise(N, N, 3, 5))[..., None]
a[win] = col[win]
frame = win & ((np.abs(xx - 15.5) > 6.6) | (np.abs(yy - 15.5) > 6.6))
a[frame] *= 0.5
seam = ((np.abs(xx - 15.5) < 0.7) | (np.abs(yy - 15.5) < 0.7)) & ~win         # the plates meet in a cross
a[seam & (edge >= 3)] *= 0.78
block("shielded_anomalous_alloy", "Shielded Anomalous Alloy", Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)))

# ---------------------------------------------------------------- the crack: a lens of black with a pale violet edge, jagged, with branches
N = 32
im = Image.new("RGBA", (N, N), (0, 0, 0, 0))
dr = ImageDraw.Draw(im)
pts_l, pts_r = [], []
for i in range(N):
    t = i / (N - 1)
    half = 1 + 6.5 * np.sin(np.pi * t) ** 0.8
    c = 15.5 + 2.2 * np.sin(t * 9) + (rng.random() - 0.5) * 1.2
    pts_l.append((c - half - rng.random() * 1.3, i))
    pts_r.append((c + half + rng.random() * 1.3, i))
poly = pts_l + pts_r[::-1]
dr.polygon([(x + 0, y) for x, y in poly], fill=(232, 222, 255, 255))
inner = [(x + (1.2 if k < N else -1.2), y) for k, (x, y) in enumerate(poly)]
dr.polygon(inner, fill=(6, 6, 10, 255))
for sx, sy, ex, ey in ((13, 9, 3, 6), (18, 20, 28, 24), (14, 24, 6, 29), (18, 6, 27, 3)):   # hairline branches
    dr.line([sx, sy, (sx + ex) / 2 + rng.integers(-2, 3), (sy + ey) / 2, ex, ey], fill=(214, 204, 244, 255), width=1)
block("clock_crack", "Clock Crack", im)

# The ring's crack is ONE picture across its 3 x 3 opening (not the single block's picture repeated): a 96 x 96 master is cut into nine
# 32 x 32 tiles crack_t0..t8 (row-major, t0 top-left). Each tile is a thin pane (two faces, like the nether portal), 18 variants by axis.
M, T = 96, 32
r2 = np.random.default_rng(1210)
big = Image.new("RGBA", (M, M), (0, 0, 0, 0))
bd = ImageDraw.Draw(big)
pl, pr = [], []
for i in range(M):
    t = i / (M - 1)
    half = 3 + 27 * np.sin(np.pi * t) ** 0.8
    c = 47.5 + 6 * np.sin(t * 8.5) + 3 * np.sin(t * 23) + (r2.random() - 0.5) * 2.5
    pl.append((c - half - r2.random() * 3.5, i))
    pr.append((c + half + r2.random() * 3.5, i))
poly = pl + pr[::-1]
bd.polygon(poly, fill=(232, 222, 255, 255))
bd.polygon([(x + (3.2 if k < M else -3.2), y) for k, (x, y) in enumerate(poly)], fill=(6, 6, 10, 255))
for sx, sy, ex, ey in ((40, 28, 6, 18), (56, 62, 90, 72), (42, 74, 14, 90), (54, 20, 88, 8), (38, 50, 4, 54), (58, 44, 92, 40)):   # hairline branches
    mx, my = (sx + ex) / 2 + r2.integers(-5, 6), (sy + ey) / 2 + r2.integers(-3, 4)
    bd.line([sx, sy, mx, my, ex, ey], fill=(214, 204, 244, 255), width=2)
for k in range(9):
    c, r = k % 3, k // 3
    big.crop((c * T, r * T, c * T + T, r * T + T)).save(R + f"textures/block/clock_crack_t{k}.png")
bs = {}
for ax in ("x", "z"):
    for k in range(9):
        c, r = k % 3, k // 3
        full, flip = [0, 0, 16, 16], [16, 0, 0, 16]
        if ax == "x":
            faces = {"north": {"uv": flip, "texture": "#t"}, "south": {"uv": full, "texture": "#t"}}
            rng_ = ([0, 0, 6], [16, 16, 10])
        else:
            faces = {"east": {"uv": flip, "texture": "#t"}, "west": {"uv": full, "texture": "#t"}}
            rng_ = ([6, 0, 0], [10, 16, 16])
        w(R + f"models/block/clock_crack_{ax}{k}.json", {"textures": {"t": f"backrooms:block/clock_crack_t{k}", "particle": "backrooms:block/clock_crack"},
                                                         "elements": [{"from": rng_[0], "to": rng_[1], "faces": faces}]})
        bs[f"axis={ax},tile={k}"] = {"model": f"backrooms:block/clock_crack_{ax}{k}"}
    bs[f"axis={ax},tile=9"] = {"model": "backrooms:block/clock_crack"}
w(R + "blockstates/clock_crack.json", {"variants": bs})

# ---------------------------------------------------------------- the clock guy (from the author's pencil sketch: front and back, three of them)
# A round body (an outline circle with a handwritten L on the front; the back shaded in with pencil hatching) on two long thin legs that
# end in a short foot pointing outwards, two thin arms from the sides of the circle, and above it a short bar on a stem. The disc is
# 16 horizontal strips (ClockManModel.STRIP_W) so it is round; each strip's front and back are cut from the master pictures below.
S = 8
STRIP_W = [6, 10, 12, 14, 14, 16, 16, 16, 16, 16, 16, 14, 14, 12, 10, 6]
DEPTH = 4
PAPER = np.array([238, 234, 224], np.float32)
GRAPH = np.array([62, 62, 68], np.float32)


def faces(u, v, wd, h, d):
    return {"top": (u + d, v, wd, d), "bottom": (u + d + wd, v, wd, d), "right": (u, v + d, d, h), "front": (u + d, v + d, wd, h),
            "left": (u + d + wd, v + d, d, h), "back": (u + 2 * d + wd, v + d, wd, h)}


def disc_master(back, seed):
    """A clean disc: a crisp circular outline, a straight geometric L on the front, smooth dark grey shading down the sides; no pencil texture."""
    n = 16 * S
    yy2, xx2 = np.mgrid[0:n, 0:n].astype(np.float32) / n
    r = np.hypot(xx2 - 0.5, yy2 - 0.5)
    aa = 1.0 / n * 1.5
    inside = np.clip((0.46 - r) / aa, 0, 1)
    ring = np.clip((r - 0.43) / aa, 0, 1)                                       # a solid border hugging the outer edge (Beta 1.1 redesign, option B)
    side = np.clip((np.abs(xx2 - 0.5) - 0.1) / 0.36, 0, 1)                    # smooth: pale in the middle, dark grey at the left and right
    side = side * side * (3 - 2 * side)
    face = PAPER * (1 - 0.0) * np.ones((n, n, 1), np.float32)
    dark = np.array([66, 66, 72], np.float32)
    if back:
        side = np.clip(0.55 + 0.45 * side, 0, 1)                              # the back is shaded more evenly
    img = face * (1 - 0.95 * side[..., None]) + dark * (0.95 * side[..., None])
    img = img * (1 - ring[..., None]) + GRAPH * ring[..., None]
    if not back:
        def seg(x0, y0, x1, y1, wd):
            t = np.clip(((xx2 - x0) * (x1 - x0) + (yy2 - y0) * (y1 - y0)) / ((x1 - x0) ** 2 + (y1 - y0) ** 2), 0, 1)
            dd = np.hypot(xx2 - (x0 + t * (x1 - x0)), yy2 - (y0 + t * (y1 - y0)))
            return np.clip((wd - dd) / aa, 0, 1)
        m = np.maximum(seg(0.41, 0.27, 0.41, 0.72, 0.03), seg(0.41, 0.72, 0.62, 0.72, 0.03))      # a plain upright L
        img = img * (1 - m[..., None]) + np.array([30, 30, 34], np.float32) * m[..., None]
    out = np.where(inside[..., None] > 0, img, img)
    return np.clip(out, 0, 255)


FRONT, BACK = disc_master(False, 11), disc_master(True, 17)
ATLAS = 128
tex = np.zeros((ATLAS * S, ATLAS * S, 4), np.float32)


def put(face_xywh, rgb):
    x, y, ww, hh = face_xywh
    tex[y * S:(y + hh) * S, x * S:(x + ww) * S, :3] = rgb
    tex[y * S:(y + hh) * S, x * S:(x + ww) * S, 3] = 255


def pencil(ww, hh, seed):                                                  # (name kept) a flat dark grey, no texture
    return np.broadcast_to(GRAPH * 0.95, (hh * S, ww * S, 3)).copy()


for i, wd in enumerate(STRIP_W):                                           # the disc strips: ClockManModel puts strip i at texOffs(0, 5 * i)
    fs = faces(0, 5 * i, wd, 1, DEPTH)
    x0 = (16 - wd) // 2
    for name, (x, y, ww, hh) in fs.items():
        if name == "front":
            put((x, y, ww, hh), FRONT[i * S:(i + 1) * S, x0 * S:(x0 + wd) * S])
        elif name == "back":
            put((x, y, ww, hh), BACK[i * S:(i + 1) * S, x0 * S:(x0 + wd) * S])
        else:
            put((x, y, ww, hh), pencil(ww, hh, 100 + i) * 0.8)       # the thick rim: dark grey
for nm, (u0, v0, wd, h, d) in {"bar": (48, 0, 6, 2, 2), "stem": (48, 8, 1, 3, 1), "upper_arm": (48, 50, 2, 6, 2), "forearm": (58, 50, 2, 6, 2),
                               "thigh": (68, 50, 2, 7, 2), "shin": (78, 50, 2, 6, 2), "joint": (88, 50, 2, 2, 2), "foot": (48, 34, 5, 1, 2),
                               "cord": (48, 40, 1, 6, 1)}.items():
    for fname, fx in faces(u0, v0, wd, h, d).items():
        put(fx, pencil(fx[2], fx[3], hash(nm + fname) % 1000) * (1.0 if nm != "joint" else 0.8))
for nm, (u0, v0, wd, h, d) in {"blade_a": (0, 90, 5, 3, 1), "blade_b": (14, 90, 4, 2, 1), "blade_c": (26, 90, 3, 1, 1)}.items():   # the two black blades
    for fname, fx in faces(u0, v0, wd, h, d).items():
        put(fx, np.broadcast_to(np.array([16, 16, 20], np.float32), (fx[3] * S, fx[2] * S, 3)).copy())
import clock_hats
clock_hats.paint(tex, S)                                                   # the hats' flat colours (x 96..127)
os.makedirs(R + "textures/entity", exist_ok=True)
Image.fromarray(tex.astype(np.uint8), "RGBA").save(R + "textures/entity/clock_man.png")
lang["entity.backrooms.clock_man"] = "Clock Guy"

# a loose sheet on a Lattice beam (the Lattice's papers; take it to read it): the Dreamworld's sheet, greyer
_p = Image.open(R + "textures/block/dream_paper.png").convert("RGBA")
_a = np.asarray(_p).astype(np.float32)
_a[..., :3] = _a[..., :3] * np.array([0.82, 0.82, 0.84], np.float32)
_p = Image.fromarray(_a.astype(np.uint8), "RGBA")
_p.save(R + "textures/block/lattice_paper.png")
_m = json.load(open(R + "models/block/dream_paper.json"))
_m["textures"] = {"particle": "backrooms:block/lattice_paper", "p": "backrooms:block/lattice_paper"}
w(R + "models/block/lattice_paper.json", _m)
w(R + "blockstates/lattice_paper.json", {"variants": {"": {"model": "backrooms:block/lattice_paper"}}})
w(R + "items/lattice_paper.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/lattice_paper"}})
lang["block.backrooms.lattice_paper"] = "Sheet on the Beam"
# a loose sheet in the Clockwork Suburbs (the Clock Dimension's papers, rdd/Lore place "clock"): the Dreamworld's sheet, warmer
_p = Image.open(R + "textures/block/dream_paper.png").convert("RGBA")
_a = np.asarray(_p).astype(np.float32)
_a[..., :3] = _a[..., :3] * np.array([0.98, 0.93, 0.78], np.float32)
Image.fromarray(np.clip(_a, 0, 255).astype(np.uint8), "RGBA").save(R + "textures/block/clock_paper.png")
_m = json.load(open(R + "models/block/dream_paper.json"))
_m["textures"] = {"particle": "backrooms:block/clock_paper", "p": "backrooms:block/clock_paper"}
w(R + "models/block/clock_paper.json", _m)
w(R + "blockstates/clock_paper.json", {"variants": {"": {"model": "backrooms:block/clock_paper"}}})
w(R + "items/clock_paper.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/clock_paper"}})
lang["block.backrooms.clock_paper"] = "Loose Sheet"
os.makedirs("src/main/resources/data/backrooms/loot_table/blocks", exist_ok=True)
w("src/main/resources/data/backrooms/loot_table/blocks/clock_paper.json", {"type": "minecraft:block", "pools": []})
w("src/main/resources/data/backrooms/loot_table/blocks/lattice_paper.json", {"type": "minecraft:block", "pools": []})

# ---------------------------------------------------------------- sounds
SR = 32000
OUT = R + "sounds/clock/"
os.makedirs(OUT, exist_ok=True)


def t_(n):
    return np.arange(n) / SR


def lp(x, hz, order=4):
    X = np.fft.rfft(x)
    fr = np.fft.rfftfreq(len(x), 1 / SR)
    return np.fft.irfft(X / (1 + (fr / hz) ** order), len(x))


def save(name, x, gain=0.7):
    x = x / (np.max(np.abs(x)) + 1e-9) * gain
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as fh:
        p = fh.name
    with wave.open(p, "wb") as wv:
        wv.setnchannels(1)
        wv.setsampwidth(2)
        wv.setframerate(SR)
        wv.writeframes((x * 32767).astype(np.int16).tobytes())
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", p, "-c:a", "libvorbis", "-q:a", "5", OUT + name + ".ogg"], check=True)
    os.remove(p)


# the alloy's hum: a low steady chord a little out of tune with itself, slow swell, fades at both ends so it can overlap itself
n = int(SR * 3.2)
t = t_(n)
hum = (np.sin(2 * np.pi * 96 * t) + 0.55 * np.sin(2 * np.pi * 144.7 * t + 1) + 0.3 * np.sin(2 * np.pi * 193.3 * t) + 0.12 * np.sin(2 * np.pi * 291 * t))
hum *= 0.8 + 0.2 * np.sin(2 * np.pi * 2.3 * t)
hum *= np.minimum(1, np.minimum(t / 0.5, (t[-1] - t) / 0.7))
save("alloy_hum", lp(hum, 700), 0.5)
# the crack opening: a dry crunch, a low drop, then a thin whine
n = int(SR * 1.6)
t = t_(n)
r = rng.standard_normal(n)
crunch = lp(r, 5000) * np.exp(-t / 0.06) * 1.0 + lp(r, 900) * np.exp(-t / 0.25) * 0.6
for k in range(7):                                                          # snapping pops
    at = int(SR * (0.02 + 0.07 * k + 0.03 * rng.random()))
    crunch[at:at + 160] += rng.standard_normal(160) * np.exp(-np.arange(160) / 40) * 0.6
drop = np.sin(2 * np.pi * (70 - 25 * t) * t) * np.exp(-t / 0.5)
whine = np.sin(2 * np.pi * (1800 + 500 * t) * t) * np.exp(-t / 0.5) * 0.06 * np.minimum(1, t / 0.2)
save("crack_open", lp(crunch + drop * 0.9 + whine, 6000), 0.8)
# a clock guy's tick: a small dry click, then a quieter echo of it
n = int(SR * 0.4)
t = t_(n)
tick = np.sin(2 * np.pi * 2300 * t) * np.exp(-t / 0.012) + 0.5 * np.sin(2 * np.pi * 3100 * t) * np.exp(-t / 0.008)
tick[int(SR * 0.19):] += (np.sin(2 * np.pi * 1800 * t) * np.exp(-t / 0.012))[:n - int(SR * 0.19)] * 0.45
save("tick", tick, 0.5)

d = json.load(open(R + "sounds.json"))
for key, sub, files, att in (("block.backrooms.alloy_hum", "Something hums", "clock/alloy_hum", 16), ("block.backrooms.crack_open", "A crack opens", "clock/crack_open", 24),
                             ("entity.backrooms.clock_man.tick", "A clock ticks", "clock/tick", 14)):
    d[key] = {"subtitle": "subtitles.backrooms." + key.split("backrooms.")[1], "sounds": [{"name": "backrooms:" + files, "attenuation_distance": att}]}
    lang["subtitles.backrooms." + key.split("backrooms.")[1]] = sub
json.dump(d, open(R + "sounds.json", "w"), indent=1)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1)
print("wrote the clock dimension's blocks, clock guy texture and sounds")
