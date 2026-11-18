#!/usr/bin/env python3
"""Give each kind of Bacteria its own, slightly different voice.

Starts from The Bacteria's own sounds (run tools/make_bacteria.py first) and reworks
each one per kind:

  skitterer  higher and quicker, with extra dry clicking
  hulk       deeper and slower, with a heavy sub-bass weight and more grit
  shade      muffled and breathy, as if heard through a wall, with a longer tail
  blight     wet and gurgling: a bubbling flutter and sloshing underneath

Output: src/main/resources/assets/backrooms/sounds/bacteria/<kind>/*.ogg
Requires NumPy and ffmpeg.

    python3 tools/make_bacteria_variant_sounds.py
"""
import glob
import os
import subprocess

import numpy as np

import make_momo_sounds as snd

SRC = "src/main/resources/assets/backrooms/sounds/bacteria"
SR = snd.SR
rng = np.random.default_rng(909)


def load(path):
    raw = subprocess.run(["ffmpeg", "-loglevel", "error", "-i", path, "-f", "f32le", "-ac", "1", "-ar", str(SR), "-"],
                         check=True, capture_output=True).stdout
    return np.frombuffer(raw, np.float32).astype(float)


def repitch(x, factor):
    """Speed up (factor > 1, higher) or slow down (< 1, lower) by resampling."""
    n = int(len(x) / factor)
    return np.interp(np.arange(n) * factor, np.arange(len(x)), x)


def envelope(x, ms=15):
    k = max(1, int(SR * ms / 1000))
    return np.convolve(np.abs(x), np.ones(k) / k, "same")


def clicks(n, rate):
    out = np.zeros(n)
    t = 0
    while t < n - 200:
        c = snd.band(snd.noise(0.004), 2500, 9000) * np.exp(-np.arange(int(0.004 * SR)) / 25) * rng.uniform(0.3, 1)
        out[t:t + len(c)] += c
        t += int(rng.exponential(SR / rate)) + 1
    return out


def skitterer(x, kind):
    y = repitch(x, 1.3)
    env = envelope(y)
    y = y + clicks(len(y), 70) * env / (env.max() + 1e-9) * 0.5
    return y


def hulk(x, kind):
    y = repitch(x, 0.72)
    env = envelope(y, 30)
    t = np.arange(len(y)) / SR
    sub = np.sin(2 * np.pi * (38 if kind != "step" else 30) * t) * env / (env.max() + 1e-9)
    y = snd.drive(y * 1.6, 2.5) + sub * (0.9 if kind in ("step", "attack", "death") else 0.45)
    return y


def shade(x, kind):
    y = repitch(x, 0.92)
    y = snd.band(y, 60, 2200)                                         # muffled
    env = envelope(y, 25)
    breath = snd.band(np.random.default_rng(len(y)).normal(0, 1, len(y)), 400, 5000) * env / (env.max() + 1e-9)
    y = y * 0.7 + breath * 0.45
    return snd.reverb(y, 2.2, 0.5, 2000)


def blight(x, kind):
    y = repitch(x, 0.96)
    t = np.arange(len(y)) / SR
    flutter = 1 - 0.45 * (0.5 + 0.5 * np.sin(2 * np.pi * (19 + 6 * np.sin(2 * np.pi * 0.7 * t)) * t))
    env = envelope(y, 25)
    slosh = snd.band(np.random.default_rng(len(y) + 1).normal(0, 1, len(y)), 120, 900) * env / (env.max() + 1e-9)
    bubbles = np.zeros(len(y))
    for start in rng.uniform(0, max(0.01, len(y) / SR - 0.06), max(2, int(len(y) / SR * 9))):
        bt = np.arange(int(0.05 * SR)) / SR
        b = np.sin(2 * np.pi * rng.uniform(300, 900) * bt * (1 + 3 * bt)) * np.exp(-bt * 70)
        i = int(start * SR)
        bubbles[i:i + len(b)] += b[:len(bubbles) - i]
    return y * flutter + slosh * 0.35 + bubbles * env / (env.max() + 1e-9) * 0.4


KINDS = {"skitterer": skitterer, "hulk": hulk, "shade": shade, "blight": blight}

if __name__ == "__main__":
    files = sorted(glob.glob(os.path.join(SRC, "*.ogg")))
    for name, fn in KINDS.items():
        snd.OUT = os.path.join(SRC, name)
        for f in files:
            base = os.path.basename(f)[:-4]
            kind = base.rstrip("0123456789")
            snd.save(base, fn(load(f), kind), peak=0.9)
