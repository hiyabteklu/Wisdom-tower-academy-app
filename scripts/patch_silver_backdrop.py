#!/usr/bin/env python3
"""Transparent look: smooth steel-silver brushed metal, drawn at full screen resolution (no bitmap, no noise).
Run from the repo root."""
from pathlib import Path
import sys

T = Path("app/src/main/java/com/wisdomtower/academy/ui/theme")
relief = T / "BackdropRelief.kt"
back = T / "AppBackground.kt"

if "METAL_BANDS" in relief.read_text(encoding="utf-8"):
    sys.exit("Already applied.")

s = back.read_text(encoding="utf-8")


def cut(start, end, new=""):
    global s
    if s.count(start) != 1:
        sys.exit("STOP: start marker " + start[:60])
    a = s.index(start)
    b = s.find(end, a)
    if b < 0:
        sys.exit("STOP: end marker " + end[:60])
    s = s[:a] + new + s[b:]


def replace(old, new):
    global s
    if s.count(old) != 1:
        sys.exit("STOP: expected one " + old[:60])
    s = s.replace(old, new)


cut("    /** The code-drawn relief for a window", "    private fun decode(asset: String)")
replace("drawReliefLayer(w, h, BackdropPhotos.relief(w.roundToInt(), h.roundToInt()))", "drawReliefLayer(w, h)")
replace('"Transparent", Color(0xFF282C30),', '"Transparent", Color(0xFF414E62),')
replace("BackdropGlow(0.85f, 0f, 0.45f, Color(0xFFB8C4CE), 0.045f)",
        "BackdropGlow(0.85f, 0f, 0.45f, Color(0xFFDCE6F2), 0.05f)")

relief.write_text('''package com.wisdomtower.academy.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

// The Transparent look: steel-silver brushed metal. Wide soft bands of light drawn straight on the screen's own
// pixels with gradients, so it stays sharp at any resolution. No bitmap, no upscaling, no noise.
private val METAL_BANDS = arrayOf(
    0.00f to Color(0xFF3E4A5E),
    0.09f to Color(0xFF4E5F77),
    0.20f to Color(0xFF61758F),
    0.31f to Color(0xFF4C5C73),
    0.45f to Color(0xFF586B85),
    0.60f to Color(0xFF414E62),
    0.74f to Color(0xFF4B5B72),
    0.88f to Color(0xFF39445A),
    1.00f to Color(0xFF414D62)
)

/** Darkens toward the bottom so white text stays readable and the surface has depth. */
private val METAL_SHADE = arrayOf(
    0.0f to Color.Transparent,
    0.4f to Color.Black.copy(alpha = 0.10f),
    1.0f to Color.Black.copy(alpha = 0.34f)
)

internal fun DrawScope.drawReliefLayer(w: Float, h: Float) {
    val full = Size(w, h)
    // The bands lean slightly: the gradient runs across the width and a little downward.
    drawRect(
        brush = Brush.linearGradient(colorStops = METAL_BANDS, start = Offset.Zero, end = Offset(w, h * 0.10f)),
        size = full
    )
    drawRect(brush = Brush.verticalGradient(colorStops = METAL_SHADE, startY = 0f, endY = h), size = full)
}
''', encoding="utf-8")
back.write_text(s, encoding="utf-8")
