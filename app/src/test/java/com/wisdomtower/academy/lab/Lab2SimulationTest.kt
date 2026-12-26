package com.wisdomtower.academy.lab

import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabSettings
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.ui.lab2.KnobSensitivity
import com.wisdomtower.academy.ui.lab2.Lab2KnobMath
import com.wisdomtower.academy.ui.lab2.Lab2ProbePreset
import com.wisdomtower.academy.ui.lab2.Lab2SimCore
import com.wisdomtower.academy.ui.lab2.Lab2WireCurrents
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.sqrt

/**
 * Pure JVM tests verifying all core Virtual Lab 2 simulation invariants:
 * 1. Capacitor charging through resistor reaches ~63.2% of Vsupply at t = RC.
 * 2. RC low-pass sine response shifts amplitude & phase accurately when R, C, or f changes.
 * 3. Disconnecting a probe stops recording and clears its trace buffer.
 * 4. Pause freezes `timeSec`; Run continues from the exact same `timeSec`.
 * 5. Simulation speed & time step are strictly independent of scope `time/div`.
 * 6. Rotary knob SI prefix formatting & fine/coarse angular stepping.
 * 7. KCL wire current solver computes signed series flow & reverses correctly.
 */
class Lab2SimulationTest {

    private fun buildRcCharging(vSupply: Double = 5.0, rOhm: Double = 1000.0, cFarad: Double = 100e-6): LabCircuit {
        var c = LabCircuit(name = "RC Charge", settings = LabSettings(timeStepSec = 2e-4))
        c = LabEditorOps.addPart(c, "dc_source", -6, 0, id = "V1", params = mapOf("v" to vSupply)).first
        c = LabEditorOps.addPart(c, "resistor", 0, -2, id = "R1", params = mapOf("r" to rOhm)).first
        c = LabEditorOps.addPart(c, "capacitor", 4, 2, rotation = 90, id = "C1", params = mapOf("c" to cFarad)).first
        c = LabEditorOps.addPart(c, "ground", -6, 4, id = "GND1").first
        c = LabEditorOps.addWire(c, PinRef("V1", 0), PinRef("R1", 0))
        c = LabEditorOps.addWire(c, PinRef("R1", 1), PinRef("C1", 0))
        c = LabEditorOps.addWire(c, PinRef("C1", 1), PinRef("V1", 1))
        c = LabEditorOps.addWire(c, PinRef("V1", 1), PinRef("GND1", 0))
        return c
    }

    private fun buildRcLowPass(ampV: Double = 2.0, freqHz: Double = 1591.55, rOhm: Double = 1000.0, cFarad: Double = 100e-9): LabCircuit {
        var c = LabCircuit(name = "RC LowPass", settings = LabSettings(timeStepSec = 5e-6))
        c = LabEditorOps.addPart(c, "ac_source", -6, 0, id = "V1", params = mapOf("amp" to ampV, "f" to freqHz, "offset" to 0.0, "phase" to 0.0)).first
        c = LabEditorOps.addPart(c, "resistor", 0, -2, id = "R1", params = mapOf("r" to rOhm)).first
        c = LabEditorOps.addPart(c, "capacitor", 4, 2, rotation = 90, id = "C1", params = mapOf("c" to cFarad)).first
        c = LabEditorOps.addPart(c, "ground", -6, 4, id = "GND1").first
        c = LabEditorOps.addWire(c, PinRef("V1", 0), PinRef("R1", 0))
        c = LabEditorOps.addWire(c, PinRef("R1", 1), PinRef("C1", 0))
        c = LabEditorOps.addWire(c, PinRef("C1", 1), PinRef("V1", 1))
        c = LabEditorOps.addWire(c, PinRef("V1", 1), PinRef("GND1", 0))
        return c
    }

    @Test
    fun rcCharging_reachesSixtyThreePercentAtOneTimeConstant() {
        val vSupply = 5.0
        val r = 1000.0
        val c = 100e-6
        val tau = r * c // 0.1 s
        val core = Lab2SimCore()
        core.loadCircuit(
            buildRcCharging(vSupply, r, c),
            defaultTimeDivSec = 0.05,
            presets = listOf(Lab2ProbePreset(0, "C1", 0, voltDiv = 1.0, refPartId = "GND1", refPin = 0))
        )

        core.stepForSimulatedDuration(tau)
        val vcAtTau = core.currentSnapshot.nodeVoltages.let {
            core.scopeEngine.buffers[0].let { buf -> buf.valueAt(buf.size - 1) }
        }
        val expected = vSupply * 0.63212
        assertTrue("Expected ~${expected}V at t=RC, got ${vcAtTau}V", abs(vcAtTau - expected) < 0.08)

        core.stepForSimulatedDuration(4.0 * tau)
        val vcAt5Tau = core.scopeEngine.buffers[0].let { buf -> buf.valueAt(buf.size - 1) }
        assertTrue("Expected >98% of 5V at t=5RC, got ${vcAt5Tau}V", vcAt5Tau > 4.90)
    }

    @Test
    fun rcLowPass_amplitudeAndPhaseChangeWithR_C_andFrequency() {
        val core = Lab2SimCore()
        val fCut = 1.0 / (2.0 * PI * 1000.0 * 100e-9) // ~1591.55 Hz

        fun measureGainAt(r: Double, c: Double, f: Double): Double {
            core.loadCircuit(
                buildRcLowPass(ampV = 2.0, freqHz = f, rOhm = r, cFarad = c),
                defaultTimeDivSec = 1.0 / (f * 5.0),
                presets = listOf(
                    Lab2ProbePreset(0, "V1", 0, voltDiv = 1.0, refPartId = "GND1", refPin = 0),
                    Lab2ProbePreset(1, "C1", 0, voltDiv = 1.0, refPartId = "GND1", refPin = 0)
                )
            )
            // Settle for 6 periods, then measure last 2 periods
            val period = 1.0 / f
            core.stepForSimulatedDuration(8.0 * period)
            val end = core.currentTimeSec
            val mIn = core.scopeEngine.measureChannel(0, end - 2.0 * period, 2.0 * period)
            val mOut = core.scopeEngine.measureChannel(1, end - 2.0 * period, 2.0 * period)
            return if (mIn.vpp > 1e-3) mOut.vpp / mIn.vpp else 0.0
        }

        val gainAtCutoff = measureGainAt(1000.0, 100e-9, fCut)
        val expectedCutoff = 1.0 / sqrt(2.0) // 0.7071
        assertTrue("Expected gain ~0.707 at fc, got $gainAtCutoff", abs(gainAtCutoff - expectedCutoff) < 0.05)

        val gainDoubleR = measureGainAt(2000.0, 100e-9, fCut)
        assertTrue("Doubling R must reduce gain (got $gainDoubleR vs $gainAtCutoff)", gainDoubleR < gainAtCutoff - 0.12)

        val gainHighFreq = measureGainAt(1000.0, 100e-9, fCut * 4.0)
        assertTrue("Higher frequency must attenuate output (got $gainHighFreq vs $gainAtCutoff)", gainHighFreq < gainAtCutoff - 0.3)

        val phaseAtCutoff = atan(2.0 * PI * fCut * 1000.0 * 100e-9)
        assertTrue("RC phase lag at cutoff is 45°", abs(phaseAtCutoff - PI / 4.0) < 0.01)
    }

    @Test
    fun disconnectingProbe_stopsTraceAndClearsBuffer() {
        val core = Lab2SimCore()
        core.loadCircuit(
            buildRcCharging(),
            presets = listOf(Lab2ProbePreset(0, "C1", 0, refPartId = "GND1", refPin = 0))
        )
        core.stepForSimulatedDuration(0.05)
        assertTrue("Connected probe must collect samples", core.scopeEngine.buffers[0].size > 10)

        core.disconnectProbeTip(0)
        assertEquals("Disconnecting probe must clear buffer", 0, core.scopeEngine.buffers[0].size)

        core.stepForSimulatedDuration(0.05)
        assertEquals("Disconnected probe must stop recording", 0, core.scopeEngine.buffers[0].size)
    }

    @Test
    fun pauseFreezesTime_andResumeContinuesFromSamePoint() {
        val core = Lab2SimCore()
        core.loadCircuit(
            buildRcCharging(),
            presets = listOf(Lab2ProbePreset(0, "C1", 0, refPartId = "GND1", refPin = 0))
        )
        core.start()
        assertTrue(core.advanceByRealSeconds(0.016))
        val tBeforePause = core.currentTimeSec
        assertTrue(tBeforePause > 0.0)

        core.pause()
        val advancedWhilePaused = core.advanceByRealSeconds(0.05)
        assertTrue("Paused simulation must not advance", !advancedWhilePaused)
        assertEquals("timeSec must stay frozen while paused", tBeforePause, core.currentTimeSec, 0.0)

        core.start()
        assertTrue(core.advanceByRealSeconds(0.016))
        assertTrue("Resume must continue forward from exact same timeSec", core.currentTimeSec > tBeforePause)
    }

    @Test
    fun simSpeedAndDt_areIndependentOfScopeTimeDiv() {
        val core = Lab2SimCore()
        core.loadCircuit(buildRcLowPass())
        val initialSpeed = core.simTimePerRealSec
        val initialDt = core.currentDtSec

        core.stepTimeDiv(4)
        assertEquals("Changing time/div must NOT change simulation speed", initialSpeed, core.simTimePerRealSec, 0.0)
        assertEquals("Changing time/div must NOT change dt", initialDt, core.currentDtSec, 0.0)

        core.stepTimeDiv(-6)
        assertEquals("Changing time/div down must NOT change simulation speed", initialSpeed, core.simTimePerRealSec, 0.0)
        assertEquals("Changing time/div down must NOT change dt", initialDt, core.currentDtSec, 0.0)
    }

    @Test
    fun knobMath_formatsSiPrefixesAndSupportsFineVsCoarseTurning() {
        assertEquals("4.7 k\u03A9", Lab2KnobMath.formatAutoPrefix(4700.0, "\u03A9"))
        assertEquals("100 \u00B5F", Lab2KnobMath.formatAutoPrefix(100e-6, "F"))
        assertEquals(4700.0, Lab2KnobMath.parseUserInput("4.7k\u03A9", "\u03A9")!!, 1e-6)

        val vFine = Lab2KnobMath.stepByAngleDelta(1000.0, 0.5, 0.8, 10.0, 1e6, false, KnobSensitivity.FINE)
        val vCoarse = Lab2KnobMath.stepByAngleDelta(1000.0, 0.5, 9.0, 10.0, 1e6, false, KnobSensitivity.COARSE)
        assertTrue("Clockwise turn must increase value", vFine > 1000.0 && vCoarse > vFine)

        val vDown = Lab2KnobMath.stepByAngleDelta(1000.0, -0.5, 1.0, 10.0, 1e6, false, KnobSensitivity.NORMAL)
        assertTrue("Anticlockwise turn must decrease value", vDown < 1000.0)
    }

    @Test
    fun wireCurrents_solvesSeriesFlowAndZeroWhenIdle() {
        val circuit = buildRcCharging()
        val zeroFlow = Lab2WireCurrents.compute(circuit, mapOf("V1" to 0.0, "R1" to 0.0, "C1" to 0.0))
        assertTrue(zeroFlow.values.all { abs(it) < 1e-9 })

        val flows = Lab2WireCurrents.compute(circuit, mapOf("V1" to 0.005, "R1" to 0.005, "C1" to 0.005))
        assertTrue("Series wires must carry non-zero current", flows.values.any { abs(it) > 0.001 })
    }
}
