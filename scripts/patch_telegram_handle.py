#!/usr/bin/env python3
"""Telegram handle: @wisdom_tower2 -> @wisdom_tower_academy (Contact card and legal pages)."""
from pathlib import Path

DRAWER = Path("app/src/main/java/com/wisdomtower/academy/ui/drawer")
for name in ("DrawerScreens.kt", "LegalContent.kt"):
    path = DRAWER / name
    text = path.read_text(encoding="utf-8")
    path.write_text(text.replace("wisdom_tower2", "wisdom_tower_academy"), encoding="utf-8")
    print(name, text.count("wisdom_tower2"), "replaced")
