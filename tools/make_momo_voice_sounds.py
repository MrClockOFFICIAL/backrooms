#!/usr/bin/env python3
"""Momo's sounds, rebuilt on a physical voice and body model (see momo_voice.py).

Every event gets 6+ takes (10-12 for the ones heard most). Each take has its own fixed seed and is
generated, never copied, shifted or looped from another. The old set is kept as the "classic" set in
sounds/momo/classic/ (made by make_momo_sounds.py, make_momo_screams.py, make_momo_cry.py,
make_momoling_sounds.py).

Writes the .ogg files, tools/momo_sound_manifest.json (read by check_momo_sounds.py), the event list
src/main/resources/assets/backrooms/momo_sound_events.json (read by MomoSounds.java), and patches
sounds.json and lang/en_us.json (entity.momo.*, entity.momoling.*).

    python3 tools/make_momo_voice_sounds.py            # everything
    python3 tools/make_momo_voice_sounds.py scream     # only events whose name contains "scream"
"""
import json
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(__file__))
import momo_voice as m
from momo_voice import SR, rng_for, tax, env, mix, lp, hp, bp, ring, click, resonator, crackle, glide, voice, syrinx

ROOT = "src/main/resources/assets/backrooms/"
FLOORS = ["carpet", "tile", "wood", "concrete", "metal", "water"]
GAITS = ["walk", "creep", "run", "land", "scrape"]
EVENTS = {}   # name -> dict(fn, takes, peak, att, sub, voiced, vol)


def ev(name, takes=6, peak=-12.0, att=16, sub="Momo makes a sound", voiced=False, vol=1.0):
    def deco(fn):
        EVENTS[name] = dict(fn=fn, takes=takes, peak=peak, att=att, sub=sub, voiced=voiced, vol=vol)
        return fn
    return deco


def fade_cut(x, ms=3):
    k = int(ms / 1000 * SR)
    x = x.copy()
    x[-k:] *= np.linspace(1, 0, k)
    return x


def pad(x, tail):
    return np.concatenate([x, np.zeros(int(tail * SR))])


# ===================================================================== breathing

def breath_pair(r, kind, i_d, e_d, gap, rough=0.5, gain_in=0.8):
    inh = m.breath(i_d, r, kind, True, rough) * gain_in
    exh = m.breath(e_d, r, kind, False, rough)
    return mix(i_d + gap + e_d, [(0, inh), (i_d + gap, exh)])


@ev("breath_nasal", 10, -20, 10, "Something breathes", vol=0.6)
def _(v, r):
    return breath_pair(r, "nasal", r.uniform(0.8, 1.2), r.uniform(1.0, 1.6), r.uniform(0.1, 0.4))


@ev("breath_mouth", 8, -19, 10, "Something breathes", vol=0.6)
def _(v, r):
    return breath_pair(r, "mouth", r.uniform(1.0, 1.5), r.uniform(1.4, 2.2), r.uniform(0.15, 0.5), 0.6)


@ev("breath_wet", 6, -19, 10, "Something breathes, wetly", vol=0.6)
def _(v, r):
    return breath_pair(r, "wet", r.uniform(0.9, 1.3), r.uniform(1.2, 1.9), r.uniform(0.1, 0.4), 0.7)


@ev("breath_held", 6, -20, 10, "Something holds its breath", vol=0.6)
def _(v, r):
    inh = m.breath(r.uniform(0.7, 1.0), r, "nasal", True)
    hold = r.uniform(0.7, 1.4)
    d = r.uniform(1.6, 2.4)
    exh = m.breath(d, r, "mouth", False, 0.4)
    # at the end of the breath a little vocal fry creaks out
    f = voice(0.5, lambda t: 70 - 15 * t, r, [(0, "uh"), (0.5, "uh")], rd=0.8, breath=0.5, fry=0.6, jitter=0.03, wander=0.03)
    f = f * m.env([(0, 0), (0.1, 1), (0.4, 0.4), (0.5, 0)], 0.5) * 0.25 / (np.std(f) + 1e-9)
    ci = len(inh) / SR
    return mix(ci + hold + d + 0.2, [(0, inh), (ci + hold, exh), (ci + hold + d * 0.8, f)])


@ev("breath_slow", 6, -22, 10, "Something breathes slowly", vol=0.55)
def _(v, r):
    return breath_pair(r, "nasal" if v % 2 else "mouth", r.uniform(1.8, 2.6), r.uniform(2.4, 3.4), r.uniform(0.4, 0.9), 0.35, 0.9)


@ev("inhale_sharp", 6, -9, 24, "Momo gasps", vol=0.9)
def _(v, r):
    d = r.uniform(0.32, 0.48)
    x = m.turbulence(d, r, 500, 6000, 0.3, 25)
    x = resonator(x, r.uniform(2000, 2900), 900) * 0.7 + x * 0.3
    return x * env([(0, 0), (d * 0.12, 1), (d * 0.7, 0.8), (d, 0.1)], d, 0.004)


@ev("sniff", 8, -18, 10, "Something sniffs", vol=0.6)
def _(v, r):
    parts, t = [], 0.0
    for k in range(r.integers(2, 5)):
        d = r.uniform(0.09, 0.18)
        x = m.turbulence(d, r, 800, 5000, 0.4, 30)
        x = resonator(x, r.uniform(1300, 2400), 600)
        parts.append((t, x * env([(0, 0), (d * 0.2, 1), (d, 0)], d, 0.004) * r.uniform(0.6, 1)))
        t += d + r.uniform(0.08, 0.2)
    return mix(t + 0.1, parts)


@ev("pant", 8, -11, 28, "Momo pants", vol=0.9)
def _(v, r):
    parts, t = [], 0.0
    for k in range(r.integers(4, 7)):
        i = m.breath(r.uniform(0.14, 0.2), r, "mouth", True, 0.6) * 0.7
        e = m.breath(r.uniform(0.16, 0.26), r, "wet" if r.random() < 0.4 else "mouth", False, 0.6)
        parts += [(t, i), (t + len(i) / SR + 0.02, e)]
        t += (len(i) + len(e)) / SR + 0.05 + r.uniform(0, 0.06)
    return mix(t + 0.1, parts)


@ev("vanish", 6, -16, 24, "Breathing stops", vol=0.8)
def _(v, r):
    d = r.uniform(0.6, 1.0)
    x = m.breath(d * 1.4, r, "mouth" if v % 2 else "nasal", bool(v % 3 == 0), 0.5)
    x = fade_cut(x[:int(d * SR)], 2)               # breathing simply stops, mid-breath
    return pad(x, 0.7)                             # and nothing follows


@ev("lose_you", 6, -17, 16, "Momo stops, breathes, moves on", vol=0.8)
def _(v, r):
    t1 = click(r.uniform(1400, 2200), 700, 0.04, r, gain=0.6)
    b = m.breath(r.uniform(0.9, 1.3), r, "nasal", True)
    sn = [(0, 0)]
    parts = [(0, t1), (0.5, b)]
    t = 0.5 + len(b) / SR + 0.3
    for k in range(r.integers(2, 4)):
        d = r.uniform(0.1, 0.16)
        s = resonator(m.turbulence(d, r, 800, 5000, 0.4, 30), r.uniform(1400, 2300), 600)
        parts.append((t, s * env([(0, 0), (d * 0.2, 1), (d, 0)], d, 0.004)))
        t += d + r.uniform(0.1, 0.25)
    out = m.breath(r.uniform(1.0, 1.5), r, "mouth", False, 0.4) * 0.7
    parts.append((t + 0.2, out))
    return mix(t + 0.2 + len(out) / SR, parts)


@ev("stalk", 10, -18, 14, "Something breathes", vol=0.7)
def _(v, r):
    kind = ["nasal", "mouth", "wet"][v % 3]
    x = breath_pair(r, kind, r.uniform(0.7, 1.0), r.uniform(1.0, 1.6), r.uniform(0.1, 0.3))
    ex = []
    if r.random() < 0.5:
        ex.append((len(x) / SR + 0.1, click(r.uniform(1200, 2600), 800, 0.04, r, gain=0.4)))
    return mix(len(x) / SR + 0.3, [(0, x)] + ex)


@ev("radio_breath", 6, -18, 8, "Breathing through the radio", vol=0.5)
def _(v, r):
    x = breath_pair(r, "nasal", r.uniform(0.9, 1.2), r.uniform(1.2, 1.7), 0.3)
    return bp(x, 300, 3400, 3)


# ===================================================================== voice: calls, clucks, hum

def syllable(r, d, f_a, f_b, vowels, **kw):
    x = voice(d, lambda t: f_a + (f_b - f_a) * t / d, r, vowels, **kw)
    return x * env([(0, 0), (0.01, 1), (d * 0.6, 0.8), (d, 0)], d, 0.005) / (np.std(x) + 1e-9)


@ev("cluck", 10, -13, 12, "Something clucks", True, vol=0.7)
def _(v, r):
    parts, t = [], 0.0
    for k in range(r.integers(1, 4)):
        d = r.uniform(0.07, 0.12)
        f0 = r.uniform(300, 480)
        s = syllable(r, d, f0, f0 * r.uniform(0.55, 0.8), [(0, "uh"), (d, "o")], rd=0.35, nasal=0.4, jitter=0.02, breath=0.05)
        parts += [(t, s), (t + d * 0.9, click(r.uniform(1100, 1900), 900, 0.03, r, gain=0.25))]
        t += d + r.uniform(0.07, 0.16)
    return mix(t + 0.1, parts)


@ev("throat_click", 10, -14, 10, "Something clicks in its throat", vol=0.6)
def _(v, r):
    parts, t = [], 0.0
    for k in range(r.integers(1, 4)):
        c = click(r.uniform(900, 2400), r.uniform(500, 1100), 0.05, r, gain=1.0)
        c = resonator(c, r.uniform(500, 1300), 400) * 0.6 + c * 0.4
        parts += [(t, c), (t + 0.01, crackle(0.06, r, 0.4, 1500) * 0.3)]
        t += r.uniform(0.12, 0.35)
    return mix(t + 0.1, parts)


@ev("gurgle", 6, -17, 10, "Something gurgles", False, vol=0.6)  # bubbles bury the low voice for the tracker
def _(v, r):
    d = r.uniform(0.9, 1.5)
    x = voice(d, lambda t: 85 - 10 * t / d, r, [(0, "uh"), (d, "u")], rd=0.8, breath=0.4, fry=0.5, jitter=0.03, nasal=0.3)
    x = x / (np.std(x) + 1e-9) * 0.5
    t = tax(d)
    for k in range(int(d * 14)):
        a = int(r.uniform(0, d - 0.05) * SR)
        n = int(r.uniform(0.012, 0.03) * SR)
        f = r.uniform(300, 700)
        ch = np.sin(2 * np.pi * np.cumsum(np.linspace(f, f * 1.8, n)) / SR) * np.exp(-np.arange(n) / n * 4)
        x[a:a + n] += ch * 0.3
    return x * env([(0, 0), (0.15, 1), (d - 0.2, 0.8), (d, 0)], d, 0.03)


@ev("tilt_click", 6, -15, 12, "Something clicks, questioningly", vol=0.6)
def _(v, r):
    parts, t = [], 0.0
    f = r.uniform(800, 1100)
    for k in range(r.integers(2, 4)):
        parts.append((t, click(f, 800, 0.04, r, gain=0.8)))
        t += r.uniform(0.09, 0.14)
        f *= r.uniform(1.25, 1.55)
    s = syllable(r, 0.22, 190, 260, [(0, "uh"), (0.22, "e")], rd=0.45, nasal=0.5, breath=0.12)
    parts.append((t, s * 0.4))
    return mix(t + 0.3, parts)


@ev("hum", 6, -19, 14, "Something hums", True, vol=0.55)
def _(v, r):
    d = r.uniform(3.0, 4.5)
    # a tuneless drift: no notes, just a pitch that wanders
    walk = 120 + 12 * m.smooth_noise(r, int(d * SR) + 2, 1.2)
    f = lambda t: walk[min(len(walk) - 1, int(t * SR))]
    x = voice(d, f, r, [(0, "mouth"), (d * 0.5, "uh"), (d, "nasal")], rd=0.6, nasal=0.6, breath=0.18, jitter=0.02, wander=0.02, fry=0.04)
    x = x / (np.std(x) + 1e-9)
    gaps = env([(0, 0), (0.15, 1), (d * 0.55, 0.8), (d * 0.6, 0.0), (d * 0.68, 0.0), (d * 0.73, 0.9), (d - 0.2, 0.7), (d, 0)], d, 0.04)
    b = m.breath(0.5, r, "nasal", True) * 0.35
    return mix(d + 0.2, [(0, x * gaps), (d * 0.6, b)])


# ===================================================================== screams and the syrinx

def fade_in_out(x, a, b):
    n = len(x)
    ka, kb = int(a * SR), int(b * SR)
    w = np.ones(n)
    w[:ka] = np.linspace(0, 1, ka)
    w[-kb:] = np.linspace(1, 0, kb)
    return x * w


def scream_core(d, r, f_lo, f_hi, strain=1.0, split=1.0):
    """Two voices that pull apart while the throat strains: clean, then period-doubling, then fry."""
    vib = r.uniform(4.5, 7.0)

    def fa(t):
        u = t / d
        return (f_lo + (f_hi - f_lo) * u ** 0.7) * (1 + 0.025 * np.sin(2 * np.pi * vib * t)) * (1 - 0.18 * max(0, u - 0.8) / 0.2)

    def fb(t):
        u = t / d
        return fa(t) * (1.06 + 0.42 * split * u ** 0.8)

    segs = [(0.0, 0.38, dict(sub=0.0, fry=0.02, jitter=0.012, rd=0.3)),
            (0.30, 0.82, dict(sub=0.7 * strain, fry=0.06, jitter=0.03, rd=0.15)),
            (0.74, 1.0, dict(sub=0.35 * strain, fry=0.3, jitter=0.04, rd=0.5, breath=0.25))]
    out = np.zeros(int(d * SR))
    for (a, b, kw) in segs:
        dd = (b - a) * d
        a0 = a * d
        x = syrinx(dd, lambda t, a0=a0: fa(t + a0), lambda t, a0=a0: fb(t + a0), r,
                   [(0, "a"), (dd * 0.5, "ae"), (dd, "o")], mix=0.5, wander=0.02, **kw)
        x = x / (np.std(x) + 1e-9)
        x = fade_in_out(x, 0.04 if a > 0 else 0.0005, 0.04 if b < 1 else 0.0005)
        i = int(a0 * SR)
        out[i:i + len(x)] += x[:len(out) - i]
    amp = env([(0, 0), (0.05, 0.9), (d * 0.5, 1.0), (d * 0.85, 0.85), (d, 0.2)], d, 0.02)
    out = out * amp * (1 + 0.1 * m.smooth_noise(r, len(out), 9))
    # running out of air: breath noise rises as the voice dies
    tail = m.turbulence(d, r, 800, 6000, 0.3, 20) * env([(0, 0), (d * 0.7, 0.05), (d, 0.5)], d)
    return out + tail * 0.5


@ev("scream", 8, -3, 56, "Momo screams", True, vol=1.4)
def _(v, r):
    d = r.uniform(2.0, 3.0)
    return scream_core(d, r, r.uniform(520, 700), r.uniform(1050, 1450))


@ev("stinger", 6, -3, 56, "Momo gasps, then screams", True, vol=1.4)
def _(v, r):
    gasp = m.breath(r.uniform(0.28, 0.4), r, "mouth", True, 0.3)
    gasp = resonator(gasp, 2200, 900) * 0.5 + gasp
    s = scream_core(r.uniform(1.5, 2.2), r, r.uniform(560, 720), r.uniform(1100, 1500))
    s = s / (np.max(np.abs(s)) + 1e-9)
    g = gasp / (np.max(np.abs(gasp)) + 1e-9) * 0.35
    return mix(len(g) / SR + 0.05 + len(s) / SR, [(0, g), (len(g) / SR + 0.05, s)])


@ev("attack_scream", 6, -2, 40, "Momo shrieks", True, vol=1.4)
def _(v, r):
    d = r.uniform(0.5, 0.9)
    return scream_core(d, r, r.uniform(800, 1000), r.uniform(1300, 1700), strain=1.2, split=0.8)


@ev("screech", 8, -4, 40, "Momo screeches", True, vol=1.2)
def _(v, r):
    d = r.uniform(0.55, 1.0)
    f0 = r.uniform(700, 1000)
    x = syrinx(d, lambda t: f0 * (1 + 0.4 * t / d), lambda t: f0 * (1.3 + 0.5 * t / d), r, [(0, "e"), (d, "ae")],
               mix=0.5, jitter=0.03, sub=0.5, fry=0.12, rd=0.15, wander=0.03, breath=0.2)
    x = x / (np.std(x) + 1e-9) * env([(0, 0), (0.04, 1), (d * 0.7, 0.9), (d, 0)], d, 0.01)
    return x + m.turbulence(d, r, 800, 6000, 0.4, 20) * 0.15


@ev("hurt", 8, -4, 36, "Momo shrieks, hurt", True, vol=1.1)
def _(v, r):
    d = r.uniform(0.45, 0.8)
    f0 = r.uniform(750, 950)
    s = syrinx(d, lambda t: f0 * (1 - 0.2 * t / d), lambda t: f0 * (1.25 - 0.2 * t / d), r, [(0, "ae"), (d, "o")],
               mix=0.5, jitter=0.03, sub=0.6, rd=0.15, wander=0.03, breath=0.2)
    s = s / (np.std(s) + 1e-9) * env([(0, 0), (0.03, 1), (d * 0.6, 0.9), (d, 0)], d, 0.01)
    parts = [(0, s)]
    for k in range(r.integers(5, 9)):       # stub wings flailing against bare sides
        parts.append((r.uniform(0.02, d + 0.25), m.slap(r, 0.1, r.uniform(110, 170), 0.5, 0.5) * r.uniform(0.5, 1.0)))
    h = hiss_core(r, r.uniform(0.35, 0.6), 0.8)
    parts.append((d + 0.05, h * 0.7))
    return mix(d + 0.9, parts)


def hiss_core(r, d, level=1.0):
    x = m.turbulence(d, r, 2500, 11000, 0.5, 22)
    x = resonator(x, r.uniform(5000, 7000), 1800) * 0.6 + x * 0.4
    return x * env([(0, 0), (0.05, 1), (d * 0.7, 0.8), (d, 0)], d, 0.02) * level


@ev("hiss", 8, -9, 20, "Momo hisses", vol=1.0)
def _(v, r):
    d = r.uniform(0.7, 1.2)
    return hiss_core(r, d)


def snap(r, level=1.0):
    return click(r.uniform(2400, 3600), 1100, 0.04, r, 0.3, level)


@ev("hiss_snap", 8, -7, 20, "Momo hisses and snaps", vol=1.0)
def _(v, r):
    d = r.uniform(0.6, 1.0)
    h = hiss_core(r, d)
    parts = [(0, h)]
    for k in range(r.integers(2, 5)):
        parts.append((r.uniform(0.2, d), snap(r, 1.3)))
    return mix(d + 0.1, parts)


# ===================================================================== body

@ev("skin_creak", 10, -15, 12, "Skin creaks", vol=0.7)
def _(v, r):
    return m.creak(r.uniform(0.5, 1.4), r)


@ev("skin_settle", 6, -17, 12, "Skin creaks and settles", vol=0.6)
def _(v, r):
    parts, t = [], 0.0
    for k in range(r.integers(2, 4)):
        d = r.uniform(0.35, 0.9) * (1 + 0.4 * k)
        parts.append((t, m.creak(d, r, r.uniform(250, 600)) * (0.9 - 0.2 * k)))
        t += d + r.uniform(0.15, 0.5)
    parts.append((t * 0.4, m.slap(r, 0.14, 100, 0.8, 0.3) * 0.4))
    return mix(t + 0.2, parts)


@ev("skin_shake", 6, -13, 14, "Loose skin shakes", vol=0.8)
def _(v, r):
    parts, t = [], 0.0
    n = r.integers(6, 11)
    for k in range(n):
        parts.append((t, m.slap(r, 0.09, r.uniform(120, 220), 0.7, 0.3) * (1.0 - k / (n + 2))))
        t += r.uniform(0.025, 0.055)
    parts.append((0, m.creak(t + 0.1, r, r.uniform(500, 900)) * 0.3))
    return mix(t + 0.2, parts)


@ev("wing_twitch", 8, -15, 12, "Stub wings twitch", vol=0.7)
def _(v, r):
    parts = [(0, m.slap(r, 0.11, r.uniform(110, 170), 0.8, 0.5))]
    if r.random() < 0.6:
        parts.append((r.uniform(0.08, 0.2), m.slap(r, 0.09, r.uniform(120, 180), 0.8, 0.5) * 0.6))
    parts.append((0.0, m.creak(0.3, r, r.uniform(500, 800)) * 0.3))
    return mix(0.45, parts)


@ev("wing_beat", 8, -9, 24, "Stub wings beat wetly", vol=1.0)
def _(v, r):
    parts, t = [], 0.0
    for k in range(r.integers(7, 13)):
        parts.append((t, m.slap(r, 0.11, r.uniform(100, 170), 0.5, 0.8) * r.uniform(0.7, 1.0)))
        t += r.uniform(0.045, 0.075)
    return mix(t + 0.2, parts)


@ev("wing_flail", 6, -9, 24, "Stub wings flail", vol=1.0)
def _(v, r):
    parts, t = [], 0.0
    for k in range(r.integers(10, 16)):
        parts.append((t, m.slap(r, 0.12, r.uniform(90, 200), 0.4, 0.7) * r.uniform(0.5, 1.0)))
        t += r.uniform(0.04, 0.13)
    return mix(t + 0.2, parts)


@ev("neck_pop", 8, -13, 12, "Something pops", vol=0.8)
def _(v, r):
    parts, t = [], 0.0
    for k in range(r.integers(1, 4)):
        parts.append((t, m.pop(r) * r.uniform(0.7, 1.0)))
        t += r.uniform(0.05, 0.18)
    return mix(t + 0.15, parts)


@ev("neck_creak", 6, -15, 12, "A neck creaks", vol=0.7)
def _(v, r):
    d = r.uniform(1.2, 2.0)
    c = m.creak(d, r, r.uniform(120, 350), 0.8)
    return mix(d + 0.3, [(0, c), (d * r.uniform(0.6, 0.95), m.pop(r) * 0.8)])


@ev("hair_drag", 8, -17, 12, "Hair drags", vol=0.7)
def _(v, r):
    return m.hair_drag(r.uniform(0.7, 1.6), r, "carpet" if v % 2 == 0 else "wall")


@ev("teeth_click", 8, -13, 10, "Teeth click", vol=0.7)
def _(v, r):
    parts, t = [], 0.0
    for k in range(r.integers(2, 6)):
        parts.append((t, snap(r, 0.8)))
        t += r.uniform(0.07, 0.4)
    return mix(t + 0.1, parts)


@ev("smile_open", 6, -15, 10, "Something wet opens", vol=0.7)
def _(v, r):
    n = int(0.12 * SR)
    f = r.uniform(900, 1300)
    b = np.sin(2 * np.pi * np.cumsum(np.linspace(f, f * 0.4, n)) / SR) * np.exp(-np.arange(n) / n * 3)
    c = crackle(0.35, r, 1.0, 1800) * 0.6
    return mix(0.5, [(0, c), (0.05, click(1500, 600, 0.03, r, gain=0.6)), (0.1, b * 0.4), (0.0, m.creak(0.3, r, 800) * 0.25)])


@ev("swallow", 6, -15, 10, "Momo swallows", vol=0.7)
def _(v, r):
    return m.swallow(r, r.uniform(0.45, 0.7))


@ev("pick_skin", 6, -17, 10, "Something picks at itself", vol=0.6)
def _(v, r):
    parts, t = [], 0.0
    for k in range(r.integers(4, 8)):
        parts.append((t, snap(r, 0.5)))
        parts.append((t + 0.02, m.creak(r.uniform(0.1, 0.22), r, r.uniform(500, 1100)) * 0.5))
        t += r.uniform(0.15, 0.4)
    return mix(t + 0.2, parts)


@ev("bite", 8, -6, 24, "A wet bite", vol=1.0)
def _(v, r):
    parts = [(0, snap(r, 1.2)), (0.01, crackle(0.35, r, r.uniform(0.8, 2.0), r.uniform(900, 1900)) * 0.9),
             (0.02, ring(int(0.18 * SR), r.uniform(60, 140), r.uniform(15, 35), phase=r.uniform(0, 6.28)) * 0.9)]
    parts.append((0.06, m.slap(r, 0.12, 130, 0.5, 0.9) * 0.6))
    return mix(0.5, parts)


@ev("talon_tear", 6, -8, 24, "Talons tear", vol=1.0)
def _(v, r):
    d = r.uniform(0.45, 0.8)
    n = int(d * SR)
    x = bp(r.standard_normal(n), 900, 6500) * (0.3 + 0.7 * np.abs(lp(r.standard_normal(n), 40, 1)) * 6)
    return x * env([(0, 0), (0.04, 1), (d * 0.7, 0.7), (d, 0)], d, 0.01) + m.creak(d, r, 1100) * 0.2


@ev("attack", 8, -4, 32, "Momo lunges and bites", vol=1.1)
def _(v, r):
    parts = []
    for k in range(3):
        parts.append((k * r.uniform(0.04, 0.07), m.slap(r, 0.1, r.uniform(110, 170), 0.5, 0.5)))
    parts += [(0.22, snap(r, 1.0)), (0.23, crackle(0.3, r, 1.2, 1200) * 0.8), (0.24, ring(int(0.2 * SR), 85, 22))]
    t = 0.3
    for k in range(r.integers(2, 4)):
        d = r.uniform(0.18, 0.3)
        parts.append((t, bp(r.standard_normal(int(d * SR)), 900, 6000) * env([(0, 0), (0.02, 1), (d, 0)], d, 0.005) * 0.5))
        t += d * 0.7
    return mix(t + 0.3, parts)


@ev("body_knock", 6, -9, 24, "Something knocks into the wall", vol=1.0)
def _(v, r):
    n = int(0.4 * SR)
    th = ring(n, r.uniform(60, 100), 20) + 0.5 * ring(n, r.uniform(150, 260), 40) + lp(r.standard_normal(n), 800) * np.exp(-np.arange(n) / SR * 40)
    return mix(0.6, [(0, th), (0.03, m.slap(r, 0.1, 120, 0.6, 0.3) * 0.5), (0.1, m.creak(0.3, r, 700) * 0.2)])


@ev("claw_test", 6, -15, 12, "Claws test the floor", vol=0.8)
def _(v, r):
    parts, t = [], 0.0
    for k in range(r.integers(3, 6)):
        parts.append((t, click(r.uniform(1500, 2500), 800, 0.05, r, 0.4, 0.7)))
        n = int(r.uniform(0.08, 0.2) * SR)
        parts.append((t + 0.02, bp(r.standard_normal(n), 1500, 5500) * np.linspace(0.5, 0, n) * 0.3))
        t += r.uniform(0.15, 0.5)
    return mix(t + 0.2, parts)


# ===================================================================== feet, on every floor

def step_once(floor, gait, r, detune=1.0):
    """One footfall: a heavy heel, the toes splaying, then the talons; talons sound like what they hit."""
    heavy = {"walk": 1.0, "creep": 0.45, "run": 1.5, "land": 2.2, "scrape": 0.0}[gait]
    n = int(0.7 * SR)
    t = np.arange(n) / SR
    heel_f = r.uniform(52, 135) * detune
    heel = (ring(n, heel_f, r.uniform(16, 42), phase=r.uniform(0, 6.28)) * r.uniform(0.5, 1.0)
            + lp(r.standard_normal(n), r.uniform(120, 420)) * np.exp(-t * r.uniform(25, 70)) * r.uniform(0.4, 1.4)) * heavy
    toes = lp(r.standard_normal(n), 1500) * np.exp(-np.maximum(t - 0.05, 0) * 60) * (t > 0.05) * 0.3 * heavy
    out = np.zeros(n)
    tal_t = [0.07 + r.uniform(0, 0.04) + 0.012 * k for k in range(r.integers(3, 5))]
    gain = 0.5 if gait != "creep" else 0.25

    def add_at(sig, at):
        i = int(at * SR)
        j = min(n, i + len(sig))
        if i < n:
            out[i:j] += sig[:j - i]

    if floor == "carpet":
        heel = lp(heel, r.uniform(220, 520)) * 0.9
        toes = lp(toes, r.uniform(1200, 2600)) * r.uniform(0.9, 1.6)
        for at in tal_t:
            add_at(click(2600 * detune * r.uniform(0.9, 1.1), 900, 0.03, r, 0.5, 0.12), at)
        out += lp(r.standard_normal(n), 900) * np.exp(-t * 30) * 0.15 * heavy
    elif floor == "tile":
        heel = heel * 0.9 + ring(n, 4800 * detune, 260) * 0.12 * heavy + ring(n, 2100 * detune, 160) * 0.1 * heavy
        for at in tal_t:
            add_at(click(3900 * detune * r.uniform(0.92, 1.08), 520, 0.09, r, 0.1, gain * 1.5), at)
            add_at(ring(int(0.09 * SR), 5200 * detune, 240) * 0.25, at)
    elif floor == "wood":
        for f, dc, g in ((190, 45, 1.0), (410, 60, 0.6), (760, 80, 0.3)):
            heel = heel + ring(n, f * detune * r.uniform(0.97, 1.03), dc) * g * 0.5 * heavy
        for at in tal_t:
            add_at(ring(int(0.12 * SR), 950 * detune * r.uniform(0.9, 1.1), 170) * gain * 1.2, at)
            add_at(click(2200, 900, 0.03, r, 0.3, 0.2), at)
    elif floor == "concrete":
        grit = hp(crackle(0.4, r, 3.0, 3000), 800)
        out += np.concatenate([grit, np.zeros(max(0, n - len(grit)))])[:n] * 0.5 * (0.4 + heavy)
        heel = lp(heel, 400)
        for at in tal_t:
            add_at(bp(r.standard_normal(int(0.04 * SR)), 1500, 6000) * np.linspace(1, 0, int(0.04 * SR)) * gain, at)
    elif floor == "metal":
        for f, dc in ((620, 90), (1130, 70), (1870, 55), (3100, 45)):
            out += ring(n, f * detune * r.uniform(0.97, 1.03), dc) * 0.18 * (0.4 + heavy)
        for at in tal_t:
            add_at(ring(int(0.25 * SR), r.uniform(2400, 3600) * detune, 260) * gain * 0.8, at)
        add_at(bp(r.standard_normal(int(0.15 * SR)), 1500, 8000) * np.linspace(0.6, 0, int(0.15 * SR)) * 0.2, 0.02)
    elif floor == "water":
        sp = bp(r.standard_normal(n), 500, 5000) * np.exp(-t * 14) * 0.7
        for k in range(r.integers(3, 6)):
            f = r.uniform(500, 1400)
            nn = int(r.uniform(0.02, 0.05) * SR)
            b = np.sin(2 * np.pi * np.cumsum(np.linspace(f, f * 1.7, nn)) / SR) * np.exp(-np.arange(nn) / nn * 3) * 0.35
            add_at(b, r.uniform(0.03, 0.25))
        out += sp
    out += heel + toes
    return out


def drag(floor, r, d):
    n = int(d * SR)
    base = {"carpet": (500, 3000), "tile": (2000, 9000), "wood": (1000, 6000), "concrete": (600, 7000),
            "metal": (1500, 9000), "water": (200, 3500)}[floor]
    x = bp(r.standard_normal(n), *base) * (0.4 + 0.6 * np.abs(lp(r.standard_normal(n), 30, 1)) * 5)
    if floor == "metal":
        x += resonator(x, 2800, 300) * 0.3
    return x * env([(0, 0), (d * 0.2, 1), (d * 0.8, 0.7), (d, 0)], d, 0.03) * 0.5


def make_step(floor, gait):
    def fn(v, r):
        if gait == "walk":
            return step_once(floor, "walk", r)
        if gait == "creep":
            s = step_once(floor, "creep", r)
            return mix(1.0, [(0.0, s), (0.18, drag(floor, r, 0.35) * 0.5), (0.0, m.creak(0.5, r, 600) * 0.12)])
        if gait == "run":
            g = r.uniform(0.15, 0.2)
            return mix(0.95, [(0, step_once(floor, "run", r)), (g, step_once(floor, "run", r) * 0.9)])
        if gait == "land":
            return mix(0.8, [(0, step_once(floor, "land", r)), (0.0, m.slap(r, 0.1, 100, 0.6, 0.3) * 0.3)])
        d = r.uniform(0.35, 0.7)
        parts = [(0, drag(floor, r, d))]
        for k in range(r.integers(2, 5)):
            parts.append((r.uniform(0, d), click(r.uniform(1800, 3200), 700, 0.04, r, 0.3, 0.2)))
        return mix(d + 0.15, parts)
    return fn


for _fl in FLOORS:
    for _g in GAITS:
        _takes = 10 if (_g == "walk" and _fl == "carpet") else (8 if _g == "walk" else 6)
        ev(f"step_{_fl}_{_g}", _takes, -9 if _g in ("walk", "run", "land") else -14, 20, "Footsteps" if _g != "scrape" else "Claws scrape",
           vol=0.9)(make_step(_fl, _g))


@ev("footstep", 10, -9, 20, "Footsteps", vol=0.9)
def _(v, r):
    return step_once("carpet", "walk", r)


# ===================================================================== mimicry: almost right, then it gives her away

def tell(r):
    """How a copy gives her away: a small bird click, or a breath."""
    if r.random() < 0.6:
        return click(r.uniform(1200, 2200), 800, 0.04, r, gain=0.45)
    return m.breath(r.uniform(0.25, 0.4), r, "nasal", False) * 0.6


def with_tell(parts, total, r):
    t = tell(r)
    return mix(total + 0.15 + len(t) / SR, parts + [(total + 0.1, t)])


def make_mimic_step(floor):
    def fn(v, r):
        parts, t = [], 0.0
        gap = r.uniform(0.44, 0.52)                          # a person's steps wander; hers are too regular
        for k in range(r.integers(3, 5)):
            parts.append((t, step_once(floor, "walk", r, detune=1.08)))
            t += gap + r.uniform(-0.008, 0.008)
        return with_tell(parts, t, r)
    return fn


for _fl in FLOORS:
    ev(f"mimic_step_{_fl}", 6, -12, 16, "Footsteps", False, vol=0.8)(make_mimic_step(_fl))


@ev("mimic_switch", 6, -11, 16, "A switch clicks", False, vol=0.8)
def _(v, r):
    parts = [(0, click(r.uniform(1500, 2000), 600, 0.05, r, 0.4, 1.0)), (0.012, resonator(r.standard_normal(int(0.04 * SR)), 900, 300) * 0.1)]
    s = voice(0.04, 180, r, [(0, "uh"), (0.04, "uh")], breath=0.3) * 0.05
    parts.append((0.0, s))
    parts.append((r.uniform(0.18, 0.24), click(r.uniform(1100, 1500), 700, 0.05, r, 0.4, 0.8)))
    return with_tell(parts, 0.3, r)


@ev("mimic_cooler", 6, -12, 16, "Water gurgles", True, vol=0.8)
def _(v, r):
    parts, t = [], 0.0
    for k in range(r.integers(3, 5)):
        d = r.uniform(0.18, 0.26)
        x = voice(d, lambda tt, d=d: 130 + 150 * tt / d, r, [(0, "u"), (d, "o")], rd=0.7, breath=0.25, fry=0.1, jitter=0.03)
        parts.append((t, x / (np.std(x) + 1e-9) * env([(0, 0), (0.03, 1), (d, 0)], d, 0.01) * 0.6))
        n = int(0.05 * SR)
        parts.append((t + d * 0.7, np.sin(2 * np.pi * np.cumsum(np.linspace(500, 1100, n)) / SR) * np.exp(-np.arange(n) / n * 3) * 0.25))
        t += d + r.uniform(0.18, 0.3)
    return with_tell(parts, t, r)


@ev("mimic_chime", 6, -12, 16, "A chime", True, vol=0.8)
def _(v, r):
    parts, t = [], 0.0
    for f in (1318.5 * 1.02, 1046.5 * 1.02):                 # the intercom's two tones, sung a little sharp
        d = 0.5
        x = voice(d, lambda tt, f=f: f * (1 + 0.012 * np.sin(2 * np.pi * 5.2 * tt)), r, [(0, "o"), (d, "u")],
                  rd=0.5, nasal=0.5, breath=0.12, jitter=0.01, wander=0.01)
        x = x / (np.std(x) + 1e-9)
        parts.append((t, x * env([(0, 0), (0.02, 1), (d * 0.5, 0.7), (d, 0)], d, 0.01) * 0.8))
        t += 0.55
    return with_tell(parts, t, r)


@ev("mimic_door", 6, -11, 16, "A door", False, vol=0.8)
def _(v, r):
    d = r.uniform(0.7, 1.0)
    x = voice(d, lambda t: 90 + 120 * (t / d) ** 2, r, [(0, "uh"), (d, "e")], rd=0.8, breath=0.15, fry=0.5, jitter=0.04)
    x = x / (np.std(x) + 1e-9) * env([(0, 0), (0.1, 0.8), (d, 0.5), (d + 0.05, 0)], d + 0.05, 0.03)[:len(x)] * 0.6
    parts = [(0, x), (d, click(r.uniform(800, 1300), 400, 0.06, r, 0.3, 0.9))]
    return with_tell(parts, d + 0.1, r)


@ev("mimic_squeak", 6, -12, 16, "A squeak", False, vol=0.8)
def _(v, r):
    parts, t = [], 0.0
    for k in range(r.integers(1, 3)):
        d = r.uniform(0.1, 0.16)
        f = r.uniform(1500, 2000)                           # a throat too big for it: lower than a momoling's
        x = voice(d, lambda tt, d=d, f=f: f * (1 + 0.3 * tt / d), r, [(0, "i"), (d, "e")], tract_len=0.6, rd=0.4, jitter=0.02)
        parts.append((t, x / (np.std(x) + 1e-9) * env([(0, 0), (0.01, 1), (d, 0)], d, 0.005) * 0.6))
        t += d + 0.07
    return with_tell(parts, t, r)


@ev("mimic_cough", 6, -11, 16, "A cough", True, vol=0.8)
def _(v, r):
    parts, t = [], 0.0
    for k in range(2):
        d = 0.16
        voiced = voice(d, lambda tt: 200 - 60 * tt / 0.16, r, [(0, "a"), (d, "uh")], rd=0.7, breath=0.4, jitter=0.03)
        b = m.turbulence(d, r, 300, 4500, 0.3, 30)
        x = (voiced / (np.std(voiced) + 1e-9) * 0.5 + b * 0.8) * env([(0, 0), (0.01, 1), (d, 0)], d, 0.004)
        parts.append((t, x * (1.0 if k == 0 else 0.85)))
        t += 0.34                                           # evenly spaced: a person's cough is not
    return with_tell(parts, t, r)


@ev("mimic_hm", 6, -13, 16, "A voice hums", True, vol=0.8)
def _(v, r):
    d = r.uniform(0.3, 0.55)
    f0, rise, ex = r.uniform(125, 190), r.uniform(35, 110), r.uniform(1.0, 2.2)
    x = voice(d, lambda t: f0 + rise * (t / d) ** ex, r, [(0, r.choice(["nasal", "uh", "o"])), (d, r.choice(["nasal", "e", "uh"]))],
              rd=r.uniform(0.4, 0.7), nasal=r.uniform(0.6, 0.95), breath=r.uniform(0.05, 0.14), jitter=0.01, wander=0.01)
    x = x / (np.std(x) + 1e-9) * env([(0, 0), (0.05, 1), (d * 0.8, 0.9), (d, 0)], d, 0.02)
    return with_tell([(0, x)], d, r)


# ===================================================================== cries

@ev("cry", 8, -4, 48, "Someone cries out", True, vol=1.3)
def _(v, r):
    d = r.uniform(1.5, 2.6)
    f0 = r.uniform(300, 420)
    x = voice(d, lambda t: f0 * (1 + 0.5 * np.sin(np.pi * t / d) - 0.2 * t / d), r, [(0, "a"), (d * 0.5, "ae"), (d, "uh")],
              rd=0.55, breath=0.2, jitter=0.02, shimmer=0.1, tremor=0.03, sub=0.25, fry=0.05, nasal=0.2)
    x = x / (np.std(x) + 1e-9) * env([(0, 0), (0.1, 1), (d * 0.7, 0.9), (d, 0.1)], d, 0.03)
    return x


# ===================================================================== den, dance

# one little tune, made up for her: the music box plays it, and she hums it, badly. (semitones over the first note, beats)
DEN_TUNE = [(0, 1), (3, .5), (7, 1.5), (8, .5), (7, .5), (3, 1), (2, 1), (5, .5), (3, .5), (0, 2)]


def close_by(x, r, hz=2600):
    """In a small den hung with cloth: soft on top, and hardly any room behind it."""
    y = lp(x, hz)
    for ms, g in ((7, .22), (13, .16), (22, .1), (34, .06)):
        k = int(ms * r.uniform(.9, 1.1) * SR / 1000)
        y[k:] += lp(x, 1200)[:-k] * g
    return y


@ev("den_breath", 6, -20, 10, "Something breathes close behind you", vol=0.6)
def _(v, r):
    # in through the nose; it catches; then out through an open mouth, slowly, with spit in it
    i_d, hold, o_d = r.uniform(1.3, 2.0), r.uniform(0.35, 1.1), r.uniform(2.2, 3.4)
    inh = m.breath(i_d, r, "nasal", True, 0.4) * env([(0, 0), (i_d * 0.6, 1), (i_d * 0.92, 0.8), (i_d, 0)], i_d, 0.03)
    out = m.breath(o_d, r, "mouth", False, 0.45) * env([(0, 0), (0.12, 1), (o_d * 0.5, 0.5), (o_d, 0)], o_d, 0.03)
    parts = [(0, inh / (np.std(inh) + 1e-9) * 0.7), (i_d + hold, out / (np.std(out) + 1e-9))]
    if v % 2:
        c = m.crackle(o_d * 0.6, r, 0.35, 1500)
        parts.append((i_d + hold + 0.2, c / (np.max(np.abs(c)) + 1e-9) * 0.9))
    if v in (2, 4):                                    # the smallest sound at the back of her throat, as it ends
        f = voice(0.5, lambda t: 82 - 26 * t, r, [(0, "uh"), (0.5, "uh")], rd=0.8, breath=0.5, fry=0.7, jitter=0.03)
        parts.append((i_d + hold + o_d * 0.72, f / (np.std(f) + 1e-9) * env([(0, 0), (0.1, 1), (0.5, 0)], 0.5) * 0.4))
    return close_by(mix(i_d + hold + o_d + 0.2, parts), r, 5200)


@ev("den_hum", 6, -19, 14, "A lullaby is hummed, badly", True, vol=0.55)
def _(v, r):
    parts, t = [], 0.0
    a = (0, 0, 3, 0, 5, 0)[v]                          # she starts in different places, and doesn't always finish
    tune = DEN_TUNE[a:a + (6, 10, 7, 4, 5, 8)[v]]
    base, beat = r.uniform(150, 172), r.uniform(0.62, 0.78)
    prev = None
    for k, (semi, beats) in enumerate(tune):
        d = beat * beats * r.uniform(0.9, 1.15)
        f = base * 2 ** ((semi * 100 + r.uniform(-38, 38)) / 1200)
        start = prev or f * 0.94                       # sliding up to each note, and never quite arriving
        x = voice(d, lambda tt, f=f, s=start, d=d: (f + (s - f) * np.exp(-tt * 9)) * (1 + 0.012 * np.sin(2 * np.pi * 4.6 * tt) * np.clip(tt * 2, 0, 1) - 0.02 * tt / d), r,
                  [(0, "nasal"), (d, "nasal")], rd=0.7, nasal=0.85, breath=0.18, jitter=0.014, wander=0.012, fry=0.08)
        last = k == len(tune) - 1
        parts.append((t, x / (np.std(x) + 1e-9) * env([(0, 0.15 if prev else 0), (0.09, 1), (d * 0.75, 0.85), (d, 0 if last else 0.3)], d, 0.025)))
        t += d * 0.985
        prev = f
        if not last and (k == 3 or r.random() < 0.14):   # a breath in the wrong place
            b = m.breath(r.uniform(0.3, 0.5), r, "nasal", True) * 0.35
            parts.append((t + 0.03, b))
            t += len(b) / SR + 0.08
            prev = None
    return close_by(mix(t + 0.4, parts), r, 1900)


@ev("den_musicbox", 6, -22, 14, "A music box plays", vol=0.6)
def _(v, r):
    # steel teeth plucked by a worn drum: some are missing, some stick, and the spring is running down
    parts, t = [], 0.1
    base, beat, tired = 1046.5 * 2 ** (r.uniform(-0.4, 0.1) / 12), r.uniform(0.34, 0.42), r.uniform(0.02, 0.11)
    dead = set(r.choice(len(DEN_TUNE), 1 + v % 3, replace=False))
    detune = {s: r.uniform(-22, 22) for s, _ in DEN_TUNE}
    count = (10, 7, 10, 5, 10, 8)[v]
    for k, (semi, beats) in enumerate(DEN_TUNE[:count]):
        n = int(1.8 * SR)
        f = base * 2 ** ((semi + detune[semi] / 100) / 12)
        pluck = lp(r.standard_normal(n), 5200) * np.exp(-np.arange(n) / SR * 260) * 0.1
        if k in dead:
            parts.append((t, pluck * 0.6))             # only the click of the pin going by
        else:
            tooth = ring(n, f, 3.4) + 0.32 * ring(n, f * 2.02, 6) + 0.22 * ring(n, f * 6.27, 26) + pluck
            parts.append((t, tooth * r.uniform(0.7, 1)))
            if beats >= 1:                             # its low note, under the long ones
                parts.append((t + 0.004, ring(n, f / 2 * (1.0 if semi != 2 else 0.944), 4) * 0.35))
        t += beat * beats * (1 + tired * k) * r.uniform(0.97, 1.05)
    n = int((t + 0.2) * SR)
    works, w = np.zeros(n), 0.0                        # the little wheels, slowing with it
    while w < t:
        works[int(w * SR)] = r.uniform(0.5, 1)
        w += 0.041 * (1 + tired * w / beat)
    return close_by(mix(t + 1.7, parts + [(0, resonator(works, 3400, 900) * 0.05)]), r, 6500)


@ev("nest_shift", 8, -17, 12, "A nest shifts", vol=0.7)
def _(v, r):
    # something heavy turning over on rags, paper and straw: the weight first, then what's under it
    d = r.uniform(1.5, 2.8)
    n = int(d * SR)
    move = np.clip(0.35 + 0.6 * m.smooth_noise(r, n, 4), 0.03, None) * env([(0, 0), (0.15, 1), (d * 0.6, 0.6), (d, 0)], d, 0.05)
    rag = bp(r.standard_normal(n), 400, 2600)
    straw = np.zeros(n)
    straw[r.integers(0, n, int(d * 70))] = r.uniform(0.2, 1.0, int(d * 70))
    straw = resonator(straw * move, r.uniform(3200, 4800), 1700)
    x = rag / (np.std(rag) + 1e-9) * move * 0.3 + straw / (np.max(np.abs(straw)) + 1e-9) * 0.7
    parts = [(0, x), (r.uniform(0.05, 0.2), lp(m.slap(r, 0.25, r.uniform(70, 110), 0.9, 0.1), 300) * 0.8)]
    if v % 3 == 0:                                     # and she settles, with a breath out
        b = m.breath(1.0, r, "nasal", False, 0.4)
        parts.append((d * 0.8, b / (np.std(b) + 1e-9) * 0.07))
    return close_by(mix(d + 0.6, parts), r, 6000)


@ev("den_cluck", 8, -16, 10, "Momo clucks softly", True, vol=0.5)
def _(v, r):
    # low, closed clucks, the way a hen talks to eggs; now and then one drawn out and rising
    parts, t = [], 0.0
    count = int(r.integers(2, 6))
    f0 = r.uniform(215, 290)
    for k in range(count):
        long = v % 4 == 3 and k == count - 1
        d = r.uniform(0.35, 0.5) if long else r.uniform(0.06, 0.1)
        a, b = (f0 * 0.9, f0 * 1.35) if long else (f0 * r.uniform(1, 1.12), f0 * 0.68)
        parts.append((t, syllable(r, d, a, b, [(0, "uh"), (d, "o" if not long else "uh")], rd=0.55, nasal=0.6, breath=0.1, jitter=0.02) * (0.6 if long else r.uniform(0.7, 1))))
        parts.append((t, m.click(r.uniform(900, 1300), 420, 0.03, r, 0.3, 0.18)))      # her tongue
        t += d + r.uniform(0.09, 0.26)
    return close_by(mix(t + 0.15, parts), r, 3000)


@ev("dance_wing", 8, -14, 12, "Stub wings twitch", vol=0.7)
def _(v, r):
    return mix(0.3, [(0, m.slap(r, 0.1, r.uniform(80, 220), r.uniform(0.3, 0.9), r.uniform(0.2, 0.9))),
                     (r.uniform(0.0, 0.05), m.creak(0.15, r, r.uniform(400, 1000)) * 0.2)])


@ev("dance_tap", 8, -12, 12, "A talon taps", vol=0.7)
def _(v, r):
    n = int(0.18 * SR)
    th = ring(n, r.uniform(80, 190), r.uniform(25, 60), phase=r.uniform(0, 6.28)) * 0.5 + lp(r.standard_normal(n), r.uniform(200, 700)) * np.exp(-np.arange(n) / SR * 80) * 0.5
    return mix(0.25, [(r.uniform(0, 0.01), click(r.uniform(1500, 3200), r.uniform(500, 1000), 0.04, r, 0.5, 0.8)), (0.0, th)])


@ev("heartbeat", 6, -10, 16, "Heartbeat", vol=0.8)
def _(v, r):
    parts = []
    for k, (at, f, g) in enumerate(((0.0, 55, 1.0), (0.22, 48, 0.7))):
        n = int(0.3 * SR)
        x = ring(n, f * r.uniform(0.95, 1.08), 16) + 0.4 * lp(r.standard_normal(n), 250) * np.exp(-np.arange(n) / SR * 30)
        parts.append((at + r.uniform(-0.01, 0.01), x * g))
    return mix(0.7, parts)


@ev("light_buzz", 6, -11, 24, "Light buzzes", vol=0.9)
def _(v, r):
    d = r.uniform(1.2, 2.0)
    n = int(d * SR)
    f = 100 * r.uniform(0.98, 1.02)
    hum = sum(np.sin(2 * np.pi * f * k * np.arange(n) / SR + r.uniform(0, 6)) / k for k in (1, 2, 3, 5, 8))
    flick = env([(0, 1), (d * 0.3, 0.9), (d * 0.5, 0.2), (d * 0.6, 0.8), (d * 0.8, 0.1), (d, 0)], d, 0.01) * (0.7 + 0.3 * np.sign(lp(r.standard_normal(n), 25, 1)))
    return (hum + 0.5 * m.crackle(d, r, 3.0, 3500)) * flick


# ===================================================================== momolings (chicks)

def cheep(r, d, f, tl=0.4):
    x = voice(d, lambda t: f * (1 + 0.5 * np.sin(np.pi * t / d)), r, [(0, "i"), (d, "e")], tract_len=tl, rd=0.4, jitter=0.02, breath=0.05)
    return x / (np.std(x) + 1e-9) * env([(0, 0), (0.01, 1), (d * 0.6, 0.8), (d, 0)], d, 0.004)


@ev("momoling_squeak", 10, -12, 16, "Momoling cheeps", False, vol=0.8)  # cheeps sit above the tracker range
def _(v, r):
    parts, t = [], 0.0
    for k in range(r.integers(1, 4)):
        d = r.uniform(0.07, 0.14)
        parts.append((t, cheep(r, d, r.uniform(2400, 3600))))
        t += d + r.uniform(0.05, 0.12)
    return mix(t + 0.1, parts)


@ev("momoling_beg", 8, -12, 16, "Momolings beg", False, vol=0.8)
def _(v, r):
    parts, t = [], 0.0
    for k in range(r.integers(6, 11)):
        d = r.uniform(0.06, 0.11)
        parts.append((t, cheep(r, d, r.uniform(2800, 4000)) * (0.6 + 0.04 * k)))
        t += d + max(0.03, 0.12 - 0.01 * k) + r.uniform(0, 0.03)
    return mix(t + 0.1, parts)


@ev("momoling_angry", 6, -10, 16, "Momolings hiss", vol=0.9)
def _(v, r):
    d = r.uniform(0.5, 0.9)
    h = hiss_core(r, d, 0.8)
    h = hp(h, 3000)
    return mix(d + 0.05, [(0, h), (d * 0.3, syllable(r, 0.1, 2800, 2200, [(0, "e"), (0.1, "i")], tract_len=0.4, rd=0.1, jitter=0.04) * 0.2)])


@ev("momoling_hurt", 6, -9, 20, "Momoling squeals", False, vol=1.0)
def _(v, r):
    d = r.uniform(0.25, 0.4)
    x = voice(d, lambda t: 3400 - 900 * t / d, r, [(0, "e"), (d, "a")], tract_len=0.45, rd=0.2, jitter=0.04, sub=0.4)
    return x / (np.std(x) + 1e-9) * env([(0, 0), (0.01, 1), (d, 0)], d, 0.005)


@ev("momoling_scrabble", 8, -15, 10, "Tiny claws scrabble", vol=0.7)
def _(v, r):
    parts, t = [], 0.0
    for k in range(r.integers(8, 15)):
        parts.append((t, click(r.uniform(3000, 4800), 1000, 0.03, r, 0.3, r.uniform(0.3, 0.8))))
        t += r.uniform(0.02, 0.09)
    return mix(t + 0.1, parts)


@ev("momoling_mimic_step", 6, -15, 12, "Tiny footsteps", False, vol=0.7)
def _(v, r):
    parts, t = [], 0.0
    for k in range(r.integers(3, 5)):
        s = step_once("carpet", "walk", r, detune=1.5)
        parts.append((t, lp(s, 3500) * 0.6))
        t += 0.4 + r.uniform(-0.01, 0.01)
    parts.append((t + 0.05, cheep(r, 0.08, r.uniform(3000, 3600))))
    return mix(t + 0.3, parts)


@ev("ambient", 8, -18, 24, "Something breathes close by", vol=0.6)
def _(v, r):
    x = breath_pair(r, "wet" if v % 2 else "mouth", r.uniform(1.3, 1.9), r.uniform(1.8, 2.6), r.uniform(0.3, 0.7), 0.5)
    d = len(x) / SR
    g = voice(d, lambda t: 80 + 6 * np.sin(t * 2), r, [(0, "uh"), (d, "u")], rd=0.85, breath=0.5, fry=0.7, jitter=0.04, wander=0.03)
    g = g / (np.std(g) + 1e-9) * 0.05 * env([(0, 0), (d * 0.5, 1), (d, 0)], d, 0.05)
    return x + g[:len(x)] + m.creak(d, r, r.uniform(200, 500))[:len(x)] * 0.08


@ev("whisper", 8, -17, 14, "Something whispers", vol=0.7)
def _(v, r):
    parts, t = [], 0.0
    for k in range(r.integers(2, 4)):
        d = r.uniform(0.2, 0.4)
        v1, v2 = r.choice(["a", "e", "i", "o", "u", "ae", "uh"], 2)
        n = m.turbulence(d, r, 200, 7000, 0.3, 25)
        x = m.tract(n, glide([(0, str(v1)), (d, str(v2))], d), bws=(110, 150, 220, 300))
        h = m.turbulence(0.06, r, 2500, 8000, 0.2) * 0.6
        parts.append((t, x / (np.std(x) + 1e-9) * env([(0, 0), (0.04, 0.6), (d * 0.5, 1), (d, 0)], d, 0.02)))
        parts.append((t, h))
        t += d + r.uniform(0.04, 0.2)
    return mix(t + 0.1, parts)


@ev("laugh", 6, -14, 20, "Something laughs", True, vol=0.8)
def _(v, r):
    parts, t = [], 0.0
    f = r.uniform(190, 240)
    for k in range(r.integers(4, 7)):
        d = r.uniform(0.15, 0.24)
        x = voice(d, lambda tt, f=f, d=d: f * (1 - 0.25 * tt / d), r, [(0, "a"), (d, "uh")], rd=0.7, breath=0.3, fry=0.15, jitter=0.02, shimmer=0.1)
        parts.append((t, x / (np.std(x) + 1e-9) * env([(0, 0), (0.02, 1), (d, 0.1)], d, 0.01) * (1 - 0.1 * k)))
        t += d + r.uniform(0.16, 0.34)
        f *= r.uniform(0.9, 1.0)
        if k == 2 and r.random() < 0.6:                       # it breaks: she has to breathe in
            g = m.breath(r.uniform(0.2, 0.3), r, "mouth", True) * 0.6
            parts.append((t, g))
            t += len(g) / SR + 0.1
    return mix(t + 0.15, parts)


# ===================================================================== heard through walls, and in hard rooms

def muffled(x, r):
    """Through a wall: the highs go, the bass stays and the wall itself thumps."""
    # a wall also smears and shifts what it passes: each take a little slower or faster
    k = r.uniform(0.8, 1.25)
    x = np.interp(np.arange(int(len(x) * k)) / k, np.arange(len(x)), x)
    fc = r.uniform(300, 800)
    y = lp(x, fc, 4) * r.uniform(0.6, 1.0) + r.uniform(0.3, 0.7) * lp(x, r.uniform(110, 220), 2)
    # the wall rings a little by itself, a different note and moment each time (also keeps takes apart)
    t = np.arange(int(0.35 * SR)) / SR
    ph = r.uniform(0, 6.28)
    thump = np.sin(2 * np.pi * r.uniform(70, 150) * t + ph) * np.exp(-t * r.uniform(9, 20))
    at = int(r.uniform(0, 0.06) * SR)
    amp = r.uniform(0.15, 0.45) * float(np.max(np.abs(y)) + 1e-9)
    if at < len(y):
        n = min(len(thump), len(y) - at)
        y[at:at + n] += amp * thump[:n]
    return y


def ringing(x, r):
    """In a tiled stairwell: hard early reflections and a bright tail of about a second."""
    n = int(1.0 * SR)
    t = np.arange(n) / SR
    ir = hp(r.standard_normal(n), 1200) * np.exp(-t * 6.9 / r.uniform(0.7, 1.1)) * 0.25
    for dly, g in ((0.007, 0.5), (0.011, 0.4), (0.017, 0.33), (0.023, 0.27), (0.031, 0.2)):
        ir[int(dly * SR * r.uniform(0.9, 1.1))] += g
    ir[0] += 1.0
    nfft = 1 << int(np.ceil(np.log2(len(x) + n)))
    y = np.fft.irfft(np.fft.rfft(x, nfft) * np.fft.rfft(ir, nfft), nfft)[:len(x) + n]
    return y


WALL = ["scream", "stinger", "attack_scream", "screech", "hurt", "cry", "hiss_snap", "attack", "body_knock"] + \
       [f"step_{f}_{g}" for f in FLOORS for g in ("walk", "run")]
HARD = ["scream", "stinger", "attack_scream", "screech", "hurt", "hiss_snap", "attack", "body_knock", "step_tile_walk", "step_tile_run",
        "step_metal_walk", "step_metal_run", "step_concrete_walk", "step_concrete_run"]


# ===================================================================== registry

def subtitles_for(name):
    return EVENTS[name]["sub"]


def sound_key(name):
    return ("entity.momoling." + name[len("momoling_"):]) if name.startswith("momoling_") else ("entity.momo." + name)


def lang_key(name):
    return ("subtitles.backrooms.momoling." + name[len("momoling_"):]) if name.startswith("momoling_") else ("subtitles.backrooms.momo." + name)


def write_registry():
    sj = json.load(open(ROOT + "sounds.json"))
    lang = json.load(open(ROOT + "lang/en_us.json"))
    classic = json.load(open("tools/momo_classic_events.json"))
    for k in [k for k in sj if k.startswith("entity.momo.") or k.startswith("entity.momoling.")]:
        del sj[k]
    manifest = {}
    for name, e in EVENTS.items():
        sj[sound_key(name)] = {"subtitle": lang_key(name),
                               "sounds": [{"name": f"backrooms:momo/{name}{i + 1}", "attenuation_distance": e["att"], "volume": min(1.0, e["vol"])}
                                          for i in range(e["takes"])]}
        lang[lang_key(name)] = e["sub"]
        manifest[name] = dict(takes=e["takes"], peak=e["peak"], voiced=e["voiced"], vol=e["vol"], event=sound_key(name))
        for suf, group in (("muffled", WALL), ("ring", HARD)):
            if name not in group:
                continue
            vn = f"{name}_{suf}"
            sj[sound_key(vn)] = {"subtitle": lang_key(name),
                                 "sounds": [{"name": f"backrooms:momo/{vn}{i + 1}", "attenuation_distance": e["att"], "volume": min(1.0, e["vol"])}
                                            for i in range(e["takes"])]}
            manifest[vn] = dict(takes=e["takes"], peak=e["peak"] - (2 if suf == "muffled" else 0), voiced=False, vol=e["vol"], event=sound_key(vn))
    for k, v in classic.items():
        sj[k] = v
        lang[v["subtitle"]] = lang.get(v["subtitle"], "Momo makes a sound")
    # the den's own events play the new takes (same event ids, so the ambience code needs nothing but the three new ones)
    for key, name, sub in (("ambient.backrooms.den.hum", "den_hum", None), ("ambient.backrooms.den.breath", "den_breath", None),
                           ("ambient.backrooms.den.musicbox", "den_musicbox", None),
                           ("ambient.backrooms.den.nest", "nest_shift", "The nest shifts"),
                           ("ambient.backrooms.den.cluck", "den_cluck", "Momo clucks softly")):      # (the preening has its own takes: make_mill_audio.py)
        e = EVENTS[name]
        old = sj.get(key, {})
        subkey = old.get("subtitle", "subtitles.backrooms." + key.split("ambient.backrooms.")[1])
        if sub:
            lang[subkey] = sub
        sj[key] = {"subtitle": subkey, "sounds": [{"name": f"backrooms:momo/{name}{i + 1}", "attenuation_distance": e["att"], "volume": min(1.0, e["vol"])}
                                                  for i in range(e["takes"])]}
    json.dump(sj, open(ROOT + "sounds.json", "w"), indent=1, ensure_ascii=False)
    json.dump(lang, open(ROOT + "lang/en_us.json", "w"), indent=1, ensure_ascii=False)
    open(ROOT + "lang/en_us.json", "a").write("\n")
    json.dump({"events": sorted(v["event"] for v in manifest.values()), "classic": sorted(classic)},
              open(ROOT + "momo_sound_events.json", "w"), indent=1)
    json.dump(manifest, open("tools/momo_sound_manifest.json", "w"), indent=1)


def main():
    if "--registry" in sys.argv:
        write_registry()
        return
    only = sys.argv[1:]
    for name, e in EVENTS.items():
        if only and not any(o in name for o in only):
            continue
        for v in range(e["takes"]):
            r = rng_for(name + ("_b" if name == "footstep" else ""), v)
            x = e["fn"](v, r)
            m.save(f"{name}{v + 1}", x, e["peak"])
            if name in WALL:
                m.save(f"{name}_muffled{v + 1}", muffled(x, rng_for(name + "_muffled", v)), e["peak"] - 2)
            if name in HARD:
                m.save(f"{name}_ring{v + 1}", ringing(x, rng_for(name + "_ring", v)), e["peak"])
        print("made", name, e["takes"])
    if not only:
        write_registry()


if __name__ == "__main__":
    main()
