#!/usr/bin/env python3
"""Synthesise Momo's sounds as .ogg files (all original, generated from scratch).

Each sound event gets several variants so repeats don't sound identical:

  ambient     a low, wavering, distorted drone with fluorescent-ballast hum and breath
  whisper     breathy, wordless syllables (some reversed)
  laugh       a slow, low, broken laugh
  footstep    a soft thud on carpet with talons clicking
  vanish      a reversed swell that cuts off dead
  stinger     the hunt begins: a sliding, wavering screech over a low boom
  attack      a wet crunch and a snap of teeth
  hurt        a short distorted shriek
  heartbeat   lub-dub
  light_buzz  a dying fluorescent ballast: stuttering buzz and crackle

Needs NumPy and ffmpeg (with libvorbis). Output: mono Ogg Vorbis in
src/main/resources/assets/backrooms/sounds/momo/.

    python3 tools/make_momo_sounds.py
"""
import os
import subprocess
import tempfile
import wave

import numpy as np

SR = 44100
OUT = "src/main/resources/assets/backrooms/sounds/momo/classic"
rng = np.random.default_rng(2077)


# ------------------------------------------------------------------ building blocks

def t_axis(seconds):
    return np.arange(int(seconds * SR)) / SR


def noise(seconds):
    return rng.standard_normal(int(seconds * SR))


def band(x, lo, hi, soft=0.15):
    """Band-pass by masking the spectrum (soft edges, zero phase)."""
    f = np.fft.rfftfreq(len(x), 1 / SR)
    m = np.ones_like(f)
    if lo > 0:
        m *= 1 / (1 + np.exp(-(np.log(f + 1) - np.log(lo)) / soft))
    if hi < SR / 2:
        m *= 1 / (1 + np.exp((np.log(f + 1) - np.log(hi)) / soft))
    return np.fft.irfft(np.fft.rfft(x) * m, len(x))


def formants(x, track, frame=2048, hop=512):
    """Time-varying formant filter. track(t) -> list of (freq, bandwidth, gain)."""
    win = np.hanning(frame)
    out = np.zeros(len(x) + frame)
    norm = np.zeros(len(x) + frame)
    f = np.fft.rfftfreq(frame, 1 / SR)
    xp = np.concatenate([x, np.zeros(frame)])
    for start in range(0, len(x), hop):
        seg = xp[start:start + frame] * win
        mask = np.zeros_like(f)
        for fc, bw, g in track(start / SR):
            mask += g * np.exp(-0.5 * ((f - fc) / bw) ** 2)
        out[start:start + frame] += np.fft.irfft(np.fft.rfft(seg) * mask, frame) * win
        norm[start:start + frame] += win ** 2
    return out[:len(x)] / np.maximum(norm[:len(x)], 1e-3)


def saw(freq_curve):
    """Band-limited-ish sawtooth following a per-sample frequency curve."""
    phase = np.cumsum(freq_curve) / SR
    return 2 * (phase % 1) - 1


def pulse_train(freq_curve):
    """Glottal-like buzz: sharp pulses each period."""
    phase = np.cumsum(freq_curve) / SR
    return np.exp(-((phase % 1) * 18)) * 2 - 0.2


def drive(x, amount):
    return np.tanh(x * amount) / np.tanh(amount)


def crush(x, bits=8, hold=2):
    q = 2 ** (bits - 1)
    y = np.round(x * q) / q
    return np.repeat(y[::hold], hold)[:len(x)]


def env_ad(n, attack, decay_rate):
    t = np.arange(n) / SR
    a = np.clip(t / max(attack, 1e-4), 0, 1)
    return a * np.exp(-np.clip(t - attack, 0, None) * decay_rate)


def fade(x, fin=0.01, fout=0.05):
    n_in, n_out = int(fin * SR), int(fout * SR)
    x = x.copy()
    if n_in:
        x[:n_in] *= np.linspace(0, 1, n_in)
    if n_out:
        x[-n_out:] *= np.linspace(1, 0, n_out)
    return x


def reverb(x, seconds=1.2, wet=0.3, tone=3000):
    x = fade(x, 0, 0.02)                         # no click where the dry signal ends
    ir = noise(seconds) * np.exp(-t_axis(seconds) * 5.5 / seconds)
    ir = band(ir, 80, tone)
    ir /= np.sqrt(np.sum(ir ** 2))
    n = len(x) + len(ir)
    y = np.fft.irfft(np.fft.rfft(x, n) * np.fft.rfft(ir, n), n)
    return np.concatenate([x, np.zeros(len(ir))]) * (1 - wet) + y * wet * 3


def place(total, parts):
    """Mix (start_seconds, signal) parts into one buffer of `total` seconds."""
    out = np.zeros(int(total * SR))
    for start, sig in parts:
        i = int(start * SR)
        j = min(len(out), i + len(sig))
        out[i:j] += sig[:j - i]
    return out


def save(name, x, peak=0.9, quality=4):
    x = x / (np.max(np.abs(x)) + 1e-9) * peak
    x = fade(x, 0.003, 0.02)
    os.makedirs(OUT, exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as tmp:
        path = tmp.name
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes((np.clip(x, -1, 1) * 32767).astype("<i2").tobytes())
    dst = os.path.join(OUT, name + ".ogg")
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", path, "-ac", "1", "-c:a", "libvorbis",
                    "-q:a", str(quality), dst], check=True)
    os.unlink(path)
    print("wrote", dst, f"{os.path.getsize(dst) // 1024} KB")


VOWELS = {   # (F1, F2, F3) in Hz
    "a": (800, 1150, 2900), "e": (530, 1840, 2480), "i": (270, 2290, 3010),
    "o": (500, 900, 2400), "u": (325, 700, 2530), "ae": (660, 1720, 2410),
}


def vowel_track(seq, total, bws=(90, 120, 170), gains=(1.0, 0.7, 0.4)):
    """Formant track gliding through vowels spread over `total` seconds."""
    def track(t):
        p = min(len(seq) - 1.001, t / total * (len(seq) - 1))
        i, a = int(p), p - int(p)
        v0, v1 = VOWELS[seq[i]], VOWELS[seq[i + 1]]
        return [(v0[k] * (1 - a) + v1[k] * a, bws[k], gains[k]) for k in range(3)]
    return track


# ------------------------------------------------------------------ the sounds

def ambient(v):
    dur = 5.5
    t = t_axis(dur)
    base = [49, 55, 43.6][v]
    wobble = 1 + 0.018 * np.sin(2 * np.pi * (0.17 + 0.05 * v) * t) + 0.006 * np.sin(2 * np.pi * 2.3 * t)
    drone = sum(saw(base * m * wobble) * g for m, g in ((1, 1), (1.007, 0.8), (2.013, 0.5), (0.5, 0.6)))
    drone = band(drone, 25, 420)
    hum = sum(np.sin(2 * np.pi * 120 * h * t) / h for h in (1, 2, 3, 5))      # ballast hum
    air = formants(noise(dur), vowel_track(["u", "o", "a", "u"][v:] + ["o", "u"], dur, bws=(140, 200, 260)))
    swell = 0.55 + 0.45 * np.sin(np.pi * t / dur) ** 2 * (0.7 + 0.3 * np.sin(2 * np.pi * 0.4 * t))
    x = (drive(drone * 0.8, 2.5) + hum * 0.06 + air * 0.5) * swell
    x = crush(x, 10, 2) * 0.6 + x * 0.4
    save(f"ambient{v + 1}", fade(reverb(x, 1.6, 0.35, 1500), 0.8, 1.0), peak=0.8)


def whisper(v):
    syllables = 3 + v % 3
    parts, t0 = [], 0.05
    for s in range(syllables):
        d = rng.uniform(0.16, 0.34)
        seq = [rng.choice(list(VOWELS)) for _ in range(3)]
        breath = formants(noise(d), vowel_track(seq, d, bws=(120, 160, 220), gains=(0.9, 1.0, 0.6)))
        breath *= env_ad(len(breath), d * 0.3, 6 / d)
        if rng.random() < 0.6:                                    # an 's' or 'h' before it
            hiss = band(noise(0.09), 3500, 9000) * env_ad(int(0.09 * SR), 0.03, 30) * 0.5
            parts.append((t0, hiss))
            t0 += 0.06
        parts.append((t0, breath))
        t0 += d + rng.uniform(0.02, 0.12)
    x = place(t0 + 0.4, parts)
    if v in (1, 3):
        x = x[::-1]                                               # reversed: wrong, somehow
    save(f"whisper{v + 1}", reverb(x, 0.9, 0.35, 5000), peak=0.7)


def laugh(v):
    parts, t0 = [], 0.0
    beats = 5 + v
    for k in range(beats):
        d = 0.16 + 0.03 * rng.random()
        f0 = (118 - 9 * k + 6 * rng.standard_normal()) * (0.85 if v else 1)
        tt = t_axis(d)
        src = pulse_train(np.full(len(tt), f0) * (1 - 0.15 * tt / d)) * 0.7 + noise(d) * 0.35
        voice = formants(src, vowel_track(["ae", "e", "e"], d)) * env_ad(len(tt), 0.015, 9)
        parts.append((t0, voice))
        t0 += d + 0.05 + 0.02 * k + (0.25 if k == beats // 2 and v == 1 else 0)
    x = place(t0 + 0.3, parts)
    x = band(crush(drive(x * 1.5, 2.2), 9, 3), 60, 4500)     # crushed, but not hissy
    save(f"laugh{v + 1}", reverb(x, 1.4, 0.4, 3500), peak=0.75)


def footstep(v):
    d = 0.42
    tt = t_axis(d)
    thump = np.sin(2 * np.pi * (62 + 8 * v) * tt * (1 - 0.3 * tt)) * np.exp(-tt * 32)
    brush = band(noise(d), 150, 900) * np.exp(-tt * 55) * 0.6
    parts = [(0, thump + brush)]
    for c in range(2 + v % 2):                                    # talons on the floor
        click = band(noise(0.006), 2500, 8000) * env_ad(int(0.006 * SR), 0.0005, 900)
        parts.append((0.012 + 0.018 * c + 0.01 * rng.random(), click * 0.7))
    save(f"footstep{v + 1}", place(d, parts), peak=0.85)


def vanish(v):
    d = 1.3
    tt = t_axis(d)
    swell = band(noise(d), 200, 1800 + 3000 * v) * (tt / d) ** 3
    breath = formants(noise(d), vowel_track(["a", "u"], d)) * (tt / d) ** 2 * 0.8
    x = swell + breath                                            # rising swell...
    x[int(1.12 * SR):] = 0                                        # ...cut off dead
    tail = np.sin(2 * np.pi * 38 * t_axis(0.35)) * np.exp(-t_axis(0.35) * 9) * 0.5
    save(f"vanish{v + 1}", place(d + 0.2, [(0, x), (1.12, tail)]), peak=0.8)


def stinger(v):
    d = 2.8
    tt = t_axis(d)
    glide = np.interp(tt, [0, 0.25, 0.9, 1.6, d], [260, 690, 560, 640, 430]) * (0.9 if v else 1)
    vib = 1 + 0.035 * np.sin(2 * np.pi * 6.8 * tt) + 0.01 * rng.standard_normal(len(tt)).cumsum() / 400
    src = sum(saw(glide * vib * m) for m in (1, 1.012, 0.994)) + noise(d) * 0.4
    voice = formants(src, vowel_track(["a", "ae", "i", "e", "i"] if v == 0 else ["o", "a", "i", "i"], d))
    screech = band(noise(d), 2500, 6000) * np.interp(tt, [0, 0.2, 1.2, d], [0, 0.4, 0.25, 0])
    boom = np.sin(2 * np.pi * 36 * tt) * np.exp(-tt * 3.5) * 1.4
    env = np.interp(tt, [0, 0.08, 2.0, d], [0, 1, 0.75, 0])
    x = drive(voice * env * 1.8, 3) + screech + boom
    save(f"stinger{v + 1}", reverb(x, 2.2, 0.4, 4000), peak=0.95)


def attack(v):
    d = 0.5
    tt = t_axis(d)
    crunch = band(noise(d), 900, 5000) * np.exp(-tt * 38) * (1 + 0.6 * (rng.random(len(tt)) > 0.97))
    thud = np.sin(2 * np.pi * 85 * tt) * np.exp(-tt * 25) * 0.9
    snap = np.zeros(len(tt))
    snap[int(0.004 * SR):int(0.0055 * SR)] = 1                    # teeth meeting
    snap = band(snap, 1500, 12000) * 6
    wet = band(noise(d), 300, 1500) * np.exp(-((tt - 0.06) / 0.05) ** 2) * 0.4
    save(f"attack{v + 1}", drive(crunch + thud + snap + wet, 1.6 + 0.4 * v), peak=0.95)


def hurt(v):
    d = 0.55
    tt = t_axis(d)
    f0 = np.interp(tt, [0, 0.08, d], [480, 720 - 60 * v, 330])
    src = saw(f0) + saw(f0 * 1.01) + noise(d) * 0.5
    x = formants(src, vowel_track(["a", "ae", "a"], d)) * np.interp(tt, [0, 0.03, 0.25, d], [0, 1, 0.6, 0])
    save(f"hurt{v + 1}", reverb(drive(x * 2, 3), 0.8, 0.3), peak=0.9)


def heartbeat(v):
    d = 0.95
    def beat(f, g):
        tt = t_axis(0.3)
        return (np.sin(2 * np.pi * f * tt) * np.exp(-tt * 16) + band(noise(0.3), 40, 160) * np.exp(-tt * 40) * 0.4) * g
    x = place(d, [(0.02, beat(48 + 4 * v, 1.0)), (0.30, beat(42 + 4 * v, 0.7))])
    save(f"heartbeat{v + 1}", band(x, 20, 220), peak=0.95)


def light_buzz(v):
    d = 1.0
    tt = t_axis(d)
    buzz = drive(np.sin(2 * np.pi * 120 * tt) + 0.5 * np.sin(2 * np.pi * 240 * tt), 4) + band(noise(d), 2000, 7000) * 0.15
    gate = np.zeros(len(tt))
    i = 0
    while i < len(tt):                                            # stuttering on/off
        seg = int(rng.uniform(0.02, 0.09) * SR)
        gate[i:i + seg] = 1 if rng.random() < 0.6 else 0
        i += seg
    gate = np.convolve(gate, np.ones(80) / 80, "same")
    pops = np.zeros(len(tt))
    for p in rng.integers(0, len(tt), 10 + 4 * v):
        pops[p:p + 40] += rng.uniform(-1, 1)
    save(f"light_buzz{v + 1}", band(buzz * gate * 0.5, 60, 7000) + band(pops, 1000, 7000) * 2, peak=0.8)


if __name__ == "__main__":
    for fn, n in ((ambient, 3), (whisper, 4), (laugh, 2), (footstep, 4), (vanish, 2), (stinger, 2),
                  (attack, 3), (hurt, 3), (heartbeat, 2), (light_buzz, 3)):
        for v in range(n):
            fn(v)
