#!/usr/bin/env python3
"""The clock town's sounds that are new in Beta 1.3 (clock/ClockAudio.java): the thirteenth stroke, the grinding under the streets, ticking at night, somebody crying behind
a curtain, motors and horns, the Works, the birds, the crunch of a wheel, and the Hourless. The chime, the far bell and the murmur are in make_town_audio.py.
Made of sines, noise and struck metal; NONE of them has been heard (there's no audio device here). Deterministic.

    python3 tools/make_town_sounds.py
"""
import json
import os
import subprocess
import tempfile
import wave
from concurrent.futures import ThreadPoolExecutor

import numpy as np

R = "src/main/resources/assets/backrooms/"
SR = 32000
OUT = R + "sounds/clock/"
os.makedirs(OUT, exist_ok=True)
JOBS = []


def T(d): return np.arange(int(SR * d)) / SR


def band(x, lo, hi, order=4):
    X = np.fft.rfft(x)
    f = np.fft.rfftfreq(len(x), 1 / SR) + 1e-6
    return np.fft.irfft(X / (1 + (f / hi) ** order) / (1 + (lo / f) ** order), len(x))


def noise(r, d): return r.standard_normal(int(SR * d))


def smooth(r, d, hz, lo=0., hi=1.):
    """A slow wander between two values."""
    n = max(4, int(d * hz) + 3)
    return np.interp(np.linspace(0, n - 1, int(SR * d)), np.arange(n), r.uniform(lo, hi, n))


def put(x, at, y, g=1.):
    i = int(at * SR)
    m = min(len(y), len(x) - i)
    if m > 0: x[i:i + m] += y[:m] * g


def ends(x, a=.02, b=.05):
    n, m = int(a * SR), int(b * SR)
    x[:n] *= np.linspace(0, 1, n)
    x[-m:] *= np.linspace(1, 0, m)
    return x


def loop(x, cross=.6):
    """End into beginning, so it can be played over and over."""
    n = int(cross * SR)
    w = np.linspace(0, 1, n)
    y = x[:-n].copy()
    y[:n] = x[:n] * np.sqrt(w) + x[-n:] * np.sqrt(1 - w)
    return y


def struck(r, d, f, partials, body=.35, wob=0.):
    """Struck metal: partials that die at their own pace, each one split in two so that it beats."""
    t = T(d)
    x = np.zeros(len(t))
    for m, a, k in partials:
        q = f * m * (1 + r.uniform(-.002, .002))
        ph = 2 * np.pi * q * t * (1 + wob * np.exp(-t * 3))
        x += a * (np.sin(ph) + .6 * np.sin(ph * 1.0031 + r.uniform(0, 6))) * np.exp(-t / (d * body * k))
    x += band(r.standard_normal(len(t)), 700, 6000) * np.exp(-t * 90) * .7
    return x * np.minimum(1, t / .002)


BELL = ((.5, .8, 1.4), (1, 1, 1), (1.19, .7, .8), (1.5, .45, .6), (2, .7, .5), (2.51, .35, .3), (3.01, .3, .25), (4.17, .2, .16))
PLATE = ((1, 1, 1), (1.47, .8, .8), (2.09, .7, .6), (2.56, .5, .5), (3.39, .4, .35), (4.88, .3, .2))


def tick(r, f, hard=1.):
    t = T(.06)
    return hard * (np.sin(2 * np.pi * f * t) * np.exp(-t * 170) + .5 * np.sin(2 * np.pi * f * 2.3 * t) * np.exp(-t * 260) + band(r.standard_normal(len(t)), 1500, 9000) * np.exp(-t * 420) * .8)


def thirteen(r):
    """The thirteenth: the same bell a sixth lower, longer, and cracked: it rattles against itself and sags as it dies."""
    d = 9.
    t = T(d)
    x = struck(r, d, 104, BELL, .42, .012)
    crack = np.zeros(len(t))
    k = .01
    while k < 3.4:                                                                         # the two lips of the crack touching
        put(crack, k, tick(r, r.uniform(900, 1500)), np.exp(-k * 1.1) * r.uniform(.3, 1))
        k += 1 / 104 * r.integers(1, 3)
    x = np.tanh(x * 1.5) + crack * .33 + band(r.standard_normal(len(t)), 90, 420) * np.exp(-t * .9) * .25
    x += .5 * np.sin(2 * np.pi * (52 * t - 1.1 * t * t / d)) * np.exp(-t / 4) * np.minimum(1, t / .3)
    return ends(x, .001, 1.5)


def grind(r):
    """Stone and iron far below: slow teeth, each one catching, and what it shakes loose."""
    d = 5.5
    t = T(d)
    x = band(noise(r, d), 38, 190) * smooth(r, d, 3, .3, 1)
    k = .1
    while k < d - .6:
        y = struck(r, .6, r.uniform(62, 84), PLATE, .2)
        put(x, k, band(y, 40, 700), r.uniform(.2, .55))
        put(x, k, band(noise(r, .35), 200, 1400) * np.linspace(1, 0, int(SR * .35)) ** 2, .35)
        k += r.uniform(.38, .55)
    x += np.sin(2 * np.pi * 41 * t + 3 * np.sin(2 * np.pi * .4 * t)) * .5 * smooth(r, d, 1.5, .3, 1)
    return ends(x, .7, .9)


def ticking(r):
    """A roomful of clocks through a wall: none of them quite together."""
    d = 4.
    x = np.zeros(int(SR * d))
    for c in range(9):
        per, f, k, g = r.uniform(.42, .56), r.uniform(1400, 3300), r.uniform(0, .5), r.uniform(.15, .8)
        while k < d - .08:
            put(x, k, tick(r, f), g)
            put(x, k + per * .48, tick(r, f * .82), g * .8)
            k += per
    return ends(band(x, 250, 3800), .15, .25)


def vowel(r, d, pitch, breath=.3):
    """A voice behind its nose: pulses through three soft resonances."""
    t = T(d)
    f = np.interp(t, np.linspace(0, d, len(pitch)), pitch) * (1 + .022 * np.sin(2 * np.pi * 5.6 * t) + .012 * smooth(r, d, 14, -1, 1))
    ph = np.cumsum(f) / SR
    s = (ph % 1) ** 2 * (1 - ph % 1) * 6 - .5 + breath * r.standard_normal(len(t)) * .5
    return sum(band(s, a, b, 6) * g for a, b, g in ((230, 480, 1.), (850, 1300, .42), (2300, 2900, .16)))


def sob(r):
    """Someone crying who doesn't want to be heard: caught breaths, a long falling note, and a tick under it that's lost its time."""
    d = 6.
    x = np.zeros(int(SR * d))
    k = .3
    for i in range(3):
        q = .12 + .05 * r.random()
        put(x, k, ends(band(noise(r, q), 900, 4200), .05, .03), .35)
        k += q + .1
    n = 1.5
    put(x, k, ends(vowel(r, n, [330, 372, 350, 300, 262, 240]) * np.linspace(1, .25, int(SR * n)), .09, .4), 2.4)
    k += n + .25
    for i in range(int(r.integers(3, 5))):
        q = r.uniform(.16, .24)
        put(x, k, ends(vowel(r, q, [300, 318, 270], .5), .03, .07), 1.8 * (.85 ** i))
        k += q + r.uniform(.12, .2)
    put(x, min(k + .1, d - 1.1), ends(band(noise(r, .9), 700, 3000) * smooth(r, .9, 6, .5, 1), .3, .4), .28)
    c = .1
    while c < d - .1:
        put(x, c, tick(r, 1900), r.uniform(.05, .2))
        c += r.uniform(.33, .82)
    return ends(band(x, 180, 2600), .1, .4)


def engine(r):
    """A small clockwork motor: whirr, pawl and tappets."""
    d = 2.6
    t = T(d)
    f = 47
    x = sum(np.sin(2 * np.pi * f * k * t + r.uniform(0, 6)) / k ** 1.1 for k in range(1, 12)) * (1 + .35 * np.sin(2 * np.pi * f / 4 * t))
    x += band(noise(r, d), 300, 1500) * (.4 + .4 * np.sin(2 * np.pi * f / 2 * t)) * .9
    k = 0.
    while k < d - .06:
        put(x, k, tick(r, r.uniform(1500, 1800)), .55)
        k += 1 / 15.67
    return loop(band(x, 45, 4500))


def horn(r):
    """Two brass notes out of a bulb."""
    d = .75
    t = T(d)
    p = lambda f: sum(np.sin(2 * np.pi * f * k * t) * a for k, a in ((1, .5), (2, 1), (3, .9), (4, .55), (5, .5), (6, .25), (7, .2)))
    e = np.interp(t, [0, .03, .27, .31, .36, .62, .75], [0, 1, .85, .1, 1, .8, 0])
    f = np.where(t < .31, p(349), p(277))
    return ends(np.tanh(f * .5) * e, .004, .05)


def gears(r):
    """A hall of wheels: heavy teeth going by, oil, and a chain somewhere."""
    d = 6.
    t = T(d)
    x = band(noise(r, d), 50, 260) * .8 + np.sin(2 * np.pi * 55 * t) * .25 + np.sin(2 * np.pi * 82.6 * t) * .14
    for per, f, g in ((.75, 96, .7), (.5, 148, .4), (.25, 410, .16), (1.5, 61, .8)):
        k = r.uniform(0, per)
        while k < d - .8:
            put(x, k, band(struck(r, .8, f * r.uniform(.98, 1.02), PLATE, .16), 50, 2600), g * r.uniform(.6, 1))
            k += per
    for k in np.arange(.1, d - .1, .125):
        put(x, k, tick(r, r.uniform(2400, 3600)), r.uniform(.03, .12))
    return loop(x)


def escapement(r):
    """Tick and tock the size of a house."""
    d = 2.4
    x = np.zeros(int(SR * d))
    for at, f, g in ((.05, 132, 1), (1.25, 104, .92)):
        put(x, at, struck(r, 1.05, f, PLATE, .17), g)
        put(x, at, tick(r, 900), 1.2)
        put(x, at + .055, tick(r, 1300), .7)
        put(x, at, band(noise(r, .25), 60, 300) * np.linspace(1, 0, int(SR * .25)) ** 3, 1.6)
    return ends(x, .005, .2)


def mainspring(r):
    """Something wound far too tight for far too long: it groans, one coil slipping on the next."""
    d = 7.
    t = T(d)
    f = 36 + 5 * smooth(r, d, .8, -1, 1)
    ph = np.cumsum(f) / SR * 2 * np.pi
    x = sum(np.sin(ph * k + 2 * np.sin(ph * .5)) / k for k in (1, 2, 3, 4.02, 5.05)) * smooth(r, d, 1.2, .4, 1)
    for i in range(4):
        a, n = .4 + i * 1.6 + r.uniform(0, .5), r.uniform(.7, 1.2)
        m = int(SR * n)
        tt = T(n)[:m]
        q = np.cumsum(np.interp(tt, [0, n * .3, n], [r.uniform(170, 220), r.uniform(240, 330), r.uniform(120, 160)]) * (1 + .1 * smooth(r, n, 40, -1, 1)[:m])) / SR
        put(x, a, ends(band((q % 1) - .5, 150, 1800), .1, .3), .5)
    x += band(noise(r, d), 30, 120) * .7
    return ends(x, 1., 1.4)


def birds(r):
    """The town's sparrows, which are wound: three little phrases, each exactly like the last."""
    d = 3.
    x = np.zeros(int(SR * d))
    base = r.uniform(3100, 3900)
    notes = [(r.uniform(.05, .1), r.uniform(.85, 1.25), r.uniform(.8, 1.3)) for _ in range(5)]
    for rep in range(3):
        k = .1 + rep * .95
        for n, a, b in notes:
            t = T(n)
            f = np.linspace(base * a, base * b, len(t))
            put(x, k, ends(np.sin(2 * np.pi * np.cumsum(f) / SR) * np.sin(np.pi * t / n) ** .6, .004, .01), .8)
            k += n + .035
        put(x, k + .02, tick(r, 4200), .12)
    return ends(x, .02, .1)


def crunch(r):
    """A tooth meets something that isn't brass. Mostly the blow; no bones."""
    d = .9
    x = np.zeros(int(SR * d))
    put(x, 0, struck(r, .85, 88, PLATE, .2), 1)
    put(x, 0, band(noise(r, .22), 60, 500) * np.linspace(1, 0, int(SR * .22)) ** 2, 2.2)
    for k in range(9): put(x, .03 + k * r.uniform(.018, .03), band(noise(r, .03), 500, 2600) * np.linspace(1, 0, int(SR * .03)), r.uniform(.3, .8))
    return ends(x, .001, .15)


def step(r):
    """One of its feet: brass on stone, far too much weight on far too little shoe."""
    x = np.zeros(int(SR * .7))
    put(x, 0, struck(r, .5, r.uniform(196, 224), PLATE, .13), .7)
    put(x, 0, band(noise(r, .12), 50, 260) * np.linspace(1, 0, int(SR * .12)) ** 2, 2)
    put(x, .11, tick(r, r.uniform(700, 900)), .6)
    put(x, .16, band(noise(r, .25), 1200, 5200) * np.linspace(1, 0, int(SR * .25)) ** 2, .12)
    return ends(x, .001, .1)


def spin(r):
    """The bar on its face going round far too fast: a flutter you feel before you hear it."""
    d = 2.6
    t = T(d)
    rate = 17 + 1.5 * np.sin(2 * np.pi * .7 * t)
    p = np.cumsum(rate) / SR
    chop = np.exp(-((p % 1) - .5) ** 2 / .012)
    x = band(noise(r, d), 180, 1300) * chop * 1.5 + np.sin(2 * np.pi * 73 * t) * chop * .9
    x += band(noise(r, d), 2500, 7000) * chop ** 3 * .25
    x += sum(np.sin(2 * np.pi * f * t + r.uniform(0, 6)) for f in (587, 622)) * .035 * (1 + chop)
    return loop(x, .5)


def catch(r):
    """It has you. Every clock in the street strikes at once, wrongly, over a spring let go; then nothing but one tick."""
    d = 2.7
    t = T(d)
    x = np.zeros(len(t))
    for i, f in enumerate((104, 233, 247, 370, 392, 555, 587, 831)): put(x, .012 * i, struck(r, 2.2, f, BELL, .22, .03), .5)
    f = np.interp(t, [0, .5, 1.5, d], [1900, 720, 190, 60])
    ph = np.cumsum(f * (1 + .25 * np.sin(2 * np.pi * 31 * t))) / SR
    x += np.tanh(np.sin(2 * np.pi * ph) * 3) * np.interp(t, [0, .04, 1.2, 1.7, d], [0, 1.1, .8, 0, 0])
    x += band(noise(r, d), 300, 5200) * np.interp(t, [0, .02, .5, 1.6, d], [0, 1.3, .5, 0, 0])
    x = np.tanh(x * .8) * np.interp(t, [0, 1.62, 1.72, d], [1, .8, 0, 0])
    put(x, 2.15, tick(r, 1100), .5)
    return ends(x, .001, .1)


def save(name, x, gain):
    x = x - np.mean(x)
    x = x / (np.max(np.abs(x)) + 1e-9) * gain
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as fh: p = fh.name
    with wave.open(p, "wb") as v:
        v.setnchannels(1); v.setsampwidth(2); v.setframerate(SR)
        v.writeframes((x * 32767).astype(np.int16).tobytes())
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", p, "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", "-c:a", "libvorbis", "-q:a", "4", OUT + name + ".ogg"], check=True)
    os.remove(p)


TABLE = [  # event, subtitle, how many takes, how loud, how far it carries, how it's made
    ("town.thirteen", "A bell, cracked", 1, .95, 640, thirteen), ("town.grind", "Something grinds below", 3, .75, 40, grind), ("town.ticking", "Ticking", 3, .4, 16, ticking),
    ("town.sob", "Someone crying indoors", 3, .5, 28, sob), ("town.engine", "A clockwork motor", 1, .5, 28, engine), ("town.horn", "A horn", 1, .6, 48, horn), ("town.gears", "Gears turn", 2, .7, 40, gears),
    ("town.escapement", "A great tick", 2, .85, 48, escapement), ("town.mainspring", "The mainspring groans", 2, .8, 64, mainspring), ("town.birds", "Birdsong", 4, .35, 24, birds),
    ("town.crunch", "A wheel strikes", 2, .85, 24, crunch), ("hourless.step", "Heavy brass footsteps", 4, .75, 40, step), ("hourless.spin", "Something spins", 1, .6, 24, spin), ("hourless.catch", "Every clock strikes", 1, .95, 32, catch)]
d = json.load(open(R + "sounds.json"))
lang = json.load(open(R + "lang/en_us.json"))
for i, (key, sub, n, gain, far, make) in enumerate(TABLE):
    names = [key.replace(".", "_") + (f"_{k}" if n > 1 else "") for k in range(n)]
    for k, name in enumerate(names): JOBS.append((name, make, gain, 1300 + i * 20 + k))
    d["entity.backrooms." + key] = {"subtitle": "subtitles.backrooms." + key, "sounds": [{"name": "backrooms:clock/" + m, "attenuation_distance": far} for m in names]}
    lang["subtitles.backrooms." + key] = sub
with ThreadPoolExecutor(4) as pool: list(pool.map(lambda j: save(j[0], j[1](np.random.default_rng(j[3])), j[2]), JOBS))
json.dump(d, open(R + "sounds.json", "w"), indent=1)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1)
print(len(JOBS), "town sounds")
