package com.wisdomtower.academy.ui.lab3

import com.wisdomtower.academy.data.lab.NodeBuilder
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.PinRef

/**
 * Current on every wire, positive from `wire.from` to `wire.to`.
 * Two-pin parts feed known currents into their nets. A pin of a part with three or more
 * pins (op-amp output, transistor leg) takes whatever is left over on its net.
 */
object Lab3WireCurrents {
    private class Edge(val wireId: String, val to: PinRef, val sign: Double)

    fun isSource(type: String) =
        type.endsWith("_source") || type == "battery" || type == "current_source"

    fun compute(circuit: LabCircuit, partCurrents: Map<String, Double>): Map<String, Double> {
        val result = HashMap<String, Double>()
        val parts = circuit.parts.associateBy { it.id }
        val adj = LinkedHashMap<PinRef, MutableList<Edge>>()
        for (w in circuit.wires) {
            adj.getOrPut(w.from) { ArrayList() }.add(Edge(w.id, w.to, 1.0))
            adj.getOrPut(w.to) { ArrayList() }.add(Edge(w.id, w.from, -1.0))
        }

        val injection = HashMap<PinRef, Double>()
        for (part in circuit.parts) {
            if (part.type == NodeBuilder.GROUND_TYPE || part.type == NodeBuilder.JUNCTION_TYPE) continue
            val def = PartCatalog.get(part.type) ?: continue
            if (def.pins.size != 2) continue
            val i = partCurrents[part.id] ?: continue
            if (!i.isFinite()) continue
            val out = if (isSource(part.type)) i else -i
            injection[PinRef(part.id, def.pins[0].index)] = out
            injection[PinRef(part.id, def.pins[1].index)] = -out
        }

        // The first pin visited in a net absorbs the remainder.
        fun rank(ref: PinRef): Int {
            val part = parts[ref.partId] ?: return 2
            val pinCount = PartCatalog.get(part.type)?.pins?.size ?: 0
            val opAmpInput = part.type == "opamp" && ref.pin != 2
            return when {
                pinCount > 2 && !opAmpInput -> 0
                part.type == NodeBuilder.GROUND_TYPE -> 1
                else -> 2
            }
        }

        val visited = HashSet<PinRef>()
        for (start in adj.keys.sortedBy { rank(it) }) {
            if (!visited.add(start)) continue
            val order = arrayListOf(start)
            val parent = HashMap<PinRef, PinRef>()
            val via = HashMap<PinRef, Edge>()
            var head = 0
            while (head < order.size) {
                val u = order[head++]
                for (e in adj[u].orEmpty()) {
                    if (visited.add(e.to)) {
                        parent[e.to] = u
                        via[e.to] = e
                        order.add(e.to)
                    }
                }
            }
            val sum = HashMap<PinRef, Double>()
            for (u in order) sum[u] = injection[u] ?: 0.0
            for (idx in order.size - 1 downTo 1) {
                val child = order[idx]
                val up = parent[child] ?: continue
                val edge = via[child] ?: continue
                val flow = sum[child] ?: 0.0
                result[edge.wireId] = -flow * edge.sign
                sum[up] = (sum[up] ?: 0.0) + flow
            }
        }
        return result
    }
}
