package com.wisdomtower.academy.lab

import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.model.IntegrationMethod
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabSettings
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.sim.Simulator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.max

/** Covers P2 (Experiments 4-6: RC charging, RC high-pass, LC resonance). */
class LabAcTests {
    private fun p(id: String, pin: Int) = PinRef(id, pin)

    @Test
    fun experiment4_rcChargeAtOneTau() {
        val dt = 1e-4
        var c = LabCircuit(settings = LabSettings(timeStepSec = dt, integration = IntegrationMethod.TRAPEZOIDAL))
        c = LabEditorOps.addPart(c, "dc_source", 0, 0, id = "V1", params = mapOf("v" to 5.0)).first
        c = LabEditorOps.addPart(c, "resistor", 2, 0, id = "R1", params = mapOf("r" to 1000.0)).first
        c = LabEditorOps.addPart(c, "capacitor", 4, 0, id = "C1", params = mapOf("c" to 100e-6)).first
        c = LabEditorOps.addPart(c, "ground", 0, 4, id = "GND").first
        c = LabEditorOps.addWire(c, p("V1", 0), p("R1", 0))
        c = LabEditorOps.addWire(c, p("R1", 1), p("C1", 0))
        c = LabEditorOps.addWire(c, p("C1", 1), p("V1", 1))
        c = LabEditorOps.addWire(c, p("V1", 1), p("GND", 0))

        val sim = Simulator(c)
        assertTrue(sim.step(1000)) // 0.1 s = 1 * RC
        assertEquals(3.16, sim.pinVoltage("C1", 0), 0.032) // within 1%
    }

    @Test
    fun experiment5_rcHighPassCutoffGain() {
        val dt = 1e-6
        val fCut = 1.0 / (2.0 * Math.PI * 100.0 * 400e-9) // ~3.979 kHz
        var c = LabCircuit(settings = LabSettings(timeStepSec = dt))
        c = LabEditorOps.addPart(c, "ac_source", 0, 0, id = "V1", params = mapOf("amp" to 5.0, "f" to fCut)).first
        c = LabEditorOps.addPart(c, "capacitor", 2, 0, id = "C1", params = mapOf("c" to 400e-9)).first
        c = LabEditorOps.addPart(c, "resistor", 4, 0, id = "R1", params = mapOf("r" to 100.0)).first
        c = LabEditorOps.addPart(c, "ground", 0, 4, id = "GND").first
        c = LabEditorOps.addWire(c, p("V1", 0), p("C1", 0))
        c = LabEditorOps.addWire(c, p("C1", 1), p("R1", 0))
        c = LabEditorOps.addWire(c, p("R1", 1), p("V1", 1))
        c = LabEditorOps.addWire(c, p("V1", 1), p("GND", 0))

        val sim = Simulator(c)
        assertTrue(sim.step(1500)) // settle past startup transient
        var peakOut = 0.0
        for (i in 0 until 500) {
            assertTrue(sim.step(1))
            peakOut = max(peakOut, abs(sim.pinVoltage("R1", 0)))
        }
        val gain = peakOut / 5.0
        assertEquals(0.707, gain, 0.03)
    }

    @Test
    fun frequencyMeterReadsOneKilohertzSource() {
        var c = LabCircuit(settings = LabSettings(timeStepSec = 1e-5))
        c = LabEditorOps.addPart(c, "ac_source", 0, 0, id = "V1", params = mapOf("amp" to 2.0, "f" to 1000.0)).first
        c = LabEditorOps.addPart(c, "frequency_meter", 4, 0, id = "FM1").first
        c = LabEditorOps.addPart(c, "ground", 0, 4, id = "GND").first
        c = LabEditorOps.addWire(c, p("V1", 0), p("FM1", 0))
        c = LabEditorOps.addWire(c, p("FM1", 1), p("V1", 1))
        c = LabEditorOps.addWire(c, p("V1", 1), p("GND", 0))

        val sim = Simulator(c)
        assertTrue(sim.step(1500))
        val readout = sim.partReadout("FM1") ?: ""
        assertTrue("Expected a 1 kHz reading, got: $readout", readout.contains("1 kHz") || readout.contains("1.0 kHz"))
    }

    @Test
    fun experiment6_lcResonancePeaksNear1592Hz() {
        fun peakAt(freq: Double): Double {
            val dt = 5e-6
            var c = LabCircuit(settings = LabSettings(timeStepSec = dt, integration = IntegrationMethod.TRAPEZOIDAL))
            c = LabEditorOps.addPart(c, "ac_source", 0, 0, id = "V1", params = mapOf("amp" to 1.0, "f" to freq)).first
            c = LabEditorOps.addPart(c, "resistor", 2, 0, id = "R1", params = mapOf("r" to 20.0)).first
            c = LabEditorOps.addPart(c, "inductor", 4, 0, id = "L1", params = mapOf("l" to 10e-3)).first
            c = LabEditorOps.addPart(c, "capacitor", 6, 0, id = "C1", params = mapOf("c" to 1e-6)).first
            c = LabEditorOps.addPart(c, "ground", 0, 4, id = "GND").first
            c = LabEditorOps.addWire(c, p("V1", 0), p("R1", 0))
            c = LabEditorOps.addWire(c, p("R1", 1), p("L1", 0))
            c = LabEditorOps.addWire(c, p("L1", 1), p("C1", 0))
            c = LabEditorOps.addWire(c, p("C1", 1), p("V1", 1))
            c = LabEditorOps.addWire(c, p("V1", 1), p("GND", 0))
            val sim = Simulator(c)
            sim.step(600)
            var peak = 0.0
            repeat(600) {
                sim.step(1)
                peak = max(peak, abs(sim.partCurrent("R1")))
            }
            return peak
        }

        val iLow = peakAt(800.0)
        val iRes = peakAt(1591.5)
        val iHigh = peakAt(3000.0)
        assertTrue("Expected resonance peak ($iRes) > low ($iLow) and high ($iHigh)", iRes > iLow && iRes > iHigh)
    }
}
