#!/usr/bin/env python3
"""Baylin's voice lines: the author's recordings (m4a) converted to mono Ogg Vorbis and added to sounds.json / lang. Not synthesised.

    python3 tools/convert_baylin_voice.py DIR     (DIR holds the four .m4a files named *Whattup_mud*, *Watchu_want*, *Trade_complete*, *He_leaves*)
"""
import glob, json, subprocess, sys, os

R = "src/main/resources/assets/backrooms/"
LINES = {"greeting": "Whattup_mud", "menu": "Watchu_want", "trade_done": "Trade_complete", "leave": "He_leaves"}
SUB = {"greeting": "Baylin: \"Whattup, mud\"", "menu": "Baylin: \"Watchu want?\"", "trade_done": "Baylin: \"Trade complete\"", "leave": "Baylin: \"He leaves\""}
src = sys.argv[1]
os.makedirs(R + "sounds/baylin", exist_ok=True)
snd = json.load(open(R + "sounds.json"))
lang = json.load(open(R + "lang/en_us.json"))
for k, pat in LINES.items():
    f = glob.glob(f"{src}/*{pat}*.m4a")[0]
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", f, "-ac", "1", "-ar", "44100", "-af", "loudnorm=I=-18:TP=-2", "-c:a", "libvorbis", "-q:a", "5", R + f"sounds/baylin/{k}.ogg"], check=True)
    snd[f"entity.baylin.{k}"] = {"subtitle": f"subtitles.backrooms.baylin.{k}", "sounds": [{"name": f"backrooms:baylin/{k}", "attenuation_distance": 24}]}
    lang[f"subtitles.backrooms.baylin.{k}"] = SUB[k]
json.dump(snd, open(R + "sounds.json", "w"), indent=1)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1, ensure_ascii=False)
