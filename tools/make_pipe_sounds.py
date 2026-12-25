#!/usr/bin/env python3
"""Pipe Dreams' sounds [25 Dec], synthesised from what makes them: long steel pipes ringing, water stopping short, steam through a crack, wheels that haven't been turned in years.
Each is placed in a tunnel, the dig or the garage as worked out by tools/acoustics/room.py. Nothing is a recording.

    python3 tools/make_pipe_sounds.py [name ...]
"""
import os
import sys

_A = sys.argv
_O = set(_A[1:])
_H = os.path.dirname(os.path.abspath(__file__))
sys.argv = _A[:1]
exec(open(os.path.join(_H, "make_stair64_sounds.py")).read().split("# ---------------------------------------------------------------- one at a time")[0].replace("__file__", repr(os.path.join(_H, "make_stair64_sounds.py"))))
ONLY = _O
E = {}
TUN, DIGR, GAR, SMALL, SUNK = AC.Room(26, 4, 4, "concrete", clutter=.13), AC.Room(30, 9, 7, "concrete", clutter=.2), AC.Room(34, 11, 4.5, "concrete", clutter=.07), AC.Room(5, 4, 3, "brick", "concrete", clutter=.16), AC.Room(20, 11, 5, "concrete", clutter=.3)


def takes(name, k, sub, fn, gain=.7):
    global rng
    E[name] = (k, sub)
    if ONLY and name not in ONLY: return
    rng = np.random.default_rng(sum(ord(c) * (q + 11) for q, c in enumerate(name)))
    for i in range(k):
        x = np.asarray(fn(i), float).copy(); m = min(len(x) // 4, int(.08 * SR)); x[-m:] *= np.linspace(1, 0, m)
        save("pipes", f"{name}_{i + 1}", x, gain)


def loop(name, sub, gain, fn, sec=28):
    global rng
    E["@" + name] = (1, sub)
    if ONLY and name not in ONLY: return
    rng = np.random.default_rng(len(name) * 97 + ord(name[0]))
    save("ambience", "pipes_" + name, fn(int(sec * SR)), gain, loop=True)


def ring(f, sec=1.1, hard=.5, damp=1.0):
    """A long steel pipe, struck: the bending modes of a tube (1, 2.76, 5.40, 8.93), full of water, so they die soon and are a little flat; and the clack of whatever struck it."""
    m = int(sec * SR); t = np.arange(m) / SR; x = np.zeros(m)
    for q, a, d in ((1, 1, 5), (2.756, .62, 8), (5.404, .34 * hard * 2, 13), (8.933, .18 * hard * 2, 22)):
        for det in (-.0035, .004): x += np.sin(2 * np.pi * f * q * (1 + det) * rng.uniform(.997, 1.003) * t + rng.uniform(0, 6)) * np.exp(-t * d * damp) * a * .5
    c = int(.03 * SR); x[:c] += noise(c, 700, 6000) * np.exp(-np.arange(c) / SR * 260) * hard
    return x


def seq(sec, *xs):
    x = np.zeros(int(sec * SR))
    for y, s, g in xs: put(x, y, s, g)
    return x


def steam(sec, lo=1400, hi=9500, rough=.25):
    """Steam at a crack: turbulence, broad and high, never quite steady, with a little roar under it."""
    m = int(sec * SR)
    return (noise(m, lo, hi) * .5 + noise(m, 300, lo) * .16) * (1 - rough + rough * slow(m, 13)) + noise(m, 3000, 6200) * .22 * np.clip(slow(m, 5), 0, 1)


def drop(f=None):
    """A drop into a puddle: the bubble it traps, ringing and rising."""
    f = f or rng.uniform(900, 2300); t = t_(.09)
    return np.sin(2 * np.pi * np.cumsum(f * (1 + t * 3.2)) / SR) * np.exp(-t * 62) * np.minimum(1, t / .002) + noise(len(t), 2500, 9000) * np.exp(-t * 420) * .25


def bubbles(sec, count, lo=160, hi=620):
    x = np.zeros(int(sec * SR))
    for _ in range(count):
        f = rng.uniform(lo, hi); q = t_(rng.uniform(.05, .13)); put(x, np.sin(2 * np.pi * np.cumsum(f * (1 + q * 1.6)) / SR) * np.exp(-q * 28) * np.minimum(1, q / .004), rng.uniform(0, sec - .15), rng.uniform(.1, .6) * (200 / f) ** .3)
    return x


# ---------------------------------------------------------------- what goes on all the time
def tunnel(m):
    """Air in a long tunnel, a hum in the steel, and very little else."""
    x = noise(m, 45, 260) * .05 * (.8 + .2 * slow(m, .2)) + noise(m, 260, 1100) * .010 * (.6 + .4 * slow(m, .4)); t = np.arange(m) / SR
    x += (np.sin(2 * np.pi * 50 * t) + .5 * np.sin(2 * np.pi * 100 * t + 1) + .25 * np.sin(2 * np.pi * 150 * t)) * .007 * np.clip(.6 + .4 * slow(m, .15), 0, 1)
    for _ in range(9): put(x, tick(.03, 900, 4200, 160), rng.uniform(.5, m / SR - 2), rng.uniform(.01, .035))
    for _ in range(5): put(x, drop(), rng.uniform(.5, m / SR - 2), rng.uniform(.01, .035))
    return in_(x, TUN, .7, 0)[:m]


def flow(m):
    """Water in the pipes, through the pipes: a rush with its top taken off by the steel, and now and then air going along with it."""
    x = noise(m, 120, 900) * .09 * (.75 + .25 * slow(m, .5)) + noise(m, 900, 2600) * .022 * (.7 + .3 * slow(m, 1.7))
    x += noise(m, 288, 330) * .03 + noise(m, 560, 610) * .014
    put(x, bubbles(m / SR - 1, 46), .4, .05)
    return in_(x, TUN, .45, 0)[:m]


def dig(m):
    """Open air under a high roof: nothing moves, except water finding its way down the earth walls."""
    x = noise(m, 35, 190) * .06 * (.75 + .25 * slow(m, .15)) + noise(m, 1600, 6000) * .006 * (.6 + .4 * slow(m, .7))
    for _ in range(26): put(x, drop(rng.uniform(700, 1500)), rng.uniform(.3, m / SR - 1), rng.uniform(.01, .05))
    for _ in range(7): put(x, noise(int(.25 * SR), 500, 3800) * np.exp(-t_(.25) * 16), rng.uniform(.5, m / SR - 2), rng.uniform(.01, .03))                  # earth, trickling
    return in_(x, DIGR, .6, 0)[:m]


def garage(m):
    x = noise(m, 40, 240) * .05 * (.8 + .2 * slow(m, .2)) + noise(m, 250, 1500) * .016 * (.6 + .4 * slow(m, .8))
    put(x, bubbles(m / SR - 1, 420, 180, 700), .4, .11)                                                       # the upwelling
    for _ in range(12): put(x, drop(), rng.uniform(.3, m / SR - 1), rng.uniform(.02, .06))
    for _ in range(14): L_ = int(rng.uniform(.3, .7) * SR); put(x, noise(L_, 300, 1700) * np.sin(np.pi * np.arange(L_) / L_) ** 2, rng.uniform(.3, m / SR - 1.2), rng.uniform(.015, .04))      # lapping at the pillars
    return in_(x, GAR, .6, 0)[:m]


def boiler(m):
    x = noise(m, 40, 320) * .16 * (.8 + .2 * slow(m, 3)) + noise(m, 320, 1200) * .03 + motor(m, 49, .03, .01) + noise(m, 1800, 6000) * .012 * (.5 + .5 * slow(m, 1.1))
    for _ in range(30): put(x, tick(.02, 1200, 6000, 200), rng.uniform(.2, m / SR - .5), rng.uniform(.01, .06))
    return in_(x, SMALL, .4, 0)[:m]


def pump(m):
    """A motor, and a piston that knocks a little on each turn."""
    x = motor(m, 49, .07, .008) + motor(m, 98, .04, .008) + motor(m, 294, .012, .01) + noise(m, 100, 700) * .035; s = .2
    while s < m / SR - .3: put(x, knock(118, .16, 30), s, .10 * rng.uniform(.85, 1.1)); put(x, tick(.03, 800, 3600, 130), s + .21, .035); s += .43 * rng.uniform(.995, 1.005)
    return in_(x, SMALL, .45, 0)[:m]


def buzz(m):
    """A lamp that won't last: a choke humming at twice the mains, and the arc over it."""
    t = np.arange(m) / SR; x = sum(np.sin(2 * np.pi * 100 * k * t + k * 1.7) * a for k, a in ((1, .05), (2, .035), (3, .025), (4, .016), (6, .012), (9, .007)))
    x = x * (.85 + .15 * slow(m, 1.3)) + noise(m, 2600, 7500) * .010 * (np.sin(2 * np.pi * 50 * t) ** 2) * (.7 + .3 * slow(m, 3))
    return in_(x, SMALL, .25, 0)[:m]


def under(m):
    """Under the water, in a car park with its lights out."""
    x = noise(m, 28, 170) * .16 * (.75 + .25 * slow(m, .25)) + noise(m, 170, 480) * .025 * (.6 + .4 * slow(m, .6)); put(x, bubbles(m / SR - 1, 90, 110, 330), .4, .06)
    for _ in range(3): put(x, lp(ring(rng.uniform(150, 230), 2.0, .1, .5), 420), rng.uniform(1, m / SR - 4), rng.uniform(.02, .05))
    return in_(x, SUNK, .5, 0)[:m]


def lp(x, hi): return bp(np.asarray(x, float), 25, hi, 2)


# ---------------------------------------------------------------- one at a time
def rattle(i):
    """Before it blows: the joint shaking in its collar, faster and faster, and the first of the steam."""
    x = np.zeros(int(1.7 * SR)); s, gap = .01, .15; f = rng.uniform(210, 280)
    while s < 1.55: put(x, ring(f * rng.uniform(.98, 1.02), .22, .8, 5), s, .25 + .5 * s / 1.6); gap = max(.032, gap * .9); s += gap * rng.uniform(.8, 1.2)
    x += pad(steam(1.6) * np.linspace(0, 1, int(1.6 * SR)) ** 2.5 * .4, 1.7)
    return in_(x, TUN, .3, .8, 0, 1 + i % 3)


def jet(i):
    m = int(2.0 * SR); t = np.arange(m) / SR; e = np.minimum(1, t / .025) * (1 - .25 * t / 2) * np.minimum(1, (2.0 - t) / .5) ** 1.5
    return in_(steam(2.0, 1200, 10000)[:m] * e + noise(m, 90, 420) * .22 * e, TUN, .32, 1.1, 0, 1 + i % 3)


def hiss(i):
    sec = rng.uniform(1.2, 2.4); m = int(sec * SR); return in_(steam(sec, 2600, 9800, .35)[:m] * np.sin(np.pi * np.arange(m) / m) ** .7 * .5, TUN, .4, 1, 6, 1 + i % 3)


def valve(i):
    """A wheel on a rusted thread: three pulls, each a stick and slip that rises, and the clunk as it seats."""
    x = np.zeros(int(2.1 * SR)); s = .02
    for k in range(3):
        sec = rng.uniform(.34, .5); m = int(sec * SR); u = np.arange(m) / m; f = rng.uniform(330, 470) * (1 + .25 * u) * (1 + .03 * slow(m, 21))
        y = bp((np.mod(np.cumsum(f) / SR, 1) - .5) * (.4 + .6 * (slow(m, 55) > -.2)), 500, 4800, 2) * np.sin(np.pi * u) ** .6 + noise(m, 300, 2400) * .12 * np.sin(np.pi * u)
        put(x, y, s, rng.uniform(.4, .7)); s += sec + rng.uniform(.06, .16)
    put(x, ring(rng.uniform(170, 220), .7, .9, 2), min(s, 1.75), .8)
    return in_(x, TUN, .28, 1.2, 0, 1 + i % 3)


def burst(i):
    m = int(3.0 * SR); t = np.arange(m) / SR
    x = (noise(m, 200, 8500) * .5 + noise(m, 50, 400) * .5) * (.4 + .6 * np.exp(-t * 3)) * np.minimum(1, t / .004) * np.minimum(1, (3.0 - t) / 1.2) * (.85 + .15 * slow(m, 12))
    put(x, ring(rng.uniform(70, 95), 1.6, 1, .8), .0, 1.6); put(x, knock(60, .5, 9), .0, 1.4)
    for _ in range(9): put(x, ring(rng.uniform(500, 1300), .4, .8, 3), rng.uniform(.05, 1.3), rng.uniform(.05, .22))
    return in_(x, TUN, .38, 1.8, 0, 1 + i % 3)


def singe(i): m = int(.45 * SR); return in_(noise(m, 3200, 11000) * np.exp(-t_(.45)[:m] * 11) * np.minimum(1, t_(.45)[:m] / .012), TUN, .1, .3, 0, 1)


def knocks(i):
    """Three, evenly, with something hard. On a pipe, so you can't say how far off."""
    f = rng.uniform(190, 240); g = rng.uniform(.42, .55); return in_(seq(1.9, *[(ring(f * rng.uniform(.997, 1.003), 1.0, .7, 1.2), .02 + k * g * rng.uniform(.97, 1.03), rng.uniform(.8, 1)) for k in range(3)]), TUN, .5, 2.0, 12, 1 + i % 3)


def hammer(i):
    """Water hammer: a valve shuts somewhere, the column of water stops, and the pipe bangs in its brackets, less each time."""
    f = rng.uniform(88, 130); x = np.zeros(int(2.4 * SR)); s, g = .02, 1.0; gap = rng.uniform(.13, .22)
    for _ in range(rng.integers(3, 8)): put(x, ring(f, 1.1, .55, 1.6), s, g); put(x, knock(f * .55, .25, 20), s, g * .8); g *= rng.uniform(.55, .78); s += gap
    return in_(x, TUN, .45, 2.2, 10, 1 + i % 3)


def ticks(i): return in_(seq(1.3, *[(ring(rng.uniform(900, 1900), .16, .9, 7), rng.uniform(.01, 1.0), rng.uniform(.2, .8)) for _ in range(rng.integers(2, 6))]), TUN, .4, 1.0, 4, 1 + i % 3)


def lamp_out(i): return in_(seq(.6, (tick(.03, 1500, 8000, 220), .01, .8), (bell(rng.uniform(2300, 3000), .3, .3), .012, .3), (noise(int(.12 * SR), 2500, 8000) * np.exp(-t_(.12) * 40), .02, .25)), TUN, .35, .9, 2, 1 + i % 3)


def lamp_on(i):
    x = seq(1.1, *[(tick(.03, 1800, 7000, 200), s, rng.uniform(.4, .8)) for s in np.cumsum(rng.uniform(.05, .22, 4))]); m = int(.5 * SR); t = t_(.5)[:m]
    put(x, sum(np.sin(2 * np.pi * 100 * k * t) / k for k in (1, 2, 3)) * np.minimum(1, t / .1) * np.minimum(1, (.5 - t) / .3) * .12, .55, 1); return in_(x, TUN, .35, .8, 2, 1 + i % 3)


def power(i):
    """Everything winds down: the hum drops away, relays let go one after another, further and further off."""
    m = int(3.2 * SR); t = np.arange(m) / SR; f = 100 * np.clip(1 - t / 3.4, .12, 1) ** .7; ph = 2 * np.pi * np.cumsum(f) / SR
    x = (np.sin(ph) + .5 * np.sin(2 * ph) + .3 * np.sin(3 * ph)) * .16 * np.exp(-t * .8)
    put(x, knock(75, .5, 11), .0, 1.1); put(x, tick(.05, 500, 3600, 100), .0, .7)
    for k in range(6): put(x, AC.air_absorb(np.concatenate([knock(130, .2, 30), np.zeros(200)]), 10 + 25 * k), .3 + k * .33 * rng.uniform(.9, 1.1), .7 * .72 ** k)
    return in_(x, TUN, .5, 2.4, 0, 1 + i % 3)


def chain(i): return in_(seq(.5, *[(ring(rng.uniform(2300, 4200), .06, .8, 14), .01 + .028 * k * rng.uniform(.8, 1.2), rng.uniform(.1, .3)) for k in range(6)], (tick(.02, 1100, 6000, 240), .2, .9), (tick(.02, 900, 4500, 260), .29, .5)), SMALL, .15, .4, 0, 1 + i % 3)
def drip(i): return in_(seq(.5, (drop(), .01, 1), *([(drop(), rng.uniform(.12, .3), .4)] if i % 3 == 0 else [])), TUN, .45, 1.4, 3, 1 + i % 3)
def well(i): x = seq(1.8, (bubbles(1.5, 46, 110, 420), .05, .8)); m = int(1.5 * SR); put(x, noise(m, 250, 1600) * np.sin(np.pi * np.arange(m) / m) ** 2 * .22, .1, 1); return in_(x, GAR, .45, 1.8, 4, 1 + i % 3)


def far(i):
    """Something a very long way along the pipes: a door, a thing being dragged, or three knocks."""
    k = i % 3; f = rng.uniform(52, 70)
    if k == 0: x = seq(2.6, (hinge_(1.0), .05, .35), (knock(f, .7, 7), 1.15, 1.2), (ring(150, 1.2, .3, 1), 1.16, .35))
    elif k == 1:
        m = int(3.2 * SR); e = np.zeros(m); s = .1
        while s < 2.6: L_ = int(rng.uniform(.5, .8) * SR); u = np.arange(L_) / L_; put(e, np.sin(np.pi * u) ** .5, s, 1); s += L_ / SR + rng.uniform(.18, .35)
        x = (noise(m, 120, 900) * .35 + noise(m, 900, 2400) * .06) * e * (.6 + .4 * slow(m, 14))
    else: x = seq(2.8, *[(ring(rng.uniform(176, 180), 1.3, .5, 1), .05 + .75 * q, 1) for q in range(3)])
    return in_(lp(x, 1500), TUN, .85, 3.0, 130, 1 + i % 3)


def hinge_(sec):
    m = int(sec * SR); u = np.arange(m) / m; f = np.cumsum(rng.uniform(40, 60) * (1 + .4 * np.sin(np.pi * u)) + 5 * slow(m, 8)) / SR; sn = np.maximum(np.diff(np.floor(f), prepend=0), 0) * rng.uniform(.5, 1, m)
    return fftconvolve(sn, ring(rng.uniform(500, 700), .08, .3, 9))[:m] * np.sin(np.pi * u) ** .4


def static(i): x = np.zeros(int(.5 * SR)); [put(x, tick(rng.uniform(.004, .02), 2000, 11000, rng.uniform(200, 700)), rng.uniform(.01, .4), rng.uniform(.2, .9)) for _ in range(rng.integers(6, 16))]; return in_(x, TUN, .25, .6, 0, 1 + i % 3)
def fuse(i): return in_(seq(1.0, (tick(.03, 700, 5200, 170), .01, .7), (knock(rng.uniform(105, 130), .22, 26), .03, .9), (ring(rng.uniform(380, 460), .35, .7, 4), .03, .35), (tick(.03, 1000, 6000, 200), .31, .5)), SMALL, .25, .9, 0, 1 + i % 3)


loop("tunnel", "Air moves in the tunnel", .24, tunnel); loop("flow", "Water runs in the pipes", .30, flow); loop("dig", "Water trickles through earth", .22, dig); loop("garage", "Water wells up", .30, garage)
loop("boiler", "Boiler roars", .42, boiler); loop("pump", "Pump runs", .42, pump); loop("buzz", "Lamp buzzes", .25, buzz, 16); loop("under", "Deep water", .34, under)
takes("rattle", 6, "Pipe rattles", rattle, .6); takes("jet", 6, "Steam blows", jet, .75); takes("hiss", 6, "Steam hisses", hiss, .4); takes("valve", 6, "Valve squeals", valve, .6); takes("burst", 6, "Pipe bursts", burst, .92); takes("singe", 6, "Hot metal hisses", singe, .4)
takes("knock", 8, "Knocking on a pipe", knocks, .6); takes("hammer", 8, "Pipes bang", hammer, .7); takes("tick", 8, "Pipe ticks", ticks, .4); takes("lamp_out", 6, "Lamp goes out", lamp_out, .5); takes("lamp_on", 6, "Lamp comes on", lamp_on, .4); takes("power", 6, "Power fails", power, .75)
takes("chain", 6, "Lamp chain clicks", chain, .4); takes("drip", 9, "Water drips", drip, .4); takes("well", 6, "Water wells up", well, .5); takes("far", 9, "Something far down the pipes", far, .4); takes("static", 6, "Something sparks", static, .5); takes("fuse", 6, "Fuse switch clunks", fuse, .6)

R = os.path.join(_H, "../src/main/resources/assets/backrooms/")
S = R + "sounds.json"
d, lang = json.load(open(S)), json.load(open(R + "lang/en_us.json"))
for k, (c, s) in E.items():
    if k[0] == "@":
        k = k[1:]
        d["ambient.backrooms.pipes." + k] = {"subtitle": "subtitles.backrooms.pipes.amb." + k, "sounds": [{"name": "backrooms:ambience/pipes_" + k, "stream": True}]}
        lang["subtitles.backrooms.pipes.amb." + k] = s
    else:
        d["pipes." + k] = {"subtitle": "subtitles.backrooms.pipes." + k, "sounds": [f"backrooms:pipes/{k}_{i + 1}" for i in range(c)]}
        lang["subtitles.backrooms.pipes." + k] = s
json.dump(d, open(S, "w"), indent=1)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1, ensure_ascii=False)
print(len(E), "sounds")
