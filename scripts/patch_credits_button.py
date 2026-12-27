#!/usr/bin/env python3
"""Moves the 3D model credit off the Games screen: a small "!" button opens Terms of Service,
where the credit is listed in the summary card. Run from the repo root."""
from pathlib import Path
import sys

J = "app/src/main/java/com/wisdomtower/academy/ui/"
GAMES = J + "labgames/LabGamesScreen.kt"
LEGAL = J + "drawer/LegalContent.kt"

files = {p: Path(p).read_text(encoding="utf-8") for p in (GAMES, LEGAL)}

if "showCredits" in files[GAMES]:
    print("already patched")
    sys.exit(0)


def replace(path, old, new):
    count = files[path].count(old)
    if count != 1:
        sys.exit(f"STOP: expected 1 match, found {count} in {path}: {old[:60]!r}")
    files[path] = files[path].replace(old, new)


replace(LEGAL,
        '"Your account is yours alone. Do not share your sign-in details."\n',
        '"Your account is yours alone. Do not share your sign-in details.",\n'
        '        "3D component models:" to "\\"[CC0] Set of Electronic Components\\" by literallylara (Sketchfab), '
        'licensed CC Attribution. Modified: split into separate parts, recentred, textures resized."\n')

replace(GAMES, "import com.wisdomtower.academy.ui.bread3d.BreadView\n",
        "import com.wisdomtower.academy.ui.bread3d.BreadView\n"
        "import com.wisdomtower.academy.ui.drawer.TermsScreen\n"
        "import androidx.compose.foundation.border\n"
        "import androidx.compose.foundation.shape.CircleShape\n")

replace(GAMES,
        '    val credit = remember {\n'
        '        runCatching {\n'
        '            context.assets.open("$PARTS_PATH/CREDITS.txt").bufferedReader().use { it.readText().trim() }\n'
        '        }.getOrDefault("")\n'
        '    }\n',
        '    var showCredits by remember { mutableStateOf(false) }\n')

replace(GAMES, "    BackHandler(onBack = onBack)\n",
        "    if (showCredits) {\n"
        "        BackHandler { showCredits = false }\n"
        "        TermsScreen(\n"
        "            onBack = { showCredits = false },\n"
        "            modifier = Modifier.statusBarsPadding().navigationBarsPadding()\n"
        "        )\n"
        "        return\n"
        "    }\n\n"
        "    BackHandler(onBack = onBack)\n")

replace(GAMES, 'fontWeight = FontWeight.Bold, fontSize = 18.sp)\n',
        'fontWeight = FontWeight.Bold, fontSize = 18.sp)\n'
        '                Spacer(Modifier.weight(1f))\n'
        '                IconButton(onClick = { showCredits = true }) {\n'
        '                    Box(\n'
        '                        Modifier.size(26.dp).border(1.dp, LabColors.secondary, CircleShape),\n'
        '                        contentAlignment = Alignment.Center\n'
        '                    ) {\n'
        '                        Text("!", color = LabColors.secondary, fontWeight = FontWeight.Bold, fontSize = 14.sp)\n'
        '                    }\n'
        '                }\n')

replace(GAMES, "                if (mode != 3) Text(credit, color = LabColors.secondary, fontSize = 10.sp)\n", "")

for path, text in files.items():
    Path(path).write_text(text, encoding="utf-8")
    print("patched", path)
