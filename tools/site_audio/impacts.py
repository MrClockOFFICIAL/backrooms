"""Struck things: hammers on wood, steel, pipe and concrete; dropped tools and boards; chains. Modal synthesis: every object has its own
ringing modes (frequencies, how fast each dies away), the blow excites them according to how hard the hammer is, and a short burst of
noise carries the click of the contact itself. Every call draws new modes, strengths and timing, so no two are alike."""
import numpy as np

from dsp import *

PLATE = np.array([1, 1.59, 2.14, 2.30, 2.65, 2.92, 3.50, 4.06, 4.20, 5.10, 5.90, 6.60])
BEAM = np.array([1, 2.756, 5.404, 8.933, 13.34, 18.64])


def _modes(rng, t, specs, contact_fc):
    """specs: (f, amp, decay seconds) each. Adds a beating partner to the strongest, drifts the pitch a hair as it rings."""
    y = np.zeros(len(t))
    gl = 1 + 0.0015 * np.exp(-t / 0.03)                        # pitch settles slightly after the blow
    cg = np.cumsum(gl) / SR
    for i, (f, a, d) in enumerate(specs):
        if f > 20000:
            continue
        a = a / (1 + (f / contact_fc) ** 2)                    # a soft hammer doesn't excite the high modes
        env = np.exp(-t / d)
        for part in (0, 1) if i < 5 else (0,):
            ff = f * (1 + (0 if part == 0 else rng.uniform(0.0008, 0.004)))
            y += a * (0.55 if part else 1.0) * env * np.sin(2 * np.pi * ff * cg + rng.uniform(0, 6.283))
    return y


def _click(rng, dur, lo, hi, decay, gain=1.0):
    t = tt(dur)
    return colored(rng, len(t), bp(lo, hi)) * np.exp(-t / decay) * gain


def hit_wood(rng, force=1.0, f0=None):
    """A claw hammer on framing timber or a plank: a woody knock, dead in a few hundredths of a second."""
    t = tt(0.5)
    f0 = f0 or rng.uniform(110, 280)
    d0 = rng.uniform(0.03, 0.09)
    specs = [(f0 * r * rng.uniform(0.97, 1.03), rng.uniform(0.4, 1.0) / (1 + 0.5 * k), d0 / (1 + 0.7 * k)) for k, r in enumerate([1, 2.4, 4.1, 6.7, 9.5])]
    specs.append((rng.uniform(55, 95), rng.uniform(0.1, 0.35), rng.uniform(0.06, 0.12)))          # the stud wall as a drum
    y = _modes(rng, t, specs, rng.uniform(2500, 5000))
    # the contact: a hard crack (the wood), and the steel head's tick on top of it. (Measured against a real hammer's spectrum these were far
    # too weak and too short: the knock came out as a dull thud. Now the crack carries the top end the way it does in a recording.)
    y += _click(rng, 0.5, rng.uniform(600, 1200), rng.uniform(4000, 8000), rng.uniform(0.004, 0.009) * 1.5, rng.uniform(0.9, 1.5) * 4)
    y += _click(rng, 0.5, 3000, 12000, 0.0025 * 1.5, 0.9 * rng.uniform(0.4, 1) * 4)
    return y * force


def hit_nail(rng, force=1.0, seat=0.0):
    """Driving a nail: seat 0..1 as it goes home (the pitch climbs and it gets brighter and shorter)."""
    y = hit_wood(rng, force, f0=rng.uniform(150, 230) * (1 + 0.35 * seat))
    t = tt(0.5)
    ping = np.sin(2 * np.pi * rng.uniform(3200, 5200) * t) * np.exp(-t / rng.uniform(0.004, 0.012)) * (0.15 + 0.35 * seat)
    y += ping
    return y


def hit_plate(rng, force=1.0, size="sheet"):
    """A hammer on sheet steel or a steel beam: bright strike, then a long inharmonic ring with beating."""
    beam = size == "beam"
    t = tt(2.2)
    f0 = rng.uniform(90, 300) if beam else rng.uniform(220, 820)
    d0 = rng.uniform(0.5, 1.4) if beam else rng.uniform(0.22, 0.7)
    specs = []
    for k, r in enumerate(PLATE):
        specs.append((f0 * r * rng.uniform(0.985, 1.015), rng.uniform(0.25, 1.0) / (1 + 0.45 * k), d0 / (1 + 0.55 * k)))
    y = _modes(rng, t, specs, rng.uniform(4000, 9000) if not beam else rng.uniform(2500, 5000))
    y += _click(rng, 2.2, 1500, 11000, rng.uniform(0.0008, 0.002), rng.uniform(0.8, 1.5))
    return y * force


def hit_pipe(rng, force=1.0):
    """A hammer, or a dropped spanner, on a steel pipe or rebar: bending modes of a free tube, ringing for most of a second."""
    t = tt(2.0)
    f0 = rng.uniform(170, 720)
    d0 = rng.uniform(0.35, 1.1)
    specs = [(f0 * r * rng.uniform(0.995, 1.005), rng.uniform(0.5, 1.0) / (1 + 0.4 * k), d0 / (1 + 0.6 * k)) for k, r in enumerate(BEAM)]
    specs.append((rng.uniform(2400, 4600), 0.25, 0.06))                                         # the wall's hoop ring
    y = _modes(rng, t, specs, rng.uniform(3000, 8000))
    y += _click(rng, 2.0, 1200, 9000, rng.uniform(0.001, 0.0025), rng.uniform(0.6, 1.2))
    return y * force


def hit_concrete(rng, force=1.0, tool="sledge"):
    """Hammer or chisel on concrete: a dull thud through a slab, a hard crack, then bits of grit settling."""
    t = tt(0.8)
    low = rng.uniform(55, 160)
    specs = [(low, 1.0, rng.uniform(0.05, 0.14)), (low * rng.uniform(1.8, 2.3), 0.6, rng.uniform(0.03, 0.07)), (low * rng.uniform(3.1, 4.2), 0.3, 0.03)]
    y = _modes(rng, t, specs, 700)
    hi = (1200, 5500) if tool == "sledge" else (2000, 7500)
    y += _click(rng, 0.8, hi[0], hi[1], rng.uniform(0.002, 0.005) if tool == "sledge" else 0.0018, 1.4 if tool == "chisel" else 1.0)
    for _ in range(rng.integers(1, 5)):                                                         # grit and chips falling
        at = rng.uniform(0.02, 0.28)
        c = _click(rng, 0.02, 2000, 8000, 0.002, rng.uniform(0.05, 0.25))
        y[n_(at):n_(at) + len(c)] += c
    return y * force


def sequence(rng, hit, n, interval, jitter=0.14, force=(0.75, 1.0), tail=1.2, speedup=0.0, **kw):
    """n blows, irregularly spaced: a person's rhythm, not a metronome. speedup shortens the gaps as it goes."""
    out = np.zeros(n_(n * interval * 1.6 + tail + 2.5))
    at = 0.0
    for k in range(n):
        f = rng.uniform(*force)
        kk = dict(kw)
        if hit is hit_nail:
            kk["seat"] = k / max(1, n - 1)
        place(out, hit(rng, force=f, **kk), at)
        at += interval * (1 + rng.uniform(-jitter, jitter)) * (1 - speedup * k / max(1, n))
        if rng.random() < 0.12:
            at += interval * rng.uniform(0.3, 0.7)                                              # a pause to line up the next
    return trim(out)


def board_drop(rng):
    """A plank or length of timber dropped on concrete: slap, then it bounces and rattles down."""
    out = np.zeros(n_(2.2))
    at, g = 0.0, 1.0
    for k in range(rng.integers(3, 7)):
        w = hit_wood(rng, g, f0=rng.uniform(120, 220)) * 0.8
        w[:n_(0.03)] += _click(rng, 0.03, 300, 2500, 0.008, 0.4 * g)
        place(out, w, at)
        at += rng.uniform(0.09, 0.18) * (0.62 ** k)
        g *= rng.uniform(0.5, 0.7)
    return trim(out)


def pipe_drop(rng):
    """A length of steel pipe dropped: clang, bounces getting closer together, a long ring."""
    out = np.zeros(n_(4.0))
    at, g = 0.0, 1.0
    for k in range(rng.integers(4, 9)):
        place(out, hit_pipe(rng, g * rng.uniform(0.85, 1.0)), at)
        at += rng.uniform(0.12, 0.3) * (0.66 ** k)
        g *= rng.uniform(0.55, 0.75)
    return trim(out)


def tool_drop(rng):
    """A spanner or a hand tool dropped on the floor: a few quick little clinks."""
    out = np.zeros(n_(1.6))
    at, g = 0.0, 1.0
    f0 = rng.uniform(1100, 3200)
    for k in range(rng.integers(2, 5)):
        t = tt(0.4)
        y = np.zeros(len(t))
        for r, a in ((1, 1.0), (2.76, 0.5), (5.4, 0.25)):
            y += a * np.sin(2 * np.pi * f0 * r * rng.uniform(0.99, 1.01) * t) * np.exp(-t / (rng.uniform(0.03, 0.09) / (1 + 0.5 * r)))
        y += _click(rng, 0.4, 2000, 10000, 0.001, 0.8)
        place(out, y * g, at)
        at += rng.uniform(0.05, 0.14) * (0.65 ** k)
        g *= rng.uniform(0.35, 0.6)
    return trim(out)


def sheet_slap(rng):
    """A sheet of plywood or board laid or dropped flat: a broad, hollow slap."""
    t = tt(0.9)
    y = colored(rng, len(t), bp(120, 1800)) * np.exp(-t / rng.uniform(0.04, 0.08))
    y += _modes(rng, t, [(rng.uniform(70, 130), 1.0, 0.12), (rng.uniform(190, 320), 0.6, 0.08), (rng.uniform(400, 700), 0.3, 0.05)], 1200)
    return trim(y)


def chain_rattle(rng, dur=2.2):
    """A chain being dragged or shaken: a rough pile of small metal clicks, thinning out."""
    out = np.zeros(n_(dur + 0.6))
    n = int(rng.uniform(25, 60) * dur)
    times = np.sort(rng.beta(1.2, 1.8, n) * dur)
    for at in times:
        f = rng.uniform(1800, 6500)
        t = tt(0.12)
        c = np.sin(2 * np.pi * f * t) * np.exp(-t / rng.uniform(0.005, 0.02)) + _click(rng, 0.12, 2500, 9000, 0.001, 0.5)
        place(out, c, at, rng.uniform(0.1, 0.6))
    out *= np.hanning(len(out)) ** 0.5
    return trim(out)


def scaffold_clank(rng):
    """Scaffold tubes and fittings knocked together: several short clanks of a hollow tube, close together."""
    out = np.zeros(n_(3.0))
    at = 0.0
    for k in range(rng.integers(2, 6)):
        place(out, hit_pipe(rng, rng.uniform(0.4, 1.0)) * 0.7, at)
        at += rng.uniform(0.06, 0.5)
    return trim(out)
