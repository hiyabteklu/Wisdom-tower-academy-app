#!/usr/bin/env python3
"""Defense: small light instead of laser. Match: soft SFX, 8 cards on every level, fits small phones."""
import re

J = "app/src/main/java/com/wisdomtower/academy/"
files = {}

def sub(path, old, new):
    s = files.get(path) or open(path, encoding="utf-8").read()
    assert s.count(old) == 1, f"{path}: expected once: {old!r} (found {s.count(old)})"
    files[path] = s.replace(old, new)

# --- Wisdom Defense ---
fx = "app/src/main/assets/games/sky_fx.js"
s = open(fx, encoding="utf-8").read()
light = ("/* small light on the locked answer */\n"
         "if(state==='read'&&lock>=0){const f=foe[lock],ey=f.y+66*f.s+5;glow(f.x,ey,11,'#ef4444ee');"
         "g.fillStyle='#fff';circle(f.x,ey,2.5);g.fill()}\n")
s, n = re.subn(r"/\* lock beam \*/\n[^\n]*\n", lambda m: light, s)
assert n == 1, "lock beam block not found"
files[fx] = s
# keep the craft fully on screen on short phones
sub(fx, "sy=clamp(H*.8+(ry-top-gap/2)*.1+ay*26,top+gap+190,H-150)",
        "sy=Math.min(clamp(H*.8+(ry-top-gap/2)*.1+ay*26,top+gap+190,H-150),H-130)")

# --- Match: always 4 pairs (8 cards) ---
sub(J + "data/games/MatchEngine.kt",
    "val take = minOf(tuning.pairsOnBoard.coerceAtLeast(1), cardsByPair.size)",
    "val take = minOf(4, cardsByPair.size) // 8 cards on every level")

# --- Match screen: 2 x 4 grid sized to the screen ---
m = J + "ui/games/match/MatchScreen.kt"
sub(m, "import androidx.compose.foundation.layout.Box\n",
       "import androidx.compose.foundation.layout.Box\nimport androidx.compose.foundation.layout.BoxWithConstraints\n")
sub(m, "import androidx.compose.ui.unit.dp\n",
       "import androidx.compose.ui.unit.Dp\nimport androidx.compose.ui.unit.dp\n")
sub(m, "val compact = tuning.pairsOnBoard * 2 >= 10\n                val gap = if (compact) 9.dp else 12.dp",
       "val gap = 10.dp")
sub(m, "LazyVerticalGrid(\n",
       "BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {\n"
       "                val cellH = ((maxHeight - gap * 3 - 8.dp) / 4).coerceAtLeast(72.dp)\n"
       "                LazyVerticalGrid(\n")
sub(m, "GridCells.Fixed(if (compact) 3 else 2)", "GridCells.Fixed(2)")
sub(m, "modifier = Modifier.weight(1f).fillMaxWidth()\n                ) {",
       "modifier = Modifier.fillMaxSize()\n                ) {")
sub(m, "Box(Modifier.fillMaxWidth().aspectRatio(1.15f))", "Box(Modifier.fillMaxWidth().height(cellH))")
sub(m, "compact = compact,", "height = cellH,")
sub(m, "                }\n                Spacer(Modifier.height(8.dp))\n                GameSecondaryButton(",
       "                }\n                }\n                Spacer(Modifier.height(8.dp))\n                GameSecondaryButton(")
sub(m, "compact: Boolean,", "height: Dp,")
sub(m, "    Box(\n        Modifier\n            .zIndex",
       "    var textSize by remember(text, height) { mutableFloatStateOf(16f) }\n\n"
       "    Box(\n        Modifier\n            .zIndex")
sub(m, ".aspectRatio(1.15f)\n            .drawWithContent", ".height(height)\n            .drawWithContent")
sub(m, ".padding(if (compact) 7.dp else 12.dp),", ".padding(if (height < 120.dp) 7.dp else 12.dp),")
sub(m, "fontSize = if (compact) 13.sp else 16.sp,",
       "fontSize = textSize.sp,\n                lineHeight = (textSize * 1.25f).sp,")
sub(m, "maxLines = if (compact) 5 else 6,\n                overflow = TextOverflow.Ellipsis",
       "overflow = TextOverflow.Ellipsis,\n"
       "                onTextLayout = {\n"
       "                    if (textSize > 9f && (it.hasVisualOverflow || it.isLineEllipsized(it.lineCount - 1))) textSize -= 1f\n"
       "                }")

# --- Soft sounds ---
a = J + "ui/games/common/GameAudio.kt"
for name, call in [
    ("Correct", "bell(doubleArrayOf(659.25, 987.77), 0.07, 0.3, 0.18)"),
    ("Wrong", "bell(doubleArrayOf(329.63, 261.63), 0.09, 0.22, 0.16)"),
    ("Combo", "bell(doubleArrayOf(659.25, 830.61, 987.77), 0.06, 0.3, 0.14)"),
    ("Victory", "bell(doubleArrayOf(523.25, 659.25, 783.99, 1046.5), 0.11, 0.45, 0.15)"),
]:
    s = files.get(a) or open(a, encoding="utf-8").read()
    s, n = re.subn(rf"tracks\[Sfx\.{name}\] = buildTrack\(.*\)\n", lambda x: f"tracks[Sfx.{name}] = buildTrack({call})\n", s)
    assert n == 1, name
    files[a] = s
sub(a, "    private fun fanfare(): ShortArray {",
       """    /** Soft mallet notes: gentle attack, quick natural fade. */
    private fun bell(notes: DoubleArray, gap: Double, length: Double, volume: Double): ShortArray {
        val step = (SAMPLE_RATE * gap).toInt()
        val len = (SAMPLE_RATE * length).toInt()
        val out = ShortArray(step * (notes.size - 1) + len)
        notes.forEachIndexed { k, f ->
            for (i in 0 until len) {
                val t = i.toDouble() / SAMPLE_RATE
                val env = minOf(1.0, t / 0.012) * Math.exp(-t * 11.0) * (1.0 - i.toDouble() / len)
                val j = k * step + i
                out[j] = (out[j] + sin(2.0 * Math.PI * f * t) * env * volume * Short.MAX_VALUE)
                    .toInt().coerceIn(-32768, 32767).toShort()
            }
        }
        return out
    }

    private fun fanfare(): ShortArray {""")

# write only after every check passed
for path, text in files.items():
    open(path, "w", encoding="utf-8").write(text)
print("patched", len(files), "files")
