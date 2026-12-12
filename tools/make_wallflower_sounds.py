#!/usr/bin/env python3
"""The Wallflower's own sounds (they were vanilla placeholders): wake (stone grinding free and a low moan), step (a heavy scrape and
thud), tell (the faint dry click as you pass), strike (a crushing impact). Synthesised; never heard by ear.

    python3 tools/make_wallflower_sounds.py
"""
import json, os, subprocess, tempfile, wave
import numpy as np

R = "src/main/resources/assets/backrooms/"
SR = 44100
r = np.random.default_rng(1717)
noise = lambda n: r.standard_normal(n)
tt = lambda s: np.arange(int(s * SR)) / SR


def bp(x, lo, hi):
    f = np.fft.rfft(x)
    fr = np.fft.rfftfreq(len(x), 1 / SR)
    f[(fr < lo) | (fr > hi)] = 0
    return np.fft.irfft(f, len(x))


def save(name, x, gain=0.85):
    x = x / (np.max(np.abs(x)) + 1e-9) * gain
    os.makedirs(R + "sounds/wallflower", exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as fh:
        path = fh.name
    with wave.open(path, "wb") as wv:
        wv.setnchannels(1); wv.setsampwidth(2); wv.setframerate(SR)
        wv.writeframes((x * 32767).astype(np.int16).tobytes())
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", path, "-c:a", "libvorbis", "-q:a", "4", R + f"sounds/wallflower/{name}.ogg"], check=True)
    os.unlink(path)


t = tt(2.2)                       # wake: concrete grinding loose, then a low, wet moan rising and falling
grind = bp(noise(len(t)), 60, 900) * (0.4 + 0.6 * np.abs(np.sin(2 * np.pi * 7 * t))) * np.minimum(1, t / 0.1) * np.exp(-np.maximum(t - 1.0, 0) * 2)
f0 = 48 + 14 * np.sin(np.pi * np.clip((t - 0.5) / 1.6, 0, 1))
moan = sum(np.sin(2 * np.pi * np.cumsum(f0 * k) / SR) / k for k in (1, 2, 3, 5)) * np.sin(np.pi * np.clip((t - 0.5) / 1.6, 0, 1)) ** 1.5 * (t > 0.5)
save("wake", grind * 0.8 + moan * 0.7 + bp(noise(len(t)), 150, 1200) * 0.15 * (t > 0.5) * np.sin(np.pi * np.clip((t - 0.5) / 1.6, 0, 1)))

t = tt(0.6)                       # step: a scrape then a heavy thud
x = bp(noise(len(t)), 200, 2500) * np.exp(-t * 14) * 0.5 + np.sin(2 * np.pi * 52 * t * np.exp(-t * 2)) * np.exp(-t * 11) * (t > 0.06)
save("step", x)

t = tt(0.25)                      # tell: a dry little click
save("tell", (np.sin(2 * np.pi * 1900 * t) + 0.6 * bp(noise(len(t)), 1500, 6000)) * np.exp(-t * 90), 0.5)

t = tt(1.3)                       # strike: a crushing impact, debris and a low ring
x = np.sin(2 * np.pi * 38 * t * np.exp(-t * 1.5)) * np.exp(-t * 6) + bp(noise(len(t)), 100, 4000) * np.exp(-t * 9) * 0.7
for s in (0.18, 0.31, 0.47, 0.66):
    i, n = int(s * SR), 4000
    x[i:i + n] += bp(noise(n), 300, 5000) * np.exp(-np.arange(n) / SR * 40) * 0.25
save("strike", x)

p = R + "sounds.json"
d = json.load(open(p))
lang = json.load(open(R + "lang/en_us.json"))
for k, sub in (("wake", "Something wakes in the wall"), ("step", "Heavy stone steps"), ("tell", "A dry click"), ("strike", "A crushing blow")):
    d[f"entity.backrooms.wallflower.{k}"] = {"subtitle": f"subtitles.backrooms.wallflower.{k}", "sounds": [{"name": f"backrooms:wallflower/{k}", "attenuation_distance": 32}]}
    lang[f"subtitles.backrooms.wallflower.{k}"] = sub
json.dump(d, open(p, "w"), indent=1)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1, ensure_ascii=False)
