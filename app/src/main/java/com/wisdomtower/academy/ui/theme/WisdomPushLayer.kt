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

/** A full-screen page: solid background and content from the first frame, removed at once on close. */
@Composable
internal fun <T : Any> WisdomCoverLayer(item: T, zIndexValue: Float, content: @Composable (T) -> Unit) {
    Box(modifier = Modifier.fillMaxSize().zIndex(zIndexValue).appBackdrop()) {
        content(item)
    }
}

@Composable
fun <T : Any> WisdomPushLayer(
    item: T?,
    zIndexValue: Float,
    onBack: (() -> Unit)? = null,
    content: @Composable (T) -> Unit
) {
    androidx.activity.compose.BackHandler(enabled = item != null && onBack != null) { onBack?.invoke() }
    if (item != null) WisdomCoverLayer(item, zIndexValue, content)
}

/** The page underneath no longer moves or fades. */
@Suppress("UNUSED_PARAMETER")
@Composable
fun Modifier.wisdomPushRecede(active: Boolean): Modifier = this
