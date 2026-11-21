#!/usr/bin/env python3
"""Momo's den's own ambience (all original). Close, airless and wrong.

  den_loop          24 s seamless loop: a small, dead, muffled room; something large breathing
                    slowly (four breaths a loop); a fly drifting about the hoard; the den's one
                    lamp buzzing faintly
  den_rustle1-4     something shifting in the hoard: cloth and paper, small things clinking,
                    once a toy's squeak
  den_drip1-3       drips: onto a steel shelf, into a puddle, onto something soft
  den_creak1-3      the steel shelving creaking, a pipe ticking as it cools
  den_musicbox1-3   a few notes of a music box somewhere in the hoard, out of tune, winding
                    down and sagging on the last note
  den_hum1-2        a faint hummed lullaby, off-key and wavering
  den_breath1-2     a slow breath, close behind you

Needs NumPy and ffmpeg (libvorbis). Output: src/main/resources/assets/backrooms/sounds/ambience/

    PYTHONPATH=tools python3 tools/make_den_sounds.py
"""
import json

import numpy as np

import make_momo_sounds as snd
from make_ambience import brown, seamless, lfo

snd.OUT = "src/main/resources/assets/backrooms/sounds/ambience"
SR = snd.SR
rng = np.random.default_rng(6606)
t_axis, noise, band, drive, reverb, place, env_ad, save, formants, vowel_track, pulse_train = (
    snd.t_axis, snd.noise, snd.band, snd.drive, snd.reverb, snd.place, snd.env_ad, snd.save, snd.formants, snd.vowel_track, snd.pulse_train)


def small_room(x, wet=0.25):
    """A small room stuffed with things: short, dead, dull."""
    return reverb(band(x, 30, 6000), 0.45, wet, 2400)


def breath_cycle(t, period, depth=1.0):
    """Slow, heavy breathing: an in-breath (higher, airy) then a longer out-breath (lower)."""
    ph = (t % period) / period
    inh = np.clip(np.sin(np.pi * np.clip(ph / 0.38, 0, 1)), 0, 1) * (ph < 0.38)
    exh = np.clip(np.sin(np.pi * np.clip((ph - 0.42) / 0.5, 0, 1)), 0, 1) * (ph >= 0.42) * (ph < 0.92)
    n = noise(len(t) / SR)
    a = formants(n, vowel_track(["o", "u", "o"], len(t) / SR, bws=(180, 240, 300), gains=(1, 0.6, 0.3))) * inh * 0.9
    b = formants(n[::-1].copy(), vowel_track(["u", "o", "u"], len(t) / SR, bws=(160, 220, 280), gains=(1, 0.5, 0.2))) * exh * 0.7
    return band(a + b, 90, 2600) * depth


def den_loop():
    dur = 24 + 3
    t = t_axis(dur)
    room = band(brown(dur), 20, 220) * 0.4                                    # close and airless
    breath = breath_cycle(t, 6.0) * 0.32 * (0.85 + 0.15 * lfo(t, 1 / 24))      # four slow breaths a loop
    # a fly: a buzz drifting nearer and further, settling now and then
    f = 205 * (1 + 0.04 * np.sin(2 * np.pi * 2.7 * t) + 0.02 * np.sin(2 * np.pi * 7.1 * t))
    ph = 2 * np.pi * np.cumsum(f) / SR
    fly = (np.sin(ph) + 0.6 * np.sin(2 * ph) + 0.3 * np.sign(np.sin(ph))) * 0.012
    fly *= (0.3 + 0.7 * lfo(t, 1 / 8, 0.7) ** 2) * (lfo(t, 1 / 12, 2.0) > 0.25)
    hum = (np.sin(2 * np.pi * 60 * t) + 0.4 * np.sin(2 * np.pi * 120 * t) + 0.15 * np.sin(2 * np.pi * 180 * t)) * 0.006
    x = room + small_room(breath + band(fly, 150, 3000), 0.3)[:len(t)] + hum
    save("den_loop", seamless(x, 24, 3), peak=0.4, quality=5)


def crinkle(d, density, lo, hi):
    n = int(d * SR)
    x = np.zeros(n)
    for _ in range(int(d * density)):
        i = rng.integers(0, max(1, n - 400))
        L = rng.integers(40, 400)
        x[i:i + L] += rng.standard_normal(L) * np.exp(-np.arange(L) / (L / 3)) * rng.uniform(0.3, 1)
    return band(x, lo, hi)


def tink(f0, d=0.5, decay=14):
    tt = t_axis(d)
    return sum(np.sin(2 * np.pi * f0 * m * tt) * g for m, g in ((1, 1), (2.76, 0.4), (5.4, 0.15))) * np.exp(-tt * decay)


def rustle(v):
    d = 1.6 + rng.uniform(0, 0.8)
    env = np.sin(np.pi * np.clip(t_axis(d) / d, 0, 1)) ** 0.7
    x = crinkle(d, 260, 900, 7000) * env * 0.6 + band(noise(d), 200, 1800) * 0.08 * env
    parts = [(0, x)]
    for _ in range(2 + v):
        parts.append((rng.uniform(0.2, d - 0.3), tink(rng.uniform(1800, 4200)) * rng.uniform(0.2, 0.5)))
    if v == 3:                                                               # a toy's squeak
        tt = t_axis(0.25)
        f = np.interp(tt, [0, 0.08, 0.25], [900, 1300, 1000])
        parts.append((d * 0.55, np.sin(2 * np.pi * np.cumsum(f) / SR) * np.sin(np.pi * tt / 0.25) * 0.35))
    save(f"den_rustle{v + 1}", small_room(place(d + 0.4, parts)), peak=0.6)


def drip(v):
    tt = t_axis(0.5)
    f0 = [1400, 900, 600][v]
    plink = np.sin(2 * np.pi * np.cumsum(np.interp(tt, [0, 0.05], [f0 * 1.6, f0])) / SR) * np.exp(-tt * [30, 22, 45][v])
    if v == 0: plink += tink(2600, 0.5, 18) * 0.5                            # onto a steel shelf
    splash = band(noise(0.5), 1500, 6000) * np.exp(-tt * 60) * (0.3 if v == 1 else 0.1)
    save(f"den_drip{v + 1}", small_room(plink + splash, 0.35), peak=0.5)


def creak(v):
    d = [1.4, 1.1, 0.6][v]
    tt = t_axis(d)
    if v < 2:                                                                # steel shelving straining
        f = np.interp(tt, [0, d], [rng.uniform(180, 260), rng.uniform(140, 200)]) * (1 + 0.05 * band(noise(d), 1, 25))
        x = np.sign(np.sin(2 * np.pi * np.cumsum(f) / SR)) * 0.3 + np.sin(2 * np.pi * np.cumsum(f * 3.1) / SR) * 0.2
        x = band(x, 200, 4000) * np.sin(np.pi * tt / d) ** 1.5
    else:                                                                    # a pipe ticking as it cools
        x = place(d, [(0.0, tink(3100, 0.3, 40)), (0.21, tink(2900, 0.3, 40) * 0.6), (0.38, tink(3300, 0.2, 50) * 0.3)])
    save(f"den_creak{v + 1}", small_room(x, 0.3), peak=0.45)


SCALE = [523.25, 587.33, 659.25, 783.99, 880.0, 1046.5]                    # a pentatonic music box


def musicbox(v):
    tune = [[0, 2, 4, 2, 3, 1, 0], [4, 3, 2, 0, 1, 2, 5, 4], [2, 2, 4, 5, 4, 2, 1]][v]
    detune = rng.uniform(-0.035, 0.035, len(tune))                          # out of tune
    parts, at, gap = [], 0.0, 0.42
    for i, k in enumerate(tune):
        f = SCALE[k] * (1 + detune[i])
        if i == len(tune) - 1: f *= 0.94                                    # the last note sags
        d = 1.6
        tt = t_axis(d)
        sag = 1 - (0.03 * tt if i == len(tune) - 1 else 0)
        tone = sum(np.sin(2 * np.pi * f * m * sag * tt) * g * np.exp(-tt * dk) for m, g, dk in ((1, 1, 3), (3.01, 0.35, 6), (5.3, 0.12, 9)))
        parts.append((at, tone * (0.8 if i % 2 else 1)))
        at += gap
        gap *= 1.09                                                         # winding down
    x = place(at + 1.8, parts)
    save(f"den_musicbox{v + 1}", reverb(band(x, 300, 7000), 0.7, 0.35, 5000), peak=0.35)


def hum(v):
    notes = [[392, 440, 392, 349, 330], [330, 392, 370, 330, 294, 330]][v]
    parts, at = [], 0.0
    for i, f0 in enumerate(notes):
        d = rng.uniform(0.6, 1.0)
        tt = t_axis(d)
        f = f0 * (1 + rng.uniform(-0.03, 0.02)) * (1 + 0.012 * np.sin(2 * np.pi * 5.2 * tt)) * np.interp(tt, [0, d], [1, 0.985])
        voice = formants(pulse_train(f) + 0.08 * noise(d), vowel_track(["u", "u", "o"], d, bws=(80, 120, 170), gains=(1, 0.35, 0.12)))
        voice *= np.sin(np.pi * np.clip(tt / d, 0, 1)) ** 0.6
        parts.append((at, voice))
        at += d * 0.92
    x = place(at + 1.5, parts)
    save(f"den_hum{v + 1}", reverb(band(x, 150, 2500), 1.2, 0.5, 1800), peak=0.3)


def breath(v):
    d = 2.6
    tt = t_axis(d)
    x = breath_cycle(tt, d) * (1.2 if v == 0 else 0.9)
    x += band(noise(d), 60, 300) * 0.1 * np.sin(np.pi * tt / d)
    save(f"den_breath{v + 1}", reverb(x, 0.3, 0.15, 3000), peak=0.6)


if __name__ == "__main__":
    den_loop()
    for v in range(4): rustle(v)
    for v in range(3): drip(v); creak(v); musicbox(v)
    for v in range(2): hum(v); breath(v)
    R = "src/main/resources/assets/backrooms/"
    sj = json.load(open(R + "sounds.json"))
    def ev(name, files, vol, sub=None, stream=False):
        e = {"sounds": [dict({"name": f"backrooms:ambience/{f}", "volume": vol}, **({"stream": True} if stream else {})) for f in files]}
        if sub: e["subtitle"] = sub
        sj[name] = e
    ev("ambient.backrooms.den", ["den_loop"], 1.0, stream=True)
    ev("ambient.backrooms.den.rustle", [f"den_rustle{i}" for i in range(1, 5)], 0.6, "subtitles.backrooms.den.rustle")
    ev("ambient.backrooms.den.drip", [f"den_drip{i}" for i in range(1, 4)], 0.5, "subtitles.backrooms.den.drip")
    ev("ambient.backrooms.den.creak", [f"den_creak{i}" for i in range(1, 4)], 0.5, "subtitles.backrooms.den.creak")
    ev("ambient.backrooms.den.musicbox", [f"den_musicbox{i}" for i in range(1, 4)], 0.45, "subtitles.backrooms.den.musicbox")
    ev("ambient.backrooms.den.hum", ["den_hum1", "den_hum2"], 0.35, "subtitles.backrooms.den.hum")
    ev("ambient.backrooms.den.breath", ["den_breath1", "den_breath2"], 0.55, "subtitles.backrooms.den.breath")
    with open(R + "sounds.json", "w") as fh:
        fh.write(json.dumps(sj, indent=2) + "\n")
    lang = json.load(open(R + "lang/en_us.json"))
    lang.update({"subtitles.backrooms.den.rustle": "Something shifts in the hoard", "subtitles.backrooms.den.drip": "Dripping",
                 "subtitles.backrooms.den.creak": "Shelving creaks", "subtitles.backrooms.den.musicbox": "A music box plays",
                 "subtitles.backrooms.den.hum": "Someone hums", "subtitles.backrooms.den.breath": "Breathing, close"})
    with open(R + "lang/en_us.json", "w") as fh:
        fh.write(json.dumps(lang, indent=1, ensure_ascii=False))
