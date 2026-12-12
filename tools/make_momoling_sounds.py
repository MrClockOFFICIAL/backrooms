#!/usr/bin/env python3
"""Momolings: little squeaks (a bit cute), a hurt squeal, an angry chittering. All original.
The game varies the pitch per momoling (smaller ones higher) and per squeak.

    python3 tools/make_momoling_sounds.py
"""
import numpy as np

import make_momo_sounds as snd

SR = snd.SR
rng = np.random.default_rng(777)
snd.OUT = "src/main/resources/assets/backrooms/sounds/momo/classic"
t_axis, noise, band, formants, drive, env_ad, reverb, place, save, vowel_track = (
    snd.t_axis, snd.noise, snd.band, snd.formants, snd.drive, snd.env_ad, snd.reverb, snd.place, snd.save, snd.vowel_track)


def chirp(d, f0, f1, wobble=0.0, bright=0.4):
    tt = t_axis(d)
    f = np.interp(tt, [0, d * 0.35, d], [f0, f1, f0 * 0.92]) * (1 + wobble * np.sin(2 * np.pi * 28 * tt))
    ph = 2 * np.pi * np.cumsum(f) / SR
    tone = np.sin(ph) + bright * np.sin(2 * ph) + 0.15 * np.sin(3 * ph)
    return tone * np.sin(np.pi * np.clip(tt / d, 0, 1)) ** 0.8


def squeak(v):
    parts, at = [], 0.0
    for k in range(1 + v % 3):                                           # one to three little chirps
        d = rng.uniform(0.08, 0.16)
        f0 = rng.uniform(1300, 1900)
        parts.append((at, chirp(d, f0, f0 * rng.uniform(1.25, 1.6), wobble=0.02 * (v % 2))))
        at += d + rng.uniform(0.03, 0.09)
    x = place(at + 0.25, parts)
    save(f"momoling_squeak{v + 1}", reverb(band(x, 600, 9000), 0.5, 0.15, 7000), peak=0.6)


def hurt(v):
    d = 0.28
    x = chirp(d, 2200 + 200 * v, 1500, wobble=0.04, bright=0.6) + band(noise(d), 3000, 7000) * 0.1 * np.exp(-t_axis(d) * 12)
    save(f"momoling_hurt{v + 1}", reverb(band(x, 600, 9000), 0.4, 0.15, 7000), peak=0.65)


def angry(v):
    parts, at = [], 0.0
    for k in range(6 + v * 2):                                           # rapid chittering
        d = rng.uniform(0.04, 0.07)
        f0 = rng.uniform(1700, 2400)
        parts.append((at, chirp(d, f0, f0 * 1.3, bright=0.8)))
        at += d + rng.uniform(0.01, 0.03)
    x = drive(place(at + 0.2, parts) * 1.5, 2)
    save(f"momoling_angry{v + 1}", reverb(band(x, 700, 9000), 0.5, 0.2, 6000), peak=0.65)


if __name__ == "__main__":
    for v in range(6):
        squeak(v)
    for v in range(2):
        hurt(v)
    for v in range(3):
        angry(v)
