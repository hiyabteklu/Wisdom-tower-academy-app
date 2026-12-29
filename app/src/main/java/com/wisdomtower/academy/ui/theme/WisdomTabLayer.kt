package com.wisdomtower.academy.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay

/**
 * Flicker-free fade-through transition for the five bottom tabs:
 * - Outgoing tab stays solid at zIndex 10 while the incoming tab smoothly glides and fades in
 *   over it at zIndex 11 (200 ms EnterEasing + gentle 6 dp rise), then unmounts cleanly after
 *   the incoming tab reaches full opacity — eliminating mid-transition flashes.
 * - Returning to the already-selected tab from a full-screen overlay keeps it visible without
 *   snapping to alpha 0 first.
 * - Respects LocalReduceMotion and preserves tab scroll & form state via SaveableStateProvider.
 */
@Composable
fun WisdomTabLayer(
    tab: Int,
    selectedIndex: Int,
    active: Boolean = true,
    recede: Boolean = false,
    content: @Composable () -> Unit
) {
    val stateHolder = rememberSaveableStateHolder()
    val reduceMotion = LocalReduceMotion.current
    val isSelectedTab = selectedIndex == tab
    val wanted = isSelectedTab && active
    val fade = remember { Animatable(if (isSelectedTab && active) 1f else 0f) }
    var shown by remember { mutableStateOf(wanted) }
    var wasActive by remember { mutableStateOf(active) }

    LaunchedEffect(wanted, isSelectedTab, active, reduceMotion) {
        val returningFromOverlay = isSelectedTab && active && !wasActive
        wasActive = active

        if (wanted) {
            shown = true
            if (reduceMotion || returningFromOverlay) {
                fade.snapTo(1f)
            } else {
                fade.snapTo(0f)
                fade.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 200, easing = WisdomMotion.EnterEasing)
                )
            }
        } else if (isSelectedTab) {
            // Covered by a full-screen overlay: stay composed at full opacity so dismiss never flashes.
            shown = false
        } else if (shown) {
            if (reduceMotion) {
                fade.snapTo(0f)
                shown = false
            } else {
                // Hold outgoing layer solid underneath until incoming tab finishes fading in.
                delay(210L)
                fade.snapTo(0f)
                shown = false
            }
        }
    }

    if (wanted || (shown && !isSelectedTab)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(if (wanted) 11f else 10f)
                .appBackdrop()
        ) {
            stateHolder.SaveableStateProvider(tab) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val p = fade.value.coerceIn(0f, 1f)
                            alpha = if (wanted) p else 1f
                            if (wanted && !reduceMotion) {
                                translationY = (1f - p) * 6.dp.toPx()
                                val s = 0.992f + 0.008f * p
                                scaleX = s
                                scaleY = s
                            } else {
                                translationY = 0f
                                scaleX = 1f
                                scaleY = 1f
                            }
                        }
                        .wisdomPushRecede(recede)
                ) {
                    content()
                }
            }
        }
    }
}
