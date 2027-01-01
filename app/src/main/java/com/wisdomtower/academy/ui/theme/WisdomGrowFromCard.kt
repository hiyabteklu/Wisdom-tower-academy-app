package com.wisdomtower.academy.ui.theme

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

/**
 * V5 (docs/IOS_MOTION_V2_PLAN.md): the box of the card that was just tapped, so the next screen can grow out of it.
 * Only a tap in the last 1.5 seconds counts, and it is used once.
 */
object WisdomCardOrigin {
    private var bounds: Rect? = null
    private var at = 0L

    fun record(box: Rect?) {
        bounds = box
        at = SystemClock.uptimeMillis()
    }

    fun take(): Rect? {
        val box = bounds
        val fresh = box != null && SystemClock.uptimeMillis() - at < 1500L
        bounds = null
        return if (fresh) box else null
    }
}

/** Per-card holder of the card's current box (plain field, no recomposition). */
class WisdomCardSource {
    var bounds: Rect? = null
}

@Composable
fun rememberWisdomCardSource(): WisdomCardSource = remember { WisdomCardSource() }

fun Modifier.wisdomCardSource(source: WisdomCardSource): Modifier =
    onGloballyPositioned { coordinates -> source.bounds = coordinates.boundsInRoot() }

fun WisdomCardSource.markOrigin() {
    WisdomCardOrigin.record(bounds)
}

private fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t

@Suppress("UNUSED_PARAMETER")
fun Modifier.wisdomGrowFromCard(key: Any?): Modifier = this

private class GrowHolder<T> {
    var last: T? = null
    var origin: Rect? = null
    var active = false
}

internal fun GraphicsLayerScope.applyGrow(p: Float, box: Rect?, layerX: Float, layerY: Float) {
    val clamped = p.coerceIn(0f, 1f)
    if (clamped >= 0.995f || size.width <= 0f) {
        scaleX = 1f
        scaleY = 1f
        translationX = 0f
        translationY = 0f
        alpha = 1f
        clip = false
    } else if (box != null) {
        val s = lerpFloat((box.width / size.width).coerceIn(0.2f, 1f), 1f, clamped)
        scaleX = s
        scaleY = s
        translationX = lerpFloat(box.center.x - (layerX + size.width / 2f), 0f, clamped)
        translationY = lerpFloat(box.center.y - (layerY + size.height / 2f), 0f, clamped)
        alpha = (clamped * 1.8f).coerceIn(0f, 1f)
        if (clamped < 0.96f) {
            shape = RoundedCornerShape(lerpFloat(18.dp.toPx(), 0f, clamped))
            clip = true
        } else {
            clip = false
        }
    } else {
        val s = lerpFloat(0.95f, 1f, clamped)
        scaleX = s
        scaleY = s
        translationX = 0f
        translationY = (1f - clamped) * 14.dp.toPx()
        alpha = clamped
        clip = false
    }
}

@Composable
fun <T : Any> WisdomGrowLayer(
    item: T?,
    zIndexValue: Float,
    content: @Composable (T) -> Unit
) {
    if (item != null) WisdomCoverLayer(item, zIndexValue, content)
}
