#!/usr/bin/env python3
"""Lab Games: board and fitting patch first, then the top part names become a looping strip of models."""
from pathlib import Path
import runpy
import sys

HERE = Path(__file__).resolve().parent
try:
    runpy.run_path(str(HERE / "patch_lab_blender_board.py"), run_name="__main__")
except SystemExit as stop:
    if stop.code not in (None, 0):
        raise

SCREEN = HERE.parent / "app/src/main/java/com/wisdomtower/academy/ui/labgames/LabGamesScreen.kt"
screen = SCREEN.read_text(encoding="utf-8")

if "PartStrip(" in screen:
    print("strip already patched")
    sys.exit(0)


def sub(text, old, new):
    if text.count(old) != 1:
        sys.exit(f"STOP, strip not written. Expected 1 match: {old[:70]!r}")
    return text.replace(old, new)


screen = sub(screen,
    "Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 6.dp),",
    "Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),")
screen = sub(screen,
    'KITS.forEach { kit -> Chip("+ " + kit.label) { add(board, kit)?.let(onBoard) } }',
    '''PartStrip(
                files = KITS.map { kit ->
                    if (kit.type == "spst_switch") "switch"
                    else fileFor(PlacedPart("icon", kit.type, kit.columns.map { Hole.Main('a', 1 + it) }, kit.params))
                },
                names = KITS.map { it.label },
                library = library,
                onPick = { add(board, KITS[it])?.let(onBoard) },
                modifier = Modifier.weight(1f)
            )''')
SCREEN.write_text(screen, encoding="utf-8")
print("patched: part strip")
