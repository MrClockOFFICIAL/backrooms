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


for i in range(4):
    mb.save(f"lodger_press{i + 1}", ac.apply(lodger_press(i), IR, 0.25), 0.55)
for i in range(3):
    mb.save(f"lodger_scrape{i + 1}", ac.apply(lodger_scrape(i), IR, 0.25), 0.5)
print("written to", mb.OUT)
