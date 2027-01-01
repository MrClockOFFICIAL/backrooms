#!/usr/bin/env python3
"""The Smiler's sounds: breath through clenched teeth, teeth ground and clicked together, its scream, and the last breath as it goes. Built on the voice model in momo_voice.py.
NONE of them has been heard (there's no audio device here).

    python3 tools/make_smiler_sounds.py
"""
import json
import os

import numpy as np

import momo_voice as m
from momo_voice import SR, bp, env, hp, lp, mix, ring, rng_for, smooth_noise, tax, turbulence

RES = "src/main/resources/assets/backrooms/"


def tick(r, f=None, hard=1.0):
    """Two teeth meeting: short, dry, no ring to speak of."""
    n = int(.045 * SR)
    f = f or r.uniform(2300, 3300)
    return hard * (ring(n, f, 300) + .6 * ring(n, f * 1.57, 420) + .35 * ring(n, f * .41, 210) + .5 * bp(r.standard_normal(n), 1800, 8000) * np.exp(-tax(.045) * 520))


def ambient(r):
    """Breathing, in and out, through its teeth: the hiss is in the gaps. Now and then it swallows a laugh."""
    d = 3.4
    i = turbulence(d, r, 2600, 8200, .35, 9) * env([(0, 0), (.25, .5), (1.0, .8), (1.25, 0), (d, 0)], d, .06)
    o = turbulence(d, r, 1500, 6000, .5, 7) * env([(0, 0), (1.55, 0), (1.75, 1), (2.6, .55), (3.2, 0), (d, 0)], d, .06)
    x = i * .55 + o
    laugh = np.zeros(int(d * SR))
    for k in range(int(r.integers(2, 5))):
        at, dur = 1.9 + k * r.uniform(.15, .19), .10
        v = m.voice(dur, lambda q, k=k: np.interp(q, [0, dur], [118 - 7 * k, 96 - 7 * k]), r, [(0, "i"), (dur, "uh")], rd=1.3, breath=.7, nasal=.5)
        n = int(at * SR)
        laugh[n:n + len(v)] += v / (np.std(v) + 1e-9) * np.sin(np.linspace(0, np.pi, len(v))) * .10
    return x + laugh


def chatter(r):
    """Teeth ground slowly over each other, then a run of clicks."""
    d = 1.5
    t = tax(d)
    parts, k = [], .02
    while k < .75:                                                          # stick and slip: grinding
        parts.append((k, tick(r, r.uniform(900, 1500), r.uniform(.15, .4))))
        k += r.uniform(.007, .022)
    k = .80
    gap = r.uniform(.055, .075)
    while k < 1.42:
        parts.append((k, tick(r, None, r.uniform(.7, 1.1))))
        k += gap * r.uniform(.8, 1.25)
    return mix(d, parts)


def scream(r):
    """A laugh that's opened too far: it starts as breath, cracks up into two voices beating on each other, and tears."""
    d = 1.75
    up = r.uniform(.96, 1.05)
    a = lambda q: np.interp(q, [0, .06, .16, .55, 1.1, 1.5, d], [240, 620, 1020, 1160, 1060, 820, 430]) * up
    b = lambda q: np.interp(q, [0, .06, .16, .55, 1.1, 1.5, d], [170, 420, 735, 790, 770, 560, 300]) * up
    v = m.syrinx(d, a, b, r, [(0, "i"), (.12, "ae"), (.7, "a"), (1.3, "ae"), (d, "i")], rd=.32, breath=.3, jitter=.03, shimmer=.16)
    t = tax(d)
    v = v / (np.std(v) + 1e-9)
    ha = 1 - .55 * (np.sin(2 * np.pi * (8.4 * t - 1.1 * t ** 2)) > .1) * np.interp(t, [0, .5, .8, d], [0, 0, 1, 1])      # breaking up into laughter
    ha = np.convolve(ha, np.ones(240) / 240, "same")
    air = turbulence(d, r, 2200, 9000, .5, 30)
    x = np.tanh(1.5 * v * ha) + .5 * air / (np.std(air) + 1e-9) * .4
    return x * env([(0, 0), (.02, .5), (.11, 1), (1.15, .9), (1.6, .3), (d, 0)], d, .008)


def vanish(r):
    """Breathed in, all at once, and its teeth shut."""
    d = .95
    t = tax(d)
    x = turbulence(d, r, 700, 7500, .3, 12) * np.interp(t, [0, .62, .66, d], [.03, 1, 0, 0]) ** 1.7
    return x + mix(d, [(.665, tick(r, 2100, 5.0))])[:len(x)]


EVENTS = {"ambient": (ambient, "Something breathes through its teeth", -10, 4), "chatter": (chatter, "Teeth grind and click", -7, 4), "scream": (scream, "Smiler screams", -1.6, 3), "vanish": (vanish, "Smiler vanishes", -6, 2)}

if __name__ == "__main__":
    sounds, lang = json.load(open(RES + "sounds.json")), json.load(open(RES + "lang/en_us.json"))
    for name, (fn, sub, db, takes) in EVENTS.items():
        for v in range(1, takes + 1): m.save(f"{name}{v}", fn(rng_for("smiler." + name, v)), peak_db=db, quality=2, out=RES + "sounds/smiler")
        old = RES + f"sounds/entity/smiler_{name}.ogg"
        if os.path.exists(old): os.remove(old)
        key = "subtitles.backrooms.smiler." + name
        sounds["entity.backrooms.smiler." + name] = {"subtitle": key, "sounds": [f"backrooms:smiler/{name}{v}" for v in range(1, takes + 1)]}
        lang[key] = sub
    for f, d in (("sounds.json", sounds), ("lang/en_us.json", lang)): open(RES + f, "w").write(json.dumps(d, indent=1, ensure_ascii=False) + "\n")
    print("smiler sounds done")
