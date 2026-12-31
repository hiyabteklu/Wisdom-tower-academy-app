#!/usr/bin/env python3
"""Register the 300 kHz phase-shift oscillator in the worked-example catalog."""
import sys
from pathlib import Path

FILE = Path("app/src/main/java/com/wisdomtower/academy/ui/lab/LabExperiments.kt")
ANCHOR = "    ).plus(LabExperimentsExtra.all).map(LabExperimentsAc::apply)\n"
MARK = "    ).plus(LabExperimentsExtra.all).plus(LabExperimentsOscillator.all).map(LabExperimentsAc::apply)\n"
ADD = "    ).plus(LabExperimentsExtra.all).plus(LabExperimentsOscillator.all).map(LabExperimentsAc::apply)\n"

src = FILE.read_text(encoding="utf-8")
if MARK in src:
    print("already patched")
    sys.exit(0)
if src.count(ANCHOR) != 1:
    print(f"ERROR: anchor found {src.count(ANCHOR)} times")
    sys.exit(1)
FILE.write_text(src.replace(ANCHOR, ADD), encoding="utf-8")
print("registered 300 kHz phase-shift oscillator")
