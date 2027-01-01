#!/usr/bin/env python3
"""The Fisher Mill's machines with the power on (all original): starting up, going, winding down.

    cd tools; run from the repository root: PYTHONPATH=tools python3 tools/make_mill13_sounds.py
"""
import json
import numpy as np
import make_momo_sounds as snd

snd.OUT = "src/main/resources/assets/backrooms/sounds/ambience"
SR = snd.SR
rng = np.random.default_rng(1303)
t_axis, noise, band, reverb, save = snd.t_axis, snd.noise, snd.band, snd.reverb, snd.save


def works(d, speed, k):
    """Rollers rumbling, a belt slapping round, gears, and flour hissing through; speed: 0..1 over the clip."""
    t = t_axis(d); ph = np.cumsum(np.interp(t, np.linspace(0, d, len(speed)), speed)) / SR; v = np.interp(t, np.linspace(0, d, len(speed)), speed)
    hum = sum(np.sin(2 * np.pi * ph * f) / (i + 1) for i, f in enumerate((29 + k, 58 + 2 * k, 87, 146 + 3 * k)))
    slap = (np.diff(np.floor(ph * (3.1 + .2 * k)), prepend=0) > 0).astype(float); teeth = (np.diff(np.floor(ph * (23 + k)), prepend=0) > 0).astype(float)
    x = hum * .3 + band(slap, 90, 900) * 9 + band(teeth, 500, 2400) * 2.2 + band(noise(d), 40, 220) * .5 + band(noise(d), 1500, 5000) * .05
    return reverb(x * v ** .7, 1.6, .35, 2600)[:len(t)]


def fade(x, a=.35, b=.5):
    n = len(x); e = np.ones(n); i, j = int(a * SR), int(b * SR); e[:i] = np.linspace(0, 1, i); e[-j:] = np.linspace(1, 0, j); return x * e


for i in range(3): save(f"mill_running{i + 1}", fade(works(3.2, [1, 1], i)), peak=.6, quality=4)
save("mill_start", fade(works(6, [0, .1, .3, .6, .9, 1, 1], 0), .02, 1.5), peak=.85, quality=4)
save("mill_stop", fade(works(5, [1, .8, .5, .3, .15, .05, 0], 0), .02, 1), peak=.8, quality=4)


def brass(d, at, base):
    """A little brass disc on concrete: it strikes, bounces, and rolls round to rest."""
    t = t_axis(d); x = np.zeros(len(t))
    for a, g in at:
        u = np.clip(t - a, 0, None); on = t >= a
        for k, (m, q) in enumerate(((1, 1), (2.32, .7), (3.87, .45), (5.31, .3))): x += on * g * q * np.sin(2 * np.pi * base * m * u) * np.exp(-u * (9 + 5 * k))
        x += on * g * band(noise(d), 1500, 7000) * np.exp(-u * 160) * .8
    return reverb(x * .5, 1.4, .3, 5000)[:len(t)]


for i, (at, f) in enumerate(((((.0, 1), (.21, .6), (.36, .4), (.47, .28), (.55, .2), (.61, .15), (.66, .1)), 1480), (((.0, 1), (.28, .5), (.45, .35), (.56, .22), (.63, .16)), 1590))): save(f"mill_tag{i + 1}", brass(1.8, at, f), peak=.6, quality=4)
t = t_axis(5); go = np.interp(t, [0, .25, 3.6, 3.9, 5], [0, 1, 1, 0, 0]); thud = np.exp(-np.clip(t - 3.75, 0, None) * 7) * (t >= 3.75)
wall = band(noise(5), 60, 700) * go * (.6 + .4 * np.sin(2 * np.pi * 7 * t) ** 2) + band(noise(5), 1200, 4200) * go * .12 + (np.sin(2 * np.pi * 41 * t) * 1.1 + band(noise(5), 40, 300)) * thud
save("mill_wall", reverb(wall, 2.4, .4, 2600)[:len(t)], peak=.85, quality=4)
# the whistle: three notes a little out with each other, breath under them, pushed up to pitch and sagging as the air goes
t = t_axis(4.2); e = np.interp(t, [0, .12, .4, 2.5, 3.2, 4.2], [0, .7, 1, .9, 0, 0]); bend = np.interp(t, [0, .25, 2.3, 3.2], [.86, 1, 1, .9]); x = np.zeros(len(t))
for f, g in ((311, 1), (392, .8), (466, .7)):
    ph = 2 * np.pi * np.cumsum(f * bend * (1 + .004 * np.sin(2 * np.pi * 5.3 * t + f))) / SR; x += g * (np.sin(ph) + .35 * np.sin(2 * ph) + .16 * np.sin(3 * ph))
save("mill_whistle", reverb((x * .4 + band(noise(4.2), 700, 5200) * .35) * e, 2.8, .45, 4200)[:len(t)], peak=.92, quality=5)
for i in range(3):                                                             # one stroke of the giant generators: a chuff, the rods going over, the iron's hum under it
    t = t_axis(1.35); e = np.interp(t, [0, .05, .3, .8, 1.35], [0, 1, .45, .12, 0]); clank = np.exp(-np.clip(t - .42 - .02 * i, 0, None) * 16) * (t >= .42 + .02 * i)
    x = band(noise(1.35), 60, 900) * e * 1.6 + band(noise(1.35), 900, 3800) * e ** 2 * .5 + np.sin(2 * np.pi * (34 + i) * t) * np.interp(t, [0, .2, 1.1, 1.35], [0, .8, .6, 0]) + (np.sin(2 * np.pi * 212 * t) + .6 * np.sin(2 * np.pi * 530 * t)) * clank * .35
    save(f"mill_engine{i + 1}", fade(reverb(x, 2, .4, 2400)[:len(t)], .01, .2), peak=.85, quality=4)
p = "src/main/resources/assets/backrooms/sounds.json"; d = json.load(open(p))
d["ambient.backrooms.mill.engine"] = {"sounds": [{"name": f"backrooms:ambience/mill_engine{i}", "attenuation_distance": 40} for i in (1, 2, 3)]}
d["ambient.backrooms.mill.tag"] = {"sounds": ["backrooms:ambience/mill_tag1", "backrooms:ambience/mill_tag2"]}; d["ambient.backrooms.mill.wall"] = {"sounds": ["backrooms:ambience/mill_wall"]}
d["item.backrooms.mill_whistle"] = {"sounds": [{"name": "backrooms:ambience/mill_whistle", "attenuation_distance": 48}]}
d["ambient.backrooms.mill.running"] = {"sounds": [f"backrooms:ambience/mill_running{i}" for i in (1, 2, 3)]}
d["ambient.backrooms.mill.start"] = {"sounds": ["backrooms:ambience/mill_start"]}; d["ambient.backrooms.mill.stop"] = {"sounds": ["backrooms:ambience/mill_stop"]}
open(p, "w").write(json.dumps(d, indent=1, ensure_ascii=False))
