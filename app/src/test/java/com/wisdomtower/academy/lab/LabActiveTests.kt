package com.wisdomtower.academy.lab

import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabSettings
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.sim.Simulator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Covers P8 (Experiments 8-10: op-amp inverting/non-inverting, 555 astable, BJT, MOSFET). */
class LabActiveTests {
    private fun p(id: String, pin: Int) = PinRef(id, pin)

    @Test
    fun experiment8_invertingOpAmpGainMinus10() {
        var c = LabCircuit()
        c = LabEditorOps.addPart(c, "dc_source", 0, 0, id = "V1", params = mapOf("v" to 0.5)).first
        c = LabEditorOps.addPart(c, "resistor", 2, 0, id = "Rin", params = mapOf("r" to 1000.0)).first
        c = LabEditorOps.addPart(c, "opamp", 4, 0, id = "U1").first
        c = LabEditorOps.addPart(c, "resistor", 4, -2, id = "Rf", params = mapOf("r" to 10_000.0)).first
        c = LabEditorOps.addPart(c, "ground", 0, 4, id = "GND").first
        c = LabEditorOps.addWire(c, p("V1", 0), p("Rin", 0))
        c = LabEditorOps.addWire(c, p("Rin", 1), p("U1", 1))
        c = LabEditorOps.addWire(c, p("U1", 1), p("Rf", 0))
        c = LabEditorOps.addWire(c, p("Rf", 1), p("U1", 2))
        c = LabEditorOps.addWire(c, p("U1", 0), p("GND", 0))
        c = LabEditorOps.addWire(c, p("V1", 1), p("GND", 0))

        val sim = Simulator(c)
        assertTrue(sim.step(1))
        assertEquals(-5.0, sim.pinVoltage("U1", 2), 0.05)
    }

    @Test
    fun experiment9_nonInvertingOpAmpGain11() {
        var c = LabCircuit()
        c = LabEditorOps.addPart(c, "dc_source", 0, 0, id = "V1", params = mapOf("v" to 0.5)).first
        c = LabEditorOps.addPart(c, "opamp", 4, 0, id = "U1").first
        c = LabEditorOps.addPart(c, "resistor", 2, 2, id = "Rg", params = mapOf("r" to 1000.0)).first
        c = LabEditorOps.addPart(c, "resistor", 4, 2, id = "Rf", params = mapOf("r" to 10_000.0)).first
        c = LabEditorOps.addPart(c, "ground", 0, 4, id = "GND").first
        c = LabEditorOps.addWire(c, p("V1", 0), p("U1", 0))
        c = LabEditorOps.addWire(c, p("V1", 1), p("GND", 0))
        c = LabEditorOps.addWire(c, p("Rg", 0), p("GND", 0))
        c = LabEditorOps.addWire(c, p("Rg", 1), p("U1", 1))
        c = LabEditorOps.addWire(c, p("U1", 1), p("Rf", 0))
        c = LabEditorOps.addWire(c, p("Rf", 1), p("U1", 2))

        val sim = Simulator(c)
        assertTrue(sim.step(1))
        assertEquals(5.5, sim.pinVoltage("U1", 2), 0.05)
    }

    @Test
    fun experiment10_555AstableOscillatesNear6p9Hz() {
        val dt = 2e-4
        var c = LabCircuit(settings = LabSettings(timeStepSec = dt))
        c = LabEditorOps.addPart(c, "dc_source", 0, 0, id = "VCC", params = mapOf("v" to 9.0)).first
        c = LabEditorOps.addPart(c, "timer_555", 2, 0, id = "U1").first
        c = LabEditorOps.addPart(c, "resistor", 4, -2, id = "R1", params = mapOf("r" to 1000.0)).first
        c = LabEditorOps.addPart(c, "resistor", 4, 0, id = "R2", params = mapOf("r" to 10_000.0)).first
        c = LabEditorOps.addPart(c, "capacitor", 4, 2, id = "C1", params = mapOf("c" to 10e-6)).first
        c = LabEditorOps.addPart(c, "ground", 0, 4, id = "GND").first
        c = LabEditorOps.addWire(c, p("U1", 0), p("GND", 0))
        c = LabEditorOps.addWire(c, p("VCC", 1), p("GND", 0))
        c = LabEditorOps.addWire(c, p("VCC", 0), p("U1", 7))
        c = LabEditorOps.addWire(c, p("VCC", 0), p("U1", 3))
        c = LabEditorOps.addWire(c, p("VCC", 0), p("R1", 0))
        c = LabEditorOps.addWire(c, p("R1", 1), p("U1", 6))
        c = LabEditorOps.addWire(c, p("R1", 1), p("R2", 0))
        c = LabEditorOps.addWire(c, p("R2", 1), p("U1", 5))
        c = LabEditorOps.addWire(c, p("R2", 1), p("U1", 1))
        c = LabEditorOps.addWire(c, p("R2", 1), p("C1", 0))
        c = LabEditorOps.addWire(c, p("C1", 1), p("GND", 0))

        val sim = Simulator(c)
        var prevHi = false
        var rising = 0
        for (i in 0 until 5000) { // 1.0 second
            assertTrue(sim.step(1))
            val hi = sim.pinVoltage("U1", 2) > 4.5
            if (hi && !prevHi && i > 1000) rising++
            prevHi = hi
        }
        // In 0.8 s steady window expect ~5.5 rising edges (~6.9 Hz)
        assertTrue("Expected 4..7 rising edges in 0.8 s, got $rising", rising in 4..7)
    }
}
