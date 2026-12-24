package com.wisdomtower.academy.data.lab.route

import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.PartCategory

/**
 * Pure Kotlin automatic schematic layout helper ("Tidy"):
 * places supplies on the left, ground at the bottom, and signal parts left-to-right cleanly.
 */
object CircuitTidy {
    fun tidy(circuit: LabCircuit): LabCircuit {
        if (circuit.parts.isEmpty()) return circuit

        val supplies = ArrayList<String>()
        val grounds = ArrayList<String>()
        val middle = ArrayList<String>()
        val outputs = ArrayList<String>()

        for (part in circuit.parts) {
            val cat = PartCatalog.get(part.type)?.category
            when {
                part.type == "ground" -> grounds.add(part.id)
                part.type == "probe" || part.type == "logic_out" || part.type == "seven_seg" || part.type == "led_bar" ->
                    outputs.add(part.id)
                cat == PartCategory.SOURCES || part.type == "rail" || part.type == "logic_in" ->
                    supplies.add(part.id)
                else -> middle.add(part.id)
            }
        }

        val newPos = HashMap<String, Pair<Int, Int>>(circuit.parts.size)
        // Left column: sources / inputs
        supplies.forEachIndexed { idx, id ->
            val y = (idx - (supplies.size - 1) / 2.0) * 6.0
            newPos[id] = Pair(-8, y.toInt())
        }
        // Middle grid: flow left to right in clean rows
        val perRow = 3
        middle.forEachIndexed { idx, id ->
            val col = idx % perRow
            val row = idx / perRow
            val x = -2 + col * 5
            val y = -2 + row * 5
            newPos[id] = Pair(x, y)
        }
        // Right column: probes / outputs
        outputs.forEachIndexed { idx, id ->
            val y = (idx - (outputs.size - 1) / 2.0) * 4.0
            newPos[id] = Pair(10, y.toInt())
        }
        // Bottom row: ground references
        val maxMiddleRow = ((middle.size - 1).coerceAtLeast(0)) / perRow
        val gndY = maxOf(6, maxMiddleRow * 5 + 4)
        grounds.forEachIndexed { idx, id ->
            val x = -8 + idx * 6
            newPos[id] = Pair(x, gndY)
        }

        return circuit.copy(
            parts = circuit.parts.map { part ->
                val p = newPos[part.id]
                if (p != null) part.copy(x = p.first, y = p.second) else part
            }
        )
    }
}
