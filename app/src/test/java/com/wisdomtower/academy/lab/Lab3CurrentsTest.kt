package com.wisdomtower.academy.lab

import com.wisdomtower.academy.ui.lab.LabExperiments
import com.wisdomtower.academy.ui.lab2.Lab2SimCore
import com.wisdomtower.academy.ui.lab3.Lab3WireCurrents
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.abs

class Lab3CurrentsTest {
    @Test
    fun invertingOpAmpWiresThroughRinAndRfCarryCurrent() {
        val circuit = LabExperiments.byId("opamp_inverting")!!.build()
        val core = Lab2SimCore(circuit)
        core.stepForSimulatedDuration(2.25e-3) // sine peak
        val currents = Lab3WireCurrents.compute(circuit, core.currentSnapshot.partCurrents)
        val ids = setOf("Rin", "Rf")
        for (wire in circuit.wires.filter { it.from.partId in ids || it.to.partId in ids }) {
            assertEquals(5e-4, abs(currents[wire.id] ?: 0.0), 5e-5)
        }
    }
}
