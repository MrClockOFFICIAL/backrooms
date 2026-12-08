#!/usr/bin/env python3
"""Level 94's sounds, synthesised:

  * the siren poles' tune: an original, jaunty 1930s-style number on a steam calliope, oom-pah bass
    and woodblock, about half a minute, played through old horn speakers (thin, boxy, a little crackle);
  * the dusk siren: one long wail that rises and falls away to nothing;
  * a bulb-horn honk;
  * the Animations: a high, sped-up giggle; a slide-whistle shriek; squeaky rubber footsteps; a bonk-and-boing when hurt.

    python3 tools/make_level94_sounds.py
"""
import json
import os
import subprocess
import tempfile
import wave

import numpy as np

SR = 32000
OUT = "src/main/resources/assets/backrooms/sounds/level94/"
os.makedirs(OUT, exist_ok=True)
rng = np.random.default_rng(1934)


def t_(sec):
    return np.arange(int(sec * SR)) / SR


def bandpass(x, lo, hi):
    X = np.fft.rfft(x)
    f = np.fft.rfftfreq(len(x), 1 / SR)
    g = 1 / (1 + (lo / np.maximum(f, 1)) ** 4) / (1 + (f / hi) ** 4)
    return np.fft.irfft(X * g, len(x))


def env(n, a, d, s=0.0, r=0.0):
    e = np.ones(n) * s
    na, nd, nr = int(a * SR), int(d * SR), int(r * SR)
    na = min(na, n)
    e[:na] = np.linspace(0, 1, na)
    if nd:
        seg = np.linspace(1, s, nd)[: max(0, n - na)]
        e[na:na + len(seg)] = seg
    if nr:
        e[-nr:] *= np.linspace(1, 0, nr)
    return e


def save(name, x, gain=0.9):
    x = x / (np.max(np.abs(x)) + 1e-9) * gain
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as fh:
        path = fh.name
    with wave.open(path, "wb") as wv:
        wv.setnchannels(1)
        wv.setsampwidth(2)
        wv.setframerate(SR)
        wv.writeframes((x * 32767).astype(np.int16).tobytes())
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", path, "-c:a", "libvorbis", "-q:a", "5", OUT + name + ".ogg"], check=True)
    os.remove(path)
    print("wrote", name)


def midi(n):
    return 440 * 2 ** ((n - 69) / 12)


# ----------------------------------------------------------------------------- the tune

def calliope(freq, dur):
    """A steam-calliope pipe: bright, breathy, with a fast wobbly vibrato."""
    t = t_(dur)
    vib = 1 + 0.012 * np.sin(2 * np.pi * 6.5 * t)
    ph = 2 * np.pi * freq * np.cumsum(vib) / SR
    tone = np.sin(ph) + 0.5 * np.sin(2 * ph) + 0.28 * np.sin(3 * ph) + 0.12 * np.sin(4 * ph)
    breath = bandpass(rng.standard_normal(len(t)), freq * 0.8, freq * 3) * 0.08
    return (tone + breath) * env(len(t), 0.012, 0.08, 0.75, min(0.05, dur * 0.3))


def bass(freq, dur):
    t = t_(dur)
    ph = 2 * np.pi * freq * t
    tone = np.sin(ph) + 0.35 * np.sin(2 * ph) + 0.15 * np.sign(np.sin(ph)) * 0.4
    return tone * env(len(t), 0.005, 0.18, 0.25, 0.04)


def woodblock(dur=0.08):
    t = t_(dur)
    return np.sin(2 * np.pi * 1150 * t) * np.exp(-t * 55) + 0.4 * np.sin(2 * np.pi * 1720 * t) * np.exp(-t * 70)


BPM = 138
BEAT = 60 / BPM                     # a quarter note; the tune is in 2/4, two beats a bar, swung eighths
CHORDS = {"C": [60, 64, 67], "C7": [60, 64, 67, 70], "F": [65, 69, 72], "G7": [67, 71, 74, 65], "A7": [69, 73, 76, 67],
          "D7": [62, 66, 69, 72], "Dm": [62, 65, 69], "E7": [64, 68, 71, 74], "Am": [69, 72, 76]}
PROG = ["C", "C", "G7", "G7", "G7", "G7", "C", "C",
        "C", "C7", "F", "F", "C", "A7", "D7", "G7",
        "C", "C", "G7", "G7", "G7", "G7", "C", "C",
        "F", "F", "C", "A7", "Dm", "G7", "C", "C"]


def melody_bar(chord, k, total):
    """Four swung eighths over one bar: chord tones, with a chromatic step up into the next bar now and then."""
    tones = sorted(CHORDS[chord])
    up = tones + [tones[0] + 12, tones[1] + 12]
    pats = [[2, 3, 4, 3], [4, 3, 2, 1], [1, 2, 3, 4], [3, 4, 5, 4], [4, 2, 3, 1]]
    p = pats[(k * 7 + len(chord)) % len(pats)]
    notes = [up[min(i, len(up) - 1)] + 12 for i in p]
    if k % 4 == 3:
        notes = [notes[0], notes[1], notes[1], -1]                          # a little breath at the end of each phrase
    if k == total - 1:
        notes = [up[0] + 24, -1, -1, -1]
    return notes


def tune():
    bar = 2 * BEAT
    total = len(PROG)
    out = np.zeros(int((total * bar + 1.5) * SR))
    for k, ch in enumerate(PROG):
        t0 = k * bar
        # oom-pah: root on the beat, the chord's fifth on the off-beat
        root = min(CHORDS[ch]) - 24
        for b, n in ((0, root), (1, root + 7)):
            s = int((t0 + b * BEAT) * SR)
            x = bass(midi(n), BEAT * 0.9)
            out[s:s + len(x)] += x * 0.55
            w = woodblock()
            out[s + int(BEAT * 0.5 * SR): s + int(BEAT * 0.5 * SR) + len(w)] += w * (0.25 if b else 0.18)
        # the calliope melody: swung eighths (long-short)
        mel = melody_bar(ch, k, total)
        offs = [0, 0.62, 1.0, 1.62]
        lens = [0.6, 0.36, 0.6, 0.36]
        for n, o, L in zip(mel, offs, lens):
            if n < 0:
                continue
            s = int((t0 + o * BEAT) * SR)
            x = calliope(midi(n), L * BEAT * (2.5 if k == total - 1 else 1))
            out[s:s + len(x)] += x * 0.42
            if k % 8 >= 4:                                                    # a harmony a third below in the middle of each verse
                x2 = calliope(midi(n - 4), L * BEAT)
                out[s:s + len(x2)] += x2 * 0.16
    # through a horn speaker on a pole: thin, boxy, slightly overdriven, with record crackle and hiss
    out = bandpass(out, 380, 3600)
    out = np.tanh(out * 1.6)
    crackle = (rng.random(len(out)) > 0.9993) * rng.standard_normal(len(out)) * 0.5
    hiss = bandpass(rng.standard_normal(len(out)), 2000, 7000) * 0.015
    wow = np.interp(np.arange(len(out)) * (1 + 0.003 * np.sin(2 * np.pi * 0.6 * np.arange(len(out)) / SR)), np.arange(len(out)), out)
    return wow + crackle + hiss


save("siren_tune", tune(), 0.85)

# ----------------------------------------------------------------------------- the dusk siren

t = t_(9.0)
f = np.where(t < 3, 180 + 520 * (t / 3) ** 0.7, 700 * np.exp(-(t - 3) * 0.32))
ph = 2 * np.pi * np.cumsum(f) / SR
x = np.sin(ph) + 0.45 * np.sin(2 * ph) + 0.25 * np.sin(3 * ph) + 0.1 * np.sin(5 * ph)
x *= env(len(t), 1.2, 0.0, 1.0, 3.5) * (1 + 0.1 * np.sin(2 * np.pi * 7 * t))
save("dusk_siren", bandpass(x, 120, 4000), 0.8)

# ----------------------------------------------------------------------------- the honk

for i, (f1, f2) in enumerate(((410, 520), (370, 470), (450, 560))):
    t = t_(0.45)
    ph1, ph2 = 2 * np.pi * f1 * t, 2 * np.pi * f2 * t
    x = np.sign(np.sin(ph1)) * 0.5 + np.sign(np.sin(ph2)) * 0.4 + 0.2 * np.sin(3 * ph1)
    x *= env(len(t), 0.01, 0.1, 0.8, 0.12)
    x = bandpass(x, 300, 3000)
    save(f"honk{i + 1}", np.tanh(x * 1.5), 0.8)

# ----------------------------------------------------------------------------- the Animations


def formant_voice(pitch_curve, vowel=(300, 2300, 3000), breath=0.15):
    ph = 2 * np.pi * np.cumsum(pitch_curve) / SR
    saw = sum(np.sin(k * ph) / k for k in range(1, 18))
    v = sum(bandpass(saw, F * 0.85, F * 1.15) * g for F, g in zip(vowel, (1.0, 0.6, 0.3)))
    return v + bandpass(rng.standard_normal(len(ph)), 1500, 6000) * breath


for i in range(3):                                                           # giggles: hee-hee-hee, sped up and too high
    n_syl = 4 + i
    dur = 0.16 * n_syl + 0.3
    t = t_(dur)
    pitch = np.full(len(t), 0.0)
    amp = np.zeros(len(t))
    for k in range(n_syl):
        s0, s1 = int((0.05 + k * 0.16) * SR), int((0.05 + k * 0.16 + 0.11) * SR)
        p0 = 820 - k * 35 + i * 40
        pitch[s0:s1] = np.linspace(p0, p0 * 1.15, s1 - s0)
        amp[s0:s1] = np.sin(np.linspace(0, np.pi, s1 - s0)) ** 0.6
    pitch[pitch == 0] = 700
    x = formant_voice(pitch, (380, 2500, 3200)) * amp
    save(f"giggle{i + 1}", x, 0.7)

for i in range(2):                                                           # shriek: a slide whistle up, into a scream
    t = t_(1.2)
    f = np.where(t < 0.35, 500 + 1300 * (t / 0.35) ** 2, 1800 + 200 * np.sin(2 * np.pi * (9 + i * 3) * t))
    ph = 2 * np.pi * np.cumsum(f) / SR
    whistle = np.sin(ph) * (t < 0.4)
    scream = formant_voice(f * 0.6, (900, 1700, 2800), 0.5) * (t >= 0.3)
    x = (whistle * 0.6 + scream) * env(len(t), 0.02, 0.0, 1.0, 0.4)
    save(f"shriek{i + 1}", np.tanh(x * 2.5), 0.85)

for i in range(3):                                                           # squeaky rubber shoes
    t = t_(0.14)
    f = 1200 + 900 * np.sin(np.pi * t / 0.14) + i * 120
    ph = 2 * np.pi * np.cumsum(f) / SR
    x = (np.sin(ph) + 0.3 * np.sin(2 * ph)) * env(len(t), 0.01, 0.0, 1.0, 0.06)
    save(f"step{i + 1}", bandpass(x, 600, 5000), 0.35)

for i in range(2):                                                           # hurt: a wood bonk and a spring boing
    t = t_(0.7)
    bonk = np.sin(2 * np.pi * 320 * t) * np.exp(-t * 30) + bandpass(rng.standard_normal(len(t)), 800, 3000) * np.exp(-t * 60) * 0.5
    f = 220 + 90 * np.sin(2 * np.pi * (14 + i * 3) * t) * np.exp(-t * 3)
    boing = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * 4) * (t > 0.05)
    save(f"hurt{i + 1}", bonk + boing * 0.7, 0.8)

# ----------------------------------------------------------------------------- sounds.json and subtitles

SJ = "src/main/resources/assets/backrooms/sounds.json"
d = json.load(open(SJ))


def entry(key, files, sub, dist=16, stream=False):
    d[key] = {"subtitle": sub, "sounds": [dict({"name": f"backrooms:level94/{f}", "attenuation_distance": dist}, **({"stream": True} if stream else {}))
                                          for f in files]}


entry("level94.siren_tune", ["siren_tune"], "subtitles.backrooms.level94.siren_tune", 96, True)
entry("level94.dusk_siren", ["dusk_siren"], "subtitles.backrooms.level94.dusk_siren", 128, True)
entry("level94.honk", ["honk1", "honk2", "honk3"], "subtitles.backrooms.level94.honk", 24)
entry("entity.animation.giggle", ["giggle1", "giggle2", "giggle3"], "subtitles.backrooms.animation.giggle", 24)
entry("entity.animation.shriek", ["shriek1", "shriek2"], "subtitles.backrooms.animation.shriek", 40)
entry("entity.animation.step", ["step1", "step2", "step3"], "subtitles.backrooms.animation.step", 12)
entry("entity.animation.hurt", ["hurt1", "hurt2"], "subtitles.backrooms.animation.hurt", 16)
json.dump(d, open(SJ, "w"), indent=1)

L = "src/main/resources/assets/backrooms/lang/en_us.json"
lang = json.load(open(L))
lang.update({
    "subtitles.backrooms.level94.siren_tune": "Siren poles play a happy tune",
    "subtitles.backrooms.level94.dusk_siren": "Siren poles wail",
    "subtitles.backrooms.level94.honk": "Honk",
    "subtitles.backrooms.animation.giggle": "Animation giggles",
    "subtitles.backrooms.animation.shriek": "Animation shrieks",
    "subtitles.backrooms.animation.step": "Squeaky footsteps",
    "subtitles.backrooms.animation.hurt": "Animation bonks",
    "entity.backrooms.animation": "Animation",
    "entity.backrooms.robo_man": "Robo-Man",
    "entity.backrooms.deathmoth": "Male Deathmoth",
    "entity.backrooms.animated_king": "The Animated King",
    "item.backrooms.animation_spawn_egg": "Animation Spawn Egg",
    "item.backrooms.almond_milk": "Almond Milk",
})
json.dump(lang, open(L, "w"), indent=1, ensure_ascii=False)
