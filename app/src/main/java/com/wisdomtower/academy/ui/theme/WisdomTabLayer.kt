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

/**
 * Phase 2 (P2-B): Fade-through transition for the five bottom tabs (SPEC-FOUNDATION 6).
 * - Outgoing fades out in 90 ms (ExitEasing); incoming fades in over 210 ms (EnterEasing) with 8 dp rise.
 * - Preserves opaque backdrop on the outgoing layer so the underlying WebView never flashes through.
 * - Respects LocalReduceMotion (snaps directly).
 * - Preserves tab scroll & form state via SaveableStateProvider.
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
    val fade = remember { Animatable(if (wanted) 1f else 0f) }
    var shown by remember { mutableStateOf(wanted) }

    LaunchedEffect(wanted, isSelectedTab, reduceMotion) {
        if (wanted) {
            shown = true
            if (reduceMotion) {
                fade.snapTo(1f)
            } else {
                fade.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 210, easing = WisdomMotion.EnterEasing)
                )
            }
        } else if (isSelectedTab) {
            fade.snapTo(0f)
            shown = false
        } else {
            if (reduceMotion) {
                fade.snapTo(0f)
            } else {
                fade.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 90, delayMillis = 90, easing = WisdomMotion.ExitEasing)
                )
            }
            shown = false
        }
    }

    if (wanted || (shown && !isSelectedTab)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(if (wanted) 11f else 10f)
                .then(if (wanted) Modifier else Modifier.appBackdrop())
        ) {
            stateHolder.SaveableStateProvider(tab) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = fade.value
                            translationY = if (wanted && !reduceMotion) (1f - fade.value) * 8.dp.toPx() else 0f
                        }
                        .then(if (wanted) Modifier.appBackdrop() else Modifier)
                        .wisdomPushRecede(recede)
                ) {
                    content()
                }
            }
        }
    }
}
