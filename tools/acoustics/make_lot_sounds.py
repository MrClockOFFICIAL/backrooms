#!/usr/bin/env python3
"""The Parking Lot's sounds (Beta 1.3), through the acoustics toolkit (room.py). None of it has been heard by ear (there is no audio device here).

Loops (sounds/lot/*_loop): aquila (tubes, ducts, a wide concrete room), gild (a warehouse's air and its panels' whine), gothic (a low note round the
vaults), fabled (a neon's buzz and an old clock), garden (leaves where there's no wind, insects), corridors (close and dry), camp (a generator,
a stove, and a lot of people being quiet). One-shots: see one_shots(). Also writes sounds.json and the subtitles.
    python3 tools/acoustics/make_lot_sounds.py   (from the repository root)"""
import json
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(__file__))
import make_studio_rooms as st
import room as ac
from make_basement_sounds import band, tt

SR = ac.SR
st.OUT = OUT = "src/main/resources/assets/backrooms/sounds/lot"
rng = st.rng = np.random.default_rng(1301)
noise, hum, slow, save = st.noise, st.hum, st.slow, st.save
GARAGE = ac.Room(48, 40, 5, "concrete", clutter=0.03)
STORE = ac.Room(60, 50, 11, "concrete", clutter=0.06)
VAULT = ac.Room(30, 30, 11, "concrete", clutter=0.015)
GREEN = ac.Room(40, 40, 11, "concrete", floor="carpet", clutter=0.12)
PANELLED = ac.Room(14, 12, 5, "wood", clutter=0.06)
PASSAGE = ac.Room(18, 3, 2.6, "plaster", floor="carpet", ceiling="plaster", clutter=0.10)
CAMP = ac.Room(40, 25, 5, "concrete", clutter=0.16)


def buzz(t, a=1.0):
    """A tube's ballast: twice the mains, and the edge on it."""
    return a * hum(t, 120, [(1, 1), (2, .5), (3, .28), (5, .16), (7, .1), (11, .06), (17, .03)]) * slow(t, .13, .2)


def aquila(t, d):
    return .10 * buzz(t) + .05 * buzz(t * 1.0007) + .5 * band(noise(d), 40, 190) * slow(t, .05, .4) + .16 * band(noise(d), 190, 900) * slow(t, .083, .5, 1)


def gild(t, d):
    return .6 * band(noise(d), 30, 140) * slow(t, .04, .5) + .2 * band(noise(d), 140, 700) * slow(t, .07, .6, 2) + .035 * hum(t, 60, [(1, 1), (2, 1.4), (4, .3)]) + .006 * np.sin(2 * np.pi * 7900 * t) * slow(t, .3, .5)


def gothic(t, d):
    low = sum(a * np.sin(2 * np.pi * f * t + 3 * np.sin(2 * np.pi * r * t)) * slow(t, r, .7, p) for f, a, r, p in ((41.2, 1, .031, 0), (61.9, .6, .043, 2), (82.6, .3, .057, 4), (123.4, .12, .071, 1)))
    return .5 * low + .35 * band(noise(d), 40, 260) * slow(t, .06, .6)


def fabled(t, d):
    tick = np.zeros(len(t))
    for i in range(int(d)):
        for at, a in ((i + .1, 1), (i + .6, .6)):
            k, n = int(at * SR), int(.02 * SR)
            if k + n < len(t): tick[k:k + n] += a * band(rng.standard_normal(n), 900, 5200) * np.exp(-np.arange(n) / (.0022 * SR))
    return .05 * buzz(t) * (band(noise(d), 0, 6) * 12 > -1.6) + .3 * band(noise(d), 50, 300) * slow(t, .05, .4) + .05 * tick


def garden(t, d):
    leaves = band(noise(d), 900, 7000) * np.clip(slow(t, .071, .9) * slow(t, .19, .6, 1), .04, 1)
    bugs = sum(a * np.sin(2 * np.pi * f * t) * (np.sin(2 * np.pi * r * t) > .2) * np.clip(np.sin(2 * np.pi * g * t + p), 0, 1) for f, a, r, g, p in ((4300, .05, 31, .21, 0), (5150, .035, 43, .13, 2), (3600, .02, 24, .3, 4)))
    return .35 * leaves + bugs * .5 + .25 * band(noise(d), 60, 260)


def corridors(t, d):
    flick = np.repeat((rng.random(int(d * 14) + 1) > .06).astype(float), SR // 14 + 1)[:len(t)]
    return .16 * buzz(t) * flick + .10 * band(noise(d), 200, 1500) + .22 * band(noise(d), 60, 200)


def camp(t, d):
    beat = 25.0                                                        # (a small engine at 1500 a minute, one cylinder)
    wob = beat * (1 + .004 * np.sin(2 * np.pi * .4 * t))
    ph = np.cumsum(wob) / SR
    motor = sum(a * np.sin(2 * np.pi * k * ph + k) for k, a in ((1, .5), (2, 1), (3, .5), (4, .55), (6, .25), (8, .12))) + .5 * band(noise(d), 200, 1800) * np.clip(np.sin(2 * np.pi * ph), 0, 1) ** 3
    motor = ac.through_wall(motor, 60)
    stove = band(noise(d), 300, 2600) * slow(t, .5, .3) * .10
    talk = sum(voice(d, f0, 900 + i) * a for i, (f0, a) in enumerate(((108, .5), (196, .4), (134, .35))))
    return .55 * motor / np.max(np.abs(motor)) + stove + .30 * ac.air_absorb(talk, 18)


def voice(d, f0, seed):
    """Somebody talking too far off to catch a word of it: a buzz through three moving formants, in syllables and pauses."""
    r = np.random.default_rng(seed)
    n = int(d * SR)
    out, pitch, at = np.zeros(n), np.zeros(n), 0
    amp = np.zeros(n)
    form = np.zeros((3, n))
    vowels = [(730, 1090, 2440), (530, 1840, 2480), (390, 1990, 2550), (570, 840, 2410), (440, 1020, 2240), (640, 1190, 2390)]
    while at < n:
        k = int(r.uniform(.11, .27) * SR)
        k = min(k, n - at)
        rest = r.random() < .16
        v = vowels[r.integers(6)]
        w = np.sin(np.pi * np.arange(k) / max(k, 1)) ** .7
        amp[at:at + k] = 0 if rest else w * r.uniform(.4, 1)
        pitch[at:at + k] = f0 * r.uniform(.88, 1.2) * np.linspace(1.03, .96, k)
        for q in range(3): form[q, at:at + k] = v[q]
        at += k
        if rest: at += int(r.uniform(.2, 1.3) * SR)
    pitch[pitch == 0] = f0
    sm = np.ones(900) / 900
    pitch = np.convolve(pitch, sm, "same")
    ph = 2 * np.pi * np.cumsum(pitch) / SR
    for q in range(3): form[q] = np.convolve(np.where(form[q] == 0, 600, form[q]), sm, "same")
    for k in range(1, 26):
        f = k * pitch
        g = sum(a / (1 + ((f - form[q]) / bw) ** 2) for q, (a, bw) in enumerate(((1, 90), (.55, 110), (.25, 160))))
        out += g / k ** .4 * np.sin(k * ph)
    return out * amp


def ring(x, where, wet, sec, k=0, src=(5, 4, 1), mic=(8, 6, 1.6)):
    m = tuple(min(a, b * .8) for a, b in zip(mic, (where.w, where.d, where.h)))
    s = tuple(min(a, b * .3) for a, b in zip(src, (where.w, where.d, where.h)))
    return ac.apply(x, ac.impulse_response(where, s, m, 40 + k), wet)[:int(sec * SR)]


def click(sec, lo, hi, decay):
    q = tt(sec)
    return band(noise(sec), lo, hi) * np.exp(-q / decay)


def stick(sec, base, spread, lo, hi, k):
    """Something that sticks and slips: a nail in wood, a rafter, a hinge."""
    q = tt(sec)
    f = base + spread * np.sin(2 * np.pi * (.7 + .2 * k) * q + k) + spread * .4 * band(noise(sec), 0, 9) * 30
    return band(((np.cumsum(np.abs(f)) / SR) % 1 < .22) * noise(sec), lo, hi) * np.sin(np.pi * q / sec) ** .8


def modes(sec, parts):
    q = tt(sec)
    return sum(a * np.sin(2 * np.pi * f * q + f) * np.exp(-q / dc) for f, a, dc in parts)


def place(n, items):
    out = np.zeros(int(n * SR))
    for at, x in items:
        i = int(at * SR)
        m = min(len(x), len(out) - i)
        if m > 0: out[i:i + m] += x[:m]
    return out


BOX = [(0, 76), (1, 83), (2, 80), (3.5, 78), (4.5, 76), (6, 71), (8, 76), (9, 83), (10, 80), (11.5, 78)]     # (a tune that stops before it's done)


def one_shots():
    for k in range(4):                                                  # a nail coming out
        d = .45 + .12 * k
        x = stick(d, 120 + 30 * k, 60, 500, 5200, k) + .5 * place(d, [(.0, click(.12, 90, 700, .02))])
        save(f"crate_pry{k + 1}", ring(x, GARAGE, .22, d + .9, k), .6)
    for k in range(2):                                                  # the lid
        x = place(1.1, [(0, click(.3, 200, 5000, .02)), (.05, stick(.4, 200, 80, 400, 4000, k)), (.5, click(.4, 60, 1800, .05) * 1.4 + modes(.4, [(172, .2, .06), (263, .15, .05)])), (.68 + .05 * k, click(.2, 80, 2400, .03) * .6)])
        save(f"crate_open{k + 1}", ring(x, GARAGE, .3, 2.2, k), .8)
    for k in range(3):                                                  # straw
        x = place(.8, [(rng.uniform(0, .7), click(.05, 1800, 9500, .008) * rng.uniform(.2, 1)) for _ in range(46)])
        save(f"crate_straw{k + 1}", x + .15 * band(noise(.8), 1500, 7000) * np.sin(np.pi * tt(.8) / .8), .4)
    for k in range(2):                                                  # glass, small
        x = place(.7, [(rng.uniform(0, .3), modes(.4, [(rng.uniform(2400, 7800), .5, rng.uniform(.01, .06)) for _ in range(3)])) for _ in range(9)])
        save(f"crate_glass{k + 1}", ring(x, GARAGE, .2, 1.2, k), .5)
    for k in range(2):                                                  # tin robots, knocked together
        x = place(.7, [(rng.uniform(0, .5), modes(.3, [(rng.uniform(700, 3400), .5, rng.uniform(.01, .035)) for _ in range(5)])) for _ in range(12)])
        save(f"crate_robot{k + 1}", ring(x, GARAGE, .2, 1.2, k), .5)
    for k in range(3):                                                  # a ballast going: ticks, and the tube stuttering
        t = tt(1.6)
        on = np.repeat((rng.random(48) > .55).astype(float), len(t) // 48 + 1)[:len(t)]
        x = .25 * buzz(t) * on + place(1.6, [(rng.uniform(0, 1.4), click(.03, 1500, 8000, .002) * rng.uniform(.4, 1)) for _ in range(13)])
        save(f"flicker{k + 1}", ring(x, GARAGE, .3, 2.4, k), .5)
    for k, f0 in enumerate((2100, 2750, 3300)):                         # birds there aren't: each says one thing, and says it again exactly
        n = .13
        q = tt(n)
        notes = [(1, 1.18), (1.32, 1.05), (.86, .86), (1.18, 1.5)][:3 + k % 2]
        one = place(.8, [(i * .17, np.sin(2 * np.pi * np.cumsum(f0 * np.linspace(a, b, len(q)) * (1 + .02 * np.sin(2 * np.pi * 38 * q))) / SR) * np.sin(np.pi * q / n) ** 1.5) for i, (a, b) in enumerate(notes)])
        save(f"bird{k + 1}", ring(place(3.2, [(0, one), (.95, one), (1.9, one)]), GREEN, .45, 4.2, k), .35)
    for k in range(3):                                                  # a gust through leaves
        q = tt(3.5)
        save(f"leaves{k + 1}", band(noise(3.5), 700 + 200 * k, 7500) * np.sin(np.pi * q / 3.5) ** 2 * slow(q, 1.1 + .3 * k, .5), .3)
    beep = place(7, [(i * 1.15, np.sin(2 * np.pi * 1180 * tt(.55)) + .3 * np.sin(2 * np.pi * 3540 * tt(.55))) for i in range(5)])
    save("reversing", ring(ac.air_absorb(beep, 110), STORE, 1.0, 8.5), .2)                              # a lorry backing up, a long way off
    for k in range(3):
        save(f"rafter{k + 1}", ring(stick(1.4, 46 + 9 * k, 22, 140, 1500, k), STORE, .55, 3.2, k), .45)
        save(f"board{k + 1}", ring(stick(.9, 70 + 16 * k, 30, 180, 1900, k), PANELLED, .3, 1.9, k), .4)
        t = tt(.12)
        plop = np.sin(2 * np.pi * np.cumsum(620 + 200 * k + 5200 * t) / SR) * np.exp(-t / .018) + .4 * click(.12, 1500, 8000, .004)
        save(f"puddle{k + 1}", ring(plop, GARAGE, .6, 2.0, k), .45)                                     # a drip into a puddle
        save(f"vault_drip{k + 1}", ring(plop, VAULT, .85, 4.5, k), .4)
        sp = place(.5, [(0, click(.3, 250, 5000, .05)), (.03, click(.3, 1500, 9000, .07) * .6)] + [(rng.uniform(.05, .3), np.sin(2 * np.pi * np.cumsum(rng.uniform(500, 1500) + 5000 * t) / SR) * np.exp(-t / .012) * .35) for _ in range(6)])
        save(f"splash{k + 1}", ring(sp, GARAGE, .35, 1.6, k), .45)
        s = click(.12, 80, 1400, .012) + .3 * click(.12, 1400, 5000, .006)
        save(f"close{k + 1}", ring(s, PASSAGE, .9, .5, k), .5)                                          # what a passage gives you back of a step
        save(f"wide{k + 1}", ring(s, GARAGE, 1, 1.8, k)[int(.02 * SR):], .35)                           # and what a garage does
    q = tt(14)
    box = place(14, [(b, modes(1.6, [(440 * 2 ** ((m - 69) / 12) * (1 + .003 * np.sin(b * 9)), 1, .5), (440 * 2 ** ((m - 69) / 12) * 6.27, .12, .07)])) for b, m in BOX])
    save("music_box", ring(ac.air_absorb(box, 60), PANELLED, .9, 15), .2)
    for k in range(2):                                                  # a door, a long way down the passage
        x = place(1.2, [(0, stick(.5, 230, 90, 300, 2500, k)), (.6, click(.4, 50, 900, .05) * 1.5), (.62, click(.1, 900, 4000, .006) * .5)])
        save(f"far_door{k + 1}", ring(ac.air_absorb(ac.through_wall(x, 40), 30), PASSAGE, .7, 1.8, k), .35)
        w = ac.air_absorb(band(voice(3.2, (112, 188)[k], 70 + k), 90, 2600), 6)
        save(f"murmur{k + 1}", ring(w, CAMP, .45, 4, k), .3)
    q = tt(6)
    dial = band(noise(6), 500, 3400) * slow(q, .9, .6) * .4 + band(voice(6, 128, 5), 450, 2600) * (np.sin(2 * np.pi * .23 * q) > -.3) + .06 * np.sin(2 * np.pi * np.cumsum(900 + 500 * np.sin(2 * np.pi * .11 * q)) / SR)
    save("radio", ring(dial, CAMP, .25, 6.6), .3)
    q = tt(8)
    tap = band(noise(8), 900, 8000) * .35 + band(noise(8), 250, 900) * .5 * slow(q, 5.1, .3) + place(8, [(rng.uniform(0, 7.8), np.sin(2 * np.pi * np.cumsum(rng.uniform(500, 1900) + 3000 * tt(.06)) / SR) * np.exp(-tt(.06) / .01) * .35) for _ in range(150)])
    save("tap", ring(tap, PASSAGE, .4, 8), .3)


LOOPS = {"aquila": (aquila, 26, .34, GARAGE, .5), "gild": (gild, 28, .34, STORE, .55), "gothic": (gothic, 32, .40, VAULT, .6), "fabled": (fabled, 24, .26, PANELLED, .35),
         "garden": (garden, 28, .28, GREEN, .35), "corridors": (corridors, 20, .30, PASSAGE, .35), "camp": (camp, 30, .34, CAMP, .4)}
# event: (files, how far it's heard, subtitle)
ONES = {"crate_pry": (4, 20, "A nail comes out of a crate"), "crate_open": (2, 26, "A crate's lid comes off"), "crate_straw": (3, 10, "Straw rustles"), "crate_glass": (2, 14, "Broken glass"),
        "crate_robot": (2, 14, "Tin rattles"), "flicker": (3, 24, "Lights stutter"), "bird": (3, 32, "A bird sings"), "leaves": (3, 24, "Leaves stir"), "reversing": (0, 32, "Something reverses, far off"),
        "rafter": (3, 32, "A rafter creaks"), "board": (3, 24, "Old wood creaks"), "puddle": (3, 24, "Water drips into a puddle"), "vault_drip": (3, 32, "Water drips"), "splash": (3, 16, "Footsteps in water"),
        "close": (3, 16, None), "wide": (3, 16, None), "music_box": (0, 32, "A music box, somewhere"), "far_door": (2, 32, "A door, far off"), "murmur": (2, 14, "Someone's talking"),
        "radio": (0, 12, "A radio"), "tap": (0, 14, "A tap runs")}


def register():
    p = "src/main/resources/assets/backrooms/sounds.json"
    d = json.load(open(p))
    for n in LOOPS: d["ambient.backrooms.lot." + n] = {"sounds": [{"name": f"backrooms:lot/{n}_loop", "stream": True}]}
    lp = "src/main/resources/assets/backrooms/lang/en_us.json"
    lang = json.load(open(lp))
    for n, (k, far, sub) in ONES.items():
        e = {"sounds": [{"name": f"backrooms:lot/{n}{i + 1 if k else ''}", "attenuation_distance": far} for i in range(max(k, 1))]}
        if sub:
            e = {"subtitle": "subtitles.backrooms.lot." + n, **e}
            lang["subtitles.backrooms.lot." + n] = sub
        d["ambient.backrooms.lot." + n] = e
    open(p, "w").write(json.dumps(d, indent=1, ensure_ascii=False))
    open(lp, "w").write(json.dumps(lang, indent=1, ensure_ascii=False))


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for n, (f, sec, peak, where, wet) in LOOPS.items(): st.loop(n + "_loop", f, sec, peak, where, wet)
    one_shots()
    register()
    print("written to", OUT)
