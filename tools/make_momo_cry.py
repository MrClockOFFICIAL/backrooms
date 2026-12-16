#!/usr/bin/env python3
"""Momo's cry: a long, wavering, half-human wail that breaks into sobbing gasps, through a little distortion and a big
concrete reverb (heard far off in the Collective, or close when you strike one of her pictures). Four variations.

    python3 tools/make_momo_cry.py
"""
import subprocess
import numpy as np

SR = 44100
OUT = "src/main/resources/assets/backrooms/sounds/momo/classic/"


def formant(x, f, bw):
    """A resonant band (two-pole) at f Hz."""
    r = np.exp(-np.pi * bw / SR)
    f = np.broadcast_to(np.asarray(f, float), x.shape)
    a1s = -2 * r * np.cos(2 * np.pi * f / SR)
    a2 = r * r
    y = np.zeros_like(x)
    y1 = y2 = 0.0
    g = 1 - r
    for i in range(len(x)):
        v = g * x[i] - a1s[i] * y1 - a2 * y2
        y2, y1 = y1, v
        y[i] = v
    return y


def cry(seed, dur):
    rng = np.random.default_rng(seed)
    n = int(SR * dur)
    t = np.arange(n) / SR
    # the voice: a high wail sliding down, a slow wobble and a nervous tremble, breaking near the end
    f0 = 560 + 120 * rng.random() - 260 * (t / dur) ** 1.6
    f0 *= 1 + 0.025 * np.sin(2 * np.pi * 5.5 * t) + 0.012 * np.sin(2 * np.pi * 13 * t + rng.random() * 6)
    breaks = np.cumsum(rng.normal(0, 0.0008, n))
    f0 *= 1 + np.clip(breaks, -0.08, 0.08)
    ph = 2 * np.pi * np.cumsum(f0) / SR
    src = sum(np.sin(k * ph) / k ** 1.1 for k in range(1, 18))                    # a buzzy, throaty source
    src += rng.normal(0, 0.35, n)                                                 # breath
    # vowels: "aah" opening to "ooh", like crying out
    v = formant(src, 900 - 450 * t / dur, 120) * 1.0 + formant(src, 1300 - 500 * t / dur, 150) * 0.7 + formant(src, 2800, 300) * 0.25
    # the envelope: in, a long held wail, sobbing gasps at the end
    env = np.minimum(1, t / 0.25) * np.minimum(1, (dur - t) / 0.6)
    sob = 1 - 0.75 * (t > dur * 0.62) * (0.5 + 0.5 * np.sign(np.sin(2 * np.pi * (3.2 + rng.random()) * t)))
    x = v * env * sob
    # a gasp of breath in, before
    gasp = rng.normal(0, 1, int(SR * 0.35)) * np.hanning(int(SR * 0.35)) * 0.25
    x = np.concatenate([formant(gasp, 2200, 900), x])
    x = np.tanh(x / (np.abs(x).max() + 1e-9) * 2.5)                               # a little distortion
    # concrete: a long dark reverb
    ir_n = int(SR * 2.8)
    ir = rng.normal(0, 1, ir_n) * np.exp(-np.arange(ir_n) / SR * 2.2)
    ir = formant(ir, 700, 1500)
    wet = np.convolve(x, ir)[: len(x) + ir_n]
    wet = np.pad(wet, (0, len(x) + ir_n - len(wet)))
    dry = np.concatenate([x, np.zeros(ir_n)])
    y = 0.55 * dry + 0.45 * wet / (np.abs(wet).max() + 1e-9)
    return y / (np.abs(y).max() + 1e-9) * 0.9


for k, (seed, dur) in enumerate([(11, 3.4), (23, 4.2), (37, 2.8), (51, 3.8)], 1):
    y = cry(seed, dur)
    pcm = (y * 32767).astype(np.int16).tobytes()
    subprocess.run(["ffmpeg", "-hide_banner", "-loglevel", "error", "-y", "-f", "s16le", "-ar", str(SR), "-ac", "1", "-i", "-",
                    "-c:a", "libvorbis", "-q:a", "4", OUT + f"cry{k}.ogg"], input=pcm, check=True)
    print("cry", k, round(len(y) / SR, 1), "s")
