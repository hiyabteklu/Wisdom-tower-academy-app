package com.wisdomtower.academy.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/** Keys that already played their entrance in this app session (main thread only). */
private val revealSeen = HashSet<String>()

/**
 * UI Polish Plan — Phase 1 (P1-C): Calm once-per-session reveal.
 * - Fade 0 -> 1, rise 12 dp -> 0, 280 ms EnterEasing; stagger 40 ms capped at 5 items (200 ms max).
 * - Respects LocalReduceMotion (snaps straight to visible).
 * - Draw-phase graphicsLayer only, zero pointerInput, never replays when scrolling back.
 */
@Composable
fun Modifier.wisdomReveal(key: String, index: Int = 0): Modifier {
    val reduceMotion = LocalReduceMotion.current
    val alreadySeen = remember(key) { key in revealSeen }
    val progress = remember(key) { Animatable(if (alreadySeen || reduceMotion) 1f else 0f) }
    LaunchedEffect(key, reduceMotion) {
        if (!alreadySeen) {
            revealSeen.add(key)
            if (reduceMotion) {
                progress.snapTo(1f)
            } else {
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = WisdomMotion.StandardMs,
                        delayMillis = WisdomMotion.staggerDelayMs(index),
                        easing = WisdomMotion.EnterEasing
                    )
                )
            }
        }
    }
    return this.graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * 12.dp.toPx()
    }
}


/**
 * Light return-visit entrance for a whole screen. Respects LocalReduceMotion.
 */
@Composable
fun Modifier.wisdomScreenEntrance(): Modifier {
    val reduceMotion = LocalReduceMotion.current
    val progress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            progress.snapTo(1f)
        } else {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = WisdomMotion.QuickMs,
                    easing = WisdomMotion.EnterEasing
                )
            )
        }
    }
    return this.graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * 8.dp.toPx()
    }
}
