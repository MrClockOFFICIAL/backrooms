#!/usr/bin/env python3
"""The Collective's ambience: loops for a corridor (a tight, dry hum), a great hall (a long hollow drone with slow swells of air),
fluorescent rooms (a buzz); and distant one-shots: a drip, a metal impact, a deep boom far off, concrete creaking, a vent.

    python3 tools/make_collective_sounds.py
"""
import json
import os
import subprocess
import tempfile
import wave

import numpy as np

R = "src/main/resources/assets/backrooms/"
SR = 32000
rng = np.random.default_rng(42)


def t(s):
    return np.arange(int(s * SR)) / SR


def lp(x, k):
    return np.convolve(x, np.ones(k) / k, mode="same")


def reverb(x, decay=0.5, delays=(0.031, 0.047, 0.071, 0.113, 0.17), gain=0.45):
    out = x.copy()
    for d in delays:
        n = int(d * SR)
        out[n:] += x[:-n] * gain
        gain *= decay + 0.25
    return out


def loopify(x, fade=0.4):
    n = int(fade * SR)
    x = x.copy()
    x[:n] = x[:n] * np.linspace(0, 1, n) + x[-n:] * np.linspace(1, 0, n)
    return x[:-n]


def save(name, x, vol=0.6):
    x = x / (np.max(np.abs(x)) + 1e-9) * vol
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as fh:
        path = fh.name
    with wave.open(path, "wb") as wv:
        wv.setnchannels(1); wv.setsampwidth(2); wv.setframerate(SR)
        wv.writeframes((x * 32767).astype(np.int16).tobytes())
    os.makedirs(R + "sounds/ambient/collective", exist_ok=True)
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", path, "-c:a", "libvorbis", "-q:a", "3", R + f"sounds/ambient/collective/{name}.ogg"], check=True)
    os.remove(path)


x = t(8.4)
save("hum", loopify(sum(np.sin(2 * np.pi * f * x) / k for k, f in enumerate((50, 100, 150, 247), 1)) * 0.5 + lp(rng.standard_normal(len(x)), 60) * 0.25), 0.45)
x = t(12.4)
air = lp(rng.standard_normal(len(x)), 400) * 3 * (0.6 + 0.4 * np.sin(2 * np.pi * x / 6.2))
drone = np.sin(2 * np.pi * 38 * x) * 0.6 + np.sin(2 * np.pi * 57 * x + np.sin(x * 0.7)) * 0.3
save("hall", loopify(reverb(air + drone, 0.6, (0.09, 0.17, 0.29, 0.43, 0.61))), 0.55)
x = t(6.4)
buzz = np.sign(np.sin(2 * np.pi * 120 * x)) * 0.15 + np.sin(2 * np.pi * 240 * x) * 0.2 + lp(rng.standard_normal(len(x)), 3) * 0.05
save("buzz", loopify(buzz * (0.9 + 0.1 * np.sin(2 * np.pi * 0.3 * x))), 0.3)
x = t(1.2)
save("drip", reverb(np.sin(2 * np.pi * (900 + 600 * np.exp(-x * 30)) * x) * np.exp(-x * 25), 0.55))
x = t(2.5)
clang = sum(np.sin(2 * np.pi * f * x) * np.exp(-x * d) for f, d in ((210, 3), (317, 4), (523, 6), (811, 8))) + rng.standard_normal(len(x)) * np.exp(-x * 60) * 0.8
save("impact", reverb(clang, 0.6, (0.07, 0.13, 0.21, 0.33)))
x = t(5)
save("boom", reverb(np.sin(2 * np.pi * (30 + 15 * np.exp(-x)) * x) * np.exp(-x * 0.9) + lp(rng.standard_normal(len(x)), 200) * np.exp(-x * 1.5) * 2, 0.7, (0.11, 0.23, 0.41, 0.67)))
x = t(2.2)
creak = np.sin(2 * np.pi * (70 + 30 * np.sin(x * 3)) * x) * (np.sin(np.pi * x / 2.2) ** 2) * (0.6 + 0.4 * (rng.random(len(x)) > 0.98))
save("creak", reverb(creak + lp(rng.standard_normal(len(x)), 20) * 0.1 * np.sin(np.pi * x / 2.2), 0.5))
x = t(3)
save("vent", lp(rng.standard_normal(len(x)), 12) * np.sin(np.pi * x / 3) * (1 + 0.3 * np.sin(2 * np.pi * 9 * x)), 0.4)

S = R + "sounds.json"
d = json.load(open(S))
lang = json.load(open(R + "lang/en_us.json"))
subs = {"hum": "Concrete hums", "hall": "A great hall breathes", "buzz": "Fluorescent tubes buzz", "drip": "Water drips", "impact": "Metal clangs, far off",
        "boom": "Something huge settles", "creak": "Concrete creaks", "vent": "Air moves through a vent"}
for k, sub in subs.items():
    e = {"name": f"backrooms:ambient/collective/{k}", "attenuation_distance": 48}
    if k in ("hum", "hall", "buzz"):
        e["stream"] = True
    d[f"ambient.backrooms.collective.{k}"] = {"subtitle": f"subtitles.backrooms.collective.{k}", "sounds": [e]}
    lang[f"subtitles.backrooms.collective.{k}"] = sub
json.dump(d, open(S, "w"), indent=1)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1)
print("collective sounds done")
