#!/usr/bin/env python3
"""A "voice finished" call held back by the thinking and breathing pauses must be dropped
if the lecture has moved on, or it reopens the old quiz and its countdown."""
import sys
from pathlib import Path

FILE = Path("app/src/main/assets/notes/lecture.js")
OLD = "if (id !== mine || !playing) return;"
NEW = 'if (id !== mine || mine !== "w" + token || !playing) return;'

src = FILE.read_text(encoding="utf-8")
if NEW in src:
    print("already patched")
    sys.exit(0)
if src.count(OLD) != 1:
    print(f"ERROR: anchor found {src.count(OLD)} times")
    sys.exit(1)
FILE.write_text(src.replace(OLD, NEW), encoding="utf-8")
print("patched")
