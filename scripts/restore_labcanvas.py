#!/usr/bin/env python3
"""Restore LabCanvas.kt from the last good commit (f1903379) and make a
single tap toggle switches. Run from the repo root:

    git pull
    python3 scripts/restore_labcanvas.py
    git add -A && git commit -m "Restore LabCanvas.kt, single-tap switch" && git push
"""
import subprocess
import sys

GOOD = "f1903379e38545f5a7c617289a6f0946b4f74eef"
PATH = "app/src/main/java/com/wisdomtower/academy/ui/lab/LabCanvas.kt"

src = subprocess.run(
    ["git", "show", f"{GOOD}:{PATH}"], capture_output=True, text=True
)
if src.returncode != 0 or len(src.stdout) < 1000:
    sys.exit("Could not read the good version. Run 'git fetch --all' and retry.")
text = src.stdout

old = """                                    if (isDoubleTap && isSwitch) {
                                        performWisdomHaptic(view, WisdomHaptic.Confirm)
                                        onTogglePart(target.partId)
                                    } else {
                                        onSelectPart(target.partId)
                                    }"""
new = """                                    if (isSwitch) {
                                        performWisdomHaptic(view, WisdomHaptic.Confirm)
                                        onTogglePart(target.partId)
                                    } else {
                                        onSelectPart(target.partId)
                                    }"""
if old not in text:
    sys.exit("Tap block not found in the good version. File restored without the fix.")
text = text.replace(old, new)

with open(PATH, "w", encoding="utf-8") as f:
    f.write(text)
print("LabCanvas.kt restored and single-tap switch fix applied.")
