#!/usr/bin/env python3
"""The Reality Displacement Device's sounds, synthesised: power-up, the coil hum, synchronisation, the distortion, crackling,
the deep opening and soft closing of the rift, the alarm, a shock, the computer booting, and travel through.

    python3 tools/make_rdd_sounds.py
"""
import json
import os
import subprocess
import tempfile
import wave

import numpy as np

R = "src/main/resources/assets/backrooms/"
SR = 32000
rng = np.random.default_rng(31)


def t(sec):
    return np.arange(int(sec * SR)) / SR


def env(x, a=0.02, r=0.2):
    n = len(x)
    e = np.ones(n)
    na, nr = int(a * SR), int(r * SR)
    if na: e[:na] = np.linspace(0, 1, na)
    if nr: e[-nr:] *= np.linspace(1, 0, nr)
    return x * e


def lowpass(x, k):
    return np.convolve(x, np.ones(k) / k, mode="same")


def crackle(n, density=0.004):
    out = np.zeros(n)
    idx = rng.random(n) < density
    out[idx] = rng.standard_normal(idx.sum()) * 1.5
    return lowpass(out, 3)


def hum(sec, f0=60):
    x = t(sec)
    s = sum(np.sin(2 * np.pi * f0 * k * x) / k for k in (1, 2, 3, 5))
    return s * (0.8 + 0.2 * np.sin(2 * np.pi * 0.7 * x))


def save(name, x):
    x = x / (np.max(np.abs(x)) + 1e-9) * 0.7
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as fh:
        path = fh.name
    with wave.open(path, "wb") as wv:
        wv.setnchannels(1); wv.setsampwidth(2); wv.setframerate(SR)
        wv.writeframes((x * 32767).astype(np.int16).tobytes())
    os.makedirs(R + "sounds/block/rdd", exist_ok=True)
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", path, "-c:a", "libvorbis", "-q:a", "4", R + f"sounds/block/rdd/{name}.ogg"], check=True)
    os.remove(path)


x = t(3.0)
sweep = np.sin(2 * np.pi * np.cumsum(40 + 80 * (x / 3) ** 1.5) / SR) * (x / 3)
save("startup", env(sweep + hum(3.0, 50) * 0.4 * (x / 3) + crackle(len(x), 0.002) * 0.5 + (np.abs(x - 0.1) < 0.01) * rng.standard_normal(len(x)), 0.01, 0.3))
save("hum", env(hum(3.0, 55) + lowpass(rng.standard_normal(len(t(3.0))), 40) * 0.3, 0.3, 0.3))
x = t(2.5)
save("sync", env(np.sin(2 * np.pi * 220 * x) * (0.5 + 0.5 * np.sin(2 * np.pi * 6 * x * (1 + x))) * 0.6 + hum(2.5, 55) * 0.4, 0.05, 0.4))
x = t(2.5)
save("distort", env(np.sin(2 * np.pi * (90 + 40 * np.sin(2 * np.pi * 3 * x)) * x) * 0.6 + lowpass(rng.standard_normal(len(x)), 8) * 0.5 * np.sin(np.pi * x / 2.5), 0.2, 0.5))
x = t(1.2)
save("crackle", env(crackle(len(x), 0.02) + lowpass(rng.standard_normal(len(x)), 2) * 0.1, 0.005, 0.3))
x = t(4.0)
boom = np.sin(2 * np.pi * (35 + 25 * np.exp(-x * 2)) * x) * np.exp(-x * 0.8)
whoosh = lowpass(rng.standard_normal(len(x)), 30) * np.exp(-((x - 0.8) ** 2) * 2)
save("open", env(boom * 1.2 + whoosh + hum(4.0, 40) * 0.2 * np.exp(-x), 0.01, 0.8))
x = t(2.0)
save("close", env(lowpass(rng.standard_normal(len(x)), 25) * (x / 2) ** 2 * np.exp(-(x - 1.6) * 6 * (x > 1.6)) + np.sin(2 * np.pi * 70 * x) * 0.3 * (1 - x / 2), 0.4, 0.1))
x = t(2.0)
save("alarm", env(np.sign(np.sin(2 * np.pi * 880 * x)) * 0.3 * ((x * 4) % 1 < 0.5), 0.01, 0.1))
x = t(0.6)
save("shock", env(crackle(len(x), 0.08) * 1.5 + np.sin(2 * np.pi * 120 * x) * np.exp(-x * 8), 0.002, 0.2))
x = t(1.4)
beeps = sum(np.sin(2 * np.pi * f * x) * ((x > s) & (x < s + 0.12)) for f, s in ((660, 0.1), (880, 0.35), (990, 0.6)))
save("boot", env(beeps * 0.6 + lowpass(rng.standard_normal(len(x)), 4) * 0.08, 0.01, 0.2))
x = t(1.5)
save("travel", env(lowpass(rng.standard_normal(len(x)), 12) * np.sin(np.pi * x / 1.5) + np.sin(2 * np.pi * (300 - 200 * x / 1.5) * x) * 0.4, 0.05, 0.3))

S = R + "sounds.json"
d = json.load(open(S))
lang = json.load(open(R + "lang/en_us.json"))
subs = {"startup": "Device powers up", "hum": "Displacement coils hum", "sync": "Coils synchronise", "distort": "Reality warps",
        "crackle": "Electricity crackles", "open": "A rift tears open", "close": "A rift closes", "alarm": "Device alarm",
        "shock": "Electric shock", "boot": "Computer boots", "travel": "Something passes through a rift"}
for k, sub in subs.items():
    d[f"block.backrooms.rdd.{k}"] = {"subtitle": f"subtitles.backrooms.rdd.{k}", "sounds": [{"name": f"backrooms:block/rdd/{k}", "attenuation_distance": 32}]}
    lang[f"subtitles.backrooms.rdd.{k}"] = sub
json.dump(d, open(S, "w"), indent=1)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1)
print("rdd sounds done")
