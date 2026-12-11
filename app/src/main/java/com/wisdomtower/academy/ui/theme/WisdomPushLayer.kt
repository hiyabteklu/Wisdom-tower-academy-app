package com.wisdomtower.academy.ui.theme

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** Holds the last non-null item so the screen keeps its content while it slides out. Not Compose state on purpose. */
private class LastItem<T>(var value: T?)

/** V5c grow: true while a pushed screen grows out of a tapped card, so the tab below does not slide away from that card. */
object WisdomGrowFlag {
    var active by mutableStateOf(false)
}

/**
 * Phase 2 (P2-C): Shared-axis X push/pop for full-screen drill-down overlays (SPEC-FOUNDATION 6).
 * - Incoming enters from 30 dp right + fade over 300 ms (EnterEasing); exits in 240 ms (ExitEasing).
 * - Preserves PredictiveBackHandler, card-grow origin when present, and LocalReduceMotion.
 */
@Composable
fun <T : Any> WisdomPushLayer(
    item: T?,
    zIndexValue: Float,
    onBack: (() -> Unit)? = null,
    content: @Composable (T) -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val last = remember { LastItem<T>(item) }
    if (item != null) last.value = item
    val wanted = item != null
    val progress = remember { Animatable(if (wanted) 1f else 0f) }
    var shown by remember { mutableStateOf(wanted) }
    val originHolder = remember { LastItem<Rect>(null) } // V5c grow
    val originTaken = remember { BooleanArray(1) }
    val layerPos = remember { FloatArray(2) }
    if (item != null) {
        if (!originTaken[0]) {
            originTaken[0] = true
            originHolder.value = WisdomCardOrigin.take()
        }
    } else {
        originTaken[0] = false
    }
    SideEffect {
        if (originHolder.value != null && (wanted || shown)) WisdomGrowFlag.active = true
    }

    PredictiveBackHandler(enabled = wanted && onBack != null) { events ->
        try {
            events.collect { event ->
                progress.snapTo((1f - event.progress).coerceIn(0f, 1f))
            }
        } catch (cancelled: CancellationException) {
            withContext(NonCancellable) {
                if (reduceMotion) progress.snapTo(1f)
                else progress.animateTo(1f, tween(220, easing = WisdomMotion.EnterEasing))
            }
            throw cancelled
        }
        withContext(NonCancellable) {
            if (reduceMotion) progress.snapTo(0f)
            else progress.animateTo(0f, tween(220, easing = WisdomMotion.ExitEasing))
        }
        onBack?.invoke()
    }

    LaunchedEffect(wanted, reduceMotion) {
        if (wanted) {
            shown = true
            if (reduceMotion) {
                progress.snapTo(1f)
            } else {
                progress.animateTo(1f, tween(durationMillis = 300, easing = WisdomMotion.EnterEasing))
            }
        } else {
            if (reduceMotion) {
                progress.snapTo(0f)
            } else {
                progress.animateTo(0f, tween(durationMillis = 240, easing = WisdomMotion.ExitEasing))
            }
            shown = false
            last.value = null
            if (originHolder.value != null) {
                WisdomGrowFlag.active = false
                originHolder.value = null
            }
        }
    }

    val current = last.value
    if (current != null && (wanted || shown)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(zIndexValue)
                .onGloballyPositioned { coordinates ->
                    val pos = coordinates.positionInRoot()
                    layerPos[0] = pos.x
                    layerPos[1] = pos.y
                }
                .graphicsLayer {
                    val p = progress.value
                    val box = originHolder.value
                    if (box != null && !reduceMotion) {
                        applyGrow(p, box, layerPos[0], layerPos[1])
                    } else {
                        alpha = p
                        translationX = if (reduceMotion) 0f else (1f - p) * 30.dp.toPx()
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = (1f - progress.value) * 0.12f))
            )
            content(current)
        }
    }
}


/**
 * Recedes the active tab underneath a full-screen push: 30 dp left shift and fade to 0.6
 * (SPEC-FOUNDATION 6 shared-axis X), driven through graphicsLayer.
 */
@Composable
fun Modifier.wisdomPushRecede(active: Boolean): Modifier {
    val reduceMotion = LocalReduceMotion.current
    val progress = remember { Animatable(if (active) 1f else 0f) }
    LaunchedEffect(active, reduceMotion) {
        val target = if (active) 1f else 0f
        if (reduceMotion) {
            progress.snapTo(target)
        } else {
            progress.animateTo(
                targetValue = target,
                animationSpec = tween(
                    durationMillis = if (active) 300 else 240,
                    easing = if (active) WisdomMotion.EnterEasing else WisdomMotion.ExitEasing
                )
            )
        }
    }
    return graphicsLayer {
        val p = progress.value
        translationX = if (reduceMotion || WisdomGrowFlag.active) 0f else -30.dp.toPx() * p
        alpha = 1f - 0.40f * p
    }
}
