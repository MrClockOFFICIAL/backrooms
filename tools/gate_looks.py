"""The RDD's materials, tier by tier: 1 scrap and copper, 2 a 1990s laboratory, 3 clean dark metal."""
from PIL import Image, ImageDraw, ImageFont
from gatebake import *


def font(n, bold=True): return ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans" + ("-Bold" if bold else "") + ".ttf", n)


def plate(lines, bg, ink, w=96, h=48, n=13, edge=None):
    im = Image.new("RGB", (w, h), bg); d = ImageDraw.Draw(im)
    if edge: d.rectangle((1, 1, w - 2, h - 2), outline=edge)
    for i, s in enumerate(lines): d.text(((w - d.textlength(s, font=font(n))) / 2, 4 + i * (n + 3)), s, fill=ink, font=font(n))
    return picture(im)


def crt():
    im = Image.new("RGB", (64, 48), (6, 20, 10)); d = ImageDraw.Draw(im); r = np.random.default_rng(3)
    for i in range(9): d.rectangle((5, 4 + i * 5, 5 + int(r.integers(12, 50)), 5 + i * 5), fill=(96, 255, 128))
    a = np.asarray(im).astype(float); a[::2] *= .72; y, x = np.mgrid[0:48, 0:64]; a *= (1.15 - .9 * (((x - 32) / 64) ** 2 + ((y - 24) / 48) ** 2))[..., None]; return picture(Image.fromarray(a.clip(0, 255).astype(np.uint8)))


def desktop():
    im = Image.new("RGB", (80, 60), (22, 104, 108)); d = ImageDraw.Draw(im); d.rectangle((0, 54, 79, 59), fill=(190, 188, 180)); d.rectangle((2, 55, 14, 58), fill=(150, 148, 142))
    d.rectangle((14, 6, 70, 46), fill=(198, 196, 188), outline=(90, 90, 90)); d.rectangle((15, 7, 69, 12), fill=(24, 36, 120))
    for i, v in enumerate((30, 18, 38, 24)): d.rectangle((20, 18 + i * 7, 64, 19 + i * 7), fill=(120, 118, 112)); d.rectangle((20 + v, 16 + i * 7, 23 + v, 21 + i * 7), fill=(60, 58, 56))
    for i in range(3): d.rectangle((3, 6 + i * 13, 9, 12 + i * 13), fill=(222, 214, 150))
    return picture(im)


def modern():
    im = Image.new("RGB", (112, 64), (9, 11, 15)); d = ImageDraw.Draw(im); d.rectangle((5, 5, 34, 7), fill=(225, 230, 235)); d.ellipse((100, 4, 105, 9), fill=(120, 230, 160))
    for i in range(4):
        y = 18 + i * 11; d.rectangle((5, y - 4, 78, y + 5), fill=(16, 19, 26)); d.line([(x, y + 3 * math.sin(x / (4.2 + i) + i * 2)) for x in range(5, 79)], fill=(255, 176, 70) if i == 2 else (214, 226, 236)); d.rectangle((84, y - 2, 84 + (18, 10, 21, 14)[i], y + 1), fill=(90, 140, 200))
    return picture(im)


def readout(c, bg=(8, 10, 13)):
    im = Image.new("RGB", (48, 24), bg); d = ImageDraw.Draw(im); d.text((3, 3), "74.2", fill=c, font=font(14)); return picture(im)


BLACK = metal((30, 30, 32), streak=0, wear=.45)
GLASS = lambda c: (lambda u, v, w, h, s: np.array(c, float) * (.55 + .5 * np.abs(np.cos((u / max(w, 1) - .3) * 3)))[..., None])
COMMON = dict(rubber=flat((26, 26, 28)), black=BLACK, red=flat((176, 34, 26), 14), white=flat((214, 212, 204)), lens=flat((236, 234, 228), 6), dead=flat((40, 38, 37)), fire=fire, steel=metal((142, 146, 150), brushed=.2), coal=lambda u, v, w, h, s: np.array((26, 25, 27)) * (.5 + 1.1 * noise(128, u * 2, v * 2, s))[..., None],
              bolt=metal((176, 174, 168), streak=0, blot=.2, wear=.2), brass=metal((186, 142, 66), streak=.1, wear=.5), ceramic=metal((206, 200, 186), streak=.06, blot=.07, wear=.15), water=glow((66, 150, 196)), amber=glow((255, 168, 40)), green=glow((70, 226, 110)), redlit=glow((255, 48, 30)), needle=flat((190, 36, 24), 4))
MAT = {
 1: COMMON | dict(body=metal((122, 104, 88), (138, 74, 38), .46, .2), alt=metal((150, 96, 64), (86, 128, 108), .36, .2), dark=metal((58, 52, 48), (96, 56, 34), .34), copper=metal((204, 116, 66), (92, 142, 120), .2, wear=.55), wind=ribs((206, 116, 64), (60, 30, 18), 4), windv=ribs((206, 116, 64), (60, 30, 18), 4, "v"),
     drum=metal((96, 66, 50), (150, 80, 38), .5, .3), paint=metal((92, 104, 84), (138, 74, 38), .42, .2), vent=slats((104, 90, 78), (24, 20, 18)), hazard=hazard((198, 152, 46), (38, 34, 30), .46), dial=dial((216, 206, 178), (56, 48, 40), (170, 60, 40)), cable=metal((44, 42, 40), wear=.1), cable2=metal((128, 44, 32), wear=.1), tape=metal((70, 74, 78), wear=.1),
     wood=wood((132, 94, 58)), tread=tread((108, 94, 82), rust=(138, 74, 38), much=.42), case=metal((134, 122, 102), (128, 66, 34), .34), glow=glow((255, 190, 100)), screen=crt(), label=plate(["RDD-1", "HOT"], (196, 178, 130), (70, 30, 20), edge=(90, 60, 40)), key=metal((206, 196, 170), wear=.15)),
 2: COMMON | dict(body=metal((132, 138, 142), streak=.14), alt=metal((92, 100, 108)), dark=metal((48, 51, 55)), copper=metal((192, 112, 62), wear=.5), wind=ribs((196, 114, 60), (70, 34, 18), 3), windv=ribs((196, 114, 60), (70, 34, 18), 3, "v"),
     drum=metal((150, 154, 156)), paint=metal((196, 150, 40), (110, 74, 44), .24, .16, wear=.5), vent=slats((112, 118, 122), (28, 30, 34)), hazard=hazard((228, 182, 38), (32, 32, 34), .14), dial=dial((238, 236, 226), (36, 36, 40), (206, 44, 32)), cable=metal((34, 35, 38), wear=.1), cable2=metal((164, 38, 30), wear=.1), tape=metal((206, 176, 40), wear=.1),
     wood=metal((120, 124, 128)), tread=tread((126, 131, 135)), case=metal((210, 200, 172), streak=.06, blot=.07, wear=.2), glow=glow((255, 206, 120)), screen=desktop(), label=plate(["GEN 2", "480 V"], (232, 230, 220), (150, 24, 20), edge=(150, 24, 20)), key=metal((226, 220, 200), streak=0, wear=.1), pipe=metal((168, 52, 38), wear=.4)),
 3: COMMON | dict(body=metal((58, 62, 70), streak=.05, blot=.08, wear=.5), alt=metal((38, 41, 48), streak=.04, blot=.08, wear=.45), dark=metal((22, 24, 28), streak=0, wear=.5), copper=metal((150, 158, 170), streak=0, brushed=.15), wind=ribs((112, 118, 130), (22, 24, 28), 2), windv=ribs((112, 118, 130), (22, 24, 28), 2, "v"),
     drum=metal((74, 79, 88), streak=0, brushed=.12), paint=metal((82, 88, 98), streak=0), vent=slats((44, 48, 55), (10, 11, 14), 4), hazard=hazard((214, 220, 226), (34, 37, 43), .0), dial=dial((14, 16, 20), (200, 210, 220), (255, 176, 70)), cable=metal((52, 55, 62), streak=0, wear=.15), cable2=metal((196, 204, 214), streak=0, wear=.1), tape=metal((160, 168, 178), streak=0),
     wood=metal((46, 50, 57)), tread=tread((60, 64, 72)), case=metal((80, 86, 95), streak=0, blot=.06), glow=glow((214, 234, 255), .6), screen=modern(), label=plate(["RDD 3"], (28, 31, 36), (216, 226, 236), h=26), key=metal((44, 47, 54), streak=0, wear=.2), read=readout((190, 224, 255)), steel=metal((168, 175, 186), streak=0, brushed=.2)),
}
MAT[1]["read"] = MAT[1]["dial"]; MAT[2]["read"] = readout((255, 90, 60), (30, 8, 6)); MAT[1]["pipe"] = MAT[1]["copper"]; MAT[3]["pipe"] = MAT[3]["steel"]
