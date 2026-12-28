package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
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

/** The scope screen: traces and a one-finger crosshair. Scale is set with the knobs. */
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
    val connected = state.channels.filter { it.isConnected }
    val voltDiv = (connected.firstOrNull { it.index == state.activeChannel } ?: connected.firstOrNull())?.voltDiv ?: 2.0

    Box(modifier.clipToBounds().background(Color(0xFF07141C))) {
        Canvas(
            Modifier.fillMaxSize().clipToBounds().pointerInput(controller) {
                awaitEachGesture {
                    val first = awaitFirstDown(requireUnconsumed = false)
                    val scope = controller.core.scopeState
                    val downFrac = first.position.x / size.width
                    val cursor = if (abs(downFrac - scope.crosshairA) <= abs(downFrac - scope.crosshairB)) 0 else 1
                    while (true) {
                        val down = awaitPointerEvent().changes.filter { it.pressed }
                        if (down.size != 1) break
                        if (scope.showCrosshair) {
                            val frac = (down[0].position.x / size.width).coerceIn(0f, 1f)
                            controller.mutateScope { setCrosshair(cursor, frac) }
                        }
                    }
                }
            }
        ) {
            if (tick < 0L) return@Canvas
            val engine = controller.core.scopeEngine
            val config = controller.core.toEngineConfig(state)
            val window = config.windowSec
            // One column per pixel, so edges stay sharp.
            val columns = size.width.toInt().coerceIn(50, 1600)
            val newest = engine.computeWindowStart(config)
            val shifted = max(0.0, (newest ?: 0.0) - panDiv * config.timeDivSec)
            // Whole bins only, so the trace slides without shimmering.
            val bin = window / columns
            val start = floor(shifted / bin) * bin

            // The graticule travels with the signal: each vertical line is a fixed moment.
            val dots = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 3.dp.toPx()))
            val hair = 0.5.dp.toPx()
            var line = ceil(start / config.timeDivSec) * config.timeDivSec
            while (line <= start + window) {
                val x = ((line - start) / window).toFloat() * size.width
                drawLine(Lab2Colors.scopeGrid, Offset(x, 0f), Offset(x, size.height), hair, pathEffect = dots)
                line += config.timeDivSec
            }
            for (i in 0..8) {
                val y = size.height * i / 8f
                if (i == 4) drawLine(Lab2Colors.scopeAxis, Offset(0f, y), Offset(size.width, y), 0.8.dp.toPx())
                else drawLine(Lab2Colors.scopeGrid, Offset(0f, y), Offset(size.width, y), hair, pathEffect = dots)
            }
            if (state.showCrosshair) {
                for (frac in listOf(state.crosshairA, state.crosshairB)) {
                    val x = size.width * frac
                    drawLine(Lab2Colors.scopeTrigger, Offset(x, 0f), Offset(x, size.height), 0.8.dp.toPx())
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
                var previousY = 0f
                for (c in 0 until columns) {
                    if (!has[c]) continue
                    val x = c * size.width / columns
                    val a = yOf(low[c])
                    val b = yOf(high[c])
                    val fresh = last < 0 || c - last > columns / 10
                    if (fresh) previousY = a
                    // Enter each column at its nearer end so the line does not zigzag.
                    val near = if (abs(previousY - a) <= abs(previousY - b)) a else b
                    val far = if (near == a) b else a
                    if (fresh) path.moveTo(x, near) else path.lineTo(x, near)
                    if (abs(far - near) >= 1f) {
                        path.lineTo(x, far)
                        previousY = far
                    } else {
                        previousY = near
                    }
                    last = c
                }
                val color = Lab3TraceColors[ch.index]
                drawPath(path, color.copy(alpha = 0.12f), style = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(path, color, style = Stroke(1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

                val buffer = engine.buffers[ch.index]
                if (buffer.size > 0 && ch.coupling.name == "DC") {
                    val frac = ((buffer.latestTime() - start) / window).toFloat()
                    if (frac in 0f..1f) {
                        val v = buffer.valueAt(buffer.size - 1).toFloat()
                        drawCircle(color, 2.dp.toPx(), Offset(frac * size.width, yOf(if (ch.inverted) -v else v)))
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
