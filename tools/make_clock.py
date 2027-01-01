#!/usr/bin/env python3
"""The Clock Dimension's pieces (9 Dec, from the author's sketch of the "clock guys").

    python3 tools/make_clock.py

Writes: textures/block/shielded_anomalous_alloy.png and clock_crack.png (with their models, blockstates, item definitions and names),
textures/entity/clock_man.png (a 64 x 64 logical map drawn at 8x: mirrors ClockManModel), and the sounds block.backrooms.alloy_hum,
block.backrooms.crack_open and entity.backrooms.clock_man.tick (sounds/clock/*.ogg, sounds.json, subtitles).
The sandbox has no audio device: the sounds have never been heard.
"""
import json
import os
import subprocess
import tempfile
import wave

import numpy as np
from PIL import Image, ImageDraw

R = "src/main/resources/assets/backrooms/"
rng = np.random.default_rng(1209)
lang = json.load(open(R + "lang/en_us.json"))


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(obj, open(path, "w"), indent=1)


def block(name, title, im):
    os.makedirs(R + "textures/block", exist_ok=True)
    im.save(R + f"textures/block/{name}.png")
    w(R + f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{name}"}})
    w(R + f"blockstates/{name}.json", {"variants": {"": {"model": f"backrooms:block/{name}"}}})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/{name}"}})
    lang[f"block.backrooms.{name}"] = title


def noise(h, wd, scale, seed):
    r = np.random.default_rng(seed)
    g = r.random((max(2, h // scale + 2), max(2, wd // scale + 2))).astype(np.float32)
    return np.asarray(Image.fromarray((g * 255).astype(np.uint8)).resize((wd, h), Image.BICUBIC), dtype=np.float32) / 255


# (the Shielded Anomalous Alloy and what it leaves behind are drawn by tools/make_tunnels.py now)

# the clock guys' own textures are drawn by tools/make_clock_men.py
lang["entity.backrooms.clock_man"] = "Clock Guy"

# a loose sheet on a Lattice beam (the Lattice's papers; take it to read it): the Dreamworld's sheet, greyer
_p = Image.open(R + "textures/block/dream_paper.png").convert("RGBA")
_a = np.asarray(_p).astype(np.float32)
_a[..., :3] = _a[..., :3] * np.array([0.82, 0.82, 0.84], np.float32)
_p = Image.fromarray(_a.astype(np.uint8), "RGBA")
_p.save(R + "textures/block/lattice_paper.png")
_m = json.load(open(R + "models/block/dream_paper.json"))
_m["textures"] = {"particle": "backrooms:block/lattice_paper", "p": "backrooms:block/lattice_paper"}
w(R + "models/block/lattice_paper.json", _m)
w(R + "blockstates/lattice_paper.json", {"variants": {"": {"model": "backrooms:block/lattice_paper"}}})
w(R + "items/lattice_paper.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/lattice_paper"}})
lang["block.backrooms.lattice_paper"] = "Sheet on the Beam"
# a loose sheet in the Clockwork Suburbs (the Clock Dimension's papers, rdd/Lore place "clock"): the Dreamworld's sheet, warmer
_p = Image.open(R + "textures/block/dream_paper.png").convert("RGBA")
_a = np.asarray(_p).astype(np.float32)
_a[..., :3] = _a[..., :3] * np.array([0.98, 0.93, 0.78], np.float32)
Image.fromarray(np.clip(_a, 0, 255).astype(np.uint8), "RGBA").save(R + "textures/block/clock_paper.png")
_m = json.load(open(R + "models/block/dream_paper.json"))
_m["textures"] = {"particle": "backrooms:block/clock_paper", "p": "backrooms:block/clock_paper"}
w(R + "models/block/clock_paper.json", _m)
w(R + "blockstates/clock_paper.json", {"variants": {"": {"model": "backrooms:block/clock_paper"}}})
w(R + "items/clock_paper.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/clock_paper"}})
lang["block.backrooms.clock_paper"] = "Loose Sheet"
os.makedirs("src/main/resources/data/backrooms/loot_table/blocks", exist_ok=True)
w("src/main/resources/data/backrooms/loot_table/blocks/clock_paper.json", {"type": "minecraft:block", "pools": []})
w("src/main/resources/data/backrooms/loot_table/blocks/lattice_paper.json", {"type": "minecraft:block", "pools": []})

# ---------------------------------------------------------------- sounds
SR = 32000
OUT = R + "sounds/clock/"
os.makedirs(OUT, exist_ok=True)


def t_(n):
    return np.arange(n) / SR


def lp(x, hz, order=4):
    X = np.fft.rfft(x)
    fr = np.fft.rfftfreq(len(x), 1 / SR)
    return np.fft.irfft(X / (1 + (fr / hz) ** order), len(x))


def save(name, x, gain=0.7):
    x = x / (np.max(np.abs(x)) + 1e-9) * gain
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as fh:
        p = fh.name
    with wave.open(p, "wb") as wv:
        wv.setnchannels(1)
        wv.setsampwidth(2)
        wv.setframerate(SR)
        wv.writeframes((x * 32767).astype(np.int16).tobytes())
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", p, "-c:a", "libvorbis", "-q:a", "5", OUT + name + ".ogg"], check=True)
    os.remove(p)


# the alloy's hum: a low steady chord a little out of tune with itself, slow swell, fades at both ends so it can overlap itself
n = int(SR * 3.2)
t = t_(n)
hum = (np.sin(2 * np.pi * 96 * t) + 0.55 * np.sin(2 * np.pi * 144.7 * t + 1) + 0.3 * np.sin(2 * np.pi * 193.3 * t) + 0.12 * np.sin(2 * np.pi * 291 * t))
hum *= 0.8 + 0.2 * np.sin(2 * np.pi * 2.3 * t)
hum *= np.minimum(1, np.minimum(t / 0.5, (t[-1] - t) / 0.7))
save("alloy_hum", lp(hum, 700), 0.5)
# the crack opening: a dry crunch, a low drop, then a thin whine
n = int(SR * 1.6)
t = t_(n)
r = rng.standard_normal(n)
crunch = lp(r, 5000) * np.exp(-t / 0.06) * 1.0 + lp(r, 900) * np.exp(-t / 0.25) * 0.6
for k in range(7):                                                          # snapping pops
    at = int(SR * (0.02 + 0.07 * k + 0.03 * rng.random()))
    crunch[at:at + 160] += rng.standard_normal(160) * np.exp(-np.arange(160) / 40) * 0.6
drop = np.sin(2 * np.pi * (70 - 25 * t) * t) * np.exp(-t / 0.5)
whine = np.sin(2 * np.pi * (1800 + 500 * t) * t) * np.exp(-t / 0.5) * 0.06 * np.minimum(1, t / 0.2)
save("crack_open", lp(crunch + drop * 0.9 + whine, 6000), 0.8)
# a clock guy's tick: a small dry click, then a quieter echo of it
n = int(SR * 0.4)
t = t_(n)
tick = np.sin(2 * np.pi * 2300 * t) * np.exp(-t / 0.012) + 0.5 * np.sin(2 * np.pi * 3100 * t) * np.exp(-t / 0.008)
tick[int(SR * 0.19):] += (np.sin(2 * np.pi * 1800 * t) * np.exp(-t / 0.012))[:n - int(SR * 0.19)] * 0.45
save("tick", tick, 0.5)

d = json.load(open(R + "sounds.json"))
for key, sub, files, att in (("block.backrooms.alloy_hum", "Something hums", "clock/alloy_hum", 16), ("block.backrooms.crack_open", "A crack opens", "clock/crack_open", 24),
                             ("entity.backrooms.clock_man.tick", "A clock ticks", "clock/tick", 14)):
    d[key] = {"subtitle": "subtitles.backrooms." + key.split("backrooms.")[1], "sounds": [{"name": "backrooms:" + files, "attenuation_distance": att}]}
    lang["subtitles.backrooms." + key.split("backrooms.")[1]] = sub
json.dump(d, open(R + "sounds.json", "w"), indent=1)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1)
print("wrote the clock dimension's blocks, clock guy texture and sounds")
