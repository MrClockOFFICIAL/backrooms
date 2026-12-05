"""DSP helpers for the Ouroboros Sector's construction-site sound library (numpy only).

Filters here are minimum-phase (causal): a low-pass on a hammer blow rounds it off without a faint pre-echo in front of it,
which is what a real wall or a real distance does.
"""
import os
import subprocess
import tempfile
import wave

import numpy as np

SR = 44100


def n_(sec):
    return int(round(sec * SR))


def tt(sec):
    return np.arange(n_(sec)) / SR


# ----------------------------------------------------------------------------------------- filters (magnitude shapes)

def lp(fc, order=2):
    return lambda f: 1 / np.sqrt(1 + (f / fc) ** (2 * order))


def hp(fc, order=2):
    return lambda f: 1 / np.sqrt(1 + (fc / f) ** (2 * order))


def bp(lo, hi, order=2):
    a, b = lp(hi, order), hp(lo, order)
    return lambda f: a(f) * b(f)


def air(fc, steep=1.3):
    """Air absorption / a soft wall: a gentle, ever-steeper high-frequency roll-off."""
    return lambda f: np.exp(-(f / fc) ** steep)


def bumps(*peaks):
    """Resonances: (centre Hz, Q, gain) each, on a flat floor."""
    def g(f):
        m = np.ones_like(f)
        for fc, q, a in peaks:
            m = m + a / (1 + ((f - fc) / (fc / (2 * q))) ** 2)
        return m
    return g


def tilt(db_per_oct, f0=1000.0):
    return lambda f: 10 ** (db_per_oct * np.log2(f / f0) / 20)


def chain(*fns):
    def g(f):
        m = np.ones_like(f)
        for fn in fns:
            m = m * fn(f)
        return m
    return g


def filt(x, fn):
    """Apply a minimum-phase filter whose magnitude response is fn(f). x should end in a little silence (a filter's tail runs on)."""
    n = len(x)
    N = 1 << int(np.ceil(np.log2(max(2, n * 2))))
    f = np.maximum(np.fft.rfftfreq(N, 1 / SR), 1.0)
    m = np.maximum(fn(f), 1e-7)
    c = np.fft.irfft(np.log(m), N)
    fold = np.zeros(N)
    fold[0] = c[0]
    fold[1:N // 2] = 2 * c[1:N // 2]
    fold[N // 2] = c[N // 2]
    H = np.exp(np.fft.rfft(fold))
    return np.fft.irfft(np.fft.rfft(x, N) * H, N)[:n]


def fftconv(x, h):
    N = 1 << int(np.ceil(np.log2(len(x) + len(h))))
    return np.fft.irfft(np.fft.rfft(x, N) * np.fft.rfft(h, N), N)[:len(x) + len(h) - 1]


# ----------------------------------------------------------------------------------------- noise and slow randomness

def white(rng, n):
    return rng.standard_normal(n)


def colored(rng, n, fn):
    x = filt(white(rng, n + 2048), fn)[2048:]            # (the start-up of the filter is thrown away)
    return x / (np.sqrt(np.mean(x ** 2)) + 1e-12)


def wander(rng, n, rate, depth=1.0):
    """Slow smooth randomness in [-depth, depth], about `rate` wobbles a second."""
    k = max(3, int(n / SR * rate) + 2)
    pts = rng.uniform(-1, 1, k)
    x = np.linspace(0, k - 1, n)
    i = np.minimum(x.astype(int), k - 2)
    u = x - i
    u = (1 - np.cos(np.pi * u)) / 2
    return depth * (pts[i] * (1 - u) + pts[i + 1] * u)


def ramp(n, a, b):
    return np.linspace(a, b, n)


def expo(t, tau):
    return np.exp(-t / tau)


def place(buf, x, at, gain=1.0):
    """Mix x into buf at `at` seconds (clipped to the buffer)."""
    i = int(round(at * SR))
    if i >= len(buf):
        return
    if i < 0:
        x = x[-i:]
        i = 0
    j = min(len(buf), i + len(x))
    buf[i:j] += x[:j - i] * gain


def fade(x, a=0.005, b=0.02):
    x = x.copy()
    na, nb = min(len(x), n_(a)), min(len(x), n_(b))
    if na:
        x[:na] *= np.linspace(0, 1, na)
    if nb:
        x[-nb:] *= np.linspace(1, 0, nb)
    return x


def trim(x, floor=1e-3, pad=0.05):
    """Cut the silence off the end of a sound (below `floor` of its peak)."""
    a = np.abs(x)
    idx = np.nonzero(a > floor * (a.max() + 1e-12))[0]
    end = (idx[-1] + n_(pad)) if len(idx) else len(x)
    return x[:min(len(x), end)]


# ----------------------------------------------------------------------------------------- rooms and distance

def make_ir(rng, rt_low=2.2, rt_high=0.9, length=None, early=True, predelay=0.0, spread=1.0):
    """A diffuse reverb tail (no direct sound), unit energy. Longer-lasting in the low end, as concrete rooms are."""
    length = length or min(5.0, rt_low * 1.2)
    n = n_(length)
    t = np.arange(n) / SR
    h = np.zeros(n)
    bands = [(40, 200), (200, 800), (800, 3000), (3000, 12000)]
    for i, (lo, hi) in enumerate(bands):
        rt = rt_low * (rt_high / rt_low) ** (i / 3)
        h += colored(rng, n, bp(lo, hi)) * np.exp(-6.91 * t / rt) * (1.0 if i < 3 else 0.7)
    h *= np.minimum(1, t / (0.012 * spread))          # the tail swells in over the first few ms
    if early:
        for k in range(14):
            d = predelay + rng.uniform(0.004, 0.07 * spread)
            i = int(d * SR)
            if i < n - 4:
                h[i:i + 3] += rng.choice([-1, 1]) * rng.uniform(0.15, 0.5) * np.array([0.5, 1, 0.5]) * np.exp(-d / (0.4 * rt_low))
    if predelay > 0:
        h = np.concatenate([np.zeros(n_(predelay)), h])
    return h / np.sqrt(np.sum(h ** 2) + 1e-12)


def to_ogg(path, x, gain=0.9, q=5, rate=None):
    """gain: the peak to normalise to, or None to write x exactly as it is (so levels set between files stay set)."""
    if gain is not None:
        x = x / (np.max(np.abs(x)) + 1e-9) * gain
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as fh:
        wp = fh.name
    with wave.open(wp, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes((np.clip(x, -1, 1) * 32767).astype(np.int16).tobytes())
    os.makedirs(os.path.dirname(path) or ".", exist_ok=True)
    cmd = ["ffmpeg", "-loglevel", "error", "-y", "-i", wp] + (["-ar", str(rate)] if rate else []) + ["-c:a", "libvorbis", "-q:a", str(q), path]
    subprocess.run(cmd, check=True)
    os.remove(wp)


def to_mp3(path, x, gain=0.9, stereo=None):
    """x mono (or `stereo` as an (n, 2) array) to an mp3 for previews."""
    if stereo is not None:
        data = stereo / (np.max(np.abs(stereo)) + 1e-9) * gain
        ch = 2
        pcm = (np.clip(data, -1, 1) * 32767).astype(np.int16).tobytes()
    else:
        data = x / (np.max(np.abs(x)) + 1e-9) * gain
        ch = 1
        pcm = (np.clip(data, -1, 1) * 32767).astype(np.int16).tobytes()
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as fh:
        wp = fh.name
    with wave.open(wp, "wb") as w:
        w.setnchannels(ch)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(pcm)
    os.makedirs(os.path.dirname(path) or ".", exist_ok=True)
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", wp, "-c:a", "libmp3lame", "-b:a", "192k", path], check=True)
    os.remove(wp)


def spectrogram_png(path, x, fmax=12000, width=1000, height=300):
    """A quick look at a sound (for me: I can't listen)."""
    from PIL import Image
    win = 1024
    hop = max(1, (len(x) - win) // width)
    cols = []
    w = np.hanning(win)
    for i in range(0, len(x) - win, hop):
        s = np.abs(np.fft.rfft(x[i:i + win] * w))
        cols.append(20 * np.log10(s + 1e-6))
    S = np.array(cols).T
    f = np.fft.rfftfreq(win, 1 / SR)
    S = S[f <= fmax]
    S = np.clip((S - (S.max() - 80)) / 80, 0, 1)
    img = Image.fromarray((S[::-1] * 255).astype(np.uint8)).resize((width, height))
    img.save(path)


def loopify(x, xf=2.0):
    """Make x loop seamlessly: the end is faded into the start (equal power), and the loop is `xf` seconds shorter."""
    k = n_(xf)
    n = len(x)
    y = x[:n - k].copy()
    w = np.linspace(0, np.pi / 2, k)
    y[:k] = x[:k] * np.sin(w) + x[n - k:] * np.cos(w)
    return y


def impulse_train(n, times, amps):
    """A buffer of n samples with a 1-sample spike at each time (seconds), scaled."""
    out = np.zeros(n)
    idx = np.round(np.asarray(times) * SR).astype(int)
    ok = (idx >= 0) & (idx < n)
    np.add.at(out, idx[ok], np.asarray(amps)[ok])
    return out


def phase_of(freq):
    """Instantaneous phase (radians) of a time-varying frequency curve in Hz."""
    return 2 * np.pi * np.cumsum(freq) / SR


def smoothstep_env(n, pts):
    """Piecewise-linear envelope through (time_s, value) points, smoothed a little."""
    t = np.arange(n) / SR
    xs, ys = zip(*pts)
    e = np.interp(t, xs, ys)
    k = n_(0.012)
    if k > 1:
        e = np.convolve(np.pad(e, (k, k), mode="edge"), np.ones(k) / k, mode="same")[k:-k]
    return e
