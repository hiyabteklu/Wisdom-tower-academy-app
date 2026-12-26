#!/usr/bin/env python3
"""Moves the 3D model credit off the Lab Games screen into a Credits dialog (game screen link + Settings)."""
import sys
from pathlib import Path

UI = Path("app/src/main/java/com/wisdomtower/academy/ui")
GAMES = UI / "labgames/LabGamesScreen.kt"
SETTINGS = UI / "settings/SettingsScreen.kt"
CREDITS = UI / "settings/Credits.kt"

KOTLIN = r'''package com.wisdomtower.academy.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.ui.theme.WisdomCyan

private const val MODEL_URL = "https://sketchfab.com/3d-models/cc0-set-of-electronic-components-f4cb777b4ea3490587008e24b61bcf75"
private const val LICENSE_URL = "https://creativecommons.org/licenses/by/4.0/"

/** A small "Credits" link that opens the list of third-party work used in the app. */
@Composable
fun CreditsLink(modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    val uri = LocalUriHandler.current
    Text("\u24D8 Credits", color = WisdomCyan, fontSize = 13.sp, modifier = modifier.clickable { open = true }.padding(vertical = 8.dp))
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            containerColor = Color(0xFF14191F),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFCBD5E1),
            title = { Text("Credits") },
            text = {
                Column {
                    Text("\"[CC0] Set of Electronic Components\" by literallylara, via Sketchfab. Licensed under CC BY 4.0. Modified: split into separate parts, recentred, textures resized.", fontSize = 13.sp)
                    TextButton(onClick = { runCatching { uri.openUri(MODEL_URL) } }) { Text("View the model", color = WisdomCyan) }
                    TextButton(onClick = { runCatching { uri.openUri(LICENSE_URL) } }) { Text("View the CC BY 4.0 license", color = WisdomCyan) }
                }
            },
            confirmButton = { TextButton(onClick = { open = false }) { Text("Close", color = WisdomCyan) } }
        )
    }
}
'''

OLD_READ = '''    val credit = remember {
        runCatching {
            context.assets.open("$PARTS_PATH/CREDITS.txt").bufferedReader().use { it.readText().trim() }
        }.getOrDefault("")
    }
'''
OLD_TEXT = "                Text(credit, color = LabColors.secondary, fontSize = 10.sp)\n"
NEW_TEXT = "                com.wisdomtower.academy.ui.settings.CreditsLink()\n"
ANCHOR = '            item(key = "settings_bottom_spacer") {\n'
ITEM = '            item(key = "section_credits") {\n                CreditsLink()\n            }\n\n'

games = GAMES.read_text(encoding="utf-8")
settings = SETTINGS.read_text(encoding="utf-8")
if CREDITS.exists():
    print("already patched"); sys.exit(0)
for name, text, anchor in (("read", games, OLD_READ), ("text", games, OLD_TEXT), ("settings", settings, ANCHOR)):
    if text.count(anchor) != 1:
        print(f"ERROR: {name} anchor found {text.count(anchor)} times"); sys.exit(1)

GAMES.write_text(games.replace(OLD_READ, "").replace(OLD_TEXT, NEW_TEXT), encoding="utf-8")
SETTINGS.write_text(settings.replace(ANCHOR, ITEM + ANCHOR), encoding="utf-8")
CREDITS.write_text(KOTLIN, encoding="utf-8")
print("patched")
