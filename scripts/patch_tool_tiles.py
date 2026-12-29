#!/usr/bin/env python3
"""Learning > Study Tools: near-square tiles, bigger icons, more spacing; AI Tutor tile loses the sparkle icon."""
import sys
from pathlib import Path

FILE = Path("app/src/main/java/com/wisdomtower/academy/ui/learning/LearningScreen.kt")
src = FILE.read_text(encoding="utf-8")
if ".aspectRatio(0.95f)" in src:
    print("already patched"); sys.exit(0)

# (old, new, how many times old must appear)
EDITS = [
    (".aspectRatio(metrics.toolTileAspectRatio)", ".aspectRatio(0.95f)", 1),
    (".padding(horizontal = 10.dp, vertical = 10.dp),", ".padding(horizontal = 14.dp, vertical = 16.dp),", 1),
    ("modifier = Modifier.padding(start = 2.dp)", "modifier = Modifier.padding(start = 2.dp, bottom = 4.dp)", 1),
    ("Arrangement.spacedBy(metrics.toolGap)", "Arrangement.spacedBy(10.dp)", 3),
    ("(maxWidth * 0.28f).coerceIn(22.dp, 34.dp)", "(maxWidth * 0.48f).coerceIn(32.dp, 42.dp)", 1),
    ("coerceIn(13.dp, 19.dp)", "coerceIn(18.dp, 23.dp)", 1),
    ("Spacer(modifier = Modifier.height(4.dp))", "Spacer(modifier = Modifier.height(7.dp))", 1),
    ("mutableStateOf(11f)", "mutableStateOf(12f)", 1),
    ("import androidx.compose.material.icons.filled.AutoAwesome\n", "import androidx.compose.material.icons.filled.Psychology\n", 1),
    ('"AI Tutor", Icons.Default.AutoAwesome', '"AI Tutor", Icons.Default.Psychology', 1),
]
for old, new, n in EDITS:
    if src.count(old) != n:
        print(f"ERROR: expected {n} of {old!r}, found {src.count(old)}"); sys.exit(1)
for old, new, n in EDITS:
    src = src.replace(old, new)
FILE.write_text(src, encoding="utf-8")
print("patched")
