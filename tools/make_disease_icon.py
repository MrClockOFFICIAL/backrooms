#!/usr/bin/env python3
"""Fisher Mill's Disease, the effect's icon: a pair of sick lungs with the mill's dust settled in the bottom of them. 36 x 36, drawn twice as fine as Minecraft's own."""
import os
import numpy as np
from PIL import Image, ImageDraw

OUT = os.path.join(os.path.dirname(__file__), "../src/main/resources/assets/backrooms/textures/mob_effect/fisher_mills_disease.png")
N, S = 36, 16
# the lung on the left of the picture, from its top round by the outside; the other is its mirror, less the notch the heart sits in
LUNG = [(13.2, 6.2), (10.6, 6.6), (7.6, 9.4), (5.0, 13.6), (3.0, 18.8), (1.8, 24.4), (1.8, 29.2), (3.2, 32.6), (5.6, 33.6), (8.6, 32.4), (12.0, 30.6), (14.8, 30.0), (15.9, 28.0), (15.9, 22.0), (15.6, 15.0), (15.2, 9.0)]
OTHER = [(N - x, y) for x, y in LUNG[:11]] + [(N - 13.4, 29.6), (N - 13.0, 27.4), (N - 14.2, 25.0), (N - 15.8, 22.0), (N - 15.6, 15.0), (N - 15.2, 9.0)]


def smooth(p, n=3):
    for _ in range(n):
        p = [q for a, b in zip(p, p[1:] + p[:1]) for q in ((a[0] * .75 + b[0] * .25, a[1] * .75 + b[1] * .25), (a[0] * .25 + b[0] * .75, a[1] * .25 + b[1] * .75))]
    return p


def mask(draw):
    im = Image.new("L", (N * S, N * S)); draw(ImageDraw.Draw(im))
    return np.asarray(im.resize((N, N), Image.BOX), float) / 255 > .5


def poly(p): return mask(lambda d: d.polygon([(x * S, y * S) for x, y in smooth(p)], fill=255))


def line(p, w): return mask(lambda d: d.line([(x * S, y * S) for x, y in p], fill=255, width=int(w * S), joint="curve"))


def near(m):
    q = np.pad(m, 1); return q[:-2, 1:-1] | q[2:, 1:-1] | q[1:-1, :-2] | q[1:-1, 2:]


def main():
    g = np.random.default_rng(1911); yy, xx = np.mgrid[0:N, 0:N].astype(float)
    a = np.zeros((N, N, 4)); lungs = [poly(LUNG), poly(OTHER)]; both = lungs[0] | lungs[1]
    pipe = line([(18, 1), (18, 11)], 4.2) | line([(18, 10), (14.2, 14.5)], 2.6) | line([(18, 10), (21.8, 14.5)], 2.6)
    edge = near(both | pipe) & ~(both | pipe)
    a[edge] = (38, 18, 22, 255)
    for k, m in enumerate(lungs):                                                    # lit from the top left, in steps, going grey toward the bottom
        cx, cy = (9.4, 20) if k == 0 else (N - 9.4, 20)
        l = 1.0 - .085 * np.hypot((xx - cx + 2.6) * 1.25, (yy - cy + 7) * .72); l = np.clip(np.round(l * 6) / 6, .1, 1)[..., None]
        c = np.array((96, 34, 42)) * (1 - l) + np.array((214, 112, 108)) * l; sick = np.clip((yy - 12) / 26, 0, .55)[..., None]
        a[m, :3] = (c * (1 - sick) + np.array((112, 98, 88)) * sick)[m]; a[m, 3] = 255
        rim = m & near(~m); a[rim, :3] *= .74
    for p in ([(14, 14), (10.5, 18), (8, 24)], [(11.5, 17), (12.4, 23)], [(10.2, 18.6), (6.4, 19.6)]):    # the branches in them
        for q in (p, [(N - x, y) for x, y in p]): m = line(q, 1.0) & both; a[m, :3] = a[m, :3] * .35 + np.array((70, 24, 32)) * .65
    top = 25.2 + 1.1 * np.sin(xx * .9) + .7 * np.sin(xx * 2.1 + 1)                          # the dust, lying in the bottom
    dust = both & (yy > top); d = np.where(dust & ~(both & (yy - 1 > top)), 236, 206 - (yy - 25) * 6) + g.integers(-9, 10, (N, N))
    a[dust, :3] = np.stack([d, d * .975, d * .9], -1)[dust]; rim = dust & near(~both); a[rim, :3] *= .78
    for x, y in ((6, 21), (9, 15), (12, 21), (5, 24), (N - 7, 20), (N - 10, 14), (N - 12, 19), (N - 5, 23), (N - 9, 23)):    # more of it on its way down
        a[y, x, :3] = (232, 226, 208)
    for p in ([(4.5, 28.5), (7.5, 26.6)], [(9.5, 30.5), (12.5, 27.5)], [(N - 5, 27), (N - 8, 30)]):    # and splinters
        m = line(p, .8) & both; a[m, :3] = (120, 112, 100)
    a[pipe] = (222, 196, 176, 255); a[pipe & (xx >= 19), :3] = (178, 146, 130)
    ring = pipe & (yy < 11) & (yy.astype(int) % 3 == 0); a[ring, :3] *= .72
    a[pipe & (yy < 1.5) , :3] = (96, 58, 58)
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGBA").save(OUT)


if __name__ == "__main__": main()
