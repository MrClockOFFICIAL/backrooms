"""A small acoustics toolkit for the mod's sounds: a room's impulse response from its size and what its surfaces are made of
(Sabine reverberation time per octave band, a few early reflections off the walls), air absorption with distance, and a muffled
'through a wall' filter. Nothing here has been heard by ear: the checks in check_realism.py measure the result instead.

    import room; ir = room.impulse_response(room.Room(6, 4, 2.4, "concrete"), src=(1, 1.2, 1.5), mic=(4, 3, 1.6))
"""
import numpy as np

SR = 44100
BANDS = [125, 250, 500, 1000, 2000, 4000]
# absorption coefficients per band (125 Hz .. 4 kHz); textbook values, rounded
ABSORB = {
    "concrete": [0.01, 0.01, 0.02, 0.02, 0.02, 0.03],
    "brick":    [0.03, 0.03, 0.03, 0.04, 0.05, 0.07],
    "plaster":  [0.02, 0.03, 0.04, 0.05, 0.04, 0.03],
    "wood":     [0.15, 0.11, 0.10, 0.07, 0.06, 0.07],
    "carpet":   [0.08, 0.24, 0.57, 0.69, 0.71, 0.73],
    "tile":     [0.01, 0.01, 0.01, 0.02, 0.02, 0.02],
}


class Room:
    def __init__(self, w, d, h, walls="concrete", floor=None, ceiling=None, clutter=0.08):
        """clutter: extra absorption (added to every surface's coefficient) for what stands in a real room: pipes, boilers, crates, shelving."""
        self.w, self.d, self.h, self.clutter = w, d, h, clutter
        self.walls, self.floor, self.ceiling = walls, floor or walls, ceiling or walls

    def volume(self):
        return self.w * self.d * self.h

    def rt60(self):
        """Sabine: RT60 = 0.161 V / A per band, A the sum of surface area x absorption (+ air at the top bands)."""
        w, d, h = self.w, self.d, self.h
        areas = [(self.walls, 2 * (w + d) * h), (self.floor, w * d), (self.ceiling, w * d)]
        out = []
        for i, f in enumerate(BANDS):
            a = sum(s * (ABSORB[m][i] + self.clutter) for m, s in areas)
            air = 4 * (0.0000 if f < 1000 else 0.0010 if f < 2000 else 0.0026 if f < 4000 else 0.0090) * self.volume()
            out.append(0.161 * self.volume() / (a + air))
        return out


def _band_noise(rng, n, lo, hi):
    f = np.fft.rfftfreq(n, 1 / SR)
    m = ((f >= lo) & (f < hi)).astype(float)
    return np.fft.irfft(np.fft.rfft(rng.standard_normal(n)) * m, n)


def impulse_response(room, src, mic, seed=0):
    """A direct sound, six early reflections (image sources off each surface) and a diffuse tail whose decay is the room's RT60 band by band."""
    rng = np.random.default_rng(seed)
    rt = room.rt60()
    n = int(min(max(rt) * 1.1, 6.0) * SR)
    h = np.zeros(n)
    c = 343.0
    s, m = np.array(src, float), np.array(mic, float)
    dims = np.array([room.w, room.d, room.h])
    imgs = [s]
    for ax in range(3):
        for wall in (0.0, dims[ax]):
            im = s.copy()
            im[ax] = 2 * wall - s[ax]
            imgs.append(im)
    for k, im in enumerate(imgs):
        dist = float(np.linalg.norm(im - m))
        i = int(dist / c * SR)
        if i < n - 3:
            g = (1.0 if k == 0 else 0.7) / max(dist, 0.5)
            h[i:i + 3] += g * np.array([0.5, 1.0, 0.5])
    t = np.arange(n) / SR
    t0 = float(np.linalg.norm(imgs[0] - m)) / c
    edges = [0] + [int(np.sqrt(BANDS[i] * BANDS[i + 1]) / (SR / 2) * (n // 2)) * 0 for i in range(0)]
    tail = np.zeros(n)
    lows = [60, 177, 354, 707, 1414, 2828]
    highs = [177, 354, 707, 1414, 2828, 7000]
    for i in range(len(BANDS)):
        # amplitude falls 60 dB over RT60: exp(-6.91 t / RT60)
        env = np.exp(-6.91 * np.clip(t - t0, 0, None) / rt[i]) * (t > t0 + 0.012)
        tail += _band_noise(rng, n, lows[i], highs[i]) * env
    tail *= 0.12 / (np.sqrt(np.mean(tail ** 2)) + 1e-9) * (1.0 / max(1.0, np.sqrt(room.volume()) / 6))
    h = h + tail
    return h / (np.max(np.abs(h)) + 1e-9)


def apply(x, ir, wet=0.5):
    n = len(x) + len(ir)
    y = np.fft.irfft(np.fft.rfft(x, n) * np.fft.rfft(ir, n), n)
    y *= np.sqrt(np.sum(x ** 2) / (np.sum(y ** 2) + 1e-12))
    return np.concatenate([x, np.zeros(len(ir))]) * (1 - wet) + y * wet


def air_absorb(x, metres):
    """High frequencies fade with distance (about 1 dB per 10 m at 2 kHz, far more at 8 kHz): a one-pole low-pass that closes with range."""
    fc = 16000.0 / (1.0 + metres / 12.0)
    f = np.fft.rfftfreq(len(x), 1 / SR)
    return np.fft.irfft(np.fft.rfft(x) / (1 + (f / fc) ** 2), len(x))


def through_wall(x, wall_mass=200.0):
    """Mass-law transmission loss rises 6 dB per octave: a heavy wall keeps the lows and loses the rest."""
    f = np.fft.rfftfreq(len(x), 1 / SR)
    loss_db = np.clip(20 * np.log10(np.maximum(f, 20) * wall_mass / 1000.0) - 24, 0, 60)
    return np.fft.irfft(np.fft.rfft(x) * 10 ** (-loss_db / 20), len(x))


def measured_rt60(ir):
    """Schroeder backward integration: the time for the energy decay curve to fall from -5 to -25 dB, times three."""
    e = np.cumsum((ir ** 2)[::-1])[::-1]
    edc = 10 * np.log10(e / e[0] + 1e-12)
    i5 = int(np.argmax(edc <= -5))
    i25 = int(np.argmax(edc <= -25))
    if i25 <= i5:
        return 0.0
    return (i25 - i5) / SR * 3.0
