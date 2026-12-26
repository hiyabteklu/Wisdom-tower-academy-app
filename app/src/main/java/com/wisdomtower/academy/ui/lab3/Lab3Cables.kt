package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.view.BoardViewport
import com.wisdomtower.academy.ui.lab2.Lab2Colors

/** A probe tip being dragged; [position] is relative to the board box. */
data class Lab3TipDrag(val channel: Int, val position: Offset)

/** Coax cables from the jacks under the graph to the probe tips. Takes no touches. */
@Composable
fun Lab3Cables(
    circuit: LabCircuit,
    viewport: BoardViewport,
    cameraTick: Int,
    probes: List<Pair<Int, PinRef>>,
    drag: Lab3TipDrag?,
    graph: Rect,
    board: Rect
) {
    var origin by remember { mutableStateOf(Offset.Zero) }
    Canvas(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }) {
        if (cameraTick < 0 || graph.isEmpty || board.isEmpty) return@Canvas
        for ((channel, ref) in probes) {
            val local = if (drag != null && drag.channel == channel) drag.position
            else lab3PinOffset(circuit, viewport, ref) ?: continue
            val inside = local.x in 0f..board.width && local.y in 0f..board.height
            val tip = board.topLeft - origin +
                Offset(local.x.coerceIn(0f, board.width), local.y.coerceIn(0f, board.height))
            val jack = Offset(graph.left + graph.width * (channel + 1) / 5f, graph.bottom) - origin
            val bend = ((tip.y - jack.y) * 0.5f).coerceAtLeast(0f)
            val cable = Path().apply {
                moveTo(jack.x, jack.y)
                cubicTo(jack.x, jack.y + bend, tip.x, tip.y - bend, tip.x, tip.y)
            }
            val color = Lab2Colors.traceColors[channel]
            drawPath(cable, Color(0xFF05080D), style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
            drawPath(cable, color, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            drawCircle(color, 5.dp.toPx(), jack)
            if (inside) {
                val point = Path().apply {
                    moveTo(tip.x, tip.y)
                    lineTo(tip.x - 6.dp.toPx(), tip.y - 14.dp.toPx())
                    lineTo(tip.x + 6.dp.toPx(), tip.y - 14.dp.toPx())
                    close()
                }
                drawPath(point, color)
                drawPath(point, Color(0xFF05080D), style = Stroke(1.dp.toPx()))
            }
        }
    }
}
