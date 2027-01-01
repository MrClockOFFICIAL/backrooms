#!/usr/bin/env python3
"""The Fisher Mill's own sounds, all made here from nothing: the empty building, Momo's den, the blob and the Lifeform,
and the things you can work (doors, chests, levers, coal, steam). None of it has been heard by ear by whoever wrote this.

    from the repository root:  PYTHONPATH=tools python3 tools/make_mill_audio.py [part of a name]

Mostly quiet, so each sound stands out. The rooms add their own echo in the game (MillEcho), so these are fairly dry.
Her own sounds in the den (breathing, humming, clucking, the nest, the music box) are in make_momo_voice_sounds.py.
"""
import json
import sys
from concurrent.futures import ProcessPoolExecutor

import numpy as np

import momo_voice as m
from momo_voice import SR, bp, env, hp, lp, mix, resonator, ring, rng_for, smooth_noise, tax

ROOT = "src/main/resources/assets/backrooms/"
AMB, BLOB, MILL = ROOT + "sounds/ambience", ROOT + "sounds/blob", ROOT + "sounds/mill"
ALL = {}      # event -> (folder, file, takes, peak dB, subtitle, volume, distance, function)


def snd(event, folder, file, takes, peak, sub, vol=1.0, dist=16, stream=False):
    def deco(fn):
        ALL[event] = (folder, file, takes, peak, sub, vol, dist, stream, fn)
        return fn
    return deco


# ------------------------------------------------------------------ materials

def unit(x):
    return x / (np.max(np.abs(x)) + 1e-9)


def level(x):
    return x / (np.std(x) + 1e-9)


def noise(r, d):
    return r.standard_normal(int(d * SR))


def modes(x, bank):
    """Strikes something with x; bank: (Hz, seconds to die away, loudness)."""
    return sum(g * resonator(x, f, 2.2 / max(s, .004)) for f, s, g in bank if f < SR * .45)


def hit(r, d, hard=.5):
    """The blow itself: a short thud of noise, brighter the harder it is."""
    t = tax(d)
    return lp(noise(r, d), 500 + 6000 * hard) * np.exp(-t * (90 + 260 * hard))


def timber(r, big=1.0):
    f = r.uniform(85, 130) / big
    return [(f * k * r.uniform(.96, 1.04), s * big, g) for k, s, g in ((1, .16, 1), (2.3, .1, .8), (3.9, .07, .7), (6.1, .045, .5), (9.7, .03, .35), (14.5, .02, .22))]


def iron(r, base, long=1.0, n=9):
    """Plate or bar: many clanging modes that don't agree with each other."""
    return [(base * k * r.uniform(.985, 1.015), long * 1.1 / k ** .6, 1 / k ** .45) for k in (1, 1.59, 2.14, 2.65, 3.16, 4.06, 5.4, 6.9, 8.8)[:n]]


def tin(r, base):
    """A thin loose sheet: buzzy, short and dense."""
    return [(base * r.uniform(1, 9), r.uniform(.03, .16), r.uniform(.3, 1)) for _ in range(16)]


def knock(r, bank, d=.9, hard=.5):
    return unit(modes(hit(r, d, hard), bank)) * (1 - (tax(d) / d) ** 3)


def slips(r, d, rate, rough=.35):
    """Stick and slip: a run of little jerks at rate(time) a second, never even."""
    x, t = np.zeros(int(d * SR)), 0.0
    while t < d - .002:
        x[int(t * SR)] = r.uniform(.35, 1) * (1 if r.random() < .8 else 1.7)
        t += max(.0011, (1 + rough * r.standard_normal()) / max(2, rate(t)))
    return x


def groan(r, d, bank, lo, hi, rough=.3):
    """A joint or hinge under a slow load: it creaks slowly, catches, lets go."""
    pts = np.sort(r.uniform(0, d, 4))
    vals = r.uniform(lo, hi, 6)
    at = lambda t: float(np.interp(t, [0, *pts, d], vals))
    x = modes(slips(r, d, at, rough), bank)
    holds = np.clip(.75 + .5 * smooth_noise(r, len(x), 3), .05, 1.4)
    return unit(x * holds * env([(0, 0), (d * .12, .7), (d * .55, 1), (d * .85, .6), (d, 0)], d, .03))


def rust(r, d, lo=500, hi=3800, rate=46):
    """Dry metal dragged along dry metal."""
    x = bp(noise(r, d), lo, hi) * np.clip(.4 + .7 * smooth_noise(r, int(d * SR), rate), 0, 2)
    return level(x) * .25


def far(x, r, hz=1400, room=1.2, wet=.5):
    """Somewhere else in the building: dull, and with the big rooms behind it."""
    n = int(room * SR)
    t = np.arange(n) / SR
    ir = lp(r.standard_normal(n), hz) * np.exp(-t * 5.5 / room) * np.clip(t * 40, 0, 1)
    ir = ir / (np.sqrt(np.sum(ir ** 2)) + 1e-9)
    size = 1 << int(np.ceil(np.log2(len(x) + n)))
    tail = np.fft.irfft(np.fft.rfft(x, size) * np.fft.rfft(ir, size), size)[:len(x) + n]
    out = tail * wet
    out[:len(x)] += lp(x, hz) * (1 - wet * .6)
    return out


def drop(r, f=None, deep=.5, d=.35):
    """One drip into shallow water: a tick, then the bubble it traps, rising."""
    n, f = int(d * SR), f or r.uniform(650, 1500)
    t = np.arange(n) / SR
    u = np.clip(t - .012, 0, None)
    ph = 2 * np.pi * np.cumsum(f * (1 + 1.6 * u / (.05 + u) * .4)) / SR
    return np.sin(ph) * np.exp(-u * (16 + 40 * (1 - deep))) * (t > .012) * .8 + hp(r.standard_normal(n), 2500) * np.exp(-t * 700) * .25


def loop(x, over):
    """Cuts a loop with no seam: its end is folded, evenly in power, over its start."""
    k = int(over * SR)
    a = np.sin(np.linspace(0, np.pi / 2, k))
    y = x[:-k].copy()
    y[:k] = y[:k] * a + x[-k:] * a[::-1]
    return y


def wind(r, d, tones, gust):
    """Air over the open tops of the silos: each one hums at its own low note as the wind finds it."""
    n, out = int(d * SR), 0
    src = r.standard_normal(n)
    for f, g in tones:
        own = np.clip(gust * (.7 + .5 * smooth_noise(r, n, .22)), 0, None) ** 1.6
        out = out + level(resonator(resonator(src, f, f * .09), f * 1.004, f * .12)) * own * g
        out = out + level(resonator(src, f * 3.02, f * .2)) * own ** 1.5 * g * .16
    return out


# ------------------------------------------------------------------ the empty mill

@snd("ambient.backrooms.mill", AMB, "fisher_mill_loop", 1, -9, None, 1.0, None, True)
def _(v, r):
    d = 50
    n = int(d * SR)
    gust = np.clip(.55 + .38 * smooth_noise(r, n, .09) + .12 * smooth_noise(r, n, .5), .12, 1.6)
    air = level(lp(noise(r, d), 170)) * .3 + level(bp(noise(r, d), 200, 900)) * .11 * gust ** 1.5
    x = air + wind(r, d, ((57, .3), (84, .34), (119, .3), (176, .2)), gust)
    leak = level(bp(noise(r, d), 1300, 2600)) * np.clip(gust - .85, 0, None) ** 1.4 * .22       # through a broken pane, at the top of a gust
    x = x + leak
    for _ in range(5):                                                                          # grit and flour coming down off a ledge
        k = r.uniform(1.4, 3)
        s = level(hp(noise(r, k), 3200)) * np.clip(smooth_noise(r, int(k * SR), 30), 0, None) * env([(0, 0), (.2, 1), (k, 0)], k, .05)
        x = x + np.roll(np.pad(s * r.uniform(.03, .07), (0, n - len(s))), int(r.uniform(0, d - 6) * SR))
    return loop(x, 6)


@snd("ambient.backrooms.mill.creak", AMB, "fisher_mill_creak", 8, -9, "Old timber creaks", .6)
def _(v, r):
    d = r.uniform(1.4, 3.6)
    x = groan(r, d, timber(r, r.uniform(.8, 1.7)), 7, r.uniform(26, 60))
    parts = [(0, x)]
    if v % 3 == 0:                                                                              # and it settles, with a crack
        parts.append((d * r.uniform(.6, .8), knock(r, timber(r, 1.1), .7, .8) * .8))
    return far(mix(d + .6, parts), r, 3200, .9, .3)


@snd("ambient.backrooms.mill.bang", AMB, "fisher_mill_bang", 7, -7, "Something falls, far off", .7)
def _(v, r):
    if v % 7 in (0, 4):                                                                         # a steel door, let go by the wind
        x = mix(2.6, [(0, rust(r, .5) * .3), (.45, knock(r, iron(r, 74, 1.4), 2, .35)), (.45, hit(r, .5, .05) * 1.5), (.72, knock(r, iron(r, 81, .8), 1.4, .3) * .35)])
    elif v % 7 in (1, 5):                                                                       # a loose bolt: down a stair, one step at a time
        b, parts, t, gap = iron(r, r.uniform(620, 900), .22, 6), [], 0, .34
        for k in range(7 + v):
            parts.append((t, knock(r, b, .5, .9) * r.uniform(.4, 1) * .9 ** k))
            t += gap * r.uniform(.8, 1.15)
            gap *= .96 if k < 6 else .7
        x = mix(t + .8, parts)
    elif v % 7 in (2, 6):                                                                       # a plank goes over
        w = timber(r, 1.2)
        x = mix(1.8, [(0, groan(r, .45, w, 20, 60) * .3), (.5, knock(r, w, 1, .7)), (.5, hit(r, .4, .1) * .8), (.66, knock(r, w, .8, .6) * .5), (.77, knock(r, w, .7, .5) * .25), (.84, knock(r, w, .6, .5) * .12)])
    else:                                                                                       # a sheet of roof comes down flat
        s = tin(r, 130)
        x = mix(2.4, [(0, knock(r, s, 1.6, .7)), (.05, unit(modes(noise(r, 1.4) * np.exp(-tax(1.4) * 5) * .2, s)) * .5), (.3, knock(r, s, 1, .6) * .4), (.42, knock(r, s, .8, .6) * .2)])
    return far(x, r, r.uniform(1100, 2000), 1.9, .55)


@snd("ambient.backrooms.mill.creepy", AMB, "fisher_mill_creepy", 7, -10, "Something in the mill", .65)
def _(v, r):
    if v == 0 or v == 4:                                                                        # footsteps on the floor above. They stop over you
        w, parts, t = timber(r, 1.5), [], 0
        for k in range(6 + v // 2):
            parts += [(t, knock(r, w, .6, .12) * r.uniform(.75, 1)), (t + .11, groan(r, .3, w, 18, 50) * r.uniform(.03, .12))]
            t += r.uniform(.62, .74)
        parts.append((t + 1.1, groan(r, .9, w, 9, 22) * .3))                                     # its weight shifting
        x, hz = mix(t + 2.4, parts), 750
    elif v == 1:                                                                                # a chain pulled up through a hole, link by link, then let go
        parts, t = [], 0
        for k in range(26):
            parts.append((t, knock(r, iron(r, r.uniform(1100, 1700), .1, 5), .25, .8) * r.uniform(.15, .5)))
            t += r.uniform(.09, .2) if k < 17 else r.uniform(.02, .05)
        parts.append((t, knock(r, iron(r, 420, .5), .9, .5)))
        x, hz = mix(t + 1.2, parts), 2100
    elif v == 2 or v == 5:                                                                      # something knocks on a pipe. Lower down, it's answered
        p, q, parts = iron(r, 205, .8, 7), iron(r, 168, 1.1, 7), []
        t = 0
        for k in range(3):
            parts.append((t, knock(r, p, 1.2, .5) * .9))
            t += r.uniform(.42, .5)
        t += 1.5
        for k in range(3 if v == 2 else 4):
            parts.append((t, lp(knock(r, q, 1.6, .3), 700) * .5))
            t += r.uniform(.42, .5)
        x, hz = mix(t + 1.6, parts), 1500
    elif v == 3:                                                                                # a door opens slowly, a long way off, and doesn't shut
        x, hz = groan(r, 4.2, [(f, .05, g) for f, g in ((390, 1), (640, .7), (1010, .8), (1530, .4))], 45, 210, .1), 1700
    else:                                                                                       # something heavy dragged a little way, and stopped. Then again
        def drag(k):
            return level(lp(noise(r, k), 420) * np.clip(.5 + .7 * smooth_noise(r, int(k * SR), 14), 0, 2)) * env([(0, 0), (.15, 1), (k - .1, .8), (k, 0)], k, .02) * .3 + rust(r, k, 700, 1900, 22) * .1
        x, hz = mix(5.4, [(0, drag(1.5)), (2.5, drag(1.1)), (4.4, drag(.5))]), 900
    return far(x, r, hz, 2.2, .5)


@snd("ambient.backrooms.mill.pigeon", AMB, "mill_pigeon", 6, -12, "Pigeons, up in the beams", .5)
def _(v, r):
    def coo(f, d):                                                                              # a round, closed note, purring
        t = tax(d)
        bend = f * (1 + .1 * np.sin(np.pi * t / d) + .008 * smooth_noise(r, len(t), 9))
        ph = 2 * np.pi * np.cumsum(bend) / SR
        purr = 1 - .45 * (.5 + .5 * np.sin(2 * np.pi * r.uniform(23, 28) * t))
        return (np.sin(ph) + .16 * np.sin(2 * ph) + .05 * np.sin(3 * ph) + .05 * level(bp(r.standard_normal(len(t)), 300, 900))) * purr * env([(0, 0), (d * .25, .9), (d * .7, 1), (d, 0)], d, .02)

    def flap(k, t0=0.0):
        parts, t = [], t0
        for i in range(k):
            w = .07
            parts.append((t, level(bp(noise(r, w), 350, 4200)) * env([(0, 0), (.012, 1), (w, 0)], w, .004) * r.uniform(.12, .2) * min(1, 1.3 - i / k)))
            if i < 4: parts.append((t, knock(r, [(900, .02, 1), (1700, .012, .6)], .06, .8) * .25))   # the wings clapping as it takes off
            t += r.uniform(.085, .11)
        return parts, t
    if v in (2, 5):
        parts, t = flap(11 + v)
        return far(mix(t + .5, parts), r, 5000, 1.4, .4)
    f, parts, t = r.uniform(300, 370), [], 0
    for _ in range(2 + v % 2):
        for d, k, g in ((.2, .96, .5), (.62, 1.08, 1), (.34, 1, .75), (.42, .93, .8)):
            parts.append((t, coo(f * k, d) * g))
            t += d + .06
        t += r.uniform(.5, .9)
    return far(mix(t, parts), r, 2600, 1.5, .4)


@snd("ambient.backrooms.mill.drip", AMB, "mill_drip", 6, -13, "Dripping", .5)
def _(v, r):
    parts, t = [], 0
    for k in range(1 + v % 3):
        parts.append((t, drop(r, deep=r.uniform(.3, .9)) * r.uniform(.6, 1)))
        t += r.uniform(.9, 1.7)
    if v == 4: parts.append((.3, knock(r, tin(r, 260), .4, .9) * .5))                             # on tin
    return far(mix(t + .3, parts), r, 6000, 1.4, .35)


@snd("ambient.backrooms.mill.sheet", AMB, "mill_sheet", 6, -11, "Loose metal rattles in the wind", .55)
def _(v, r):
    d = r.uniform(3, 5)
    n, s = int(d * SR), tin(r, r.uniform(110, 170))
    push = np.clip(env([(0, 0), (d * .35, 1), (d * .6, .7), (d, 0)], d, .1) * (1 + .4 * smooth_noise(r, n, 2)), 0, None)
    x, t = np.zeros(n), .3
    while t < d - .1:                                                                           # it lifts, and slaps back
        p = push[int(t * SR)]
        if p > .25: x[int(t * SR)] += p ** 1.5 * r.uniform(.3, 1)
        t += r.uniform(.045, .11) * (1.6 - min(1, p))
    x = unit(modes(lp(x, 3500), s)) + level(bp(noise(r, d), 160, 700)) * push ** 1.5 * .09
    if v % 2: x = x + mix(d, [(d * .55, groan(r, .8, [(f, .04, 1) for f in (520, 830, 1370)], 60, 170, .15) * .25)])
    return far(x, r, 3400, 1.3, .35)


@snd("ambient.backrooms.mill.gust", AMB, "mill_gust", 4, -11, "Wind in the silos", .7)
def _(v, r):
    d = r.uniform(7, 10)
    e = env([(0, 0), (d * .4, 1), (d * .6, .85), (d, 0)], d, .3)
    f = r.uniform(48, 66)
    x = wind(r, d, ((f, .5), (f * 1.5, .5), (f * 2.02, .4), (f * 3.1, .25)), e * 1.2 + .02) + level(bp(noise(r, d), 250, 1100)) * e ** 2 * .16
    return x * e ** .5


# ------------------------------------------------------------------ Momo's den: small, soft, close

@snd("ambient.backrooms.den", AMB, "den_loop", 1, -12, None, 1.0, None, True)
def _(v, r):
    d = 38
    n = int(d * SR)
    x = level(lp(noise(r, d), 110)) * .34 + level(bp(noise(r, d), 120, 420)) * .07                # hung with cloth: no air moves in here
    x = x + wind(r, d, ((57, .16), (84, .1)), np.clip(.5 + .3 * smooth_noise(r, n, .1), .05, 1.2))   # the mill's wind, through a lot of earth
    t = 0
    while t < d - 6:                                                                            # and the hoard, settling under its own weight
        t += r.uniform(3, 7)
        s = unit(modes(slips(r, .3, lambda _t: 60, .8), [(1900, .006, 1), (3300, .004, .7)])) * r.uniform(.015, .04)
        i = int(min(t, d - 1) * SR)
        x[i:i + len(s)] += s
    return loop(x, 5)


@snd("ambient.backrooms.den.rustle", AMB, "den_rustle", 7, -13, "Something shifts in the hoard", .6)
def _(v, r):
    d = r.uniform(.9, 2.1)
    n = int(d * SR)
    move = np.clip(.3 + .6 * smooth_noise(r, n, 5), .04, None) * env([(0, 0), (.1, 1), (d * .7, .8), (d, 0)], d, .04)
    cloth, paper = level(bp(noise(r, d), 700, 3600)) * move * .22, unit(modes(slips(r, d, lambda t: 130, 1.2) * move, [(2300, .004, 1), (3900, .003, .9), (6400, .002, .6)])) * .6
    x = cloth * (1.4 if v % 2 else .7) + paper * (.4 if v % 2 else 1)
    if v in (2, 5):                                                                             # and one of the things she's kept rolls off
        b = iron(r, r.uniform(1500, 2300), .1, 5)
        x = mix(d + 1, [(0, x)] + [(d * .6 + a, knock(r, b, .3, .8) * g) for a, g in ((0, .5), (.16, .3), (.27, .18), (.34, .1))])
    return x


@snd("ambient.backrooms.den.drip", AMB, "den_drip", 5, -15, "Dripping", .5)
def _(v, r):
    x = mix(.7, [(0, lp(drop(r, r.uniform(420, 800), .8), 2600)), (0, hit(r, .2, .15) * .25)])      # into mud, not water
    return x if v % 2 else mix(1.6, [(0, x), (r.uniform(.7, .9), x * .6)])


@snd("ambient.backrooms.den.creak", AMB, "den_creak", 5, -13, "Shelving creaks", .5)
def _(v, r):
    d = r.uniform(.9, 2)
    return lp(groan(r, d, timber(r, .6), 14, 70), 3000) + mix(d, [(d * .5, knock(r, timber(r, .5), .3, .3) * .3)])


@snd("ambient.backrooms.den.preen", AMB, "den_preen", 6, -17, "Something picks at itself", .6, 10)
def _(v, r):
    parts, t = [], 0
    for _ in range(r.integers(3, 7)):                                                           # nails on bare skin; a small wet pull; a wait
        d = r.uniform(.16, .4)
        parts.append((t, level(bp(noise(r, d), 900, 5200)) * np.clip(.4 + .6 * smooth_noise(r, int(d * SR), 24), .05, None) * env([(0, 0), (.03, 1), (d, 0)], d, .01) * .16))
        if r.random() < .6: parts.append((t + d * .8, m.pop(r, r.uniform(500, 900)) * .25 + 0))
        if r.random() < .4: parts.append((t + d * .7, m.crackle(.2, r, .5) * .3))
        t += d + r.uniform(.12, .7)
    return mix(t + .2, parts)


# ------------------------------------------------------------------ the blob and the Lifeform

def wet(r, d, dense=1.0, f=900):
    """Slime moving: bubbles pulled long and let go."""
    parts, t = [], 0
    while t < d - .08:
        k = r.uniform(.03, .11)
        u = tax(k)
        a, b = f * r.uniform(.3, 1), f * r.uniform(.5, 1.9)
        parts.append((t, np.sin(2 * np.pi * np.cumsum(a + (b - a) * u / k) / SR) * np.sin(np.pi * u / k) ** 2 * r.uniform(.1, .6)))
        t += r.exponential(.035 / dense)
    x = mix(d, parts)
    return x + level(bp(noise(r, d), 180, 1500)) * np.clip(.3 + .6 * smooth_noise(r, len(x), 11), .06, None) * .12


def flesh(r, d, a, b, hard=.2):
    """One thick, full thud, sinking in pitch."""
    t = tax(d)
    ph = 2 * np.pi * np.cumsum(b + (a - b) * np.exp(-t * 22)) / SR
    return (np.sin(ph) * np.exp(-t * 11) + lp(noise(r, d), 260 + 900 * hard) * np.exp(-t * 26) * .7) * (1 - (t / d) ** 3)


@snd("entity.slime_blob.heartbeat", BLOB, "heartbeat", 3, -4, "Something beats", 1.0, 20)
def _(v, r):                                                                                    # the swells are at 0.08 and 0.31 seconds: see BlobShape.beat
    lub, dub = flesh(r, .5, 92, 44), flesh(r, .45, 108, 54)
    return mix(1.15, [(.03, lub), (.05, wet(r, .3, .8, 420) * .22), (.25, dub * .62), (.27, wet(r, .32, .7, 520) * .16), (.5, wet(r, .5, .25, 700) * .07)])


@snd("entity.slime_blob.burst", BLOB, "burst", 2, -1.5, "Blob bursts open", 1.0, 32)
def _(v, r):                                                                                    # it tears, sags, and something pulls itself up out of it, for two seconds
    tear = level(bp(noise(r, .7), 300, 4200)) * np.clip(smooth_noise(r, int(.7 * SR), 34), 0, None) * env([(0, 0), (.02, 1), (.3, .6), (.7, 0)], .7, .004) * .4
    parts = [(0, flesh(r, .5, 130, 42, 1)), (.01, tear), (.03, wet(r, 1, 2.2, 1000) * .6), (.35, flesh(r, .6, 70, 38) * .5)]
    for at, g in ((.62, .6), (.98, .7), (1.45, .5)):                                             # a hand, the other hand, a foot
        parts += [(at, flesh(r, .35, 120, 60, .7) * g), (at, wet(r, .3, 1.6, 850) * g * .6)]
    parts.append((.8, wet(r, 1.5, .9, 600) * .4))
    parts.append((1.15, voicing(r, 1.5, 58, 74, 50, .5) * .5))
    parts += [(2.1 + r.uniform(0, 1) ** 1.2, drop(r, r.uniform(300, 700), .8) * .25) for _ in range(6)]
    return mix(3.4, parts)


def voicing(r, d, a, b, c, airy=.35, vowels=((0, "uh"), (.5, "o"), (1, "u"))):
    """The Lifeform's voice: very low, from a chest full of slime, and not using a mouth."""
    f = lambda t: np.interp(t, [0, d * .4, d], [a, b, c])
    x = level(m.voice(d, f, r, [(k * d, w) for k, w in vowels], rd=.55, nasal=.75, tract_len=1.45, breath=airy, jitter=.035, wander=.04, sub=.5, fry=.25))
    under = level(m.voice(d, lambda t: f(t) * .749, r, [(0, "u"), (d, "uh")], rd=.8, nasal=.6, tract_len=1.6, breath=.4, jitter=.05))
    gurgle = wet(r, d, .9, 480)[:len(x)]
    k = min(len(x), len(under), len(gurgle))
    x = lp(x[:k] * .7 + under[:k] * .4, 1500) * (1 + .5 * np.clip(smooth_noise(r, k, 17), -1, 1)) + gurgle[:k] * .9
    e = env([(0, 0), (d * .18, .8), (d * .5, 1), (d, 0)], d, .05)
    return x[:len(e)] * e[:k] * .3


@snd("entity.slime_walker.ambient", BLOB, "walker_ambient", 5, -5, "Something groans, deep and wet", 1.0, 24)
def _(v, r):
    d = r.uniform(1.8, 3.2)
    if v == 3:                                                                                  # or only breathes, through something thick
        return mix(d + .4, [(0, lp(m.breath(d * .45, r, "wet", True, .7), 1500) * .5), (d * .5, lp(m.breath(d * .5, r, "wet", False, .7), 1100) * .6), (.1, wet(r, d, .8, 500) * .3)])
    p = r.uniform(46, 60)
    return mix(d + .4, [(0, voicing(r, d, p, p * r.uniform(1.15, 1.45), p * .85)), (d * .8, wet(r, .5, .6, 500) * .15)])


@snd("entity.slime_walker.hurt", BLOB, "walker_hurt", 4, -4, "Something groans in pain", 1.0, 16)
def _(v, r):
    d = r.uniform(.6, .95)
    p = r.uniform(82, 105)
    return mix(d + .3, [(0, flesh(r, .3, 170, 70, .9) * .6), (0, wet(r, .35, 2.2, 1100) * .4), (.05, voicing(r, d, p, p * 1.5, p * .6, .4, ((0, "o"), (.3, "a"), (1, "u"))))])


@snd("entity.slime_walker.death", BLOB, "walker_death", 2, -3, "A long groan, collapsing into slime", 1.0, 24)
def _(v, r):
    return mix(4.6, [(0, voicing(r, 3, 88, 70, 30, .5)), (1.4, wet(r, 2.6, 1.5, 700) * .5), (1.7, flesh(r, .5, 90, 42) * .6), (2.25, flesh(r, .6, 80, 36) * .9),
                     (2.3, level(lp(noise(r, 1.2), 900)) * env([(0, 0), (.04, 1), (1.2, 0)], 1.2, .01) * .16), (3.2, wet(r, 1.3, .35, 600) * .3)])


@snd("entity.slime_walker.step", BLOB, "walker_step", 6, -8, "Slow, sludgy footsteps", 1.0, 16)
def _(v, r):
    lift = r.uniform(.22, .3)                                                                   # down: a bare slap. Up: it comes unstuck
    return mix(.75, [(0, flesh(r, .3, r.uniform(95, 125), 55, .5) * .8), (.005, level(bp(noise(r, .12), 500, 3500)) * np.exp(-tax(.12) * 45) * .22), (.03, wet(r, .2, 1.3, 700) * .3),
                     (lift, wet(r, .25, 2.4, 1500) * .28), (lift + .22, drop(r, r.uniform(500, 900), .3, .12) * .2)])


@snd("entity.slime_blob.melt", BLOB, "melt", 2, -5, "Something melts down", 1.0, 24)
def _(v, r):
    return mix(3.2, [(0, wet(r, 2.6, 1.6, 650) * .6), (.1, level(lp(noise(r, 2.4), 600)) * env([(0, 0), (.3, 1), (2.4, 0)], 2.4, .05) * .14), (.4, flesh(r, .6, 75, 36) * .6)] +
               [(1.6 + k * .3 + r.uniform(0, .2), drop(r, r.uniform(320, 800), .8) * .3) for k in range(5)])


# ------------------------------------------------------------------ things you can work

@snd("block.backrooms.mill.door_slide", MILL, "door_slide", 3, -3, "A steel door grinds along its rail", 1.0, 32)
def _(v, r):
    d = r.uniform(1.5, 1.8)
    n = int(d * SR)
    e = env([(0, 0), (.12, 1), (d * .7, .85), (d, 0)], d, .03)
    roll = np.zeros(n)
    t = .05
    while t < d - .05:                                                                          # two flat-sided wheels going round
        roll[int(t * SR)] = r.uniform(.5, 1)
        t += r.uniform(.07, .1)
    plate = iron(r, 66, .5)
    x = unit(modes(lp(roll, 1500), plate)) * .7 + rust(r, d, 300, 2600, 30) * .5 + level(lp(noise(r, d), 160)) * .16
    x = x * e + groan(r, d, [(f * r.uniform(.95, 1.05), .05, g) for f, g in ((560, 1), (910, .8), (1480, .7), (2300, .4))], 90, 330, .12) * .33
    return mix(d + 1.3, [(0, knock(r, plate, .8, .4) * .5), (.06, x), (d, knock(r, iron(r, 71, 1.0), 1.3, .5)), (d, hit(r, .4, .05) * .8)])


@snd("block.backrooms.mill.door_stuck", MILL, "door_stuck", 3, -5, "A rusted door won't move", 1.0, 20)
def _(v, r):
    p = iron(r, 69, .45)
    return mix(1.5, [(0, knock(r, p, 1, .4)), (0, hit(r, .3, .06) * .7), (.13, knock(r, p, .7, .5) * .45), (.24, groan(r, .45, [(480, .04, 1), (830, .04, .8), (1390, .03, .5)], 50, 130, .3) * .3), (.72, rust(r, .2) * .15)])


@snd("block.backrooms.mill.chest", MILL, "chest", 3, -6, "A rusted lid opens", 1.0, 16)
def _(v, r):
    return mix(1.8, [(0, knock(r, iron(r, 330, .12, 6), .4, .7) * .5), (.12, groan(r, .95, [(f * r.uniform(.94, 1.06), .04, g) for f, g in ((620, 1), (1040, .9), (1720, .6), (2700, .3))], 60, 240, .15) * .6),
                     (.15, rust(r, .8) * .2), (1.1, knock(r, iron(r, 185, .35), .7, .4) * .6)])


@snd("block.backrooms.mill.den_chest", MILL, "den_chest", 2, -7, "A heavy lid is lifted", 1.0, 16)
def _(v, r):
    return mix(2.4, [(0, groan(r, 1.5, timber(r, .8), 16, 60) * .7), (.2, groan(r, 1.2, [(410, .05, 1), (700, .04, .7), (1180, .03, .5)], 30, 110, .2) * .35), (1.5, knock(r, timber(r, 1.3), .8, .2)), (1.6, level(bp(noise(r, .6), 400, 1800)) * env([(0, 0), (.05, 1), (.6, 0)], .6, .02) * .05)])


@snd("block.backrooms.mill.lock", MILL, "lock", 4, -7, "A rusted lock rattles", 1.0, 16)
def _(v, r):
    b = iron(r, r.uniform(780, 960), .09, 6)
    return mix(.8, [(0, hit(r, .2, .2) * .5)] + [(a + r.uniform(0, .02), knock(r, b, .3, .8) * g) for a, g in ((0, 1), (.07, .5), (.15, .6), (.21, .25), (.3, .15))])


@snd("block.backrooms.mill.lock_break", MILL, "lock_break", 2, -4, "A lock snaps", 1.0, 20)
def _(v, r):
    b = iron(r, 720, .14, 7)
    return mix(1.3, [(0, hit(r, .2, 1) * .5), (0, knock(r, b, .6, 1)), (.3, flesh(r, .2, 130, 70, .3) * .12), (.31, knock(r, b, .3, .5) * .35), (.42, knock(r, b, .2, .4) * .12)])


@snd("block.backrooms.mill.lever", MILL, "lever", 3, -7, "A heavy switch is thrown", 1.0, 16)
def _(v, r):
    b = iron(r, r.uniform(430, 520), .08, 6)
    return mix(.8, [(0, groan(r, .16, [(1300, .02, 1), (2100, .015, .6)], 90, 200) * .18), (.15, knock(r, b, .4, .8)), (.15, hit(r, .2, .15) * .8), (.19, knock(r, b, .3, .7) * .35), (.2, level(bp(noise(r, .25), 2500, 6000)) * np.exp(-tax(.25) * 22) * .02)])


@snd("block.backrooms.mill.button", MILL, "button", 3, -12, "A button clicks", 1.0, 12)
def _(v, r):
    b = [(1500 * r.uniform(.95, 1.05), .012, 1), (2700, .008, .7), (420, .02, .5)]
    return mix(.35, [(0, knock(r, b, .1, .9)), (.085, knock(r, b, .1, .8) * .45)])


@snd("block.backrooms.mill.coal", MILL, "coal", 4, -7, "Coal rattles", 1.0, 16)
def _(v, r):
    return mix(1.1, [(abs(r.normal(0, .16)) + .01, knock(r, [(r.uniform(700, 2400), .012, 1), (r.uniform(2500, 5200), .006, .8), (r.uniform(180, 340), .02, .5)], .12, .8) * r.uniform(.1, .8)) for _ in range(26)]
               + [(.02, level(hp(noise(r, .6), 2000)) * np.exp(-tax(.6) * 9) * .06)])


@snd("block.backrooms.mill.fire_takes", MILL, "fire_takes", 2, -5, "A fire takes", 1.0, 24)
def _(v, r):
    d = 2.6
    draw = level(lp(noise(r, d), 260)) * env([(0, 0), (.35, 1), (1, .7), (d, 0)], d, .06) * (1 + .3 * smooth_noise(r, int(d * SR), 9)) * .3
    return mix(d + .8, [(0, draw), (.1, embers(r, 2.2, 14) * .5), (.05, level(bp(noise(r, 1), 400, 1600)) * env([(0, 0), (.25, 1), (1, 0)], 1, .04) * .08), (1.5, knock(r, iron(r, 95, .8), 1.4, .4) * .6)])


def embers(r, d, rate):
    x = np.zeros(int(d * SR))
    for _ in range(int(rate * d)):
        i = r.integers(0, len(x) - 400)
        x[i] += r.uniform(.1, 1) ** 2.5
    return unit(modes(x, [(1100, .004, .8), (2300, .003, 1), (5200, .0015, .8)]))


@snd("block.backrooms.mill.fire", MILL, "fire", 4, -11, "A boiler fire burns", 1.0, 16)
def _(v, r):
    d = 1.9
    e = env([(0, 0), (.4, 1), (1.4, 1), (d, 0)], d, .06)
    return (level(lp(noise(r, d), 210)) * (1 + .35 * smooth_noise(r, int(d * SR), 8)) * .22 + level(bp(noise(r, d), 350, 1100)) * .035 + embers(r, d, 8) * .55) * e


@snd("block.backrooms.mill.fire_out", MILL, "fire_out", 2, -8, "A fire goes out", 1.0, 20)
def _(v, r):
    d = 3
    x = level(bp(noise(r, d), 900, 6500)) * env([(0, 0), (.05, 1), (.5, .45), (d, 0)], d, .02) * .18 + level(lp(noise(r, d), 200)) * env([(0, 1), (1.2, .2), (d, 0)], d, .05) * .16
    parts, t = [(0, x)], .5
    for k in range(6):                                                                          # the iron ticking as it cools
        parts.append((t, knock(r, iron(r, r.uniform(900, 1500), .05, 5), .2, .9) * r.uniform(.1, .3)))
        t += r.uniform(.2, .55)
    return mix(d + .4, parts)


@snd("block.backrooms.mill.flour_blast", MILL, "flour_blast", 2, -.8, "The flour goes up", 1.0, 90)
def _(v, r):
    d = 5
    t = tax(d)
    puff = level(bp(noise(r, d), 90, 900)) * env([(0, 0), (.1, .7), (.22, 1), (.9, .3), (2.4, .06), (d, 0)], d, .01) * .5      # dust burning: it whumps rather than cracks
    low = np.sin(2 * np.pi * np.cumsum(28 + 46 * np.exp(-np.clip(t - .1, 0, None) * 5)) / SR) * env([(0, 0), (.1, .4), (.16, 1), (1.3, .2), (d, 0)], d, .01) * 1.3
    roar = level(lp(noise(r, d), 420)) * env([(0, 0), (.3, .5), (1.4, .3), (d, 0)], d, .05) * .3
    parts = [(0, puff + low + roar), (.2, unit(modes(noise(r, 2.4) * np.exp(-tax(2.4) * 3), tin(r, 150))) * .35)]
    parts += [(1 + r.uniform(0, 2.6), knock(r, tin(r, 200) if k % 3 else iron(r, 500, .15, 5), .5, .7) * r.uniform(.04, .16)) for k in range(12)]
    return np.tanh(mix(d, parts) * 1.3)


@snd("block.backrooms.mill.scale", MILL, "scale", 3, -10, "The scale takes a weight", 1.0, 16)
def _(v, r):
    b = iron(r, 240, .2, 7)
    return mix(1.4, [(0, hit(r, .3, .08) * .8), (.02, knock(r, b, .8, .4)), (.17, knock(r, b, .5, .4) * .35), (.28, groan(r, .6, [(1200, .02, 1), (1900, .02, .7)], 30, 90) * .14), (.95, knock(r, iron(r, 900, .06, 5), .2, .7) * .15)])


@snd("block.backrooms.mill.flour", MILL, "flour", 4, -14, "Flour slides", 1.0, 12)
def _(v, r):
    d = r.uniform(.6, .9)
    return level(bp(noise(r, d), 600, 5000)) * np.clip(.5 + .5 * smooth_noise(r, int(d * SR), 18), 0, None) * env([(0, 0), (.04, 1), (.25, .5), (d, 0)], d, .01) * .2 + mix(d, [(0, hit(r, .3, .05) * .8)])


@snd("block.backrooms.mill.crawl", MILL, "crawl", 4, -8, "Scraping through a hole", 1.0, 12)
def _(v, r):
    parts = [(0, flesh(r, .25, 120, 70, .3) * .4), (.62, flesh(r, .25, 110, 65, .3) * .35)]
    for at, d in ((.05, .5), (.65, .6)):
        parts.append((at, level(bp(noise(r, d), 350, 2600)) * np.clip(.4 + .7 * smooth_noise(r, int(d * SR), 26), 0, None) * env([(0, 0), (.1, 1), (d, 0)], d, .02) * .2))
    parts += [(r.uniform(.1, 1.3), knock(r, [(r.uniform(900, 3000), .008, 1), (r.uniform(300, 600), .01, .6)], .1, .8) * r.uniform(.05, .3)) for _ in range(14)]
    return mix(1.6, parts)


@snd("block.backrooms.mill.machine_iron", MILL, "machine_iron", 4, -8, "Dead iron rings", 1.0, 16)
def _(v, r):
    b = iron(r, r.uniform(105, 160), .7)
    return mix(1.8, [(0, hit(r, .2, .12) * .5), (0, knock(r, b, 1.7, .4)), (.3, rust(r, .25, 900, 3500) * .05)])


@snd("block.backrooms.mill.machine_wood", MILL, "machine_wood", 4, -8, "A hollow wooden knock", 1.0, 16)
def _(v, r):
    w = timber(r, r.uniform(.7, 1.1))
    return mix(.9, [(0, knock(r, w, .7, .4)), (.02, lp(knock(r, [(r.uniform(140, 200), .09, 1)], .6, .1), 500) * .6), (.22, groan(r, .35, w, 20, 60) * .1)])


@snd("item.backrooms.momos_bell", MILL, "momos_bell", 2, -7, "A small bell rings", 1.0, 32)
def _(v, r):
    f = 1720 * (1 + .01 * v)                                                                    # little, brass, and cracked: two of its notes beat against each other
    def ting():
        n = int(2.4 * SR)
        x = sum(g * ring(n, f * k, q) for k, q, g in ((.5, 1.6, .35), (1, 2.2, 1), (1.006, 2.3, .8), (1.19, 3, .4), (1.99, 4, .5), (2.7, 6, .35), (3.76, 9, .2)))
        return x * (1 - np.linspace(0, 1, n) ** 3) * .3 + np.pad(hit(r, .1, 1), (0, n - int(.1 * SR))) * .15
    return mix(3, [(0, ting()), (.19, ting() * .55), (.36, ting() * .8), (.36, rust(r, .06, 2000, 7000) * .1)])


@snd("item.backrooms.den_compass", MILL, "den_compass", 2, -13, "A needle settles", 1.0, 12)
def _(v, r):
    b, parts, t = [(3100, .03, 1), (5200, .02, .7), (1400, .02, .5)], [], 0
    for k in range(8):                                                                          # it swings, less and less, and stops
        parts.append((t, knock(r, b, .12, 1) * .8 ** k))
        t += .055 + .018 * k
    return mix(t + .4, parts + [(t, knock(r, [(900, .05, 1), (2300, .06, .7)], .3, .7) * .7)])


@snd("item.backrooms.old_medicine", MILL, "old_medicine", 3, -9, "Something bitter is swallowed", 1.0, 12)
def _(v, r):
    parts = [(0, m.swallow(r, .4) / 3)]
    glug = [np.sin(2 * np.pi * np.cumsum(np.linspace(a, a * 1.7, int(.09 * SR))) / SR) * np.sin(np.linspace(0, np.pi, int(.09 * SR))) ** 2 for a in r.uniform(210, 330, 2)]
    return mix(.55, [(0, unit(m.swallow(r, .45)) * .5), (.05, glug[0] * .8), (.2, glug[1] * .55), (.02, knock(r, [(2600, .03, 1), (4100, .02, .5)], .1, .8) * .08)])


@snd("item.backrooms.den_chalk", MILL, "den_chalk", 3, -13, "Chalk on a wall", 1.0, 12)
def _(v, r):
    def stroke(d):
        return (level(bp(noise(r, d), 1500, 6500)) * np.clip(.5 + .6 * smooth_noise(r, int(d * SR), 60), 0, None) * .2 + unit(modes(slips(r, d, lambda t: 420, .1), [(2900, .004, 1)])) * .12) * env([(0, 0), (.02, 1), (d * .8, .8), (d, 0)], d, .005)
    return mix(.75, [(0, stroke(.2)), (.27, stroke(.16)), (0, hit(r, .06, .6) * .3), (.27, hit(r, .06, .6) * .3)])


# ------------------------------------------------------------------ writing it all out

def make(job):
    event, v = job
    folder, file, takes, peak, *_, fn = ALL[event]
    r = rng_for("mill:" + event, v)
    x = np.asarray(fn(v, r), float)
    assert np.all(np.isfinite(x)) and np.std(x) > 0, event
    if not ALL[event][7]:                                                                       # (a loop must keep its lowest notes and its seam)
        x = np.concatenate([np.zeros(int(.008 * SR)), hp(x, 24)])                                 # (a breath of nothing first, or the fade in would eat the blow)
        k = int(min(.25, len(x) / SR * .15) * SR)
        x[-k:] *= np.linspace(1, 0, k) ** 1.5
        m.save(f"{file}{v + 1}" if takes > 1 or event == "entity.slime_blob.heartbeat" else file, x, peak, 3, folder)
    else:
        save_loop(folder, file, x, peak)
    return event


def save_loop(folder, file, x, peak):
    """Like m.save, but the ends aren't faded: they already meet."""
    import os
    import subprocess
    p = subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "s16le", "-ar", str(SR), "-ac", "1", "-i", "-", "-c:a", "libvorbis", "-q:a", "4", os.path.join(folder, file + ".ogg")],
                       input=(unit(x - x.mean()) * 10 ** (peak / 20) * 32767).astype("<i2").tobytes(), check=True)
    return p


def registry():
    sj, lang = json.load(open(ROOT + "sounds.json")), json.load(open(ROOT + "lang/en_us.json"))
    for event, (folder, file, takes, peak, sub, vol, dist, stream, fn) in ALL.items():
        names = [f"{file}{i + 1}" for i in range(takes)] if takes > 1 else [file]
        entry = {}
        if sub:
            key = "subtitles.backrooms." + event.split("backrooms.")[-1] if "backrooms." in event else "subtitles.backrooms." + event.split("entity.")[1]
            entry["subtitle"], lang[key] = key, sub
        rel = folder.split("sounds/")[1]
        entry["sounds"] = [{"name": f"backrooms:{rel}/{n}", "volume": vol, **({"attenuation_distance": dist} if dist and dist != 16 else {}), **({"stream": True} if stream else {})} for n in names]
        sj[event] = entry
    json.dump(sj, open(ROOT + "sounds.json", "w"), indent=1, ensure_ascii=False)
    with open(ROOT + "lang/en_us.json", "w") as f:
        json.dump(lang, f, indent=1, ensure_ascii=False)
        f.write("\n")


if __name__ == "__main__":
    import os
    for d in (AMB, BLOB, MILL): os.makedirs(d, exist_ok=True)
    jobs = [(e, v) for e, a in ALL.items() if not sys.argv[1:] or any(o in e for o in sys.argv[1:]) for v in range(a[2])]
    with ProcessPoolExecutor(2) as pool:
        for _ in pool.map(make, jobs): pass
    registry()
    print("made", len(jobs), "takes of", len({e for e, _ in jobs}), "sounds")
