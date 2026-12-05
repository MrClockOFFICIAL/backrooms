"""Distance and walls, baked in: the same sound at four 'distances'. Far isn't just quiet: the high end is soaked up by the air, the sharp
start is smeared, and what's left is mostly the building's reverberation. Behind a wall, almost everything above a few hundred hertz is gone
and what remains is the low thud that carries through the structure."""
import numpy as np

from dsp import *

_IRS = {}


def _ir(kind, which):
    key = (kind, which)
    if key not in _IRS:
        r = np.random.default_rng(9000 + {"near": 0, "mid": 100, "far": 200, "muffled": 300}[kind] + which)
        if kind == "near":
            _IRS[key] = make_ir(r, 1.5 + 0.3 * which, 0.7, early=True, spread=0.6)
        elif kind == "mid":
            _IRS[key] = make_ir(r, 2.4 + 0.3 * which, 1.0, early=True, predelay=0.012, spread=1.0)
        elif kind == "far":
            _IRS[key] = make_ir(r, 3.0 + 0.4 * which, 1.3, early=False, predelay=0.04, spread=1.4)
        else:
            _IRS[key] = make_ir(r, 1.1 + 0.2 * which, 0.45, early=False, spread=0.5)
    return _IRS[key]


def _mix(x, kind, dry, wet, which):
    pad = np.concatenate([x, np.zeros(n_(0.2))])
    ir = _ir(kind, which)
    w = fftconv(pad, ir)
    out = np.zeros(max(len(pad), len(w)))
    out[:len(pad)] += pad * dry
    out[:len(w)] += w * wet
    return out


def variants(x, rng):
    """{'near','mid','far','muffled'}: the sound as heard in the same room, across the hall, from far in the building, and through a wall."""
    which = int(rng.integers(0, 3))
    x = np.concatenate([x, np.zeros(n_(0.4))])
    out = {}
    out["near"] = _mix(filt(x, air(16000, 1.2)), "near", 1.0, 0.28, which)
    out["mid"] = _mix(filt(x, air(6500, 1.3)), "mid", 0.55, 0.75, which)
    out["far"] = _mix(filt(x, chain(air(2600, 1.4), hp(70, 2))), "far", 0.2, 1.15, which)
    m = filt(x, chain(lp(520, 3), hp(45, 2), bumps((150, 2.5, 1.2))))
    out["muffled"] = _mix(m, "muffled", 0.6, 0.35, which)
    # loudness relative to 'near' (RMS), the way a real room falls off: across the hall -4 dB, far off -10, through a wall -12
    ref = np.sqrt(np.mean(out["near"] ** 2)) + 1e-12
    for k, db in (("mid", -4), ("far", -10), ("muffled", -12)):
        out[k] = out[k] * (ref * 10 ** (db / 20) / (np.sqrt(np.mean(out[k] ** 2)) + 1e-12))
    return {k: trim(v, 2e-3, 0.1) for k, v in out.items()}
