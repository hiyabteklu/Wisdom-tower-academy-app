#!/usr/bin/env python3
"""No button may be cut off: fix payment dialog insets, make game result/pause screens scroll."""
import sys
from pathlib import Path

J = "app/src/main/java/com/wisdomtower/academy/ui/"
L = "androidx.compose.foundation."
SCROLL = [L + "rememberScrollState", L + "verticalScroll"]
RESULT = [("Modifier.fillMaxSize().padding(24.dp),",
           "Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),")]
RULE = """
## HARD RULE: NO BUTTON MAY EVER BE CUT OFF
- Every screen must work on a 320x560 dp phone with large text.
- Pin the main button below a `Modifier.weight(1f).verticalScroll(...)` body, or make the whole screen scroll.
- Inside a full-screen `Dialog`, never trust its insets: read `WindowInsets.systemBars` OUTSIDE the dialog (see PaidPurchaseScreen.kt).
"""

EDITS = {
    J + "study/PaidPurchaseScreen.kt": (
        [L + "layout." + n for n in ("WindowInsets", "systemBars", "ime", "asPaddingValues")],
        [("    Dialog(\n        onDismissRequest = onClose,",
          "    // read outside the dialog: inside it the insets can be wrong and cut off the bottom button\n"
          "    val bars = WindowInsets.systemBars.asPaddingValues()\n"
          "    val top = maxOf(bars.calculateTopPadding(), 28.dp)\n"
          "    val bottom = maxOf(bars.calculateBottomPadding(), 24.dp)\n\n"
          "    Dialog(\n        onDismissRequest = onClose,"),
         ("        SideEffect {\n            (view.parent as? DialogWindowProvider)?.window?.setLayout(\n"
          "                WindowManager.LayoutParams.MATCH_PARENT,\n"
          "                WindowManager.LayoutParams.MATCH_PARENT\n            )\n        }\n",
          "        SideEffect {\n            (view.parent as? DialogWindowProvider)?.window?.let { w ->\n"
          "                w.setLayout(\n"
          "                    WindowManager.LayoutParams.MATCH_PARENT,\n"
          "                    WindowManager.LayoutParams.MATCH_PARENT\n                )\n"
          "                w.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)\n"
          "            }\n        }\n        val keyboard = WindowInsets.ime.asPaddingValues().calculateBottomPadding()\n"),
         ("BoxWithConstraints(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {",
          "BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(top = top, bottom = maxOf(bottom, keyboard))) {")]),
    J + "games/match/MatchResult.kt": (SCROLL, RESULT),
    J + "games/defense/DefenseResult.kt": (SCROLL, RESULT),
    J + "games/common/GamePauseOverlay.kt": (SCROLL, [(
        "                .padding(24.dp),\n",
        "                .verticalScroll(rememberScrollState())\n                .padding(24.dp),\n")]),
}

out = {}
for name, (imports, edits) in EDITS.items():
    src = Path(name).read_text(encoding="utf-8")
    if all(new in src for _, new in edits):
        continue
    for old, new in edits:
        if src.count(old) != 1:
            sys.exit(f"ERROR {name}: anchor found {src.count(old)} times: {old[:50]!r}")
        src = src.replace(old, new)
    add = "".join(f"import {i}\n" for i in imports if f"import {i}\n" not in src)
    src = src.replace("\nimport ", "\n" + add + "import ", 1)
    out[name] = src

agents = Path("AGENTS.md").read_text(encoding="utf-8")
if "NO BUTTON MAY EVER" not in agents:
    out["AGENTS.md"] = agents.replace("\n- Wisdom Tower Academy:", RULE + "\n- Wisdom Tower Academy:", 1)

for name, src in out.items():
    Path(name).write_text(src, encoding="utf-8")
print("patched:", list(out) or "nothing (already applied)")
