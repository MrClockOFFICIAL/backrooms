#!/usr/bin/env python3
"""Measure The Bacteria's sounds, since nobody can listen in the sandbox.

For every take (src/main/resources/assets/backrooms/sounds/bacteria/*.ogg; the classic set is skipped):
  peak, loudness (RMS over active frames), clipping;
  for voiced events: jitter (cycle-to-cycle period wobble), shimmer (cycle-to-cycle loudness
  wobble) and harmonics-to-noise ratio, against ranges real voices have;
  that no pitch or loudness stays perfectly steady for more than 100 ms;
and for every event: that no two takes are too alike (cross-correlation under 0.9).

    python3 tools/check_bacteria_sounds.py            # summary, exit 1 on any FAIL
    python3 tools/check_bacteria_sounds.py -v         # every take
    python3 tools/check_bacteria_sounds.py scream     # only events containing "scream"

FAIL: clipping, two takes too alike, a perfectly steady stretch over 100 ms, an event with fewer
than 6 takes. WARN: jitter/shimmer/HNR outside the ranges (these are measured from the audio with a
simple tracker and are unreliable on screams, hisses and very high chick voices; they are reported,
not hidden).
"""
import glob
import json
import os
import re
import subprocess
import sys

import numpy as np

SR = 32000
DIR = "src/main/resources/assets/backrooms/sounds/bacteria/"
MANIFEST = "tools/bacteria_sound_manifest.json"
# ranges real voices sit in (the prompt: jitter 0.5-3 %, HNR mostly 5-20 dB, lower for screams)
# Calibration (synthetic reference, 180 Hz voice): this tracker reads 18 dB HNR for a clean voice and
# 8-12 dB for a breathy one, but its jitter/shimmer have a floor of about 3-5 % even with 0 % jitter put in,
# so the jitter band only catches a voice that is impossibly steady or a tracker gone wild.
JIT = (0.005, 0.12)
SHIM = (0.01, 0.35)
HNR = (2.0, 25.0)
SCREAMY = ("scream", "stinger", "screech", "hurt", "attack_scream", "cry")


def load(path):
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", path, "-f", "f32le", "-ac", "1", "-ar", str(SR), "-"],
                         capture_output=True, check=True).stdout
    return np.frombuffer(raw, np.float32).astype(np.float64)


def frames(x, size, hop):
    n = 1 + max(0, (len(x) - size) // hop)
    return np.stack([x[i * hop:i * hop + size] for i in range(n)])


def track_f0(x, fmin=70, fmax=1500):
    """Autocorrelation pitch track: (times, f0, hnr_db, voiced) per 10 ms hop over 50 ms frames.
    The smallest lag whose peak is close to the best one is taken, so octave-low errors don't happen."""
    from scipy.signal import butter, sosfilt
    xl = sosfilt(butter(2, 1600 / (SR / 2), "low", output="sos"), x)
    size, hop = int(0.05 * SR), int(0.01 * SR)
    if len(x) < size:
        return np.array([]), np.array([]), np.array([]), np.array([], bool)
    F = frames(xl, size, hop) * np.hanning(size)
    lo, hi = int(SR / fmax), int(SR / fmin)
    f0, hnr, voiced = [], [], []
    for fr in F:
        e = fr @ fr
        if e < 1e-6:
            f0.append(0); hnr.append(-99); voiced.append(False); continue
        ac = np.correlate(fr, fr, "full")[size - 1:]
        ac /= ac[0]
        seg = ac[lo:min(hi, size - 2)]
        if len(seg) < 4:
            f0.append(0); hnr.append(-99); voiced.append(False); continue
        best = seg.max()
        # local maxima near the best
        cand = [i for i in range(1, len(seg) - 1) if seg[i] >= seg[i - 1] and seg[i] >= seg[i + 1] and seg[i] >= 0.85 * best]
        k = lo + (cand[0] if cand else int(np.argmax(seg)))
        r = float(np.clip(ac[k], 1e-3, 0.999))
        kf = float(k)
        if 1 < k < len(ac) - 1:     # sub-sample refinement, so the track isn't quantised to whole lags
            d = ac[k - 1] - 2 * ac[k] + ac[k + 1]
            kf += float(np.clip(0.5 * (ac[k - 1] - ac[k + 1]) / d if d else 0, -1, 1))
        f0.append(SR / kf); hnr.append(10 * np.log10(r / (1 - r))); voiced.append(r > 0.35 and SR / kf < 0.95 * fmax)
    t = (np.arange(len(f0)) * hop + size / 2) / SR
    return t, np.array(f0), np.array(hnr), np.array(voiced)


def cycle_match(x, t, f0, vo):
    """Period-by-period waveform matching: each cycle against the next, lag found by correlation
    (parabolic sub-sample refinement). Returns runs of (periods in samples, correlations, rms).
    Works with formant-rich voices where zero-crossings of the fundamental don't."""
    runs, cur = [], ([], [], [])
    p, n = int(t[0] * SR) if len(t) else 0, len(x)
    dt = t[1] - t[0] if len(t) > 1 else 0.01
    while p < n - int(0.03 * SR) and len(t):
        k = min(len(f0) - 1, max(0, int(round((p / SR - t[0]) / dt))))
        if not vo[k] or f0[k] <= 0:
            if len(cur[0]) >= 6:
                runs.append(cur)
            cur = ([], [], [])
            p += int(0.005 * SR)
            continue
        T0 = SR / f0[k]
        L = int(1.5 * T0)
        lo, hi = int(0.85 * T0), int(1.15 * T0) + 1
        if p + hi + L >= n:
            break
        a = x[p:p + L]
        na = np.dot(a, a)
        cs = np.empty(hi - lo)
        for j, lag in enumerate(range(lo, hi)):
            b = x[p + lag:p + lag + L]
            cs[j] = np.dot(a, b) / np.sqrt(na * np.dot(b, b) + 1e-12)
        j = int(np.argmax(cs))
        lagf = lo + j
        if 0 < j < len(cs) - 1:
            d = cs[j - 1] - 2 * cs[j] + cs[j + 1]
            lagf += float(np.clip(0.5 * (cs[j - 1] - cs[j + 1]) / d if d else 0, -1, 1))
        cur[0].append(lagf)
        cur[1].append(float(cs[j]))
        cur[2].append(float(np.sqrt(na / L)))
        p += int(round(lagf))
    if len(cur[0]) >= 6:
        runs.append(cur)
    return runs


def perturbation_runs(runs, which):
    """Relative average perturbation over runs (each value against the mean of itself and its neighbours)."""
    num = den = 0.0
    for r in runs:
        v = np.array(r[which])
        if len(v) < 5:
            continue
        num += np.sum(np.abs(v[1:-1] - (v[:-2] + v[1:-1] + v[2:]) / 3))
        den += np.sum(v[1:-1])
    return num / den if den else None


def perturbation(T):
    """Relative average perturbation: each period against the mean of its two neighbours (robust to glides)."""
    return float(np.mean(np.abs(T[1:-1] - (T[:-2] + T[1:-1] + T[2:]) / 3)) / np.mean(T))


def stats(x, voiced_event, screamy):
    out = {}
    out["peak_db"] = 20 * np.log10(np.max(np.abs(x)) + 1e-9)
    act = frames(x, int(0.02 * SR), int(0.01 * SR))
    rms = np.sqrt((act ** 2).mean(1))
    on = rms > 0.1 * rms.max()
    out["rms_db"] = 20 * np.log10(np.sqrt((rms[on] ** 2).mean()) + 1e-9) if on.any() else -99
    out["clip"] = bool(np.max(np.abs(x)) >= 0.999)
    out["steady"] = False
    # loudness: no 100 ms window of active frames with <0.1 dB spread
    db = 20 * np.log10(rms + 1e-9)
    w = 10
    for i in range(0, len(db) - w):
        seg, on_seg = db[i:i + w], on[i:i + w]
        if on_seg.all() and np.ptp(seg) < 0.1:
            out["steady"] = True
    if not voiced_event:
        return out
    t, f0, hnr, vo = track_f0(x)
    if vo.sum() > 5:
        v = f0[vo]
        out["f0"] = float(np.median(v))
        # pitch: no 100 ms stretch of voiced frames within 0.2 % of one value
        for i in range(0, len(f0) - w):
            if vo[i:i + w].all() and np.ptp(f0[i:i + w]) / np.mean(f0[i:i + w]) < 0.002:
                out["steady"] = True
        runs = cycle_match(x, t, f0, vo)
        cs = [c for r in runs for c in r[1]]
        if cs:
            rr = float(np.clip(np.median(cs), 0.01, 0.999))
            out["hnr"] = float(10 * np.log10(rr / (1 - rr)))   # from how well each cycle repeats the last
        if out["f0"] < 700:
            j = perturbation_runs(runs, 0)
            sh = perturbation_runs(runs, 2)
            if j is not None:
                out["jitter"] = float(j)
                out["shimmer"] = float(sh)
    return out


def max_corr(a, b):
    n = 1 << int(np.ceil(np.log2(len(a) + len(b))))
    fa, fb = np.fft.rfft(a, n), np.fft.rfft(b, n)
    cc = np.fft.irfft(fa * np.conj(fb), n)
    return float(np.max(np.abs(cc)) / (np.linalg.norm(a) * np.linalg.norm(b) + 1e-12))


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("-")]
    verbose = "-v" in sys.argv
    man = json.load(open(MANIFEST))
    fails, warns, rows = [], [], []
    for name, e in man.items():
        if args and not any(a in name for a in args):
            continue
        files = sorted(glob.glob(DIR + name + "[0-9]*.ogg"), key=lambda p: int(re.search(r"(\d+)\.ogg$", p).group(1)))
        files = [f for f in files if re.fullmatch(re.escape(name) + r"\d+\.ogg", os.path.basename(f))]
        if len(files) < 6:
            fails.append(f"{name}: only {len(files)} takes (need 6+)")
        sig = [load(f) for f in files]
        screamy = name.startswith(SCREAMY)
        for f, x in zip(files, sig):
            s = stats(x, e["voiced"], screamy)
            tag = os.path.basename(f)
            rows.append((tag, s))
            if s["clip"]:
                fails.append(f"{tag}: clips")
            if s["steady"]:
                fails.append(f"{tag}: perfectly steady pitch or loudness for over 100 ms")
            if e["voiced"] and "jitter" in s and not (JIT[0] <= s["jitter"] <= JIT[1]) and not screamy:
                warns.append(f"{tag}: jitter {s['jitter'] * 100:.1f} %")
            if e["voiced"] and "shimmer" in s and not (SHIM[0] <= s["shimmer"] <= SHIM[1]) and not screamy:
                warns.append(f"{tag}: shimmer {s['shimmer'] * 100:.1f} %")
            if e["voiced"] and "hnr" in s and not (HNR[0] - (4 if screamy else 0) <= s["hnr"] <= HNR[1]):
                warns.append(f"{tag}: HNR {s['hnr']:.1f} dB")
            if verbose:
                print(f"{tag:28s} peak {s['peak_db']:6.1f} rms {s['rms_db']:6.1f}"
                      + (f" f0 {s.get('f0', 0):6.0f} hnr {s.get('hnr', 0):5.1f}" if 'f0' in s else "")
                      + (f" jit {s['jitter'] * 100:4.1f}% shim {s['shimmer'] * 100:4.1f}%" if 'jitter' in s else ""))
        worst = 0.0
        for i in range(len(sig)):
            for j in range(i + 1, len(sig)):
                c = max_corr(sig[i], sig[j])
                worst = max(worst, c)
                if c >= 0.9:
                    fails.append(f"{name}{i + 1} and {name}{j + 1}: too alike (correlation {c:.2f})")
        if verbose or args:
            print(f"  {name}: {len(files)} takes, most alike pair {worst:.2f}")
    jit = [s["jitter"] for _, s in rows if "jitter" in s]
    hnr = [s["hnr"] for _, s in rows if "hnr" in s]
    print(f"\n{len(rows)} takes measured. voiced: {len(hnr)} with HNR (median {np.median(hnr) if hnr else 0:.1f} dB), "
          f"{len(jit)} with jitter (median {np.median(jit) * 100 if jit else 0:.2f} %)")
    lv = sorted(s["rms_db"] for _, s in rows)
    print(f"loudness (RMS dBFS) of takes: quietest {lv[0]:.1f}, median {lv[len(lv) // 2]:.1f}, loudest {lv[-1]:.1f}")
    print(f"WARN {len(warns)}" + ("" if not warns or not verbose else ":\n  " + "\n  ".join(warns)))
    print(f"FAIL {len(fails)}" + ("" if not fails else ":\n  " + "\n  ".join(fails)))
    sys.exit(1 if fails else 0)


if __name__ == "__main__":
    main()
