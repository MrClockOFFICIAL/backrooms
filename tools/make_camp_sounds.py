#!/usr/bin/env python3
"""The camps' sounds, synthesised: a tripwire's twang, cans rattling on it, the stash's lid (a steel
creak and a clank), a sleeping bag's rustle, a tin-can stove crackling, a road flare struck and hissing,
a slingshot's snap, a ball bearing's ping, a bottle bomb's bang and glass, duct tape tearing, a jolt on
waking, nails going in.

    python3 tools/make_camp_sounds.py
"""
import json

import numpy as np

src = open("tools/make_level1_sounds2.py").read()
exec(src[:src.index("# ---- the wall fittings")])                          # the helpers: t_, bp, slow, echo, tone, save

r = np.random.default_rng(1313)


def noise(n):
    return r.standard_normal(n)


t = t_(1.2)                                                                       # a taut rope plucked: a low twang that wobbles out
f = 110 * (1 + 0.04 * np.sin(2 * np.pi * 7 * t))
tw = (tone(f, t) + 0.5 * tone(f * 2.01, t) + 0.25 * tone(f * 3.02, t)) * np.exp(-t * 4) + bp(noise(len(t)), 800, 4000) * np.exp(-t * 60) * 0.5
save("block", "camp_tripwire", tw, 0.8)

t = t_(1.4)                                                                       # tin cans clattering against each other
x = np.zeros(len(t))
for s in np.cumsum(r.uniform(0.03, 0.14, 16)):
    if s > 1.2:
        break
    i, n = int(s * SR), 2600
    k = np.arange(n) / SR
    hit = sum(np.sin(2 * np.pi * fr * k) * np.exp(-k * d) for fr, d in ((r.uniform(1600, 2400), 30), (r.uniform(3500, 5200), 45), (r.uniform(6800, 8200), 70)))
    x[i:i + n] += (hit + bp(noise(n), 2000, 9000) * np.exp(-k * 90)) * r.uniform(0.4, 1.0)
save("block", "camp_cans", echo(x, ((0.11, 0.3), (0.27, 0.15))), 0.85)

t = t_(0.7)                                                                       # a steel lid: a creak up, then a clank
creak = bp(np.sign(np.sin(2 * np.pi * (60 + 40 * t) * t)) * (1 + 0.3 * noise(len(t))), 300, 2500) * (t < 0.45) * 0.5
k = np.maximum(t - 0.45, 0)
clank = (np.sin(2 * np.pi * 420 * k) + 0.6 * np.sin(2 * np.pi * 1130 * k)) * np.exp(-k * 18) * (t > 0.45)
save("block", "camp_stash_open", creak + clank, 0.8)
t = t_(0.5)
save("block", "camp_stash_close", (np.sin(2 * np.pi * 360 * t) + 0.7 * np.sin(2 * np.pi * 980 * t) + 0.4 * bp(noise(len(t)), 500, 4000)) * np.exp(-t * 14), 0.85)

t = t_(1.3)                                                                       # nylon rustling
save("block", "camp_sleeping_bag", bp(noise(len(t)), 1500, 9000) * slow(len(t), 18) ** 2 * np.minimum(1, (t[-1] - t) / 0.3), 0.6)

t = t_(2.5)                                                                       # a little fire crackling
x = bp(noise(len(t)), 100, 800) * 0.25
for s in r.uniform(0, 2.4, 28):
    i, n = int(s * SR), 300
    x[i:i + n] += bp(noise(n), 2000, 10000) * np.exp(-np.arange(n) / 40) * r.uniform(0.3, 1.2)
save("block", "camp_stove", x, 0.6)

t = t_(1.6)                                                                       # a flare struck: a scrape, then it catches with a fizz
scrape = bp(noise(len(t)), 1500, 7000) * (t < 0.15)
fizz = bp(noise(len(t)), 2500, 11000) * (t > 0.12) * np.minimum(1, (t - 0.12) / 0.1) * np.exp(-np.maximum(t - 0.5, 0) * 2.5)
save("item", "road_flare", scrape + fizz * 0.7, 0.8)
t = t_(2.0)
save("block", "camp_flare", bp(noise(len(t)), 2000, 10000) * (0.7 + 0.3 * slow(len(t), 10)) * np.minimum(1, t / 0.2) * np.minimum(1, (t[-1] - t) / 0.4), 0.5)

t = t_(0.35)                                                                      # a slingshot: a rubber snap and a whoosh
save("item", "slingshot", np.sin(2 * np.pi * 180 * t) * np.exp(-t * 40) + bp(noise(len(t)), 600, 3000) * np.exp(-((t - 0.08) * 25) ** 2) * 0.6, 0.8)
t = t_(0.5)                                                                       # a steel ball's ping off something hard
save("entity", "ball_bearing_hit", (np.sin(2 * np.pi * 3100 * t) + 0.5 * np.sin(2 * np.pi * 5200 * t)) * np.exp(-t * 12) + bp(noise(len(t)), 2000, 8000) * np.exp(-t * 200), 0.6)

t = t_(2.0)                                                                       # a bottle bomb: a bang, then glass and bolts raining down
bang = np.tanh(4 * bp(noise(len(t)), 40, 1500) * np.exp(-t * 7)) + np.sin(2 * np.pi * 55 * t) * np.exp(-t * 6)
glass = np.zeros(len(t))
for s in r.uniform(0.08, 1.6, 40):
    i, n = int(s * SR), 1200
    k = np.arange(n) / SR
    glass[i:i + n] += np.sin(2 * np.pi * r.uniform(3000, 7000) * k) * np.exp(-k * 60) * r.uniform(0.1, 0.4)
save("entity", "bottle_bomb_burst", echo(bang + glass), 0.95)

t = t_(0.8)                                                                       # duct tape torn off the roll
save("item", "duct_tape", bp(noise(len(t)), 800, 6000) * (0.5 + 0.5 * (np.sin(2 * np.pi * 90 * t) > 0)) * np.minimum(1, t / 0.03) * np.exp(-np.maximum(t - 0.5, 0) * 20), 0.7)

t = t_(2.2)                                                                       # waking with a start: a low swell and a sharp sting
swell = (tone(55 * (1 + 0.3 * t), t) + 0.5 * tone(82, t)) * np.minimum(1, t / 0.4) * np.exp(-t * 1.2)
sting = (tone(880, t) + tone(932, t)) * np.exp(-((t - 0.35) * 6) ** 2) * 0.4
save("block", "camp_wake", echo(swell + sting), 0.9)

t = t_(0.4)                                                                       # nails into a shoe: a crunch
save("block", "camp_spike_board", bp(noise(len(t)), 300, 3000) * np.exp(-t * 20) + np.sin(2 * np.pi * 200 * t) * np.exp(-t * 30) * 0.4, 0.8)

S = R + "sounds.json"
d = json.load(open(S))
reg = {
    "block.backrooms.camp.tripwire": ("block/camp_tripwire", "A tripwire twangs"), "block.backrooms.camp.cans": ("block/camp_cans", "Cans rattle on a tripwire"),
    "block.backrooms.camp.stash_open": ("block/camp_stash_open", "Stash opens"), "block.backrooms.camp.stash_close": ("block/camp_stash_close", "Stash shuts"),
    "block.backrooms.camp.sleeping_bag": ("block/camp_sleeping_bag", "Sleeping bag rustles"), "block.backrooms.camp.stove": ("block/camp_stove", "A little fire crackles"),
    "item.backrooms.road_flare": ("item/road_flare", "Flare struck"), "block.backrooms.camp.flare": ("block/camp_flare", "Flare hisses"),
    "item.backrooms.slingshot": ("item/slingshot", "Slingshot snaps"), "entity.backrooms.ball_bearing.hit": ("entity/ball_bearing_hit", "Ball bearing pings"),
    "entity.backrooms.bottle_bomb.burst": ("entity/bottle_bomb_burst", "Bottle bomb bursts"), "item.backrooms.duct_tape": ("item/duct_tape", "Duct tape tears"),
    "block.backrooms.camp.wake": ("block/camp_wake", "You wake with a start"), "block.backrooms.camp.spike_board": ("block/camp_spike_board", "Nails crunch"),
}
lang = json.load(open(R + "lang/en_us.json"))
for ev, (file, sub) in reg.items():
    key = "subtitles.backrooms." + ev.split(".", 2)[2]
    d[ev] = {"subtitle": key, "sounds": [{"name": "backrooms:" + file}]}
    lang[key] = sub
json.dump(d, open(S, "w"), indent=1)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1)
print("camp sounds")
