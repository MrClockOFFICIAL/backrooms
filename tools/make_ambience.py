#!/usr/bin/env python3
"""Synthesise the level ambience (all original).

Level 0
  level0_loop      24 s seamless loop: fluorescent ballast hum and buzz with a faint
                   flutter, low room tone, and faint beating tones you can't place
  level0_weird1-5  distant oddities: a far-off knocking, a reversed chime, a pressure
                   swell, a groan in the walls, a wrong-sounding hum that stops

Poolrooms
  pool_loop        32 s seamless loop: a deep, heavy, near-silent wash of noise,
                   cavernous reverb, gentle water lapping, and slow ethereal drones
  pool_drip1-6     single drips and sloshes in an enormous tiled space

Needs NumPy and ffmpeg (libvorbis). Output: src/main/resources/assets/backrooms/sounds/ambience/

    python3 tools/make_ambience.py
"""
import numpy as np

import make_momo_sounds as snd

snd.OUT = "src/main/resources/assets/backrooms/sounds/ambience"
SR = snd.SR
rng = np.random.default_rng(404)
t_axis, noise, band, drive, reverb, place, env_ad, save = (snd.t_axis, snd.noise, snd.band, snd.drive,
                                                           snd.reverb, snd.place, snd.env_ad, snd.save)


def brown(seconds):
    x = np.cumsum(noise(seconds))
    x -= np.convolve(x, np.ones(4001) / 4001, "same")      # remove drift
    return x / (np.max(np.abs(x)) + 1e-9)


def seamless(x, loop_seconds, xfade=2.5):
    """Crossfade the tail into the head so the result loops without a seam."""
    n, f = int(loop_seconds * SR), int(xfade * SR)
    out = x[:n].copy()
    ramp = np.linspace(0, 1, f)
    out[:f] = x[:f] * ramp + x[n:n + f] * (1 - ramp)
    return out


def lfo(t, rate, phase=0.0):
    return 0.5 + 0.5 * np.sin(2 * np.pi * rate * t + phase)


# ------------------------------------------------------------------ Level 0

def level0_loop():
    dur = 24 + 2.5
    t = t_axis(dur)
    # slow wavering plus the occasional smooth dip, like a ballast struggling (no clicks)
    dips = np.zeros(len(t))
    for start in rng.uniform(0, dur - 1, 9):
        dips -= 0.25 * np.exp(-((t - start) / rng.uniform(0.05, 0.25)) ** 2)
    flutter = 1 + 0.06 * np.sin(2 * np.pi * 0.37 * t) + 0.03 * np.sin(2 * np.pi * 2.9 * t) + dips
    hum = sum(np.sin(2 * np.pi * 60 * k * t) * g for k, g in ((1, 0.5), (2, 1.0), (3, 0.35), (4, 0.6), (6, 0.25), (8, 0.15)))
    buzz = band(drive(np.sin(2 * np.pi * 120 * t) * 3, 4), 900, 5000) * 0.12        # the ballast's rasp
    room = band(brown(dur), 20, 220) * 0.5
    # two faint tones a few hertz apart, swelling in and out: something is not right
    ghost = (np.sin(2 * np.pi * 311 * t) + np.sin(2 * np.pi * 316.5 * t)) * 0.035 * lfo(t, 1 / 13, 1.0) ** 3
    x = hum * 0.22 * flutter + buzz * flutter + room + ghost
    save("level0_loop", seamless(x, 24), peak=0.6, quality=5)


def level0_weird(v):
    if v == 0:     # distant knocking
        knock = lambda: band(noise(0.12), 80, 900) * env_ad(int(0.12 * SR), 0.002, 45) + \
            np.sin(2 * np.pi * 95 * t_axis(0.12)) * np.exp(-t_axis(0.12) * 40) * 0.8
        x = place(1.6, [(0.0, knock()), (0.42, knock()), (0.8, knock() * 0.8)])
        save("level0_weird1", reverb(band(x, 60, 1500), 3.0, 0.7, 1200), peak=0.6)
    elif v == 1:   # a chime played backwards
        d = 2.5
        t = t_axis(d)
        chime = sum(np.sin(2 * np.pi * f * t) * np.exp(-t * k) for f, k in ((523, 1.5), (1312, 2.5), (2093, 3.5)))
        save("level0_weird2", reverb(chime, 2.5, 0.5)[::-1], peak=0.45)
    elif v == 2:   # pressure swell, like a door opening somewhere far away
        d = 3.5
        t = t_axis(d)
        x = band(noise(d), 30, 300) * np.sin(np.pi * t / d) ** 2 + np.sin(2 * np.pi * 35 * t) * np.sin(np.pi * t / d) ** 3 * 0.6
        save("level0_weird3", x, peak=0.6)
    elif v == 3:   # a groan in the walls
        d = 3.0
        t = t_axis(d)
        f = np.interp(t, [0, d], [70, 48]) * (1 + 0.04 * np.sin(2 * np.pi * 5 * t))
        x = band(snd.saw(f), 40, 700) * np.sin(np.pi * t / d) ** 1.5
        save("level0_weird4", reverb(x, 2.0, 0.45, 1500), peak=0.5)
    else:          # a second hum that starts... and then stops dead
        d = 4.0
        t = t_axis(d)
        x = (np.sin(2 * np.pi * 147 * t) + 0.4 * np.sin(2 * np.pi * 294 * t)) * np.clip(t / 2.5, 0, 1)
        x[int(3.1 * SR):] = 0
        save("level0_weird5", x, peak=0.4)


# ------------------------------------------------------------------ Poolrooms

def pool_loop():
    dur = 32 + 3
    t = t_axis(dur)
    deep = band(brown(dur), 15, 140) * 0.9                                   # the weight of all that water
    air = band(noise(dur), 1800, 6000) * 0.035 * (0.7 + 0.3 * lfo(t, 0.05))  # a persistent, soft hiss
    # water lapping against tile: slow, irregular swells of low-mid noise
    lap_env = sum(lfo(t, f, p) ** 6 for f, p in ((0.23, 0.0), (0.31, 1.9), (0.17, 4.0)))
    lap = band(noise(dur), 180, 1200) * lap_env * 0.18
    # ethereal drones: a slow, open chord, each voice breathing and drifting a little
    chord = [(146.83, 0.0), (220.0, 1.3), (293.66, 2.1), (369.99, 0.7), (440.0, 3.3), (659.26, 2.6)]
    pad = np.zeros(len(t))
    for i, (f, ph) in enumerate(chord):
        vib = 1 + 0.003 * np.sin(2 * np.pi * (0.11 + 0.02 * i) * t + ph)
        amp = 0.25 + 0.75 * lfo(t, 0.031 + 0.007 * i, ph) ** 2
        voice = np.sin(2 * np.pi * np.cumsum(f * vib) / SR) + 0.25 * np.sin(2 * np.pi * np.cumsum(2.001 * f * vib) / SR)
        pad += voice * amp / (1 + 0.4 * i)
    pad = reverb(pad * 0.22, 5.0, 0.75, 2500)[:len(t)]
    space = reverb(band(noise(dur), 200, 2000) * 0.02, 6.0, 1.0, 2000)[:len(t)]   # the room itself, ringing faintly
    x = deep + air + reverb(lap, 4.0, 0.6, 2500)[:len(t)] + pad + space
    save("pool_loop", seamless(x, 32, 3), peak=0.55, quality=5)


def pool_drip(v):
    d = 4.5
    if v < 4:      # drips: a damped plink, sometimes two
        def plink(f):
            tt = t_axis(0.25)
            return np.sin(2 * np.pi * f * tt * (1 + 0.6 * np.exp(-tt * 40))) * np.exp(-tt * 28) + \
                band(noise(0.25), 2000, 8000) * np.exp(-tt * 300) * 0.4
        parts = [(0.05, plink(rng.uniform(800, 1500)))]
        if v % 2:
            parts.append((rng.uniform(0.3, 0.9), plink(rng.uniform(900, 1700)) * 0.6))
        save(f"pool_drip{v + 1}", reverb(place(1.2, parts), d, 0.65, 6000), peak=0.5)
    else:          # a slow slosh somewhere in the dark
        dd = 1.6
        tt = t_axis(dd)
        x = band(noise(dd), 150, 1400) * np.sin(np.pi * tt / dd) ** 2 * (0.6 + 0.4 * np.sin(2 * np.pi * 3 * tt))
        save(f"pool_drip{v + 1}", reverb(x, d, 0.6, 3000), peak=0.5)


if __name__ == "__main__":
    level0_loop()
    for v in range(5):
        level0_weird(v)
    pool_loop()
    for v in range(6):
        pool_drip(v)
