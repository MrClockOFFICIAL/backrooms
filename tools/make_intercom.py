#!/usr/bin/env python3
"""Level 0's intercom speakers: a beige PA box with a slotted grille, on a little wall bracket; the PA's chime;
and the four tracks it plays (converted from the MP3s given, to streamed Ogg Vorbis).

    python3 tools/make_intercom.py <folder with the mp3s>
"""
import glob
import json
import os
import subprocess
import sys
import tempfile
import wave

import numpy as np

sys.path.insert(0, "tools")
from modelkit import R, ROT, Sheet, box, model, scaled_display, solid, w

S = Sheet("intercom_speaker", grid=4, px=32)
beige = S.cell("beige", solid((206, 196, 160), 8, 0.15, felt=0.03))


def grille(f, rng, p):
    a = solid((190, 180, 146), 6, 0.1)(f, rng, p)
    y, x = np.mgrid[0:p, 0:p]
    slots = ((y % 5) < 2) & (x > 3) & (x < p - 4) & (y > 3) & (y < p - 4)
    a[slots, :3] = (40, 38, 34)
    return a


gr = S.cell("grille", grille)
dark = S.cell("dark", solid((70, 68, 62), 6))
S.save()
m = model("intercom_speaker", S, [
    box((3, 4, 13), (13, 12, 16), {"north": gr, "south": beige, "east": beige, "west": beige, "up": beige, "down": beige}),
    box((2.6, 3.6, 12.6), (13.4, 4.2, 16), dark), box((2.6, 11.8, 12.6), (13.4, 12.4, 16), dark),
    box((7, 12.4, 14.5), (9, 14, 16), dark)])
w(R + "blockstates/intercom_speaker.json", {"variants": {f"facing={f}": {"model": m} | ({"y": y} if y else {}) for f, y in ROT.items()}})
w(R + "models/item/intercom_speaker.json", {"parent": m, "display": scaled_display(1.5)})
w(R + "items/intercom_speaker.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/intercom_speaker"}})
lang = json.load(open(R + "lang/en_us.json"))
lang["block.backrooms.intercom_speaker"] = "Intercom Speaker"

# the music: streamed, stereo
src = sys.argv[1] if len(sys.argv) > 1 else "."
names = {"All_that_follows_is_true": "all_that_follows_is_true", "Furnished_Dead_End": "furnished_dead_end",
         "Old_Home_Not_Yet_Built": "old_home_not_yet_built", "Still_Life": "still_life", "Sealed_Away": "sealed_away", "Furniture_Lament": "furniture_lament", "Pipes": "pipes", "Childishly_fresh_eyes": "childishly_fresh_eyes", "Heavenly_windows": "heavenly_windows", "Into_each_others_eyes": "into_each_others_eyes", "warm_nights": "warm_nights"}
titles = {"all_that_follows_is_true": "All That Follows Is True", "furnished_dead_end": "Furnished Dead End",
          "old_home_not_yet_built": "Old Home Not Yet Built", "still_life": "Still Life", "sealed_away": "Sealed Away", "furniture_lament": "Furniture Lament", "pipes": "Pipes", "childishly_fresh_eyes": "Childishly Fresh Eyes", "heavenly_windows": "Heavenly Windows", "into_each_others_eyes": "Into Each Other's Eyes", "warm_nights": "Warm Nights"}
os.makedirs(R + "sounds/music", exist_ok=True)
for f in glob.glob(os.path.join(src, "*.mp3")):
    for key, out in names.items():
        if key in os.path.basename(f):
            subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", f, "-vn", "-c:a", "libvorbis", "-q:a", "3", R + f"sounds/music/intercom_{out}.ogg"], check=True)
            d = float(subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", R + f"sounds/music/intercom_{out}.ogg"],
                                     capture_output=True, text=True).stdout)
            print(out, round(d * 20), "ticks")

# the chime: two soft tones and a breath of static, like a PA coming on
SR = 32000
t = np.arange(int(1.6 * SR)) / SR
rng = np.random.default_rng(77)
tone = lambda fr, t0: np.sin(2 * np.pi * fr * (t - t0)) * np.exp(-np.maximum(t - t0, 0) * 3) * (t >= t0)
chime = tone(659, 0.08) * 0.6 + tone(523, 0.5) * 0.6 + rng.standard_normal(len(t)) * 0.03 * np.exp(-t * 2)
chime = chime / np.max(np.abs(chime)) * 0.6
with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as fh:
    path = fh.name
with wave.open(path, "wb") as wv:
    wv.setnchannels(1); wv.setsampwidth(2); wv.setframerate(SR)
    wv.writeframes((chime * 32767).astype(np.int16).tobytes())
subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", path, "-c:a", "libvorbis", "-q:a", "4", R + "sounds/block/intercom_chime.ogg"], check=True)
os.remove(path)

S2 = R + "sounds.json"
d = json.load(open(S2))
for out in names.values():
    ev = f"music.backrooms.intercom.{out}"
    d[ev] = {"subtitle": f"subtitles.backrooms.intercom.{out}", "sounds": [{"name": f"backrooms:music/intercom_{out}", "stream": True}]}
    lang[f"subtitles.backrooms.intercom.{out}"] = f"The intercom plays: {titles[out]}"
d["block.backrooms.intercom.chime"] = {"subtitle": "subtitles.backrooms.intercom.chime", "sounds": [{"name": "backrooms:block/intercom_chime"}]}
lang["subtitles.backrooms.intercom.chime"] = "The intercom chimes"
json.dump(d, open(S2, "w"), indent=1)
w(R + "lang/en_us.json", lang)
print("intercom done")
