"""More of the Office Floors [ANSWER 23 Dec]: what the twenty new areas have in them, and their floors and walls. Called by make_offices2.py; not run by itself."""
import math

import numpy as np

import make_offices2 as O
import make_studio3 as S
from make_studio3 import el, flat, move, prop, save, w

R = S.R
N = 64
RN = np.random.default_rng(2312)
yy, xx = np.mgrid[0:N, 0:N]


def noisy(c, g=8, blot=0):
    a = np.zeros((N, N, 3)) + np.array(c, float) + ((RN.random((N, N)) - .5) * g)[..., None]
    if blot:
        q = RN.random((8, 8))
        a += (np.kron(q, np.ones((8, 8))) - .5)[..., None] * blot
    return a


def cube(n, title, imgs, glow=0):
    vs = []
    for k, a in enumerate(imgs):
        t = n + (f"_{k + 1}" if k else "")
        save(a, t)
        if glow:
            w(R + f"models/block/of_{t}.json", {"parent": "minecraft:block/block", "textures": {"a": "backrooms:block/of/" + t, "particle": "backrooms:block/of/" + t},
                                               "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "light_emission": glow, "faces": {f: {"texture": "#a", "cullface": f} for f in S.FACES}}]})
        else:
            w(R + f"models/block/of_{t}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "backrooms:block/of/" + t}})
        vs.append({"model": "backrooms:block/of_" + t})
    w(R + f"blockstates/of_{n}.json", {"variants": {"": vs if len(vs) > 1 else vs[0]}})
    w(R + f"items/of_{n}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/of_{n}"}})
    S.MADE["of_" + n] = title


def blocks():
    def lino(v):
        a = noisy((206, 202, 188), 6, 4)
        a[(xx // 32 + yy // 32) % 2 == 0] *= np.array((.62, .72, .74))
        a[xx % 32 == 0] *= .9; a[yy % 32 == 0] *= .9
        return a
    cube("lino", "Cafeteria Lino", [lino(k) for k in range(2)])

    def quarry():
        a = noisy((126, 62, 46), 14, 10)
        a[(xx % 16 == 0) | (yy % 16 == 0)] = (84, 66, 58)
        return a
    cube("quarry", "Kitchen Floor Tiles", [quarry() for _ in range(2)])
    cube("rubber", "Gym Floor", [np.where((RN.random((N, N)) > .97)[..., None], np.array((90, 110, 150.)), noisy((38, 38, 41), 9)) for _ in range(2)])

    def orange(v):                                                                          # rounded squares inside each other, the way they had them
        a = noisy((176, 84, 30), 12)
        q = np.maximum(abs(xx % 32 - 15.5), abs(yy % 32 - 15.5)) + np.minimum(abs(xx % 32 - 15.5), abs(yy % 32 - 15.5)) * .25
        for lo, hi, c in ((13, 16, (96, 48, 24)), (8, 11, (214, 144, 46)), (0, 5, (112, 58, 28))):
            m = (q >= lo) & (q < hi)
            a[m] = np.array(c) + ((RN.random((N, N)) - .5) * 14)[..., None][m]
        return a
    cube("carpet_orange", "Orange Office Carpet", [orange(k) for k in range(2)])
    brown = lambda: noisy((116, 78, 44), 9) - ((xx % 16 < 1) * 38)[..., None] + (np.sin(xx * .9 + np.sin(yy * .08) * 3) * 4)[..., None]
    cube("wall_seventies", "Brown Panelled Wall", [brown() for _ in range(2)])
    stripe = noisy((206, 150, 58), 7)
    stripe[(xx // 8) % 4 == 1] = np.array((150, 82, 34))
    stripe[(xx // 8) % 4 == 3] = np.array((222, 196, 128))
    cube("wall_stripes", "Striped Wallpaper", [stripe])

    def concrete():
        return noisy((138, 137, 132), 12, 9)
    cube("garage_floor", "Garage Floor", [concrete() for _ in range(3)])
    line = concrete()
    line[(yy > 26) & (yy < 38) & (RN.random((N, N)) > .12)] = (216, 208, 176)
    save(line, "garage_line")
    haz = concrete()
    m = ((xx + yy) // 10) % 2 == 0
    haz[m] = (212, 170, 40); haz[~m] = (38, 37, 34)
    cube("hazard", "Yellow and Black Floor", [haz + ((RN.random((N, N)) - .5) * 14)[..., None]])
    w(R + "models/block/of_garage_line.json", {"parent": "minecraft:block/cube", "textures": dict({f: "backrooms:block/of/garage_floor" for f in ("north", "south", "east", "west", "down")}, up="backrooms:block/of/garage_line", particle="backrooms:block/of/garage_floor")})
    w(R + "blockstates/of_garage_line.json", {"variants": {"axis=x": {"model": "backrooms:block/of_garage_line"}, "axis=z": {"model": "backrooms:block/of_garage_line", "y": 90}, "axis=y": {"model": "backrooms:block/of_garage_line"}}})
    w(R + "items/of_garage_line.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/of_garage_line"}})
    S.MADE["of_garage_line"] = "Painted Garage Floor"
    sky = noisy((214, 232, 240), 3)
    sky[(xx < 3) | (yy < 3) | (xx > 60) | (yy > 60)] = (120, 126, 128)
    cube("skylight", "Atrium Skylight", [sky], 15)
    terrazzo = noisy((198, 192, 180), 5)
    for _ in range(150):
        x, y, q = RN.integers(0, N), RN.integers(0, N), RN.integers(1, 3)
        terrazzo[y:y + q, x:x + q] = [(120, 100, 84), (150, 150, 146), (228, 222, 210), (96, 104, 100)][RN.integers(0, 4)]
    cube("terrazzo", "Terrazzo", [terrazzo])

    # carpet with water over it: the water's top is part of the floor's own shape, three sixteenths over it, so desks stand in it without holes round them
    fr = []
    for f in range(12):
        t = f / 12 * 2 * math.pi
        v = np.sin(xx / N * 4 * math.pi + t) + np.sin(yy / N * 6 * math.pi - t) + np.sin((xx + yy) / N * 4 * math.pi + t * 2)
        a = np.zeros((N, N, 4))
        a[..., :3] = np.array((70, 96, 104)) + (v * 9)[..., None]
        a[..., 3] = 118 + v * 14
        g = v > 2.3
        a[g] = (206, 222, 224, 170)
        fr.append(a)
    save(np.concatenate(fr, 0), "shallow")
    w(S.B + "shallow.png.mcmeta", {"animation": {"frametime": 4, "interpolate": True}})
    save(noisy((58, 62, 72), 10, 8), "wet_carpet")
    w(R + "models/block/of_wet.json", {"parent": "minecraft:block/block", "textures": {"a": "backrooms:block/of/wet_carpet", "t": {"sprite": "backrooms:block/of/shallow", "force_translucent": True}, "particle": "backrooms:block/of/wet_carpet"},
                                       "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {f: {"texture": "#a", "cullface": f} for f in S.FACES if f != "up"} | {"up": {"texture": "#a"}}},
                                                    {"from": [0, 16, 0], "to": [16, 19, 16], "faces": {"up": {"texture": "#t"}}}]})
    w(R + "blockstates/of_wet.json", {"variants": {"": {"model": "backrooms:block/of_wet"}}})
    w(R + "items/of_wet.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/of_wet"}})
    S.MADE["of_wet"] = "Flooded Office Carpet"

    # a glass balustrade with a steel rail on it
    pane = np.zeros((32, 32, 4)) + np.array((190, 214, 214, 70.))
    pane[(np.add.outer(np.arange(32), np.arange(32)) % 32) < 2] = (236, 246, 246, 110)
    save(pane, "pane")
    tex = {"g": {"sprite": "backrooms:block/of/pane", "force_translucent": True}, "s": "backrooms:block/of/steel", "particle": "backrooms:block/of/steel"}
    bx = lambda a, b, t, skip=(): {"from": a, "to": b, "faces": {f: {"texture": t} for f in S.FACES if f not in skip}}
    w(R + "models/block/of_balustrade_post.json", {"parent": "minecraft:block/block", "textures": tex, "elements": [bx([7.2, 0, 7.2], [8.8, 16, 8.8], "#s")]})
    w(R + "models/block/of_balustrade_arm.json", {"parent": "minecraft:block/block", "textures": tex, "elements": [bx([7.7, 1.4, 0], [8.3, 14.4, 7.2], "#g", ("north", "south")), bx([7, 14.4, 0], [9, 16, 7.2], "#s", ("north", "south")), bx([7.4, 0, 0], [8.6, 1.4, 7.2], "#s", ("north", "south"))]})
    w(R + "items/of_balustrade.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/of_balustrade_arm"}})
    w(R + "blockstates/of_balustrade.json", {"multipart": [{"apply": {"model": "backrooms:block/of_balustrade_post"}}] + [{"when": {f: "true"}, "apply": dict({"model": "backrooms:block/of_balustrade_arm"}, **({"y": y} if y else {}))} for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))]})
    S.MADE["of_balustrade"] = "Glass Balustrade"


def pictures():
    d_ = S.draw
    f_ = S.font
    lines = lambda d, W, H, t, y0=.2, dy=.14, c=(30, 30, 30), s=.1: [d.text((W * .5, H * (y0 + dy * k)), q, fill=c, font=f_(H * s), anchor="mm") for k, q in enumerate(t)]
    d_("menu", (32, 34, 32), lambda d, W, H: [lines(d, W, H, ("TODAY",), .12, 0, (240, 214, 120), .15), lines(d, W, H, ("SOUP", "YESTERDAY'S SOUP", "BREAD", "SOUP"), .36, .16, (236, 234, 224), .1)], (128, 64), 3)
    d_("callboard", (12, 12, 13), lambda d, W, H: [d.text((W * .06, H * .28), "CALLS WAITING", fill=(255, 150, 40), font=f_(H * .2), anchor="lm"), d.text((W * .94, H * .28), "214", fill=(255, 60, 40), font=f_(H * .26), anchor="rm"),
                                                      d.text((W * .06, H * .7), "AGENTS", fill=(255, 150, 40), font=f_(H * .2), anchor="lm"), d.text((W * .94, H * .7), "0", fill=(255, 60, 40), font=f_(H * .26), anchor="rm")], (128, 48), 2)
    d_("eyechart", (246, 246, 240), lambda d, W, H: [d.text((W * .5, H * (.12 + .15 * k)), t, fill=(20, 20, 20), font=f_(H * (.17 - .022 * k)), anchor="mm") for k, t in enumerate(("E", "F P", "T O Z", "L P E D", "P E C F D", "E D F C Z P"))], (64, 96), 2)
    d_("parkpay", (40, 74, 130), lambda d, W, H: [d.text((W * .5, H * .16), "PAY", fill=(250, 250, 250), font=f_(H * .18), anchor="mm"), d.rectangle((W * .16, H * .3, W * .84, H * .52), fill=(120, 150, 110)), d.text((W * .5, H * .41), "NO CAR FOUND", fill=(20, 40, 20), font=f_(H * .07), anchor="mm"),
                                                    d.rectangle((W * .3, H * .64, W * .7, H * .68), fill=(10, 10, 10)), d.ellipse((W * .4, H * .76, W * .6, H * .76 + W * .2), fill=(200, 60, 40))], (48, 64), 2)
    d_("p_sign", (28, 80, 160), lambda d, W, H: d.text((W * .5, H * .52), "P", fill=(250, 250, 250), font=f_(H * .8), anchor="mm"), (48, 48), 2)

    def cams(d, W, H):                                                                      # nine cameras: corridors, a stairwell, a room with a chair in it, and one with nothing coming in
        for k in range(9):
            x, y, a, b = W * (k % 3) / 3, H * (k // 3) / 3, W / 3, H / 3
            d.rectangle((x, y, x + a, y + b), fill=(14, 14, 14))
            x, y, a, b = x + a * .04, y + b * .05, a * .92, b * .9
            if k == 7:
                for q in range(260):
                    u, v = RN.random(2)
                    d.rectangle((x + a * u * .97, y + b * v * .97, x + a * u * .97 + a * .03, y + b * v * .97 + b * .03), fill=(int(60 + 150 * RN.random()),) * 3)
                continue
            t = 96 + (k * 37) % 50
            d.rectangle((x, y, x + a, y + b), fill=(t - 34,) * 3)
            cx, cy, m = x + a * (.36 + .07 * (k % 5)), y + b * .46, .13
            d.polygon((x, y + b, x + a, y + b, cx + a * m, cy + b * m, cx - a * m, cy + b * m), fill=(t - 58,) * 3)
            d.polygon((x, y, x + a, y, cx + a * m, cy - b * m, cx - a * m, cy - b * m), fill=(t + 30,) * 3)
            d.rectangle((cx - a * m, cy - b * m, cx + a * m, cy + b * m), fill=(24, 24, 24) if k % 2 else (t + 50,) * 3)
            if k == 4:
                d.rectangle((x + a * .42, y + b * .6, x + a * .6, y + b * .66), fill=(16, 16, 16))
                d.rectangle((x + a * .42, y + b * .38, x + a * .46, y + b * .9), fill=(16, 16, 16))
                d.rectangle((x + a * .57, y + b * .62, x + a * .6, y + b * .9), fill=(16, 16, 16))
            d.text((x + a * .05, y + b * .1), f"CAM {k + 1}", fill=(230, 230, 230), font=f_(H * .034), anchor="lm")
    d_("cams", (20, 20, 20), cams, (192, 128), 5)
    d_("gauges", (120, 124, 124), lambda d, W, H: [[d.ellipse((W * (.08 + .46 * a), H * (.06 + .32 * b), W * (.08 + .46 * a) + W * .38, H * (.06 + .32 * b) + W * .38), fill=(240, 238, 226), outline=(30, 30, 30), width=int(W * .03)), d.line((W * (.27 + .46 * a), H * (.06 + .32 * b) + W * .19, W * (.27 + .46 * a) + W * .13 * math.cos(a * 2 + b * 1.4), H * (.06 + .32 * b) + W * .19 - W * .13 * abs(math.sin(a * 2 + b * 1.4))), fill=(190, 30, 20), width=int(W * .03))] for a in (0, 1) for b in range(3)], (48, 64), 2)

    def frame(d, W, H):                                                                     # a phone exchange's frame: rows of blocks, and the wires nobody labelled
        for r in range(9):
            y = H * (.03 + r * .108)
            d.rectangle((W * .06, y, W * .94, y + H * .07), fill=(196, 190, 170))
            for q in range(11): d.rectangle((W * (.09 + q * .078), y + H * .015, W * (.12 + q * .078), y + H * .055), fill=(90, 84, 70))
        for q in range(34):
            c = [(200, 40, 30), (230, 200, 60), (40, 90, 170), (240, 240, 236), (60, 140, 70), (30, 30, 30)][q % 6]
            a, b = RN.random(2)
            p = [(W * (.08 + .84 * a), H * (.06 + .9 * RN.random())), (W * (.1 + .8 * RN.random()), H * RN.random()), (W * (.08 + .84 * b), H * (.06 + .9 * RN.random()))]
            d.line(p, fill=c, width=max(1, int(W * .014)))
    d_("exchange", (46, 46, 44), frame, (48, 96), 3)

    def board(d, W, H):
        for r in range(7):
            for q in range(18):
                d.ellipse((W * (.05 + q * .051), H * (.06 + r * .11), W * (.077 + q * .051), H * (.06 + r * .11) + W * .027), fill=(10, 10, 10), outline=(180, 150, 80))
        for q in range(9):
            x, u = W * (.1 + .09 * q), W * (.05 + .051 * int(RN.integers(0, 18)))
            d.line((x, H, x, H * .84, u, H * (.1 + .11 * int(RN.integers(0, 7)))), fill=[(180, 40, 30), (40, 40, 40), (200, 190, 160)][q % 3], width=max(2, int(W * .012)))
    d_("switchboard", (70, 44, 26), board, (96, 64), 3)
    d_("supply", (38, 38, 36), lambda d, W, H: [[d.rectangle((W * (.04 + .32 * a), H * (.03 + .245 * b), W * (.32 + .32 * a), H * (.03 + .245 * b) + H * .19), fill=[(196, 160, 110), (232, 230, 220), (70, 100, 150), (170, 60, 50), (120, 124, 120)][(a * 3 + b * 2) % 5]) for a in range(3)] + [d.rectangle((0, H * (.225 + .245 * b), W, H * (.25 + .245 * b)), fill=(150, 152, 152))] for b in range(4)], (48, 96), 3)
    d_("tuft", (0, 0, 0, 0), lambda d, W, H: [d.polygon((W * x, H, W * (x + .05), H, W * (x + .025 + l), H * (1 - h)), fill=c) for x, l, h, c in [(float(RN.random()) * .92, float(RN.random() - .5) * .2, .35 + .6 * float(RN.random()), [(96, 130, 58), (74, 106, 44), (124, 150, 74)][k % 3]) for k in range(16)]], (32, 32), 0)
    d_("sunburst", (0, 0, 0, 0), lambda d, W, H: [[d.polygon((W * (.5 + .1 * math.cos(t - .12)), H * (.5 + .1 * math.sin(t - .12)), W * (.5 + .1 * math.cos(t + .12)), H * (.5 + .1 * math.sin(t + .12)), W * (.5 + (.48 if k % 2 else .36) * math.cos(t)), H * (.5 + (.48 if k % 2 else .36) * math.sin(t))), fill=(176, 120, 52)) for k, t in enumerate(np.arange(16) * math.pi / 8)], d.ellipse((W * .32, H * .32, W * .68, H * .68), fill=(236, 226, 196), outline=(110, 70, 30), width=int(W * .03)), d.line((W * .5, H * .5, W * .5, H * .37), fill=(20, 20, 20), width=int(W * .025)), d.line((W * .5, H * .5, W * .6, H * .56), fill=(20, 20, 20), width=int(W * .025))], (64, 64), 0)
    for n, c, g in (("sheet", (222, 218, 206), 9), ("sheet2", (204, 199, 186), 9), ("orange", (206, 98, 30), 9), ("mustard", (196, 152, 50), 8), ("olive", (108, 112, 58), 8), ("boiler", (86, 102, 96), 10), ("copper", (168, 98, 60), 9),
                    ("pallet", (178, 142, 92), 16), ("yellow", (224, 178, 40), 6), ("vinyl", (92, 140, 138), 6), ("earth", (64, 48, 36), 16), ("bark", (108, 84, 60), 14), ("print_c", (40, 150, 190), 5), ("print_m", (190, 50, 110), 5)):
        save(flat(c, 32, g), n)
    d_("leaves", (0, 0, 0, 0), lambda d, W, H: [d.ellipse((W * x, H * y, W * (x + .2), H * (y + .13)), fill=c) for x, y, c in [(float(RN.random()) * .84, float(RN.random()) * .88, [(74, 112, 58), (58, 92, 46), (96, 134, 70)][k % 3]) for k in range(70)]], (32, 32), 0)


def props():
    O_ = O
    cyl = O_.cyl
    # ---------------- working life
    prop("serving", "Serving Counter", [el(0, 0, 2, 16, 13, 16, "steel"), el(0, 13, 0, 16, 14.4, 16, "light"), el(1.4, 14.4, 5, 14.6, 14.7, 13, "black"), el(2, 14.6, 5.6, 14, 15, 12.4, "mustard")], group="floor")
    prop("serving_glass", "Serving Counter with a Sneeze Guard", [el(0, 0, 2, 16, 13, 16, "steel"), el(0, 13, 0, 16, 14.4, 16, "light"), el(1.4, 14.4, 5, 14.6, 14.8, 13, "black"), el(.4, 14.4, 2, 1, 26, 2.6, "steel"), el(15, 14.4, 2, 15.6, 26, 2.6, "steel"), el(0, 25.4, 1.4, 16, 26.2, 12, "light", glow=6)], group="floor")
    prop("range", "Kitchen Range", [el(0, 0, 1, 16, 14, 16, "steel"), el(1, 2, .6, 15, 11, 1, "black"), el(1.6, 11.6, .2, 14.4, 12.2, .8, "light"), el(1, 14, 2, 15, 14.6, 14, "black"), el(0, 14, 14.8, 16, 20, 16, "steel")] + cyl(5, 6, 3.4, 14.6, 20, "light"), group="floor")
    prop("cafe_table", "Cafeteria Table", [el(0, 11, 3, 32, 12.4, 29, "white"), el(0, 11.1, 2.6, 32, 12.2, 3, "blue"), el(0, 11.1, 29, 32, 12.2, 29.4, "blue")] + [el(x, 1, 15, x + 2, 11, 17, "steel") for x in (6, 24)] + [el(x - 1, 0, 6, x + 3, 1, 26, "steel") for x in (6, 24)] + [el(20, 12.4, 8, 26, 12.9, 15, "orange"), el(21, 12.9, 9, 24, 14, 12, "white")], group="floor")
    prop("menu_board", "Menu Board", O_whole(0, 0, 32, 16, "menu", "steel"), solid=False, group="wall")
    prop("call_booth", "Call Booth", [el(0, 11, 0, 16, 12.2, 16, "top"), el(0, 0, 1, .8, 24, 16, "cloth2"), el(15.2, 0, 1, 16, 24, 16, "cloth2"), el(0, 0, 15.2, 16, 24, 16, "cloth2"), el(3, 12.2, 8, 13, 13, 13, "beige2"), el(3.4, 13, 7.6, 12.6, 21.6, 14, "beige", north="crt_login"), el(4, 12.2, 2.4, 12, 12.8, 5.4, "beige2", up="keys"),
                                    el(12.6, 12.2, 5, 14.6, 16, 6, "black"), el(11.8, 15.6, 4.6, 15, 16.4, 6.4, "black")], light=4, group="desk")
    prop("call_board", "Calls Waiting", [el(0, 2, 14, 48, 20, 16, "black", north="callboard", glow=12)], solid=False, light=6, group="wall")
    prop("board_table", "Boardroom Table", [el(0, 11, 0, 32, 13, 48, "dark_wood"), el(4, 0, 6, 28, 11, 42, "black"), el(13, 13, 21, 19, 14, 27, "black")], group="floor")
    prop("exam_bed", "Examination Bed", [el(2, 9, 0, 14, 12, 32, "vinyl"), el(3, 12, .6, 13, 12.2, 31, "paper"), el(3, 12, 24, 13, 14.4, 31, "white")] + [el(x, 0, z, x + 1, 9, z + 1, "steel") for x in (3, 12) for z in (2, 29)] + [el(3, 4, 2, 13, 5, 30, "steel")], group="floor")
    prop("eye_chart", "Eye Chart", O_whole(1, 0, 15, 22, "eyechart", "white"), solid=False, group="wall")
    prop("scales", "Scales", [el(2, 0, 3, 14, 2, 15, "black"), el(7, 2, 13, 9, 26, 15, "white"), el(3, 25, 12.4, 13, 28, 14, "white"), el(9, 24.4, 12, 10.4, 26, 12.6, "steel")], group="floor")
    prop("medicine", "First Aid Cabinet", [el(1, 1, 11, 15, 15, 16, "white"), el(6.6, 4, 10.7, 9.4, 12, 11, "aid_green"), el(4, 6.6, 10.6, 12, 9.4, 11, "aid_green")], solid=False, group="wall")   # (green: the red cross on white is somebody's, by law)
    prop("changing", "Changing Table", [el(0, 0, 3, 16, 11, 16, "white"), el(.6, 11, 3.4, 15.4, 13, 15.6, "vinyl"), el(1, 1, 2.7, 15, 5.4, 3, "light"), el(1, 6, 2.7, 15, 10.4, 3, "light")], group="floor")
    prop("mini_fridge", "Little Fridge", [el(1.4, 0, 3, 14.6, 14, 16, "white"), el(1.8, .8, 2.5, 14.2, 13.4, 3, "light"), el(12.4, 6, 1.8, 13.2, 12, 2.5, "steel"), el(4, 14, 7, 9, 18, 12, "steel")], group="floor")
    prop("treadmill", "Treadmill", [el(2, 0, 0, 14, 2.6, 32, "black"), el(3.4, 2.6, 0, 12.6, 2.9, 25, "grey"), el(2, 2, 26, 3.4, 20, 28, "steel"), el(12.6, 2, 26, 14, 20, 28, "steel"), el(2, 18, 24.6, 14, 22, 27.6, "black", north="indicator"), el(2, 15, 16, 3.2, 16, 26, "black"), el(12.8, 15, 16, 14, 16, 26, "black")], group="gym")
    prop("bike", "Exercise Bike", [el(7, 1, 1, 9, 2.4, 15, "steel"), el(4, 0, 1, 12, 1.2, 2.6, "black"), el(4, 0, 13, 12, 1.2, 15, "black"), el(7.2, 2, 3, 8.8, 12, 4.8, "black"), el(5.4, 12, 1.6, 10.6, 13.6, 6.6, "leather"), el(7.2, 2, 11, 8.8, 16.6, 12.6, "black"), el(3.4, 16, 9.6, 12.6, 17, 11, "black"), el(7, 3, 7, 9, 9, 13, "grey")], group="gym")
    prop("weights", "Rack of Weights", [el(0, 0, 9, 32, 1, 16, "black"), el(0, 6, 9, 32, 7, 14, "steel"), el(0, 13, 11, 32, 14, 16, "steel"), el(0, 0, 13, 1, 15, 16, "black"), el(31, 0, 13, 32, 15, 16, "black")] + [e for y in (7, 14) for k in range(5) for e in (el(1.6 + k * 6.1, y, 10, 3.6 + k * 6.1, y + 3.2, 14, "black"), el(5 + k * 6.1, y, 10, 7 + k * 6.1, y + 3.2, 14, "black"), el(3.6 + k * 6.1, y + 1.2, 11.6, 5 + k * 6.1, y + 2, 12.4, "steel"))], group="gym")
    prop("weight_bench", "Weights Bench", [el(4.6, 6, 0, 11.4, 8, 26, "leather"), el(7, 0, 3, 9, 6, 5, "black"), el(3, 0, 22, 4.2, 15, 23.4, "steel"), el(11.8, 0, 22, 13, 15, 23.4, "steel"), el(1, 14.6, 22, 15, 15.6, 23, "steel"), el(1, 11, 20, 2.4, 16, 25, "black"), el(13.6, 11, 20, 15, 16, 25, "black")], group="gym")
    prop("gym_mirror", "Wall Mirror", [el(0, 0, 15.4, 16, 32, 16, "steel", north="mirror")], solid=False, group="wall")
    prop("shelf_supply", "Shelf of Supplies", [el(0, 0, 4, 16, 31.4, 16, "grey", north="supply"), el(0, 31.4, 3.6, 16, 32, 16, "steel")], group="files")
    # ---------------- big spaces
    prop("planter", "Atrium Tree", [el(0, 0, 0, 32, 9, 32, "white"), el(1.4, 9, 1.4, 30.6, 9.3, 30.6, "earth"), el(14, 9, 14, 18, 30, 18, "bark"), el(6, 28, 6, 26, 46, 26, "leaves"), el(2, 32, 9, 30, 42, 23, "leaves"), el(9, 32, 2, 23, 42, 30, "leaves")], group="floor")
    prop("planter_low", "Long Planter", [el(0, 0, 4, 32, 7, 12, "white"), el(.8, 7, 4.8, 31.2, 7.2, 11.2, "earth")] + [el(1 + k * 6, 7, 4.6, 6.6 + k * 6, 13 + (k * 5) % 3, 11.4, "leaves") for k in range(5)], group="floor")
    prop("pay_machine", "Pay Machine", [el(2, 0, 4, 14, 27, 14, "blue", north="parkpay"), el(1.4, 27, 3, 14.6, 28.4, 15, "light")], light=2, group="floor")
    prop("barrier", "Car Park Barrier", [el(3, 0, 4, 13, 17, 12, "yellow"), el(13, 13.6, 7, 48, 15.4, 9, "white")] + [el(17 + k * 8, 13.55, 6.95, 21 + k * 8, 15.45, 9.05, "red") for k in range(4)], group="floor")
    prop("bollard", "Bollard", cyl(8, 8, 2.6, 0, 14, "yellow") + cyl(8, 8, 2.7, 9, 11, "black"), group="floor")
    prop("wheel_stop", "Wheel Stop", [el(1, 0, 6, 31, 3.4, 10, "light"), el(4, .1, 5.9, 8, 3.5, 10.1, "yellow"), el(24, .1, 5.9, 28, 3.5, 10.1, "yellow")], group="floor")
    prop("sign_p", "Parking Sign", O_whole(1, 1, 15, 15, "p_sign", "white"), solid=False, group="wall")
    # ---------------- back of house
    prop("boiler", "Boiler", [el(1, 3, 4, 31, 31, 30, "boiler"), el(0, 0, 2, 32, 3, 32, "black"), el(5, 8, 2.6, 17, 20, 4, "black"), el(6, 9, 2, 16, 19, 2.6, "grey"), el(20, 10, 3.4, 29, 26, 4, "grey", north="gauges"), el(13, 31, 14, 19, 48, 20, "duct"), el(8, 12, 1.6, 14, 13.4, 2.2, "steel")], light=3, group="plant")
    prop("tank", "Water Tank", cyl(8, 8, 7, 2, 28, "light") + cyl(8, 8, 5, 28, 30, "grey") + cyl(8, 8, 6, 0, 2, "black") + [el(7.2, 30, 7.2, 8.8, 32, 8.8, "copper")], group="plant")
    prop("pump", "Pump", [el(1, 0, 3, 15, 2, 13, "black"), el(2, 3, 5, 9, 10, 11, "blue"), el(9, 4, 6, 14, 9, 10, "grey"), el(10, 9, 7, 12, 16, 9, "copper")], group="plant")
    prop("pipe_valve", "Pipes and a Valve", [el(2, 0, 12.4, 4.6, 32, 15, "copper"), el(7, 0, 12.4, 9.6, 32, 15, "duct"), el(12, 0, 12.4, 14, 32, 14.4, "red"), el(6, 15, 10, 10.6, 19.6, 10.8, "red"), el(8, 17, 10.8, 8.8, 17.8, 12.6, "steel")], group="plant")
    prop("gauges", "Panel of Gauges", [el(1, 0, 13, 15, 18, 16, "grey", north="gauges")], solid=False, group="wall")
    prop("air_unit", "Air Handler", [el(0, 2, 0, 48, 28, 30, "light"), el(0, 0, 1, 48, 2, 29, "black"), el(3, 6, -.0, 15, 24, .4, "vent"), el(18, 5, -.0, 30, 25, .4, "grey"), el(28, 14, -.0, 29, 17, .8, "black"), el(33, 6, -.0, 45, 24, .4, "vent"), el(16, 28, 8, 32, 32, 24, "duct")], group="plant")
    prop("filters", "Stack of Air Filters", [el(2, k * 2.2, 2 + (k * 3) % 2, 14, k * 2.2 + 1.9, 14, "white" if k % 2 else "beige") for k in range(6)], group="floor")
    prop("pallet", "Pallet", [el(0, 3.4, z, 16, 4.4, z + 2.6, "pallet") for z in (0, 3.4, 6.7, 10, 13.4)] + [el(x, 0, 0, x + 2.4, 3.4, 16, "pallet") for x in (0, 6.8, 13.6)], group="floor")
    prop("pallet_full", "Loaded Pallet", [el(0, 3.4, 0, 16, 4.4, 16, "pallet")] + [el(x, 0, 0, x + 2.4, 3.4, 16, "pallet") for x in (0, 6.8, 13.6)] + [el(.6 + 7.5 * a, 4.4 + 8 * b, .6 + 7.5 * c, 7.9 + 7.5 * a, 12.2 + 8 * b, 7.9 + 7.5 * c, "card2" if (a + b + c) % 2 else "tape") for a in (0, 1) for b in (0, 1, 2) for c in (0, 1) if (a, b, c) != (1, 2, 0)], group="floor")
    prop("pallet_jack", "Pallet Jack", [el(2, 1.6, 0, 6, 3.4, 22, "yellow"), el(10, 1.6, 0, 14, 3.4, 22, "yellow"), el(3, 1, 21, 13, 9, 27, "yellow"), el(7.4, 8, 24, 8.6, 21, 25.2, "black"), el(4.6, 20, 23.6, 11.4, 21.4, 25.6, "black"), el(5, 0, 23, 11, 3, 26, "black"), el(3, 0, 2, 5, 1.8, 4, "black"), el(11, 0, 2, 13, 1.8, 4, "black")], group="floor")
    prop("camera_wall", "Wall of Camera Screens", [el(0, 11, 6, 48, 12.4, 16, "top"), el(0, 0, 14, 48, 11, 15, "grey"), el(0, 0, 6, 1.4, 11, 14, "grey"), el(46.6, 0, 6, 48, 11, 14, "grey"), el(1, 14, 12, 47, 45, 16, "black", north="cams", glow=13), el(18, 12.4, 7, 28, 13.2, 10.6, "beige2", up="keys"), el(33, 12.4, 7.4, 36, 16, 10, "white")], light=9, group="desk")
    prop("press", "Printing Press", [el(0, 0, 3, 48, 14, 29, "grey"), el(1, 14, 5, 15, 27, 27, "light"), el(17, 14, 5, 31, 30, 27, "light"), el(33, 14, 7, 47, 20, 25, "light"), el(3, 16, 4.6, 13, 24, 5, "print_c"), el(19, 16, 4.6, 29, 27, 5, "print_m"), el(34, 20, 9, 46, 21, 23, "paper"), el(2, 4, 2.6, 8, 10, 3, "red")] , group="floor")
    prop("paper_rolls", "Rolls of Paper", [el(0, 0, 2, 16, 11, 14, "paper"), el(0, 1.4, .8, 16, 9.6, 15.2, "paper"), el(-0.0, 4, 6.5, .2, 7, 9.5, "tape"), el(1, 11, 3.6, 15, 20, 12.4, "beige"), el(1, 12.2, 2.4, 15, 18.8, 13.6, "beige")], group="floor")
    prop("paper_stack", "Printed Sheets", [el(0, 0, 1, 16, 3, 15, "pallet"), el(.6, 3, 1.6, 15.4, 12, 14.4, "paper"), el(1.4, 12, 2.2, 14.6, 12.1, 13.8, "print_c", only="up")], group="floor")
    prop("cutter", "Paper Cutter", [el(1, 0, 2, 15, 11, 15, "grey"), el(0, 11, 0, 16, 12.4, 16, "light"), el(0, 12.4, 9, 2, 21, 12, "boiler"), el(14, 12.4, 9, 16, 21, 12, "boiler"), el(0, 19, 8.6, 16, 23, 12.4, "boiler"), el(2, 16, 10, 14, 19, 10.4, "steel")], group="floor")
    prop("exchange", "Telephone Exchange", [el(0, 0, 4, 16, 31.4, 14, "black", north="exchange", south="exchange"), el(0, 31.4, 3.6, 16, 32, 14.4, "steel")], group="rack")
    prop("switchboard", "Switchboard", [el(0, 0, 6, 32, 11, 16, "dark_wood"), el(0, 11, 1, 32, 12.4, 16, "wood"), el(0, 12.4, 10, 32, 31, 16, "dark_wood", north="switchboard")] + [el(3 + 3 * k, 12.4, 4, 3.8 + 3 * k, 14.2, 4.8, "red" if k % 2 else "black") for k in range(9)], group="desk")
    # ---------------- wrong places
    prop("tuft", "Long Grass", [el(0, 0, 8, 16, 10, 8.01, "tuft", rot=("y", 45, [8, 0, 8])), el(0, 0, 8, 16, 10, 8.01, "tuft", rot=("y", -45, [8, 0, 8]))], solid=False, group="flat")
    prop("mower", "Lawn Mower", [el(2, 1.4, 0, 14, 6, 12, "red"), el(5, 6, 3, 11, 10, 9, "black"), el(2.6, 5, 12, 3.6, 6, 27, "steel", rot=("x", -35, [3, 5, 12])), el(12.4, 5, 12, 13.4, 6, 27, "steel", rot=("x", -35, [13, 5, 12]))] + [el(x, 0, z, x + 1.6, 3.6, z + 3.6, "black") for x in (.8, 13.6) for z in (1, 8)], group="floor")
    drape = lambda x0, x1, y, z0, z1: [el(x0, 0, z0, x1, y, z1, "sheet"), el(x0 - .3, 0, z0 + 1.4, x1 + .3, y * .74, z1 - 1.4, "sheet2"), el(x0 + 1.4, 0, z0 - .3, x1 - 1.4, y * .8, z1 + .3, "sheet2")]
    prop("sheet_desk", "Desk under a Sheet", drape(.4, 31.6, 12.6, .6, 15.4) + [el(3, 12.6, 5, 14, 24, 14.6, "sheet"), el(2.6, 12.6, 6, 14.4, 19, 13.8, "sheet2")], group="sheet")
    prop("sheet_chair", "Chair under a Sheet", drape(2, 14, 8.8, 2, 14) + [el(2.6, 8.8, 10.6, 13.4, 18.6, 14, "sheet")], group="sheet")
    prop("sheet_tall", "Something Tall under a Sheet", drape(2.4, 13.6, 27, 3, 13) + [el(5, 27, 5, 11, 30, 11, "sheet")], group="sheet")
    prop("sheet_low", "Something under a Sheet", drape(1, 15, 10, 1, 15) + [el(4, 10, 3, 12, 14, 11, "sheet2")], group="sheet")
    prop("desk_70", "Desk with a Typewriter", [el(0, 11, 0, 32, 12.4, 16, "wood"), el(.6, 0, 1, 10, 11, 15, "wood"), el(1.4, 1, .6, 9.2, 5.4, 1, "dark_wood"), el(1.4, 6, .6, 9.2, 10.4, 1, "dark_wood"), el(30, 0, 1, 31.4, 11, 15, "dark_wood"), el(13, 12.4, 4, 23, 14.4, 13, "olive"), el(13.6, 14.4, 8, 22.4, 17, 13, "olive"), el(13.6, 14.4, 4.4, 22.4, 14.7, 7.6, "black", up="keys"), el(12, 16, 11, 24, 17.4, 12.6, "black"), el(14.4, 17, 11.4, 21.6, 22, 11.8, "paper"),
                                             el(25.6, 12.4, 6, 30, 14.6, 11, "orange"), el(25, 14.6, 7, 30.6, 15.8, 9, "orange")], group="desk")
    prop("chair_orange", "Orange Chair", cyl(8, 8, 1, 1, 7, "white") + cyl(8, 8, 4.4, 0, 1, "white") + [el(2.6, 7, 2.6, 13.4, 9, 13.4, "orange"), el(2.6, 9, 11.8, 13.4, 19, 13.6, "orange"), el(2, 9, 5, 3, 13, 13, "orange"), el(13, 9, 5, 14, 13, 13, "orange")], group="floor")
    prop("lamp_70", "Globe Lamp", cyl(8, 8, 3.4, 0, 1.2, "white") + [el(7.4, 1, 7.4, 8.6, 20, 8.6, "white")] + [el(4, 19, 4, 12, 27, 12, "mustard", glow=14), el(3.2, 20.4, 5, 12.8, 25.6, 11, "mustard", glow=14), el(5, 20.4, 3.2, 11, 25.6, 12.8, "mustard", glow=14)], light=11, group="floor")
    prop("clock_sun", "Sunburst Clock", [el(0, 0, 15.4, 16, 16, 15.5, "sunburst", only="north")], solid=False, group="wall")
    prop("tiny_door", "A Very Small Door", [el(4.4, 0, 14.8, 11.6, 11.4, 16, "white"), el(5, 0, 14.4, 11, 10.8, 15, "wood"), el(9.8, 5, 14, 10.4, 5.8, 14.5, "brass")], solid=False, group="wall")


def O_whole(x0, y0, x1, y1, t, edge):
    return [el(x0, y0, 15, x1, y1, 16, edge), el(x0 + .8, y0 + .8, 14.8, x1 - .8, y1 - .8, 15, edge, north=t)]


def main():
    keep, S.rng = S.rng, np.random.default_rng(1973)
    blocks()
    pictures()
    props()
    save(flat((36, 142, 78), 32, 8), "aid_green")
    S.rng = keep
