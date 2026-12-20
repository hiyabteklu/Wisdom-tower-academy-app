# Transparent mode: code-drawn background (no image)

**Implementer instructions (read first)**

- Implement this ENTIRE spec in one pass. No slicing, no stubs, no placeholders.
- Goal: in the app's TRANSPARENT mode, replace the wallpaper image background with a background drawn purely by code: a soft embossed surface (8 smooth lit stripes), fine grain and a faint cyan glow. Ultra HD, smooth, no image asset, no network.
- Find where transparent mode currently draws its image background (search for the wallpaper drawable / `painterResource` / background image used in transparent theme). Replace it with `TransparentBackdrop(...)` below, placed ONCE at the root behind navigation, so every screen (notes, AI Tutor replies, hub, progress) sits on it.
- Remove references to the old wallpaper image. Delete the image file only if nothing else uses it.
- Dark and light themes are unchanged. Only transparent mode uses this.
- Use the project's real package name and existing theme/state for the `dark` flag (graphite dark vs silver light).
- Do NOT touch `.env.example` or `docs/ENV_EXAMPLE_BACKUP.md`.

## Look (approved by the owner in a live preview)

- Surface, not lines: low-contrast stripes shaded by a light from the top-left, like soft pressed glass. No hard edges, no outlines, no motion.
- Palette:
  - Graphite dark: top `#24272B`, bottom `#2C3034`.
  - Silver light: top `#CFD5D9`, bottom `#C2C9CE`.
- Stripes: 10 wavy bands, spacing 66 units on a 250-unit-wide design grid, stroke 48, blurred with sigma 4.5 units, rounded caps.
- Lighting: distant light, azimuth 235 degrees, elevation 60 degrees, relief gain K = 4 per unit, output mapped as `t = 0.5 + 1.8 * (lit - 0.866)` and blended with OVERLAY over the gradient.
- Grain: per-pixel gray noise, about +/-15 levels around mid gray, OVERLAY blend, 1 device pixel (this is what makes it look HD and hides gradient banding).
- Cyan glow: radial, centered top right (85% width, 0), radius 90% of width, brand cyan `#22D3EE` at 12% (dark) or 9% (light) fading to transparent.

## Why it is smooth and HD

- The relief is low-frequency, so it is computed once at 0.5x resolution and drawn with high-quality bilinear scaling (visually lossless, 4x less memory).
- Grain is full device resolution and tiled, so fine detail is native HD.
- Built once per screen size on a background dispatcher and cached. The gradient shows instantly and the relief fades in over 400 ms. Scrolling content costs nothing extra: the backdrop is static.

## Code: `TransparentBackdrop.kt`

```kotlin
package com.REPLACE.WITH.REAL.PACKAGE.ui.theme

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Root background for TRANSPARENT mode. Put it once behind all screens. */
@Composable
fun TransparentBackdrop(
    dark: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    var box by remember { mutableStateOf(IntSize.Zero) }

    val relief by produceState<ImageBitmap?>(initialValue = null, box) {
        value = if (box.width > 0 && box.height > 0) {
            withContext(Dispatchers.Default) { ReliefMap.get(box.width, box.height) }
        } else null
    }
    val reliefAlpha by animateFloatAsState(
        targetValue = if (relief != null) 1f else 0f,
        animationSpec = tween(400),
        label = "reliefAlpha"
    )

    val grainBrush = remember {
        ShaderBrush(ImageShader(GrainTile.create(), TileMode.Repeated, TileMode.Repeated))
    }

    val top = if (dark) Color(0xFF24272B) else Color(0xFFCFD5D9)
    val bottom = if (dark) Color(0xFF2C3034) else Color(0xFFC2C9CE)
    val glow = Color(0xFF22D3EE).copy(alpha = if (dark) 0.12f else 0.09f)

    Box(
        modifier
            .fillMaxSize()
            .onSizeChanged { box = it }
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawRect(Brush.verticalGradient(listOf(top, bottom)))

            relief?.let { img ->
                drawImage(
                    image = img,
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    alpha = reliefAlpha,
                    blendMode = BlendMode.Overlay,
                    filterQuality = FilterQuality.High
                )
            }

            drawRect(
                Brush.radialGradient(
                    colors = listOf(glow, Color.Transparent),
                    center = Offset(size.width * 0.85f, 0f),
                    radius = size.width * 0.9f
                )
            )

            drawRect(brush = grainBrush, blendMode = BlendMode.Overlay)
        }
        content()
    }
}

/** Builds the embossed relief once per size, on a background thread, and caches it. */
internal object ReliefMap {
    private const val SCALE = 0.5f       // relief resolution vs screen (low frequency, lossless look)
    private const val SPACING = 66f      // stripe spacing in design units (grid is 250 wide)
    private const val STROKE = 48f
    private const val SIGMA = 4.5f
    private const val GAIN = 4f
    private const val LX = -0.287f
    private const val LY = -0.41f
    private const val LZ = 0.866f

    private var cachedKey = 0L
    private var cached: ImageBitmap? = null

    @Synchronized
    fun get(widthPx: Int, heightPx: Int): ImageBitmap {
        val key = (widthPx.toLong() shl 32) or heightPx.toLong()
        cached?.let { if (key == cachedKey) return it }
        return build(widthPx, heightPx).also { cached = it; cachedKey = key }
    }

    private fun build(widthPx: Int, heightPx: Int): ImageBitmap {
        val w = (widthPx * SCALE).roundToInt().coerceAtLeast(64)
        val h = (heightPx * SCALE).roundToInt().coerceAtLeast(64)
        val u = w / 250f // pixels per design unit

        // 1) stripes -> height map (alpha channel)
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

        // 2) gaussian-like blur: three box passes (horizontal + vertical)
        val a = FloatArray(w * h) { (px[it] ushr 24) / 255f }
        val b = FloatArray(w * h)
        val r = (SIGMA * u * 0.95f).roundToInt().coerceAtLeast(1)
        repeat(3) {
            blurH(a, b, w, h, r)
            blurV(b, a, w, h, r)
        }

        // 3) diffuse lighting from the height gradient, mapped to an overlay gray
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

/** 256x256 neutral-gray noise tile, +/-15 levels, used with OVERLAY for HD grain. */
internal object GrainTile {
    fun create(size: Int = 256): ImageBitmap {
        val rnd = java.util.Random(7)
        val px = IntArray(size * size) {
            val g = 128 + rnd.nextInt(31) - 15
            (0xFF shl 24) or (g shl 16) or (g shl 8) or g
        }
        return Bitmap.createBitmap(px, size, size, Bitmap.Config.ARGB_8888).asImageBitmap()
    }
}
```

## Integration

1. Root: wrap the app content once.
   ```kotlin
   if (themeMode == ThemeMode.Transparent) {
       TransparentBackdrop(dark = isDarkPreference) { AppNavHost() }
   } else {
       AppNavHost()
   }
   ```
   Use the project's real theme state names. In transparent mode, screen containers (Scaffold, screens, lists) must have a transparent background so the backdrop shows through.
2. Remove the old wallpaper image from the transparent theme (see top).
3. Glass surfaces on top (cards, tool tiles, chat bubbles, notes):
   - Dark: fill `White` at 6-8% alpha, 1dp border `White` at 10-14%.
   - Light: fill `White` at 40-55% alpha, 1dp border `White` at 65-80%.
   - Real blur only on Android 12+ and only for small surfaces; never blur full-screen scrolling lists on low-end devices.
4. Readability rule: long-form reading areas (notes, AI Tutor replies, article text) use a stronger scrim than normal cards (dark 14-18%, light 60-70% white) so body text keeps contrast of at least 4.5:1 on top of the relief at any scroll position.
5. Respect battery saver and low-RAM devices: if `ActivityManager.isLowRamDevice`, set `SCALE` to 0.35 and skip the radial glow.

## Acceptance criteria

- Transparent mode shows the embossed surface with no image asset in the APK for it.
- No visible banding, pixelation or stripes with hard edges on any phone; looks sharp on high-density screens.
- Rotating the device or changing size rebuilds once, never on every frame or scroll.
- Cold start: gradient visible instantly, relief fades in within about half a second on mid-range phones.
- Memory for the relief bitmap stays under about 4 MB at 1080x2400.
- Text on cards and notes stays readable on both graphite and silver.
