package com.wisdomtower.academy.ui.lab3

import androidx.compose.ui.geometry.Offset
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.model.pinGridPos
import com.wisdomtower.academy.data.lab.view.BoardViewport
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** What lies under a finger. */
sealed interface Lab3Hit {
    data class Pin(val ref: PinRef) : Lab3Hit
    data class Part(val id: String) : Lab3Hit
    data class Wire(val id: String, val gx: Int, val gy: Int) : Lab3Hit
    data class Empty(val gx: Int, val gy: Int) : Lab3Hit
}

/** Screen position of a pin, relative to the board box. */
fun lab3PinOffset(circuit: LabCircuit, viewport: BoardViewport, ref: PinRef): Offset? {
    val part = circuit.parts.firstOrNull { it.id == ref.partId } ?: return null
    val pin = PartCatalog.get(part.type)?.pins?.firstOrNull { it.index == ref.pin } ?: return null
    val (px, py) = pinGridPos(part, pin)
    return Offset(viewport.gridToScreenX(px.toFloat()), viewport.gridToScreenY(py.toFloat()))
}

private fun segmentDistance(p: Offset, a: Offset, b: Offset): Float {
    val ab = b - a
    val len = ab.x * ab.x + ab.y * ab.y
    val t = if (len <= 0f) 0f else (((p.x - a.x) * ab.x + (p.y - a.y) * ab.y) / len).coerceIn(0f, 1f)
    return (p - Offset(a.x + ab.x * t, a.y + ab.y * t)).getDistance()
}

/**
 * Part bodies win over pins, except right on top of a pin dot.
 *
 * The old rule gave pins a radius of up to 22 dp. On a zoomed-out board the two pins of a small
 * part sit closer together than that, so the pin zones swallowed the whole body and every tap
 * started a wire instead of selecting the component. Now a pin only wins inside a small zone
 * around its dot (about 40% of a grid cell, never more than 12 dp and never less than 8 dp),
 * and everywhere else on the part's body the component is selected.
 * [routes] are in grid units.
 */
fun lab3HitTest(
    circuit: LabCircuit,
    viewport: BoardViewport,
    routes: Map<String, List<Offset>>,
    at: Offset,
    density: Float
): Lab3Hit {
    val cell = viewport.cellPx

    // 1. Tight pin zone: only a tap right on the pin dot starts wiring.
    var tightPin: PinRef? = null
    var tightDistance = (cell * 0.4f).coerceIn(8f * density, 12f * density)
    for (part in circuit.parts) {
        val def = PartCatalog.get(part.type) ?: continue
        for (pin in def.pins) {
            val ref = PinRef(part.id, pin.index)
            val pos = lab3PinOffset(circuit, viewport, ref) ?: continue
            val d = (pos - at).getDistance()
            if (d <= tightDistance) {
                tightDistance = d
                tightPin = ref
            }
        }
    }
    tightPin?.let { return Lab3Hit.Pin(it) }

    // 2. Part bodies (front-most first). The touch box is never smaller than 22 dp each way.
    for (part in circuit.parts.asReversed()) {
        val def = PartCatalog.get(part.type) ?: continue
        val turned = ((part.rotation % 180) + 180) % 180 == 90
        val halfW = (if (turned) def.heightCells else def.widthCells) * 0.5f * cell
        val halfH = (if (turned) def.widthCells else def.heightCells) * 0.5f * cell
        val dx = abs(at.x - viewport.gridToScreenX(part.x.toFloat()))
        val dy = abs(at.y - viewport.gridToScreenY(part.y.toFloat()))
        if (dx <= max(halfW, 22f * density) && dy <= max(halfH, 22f * density)) return Lab3Hit.Part(part.id)
    }

    // 3. Wider pin zone, used only when no part body is under the finger (easier wiring from empty space).
    var widePin: PinRef? = null
    var wideDistance = min(22f * density, max(cell * 0.9f, 14f * density))
    for (part in circuit.parts) {
        val def = PartCatalog.get(part.type) ?: continue
        for (pin in def.pins) {
            val ref = PinRef(part.id, pin.index)
            val pos = lab3PinOffset(circuit, viewport, ref) ?: continue
            val d = (pos - at).getDistance()
            if (d <= wideDistance) {
                wideDistance = d
                widePin = ref
            }
        }
    }
    widePin?.let { return Lab3Hit.Pin(it) }

    val gx = viewport.screenToGridX(at.x).roundToInt()
    val gy = viewport.screenToGridY(at.y).roundToInt()
    for (wire in circuit.wires) {
        val points = routes[wire.id] ?: continue
        for (i in 1 until points.size) {
            val a = Offset(viewport.gridToScreenX(points[i - 1].x), viewport.gridToScreenY(points[i - 1].y))
            val b = Offset(viewport.gridToScreenX(points[i].x), viewport.gridToScreenY(points[i].y))
            if (segmentDistance(at, a, b) <= 16f * density) return Lab3Hit.Wire(wire.id, gx, gy)
        }
    }
    return Lab3Hit.Empty(gx, gy)
}
