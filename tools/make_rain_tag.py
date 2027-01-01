"""Puts our blocks on the game's list of what stops rain (data/minecraft/tags/block/blocks_motion_no_leaves.json).

The list of which they are comes from the game itself: RainClientTest works it out from every block's shape by the game's own old rule and
writes it to solid_blocks.txt in the folder the game runs in, and says if the tag is out of date.

    python3 tools/make_rain_tag.py path/to/solid_blocks.txt
"""
import json, sys

names = sorted(set(open(sys.argv[1]).read().split()))
assert names and all(n.startswith("backrooms:") for n in names)
open("src/main/resources/data/minecraft/tags/block/blocks_motion_no_leaves.json", "w").write(json.dumps({"values": names}, indent=1) + "\n")
print(len(names), "blocks stop rain")
