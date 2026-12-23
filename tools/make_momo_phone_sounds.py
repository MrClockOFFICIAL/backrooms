#!/usr/bin/env python3
"""The sounds a phone makes out loud when Momo writes or calls (all original, synthesised; not heard by ear: the machine they were made on has no audio device).

    phone_buzz1-3   two short vibrations against a leg or a table, with a thin two-note chime over them
    phone_ring      four seconds of a call: long vibrations and a plain electric bell figure
    paper_take      a gift picked up off the floor: a light rustle and tick

    python3 tools/make_momo_phone_sounds.py
"""
import numpy as np

import make_momo_sounds as snd

snd.OUT = "src/main/resources/assets/backrooms/sounds/momo_phone"
SR = snd.SR


def motor(d, v=0):
    """A phone's vibration motor: a buzzy low tone that rattles whatever it lies on."""
    t = snd.t_axis(d)
    f = 168 + 4 * v
    x = np.sign(np.sin(2 * np.pi * f * t)) * 0.25 + np.sin(2 * np.pi * f * t) * 0.7 + np.sin(2 * np.pi * f * 2.01 * t) * 0.3
    x += snd.band(snd.noise(d), 900, 4200) * (0.5 + 0.5 * np.sin(2 * np.pi * f * t)) * 0.35
    env = np.clip(t / 0.03, 0, 1) * np.clip((d - t) / 0.06, 0, 1)
    return x * env


def note(f, d, decay):
    t = snd.t_axis(d)
    return (np.sin(2 * np.pi * f * t) + 0.35 * np.sin(2 * np.pi * f * 2.76 * t) * np.exp(-t * 9) + 0.2 * np.sin(2 * np.pi * f * 2 * t)) * np.exp(-t * decay)


def buzz(v):
    x = snd.place(1.5, [(0.0, motor(0.24, v)), (0.36, motor(0.3, v)), (0.02, note(1244, 0.6, 7) * 0.45), (0.16, note(1661 + 12 * v, 0.9, 6) * 0.5)])
    snd.save(f"phone_buzz{v + 1}", x, peak=0.8)


def ring():
    parts = []
    for k in range(2):
        at = k * 2.0
        parts.append((at, motor(1.1)))
        for i, f in enumerate([988, 1244, 988, 1244, 988, 1244, 1480]):
            parts.append((at + i * 0.15, note(f, 0.5, 8) * 0.6))
    snd.save("phone_ring", snd.place(4.0, parts), peak=0.92)


def take():
    d = 0.5
    t = snd.t_axis(d)
    x = snd.band(snd.noise(d), 1500, 7000) * np.exp(-t * 14) * (0.6 + 0.4 * np.sin(2 * np.pi * 23 * t))
    snd.save("paper_take", x, peak=0.4)


if __name__ == "__main__":
    for v in range(3):
        buzz(v)
    ring()
    take()
    print("done")
