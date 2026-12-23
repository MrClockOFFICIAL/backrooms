#!/usr/bin/env python3
"""Sounds tied to each move of the Lodger and the Wallflower [ANSWER 16 Dec: new takes tied to each move].
Lodger (on the ceiling): lodger_press1-4, a fingertip landing on a ceiling tile (a soft papery tick over a dull thump of the tile),
  lodger_scrape1-3, a hand dragged a little way across the tile (band-limited rasp, slow swell).
Wallflower: wallflower_stride1-4, a heavy dry footfall (thump, then a leathery flap), wallflower_rattle1-3, loose ribs knocking (a short run of dry clicks).
Each take is its own random draw, so no two are alike. Placed in a bare 7 x 5 x 3 m room. Not heard by ear.
python3 tools/acoustics/make_creature_move_sounds.py  (from the repository root)"""
import os, sys
import numpy as np
sys.path.insert(0, os.path.dirname(__file__))
import room as ac
import make_basement_sounds as mb

mb.OUT = "src/main/resources/assets/backrooms/sounds/creature"
ROOM = ac.Room(7, 5, 3.0, "plaster", floor="concrete", ceiling="plaster")
IR = ac.impulse_response(ROOM, (3, 2.5, 2.6), (5.5, 2.5, 1.6), 11)
rng = np.random.default_rng(1612)


def env(n, attack, decay):
    t = np.arange(n) / mb.SR
    return (1 - np.exp(-t / attack)) * np.exp(-t / decay)


def lodger_press(i):
    n = int(0.45 * mb.SR)
    tick = mb.band(mb.noise(0.45), 1200 + 250 * i, 4200 + 400 * i) * env(n, 0.0007, 0.012 + 0.003 * i)
    t = mb.tt(0.45)
    thump = np.sin(2 * np.pi * (95 + 18 * i) * t) * env(n, 0.002, 0.05)
    return tick * 0.8 + thump * 0.5


def lodger_scrape(i):
    dur = 0.55 + 0.12 * i
    n = int(dur * mb.SR)
    t = mb.tt(dur)
    swell = np.sin(np.pi * np.linspace(0, 1, n)) ** 1.5
    x = mb.band(mb.noise(dur), 700, 3200 + 600 * i) * swell
    x *= 0.6 + 0.4 * np.sign(np.sin(2 * np.pi * (23 + 5 * i) * t))     # the grain of the tile under the hand
    return x


def wallflower_stride(i):
    n = int(0.7 * mb.SR)
    t = mb.tt(0.7)
    thump = np.sin(2 * np.pi * (58 + 7 * i) * t) * env(n, 0.003, 0.09)
    flap = mb.band(mb.noise(0.7), 180, 1400 + 200 * i) * env(n, 0.004, 0.11)
    flap = np.roll(flap, int(0.035 * mb.SR)) * 0.55                    # the cloth of it landing just after the foot
    return thump + flap


def wallflower_rattle(i):
    dur = 0.5 + 0.1 * i
    x = np.zeros(int(dur * mb.SR))
    for _ in range(5 + 2 * i):
        at = int(rng.uniform(0, dur - 0.1) * mb.SR)
        k = int(0.07 * mb.SR)
        click = mb.band(mb.noise(0.07), 1800, 5200) * env(k, 0.0004, 0.01) * rng.uniform(0.4, 1.0)
        x[at:at + k] += click[:len(x) - at]
    return x


for i in range(4):
    mb.save(f"lodger_press{i + 1}", ac.apply(lodger_press(i), IR, 0.25), 0.55)
    mb.save(f"wallflower_stride{i + 1}", ac.apply(wallflower_stride(i), IR, 0.3), 0.7)
for i in range(3):
    mb.save(f"lodger_scrape{i + 1}", ac.apply(lodger_scrape(i), IR, 0.25), 0.5)
    mb.save(f"wallflower_rattle{i + 1}", ac.apply(wallflower_rattle(i), IR, 0.3), 0.55)
print("written to", mb.OUT)
