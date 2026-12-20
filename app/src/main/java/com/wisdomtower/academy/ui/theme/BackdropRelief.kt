package com.wisdomtower.academy.ui.theme

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntSize
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

// TRANSPARENT-CODE (owner order 2026-12-20): the Transparent look no longer loads backgrounds/transparent.jpg. It is
// drawn by code: a graphite gradient, a soft embossed relief of 8 smooth lit stripes (OVERLAY blend), a faint cyan
// glow (an entry in AppBackgroundOption.Photo2.glows) and fine full-resolution grain (OVERLAY). The look was approved by
// the owner in a live preview. Spec: docs/UI_POLISH_SPEC_TRANSPARENT_BACKGROUND.md.
// Status: written, not compiled, not seen on a device.
// Note: do not write a slash followed by a star inside any comment, Kotlin nests comments.

private val RELIEF_TOP = Color(0xFF24272B)
private val RELIEF_BOTTOM = Color(0xFF2C3034)

/** Draws the graphite gradient and, once it is built, the embossed relief over it (OVERLAY). */
internal fun DrawScope.drawReliefLayer(w: Float, h: Float, relief: ImageBitmap?) {
    drawRect(
        brush = Brush.verticalGradient(listOf(RELIEF_TOP, RELIEF_BOTTOM), startY = 0f, endY = h),
        size = Size(w, h)
    )
    if (relief != null) {
        drawImage(
            image = relief,
            dstSize = IntSize(w.roundToInt(), h.roundToInt()),
            blendMode = BlendMode.Overlay,
            filterQuality = FilterQuality.High
        )
    }
}

/** Draws the fine grain over everything else of the look (OVERLAY), one device pixel per grain dot. */
internal fun DrawScope.drawGrainLayer(w: Float, h: Float) {
    drawRect(brush = BackdropRelief.grainBrush, size = Size(w, h), blendMode = BlendMode.Overlay)
}

/**
 * Builds the relief once per window size (called on a background thread by BackdropPhotos.relief).
 * The relief is low frequency, so it is computed at half the screen resolution and drawn with high quality scaling,
 * which looks the same and needs a quarter of the memory (about 2.6 MB at 1080 x 2400).
 */
internal object BackdropRelief {
    private const val SCALE = 0.5f      // relief resolution compared to the screen
    private const val SPACING = 66f     // stripe spacing in design units (the design grid is 250 units wide)
    private const val STROKE = 48f
    private const val SIGMA = 4.5f
    private const val GAIN = 4f
    private const val LX = -0.287f      // light from the top left, elevation 60 degrees
    private const val LY = -0.41f
    private const val LZ = 0.866f

    /** 256 x 256 neutral gray noise (about 15 levels either way), tiled at 1 pixel per dot for HD grain. */
    val grainBrush: ShaderBrush by lazy {
        val size = 256
        val rnd = java.util.Random(7)
        val px = IntArray(size * size) {
            val g = 128 + rnd.nextInt(31) - 15
            (0xFF shl 24) or (g shl 16) or (g shl 8) or g
        }
        val tile = Bitmap.createBitmap(px, size, size, Bitmap.Config.ARGB_8888).asImageBitmap()
        ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
    }

    fun build(widthPx: Int, heightPx: Int): ImageBitmap {
        val w = (widthPx * SCALE).roundToInt().coerceAtLeast(64)
        val h = (heightPx * SCALE).roundToInt().coerceAtLeast(64)
        val u = w / 250f // pixels per design unit

        // 1) stripes drawn as a height map (alpha channel)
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

        // 2) gaussian-like blur: three box passes, horizontal then vertical
        val a = FloatArray(w * h) { (px[it] ushr 24) / 255f }
        val b = FloatArray(w * h)
        val r = (SIGMA * u * 0.95f).roundToInt().coerceAtLeast(1)
        repeat(3) {
            blurH(a, b, w, h, r)
            blurV(b, a, w, h, r)
        }

        // 3) diffuse lighting from the height gradient, mapped to a gray for the OVERLAY blend
        val k = GAIN * u
        val out = IntArray(w * h)
        for (y in 0 until h) {
            val ym = max(y - 1, 0) * w
            val yp = min(y + 1, h - 1) * w
            for (x in 0 until w) {
                val gx = (a[y * w + min(x + 1, w - 1)] - a[y * w + max(x - 1, 0)]) / 2f
                val gy = (a[yp + x] - a[ym + x]) / 2f
                val nx = -gx * k
                val ny = -gy * k
                val len = sqrt(nx * nx + ny * ny + 1f)
                val lit = (nx * LX + ny * LY + LZ) / len
                val t = (0.5f + 1.8f * (lit - 0.866f)).coerceIn(0f, 1f)
                val g = (t * 255f + 0.5f).toInt()
                out[y * w + x] = (0xFF shl 24) or (g shl 16) or (g shl 8) or g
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
