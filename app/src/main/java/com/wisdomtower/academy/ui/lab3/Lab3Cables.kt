package com.wisdomtower.academy.ui.lab3

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.wisdomtower.academy.data.lab.NodeBuilder
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.view.BoardViewport
import kotlin.math.max
import kotlin.math.min

/** A scope probe tip being dragged; [position] is relative to the board box. */
data class Lab3TipDrag(val channel: Int, val position: Offset, val isGround: Boolean = false)

/** A function generator probe tip being dragged; [position] is relative to the board box. */
data class Lab3GenTipDrag(val isSignal: Boolean, val position: Offset)

private val Coax = Color(0xFF6E767E)
private val RedLead = Color(0xFFE53935)
private val BlackLead = Color(0xFF202226)
private val MetalTip = Color(0xFFC9CDD3)

/** Distance from point [p] to line segment [a]-[b]. */
internal fun lab3SegmentDistance(p: Offset, a: Offset, b: Offset): Float {
    val ab = b - a
    val lenSq = ab.x * ab.x + ab.y * ab.y
    val t = if (lenSq <= 0f) 0f else (((p.x - a.x) * ab.x + (p.y - a.y) * ab.y) / lenSq).coerceIn(0f, 1f)
    val proj = Offset(a.x + ab.x * t, a.y + ab.y * t)
    return (p - proj).getDistance()
}

/** Screen position of a point given in panel units on an instrument enlarged by [zoom]. */
private fun panelSocket(viewport: BoardViewport, instrument: Offset, zoom: Float, x: Int, y: Int) = Offset(
    viewport.gridToScreenX(instrument.x + zoom * x / 2f / BENCH_CELL_DP),
    viewport.gridToScreenY(instrument.y + zoom * (BENCH_HANDLE_DP + y / 2f) / BENCH_CELL_DP)
)

/** Returns the tail end of a long multimeter-style probe body ending at [tip]. */
internal fun lab3ProbeTail(tip: Offset, unit: Float): Offset =
    tip - Offset(0f, max(175f * unit, 44f))

/** Draws a long, easy-to-grab multimeter-style probe body with a metal point. */
internal fun DrawScope.drawProbeBody(
    tip: Offset,
    unit: Float,
    bodyColor: Color,
    bandColor: Color
) {
    val needleLen = max(55f * unit, 13f)
    val bodyLen = max(175f * unit, 44f)
    val bodyWidth = max(44f * unit, 11f)
    val needleWidth = max(12f * unit, 3f)
    val collar = tip - Offset(0f, needleLen)
    val tail = tip - Offset(0f, bodyLen)
    // Metal needle point
    drawLine(MetalTip, collar, tip, needleWidth, StrokeCap.Round)
    // Insulated probe body
    drawLine(bodyColor, tail, collar, bodyWidth, StrokeCap.Round)
    // Colored identification ring near the grip
    drawLine(
        bandColor,
        collar - Offset(0f, (bodyLen - needleLen) * 0.25f),
        collar - Offset(0f, (bodyLen - needleLen) * 0.08f),
        bodyWidth * 1.06f,
        StrokeCap.Butt
    )
    // Subtle specular highlight along handle
    drawLine(
        Color.White.copy(alpha = 0.22f),
        tail + Offset(-bodyWidth * 0.2f, bodyWidth * 0.3f),
        collar + Offset(-bodyWidth * 0.2f, -bodyWidth * 0.2f),
        max(bodyWidth * 0.14f, 1.2f),
        StrokeCap.Round
    )
}

/** BNC plug seated on the socket at [at]; returns where the cable leaves it. */
private fun DrawScope.drawBncPlug(at: Offset, unit: Float, band: Color): Offset {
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

private fun DrawScope.drawLeadCurve(from: Offset, to: Offset, color: Color, width: Float) {
    val bend = maxOf((to.y - from.y) * 0.45f, 30f)
    val path = Path().apply {
        moveTo(from.x, from.y)
        cubicTo(from.x, from.y + bend, to.x, to.y - bend, to.x, to.y)
    }
    drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round))
}

/**
 * Oscilloscope leads in the oscilloscope's own z-layer.
 * Both signal and ground probes are long multimeter-style handles with >= 48 dp grab targets.
 * Handles its own pointer hits so tips hidden beneath a higher instrument cannot be grabbed,
 * while visible tips lying over a lower instrument can always be grabbed.
 */
@Composable
fun Lab3ScopeLeads(
    circuit: LabCircuit,
    viewport: BoardViewport,
    cameraTick: Int,
    probes: List<Pair<Int, PinRef>>,
    groundProbes: List<Pair<Int, PinRef?>>,
    drag: Lab3TipDrag?,
    bench: Lab3BenchLayout,
    onFront: () -> Unit,
    onDragChange: (Lab3TipDrag?) -> Unit,
    onDropSignal: (channel: Int, position: Offset) -> Unit,
    onDropGround: (channel: Int, position: Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density
    val latestCircuit by rememberUpdatedState(circuit)
    val latestProbes by rememberUpdatedState(probes)
    val latestGrounds by rememberUpdatedState(groundProbes)
    val latestFront by rememberUpdatedState(onFront)
    val latestDragChange by rememberUpdatedState(onDragChange)
    val latestDropSignal by rememberUpdatedState(onDropSignal)
    val latestDropGround by rememberUpdatedState(onDropGround)

    fun probeUnit() = bench.scopeZoom * viewport.cellPx / BENCH_CELL_DP / 2f

    fun signalTipPos(ch: Int, cur: LabCircuit): Offset {
        val ref = latestProbes.firstOrNull { it.first == ch }?.second
        return ref?.let { lab3PinOffset(cur, viewport, it) }
            ?: lab3ScopeRest(viewport, bench, ch)
    }

    fun groundTipPos(ch: Int, cur: LabCircuit): Offset {
        val ref = latestGrounds.firstOrNull { it.first == ch }?.second
        return ref?.let { lab3PinOffset(cur, viewport, it) }
            ?: lab3ScopeGndRest(viewport, bench, ch)
    }

    fun activeChannels(): List<Int> {
        val out = mutableListOf(0, 1)
        for (ch in 2..3) {
            if (latestProbes.any { it.first == ch }) out += ch
        }
        return out
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(viewport, bench) {
                val grabRadius = 26f * density // >= 48 dp touch target across the whole probe body
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val cur = latestCircuit
                    val unit = probeUnit()
                    val channels = activeChannels()
                    // Hit-test signal & ground probe bodies (closest wins).
                    var bestCh = -1
                    var bestGnd = false
                    var bestDist = grabRadius
                    for (ch in channels) {
                        val sTip = signalTipPos(ch, cur)
                        val sTail = lab3ProbeTail(sTip, unit)
                        val sDist = lab3SegmentDistance(down.position, sTip, sTail)
                        if (sDist <= bestDist) {
                            bestDist = sDist
                            bestCh = ch
                            bestGnd = false
                        }
                        val gTip = groundTipPos(ch, cur)
                        val gTail = lab3ProbeTail(gTip, unit)
                        val gDist = lab3SegmentDistance(down.position, gTip, gTail)
                        if (gDist <= bestDist) {
                            bestDist = gDist
                            bestCh = ch
                            bestGnd = true
                        }
                    }
                    if (bestCh < 0) return@awaitEachGesture
                    // Grabbed a visible scope probe: bring the scope layer to front and consume.
                    down.consume()
                    latestFront()
                    var lastPos = down.position
                    latestDragChange(Lab3TipDrag(bestCh, lastPos, bestGnd))
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            lastPos = change.position
                            latestDragChange(Lab3TipDrag(bestCh, lastPos, bestGnd))
                            change.consume()
                        }
                    } finally {
                        latestDragChange(null)
                    }
                    if (bestGnd) latestDropGround(bestCh, lastPos)
                    else latestDropSignal(bestCh, lastPos)
                }
            }
    ) {
        if (cameraTick < 0) return@Canvas
        val unit = probeUnit()
        val cableW = max(2.dp.toPx(), 10f * unit)
        val channels = buildList {
            add(0); add(1)
            for (ch in 2..3) if (probes.any { it.first == ch }) add(ch)
        }
        val defaultGnd = circuit.parts.firstOrNull { it.type == NodeBuilder.GROUND_TYPE }
            ?.let { lab3PinOffset(circuit, viewport, PinRef(it.id, 0)) }
        for (ch in channels) {
            val from = panelSocket(viewport, bench.scope, bench.scopeZoom, SCOPE_JACK_X[ch], SCOPE_JACK_Y)
            val color = Lab3TraceColors[ch]
            val start = drawBncPlug(from, unit, color)
            val sRef = probes.firstOrNull { it.first == ch }?.second
            val gRef = groundProbes.firstOrNull { it.first == ch }?.second
            val sTip = if (drag != null && drag.channel == ch && !drag.isGround) drag.position
            else sRef?.let { lab3PinOffset(circuit, viewport, it) } ?: lab3ScopeRest(viewport, bench, ch)
            val gTip = if (drag != null && drag.channel == ch && drag.isGround) drag.position
            else gRef?.let { lab3PinOffset(circuit, viewport, it) }
                ?: (if (sRef != null && defaultGnd != null) defaultGnd else lab3ScopeGndRest(viewport, bench, ch))

            val sTail = lab3ProbeTail(sTip, unit)
            val gTail = lab3ProbeTail(gTip, unit)
            val split = Offset((start.x + sTail.x) * 0.5f, max(start.y + 40f * unit, (start.y + min(sTail.y, gTail.y)) * 0.5f))
            drawLeadCurve(start, split, Coax, cableW)
            drawLeadCurve(split, sTail, color, cableW * 0.9f)
            drawLeadCurve(split, gTail, BlackLead, cableW * 0.85f)
            drawProbeBody(gTip, unit, BlackLead, Color(0xFF8A9199))
            drawProbeBody(sTip, unit, color, color.copy(alpha = 0.7f))
        }
    }
}

/**
 * Function generator leads in the generator's own z-layer.
 * Always present even when the circuit contains no built-in signal source.
 * Red signal tip and black ground tip can each be dragged onto any pin or wire, or parked apart.
 */
@Composable
fun Lab3GenLeads(
    circuit: LabCircuit,
    viewport: BoardViewport,
    cameraTick: Int,
    bench: Lab3BenchLayout,
    drag: Lab3GenTipDrag?,
    onFront: () -> Unit,
    onDragChange: (Lab3GenTipDrag?) -> Unit,
    onDropTip: (isSignal: Boolean, position: Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density
    val latestCircuit by rememberUpdatedState(circuit)
    val latestFront by rememberUpdatedState(onFront)
    val latestDragChange by rememberUpdatedState(onDragChange)
    val latestDropTip by rememberUpdatedState(onDropTip)

    fun probeUnit() = bench.generatorZoom * viewport.cellPx / BENCH_CELL_DP / 2f

    fun tipPos(isSignal: Boolean, cur: LabCircuit): Offset {
        val ref = if (isSignal) bench.genSigPin else bench.genGndPin
        return ref?.let { lab3PinOffset(cur, viewport, it) }
            ?: if (isSignal) lab3GenRest(viewport, bench) else lab3GenGndRest(viewport, bench)
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(viewport, bench) {
                val grabRadius = 26f * density
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val cur = latestCircuit
                    val unit = probeUnit()
                    val sTip = tipPos(true, cur)
                    val sDist = lab3SegmentDistance(down.position, sTip, lab3ProbeTail(sTip, unit))
                    val gTip = tipPos(false, cur)
                    val gDist = lab3SegmentDistance(down.position, gTip, lab3ProbeTail(gTip, unit))
                    val hitSignal: Boolean? = when {
                        sDist <= grabRadius && sDist <= gDist -> true
                        gDist <= grabRadius -> false
                        else -> null
                    }
                    if (hitSignal == null) return@awaitEachGesture
                    down.consume()
                    latestFront()
                    var lastPos = down.position
                    latestDragChange(Lab3GenTipDrag(hitSignal, lastPos))
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            lastPos = change.position
                            latestDragChange(Lab3GenTipDrag(hitSignal, lastPos))
                            change.consume()
                        }
                    } finally {
                        latestDragChange(null)
                    }
                    latestDropTip(hitSignal, lastPos)
                }
            }
    ) {
        if (cameraTick < 0) return@Canvas
        val unit = probeUnit()
        val cableW = max(2.dp.toPx(), 10f * unit)
        val from = panelSocket(viewport, bench.generator, bench.generatorZoom, GEN_OUT_X, GEN_OUT_Y)
        val start = drawBncPlug(from, unit, BenchGold)

        val sTip = if (drag != null && drag.isSignal) drag.position else tipPos(true, circuit)
        val gTip = if (drag != null && !drag.isSignal) drag.position else tipPos(false, circuit)
        val sTail = lab3ProbeTail(sTip, unit)
        val gTail = lab3ProbeTail(gTip, unit)
        val split = Offset((start.x + (sTail.x + gTail.x) * 0.5f) * 0.5f, max(start.y + 40f * unit, (start.y + min(sTail.y, gTail.y)) * 0.5f))

        drawLeadCurve(start, split, Coax, cableW)
        drawLeadCurve(split, sTail, RedLead, cableW * 0.9f)
        drawLeadCurve(split, gTail, BlackLead, cableW * 0.85f)
        drawProbeBody(gTip, unit, BlackLead, Color(0xFF8A9199))
        drawProbeBody(sTip, unit, RedLead, BenchGold)
    }
}
