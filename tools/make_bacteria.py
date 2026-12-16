#!/usr/bin/env python3
"""Generate The Bacteria's texture, spawn egg and sounds.

Texture: glossy, wet-looking black everywhere (every part of the model samples it),
with streaky highlights. Sounds (synthesised, several variants each): wet clicking
and creaking, heavy stilt footsteps, a grinding metallic screech when it finds you,
a whip-crack lash, a crackling squeal when hurt, a long creaking collapse.

Requires NumPy, Pillow and ffmpeg.

    python3 tools/make_bacteria.py
"""
import numpy as np
from PIL import Image

import make_momo_sounds as snd
from make_texture import periodic_noise

T = "src/main/resources/assets/backrooms/textures/"
rng = np.random.default_rng(31)

# ------------------------------------------------------------------ sounds
snd.OUT = "src/main/resources/assets/backrooms/sounds/bacteria"
t_axis, noise, band, drive, reverb, place, env_ad, save = (snd.t_axis, snd.noise, snd.band, snd.drive,
                                                           snd.reverb, snd.place, snd.env_ad, snd.save)


def clicks(dur, rate, lo=1500, hi=7000):
    out = np.zeros(int(dur * snd.SR))
    t = 0.0
    while t < dur - 0.01:
        c = band(noise(0.004), lo, hi) * env_ad(int(0.004 * snd.SR), 0.0003, 1200) * rng.uniform(0.4, 1)
        i = int(t * snd.SR)
        out[i:i + len(c)] += c
        t += rng.exponential(1 / rate)
    return out


def creak(dur, f0, f1):
    tt = t_axis(dur)
    f = np.interp(tt, [0, dur], [f0, f1]) * (1 + 0.15 * np.sin(2 * np.pi * 9 * tt))
    stick = (np.sin(2 * np.pi * 23 * tt + np.sin(2 * np.pi * 3 * tt) * 4) > 0.6).astype(float)   # stick-slip
    return band(snd.saw(f) * (0.3 + 0.7 * stick), 200, 2500)


def ambient(v):
    d = 3.0
    x = clicks(d, 18 + 10 * v) * 0.9 + creak(d, 90 + 30 * v, 70) * 0.35 * np.sin(np.pi * t_axis(d) / d)
    x += band(noise(d), 100, 600) * 0.08                       # wet churn
    save(f"ambient{v + 1}", snd.fade(reverb(x, 1.0, 0.3, 3000), 0.2, 0.4), peak=0.8)


def step(v):
    d = 0.6
    tt = t_axis(d)
    thud = np.sin(2 * np.pi * (48 + 6 * v) * tt) * np.exp(-tt * 18)
    scrape = band(noise(d), 600, 3000) * np.exp(-((tt - 0.08) / 0.07) ** 2) * 0.45
    save(f"step{v + 1}", place(d, [(0, thud + scrape), (0.03, clicks(0.15, 60) * 0.6)]), peak=0.9)


def screech(v):
    d = 2.4
    tt = t_axis(d)
    f = np.interp(tt, [0, 0.3, 1.4, d], [380, 1250, 980, 700]) * (1.0 + 0.1 * v)
    grind = sum(snd.saw(f * k * (1 + 0.02 * np.sin(2 * np.pi * (31 + k) * tt))) for k in (1, 1.5, 2.01))
    x = snd.formants(grind + noise(d) * 0.6, snd.vowel_track(["i", "ae", "i", "e"], d))
    x = drive(x * np.interp(tt, [0, 0.1, 1.8, d], [0, 1, 0.8, 0]) * 2.5, 4)
    growl = band(snd.saw(55 + 8 * np.sin(2 * np.pi * 6 * tt)), 40, 400) * np.interp(tt, [0, 0.2, d], [0, 1, 0]) * 0.8
    save(f"screech{v + 1}", reverb(x + growl + clicks(d, 40) * 0.5, 1.8, 0.35, 5000), peak=0.95)


def attack(v):
    d = 0.5
    tt = t_axis(d)
    whip = band(noise(d), 1500, 9000) * np.exp(-((tt - 0.05) / 0.012) ** 2) * 2
    slap = band(noise(d), 200, 1800) * np.exp(-tt * 30) * np.clip((tt - 0.06) * 200, 0, 1)
    save(f"attack{v + 1}", drive(whip + slap + np.sin(2 * np.pi * 70 * tt) * np.exp(-tt * 20) * 0.6, 2), peak=0.95)


def hurt(v):
    d = 0.6
    tt = t_axis(d)
    f = np.interp(tt, [0, 0.1, d], [900, 1400 - 200 * v, 500])
    x = snd.formants(snd.saw(f) + noise(d) * 0.5, snd.vowel_track(["i", "e"], d)) * np.interp(tt, [0, 0.02, d], [0, 1, 0])
    save(f"hurt{v + 1}", drive(x * 2, 3) + clicks(d, 50) * 0.5, peak=0.9)


def death(v):
    d = 3.2
    tt = t_axis(d)
    x = creak(d, 160, 40) * np.interp(tt, [0, 0.3, 2.6, d], [0, 1, 0.6, 0])
    crumble = clicks(d, 25) * np.interp(tt, [0, 1.5, d], [0.2, 1, 0.1])
    thump = place(d, [(2.3, np.sin(2 * np.pi * 40 * t_axis(0.6)) * np.exp(-t_axis(0.6) * 7) * 1.2)])
    save(f"death{v + 1}", reverb(x + crumble + thump, 1.5, 0.3), peak=0.9)


for fn, k in ((ambient, 3), (step, 3), (screech, 2), (attack, 3), (hurt, 2), (death, 1)):
    for v in range(k):
        fn(v)
