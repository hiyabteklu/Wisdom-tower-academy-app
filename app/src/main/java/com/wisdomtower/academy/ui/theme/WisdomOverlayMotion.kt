package com.wisdomtower.academy.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/**
 * Phase 2 / Phase 3 (P3-I): Motion helpers for menus, dialogs, and sheets.
 * Draw-phase graphicsLayer only; respects LocalReduceMotion.
 */

@Composable
fun Modifier.wisdomStaggerIn(index: Int, stepMs: Int = 30, baseDelayMs: Int = 30): Modifier {
    val reduceMotion = LocalReduceMotion.current
    val progress = remember { Animatable(if (reduceMotion) 1f else 0.12f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            progress.snapTo(1f)
        } else {
            val slot = index.coerceIn(0, 5)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 210,
                    delayMillis = baseDelayMs + slot * stepMs,
                    easing = WisdomMotion.EnterEasing
                )
            )
        }
    }
    return this.graphicsLayer {
        val p = progress.value.coerceIn(0f, 1f)
        alpha = p
        translationX = if (reduceMotion) 0f else (p - 1f) * 10.dp.toPx()
    }
}

/** Dialog card entrance: smooth scale 0.96 -> 1 + calm fade 220 ms (EnterEasing). */
@Composable
fun Modifier.wisdomDialogEnter(): Modifier {
    val reduceMotion = LocalReduceMotion.current
    val progress = remember { Animatable(if (reduceMotion) 1f else 0.15f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            progress.snapTo(1f)
        } else {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 220, easing = WisdomMotion.EnterEasing)
            )
        }
    }
    return this.graphicsLayer {
        val p = progress.value.coerceIn(0f, 1f)
        alpha = p
        val s = if (reduceMotion) 1f else 0.96f + 0.04f * p
        scaleX = s
        scaleY = s
    }
}

/** Bottom sheet arrival: SettleSpring rise + calm fade without blank-frame flash. */
@Composable
fun Modifier.wisdomSheetEnter(): Modifier {
    val reduceMotion = LocalReduceMotion.current
    val progress = remember { Animatable(if (reduceMotion) 1f else 0.15f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            progress.snapTo(1f)
        } else {
            progress.animateTo(targetValue = 1f, animationSpec = WisdomMotion.SettleSpring)
        }
    }
    return this.graphicsLayer {
        val p = progress.value.coerceIn(0f, 1f)
        alpha = p
        translationY = if (reduceMotion) 0f else (1f - p) * size.height * 0.08f
    }
}
