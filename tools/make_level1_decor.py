#!/usr/bin/env python3
"""Level 1's wall fittings: thermostats with a live digital read-out (Celsius or Fahrenheit), light
switches (on and off), big red push buttons, fire alarm pull stations (and pulled), breaker boxes
(shut and open), intercoms, keypads, stopped clocks, wall vents, valve wheels, emergency lights,
electricity meters, fire extinguishers and emergency call boxes. All original designs.

    python3 tools/make_level1_decor.py
"""
import json

import numpy as np
from PIL import Image, ImageDraw

from modelkit import R, ROT, Sheet, box, fill, grain, grid, model, scaled_display, solid, w

lang = json.load(open(R + "lang/en_us.json"))
S = Sheet("l1_decor", grid=8, px=32)


def c(key, col, amt=10, edge=0.15):
    return S.cell(key, solid(col, amt, edge, felt=0.04))


beige = c("beige", (214, 206, 186), 6)
screen = c("screen", (24, 30, 26), 4, 0.05)
plate = c("plate", (232, 228, 218), 5)
toggle = c("toggle", (244, 242, 236), 4)
redb = c("red", (196, 36, 30), 10)
redd = c("red_dark", (140, 24, 20), 8)
yellow = c("yellow", (226, 186, 40), 10)
grey = c("grey", (150, 154, 158), 10, 0.2)
greyd = c("grey_dark", (90, 94, 100), 8, 0.2)
black = c("black", (30, 30, 32), 6)
chrome = c("chrome", (200, 204, 210), 14, 0.25)
green = c("green", (60, 170, 80), 8)
white = c("white", (240, 240, 236), 4)
glass = S.cell("glass", lambda f, rng, p: (lambda a: (a.__setitem__((slice(None), slice(None), 3), 150), a)[1])(solid((210, 224, 230), 6, 0.05)(f, rng, p)))


def drawn(key, draw):
    def d(f, rng, p):
        im = Image.new("RGBA", (p * 4, p * 4), (0, 0, 0, 0))
        draw(ImageDraw.Draw(im), p * 4)
        return np.asarray(im.resize((p, p), Image.LANCZOS), float)
    return S.cell(key, d)


def grille(dr, s):
    dr.rectangle((0, 0, s, s), fill=(170, 172, 176, 255))
    for y in range(s // 10, s, s // 6):
        dr.rectangle((s * 0.08, y, s * 0.92, y + s * 0.07), fill=(40, 40, 44, 255))


vent = drawn("vent", grille)


def speaker(dr, s):
    dr.rectangle((0, 0, s, s), fill=(200, 196, 184, 255))
    for i in range(5):
        for j in range(5):
            x, y = s * (0.18 + i * 0.16), s * (0.18 + j * 0.16)
            dr.ellipse((x - s * 0.04, y - s * 0.04, x + s * 0.04, y + s * 0.04), fill=(40, 40, 40, 255))


spk = drawn("speaker", speaker)


def keys(dr, s):
    dr.rectangle((0, 0, s, s), fill=(60, 62, 66, 255))
    for i in range(3):
        for j in range(4):
            x, y = s * (0.12 + i * 0.28), s * (0.08 + j * 0.23)
            dr.rectangle((x, y, x + s * 0.2, y + s * 0.16), fill=(190, 192, 196, 255))


keypad = drawn("keypad", keys)


def clockface(dr, s):
    dr.ellipse((0, 0, s, s), fill=(244, 242, 232, 255), outline=(30, 30, 30, 255), width=int(s * 0.05))
    for k in range(12):
        a = k / 12 * 2 * np.pi
        dr.line((s / 2 + np.sin(a) * s * 0.36, s / 2 - np.cos(a) * s * 0.36, s / 2 + np.sin(a) * s * 0.42, s / 2 - np.cos(a) * s * 0.42), fill=(30, 30, 30, 255), width=int(s * 0.03))
    dr.line((s / 2, s / 2, s / 2 + s * 0.05, s / 2 - s * 0.25), fill=(20, 20, 20, 255), width=int(s * 0.05))         # stopped at 3:17
    dr.line((s / 2, s / 2, s / 2 + s * 0.3, s / 2 + s * 0.06), fill=(20, 20, 20, 255), width=int(s * 0.035))


clock = drawn("clock", clockface)


def dials(dr, s):
    dr.rectangle((0, 0, s, s), fill=(226, 224, 214, 255))
    for i in range(4):
        x = s * (0.14 + i * 0.24)
        dr.ellipse((x - s * 0.09, s * 0.3, x + s * 0.09, s * 0.48), fill=(250, 250, 246, 255), outline=(30, 30, 30, 255))
        dr.line((x, s * 0.39, x + s * 0.06 * (1 if i % 2 else -1), s * 0.33), fill=(180, 30, 30, 255), width=int(s * 0.02))
    dr.rectangle((s * 0.2, s * 0.62, s * 0.8, s * 0.74), fill=(30, 30, 30, 255))


meter = drawn("meter", dials)


def pull(dr, s):
    dr.rectangle((0, 0, s, s), fill=(196, 36, 30, 255))
    dr.rectangle((s * 0.2, s * 0.1, s * 0.8, s * 0.3), fill=(244, 240, 230, 255))
    dr.rectangle((s * 0.24, s * 0.14, s * 0.76, s * 0.26), fill=(196, 36, 30, 255))                                # a blank white panel, a red bar
    dr.rectangle((s * 0.3, s * 0.45, s * 0.7, s * 0.6), fill=(244, 240, 230, 255))


alarm = drawn("alarm", pull)


def callface(dr, s):
    dr.rectangle((0, 0, s, s), fill=(226, 186, 40, 255))
    dr.rectangle((s * 0.15, s * 0.1, s * 0.85, s * 0.35), fill=(30, 30, 30, 255))
    for i in range(3):
        dr.ellipse((s * (0.2 + i * 0.22), s * 0.55, s * (0.32 + i * 0.22), s * 0.67), fill=(30, 30, 30, 255))
    dr.rectangle((s * 0.3, s * 0.78, s * 0.7, s * 0.9), fill=(196, 36, 30, 255))


callbox = drawn("callbox", callface)


def breaker(dr, s):
    dr.rectangle((0, 0, s, s), fill=(70, 72, 78, 255))
    for j in range(5):
        for i in range(2):
            x, y = s * (0.12 + i * 0.42), s * (0.08 + j * 0.18)
            dr.rectangle((x, y, x + s * 0.34, y + s * 0.12), fill=(30, 30, 32, 255))
            dr.rectangle((x + s * (0.04 if (i + j) % 3 else 0.2), y + s * 0.03, x + s * (0.14 if (i + j) % 3 else 0.3), y + s * 0.09), fill=(220, 220, 214, 255))


breakers = drawn("breakers", breaker)
led_red = S.cell("led_red", lambda f, rng, p: fill((255, 40, 30), p))
led_green = S.cell("led_green", lambda f, rng, p: fill((60, 255, 90), p))
lamp = S.cell("lamp", lambda f, rng, p: fill((255, 248, 220), p))

# the read-out's glyphs: seven-segment, in amber
D = Sheet("l1_digits", grid=4, px=32)
SEG = {"a": (0.2, 0.08, 0.8, 0.16), "b": (0.72, 0.1, 0.8, 0.48), "c": (0.72, 0.52, 0.8, 0.9), "d": (0.2, 0.84, 0.8, 0.92),
       "e": (0.2, 0.52, 0.28, 0.9), "f": (0.2, 0.1, 0.28, 0.48), "g": (0.2, 0.46, 0.8, 0.54)}
GLYPH = {"0": "abcdef", "1": "bc", "2": "abged", "3": "abgcd", "4": "fgbc", "5": "afgcd", "6": "afgedc", "7": "abc", "8": "abcdefg", "9": "abcfgd"}


def glyph(ch):
    def d(f, rng, p):
        s = p * 4
        im = Image.new("RGBA", (s, s), (0, 0, 0, 0))
        dr = ImageDraw.Draw(im)
        if ch in GLYPH:
            for sg in GLYPH[ch]:
                x0, y0, x1, y1 = SEG[sg]
                dr.rectangle((x0 * s, y0 * s, x1 * s, y1 * s), fill=(255, 176, 60, 255))
        else:                                                                    # a degree sign and C or F
            dr.ellipse((s * 0.05, s * 0.08, s * 0.3, s * 0.33), outline=(255, 176, 60, 255), width=int(s * 0.06))
            dr.rectangle((s * 0.42, s * 0.1, s * 0.5, s * 0.9), fill=(255, 176, 60, 255))
            dr.rectangle((s * 0.42, s * 0.1, s * 0.92, s * 0.18), fill=(255, 176, 60, 255))
            if ch == "C":
                dr.rectangle((s * 0.42, s * 0.82, s * 0.92, s * 0.9), fill=(255, 176, 60, 255))
            else:
                dr.rectangle((s * 0.42, s * 0.46, s * 0.82, s * 0.54), fill=(255, 176, 60, 255))
        return np.asarray(im.resize((p, p), Image.LANCZOS), float)
    return d


G = {ch: D.cell(ch, glyph(ch)) for ch in "0123456789CF"}
S.save()
D.save()


def variants(name, m_of, props=None):
    """facing (and the extra property values in props) -> model."""
    v = {}
    combos = [{}] if not props else [dict(zip(props.keys(), vals)) for vals in __import__("itertools").product(*props.values())]
    for f, y in ROT.items():
        for cmb in combos:
            key = ",".join([f"facing={f}"] + [f"{k}={val}" for k, val in cmb.items()])
            d = {"model": m_of(cmb)}
            if y:
                d["y"] = y
            v[key] = d
    w(R + f"blockstates/{name}.json", {"variants": v})


def simple_item(name, m, title):
    w(R + f"models/item/{name}.json", {"parent": m, "display": scaled_display(1.6)})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    lang[f"block.backrooms.{name}"] = title


def one(name, title, els):
    m = model(name, S, els)
    variants(name, lambda cmb: m)
    simple_item(name, m, title)


# the thermostat: a beige case, a dark window; the digits are separate models (multipart), one per slot and value
case = model("l1_thermostat", S, [box((3, 4, 15), (13, 12, 16), beige), box((4, 8, 14.8), (12, 11, 15), screen),
                                  box((5, 5, 14.7), (6.5, 6.5, 15), greyd), box((9.5, 5, 14.7), (11, 6.5, 15), greyd)])
SLOTS = {"hundreds": (10.4, 12), "tens": (8.8, 10.4), "ones": (7.2, 8.8), "unit": (4.2, 7.2)}
parts = []
for f, y in ROT.items():
    rot = {"y": y} if y else {}
    parts.append({"when": {"facing": f}, "apply": {"model": case} | rot})
    for slot in ("hundreds", "tens", "ones"):
        for dgt in (range(1, 2) if slot == "hundreds" else range(10)):
            m = f"backrooms:block/l1_thermostat_{slot}_{dgt}"
            parts.append({"when": {"facing": f, slot: str(dgt)}, "apply": {"model": m} | rot})
    for unit, ch in (("false", "C"), ("true", "F")):
        parts.append({"when": {"facing": f, "fahrenheit": unit}, "apply": {"model": f"backrooms:block/l1_thermostat_unit_{ch.lower()}"} | rot})
for slot in ("hundreds", "tens", "ones"):
    for dgt in (range(1, 2) if slot == "hundreds" else range(10)):
        x0, x1 = SLOTS[slot]
        model(f"l1_thermostat_{slot}_{dgt}", D, [box((x0, 8.3, 14.6), (x1, 10.7, 14.7), {"north": G[str(dgt)]}, light=10, shade=False)])
for ch in "CF":
    x0, x1 = SLOTS["unit"]
    model(f"l1_thermostat_unit_{ch.lower()}", D, [box((x0, 8.3, 14.6), (x1, 10.7, 14.7), {"north": G[ch]}, light=10, shade=False)])
w(R + "blockstates/l1_thermostat.json", {"multipart": parts})
simple_item("l1_thermostat", case, "Thermostat")

# a light switch, up and down
for on in (True, False):
    model("l1_light_switch" + ("" if on else "_off"), S, [box((6, 4, 15.4), (10, 10, 16), plate),
                                                          box((7.3, 7 if on else 5.5, 14.6), (8.7, 8.5 if on else 7, 15.4), toggle, ("x", -22.5 if on else 22.5, [8, 7, 15.4]) and {"axis": "x", "angle": -22.5 if on else 22.5, "origin": [8, 7, 15.4]})])
variants("l1_light_switch", lambda cmb: "backrooms:block/l1_light_switch" + ("" if cmb["on"] == "true" else "_off"), {"on": ["true", "false"]})
simple_item("l1_light_switch", "backrooms:block/l1_light_switch", "Light Switch")
one("l1_push_button", "Emergency Button", [box((5, 5, 14.5), (11, 11, 16), yellow), box((6, 6, 13), (10, 10, 14.5), redb), box((6.5, 6.5, 12.6), (9.5, 9.5, 13), redd)])
for pulled in (False, True):
    model("l1_fire_alarm" + ("_pulled" if pulled else ""), S, [box((5, 4, 14), (11, 12, 16), {"north": alarm, "south": redb, "east": redb, "west": redb, "up": redb, "down": redb}),
                                                               box((6.5, 6 if pulled else 7, 13), (9.5, 7 if pulled else 8.5, 14), white)])
variants("l1_fire_alarm", lambda cmb: "backrooms:block/l1_fire_alarm" + ("_pulled" if cmb["pulled"] == "true" else ""), {"pulled": ["false", "true"]})
simple_item("l1_fire_alarm", "backrooms:block/l1_fire_alarm", "Fire Alarm Pull Station")
for opened in (False, True):
    els = [box((3, 2, 14), (13, 14, 16), {"north": breakers if opened else grey, "south": grey, "east": grey, "west": grey, "up": grey, "down": grey})]
    els.append(box((-6, 2, 13.5), (3, 14, 14), grey) if opened else box((3, 2, 13.5), (13, 14, 14), {"north": grey, "south": grey, "east": greyd, "west": greyd, "up": greyd, "down": greyd}))
    if not opened:
        els.append(box((11, 7, 13), (12, 9, 13.5), black))
    model("l1_breaker_box" + ("_open" if opened else ""), S, els)
variants("l1_breaker_box", lambda cmb: "backrooms:block/l1_breaker_box" + ("_open" if cmb["open"] == "true" else ""), {"open": ["false", "true"]})
simple_item("l1_breaker_box", "backrooms:block/l1_breaker_box", "Breaker Box")
one("l1_intercom", "Intercom", [box((4, 3, 15), (12, 13, 16), plate), box((5, 7, 14.8), (11, 12, 15), spk), box((7, 4, 14.4), (9, 6, 15), black), box((7.5, 4.5, 14.2), (8.5, 5.5, 14.4), led_green, light=8)])
one("l1_keypad", "Keypad", [box((5, 3, 15), (11, 13, 16), black), box((5.5, 3.5, 14.8), (10.5, 11, 15), keypad), box((7.5, 11.5, 14.7), (8.5, 12.5, 14.8), led_red, light=8)])
one("l1_clock", "Stopped Clock", [box((2, 2, 15), (14, 14, 16), {"north": clock, "south": black, "east": black, "west": black, "up": black, "down": black}), box((2, 2, 14.6), (14, 14, 14.7), {"north": glass})])
one("l1_wall_vent", "Wall Vent", [box((1, 3, 15.2), (15, 13, 16), {"north": vent, "south": grey, "east": grey, "west": grey, "up": grey, "down": grey})])
one("l1_valve", "Valve Wheel", [box((7, 7, 13), (9, 9, 16), redd), box((4, 4, 12.4), (12, 5, 13), redb), box((4, 11, 12.4), (12, 12, 13), redb), box((4, 5, 12.4), (5, 11, 13), redb),
                                box((11, 5, 12.4), (12, 11, 13), redb), box((7.5, 5, 12.5), (8.5, 11, 12.9), redb)])
one("l1_emergency_light", "Emergency Light", [box((3, 6, 14), (13, 11, 16), white), box((7.5, 8, 13.8), (8.5, 9, 14), led_red, light=6),
                                              box((1, 9, 11), (5, 12, 15), {"north": lamp, "south": greyd, "east": greyd, "west": greyd, "up": greyd, "down": greyd}),
                                              box((11, 9, 11), (15, 12, 15), {"north": lamp, "south": greyd, "east": greyd, "west": greyd, "up": greyd, "down": greyd})])
one("l1_meter", "Electricity Meter", [box((3, 2, 14.5), (13, 14, 16), grey), box((4, 5, 14.3), (12, 12, 14.5), meter), box((4, 5, 13.8), (12, 12, 14.3), {"north": glass})])
one("l1_extinguisher", "Fire Extinguisher", [box((6, 0, 11), (10, 11, 15), redb), box((7, 11, 12), (9, 13, 14), black), box((6.5, 13, 12.5), (10.5, 14, 13.5), black),
                                             box((10, 4, 12.5), (11, 12, 13.5), black), box((5.5, 6, 15), (10.5, 8, 16), grey)])
one("l1_call_box", "Emergency Call Box", [box((4, 2, 13), (12, 14, 16), {"north": callbox, "south": yellow, "east": yellow, "west": yellow, "up": yellow, "down": yellow}),
                                          box((5, 14, 13.5), (11, 15, 15.5), yellow)])
w(R + "lang/en_us.json", lang)
print("decor done")
