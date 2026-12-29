#!/usr/bin/env python3
"""Flashcards: the card fills the free height; bigger text, centered both ways."""
import sys
from pathlib import Path

FILE = Path("app/src/main/assets/notes/flashcards.html")
MARK = "/* tall card 2026-12-29 */"
src = FILE.read_text(encoding="utf-8")
if MARK in src:
    print("already patched"); sys.exit(0)
if src.count("</style>") != 1:
    print(f"ERROR: </style> found {src.count('</style>')} times"); sys.exit(1)

# added last, so it wins over the earlier height rules (including the short-screen one)
CSS = """  /* tall card 2026-12-29 */
  .slot { height: calc(100vh - 250px); height: calc(100dvh - 250px); min-height: 320px; max-height: 680px; margin-bottom: 26px; }
  .mid { width: 100%; margin: auto 0; padding: 8px 0; }
  #root .fc-text, #root .fc-text.s1 { font-size: 25px; line-height: 37px; }
  #root .fc-text.s2 { font-size: 22px; line-height: 33px; }
  #root .fc-text.s3 { font-size: 19px; line-height: 29px; }
"""
FILE.write_text(src.replace("</style>", CSS + "</style>"), encoding="utf-8")
print("patched")
