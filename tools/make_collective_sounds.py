#!/usr/bin/env python3
"""The Collective's sounds, made new for its redesign: loops for a corridor, a great hall, rooms lit by tubes, the tunnels, open places high up and the machine halls;
single sounds from far off, several takes of each; the place building itself where you can't see; and the crying, seven new recordings of it in there. (Nobody has heard them yet.)

    PYTHONPATH=tools/site_audio:tools python3 tools/make_collective_sounds.py [loops|shots|crying|events ...]
"""
import json
import os
import sys

import numpy as np

import impacts
from dsp import SR, air, bp, bumps, chain, colored, fade, fftconv, filt, hp, loopify, lp, make_ir, n_, place, tilt, to_ogg, trim, tt, wander

R = "src/main/resources/assets/backrooms/"
OUT = R + "sounds/ambient/collective/"
os.makedirs(OUT, exist_ok=True)
P2 = 2 * np.pi


def room(x, rng, low, high, wet, dark=6000., gap=0.):
    """x in a concrete space whose sound lasts {low} seconds in the bass and {high} in the treble."""
    h = make_ir(rng, low, high, predelay=gap)
    y = filt(fftconv(np.concatenate([x, np.zeros(n_(.1))]), h), lambda f: air(dark)(f))
    d = np.zeros(len(y)); d[:len(x)] = x
    return d * (1 - wet) + y / (np.sqrt(np.mean(y ** 2)) + 1e-9) * (np.sqrt(np.mean(x ** 2)) + 1e-9) * wet


def loops():
    def out(name, x, level):
        x = loopify(x, 3.)
        to_ogg(OUT + name + ".ogg", x / (np.sqrt(np.mean(x ** 2)) + 1e-9) * 10 ** (level / 20), None, 4)

    L = 27.
    n, t = n_(L), tt(L)
    r = np.random.default_rng(1)
    # a corridor: the mains, somewhere in the wall, and air that isn't going anywhere
    hum = sum(a * np.sin(P2 * f * t + p) * (1 + .12 * wander(r, n, .3)) for f, a, p in ((50, .5, 0), (100, 1, 1), (150, .3, 2), (200, .35, .4), (300, .12, 3), (400, .06, 1)))
    out("hum", hum * .5 + colored(r, n, chain(bp(70, 700), bumps((140, 5, 1.5), (310, 6, 1)), tilt(-4))) * (.8 + .2 * wander(r, n, .15)), -31)
    # a great hall: its own size, breathing
    r = np.random.default_rng(2)
    swell = .65 + .35 * np.sin(P2 * t / 12. + .5) + .15 * wander(r, n, .2)
    x = colored(r, n, chain(bp(28, 420), bumps((41, 9, 3), (66, 10, 2), (97, 12, 1.4)), tilt(-3))) * swell + .22 * colored(r, n, bp(500, 2200)) * np.clip(swell - .5, 0, 1)
    out("hall", x, -28)
    # tubes: hard edges at twice the mains, one of them going
    r = np.random.default_rng(3)
    x = 0
    for k, pan in enumerate((1, .6, .4)):
        ph = P2 * 100 * t * (1 + 0 * k) + k
        x = x + pan * np.tanh(3 * np.sin(ph)) * (1 + .06 * wander(r, n, 4))
    bad = (wander(r, n, 2.4) > .55) * .8
    x = filt(x * .3 + .6 * bad * np.tanh(6 * np.sin(P2 * 100 * t + 2)), chain(hp(180), bumps((2300, 3, 1.5), (4100, 5, 1)), lp(7500))) + .05 * colored(r, n, bp(2000, 9000))
    out("buzz", x, -36)
    # the tunnels: water standing, a drone from under the floor, drips going in
    r = np.random.default_rng(4)
    x = colored(r, n, chain(bp(24, 180), bumps((33, 10, 3), (52, 9, 2)))) * (.8 + .3 * wander(r, n, .12))
    for _ in range(26):
        f, d = r.uniform(700, 1900), tt(.25)
        q = np.sin(P2 * (f * d + 260 * d ** 2)) * np.exp(-d * r.uniform(22, 45))
        place(x, room(q, r, 2.6, 1.1, .75), r.uniform(0, L - 3), r.uniform(.12, .5))
    out("tunnel", x, -29)
    # high up, or under the open: wind that has come a long way over concrete
    r = np.random.default_rng(5)
    g = np.clip(.5 + .5 * wander(r, n, .22) + .2 * wander(r, n, .9), .05, 2)
    x = colored(r, n, chain(bp(60, 900), tilt(-3))) * g
    f0 = 310 + 60 * wander(r, n, .25)                                              # it finds an edge and whistles, just
    x = x + .10 * np.sin(P2 * np.cumsum(f0) / SR) * np.clip(g - .7, 0, 1) ** 1.5 * (1 + .3 * colored(r, n, lp(30)))
    out("wind", x, -28)
    # the machine halls: nothing in there is running. Something under it is
    r = np.random.default_rng(6)
    x = colored(r, n, chain(bp(30, 260), bumps((47, 14, 4), (94, 12, 2)))) * .6 + np.sin(P2 * 23.5 * t) * .5 * (1 + .4 * np.sin(P2 * t * .5))
    knock = np.zeros(n)
    for a in np.arange(.4, L - 2, 1.5):                                                # a turn, very slow
        place(knock, room(impacts.hit_concrete(r, .5), r, 3.2, .8, .9, 500), a, .32 * (1 + .2 * r.standard_normal()))
    out("machine", x + knock, -28)


def shots():
    def takes(name, k, make, gain=.85):
        for i in range(k):
            r = np.random.default_rng(1000 * (sum(map(ord, name)) % 97) + i)
            to_ogg(f"{OUT}{name}{i + 1}.ogg", fade(trim(make(r)), .002, .15), gain, 4)

    def drip(r):
        x = np.zeros(n_(1.2))
        for k in range(r.integers(1, 4)):
            d, f = tt(.2), r.uniform(600, 1700)
            place(x, np.sin(P2 * (f * d + r.uniform(200, 900) * d ** 2)) * np.exp(-d * r.uniform(25, 50)) + .3 * colored(r, len(d), bp(1500, 6000)) * np.exp(-d * 160), .02 + k * r.uniform(.1, .3), .7 ** k)
        return room(x, r, 2.4, 1.0, .5)

    def impact(r):
        k = r.integers(0, 4)
        x = (impacts.pipe_drop(r), impacts.hit_plate(r, 1, "beam"), impacts.scaffold_clank(r), impacts.board_drop(r))[k]
        return room(filt(x, chain(lp(2600), hp(70))), r, 4.2, 1.4, .85, 2600)

    def boom(r):
        t = tt(3.)
        f = r.uniform(26, 38)
        x = np.sin(P2 * np.cumsum(f * (1 + .6 * np.exp(-t * 7))) / SR) * np.exp(-t * 1.6) + .7 * colored(r, len(t), chain(lp(160), tilt(-3))) * np.exp(-t * 2.4)
        for _ in range(r.integers(3, 8)):
            place(x, impacts.hit_concrete(r, .5), r.uniform(.3, 2.), r.uniform(.03, .12))
        return room(x, r, 5, 1.2, .7, 1200)

    def creak(r):                                                                     # a slab taking weight: it slips, and slips, slower and slower
        x = np.zeros(n_(3))
        a, gap = .05, r.uniform(.012, .02)
        while a < 2.3:
            d = tt(.05)
            place(x, np.sin(P2 * r.uniform(80, 130) * d) * np.exp(-d * 90) + .25 * colored(r, len(d), bp(300, 1800)) * np.exp(-d * 180), a, r.uniform(.5, 1) * np.sin(np.pi * a / 2.4))
            gap *= r.uniform(.97, 1.09)
            a += gap
        return room(x, r, 2.8, .9, .6, 3000)

    def vent(r):
        t = tt(4.)
        e = np.sin(np.pi * t / 4) ** 1.5 * (1 + .2 * wander(r, len(t), 5))
        x = colored(r, len(t), chain(bp(140, 1600), bumps((r.uniform(180, 260), 7, 3), (r.uniform(500, 800), 8, 2)))) * e
        rattle = colored(r, len(t), bp(1800, 4200)) * (np.sin(P2 * r.uniform(11, 17) * t) > .93) * e
        return room(x + .3 * rattle, r, 1.8, .7, .4, 4000)

    def build(r):                                                                     # somebody at work a long way off, and then not
        k = r.integers(0, 3)
        if k == 0:
            x = impacts.sequence(r, impacts.hit_concrete, r.integers(4, 9), r.uniform(.45, .8))
        elif k == 1:
            x = np.zeros(n_(6.5))
            t = tt(3.4)                                                                 # a slab dragged, and set down
            place(x, colored(r, len(t), chain(bp(50, 1100), bumps((85, 6, 3)))) * (.5 + .5 * np.abs(wander(r, len(t), 14))) * np.sin(np.pi * np.clip(t / 3.4, 0, 1)) ** .4, .1, .5)
            place(x, impacts.hit_concrete(r, 1), 3.6, 2.2)
            place(x, impacts.hit_concrete(r, .6), 3.72, 1.)
        else:
            x = np.zeros(n_(7))
            t = tt(4.5)                                                                 # wet concrete going down a chute
            place(x, colored(r, len(t), chain(bp(120, 2600), tilt(-3))) * (.6 + .4 * np.abs(wander(r, len(t), 20))) * np.minimum(1, t / .6) * np.minimum(1, (4.5 - t) / 1.2), .1, .6)
            for _ in range(5):
                place(x, impacts.hit_plate(r, .4), r.uniform(.5, 4.5), .1)
        return room(filt(x, chain(lp(1500), hp(45))), r, 4.6, 1.2, .9, 1400)

    takes("drip", 4, drip, .7); takes("impact", 5, impact); takes("boom", 3, boom); takes("creak", 3, creak, .7); takes("vent", 3, vent, .5); takes("build", 6, build)


def crying():
    """The same throat as before (tools/momo_voice.py), recorded again, and in there: further off, and the whole place ringing with it."""
    import make_distant_crying as D
    real = D.OUT
    D.OUT = OUT

    def take(name, seed, length, step, *a, db):
        k = D.Take(seed, length)
        while k.t < length - 3.5:
            step(k, k.t / length)
        D.finish(name, k.buf, k.rng, *a, 1, db=db)

    def sobs(k, p):
        k.sob_cluster(k.rng.uniform(.6, 1)); k.rest(1, 3.4)
        if k.rng.random() < .3: k.sniff(.4)

    def nothing_left(k, p):
        r = k.rng
        k.put(k.v.breath(r.uniform(.8, 1.4), True, shaky=r.integers(2, 6)), .9, (.1, .4))
        k.put(k.v.breath(r.uniform(1, 1.7), False, shaky=r.integers(1, 4)), .8, (.6, 1.6))
        if r.random() < .5: k.whimper(.7)
        k.rest(.6, 2)

    def held(k, p):
        k.stifled(k.rng.uniform(.6, 1)); k.rest(1.2, 3)

    def comes_apart(k, p):
        g = .35 + .65 * p                                                              # (it gets worse)
        if p > .6: k.wail(g)
        k.sob_cluster(g, n=int(1 + 4 * p), pitch=.95 + .25 * p); k.rest(2.2 - 1.8 * p, 3.2 - 2.2 * p)

    def one_note(k, p):
        r, v = k.rng, k.v
        f = v.base * r.uniform(1.05, 1.2)
        d = r.uniform(1.2, 2.2)
        k.put(v.voiced(d, f, f * .93, "mm", breathy=.6, tremble=.05), .7, (.4, 1.)); k.put(v.breath(r.uniform(.5, .9), True, shaky=2), .7, (.3, .9))
        k.rest(.5, 2.4)

    def far(k, p):
        k.sob_cluster(k.rng.uniform(.5, .9), n=int(k.rng.integers(1, 4))); k.rest(2, 4.5)

    def wails(k, p):
        k.wail(k.rng.uniform(.7, 1)); k.sob_cluster(.6); k.rest(1.6, 4)

    take("cry1", 1101, 17, sobs, 1500, .7, 4.2, False, .3, db=-20.5)
    take("cry2", 1202, 19, nothing_left, 1700, .6, 3.6, True, .3, db=-23)
    take("cry3", 1303, 17, held, 1300, .6, 3.4, True, .3, db=-22.5)
    take("cry4", 1404, 22, comes_apart, 1600, .7, 4.6, False, .3, db=-20.5)
    take("cry5", 1505, 18, one_note, 1400, .7, 4.0, False, .3, db=-22)
    take("cry6", 1606, 17, far, 800, .85, 5.2, True, .5, db=-28.5)
    take("cry7", 1707, 18, wails, 1200, .8, 5.0, True, .4, db=-22)
    D.OUT = real


SHOTS = {"drip": (4, "Water drips"), "impact": (5, "Metal clangs, far off"), "boom": (3, "Something huge settles"), "creak": (3, "Concrete creaks"),
         "vent": (3, "Air moves through a vent"), "build": (6, "Something being built, far off")}
LOOPS = {"hum": "Concrete hums", "hall": "A great hall breathes", "buzz": "Fluorescent tubes buzz", "tunnel": "Water stands in the dark", "wind": "Wind over concrete", "machine": "Something turns, very slowly"}


def events():
    d, lang = (json.load(open(R + f)) for f in ("sounds.json", "lang/en_us.json"))
    for k, sub in LOOPS.items():
        d[f"ambient.backrooms.collective.{k}"] = {"subtitle": f"subtitles.backrooms.collective.{k}", "sounds": [{"name": f"backrooms:ambient/collective/{k}", "attenuation_distance": 48, "stream": True}]}
        lang[f"subtitles.backrooms.collective.{k}"] = sub
    for k, (n, sub) in SHOTS.items():
        d[f"ambient.backrooms.collective.{k}"] = {"subtitle": f"subtitles.backrooms.collective.{k}", "sounds": [{"name": f"backrooms:ambient/collective/{k}{i + 1}", "attenuation_distance": 64} for i in range(n)]}
        lang[f"subtitles.backrooms.collective.{k}"] = sub
        if os.path.exists(OUT + k + ".ogg"):
            os.remove(OUT + k + ".ogg")                                                   # (the old single take)
    for i in range(1, 8):
        d[f"ambient.backrooms.collective.cry{i}"] = {"subtitle": "subtitles.backrooms.crying", "sounds": [{"name": f"backrooms:ambient/collective/cry{i}", "attenuation_distance": 96, "stream": True}]}
    json.dump(d, open(R + "sounds.json", "w"), indent=1)
    json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1, ensure_ascii=False)


if __name__ == "__main__":
    for k in sys.argv[1:] or ("loops", "shots", "crying", "events"):
        globals()[k]()
