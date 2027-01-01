#!/usr/bin/env python3
"""Loot tables as Minecraft 26.3 writes them. The older form ("conditions": [{"condition": ...}], "functions": [{"function": ...}]) is
skipped without a word by the game, so everything drops always. Run it to turn any old ones into the new form; --check only looks."""
import glob, json, os, sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src/main/resources/data")
M = "minecraft:"


def term(c):
    c = dict(c); t = c.pop("condition")
    if t == M + "block_state_property": return {"type": M + "match_block", "blocks": c["block"], "state": c["properties"]}
    return {"type": t, **{k: new(v) for k, v in c.items()}}


def new(o):
    if isinstance(o, list): return [new(v) for v in o]
    if not isinstance(o, dict): return o
    out = {}
    for k, v in o.items():
        if k == "conditions" and isinstance(v, list):
            t = [term(c) if "condition" in c else new(c) for c in v]
            if t: out["condition"] = t[0] if len(t) == 1 else {"type": M + "all_of", "terms": t}
        elif k == "functions" and isinstance(v, list):
            f = [new({"type": q["function"], **{a: b for a, b in q.items() if a != "function"}}) if "function" in q else new(q) for q in v]
            if f: out["modifier"] = f[0] if len(f) == 1 else f
        else: out[k] = new(v)
    return out


if __name__ == "__main__":
    n = 0
    for f in glob.glob(ROOT + "/*/loot_table/**/*.json", recursive=True):
        a = json.load(open(f)); b = new(a)
        if a != b:
            n += 1
            if "--check" not in sys.argv:
                with open(f, "w") as h: json.dump(b, h, indent=1)
    print("old loot tables:", n)
    sys.exit(1 if n and "--check" in sys.argv else 0)
