#!/usr/bin/env python3
"""Motion's vehicles: 1930s sedans (2 blocks wide, 5 long) and the milk van (2 wide, 6 long, 2 tall; cream, blue and gold).

    python3 tools/make_motion_vehicles.py

Each is built whole, in pixels, the front at z = 0. Straight boxes are cut up into the blocks they cross; tilted ones (fenders, wheels,
windscreens) belong to the block their middle is in. A face's picture is stretched over the whole face, however it is cut.
"""
import json
import math

import numpy as np
from PIL import Image, ImageDraw, ImageFont

from modelkit import R, ROT, Sheet, fill, grain, grid, scaled_display, soft_noise, w

S = Sheet("motion_vehicles", grid=8, px=128)
SERIF = "/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf"


def paint(key, col, wide=1, high=1, draw=None, gloss=.12, amt=5):
    """A panel wide x high units, its picture drawn at that shape and squeezed into the cell."""
    def f(_, rng, p):
        k = 24
        W, H = int(wide * k), int(high * k)
        im = Image.new("RGB", (W, H), col)
        if draw: draw(ImageDraw.Draw(im), W, H, k, im)
        a = np.asarray(im.resize((p, p), Image.LANCZOS), float)
        out = fill((0, 0, 0), p)
        y, _x = grid(p)
        out[..., :3] = a * (1 + gloss * (.5 - y / p))[..., None] + grain(rng, amt, p) + ((soft_noise(rng, p, 6) - .5) * 10)[..., None]
        return out
    return S.cell(key, f)


def glass(d, W, H, x0, y0, x1, y1, frame):
    d.rectangle([x0 - 7, y0 - 7, x1 + 7, y1 + 7], fill=frame)
    d.rectangle([x0, y0, x1, y1], fill=(58, 70, 80))
    h = y1 - y0
    for o, c in ((.12, (112, 130, 142)), (.5, (92, 110, 122))):
        a = x0 + (x1 - x0) * o
        d.polygon([(min(x1, a + h * .45), y0), (min(x1, a + h * .45 + 26), y0), (min(x1, a + 26), y1), (min(x1, a), y1)], fill=c)
    d.line([x0, y0, x1, y0], fill=(24, 28, 32), width=4)


def shade(c, k): return tuple(int(min(255, v * k)) for v in c)


CARS = {"maroon": (116, 26, 34), "green": (38, 82, 58), "cream": (222, 208, 168), "black": (42, 42, 48), "blue": (50, 78, 126)}
CREAM, BLUE, GOLD, INK = (238, 231, 212), (66, 142, 180), (214, 176, 74), (44, 58, 70)


def cabin(col):
    def d(g, W, H, k, im):
        g.rectangle([0, H * .9, W, H], fill=shade(col, .8))
        for a, b in ((.07, .3), (.36, .64), (.7, .9)): glass(g, W, H, W * a, H * .16, W * b, H * .8, shade(col, .62))
    return d


def doors(col):
    def d(g, W, H, k, im):
        for x in (.335, .67, .985): g.line([W * x, 0, W * x, H], fill=shade(col, .45), width=4)
        g.line([0, H * .12, W, H * .12], fill=(206, 208, 206), width=5)
        for x in (.62, .71): g.rounded_rectangle([W * x - 26, H * .26, W * x + 26, H * .26 + 14], 6, fill=(226, 228, 226), outline=(90, 92, 94))
    return d


def screen(col, split):
    def d(g, W, H, k, im):
        if split:
            glass(g, W, H, W * .07, H * .14, W * .485, H * .86, shade(col, .62)); glass(g, W, H, W * .515, H * .14, W * .93, H * .86, shade(col, .62))
            for a in (.28, .72): g.line([W * a, H * .86, W * (a + .12), H * .3], fill=(20, 20, 22), width=5)
        else: glass(g, W, H, W * .2, H * .22, W * .8, H * .78, shade(col, .62))
    return d


def louvres(col):
    def d(g, W, H, k, im):
        for i in range(11):
            x = W * (.2 + .06 * i)
            g.line([x, H * .3, x, H * .84], fill=shade(col, .55), width=6); g.line([x + 6, H * .3, x + 6, H * .84], fill=shade(col, 1.25), width=4)
        g.line([0, H * .14, W, H * .14], fill=shade(col, .55), width=4)
    return d


def mesh(g, W, H, k, im):
    g.rectangle([0, 0, W, H], fill=(26, 27, 30))
    for x in range(0, W, 12): g.line([x, 0, x, H], fill=(74, 76, 80), width=3)
    for y in range(0, H, 12): g.line([0, y, W, y], fill=(48, 50, 54), width=2)


def grille(g, W, H, k, im):
    g.rectangle([0, 0, W, H], fill=(206, 210, 214))
    g.rounded_rectangle([W * .1, H * .06, W * .9, H * .95], 30, fill=(30, 31, 34))
    for i in range(15): g.line([W * (.14 + i * .0515), H * .08, W * (.14 + i * .0515), H * .93], fill=(188, 192, 196), width=6)
    g.rectangle([W * .47, 0, W * .53, H], fill=(224, 228, 232))


def wheel(rim, hub, wall):
    def f(_, rng, p):
        y, x = grid(p)
        a = fill((30, 30, 31), p)
        q = np.hypot(x - p / 2 + .5, y - p / 2 + .5) / (p / 2)
        t = np.arctan2(y - p / 2, x - p / 2)
        a[(q > .9) & (np.sin(t * 40) > .2), :3] = 18
        if wall: a[(q > .7) & (q < .84), :3] = (232, 228, 216)
        a[q < .64, :3] = rim
        a[(q > .58) & (q < .64), :3] = shade(rim, .7)
        a[(abs(q - .44) < .02), :3] = shade(rim, .78)
        for k in range(6):
            b = k * math.pi / 3
            a[np.hypot(x - p / 2 - math.cos(b) * p * .16, y - p / 2 - math.sin(b) * p * .16) < p * .014, :3] = (70, 70, 72)
        a[q < .24, :3] = hub
        a[q < .14, :3] = (204, 208, 212)
        a[np.hypot(x - p * .47, y - p * .47) < p * .025, :3] = 250
        a[..., :3] += grain(rng, 8, p)
        a[q > 1, 3] = 0
        return a
    return f


def lens(ring):
    def f(_, rng, p):
        y, x = grid(p)
        a = fill(ring, p)
        q = np.hypot(x - p / 2 + .5, y - p / 2 + .5) / (p / 2)
        a[q < .86, :3] = (206, 208, 204)
        m = q < .76
        a[m, :3] = (250, 238, 200)
        a[m & (x % (p / 9) < 3), :3] = (206, 196, 164)
        a[q < .2, :3] = (255, 252, 236)
        a[q > 1, 3] = 0
        return a
    return f


def text(g, x, y, s, size, slant=0):
    f = ImageFont.truetype(SERIF, size)
    for dx, dy, c in ((5, 5, (70, 120, 146)), (3, 3, (70, 120, 146)), (0, 0, GOLD)):
        g.text((x + dx, y + dy), s, font=f, fill=c, anchor="mm", stroke_width=2 if (dx, dy) == (0, 0) else 0, stroke_fill=INK)


def corners(g, x0, y0, x1, y1):
    g.rectangle([x0, y0, x1, y1], outline=shade(CREAM, .5), width=3)
    for cx, sx in ((x0 + 8, 1), (x1 - 8, -1)):
        for cy, sy in ((y0 + 8, 1), (y1 - 8, -1)):
            for r in (40, 28, 16):
                box = sorted((cx, cx + sx * r)) + sorted((cy, cy + sy * r))
                g.arc([box[0], box[2], box[1], box[3]], 0, 360, fill=GOLD, width=4)


def van_side(g, W, H, k, im):
    """The box body's side, 44 x 19: a dairy's name in an arch, a picture of an almond tree on a hill, and a line under it."""
    corners(g, 14, 14, W - 14, H * .7); corners(g, 14, H * .74, W - 14, H - 12)
    name = "MOTION DAIRY"
    for i, ch in enumerate(name):
        t = (i - (len(name) - 1) / 2) * .185
        big = Image.new("RGBA", (120, 120), (0, 0, 0, 0))
        text(ImageDraw.Draw(big), 60, 60, ch, 66)
        big = big.rotate(-math.degrees(t) * .8, Image.BICUBIC)
        im.paste(big, (int(W / 2 + math.sin(t) * W * .44 - 60), int(H * .5 - math.cos(t) * H * .36 - 60)), big)
    cx, cy, r = W / 2, H * .42, H * .185
    g.ellipse([cx - r * 1.25 - 5, cy - r - 5, cx + r * 1.25 + 5, cy + r + 5], fill=INK)
    pic = Image.new("RGB", (W, H), (132, 184, 214)); q = ImageDraw.Draw(pic)
    q.ellipse([cx - r * 2, cy + r * .2, cx + r * 1.4, cy + r * 3], fill=(96, 146, 66)); q.ellipse([cx - r * .4, cy + r * .4, cx + r * 3, cy + r * 3], fill=(120, 166, 78))
    q.rectangle([cx - 5, cy - 6, cx + 5, cy + r * .5], fill=(96, 66, 44))
    for dx, dy in ((-22, -12), (0, -30), (22, -12), (0, -8), (-12, -26), (13, -26)): q.ellipse([cx + dx - 18, cy + dy - 16, cx + dx + 18, cy + dy + 16], fill=(238, 214, 220))
    mask = Image.new("L", (W, H), 0); ImageDraw.Draw(mask).ellipse([cx - r * 1.25, cy - r, cx + r * 1.25, cy + r], fill=255)
    im.paste(pic, (0, 0), mask)
    text(g, W / 2, H * .645, "ALMOND MILK", 40)


def quarter(g, W, H, k, im):
    """The panel beside the driver's feet: window over lettering, 12 x 19."""
    glass(g, W, H, W * .1, H * .06, W * .9, H * .47, INK)
    corners(g, 10, int(H * .53), W - 10, H - 10)
    text(g, W / 2, H * .63, "GRADE", 48); text(g, W / 2, H * .765, "A", 78); text(g, W / 2, H * .9, "MILK", 54)


def door(g, W, H, k, im):
    glass(g, W, H, W * .12, H * .1, W * .88, H * .5, shade(CREAM, .7))
    g.rectangle([5, 5, W - 5, H - 5], outline=shade(CREAM, .42), width=4)
    text(g, W / 2, H * .72, "No. 7", 44)
    g.rounded_rectangle([W * .06, H * .54, W * .3, H * .57], 5, fill=(204, 208, 212), outline=(80, 82, 84))
    for y in (.62, .92): g.rectangle([W - 26, H * y, W - 6, H * y + 20], fill=(150, 154, 158))


def back(g, W, H, k, im):
    """The back, 28 x 19: the doors folded away, crates of bottles stacked inside."""
    g.rectangle([W * .07, H * .08, W * .93, H * .93], fill=(34, 32, 30))
    n, m = 4, 3
    cw, ch = W * .86 / n, H * .85 / m
    for i in range(n):
        for j in range(m):
            x, y = W * .07 + i * cw, H * .08 + j * ch
            for b in range(3):
                bx = x + cw * (.22 + .28 * b)
                g.rounded_rectangle([bx - 13, y + ch * .3, bx + 13, y + ch * .95], 8, fill=(248, 244, 232)); g.rectangle([bx - 7, y + ch * .1, bx + 7, y + ch * .36], fill=(236, 232, 220))
                g.rectangle([bx - 8, y + ch * .06, bx + 8, y + ch * .14], fill=(70, 120, 170))
            g.rectangle([x + 4, y + ch * .52, x + cw - 4, y + ch * .97], fill=(150, 106, 62)); g.line([x + 4, y + ch * .74, x + cw - 4, y + ch * .74], fill=(96, 64, 38), width=5)
            g.rectangle([x + cw * .38, y + ch * .58, x + cw * .62, y + ch * .67], fill=(66, 42, 26))


def plate(s):
    def d(g, W, H, k, im):
        g.rectangle([0, 0, W, H], fill=(38, 44, 52)); g.rectangle([3, 3, W - 3, H - 3], outline=(214, 214, 204), width=3)
        g.text((W / 2, H / 2), s, font=ImageFont.truetype(SERIF, 40), fill=(228, 226, 214), anchor="mm")
    return d


chrome = paint("chrome", (202, 206, 210), gloss=.5)
rubber, dark = paint("rubber", (30, 30, 31)), paint("dark", (36, 38, 42))
mesh_, grille_ = paint("mesh", (0, 0, 0), 10, 14, mesh), paint("grille", (0, 0, 0), 12, 13, grille)
white_wheel, van_wheel = S.cell("car_wheel", wheel((196, 190, 176), (160, 164, 168), True)), S.cell("van_wheel", wheel(CREAM, BLUE, False))
lens_c, lens_b = S.cell("lens_chrome", lens((190, 194, 198))), S.cell("lens_blue", lens(BLUE))
tail = paint("tail", (168, 24, 20), gloss=.4)
plate_c, plate_v = paint("plate_car", (0, 0, 0), 9, 3, plate("MO 1934")), paint("plate_van", (0, 0, 0), 9, 3, plate("00-0094"))
cream, blue, tan = paint("cream", CREAM), paint("blue", BLUE, gloss=.3), paint("tan", (176, 150, 116), amt=9)
side_, quarter_, door_, back_ = (paint("van_side", CREAM, 44, 19, van_side), paint("van_quarter", CREAM, 12, 19, quarter), paint("van_door", CREAM, 12, 19, door), paint("van_back", CREAM, 28, 19, back))
wind_, hood_ = paint("van_screen", CREAM, 28, 12, screen(CREAM, False)), paint("van_hood", CREAM, 20, 12, louvres(CREAM))


def flat(c): return {k: c for k in ("north", "south", "east", "west", "up", "down")}


def turn(axis, a, o): return {"axis": axis, "angle": a, "origin": list(o)}


def wheels(e, x0, x1, cz, r, face):
    """A round wheel: four crossed boxes for the tread, and its picture on both sides."""
    c = 2 * r * math.tan(math.pi / 8) / 2
    for a in (0, 45, 90, 135):
        e.append(((x0 + .3, 0, cz - c), (x1 - .3, 2 * r, cz + c), {"north": None, "south": None, "up": rubber, "down": rubber, "east": rubber, "west": rubber}, turn("x", a, (0, r, cz)) if a else None))
    q = r * 1.06                                                             # (the picture's round, the tread has eight sides)
    e.append(((x0 + .15, r - q, cz - q), (x1 - .15, r + q, cz + q), {"east": face, "west": face}, None))


def fender(e, x0, x1, cz, r, c, tail_len, lead=1.0):
    """A mudguard: an arch of tilted slats over a wheel, running down behind it."""
    n, R2 = 6, r + 1.6
    for i in range(n + 1):
        a = -78 + i * 156 / n                                                # from the front lip, over the top, to the back
        s = R2 * math.radians(156 / n) * 1.12
        e.append(((x0, r + R2 - .5, cz - s / 2), (x1, r + R2 + .5, cz + s / 2), flat(c), turn("x", a, (0, r, cz)) if a else None))
    if tail_len: e.append(((x0, 4.2, cz + r * .98 + 1.2), (x1, 5.4, cz + r + 1.2 + tail_len), flat(c), None))


def lamp(e, cx, cy, z, r, c, l):
    for a in (0, 45): e.append(((cx - r * .92, cy - r * .92, z), (cx + r * .92, cy + r * .92, z + 2.6), flat(c), turn("z", a, (cx, cy, 0)) if a else None))
    e.append(((cx - r * .6, cy - r * .6, z + 2.6), (cx + r * .6, cy + r * .6, z + 4), flat(c), None))
    e.append(((cx - r * 1.12, cy - r * 1.12, z - .15), (cx + r * 1.12, cy + r * 1.12, z), {"north": l}, None))


def car_boxes(k):
    col = CARS[k]
    b = paint(k, col, gloss=.35); cab = paint(k + "_cabin", col, 36, 11, cabin(col)); dr = paint(k + "_doors", col, 36, 9, doors(col))
    scr = paint(k + "_screen", col, 22, 10, screen(col, True)); rear = paint(k + "_rear", col, 22, 10, screen(col, False)); hd = paint(k + "_hood", col, 24, 8, louvres(col))
    f = flat(b)
    e = [((5, 4, 4), (27, 6, 76), flat(dark), None),                                                        # the frame
         ((8, 6, 5), (24, 15, 30), {**f, "east": hd, "west": hd}, None), ((9.5, 15, 5), (22.5, 16.6, 30), f, None), ((12, 16.6, 5), (20, 17.4, 30), f, None),     # the hood
         ((10, 5.5, 3.4), (22, 17, 5), {**flat(chrome), "north": grille_}, None), ((15.5, 17, 3.6), (16.5, 19, 6), flat(chrome), None),       # the grille and its little figure
         ((4, 5.5, 30), (28, 15, 64), {**f, "east": dr, "west": dr}, None),                                 # the doors
         ((4.7, 15, 31.5), (27.3, 25, 63), {**f, "east": cab, "west": cab, "north": None, "south": rear}, None),    # the cabin
         ((5, 15, 30.6), (27, 25.4, 31.6), {"north": scr, "south": b, "east": b, "west": b, "up": b, "down": b}, turn("x", 8, (0, 15, 31))),   # the windscreen, leaning back
         ((4.4, 25, 32), (27.6, 26.2, 63.5), f, None), ((5.6, 26.2, 33.5), (26.4, 27.2, 62), f, None), ((8, 27.2, 36), (24, 27.8, 59), f, None),       # the roof, rounded
         ((4.6, 24.6, 29.6), (27.4, 25.4, 33), f, None),                                                    # the visor over the glass
         ((5.5, 5.5, 64), (26.5, 15, 74), f, None), ((6.5, 15, 63), (25.5, 18.5, 69), f, None), ((6.5, 14, 67.5), (25.5, 15.4, 75), f, turn("x", 24, (0, 15, 69))),   # the back
         ((.8, 4.2, 25), (5, 5.4, 58), {**flat(dark), "up": rubber}, None), ((27, 4.2, 25), (31.2, 5.4, 58), {**flat(dark), "up": rubber}, None),      # running boards
         ((1, 5, .6), (31, 6.2, 1.8), flat(chrome), None), ((1, 7.4, .6), (31, 8.6, 1.8), flat(chrome), None), ((9, 4.6, .4), (10.2, 9, 4), flat(chrome), None), ((21.8, 4.6, .4), (23, 9, 4), flat(chrome), None),
         ((1, 5.4, 78), (31, 7.4, 79.4), flat(chrome), None), ((9, 5.5, 74), (10.5, 7, 78.2), flat(dark), None), ((21.5, 5.5, 74), (23, 7, 78.2), flat(dark), None),
         ((12, 9, .3), (20, 11.6, .7), {**flat(dark), "north": plate_c}, None), ((22, 9, 77.3), (28, 11, 77.8), {**flat(dark), "south": plate_c}, None),
         ((1.6, 10, 75.4), (3.8, 12.2, 76.8), {**flat(chrome), "south": tail}, None), ((28.2, 10, 75.4), (30.4, 12.2, 76.8), {**flat(chrome), "south": tail}, None)]
    for a in (0, 45): e.append(((11.4, 6.4, 74), (20.6, 15.6, 76.6), flat(rubber), turn("z", a, (16, 11, 0)) if a else None))       # the spare
    e.append(((10.6, 5.6, 76.6), (21.4, 16.4, 76.75), {"south": white_wheel}, None))
    for cz, t in ((15, 8), (65, 5)):
        for x0, x1 in ((.9, 4.6), (27.4, 31.1)): wheels(e, x0, x1, cz, 5.8, white_wheel)
        for x0, x1 in ((.4, 8 if cz < 30 else 5.6), (24 if cz < 30 else 26.4, 31.6)): fender(e, x0, x1, cz, 5.8, b, t)
    for cx in (6, 26): lamp(e, cx, 14.6, 4, 2.3, chrome, lens_c); e.append(((cx - .5, 11, 5), (cx + .5, 13, 6), flat(chrome), None))
    return e


def van_boxes():
    c, bl = flat(cream), flat(blue)
    e = [((7, 5.5, 6), (25, 11, 93), bl, None),                                                             # the chassis
         ((9.5, 11, 7), (22.5, 21, 27), {**c, "east": hood_, "west": hood_}, None), ((11, 21, 7), (21, 22.2, 27), c, None), ((13, 22.2, 7), (19, 22.8, 27), c, None),       # the hood
         ((9, 8.5, 5), (23, 23, 7.2), flat(chrome), None), ((10.5, 10, 4.8), (21.5, 21.6, 5), {"north": mesh_}, None), ((15, 23, 5.4), (17, 24.4, 7), flat(dark), None),      # the radiator
         ((2, 11, 27), (30, 30, 39), {**c, "east": quarter_, "west": quarter_, "north": None}, None),       # the cab
         ((2, 11, 26.9), (30, 18.4, 27), {"north": cream}, None), ((2, 18.4, 26.9), (30, 30, 27), {"north": wind_}, None),
         ((2.2, 11, 39), (29.8, 30, 51), {**c, "east": door_, "west": door_}, None),
         ((1.8, 11, 51), (30.2, 30, 94), {**c, "east": side_, "west": side_, "south": back_}, None),
         ((.8, 30, 23.5), (31.2, 31.1, 95.4), flat(tan), None), ((2.6, 31.1, 26), (29.4, 31.9, 94), flat(tan), None), ((2, 28.8, 25.6), (30, 30, 27), flat(dark), None),       # the roof, and the blind
         ((1.4, 10.2, 38), (30.6, 11.2, 94.6), bl, None),                                                   # the blue line along the bottom
         ((2.2, 3.4, 33), (7, 10.4, 35), bl, None), ((25, 3.4, 33), (29.8, 10.4, 35), bl, None), ((2.2, 3.4, 58), (7, 10.4, 60), bl, None), ((25, 3.4, 58), (29.8, 10.4, 60), bl, None),
         ((1.6, 3.4, 35), (8, 4.4, 58), {**flat(dark), "up": rubber}, None), ((24, 3.4, 35), (30.4, 4.4, 58), {**flat(dark), "up": rubber}, None),       # the steps
         ((1, 6.2, 1), (31, 7.4, 2.2), flat(chrome), None), ((1, 8.2, 1), (31, 9.4, 2.2), flat(chrome), None), ((9.6, 5.8, .8), (11, 9.8, 6), flat(chrome), None), ((21, 5.8, .8), (22.4, 9.8, 6), flat(chrome), None),
         ((12, 9.6, 3.6), (20, 12.2, 4), {**flat(dark), "north": plate_v}, None), ((3, 7, 94), (29, 8.6, 95.8), flat(chrome), None),
         ((3, 9, 94), (5, 11, 94.8), {**flat(chrome), "south": tail}, None), ((27, 9, 94), (29, 11, 94.8), {**flat(chrome), "south": tail}, None)]
    for x0, x1, s in ((-1.6, 2, -1), (30, 33.6, 1)):                                                        # the mirrors, on their arms
        e.append(((max(0, x0), 26, 27.4), (min(32, x1), 26.5, 27.9), flat(dark), None)); m = .1 if s < 0 else 30.4
        e.append(((m, 25, 26.6), (m + 1.5, 27.6, 27.2), flat(dark), None))
    for cz in (18, 77):
        for x0, x1 in ((1, 5.4), (26.6, 31)): wheels(e, x0, x1, cz, 7.2, van_wheel)
        for x0, x1 in ((.6, 9.5 if cz < 40 else 6.4), (22.5 if cz < 40 else 25.6, 31.4)): fender(e, x0, x1, cz, 7.2, blue, 6 if cz < 40 else 0)
    for cx in (6, 26): lamp(e, cx, 16.4, 5, 2.7, blue, lens_b); e.append(((cx - .7, 11, 6.4), (cx + .7, 14, 7.8), bl, None))
    return e


def face_uv(d, cell, f, t, a, b):
    """The part of a face's picture that a cut piece (a..b) of the whole box (f..t) shows."""
    axes = {"north": (0, 1, 1, 1), "south": (0, 0, 1, 1), "east": (2, 1, 1, 1), "west": (2, 0, 1, 1), "up": (0, 0, 2, 0), "down": (0, 0, 2, 1)}[d]
    (ua, uf, va, vf), out = axes, []
    for ax, flip, lo, hi in ((ua, uf, cell[0], cell[2]), (va, vf, cell[1], cell[3])):
        n = t[ax] - f[ax]
        p, q = (a[ax] - f[ax]) / n, (b[ax] - f[ax]) / n
        if flip: p, q = 1 - q, 1 - p
        out.append((lo + (hi - lo) * p, lo + (hi - lo) * q))
    (u0, u1), (v0, v1) = out
    i = .02
    return [round(u0 + i, 4), round(v0 + i, 4), round(u1 - i, 4), round(v1 - i, 4)]


def element(f, t, uv, r, a, b, sides, dx, dz):
    fc = {d: {"uv": face_uv(d, uv[d], f, t, a, b), "texture": "#t"} for d in sides if uv.get(d)}
    if not fc: return None
    e = {"from": [round(a[0] - dx, 3), round(a[1], 3), round(a[2] - dz, 3)], "to": [round(b[0] - dx, 3), round(b[1], 3), round(b[2] - dz, 3)], "faces": fc}
    if r: e["rotation"] = {"axis": r["axis"], "angle": round(r["angle"], 3), "origin": [round(r["origin"][0] - dx, 3), round(r["origin"][1], 3), round(r["origin"][2] - dz, 3)]}
    assert all(-16 <= v <= 32 for v in e["from"] + e["to"]), e
    return e


ALL = ("north", "south", "east", "west", "up", "down")


def slices(boxes, nx, nz):
    parts = [[] for _ in range(nx * nz)]
    for f, t, uv, r in boxes:
        if r:                                                                # a tilted one: to the block its middle is in
            o, a = r["origin"], math.radians(r["angle"])
            cx, cy, cz = [(p + q) / 2 for p, q in zip(f, t)]
            if r["axis"] == "x": cz = o[2] + (cy - o[1]) * math.sin(a) + (cz - o[2]) * math.cos(a)
            i, j = min(nx - 1, max(0, int(cx // 16))), min(nz - 1, max(0, int(cz // 16)))
            e = element(f, t, uv, r, f, t, ALL, i * 16, j * 16)
            if e: parts[j * nx + i].append(e)
            continue
        for j in range(nz):
            for i in range(nx):
                a, b = (max(f[0], i * 16), f[1], max(f[2], j * 16)), (min(t[0], i * 16 + 16), t[1], min(t[2], j * 16 + 16))
                if b[0] - a[0] < .01 or b[2] - a[2] < .01: continue
                sides = ["up", "down"] + [d for d, k in (("west", a[0] == f[0]), ("east", b[0] == t[0]), ("north", a[2] == f[2]), ("south", b[2] == t[2])) if k]
                e = element(f, t, uv, None, a, b, sides, i * 16, j * 16)
                if e: parts[j * nx + i].append(e)
    return parts


lang = json.load(open(R + "lang/en_us.json"))


def vehicle(name, title, boxes, nx, nz):
    variants = {}
    for p, els in enumerate(slices(boxes, nx, nz)):
        w(R + f"models/block/{name}_p{p}.json", {"textures": {"t": S.ref, "particle": S.ref}, "elements": els})
        for f, y in ROT.items(): variants[f"facing={f},part={p}"] = {"model": f"backrooms:block/{name}_p{p}", **({"y": y} if y else {})}
    w(R + f"blockstates/{name}.json", {"variants": variants})
    sc = 46 / (nz * 16)                                                      # the item: the whole thing, shrunk to fit
    small = lambda v: (8 + (v[0] - nx * 8) * sc, v[1] * sc, 8 + (v[2] - nz * 8) * sc)
    whole = [element(small(f), small(t), uv, r and {**r, "origin": small(r["origin"])}, small(f), small(t), ALL, 0, 0) for f, t, uv, r in boxes]
    w(R + f"models/item/{name}.json", {"textures": {"t": S.ref, "particle": S.ref}, "elements": [e for e in whole if e], "display": scaled_display(.9)})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:item/{name}"}})
    lang[f"block.backrooms.{name}"] = title


for k in CARS: vehicle(f"l94_car_{k}", f"Old Car ({k.title()})", car_boxes(k), 2, 5)
vehicle("l94_milk_van", "Milk Van", van_boxes(), 2, 6)
S.save()
w(R + "lang/en_us.json", lang)
print("Motion's vehicles written")
