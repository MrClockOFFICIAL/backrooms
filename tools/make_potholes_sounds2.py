#!/usr/bin/env python3
"""The redone Potholes' sounds, synthesised (run after make_potholes_sounds.py; it replaces the storm's two and adds the rest):

  * the lot: a new wind, wide and low, with the lamps' hum under it;
  * the lamps going out before a storm (a relay's clunk, the tube ticking as it cools) and coming back;
  * the storm's warning, nearly all below hearing, and the storm: a freight of air, with grit on steel and tones off the pillars;
  * the road creaking, cracking, and giving way; under the road: a drain's long room tone, drips, earth settling.

    python3 tools/make_potholes_sounds2.py
"""
import json
import os
import subprocess
import tempfile
import wave

import numpy as np

SR = 32000
OUT = "src/main/resources/assets/backrooms/sounds/ambience/"
rng = np.random.default_rng(136)


def t_(s): return np.arange(int(s * SR)) / SR


def band(x, lo, hi):
    X, f = np.fft.rfft(x), np.fft.rfftfreq(len(x), 1 / SR)
    g = 1 / (1 + (lo / np.maximum(f, 1e-3)) ** 6) / (1 + (f / hi) ** 6)
    return np.fft.irfft(X * g, len(x))


def noise(n): return rng.standard_normal(n)


def pink(n):
    X, f = np.fft.rfft(noise(n)), np.fft.rfftfreq(n, 1 / SR)
    return np.fft.irfft(X / np.sqrt(np.maximum(f, 20)), n) * 12


def slow(n, rate):
    k = max(4, int(n / SR * rate) + 3)
    return np.interp(np.linspace(0, k - 1, n), np.arange(k), rng.random(k))


def room(x, sec=2.6, wet=.5, lo=80, hi=3000):
    """Under a roof fifty blocks up: a long dull tail."""
    n = int(sec * SR)
    tail = band(noise(n) * np.exp(-np.arange(n) / SR * 5.5 / sec), lo, hi)
    tail /= np.sqrt((tail ** 2).sum())
    N = len(x) + n
    y = np.fft.irfft(np.fft.rfft(x, N) * np.fft.rfft(tail, N), N)
    out = np.zeros(N)
    out[:len(x)] = x
    return out + y * wet


def save(name, x, gain, loop=False):
    if loop:
        n = int(2 * SR)
        f = np.sqrt(np.linspace(0, 1, n))
        x[:n] = x[:n] * f + x[-n:] * f[::-1]
        x = x[:-n]
    else:
        n = int(.02 * SR)
        x[-n:] *= np.linspace(1, 0, n)
    x = np.tanh(x / (np.max(np.abs(x)) + 1e-9) * 1.15) / np.tanh(1.15) * gain
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as fh: path = fh.name
    with wave.open(path, "wb") as v:
        v.setnchannels(1); v.setsampwidth(2); v.setframerate(SR); v.writeframes((x * 32767).astype(np.int16).tobytes())
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", path, "-c:a", "libvorbis", "-q:a", "4", OUT + name + ".ogg"], check=True)
    os.remove(path)


def hits(n, times, f0, decay, amp):
    x = np.zeros(n)
    for s, f, a in zip(times, f0, amp):
        i, k = int(s * SR), int(.5 * SR)
        t = np.arange(k) / SR
        g = sum(np.sin(2 * np.pi * f * m * t + m) * np.exp(-t * decay * m ** .6) / m for m in (1, 2.32, 4.25, 6.63))
        x[i:i + k] += (a * g)[:max(0, n - i)]
    return x


# the lot
n = int(46 * SR); t = np.arange(n) / SR
w = band(pink(n), 60, 420) * (.35 + .65 * slow(n, .18)) + band(noise(n), 500, 1700) * .1 * slow(n, .3) ** 2
hum = sum(np.sin(2 * np.pi * 100 * k * t + k) * a for k, a in ((1, .02), (2, .014), (3, .006), (6, .004)))
save("potholes_loop", w + hum + band(noise(n), 25, 90) * .3, .5, True)

for i in range(3):                                                                         # a lamp out: clunk, a dying buzz, then the metal ticking
    n = int(3.2 * SR); t = np.arange(n) / SR
    x = hits(n, [0, .012], [150 + 30 * i, 410], 16, [1, .5]) + band(noise(n), 900, 5000) * np.exp(-t * 60) * .5
    x += np.sign(np.sin(2 * np.pi * (100 - 26 * np.minimum(t, 1)) * t)) * np.exp(-t * 7) * .16
    k = 7
    x += hits(n, .5 + np.cumsum(rng.uniform(.12, .5, k)) * .9, rng.uniform(2300, 4200, k), 55, np.linspace(.16, .04, k))
    save(f"potholes_lamp_out{i + 1}", room(x, 2.2, .7), .75)
for i in range(2):                                                                         # and on again: tink, tink, a buzz catching
    n = int(2.4 * SR); t = np.arange(n) / SR
    x = hits(n, [0, .22, .6], [1900, 2100, 1700], 40, [.4, .5, .35]) + np.sign(np.sin(2 * np.pi * 100 * t)) * (slow(n, 16) > .5) * np.clip(t - .2, 0, 1) * np.exp(-np.clip(t - 1.2, 0, 9) * 3) * .25
    save(f"potholes_lamp_on{i + 1}", room(band(x, 90, 6000), 1.6, .4), .45)

# far off, before the storm
n = int(16 * SR); t = np.arange(n) / SR
x = band(pink(n), 22, 110) * (t / 16) ** 1.3 * (.6 + .4 * slow(n, 1)) + band(noise(n), 110, 500) * .12 * (t / 16) ** 3
x += np.sin(2 * np.pi * np.cumsum(41 + 7 * slow(n, .4)) / SR) * .25 * (t / 16) ** 1.2
save("storm_warning", x * np.minimum(1, (16 - t) / 3), .85)

n = int(36 * SR); t = np.arange(n) / SR                                                       # the storm
gust = .55 + .45 * slow(n, .7)
x = band(pink(n), 28, 300) * 1.5 * gust + band(noise(n), 300, 1300) * .32 * gust ** 2 + band(noise(n), 2200, 9000) * .16 * slow(n, 2.2)
for f in (196, 293, 367, 523): x += band(noise(n), f * .985, f * 1.015) * 1.7 * slow(n, .35) ** 3                # (the pillars, blown across like bottles)
grit = np.where(rng.random(n) > .9975, noise(n), 0) * gust
x += band(grit, 1800, 9000) * 1.6 + hits(n, np.sort(rng.uniform(0, 35, 60)), rng.uniform(900, 3000, 60), 40, rng.uniform(.03, .14, 60))
save("storm", x, .92, True)

for i in range(3):                                                                         # the road, creaking
    n = int(3.4 * SR); t = np.arange(n) / SR
    rate = np.cumsum(18 + 46 * slow(n, 3) ** 2) / SR                                        # stick, slip: a train of little snaps, faster and slower
    snap = (np.diff(np.floor(rate), prepend=0) > 0) * (.4 + .6 * slow(n, 6))
    k = np.arange(int(.09 * SR)) / SR
    body = sum(np.sin(2 * np.pi * f * k) * np.exp(-k * d) for f, d in ((74 + 9 * i, 30), (131, 45), (243, 60), (520, 95)))
    x = np.convolve(snap, body)[:n] * np.sin(np.pi * np.minimum(t / 3.4, 1)) ** .5
    for s in np.sort(rng.uniform(.5, 3, 5)):                                               # and cracks shooting through it
        q = int(s * SR); m = min(n - q, int(.25 * SR)); tt = np.arange(m) / SR
        x[q:q + m] += band(noise(m), 700, 7000) * np.exp(-tt * 48) * rng.uniform(.6, 1.5)
    save(f"potholes_creak{i + 1}", room(x + band(noise(n), 25, 80) * .5, 1.8, .35), .85)
for i in range(2):                                                                         # and going
    n = int(6.5 * SR); t = np.arange(n) / SR
    x = band(pink(n), 24, 220) * (np.exp(-t * 1.1) * 1.6 + np.exp(-((t - 1.7) / .35) ** 2) * 1.5) + band(noise(n), 300, 4200) * np.exp(-t * 2.4) * .5
    k = 46
    x += hits(n, np.sort(rng.gamma(2, .75, k).clip(0, 5.9)), rng.uniform(60, 420, k), 24, rng.uniform(.15, .8, k))
    x += band(noise(n), 1500, 8000) * .05 * np.exp(-np.abs(t - 2.4) * .8)
    save(f"potholes_collapse{i + 1}", room(x, 3.2, .6, 40, 2200), .97)

n = int(44 * SR); t = np.arange(n) / SR                                                       # under the road
x = band(pink(n), 40, 190) * (.5 + .5 * slow(n, .12)) + band(noise(n), 700, 2600) * .035 * (.5 + .5 * slow(n, .6))
for f in (61, 92, 138): x += band(noise(n), f * .98, f * 1.02) * 1.5 * slow(n, .15)
save("potholes_below", x, .42, True)
for i in range(4):
    n = int(1.2 * SR); t = np.arange(n) / SR; f = [1150, 880, 1420, 1010][i]
    x = np.sin(2 * np.pi * np.cumsum(f * (1 + .55 * np.minimum(t * 14, 1))) / SR) * np.exp(-t * 34) + band(noise(n), 1500, 6000) * np.exp(-t * 170) * .5
    save(f"potholes_drip{i + 1}", room(x, 3, 1.3, 200, 4200), .5)
for i in range(3):
    n = int(5 * SR); t = np.arange(n) / SR; k = 40
    x = band(pink(n), 24, 120) * np.sin(np.pi * t / 5) ** 2 + hits(n, np.sort(rng.normal(2.2, .8, k).clip(0, 4.4)), rng.uniform(180, 1400, k), 60, rng.uniform(.02, .16, k))
    save(f"potholes_settle{i + 1}", room(x, 2.6, .8, 60, 1800), .65)

J = "src/main/resources/assets/backrooms/sounds.json"
d = json.load(open(J))
L = "src/main/resources/assets/backrooms/lang/en_us.json"
lang = json.load(open(L))
for key, files, sub, stream in (("lamp_out", [f"potholes_lamp_out{i}" for i in (1, 2, 3)], "A street lamp goes out", 0), ("lamp_on", [f"potholes_lamp_on{i}" for i in (1, 2)], "A street lamp comes on", 0),
                                ("creak", [f"potholes_creak{i}" for i in (1, 2, 3)], "The road creaks", 0), ("collapse", [f"potholes_collapse{i}" for i in (1, 2)], "The road gives way", 0),
                                ("below", ["potholes_below"], "Air moves in the drains", 1), ("drip", [f"potholes_drip{i}" for i in (1, 2, 3, 4)], "Water drips", 0), ("settle", [f"potholes_settle{i}" for i in (1, 2, 3)], "Earth settles", 0)):
    d["ambient.backrooms.potholes." + key] = {"subtitle": "subtitles.backrooms.potholes." + key, "sounds": [{"name": f"backrooms:ambience/{f}"} | ({"stream": True} if stream else {}) | ({"attenuation_distance": 96} if key == "lamp_out" else {}) for f in files]}
    lang["subtitles.backrooms.potholes." + key] = sub
json.dump(d, open(J, "w"), indent=1)
json.dump(lang, open(L, "w"), indent=1, ensure_ascii=False)
print("done")
