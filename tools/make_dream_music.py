#!/usr/bin/env python3
"""The Dreamworld's two songs, the author's own, brought down to a soft level and turned into the game's format.

    python3 tools/make_dream_music.py nothing_happened_here.mp3 you_me_and_her.mp3
"""
import json
import subprocess
import sys

R = "src/main/resources/assets/backrooms/"
NAMES = ["nothing_happened_here", "you_me_and_her"]

jobs = [subprocess.Popen(["ffmpeg", "-y", "-loglevel", "error", "-i", src, "-vn", "-map_metadata", "-1", "-af", "volume=-5dB", "-ar", "44100", "-c:a", "libvorbis", "-q:a", "4",
                          "-fflags", "+bitexact", "-flags:a", "+bitexact", R + f"sounds/music/dream_{name}.ogg"]) for src, name in zip(sys.argv[1:], NAMES)]
assert all(j.wait() == 0 for j in jobs)
f = R + "sounds.json"
j = json.load(open(f))
for name in NAMES:
    j[f"music.backrooms.dreamworld.{name}"] = {"sounds": [{"name": f"backrooms:music/dream_{name}", "stream": True}]}
json.dump(j, open(f, "w"), indent=1, ensure_ascii=False)
print("dream music done")
