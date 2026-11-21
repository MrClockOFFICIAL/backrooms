#!/usr/bin/env python3
"""3D models for the wall fixtures (outlet, light switch, thermostat, and the poolrooms'
thermostat and jet button), plus the poolrooms fixtures' textures and the pool drain.

Every model is drawn facing north, fixed to the wall on its south side; the blockstates
turn it. The front of each raised part uses the matching region of its texture, so the
receptacles, the switch slot, the screen and the buttons stand out from their plates.

    python3 tools/make_fixtures.py
"""
import json

import numpy as np
from PIL import Image, ImageDraw

from make_texture import periodic_noise

R = "src/main/resources/assets/backrooms/"
B = R + "textures/block/"
D = "src/main/resources/data/minecraft/tags/block/"
rng = np.random.default_rng(4242)


def save(name, im):
    im.save(B + name + ".png", optimize=True)
    print("wrote", B + name + ".png")


# ------------------------------------------------------------------ pool thermostat: white and teal, blue screen
W, H = 500, 400
im = Image.new("RGB", (W, H), (236, 240, 238))
d = ImageDraw.Draw(im)
d.rounded_rectangle([0, 0, W - 1, H - 1], radius=40, fill=(240, 244, 242), outline=(60, 150, 150), width=12)
d.rounded_rectangle([60, 70, W - 60, 230], radius=14, fill=(40, 70, 80), outline=(70, 140, 140), width=6)
d.rectangle([80, 90, W - 80, 210], fill=(120, 190, 220))
ink = (20, 50, 80)
seg = lambda x, y, w, h: d.rectangle([x, y, x + w, y + h], fill=ink)
x0 = 160                                     # "8"
seg(x0, 105, 60, 12); seg(x0, 145, 60, 12); seg(x0, 183, 60, 12); seg(x0, 105, 12, 90); seg(x0 + 48, 105, 12, 90)
x1 = 250                                     # "2"
seg(x1, 105, 60, 12); seg(x1 + 48, 105, 12, 45); seg(x1, 145, 60, 12); seg(x1, 145, 12, 45); seg(x1, 183, 60, 12)
d.ellipse([330, 105, 350, 125], outline=ink, width=5)
for k in range(3):                           # little waves: it's for the water
    d.arc([100 + k * 22, 180, 122 + k * 22, 200], 180, 360, fill=ink, width=3)
for bx in (150, 250, 350):
    d.rounded_rectangle([bx - 35, 270, bx + 35, 320], radius=10, fill=(60, 150, 150), outline=(40, 110, 110), width=4)
a = np.asarray(im, float) * (1 + periodic_noise(rng, (H, W), 3) * 0.015)[..., None]
save("pool_thermostat", Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGB").resize((256, 256), Image.LANCZOS))

# ------------------------------------------------------------------ pool button: brushed steel plate, red cap
n = 128
yy, xx = np.mgrid[0:n, 0:n]
brushed = 186 + np.repeat(periodic_noise(rng, (n, 1), 0.4) * 10, n, axis=1) + periodic_noise(rng, (n, n), 1) * 3
plate = np.stack([brushed, brushed * 1.01, brushed * 1.03], -1)
ring = np.abs(np.hypot(xx - n / 2, yy - n / 2) - n * 0.36) < n * 0.03
plate[ring] *= 0.7
edge = np.minimum(np.minimum(xx, yy), np.minimum(n - 1 - xx, n - 1 - yy)) < 4
plate[edge] *= 0.82
for cx, cy in ((10, 10), (n - 11, 10), (10, n - 11), (n - 11, n - 11)):     # screws
    plate[np.hypot(xx - cx, yy - cy) < 4] = (120, 122, 126)
save("pool_button", Image.fromarray(np.clip(plate, 0, 255).astype(np.uint8), "RGB"))
cap = np.stack([200 - np.hypot(xx - 50, yy - 45) * 0.8, 40 + 0 * xx, 36 + 0 * xx], -1)
save("pool_button_cap", Image.fromarray(np.clip(cap, 0, 255).astype(np.uint8), "RGB"))

# ------------------------------------------------------------------ pool drain: tile with a round slotted grate
tile = np.asarray(Image.open(B + "pool_tile.png").convert("RGB"), float).copy()
n = tile.shape[0]
yy, xx = np.mgrid[0:n, 0:n]
r = np.hypot(xx - n / 2, yy - n / 2)
grate = r < n * 0.36
tile[grate] = (176, 180, 182)
tile[(r > n * 0.34) & (r < n * 0.36)] = (120, 124, 126)
slots = grate & (r < n * 0.31) & (((xx // (n // 26)) % 2) == 0)
tile[slots] = (24, 30, 34)
save("pool_drain", Image.fromarray(np.clip(tile, 0, 255).astype(np.uint8), "RGB"))


# ------------------------------------------------------------------ models
def box(fr, to, tex, front, back_cull=False, rot=None):
    """A box whose north face shows `front` (a uv rect) of `tex`; its sides use a sliver of it."""
    u0, v0, u1, v1 = front
    e = {"from": fr, "to": to, "faces": {
        "north": {"uv": front, "texture": tex},
        "east": {"uv": [u0, v0, min(16, u0 + 0.5), v1], "texture": tex},
        "west": {"uv": [max(0, u1 - 0.5), v0, u1, v1], "texture": tex},
        "up": {"uv": [u0, v0, u1, min(16, v0 + 0.5)], "texture": tex},
        "down": {"uv": [u0, max(0, v1 - 0.5), u1, v1], "texture": tex},
        "south": dict({"uv": front, "texture": tex}, **({"cullface": "south"} if back_cull else {}))}}
    if rot:
        e["rotation"] = rot
    return e


FULL = [0, 0, 16, 16]
GUI = {"gui": {"rotation": [0, 180, 0], "translation": [0, -2, 0], "scale": [1.6, 1.6, 1.6]},
       "fixed": {"rotation": [0, 180, 0], "scale": [1.2, 1.2, 1.2]}, "ground": {"scale": [0.6, 0.6, 0.6]},
       "firstperson_righthand": {"rotation": [0, 135, 0], "scale": [0.6, 0.6, 0.6]},
       "thirdperson_righthand": {"rotation": [75, 180, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]}}


def w(path, obj):
    with open(path, "w") as fh:
        fh.write(json.dumps(obj, indent=1) + "\n")


def mdl(name, textures, elements, display=True):
    m = {"textures": textures, "elements": elements}
    if display:
        m["display"] = GUI
    w(R + f"models/block/{name}.json", m)


# outlet: plate 3x5 (x 6.5-9.5, y 3.5-8.5); receptacles stand 0.3 proud; a screw between them
mdl("wall_outlet", {"t": "backrooms:block/wall_outlet", "particle": "backrooms:block/wall_outlet"}, [
    box([6.5, 3.5, 15.4], [9.5, 8.5, 16], "#t", FULL, back_cull=True),
    box([7.1, 6.35, 15.1], [8.9, 7.85, 15.4], "#t", [3.2, 2.08, 12.8, 6.88]),
    box([7.1, 4.15, 15.1], [8.9, 5.65, 15.4], "#t", [3.2, 9.12, 12.8, 13.92]),
    box([7.85, 5.85, 15.25], [8.15, 6.15, 15.4], "#t", [7.2, 7.5, 8.8, 8.5])])

# light switch: plate 2.5x4, a recessed slot, the toggle tilting up (on) or down (off), two screws
for on in (True, False):
    toggle = box([7.8, 4.6, 14.6], [8.2, 5.4, 15.35], "#toggle", FULL,
                 rot={"angle": -22.5 if on else 22.5, "axis": "x", "origin": [8, 5, 15.35]})
    mdl("light_switch" if on else "light_switch_off",
        {"t": "backrooms:block/light_switch", "toggle": "backrooms:block/light_switch_toggle", "particle": "backrooms:block/light_switch"}, [
            box([6.75, 3, 15.5], [9.25, 7, 16], "#t", FULL, back_cull=True),
            box([7.66, 4.3, 15.38], [8.34, 5.7, 15.5], "#t", [5.82, 5.2, 10.18, 10.8]),
            toggle,
            box([7.88, 6.4, 15.42], [8.12, 6.64, 15.5], "#t", [7.0, 1.0, 9.0, 2.9]),
            box([7.88, 3.36, 15.42], [8.12, 3.6, 15.5], "#t", [7.0, 13.1, 9.0, 15.0])], display=on)


# thermostats: back plate, raised body, a bezel standing proud with the screen set into it, three buttons
def thermostat(name, tex, display=True):
    mdl(name, {"t": f"backrooms:block/{tex}", "particle": f"backrooms:block/{tex}"}, [
        box([5.3, 5.8, 15.6], [10.7, 10.2, 16], "#t", FULL, back_cull=True),
        box([5.5, 6.0, 14.9], [10.5, 10.0, 15.6], "#t", FULL),
        box([6.1, 7.7, 14.75], [9.9, 9.3, 14.9], "#t", [1.92, 2.8, 14.08, 9.2]),
        box([6.3, 7.9, 14.85], [9.7, 9.1, 14.9], "#t", [2.56, 3.6, 13.44, 8.4]),
        box([8.65, 6.8, 14.7], [9.35, 7.3, 14.9], "#t", [3.68, 10.8, 5.92, 12.8]),
        box([7.4, 6.8, 14.7], [8.1, 7.3, 14.9], "#t", [7.68, 10.8, 9.92, 12.8]),
        box([6.15, 6.8, 14.7], [6.85, 7.3, 14.9], "#t", [11.68, 10.8, 13.92, 12.8])], display)


thermostat("thermostat", "thermostat")
thermostat("thermostat_momo", "thermostat_momo", display=False)
thermostat("pool_thermostat", "pool_thermostat")

# pool button: a steel plate 3x3 and a round red cap that presses in
for pressed in (False, True):
    z = 15.3 if pressed else 14.9
    mdl("pool_button_pressed" if pressed else "pool_button",
        {"plate": "backrooms:block/pool_button", "cap": "backrooms:block/pool_button_cap", "particle": "backrooms:block/pool_button"}, [
            box([6.5, 4, 15.5], [9.5, 7, 16], "#plate", FULL, back_cull=True),
            box([7.3, 4.8, z], [8.7, 6.2, 15.5], "#cap", FULL),
            box([7.6, 4.5, z], [8.4, 6.5, 15.5], "#cap", FULL),
            box([7.0, 5.1, z], [9.0, 5.9, 15.5], "#cap", FULL)], display=not pressed)
w(R + "models/block/pool_drain.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "backrooms:block/pool_drain"}})

# ------------------------------------------------------------------ blockstates, items, names, tags
ROT = (("north", 0), ("east", 90), ("south", 180), ("west", 270))


def variants(props, model_for):
    out = {}
    keys = [k for k, _ in props]

    def rec(i, cur):
        if i == len(props):
            m, y = model_for(dict(cur))
            out[",".join(f"{k}={cur[k]}" for k in keys)] = dict({"model": m}, **({"y": y} if y else {}))
            return
        k, vals = props[i]
        for v in vals:
            cur[k] = v
            rec(i + 1, cur)

    rec(0, {})
    return {"variants": out}


yrot = dict(ROT)
w(R + "blockstates/light_switch.json", variants([("facing", [f for f, _ in ROT]), ("powered", ["true", "false"]), ("wired", ["true", "false"])],
    lambda c: ("backrooms:block/light_switch" + ("" if c["powered"] == "true" else "_off"), yrot[c["facing"]])))
w(R + "blockstates/pool_thermostat.json", variants([("facing", [f for f, _ in ROT])], lambda c: ("backrooms:block/pool_thermostat", yrot[c["facing"]])))
w(R + "blockstates/pool_button.json", variants([("facing", [f for f, _ in ROT]), ("powered", ["false", "true"])],
    lambda c: ("backrooms:block/pool_button" + ("_pressed" if c["powered"] == "true" else ""), yrot[c["facing"]])))
w(R + "blockstates/pool_drain.json", {"variants": {"": {"model": "backrooms:block/pool_drain"}}})
for b in ("pool_thermostat", "pool_button", "pool_drain"):
    w(R + f"items/{b}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/{b}"}})
lang = json.load(open(R + "lang/en_us.json"))
lang.update({"block.backrooms.pool_thermostat": "Pool Thermostat", "block.backrooms.pool_button": "Pool Jet Button",
             "block.backrooms.pool_drain": "Pool Drain"})
w(R + "lang/en_us.json", lang)
for t in ("wither_immune.json", "dragon_immune.json"):
    dd = json.load(open(D + t))
    for b in ("pool_thermostat", "pool_button", "pool_drain"):
        if "backrooms:" + b not in dd["values"]:
            dd["values"].append("backrooms:" + b)
    w(D + t, dd)
