#!/usr/bin/env python3
"""The pulsing blob and the thing inside it: a wet, low heartbeat (lub-dub), the blob bursting,
melting back down, and the three-legged thing's own voice: slow, deep, sludgy groans, a groan
when it's hurt, a long groan collapsing into slime when it dies, and slow sucking footsteps. All synthesised here.

    python3 tools/make_blob_sounds.py
"""
import json

import numpy as np

import make_momo_sounds as snd

SR = snd.SR
rng = np.random.default_rng(4242)
snd.OUT = "src/main/resources/assets/backrooms/sounds/blob"
t_axis, noise, band, drive, env_ad, reverb, place, save, formants, vowel_track, pulse_train = (
    snd.t_axis, snd.noise, snd.band, snd.drive, snd.env_ad, snd.reverb, snd.place, snd.save, snd.formants, snd.vowel_track, snd.pulse_train)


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


def groan(d, f0, f1, seq, rough=0.3, attack=0.35):
    """A slow, deep groan through a throat full of slime: a low buzz that sags in pitch, wobbles
    and catches, shaped into a moaning vowel, with sludge bubbling through it."""
    tt = t_axis(d)
    f = np.interp(tt, [0, d * 0.3, d], [f0, f0 * 1.04, f1])
    f = f * (1 + 0.025 * np.sin(2 * np.pi * 3.1 * tt) + 0.04 * band(noise(d), 1, 12) * rough)     # wobble, catches
    buzz = pulse_train(f) + 0.35 * noise(d) * (0.4 + 0.6 * rough)
    voice = formants(buzz, vowel_track(seq, d, bws=(130, 190, 260), gains=(1.0, 0.55, 0.25)))
    env = np.clip(tt / attack, 0, 1) * np.clip((d - tt) / (d * 0.35), 0, 1) ** 0.8
    voice = drive(band(voice, 35, 2200) * env, 1.8)
    sludge = bubbles(d, int(d * 9), 60, 190) * 0.55 * env + band(noise(d), 60, 400) * 0.15 * env
    return voice + sludge


def ambient(v):
    d = [3.6, 4.2, 3.2][v]
    x = groan(d, [72, 64, 80][v], [50, 44, 58][v], [["u", "o", "a", "o", "u"], ["o", "a", "u"], ["u", "a", "o", "u"]][v], rough=0.3 + 0.15 * v)
    save(f"walker_ambient{v + 1}", reverb(x, 1.6, 0.35, 1100), peak=0.85)


def hurt(v):
    g = groan(1.3, 95 + 10 * v, 58, ["a", "o", "u"], rough=0.7, attack=0.05)
    x = place(1.6, [(0.0, squelch(0.6, 120, 1400, 5, 1.1)), (0.05, g)])
    save(f"walker_hurt{v + 1}", reverb(x, 1.0, 0.3, 1400), peak=0.9)


def death():
    g = groan(4.4, 82, 30, ["a", "o", "u", "u"], rough=0.6, attack=0.1)
    x = place(5.6, [(0.0, g), (0.2, squelch(1.8, 90, 900, 1.6, 0.9)), (2.6, thump(0.8, 55, 22, 0.9)),
                    (2.9, bubbles(2.5, 30, 70, 260) * 0.8), (3.2, squelch(2.2, 80, 700, 1.4, 0.8))])
    save("walker_death", reverb(x, 1.8, 0.35, 1200), peak=0.95)


def step(v):
    """A slow, sludgy footstep: the foot sinking in, then pulling free with a suck."""
    x = place(0.9, [(0.0, squelch(0.4, 90, 900, 5, 1.0)), (0.0, thump(0.3, 60 + 8 * v, 32, 0.5) * 0.7),
                    (0.38, squelch(0.35, 180, 1600, 10, 0.6)), (0.45, bubbles(0.4, 5, 90, 240) * 0.5)])
    save(f"walker_step{v + 1}", reverb(x, 0.6, 0.2, 1500), peak=0.75)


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
        "entity.backrooms.slime_walker": "The Fisher Mill Lifeform",
        "subtitles.backrooms.slime_blob.heartbeat": "Something beats",
        "subtitles.backrooms.slime_blob.burst": "Blob bursts open",
        "subtitles.backrooms.slime_blob.melt": "Something melts down",
        "subtitles.backrooms.slime_walker.ambient": "Something groans, deep and wet",
        "subtitles.backrooms.slime_walker.hurt": "Something groans in pain",
        "subtitles.backrooms.slime_walker.death": "A long groan, collapsing into slime",
        "subtitles.backrooms.slime_walker.step": "Slow, sludgy footsteps",
    })
    with open(R + "lang/en_us.json", "w") as fh:
        fh.write(json.dumps(lang, indent=1, ensure_ascii=False))
