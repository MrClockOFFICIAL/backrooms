#!/usr/bin/env python3
"""The sounds of the Poolrooms' six floors [23 Dec], synthesised with make_pool_maze_sounds.py's tools: the atriums' long, long echo, the falling water, the two lowest floors, the
rooms that needed one of their own, and what comes through a floor from the one above it: a dull thud and nothing clearer.

    python3 tools/make_pool_floor_sounds.py
"""
import os

exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "make_pool_maze_sounds.py")).read().split("\nn = int(38 * SR)")[0])
rng = np.random.default_rng(2312)
n = int(26 * SR)
T = np.arange(n) / SR
fall = lambda lo, hi, a: noise(n, lo, hi) * a * (0.9 + 0.1 * slow(n, 5))


def notes(which, sec, y):
    """An organ pipe's note: a few harmonics that swell and sink, and the breath of it."""
    for s, f in which:
        t = t_(sec)
        env = np.sin(np.pi * t / sec) ** 0.6
        put(y, (sum(np.sin(2 * np.pi * f * m * t + m) * a for m, a in ((1, 1), (2, 0.35), (3, 0.25), (5, 0.08))) + noise(len(t), f * 2, f * 9) * 0.12) * env, s)
    return y


L = {}
L["atrium"] = room(drops(n, 8, 500, 1500, 0.8) + fall(120, 700, 0.03) + noise(n, 40, 140) * 0.03 * (0.6 + 0.4 * slow(n, 0.3)), 7.5, 16, 3800, 0.88)
L["waterfall"] = room(fall(150, 5200, 0.16) + bubbles(n, 420, 180, 1400) * 0.06, 4.5, 11, 7000, 0.5)
L["undercroft"] = room(drops(n, 12, 300, 800, 0.6) + hum(n, 50, 0.10) + hum(n, 100, 0.05) + noise(n, 50, 200) * 0.03, 2.2, 5, 1800, 0.7)
L["deep"] = room(noise(n, 28, 90) * 0.12 * (0.5 + 0.5 * slow(n, 0.25)) + drops(n, 5, 260, 620, 0.6) + hum(n, 50, 0.04), 5.5, 12, 900, 0.85)
L["open_air"] = bp(noise(n, 150, 900) * 0.06 * (0.55 + 0.45 * slow(n, 0.35)) + bubbles(n, 40, 600, 2000) * 0.006, 120, 1800)
L["greenhouse"] = room(drops(n, 14, 1200, 2600, 0.35) + noise(n, 200, 1100) * 0.02, 1.2, 4, 7000, 0.4)
sa = np.zeros(n)
for _ in range(90):
    put(sa, noise(int(0.02 * SR), 900, 6000) * np.exp(-t_(0.02) * 220), rng.uniform(0, 25.5), rng.uniform(0.1, 0.9))
L["sauna"] = bp(sa + noise(n, 70, 320) * 0.05, 60, 5000)
L["ice"] = room(hum(n, 100, 0.05) + noise(n, 2500, 7000) * 0.008 * (0.5 + 0.5 * slow(n, 0.4)) + drops(n, 3, 1800, 3200, 0.3), 1.6, 3, 9000, 0.6)
L["organ"] = room(notes([(0.5, 43.6), (5, 65.4), (9.5, 49), (13, 32.7), (17.5, 58.3), (20, 41.2)], 6.2, np.zeros(n)) * 0.5 + bubbles(n, 25, 90, 300) * 0.03 + noise(n, 40, 200) * 0.02, 4.8, 9, 1500, 0.7)
L["underwater"] = bp(room(noise(n, 40, 260) * 0.09 * (0.6 + 0.4 * slow(n, 0.5)) + bubbles(n, 26, 160, 600) * 0.08, 1.4, 3, 700, 0.7), 30, 620)
L["whirlpools"] = room(bubbles(n, 900, 250, 1900) * 0.07 + fall(200, 1500, 0.04), 0.9, 3, 5000, 0.45)
L["lift"] = room(hum(n, 100, 0.09) + noise(n, 200, 700) * 0.012, 0.5, 2, 2500, 0.4)
L["counter"] = room(hum(n, 120, 0.05) + noise(n, 300, 2400) * 0.01 + drops(n, 6, 900, 1500, 0.3), 1.0, 4, 5000, 0.45)
gain = {"waterfall": 0.75, "open_air": 0.22, "greenhouse": 0.3, "sauna": 0.35, "ice": 0.22, "underwater": 0.4, "lift": 0.2, "counter": 0.2, "organ": 0.6, "deep": 0.45, "undercroft": 0.42}
for k, x in L.items():
    save("ambience", "pools_" + k, x, gain.get(k, 0.5), loop=True)
m = 3 * SR
for k in range(3):
    x = np.zeros(m)
    for s in ((0.1,), (0.1, 0.7), (0.1, 0.55, 1.4))[k]:
        put(x, thud(36 + 5 * k, 0.8), s, rng.uniform(0.6, 1))
    save("ambience", f"pools_overhead_{k + 1}", bp(room(x, 0.8, 5, 160, 0.6), 24, 130), 0.5)

S = R + "sounds.json"
d = json.load(open(S))
lang = json.load(open(R + "lang/en_us.json"))
sub = {"atrium": "An enormous echo", "waterfall": "Water falls a long way", "undercroft": "Pumps hum, pipes drip", "deep": "Dark water", "open_air": "Air moves", "greenhouse": "Leaves drip", "sauna": "A stove ticks",
       "ice": "Cold hums", "organ": "Pipes sound", "underwater": "Water, overhead", "whirlpools": "Whirlpools bubble", "lift": "A lift hums", "counter": "A fridge hums"}
reg = {"ambient.backrooms.pools." + k: (["ambience/pools_" + k], v, True) for k, v in sub.items()}
reg["ambient.backrooms.pools.overhead"] = ([f"ambience/pools_overhead_{k}" for k in (1, 2, 3)], "Something thuds, a floor up", False)
for ev, (files, s, stream) in reg.items():
    key = "subtitles.backrooms." + ev.split(".", 2)[2]
    d[ev] = {"subtitle": key, "sounds": [{"name": "backrooms:" + f, "stream": stream} for f in files]}
    lang[key] = s
json.dump(d, open(S, "w"), indent=1)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1)
print(len(reg), "sounds")
