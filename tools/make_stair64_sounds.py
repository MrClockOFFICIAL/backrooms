#!/usr/bin/env python3
"""The endless staircase's sounds [25 Dec], synthesised from what makes them (air over edges, grit under a boot, slabs dragging, cables, ice) and placed in rooms worked out by tools/acoustics/room.py:
the shaft is bare concrete tens of metres across, so everything in it goes on for seconds. Nothing is a recording.

    python3 tools/make_stair64_sounds.py [name ...]
"""
import os
import sys

_A = sys.argv
ONLY_ = set(_A[1:])
_H = os.path.dirname(os.path.abspath(__file__))
sys.argv = _A[:1]
exec(open(os.path.join(_H, "make_fun_sounds.py")).read().split("def loops():")[0].replace("__file__", repr(os.path.join(_H, "make_fun_sounds.py"))))
ONLY = ONLY_
E = {}
SHAFT, HALL64, CAB, CELL = AC.Room(40, 40, 30, "concrete", clutter=.14), AC.Room(50, 50, 14, "concrete", clutter=.10), AC.Room(2.4, 2.4, 2.6, "plaster", "concrete", clutter=.2), AC.Room(7, 5, 3, "concrete")
_IR = {}


_put = put


def put(x, y, s, g=1.0):
    """The same, but what falls outside is left out."""
    if 0 <= s < len(x) / SR - .001: _put(x, y, s, g)


def in_(x, where, wet=.5, tail=3.0, metres=0, seed=1):
    """In one of those, with as much of its tail kept as is worth hearing; metres: how much air the treble has to get through first."""
    x = np.asarray(x, float)
    if metres: x = AC.air_absorb(x, metres)
    k = (id(where), seed)
    if k not in _IR:
        ir = AC.impulse_response(where, src=(where.w * .3, where.d * .35, 1.0), mic=(where.w * .55, where.d * .6, 1.6), seed=seed)
        _IR[k] = ir / np.sqrt(np.sum(ir ** 2))
    m = len(x) + int(tail * SR)
    y = fftconvolve(x, _IR[k])[:m]
    y = np.concatenate([y, np.zeros(m - len(y))]) * wet
    y[:len(x)] += x * (1 - wet)
    f = int(tail * SR * .7)
    if not f: return y
    y[-f:] *= np.linspace(1, 0, f) ** 1.6
    return y


def takes(name, k, sub, fn, gain=.7):
    global rng
    E[name] = (k, sub)
    if ONLY and name not in ONLY: return
    rng = np.random.default_rng(sum(ord(c) * (q + 7) for q, c in enumerate(name)))
    for i in range(k):
        x = np.asarray(fn(i), float).copy()
        m = min(len(x) // 4, int(.08 * SR))
        x[-m:] *= np.linspace(1, 0, m)
        save("stair", f"{name}_{i + 1}", x, gain)


def loop(name, sub, gain, fn, sec=28):
    global rng
    E["@" + name] = (1, sub)
    if ONLY and name not in ONLY: return
    rng = np.random.default_rng(len(name) * 89 + ord(name[0]))
    save("ambience", "stair_" + name, fn(int(sec * SR)), gain, loop=True)


def whistle(m, lo, hi, q=.06):
    """Air finding an edge: a narrow band of noise that wanders with how hard it blows. No note in it, only a colour."""
    k = 6; x = np.zeros(m); w = np.clip(.5 + .5 * slow(m, .35), 0, 1)
    for j in range(k):
        f = lo * (hi / lo) ** (j / (k - 1))
        x += noise(m, f * (1 - q), f * (1 + q)) * np.exp(-((w - j / (k - 1)) / .16) ** 2)
    return x * (.3 + .7 * w) ** 2


def boom(m):
    """Low, in the hollow of the pillars."""
    return noise(m, 24, 70) * (.4 + .6 * np.clip(.5 + .5 * slow(m, .18), 0, 1)) + noise(m, 60, 140) * .3 * np.clip(slow(m, .3), 0, 1)


def breeze(m):
    a = np.clip(.55 + .45 * slow(m, .16), .1, 1)
    return in_(noise(m, 90, 900) * .10 * a + noise(m, 700, 3200) * .018 * a ** 2 + whistle(m, 380, 1150) * .035 * a + boom(m) * .10, SHAFT, .75, 0)[:m]


def moan(m):
    a = np.clip(.5 + .5 * slow(m, .11), .08, 1)
    return in_(boom(m) * .16 + whistle(m, 95, 240, .09) * .13 * a + noise(m, 60, 420) * .07 * a, SHAFT, .85, 0)[:m]


def howl(m):
    a = np.clip(.62 + .4 * slow(m, .3), .2, 1.1); b = 1 + .35 * slow(m, 6)
    return in_((noise(m, 120, 1700) * .15 * b + noise(m, 1500, 6500) * .035 * a) * a + whistle(m, 520, 1900, .05) * .085 * a + whistle(m, 260, 760, .07) * .06 + boom(m) * .13, SHAFT, .5, 0)[:m]


def hush(m):
    """What it's like inside the mist: close, soft, and very nearly breathing."""
    t = np.arange(m) / SR; T = m / SR / 7
    b = .5 - .5 * np.cos(2 * np.pi * t / T + .5 * slow(m, .1))
    return noise(m, 300, 2400) * .05 * (.35 + .65 * b) + noise(m, 2200, 7000) * .012 * b + noise(m, 90, 380) * .03


def hall(m):
    x = noise(m, 30, 160) * .07 * (.7 + .3 * slow(m, .15)) + noise(m, 160, 900) * .008
    t = np.arange(m) / SR
    x += (np.sin(2 * np.pi * 50 * t) + .4 * np.sin(2 * np.pi * 100 * t + 1) + .2 * np.sin(2 * np.pi * 150 * t + 2)) * .004 * np.clip(.5 + .5 * slow(m, .2), 0, 1)      # cables, somewhere
    for _ in range(4): put(x, tick(.04, 300, 2200, 90), rng.uniform(1, m / SR - 3), rng.uniform(.01, .03))
    return in_(x, HALL64, .85, 0)[:m]


def hot(m):
    """Heat coming off concrete: a dry roar a long way down, and the slab ticking as it grows."""
    x = noise(m, 50, 420) * .13 * (.8 + .2 * slow(m, 1.2)) + noise(m, 400, 1500) * .03 * (.6 + .4 * slow(m, .5))
    for _ in range(22): put(x, tick(.03, 900, 5200, 170), rng.uniform(.3, m / SR - 1), rng.uniform(.02, .08))
    return in_(x, HALL64, .5, 0)[:m]


def snow(m):
    a = np.clip(.6 + .4 * slow(m, .4), .15, 1)
    x = noise(m, 2600, 9000) * .05 * a + noise(m, 500, 2600) * .03 * a
    for _ in range(900): put(x, tick(.006, 3500, 10000, 700), rng.uniform(0, m / SR - .1), rng.uniform(.01, .07))
    return in_(x, SHAFT, .35, 0)[:m]


def rain(m):
    x = noise(m, 1100, 8200) * .035 * (.85 + .15 * slow(m, .5))
    for _ in range(2200): put(x, tick(.012, 900, 6500, 380), rng.uniform(0, m / SR - .1), rng.uniform(.02, .16) ** 1.3)
    return in_(x, SHAFT, .5, 0)[:m]


def lift_ride(m):
    t = np.arange(m) / SR
    x = motor(m, 41, .10, .01) + motor(m, 83, .035, .01) + noise(m, 60, 520) * .07 * (.8 + .2 * slow(m, 1.5))
    x += noise(m, 900, 3200) * .02 * (.5 + .5 * slow(m, 5))                                                  # the cables, running
    s = .4
    while s < m / SR - .4: put(x, tick(.05, 200, 1700, 90), s, rng.uniform(.07, .13)); put(x, tick(.04, 300, 2200, 110), s + .07, rng.uniform(.04, .08)); s += rng.uniform(.68, .78)       # guide rail joints
    return in_(x, CAB, .4, 0)[:m]


# ---------------------------------------------------------------- one at a time

def boot(i, hard=1.0):
    """Heel, then the ball of the foot, on gritty concrete."""
    x = np.zeros(int(.42 * SR)); g = rng.uniform(.8, 1.1)
    for s, a, f in ((.004, 1.0, rng.uniform(92, 124)), (rng.uniform(.075, .11), .55, rng.uniform(130, 175))):
        put(x, np.sin(2 * np.pi * f * t_(.08)) * np.exp(-t_(.08) * 62), s, a * .75 * hard)
        put(x, noise(int(.05 * SR), 350, 2600) * np.exp(-t_(.05) * 105), s, a * .55 * g)
        for _ in range(rng.integers(6, 13)): put(x, tick(.008, 1700, 8500, 620), s + abs(rng.normal(0, .03)), a * rng.uniform(.05, .26))
    return x


def step(i): return in_(boot(i), SHAFT, .32, 2.6, seed=1 + i % 3)


def crunch(i):
    x = np.zeros(int(.5 * SR))
    for _ in range(70): put(x, tick(.012, 1200, 7800, 420), .01 + rng.beta(1.3, 2.6) * .32, rng.uniform(.05, .5) ** 1.4)
    put(x, noise(int(.2 * SR), 240, 1300) * np.exp(-t_(.2) * 21), .01, .35)
    return in_(x, SHAFT, .25, 1.6, seed=1 + i % 3)


def gust(i):
    """From far off, streaming, and then on you: three seconds' warning, the push, and gone past."""
    m = int(6.2 * SR); t = np.arange(m) / SR
    up = np.where(t < 3, (t / 3) ** 2.4, np.where(t < 4.2, 1, np.exp(-(t - 4.2) * 2.3)))
    buf = 1 + .6 * np.clip(slow(m, 9), -1, 1) * np.clip((t - 2.2) / .9, 0, 1) * np.exp(-np.clip(t - 4.2, 0, 9) * 2)
    near, far_ = noise(m, 110, 1500) * buf, noise(m, 90, 520)
    x = near * up * .5 + far_ * np.sqrt(up) * .16 + noise(m, 1400, 6500) * up ** 2 * .17 * buf + whistle(m, 420, 1600, .05) * up * .22 + noise(m, 26, 90) * up * .35 * buf
    return in_(x * np.minimum(1, t / .15), SHAFT, .35, 1.8, seed=1 + i % 3)


def drag(sec, i):
    """A slab moving that has nothing to move on: stick and slip, very slow and very heavy, with grit let go of."""
    m = int(sec * SR); t = np.arange(m) / SR; e = np.clip(np.minimum(t / .5, (sec - t) / .35), 0, 1)
    f = np.cumsum(rng.uniform(17, 27) * (1 + .3 * slow(m, 2.5))) / SR
    snaps = np.maximum(np.diff(np.floor(f), prepend=0), 0) * rng.uniform(.4, 1, m)
    body = sum(np.sin(2 * np.pi * q * t_(.12) + q) * np.exp(-t_(.12) * d) * a for q, d, a in ((rng.uniform(48, 62), 26, 1), (rng.uniform(120, 160), 45, .5), (rng.uniform(300, 420), 80, .25)))
    x = fftconvolve(snaps, body)[:m] * .55 + noise(m, 90, 700) * .20 * (.55 + .45 * slow(m, 11)) + noise(m, 700, 3200) * .05 * np.clip(slow(m, 7), 0, 1.4)
    x = x * e
    for _ in range(26): put(x, tick(.01, 1500, 7200, 520), rng.uniform(.2, sec - .1), rng.uniform(.02, .14))
    return x


def grind(i): return in_(drag(rng.uniform(2.2, 2.7), i), SHAFT, .45, 2.8, 14, 1 + i % 3)


def settle(i):
    x = np.zeros(int(.9 * SR))
    put(x, np.sin(2 * np.pi * np.cumsum(np.linspace(58, 34, int(.5 * SR))) / SR) * np.exp(-t_(.5) * 8), .01, 1); put(x, noise(int(.2 * SR), 120, 1300) * np.exp(-t_(.2) * 32), .01, .5)
    for _ in range(18): put(x, tick(.012, 900, 5600, 420), .08 + rng.beta(1.2, 3) * .7, rng.uniform(.04, .2))
    return in_(x, SHAFT, .45, 3.2, 10, 1 + i % 3)


def thunder(i):
    """Going round and round the shaft, as it has nowhere else to go."""
    m = int(6.5 * SR); t = np.arange(m) / SR; x = np.zeros(m)
    for q in range(9):
        s = .1 + q * rng.uniform(.38, .62); L = int(rng.uniform(.6, 1.3) * SR); u = np.arange(L) / L
        put(x, noise(L, 26, 260 / (1 + q * .3)) * np.sin(np.pi * u ** .5) * np.exp(-q * .27), s, rng.uniform(.7, 1.1))
    return in_(x + noise(m, 24, 80) * .2 * np.exp(-t * .5), SHAFT, .6, 3, 60, 1 + i % 3)


def crack(i):
    x = np.zeros(int(1.4 * SR))
    for q in range(rng.integers(5, 9)): put(x, noise(int(.05 * SR), 500, 10500) * np.exp(-t_(.05) * 120), .005 + abs(rng.normal(0, .05)), rng.uniform(.35, 1))
    put(x, noise(int(1 * SR), 40, 900) * np.exp(-t_(1.0) * 6), .02, .7)
    for _ in range(40): put(x, tick(.006, 2500, 10000, 700), .05 + rng.beta(1, 3) * 1.1, rng.uniform(.02, .2))
    return in_(x, SHAFT, .4, 3.6, 4, 1 + i % 3)


def charge(i):
    """Before it strikes: the step you're on starting to spit."""
    sec = 1.9; x = np.zeros(int(sec * SR)); s = .02
    while s < sec - .06: put(x, tick(.007, 1800, 10500, 640), s, rng.uniform(.1, .7) * (.25 + .75 * s / sec)); s += rng.exponential(.055 * (1.15 - s / sec)) + .002
    return in_(x + noise(len(x), 2800, 9000) * .05 * np.linspace(0, 1, len(x)) ** 2, SHAFT, .2, .9)


def ice(i):
    """A sheet of it letting go: a creak, and a crack that runs away from you (the high end gets there first)."""
    sec = rng.uniform(1.0, 1.7); m = int(sec * SR); t = np.arange(m) / SR
    f = np.cumsum(rng.uniform(30, 55) * (1 + .7 * np.sin(np.pi * t / sec))) / SR
    snaps = np.maximum(np.diff(np.floor(f), prepend=0), 0) * rng.uniform(.2, 1, m)
    x = fftconvolve(snaps, noise(int(.03 * SR), 500, 3800) * np.exp(-t_(.03) * 190))[:m] * np.sin(np.pi * t / sec)
    L = int(.22 * SR); u = np.arange(L) / SR; q = 700 + 4200 * np.exp(-u * 32)
    put(x, np.sin(2 * np.pi * np.cumsum(q * (1 + .02 * slow(L, 300))) / SR) * np.exp(-u * 20) + noise(L, 900, 7000) * np.exp(-u * 60), sec * rng.uniform(.5, .75), rng.uniform(.25, .5))
    return in_(x, SHAFT, .45, 2.4, 10, 1 + i % 3)


def pillar(i):
    m = int(3.6 * SR); t = np.arange(m) / SR; f = rng.uniform(31, 46)
    x = noise(m, f * .82, f * 1.2) * np.sin(np.pi * t / 3.6) ** 2 + noise(m, f * 2.4, f * 3.4) * .3 * np.sin(np.pi * t / 3.6) ** 4
    return in_(x, SHAFT, .7, 2.4, 40, 1 + i % 3)


def chime_(f): return bell(f, 1.9, .5) + pad(noise(int(.01 * SR), 1500, 6000) * .3, 1.9)
def chime(i): x = np.zeros(int(2.4 * SR)); put(x, chime_(659 * rng.uniform(.995, 1.005)), .01, 1); put(x, chime_(523 * rng.uniform(.995, 1.005)), .42, .85); return in_(x, HALL64, .3, 1.6, 0, 1 + i % 2)
def far_chime(i): x = np.zeros(int(2.4 * SR)); put(x, chime_(659 * rng.uniform(.96, 1.02)), .01, 1); put(x, chime_(523 * rng.uniform(.96, 1.02)), rng.uniform(.4, .5), .8); return in_(x, HALL64, .93, 3.4, 90, 1 + i % 3)


def lift_door(i):
    m = int(2.2 * SR); t = np.arange(m) / SR
    x = noise(m, 220, 2300) * .13 * np.sin(np.pi * np.clip(t / 1.7, 0, 1)) ** .4 * (.7 + .3 * slow(m, 17)) + motor(m, 47, .05) * (t < 1.65)
    put(x, tick(.05, 400, 3000, 110), .03, .6); put(x, thud(64, .45), 1.62, .9); put(x, tick(.04, 500, 3500, 120), 1.66, .4)
    return in_(x, HALL64, .3, 1.8, 0, 1 + i % 2)


def count(i): x = np.zeros(int(.16 * SR)); put(x, tick(.02, 1200, 5200, 260), .004, .8); put(x, tick(.02, 900, 3800, 300), rng.uniform(.03, .05), .45); return in_(x, CAB, .3, .15)
def button(i): x = np.zeros(int(.3 * SR)); put(x, tick(.02, 900, 4600, 240), .004, .8); put(x, knock(220, .1, 60), .006, .4); put(x, tick(.02, 1100, 5200, 280), rng.uniform(.10, .15), .5); return in_(x, HALL64, .2, .9)


def hinge(sec, f0, i):
    m = int(sec * SR); t = np.arange(m) / SR
    f = np.cumsum(f0 * (1 + .55 * np.sin(np.pi * t / sec) + .18 * slow(m, 5))) / SR
    snaps = np.maximum(np.diff(np.floor(f), prepend=0), 0) * rng.uniform(.5, 1, m)
    body = np.exp(-t_(.05) * 85) * (np.sin(2 * np.pi * rng.uniform(420, 600) * t_(.05)) + .6 * np.sin(2 * np.pi * rng.uniform(950, 1400) * t_(.05)))
    return fftconvolve(snaps, body)[:m] * np.sin(np.pi * np.clip(t / sec, 0, 1)) ** .5


def door_creak(i): return in_(hinge(rng.uniform(1.2, 2.0), rng.uniform(26, 42), i), SHAFT, .35, 2.2, 0, 1 + i % 3)


def door_breath(i):
    """From the other side of the wood: in, a wait, and out."""
    a, b, c = rng.uniform(1.0, 1.4), rng.uniform(.25, .6), rng.uniform(1.4, 1.9); x = np.zeros(int((a + b + c + .2) * SR))
    for s, L, lo, hi, g in ((.05, a, 420, 1900, .7), (a + b, c, 240, 1300, 1)):
        q = int(L * SR); u = np.arange(q) / q
        put(x, noise(q, lo, hi) * np.sin(np.pi * u ** .7) ** 1.4 * (1 + .25 * slow(q, 14)), s, g)
    return in_(AC.through_wall(x, 60) + x * .16, SHAFT, .15, .8)


def door_latch(i): x = np.zeros(int(.5 * SR)); put(x, tick(.03, 900, 5600, 210), .006, .9); put(x, knock(rng.uniform(260, 330), .12, 50), .01, .4); put(x, tick(.03, 700, 4200, 200), rng.uniform(.14, .24), .7); return in_(x, SHAFT, .3, 1.8, 0, 1 + i % 3)
def door_shut(i): x = np.zeros(int(.8 * SR)); put(x, thud(rng.uniform(70, 88), .5), .01, 1); put(x, noise(int(.12 * SR), 200, 2600) * np.exp(-t_(.12) * 48), .01, .6); put(x, tick(.03, 900, 5000, 210), .06, .5); return in_(x, SHAFT, .45, 3.4, 0, 1 + i % 3)


def many(i):
    """Your own footsteps, a great many of them, and none of them now."""
    x = np.zeros(int(3.4 * SR)); w = [boot(q, .6) for q in range(5)]
    for _ in range(9):
        s, every, g = rng.uniform(0, .5), rng.uniform(.46, .6), rng.uniform(.15, .8)
        while s < 2.9: put(x, w[rng.integers(5)], max(0, s + rng.normal(0, .012)), g); s += every
    return in_(x * np.sin(np.pi * np.clip(np.arange(len(x)) / len(x), 0, 1)) ** .5, SHAFT, .85, 2.6, 30, 1 + i % 3)


def bird(i):
    """Through a door, a long way up: morning, somewhere."""
    x = np.zeros(int(3.2 * SR)); s = .1
    for _ in range(rng.integers(3, 7)):
        L = int(rng.uniform(.06, .17) * SR); u = np.arange(L) / L; a, b = rng.uniform(2300, 4200), rng.uniform(2300, 4200)
        f = a + (b - a) * u + 260 * np.sin(2 * np.pi * u * rng.uniform(1, 5)) + 60 * slow(L, 90)
        put(x, np.sin(2 * np.pi * np.cumsum(f) / SR) * np.sin(np.pi * u) ** .8 + noise(L, 2000, 6000) * .06 * np.sin(np.pi * u), s, rng.uniform(.4, 1)); s += L / SR + rng.uniform(.04, .45)
        if s > 2.8: break
    return in_(x, SHAFT, .6, 2.0, 45, 1 + i % 3)


def pack(i):
    x = np.zeros(int(1.1 * SR))
    for s, L in ((.02, .35), (rng.uniform(.4, .55), .4)): q = int(L * SR); put(x, noise(q, 700, 5200) * np.sin(np.pi * np.arange(q) / q) * (.5 + .5 * slow(q, 28)), s, .5)
    for _ in range(4): put(x, tick(.03, 1500, 6500, 190), rng.uniform(.1, .9), rng.uniform(.1, .35))
    return in_(x, SHAFT, .15, 1)


def torn(i):
    """A piece of a sound, gone over and over: a bit of the shaft that won't load."""
    src = [boot(i), drag(.8, i), noise(int(.5 * SR), 200, 3000)][i % 3]; L = int(rng.uniform(.03, .09) * SR); a = rng.integers(0, max(1, len(src) - L)); b = src[a:a + L] * np.hanning(L) ** .3
    b = b / (np.max(np.abs(b)) + 1e-9); x = np.zeros(int(1.5 * SR)); s = .02
    for _ in range(rng.integers(7, 15)): put(x, b, s, rng.uniform(.5, .9)); s += L / SR * rng.choice([1, 1, 1, 2, 4])
    return in_(np.round(x * 24) / 24, CELL, .15, .4)


def last_door(i): x = np.zeros(int(3.2 * SR)); put(x, ice(i)[:int(1.4 * SR)], .02, .8); put(x, tick(.05, 400, 2600, 90), .5, .8); put(x, hinge(2.0, 19, i), .6, .8); put(x, thud(48, .6), .55, .8); return in_(x, SHAFT, .4, 3)


loop("breeze", "Air moves through the shaft", .30, breeze); loop("moan", "The shaft moans", .34, moan); loop("howl", "Wind howls", .5, howl); loop("mist", "Mist breathes", .24, hush)
loop("hall", "An enormous empty hall", .2, hall); loop("hot", "Hot air roars", .32, hot); loop("snow", "Snow hisses", .3, snow); loop("rain", "Rain on concrete", .32, rain); loop("lift", "Lift runs", .4, lift_ride, 20)
takes("step", 10, "Footsteps", step, .55); takes("frost", 8, "Footsteps on frost", crunch, .5); takes("gust", 6, "Wind rises", gust, .85); takes("grind", 6, "Concrete grinds", grind, .75); takes("settle", 6, "Step settles", settle, .8)
takes("thunder", 6, "Thunder goes round the shaft", thunder, .85); takes("crack", 6, "Lightning cracks", crack, .95); takes("charge", 6, "Air crackles", charge, .5); takes("ice", 8, "Ice creaks", ice, .6); takes("pillar", 6, "A pillar booms", pillar, .6)
takes("chime", 6, "Lift arrives", chime, .5); takes("far_chime", 6, "A lift, far off", far_chime, .4); takes("lift_door", 6, "Lift doors slide", lift_door, .6); takes("count", 6, "Counter clicks", count, .35); takes("button", 6, "Button clicks", button, .5)
takes("door_creak", 8, "A door creaks", door_creak, .6); takes("door_breath", 6, "Something breathes", door_breath, .45); takes("door_latch", 6, "A latch clicks", door_latch, .5); takes("door_shut", 6, "Door shuts", door_shut, .8); takes("last_door", 2, "The last door opens", last_door, .8)
takes("many", 6, "Your footsteps", many, .7); takes("bird", 8, "A bird sings", bird, .3); takes("pack", 6, "Pack rustles", pack, .5); takes("torn", 9, "Something sticks", torn, .5)

R = os.path.join(_H, "../src/main/resources/assets/backrooms/")
S = R + "sounds.json"
d, lang = json.load(open(S)), json.load(open(R + "lang/en_us.json"))
for k, (c, s) in E.items():
    if k[0] == "@":
        k = k[1:]
        d["ambient.backrooms.stair." + k] = {"subtitle": "subtitles.backrooms.stair.amb." + k, "sounds": [{"name": "backrooms:ambience/stair_" + k, "stream": True}]}
        lang["subtitles.backrooms.stair.amb." + k] = s
    else:
        d["stair." + k] = {"subtitle": "subtitles.backrooms.stair." + k, "sounds": [f"backrooms:stair/{k}_{i + 1}" for i in range(c)]}
        lang["subtitles.backrooms.stair." + k] = s
json.dump(d, open(S, "w"), indent=1)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1, ensure_ascii=False)
print(len(E), "sounds")
