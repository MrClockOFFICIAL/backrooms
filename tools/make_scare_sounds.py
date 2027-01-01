#!/usr/bin/env python3
"""The jumpscares' own sounds: your ears afterwards, the King's projector and what he says, Robo-Man, the moth.
Everything is dry and close (no room round it) and peaks at or under CAP. NONE of them has been heard (there's no audio device here).

Writes assets/backrooms/sounds/scare/*.ogg and their entries in sounds.json and lang/en_us.json, then checks every sound
a jumpscare uses: its peak, decoded.      python3 tools/make_scare_sounds.py
"""
import json
import os
import re
import subprocess

import numpy as np

import momo_voice as m
from momo_voice import SR, bp, env, hp, lp, mix, ring, rng_for, smooth_noise, tax, turbulence

RES = "src/main/resources/assets/backrooms/"
CAP = -1.0                                                                  # dB, the loudest any of it may be
EVENTS = {}


def ev(name, sub, peak=-2.0, takes=1):
    def add(fn):
        EVENTS[name] = (sub, peak, takes, fn)
        return fn
    return add


@ev("ringing", "Your ears ring", peak=-9)
def _(r):
    d = 3.0
    t = tax(d)
    x = sum(a * np.sin(2 * np.pi * f * t + 3 * np.cumsum(smooth_noise(r, len(t), 1.5)) / SR) for f, a in ((4180, 1), (4237, .5), (6320, .22)))
    x *= np.interp(t, [0, .05, .5, 1.6, d], [0, 1, .7, .3, 0]) ** 1.4
    return x + .05 * lp(r.standard_normal(len(t)), 300) * np.exp(-t * 4)


@ev("projector", "A projector rattles", peak=-9)
def _(r):
    d = 4.6
    parts, k = [], 0.0
    while k < d - .1:
        slow = 1 / (18 - 5 * (k / d) ** 3)                                  # 18 pictures a second, and it's running down
        n = int(.05 * SR)
        parts.append((k + r.uniform(-.002, .002), (ring(n, r.uniform(1700, 2300), 160) * .5 + bp(r.standard_normal(n), 900, 5200) * np.exp(-tax(.05) * 120)) * r.uniform(.7, 1)))
        parts.append((k + slow * .45, ring(n, r.uniform(560, 700), 110) * .6))
        k += slow
    x = mix(d, parts)
    t = tax(d)[:len(x)]
    motor = .10 * np.sin(2 * np.pi * 118 * t) + .05 * np.sin(2 * np.pi * 236 * t + .4)
    return (x + motor * (1 + .15 * smooth_noise(r, len(x), 5))) * np.interp(t, [0, .25, d - .3, d], [0, 1, 1, .2])


@ev("king", "“Everyone stays.”", peak=-4)
def _(r):
    """Ev-ry-one stays: low, kind, in no hurry. A reed throat (see momo_voice), with the s, t, z put in by hand."""
    d = 2.3
    f0 = lambda t: np.interp(t, [0, .25, .55, .95, 1.2, 1.7, 2.2], [92, 98, 90, 80, 84, 76, 62])
    y = m.voice(d, f0, r, [(0, "e"), (.17, "e"), (.24, (300, 1250, 2300, 3300)), (.33, (330, 1250, 1700, 3100)), (.43, "i"), (.56, (320, 800, 2300, 3200)), (.72, "uh"), (.86, (300, 1400, 2500, 3300)),
                              (1.28, (300, 1700, 2600, 3400)), (1.36, "e"), (1.62, "i"), (1.80, (290, 1700, 2600, 3400)), (d, "i")], rd=.9, tract_len=.9, breath=.14)
    loud = env([(0, 0), (.05, 1), (.20, .9), (.25, .35), (.31, .7), (.45, .8), (.53, .6), (.70, .95), (.86, .5), (.98, 0), (1.26, 0), (1.32, 1), (1.62, .8), (1.86, .22), (1.98, 0), (d, 0)], d, .025)
    y = y / (np.std(y) + 1e-9) * loud
    s = lambda dur, lo=3600, hi=8500: bp(r.standard_normal(int(dur * SR)), lo, hi) * np.sin(np.linspace(0, np.pi, int(dur * SR))) ** .6
    t_burst = bp(r.standard_normal(int(.03 * SR)), 2200, 7000) * np.exp(-tax(.03) * 130)
    x = mix(d, [(0, y), (1.02, s(.17) * .55), (1.25, t_burst * .8), (1.80, s(.24) * .42)])
    return bp(x, 90, 5200, 1)                                               # (as off a film's own soundtrack)


@ev("servo", "A motor whirs", peak=-4)
def _(r):
    d = .75
    t = tax(d)
    f = np.interp(t, [0, .12, .6, d], [160, 410, 455, 210])
    ph = 2 * np.pi * np.cumsum(f) / SR
    x = np.sin(ph) + .5 * np.sin(2 * ph + .5) + .35 * np.sign(np.sin(3 * ph)) * .5 + .25 * bp(r.standard_normal(len(t)), 1500, 6000) * (1 + np.sin(ph * .5))
    return hp(x, 110) * np.interp(t, [0, .03, .62, d], [0, 1, .9, 0])


@ev("beep", "Something beeps", peak=-6)
def _(r):
    d = .52
    t = tax(d)
    x = np.sign(np.sin(2 * np.pi * 988 * t)) * .5 + np.sin(2 * np.pi * 988 * t)
    return lp(x, 4200) * ((t < .16) | ((t > .24) & (t < .42))) * 1.0


@ev("clang", "Steel strikes", peak=CAP)
def _(r):
    d = 1.5
    n = int(d * SR)
    x = sum(a * ring(n, f * r.uniform(.99, 1.01), k) for f, a, k in ((71, 1.6, 9), (143, 1, 7), (311, .7, 6), (587, .8, 5), (941, .6, 6), (1493, .5, 8), (2377, .35, 11), (3821, .25, 16)))
    hit = bp(r.standard_normal(n), 300, 7500) * np.exp(-tax(d) * 70) * 2.4
    return np.tanh((x + hit) * .8)


@ev("wings", "Heavy wings beat", peak=-4, takes=3)
def _(r):
    d = .62
    parts = []
    for k in range(3):
        dur = r.uniform(.13, .17)
        n = int(dur * SR)
        puff = lp(r.standard_normal(n), 210) * 3 + bp(r.standard_normal(n), 400, 2600) * .5
        parts.append((k * .19 + r.uniform(0, .015), puff * np.sin(np.linspace(0, np.pi, n)) ** 1.6 * r.uniform(.8, 1)))
    return mix(d, parts)


@ev("choke", "You choke on dust", peak=CAP)
def _(r):
    d = 1.3
    t = tax(d)
    x = turbulence(d, r, 280, 3400, .8, 24) * np.interp(t, [0, .015, .16, .24, .3, .42, .5, .56, .8, d], [0, 1, .5, .02, .8, .3, .03, .5, .2, 0])
    thump = lp(r.standard_normal(len(t)), 90) * np.exp(-t * 14) * 9        # (it lands on you)
    catch = m.voice(d, lambda q: np.interp(q, [0, .2, d], [150, 110, 90]), r, [(0, "uh"), (d, "e")], rd=1.2, breath=.6, jitter=.05)
    return x + thump + catch / (np.std(catch) + 1e-9) * .16 * np.interp(t, [0, .02, .17, .25, .3, .42, .5, d], [0, 1, .5, 0, .8, .3, 0, 0])


def peak(path):
    raw = subprocess.run(["ffmpeg", "-loglevel", "error", "-i", path, "-f", "f32le", "-ac", "1", "-"], capture_output=True, check=True).stdout
    return 20 * np.log10(np.max(np.abs(np.frombuffer(raw, "<f4"))) + 1e-9)


def write(path, data):
    open(path, "w").write(json.dumps(data, indent=1, ensure_ascii=False) + "\n")


def main():
    sounds, lang = json.load(open(RES + "sounds.json")), json.load(open(RES + "lang/en_us.json"))
    for name, (sub, db, takes, fn) in EVENTS.items():
        for v in range(1, takes + 1):
            x, at = fn(rng_for("scare." + name, v)), db - .2
            while peak(m.save(f"{name}{v}", x, peak_db=at, quality=3, out=RES + "sounds/scare")) > db:      # (packing it makes some of it louder)
                at -= .3
        sounds["scare." + name] = {"subtitle": "subtitles.backrooms.scare." + name, "sounds": [f"backrooms:scare/{name}{v}" for v in range(1, takes + 1)]}
        lang["subtitles.backrooms.scare." + name] = sub
    write(RES + "sounds.json", sounds)
    write(RES + "lang/en_us.json", lang)
    bad = 0
    for f in sorted(os.listdir(RES + "sounds/scare")):
        p = peak(RES + "sounds/scare/" + f)
        bad += p > CAP + .05
        print(f"{f:18s} {p:6.2f} dB" + ("   OVER" if p > CAP + .05 else ""))
    print("all under the cap" if not bad else f"{bad} over the cap")


if __name__ == "__main__":
    main()
