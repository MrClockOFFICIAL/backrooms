#!/usr/bin/env python3
"""The Lattice: its blocks (clean flat black, white and gray beams, white slats, numbered plates), the black
core's texture and its two sounds (a slow hollow wind for the whole dimension, a low hum for the core).

    python3 tools/make_lattice.py
"""
import json
import os
import subprocess
import tempfile
import wave

import numpy as np
from PIL import Image, ImageDraw

R = "src/main/resources/assets/backrooms/"
BT = R + "textures/block/"
rng = np.random.default_rng(4040)
lang = json.load(open(R + "lang/en_us.json"))


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(obj, open(path, "w"), indent=1)


def block(name, title, im, props=None):
    im.save(BT + name + ".png")
    w(R + f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{name}"}})
    w(R + f"blockstates/{name}.json", {"variants": {"": {"model": f"backrooms:block/{name}"}}})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/{name}"}})
    lang[f"block.backrooms.{name}"] = title


def flat(col, edge=0.93):
    a = np.zeros((16, 16, 4), np.uint8)
    a[..., :3] = col
    a[..., 3] = 255
    a[0, :, :3] = (np.array(col) * edge).astype(np.uint8)         # a faint seam on two edges so beams read as stacked blocks
    a[:, 0, :3] = (np.array(col) * edge).astype(np.uint8)
    return Image.fromarray(a)


block("lattice_black", "Lattice Beam (Black)", flat((16, 16, 18), 1.6))
block("lattice_white", "Lattice Beam (White)", flat((244, 244, 246), 0.9))
block("lattice_gray", "Lattice Beam (Gray)", flat((142, 144, 150), 0.88))

slat = np.zeros((16, 16, 4), np.uint8)
slat[..., :3] = (240, 240, 242)
slat[..., 3] = 255
for y in range(16):
    if y % 4 in (1, 2):
        slat[y, :, :3] = (212, 212, 216)
block("lattice_slat", "Lattice Slat", Image.fromarray(slat))

# numbered plates: a gray plate with a black digit, 0-9, picked by block state
os.makedirs(R + "models/block", exist_ok=True)
for n in range(10):
    im = Image.new("RGBA", (16, 16), (150, 152, 158, 255))
    d = ImageDraw.Draw(im)
    d.rectangle([1, 1, 14, 14], outline=(96, 98, 104, 255))
    d.text((5, 3), str(n), fill=(10, 10, 12, 255))
    im.save(BT + f"lattice_plate_{n}.png")
    w(R + f"models/block/lattice_plate_{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/lattice_plate_{n}"}})
w(R + "blockstates/lattice_plate.json", {"variants": {f"number={n}": {"model": f"backrooms:block/lattice_plate_{n}"} for n in range(10)}})
w(R + "items/lattice_plate.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/lattice_plate_0"}})
lang["block.backrooms.lattice_plate"] = "Lattice Plate"

# the core: pure black, a thin pale line along every edge (64 x 32 model texture, cube 16 x 16 x 16 at the origin)
core = np.zeros((32, 64, 4), np.uint8)
core[..., 3] = 255
core[..., :3] = 6
for (x0, y0, ww, hh) in ((16, 0, 16, 16), (32, 0, 16, 16), (0, 16, 16, 16), (16, 16, 16, 16), (32, 16, 16, 16), (48, 16, 16, 16)):
    core[y0, x0:x0 + ww, :3] = 150
    core[y0 + hh - 1, x0:x0 + ww, :3] = 150
    core[y0:y0 + hh, x0, :3] = 150
    core[y0:y0 + hh, x0 + ww - 1, :3] = 150
os.makedirs(R + "textures/entity", exist_ok=True)
Image.fromarray(core).save(R + "textures/entity/lattice_core.png")
lang["entity.backrooms.lattice_core"] = "Black Block"

# ------------------------------------------------------------------ sounds
SR = 32000
OUT = R + "sounds/ambient/lattice/"
os.makedirs(OUT, exist_ok=True)


def lp(x, hz):
    X = np.fft.rfft(x)
    f = np.fft.rfftfreq(len(x), 1 / SR)
    return np.fft.irfft(X / (1 + (f / hz) ** 4), len(x))


def band(x, lo, hi):
    X = np.fft.rfft(x)
    f = np.fft.rfftfreq(len(x), 1 / SR)
    return np.fft.irfft(X / (1 + (lo / np.maximum(f, 1)) ** 4) / (1 + (f / hi) ** 4), len(x))


def save(name, x, gain=0.85):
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


# hollow wind: a long loop of filtered noise whose pitch drifts, with a faint tube-like resonance; loops (cross-faded ends)
n = SR * 24
t = np.arange(n) / SR
noise = rng.standard_normal(n)
wind = np.zeros(n)
for centre, amt in ((170, 1.0), (340, 0.6), (510, 0.35)):
    sweep = centre * (1 + 0.18 * np.sin(2 * np.pi * t / 24 * 1 + centre) + 0.07 * np.sin(2 * np.pi * t / 8))
    wind += band(noise, centre * 0.6, centre * 1.5) * amt * (0.6 + 0.4 * np.sin(2 * np.pi * t / 12 + centre))
wind = lp(wind, 900) * (0.55 + 0.45 * np.sin(2 * np.pi * t / 24) ** 2)
fade = int(SR * 2)
wind[:fade] = wind[:fade] * np.linspace(0, 1, fade) + wind[-fade:] * np.linspace(1, 0, fade)
wind = wind[:-fade]
save("wind", wind, 0.7)
# the core's hum: low and steady with a slow beat
n = SR * 6
t = np.arange(n) / SR
hum = np.sin(2 * np.pi * 55 * t) + 0.6 * np.sin(2 * np.pi * 55.7 * t) + 0.25 * np.sin(2 * np.pi * 110 * t) + lp(rng.standard_normal(n), 120) * 0.4
save("hum", hum * (0.8 + 0.2 * np.sin(2 * np.pi * t / 6 * 1)), 0.6)

S = R + "sounds.json"
d = json.load(open(S))
d["ambient.backrooms.lattice.wind"] = {"subtitle": "subtitles.backrooms.lattice.wind", "sounds": [{"name": "backrooms:ambient/lattice/wind", "stream": True, "attenuation_distance": 48}]}
d["ambient.backrooms.lattice.hum"] = {"subtitle": "subtitles.backrooms.lattice.hum", "sounds": [{"name": "backrooms:ambient/lattice/hum", "attenuation_distance": 24}]}
lang["subtitles.backrooms.lattice.wind"] = "Hollow wind"
lang["subtitles.backrooms.lattice.hum"] = "Something hums"
json.dump(d, open(S, "w"), indent=1)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1)
print("lattice assets done")
