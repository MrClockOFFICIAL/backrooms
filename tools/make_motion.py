#!/usr/bin/env python3
"""Motion (Level 94), remodelled: the extra pieces for its endless mown hills and winding roads.

Grass slabs (so the round hills step smoothly), a worn dirt path up to the houses, white kerbs and a
yellow centre line for the roads, a steel guardrail, two road signs (a yellow "NO OUTLET" diamond and
a round curve-ahead sign), the big welcome billboard by the arrival plaza (made-up words), and the
castle's colourful insides: checkered tiles, candy-striped pillars, and a star set into the floor.
Same felt-and-card look as the rest of Motion.

    python3 tools/make_motion.py
"""
import json

import numpy as np
from PIL import Image, ImageDraw, ImageFont

from modelkit import R, ROT, Sheet, box, fill, grain, grid, model, scaled_display, soft_noise, solid, w

P = 32
BT = R + "textures/block/"
lang = json.load(open(R + "lang/en_us.json"))


def crafted(a, rng, amt=0.22, p=P):
    n = soft_noise(rng, p, 3)
    fib = rng.random((p, p))
    a[..., :3] *= (1 + amt * (n[..., None] - 0.5) + amt * 0.7 * (fib[..., None] - 0.5))
    return a


def save_tex(name, arr):
    Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8)).save(BT + name + ".png")


def tex(name, draw, seed):
    save_tex(name, draw(np.random.default_rng(seed)))


def simple(name, title, blockstate=None):
    w(R + f"blockstates/{name}.json", blockstate or {"variants": {"": {"model": f"backrooms:block/{name}"}}})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/{name}"}})
    lang[f"block.backrooms.{name}"] = title


def cube_all(name, title, texture):
    w(R + f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{texture}"}})
    simple(name, title)


# ----------------------------------------------------------------------------- grass slabs (the hills' smooth steps)

for name, top, side, title in (("l94_grass_slab", "l94_grass_top", "l94_grass_side", "Mown Grass Slab"),
                               ("l94_grass_dark_slab", "l94_grass_dark_top", "l94_grass_dark_side", "Mown Grass Slab (Dark Stripe)")):
    t = {"top": f"backrooms:block/{top}", "side": f"backrooms:block/{side}", "bottom": "backrooms:block/l94_dirt"}
    w(R + f"models/block/{name}.json", {"parent": "minecraft:block/slab", "textures": t})
    w(R + f"models/block/{name}_top.json", {"parent": "minecraft:block/slab_top", "textures": t})
    full = name.replace("_slab", "")
    simple(name, title, {"variants": {"type=bottom": {"model": f"backrooms:block/{name}"},
                                      "type=top": {"model": f"backrooms:block/{name}_top"},
                                      "type=double": {"model": f"backrooms:block/{full}"}}})


# ----------------------------------------------------------------------------- the path, the kerb, the centre line

def path_tex(rng):
    a = fill((176, 146, 102), P)                                    # trodden tan earth
    a[..., :3] += grain(rng, 24, P)
    pebbles = rng.random((P, P)) > 0.93
    a[pebbles, :3] *= 0.8
    return crafted(a, rng, 0.3)


tex("l94_path", path_tex, 41)
cube_all("l94_path", "Hill Path", "l94_path")


def curb_tex(rng):
    a = fill((232, 230, 222), P)                                    # white-painted kerb
    a[..., :3] += grain(rng, 10, P)
    y, x = grid(P)
    a[(y % 16) == 0, :3] *= 0.82                                    # joints
    return crafted(a, rng, 0.14)


tex("l94_curb", curb_tex, 42)
cube_all("l94_curb", "Kerb", "l94_curb")


def line_tex(rng):
    a = fill((222, 172, 40), P)                                     # yellow road paint, worn through in places
    a[..., :3] += grain(rng, 16, P)
    worn = soft_noise(rng, P, 4) > 0.72
    a[worn, :3] = (70, 70, 72)
    return crafted(a, rng, 0.16)


tex("l94_road_line", line_tex, 43)
cube_all("l94_road_line", "Road Line", "l94_road_line")


# ----------------------------------------------------------------------------- the castle's colourful insides

def tile_tex(c1, c2):
    def d(rng):
        y, x = grid(P)
        a = fill(c1, P)
        a[((x // 8) + (y // 8)) % 2 == 1, :3] = c2
        a[..., :3] += grain(rng, 10, P)
        a[(x % 8 == 0) | (y % 8 == 0), :3] *= 0.85                  # grout
        return crafted(a, rng, 0.12)
    return d


tex("l94_tile_blue", tile_tex((44, 86, 168), (236, 236, 228)), 44)
tex("l94_tile_yellow", tile_tex((236, 196, 52), (30, 30, 34)), 45)
cube_all("l94_tile_blue", "Checkered Tile (Blue)", "l94_tile_blue")
cube_all("l94_tile_yellow", "Checkered Tile (Yellow)", "l94_tile_yellow")


def candy_side(rng):
    y, x = grid(P)
    a = fill((206, 40, 44), P)                                       # red and yellow bands, round a pillar
    a[((y + x // 4) // 6) % 2 == 1, :3] = (240, 200, 60)
    a[..., :3] += grain(rng, 10, P)
    return crafted(a, rng, 0.14)


def candy_top(rng):
    y, x = grid(P)
    a = fill((206, 40, 44), P)
    r = np.hypot(x - P / 2, y - P / 2)
    a[(r // 4) % 2 == 1, :3] = (240, 200, 60)
    return crafted(a, rng, 0.14)


tex("l94_candy_pillar", candy_side, 46)
tex("l94_candy_pillar_top", candy_top, 47)
w(R + "models/block/l94_candy_pillar.json", {"parent": "minecraft:block/cube_column", "textures": {
    "end": "backrooms:block/l94_candy_pillar_top", "side": "backrooms:block/l94_candy_pillar"}})
simple("l94_candy_pillar", "Candy-Striped Pillar")


def star_tex(rng):
    S = 128
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    c = S / 2
    pts = []
    for k in range(10):
        a = -np.pi / 2 + k * np.pi / 5
        rr = S * 0.47 if k % 2 == 0 else S * 0.2
        pts.append((c + rr * np.cos(a), c + rr * np.sin(a)))
    d.polygon(pts, fill=(240, 196, 48, 255), outline=(196, 40, 40, 255), width=6)
    a = np.asarray(img.resize((64, 64), Image.LANCZOS), float)
    n = rng.random((64, 64))
    a[..., :3] *= (0.92 + 0.12 * n[..., None])
    return a


Image.fromarray(np.clip(star_tex(np.random.default_rng(48)), 0, 255).astype(np.uint8)).save(BT + "l94_star.png")
star_model = {"parent": "minecraft:block/block", "textures": {"star": "backrooms:block/l94_star", "particle": "backrooms:block/l94_star"},
              "elements": [{"from": [0, 0.05, 0], "to": [16, 0.55, 16],
                            "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#star"}, "down": {"uv": [0, 0, 16, 16], "texture": "#star"}}}]}
w(R + "models/block/l94_star_rug.json", star_model)
v = {}
for f, y in ROT.items():
    d = {"model": "backrooms:block/l94_star_rug"}
    if y:
        d["y"] = y
    v[f"facing={f}"] = d
w(R + "blockstates/l94_star_rug.json", {"variants": v})
w(R + "models/item/l94_star_rug.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "backrooms:block/l94_star"}})
w(R + "items/l94_star_rug.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/l94_star_rug"}})
lang["block.backrooms.l94_star_rug"] = "Star Inlay"


# ----------------------------------------------------------------------------- road signs and the guardrail (one sheet)

T = Sheet("l94_motion", grid=4, px=32)


def c(key, col, **kw):
    return T.cell(key, solid(col, kw.get("amt", 14), kw.get("edge", 0.15), felt=kw.get("felt", 0.2)))


steel = c("steel", (176, 180, 184), amt=18, edge=0.2, felt=0.1)
grey = c("grey", (128, 130, 134))
yellow = c("yellow", (232, 196, 48))
white = c("white", (238, 238, 232))
post_wood = c("post_wood", (120, 92, 62), felt=0.3)

FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"


def no_outlet(f, rng, p):
    S = p * 8
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    m = S / 2
    d.polygon([(m, 2), (S - 2, m), (m, S - 2), (2, m)], fill=(232, 196, 48, 255), outline=(24, 24, 24, 255), width=10)
    fnt = ImageFont.truetype(FONT, int(S * 0.15))
    for txt, yy in (("NO", m - S * 0.12), ("OUTLET", m + S * 0.06)):
        tw = d.textlength(txt, font=fnt)
        d.text((m - tw / 2, yy - S * 0.07), txt, font=fnt, fill=(20, 20, 20, 255))
    a = np.asarray(img.resize((p, p), Image.LANCZOS), float)
    return a


def curve(f, rng, p):
    S = p * 8
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse([3, 3, S - 3, S - 3], fill=(196, 34, 34, 255))
    d.ellipse([S * 0.12, S * 0.12, S * 0.88, S * 0.88], fill=(240, 240, 234, 255))
    lw = int(S * 0.08)
    # an arrow up that bends off to the right
    d.line([(S * 0.42, S * 0.78), (S * 0.42, S * 0.5)], fill=(20, 20, 20, 255), width=lw)
    d.arc([S * 0.42 - S * 0.0, S * 0.3, S * 0.42 + S * 0.36, S * 0.7], 180, 270, fill=(20, 20, 20, 255), width=lw)
    d.line([(S * 0.6, S * 0.3), (S * 0.62, S * 0.3)], fill=(20, 20, 20, 255), width=lw)
    d.polygon([(S * 0.6, S * 0.18), (S * 0.78, S * 0.3), (S * 0.6, S * 0.42)], fill=(20, 20, 20, 255))
    a = np.asarray(img.resize((p, p), Image.LANCZOS), float)
    return a


def grain3(rng, amt, p):
    g = grain(rng, amt, p)
    return g if g.ndim == 3 else g[..., None]


no_outlet_c = T.cell("no_outlet", no_outlet)
curve_c = T.cell("curve", curve)
T.save()


def facing_block(name, title, els, disp=0.6):
    m = model(name, T, els)
    v = {}
    for f, y in ROT.items():
        d = {"model": m}
        if y:
            d["y"] = y
        v[f"facing={f}"] = d
    w(R + f"blockstates/{name}.json", {"variants": v})
    w(R + f"models/item/{name}.json", {"parent": m, "display": scaled_display(disp)})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    lang[f"block.backrooms.{name}"] = title


facing_block("l94_no_outlet_sign", "No Outlet Sign", [
    box((7.4, 0, 7.6), (8.6, 22, 8.8), grey),
    box((1, 18, 7.4), (15, 32, 7.6), {"north": no_outlet_c, "south": grey, "east": grey, "west": grey, "up": grey, "down": grey})])
facing_block("l94_curve_sign", "Curve Ahead Sign", [
    box((7.4, 0, 7.6), (8.6, 22, 8.8), grey),
    box((2, 19, 7.4), (14, 31, 7.6), {"north": curve_c, "south": grey, "east": grey, "west": grey, "up": grey, "down": grey})])

# guardrail along x: two posts and a steel W-beam; turned for z by the blockstate
els = [box((1, 0, 9), (3, 11, 11), steel), box((13, 0, 9), (15, 11, 11), steel),
       box((0, 6, 7), (16, 10.5, 8.5), steel), box((0, 7, 8.5), (16, 9.5, 9), grey)]
model("l94_guardrail", T, els)
w(R + "blockstates/l94_guardrail.json", {"variants": {"axis=x": {"model": "backrooms:block/l94_guardrail"},
                                                       "axis=z": {"model": "backrooms:block/l94_guardrail", "y": 90}}})
w(R + "items/l94_guardrail.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/l94_guardrail"}})
lang["block.backrooms.l94_guardrail"] = "Guardrail"


# ----------------------------------------------------------------------------- the welcome billboard: 4 blocks wide, 2 tall

BW, BH, PX = 4, 2, 64
img = Image.new("RGBA", (BW * PX, BH * PX), (196, 30, 36, 255))          # the red frame
d = ImageDraw.Draw(img)
d.rounded_rectangle([10, 10, BW * PX - 11, BH * PX - 11], radius=14, fill=(248, 214, 60, 255))
lines = ["THE KING WELCOMES YOU!", "Plenty to eat and drink.", "Everyone here is friendly.", "Live in the moment!"]
fnt = ImageFont.truetype(FONT, 15)
y = 22
for i, txt in enumerate(lines):
    tw = d.textlength(txt, font=fnt)
    d.text(((BW * PX - tw) / 2, y), txt, font=fnt, fill=(40, 64, 168, 255))
    y += 23
a = np.asarray(img, float)
rng = np.random.default_rng(49)
a[..., :3] *= (0.93 + 0.1 * rng.random(a.shape[:2])[..., None])
Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).save(BT + "l94_billboard.png")
variants = {}
for part in range(BW * BH):
    col, row = part % BW, part // BW
    u0, v0 = col * 16 / BW, row * 16 / BH
    face = {"uv": [u0, v0, u0 + 16 / BW, v0 + 16 / BH], "texture": "#face"}
    back = {"uv": [0, 0, 16, 16], "texture": "#back"}
    m = {"parent": "minecraft:block/block", "textures": {"face": "backrooms:block/l94_billboard", "back": "backrooms:block/l94_post_wood_plain",
                                                          "particle": "backrooms:block/l94_billboard"},
         "elements": [{"from": [0, 0, 7], "to": [16, 16, 9],
                       "faces": {"north": face, "south": back, "up": back, "down": back, "east": back, "west": back}}]}
    w(R + f"models/block/l94_billboard_p{part}.json", m)
    for f, yr in ROT.items():
        dd = {"model": f"backrooms:block/l94_billboard_p{part}"}
        if yr:
            dd["y"] = yr
        variants[f"facing={f},part={part}"] = dd
w(R + "blockstates/l94_billboard.json", {"variants": variants})
w(R + "models/item/l94_billboard.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "backrooms:block/l94_billboard"}})
w(R + "items/l94_billboard.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/l94_billboard"}})
lang["block.backrooms.l94_billboard"] = "Welcome Billboard"
plain = np.zeros((P, P, 4))
plain[...] = (150, 118, 84, 255)
plain[..., :3] += grain(np.random.default_rng(50), 14, P)
save_tex("l94_post_wood_plain", crafted(plain, np.random.default_rng(51), 0.2))

# the door's new name, now the place is Motion
lang["block.backrooms.l94_door"] = "Door to Motion"
w(R + "lang/en_us.json", lang)
print("motion assets done")
