#!/usr/bin/env python3
"""Oosna's sounds: nearly silent. A slow breath, a low hum a little off the Lattice wind's pitch, a soft click when he notices someone,
a short flinch, iron bars creaking under a tentacle, and a wet rustle when something touches him.

    python3 tools/make_oosna_sounds.py

Writes sounds/entity/oosna/*.ogg and registers entity.backrooms.oosna.* in sounds.json (and the subtitles in lang/en_us.json).
Never heard by ear by the author of this script (the sandbox has no audio device).
"""
import json
import os
import subprocess
import tempfile
import wave

import numpy as np

R = "src/main/resources/assets/backrooms/"
OUT = R + "sounds/entity/oosna/"
os.makedirs(OUT, exist_ok=True)
SR = 32000
rng = np.random.default_rng(1212)


def lp(x, hz, order=4):
    X = np.fft.rfft(x)
    f = np.fft.rfftfreq(len(x), 1 / SR)
    return np.fft.irfft(X / (1 + (f / hz) ** order), len(x))


def band(x, lo, hi):
    X = np.fft.rfft(x)
    f = np.fft.rfftfreq(len(x), 1 / SR)
    return np.fft.irfft(X / (1 + (lo / np.maximum(f, 1)) ** 4) / (1 + (f / hi) ** 4), len(x))


def env(n, a, d, shape=2.0):
    t = np.arange(n) / SR
    return np.minimum(t / max(a, 1e-4), 1) * np.exp(-np.maximum(t - a, 0) / d * shape)


def save(name, x, gain=0.8):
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


def t_(n):
    return np.arange(n) / SR


# breath: a slow in and out through the nose, two seconds, a little rasp on the out
n = int(SR * 2.6)
t = t_(n)
bi = band(rng.standard_normal(n), 300, 1800) * np.sin(np.pi * np.clip(t / 1.1, 0, 1)) ** 2 * (t < 1.1)
bo = band(rng.standard_normal(n), 200, 1100) * np.sin(np.pi * np.clip((t - 1.2) / 1.3, 0, 1)) ** 2 * (t >= 1.2) * 1.2
save("breath", lp(bi + bo, 2500), 0.55)
# hum: low, a little off the wind's drone, with a slow wobble and a thin second voice
n = SR * 5
t = t_(n)
hum = np.sin(2 * np.pi * (96 + 2 * np.sin(2 * np.pi * t / 5)) * t) + 0.5 * np.sin(2 * np.pi * 144.7 * t) + 0.25 * np.sin(2 * np.pi * 193 * t) + lp(rng.standard_normal(n), 220) * 0.3
hum *= np.sin(np.pi * t / 5) ** 1.5
save("hum", hum, 0.5)
# notice: a soft dry click, then a small intake of breath
n = int(SR * 0.9)
t = t_(n)
click = band(rng.standard_normal(n), 900, 5000) * env(n, 0.002, 0.03, 4)
intake = band(rng.standard_normal(n), 400, 2200) * np.clip(np.sin(np.pi * np.clip((t - 0.2) / 0.55, 0, 1)), 0, 1) ** 2 * 0.5
save("notice", click + intake, 0.6)
# flinch: a short strained breath out with a low grunt under it
n = int(SR * 0.7)
t = t_(n)
grunt = np.sin(2 * np.pi * (82 - 25 * t) * t) * env(n, 0.02, 0.25) * 0.9
puff = band(rng.standard_normal(n), 250, 1600) * env(n, 0.03, 0.22) * 0.8
save("flinch", grunt + puff, 0.7)
# bars: iron creaking: a few resonant ringing partials with a slow slide
n = int(SR * 1.4)
t = t_(n)
bars = sum(np.sin(2 * np.pi * (f0 + 12 * np.sin(2 * np.pi * 3.1 * t + f0)) * t) * a for f0, a in ((412, 1), (655, 0.6), (1130, 0.35), (1790, 0.2)))
bars *= env(n, 0.05, 0.5, 3) * (0.6 + 0.4 * np.sin(2 * np.pi * 7 * t))
bars += band(rng.standard_normal(n), 800, 4000) * env(n, 0.01, 0.12, 4) * 0.3
save("bars", lp(bars, 3000), 0.5)
# twitch: a soft wet rustle
n = int(SR * 0.6)
r = band(rng.standard_normal(n), 500, 3000) * env(n, 0.04, 0.2) * (0.5 + 0.5 * np.sin(2 * np.pi * 14 * t_(n)))
save("twitch", lp(r, 2500), 0.45)

S = R + "sounds.json"
d = json.load(open(S))
lang = json.load(open(R + "lang/en_us.json"))
for k, sub, att in (("breath", "Something breathes", 16), ("hum", "Something hums", 24), ("notice", "Something notices", 16),
                    ("flinch", "Something flinches", 16), ("bars", "Iron creaks", 16), ("twitch", "Something stirs", 12)):
    d[f"entity.backrooms.oosna.{k}"] = {"subtitle": f"subtitles.backrooms.oosna.{k}", "sounds": [{"name": f"backrooms:entity/oosna/{k}", "attenuation_distance": att}]}
    lang[f"subtitles.backrooms.oosna.{k}"] = sub
lang["entity.backrooms.oosna"] = "Oosna"
json.dump(d, open(S, "w"), indent=1)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1)
print("wrote oosna sounds")
