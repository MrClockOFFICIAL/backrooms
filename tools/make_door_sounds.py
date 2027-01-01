"""The doors' and fittings' sounds, each built from the thing that makes it: a panel's own plate modes from its real size and thickness, every bolt an
event of its own, gear teeth meeting under load, rollers over rail joints, chain links over sprockets, oil through a valve, a rubber gasket letting go.
All of it stands in a room (tools/acoustics/room.py): a concrete passage, or a hall for the big ones; "_far" is the same thing from a long way off or
through a wall. No recordings are used. Nothing here has been heard by ear: tools/acoustics/check_doors.py measures it.

    python3 tools/make_door_sounds.py [regex] [--jobs N]      (then --register alone writes sounds.json and the subtitles)
"""
import json, os, re, sys, zlib
from multiprocessing import Pool
import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [os.path.join(HERE, "acoustics"), os.path.join(HERE, "site_audio")]
import room as ac
import dsp as D
from dsp import SR, bp, lp, hp, bumps, chain, filt, colored, place, tt, n_, wander, impulse_train, smoothstep_env, loopify

ROOT = "src/main/resources/assets/backrooms/"
OUT = ROOT + "sounds/doors/"

# ---- the doors ------------------------------------------------------------------------------------------------------------------------------
# thickness of a leaf (m), its steel skin (m), what fills it (kg/m2), loss factor of the panel and of its skin, how loose its fittings are, what drives it
STYLES = {"facility": (.375, .004, 70, .075, .050, .15, "motor"), "bolted": (.625, .006, 60, .028, .012, 1.0, "motor"), "chevron": (.5, .005, 60, .040, .020, .45, "motor"),
          "bulkhead": (.69, .008, 90, .022, .010, .8, "hydraulic"), "blast": (.5, .012, 620, .110, .070, .05, "motor"), "vault": (.625, .014, 700, .060, .030, .2, "motor")}
KINDS = {"facility": "1x2 2x2 3x3", "bolted": "1x2 2x2 3x2 3x3 4x3 4x4", "chevron": "1x2 2x2 3x3 4x3", "bulkhead": "2x2 3x3 4x3 4x4", "blast": "1x2 2x2 3x3", "vault": "3x3 4x4"}
OPEN = {"1x2": 1.0, "2x2": 1.4, "3x2": 1.6, "3x3": 2.0, "4x3": 2.6, "4x4": 3.2}
RANGE = {"1x2": 16, "2x2": 24, "3x2": 28, "3x3": 34, "4x3": 42, "4x4": 48}
LIFTS = ["facility_3x3", "bolted_3x3", "bolted_4x4"]


def doors():
    return [(s, int(z[0]), int(z[2])) for s, zs in KINDS.items() for z in zs.split()]


def modes(w, h, style):
    """Bending modes of one leaf, as a ribbed steel sandwich held at its edges: f = pi/2 sqrt(D/m) (i2/w2 + j2/h2)."""
    d, skin, fill, eta, eskin, loose, drive = STYLES[style]
    core = .015                                                              # ribs only, not a solid core: it shears, so it's far softer than the two skins alone would say
    stiff = core * 210e9 * skin * d * d / 2 / (1 - .09)
    mass = 2 * 7850 * skin + fill
    c = np.pi / 2 * np.sqrt(stiff / mass)
    return [(c * ((i / w) ** 2 + (j / h) ** 2), i, j) for i in range(1, 7) for j in range(1, 7)], mass * w * h, eta, eskin


def ringing(rng, dur, fs, amps, eta, longest=1.3):
    t = tt(dur)
    y = np.zeros(len(t))
    for f, a in zip(fs, amps):
        if f > 9000 or a == 0: continue
        f *= rng.uniform(.985, 1.015)
        tau = min(longest, 1 / (np.pi * f * eta * rng.uniform(.8, 1.25)))
        k = min(len(t), n_(tau * 8))
        q = t[:k]
        y[:k] += a * np.exp(-q / tau) * np.sin(2 * np.pi * f * (q + .0012 * np.exp(-q / .02)) + rng.uniform(0, .6))
    return y


def panel(rng, dur, w, h, style, hard=.004, skin=1.0):
    """A leaf struck at its edge. hard: how long the blow lasts (a rubber seal makes it long, bare steel short)."""
    fs, mass, eta, eskin = modes(w, h, style)
    u, v = rng.uniform(.02, .12), rng.uniform(.25, .75)
    f = [x[0] for x in fs]
    a = [abs(np.sin(i * np.pi * (u + .08)) * np.sin(j * np.pi * v)) / (1 + (q * hard * 2) ** 2) ** .5 / (1 + q / 500) for q, i, j in fs]
    held = np.array([q ** 2 / o for q, o in zip(a, f)])                       # what each would put out in all. The frame holds the edges, so no one mode ever runs away with it
    lid = np.sort(held)[-4] * 1.2
    a = np.array(a) * np.sqrt(np.minimum(1, lid / (held + 1e-15)))
    y = ringing(rng, dur, np.array(f) * rng.uniform(.955, 1.045), a, eta)
    y /= np.max(np.abs(y)) + 1e-9
    plate = np.exp(rng.uniform(np.log(170), np.log(3600), 44))               # the skin between its ribs
    s = ringing(rng, dur, plate, rng.uniform(.3, 1, 44) / (1 + plate / 700) / (1 + plate * hard), eskin, .6)
    return y + skin * .5 * s / (np.max(np.abs(s)) + 1e-9)


def ground(rng, dur, w, h):
    """The floor and the wall it's set in, giving a little: 24 to 80 Hz, soon over."""
    base = 62 / (1 + (w * h) / 11)
    t = tt(dur)
    r = np.array([1, 1.27, 1.55, 1.9, 2.3, 2.8, 3.4]) * rng.uniform(.9, 1.1, 7)
    y = ringing(rng, dur, base * r, rng.uniform(.5, 1, 7) / r, .16, .5)
    return y + .5 * colored(rng, len(t), bp(22, 90, 2)) * np.exp(-t / (.10 + w * h * .012)) * np.minimum(1, t / .006)


def steel(rng, dur, lo=900, hi=7000, n=14, eta=.006, contact=.0006, longest=.35):
    """A small hard piece of steel on another: a bolt, a clamp's dog, a hook."""
    f = np.exp(rng.uniform(np.log(lo), np.log(hi), n))
    y = ringing(rng, dur, f, rng.uniform(.25, 1, n) / (1 + f * contact), eta, longest)
    t = tt(dur)
    return y / (np.max(np.abs(y)) + 1e-9) + .7 * colored(rng, len(t), bp(lo * .7, min(14000, hi * 1.5), 2)) * np.exp(-t / .0025) * .5


def scrape(rng, dur, lo=350, hi=5200, rate=210, rough=1.0):
    """Steel dragging in steel: it sticks and slips, unevenly."""
    n = n_(dur)
    at = np.cumsum(rng.exponential(1 / rate, int(rate * dur * 1.6) + 4) * (1 + .5 * np.sin(np.linspace(0, rng.uniform(4, 11), int(rate * dur * 1.6) + 4))))
    at = at[at < dur]
    x = impulse_train(n, at, rng.lognormal(0, .7, len(at)) * rng.choice([-1, 1], len(at)))
    x = filt(x, chain(bumps((rng.uniform(600, 900), 5, 3), (rng.uniform(1500, 2300), 6, 2.5), (rng.uniform(3000, 4300), 7, 1.8)), bp(lo, hi, 2)))
    x = x / (np.std(x) + 1e-9) + rough * .5 * colored(rng, n, bp(lo * 2, hi, 1)) * (1 + .5 * wander(rng, n, 24))
    return x / (np.max(np.abs(x)) + 1e-9)


def grit(rng, dur, many=60, start=.12):
    """What comes off the ceiling, landing."""
    y = np.zeros(n_(dur))
    for _ in range(many):
        k = tt(.012)
        place(y, colored(rng, len(k), bp(1800, 9000, 1)) * np.exp(-k / rng.uniform(.0008, .003)) * rng.lognormal(-1, .8), start + rng.beta(1.4, 3) * (dur - start - .1))
    return y / (np.max(np.abs(y)) + 1e-9)


def rattle(rng, dur, many, start=.02, tau=.16, lo=700, hi=5200):
    """Loose things knocking about in their sleeves, less and less."""
    y, at, gap = np.zeros(n_(dur)), start, rng.uniform(.018, .034)
    for i in range(many):
        a = np.exp(-(at - start) / tau)
        if a < .02 or at > dur - .1: break
        place(y, steel(rng, .09, lo, hi, 7, .02), at, a * rng.uniform(.4, 1))
        at += gap * rng.uniform(.6, 1.6)
    return y


# ---- what drives them ---------------------------------------------------------------------------------------------------------------------------

def gears(rng, speed, mesh, teeth=17, housing=((420, 4, 2.2), (980, 5, 1.6), (2300, 5, 1.2)), whine=1.0):
    """An AC gear motor: teeth meeting, each a little different and the same ones coming round again out of step with the second wheel; the core humming; the fan."""
    n = len(speed)
    ph = np.cumsum(mesh * np.maximum(speed, 0)) / SR
    k = np.nonzero(np.diff(np.floor(ph)))[0]
    a, b = rng.normal(1, .22, teeth), rng.normal(1, .16, teeth * 2 + 3)
    i = np.arange(len(k))
    x = np.zeros(n)
    j = np.clip(k + rng.normal(0, 7, len(k)).astype(int), 0, n - 1)
    np.add.at(x, j, a[i % teeth] * b[i % len(b)] * rng.normal(1, .25, len(k)))
    x = filt(x, chain(bumps(*housing), hp(130), lp(4200, 1)))
    x = whine * x / (np.std(x) + 1e-9)
    t = np.arange(n) / SR
    mains = 120 + .15 * wander(rng, n, .7)
    p = 2 * np.pi * np.cumsum(mains) / SR
    hum = sum(np.sin(p * h + rng.uniform(0, 6)) * g * (1 + .25 * wander(rng, n, 9 + h)) for h, g in ((1, 1), (2, .5), (3, .35), (5, .16), (7, .1)))
    air = colored(rng, n, bp(260, 2600, 1)) * (.6 + .4 * wander(rng, n, 7))
    s = np.clip(speed, 0, 1.3)
    return (x * .55 + hum * .35 + air * .5 * s) * np.sqrt(s)


def oil(rng, flow):
    """A pump and oil through a valve: a whine that climbs with the flow (nine pistons, none quite alike), a gurgle, a hiss in the throat of the valve."""
    n = len(flow)
    pump = gears(rng, .75 + .25 * flow, 310, 9, ((620, 5, 2.6), (1250, 6, 2), (2050, 6, 1.2)), .8)
    gurgle = colored(rng, n, bp(90, 420, 2)) * (1 + .9 * wander(rng, n, 13)) * .8
    hiss = colored(rng, n, bp(1700, 7500, 1)) * .3 * (1 + .3 * wander(rng, n, 5))
    return pump * .6 + (gurgle + hiss) * flow


def rollers(rng, n, heavy, squeal=0.0):
    """Steel rollers on a rail: rolling roughness, a flat spot or two on the rollers, now and then a squeal where one has worn."""
    y = colored(rng, n, chain(bumps((150 / heavy ** .3, 2, 2), (520, 3, 1.4), (1700, 4, 1)), bp(70, 3600, 1))) * (1 + .45 * wander(rng, n, 17))
    at = np.cumsum(rng.normal(.21, .035, int(n / SR / .15) + 3))
    for q in at[at < n / SR - .1]: place(y, steel(rng, .06, 300, 2400, 8, .05) * rng.uniform(.5, 1.6), q)
    if squeal:
        f = rng.uniform(1300, 1900) * (1 + .05 * wander(rng, n, 6) + .012 * colored(rng, n, lp(90)))
        p = 2 * np.pi * np.cumsum(f) / SR
        gate = np.clip(wander(rng, n, 2.3) * 2.2 - .7, 0, 1)
        y += squeal * gate * (np.sin(p) + .5 * np.sin(2 * p + 1) + .3 * np.sin(3 * p)) * (.7 + .5 * colored(rng, n, lp(160)))
    return y


def links(rng, n, rate, heavy=1.0):
    """A chain over a sprocket: a link drops into its tooth every so far, not one the same."""
    y = np.zeros(n)
    at = np.cumsum(rng.normal(1 / rate, .13 / rate, int(n / SR * rate * 1.2) + 4))
    for i, q in enumerate(at[at < n / SR - .12]): place(y, steel(rng, .1, 500 / heavy ** .3, 4200, 9, .02) * rng.uniform(.4, 1.1) * (1.25 if i % 2 else 1), q)
    return y


# ---- rooms ------------------------------------------------------------------------------------------------------------------------------------

_IR = {}


def room(which, seed):
    k = (which, seed % 3)
    if k not in _IR:
        r = {"passage": ac.Room(3.4, 15, 3.1, "concrete", clutter=.10), "hall": ac.Room(22, 34, 10, "concrete", clutter=.06), "duct": ac.Room(.9, 12, .9, "tile", clutter=.05)}[which]
        src = {"passage": (1.6, 6, 1.4), "hall": (10, 14, 1.6), "duct": (.45, 4, .4)}[which]
        off = (k[1] - 1) * .7
        mic = {"passage": (1.4, 9 + off, 1.6), "hall": (12 + off, 20, 1.6), "duct": (.4, 7 + off, .5)}[which]
        _IR[k] = ac.impulse_response(r, src, mic, 40 + k[1])
    return _IR[k]


def finish(rng, x, peak, where="passage", wet=.42, seed=0, floor=1.0):
    """Into its room, brought to its level, the end let die away; and always the faint air of the place, never nothing at all."""
    y = ac.apply(np.asarray(x, float), room(where, seed), wet)
    y = filt(y, hp(18, 2))
    y *= peak / (np.max(np.abs(y)) + 1e-9)
    e = np.abs(y)
    last = np.nonzero(e > peak * .0035)[0]
    y = y[:min(len(y), (last[-1] if len(last) else len(y)) + n_(.05))]
    y = y + colored(rng, len(y), bp(60, 2500, 1)) * 5e-4 * floor
    a, b = n_(.002), min(len(y) // 3, n_(.18))
    y[:a] *= np.linspace(0, 1, a)
    y[-b:] *= np.cos(np.linspace(0, np.pi / 2, b)) ** 2
    return y


def far(rng, x, peak, metres=34):
    """From a long way down the building, or with a wall between: the lows, and little else."""
    y = filt(ac.air_absorb(ac.through_wall(x, 55), metres), chain(hp(24, 2), lp(900, 1)))
    y = ac.apply(y, room("hall", 1), .75)
    return finish(rng, y, peak, "passage", .3)


# ---- each thing -----------------------------------------------------------------------------------------------------------------------------------

def leaf(style, w):
    return w if style in ("vault",) or w == 1 else w / 2


def slam(rng, style, w, h, take):
    d, skin, fill, eta, eskin, loose, drive = STYLES[style]
    big = w * h / 16
    dur = 1.3 + 1.6 * big
    y = np.zeros(n_(dur))
    lw = leaf(style, w)
    v = rng.uniform(.82, 1.08)
    hard = {"facility": .0065, "blast": .005, "vault": .004}.get(style, .0028) * rng.uniform(.85, 1.2)
    seal = colored(rng, n_(.09), bp(60, 480, 2)) * np.hanning(n_(.09))
    place(y, seal, 0, .16)
    at = .055
    # a zigzag's teeth meet one side and then the other; two leaves never quite meet at once
    hits = [(0, 1), (rng.uniform(.028, .046), .8)] if style == "chevron" else [(0, 1)] if w == 1 or style == "vault" else [(0, 1), (rng.uniform(.004, .013), .55)]
    for o, g in hits:
        place(y, panel(rng, dur - .2, lw, h, style, hard, .35 + loose * .6), at + o, g * v)
        place(y, steel(rng, .5, 380 / (1 + big), 4600, 20, .012 + eta * .25, hard * .3, .22), at + o, g * (.22 if style == "facility" else .5))
    place(y, ground(rng, dur - .2, w, h), at + .004, (.55 + .9 * big) * v)
    if style == "blast" or style == "vault": place(y, ground(rng, dur - .3, w, h), at + .02, .6)
    place(y, rattle(rng, dur - .1, int(4 + 22 * loose), .03, .1 + .16 * loose), at, .10 + .20 * loose)
    if style == "bulkhead":                                                                            # its pipes ring on
        fs = rng.uniform(210, 330) * np.array([1, 2.76, 5.4, 8.9])
        place(y, ringing(rng, dur - .2, fs, [1, .8, .6, .3], .0045, .7), at + .003, .11)
    if big > .3: place(y, grit(rng, dur - .1, int(130 * big)), at, .02 + .05 * big)
    return y


def bolt(rng, style, take):
    """One bolt drawn or shot: it drags in its sleeve, bottoms out, rings. (The blast door's and the vault's are clamps: a pivot creaks and a dog comes down.)"""
    clamp = style in ("blast", "vault")
    run = rng.uniform(.045, .085) * (1.6 if clamp else 1)
    y = np.zeros(n_(.75))
    s = scrape(rng, run, 260 if clamp else 420, 3800 if clamp else 5600, rng.uniform(90, 140) if clamp else rng.uniform(190, 260))
    place(y, s * np.linspace(.35, 1, len(s)), 0, .22 if style != "facility" else .10)
    lo, hi = {"facility": (900, 5200), "blast": (240, 2600), "vault": (220, 2900), "bulkhead": (420, 4200)}.get(style, (560, 5400))
    place(y, steel(rng, .6, lo, hi, 16, {"facility": .03, "blast": .02}.get(style, .009), .0008 if not clamp else .002, .3), run, 1)
    k = ringing(rng, .3, [rng.uniform(95, 150), rng.uniform(190, 280), rng.uniform(330, 460)], [1, .7, .5], .09)
    place(y, k, run, .7 if clamp else .45)
    if rng.random() < .55: place(y, steel(rng, .2, lo * 1.2, hi, 8, .02), run + rng.uniform(.02, .05), .22)
    return y


def slide(rng, style, w, h, lift, secs):
    """The panel on its way, at full speed. (The game slows it: the motor sags as the weight comes on, and runs down.) Long, and nothing in it comes round again."""
    n = n_(secs + 1.5)
    d, skin, fill, eta, eskin, loose, drive = STYLES[style]
    heavy = w * h / 4
    speed = 1 + .02 * wander(rng, n, 1.1) + .012 * wander(rng, n, 6)
    y = rollers(rng, n, heavy, {"bolted": .16, "vault": .07, "bulkhead": .05}.get(style, 0)) * (.35 if style == "facility" else .6)
    if lift: y = y * .4 + links(rng, n, 11 / heavy ** .25, heavy) * 1.5
    if drive == "hydraulic": y += oil(rng, .8 + .2 * wander(rng, n, 1.6)) * .55
    else: y += gears(rng, speed, 520 / heavy ** .33, 17 if style != "chevron" else 21, whine=.55 if style == "facility" else 1) * (.42 if style == "facility" else .55)
    if loose > .3:
        r = np.zeros(n)
        for q in np.cumsum(rng.exponential(.11 / loose, int(n / SR * 12 * loose))):
            if q < n / SR - .12: place(r, steel(rng, .08, 900, 6000, 6, .02), q, rng.uniform(.15, .6))
        y += r * .7
    if style == "vault": y += filt(np.repeat(rng.standard_normal(n // 64 + 1), 64)[:n], bp(28, 130, 2)) * 2.2          # tons of it, rolling
    return y


def start(rng, drive, take):
    y = np.zeros(n_(.75))
    place(y, steel(rng, .05, 1500, 6500, 8, .05), .004, .5)                                              # the relay in the wall
    if drive == "hydraulic":
        place(y, ringing(rng, .25, [170, 310, 520], [1, .7, .4], .08) + .4 * steel(rng, .25, 400, 2600, 10, .03), .05, .9)
        f = smoothstep_env(n_(.65), [(0, 0), (.25, 1), (.5, .8), (.65, 0)])
        place(y, oil(rng, f) * f, .07, .16)
    else:
        s = smoothstep_env(n_(.65), [(0, 0), (.08, .75), (.17, .52), (.42, 1), (.65, .9)])
        place(y, gears(rng, s, 430 * rng.uniform(.93, 1.07)) * smoothstep_env(n_(.65), [(0, .2), (.1, 1), (.4, .8), (.65, 0)]), .06, .2)
        place(y, ringing(rng, .2, [115, 240], [1, .6], .1), .06, .4)
    return y


def turn(rng, drive, take):
    y = np.zeros(n_(.9))
    s = smoothstep_env(n_(.85), [(0, 1), (.28, .12), (.36, .05), (.62, .85), (.85, .9)])
    g = smoothstep_env(n_(.85), [(0, .6), (.25, .9), (.34, .2), (.5, 1), (.85, 0)])
    place(y, (oil(rng, s) if drive == "hydraulic" else gears(rng, s, 430)) * g, 0, .2)
    place(y, ringing(rng, .3, [130, 260, 480], [1, .7, .5], .07) + .5 * steel(rng, .3, 500, 3600, 12, .02), .33 + rng.uniform(-.01, .02), .8)
    return y


def ended(rng, style, w, h, take):
    """Stood open: the drive runs down, the panel nudges its stop, settles."""
    d, skin, fill, eta, eskin, loose, drive = STYLES[style]
    y = np.zeros(n_(1.15))
    s = smoothstep_env(n_(.5), [(0, .5), (.3, .15), (.5, 0)])
    place(y, (gears(rng, s, 430)) * smoothstep_env(n_(.5), [(0, .7), (.35, .3), (.5, 0)]), 0, .12)
    if drive == "hydraulic":
        k = n_(.55)
        place(y, colored(rng, k, bp(1300, 8000, 1)) * np.exp(-np.arange(k) / SR / .14) * np.minimum(1, np.arange(k) / 300), .09, .10)
    place(y, panel(rng, .8, leaf(style, w), h, style, .012, .2 + loose * .3), .02, .6)
    place(y, ground(rng, .8, w, h), .02, .3)
    place(y, rattle(rng, .7, int(3 + 7 * loose), .02, .09), .03, .12 + .14 * loose)
    return y


def sealing(rng, big, take):
    """The gasket letting go: a pop, and air through a narrow gap that widens; the panel creaking a few millimetres."""
    y = np.zeros(n_(.8 if big else .55))
    k = tt(.05)
    for _ in range(int(rng.integers(1, 4))):                                 # (it lets go in one place, or in two or three)
        place(y, (np.sin(2 * np.pi * (rng.uniform(55, 135) * k + rng.uniform(120, 480) * k * k) + rng.uniform(0, 3)) + .8 * colored(rng, len(k), bp(60, 420, 1))) * np.exp(-k / rng.uniform(.006, .016)), .01 + rng.uniform(0, .07), rng.uniform(.3, .55))
    n = n_(.5 if big else .32)
    q = np.arange(n) / SR
    gap = np.exp(-q / (.13 if big else .08)) * np.minimum(1, q / .004) * (1 + .3 * wander(rng, n, 40))
    hi, lo = colored(rng, n, bp(2200, 9000, 1)), colored(rng, n, bp(500, 2600, 1))
    m = np.linspace(1, 0, n)
    place(y, (hi * m + lo * (1 - m) * 1.2) * gap, .014, .3)
    c = scrape(rng, .16, 180, 1500, 60, .3)
    place(y, c * np.hanning(len(c)), .05, .13)
    return y


def last(rng, drive, take):
    """The last lock home: a clunk through the frame, the drive cutting out, its relay."""
    y = np.zeros(n_(.7))
    place(y, thud(rng, 88, .4) + .6 * steel(rng, .4, 500, 3600, 14, .012), .01, .9)
    s = smoothstep_env(n_(.35), [(0, .5), (.35, 0)])
    place(y, gears(rng, s, 380) * s, .02, .10)
    place(y, steel(rng, .05, 1700, 6500, 8, .05), rng.uniform(.17, .24), .3)
    return y


def joint(rng, heavy, take):
    return thud(rng, 125 / heavy, .22) + .6 * steel(rng, .22, 600 / heavy, 3800, 10, .02)


# ---- little things on the wall ---------------------------------------------------------------------------------------------------------------

def click(rng, lo=1100, hi=5600, body=310, soft=1.0):
    """A switch through its housing: the contacts, the plate, then letting go."""
    y = np.zeros(n_(.3))
    for at, g in ((.003, 1), (rng.uniform(.075, .12), .55)):
        place(y, steel(rng, .05, lo, hi, 9, .06, .0008), at, g * .8)
        place(y, ringing(rng, .12, [body * rng.uniform(.95, 1.05), body * 2.3, body * 4.1], [1, .6, .3], .09), at, g * .7 * soft)
    return y


def beep(rng, dur, f, rough=.25):
    """A cheap piezo in a plastic box: driven on and off, never quite evenly, its disc and its box ringing where they like, not where it's driven."""
    n = n_(dur)
    p = np.cumsum(f * (1 + .006 * wander(rng, n, 30) + .004 * colored(rng, n, lp(300)))) / SR
    k = np.nonzero(np.diff(np.floor(p * 2)))[0]
    x = np.zeros(n)
    x[k] = np.where(np.arange(len(k)) % 2, 1, -.8) * rng.normal(1, .12 + rough * .5, len(k))
    x = filt(x, chain(bumps((2950 * rng.uniform(.98, 1.02), 5, 3), (4400, 6, 2), (900, 3, 1.4)), hp(500), lp(8500, 1)))
    x = x / (np.std(x) + 1e-9) + rough * colored(rng, n, bp(1500, 7000, 1)) * (.5 + .5 * wander(rng, n, 50))
    e = np.minimum(1, np.arange(n) / 90) * np.minimum(1, np.arange(n)[::-1] / 260)
    return x * e * (1 + .12 * wander(rng, n, 25)) / 3


def buzzer(rng, dur, f=138):
    """A reed that a magnet slaps against its stop: harsh, and it rattles its box."""
    n = n_(dur)
    p = np.cumsum(f * (1 + .02 * wander(rng, n, 11))) / SR
    k = np.nonzero(np.diff(np.floor(p)))[0]
    x = np.zeros(n)
    x[np.clip(k + rng.normal(0, 14, len(k)).astype(int), 0, n - 1)] = rng.normal(1, .3, len(k))
    x = filt(x, chain(bumps((430, 3, 2.6), (1150, 4, 2.6), (2700, 4, 2)), hp(150), lp(6500, 1)))
    x = x / (np.std(x) + 1e-9) + .35 * colored(rng, n, bp(900, 6000, 1)) * (.6 + .4 * wander(rng, n, 60))
    return x * np.minimum(1, np.arange(n) / 200) * np.minimum(1, np.arange(n)[::-1] / 700) / 3


def mains(rng, n):
    """A worn ballast: it knocks a hundred and twenty times a second, but never as hard, nor quite when it should, and misses some."""
    x, at = np.zeros(n), 0.0
    while at < n:
        k = int(at)
        x[k:k + int(rng.uniform(25, 60))] = rng.normal(1, .45) * (rng.random() > .08)
        at += 367 * rng.uniform(.9, 1.1)
    return x


def seq(dur, *parts):
    y = np.zeros(n_(dur))
    for at, x, g in parts: place(y, x, at, g)
    return y


def relay(rng): return steel(rng, .07, 1400, 6000, 9, .05) + .5 * ringing(rng, .07, [420, 860], [1, .5], .1)


def thud(rng, f=90, dur=.5, eta=.08):
    """Something heavy and dead struck: a crowd of low modes, no two blows finding the same ones, and the dull push of the blow itself."""
    r = np.array([1, 1.31, 1.62, 1.94, 2.37, 2.83, 3.3, 3.9, 4.7, 5.8]) * rng.uniform(.9, 1.1, 10)
    y = ringing(rng, dur, f * rng.uniform(.93, 1.07) * r, rng.uniform(.35, 1, 10) / r ** .5, eta * 1.7)
    t = tt(dur)
    b = colored(rng, len(t), bp(f * .6, f * 5, 2)) * np.exp(-t / rng.uniform(.018, .034)) * np.minimum(1, t / .0015)
    return y / (np.max(np.abs(y)) + 1e-9) + .8 * b / (np.max(np.abs(b)) + 1e-9)


def crumble(rng, dur, many, lo=300, hi=6000, tau=.12):
    y = np.zeros(n_(dur))
    for _ in range(many):
        k = tt(.03)
        c = rng.uniform(np.log(lo), np.log(hi))
        place(y, colored(rng, len(k), bp(np.exp(c) * .7, np.exp(c) * 1.4, 2)) * np.exp(-k / rng.uniform(.001, .006)) * rng.lognormal(-.7, .7), min(dur - .04, rng.exponential(tau)))
    return y


def klaxon(rng, dur=3.0):
    """A motor turns a toothed wheel against a stud on a steel diaphragm: as the wheel gets up to speed the note climbs, and it falls when the current goes."""
    n = n_(dur + .5)
    f = smoothstep_env(n, [(0, 40), (.35, 230), (1.0, 385), (dur - .35, 415), (dur + .45, 60)]) * (1 + .012 * wander(rng, n, 8))
    p = np.cumsum(f) / SR
    k = np.nonzero(np.diff(np.floor(p)))[0]
    teeth = rng.normal(1, .16, 23)
    x = np.zeros(n)
    x[np.clip(k + rng.normal(0, 4, len(k)).astype(int), 0, n - 1)] = teeth[np.arange(len(k)) % 23] * rng.normal(1, .13, len(k))
    x = filt(x, chain(bumps((640, 4, 3.4), (1330, 5, 3), (2380, 5, 2.2), (3900, 5, 1.4)), hp(220), lp(6500, 1)))
    x = np.tanh(x / (np.std(x) + 1e-9) * .8) + .10 * colored(rng, n, bp(600, 6000, 1))
    return x * smoothstep_env(n, [(0, .05), (.3, .8), (.8, 1), (dur - .3, 1), (dur + .4, .05), (dur + .5, 0)]) * .6 + gears(rng, np.clip(f / 400, 0, 1), 900) * .05


def radio(rng, dur, crackle=1.0):
    n = n_(dur)
    y = colored(rng, n, bp(420, 3300, 3)) * (.7 + .3 * wander(rng, n, 14))
    q = np.cumsum(rng.exponential(.035 / crackle, int(dur * 60 * crackle)))
    for a in q[q < dur - .02]: place(y, colored(rng, 90, bp(700, 5000, 1)) * np.exp(-np.arange(90) / 18), a, rng.lognormal(.3, .7))
    return filt(y, bp(380, 3400, 3)) * np.minimum(1, np.arange(n) / 300) * np.minimum(1, np.arange(n)[::-1] / 900) / 4


def breath(rng, dur):
    """Something at the other end that might be breathing, and might be the line."""
    n = n_(dur)
    e = np.clip(np.sin(2 * np.pi * np.cumsum(.42 * (1 + .25 * wander(rng, n, .8))) / SR), 0, 1) ** 1.5
    v = colored(rng, n, chain(bumps((520 + 60 * rng.random(), 5, 3), (1240, 6, 2.4), (2500, 6, 1.4)), bp(350, 3000, 2)))
    return v * e * .3 + radio(rng, dur, .5) * .35


def shutter(rng, secs):
    n = n_(secs + 1.5)
    y = np.zeros(n)
    at = np.cumsum(rng.normal(.061, .010, int(n / SR / .05)))                                          # each slat over the drum
    for q in at[at < n / SR - .16]: place(y, steel(rng, .14, 330, 3900, 11, .02, .0012) + .5 * ringing(rng, .14, [rng.uniform(140, 210)], [1], .09), q, rng.uniform(.4, 1))
    return y + links(rng, n, 9) * .5 + gears(rng, 1 + .02 * wander(rng, n, 2), 330) * .16


def groan(rng, dur, f=58):
    """Steel under a great load, giving by fits: long sticks and slips through a big frame."""
    n = n_(dur)
    rate = f * np.exp(.5 * wander(rng, n, 1.7))
    p = np.cumsum(rate * (1 + .3 * colored(rng, n, lp(25)))) / SR
    k = np.nonzero(np.diff(np.floor(p)))[0]
    x = np.zeros(n)
    x[k] = rng.lognormal(0, .5, len(k))
    b = rng.uniform(.9, 1.12)
    x = filt(x, chain(bumps((95 * b, 6, 5), (228 * b, 8, 5), (410 * b, 9, 4), (760 * b, 9, 2.4)), hp(40), lp(1500, 1)))
    return x / (np.std(x) + 1e-9) * np.sin(np.linspace(0, np.pi, n)) ** .7 * (.6 + .4 * wander(rng, n, 5)) / 3


# ---- the list: name -> (what makes it, takes, how far it's heard, how loud, room, wet, subtitle) -------------------------------------------------
L = {}


def add(name, make, takes, reach, peak, sub, where="passage", wet=.42, far_too=None, hall=0):
    L[name] = dict(make=make, takes=takes, reach=reach, peak=peak, sub=sub, where=where, wet=wet, far=reach >= 20 if far_too is None else far_too, hall=hall)


for s_, w_, h_ in doors():
    z_, k_ = f"{w_}x{h_}", f"{s_}_{w_}x{h_}"
    loud = min(.93, .62 + .36 * w_ * h_ / 16)
    add("slam_" + k_, lambda r, i, s=s_, w=w_, h=h_: slam(r, s, w, h, i), 10, RANGE[z_], loud, "A heavy door slams shut", hall=4 if w_ >= 3 else 0)
    add("stop_" + k_, lambda r, i, s=s_, w=w_, h=h_: ended(r, s, w, h, i), 6, RANGE[z_] // 2, loud * .45, "A heavy door stops")
for s_ in STYLES: add("bolt_" + s_, lambda r, i, s=s_: bolt(r, s, i), 10, 24 if s_ != "facility" else 16, .5 if s_ != "facility" else .32, "A bolt slides" if s_ not in ("blast", "vault") else "A clamp swings")
for d_ in ("motor", "hydraulic"):
    add("start_" + d_, lambda r, i, d=d_: start(r, d, i), 6, 20, .42, "Machinery starts")
    add("turn_" + d_, lambda r, i, d=d_: turn(r, d, i), 6, 24, .5, "Machinery turns round")
    add("last_" + d_, lambda r, i, d=d_: last(r, d, i), 6, 24, .52, "A lock clunks home")
add("seal_small", lambda r, i: sealing(r, False, i), 6, 16, .4, "A seal breaks")
add("seal_big", lambda r, i: sealing(r, True, i), 6, 24, .5, "A seal breaks")
add("joint", lambda r, i: joint(r, 1, i), 8, 16, .3, None)
add("joint_heavy", lambda r, i: joint(r, 1.6, i), 8, 28, .45, None)
add("loose", lambda r, i: seq(.9, (0, rattle(r, .9, 14, .01, .22), 1)), 6, 14, .16, None, far_too=False)
add("strain", lambda r, i: seq(1.0, (0, gears(r, smoothstep_env(n_(.6), [(0, .8), (.35, .25), (.6, 0)]), 400, whine=1.6), .3), (.05, groan(r, .6, 80), .5), (.5, thud(r, 110) + .5 * steel(r, .5, 500, 3000, 12, .02), .8)), 6, 28, .6, "A door strains")
add("beep", lambda r, i: seq(.45, (0, beep(r, .24, 2120 + 90 * r.random(), .42), 1)), 6, 32, .34, "A warning beep")
add("door_buzz", lambda r, i: seq(.95, (0, buzzer(r, .72), 1)), 6, 24, .5, "A harsh buzzer")
add("airlock_hiss", lambda r, i: seq(2.2, (0, thud(r, 120, .3), .5), (.04, colored(r, n_(1.9), bp(900, 9000, 1)) * smoothstep_env(n_(1.9), [(0, 0), (.05, 1), (1.1, .5), (1.9, 0)]) * (1 + .2 * wander(r, n_(1.9), 9)), .22), (1.75, steel(r, .3, 500, 3500, 10, .02), .5)), 6, 24, .5, "Air rushes through an airlock")
add("panel_press", lambda r, i: seq(.6, (0, click(r), 1), (.07, beep(r, .07, 2650, .12), .26), (.2, relay(r), .25)), 6, 12, .34, "A button clicks", far_too=False)
add("panel_refused", lambda r, i: seq(.6, (0, click(r), .8), (.09, beep(r, .09, 1320, .3), .34), (.26, beep(r, .11, 1290, .3), .34)), 6, 12, .34, "A dull double beep", far_too=False)
add("panel_lock", lambda r, i: seq(.5, (0, click(r), .6), (.12, last(r, "motor", i)[:n_(.35)] * np.linspace(1, 0, n_(.35)), .8)), 6, 14, .36, "A door is locked", far_too=False)
add("panel_unlock", lambda r, i: seq(.5, (0, scrape(r, .06), .2), (.07, steel(r, .3, 700, 4500, 12, .02), .7), (.15, relay(r), .4)), 6, 14, .34, "A door is unlocked", far_too=False)
add("keypad_key", lambda r, i: seq(.35, (0, click(r, 1500, 7000, 480, .8), 1), (.02, beep(r, .05, 2900 + 90 * r.normal(), .15), .16)), 8, 10, .26, "A keypad clicks", far_too=False)
add("keypad_accept", lambda r, i: seq(.75, (0, beep(r, .09, 2250, .12), .5), (.13, beep(r, .12, 2950, .12), .5), (.42, relay(r) + 0, .8), (.42, thud(r, 150, .3), .5)), 6, 14, .34, "A keypad chirps", far_too=False)
add("keypad_deny", lambda r, i: seq(.6, (0, buzzer(r, .42, 122), 1)), 6, 14, .38, "A keypad buzzes", far_too=False)
add("keypad_lockout", lambda r, i: seq(3.0, *[(q * .42, beep(r, .27, 1750 + (q % 2) * 330, .35), .8 + .2 * r.random()) for q in range(6)]), 6, 24, .46, "A keypad's alarm")
add("card_swipe", lambda r, i: seq(.45, (0, colored(r, n_(.16), bp(1400, 9000, 1)) * np.hanning(n_(.16)) * (1 + .5 * wander(r, n_(.16), 90)), .3), (.15, steel(r, .06, 1800, 7000, 8, .08), .5)), 6, 10, .26, "A card is swiped", far_too=False)
add("card_granted", lambda r, i: seq(.6, (0, beep(r, .12, 2700, .12), .5), (.24, relay(r), .8), (.24, thud(r, 160, .25), .4)), 6, 14, .32, "A card is taken", far_too=False)
add("card_denied", lambda r, i: seq(.6, (0, buzzer(r, .3, 150), .9), (.36, buzzer(r, .14, 146), .8)), 6, 14, .36, "A card is refused", far_too=False)
add("card_written", lambda r, i: seq(.9, (0, gears(r, smoothstep_env(n_(.5), [(0, 0), (.06, 1), (.42, 1), (.5, 0)]), 620), .16), (.52, steel(r, .1, 900, 5200, 9, .04), .5), (.62, beep(r, .09, 2600, .12), .4)), 6, 10, .28, "A card is written", far_too=False)
add("lockdown_on", lambda r, i: seq(1.6, (0, thud(r, 62, .9, .05) + .7 * steel(r, .9, 300, 3000, 18, .01), 1), (.09, relay(r), .6), (.17, relay(r), .5), (.24, gears(r, smoothstep_env(n_(1.2), [(0, 0), (.8, 1), (1.2, .6)]), 300) * smoothstep_env(n_(1.2), [(0, 0), (.6, 1), (1.2, 0)]), .16)), 6, 40, .72, "Everything is locked down")
add("lockdown_off", lambda r, i: seq(1.3, (0, relay(r), .7), (.08, gears(r, smoothstep_env(n_(1.0), [(0, 1), (1.0, .05)]), 300) * smoothstep_env(n_(1.0), [(0, 1), (1.0, 0)]), .2), (.5, thud(r, 95), .7)), 6, 32, .5, "The lockdown ends")
add("cover_up", lambda r, i: seq(.4, (0, scrape(r, .07, 700, 6000, 160), .25), (.08, click(r, 1300, 6500, 620)[:n_(.07)], .8)), 6, 10, .24, "A cover lifts", far_too=False)
add("cover_down", lambda r, i: seq(.4, (0, click(r, 1200, 6000, 560)[:n_(.07)], 1), (.045, click(r, 1300, 6500, 600)[:n_(.07)], .35)), 6, 10, .26, "A cover drops", far_too=False)
add("big_button", lambda r, i: seq(.6, (0, thud(r, 135, .35), .8), (0, steel(r, .3, 600, 3600, 12, .03), .8), (.16, steel(r, .1, 900, 4800, 8, .05), .4)), 6, 16, .44, "A big button is hit", far_too=False)
add("klaxon", lambda r, i: klaxon(r, 2.7), 6, 64, .8, "A klaxon rises", "hall", .4)
add("battery_in", lambda r, i: seq(.8, (0, scrape(r, .2, 300, 3000, 90), .25), (.22, thud(r, 105) + .5 * steel(r, .5, 500, 3000, 10, .03), .9), (.4, relay(r), .4)), 6, 14, .38, "A battery slots in", far_too=False)
add("battery_switch", lambda r, i: seq(1.1, (0, thud(r, 140, .3) + steel(r, .3, 500, 3600, 12, .03), .8), (.06, gears(r, smoothstep_env(n_(.9), [(0, 0), (.2, 1), (.9, .7)]), 90) * smoothstep_env(n_(.9), [(0, 0), (.1, 1), (.9, 0)]), .22)), 6, 24, .46, "The batteries cut in")
add("shutter_chain", lambda r, i: seq(.7, (0, relay(r), .5), (.05, links(r, n_(.55), 13) * np.linspace(1, .4, n_(.55)), .6), (.05, thud(r, 130, .3), .5)), 6, 24, .46, "A chain takes the weight")
add("shutter_top", lambda r, i: seq(1.0, (0, thud(r, 118), .7), (0, rattle(r, .9, 16, .01, .15, 400, 3800), .6)), 6, 24, .46, "A shutter stops")
add("shutter_bottom", lambda r, i: seq(1.4, (0, thud(r, 78, .8), 1), (0, steel(r, .8, 240, 3200, 24, .010), .7), (.01, rattle(r, 1.2, 30, .015, .24, 330, 4200), .8)), 10, 36, .72, "A shutter hits the floor")
add("hatch_ratchet", lambda r, i: seq(.3, (0, steel(r, .16, 700, 4400, 11, .02), .9), (.006, thud(r, 210, .12), .4), (r.uniform(.05, .08), steel(r, .1, 900, 5000, 8, .03), .3)), 8, 14, .34, "A wheel clicks round", far_too=False)
add("hatch_open", lambda r, i: seq(1.5, (0, groan(r, .8, 120), .5), (.1, scrape(r, .5, 200, 2600, 70), .2), (.85, thud(r, 100) + .5 * steel(r, .5, 400, 3000, 14, .012), .8)), 6, 20, .5, "A hatch swings up")
add("hatch_clang", lambda r, i: seq(1.7, (0, thud(r, 84, .8, .05), .9), (0, steel(r, 1.4, 260, 3600, 26, .005, .0008, .8), .9), (.02, rattle(r, .7, 9), .3), (.4, gears(r, smoothstep_env(n_(.7), [(0, 1), (.7, .1)]), 60) * np.linspace(1, 0, n_(.7)), .08)), 8, 32, .74, "A hatch clangs shut")
add("duct_crawl", lambda r, i: seq(.9, (0, colored(r, n_(.2), bp(150, 900, 1)) * np.hanning(n_(.2)), .14), (.12, thud(r, r.uniform(74, 100), .7, .03), 1), (.13, ringing(r, .7, np.exp(r.uniform(np.log(130), np.log(1500), 16)), r.uniform(.2, 1, 16), .012, .4), .22), (r.uniform(.3, .42), thud(r, r.uniform(120, 170), .4, .04), .45)), 10, 26, .6, "Something crawls in the ducts", "duct", .5)
add("grate_open", lambda r, i: seq(.8, (0, scrape(r, .3, 350, 3200, 80), .3), (.3, steel(r, .4, 420, 3800, 14, .010), .7)), 6, 16, .36, "A grate swings", far_too=False)
add("grate_shut", lambda r, i: seq(.8, (0, steel(r, .7, 380, 3600, 18, .007), .9), (0, thud(r, 170, .3), .5), (.05, rattle(r, .5, 7), .3)), 6, 18, .44, "A grate claps shut", far_too=False)
add("screw_in", lambda r, i: seq(.7, *[(q * .15 + r.uniform(0, .02), scrape(r, .1, 900, 6000, 150) * np.hanning(n_(.1)), .5) for q in range(3)], (.5, steel(r, .1, 1400, 5000, 8, .06), .4)), 6, 10, .24, "A screw goes in", far_too=False)
add("screw_out", lambda r, i: seq(.8, *[(q * .14 + r.uniform(0, .02), scrape(r, .1, 900, 6500, 170) * np.hanning(n_(.1)), .5) for q in range(3)], (.55, steel(r, .15, 2600, 9000, 7, .008), .4)), 6, 10, .24, "A screw comes out", far_too=False)
add("camera_servo", lambda r, i: seq(.8, (0, gears(r, smoothstep_env(n_(.6), [(0, 0), (.07, 1), (.5, 1), (.6, 0)]), 760 * r.uniform(.94, 1.06), whine=1.2), .3), (.6, steel(r, .05, 1800, 7000, 7, .08), .2)), 6, 10, .2, "A camera turns", far_too=False)
add("monitor_switch", lambda r, i: seq(.5, (0, click(r), .9), (.03, colored(r, n_(.35), bp(2500, 9000, 1)) * np.exp(-tt(.35) / .06), .14)), 6, 10, .26, "A screen changes", far_too=False)
add("intercom_press", lambda r, i: seq(.35, (0, click(r, 900, 5000, 260), 1)), 6, 10, .3, "An intercom clicks", far_too=False)
add("intercom_release", lambda r, i: seq(.5, (0, radio(r, .16), .6), (.14, click(r, 900, 5000, 250)[:n_(.08)], .9)), 6, 12, .28, "An intercom goes quiet", far_too=False)
add("intercom_buzzer", lambda r, i: seq(1.2, (0, buzzer(r, .45, 96), 1), (.58, buzzer(r, .45, 97), 1)), 6, 24, .5, "An intercom buzzes")
add("intercom_static", lambda r, i: seq(1.3, (0, relay(r), .3), (.02, radio(r, 1.2), .8)), 6, 14, .28, "An intercom hisses", far_too=False)
add("intercom_crackle", lambda r, i: seq(.8, (0, radio(r, .7, 2.5), .9)), 8, 16, .32, "An intercom crackles", far_too=False)
add("intercom_faint", lambda r, i: seq(4.6, (0, breath(r, 4.5), 1)), 6, 8, .13, "Something on the line", far_too=False)
add("cell_sealed", lambda r, i: seq(1.5, (0, last(r, "motor", i), .9), (.3, relay(r), .4), (.42, beep(r, .1, 2100, .15), .3), (.6, beep(r, .22, 2550, .15), .3)), 6, 20, .44, "A cell is sealed")
add("cell_open", lambda r, i: seq(1.3, (0, relay(r), .5), (.05, buzzer(r, .8, 128), .8)), 6, 28, .5, "A cell isn't sealed")
add("struck_door", lambda r, i: seq(1.8, (0, panel(r, 1.6, 2, 3, "bolted", .012, .5), 1), (.004, ground(r, 1.5, 3, 3), .8), (.02, rattle(r, 1.2, 14), .3)), 8, 40, .8, "Something hits a steel door")
add("struck_metal", lambda r, i: seq(1.7, (0, panel(r, 1.5, 1.2, 1.2, "bulkhead", .010, .7), 1), (.004, ground(r, 1.3, 2, 3), .7)), 8, 34, .74, "Something hits steel")
add("struck_stone", lambda r, i: seq(1.3, (0, thud(r, 66, .8, .12), 1), (0, colored(r, n_(.2), bp(90, 900, 1)) * np.exp(-tt(.2) / .03), .5), (.03, crumble(r, 1.1, 60, tau=.25), .12)), 8, 32, .74, "Something hits the wall")
add("struck_glass", lambda r, i: seq(1.2, (0, thud(r, 150, .6, .06), 1), (0, ringing(r, .6, np.exp(r.uniform(np.log(420), np.log(3400), 14)), r.uniform(.2, .8, 14), .03, .12), .4)), 8, 30, .7, "Something hits thick glass")
add("frame_unlock", lambda r, i: seq(2.6, (0, relay(r), .4), *[(.15 + q * r.uniform(.24, .3), bolt(r, "vault", i), .8 + .3 * r.random()) for q in range(6)], (.1, groan(r, 2.2, 44), .35)), 6, 56, .7, "Great bolts draw back", "hall", .45)
add("frame_crack", lambda r, i: seq(2.6, (0, sealing(r, True, i), .8), (.04, thud(r, 44, 1.6, .05), .9), (.2, groan(r, 2, 40), .5)), 6, 56, .72, "Something huge shifts", "hall", .45)
add("frame_slide", lambda r, i: seq(2.2, (0, start(r, "hydraulic", i), .7), (.2, groan(r, 1.8, 50), .7), (.25, thud(r, 52, 1.2, .05), .7)), 6, 56, .68, "Something huge starts to move", "hall", .45)
add("frame_stop_open", lambda r, i: seq(3.0, (0, panel(r, 2.4, 8, 10, "bulkhead", .02, .4), 1), (0, ground(r, 2.2, 6, 8), .8), (.1, rattle(r, 1.8, 18, .02, .4), .16)), 6, 60, .76, "Something huge stops", "hall", .5)
add("frame_slam", lambda r, i: seq(4.4, (0, panel(r, 3.6, 8, 11, "bulkhead", .006, .8), 1), (.014, panel(r, 3.4, 8, 11, "bolted", .005, .8), .7), (.003, ground(r, 3, 8, 8), 1.6), (.03, rattle(r, 3, 40, .02, .5), .2), (.05, grit(r, 4, 260), .07)), 10, 64, .97, "Something huge slams shut", "hall", .5)
add("frame_locked", lambda r, i: seq(2.6, *[(q * r.uniform(.21, .27), bolt(r, "vault", i), .8 + .3 * r.random()) for q in range(6)], (1.7, last(r, "hydraulic", i), .9)), 6, 56, .7, "Great bolts go home", "hall", .45)
add("frame_turn", lambda r, i: seq(2.0, (0, turn(r, "hydraulic", i), .8), (.3, groan(r, 1.6, 52), .6), (.36, thud(r, 48, 1.2, .05), .8)), 6, 56, .7, "Something huge turns back", "hall", .45)
add("frame_groan", lambda r, i: seq(2.6, (0, groan(r, 2.5, r.uniform(38, 60)), 1)), 8, 56, .5, "Steel groans", "hall", .5)
add("frame_fall", lambda r, i: seq(5.0, (0, panel(r, 3, 6, 8, "bulkhead", .004, 1), 1), *[(.25 + q * r.uniform(.2, .34), panel(r, 1.8, r.uniform(1, 3), r.uniform(1, 3), "bolted", .003, 1), r.uniform(.3, .8)) for q in range(7)], (0, ground(r, 3, 8, 8), 1.4), (.2, rattle(r, 4, 60, .02, .9), .3), (.1, grit(r, 4.6, 300), .08)), 6, 64, .97, "Steel plates come down", "hall", .5)
add("hand_door_open", lambda r, i: seq(1.1, (0, click(r, 700, 4200, 240), .8), (.05, scrape(r, .08, 500, 4200, 150), .2), (.12, groan(r, .6, r.uniform(120, 170)), .22), (.7, thud(r, 130, .3), .25)), 6, 18, .42, "A steel door opens", far_too=False)
add("hand_door_close", lambda r, i: seq(1.3, (0, panel(r, 1.0, 1, 2, "facility", .003, .6), 1), (.002, thud(r, 88, .5), .6), (.03, steel(r, .3, 700, 4600, 12, .02), .5), (.04, rattle(r, .5, 5), .2)), 6, 18, .55, "A steel door shuts", far_too=False)
# blocks: what they're made of, walked on, put down, broken
add("steel_step", lambda r, i: seq(.4, (0, thud(r, r.uniform(150, 210), .3, .07), .8), (0, steel(r, .3, 420, 3000, 9, .02, .002, .12), .35), (.02, colored(r, n_(.05), bp(700, 4000, 1)) * np.hanning(n_(.05)), .08)), 8, 16, .5, None, far_too=False)
add("steel_place", lambda r, i: seq(.8, (0, thud(r, 92, .6, .06), 1), (0, steel(r, .6, 330, 3000, 16, .012, .0015, .3), .6), (.04, scrape(r, .08, 300, 2400, 90), .15)), 6, 20, .7, None, far_too=False)
add("steel_break", lambda r, i: seq(1.4, (0, scrape(r, .6, 260, 4200, 75) * np.linspace(.5, 1, n_(.6)), .4), (.55, steel(r, .7, 300, 3400, 18, .008), .9), (.55, thud(r, 88, .6), .9), (.7, rattle(r, .6, 10), .3)), 6, 24, .75, None, far_too=False)
add("stone_step", lambda r, i: seq(.35, (0, thud(r, r.uniform(105, 140), .2, .16), 1), (0, crumble(r, .12, 14, 500, 5000, .02), .22)), 8, 16, .5, None, far_too=False)
add("stone_place", lambda r, i: seq(.7, (0, thud(r, 76, .5, .12), 1), (.004, crumble(r, .4, 40, 300, 5000, .05), .25), (.05, scrape(r, .1, 250, 1900, 110, 1.5) * np.hanning(n_(.1)), .15)), 6, 20, .7, None, far_too=False)
add("stone_break", lambda r, i: seq(1.3, (0, thud(r, 84, .6, .1), 1), (0, crumble(r, 1.2, 170, 260, 6000, .2), .42), (.12, steel(r, .5, 700, 4200, 9, .01), .16)), 6, 24, .75, None, far_too=False)
add("glass_step", lambda r, i: seq(.3, (0, thud(r, r.uniform(210, 270), .2, .08), 1), (0, steel(r, .1, 900, 4200, 8, .06), .12)), 8, 16, .42, None, far_too=False)
add("glass_place", lambda r, i: seq(.6, (0, thud(r, 138, .4, .07), 1), (0, ringing(r, .4, np.exp(r.uniform(np.log(500), np.log(2600), 9)), r.uniform(.2, .8, 9), .04, .1), .3)), 6, 18, .62, None, far_too=False)
add("glass_break", lambda r, i: seq(1.6, (0, thud(r, 110, .5, .08), 1), (0, colored(r, n_(.05), bp(900, 11000, 1)) * np.exp(-tt(.05) / .006), .8), (.01, crumble(r, 1.4, 230, 900, 9000, .22), .5)), 6, 26, .78, None, far_too=False)
add("grating_step", lambda r, i: seq(.6, (0, steel(r, .5, 330, 4200, 16, .010, .0012, .25), 1), (0, thud(r, 190, .25), .5), (r.uniform(.05, .09), rattle(r, .3, 4, .005, .08), .3)), 8, 18, .5, None, far_too=False)
add("soft_step", lambda r, i: seq(.3, (0, colored(r, n_(.12), bp(60, 420, 2)) * np.hanning(n_(.12)), .7), (.03, colored(r, n_(.1), bp(300, 1500, 1)) * np.hanning(n_(.1)), .06)), 8, 8, .24, None, far_too=False, wet=.08)

LOOPS = {}
for s_, w_, h_ in doors():
    k_ = f"{s_}_{w_}x{h_}"
    LOOPS["slide_" + k_] = (lambda r, sec, s=s_, w=w_, h=h_: slide(r, s, w, h, False, sec), 7, .30 + .22 * w_ * h_ / 16 - (.12 if s_ == "facility" else 0), RANGE[f"{w_}x{h_}"] * 2 // 3, "A heavy door grinds along", "passage")
    if k_ in LIFTS: LOOPS["lift_" + k_] = (lambda r, sec, s=s_, w=w_, h=h_: slide(r, s, w, h, True, sec), 7, .34 + .22 * w_ * h_ / 16, RANGE[f"{w_}x{h_}"] * 2 // 3, "Chains haul a door up", "passage")
LOOPS["shutter_roll"] = (shutter, 9, .5, 28, "A shutter rattles", "passage")
LOOPS["frame_move"] = (lambda r, sec: slide(r, "bulkhead", 8, 8, False, sec) * .5 + slide(r, "vault", 8, 8, False, sec) * .7 + filt(r.standard_normal(n_(sec + 1.5)), bp(24, 70, 2)) * 5, 14, .66, 56, "Something huge grinds along", "hall")
LOOPS["beacon"] = (lambda r, sec: gears(r, 1 + .03 * wander(r, n_(sec + 1.5), .8), 210, 13, whine=.5) + .2 * rollers(r, n_(sec + 1.5), .5), 9, .13, 10, None, "passage")

LOOPS["sign_buzz"] = (lambda r, sec: filt(mains(r, n_(sec + 1.5)), bp(110, 3000, 1)) * (1 + .5 * wander(r, n_(sec + 1.5), 1.3)) + .05 * colored(r, n_(sec + 1.5), bp(300, 4000, 1)), 9, .08, 10, None, "passage")


def one(job):
    name, i, what = job
    rng = np.random.default_rng([zlib.crc32(name.encode()), i, {"": 0, "hall": 1, "far": 2}[what]] if what != "far" else [zlib.crc32(name.encode()), i, 0])
    if name in LOOPS:
        make, sec, peak, reach, sub, where = LOOPS[name]
        x = make(rng, sec)
        k = n_(1.5)
        r = room(where, 0)
        y = D.fftconv(np.concatenate([x[-k:], x]), r)[k:k + len(x)]
        y = .62 * x / (np.std(x) + 1e-9) + .38 * y / (np.std(y) + 1e-9)
        y = loopify(filt(y, hp(18, 2)), 1.5)
        y *= peak * .9 / (np.max(np.abs(y)) + 1e-9)
        D.to_ogg(OUT + name + ".ogg", y, None, 2)
        return name
    e = L[name]
    x = e["make"](rng, i)
    if what == "far": D.to_ogg(OUT + f"{name}_far{i + 1}.ogg", far(rng, x, min(.8, e["peak"] * .75)), None, 1, 22050)
    elif what == "hall": D.to_ogg(OUT + f"{name}_hall{i + 1}.ogg", finish(rng, x, e["peak"], "hall", .5, i), None, 2)
    else: D.to_ogg(OUT + f"{name}{i + 1}.ogg", finish(rng, x, e["peak"], e["where"], e["wet"], i), None, 2)
    return name


def jobs():
    for n, e in L.items():
        for i in range(e["takes"]): yield n, i, ""
        for i in range(e["hall"]): yield n, e["takes"] + i, "hall"
        if e["far"]:
            for i in range(3): yield n, i, "far"
    for n in LOOPS: yield n, 0, ""


def register():
    p, lp_ = ROOT + "sounds.json", ROOT + "lang/en_us.json"
    d, lang = json.load(open(p)), json.load(open(lp_))
    for k in [k for k in d if k.startswith("doors.")]: del d[k]
    for k in [k for k in lang if k.startswith("subtitles.backrooms.doors.")]: del lang[k]

    def put(ev, names, reach, sub, base=None):
        e = {"sounds": [{"name": "backrooms:doors/" + n, "attenuation_distance": reach} for n in names]}
        if sub:
            e = {"subtitle": "subtitles.backrooms.doors." + (base or ev), **e}
            lang["subtitles.backrooms.doors." + (base or ev)] = sub
        d["doors." + ev] = e
    for n, e in L.items():
        put(n, [f"{n}{i + 1}" for i in range(e["takes"])], e["reach"], e["sub"])
        if e["hall"]: put(n + "_hall", [f"{n}_hall{e['takes'] + i + 1}" for i in range(e["hall"])], e["reach"], e["sub"], n)
        if e["far"]: put(n + "_far", [f"{n}_far{i + 1}" for i in range(3)], e["reach"], e["sub"], n)
    for n, (f, sec, peak, reach, sub, where) in LOOPS.items(): put(n, [n], reach, sub)
    json.dump(d, open(p, "w"), indent=1, ensure_ascii=False)
    json.dump(lang, open(lp_, "w"), indent=1, ensure_ascii=False)


if __name__ == "__main__":
    a = sys.argv[1:]
    n = int(a[a.index("--jobs") + 1]) if "--jobs" in a else 2
    if "--register" not in a:
        os.makedirs(OUT, exist_ok=True)
        want = re.compile(a[0]) if a and not a[0].startswith("--") else re.compile("")
        J = [j for j in jobs() if want.search(j[0])]
        with Pool(n) as p:
            for k, _ in enumerate(p.imap_unordered(one, J, 4)): pass
        print(len(J), "sounds written")
    register()
    print(len(L), "events and", len(LOOPS), "loops registered")
