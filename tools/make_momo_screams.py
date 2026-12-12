#!/usr/bin/env python3
"""More of Momo's voice (all original, synthesised from scratch).

  scream1-4         while she hunts you: long, rising, distorted shrieks, several voices at once
  attack_scream1-3  as she lunges: a short, sharp shriek
  stalk1-5          while she watches or follows you, quiet: ragged breathing, a clicking in her
                    throat, a wet rattle, a long creaking exhale

Needs NumPy and ffmpeg (libvorbis). Output: src/main/resources/assets/backrooms/sounds/momo/

    python3 tools/make_momo_screams.py
"""
import numpy as np

import make_momo_sounds as snd

SR = snd.SR
rng = np.random.default_rng(6660)
t_axis, noise, band, formants, saw, pulse_train, drive, crush, env_ad, reverb, place, save, vowel_track = (
    snd.t_axis, snd.noise, snd.band, snd.formants, snd.saw, snd.pulse_train, snd.drive, snd.crush, snd.env_ad,
    snd.reverb, snd.place, snd.save, snd.vowel_track)


def shriek(d, curve, vowels, voices=3, grit=0.5):
    """Several detuned, jittering voices sliding along curve, through vowel formants, ring-modulated and driven."""
    tt = t_axis(d)
    f0 = np.interp(tt, np.linspace(0, d, len(curve)), curve)
    jitter = 1 + 0.025 * np.sin(2 * np.pi * rng.uniform(5, 9) * tt) + 0.01 * np.cumsum(rng.standard_normal(len(tt))) / np.sqrt(len(tt)) * 30
    src = sum(saw(f0 * jitter * (1 + 0.013 * (k - voices // 2))) for k in range(voices)) + noise(d) * 0.6
    voice = formants(src, vowel_track(vowels, d, bws=(140, 180, 260), gains=(1.0, 0.9, 0.7)))
    ring = 1 + grit * np.sin(2 * np.pi * rng.uniform(55, 90) * tt)              # something wrong in it
    hiss = band(noise(d), 2500, 8000) * 0.35
    return drive(voice * ring * 2.2, 3.5) + hiss


def scream(v):
    d = [1.8, 2.3, 1.5, 2.0][v]
    tt = t_axis(d)
    curves = [[420, 980, 1150, 900, 760], [380, 700, 1250, 1100, 1300, 600], [600, 1400, 1000, 1200], [300, 820, 760, 1050, 500]]
    vowels = [["a", "ae", "i", "e"], ["o", "a", "ae", "i", "a"], ["ae", "i", "i"], ["u", "a", "ae", "a"]][v]
    x = shriek(d, curves[v], vowels, voices=3 + v % 2, grit=0.4 + 0.15 * v)
    env = np.interp(tt, [0, 0.06, d * 0.7, d], [0, 1, 0.85, 0])
    if v == 2:                                                                  # it breaks up into a stutter
        env *= 0.55 + 0.45 * (np.sin(2 * np.pi * 11 * tt) > -0.3)
    x = crush(x * env, 10, 2)
    snd.OUT = "src/main/resources/assets/backrooms/sounds/momo/classic"
    save(f"scream{v + 1}", reverb(band(x, 120, 9000), 1.6, 0.35, 5000), peak=0.95)


def attack_scream(v):
    d = 0.65
    tt = t_axis(d)
    x = shriek(d, [[700, 1500, 1100], [900, 1700, 800], [600, 1300, 1450]][v], [["ae", "i", "e"], ["a", "i", "a"], ["e", "i", "i"]][v], voices=4, grit=0.6)
    x *= np.interp(tt, [0, 0.015, 0.3, d], [0, 1, 0.7, 0])
    save(f"attack_scream{v + 1}", reverb(band(x, 200, 10000), 0.7, 0.25, 6000), peak=0.95)


def stalk(v):
    if v == 0:      # ragged breathing, in and out, a little too slow
        parts = []
        at = 0.0
        for k in range(3):
            for inhale in (True, False):
                d = rng.uniform(0.7, 1.1) if inhale else rng.uniform(0.9, 1.4)
                b = formants(noise(d), vowel_track(["u", "a"] if inhale else ["a", "o"], d)) * np.sin(np.pi * t_axis(d) / d) ** 1.5
                b += band(noise(d), 200, 600) * 0.3 * np.sin(np.pi * t_axis(d) / d) ** 2      # wet in the chest
                parts.append((at, b * (0.7 if inhale else 1.0)))
                at += d + rng.uniform(0.1, 0.4)
        x = place(at + 0.3, parts)
    elif v == 1:    # clicking in her throat
        d = 2.2
        tt = t_axis(d)
        rate = np.interp(tt, [0, d * 0.5, d], [14, 26, 9])
        clicks = band(pulse_train(rate), 700, 2600) * (np.sin(np.pi * tt / d) ** 0.6)
        x = clicks + formants(noise(d), vowel_track(["o", "o"], d)) * 0.25 * np.sin(np.pi * tt / d)
    elif v == 2:    # a wet, low rattle
        d = 2.6
        tt = t_axis(d)
        src = pulse_train(np.interp(tt, [0, d], [48, 38]) * (1 + 0.05 * np.sin(2 * np.pi * 7 * tt))) + noise(d) * 0.4
        x = formants(src, vowel_track(["o", "u", "o"], d)) * np.sin(np.pi * tt / d) ** 1.2
        x = drive(x * 2, 2.5)
    elif v == 3:    # a long creaking exhale, like something very old breathing out
        d = 3.0
        tt = t_axis(d)
        rate = np.interp(tt, [0, d], [32, 18])
        creak = band(pulse_train(rate), 300, 1400) * 0.6
        breath = formants(noise(d), vowel_track(["a", "u"], d))
        x = (creak + breath) * np.interp(tt, [0, 0.4, d], [0, 1, 0])
    else:           # a whispered hum, almost a word, cut short
        d = 1.6
        tt = t_axis(d)
        src = pulse_train(np.full(len(tt), 92.0) * (1 - 0.1 * tt / d)) * 0.4 + noise(d) * 0.7
        x = formants(src, vowel_track(["u", "o", "a"], d)) * np.interp(tt, [0, 0.2, 1.3, 1.35, d], [0, 1, 0.8, 0, 0])
    save(f"stalk{v + 1}", reverb(band(x, 60, 6000), 1.4, 0.35, 3500), peak=0.6)


if __name__ == "__main__":
    snd.OUT = "src/main/resources/assets/backrooms/sounds/momo/classic"
    for v in range(4):
        scream(v)
    for v in range(3):
        attack_scream(v)
    for v in range(5):
        stalk(v)
