#!/usr/bin/env python3
"""The Wallflower's sounds, made new with its body: concrete and the bars inside it. No voice at all. (Nobody has heard them yet.)

wake: it breaks out of the wall and unfolds (a crack, a long grind, bars pulled straight one after another); step: it gets up off its legs, or down on them; tell: a grain of
something falls; strike; stride: a foot put down, four takes; rattle: its loose bars, three.

    PYTHONPATH=tools/site_audio:tools python3 tools/make_wallflower_sounds.py
"""
import json
import os

import numpy as np

import impacts
from dsp import SR, bp, bumps, chain, colored, fade, fftconv, hp, lp, make_ir, n_, place, tilt, to_ogg, trim, tt, wander, filt

R = "src/main/resources/assets/backrooms/"
os.makedirs(R + "sounds/wallflower", exist_ok=True)
P2 = 2 * np.pi


def close(x, r, wet=.18):
    y = fftconv(np.concatenate([x, np.zeros(n_(.1))]), make_ir(r, 1.4, .6))
    y *= (np.sqrt(np.mean(x ** 2)) + 1e-9) / (np.sqrt(np.mean(y ** 2)) + 1e-9)
    y[:len(x)] += x * (1 - wet) / wet
    return y


def out(name, x, gain=.9):
    to_ogg(R + f"sounds/wallflower/{name}.ogg", fade(trim(x), .001, .1), gain, 5)


def grind(r, s, lo=60, hi=1800, rough=17):
    """Stone moving on stone: it catches and lets go."""
    n = n_(s)
    g = np.clip(.45 + .8 * wander(r, n, rough) + .4 * wander(r, n, 5), 0, 2)
    return colored(r, n, chain(bp(lo, hi), bumps((110, 5, 2.5), (270, 6, 1.6)), tilt(-2))) * g


def bar(r, force=1.):
    """One bent bar springing straight."""
    t = tt(.7)
    f = r.uniform(240, 520)
    x = sum(a * np.sin(P2 * f * k * t * (1 + .015 * np.exp(-t * 20)) + k) * np.exp(-t * d) for k, a, d in ((1, 1, 9), (2.76, .6, 14), (5.4, .35, 22), (8.9, .2, 34)))
    return (x + .5 * colored(r, len(t), bp(900, 7000)) * np.exp(-t * 90)) * force


r = np.random.default_rng(31)
x = np.zeros(n_(2.6))
place(x, impacts.hit_concrete(r, 1), .0, 2.2)
place(x, grind(r, 1.25) * np.sin(np.pi * np.linspace(0, 1, n_(1.25)) ** .7), .06, .30)
for i, a in enumerate(np.cumsum(r.uniform(.07, .16, 9))):
    place(x, bar(r), .3 + a, .10 + .02 * i)
for _ in range(16):
    place(x, impacts.hit_concrete(r, .3), r.uniform(.2, 1.9), r.uniform(.04, .2))                       # what falls off it
place(x, impacts.hit_concrete(r, .8), 1.38, 1.3)                                                      # standing
out("wake", close(x, r))

r = np.random.default_rng(32)
x = np.zeros(n_(.9))
place(x, grind(r, .32, 120, 2600) * np.hanning(n_(.32)), 0, .3)
place(x, impacts.hit_concrete(r, .6), .24, 1.2)
out("step", close(x, r), .8)

r = np.random.default_rng(33)
x = np.zeros(n_(.6))
for a, g in ((0, 1), (.11, .5), (.17, .35), (.29, .2)):                                              # grit, dropping and rolling
    d = tt(.03)
    place(x, colored(r, len(d), bp(1800, 7500)) * np.exp(-d * 260) + .5 * np.sin(P2 * 2600 * d) * np.exp(-d * 300), a + .01, g)
out("tell", close(x, r, .3), .5)

r = np.random.default_rng(34)
x = np.zeros(n_(1.8))
t = tt(.8)
place(x, np.sin(P2 * np.cumsum(44 * (1 + np.exp(-t * 18))) / SR) * np.exp(-t * 7), 0, 1.5)
place(x, impacts.hit_concrete(r, 1), 0, 2.4)
for a in (.015, .04, .09):
    place(x, bar(r), a, .35)
for _ in range(14):
    place(x, impacts.hit_concrete(r, .3), r.uniform(.08, 1.1), r.uniform(.05, .3))
out("strike", close(x, r), .95)

for i in range(4):
    r = np.random.default_rng(40 + i)
    x = np.zeros(n_(.8))
    place(x, grind(r, .16, 200, 3200, 30) * np.hanning(n_(.16)), 0, .14)                                  # it doesn't quite lift its feet
    place(x, impacts.hit_concrete(r, r.uniform(.5, .7)), .12, 1.2)
    place(x, bar(r), .13, .05)
    out(f"stride{i + 1}", close(x, r), .8)
for i in range(3):
    r = np.random.default_rng(50 + i)
    x = np.zeros(n_(1.4))
    for a in np.sort(r.uniform(0, .7, r.integers(5, 10))):
        place(x, bar(r), a, r.uniform(.08, .3))
    out(f"rattle{i + 1}", close(x, r), .55)

d, lang = (json.load(open(R + f)) for f in ("sounds.json", "lang/en_us.json"))
for k, n, sub in (("wake", 0, "A wall comes apart"), ("step", 0, "Concrete scrapes"), ("tell", 0, "Grit falls"), ("strike", 0, "A crushing blow"), ("stride", 4, "Heavy stone steps"), ("rattle", 3, "Loose bars rattle")):
    files = [f"{k}{i + 1}" for i in range(n)] or [k]
    d[f"entity.backrooms.wallflower.{k}"] = {"subtitle": f"subtitles.backrooms.wallflower.{k}", "sounds": [{"name": f"backrooms:wallflower/{f}", "attenuation_distance": 32} for f in files]}
    lang[f"subtitles.backrooms.wallflower.{k}"] = sub
json.dump(d, open(R + "sounds.json", "w"), indent=1)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1, ensure_ascii=False)
