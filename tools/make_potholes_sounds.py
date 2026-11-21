#!/usr/bin/env python3
"""The Potholes' ambience and the dust storm's sounds, synthesised.

  * the loop: wind across a vast empty lot under a low concrete roof, a faint electrical hum from
    the sodium lamps, the room tone of a huge enclosed space;
  * one-offs: a gust, a far-off metallic clang, a sodium lamp buzzing and sputtering, a distant rumble;
  * the storm: its warning (a long low roar swelling far away), and the storm itself (a roaring,
    hissing, gusting wind, full of grit), seamlessly looping.

    python3 tools/make_potholes_sounds.py
"""
import json
import os
import subprocess
import tempfile
import wave

import numpy as np

SR = 32000
OUT = "src/main/resources/assets/backrooms/sounds/ambience/"
rng = np.random.default_rng(4096)


def t_(sec):
    return np.arange(int(sec * SR)) / SR


def bandpass(x, lo, hi):
    X = np.fft.rfft(x)
    f = np.fft.rfftfreq(len(x), 1 / SR)
    g = 1 / (1 + (lo / np.maximum(f, 1)) ** 4) / (1 + (f / hi) ** 4)
    return np.fft.irfft(X * g, len(x))


def slow(n, rate):
    k = max(2, int(n / SR * rate))
    return np.interp(np.arange(n), np.linspace(0, n, k), rng.random(k))


def save(name, x, gain=0.9, loop=False):
    if loop:                                                                 # crossfade the end into the start so it loops without a seam
        n = int(1.5 * SR)
        fade = np.linspace(0, 1, n)
        x[:n] = x[:n] * fade + x[-n:] * (1 - fade)
        x = x[:-n]
    x = x / (np.max(np.abs(x)) + 1e-9) * gain
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as fh:
        path = fh.name
    with wave.open(path, "wb") as wv:
        wv.setnchannels(1)
        wv.setsampwidth(2)
        wv.setframerate(SR)
        wv.writeframes((x * 32767).astype(np.int16).tobytes())
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", path, "-c:a", "libvorbis", "-q:a", "4", OUT + name + ".ogg"], check=True)
    os.remove(path)
    print("wrote", name)


# the loop: wind, room tone, a lamp hum
n = int(40 * SR)
t = np.arange(n) / SR
wind = bandpass(rng.standard_normal(n), 80, 900) * (0.5 + 0.5 * slow(n, 0.25)) + bandpass(rng.standard_normal(n), 400, 2200) * 0.25 * slow(n, 0.4)
room = bandpass(rng.standard_normal(n), 30, 160) * 0.6
hum = (np.sin(2 * np.pi * 120 * t) + 0.4 * np.sin(2 * np.pi * 240 * t) + 0.2 * np.sin(2 * np.pi * 360 * t)) * 0.025
save("potholes_loop", wind + room + hum, 0.5, loop=True)

for i in range(3):                                                           # gusts
    t = t_(4 + i)
    e = np.sin(np.pi * t / t[-1]) ** 2
    x = bandpass(rng.standard_normal(len(t)), 150 + i * 60, 2500) * e * (0.7 + 0.3 * slow(len(t), 3))
    save(f"potholes_gust{i + 1}", x, 0.6)

for i in range(3):                                                           # far-off metallic clangs, with a long echo off the roof
    t = t_(5.0)
    f0 = [180, 240, 137][i]
    x = sum(np.sin(2 * np.pi * f0 * k * 1.003 ** k * t) / k for k in (1, 2.76, 5.4, 8.9)) * np.exp(-t * 1.2)
    for d, g in ((0.33, 0.5), (0.71, 0.3), (1.2, 0.18)):
        s = int(d * SR)
        x[s:] += x[:-s] * g
    save(f"potholes_clang{i + 1}", bandpass(x, 80, 2500), 0.5)

for i in range(2):                                                           # a sodium lamp buzzing and sputtering
    t = t_(3.0)
    gate = (slow(len(t), 18) > 0.35).astype(float)
    x = (np.sign(np.sin(2 * np.pi * 120 * t)) * 0.3 + np.sin(2 * np.pi * 240 * t)) * gate
    x += bandpass(rng.standard_normal(len(t)), 2000, 6000) * 0.3 * (np.abs(np.diff(gate, prepend=0)) > 0)
    save(f"potholes_buzz{i + 1}", bandpass(x, 100, 5000), 0.4)

for i in range(2):                                                           # distant rumbles
    t = t_(7.0)
    x = bandpass(rng.standard_normal(len(t)), 25, 140) * np.sin(np.pi * t / 7) ** 1.5 * (0.6 + 0.4 * slow(len(t), 2))
    save(f"potholes_rumble{i + 1}", x, 0.7)

# the storm's warning: a long low roar, swelling, far away
t = t_(12.0)
x = bandpass(rng.standard_normal(len(t)), 30, 400) * (t / 12) ** 1.5 * (0.7 + 0.3 * slow(len(t), 1.5))
x += bandpass(rng.standard_normal(len(t)), 300, 1500) * 0.3 * (t / 12) ** 3
save("storm_warning", x * np.minimum(1, (12 - t) * 2), 0.85)

# the storm itself: a roaring, hissing gale full of grit
n = int(30 * SR)
t = np.arange(n) / SR
roar = bandpass(rng.standard_normal(n), 40, 600) * (0.7 + 0.3 * slow(n, 0.8))
hiss = bandpass(rng.standard_normal(n), 1500, 9000) * 0.5 * (0.6 + 0.4 * slow(n, 2.5))
grit = (rng.random(n) > 0.997) * rng.standard_normal(n) * 0.6
howl = np.sin(2 * np.pi * np.cumsum(300 + 200 * slow(n, 0.3)) / SR) * 0.08 * slow(n, 0.5)
save("storm", roar + hiss + bandpass(grit, 2000, 8000) + howl, 0.9, loop=True)

SJ = "src/main/resources/assets/backrooms/sounds.json"
d = json.load(open(SJ))


def entry(key, files, sub, stream=False):
    d[key] = {"subtitle": sub, "sounds": [dict({"name": f"backrooms:ambience/{f}"}, **({"stream": True} if stream else {})) for f in files]}


entry("ambient.backrooms.potholes", ["potholes_loop"], "subtitles.backrooms.potholes.loop", True)
entry("ambient.backrooms.potholes.gust", ["potholes_gust1", "potholes_gust2", "potholes_gust3"], "subtitles.backrooms.potholes.gust")
entry("ambient.backrooms.potholes.clang", ["potholes_clang1", "potholes_clang2", "potholes_clang3"], "subtitles.backrooms.potholes.clang")
entry("ambient.backrooms.potholes.buzz", ["potholes_buzz1", "potholes_buzz2"], "subtitles.backrooms.potholes.buzz")
entry("ambient.backrooms.potholes.rumble", ["potholes_rumble1", "potholes_rumble2"], "subtitles.backrooms.potholes.rumble")
entry("ambient.backrooms.potholes.storm_warning", ["storm_warning"], "subtitles.backrooms.potholes.storm_warning", True)
entry("ambient.backrooms.potholes.storm", ["storm"], "subtitles.backrooms.potholes.storm", True)
json.dump(d, open(SJ, "w"), indent=1)
L = "src/main/resources/assets/backrooms/lang/en_us.json"
lang = json.load(open(L))
lang.update({"subtitles.backrooms.potholes.loop": "Wind across the lot", "subtitles.backrooms.potholes.gust": "A gust of wind",
             "subtitles.backrooms.potholes.clang": "Something metal clangs, far off", "subtitles.backrooms.potholes.buzz": "A lamp sputters",
             "subtitles.backrooms.potholes.rumble": "A distant rumble", "subtitles.backrooms.potholes.storm_warning": "A dust storm roars, far off",
             "subtitles.backrooms.potholes.storm": "The dust storm howls",
             "death.attack.backrooms.dust_storm": "%1$s was scoured away by the dust storm",
             "death.attack.backrooms.dust_storm.player": "%1$s was scoured away by the dust storm while fighting %2$s"})
json.dump(lang, open(L, "w"), indent=1, ensure_ascii=False)
