#!/usr/bin/env python3
"""Level 0's floors, 28 Dec: real pile for the five carpets and the red one, a strip-wood floor four blocks across,
Level 0's own concrete, and the marks laid over them. A texture here is only the plain material, with nothing in it that
you could see repeating: the damp, the worn paths, the seams, the dirt and the marks are put on by client/LaidFloor,
which knows where in the world it is.

Run after make_carpet, make_level0_floors, make_level0_photo and make_level0_furniture, whose floor pictures it replaces.

    PYTHONPATH=tools python3 tools/make_level0_carpets.py
"""
import json

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

import make_level0_floors as floors
from make_texture import periodic_noise

T = "src/main/resources/assets/backrooms/textures/block/"
N = 512


def save(name, a): Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).save(T + name + ".png", optimize=True)


def flat(a, base):
    """Takes out anything soft and big, so that the picture has no blotches of its own to repeat."""
    k = np.fft.fftfreq(a.shape[0]) * a.shape[0]
    low = np.exp(-(k[:, None] ** 2 + k[None] ** 2) / 24.)
    for c in range(3): a[..., c] -= np.real(np.fft.ifft2(np.fft.fft2(a[..., c]) * low)) - base[c]
    return a


def loops(name, base, yarns, across, rows, seed, depth=.34, fuzz=.05):
    """Loop pile: rows of little loops of yarn, each its own shade; yarns is [(share, colour)], the rest is the base."""
    rng = np.random.default_rng(seed); y, x = np.mgrid[0:N, 0:N].astype(float)
    x += 1.1 * periodic_noise(rng, (N, N), 5); y += .8 * periodic_noise(rng, (N, N), 5)
    r = np.floor(y / N * rows).astype(int) % rows; u = x / N * across + .5 * (r % 2); c = np.floor(u).astype(int) % across
    du, dv = u % 1 - .5, (y / N * rows) % 1 - .5
    pick, tone = rng.random((rows, across)), rng.normal(0, .055, (rows, across)); col = np.tile(np.array(base, float), (rows, across, 1)); at = 0
    for share, colour in yarns: col[(pick >= at) & (pick < at + share)] = colour; at += share
    round_ = 1.03 - depth * (du * du * 4 + dv * dv * 4) + .10 * -dv
    a = col[r, c] * ((1 + tone[r, c]) * round_ * (1 + fuzz * rng.standard_normal((N, N))))[..., None]
    save(name, flat(a, base))


def cut(name, base, dark, seed, fine=1.0, clump=3.0, amount=.10):
    """Cut pile: the ends of the yarn, tufted and leaning every way."""
    rng = np.random.default_rng(seed); a = periodic_noise(rng, (N, N), fine); b = periodic_noise(rng, (N, N), clump); c = periodic_noise(rng, (N, N), clump * 2.2)
    lean = periodic_noise(rng, (N, N), clump) - np.roll(periodic_noise(np.random.default_rng(seed + 1), (N, N), clump), 1, 0)
    k = np.clip(.5 - .22 * b - .12 * a, 0, 1)[..., None]
    out = (np.array(base, float) * (1 - k * .55) + np.array(dark, float) * k * .55) * (1 + amount * (.6 * a + .35 * lean + .3 * c + .25 * rng.standard_normal((N, N))))[..., None]
    save(name, flat(out, base))


def wood():
    """Oak strip, four blocks by four: 32 boards across, of all lengths. One block of it, for the sides and the hand."""
    S, w = 1024, 32; rng = np.random.default_rng(6071); a = np.zeros((S, S, 3)); g1, g2, g3 = (periodic_noise(np.random.default_rng(6072 + i), (S, S), s) for i, s in enumerate((1.3, 3.2, 1.0)))
    fine = np.repeat(periodic_noise(rng, (S // 16, S), .9), 16, 0); fine = sum(np.roll(fine, k, 0) for k in range(-8, 9)) / 17
    for i in range(S // w):
        cuts = [int(rng.integers(0, S))]
        while cuts[-1] + 150 < cuts[0] + S: cuts.append(cuts[-1] + int(rng.integers(180, 620)))
        if cuts[-1] > cuts[0] + S - 120: cuts.pop()
        cuts.append(cuts[0] + S); xs = np.arange(i * w, i * w + w)
        for p, q in zip(cuts, cuts[1:]):
            ys = np.arange(p, q) % S; tone = np.array((156, 112, 68)) * rng.uniform(.80, 1.10) * (1, rng.uniform(.96, 1.03), rng.uniform(.9, 1.06))
            t = np.arange(q - p)[:, None]; off = int(rng.integers(0, S)); mid = rng.uniform(-14, 46)
            arch = np.sin((np.abs(np.arange(w)[None] - mid) * .75 + 1.8 * np.sin(t / rng.uniform(50, 120) + rng.uniform(0, 6)) + 3e-5 * (t - (q - p) / 2) ** 2) * 1.05)      # the rings of the tree
            shade = 1 + .055 * arch + .06 * fine[np.ix_((ys + off) % S, xs)] + .018 * g3[np.ix_(ys, xs)]
            if rng.random() < .16:
                ky, kx = rng.uniform(20, q - p - 20), rng.uniform(8, w - 8); d = np.hypot((t - ky) / 1.5, np.arange(w)[None] - kx); shade = shade * (1 - .42 * np.exp(-(d / 3.2) ** 2) - .10 * np.exp(-((d - 6) / 2.) ** 2))
            shade = np.broadcast_to(shade, (q - p, w)).copy(); shade[:, 0] *= .46; shade[:, 1] *= .84; shade[:, -1] *= .90; shade[0] *= .42; shade[1] *= .8
            a[np.ix_(ys, xs)] = tone * shade[..., None]
    save("level0_floor_wood_wide", a); Image.fromarray(np.clip(a[:256, :256], 0, 255).astype(np.uint8)).save(T + "level0_floor_wood.png", optimize=True)


def concrete():
    rng = np.random.default_rng(6081); base = np.array((142, 139, 130.)); a = periodic_noise(rng, (N, N), 1.); b = periodic_noise(rng, (N, N), 7); c = periodic_noise(rng, (N, N), 22)
    k = 1 + .028 * a + .022 * b + .022 * c + .02 * rng.standard_normal((N, N))
    k = k - .16 * np.clip(periodic_noise(rng, (N, N), 1.4) - 2.7, 0, 1) + .05 * np.clip(periodic_noise(rng, (N, N), 1.6) - 2.3, 0, 1)                     # pores, and the sand showing
    save("level0_concrete", flat(base * k[..., None], base))


def marks():
    """Sixteen things to lay on a floor, four by four. Row 0: a seam, four ways. Row 1: a saw cut; the dirt by a wall, two ways; a crack.
    Row 2: a cigarette burn, four dents, a rust ring, old gum. Row 3: a dropped-iron scorch, scuffs, a crack, a cup ring."""
    C = 256; out = Image.new("RGBA", (4 * C, 4 * C), (60, 48, 32, 0)); rng = np.random.default_rng(6091); y, x = np.mgrid[0:C, 0:C].astype(float); m = C / 2

    def put(i, colour, alpha):
        a = np.zeros((C, C, 4)); a[..., :3] = colour; a[..., 3] = np.clip(alpha, 0, 1) * 255; old = np.array(out.crop((i % 4 * C, i // 4 * C, i % 4 * C + C, i // 4 * C + C))).astype(float)
        k = a[..., 3:] / 255; j = old[..., 3:] / 255; t = k + j * (1 - k); rgb = np.where(t > 0, (a[..., :3] * k + old[..., :3] * j * (1 - k)) / np.maximum(t, 1e-6), a[..., :3])
        out.paste(Image.fromarray(np.concatenate([rgb, t * 255], 2).clip(0, 255).astype(np.uint8), "RGBA"), (i % 4 * C, i // 4 * C))

    def wave(s, k): return np.interp(np.arange(C), np.linspace(0, C, k), np.r_[0, rng.normal(0, s, k - 2), 0])[None]
    n = lambda s: periodic_noise(rng, (C, C), s)
    for i in range(4):                                                                                  # the seam runs across the middle, and meets the next one at both ends
        d = np.abs(y - m - wave(1.6, 9)); w = 3.0 + np.abs(wave(2.2, 14)); put(i, (46, 38, 28), np.clip(w + 1 - d, 0, 1) * .72); put(i, (70, 58, 42), np.exp(-(d / 13) ** 2) * .30 * np.clip(1 + .4 * n(3), 0, 1.4))
        im = Image.new("L", (C, C)); dr = ImageDraw.Draw(im)
        for _ in range(9 + 5 * i): p = rng.uniform(10, C - 10); s = rng.choice((-1, 1)); dr.line([(p, m), (p + rng.uniform(-9, 9), m + s * rng.uniform(8, 22)), (p + rng.uniform(-16, 16), m + s * rng.uniform(14, 34))], fill=int(rng.uniform(120, 200)), width=2)
        put(i, (196, 182, 150), np.array(im) / 255. * .7)                                                # loose threads
    d = np.abs(y - m); put(4, (34, 33, 30), np.clip(4.5 - d, 0, 1) * .85); put(4, (60, 56, 48), np.exp(-(d / 12) ** 2) * .30)
    for i in (5, 6):                                                                                     # the wall is along the top
        k = np.exp(-y / (34 + 10 * wave(1, 7) + 6 * n(10))) * .74 + .30 * np.exp(-y / 9) + np.exp(-y / 80) * .20; put(i, (52, 44, 32), k * np.clip(1 + .14 * n(2) + .10 * n(8), .3, 1.5) * np.clip((C - y) / 60, 0, 1))
        sp = np.clip(n(1.7) - 2.2, 0, 1) * np.exp(-y / 60) * 2; put(i, (176, 166, 140), sp)               # lint
    for i in (7, 14):                                                                                    # cracks
        im = Image.new("L", (C, C)); dr = ImageDraw.Draw(im); px, py, t = 8., rng.uniform(80, 170), 0.
        while px < C - 10:
            t = t * .7 + rng.normal(0, .5); qx, qy = px + rng.uniform(6, 13), float(np.clip(py + 9 * t, 12, C - 12)); dr.line([(px, py), (qx, qy)], fill=230, width=2 if rng.random() < .8 else 4)
            if rng.random() < .10: dr.line([(px, py), (px + rng.uniform(-4, 26), py + rng.uniform(-40, 40))], fill=170, width=1)
            px, py = qx, qy
        a = np.array(im) / 255.; put(i, (30, 28, 25), a * .85); put(i, (70, 64, 54), np.array(im.filter(ImageFilter.GaussianBlur(5))) / 255. * .9)
    e = np.hypot((x - m) / 1.35, y - m) + 1.2 * n(5); put(8, (58, 36, 18), np.exp(-(e / 13) ** 2) * .85); put(8, (18, 14, 11), np.clip(9 - e, 0, 1) * .92); put(8, (104, 96, 84), np.clip(4 - e, 0, 1) * .5)
    for dx, dy in ((-64, -52), (62, -54), (-61, 55), (64, 51)):                                          # where something stood
        q = np.maximum(np.abs(x - m - dx), np.abs(y - m - dy)); put(9, (40, 32, 22), np.clip((15 - q) / 3, 0, 1) * .46); put(9, (224, 210, 178), np.clip(1 - np.abs(y - m - dy - 15) / 2.5, 0, 1) * (np.abs(x - m - dx) < 14) * .28)
    r = np.hypot(x - m, y - m); put(10, (128, 66, 24), (np.exp(-((r - 58) / 4.) ** 2) * .85 + (r < 58) * .16) * np.clip(1 + .5 * n(9), .1, 1.4)); put(10, (150, 84, 34), np.exp(-(np.clip(r - 58, 0, 99) / 14) ** 2) * (r > 58) * .24)
    for dx, dy, s in ((-22, 8, 11), (30, -18, 8)): e = np.hypot(x - m - dx, y - m - dy) + 1.4 * n(6); put(11, (44, 40, 36), np.clip((s - e) / 2, 0, 1) * .82)
    ir = np.where(y < m, np.hypot((x - m) * (1.55 - (y - m) / 180), (y - m) * .92), np.maximum(np.abs(x - m) * 1.5, np.abs(y - m) * 1.0)) + 1.5 * n(9)
    put(12, (72, 42, 20), np.clip((66 - ir) / 5, 0, 1) * .55); put(12, (36, 24, 14), np.exp(-((ir - 58) / 7) ** 2) * .6)
    im = Image.new("L", (C, C)); dr = ImageDraw.Draw(im)
    for _ in range(7): px, py, g = rng.uniform(40, 200), rng.uniform(40, 210), rng.uniform(-.5, .5); dr.line([(px, py), (px + 34 * np.cos(g), py + 34 * np.sin(g))], fill=int(rng.uniform(90, 200)), width=int(rng.integers(3, 8)))
    put(13, (36, 32, 28), np.array(im.filter(ImageFilter.GaussianBlur(1.6))) / 255. * .8)
    put(15, (92, 60, 32), (np.exp(-((r - 27) / 3.) ** 2) * .75 + (r < 27) * .13) * np.clip(1 + .6 * n(8), 0, 1.4)); e = np.hypot(x - m - 44, y - m - 26) + n(4); put(15, (92, 60, 32), np.clip(6 - e, 0, 1) * .55)
    out.save(T + "level0_floor_marks.png", optimize=True)


if __name__ == "__main__":
    # the main one: the beige-tan of the first photograph, short and trodden flat, with tiny flecks
    loops("level0_carpet", (190, 176, 140), [(.10, (156, 138, 102)), (.07, (212, 200, 168)), (.05, (170, 142, 96)), (.02, (116, 100, 74))], 120, 144, 6101)
    cut("level0_carpet_mustard", (188, 162, 74), (130, 106, 40), 6102, 1.1, 3.4)
    loops("level0_carpet_pale", (202, 193, 168), [(.10, (182, 170, 144)), (.04, (160, 145, 118))], 92, 112, 6103, .30, .05)
    loops("level0_carpet_tan", (178, 160, 106), [(.10, (156, 138, 86)), (.08, (194, 178, 126))], 128, 150, 6104, .26)
    loops("level0_carpet_store", (110, 104, 122), [(.16, (84, 80, 100)), (.05, (150, 142, 158)), (.02, (138, 88, 92)), (.02, (86, 122, 126))], 100, 128, 6105, .38)
    cut("home_red_carpet", (140, 34, 38), (84, 14, 20), 6106, .9, 2.4, .12)
    wood(); concrete(); marks()
    floors.NAMES = {"level0_concrete": "Concrete Floor"}; floors.derived()
