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
        if (circuit.parts.any { it.id == partId && it.x == newX && it.y == newY }) circuit else circuit.copy(
            parts = circuit.parts.map { if (it.id == partId) it.copy(x = newX, y = newY) else it },
            wires = circuit.wires.map {
                if (it.from.partId == partId || it.to.partId == partId) it.copy(via = emptyList()) else it
            }
        )

    private fun anchorPartWires(circuit: LabCircuit, partId: String): Pair<List<LabPart>, List<Wire>>? {
        val target = circuit.parts.firstOrNull { it.id == partId } ?: return null
        val def = PartCatalog.get(target.type) ?: return null
        val hasAttachedWire = circuit.wires.any { it.from.partId == partId || it.to.partId == partId }
        if (!hasAttachedWire) return null

        val pinToAnchor = HashMap<Int, PinRef>()
        val parts = circuit.parts.toMutableList()
        val existingIds = parts.mapTo(HashSet()) { it.id }

        fun allocJunctionId(): String {
            var n = 1
            while ("J$n" in existingIds) n++
            val id = "J$n"
            existingIds.add(id)
            return id
        }

        fun anchorFor(pinIndex: Int) {
            if (pinIndex in pinToAnchor) return
            val pinDef = def.pins.firstOrNull { it.index == pinIndex } ?: def.pins.firstOrNull() ?: return
            val (gx, gy) = com.wisdomtower.academy.data.lab.model.pinGridPos(target, pinDef)
            val existingJ = parts.firstOrNull { it.type == NodeBuilder.JUNCTION_TYPE && it.x == gx && it.y == gy }
            if (existingJ != null) {
                pinToAnchor[pinIndex] = PinRef(existingJ.id, 0)
            } else {
                val jId = allocJunctionId()
                parts.add(PartCatalog.createPart(id = jId, type = NodeBuilder.JUNCTION_TYPE, x = gx, y = gy))
                pinToAnchor[pinIndex] = PinRef(jId, 0)
            }
        }

        for (w in circuit.wires) {
            if (w.from.partId == partId) anchorFor(w.from.pin)
            if (w.to.partId == partId) anchorFor(w.to.pin)
        }

        val wires = circuit.wires.map { w ->
            val newFrom = if (w.from.partId == partId) pinToAnchor[w.from.pin] ?: w.from else w.from
            val newTo = if (w.to.partId == partId) pinToAnchor[w.to.pin] ?: w.to else w.to
            if (newFrom != w.from || newTo != w.to) w.copy(from = newFrom, to = newTo) else w
        }.filterNot { it.from == it.to }

        return parts to wires
    }

    /**
     * Disconnects [partId] from its attached wires (leaving existing wires anchored in place
     * at junction dots at the old pin positions), then rotates it around its own centre.
     * Single immutable circuit update so one Undo restores everything.
     */
    fun rotatePart(circuit: LabCircuit, partId: String, deltaDeg: Int = 90): LabCircuit {
        val target = circuit.parts.firstOrNull { it.id == partId } ?: return circuit
        val anchored = if (target.type != NodeBuilder.JUNCTION_TYPE) anchorPartWires(circuit, partId) else null
        val baseParts = anchored?.first ?: circuit.parts
        val nextWires = anchored?.second ?: circuit.wires
        return circuit.copy(
            parts = baseParts.map {
                if (it.id == partId) {
                    val rot = ((it.rotation + deltaDeg) % 360 + 360) % 360
                    it.copy(rotation = rot)
                } else {
                    it
                }
            },
            wires = nextWires
        )
    }

    /**
     * Deletes ONLY the specified component and preserves every wire around it.
     * Any wire endpoint that sat on a pin of the deleted component is anchored to a
     * junction dot at that exact pin grid coordinate so jumper wires stay in place
     * on the board just like pulling a real component out of a breadboard.
     */
    fun deletePart(circuit: LabCircuit, partId: String): LabCircuit {
        val target = circuit.parts.firstOrNull { it.id == partId } ?: return circuit
        if (target.type == NodeBuilder.JUNCTION_TYPE) return deleteJunction(circuit, partId)
        // Freeze every wire's current shape before the part (a routing obstacle) disappears.
        val shapes = com.wisdomtower.academy.data.lab.route.WireRouter.routeAll(circuit).first
        val kept = circuit.copy(wires = circuit.wires.map { w ->
            w.copy(via = shapes[w.id].orEmpty().drop(1).dropLast(1).map { it.x to it.y })
        })
        val anchored = anchorPartWires(kept, partId)
        if (anchored == null) {
            return kept.copy(parts = circuit.parts.filterNot { it.id == partId })
        }
        return circuit.copy(
            parts = anchored.first.filterNot { it.id == partId },
            wires = anchored.second
        )
    }

    /** Deletes multiple parts in one atomic circuit update (one Undo step). */
    fun deleteParts(circuit: LabCircuit, partIds: Set<String>): LabCircuit {
        var next = circuit
        for (id in partIds) {
            next = deletePart(next, id)
        }
        return next
    }

    /**
     * Replaces [partId] with [newType] at the exact same position, rotation, and label,
     * preserving compatible wires (by pin index) and anchoring unmatched pins to junction dots
     * at their old positions. Single immutable update so one Undo restores everything.
     */
    fun replacePart(circuit: LabCircuit, partId: String, newType: String): Pair<LabCircuit, LabPart?> {
        val old = circuit.parts.firstOrNull { it.id == partId } ?: return circuit to null
        val oldDef = PartCatalog.get(old.type) ?: return circuit to null
        val newDef = PartCatalog.get(newType) ?: return circuit to null
        if (old.type == newType) return circuit to old

        val newPinIndices = newDef.pins.mapTo(HashSet()) { it.index }
        val keptParams = HashMap<String, Double>()
        for (pDef in newDef.params) {
            val prevVal = old.params[pDef.key]
            keptParams[pDef.key] = if (prevVal != null && prevVal.isFinite()) {
                prevVal.coerceIn(pDef.min, pDef.max)
            } else {
                pDef.defaultValue
            }
        }
        val newId = nextPartId(circuit.copy(parts = circuit.parts.filterNot { it.id == partId }), newType)
        val replacement = PartCatalog.createPart(
            id = newId,
            type = newType,
            x = old.x,
            y = old.y,
            rotation = old.rotation,
            label = old.label,
            overrides = keptParams
        )

        val parts = circuit.parts.map { if (it.id == partId) replacement else it }.toMutableList()
        val existingIds = parts.mapTo(HashSet()) { it.id }
        val missingPinAnchors = HashMap<Int, PinRef>()

        fun anchorMissing(pinIndex: Int): PinRef? {
            missingPinAnchors[pinIndex]?.let { return it }
            val pinDef = oldDef.pins.firstOrNull { it.index == pinIndex } ?: return null
            val (gx, gy) = com.wisdomtower.academy.data.lab.model.pinGridPos(old, pinDef)
            val existingJ = parts.firstOrNull { it.type == NodeBuilder.JUNCTION_TYPE && it.x == gx && it.y == gy }
            val ref = if (existingJ != null) {
                PinRef(existingJ.id, 0)
            } else {
                var n = 1
                while ("J$n" in existingIds) n++
                val jId = "J$n"
                existingIds.add(jId)
                parts.add(PartCatalog.createPart(id = jId, type = NodeBuilder.JUNCTION_TYPE, x = gx, y = gy))
                PinRef(jId, 0)
            }
            missingPinAnchors[pinIndex] = ref
            return ref
        }

        val wires = circuit.wires.map { w ->
            val nf = if (w.from.partId == partId) {
                if (w.from.pin in newPinIndices) PinRef(newId, w.from.pin)
                else anchorMissing(w.from.pin) ?: w.from
            } else w.from
            val nt = if (w.to.partId == partId) {
                if (w.to.pin in newPinIndices) PinRef(newId, w.to.pin)
                else anchorMissing(w.to.pin) ?: w.to
            } else w.to
            if (nf != w.from || nt != w.to) w.copy(from = nf, to = nt) else w
        }.filterNot { it.from == it.to }

        return circuit.copy(parts = parts, wires = wires) to replacement
    }

    fun duplicatePart(circuit: LabCircuit, partId: String, offsetX: Int = 2, offsetY: Int = 2): Pair<LabCircuit, LabPart?> {
        val src = circuit.parts.firstOrNull { it.id == partId } ?: return circuit to null
        val newId = nextPartId(circuit, src.type)
        val copy = src.copy(id = newId, x = src.x + offsetX, y = src.y + offsetY)
        return circuit.copy(parts = circuit.parts + copy) to copy
    }

    /** Duplicates multiple parts with their values into non-overlapping free positions (one Undo step). */
    fun duplicateParts(
        circuit: LabCircuit,
        partIds: Set<String>,
        findSpot: (LabCircuit, String, Int, Int) -> Pair<Int, Int>
    ): Pair<LabCircuit, List<String>> {
        var next = circuit
        val created = ArrayList<String>()
        for (id in partIds) {
            val src = circuit.parts.firstOrNull { it.id == id } ?: continue
            if (src.type == NodeBuilder.JUNCTION_TYPE) continue
            val (fx, fy) = findSpot(next, src.type, src.x + 3, src.y + 2)
            val newId = nextPartId(next, src.type)
            val copy = src.copy(id = newId, x = fx, y = fy)
            next = next.copy(parts = next.parts + copy)
            created.add(newId)
        }
        return next to created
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

    fun addWire(circuit: LabCircuit, from: PinRef, to: PinRef, id: String? = null, colorHex: Long? = null): LabCircuit {
        if (from == to) return circuit
        val hasFrom = circuit.parts.any { it.id == from.partId }
        val hasTo = circuit.parts.any { it.id == to.partId }
        if (!hasFrom || !hasTo) return circuit
        val dup = circuit.wires.any { (it.from == from && it.to == to) || (it.from == to && it.to == from) }
        if (dup) return circuit
        val wire = Wire(id ?: nextWireId(circuit), from, to, colorHex = colorHex)
        return circuit.copy(wires = circuit.wires + wire)
    }

    fun updateWireColor(circuit: LabCircuit, wireId: String, colorHex: Long?): LabCircuit =
        circuit.copy(
            wires = circuit.wires.map { if (it.id == wireId) it.copy(colorHex = colorHex) else it }
        )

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
        next = addWire(next, wire.from, jRef, colorHex = wire.colorHex)
        next = addWire(next, jRef, wire.to, colorHex = wire.colorHex)
        if (connectPin != null) {
            next = addWire(next, connectPin, jRef)
        }
        return next to jPart
    }

    /**
     * Deletes [wireId] and also removes any junction dots left with 1 or 0 connections.
     */
    fun deleteWire(circuit: LabCircuit, wireId: String): LabCircuit {
        val removed = circuit.wires.firstOrNull { it.id == wireId } ?: return circuit
        val remainingWires = circuit.wires.filterNot { it.id == wireId }
        val touchedParts = setOf(removed.from.partId, removed.to.partId)
        val junctionIds = circuit.parts
            .filter { it.type == NodeBuilder.JUNCTION_TYPE && it.id in touchedParts }
            .mapTo(HashSet()) { it.id }

        if (junctionIds.isEmpty()) {
            return circuit.copy(wires = remainingWires)
        }

        // Remove orphan junctions (degree <= 1) iteratively
        var parts = circuit.parts
        var wires = remainingWires
        var changed = true
        while (changed) {
            changed = false
            val deg = HashMap<String, Int>()
            for (p in parts) if (p.type == NodeBuilder.JUNCTION_TYPE) deg[p.id] = 0
            for (w in wires) {
                if (w.from.partId in deg) deg[w.from.partId] = (deg[w.from.partId] ?: 0) + 1
                if (w.to.partId in deg) deg[w.to.partId] = (deg[w.to.partId] ?: 0) + 1
            }
            val orphans = deg.filter { it.value <= 1 && it.key in junctionIds }.keys
            if (orphans.isNotEmpty()) {
                parts = parts.filterNot { it.id in orphans }
                wires = wires.filterNot { it.from.partId in orphans || it.to.partId in orphans }
                changed = true
            }
        }
        return circuit.copy(parts = parts, wires = wires)
    }

    /** Moves either end of [wireId] to [newPin]. Returns unchanged circuit if it would create a self-loop or duplicate. */
    fun moveWireEnd(circuit: LabCircuit, wireId: String, moveFromEnd: Boolean, newPin: PinRef): LabCircuit {
        val wire = circuit.wires.firstOrNull { it.id == wireId } ?: return circuit
        if (circuit.parts.none { it.id == newPin.partId }) return circuit
        val nextFrom = if (moveFromEnd) newPin else wire.from
        val nextTo = if (moveFromEnd) wire.to else newPin
        if (nextFrom == nextTo) return circuit
        val dup = circuit.wires.any {
            it.id != wireId && ((it.from == nextFrom && it.to == nextTo) || (it.from == nextTo && it.to == nextFrom))
        }
        if (dup) return circuit
        return circuit.copy(
            wires = circuit.wires.map { if (it.id == wireId) it.copy(from = nextFrom, to = nextTo) else it }
        )
    }

    /** True if placing [partId] at ([newX], [newY]) would overlap any other non-junction part. */
    fun wouldOverlap(circuit: LabCircuit, partId: String, newX: Int, newY: Int): Boolean {
        val target = circuit.parts.firstOrNull { it.id == partId } ?: return false
        if (target.type == NodeBuilder.JUNCTION_TYPE) return false
        val tDef = PartCatalog.get(target.type)
        val tRot90 = ((target.rotation % 180) + 180) % 180 == 90
        val tHalfW = ((if (tRot90) tDef?.heightCells else tDef?.widthCells) ?: 2) * 0.45f
        val tHalfH = ((if (tRot90) tDef?.widthCells else tDef?.heightCells) ?: 2) * 0.45f

        for (other in circuit.parts) {
            if (other.id == partId || other.type == NodeBuilder.JUNCTION_TYPE) continue
            val oDef = PartCatalog.get(other.type)
            val oRot90 = ((other.rotation % 180) + 180) % 180 == 90
            val oHalfW = ((if (oRot90) oDef?.heightCells else oDef?.widthCells) ?: 2) * 0.45f
            val oHalfH = ((if (oRot90) oDef?.widthCells else oDef?.heightCells) ?: 2) * 0.45f
            val overlapX = kotlin.math.abs(newX - other.x) < (tHalfW + oHalfW)
            val overlapY = kotlin.math.abs(newY - other.y) < (tHalfH + oHalfH)
            if (overlapX && overlapY) return true
        }
        return false
    }

    fun updateSettings(circuit: LabCircuit, settings: LabSettings): LabCircuit =
        circuit.copy(settings = settings)

    fun renameCircuit(circuit: LabCircuit, name: String): LabCircuit =
        circuit.copy(name = name.trim().ifBlank { "Untitled circuit" }.take(60))

    /** Adds an explicit junction dot at ([gx], [gy]) and optionally connects [connectFrom] to it. */
    fun addJunctionAt(
        circuit: LabCircuit,
        gx: Int,
        gy: Int,
        connectFrom: PinRef? = null
    ): Pair<LabCircuit, LabPart> {
        val existing = circuit.parts.firstOrNull {
            it.type == NodeBuilder.JUNCTION_TYPE && it.x == gx && it.y == gy
        }
        if (existing != null) {
            val wired = if (connectFrom != null) addWire(circuit, connectFrom, PinRef(existing.id, 0)) else circuit
            return wired to existing
        }
        val (withJ, jPart) = addPart(circuit, NodeBuilder.JUNCTION_TYPE, gx, gy)
        val finalCircuit = if (connectFrom != null) {
            addWire(withJ, connectFrom, PinRef(jPart.id, 0))
        } else {
            withJ
        }
        return finalCircuit to jPart
    }

    /** Number of wires connected to a junction part (or any part pin 0). Solid dot shows ONLY when >= 3. */
    fun junctionDegree(circuit: LabCircuit, junctionId: String): Int {
        var count = 0
        for (w in circuit.wires) {
            if (w.from.partId == junctionId || w.to.partId == junctionId) count++
        }
        return count
    }

    /** Map of junction part id -> wire degree for rendering solid dots only where 3+ wires meet. */
    fun junctionDegrees(circuit: LabCircuit): Map<String, Int> {
        val jIds = HashSet<String>()
        for (p in circuit.parts) if (p.type == NodeBuilder.JUNCTION_TYPE) jIds.add(p.id)
        if (jIds.isEmpty()) return emptyMap()
        val deg = HashMap<String, Int>(jIds.size)
        for (id in jIds) deg[id] = 0
        for (w in circuit.wires) {
            if (w.from.partId in jIds) deg[w.from.partId] = (deg[w.from.partId] ?: 0) + 1
            if (w.to.partId in jIds) deg[w.to.partId] = (deg[w.to.partId] ?: 0) + 1
        }
        return deg
    }

    /** Returns every pin that has zero attached wires (for highlighting unconnected pins on the board). */
    fun unconnectedPins(circuit: LabCircuit): Set<PinRef> {
        val connected = HashSet<PinRef>(circuit.wires.size * 2)
        for (w in circuit.wires) {
            connected.add(w.from)
            connected.add(w.to)
        }
        val missing = HashSet<PinRef>()
        for (p in circuit.parts) {
            if (p.type == NodeBuilder.JUNCTION_TYPE || p.type == "text_label" || p.type == "probe") continue
            val def = PartCatalog.get(p.type) ?: continue
            for (pin in def.pins) {
                val ref = PinRef(p.id, pin.index)
                if (ref !in connected) missing.add(ref)
            }
        }
        return missing
    }

    /** Removes a junction part; if it joined exactly 2 wires, stitches them back into one clean wire. */
    fun deleteJunction(circuit: LabCircuit, junctionId: String): LabCircuit {
        val part = circuit.parts.firstOrNull { it.id == junctionId && it.type == NodeBuilder.JUNCTION_TYPE }
            ?: return deletePart(circuit, junctionId)
        val (attached, others) = circuit.wires.partition {
            it.from.partId == part.id || it.to.partId == part.id
        }
        var next = circuit.copy(
            parts = circuit.parts.filterNot { it.id == part.id },
            wires = others
        )
        if (attached.size == 2) {
            val (a, b) = attached
            val endA = if (a.from.partId == part.id) a.to else a.from
            val endB = if (b.from.partId == part.id) b.to else b.from
            next = addWire(next, endA, endB, colorHex = a.colorHex ?: b.colorHex)
        }
        return next
    }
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
