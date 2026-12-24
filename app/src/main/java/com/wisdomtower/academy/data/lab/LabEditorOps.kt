package com.wisdomtower.academy.data.lab

import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.model.LabSettings
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.model.Wire

/**
 * Pure Kotlin immutable editing operations and undo/redo history for [LabCircuit].
 * Tested directly on the JVM without Android dependencies.
 */
object LabEditorOps {
    fun nextPartId(circuit: LabCircuit, type: String): String {
        val prefix = PartCatalog.get(type)?.defaultPrefix ?: "P"
        val existing = circuit.parts.mapTo(HashSet()) { it.id }
        var n = 1
        while ("$prefix$n" in existing) n++
        return "$prefix$n"
    }

    fun nextWireId(circuit: LabCircuit): String {
        val existing = circuit.wires.mapTo(HashSet()) { it.id }
        var n = 1
        while ("W$n" in existing) n++
        return "W$n"
    }

    fun addPart(
        circuit: LabCircuit,
        type: String,
        x: Int,
        y: Int,
        rotation: Int = 0,
        id: String? = null,
        label: String = "",
        params: Map<String, Double> = emptyMap()
    ): Pair<LabCircuit, LabPart> {
        val partId = id ?: nextPartId(circuit, type)
        val part = PartCatalog.createPart(
            id = partId,
            type = type,
            x = x,
            y = y,
            rotation = rotation,
            label = label,
            overrides = params
        )
        return circuit.copy(parts = circuit.parts + part) to part
    }

    fun movePart(circuit: LabCircuit, partId: String, newX: Int, newY: Int): LabCircuit =
        circuit.copy(
            parts = circuit.parts.map { if (it.id == partId) it.copy(x = newX, y = newY) else it }
        )

    fun rotatePart(circuit: LabCircuit, partId: String, deltaDeg: Int = 90): LabCircuit =
        circuit.copy(
            parts = circuit.parts.map {
                if (it.id == partId) {
                    val rot = ((it.rotation + deltaDeg) % 360 + 360) % 360
                    it.copy(rotation = rot)
                } else {
                    it
                }
            }
        )

    fun deletePart(circuit: LabCircuit, partId: String): LabCircuit =
        circuit.copy(
            parts = circuit.parts.filterNot { it.id == partId },
            wires = circuit.wires.filterNot { it.from.partId == partId || it.to.partId == partId }
        )

    fun duplicatePart(circuit: LabCircuit, partId: String, offsetX: Int = 2, offsetY: Int = 2): Pair<LabCircuit, LabPart?> {
        val src = circuit.parts.firstOrNull { it.id == partId } ?: return circuit to null
        val newId = nextPartId(circuit, src.type)
        val copy = src.copy(id = newId, x = src.x + offsetX, y = src.y + offsetY)
        return circuit.copy(parts = circuit.parts + copy) to copy
    }

    fun updateParam(circuit: LabCircuit, partId: String, key: String, value: Double): LabCircuit {
        if (!value.isFinite()) return circuit
        val clamped = circuit.parts.firstOrNull { it.id == partId }
            ?.let { PartCatalog.get(it.type)?.paramDef(key) }
            ?.let { value.coerceIn(it.min, it.max) }
            ?: value
        return circuit.copy(
            parts = circuit.parts.map {
                if (it.id == partId) it.copy(params = it.params + (key to clamped)) else it
            }
        )
    }

    fun updateLabel(circuit: LabCircuit, partId: String, label: String): LabCircuit =
        circuit.copy(
            parts = circuit.parts.map { if (it.id == partId) it.copy(label = label.take(40)) else it }
        )

    fun togglePart(circuit: LabCircuit, partId: String): LabCircuit {
        val part = circuit.parts.firstOrNull { it.id == partId } ?: return circuit
        val key = when (part.type) {
            "spst_switch", "push_switch" -> "closed"
            "spdt_switch", "dpdt_switch" -> "pos"
            "logic_in" -> "state"
            else -> return circuit
        }
        val next = if (part.param(key, 0.0) >= 0.5) 0.0 else 1.0
        return updateParam(circuit, partId, key, next)
    }

    fun addWire(circuit: LabCircuit, from: PinRef, to: PinRef, id: String? = null): LabCircuit {
        if (from == to) return circuit
        val hasFrom = circuit.parts.any { it.id == from.partId }
        val hasTo = circuit.parts.any { it.id == to.partId }
        if (!hasFrom || !hasTo) return circuit
        val dup = circuit.wires.any { (it.from == from && it.to == to) || (it.from == to && it.to == from) }
        if (dup) return circuit
        val wire = Wire(id ?: nextWireId(circuit), from, to)
        return circuit.copy(wires = circuit.wires + wire)
    }

    /**
     * Taps an existing wire to split it at a new junction node at ([jx], [jy]) and connects [fromPin] to it.
     */
    fun addJunctionOnWire(
        circuit: LabCircuit,
        wireId: String,
        jx: Int,
        jy: Int,
        connectPin: PinRef? = null
    ): Pair<LabCircuit, LabPart?> {
        val wire = circuit.wires.firstOrNull { it.id == wireId } ?: return circuit to null
        val (withJ, jPart) = addPart(circuit, NodeBuilder.JUNCTION_TYPE, jx, jy)
        val jRef = PinRef(jPart.id, 0)
        var next = withJ.copy(wires = withJ.wires.filterNot { it.id == wireId })
        next = addWire(next, wire.from, jRef)
        next = addWire(next, jRef, wire.to)
        if (connectPin != null) {
            next = addWire(next, connectPin, jRef)
        }
        return next to jPart
    }

    fun deleteWire(circuit: LabCircuit, wireId: String): LabCircuit =
        circuit.copy(wires = circuit.wires.filterNot { it.id == wireId })

    fun flipPart(circuit: LabCircuit, partId: String): LabCircuit =
        circuit.copy(
            parts = circuit.parts.map { if (it.id == partId) it.copy(flipped = !it.flipped) else it }
        )

    fun updateWireColor(circuit: LabCircuit, wireId: String, color: String): LabCircuit =
        circuit.copy(
            wires = circuit.wires.map { if (it.id == wireId) it.copy(color = color) else it }
        )

    fun moveParts(circuit: LabCircuit, partIds: Set<String>, dx: Int, dy: Int): LabCircuit {
        if (partIds.isEmpty() || (dx == 0 && dy == 0)) return circuit
        return circuit.copy(
            parts = circuit.parts.map {
                if (it.id in partIds) it.copy(x = it.x + dx, y = it.y + dy) else it
            }
        )
    }

    fun deleteParts(circuit: LabCircuit, partIds: Set<String>): LabCircuit {
        if (partIds.isEmpty()) return circuit
        return circuit.copy(
            parts = circuit.parts.filterNot { it.id in partIds },
            wires = circuit.wires.filterNot { it.from.partId in partIds || it.to.partId in partIds }
        )
    }

    /** Align selected parts to their average X or Y coordinate (horizontal or vertical row). */
    fun alignParts(circuit: LabCircuit, partIds: Set<String>, horizontal: Boolean): LabCircuit {
        val selected = circuit.parts.filter { it.id in partIds }
        if (selected.size < 2) return circuit
        val target = if (horizontal) {
            (selected.sumOf { it.y } / selected.size.toDouble()).let { kotlin.math.round(it).toInt() }
        } else {
            (selected.sumOf { it.x } / selected.size.toDouble()).let { kotlin.math.round(it).toInt() }
        }
        return circuit.copy(
            parts = circuit.parts.map {
                if (it.id in partIds) {
                    if (horizontal) it.copy(y = target) else it.copy(x = target)
                } else it
            }
        )
    }

    fun updateSettings(circuit: LabCircuit, settings: LabSettings): LabCircuit =
        circuit.copy(settings = settings)
}

/** Bounded undo/redo stack for circuit edits (pure Kotlin). */
class LabUndoStack(private val maxHistory: Int = 60) {
    private val undoStack = ArrayDeque<LabCircuit>()
    private val redoStack = ArrayDeque<LabCircuit>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun push(previous: LabCircuit) {
        if (undoStack.size >= maxHistory) undoStack.removeFirst()
        undoStack.addLast(previous)
        redoStack.clear()
    }

    fun undo(current: LabCircuit): LabCircuit? {
        if (undoStack.isEmpty()) return null
        val prev = undoStack.removeLast()
        if (redoStack.size >= maxHistory) redoStack.removeFirst()
        redoStack.addLast(current)
        return prev
    }

    fun redo(current: LabCircuit): LabCircuit? {
        if (redoStack.isEmpty()) return null
        val next = redoStack.removeLast()
        if (undoStack.size >= maxHistory) undoStack.removeFirst()
        undoStack.addLast(current)
        return next
    }

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }
}
