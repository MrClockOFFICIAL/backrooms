#!/usr/bin/env python3
"""The Smiler's textures (drawn at 4x: the model's laid out on 64 x 64): its body, a mass of shadow,
half see-through and smoky at the edges; and its face (drawn full bright by its eyes layer): two
glowing white eyes and a wide grin crowded with long, uneven teeth. And its spawn egg.

    python3 tools/make_smiler.py
"""
import json

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

R = "src/main/resources/assets/backrooms/"
K = 4
S = 64 * K
rng = np.random.default_rng(616)

# the body: near black, alpha mottled like smoke
n = rng.random((S // 8, S // 8))
n = np.asarray(Image.fromarray((n * 255).astype(np.uint8)).resize((S, S), Image.BICUBIC), float) / 255
body = np.zeros((S, S, 4))
body[..., :3] = 8 + 10 * n[..., None]
body[..., 3] = 18 + 60 * n                                            # barely there: a smudge of shadow
face = (slice(10 * K, 22 * K), slice(10 * K, 22 * K))                      # the head's front
body[face[0], face[1], 3] = 120
body[face[0], face[1], :3] = 6
Image.fromarray(body.astype(np.uint8)).save(R + "textures/entity/smiler.png")

# the face, full bright: eyes and the grin
im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
d = ImageDraw.Draw(im)
x0, y0, w = 10 * K, 10 * K, 12 * K
for ex in (0.27, 0.73):                                                     # the eyes
    cx, cy = x0 + w * ex, y0 + w * 0.3
    d.ellipse((cx - w * 0.15, cy - w * 0.13, cx + w * 0.15, cy + w * 0.13), fill=(255, 255, 252, 255))
# the grin: a wide crescent, filled with teeth
top = [(x0 + w * (0.03 + 0.94 * t), y0 + w * (0.52 + 0.12 * np.sin(np.pi * t))) for t in np.linspace(0, 1, 30)]
bot = [(x0 + w * (0.03 + 0.94 * t), y0 + w * (0.54 + 0.4 * np.sin(np.pi * t))) for t in np.linspace(0, 1, 30)]
d.polygon(top + bot[::-1], fill=(60, 8, 8, 255))
teeth = 13
for k in range(teeth):
    t0, t1 = k / teeth, (k + 1) / teeth
    tm = (t0 + t1) / 2
    xa, xb = x0 + w * (0.03 + 0.94 * t0), x0 + w * (0.03 + 0.94 * t1)
    yt = y0 + w * (0.52 + 0.12 * np.sin(np.pi * tm))
    yb = y0 + w * (0.54 + 0.4 * np.sin(np.pi * tm))
    mid = (yt + yb) / 2
    long_ = 0.55 + 0.35 * rng.random()
    d.polygon([(xa + 1, yt), (xb - 1, yt), ((xa + xb) / 2, yt + (yb - yt) * long_)], fill=(250, 248, 232, 255))   # upper teeth
    d.polygon([(xa + 1, yb), (xb - 1, yb), ((xa + xb) / 2, yb - (yb - yt) * (0.4 + 0.3 * rng.random()))], fill=(238, 234, 216, 255))
# a soft cold halo round the eyes and teeth only (not the whole face)
mask = np.asarray(im)[..., 3].astype(float)
blur = np.asarray(Image.fromarray(mask.astype(np.uint8)).filter(ImageFilter.GaussianBlur(6)), float)
halo = np.zeros((S, S, 4))
halo[..., 0], halo[..., 1], halo[..., 2] = 210, 228, 255
halo[..., 3] = np.clip(blur * 0.55, 0, 255)
out = Image.alpha_composite(Image.fromarray(halo.astype(np.uint8)), im)
out.save(R + "textures/entity/smiler_face.png")

# spawn egg: black, with a white grin
egg = np.array(Image.open(R + "textures/item/animation_spawn_egg.png").convert("RGBA")).astype(float)
m = egg[..., 3] > 0
lum = egg[..., :3].mean(axis=2) / 255
o = np.zeros_like(egg)
o[..., :3] = 14 + 30 * lum[..., None]
o[(lum > 0.75) & m, :3] = 250
o[..., 3] = egg[..., 3]
Image.fromarray(o.clip(0, 255).astype(np.uint8)).save(R + "textures/item/smiler_spawn_egg.png")
json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "backrooms:item/smiler_spawn_egg"}}, open(R + "models/item/smiler_spawn_egg.json", "w"), indent=1)
json.dump({"model": {"type": "minecraft:model", "model": "backrooms:item/smiler_spawn_egg"}}, open(R + "items/smiler_spawn_egg.json", "w"), indent=1)
L = R + "lang/en_us.json"
lang = json.load(open(L))
lang.update({"entity.backrooms.smiler": "Smiler", "item.backrooms.smiler_spawn_egg": "Smiler Spawn Egg"})
json.dump(lang, open(L, "w"), indent=1)
print("smiler done")
