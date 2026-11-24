#!/usr/bin/env python3
"""The poolrooms dimension's sounds, synthesised:

  * fittings: a shower's spray, a hand dryer's roar, a PA chime (three soft notes), a pump thudding;
  * getting about: a slide's rushing whoosh and splash, a drain's deep gurgle;
  * items: a lifeguard whistle (shrill, echoing), an inflatable ring's squeak, a pool noodle's
    foamy whump, a chlorine tablet fizzing, goggles snapping on;
  * a loop for each of the twelve areas: the bright halls (a soft clean hum and lapping), the arched
    tunnels (drips echoing away down the tile), the round-pillar halls (gentle lapping, a high airy
    shimmer), the wavy terraces (a slow trickle between tiers, warm hum), the shaft rooms (a deep, tall
    reverb, a single drip far up), the dark waterpark (hot tubs bubbling, a fountain splashing, a dim
    hum, now and then a far-off muffled echo like laughter that isn't), the giant atrium (a vast,
    shimmering wash of reverb, distant splashes), the lit-window corridors (a soft electrical hum,
    water sloshing along), the deep night pools (a low, cold drone and the hollow plunk of deep water),
    the drowned halls (muffled, underwater-sounding, bubbles), the blue grotto (a waterfall's roar,
    dripping), the blue cathedral (a slow, choir-like drone ringing in the vaults).

    python3 tools/make_pool_sounds.py
"""
import json
import os
import subprocess
import tempfile
import wave

import numpy as np

SR = 32000
R = "src/main/resources/assets/backrooms/"
rng = np.random.default_rng(3737)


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


def echo(x, taps=((0.21, 0.45), (0.47, 0.32), (0.83, 0.2), (1.3, 0.12), (1.9, 0.06))):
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


def drip(f0, n_echo=True):
    t = t_(1.5)
    x = np.sin(2 * np.pi * np.cumsum(f0 * (1 + 0.6 * np.exp(-t * 40))) / SR) * np.exp(-t * 18)
    return echo(x) if n_echo else x


def env(t, a=0.1, r=0.3):
    return np.minimum(1, t / a) * np.minimum(1, (t[-1] - t) / r)


# ---- fittings and getting about
t = t_(3.0)
save("block", "pr_shower", bp(rng.standard_normal(len(t)), 1500, 9000) * env(t, 0.1, 0.5) + bp(rng.standard_normal(len(t)), 200, 1200) * 0.3 * env(t), 0.6)
t = t_(3.5)
save("block", "pr_dryer", (bp(rng.standard_normal(len(t)), 300, 4000) + np.sin(2 * np.pi * 180 * t) * 0.3) * env(t, 0.3, 0.6), 0.6)
t = t_(2.6)
chime = sum(np.sin(2 * np.pi * f * (t - s)) * np.exp(-(t - s) * 2.2) * (t >= s) for s, f in ((0, 784), (0.45, 659), (0.9, 523)))
save("block", "pr_chime", echo(chime), 0.6)
t = t_(4)
thud = np.zeros(len(t))
for s in np.arange(0.2, 3.6, 0.42):
    i = int(s * SR); tt = t_(0.3)
    thud[i:i + len(tt)] += np.sin(2 * np.pi * 55 * tt) * np.exp(-tt * 14)
save("block", "pr_pump", echo(thud + bp(rng.standard_normal(len(t)), 60, 300) * 0.3 * env(t, 0.5, 0.8)), 0.8)
t = t_(2.4)
wh = bp(rng.standard_normal(len(t)), 300, 3000) * np.sin(np.pi * np.minimum(t / 2.0, 1)) ** 2
sp = bp(rng.standard_normal(len(t)), 200, 6000) * np.exp(-np.maximum(t - 2.0, 0) * 8) * (t > 2.0)
save("block", "pr_slide", wh * 0.8 + sp, 0.8)
t = t_(2.2)
g = sum(np.sin(2 * np.pi * (90 + 60 * rng.random()) * (t - s)) * np.exp(-(t - s) * 10) * (t >= s) for s in np.sort(rng.uniform(0, 1.6, 14)))
save("block", "pr_drain", echo(g + bp(rng.standard_normal(len(t)), 80, 600) * 0.4 * env(t, 0.2, 0.6)), 0.8)

# ---- items
t = t_(1.2)
wf = 3100 * (1 + 0.04 * np.sin(2 * np.pi * 40 * t))
save("item", "whistle", echo(np.sin(2 * np.pi * np.cumsum(wf) / SR) * env(t, 0.02, 0.2) * (t < 0.8), ((0.15, 0.5), (0.34, 0.35), (0.6, 0.24), (0.95, 0.15), (1.4, 0.08))), 0.7)
t = t_(0.45)
save("item", "ring", np.sin(2 * np.pi * np.cumsum(900 + 500 * np.sin(2 * np.pi * 3 * t)) / SR) * env(t, 0.02, 0.1) + bp(rng.standard_normal(len(t)), 800, 3000) * 0.2 * env(t), 0.6)
t = t_(0.4)
save("item", "noodle", (np.sin(2 * np.pi * 140 * t) + bp(rng.standard_normal(len(t)), 100, 900) * 0.5) * np.exp(-t * 12), 0.8)
t = t_(2.0)
fz = np.zeros(len(t))
for s in rng.uniform(0, 1.8, 260):
    i = int(s * SR); n = 200
    fz[i:i + n] += rng.standard_normal(n) * np.exp(-np.arange(n) / 30) * 0.5
save("item", "chlorine", bp(fz, 2000, 10000) * env(t, 0.05, 0.6), 0.6)
t = t_(0.25)
save("item", "goggles", bp(rng.standard_normal(len(t)), 600, 4000) * np.exp(-t * 30) + np.sin(2 * np.pi * 300 * t) * np.exp(-t * 40) * 0.5, 0.7)


# ---- the areas' loops (45 s each)
n = int(45 * SR); T = np.arange(n) / SR


def scatter(x, make, times):
    for s in times:
        i = int(s * SR); y = make()
        x[i:i + len(y)] += y[: n - i]
    return x


def lap():
    return bp(rng.standard_normal(n), 150, 900) * 0.25 * (0.5 + 0.5 * np.abs(np.sin(2 * np.pi * 0.35 * T + slow(n, 0.3) * 3)))


def hum(f=120, amp=0.02):
    return sum(np.sin(2 * np.pi * f * k * T) / k for k in (1, 2, 3)) * amp


loops = {}
loops["bright_halls"] = lap() + hum(120, 0.015) + scatter(np.zeros(n), lambda: drip(rng.uniform(1000, 1500)) * 0.06, rng.uniform(0, 43, 5))
loops["arched_tunnels"] = bp(rng.standard_normal(n), 60, 300) * 0.2 + scatter(np.zeros(n), lambda: echo(drip(rng.uniform(900, 1700), False), ((0.29, 0.6), (0.63, 0.45), (1.0, 0.3), (1.5, 0.2), (2.1, 0.12))) * 0.2, rng.uniform(0, 43, 14))
loops["pillar_halls"] = lap() * 1.2 + bp(rng.standard_normal(n), 3000, 8000) * 0.02 * slow(n, 0.2) + tone(880 * (1 + 0.002 * np.sin(2 * np.pi * 0.05 * T)), T) * 0.006
loops["wavy_terraces"] = bp(rng.standard_normal(n), 400, 2500) * 0.15 * (0.7 + 0.3 * slow(n, 1)) + hum(100, 0.015) + lap() * 0.6
loops["shaft_rooms"] = echo(bp(rng.standard_normal(n), 40, 200) * 0.35, ((0.5, 0.5), (1.1, 0.35), (1.8, 0.2))) + scatter(np.zeros(n), lambda: echo(drip(1100, False), ((0.6, 0.6), (1.3, 0.4), (2.2, 0.25))) * 0.25, rng.uniform(0, 42, 4))
wp = bp(rng.standard_normal(n), 300, 3000) * 0.15 * (0.6 + 0.4 * slow(n, 4)) + hum(60, 0.03)
wp = scatter(wp, lambda: (lambda tt: echo(bp(rng.standard_normal(len(tt)), 500, 2000) * np.abs(np.sin(2 * np.pi * 5 * tt)) * np.exp(-((tt - 0.8) * 2) ** 2) * 0.08))(t_(1.6)), rng.uniform(2, 40, 3))
loops["dark_waterpark"] = wp
loops["giant_atrium"] = echo(bp(rng.standard_normal(n), 200, 1500) * 0.2 * slow(n, 0.1), ((0.7, 0.6), (1.5, 0.45), (2.4, 0.3), (3.3, 0.2))) + scatter(np.zeros(n), lambda: echo(bp(rng.standard_normal(SR // 2), 200, 4000) * np.exp(-np.arange(SR // 2) / 3000) * 0.15), rng.uniform(0, 43, 6))
loops["window_corridors"] = hum(120, 0.025) + bp(rng.standard_normal(n), 200, 1200) * 0.2 * np.abs(np.sin(2 * np.pi * 0.25 * T))
loops["deep_night_pools"] = tone(48, T) * 0.25 + tone(72, T) * 0.12 + bp(rng.standard_normal(n), 50, 200) * 0.2 + scatter(np.zeros(n), lambda: echo(drip(rng.uniform(300, 500), False)) * 0.2, rng.uniform(0, 43, 6))
dr = bp(rng.standard_normal(n), 60, 500) * 0.4 * (0.7 + 0.3 * slow(n, 0.5))
loops["drowned_halls"] = scatter(dr, lambda: (lambda tt: np.sin(2 * np.pi * np.cumsum(400 + 900 * tt) / SR) * np.exp(-tt * 20) * 0.1)(t_(0.2)), rng.uniform(0, 44, 60))
loops["blue_grotto"] = bp(rng.standard_normal(n), 200, 4000) * 0.4 * (0.9 + 0.1 * slow(n, 2)) + scatter(np.zeros(n), lambda: drip(rng.uniform(800, 1400)) * 0.1, rng.uniform(0, 43, 10))
ch = sum(tone(f * (1 + 0.003 * np.sin(2 * np.pi * 0.07 * T + k)), T) * (0.5 + 0.5 * slow(n, 0.08)) * a for k, (f, a) in enumerate(((110, 0.2), (165, 0.15), (220, 0.12), (277, 0.08))))
loops["blue_cathedral"] = echo(bp(ch, 80, 1200), ((0.9, 0.6), (1.9, 0.45), (3.0, 0.3)))
for name, x in loops.items():
    save("ambience", "pools_" + name, x, 0.5, loop=True)

S = R + "sounds.json"
d = json.load(open(S))
lang = json.load(open(R + "lang/en_us.json"))
reg = {"block.backrooms.pr.shower": ("block/pr_shower", "Shower runs"), "block.backrooms.pr.dryer": ("block/pr_dryer", "Hand dryer roars"),
       "block.backrooms.pr.chime": ("block/pr_chime", "PA chimes"), "block.backrooms.pr.pump": ("block/pr_pump", "A pump thuds"),
       "block.backrooms.pr.slide": ("block/pr_slide", "Down the slide"), "block.backrooms.pr.drain": ("block/pr_drain", "Drain gurgles"),
       "item.backrooms.whistle": ("item/whistle", "Whistle blast"), "item.backrooms.ring": ("item/ring", "Ring squeaks"), "item.backrooms.noodle": ("item/noodle", "Noodle whumps"),
       "item.backrooms.chlorine": ("item/chlorine", "Tablet fizzes"), "item.backrooms.goggles": ("item/goggles", "Goggles snap")}
titles = {"bright_halls": "Clean water laps", "arched_tunnels": "Drips echo down the tunnels", "pillar_halls": "Water laps round the pillars",
          "wavy_terraces": "Water trickles between tiers", "shaft_rooms": "A drip, far above", "dark_waterpark": "Hot tubs bubble in the dark",
          "giant_atrium": "The atrium echoes", "window_corridors": "The windows hum", "deep_night_pools": "Deep water, plunking",
          "drowned_halls": "Muffled water", "blue_grotto": "A waterfall roars", "blue_cathedral": "The vaults ring"}
for k, sub in titles.items():
    reg["ambient.backrooms.pools." + k] = ("ambience/pools_" + k, sub)
for ev, (file, sub) in reg.items():
    key = "subtitles.backrooms." + ev.split(".", 2)[2]
    d[ev] = {"subtitle": key, "sounds": [{"name": "backrooms:" + file, "stream": file.startswith("ambience")}]}
    lang[key] = sub
json.dump(d, open(S, "w"), indent=1)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1)
