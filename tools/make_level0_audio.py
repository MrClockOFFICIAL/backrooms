#!/usr/bin/env python3
"""Level 0's sounds, all made here from nothing (28 Dec: "Redo ... some of the ... sounds"): the hum, the far-off things, the ceiling, the lights and
fittings, damp carpet underfoot, and the machines that are still running. None of it has been heard by ear by whoever wrote this.

    from the repository root:  PYTHONPATH=tools python3 tools/make_level0_audio.py [part of a name]

It takes over the names make_ambience.py, make_rift.py, make_beta12_sounds.py and make_intercom.py gave the old ones; run it after them.
"""
import os
import sys
from concurrent.futures import ProcessPoolExecutor

import numpy as np

import make_mill_audio as K
from make_mill_audio import ROOT, drop, far, groan, hit, iron, knock, level, loop, modes, noise, slips, snd, timber, tin, unit
from momo_voice import SR, bp, crackle, env, hp, lp, resonator, smooth_noise, tax

K.ALL.clear()
AMB, L0 = ROOT + "sounds/ambience", ROOT + "sounds/level0"
at = lambda x, s, n: np.pad(x, (int(s * SR), n))[:n] if len(x) + int(s * SR) < n else np.pad(x, (int(s * SR), 0))[:n]


def place(d, parts):
    """Lays sounds out along d seconds: (when, loudness, sound)."""
    out = np.zeros(int(d * SR))
    for s, g, x in parts:
        a = int(s * SR); k = min(len(x), len(out) - a)
        if k > 0: out[a:a + k] += x[:k] * g
    return out


def mains(r, d, bright=1.0, drift=.25):
    """One old ballast: the mains' double hum, its overtones wandering against each other, and the tube's own thin buzz on every half cycle."""
    n, t = int(d * SR), tax(d)
    x = sum(g * np.sin(2 * np.pi * 120 * k * t + r.uniform(0, 6.3)) * (1 + drift * smooth_noise(r, n, .13)) for k, g in ((1, 1), (2, .62), (3, .24), (4, .30), (5, .10), (6, .16), (8, .09), (10, .05), (14, .03)))
    gate = np.abs(np.sin(2 * np.pi * 60 * t + r.uniform(0, 3))) ** 14
    return x * .30 + level(bp(r.standard_normal(n), 2400, 6800)) * gate * .20 * bright * (1 + .4 * smooth_noise(r, n, .3))


def steps_over(r, n, gap):
    """Someone walking on the floor above, or what sounds like it."""
    return [(i * gap * r.uniform(.94, 1.06), r.uniform(.6, 1), unit(lp(knock(r, timber(r, 1.7), .5, .12), 420))) for i in range(n)]


def cloth(r, d, lo=500, hi=4200): return level(bp(noise(r, d), lo, hi)) * np.clip(.5 + .5 * smooth_noise(r, int(d * SR), 26), 0, None)


# ------------------------------------------------------------------ the rooms
@snd("ambient.backrooms.level0", AMB, "level0_loop", 1, -4.5, None, 1.0, None, True)
def _(v, r):
    d = 46; n = int(d * SR)
    x = 0
    for g, b in ((1, 1), (.55, .5), (.38, 1.6), (.25, .2)):                                              # four lamps' worth, near and far, each swelling and sinking in its own time
        x = x + mains(np.random.default_rng(int(r.integers(1 << 30))), d, b) * g * np.clip(.78 + .32 * smooth_noise(r, n, .05), .2, 1.4)
    x = x + level(lp(noise(r, d), 75)) * .10 + level(bp(noise(r, d), 140, 520)) * .035 * np.clip(1 + .5 * smooth_noise(r, n, .08), .2, 2)       # the air of a very big, very low place
    for _ in range(4):                                                                                   # a tube that catches, once in a while
        s = unit(crackle(.35, r, 60, 3200)) * .05 + place(.35, [(.02, .12, unit(knock(r, tin(r, 900), .1, .8)))]); x = x + place(d, [(r.uniform(2, d - 8), 1, s)])
    return loop(x, 6)


@snd("ambient.backrooms.level0.weird", AMB, "level0_weird", 10, -5, "Something, far away", 1.0, 48)
def _(v, r):
    if v == 0:                                                                                           # three knocks on a wall, a long way down; then one more
        x = place(4.2, [(s, g, knock(r, timber(r, 1.2), .6, .3)) for s, g in ((.1, .8), (.62, 1), (1.13, .85), (3.1, .5))]); return far(x, r, 900, 2.2, .8)
    if v == 1:                                                                                           # a desk pushed across carpet, stopping, pushed again
        x = place(5.5, [(.1, 1, unit(cloth(r, 1.7, 160, 1100) * env([(0, 0), (.3, 1), (1.5, .7), (1.7, 0)], 1.7, .06)) + .5 * groan(r, 1.7, timber(r, 1.5), 14, 40)), (2.9, .8, unit(cloth(r, 1.1, 160, 1100) * env([(0, 0), (.2, 1), (1.1, 0)], 1.1, .05))), (4.0, .9, knock(r, timber(r, 1.6), .6, .2))]); return far(x, r, 1100, 2.0, .75)
    if v == 2: return far(place(4.5, [(.1, .5, groan(r, 1.6, iron(r, 210, .2, 5), 9, 34)), (1.9, 1, knock(r, timber(r, 1.9), .8, .35)), (1.93, .5, knock(r, tin(r, 420), .5, .5))]), r, 1000, 2.4, .8)      # a door, taking its time
    if v == 3: return far(place(5.5, steps_over(r, 7, .62)), r, 520, 1.6, .7)                                   # feet, overhead, that stop
    if v == 4:                                                                                           # an announcement: the tune of a voice through many walls, with no words left in it
        d = 5; t = tax(d); f = 128 * 2 ** (np.interp(t, np.linspace(0, d, 14), r.uniform(-3, 3, 14)) / 12); p = np.cumsum(f) / SR
        s = np.clip(np.sin(2 * np.pi * p) + .5 * np.sin(4 * np.pi * p) + .4 * np.sin(6 * np.pi * p), -1, 1.2) * np.clip(smooth_noise(r, len(t), 4.2) + .35, 0, 1.3) * env([(0, 0), (.4, 1), (d - .8, .9), (d, 0)], d, .1)
        return far(resonator(s, 520, 160) + resonator(s, 1100, 260) * .4, r, 780, 1.8, .8)
    if v == 5:                                                                                           # a telephone, two rings and part of a third
        d = 5.2; t = tax(d); on = ((t % 1.9) < .95) * (t < 4.25); return far((np.sin(2 * np.pi * 1210 * t) + np.sin(2 * np.pi * 1490 * t) * .8) * (.5 + .5 * np.sign(np.sin(2 * np.pi * 21 * t))) * on * env([(0, 0), (.02, 1), (d, 1)], d, .01), r, 1500, 2.6, .85)
    if v == 6: d = 6; n = int(d * SR); t = tax(d); return far(level(resonator(noise(r, d), 61, 5)) * env([(0, 0), (2.6, 1), (3.6, .8), (6, 0)], d, .3) + level(resonator(noise(r, d), 92, 7)) * .4 * env([(0, 0), (3.4, 1), (6, 0)], d, .3), r, 400, 1.6, .5)   # the whole place leaning on itself
    if v == 7: return far(place(5, [(.1, 1, knock(r, iron(r, 320, .5), 1.4, .6))] + [(.8 + 1.9 * (1 - .74 ** k), .55 * .74 ** k, knock(r, iron(r, 350, .3), .6, .5)) for k in range(9)]), r, 1300, 2.4, .8)   # a pan lid, or something like one, coming to rest
    if v == 8:                                                                                           # a row of lamps going out, one after another, away from you
        return far(place(5, [(.1 + k * .47, .9 * .86 ** k, unit(knock(r, tin(r, 520), .4, .6) + .5 * knock(r, timber(r, 1.4), .4, .3))) for k in range(8)]), r, 1200, 2.4, .8)
    x = place(5.5, [(.2 + k * .23 * r.uniform(.8, 1.2), r.uniform(.4, 1), unit(lp(knock(r, timber(r, 1.1), .25, .15), 900) + .4 * np.pad(unit(cloth(r, .1)), (0, int(.25 * SR) - int(.1 * SR))))) for k in range(12)])
    return far(x * np.linspace(.35, 1, len(x)) ** 1.4, r, 1000, 1.4, .65)                                          # someone running, nearer, and then not


@snd("ambient.backrooms.level0.ceiling", L0, "ceiling", 6, -7, "Something shifts above", 1.0, 32)
def _(v, r):
    grit = lambda d: level(hp(noise(r, d), 2800)) * np.clip(smooth_noise(r, int(d * SR), 34), 0, None) * env([(0, 0), (.08, 1), (d, 0)], d, .02) * .05
    tick = lambda: unit(knock(r, iron(r, r.uniform(900, 1500), .08, 5), .2, .7))
    if v % 3 == 0:                                                                                       # one tile lifted out of its frame, held, and let down not quite where it was
        p = [(.1, .5, unit(cloth(r, .7, 700, 3600)) * env([(0, 0), (.4, 1), (.7, 0)], .7, .04) * .5), (.12, .3, tick()), (2.1, .6, unit(cloth(r, .5, 700, 3600)) * env([(0, 0), (.3, 1), (.5, 0)], .5, .04) * .5), (2.6, .8, unit(lp(knock(r, timber(r, .9), .4, .25), 1500))), (2.64, .3, tick()), (2.7, 1, grit(1.1))]
    elif v % 3 == 1: p = [(.1 + k * r.uniform(.85, 1.0) * .8, r.uniform(.6, 1), unit(lp(knock(r, timber(r, 1.5), .5, .15), 600))) for k in range(4)] + [(.16 + k * .8, .16, tick()) for k in range(4)] + [(1.0, .8, grit(1.4)), (.3, .35, groan(r, 2.8, iron(r, 260, .12, 6), 6, 22))]    # a weight going over the grid on all fours
    else: p = [(.1, .8, groan(r, 1.9, iron(r, 330, .15, 6), 8, 30)), (2.0, .5, tick()), (2.12, .8, grit(1.3)), (2.5, .5, unit(lp(knock(r, timber(r, 1.6), .5, .1), 420)))]
    return far(place(4, p), r, 2300, .7, .3)


# ------------------------------------------------------------------ lights and fittings
@snd("block.backrooms.level0.flicker", L0, "flicker", 8, -10, "A light stutters", .5, 10)
def _(v, r):
    d = .5; n = int(d * SR); t = tax(d); a = r.uniform(.05, .16)
    buzz = mains(r, d, 2.4, .5) * (t > a) * np.exp(-(t - a).clip(0) * r.uniform(5, 11)) * (.6 + .4 * np.sign(np.sin(2 * np.pi * r.uniform(13, 24) * t)))
    return place(d, [(0, .7, unit(knock(r, tin(r, 1300), .09, .9))), (a, .4, unit(knock(r, tin(r, 1900), .07, .9))), (0, .8, buzz)])


@snd("block.backrooms.level0.switch", L0, "switch", 6, -5, "A switch clicks", .8, 16)
def _(v, r):                                                                                              # a stiff old toggle: the spring loads, it goes over, the plate rattles on its screws
    s = r.uniform(.045, .07); return place(.4, [(.005, .16, unit(bp(noise(r, .05), 1500, 5200)) * env([(0, 0), (.04, 1), (.05, 0)], .05, .004)), (s, 1, unit(knock(r, tin(r, 750) + timber(r, .22), .16, .95))), (s + .011, .55, unit(knock(r, tin(r, 1500), .1, .9))), (s + .03, .18, unit(knock(r, tin(r, 420), .2, .5)))])


@snd("block.backrooms.level0.thermostat", L0, "thermostat", 4, -9, "A button clicks", .7, 12)
def _(v, r):                                                                                              # a soft rubber button, and then somewhere behind the plate a relay thinks about it
    return place(.8, [(.005, .8, unit(lp(knock(r, timber(r, .2), .09, .5), 2600))), (.075, .5, unit(lp(knock(r, timber(r, .18), .08, .5), 3200))), (r.uniform(.36, .5), .6, unit(knock(r, tin(r, 1100), .1, .95)))])


@snd("block.backrooms.level0.outlet_rattle", L0, "outlet_rattle", 6, -8, "Something scratches in the wall", .7, 12)
def _(v, r):
    d = .5; k = int(r.integers(4, 9)); return place(d, [(r.uniform(0, .32), r.uniform(.4, 1), unit(knock(r, tin(r, 1000), .07, .8))) for _ in range(k)] + [(.02, .35, unit(cloth(r, .34, 900, 4600)) * env([(0, 0), (.05, 1), (.34, 0)], .34, .02))])


@snd("block.backrooms.level0.outlet_burst", L0, "outlet_burst", 3, -3, "An outlet bursts off the wall", 1.0, 24)
def _(v, r):
    arc = unit(hp(noise(r, .5), 1600) * (np.abs(np.sin(2 * np.pi * 60 * tax(.5))) ** 5) * np.exp(-tax(.5) * 7)) + unit(crackle(.5, r, 220, 3000)) * .5
    return place(1.5, [(0, 1, unit(hit(r, .3, 1.) + .5 * knock(r, timber(r, .7), .3, .9)[:int(.3 * SR)])), (.01, .7, arc)] + [(.18 + .5 * (1 - .6 ** i), .5 * .7 ** i, unit(knock(r, tin(r, 700), .15, .7))) for i in range(5)] + [(.1, .3, level(hp(noise(r, 1.2), 2600)) * np.clip(smooth_noise(r, int(1.2 * SR), 30), 0, None) * env([(0, 0), (.1, 1), (1.2, 0)], 1.2, .03) * .2)])


@snd("block.backrooms.intercom.chime", L0, "intercom_chime", 1, -5, "The intercom chimes", 1.0, 16)
def _(v, r):                                                                                              # the box wakes with a thump and its hum; two worn-out notes, not quite in tune any more; it stays open a moment
    d = 2.4; t = tax(d); n = int(d * SR)
    note = lambda f, s, g: g * sum(a * np.sin(2 * np.pi * f * k * (t - s) * (1 - .0012 * np.sin(2 * np.pi * 5.1 * t))) for k, a in ((1, 1), (2, .28), (2.76, .2), (5.4, .06))) * np.exp(-(t - s).clip(0) * 2.6) * np.clip((t - s) * 250, 0, 1)
    x = note(654, .32, .7) + note(521, .92, .75) + place(d, [(.02, .5, unit(lp(knock(r, timber(r, 1.2), .3, .3), 700))), (2.2, .25, unit(knock(r, tin(r, 800), .1, .8)))])
    x = bp(np.tanh(x * 1.8), 320, 3300) + (level(bp(noise(r, d), 700, 4200)) * .035 + .05 * np.sin(2 * np.pi * 120 * t)) * ((t > .03) & (t < 2.22)); return x


@snd("block.backrooms.flickering_wallpaper", L0, "flickering_wallpaper", 4, -5, "Wallpaper flickers", 1.0, 16)
def _(v, r):                                                                                              # paper beating against a wall that is not always behind it
    d = 1.1; t = tax(d); n = int(d * SR); beat = np.clip(smooth_noise(r, n, 15), 0, None) ** .7
    paper = level(bp(noise(r, d), 700, 5600)) * beat * .5; hole = level(resonator(noise(r, d), 74, 9)) * (1 - np.clip(beat, 0, 1)) * .5
    return (paper + hole + mains(r, d, 1.4, .6) * .5 * (beat < .35)) * env([(0, 0), (.05, 1), (.8, .85), (d, 0)], d, .02)


# ------------------------------------------------------------------ underfoot
@snd("block.backrooms.level0.carpet_step", L0, "carpet_step", 12, -9, "Footsteps", .8, 16)
def _(v, r):                                                                                              # old wet carpet over boards: the weight, the pile giving, water pushed out of it and drawn back
    d = .42; heel = unit(lp(hit(r, .2, .1), 260) + .5 * lp(knock(r, timber(r, 1.4), .2, .1), 330)); pile = unit(cloth(r, .16, 320, 2400)) * env([(0, 0), (.02, 1), (.16, 0)], .16, .006)
    wetness = r.uniform(.25, .75); out = level(bp(noise(r, .2), 500, 2600)) * np.clip(smooth_noise(r, int(.2 * SR), 55), 0, None) * env([(0, 0), (.05, 1), (.2, 0)], .2, .01) * .16
    return place(d, [(.0, .9, heel), (.012, .55, pile), (.05, wetness, out), (r.uniform(.16, .21), .30, pile[::-1] * .8)] + [(r.uniform(.06, .22), wetness * .13, unit(drop(r, r.uniform(500, 1200), .2, .1))) for _ in range(3)])


@snd("block.backrooms.level0.squelch", L0, "squelch", 10, -12, "Carpet squelches", .7, 12)
def _(v, r):                                                                                              # a foot going into carpet that's full of water: it's pressed out through the pile, and as the weight comes off the air goes back in with small wet ticks
    d = .55; n = int(d * SR); t = tax(d); press = env([(0, 0), (.03, 1), (.11, .35), (.2, 0), (d, 0)], d, .01); lift = env([(0, 0), (.22, 0), (.29, 1), (.38, .3), (.47, 0), (d, 0)], d, .01)
    lumps = np.clip(smooth_noise(r, n, 48), 0, None) ** 1.4; body = level(resonator(noise(r, d), r.uniform(380, 560), 240) + .6 * resonator(noise(r, d), r.uniform(1100, 1500), 500))
    x = body * lumps * press + .7 * level(bp(noise(r, d), 900, 4200)) * np.clip(smooth_noise(r, n, 90), 0, None) * lift + .4 * level(lp(noise(r, d), 220)) * press
    return x + place(d, [(r.uniform(.2, .42), r.uniform(.08, .22), unit(drop(r, r.uniform(700, 1900), .12, .1))) for _ in range(int(r.integers(4, 9)))])


# ------------------------------------------------------------------ off the supply shelves
def off_shelf(r, scrape=.12):
    """A thing dragged the last inch over dusty sheet steel, and the shelf's own answer."""
    d = .26; g = level(modes(slips(r, d, lambda u: 210 + 160 * u / d, .5), tin(r, 420))) * env([(0, 0), (.04, 1), (.2, .5), (d, 0)], d, .01)
    return unit(g + .5 * level(bp(noise(r, d), 900, 5200)) * env([(0, 0), (.05, .7), (d, 0)], d, .01)) * scrape


@snd("block.backrooms.level0.take_can", L0, "take_can", 6, -8, "A can is taken off a shelf", .8, 14)
def _(v, r):                                                                                              # full, so it hardly rings: the slide, its rim ticking on the lip, and the sheet settling after it
    f = r.uniform(900, 1250); full = [(f * k, s, g) for k, s, g in ((1, .035, 1), (1.9, .028, .7), (2.7, .02, .5), (4.3, .014, .4))]
    return place(.8, [(0, 1, off_shelf(r, .4)), (r.uniform(.17, .22), .75, unit(knock(r, full, .2, .7))), (r.uniform(.24, .3), .16, unit(lp(knock(r, tin(r, 170), .45, .3), 2600)))])


@snd("block.backrooms.level0.take_bottle", L0, "take_bottle", 6, -9, "A bottle is taken off a shelf", .8, 14)
def _(v, r):                                                                                              # the wall of it giving, and what's in it slopping
    f = r.uniform(420, 620); body = [(f * k, s, g) for k, s, g in ((1, .03, 1), (2.3, .02, .5), (3.6, .012, .4))]
    slop = [(r.uniform(.16, .5), r.uniform(.12, .3), unit(drop(r, r.uniform(320, 760), .5, .16))) for _ in range(4)]
    return place(.9, [(0, 1, off_shelf(r, .26)), (r.uniform(.14, .2), .6, unit(knock(r, body, .16, .45))), (.26, .16, unit(lp(knock(r, tin(r, 170), .4, .25), 2200)))] + slop)


@snd("block.backrooms.level0.take_box", L0, "take_box", 6, -9, "A box is taken off a shelf", .8, 14)
def _(v, r):                                                                                              # card, and the dry stuff in it running to one end
    d = .42; grains = np.zeros(int(d * SR)); k = r.integers(0, len(grains) - 600, 90)
    for i in k: grains[i:i + 240] += bp(r.standard_normal(240), 1800, 7000) * np.exp(-np.arange(240) / 40) * r.uniform(.3, 1)
    return place(.8, [(0, .7, off_shelf(r, .2)), (.03, .5, unit(cloth(r, .2, 700, 4800)) * env([(0, 0), (.03, 1), (.2, 0)], .2, .01)), (.15, .3, unit(grains) * env([(0, 0), (.06, 1), (d, 0)], d, .01)), (.2, .3, unit(lp(knock(r, timber(r, .5), .12, .2), 900)))])


@snd("block.backrooms.level0.box_open", L0, "box_open", 4, -5, "A box is torn open", .9, 18)
def _(v, r):                                                                                              # parcel tape coming off card in jerks, then the flaps
    d = r.uniform(.5, .7); n = int(d * SR); rip = level(bp(noise(r, d), 1300, 8800)) * (.35 + np.clip(smooth_noise(r, n, 38), 0, None)) * env([(0, 0), (.03, 1), (d - .05, .9), (d, 0)], d, .005)
    flap = lambda: unit(lp(knock(r, timber(r, .7), .3, .25), 700) + .4 * np.pad(unit(cloth(r, .2, 400, 3200)) * env([(0, 0), (.04, 1), (.2, 0)], .2, .01), (0, int(.3 * SR) - int(.2 * SR))))
    return place(d + 1, [(0, .6, unit(rip)), (d + .06, .7, flap()), (d + r.uniform(.24, .36), .55, flap())])


# ------------------------------------------------------------------ what is still running
@snd("block.backrooms.level0.cooler", L0, "cooler_loop", 1, -8, "A water cooler hums", .5, 12)
def _(v, r):
    d = 13; n = int(d * SR); t = tax(d); x = sum(g * np.sin(2 * np.pi * f * t + r.uniform(0, 6)) * (1 + .3 * smooth_noise(r, n, .4)) for f, g in ((59.2, .8), (118.4, 1), (177.6, .4), (236.8, .3), (355, .12)))
    return loop(x * (1 + .10 * np.sin(2 * np.pi * 7.4 * t)) + level(modes(slips(r, d, lambda _: 29.6, .02), tin(r, 260))) * .16 + level(bp(noise(r, d), 200, 900)) * .10, 3)


@snd("block.backrooms.level0.cooler_glug", L0, "cooler_glug", 5, -6, "A water cooler gurgles", .8, 14)
def _(v, r):                                                                                              # a big slow bubble or two going up through five gallons
    d = 2; p, s = [], .05
    for k in range(int(r.integers(2, 6))):
        l = r.uniform(.12, .24); q = tax(l); f = r.uniform(120, 210) * (1 + .9 * q / l); p.append((s, r.uniform(.6, 1), np.sin(2 * np.pi * np.cumsum(f) / SR) * np.sin(np.pi * q / l) ** .7 + .25 * level(bp(noise(r, l), 300, 1300)) * np.sin(np.pi * q / l) * .4)); s += l * r.uniform(.9, 1.7)
    return lp(place(d, p + [(s + .1 + .08 * i, .16, drop(r, r.uniform(500, 1000), .6, .2)) for i in range(4)]), 2400)


@snd("block.backrooms.level0.tv", L0, "tv_loop", 1, -12, "A television hisses", .5, 12)
def _(v, r):
    d = 13; n = int(d * SR); t = tax(d); h = level(hp(lp(noise(r, d), 7600), 500)) * (.8 + .16 * smooth_noise(r, n, 2.2)); roll = np.exp(-(((t % 2.6) - 1.3) / .09) ** 2)
    ghost = level(resonator(noise(r, d), 480, 90) + resonator(noise(r, d), 1150, 160) * .6) * np.clip(smooth_noise(r, n, 3.4), 0, None) * np.clip(smooth_noise(r, n, .2), 0, None)            # now and then it nearly has a programme
    return loop(h * (1 - .4 * roll) * .5 + ghost * .22 + .16 * np.sin(2 * np.pi * 120 * t) + .04 * np.sign(np.sin(2 * np.pi * 60 * t)), 3)


@snd("block.backrooms.level0.washer", L0, "washer_loop", 1, -7, "A washing machine turns", .5, 14)
def _(v, r):                                                                                              # a quarter-turn, wait, and back; the load slaps over; the bearing complains once each time
    d = 25; n = int(d * SR); x = level(lp(noise(r, d), 150)) * .05; t = tax(d); go = np.clip(np.sin(2 * np.pi * t / 5.5) * 3, -1, 1); on = np.abs(go) ** 2
    x = x + (np.sin(2 * np.pi * np.cumsum(48 + 6 * on) / SR) * .5 + np.sin(2 * np.pi * np.cumsum(148 + 9 * on) / SR) * .22) * on + level(bp(noise(r, d), 260, 1500)) * np.clip(smooth_noise(r, n, 6), 0, None) * on * .16
    p = [(s, r.uniform(.5, .9), unit(lp(knock(r, timber(r, 1.5), .5, .2), 520) + .5 * np.pad(unit(level(bp(noise(r, .3), 300, 1800)) * env([(0, 0), (.03, 1), (.3, 0)], .3, .01)), (0, int(.5 * SR) - int(.3 * SR))))) for s in np.arange(.7, d - 1, .92) if on[int(s * SR)] > .6]
    return loop(x + place(d, p + [(s, .10, groan(r, .5, iron(r, 420, .1, 5), 30, 70)) for s in np.arange(.4, d - 1, 2.75)]), 3)


@snd("block.backrooms.level0.radiator", L0, "radiator_loop", 1, -14, "A radiator hisses", .4, 10)
def _(v, r):
    d = 13; n = int(d * SR); return loop(level(bp(noise(r, d), 2600, 7000)) * (.5 + .16 * smooth_noise(r, n, 1.1)) * .5 + level(resonator(noise(r, d), 212, 14)) * .16 + level(bp(noise(r, d), 240, 900)) * np.clip(smooth_noise(r, n, 8), 0, None) * .14, 3)


@snd("block.backrooms.level0.radiator_knock", L0, "radiator_knock", 5, -5, "A radiator knocks", .8, 20)
def _(v, r):                                                                                              # the pipes taking up the heat
    s, p = .05, []
    for k in range(int(r.integers(2, 8))): p.append((s, r.uniform(.4, 1), unit(knock(r, iron(r, r.uniform(180, 230), .35, 7), .8, r.uniform(.3, .7))))); s += r.uniform(.12, .5) * (1 + .15 * k)
    return far(place(3.2, p), r, 2600, .7, .3)


if __name__ == "__main__":
    os.makedirs(L0, exist_ok=True)
    jobs = [(e, v) for e, a in K.ALL.items() if not sys.argv[1:] or any(o in e for o in sys.argv[1:]) for v in range(a[2])]
    with ProcessPoolExecutor(2) as pool:
        for _ in pool.map(K.make, jobs): pass
    K.registry()
    print("made", len(jobs), "takes of", len({e for e, _ in jobs}), "sounds")
