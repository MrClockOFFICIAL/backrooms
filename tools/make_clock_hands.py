#!/usr/bin/env python3
"""The clock tower's moving parts and what's drawn with them: the dial's marks, a wheel, light along an avenue, the tower from far off."""
import math, random
from pathlib import Path
from PIL import Image, ImageDraw
import numpy as np
OUT = Path(__file__).resolve().parent.parent / 'src/main/resources/assets/backrooms/textures/entity/clock'
OUT.mkdir(parents=True, exist_ok=True)
R = random.Random(12)
NUM = 'XII I II III IIII V VI VII VIII IX X XI'.split()

def speck(im, n=9):
    a = np.array(im).astype(int); r = np.random.RandomState(4)
    a[..., :3] = np.clip(a[..., :3] + r.randint(-n, n + 1, a.shape[:2])[..., None], 0, 255)
    return Image.fromarray(a.astype('uint8'))

def dial():
    S = 336; c = S / 2; im = Image.new('RGBA', (S, S), (0, 0, 0, 0)); d = ImageDraw.Draw(im); ink = (30, 28, 30, 255)
    for m in range(60):
        a = math.radians(m * 6); r0, r1, w = (c * .90, c * .955, 5) if m % 5 == 0 else (c * .925, c * .955, 2)
        d.line([c + math.sin(a) * r0, c - math.cos(a) * r0, c + math.sin(a) * r1, c - math.cos(a) * r1], fill=ink, width=w)
    d.ellipse([c * .035, c * .035, S - c * .035, S - c * .035], outline=ink, width=3)
    for r in (.62, .885): d.ellipse([c - c * r, c - c * r, c + c * r, c + c * r], outline=ink, width=2)
    for h, n in enumerate(NUM):
        H = 34; ws = [9 if q == 'I' else 24 for q in n]; W = sum(ws) + 6; t = Image.new('RGBA', (W, H + 4), (0, 0, 0, 0)); g = ImageDraw.Draw(t); x = 3
        for q, w in zip(n, ws):
            if q == 'I':
                g.rectangle([x + 2, 1, x + 6, H], fill=ink); g.rectangle([x, 1, x + 8, 3], fill=ink); g.rectangle([x, H - 2, x + 8, H], fill=ink)
            elif q == 'V':
                g.line([x + 3, 2, x + 12, H], fill=ink, width=6); g.line([x + 21, 2, x + 12, H], fill=ink, width=3); g.rectangle([x, 1, x + 8, 3], fill=ink); g.rectangle([x + 16, 1, x + 23, 3], fill=ink)
            else:
                g.line([x + 3, 2, x + 20, H], fill=ink, width=6); g.line([x + 20, 2, x + 3, H], fill=ink, width=3)
                for y in (1, H - 2): g.rectangle([x, y, x + 8, y + 2], fill=ink); g.rectangle([x + 16, y, x + 23, y + 2], fill=ink)
            x += w
        t = t.rotate(-h * 30, expand=True, resample=Image.NEAREST); a = math.radians(h * 30); r = c * .755
        im.alpha_composite(t, (int(c + math.sin(a) * r - t.width / 2), int(c - math.cos(a) * r - t.height / 2)))
    im.save(OUT / 'dial.png')

def moon():
    """The moon of the thirteenth hour: the dial's marks on a pale, pitted disc."""
    S = 336; c = S / 2 - .5; r = np.random.RandomState(13); y, x = np.mgrid[0:S, 0:S]; e = np.hypot(x - c, y - c); v = np.full((S, S), 226.)
    for _ in range(46):
        a, q, k = r.rand() * 6.283, r.rand() ** .5 * c * .9, 4 + r.rand() ** 3 * 34; h = np.hypot(x - c - np.cos(a) * q, y - c - np.sin(a) * q)
        v -= np.where(h < k, 13 * (1 - (h / k) ** 4), 0); v += np.where(abs(h - k) < 1.6, 9, 0)
    v += r.randn(S, S) * 2; v *= 1 - .22 * (e / c) ** 4; a = np.zeros((S, S, 4)); a[..., 0] = v * .985; a[..., 1] = v; a[..., 2] = v * 1.01; a[..., 3] = np.where(e < c, 255, 0)
    im = Image.fromarray(np.clip(a, 0, 255).astype('uint8')); d = np.array(Image.open(OUT / 'dial.png')); d[..., 3] = d[..., 3] // 2; im.alpha_composite(Image.fromarray(d)); im.save(OUT / 'moon_face.png')

def wheel():
    S = 128; c = S / 2 - .5; a = np.zeros((S, S, 4), 'uint8'); r = np.random.RandomState(3)
    for y in range(S):
        for x in range(S):
            q = math.hypot(x - c, y - c); t = math.atan2(y - c, x - c)
            tooth = 63 if math.cos(t * 24) > -.1 else 56.5
            sp = abs(((t + math.pi / 6) % (math.pi / 3)) - math.pi / 6) * q < 4.5
            if (q < tooth and q > 44) or (q < 14 and q > 4) or (sp and q < 46 and q > 4):
                k = 1.12 if y < c - 6 else .92
                if 46 < q < 48 or 53 < q < 54.5 or 11 < q < 12.5: k *= .72
                k *= 1 + r.randint(-6, 7) / 100
                a[y, x] = [min(255, int(v * k)) for v in (176, 134, 62)] + [255]
    Image.fromarray(a).save(OUT / 'wheel.png')

def light():
    a = np.zeros((16, 32, 4), 'uint8')
    for x in range(32):
        e = 1 - abs(x - 15.5) / 16; v = min(1, e * 1.7) ** 1.4
        a[:, x] = [255, 238, 196, int(255 * v)]
    Image.fromarray(a).save(OUT / 'light.png')
    a = np.zeros((32, 16, 4), 'uint8')
    for y in range(32): a[y, :] = [255, 238, 196, int(255 * (y / 31) ** 2)]
    Image.fromarray(a).save(OUT / 'light_up.png')

def halo():
    a = np.zeros((32, 32, 4), 'uint8')
    for y in range(32):
        for x in range(32):
            v = max(0, 1 - ((x - 15.5) ** 2 + (y - 15.5) ** 2) ** .5 / 15.5) ** 2
            a[y, x] = [255, 232, 180, int(255 * v)]
    Image.fromarray(a).save(OUT / 'halo.png')

def metal():
    im = Image.new('RGBA', (32, 16), (0, 0, 0, 255)); d = ImageDraw.Draw(im)
    d.rectangle([0, 0, 15, 15], fill=(38, 36, 40, 255)); d.rectangle([16, 0, 31, 15], fill=(172, 130, 58, 255))
    speck(im, 7).save(OUT / 'metal.png')

def steel():
    """Blued spring steel, drawn out thin: long scratches along it, straw-coloured where it has been bent most."""
    im = Image.new('RGBA', (32, 32), (74, 88, 116, 255)); d = ImageDraw.Draw(im)
    for y in range(0, 32, 3): d.line([0, y, 31, y], fill=(58, 70, 96, 255))
    for y in (0, 1, 30, 31): d.line([0, y, 31, y], fill=(150, 160, 176, 255))
    d.line([0, 9, 31, 9], fill=(134, 112, 74, 255)); d.line([0, 22, 31, 22], fill=(134, 112, 74, 255))
    speck(im, 9).save(OUT / 'steel.png')

def far():
    """One side of the tower, a pixel to half a block: 33 blocks across and 176 high."""
    W, H = 66, 352; im = Image.new('RGBA', (W, H), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    wall, pale, dark, green = (142, 132, 116, 255), (198, 194, 184, 255), (62, 60, 60, 255), (92, 150, 132, 255)
    def up(y): return H - 1 - int(y * 2)
    def box(x0, y0, x1, y1, c): d.rectangle([33 + int(x0 * 2), up(y1), 32 + int(x1 * 2), up(y0) - 1], fill=c)
    box(-13.5, 0, 13.5, 136, wall); box(-15.5, 0, -10.5, 30, wall); box(10.5, 0, 15.5, 30, wall); box(-14.5, 30, -10.5, 74, wall); box(10.5, 30, 14.5, 74, wall)
    box(-12, 0, 12, 3, dark); box(-2.5, 0, 2.5, 6, dark)
    for y in (12, 30, 52, 74, 90, 120, 135): box(-14.5, y, 14.5, y + 1, pale)
    box(-16.5, 121, 16.5, 122, pale)
    for y in range(15, 70, 11):
        for x in (-6, 0, 6): box(x - .5, y, x + .5, y + 6, dark)
    for x in (-6, -2, 2, 6): box(x - .5, 79, x + .5, 82, dark)
    for x in (-6, 0, 6): box(x - 2.5, 122, x + 2.5, 129, dark)
    for k in range(15): box(-14.5 + k, 136 + k, 14.5 - k, 137 + k, green)
    box(-.5, 151, .5, 159, dark); box(-2.5, 157, 2.5, 158, (172, 130, 58, 255))
    c = (33, up(105.5)); d.ellipse([c[0] - 22, c[1] - 22, c[0] + 21, c[1] + 21], fill=(180, 138, 62, 255)); d.ellipse([c[0] - 20, c[1] - 20, c[0] + 19, c[1] + 19], fill=(236, 228, 206, 255))
    im = speck(im, 5); im.save(OUT / 'tower_far.png')

dial(); moon(); wheel(); light(); halo(); metal(); steel(); far(); print("8 pictures")
