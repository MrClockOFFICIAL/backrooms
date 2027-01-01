"""Measures every sound of the doors, since nobody's ear has: nothing clips, nothing's a pure tone, no two takes are the same sound, no loop has a beat of its own,
nothing falls to dead silence, the far-off ones have lost their highs, and the takes of one event are about as loud as one another. Writes the main sounds'
spectrograms and their numbers to docs/audio/doors/.

    python3 tools/acoustics/check_doors.py [--pictures]
"""
import json, os, subprocess, sys
from multiprocessing.pool import ThreadPool
import numpy as np

R = "src/main/resources/assets/backrooms/"
SR = 22050
S = {k[6:]: v for k, v in json.load(open(R + "sounds.json")).items() if k.startswith("doors.")}
fails = []


def check(ok, msg):
    if not ok: fails.append(msg); print("FAIL", msg)


def load(n):
    raw = subprocess.run(["ffmpeg", "-loglevel", "error", "-i", R + "sounds/" + n.split(":")[1] + ".ogg", "-f", "f32le", "-ac", "1", "-ar", str(SR), "-"], capture_output=True, check=True).stdout
    return np.frombuffer(raw, dtype=np.float32)


def loud(x):
    k = int(.05 * SR)
    c = np.cumsum(np.concatenate([[0], x ** 2]))
    return 10 * np.log10((c[k:] - c[:-k]).max() / k + 1e-12)


def tone(x):
    """How much of the whole sits in its one narrowest, strongest line (1: a pure tone)."""
    p = np.abs(np.fft.rfft(x * np.hanning(len(x)))) ** 2
    k, w = int(np.argmax(p)), max(3, int(6 * len(x) / SR))
    return p[max(0, k - w):k + w].sum() / (p.sum() + 1e-12)


def same(xs):
    """The two most alike of an event's takes, slid along one another to where they fit best."""
    n = 1 << int(np.ceil(np.log2(2 * max(map(len, xs)))))
    f = [np.fft.rfft(x / (np.linalg.norm(x) + 1e-12), n) for x in xs]
    return max((np.max(np.abs(np.fft.irfft(f[i] * np.conj(f[j]), n))) for i in range(len(f)) for j in range(i)), default=0)


def centre(x):
    p = np.abs(np.fft.rfft(x)) ** 2
    return (np.fft.rfftfreq(len(x), 1 / SR) * p).sum() / p.sum()


def highs(x, over=500):
    """How much of it is above that."""
    p = np.abs(np.fft.rfft(x)) ** 2
    return p[int(over * len(x) / SR):].sum() / p.sum()


names = sorted({s["name"] for v in S.values() for s in v["sounds"]})
with ThreadPool(3) as p: X = dict(zip(names, p.map(load, names)))
loops = [k for k in S if k.startswith(("slide_", "lift_")) or k in ("shutter_roll", "frame_move", "beacon", "sign_buzz")]
rows = {}
for ev, v in S.items():
    xs = [X[s["name"]] for s in v["sounds"]]
    for s, x in zip(v["sounds"], xs):
        n = s["name"][16:]
        pk = np.max(np.abs(x))
        check(.03 < pk <= 1.0 and np.mean(np.abs(x) > .995) < 1e-4, f"{n}: peak {pk:.2f}")
        t = tone(x)
        check(t < .6, f"{n}: {t:.2f} of it is one tone")
        z = np.abs(x[int(.01 * SR):-int(.03 * SR)]) < 1e-7
        run = 0
        if z.any(): d = np.diff(np.concatenate([[0], z.astype(int), [0]])); run = (np.nonzero(d == -1)[0] - np.nonzero(d == 1)[0]).max()
        check(run < .02 * SR, f"{n}: {run / SR:.3f} s of dead silence")
        if ev not in loops: check(abs(x[-1]) < .01, f"{n}: cut off at its end")
    if ev in loops:
        x = xs[0]
        check(abs(x[0] - x[-1]) < max(.02, 3 * np.std(np.diff(x))), f"{ev}: a click where it comes round")
        e = np.add.reduceat(np.abs(x), np.arange(0, len(x) - 110, 110))
        e = e - np.convolve(e, np.ones(101) / 101, "same")
        a = np.fft.irfft(np.abs(np.fft.rfft(e, 2 * len(e))) ** 2)[:len(e)]
        a /= a[0]
        far = a[int(.5 * SR / 110):int(len(e) * .5)]
        check(far.max() < .6, f"{ev}: repeats every {(far.argmax() + .5 * SR / 110) * 110 / SR:.2f} s ({far.max():.2f})")
    else:
        c = same(xs)
        check(c < .9, f"{ev}: two takes are {c:.2f} alike")
        l = [loud(x) for x in xs]
        check(max(l) - min(l) < 9, f"{ev}: takes {max(l) - min(l):.1f} dB apart")
        check(len(xs) >= (3 if ev.endswith("_far") else 4 if ev.endswith("_hall") else 10 if ev.startswith(("slam_", "bolt_")) else 6), f"{ev}: only {len(xs)} takes")
        rows[ev] = (np.mean([len(x) / SR for x in xs]), np.mean(l), np.mean([centre(x) for x in xs]), c)
    if ev.endswith("_far"):
        a, b = np.mean([highs(x) for x in xs]), np.mean([highs(X[s["name"]]) for s in S[ev[:-4]]["sounds"]])
        if b > .9: a, b = np.mean([highs(x, 2500) for x in xs]), np.mean([highs(X[s["name"]], 2500) for s in S[ev[:-4]]["sounds"]])          # (a beep has nothing low to keep)
        check(a < b * .5, f"{ev}: {a:.3f} of it's still high, far off; near, {b:.3f}")
for st, zs in {"bolted": "1x2 2x2 3x2 3x3 4x3 4x4", "bulkhead": "2x2 3x3 4x3 4x4", "facility": "1x2 2x2 3x3", "blast": "1x2 2x2 3x3"}.items():
    z = zs.split()
    a, b = rows[f"slam_{st}_{z[0]}"], rows[f"slam_{st}_{z[-1]}"]
    check(b[2] < a[2], f"{st}: the biggest slam ({b[2]:.0f} Hz) isn't deeper than the smallest ({a[2]:.0f})")
    check(b[1] > a[1], f"{st}: the biggest slam isn't louder than the smallest")
print(len(names), "sounds,", len(S), "events,", len(fails), "failures")
if "--pictures" in sys.argv:
    from PIL import Image, ImageDraw
    out = "docs/audio/doors/"
    os.makedirs(out, exist_ok=True)

    def spec(x, w=520, h=190):
        n = 1024
        x = np.concatenate([x, np.zeros(n)])
        hop = max(32, (len(x) - n) // w)
        a = np.array([20 * np.log10(np.abs(np.fft.rfft(x[i:i + n] * np.hanning(n))) + 1e-6) for i in range(0, len(x) - n, hop)][:w]).T
        f = np.geomspace(30, 11000, h)[::-1] / (SR / 2) * (n / 2)
        a = a[np.clip(f.astype(int), 0, n // 2)]
        a = np.clip((a - a.max() + 75) / 75, 0, 1)
        im = np.stack([np.clip(a * 1.6, 0, 1), np.clip(a * 1.5 - .35, 0, 1), np.clip(a * .9 - .05 + (a > .9) * .3, 0, 1)], 2)
        return Image.fromarray((im * 255).astype(np.uint8)).resize((w, h))
    styles = {"facility": "2x2", "bolted": "3x3", "chevron": "3x3", "bulkhead": "4x4", "blast": "3x3", "vault": "4x4"}
    for st, z in styles.items():
        im = Image.new("RGB", (1660, 236), (24, 24, 26))
        g = ImageDraw.Draw(im)
        for i, ev in enumerate((f"slam_{st}_{z}", f"bolt_{st}", f"slide_{st}_{z}")):
            x = X[S[ev]["sounds"][0]["name"]]
            x = x[:3 * SR]
            im.paste(spec(x), (20 + i * 545, 32))
            g.text((22 + i * 545, 12), f"{ev}   {len(x) / SR:.2f} s, 30 Hz to 11 kHz", fill=(210, 210, 205))
        im.save(out + st + ".png", optimize=True)
    json.dump({k: [round(float(q), 3) for q in v] for k, v in rows.items()}, open(out + "measured.json", "w"), indent=0)
sys.exit(1 if fails else 0)
