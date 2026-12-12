#!/usr/bin/env python3
"""Release step: palette-reduce (256 colours, no dither) the large block/entity PNGs so the
release zip stays under GitHub's 100 MiB limit. Run after the make_*.py generators, before
`./gradlew build`. Only files over 150 KB that are not already palette images are touched."""
import glob, os, sys
from PIL import Image
root = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/backrooms/textures')
saved = n = 0
for f in glob.glob(os.path.join(root, '**/*.png'), recursive=True):
    o = os.path.getsize(f)
    if o < 150000: continue
    im = Image.open(f)
    if im.mode not in ('RGB', 'RGBA'): continue
    m = Image.Quantize.FASTOCTREE if im.mode == 'RGBA' else Image.Quantize.MEDIANCUT
    im.quantize(256, method=m, dither=Image.Dither.NONE).save(f, 'PNG', optimize=True)
    saved += o - os.path.getsize(f); n += 1
print(f'{n} files, {saved} bytes saved')
