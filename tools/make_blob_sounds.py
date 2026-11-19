#!/usr/bin/env python3
"""The pulsing blob and the thing inside it: a wet, low heartbeat (lub-dub), the blob bursting,
melting back down, and the three-legged thing's gurgling breath, squelching hurt, collapse and
wet footsteps. All synthesised here.

    python3 tools/make_blob_sounds.py
"""
import json

import numpy as np

import make_momo_sounds as snd

SR = snd.SR
rng = np.random.default_rng(4242)
snd.OUT = "src/main/resources/assets/backrooms/sounds/blob"
t_axis, noise, band, drive, env_ad, reverb, place, save = (
    snd.t_axis, snd.noise, snd.band, snd.drive, snd.env_ad, snd.reverb, snd.place, snd.save)


def thump(d, f0, f1, wet=0.25):
    """A low, soft thud with a little wet smack on top."""
    tt = t_axis(d)
    f = np.interp(tt, [0, d], [f0, f1])
    body = np.sin(2 * np.pi * np.cumsum(f) / SR) * env_ad(len(tt), 0.006, 14)
    smack = band(noise(d), 150, 1200) * env_ad(len(tt), 0.002, 40) * wet
    return body + smack


def squelch(d, lo=250, hi=2500, rate=18, amt=1.0):
    """A wet squish: band noise, pulsing like it's being squeezed, closing down."""
    tt = t_axis(d)
    x = band(noise(d), lo, hi) * (0.6 + 0.4 * np.sin(2 * np.pi * rng.uniform(25, 45) * tt) ** 2)
    sweep = band(noise(d), lo * 0.5, hi * 0.4)
    return (x + sweep * 0.6) * env_ad(len(tt), 0.01, rate) * amt


def bubbles(d, n, lo=180, hi=500):
    """Gloopy bubbles: little rising blips."""
    parts = []
    for _ in range(n):
        bd = rng.uniform(0.03, 0.08)
        tt = t_axis(bd)
        f0 = rng.uniform(lo, hi)
        f = f0 * (1 + 1.4 * tt / bd)
        b = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.sin(np.pi * tt / bd) ** 2
        parts.append((rng.uniform(0, max(0.01, d - bd)), b * rng.uniform(0.4, 1)))
    return place(d, parts)


def heartbeat():
    x = place(0.75, [(0.0, thump(0.32, 62, 38, 0.3)), (0.24, thump(0.28, 54, 34, 0.2) * 0.7)])
    save("heartbeat", reverb(band(x, 25, 1800), 0.5, 0.15, 900), peak=0.95)


def burst():
    tear = band(noise(0.9), 300, 4000) * (rng.random(int(0.9 * SR)) < 0.08) * 3       # tearing crackle
    tear = band(tear, 200, 3500) * env_ad(len(tear), 0.02, 4)
    x = place(1.6, [(0.0, tear), (0.1, squelch(0.8, 150, 2200, 4, 1.4)), (0.15, thump(0.5, 70, 30, 0.6) * 1.2),
                    (0.5, bubbles(1.0, 14, 150, 420) * 0.5), (0.7, squelch(0.5, 300, 2000, 8, 0.5))])
    save("burst", reverb(drive(x, 1.5), 0.9, 0.25, 2500), peak=0.95)


def melt():
    x = place(2.6, [(0.0, squelch(1.6, 100, 900, 1.5, 0.8)), (0.2, bubbles(2.2, 26, 120, 380)), (1.4, squelch(1.0, 120, 800, 3, 0.6))])
    save("melt", reverb(x, 1.0, 0.3, 1500), peak=0.85)


def ambient(v):
    d = 2.2
    tt = t_axis(d)
    breath = band(noise(d), 120, 900) * (0.5 - 0.5 * np.cos(2 * np.pi * tt / d * (1 + v % 2)))      # in, out
    gurgle = bubbles(d, 18 + 6 * v, 90, 260)
    x = breath * 0.7 + gurgle * 0.8 + band(noise(d), 40, 120) * 0.3
    save(f"walker_ambient{v + 1}", reverb(drive(x, 1.3), 0.9, 0.3, 1200), peak=0.8)


def hurt(v):
    x = place(0.7, [(0.0, squelch(0.45, 200, 2500, 9, 1.2)), (0.02, thump(0.3, 90 + 15 * v, 45, 0.5)), (0.2, bubbles(0.4, 6, 200, 500) * 0.6)])
    save(f"walker_hurt{v + 1}", reverb(x, 0.6, 0.2, 2200), peak=0.9)


def death():
    x = place(2.4, [(0.0, squelch(1.0, 150, 2000, 3, 1.2)), (0.3, thump(0.6, 60, 25, 0.8)), (0.6, thump(0.5, 50, 22, 0.9) * 0.9),
                    (0.8, bubbles(1.5, 22, 110, 350) * 0.7), (1.0, squelch(1.2, 100, 900, 2.5, 0.7))])
    save("walker_death", reverb(drive(x, 1.4), 1.2, 0.3, 1800), peak=0.95)


def step(v):
    x = place(0.4, [(0.0, squelch(0.25, 200, 1800, 16, 1.0)), (0.0, thump(0.18, 75 + 10 * v, 40, 0.4) * 0.6)])
    save(f"walker_step{v + 1}", reverb(x, 0.4, 0.15, 2000), peak=0.75)


if __name__ == "__main__":
    heartbeat()
    burst()
    melt()
    for v in range(3):
        ambient(v)
        step(v)
    for v in range(2):
        hurt(v)
    death()
    R = "src/main/resources/assets/backrooms/"
    sj = json.load(open(R + "sounds.json"))
    def ev(name, files, sub, dist=16):
        sj[name] = {"subtitle": sub, "sounds": [{"name": f"backrooms:blob/{f}", "attenuation_distance": dist} for f in files]}
    ev("entity.slime_blob.heartbeat", ["heartbeat"], "subtitles.backrooms.slime_blob.heartbeat", 20)
    ev("entity.slime_blob.burst", ["burst"], "subtitles.backrooms.slime_blob.burst", 32)
    ev("entity.slime_blob.melt", ["melt"], "subtitles.backrooms.slime_blob.melt", 24)
    ev("entity.slime_walker.ambient", [f"walker_ambient{i}" for i in (1, 2, 3)], "subtitles.backrooms.slime_walker.ambient", 24)
    ev("entity.slime_walker.hurt", ["walker_hurt1", "walker_hurt2"], "subtitles.backrooms.slime_walker.hurt")
    ev("entity.slime_walker.death", ["walker_death"], "subtitles.backrooms.slime_walker.death", 24)
    ev("entity.slime_walker.step", [f"walker_step{i}" for i in (1, 2, 3)], "subtitles.backrooms.slime_walker.step", 16)
    with open(R + "sounds.json", "w") as fh:
        fh.write(json.dumps(sj, indent=2) + "\n")
    lang = json.load(open(R + "lang/en_us.json"))
    lang.update({
        "entity.backrooms.slime_blob": "Pulsing Blob",
        "entity.backrooms.slime_walker": "The Thing in the Blob",
        "subtitles.backrooms.slime_blob.heartbeat": "Something beats",
        "subtitles.backrooms.slime_blob.burst": "Blob bursts open",
        "subtitles.backrooms.slime_blob.melt": "Something melts down",
        "subtitles.backrooms.slime_walker.ambient": "Wet gurgling breath",
        "subtitles.backrooms.slime_walker.hurt": "Slime squelches",
        "subtitles.backrooms.slime_walker.death": "Something collapses into slime",
        "subtitles.backrooms.slime_walker.step": "Wet footsteps",
    })
    with open(R + "lang/en_us.json", "w") as fh:
        fh.write(json.dumps(lang, indent=1, ensure_ascii=False))
