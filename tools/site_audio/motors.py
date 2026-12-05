"""Powered tools and plant: drills, saws, grinders, welding, compressors, a generator, ventilation. Each one is built from how the real
machine makes its noise: a motor whose speed sags under load and coasts down when released, gears and brushes whining at multiples of
its speed, a bit or blade or disc doing its noisy work on the material, and a housing that colours it all."""
import numpy as np

from dsp import *
from impacts import hit_wood, _click


def _harm(phase, speed, amps_fn, f_base, kmax=30, rng=None):
    """A comb of harmonics of a rotating part (f_base Hz at speed 1), shaped by amps_fn(frequency)."""
    n = len(phase)
    y = np.zeros(n)
    for k in range(1, kmax + 1):
        fk = f_base * k
        a = amps_fn(fk)
        if a < 0.01:
            continue
        y += a * np.sin(k * phase + (rng.uniform(0, 6.283) if rng is not None else 0)) * (1 if fk < 15000 else 0)
    return y


def _body(x, rng, tone=1.0):
    """The tool's housing: a few resonances, a little different on every take."""
    f = rng.uniform(0.85, 1.2)
    return filt(x, chain(bumps((380 * f, 3, 1.6 * tone), (1150 * f, 4, 1.1 * tone), (3000 * f, 3, 1.0 * tone)), hp(60, 2)))


def _speed(rng, n, up, down_at, down, bites=(), floor=0.0):
    """Motor speed (0..1): it spins up (exponentially), runs with slow wander, dips when the work bites, coasts down when released."""
    t = np.arange(n) / SR
    s = 1 - np.exp(-t / up)
    s = s * (1 + wander(rng, n, 1.3, 0.012))
    for at, depth, width in bites:
        s = s * (1 - depth * np.exp(-((t - at) / width) ** 2))
    after = t > down_at
    s = np.where(after, s * np.exp(-(t - down_at) / down), s)
    return np.maximum(s, floor)


def drill(rng, kind="concrete", dur=None):
    """A corded drill: 'concrete' (rotary hammer), 'wood', or 'metal'."""
    dur = dur or rng.uniform(5, 14)
    tail = {"concrete": 0.9, "wood": 1.3, "metal": 1.0}[kind] * 3
    n = n_(dur + tail)
    t = np.arange(n) / SR
    # the trigger: sometimes feathered on the way in, sometimes a stutter mid-way, then released
    bites = []
    at = rng.uniform(0.8, 1.6)
    while at < dur - 0.5:
        bites.append((at, rng.uniform(0.04, 0.16 if kind != "metal" else 0.25), rng.uniform(0.12, 0.5)))
        at += rng.exponential(1.4) + 0.3
    if rng.random() < 0.5:
        bites.append((rng.uniform(1.0, dur - 1.0), rng.uniform(0.35, 0.6), rng.uniform(0.05, 0.12)))            # a stutter: trigger eased and pressed
    s = _speed(rng, n, rng.uniform(0.12, 0.3), dur, rng.uniform(0.35, 0.8), bites)
    load = np.clip((1 - s) * 6, 0, 1) * (t < dur)
    biting = (t > 0.8) * (t < dur) * (0.55 + 0.45 * np.clip(wander(rng, n, 2, 1), -1, 1))
    f_arm = rng.uniform(170, 260) * (1 + wander(rng, n, 0.6, 0.004))
    ph = phase_of(f_arm * s)
    shape = lambda f: (1 / (1 + (f / 1100) ** 2) + 0.5 / (1 + ((f - 2600) / 900) ** 2)) * (0.9 + 0.1 * np.sin(f / 300))
    tonal = _harm(ph, s, shape, f_arm.mean() if hasattr(f_arm, "mean") else f_arm, 40, rng) * 0.35
    gear = np.sin(rng.integers(9, 16) * ph + 0.3) * 0.25 * (1 / (1 + 0.5))
    brush = colored(rng, n, bp(3500, 9500)) * (0.55 + 0.45 * np.sin(12 * ph)) * 0.07
    air = colored(rng, n, bp(250, 2600)) * 0.22 * s ** 2
    y = (tonal + gear) * s + brush * s + air
    if kind == "concrete":                                                         # the hammering action: 3000-4200 blows a minute, irregular
        fh = rng.uniform(52, 72)
        times, k = [], 0.0
        while k < dur + 0.3:
            i = int(min(n - 1, k * SR))
            k += (1 / (fh * max(0.2, s[i]))) * (1 + rng.uniform(-0.08, 0.08))
            if k < dur + 0.3:
                times.append(k)
        times = np.array(times)
        idx = np.minimum((times * SR).astype(int), n - 1)
        amps = rng.uniform(0.5, 1.0, len(times)) * (0.35 + 0.65 * biting[idx]) * s[idx]
        tpl = colored(rng, n_(0.012), bp(1200, 6500)) * np.exp(-np.arange(n_(0.012)) / SR / 0.0013) + 0.7 * np.sin(2 * np.pi * rng.uniform(120, 200) * np.arange(n_(0.012)) / SR) * np.exp(-np.arange(n_(0.012)) / SR / 0.006)
        y += fftconv(impulse_train(n, times, amps), tpl)[:n] * 0.5
        y += colored(rng, n, bp(900, 5500)) * 0.28 * biting * s                        # the bit grinding through stone
        y += colored(rng, n, bp(80, 400)) * 0.35 * biting * s                          # the wall's own boom
    elif kind == "wood":
        y += colored(rng, n, bp(300, 3500)) * 0.18 * biting * s * (0.7 + 0.3 * np.sin(2 * np.pi * 6 * t))     # chips pulling out
        y += colored(rng, n, bp(80, 350)) * 0.12 * biting * s
    else:                                                                         # a bit in steel: a friction squeal that comes and goes
        fs = rng.uniform(1500, 3400) * (1 + wander(rng, n, 4, 0.02)) * (0.9 + 0.1 * s)
        chatter = np.clip(0.4 + 0.6 * wander(rng, n, 3.5, 1), 0, 1)
        y += np.sin(phase_of(fs)) * 0.18 * biting * s * chatter
        y += colored(rng, n, bp(1500, 7000)) * 0.12 * biting * s * chatter
        y += colored(rng, n, bp(100, 500)) * 0.12 * biting * s
    y = _body(y, rng)
    return trim(y)


def driver(rng, screws=None):
    """A cordless drill/driver putting in screws: a whine that climbs, bogs down as each one seats, then the clutch ratchets."""
    screws = screws or rng.integers(2, 6)
    out = np.zeros(n_(screws * 3 + 2))
    at = rng.uniform(0.1, 0.5)
    for _ in range(screws):
        run = rng.uniform(0.35, 0.9)
        d = run + rng.uniform(0.25, 0.5)
        n = n_(d + 0.5)
        t = np.arange(n) / SR
        s = (1 - np.exp(-t / 0.06)) * np.where(t < run, 1 - 0.38 * (t / run) ** 2, 0.62 * np.exp(-(t - run) / 0.05))
        f = rng.uniform(900, 1500) * s
        ph = phase_of(f)
        y = (np.sin(ph) + 0.5 * np.sin(2 * ph) + 0.25 * np.sin(3 * ph)) * 0.4 * s + colored(rng, n, bp(2500, 8000)) * 0.05 * s
        y += colored(rng, n, bp(150, 1200)) * 0.15 * s
        cl = (t > run) * (t < run + rng.uniform(0.2, 0.4))                      # the clutch slipping: a rough ratchet
        rate = rng.uniform(26, 38)
        rat = np.maximum(0, np.sin(2 * np.pi * rate * (t - run))) ** 2
        y += cl * rat * colored(rng, n, bp(500, 4000)) * 0.9
        y = _body(y, rng, 0.8)
        place(out, y, at)
        at += d + rng.uniform(0.4, 1.6)
    return trim(out)


def circular_saw(rng, cut=None):
    """A circular saw: spins up, idles, bites into a board (the pitch sags, the whole thing roars), comes through, runs down."""
    cut = cut or rng.uniform(2.0, 4.5)
    idle = rng.uniform(0.5, 1.3)
    t0 = 0.9 + idle
    dur = t0 + cut + rng.uniform(0.3, 0.8)
    n = n_(dur + 3.5)
    t = np.arange(n) / SR
    ce = smoothstep_env(n, [(0, 0), (t0, 0), (t0 + 0.12, 1), (t0 + cut - 0.1, 1), (t0 + cut, 0), (n / SR, 0)])
    ce = ce * (0.75 + 0.25 * (1 + wander(rng, n, 4, 1)) / 1)
    s = _speed(rng, n, 0.45, dur, 1.0, [(t0 + 0.06, 0.12, 0.35)])
    s = s * (1 - 0.1 * ce)
    f_arm = rng.uniform(210, 250)
    ph = phase_of(f_arm * s)
    shape = lambda f: 1 / (1 + (f / 2000) ** 2.0) + 0.6 / (1 + ((f - 3600) / 800) ** 2)
    tonal = _harm(ph, s, shape, f_arm, 40, rng) * 0.22
    blade = np.sin(phase_of(rng.uniform(1700, 2300) * s)) * 0.14 * (1 + 0.6 * ce)
    y = (tonal + blade) * s + colored(rng, n, bp(3000, 10000)) * 0.05 * s
    y += colored(rng, n, bp(200, 3000)) * 0.18 * s ** 2                                   # fan and air
    y += colored(rng, n, bp(1200, 9000)) * 0.65 * ce * s                                  # the teeth in the wood
    y += colored(rng, n, bp(120, 700)) * 0.55 * ce * s * (0.7 + 0.3 * np.sin(2 * np.pi * rng.uniform(5, 9) * t))   # the board buzzing
    y = _body(y, rng, 1.3)
    out = y
    place(out, hit_wood(rng, 0.7, f0=rng.uniform(120, 220)), t0 + cut + 0.05)               # the offcut falling
    return trim(out)


def angle_grinder(rng, dur=None):
    """An angle grinder: a shriek that bites into steel in separate presses, sparks sizzling, coasting down after."""
    dur = dur or rng.uniform(5, 11)
    n = n_(dur + 4)
    t = np.arange(n) / SR
    pts = [(0, 0), (0.9, 0)]
    at = 1.1
    while at < dur - 0.4:
        d = rng.uniform(0.6, 2.4)
        pts += [(at, 0), (at + 0.05, rng.uniform(0.7, 1.0)), (at + d, rng.uniform(0.6, 1.0)), (at + d + 0.06, 0)]
        at += d + rng.uniform(0.25, 1.2)
    pts.append((n / SR, 0))
    ce = smoothstep_env(n, pts)
    ce = ce * (0.8 + 0.2 * wander(rng, n, 5, 1))
    s = _speed(rng, n, 0.5, dur, 1.3, [])
    s = s * (1 - 0.1 * ce)
    f_arm = rng.uniform(160, 190)
    ph = phase_of(f_arm * s)
    shape = lambda f: np.exp(-((f - 2800) / 1400) ** 2) * 1.0 + 0.15 / (1 + (f / 600) ** 2)
    y = _harm(ph, s, shape, f_arm, 70, rng) * 0.12 * s
    y += colored(rng, n, bp(2200, 9000)) * (0.12 * s + 0.55 * ce * s)                    # the disc on steel
    y += colored(rng, n, bp(150, 900)) * (0.1 + 0.25 * ce) * s
    dens = 700 * ce * s
    spk = (rng.random(n) < dens / SR) * rng.uniform(0.3, 1.0, n)                             # sparks hitting: sizzle
    y += fftconv(spk, colored(rng, n_(0.004), bp(4000, 10000)) * np.exp(-np.arange(n_(0.004)) / SR / 0.0008))[:n] * 0.5
    y = _body(y, rng, 0.8)
    return trim(y)


def hand_saw(rng, strokes=None):
    """A handsaw through a board: the rasp of each push, the lighter pull, the rhythm drifting as the arm tires."""
    strokes = strokes or rng.integers(8, 20)
    out = np.zeros(n_(strokes * 1.0 + 2))
    at, period = 0.0, rng.uniform(0.45, 0.7)
    for k in range(strokes):
        p = period * (1 + rng.uniform(-0.1, 0.1))
        n = n_(p)
        t = np.arange(n) / SR
        u = t / p
        vel = np.sin(np.pi * u)                                                          # a stroke: slow, fast, slow
        push = (u < 0.55)
        env = np.where(push, 1.0, 0.45) * vel ** 0.8
        teeth = 0.55 + 0.45 * np.sin(2 * np.pi * np.cumsum(rng.uniform(34, 52) * vel) / SR)
        y = colored(rng, n, bp(900, 5500)) * env * teeth * 0.8
        y += colored(rng, n, bp(180, 700)) * env * 0.35
        y += np.sin(2 * np.pi * rng.uniform(1300, 2100) * t) * env * 0.05
        place(out, y, at)
        at += p * rng.uniform(0.92, 1.1)
        period *= 1.0 + rng.uniform(-0.01, 0.03)
    place(out, hit_wood(rng, 0.5, f0=rng.uniform(140, 200)), at)                         # the cut piece drops
    out = filt(out, bumps((260, 3, 0.8), (700, 3, 0.6)))
    return trim(out)


def welding(rng, dur=None):
    """Arc welding: a hiss, crackling spatter, a mains buzz; struck in bursts with short pops, pausing to reposition."""
    dur = dur or rng.uniform(4, 10)
    n = n_(dur + 0.5)
    t = np.arange(n) / SR
    pts = [(0, 0)]
    at = 0.1
    while at < dur - 0.3:
        d = rng.uniform(0.6, 3.0)
        pts += [(at, 0), (at + 0.02, 1), (at + d, rng.uniform(0.7, 1.0)), (at + d + 0.03, 0)]
        at += d + rng.uniform(0.3, 1.3)
    pts.append((n / SR, 0))
    on = smoothstep_env(n, pts)
    y = colored(rng, n, bp(1800, 12000)) * 0.22 * on * (0.8 + 0.2 * wander(rng, n, 9, 1))
    hum = sum(np.sin(2 * np.pi * 120 * k * t + 0.5 * k) / k for k in range(1, 12)) * 0.05 * on
    y += hum
    sp = (rng.random(n) < (140 + 120 * on) / SR) * rng.uniform(0.2, 1.0, n) * on
    pop = colored(rng, n_(0.003), bp(1500, 9000)) * np.exp(-np.arange(n_(0.003)) / SR / 0.0006)
    y += fftconv(sp, pop)[:n] * 0.9
    return trim(y)


def compressor(rng, run=None):
    """A reciprocating compressor cycling: grunts up to speed, thumps along as the tank fills, vents with a hiss, coasts to a stop."""
    run = run or rng.uniform(10, 24)
    n = n_(run + 5.5)
    t = np.arange(n) / SR
    up = rng.uniform(0.7, 1.4)
    s = _speed(rng, n, up * 0.55, run, rng.uniform(1.4, 2.4), [(run - 1, 0, 1)])
    s = s * (1 - 0.04 * np.clip(t / run, 0, 1))                                              # a little slower as the pressure builds
    fc = rng.uniform(21, 27)
    times, k = [], 0.0
    while k < run + 4:
        i = int(min(n - 1, k * SR))
        k += (1 / (2 * fc * max(0.15, s[i]))) * (1 + rng.uniform(-0.012, 0.012))
        times.append(k)
    times = np.array(times)
    idx = np.minimum((times * SR).astype(int), n - 1)
    amps = (1 + 0.45 * (np.arange(len(times)) % 2)) * rng.uniform(0.85, 1.0, len(times)) * s[idx] * (0.8 + 0.5 * np.clip(times / run, 0, 1))
    tl = n_(0.05)
    tt_ = np.arange(tl) / SR
    tpl = np.sin(2 * np.pi * rng.uniform(95, 150) * tt_) * np.exp(-tt_ / 0.016) + colored(rng, tl, bp(1000, 4200)) * np.exp(-tt_ / 0.004) * 0.45
    y = fftconv(impulse_train(n, times, amps), tpl)[:n] * 0.9
    ph = phase_of(120 * s)
    y += sum(np.sin(k * ph) / k ** 1.2 for k in range(1, 9)) * 0.09 * s                      # motor hum, twice the mains
    y += colored(rng, n, bp(150, 1800)) * 0.12 * s
    y = filt(y, bumps((rng.uniform(300, 500), 3, 1.2)))
    b0 = run + 0.15
    bl = n_(rng.uniform(0.45, 0.9))
    bt = np.arange(bl) / SR
    blow = colored(rng, bl, bp(1800, 10000)) * np.exp(-bt / rng.uniform(0.12, 0.3)) * 1.1
    blow[:n_(0.01)] *= np.linspace(0, 1, n_(0.01))
    place(y, blow, b0, 0.9)
    return trim(y)


def generator(rng, dur=40.0):
    """A diesel generator running under load: uneven firing knock, exhaust rumble, a fan, revs wandering as the load changes. Loops."""
    n = n_(dur)
    t = np.arange(n) / SR
    s = 1 + wander(rng, n, 0.25, 0.012)
    ev = rng.uniform(min(8, dur * 0.3), max(dur - 8, dur * 0.6))                                                           # someone switches something big on
    s = s * (1 - 0.035 * np.exp(-((t - ev) / 0.9) ** 2) * (t > ev - 0.5))
    ff = 60.0
    times, k = [], 0.0
    while k < dur:
        i = int(min(n - 1, k * SR))
        k += (1 / (ff * s[i])) * (1 + rng.uniform(-0.035, 0.035))
        times.append(k)
    times = np.array(times)
    idx = np.minimum((times * SR).astype(int), n - 1)
    amps = rng.uniform(0.55, 1.0, len(times)) * (1 - 0.35 * (rng.random(len(times)) < 0.06))      # a weak firing now and then
    tl = n_(0.05)
    tt_ = np.arange(tl) / SR
    tpl = np.sin(2 * np.pi * 105 * tt_) * np.exp(-tt_ / 0.016) + 0.7 * colored(rng, tl, bp(700, 3200)) * np.exp(-tt_ / 0.0045)
    y = fftconv(impulse_train(n, times, amps), tpl)[:n] * 0.8
    y += colored(rng, n, bp(35, 260)) * 0.5 * (0.8 + 0.2 * np.sin(phase_of(ff * s)))        # exhaust
    y += colored(rng, n, bp(300, 3200)) * 0.1                                                # the fan
    y += np.sin(phase_of(30 * s)) * 0.25 + 0.15 * np.sin(phase_of(90 * s))
    y += colored(rng, n, bp(1200, 5000)) * 0.03 * (0.6 + 0.4 * np.sin(phase_of(30 * s)))     # valve train
    y = filt(y, bumps((220, 2, 0.8), (800, 2, 0.5)))
    return loopify(y, 2.0)


def vent(rng, dur=45.0):
    """Ventilation: rushing air through ducts with their own resonances, a fan's blade tone, slow surges. Loops."""
    n = n_(dur + 2)
    t = np.arange(n) / SR
    y = colored(rng, n, chain(bp(50, 3200), tilt(-5))) * (1 + wander(rng, n, 0.18, 0.18))
    y = filt(y, bumps((rng.uniform(85, 110), 7, 2.2), (rng.uniform(170, 220), 7, 1.8), (rng.uniform(260, 330), 7, 1.2), (rng.uniform(900, 1300), 3, 0.6)))
    fb = rng.uniform(95, 125) * (1 + wander(rng, n, 0.1, 0.004))
    ph = phase_of(fb)
    y += (np.sin(ph) * 0.35 + np.sin(2 * ph) * 0.14 + np.sin(3 * ph) * 0.06) * (1 + 0.4 * np.sin(phase_of(rng.uniform(5.3, 6.7) * np.ones(n)) * 0.0 + 2 * np.pi * 0.37 * t))
    y += np.sin(phase_of(fb * 1.013)) * 0.12
    y += colored(rng, n, bp(1500, 8000)) * 0.04 * (1 + wander(rng, n, 0.4, 0.4))
    return loopify(y, 2.0)


def hum(rng, dur=40.0, f=60.0):
    """A big electrical hum: mains harmonics beating against each other, with a faint rattle. Loops."""
    n = n_(dur + 2)
    t = np.arange(n) / SR
    y = np.zeros(n)
    for k, a in ((2, 0.6), (4, 0.35), (6, 0.2), (8, 0.15), (3, 0.12), (10, 0.08)):
        y += a * np.sin(2 * np.pi * f * k * (1 + rng.uniform(-0.0006, 0.0006)) * t + rng.uniform(0, 6)) * (1 + wander(rng, n, 0.3, 0.3))
    y += colored(rng, n, bp(40, 400)) * 0.25
    y += colored(rng, n, bp(2000, 6000)) * 0.012
    return loopify(y, 2.0)
