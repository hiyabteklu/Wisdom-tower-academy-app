#!/usr/bin/env python3
"""Transparent look: steel-silver metal with the earlier wave pattern, built at full screen resolution with no grain.
Run from the repo root."""
from pathlib import Path
import sys

T = Path("app/src/main/java/com/wisdomtower/academy/ui/theme")
relief = T / "BackdropRelief.kt"
back = T / "AppBackground.kt"

if "METAL_BANDS" in relief.read_text(encoding="utf-8"):
    sys.exit("Already applied.")

s = back.read_text(encoding="utf-8")
for old, new in [
    ('"Transparent", Color(0xFF282C30),', '"Transparent", Color(0xFF414E62),'),
    ("BackdropGlow(0.85f, 0f, 0.45f, Color(0xFFB8C4CE), 0.045f)",
     "BackdropGlow(0.85f, 0f, 0.45f, Color(0xFFDCE6F2), 0.05f)"),
    # full-size pictures now, so keep fewer of them
    ("if (stale.size >= 4)", "if (stale.size >= 2)"),
]:
    if s.count(old) != 1:
        sys.exit("STOP: expected one " + old[:60])
    s = s.replace(old, new)

relief.write_text('''package com.wisdomtower.academy.ui.theme

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntSize
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sqrt

// The Transparent look: steel-silver brushed metal with soft embossed waves. Every screen pixel is computed from
// smooth formulas (no upscaling, no noise), once per window size on a background thread.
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

/** How much the bottom is darkened (0 to 1) at [v] = 0 (top) to 1 (bottom). */
private fun shadeAt(v: Float): Float =
    if (v < 0.4f) 0.08f * (v / 0.4f) else 0.08f + 0.20f * ((v - 0.4f) / 0.6f)

internal fun DrawScope.drawReliefLayer(w: Float, h: Float, relief: ImageBitmap?) {
    if (relief != null) {
        drawImage(image = relief, dstSize = IntSize(w.roundToInt(), h.roundToInt()), filterQuality = FilterQuality.High)
    } else {
        // Shown for the moment the picture is being built: the same metal bands, without the waves.
        drawRect(
            brush = Brush.linearGradient(colorStops = METAL_BANDS, start = Offset.Zero, end = Offset(w, h * 0.10f)),
            size = Size(w, h)
        )
    }
}

internal object BackdropRelief {
    private const val SPACING = 66f   // distance between waves, in design units (the screen is 250 units wide)
    private const val HALF = 25f      // half the width of one wave
    private const val SOFT = 7.5f     // softness of the wave edges
    private const val STRENGTH = 0.34f
    private const val MAX_DELTA = 0.065f // waves stay faint so cards and notes read cleanly

    /** Height across one wave, tabulated: a flat top with very soft (S-shaped) edges. */
    private val profile = FloatArray(1601) { i ->
        val d = i * 0.1f - 80f
        val edge = SOFT * 0.5513f // logistic curve matching a gaussian blur of SOFT
        1f / (1f + exp((-d - HALF) / edge)) - 1f / (1f + exp((HALF - d) / edge))
    }

    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

    fun build(widthPx: Int, heightPx: Int): ImageBitmap {
        val w = widthPx.coerceAtLeast(2)
        val h = heightPx.coerceAtLeast(2)
        val u = w / 250f

        // The curve of each wave per column; three variants repeat down the screen.
        val curves = Array(3) { phase ->
            val bend = (phase * 7 - 7).toFloat()
            FloatArray(w) { x ->
                val t = (((x + 0.5f) / u + 40f) / 330f).coerceIn(0f, 1f)
                val s = 1f - t
                3f * s * s * t * (bend - 40f) + 3f * s * t * t * (40f - bend) - 6f * t * t * t
            }
        }

        fun heightRow(y: Int, out: FloatArray) {
            val py = (y + 0.5f) / u
            val nearest = kotlin.math.floor((py - 10f) / SPACING).toInt()
            for (x in 0 until w) {
                var top = 0f
                for (j in nearest - 1..nearest + 2) {
                    val d = py - (10f + SPACING * j + curves[Math.floorMod(j, 3)][x])
                    if (d > -80f && d < 80f) {
                        val v = profile[((d + 80f) * 10f).toInt()]
                        if (v > top) top = v
                    }
                }
                out[x] = top
            }
        }

        // Metal colours along the slightly leaning light direction, as a fine lookup table.
        val ramp = Array(3) { FloatArray(2048) }
        for (i in 0 until 2048) {
            val t = i / 2047f
            var k = 0
            while (k < METAL_BANDS.size - 2 && t > METAL_BANDS[k + 1].first) k++
            val (t0, c0) = METAL_BANDS[k]
            val (t1, c1) = METAL_BANDS[k + 1]
            val f = ((t - t0) / (t1 - t0)).coerceIn(0f, 1f)
            val a = c0.toArgb()
            val b = c1.toArgb()
            for (ch in 0..2) {
                val shift = 16 - 8 * ch
                ramp[ch][i] = lerp(((a shr shift) and 255).toFloat(), ((b shr shift) and 255).toFloat(), f)
            }
        }

        // Ordered sub-level dither: stops colour steps without any visible grain.
        val bayer = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val line = IntArray(w)
        var above = FloatArray(w)
        var here = FloatArray(w)
        var below = FloatArray(w)
        heightRow(0, above)
        heightRow(0, here)
        val lean = h * 0.10f
        val length = w.toFloat() * w + lean * lean
        val k = u // half of the 2 * u slope gain, because the differences below span two pixels

        for (y in 0 until h) {
            heightRow(minOf(y + 1, h - 1), below)
            val keep = 1f - shadeAt(y.toFloat() / (h - 1))
            for (x in 0 until w) {
                val nx = -(here[minOf(x + 1, w - 1)] - here[maxOf(x - 1, 0)]) * k
                val ny = -(below[x] - above[x]) * k
                val lit = (nx * -0.287f + ny * -0.41f + 0.866f) / sqrt(nx * nx + ny * ny + 1f)
                val wave = ((lit - 0.866f) * STRENGTH).coerceIn(-MAX_DELTA, MAX_DELTA) * 255f
                val i = (((x * w + y * lean) / length).coerceIn(0f, 1f) * 2047f).toInt()
                val dither = (bayer[(y and 3) * 4 + (x and 3)] + 0.5f) / 16f
                val r = (ramp[0][i] * keep + wave + dither).toInt().coerceIn(0, 255)
                val g = (ramp[1][i] * keep + wave + dither).toInt().coerceIn(0, 255)
                val b = (ramp[2][i] * keep + wave + dither).toInt().coerceIn(0, 255)
                line[x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
            bitmap.setPixels(line, 0, w, 0, y, w, 1)
            val spare = above
            above = here
            here = below
            below = spare
        }
        return bitmap.asImageBitmap()
    }
}
''', encoding="utf-8")
back.write_text(s, encoding="utf-8")
