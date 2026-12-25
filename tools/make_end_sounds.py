#!/usr/bin/env python3
"""The End Is Near's sounds [25 Dec], synthesised from what makes them (relays, a bell, a drawer, plastic letters, ballasts) and placed in rooms worked out by tools/acoustics/room.py. The shop's three
pieces of music are this mod's own, played a little warped, as off a tape that's been round for twelve years. Nothing is a recording. The announcements are not here: the author records them
(drop them in as sounds/shop/say_1.ogg to say_28.ogg and run this again: each one that's there is put in sounds.json).

    python3 tools/make_end_sounds.py [name ...]
"""
import os
import sys

_A = sys.argv
ONLY_ = set(_A[1:])
_H = os.path.dirname(os.path.abspath(__file__))
sys.argv = _A[:1]
exec(open(os.path.join(_H, "make_fun_sounds.py")).read().split("def loops():")[0].replace("__file__", repr(os.path.join(_H, "make_fun_sounds.py"))))
ONLY = ONLY_
E = {}
SHOP, STOCK, DEEP = AC.Room(60, 40, 6, "plaster", "carpet"), AC.Room(26, 9, 5, "concrete"), AC.Room(84, 50, 6, "plaster", "carpet")


def takes(name, k, sub, fn, gain=.7):
    global rng
    E[name] = (k, sub)
    if ONLY and name not in ONLY: return
    rng = np.random.default_rng(sum(ord(c) * (q + 5) for q, c in enumerate(name)))
    for i in range(k):
        x = np.asarray(fn(i), float).copy()
        m = min(len(x) // 4, int(.08 * SR))
        x[-m:] *= np.linspace(1, 0, m)
        save("shop", f"{name}_{i + 1}", x, gain)


def loop(name, sub, gain, fn):
    global rng
    E["@" + name] = (1, sub)
    if ONLY and name not in ONLY: return
    rng = np.random.default_rng(len(name) * 97 + ord(name[0]))
    save("ambience", "shop_" + name, fn(int(24 * SR)), gain, loop=True)


def room(m):
    """A big empty carpeted shop: next to nothing, and all of it a long way up."""
    x = noise(m, 45, 300) * .07 * (.8 + .2 * slow(m, .2)) + noise(m, 300, 2200) * .008
    for _ in range(9): put(x, tick(.03, 700, 3600, 140), rng.uniform(.5, 23), rng.uniform(.02, .07))
    return at(x, DEEP)[:m]


def air(m):
    x = noise(m, 60, 700) * .1 * (.9 + .1 * slow(m, .4)) + motor(m, 29, .05) + motor(m, 58, .02) + noise(m, 900, 3000) * .012 * (.8 + .2 * slow(m, .7))
    return at(x, SHOP)[:m]


def hum(m):
    t = np.arange(m) / SR
    x = sum(np.sin(2 * np.pi * 120 * k * t + k * k * 1.7) / k ** 1.25 for k in range(1, 12)) * (.85 + .15 * slow(m, .8)) * .05 + noise(m, 2600, 6800) * .004
    for _ in range(6): put(x, tick(.02, 2000, 8000, 260), rng.uniform(.5, 23), rng.uniform(.02, .06))
    return at(x, SHOP)[:m]


def sign(m):
    """THE END, once it's the only thing lit: old transformers behind plastic."""
    t = np.arange(m) / SR
    g = 1 - .55 * (slow(m, 6) > 1.1)
    x = sum(np.sin(2 * np.pi * 60 * k * t + k) / k ** .8 for k in range(1, 26)) * .045 * g * (.85 + .15 * slow(m, 2)) + noise(m, 3000, 7000) * .006 * g
    return at(x, SHOP)[:m]


def hold(m):
    """The phone, off its hook, for as long as it's off: eight soft bars, down a wire."""
    x = np.zeros(m)
    b = 24 / 32
    for q, c in enumerate([(60, 64, 67), (57, 60, 64), (65, 69, 72), (55, 59, 62)] * 2):
        for k in range(4): put(x, ep(c[k % 3] + 12, b * 1.6), (q * 4 + k) * b, .34)
        put(x, ep((76, 72, 77, 74, 79, 76, 74, 71)[q], b * 3), q * 4 * b, .4)
    x = bp(np.tanh(x * 1.5), 420, 2900, 3) * (.85 + .15 * slow(m, .5)) + noise(m, 400, 3000) * .01
    return x[:m]


# ---------------------------------------------------------------- the music

def ep(n, sec, bright=1.0):
    """An electric piano: a tine and its overtone, dying away."""
    t = t_(sec); f = NOTE(n)
    x = np.sin(2 * np.pi * f * t + 1.1 * bright * np.exp(-t * 5) * np.sin(2 * np.pi * f * t)) + .16 * np.sin(2 * np.pi * f * 4.0 * t) * np.exp(-t * 9)
    return x * np.minimum(1, t / .006) * np.exp(-t * 1.5) * np.minimum(1, (sec - t) / .04) * (1 + .12 * np.sin(2 * np.pi * 4.6 * t))


def pad_(c, sec):
    t = t_(sec); m = len(t)
    x = sum(np.sin(2 * np.pi * NOTE(n) * t * (1 + d)) for n in c for d in (-.0018, .0016)) / len(c)
    return x * np.minimum(1, np.minimum(t, sec - t) / .5)


def bass(n, sec):
    t = t_(sec)
    return (np.sin(2 * np.pi * NOTE(n) * t) + .35 * np.sin(4 * np.pi * NOTE(n) * t)) * np.minimum(1, t / .01) * np.exp(-t * 2.2) * np.minimum(1, (sec - t) / .03)


def vibes(n, sec):
    t = t_(sec); f = NOTE(n)
    return (np.sin(2 * np.pi * f * t) + .22 * np.sin(2 * np.pi * f * 3.98 * t) * np.exp(-t * 7)) * np.minimum(1, t / .004) * np.exp(-t * 2.1) * (1 + .3 * np.sin(2 * np.pi * 5.4 * t)) * np.minimum(1, (sec - t) / .04)


def warped(x, deep=.0035):
    """Played too many times: the pitch wanders (wow), shivers (flutter), dips now and then, and the top has gone."""
    m = len(x); t = np.arange(m) / SR
    rate = 1 + deep * np.sin(2 * np.pi * .55 * t + 1) + deep * .7 * slow(m, .25) + .0007 * np.sin(2 * np.pi * 8.3 * t)
    for s in np.arange(17, m / SR - 6, rng.uniform(19, 27)): rate -= .022 * np.exp(-((t - s) / .45) ** 2)
    y = np.interp(np.cumsum(rate), np.arange(m), x)
    y = bp(y, 90, 5200, 2) * (.9 + .1 * slow(m, .6)) + noise(m, 1200, 5200) * .004
    return y


def piece(sec, bpm, chords, tune, lead, swing=.0):
    b = 60 / bpm; x = np.zeros(int((sec + 1) * SR)); bar = 0
    while (bar + 1) * 4 * b < sec - 3:
        c = chords[bar % len(chords)]; s = bar * 4 * b
        put(x, pad_(c, 4 * b + .4), s, .16)
        for k, (g, o) in enumerate([(1, 0), (.55, 1.5), (.7, 2.5)]):
            for n in c: put(x, ep(n, b * 1.7), s + o * b + swing * b * (o % 1 > 0) + rng.uniform(0, .012), .16 * g)
        put(x, bass(c[0] - 12 if c[0] > 45 else c[0], b * 1.8), s, .5); put(x, bass((c[0] - 12 if c[0] > 45 else c[0]) + 7, b * 1.4), s + 2 * b, .34)
        for k in range(8): put(x, noise(int(.07 * SR), 3500, 7800) * np.exp(-t_(.07) * (55 if k % 2 else 38)), s + k * b / 2 + swing * b * (k % 2), .045 if k % 2 else .06)
        for k in (1, 3): put(x, noise(int(.16 * SR), 900, 4200) * np.exp(-t_(.16) * 26), s + k * b, .06)
        if bar >= 4:                                                                       # four bars of nothing much, and then the tune, with a rest every third time round
            r = (bar - 4) % len(tune)
            if ((bar - 4) // len(tune)) % 3 != 2:
                for n, o, d in tune[r]: put(x, lead(n, d * b + .5), s + o * b + swing * b * (o % 1 > 0), .34)
        bar += 1
    put(x, sum(ep(n, 3.0) for n in chords[0]), bar * 4 * b, .16)
    x = x[:int(sec * SR)]; m = len(x); t = np.arange(m) / SR
    x = warped(np.tanh(x * 1.1))
    return at(x, SHOP, wet=1.0)[:m] * .35 + x * .65 * np.minimum(1, np.minimum(t / .5, (sec - t) / 2.0))


MUSIC = {
    # soft and pleased with itself, in F
    "thank_you_for_shopping": ("Thank You for Shopping", 96, lambda: piece(96, 92, [(53, 57, 60, 64), (50, 53, 57, 60), (55, 58, 62, 65), (48, 52, 58, 62)] * 1 + [(53, 57, 60, 64), (57, 60, 64, 67), (58, 62, 65, 69), (48, 52, 58, 62)],
        [[(72, 0, 1), (76, 1, .5), (77, 1.5, 1.5)], [(74, .5, 1), (72, 2, 1.5)], [(70, 0, 1), (74, 1, .5), (77, 1.5, 2)], [(76, .5, 1), (74, 2, 1)], [(72, 0, 1), (76, 1, .5), (79, 1.5, 1.5)], [(81, 0, 1.5), (79, 2, 1)], [(77, 0, 1), (74, 1.5, .5), (72, 2, 1.5)], [(70, 0, .5), (72, 1, 2.5)]], vibes, .08)),
    # slower, in E flat: the hour nobody comes in
    "aisle_nine": ("Aisle Nine", 88, lambda: piece(88, 74, [(51, 55, 58, 62), (56, 60, 63, 67), (53, 56, 60, 63), (46, 50, 56, 60)],
        [[(70, 0, 2), (74, 2, 1.5)], [(75, 0, 1), (72, 1.5, 2)], [(68, .5, 1), (72, 2, 1.5)], [(70, 0, 3)]], ep)),
    # brisk, in D: everything must go
    "while_stocks_last": ("While Stocks Last", 80, lambda: piece(80, 112, [(50, 54, 57, 61), (55, 59, 62, 66), (52, 55, 59, 62), (45, 49, 55, 59)],
        [[(78, 0, .5), (76, .5, .5), (73, 1, 1), (69, 2.5, 1)], [(71, 0, .5), (74, .5, .5), (78, 1.5, 1.5)], [(76, 0, 1), (74, 1.5, .5), (71, 2, 1.5)], [(73, .5, .5), (76, 1, 2)]], vibes, .1)),
}

# ---------------------------------------------------------------- the rest

rel = lambda: tick(.03, 500, 4200, 120)
takes("bank", 6, "A row of lights goes out", lambda i: at(pad(knock(rng.uniform(92, 120), .4, 13) * 1.2, 1.2) + pad(np.concatenate([np.zeros(int(.012 * SR)), rel() * .7]), 1.2) + pad(np.concatenate([np.zeros(int(.05 * SR)), bell(rng.uniform(420, 560), .5, .06)]), 1.2), SHOP, seed=i), .9)
takes("chime", 1, "An announcement chimes", lambda i: at(speaker(pad(bell(784, 2.0, .7), 2.3) + np.concatenate([np.zeros(int(.55 * SR)), pad(bell(622, 1.7, .7), 2.3)])[:int(2.3 * SR)] , .4), SHOP, seed=i), .5)
takes("mic", 6, "A microphone clicks on", lambda i: at(speaker(pad(rel(), .8) + pad(np.concatenate([np.zeros(int(.03 * SR)), knock(150, .12, 40) * .5]), .8) + noise(int(.8 * SR), 500, 3600) * .05 * np.exp(-t_(.8) * 5), .6), SHOP, seed=i), .45)
takes("till", 6, "A till opens", lambda i: seq((bell(rng.uniform(2050, 2150), 1.1, .8), .0, .8), (tick(.05, 600, 4200, 80), .03, .9), (motor(int(.18 * SR), 90, .3), .05, .6), (knock(175, .2, 24), .24, 1), sec=1.3, where=SHOP, seed=i), .7)
takes("till_shut", 6, "A till shuts", lambda i: seq((motor(int(.16 * SR), 80, .25), .0, .6), (knock(rng.uniform(140, 170), .25, 22), .15, 1), (tick(.04, 900, 5200, 110), .16, .9), sec=.7, where=SHOP, seed=i), .7)
takes("pick_up", 6, "A phone is picked up", lambda i: seq((tick(.03, 700, 4200, 130), 0, .9), (tick(.02, 1500, 6000, 220), .09, .5), (knock(320, .1, 60), .02, .4), sec=.5, where=PARTY, seed=i), .5)
takes("hang_up", 6, "A phone is put down", lambda i: seq((knock(290, .14, 46), 0, .9), (tick(.03, 800, 4600, 130), .015, .8), (bell(1650, .4, .15), .02, .4), sec=.6, where=PARTY, seed=i), .55)
takes("board", 6, "A shelf tips, somewhere", lambda i: at(pad(knock(rng.uniform(120, 170), .5, 12), 1.8) + pad(np.concatenate([np.zeros(int(.21 * SR)), knock(rng.uniform(200, 260), .3, 20) * .5]), 1.8) + pad(np.concatenate([np.zeros(int(.34 * SR)), knock(rng.uniform(200, 260), .2, 26) * .25]), 1.8), DEEP, seed=i), .6)
takes("camera", 6, "A camera turns", lambda i: at(pad(motor(int(1.1 * SR), rng.uniform(150, 175), .3) * np.sin(np.pi * t_(1.1) / 1.1) ** .4 + noise(int(1.1 * SR), 1800, 4800) * .03, 1.4) + pad(np.concatenate([np.zeros(int(1.1 * SR)), tick(.02, 1200, 5000, 200) * .4]), 1.4), SHOP, seed=i), .4)
takes("letter", 6, "A letter falls, somewhere", lambda i: seq(*[(knock(rng.uniform(420, 620), .12, 48) + pad(tick(.03, 1200, 5200, 150), .12), s, g) for s, g in ((0, 1), (.13, .5), (.2, .3), (.25, .18))], sec=1.4, where=DEEP, seed=i), .6)
takes("door", 6, "A stockroom door opens", lambda i: seq((tick(.05, 500, 3200, 70), 0, .9), (knock(rng.uniform(85, 110), .4, 14), .05, .9), (noise(int(.6 * SR), 120, 900) * np.sin(np.pi * t_(.6) / .6) * .12, .1, .7), sec=1.2, where=STOCK, seed=i), .75)
takes("locked", 6, "A locked door", lambda i: seq((knock(rng.uniform(130, 170), .15, 34), 0, .9), (tick(.04, 600, 3400, 90), .02, .8), (knock(rng.uniform(120, 150), .15, 34), .13, .7), sec=.6, where=SHOP, seed=i), .65)
takes("drawer", 6, "A drawer is opened", lambda i: seq((noise(int(.4 * SR), 180, 1700) * np.sin(np.pi * t_(.4) / .4) * .4, 0, .8), (knock(rng.uniform(170, 210), .2, 26), .36, .9), (tick(.04, 700, 3800, 100), .37, .5), sec=.9, where=STOCK, seed=i), .6)
takes("switch", 6, "A light switch", lambda i: seq((tick(.025, 900, 5400, 200), 0, 1), (knock(420, .07, 80), .002, .5), sec=.35, where=STOCK, seed=i), .5)
loop("room", "A shop, with nobody in it", .28, room)
loop("air", "Air conditioning", .3, air)
loop("hum", "Strip lights hum", .22, hum)
loop("sign", "A lit sign buzzes", .35, sign)
loop("hold", "Hold music", .4, hold)
for k, (title, sec, fn) in MUSIC.items():
    if ONLY and k not in ONLY: continue
    rng = np.random.default_rng(sum(map(ord, k)))
    save("music", "shop_" + k, fn(), .7)

S = R + "sounds.json"
d = json.load(open(S))
lang = json.load(open(R + "lang/en_us.json"))
for k, (c, s) in E.items():
    if k[0] == "@":
        k = k[1:]
        n = "shop.hold" if k == "hold" else "ambient.backrooms.shop." + k
        d[n] = {"subtitle": "subtitles.backrooms.shop.amb." + k, "sounds": [{"name": "backrooms:ambience/shop_" + k, "stream": True}]}
        lang["subtitles.backrooms.shop.amb." + k] = s
    else:
        d["shop." + k] = {"subtitle": "subtitles.backrooms.shop." + k, "sounds": [f"backrooms:shop/{k}_{i + 1}" for i in range(c)]}
        lang["subtitles.backrooms.shop." + k] = s
for k, (title, sec, fn) in MUSIC.items(): d["music.backrooms.shop." + k] = {"sounds": [{"name": "backrooms:music/shop_" + k, "stream": True}]}
for k in range(1, 29):                                                                       # the author's own voice, as it comes in
    d.pop(f"shop.say.{k}", None)
    if os.path.exists(R + f"sounds/shop/say_{k}.ogg"): d[f"shop.say.{k}"] = {"sounds": [{"name": f"backrooms:shop/say_{k}", "stream": True}]}
json.dump(d, open(S, "w"), indent=1)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1, ensure_ascii=False)
print(len(E) + len(MUSIC), "sounds")
