#!/usr/bin/env python3
"""The industrial doors: every style in every size it comes in, frame and all, built out of boxes and baked (tools/gatebake.py).
Front to the south. x: 0 to 16 is the left side of the frame, then the opening, then the right side; y: the opening, then 16 of frame over it.
Groups: still (the frame); leaves "a" (goes left) and "b" (goes right), or "a" alone; "pin..." what locks it; "lamp...", "amber...", what lights up.

    python3 tools/make_doors.py [style_WxH ...] [--look OUT.png] [--open 0.5]
"""
import json, math, os, sys
import numpy as np
from concurrent.futures import ProcessPoolExecutor
from PIL import Image
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from gatebake import Kit, metal, ribs, slats, hazard, tread, glow, flat, draw, join
from make_facility import emblem, STEEL, STEEL_D, STEEL_L, YELLOW, INK, RED, BLAST, WHITE, A, put

SIZES = {"facility": ["1x2", "2x2", "3x3"], "bolted": ["1x2", "2x2", "3x2", "3x3", "4x3", "4x4"], "chevron": ["1x2", "2x2", "3x3", "4x3"], "bulkhead": ["2x2", "3x3", "4x3", "4x4"],
         "blast": ["1x2", "2x2", "3x3"], "vault": ["3x3", "4x4"]}
RUST = (112, 74, 50)
CONC, STONE, BROWN = (142, 138, 130), (122, 114, 104), (92, 84, 78)
MATS = dict(
    steel=metal(STEEL, RUST, .20, streak=.2), dark=metal(STEEL_D, RUST, .12, streak=.18), light=metal(STEEL_L, RUST, .10), bolt=metal((134, 137, 140), RUST, .16, wear=.5), pin=metal((168, 170, 172), brushed=.25, wear=.5),
    haz=hazard(YELLOW, INK, .34, 9), hazr=hazard(WHITE, RED, .32, 9), grate=slats((86, 90, 94), (14, 14, 15), 6), black=flat((16, 16, 17), 5), rubber=flat((30, 30, 32), 7), dead=flat((58, 46, 26), 6), amber=glow((226, 138, 34)), dim=flat((40, 40, 38), 5),
    char=metal((46, 48, 51), streak=.08, blot=.1, wear=.2), charl=metal((74, 77, 82), streak=.08, blot=.1, wear=.25), brown=metal(BROWN, RUST, .18), brownd=metal((66, 60, 56), RUST, .14), strip=metal((158, 156, 150), RUST, .12), trim=metal((98, 32, 28), RUST, .14),
    red=metal(RED, (86, 60, 46), .20, streak=.22, wear=.45), redd=metal((96, 34, 30), (70, 50, 40), .16), matt=metal(BLAST, streak=.06, blot=.12, wear=.4), mattl=metal((44, 46, 49), streak=.08, wear=.4), conc=metal(CONC, streak=.22, blot=.2, wear=.14), concd=metal((112, 108, 102), streak=.22, blot=.2, wear=.12),
    stone=metal(STONE, streak=.18, blot=.26, wear=.12), stoned=metal((94, 88, 80), streak=.18, blot=.26, wear=.1), white=glow((236, 232, 214)))


class Door(Kit):
    """A Kit whose helpers put the same thing on both faces."""
    def two(self, x0, y0, z0, x1, y1, z1, mat, rot=()):
        """z counted out from the middle (8): once on the front, once on the back."""
        r = [rot] if rot and isinstance(rot[0], str) else list(rot)
        self.box(x0, y0, 8 + z0, x1, y1, 8 + z1, mat, r)
        back = [(ax, a if ax == "z" else -a, (o[0], o[1], 16 - o[2])) for ax, a, o in r]
        return self.box(x0, y0, 8 - z1, x1, y1, 8 - z0, mat, back)

    def heads(self, pts, z, s=1.7, h=.55, mat="bolt"):
        for x, y in pts: self.bolt("south", x, y, 8 + z, s, h, mat); self.bolt("north", x, y, 8 - z, s, h, mat)
        return self

    def rounds(self, pts, z, r=1.3, h=1., mat="bolt"):
        for x, y in pts: self.cyl("z", x, y, r, 8 + z, 8 + z + h, mat); self.cyl("z", x, y, r, 8 - z - h, 8 - z, mat)
        return self


def spread(a, b, step):
    n = max(1, round((b - a) / step)); return [a + (b - a) * i / n for i in range(n + 1)]


def sill(k, W, mat="grate"):
    k.box(16, 0, 1.2, W - 16, .5, 14.8, {"up": mat, "north": "dark", "south": "dark"})
    k.two(16, 0, 6.2, W - 16, .7, 7, "steel")


def lamp(k, W, H, big):
    """The warning light over a big door."""
    if not big: return
    x, y = W / 2, H - 6.5
    k.group("still"); k.two(x - 4, y - 2.6, 7.2, x + 4, y + 2.6, 8.2, "dark")
    k.group("amber"); k.box(x - 2.8, y - 1.5, 16.2, x + 2.8, y + 1.5, 18, "dead", lit="amber"); k.box(x - 2.8, y - 1.5, -2, x + 2.8, y + 1.5, -.2, "dead", lit="amber")
    k.group("still")
    for s in (-1.2, 1.2): k.two(x + s - .2, y - 1.8, 8, x + s + .2, y + 1.8, 10.3, "steel")
    k.two(x - 3.2, y + 1.5, 8, x + 3.2, y + 1.9, 10.3, "steel"); k.two(x - 3.2, y - 1.9, 8, x + 3.2, y - 1.5, 10.3, "steel")


def bolted(w, h):
    k = Door(f"door_bolted_{w}x{h}", MATS, 3); W, H = 16 * w + 32, 16 * h + 16; X, Y = 16, 16 * h
    # the frame
    for x0, x1, inner, s in ((0, X, X, -1), (W - X, W, W - X, 1)):
        k.box(x0, 0, 2, x1, H, 14, "steel")
        a, b = sorted((inner, inner + s * 5)); k.two(a, 0, 6, b, Y, 7.4, "light")                                      # the lip the leaves pass behind
        a, b = sorted((inner + s * 6.5, inner + s * 15.4)); k.two(a, 0, 6, b, H, 6.8, "dark")
        m = (a + b) / 2
        for y in spread(9, Y - 5, 15 if h > 2 else 13):                                                                # four-bolt plates, in a row up each side
            k.two(m - 3.6, y - 3.6, 6.8, m + 3.6, y + 3.6, 7.6, "steel"); k.heads([(m - 2.1, y - 2.1), (m + 2.1, y - 2.1), (m - 2.1, y + 2.1), (m + 2.1, y + 2.1)], 7.6, 1.5, .5)
        a, b = sorted((inner - s * .02, inner + s * 5)); k.two(a, 0, 7.4, b, 9, 7.6, "haz")
    k.box(X, Y, 2, W - X, H, 14, "steel")
    k.two(X, Y, 6, W - X, Y + 4, 7.4, "light")
    k.two(X - 6, Y + 4.6, 5.6, W - X + 6, Y + 13, 6.8, "dark", ("x", 9, (0, Y + 4.6, 14)))                              # its top leans out
    k.two(1, H - 3, 5.4, W - 1, H - .4, 7.8, "steel")
    k.heads([(x, Y + 2) for x in spread(X + 3, W - X - 3, 8)], 7.4, 1.3, .45)
    for s in (0, 1):                                                                                                  # the corners are cut off
        x = X if s == 0 else W - X; k.two(x - 3.4, Y - 3.2, 5.4, x + 3.4, Y + 3.2, 7.5, "light", ("z", 45, (x, Y, 0)))
    sill(k, W); lamp(k, W, H, w >= 4)
    # the leaves
    halves = [("a", X, W / 2, W / 2, -1), ("b", W / 2, W - X, W / 2, 1)] if w > 1 else [("a", X, W - X, X, 1)]
    for g, x0, x1, seam, s in halves:
        two = w > 1; k.group(g); lo, hi = .8, Y - .05
        e0, e1 = sorted((seam, seam + s * 6)); r0, r1 = sorted((seam + s * 6, x1 if s > 0 else x0))
        far = x1 if s > 0 else x0
        k.box(r0, lo, 4, r1, hi, 12, "steel")
        k.box(e0 + (.05 if two and s > 0 else 0), lo, 3, e1 - (.05 if two and s < 0 else 0), hi, 13, "steel")          # the leading edge is thicker
        a, b = sorted((seam + s * 1.1, seam + s * 5.2)); k.two(a, lo + 1.5, 5, b, hi - 1.5, 5.7, "light")
        k.rounds([(seam + s * 3.15, y) for y in spread(lo + 5.5, hi - 5.5, 7.6)], 5.7, 1.25, .9)
        n = max(1, round(h * 1.5)); ys = [lo + (hi - lo) * i / n for i in range(n + 1)]
        for i in range(n):                                                                                             # pressed panels between ribs
            y0, y1 = ys[i] + 1.4, ys[i + 1] - 1.4
            a, b = r0 + 1.2, r1 - 1.2
            k.two(a, y0, 4, b, y1, 4.35, "dark")
            if b - a > 9: k.two(a + 2, y0 + 1.8, 4.35, b - 2, y1 - 1.8, 4.9, "steel")
        for y in ys: k.two(r0, max(lo, y - 1.1), 4, r1, min(hi, y + 1.1), 5, "steel"); k.heads([(x, min(hi - 1, max(lo + 1, y))) for x in spread(r0 + 2.2, r1 - 2.2, 7)], 5, 1.0, .35)
        a, b = sorted((seam + s * 6, seam + s * min(14, abs(far - seam) - .5))); k.two(a, lo, 5, b, lo + 7.5, 5.25, "haz")                 # hazard paint in the bottom corner
        a, b = sorted((seam, seam + s * .5))
        if not two: a, b = (X, X + .5)
        k.box(a, lo, 5.5, b, hi, 10.5, "rubber")
        k.group("pin" + g, axis="x", amp=(-1 if two and s < 0 else 1) * 3.6)
        for y in spread(lo + 8, hi - 8, 16) if h > 2 else (lo + 8, hi - 8):                                             # the bars that hold it shut
            if two and s < 0: k.cyl("x", y, 8, 1.5, seam - 6, seam + 3.4, "pin")
            elif not two: k.cyl("x", y, 8, 1.5, X - 3.4, X + 6, "pin")
    return k


def halves(w, W):
    """(group, the leaf's left, its right, where it meets the other one, which way is outward)"""
    return [("a", 16, W / 2, W / 2, -1), ("b", W / 2, W - 16, W / 2, 1)] if w > 1 else [("a", 16, W - 16, 16, 1)]


def marked(base, size, c, x0=0., x1=1., much=.82):
    """A metal with part of the emblem painted on it, a little worn."""
    im = np.asarray(emblem(256, tuple(c) + (255,)), float); a = im[..., 3] / 255
    def d(u, v, w, h, s):
        q = base(u, v, w, h, s); i = np.clip((v / h * 256).astype(int), 0, 255); j = np.clip(((x0 + (x1 - x0) * u / w) * 256).astype(int), 0, 255)
        k = a[i, j] * much * (.72 + .28 * np.sin(u * 1.7 + v * 2.3) ** 2); return q * (1 - k[..., None]) + np.array(c, float) * k[..., None]
    d.wear = 0; return d


def facility(w, h):
    k = Door(f"door_facility_{w}x{h}", dict(MATS), 4 if w < 3 else 3); W, H = 16 * w + 32, 16 * h + 16; X, Y = 16, 16 * h
    k.mats["em"] = marked(MATS["char"], 1, (168, 168, 162)); k.mats["ema"] = marked(MATS["char"], 1, (168, 168, 162), 0, .5); k.mats["emb"] = marked(MATS["char"], 1, (168, 168, 162), .5, 1)
    for x0, x1, inner, s in ((0, X, X, -1), (W - X, W, W - X, 1)):                                                     # plain, and a little lighter than the door
        k.box(x0, 0, 2, x1, H, 14, "charl")
        a, b = sorted((inner, inner + s * 4)); k.two(a, 0, 6, b, Y, 7, "charl")
        a, b = sorted((inner + s * 5, inner + s * 15)); k.two(a, 1.5, 6, b, H - 1.5, 6.3, "char")
        k.heads([((a + b) / 2, y) for y in (4, H - 4)], 6.3, 1.4, .35, "charl")
    k.box(X, Y, 2, W - X, H, 14, "charl"); k.two(X - 4, Y, 6, W - X + 4, Y + 4, 7.02, "charl"); k.two(X - 4, Y + 5.4, 6, W - X + 4, H - 1.5, 6.3, "char")
    k.box(16, 0, 2, W - 16, .5, 14, "charl"); lamp(k, W, H, w >= 4)
    e = min(9.5, 5.2 * w + 4) if w == 1 else 7 * w ** .5 + 4; cy = Y * .70
    for g, x0, x1, seam, s in halves(w, W):
        k.group(g); lo, hi = .6, Y - .05; two = w > 1; far = x1 if s > 0 else x0
        a0, a1 = (x0 + (.04 if s > 0 and two else 0), x1 - (.04 if s < 0 and two else 0))
        k.box(a0, lo, 5.2, a1, hi, 10.8, "char")
        for y0, y1 in ((lo, 6), (6.35, hi - 5.35), (hi - 5, hi)): k.two(a0 + .3, y0 + .3, 2.8, a1 - .3, y1 - .3, 3.05, "char")                  # a kick plate, the panel, a head rail
        if two: a, b = sorted((seam, seam + s * e / 2)); k.two(a + (.04 if s > 0 else 0), cy - e / 2, 3.05, b - (.04 if s < 0 else 0), cy + e / 2, 3.09, dict(south="ema" if s < 0 else "emb", north="emb" if s < 0 else "ema", east=None, west=None, up=None, down=None))
        else: k.two((x0 + x1) / 2 - e / 2, cy - e / 2, 3.05, (x0 + x1) / 2 + e / 2, cy + e / 2, 3.09, dict(south="em", north="em", east=None, west=None, up=None, down=None))
        a, b = (seam - .3, seam) if two and s < 0 else (seam, seam + .3); k.box(a, lo, 6.6, b, hi, 9.4, "rubber")
        k.group("pin" + g, axis="x", amp=(-1 if two and s < 0 else 1) * 2.4)
        for y in (Y * .3, Y * .72):
            if two and s < 0: k.box(seam - 5, y - 1.2, 7.2, seam + 2, y + 1.2, 8.8, "pin")
            elif not two: k.box(X - 2, y - 1.2, 7.2, X + 5, y + 1.2, 8.8, "pin")
    return k


def slip(k, x0, y0, x1, y1, z0, z1, mat, side, wide):
    """A three-cornered plate in this box: its upright edge on the left or right (side), and its broad end at the top or bottom (wide)."""
    w, h = x1 - x0, y1 - y0
    x, y = (x0 if side == "left" else x1), (y0 if wide == "top" else y1); r = []
    if side == "right" and wide == "bottom": r = [("z", 180, (0, 0, 0))]
    elif side == "right": r = [("y", 180, (0, 0, 8))]
    elif wide == "bottom": r = [("x", 180, (0, 0, 8))]
    r += [("z", 180, (0, 0, 0)), ("z", 180, (x / 2, y / 2, 0))]                                                          # (two half turns about different points: a move)
    k.b.append(__import__("gatebake").Box((0, 0, z0), (w, h, z1), mat, r, k.grp, None, h)); return k


def zig(w, h):
    """How far to the right of the middle the two halves meet, and between what heights they slant (as DoorKind.zigzag has it)."""
    return 16 * w * .2, (16 * h * .14, 16 * h * .38, 16 * h * .62, 16 * h * .86)


def chevron(w, h):
    k = Door(f"door_chevron_{w}x{h}", MATS, 3); W, H = 16 * w + 32, 16 * h + 16; X, Y = 16, 16 * h
    for x0, x1, inner, s in ((0, X, X, -1), (W - X, W, W - X, 1)):                                                     # worn stone, and an iron post in it
        n = h + 1; 
        for i in range(n): k.box(x0, i * 16 + (.15 if i else 0), 1.6 + .5 * (i % 2), x1, i * 16 + 15.85, 14.4 - .5 * (i % 2), "stone")
        k.box(x0 + .3, 0, 2.6, x1 - .3, H - .2, 13.4, "stoned")
        a, b = sorted((inner, inner + s * 5)); k.two(a, 0, 5.4, b, Y, 7.4, "brown"); k.heads([((a + b) / 2, y) for y in spread(4, Y - 4, 12)], 7.4, 1.3, .4)
    k.box(X, Y + .15, 1.9, W - X, H, 14.1, "stone"); k.two(X - 5, Y, 5.4, W - X + 5, Y + 5, 7.41, "brown"); k.heads([(x, Y + 2.5) for x in spread(X + 4, W - X - 4, 10)], 7.4, 1.3, .4)
    sill(k, W); lamp(k, W, H, w >= 4)
    A_, (r0, r1, r2, r3) = zig(w, h); lo, hi = .8, Y - .05; D = 3.2
    def face(g, y0, y1, x0, x1):                                                                                       # a dark field in a brown border
        k.two(x0, y0, D, x1, y1, D + .8, "brown")
    if w > 1:
        c = W / 2; L = math.hypot(A_, r1 - r0); ang = math.degrees(math.atan2(r1 - r0, A_))
        k.group("a")
        k.box(X, lo, 8 - D, c, hi, 8 + D, "brownd"); k.box(c - .02, r1, 8 - D, c + A_, r2, 8 + D, "brownd"); slip(k, c, r0, c + A_, r1, 8 - D, 8 + D, "brownd", "left", "top"); slip(k, c, r2, c + A_, r3, 8 - D, 8 + D, "brownd", "left", "bottom")
        for y0, y1 in ((lo, r0 - .5), (r3 + .5, hi)): k.two(X + 1, y0, D, c - 3.4, y1, D + .7, "brown")
        x = X + 1.5; k.two(x, r0 + 1.5, D, c - 2.6, r3 - 1.5, D + .75, "brown"); k.two(c - 2.7, r1 - 1, D, c + A_ - 5.4, r2 + 1, D + .74, "brown")
        for off, wd, z, m in ((2.1, 2.6, 1.0, "trim"), (4.6, .9, .9, "strip")):                                          # dark red, along the edge of the point
            for y0, y1, sg in ((r0, r1, 1), (r3, r2, -1)):
                mx, my = c + A_ / 2, (y0 + y1) / 2; nx, ny = -math.sin(math.radians(ang)), math.cos(math.radians(ang)) * sg
                px, py = mx + nx * off, my + ny * off * 1; k.two(px - L / 2 + .6, py - wd / 2, D, px + L / 2 - .6, py + wd / 2, D + z, m, ("z", ang * sg, (px, py, 0)))
            k.two(c + A_ - off - wd / 2, r1 + .4, D, c + A_ - off + wd / 2, r2 - .4, D + z + .03, m)
        k.group("b")
        k.box(c + A_, lo, 8 - D, W - X, hi, 8 + D, "brownd"); k.box(c + .04, lo, 8 - D, c + A_ + .02, r0, 8 + D, "brownd"); k.box(c + .04, r3, 8 - D, c + A_ + .02, hi, 8 + D, "brownd")
        slip(k, c + .04, r0, c + A_, r1, 8 - D, 8 + D, "brownd", "right", "bottom"); slip(k, c + .04, r2, c + A_, r3, 8 - D, 8 + D, "brownd", "right", "top")
        k.two(c + A_ + 4, r0 + 2, D, W - X - 1.2, r3 - 2, D + .7, "brown")
        for y0, y1 in ((lo, r0 - .5), (r3 + .5, hi)): k.two(c + 3.4, y0, D, W - X - 1.2, y1, D + .7, "brown"); k.two(c + .05, y0, D, c + 3, y1 + (.8 if y0 == lo else 0), D + 1.35, "strip")
        for y0, y1, sg in ((r0, r1, 1), (r3, r2, -1)):                                                                    # and the light strip it fits into
            mx, my = c + A_ / 2, (y0 + y1) / 2; nx, ny = math.sin(math.radians(ang)), -math.cos(math.radians(ang)) * sg; px, py = mx + nx * 1.5, my + ny * 1.5
            k.two(px - L / 2 - .3, py - 1.5, D, px + L / 2 + .3, py + 1.5, D + 1.3, "strip", ("z", ang * sg, (px, py, 0)))
        k.two(c + A_ + .05, r1 - .6, D, c + A_ + 3, r2 + .6, D + 1.36, "strip"); k.heads([(c + 1.5, y) for y in (lo + 2.5, hi - 2.5)] + [(c + A_ + 1.5, y) for y in spread(r1 + 2, r2 - 2, 5)], D + 1.35, 1.1, .35)
        k.group("pina", axis="x", amp=-3.4)
        for y in (r1 + 1.6, r2 - 1.6): k.cyl("x", y, 8, 1.3, c + A_ - 6, c + A_ + 3, "pin")
    else:
        k.group("a"); k.box(X, lo, 8 - D, W - X, hi, 8 + D, "brownd"); m = X + 8
        for y0, y1 in ((lo, Y * .13), (Y * .87, hi)): k.two(X + .6, y0, D, W - X - .6, y1, D + .8, "brown")
        k.two(X + .6, Y * .13 + .4, D, W - X - .6, Y * .87 - .4, D + .35, "brown")
        r = 5.6; q = Y * .30; L = math.hypot(r * 1.5, q * .72); ang = math.degrees(math.atan2(q * .72, r * 1.5))
        for off, wd, z, mt in ((0, 1.9, 1.3, "strip"), (2.4, 1.7, .9, "trim")):                                           # pointing the way it goes
            for sg in (1, -1):
                px, py = m + .6 - off * .9, Y / 2 - sg * q * .45; k.two(px - L / 2, py - wd / 2, D + .3, px + L / 2, py + wd / 2, D + .3 + z, mt, ("z", ang * sg, (px, py, 0)))
        k.box(X, lo, 5.8, X + .5, hi, 10.2, "rubber")
        k.group("pina", axis="x", amp=3.4)
        for y in (lo + 6, hi - 6): k.cyl("x", y, 8, 1.3, X - 3, X + 5, "pin")
    return k


def bulkhead(w, h):
    k = Door(f"door_bulkhead_{w}x{h}", MATS, 3); W, H = 16 * w + 32, 16 * h + 16; X, Y = 16, 16 * h; c = W / 2
    for x0, x1, inner, s in ((0, X, X, -1), (W - X, W, W - X, 1)):                                                     # concrete, leaning in at the top
        k.box(x0, 0, 1, x1, H, 15, "conc"); a, b = sorted((inner, inner + s * 4.5)); k.two(a, 0, 7, b, Y, 7.9, "concd")
        a, b = sorted((inner - s * .01, inner + s * 1.6)); k.two(a, 0, 5.2, b, Y, 8, "steel")
    k.box(X, Y, 1, W - X, H, 15, "conc"); k.two(X - 4.5, Y, 7, W - X + 4.5, Y + 4.5, 7.91, "concd"); k.two(X, Y, 5.2, W - X, Y + 1.6, 8, "steel")
    g_ = 5 + w
    for x in (X, W - X): k.two(x - g_ / 2.6, Y - g_ / 2.6, 6.2, x + g_ / 2.6, Y + g_ / 2.6, 7.85, "conc", ("z", -45 if x > c else 45, (x, Y, 0)))
    k.box(16, 0, 1.4, W - 16, .5, 14.6, "dark"); lamp(k, W, H, w >= 4)
    lo, hi = .7, Y - .05; P = (Y * .17, Y * .66)
    for g, x0, x1, seam, s in halves(w, W):
        k.group(g); far = x1 if s > 0 else x0; e = .04 * s
        a, b = sorted((seam + e, far)); k.box(a, lo, 4, b, hi, 12, "red")
        a, b = sorted((seam + e, seam + s * 2.6)); k.box(a, lo, 2.4, b, hi, 13.6, "steel"); k.heads([(seam + s * 1.35, y) for y in spread(lo + 3, hi - 3, 6.5)], 5.6, 1.3, .4)        # the bolted post down the seam
        i0, i1 = sorted((seam + s * 3.4, far - s * .5)); ys = [P[0] + 3.4, P[1] - 3.2]
        k.two(i0, ys[0], 4, i1, ys[1], 4.5, "red"); k.two(i0, P[1] + 3, 4, i1, hi - .6, 4.5, "red"); k.two(i0, lo, 4, i1, P[0] - 3, 4.5, "hazr"); k.two(i0, P[0] - 3, 4, i1, P[0] - 2.3, 4.7, "redd"); k.two(i0, P[0] + 2.4, 4, i1, P[0] + 3.4, 4.5, "hazr")
        v0, v1 = sorted((i0 + (i1 - i0) * .14, i0 + (i1 - i0) * .86)); n = 3 if h > 2 else 2; top, bot = hi - 1.8, P[1] + 4.2
        for j in range(n):                                                                                              # louvres at the top
            y = bot + (top - bot) * (j + .15) / n; d = (top - bot) / n * .55; k.two(v0, y, 4.5, v1, y + d, 4.56, "black"); k.two(v0 - .3, y + d * .55, 4.4, v1 + .3, y + d * 1.25, 5.3, "redd", ("x", 24, (0, y + d, 12.8)))
        for y in P:                                                                                                    # brackets the pipes run through
            for x in (seam + s * 6, far - s * 2.4): k.two(x - 1.2, y - 2.7, 4, x + 1.2, y + 2.7, 6.2, "steel"); k.heads([(x, y + 2.2), (x, y - 2.2)], 6.2, .9, .3)
        for y in P:
            a, b = sorted((seam + s * .5, seam + s * 2.3)); k.group("glow" + g); k.box(a, y - 1.1, 13.6, b, y + 1.1, 14.5, "dead", lit="white"); k.box(a, y - 1.1, 1.5, b, y + 1.1, 2.4, "dead", lit="white")
        k.group("pin" + g, axis="x", amp=s * 2.2)
        for y in P:
            a, b = sorted((seam + s * 2.7, far - s * .3))
            for z in (14.2, 1.8): k.cyl("x", y, z - (1.4 if z > 8 else -1.4), 1.55, a, b, "light", sides=10)
            q0, q1 = sorted((seam + s * 2.7, seam + s * 4.6)); [k.cyl("x", y, z, 2.0, q0, q1, "steel", sides=10) for z in (12.8, 3.2)]
            for j in range(2 if w < 4 else 3):                                                                         # arrows along them, to where they come apart
                x = seam + s * (8.6 + j * 3.4)
                if abs(x - seam) < abs(far - seam) - 5: [k.two(x - 1.1, y - .32 + d, 6.25, x + 1.1, y + .32 + d, 6.42, "hazr" if 0 else "red", ("z", 40 * s * q, (x, y + d, 0))) for d, q in ((.62, -1), (-.62, 1))]
    return k


def blast(w, h):
    k = Door(f"door_blast_{w}x{h}", MATS, 4 if w < 3 else 3); W, H = 16 * w + 32, 16 * h + 16; X, Y = 16, 16 * h
    for x0, x1, inner, s in ((0, X, X, -1), (W - X, W, W - X, 1)):
        k.box(x0, 0, 1.6, x1, H, 14.4, "conc"); a, b = sorted((inner, inner + s * 3)); k.two(a, 0, 6.4, b, Y, 7.2, "mattl")
    k.box(X, Y, 1.6, W - X, H, 14.4, "conc"); k.two(X - 3, Y, 6.4, W - X + 3, Y + 3, 7.21, "mattl"); k.box(16, 0, 1.6, W - 16, .5, 14.4, "mattl"); lamp(k, W, H, w >= 4)
    lo, hi = .7, Y - .05; ys = [Y * .16, Y * .5, Y * .84] if h < 4 else [Y * .12, Y * .37, Y * .63, Y * .88]
    for g, x0, x1, seam, s in halves(w, W):
        k.group(g); two = w > 1; far = x1 if s > 0 else x0; a, b = sorted((seam + (.05 * s if two else 0), far)); k.box(a, lo, 4.4, b, hi, 11.6, "matt")
        n = 2 if (b - a) / 2 < 14 else 3
        for i in range(n): u0, u1 = a + (b - a) * i / n + .25, a + (b - a) * (i + 1) / n - .25; k.two(u0, lo + .4, 3.6, u1, hi - .4, 4.05, "matt")                               # narrow panels side by side
        k.two(a + .02, lo + .02, 3.6, b - .02, lo + 1.6, 4.3, "mattl"); k.two(a + .02, hi - 1.6, 3.6, b - .02, hi - .02, 4.3, "mattl")
        x = seam + s * (4.2 if two else 5.4); y0, y1 = Y * .34, Y * .62                                                  # a long upright handle
        k.two(x - .55, y0, 6, x + .55, y1, 7, "mattl")
        for y in (y0 + .2, y1 - 1.6): k.two(x - .55, y, 4, x + .55, y + 1.4, 6.05, "mattl")
        k.box(*((X, lo, 5.4, X + .4, hi, 10.6) if not two else (min(seam, seam + s * .4), lo, 5.4, max(seam, seam + s * .4), hi, 10.6)), "rubber")
    k.group("still"); sides = [(W - X, 1)] if w == 1 else [(X, -1), (W - X, 1)]
    for x, s in sides:                                                                                                  # clamps: a block on the frame, and an arm across onto the door that swings clear
        for y in ys:
            a, b = sorted((x + s * 2.2, x + s * 7.6)); k.two(a, y - 3, 6.4, b, y + 3, 7.6, "mattl"); k.heads([(x + s * 6.4, y - 2), (x + s * 6.4, y + 2)], 7.6, 1.2, .4, "mattl")
        for f, z in (("f", 1), ("b", -1)):
            k.group(f"clamp{'l' if s < 0 else 'r'}{f}", pivot=(x + s * 3.4, 0, 8 + z * 8.6), axis="y", speed=(-1 if s * z > 0 else 1) * -118.)
            for y in ys:
                q = lambda z0, z1: sorted((8 + z * z0, 8 + z * z1)); a, b = sorted((x - s * 4.6, x + s * 3.4)); z0, z1 = q(8.1, 9.1); k.box(a, y - 1.3, z0, b, y + 1.3, z1, "mattl")
                a, b = sorted((x - s * 4.6, x - s * 2.2)); z0, z1 = q(4.5, 9.12); k.box(a, y - 2, z0, b, y + 2, z1, "matt"); k.cyl("y", x + s * 3.4, 8 + z * 8.6, 1.2, y - 2.6, y + 2.6, "steel")
    return k


def ring(k, cx, cy, r0, r1, z0, z1, mat, n=24, only=None):
    """A flat ring round (cx, cy) out of straight pieces."""
    hw = r1 * math.tan(math.pi / n) + .02
    for i in range(n):
        a = 360 / n * i
        if only and not only(a): continue
        k.two(cx - hw, cy + r0, z0, cx + hw, cy + r1, z1 - .004 * (i % 2), mat, ("z", a, (cx, cy, 0)))


def vault(w, h):
    k = Door(f"door_vault_{w}x{h}", MATS, 3); W, H = 16 * w + 32, 16 * h + 16; X, Y = 16, 16 * h; cx, cy, R = W / 2, 8 * h, 8 * w
    k.box(0, 0, 1.5, X, H, 14.5, "steel"); k.box(W - X, 0, 1.5, W, H, 14.5, "steel"); k.box(X, Y, 1.5, W - X, H, 14.5, "steel")
    n = 8 * h
    for i in range(n):                                                                                                  # the corners of the opening, filled in front and behind: the door goes between
        y0, y1 = Y * i / n, Y * (i + 1) / n; m = abs((y0 + y1) / 2 - cy); q = math.sqrt(max(0, R * R - m * m))
        if cx - q - X > .3: k.two(X, y0, 5.5, cx - q, y1, 6.4, "dark"); k.two(cx + q, y0, 5.5, W - X, y1, 6.4, "dark")
    ring(k, cx, cy, R - .1, R + 4.6, 6.2, 7.6, "light", 28, lambda a: cy + (R - .1) * math.cos(math.radians(a)) - 1.2 > 0)
    k.rounds([(cx + (R + 2.4) * math.sin(math.radians(a)), cy + (R + 2.4) * math.cos(math.radians(a))) for a in range(0, 360, 20) if abs(a - 180) > 25], 7.6, .95, .5)
    lamp(k, W, H, w >= 4)
    for x in (4, W - 4): k.heads([(x, y) for y in spread(6, H - 6, 12)], 6.5, 2.2, .6)
    k.group("a"); r = R - .3
    k.cyl("z", cx, cy, r, 4, 12, "steel", sides=28)
    ring(k, cx, cy, r - 4.2, r - .4, 4, 5, "light", 28); ring(k, cx, cy, r * .60, r * .68, 4, 4.7, "dark", 24); ring(k, cx, cy, r * .30, r * .60, 4, 4.35, "steel", 24)
    k.rounds([(cx + (r - 2.3) * math.sin(math.radians(a)), cy + (r - 2.3) * math.cos(math.radians(a))) for a in range(10, 370, 20)], 5, 1.0, .5)
    for a in range(0, 360, 60): k.two(cx - 1.2, cy + r * .28, 4.3, cx + 1.2, cy + r - 4, 5.1, "dark", ("z", a + 30, (cx, cy, 0)))
    k.cyl("z", cx, cy, r * .2, 2.4, 13.6, "light", sides=16)
    for i, (dx, dy) in enumerate(((1, 0), (-1, 0), (0, 1), (0, -1))):                                                    # four of its bolts, drawn into it before it moves
        k.group(f"pin{i}a", axis="x" if dx else "y", amp=-3.4 * (dx + dy)); q = sorted((r - 6, r + 2.6))
        if dx: k.cyl("x", cy, 8, 1.7, *sorted((cx + dx * q[0], cx + dx * q[1])), "pin")
        else: k.cyl("y", cx, 8, 1.7, *sorted((cy + dy * q[0], cy + dy * q[1])), "pin")
    k.group("wheela", pivot=(cx, cy, 8), axis="z", speed=-300)                                                          # and the wheel that draws them
    q = r * .40; ring(k, cx, cy, q - .8, q + .6, 6.4, 7.5, "strip", 20)
    for a in (0, 60, 120): k.two(cx - q, cy - .6, 6.6, cx + q, cy + .6, 7.3, "strip", ("z", a, (cx, cy, 0)))
    k.cyl("z", cx, cy, 2.2, 13.6, 15.7, "bolt"); k.cyl("z", cx, cy, 2.2, .3, 2.4, "bolt")
    return k


STYLES = {"facility": facility, "bolted": bolted, "chevron": chevron, "bulkhead": bulkhead, "blast": blast, "vault": vault}


def leaves(name): return ["a", "b"] if name[-3] != "1" else ["a"]


def look(k, name, o=0., size=420, yaw=28, pitch=8, zoom=None, mid=None):
    """The door without the game, part open: what's gone into the wall is left out."""
    w = int(name[-3]); mv = [g for g in dict.fromkeys(b.grp for b in k.b) if g[-1] in "ab" and not g.startswith("clamp") and g != "amber"]
    q = k.quads(groups={b.grp for b in k.b} - set(mv), on=True)
    for g in mv:
        s = -1 if g[-1] == "a" and w > 1 else 1; d = s * o * 16 * (w / 2 if w > 1 else 1)
        for c, n, t, l in k.quads(groups={g}, on=True):
            c = [p + np.array((d, 0, 0)) for p in c]
            if all(p[0] > 15.9 and p[0] < 16 * w + 16.1 for p in c) or min(p[0] for p in c) < 16 * w + 16 and max(p[0] for p in c) > 16:
                x = [min(max(p[0], 16), 16 * w + 16) for p in c]; W = t.shape[1]
                if max(x) - min(x) < 1e-6 and max(p[0] for p in c) - min(p[0] for p in c) > 1e-6: continue
                a, b = c[0][0], c[3][0]
                if abs(b - a) > 1e-6: i, j = sorted(((x[0] - a) / (b - a), (x[3] - a) / (b - a))); i0 = min(max(int(i * W), 0), W - 1); t = t[:, i0:max(i0 + 1, int(math.ceil(j * W)))]
                q.append(([np.array((X, p[1], p[2])) for X, p in zip(x, c)], n, t, l))
    return draw(q, size, yaw=yaw, pitch=pitch, zoom=zoom, mid=mid, bg=(120, 118, 112))


def make(name):
    style, size = name.rsplit("_", 1); w, h = int(size[0]), int(size[2])
    k = STYLES[style](w, h).bake(); k.save_texture(folder="entity"); n = k.mesh()
    W, H = 16 * w + 32, 16 * h + 16; s = 15 / max(W, H); d = "backrooms:item/door/" + name
    p = A + f"textures/item/door/{name}.png"; os.makedirs(os.path.dirname(p), exist_ok=True); f = 2 if max(w, h) < 3 else 3
    im = Image.fromarray(k.tex[..., :3]); im = im.resize((k.size // f // 16 * 16 or 16, max(16, k.tall // f // 16 * 16)), Image.BOX); im.quantize(128, Image.MEDIANCUT, dither=Image.Dither.NONE).save(p, optimize=True)
    disp = {"gui": {"rotation": [18, -24, 0], "scale": [1, 1, 1]}, "ground": {"translation": [0, 3, 0], "scale": [.45] * 3}, "fixed": {"rotation": [0, 0, 0], "scale": [1, 1, 1]},
            "firstperson_righthand": {"rotation": [0, -20, 0], "translation": [0, 3, 0], "scale": [.5] * 3}, "firstperson_lefthand": {"rotation": [0, 20, 0], "translation": [0, 3, 0], "scale": [.5] * 3},
            "thirdperson_righthand": {"rotation": [70, 0, 0], "translation": [0, 3, 1], "scale": [.45] * 3}, "thirdperson_lefthand": {"rotation": [70, 0, 0], "translation": [0, 3, 1], "scale": [.45] * 3}}
    simple = [b for b in k.b if len(b.rot) < 2 and min(b.t - b.f) >= .3 and np.sort(b.t - b.f)[1] > 1.4]                                  # (at a sixth of the size nobody sees the bolts)
    keep, k.b = k.b, simple; k.json_model("tmp_" + name, groups=None, scale=s, about=(W / 2, H / 2, 8), move=(8 - W / 2, 8 - H / 2, 0), tex=d, display=disp); k.b = keep
    os.makedirs(A + "models/item/door", exist_ok=True); os.replace(A + f"models/block/tmp_{name}.json", A + f"models/item/door/{name}.json")
    put(A + f"items/door_{name}.json", {"model": {"type": "minecraft:model", "model": d}})
    return name, n, k.size, k.tall, len(simple)


def wear():
    """Eight marks to put on doors here and there: scratches, a dent, scuffs, grime."""
    N = 32; im = Image.new("RGBA", (N * 4, N * 2)); r = np.random.default_rng(77)
    for i in range(8):
        a = np.zeros((N, N, 4)); y, x = np.mgrid[0:N, 0:N]; d = np.hypot(x - N / 2 + .5, y - N / 2 + .5) / (N / 2)
        if i < 4:                                                                                                          # scratches: bright metal, a dark line under it
            for _ in range(1 + i):
                x0, y0, l, t = r.uniform(6, 26), r.uniform(3, 9), r.uniform(6, 16), r.uniform(-.16, .16)
                for q in np.arange(0, l, .5):
                    u, v = int(x0 + q * math.sin(t)), int(y0 + q)
                    if 0 <= u < N - 1 and 0 <= v < N: a[v, u] = (150, 152, 154, 84 * math.sin(math.pi * q / l) + 6); a[v, u + 1] = (14, 14, 15, 60 * math.sin(math.pi * q / l))
        elif i == 4: k = np.clip(1 - d * 1.5, 0, 1); a[..., :3] = np.where((x + y < N)[..., None], 10, 210); a[..., 3] = 80 * k * (np.abs(d - .3) < .22)
        else:
            n = np.asarray(Image.fromarray((r.random((8, 8)) * 255).astype(np.uint8)).resize((N, N), Image.BICUBIC), float) / 255; k = np.clip((n - .42) * 2.2, 0, 1) * np.clip(1.05 - d, 0, 1)
            a[..., :3] = [(26, 22, 18), (70, 46, 30), (20, 20, 20)][i - 5]; a[..., 3] = 150 * k
        im.paste(Image.fromarray(a.clip(0, 255).astype(np.uint8)), (i % 4 * N, i // 4 * N))
    im.save(A + "textures/entity/door_wear.png")


def damage():
    """What reinforced blocks and doors have been through, a block's face each: dents, claw marks and scorching across, light to bad down."""
    N = 32; im = Image.new("RGBA", (N * 3, N * 3)); y, x = np.mgrid[0:N, 0:N]
    for st in range(3):
        r = np.random.default_rng(40 + st); a = np.zeros((N, N, 4), float)                                               # dents: dark on the lit side, bright on the other
        for _ in range((1, 2, 4)[st]):
            cx, cy, R = r.uniform(9, 23), r.uniform(9, 23), r.uniform(4, 5.5) + st * 1.2; u, v = (x - cx) / R, (y - cy) / R; d = np.hypot(u, v * 1.15); k = np.clip(1.15 - d, 0, 1); t = (u + v) * .7
            q = np.abs(t) * k * 1.5 + k * .35; q = np.clip(q, 0, 1) * 170; m = q > a[..., 3]; a[m] = np.concatenate([np.where((t < .15)[..., None], (14, 15, 17), (176, 180, 184)), q[..., None]], 2)[m]
        im.paste(Image.fromarray(a.clip(0, 255).astype(np.uint8)), (0, st * N))
        a = np.zeros((N, N, 4), float)                                                                                    # claws: three or four together, bare metal with a burr
        for g in range(st + 1):
            x0, y0, t, l = r.uniform(4, 13), r.uniform(2, 8), r.uniform(-.45, .45), r.uniform(12, 18) + st * 3
            for c in range(3 + (st > 1)):
                for q in np.arange(0, l - abs(c - 1) * 2, .4):
                    u, v = int(x0 + c * 4 + math.sin(t) * q + math.sin(q * .3) * .6), int(y0 + math.cos(t) * q + abs(c - 1) * 1.5); e = min(1, math.sin(math.pi * min(1, q / l + .08)) * 1.7)
                    if 0 <= u < N - 1 and 0 <= v < N: a[v, u] = (12, 12, 13, 215 * e); a[v, u + 1] = (188, 191, 194, 185 * e)
        im.paste(Image.fromarray(a.clip(0, 255).astype(np.uint8)), (N, st * N))
        n = np.asarray(Image.fromarray((r.random((6, 6)) * 255).astype(np.uint8)).resize((N, N), Image.BICUBIC), float) / 255; f = r.random((N, N))   # soot, thickest in the middle
        k = np.clip(1.25 - np.hypot(x - 15.5, y - 15.5) / (13 + st * 4), 0, 1) * (.45 + n * .7) * (.9 + f * .2); a = np.zeros((N, N, 4), float); a[..., :3] = np.array((15, 13, 12)) + (n * 12)[..., None]; a[..., 3] = np.clip(k * (110, 175, 235)[st], 0, 240)
        im.paste(Image.fromarray(a.clip(0, 255).astype(np.uint8)), (N * 2, st * N))
    im.save(A + "textures/entity/door_damage.png")


if __name__ == "__main__":
    a = sys.argv[1:]; out = None; o = 0.
    if "--look" in a: i = a.index("--look"); out = a[i + 1]; del a[i:i + 2]
    if "--open" in a: i = a.index("--open"); o = float(a[i + 1]); del a[i:i + 2]
    damage(); names = a or [f"{s}_{z}" for s in STYLES for z in SIZES[s]]
    if out:
        ims = []
        for n in names:
            k = STYLES[n.rsplit("_", 1)[0]](int(n[-3]), int(n[-1])).bake(); ims += [look(k, n, 0), look(k, n, .55, yaw=-32)]
        join(ims, min(4, len(ims)), out)
    else:
        wear()
        with ProcessPoolExecutor(3) as ex:
            for r in ex.map(make, names): print(*r)
