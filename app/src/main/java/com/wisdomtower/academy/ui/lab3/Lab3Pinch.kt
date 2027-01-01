package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import com.wisdomtower.academy.data.lab.view.BoardViewport

fun lab3Panel(viewport: BoardViewport, at: Offset, zoom: Float, x: Float, y: Float) = Offset(
    viewport.gridToScreenX(at.x + zoom * x / 2f / BENCH_CELL_DP),
    viewport.gridToScreenY(at.y + zoom * (BENCH_HANDLE_DP + y / 2f) / BENCH_CELL_DP)
)

/** Parked signal tip position for a scope channel (spaced apart so CH1/CH2 never overlap). */
fun lab3ScopeRest(viewport: BoardViewport, bench: Lab3BenchLayout, channel: Int) = lab3Panel(
    viewport, bench.scope, bench.scopeZoom,
    when (channel) {
        0 -> 140f
        1 -> 440f
        2 -> 740f
        else -> 1040f
    },
    SCOPE_FACE_HEIGHT + 210f
)

/** Parked ground clip position for a scope channel (offset >= 48 dp horizontally from its signal tip). */
fun lab3ScopeGndRest(viewport: BoardViewport, bench: Lab3BenchLayout, channel: Int) = lab3Panel(
    viewport, bench.scope, bench.scopeZoom,
    when (channel) {
        0 -> 265f
        1 -> 565f
        2 -> 865f
        else -> 1165f
    },
    SCOPE_FACE_HEIGHT + 210f
)

/** Parked red signal tip position for the function generator. */
fun lab3GenRest(viewport: BoardViewport, bench: Lab3BenchLayout) = lab3Panel(
    viewport, bench.generator, bench.generatorZoom, GEN_OUT_X.toFloat() - 55f, bench.generatorHeightDp * 2f + 210f
)

/** Parked black ground tip position for the function generator (>= 48 dp away from red tip). */
fun lab3GenGndRest(viewport: BoardViewport, bench: Lab3BenchLayout) = lab3Panel(
    viewport, bench.generator, bench.generatorZoom, GEN_OUT_X.toFloat() + 75f, bench.generatorHeightDp * 2f + 210f
)

/** Which instrument a pinch belongs to. */
private enum class PinchTarget { SCOPE, GENERATOR, METER, WORKSPACE }

/** Screen rectangle of one instrument (handle plus case), from its grid position and own zoom. */
private fun instrumentRect(
    viewport: BoardViewport,
    position: Offset,
    zoom: Float,
    widthDp: Float,
    heightDp: Float
): Rect {
    val left = viewport.gridToScreenX(position.x)
    val top = viewport.gridToScreenY(position.y)
    val right = viewport.gridToScreenX(position.x + zoom * widthDp / BENCH_CELL_DP)
    val bottom = viewport.gridToScreenY(position.y + zoom * (BENCH_HANDLE_DP + heightDp) / BENCH_CELL_DP)
    return Rect(left, top, right, bottom)
}

/** The instrument that holds a screen point, front-most first. Null means the bare workspace. */
private fun instrumentAt(
    viewport: BoardViewport,
    bench: Lab3BenchLayout,
    scopeShown: Boolean,
    at: Offset
): PinchTarget? {
    val hits = mutableListOf<Pair<Float, PinchTarget>>()
    if (scopeShown &&
        instrumentRect(viewport, bench.scope, bench.scopeZoom, BENCH_WIDTH_DP, BENCH_SCOPE_HEIGHT_DP).contains(at)
    ) hits += bench.z(0) to PinchTarget.SCOPE
    if (instrumentRect(viewport, bench.generator, bench.generatorZoom, BENCH_WIDTH_DP, bench.generatorHeightDp).contains(at)
    ) hits += bench.z(1) to PinchTarget.GENERATOR
    if (instrumentRect(viewport, bench.meter, bench.meterZoom, METER_WIDTH_DP, METER_WIDTH_DP * 1279f / 885f).contains(at)
    ) hits += bench.z(2) to PinchTarget.METER
    return hits.maxByOrNull { it.first }?.second
}

/**
 * Pinch rule:
 * - BOTH fingers on the same instrument: only that instrument is resized (about its own centre).
 * - Anything else (both on the bare board, or one finger on an instrument and one on the board,
 *   or fingers on two different instruments): the whole workspace zooms as one piece, so every
 *   instrument and lead shares the same camera and probe tips never leave their sockets.
 * The target is decided once, when the second finger lands, and stays for the whole gesture.
 */
fun Modifier.lab3Pinch(
    viewport: BoardViewport,
    bench: Lab3BenchLayout,
    scopeShown: Boolean,
    onCamera: () -> Unit,
    onResized: () -> Unit
) = pointerInput(viewport, bench, scopeShown) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var pinching = false
        var target = PinchTarget.WORKSPACE
        var instrumentChanged = false
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val down = event.changes.filter { it.pressed }
            if (down.size > 1) {
                if (!pinching) {
                    pinching = true
                    val a = instrumentAt(viewport, bench, scopeShown, down[0].position)
                    val b = instrumentAt(viewport, bench, scopeShown, down[1].position)
                    target = if (a != null && a == b) a else PinchTarget.WORKSPACE
                }
                val zoom = event.calculateZoom()
                when (target) {
                    PinchTarget.SCOPE -> { bench.zoomScope(zoom); instrumentChanged = true; onCamera() }
                    PinchTarget.GENERATOR -> { bench.zoomGenerator(zoom); instrumentChanged = true; onCamera() }
                    PinchTarget.METER -> { bench.zoomMeter(zoom); instrumentChanged = true; onCamera() }
                    PinchTarget.WORKSPACE -> {
                        val c = event.calculateCentroid()
                        val pan = event.calculatePan()
                        viewport.zoomAt(c.x, c.y, zoom, pan.x, pan.y)
                        onCamera()
                    }
                }
            }
            if (pinching) event.changes.forEach { it.consume() }
        } while (event.changes.any { it.pressed })
        // Instrument sizes feed the board bounds, so refresh them once the gesture ends.
        if (instrumentChanged) onResized()
    }
}
