#!/usr/bin/env python3
"""Run today's three patches in one workflow run. Each one is safe to run twice."""
import subprocess
import sys

for name in ("patch_extras_store.py", "patch_telegram_handle.py", "patch_drill_flicker.py"):
    print("==", name, flush=True)
    subprocess.run([sys.executable, f"scripts/{name}"], check=True)
