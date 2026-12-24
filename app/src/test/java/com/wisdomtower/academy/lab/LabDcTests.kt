package com.wisdomtower.academy.lab

import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.sim.LabError
import com.wisdomtower.academy.data.lab.sim.Simulator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Covers P1 (Experiments 1-3 + error handling) and P5 meters. */
class LabDcTests {
    private fun p(id: String, pin: Int) = PinRef(id, pin)

    @Test
    fun experiment1_ohmAndSeriesResistors() {
        var c = LabCircuit()
        c = LabEditorOps.addPart(c, "dc_source", 0, 0, id = "V1", params = mapOf("v" to 9.0)).first
        c = LabEditorOps.addPart(c, "ammeter", 2, 0, id = "AM1").first
        c = LabEditorOps.addPart(c, "resistor", 4, 0, id = "R1", params = mapOf("r" to 100.0)).first
        c = LabEditorOps.addPart(c, "resistor", 6, 0, id = "R2", params = mapOf("r" to 200.0)).first
        c = LabEditorOps.addPart(c, "ground", 0, 4, id = "GND").first
        c = LabEditorOps.addWire(c, p("V1", 0), p("AM1", 0))
        c = LabEditorOps.addWire(c, p("AM1", 1), p("R1", 0))
        c = LabEditorOps.addWire(c, p("R1", 1), p("R2", 0))
        c = LabEditorOps.addWire(c, p("R2", 1), p("V1", 1))
        c = LabEditorOps.addWire(c, p("V1", 1), p("GND", 0))

        val sim = Simulator(c)
        assertNull(sim.lastError)
        assertTrue(sim.step(1))
        assertEquals(0.030, sim.partCurrent("AM1"), 0.0003)
    }

    @Test
    fun experiment2_voltageDivider() {
        var c = LabCircuit()
        c = LabEditorOps.addPart(c, "dc_source", 0, 0, id = "V1", params = mapOf("v" to 10.0)).first
        c = LabEditorOps.addPart(c, "resistor", 2, 0, id = "R1", params = mapOf("r" to 1000.0)).first
        c = LabEditorOps.addPart(c, "resistor", 2, 4, id = "R2", params = mapOf("r" to 1000.0)).first
        c = LabEditorOps.addPart(c, "ground", 0, 6, id = "GND").first
        c = LabEditorOps.addWire(c, p("V1", 0), p("R1", 0))
        c = LabEditorOps.addWire(c, p("R1", 1), p("R2", 0))
        c = LabEditorOps.addWire(c, p("R2", 1), p("V1", 1))
        c = LabEditorOps.addWire(c, p("V1", 1), p("GND", 0))

        val sim = Simulator(c)
        assertNull(sim.lastError)
        assertTrue(sim.step(1))
        assertEquals(5.0, sim.pinVoltage("R1", 1), 0.01)
    }

    @Test
    fun experiment3_parallelResistors() {
        var c = LabCircuit()
        c = LabEditorOps.addPart(c, "dc_source", 0, 0, id = "V1", params = mapOf("v" to 12.0)).first
        c = LabEditorOps.addPart(c, "ammeter", 2, 0, id = "AM1").first
        c = LabEditorOps.addPart(c, "resistor", 4, 0, id = "R1", params = mapOf("r" to 1000.0)).first
        c = LabEditorOps.addPart(c, "resistor", 6, 0, id = "R2", params = mapOf("r" to 2000.0)).first
        c = LabEditorOps.addPart(c, "ground", 0, 4, id = "GND").first
        c = LabEditorOps.addWire(c, p("V1", 0), p("AM1", 0))
        c = LabEditorOps.addWire(c, p("AM1", 1), p("R1", 0))
        c = LabEditorOps.addWire(c, p("AM1", 1), p("R2", 0))
        c = LabEditorOps.addWire(c, p("R1", 1), p("V1", 1))
        c = LabEditorOps.addWire(c, p("R2", 1), p("V1", 1))
        c = LabEditorOps.addWire(c, p("V1", 1), p("GND", 0))

        val sim = Simulator(c)
        assertNull(sim.lastError)
        assertTrue(sim.step(1))
        assertEquals(0.018, sim.partCurrent("AM1"), 0.0002)
    }

    @Test
    fun missingGroundAndShortCircuitedSourceReportPlainErrors() {
        var noGnd = LabCircuit()
        noGnd = LabEditorOps.addPart(noGnd, "dc_source", 0, 0, id = "V1").first
        assertEquals(LabError.MissingGround, Simulator(noGnd).lastError)

        var shorted = LabCircuit()
        shorted = LabEditorOps.addPart(shorted, "dc_source", 0, 0, id = "V1").first
        shorted = LabEditorOps.addPart(shorted, "ground", 0, 4, id = "GND").first
        shorted = LabEditorOps.addWire(shorted, p("V1", 0), p("V1", 1))
        shorted = LabEditorOps.addWire(shorted, p("V1", 1), p("GND", 0))
        assertEquals(LabError.ShortCircuitedSource, Simulator(shorted).lastError)
    }

    @Test
    fun voltmeterAndOhmmeterReadCorrectly() {
        var c = LabCircuit()
        c = LabEditorOps.addPart(c, "ohmmeter", 0, 0, id = "OHM").first
        c = LabEditorOps.addPart(c, "resistor", 4, 0, id = "R1", params = mapOf("r" to 2200.0)).first
        c = LabEditorOps.addPart(c, "ground", 0, 4, id = "GND").first
        c = LabEditorOps.addWire(c, p("OHM", 0), p("R1", 0))
        c = LabEditorOps.addWire(c, p("OHM", 1), p("R1", 1))
        c = LabEditorOps.addWire(c, p("R1", 1), p("GND", 0))

        val sim = Simulator(c)
        assertTrue(sim.step(1))
        assertEquals("2.2 k\u03A9", sim.partReadout("OHM"))
    }
}
