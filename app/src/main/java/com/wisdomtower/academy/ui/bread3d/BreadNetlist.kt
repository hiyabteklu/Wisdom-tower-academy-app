package com.wisdomtower.academy.ui.bread3d

import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.model.Wire

private const val GROUND_ID = "bread_gnd"
private val SOURCE_TYPES = setOf("dc_source", "ac_source", "square_source", "triangle_source")

/** Turns a board into the circuit the existing solver understands. */
fun BreadBoard.toCircuit(): LabCircuit {
    val parent = HashMap<String, String>()

    fun find(key: String): String {
        var current = key
        while (true) {
            val next = parent[current] ?: return current
            current = next
        }
    }

    jumpers.forEach {
        val a = find(it.from.stripKey())
        val b = find(it.to.stripKey())
        if (a != b) parent[a] = b
    }

    val labParts = ArrayList<LabPart>()
    val nets = LinkedHashMap<String, MutableList<PinRef>>()
    parts.forEach { placed ->
        val def = requireNotNull(PartCatalog.get(placed.type)) { "unknown part ${placed.type}" }
        require(def.pins.size == placed.holes.size) { "${placed.type} needs ${def.pins.size} holes" }
        labParts.add(PartCatalog.createPart(placed.id, placed.type, 0, 0, overrides = placed.params))
        def.pins.forEachIndexed { i, pin ->
            nets.getOrPut(find(placed.holes[i].stripKey())) { ArrayList() }.add(PinRef(placed.id, pin.index))
        }
    }

    val groundHole = ground ?: parts.firstOrNull { it.type in SOURCE_TYPES }?.holes?.getOrNull(1)
    if (groundHole != null) {
        labParts.add(PartCatalog.createPart(GROUND_ID, "ground", 0, 0))
        nets.getOrPut(find(groundHole.stripKey())) { ArrayList() }.add(PinRef(GROUND_ID, 0))
    }

    val wires = ArrayList<Wire>()
    nets.values.forEach { pins ->
        for (i in 1 until pins.size) {
            wires.add(Wire("bw${wires.size}", pins[i - 1], pins[i]))
        }
    }
    return LabCircuit(parts = labParts, wires = wires)
}
