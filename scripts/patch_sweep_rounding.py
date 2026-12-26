#!/usr/bin/env python3
"""Fixes SweepRecorderTest: floating-point noise moved samples between columns from sweep to sweep."""
import sys
from pathlib import Path

FILE = Path("app/src/main/java/com/wisdomtower/academy/data/lab/scope/SweepRecorder.kt")
EDITS = [
    ("                if (elapsed >= screenSec) {\n",
     "                if (elapsed >= screenSec * (1.0 - 1e-9)) {\n"),
    ("        val col = floor(frac * COLUMNS).toInt().coerceIn(0, COLUMNS - 1)\n",
     "        val col = floor(frac * COLUMNS + 1e-6).toInt().coerceIn(0, COLUMNS - 1)\n"),
]

src = FILE.read_text(encoding="utf-8")
if all(new in src for _, new in EDITS):
    print("already patched"); sys.exit(0)
for old, _ in EDITS:
    if src.count(old) != 1:
        print(f"ERROR: anchor found {src.count(old)} times: {old!r}"); sys.exit(1)
for old, new in EDITS:
    src = src.replace(old, new)
FILE.write_text(src, encoding="utf-8")
print("patched")
