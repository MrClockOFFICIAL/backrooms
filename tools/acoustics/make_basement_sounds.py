#!/usr/bin/env python3
"""The Basement's sounds, built through the acoustics toolkit (room.py): each one is made dry, then placed in the room it belongs to.
None of it has been heard by ear (the sandbox has no audio device); check_realism.py measures the reverberation instead.

    basement_loop         a cold room tone: ventilation, a transformer's hum, pipes ticking as they cool (seamless)
    basement_knock1-3     a knuckle on a far pipe, carried by the pipework
    basement_drip1-3      a drop into a puddle in a concrete room
    basement_chain1-2     a pull chain: links rattling then the lamp's switch clicking
    basement_thud         something heavy set down in the rooms above
    basement_vent         a damper opening, then air

Mono, 22.05 kHz, Ogg Vorbis q2.   python3 tools/acoustics/make_basement_sounds.py   (from the repository root)
"""
import os
import subprocess
import sys
import tempfile
import wave

import numpy as np

sys.path.insert(0, os.path.dirname(__file__))
import room as ac

SR = ac.SR
OUT = "src/main/resources/assets/backrooms/sounds/basement"
rng = np.random.default_rng(2612)
CONCRETE = ac.Room(7, 5, 2.6, "concrete")
VAULT = ac.Room(9, 6, 3.0, "brick", floor="concrete", ceiling="plaster")


def noise(sec):
    return rng.standard_normal(int(sec * SR))


def band(x, lo, hi):
    f = np.fft.rfftfreq(len(x), 1 / SR)
    m = ((f >= lo) & (f < hi)).astype(float)
    return np.fft.irfft(np.fft.rfft(x) * m, len(x))


def tt(sec):
    return np.arange(int(sec * SR)) / SR


def save(name, x, peak=0.8, rate=22050):
    x = x / (np.max(np.abs(x)) + 1e-9) * peak
    n = len(x)
    k = min(int(0.02 * SR), n // 4)
    x[-k:] *= np.linspace(1, 0, k)
    os.makedirs(OUT, exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as tmp:
        path = tmp.name
    with wave.open(path, "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes((np.clip(x, -1, 1) * 32767).astype(np.int16).tobytes())
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", path, "-ar", str(rate), "-ac", "1", "-c:a", "libvorbis", "-q:a", "2", f"{OUT}/{name}.ogg"], check=True)
    os.remove(path)


def seamless(x, loop, xf=2.0):
    n, f = int(loop * SR), int(xf * SR)
    out = x[:n].copy()
    ramp = np.linspace(0, 1, f)
    out[:f] = x[:f] * ramp + x[n:n + f] * (1 - ramp)
    return out


def loop():
    dur = 30 + 2
    t = tt(dur)
    vent = band(noise(dur), 90, 900) * 0.20 * (0.8 + 0.2 * np.sin(2 * np.pi * 0.07 * t))
    hum = (np.sin(2 * np.pi * 100 * t) * 0.10 + np.sin(2 * np.pi * 200.3 * t) * 0.05 + np.sin(2 * np.pi * 300.5 * t) * 0.02)   # 50 Hz mains, second harmonic of a transformer's 100 Hz
    ticks = np.zeros_like(t)
    for at in rng.uniform(1, 29, 14):
        i = int(at * SR)
        n = int(0.05 * SR)
        ticks[i:i + n] += band(noise(0.05), 1200, 4000) * np.exp(-np.arange(n) / (0.006 * SR)) * 0.22
    x = seamless(vent + hum + ticks, 30)
    save("basement_loop", ac.apply(x, ac.impulse_response(CONCRETE, (3, 2, 1.5), (4, 3, 1.6), 1), 0.35), 0.5, 22050)


def knock(i):
    f0 = [210, 165, 260][i]
    t = tt(0.5)
    body = sum(np.sin(2 * np.pi * f0 * k * t + rng.uniform(0, 6.28)) * np.exp(-t * (14 + 9 * k)) / k for k in (1, 2.76, 5.4))   # a pipe's inharmonic modes
    click = band(noise(0.5), 800, 3500) * np.exp(-t * 90) * 0.4
    dry = ac.air_absorb(body + click, 25)
    x = ac.apply(dry, ac.impulse_response(VAULT, (2, 2, 1.0), (7, 4, 1.6), 10 + i), 0.55)
    save(f"basement_knock{i + 1}", x, 0.55)


def drip(i):
    t = tt(0.25)
    f = 900 + 700 * np.exp(-t * 18) + 250 * i                    # the bubble ringing down in pitch after the drop lands
    ph = 2 * np.pi * np.cumsum(f) / SR
    dry = np.sin(ph) * np.exp(-t * 38) * 0.6 + band(noise(0.25), 2000, 6000) * np.exp(-t * 120) * 0.25
    x = ac.apply(dry, ac.impulse_response(CONCRETE, (3.5, 2.5, 2.6), (3.5 + i, 2.5, 1.6), 20 + i), 0.55)
    save(f"basement_drip{i + 1}", x, 0.55)


def chain(i):
    parts = np.zeros(int(0.9 * SR))
    for k in range(6 + 2 * i):                                         # links
        at = int((0.02 + k * 0.035 + rng.uniform(0, 0.012)) * SR)
        n = int(0.04 * SR)
        parts[at:at + n] += band(noise(0.04), 2500, 9000) * np.exp(-np.arange(n) / (0.005 * SR)) * rng.uniform(0.2, 0.5)
    at = int(0.36 * SR)                                                # the switch
    n = int(0.03 * SR)
    parts[at:at + n] += (band(noise(0.03), 600, 5000) * np.exp(-np.arange(n) / (0.003 * SR))) * 1.0
    x = ac.apply(parts, ac.impulse_response(CONCRETE, (3.5, 2.5, 2.2), (3.5, 3.5, 1.6), 30 + i), 0.3)
    save(f"basement_chain{i + 1}", x, 0.6)


def thud():
    t = tt(1.2)
    dry = np.sin(2 * np.pi * 52 * t) * np.exp(-t * 11) + band(noise(1.2), 40, 220) * np.exp(-t * 18) * 0.5
    dry = ac.through_wall(dry, 400)
    save("basement_thud", ac.apply(dry, ac.impulse_response(VAULT, (4, 3, 2.9), (4.5, 3, 1.6), 40), 0.4), 0.6)


def vent():
    t = tt(3.0)
    clank = band(noise(0.3), 300, 2000) * np.exp(-tt(0.3) * 25)
    air = band(noise(3.0), 200, 2500) * np.clip(t / 1.2, 0, 1) * np.exp(-np.clip(t - 1.2, 0, None) * 1.1)
    dry = np.concatenate([clank, np.zeros(len(t) - len(clank))]) * 0.8 + air * 0.35
    save("basement_vent", ac.apply(dry, ac.impulse_response(CONCRETE, (1, 1, 2.4), (5, 3, 1.6), 50), 0.4), 0.55)


if __name__ == "__main__":
    loop()
    for i in range(3):
        knock(i); drip(i)
    for i in range(2):
        chain(i)
    thud(); vent()
    print("basement sounds written to", OUT)
