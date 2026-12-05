"""Preview reels: short, labelled audio for judging the sound families by ear before they are wired into the game.

    python3 previews.py OUT_DIR
"""
import sys

import numpy as np

from dsp import *
import impacts as im
import motors as mo
import voices as vo
import space as sp

GAP = 1.2


class Reel:
    def __init__(self, name):
        self.name = name
        self.parts = []
        self.index = []
        self.t = 0.0

    def add(self, label, x, peak=0.85):
        x = trim(x, 1e-3, 0.1)
        x = x / (np.max(np.abs(x)) + 1e-9) * peak
        self.index.append((self.t, label, len(x) / SR))
        self.parts.append(x)
        self.parts.append(np.zeros(n_(GAP)))
        self.t += len(x) / SR + GAP

    def save(self, out):
        x = np.concatenate(self.parts)
        to_mp3(f"{out}/{self.name}.mp3", x, 0.95)
        with open(f"{out}/{self.name}.txt", "w") as f:
            for t, label, d in self.index:
                f.write(f"{int(t // 60)}:{t % 60:04.1f}  {label}  ({d:.1f}s)\n")
        print(self.name, f"{self.t:.0f}s", len(self.index), "takes")


def crew(rng):
    """Three people working at once on different materials, not in step."""
    out = np.zeros(n_(14))
    place(out, im.sequence(rng, im.hit_nail, 14, 0.33), 0.0, 0.8)
    place(out, im.sequence(rng, im.hit_plate, 6, 1.1, force=(0.5, 0.9)), 1.7, 0.6)
    place(out, im.sequence(rng, im.hit_concrete, 10, 0.55, tool="chisel", force=(0.5, 0.9)), 0.6, 0.7)
    return out


def main(out):
    rng = np.random.default_rng(20241205)

    r = Reel("1_hammers")
    r.add("nailing into framing, medium pace", im.sequence(rng, im.hit_nail, 7, 0.30))
    r.add("nailing, slow and careful", im.sequence(rng, im.hit_nail, 9, 0.42, jitter=0.2))
    r.add("nailing, fast (a roofer's rhythm)", im.sequence(rng, im.hit_nail, 8, 0.19, jitter=0.1))
    r.add("plank dropped on concrete", im.board_drop(rng))
    for i in range(4):
        r.add(f"hammer on sheet steel, take {i + 1}", im.hit_plate(rng))
    r.add("hammering a steel sheet, irregular", im.sequence(rng, im.hit_plate, 6, 0.7, force=(0.5, 1.0)))
    for i in range(3):
        r.add(f"hammer on a steel beam, take {i + 1}", im.hit_plate(rng, size="beam"))
    for i in range(3):
        r.add(f"hammer on a pipe, take {i + 1}", im.hit_pipe(rng))
    for i in range(2):
        r.add(f"sledge on concrete, take {i + 1}", im.sequence(rng, im.hit_concrete, 4, 0.8, tool="sledge"))
    r.add("chiselling concrete", im.sequence(rng, im.hit_concrete, 9, 0.2, tool="chisel", force=(0.6, 1.0)))
    r.add("three people at once: nails, sheet steel, concrete chisel", crew(rng))
    r.save(out)

    r = Reel("2_drills")
    r.add("rotary hammer drill into concrete, take 1", mo.drill(rng, "concrete"))
    r.add("rotary hammer drill into concrete, take 2", mo.drill(rng, "concrete"))
    r.add("drill into timber", mo.drill(rng, "wood"))
    r.add("drill into steel", mo.drill(rng, "metal"))
    r.add("cordless driver, several screws", mo.driver(rng))
    r.save(out)

    r = Reel("3_saws_and_cutting")
    r.add("circular saw through a board, take 1", mo.circular_saw(rng))
    r.add("circular saw through a board, take 2", mo.circular_saw(rng, 3.5))
    r.add("angle grinder on steel", mo.angle_grinder(rng))
    r.add("handsaw through a board", mo.hand_saw(rng))
    r.add("arc welding in bursts", mo.welding(rng))
    r.save(out)

    r = Reel("4_metalwork_and_dropped_things")
    for i in range(2):
        r.add(f"steel pipe dropped, take {i + 1}", im.pipe_drop(rng))
    for i in range(2):
        r.add(f"hand tool dropped, take {i + 1}", im.tool_drop(rng))
    for i in range(2):
        r.add(f"chain dragged, take {i + 1}", im.chain_rattle(rng, 2.5))
    for i in range(2):
        r.add(f"scaffold tubes knocked together, take {i + 1}", im.scaffold_clank(rng))
    r.add("sheet of plywood laid down", im.sheet_slap(rng))
    r.save(out)

    r = Reel("5_machinery")
    r.add("air compressor cycle: start, run, vent, stop", mo.compressor(rng, 14), 0.85)
    r.add("diesel generator, 15 seconds of a longer loop", mo.generator(rng, 40)[: n_(15)])
    r.add("ventilation, 15 seconds of a longer loop", mo.vent(rng, 45)[: n_(15)])
    r.add("electrical hum, 10 seconds", mo.hum(rng, 40)[: n_(10)])
    r.save(out)

    r = Reel("6_people")
    r.add("two people talking, close and dry (nothing is said)", vo.conversation(rng, 9))
    for i in range(3):
        r.add(f"a shout, take {i + 1}", vo.shout(rng, rng.uniform(110, 190), rng.uniform(0.95, 1.2)))
    r.add("boots on dusty concrete", vo.walk(rng, 8, 0.55, "grit"))
    r.add("boots on a scaffold plank", vo.walk(rng, 8, 0.5, "board"))
    r.add("boots on steel grating", vo.walk(rng, 8, 0.52, "grate"))
    r.add("heavy boots, slow", vo.walk(rng, 7, 0.85, "grit", 1.3))
    r.add("something heavy dragged", vo.drag(rng, 3))
    r.add("overalls and a tool bag", vo.rustle(rng, 1.6))
    r.save(out)

    # the same sound at four distances: near, across the hall, far off in the building, behind a wall
    r = Reel("7_distance_and_walls")
    srcs = [("hammer on a pipe", lambda: im.sequence(rng, im.hit_pipe, 4, 0.9)),
            ("nailing", lambda: im.sequence(rng, im.hit_nail, 7, 0.3)),
            ("drill into concrete (7 s)", lambda: mo.drill(rng, "concrete", 6.0)[: n_(7)]),
            ("two people talking", lambda: vo.conversation(rng, 8)),
            ("angle grinder", lambda: mo.angle_grinder(rng, 6.0)[: n_(8)])]
    for name, fn in srcs:
        vs = sp.variants(fn(), rng)
        for k, lab in (("near", "in the same room"), ("mid", "across the hall"), ("far", "far off in the building"), ("muffled", "behind a wall")):
            r.add(f"{name}: {lab}", vs[k], {"near": 0.85, "mid": 0.6, "far": 0.4, "muffled": 0.35}[k])
    r.save(out)

    scene(out, rng)


def scene(out, rng, dur=80.0):
    """The site as a listener would hear it: independent sources in different places, each starting and stopping on its own schedule."""
    n = n_(dur + 12)
    L = np.zeros(n)
    R = np.zeros(n)
    log = []

    def put(x, at, dist, ang, wall=False, gain=1.0, label=""):
        vs = sp.variants(x, rng)
        k = "muffled" if wall else "near" if dist < 9 else "mid" if dist < 24 else "far"
        y = vs[k] * gain / (1 + dist / 9)
        pan = np.sin(np.radians(ang))
        l, r_ = np.sqrt((1 - pan) / 2), np.sqrt((1 + pan) / 2)
        place(L, y, at, l)
        place(R, y, at, r_)
        log.append((at, label, k, dist, ang))

    put(mo.generator(rng, 40), 0.0, 40, -70, gain=1.4, label="generator (running all the time)")
    put(mo.generator(rng, 40), 38.0, 40, -70, gain=1.4, label="generator (loop repeats)")
    put(mo.vent(rng, 45), 0.0, 28, 20, gain=1.5, label="ventilation")
    put(mo.vent(rng, 45), 43.0, 28, 20, gain=1.5, label="ventilation (loop repeats)")
    put(mo.compressor(rng, 15), 6.0, 30, 100, gain=2.0, label="compressor cycle")
    put(mo.compressor(rng, 11), 52.0, 30, 100, gain=2.0, label="compressor cycle")
    # a crew nailing in a room off to the right, behind a wall; a drill session somewhere ahead; a grinder far left
    t = 3.0
    while t < dur - 6:
        put(im.sequence(rng, im.hit_nail, int(rng.integers(5, 12)), rng.uniform(0.24, 0.42)), t, 18, 55, wall=True, gain=1.4, label="nailing behind a wall")
        t += rng.uniform(9, 22)
    t = 14.0
    while t < dur - 10:
        put(mo.drill(rng, "concrete", rng.uniform(4, 10)), t, rng.uniform(14, 34), -15, gain=1.8, label="drilling concrete")
        t += rng.uniform(22, 35)
    for at, d, a in ((9, 26, -110), (31, 16, 140), (57, 38, -40)):
        put(im.pipe_drop(rng), at, d, a, gain=1.6, label="pipe dropped")
    put(mo.angle_grinder(rng, 7), 22.0, 45, -95, gain=2.4, label="grinder")
    put(mo.welding(rng, 8), 44.0, 52, 75, gain=3.0, label="welding")
    put(vo.conversation(rng, 12), 17.0, 30, -35, wall=True, gain=2.5, label="talking behind a wall")
    put(vo.conversation(rng, 10), 60.0, 40, 30, gain=2.5, label="talking far off")
    put(vo.shout(rng, 140, 1.0), 38.0, 34, 120, gain=2.5, label="a shout")
    put(vo.walk(rng, 7, 0.55, "board"), 25.0, 14, 60, gain=1.2, label="boots on planks above")
    put(im.chain_rattle(rng, 3), 47.0, 22, -60, gain=1.6, label="chain")
    put(im.scaffold_clank(rng), 66.0, 24, 10, gain=1.6, label="scaffold clank")
    n_out = n_(dur)
    st = np.stack([L[:n_out], R[:n_out]], axis=1)
    to_mp3(f"{out}/8_the_site_80s_headphones.mp3", None, 0.95, stereo=st)
    with open(f"{out}/8_the_site_80s_headphones.txt", "w") as f:
        for at, label, k, d, a in sorted(log):
            f.write(f"{int(at // 60)}:{at % 60:04.1f}  {label}  [{k}, {d:.0f} blocks, {'left' if a < -15 else 'right' if a > 15 else 'centre'}]\n")
    print("scene", dur, "s")


if __name__ == "__main__":
    import os
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    main(out)
