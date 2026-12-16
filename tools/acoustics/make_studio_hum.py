#!/usr/bin/env python3
"""The Studio speakers' quiet hum [ANSWER 16 Dec: speakers always quietly hum]: mains hum with a few harmonics and a little hiss, placed in a
bare 14 x 10 x 5 m studio. Six seconds, seamless, so playing it again every six seconds from the nearest speaker never shows a join.
Not heard by ear.   python3 tools/acoustics/make_studio_hum.py  (from the repository root)"""
import os, sys
import numpy as np
sys.path.insert(0, os.path.dirname(__file__))
import room as ac
import make_basement_sounds as mb

mb.OUT = "src/main/resources/assets/backrooms/sounds/studio"
STUDIO = ac.Room(14, 10, 5.0, "plaster", floor="wood", ceiling="plaster")
dur = 8.0
t = mb.tt(dur)
x = (np.sin(2 * np.pi * 50 * t) * 0.10 + np.sin(2 * np.pi * 100.1 * t) * 0.14 + np.sin(2 * np.pi * 150.2 * t) * 0.07 + np.sin(2 * np.pi * 250.3 * t) * 0.02)
x = x * (0.85 + 0.15 * np.sin(2 * np.pi * 0.31 * t)) + mb.band(mb.noise(dur), 3000, 8000) * 0.012
x = mb.seamless(x, 6.0)
mb.save("studio_speaker_hum", ac.apply(x, ac.impulse_response(STUDIO, (3, 2, 1.2), (9, 6, 1.6), 7), 0.3), 0.35)
print("written to", mb.OUT)
