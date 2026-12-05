#!/usr/bin/env python3
"""Builds the Ouroboros Sector's construction-sound library into the mod's resources.

    python3 tools/site_audio/build_library.py            (from the repository root)

Every take is generated fresh from the physical models (a fixed seed per kind and take, so a rebuild gives the same files) and baked into
its distance variants: nt / nh = in the same room (a small boxed-in space / a big garage floor), mt / mh = across the hall (same two),
f = far off in the building, m = behind a wall. The game picks the variant from the real distance, the blocks in the way and the room round
the listener. Writes the sounds (assets/backrooms/sounds/site/), their events (sounds.json), the subtitles (lang) and site_takes.json: for
each kind, its class, its relative loudness and the length of each take (the game reads it to know what there is).
"""
import concurrent.futures as cf
import json
import os
import sys
import zlib

import numpy as np

sys.path.insert(0, os.path.dirname(__file__))
from dsp import *
import impacts as im
import motors as mo
import space as sp

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
RES = os.path.join(ROOT, "src/main/resources/assets/backrooms/")
OUT = RES + "sounds/site/"
RATE = {"nt": 44100, "nh": 44100, "mt": 32000, "mh": 32000, "f": 24000, "m": 16000}
V_ALL = ("nt", "nh", "mt", "mh", "f", "m")
V_LONG = ("nh", "mh", "f", "m")

# kind: (class, takes, gain, subtitle, generator(rng, take_index) -> mono array, loop?)
K = {
    "hit_wood": ("hit", 10, 0.80, "hammering", lambda r, i: im.hit_nail(r, r.uniform(0.8, 1.0), seat=r.random())),
    "hit_plate": ("hit", 8, 1.00, "hammering", lambda r, i: im.hit_plate(r, r.uniform(0.7, 1.0))),
    "hit_beam": ("hit", 5, 1.00, "hammering", lambda r, i: im.hit_plate(r, r.uniform(0.7, 1.0), size="beam")),
    "hit_pipe": ("hit", 8, 0.95, "hammering", lambda r, i: im.hit_pipe(r, r.uniform(0.7, 1.0))),
    "hit_sledge": ("hit", 6, 1.00, "hammering", lambda r, i: im.hit_concrete(r, r.uniform(0.8, 1.0), "sledge")),
    "hit_chisel": ("hit", 6, 0.85, "hammering", lambda r, i: im.hit_concrete(r, r.uniform(0.7, 1.0), "chisel")),
    "pipe_drop": ("once", 5, 0.90, "clatter", lambda r, i: im.pipe_drop(r)),
    "tool_drop": ("once", 5, 0.60, "clatter", lambda r, i: im.tool_drop(r)),
    "chain": ("once", 5, 0.70, "clatter", lambda r, i: im.chain_rattle(r, r.uniform(1.8, 3.2))),
    "scaffold": ("once", 5, 0.85, "clatter", lambda r, i: im.scaffold_clank(r)),
    "slap": ("once", 4, 0.80, "clatter", lambda r, i: im.sheet_slap(r)),
    "board_drop": ("once", 5, 0.90, "clatter", lambda r, i: im.board_drop(r)),
    "drill_concrete": ("session", 4, 0.90, "drilling", lambda r, i: mo.drill(r, "concrete", r.uniform(5, 12))),
    "drill_wood": ("session", 3, 0.85, "drilling", lambda r, i: mo.drill(r, "wood", r.uniform(4, 9))),
    "drill_metal": ("session", 3, 0.85, "drilling", lambda r, i: mo.drill(r, "metal", r.uniform(4, 9))),
    "driver": ("session", 3, 0.80, "drilling", lambda r, i: mo.driver(r)),
    "circ_saw": ("session", 3, 0.95, "sawing", lambda r, i: mo.circular_saw(r, (2.0, 3.0, 4.5)[i % 3])),
    "grinder": ("session", 3, 0.95, "grinding", lambda r, i: mo.angle_grinder(r, r.uniform(5, 10))),
    "hand_saw": ("session", 3, 0.70, "sawing", lambda r, i: mo.hand_saw(r, int(r.integers(8, 16)))),
    "welding": ("session", 3, 0.70, "welding", lambda r, i: mo.welding(r, r.uniform(5, 10))),
    "compressor": ("session", 3, 0.80, "machinery", lambda r, i: mo.compressor(r, r.uniform(10, 22))),
    "generator": ("bed", 2, 0.60, None, lambda r, i: mo.generator(r, 30.0)),
    "vent": ("bed", 2, 0.50, None, lambda r, i: mo.vent(r, 28.0)),
    "hum": ("bed", 1, 0.35, None, lambda r, i: mo.hum(r, 26.0)),
}


def build(kind, i):
    cls, n, gain, sub, gen = K[kind]
    r = np.random.default_rng(zlib.crc32(f"{kind}/{i}".encode()))
    x = gen(r, i)
    loop = cls == "bed"
    codes = V_LONG if cls in ("session", "bed") else V_ALL
    if not loop:
        x = trim(x, 1e-3, 0.1)
    vs = sp.variants(x, r, codes, loop=loop)
    peak = max(float(np.abs(v).max()) for v in vs.values())
    ref = float(np.abs(vs["nh"]).max())
    scale = min(0.85 / (ref + 1e-9), 0.86 / (peak + 1e-9))        # (headroom: Vorbis overshoots the peaks it's given by a few per cent)
    size = 0
    for c, v in vs.items():
        p = f"{OUT}{kind}_{i:02d}_{c}.ogg"
        to_ogg(p, v * scale, None, q=3, rate=RATE[c])           # (not normalised: the levels between the variants are the point)
        size += os.path.getsize(p)
    return kind, i, len(x) / SR, size


def main():
    os.makedirs(OUT, exist_ok=True)
    for f in os.listdir(OUT):
        os.remove(OUT + f)
    jobs = [(k, i) for k, spec in K.items() for i in range(spec[1])]
    res = {}
    total = 0
    with cf.ProcessPoolExecutor(max_workers=4) as ex:
        futs = [ex.submit(build, k, i) for k, i in jobs]
        for f in cf.as_completed(futs):
            k, i, sec, size = f.result()
            res[(k, i)] = sec
            total += size
    manifest = {"baked_db": sp.REL_DB, "variants": {"hit": list(V_ALL), "once": list(V_ALL), "session": list(V_LONG), "bed": list(V_LONG)}, "kinds": {}}
    for k, (cls, n, gain, sub, gen) in K.items():
        manifest["kinds"][k] = {"cls": cls, "gain": gain, "takes": [round(res[(k, i)], 2) for i in range(n)]}
    json.dump(manifest, open(RES + "site_takes.json", "w"), indent=1)
    S = RES + "sounds.json"
    d = json.load(open(S))
    for key in [key for key in d if key.startswith("site.")]:
        del d[key]
    for k, (cls, n, gain, sub, gen) in K.items():
        for i in range(n):
            for c in (V_ALL if cls in ("hit", "once") else V_LONG):
                e = {"sounds": [{"name": f"backrooms:site/{k}_{i:02d}_{c}"}]}
                if sub and c in ("nt", "nh", "mt", "mh"):
                    e["subtitle"] = f"subtitles.backrooms.site.{sub}"
                d[f"site.{k}.{i:02d}.{c}"] = e
    json.dump(d, open(S, "w"), indent=1)
    L = RES + "lang/en_us.json"
    lang = json.load(open(L))
    lang.update({"subtitles.backrooms.site.hammering": "Hammering", "subtitles.backrooms.site.clatter": "Something clatters", "subtitles.backrooms.site.drilling": "Drilling",
                 "subtitles.backrooms.site.sawing": "Sawing", "subtitles.backrooms.site.grinding": "Grinding", "subtitles.backrooms.site.welding": "Torch crackles",
                 "subtitles.backrooms.site.machinery": "Machinery runs"})
    json.dump(lang, open(L, "w"), indent=1)
    n_files = len(os.listdir(OUT))
    print(f"{len(jobs)} takes, {n_files} files, {total / 1e6:.1f} MB")


if __name__ == "__main__":
    main()
