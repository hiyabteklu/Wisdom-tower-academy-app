#!/usr/bin/env python3
"""Runs patch_bread_studio.py with the symbol fix for the circuit list. Run this one."""
from pathlib import Path

code = Path("scripts/patch_bread_studio.py").read_text(encoding="utf-8")
old = '""".trimIndent()\n'
new = r'""".trimIndent().replace("\\u2212", "\u2212").replace("\\u03a9", "\u03a9").replace("\\u00b5", "\u00b5")' + "\n"
if code.count(old) != 1:
    raise SystemExit("STOP: studio patch has changed")
exec(compile(code.replace(old, new), "patch_bread_studio.py", "exec"))
