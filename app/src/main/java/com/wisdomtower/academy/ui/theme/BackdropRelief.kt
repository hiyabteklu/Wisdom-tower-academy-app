package com.wisdomtower.academy.ui.theme

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntSize
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

// TRANSPARENT-CODE (owner order 2026-12-20, smoothed 2026-12-20): the Transparent look no longer loads
// backgrounds/transparent.jpg and no longer composites full-screen grain or OVERLAY blend modes per frame.
// Instead, the graphite vertical gradient (#24272B to #2C3034) and the silky low-contrast embossed wave
// relief are pre-baked with triangular dithering into ONE opaque ImageBitmap and blitted with SrcOver.
// Result: ultra-smooth satin matte texture with zero grain, zero fog, and zero scroll lag.
// Status: written, not compiled, not seen on a device.

private val RELIEF_TOP = Color(0xFF24272B)
private val RELIEF_BOTTOM = Color(0xFF2C3034)

/**
 * Draws the pre-baked opaque satin relief bitmap using a normal SrcOver blit (zero BlendMode.Overlay).
 * While the single background build runs on cold start, draws the plain graphite vertical gradient.
 */
internal fun DrawScope.drawReliefLayer(w: Float, h: Float, relief: ImageBitmap?) {
    if (relief != null) {
        drawImage(
            image = relief,
            dstSize = IntSize(w.roundToInt(), h.roundToInt()),
            filterQuality = FilterQuality.High
        )
    } else {
        drawRect(
            brush = Brush.verticalGradient(listOf(RELIEF_TOP, RELIEF_BOTTOM), startY = 0f, endY = h),
            size = Size(w, h)
        )
    }
}

/**
 * Builds the smooth pre-composited graphite + satin wave relief once per window size on a background thread.
 * Low-frequency shading computed at 0.40x screen resolution and drawn with bilinear High filtering looks
 * silky smooth with ~1.7 MB RAM at 1080x2400 and zero per-frame compositing overhead while scrolling.
 */
internal object BackdropRelief {
    private const val SCALE = 0.40f     // silky low-frequency surface, fast build & tiny memory footprint
    private const val SPACING = 66f     // stripe spacing in design units (design grid is 250 units wide)
    private const val STROKE = 50f
    private const val SIGMA = 7.5f      // wider blur removes hard ridges and foggy edges
    private const val GAIN = 2.0f       // gentle architectural slope
    private const val SHADE_STRENGTH = 0.42f
    private const val MAX_DELTA = 0.085f // subtle matte highlight/shadow (+/- ~21 levels max)
    private const val LX = -0.287f      // soft distant light from top-left, elevation 60 degrees
    private const val LY = -0.41f
    private const val LZ = 0.866f

    // #24272B (36, 39, 43) -> #2C3034 (44, 48, 52)
    private const val TOP_R = 36f
    private const val TOP_G = 39f
    private const val TOP_B = 43f
    private const val BOT_R = 44f
    private const val BOT_G = 48f
    private const val BOT_B = 52f

    fun build(widthPx: Int, heightPx: Int): ImageBitmap {
        val w = (widthPx * SCALE).roundToInt().coerceAtLeast(64)
        val h = (heightPx * SCALE).roundToInt().coerceAtLeast(64)
        val u = w / 250f // pixels per design unit

        // 1) smooth curved stripes rendered as a height map (alpha channel)
        val src = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(src)
        canvas.scale(u, u)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = STROKE
            strokeCap = Paint.Cap.ROUND
            color = 0xFFFFFFFF.toInt()
        }
        val waves = ceil(h / u / SPACING).toInt() + 2
        for (j in 0 until waves) {
            val y = 10f + SPACING * j
            val v = ((j % 3) * 7 - 7).toFloat()
            val path = Path().apply {
                moveTo(-40f, y)
                cubicTo(70f, y - 40f + v, 170f, y + 40f - v, 290f, y - 6f)
            }
            canvas.drawPath(path, paint)
        }
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        src.recycle()

        // 2) wide gaussian-like blur: three fast box passes (horizontal then vertical)
        val a = FloatArray(w * h) { (px[it] ushr 24) / 255f }
        val b = FloatArray(w * h)
        val r = (SIGMA * u * 0.95f).roundToInt().coerceAtLeast(2)
        repeat(3) {
            blurH(a, b, w, h, r)
            blurV(b, a, w, h, r)
        }

        // 3) pre-composite graphite gradient + satin wave shading + tiny +/-0.45 LSB dither (no banding, no grain)
        val k = GAIN * u
        val out = IntArray(w * h)
        val invH = if (h > 1) 1f / (h - 1) else 0f
        var rng = 0x9E3779B9.toInt()

        for (y in 0 until h) {
            val vy = y * invH
            val baseR = TOP_R + (BOT_R - TOP_R) * vy
            val baseG = TOP_G + (BOT_G - TOP_G) * vy
            val baseB = TOP_B + (BOT_B - TOP_B) * vy
            val row = y * w
            val ym = max(y - 1, 0) * w
            val yp = min(y + 1, h - 1) * w

            for (x in 0 until w) {
                val gx = (a[row + min(x + 1, w - 1)] - a[row + max(x - 1, 0)]) * 0.5f
                val gy = (a[yp + x] - a[ym + x]) * 0.5f
                val nx = -gx * k
                val ny = -gy * k
                val len = sqrt(nx * nx + ny * ny + 1f)
                val lit = (nx * LX + ny * LY + LZ) / len
                val delta = ((lit - 0.866f) * SHADE_STRENGTH).coerceIn(-MAX_DELTA, MAX_DELTA)
                val shift = delta * 255f

                // Fast xorshift32 for sub-LSB dither to prevent 8-bit gradient banding without visible noise
                rng = rng xor (rng shl 13)
                rng = rng xor (rng ushr 17)
                rng = rng xor (rng shl 5)
                val dither = ((rng and 0xFF) / 255f - 0.5f) * 0.85f

                val rr = (baseR + shift + dither).roundToInt().coerceIn(0, 255)
                val gg = (baseG + shift + dither).roundToInt().coerceIn(0, 255)
                val bb = (baseB + shift + dither).roundToInt().coerceIn(0, 255)
                out[row + x] = (0xFF shl 24) or (rr shl 16) or (gg shl 8) or bb
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
    }

    private fun blurH(s: FloatArray, t: FloatArray, w: Int, h: Int, r: Int) {
        val inv = 1f / (2 * r + 1)
        for (y in 0 until h) {
            val base = y * w
            var sum = 0f
            for (k in -r..r) sum += s[base + k.coerceIn(0, w - 1)]
            for (x in 0 until w) {
                t[base + x] = sum * inv
                sum += s[base + min(x + r + 1, w - 1)] - s[base + max(x - r, 0)]
            }
        }
    }

    private fun blurV(s: FloatArray, t: FloatArray, w: Int, h: Int, r: Int) {
        val inv = 1f / (2 * r + 1)
        for (x in 0 until w) {
            var sum = 0f
            for (k in -r..r) sum += s[k.coerceIn(0, h - 1) * w + x]
            for (y in 0 until h) {
                t[y * w + x] = sum * inv
                sum += s[min(y + r + 1, h - 1) * w + x] - s[max(y - r, 0) * w + x]
            }
        }
    }
}
