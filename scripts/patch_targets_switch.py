#!/usr/bin/env python3
"""Targets: show the new daily board (NativeTargetsBoard.kt) instead of the old list."""
import sys
from pathlib import Path

FILE = Path("app/src/main/java/com/wisdomtower/academy/ui/study/NativeTargetsScreen.kt")
ANCHOR = "fun NativeTargetsScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {\n"
ADD = "    TargetsBoard(onBack, modifier)\n    return\n"

src = FILE.read_text(encoding="utf-8")
if "TargetsBoard(onBack, modifier)" in src:
    print("already patched"); sys.exit(0)
if src.count(ANCHOR) != 1:
    print(f"ERROR: anchor found {src.count(ANCHOR)} times"); sys.exit(1)
FILE.write_text(src.replace(ANCHOR, ANCHOR + ADD), encoding="utf-8")
print("patched")
