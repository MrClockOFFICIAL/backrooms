#!/usr/bin/env python3
"""Measures what the toolkit and the shipped Basement sounds actually do (it cannot say how they sound):
  1. each room's measured RT60 (Schroeder, from the impulse response) against its Sabine target, band-limited to 500 Hz - 2 kHz;
  2. air absorption: a 10 kHz tone loses more with distance than a 500 Hz one, and a wall keeps the lows over the highs;
  3. every .ogg in sounds/basement: decodes, mono, not clipped, not silent, ends faded to silence, the loop's seam is smooth.
Also draws docs/audio/realism/*.png spectrograms. Exit code 1 on any failure.

    python3 tools/acoustics/check_realism.py   (from the repository root)
"""
import glob
import os
import subprocess
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(__file__))
import room as ac

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
SND = os.path.join(ROOT, "src/main/resources/assets/backrooms/sounds/basement")
OUT = os.path.join(ROOT, "docs/audio/realism")
fails = []


def check(ok, msg):
    print(("ok   " if ok else "FAIL ") + msg)
    if not ok:
        fails.append(msg)


def decode(p):
    raw = subprocess.run(["ffmpeg", "-loglevel", "error", "-i", p, "-f", "f32le", "-ac", "1", "-ar", "22050", "-"], capture_output=True, check=True).stdout
    return np.frombuffer(raw, dtype=np.float32).astype(float)


def band_ir(ir, lo, hi):
    f = np.fft.rfftfreq(len(ir), 1 / ac.SR)
    return np.fft.irfft(np.fft.rfft(ir) * ((f >= lo) & (f < hi)), len(ir))


def spectrogram(x, sr, path, secs=None):
    from PIL import Image
    win, hop = 1024, 256
    x = x[:int(secs * sr)] if secs else x
    cols = []
    w = np.hanning(win)
    for i in range(0, max(1, len(x) - win), hop):
        s = np.abs(np.fft.rfft(x[i:i + win] * w))
        cols.append(20 * np.log10(s + 1e-6))
    a = np.array(cols).T[::-1]
    a = np.clip((a - (a.max() - 80)) / 80, 0, 1)
    img = Image.fromarray((a * 255).astype(np.uint8)).resize((min(900, a.shape[1]), 256))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


print("-- room reverberation")
for name, r in [("concrete room 7x5x2.6", ac.Room(7, 5, 2.6, "concrete")), ("Vault 9x6x3", ac.Room(9, 6, 3.0, "brick", floor="concrete", ceiling="plaster")),
                ("carpeted office 8x6x2.7", ac.Room(8, 6, 2.7, "plaster", floor="carpet", ceiling="plaster"))]:
    ir = ac.impulse_response(r, (1, 1, 1.4), (r.w - 2, r.d - 2, 1.6), 3)
    target = float(np.mean(r.rt60()[2:4]))
    got = ac.measured_rt60(band_ir(ir, 500, 2000))
    check(abs(got - target) / target < 0.35, f"{name}: RT60 target {target:.2f} s, measured {got:.2f} s (within 35%)")
check(ac.Room(7, 5, 2.6, "concrete").rt60()[3] > 1.5 * ac.Room(8, 6, 2.7, "plaster", floor="carpet").rt60()[3], "cluttered concrete rings at least 1.5x longer than a carpeted room")

print("-- distance and walls")
rng = np.random.default_rng(1)
n = rng.standard_normal(ac.SR)
for m in (5, 40):
    y = ac.air_absorb(n, m)
    hi, lo = np.sum(band_ir(y, 8000, 12000) ** 2), np.sum(band_ir(y, 400, 600) ** 2)
    print(f"     {m} m: 8-12 kHz is {10 * np.log10(hi / lo):.1f} dB against 400-600 Hz")
a, b = ac.air_absorb(n, 5), ac.air_absorb(n, 40)
check(np.sum(band_ir(b, 8000, 12000) ** 2) / np.sum(band_ir(b, 400, 600) ** 2) < np.sum(band_ir(a, 8000, 12000) ** 2) / np.sum(band_ir(a, 400, 600) ** 2), "highs fall faster than lows with distance")
w = ac.through_wall(n, 300)
psd = lambda y, lo, hi: np.sum(band_ir(y, lo, hi) ** 2) / (hi - lo)
check(psd(w, 100, 200) > 30 * psd(w, 3000, 6000), "through a wall the lows beat the highs by at least 15 dB (per hertz)")

print("-- shipped files")
files = sorted(glob.glob(SND + "/*.ogg"))
check(len(files) >= 11, f"{len(files)} basement sounds present")
for p in files:
    nme = os.path.basename(p)
    x = decode(p)
    peak = float(np.max(np.abs(x)))
    check(len(x) > 4000 and 0.05 < peak <= 1.0, f"{nme}: {len(x) / 22050:.2f} s, peak {peak:.2f}")
    check(abs(x[-1]) < 0.02, f"{nme}: ends faded out")
    if "loop" in nme:
        seam = abs(x[0] - x[-1])
        check(seam < 0.05, f"{nme}: loop seam step {seam:.3f}")
    spectrogram(x, 22050, os.path.join(OUT, nme.replace(".ogg", ".png")), 6)
print("spectrograms in", OUT)
sys.exit(1 if fails else 0)
