#!/usr/bin/env python3
"""Scope and function generator get a physical carrying handle marked MOVE. Run from the repo root."""
from pathlib import Path
import sys

FILE = Path("app/src/main/java/com/wisdomtower/academy/ui/lab3/Lab3BenchLayout.kt")
text = FILE.read_text(encoding="utf-8")

if "var held by" in text:
    print("already patched")
    sys.exit(0)


def replace(old, new):
    global text
    if text.count(old) != 1:
        sys.exit(f"STOP: expected 1 match: {old[:60]!r}")
    text = text.replace(old, new)


replace("const val BENCH_HANDLE_DP = 22f", "const val BENCH_HANDLE_DP = 48f")
replace("    val moveEnd by rememberUpdatedState(onMoveEnd)\n",
        "    val moveEnd by rememberUpdatedState(onMoveEnd)\n"
        "    var held by remember { mutableStateOf(false) }\n")
# The instrument lifts a little while it is held.
replace("                scaleX = scale\n                scaleY = scale\n",
        "                scaleX = scale * if (held) 1.025f else 1f\n"
        "                scaleY = scale * if (held) 1.025f else 1f\n"
        "                translationY = if (held) -6.dp.toPx() * scale else 0f\n")

handle = r'''        Box(
            Modifier
                .height(BENCH_HANDLE_DP.dp)
                .requiredWidth(300.dp)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { held = true },
                        onDragEnd = { held = false; moveEnd() },
                        onDragCancel = { held = false; moveEnd() }
                    ) { change, drag ->
                        change.consume()
                        move(Offset(drag.x / cellPx, drag.y / cellPx))
                    }
                },
            contentAlignment = Alignment.TopCenter
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val metal = Brush.verticalGradient(listOf(Color(0xFFD9DCE0), Color(0xFF8A9098)))
                // Two posts bolted to the top of the case.
                for (x in listOf(w * 0.07f, w * 0.87f)) {
                    drawRoundRect(metal, Offset(x, h * 0.30f), Size(w * 0.06f, h * 0.70f), CornerRadius(5.dp.toPx()))
                    drawRoundRect(Color(0xFF4A4F57), Offset(x - w * 0.015f, h * 0.84f),
                        Size(w * 0.09f, h * 0.16f), CornerRadius(3.dp.toPx()))
                }
                // Rubber grip.
                val grip = if (held) listOf(Color(0xFF59616D), Color(0xFF2C313A))
                else listOf(Color(0xFF454B55), Color(0xFF17191E))
                drawRoundRect(Brush.verticalGradient(grip, startY = 0f, endY = h * 0.62f),
                    Offset(w * 0.04f, 0f), Size(w * 0.92f, h * 0.62f), CornerRadius(h * 0.31f))
                drawLine(Color(0x55FFFFFF), Offset(w * 0.12f, h * 0.09f), Offset(w * 0.88f, h * 0.09f), 2.dp.toPx())
                for (i in 0..4) {
                    for (x in listOf(w * (0.17f + i * 0.028f), w * (0.72f + i * 0.028f))) {
                        drawLine(Color(0x88000000), Offset(x, h * 0.15f), Offset(x, h * 0.48f), 3.dp.toPx())
                    }
                }
            }
            Box(Modifier.height((BENCH_HANDLE_DP * 0.62f).dp), contentAlignment = Alignment.Center) {
                Text("MOVE", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            }
        }
'''
start = text.find("        Box(\n            Modifier\n                .height(BENCH_HANDLE_DP.dp)")
end = text.find("        Box(Modifier.onSizeChanged")
if start < 0 or end < start:
    sys.exit("STOP: handle block not found")
text = text[:start] + handle + text[end:]

for name in (
    "androidx.compose.foundation.Canvas",
    "androidx.compose.foundation.layout.fillMaxSize",
    "androidx.compose.runtime.remember",
    "androidx.compose.ui.geometry.CornerRadius",
    "androidx.compose.ui.geometry.Size",
    "androidx.compose.ui.graphics.Brush",
    "androidx.compose.ui.text.font.FontWeight",
):
    replace_line = f"import {name}\n"
    if replace_line not in text:
        replace("import androidx.compose.foundation.background\n",
                "import androidx.compose.foundation.background\n" + replace_line)

FILE.write_text(text, encoding="utf-8")
print("patched", FILE)
