"""Flat-colour swatches for the clock guys' hats (ClockManModel.HATS): nine 32 x 14 logical-pixel patches at x 96, y 14 * i."""
import numpy as np

SWATCHES = [(24, 32, 70), (22, 22, 26), (74, 82, 52), (170, 36, 30), (236, 236, 232), (40, 80, 160), (232, 190, 30), (196, 166, 112), (110, 112, 116)]


def paint(tex, S):
    for i, c in enumerate(SWATCHES):
        tex[14 * i * S:14 * (i + 1) * S, 96 * S:128 * S, :3] = np.array(c, np.float32)
        tex[14 * i * S:14 * (i + 1) * S, 96 * S:128 * S, 3] = 255


if __name__ == "__main__":
    from PIL import Image
    p = "src/main/resources/assets/backrooms/textures/entity/clock_man.png"
    im = np.array(Image.open(p).convert("RGBA")).astype(np.float32)
    paint(im, im.shape[1] // 128)
    Image.fromarray(im.astype(np.uint8), "RGBA").save(p)
