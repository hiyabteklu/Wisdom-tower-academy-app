#!/usr/bin/env python3
"""Lecture loader: stop it from flashing and stacking on quick jumps.

- The spinner now appears only after 1500 ms of real waiting (was 250 ms).
- Every new jump or skip hides it at once and restarts that wait, so several quick jumps never show it.
One file, two anchors. Each must match exactly once, else nothing changes. Re-run safe.
"""
import sys
from pathlib import Path

JS = Path("app/src/main/assets/notes/lecture.js")
MARK = "LOADER_DELAY"

js = JS.read_text(encoding="utf-8")
if MARK in js:
    print("already patched")
    sys.exit(0)

OLD1 = '  loadTimer = setTimeout(function () { loader.classList.add("on"); }, 250);'
NEW1 = '  /* LOADER_DELAY: only a real wait shows the spinner */\n  loader.classList.remove("on");\n  loadTimer = setTimeout(function () { loader.classList.add("on"); }, 1500);'

OLD2 = '    busy(true);\n    capTimer = setTimeout('
NEW2 = '    busy(false);\n    busy(true);\n    capTimer = setTimeout('

for name, old in (("busy", OLD1), ("play", OLD2)):
    if js.count(old) != 1:
        print(f"ERROR: anchor '{name}' found {js.count(old)} times")
        sys.exit(1)

js = js.replace(OLD1, NEW1).replace(OLD2, NEW2)
JS.write_text(js, encoding="utf-8")
print("patched")
