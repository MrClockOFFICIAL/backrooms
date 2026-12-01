#!/usr/bin/env python3
"""Synthesise the Fisher Mill's ambience (all original). It should sound desolate.

  fisher_mill_loop          30 s seamless loop, very quiet: low room tone of a huge empty building,
                     wind rushing faintly through gaps round the boarded windows, the odd
                     soft gust whistling, the building settling far below hearing
  fisher_mill_creak1-5      wood and metal creaking somewhere in the dark (floorboards, a beam,
                     a door swinging on a rusted hinge)
  fisher_mill_bang1-4       something dropping: a thud and a clank, a pipe rolling and bouncing,
                     a distant crash, a sheet of metal falling flat
  fisher_mill_creepy1-5     rare: a long metal groan, chains shifting, footsteps a few floors
                     away that stop, a moan in the ducts, a door sliding along its rail

Needs NumPy and ffmpeg (libvorbis). Output: src/main/resources/assets/backrooms/sounds/ambience/

    python3 tools/make_fisher_mill_sounds.py
"""
import numpy as np

import make_momo_sounds as snd
from make_ambience import brown, seamless, lfo

snd.OUT = "src/main/resources/assets/backrooms/sounds/ambience"
SR = snd.SR
rng = np.random.default_rng(1949)
t_axis, noise, band, drive, reverb, place, env_ad, save = (snd.t_axis, snd.noise, snd.band, snd.drive,
                                                           snd.reverb, snd.place, snd.env_ad, snd.save)


def far(x, seconds=3.5, wet=0.7, tone=1600):
    """Far off in a big empty concrete building: dull and echoing."""
    return reverb(band(x, 30, 4000), seconds, wet, tone)


def fisher_mill_loop():
    dur = 30 + 3
    t = t_axis(dur)
    room = band(brown(dur), 18, 160) * 0.55                                   # the size of the place
    # wind through the gaps round the plywood: slow, uneven swells of soft noise
    gusts = sum(lfo(t, f, p) ** 4 for f, p in ((0.041, 0.0), (0.067, 2.0), (0.023, 4.1)))
    wind = band(noise(dur), 250, 1600) * 0.05 * gusts
    # now and then it finds a gap that whistles, very faintly
    whistle_f = 640 * (1 + 0.03 * np.sin(2 * np.pi * 0.13 * t))
    whistle = band(noise(dur), 600, 700) * 0.4 * lfo(t, 1 / 15, 1.0) ** 8
    whistle += np.sin(2 * np.pi * np.cumsum(whistle_f) / SR) * 0.006 * lfo(t, 1 / 15, 1.0) ** 8
    settle = np.sin(2 * np.pi * 31 * t) * 0.05 * lfo(t, 1 / 11, 2.0) ** 6     # the building settling
    x = room + reverb(wind + whistle, 3.0, 0.6, 2000)[:len(t)] + settle
    save("fisher_mill_loop", seamless(x, 30, 3), peak=0.35, quality=5)


def creak(v):
    # stick-slip: a run of little ticks whose rate slides, ringing a wooden or metal body
    d = 1.6 + rng.uniform(0, 0.8)
    t = t_axis(d)
    rate = np.interp(t, [0, d * 0.4, d], [rng.uniform(14, 22), rng.uniform(30, 55), rng.uniform(10, 18)])
    phase = np.cumsum(rate) / SR
    ticks = (np.diff(np.floor(phase), prepend=0) > 0).astype(float)
    body = band(ticks, *(((300, 1400) if v < 3 else (500, 2600))))           # wood, or a rusty hinge
    if v >= 3:
        body += band(snd.saw(rate * 18), 700, 2200) * 0.15                     # a hinge squeals a little
    x = drive(body * 4, 2) * np.sin(np.pi * t / d) ** 0.7
    save(f"fisher_mill_creak{v + 1}", far(x, 3.0, 0.65, 2200), peak=0.5)


def clank(f0, decay=6.0, length=1.4):
    tt = t_axis(length)
    parts = sum(np.sin(2 * np.pi * f0 * k * tt) * np.exp(-tt * decay * k ** 0.5) / k for k in (1, 2.41, 3.93, 5.6))
    return parts + band(noise(length), 1500, 6000) * np.exp(-tt * 60) * 0.5


def thud(length=0.6, f=70):
    tt = t_axis(length)
    return np.sin(2 * np.pi * f * tt * (1 + 0.8 * np.exp(-tt * 30))) * np.exp(-tt * 9) + band(noise(length), 60, 500) * np.exp(-tt * 25)


def bang(v):
    if v == 0:      # something heavy dropped: a thud and a clank
        x = place(2.5, [(0.0, thud() * 1.2), (0.01, clank(rng.uniform(300, 500)) * 0.5)])
    elif v == 1:    # a pipe falls, bounces, and rolls to a stop
        parts, at, h = [], 0.0, 1.0
        for _ in range(6):
            parts.append((at, clank(rng.uniform(700, 900), 9, 0.8) * h))
            at += 0.35 * h + 0.05
            h *= 0.6
        roll = band(noise(1.5), 300, 2000) * np.linspace(0.12, 0, int(1.5 * SR))
        parts.append((at, roll))
        x = place(at + 2.0, parts)
    elif v == 2:    # a distant crash, several floors away
        x = place(3.0, [(0.0, thud(1.0, 55) * 1.3), (0.05, band(noise(1.2), 200, 3000) * np.exp(-t_axis(1.2) * 4) * 0.5),
                        (0.4, clank(420, 5, 1.2) * 0.25)])
        x = band(x, 30, 1500)
    else:           # a sheet of metal falling flat
        tt = t_axis(1.8)
        sheet = band(noise(1.8), 150, 2500) * np.exp(-tt * 3) * (1 + 0.6 * np.sin(2 * np.pi * 9 * tt) * np.exp(-tt * 2))
        x = place(2.4, [(0.0, thud(0.5, 90) * 0.8), (0.0, sheet * 0.7)])
    save(f"fisher_mill_bang{v + 1}", far(x, 4.0, 0.7, 2500), peak=0.6)


def creepy(v):
    if v == 0:      # a long metal groan, the whole frame flexing
        d = 5.0
        t = t_axis(d)
        f = np.interp(t, [0, d], [52, 38]) * (1 + 0.05 * np.sin(2 * np.pi * 0.7 * t))
        x = band(snd.saw(f), 40, 900) * np.sin(np.pi * t / d) ** 1.4 + band(snd.saw(f * 7.1), 300, 1200) * 0.12 * np.sin(np.pi * t / d) ** 3
        save("fisher_mill_creepy1", far(x, 5.0, 0.75, 1400), peak=0.5)
    elif v == 1:    # chains shifting on a hook
        parts = []
        at = 0.0
        for _ in range(int(rng.integers(9, 15))):
            parts.append((at, clank(rng.uniform(1800, 3200), 30, 0.25) * rng.uniform(0.3, 0.8)))
            at += rng.uniform(0.04, 0.22)
        save("fisher_mill_creepy2", far(place(at + 1.5, parts), 3.5, 0.7, 3000), peak=0.4)
    elif v == 2:    # footsteps somewhere above, that stop
        step = lambda: band(noise(0.18), 60, 700) * env_ad(int(0.18 * SR), 0.004, 30) + thud(0.18, 60) * 0.5
        parts = [(i * rng.uniform(0.55, 0.65), step() * (1 - i * 0.05)) for i in range(5)]
        save("fisher_mill_creepy3", far(place(4.0, parts), 3.0, 0.75, 900), peak=0.45)
    elif v == 3:    # a moan in the ducts
        d = 4.5
        t = t_axis(d)
        f = 180 * (1 + 0.15 * np.sin(2 * np.pi * 0.35 * t) + 0.03 * np.sin(2 * np.pi * 5 * t))
        tone = np.sin(2 * np.pi * np.cumsum(f) / SR) + 0.3 * np.sin(2 * np.pi * np.cumsum(f * 1.5) / SR)
        x = (tone * 0.4 + band(noise(d), 150, 400) * 0.8) * np.sin(np.pi * t / d) ** 2
        save("fisher_mill_creepy4", far(x, 4.5, 0.7, 1200), peak=0.4)
    else:           # a sliding door grinding along its rail, somewhere
        d = 2.6
        t = t_axis(d)
        rate = 25 + 15 * np.sin(np.pi * t / d)
        ticks = (np.diff(np.floor(np.cumsum(rate) / SR), prepend=0) > 0).astype(float)
        grind = band(ticks, 400, 3000) * 3 + band(noise(d), 800, 3000) * 0.3
        x = drive(grind, 2) * np.sin(np.pi * t / d) ** 0.5
        x = place(d + 1.5, [(0.0, x), (d - 0.05, thud(0.4, 80) * 0.7)])
        save("fisher_mill_creepy5", far(x, 4.0, 0.7, 1800), peak=0.45)


if __name__ == "__main__":
    fisher_mill_loop()
    for v in range(5):
        creak(v)
    for v in range(4):
        bang(v)
    for v in range(5):
        creepy(v)
