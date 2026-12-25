package com.wisdomtower.academy.lab

import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.model.IntegrationMethod
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabSettings
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.scope.SweepRecorder
import com.wisdomtower.academy.data.lab.scope.SweepState
import com.wisdomtower.academy.data.lab.scope.TriggerEdge
import com.wisdomtower.academy.data.lab.scope.TriggerMode
import com.wisdomtower.academy.data.lab.sim.Simulator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

/**
 * Unit tests for Virtual Lab V3 [SweepRecorder] (Section 6 requirements):
 *  - 1 kHz, 5 V peak sine reads 10.0 Vpp and 1.000 kHz within 1%.
 *  - Two successive triggered sweeps match column for column.
 *  - Halfway through a sweep, columns past 300 are empty.
 *  - In the RC low-pass example, CH1/CH2 = 0.707 within 2%.
 */
class SweepRecorderTest {

    @Test
    fun oneKilohertzFiveVoltPeakSineReadsVppAndFrequencyWithinOnePercent() {
        val recorder = SweepRecorder(channelCount = 1)
        recorder.setTimeDiv(5e-4) // screen = 5 ms (5 full cycles of 1 kHz)
        recorder.configureTrigger(0, 0.0, TriggerEdge.RISING, TriggerMode.AUTO)

        val freq = 1000.0
        val amp = 5.0
        val dt = SweepRecorder.recommendedDtSec(recorder.timeDivSec, 1.0 / freq)
        val totalSteps = ((recorder.screenSec * 2.2) / dt).toInt()
        val buf = DoubleArray(1)

        for (i in 0..totalSteps) {
            val t = i * dt
            buf[0] = amp * sin(2.0 * PI * freq * t)
            recorder.pushSample(t, buf)
        }

        val meas = recorder.measurements(0)
        assertNotNull("Expected completed sweep measurements", meas)
        meas!!
        assertEquals(10.0, meas.vpp, 10.0 * 0.01)
        assertEquals(1000.0, meas.freqHz, 1000.0 * 0.01)
    }

    @Test
    fun twoSuccessiveTriggeredSweepsMatchColumnForColumn() {
        val recorder = SweepRecorder(channelCount = 1)
        recorder.setTimeDiv(5e-4) // screen = 5 ms = 5 exact cycles of 1 kHz
        recorder.configureTrigger(0, 0.0, TriggerEdge.RISING, TriggerMode.NORMAL)

        val freq = 1000.0
        val dt = SweepRecorder.recommendedDtSec(recorder.timeDivSec, 1.0 / freq)
        val buf = DoubleArray(1)

        var firstCompleted: Pair<FloatArray, FloatArray>? = null
        var secondCompleted: Pair<FloatArray, FloatArray>? = null
        var prevCount = 0

        var step = 0
        val maxSteps = ((recorder.screenSec * 4.5) / dt).toInt()
        while (step <= maxSteps && secondCompleted == null) {
            val t = step * dt
            buf[0] = 5.0 * sin(2.0 * PI * freq * t)
            recorder.pushSample(t, buf)
            if (recorder.completedSweepCount > prevCount) {
                prevCount = recorder.completedSweepCount
                val ch = recorder.channels[0]
                if (prevCount == 2) {
                    // Sweep 1 started immediately at t=0; sweep 2 and sweep 3 are triggered
                    firstCompleted = Pair(ch.prevMin.copyOf(), ch.prevMax.copyOf())
                } else if (prevCount == 3) {
                    secondCompleted = Pair(ch.prevMin.copyOf(), ch.prevMax.copyOf())
                }
            }
            step++
        }

        assertNotNull("Need first triggered sweep", firstCompleted)
        assertNotNull("Need second triggered sweep", secondCompleted)
        val (minA, maxA) = firstCompleted!!
        val (minB, maxB) = secondCompleted!!
        for (col in 0 until SweepRecorder.COLUMNS) {
            assertEquals("min mismatch at col $col", minA[col], minB[col], 1e-3f)
            assertEquals("max mismatch at col $col", maxA[col], maxB[col], 1e-3f)
        }
    }

    @Test
    fun halfwayThroughSweepColumnsPast300AreEmpty() {
        val recorder = SweepRecorder(channelCount = 1)
        recorder.setTimeDiv(5e-4) // screen = 5 ms
        val dt = 5e-6
        val buf = DoubleArray(1)

        // Push up to exactly half of screenSec (2.5 ms => beam at column ~300)
        val halfSteps = (2.5e-3 / dt).toInt()
        for (i in 0 until halfSteps) {
            val t = i * dt
            buf[0] = 3.0 * sin(2.0 * PI * 1000.0 * t)
            recorder.pushSample(t, buf)
        }

        val curMin = FloatArray(SweepRecorder.COLUMNS)
        val curMax = FloatArray(SweepRecorder.COLUMNS)
        val curHas = BooleanArray(SweepRecorder.COLUMNS)
        val prevMin = FloatArray(SweepRecorder.COLUMNS)
        val prevMax = FloatArray(SweepRecorder.COLUMNS)
        val prevHas = BooleanArray(SweepRecorder.COLUMNS)

        val meta = recorder.snapshotChannel(0, curMin, curMax, curHas, prevMin, prevMax, prevHas)
        assertEquals(SweepState.SWEEPING, meta.state)
        assertTrue("Expected beam near column 300, got ${meta.beamColumn}", meta.beamColumn in 295..300)
        assertNull("Measurements must stay null before first complete sweep", meta.measurements)
        for (col in 301 until SweepRecorder.COLUMNS) {
            assertFalse("Column $col past 300 must be empty halfway through sweep", curHas[col])
        }
    }

    @Test
    fun rcLowPassExampleMeasuresCh1OverCh2Equals0707WithinTwoPercent() {
        val dt = 5e-6
        var c = LabCircuit(
            name = "RC Low-Pass",
            settings = LabSettings(timeStepSec = dt, integration = IntegrationMethod.TRAPEZOIDAL)
        )
        c = LabEditorOps.addPart(c, "ac_source", -6, 0, id = "V1", params = mapOf("amp" to 2.0, "f" to 1591.5)).first
        c = LabEditorOps.addPart(c, "resistor", -1, -3, id = "R1", params = mapOf("r" to 1000.0)).first
        c = LabEditorOps.addPart(c, "capacitor", 4, 0, rotation = 90, id = "C1", params = mapOf("c" to 100e-9)).first
        c = LabEditorOps.addPart(c, "ground", -6, 6, id = "GND1").first
        c = LabEditorOps.addWire(c, PinRef("V1", 0), PinRef("R1", 0))
        c = LabEditorOps.addWire(c, PinRef("R1", 1), PinRef("C1", 0))
        c = LabEditorOps.addWire(c, PinRef("C1", 1), PinRef("V1", 1))
        c = LabEditorOps.addWire(c, PinRef("V1", 1), PinRef("GND1", 0))

        val sim = Simulator(c)
        val recorder = SweepRecorder(channelCount = 2)
        recorder.setTimeDiv(5e-4) // screen = 5 ms (~8 cycles at 1591.5 Hz)
        recorder.configureTrigger(1, 0.0, TriggerEdge.RISING, TriggerMode.AUTO)

        val voltages = DoubleArray(2)
        // Step past startup transient (> 5*tau = 0.5 ms) and complete 2 full sweeps.
        while (recorder.completedSweepCount < 2) {
            assertTrue(sim.step(1))
            voltages[0] = sim.pinVoltage("C1", 0) // CH1 = Vout
            voltages[1] = sim.pinVoltage("V1", 0) // CH2 = Vin
            recorder.pushSample(sim.timeSec, voltages)
        }

        val ch1 = recorder.measurements(0)
        val ch2 = recorder.measurements(1)
        assertNotNull(ch1)
        assertNotNull(ch2)
        val ratio = ch1!!.vpp / ch2!!.vpp
        assertEquals("Expected RC low-pass gain ~0.707 at cutoff, got $ratio", 0.707, ratio, 0.707 * 0.02)
    }

    @Test
    fun slowdownLabelAndSingleModeStopAfterOneSweep() {
        assertNull(SweepRecorder.slowdownLabel(2.0))
        assertEquals("slowed 300x", SweepRecorder.slowdownLabel(0.005))

        val recorder = SweepRecorder(channelCount = 1)
        recorder.setTimeDiv(1e-3) // screen = 10 ms
        recorder.configureTrigger(0, 0.0, TriggerEdge.RISING, TriggerMode.SINGLE)
        recorder.armSingle()
        val buf = DoubleArray(1)
        val dt = 1e-4
        for (i in 0..200) {
            val t = i * dt
            buf[0] = 2.0 * sin(2.0 * PI * 200.0 * t)
            recorder.pushSample(t, buf)
        }
        assertEquals(SweepState.STOPPED, recorder.state)
        assertEquals(1, recorder.completedSweepCount)
        assertFalse(recorder.singleArmed)
    }
}
