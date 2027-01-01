#!/usr/bin/env python3
"""The Reality Displacement Device's own sounds, synthesised, one hum for each era of machine:

  hum_1    scrap: a rattling mains buzz with a loose plate in it       hum_2   laboratory: a steady low motor and a fan
  hum_3    precision: a quiet pure tone, slightly beating              hole    the black, held open: air being pulled in, nothing in it above 400 Hz
  start    relays, then everything winding up                          open    a falling drop, then the room's air going
  close    the air coming back, and a clap                             seal    the same the wrong way round, longer
  alarm    two tones of an old siren                                   burst   the ring letting go
  spark    a short arc                                                 through going in: every sound sliding down and stopping
  out      something coming through from the other side                 boot_1..3  each computer waking up

    python3 tools/make_gate_sounds.py          (writes sounds/block/gate/*.ogg, sounds.json and the subtitles)
"""
import json, os, subprocess, tempfile, wave
import numpy as np

R = "src/main/resources/assets/backrooms/"
SR = 44100
rng = np.random.default_rng(1230)


def t(s): return np.arange(int(s * SR)) / SR


def band(x, lo, hi, soft=.25):
    """Keeps lo to hi (Hz), with soft edges."""
    f = np.fft.rfftfreq(len(x), 1 / SR)
    g = 1 / (1 + (f / hi) ** (2 / soft)) if hi else 1
    if lo: g = g * (1 - 1 / (1 + (f / lo) ** (2 / soft)))
    return np.fft.irfft(np.fft.rfft(x) * g, len(x))


def noise(s, lo, hi): return (lambda y: y / (np.std(y) + 1e-9))(band(rng.standard_normal(int(s * SR)), lo, hi))


def fade(x, a, r):
    e = np.ones(len(x)); na, nr = int(a * SR), int(r * SR)
    if na: e[:na] = np.sin(np.linspace(0, np.pi / 2, na)) ** 2
    if nr: e[-nr:] *= np.cos(np.linspace(0, np.pi / 2, nr)) ** 2
    return x * e


def sweep(f): return np.sin(2 * np.pi * np.cumsum(f) / SR)


def put(x, at, y, v=1.0):
    i = int(at * SR); n = min(len(y), len(x) - i)
    if n > 0: x[i:i + n] += y[:n] * v


def clunk(f, d=.12): u = t(d); return (np.sin(2 * np.pi * f * u) + .6 * np.sin(2 * np.pi * f * 2.76 * u)) * np.exp(-u * 45) + .7 * noise(d, 800, 5000) * np.exp(-u * 160)


def room(x, s=1.2, wet=.25):
    ir = noise(s, 80, 3500) * np.exp(-t(s) * 5 / s)
    n = len(x) + len(ir); y = np.fft.irfft(np.fft.rfft(x, n) * np.fft.rfft(ir, n), n)
    x = np.pad(x, (0, len(ir))); return x + wet * y / (np.max(np.abs(y)) + 1e-9) * np.max(np.abs(x))


def save(name, x, peak=.75):
    x = x - np.mean(x); x = x / (np.max(np.abs(x)) + 1e-9) * peak
    x = fade(x, .004, .02)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as fh: path = fh.name
    with wave.open(path, "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes((x * 32767).astype(np.int16).tobytes())
    os.makedirs(R + "sounds/block/gate", exist_ok=True)
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", path, "-c:a", "libvorbis", "-q:a", "4", R + f"sounds/block/gate/{name}.ogg"], check=True)
    os.remove(path)


# the hums: played every 2 seconds, 2.6 long, so that each fades into the next
u = t(2.6)
buzz = sum(np.sin(2 * np.pi * 60 * k * u + k) / k ** .8 for k in (1, 2, 3, 4, 6, 9, 13))
plate = np.zeros(len(u))
for k in np.arange(0, 2.5, 1 / 15): put(plate, k + rng.random() * .012, clunk(620 + rng.random() * 60, .05), .3 + .4 * rng.random())
save("hum_1", fade(buzz * (1 + .15 * np.sin(2 * np.pi * 1.5 * u)) + .5 * plate + .25 * noise(2.6, 200, 2500), .5, .6), .55)
save("hum_2", fade(np.sin(2 * np.pi * 50 * u) + .5 * np.sin(2 * np.pi * 100 * u) + .22 * np.sin(2 * np.pi * 296 * u) + .35 * noise(2.6, 120, 900), .5, .6), .5)
save("hum_3", fade(np.sin(2 * np.pi * 82 * u) + .8 * np.sin(2 * np.pi * 82.5 * u) + .12 * np.sin(2 * np.pi * 656 * u) + .1 * noise(2.6, 60, 400), .5, .6), .42)
u = t(3.2)
save("hole", fade(noise(3.2, 25, 130) * (1 + .4 * np.sin(2 * np.pi * .625 * u)) + .5 * noise(3.2, 150, 400) * (.5 + .5 * np.sin(2 * np.pi * .3125 * u)) + .8 * np.sin(2 * np.pi * 31 * u), .8, .9), .7)
# start
u = t(3.5); x = np.zeros(len(u))
for k, f in ((0, 210), (.22, 260), (.31, 190), (.62, 150)): put(x, k, clunk(f), 1)
rise = np.clip((u - .6) / 2.4, 0, 1); f = 18 + 64 * rise ** 1.6
save("start", room(fade(x + (sweep(f) + .5 * sweep(f * 2) + .25 * sweep(f * 5.02)) * rise * .8 + .12 * noise(3.5, 300, 1800) * rise, 0, .6), .8, .15))
# open: everything falls away, one low blow, then the air goes
u = t(4); x = sweep(420 * np.exp(-u * 3.2) + 26) * np.exp(-u * .7)
blow = np.where(u > .9, np.exp(-(u - .9) * 1.6), 0)
save("open", room(fade(x + 1.6 * blow * np.sin(2 * np.pi * 34 * u) + .9 * blow * noise(4, 30, 220) + .35 * np.clip(u - .9, 0, 1) * noise(4, 200, 900) * np.exp(-np.clip(u - 1.4, 0, 9) * 1.3), 0, 1.2), 1.8, .3), .85)
u = t(1.5); x = noise(1.5, 60, 700) * np.clip(u / 1.1, 0, 1) ** 3 * (u < 1.1); put(x, 1.1, noise(.3, 60, 3000) * np.exp(-t(.3) * 22), 1.6)
save("close", room(x, 1.4, .35), .8)
u = t(3); x = noise(3, 40, 600) * np.clip(u / 2.5, 0, 1) ** 2.2 * (u < 2.5) + .7 * sweep(30 + 200 * np.clip(u / 2.5, 0, 1) ** 2) * np.clip(u / 2.5, 0, 1) * (u < 2.5); put(x, 2.5, noise(.4, 40, 2500) * np.exp(-t(.4) * 14), 2.2)
save("seal", room(x, 2, .4), .85)
# alarm: one turn of it, half a second
u = t(1); f = 480 + 260 * np.abs(np.sin(np.pi * u)); x = np.tanh(2.2 * (sweep(f) + .4 * sweep(2 * f)))
save("alarm", room(fade(band(x, 300, 3200), .02, .05), .7, .2), .7)
u = t(3.5); x = noise(3.5, 25, 5000) * np.exp(-u * 5) * 1.4 + noise(3.5, 20, 180) * np.exp(-u * 1.3) + 1.4 * sweep(90 * np.exp(-u * 1.5) + 22) * np.exp(-u * 1.1)
for k in range(26): put(x, .15 + rng.random() ** 1.6 * 2.6, clunk(300 + rng.random() * 1700, .15), .5 * rng.random())
save("burst", room(np.tanh(x), 2.5, .35), .95)
for n in (1, 2):
    u = t(.35); g = (rng.random(len(u)) < .02) * rng.standard_normal(len(u)); save(f"spark_{n}", (band(g, 900, 9000) * 14 + .3 * np.sign(np.sin(2 * np.pi * 120 * u)) * noise(.35, 1500, 8000)) * np.exp(-u * 11), .6)
u = t(1.8); save("through", room(fade((sweep(700 * np.exp(-u * 4) + 30) + .5 * sweep(1130 * np.exp(-u * 4.4) + 41) + .5 * noise(1.8, 60, 900)) * np.exp(-u * 1.8), 0, .5), 1.2, .3), .8)
u = t(2.4); x = noise(2.4, 40, 260) * np.clip(u / 1.7, 0, 1) ** 2 * (u < 1.75); put(x, 1.7, noise(.5, 60, 1200) * np.exp(-t(.5) * 12), 1.8); put(x, 1.95, clunk(90, .3), .8)
save("out", room(x, 1.5, .4), .8)
# the computers
u = t(1.4); x = np.zeros(len(u)); put(x, 0, clunk(170), 1); x += .18 * np.sin(2 * np.pi * 15734 / 2 * u) * np.clip(u * 3, 0, 1) + .2 * buzz[:len(u)] * np.clip(u, 0, 1) * .4; put(x, .9, np.sign(np.sin(2 * np.pi * 800 * t(.12))), .25)
save("boot_1", fade(x, 0, .3), .5)
x = np.zeros(int(1.8 * SR)); put(x, 0, clunk(240), .9)
for k in range(16): put(x, .35 + k * .055 + rng.random() * .03, clunk(900 + rng.random() * 300, .03), .3)
put(x, 1.35, fade(np.sin(2 * np.pi * 1000 * t(.14)), .004, .02), .35); x += .12 * noise(1.8, 150, 1200)
save("boot_2", fade(x, 0, .3), .5)
u = t(1.1); save("boot_3", fade((np.sin(2 * np.pi * 392 * u) * np.exp(-u * 5) + (u > .16) * np.sin(2 * np.pi * 587.3 * u) * np.exp(-np.clip(u - .16, 0, 9) * 5)), .01, .3), .35)

SUB = {"hum_1": "Scrap machine rattles", "hum_2": "Machine runs", "hum_3": "Machine hums quietly", "hole": "Air is pulled in", "start": "Machine winds up", "open": "Something opens", "close": "It shuts", "seal": "It seals",
       "alarm": "Siren", "burst": "The ring bursts", "spark": "Electricity arcs", "through": "Someone goes through", "out": "Something comes through", "boot_1": "Terminal warms up", "boot_2": "Computer starts", "boot_3": "Computer wakes"}
FAR = {"burst": 96, "alarm": 64, "open": 64, "seal": 64, "close": 48, "hole": 40, "out": 48, "start": 40}
p = R + "sounds.json"; d = json.load(open(p))
for k in SUB: d["block.backrooms.gate." + k] = {"subtitle": "subtitles.backrooms.gate." + k, "sounds": [{"name": "backrooms:block/gate/" + n, "attenuation_distance": FAR.get(k, 24)} for n in (["spark_1", "spark_2"] if k == "spark" else [k])]}
json.dump(d, open(p, "w"), indent=2, ensure_ascii=False); open(p, "a").write("\n")
p = R + "lang/en_us.json"; d = json.load(open(p))
for k, v in SUB.items(): d["subtitles.backrooms.gate." + k] = v
json.dump(d, open(p, "w"), indent=2, ensure_ascii=False); open(p, "a").write("\n")
print("gate sounds done")
