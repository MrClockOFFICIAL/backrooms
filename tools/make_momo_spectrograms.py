#!/usr/bin/env python3
"""Spectrograms of Momo's new sounds, so they can be read as well as heard: docs/audio/momo/*.png.

Each picture is one take (waveform above, spectrogram below, 0-8 kHz, dB). The mimicry picture puts a copy next to its
source (a door, a squeak, a step, the chime) so the "almost right" can be seen: the copy's tail is a breath or a bird click.

    python3 tools/make_momo_spectrograms.py
"""
import os
import subprocess

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
import numpy as np

SR = 32000
D = "src/main/resources/assets/backrooms/sounds/momo/"
OUT = "docs/audio/momo/"
os.makedirs(OUT, exist_ok=True)


def load(name):
    r = subprocess.run(["ffmpeg", "-v", "error", "-i", D + name + ".ogg", "-f", "s16le", "-ac", "1", "-ar", str(SR), "-"],
                       capture_output=True, check=True).stdout
    return np.frombuffer(r, np.int16) / 32768


def panel(fig, axs, name, title):
    x = load(name)
    t = np.arange(len(x)) / SR
    axs[0].plot(t, x, lw=0.4, color="#335")
    axs[0].set_xlim(0, t[-1]); axs[0].set_ylim(-1, 1); axs[0].set_title(title, fontsize=9); axs[0].set_xticks([])
    axs[1].specgram(x, NFFT=1024, Fs=SR, noverlap=896, cmap="magma", vmin=-110, vmax=-20)
    axs[1].set_ylim(0, 8000); axs[1].set_xlim(0, t[-1])
    axs[1].set_xlabel("s"); axs[1].set_ylabel("Hz")


def single(file, name, title):
    fig, axs = plt.subplots(2, 1, figsize=(8, 4), gridspec_kw={"height_ratios": [1, 3]})
    panel(fig, axs, name, title)
    fig.tight_layout(); fig.savefig(OUT + file, dpi=110); plt.close(fig)


def pair(file, items):
    fig, axs = plt.subplots(2, len(items), figsize=(5 * len(items), 4), gridspec_kw={"height_ratios": [1, 3]})
    for i, (name, title) in enumerate(items):
        panel(fig, axs[:, i], name, title)
    fig.tight_layout(); fig.savefig(OUT + file, dpi=100); plt.close(fig)


single("breath.png", "breath_nasal1", "breath_nasal1: a long neck, narrow and nasal, not a human lung")
single("cluck.png", "cluck1", "cluck1: two voices of the syrinx pulled apart")
single("scream.png", "scream1", "scream1: a glottal source with fry, breaks and period doubling")
pair("mimicry_door.png", [("mimic_door1", "mimic_door1: her copy of a door"), ("mimic_squeak1", "mimic_squeak1: her copy of an outlet's squeak")])
pair("mimicry_steps.png", [("mimic_step_tile1", "mimic_step_tile1: your step on tile, copied"), ("step_tile_walk1", "step_tile_walk1: her own step on tile")])
pair("mimicry_voice.png", [("mimic_hm1", "mimic_hm1: a word's shape, copied"), ("mimic_chime1", "mimic_chime1: the intercom chime, copied")])
pair("footsteps_a.png", [(f"step_{f}_walk1", f"step_{f}_walk1") for f in ("carpet", "tile", "wood")])
pair("footsteps_b.png", [(f"step_{f}_walk1", f"step_{f}_walk1") for f in ("concrete", "metal", "water")])
pair("rooms.png", [("scream1", "scream1: open"), ("scream_muffled1", "scream_muffled1: through a wall"), ("scream_ring1", "scream_ring1: a tiled stairwell")])
print("wrote", len(os.listdir(OUT)), "pictures to", OUT)
