package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.ui.lab2.Lab2Colors
import com.wisdomtower.academy.ui.lab2.Lab2ScopeState
import com.wisdomtower.academy.ui.lab2.Lab2SimController
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max

/** The scope screen: traces, pinch to zoom, one-finger crosshair. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Lab3Graph(
    controller: Lab2SimController,
    state: Lab2ScopeState,
    tick: Long,
    panDiv: Float,
    onUserScaled: () -> Unit,
    modifier: Modifier
) {
    val latestUserScaled by rememberUpdatedState(onUserScaled)
    val connected = state.channels.filter { it.isConnected }
    val voltDiv = (connected.firstOrNull { it.index == state.activeChannel } ?: connected.firstOrNull())?.voltDiv ?: 2.0

    Box(modifier.background(Color(0xFF07141C))) {
        Canvas(
            Modifier.fillMaxSize().pointerInput(controller) {
                awaitEachGesture {
                    val first = awaitFirstDown(requireUnconsumed = false)
                    val scope = controller.core.scopeState
                    val downFrac = first.position.x / size.width
                    val cursor = if (abs(downFrac - scope.crosshairA) <= abs(downFrac - scope.crosshairB)) 0 else 1
                    var pinched = false
                    var base: Offset? = null
                    while (true) {
                        val event = awaitPointerEvent()
                        val down = event.changes.filter { it.pressed }
                        if (down.isEmpty()) break
                        if (down.size < 2) {
                            base = null
                            if (scope.showCrosshair && !pinched) {
                                val frac = down[0].position.x / size.width
                                controller.mutateScope { setCrosshair(cursor, frac) }
                            }
                            continue
                        }
                        pinched = true
                        val span = Offset(
                            abs(down[0].position.x - down[1].position.x),
                            abs(down[0].position.y - down[1].position.y)
                        )
                        event.changes.forEach { it.consume() }
                        val was = base
                        if (was == null) {
                            base = span
                            continue
                        }
                        val horizontal = max(span.x, was.x) > max(span.y, was.y)
                        val now = if (horizontal) span.x else span.y
                        val before = max(if (horizontal) was.x else was.y, 40f)
                        val step = if (now > before * 1.3f) -1 else if (now < before / 1.3f) 1 else 0
                        if (step != 0) {
                            base = span
                            if (horizontal) {
                                controller.mutateScope { stepTimeDiv(step) }
                            } else {
                                latestUserScaled()
                                controller.mutateScope {
                                    for (i in 0..3) stepVoltDiv(i, step)
                                }
                            }
                        }
                    }
                }
            }
        ) {
            if (tick < 0L) return@Canvas
            val engine = controller.core.scopeEngine
            val config = controller.core.toEngineConfig(state)
            val window = config.windowSec
            val columns = (size.width / 2f).toInt().coerceIn(50, 800)
            val newest = engine.computeWindowStart(config)
            val shifted = max(0.0, (newest ?: 0.0) - panDiv * config.timeDivSec)
            // Whole bins only, so the trace slides without shimmering.
            val bin = window / columns
            val start = floor(shifted / bin) * bin

            // The graticule travels with the signal: each vertical line is a fixed moment.
            val dots = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 3.dp.toPx()))
            var line = ceil(start / config.timeDivSec) * config.timeDivSec
            while (line <= start + window) {
                val x = ((line - start) / window).toFloat() * size.width
                drawLine(Lab2Colors.scopeGrid, Offset(x, 0f), Offset(x, size.height), pathEffect = dots)
                line += config.timeDivSec
            }
            for (i in 0..8) {
                val y = size.height * i / 8f
                if (i == 4) drawLine(Lab2Colors.scopeAxis, Offset(0f, y), Offset(size.width, y), strokeWidth = 2f)
                else drawLine(Lab2Colors.scopeGrid, Offset(0f, y), Offset(size.width, y), pathEffect = dots)
            }
            if (state.showCrosshair) {
                for (frac in listOf(state.crosshairA, state.crosshairB)) {
                    val x = size.width * frac
                    drawLine(Lab2Colors.scopeTrigger, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.5.dp.toPx())
                }
            }
            if (newest == null) return@Canvas

            val low = FloatArray(columns)
            val high = FloatArray(columns)
            val has = BooleanArray(columns)
            val divH = size.height / 8f

            for (ch in state.channels) {
                if (!ch.isConnected) continue
                engine.extractChannelColumns(ch.index, start, window, columns, low, high, has, ch.coupling, ch.inverted)
                fun yOf(v: Float): Float =
                    size.height / 2f - (v / ch.voltDiv.toFloat() + ch.offsetDiv) * divH
                val path = Path()
                var last = -1
                for (c in 0 until columns) {
                    if (!has[c]) continue
                    val x = c * size.width / columns
                    if (last < 0 || c - last > columns / 10) path.moveTo(x, yOf(low[c])) else path.lineTo(x, yOf(low[c]))
                    path.lineTo(x, yOf(high[c]))
                    last = c
                }
                val color = Lab3TraceColors[ch.index]
                drawPath(path, color.copy(alpha = 0.25f), style = Stroke(width = 4.dp.toPx(), join = StrokeJoin.Round))
                drawPath(path, color, style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round))

                val buffer = engine.buffers[ch.index]
                if (buffer.size > 0 && ch.coupling.name == "DC") {
                    val frac = ((buffer.latestTime() - start) / window).toFloat()
                    if (frac in 0f..1f) {
                        val v = buffer.valueAt(buffer.size - 1).toFloat()
                        drawCircle(color, 3.dp.toPx(), Offset(frac * size.width, yOf(if (ch.inverted) -v else v)))
                    }
                }
            }
        }

        if (connected.isEmpty()) {
            Text(
                "Tap a wire or part, then Scope",
                color = Lab2Colors.scopeMuted,
                fontSize = 13.sp,
                modifier = Modifier.align(Alignment.Center)
            )
        }
        val small = 10.sp
        Text(
            if (state.running) "WISDOM  Trig'd" else "WISDOM  Stop",
            color = if (state.running) Color(0xFFB8F27C) else Color(0xFFFF9A8F),
            fontSize = small,
            modifier = Modifier.align(Alignment.TopStart).padding(4.dp)
        )
        Text(
            "M ${formatEngineering(state.timeDivSec, "s")}",
            color = Color(0xFFD5E4EA),
            fontSize = small,
            modifier = Modifier.align(Alignment.TopCenter).padding(4.dp)
        )
        val engine = controller.core.scopeEngine
        Text(
            if (tick < 0L) "" else "t ${formatEngineering(engine.latestTime(), "s")}",
            color = Color(0xFFD5E4EA),
            fontSize = small,
            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)
        )
        val top = formatEngineering(voltDiv * 4, "V")
        Text(top, color = Lab2Colors.scopeMuted, fontSize = 9.sp, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 3.dp, bottom = 70.dp))
        Text("-$top", color = Lab2Colors.scopeMuted, fontSize = 9.sp, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 3.dp, top = 70.dp))
        Row(Modifier.align(Alignment.BottomStart)) {
            connected.forEach { ch ->
                Text(
                    "CH${ch.index + 1} ${formatEngineering(ch.voltDiv, "V")}",
                    color = Lab3TraceColors[ch.index],
                    fontSize = small,
                    fontWeight = if (ch.index == state.activeChannel) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier
                        .combinedClickable(
                            onClick = { controller.mutateScope { selectChannel(ch.index) } },
                            onLongClick = { controller.mutateScope { disconnectProbeTip(ch.index) } }
                        )
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                )
            }
        }
        val gap = abs(state.crosshairB - state.crosshairA) * state.windowSec
        if (state.showCrosshair) {
            Text(
                "Δt ${formatEngineering(gap, "s")}",
                color = Lab2Colors.scopeMuted,
                fontSize = small,
                modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp)
            )
        }
    }
}
