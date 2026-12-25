#!/usr/bin/env python3
"""Level Fun's sounds [24 Dec], synthesised from what makes them (rubber, vinyl, plastic, tin, breath) and placed in rooms worked out by tools/acoustics/room.py. The three tunes (the party song on the
speakers, what they sing, the music box) are this mod's own. Nothing is a recording.

    python3 tools/make_fun_sounds.py [name ...]
"""
import os
import sys

ONLY = set(sys.argv[1:])
_H = os.path.dirname(os.path.abspath(__file__))
exec(open(os.path.join(_H, "make_home_sounds.py")).read().split("# ---------------------------------------------------------------- what goes on all the time")[0].replace("__file__", repr(os.path.join(_H, "make_home_sounds.py"))))

_S = open(os.path.join(_H, "make_home_sounds.py")).read()
for _d in ("def bell(", "def creak("): exec(_d + _S.split(_d)[1].split("\n\n\n")[0])                 # the bell and the creak from the same place
rng = np.random.default_rng(2412)
PARTY, HALL_, HANGAR, KITCH, PADDED = AC.Room(12, 10, 4, "plaster", "carpet"), AC.Room(22, 3, 4, "plaster", "carpet"), AC.Room(34, 28, 16, "plaster", "carpet"), AC.Room(16, 12, 4, "tile"), AC.Room(9, 5, 3, "plaster", "carpet")
E = {}


def takes(name, k, sub, fn, gain=.7):
    global rng
    E[name] = (k, sub)
    if ONLY and name not in ONLY: return
    rng = np.random.default_rng(sum(ord(c) * (q + 3) for q, c in enumerate(name)))
    for i in range(k):
        x = np.asarray(fn(i), float).copy()
        m = min(len(x) // 4, int(.03 * SR))
        x[-m:] *= np.linspace(1, 0, m)
        save("fun", f"{name}_{i + 1}", x, gain)


def seq(*xs, sec=1.0, where=PARTY, seed=0, far=False):
    x = np.zeros(int(sec * SR))
    for y, s, g in xs: put(x, y, s, g)
    return at(x, where, far=far, seed=seed)


def env(m, a, d):
    t = np.arange(m) / SR
    return np.minimum(1, t / a) * np.exp(-t * d)


def squeak(f0, f1, sec, rough=.35):
    """Rubber catching and letting go: a buzzing pitch that slides, through whatever it's stretched over."""
    m = int(sec * SR); t = np.arange(m) / SR
    f = np.linspace(f0, f1, m) * (1 + .05 * slow(m, 17) + .02 * slow(m, 60))
    ph = np.cumsum(f) / SR
    x = (np.mod(ph, 1) - .5) * (1 - rough + rough * (slow(m, 80) > 0))
    return bp(x, 350, 5200, 2) * np.sin(np.pi * np.minimum(1, t / sec)) ** .5


def ball(f):
    m = int(.05 * SR)
    return (np.sin(2 * np.pi * f * t_(.05)[:m]) + .5 * np.sin(2 * np.pi * f * 1.73 * t_(.05)[:m])) * np.exp(-t_(.05)[:m] * 130) + noise(m, 1200, 6500) * np.exp(-t_(.05)[:m] * 300) * .5


def balls(sec, count, g=1.0):
    x = np.zeros(int(sec * SR))
    for s in np.sort(rng.beta(1.4, 2.2, count)) * (sec - .1): put(x, ball(rng.uniform(700, 1700)), s, g * rng.uniform(.15, 1) ** 1.5)
    return x + bp(noise(len(x), 500, 3800), 500, 3800) * .05 * np.sin(np.pi * np.arange(len(x)) / len(x))


VOWEL = {"a": ((730, 90, 1), (1090, 110, .55), (2440, 160, .25)), "o": ((480, 80, 1), (820, 90, .5), (2400, 160, .12)), "u": ((330, 70, 1), (850, 90, .25), (2250, 160, .06)), "e": ((530, 80, 1), (1840, 120, .4), (2480, 160, .25)), "m": ((260, 60, 1), (1000, 140, .08), (2200, 200, .04))}


def voice(f, sec, vowel="m", breath=.05, a=.03, child=1.0, wob=.012):
    """A throat: pulses through a mouth of a certain shape. (No words, ever.)"""
    m = int(sec * SR); t = np.arange(m) / SR
    f = np.asarray(f, float)
    if f.ndim and len(f) != m: f = np.interp(np.linspace(0, 1, m), np.linspace(0, 1, len(f)), f)      # (a sample short or long)
    fr = np.broadcast_to(f, m) * (1 + wob * np.sin(2 * np.pi * 5.1 * t + rng.random() * 6) * np.minimum(1, t / .4) + .008 * slow(m, 7) + .004 * slow(m, 40))
    ph = np.cumsum(fr) / SR
    p = np.mod(ph, 1); src = np.where(p < .6, np.sin(np.pi * p / .6) ** 2, 0); src = np.diff(src, prepend=0) * 14 + noise(m, 300, 6000) * breath * (.5 + src)
    y = sum(bp(src, max(60, c * child - w * 1.6), c * child + w * 1.6, 2) * g for c, w, g in VOWEL[vowel])
    return y * np.minimum(1, t / a) * np.minimum(1, (sec - t) / min(.08, sec / 3))


def speaker(x, bad=1.0):
    """A cheap ceiling speaker: no bass, no top, and it breaks up when it's loud."""
    x = x / (np.abs(x).max() + 1e-9)
    y = np.tanh(bp(x, 330, 3600, 3) * 2.6 * bad) + noise(len(x), 1500, 4200) * .012
    return bp(y, 300, 4200, 2)


NOTE = lambda n: 440 * 2 ** ((n - 69) / 12)


def organ(n, sec, k=0):
    t = t_(sec); f = NOTE(n) * (1 + .004 * np.sin(2 * np.pi * 5.6 * t))
    ph = 2 * np.pi * np.cumsum(f) / SR
    return (np.sin(ph) + .5 * np.sin(2 * ph) + .35 * np.sin(3 * ph) + .2 * np.sign(np.sin(ph))) * np.minimum(1, t / .008) * np.exp(-t * (2.2 if k else 1.1)) * np.minimum(1, (sec - t) / .02)


# the party song: this mod's own, in F, eight bars that come round with a different tail. (note, beats); 0 a rest
TUNE = [(72, .5), (74, .5), (77, 1), (74, .5), (72, .5), (69, 1), (70, .5), (72, .5), (70, .5), (67, .5), (65, 1), (0, 1),
        (72, .5), (74, .5), (77, 1), (79, .5), (81, .5), (77, 1), (79, .5), (77, .5), (74, .5), (76, .5), (77, 1), (0, 1)]
CHORD = [(53, 57, 60), (53, 57, 60), (58, 62, 65), (60, 64, 67), (53, 57, 60), (62, 65, 69), (55, 58, 62), (60, 64, 67)]


def song(sec, bpm=132, sag=.0):
    b = 60 / bpm; x = np.zeros(int(sec * SR)); s = 0; k = 0
    while s < sec - .1:
        n, d = TUNE[k % len(TUNE)]
        if n: put(x, organ(n + (12 if (k // len(TUNE)) % 3 == 2 else 0), d * b * .92), s, .5)
        s += d * b; k += 1
    q = 0
    while q * b < sec - .3:
        c = CHORD[q // 2 % 8]
        if q % 2 == 0: put(x, organ(c[0] - 12, b * .7, 1), q * b, .7); put(x, thud(58, .2), q * b, .7)
        else:
            for n in c: put(x, organ(n + 12, b * .35, 1), q * b, .22)
            put(x, noise(int(.09 * SR), 1400, 7000) * np.exp(-t_(.09) * 45), q * b, .5)
        put(x, noise(int(.03 * SR), 5000, 11000) * np.exp(-t_(.03) * 160), (q + .5) * b, .25)
        q += 1
    if sag:                                                               # the tape isn't well
        t = np.arange(len(x)) / SR; w = np.cumsum(1 + sag * np.sin(2 * np.pi * .43 * t) + sag * .6 * slow(len(x), .7)); x = np.interp(w * (len(x) - 1) / w[-1], np.arange(len(x)), x)
    return x


# what they sing: slow, in three, and nobody quite agrees where the note is
HYMN = [(60, 1.5), (62, .5), (64, 1), (67, 2), (64, 1), (65, 1.5), (64, .5), (62, 1), (60, 3), (64, 1.5), (65, .5), (67, 1), (72, 2), (69, 1), (67, 1.5), (65, .5), (62, 1), (64, 3)]


def sing(sec, voices=9, beat=.62, start=0):
    x = np.zeros(int(sec * SR))
    for v in range(voices):
        off, late, low, vow = rng.normal(0, .28), rng.uniform(0, .16), rng.choice((0, 0, 0, -12, 12)), rng.choice(list("amoue"))
        s, k = late, start
        while s < sec - .2:
            n, d = HYMN[k % len(HYMN)]
            L_ = min(d * beat * rng.uniform(.88, 1.0), sec - s - .05)
            if L_ > .12: put(x, voice(NOTE(n + low + off + rng.normal(0, .18)), L_, vow, .08, .06, 1.08 if low == 12 else .94), s, .3 * rng.uniform(.6, 1))
            s += d * beat; k += 1
    return x


def music_box(i):
    tune = [(76, 1), (72, 1), (79, 2), (77, 1), (74, 1), (72, 2), (71, 1), (74, 1), (69, 2), (71, 1), (67, 3)]
    x = np.zeros(int(9.5 * SR)); s = .1; b = .33 + i * .02
    for k, (n, d) in enumerate(tune[i % 3:]):
        f = NOTE(n + 12) * (1 + rng.normal(0, .002)); sec = 1.8
        put(x, sum(np.sin(2 * np.pi * f * r * t_(sec)) * np.exp(-t_(sec) * dd) * g for r, dd, g in ((1, 2.6, 1), (2.9, 7, .25), (6.1, 16, .15))) + pad(tick(.01, 3000, 9000, 500) * .12, sec), s, .5)
        s += d * b * (1 + k * .012)                                       # running down
    t = np.arange(len(x)) / SR; w = np.cumsum(1 + .012 * np.sin(2 * np.pi * .6 * t) + .008 * slow(len(x), 2)); x = np.interp(w * (len(x) - 1) / w[-1], np.arange(len(x)), x)
    return at(x, HANGAR, seed=i)


def laugh(f, count, child=1.35, vowel="a", rate=5.4, fall=.75):
    x = np.zeros(int((count / rate + .5) * SR)); s = .03
    for k in range(count):
        d = 1 / rate * rng.uniform(.85, 1.2); g = f * (1 - (1 - fall) * k / count) * rng.uniform(.95, 1.06)
        put(x, noise(int(.05 * SR), 900, 5000) * np.sin(np.pi * t_(.05) / .05) * .10, s, 1)
        put(x, voice(np.linspace(g * 1.12, g * .9, int(d * .62 * SR)), int(d * .62 * SR) / SR, vowel, .16, .012, child), s + .03, 1 - .5 * k / count)
        s += d
    return x


def kazoo(sec, f=310, up=1.3):
    m = int(sec * SR); t = np.arange(m) / SR
    g = np.interp(t, [0, .08, sec * .75, sec], [f * .7, f * up, f * up * 1.02, f * .8])
    ph = np.cumsum(g * (1 + .01 * slow(m, 9))) / SR
    x = np.sin(2 * np.pi * ph); x = np.sign(x) * np.abs(x) ** .3 + .5 * (np.mod(ph * 2, 1) - .5)
    return bp(x, 420, 5200, 2) * np.minimum(1, np.minimum(t / .03, (sec - t) / .06)) * (.85 + .15 * slow(m, 25))


def pop(i, g=1.0):
    m = int(.12 * SR)
    return noise(m, 200, 11000) * np.exp(-t_(.12) * 70) * g + pad(thud(rng.uniform(150, 210), .1), .12) * .8 * g


def sticky(i):
    x = np.zeros(int(.42 * SR)); put(x, thud(rng.uniform(80, 105), .16), .01, .5); put(x, noise(int(.09 * SR), 700, 3600) * np.exp(-t_(.09) * 35), .012, .35)
    put(x, squeak(rng.uniform(500, 760), rng.uniform(820, 1150), rng.uniform(.06, .11)), rng.uniform(.10, .16), .33)
    return at(x, HALL_, seed=i)


def door(i): return seq((tick(.04, 700, 3600, 100), .02, .7), (creak(i)[: int(.5 * SR)], .1, .35), (knock(rng.uniform(95, 130), .3, 16), .62 + .05 * rng.random(), .9), sec=1.2, where=HALL_, seed=i)


def rattle(i):
    x = np.zeros(int(.95 * SR)); s = .02
    for k in range(rng.integers(5, 8)): put(x, knock(rng.uniform(120, 160), .16, 34), s, rng.uniform(.5, 1)); put(x, tick(.04, 1500, 6000, 110), s + .015, .7); s += rng.uniform(.07, .14)
    return at(x, HALL_, seed=i)


def forced(i):
    x = np.zeros(int(3.4 * SR))
    put(x, squeak(180, 520, 1.0, .7), .0, .9); put(x, squeak(900, 1900, .8, .5), .25, .4)
    for s in (1.02, 1.09, 1.21): put(x, knock(90, .5, 8), s, 1.2)
    put(x, noise(int(.5 * SR), 200, 7000) * np.exp(-t_(.5) * 9), 1.03, .9)
    for f, s in ((523, 1.1), (739, 1.16), (311, 1.3)): put(x, bell(f, 2.0), s, .28)       # everything on the wall comes down
    return at(x, HALL_, seed=i)


def scream(i):
    sec = 1.5; m = int(sec * SR); t = np.arange(m) / SR; f = np.interp(t, [0, .15, 1.1, sec], [340, 900, 1040, 500])
    x = voice(f, sec, "a", .5, .02, 1.25, .05) + voice(f * 1.51, sec, "e", .5, .02, 1.3, .06) * .7 + squeak(1200, 2300, sec, .8) * .5
    return at(np.tanh(x / np.abs(x).max() * 3), HALL_, seed=i)


def goer_laugh(i): return at(laugh(rng.uniform(190, 260), rng.integers(5, 10), 1.15, "ae"[i % 2], rng.uniform(4.2, 5.4), .96) + 0, HALL_, seed=i)


def far(x, where=PARTY, i=0): return at(x, where, far=True, seed=i)


def crowd(i): x = np.zeros(int(4.5 * SR)); [put(x, laugh(rng.uniform(330, 460), rng.integers(4, 9), 1.5, rng.choice(list("ae"))), rng.uniform(0, 1.8), rng.uniform(.4, 1)) for _ in range(4)]; return far(x, PARTY, i)


def run(i):
    x = np.zeros(int(3.2 * SR)); s = .05
    for k in range(rng.integers(9, 14)): put(x, thud(rng.uniform(95, 130), .13), s, rng.uniform(.5, 1)); s += rng.uniform(.15, .21)
    return far(x, HALL_, i)


def arcade(i):
    x = np.zeros(int(1.7 * SR)); base = rng.choice((57, 60, 62))
    for k, d in enumerate(rng.permutation([0, 4, 7, 12, 16, 9])): f = NOTE(base + 12 + d); t = t_(.12); put(x, np.sign(np.sin(2 * np.pi * f * t)) * np.exp(-t * 9) * .4, .05 + k * .13, 1)
    put(x, np.sign(np.sin(2 * np.pi * np.cumsum(np.linspace(900, 160, int(.5 * SR))) / SR)) * np.exp(-t_(.5) * 4), .9, .3)
    return at(speaker(x, .8), PARTY, seed=i)


def drum(i):
    t = t_(.5)
    return seq((np.sin(2 * np.pi * np.cumsum(105 + 60 * np.exp(-t * 30)) / SR) * np.exp(-t * 11), .01, 1), (noise(int(.14 * SR), 900, 7000) * np.exp(-t_(.14) * 30), .012, .4 if i % 2 else .1), sec=.8, seed=i)


def rush(i):
    m = int(1.8 * SR); t = np.arange(m) / SR
    return noise(m, 300, 6500) * np.interp(t, [0, 1.1, 1.8], [0, 1, 0]) ** 2 * .5 + sum(np.sin(2 * np.pi * np.cumsum(np.linspace(f, f * 1.6, m)) / SR) * .12 for f in (220, 331, 442)) * np.interp(t, [0, 1.2, 1.8], [0, 1, 0]) + pad(np.concatenate([np.zeros(int(.4 * SR)), thud(62, .2), np.zeros(int(.12 * SR)), thud(58, .2), np.zeros(int(.3 * SR)), thud(64, .2)]), 1.8) * .9


def crash(i):
    m = int(2.2 * SR); t = np.arange(m) / SR
    return bp(noise(m, 80, 1400), 80, 1400) * np.exp(-t * 1.3) * .5 + sum(np.sin(2 * np.pi * np.cumsum(np.linspace(f, f * .45, m)) / SR) * .2 for f in (330, 247, 165)) * np.exp(-t * 1.1) + pad(thud(44, .9), 2.2)


def loops():
    global rng
    m = int(24 * SR); t = np.arange(m) / SR
    def one(name, sub, gain, fn):
        E["@" + name] = (1, sub)
        if ONLY and name not in ONLY: return
        global rng
        rng = np.random.default_rng(len(name) * 97 + ord(name[0])); save("ambience", "fun_" + name, fn(), gain, loop=True)
    def lights():
        buzz = sum(np.sin(2 * np.pi * 120 * k * t + k * k) / k ** 1.1 for k in range(1, 14)) * (.7 + .3 * slow(m, 1.2)) * .05
        x = buzz + noise(m, 2400, 6500) * .006 * (1 + np.sin(2 * np.pi * 120 * t))
        for _ in range(16): put(x, tick(.02, 2000, 8000, 260), rng.uniform(.5, 23), rng.uniform(.03, .10))
        return at(x, HALL_)[:m]
    def hall():
        x = bp(speaker(song(24, 126, .012), .9), 90, 620, 3) * .10 * (.55 + .45 * slow(m, .12)) + noise(m, 60, 420) * .05 * (.7 + .3 * slow(m, .3))
        return at(x[:m], HALL_)[:m]
    def play():
        fan = noise(m, 70, 900) * .09 * (.8 + .2 * slow(m, .6)) + motor(m, 47, .035) + motor(m, 71, .018)
        for _ in range(14): put(fan, squeak(rng.uniform(260, 420), rng.uniform(380, 700), rng.uniform(.1, .3), .5), rng.uniform(.5, 23), rng.uniform(.04, .12))
        return at(fan, HANGAR)[:m]
    def kitchen():
        x = motor(m, 56, .07) + noise(m, 140, 1500) * .02
        for _ in range(22): put(x, tick(.03, 1300, 5200, 150), rng.uniform(.5, 23), rng.uniform(.04, .14))
        for _ in range(7): put(x, bell(rng.uniform(900, 1900), 1.0), rng.uniform(1, 22), rng.uniform(.008, .03))
        return at(x, KITCH)[:m]
    def smoke():
        x = noise(m, 90, 1100) * .09 * (.5 + .5 * slow(m, .5)) + noise(m, 2500, 7000) * .012 * (.5 + .5 * slow(m, .9))
        return at(x, PADDED)[:m]
    one("hum", "Party lights buzz", .24, lights); one("hall", "Music, somewhere", .26, hall); one("play", "Blowers run", .34, play); one("kitchen", "Ovens tick", .3, kitchen); one("smoke", "Something leaks from a crack", .28, smoke)


loops()
takes("balls", 10, "Plastic balls shift", lambda i: at(balls(rng.uniform(.5, .9), rng.integers(14, 30)), PADDED, seed=i), .5)
takes("under", 4, "Balls close over", lambda i: bp(at(balls(1.8, 90) + pad(thud(60, .5), 1.8) * .5, PADDED, seed=i), 60, 900, 2), .6)
takes("pop", 6, "A balloon pops", lambda i: at(pad(pop(i), .5), PARTY, seed=i), .9)
takes("rattle", 6, "Doors rattle", rattle, .7)
takes("forced", 3, "Doors are forced", forced, .95)
takes("clunk", 6, "A lock turns", lambda i: seq((tick(.04, 600, 3200, 90), .01, .8), (knock(rng.uniform(150, 210), .2, 24), .05, .8), sec=.6, where=HALL_, seed=i), .6)
takes("ticket", 3, "A machine takes a ticket", lambda i: seq((motor(int(.6 * SR), 74, .3) * np.sin(np.pi * t_(.6) / .6), .02, 1), (tick(.03, 900, 5000, 120), .66, .8), (bell(1318, 1.0), .8, .35), (noise(int(.18 * SR), 1500, 6000) * np.sin(np.pi * t_(.18) / .18), 1.0, .3), sec=1.8, seed=i), .55)
takes("door", 6, "A party door opens", door, .6)
takes("horn", 6, "A party horn", lambda i: at(pad(kazoo(rng.uniform(.5, .9), rng.uniform(240, 330)), 1.1), PARTY, seed=i), .55)
takes("music_box", 6, "A music box, somewhere", music_box, .4)
takes("kazoo", 6, "A party horn blares", lambda i: at(pad(kazoo(rng.uniform(.8, 1.2), 300, 1.5), 1.5), HALL_, seed=i), .85)
takes("jukebox", 2, "A jukebox plays", lambda i: at(speaker(song(28, 132 + 8 * i, .004), .7) * np.minimum(1, np.minimum(np.arange(int(28 * SR)) / SR / .1, (28 - np.arange(int(28 * SR)) / SR) / 1.5)), PARTY, seed=i), .7)
takes("drum", 6, "A drum is hit", drum, .7)
takes("arcade", 6, "An arcade machine wakes", arcade, .45)
takes("net", 3, "A net gives", lambda i: seq((squeak(240, 150, .35, .8), .0, .6), (noise(int(.3 * SR), 300, 2600) * np.exp(-t_(.3) * 9), .2, .5), sec=.9, where=PADDED, seed=i), .6)
takes("rush", 3, "Your heart races", rush, .55)
takes("crash", 3, "Everything slows", crash, .6)
takes("eat", 6, "Paper tears", lambda i: seq(*[(noise(int(.05 * SR), 1200, 7500) * np.exp(-t_(.05) * 60), .01 + k * rng.uniform(.03, .06), rng.uniform(.3, 1)) for k in range(rng.integers(6, 11))], sec=.8, seed=i), .45)
takes("party", 1, "They are singing", lambda i: at(sing(30, 12) + pad(speaker(song(30, 96, .01), .6), 30) * .10, PARTY, seed=i), .9)
takes("party_stop", 1, "The singing stops", lambda i: at(pad(voice(NOTE(64), .16, "a", .1), 1.6) + pad(np.concatenate([np.zeros(int(.17 * SR)), knock(70, .5, 9)]), 1.6), PARTY, seed=i), .7)
takes("goer_step", 10, "Something sticky walks", sticky, .5)
takes("goer_laugh", 8, "A Partygoer giggles", goer_laugh, .6)
takes("goer_hum", 6, "A Partygoer hums", lambda i: at(sing(3.6, 1, .5, (0, 5, 9, 12, 2, 7)[i]), HALL_, seed=i), .45)
takes("goer_breath", 6, "A balloon is twisted", lambda i: seq((squeak(rng.uniform(420, 620), rng.uniform(700, 980), rng.uniform(.3, .6), .6), .02, .7), (noise(int(.6 * SR), 400, 3000) * np.sin(np.pi * t_(.6) / .6), .3, .14), sec=1.2, where=HALL_, seed=i), .4)
takes("goer_scream", 4, "A Partygoer shrieks", scream, .95)
takes("goer_hurt", 6, "A Partygoer squeals", lambda i: seq((squeak(rng.uniform(600, 800), rng.uniform(1200, 1700), .28, .6), .0, 1), (voice(rng.uniform(330, 420), .25, "e", .3, .01, 1.2), .02, .7), sec=.6, where=HALL_, seed=i), .65)
takes("goer_death", 3, "A Partygoer lets go of its air", lambda i: seq((squeak(1300, 210, 1.7, .75) * np.linspace(1, .4, int(1.7 * SR)), .0, 1), (noise(int(1.6 * SR), 300, 2400) * np.exp(-t_(1.6) * 1.6), .05, .3), sec=2.2, where=HALL_, seed=i), .7)
takes("goer_wave", 6, "A party horn, once", lambda i: at(pad(kazoo(rng.uniform(.25, .4), rng.uniform(260, 340), 1.2), .8), HALL_, seed=i), .4)
takes("pooper", 8, "Somebody talks through a mask", lambda i: at(bp(np.concatenate([voice(np.linspace(rng.uniform(105, 125), rng.uniform(88, 104), int(d * SR)), int(d * SR) / SR, v, .12, .02, .92) for d, v in zip(rng.uniform(.10, .22, rng.integers(3, 7)), rng.permutation(list("aoeuam")))]), 120, 1100, 2), PADDED, seed=i), .55)
takes("far_laugh", 8, "Children laugh, somewhere", crowd, .5)
takes("far_pop", 6, "A balloon pops, somewhere", lambda i: far(pad(pop(i), .6), PARTY, i), .5)
takes("far_song", 3, "Singing, somewhere", lambda i: far(sing(9, 7, .6, i * 6), PARTY, i), .5)
takes("far_run", 6, "Small feet run by", run, .5)
takes("far_music", 6, "Party music, somewhere", lambda i: far(speaker(song(7, 120 + 6 * i, .01)) * np.minimum(1, np.minimum(np.arange(int(7 * SR)) / SR / 1.2, (7 - np.arange(int(7 * SR)) / SR) / 1.2)), PARTY, i), .45)

S = R + "sounds.json"
d = json.load(open(S))
lang = json.load(open(R + "lang/en_us.json"))
for k, (c, s) in E.items():
    if k[0] == "@":
        k = k[1:]
        d["ambient.backrooms.fun." + k] = {"subtitle": "subtitles.backrooms.fun.amb." + k, "sounds": [{"name": "backrooms:ambience/fun_" + k, "stream": True}]}
        lang["subtitles.backrooms.fun.amb." + k] = s
    else:
        d["fun." + k] = {"subtitle": "subtitles.backrooms.fun." + k, "sounds": [{"name": f"backrooms:fun/{k}_{i + 1}", "stream": True} if k in ("party", "jukebox") else f"backrooms:fun/{k}_{i + 1}" for i in range(c)]}
        lang["subtitles.backrooms.fun." + k] = s
json.dump(d, open(S, "w"), indent=1)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1, ensure_ascii=False)
print(len(E), "sounds")
