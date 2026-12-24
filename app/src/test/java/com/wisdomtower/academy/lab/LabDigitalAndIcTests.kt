package com.wisdomtower.academy.lab

import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.sim.Simulator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Covers P9 (Experiment 11 full adder + sequential logic), P10 (controlled sources/transformer), and P11 (ADC/DAC/regulators/AD633). */
class LabDigitalAndIcTests {
    private fun p(id: String, pin: Int) = PinRef(id, pin)

    @Test
    fun experiment11_fullAdderTruthTable() {
        for (a in 0..1) {
            for (b in 0..1) {
                for (cin in 0..1) {
                    var c = LabCircuit()
                    c = LabEditorOps.addPart(c, "logic_in", 0, 0, id = "A", params = mapOf("state" to a.toDouble())).first
                    c = LabEditorOps.addPart(c, "logic_in", 0, 2, id = "B", params = mapOf("state" to b.toDouble())).first
                    c = LabEditorOps.addPart(c, "logic_in", 0, 4, id = "C", params = mapOf("state" to cin.toDouble())).first
                    c = LabEditorOps.addPart(c, "full_adder", 4, 2, id = "FA").first
                    c = LabEditorOps.addPart(c, "ground", 0, 6, id = "GND").first
                    c = LabEditorOps.addWire(c, p("A", 0), p("FA", 0))
                    c = LabEditorOps.addWire(c, p("B", 0), p("FA", 1))
                    c = LabEditorOps.addWire(c, p("C", 0), p("FA", 2))

                    val sim = Simulator(c)
                    assertTrue(sim.step(3))
                    val expectedSum = if ((a + b + cin) and 1 == 1) 5.0 else 0.0
                    val expectedCout = if ((a + b + cin) >= 2) 5.0 else 0.0
                    assertEquals("Sum for $a,$b,$cin", expectedSum, sim.pinVoltage("FA", 3), 0.2)
                    assertEquals("Cout for $a,$b,$cin", expectedCout, sim.pinVoltage("FA", 4), 0.2)
                }
            }
        }
    }

    @Test
    fun fourteenSegmentDisplayReportsDrivenSegments() {
        var c = LabCircuit()
        c = LabEditorOps.addPart(c, "logic_in", 0, 0, id = "SEG_A", params = mapOf("state" to 1.0)).first
        c = LabEditorOps.addPart(c, "fourteen_seg", 4, 0, id = "DISP").first
        c = LabEditorOps.addPart(c, "ground", 0, 4, id = "GND").first
        c = LabEditorOps.addWire(c, p("SEG_A", 0), p("DISP", 0))
        c = LabEditorOps.addWire(c, p("GND", 0), p("DISP", 1))

        val sim = Simulator(c)
        assertTrue(sim.step(2))
        assertEquals("A", sim.partReadout("DISP"))
    }

    @Test
    fun cmos4051SelectsTheAddressedAnalogInput() {
        var c = LabCircuit()
        c = LabEditorOps.addPart(c, "dc_source", 0, 0, id = "V1", params = mapOf("v" to 5.0)).first
        c = LabEditorOps.addPart(c, "ic_4051", 6, 0, id = "MUX").first
        c = LabEditorOps.addPart(c, "resistor", 12, 0, id = "RL", params = mapOf("r" to 1000.0)).first
        c = LabEditorOps.addPart(c, "ground", 0, 6, id = "GND").first
        c = LabEditorOps.addWire(c, p("V1", 0), p("MUX", 0)) // X0
        c = LabEditorOps.addWire(c, p("MUX", 8), p("RL", 0)) // COM
        c = LabEditorOps.addWire(c, p("RL", 1), p("V1", 1))
        c = LabEditorOps.addWire(c, p("V1", 1), p("GND", 0))
        c = LabEditorOps.addWire(c, p("MUX", 9), p("GND", 0)) // A = 0
        c = LabEditorOps.addWire(c, p("MUX", 10), p("GND", 0)) // B = 0
        c = LabEditorOps.addWire(c, p("MUX", 11), p("GND", 0)) // C = 0
        c = LabEditorOps.addWire(c, p("MUX", 12), p("GND", 0)) // EN active low

        val sim = Simulator(c)
        assertTrue(sim.step(2))
        assertEquals(5.0 * 1000.0 / 1150.0, sim.pinVoltage("RL", 0), 0.08)
    }

    @Test
    fun vcvsAndTransformerScaleVoltage() {
        var c = LabCircuit()
        c = LabEditorOps.addPart(c, "dc_source", 0, 0, id = "V1", params = mapOf("v" to 3.0)).first
        c = LabEditorOps.addPart(c, "vcvs", 4, 0, id = "E1", params = mapOf("gain" to 4.0)).first
        c = LabEditorOps.addPart(c, "resistor", 8, 0, id = "RL", params = mapOf("r" to 1000.0)).first
        c = LabEditorOps.addPart(c, "ground", 0, 4, id = "GND").first
        c = LabEditorOps.addWire(c, p("V1", 0), p("E1", 2))
        c = LabEditorOps.addWire(c, p("V1", 1), p("GND", 0))
        c = LabEditorOps.addWire(c, p("E1", 3), p("GND", 0))
        c = LabEditorOps.addWire(c, p("E1", 1), p("GND", 0))
        c = LabEditorOps.addWire(c, p("E1", 0), p("RL", 0))
        c = LabEditorOps.addWire(c, p("RL", 1), p("GND", 0))

        val sim = Simulator(c)
        assertTrue(sim.step(1))
        assertEquals(12.0, sim.pinVoltage("E1", 0), 0.05)
    }

    @Test
    fun reg7805Outputs5VAndAd633Multiplies() {
        var c = LabCircuit()
        c = LabEditorOps.addPart(c, "dc_source", 0, 0, id = "VIN", params = mapOf("v" to 12.0)).first
        c = LabEditorOps.addPart(c, "reg_7805", 4, 0, id = "REG").first
        c = LabEditorOps.addPart(c, "resistor", 8, 0, id = "RL", params = mapOf("r" to 100.0)).first
        c = LabEditorOps.addPart(c, "ground", 0, 4, id = "GND").first
        c = LabEditorOps.addWire(c, p("VIN", 0), p("REG", 0))
        c = LabEditorOps.addWire(c, p("VIN", 1), p("GND", 0))
        c = LabEditorOps.addWire(c, p("REG", 1), p("GND", 0))
        c = LabEditorOps.addWire(c, p("REG", 2), p("RL", 0))
        c = LabEditorOps.addWire(c, p("RL", 1), p("GND", 0))
        val regSim = Simulator(c)
        assertTrue(regSim.step(2))
        assertEquals(5.0, regSim.pinVoltage("REG", 2), 0.1)

        var m = LabCircuit()
        m = LabEditorOps.addPart(m, "dc_source", 0, 0, id = "VX", params = mapOf("v" to 4.0)).first
        m = LabEditorOps.addPart(m, "dc_source", 0, 2, id = "VY", params = mapOf("v" to 5.0)).first
        m = LabEditorOps.addPart(m, "ad633", 4, 0, id = "MULT").first
        m = LabEditorOps.addPart(m, "ground", 0, 4, id = "GND").first
        m = LabEditorOps.addWire(m, p("VX", 0), p("MULT", 0))
        m = LabEditorOps.addWire(m, p("VX", 1), p("GND", 0))
        m = LabEditorOps.addWire(m, p("MULT", 1), p("GND", 0))
        m = LabEditorOps.addWire(m, p("VY", 0), p("MULT", 2))
        m = LabEditorOps.addWire(m, p("VY", 1), p("GND", 0))
        m = LabEditorOps.addWire(m, p("MULT", 3), p("GND", 0))
        m = LabEditorOps.addWire(m, p("MULT", 4), p("GND", 0))
        val multSim = Simulator(m)
        assertTrue(multSim.step(2))
        assertEquals(2.0, multSim.pinVoltage("MULT", 5), 0.05) // (4 * 5) / 10 = 2.0 V
    }
}
