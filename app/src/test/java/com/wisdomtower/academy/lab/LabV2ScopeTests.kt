package com.wisdomtower.academy.lab

import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.model.IntegrationMethod
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabSettings
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.scope.ScopeConstants
import com.wisdomtower.academy.data.lab.scope.ScopeProbeRef
import com.wisdomtower.academy.data.lab.scope.ScopeRingBuffer
import com.wisdomtower.academy.data.lab.scope.ScopeSettings
import com.wisdomtower.academy.data.lab.sim.Simulator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class LabV2ScopeTests {

    private fun runAcTest(freqHz: Double, ampV: Double = 5.0) {
        var c = LabCircuit(settings = LabSettings(integration = IntegrationMethod.TRAPEZOIDAL))
        c = LabEditorOps.addPart(c, "ac_source", 0, 0, id = "V1", params = mapOf("amp" to ampV, "f" to freqHz)).first
        c = LabEditorOps.addPart(c, "resistor", 4, 0, id = "R1", params = mapOf("r" to 1000.0)).first
        c = LabEditorOps.addPart(c, "ground", 0, 4, id = "G1").first
        c = LabEditorOps.addWire(c, PinRef("V1", 0), PinRef("R1", 0))
        c = LabEditorOps.addWire(c, PinRef("R1", 1), PinRef("G1", 0))
        c = LabEditorOps.addWire(c, PinRef("V1", 1), PinRef("G1", 0))

        val sim = Simulator(c)
        val period = 1.0 / freqHz
        val tDiv = ScopeConstants.nearestTimeDiv((3.0 * period) / ScopeConstants.GRID_COLS)
        val dt = ScopeRingBuffer.computeDt(tDiv, sim.shortestSourcePeriodSec())
        sim.setTimeStep(dt)

        val ring = ScopeRingBuffer(ScopeConstants.DEFAULT_BUFFER_SIZE)
        val steps = ((6.0 * period) / dt).toInt().coerceIn(400, 12000)
        val ok = sim.stepWithCallback(steps) { s ->
            ring.push(s.pinVoltage("V1", 0), 0.0, dt)
        }
        assertTrue("Solver failed at $freqHz Hz", ok)

        val settings = ScopeSettings(
            ch1 = ScopeSettings().ch1.copy(probe = ScopeProbeRef("V1", 0)),
            timePerDivSec = tDiv
        )
        val frame = ring.buildFrame(settings, pixelColumns = 240, slowMo = false, shortestSourcePeriodSec = period)
        val m = frame.ch1Meas

        assertEquals("Vpp at $freqHz Hz", ampV * 2.0, m.vpp, ampV * 2.0 * 0.02)
        assertEquals("Vrms at $freqHz Hz", ampV / kotlin.math.sqrt(2.0), m.vRms, ampV * 0.02)
        assertEquals("Freq at $freqHz Hz", freqHz, m.freqHz, freqHz * 0.015)
        assertTrue("Trace should trigger at $freqHz Hz", frame.triggered)
    }

    @Test fun ac1kHzMatchesSpec() = runAcTest(1_000.0)
    @Test fun ac100HzMatchesSpec() = runAcTest(100.0)
    @Test fun ac100kHzMatchesSpec() = runAcTest(100_000.0)
    @Test fun ac1MHzMatchesSpec() = runAcTest(1_000_000.0)

    @Test
    fun rcLowPassAtCutoffHas0707GainAnd45DegLag() {
        val r = 100.0
        val cVal = 400e-9
        val fc = 1.0 / (2.0 * Math.PI * r * cVal) // ~3978.87 Hz

        var c = LabCircuit(settings = LabSettings(integration = IntegrationMethod.TRAPEZOIDAL))
        c = LabEditorOps.addPart(c, "ac_source", -4, 0, id = "V1", params = mapOf("amp" to 5.0, "f" to fc)).first
        c = LabEditorOps.addPart(c, "resistor", 0, -2, id = "R1", params = mapOf("r" to r)).first
        c = LabEditorOps.addPart(c, "capacitor", 4, 0, id = "C1", params = mapOf("c" to cVal)).first
        c = LabEditorOps.addPart(c, "ground", -4, 4, id = "G1").first
        c = LabEditorOps.addWire(c, PinRef("V1", 0), PinRef("R1", 0))
        c = LabEditorOps.addWire(c, PinRef("R1", 1), PinRef("C1", 0))
        c = LabEditorOps.addWire(c, PinRef("C1", 1), PinRef("G1", 0))
        c = LabEditorOps.addWire(c, PinRef("V1", 1), PinRef("G1", 0))

        val sim = Simulator(c)
        val period = 1.0 / fc
        val dt = ScopeRingBuffer.computeDt(period / 4.0, period)
        sim.setTimeStep(dt)

        val ring = ScopeRingBuffer(8192)
        // Settle 8 periods then record 6 periods
        sim.step(((8.0 * period) / dt).toInt())
        val ok = sim.stepWithCallback(((6.0 * period) / dt).toInt()) { s ->
            ring.push(s.pinVoltage("V1", 0), s.pinVoltage("C1", 0), dt)
        }
        assertTrue(ok)

        val frame = ring.buildFrame(ScopeSettings(timePerDivSec = period / 4.0), 240, false, period)
        val gain = frame.ch2Meas.vpp / frame.ch1Meas.vpp
        assertEquals("RC cutoff gain", 0.707, gain, 0.03)
        assertTrue("Phase should lag ~-45 deg, got ${frame.phaseDeg}", abs(frame.phaseDeg + 45.0) < 4.5)
    }

    @Test
    fun peakDetectPreservesSingleSampleSpike() {
        val data = FloatArray(1000) { 0f }
        data[500] = 9.5f
        val outMin = FloatArray(50)
        val outMax = FloatArray(50)
        ScopeRingBuffer.extractColumns(data, 0.0, 1000.0, 50, useSinc = false, outMin, outMax)
        assertEquals(9.5f, outMax.maxOrNull() ?: 0f, 0.01f)
    }

    @Test
    fun dynamicDtRespects1nsFloor() {
        assertEquals(ScopeConstants.MIN_DT_SEC, ScopeRingBuffer.computeDt(1e-9, 1e-10), 1e-15)
        assertEquals(5e-9, ScopeRingBuffer.computeDt(1e-6, 1e-6), 1e-12)
    }

    @Test
    fun fftDetectsFundamentalPeak() {
        val n = 512
        val cycles = 16.0
        val wave = FloatArray(n) { i -> kotlin.math.sin(2.0 * Math.PI * cycles * i / n).toFloat() }
        val fft = ScopeRingBuffer.computeFftHann(wave, 512)
        var peakBin = 0
        for (i in 1 until fft.size) if (fft[i] > fft[peakBin]) peakBin = i
        assertTrue("FFT peak expected near bin 16, got $peakBin", abs(peakBin - 16) <= 1)
    }
}
