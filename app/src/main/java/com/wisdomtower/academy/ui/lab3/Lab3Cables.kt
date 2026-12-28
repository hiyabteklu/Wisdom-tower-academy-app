package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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

/** A probe tip being dragged; [position] is relative to the board box. */
data class Lab3TipDrag(val channel: Int, val position: Offset)

private val Coax = Color(0xFF6E767E)
private val RedLead = Color(0xFFE53935)

/**
 * A thin lead plugged into each socket. A connected lead ends in a signal tip and a ground lead;
 * a detached one is parked beside its instrument. Takes no touches.
 */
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
        // Screen pixels for one panel unit at the current board zoom.
        val unit = viewport.cellPx / BENCH_CELL_DP / 2f

        /** Screen position of a point given in panel units on an instrument enlarged by [zoom]. */
        fun socket(instrument: Offset, zoom: Float, x: Int, y: Int) = Offset(
            viewport.gridToScreenX(instrument.x + zoom * x / 2f / BENCH_CELL_DP),
            viewport.gridToScreenY(instrument.y + zoom * (BENCH_HANDLE_DP + y / 2f) / BENCH_CELL_DP)
        )

        if (scopeShown) {
            val zoom = bench.scopeZoom
            // CH1 and CH2 always have a lead; CH3 and CH4 only while in use.
            for (channel in 0..3) {
                val ref = probes.firstOrNull { it.first == channel }?.second
                val tip = if (drag != null && drag.channel == channel) drag.position
                else ref?.let { lab3PinOffset(circuit, viewport, it) }
                val from = socket(bench.scope, zoom, SCOPE_JACK_X[channel], SCOPE_JACK_Y)
                val color = Lab3TraceColors[channel]
                if (tip != null) lead(from, tip, ground, unit * zoom, color)
                else if (channel < 2) {
                    parked(from, lab3ScopeRest(viewport, bench, channel), unit * zoom, color)
                }
            }
        }

        val source = lab3Source(circuit) ?: return@Canvas
        val zoom = bench.generatorZoom
        val from = socket(bench.generator, zoom, GEN_OUT_X, GEN_OUT_Y)
        val tip = if (drag != null && drag.channel == -1) drag.position
            else if (bench.genDetached) null
            else lab3ProbePin(circuit, source.id)?.let { lab3PinOffset(circuit, viewport, it) }
        if (tip != null) lead(from, tip, ground, unit * zoom, BenchGold)
        else parked(from, lab3GenRest(viewport, bench), unit * zoom, BenchGold)
    }
}

/** A lead at rest: it droops from its plug and its tip sits just outside the case at [rest]. */
private fun DrawScope.parked(socket: Offset, rest: Offset, unit: Float, band: Color) {
    val start = plug(socket, unit, band)
    val path = Path().apply {
        moveTo(start.x, start.y)
        cubicTo(start.x, start.y + 70f * unit, rest.x, rest.y + 110f * unit, rest.x, rest.y)
    }
    drawPath(path, Coax, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round))
    drawRoundRect(
        band,
        topLeft = Offset(rest.x - 9f * unit, rest.y - 34f * unit),
        size = Size(18f * unit, 36f * unit),
        cornerRadius = CornerRadius(7f * unit)
    )
    drawCircle(RedLead, 6f * unit, Offset(rest.x, rest.y - 38f * unit))
}

private fun DrawScope.curve(from: Offset, to: Offset, color: Color, width: Float) {
    val bend = (to.y - from.y) * 0.5f
    val path = Path().apply {
        moveTo(from.x, from.y)
        cubicTo(from.x, from.y + bend, to.x, to.y - bend, to.x, to.y)
    }
    drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round))
}

/** BNC plug seated on the socket at [at]; returns where the cable leaves it. */
private fun DrawScope.plug(at: Offset, unit: Float, band: Color): Offset {
    fun piece(top: Float, width: Float, height: Float, color: Color) = drawRoundRect(
        color,
        topLeft = Offset(at.x - width * unit / 2f, at.y + top * unit),
        size = Size(width * unit, height * unit),
        cornerRadius = CornerRadius(5f * unit)
    )
    drawCircle(Color(0xFF787D84), 23f * unit, at)
    drawCircle(Color(0xFFD5D8DD), 18f * unit, at)
    piece(0f, 30f, 30f, Color(0xFFAEB3BA))
    piece(24f, 34f, 8f, band)
    piece(30f, 26f, 24f, Color(0xFF22262B))
    return Offset(at.x, at.y + 52f * unit)
}

private fun DrawScope.lead(socket: Offset, tip: Offset, ground: Offset?, unit: Float, band: Color) {
    val start = plug(socket, unit, band)
    val split = start + (tip - start) * 0.75f
    curve(start, split, Coax, 1.8.dp.toPx())
    curve(split, tip, RedLead, 1.3.dp.toPx())
    if (ground != null) {
        curve(split, ground, Coax, 1.dp.toPx())
        drawCircle(Coax, 2.5.dp.toPx(), ground)
    }
    drawCircle(RedLead, 3.dp.toPx(), tip)
}
