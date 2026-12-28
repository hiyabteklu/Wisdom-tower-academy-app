package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputScope
import kotlinx.coroutines.withTimeoutOrNull

/** One single-finger drag in progress. */
interface Lab3Drag {
    fun move(position: Offset, delta: Offset)
    fun end(position: Offset)
    fun cancel()
}

/** Tap, long press, one-finger drag, or two-finger pinch. */
suspend fun PointerInputScope.lab3Gestures(
    onTap: (Offset) -> Unit,
    onLongPress: (Offset) -> Unit = {},
    onDragStart: (Offset) -> Lab3Drag,
    onZoom: (centroid: Offset, zoom: Float, pan: Offset) -> Unit
) {
    awaitEachGesture {
        val first = awaitFirstDown(requireUnconsumed = false)
        if (first.isConsumed) return@awaitEachGesture
        var drag: Lab3Drag? = null
        var pinched = false
        var longPressed = false
        var last = first.position

        // Wait up to longPressTimeoutMillis for movement, up, or second finger.
        val beforeTimeout = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            while (true) {
                val event = awaitPointerEvent()
                val pressed = event.changes.filter { it.pressed }
                if (pressed.isEmpty()) return@withTimeoutOrNull "up"
                if (pressed.size > 1) {
                    pinched = true
                    onZoom(event.calculateCentroid(), event.calculateZoom(), event.calculatePan())
                    event.changes.forEach { it.consume() }
                    return@withTimeoutOrNull "pinch"
                }
                val change = pressed.first()
                last = change.position
                if ((change.position - first.position).getDistance() > viewConfiguration.touchSlop) {
                    val started = onDragStart(first.position)
                    started.move(change.position, change.position - first.position)
                    drag = started
                    change.consume()
                    return@withTimeoutOrNull "drag"
                }
            }
        }

        if (beforeTimeout == null && !pinched && drag == null) {
            longPressed = true
            onLongPress(first.position)
        }

        if (beforeTimeout != "up") {
            while (true) {
                val event = awaitPointerEvent()
                val pressed = event.changes.filter { it.pressed }
                if (pressed.isEmpty()) break
                if (pressed.size > 1) {
                    drag?.cancel()
                    drag = null
                    pinched = true
                    onZoom(event.calculateCentroid(), event.calculateZoom(), event.calculatePan())
                    event.changes.forEach { it.consume() }
                } else if (!pinched && !longPressed) {
                    val change = pressed.first()
                    last = change.position
                    val current = drag
                    if (current != null) {
                        current.move(change.position, change.position - change.previousPosition)
                        change.consume()
                    } else if ((change.position - first.position).getDistance() > viewConfiguration.touchSlop) {
                        val started = onDragStart(first.position)
                        started.move(change.position, change.position - first.position)
                        drag = started
                        change.consume()
                    }
                }
            }
        }

        val finished = drag
        if (finished != null) finished.end(last)
        else if (!pinched && !longPressed) onTap(first.position)
    }
}
