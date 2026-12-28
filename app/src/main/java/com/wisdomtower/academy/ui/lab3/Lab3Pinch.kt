package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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

/** Both fingers on one instrument resize it; any other pinch zooms the whole board. */
fun Modifier.lab3Pinch(
    viewport: BoardViewport,
    bench: Lab3BenchLayout,
    scopeShown: Boolean,
    onCamera: () -> Unit,
    onResized: () -> Unit
) = pointerInput(viewport, bench, scopeShown) {
    fun inside(p: Offset, at: Offset, zoom: Float, width: Float, height: Float): Boolean {
        val unit = viewport.cellPx / BENCH_CELL_DP * zoom
        val x = p.x - viewport.gridToScreenX(at.x)
        val y = p.y - viewport.gridToScreenY(at.y)
        return x in 0f..width * unit && y in 0f..(height + BENCH_HANDLE_DP) * unit
    }
    fun hit(p: Offset): Int? = listOf(0, 1, 2).sortedByDescending { bench.z(it) }.firstOrNull {
        when (it) {
            0 -> scopeShown && inside(p, bench.scope, bench.scopeZoom, BENCH_WIDTH_DP, BENCH_SCOPE_HEIGHT_DP)
            1 -> inside(p, bench.generator, bench.generatorZoom, BENCH_WIDTH_DP, bench.generatorHeightDp)
            else -> inside(p, bench.meter, bench.meterZoom, METER_WIDTH_DP, METER_WIDTH_DP * 1279f / 885f)
        }
    }
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var pinching = false
        var target: Int? = null
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val down = event.changes.filter { it.pressed }
            if (down.size > 1) {
                if (!pinching) {
                    pinching = true
                    val a = hit(down[0].position)
                    target = if (a == hit(down[1].position)) a else null
                }
                val zoom = event.calculateZoom()
                when (target) {
                    0 -> bench.zoomScope(zoom)
                    1 -> bench.zoomGenerator(zoom)
                    2 -> bench.zoomMeter(zoom)
                    else -> {
                        val c = event.calculateCentroid()
                        val pan = event.calculatePan()
                        viewport.zoomAt(c.x, c.y, zoom, pan.x, pan.y)
                        onCamera()
                    }
                }
            }
            if (pinching) event.changes.forEach { it.consume() }
        } while (event.changes.any { it.pressed })
        if (target != null) onResized()
    }
}
