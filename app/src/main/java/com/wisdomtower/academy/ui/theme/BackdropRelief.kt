package com.wisdomtower.academy.ui.theme

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// CLEAN_WAVES: the Transparent look. A clean silver-blue surface with a few soft waves, every screen pixel computed
// from smooth formulas (no upscaling, no noise), once per window size on a background thread.
private val TOP = floatArrayOf(118f, 138f, 164f)
private val MID = floatArrayOf(92f, 110f, 136f)
private val BOTTOM = floatArrayOf(62f, 76f, 99f)

internal fun DrawScope.drawReliefLayer(w: Float, h: Float, relief: ImageBitmap?) {
    if (relief != null) {
        drawImage(image = relief, dstSize = IntSize(w.roundToInt(), h.roundToInt()), filterQuality = FilterQuality.High)
    } else {
        // Shown for the moment the picture is being built: the same colours without the waves.
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF768AA4), Color(0xFF5C6E88), Color(0xFF3E4C63)), startY = 0f, endY = h
            ),
            size = Size(w, h)
        )
    }
}

internal object BackdropRelief {
    private const val DESIGN_WIDTH = 1080f
    private const val SPACING = 680f // distance between waves, in design units
    private const val FIRST = 330f

    /** Brightness change across a wave edge, by distance from the edge (-1500 to 1500 design units). */
    private val profile = FloatArray(6001) { i ->
        val d = i * 0.5f - 1500f
        val edge = 1f / (1f + exp(-d / 1.8f))
        val rim = (d - 10f) / 20f
        val fall = maxOf(d - 10f, 0f) / 230f
        val shade = d / 60f
        (15f * exp(-rim * rim) + 9f * exp(-fall * fall)) * edge - 11f * exp(-shade * shade) * (1f - edge)
    }

    fun build(widthPx: Int, heightPx: Int): ImageBitmap {
        val w = widthPx.coerceAtLeast(2)
        val h = heightPx.coerceAtLeast(2)
        val u = w / DESIGN_WIDTH
        val curve = FloatArray(w)
        val flat = FloatArray(w) // turns a vertical distance into a distance square to the wave
        val light = FloatArray(w) // one broad light from the upper left
        val f1 = (2.0 * PI * 1.1 / DESIGN_WIDTH).toFloat()
        val f2 = (2.0 * PI * 2.2 / DESIGN_WIDTH).toFloat()
        for (x in 0 until w) {
            val dx = (x + 0.5f) / u
            curve[x] = 75f * sin(dx * f1 + 0.6f) + 18f * sin(dx * f2)
            val slope = 75f * f1 * cos(dx * f1 + 0.6f) + 18f * f2 * cos(dx * f2)
            flat[x] = 1f / sqrt(1f + slope * slope)
            light[x] = 1f + 0.04f * cos((dx / DESIGN_WIDTH - 0.35f) * PI.toFloat())
        }

        // Ordered sub-level dither: stops colour steps without any visible grain.
        val bayer = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val line = IntArray(w)
        val base = FloatArray(3)
        for (y in 0 until h) {
            val py = (y + 0.5f) / u
            val v = (y + 0.5f) / h
            val from = if (v < 0.5f) TOP else MID
            val to = if (v < 0.5f) MID else BOTTOM
            val t = if (v < 0.5f) v * 2f else (v - 0.5f) * 2f
            for (c in 0..2) base[c] = from[c] + (to[c] - from[c]) * t
            val nearest = floor((py - FIRST) / SPACING).toInt()
            for (x in 0 until w) {
                var delta = 0f
                for (k in nearest - 1..nearest + 2) {
                    val d = (py - (curve[x] + FIRST + SPACING * k)) * flat[x]
                    if (d > -1500f && d < 1500f) delta += profile[((d + 1500f) * 2f).toInt()]
                }
                val dither = (bayer[(y and 3) * 4 + (x and 3)] + 0.5f) / 16f
                val r = (base[0] * light[x] + delta + dither).toInt().coerceIn(0, 255)
                val g = (base[1] * light[x] + delta + dither).toInt().coerceIn(0, 255)
                val b = (base[2] * light[x] + delta + dither).toInt().coerceIn(0, 255)
                line[x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
            bitmap.setPixels(line, 0, w, 0, y, w, 1)
        }
        return bitmap.asImageBitmap()
    }
}
