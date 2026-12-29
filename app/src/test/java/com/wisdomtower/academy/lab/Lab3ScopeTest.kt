package com.wisdomtower.academy.lab

import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabSettings
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.scope.LabScopeEngine
import com.wisdomtower.academy.data.lab.scope.ScopeConfig
import com.wisdomtower.academy.ui.lab.LabExperiments
import com.wisdomtower.academy.ui.lab2.Lab2ProbePreset
import com.wisdomtower.academy.ui.lab2.Lab2SimCore
import org.junit.Assert.assertEquals
import org.junit.Test

/** The scope trace must carry the simulated signal. */
class Lab3ScopeTest {
    @Test
    fun dividerTraceHasTwoThirdsOfSourceSwing() {
        var c = LabCircuit(name = "Divider", settings = LabSettings(timeStepSec = 5e-6))
        c = LabEditorOps.addPart(c, "ac_source", -6, 0, id = "V1", params = mapOf("amp" to 2.0, "f" to 1000.0, "offset" to 0.0, "phase" to 0.0)).first
        c = LabEditorOps.addPart(c, "resistor", 0, -2, id = "R1", params = mapOf("r" to 1000.0)).first
        c = LabEditorOps.addPart(c, "resistor", 4, 2, rotation = 90, id = "R2", params = mapOf("r" to 2000.0)).first
        c = LabEditorOps.addPart(c, "ground", -6, 4, id = "GND1").first
        c = LabEditorOps.addWire(c, PinRef("V1", 0), PinRef("R1", 0))
        c = LabEditorOps.addWire(c, PinRef("R1", 1), PinRef("R2", 0))
        c = LabEditorOps.addWire(c, PinRef("R2", 1), PinRef("V1", 1))
        c = LabEditorOps.addWire(c, PinRef("V1", 1), PinRef("GND1", 0))

        val core = Lab2SimCore()
        core.loadCircuit(c, 3e-4, listOf(Lab2ProbePreset(0, "R2", 0, refPartId = "GND1", refPin = 0)))
        core.stepForSimulatedDuration(0.003)
        val m = core.scopeEngine.measureChannel(0, core.currentTimeSec - 0.002, 0.002)
        assertEquals(4.0 * 2.0 / 3.0, m.vpp, 0.05)
    }

    /** 0.5 V peak sine at gain -10 gives a 10 Vpp output centred on 0 V. */
    @Test
    fun invertingOpAmpOutputMatchesGain() {
        val exp = LabExperiments.all.first { it.id == "opamp_inverting" }
        val core = Lab2SimCore()
        core.loadCircuit(exp.build(), exp.defaultTimeDivSec, listOf(Lab2ProbePreset(0, "P1", 0, refPartId = "GND1")))
        core.stepForSimulatedDuration(0.01)
        val m = core.scopeEngine.measureChannel(0, core.currentTimeSec - 0.005, 0.005)
        assertEquals(10.0, m.vpp, 0.25)
        assertEquals(0.0, m.vAvg, 0.25)
    }

    /** The trace scrolls: the newest sample stays near the right edge, sweep after sweep. */
    @Test
    fun newestSampleStaysOnScreen() {
        val engine = LabScopeEngine(capacityPerChannel = 8192)
        val config = ScopeConfig(timeDivSec = 5e-4)
        var t = 0.0
        repeat(6) {
            repeat(1500) {
                t += 5e-6
                engine.record(0, t, 1.0)
            }
            val start = engine.computeWindowStart(config)!!
            assertEquals(LabScopeEngine.LEAD_FRACTION, (t - start) / config.windowSec, 1e-6)
        }
    }
}
