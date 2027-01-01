#!/usr/bin/env python3
"""More of Level 1's sounds (and Motion's), synthesised:

  * the wall fittings: a fire alarm's bell, an intercom's static, a keypad's error beeps, a call box
    ringing, a far-off buzzer, a light switch's click;
  * the items: a thermometer's beep, a key fob's chirp, a car horn, a glow stick snapping, a pocket
    fan's whir and click;
  * the Smiler: a low, breathy, wrong-pitched giggle; teeth chattering; its scream; its vanishing hiss;
  * ambience loops: the Gild Sector (a huge airy warehouse hum, distant reversing beeps, rafters creaking),
    the Gothic Sector (a deep drone ringing round the vaults, slow echoing drips), the Ouroboros Sector
    (distant hammering and drilling, a radio murmuring through static), the Fabled Sector (old wood
    creaking, the neon's buzz, a faint, slow, far-off music box), and Motion by day (a breeze, wind chimes,
    little toy-like birdsong) and by night (crickets, a low hum).

    python3 tools/make_level1_sounds2.py
"""
import json
import os
import subprocess
import tempfile
import wave

import numpy as np

SR = 32000
R = "src/main/resources/assets/backrooms/"
rng = np.random.default_rng(2112)


def t_(sec):
    return np.arange(int(sec * SR)) / SR


def bp(x, lo, hi):
    X = np.fft.rfft(x)
    f = np.fft.rfftfreq(len(x), 1 / SR)
    g = 1 / (1 + (lo / np.maximum(f, 1)) ** 4) / (1 + (f / hi) ** 4)
    return np.fft.irfft(X * g, len(x))


def slow(n, rate):
    k = max(2, int(n / SR * rate))
    return np.interp(np.arange(n), np.linspace(0, n, k), rng.random(k))


def echo(x, taps=((0.19, 0.4), (0.43, 0.25), (0.81, 0.14), (1.4, 0.07))):
    y = x.copy()
    for d, g in taps:
        s = int(d * SR)
        y[s:] += x[:-s] * g
    return y


def tone(f, t):
    return np.sin(2 * np.pi * np.cumsum(np.broadcast_to(f, t.shape)) / SR)


def save(folder, name, x, gain=0.9, loop=False):
    if loop:
        n = int(1.5 * SR)
        fade = np.linspace(0, 1, n)
        x[:n] = x[:n] * fade + x[-n:] * (1 - fade)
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
    print("wrote", name)


# ---- the wall fittings
t = t_(4.5)                                                                     # a fire alarm's bell: a hammer on a gong, fast
strikes = (np.sin(2 * np.pi * 18 * t) > 0).astype(float)
bell = sum(np.sin(2 * np.pi * f * t) / k for k, f in enumerate((1180, 2950, 4100), 1))
save("block", "l1_alarm", bell * (0.6 + 0.4 * strikes) * np.minimum(1, (t[-1] - t) / 0.3), 0.8)
t = t_(2.2)
save("block", "l1_intercom", bp(rng.standard_normal(len(t)), 400, 4000) * (0.6 + 0.4 * slow(len(t), 8)) * np.minimum(1, t / 0.05) * np.minimum(1, (t[-1] - t) / 0.3), 0.5)
t = t_(0.5)
beep = np.sin(2 * np.pi * 2200 * t) * (((t > 0.02) & (t < 0.14)) | ((t > 0.24) & (t < 0.36)))
save("block", "l1_keypad", beep, 0.6)
t = t_(5)
ring = (np.sin(2 * np.pi * 440 * t) + np.sin(2 * np.pi * 480 * t)) * ((t % 3) < 1.6) * (0.7 + 0.3 * np.sin(2 * np.pi * 20 * t))
save("block", "l1_call_box", ring, 0.6)
t = t_(1.6)
save("block", "l1_buzz", echo(np.sign(np.sin(2 * np.pi * 120 * t)) * 0.5 * np.minimum(1, (t[-1] - t) / 0.2) * (t < 1.2)), 0.6)
t = t_(0.12)
save("block", "l1_switch", bp(rng.standard_normal(len(t)), 1500, 8000) * np.exp(-t * 90) + np.sin(2 * np.pi * 900 * t) * np.exp(-t * 120), 0.7)

# ---- the items
t = t_(0.35)
save("item", "thermometer", np.sin(2 * np.pi * 3100 * t) * (t < 0.12) + np.sin(2 * np.pi * 3600 * t) * ((t > 0.16) & (t < 0.28)), 0.5)
t = t_(0.4)
save("item", "key_fob", np.sin(2 * np.pi * (2600 + 1400 * t / 0.4) * t) * (((t > 0.0) & (t < 0.1)) | ((t > 0.16) & (t < 0.26))), 0.6)
t = t_(1.0)
horn = sum(np.sign(np.sin(2 * np.pi * f * t)) * 0.4 for f in (420, 520)) * np.minimum(1, t / 0.02) * (t < 0.8)
save("item", "car_horn", echo(bp(horn, 200, 3000)), 0.85)
t = t_(0.6)
save("item", "glow_stick", bp(rng.standard_normal(len(t)), 1200, 9000) * np.exp(-t * 40) + bp(rng.standard_normal(len(t)), 300, 2000) * np.exp(-((t - 0.25) * 12) ** 2) * 0.3, 0.8)
t = t_(2.2)
save("item", "pocket_fan", (bp(rng.standard_normal(len(t)), 200, 2500) * 0.5 + np.sin(2 * np.pi * 180 * t) * 0.2) * np.minimum(1, t / 0.2) * np.minimum(1, (t[-1] - t) / 0.2), 0.4)
t = t_(0.1)
save("item", "pocket_fan_click", bp(rng.standard_normal(len(t)), 1000, 6000) * np.exp(-t * 80), 0.6)

# (the Smiler's are in make_smiler_sounds.py)

S = R + "sounds.json"
d = json.load(open(S))
reg = {
    "block.backrooms.l1.alarm": ("block/l1_alarm", "A fire alarm rings"), "block.backrooms.l1.intercom": ("block/l1_intercom", "Intercom hisses"),
    "block.backrooms.l1.keypad": ("block/l1_keypad", "Keypad beeps"), "block.backrooms.l1.call_box": ("block/l1_call_box", "Call box rings"),
    "block.backrooms.l1.buzz": ("block/l1_buzz", "A buzzer, far off"), "block.backrooms.l1.switch": ("block/l1_switch", "Light switch clicks"),
    "item.backrooms.thermometer": ("item/thermometer", "Thermometer beeps"), "item.backrooms.key_fob": ("item/key_fob", "Key fob chirps"),
    "item.backrooms.car_horn": ("item/car_horn", "A car horn"), "item.backrooms.glow_stick": ("item/glow_stick", "Glow stick snaps"),
    "item.backrooms.pocket_fan": ("item/pocket_fan", "Pocket fan whirs"), "item.backrooms.pocket_fan.click": ("item/pocket_fan_click", "Pocket fan clicks"),
    "ambient.backrooms.level1.gild": ("ambience/level1_gild_loop", "Warehouse hum"), "ambient.backrooms.level1.gothic": ("ambience/level1_gothic_loop", "The vaults ring"),
    "ambient.backrooms.level1.fabled": ("ambience/level1_fabled_loop", "Old wood creaks"),
    "ambient.backrooms.motion.day": ("ambience/motion_day_loop", "A breeze, and wind chimes"), "ambient.backrooms.motion.night": ("ambience/motion_night_loop", "Crickets"),
}
lang = json.load(open(R + "lang/en_us.json"))
for ev, (file, sub) in reg.items():
    key = "subtitles.backrooms." + ev.split(".", 2)[2]
    d[ev] = {"subtitle": key, "sounds": [{"name": "backrooms:" + file, "stream": file.startswith("ambience")}]}
    lang[key] = sub
json.dump(d, open(S, "w"), indent=1)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1)
