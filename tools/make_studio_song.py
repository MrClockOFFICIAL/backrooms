#!/usr/bin/env python3
"""The song the Studio's loudspeakers very rarely play, "Do You Like Air Conditioning" (the author's own, theirs to ship [ANSWER 23 Dec]), and the noise of the room full of
air conditioners. Not heard by ear here: there is no audio device.

    python3 tools/make_studio_song.py [the song as an mp3]        (from the repository root; without the mp3 only the room's noise is made again)
"""
import json
import os
import subprocess
import sys

import numpy as np

sys.path.insert(0, os.path.join(os.path.dirname(__file__), "acoustics"))
import make_studio_rooms as M
import room as ac

A = "src/main/resources/assets/backrooms/"
COLD = ac.Room(15, 15, 5.0, "plaster", floor="wood", ceiling="plaster", clutter=0.35)


def cold(t, d):
    """Some thirty of them: compressors a little apart from one another, so they beat, and the air."""
    x = M.band(M.noise(d), 90, 1400) * 0.34 * M.slow(t, 0.05, 0.12) + M.band(M.noise(d), 1400, 6000) * 0.07
    for f, a, p in ((49.2, 0.10, 0.0), (50.0, 0.12, 1.0), (50.7, 0.08, 2.1), (58.9, 0.06, 0.4)):
        x = x + sum(a * w * np.sin(2 * np.pi * f * k * t + p * k) for k, w in ((1, 1), (2, 0.8), (3, 0.3), (5, 0.12)))
    return x


if __name__ == "__main__":
    M.rng = np.random.default_rng(6118)
    M.loop("cold_loop", cold, 20, 0.45, COLD, 0.35)
    if len(sys.argv) > 1:
        subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", sys.argv[1], "-vn", "-map_metadata", "-1", "-ar", "44100", "-ac", "2", "-c:a", "libvorbis", "-q:a", "4", A + "sounds/music/studio_air_conditioning.ogg"], check=True)
    p = A + "sounds.json"
    d = json.load(open(p))
    d["ambient.backrooms.studio.cold"] = {"sounds": [{"name": "backrooms:studio/cold_loop", "stream": True}]}
    d["music.backrooms.studio.air_conditioning"] = {"subtitle": "subtitles.backrooms.studio.air_conditioning", "sounds": [{"name": "backrooms:music/studio_air_conditioning", "stream": True}]}
    open(p, "w").write(json.dumps(d, indent=1, ensure_ascii=False))
    p = A + "lang/en_us.json"
    d = json.load(open(p))
    d["subtitles.backrooms.studio.air_conditioning"] = "Music, from the loudspeakers"
    open(p, "w").write(json.dumps(d, indent=1, ensure_ascii=False))
