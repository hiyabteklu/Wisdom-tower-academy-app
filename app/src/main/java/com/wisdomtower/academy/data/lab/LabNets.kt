package com.wisdomtower.academy.data.lab

import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.PinRef

/**
 * Connected electrical net returned by [LabNets].
 * All pins, wires, and junctions here are electrically shorted together by wires/junctions.
 */
data class LabNet(
    val pins: Set<PinRef>,
    val wireIds: Set<String>,
    val junctionIds: Set<String>,
    val hasGround: Boolean
) {
    /** Count of component pins (excluding internal junction dots) attached to this net. */
    val componentPinCount: Int
        get() = pins.count { it.partId !in junctionIds }
}

/**
 * Pure Kotlin net connectivity helper (zero Android imports).
 * Traverses wires and junction parts (which internally short all wires touching them).
 */
object LabNets {
    /** Returns the full electrical net connected to [startPin], or null if the pin does not exist. */
    fun netForPin(circuit: LabCircuit, startPin: PinRef): LabNet? {
        if (circuit.parts.none { it.id == startPin.partId }) return null
        val partById = circuit.parts.associateBy { it.id }
        val junctionIds = circuit.parts.filter { it.type == NodeBuilder.JUNCTION_TYPE }.mapTo(HashSet()) { it.id }

        // Build adjacency across wires
        val wiresByPin = HashMap<PinRef, MutableList<com.wisdomtower.academy.data.lab.model.Wire>>()
        for (w in circuit.wires) {
            wiresByPin.getOrPut(w.from) { ArrayList() }.add(w)
            wiresByPin.getOrPut(w.to) { ArrayList() }.add(w)
        }

        val visitedPins = HashSet<PinRef>()
        val visitedWires = HashSet<String>()
        val visitedJunctions = HashSet<String>()
        val queue = ArrayDeque<PinRef>()

        visitedPins.add(startPin)
        queue.addLast(startPin)
        if (startPin.partId in junctionIds) visitedJunctions.add(startPin.partId)

        var hasGround = partById[startPin.partId]?.type == NodeBuilder.GROUND_TYPE

        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            val touching = wiresByPin[cur] ?: continue
            for (w in touching) {
                visitedWires.add(w.id)
                val other = if (w.from == cur) w.to else w.from
                if (visitedPins.add(other)) {
                    queue.addLast(other)
                    if (other.partId in junctionIds) visitedJunctions.add(other.partId)
                    if (partById[other.partId]?.type == NodeBuilder.GROUND_TYPE) hasGround = true
                }
            }
        }

        return LabNet(
            pins = visitedPins,
            wireIds = visitedWires,
            junctionIds = visitedJunctions,
            hasGround = hasGround
        )
    }

    /** Returns the full electrical net connected to [wireId], or null if not found. */
    fun netForWire(circuit: LabCircuit, wireId: String): LabNet? {
        val wire = circuit.wires.firstOrNull { it.id == wireId } ?: return null
        return netForPin(circuit, wire.from)
    }

    /** Returns the IDs of wires directly attached to [partId]. */
    fun attachedWiresForPart(circuit: LabCircuit, partId: String): Set<String> {
        val ids = HashSet<String>()
        for (w in circuit.wires) {
            if (w.from.partId == partId || w.to.partId == partId) ids.add(w.id)
        }
        return ids
    }
}
