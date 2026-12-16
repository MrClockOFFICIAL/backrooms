#!/usr/bin/env python3
"""Momo's voice and body, physically modelled (library; run make_momo_voice_sounds.py).

Voice: a Liljencrants-Fant style glottal flow derivative, cycle by cycle, with jitter (period
wobble), shimmer (loudness wobble), breathiness, vocal fry and period doubling, through a
vocal tract of gliding formants (with a nasal branch) and aspiration noise. A bird's syrinx has
two sides: `syrinx()` runs two such voices at different pitches and lets them beat.

Body: damped resonant modes (clicks, knocks, vertebrae), stick-slip friction (skin creaks),
filtered noise grains (hair, breath, wet sounds). No reversal, no bit-crushing, no sine
drones. Everything is dry: the game puts the room around it.
"""
import os
import subprocess
import tempfile
import wave
import zlib

import numpy as np
from scipy.signal import lfilter, sosfilt, butter

SR = 32000
OUT = "src/main/resources/assets/backrooms/sounds/momo"


def rng_for(name, v):
    return np.random.default_rng(zlib.crc32(f"momo:{name}:{v}".encode()))


def tax(d):
    return np.arange(int(d * SR)) / SR


def smooth_noise(r, n, hz):
    """Slow random wobble, zero mean, unit-ish variance, correlation time ~1/hz."""
    k = max(2, int(SR / hz))
    pts = r.standard_normal(n // k + 3)
    x = np.interp(np.arange(n) / k, np.arange(len(pts)), pts)
    return x


def lp(x, hz, order=2):
    return sosfilt(butter(order, min(hz, SR / 2 - 1) / (SR / 2), "low", output="sos"), x)


def hp(x, hz, order=2):
    return sosfilt(butter(order, hz / (SR / 2), "high", output="sos"), x)


def bp(x, lo, hi, order=2):
    return sosfilt(butter(order, [lo / (SR / 2), min(hi, SR / 2 - 100) / (SR / 2)], "band", output="sos"), x)


def resonator(x, f, bw):
    """One 2-pole resonator, constant frequency; unity gain at its peak-ish (DC-normalised)."""
    r = np.exp(-np.pi * bw / SR)
    a1 = 2 * r * np.cos(2 * np.pi * f / SR)
    a2 = -r * r
    return lfilter([1 - a1 - a2], [1, -a1, -a2], x)


def ring(n, f, decay, r=None, fm=0.0, phase=0.0):
    """A damped resonant mode: sin with exponential decay (decay in 1/s)."""
    t = np.arange(n) / SR
    ph = 2 * np.pi * f * t + phase
    if fm:
        ph = ph + fm * np.sin(2 * np.pi * f * 0.37 * t)
    return np.sin(ph) * np.exp(-t * decay)


def env(points, d, smooth=0.01):
    """Piecewise-linear envelope from [(t, value), ...], lightly smoothed."""
    t = tax(d)
    ts, vs = zip(*points)
    e = np.interp(t, ts, vs)
    k = max(1, int(smooth * SR))
    if k > 1:
        e = np.convolve(e, np.ones(k) / k, mode="same")
    return e


# ----------------------------------------------------------------------------- glottal source

_LF = {}


def _lf_shape(rd):
    """One normalised cycle (256 points) of the LF flow derivative. rd 0 = pressed, 1 = breathy."""
    key = round(float(np.clip(rd, 0, 1)) * 20) / 20
    if key in _LF:
        return _LF[key]
    N = 256
    tt = np.arange(N) / N
    tp = 0.36 + 0.14 * key
    te = min(0.93, tp + 0.10 + 0.08 * key)
    ta = 0.006 + 0.06 * key
    wg = np.pi / tp
    eps = 1 / ta
    opn = tt <= te
    ret = -(1 / (eps * ta)) * (np.exp(-eps * (tt[~opn] - te)) - np.exp(-eps * (1 - te)))

    def parts(alpha):
        e0 = -1 / (np.exp(alpha * te) * np.sin(wg * te))
        return e0 * np.exp(alpha * tt[opn]) * np.sin(wg * tt[opn])

    lo, hi = -40.0, 40.0
    f = lambda a: parts(a).sum() + ret.sum()
    if f(lo) * f(hi) < 0:
        for _ in range(50):
            mid = (lo + hi) / 2
            if f(lo) * f(mid) <= 0:
                hi = mid
            else:
                lo = mid
        alpha = (lo + hi) / 2
    else:
        alpha = 0.0
    shape = np.concatenate([parts(alpha), ret])
    shape = shape - shape.mean()
    shape /= np.max(np.abs(shape)) + 1e-9
    _LF[key] = shape
    return shape


def glottal(d, f0, r, rd=0.4, jitter=0.012, shimmer=0.07, wander=0.012, breath=0.08,
            fry=0.0, sub=0.0, tremor=0.0):
    """Voiced source. f0: Hz as a callable of time or a constant. Returns (signal, mean flow-ish env).

    jitter  cycle-to-cycle period wobble (fraction); shimmer  loudness wobble; wander  slow pitch drift;
    breath  aspiration noise riding on the flow; fry  chance a cycle is a creaky long one;
    sub  period doubling depth (every other cycle weaker and a little later); tremor  4-7 Hz pitch shake.
    """
    n = int(d * SR)
    out = np.zeros(n + 4000)
    f0fn = f0 if callable(f0) else (lambda t, f=f0: f)
    drift = smooth_noise(r, n + 2, 3.0) * wander
    trem_hz = r.uniform(4.5, 7)
    t = 0.0
    k = 0
    while t < d:
        i = min(n - 1, int(t * SR))
        f = f0fn(t) * (1 + drift[i]) * (1 + tremor * np.sin(2 * np.pi * trem_hz * t))
        T = 1.0 / max(40.0, f)
        amp = 1.0 + shimmer * r.standard_normal()
        T *= 1.0 + jitter * r.standard_normal()
        if fry and r.random() < fry:
            T *= r.uniform(1.6, 3.2)
            amp *= r.uniform(0.35, 0.7)
        if sub and (k % 2):
            amp *= 1 - 0.6 * sub
            T *= 1 + 0.10 * sub * r.uniform(0.6, 1.4)
        ns = max(24, int(T * SR))
        pulse = np.interp(np.linspace(0, 255, ns), np.arange(256), _lf_shape(rd + 0.1 * r.standard_normal()))
        a = int(t * SR)
        out[a:a + ns] += pulse * amp
        t += T
        k += 1
    src = out[:n]
    # aspiration noise: more of it where the glottis is open (cycle-wise energy)
    flow = lp(np.abs(src), 400)
    flow = flow / (flow.max() + 1e-9)
    asp = r.standard_normal(n) * (0.25 + 0.75 * flow) * breath * 1.3
    return src + hp(asp, 500, 1)


# ----------------------------------------------------------------------------- vocal tract

VOW = {  # F1..F4 for a long (about 18 cm + neck) tract; scaled by `tract_len` below
    "a": (780, 1150, 2650, 3500), "e": (520, 1750, 2450, 3400), "i": (290, 2200, 2900, 3600),
    "o": (500, 880, 2450, 3400), "u": (330, 720, 2400, 3300), "ae": (650, 1700, 2450, 3400),
    "uh": (560, 1300, 2500, 3400), "mouth": (700, 1250, 2500, 3500), "nasal": (280, 1100, 2300, 3300),
}
BW = (90, 120, 180, 260)


def glide(seq, d, tract_len=0.92):
    """seq: [(t, vowelname-or-4-tuple), ...] -> (4, n) formant tracks in Hz (longer neck = lower)."""
    t = tax(d)
    ts = [s[0] for s in seq]
    vs = [np.array(VOW[s[1]] if isinstance(s[1], str) else s[1], float) * tract_len for s in seq]
    return np.array([np.interp(t, ts, [v[i] for v in vs]) for i in range(4)])


def tract(x, tracks, bws=BW, nasal=0.0, block=64, gains=(1.0, 1.0, 1.0, 0.7)):
    """Cascade of four time-varying resonators plus a nasal branch (a low pole pair + a notch-ish mix)."""
    n = len(x)
    y = x.astype(float).copy()
    nf = tracks.shape[0]
    zis = [np.zeros(2) for _ in range(nf)]
    out = np.zeros(n)
    for a in range(0, n, block):
        b = min(n, a + block)
        seg = y[a:b]
        for k in range(nf):
            f = float(tracks[k, a])
            bw = bws[k]
            r = np.exp(-np.pi * bw / SR)
            a1 = 2 * r * np.cos(2 * np.pi * f / SR)
            a2 = -r * r
            seg, zis[k] = lfilter([1 - a1 - a2], [1, -a1, -a2], seg, zi=zis[k])
        out[a:b] = seg
    if nasal > 0:
        nz = resonator(x, 260, 120) + 0.5 * resonator(x, 950, 200)
        out = out * (1 - 0.5 * nasal) + nz * nasal * 0.9
    return out


def voice(d, f0, r, vowels, rd=0.4, nasal=0.0, tract_len=0.92, **kw):
    src = glottal(d, f0, r, rd=rd, **kw)
    y = tract(src, glide(vowels, d, tract_len), nasal=nasal)
    n = len(y)
    # a real voice's loudness is never still: slow drift and a faster wobble
    return y * np.clip(1 + 0.10 * smooth_noise(r, n, 2.0) + 0.05 * smooth_noise(r, n, 7.0), 0.3, None)


def syrinx(d, fa, fb, r, vowels, mix=0.55, **kw):
    """Two voices, one per side of the syrinx: different pitches, beating against each other.
    fa, fb: callables (or Hz). Each side gets its own jitter; they're summed after the tract."""
    a = voice(d, fa, r, vowels, **kw)
    kw2 = dict(kw)
    kw2["jitter"] = kw.get("jitter", 0.012) * 1.3
    b = voice(d, fb, r, vowels, **kw2)
    a /= np.std(a) + 1e-9
    b /= np.std(b) + 1e-9
    return a * (1 - mix) * 1.4 + b * mix * 1.4


# ----------------------------------------------------------------------------- breath and noise textures

def turbulence(d, r, lo=200, hi=5000, rough=0.5, hz=18):
    """Airflow noise with irregular grain (never steady)."""
    n = int(d * SR)
    x = r.standard_normal(n)
    am = 1 + rough * lp(r.standard_normal(n), hz, 1) * 6
    return bp(x, lo, hi) * np.clip(am, 0.05, None)


def breath(d, r, kind="nasal", inhale=True, rough=0.5):
    """kind: nasal (narrow, higher), mouth (wide, hollow), wet (mouth + clicks/crackle)."""
    n = int(d * SR)
    if kind == "nasal":
        x = turbulence(d, r, 400, 4200, rough)
        x = resonator(x, r.uniform(1100, 1500), 700) * 0.6 + x * 0.4
    elif kind == "mouth":
        x = turbulence(d, r, 150, 3000, rough, 12)
        x = tract(x, glide([(0, "a"), (d, "uh")], d), bws=(200, 260, 340, 420))
    else:
        x = turbulence(d, r, 150, 3500, rough, 12)
        x = tract(x, glide([(0, "mouth"), (d, "uh")], d), bws=(200, 260, 340, 420))
        x += crackle(d, r, 0.6 + 0.3 * r.random(), 2000) * 0.5
    peak = r.uniform(0.35, 0.5) if inhale else r.uniform(0.2, 0.4)
    e = env([(0, 0.0), (d * peak, 1.0), (d * 0.8, 0.5), (d, 0.0)], d, 0.02)
    return x * e * (1 + 0.12 * smooth_noise(r, n, 5))


def crackle(d, r, density, f=2200):
    """Wet crackle: sparse little pops through a resonator."""
    n = int(d * SR)
    imp = np.zeros(n)
    cnt = max(1, int(density * d * 60))
    pos = r.integers(0, n, cnt)
    imp[pos] = r.uniform(0.3, 1.0, cnt) * np.where(r.random(cnt) < 0.5, -1, 1)
    return resonator(imp, f * r.uniform(0.7, 1.3), 500) * 1.5


def click(f=2500, decay=700, d=0.04, r=None, noise_amt=0.2, gain=1.0):
    """A hard-ish click: two to three damped modes plus a speck of noise."""
    n = int(d * SR)
    x = ring(n, f, decay) + 0.6 * ring(n, f * 1.57, decay * 1.3) + 0.3 * ring(n, f * 2.4, decay * 1.7)
    if r is not None:
        x = x + noise_amt * r.standard_normal(n) * np.exp(-np.arange(n) / SR * decay * 2)
    return x * gain


def mix(total, parts):
    out = np.zeros(int(total * SR) + 64)
    for start, sig in parts:
        i = int(start * SR)
        if i < 0:
            sig = sig[-i:]
            i = 0
        if i >= len(out):
            continue
        j = min(len(out), i + len(sig))
        out[i:j] += sig[:j - i]
    return out[:int(total * SR)]


# ----------------------------------------------------------------------------- body

def creak(d, r, f=None, grind=0.5):
    """Skin sliding on skin (stick-slip): irregular slips through a resonance that glides."""
    n = int(d * SR)
    f = f or r.uniform(300, 900)
    imp = np.zeros(n)
    t = 0.0
    while t < d:
        i = int(t * SR)
        imp[i] += r.uniform(0.4, 1.0)
        t += (1 / (r.uniform(40, 130) * (1 + 0.6 * np.sin(2 * np.pi * r.uniform(1, 3) * t)))) * (1 + 0.6 * r.standard_normal() * grind)
        t = max(t, (i + 3) / SR)
    sweep = f * (1 + 0.25 * np.sin(np.linspace(0, r.uniform(1, 3), n)))
    x = np.zeros(n)
    zi = np.zeros(2)
    for a in range(0, n, 64):
        b = min(n, a + 64)
        rr = np.exp(-np.pi * 260 / SR)
        a1 = 2 * rr * np.cos(2 * np.pi * sweep[a] / SR)
        seg, zi = lfilter([1 - a1 + rr * rr], [1, -a1, rr * rr], imp[a:b], zi=zi)
        x[a:b] = seg
    x += 0.15 * bp(r.standard_normal(n), 600, 3000)
    return x * env([(0, 0), (d * 0.2, 1), (d * 0.7, 0.8), (d, 0)], d, 0.03)


def slap(r, d=0.12, f=140, soft=0.6, wet=0.4):
    """Soft fleshy slap of loose bare skin against a body."""
    n = int(d * SR)
    x = lp(r.standard_normal(n), 500 + 700 * (1 - soft)) * np.exp(-np.arange(n) / SR * 40)
    x += 0.9 * ring(n, f * r.uniform(0.7, 1.4), r.uniform(35, 80), phase=r.uniform(0, 6.28))
    x += wet * lp(crackle(d, r, 0.5, 1500), 2500) * 0.3
    return x


def pop(r, f=None, d=0.06):
    """A vertebra popping: a dull knock with a brief high tick."""
    f = f or r.uniform(180, 420)
    n = int(d * SR)
    x = ring(n, f, 120) + 0.5 * ring(n, f * 2.7, 260) + 0.3 * r.standard_normal(n) * np.exp(-np.arange(n) / SR * 400)
    return lp(x, 2500)


def hair_drag(d, r, surface="carpet"):
    n = int(d * SR)
    x = bp(r.standard_normal(n), 800 if surface == "carpet" else 1500, 7000)
    grains = np.zeros(n)
    cnt = int(d * 220)
    grains[r.integers(0, n, cnt)] = r.uniform(0.2, 1.0, cnt)
    x = x * (0.15 + lp(grains, 300) * 25) + 0.3 * resonator(grains * 2, 3200, 900)
    return x * env([(0, 0), (d * 0.25, 1), (d * 0.75, 0.9), (d, 0)], d, 0.05)


def swallow(r, d=0.55):
    n = int(d * SR)
    x = lp(r.standard_normal(n), 700) * env([(0, 0), (0.08, 1), (0.2, 0.3), (d, 0)], d, 0.01)
    t = tax(d)
    gulp = np.sin(2 * np.pi * np.cumsum(np.interp(t, [0, 0.12, 0.25], [420, 160, 110])) / SR) * np.exp(-t * 14)
    return x * 0.5 + gulp * 0.7 + 0.25 * crackle(d, r, 0.8, 1700)


# ----------------------------------------------------------------------------- output

def mastered(x, peak_db):
    x = x - np.mean(x)
    x = x / (np.max(np.abs(x)) + 1e-9) * (10 ** (peak_db / 20))
    k = int(0.004 * SR)
    ramp = np.ones(len(x))
    ramp[:k] = np.linspace(0, 1, k)
    kk = int(0.02 * SR)
    ramp[-kk:] = np.linspace(1, 0, kk)
    return x * ramp


def save(name, x, peak_db=-3.0, quality=0, out=None):
    """Write mono Ogg Vorbis. peak_db: where the loudest sample sits (calm sounds sit lower)."""
    out = out or OUT
    os.makedirs(out, exist_ok=True)
    x = mastered(x, peak_db)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as tmp:
        path = tmp.name
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes((np.clip(x, -1, 1) * 32767).astype("<i2").tobytes())
    dst = os.path.join(out, name + ".ogg")
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", path, "-ac", "1", "-c:a", "libvorbis",
                    "-q:a", str(quality), dst], check=True)
    os.unlink(path)
    return dst
