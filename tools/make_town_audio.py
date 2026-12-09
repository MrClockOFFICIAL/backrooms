"""Clockwork Suburbs audio (Beta 1.1): a town chime, a far bell and a crowd murmur of ticks. Deterministic (fixed seed); touches nothing else.
Registers three sound events in sounds.json with subtitles. Sound has never been heard by ear by the author of this script."""
import json, os, subprocess, tempfile, wave
import numpy as np

R = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "backrooms") + "/"
SR = 32000
OUT = R + "sounds/clock/"
os.makedirs(OUT, exist_ok=True)
rng = np.random.default_rng(20261209)


def t_(n):
    return np.arange(n) / SR


def lp(x, hz, order=4):
    X = np.fft.rfft(x)
    fr = np.fft.rfftfreq(len(x), 1 / SR)
    return np.fft.irfft(X / (1 + (fr / hz) ** order), len(x))


def save(name, x, gain=0.7):
    x = x / (np.max(np.abs(x)) + 1e-9) * gain
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as fh:
        p = fh.name
    with wave.open(p, "wb") as wv:
        wv.setnchannels(1); wv.setsampwidth(2); wv.setframerate(SR)
        wv.writeframes((x * 32767).astype(np.int16).tobytes())
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", p, "-c:a", "libvorbis", "-q:a", "5", OUT + name + ".ogg"], check=True)
    os.remove(p)


def bell(f0, dur, partials=((1, 1.0, 1.0), (2.0, 0.6, 0.7), (2.76, 0.5, 0.5), (4.07, 0.3, 0.35), (5.4, 0.2, 0.25))):
    n = int(SR * dur); t = t_(n)
    x = sum(a * np.sin(2 * np.pi * f0 * m * t) * np.exp(-t / (dur * 0.35 * d)) for m, a, d in partials)
    return x * np.minimum(1, t / 0.003)


# one strike of the town chime: a clear mid bell
save("town_chime", bell(520, 3.0), 0.6)
# a far bell: low, long, slightly muffled
save("town_bell_far", lp(bell(196, 4.5), 900, 2), 0.6)
# a crowd murmur: soft band-limited noise swelling and ebbing, with small dry ticks scattered through it
n = int(SR * 4.0); t = t_(n)
mur = lp(rng.standard_normal(n), 700, 3) - lp(rng.standard_normal(n), 180, 3) * 0.8
mur *= 0.5 + 0.5 * np.sin(2 * np.pi * 0.7 * t + 1.0) ** 2
for k in range(14):
    at = int(SR * (0.1 + 3.7 * rng.random()))
    m = min(400, n - at)
    mur[at:at + m] += np.sin(2 * np.pi * (1700 + 900 * rng.random()) * t_(m)) * np.exp(-t_(m) / 0.008) * 0.25
mur *= np.minimum(1, np.minimum(t / 0.4, (t[-1] - t) / 0.6))
save("town_murmur", mur, 0.45)

d = json.load(open(R + "sounds.json"))
lang = json.load(open(R + "lang/en_us.json"))
for key, sub, f, att in (("entity.backrooms.town.chime", "A chime", "clock/town_chime", 48), ("entity.backrooms.town.bell_far", "A bell, far away", "clock/town_bell_far", 80),
                         ("entity.backrooms.town.murmur", "Murmuring", "clock/town_murmur", 24)):
    d[key] = {"subtitle": "subtitles.backrooms." + key.split("backrooms.")[1], "sounds": [{"name": "backrooms:" + f, "attenuation_distance": att}]}
    lang["subtitles.backrooms." + key.split("backrooms.")[1]] = sub
json.dump(d, open(R + "sounds.json", "w"), indent=1)
json.dump(lang, open(R + "lang/en_us.json", "w"), indent=1)
print("wrote the town's chime, far bell and murmur")
