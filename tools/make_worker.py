#!/usr/bin/env python3
"""The Ouroboros Sector's workers: a smoky black, faceless figure in dusty slate-blue overalls and a
scuffed yellow hard hat (a 64 x 64 humanoid skin; the hat is drawn on the head's overlay layer); and
their sounds: hammer blows on metal, a cutting saw, a welding torch's crackle, a clatter of dropped
materials, and their heavy, dragging footsteps.

    python3 tools/make_worker.py
"""
import json
import os
import subprocess
import tempfile
import wave

import numpy as np
from PIL import Image

R = "src/main/resources/assets/backrooms/"
rng = np.random.default_rng(1414)
img = np.zeros((64, 64, 4), float)


def paint(x0, y0, x1, y1, col, amt=16):
    h, w = y1 - y0, x1 - x0
    a = np.ones((h, w, 3)) * np.array(col, float) + (rng.random((h, w, 1)) - 0.5) * amt
    img[y0:y1, x0:x1, :3] = a
    img[y0:y1, x0:x1, 3] = 255


SHADOW = (18, 18, 22)
OVERALL = (58, 68, 86)
DUST = (120, 116, 104)
# the head: smoke, no face at all
paint(0, 0, 32, 16, SHADOW, 10)
# the body: shadow at the shoulders, the bib of the overalls from a little way down, straps, a pocket, dust
paint(16, 16, 40, 32, SHADOW, 10)
paint(20, 23, 28, 32, OVERALL)                                   # front
paint(32, 23, 40, 32, OVERALL)                                   # back
paint(16, 26, 20, 32, OVERALL); paint(28, 26, 32, 32, OVERALL)    # sides, from the waist
for x in (21, 26):
    paint(x, 20, x + 1, 23, OVERALL); paint(x + 12, 20, x + 13, 23, OVERALL)    # the straps, front and back
paint(22, 25, 26, 28, (48, 56, 72))                              # the bib pocket
img[20, 21:22, :3] = (160, 150, 90); img[20, 26:27, :3] = (160, 150, 90)       # buckles
# the arms: shadow sleeves, smoke hands
paint(40, 16, 56, 32, SHADOW, 10)
# the legs: overalls, boots
paint(0, 16, 16, 32, OVERALL)
paint(0, 29, 16, 32, (40, 32, 26))
paint(4, 16, 12, 20, (40, 32, 26))
# dust over the overalls
for _ in range(220):
    x, y = rng.integers(0, 40), rng.integers(16, 32)
    if img[y, x, 3] > 0 and tuple(img[y, x, :3] // 30) != tuple(np.array(SHADOW) // 30):
        img[y, x, :3] = img[y, x, :3] * 0.5 + np.array(DUST) * 0.5
# the hard hat, on the head's overlay: the top, and a band round the upper sides
HAT = (206, 166, 48)
paint(40, 0, 48, 8, HAT, 22)                                     # top
for x0 in (32, 40, 48, 56):
    paint(x0, 8, x0 + 8, 11, HAT, 22)
    img[11, x0:x0 + 8, :3] = (150, 118, 30); img[11, x0:x0 + 8, 3] = 255        # the brim's edge
Image.fromarray(np.clip(img, 0, 255).astype(np.uint8)).save(R + "textures/entity/ouroboros_worker.png")

# ----------------------------------------------------------------------------- sounds
SR = 32000
OUT = R + "sounds/entity/"
os.makedirs(OUT, exist_ok=True)


def t_(sec):
    return np.arange(int(sec * SR)) / SR


def bandpass(x, lo, hi):
    X = np.fft.rfft(x)
    f = np.fft.rfftfreq(len(x), 1 / SR)
    g = 1 / (1 + (lo / np.maximum(f, 1)) ** 4) / (1 + (f / hi) ** 4)
    return np.fft.irfft(X * g, len(x))


def save(name, x, gain=0.9):
    x = x / (np.max(np.abs(x)) + 1e-9) * gain
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as fh:
        path = fh.name
    with wave.open(path, "wb") as wv:
        wv.setnchannels(1); wv.setsampwidth(2); wv.setframerate(SR)
        wv.writeframes((x * 32767).astype(np.int16).tobytes())
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", path, "-c:a", "libvorbis", "-q:a", "4", OUT + name + ".ogg"], check=True)
    os.remove(path)
    print("wrote", name)


def echo(x):
    y = x.copy()
    for d, g in ((0.17, 0.35), (0.41, 0.2), (0.77, 0.1)):
        s = int(d * SR); y[s:] += x[:-s] * g
    return y


# (what the workers hammer, cut, weld and drop is the construction site's own sound now: tools/site_audio/build_library.py)
for i in range(2):                                               # heavy, dragging boots
    t = t_(0.5)
    x = bandpass(rng.standard_normal(len(t)), 60, 900) * np.exp(-t * 18) + bandpass(rng.standard_normal(len(t)), 400, 3000) * np.exp(-((t - 0.12) * 20) ** 2) * 0.4
    save(f"worker_step{i + 1}", x, 0.6)

S = R + "sounds.json"
d = json.load(open(S))
d["entity.backrooms.worker.step"] = {"subtitle": "subtitles.backrooms.worker.step", "sounds": [{"name": f"backrooms:entity/worker_step{i}"} for i in (1, 2)]}
json.dump(d, open(S, "w"), indent=1)
L = R + "lang/en_us.json"
lang = json.load(open(L))
lang.update({"subtitles.backrooms.worker.step": "Heavy footsteps",
             "entity.backrooms.ouroboros_worker": "Ouroboros Worker", "item.backrooms.ouroboros_worker_spawn_egg": "Ouroboros Worker Spawn Egg"})
json.dump(lang, open(L, "w"), indent=1)
