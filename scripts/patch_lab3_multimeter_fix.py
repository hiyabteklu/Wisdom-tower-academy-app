#!/usr/bin/env python3
"""Runs patch_lab3_multimeter.py with the pinVoltage call corrected."""
from pathlib import Path

src = Path("scripts/patch_lab3_multimeter.py").read_text(encoding="utf-8")
assert src.count("controller.pinVoltage") == 2, "original script has changed"
exec(compile(src.replace("controller.pinVoltage", "controller.core.pinVoltage"), "patch", "exec"))
