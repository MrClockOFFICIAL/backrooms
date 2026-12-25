#!/usr/bin/env python3
"""The poolrooms' chlorine leak [24 Dec]: a valve letting go, and coughs. Synthesised with make_pool_maze_sounds.py's tools.

    python3 tools/make_pool_fog_sounds.py
"""
import os

exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "make_pool_maze_sounds.py")).read().split("\nn = int(38 * SR)")[0])
rng = np.random.default_rng(2412)
n = int(12 * SR)
t = np.arange(n) / SR
env = np.minimum(1, t / 2.5) ** 1.6 * np.minimum(1, (12 - t) / 3.5) ** 1.3
x = noise(n, 2600, 9500) * 0.5 * (0.85 + 0.15 * slow(n, 3)) + noise(n, 500, 1500) * 0.10 * (0.6 + 0.4 * slow(n, 1))
save("ambience", "pools_gas_hiss", room(x * env, 1.6, 6, 7500, 0.35)[:n], 0.45)
for k in range(3):
    m = int(1.5 * SR)
    y = np.zeros(m)
    for j, at in enumerate(((0.05, 0.42), (0.05, 0.36, 0.70), (0.05,))[k]):
        q = int(0.34 * SR)
        s = np.arange(q) / SR
        burst = noise(q, 300, 3800) * np.exp(-s * 26) + noise(q, 500, 1900) * 0.55 * np.exp(-((s - 0.09) / 0.07) ** 2)
        f0 = (150 - 14 * k) * (1 - 0.35 * s / 0.34)
        voice = np.sign(np.sin(2 * np.pi * np.cumsum(f0) / SR)) * np.exp(-((s - 0.06) / 0.05) ** 2)
        put(y, burst + bp(voice, 250, 1500) * 0.45, at, 1 - 0.18 * j)
    save("entity", f"cough_{k + 1}", y, 0.6)
S = R + "sounds.json"
d = json.load(open(S))
lang = json.load(open(R + "lang/en_us.json"))
for ev, files, s in (("ambient.backrooms.pools.gas_hiss", ["ambience/pools_gas_hiss"], "Something hisses"), ("entity.backrooms.cough", [f"entity/cough_{k}" for k in (1, 2, 3)], "Coughing")):
    key = "subtitles.backrooms." + ev.split(".", 2)[2]
    d[ev] = {"subtitle": key, "sounds": [{"name": "backrooms:" + f} for f in files]}
    lang[key] = s
lang["death.attack.backrooms.chlorine"] = "%1$s breathed the chlorine"
lang["death.attack.backrooms.chlorine.player"] = "%1$s breathed the chlorine while fighting %2$s"
json.dump(d, open(S, "w"), indent=1)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1)
