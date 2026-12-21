#!/usr/bin/env python3
"""Convert bundled WOFF2 Quran page fonts into Android-loadable TrueType files."""
from pathlib import Path
from fontTools.ttLib import TTFont

source = Path("native-android/app/src/main/assets/legacy/fonts/qcf-v1")
target = Path("native-android/app/src/main/assets/legacy/fonts/qcf-v1-android")
target.mkdir(parents=True, exist_ok=True)

for page in range(1, 605):
    src = source / f"p{page}.woff2"
    if not src.is_file() or src.stat().st_size == 0:
        raise SystemExit(f"Missing page font: {src}")
    out = target / f"p{page}.ttf"
    font = TTFont(src)
    font.flavor = None
    font.save(out)
    if not out.is_file() or out.stat().st_size == 0:
        raise SystemExit(f"Font conversion failed: {out}")

print(f"Converted 604 Quran page fonts to {target}")
