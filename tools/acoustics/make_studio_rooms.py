#!/usr/bin/env python3
"""How each kind of room in the Studio sounds, through the acoustics toolkit (room.py). None of it has been heard by ear (there is no audio device here).

    carpet_loop    dead and close: next to nothing, and no echo to it
    long_loop      a long hall's air, and its fans turning
    antenna_loop   the faint hum of the red windows, in a tall dark room
    hiss_loop      tape hiss, from the ring of speakers
    booth_loop     a padded booth: your own breathing, and your blood
    glass_loop     a bright room, heard through a control room's window
    panels_loop    the lamps themselves: a ballast's buzz (it stops with the lights)
    step1-3        what comes back of a footstep in a bright, hard room
    late1-3        and from the far end of a long hall, a moment late
    string1-3      a placard's string, creaking
    thump          one quiet thump in a speaker
    switch1-2      a light switch

Also writes their entries in sounds.json and the subtitles.   python3 tools/acoustics/make_studio_rooms.py   (from the repository root)"""
import json
import os
import subprocess
import sys
import tempfile
import wave

import numpy as np

sys.path.insert(0, os.path.dirname(__file__))
import room as ac
from make_basement_sounds import band, seamless, tt

SR = ac.SR
OUT = "src/main/resources/assets/backrooms/sounds/studio"
rng = np.random.default_rng(2212)
BRIGHT = ac.Room(20, 16, 6.5, "plaster", floor="wood", ceiling="plaster", clutter=0.04)
LONG = ac.Room(72, 12, 6.5, "plaster", floor="wood", ceiling="plaster", clutter=0.03)
TALL = ac.Room(24, 18, 7.5, "plaster", floor="wood", ceiling="plaster", clutter=0.10)
TAPE = ac.Room(16, 16, 5.0, "plaster", floor="wood", ceiling="plaster", clutter=0.10)


def noise(sec):
    return rng.standard_normal(int(sec * SR))


def save(name, x, peak, loop=False):
    x = x - np.mean(x)
    x = x / (np.max(np.abs(x)) + 1e-9) * peak
    if not loop:
        k = min(int(0.03 * SR), len(x) // 4)
        x[-k:] *= np.linspace(1, 0, k)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as tmp:
        path = tmp.name
    with wave.open(path, "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes((np.clip(x, -1, 1) * 32767).astype(np.int16).tobytes())
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", path, "-ar", "32000", "-ac", "1", "-c:a", "libvorbis", "-q:a", "2", f"{OUT}/{name}.ogg"], check=True)
    os.remove(path)


def loop(name, make, sec, peak, where=None, wet=0.4):
    """Made long, put in its room, and only then cut: so the room's own ringing goes round the join too."""
    x = make(tt(sec + 8), sec + 8)
    if where:
        x = ac.apply(x, ac.impulse_response(where, (4, 3, 2.0), (9, 7, 1.6), len(name)), wet)
    save(name, seamless(x[int(4 * SR):int((sec + 7) * SR)], sec), peak, True)


def slow(t, rate, deep, ph=0.0):
    return 1 - deep / 2 + deep / 2 * np.sin(2 * np.pi * rate * t + ph)


def hum(t, f0, parts):
    return sum(a * np.sin(2 * np.pi * f0 * k * t + k) for k, a in parts)


def carpet(t, d):
    return band(noise(d), 40, 260) * 0.5 * slow(t, 0.05, 0.4) + band(noise(d), 260, 1200) * 0.06 + hum(t, 50, ((2, 0.05),))


def long_hall(t, d):
    # 0.6 of a turn a second, five blades going by, several fans not quite together
    fans = sum(band(noise(d), 120, 1500) * np.maximum(0, np.sin(np.pi * 3.0 * (1 + q) * t + p)) ** 3 for q, p in ((0, 0), (0.013, 1.1), (-0.021, 2.3)))
    return band(noise(d), 40, 400) * 0.35 * slow(t, 0.04, 0.5) + fans * 0.10


def antenna(t, d):
    return hum(t, 60, ((1, 0.10), (2, 0.20), (3, 0.05), (4, 0.09), (6, 0.03))) * slow(t, 0.13, 0.25) + band(noise(d), 60, 500) * 0.16 + band(noise(d), 5000, 9000) * 0.006


def hiss(t, d):
    return band(noise(d), 1800, 12000) * 0.20 * slow(t, 0.31, 0.12) + band(noise(d), 300, 1800) * 0.05 + hum(t, 60, ((1, 0.05), (2, 0.03)))


def booth(t, d):
    # in for a second and a half, out for two, and a rest: five seconds a breath
    p = np.mod(t, 5.0)
    inn = np.where(p < 1.5, np.sin(np.pi * p / 1.5) ** 1.5, 0)
    out = np.where((p > 1.9) & (p < 4.1), np.sin(np.pi * (p - 1.9) / 2.2) ** 1.3, 0)
    air = band(noise(d), 500, 3200) * inn * 0.30 + band(noise(d), 260, 1700) * out * 0.34
    beat = np.zeros_like(t)
    for off, a in ((0.0, 1.0), (0.29, 0.6)):
        q = np.mod(t - off, 1.0)
        beat += a * np.sin(2 * np.pi * 46 * q) * np.exp(-q * 22)
    return air + beat * 0.16 + band(noise(d), 30, 160) * 0.05


def glass(t, d):
    x = hum(t, 50, ((1, 0.10), (2, 0.16), (3, 0.08), (5, 0.03))) + band(noise(d), 100, 3000) * 0.12
    for at in np.arange(6.0, d - 2, 7.0):                                          # somebody's kick drum, over there
        i, n = int(at * SR), int(0.5 * SR)
        q = np.arange(n) / SR
        x[i:i + n] += np.sin(2 * np.pi * (48 + 60 * np.exp(-q * 40)) * q) * np.exp(-q * 9) * 0.9
    return ac.through_wall(ac.apply(x, ac.impulse_response(BRIGHT, (4, 3, 2), (12, 8, 1.6), 3), 0.5)[:len(t)], 140)


def panels(t, d):
    return (hum(t, 100, ((1, 0.12), (2, 0.10), (3, 0.05), (4, 0.06), (6, 0.03), (8, 0.025))) + band(noise(d), 3500, 8000) * 0.02) * slow(t, 0.21, 0.08)


def step():
    n = 0.12
    q = tt(n)
    return band(noise(n), 90, 2600) * np.exp(-q * 55) + np.sin(2 * np.pi * rng.uniform(95, 125) * q) * np.exp(-q * 48) * 0.7


def one_shots():
    for k in range(3):
        s = step()
        wet = ac.apply(s, ac.impulse_response(BRIGHT, (5 + k, 4, 0.1), (5.5 + k, 5, 1.6), 60 + k), 1.0)
        save(f"step{k + 1}", wet[int(0.012 * SR):int(0.9 * SR)], 0.5)               # only what comes back: the step itself is the game's
        far = ac.apply(ac.air_absorb(s, 70), ac.impulse_response(LONG, (60, 5, 0.3), (6, 6, 1.6), 70 + k), 1.0)
        late = np.zeros(int((0.24 + 0.05 * k) * SR))                                # there and back again
        save(f"late{k + 1}", np.concatenate([late, far[:int(1.7 * SR)]]), 0.42)
        n = 0.9 + 0.3 * k
        q = tt(n)
        f = 340 + 90 * k + 50 * np.sin(2 * np.pi * 1.3 * q) + 18 * np.sin(2 * np.pi * 7.0 * q)
        slip = (np.mod(np.cumsum(f) / SR / 9, 1.0) < 0.35) * 1.0                    # a string that sticks and slips
        cre = band(slip * noise(n), 500, 3800) * np.sin(np.pi * q / n) ** 2
        save(f"string{k + 1}", ac.apply(cre, ac.impulse_response(TALL, (6, 5, 6), (8, 7, 1.6), 80 + k), 0.45)[:int((n + 1.0) * SR)], 0.4)
    q = tt(0.6)
    th = np.sin(2 * np.pi * (44 + 40 * np.exp(-q * 30)) * q) * np.exp(-q * 10) + band(noise(0.6), 60, 400) * np.exp(-q * 40) * 0.2
    save("thump", ac.apply(th, ac.impulse_response(TAPE, (6, 6, 1), (3, 3, 1.6), 90), 0.35)[:int(1.6 * SR)], 0.5)
    for k in range(2):
        x = np.zeros(int(0.09 * SR))
        for at, a, lo, hi in ((0.004, 0.45, 1800, 7000), (0.016 + 0.004 * k, 1.0, 900, 8000), (0.021 + 0.004 * k, 0.5, 300, 1800)):
            i, n = int(at * SR), int(0.03 * SR)
            x[i:i + n] += band(noise(0.03), lo, hi)[:n] * np.exp(-np.arange(n) / (0.0022 * SR)) * a
        save(f"switch{k + 1}", x, 0.75)


def register():
    p = "src/main/resources/assets/backrooms/sounds.json"
    d = json.load(open(p))
    st = lambda n, far=None: dict({"name": "backrooms:studio/" + n}, **({"attenuation_distance": far} if far else {"stream": True}))
    for n in ("carpet", "long", "antenna", "hiss", "booth", "glass", "panels"):
        d["ambient.backrooms.studio." + n] = {"sounds": [st(n + "_loop")]}
    d["ambient.backrooms.studio.step"] = {"sounds": [st(f"step{k}", 16) for k in (1, 2, 3)]}
    d["ambient.backrooms.studio.step_late"] = {"sounds": [st(f"late{k}", 32) for k in (1, 2, 3)]}
    d["ambient.backrooms.studio.string"] = {"subtitle": "subtitles.backrooms.studio.string", "sounds": [st(f"string{k}", 20) for k in (1, 2, 3)]}
    d["ambient.backrooms.studio.thump"] = {"subtitle": "subtitles.backrooms.studio.thump", "sounds": [st("thump", 24)]}
    d["block.backrooms.studio_switch"] = {"subtitle": "subtitles.backrooms.studio.switch", "sounds": [st(f"switch{k}", 16) for k in (1, 2)]}
    open(p, "w").write(json.dumps(d, indent=1, ensure_ascii=False))
    p = "src/main/resources/assets/backrooms/lang/en_us.json"
    d = json.load(open(p))
    d["subtitles.backrooms.studio.string"] = "A string creaks"
    d["subtitles.backrooms.studio.thump"] = "A thump, from a speaker"
    d["subtitles.backrooms.studio.switch"] = "A light switch clicks"
    d["cassette.backrooms.service.found"] = "A copied tape, somebody's own"
    d["entity.backrooms.studio_figure"] = "Someone"
    open(p, "w").write(json.dumps(d, indent=1, ensure_ascii=False))


if __name__ == "__main__":
    loop("carpet_loop", carpet, 20, 0.22)
    loop("long_loop", long_hall, 24, 0.45, LONG, 0.6)
    loop("antenna_loop", antenna, 20, 0.40, TALL, 0.4)
    loop("hiss_loop", hiss, 16, 0.35, TAPE, 0.35)
    loop("booth_loop", booth, 20, 0.40)
    loop("glass_loop", glass, 21, 0.40)
    loop("panels_loop", panels, 12, 0.30, BRIGHT, 0.35)
    one_shots()
    register()
    print("written to", OUT)
