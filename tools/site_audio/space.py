"""Distance and walls, baked in: the same sound at four 'distances'. Far isn't just quiet: the high end is soaked up by the air, the sharp
start is smeared, and what's left is mostly the building's reverberation. Behind a wall, almost everything above a few hundred hertz is gone
and what remains is the low thud that carries through the structure."""
import numpy as np

from dsp import *

_IRS = {}
BASES = {"nt": 0, "nh": 100, "mt": 200, "mh": 300, "f": 400, "m": 500}


def _ir(kind, which):
    key = (kind, which)
    if key not in _IRS:
        r = np.random.default_rng(9000 + BASES[kind] + which)
        if kind == "nt":                                           # a small, boxed-in space: a few early bounces, a short tail
            _IRS[key] = make_ir(r, 0.5 + 0.1 * which, 0.28, early=True, spread=0.25)
        elif kind == "nh":                                         # a big concrete garage floor
            _IRS[key] = make_ir(r, 1.5 + 0.3 * which, 0.7, early=True, spread=0.6)
        elif kind == "mt":
            _IRS[key] = make_ir(r, 0.8 + 0.15 * which, 0.4, early=True, predelay=0.008, spread=0.5)
        elif kind == "mh":
            _IRS[key] = make_ir(r, 2.4 + 0.3 * which, 1.0, early=True, predelay=0.012, spread=1.0)
        elif kind == "f":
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


ALL = ("nt", "nh", "mt", "mh", "f", "m")
# loudness relative to the near variant (RMS), the way a real space falls off
REL_DB = {"nt": 0, "nh": 0, "mt": -3, "mh": -4, "f": -9, "m": -7}


def variants(x, rng, codes=ALL, loop=False):
    """The sound as heard: nt/nh in the same room (small boxed-in space / big garage floor), mt/mh across the hall (the same two),
    f far off in the building, m through a wall. A loop is tiled so its reverb wraps round seamlessly and the middle copy is kept."""
    which = int(rng.integers(0, 3))
    n0 = len(x)
    if loop:
        x = np.concatenate([x, x, x])
    else:
        x = np.concatenate([x, np.zeros(n_(0.4))])
    out = {}
    fl = {"nt": lambda: _mix(filt(x, air(16000, 1.2)), "nt", 1.0, 0.18, which),
          "nh": lambda: _mix(filt(x, air(16000, 1.2)), "nh", 1.0, 0.28, which),
          "mt": lambda: _mix(filt(x, air(6500, 1.3)), "mt", 0.7, 0.5, which),
          "mh": lambda: _mix(filt(x, air(6500, 1.3)), "mh", 0.55, 0.75, which),
          "f": lambda: _mix(filt(x, chain(air(2600, 1.4), hp(70, 2))), "f", 0.2, 1.15, which),
          "m": lambda: _mix(filt(x, chain(lp(520, 3), hp(45, 2), bumps((150, 2.5, 1.2)))), "m", 0.6, 0.35, which)}
    for k in codes:
        out[k] = fl[k]()
        if loop:
            out[k] = out[k][n0:2 * n0]
    ref = np.sqrt(np.mean(out["nh" if "nh" in out else codes[0]] ** 2)) + 1e-12
    for k in codes:
        out[k] = out[k] * (ref * 10 ** (REL_DB[k] / 20) / (np.sqrt(np.mean(out[k] ** 2)) + 1e-12))
    if not loop:
        out = {k: trim(v, 2e-3, 0.1) for k, v in out.items()}
    return out
