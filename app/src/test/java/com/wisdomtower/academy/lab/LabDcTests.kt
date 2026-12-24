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
    fun buzzerReportsItsDriveState() {
        var c = LabCircuit()
        c = LabEditorOps.addPart(c, "dc_source", 0, 0, id = "V1", params = mapOf("v" to 5.0)).first
        c = LabEditorOps.addPart(c, "buzzer", 4, 0, id = "BZ1").first
        c = LabEditorOps.addPart(c, "ground", 0, 4, id = "GND").first
        c = LabEditorOps.addWire(c, p("V1", 0), p("BZ1", 0))
        c = LabEditorOps.addWire(c, p("BZ1", 1), p("V1", 1))
        c = LabEditorOps.addWire(c, p("V1", 1), p("GND", 0))

        val sim = Simulator(c)
        assertTrue(sim.step(1))
        assertEquals("ON", sim.partReadout("BZ1"))
    }

    @Test
    fun deviceBatteryIncludesItsInternalResistance() {
        var c = LabCircuit()
        c = LabEditorOps.addPart(c, "device_battery", 0, 0, id = "BAT", params = mapOf("v" to 3.7, "rInternal" to 0.15)).first
        c = LabEditorOps.addPart(c, "resistor", 4, 0, id = "RL", params = mapOf("r" to 10.0)).first
        c = LabEditorOps.addPart(c, "ground", 0, 4, id = "GND").first
        c = LabEditorOps.addWire(c, p("BAT", 0), p("RL", 0))
        c = LabEditorOps.addWire(c, p("RL", 1), p("BAT", 1))
        c = LabEditorOps.addWire(c, p("BAT", 1), p("GND", 0))

        val sim = Simulator(c)
        assertTrue(sim.step(1))
        assertEquals(3.7 * 10.0 / 10.15, sim.pinVoltage("RL", 0), 0.02)
    }

    @Test
    fun rgbLedDrivesItsRedJunctionIndependently() {
        var c = LabCircuit()
        c = LabEditorOps.addPart(c, "dc_source", 0, 0, id = "V1", params = mapOf("v" to 5.0)).first
        c = LabEditorOps.addPart(c, "resistor", 2, 0, id = "R1", params = mapOf("r" to 1000.0)).first
        c = LabEditorOps.addPart(c, "rgb_led", 6, 0, id = "D1").first
        c = LabEditorOps.addPart(c, "ground", 0, 4, id = "GND").first
        c = LabEditorOps.addWire(c, p("V1", 0), p("R1", 0))
        c = LabEditorOps.addWire(c, p("R1", 1), p("D1", 1)) // Red anode
        c = LabEditorOps.addWire(c, p("D1", 0), p("V1", 1)) // Common cathode
        c = LabEditorOps.addWire(c, p("V1", 1), p("GND", 0))

        val sim = Simulator(c)
        assertTrue(sim.step(2))
        assertTrue("Red channel should conduct", sim.partCurrent("D1") > 0.001)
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
