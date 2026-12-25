#!/usr/bin/env python3
"""Liminal Home's sounds [23 Dec], synthesised with make_pool_maze_sounds.py's tools and placed in rooms worked out by tools/acoustics/room.py (small carpeted rooms, a tiled bathroom, a bare
basement; what's far off is heard through walls). Nothing is a recording. ARE_YOU_HOME is a muffled voice-shaped noise until the author's own recording takes its place.

    python3 tools/make_home_sounds.py
"""
import os
import sys

H = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(H, "acoustics"))
import room as AC                                                                         # noqa: E402

exec(open(os.path.join(H, "make_pool_maze_sounds.py")).read().split("\nn = int(38 * SR)")[0])


def fftconvolve(a, b):
    m = len(a) + len(b) - 1
    k = 1 << int(np.ceil(np.log2(m)))
    return np.fft.irfft(np.fft.rfft(a, k) * np.fft.rfft(b, k), k)[:m]


rng = np.random.default_rng(1224)
n = int(30 * SR)
tone = lambda f, sec, a=1.0: a * np.sin(2 * np.pi * f * t_(sec))
LIVING, TILED, CELLAR, HALLWAY = AC.Room(5, 5, 3, "plaster", "carpet"), AC.Room(3, 3, 3, "tile"), AC.Room(9, 7, 3, "concrete"), AC.Room(9, 2, 3, "plaster", "carpet")


def at(x, where=LIVING, far=False, seed=1, wet=1.0):
    """In a room, a couple of metres off; far: across the house, through walls, so the treble's gone."""
    ir = AC.impulse_response(where, src=(where.w * .3, where.d * .3, 1.0), mic=(where.w * .7, where.d * .75, 1.6), seed=seed)
    ir = ir / np.sqrt(np.sum(ir ** 2))
    y = fftconvolve(x, ir)[:len(x) + int(.3 * SR)]
    return bp(y, 50, 620, 3) if far else y


def tick(sec=.02, lo=900, hi=7000, k=260):
    return noise(int(sec * SR), lo, hi) * np.exp(-t_(sec) * k)


def pad(x, sec):
    y = np.zeros(int(sec * SR))
    y[:min(len(x), len(y))] = x[:len(y)]
    return y


def motor(m, f, a, wob=.02):
    t = np.arange(m) / SR
    ph = 2 * np.pi * np.cumsum(f * (1 + wob * slow(m, .4))) / SR
    return a * sum(np.sin(k * ph + k) / k ** 1.5 for k in (1, 2, 3, 4, 6))


def knock(f=170, sec=.25, d=26):
    t = t_(sec)
    return np.sin(2 * np.pi * f * t) * np.exp(-t * d) + noise(len(t), 200, 1800) * np.exp(-t * d * 2.4) * .5


# ---------------------------------------------------------------- what goes on all the time
L = {}
air = noise(n, 60, 480) * .05 * (.75 + .25 * slow(n, .25))
L["house"] = at(air + motor(n, 60, .008), HALLWAY)[:n]
s = motor(n, 60, .05) + noise(n, 80, 900) * .035
for k in range(9):
    put(s, tick(.03, 1400, 5200, 150), rng.uniform(1, 28), .10)                             # the water heater ticking as it cools
L["basement"] = at(s, CELLAR)[:n]
L["fridge_hum"] = at(motor(n, 58, .16) + noise(n, 200, 1600) * .012, LIVING)[:n]
t = np.arange(n) / SR
L["fan"] = at(noise(n, 90, 700) * .10 * (.62 + .38 * np.sin(2 * np.pi * 3.1 * t)) + motor(n, 29, .03) + np.where((t * .62) % 1 < .012, noise(n, 1200, 3400) * .05, 0), LIVING)[:n]
L["glow"] = at(sum(np.sin(2 * np.pi * f * t + f) * (.5 + .5 * slow(n, .3)) * g for f, g in ((110, .10), (164.8, .06), (220.4, .05), (277, .02))) + noise(n, 300, 1400) * .014, LIVING)[:n]
s = noise(n, 50, 380) * .045 * (.6 + .4 * slow(n, .2))
L["street"] = at(s + motor(n, 120, .008), AC.Room(34, 14, 14, "plaster", "carpet"))[:n]
L["void"] = noise(n, 28, 95) * .05 * (.5 + .5 * slow(n, .15))
for k, x in L.items():
    save("ambience", "home_" + k, x, {"house": .22, "basement": .32, "fridge_hum": .3, "fan": .32, "glow": .3, "street": .26, "void": .3}[k], loop=True)

# ---------------------------------------------------------------- one at a time
E = {}


def takes(name, k, sub, fn, gain=.7):
    for i in range(k):
        x = fn(i).copy()
        m = min(len(x) // 4, int(.03 * SR))
        x[-m:] *= np.linspace(1, 0, m)
        save("home", f"{name}_{i + 1}", x, gain)
    E[name] = (k, sub)


def bell(f, sec, a=1.0):
    t = t_(sec)
    return a * sum(np.sin(2 * np.pi * f * m * t) * np.exp(-t * d) * g for m, d, g in ((1, 2.4, 1), (2.76, 6, .3), (5.4, 12, .12))) * np.minimum(1, t / .002)


def creak(i):
    sec = rng.uniform(.28, .6)
    m = int(sec * SR)
    t = np.arange(m) / SR
    f = np.cumsum(rng.uniform(38, 70) * (1 + .5 * np.sin(np.pi * t / sec)) + 6 * slow(m, 9)) / SR             # stick and slip: a train of little snaps in wood
    snaps = np.diff(np.floor(f), prepend=0) * rng.uniform(.5, 1, m)
    body = np.exp(-t_(.05) * 90) * (np.sin(2 * np.pi * rng.uniform(420, 640) * t_(.05)) + .6 * np.sin(2 * np.pi * rng.uniform(900, 1400) * t_(.05)))
    return at(pad(fftconvolve(snaps, body)[:m] * np.sin(np.pi * t / sec) ** .6, sec + .35), HALLWAY, seed=i)


def steps(i):                                                                              # somebody walks across a room upstairs, and stops
    x = np.zeros(int(4.6 * SR))
    s = .1
    for k in range(rng.integers(5, 8)):
        put(x, thud(rng.uniform(62, 78), .3), s, rng.uniform(.6, 1))
        s += rng.uniform(.5, .62)
    return at(x, LIVING, far=True, seed=i)


def far_tv(i):                                                                             # talk with the words gone: a voice's pitch and rhythm through a wall, no speech in it
    m = int(6 * SR)
    t = np.arange(m) / SR
    f0 = np.cumsum(118 * (1 + .16 * slow(m, 3)) + (60 if i % 2 else 0)) / SR
    v = sum(np.sin(2 * np.pi * f0 * k) / k for k in range(1, 12))
    syl = np.clip(slow(m, 5.2), 0, 1) ** .7
    return at((v * syl + noise(m, 300, 2600) * .3 * np.clip(-slow(m, 5), 0, 1)) * np.minimum(1, np.minimum(t, 6 - t) / .5), LIVING, far=True, seed=i)


def dishes(i):
    x = np.zeros(int(4 * SR))
    for k in range(rng.integers(5, 10)):
        put(x, bell(rng.uniform(1500, 3300), .35, .5) * np.exp(-t_(.35) * 14), rng.uniform(.1, 3.2), rng.uniform(.3, 1))
    return bp(at(x, TILED, seed=i), 200, 2600, 2)


def washer(i):
    m = 9 * SR
    t = np.arange(m) / SR
    e = np.minimum(1, t / 1.2) * np.minimum(1, (9 - t) / 1.6)
    turn = .5 + .5 * np.sin(2 * np.pi * .83 * t)
    x = motor(m, 49, .25) + noise(m, 200, 1700) * .30 * turn ** 2
    for s in np.arange(.9, 8, 1.2):
        put(x, thud(58, .3), s, .5)
    return at(x * e, TILED, seed=i)


def tap(i):
    m = int(2.2 * SR)
    t = np.arange(m) / SR
    return at((noise(m, 700, 7500) * .4 + bubbles(m, 260, 500, 2400) * .5) * np.minimum(1, t / .06) * np.minimum(1, (2.2 - t) / .15), TILED, seed=i)


def flush(i):
    m = 5 * SR
    t = np.arange(m) / SR
    x = noise(m, 250, 4200) * (np.minimum(1, t / .2) * np.exp(-np.maximum(0, t - 1.6) * 1.5)) + bubbles(m, 200, 180, 900) * .5 * np.exp(-((t - 2.1) / .8) ** 2) + noise(m, 1800, 6000) * .10 * np.minimum(1, t / 1)
    put(x, knock(240, .2), .02, .7)
    return at(x, TILED, seed=i)


def furnace(i):                                                                             # it clicks, catches, and the vents breathe
    m = int(6.5 * SR)
    t = np.arange(m) / SR
    x = noise(m, 45, 260) * .8 * np.where(t > .55, np.minimum(1, (t - .55) / .10) * (.45 + .55 * np.exp(-(t - .55) * 3)), 0) * np.minimum(1, (6.5 - t) / 1.5) + noise(m, 200, 1500) * .10 * np.clip((t - 1.4) / 2, 0, 1) * np.minimum(1, (6.5 - t) / 2)
    for s in (.05, .2, .35):
        put(x, tick(.03, 1200, 5000, 140), s, .5)
    return at(x, CELLAR, seed=i)


def busy(i):
    m = int(4 * SR)
    t = np.arange(m) / SR
    return bp((np.sin(2 * np.pi * 480 * t) + np.sin(2 * np.pi * 620 * t)) * (t % 1 < .5), 300, 3300)


def phone(i):
    x = np.zeros(int(2.4 * SR))
    t = t_(1.8)
    x[:len(t)] = (np.sin(2 * np.pi * 1180 * t) + .7 * np.sin(2 * np.pi * 1490 * t) + .3 * np.sin(2 * np.pi * 2960 * t)) * (.55 + .45 * np.sign(np.sin(2 * np.pi * 21 * t))) * np.minimum(1, (1.8 - t) / .1)
    return at(x, LIVING, seed=i)


def asked(i):                                                                              # five syllables down a bad line: the author's recording replaces it
    x = np.zeros(int(3.2 * SR))
    for s, f, d in ((.6, 172, .2), (.84, 178, .17), (1.04, 190, .34), (1.46, 196, .3)):
        t = t_(d)
        put(x, sum(np.sin(2 * np.pi * f * (1 + .05 * t / d) * k * t) / k for k in range(1, 14)) * np.sin(np.pi * t / d) ** .7, s, .5)
    return bp(x + noise(len(x), 300, 3000) * .06, 320, 1500, 3)


def clock(i):
    return at(pad(tick(.02, 1500, 5200, 240) + pad(tone(2100, .015, .2) * np.exp(-t_(.015) * 300), .02), .4), LIVING, seed=i)


def bird(i):
    x = noise(int(4 * SR), 200, 1400) * .06 * (.6 + .4 * slow(int(4 * SR), .6))
    for k in range(rng.integers(4, 7)):
        s, f = rng.uniform(.2, 3.2), rng.uniform(2600, 4200)
        for q in range(rng.integers(2, 5)):
            t = t_(.09)
            put(x, np.sin(2 * np.pi * np.cumsum(f * (1 + .22 * np.sin(np.pi * t / .09))) / SR) * np.sin(np.pi * t / .09), s + q * .12, .35)
    return x


def seq(*xs, sec=1.0, where=LIVING, seed=0):
    x = np.zeros(int(sec * SR))
    for y, s, g in xs:
        put(x, y, s, g)
    return at(x, where, seed=seed)


takes("glow_door", 3, "A door opens on somewhere warm", lambda i: seq((tick(.04, 700, 4000, 120), .02, .6), (noise(int(1.3 * SR), 150, 900) * np.sin(np.pi * t_(1.3) / 1.3), .1, .22), (knock(140), 1.35, .5), sec=1.9, where=HALLWAY, seed=i), .5)
takes("lamp", 6, "A switch clicks", lambda i: seq((tick(.025, 1400, 6500, 230), .01, 1), (tick(.02, 900, 3000, 260), .045 + .01 * rng.random(), .4), sec=.35, seed=i), .4)
takes("tv", 3, "A television clicks", lambda i: seq((tick(.03, 900, 4200, 160), .01, 1), (tone(9400, .5, .12) * np.exp(-t_(.5) * 7), .05, 1), (noise(int(.35 * SR), 300, 7000) * np.exp(-t_(.35) * 12), .06, .5), sec=.9, seed=i), .4)
takes("tap", 6, "A tap runs", tap, .45)
takes("doorbell", 2, "A doorbell rings", lambda i: seq((bell(659, 1.8), .02, .8), (bell(523, 2.2), .62 + i * .06, .8), sec=2.9, where=HALLWAY, seed=i), .5)
takes("washer", 3, "A washing machine runs", washer, .45)
takes("flush", 3, "A toilet flushes", flush, .5)
takes("fridge", 6, "A fridge opens", lambda i: seq((noise(int(.16 * SR), 200, 2400) * np.exp(-t_(.16) * 20), .02, .7), (tick(.05, 1500, 5200, 70), .12, .25), (knock(110, .3), .85 + .1 * rng.random(), .5), sec=1.3, seed=i), .45)
takes("drawer", 6, "A drawer slides", lambda i: seq((noise(int(.34 * SR), 250, 2600) * np.sin(np.pi * t_(.34) / .34), .02, .45), (knock(rng.uniform(170, 230)), .34, .7), sec=.8, seed=i), .45)
takes("busy", 1, "The line is busy", busy, .3)
takes("phone", 3, "A kitchen phone rings", phone, .45)
takes("are_you_home", 1, "Are you home yet?", asked, .4)
takes("creak", 12, "A stair creaks", creak, .5)
takes("settle", 8, "The house settles", lambda i: bp(creak(i) + 0, 90, 900, 2) if i % 2 else seq((knock(rng.uniform(70, 110), .4, 14), .02, 1), sec=.9, where=HALLWAY, seed=i), .4)
takes("clock", 6, "A clock ticks", clock, .3)
takes("furnace", 3, "The heating comes on", furnace, .55)
takes("far_tv", 6, "A television, somewhere", far_tv, .4)
takes("far_steps", 6, "Somebody walks across a room", steps, .5)
takes("far_door", 6, "A door closes, somewhere", lambda i: bp(seq((knock(rng.uniform(80, 120), .4, 13), .02, 1), (tick(.03, 600, 2000, 120), .10, .5), sec=1, where=HALLWAY, seed=i), 50, 620, 3), .5)
takes("far_dishes", 6, "Dishes, somewhere", dishes, .3)
takes("birds", 4, "Birds, outside", bird, .3)

S = R + "sounds.json"
d = json.load(open(S))
lang = json.load(open(R + "lang/en_us.json"))
for k, (c, s) in E.items():
    d["home." + k] = {"subtitle": "subtitles.backrooms.home." + k, "sounds": [f"backrooms:home/{k}_{i + 1}" for i in range(c)]}
    lang["subtitles.backrooms.home." + k] = s
for k, s in dict(house="The air vents breathe", basement="A furnace hums", fridge_hum="A fridge hums", fan="A ceiling fan turns", glow="Something warm, behind a door", street="A very large room", void="Nothing").items():
    d["ambient.backrooms.home." + k] = {"subtitle": "subtitles.backrooms.home.amb." + k, "sounds": [{"name": "backrooms:ambience/home_" + k, "stream": True}]}
    lang["subtitles.backrooms.home.amb." + k] = s
json.dump(d, open(S, "w"), indent=1)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1, ensure_ascii=False)
print(len(E) + 7, "sounds")
