#!/usr/bin/env python3
"""Converts all .woff2 QCF V1 page fonts in a directory to .ttf for Android Typeface."""
import os
import sys
from fontTools.ttLib import TTFont


def convert_dir(folder: str) -> None:
    if not os.path.isdir(folder):
        print(f"Directory not found: {folder}")
        sys.exit(1)
    files = sorted(f for f in os.listdir(folder) if f.lower().endswith(".woff2"))
    ok = 0
    failed = 0
    for name in files:
        src = os.path.join(folder, name)
        dst = os.path.join(folder, name[:-6] + ".ttf")
        try:
            font = TTFont(src)
            font.flavor = None  # Strip woff2 flavor -> raw TTF/OTF
            font.save(dst)
            font.close()
            ok += 1
        except Exception as exc:
            print(f"FAILED {name}: {exc}")
            failed += 1
    print(f"Converted {ok} fonts to TTF ({failed} failed).")
    if failed > 0:
        sys.exit(2)


if __name__ == "__main__":
    target = sys.argv[1] if len(sys.argv) > 1 else "app/src/main/assets/fonts/qcf-v1"
    convert_dir(target)
