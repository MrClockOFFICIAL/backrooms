#!/usr/bin/env python3
"""The Fisher Mill's objects, in detail: machines, tables, chairs, cabinets, tools and fittings, each built from its real parts with round things round, old paint, rust at the
edges, plates and gauges. Every word on them is made up for the mod; there are no company names. It writes over the simpler models tools/make_fisher_mill.py and
tools/make_mill13.py make, so run it after both (and after
tools/make_basement.py):

    python3 tools/make_fisher_mill.py && python3 tools/make_mill13.py && python3 tools/make_mill_objects.py
"""
import json, math, os
import numpy as np
from PIL import Image, ImageDraw, ImageFont
import make_mill13 as M
from make_mill13 import R, BOLD, metal, boards, flat, clouds, noise, over, w

rng = np.random.default_rng(2512); M.rng = rng; M.P.rng = rng
OUT = R + "textures/block/mill/obj/"; os.makedirs(OUT, exist_ok=True)
def T(n): return "backrooms:block/mill/obj/" + n
FONT = lambda s: ImageFont.truetype(BOLD, s)


def save(name, a): Image.fromarray(np.asarray(a, float).clip(0, 255).astype("uint8")).save(OUT + name + ".png", optimize=True)


# ------------------------------------------------------------------ what things are made of (64 pixels to a block)
def materials():
    for n, c, wear, dust in (("iron", (66, 61, 57), .4, .22), ("dark", (42, 40, 38), .25, .2), ("enamel", (112, 122, 114), .3, .24), ("cream", (182, 174, 150), .3, .2), ("blue", (70, 88, 104), .3, .24),
                             ("red", (112, 48, 40), .34, .22), ("galv", (146, 148, 144), .16, .24), ("yellow", (186, 154, 50), .34, .16), ("orange", (178, 158, 52), .4, .2), ("olive", (88, 94, 76), .3, .24),
                             ("brass", (136, 110, 64), .14, .16), ("bare", (128, 122, 114), .3, .16), ("rust", (104, 70, 52), .5, .16), ("green", (58, 88, 70), .3, .2), ("silencer", (134, 72, 58), .34, .2), ("silencer_cap", (164, 84, 62), .2, .16), ("stand_blue", (56, 82, 122), .4, .16), ("motor_grey", (112, 112, 106), .26, .22), ("white", (190, 186, 174), .24, .14),
                             ("cab_grey", (124, 132, 136), .16, .14), ("cab_olive", (76, 74, 54), .3, .16), ("step_red", (140, 50, 48), .38, .2), ("conduit", (128, 126, 118), .28, .2), ("p_main", (124, 48, 38), .26, .18)): save(n, metal(c, 64, wear, dust, False))
    rub = flat((36, 34, 33), 64, .14, 4); save("rubber", over(rub, np.clip(clouds(64, 5) * 1.6 - .6, 0, 1) * .3, (116, 108, 98))); tr = rub.copy(); tr[(np.arange(64) % 8) < 3] *= .55; save("tyre", tr)
    save("wood", boards((108, 84, 62), 64, 4, .35, .3)); save("dark_wood", boards((78, 56, 42), 64, 2, .5, .2)); save("pale_wood", boards((142, 118, 88), 64, 4, .3, .25))
    v = flat((70, 50, 42), 64, .12, 3); k = np.asarray(Image.fromarray((noise(64, 16) * 255).astype("uint8")), float) / 255; v = over(v, (np.abs(k - .5) < .03) * .5, (38, 26, 22)); save("vinyl", v)
    t = clouds(64, 4); torn = over(over(v, (t > .66) * 1., (40, 28, 24)), (t > .69) * 1., (168, 144, 92)); save("vinyl_torn", torn)
    vb = over(flat((44, 58, 92), 64, .14, 4), np.clip(clouds(64, 5) * 1.8 - .9, 0, 1) * .7, (28, 30, 38)); save("vinyl_blue", vb); im = Image.new("RGBA", (64, 64)); q = ImageDraw.Draw(im); q.line([(8, 14), (28, 12), (9, 48), (32, 46)], fill=(206, 206, 198, 255), width=4); q.arc([34, 14, 58, 48], 0, 360, fill=(206, 206, 198, 255), width=4); q.line([(6, 57), (56, 53)], fill=(206, 206, 198, 255), width=3); save("scrawl", np.asarray(im, float))
    yy, xx = np.mgrid[0:64, 0:64]; s = flat((176, 162, 132), 64, .12, 4) * (1 - .12 * ((xx + yy) % 2))[..., None]; s = over(s, np.clip(clouds(64, 4) * 1.7 - .7, 0, 1) * .4, (108, 92, 70)); save("sack", s)
    im = Image.fromarray(s.clip(0, 255).astype("uint8")).resize((128, 128), Image.NEAREST); d = ImageDraw.Draw(im); [d.text((64 - d.textlength(q, font=FONT(z)) / 2, y), q, font=FONT(z), fill=(70, 62, 72)) for q, z, y in (("FISHER", 25, 20), ("FLOUR MILL", 15, 50), ("No. 3", 16, 73))]; d.rectangle([8, 16, 119, 96], outline=(90, 80, 88), width=2); a = np.asarray(im, float); save("sack_print", over(a, np.kron((rng.random((64, 64)) < .3) * 1., np.ones((2, 2))) * .3, (170, 156, 128)))
    for n, c in zip("abcd", ((92, 98, 112), (118, 82, 74), (134, 126, 106), (78, 90, 78))): q = flat(c, 64, .1, 3) * (1 - .1 * ((xx // 1 + yy // 2) % 2))[..., None]; save("cloth_" + n, over(q, np.clip(clouds(64, 4) * 1.7 - .7, 0, 1) * .35, (76, 62, 48)))
    save("den_olive", metal((58, 60, 48), 64, .55, .3, False)); save("bottle", flat((66, 92, 70), 64, .12, 3)); save("brown_glass", flat((86, 58, 36), 64, .12, 3))
    save("fur", flat((118, 88, 60), 64, .3, 16))
    c = flat((150, 120, 84), 64, .08, 3); c[30:33] = (176, 160, 124); save("card", over(c, np.clip(clouds(64, 4) * 1.6 - .6, 0, 1) * .4, (92, 74, 54)))
    save("paper", over(flat((196, 188, 166), 64, .06, 3), np.clip(clouds(64, 4) * 1.6 - .7, 0, 1) * .5, (144, 122, 88))); save("black", np.ones((16, 16, 3)) * (14, 13, 12)); save("bore", np.ones((16, 16, 3)) * (22, 19, 17))
    g = flat((84, 96, 92), 64, .14, 3); g[(xx + yy) % 40 < 5] *= 1.18; save("glass", over(g, np.clip(clouds(64, 4) * 1.5 - .4, 0, 1) * .5, (142, 134, 118)))
    f = metal((92, 100, 106), 64, .2, .26, False); f[::4] *= .5; f[1::4] *= .8; save("fins", f); f = metal((112, 48, 40), 64, .2, .26, False); f[::4] *= .5; f[1::4] *= .8; save("red_fins", f)
    r = flat((138, 134, 126), 64, .1, 5); r[((xx + yy) % 8) < 3] *= .62; save("roll", r)
    gr = flat((96, 90, 84), 64, .1, 4); gr[:, ::6] *= .3; gr[:, 1::6] *= .5; save("teeth", gr)
    tp = metal((104, 100, 94), 64, .3, .2, False); tp[((xx // 4 + yy // 4) % 2 == 0) & (xx % 4 < 3) & (yy % 4 == 1)] *= 1.35; save("tread_plate", tp)
    for n, c, wear in (("p_teal", (62, 108, 114), .24), ("p_green", (52, 94, 74), .26), ("p_cream", (198, 184, 146), .2), ("p_black", (40, 40, 42), .24), ("p_white", (200, 197, 188), .16), ("p_spout", (150, 98, 76), .2), ("p_band", (204, 202, 194), .3)): save(n, metal(c, 64, wear, .14, False))
    n = 64; wh = flat((116, 94, 62), n, .16, 4); g = np.random.default_rng(3)
    im = Image.fromarray(wh.clip(0, 255).astype("uint8")); d = ImageDraw.Draw(im)
    for _ in range(1500): x, y = g.uniform(0, n, 2); a = g.uniform(0, math.tau); q = g.uniform(.62, 1.22); d.line([(x, y), (x + math.cos(a) * 1.6, y + math.sin(a) * 1.6)], fill=tuple(int(v * q) for v in (124, 101, 68)))
    for _ in range(26): x, y = g.uniform(0, n, 2); a = g.uniform(0, math.tau); d.line([(x, y), (x + math.cos(a) * 6, y + math.sin(a) * 6)], fill=(166, 146, 104))
    wh = over(np.asarray(im, float), np.clip(clouds(64, 4) * 1.6 - .7, 0, 1) * .55, (82, 74, 56)); save("wheat", wh); Image.fromarray(wh.clip(0, 255).astype("uint8")).save(R + "textures/block/mill/grain.png")
    rb = metal((160, 104, 62), 64, .2, .2, False); rb *= (.7 + .42 * np.abs(np.sin(np.arange(64) * math.pi / 8)))[:, None, None]; save("ribs", rb); tube_end()
    peg = boards((134, 108, 78), 64, 1, .9, .2); peg[3::8, 3::8] = peg[4::8, 3::8] = peg[3::8, 4::8] = peg[4::8, 4::8] = (34, 26, 20); save("peg", peg)


def tube_end():
    """A motor's fan cover, seen from the end; a label stuck on a pipe; a cloth sleeve; a cane rod; the painted steel of a fallen fire door."""
    n = 64; yy, xx = np.mgrid[0:n, 0:n]; r = np.hypot(xx - 31.5, yy - 31.5); a = metal((108, 108, 102), 64, .2, .2, False); a[(r % 7 < 2.6) & (r > 7)] = (26, 24, 23); a[(np.abs(xx - 31.5) < 2) | (np.abs(yy - 31.5) < 2)] = (96, 96, 90); q = np.dstack([a, (r < 31) * 255.]); save("fan_cover", q)
    s = flat((186, 176, 150), 64, .1, 4) * (.84 + .2 * np.sin(np.arange(64) * math.tau / 21) ** 2)[None, :, None]; save("sleeve", over(s, np.clip(clouds(64, 4) * 1.6 - .6, 0, 1) * .45, (120, 104, 80))); save("cane", boards((142, 112, 74), 64, 8, .4, .15))
    im = Image.fromarray(flat((206, 204, 194), 64, .06, 3).clip(0, 255).astype("uint8")); d = ImageDraw.Draw(im); d.rectangle([4, 6, 59, 20], fill=(96, 92, 128)); [d.line([(6, y), (56 - y % 11, y)], fill=(98, 96, 104)) for y in range(28, 60, 5)]; save("label", over(np.asarray(im, float), np.clip(clouds(64, 4) * 1.6 - .6, 0, 1) * .5, (140, 120, 92)))
    import make_graffiti as G
    G.rng = np.random.default_rng(77); sh = np.asarray(Image.fromarray(M.sheeting(1, 128).clip(0, 255).astype("uint8")).resize((256, 256)), float) * .8; k = Image.fromarray(sh.clip(0, 255).astype("uint8")).convert("RGBA")
    for w_, pal in (("VOK", G.MURAL[1]), ("SN", G.MURAL[4])): k.alpha_composite(G.mural((256, 256), w_, pal))
    k.alpha_composite(G.scrawl((256, 256), "HUSK", (24, 24, 26), area=(110, 170, 130, 50), wide=6)); f = np.asarray(k.convert("RGB"), float).copy(); f *= (.72 + .28 * (np.arange(256) % 16 > 5))[None, :, None]; save("door_paint", f)


# ------------------------------------------------------------------ pictures that go flat on them
def details():
    def blank(col, n=64, wear=.2): return Image.fromarray(metal(col, n, wear, .2, False).clip(0, 255).astype("uint8"))
    def grime(im, k=.35): return over(np.asarray(im.convert("RGB"), float), np.clip(clouds(im.size[0], 4) * 1.6 - .6, 0, 1) * k, (92, 78, 62))
    def dial(n, text, lo=-220, hi=40, at=-200, face=(206, 200, 180)):
        s = 4; im = Image.new("RGBA", (n * s, n * s), (0, 0, 0, 0)); d = ImageDraw.Draw(im); c = n * s / 2; r = c - 1
        d.ellipse([0, 0, 2 * c - 1, 2 * c - 1], fill=(52, 48, 44, 255)); d.ellipse([c * .13, c * .13, c * 1.87, c * 1.87], fill=(*face, 255))
        for k in range(21):
            q = math.radians(lo + (hi - lo) * k / 20); i = .62 if k % 5 == 0 else .7
            d.line([(c + r * i * math.cos(q), c + r * i * math.sin(q)), (c + r * .8 * math.cos(q), c + r * .8 * math.sin(q))], fill=(30, 28, 26, 255), width=s if k % 5 == 0 else s // 2)
        d.text((c, c * 1.42), text, font=FONT(int(n * s * .11)), fill=(40, 36, 32, 255), anchor="mm"); q = math.radians(at)
        d.line([(c - r * .15 * math.cos(q), c - r * .15 * math.sin(q)), (c + r * .66 * math.cos(q), c + r * .66 * math.sin(q))], fill=(126, 26, 22, 255), width=int(s * 1.6)); d.ellipse([c - 7, c - 7, c + 7, c + 7], fill=(40, 38, 36, 255))
        a = np.asarray(im.resize((n, n), Image.LANCZOS), float).copy(); a[..., :3] = over(a[..., :3], np.clip(clouds(n, 4) * 1.6 - .6, 0, 1) * .4, (112, 92, 66)); a[..., 3] = (a[..., 3] > 128) * 255; return a
    save("gauge", dial(64, "PSI")); save("gauge_volts", dial(64, "VOLTS", -150, -30, -150)); save("gauge_weight", dial(64, "LB", -260, 80, -262))
    # a stopped clock
    a = Image.new("RGBA", (256, 256), (0, 0, 0, 0)); d = ImageDraw.Draw(a); d.ellipse([0, 0, 255, 255], fill=(38, 36, 34, 255)); d.ellipse([14, 14, 241, 241], fill=(204, 198, 178, 255))
    for k in range(60):
        q = k * math.pi / 30; d.line([(128 + 96 * math.cos(q), 128 + 96 * math.sin(q)), (128 + 106 * math.cos(q), 128 + 106 * math.sin(q))], fill=(40, 36, 32, 255), width=5 if k % 5 == 0 else 2)
    for k in range(1, 13): q = math.radians(k * 30 - 90); d.text((128 + 80 * math.cos(q), 128 + 80 * math.sin(q)), str(k), font=FONT(24), fill=(36, 33, 30, 255), anchor="mm")
    for q, l, wd in ((math.radians(4.28 * 30 - 90), 48, 9), (math.radians(17 * 6 - 90), 78, 6)): d.line([(128 - 14 * math.cos(q), 128 - 14 * math.sin(q)), (128 + l * math.cos(q), 128 + l * math.sin(q))], fill=(28, 26, 24, 255), width=wd)
    d.ellipse([120, 120, 136, 136], fill=(28, 26, 24, 255)); d.line([(60, 40), (118, 104), (108, 150), (150, 214)], fill=(150, 146, 134, 255), width=2)
    a = np.asarray(a.resize((128, 128), Image.LANCZOS), float).copy(); a[..., :3] = over(a[..., :3], np.clip(clouds(128, 4) * 1.6 - .7, 0, 1) * .5, (120, 98, 68)); a[..., 3] = (a[..., 3] > 128) * 255; save("clock", a)
    # a maker's plate: numbers, and a name that was never anybody's
    def plate(name, lines, col, ink, n=(64, 32)):
        im = blank(col, 64, .1).crop((0, 0, *n)); d = ImageDraw.Draw(im); d.rectangle([1, 1, n[0] - 2, n[1] - 2], outline=ink)
        for x, y in ((3, 3), (n[0] - 4, 3), (3, n[1] - 4), (n[0] - 4, n[1] - 4)): d.point((x, y), fill=(30, 28, 26))
        h = (n[1] - 6) / len(lines)
        for k, t in enumerate(lines): d.text((n[0] / 2, 3 + h * (k + .5)), t, font=FONT(max(6, min(int(h * .95), int(n[0] * 1.45 / max(1, len(t)))))), fill=ink, anchor="mm")
        a = np.asarray(im, float); save(name, over(a, (rng.random(a.shape[:2]) < .12) * .7, (96, 82, 66)))
    plate("plate", ("TYPE 4-R", "No. 02217", "440 V 3 PH"), (148, 138, 108), (34, 30, 26)); plate("plate_red", ("KEEP HANDS", "CLEAR"), (150, 40, 34), (216, 206, 186)); plate("plate_yellow", ("CAUTION", "STARTS WITHOUT", "WARNING"), (196, 160, 46), (24, 22, 20)); plate("plate_tag", ("DO NOT", "START"), (192, 184, 162), (150, 30, 26), (32, 48))
    plate("plate_lid", ("KEEP LID", "CLOSED"), (204, 202, 192), (24, 24, 24)); plate("plate_choke", ("CHOKE-UP", "HOPPER"), (204, 202, 192), (24, 24, 24)); plate("stencil", ("THIS SIDE UP", "LOT 119"), (134, 108, 80), (52, 40, 32))
    lv = metal((108, 112, 106), 64, .2, .2, False)
    for y in range(4, 60, 8): lv[y:y + 3, 6:58] *= .3; lv[y + 3, 6:58] *= 1.25
    save("louvre", lv); rad = metal((58, 55, 52), 64, .3, .3, False); rad[:, ::4] *= .4; rad[::16] *= .7; save("radiator", rad)
    # a control panel: meters, two rows of buttons, switches, tape with writing on it
    im = blank((112, 118, 110), 128, .22).resize((128, 64)); d = ImageDraw.Draw(im)
    for k in range(3): g = Image.fromarray(dial(26, "", -150, -30, -150 + 40 * (k == 1)).astype("uint8"), "RGBA"); im.paste(g, (6 + k * 30, 5), g)
    for k in range(10): x = 8 + k * 11; c = [(120, 34, 28), (56, 92, 62), (166, 136, 44), (70, 66, 62)][int(rng.integers(0, 4))]; d.ellipse([x - 1, 35, x + 7, 43], fill=(40, 38, 36)); d.ellipse([x, 36, x + 6, 42], fill=c); d.rectangle([x, 46, x + 6, 48], fill=(190, 182, 160))
    for k in range(7): x = 10 + k * 16; d.rectangle([x, 52, x + 5, 61], fill=(34, 32, 30)); y = 53 + 4 * int(rng.random() < .5); d.rectangle([x + 1, y, x + 4, y + 3], fill=(156, 150, 138))
    d.rectangle([98, 6, 122, 28], fill=(24, 32, 28)); d.line([(98, 28), (122, 6)], fill=(56, 66, 60)); save("controls", grime(im.resize((128, 128)).resize((128, 64)).resize((128, 64)).resize((128, 128), Image.NEAREST), .4))
    # a sieve frame seen from the side, a window into a machine, paper with typing, a calendar
    s = boards((116, 90, 64), 64, 6, .3, .3); s[:, :4] *= .8; s[:, -4:] *= .8; save("sieves", s)
    im = Image.fromarray(np.asarray(M.over(flat((198, 190, 168), 64, .05, 2), np.clip(clouds(64, 4) * 1.6 - .7, 0, 1) * .5, (146, 124, 90))).clip(0, 255).astype("uint8")); d = ImageDraw.Draw(im)
    for y in range(8, 58, 4): d.line([(6, y), (int(rng.integers(30, 58)), y)], fill=(92, 86, 80))
    save("typed", np.asarray(im, float))
    im = Image.fromarray(flat((200, 192, 170), 128, .05, 2).clip(0, 255).astype("uint8")); d = ImageDraw.Draw(im); d.rectangle([0, 0, 127, 44], fill=(96, 104, 98)); d.polygon([(0, 44), (34, 18), (60, 36), (88, 12), (127, 44)], fill=(66, 74, 68)); d.text((64, 54), "MARCH", font=FONT(13), fill=(120, 34, 28), anchor="mm")
    for k in range(31): d.text((14 + (k + 2) % 7 * 16.5, 70 + (k + 2) // 7 * 13), str(k + 1), font=FONT(8), fill=(46, 42, 38), anchor="mm")
    d.line([(100, 78), (110, 88)], fill=(140, 30, 26), width=2); d.line([(110, 78), (100, 88)], fill=(140, 30, 26), width=2); save("calendar", grime(im, .5))
    # spoked wheels, seen through; six spokes, so four pictures of fifteen degrees go round for ever
    def wheel(turn, col, n=64):
        s = 4; m = n * s; a = Image.new("RGBA", (m, m), (0, 0, 0, 0)); d = ImageDraw.Draw(a); c = m / 2
        d.ellipse([2, 2, m - 3, m - 3], fill=(*col, 255)); d.ellipse([m * .1, m * .1, m * .9, m * .9], fill=(0, 0, 0, 0))
        for k in range(6): q = math.radians(k * 60 + turn); d.line([(c, c), (c + m * .43 * math.cos(q), c + m * .43 * math.sin(q))], fill=(*[int(v * .85) for v in col], 255), width=int(m * .055))
        d.ellipse([c - m * .11, c - m * .11, c + m * .11, c + m * .11], fill=(*[int(v * 1.1) for v in col], 255)); d.ellipse([c - m * .04, c - m * .04, c + m * .04, c + m * .04], fill=(34, 32, 30, 255))
        a = np.asarray(a.resize((n, n), Image.LANCZOS), float).copy(); a[..., 3] = (a[..., 3] > 120) * 255; return a
    for name, col in (("wheel", (92, 86, 80)), ("wheel_red", (124, 50, 42))):
        fr = [wheel(k * 15, col) for k in range(4)]; v = 1 - .35 * clouds(64, 5)[..., None]
        for f in fr: f[..., :3] *= v
        save(name, fr[0]); save(name + "_run", np.concatenate(fr)); w(OUT + name + "_run.png.mcmeta", {"animation": {"frametime": 1}})
    def strip(name, frames): save(name, np.concatenate(frames)); w(OUT + name + ".png.mcmeta", {"animation": {"frametime": 1}})
    roll = np.asarray(Image.open(OUT + "roll.png"), float); strip("roll_run", [np.roll(roll, k * 2, 0) for k in range(4)])
    b = flat((56, 48, 42), 64, .14, 4); b[::16] *= 1.7; b[:, :3] *= .5; b[:, -3:] *= .5; save("belt", b); strip("belt_run", [np.roll(b, -k * 4, 0) for k in range(4)])
    for n, c in (("lamp_off", (54, 18, 15)), ("lamp_on", (222, 58, 36)), ("lamp_green", (30, 52, 36))): a = np.ones((16, 16, 3)) * np.array(c, float); a[3:7, 3:7] *= 1.4; save(n, a)


# ------------------------------------------------------------------ parts
SKIP = {"n": "north", "s": "south", "e": "east", "w": "west", "u": "up", "d": "down"}


def B(x0, y0, z0, x1, y1, z1, t, skip="", rot=None):
    """A box with its picture at life size, taken from wherever on the picture the box stands, so no two parts match."""
    a, b, f = (x0, y0, z0), (x1, y1, z1), {}
    for k, n in SKIP.items():
        if k in skip: continue
        i, j = (0, 1) if k in "ns" else (2, 1) if k in "ew" else (0, 2); wd, hg = min(16, b[i] - a[i]), min(16, b[j] - a[j])
        u = (a[i] * 1.7 + a[j] * .9 + 32) % 16; v = (16 - b[j] if j == 1 else a[j]) + 32; v %= 16
        u, v = min(u, 16 - wd), min(v, 16 - hg); f[n] = {"uv": [round(q, 2) for q in (u, v, u + wd, v + hg)], "texture": "#" + t}
    e = {"from": [round(q, 3) for q in a], "to": [round(q, 3) for q in b], "faces": f}
    if rot: e["rotation"] = {"origin": list(rot[2]) if len(rot) > 2 else [(p + q) / 2 for p, q in zip(a, b)], "axis": rot[0], "angle": rot[1]}
    return e


def C(ax, p, q, r, t, a, b, sides=8, cap=None, ends="ab"):
    """A round bar along an axis, its middle at (p, q) of the other two; its ends closed, a hair apart from each other so they never flicker."""
    out, i = [], "xyz".index(ax); o = [k for k in range(3) if k != i]; h = r * math.tan(math.pi / sides); lo, hi = ("west", "down", "north"), ("east", "up", "south")
    turns = [0] if sides == 4 else [0, 45] if sides == 8 else [0, 22.5, 45, -22.5]
    for n, ang in enumerate(turns):
        for k in range(2):
            j = n * 2 + k; A, D = [0, 0, 0], [0, 0, 0]; A[i], D[i] = a - .012 * j * ("a" in ends), b + .012 * j * ("b" in ends)
            for m, c in ((0, p), (1, q)): g = r if m == k else h; A[o[m]], D[o[m]] = c - g, c + g
            L = min(16, b - a); wd = min(4, 2 * h); s = (j * 16 / sides * 1.0 + r * 3) % (16 - wd); z0 = (a * 1.0 + 32) % (16.001 - L) if L < 16 else 0; f = {}
            for fc in (lo[o[k]], hi[o[k]]):
                up = ax == "y"; f[fc] = {"uv": [round(v, 2) for v in ((s, z0, s + wd, z0 + L) if up else (z0, s, z0 + L, s + wd))], "texture": "#" + t}
                if ax == "z" and o[k] == 1: f[fc].update(uv=[round(v, 2) for v in (s, z0, s + wd, z0 + L)])
            for fc, e in ((lo[i], "a"), (hi[i], "b")):
                if e in ends: f[fc] = {"uv": [3, 3, 3 + min(12, 2 * (r if k == 0 else h)), 3 + min(12, 2 * (h if k == 0 else r))], "texture": "#" + (cap or t)}
            e = {"from": [round(v, 3) for v in A], "to": [round(v, 3) for v in D], "faces": f}
            if ang: org = [8, 8, 8]; org[o[0]], org[o[1]] = p, q; e["rotation"] = {"origin": org, "axis": ax, "angle": ang}
            out.append(e)
    return out


def rod(a, b, r, t, sides=8, ends="", cap=None):
    """A round bar between any two points: it is made lying along x, spun about itself, then swung round to where it goes (the game turns by x, then y, then z)."""
    a, b = np.array(a, float), np.array(b, float); L = float(np.linalg.norm(b - a)); d = (b - a) / L; m = (a + b) / 2; out = []
    for q in C("x", m[1], m[2], r, t, m[0] - L / 2, m[0] + L / 2, sides, cap, ends):
        q["rotation"] = {"origin": [round(float(v), 3) for v in m], "x": q.get("rotation", {}).get("angle", 0), "y": round(math.degrees(math.asin(max(-1, min(1, -d[2])))), 3), "z": round(math.degrees(math.atan2(d[1], d[0])), 3)}; out.append(q)
    return out


def bent(pts, r, t, sides=8, lap=.35, cap=None):
    """A pipe or a cable along a line of points."""
    out = []
    for k, (a, b) in enumerate(zip(pts, pts[1:])):
        a, b = np.array(a, float), np.array(b, float); d = (b - a) / np.linalg.norm(b - a); out += rod(a - d * lap * r * (k > 0), b + d * lap * r * (k < len(pts) - 2), r, t, sides, ("a" if k == 0 else "") + ("b" if k == len(pts) - 2 else "") if cap else "", cap)
    return out


def sag(a, b, down, n=6): return [tuple(np.array(a, float) + (np.array(b, float) - np.array(a, float)) * k / n - np.array((0, down * 4 * (k / n) * (1 - k / n), 0))) for k in range(n + 1)]


def ring(ax, p, q, r, at, n=6, s=.35, t="dark"):
    """Bolts round a flange."""
    pts = [(p + r * math.cos(k * math.tau / n + .4), q + r * math.sin(k * math.tau / n + .4)) for k in range(n)]
    return bolts({"z": "n", "x": "w", "y": "u"}[ax], [(x, y) if ax == "z" else (y, x) if ax == "x" else (x, y) for x, y in pts], at, t, s)


def D(face, u0, y0, u1, y1, at, t, uv=(0, 0, 16, 16), both=False):
    """A flat picture on a face: u along x (or z on the east and west faces), or x and z for up and down."""
    a, b = {"n": ((u0, y0, at), (u1, y1, at)), "s": ((u0, y0, at), (u1, y1, at)), "e": ((at, y0, u0), (at, y1, u1)), "w": ((at, y0, u0), (at, y1, u1)), "u": ((u0, at, y0), (u1, at, y1)), "d": ((u0, at, y0), (u1, at, y1))}[face]
    f = {SKIP[face]: {"uv": list(uv), "texture": "#" + t}}
    if both: f[SKIP[{"n": "s", "s": "n", "e": "w", "w": "e", "u": "d", "d": "u"}[face]]] = {"uv": [uv[2], uv[1], uv[0], uv[3]], "texture": "#" + t}
    return {"from": list(a), "to": list(b), "faces": f}


def bolts(face, pts, at, t="dark", s=.35):
    d = .3; out = []
    for u, y in pts:
        a, b = {"n": ((u - s, y - s, at - d), (u + s, y + s, at)), "s": ((u - s, y - s, at), (u + s, y + s, at + d)), "e": ((at, y - s, u - s), (at + d, y + s, u + s)), "w": ((at - d, y - s, u - s), (at, y + s, u + s)), "u": ((u - s, at, y - s), (u + s, at + d, y + s))}[face]
        out.append(B(*a, *b, t, {"n": "s", "s": "n", "e": "w", "w": "e", "u": "d"}[face]))
    return out


def funnel(cx, cz, y1, h1, y0, h0, t, n=9, round_=False):
    out = []
    for k in range(n):
        a, b = y0 + (y1 - y0) * k / n, y0 + (y1 - y0) * (k + 1) / n; h = h0 + (h1 - h0) * (k + .5) / n
        out += C("y", cx, cz, h, t, a, b, 8, ends="ab" if k in (0, n - 1) else "a") if round_ else [B(cx - h, a, cz - h, cx + h, b, cz + h, t, "u" if k < n - 1 else "")]
    return out


def handwheel(ax, p, q, r, at, t, pic="wheel"):
    """A spoked wheel: a round rim, and the spokes on a see-through picture."""
    h = r * .13; s = 16 if r > 3 else 8
    rim = C(ax, p, q, r, t, at - h, at + h, s, ends=""); face = {"x": "e", "y": "u", "z": "s"}[ax]
    return rim + [D(face, *((q - r, p - r, q + r, p + r) if ax == "x" else (p - r, q - r, p + r, q + r)), at, pic, both=True)]


def sack(x, y, z, sx=8, sz=6.4, h=3.6, turn=0, pr=True):
    """A full sack lying down: soft in the middle, ears at the corners, a sewn end."""
    o = [x + sx / 2, y, z + sz / 2]; r = ("y", turn, o) if turn else None
    e = [B(x + .3, y, z + .5, x + sx - .3, y + h * .8, z + sz - .5, "sack", "d", r), B(x + .9, y + .25, z, x + sx - .9, y + h * .62, z + sz, "sack", "", r), B(x + 1.1, y + h * .8, z + 1.1, x + sx - 1.1, y + h, z + sz - 1.1, "sack", "d", r),
         B(x - .3, y + .8, z + .9, x + .3, y + h * .55, z + sz - .9, "sack", "e", r), B(x + sx - .3, y + .8, z + .9, x + sx + .3, y + h * .55, z + sz - .9, "sack", "w", r)]
    if pr: d = D("u", x + 1.6, z + 1.2, x + sx - 1.6, z + sz - 1.2, y + h + .03, "sack_print"); e.append(dict(d, rotation={"origin": o, "axis": "y", "angle": turn}) if turn else d)
    return e


# ------------------------------------------------------------------ the machines (front to the north)
def roller_mill(run=False):
    """A double roller stand: a cast body on feet, the rolls behind a slot, a hood with little doors, the glass feed pipe on top, the drive behind a round guard."""
    x = "_run" if run else ""
    e = [B(1.2, 0, 1.6, 4, .9, 14.4, "iron"), B(12, 0, 1.6, 14.8, .9, 14.4, "iron"), B(1.8, .9, 2.8, 14.2, 5, 13.2, "enamel", "d"), B(1.5, 5, 2.4, 14.5, 5.7, 13.6, "enamel"), B(1.8, 5.7, 2.8, 3, 9.2, 13.2, "enamel"), B(13, 5.7, 2.8, 14.2, 9.2, 13.2, "enamel"), B(3, 5.7, 5, 13, 9.2, 13, "black", "s"), B(1.5, 9.2, 2.4, 14.5, 10, 13.6, "enamel"),
         B(2.4, 10, 3.4, 13.6, 12.6, 12.6, "enamel", "d"), B(3.4, 12.6, 4.4, 12.6, 13.4, 11.6, "enamel", "d"), B(3, 5.7, 12.6, 13, 9.2, 13.2, "enamel")]
    for k in (0, 1): e += [B(2.6 + k * 5.5, 1.3, 2.4, 7.9 + k * 5.5, 4.6, 2.9, "enamel", "s"), B(4.6 + k * 5.5, 2.7, 1.9, 6 + k * 5.5, 3.1, 2.4, "bare")] + [B(2.9 + k * 5.4, 10.4, 3, 7.7 + k * 5.4, 12.2, 3.5, "enamel", "s"), D("n", 3.4 + k * 5.4, 10.7, 7.2 + k * 5.4, 11.9, 2.97, "glass")]
    e += C("x", 8, 3.7, 1.05, "roll" + x, 3, 13, ends="") + C("x", 6.5, 4.7, .95, "roll" + x, 3, 13, ends="") + [B(3, 8.9, 2.7, 13, 9.2, 3.6, "bare")]
    e += C("y", 8, 8, 1.8, "glass", 13.6, 16, 16) + C("y", 8, 8, 2.2, "brass", 13.3, 13.9, 16) + C("y", 8, 8, 2.1, "brass", 15.5, 16, 16)
    e += C("x", 6, 8.4, 4.8, "enamel", 14.5, 15.4, 16) + C("x", 6, 8.4, 5, "iron", 14.4, 14.7, 16) + C("x", 6, 8.4, 1.1, "bare", 15.4, 16) + handwheel("x", 6, 8.4, 3.4, .7, "iron", "wheel" + x) + C("x", 6, 8.4, .7, "bare", .1, 1.8)
    for q in (2.4, 13.6): e += handwheel("z", q, 7.4, 1.5, 1.6, "bare", "wheel") + C("z", q, 7.4, .35, "bare", 1.4, 2.8, 4)
    return e + [D("n", 6, 9.3, 10, 9.95, 2.36, "plate"), D("n", 6.6, 5.05, 9.4, 5.65, 2.36, "plate_red")] + bolts("u", [(1.8, 2.2), (14.2, 2.2), (1.8, 13.8), (14.2, 13.8)], .9) + bolts("n", [(2.4, 5.35), (5, 5.35), (11, 5.35), (13.6, 5.35)], 2.4)


def blower():
    """As in the blower room: a lobe blower and its motor side by side on a blue steel stand, the pipe coming out underneath, the silencer going up."""
    e = [B(x, 0, z, x + .5, 6.2, z + 1.5, "stand_blue", "u") for x in (1, 14.5) for z in (2.6, 12.4)] + [B(x, 0, z, x + 1.5, 6.2, z + .5, "stand_blue", "u") for x in (1, 13.5) for z in (2.6, 13.4)] + [B(.8, 0, 2.3, 2.8, .25, 4.3, "stand_blue"), B(13.2, 0, 2.3, 15.2, .25, 4.3, "stand_blue"), B(.8, 0, 12.1, 2.8, .25, 14.1, "stand_blue"), B(13.2, 0, 12.1, 15.2, .25, 14.1, "stand_blue")]
    e += [B(1, 6.2, 2.6, 15, 6.6, 13.9, "iron"), B(1, 5, 2.6, 15, 6.2, 3, "stand_blue", "u"), B(1, 5, 13.5, 15, 6.2, 13.9, "stand_blue", "u"), B(1, 5, 3, 1.4, 6.2, 13.5, "stand_blue", "uns"), B(14.6, 5, 3, 15, 6.2, 13.5, "stand_blue", "uns")]
    e += [B(1.8, 6.6, 4, 8.2, 7.4, 12, "dark")] + C("z", 5, 9.4, 2.9, "dark", 4.4, 11.6, 16) + C("z", 5, 9.4, 3.2, "iron", 3.7, 4.5, 16) + C("z", 5, 9.4, 3.2, "iron", 11.5, 12.2, 16) + C("z", 5, 9.4, 1.5, "bare", 3.2, 3.8, 8) + ring("z", 5, 9.4, 2.5, 3.7, 8, .28, "bare") + [B(2.6, 11.6, 5, 7.4, 13, 10.6, "dark", "d"), D("n", 3.8, 7.2, 6.2, 8.2, 3.66, "plate")]
    e += C("y", 5, 7.8, 1.5, "iron", 13, 16) + C("y", 5, 7.8, 2.3, "iron", 13, 13.6, 16) + C("y", 5, 7.8, 2.3, "silencer", 15.4, 16, 16) + bent([(5, 6.4, 8), (5, 3.6, 8), (6.2, 2.2, 8), (9, 2, 8), (16, 2, 8)], 1.35, "rust")
    e += [B(9.4, 6.6, 5, 13.8, 7.2, 11.4, "motor_grey")] + C("z", 11.6, 9.6, 2.7, "fins", 4.6, 11, 16) + C("z", 11.6, 9.6, 2.85, "motor_grey", 3.4, 4.6, 16) + [D("n", 8.9, 6.9, 14.3, 12.3, 3.37, "fan_cover")] + C("z", 11.6, 9.6, 2.5, "motor_grey", 11, 12, 16) + [B(10.4, 11.8, 6.4, 12.8, 13.2, 9.4, "motor_grey"), D("e", 6, 8.8, 9.4, 10.4, 14.45, "plate")]
    return e + bent([(11.6, 13, 8), (11.6, 14.4, 8), (12.4, 15.2, 8.6), (13, 16, 9)], .35, "rubber", 4)


def sifter(run=False):
    """A plansifter: a tall white cabinet hung from a frame on four canes, clamps down its doors, cloth sleeves under it."""
    e = [B(.4, 15.2, .8, 15.6, 16, 2, "iron"), B(.4, 15.2, 14, 15.6, 16, 15.2, "iron"), B(.4, 15.2, 2, 1.6, 16, 14, "iron", "ns"), B(14.4, 15.2, 2, 15.6, 16, 14, "iron", "ns"), B(1.8, 3.6, 2, 14.2, 13.6, 14, "white"), B(1.4, 3.2, 1.6, 14.6, 4, 14.4, "iron"), B(1.4, 13.2, 1.6, 14.6, 13.9, 14.4, "iron"), B(6.2, 13.9, 6.2, 9.8, 14.8, 9.8, "dark")]
    for x in (2.2, 8.2): e += [B(x, 4.4, 1.5, x + 5.6, 12.8, 2.1, "white", "s"), B(x + .5, 5, 1.35, x + 5.1, 12.2, 1.6, "white", "s"), B(x + 2.3, 7.8, .9, x + 3.3, 8.6, 1.4, "dark")] + [B(x + q, y, .95, x + q + .7, y + 1, 1.5, "bare") for q in (.2, 4.7) for y in (5.4, 10.8)]
    for x in (1, 15):
        for z in (2.6, 13.4): e += C("y", x, z, .32, "cane", 2.4, 15.4, 8) + C("y", x, z, .32, "cane", 2.6, 15.3, 4) + [B(x - .55, 3, z - .55, x + .55, 4.2, z + .55, "dark"), B(x - .55, 14.4, z - .55, x + .55, 15.2, z + .55, "dark")]
    for x in (4.4, 8, 11.6): e += C("y", x, 5.4, 1, "sleeve", 0, 3.3) + C("y", x, 5.4, 1.15, "iron", 2.5, 2.9) + C("y", x, 10.8, 1, "sleeve", 0, 3.3)
    e += [D("n", 3.4, 12.85, 5.6, 13.15, 1.56, "plate"), D("w", 5, 9.6, 9, 11.4, 1.76, "plate"), D("n", 9.4, 9.2, 12.8, 10.8, 1.32, "plate_yellow")]
    if run: e += [B(15.2, 4, 6, 16, 12, 10, "belt_run")]
    return e


def gearbox():
    e = [B(1, 0, 2.6, 13, 1, 13.4, "iron"), B(1.6, 1, 3.4, 10.6, 7, 12.6, "enamel", "d"), B(1.2, 5.4, 3, 11, 6.4, 13, "enamel"), B(2.2, 7, 4, 10, 9.4, 12, "enamel", "d"), B(3.4, 9.4, 5.2, 8.8, 10.4, 10.8, "enamel", "d"), B(4.8, 10.4, 6.6, 7.4, 11.2, 9.4, "iron", "d")]
    for z in (4.6, 8, 11.4): e.append(B(1.3, 1, z - .4, 1.6, 5.4, z + .4, "enamel", "e"))
    e += C("x", 6, 8, 5.6, "teeth", 11.4, 13, 16, cap="iron") + C("x", 6, 8, 1.5, "bare", 13, 14) + C("x", 6, 8, .9, "bare", 14, 16) + C("x", 6, 8, 2, "iron", 10.6, 11.4) + C("x", 4.4, 5, .8, "bare", 0, 1.6)
    return e + bolts("u", [(2.8, 4.6), (9.4, 4.6), (2.8, 11.4), (9.4, 11.4)], 9.4) + bolts("n", [(2.4, 5.9), (5, 5.9), (7.4, 5.9), (9.8, 5.9)], 3) + C("z", 8.6, 3, .9, "brass", 3, 3.5, ends="a", cap="glass") + [D("n", 3.2, 2.2, 6.6, 3.9, 3.37, "plate"), B(12.9, 1, 4.6, 13.2, 1.4, 11.4, "dark")]


def tank():
    e = C("y", 8, 8, 5.1, "red", 0, 16, 16, ends="ab")
    for y in (.4, 7.6, 14.8): e += C("y", 8, 8, 5.35, "iron", y, y + .8, 16)
    return e + [B(7.5, 1.2, 2.6, 8.5, 14.8, 3, "red", "s"), D("n", 6.6, 5, 9.4, 6.4, 2.55, "plate")] + C("z", 5.4, 11.6, 1.2, "brass", 1.7, 3.4, ends="a", cap="brass") + [D("n", 4.3, 10.5, 6.5, 12.7, 1.62, "gauge")] + C("x", 3.4, 8, 1, "rust", 12.8, 15)


def hopper():
    """White, with a hinged lid and its two signs, as on the hopper floor."""
    e = funnel(8, 8, 11, 5.8, 4.8, 1.8, "white", 12, True) + C("y", 8, 8, 6, "white", 11, 14.6, 16) + C("y", 8, 8, 6.4, "iron", 14.3, 14.9, 16) + C("y", 8, 8, 6.2, "green", 14.9, 15.5, 16) + C("y", 8, 8, 4.6, "green", 15.5, 15.8, 16)
    e += [B(7.2, 15.5, 2.2, 8.8, 16, 5, "yellow"), B(6, 14.4, 13.6, 10, 15.8, 14.8, "iron"), B(5.9, 4, 5.9, 10.1, 4.9, 10.1, "iron"), B(4, 4.3, 7.2, 6, 4.6, 8.8, "bare"), B(3, 4, 7, 4, 4.9, 9, "red")]
    for a in (45, 135, 225, 315): c, z = 8 + 6.6 * math.cos(math.radians(a)), 8 + 6.6 * math.sin(math.radians(a)); e += [B(c - .5, 0, z - .5, c + .5, 13.6, z + .5, "iron", "u"), B(c - 1, 0, z - 1, c + 1, .3, z + 1, "iron")]
    return e + C("y", 8, 8, 1.6, "white", 0, 4) + C("y", 8, 8, 2, "iron", 1.4, 2) + [D("n", 3.6, 12.6, 8, 14.2, 1.94, "plate_choke"), D("n", 6.4, 11, 11.4, 12.7, 1.9, "plate_lid")]


def panel():
    e = [B(3, 2, 12.6, 13, 14, 16, "enamel", "s"), B(2.7, 1.7, 12.2, 13.3, 14.3, 12.7, "enamel"), B(3.4, 2.4, 11.9, 12.6, 13.6, 12.2, "enamel", "s"), D("n", 4.2, 3.2, 8.2, 6, 11.87, "louvre", (2, 1, 14, 9)), D("n", 4.6, 7.2, 8.6, 9.2, 11.87, "plate_yellow"), D("n", 9.2, 10.2, 11.8, 12.8, 11.86, "gauge_volts")]
    e += [B(2.6, y, 11.8, 3.2, y + 1.4, 12.8, "bare") for y in (3.4, 11.2)] + [B(11, 6.4, 11.4, 11.8, 9, 11.9, "dark"), B(11.1, 7.4, 10.9, 11.7, 8.8, 11.4, "bare")]
    for k, l in enumerate(("lamp_off", "lamp_green", "lamp_off")): e += [B(4.5 + k * 1.4, 11.2, 11.5, 5.4 + k * 1.4, 12.1, 11.9, l, "s")]
    return e + C("y", 5.6, 14.4, .55, "galv", 14, 16, ends="") + C("y", 8, 14.4, .55, "galv", 14, 16, ends="") + C("y", 10.4, 14.4, .55, "dark", 14, 16, ends="") + [B(4.8, 14, 13.6, 11.2, 14.5, 15.2, "iron")]


def purifier(run=False):
    """A purifier: a long wooden sieve box with windows you could look in by, an iron hood, sleeves under it to carry the middlings off."""
    e = [B(0, 5, 2.6, 16, 9.6, 13.4, "dark_wood", ""), B(0, 9.4, 2.1, 16, 10.1, 13.9, "wood"), B(0, 4.5, 2.1, 16, 5.1, 13.9, "wood"), B(.6, 10.1, 3, 15.4, 11.8, 13, "enamel", "d"), B(1.6, 11.8, 4.4, 14.4, 12.8, 11.6, "enamel", "d")]
    for x in (.7, 5.8, 10.9): e += [B(x, 5.5, 2.2, x + 4.5, 9.1, 2.7, "wood", "s"), D("n", x + .5, 5.9, x + 4, 8.7, 2.17, "glass"), B(x + 1.8, 8.75, 1.8, x + 2.7, 9.15, 2.3, "brass"), D("s", x + .5, 5.9, x + 4, 8.7, 13.43, "sieves")]
    for x in (3, 8, 13): e += funnel(x, 8, 4.5, 2.3, 2.6, 1.1, "galv", 4) + C("y", x, 8, .95, "sleeve", 0, 2.7)
    for x in (.3, 14.7): e += [B(x, 0, z, x + 1, 4.5, z + 1, "iron", "u") for z in (2.6, 12.4)] + [B(x, 1, 3.6, x + 1, 1.6, 12.4, "iron", "ns")]
    e += C("y", 8, 8, 2, "galv", 12.8, 16, 16) + C("y", 8, 8, 2.5, "iron", 12.8, 13.4, 16) + ring("y", 8, 8, 2.2, 13.4, 6, .2) + handwheel("z", 13.2, 11, 1.2, 2.5, "red", "wheel_red") + [D("n", 2, 10.5, 5.4, 11.6, 2.96, "plate")]
    if run: e += [B(15.3, 5, 6, 16, 13, 10, "belt_run")]
    return e


def bag_packer(run=False):
    e = [B(2, 0, 2, 14, .7, 14, "tread_plate"), B(2.6, .7, 11, 4, 16, 12.8, "iron", "d"), B(12, .7, 11, 13.4, 16, 12.8, "iron", "d"), B(3, 13.4, 3.4, 13, 16, 13, "enamel"), B(4, 8.4, 11.4, 12, 9.4, 12.4, "iron")] + funnel(8, 7.6, 13.4, 4.2, 9.6, 1.8, "enamel", 6)
    e += C("y", 8, 7.6, 1.7, "bare", 7.4, 9.6) + C("y", 8, 7.6, 2.3, "iron", 7.6, 8.3) + [B(9.8, 7.7, 7, 12.4, 8.2, 8.2, "red"), B(4.6, .7, 4.2, 11.4, 6.2, 11, "sack", "d"), B(5.2, 6.2, 5, 10.8, 7.2, 10.2, "sack", "d"), B(6.4, 7.2, 6.2, 9.6, 7.9, 9, "sack", "d"), B(4.2, 1.2, 5, 11.8, 5.2, 10.2, "sack", "ud"), D("n", 5.4, 1.4, 10.6, 5.6, 4.16, "sack_print")]
    e += C("z", 11.2, 14.6, 1.5, "dark", 2.7, 3.5, 8, ends="a") + [D("n", 9.8, 13.2, 12.6, 16, 2.6, "gauge_weight"), D("n", 4, 14, 7.6, 15.6, 3.37, "plate_red"), B(6.6, .7, 2, 9.4, 1.4, 3.6, "red")]
    if run: e += [B(13.4, 5, 10, 14.2, 13, 13, "belt_run")]
    return e


def motor(run=False):
    x = "_run" if run else ""
    e = [B(2.4, 0, 3.2, 13.6, 1, 5.4, "iron"), B(2.4, 0, 10.6, 13.6, 1, 12.8, "iron"), B(4, 1, 4, 12, 2.6, 12, "blue", "d")] + C("x", 5.6, 8, 3.7, "fins", 4, 12, 16) + C("x", 5.6, 8, 3.4, "blue", 2.8, 4, 16) + C("x", 5.6, 8, 3.4, "blue", 12, 13.2, 16) + C("x", 5.6, 8, 2, "blue", 2.2, 2.8) + C("x", 5.6, 8, .7, "bare", 13.2, 16)
    e += handwheel("x", 5.6, 8, 2.8, 14.9, "iron", "wheel" + x) + [B(6, 8.8, 6, 10, 10.8, 10, "blue", "d"), B(5.7, 10.4, 5.7, 10.3, 10.9, 10.3, "blue"), D("n", 6, 4.8, 10, 6.6, 4.27, "plate")] + C("z", 9.6, 8, .5, "dark", 10, 13, 4) + bolts("u", [(3.2, 4.2), (12.8, 4.2), (3.2, 11.8), (12.8, 11.8)], 1)
    if run: e += [B(14.4, 5.6, 5.4, 15.4, 16, 5.6, "belt_run"), B(14.4, 5.6, 10.4, 15.4, 16, 10.6, "belt_run")]
    return e


def elevator():
    e = [B(3.4, .1, 4.4, 12.6, 15.9, 11.6, "galv", "ud")] + [B(x, .1, z, x + 1, 15.9, z + 1, "iron") for x in (3, 12) for z in (4, 11)] + [B(2.6, y, 3.6, 13.4, y + .9, 12.4, "iron") for y in (0, 15.1)]
    e += [B(5, 4.6, 3.9, 11, 11.4, 4.4, "enamel", "s"), D("n", 6, 7.4, 10, 10.2, 3.87, "glass"), D("n", 6.4, 5.2, 9.6, 6.6, 3.87, "plate_red"), B(4.7, 5.4, 3.7, 5.3, 6.6, 4.4, "bare"), B(4.7, 9.4, 3.7, 5.3, 10.6, 4.4, "bare"), B(10.8, 7.6, 3.4, 11.4, 8.4, 4.4, "brass")]
    return e + bolts("n", [(x, y) for x in (3.5, 12.5) for y in (3, 13)], 4) + bolts("n", [(5, .45), (8, .45), (11, .45), (5, 15.55), (8, 15.55), (11, 15.55)], 3.6)


def dust_collector():
    e = C("y", 8, 8, 5, "galv", 8.6, 15.4, 16) + C("y", 8, 8, 5.3, "iron", 15, 16, 16) + C("y", 8, 8, 5.3, "iron", 8.2, 9, 16) + funnel(8, 8, 8.4, 4.8, 3.4, 1.5, "galv", 7, True) + C("y", 8, 8, 1.4, "galv", 0, 3.4) + C("y", 8, 8, 1.8, "iron", 2.6, 3.3)
    e += [B(0, 11.2, 3.4, 6, 14.6, 6.6, "galv"), B(0, 10.8, 3, .8, 15, 7, "iron")] + [B(x, 0, z, x + .8, 9, z + .8, "iron", "u") for x, z in ((2.6, 2.6), (12.6, 2.6), (2.6, 12.6), (12.6, 12.6))] + [B(3.4, 7.7, z, 12.6, 8.4, z + .7, "iron", "ew") for z in (2.65, 12.65)] + [B(x, 7.7, 3.4, x + .7, 8.4, 12.6, "iron", "ns") for x in (2.65, 12.65)]
    return e + [D("n", 7, 10.6, 10, 12, 2.96, "plate"), B(6, 9.6, 2.8, 6.8, 14.4, 3.2, "iron", "s")]


def scale():
    e = [B(1, .5, 1, 15, 1.6, 12, "tread_plate"), B(.8, .2, .8, 15.2, .9, 12.2, "iron"), B(4, 0, 11.6, 14, 1.8, 15, "iron")] + C("y", 9, 13.4, .9, "enamel", 1.8, 10.4) + C("y", 9, 13.4, 1.4, "iron", 1.8, 2.8) + C("z", 9, 12.8, 3.4, "enamel", 12, 14.8, 16) + C("z", 9, 12.8, 3.7, "iron", 11.7, 12.3, 16, ends="b")
    e += [D("n", 5.8, 9.6, 12.2, 16, 11.66, "gauge_weight"), D("n", 7.4, 4.6, 10.6, 6.2, 12.4, "plate"), B(5.4, 9, 13, 12.6, 9.6, 13.8, "iron")]
    for x in (2, 14): e += C("x", .9, 14, .9, "rubber", x - .5, x + .5)
    return e


def belt_wheel(run=False):
    x = "_run" if run else ""
    e = C("z", 8, 8.6, 6.9, "iron", 6.8, 9.2, 16, ends="") + C("z", 8, 8.6, 6.3, "dark", 6.9, 9.1, 16, ends="") + [D("s", 1.1, 1.7, 14.9, 15.5, 8.5, "wheel" + x, both=True), D("s", 1.1, 1.7, 14.9, 15.5, 7.5, "wheel" + x, both=True)] + C("z", 8, 8.6, .9, "bare", 3.6, 12.4) + C("z", 8, 8.6, 1.8, "iron", 6.4, 9.6)
    for z in (4.2, 10.2): e += [B(4, 0, z, 12, 1, z + 1.6, "iron"), B(6.6, 1, z + .2, 9.4, 7.2, z + 1.4, "enamel", "d"), B(6.2, 7.2, z, 9.8, 10, z + 1.6, "enamel"), B(5.2, 1, z + .5, 6.6, 3.6, z + 1.1, "enamel", "d"), B(9.4, 1, z + .5, 10.8, 3.6, z + 1.1, "enamel", "d")]
    return e + [B(.95, 8.6, 7, 1.15, 16, 9, "belt" + x), B(14.85, 8.6, 7, 15.05, 16, 9, "belt" + x), D("n", 6.8, 7.7, 9.2, 8.9, 4.16, "plate")]


# ------------------------------------------------------------------ stores and tools
def pipes(rows):
    e = []
    for y, z, r, t, a, b in rows: e += C("x", y, z, r, t, a, b, 8, cap="bore")
    return e


def upright(x, z, h=16): return [B(x, 0, z, x + 1, h, z + .3, "iron"), B(x + (0 if x < 8 else .7), 0, z, x + (.3 if x < 8 else 1), h, z + 1, "iron")] + bolts("n", [(x + .5, y) for y in (3, 9, 14)], z, "black", .18)


def pipe_rack():
    e = [q for x in (0, 15) for z in (2, 13) for q in upright(x, z)] + [B(0, y, 2, 1, y + .8, 14, "iron", "") for y in (3.6, 9.6)] + [B(15, y, 2, 16, y + .8, 14, "iron") for y in (3.6, 9.6)] + [B(0, 15.2, 2, 16, 16, 2.8, "iron"), B(0, 15.2, 13.2, 16, 16, 14, "iron")]
    return e + pipes([(5.6, 4.2, 1.2, "rust", 0, 15.6), (5.4, 6.8, 1, "galv", .6, 16), (5.6, 9.2, 1.2, "rust", 0, 16), (5.2, 11.4, .8, "cream", 0, 14.8), (7.4, 5.6, .9, "rust", .4, 15.2), (11.5, 4.4, 1.1, "galv", 0, 16), (11.3, 6.9, .9, "green", 0, 15.4), (11.6, 9.4, 1.2, "rust", .8, 16), (11.1, 11.7, .7, "bare", 0, 16), (13.2, 5.7, .8, "bare", 0, 14)]) + [B(1, 0, 4, 15, 1.6, 6, "wood"), B(1.4, 0, 9, 14, 1.4, 11, "wood")]


def spanner(x, y0, y1, z, t="bare", s=1): return [B(x - .45, y0 + 1, z - .5, x + .45, y1 - 1, z, t, "s"), B(x - 1.1 * s, y1 - 1.4, z - .6, x - .35, y1 + .3, z, t, "s"), B(x + .35, y1 - 1.4, z - .6, x + 1.1 * s, y1 + .3, z, t, "s"), B(x - .9, y0, z - .6, x + .9, y0 + 1.2, z, t, "s")]


def tool_rack():
    e = [B(0, 1, 15.2, 16, 15, 16, "peg"), B(0, 14.4, 14.9, 16, 15.2, 16, "wood"), B(0, .8, 14.9, 16, 1.6, 16, "wood")]
    e += spanner(1.8, 5, 13, 15.2) + spanner(4, 7, 13, 15.2, "bare", .8) + spanner(5.8, 8.4, 13, 15.2, "iron", .7)
    e += [B(8, 4, 14.6, 8.8, 11.4, 15.2, "pale_wood", "s"), B(6.9, 11.2, 14.2, 9.4, 12.8, 15.2, "iron", "s"), B(9.4, 11.6, 14.4, 10.4, 12.4, 15.1, "iron", "s")]                                 # a hammer
    e += [B(11.6, 9.6, 14.9, 15.4, 11.6, 15.1, "bare", "s"), B(11.2, 11, 14.5, 13.2, 13.4, 15.2, "pale_wood", "s"), B(11.9, 11.7, 14.45, 12.5, 12.7, 15.2, "peg", "s"), B(12.4, 7, 14.9, 15.2, 9.6, 15.1, "bare", "s"), B(13.2, 4.6, 14.9, 15, 7, 15.1, "bare", "s")]      # a saw
    for x, c in ((10.2, "red"), (11.4, "yellow")): e += C("y", x, 14.8, .42, c, 5.6, 7.8) + C("y", x, 14.8, .18, "bare", 2.6, 5.6, 4)
    return e + [B(x - .15, y, 14.5, x + .15, y + .3, 15.2, "bare", "s") for x, y in ((1.8, 13.4), (4, 13.4), (5.8, 13.4), (8.4, 13), (12.4, 13.6))] + [B(2, 2, 14.2, 6.6, 3.8, 15.2, "red", "s"), B(2.4, 3.6, 14.4, 6.2, 3.85, 15.1, "black", "s")]


def workbench():
    e = [B(0, 12.4, z, 16, 14, z + 3.1, "wood") for z in (0, 3.2, 6.4, 9.6, 12.8)] + [B(.6, 11.2, 1, 15.4, 12.4, 2.2, "dark_wood", "u"), B(.6, 11.2, 13.8, 15.4, 12.4, 15, "dark_wood", "u")]
    for x in (.8, 13.2):
        for z in (.8, 13.2): e.append(B(x, 0, z, x + 2, 12.4, z + 2, "dark_wood", "u"))
        e += [B(x + .4, 3.4, 2.8, x + 1.6, 4.6, 13.2, "dark_wood", "ns")]
    e += [B(1, 4.6, 1.6, 15, 5.2, 14.4, "wood")] + [B(4.4, 9.6, 1, 11.2, 12, 1.6, "wood", "s"), B(7, 10.5, .4, 8.6, 11, 1, "iron")]
    # a vice
    e += [B(1.4, 14, 1.2, 5, 14.7, 5, "iron"), B(1.8, 14.7, 2.6, 4.6, 15.8, 4.4, "iron"), B(1.6, 15.8, 2.6, 4.8, 16.6, 3.3, "bare"), B(1.6, 14.6, .8, 4.8, 16.6, 1.6, "iron"), B(2.6, 14.9, -.2, 3.8, 15.6, 2.6, "bare")] + C("x", 15.2, -.4, .22, "bare", 1.4, 5, 4)
    e += [B(7.6, 14, 9, 14.6, 16.4, 13, "red"), B(7.4, 16.4, 8.8, 14.8, 17, 13.2, "red"), B(9.6, 17, 10.6, 12.6, 17.8, 11.4, "dark", "d"), B(10.6, 15.6, 8.7, 11.6, 16.6, 9, "brass")]
    e += C("y", 6, 11.6, 1, "cream", 14, 16.6) + [B(8.6, 14, 3.6, 14, 14.5, 4.4, "bare", "d", ("y", 22.5)), B(13, 14, 5, 14.6, 14.6, 6.4, "bare", "d", ("y", 22.5)), D("u", 6.2, 4.8, 10.2, 8, 14.03, "typed")]
    return e + [B(2, 5.2, 4, 7, 8.6, 9, "card"), B(1.9, 8.3, 3.9, 7.1, 8.9, 9.1, "card")] + C("y", 11, 7, 1.9, "blue", 5.2, 9.2)


def shelf():
    e = [q for x in (0, 15) for z in (2, 13) for q in upright(x, z)]
    for y in (1, 7, 13): e += [B(.2, y, 2.2, 15.8, y + .35, 13.8, "enamel"), B(.2, y - .5, 2.1, 15.8, y + .45, 2.45, "enamel"), B(.2, y - .5, 13.55, 15.8, y + .45, 13.9, "enamel")]
    e += [B(1.6, 1.35, 4, 6.6, 4.8, 9.6, "card"), D("n", 2.2, 2, 5.6, 4.2, 3.96, "plate_tag", (0, 0, 16, 8)), B(7.4, 1.35, 3, 14.2, 5.6, 12, "wood"), B(7.2, 5.2, 2.8, 14.4, 5.9, 12.2, "wood")]
    for x, z, t, h in ((2.6, 5, "red", 3.4), (5.4, 4.6, "cream", 2.8), (5, 8.6, "galv", 3.8), (2.4, 9.4, "blue", 3)): e += C("y", x, z, 1.25, t, 7.35, 7.35 + h) + C("y", x, z, 1.4, "bare", 7.1 + h, 7.5 + h)
    e += [B(8.4, 7.35, 4, 14, 8.6, 11, "paper"), B(8.8, 8.6, 4.4, 13.8, 9.8, 10.8, "card"), B(8.5, 9.8, 4.2, 13.9, 10.6, 10.6, "paper"), D("u", 9, 5, 13, 10, 10.63, "typed")]
    return e + sack(1.4, 13.35, 4, 7.6, 6, 2.6, 0, False) + C("y", 11.6, 6.6, 1.6, "yellow", 13.35, 16.4)


def crate():
    e = [B(1.6, .8, 1.6, 14.4, 13, 14.4, "black", "ud"), B(1.3, 0, 1.3, 14.7, .8, 14.7, "wood")]
    for x in (1, 13.2):
        for z in (1, 13.2): e.append(B(x, .8, z, x + 1.8, 13.4, z + 1.8, "dark_wood", "d"))
    for k in range(4): y = 1.1 + k * 3.05; e += [B(2.8, y, 1.25, 13.2, y + 2.7, 1.7, "pale_wood", "s"), B(2.8, y, 14.3, 13.2, y + 2.7, 14.75, "pale_wood", "n"), B(1.25, y, 2.8, 1.7, y + 2.7, 13.2, "pale_wood", "e"), B(14.3, y, 2.8, 14.75, y + 2.7, 13.2, "pale_wood", "w")]
    for k in range(4): e.append(B(1 + (.2 if k == 2 else 0), 13.4, 1.05 + k * 3.5, 15, 14.1 + (.12 if k == 1 else 0), 4.35 + k * 3.5, "pale_wood"))
    e += [B(.4, 6.4, .95, 15.6, 7.9, 1.25, "wood", "s", ("z", 45, (8, 7.1, 1))) if False else B(2.6, 6.3, .95, 13.4, 7.7, 1.25, "wood", "s", ("z", 45)), B(2.6, 6.3, 14.75, 13.4, 7.7, 15.05, "wood", "n", ("z", 45))]
    return e + [D("e", 4, 4.6, 12, 8.6, 14.78, "stencil"), D("w", 4, 4.6, 12, 8.6, 1.22, "stencil")] + bolts("u", [(1.9, 2.6), (1.9, 9.6), (14.1, 6.2), (14.1, 13)], 14.1, "dark", .2)


def drum():
    e = C("y", 8, 8, 5.2, "blue", .3, 14.6, 16) + C("y", 8, 8, 5.45, "dark", 0, .6, 16)
    for y in (4.7, 9.7): e += C("y", 8, 8, 5.42, "blue", y, y + .6, 16)
    e += [x for x in C("y", 8, 8, 5.45, "blue", 14.2, 15, 16, ends="")] + C("y", 10.6, 8, .8, "bare", 14.6, 15.1) + C("y", 5.4, 9.4, .5, "brass", 14.6, 15) + [D("n", 5.6, 6, 10.4, 9, 2.68, "plate_yellow"), D("u", 5.6, 4.4, 8.4, 6.2, 14.85, "black", (0, 0, 4, 4))]
    return e


def sacks():
    return sack(.2, 0, .6, 7.6, 6.8, 4, 0, False) + sack(8.2, 0, .3, 7.4, 6.8, 3.9, 0, False) + sack(.6, 0, 8.4, 7.6, 6.8, 4, 0, False) + sack(8.4, 0, 8.4, 7.2, 6.8, 3.8, 0, False) + sack(1.8, 3.9, 2.8, 7.8, 6.4, 3.9, 22.5) + sack(7.4, 3.8, 6.8, 7.8, 6.6, 3.8, -22.5)


def pipe_shelf():
    e = [q for x in (0, 15) for z in (2, 13) for q in upright(x, z)]
    for y in (1, 7, 13): e += [B(.2, y, 2.2, 15.8, y + .35, 13.8, "enamel"), B(.2, y - .5, 2.1, 15.8, y + .45, 2.45, "enamel")]
    e += pipes([(2.4, 4, 1, "rust", .8, 15.2), (2.5, 6.4, 1.1, "galv", 1, 15.4), (2.3, 8.8, .9, "rust", .6, 15), (4.1, 5.3, .8, "bare", 1.4, 14.6), (14.3, 4, .9, "rust", .4, 16), (14.4, 6.2, 1, "yellow", .4, 15.4), (14.2, 8.4, .8, "galv", 1, 16)])
    e += C("y", 3.4, 5.4, 1.2, "rust", 7.35, 10) + C("x", 9.6, 5.4, 1.2, "rust", 3.4, 6.2, cap="bore") + C("y", 3.4, 5.4, 1.5, "rust", 7.35, 8) + C("y", 8.4, 6, 1.7, "bare", 7.35, 8.2, cap="bore") + C("y", 8.4, 6, 1.4, "bare", 8.2, 9.4, cap="bore")
    e += C("y", 12.4, 5.6, .9, "brass", 7.35, 10) + handwheel("y", 12.4, 5.6, 1.7, 10.4, "red", "wheel_red") + C("x", 8.5, 5.6, .8, "brass", 10.6, 14.2, cap="bore") + [B(2, 7.35, 9, 13.6, 9.6, 13, "wood"), D("u", 2.4, 9.4, 13.2, 12.6, 9.62, "black")]
    return e + C("x", 9.7, 10.4, .6, "bare", 3, 6) + C("x", 9.7, 11.6, .6, "rust", 7, 11) + [B(4, 13.35, 10, 9, 15.6, 13, "card")]


# ------------------------------------------------------------------ offices and rooms
def desk():
    e = [B(0, 11, .8, 16, 12, 15.2, "dark_wood"), B(.2, 10.6, 1.2, 15.8, 11, 14.8, "iron"), B(9.6, .8, 1.8, 15.2, 10.6, 14.2, "olive", "u"), B(10, 0, 2.4, 14.8, .8, 13.6, "dark", "u"), B(1, 2.4, 13.4, 9.6, 10.6, 13.9, "olive")]
    for z in (1.8, 12.8): e += [B(.8, 0, z, 2.2, 10.6, z + 1.4, "olive", "u")]
    for y, h in ((1.2, 4.2), (5.6, 2.3), (8.1, 2.3)): e += [B(9.9, y, 1.4, 14.9, y + h, 1.8, "olive", "s"), B(11.2, y + h * .55, .8, 13.6, y + h * .55 + .45, 1.4, "bare"), B(11.6, y + h * .15, 1.25, 13.2, y + h * .15 + .7, 1.42, "paper", "s")]
    e += [B(2, 12, 2.6, 9, 12.12, 8, "dark", "d"), D("u", 2.8, 3, 6.6, 7.4, 12.16, "typed"), D("u", 5.4, 3.4, 8.6, 7.8, 12.2, "typed")]
    # an old telephone, a mug, a stack of ledgers
    e += [B(10.4, 12, 8.6, 14.6, 13, 12.6, "rubber", "d"), B(10.9, 13, 9.4, 14.1, 14, 12.2, "rubber", "d"), B(9.9, 14.2, 10.2, 15.1, 15, 11.4, "rubber"), B(9.9, 13.4, 10, 11.1, 14.4, 11.6, "rubber"), B(13.9, 13.4, 10, 15.1, 14.4, 11.6, "rubber")] + C("y", 12.5, 9.4, 1.1, "bare", 13, 13.5)
    e += C("y", 9.2, 3.2, .75, "cream", 12, 13.7, cap="bore") + [B(2.2, 12, 10, 7.4, 12.9, 13.8, "red"), B(2.4, 12.9, 10.2, 7.2, 13.6, 13.6, "paper", "d"), B(2.5, 13.6, 9.8, 7.5, 14.3, 13.6, "blue", "", ("y", 22.5))]
    return e


def filing_cabinet():
    """Grey fronts gone dull, olive sides, cream cards in the holders, the second drawer not quite shut, and the top heaped with paper sliding off."""
    e = [B(2, .4, 3.4, 14, 15.4, 14.6, "cab_olive"), B(1.8, 15.1, 3.1, 14.2, 15.5, 14.8, "cab_grey"), B(2.4, 0, 4, 13.6, .4, 14, "dark", "u")]
    for k in range(4):
        y = .6 + k * 3.65; out = 2.2 if k == 2 else .5 if k == 0 else 0; z = 2.9 - out
        if out: e += [B(2.6, y + .2, z + .5, 2.9, y + 2.6, 3.6, "cab_olive"), B(13.1, y + .2, z + .5, 13.4, y + 2.6, 3.6, "cab_olive"), B(2.6, y + .2, z + .5, 13.4, y + .5, 3.6, "cab_olive")]
        if out > 1: e += [B(3.4 + q * 1.9, y + .5, z + .7, 5 + q * 1.9, y + 2.7 + .3 * (q % 3), 3.5, ("paper", "card", "paper", "typed", "card")[q], "d") for q in range(5)]
        e += [B(2.3, y, z, 13.7, y + 3.45, z + .5, "cab_grey"), B(2.6, y + .25, z - .1, 13.4, y + 3.2, z, "cab_grey", "s"), B(6.3, y + 2.1, z - .3, 9.7, y + 3, z - .1, "bare", "s"), D("n", 6.6, 0 + y + 2.25, 9.4, y + 2.85, z - .32, "paper", (2, 2, 9, 5))]
        e += [B(6, y + .8, z - .8, 6.5, y + 1.3, z - .1, "bare"), B(9.5, y + .8, z - .8, 10, y + 1.3, z - .1, "bare"), B(6, y + .8, z - 1, 10, y + 1.25, z - .7, "bare")]
    for k in range(9): a = (k * 47) % 60 - 30; w_ = 9.6 - k * .25; e.append(B(8 - w_ / 2 + (k * 3 % 5) * .5 - 1, 15.5 + k * .24, 4.4 + (k * 7 % 4) * .7, 8 + w_ / 2 + (k * 3 % 5) * .5 - 1, 15.72 + k * .24, 11.4 + (k * 7 % 4) * .7, ("paper", "typed", "card")[(k * 5) % 3] if k % 4 else "paper", "", ("y", a)))
    return e + [dict(B(9.4, 15.6, 1.2, 13.4, 15.75, 6.8, "typed"), rotation={"origin": [11.4, 15.6, 4], "axis": "x", "angle": 20}), dict(B(3, 15.6, 1.6, 7, 15.75, 6.6, "paper"), rotation={"origin": [5, 15.6, 4.4], "axis": "x", "angle": 14})]


def chair(look=0):
    """A stacking chair on four bent tubes, a padded seat split along the front, half its back blue and scrawled on, half gone to the board."""
    e = []
    for x in (3, 13): e += bent([(x, .3, 2.8), (x + (.3 if x < 8 else -.3), 7, 3.6), (x + (.3 if x < 8 else -.3), 7.2, 12)], .5, "cream") + bent([(x, .3, 14.4), (x + (.2 if x < 8 else -.2), 7.2, 12.2), (x + (.3 if x < 8 else -.3), 15.6, 13.6)], .5, "cream") + [B(x - .7, 0, 2.2, x + .7, .7, 3.5, "rubber"), B(x - .7, 0, 13.8, x + .7, .7, 15.1, "rubber")]
    t = ("x", -9, (8, 9.4, 12.6)); e += rod((3.3, 6.9, 4), (12.7, 6.9, 4), .35, "cream") + [B(2.9, 7.3, 2.8, 13.1, 7.8, 12.4, "wood"), B(2.7, 7.8, 2.6, 13.3, 9, 12.6, "vinyl_blue", "d"), B(3.4, 9, 3.4, 12.6, 9.4, 11.8, "vinyl_blue", "d"), B(3, 7.7, 2.45, 7.4, 8.7, 2.7, "vinyl_torn", "s")]
    if look == 1: e = [q for q in e if not (q["from"][1] == 9)] + [B(3.6, 9, 3.6, 12.2, 9.2, 11.4, "vinyl_torn", "d")]
    return e + [B(2.8, 10.6, 12.2, 13.2, 16.6, 12.8, "wood", "", t), B(2.6, 10.4, 11.4, 7.8, 16.8, 12.3, "vinyl_blue", "", t)] + ([D("n", 0, 0, 1, 1, 0, "scrawl") | {"from": [2.8, 10.8, 11.37], "to": [7.6, 16.4, 11.37], "rotation": {"origin": [8, 9.4, 12.6], "axis": "x", "angle": -9}}] if look == 2 else [B(8.2, 10.4, 11.4, 13.4, 16.8, 12.3, "vinyl_blue", "", t)] if look == 0 else [])


def control_desk():
    e = [B(.3, .8, 5, 15.7, 7.4, 16, "enamel", "d"), B(.8, 0, 5.8, 15.2, .8, 15.6, "dark", "u"), B(0, 7.4, 2.4, 16, 8.4, 16, "enamel"), B(.3, 8.4, 8.6, 15.7, 14, 16, "enamel", "d"), B(0, 13.6, 10.8, 16, 14.4, 16, "enamel")]
    e += [B(.4, 8.2, 2.2, 15.6, 9, 9.4, "enamel", "", ("x", -22.5, (8, 8.4, 2.4))), dict(D("u", 1, 2.8, 15, 8.8, 9.03, "controls", (0, 5, 16, 16)), rotation={"origin": [8, 8.4, 2.4], "axis": "x", "angle": -22.5}), D("n", 1, 11, 11.6, 13.4, 8.56, "controls", (0, 0, 12, 6)), D("n", 12, 11, 14.8, 13.4, 8.56, "plate_yellow")]
    for x in (2.4, 5, 7.6, 10.2): e += [dict(q, rotation={"origin": [8, 8.4, 2.4], "axis": "x", "angle": -22.5}) for q in (B(x, 9, 3.2, x + .5, 10.4, 3.7, "bare", "d"), B(x - .2, 10.2, 3, x + .7, 11, 3.9, ["red", "dark"][int(x) % 2], ""))]
    for x in (1.2, 8.4): e += [B(x, 1.6, 4.7, x + 6.4, 6.8, 5, "enamel", "s"), D("n", x + 1, 2.2, x + 5.4, 4.4, 4.67, "louvre", (2, 1, 14, 9)), B(x + 5.2, 5.2, 4.3, x + 5.8, 6.2, 4.7, "bare")]
    return e + [B(12.6, 8.9, 6, 15, 9.4, 8.4, "paper", "", ("x", -22.5, (8, 8.4, 2.4)))]


def boiler():
    e = C("y", 8, 8, 6.4, "galv", 1.8, 13.4, 16) + C("y", 8, 8, 5.4, "galv", 13.4, 14.6, 16) + C("y", 8, 8, 3.4, "galv", 14.6, 15.4, 8)
    for y in (2.4, 7.8, 12.4): e += C("y", 8, 8, 6.6, "iron", y, y + .55, 16)
    e += [B(x, 0, z, x + 1.6, 2, z + 1.6, "iron", "u") for x in (2.8, 11.6) for z in (2.8, 11.6)] + [B(4.8, 3.2, .9, 11.2, 7.6, 2, "iron", "s"), B(5.4, 3.7, .5, 10.6, 7.1, .9, "dark", "s"), B(5.1, 4.2, .3, 5.8, 5, .9, "bare"), B(5.1, 5.9, .3, 5.8, 6.7, .9, "bare"), B(10, 5, .1, 10.8, 5.8, .9, "bare"), D("n", 6.2, 4.2, 9.6, 5.2, .47, "louvre", (2, 1, 14, 6))]
    e += C("z", 8, 10.4, 1.7, "brass", .7, 1.8, 8, ends="a") + [D("n", 6.4, 8.8, 9.6, 12, .6, "gauge"), D("n", 9.8, 9, 11.8, 10.2, 1.95, "plate_red")] + C("y", 3.6, 2.2, .35, "glass", 8.6, 12) + C("y", 3.6, 2.2, .55, "brass", 8.2, 8.9) + C("y", 3.6, 2.2, .55, "brass", 11.8, 12.4)
    return e + C("y", 8, 8, 1.4, "rust", 15.2, 16) + C("x", 4.6, 11, 1, "rust", 13.6, 16) + C("y", 11.4, 11, .7, "brass", 14, 15.8)


def valve():
    e = C("y", 8, 8, 1.7, "rust", 0, 6) + C("y", 8, 8, 2.7, "iron", 0, .9) + C("y", 8, 8, 2.5, "iron", 2.6, 3.4) + C("x", 4.4, 8, 1.7, "rust", 4.4, 11.6) + C("x", 4.4, 8, 2.4, "iron", 4, 4.8, cap="bore") + C("x", 4.4, 8, 2.4, "iron", 11.2, 12, cap="bore") + C("y", 8, 8, 1.2, "brass", 6, 7.4) + C("y", 8, 8, .45, "bare", 7.4, 11)
    e += [B(6.2, 5.6, 7.6, 6.8, 9, 8.4, "iron"), B(9.2, 5.6, 7.6, 9.8, 9, 8.4, "iron"), B(6.2, 8.6, 7.4, 9.8, 9.2, 8.6, "iron")] + handwheel("y", 8, 8, 4.8, 10.2, "red", "wheel_red") + C("y", 8, 8, 1, "red", 9.7, 10.8)
    return e + bolts("u", [(6, 6), (10, 6), (6, 10), (10, 10)], .9) + [dict(D("n", 10.2, 5.6, 12, 8.6, 5.4, "plate_tag", both=True), rotation={"origin": [11, 8.6, 5.4], "axis": "z", "angle": 22.5})]


def forklift():
    e = [B(2, 1.6, 2, 14, 5, 13, "orange"), B(2.4, 5, 3.6, 13.6, 6, 12.6, "tread_plate", "d"), B(1.8, 2, 11, 14.2, 9, 15.4, "orange"), B(2.4, 9, 11.4, 13.6, 9.8, 15, "dark", "d"), D("s", 4, 3.4, 12, 7.6, 15.44, "radiator"), B(4.8, 6, 7.4, 11.2, 7.6, 11, "vinyl", "d"), B(4.8, 7.4, 10.2, 11.2, 12.4, 11.4, "vinyl", "", ("x", -10, (8, 7.4, 11))), B(5.4, 8, 9.9, 10.6, 11.6, 10.3, "vinyl_torn", "s", ("x", -10, (8, 7.4, 11)))]
    for x in (1.6, 13.6): e += [B(x, 5, 2.4, x + .8, 15.4, 3.2, "dark"), B(x, 9, 13.8, x + .8, 15.4, 14.6, "dark", "d")]
    e += [B(1.4, 15.2, 2.2, 14.6, 16, 3, "dark"), B(1.4, 15.2, 14, 14.6, 16, 14.8, "dark"), B(1.4, 15.2, 3, 2.2, 16, 14, "dark"), B(13.8, 15.2, 3, 14.6, 16, 14, "dark")] + [B(x, 15.4, 3, x + .6, 15.9, 14, "dark") for x in (4.6, 7.7, 10.8)]
    e += [B(7.6, 5.6, 3.4, 8.4, 10, 4.2, "dark", "", ("x", -22.5, (8, 5.6, 4))), B(4.6, 8.4, 2.4, 11.4, 9.8, 3.4, "enamel")] + C("y", 8, 5.4, 1.9, "rubber", 10, 10.4, 8, ends="ab") + C("y", 10.4, 4.6, .2, "bare", 6, 9.4, 4) + C("y", 11.4, 4.6, .2, "bare", 6, 9, 4)
    for x0, x1 in ((.4, 2.4), (13.6, 15.6)):
        for z, r in ((4.4, 2.5), (12.4, 2)): e += C("x", r, z, r, "tyre", x0, x1, 16, cap="rubber") + C("x", r, z, r * .55, "cream", x0 - .15, x1 + .15)
    return e + [D("w", 5, 2.4, 10, 4.4, 1.96, "plate_yellow"), B(3, 7, 15.3, 4.2, 8, 15.7, "lamp_off"), B(11.8, 7, 15.3, 13, 8, 15.7, "lamp_off")]


def forklift_mast():
    e = [B(x, 0, 12.6, x + 1.6, 16, 15.6, "dark") for x in (1.8, 12.6)] + [B(x, 0, 13.2, x + .7, 16, 15, "bare") for x in (3.4, 11.9)] + [B(1.8, y, 13.6, 14.2, y + 1.1, 15, "dark") for y in (6.8, 14.6)] + [B(2.6, 1, 11.4, 13.4, 2.2, 12.6, "iron"), B(2.6, 4.8, 11.4, 13.4, 6, 12.6, "iron")]
    for x in (3.4, 10.6): e += [B(x, .2, 11, x + 2, 6.4, 11.6, "iron"), B(x, .2, 5, x + 2, .9, 11.6, "iron", "s"), B(x + .1, .2, 0, x + 1.9, .6, 5, "iron", "s")]
    return e + C("y", 8, 14.2, 1, "dark", 0, 9) + C("y", 8, 14.2, .6, "bare", 9, 14.6) + [B(6, 6, 13, 6.6, 16, 13.5, "teeth"), B(9.4, 6, 13, 10, 16, 13.5, "teeth")]


def engine(run=None):
    """A diesel generating set on its bed: engine, radiator and fan, the round alternator, its box and exhaust. run is None for the dead ones in rows."""
    x = "_run" if run else ""; c, f = ("red", "red_fins") if run is not None else ("olive", "fins")
    e = [B(0, 0, 2, 16, .9, 3.6, "iron"), B(0, 0, 12.4, 16, .9, 14, "iron"), B(0, .9, 2.4, 16, 1.7, 13.6, "iron", "d"), B(4, 1.7, 5, 10.4, 6.4, 11, c, "d"), B(3.8, 6.4, 5.6, 10.6, 8.6, 10.4, f, "d"), B(4, 8.6, 6, 10.4, 9.8, 10, c, "d"), B(3.6, 1.7, 6, 4, 6.8, 10, "iron")]
    e += [B(4.4 + k * 1.6, 9.8, 7, 5.2 + k * 1.6, 10.4, 9, "bare", "d") for k in range(4)]                                                   # rocker covers
    e += [B(1.2, 1.7, 3.6, 2.6, 11.4, 12.4, "dark", "d"), D("w", 4.2, 2.6, 11.8, 10.6, 1.17, "radiator"), B(1, 11.4, 4.2, 2.8, 12, 11.8, c), D("e", 4.6, 3, 11.4, 9.8, 2.75, "wheel" + x, both=True)] + C("y", 1.9, 8, .6, "brass", 12, 12.6)
    e += C("x", 5.2, 8, 3.5, "enamel", 10.4, 14.6, 16) + C("x", 5.2, 8, 3.7, "iron", 10.6, 11.2, 16) + C("x", 5.2, 8, 2.6, "enamel", 14.6, 15.6, 8) + [B(10.8, 8.4, 5.6, 14.6, 11.8, 10.4, "enamel", "d"), D("n", 11.2, 8.9, 14.2, 11.4, 5.56, "controls", (0, 0, 10, 12))]
    e += C("x", 7.4, 4.6, .55, "rust", 4.4, 9.8) + [B(4.8 + k * 1.7, 7, 4.6, 5.4 + k * 1.7, 7.8, 5.6, "rust", "s") for k in range(3)] + C("y", 10, 4.6, .7, "rust", 7, 16 if run is None else 20) + C("y", 10, 4.6, 1.2, "rust", 11.6, 15)
    e += C("z", 3.4, 3, 1.1, "yellow", 11.2, 13.2) + C("x", 3, 12.4, .4, "brass", 4.6, 9.6, 4) + [D("n", 5, 3, 8.6, 4.8, 4.97, "plate"), D("s", 5, 2.6, 8.6, 4.4, 11.03, "plate_yellow")]
    if run is not None: e += [B(11.6, 9.7, 5.2, 12.4, 10.5, 5.6, "lamp_on" if run else "lamp_off", "s"), B(13, 9.4, 4.7, 13.8, 10.8 if run else 9.9, 5.6, "yellow", "s")]
    return e


# ------------------------------------------------------------------ on the walls
def outlet():
    e = [B(5, 3, 14.4, 11, 10, 16, "galv", "s"), B(4.8, 2.8, 14, 11.2, 10.2, 14.5, "cream"), B(6.2, 6.9, 13.8, 9.8, 9.3, 14, "cream", "s"), B(6.2, 3.7, 13.8, 9.8, 6.1, 14, "cream", "s")]
    for y in (7.6, 4.4): e += [D("n", 7, y, 7.35, y + 1, 13.78, "black"), D("n", 8.65, y, 9, y + 1, 13.78, "black"), D("n", 7.75, y - .4, 8.25, y + .1, 13.78, "black")]
    return e + C("y", 8, 15.2, .6, "galv", 10, 16, ends="") + C("y", 8, 15.2, .9, "galv", 10, 10.8) + bolts("n", [(8, 6.5)], 14, "bare", .25) + [B(6.8, 12.8, 14.4, 9.2, 13.4, 16, "bare", "s"), D("n", 9.2, 3, 11, 5.4, 13.96, "black", (0, 0, 3, 3))]


def clock(): return C("z", 8, 8, 5, "dark", 14.9, 16, 16, ends="a") + C("z", 8, 8, 5.3, "bare", 14.6, 15.2, 16, ends="") + [D("n", 3, 3, 13, 13, 14.8, "clock")] + C("y", 8, 15.6, .3, "dark", 13, 16, 4)


def lever_box(on=None):
    """A knife switch in a steel box. on is None for the dead ones; the breakers are the same box with a lamp."""
    e = [B(4, 2, 13.2, 12, 12.4, 16, "enamel", "s"), B(3.7, 1.7, 12.8, 12.3, 12.7, 13.3, "enamel"), B(4.4, 2.4, 12.5, 11.2, 12, 12.8, "enamel", "s"), D("n", 5, 8.8, 9.6, 11.2, 12.47, "plate_yellow"), D("n", 5, 3, 8, 6.8, 12.47, "plate_tag", (0, 0, 16, 16))]
    up = bool(on); y = 9.6 if up else 3.4
    e += [B(11.2, 5.4, 12.2, 12.8, 8.2, 14.4, "iron"), B(11.8, min(6.8, y), 11.4, 12.6, max(6.8, y + 1), 12.3, "bare")] + C("x", y + .6, 11.6, .7, "red", 10.6, 13.6) + [B(3.5, k, 12.6, 4.1, k + 1.2, 13.4, "bare") for k in (3, 10)]
    if on is not None: e += C("z", 10, 10, .75, "dark", 12.1, 12.6, ends="a") + [B(9.5, 9.5, 11.8, 10.5, 10.5, 12.2, "lamp_on" if on else "lamp_off", "s")]
    return e + C("y", 6.6, 14.8, .55, "galv", 12.4, 16, ends="") + C("y", 9.6, 14.8, .55, "galv", 12.4, 16, ends="")


def button_station():
    e = [B(5, 3, 14, 11, 13, 16, "yellow", "s"), B(4.8, 2.8, 13.7, 11.2, 13.2, 14.1, "yellow"), D("n", 6, 11.4, 10, 12.8, 13.67, "plate_red")]
    for y, t in ((9.4, "green"), (5.6, "red")): e += C("z", 8, y, 1.4, "dark", 13.2, 13.7, ends="a") + C("z", 8, y, 1, t, 12.7 if t == "green" else 12.2, 13.3, ends="a")
    return e + C("z", 8, 5.6, 1.6, "red", 12, 12.4) + C("y", 8, 15, .55, "galv", 13, 16, ends="") + bolts("n", [(5.4, 3.4), (10.6, 3.4), (5.4, 12.6), (10.6, 12.6)], 13.7, "bare", .2)


def wall_shelf():
    e = [B(0, 6, 9, 16, 7, 16, "wood")]
    for x in (2, 13): e += [B(x, 2, 15.5, x + 1, 6, 16, "iron"), B(x, 5.6, 9.6, x + 1, 6, 16, "iron"), B(x + .2, 3.7, 9.9, x + .8, 4.3, 16.1, "iron", "", ("x", -45 if False else 45, (8, 4, 13)))]
    for x, z, t, h in ((2.4, 12.6, "glass", 3.2), (5, 13.4, "glass", 2.6), (4.4, 11, "red", 2)): e += C("y", x, z, 1.05, t, 7, 7 + h) + C("y", x, z, 1.15, "bare", 7 + h - .2, 7.5 + h)
    return e + [B(7.4, 7, 10.6, 12.6, 9.8, 15, "card"), B(7.3, 9.6, 10.5, 12.7, 10.2, 15.1, "card"), D("n", 8.4, 7.6, 11.6, 9.2, 10.57, "typed", (1, 1, 12, 7)), B(13.4, 7, 11, 14.2, 11, 15, "red"), B(14.3, 7, 11.2, 14.9, 10.4, 15, "blue"), B(15, 7, 11, 15.7, 11.4, 15, "olive")]


def calendar(): return [B(3.2, 1.4, 15.7, 12.8, 14.4, 16, "paper", "s"), D("n", 3.2, 1.4, 12.8, 14.4, 15.62, "calendar"), B(3, 14, 15.4, 13, 14.7, 16, "bare", "s"), B(3.2, 1.2, 15.2, 12.8, 1.9, 15.45, "paper", "", ("x", 22.5)), B(7.7, 14.7, 15.6, 8.3, 15.4, 16, "dark")]


# ------------------------------------------------------------------ fittings that aren't machines
def lamp(on):
    e = C("y", 8, 8, .35, "dark", 12.6, 16, 4) + C("y", 8, 8, 1.2, "iron", 11.4, 12.8) + C("y", 8, 8, 2.2, "green", 10.4, 11.5) + C("y", 8, 8, 3.7, "green", 9.4, 10.5) + C("y", 8, 8, 5, "green", 8.3, 9.5, 16) + C("y", 8, 8, 5.3, "cream", 7.9, 8.35, 16) + C("y", 8, 8, 1.1, "lamp_on" if on else "glass", 6, 8) + C("y", 8, 8, .8, "bare", 7.6, 8.2)
    return e + [B(8 + s * 2.2 - .12, 5.6, 7.9, 8 + s * 2.2 + .12, 8, 8.1, "bare") for s in (-1, 1)] + [B(7.9, 5.6, 8 + s * 2.2 - .12, 8.1, 8, 8 + s * 2.2 + .12, "bare") for s in (-1, 1)] + [B(5.7, 5.4, 7.88, 10.3, 5.65, 8.12, "bare"), B(7.88, 5.4, 5.7, 8.12, 5.65, 10.3, "bare")]


def bulb(): return C("y", 8, 8, .22, "dark", 9, 16, 4) + C("y", 8, 8, .9, "dark", 7, 9.2) + C("y", 8, 8, .8, "brass", 6.4, 7) + C("y", 8, 8, 1.1, "glass", 5.6, 6.4) + C("y", 8, 8, 1.7, "glass", 3.4, 5.6) + C("y", 8, 8, 1.1, "glass", 2.7, 3.4)


def door_rail():
    """A bar the doors' own wheels run on, held off the wall by cast brackets."""
    e = C("x", 11.2, 14, .7, "iron", 0, 16, 8, ends="") + [B(6.6, 8.2, 15.3, 9.4, 14.6, 16, "iron"), B(7.4, 9.6, 14.2, 8.6, 11.2, 15.4, "iron"), B(7.2, 9.4, 13.4, 8.8, 10.6, 14.6, "iron")]
    return e + bolts("n", [(8, 13.5), (8, 8.9)], 15.3, "bare", .4)


def round_pipe(ax, t, r, kind):
    """A length of painted pipe: 0 plain with a strap, 1 with a bolted joint, 2 with a sleeve and somebody's label."""
    e = C(ax, 8, 8, r, t, 0, 16, 16 if r > 1.6 else 8, ends="ab", cap="bore")
    if kind == 0: e += C(ax, 8, 8, r + .22, "iron", 4, 4.8, 16 if r > 1.6 else 8)
    if kind == 1: e += C(ax, 8, 8, r + 1, t, 7, 7.9, 16) + C(ax, 8, 8, r + 1, "iron", 8.1, 9, 16) + (ring(ax, 8, 8, r + .55, 7, 6, .28, "bare"))
    if kind == 2: e += C(ax, 8, 8, r + .45, t, 5.5, 10.5, 16 if r > 1.6 else 8) + ([D("n", 8 - r * .7, 11, 8 + r * .7, 11 + r * 2, 8 - r - .06, "label")] if ax == "y" else [])
    return e


def slant(t, r, band):
    """A spout coming down through the block at a slant, high at the back, low in front."""
    p = lambda k: (8, 16 * k, 16 * k); e = rod(p(-.04), p(1.04), r, t, 16 if r > 2 else 8)
    for a, b, m, x in ((.08, .2, "p_band", .3), (.72, .84, "p_band", .3)) if band else ((.42, .5, t, .7), (.51, .59, "iron", .7)): e += rod(p(a), p(b), r + x, m, 16 if r > 2 else 8, "ab")
    return e


# ------------------------------------------------------------------ what the photographs show and the mill hadn't got
def conduits(kind):
    """Under a ceiling, along z: conduit on a strut, a black pipe, a cable in loops; 1 has a junction box and a dead end hanging out of it, 2 a coil and a low loop."""
    e = [B(1.4, 12.2, 7.4, 14.6, 12.7, 8.6, "galv")] + C("y", 2, 8, .22, "dark", 12, 16, 4) + C("y", 14, 8, .22, "dark", 12, 16, 4)
    for x, y, r, t in ((3.2, 13.3, .6, "conduit"), (4.8, 13.2, .5, "conduit"), (6.2, 13.3, .6, "conduit"), (8.8, 13.9, 1.2, "p_black"), (12.6, 13.2, .5, "conduit")): e += C("z", x, y, r, t, 0, 16, 8, ends="") + (C("z", x, y, r + .2, "iron", 3 + x * .5, 4.2 + x * .5, 8) if x in (3.2, 6.2, 12.6) else [])
    e += bent(sag((10.8, 12.4, 0), (10.8, 12.4, 8), 1.1, 4), .28, "rubber", 4) + bent(sag((10.8, 12.4, 8), (10.8, 12.4, 16), 2.4 if kind == 2 else 1.5, 5), .28, "rubber", 4)
    if kind == 1: e += [B(3, 11.4, 9.6, 7.4, 15, 14, "cab_grey"), B(3.3, 11.1, 9.9, 7.1, 11.5, 13.7, "cab_grey"), D("n", 4, 12.4, 6.4, 13.6, 9.57, "plate_yellow")] + bent([(5, 11.2, 12), (5.1, 8, 12.2), (4.6, 4, 11.8), (5.2, 1, 12.3)], .26, "rubber", 4) + bent([(6, 11.2, 11), (6.2, 8.6, 10.6), (7, 7.4, 10.4)], .22, "red", 4)
    if kind == 2: e += [q for k in range(3) for q in bent([(13.4 + 1.7 * math.cos(a) * (1 - .1 * k), 9.6 + 2.7 * math.sin(a) - k * .3, 10 + k * .5) for a in np.linspace(math.pi / 2, math.pi * 2.5, 9)], .25, "rubber", 4)]
    return e


def red_main():
    """The big red sprinkler pipe: along z, with a joint, a hanger and a head."""
    return C("z", 8, 12.4, 1.9, "p_main", 0, 16, 16, ends="") + C("z", 8, 12.4, 2.4, "p_main", 11, 13.4, 16) + C("z", 8, 12.4, 2.1, "iron", 3.6, 4.4, 16) + C("y", 8, 4, .3, "dark", 14, 16, 4) + C("y", 8, 7.6, .5, "p_main", 9.6, 10.8) + C("y", 8, 7.6, .35, "brass", 8.6, 9.8) + C("y", 8, 7.6, .9, "brass", 8.4, 8.6)


def silencer(part):
    if part == 0: return C("y", 5, 7.8, 1.5, "iron", 0, 3.4) + C("y", 5, 7.8, 2.3, "silencer", 0, .6, 16) + ring("y", 5, 7.8, 1.9, .6, 6, .25) + C("y", 5, 7.8, 2.2, "silencer", 3, 4.4, 16) + C("y", 5, 7.8, 3.2, "silencer", 4.4, 16, 16) + C("y", 5, 7.8, 3.32, "iron", 5, 5.4, 16)
    if part == 1: return C("y", 5, 7.8, 3.2, "silencer", 0, 16, 16, ends="") + C("y", 5, 7.8, 3.3, "silencer", 7.6, 8.2, 16) + [B(7.9, 0, 7.4, 8.4, 16, 8.2, "silencer", "ud"), D("n", 3.4, 3, 6.6, 5, 4.56, "plate")]
    return C("y", 5, 7.8, 3.2, "silencer", 0, 4.6, 16) + C("y", 5, 7.8, 2, "silencer", 4.6, 5.6, 16) + C("y", 5, 7.8, 1.1, "bare", 5.6, 8.4) + C("y", 5, 7.8, 2.9, "silencer_cap", 8.4, 14.6, 16) + C("y", 5, 7.8, 3.05, "silencer_cap", 8.2, 9, 16) + C("y", 5, 7.8, 2.4, "silencer_cap", 14.6, 15.2, 16)


def red_steps():
    """Three red steps on castors, as beside the forklift."""
    e = []
    for k in range(3):
        y, z = 4.2 + k * 4.4, 1.6 + k * 4; e += [B(2.4, y, z, 13.6, y + .5, z + 4.2, "tread_plate"), B(2.2, y - .7, z - .1, 13.8, y + .5, z + .3, "step_red")]
        for x in (2.2, 13.2): e += [B(x, 1.4, z, x + .6, y, z + .7, "step_red", "u"), B(x, y - .7, z, x + .6, y, z + 4.2, "step_red")]
    for x in (2.5, 13.5): e += bent([(x, 1.4, 13.4), (x, 13, 13.4), (x, 21, 13.4), (x, 22, 12.4), (x, 15.4, 6)], .4, "step_red") + rod((x, 1.8, 2), (x, 1.8, 13.4), .4, "step_red") + [q for z in (2.4, 13) for q in C("x", .8, z, .8, "rubber", x - .35, x + .35) + [B(x - .5, .8, z - .3, x + .5, 1.8, z + .3, "iron")]]
    return e + rod((2.5, 1.8, 13.4), (13.5, 1.8, 13.4), .4, "step_red") + rod((2.5, 21.6, 13), (13.5, 21.6, 13), .4, "step_red")


def white_elbow():
    """A white duct elbow left standing on the floor, open at the top, its joints strapped."""
    pts = [(15.6, 3.4, 8), (12.4, 3.5, 8), (9.6, 4.6, 8), (7.8, 6.8, 8), (7.2, 9.6, 8), (7.2, 13.4, 8)]; e = []
    for a, b in zip(pts, pts[1:]): e += rod(a, b, 3.3, "p_white", 16, "")
    return e + rod((13.4, 3.45, 8), (12.8, 3.47, 8), 3.55, "p_white", 16, "ab") + C("y", 7.2, 8, 3.5, "p_white", 13, 13.8, 16, cap="bore") + rod((15.4, 3.4, 8), (16, 3.4, 8), 3.5, "p_white", 16, "ab", "bore") + C("y", 7.2, 8, 3.45, "iron", 10, 10.4, 16)


def fallen_door():
    """A corrugated fire door hanging by one roller from its bar, the other corner on the floor. Two blocks wide, two and a half high; the wall is behind it."""
    t = {"origin": [27, 30, 13], "axis": "z", "angle": -17}; e = [B(-1, -.4, 12.6, 27, 29, 13.4, "door_paint")]; e[0]["faces"] = {f: {"uv": [0, 0, 16, 16] if f in ("north", "south") else [0, 0, .5, 16], "texture": "#door_paint" if f in ("north", "south") else "#dark"} for f in ("north", "south", "east", "west", "up", "down")}
    e += [B(-1.6, -1, 12.2, 27.6, .6, 13.8, "dark"), B(-1.6, 28.4, 12.2, 27.6, 30, 13.8, "dark"), B(-1.6, .6, 12.2, 0, 28.4, 13.8, "dark"), B(26, .6, 12.2, 27.6, 28.4, 13.8, "dark"), B(13, 6, 11.4, 13.6, 11, 12.4, "bare"), B(22, 28, 11.8, 24.4, 31, 12.6, "iron")]
    for q in e: q["rotation"] = dict(t)
    return e + rod((-14, 30, 13), (31.4, 30, 13), .55, "dark") + [q for x in (-10, 8, 28) for q in [B(x - .7, 29, 13, x + .7, 31.2, 16, "iron")]] + C("z", 25, 30.1, 1.5, "iron", 11.8, 12.8, 16) + C("z", -4, 30.4, 1.5, "iron", 12.2, 13.2, 16)


def buckets():
    """White plastic pails, some in each other, one over on its side."""
    e = []
    for x, z, h in ((4, 4.4, 6), (11, 4, 5.6), (7.6, 11.6, 6)):
        for k in range(4): e += C("y", x, z, 2.2 + k * .16, "white", k * h / 4, (k + 1) * h / 4, 16, ends="a" if k == 0 else "")
        e += C("y", x, z, 2.95, "white", h - .5, h - .1, 16, cap="black") + C("y", x, z, 2.8, "white", h - 1.3, h - 1, 16) + bent([(x - 2.8, h - .7, z), (x - 2, h - 2.4, z - 2.5), (x, h - 3, z - 3), (x + 2, h - 2.4, z - 2.5), (x + 2.8, h - .7, z)], .16, "bare", 4)
    return e + rod((12.4, 2.5, 9.4), (13.4, 2.6, 14.6), 2.4, "white", 16, "ab", "bore")


def paper_heap():
    """Files tipped out of a cabinet: sheets every way up, folders, a binder open on its face."""
    e = []; g = np.random.default_rng(31)
    for k in range(34):
        x, z = g.normal(8, 3.4, 2); h = max(0, 3.2 - .42 * math.hypot(x - 8, z - 8)); y = .1 + h * g.random() + k * .012; t = ("paper", "typed", "typed", "card")[int(g.integers(0, 4))]; w_, l = (3.3, 4.6) if t != "card" else (4.2, 5.4)
        e.append({"from": [round(x - w_ / 2, 2), round(y, 3), round(z - l / 2, 2)], "to": [round(x + w_ / 2, 2), round(y + .06, 3), round(z + l / 2, 2)], "faces": {f: {"uv": [0, 0, 16, 16], "texture": "#" + t} for f in ("up", "down", "north", "south", "east", "west")}, "rotation": {"origin": [round(x, 2), round(y, 3), round(z, 2)], "x": round(float(g.normal(0, 11)), 1), "y": round(float(g.uniform(-90, 90)), 1), "z": round(float(g.normal(0, 11)), 1)}})
    return e + [B(3, .2, 9.6, 7.4, 1.4, 14.6, "blue", "", ("y", 24)), B(3.2, .4, 9.8, 7.5, 1.2, 14.4, "paper", "", ("y", 24)), B(9.6, 1.6, 4, 13.6, 2.6, 8.8, "red", "", ("y", -36))]


def grain_heap():
    """Old wheat run out of a silo's spout and left: a low cone with crumbled edges, stalks and husks in it."""
    e = []; g = np.random.default_rng(12)
    for k in range(14): h = .42 * k; r = 9.8 * (1 - k / 14) ** .8; e += C("y", 8 + g.normal(0, .3), 8 + g.normal(0, .3), max(.8, r), "wheat", max(0, h - .1), h + .42, 16)
    for _ in range(26):
        a, r = g.uniform(0, math.tau), g.uniform(5, 11); x, z, q = 8 + r * math.cos(a), 8 + r * math.sin(a), g.uniform(.5, 1.3); e.append(B(x - q, 0, z - q, x + q, q * .7, z + q, "wheat", "d", ("y", 45 if g.random() < .5 else 0)))
    return e


def chips():
    """Bits fallen off everything: plaster, rust scale, block, a bent nail or two; lying anyhow."""
    e = []; g = np.random.default_rng(44)
    for k in range(38):
        x, z = g.uniform(1, 15, 2); w_, d_, h = g.uniform(.25, 1.1), g.uniform(.25, .9), g.uniform(.12, .6); t = ("motor_grey", "white", "white", "rust", "p_white", "iron")[int(g.integers(0, 6))]
        e.append({"from": [round(x - w_, 2), 0, round(z - d_, 2)], "to": [round(x + w_, 2), round(h, 2), round(z + d_, 2)], "faces": {f: {"uv": [2, 2, 6, 6], "texture": "#" + t} for f in ("up", "north", "south", "east", "west")}, "rotation": {"origin": [round(x, 2), 0, round(z, 2)], "x": round(float(g.normal(0, 5)), 1), "y": round(float(g.uniform(-90, 90)), 1), "z": round(float(g.normal(0, 5)), 1)}})
    return e


def ribbon():
    """A long loose strip of white tape trailing over the floor."""
    e = []; g = np.random.default_rng(8); x, z, a = 6., -6., 1.3; pts = []
    for k in range(17): pts.append((x, .25 + .5 * abs(math.sin(k * 1.7)), z)); a += g.normal(0, .55) + (1.5 - a) * .35; x += math.cos(a) * 1.9; z += math.sin(a) * 1.9
    for k, (p, q) in enumerate(zip(pts, pts[1:])):
        m = [(p[i] + q[i]) / 2 for i in range(3)]; L = math.dist(p, q) / 2 + .15; e.append({"from": [m[0] - L, m[1], m[2] - .5], "to": [m[0] + L, m[1] + .04, m[2] + .5], "faces": {f: {"uv": [0, 0, 16, 5], "texture": "#paper"} for f in ("up", "down", "north", "south")}, "rotation": {"origin": [round(v, 3) for v in m], "x": 25 * (k % 3 - 1), "y": round(-math.degrees(math.atan2(q[2] - p[2], q[0] - p[0])), 1), "z": round(math.degrees(math.asin((q[1] - p[1]) / math.dist(p, q))), 1)}})
    for q in e: q["from"], q["to"] = [round(v, 3) for v in q["from"]], [round(v, 3) for v in q["to"]]
    return e


def seat():
    """A padded seat out of something, on its side."""
    t = ("z", 16, (8, 2, 8)); return [B(2, 1, 4, 13, 3, 13, "wood", "", t), B(1.8, 3, 3.6, 13.2, 6, 13.4, "vinyl", "d", t), B(2.6, 6, 4.4, 12.4, 6.7, 12.6, "vinyl_torn", "d", t), B(12.4, 2, 4, 14, 12, 13, "wood", "", t), B(9.8, 5.6, 4.2, 12.4, 12.4, 12.8, "vinyl", "", t)] + rod((3, .5, 5), (14, .5, 5), .4, "bare") + rod((3, .5, 12), (14, .5, 12), .4, "bare")


def dragged():
    """Old blood on a floor: something pulled along (it joins to itself along z), and where the pulling began, with hands."""
    n = 128; g = np.random.default_rng(616); yy, xx = np.mgrid[0:n, 0:n]
    def soft(c): return np.asarray(Image.fromarray((g.random((c, c)) * 255).astype("uint8")).resize((n, n), Image.BICUBIC), float) / 255
    lines = np.asarray(Image.fromarray((g.random((1, 44)) * 255).astype("uint8")).resize((n, n), Image.BICUBIC), float) / 255; patch = np.sin(yy * math.tau / n + 1) * .12 + np.sin(yy * math.tau / n * 2) * .06
    body = np.clip(1.15 - np.abs(xx - 62 - 6 * np.sin(yy * math.tau / n)) / 30, 0, 1); a = np.clip(body * (lines * 1.25 + patch) - .32, 0, 1) * 1.7; a = np.clip(a * (.55 + .6 * soft(26)), 0, 1)
    def out(name, a):
        c = np.array((58, 30, 22), float) * (.8 + .5 * soft(20))[..., None]; c = over(c, np.clip(a * 1.4 - .8, 0, 1) * .6, (30, 16, 13)); save(name, np.dstack([c, np.where(a > .1, 60 + a * 175, 0)]))
    out("drag", a); f = np.clip((yy / n - .3) * 2.6, 0, 1); pool = np.clip(1.3 - np.hypot(xx - 62, (yy - 40) * 1.2) / 27 + (soft(9) - .5) * .8, 0, 1); b = np.maximum(a * f, np.clip(pool * 2, 0, 1) * (.7 + .3 * soft(30))); im = Image.new("L", (n, n)); d = ImageDraw.Draw(im)
    for cx, cy, s in ((26, 50, 1), (99, 42, -1)):
        d.ellipse([cx - 7, cy - 8, cx + 7, cy + 7], fill=210)
        for k, (dx, l) in enumerate(((-8, 9), (-4, 15), (0, 17), (4, 15))): d.line([(cx + s * dx * .8, cy - 6), (cx + s * dx * 1.25, cy - 6 - l)], fill=200, width=4)
        d.line([(cx + s * 6, cy), (cx + s * 13, cy - 7)], fill=190, width=4)
        for k in range(4): d.line([(cx - 6 + k * 4, cy + 4), (cx - 6 + k * 4 + int(g.integers(-2, 3)), cy + 30 + int(g.integers(0, 22)))], fill=int(g.integers(90, 170)), width=3)
    out("drag_start", np.maximum(b, np.asarray(im, float) / 255 * (.45 + .6 * soft(30))))


FIXTURES = ["conduit", "conduit_box", "conduit_coil", "red_main", "silencer_low", "silencer_mid", "silencer_top", "red_steps", "white_elbow", "fallen_door", "drag", "drag_start", "buckets", "paper_heap", "ribbon", "seat", "grain_heap"]


def fixtures():
    dragged(); flat_ = lambda t, y: [{"from": [0, y, 0], "to": [16, y, 16], "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#" + t}}}]
    made = [conduits(0), conduits(1), conduits(2), red_main(), silencer(0), silencer(1), silencer(2), red_steps(), white_elbow(), fallen_door(), flat_("drag", .21), flat_("drag_start", .23), buckets(), paper_heap(), ribbon(), seat(), grain_heap()]
    v = {}
    for k, (n, e) in enumerate(zip(FIXTURES, made)):
        put("mill/fix_" + n, e)
        for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)): v[f"facing={f},kind={k}"] = {"model": f"backrooms:block/mill/fix_{n}", **({"y": y} if y else {})}
    w(R + "blockstates/mill_fixture.json", {"variants": v}); w(R + "items/mill_fixture.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/mill/fix_red_steps"}})
    for t in ("wither_immune", "dragon_immune"):
        q = "src/main/resources/data/minecraft/tags/block/" + t + ".json"; L = json.load(open(q)); L["values"] += [] if "backrooms:mill_fixture" in L["values"] else ["backrooms:mill_fixture"]; json.dump(L, open(q, "w"), indent=1)
    p = R + "lang/en_us.json"; L = json.load(open(p)); L["block.backrooms.mill_fixture"] = "Mill Leftovers"; open(p, "w").write(json.dumps(L, indent=1, ensure_ascii=False))
    for n, t, r in (("teal_pipe", "p_teal", 1.8), ("green_pipe", "p_green", 1.4), ("cream_pipe", "p_cream", 2.2), ("black_pipe", "p_black", 1.5), ("ribbed_tube", "ribs", 3.6), ("white_duct", "p_white", 5)):
        v = {}
        for ax in "xyz":
            for k in range(3): put(f"mill/{n}_{ax}{k or ''}", round_pipe(ax, t, r, k if n != "ribbed_tube" else 0))
            v[f"axis={ax}"] = [{"model": f"backrooms:block/mill/{n}_{ax}", "weight": 4}] + [{"model": f"backrooms:block/mill/{n}_{ax}{k}"} for k in (1, 2)]
        w(R + f"blockstates/mill_{n}.json", {"variants": v})
    put("mill/spout", slant("p_spout", 2.4, True)); put("mill/cream_spout", slant("p_cream", 2, False)); put("mill/sloping_duct", slant("p_white", 5, False))
    put("fisher_mill_debris", chips())
    for k in (1, 2): put(f"fisher_mill_chair_{k}", chair(k))
    w(R + "blockstates/fisher_mill_chair.json", {"variants": {f"facing={f}": [{"model": "backrooms:block/fisher_mill_chair" + n, "weight": m, **({"y": y} if y else {})} for n, m in (("", 5), ("_1", 4), ("_2", 1))] for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    # sheets of paper the size paper is, lying as they fell
    g = np.random.default_rng(5)
    for n, k in (("papers", 5), ("sheets", 12)):
        e = []
        for q in range(k): x, z = g.uniform(1.5, 14.5, 2); y = .1 + q * .03; c = "typed" if g.random() < .65 else "paper"; e.append({"from": [round(x - 1.65, 2), round(y, 3), round(z - 2.3, 2)], "to": [round(x + 1.65, 2), round(y + .02, 3), round(z + 2.3, 2)], "faces": {f: {"uv": [0, 0, 16, 16], "texture": "#" + c} for f in ("up", "down")}, "rotation": {"origin": [round(x, 2), round(y, 3), round(z, 2)], "x": round(float(g.normal(0, 2.4)), 1), "y": round(float(g.uniform(-90, 90)), 1), "z": round(float(g.normal(0, 2.4)), 1)}})
        put("mill/litter_" + n, e)


def duct():
    e = [B(3.2, 0, 3.2, 12.8, 16, 12.8, "galv")] + [B(2.6, y, 2.6, 13.4, y + 1, 13.4, "galv") for y in (0, 15)] + [D(f, 3.4, 1.2, 12.6, 14.8, a, "galv", (1, 1, 10, 15)) for f, a in ()]
    for k in range(2): e.append(B(3, 5 + k * 5, 3, 13, 5.3 + k * 5, 13, "galv"))
    return e + bolts("n", [(4, .5), (8, .5), (12, .5), (4, 15.5), (8, 15.5), (12, 15.5)], 2.6) + bolts("s", [(4, .5), (8, .5), (12, .5), (4, 15.5), (8, 15.5), (12, 15.5)], 13.4)


def pipe(t, r): return C("y", 8, 8, r, t, 0, 16, 8, ends="") + C("y", 8, 8, r + .45, t, 0, 1, 8) + C("y", 8, 8, r + .3, t, 7.7, 8.3, 8)


def chest(open_):
    e = [B(1.4, 0, 2.4, 14.6, 1, 13.6, "iron"), B(1.6, 1, 2.6, 14.4, 9, 13.4, "olive", "u" if not open_ else "u")] + [B(x, .6, 2.3, x + 1, 9, 13.7, "iron", "") for x in (3, 12)] + [B(1.3, 8.2, 2.3, 14.7, 9, 13.7, "iron", "" if not open_ else "u")]
    for x, s in ((1, 0), (14.4, 0)): e += [B(x, 5, 6, x + .6, 5.6, 10, "bare"), B(x, 5, 6, x + .6, 7, 6.6, "bare"), B(x, 5, 9.4, x + .6, 7, 10, "bare")]
    e += [D("n", 5, 3, 8.4, 5, 2.56, "plate")]
    if not open_: return e + [B(1.4, 9, 2.4, 14.6, 12.4, 13.6, "olive", "d"), B(2, 12.4, 3.2, 14, 13.4, 12.8, "olive", "d")] + [B(x, 9, 2.2, x + 1, 12.7, 13.8, "iron") for x in (3, 12)] + [B(x, 12.7, 3, x + 1, 13.6, 13, "iron", "d") for x in (3, 12)] + [B(7, 6.6, 1.9, 9, 10.4, 2.4, "bare"), B(7.3, 5.6, 1.4, 8.7, 7.6, 2.2, "brass"), D("n", 7.8, 6.2, 8.2, 7, 1.36, "black")]
    r = ("x", 45, (8, 9, 13.6)); lid = [B(1.4, 9, 13.4, 14.6, 20.2, 13.9, "olive", "", None), B(1.4, 9, 13.9, 14.6, 20, 16, "olive", "n"), B(1.4, 19.6, 12.2, 14.6, 20.2, 14, "olive")]
    return e + [D("u", 2, 3, 14, 13, 2.2, "black"), B(2.1, 1, 2.6, 13.9, 9, 3.1, "olive", "un"), B(2.1, 1, 12.9, 13.9, 9, 13.4, "olive", "us"), B(1.6, 1, 2.6, 2.1, 9, 13.4, "olive", "u"), B(13.9, 1, 2.6, 14.4, 9, 13.4, "olive", "u")] + lid + [B(x, 9, 13.2, x + 1, 20.3, 13.5, "iron") for x in (3, 12)] + [B(7, 5.4, 1.9, 9, 8.6, 2.4, "bare")]


def big_forklift():
    """The full-size one: two blocks wide, three long with its forks, two high. In its own coordinates; big_parts cuts it up."""
    e = [B(2.6, 4, 19, 29.4, 6, 46, "dark"), B(4.4, 3, 22, 27.6, 12, 34, "orange", "u"), B(4, 12, 20, 28, 13, 35, "tread_plate"), B(3.4, 4, 34, 28.6, 14, 45, "orange"), B(3.8, 14, 34.6, 28.2, 19.4, 46.4, "orange"), B(4.6, 19.4, 35.4, 27.4, 20.4, 45, "orange"), B(3.2, 5, 44.6, 28.8, 17, 47.4, "orange"), B(5, 6.4, 47.3, 27, 15.6, 47.8, "dark"), D("s", 6, 7.4, 26, 14.8, 47.84, "radiator")]
    e += [B(3, 7, 26.4, 4.4, 12.4, 34, "orange"), B(27.6, 7, 26.4, 29, 12.4, 34, "orange"), B(3.2, 7.4, 20, 4.4, 8.4, 27, "tread_plate"), B(27.6, 7.4, 20, 28.8, 8.4, 27, "tread_plate"), D("w", 36, 7, 43, 10, 3.36, "plate_yellow"), D("e", 36, 7, 43, 10, 28.64, "plate_yellow"), D("w", 28, 9, 32, 11, 2.96, "plate")]
    # mast, chains, carriage and forks
    for x, i in ((4.4, 1), (25.2, -1)): e += [B(x, .4, 16.6, x + 2.4, 32, 19.8, "dark"), B(x + (2.4 if i > 0 else -1.4), 1, 17, x + (3.8 if i > 0 else 0), 30, 19, "bare")]
    e += [B(4.4, y, 17.6, 27.6, y + 1.6, 19.6, "dark") for y in (13.6, 30.2)] + [B(5.4, 3, 15.2, 26.6, 4.8, 16.6, "iron"), B(5.4, 9.8, 15.2, 26.6, 11.6, 16.6, "iron"), B(5.4, 4.8, 15.4, 7, 21, 16.6, "iron"), B(25, 4.8, 15.4, 26.6, 21, 16.6, "iron"), B(5.4, 19.8, 15.4, 26.6, 21, 16.6, "iron")] + [B(x, 11.6, 15.6, x + .8, 19.8, 16.4, "iron") for x in (10.4, 15.6, 20.8)]
    e += C("y", 13, 18.6, 1.1, "dark", 3, 18) + C("y", 13, 18.6, .7, "bare", 18, 29.6) + C("y", 19, 18.6, 1.1, "dark", 3, 18) + C("y", 19, 18.6, .7, "bare", 18, 29.6) + [B(x, 11, 17.1, x + .8, 30, 17.6, "teeth") for x in (15, 16.4)]
    for x in (7, 21): e += [B(x, .3, 14.2, x + 4, 12, 15.4, "bare"), B(x, .3, 6, x + 4, 1.5, 15.4, "bare"), B(x + .3, .3, 1.4, x + 3.7, 1.1, 6, "bare"), B(x + .8, .3, -.4, x + 3.2, .8, 1.4, "bare")]
    # where you'd sit
    t = ("x", -10, (16, 14, 34)); e += [B(10.6, 13, 27, 21.4, 14.6, 34.6, "dark"), B(10.8, 14.6, 26.8, 21.2, 16.4, 34.4, "vinyl"), B(11.6, 16.4, 27.4, 20.4, 17, 33.8, "vinyl_torn"), B(10.8, 16, 33, 21.2, 25.4, 35, "vinyl", "", t), B(11.6, 17, 32.6, 20.4, 24.4, 33.1, "vinyl_torn", "s", t)]
    e += [B(8, 13, 20, 24, 19.6, 22, "orange"), B(8.6, 16.4, 21.9, 15, 19.2, 22.3, "controls", "n"), D("s", 17.4, 16.6, 20, 19.2, 22.05, "gauge"), D("s", 20.4, 16.6, 23, 19.2, 22.05, "gauge_volts"), B(15.3, 18, 22, 16.7, 22.4, 23.4, "dark", "", ("x", 22.5, (16, 18, 22)))]
    e += C("y", 16, 25.2, 3, "rubber", 21.6, 22.3, 16, ends="") + [D("u", 13, 22.2, 19, 28.2, 22, "wheel", both=True)]
    for k in range(3): e += C("y", 21 + k * 1.2, 23.4, .28, "bare", 18, 22.4, 4) + C("y", 21 + k * 1.2, 23.4, .55, ("red", "dark", "yellow")[k], 22.2, 23.4)
    # the guard overhead
    for x in (3.6, 26.8): e += [B(x, 13, 20.2, x + 1.6, 31, 21.8, "dark"), B(x, 19, 37.6, x + 1.6, 31, 39.2, "dark"), B(x, 30.6, 20.2, x + 1.6, 32, 39.2, "dark")]
    e += [B(5.2, 30.6, z, 26.8, 32, z + 1.6, "dark") for z in (20.2, 37.6)] + [B(5.2, 31, 23.4 + k * 2.6, 26.8, 31.6, 24.2 + k * 2.6, "dark") for k in range(5)]
    for x in (4.6, 24.4): e += C("z", x + 1.5, 28, 1.5, "bare", 18.6, 20.2, 8, ends="a") + [D("n", x + .3, 26.8, x + 2.7, 29.2, 18.5, "glass")] + [B(x, 14.6, 47.3, x + 2.4, 16.4, 48, "lamp_off")]
    e += C("y", 24, 41, 3, "galv", 20.4, 20.9, 16)[:2] + C("x", 23, 41.4, 2.4, "galv", 9.4, 22.6, 16) + C("x", 23, 41.4, 2.6, "dark", 12, 12.8, 16) + C("x", 23, 41.4, 2.6, "dark", 19, 19.8, 16) + C("y", 26, 37, .7, "rust", 19, 27)           # its gas bottle, and the exhaust
    # wheels: tyre, rim, hub and nuts
    for x0, x1, o in ((-.2, 4, -1), (28, 32.2, 1)):
        for z, r in ((24.6, 5), (41, 4.2)):
            e += C("x", r, z, r, "tyre", x0, x1, 16, cap="rubber") + C("x", r, z, r * .62, "cream", x0 - .15, x1 + .15, 16) + C("x", r, z, r * .3, "iron", x0 - .5, x1 + .5) + [B(*((x0 - .4, r + r * .45 * math.sin(k * 1.257) - .25, z + r * .45 * math.cos(k * 1.257) - .25, x0 - .1) if o < 0 else (x1 + .1, r + r * .45 * math.sin(k * 1.257) - .25, z + r * .45 * math.cos(k * 1.257) - .25, x1 + .4)), 0, 0, "bare") if False else
                  B(x0 - .4 if o < 0 else x1 + .1, r + r * .45 * math.sin(k * 1.257) - .25, z + r * .45 * math.cos(k * 1.257) - .25, x0 - .1 if o < 0 else x1 + .4, r + r * .45 * math.sin(k * 1.257) + .25, z + r * .45 * math.cos(k * 1.257) + .25, "bare", "e" if o < 0 else "w") for k in range(5)]
    return e


def big_parts(e, nx=2, nz=3):
    """Gives each piece to the block its middle is in; a model may reach a block out of its own."""
    parts = [[] for _ in range(nx * nz)]
    for q in e:
        i, j = (max(0, min(n - 1, int((q["from"][k] + q["to"][k]) / 32))) for k, n in ((0, nx), (2, nz))); q = json.loads(json.dumps(q))
        for v in [q["from"], q["to"]] + ([q["rotation"]["origin"]] if "rotation" in q else []): v[0] = round(v[0] - i * 16, 3); v[2] = round(v[2] - j * 16, 3)
        assert min(q["from"]) >= -16 and max(q["to"]) <= 32, q
        parts[j * nx + i].append(q)
    return parts


def shrunk(e, k, off):
    """The whole of a big thing, small enough for a slot."""
    e = json.loads(json.dumps(e))
    for q in e:
        for v in [q["from"], q["to"]] + ([q["rotation"]["origin"]] if "rotation" in q else []): v[:] = [round(a * k + o, 4) for a, o in zip(v, off)]
    return e


def bar(ax, a, b, p, q, r, t, rot=None):
    """A round rail that has to be tilted, so it's two boxes crossed, not eight sides."""
    out = []
    for g, h in ((r, r * .6), (r * .6, r)):
        lo, hi = {"x": ((a, p - g, q - h), (b, p + g, q + h)), "z": ((p - g, q - h, a), (p + g, q + h, b)), "y": ((p - g, a, q - h), (p + g, b, q + h))}[ax]; out.append(B(*lo, *hi, t, "", rot))
    return out


def guard_rail(): return C("x", 15, -2, .9, "yellow", 0, 16, 8, ends="") + C("x", 8.4, -2, .7, "yellow", 0, 16, 8, ends="") + C("y", 8, -2, .8, "yellow", .4, 15) + [B(6.4, 0, -3.6, 9.6, .5, -.4, "yellow", "d")] + bolts("u", [(7, -3), (9, -3), (7, -1), (9, -1)], .5, "dark", .25)


def stair_rail(right, top):
    x = 14 if right else 2; e = C("y", x, 8, .8, "yellow", .4, 15) + [B(x - 1.5, 0, 6.5, x + 1.5, .5, 9.5, "yellow", "d")]
    z0 = 8 if top else -3.3
    return e + bar("z", z0, 19.3, x, 15, 1, "yellow", ("x", 45, (x, 15, 8))) + bar("z", z0, 19.3, x, 8, .7, "yellow", ("x", 45, (x, 8, 8)))


def conveyor(run):
    u = "_run" if run else ""; b = B(2, 10, 0, 14, 10.5, 16, "belt" + u, "nsd"); b["faces"]["up"]["uv"] = [0, 0, 16, 16]
    e = [b, B(2, 7.2, 0, 14, 7.6, 16, "belt", "ns")] + [B(x, 8, 0, x + 1.2, 11.4, 16, "enamel", "ns") for x in (.4, 14.4)] + [B(x, 11.2, 0, x + 1.8, 11.8, 16, "enamel", "ns") for x in (.1, 14.1)]
    for z in (3, 8, 13): e += C("x", 9, z, .9, "roll" + u if z == 8 else "bare", 1.4, 14.6) + bolts("w", [(z, 9)], .4) + bolts("e", [(z, 9)], 15.6)
    for x in (.4, 14.2): e += [B(x, 0, 7, x + 1.4, 8, 8.4, "iron", "u"), B(x - .3, 0, 6.4, x + 1.7, .5, 9, "iron", "d")]
    return e + [B(1.8, 5.6, 7.3, 14.2, 6.6, 8.1, "iron", "ew")] + C("x", 6.4, 11.4, .7, "bare", 1.4, 14.6)


# ------------------------------------------------------------------ steel shelving, and what somebody has kept on it
def cloth(x, y, z, wd, t): return [B(x + (k % 2) * .15, y + k * .55, z + (k % 3) * .2, x + wd - (k % 2) * .2, y + k * .55 + .5, z + 6.4 - (k % 2) * .3, ("cloth_" + "abcd"[(t + k) % 4]), "") for k in range(4)]
def shoes(x, y, z, t):
    return [q for k in (0, 1) for q in (B(x + k * 1.9, y, z + k * .5, x + k * 1.9 + 1.5, y + .35, z + 4.2 + k * .5, "rubber"), B(x + .1 + k * 1.9, y + .35, z + .2 + k * .5, x + k * 1.9 + 1.4, y + 1, z + 4.1 + k * .5, t, "d"), B(x + .1 + k * 1.9, y + 1, z + 2.2 + k * .5, x + k * 1.9 + 1.4, y + 1.9, z + 4.1 + k * .5, t, "d"), B(x + .4 + k * 1.9, y + 1.9, z + 2.5 + k * .5, x + k * 1.9 + 1.1, y + 1.93, z + 3.8 + k * .5, "black", "d"))]
def jar(x, y, z, r, h, t): return C("y", x, z, r, "glass", y, y + h, 8) + C("y", x, z, r * .92, t, y + h, y + h + .6, 8)
def tin(x, y, z, t): return C("y", x, z, 1.05, t, y + .15, y + 2.3, 8, ends="") + C("y", x, z, 1.15, "bare", y, y + .2, 8) + C("y", x, z, 1.15, "bare", y + 2.2, y + 2.45, 8)
def carton(x, y, z, wd, h): return [B(x, y, z, x + wd, y + h, z + 6.6, "card", "d"), D("n", x + .5, y + .5, x + min(wd - .4, 3), y + min(h - .4, 2.2), z - .03, "typed", (1, 1, 14, 9))]
def books(x, y, z, seed):
    r = np.random.default_rng(seed); out = []
    for k in range(4): h = 2.9 + r.random() * 1.1; out += [B(x + k * .85, y, z, x + k * .85 + .75, y + h, z + 3.6, ("red", "blue", "olive", "vinyl", "cream")[int(r.integers(0, 5))], ""), B(x + k * .85 + .1, y + .1, z + .1, x + k * .85 + .65, y + h + .02, z + 3.62, "paper", "nd")]
    return out
def bear(x, y, z): return [B(x + .5, y, z + 1, x + 2.9, y + 2, z + 2.8, "fur"), B(x + .4, y + 2, z + .8, x + 3, y + 4, z + 2.8, "fur"), B(x + .2, y + 3.6, z + 1.5, x + 1, y + 4.5, z + 2.1, "fur"), B(x + 2.4, y + 3.6, z + 1.5, x + 3.2, y + 4.5, z + 2.1, "fur"), B(x + 1.2, y + 2.3, z + .4, x + 2.2, y + 3, z + .8, "sack"), B(x + 1.5, y + 2.75, z + .3, x + 1.9, y + 3, z + .4, "black"), B(x + 1, y + 3.1, z + .7, x + 1.3, y + 3.4, z + .8, "black"), B(x, y, z, x + 1.2, y + .9, z + 2, "fur"), B(x + 2.2, y, z, x + 3.4, y + .9, z + 2, "fur"), B(x - .1, y + 1, z + .8, x + .6, y + 1.9, z + 2.2, "fur"), B(x + 2.8, y + 1, z + .8, x + 3.5, y + 1.9, z + 2.2, "fur")]


def shelving(part, load):
    top, west = part >= 2, part % 2 == 1; px, i = (0, 1) if west else (16, -1); e = []; r = np.random.default_rng(part * 100 + load * 10 + 7)
    for z in (2, 15.2):                                                                             # slotted angle iron at the corners
        a, b = sorted((px, px + i * 1.5)); e += [B(a, 0, z, b, 16, z + .3, "galv", "ud" if not top else "d")]; a, b = sorted((px, px + i * .3)); zz = z if z < 8 else z - 1.2; e += [B(a, 0, zz, b, 16, zz + 1.5, "galv", "ud" if not top else "d")]
        for k in range(8): e.append(D("n" if z < 8 else "s", *(sorted((px + i * .6, px + i * 1))[0], k * 2 + .5, sorted((px + i * .6, px + i * 1))[1], k * 2 + 1.5), z - .02 if z < 8 else z + .32, "black"))
    for sy in {0: (1, 7, 13), 1: (3, 9, 14.5)}[top]:
        e += [B(0, sy + .7, 2.3, 16, sy + 1, 15.2, "galv", "ew"), B(0, sy, 2.3, 16, sy + 1.3, 2.6, "galv", "ew"), B(0, sy, 14.9, 16, sy + 1.3, 15.2, "galv", "ew")] + bolts("n", [(px + i * .8, sy + .35), (px + i * .8, sy + .95)], 2, "dark", .22)
        if not load: continue
        x, room = .7 if not west else 1.8, 4.6 if sy not in (13, 14.5) else 6
        while x < 12.2:
            if r.random() > (.45 if load == 1 else .93): x += 3.4; continue
            y, z, k = sy + 1, 3.2 + r.random() * 2.2, int(r.integers(0, 8))
            if k == 0: q, wd = cloth(x, y, z, 4.4, int(r.integers(0, 4))), 4.7
            elif k == 1: q, wd = shoes(x, y, z, ("vinyl", "rubber", "red", "cloth_b")[int(r.integers(0, 4))]), 3.9
            elif k == 2: q, wd = [v for m in range(2) for v in jar(x + 1.1 + m * 2.4, y, z + 1.4 + m * .8, 1.05, 2.4 + m * .5, ("bare", "brass")[m])], 4.9
            elif k == 3: q, wd = [v for m in range(2) for v in tin(x + 1.2 + m * 2.4, y, z + 1.4 + (m % 2), ("red", "cream", "green", "blue")[int(r.integers(0, 4))])], 5
            elif k == 4: q, wd = books(x, y, z, int(r.integers(0, 999))), 3.8
            elif k == 5 and room > 4.5: q, wd = bear(x + .2, y, z), 4
            elif k == 6: q, wd = sack(x + .3, y, z, 4.4, 5, 2.6, 0, False), 5.2
            else: h = 2.4 + r.random() * 1.8; q = carton(x, y, z, 4.2, h) + (cloth(x + .4, y + h, z + .3, 3.4, 1)[:2] if room > 5 else []); wd = 4.5
            if x + wd <= (15.6 if west else 14.4): e += q
            x += wd + .3 + r.random() * .6
    x = .35 if west else 15.35; e += [B(x, -1.2, 8.3, x + .3, 17.2, 9.1, "galv", "ud", ("x", a, (x, 8, 8.7))) for a in (45, -45)]                      # the X on the end
    if top: e += [B(-2.5, 3.6, 15.2, 18.5, 4.4, 15.45, "galv", "ew", ("z", a, (8, 4, 15.3))) for a in (45, -45)]
    return e


# ------------------------------------------------------------------ Momo's den: what she keeps, what she sleeps on, and the chest
def tumbled(els, a, o=(8, 0, 8)):
    """A thing knocked round by a turn; pieces that lean already are left as they are."""
    for q in els:
        if "rotation" not in q: q["rotation"] = {"origin": list(o), "axis": "y", "angle": a}
    return els
def bottle(x, z, h, t="bottle"): return C("y", x, z, .95, t, 0, h * .62, 8) + C("y", x, z, .65, t, h * .62, h * .74, 8) + C("y", x, z, .35, t, h * .74, h, 4) + [D("n", x - .7, h * .16, x + .7, h * .46, z - .98, "typed", (1, 1, 14, 9))]
def blockcube(x, y, z, t, s=1.8, a=22.5): return [B(x, y, z, x + s, y + s, z + s, t, "", ("y", a))]


def hoard(v):
    if v == 0: return shoes(1.2, 0, 1, "vinyl") + tumbled(shoes(6, 0, 7.6, "red"), 22.5, (8, 0, 10)) + tumbled(shoes(10.4, 0, 2, "cloth_b"), -22.5, (12, 0, 4)) + shoes(1.6, 0, 9.6, "rubber") + tumbled(shoes(6.4, 1.6, 4, "vinyl"), 45, (8, 0, 6)) + tumbled(shoes(11, 0, 10.4, "cloth_a"), 22.5, (13, 0, 12))
    if v == 1:
        car = [B(9, .5, 9.6, 14, 1.6, 12, "red"), B(10.2, 1.6, 9.9, 12.9, 2.6, 11.7, "glass"), B(10.4, 2.6, 10, 12.7, 2.8, 11.6, "red")] + [q for x in (10, 13) for z in (9.4, 11.8) for q in C("z", x, .6, .6, "rubber", z, z + .4)]
        return bear(2, 0, 2.4) + tumbled(car, 22.5, (11, 0, 11)) + blockcube(9, 0, 3, "pale_wood") + blockcube(11.4, 0, 3.6, "blue", 1.8, 45) + blockcube(10.2, 1.8, 3.2, "red", 1.6, 0) + C("y", 3.8, 11.4, 1.6, "yellow", .6, 2.4) + C("y", 3.8, 11.4, 1.1, "yellow", .1, 2.9) + blockcube(6.8, 0, 8, "green", 1.5) + blockcube(7, 0, 13, "pale_wood", 1.6, 45)
    if v == 2: return bottle(2.4, 3, 6.4) + bottle(5.4, 2.4, 5.2, "brown_glass") + bottle(4.2, 6, 7, "brown_glass") + jar(8.6, 0, 3.4, 1.3, 2.8, "brass") + bottle(12.6, 4, 6.2) + bottle(10.4, 7.2, 5.4) + jar(13, 0, 8.4, 1.1, 2.2, "bare") + tin(6.8, 0, 9.4, "green") + C("x", 1, 12, 1, "bottle", 3, 8) + C("x", 1, 12, .4, "bottle", 8, 10.4, 4) + C("z", 14, 1, .95, "brown_glass", 9.6, 14.6) + tin(2.4, 0, 9.6, "red")
    return tumbled(cloth(1, 0, 1.4, 7, 0), 22.5, (5, 0, 5)) + tumbled(cloth(7.6, 0, 7, 7, 1), -22.5, (11, 0, 10)) + tumbled(cloth(4.6, 2.2, 4.6, 6.4, 2), 45, (8, 0, 8)) + tumbled([B(1.6, 0, 9.4, 5.6, .7, 14.6, "cloth_d"), B(5, .3, 11, 7.4, .9, 13, "cloth_a"), B(10, 0, 1.4, 13.6, .6, 6, "cloth_c"), B(11, .6, 2, 14.4, 1.1, 4.4, "cloth_b")], -22.5)


def nest(v):
    r = np.random.default_rng(40 + v); e = [B(0, 0, 0, 16, .6, 16, "cloth_c", "d")]
    for k in range(5): x, z = r.uniform(0, 9), r.uniform(0, 10); e.append(B(x, .6, z, x + r.uniform(4, 7), .95 + .16 * k, z + r.uniform(3, 6), "cloth_" + "abcd"[k % 4], "d", ("y", float(r.choice([-45, -22.5, 0, 22.5, 45])))))
    for k in range(26): x, y, z, L = r.uniform(1, 9), r.uniform(.7, 2.6), r.uniform(1.5, 14.5), r.uniform(4, 8); e.append(B(x, y, z, x + L, y + .35, z + .35, ("dark_wood", "wood", "rust")[k % 3 if k % 7 else 2], "", ("y", float(r.choice([-45, -22.5, 22.5, 45, 0])), (8, y, 8))))
    return e


def den_chest(state):
    """The rusted chest, darker and older, with chains round it and a padlock until you've beaten it off."""
    e = [dict(q, faces={k: dict(f, texture={"#olive": "#den_olive"}.get(f["texture"], f["texture"])) for k, f in q["faces"].items()}) for q in chest(state == "open")]
    e = [q for q in e if q["faces"].get("north", {}).get("texture") != "#brass" and not any(f["texture"] == "#black" and q["from"][2] < 2 for f in q["faces"].values())]
    if state != "locked": return e
    for k in range(14): x = 1.6 + k * .95; e.append(B(x, 7.6 + .35 * (k % 2), 1.55, x + .8, 8.3 + .35 * (k % 2), 2.1, "iron", "", ("z", 22.5 * (1 if k % 2 else -1))))
    return e + [B(6.1, 3.2, .7, 9.9, 7, 1.9, "brass"), B(6.4, 3.5, .5, 9.6, 6.7, .75, "brass", "s"), B(6.8, 7, 1, 7.5, 9, 1.7, "bare"), B(8.5, 7, 1, 9.2, 9, 1.7, "bare"), B(6.8, 8.6, 1, 9.2, 9.3, 1.7, "bare"), D("n", 7.6, 4.2, 8.4, 5.6, .48, "black")]


# ------------------------------------------------------------------ the search: seven brass tags, the hooks they go on, and the whistle
TAGS = range(8, 15)
def tag_pictures():
    for n in TAGS:
        q = 4; im = Image.new("RGBA", (32 * q, 32 * q), (0, 0, 0, 0)); d = ImageDraw.Draw(im); m = Image.new("L", im.size, 0); e = ImageDraw.Draw(m)
        e.ellipse([4, 4, 123, 123], fill=255); e.ellipse([57, 11, 71, 25], fill=0)
        a = np.asarray(Image.fromarray(metal((172, 136, 66), 32, .3, .14, False).clip(0, 255).astype("uint8")).resize(im.size, Image.BICUBIC), float); y, x = np.mgrid[0:128, 0:128]; r = np.hypot(x - 63.5, y - 63.5)
        a[(r > 52) & (r < 60)] *= .72; a[(r > 48) & (r <= 52)] *= 1.18; im = Image.fromarray(a.clip(0, 255).astype("uint8")).convert("RGBA"); d = ImageDraw.Draw(im)
        d.text((66, 76), str(n), font=FONT(62), fill=(212, 178, 104, 255), anchor="mm"); d.text((64, 74), str(n), font=FONT(62), fill=(52, 36, 16, 255), anchor="mm"); im.putalpha(m)
        o = np.asarray(im.resize((32, 32), Image.LANCZOS), float).copy(); o[..., 3] = (o[..., 3] > 128) * 255; save(f"tag_{n}", o)
    im = Image.fromarray(boards((78, 58, 44), 64, 2, .55, .25).clip(0, 255).astype("uint8")); d = ImageDraw.Draw(im)
    for n in TAGS: x, y = hook(n); d.text((64 - x * 4, 64 - (y + 1.9) * 4), str(n), font=FONT(7), fill=(196, 188, 166), anchor="mm")                 # painted over each hook, so the board says what it wants
    save("hook_board", over(np.asarray(im, float), np.clip(clouds(64, 5) * 1.6 - .8, 0, 1) * .5, (60, 46, 36)))


def hook(n): k = n - 8; return (13.1 - 3.4 * k, 11.2) if k < 4 else (11.4 - 3.4 * (k - 4), 5.2)
def hooks_board():
    e = [B(1, 1, 14.9, 15, 15, 16, "dark_wood", "s"), D("n", 0, 0, 16, 16, 14.86, "hook_board")]; e[-1] = D("n", 1, 1, 15, 15, 14.86, "hook_board", (1, 1, 15, 15))
    for n in TAGS: x, y = hook(n); e += [B(x - .22, y - .1, 13.3, x + .22, y + .34, 14.9, "bare"), B(x - .22, y + .3, 13.3, x + .22, y + .9, 13.7, "bare")]
    return e + bolts("n", [(1.8, 1.8), (14.2, 1.8), (1.8, 14.2), (14.2, 14.2)], 14.8, "rust", .3)
def tag_hung(n): x, y = hook(n); return [D("n", x - 1.45, y - 2.6, x + 1.45, y + .5, 14.1, f"tag_{n}", both=True)]
def tag_item(n): return [D("n", 3, 1, 13, 11, 7.55, f"tag_{n}"), D("s", 3, 1, 13, 11, 8.45, f"tag_{n}")] + C("z", 8, 6, 4.55, "brass", 7.8, 8.2, 16) + [B(7.8, 10, 7.85, 8.2, 13.6, 8.15, "bare")]
def whistle():
    return (C("y", 8, 8, 1, "brass", 0, 3, 8) + C("y", 8, 8, 1.5, "bare", .6, 1.2, 8) + C("y", 8, 8, 2.6, "brass", 3, 4.4, 16) + C("y", 8, 8, 1.7, "bore", 4.4, 5.4, 8) + C("y", 8, 8, 2.6, "brass", 5.4, 13, 16)
            + C("y", 8, 8, 2.75, "bare", 9, 9.6, 16) + C("y", 8, 8, 2, "brass", 13, 13.8, 8) + C("y", 8, 8, .8, "brass", 13.8, 15, 8) + [B(10.2, 2, 7.6, 13.4, 2.8, 8.4, "iron", "", ("z", 22.5))] + C("z", 13.2, 3.7, .7, "red", 7, 9, 8))


HELD = {"gui": {"rotation": [18, 160, 0], "translation": [0, 1, 0], "scale": [1.1, 1.1, 1.1]}, "ground": {"translation": [0, 2, 0], "scale": [.5, .5, .5]}, "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [.9, .9, .9]},
        "thirdperson_righthand": {"rotation": [10, 160, 0], "translation": [0, 2, 1.5], "scale": [.42, .42, .42]}, "firstperson_righthand": {"rotation": [0, 170, 0], "translation": [.5, 4.5, 0], "scale": [.45, .45, .45]}}


def search():
    tag_pictures(); put("mill/hooks", hooks_board(), {"rotation": [20, 155, 0], "translation": [0, 0, 0], "scale": [.75, .75, .75]})
    face = {"north": 0, "east": 90, "south": 180, "west": 270}; parts = [{"when": {"facing": f}, "apply": {"model": "backrooms:block/mill/hooks", "y": y}} for f, y in face.items()]
    for n in TAGS:
        put(f"mill/hooks_{n}", tag_hung(n)); put(f"mill/tag_{n}", tag_item(n), whole=HELD); w(R + f"items/mill_tag_{n}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/mill/tag_{n}"}})
        parts += [{"when": {"facing": f, f"tag_{n}": "true"}, "apply": {"model": f"backrooms:block/mill/hooks_{n}", "y": y}} for f, y in face.items()]
    put("mill/whistle", whistle(), whole={**HELD, "gui": {"rotation": [18, 145, -30], "translation": [0, 0, 0], "scale": [.95, .95, .95]}})
    w(R + "items/mill_whistle.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/mill/whistle"}}); w(R + "items/mill_hooks.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/mill/hooks"}})
    w(R + "blockstates/mill_hooks.json", {"multipart": parts}); p = R + "lang/en_us.json"; lang = json.load(open(p)); lang["block.backrooms.mill_hooks"] = "Seven Hooks"; lang["item.backrooms.mill_whistle"] = "The Mill's Whistle"
    for n in TAGS: lang[f"item.backrooms.mill_tag_{n}"] = f"Brass Tag {n}"
    open(p, "w").write(json.dumps(lang, indent=1, ensure_ascii=False))
    for q in ("wither_immune", "dragon_immune"):
        p = M.ROOT + f"/src/main/resources/data/minecraft/tags/block/{q}.json"; d = json.load(open(p)); d["values"] += [x for x in ["backrooms:mill_hooks"] if x not in d["values"]]; json.dump(d, open(p, "w"), indent=1)


# ------------------------------------------------------------------ writing them down
def put(path, e, gui=None, whole=None):
    for q in e: assert all(-16 <= v <= 32 for v in q["from"] + q["to"]), (path, q["from"], q["to"])                 # the game refuses anything further out
    tex = sorted({f["texture"][1:] for q in e for f in q["faces"].values()})
    m = {"parent": "minecraft:block/block", "ambientocclusion": True, "textures": {**{t: T(t) for t in tex}, "particle": T(tex[0])}, "elements": e}
    if gui: m["display"] = {"gui": gui}
    if whole: m["display"] = whole
    w(R + f"models/block/{path}.json", m); COUNT[path] = (len(e), sum(len(q["faces"]) for q in e))


COUNT = {}
PLAIN = dict(roller_mill=roller_mill, blower=blower, sifter=sifter, gearbox=gearbox, tank=tank, hopper=hopper, panel=panel, purifier=purifier, bag_packer=bag_packer, motor=motor, elevator=elevator, dust_collector=dust_collector, scale=scale, belt_wheel=belt_wheel,
             pipe_rack=pipe_rack, tool_rack=tool_rack, workbench=workbench, shelf=shelf, crate=crate, drum=drum, sacks=sacks, pipe_shelf=pipe_shelf, desk=desk, filing_cabinet=filing_cabinet, chair=chair, control_desk=control_desk, boiler=boiler, valve=valve, forklift=forklift,
             forklift_mast=forklift_mast, dead_generator=engine, outlet=outlet, clock=clock, lever_box=lever_box, button_station=button_station, wall_shelf=wall_shelf, calendar=calendar, bulb=bulb, door_rail=door_rail, duct=duct)
FLAT = {"tool_rack", "panel", "outlet", "clock", "lever_box", "button_station", "wall_shelf", "calendar", "door_rail"}           # hung on a wall: seen from the front in a slot


def main():
    materials(); details()
    front = {"rotation": [20, 155, 0], "translation": [0, 0, 0], "scale": [.75, .75, .75]}
    for n, f in PLAIN.items(): put("fisher_mill_" + n, f(), front if n in FLAT else None)
    for n in ("roller_mill", "sifter", "purifier", "bag_packer", "motor", "belt_wheel"): put("mill/running_" + n, PLAIN[n](True))
    for k in (0, 1): put(f"mill/dynamo_{k}", engine(bool(k))); put(f"mill/breaker_{k}", lever_box(bool(k)), front); put("fisher_mill_industrial_lamp_" + ("on" if k else "off"), lamp(k)); put("fisher_mill_rusted_chest" + ("_open" if k else ""), chest(k))
    put("rusted_pipe", pipe("rust", 2.2)); put("fisher_mill_yellow_pipe", pipe("yellow", 1.4))
    whole = big_forklift()
    for k, q in enumerate(big_parts(whole)): put(f"fisher_mill_big_forklift_p{k}", q)
    put("fisher_mill_big_forklift_item", shrunk(whole, .36, (2.2, 2, -.6))); w(R + "items/fisher_mill_big_forklift.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/fisher_mill_big_forklift_item"}})
    put("fisher_mill_guard_rail", guard_rail())
    for side in (0, 1):
        for top in (0, 1): put("fisher_mill_stair_rail_" + ("right" if side else "left") + ("_top" if top else ""), stair_rail(side, top))
    for k in (0, 1): put(f"mill/conveyor_{k}", conveyor(k))
    for part in range(4):
        for load in range(3): put(f"fisher_mill_steel_shelving_{part}_{load}", shelving(part, load))
    for v in range(4): put(f"momo_hoard_{v}", hoard(v)); put(f"momo_nest_{v}", nest(v))
    for n, st in (("", "shut"), ("_locked", "locked"), ("_open", "open")): put("momo_den_chest" + n, den_chest(st))
    search(); fixtures()
    print(len(COUNT), "models; most parts:", sorted(COUNT.items(), key=lambda q: -q[1][1])[:8])


if __name__ == "__main__": main()
