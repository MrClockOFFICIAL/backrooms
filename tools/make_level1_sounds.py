#!/usr/bin/env python3
"""Level 1's sounds, synthesised.

  * the loop: a parking garage's room tone; fluorescent tubes buzzing, the air handlers droning in the
    ducts, a faraway drip, the odd tick of cooling concrete;
  * drips into puddles (three), a pipe hissing as it leaks, a slow groan through the ducts;
  * the blackout: every tube dying at once with a heavy clunk; and the power coming back, a cascade of
    ballasts ticking and the hum swelling up again.

    python3 tools/make_level1_sounds.py
"""
import json
import os
import subprocess
import tempfile
import wave

import numpy as np

SR = 32000
OUT = "src/main/resources/assets/backrooms/sounds/ambience/"
rng = np.random.default_rng(1001)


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


def echo(x, taps=((0.21, 0.45), (0.47, 0.3), (0.83, 0.18), (1.3, 0.1))):
    y = x.copy()
    for d, g in taps:
        s = int(d * SR)
        y[s:] += x[:-s] * g
    return y


def save(name, x, gain=0.9, loop=False):
    if loop:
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


def drip(f0):
    t = t_(1.6)
    f = f0 * (1 + 0.6 * np.exp(-t * 40))
    x = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * 18)
    return echo(x)


# the loop
n = int(45 * SR)
t = np.arange(n) / SR
buzz = sum(np.sin(2 * np.pi * 120 * k * t) / k ** 1.3 for k in range(1, 9)) * 0.03 * (0.85 + 0.15 * slow(n, 0.5))
drone = bandpass(rng.standard_normal(n), 40, 260) * 0.7 * (0.7 + 0.3 * slow(n, 0.15))
air = bandpass(rng.standard_normal(n), 300, 1800) * 0.12
x = buzz + drone + air
for s in rng.uniform(1, 43, 9):                                              # far drips
    d = drip(rng.uniform(900, 1500)) * 0.08
    i = int(s * SR)
    x[i:i + len(d)] += d[:n - i]
save("level1_loop", x, 0.5, loop=True)

for i, f0 in enumerate((1250, 980, 1500)):
    save(f"level1_drip{i + 1}", drip(f0), 0.6)

t = t_(5)                                                                    # a leaking pipe, hissing
e = np.minimum(1, t / 0.4) * np.minimum(1, (t[-1] - t) / 1.2)
save("level1_leak", bandpass(rng.standard_normal(len(t)), 1800, 7000) * e * (0.7 + 0.3 * slow(len(t), 6)), 0.45)

t = t_(6)                                                                    # a groan through the ducts
f = 55 + 18 * np.sin(2 * np.pi * 0.2 * t) + 6 * slow(len(t), 2)
x = (np.sin(2 * np.pi * np.cumsum(f) / SR) + 0.5 * np.sin(2 * np.pi * np.cumsum(f * 2.01) / SR)) * np.sin(np.pi * t / t[-1]) ** 2
save("level1_groan", echo(bandpass(x + 0.3 * rng.standard_normal(len(t)), 30, 600)), 0.6)

t = t_(3.5)                                                                  # the blackout: a clunk, and the hum winding down
clunk = bandpass(rng.standard_normal(len(t)), 40, 400) * np.exp(-t * 14) * 2
f = 120 * np.exp(-t * 0.9)
hum = sum(np.sin(2 * np.pi * k * np.cumsum(f) / SR) / k for k in (1, 2, 3)) * np.exp(-t * 1.1) * 0.6
save("level1_power_down", echo(clunk + hum), 0.85)

t = t_(4)                                                                    # the power back: ballasts ticking on, one after another, the hum swelling
x = np.zeros(len(t))
for s in np.sort(rng.uniform(0.1, 2.6, 26)):
    i = int(s * SR)
    k = bandpass(rng.standard_normal(1200), 1500, 6000) * np.exp(-np.arange(1200) / 120)
    x[i:i + 1200] += k * 0.6
hum = sum(np.sin(2 * np.pi * 120 * k * t) / k for k in (1, 2, 3, 4)) * np.minimum(1, t / 2.5) * 0.25
save("level1_power_up", echo(x) + hum, 0.8)

S = "src/main/resources/assets/backrooms/sounds.json"
d = json.load(open(S))
d["ambient.backrooms.level1"] = {"subtitle": "subtitles.backrooms.level1.loop", "sounds": [{"name": "backrooms:ambience/level1_loop", "stream": True}]}
d["ambient.backrooms.level1.drip"] = {"subtitle": "subtitles.backrooms.level1.drip", "sounds": [{"name": f"backrooms:ambience/level1_drip{i}"} for i in (1, 2, 3)]}
d["ambient.backrooms.level1.leak"] = {"subtitle": "subtitles.backrooms.level1.leak", "sounds": [{"name": "backrooms:ambience/level1_leak"}]}
d["ambient.backrooms.level1.groan"] = {"subtitle": "subtitles.backrooms.level1.groan", "sounds": [{"name": "backrooms:ambience/level1_groan"}]}
d["ambient.backrooms.level1.power_down"] = {"subtitle": "subtitles.backrooms.level1.power_down", "sounds": [{"name": "backrooms:ambience/level1_power_down"}]}
d["ambient.backrooms.level1.power_up"] = {"subtitle": "subtitles.backrooms.level1.power_up", "sounds": [{"name": "backrooms:ambience/level1_power_up"}]}
json.dump(d, open(S, "w"), indent=1)
L = "src/main/resources/assets/backrooms/lang/en_us.json"
lang = json.load(open(L))
lang.update({"subtitles.backrooms.level1.loop": "Fluorescent hum", "subtitles.backrooms.level1.drip": "Water drips",
             "subtitles.backrooms.level1.leak": "Pipe hisses", "subtitles.backrooms.level1.groan": "Ducts groan",
             "subtitles.backrooms.level1.power_down": "The lights die", "subtitles.backrooms.level1.power_up": "The lights flicker back on"})
json.dump(lang, open(L, "w"), indent=1)
