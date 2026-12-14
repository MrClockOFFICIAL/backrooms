#!/usr/bin/env python3
"""Synthesise the the Level 0 update sounds (all original; NONE of them has been heard by the author or by Claude: the sandbox has no audio device).

Abandoned Studio   studio_loop      seamless room tone, a slow ceiling-fan whoosh, a low hum a hair sharp of B flat
                   studio_kick1-2   a far-off kick drum through walls
                   studio_tone      a muffled test tone
                   studio_click     a click track, counted in
                   studio_song      a few seconds of a muffled song
                   studio_count     someone counting in, very quietly
                   studio_feedback  a feedback squeal (the room's speakers, when it is too loud)
Water Damage       water1-4_loop    one seamless loop per stage (warm hum / hollow / pipes / heavy wash)
                   water_drip1-4, water_groan1-2 (pipes), water_trickle, water_fall (ceiling coming down)
Red Street         street_loop      a low electrical drone under thin wind
The Exit           exit_wind        a gust of open air and daylight
Level 0            ceiling_shift1-3 something moving about above the ceiling tiles

Needs NumPy and ffmpeg (libvorbis). Output: src/main/resources/assets/backrooms/sounds/beta12/

    python3 tools/make_beta12_sounds.py
"""
import numpy as np

import make_momo_sounds as snd

snd.OUT = "src/main/resources/assets/backrooms/sounds/beta12"
SR = snd.SR
rng = np.random.default_rng(1212)
t_axis, noise, band, drive, reverb, place, env_ad, save = (snd.t_axis, snd.noise, snd.band, snd.drive,
                                                           snd.reverb, snd.place, snd.env_ad, snd.save)


def seamless(x, loop_seconds, xfade=2.0):
    n, f = int(loop_seconds * SR), int(xfade * SR)
    out = x[:n].copy()
    ramp = np.linspace(0, 1, f)
    out[:f] = x[:f] * ramp + x[n:n + f] * (1 - ramp)
    return out


def lfo(t, rate, phase=0.0):
    return 0.5 + 0.5 * np.sin(2 * np.pi * rate * t + phase)


def lowpass(x, hz):
    return band(x, 0, hz)


# ------------------------------------------------------------------ the Abandoned Studio

def studio_loop():
    dur = 24 + 2.0
    t = t_axis(dur)
    room = band(noise(dur), 60, 700) * 0.25                                   # room tone
    fan = band(noise(dur), 200, 2500) * (0.5 + 0.5 * np.sin(2 * np.pi * 0.5 * t)) ** 2 * 0.22   # a slow whoosh, one beat every 2 s
    hum = np.sin(2 * np.pi * 118.0 * t) * 0.16 + np.sin(2 * np.pi * 236.5 * t) * 0.05    # a hair sharp of B flat (116.5)
    hum *= 0.8 + 0.2 * np.sin(2 * np.pi * 0.11 * t)
    save("studio_loop", seamless(room + fan + hum, 24), peak=0.55)


def studio_kick(v):
    tt = t_axis(1.2)
    f = 55 * (1 + 2.5 * np.exp(-tt * 30))
    body = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-tt * 9)
    x = lowpass(body, 160 + 40 * v)
    parts = [(0.05, x)] if v == 0 else [(0.05, x), (0.62, x * 0.8)]
    save(f"studio_kick{v + 1}", reverb(place(1.6, parts), 1.6, 0.4, 600), peak=0.6)


def studio_tone():
    d = 2.6
    t = t_axis(d)
    x = np.sin(2 * np.pi * 1000 * t) * 0.5 * (np.minimum(t / 0.05, 1)) * (np.minimum((d - t) / 0.2, 1))
    save("studio_tone", reverb(lowpass(x, 2500), 1.2, 0.35, 2500), peak=0.45)


def click(freq=1800, length=0.04):
    tt = t_axis(length)
    return np.sin(2 * np.pi * freq * tt) * np.exp(-tt * 140)


def studio_click():
    parts = []
    for k in range(4):                                         # the count-in: four, the first higher
        parts.append((0.1 + k * 0.5, click(2400 if k == 0 else 1800)))
    for k in range(4, 12):
        parts.append((0.1 + k * 0.5, click(1800) * 0.8))
    save("studio_click", reverb(lowpass(place(6.4, parts), 3500), 1.0, 0.3, 3000), peak=0.45)


def studio_song():
    d = 6.0
    t = t_axis(d)
    notes = [220, 261.6, 329.6, 261.6, 196, 246.9, 293.7, 246.9]     # a slow, ordinary little phrase
    x = np.zeros(len(t))
    for k, f in enumerate(notes):
        s = int(k * 0.72 * SR)
        n = int(0.9 * SR)
        tt = np.arange(n) / SR
        tone = (np.sin(2 * np.pi * f * tt) + 0.4 * np.sin(2 * np.pi * 2 * f * tt)) * np.exp(-tt * 3.2)
        x[s:s + n] += tone[:max(0, min(n, len(x) - s))]
    x += lowpass(np.sin(2 * np.pi * 55 * t) * 0.3, 120)          # a bass note under it
    save("studio_song", reverb(lowpass(x, 1100), 1.8, 0.5, 1200), peak=0.4)       # muffled: through a wall


def studio_count():
    parts = []
    for k in range(4):                                         # four breathy syllables, almost a whisper
        tt = t_axis(0.3)
        syll = band(noise(0.3), 400 + 120 * k, 2600) * np.sin(np.pi * tt / 0.3) ** 2 * 0.5
        parts.append((0.1 + k * 0.55, syll))
    save("studio_count", reverb(place(2.6, parts), 1.4, 0.4, 2500), peak=0.35)


def studio_feedback():
    d = 5.0
    t = t_axis(d)
    f = 2850 + 40 * np.sin(2 * np.pi * 0.7 * t) + 60 * (1 - np.exp(-t * 2))
    x = np.sin(2 * np.pi * np.cumsum(f) / SR) * (1 - np.exp(-t * 3)) + 0.3 * np.sin(2 * np.pi * np.cumsum(f * 2.01) / SR)
    x = drive(x, 2.0) * (np.minimum((d - t) / 0.4, 1))
    save("studio_feedback", x, peak=0.5)


# ------------------------------------------------------------------ Water Damage

def water_loop(stage):
    dur = 22 + 2.0
    t = t_axis(dur)
    if stage == 1:           # damp, warm: a soft hum and a thin tick
        x = band(noise(dur), 80, 500) * 0.18 + np.sin(2 * np.pi * 100 * t) * 0.07 + band(noise(dur), 2500, 6000) * 0.02
    elif stage == 2:         # stripped: a hollow, echoing room tone
        x = band(noise(dur), 50, 350) * 0.3 + band(noise(dur), 600, 1500) * 0.05 * lfo(t, 0.13)
    elif stage == 3:         # rotten: pipes in the walls, a low drone that bends
        x = band(noise(dur), 40, 260) * 0.3 + np.sin(2 * np.pi * (62 + 3 * np.sin(2 * np.pi * 0.09 * t)) * t) * 0.14 + band(noise(dur), 900, 2200) * 0.03 * lfo(t, 0.21)
    else:                    # flooded: a heavy, slow wash of water
        x = band(noise(dur), 30, 600) * 0.4 * (0.7 + 0.3 * np.sin(2 * np.pi * 0.17 * t)) + band(noise(dur), 1500, 5000) * 0.05 * lfo(t, 0.3)
    save(f"water{stage}_loop", seamless(reverb(x, 2.0, 0.35, 2500)[:len(x)], 22), peak=0.5)


def water_drip(v):
    tt = t_axis(0.3)
    f = rng.uniform(500, 1100)
    plink = np.sin(2 * np.pi * f * tt * (1 + 0.5 * np.exp(-tt * 35))) * np.exp(-tt * 22) + band(noise(0.3), 1500, 6000) * np.exp(-tt * 260) * 0.3
    save(f"water_drip{v + 1}", reverb(place(1.6, [(0.05, plink)] + ([(0.55 + 0.2 * v, plink * 0.5)] if v % 2 else [])), 1.8, 0.55, 4000), peak=0.5)


def water_groan(v):
    d = 3.5 + v
    t = t_axis(d)
    f = (48 + 20 * v) * (1 + 0.15 * np.sin(2 * np.pi * 0.4 * t)) * (1 - 0.3 * t / d)
    x = np.sin(2 * np.pi * np.cumsum(f) / SR) + 0.5 * np.sin(2 * np.pi * np.cumsum(f * 2.7) / SR)
    x = drive(x, 2.5) * np.sin(np.pi * t / d) ** 2
    save(f"water_groan{v + 1}", reverb(lowpass(x, 700), 2.0, 0.4, 1500), peak=0.55)


def water_trickle():
    d = 4.0
    t = t_axis(d)
    x = band(noise(d), 800, 4500) * (0.4 + 0.6 * np.abs(np.sin(2 * np.pi * 7 * t) * np.sin(2 * np.pi * 1.3 * t))) * np.sin(np.pi * t / d) ** 2
    save("water_trickle", reverb(x, 1.4, 0.4, 5000), peak=0.35)


def water_fall():
    d = 2.8
    t = t_axis(d)
    thud = lowpass(np.sin(2 * np.pi * 70 * t) * np.exp(-t * 14), 200) * 1.2
    crumble = band(noise(d), 300, 3500) * np.exp(-t * 3) * (np.abs(np.sin(2 * np.pi * 11 * t)) ** 3)
    save("water_fall", reverb(thud + crumble * 0.5, 1.8, 0.45, 3000), peak=0.6)


# ------------------------------------------------------------------ the Red Street, the Exit, the ceilings

def street_loop():
    dur = 26 + 2.0
    t = t_axis(dur)
    drone = np.sin(2 * np.pi * 50 * t) * 0.14 + np.sin(2 * np.pi * 100 * t) * 0.08 + np.sin(2 * np.pi * 150 * t) * 0.03
    buzz = band(drive(np.sin(2 * np.pi * 100 * t) * 3, 3), 1500, 6000) * 0.02 * lfo(t, 0.2)     # unseen streetlamps
    wind = band(noise(dur), 200, 1200) * 0.08 * lfo(t, 0.09)
    save("street_loop", seamless(drone + buzz + wind, 26), peak=0.5)


def exit_wind():
    d = 4.0
    t = t_axis(d)
    x = band(noise(d), 120, 2600) * (np.sin(np.pi * t / d) ** 1.5) * (0.7 + 0.3 * np.sin(2 * np.pi * 1.1 * t))
    x += band(noise(d), 3000, 8000) * 0.05 * np.sin(np.pi * t / d)         # a little air at the top: it is open out there
    save("exit_wind", x, peak=0.6)


def ceiling_shift(v):
    d = 3.0 + v * 0.6
    t = t_axis(d)
    steps = np.zeros(len(t))
    pos = 0.1
    while pos < d - 0.4:                                        # something moving a little, then stopping, over the tiles
        n = int(rng.uniform(0.12, 0.35) * SR)
        i = int(pos * SR)
        seg = band(rng.standard_normal(n), 200, 1800) * np.sin(np.pi * np.arange(n) / n)
        steps[i:i + n] += seg[:max(0, min(n, len(steps) - i))]
        pos += rng.uniform(0.35, 0.9)
    thump = lowpass(np.sin(2 * np.pi * 90 * t) * np.exp(-((t - d * 0.6) / 0.05) ** 2), 160) * 0.6
    save(f"ceiling_shift{v + 1}", reverb(lowpass(steps * 0.5 + thump, 1600), 0.9, 0.35, 1500), peak=0.45)


def water_intercom(v):
    """A waterlogged intercom: a PA click, then a muffled, bubbling voice saying nothing in particular, and a crackle."""
    d = 3.6 + 0.4 * v
    t = snd.t_axis(d)
    f0 = 105 + 14 * np.sin(2 * np.pi * 0.7 * t + v) + 18 * v
    voiced = snd.saw(f0 * (1 + 0.015 * np.sin(2 * np.pi * 5.5 * t)))
    seq = [["o", "a", "u", "e", "o"], ["u", "e", "a", "o", "u"], ["a", "i", "u", "o", "a"]][v % 3]
    x = snd.formants(voiced, snd.vowel_track(seq, d, bws=(150, 220, 300), gains=(1.0, 0.5, 0.2)))
    x = x[:len(t)] if len(x) >= len(t) else np.pad(x, (0, len(t) - len(x)))
    gate = np.clip(np.sin(2 * np.pi * (2.2 + 0.4 * v) * t + 1.3) * 3 + 0.6, 0, 1)         # syllables
    bub = np.clip(lowpass(snd.noise(d), 18) * 40 + 0.5, 0.05, 1)                          # water over the cone
    x = lowpass(x * gate * bub, 1000)
    click = snd.band(snd.noise(0.05), 800, 5000) * snd.env_ad(int(0.05 * snd.SR), 0.002, 60)
    crackle = snd.band(snd.noise(d), 3000, 8000) * (np.random.default_rng(v).random(len(t)) > 0.995) * 1.5
    x = x * 0.8 + crackle * 0.15
    x[:len(click)] += click * 0.6
    snd.save(f"water_intercom{v + 1}", snd.reverb(x, 0.5, 0.25, 2500), peak=0.6)


if __name__ == "__main__":
    studio_loop()
    for v in range(2):
        studio_kick(v)
    studio_tone()
    studio_click()
    studio_song()
    studio_count()
    studio_feedback()
    for s in range(1, 5):
        water_loop(s)
    for v in range(4):
        water_drip(v)
    for v in range(2):
        water_groan(v)
    water_trickle()
    water_fall()
    street_loop()
    exit_wind()
    for v in range(3):
        ceiling_shift(v)
    for v in range(3):
        water_intercom(v)
    print("done")
