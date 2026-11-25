#!/usr/bin/env python3
"""The rift and the flickering wallpaper:

  * the Electromagnetic Sensitive Block: an iron casing wound with copper coils, an amethyst crystal in
    the middle, a cyan indicator (texture, model, item, recipe, loot table, pickaxe tag);
  * the rift: a thin, jagged, light-blue glowing crack, three blocks tall (bottom, middle and top parts,
    tapering to points at the ends), shimmering;
  * flickering wallpaper: each of Level 0's ten papers (and its baseboard, for the bottom block) with a
    flicker over it: dark blinks, jumps, a band of static;
  * their sounds: the rift tearing open, its hum, going through, a fizzle when there's no room; the
    flickering wallpaper's buzz.

    python3 tools/make_rift.py
"""
import json
import os
import subprocess
import tempfile
import wave

import numpy as np
from PIL import Image

R = "src/main/resources/assets/backrooms/"
D = "src/main/resources/data/"
rng = np.random.default_rng(1414)


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as fh:
        json.dump(obj, fh, indent=1)


def save_png(name, a, frames=1, frametime=2, interpolate=False):
    path = R + f"textures/block/{name}.png"
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).save(path)
    if frames > 1:
        w(path + ".mcmeta", {"animation": {"frametime": frametime, "interpolate": interpolate}})


lang = json.load(open(R + "lang/en_us.json"))

# ----------------------------------------------------------------------------- the Electromagnetic Sensitive Block
P = 32
y, x = np.mgrid[0:P, 0:P].astype(float)


def casing():
    a = np.zeros((P, P, 4))
    a[..., :3] = (88, 92, 100)
    a[..., 3] = 255
    a[..., :3] += rng.normal(0, 5, (P, P, 1))
    edge = (x < 2) | (x > P - 3) | (y < 2) | (y > P - 3)
    a[edge, :3] = (60, 62, 70)
    for cx, cy in ((3, 3), (P - 4, 3), (3, P - 4), (P - 4, P - 4)):
        a[np.hypot(x - cx, y - cy) < 1.2, :3] = (150, 154, 160)               # rivets
    return a


side = casing()
for yy in range(6, 26, 2):                                                     # copper windings
    m = (np.abs(y - yy) < 0.8) & (x > 4) & (x < P - 5)
    side[m, :3] = (200, 110, 60) if yy % 4 else (170, 90, 48)
side[(np.abs(x - 16) < 2) & (np.abs(y - 3.5) < 1.2), :3] = (90, 230, 240)       # the indicator
save_png("electromagnetic_sensitive_block_side", side)
top = casing()
r = np.hypot(x - 15.5, y - 15.5)
for rr in (11, 9, 7):
    top[np.abs(r - rr) < 0.8, :3] = (200, 110, 60)
cry = (np.abs(x - 15.5) + np.abs(y - 15.5) * 0.7) < 5
top[cry, :3] = (170, 110, 230)
top[cry & (x < 15) & (y < 15), :3] = (220, 180, 255)
save_png("electromagnetic_sensitive_block_top", top)
m = "backrooms:block/electromagnetic_sensitive_block"
w(R + "models/block/electromagnetic_sensitive_block.json", {"parent": "minecraft:block/cube_column",
                                                            "textures": {"side": m + "_side", "end": m + "_top"}})
w(R + "blockstates/electromagnetic_sensitive_block.json", {"variants": {"axis=x": {"model": m}, "axis=z": {"model": m, "y": 90}}})
w(R + "items/electromagnetic_sensitive_block.json", {"model": {"type": "minecraft:model", "model": m}})
lang["block.backrooms.electromagnetic_sensitive_block"] = "Electromagnetic Sensitive Block"
w(D + "backrooms/loot_table/blocks/electromagnetic_sensitive_block.json", {"type": "minecraft:block", "pools": [
    {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "backrooms:electromagnetic_sensitive_block"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
w(D + "backrooms/recipe/electromagnetic_sensitive_block.json", {"type": "minecraft:crafting_shaped", "category": "redstone",
                                                               "pattern": ["ICI", "ARA", "ICI"],
                                                               "key": {"I": "minecraft:iron_ingot", "C": "minecraft:copper_ingot", "A": "minecraft:amethyst_shard", "R": "minecraft:redstone_block"},
                                                               "result": {"id": "backrooms:electromagnetic_sensitive_block", "count": 1}})
pk = D + "minecraft/tags/block/mineable/pickaxe.json"
t = json.load(open(pk))
if "backrooms:electromagnetic_sensitive_block" not in t["values"]:
    t["values"].append("backrooms:electromagnetic_sensitive_block")
w(pk, t)

# ----------------------------------------------------------------------------- the rift
RP, F = 32, 12
H = RP * 3
yy, xx = np.mgrid[0:H, 0:RP].astype(float)                                    # yy = 0 at the top of the whole crack
k = np.arange(H)
path = 16 + 2.2 * np.sin(k / 9.0) + 1.4 * np.sin(k / 3.7 + 1) + np.cumsum(rng.normal(0, 0.25, H))
path = 16 + (path - path.mean()) * 0.8
taper = np.clip(np.minimum(k, H - 1 - k) / 26.0, 0, 1) ** 0.7                 # pointed ends
frames = []
for f in range(F):
    ph = f / F * 2 * np.pi
    width = (2.8 + 0.7 * np.sin(k / 5 + ph)) * taper
    d = np.abs(xx - path[:, None])
    core = np.clip(1 - d / np.maximum(width[:, None], 0.01), 0, 1)
    glow = np.clip(1 - d / (width[:, None] * 3 + 1.5), 0, 1) ** 1.5 * taper[:, None]
    a = np.zeros((H, RP, 4))
    bright = 0.85 + 0.15 * np.sin(k / 4 - ph * 2)[:, None]
    a[..., 0] = (120 + 135 * core) * bright
    a[..., 1] = (215 + 40 * core) * bright
    a[..., 2] = 255
    a[..., 3] = np.clip(core * 255 + glow * 170, 0, 255)
    frames.append(a)
for part, (y0, name) in enumerate(((2 * RP, "rift_bottom"), (RP, "rift_middle"), (0, "rift_top"))):
    sheet = np.concatenate([fr[y0:y0 + RP] for fr in frames], 0)
    save_png(name, sheet, F, 2, True)
    mdl = {"textures": {"t": f"backrooms:block/{name}", "particle": f"backrooms:block/{name}"}, "ambientocclusion": False,
           "elements": [{"from": [0, 0, 8], "to": [16, 16, 8], "shade": False, "light_emission": 15,
                         "faces": {"north": {"uv": [0, 0, 16, 16], "texture": "#t"}, "south": {"uv": [0, 0, 16, 16], "texture": "#t"}}}]}
    w(R + f"models/block/{name}.json", mdl)
w(R + "blockstates/rift.json", {"variants": {f"axis={a},part={p}": {"model": f"backrooms:block/{n}"} | ({"y": 90} if a == "z" else {})
                                             for a in ("x", "z") for p, n in enumerate(("rift_bottom", "rift_middle", "rift_top"))}})
lang["block.backrooms.rift"] = "Rift"
w(D + "backrooms/loot_table/blocks/rift.json", {"type": "minecraft:block", "pools": []})

# ----------------------------------------------------------------------------- flickering wallpaper
GF = 16
G = 64
gy, gx = np.mgrid[0:G, 0:G].astype(float)
over = []
for f in range(GF):
    a = np.zeros((G, G, 4))
    a[..., 3] = ((gy % 4) < 1) * 6                                           # faint scanlines, always
    if f in (5, 6, 12):                                                        # it blinks dark
        a[..., 3] = 150 if f != 6 else 90
    elif f in (8, 14):                                                         # a band of static
        band = (np.abs(gy - (20 if f == 8 else 44)) < 7)
        n = rng.random((G, G))
        a[band, :3] = (n[band] * 255)[:, None]
        a[band, 3] = 170
    elif f == 10:                                                              # the paper jumps: a bright smear sideways
        band = (np.abs(gy - 30) < 10)
        a[band, :3] = (255, 240, 190)
        a[band, 3] = 70
    over.append(a)
save_png("flicker_overlay", np.concatenate(over, 0), GF, 2, False)
PAPERS = ["", "_dots", "_floral", "_floral_stripe", "_grasscloth", "_damask", "_argyle", "_pinstripe", "_trellis", "_stained"]
variants = {}
for i, suf in enumerate(PAPERS):
    paper = f"backrooms:block/level0_wallpaper{suf}"
    for lower in (True, False):
        name = f"flickering_wallpaper_{i}{'_lower' if lower else ''}"
        tex = paper + "_baseboard" if lower else paper
        faces = {d: {"uv": [0, 0, 16, 16], "texture": "#side" if d not in ("up", "down") else "#top"} for d in ("north", "south", "east", "west", "up", "down")}
        ofaces = {d: {"uv": [0, 0, 16, 16], "texture": "#over"} for d in ("north", "south", "east", "west")}
        w(R + f"models/block/{name}.json", {"textures": {"side": tex, "top": paper, "over": "backrooms:block/flicker_overlay", "particle": paper},
                                           "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": faces},
                                                        {"from": [-0.02, -0.0, -0.02], "to": [16.02, 16, 16.02], "faces": ofaces, "shade": False}]})
        variants[f"lower={'true' if lower else 'false'},theme={i}"] = {"model": f"backrooms:block/{name}"}
w(R + "blockstates/flickering_wallpaper.json", {"variants": variants})
w(R + "items/flickering_wallpaper.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/flickering_wallpaper_0"}})
lang["block.backrooms.flickering_wallpaper"] = "Flickering Wallpaper"
w(R + "lang/en_us.json", lang)
print("rift, sensitive block, flickering wallpaper")

# ----------------------------------------------------------------------------- sounds
SR = 32000


def t_(sec):
    return np.arange(int(sec * SR)) / SR


def bp(sig, lo, hi):
    X = np.fft.rfft(sig)
    fr = np.fft.rfftfreq(len(sig), 1 / SR)
    g = 1 / (1 + (lo / np.maximum(fr, 1)) ** 4) / (1 + (fr / hi) ** 4)
    return np.fft.irfft(X * g, len(sig))


def save(folder, name, sig, gain=0.9):
    sig = sig / (np.max(np.abs(sig)) + 1e-9) * gain
    os.makedirs(R + "sounds/" + folder, exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as fh:
        path = fh.name
    with wave.open(path, "wb") as wv:
        wv.setnchannels(1); wv.setsampwidth(2); wv.setframerate(SR)
        wv.writeframes((sig * 32767).astype(np.int16).tobytes())
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", path, "-c:a", "libvorbis", "-q:a", "4", R + f"sounds/{folder}/{name}.ogg"], check=True)
    os.remove(path)


t = t_(2.4)                                                                    # tearing open: crackling, a rising tear, a deep whump
crack = np.zeros(len(t))
for s0 in rng.uniform(0, 1.6, 60):
    i, n = int(s0 * SR), 220
    crack[i:i + n] += bp(rng.standard_normal(n), 2500, 11000) * np.exp(-np.arange(n) / 30) * rng.uniform(0.3, 1)
tear = bp(rng.standard_normal(len(t)), 300, 4000) * np.clip(t / 1.2, 0, 1) ** 2 * (t < 1.4)
whump = np.sin(2 * np.pi * (60 - 20 * np.clip(t - 1.3, 0, 1)) * t) * np.exp(-np.maximum(t - 1.3, 0) * 3) * (t > 1.3)
save("block", "rift_open", crack * 0.6 + tear * 0.5 + whump, 0.95)
t = t_(3.0)                                                                    # its hum: low and electric, shimmering
hum = np.sin(2 * np.pi * 110 * t) * 0.5 + np.sin(2 * np.pi * 220.7 * t) * 0.25 + np.sin(2 * np.pi * 1760 * t + np.sin(2 * np.pi * 3 * t)) * 0.06
hum *= (0.7 + 0.3 * np.sin(2 * np.pi * 0.7 * t)) * np.minimum(1, t / 0.4) * np.minimum(1, (t[-1] - t) / 0.4)
save("block", "rift_hum", hum, 0.5)
t = t_(1.4)                                                                    # through it: a whoosh, sucked in and blown out
wh = bp(rng.standard_normal(len(t)), 200, 6000) * np.sin(np.pi * t / t[-1]) ** 2 + np.sin(2 * np.pi * (300 + 900 * t) * t) * 0.15 * np.sin(np.pi * t / t[-1])
save("block", "rift_travel", wh, 0.85)
t = t_(0.5)                                                                    # a fizzle: zap, and smoke
save("block", "rift_fizzle", bp(rng.standard_normal(len(t)), 1500, 9000) * np.exp(-t * 9) + np.sign(np.sin(2 * np.pi * 120 * t)) * np.exp(-t * 14) * 0.3, 0.7)
t = t_(0.9)                                                                    # a bad fluorescent: buzz, click, buzz
buzz = np.sign(np.sin(2 * np.pi * 120 * t)) * 0.4 + bp(rng.standard_normal(len(t)), 2000, 7000) * 0.2
gate = ((t > 0.05) & (t < 0.35)) | ((t > 0.45) & (t < 0.8))
save("block", "flickering_wallpaper", bp(buzz * gate, 100, 5000), 0.55)

S = R + "sounds.json"
d = json.load(open(S))
reg = {"block.backrooms.rift.open": ("block/rift_open", "A rift tears open"), "block.backrooms.rift.hum": ("block/rift_hum", "A rift hums"),
       "block.backrooms.rift.travel": ("block/rift_travel", "Through the rift"), "block.backrooms.rift.fizzle": ("block/rift_fizzle", "Sensitive block fizzles"),
       "block.backrooms.flickering_wallpaper": ("block/flickering_wallpaper", "Wallpaper flickers")}
lang = json.load(open(R + "lang/en_us.json"))
for ev, (file, sub) in reg.items():
    key = "subtitles.backrooms." + ev.split(".", 2)[2]
    d[ev] = {"subtitle": key, "sounds": [{"name": "backrooms:" + file}]}
    lang[key] = sub
json.dump(d, open(S, "w"), indent=1)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1)
print("sounds")
