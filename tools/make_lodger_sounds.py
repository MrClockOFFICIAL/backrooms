#!/usr/bin/env python3
"""Synthesise the Lodger's sounds: 14 events x 5 takes. Every take is generated with its own random numbers; none is a pitch-shifted copy.
NONE of them has been heard by the author or by Claude (the sandbox has no audio device).

click   a joint clicking            creak   a tile creaking under weight     tap     fingertips tapping a tile
dust    dust trickling              breath  wet breathing (idle)             jaw     the wet jaw click of the warning
thud    the heavy soft landing      debris  bits of ceiling clattering       gasp    a sharp breath out
scramble climbing back, scrabbling  clack   a ceiling tile clacking back     flee    irregular skittering clatter
hiss    rasping hiss                shriek  a short dry shriek (hurt)

Output: src/main/resources/assets/backrooms/sounds/lodger/   (files lodger/<name><1-5>.ogg)
    python3 tools/make_lodger_sounds.py
"""
import numpy as np

import make_momo_sounds as snd

snd.OUT = "src/main/resources/assets/backrooms/sounds/lodger"
SR = snd.SR
snd.rng = np.random.default_rng(3141)
rng = snd.rng
t_axis, noise, band, drive, reverb, place, env_ad, save = (snd.t_axis, snd.noise, snd.band, snd.drive,
                                                           snd.reverb, snd.place, snd.env_ad, snd.save)
TAKES = 5


def ring(f, dur, decay, amp=1.0):
    t = t_axis(dur)
    return amp * np.sin(2 * np.pi * f * t + rng.uniform(0, 6.28)) * np.exp(-t * decay)


def tick(dur, lo, hi, decay, amp=1.0):
    n = noise(dur)
    return amp * band(n, lo, hi) * env_ad(len(n), 0.0006, decay)


def click(v):
    parts = []
    for k in range(rng.integers(1, 3)):
        parts.append((0.02 + k * rng.uniform(0.05, 0.12), tick(0.05, 900, 3500, 90, rng.uniform(0.6, 1)) + ring(rng.uniform(500, 900), 0.05, 80, 0.5)))
    return place(0.3, parts) * 0.5


def creak(v):
    d = rng.uniform(0.7, 1.4)
    t = t_axis(d)
    f = rng.uniform(150, 260) + 60 * np.sin(2 * np.pi * rng.uniform(2, 5) * t) + rng.uniform(-40, 40) * t
    ph = 2 * np.pi * np.cumsum(f) / SR
    saw = (ph / np.pi % 2) - 1
    x = band(saw * (0.5 + 0.5 * np.sin(2 * np.pi * rng.uniform(7, 13) * t)), 180, 1800)
    x += 0.25 * band(noise(d), 600, 3000)
    return drive(x, 1.6) * np.sin(np.pi * t / d) ** 1.5 * 0.4


def tap(v):
    parts = []
    t0 = 0.0
    for k in range(rng.integers(3, 7)):
        t0 += rng.uniform(0.07, 0.22)
        parts.append((t0, tick(0.05, 1200, 4500, 110, rng.uniform(0.3, 0.8))))
    return place(t0 + 0.2, parts) * 0.5


def dust(v):
    d = rng.uniform(1.2, 2.2)
    n = noise(d)
    x = band(n, 2500, 9000)
    grains = (rng.random(len(x)) < rng.uniform(0.002, 0.006)).astype(float)
    x = x * grains * 3 + 0.12 * band(n, 4000, 9000)
    return x * np.sin(np.pi * t_axis(d) / d) * 0.35


def breath(v):
    d = rng.uniform(1.8, 2.6)
    t = t_axis(d)
    cyc = rng.uniform(0.45, 0.6)
    env = np.clip(np.sin(2 * np.pi * t / d * 1.0 - 0.3), 0, 1) ** 1.6
    x = band(noise(d), 350, 2400) * env
    wet = band(noise(d), 1200, 5000) * (rng.random(len(t)) < 0.01) * 2
    rasp = band(noise(d), 120, 400) * 0.5 * env
    return (x * 0.5 + wet * 0.3 + rasp) * 0.4


def jaw(v):
    parts = [(0.02, tick(0.08, 700, 3000, 60, 1.0) + ring(rng.uniform(350, 520), 0.08, 35, 0.6)),
             (0.09 + rng.uniform(0, 0.05), tick(0.1, 400, 2200, 40, 0.5))]
    wet = band(noise(0.25), 1500, 4500) * (rng.random(int(0.25 * SR)) < 0.015) * 2
    parts.append((0.12, wet * 0.4))
    return place(0.5, parts) * 0.6


def thud(v):
    d = 0.7
    t = t_axis(d)
    f = rng.uniform(55, 80)
    body = np.sin(2 * np.pi * f * t * (1 - 0.3 * t)) * np.exp(-t * 9)
    slap = band(noise(d), 100, 900) * env_ad(len(t), 0.002, 22)
    cloth = band(noise(d), 600, 2500) * env_ad(len(t), 0.01, 35) * 0.4
    return reverb(body * 1.2 + slap * 0.7 + cloth, 0.5, 0.2) * 0.8


def debris(v):
    parts = []
    t0 = 0.0
    for k in range(rng.integers(5, 11)):
        t0 += rng.exponential(0.06)
        parts.append((t0, tick(0.09, rng.uniform(1500, 3000), rng.uniform(4500, 8000), rng.uniform(45, 90), rng.uniform(0.2, 0.9)) + ring(rng.uniform(1800, 4200), 0.09, 90, 0.3)))
    return place(t0 + 0.3, parts) * 0.4


def gasp(v):
    d = rng.uniform(0.35, 0.6)
    t = t_axis(d)
    x = band(noise(d), 500, 3200) * env_ad(len(t), 0.015, 6)
    x += 0.4 * band(noise(d), 200, 700) * env_ad(len(t), 0.02, 8)
    return x * 0.5


def scramble(v):
    parts = []
    t0 = 0.0
    for k in range(rng.integers(8, 15)):
        t0 += rng.uniform(0.03, 0.09)
        parts.append((t0, tick(0.06, 800, 3800, rng.uniform(70, 120), rng.uniform(0.3, 0.8))))
    return place(t0 + 0.2, parts) * 0.45


def clack(v):
    lift = band(noise(0.18), 300, 1500) * env_ad(int(0.18 * SR), 0.05, 12) * 0.35
    c = tick(0.15, 1000, 5000, 70, 1.0) + ring(rng.uniform(700, 1300), 0.15, 40, 0.5)
    return place(0.5, [(0.0, lift), (rng.uniform(0.14, 0.22), c)]) * 0.55


def flee(v):
    parts = []
    t0 = 0.0
    for k in range(rng.integers(6, 12)):
        t0 += rng.uniform(0.02, 0.2) if rng.random() < 0.6 else rng.uniform(0.2, 0.4)
        parts.append((t0, tick(0.05, 900, 4200, rng.uniform(70, 130), rng.uniform(0.3, 0.9))))
    return place(t0 + 0.2, parts) * 0.5


def hiss(v):
    d = rng.uniform(0.6, 1.0)
    t = t_axis(d)
    x = band(noise(d), 2200, 8500) * np.sin(np.pi * t / d) ** 0.7
    x += 0.35 * band(noise(d), 300, 900) * np.sin(np.pi * t / d)
    return x * (1 + 0.5 * np.sin(2 * np.pi * rng.uniform(18, 35) * t)) * 0.3


def shriek(v):
    d = rng.uniform(0.3, 0.5)
    t = t_axis(d)
    f = rng.uniform(900, 1500) + rng.uniform(300, 900) * t / d + 80 * np.sin(2 * np.pi * rng.uniform(25, 40) * t)
    ph = 2 * np.pi * np.cumsum(f) / SR
    x = np.sign(np.sin(ph)) * 0.4 + np.sin(ph * 2) * 0.3
    x = band(x + 0.5 * noise(d), 600, 6000) * env_ad(len(t), 0.008, 7)
    return drive(x, 2.0) * 0.4


EVENTS = dict(click=click, creak=creak, tap=tap, dust=dust, breath=breath, jaw=jaw, thud=thud, debris=debris,
              gasp=gasp, scramble=scramble, clack=clack, flee=flee, hiss=hiss, shriek=shriek)

if __name__ == "__main__":
    for name, fn in EVENTS.items():
        for v in range(1, TAKES + 1):
            save(f"{name}{v}", fn(v), peak=0.8, quality=1)
