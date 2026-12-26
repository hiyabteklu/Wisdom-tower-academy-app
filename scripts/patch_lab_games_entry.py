#!/usr/bin/env python3
"""Lab Games G1: add the Games button to LabHost."""
import sys
from pathlib import Path

FILE = Path("app/src/main/java/com/wisdomtower/academy/ui/lab/LabHost.kt")
MARK = "ui.labgames.LabGamesScreen"
STATE_ANCHOR = "    var purchaseScope by remember { mutableStateOf<String?>(null) }\n"
STATE_ADD = "    var showGames by rememberSaveable { mutableStateOf(false) }\n"
UI_ANCHOR = '        val drawerOpen = page == "home" || page == "doc"\n'
UI_ADD = '''        if (!isBenchScope && !showGames) {
            androidx.compose.material3.FilledTonalButton(
                onClick = {
                    vm.pause()
                    showGames = true
                },
                modifier = Modifier.align(Alignment.CenterEnd)
            ) { Text("Games") }
        }
        if (showGames) {
            com.wisdomtower.academy.ui.labgames.LabGamesScreen(onBack = { showGames = false })
        }

'''

src = FILE.read_text(encoding="utf-8")
if MARK in src:
    print("already patched"); sys.exit(0)
for anchor in (STATE_ANCHOR, UI_ANCHOR):
    if src.count(anchor) != 1:
        print(f"ERROR: anchor found {src.count(anchor)} times: {anchor!r}"); sys.exit(1)
src = src.replace(STATE_ANCHOR, STATE_ANCHOR + STATE_ADD)
src = src.replace(UI_ANCHOR, UI_ADD + UI_ANCHOR)
FILE.write_text(src, encoding="utf-8")
print("patched")
