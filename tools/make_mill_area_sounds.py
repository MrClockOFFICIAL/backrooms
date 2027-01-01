#!/usr/bin/env python3
"""The added areas' sounds (all original): cloth on sheet metal down the chute, and a voice with no words in it from a loudspeaker.

    PYTHONPATH=tools python3 tools/make_mill_area_sounds.py
"""
import json
import numpy as np
import make_momo_sounds as snd

snd.OUT = "src/main/resources/assets/backrooms/sounds/ambience"
SR, t_axis, noise, band, reverb, save = snd.SR, snd.t_axis, snd.noise, snd.band, snd.reverb, snd.save
rng = np.random.default_rng(1911)
for i in range(3):
    t = t_axis(.95); e = np.interp(t, [0, .06, .6, .95], [0, 1, .7, 0]); bang = sum(np.exp(-np.clip(t - a, 0, None) * 34) * (t >= a) * np.sin(2 * np.pi * f * t) for a, f in ((.08 + .05 * i, 96), (.42, 128 + 9 * i), (.71, 84)))
    save(f"mill_chute{i + 1}", reverb((band(noise(.95), 500, 3600) * .8 + band(noise(.95), 90, 420) * 1.2) * e + bang * .9 * e, 1.2, .3, 3000)[:len(t)] * np.interp(t, [0, .8, .95], [1, 1, 0]), peak=.85, quality=4)
for i in range(2):                                                                # syllables of buzz through two moving formants, squeezed into a horn, with the key's click and a squeal
    d = 3.4; t = t_axis(d); x = np.zeros(len(t)); a = .35
    while a < d - .7:
        n = rng.uniform(.11, .26); on = np.clip(np.minimum(t - a, a + n - t) / .03, 0, 1); f0 = rng.uniform(112, 148); ph = np.cumsum(f0 * (1 + .03 * np.sin(2 * np.pi * 4 * t))) / SR; buzz = 2 * (ph % 1) - 1; f1, f2 = rng.uniform(320, 760), rng.uniform(950, 2100)
        x += on * (band(buzz, f1 * .8, f1 * 1.25) * 1.3 + band(buzz, f2 * .85, f2 * 1.18) * .9); a += n + (rng.uniform(.02, .06) if rng.random() < .75 else rng.uniform(.18, .34))
    x = np.tanh(band(x / (np.abs(x).max() + 1e-9) * 3, 420, 3100)) + band(noise(d), 600, 3000) * .05 + np.sin(2 * np.pi * (2150 + 40 * i) * t) * np.interp(t, [0, .05, .3, .5, d - .45, d - .2, d], [0, .3, .12, 0, 0, .22, 0])
    for c in (.03, d - .3): x += np.exp(-np.clip(t - c, 0, None) * 220) * (t >= c) * band(noise(d), 300, 4000) * 2
    save(f"mill_speaker{i + 1}", reverb(x, 2.6, .45, 3000)[:len(t)] * np.interp(t, [0, d - .1, d], [1, 1, 0]), peak=.85, quality=4)
t = t_axis(20); x = sum(a * np.sin(2 * np.pi * f * t + 3 * np.sin(2 * np.pi * v * t)) for f, a, v in ((3950, .5, .21), (4410, .3, .13), (2870, .22, .3))) * np.interp(t, [0, .25, 6, 20], [0, 1, .5, 0])   # ears, after the dust room
save("mill_ringing", x * .4 + band(noise(20), 60, 240) * .12 * np.interp(t, [0, .3, 8, 20], [0, 1, .3, 0]), peak=.42, quality=4)
p = "src/main/resources/assets/backrooms/sounds.json"; s = json.load(open(p))
s["ambient.backrooms.mill.chute"] = {"sounds": [f"backrooms:ambience/mill_chute{i}" for i in (1, 2, 3)]}; s["ambient.backrooms.mill.speaker"] = {"sounds": [{"name": f"backrooms:ambience/mill_speaker{i}", "attenuation_distance": 40} for i in (1, 2)]}
s["ambient.backrooms.mill.ringing"] = {"sounds": ["backrooms:ambience/mill_ringing"]}; json.dump(s, open(p, "w"), indent=1)
