package com.wisdomtower.academy.data.lab

import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.model.PinRef

/**
 * Result of merging wired pins into electrical nets (nodes).
 * Node 0 is ALWAYS ground (reference 0 V). Non-ground nodes are numbered 1..nodeCount.
 */
data class NetList(
    val nodeCount: Int, // number of non-ground unknowns (1..nodeCount)
    val pinNodes: Map<PinRef, Int>,
    val hasGround: Boolean,
    val wireNodes: Map<String, Int>
) {
    fun nodeOf(partId: String, pin: Int): Int = pinNodes[PinRef(partId, pin)] ?: -1
}

/**
 * Union-find net builder: joins wired pins, junction parts, and ground references.
 * Pure Kotlin (no android.*).
 */
object NodeBuilder {
    const val JUNCTION_TYPE = "junction"
    const val GROUND_TYPE = "ground"

    fun build(circuit: LabCircuit): NetList {
        val parent = HashMap<PinRef, PinRef>(circuit.parts.size * 4 + circuit.wires.size * 2)
        val rank = HashMap<PinRef, Int>(parent.size)

        fun ensure(ref: PinRef) {
            if (!parent.containsKey(ref)) {
                parent[ref] = ref
                rank[ref] = 0
            }
        }

        fun find(ref: PinRef): PinRef {
            var cur = ref
            while (parent[cur] != cur) {
                val p = parent[cur]!!
                parent[cur] = parent[p]!!
                cur = p
            }
            return cur
        }

        fun union(a: PinRef, b: PinRef) {
            ensure(a)
            ensure(b)
            val ra = find(a)
            val rb = find(b)
            if (ra == rb) return
            val ka = rank[ra] ?: 0
            val kb = rank[rb] ?: 0
            when {
                ka < kb -> parent[ra] = rb
                ka > kb -> parent[rb] = ra
                else -> {
                    parent[rb] = ra
                    rank[ra] = ka + 1
                }
            }
        }

        val groundRoots = ArrayList<PinRef>()
        val partById = HashMap<String, LabPart>(circuit.parts.size)

        for (part in circuit.parts) {
            partById[part.id] = part
            val def = PartCatalog.get(part.type) ?: continue
            for (pin in def.pins) {
                val ref = PinRef(part.id, pin.index)
                ensure(ref)
            }
            if (part.type == GROUND_TYPE) {
                val ref = PinRef(part.id, 0)
                groundRoots.add(ref)
            }
            // Internal connections for multi-pin junction nodes or power rails
            if (part.type == JUNCTION_TYPE && def.pins.size > 1) {
                for (i in 1 until def.pins.size) {
                    union(PinRef(part.id, 0), PinRef(part.id, def.pins[i].index))
                }
            }
        }

        // Union all valid wire endpoints (ignore dangling wires pointing to deleted parts).
        val validWires = ArrayList<com.wisdomtower.academy.data.lab.model.Wire>(circuit.wires.size)
        for (w in circuit.wires) {
            if (partById.containsKey(w.from.partId) && partById.containsKey(w.to.partId)) {
                union(w.from, w.to)
                validWires.add(w)
            }
        }

        // Join all ground symbols together to form reference node 0.
        val hasGround = groundRoots.isNotEmpty()
        val gndRoot = if (hasGround) {
            val first = groundRoots[0]
            for (i in 1 until groundRoots.size) union(first, groundRoots[i])
            find(first)
        } else {
            null
        }

        val rootToNode = HashMap<PinRef, Int>(parent.size)
        var nextNode = 1
        if (gndRoot != null) {
            rootToNode[gndRoot] = 0
        }

        val pinNodes = HashMap<PinRef, Int>(parent.size)
        for (ref in parent.keys) {
            val r = find(ref)
            val node = rootToNode.getOrPut(r) { nextNode++ }
            pinNodes[ref] = node
        }

        val wireNodes = HashMap<String, Int>(validWires.size)
        for (w in validWires) {
            wireNodes[w.id] = pinNodes[w.from] ?: -1
        }

        return NetList(
            nodeCount = nextNode - 1,
            pinNodes = pinNodes,
            hasGround = hasGround,
            wireNodes = wireNodes
        )
    }
}
