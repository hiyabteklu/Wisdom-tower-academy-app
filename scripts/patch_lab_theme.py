#!/usr/bin/env python3
"""Lab tab: Wisdom Tower header, app backdrop and accent. Writes nothing unless every edit matches."""
from pathlib import Path

ROOT = Path("app/src/main/java/com/wisdomtower/academy")
files = {}


def edit(path, old, new):
    p = ROOT / path
    text = files.get(p) or p.read_text()
    n = text.count(old)
    if n != 1:
        raise SystemExit(f"{path}: expected 1 match, found {n}: {old[:70]!r}")
    files[p] = text.replace(old, new)


# 1. Keep the app header on the Lab tab (hidden only for the full-screen bench scope).
M = "MainActivity.kt"
edit(M, "                if (selectedIndex != 2) {\n                Column(",
        "                if (!(selectedIndex == 2 && com.wisdomtower.academy.ui.lab.LabChrome.fullScreen)) {\n                Column(")
edit(M, "targetState = activeStudyUrl != null,\n                                animationSpec",
        "targetState = activeStudyUrl != null && selectedIndex != 2,\n                                animationSpec")
edit(M, "                        if (activeStudyUrl != null) {\n                            IconButton(",
        "                        if (activeStudyUrl != null && selectedIndex != 2) {\n                            IconButton(")

# 2. LabHost: full-screen flag, and drop the floating Games button (the landing has a Games card).
H = "ui/lab/LabHost.kt"
edit(H, "/**\n * The Virtual Lab as one screen",
        "/** True while the Lab needs the whole screen, so the app header hides. */\n"
        "object LabChrome {\n    var fullScreen by mutableStateOf(false)\n}\n\n"
        "/**\n * The Virtual Lab as one screen")
edit(H, "    LaunchedEffect(isBenchScope) {\n",
        "    LaunchedEffect(isBenchScope) {\n        LabChrome.fullScreen = isBenchScope\n")
edit(H, "        onDispose {\n            vm.pause()\n",
        "        onDispose {\n            LabChrome.fullScreen = false\n            vm.pause()\n")
edit(H, "    var showGames by rememberSaveable { mutableStateOf(false) }\n", "")
p = ROOT / H
text = files[p]
start = text.index("        if (!isBenchScope && !showGames) {")
end = text.index("        val drawerOpen =")
files[p] = text[:start] + text[end:]

# 3. Workspace: no circuit-name bar or running time; its buttons float on the board.
S = "ui/lab3/Lab3Screen.kt"
p = ROOT / S
text = p.read_text()
start = text.index("            Lab3TopBar(\n")
end = text.index("            Box(Modifier.fillMaxWidth().weight(1f).clipToBounds()) {")
files[p] = text[:start] + text[end:]
edit(S, "                sim.snapshot.error?.let",
        "                Box(Modifier.align(Alignment.TopStart).padding(8.dp)) {\n"
        "                    Lab3RoundButton(Icons.AutoMirrored.Filled.ArrowBack, \"Exit lab\") {\n"
        "                        controller.pause()\n"
        "                        onExit()\n"
        "                    }\n"
        "                }\n"
        "                Row(\n"
        "                    Modifier.align(Alignment.TopEnd).padding(8.dp),\n"
        "                    horizontalArrangement = Arrangement.spacedBy(8.dp),\n"
        "                    verticalAlignment = Alignment.CenterVertically\n"
        "                ) {\n"
        "                    if (!sim.scopeState.visible) {\n"
        "                        FilledTonalButton(onClick = { controller.mutateScope { setScopeVisible(true) } }) {\n"
        "                            Text(\"Scope\")\n"
        "                        }\n"
        "                    }\n"
        "                    if (canUndo) {\n"
        "                        Lab3RoundButton(Icons.AutoMirrored.Filled.Undo, \"Undo\") { editor.undo() }\n"
        "                    }\n"
        "                    Lab3RoundButton(Icons.Default.MoreVert, \"Menu\") { showMenu = true }\n"
        "                }\n"
        "                sim.snapshot.error?.let")
edit(S, "import androidx.activity.compose.BackHandler\n",
        "import androidx.activity.compose.BackHandler\n"
        "import androidx.compose.foundation.layout.Arrangement\n"
        "import androidx.compose.foundation.layout.Row\n"
        "import androidx.compose.foundation.layout.padding\n"
        "import androidx.compose.material.icons.Icons\n"
        "import androidx.compose.material.icons.automirrored.filled.ArrowBack\n"
        "import androidx.compose.material.icons.automirrored.filled.Undo\n"
        "import androidx.compose.material.icons.filled.MoreVert\n"
        "import androidx.compose.material3.FilledTonalButton\n"
        "import androidx.compose.material3.Text\n")

# 4. Board: let the app backdrop show through.
edit("ui/lab3/Lab3BoardDraw.kt", "    drawRect(Lab2Colors.boardBase)\n", "")

# 5. Lab accent: the app's cyan instead of gold.
C = "ui/lab2/Lab2Models.kt"
edit(C, "        get() = if (AppThemeMode.isDark) Color(0xFFFCD34D) else Color(0xFFB45309)\n",
        "        get() = WisdomCyan\n")
edit(C, "        get() = if (AppThemeMode.isDark) Color(0xFF0B1B33) else Color(0xFFFFFFFF)\n\n    val blue",
        "        get() = WisdomDarkOnCyan\n\n    val blue")
edit(C, "import com.wisdomtower.academy.ui.theme.WisdomAccentSky\n",
        "import com.wisdomtower.academy.ui.theme.WisdomAccentSky\n"
        "import com.wisdomtower.academy.ui.theme.WisdomCyan\n"
        "import com.wisdomtower.academy.ui.theme.WisdomDarkOnCyan\n")

# 6. Landing cards: app border, and no gap left for the hidden bottom bar.
L = "ui/labgames/LabLanding.kt"
edit(L, "top = 12.dp, bottom = 96.dp)", "top = 12.dp, bottom = 16.dp)")
edit(L, ".background(SCREEN).padding(12.dp)",
        ".background(SCREEN)\n        .border(1.dp, WisdomGlassBorder, RoundedCornerShape(24.dp)).padding(12.dp)")
edit(L, "import androidx.compose.foundation.background\n",
        "import androidx.compose.foundation.background\nimport androidx.compose.foundation.border\n")
edit(L, "import com.wisdomtower.academy.ui.theme.OutfitFontFamily\n",
        "import com.wisdomtower.academy.ui.theme.OutfitFontFamily\nimport com.wisdomtower.academy.ui.theme.WisdomGlassBorder\n")

for path, text in files.items():
    path.write_text(text)
    print("patched", path)
