package com.wisdomtower.academy.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.zIndex

/**
 * Phase 2 (P2-E): Host for native Study Tool overlays (AI Tutor, Calculator, Timer, Planner,
 * Notebook, Targets, Status).
 * - Enter: scale 0.96 -> 1 + fade 280 ms (EnterEasing) over a 40% scrim.
 * - Swipe down from top dismisses cleanly (180 ms ExitEasing) while keeping the underlying page alive.
 * - Respects LocalReduceMotion.
 */
@Composable
fun WisdomToolSheet(sheetKey: Any, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    key(sheetKey) {
        WisdomToolSheetBody(onDismiss = onDismiss, content = content)
    }
}

@Composable
private fun WisdomToolSheetBody(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val reduceMotion = LocalReduceMotion.current
    var dragY by remember { mutableFloatStateOf(0f) }
    var heightPx by remember { mutableFloatStateOf(1f) }
    val enter = remember { Animatable(if (reduceMotion) 1f else 0.12f) }
    val latestDismiss by rememberUpdatedState(onDismiss)

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            enter.snapTo(1f)
        } else {
            enter.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 260, easing = WisdomMotion.EnterEasing)
            )
        }
    }

    val connection = remember(reduceMotion) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && dragY > 0f && available.y < 0f) {
                    val used = maxOf(available.y, -dragY)
                    dragY += used
                    return Offset(0f, used)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    dragY += available.y
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (dragY <= 0f) return Velocity.Zero
                val dismiss = dragY > heightPx * 0.30f || available.y > 1800f
                val target = if (dismiss) heightPx else 0f
                if (reduceMotion) {
                    dragY = target
                } else {
                    val settle = Animatable(dragY)
                    val spec = if (dismiss) {
                        tween<Float>(durationMillis = WisdomMotion.QuickMs, easing = WisdomMotion.ExitEasing)
                    } else {
                        WisdomMotion.SettleSpring
                    }
                    settle.animateTo(target, spec) { dragY = value }
                }
                if (dismiss) latestDismiss()
                return available
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(120f)
    ) {
        // 40% scrim fades in with the sheet and lightens as the user drags down
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val dragFactor = (1f - (dragY / heightPx.coerceAtLeast(1f))).coerceIn(0f, 1f)
                    alpha = enter.value.coerceIn(0f, 1f) * dragFactor
                }
                .background(Color.Black.copy(alpha = 0.40f))
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { heightPx = it.height.toFloat().coerceAtLeast(1f) }
                .nestedScroll(connection)
                .graphicsLayer {
                    val p = enter.value.coerceIn(0f, 1f)
                    alpha = p
                    val s = if (reduceMotion) 1f else 0.97f + 0.03f * p
                    scaleX = s
                    scaleY = s
                    val enterRise = if (reduceMotion) 0f else (1f - p) * (heightPx * 0.03f)
                    translationY = dragY + enterRise
                }
        ) {
            content()
        }
    }
}
