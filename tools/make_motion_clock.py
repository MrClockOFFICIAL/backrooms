#!/usr/bin/env python3
"""Motion's own clock: a world clock `backrooms:motion` and a copy of the vanilla day timeline that runs on it, so Motion has its own
day and night (20 minutes round, shared by everyone, always running), not the overworld's.

    python3 tools/make_motion_clock.py
"""
import glob
import json
import zipfile

R = "src/main/resources/data/backrooms/"
jar = glob.glob(".gradle/loom-cache/minecraftMaven/net/minecraft/minecraft-merged-*/26.3/minecraft-merged-*-26.3.jar")[0]
day = json.loads(zipfile.ZipFile(jar).read("data/minecraft/timeline/day.json"))
day["clock"] = "backrooms:motion"
import os
os.makedirs(R + "world_clock", exist_ok=True)
os.makedirs(R + "timeline", exist_ok=True)
json.dump({}, open(R + "world_clock/motion.json", "w"))
json.dump(day, open(R + "timeline/motion_day.json", "w"), indent=2)
p = R + "dimension_type/level94.json"
dt = json.load(open(p))
dt["default_clock"] = "backrooms:motion"
dt["timelines"] = ["backrooms:motion_day"]
json.dump(dt, open(p, "w"), indent=2)
print("motion clock written")
