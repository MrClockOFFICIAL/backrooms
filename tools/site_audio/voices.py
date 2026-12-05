"""People, heard from somewhere else in the building: indistinct voices, a shout, boots, dragging, overalls rustling.

The voices are formant-synthesised: a buzzing glottal source with wandering pitch, shaped syllable by syllable by vowel resonances, with
consonant bursts and hisses in front. Nothing is said: words are never meant to be made out. Close up this reads as a machine
talking; through a wall or across a hall, which is where they are used, it reads as people."""
import numpy as np

from dsp import *

VOWELS = {"a": (730, 1090, 2440), "e": (530, 1840, 2480), "i": (270, 2290, 3010), "o": (570, 840, 2410), "u": (300, 870, 2240),
          "E": (660, 1720, 2410), "A": (850, 1220, 2810), "O": (450, 1100, 2400)}
BW = (75, 110, 170)


def _formants(F, shift):
    def g(f):
        m = np.full_like(f, 0.02)
        for i, (fc, gain) in enumerate(zip(F, (1.0, 0.55, 0.28))):
            m = m + gain / (1 + ((f - fc * shift) / (BW[i] * shift / 2)) ** 2)
        return m * lp(5200, 2)(f)
    return g


def _source(rng, n, f0, breath=0.07):
    """Glottal buzz with jittering, drifting pitch."""
    f = f0 * (1 + wander(rng, n, 9, 0.012) + wander(rng, n, 2.5, 0.02))
    ph = np.cumsum(f) / SR
    saw = 2 * (ph % 1) - 1
    y = filt(saw, chain(tilt(-3), lp(4500, 1)))
    return y + breath * colored(rng, n, bp(300, 5000)) * 0.35


def _consonant(rng, kind):
    if kind == "s":
        return colored(rng, n_(0.09), bp(4500, 10000)) * np.hanning(n_(0.09)) * 0.5
    if kind == "sh":
        return colored(rng, n_(0.1), bp(2200, 6500)) * np.hanning(n_(0.1)) * 0.5
    if kind == "h":
        return colored(rng, n_(0.07), bp(500, 4000)) * np.hanning(n_(0.07)) * 0.35
    if kind == "stop":
        t = tt(0.05)
        return np.concatenate([np.zeros(n_(0.025)), colored(rng, len(t), bp(1800, 6500)) * np.exp(-t / 0.008) * 0.9])
    if kind == "nasal":
        t = tt(0.08)
        return np.sin(2 * np.pi * rng.uniform(220, 280) * t) * np.hanning(len(t)) * 0.2
    return np.zeros(0)


def phrase(rng, f0=120.0, shift=1.0, syllables=None, pace=1.0, effort=1.0):
    """One spoken phrase, nothing in particular said."""
    syllables = syllables or int(rng.integers(4, 11))
    durs, gaps = [], []
    words_left = 0
    for i in range(syllables):
        durs.append(rng.uniform(0.11, 0.24) / pace)
        if words_left <= 0:
            words_left = int(rng.integers(1, 4))
            gaps.append(rng.uniform(0.05, 0.12) / pace)
        else:
            gaps.append(0.0)
        words_left -= 1
    total = sum(durs) + sum(gaps) + 0.15
    n = n_(total)
    # intonation: starts a bit high, drifts down, accents on some syllables, now and then a question's rise at the end
    t = np.arange(n) / SR
    contour = f0 * (1.06 - 0.16 * t / total)
    cur = 0.04
    centers = []
    for d, g in zip(durs, gaps):
        cur += g
        centers.append(cur + d / 2)
        if rng.random() < 0.35:
            a = int(cur * SR)
            contour[a:a + n_(d)] *= 1 + rng.uniform(0.03, 0.1)
        cur += d
    if rng.random() < 0.18:
        contour[-n_(0.3):] *= np.linspace(1, rng.uniform(1.12, 1.3), n_(0.3))
    f = contour * (1 + wander(rng, n, 9, 0.012) + wander(rng, n, 2.5, 0.02))
    ph = np.cumsum(f) / SR
    saw = 2 * (ph % 1) - 1
    src = filt(saw, chain(tilt(-3), lp(4500, 1))) + 0.06 * colored(rng, n, bp(300, 5000)) * 0.35
    out = np.zeros(n)
    cur = 0.04
    prev_v = None
    for i, (d, g) in enumerate(zip(durs, gaps)):
        cur += g
        v = rng.choice(list(VOWELS))
        s0, s1 = int(max(0, (cur - d * 0.35) * SR)), int(min(n, (cur + d * 1.35) * SR))
        seg = src[s0:s1] * np.hanning(s1 - s0)
        seg = np.concatenate([seg, np.zeros(n_(0.03))])
        seg = filt(seg, _formants(VOWELS[v], shift * rng.uniform(0.97, 1.03)))[:s1 - s0]
        env = np.exp(-((np.arange(s1 - s0) / SR - d * 0.8) / (d * 0.85)) ** 2) * (0.7 + 0.5 * rng.random()) * effort * 3.2
        out[s0:s1] += seg * env
        if rng.random() < 0.7:
            c = _consonant(rng, rng.choice(["s", "sh", "h", "stop", "stop", "nasal"]))
            place(out, c, cur - len(c) / SR + 0.02, 0.22 * effort)
        cur += d
    return trim(out / (np.max(np.abs(out)) + 1e-9) * 0.8)


def shout(rng, f0=150.0, shift=1.0):
    """'Hey!' / 'Oi!': one strong vowel gliding, pitch rising, effortful."""
    n = n_(0.75)
    t = np.arange(n) / SR
    f = f0 * (1 + 0.55 * np.minimum(1, t / 0.35) - 0.12 * np.clip((t - 0.4) / 0.3, 0, 1)) * (1 + wander(rng, n, 8, 0.015))
    ph = np.cumsum(f) / SR
    saw = 2 * (ph % 1) - 1
    src = filt(saw, chain(tilt(-1.5), lp(6000, 1))) + 0.1 * colored(rng, n, bp(300, 6000)) * 0.35
    seg1 = filt(np.concatenate([src, np.zeros(n_(0.05))]), _formants(VOWELS["E"], shift * 1.05))[:n]
    seg2 = filt(np.concatenate([src, np.zeros(n_(0.05))]), _formants(VOWELS["i"], shift * 1.0))[:n]
    mix = np.clip((t - 0.18) / 0.3, 0, 1)
    env = np.minimum(1, t / 0.06) * np.exp(-np.clip(t - 0.45, 0, None) / 0.18)
    y = (seg1 * (1 - mix) + seg2 * mix) * env
    h = colored(rng, n_(0.08), bp(600, 4500)) * np.hanning(n_(0.08)) * 0.15
    y[:len(h)] += h
    return trim(y / (np.max(np.abs(y)) + 1e-9) * 0.9)


def conversation(rng, dur=12.0):
    """Two people talking, a pause between turns, sometimes talking over each other: dry (the space is added afterwards)."""
    out = np.zeros(n_(dur + 3))
    voices = [(rng.uniform(100, 135), rng.uniform(0.92, 1.0)), (rng.uniform(170, 215), rng.uniform(1.12, 1.22))]
    at, who = rng.uniform(0, 0.8), int(rng.integers(0, 2))
    while at < dur:
        f0, sh = voices[who]
        p = phrase(rng, f0, sh, pace=rng.uniform(0.9, 1.25), effort=rng.uniform(0.7, 1.0))
        place(out, p, at)
        at += len(p) / SR + rng.uniform(0.15, 1.6)
        if rng.random() < 0.15:
            at -= 0.3
        if rng.random() < 0.78:
            who = 1 - who
        if rng.random() < 0.12:
            at += rng.uniform(2, 5)
    return trim(out)


# ----------------------------------------------------------------------------------------- movement

def step(rng, surface="grit", force=1.0):
    """One boot: heel, then toe. surface: grit (dusty concrete), board (a scaffold plank), grate (steel grating)."""
    n = n_(0.6)
    t = np.arange(n) / SR
    y = np.zeros(n)

    def foot(at, g):
        if surface == "grit":
            th = np.sin(2 * np.pi * rng.uniform(70, 125) * t) * np.exp(-t / 0.03) * 0.9
            sc = colored(rng, n, bp(250, 2400)) * np.exp(-t / 0.02) * 0.7
            gr = np.zeros(n)
            for _ in range(rng.integers(3, 8)):
                a = rng.uniform(0.005, 0.07)
                gr += np.roll(colored(rng, n, bp(2500, 9000)) * np.exp(-t / 0.0015), int(a * SR)) * rng.uniform(0.1, 0.4)
            s = th + sc + gr
        elif surface == "board":
            s = np.sin(2 * np.pi * rng.uniform(130, 240) * t) * np.exp(-t / rng.uniform(0.05, 0.12)) + 0.5 * np.sin(2 * np.pi * rng.uniform(300, 520) * t) * np.exp(-t / 0.04)
            s += colored(rng, n, bp(300, 3000)) * np.exp(-t / 0.012) * 0.6
        else:
            s = colored(rng, n, bp(200, 2500)) * np.exp(-t / 0.012) * 0.5
            for fm, a, d in ((rng.uniform(600, 900), 0.5, 0.05), (rng.uniform(1300, 1900), 0.4, 0.04), (rng.uniform(2400, 3600), 0.25, 0.03)):
                s += a * np.sin(2 * np.pi * fm * t) * np.exp(-t / d)
        place(y, s, at, g)

    foot(0.0, force * rng.uniform(0.85, 1.0))
    foot(rng.uniform(0.09, 0.15), force * rng.uniform(0.3, 0.55))
    return trim(y)


def walk(rng, steps, cadence=0.55, surface="grit", force=1.0):
    """A walk: steps with a person's irregular timing and weight."""
    out = np.zeros(n_(steps * cadence * 1.3 + 1))
    at = 0.0
    for k in range(steps):
        place(out, step(rng, surface, force * rng.uniform(0.8, 1.0)), at)
        at += cadence * (1 + rng.uniform(-0.09, 0.09))
    return trim(out)


def drag(rng, dur=2.5):
    """Something heavy dragged over concrete: a rough scrape that judders and slackens."""
    n = n_(dur + 0.3)
    t = np.arange(n) / SR
    stick = 0.5 + 0.5 * np.clip(np.sin(2 * np.pi * rng.uniform(4, 9) * t + 3 * wander(rng, n, 2, 1)), -0.3, 1)
    env = smoothstep_env(n, [(0, 0), (0.12, 1), (dur - 0.3, 0.8), (dur, 0), (n / SR, 0)]) * (0.7 + 0.3 * wander(rng, n, 3, 1)) * stick
    y = colored(rng, n, bp(180, 3200)) * env * 0.8 + colored(rng, n, bp(60, 220)) * env * 0.5
    return trim(y)


def rustle(rng, dur=1.2):
    """Overalls and a bag of tools: soft, brief rustling."""
    n = n_(dur)
    t = np.arange(n) / SR
    env = np.clip(0.5 + wander(rng, n, 9, 1), 0, 1) ** 2 * np.hanning(n)
    return colored(rng, n, bp(1500, 8000)) * env * 0.4
