#!/usr/bin/env python3
"""Draws what the shipped library looks like (docs/audio/*.png): one take at each of its distance variants, side by side, and a drill's run
close, across the hall, far off and behind a wall. The pictures are made from the .ogg files in the mod, decoded, not from the synthesis.

    python3 tools/site_audio/spectrograms.py            (from the repository root)
"""
import os
import subprocess
import sys

import numpy as np
from PIL import Image, ImageDraw

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
LIB = os.path.join(ROOT, "src/main/resources/assets/backrooms/sounds/site/")
OUT = os.path.join(ROOT, "docs/audio/")
NAMES = {"nt": "close, small room", "nh": "close, big floor", "mt": "across, small room", "mh": "across the floor", "f": "far off", "m": "behind a wall"}


def load(name):
    p = LIB + name + ".ogg"
    sr = int(subprocess.run(["ffprobe", "-v", "error", "-select_streams", "a:0", "-show_entries", "stream=sample_rate", "-of", "csv=p=0", p], capture_output=True, text=True).stdout)
    raw = subprocess.run(["ffmpeg", "-loglevel", "error", "-i", p, "-f", "f32le", "-ac", "1", "-"], capture_output=True, check=True).stdout
    return np.frombuffer(raw, dtype=np.float32).astype(np.float64), sr


def spec(x, sr, seconds, w, h, fmax=7500, floor_db=-95, top_db=-8):
    """Level in dB re full scale (so a quieter take is darker, as it sounds), 0 to fmax Hz, over `seconds`."""
    win = 1024
    n = int(seconds * sr)
    x = np.concatenate([x, np.zeros(max(0, n - len(x)))])[:n]
    hop = max(1, (n - win) // w)
    cols = []
    hann = np.hanning(win)
    for i in range(0, n - win, hop):
        s = np.abs(np.fft.rfft(x[i:i + win] * hann)) / (win / 4)
        cols.append(20 * np.log10(s + 1e-9))
    S = np.array(cols[:w]).T
    f = np.fft.rfftfreq(win, 1 / sr)
    S = S[f <= fmax]
    S = np.clip((S - floor_db) / (top_db - floor_db), 0, 1)
    img = np.zeros((S.shape[0], w))
    img[:, :S.shape[1]] = S
    # an amber-on-black ramp
    v = img[::-1]
    rgb = np.stack([np.clip(v * 1.9, 0, 1), np.clip(v * 1.5 - 0.15, 0, 1), np.clip(v * 1.2 - 0.55, 0, 1)], axis=-1)
    return Image.fromarray((rgb * 255).astype(np.uint8)).resize((w, h))


def sheet(path, take, variants, seconds, title, w=210, h=300):
    cols = []
    for v in variants:
        x, sr = load(f"{take}_{v}")
        cols.append((v, spec(x, sr, seconds, w, h)))
    pad, top = 8, 44
    img = Image.new("RGB", (pad + len(cols) * (w + pad), top + h + 26), (18, 18, 20))
    d = ImageDraw.Draw(img)
    d.text((pad, 8), title, fill=(235, 220, 190))
    d.text((pad, 24), f"0 to 7.5 kHz up the side, {seconds:.1f} s across, brightness is level", fill=(150, 150, 150))
    for i, (v, im) in enumerate(cols):
        x0 = pad + i * (w + pad)
        img.paste(im, (x0, top))
        d.text((x0, top + h + 8), NAMES[v], fill=(210, 210, 210))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)
    print(path, img.size)


def main():
    sheet(OUT + "ouroboros_hit_distances.png", "hit_plate_01", ["nt", "nh", "mt", "mh", "f", "m"], 3.4,
          "One hammer blow on sheet steel (hit_plate, take 1), at the six distance variants")
    sheet(OUT + "ouroboros_hammer_wood.png", "hit_wood_03", ["nt", "nh", "mt", "mh", "f", "m"], 1.4,
          "A nail driven into framing (hit_wood, take 3), at the six distance variants")
    sheet(OUT + "ouroboros_drill_distances.png", "drill_concrete_00", ["nh", "mh", "f", "m"], 11.2,
          "A hammer drill working through concrete (drill_concrete, take 0): the motor labouring, easing, catching", w=330)


if __name__ == "__main__":
    sys.exit(main())
