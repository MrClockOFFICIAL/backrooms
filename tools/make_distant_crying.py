#!/usr/bin/env python3
"""Distant crying, for the Collective and Momo's pictures: someone crying somewhere far off in the building, behind walls and
round corners, as if a microphone had caught it by accident and the tape has since gone bad. Six recordings:

  1. quiet, distant sobbing                       4. someone trying not to be heard
  2. crying quietly between breaths               5. harder crying that slowly quiets
  3. broken whimpering, now and then              6. so faint it's almost part of the room tone

Built from a voice (glottal pulses with jitter, shimmer and a tremble, breath noise, vowel formants), breaths (shaky,
hitching inhales; broken exhales; sniffs) and silences, all at irregular times; then through distance (high end gone, walls,
a long corridor's reverb, sometimes a corner) and corruption (tape wow and flutter, dropouts, a few stutters, hiss).

    python3 tools/make_distant_crying.py
"""
import json
import subprocess

import numpy as np

SR = 44100
R = "src/main/resources/assets/backrooms/"
OUT = R + "sounds/ambient/crying/"


# ------------------------------------------------------------------ filters (frequency domain: every event is short)

def shape(x, gains):
    """Filters x by a magnitude response given as a function of frequency (Hz)."""
    n = len(x)
    m = 1 << int(np.ceil(np.log2(max(n, 2))))
    X = np.fft.rfft(x, m)
    f = np.fft.rfftfreq(m, 1 / SR)
    return np.fft.irfft(X * gains(f), m)[:n]


def peaks(fs, bws, amps):
    return lambda f: sum(a / (1 + ((f - fc) / (bw / 2)) ** 2) for fc, bw, a in zip(fs, bws, amps))


def lowpass(c, order=4):
    return lambda f: 1 / np.sqrt(1 + (f / c) ** (2 * order))


def highpass(c, order=2):
    return lambda f: 1 / np.sqrt(1 + (c / np.maximum(f, 1)) ** (2 * order))


def band(lo, hi):
    return lambda f: highpass(lo)(f) * lowpass(hi, 2)(f)


VOWELS = {                                   # formants (Hz) of a crying voice: open "ah", "uh", "ih", a closed nasal "mm"
    "ah": ([780, 1250, 2600], [130, 150, 260], [1.0, 0.55, 0.22]),
    "uh": ([560, 1100, 2450], [110, 140, 250], [1.0, 0.45, 0.18]),
    "ih": ([430, 1900, 2700], [90, 170, 260], [1.0, 0.35, 0.22]),
    "mm": ([260, 1250, 2400], [80, 300, 400], [1.0, 0.12, 0.06]),
}


# ------------------------------------------------------------------ the sounds a person makes

class Voice:
    def __init__(self, rng, base):
        self.rng, self.base = rng, base       # base: the speaking pitch this person sits around (Hz)

    def smooth_noise(self, n, rate, amount):
        k = max(2, int(n / SR * rate) + 2)
        pts = self.rng.normal(0, amount, k)
        return np.interp(np.arange(n), np.linspace(0, n, k), pts)

    def voiced(self, dur, f0a, f0b, vowel="uh", breathy=0.35, tremble=0.04, crack=False):
        """One voiced sound: a sob, a whimper, a held wail. Pitch glides f0a -> f0b, with jitter and a shaky tremble."""
        rng = self.rng
        n = int(dur * SR)
        t = np.arange(n) / SR
        f0 = np.interp(t, [0, dur], [f0a, f0b]) * (1 + self.smooth_noise(n, 30, 0.012))           # jitter
        f0 *= 1 + tremble * np.sin(2 * np.pi * (5 + rng.random() * 3) * t + rng.random() * 6) * self.smooth_noise(n, 3, 1)
        if crack:                                                                             # the voice breaks
            at = rng.uniform(0.3, 0.7) * dur
            f0 *= np.where(t > at, 1.35 + rng.random() * 0.3, 1.0)
        ph = np.cumsum(f0) / SR
        src = np.zeros(n)
        for k in range(1, 40):
            amp = k ** -1.4 * (k * f0 < 5000)
            src += amp * np.sin(2 * np.pi * k * ph + k * 0.3)
        src *= 1 + self.smooth_noise(n, 40, 0.12)                                            # shimmer
        pulse = (0.5 + 0.5 * np.cos(2 * np.pi * ph)) ** 6                                    # breath on each glottal pulse
        noise = rng.normal(0, 1, n) * (0.3 + pulse)
        x = (1 - breathy) * src / 3 + breathy * noise * 0.6
        fs, bws, amps = VOWELS[vowel]
        fs = [f * (1 + rng.normal(0, 0.04)) for f in fs]
        x = shape(x, peaks(fs, bws, amps))
        a, r = min(0.06, dur / 4), min(0.18, dur / 2.5)
        env = np.minimum(1, t / a) * np.minimum(1, (dur - t) / r) * (0.8 + self.smooth_noise(n, 8, 0.15))
        return x * np.clip(env, 0, None) * 2.2

    def breath(self, dur, inhale=True, shaky=0, level=1.0):
        """A breath in (higher, sharper) or out (lower, softer); a shaky one catches 2-5 times on the way."""
        rng = self.rng
        n = int(dur * SR)
        t = np.arange(n) / SR
        x = rng.normal(0, 1, n)
        x = shape(x, band(900, 4200) if inhale else band(300, 2200))
        x = shape(x, peaks([1500 if inhale else 700, 2600], [1400, 1600], [1, 0.5]))
        env = np.sin(np.pi * np.clip(t / dur, 0, 1)) ** (0.7 if inhale else 1.2)
        if shaky:                                                                             # hitching: catches and starts
            catches = np.sort(rng.uniform(0.1, 0.9, shaky)) * dur
            gate = np.ones(n)
            for c in catches:
                w = rng.uniform(0.025, 0.06)
                gate *= 1 - 0.85 * np.exp(-((t - c) / w) ** 2)
            env *= gate
        env *= 1 + self.smooth_noise(n, 12, 0.2)
        return x * env * level * 0.28

    def sniff(self):
        n = int(self.rng.uniform(0.09, 0.16) * SR)
        x = shape(self.rng.normal(0, 1, n), band(2000, 6000))
        return x * np.sin(np.pi * np.arange(n) / n) ** 0.5 * 0.35


# ------------------------------------------------------------------ putting a recording together

class Take:
    def __init__(self, seed, length):
        self.rng = np.random.default_rng(seed)
        self.v = Voice(self.rng, self.rng.uniform(220, 300))
        self.buf = np.zeros(int(length * SR))
        self.t = self.rng.uniform(0.6, 1.4)

    def put(self, x, gain=1.0, gap=(0.03, 0.12)):
        i = int(self.t * SR)
        if i >= len(self.buf): return
        j = min(len(self.buf), i + len(x))
        self.buf[i:j] += x[: j - i] * gain
        self.t += len(x) / SR + self.rng.uniform(*gap)

    def rest(self, lo, hi):
        self.t += self.rng.uniform(lo, hi)

    def sob_cluster(self, gain=1.0, n=None, pitch=1.0):
        """A shaky breath in, then a few broken sobs ("uh-uh-uh"), each a little lower; then a long breath out."""
        v, r = self.v, self.rng
        self.put(v.breath(r.uniform(0.35, 0.7), True, shaky=r.integers(2, 5)), gain * 0.9, (0.02, 0.08))
        f = v.base * pitch * r.uniform(1.05, 1.35)
        for k in range(n or r.integers(2, 5)):
            d = r.uniform(0.11, 0.26)
            self.put(v.voiced(d, f, f * r.uniform(0.82, 0.95), r.choice(["uh", "ah", "ih"]), breathy=r.uniform(0.3, 0.55),
                              crack=r.random() < 0.15), gain * r.uniform(0.7, 1.0), (0.05, 0.22))
            f *= r.uniform(0.9, 1.0)
        if r.random() < 0.6:                                                                    # a broken, voiced breath out
            d = r.uniform(0.5, 1.1)
            self.put(v.voiced(d, f * 0.95, f * 0.7, "uh", breathy=0.7, tremble=0.07) * 0.6 + v.breath(d, False, level=0.7),
                     gain * 0.8, (0.2, 0.6))
        else:
            self.put(v.breath(r.uniform(0.5, 1.0), False, shaky=r.integers(0, 3)), gain * 0.8, (0.2, 0.6))

    def whimper(self, gain=1.0):
        v, r = self.v, self.rng
        f = v.base * r.uniform(1.5, 2.1)
        self.put(v.voiced(r.uniform(0.25, 0.6), f, f * r.uniform(0.7, 0.88), r.choice(["mm", "ih", "uh"]), breathy=0.3,
                          tremble=0.06, crack=r.random() < 0.3), gain, (0.1, 0.4))

    def wail(self, gain=1.0):
        v, r = self.v, self.rng
        self.put(v.breath(r.uniform(0.4, 0.6), True, shaky=r.integers(1, 3)), gain * 0.8, (0.02, 0.06))
        f = v.base * r.uniform(1.4, 1.8)
        self.put(v.voiced(r.uniform(0.9, 1.6), f, f * 0.72, r.choice(["ah", "uh"]), breathy=0.35, tremble=0.08, crack=r.random() < 0.4),
                 gain, (0.1, 0.3))

    def stifled(self, gain=1.0):
        """Crying held in: a closed-mouth "mm" that's cut off, a held breath, a breath let out slowly."""
        v, r = self.v, self.rng
        for _ in range(r.integers(1, 4)):
            f = v.base * r.uniform(1.0, 1.4)
            x = v.voiced(r.uniform(0.15, 0.35), f, f * 0.9, "mm", breathy=0.45, tremble=0.05)
            x[int(len(x) * r.uniform(0.6, 0.9)):] *= 0.05                                  # clamped off
            self.put(x, gain * 0.7, (0.15, 0.5))
        self.rest(0.6, 1.8)                                                                     # holding it
        self.put(v.breath(r.uniform(0.8, 1.4), False, shaky=r.integers(2, 6), level=0.8), gain * 0.7, (0.3, 1.0))

    def sniff(self, gain=1.0):
        self.put(self.v.sniff(), gain, (0.2, 0.7))


# ------------------------------------------------------------------ distance, the building, and a tape gone bad

def ir(rng, rt60, corridor):
    """A long concrete corridor: flutter echoes between its walls, then a dark diffuse tail."""
    n = int(SR * rt60 * 1.1)
    t = np.arange(n) / SR
    h = rng.normal(0, 1, n) * np.exp(-6.9 * t / rt60)
    h = shape(h, lowpass(1800, 2))
    for k in range(1, 12):                                                                     # flutter between the walls
        i = int(k * corridor * SR)
        if i < n: h[i] += 3.0 * 0.62 ** k
    h[: int(0.012 * SR)] = 0                                                                    # pre-delay
    return h / np.sqrt(np.sum(h ** 2))


def convolve(x, h):
    n = len(x) + len(h)
    m = 1 << int(np.ceil(np.log2(n)))
    return np.fft.irfft(np.fft.rfft(x, m) * np.fft.rfft(h, m), m)[:n]


def distance(x, rng, cutoff, wet, rt60, corner=False):
    dry = shape(x, lambda f: lowpass(cutoff, 3)(f) * highpass(140)(f))              # walls take the top and bottom off
    if corner:                                                                         # round a corner: only what bounces
        dry = shape(dry, lambda f: 0.4 + 0.6 * peaks([450, 1100], [500, 700], [1, 0.6])(f))
        dry = 0.5 * dry + 0.5 * np.concatenate([np.zeros(int(0.023 * SR)), dry[: -int(0.023 * SR)]])
    tail = convolve(dry, ir(rng, rt60, rng.uniform(0.045, 0.09)))
    out = np.zeros(len(tail))
    out[: len(dry)] += (1 - wet) * dry
    out += wet * tail * 2.2
    return out


def corrupt(x, rng, amount):
    n = len(x)
    t = np.arange(n) / SR
    # tape wow and flutter: the playback speed drifts
    wob = 0.0025 * amount * np.sin(2 * np.pi * 0.6 * t + rng.random() * 6) + 0.0009 * amount * np.sin(2 * np.pi * 7.3 * t)
    pos = np.clip(np.cumsum(1 + wob) - 1, 0, n - 1)
    x = np.interp(pos, np.arange(n), x)
    # stutters: a few tiny moments repeat
    for _ in range(rng.integers(1, 2 + int(3 * amount))):
        i = rng.integers(int(0.5 * SR), max(int(0.6 * SR), n - int(SR)))
        w = int(rng.uniform(0.03, 0.09) * SR)
        reps = rng.integers(2, 4)
        seg = x[i:i + w].copy()
        for k in range(1, reps):
            j = i + k * w
            if j + w < n: x[j:j + w] = seg * (0.85 ** k)
    # dropouts: the signal falls away, briefly
    env = np.ones(n)
    for _ in range(rng.integers(1, 2 + int(4 * amount))):
        c, w = rng.uniform(0.5, n / SR - 0.5), rng.uniform(0.04, 0.2)
        env *= 1 - rng.uniform(0.6, 0.95) * np.exp(-((t - c) / w) ** 6)
    x *= env
    # a coarse moment or two: sample-and-hold, as if the recording was damaged
    for _ in range(rng.integers(0, 1 + int(2 * amount))):
        i = rng.integers(int(0.5 * SR), max(int(0.6 * SR), n - int(SR)))
        w = int(rng.uniform(0.08, 0.25) * SR)
        step = rng.integers(4, 9)
        seg = x[i:i + w]
        x[i:i + w] = np.repeat(seg[::step], step)[: len(seg)]
    # hiss, and a soft saturation
    hiss = shape(rng.normal(0, 1, n), band(1500, 7000)) * 0.004 * (0.6 + amount)
    return np.tanh((x + hiss) * 1.4) / 1.4


def finish(name, x, rng, cutoff, wet, rt60, corner, corrupt_amount, level):
    nz = np.nonzero(np.abs(x) > 1e-4 * np.abs(x).max())[0]
    x = x[: nz[-1] + int(0.3 * SR)] if len(nz) else x                                 # (no long empty tail)
    y = distance(x, rng, cutoff, wet, rt60, corner)
    y = corrupt(y, rng, corrupt_amount)
    fade = int(0.25 * SR)
    y[-fade:] *= np.linspace(1, 0, fade)
    y = y / (np.abs(y).max() + 1e-9) * level
    pcm = (y * 32767).astype(np.int16).tobytes()
    subprocess.run(["ffmpeg", "-hide_banner", "-loglevel", "error", "-y", "-f", "s16le", "-ar", str(SR), "-ac", "1", "-i", "-",
                    "-c:a", "libvorbis", "-q:a", "4", OUT + name + ".ogg"], input=pcm, check=True)
    print(f"{name}: {len(y) / SR:.1f} s")


# ------------------------------------------------------------------ the six recordings

import os
os.makedirs(OUT, exist_ok=True)

# 1. quiet, distant sobbing
k = Take(101, 15)
while k.t < 12:
    k.sob_cluster(k.rng.uniform(0.6, 1.0))
    if k.rng.random() < 0.4: k.sniff(0.5)
    k.rest(0.8, 2.6)
finish("distant_sobbing", k.buf, k.rng, 1500, 0.55, 2.2, False, 0.5, 0.8)

# 2. someone crying quietly between breaths
k = Take(202, 17)
while k.t < 14:
    v, r = k.v, k.rng
    k.put(v.breath(r.uniform(0.7, 1.2), True, shaky=r.integers(1, 4)), 0.9, (0.1, 0.3))
    if r.random() < 0.7:
        d = r.uniform(0.6, 1.3)
        k.put(v.voiced(d, v.base * 1.15, v.base * 0.85, "uh", breathy=0.65, tremble=0.08) * 0.7 + v.breath(d, False), 0.8, (0.3, 0.9))
    else:
        k.put(v.breath(r.uniform(0.8, 1.4), False, shaky=r.integers(1, 4)), 0.8, (0.3, 0.9))
    if r.random() < 0.35: k.sniff(0.5)
    k.rest(0.4, 1.6)
finish("crying_between_breaths", k.buf, k.rng, 1700, 0.5, 1.9, True, 0.45, 0.75)

# 3. broken whimpering, now and then
k = Take(303, 16)
while k.t < 13:
    k.whimper(k.rng.uniform(0.6, 1.0))
    if k.rng.random() < 0.5: k.whimper(k.rng.uniform(0.4, 0.8))
    k.put(k.v.breath(k.rng.uniform(0.4, 0.9), True, shaky=k.rng.integers(1, 3)), 0.6, (0.3, 1.0))
    k.rest(1.2, 3.2)
finish("broken_whimpering", k.buf, k.rng, 1900, 0.5, 2.0, False, 0.6, 0.75)

# 4. someone trying not to be heard
k = Take(404, 16)
while k.t < 13:
    k.stifled(k.rng.uniform(0.6, 0.9))
    if k.rng.random() < 0.5: k.sniff(0.4)
    k.rest(1.0, 2.5)
finish("stifled_crying", k.buf, k.rng, 1300, 0.45, 1.7, True, 0.4, 0.65)

# 5. harder crying that slowly quiets
k = Take(505, 22)
while k.t < 19:
    p = k.t / 19                                                                                 # how far through: it dies down
    g = 1.0 - 0.75 * p
    if p < 0.35 and k.rng.random() < 0.5: k.wail(g)
    k.sob_cluster(g, n=int(k.rng.integers(3, 6) * (1 - p * 0.6)) or 1, pitch=1.15 - 0.2 * p)
    k.rest(0.2 + 2.0 * p, 0.8 + 2.6 * p)
    if p > 0.5 and k.rng.random() < 0.5: k.sniff(0.5 * g + 0.2)
finish("crying_dying_down", k.buf, k.rng, 1700, 0.5, 2.4, False, 0.55, 0.85)

# 6. so faint it's almost the room tone
k = Take(606, 14)
while k.t < 11:
    k.sob_cluster(k.rng.uniform(0.4, 0.8), n=int(k.rng.integers(1, 3)))
    k.rest(1.5, 3.5)
x = k.buf
finish("barely_there", x, k.rng, 900, 0.7, 2.8, True, 0.8, 0.35)

# ------------------------------------------------------------------ the sound events
NAMES = ["distant_sobbing", "crying_between_breaths", "broken_whimpering", "stifled_crying", "crying_dying_down", "barely_there"]
sounds = json.load(open(R + "sounds.json"))
lang = json.load(open(R + "lang/en_us.json"))
for nm in NAMES:
    key = f"ambient.backrooms.crying.{nm}"
    sounds[key] = {"subtitle": "subtitles.backrooms.crying",
                   "sounds": [{"name": f"backrooms:ambient/crying/{nm}", "attenuation_distance": 96, "stream": True}]}
lang["subtitles.backrooms.crying"] = "Someone is crying, far away"
json.dump(sounds, open(R + "sounds.json", "w"), indent=1)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1)
print("sound events:", len(NAMES))
