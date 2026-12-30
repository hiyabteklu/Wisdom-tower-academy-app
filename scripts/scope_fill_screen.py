#!/usr/bin/env python3
"""Scope: a fast signal must fill the whole screen, not shrink to a sliver.

Cause: the simulation step shrinks with the source period (period/200). At 100 kHz and
above, one screen then needs far more samples than the 8192 each channel can keep, so
the history is shorter than the screen and the trace sits in a thin block at the edge.

Fix: never use a step smaller than time/div / 700, so one full screen is always about
7000 samples and fits the buffer. Drawing already uses min/max per pixel column, so a
fast signal shows as a full, dense trace across the screen.

Run through the patch Action. The anchor must match exactly once. Safe to run twice.
"""
import sys
from pathlib import Path

FILE = Path("app/src/main/java/com/wisdomtower/academy/data/lab/scope/LabScopeEngine.kt")
MARK = "keepWindow"
ANCHOR = "            return minOf(fromScope, fromSource).coerceIn(1e-9, 0.01)\n"
REPL = (
    "            // Keep one whole screen inside the ring buffer so a fast source never shrinks the\n"
    "            // history to a sliver. Per-column min/max still draws every cycle.\n"
    "            val keepWindow = timeDivSec / 700.0\n"
    "            return maxOf(minOf(fromScope, fromSource), keepWindow).coerceIn(1e-9, 0.01)\n"
)

if __name__ == "__main__":
    if not FILE.exists():
        print(f"ERROR: {FILE} not found")
        sys.exit(1)
    src = FILE.read_text(encoding="utf-8")
    if MARK in src:
        print("already patched")
        sys.exit(0)
    n = src.count(ANCHOR)
    if n != 1:
        print(f"ERROR: anchor found {n} times")
        sys.exit(1)
    FILE.write_text(src.replace(ANCHOR, REPL), encoding="utf-8")
    print("patched: LabScopeEngine.kt")
