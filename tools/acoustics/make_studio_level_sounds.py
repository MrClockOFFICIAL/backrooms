#!/usr/bin/env python3
"""What the Studio's three levels and their rooms add to how it sounds. None of it has been heard by ear (there is no audio device here).

    rig_loop          up in the Rigging: a big dark space's air, and a far fan
    deep_loop         under everything on the bottom level: a low, uneven drone
    decks_loop        a wall of cassette decks, all running
    rig_creak1-3      steel, taking weight
    lamp1-2           a stage lamp's switch, and the clunk of its transformer
    shutter           a roller shutter going up
    shutter_stuck1-2  one that won't

    python3 tools/acoustics/make_studio_level_sounds.py   (from the repository root)"""
import json

import numpy as np

import make_studio_rooms as sr
from make_studio_rooms import SR, ac, band, hum, loop, noise, save, slow, tt

HIGH = ac.Room(40, 40, 12, "plaster", floor="wood", ceiling="plaster", clutter=0.06)
DOCK = ac.Room(36, 24, 8, "plaster", floor="plaster", ceiling="plaster", clutter=0.08)


def rig(t, d):
    return band(noise(d), 40, 420) * slow(t, 0.07, 0.5) * 0.8 + band(noise(d), 500, 1800) * slow(t, 0.043, 0.7, 1) * 0.10 + hum(t, 37.0, ((1, .10), (2, .05))) * slow(t, 0.21, 0.6)


def deep(t, d):
    return hum(t, 31.0, ((1, .5), (2, .22), (3, .08))) * slow(t, 0.05, 0.8) + hum(t, 32.7, ((1, .3),)) * slow(t, 0.083, 0.9, 2) + band(noise(d), 30, 160) * slow(t, 0.037, 0.6) * 0.7


def decks(t, d):
    x = band(noise(d), 1800, 9000) * 0.10 + band(noise(d), 120, 700) * 0.16
    for k in range(14):                                                        # each motor a little off from the next, and its reels ticking round
        f = 118 + sr.rng.uniform(-6, 6)
        x += np.sin(2 * np.pi * f * t + 0.6 * np.sin(2 * np.pi * sr.rng.uniform(.3, .8) * t)) * 0.03
        ph = np.mod(t * sr.rng.uniform(1.6, 2.4) + sr.rng.random(), 1)
        x += band(noise(d), 900, 4200) * np.exp(-ph * 60) * 0.07
    return x


def one_shots():
    for k in range(3):
        n = 1.3 + .4 * k
        q = tt(n)
        f = 130 + 60 * k + 70 * np.sin(2 * np.pi * (.6 + .2 * k) * q)
        slip = (np.mod(np.cumsum(f) / SR / 5, 1.0) < .3) * 1.0
        x = band(slip * noise(n), 180, 2600) * np.sin(np.pi * q / n) ** 2
        for m, a in ((412, .3), (733, .2), (1190, .12)):
            x += np.sin(2 * np.pi * (m + 21 * k) * q) * np.exp(-((q - n * .7) ** 2) / .02) * a * .3
        save(f"rig_creak{k + 1}", ac.apply(x, ac.impulse_response(HIGH, (9, 7, 6), (16, 14, 6), 30 + k), .6)[:int((n + 1.6) * SR)], .4)
    for k in range(2):
        n = .5
        q = tt(n)
        x = np.zeros(len(q))
        i = int(.012 * SR)
        x[i:] += (band(noise(n), 700, 7000) * np.exp(-q * 260))[:len(q) - i] * .7
        x[i:] += (np.sin(2 * np.pi * 96 * q) * np.exp(-q * 26) + np.sin(2 * np.pi * 214 * q) * np.exp(-q * 40) * .5)[:len(q) - i]
        save(f"lamp{k + 1}", ac.apply(x, ac.impulse_response(sr.BRIGHT, (5, 4, 1.4), (6, 5, 1.6), 40 + k), .25)[:int(.8 * SR)], .6)

    def slats(n, rate):
        q = tt(n)
        x = band(noise(n), 200, 1500) * .12
        at = .05
        while at < n - .08:
            i = int(at * SR)
            m = min(int(.07 * SR), len(q) - i)
            w = np.arange(m) / SR
            x[i:i + m] += (np.sin(2 * np.pi * sr.rng.uniform(300, 420) * w) * .5 + np.sin(2 * np.pi * sr.rng.uniform(900, 1300) * w) * .3 + band(noise(.07), 800, 6000)[:m] * .6) * np.exp(-w * 60) * sr.rng.uniform(.6, 1)
            at += 1 / rate(at / n) * sr.rng.uniform(.85, 1.15)
        return x

    x = slats(1.7, lambda u: 14 + 22 * np.sin(np.pi * min(1, u * 1.1)))
    i = int(1.58 * SR)
    w = np.arange(len(x) - i) / SR
    x[i:] += (np.sin(2 * np.pi * 74 * w) + band(noise(1.7), 100, 2600)[:len(w)] * .7) * np.exp(-w * 24) * 1.5
    save("shutter", ac.apply(x, ac.impulse_response(DOCK, (6, 5, 2), (9, 8, 1.6), 50), .4)[:int(2.9 * SR)], .75)
    for k in range(2):
        x = slats(.42 + .1 * k, lambda u: 26) * (1 - tt(.42 + .1 * k) / (.42 + .1 * k)) ** .6
        save(f"shutter_stuck{k + 1}", ac.apply(x, ac.impulse_response(DOCK, (6, 5, 1), (8, 7, 1.6), 55 + k), .35)[:int(1.4 * SR)], .6)


def register():
    p = "src/main/resources/assets/backrooms/sounds.json"
    d = json.load(open(p))
    st = lambda n, far=None: dict({"name": "backrooms:studio/" + n}, **({"attenuation_distance": far} if far else {"stream": True}))
    for n in ("rig", "deep", "decks"):
        d["ambient.backrooms.studio." + n] = {"sounds": [st(n + "_loop")]}
    d["ambient.backrooms.studio.rig_creak"] = {"subtitle": "subtitles.backrooms.studio.rig_creak", "sounds": [st(f"rig_creak{k}", 24) for k in (1, 2, 3)]}
    d["block.backrooms.studio_lamp"] = {"subtitle": "subtitles.backrooms.studio.lamp", "sounds": [st(f"lamp{k}", 16) for k in (1, 2)]}
    d["block.backrooms.studio_shutter"] = {"subtitle": "subtitles.backrooms.studio.shutter", "sounds": [st("shutter", 32)]}
    d["block.backrooms.studio_shutter_stuck"] = {"subtitle": "subtitles.backrooms.studio.shutter_stuck", "sounds": [st(f"shutter_stuck{k}", 20) for k in (1, 2)]}
    open(p, "w").write(json.dumps(d, indent=1, ensure_ascii=False))
    p = "src/main/resources/assets/backrooms/lang/en_us.json"
    d = json.load(open(p))
    for k, v in (("rig_creak", "Steel creaks"), ("lamp", "A stage lamp clunks"), ("shutter", "A shutter rolls up"), ("shutter_stuck", "A shutter rattles")):
        d["subtitles.backrooms.studio." + k] = v
    open(p, "w").write(json.dumps(d, indent=1, ensure_ascii=False))


if __name__ == "__main__":
    loop("rig_loop", rig, 22, .34, HIGH, .5)
    loop("deep_loop", deep, 24, .34)
    loop("decks_loop", decks, 14, .30, sr.TAPE, .3)
    one_shots()
    register()
    print("written to", sr.OUT)
