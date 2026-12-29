#!/usr/bin/env python3
"""Timetable: 38 dp -> 72 dp per hour, so block height reads as time."""
import sys
from pathlib import Path

FILE = Path("app/src/main/java/com/wisdomtower/academy/ui/study/NativePlannerScreen.kt")
OLD = "private val HOUR_HEIGHT = 38.dp\n"
NEW = "private val HOUR_HEIGHT = 72.dp\n"

src = FILE.read_text(encoding="utf-8")
if NEW in src:
    print("already patched"); sys.exit(0)
if src.count(OLD) != 1:
    print(f"ERROR: anchor found {src.count(OLD)} times"); sys.exit(1)
src = src.replace(OLD, NEW).replace("(38 dp per hour,", "(72 dp per hour,")
FILE.write_text(src, encoding="utf-8")
print("patched")
