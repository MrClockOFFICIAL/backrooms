#!/usr/bin/env python3
"""Checks the built construction-sound library (src/main/resources/assets/backrooms/sounds/site/) the way an ear would, as far as numbers can:
no clipping, no clicks at the ends of a take, loops that close, nothing silent, no two takes the same, and the distance variants doing what
they should (far = less top end and quieter, behind a wall = almost nothing above a few hundred hertz).

    python3 tools/site_audio/check_library.py            (from the repository root; exits non-zero if anything fails)
"""
import hashlib
import json
import os
import subprocess
import sys

import numpy as np

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
RES = os.path.join(ROOT, "src/main/resources/assets/backrooms/")
OUT = RES + "sounds/site/"


def load(path):
    raw = subprocess.run(["ffmpeg", "-loglevel", "error", "-i", path, "-f", "f32le", "-ac", "1", "-"], capture_output=True, check=True).stdout
    return np.frombuffer(raw, dtype=np.float32).astype(np.float64)


def rate(path):
    r = subprocess.run(["ffprobe", "-v", "error", "-select_streams", "a:0", "-show_entries", "stream=sample_rate", "-of", "csv=p=0", path], capture_output=True, text=True)
    return int(r.stdout.strip())


def centroid(x, sr):
    w = np.hanning(len(x))
    s = np.abs(np.fft.rfft(x * w)) ** 2
    f = np.fft.rfftfreq(len(x), 1 / sr)
    return float((s * f).sum() / (s.sum() + 1e-18))


def band_db(x, sr, lo, hi):
    s = np.abs(np.fft.rfft(x * np.hanning(len(x)))) ** 2
    f = np.fft.rfftfreq(len(x), 1 / sr)
    return 10 * np.log10(s[(f >= lo) & (f < hi)].sum() + 1e-18)


def main():
    man = json.load(open(RES + "site_takes.json"))
    fails, seen, rows = [], {}, []
    for kind, spec in man["kinds"].items():
        cls = spec["cls"]
        variants = man["variants"][cls]
        for t, secs in enumerate(spec["takes"]):
            data = {}
            for v in variants:
                p = f"{OUT}{kind}_{t:02d}_{v}.ogg"
                if not os.path.exists(p):
                    fails.append(f"missing {p}")
                    continue
                x = load(p)
                sr = rate(p)
                data[v] = (x, sr)
                h = hashlib.sha256(open(p, "rb").read()).hexdigest()
                if h in seen:
                    fails.append(f"{kind}_{t:02d}_{v} is identical to {seen[h]}")
                seen[h] = f"{kind}_{t:02d}_{v}"
                pk = float(np.abs(x).max())
                if not np.isfinite(x).all() or pk < 0.01:
                    fails.append(f"{kind}_{t:02d}_{v}: silent or broken (peak {pk:.4f})")
                if pk > 0.995:
                    fails.append(f"{kind}_{t:02d}_{v}: clips (peak {pk:.3f})")
                if abs(float(x.mean())) > 0.02 * pk + 0.002:
                    fails.append(f"{kind}_{t:02d}_{v}: DC offset {x.mean():.4f}")
                n = int(sr * 0.004)
                if cls == "session" and v in ("nt", "nh") and float(np.abs(x[:n]).max()) > 0.35 * pk:
                    fails.append(f"{kind}_{t:02d}_{v}: starts with a click ({np.abs(x[:n]).max() / pk:.2f} of peak)")
                if cls in ("session", "once") and float(np.abs(x[-n:]).max()) > 0.04 * pk:
                    fails.append(f"{kind}_{t:02d}_{v}: ends abruptly ({np.abs(x[-n:]).max() / pk:.2f} of peak)")
                if cls == "bed":
                    # the loop must close: the step from the last sample to the first is no bigger than the steps inside the take
                    step = abs(float(x[0] - x[-1]))
                    typical = float(np.abs(np.diff(x)).max())
                    if step > 1.5 * typical:
                        fails.append(f"{kind}_{t:02d}_{v}: the loop doesn't close (step {step:.4f} vs {typical:.4f})")
            if "nh" in data and "f" in data and "m" in data:
                a, sa = data["nh"]
                f, sf = data["f"]
                m, sm = data["m"]
                ca, cf, cm = centroid(a, sa), centroid(f, sf), centroid(m, sm)
                hf = lambda x, s: band_db(x, s, 1500, 7500) - band_db(x, s, 100, 1500)          # how much top end, against the body
                hn, hfar, hw = hf(a, sa), hf(f, sf), hf(m, sm)
                if hfar > hn + 1.5 and hn > -20:            # (a ringing plate or beam has almost no top end to lose)
                    fails.append(f"{kind}_{t:02d}: far off is brighter than near ({hfar:.1f} vs {hn:.1f} dB)")
                if hw > hn - 8 and hn > -20 and kind not in ("hum",):
                    fails.append(f"{kind}_{t:02d}: behind a wall the top end only falls {hn - hw:.1f} dB")
                rows.append((kind, t, secs, ca, cf, cm, 20 * np.log10(np.sqrt(np.mean(f ** 2)) / np.sqrt(np.mean(a ** 2)) + 1e-12), 20 * np.log10(np.sqrt(np.mean(m ** 2)) / np.sqrt(np.mean(a ** 2)) + 1e-12)))
    print(f"{len(seen)} files, {len(man['kinds'])} kinds")
    byk = {}
    for r in rows:
        byk.setdefault(r[0], []).append(r)
    print(f"{'kind':16s} {'takes':>5s} {'secs':>11s} {'near Hz':>8s} {'far Hz':>7s} {'wall Hz':>8s} {'far dB':>7s} {'wall dB':>8s}")
    for k, rs in byk.items():
        print(f"{k:16s} {len(rs):5d} {min(r[2] for r in rs):5.1f}-{max(r[2] for r in rs):<5.1f} {np.mean([r[3] for r in rs]):8.0f} {np.mean([r[4] for r in rs]):7.0f} {np.mean([r[5] for r in rs]):8.0f} {np.mean([r[6] for r in rs]):7.1f} {np.mean([r[7] for r in rs]):8.1f}")
    for f in fails[:60]:
        print("FAIL", f)
    print("OK" if not fails else f"{len(fails)} problems")
    return 1 if fails else 0


if __name__ == "__main__":
    sys.exit(main())
