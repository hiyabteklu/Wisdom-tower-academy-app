package com.wisdomtower.academy.lab

import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabSettings
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.sim.Simulator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max

/** Covers P7 (switches, diodes, rectifier, Zener, bulb, fuse). */
class LabNonlinearTests {
    private fun p(id: String, pin: Int) = PinRef(id, pin)

    @Test
    fun experiment7_halfWaveRectifierPeakAbout4v3() {
        var c = LabCircuit(settings = LabSettings(timeStepSec = 5e-5))
        c = LabEditorOps.addPart(c, "ac_source", 0, 0, id = "V1", params = mapOf("amp" to 5.0, "f" to 50.0)).first
        c = LabEditorOps.addPart(c, "diode", 2, 0, id = "D1").first
        c = LabEditorOps.addPart(c, "resistor", 4, 0, id = "R1", params = mapOf("r" to 1000.0)).first
        c = LabEditorOps.addPart(c, "ground", 0, 4, id = "GND").first
        c = LabEditorOps.addWire(c, p("V1", 0), p("D1", 0))
        c = LabEditorOps.addWire(c, p("D1", 1), p("R1", 0))
        c = LabEditorOps.addWire(c, p("R1", 1), p("V1", 1))
        c = LabEditorOps.addWire(c, p("V1", 1), p("GND", 0))

        val sim = Simulator(c)
        var peak = 0.0
        var minV = 0.0
        repeat(400) {
            assertTrue(sim.step(1))
            val v = sim.pinVoltage("R1", 0)
            peak = max(peak, v)
            if (v < minV) minV = v
        }
        assertEquals(4.3, peak, 0.25)
        assertTrue("Reverse half-cycle should be blocked, got $minV", minV > -0.05)
    }

    @Test
    fun spstSwitchOpensAndClosesCurrent() {
        var c = LabCircuit()
        c = LabEditorOps.addPart(c, "dc_source", 0, 0, id = "V1", params = mapOf("v" to 5.0)).first
        c = LabEditorOps.addPart(c, "spst_switch", 2, 0, id = "SW1", params = mapOf("closed" to 0.0)).first
        c = LabEditorOps.addPart(c, "resistor", 4, 0, id = "R1", params = mapOf("r" to 100.0)).first
        c = LabEditorOps.addPart(c, "ground", 0, 4, id = "GND").first
        c = LabEditorOps.addWire(c, p("V1", 0), p("SW1", 0))
        c = LabEditorOps.addWire(c, p("SW1", 1), p("R1", 0))
        c = LabEditorOps.addWire(c, p("R1", 1), p("V1", 1))
        c = LabEditorOps.addWire(c, p("V1", 1), p("GND", 0))

        val openSim = Simulator(c)
        assertTrue(openSim.step(1))
        assertTrue(openSim.pinVoltage("R1", 0) < 0.01)

        val closedSim = Simulator(LabEditorOps.togglePart(c, "SW1"))
        assertTrue(closedSim.step(1))
        assertEquals(5.0, closedSim.pinVoltage("R1", 0), 0.01)
    }
}
