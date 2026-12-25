#!/usr/bin/env python3
"""The Office Floors' sounds [23 Dec], synthesised with make_pool_maze_sounds.py's tools: the lights' hum in a low, carpeted room, the dark where they're off, the stairwells' echo, the
plenum, the lifts, and what the machines do. Nothing is a recording and no tune is anybody's: the hold music is made up here.

    python3 tools/make_office_sounds.py
"""
import os

exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "make_pool_maze_sounds.py")).read().split("\nn = int(38 * SR)")[0])
rng = np.random.default_rng(2323)
n = int(30 * SR)
tone = lambda f, sec, a=1.0: a * np.sin(2 * np.pi * f * t_(sec))


def tick(sec=.02, lo=900, hi=7000, k=260):
    return noise(int(sec * SR), lo, hi) * np.exp(-t_(sec) * k)


def buzz(m, a):
    """A fluorescent tube's ballast: twice the mains and its harmonics, never quite steady."""
    t = np.arange(m) / SR
    w = 1 + .08 * slow(m, 2)
    return a * w * sum(np.sin(2 * np.pi * 120 * k * t + k * k) / k ** g for k, g in ((1, 1), (2, .8), (3, 1.1), (4, .9), (6, 1.0), (8, 1.1), (12, 1.2)))


L = {}
L["hum"] = room(buzz(n, .10) + noise(n, 60, 420) * .035 * (.8 + .2 * slow(n, .3)), .35, 3, 4000, .35)
L["dark"] = room(noise(n, 40, 190) * .06 * (.6 + .4 * slow(n, .25)) + noise(n, 300, 900) * .004, .4, 4, 1500, .4)
s = np.zeros(n)
for k in range(5):
    put(s, thud(rng.uniform(48, 80), .5), rng.uniform(1, 26), .3)
L["stairwell"] = room(s + noise(n, 50, 260) * .03 + buzz(n, .03), 2.8, 4, 3200, .8)
L["machines"] = room(hum(n, 60, .06) + noise(n, 180, 2600) * .05 * (.9 + .1 * slow(n, 1)) + tone(1180, 30, .004), .5, 3, 6000, .3)
for k, x in L.items():
    save("ambience", "offices_" + k, x, {"hum": .3, "dark": .3, "stairwell": .4, "machines": .35}[k], loop=True)

E = {}                                                                                     # name: (takes, gain, subtitle)


def takes(name, k, sub, fn, gain=.7):
    for i in range(k):
        x = fn(i)
        m = min(len(x) // 4, int(.02 * SR))
        x = x.copy()
        x[-m:] *= np.linspace(1, 0, m)
        save("office", f"{name}_{i + 1}", x, gain)
    E[name] = (k, sub)


def bell(f, sec, a=1.0):
    t = t_(sec)
    return a * sum(np.sin(2 * np.pi * f * m * t) * np.exp(-t * d) * g for m, d, g in ((1, 2.2, 1), (2.76, 5, .4), (5.4, 11, .2), (8.9, 20, .1))) * np.minimum(1, t / .001)


def lift_run(i):
    m = 7 * SR
    t = np.arange(m) / SR
    ramp = np.minimum(1, t / 1.1)
    motor = np.sin(2 * np.pi * np.cumsum(40 + 46 * ramp) / SR) + .5 * np.sin(2 * np.pi * np.cumsum(80 + 92 * ramp) / SR)
    x = motor * .25 * ramp + noise(m, 60, 500) * .10 * ramp
    put(x, thud(38, .6), .02, .8)
    for q in np.arange(1.2, 6.8, .83):
        put(x, tick(.05, 200, 1800, 90), q + rng.uniform(-.04, .04), .10)
    return room(x * np.minimum(1, (7 - t) / .8), .5, 2.4, 2600, .5)


def lift_door(i):
    m = int(2.1 * SR)
    t = np.arange(m) / SR
    x = noise(m, 250, 2600) * .10 * np.sin(np.pi * np.clip(t / 1.6, 0, 1)) ** .4 * (.7 + .3 * slow(m, 18))
    put(x, thud(70, .4), 1.55, .7)
    put(x, tick(.04, 400, 3000, 110), .03, .5)
    return room(x, .5, 3, 4000, .35)


def ring(i):
    """An electronic desk phone: two tones warbling, on for two seconds."""
    m = int(2.6 * SR)
    t = np.arange(m) / SR
    w = (np.sin(2 * np.pi * 14 * t) > 0)
    x = np.where(w, np.sign(np.sin(2 * np.pi * (1180 + 25 * i) * t)), np.sign(np.sin(2 * np.pi * (930 + 20 * i) * t))) * (t < 1.9)
    return room(bp(x * .4, 500, 4200), .4, 3, 5000, .3)


def line(x):                                                                                # what a phone line leaves of a sound
    return bp(x, 320, 3100, 8) + noise(len(x), 400, 2600) * .006


def hold(i):
    """Hold music: a made-up tune on a cheap organ, four chords going round, with the line crackling."""
    beat, x = .52, np.zeros(int(17.5 * SR))
    ch = [(262, 330, 392), (220, 262, 330), (175, 220, 262), (196, 247, 294)]
    mel = [[659, 587, 523, 587], [523, 494, 440, 523], [440, 523, 587, 523], [494, 587, 523, 494]]
    order = (0, 1, 2, 3) if i % 2 == 0 else (0, 2, 1, 3)
    for bar in range(8):
        k = order[bar % 4]
        for f in ch[k]:
            t = t_(beat * 4)
            put(x, np.sin(2 * np.pi * f * t + .3 * np.sin(2 * np.pi * 5.6 * t)) * np.minimum(1, (beat * 4 - t) / .05) * np.minimum(1, t / .02), bar * beat * 4, .16)
        for q in range(4):
            if rng.random() < .82:
                t = t_(beat * .95)
                f = mel[k][(q + i) % 4]
                put(x, (np.sin(2 * np.pi * f * t) + .4 * np.sin(4 * np.pi * f * t)) * np.exp(-t * 2.4) * np.minimum(1, t / .008), (bar * 4 + q) * beat, .34)
    return line(x) * (1 - .5 * (slow(len(x), 1.2) > .93))


def breath(i):
    m = int(9 * SR)
    x = np.zeros(m)
    s, per = .3, rng.uniform(2.6, 3.4)
    while s + per < 9:
        a, b = int(per * .4 * SR), int(per * .5 * SR)
        put(x, noise(a, 500, 2200) * np.sin(np.pi * np.arange(a) / a) ** 1.5, s, .10)
        put(x, noise(b, 300, 1500) * np.sin(np.pi * np.arange(b) / b) ** 1.2, s + per * .45, .16)
        s += per * rng.uniform(.95, 1.1)
    return line(x)


def dial(i):
    return line((tone(350, 4) + tone(440, 4)) * .3)


def copier(i):
    m = int(6.5 * SR)
    t = np.arange(m) / SR
    up = np.clip(t / 1.4, 0, 1) * np.clip((6.5 - t) / 1, 0, 1)
    x = (np.sin(2 * np.pi * np.cumsum(60 + 130 * up) / SR) * .12 + noise(m, 200, 2400) * .07) * up
    for q in range(3):
        a = 1.6 + q * 1.35
        sw = noise(int(.9 * SR), 500, 4800) * np.sin(np.pi * np.arange(int(.9 * SR)) / (.9 * SR)) * .13
        put(x, sw, a)
        put(x, tick(.06, 300, 3000, 70), a + .95 + rng.uniform(-.03, .03), .8)
    return room(x, .4, 3, 5000, .3)


def printer(i):
    m = int(5 * SR)
    x = noise(m, 200, 1500) * .015
    s = .3
    while s < 4.4:
        a = rng.uniform(.28, .42)
        k = int(a * SR)
        t = np.arange(k) / SR
        put(x, bp(np.sign(np.sin(2 * np.pi * (170 + 12 * (i % 3)) * t)) * .3 + noise(k, 900, 5200) * .12, 200, 5200) * np.minimum(1, (a - t) / .02), s)
        put(x, tick(.03, 500, 4000, 140), s + a + .05, .5)
        s += a + rng.uniform(.10, .17)
    return room(x, .35, 3, 6000, .25)


def cooler(i):
    m = int(3.2 * SR)
    x = np.zeros(m)
    t = np.arange(m) / SR
    x += bubbles(m, 130, 350, 1500) * .05 * np.clip(t / .2, 0, 1) * np.clip((1.9 - t) / .3, 0, 1)
    for k in range(3 + i % 3):
        a = int(.22 * SR)
        q = np.arange(a) / SR
        f = rng.uniform(95, 150) * (1 + 1.4 * q / .22)
        put(x, np.sin(2 * np.pi * np.cumsum(f) / SR) * np.sin(np.pi * q / .22) ** .7, 1.0 + k * rng.uniform(.26, .4), .7)
    return room(x, .3, 2, 4000, .25)


def vend(i):
    m = int(3 * SR)
    x = np.zeros(m)
    a = int(1.4 * SR)
    put(x, bp(np.sign(np.sin(2 * np.pi * 92 * t_(1.4))), 80, 1500) * .14 + noise(a, 300, 2500) * .04, .3)
    put(x, tick(.03, 700, 5000, 160), .05, .6)
    put(x, thud(62, .5), 1.85, .9)
    put(x, noise(int(.25 * SR), 600, 5000) * np.exp(-t_(.25) * 22), 1.88, .16)
    return room(x, .4, 2, 5000, .3)


def tile(i):
    x = np.zeros(int(1.5 * SR))
    put(x, tick(.12, 150, 1600, 30), .02, .5)
    for q in range(6):
        put(x, tick(.05, 300, 4000, 90), .05 + rng.uniform(0, .6), rng.uniform(.05, .25))
    return room(x, .4, 4, 3500, .4)


def give(i):
    """The floor going: a long creak, and then it goes."""
    m = int(3 * SR)
    t = np.arange(m) / SR
    x = np.zeros(m)
    s = .05
    while s < 1.5:
        put(x, tick(.03, 200, 1500, 130), s, rng.uniform(.2, .5) * (.4 + s / 1.5))
        s += rng.uniform(.012, .05) * (1.8 - s / 1.2)
    put(x, thud(36, 1.1), 1.55, 1.0)
    for q in range(16):
        put(x, tick(.08, 150, 3000, 50), 1.6 + rng.uniform(0, .9), rng.uniform(.1, .45))
    return room(x, .6, 5, 2800, .4)


def clack(i):
    x = np.zeros(int(1.6 * SR))
    s = .02
    for k in range(5 + i % 4):
        put(x, tick(.03, 700, 5200, 190), s, rng.uniform(.4, 1))
        put(x, tick(.02, 1500, 6000, 260), s + .05, .3)
        s += rng.uniform(.09, .24)
    return room(x[:int((s + .35) * SR)], .35, 3, 6000, .3)


takes("lift_run", 1, "A lift's cables run", lift_run, .5)
takes("lift_door", 3, "Lift doors slide", lift_door, .5)
takes("lift_bell", 1, "A lift arrives", lambda i: room(bell(1046, 1.8, .6), .5, 3, 6000, .3), .4)
takes("phone_ring", 3, "A desk phone rings", ring, .5)
takes("phone_dial", 1, "A dial tone", dial, .3)
takes("phone_hold", 2, "Hold music", hold, .4)
takes("phone_breath", 6, "Somebody breathes on the line", breath, .4)
takes("phone_down", 3, "A receiver is put down", lambda i: room(put(put(np.zeros(int(.6 * SR)), tick(.05, 300, 3000, 80), .02, .8), tick(.04, 500, 4000, 120), .11, .5), .3, 2, 5000, .2), .4)
takes("copier", 3, "A copier warms up", copier, .5)
takes("printer", 6, "A printer prints", printer, .45)
takes("cooler", 6, "A water cooler gulps", cooler, .5)
takes("vending", 3, "Something drops in a machine", vend, .55)
takes("tile", 6, "A ceiling tile shifts", tile, .4)
takes("floor_gives", 6, "The floor gives", give, .7)
takes("keys", 6, "Keys are typed on", clack, .35)

S = R + "sounds.json"
d = json.load(open(S))
lang = json.load(open(R + "lang/en_us.json"))
for k, (c, s) in E.items():
    d["office." + k] = {"subtitle": "subtitles.backrooms.office." + k, "sounds": [f"backrooms:office/{k}_{i + 1}" for i in range(c)]}
    lang["subtitles.backrooms.office." + k] = s
for k, s in dict(hum="Lights hum", dark="A dark floor", stairwell="A stairwell echoes", machines="Fans run").items():
    d["ambient.backrooms.offices." + k] = {"subtitle": "subtitles.backrooms.offices." + k, "sounds": [{"name": "backrooms:ambience/offices_" + k, "stream": True}]}
    lang["subtitles.backrooms.offices." + k] = s
json.dump(d, open(S, "w"), indent=1)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1, ensure_ascii=False)
print(len(E) + 4, "sounds")
