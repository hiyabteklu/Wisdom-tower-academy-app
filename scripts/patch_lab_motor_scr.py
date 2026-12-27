#!/usr/bin/env python3
"""Follow-up lab fixes: DC motor back-EMF sign and SCR holding level. Run after patch_lab_parts_fix.py."""
from pathlib import Path
import sys

BASE = "app/src/main/java/com/wisdomtower/academy/data/lab/sim/devices/"
edits = [
    (BASE + "AnalogExtraDevices.kt",
     "mna.stampCurrent(nPos, nNeg, omega * ke * g)",
     "mna.stampCurrent(nNeg, nPos, omega * ke * g)"),
    (BASE + "NonlinearDevices.kt",
     "else if (latched && va <= vk + 0.05) latched = false",
     "else if (latched && va <= vk + 0.0025) latched = false"),
]

patched = []
for path, old, new in edits:
    text = Path(path).read_text(encoding="utf-8")
    if text.count(new) == 1:
        print("already applied:", path)
        continue
    if text.count(old) != 1:
        sys.exit(f"STOP: expected 1 match in {path}: {old!r}")
    patched.append((path, text.replace(old, new)))

for path, text in patched:
    Path(path).write_text(text, encoding="utf-8")
    print("patched", path)
