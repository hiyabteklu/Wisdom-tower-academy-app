package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wisdomtower.academy.data.lab.model.formatEngineering
import com.wisdomtower.academy.ui.lab2.Lab2Colors
import com.wisdomtower.academy.ui.lab2.Lab2ScopeState
import com.wisdomtower.academy.ui.lab2.Lab2SimController
import kotlin.math.abs
import kotlin.math.max

/** The oscilloscope pane: graph, readouts, two icons. */
@Composable
fun Lab3ScopePane(
    controller: Lab2SimController,
    state: Lab2ScopeState,
    tick: Long,
    onUserScaled: () -> Unit,
    onGraphBounds: (Rect) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.background(Lab2Colors.scopeChassis)) {
        Box(
            Modifier.fillMaxWidth().weight(1f).padding(horizontal = 6.dp)
                .onGloballyPositioned { onGraphBounds(it.boundsInRoot()) }
        ) {
            Lab3Graph(controller, state, tick, onUserScaled, Modifier.fillMaxSize())
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Lab3ScopeTable(controller, state, tick) }
            IconButton(onClick = { controller.mutateScope { setScopeVisible(false) } }) {
                Icon(Icons.Default.KeyboardArrowUp, "Hide scope", tint = Lab2Colors.scopeText)
            }
            IconButton(onClick = {
                controller.mutateScope {
                    for (i in 0..3) disconnectProbeTip(i)
                    setScopeVisible(false)
                }
            }) {
                Icon(Icons.Default.Close, "Close scope", tint = Lab2Colors.scopeText, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Lab3Graph(
    controller: Lab2SimController,
    state: Lab2ScopeState,
    tick: Long,
    onUserScaled: () -> Unit,
    modifier: Modifier
) {
    val latestUserScaled by rememberUpdatedState(onUserScaled)
    val connected = state.channels.filter { it.isConnected }
    val voltDiv = (connected.firstOrNull { it.index == state.activeChannel } ?: connected.firstOrNull())?.voltDiv ?: 2.0

    Box(modifier.background(Lab2Colors.scopeScreenBg)) {
        Canvas(
            Modifier.fillMaxSize().pointerInput(controller) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var base: Offset? = null
                    while (true) {
                        val event = awaitPointerEvent()
                        val down = event.changes.filter { it.pressed }
                        if (down.isEmpty()) break
                        if (down.size < 2) {
                            base = null
                            continue
                        }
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
            for (i in 0..10) {
                val x = size.width * i / 10f
                drawLine(Lab2Colors.scopeGrid, Offset(x, 0f), Offset(x, size.height))
            }
            for (i in 0..8) {
                val y = size.height * i / 8f
                val color = if (i == 4) Lab2Colors.scopeAxis else Lab2Colors.scopeGrid
                drawLine(color, Offset(0f, y), Offset(size.width, y), strokeWidth = if (i == 4) 2f else 1f)
            }

            val engine = controller.core.scopeEngine
            val config = controller.core.toEngineConfig(state)
            val start = engine.computeWindowStart(config) ?: return@Canvas
            val window = config.windowSec
            val columns = (size.width / 2f).toInt().coerceIn(50, 800)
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
                val color = Lab2Colors.traceColors[ch.index]
                drawPath(path, color, style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round))

                val buffer = engine.buffers[ch.index]
                if (buffer.size > 0 && ch.coupling.name == "DC") {
                    val frac = ((buffer.latestTime() - start) / window).toFloat()
                    if (frac in 0f..1f) {
                        val v = buffer.valueAt(buffer.size - 1).toFloat()
                        drawCircle(color, 4.dp.toPx(), Offset(frac * size.width, yOf(if (ch.inverted) -v else v)))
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
        Row(Modifier.align(Alignment.TopStart), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            connected.forEach { ch ->
                Text(
                    "CH${ch.index + 1}",
                    color = Lab2Colors.traceColors[ch.index],
                    fontSize = 12.sp,
                    fontWeight = if (ch.index == state.activeChannel) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier
                        .combinedClickable(
                            onClick = { controller.mutateScope { selectChannel(ch.index) } },
                            onLongClick = { controller.mutateScope { disconnectProbeTip(ch.index) } }
                        )
                        .padding(horizontal = 12.dp, vertical = 16.dp)
                )
            }
        }
        val top = formatEngineering(voltDiv * 4, "V")
        Text(top, color = Lab2Colors.scopeMuted, fontSize = 10.sp, modifier = Modifier.align(Alignment.TopEnd).padding(3.dp))
        Text("0 V", color = Lab2Colors.scopeMuted, fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterEnd).padding(3.dp))
        Text("-$top", color = Lab2Colors.scopeMuted, fontSize = 10.sp, modifier = Modifier.align(Alignment.BottomEnd).padding(3.dp))
        Text(
            formatEngineering(state.windowSec, "s"),
            color = Lab2Colors.scopeMuted,
            fontSize = 10.sp,
            modifier = Modifier.align(Alignment.BottomStart).padding(3.dp)
        )
    }
}
