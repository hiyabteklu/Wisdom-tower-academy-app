#!/usr/bin/env python3
"""Add Simulate as the first lab dock button, active while the board is showing."""
import sys
from pathlib import Path

FILE = Path("app/src/main/java/com/wisdomtower/academy/ui/lab3/Lab3Dock.kt")
MARK = '"Simulate" to'

EDITS = [
    ("import androidx.compose.material.icons.filled.Memory\n",
     "import androidx.compose.material.icons.filled.Memory\nimport androidx.compose.material.icons.filled.PlayArrow\n"),
    ("private val Tabs = listOf(\n",
     'private val Tabs = listOf(\n    "Simulate" to Icons.Default.PlayArrow,\n'),
    ("val on = selected == i\n",
     "val on = i == (selected?.plus(1) ?: 0)\n"),
    (".clickable { onSelect(i) },\n",
     ".clickable { if (i > 0) onSelect(i - 1) else selected?.let(onSelect) },\n"),
]

src = FILE.read_text(encoding="utf-8")
if MARK in src:
    print("already patched"); sys.exit(0)
for old, _ in EDITS:
    if src.count(old) != 1:
        print(f"ERROR: {old!r} found {src.count(old)} times"); sys.exit(1)
for old, new in EDITS:
    src = src.replace(old, new)
FILE.write_text(src, encoding="utf-8")
print("patched")
