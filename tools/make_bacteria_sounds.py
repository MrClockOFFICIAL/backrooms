#!/usr/bin/env python3
"""The Bacteria's voice and body, built on the physical voice model in momo_voice.py.

Its voice is not an animal's and not a person's: air pushed through hollow growths (long, wide
resonating tubes, so low formants and a wet, reedy edge) by a rough, slowly wandering source with
real jitter, shimmer, breath, vocal fry and period doubling. The body is wire: stick-slip creaks,
tapping modes and scrapes. Everything is dry (the game puts the room around it).

Every cue gets 6 or more takes (more for the ones heard often), each from its own fixed seed and each
generated, never copied, shifted or looped from another.

Writes src/main/resources/assets/backrooms/sounds/bacteria/<cue><n>.ogg, the registry
src/main/resources/assets/backrooms/bacteria_voice.json (read by BacteriaSounds.java), tools/bacteria_sound_manifest.json
(read by check_bacteria_sounds.py), and patches sounds.json and lang/en_us.json (entity.bacteria.voice.*).

    python3 tools/make_bacteria_sounds.py            # everything
    python3 tools/make_bacteria_sounds.py howl       # only cues whose name contains "howl"
"""
import json
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(__file__))
import momo_voice as m
from momo_voice import SR, rng_for, tax, env, mix, lp, hp, bp, ring, click, resonator, crackle, glide, voice, turbulence

ROOT = "src/main/resources/assets/backrooms/"
OUT = ROOT + "sounds/bacteria/"
CUES = {}   # name -> dict(fn, takes, peak, att, reach, sub, voiced, howl)


def cue(name, takes=6, peak=-10.0, att=24, reach=24, sub="Something makes a sound", voiced=False):
    def deco(fn):
        CUES[name] = dict(fn=fn, takes=takes, peak=peak, att=att, reach=reach, sub=sub, voiced=voiced)
        return fn
    return deco


# ----------------------------------------------------------------------------- the voice

# the growths are tubes: long and wide, so every formant sits low
TUBE = 1.55
VOW2 = {  # four formants (Hz) before the tube scaling
    "hollow": (560, 980, 2300, 3300), "wide": (720, 1150, 2500, 3400), "narrow": (340, 1500, 2600, 3500),
    "wet": (450, 800, 2200, 3200), "gape": (800, 1300, 2600, 3500),
}
m.VOW.update(VOW2)


def howl_voice(d, r, f_pts, vowels, strain=0.5, rd=0.5, noise=0.25, fry=0.05, sub=0.2, tube=TUBE, tremor=0.03):
    """f_pts: [(t, Hz)] pitch contour. strain: roughness (jitter, shimmer, aspiration, period doubling)."""
    ts, fs = zip(*f_pts)
    f0 = lambda t: float(np.interp(t, ts, fs))
    y = voice(d, f0, r, vowels, rd=rd, tract_len=0.62,
              jitter=0.012 + 0.03 * strain, shimmer=0.06 + 0.12 * strain, wander=0.012 + 0.012 * strain,
              breath=0.10 + 0.4 * strain, fry=fry, sub=sub * strain, tremor=tremor)
    # growl of turbulence riding on it, a different noise per take
    y = y / (np.std(y) + 1e-9)
    y += noise * strain * turbulence(d, r, 150, 2600, 0.6, 14) / 0.25
    return y


def fade(x, a=0.03, b=0.08):
    x = x.copy()
    ka, kb = int(a * SR), int(b * SR)
    x[:ka] *= np.linspace(0, 1, ka)
    x[-kb:] *= np.linspace(1, 0, kb)
    return x


def pad(x, tail=0.05):
    return np.concatenate([x, np.zeros(int(tail * SR))])


def contour(r, pts, jit=0.05):
    """Points with each Hz moved by a random fraction, so no two takes share a contour."""
    return [(t, f * (1 + jit * r.standard_normal())) for t, f in pts]


def amp_env(d, pts, smooth=0.03):
    return env(pts, d, smooth)


# ----------------------------------------------------------------------------- howls

@cue("far_howl", 8, -14, 64, 110, "A distant howl", True)
def _(v, r):
    d = r.uniform(3.2, 5.0)
    p = contour(r, [(0, 70), (d * 0.25, r.uniform(130, 170)), (d * 0.5, r.uniform(150, 210)), (d * 0.8, r.uniform(95, 130)), (d, 70)], 0.06)
    y = howl_voice(d, r, p, [(0, "hollow"), (d * 0.4, "wide"), (d * 0.8, "hollow"), (d, "wet")], strain=0.45, fry=0.08)
    return fade(y * amp_env(d, [(0, 0), (d * 0.2, 0.8), (d * 0.5, 1.0), (d * 0.85, 0.5), (d, 0)], 0.1), 0.2, 0.4)


@cue("cut_howl", 6, -13, 48, 48, "A howl, cut short", True)
def _(v, r):
    d = r.uniform(0.7, 1.4)
    p = contour(r, [(0, 80), (d * 0.5, r.uniform(150, 200)), (d, r.uniform(180, 240))], 0.06)
    y = howl_voice(d, r, p, [(0, "hollow"), (d * 0.6, "gape"), (d, "wide")], strain=0.6)
    return fade(y * amp_env(d, [(0, 0), (d * 0.15, 1), (d, 0.9)], 0.02), 0.05, 0.015)


def hunt(level):
    def fn(v, r):
        d = r.uniform(1.4, 2.0) + 0.3 * level
        lo, hi = 110 + 35 * level, 250 + 60 * level
        p = contour(r, [(0, lo * 0.8), (d * 0.18, hi), (d * 0.6, hi * r.uniform(0.85, 1.05)), (d, lo)], 0.07)
        y = howl_voice(d, r, p, [(0, "gape"), (d * 0.3, "wide"), (d * 0.7, "gape"), (d, "wet")], strain=0.6 + 0.12 * level, rd=0.35,
                       fry=0.04, sub=0.35, tremor=0.05)
        return fade(y * amp_env(d, [(0, 0), (d * 0.1, 1), (d * 0.65, 0.9), (d, 0)], 0.04), 0.02, 0.2)
    return fn


for lvl in (1, 2, 3):
    cue(f"hunt_howl_{lvl}", 6, -8 + lvl, 64 + 16 * lvl, 64 + 16 * lvl, "The Bacteria howls", True)(hunt(lvl))


@cue("search_call", 6, -15, 40, 64, "Something calls out, low", True)
def _(v, r):
    d = r.uniform(1.1, 1.9)
    p = contour(r, [(0, 90), (d * 0.5, r.uniform(120, 160)), (d, r.uniform(85, 110))], 0.05)
    y = howl_voice(d, r, p, [(0, "hollow"), (d * 0.5, "wide"), (d, "hollow")], strain=0.3, noise=0.2)
    return fade(y * amp_env(d, [(0, 0), (d * 0.3, 0.8), (d * 0.7, 1), (d, 0)], 0.08), 0.1, 0.25)


@cue("mimic_cry", 6, -14, 24, 40, "A human-sounding cry", True)
def _(v, r):
    """A thin copy of someone's cry that is wrong: the pitch holds too steady, the vowel doesn't move, the end is cut."""
    d = r.uniform(0.9, 1.5)
    f = r.uniform(250, 340)
    p = [(0, f), (d * 0.3, f * 1.12), (d * 0.7, f * 0.98), (d, f * 0.92)]
    ts, fs = zip(*p)
    y = voice(d, lambda t: float(np.interp(t, ts, fs)), r, [(0, "e"), (d, "e")], rd=0.55, tract_len=0.9,
              jitter=0.004, shimmer=0.03, wander=0.003, breath=0.05)      # too clean
    return fade(y * amp_env(d, [(0, 0), (d * 0.1, 1), (d * 0.85, 0.8), (d, 0.5)], 0.02), 0.02, 0.01)


# ----------------------------------------------------------------------------- growls and breath

@cue("growl", 8, -14, 20, 24, "Something growls low", True)
def _(v, r):
    d = r.uniform(1.2, 2.4)
    f = r.uniform(48, 70)
    p = [(0, f), (d * 0.5, f * r.uniform(0.9, 1.15)), (d, f * 0.8)]
    y = howl_voice(d, r, p, [(0, "hollow"), (d, "wet")], strain=0.9, rd=0.2, fry=0.3, sub=0.8, noise=0.35, tremor=0.06)
    return fade(y * amp_env(d, [(0, 0), (d * 0.2, 1), (d * 0.8, 0.8), (d, 0)], 0.05), 0.08, 0.2)


@cue("search_growl", 6, -16, 20, 20, "Something growls, quietly", True)
def _(v, r):
    d = r.uniform(0.9, 1.7)
    f = r.uniform(55, 80)
    y = howl_voice(d, r, [(0, f), (d, f * 0.9)], [(0, "hollow"), (d, "wet")], strain=0.8, rd=0.25, fry=0.25, sub=0.6)
    return fade(y * amp_env(d, [(0, 0), (d * 0.3, 1), (d, 0)], 0.05), 0.08, 0.2)


@cue("sniff", 8, -22, 10, 10, "Something sniffs", False)
def _(v, r):
    n = r.integers(2, 5)
    parts, t = [], 0.0
    for i in range(n):
        d = r.uniform(0.09, 0.2)
        parts.append((t, m.breath(d, r, "nasal", True, 0.7) * r.uniform(0.6, 1.0)))
        t += d + r.uniform(0.05, 0.2)
    return mix(t + 0.05, parts)


@cue("intake", 6, -18, 12, 12, "Something draws a breath", False)
def _(v, r):
    d = r.uniform(0.9, 1.5)
    return m.breath(d, r, "mouth", True, 0.55)


@cue("breath", 8, -20, 12, 12, "Something breathes", False)
def _(v, r):
    i_d, e_d, gap = r.uniform(0.9, 1.4), r.uniform(1.3, 2.0), r.uniform(0.1, 0.5)
    inh = m.breath(i_d, r, "wet", True, 0.6) * 0.8
    exh = m.breath(e_d, r, "wet", False, 0.6)
    return mix(i_d + gap + e_d, [(0, inh), (i_d + gap, exh)])


# ----------------------------------------------------------------------------- attack, hurt, death

@cue("attack", 6, -7, 24, 24, "The Bacteria lashes out", True)
def _(v, r):
    d = r.uniform(0.35, 0.6)
    p = [(0, 160), (d * 0.2, r.uniform(280, 360)), (d, 140)]
    y = howl_voice(d, r, contour(r, p, 0.05), [(0, "gape"), (d, "wide")], strain=1.0, rd=0.3, noise=0.5, sub=0.4)
    sn = hp(r.standard_normal(int(d * SR)), 1500) * env([(0, 1), (0.04, 0.2), (d, 0)], d, 0.005) * 0.3
    return fade(y * amp_env(d, [(0, 0), (0.02, 1), (d * 0.7, 0.7), (d, 0)], 0.01) + sn, 0.004, 0.08)


@cue("hurt", 6, -9, 24, 32, "The Bacteria shrieks", True)
def _(v, r):
    d = r.uniform(0.45, 0.8)
    p = contour(r, [(0, 200), (d * 0.3, r.uniform(380, 480)), (d, 220)], 0.06)
    y = howl_voice(d, r, p, [(0, "narrow"), (d * 0.4, "gape"), (d, "wide")], strain=0.8, noise=0.35)
    return fade(y * amp_env(d, [(0, 0), (0.03, 1), (d * 0.7, 0.8), (d, 0)], 0.02), 0.01, 0.1)


@cue("death", 6, -9, 40, 48, "The Bacteria dies", True)
def _(v, r):
    d = r.uniform(1.8, 2.8)
    p = contour(r, [(0, 260), (d * 0.2, 330), (d * 0.6, 120), (d, 45)], 0.05)
    y = howl_voice(d, r, p, [(0, "gape"), (d * 0.4, "wide"), (d, "wet")], strain=0.85, fry=0.2, sub=0.6, noise=0.45)
    y += crackle(d, r, 0.8, 1500) * env([(0, 0), (d * 0.5, 0.3), (d, 0.9)], d, 0.1) * 1.2
    return fade(y * amp_env(d, [(0, 0), (0.05, 1), (d * 0.6, 0.7), (d, 0)], 0.08), 0.02, 0.4)


# ----------------------------------------------------------------------------- the body: wire, tile, panels

@cue("clicks", 8, -18, 16, 16, "Something clicks", False)
def _(v, r):
    n = int(r.integers(4, 12))
    t = 0.0
    parts = []
    for i in range(n):
        parts.append((t, m.click(f=r.uniform(1800, 3200), decay=r.uniform(500, 1100), d=0.05, r=r, noise_amt=0.25, gain=r.uniform(0.5, 1))))
        t += r.uniform(0.04, 0.25) * (1 + 0.3 * math.sin(i))
    return mix(t + 0.1, parts)


@cue("crawl", 6, -16, 24, 24, "Wire drags", False)
def _(v, r):
    d = r.uniform(0.9, 1.6)
    return m.hair_drag(d, r, "tile") * 0.6 + m.creak(d, r, None, 0.6) * 0.5


@cue("creak", 8, -17, 24, 24, "Something creaks", False)
def _(v, r):
    return m.creak(r.uniform(0.4, 1.2), r, r.uniform(180, 520), r.uniform(0.3, 0.8))


@cue("tile_scrape", 6, -15, 24, 24, "Something scrapes tile", False)
def _(v, r):
    d = r.uniform(0.5, 1.3)
    x = bp(r.standard_normal(int(d * SR)), 600, 5200) * env([(0, 0), (0.1, 1), (d * 0.7, 0.7), (d, 0)], d, 0.02)
    x *= 1 + 0.5 * m.smooth_noise(r, len(x), 25)
    return x + m.creak(d, r, r.uniform(250, 700), 0.8) * 0.4


@cue("panel_knock", 6, -14, 32, 32, "Something knocks on the ceiling", False)
def _(v, r):
    n = int(r.integers(1, 4))
    gap = r.uniform(0.25, 0.6)
    parts = []
    for i in range(n):
        f = r.uniform(180, 420)
        k = np.zeros(int(0.5 * SR))
        for mode, a in ((1, 1), (2.4, 0.5), (3.7, 0.25)):
            k += a * ring(len(k), f * mode * r.uniform(0.97, 1.03), r.uniform(10, 22))
        k += hp(r.standard_normal(len(k)), 2500) * np.exp(-tax(0.5) * 300) * 0.3
        parts.append((i * gap * r.uniform(0.85, 1.2), k * r.uniform(0.7, 1)))
    return mix(n * gap + 0.6, parts)


@cue("knock", 6, -13, 32, 32, "Something knocks", False)
def _(v, r):
    n = int(r.integers(2, 5))
    gap = r.uniform(0.3, 0.7)
    parts = []
    for i in range(n):
        f = r.uniform(110, 230)
        k = np.zeros(int(0.35 * SR))
        for mode, a in ((1, 1), (1.9, 0.6), (3.1, 0.3)):
            k += a * ring(len(k), f * mode * r.uniform(0.97, 1.03), r.uniform(18, 35))
        k += lp(r.standard_normal(len(k)), 1800) * np.exp(-tax(0.35) * 220) * 0.4
        parts.append((i * gap * r.uniform(0.9, 1.15), k * r.uniform(0.6, 1)))
    return mix(n * gap + 0.4, parts)


# ----------------------------------------------------------------------------- registry

def event_key(name):
    return "entity.bacteria.voice." + name


def write_registry():
    """One sound event per take (entity.bacteria.voice.<cue>_<n>), so the server picks the take and never repeats one back to back."""
    sj = json.load(open(ROOT + "sounds.json"))
    lang = json.load(open(ROOT + "lang/en_us.json"))
    for k in [k for k in sj if k.startswith("entity.bacteria.voice.")]:
        del sj[k]
    manifest, reg = {}, {}
    for name, e in CUES.items():
        lang["subtitles.backrooms.bacteria.voice." + name] = e["sub"]
        manifest[name] = dict(takes=e["takes"], peak=e["peak"], voiced=e["voiced"])
        takes = []
        for i in range(e["takes"]):
            key = f"entity.bacteria.voice.{name}_{i + 1}"
            sj[key] = {"subtitle": "subtitles.backrooms.bacteria.voice." + name,
                       "sounds": [{"name": f"backrooms:bacteria/{name}{i + 1}", "attenuation_distance": e["att"]}]}
            p = OUT + f"{name}{i + 1}.ogg"
            takes.append(dict(event=key, seconds=round(ogg_len(p), 3)))
        reg[name] = dict(reach=e["reach"], takes=takes)
    json.dump(sj, open(ROOT + "sounds.json", "w"), indent=1, ensure_ascii=False)
    json.dump(lang, open(ROOT + "lang/en_us.json", "w"), indent=1, ensure_ascii=False)
    open(ROOT + "lang/en_us.json", "a").write("\n")
    json.dump(reg, open(ROOT + "bacteria_voice.json", "w"), indent=1)
    json.dump(manifest, open("tools/bacteria_sound_manifest.json", "w"), indent=1)


def ogg_len(path):
    import subprocess
    out = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", path],
                         capture_output=True, text=True, check=True).stdout.strip()
    return float(out)


def main():
    if "--registry" in sys.argv:
        write_registry()
        return
    only = sys.argv[1:]
    for name, e in CUES.items():
        if only and not any(o in name for o in only):
            continue
        for v in range(e["takes"]):
            r = rng_for("bacteria_" + name, v)
            x = e["fn"](v, r)
            m.save(f"{name}{v + 1}", x, e["peak"], out=OUT)
        print("made", name, e["takes"])
    if not only:
        write_registry()


if __name__ == "__main__":
    main()
