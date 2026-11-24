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

# ---- the Smiler
t = t_(2.2)                                                                      # a breathy giggle, pitched wrong, chopped into "he-he-he"
chops = (np.sin(2 * np.pi * 6 * t) > 0.2).astype(float)
f = 140 * (1 + 0.15 * np.sin(2 * np.pi * 0.7 * t))
gig = (tone(f, t) + 0.6 * tone(f * 2.1, t)) * 0.4 + bp(rng.standard_normal(len(t)), 600, 3000) * 0.6
save("entity", "smiler_ambient", echo(gig * chops * np.sin(np.pi * t / t[-1]) ** 0.5), 0.7)
t = t_(0.9)                                                                      # teeth chattering
x = np.zeros(len(t))
for s in np.arange(0.0, 0.8, 0.055):
    i = int(s * SR); n = 500
    x[i:i + n] += bp(rng.standard_normal(n), 2000, 9000) * np.exp(-np.arange(n) / 60)
save("entity", "smiler_chatter", x, 0.8)
t = t_(1.6)                                                                      # the scream
f = 700 + 500 * np.sin(2 * np.pi * 3 * t) + 300 * t
scream = np.tanh(3 * (tone(f, t) + 0.7 * tone(f * 1.5, t) + 0.5 * bp(rng.standard_normal(len(t)), 1000, 6000)))
save("entity", "smiler_scream", echo(scream * np.minimum(1, t / 0.05) * np.minimum(1, (t[-1] - t) / 0.4)), 0.95)
t = t_(1.2)                                                                      # gone: a reversed whoosh, sucked in
wh = bp(rng.standard_normal(len(t)), 300, 5000) * (t / t[-1]) ** 3
save("entity", "smiler_vanish", wh * (t < t[-1] - 0.02), 0.8)


# ---- ambience loops
def loop(name, x, gain=0.5):
    save("ambience", name, x, gain, loop=True)


n = int(45 * SR); t = np.arange(n) / SR
# the Gild Sector: an airy hum in a huge space, reversing beeps far off, rafters creaking
x = bp(rng.standard_normal(n), 60, 400) * 0.6 + bp(rng.standard_normal(n), 800, 3000) * 0.08 + np.sin(2 * np.pi * 100 * t) * 0.03
for s in rng.uniform(2, 40, 4):
    i = int(s * SR); tt = t_(1.6)
    b = np.sin(2 * np.pi * 1050 * tt) * ((tt % 0.5) < 0.25) * 0.08
    x[i:i + len(b)] += echo(b)[: n - i]
for s in rng.uniform(1, 42, 6):
    i = int(s * SR); tt = t_(1.0)
    c = bp(rng.standard_normal(len(tt)), 200, 1200) * np.exp(-((tt - 0.4) * 6) ** 2) * 0.3
    x[i:i + len(c)] += c[: n - i]
loop("level1_gild_loop", x)
# the Gothic Sector: a deep drone, ringing round the vaults; slow drips
x = (tone(55, t) * 0.5 + tone(82.5, t) * 0.3 + tone(110 * (1 + 0.003 * np.sin(2 * np.pi * 0.1 * t)), t) * 0.2) * (0.6 + 0.4 * slow(n, 0.1))
x += bp(rng.standard_normal(n), 100, 700) * 0.25 * slow(n, 0.2)
for s in rng.uniform(1, 43, 7):
    i = int(s * SR); tt = t_(2.5)
    d = np.sin(2 * np.pi * 1300 * (1 + 0.5 * np.exp(-tt * 40)) * tt) * np.exp(-tt * 14) * 0.25
    x[i:i + len(d)] += echo(d, ((0.31, 0.5), (0.67, 0.35), (1.1, 0.22), (1.7, 0.12)))[: n - i]
loop("level1_gothic_loop", x)
# the Ouroboros Sector: hammering and drilling somewhere off, a radio murmuring through static
x = bp(rng.standard_normal(n), 80, 500) * 0.3 + bp(rng.standard_normal(n), 1500, 5000) * 0.04 * slow(n, 0.5)
for s in rng.uniform(0, 42, 26):
    i = int(s * SR); tt = t_(0.6)
    h = (np.sin(2 * np.pi * 380 * tt) + 0.5 * np.sin(2 * np.pi * 1020 * tt)) * np.exp(-tt * 16) * 0.2
    x[i:i + len(h)] += echo(h)[: n - i]
for s in rng.uniform(0, 40, 3):
    i = int(s * SR); tt = t_(2.5)
    dr = np.sin(2 * np.pi * 220 * tt * (1 + 0.05 * np.sin(2 * np.pi * 30 * tt))) * 0.08 * np.sin(np.pi * tt / tt[-1])
    x[i:i + len(dr)] += dr[: n - i]
radio = bp(rng.standard_normal(n), 300, 3000) * (0.5 + 0.5 * (slow(n, 3) > 0.5)) * 0.05
x += radio
loop("level1_ouroboros_loop", x)
# the Fabled Sector: old wood creaking, the neon's buzz, a slow, far-off music box
x = np.sign(np.sin(2 * np.pi * 120 * t)) * 0.012 + bp(rng.standard_normal(n), 60, 300) * 0.25
for s in rng.uniform(1, 42, 8):
    i = int(s * SR); tt = t_(1.4)
    c = bp(rng.standard_normal(len(tt)), 150, 900) * np.abs(np.sin(2 * np.pi * 9 * tt)) * np.exp(-((tt - 0.6) * 4) ** 2) * 0.35
    x[i:i + len(c)] += c[: n - i]
notes = [523, 659, 784, 659, 587, 523, 440, 392]
for k, s in enumerate(np.arange(3, 42, 1.6)):
    i = int(s * SR); tt = t_(1.5)
    nb = (np.sin(2 * np.pi * notes[k % len(notes)] * tt) + 0.3 * np.sin(2 * np.pi * notes[k % len(notes)] * 3 * tt)) * np.exp(-tt * 3) * 0.05
    x[i:i + len(nb)] += bp(nb, 200, 2000)[: n - i]
loop("level1_fabled_loop", x)
# Motion by day: a breeze, wind chimes, toy-like birdsong
x = bp(rng.standard_normal(n), 100, 1200) * 0.3 * (0.5 + 0.5 * slow(n, 0.15))
for s in rng.uniform(0, 42, 14):
    i = int(s * SR); tt = t_(2.0)
    ch = sum(np.sin(2 * np.pi * f * tt) * np.exp(-tt * 2.5) for f in rng.choice([1320, 1480, 1760, 1980, 2220], 2)) * 0.06
    x[i:i + len(ch)] += ch[: n - i]
for s in rng.uniform(0, 42, 18):
    i = int(s * SR); tt = t_(0.35)
    bird = np.sin(2 * np.pi * np.cumsum(3000 + 1200 * np.sin(2 * np.pi * 12 * tt)) / SR) * np.sin(np.pi * tt / tt[-1]) * 0.08
    x[i:i + len(bird)] += bird[: n - i]
loop("motion_day_loop", x)
# Motion by night: crickets, a low hum
cr = np.sin(2 * np.pi * 4300 * t) * ((np.sin(2 * np.pi * 30 * t) > 0) & (np.sin(2 * np.pi * 0.7 * t) > -0.2)) * 0.05
cr2 = np.sin(2 * np.pi * 4700 * t) * ((np.sin(2 * np.pi * 26 * t + 1) > 0) & (np.sin(2 * np.pi * 0.55 * t + 2) > 0)) * 0.04
x = cr + cr2 + bp(rng.standard_normal(n), 40, 200) * 0.3
loop("motion_night_loop", x)

S = R + "sounds.json"
d = json.load(open(S))
reg = {
    "block.backrooms.l1.alarm": ("block/l1_alarm", "A fire alarm rings"), "block.backrooms.l1.intercom": ("block/l1_intercom", "Intercom hisses"),
    "block.backrooms.l1.keypad": ("block/l1_keypad", "Keypad beeps"), "block.backrooms.l1.call_box": ("block/l1_call_box", "Call box rings"),
    "block.backrooms.l1.buzz": ("block/l1_buzz", "A buzzer, far off"), "block.backrooms.l1.switch": ("block/l1_switch", "Light switch clicks"),
    "item.backrooms.thermometer": ("item/thermometer", "Thermometer beeps"), "item.backrooms.key_fob": ("item/key_fob", "Key fob chirps"),
    "item.backrooms.car_horn": ("item/car_horn", "A car horn"), "item.backrooms.glow_stick": ("item/glow_stick", "Glow stick snaps"),
    "item.backrooms.pocket_fan": ("item/pocket_fan", "Pocket fan whirs"), "item.backrooms.pocket_fan.click": ("item/pocket_fan_click", "Pocket fan clicks"),
    "entity.backrooms.smiler.ambient": ("entity/smiler_ambient", "Something giggles in the dark"), "entity.backrooms.smiler.chatter": ("entity/smiler_chatter", "Teeth chatter"),
    "entity.backrooms.smiler.scream": ("entity/smiler_scream", "Smiler screams"), "entity.backrooms.smiler.vanish": ("entity/smiler_vanish", "Smiler vanishes"),
    "ambient.backrooms.level1.gild": ("ambience/level1_gild_loop", "Warehouse hum"), "ambient.backrooms.level1.gothic": ("ambience/level1_gothic_loop", "The vaults ring"),
    "ambient.backrooms.level1.ouroboros": ("ambience/level1_ouroboros_loop", "Construction, somewhere"), "ambient.backrooms.level1.fabled": ("ambience/level1_fabled_loop", "Old wood creaks"),
    "ambient.backrooms.motion.day": ("ambience/motion_day_loop", "A breeze, and wind chimes"), "ambient.backrooms.motion.night": ("ambience/motion_night_loop", "Crickets"),
}
lang = json.load(open(R + "lang/en_us.json"))
for ev, (file, sub) in reg.items():
    key = "subtitles.backrooms." + ev.split(".", 2)[2]
    d[ev] = {"subtitle": key, "sounds": [{"name": "backrooms:" + file, "stream": file.startswith("ambience")}]}
    lang[key] = sub
json.dump(d, open(S, "w"), indent=1)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1)
