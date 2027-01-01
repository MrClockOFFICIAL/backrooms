#!/usr/bin/env python3
"""The flashlight: a long, heavy metal one, scratched with use (off, and on with its lens glowing), and its three sounds:
the switch pushed on, let off, and a battery changed.

    python3 tools/make_flashlight.py
"""
import json
import math
import subprocess

import numpy as np

from modelkit import R, Sheet, box, fill, grain, grid, model, rot, soft_noise, w

S = Sheet("flashlight", grid=4, px=64)


def metal(col, scratches=26, wear=.5, lines=()):
    """Dark painted metal: brushed along its length, worn bright at the edges and in scratches. `lines`: grooves round it, as shares of its length."""
    def d(f, r, p):
        y, x = grid(p)
        a = fill(col, p)
        a[..., :3] += grain(r, 6, p) + (r.normal(0, 4, (p, 1)) * np.ones((1, p)))[..., None]
        a[..., :3] *= (.92 + .22 * soft_noise(r, p, 6))[..., None]
        for _ in range(scratches):
            px, py, t, n = r.uniform(0, p), r.uniform(0, p), r.normal(0, .5) + (math.pi / 2 if r.random() < .3 else 0), int(r.uniform(4, 22))
            b = r.uniform(14, 70)
            for k in range(n):
                qx, qy = int(px + math.cos(t) * k) % p, int(py + math.sin(t) * k) % p
                a[qy, qx, :3] += b * (1 - k / n)
        worn = (soft_noise(r, p, 5) > 1 - .3 * wear) & (r.random((p, p)) < .5)
        a[worn, :3] += 42
        for at in lines:
            k = int(at * p)
            a[:, k:k + 2, :3] *= .38
            a[:, k + 2:k + 3, :3] += 34
        return a
    return d


def knurl(f, r, p):
    """The grip: cut across both ways into little diamonds, shiny on top, grime between."""
    y, x = grid(p)
    a = fill((58, 60, 64), p)
    k = np.minimum((x + y) % 8, (x - y) % 8)
    a[..., :3] += np.where(k < 1.5, -36, np.where(k > 3.4, 26, 4))[..., None] + grain(r, 8, p)
    a[..., :3] *= (.86 + .26 * soft_noise(r, p, 6))[..., None]
    return a


def lens(on):
    def d(f, r, p):
        y, x = grid(p)
        q = np.hypot(x - p / 2 + .5, y - p / 2 + .5) / (p / 2)
        turn = np.arctan2(y - p / 2, x - p / 2)
        a = np.zeros((p, p, 4))
        if on:
            a[..., 0] = 255
            a[..., 1] = 252 - 26 * q
            a[..., 2] = 236 - 84 * q
            a[q < .34, :3] = (255, 255, 250)
        else:                                                    # a dimpled reflector behind glass, and the little bulb
            a[..., :3] = (108 + 60 * q + 26 * np.sin(turn * 14) * (q > .2) + 18 * np.sin(q * 30))[..., None] * np.array([.98, 1, 1.02])
            a[q < .2, :3] = (214, 206, 170)
            a[(np.abs(x - y * .8 - p * .1) < 3) & (q < .8), :3] += 60            # a streak on the glass
        a[..., 3] = 255
        a[q > .94, :3] = (40, 41, 44)
        return a
    return d


def rubber(f, r, p):
    a = fill((150, 34, 28), p)
    a[..., :3] += grain(r, 12, p)
    y, x = grid(p)
    a[np.hypot(x - p / 2, y - p / 2) > p * .42, :3] *= .55
    return a


body = S.cell("body", metal((50, 52, 57)))
ringed = S.cell("ringed", metal((50, 52, 57), 14, .6, (.12, .5, .86)))
head = S.cell("head", metal((56, 58, 64), 20, .9, (.2, .72)))
rim = S.cell("rim", metal((126, 129, 134), 30, 1))
grip = S.cell("grip", knurl)
end = S.cell("end", metal((44, 46, 50), 18, .7))
off, lit = S.cell("lens_off", lens(False)), S.cell("lens_on", lens(True))
button = S.cell("button", rubber)
S.save()

CX, CY = 8, 8


def round_(d, z0, z1, side, front, back, light=0):
    """An eight-sided rod: four flat boxes, two of them turned 45 degrees. Each a hair longer than the last so their ends don't fight."""
    h, a = d / 2, d / 2 * math.tan(math.pi / 8)
    out = []
    for i, (rx, ry, turn) in enumerate(((h, a, 0), (a, h, 0), (h, a, 45), (a, h, 45))):
        e = .004 * i
        faces = {"up": side, "down": side, "east": side, "west": side, "south": front, "north": back}
        out.append(box((CX - rx, CY - ry, z0 - e), (CX + rx, CY + ry, z1 + e), faces, rot=rot("z", turn, [CX, CY, 8]) if turn else None, light=light))
    return out


def face(cell, d, z, light=0):
    """The round glass: one flat square, cut to eight sides by three narrower ones, each showing its own part of the picture."""
    u0, v0, u1, v1 = cell
    h, a = d / 2, d / 2 * math.tan(math.pi / 8)
    m = (h + a) / 2
    out = []
    for i, (rx, ry) in enumerate(((h, a), (a, h), (m, m))):
        us, vs = (u1 - u0) / 2, (v1 - v0) / 2
        uc, vc = (u0 + u1) / 2, (v0 + v1) / 2
        uv = [uc - us * rx / h, vc - vs * ry / h, uc + us * rx / h, vc + vs * ry / h]
        out.append(box((CX - rx, CY - ry, z + .003 * i), (CX + rx, CY + ry, z + .02 + .003 * i), {"south": uv}, light=light, shade=not light))
    return out


def flashlight(on):
    glass = lit if on else off
    e = round_(2.5, -3, -2.2, end, end, end)                      # the tail cap, and the ring you hang it by
    e += [box((7.5, 8.6, -3.9), (8.5, 9, -3), rim), box((7.5, 7, -3.9), (8.5, 7.4, -3), rim), box((7.5, 7, -4.2), (8.5, 9, -3.9), rim)]
    e += round_(2.9, -2.2, -.9, ringed, end, end)
    e += round_(2.5, -.9, 7.6, grip, end, end)
    e += round_(2.7, 7.6, 12.2, ringed, end, end)
    e += [box((7.35, 9.2, 8.9), (8.65, 9.55, 10.9), rim), box((7.55, 9.5, 9.15), (8.45, 9.82 if on else 9.95, 10.65), button)]
    e += round_(3.3, 12.2, 13.1, head, head, head)                # the neck, widening to the head
    e += round_(4.1, 13.1, 14.2, head, head, head)
    e += round_(4.9, 14.2, 17.2, head, head, head)
    e += round_(5.2, 17.2, 17.9, rim, rim, rim)
    e += face(glass, 4.5, 17.93, 15 if on else 0)
    return e


fp = {"rotation": [4, 184, 0], "translation": [1.2, 2.4, 1.5], "scale": [.8, .8, .8]}
tp = {"rotation": [0, 0, 0], "translation": [0, 1.2, 3], "scale": [.62, .62, .62]}
disp = {
    "gui": {"rotation": [28, -130, 0], "translation": [.2, .2, 0], "scale": [.82, .82, .82]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [.5, .5, .5]},
    "fixed": {"rotation": [0, 90, 0], "translation": [0, 0, 0], "scale": [.8, .8, .8]},
    "thirdperson_righthand": tp, "thirdperson_lefthand": tp, "firstperson_righthand": fp, "firstperson_lefthand": fp,
}
model("flashlight", S, flashlight(False), display=disp, kind="item")
model("flashlight_on", S, flashlight(True), display=disp, kind="item")
w(R + "items/flashlight.json", {"model": {"type": "minecraft:condition", "property": "minecraft:custom_model_data", "index": 0,
                                          "on_true": {"type": "minecraft:model", "model": "backrooms:item/flashlight_on"},
                                          "on_false": {"type": "minecraft:model", "model": "backrooms:item/flashlight"}}})

# ----------------------------------------------------------------------------- sounds
SR = 44100


def knock(r, out, at, loud, tones, long, hiss=.4):
    """Something small and metal, struck: a few ringing tones over a tick of noise."""
    n = int(SR * long * 6)
    t = np.arange(n) / SR
    s = sum(a * np.sin(2 * math.pi * f * t + r.uniform(0, 6)) * np.exp(-t / (long * k)) for f, a, k in tones)
    s += hiss * r.normal(0, 1, n) * np.exp(-t / .0016)
    i = int(at * SR)
    m = min(n, len(out) - i)
    out[i:i + m] += loud * s[:m]


def save(name, s, peak):
    s = s / np.abs(s).max() * peak
    s[-200:] *= np.linspace(1, 0, 200)
    d = R + "sounds/item/" + name + ".ogg"
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "s16le", "-ar", str(SR), "-ac", "1", "-i", "-", "-c:a", "libvorbis", "-q:a", "5", "-map_metadata", "-1",
                    "-fflags", "+bitexact", "-flags:a", "+bitexact", d], input=(s * 32767).astype("<i2").tobytes(), check=True)


r = np.random.default_rng(11)
TUBE = [(640, .5, 1.6), (1480, .34, 1), (2350, .3, .7), (4100, .2, .4)]
on = np.zeros(int(SR * .28)); knock(r, on, .004, .45, TUBE, .010); knock(r, on, .052, 1, [(f * .92, a, k) for f, a, k in TUBE], .015, .7)
of = np.zeros(int(SR * .24)); knock(r, of, .004, .9, [(f * 1.1, a, k) for f, a, k in TUBE], .011, .6); knock(r, of, .040, .35, TUBE, .008)
ba = np.zeros(int(SR * 1.5))
for k in range(9): knock(r, ba, .02 + k * .043 + r.uniform(0, .01), .12 + .02 * k, [(2900 + 90 * k, .4, .5), (5200, .3, .3)], .006, .8)      # the cap unscrewed
knock(r, ba, .55, .5, [(310, .7, 2), (900, .4, 1), (1900, .2, .6)], .022, .3)                                                                       # the old one slides out
knock(r, ba, .84, .9, [(260, .8, 2), (780, .5, 1.2), (1650, .3, .8)], .026, .5)                                                                      # the new one drops in
for k in range(7): knock(r, ba, 1.0 + k * .045 + r.uniform(0, .01), .13, [(3100 - 60 * k, .4, .5), (5400, .3, .3)], .006, .8)
knock(r, ba, 1.34, .4, TUBE, .012)
save("flashlight_on", on, .6); save("flashlight_off", of, .55); save("flashlight_battery", ba, .6)
f = R + "sounds.json"
j = json.load(open(f))
for n in ("on", "off", "battery"): j[f"item.backrooms.flashlight.{n}"] = {"subtitle": f"subtitles.backrooms.flashlight.{n}", "sounds": [{"name": f"backrooms:item/flashlight_{n}", "volume": .7}]}
json.dump(j, open(f, "w"), indent=1, ensure_ascii=False)
lang = json.load(open(R + "lang/en_us.json"))
lang["item.backrooms.flashlight"] = "Flashlight"
lang.update({"subtitles.backrooms.flashlight.on": "Flashlight clicks on", "subtitles.backrooms.flashlight.off": "Flashlight clicks off", "subtitles.backrooms.flashlight.battery": "A battery is changed"})
w(R + "lang/en_us.json", lang)
print("flashlight done")
