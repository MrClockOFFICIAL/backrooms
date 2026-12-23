#!/usr/bin/env python3
"""Synthesise what can be heard of a Still Life: clothes, shoes, clay. 9 events x 5 takes, each made with its own random numbers. There is no voice and no
breath among them, on purpose. NONE has been heard by the author or by whoever wrote this (there was no audio device).

rustle  cloth moving on cloth       step   a hard sole on carpet         heavy_step  the big shoe
zip     a zip, half done up         buckle a belt buckle                 creak       wet clay bending
thud    a fist into putty           rush   uneven steps, all at once     clothes     a pile of clothes landing

Output: src/main/resources/assets/backrooms/sounds/still_life/, and the entries in sounds.json and the subtitles.
    python3 tools/make_still_life_sounds.py
"""
import json
import numpy as np

import make_momo_sounds as snd

A = "src/main/resources/assets/backrooms/"
snd.OUT = A + "sounds/still_life"
SR = snd.SR
snd.rng = np.random.default_rng(5711)
rng = snd.rng
t_axis, noise, band, drive, place, env_ad, save = snd.t_axis, snd.noise, snd.band, snd.drive, snd.place, snd.env_ad, snd.save


def swell(n, a=1.0):
    return np.sin(np.pi * np.linspace(0, 1, n)) ** a


def cloth(d, lo=1400, hi=6500):
    """Cloth on cloth: soft noise in short uneven strokes, with fine dry crackle where threads catch."""
    n = noise(d)
    x = band(n, lo, hi) * 0.5
    strokes = np.zeros(len(n))
    for _ in range(rng.integers(2, 5)):
        w = int(rng.uniform(0.25, 0.6) * len(n)); s = rng.integers(0, len(n) - w)
        strokes[s:s + w] += swell(w, 1.4) * rng.uniform(0.4, 1)
    grain = 0.6 + 0.4 * np.interp(np.arange(len(n)), np.arange(0, len(n) + 400, 400), rng.random(len(n) // 400 + 2))[:len(n)]
    return x * strokes * grain


def rustle(v):
    return cloth(rng.uniform(0.35, 0.7)) * 0.5


def foot(low, d, amp):
    t = t_axis(d)
    f = low * np.exp(-t * 9) + low * 0.6
    body = np.sin(2 * np.pi * np.cumsum(f) / SR) * env_ad(len(t), 0.004, 26)
    sole = band(noise(d), 300, 1800) * env_ad(len(t), 0.002, 45) * 0.5
    scuff = band(noise(d), 1500, 5000) * env_ad(len(t), 0.03, 22) * rng.uniform(0.08, 0.2)
    return (body * 0.8 + sole + scuff) * amp


def step(v):
    return foot(rng.uniform(75, 100), 0.28, 0.5)


def heavy_step(v):
    x = foot(rng.uniform(46, 60), 0.45, 0.95)
    slap = band(noise(0.45), 120, 700) * env_ad(len(x), 0.003, 20) * 0.5
    return drive(x + slap[:len(x)], 1.3) * 0.7


def zipp(v):
    d = rng.uniform(0.25, 0.5)
    t = t_axis(d)
    rate = np.cumsum(np.interp(t, [0, d * 0.6, d], [70, rng.uniform(150, 210), 120])) / SR
    teeth = (rate % 1) < 0.25
    return band(noise(d), 2200, 8000) * teeth * swell(len(t), 0.5) * 0.5


def buckle(v):
    parts = []
    for k in range(rng.integers(2, 4)):
        d = 0.18
        t = t_axis(d)
        f = rng.uniform(2300, 3600)
        ping = sum(np.sin(2 * np.pi * f * m * t + rng.uniform(0, 6)) * np.exp(-t * (38 + 20 * i)) / (i + 1) for i, m in enumerate((1, 1.52, 2.31)))
        parts.append((k * rng.uniform(0.05, 0.12), ping * rng.uniform(0.3, 0.7) + band(noise(d), 2000, 7000) * env_ad(len(t), 0.001, 90) * 0.3))
    return place(0.5, parts) * 0.35


def creak(v):
    """Stick and slip, low and wet: small pulls of clay letting go, one after another."""
    d = rng.uniform(0.6, 1.1)
    parts, at = [], 0.03
    while at < d - 0.12:
        w = rng.uniform(0.03, 0.08)
        t = t_axis(w)
        f = rng.uniform(140, 320)
        parts.append((at, (np.sin(2 * np.pi * f * t * (1 - 1.5 * t)) * 0.6 + band(noise(w), 250, 1400) * 0.6) * swell(len(t)) * rng.uniform(0.3, 1)))
        at += rng.uniform(0.025, 0.09)
    x = place(d + 0.1, parts)
    return band(x, 90, 1600) * swell(len(x), 0.5) * 0.5


def thud(v):
    d = 0.4
    t = t_axis(d)
    f = rng.uniform(80, 115) * np.exp(-t * 7) + 38
    x = np.sin(2 * np.pi * np.cumsum(f) / SR) * env_ad(len(t), 0.005, 16) + band(noise(d), 150, 900) * env_ad(len(t), 0.004, 34) * 0.7
    suck = band(noise(d), 500, 1800) * np.exp(-((t - rng.uniform(0.12, 0.18)) / 0.03) ** 2) * 0.16
    return drive(x + suck, 1.4) * 0.6


def rush(v):
    parts, at = [], 0.0
    for k in range(rng.integers(9, 13)):
        parts.append((at, heavy_step(0) * rng.uniform(0.6, 1)))
        parts.append((at + 0.02, cloth(0.2) * 0.4))
        at += rng.choice([0.07, 0.1, 0.12, 0.21])
    return drive(place(at + 0.5, parts), 1.2) * 0.8


def clothes(v):
    parts = [(0.0, cloth(0.5, 900, 5000) * 0.7), (rng.uniform(0.22, 0.3), band(noise(0.4), 90, 700) * env_ad(int(0.4 * SR), 0.01, 16) * 0.8), (0.34, cloth(0.45, 700, 4000) * 0.4)]
    return place(1.0, parts) * 0.6


EVENTS = {"rustle": (rustle, 16, "Cloth rustles"), "step": (step, 18, "Shoes scuff"), "heavy_step": (heavy_step, 22, "A heavy shoe"), "zip": (zipp, 14, "A zip"), "buckle": (buckle, 14, "A buckle clinks"),
          "creak": (creak, 16, "Something bends"), "thud": (thud, 20, "Something soft is struck"), "rush": (rush, 28, "Running"), "clothes": (clothes, 18, "Clothes fall")}

if __name__ == "__main__":
    j = json.load(open(A + "sounds.json"))
    lang = json.load(open(A + "lang/en_us.json"))
    for name, (fn, far, sub) in EVENTS.items():
        for v in range(1, 6):
            save(f"{name}{v}", fn(v), peak=0.75, quality=1)
        j[f"ambient.backrooms.still_life.{name}"] = {"subtitle": f"subtitles.backrooms.still_life.{name}", "sounds": [{"name": f"backrooms:still_life/{name}{v}", "attenuation_distance": far} for v in range(1, 6)]}
        lang[f"subtitles.backrooms.still_life.{name}"] = sub
    json.dump(j, open(A + "sounds.json", "w"), indent=1, ensure_ascii=False)
    json.dump(lang, open(A + "lang/en_us.json", "w"), indent=1, ensure_ascii=False)
