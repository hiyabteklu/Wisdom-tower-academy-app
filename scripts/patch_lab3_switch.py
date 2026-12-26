#!/usr/bin/env python3
"""Point LabHost at the Lab3 switch (ui/lab3/Lab3Switch.kt)."""
import sys
from pathlib import Path

FILE = Path("app/src/main/java/com/wisdomtower/academy/ui/lab/LabHost.kt")
ANCHOR = "com.wisdomtower.academy.ui.lab2.Lab2Screen("
NEW = "com.wisdomtower.academy.ui.lab3.LabScreenSwitch("

src = FILE.read_text(encoding="utf-8")
if NEW in src:
    print("already patched"); sys.exit(0)
if src.count(ANCHOR) != 1:
    print(f"ERROR: anchor found {src.count(ANCHOR)} times"); sys.exit(1)
FILE.write_text(src.replace(ANCHOR, NEW), encoding="utf-8")
print("patched")
