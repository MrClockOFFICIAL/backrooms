#!/usr/bin/env python3
"""Three more ceiling light looks for the Level 0 update (the `style` of the Level 0 light and flickering light
blocks; style 0 is the old panel): 1 a square four-tube panel, 2 a round downlight, 3 a long slit light.
Drawn over the ceiling tile, lit and off. Writes the textures, models and both blockstates.

    PYTHONPATH=tools python3 tools/make_level0_lights.py
"""
import json

import numpy as np
from PIL import Image

R = "src/main/resources/assets/backrooms/"
T = R + "textures/block/"
N = 512
tile = np.asarray(Image.open(T + "level0_ceiling_tile.png").convert("RGB"), float)
yy, xx = np.mgrid[0:N, 0:N]
LIT, OFF = np.array([250, 252, 244]), np.array([150, 152, 148])


def draw(style, on):
    img = tile.copy()
    glow = LIT if on else OFF
    if style == 1:                                         # four tubes in a square panel with a frame
        m = (xx > 40) & (xx < N - 40) & (yy > 40) & (yy < N - 40)
        img[m] = img[m] * 0.35 + np.array([214, 214, 208]) * 0.65
        for cx in (110, 200, 312, 402):
            t = (np.abs(xx - cx) < 14) & (yy > 56) & (yy < N - 56)
            img[t] = glow * (0.88 + 0.12 * np.cos((xx[t] - cx) / 14 * 1.4))[..., None]
        for e in ((36, N - 40), ):
            img[(xx > 36) & (xx < 42) & (yy > 36) & (yy < N - 36)] *= 0.6
            img[(xx > N - 42) & (xx < N - 36) & (yy > 36) & (yy < N - 36)] *= 0.6
            img[(yy > 36) & (yy < 42) & (xx > 36) & (xx < N - 36)] *= 0.6
            img[(yy > N - 42) & (yy < N - 36) & (xx > 36) & (xx < N - 36)] *= 0.6
    elif style == 2:                                       # a round downlight in a ring
        r = np.hypot(xx - N / 2, yy - N / 2)
        img[r < 176] = img[r < 176] * 0.4 + np.array([196, 196, 190]) * 0.6
        img[(r > 168) & (r < 180)] *= 0.55
        disc = r < 150
        img[disc] = glow * (1 - 0.1 * (r[disc] / 150) ** 2)[..., None]
    else:                                                  # a long slit, bright on a dark housing
        m = (np.abs(yy - N / 2) < 44) & (xx > 24) & (xx < N - 24)
        img[m] = np.array([90, 90, 88])
        s = (np.abs(yy - N / 2) < 18) & (xx > 40) & (xx < N - 40)
        img[s] = glow
    Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGB").save(T + f"level0_light_s{style}{'' if on else '_off'}.png", optimize=True)


def model(tex):
    base = json.load(open(R + "models/block/level0_light.json"))
    s = json.dumps(base).replace("backrooms:block/level0_light", "backrooms:block/" + tex)
    return json.loads(s)


if __name__ == "__main__":
    states = {}
    for style in (1, 2, 3):
        for on in (True, False):
            draw(style, on)
            name = f"level0_light_s{style}" + ("" if on else "_off")
            json.dump(model(name), open(R + f"models/block/{name}.json", "w"), indent=2)
    for blk in ("level0_light", "level0_flickering_light"):
        v = {}
        for style in range(4):
            for lit in ("true", "false"):
                for off in ("false", "true"):
                    m = "level0_light" if style == 0 else f"level0_light_s{style}"
                    v[f"lit={lit},switched_off={off},style={style}"] = {"model": "backrooms:block/" + m + ("" if lit == "true" else "_off")}
        json.dump({"variants": v}, open(R + f"blockstates/{blk}.json", "w"), indent=2)
