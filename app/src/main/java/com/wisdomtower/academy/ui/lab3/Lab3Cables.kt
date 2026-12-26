package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.wisdomtower.academy.data.lab.NodeBuilder
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.view.BoardViewport
import com.wisdomtower.academy.ui.lab2.Lab2Colors

/** A probe tip being dragged; [position] is relative to the board box. */
data class Lab3TipDrag(val channel: Int, val position: Offset)

private val CoaxColor = Color(0xFF15181C)
private val CoaxEdge = Color(0xFF8A929A)
private val RedLead = Color(0xFFE53935)

/** Coax from each instrument jack, split into a red and a black lead. Takes no touches. */
@Composable
fun Lab3Cables(
    circuit: LabCircuit,
    viewport: BoardViewport,
    cameraTick: Int,
    probes: List<Pair<Int, PinRef>>,
    drag: Lab3TipDrag?,
    bench: Lab3BenchLayout,
    scopeShown: Boolean
) {
    Canvas(Modifier.fillMaxSize()) {
        if (cameraTick < 0) return@Canvas
        val ground = circuit.parts.firstOrNull { it.type == NodeBuilder.GROUND_TYPE }
            ?.let { lab3PinOffset(circuit, viewport, PinRef(it.id, 0)) }
        fun screen(cell: Offset) = Offset(viewport.gridToScreenX(cell.x), viewport.gridToScreenY(cell.y))
        val width = BENCH_WIDTH_DP / BENCH_CELL_DP

        if (scopeShown) {
            val bottom = (BENCH_SCOPE_HEIGHT_DP + BENCH_HANDLE_DP) / BENCH_CELL_DP
            for ((channel, ref) in probes) {
                val tip = if (drag != null && drag.channel == channel) drag.position
                else lab3PinOffset(circuit, viewport, ref) ?: continue
                val jack = screen(bench.scope + Offset(width * (channel + 1) / 5f, bottom))
                lead(jack, tip, ground, Lab2Colors.traceColors[channel])
            }
        }

        val source = lab3Source(circuit) ?: return@Canvas
        val pin: PinRef? = lab3ProbePin(circuit, source.id)
        val tip = pin?.let { lab3PinOffset(circuit, viewport, it) } ?: return@Canvas
        val bottom = (bench.generatorHeightDp + BENCH_HANDLE_DP) / BENCH_CELL_DP
        lead(screen(bench.generator + Offset(width / 2f, bottom)), tip, ground, BenchGold)
    }
}

private fun DrawScope.curve(from: Offset, to: Offset, color: Color, width: Float) {
    val bend = (to.y - from.y) * 0.5f
    val path = Path().apply {
        moveTo(from.x, from.y)
        cubicTo(from.x, from.y + bend, to.x, to.y - bend, to.x, to.y)
    }
    drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round))
}

private fun DrawScope.lead(jack: Offset, tip: Offset, ground: Offset?, band: Color) {
    val split = jack + (tip - jack) * 0.65f
    curve(jack, split, CoaxEdge, 7.dp.toPx())
    curve(jack, split, CoaxColor, 5.dp.toPx())
    curve(split, tip, RedLead, 3.dp.toPx())
    if (ground != null) {
        curve(split, ground, CoaxEdge, 4.dp.toPx())
        curve(split, ground, CoaxColor, 2.5.dp.toPx())
        drawCircle(CoaxEdge, 6.dp.toPx(), ground)
        drawCircle(CoaxColor, 4.5.dp.toPx(), ground)
    }
    drawCircle(band, 5.dp.toPx(), jack)
    drawCircle(band, 5.dp.toPx(), split)
    drawCircle(RedLead, 6.dp.toPx(), tip)
}
