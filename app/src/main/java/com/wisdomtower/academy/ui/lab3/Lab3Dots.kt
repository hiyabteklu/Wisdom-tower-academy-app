package com.wisdomtower.academy.ui.lab3

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.wisdomtower.academy.data.lab.NodeBuilder
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.model.pinGridPos
import com.wisdomtower.academy.data.lab.view.BoardViewport
import com.wisdomtower.academy.ui.lab2.Lab2Colors
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sign

private const val MIN_AMPS = 1e-7

/** Moving-dot positions. Offsets are in grid cells and only advance while running. */
class Lab3Dots {
    var tick by mutableIntStateOf(0)
        private set
    var wireCurrents: Map<String, Double> = emptyMap()
        private set
    var partCurrents: Map<String, Double> = emptyMap()
        private set
    private val offsets = HashMap<String, Float>()
    private var lastNs = 0L
    private var lastCircuit: LabCircuit? = null

    fun advance(ns: Long, circuit: LabCircuit, running: Boolean, currents: Map<String, Double>) {
        val dt = if (lastNs == 0L) 0f else ((ns - lastNs) / 1e9f).coerceIn(0f, 0.05f)
        lastNs = ns
        if (currents !== partCurrents || circuit !== lastCircuit) {
            partCurrents = currents
            lastCircuit = circuit
            wireCurrents = Lab3WireCurrents.compute(circuit, currents)
            tick++
        }
        if (!running) return
        for ((id, i) in wireCurrents) move("w:$id", i, dt)
        for ((id, i) in partCurrents) move("p:$id", i, dt)
        tick++
    }

    private fun move(key: String, amps: Double, dt: Float) {
        val next = (offsets[key] ?: 0f) + speed(amps) * dt
        offsets[key] = ((next % 1f) + 1f) % 1f
    }

    private fun speed(amps: Double): Float {
        if (!amps.isFinite() || abs(amps) < MIN_AMPS) return 0f
        val size = (0.45 * log10(abs(amps) / MIN_AMPS)).coerceIn(0.3, 2.2)
        return (sign(amps) * size).toFloat()
    }

    fun offset(key: String): Float = offsets[key] ?: 0f
}

private fun gridPin(circuit: LabCircuit, ref: PinRef): Offset? {
    val part = circuit.parts.firstOrNull { it.id == ref.partId } ?: return null
    val pin = PartCatalog.get(part.type)?.pins?.firstOrNull { it.index == ref.pin } ?: return null
    val (x, y) = pinGridPos(part, pin)
    return Offset(x.toFloat(), y.toFloat())
}

/** One dot per grid cell along [points] (grid units), shifted by [offset]. */
private fun DrawScope.dotsAlong(viewport: BoardViewport, points: List<Offset>, offset: Float) {
    val radius = (viewport.cellPx * 0.09f).coerceIn(2f, 5f)
    var next = offset
    for (i in 1 until points.size) {
        val a = points[i - 1]
        val b = points[i]
        val length = (b - a).getDistance()
        while (next <= length && length > 0f) {
            val at = a + (b - a) * (next / length)
            drawCircle(
                Lab2Colors.gold, radius,
                Offset(viewport.gridToScreenX(at.x), viewport.gridToScreenY(at.y))
            )
            next += 1f
        }
        next -= length
    }
}

fun DrawScope.lab3DrawDots(
    circuit: LabCircuit,
    viewport: BoardViewport,
    routes: Map<String, List<Offset>>,
    dots: Lab3Dots
) {
    for (wire in circuit.wires) {
        val amps = dots.wireCurrents[wire.id] ?: continue
        if (abs(amps) < MIN_AMPS) continue
        val route = routes[wire.id] ?: continue
        if (route.size < 2) continue
        // Make the path run from `wire.from`, whichever way the router built it.
        val from = gridPin(circuit, wire.from)
        val reversed = from != null &&
            (route.last() - from).getDistance() < (route.first() - from).getDistance()
        dotsAlong(viewport, if (reversed) route.asReversed() else route, dots.offset("w:${wire.id}"))
    }
    for (part in circuit.parts) {
        if (part.type == NodeBuilder.GROUND_TYPE) continue
        val pins = PartCatalog.get(part.type)?.pins ?: continue
        if (pins.size != 2) continue
        val amps = dots.partCurrents[part.id] ?: continue
        if (abs(amps) < MIN_AMPS) continue
        val a = gridPin(circuit, PinRef(part.id, pins[0].index)) ?: continue
        val b = gridPin(circuit, PinRef(part.id, pins[1].index)) ?: continue
        val path = if (Lab3WireCurrents.isSource(part.type)) listOf(b, a) else listOf(a, b)
        dotsAlong(viewport, path, dots.offset("p:${part.id}"))
    }
}
