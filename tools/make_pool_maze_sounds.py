#!/usr/bin/env python3
"""The Poolrooms maze's sounds, synthesised: a loop for each kind of enclosed space and one-of-a-kind area (each with its own room's echo: short and close in a tight corridor, boomy
in a culvert, dead in the steam and the padded room, long in the cistern and the chapel), what the usable objects do, and water or a pump heard through the walls.

    python3 tools/make_pool_maze_sounds.py
"""
import json
import os
import subprocess
import tempfile
import wave

import numpy as np

SR = 32000
R = "src/main/resources/assets/backrooms/"
rng = np.random.default_rng(2212)


def t_(sec):
    return np.arange(int(sec * SR)) / SR


def bp(x, lo, hi, k=4):
    X = np.fft.rfft(x)
    f = np.fft.rfftfreq(len(x), 1 / SR)
    return np.fft.irfft(X / (1 + (lo / np.maximum(f, 1)) ** k) / (1 + (f / hi) ** k), len(x))


def noise(n, lo, hi):
    y = bp(rng.standard_normal(n), lo, hi)
    return y / (np.std(y) + 1e-9)


def slow(n, rate):
    k = max(3, int(n / SR * rate) + 2)
    return np.interp(np.arange(n), np.linspace(0, n, k), rng.random(k))


def room(x, rt, size, bright=6000, wet=0.5):
    """A room's response: a handful of early reflections as far apart as the walls are, then a tail that takes rt seconds to die, its top going first."""
    n = int(rt * SR * 1.1)
    t = np.arange(n) / SR
    ir = np.zeros(n)
    for k in range(1, 9):
        i = int(size / 343 * k * rng.uniform(0.8, 1.25) * SR)
        if i < n:
            ir[i] += (0.8 ** k) * rng.choice([-1, 1])
    tail = rng.standard_normal(n) * 10 ** (-3 * t / rt)
    ir += 0.05 * (bp(tail, 60, bright) + bp(tail * np.exp(-t * 4 / rt), 60, bright * 1.6))
    m = len(x) + n
    y = np.fft.irfft(np.fft.rfft(x, m) * np.fft.rfft(ir, m), m)[: len(x)]
    return x * (1 - wet) + y / (np.max(np.abs(y)) + 1e-9) * np.max(np.abs(x)) * wet


def drop(f=1100):
    """A drop into water: a tick, then the bubble it leaves, ringing up as it closes."""
    t = t_(0.16)
    f = f * (1 + 1.6 * t / 0.16 * rng.uniform(0.5, 1))
    y = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * rng.uniform(26, 44)) * np.minimum(1, t / 0.002)
    y[:90] += rng.standard_normal(90) * np.exp(-np.arange(90) / 18) * 0.3
    return y


def bubbles(n, per, lo, hi):
    """Running water: a great many small bubbles, each a short ringing."""
    x = np.zeros(n + SR)
    for _ in range(int(per * n / SR)):
        i, f = rng.integers(0, n), np.exp(rng.uniform(np.log(lo), np.log(hi)))
        m = int(SR * min(0.05, 14 / f))
        t = np.arange(m) / SR
        x[i:i + m] += np.sin(2 * np.pi * f * (1 + 2.5 * t) * t) * np.exp(-t * f / 5) * rng.uniform(0.1, 1) * (400 / f) ** 0.4
    x[: SR // 4] += x[n:n + SR // 4]
    return x[:n] / (np.std(x[:n]) + 1e-9)


def put(x, y, s, g=1.0):
    i = int(s * SR)
    m = min(len(y), len(x) - i)
    x[i:i + m] += y[:m] * g
    return x


def drops(n, count, lo=700, hi=1700, g=1.0):
    x = np.zeros(n)
    for s in np.sort(rng.uniform(0.5, n / SR - 3, count)):
        put(x, drop(rng.uniform(lo, hi)), s, g * rng.uniform(0.3, 1))
    return x


def hum(n, f=100, amp=1.0):
    t = np.arange(n) / SR
    return amp * sum(np.sin(2 * np.pi * f * k * t + k) / k ** 1.3 for k in (1, 2, 3, 5))


def thud(f=42, sec=0.9):
    t = t_(sec)
    return np.sin(2 * np.pi * np.cumsum(f * (1 + 0.8 * np.exp(-t * 30))) / SR) * np.exp(-t * 6) + bp(rng.standard_normal(len(t)), 60, 400) * np.exp(-t * 22) * 0.5


def save(folder, name, x, gain=0.9, loop=False):
    if loop:
        n = int(1.5 * SR)
        fade = np.linspace(0, 1, n)
        x[:n] = x[:n] * np.sqrt(fade) + x[-n:] * np.sqrt(1 - fade)
        x = x[:-n]
    x = x / (np.max(np.abs(x)) + 1e-9) * gain
    os.makedirs(R + "sounds/" + folder, exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as fh:
        path = fh.name
    with wave.open(path, "wb") as wv:
        wv.setnchannels(1); wv.setsampwidth(2); wv.setframerate(SR)
        wv.writeframes((x * 32767).astype(np.int16).tobytes())
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", path, "-c:a", "libvorbis", "-q:a", "4", R + f"sounds/{folder}/{name}.ogg"], check=True)
    os.remove(path)


n = int(38 * SR)
T = np.arange(n) / SR
L = {}
L["tight"] = room(drops(n, 9, g=0.5) + bubbles(n, 60, 500, 1600) * 0.012 + noise(n, 80, 300) * 0.01, 0.45, 2.4, 5000, 0.6)
L["culvert"] = bp(room(noise(n, 40, 160) * 0.2 * (0.6 + 0.4 * slow(n, 0.6)) + drops(n, 7, 200, 480, 0.7) + bubbles(n, 25, 150, 500) * 0.05, 1.1, 1.2, 700, 0.75), 30, 600)
L["showers"] = room(bubbles(n, 500, 900, 5000) * 0.05 + noise(n, 1500, 7000) * 0.03 * (0.85 + 0.15 * slow(n, 3)) + drops(n, 22, 600, 1500, 0.4), 0.9, 3, 7000, 0.45)
th = np.zeros(n)
for s in np.arange(0, 38, 0.76):
    put(th, thud(58, 0.35), s, 0.9 if int(s / 0.76) % 2 else 0.7)
L["pumps"] = room(th + hum(n, 100, 0.12) + noise(n, 120, 900) * 0.07 * (1 + 0.3 * np.sin(2 * np.pi * 2.63 * T)), 0.6, 2, 3000, 0.4)
L["steam"] = bp(noise(n, 200, 1800) * 0.05 * (0.8 + 0.2 * slow(n, 0.7)) + drops(n, 5, 400, 800, 0.35), 60, 1500)
ph = np.zeros(n)
for s in np.arange(0.4, 36, 2.4):
    put(ph, thud(31, 1.8), s, 1.0)
    put(ph, thud(38, 1.2), s + 0.95, 0.5)
L["pump_heart"] = room(ph + hum(n, 50, 0.08) + noise(n, 60, 420) * 0.05 * (0.5 + 0.5 * np.sin(2 * np.pi * T / 2.4) ** 2), 1.8, 7, 1200, 0.5)
L["cistern"] = room(drops(n, 13, 420, 1200, 0.8) + noise(n, 40, 130) * 0.03, 4.2, 9, 3500, 0.8)
L["overflow"] = room(bubbles(n, 420, 220, 2600) * 0.09 + noise(n, 180, 2400) * 0.05 * (0.8 + 0.2 * slow(n, 2)), 1.5, 3, 5000, 0.5)
L["mirror"] = room(noise(n, 45, 110) * 0.05 + drops(n, 2, 500, 700, 0.25), 3.5, 8, 2000, 0.7)
L["tubes"] = room(noise(n, 90, 260) * 0.06 * (0.6 + 0.4 * slow(n, 0.4)) + bubbles(n, 30, 700, 2200) * 0.02 + drops(n, 6, 600, 1100, 0.4), 0.8, 1.1, 2500, 0.8)
L["quiet"] = noise(n, 60, 200) * 0.02 * (0.7 + 0.3 * slow(n, 0.3))
L["chapel"] = room(noise(n, 50, 320) * 0.12 * (0.7 + 0.3 * slow(n, 0.8)) + bubbles(n, 140, 120, 600) * 0.05, 3.8, 6, 1600, 0.75)
L["gallery"] = bp(noise(n, 60, 240) * 0.08 + bubbles(n, 40, 180, 700) * 0.05 + hum(n, 100, 0.03), 40, 700)
L["dry"] = room(noise(n, 80, 500) * 0.02 * (0.7 + 0.3 * slow(n, 0.5)) + drops(n, 2, 900, 1300, 0.15), 0.7, 3, 4000, 0.5)
L["nursery"] = room(bubbles(n, 90, 700, 2400) * 0.03 + drops(n, 12, 1000, 2100, 0.5), 0.7, 2, 6000, 0.5)
L["hush"] = room(hum(n, 120, 0.03) + noise(n, 100, 700) * 0.012 + drops(n, 3, 800, 1300, 0.2), 0.6, 2, 4000, 0.5)
gain = {"quiet": 0.02, "mirror": 0.16, "dry": 0.14, "hush": 0.18, "steam": 0.3, "tight": 0.35, "pump_heart": 0.85, "pumps": 0.6, "gallery": 0.3, "tubes": 0.35, "nursery": 0.35}
for k, x in L.items():
    save("ambience", "pools_" + k, x, gain.get(k, 0.5), loop=True)

# ---- objects
def tick():
    t = t_(0.09)
    y = sum(np.sin(2 * np.pi * f * t) * np.exp(-t * d) * a for f, d, a in ((2350, 120, 1), (3900, 170, 0.6), (760, 90, 0.5)))
    y[:40] += rng.standard_normal(40) * 0.5
    return y

save("block", "po_clock", room(np.concatenate([tick(), np.zeros(SR // 5)]), 0.25, 2, 6000, 0.3), 0.35)
n = 8 * SR
T = np.arange(n) / SR
st = noise(n, 300, 5200) * (0.55 + 0.25 * slow(n, 6)) + 0.6 * np.sin(2 * np.pi * np.cumsum(900 + 700 * slow(n, 1.2)) / SR) * slow(n, 1.5) ** 3
save("block", "po_radio_static", bp(st, 350, 3200), 0.4)
mel = np.zeros(n)
for k, f in enumerate((392, 440, 523, 440, 392, 330, 294, 330, 392, 440, 392, 330, 294, 262, 294, 262)):
    t = t_(0.9)
    for m, a in ((1, 1), (2, 0.4), (3, 0.22), (4, 0.1)):
        put(mel, np.sin(2 * np.pi * f * m * t * (1 + 0.002 * np.sin(2 * np.pi * 5 * t))) * np.minimum(1, t / 0.03) * np.exp(-t * 2.6) * a, k * 0.46)
    if k % 4 == 0:
        for f2 in (131, 165, 196):
            t = t_(1.8)
            put(mel, np.sin(2 * np.pi * f2 * t) * np.minimum(1, t / 0.1) * np.exp(-t * 1.5) * 0.35, k * 0.46)
save("block", "po_radio_music", bp(mel, 400, 2600) * (0.5 + 0.5 * slow(n, 0.8)) + bp(st, 350, 3000) * 0.16, 0.4)
t = t_(4)
save("block", "po_phone_tone", bp(np.sin(2 * np.pi * 350 * t) + np.sin(2 * np.pi * 440 * t), 300, 3400) * np.minimum(1, t / 0.02) * np.minimum(1, (4 - t) / 0.05) + noise(len(t), 300, 3000) * 0.02, 0.3)
t = t_(5)
gl = 118 * (1 + 0.06 * np.sin(2 * np.pi * 0.7 * t) + 0.03 * slow(len(t), 5))
src = np.sign(np.sin(2 * np.pi * np.cumsum(gl) / SR)) * 0.5 + noise(len(t), 200, 4000) * 0.2
v = sum(bp(src, f * 0.88, f * 1.12) * (0.25 + 0.75 * slow(len(t), 4.5)) for f in (480, 1150, 2400)) * (slow(len(t), 3.2) > 0.42)
v = np.convolve(v, np.ones(400) / 400, "same") + v * 0.4
save("block", "po_phone_voice", bp(v / np.std(v) * 0.12 + noise(len(t), 300, 3200) * 0.2, 300, 2600) * np.minimum(1, (5 - t) / 0.3), 0.22)
m = 3 * SR
save("block", "po_tap", room(bubbles(m, 420, 500, 3200) * 0.2 + noise(m, 800, 5000) * 0.08, 0.5, 2, 6000, 0.35) * np.minimum(1, np.arange(m) / 1500) * np.minimum(1, (m - np.arange(m)) / 6000), 0.5)
x = np.zeros(int(0.7 * SR))
for s in (0, 0.05, 0.11, 0.2, 0.32):
    t = t_(0.12)
    put(x, sum(np.sin(2 * np.pi * f * rng.uniform(0.95, 1.05) * t) * np.exp(-t * 60) for f in (620, 1480, 2210)), s, rng.uniform(0.4, 1))
save("block", "po_rope", room(x, 0.4, 2, 5000, 0.3), 0.45)
m = 7 * SR
fade = np.sin(np.pi * np.arange(m) / m) ** 0.7
fp = np.zeros(m)
for s in np.arange(0, 6.6, 0.84):
    put(fp, thud(46, 0.6), s)
save("ambience", "pools_far_pump", bp(room(fp, 1.6, 8, 500, 0.7), 30, 260) * fade, 0.5)
save("ambience", "pools_far_water", bp(room(bubbles(m, 300, 200, 1500), 1.8, 8, 1200, 0.75), 80, 700) * fade, 0.4)

S = R + "sounds.json"
d = json.load(open(S))
lang = json.load(open(R + "lang/en_us.json"))
sub = {"tight": "Drips, close by", "culvert": "Water booms in the pipe", "showers": "Showers drip", "pumps": "Pumps thud", "steam": "Steam sighs", "pump_heart": "Something huge thuds", "cistern": "Drops echo in the dark",
       "overflow": "Water pours over the weir", "mirror": "Still water", "tubes": "The tubes hum", "quiet": "Nothing at all", "chapel": "Water rushes far below", "gallery": "Water, behind glass", "dry": "Dust settles",
       "nursery": "Small pools lap", "hush": "Lights hum"}
reg = {"ambient.backrooms.pools." + k: ("ambience/pools_" + k, v) for k, v in sub.items()}
reg.update({"ambient.backrooms.pools.far_pump": ("ambience/pools_far_pump", "A pump, somewhere"), "ambient.backrooms.pools.far_water": ("ambience/pools_far_water", "Running water, somewhere")})
reg.update({"block.backrooms.po." + k: ("block/po_" + k, v) for k, v in {"clock": "Pool clock ticks", "radio_static": "Radio hisses", "radio_music": "Faint music", "phone_tone": "Dial tone", "phone_voice": "Someone, too faint",
                                                                          "tap": "Tap runs", "rope": "Lane rope clacks"}.items()})
for ev, (file, s) in reg.items():
    key = "subtitles.backrooms." + ev.split(".", 2)[2]
    d[ev] = {"subtitle": key, "sounds": [{"name": "backrooms:" + file, "stream": file.startswith("ambience") and "far" not in file}]}
    lang[key] = s
json.dump(d, open(S, "w"), indent=1)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1)
print(len(reg), "sounds")
