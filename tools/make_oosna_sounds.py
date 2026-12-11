#!/usr/bin/env python3
"""Oosna's sounds, built the way a body makes sound rather than as tones and filtered hiss.

    python3 tools/make_oosna_sounds.py

* His voice is a source-filter voice: a glottal flow pulse train (open/closed phases, jitter, shimmer, creak, aspiration noise in the open
  phase) pushed through a time-varying vocal tract (formants that glide between vowels, a nasal murmur, a spectral tilt), then through a
  mouth and chest. Breath is turbulence noise shaped by the same tract, with a flow envelope and the slow flutter of real breathing.
* Everything wet is bubbles: each bubble is a Minnaert resonance (a sine at 3.26/r Hz that chirps up and dies in a few milliseconds),
  scattered by the dozen with random radii, over a squelch of band-limited noise.
* Friction (tentacle on the floor, body on cement, iron bars) is stick-slip: a train of tiny irregular impulses excites a few resonant
  modes, rather than a steady noise or a sliding tone.
* The lash is a whip of air: band-limited noise whose band sweeps up and back down as the tentacle passes, with a faint low thwip.

Nothing here is a plain sine hum or a bare noise burst. NONE OF IT HAS BEEN HEARD by whoever wrote it: the sandbox has no audio device.
It was checked only by spectrum (see the printout at the end). Writes sounds/entity/oosna/*.ogg (several variants per event, so a repeat is
never the same), registers entity.backrooms.oosna.* in sounds.json and the subtitles in lang/en_us.json.
"""
import json
import os
import subprocess
import tempfile
import wave

import numpy as np

R = "src/main/resources/assets/backrooms/"
OUT = R + "sounds/entity/oosna/"
SR = 44100
rng = np.random.default_rng(1221)


# ------------------------------------------------------------------ building blocks

def t_(sec):
    return np.arange(int(sec * SR)) / SR


def noise(sec):
    return rng.standard_normal(int(sec * SR))


def smooth_noise(n, hz):
    """Slow random wander (a low-passed noise) scaled to about +-1, `hz` is how fast it moves."""
    k = max(2, int(SR / hz))
    x = np.convolve(rng.standard_normal(n + 2 * k), np.hanning(2 * k) / np.hanning(2 * k).sum(), "same")[k:k + n]
    return x / (np.std(x) + 1e-9) * 0.6


def mask_filter(x, gains):
    """Zero-phase filter by a spectral gain curve gains(f)."""
    f = np.fft.rfftfreq(len(x), 1 / SR)
    return np.fft.irfft(np.fft.rfft(x) * gains(f), len(x))


def band(x, lo, hi, order=2):
    def g(f):
        m = np.ones_like(f)
        if lo > 0:
            m = m / (1 + (lo / np.maximum(f, 1)) ** (2 * order))
        if hi < SR / 2:
            m = m / (1 + (f / hi) ** (2 * order))
        return m
    return mask_filter(x, g)


def lp(x, hz, order=2):
    return band(x, 0, hz, order)


def vocal_tract(x, track, frame=4096, hop=1024, floor=0.04, tilt=2800.0):
    """Time-varying formant filter. track(t) -> [(freq, bandwidth, gain), ...]. A floor and a spectral tilt keep the low harmonics and
    the high air that real mouths radiate, so it does not sound like three bare peaks."""
    win = np.hanning(frame)
    out = np.zeros(len(x) + frame)
    norm = np.zeros(len(x) + frame)
    f = np.fft.rfftfreq(frame, 1 / SR)
    xp = np.concatenate([x, np.zeros(frame)])
    base = floor + 0.0 * f
    tl = 1.0 / (1.0 + (f / tilt) ** 2)
    for st in range(0, len(x), hop):
        seg = xp[st:st + frame] * win
        m = base.copy()
        for fc, bw, g in track(st / SR):
            m += g * np.exp(-0.5 * ((f - fc) / bw) ** 2)
        out[st:st + frame] += np.fft.irfft(np.fft.rfft(seg) * m * tl, frame) * win
        norm[st:st + frame] += win ** 2
    return out[:len(x)] / np.maximum(norm[:len(x)], 1e-3)


VOW = {  # F1 F2 F3 for a big man's tract (a little lower than the textbook averages)
    "a": (700, 1080, 2500), "o": (440, 800, 2350), "u": (320, 680, 2300), "e": (480, 1700, 2350),
    "ae": (620, 1500, 2400), "m": (260, 1050, 2200), "uh": (540, 1150, 2450),
}


def glide(seq, total, bw=(80, 110, 160), gain=(1.0, 0.55, 0.28)):
    def track(t):
        p = min(len(seq) - 1.0001, max(0.0, t / total * (len(seq) - 1)))
        i, a = int(p), p - int(p)
        v0, v1 = VOW[seq[i]], VOW[seq[i + 1]]
        return [(v0[k] * (1 - a) + v1[k] * a, bw[k], gain[k]) for k in range(3)]
    return track


def glottal(f0, oq=0.6, jitter=0.012, shimmer=0.08, creak=0.0, breath=0.12, tens=0.0):
    """Glottal flow derivative with a per-sample f0 curve. oq: open quotient (smaller = pressed, brighter). creak: 0..1 irregular
    alternate pulses (vocal fry). breath: aspiration noise, loudest while the folds are open."""
    n = len(f0)
    jit = 1 + jitter * smooth_noise(n, 60) + 0.004 * rng.standard_normal(n)
    phase_inc = f0 * jit / SR
    ph = np.cumsum(phase_inc)
    cyc = np.floor(ph).astype(int)
    p = ph - cyc
    amp = 1 + shimmer * rng.standard_normal(cyc.max() + 2)
    if creak > 0:
        alt = np.where(np.arange(cyc.max() + 2) % 2 == 0, 1.0, 1.0 - 0.55 * creak)
        amp = amp * alt * (1 - creak * 0.5 * rng.random(cyc.max() + 2))
    a = amp[cyc]
    tp, tn = 0.62 * oq, 0.38 * oq
    flow = np.where(p < tp, 0.5 * (1 - np.cos(np.pi * p / tp)), np.where(p < tp + tn, np.cos(0.5 * np.pi * (p - tp) / tn), 0.0)) * a
    src = np.gradient(flow) * SR / 60.0
    asp = rng.standard_normal(n) * breath * (0.25 + flow)
    return src + asp * (1 + tens)


def curve(points, n):
    """Piecewise-linear per-sample curve through (time_fraction, value) points."""
    xs, ys = zip(*points)
    return np.interp(np.linspace(0, 1, n), xs, ys)


def env(n, pts):
    return np.interp(np.linspace(0, 1, n), [p[0] for p in pts], [p[1] for p in pts])


def breath_noise(n, flow, lo=250, hi=3200, tract=None):
    """Turbulence: noise whose loudness follows the airflow, with the flutter of real breath, shaped by the nose or mouth."""
    x = rng.standard_normal(n) * flow * (1 + 0.35 * smooth_noise(n, 9))
    x = band(x, lo, hi)
    return vocal_tract(x, tract) if tract else x


def bubble(f_hz, dur, chirp=0.35, decay=None):
    """One Minnaert bubble: a damped sine that rises in pitch as it rings down."""
    n = int(dur * SR)
    t = np.arange(n) / SR
    d = decay if decay else dur / 4.5
    f = f_hz * (1 + chirp * (1 - np.exp(-t / (d * 1.5))))
    return np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t / d) * (1 - np.exp(-t / 0.0004))


def bubbles(total, count, lo=600, hi=3500, start=0.0, spread=None, level=1.0, skew=2.0):
    """Scatter bubbles over a span: more at the start (pow skew), radii random (small ones are rarer and quieter)."""
    out = np.zeros(int((total + 0.2) * SR))
    spread = spread if spread else total
    for _ in range(count):
        t0 = start + spread * rng.random() ** skew
        f = np.exp(rng.uniform(np.log(lo), np.log(hi)))
        d = rng.uniform(0.004, 0.02) * (900 / f) ** 0.5
        b = bubble(f, d * 5, chirp=rng.uniform(0.15, 0.5), decay=d) * rng.uniform(0.2, 1.0) * (f / hi) ** 0.3
        i = int(t0 * SR)
        j = min(len(out), i + len(b))
        if i < len(out):
            out[i:j] += b[:j - i] * level
    return out[:int(total * SR)]


def ring(f, decay, dur=None, amp=1.0):
    dur = dur or decay * 7
    t = np.arange(int(dur * SR)) / SR
    return np.sin(2 * np.pi * f * t + rng.uniform(0, 6.28)) * np.exp(-t / decay) * amp


def stick_slip(n, rate, modes, level=1.0, irregular=0.6):
    """Friction: sparse irregular micro-impulses (rate: per-sample array of impulses/second). Each one is its own little event that
    rings `modes` [(freq, decay, amp)] of whatever is being rubbed, with its own strength and a slightly different pitch and decay, so
    the result is a texture of creaks and not a steady tone."""
    p = rate / SR
    hits = np.nonzero(rng.random(n) < p)[0]
    out = np.zeros(n)
    for i in hits:
        g = (0.25 + rng.random() * (0.5 + irregular)) ** 1.5
        for f, d, a in modes:
            k = ring(f * rng.uniform(0.94, 1.06), d * rng.uniform(0.6, 1.5), d * 5, a * g)
            j = min(n, i + len(k))
            out[i:j] += k[:j - i]
    return out * level


def mix(total, parts):
    out = np.zeros(int(total * SR))
    for st, sig in parts:
        i = int(st * SR)
        j = min(len(out), i + len(sig))
        if i < len(out):
            out[i:j] += sig[:j - i]
    return out


def fade(x, a=0.004, b=0.03):
    x = x.copy()
    na, nb = int(a * SR), int(b * SR)
    if na:
        x[:na] *= np.linspace(0, 1, na)
    if nb:
        x[-nb:] *= np.linspace(1, 0, nb)
    return x


def room(x, sec=0.5, wet=0.12):
    """A little air round him (a short, dark tail), so nothing sounds recorded inside a box."""
    ir = noise(sec) * np.exp(-t_(sec) * 6.0 / sec)
    ir = lp(ir, 2500)
    ir /= np.sqrt(np.sum(ir ** 2)) + 1e-9
    n = len(x) + len(ir)
    y = np.fft.irfft(np.fft.rfft(x, n) * np.fft.rfft(ir, n), n)
    return np.concatenate([x, np.zeros(len(ir))]) * (1 - wet) + y * wet * 2.5


def save(name, x, peak=0.8, tail=True):
    x = x - np.mean(x)
    x = fade(x)
    if tail:
        x = room(x)
    x = x / (np.max(np.abs(x)) + 1e-9) * peak
    os.makedirs(OUT, exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as fh:
        p = fh.name
    with wave.open(p, "wb") as wv:
        wv.setnchannels(1)
        wv.setsampwidth(2)
        wv.setframerate(SR)
        wv.writeframes((np.clip(x, -1, 1) * 32767).astype("<i2").tobytes())
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", p, "-c:a", "libvorbis", "-q:a", "5", OUT + name + ".ogg"], check=True)
    os.remove(p)
    return x


# ------------------------------------------------------------------ the sounds

NOSE = lambda t: [(520, 260, 0.9), (1500, 420, 0.6), (2600, 600, 0.35)]
MOUTH = lambda t: [(700, 220, 0.9), (1300, 380, 0.7), (2500, 520, 0.45)]
sounds = {}


def breath(variant):
    """Slow breathing: in through the nose, out through the mouth with a little voice in it."""
    dur = 3.0 + 0.3 * variant
    n = int(dur * SR)
    t = np.arange(n) / SR
    tin = 1.15 + 0.1 * variant
    fin = np.where(t < tin, np.sin(np.pi * np.clip(t / tin, 0, 1)) ** 1.4, 0)
    fout = np.where(t >= tin + 0.12, np.sin(np.pi * np.clip((t - tin - 0.12) / (dur - tin - 0.3), 0, 1)) ** 1.8, 0)
    inh = breath_noise(n, fin, 300, 3800, NOSE) * 0.8
    exh = breath_noise(n, fout, 180, 2600, MOUTH) * 1.0
    # a little voice under the out-breath: an unintended low rattle in the throat
    f0 = 74 + 6 * smooth_noise(n, 3)
    vox = vocal_tract(glottal(f0, oq=0.9, breath=0.35, creak=0.5, jitter=0.03), glide(["uh", "o"], dur)) * fout ** 2 * 0.22
    tr = mix(dur, [(rng.uniform(0.05, 0.2), bubbles(0.4, 3, 700, 2200, level=0.12)), (tin + 0.1, bubbles(0.4, 2, 500, 1500, level=0.1))])
    return inh + exh + vox + tr


def pant(variant):
    dur = 1.5
    n = int(dur * SR)
    cyc = 0.46 + 0.04 * variant
    t = np.arange(n) / SR
    ph = (t % cyc) / cyc
    fin = np.where(ph < 0.45, np.clip(np.sin(np.pi * ph / 0.45), 0, 1) ** 1.3, 0) * np.minimum(1, t / 0.08)
    fout = np.where(ph >= 0.5, np.clip(np.sin(np.pi * (ph - 0.5) / 0.5), 0, 1) ** 1.5, 0)
    x = breath_noise(n, fin * 0.8, 300, 3500, MOUTH) + breath_noise(n, fout * 1.1, 200, 2800, MOUTH)
    f0 = 80 + 8 * smooth_noise(n, 5)
    x += vocal_tract(glottal(f0, oq=0.85, breath=0.4, creak=0.6, jitter=0.03), glide(["uh", "a"], dur)) * fout ** 2 * 0.3
    return x * env(n, [(0, 0.2), (0.12, 1), (0.8, 1), (1, 0.15)])


def growl(variant):
    dur = 1.7 + 0.3 * variant
    n = int(dur * SR)
    f0 = curve([(0, 78), (0.2, 70), (0.7, 58), (1, 50)], n) * (1 + 0.04 * smooth_noise(n, 7))
    src = glottal(f0, oq=0.7, jitter=0.05, shimmer=0.22, creak=0.8, breath=0.3)
    rattle = 1 + 0.55 * np.sin(2 * np.pi * (28 + 6 * smooth_noise(n, 4)) * np.cumsum(np.ones(n)) / SR)
    x = vocal_tract(src * rattle, glide(["uh", "o", "a", "o"] if variant else ["o", "a", "uh"], dur))
    x = np.tanh(x * 1.2 / np.std(x) * 0.6)
    air = breath_noise(n, env(n, [(0, 0.1), (0.1, 0.6), (0.8, 0.3), (1, 0)]), 200, 3000, MOUTH) * 0.35
    return (x + air) * env(n, [(0, 0), (0.06, 1), (0.75, 0.85), (1, 0)])


def hum(variant):
    """A low, close-mouthed moan: voiced, with the nasal murmur and the slow waver of a tired man."""
    dur = 3.2 + 0.6 * variant
    n = int(dur * SR)
    vib = 1 + 0.018 * np.sin(2 * np.pi * 4.6 * np.arange(n) / SR + variant)
    f0 = curve([(0, 92), (0.3, 104), (0.7, 92), (1, 78)], n) * vib * (1 + 0.02 * smooth_noise(n, 5))
    src = glottal(f0, oq=0.55, jitter=0.02, shimmer=0.12, breath=0.1, creak=0.15)
    x = vocal_tract(src, glide(["m", "o", "u", "m"] if variant == 0 else ["m", "uh", "o", "m"], dur))
    return x * env(n, [(0, 0), (0.22, 1), (0.6, 0.8), (1, 0)])


def notice(variant):
    """A nasal intake through the nose, a dry click of the tongue, and a small voiced 'hn'."""
    dur = 1.0
    n = int(dur * SR)
    t = np.arange(n) / SR
    fin = np.where(t < 0.4, np.sin(np.pi * np.clip(t / 0.4, 0, 1)) ** 1.2, 0)
    inh = breath_noise(n, fin, 400, 4200, NOSE) * 0.7
    click = ring(1700 + 300 * variant, 0.004, 0.03) * 0.5
    cl = mix(dur, [(0.36, click)])
    m = int(0.28 * SR)
    f0 = curve([(0, 108), (1, 86)], m)
    hn = vocal_tract(glottal(f0, oq=0.6, breath=0.15), glide(["uh", "m"], 0.28)) * env(m, [(0, 0), (0.15, 1), (1, 0)]) * 0.9
    return inh + cl + mix(dur, [(0.5, hn)])


def flinch(variant):
    dur = 0.7
    n = int(dur * SR)
    f0 = curve([(0, 135 + 12 * variant), (0.4, 105), (1, 78)], n)
    voice = vocal_tract(glottal(f0, oq=0.45, breath=0.2, shimmer=0.15), glide(["a", "uh"], dur, gain=(1.0, 0.6, 0.35)))
    voice *= env(n, [(0, 0), (0.05, 1), (0.35, 0.8), (1, 0)])
    puff = breath_noise(n, env(n, [(0, 0), (0.04, 1), (0.5, 0.3), (1, 0)]), 250, 3000, MOUTH) * 0.6
    return voice + puff


def strain(variant):
    dur = 1.5 + 0.2 * variant
    n = int(dur * SR)
    f0 = curve([(0, 92), (0.5, 116), (1, 104)], n) * (1 + 0.02 * np.sin(2 * np.pi * 7.5 * np.arange(n) / SR))
    src = glottal(f0, oq=0.38, jitter=0.03, shimmer=0.2, breath=0.1, tens=0.5, creak=0.3)
    x = vocal_tract(src, glide(["uh", "a", "uh"], dur, bw=(70, 100, 140)))
    hiss = breath_noise(n, env(n, [(0, 0), (0.1, 0.5), (0.6, 0.35), (1, 0)]) * (0.6 + 0.4 * np.sin(2 * np.pi * 5 * np.arange(n) / SR)), 1500, 6500) * 0.25
    return (x + hiss) * env(n, [(0, 0), (0.08, 1), (0.8, 0.9), (1, 0)])


def release(variant):
    dur = 1.1
    n = int(dur * SR)
    x = breath_noise(n, env(n, [(0, 0), (0.03, 1), (0.4, 0.5), (1, 0)]), 250, 4200, MOUTH) * 1.0
    f0 = curve([(0, 118), (0.5, 90), (1, 64)], n)
    voice = vocal_tract(glottal(f0, oq=0.5, breath=0.3, creak=0.4, shimmer=0.2), glide(["a", "o"], dur)) * env(n, [(0, 0), (0.07, 1), (0.7, 0.5), (1, 0)])
    return x * 0.8 + voice


def lash(variant):
    """A tentacle whipped through the air: a band of air noise that sweeps up as it comes and down as it goes, a low thwip, and one wet snap."""
    dur = 0.6
    n = int(dur * SR)
    t = np.arange(n) / SR
    x = rng.standard_normal(n)
    sweep = np.interp(t, [0, 0.22, 0.42, dur], [450, 3000 + 400 * variant, 1500, 700])
    out = np.zeros(n)
    seg = 1024
    for st in range(0, n - seg, 256):
        f = np.fft.rfftfreq(seg, 1 / SR)
        m = np.exp(-0.5 * (np.log((f + 1) / sweep[st]) / 0.5) ** 2)
        out[st:st + seg] += np.fft.irfft(np.fft.rfft(x[st:st + seg] * np.hanning(seg)) * m, seg) * np.hanning(seg)
    out *= np.sin(np.pi * np.clip(t / 0.5, 0, 1)) ** 2.2
    thwip = ring(150 - 20 * variant, 0.05, 0.3) * 0.6
    snap = mix(dur, [(0.38 + 0.02 * variant, bubbles(0.06, 4, 1200, 3500, level=0.9)), (0.38 + 0.02 * variant, ring(2200, 0.003, 0.02) * 0.4)])
    return out / (np.std(out) + 1e-9) * 0.35 + mix(dur, [(0.2, thwip)]) + snap * 0.6


def grab(variant):
    """Wet, heavy contact: a dull thump, the slap of skin, the squelch of it closing, and a scatter of bubbles."""
    dur = 0.9
    n = int(dur * SR)
    thump_f = 62 + 10 * variant
    thump = np.sin(2 * np.pi * (thump_f + 40 * np.exp(-t_(0.2) / 0.03)) * t_(0.2)) * np.exp(-t_(0.2) / 0.05)
    slap = band(noise(0.04), 600, 3500) * np.exp(-t_(0.04) / 0.009)
    squelch = band(noise(0.5), 250, 1800) * env(int(0.5 * SR), [(0, 0), (0.1, 1), (1, 0)]) * (0.5 + 0.5 * np.sin(2 * np.pi * (14 + 5 * variant) * t_(0.5)))
    bub = bubbles(0.55, 22, 500, 3200, level=0.5, skew=1.6)
    creak = stick_slip(int(0.5 * SR), np.full(int(0.5 * SR), 160.0), [(900, 0.01, 0.2), (1900, 0.006, 0.12)], 0.5)
    return mix(dur, [(0, thump * 1.0), (0, slap * 1.2), (0.01, squelch * 0.55), (0.02, bub), (0.1, creak * np.exp(-t_(0.5) / 0.2))])


def slither(variant):
    """A wet tentacle dragged over a floor: stick-slip friction on skin, a damp rustle under it, and bubbles of moisture caught and let go."""
    dur = 1.5 + 0.3 * variant
    n = int(dur * SR)
    rate = curve([(0, 40), (0.3, 110), (0.7, 70), (1, 25)], n)
    fr = stick_slip(n, rate, [(420, 0.012, 0.8), (870, 0.008, 0.6), (1700, 0.005, 0.35)], 1.0)
    rub = band(rng.standard_normal(n), 180, 2300) * (0.3 + 0.7 * np.abs(smooth_noise(n, 11)))
    bub = bubbles(dur, int(10 + 6 * variant), 500, 2600, level=0.35, skew=1.0)
    e = env(n, [(0, 0), (0.15, 1), (0.7, 0.8), (1, 0)])
    return (fr * 0.9 + rub * 0.35 + bub) * e


def crawl(variant):
    """A big thin man dragging himself over cement: a forearm scrape, a knee, a dull hand-slap."""
    dur = 1.0
    n = int(dur * SR)
    scrape = band(rng.standard_normal(n), 140, 1500) * (0.4 + 0.6 * np.abs(smooth_noise(n, 7))) * env(n, [(0, 0), (0.1, 1), (0.6, 0.7), (1, 0)]) * 0.5
    grit = stick_slip(n, np.full(n, 220.0), [(1100, 0.004, 0.5), (2600, 0.002, 0.3)], 0.5) * env(n, [(0, 0), (0.1, 1), (0.6, 0.5), (1, 0)])
    parts = [(0, scrape + grit)]
    for st, g in ((0.05, 1.0), (0.32 + 0.03 * variant, 0.8), (0.58, 0.9)):
        m = int(0.12 * SR)
        thud = np.sin(2 * np.pi * (95 + 25 * rng.random()) * np.arange(m) / SR) * np.exp(-np.arange(m) / SR / 0.025) + band(noise(0.12), 200, 1400) * np.exp(-t_(0.12) / 0.01) * 0.5
        parts.append((st, thud * g))
    return mix(dur, parts)


def bars(variant):
    """Iron creaking under a load: stick-slip on a rod, irregular, rising and falling in pitch of the slip, with the low knock of weight shifting."""
    dur = 1.5 + 0.3 * variant
    n = int(dur * SR)
    rate = curve([(0, 18), (0.25, 70), (0.55, 38), (0.8, 90), (1, 20)], n) * (1 + 0.3 * smooth_noise(n, 8))
    modes = [(610 + 30 * variant, 0.022, 0.9), (1130, 0.016, 0.6), (1790, 0.01, 0.45), (2730, 0.006, 0.3)]
    x = stick_slip(n, np.maximum(rate, 4), modes, 1.0, irregular=1.0)
    knock = mix(dur, [(0.02, ring(88, 0.06, 0.4) * 0.7), (dur * 0.55, ring(76, 0.05, 0.35) * 0.4)])
    return (lp(x, 4500) * env(n, [(0, 0), (0.1, 1), (0.85, 0.9), (1, 0)]) + knock)


def twitch(variant):
    dur = 0.6
    n = int(dur * SR)
    rus = band(rng.standard_normal(n), 400, 2600) * (0.3 + 0.7 * np.abs(smooth_noise(n, 14))) * env(n, [(0, 0), (0.2, 1), (1, 0)]) * 0.5
    return rus + bubbles(dur, 9, 600, 2800, level=0.5, skew=1.3)


# name, function, variants, volume, subtitle, attenuation distance
EVENTS = [
    ("breath", breath, 3, 0.7, "Something breathes", 16),
    ("pant", pant, 2, 0.75, "Something pants", 24),
    ("growl", growl, 2, 1.0, "Something growls", 32),
    ("hum", hum, 2, 0.6, "Something moans", 24),
    ("notice", notice, 2, 0.8, "Something notices", 16),
    ("flinch", flinch, 3, 0.9, "Something grunts", 16),
    ("strain", strain, 3, 0.9, "Something strains", 20),
    ("release", release, 2, 1.0, "Something snarls", 24),
    ("lash", lash, 3, 0.9, "A tentacle whips", 24),
    ("grab", grab, 3, 1.0, "Something wet closes", 24),
    ("slither", slither, 3, 0.8, "Something slithers", 18),
    ("crawl", crawl, 3, 0.8, "Something drags itself", 20),
    ("bars", bars, 3, 0.7, "Iron creaks", 16),
    ("twitch", twitch, 2, 0.6, "Something stirs", 12),
]


def main():
    d = json.load(open(R + "sounds.json"))
    lang = json.load(open(R + "lang/en_us.json"))
    print(f"{'event':9s} {'sec':>5s} {'centroid':>9s} {'<250Hz':>7s} {'>4kHz':>6s} {'peak/rms':>8s}")
    for name, fn, nv, vol, sub, att in EVENTS:
        files = []
        for v in range(nv):
            x = save(f"{name}_{v + 1}", fn(v))
            files.append(f"backrooms:entity/oosna/{name}_{v + 1}")
            f = np.fft.rfftfreq(len(x), 1 / SR)
            P = np.abs(np.fft.rfft(x)) ** 2
            cen = (f * P).sum() / P.sum()
            if v == 0:
                print(f"{name:9s} {len(x) / SR:5.2f} {cen:8.0f}H {P[f < 250].sum() / P.sum():7.2f} {P[f > 4000].sum() / P.sum():6.2f} {np.max(np.abs(x)) / np.sqrt(np.mean(x ** 2)):8.1f}")
        d[f"entity.backrooms.oosna.{name}"] = {"subtitle": f"subtitles.backrooms.oosna.{name}",
                                              "sounds": [{"name": fl, "volume": vol, "attenuation_distance": att} for fl in files]}
        lang[f"subtitles.backrooms.oosna.{name}"] = sub
        old = OUT + name + ".ogg"
        if os.path.exists(old):
            os.remove(old)
    lang["entity.backrooms.oosna"] = "Oosna"
    json.dump(d, open(R + "sounds.json", "w"), indent=1)
    json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1)
    print("wrote oosna sounds")


if __name__ == "__main__":
    main()
