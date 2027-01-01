"""Flat-colour swatches for the clock guys' hats (ClockManModel.HATS): nine 32 x 14 logical-pixel patches at x (160 in the new map), y 14 * i."""
import numpy as np

SWATCHES = [(24, 32, 70), (22, 22, 26), (74, 82, 52), (170, 36, 30), (236, 236, 232), (40, 80, 160), (232, 190, 30), (196, 166, 112), (110, 112, 116)]


def paint(tex, S, x=96):
    for i, c in enumerate(SWATCHES):
        tex[14 * i * S:14 * (i + 1) * S, x * S:(x + 32) * S, :3] = np.array(c, np.float32)
        tex[14 * i * S:14 * (i + 1) * S, x * S:(x + 32) * S, 3] = 255

