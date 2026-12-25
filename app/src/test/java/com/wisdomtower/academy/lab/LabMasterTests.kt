package com.wisdomtower.academy.lab

import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.LabJsonCodec
import com.wisdomtower.academy.data.lab.NodeBuilder
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.manual.LabManualCatalog
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.route.WireRouter
import com.wisdomtower.academy.data.lab.scope.LabScopeEngine
import com.wisdomtower.academy.data.lab.scope.ScopeConfig
import com.wisdomtower.academy.data.lab.scope.TriggerEdge
import com.wisdomtower.academy.data.lab.scope.TriggerMode
import com.wisdomtower.academy.data.lab.sim.Simulator
import com.wisdomtower.academy.data.lab.view.LabTiltMath
import com.wisdomtower.academy.ui.lab.LabExperiments
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class LabMasterTests {

    @Test
    fun dotWiringAndJunctionDegreeAndCrossingIsolation() {
        var c = LabCircuit(name = "Junction Test")
        val (c1, j1) = LabEditorOps.addJunctionAt(c, 0, 0)
        val (c2, r1) = LabEditorOps.addPart(c1, "resistor", -4, 0, id = "R1")
        val (c3, r2) = LabEditorOps.addPart(c2, "resistor", 4, 0, id = "R2")
        val (c4, r3) = LabEditorOps.addPart(c3, "resistor", 0, 4, rotation = 90, id = "R3")
        c = LabEditorOps.addWire(c4, PinRef(r1.id, 1), PinRef(j1.id, 0))
        c = LabEditorOps.addWire(c, PinRef(j1.id, 0), PinRef(r2.id, 0))
        assertEquals(2, LabEditorOps.junctionDegree(c, j1.id)) // corner stays clean (no solid dot)

        // Adding 3rd wire triggers solid junction dot
        c = LabEditorOps.addWire(c, PinRef(j1.id, 0), PinRef(r3.id, 0))
        assertEquals(3, LabEditorOps.junctionDegree(c, j1.id))

        // JSON save/load preserves junctions
        val encoded = LabJsonCodec.encode(c)
        val decoded = LabJsonCodec.decode(encoded)
        assertNotNull(decoded)
        assertEquals(c.parts.size, decoded!!.parts.size)
        assertEquals(3, LabEditorOps.junctionDegree(decoded, j1.id))

        // Deleting a 2-wire junction stitches both sides cleanly
        val (s1, js) = LabEditorOps.addJunctionAt(LabCircuit(), 2, 2)
        val s2 = LabEditorOps.addPart(s1, "resistor", 0, 2, id = "RA").first
        val s3 = LabEditorOps.addPart(s2, "resistor", 4, 2, id = "RB").first
        val s4 = LabEditorOps.addWire(s3, PinRef("RA", 1), PinRef(js.id, 0))
        val s5 = LabEditorOps.addWire(s4, PinRef(js.id, 0), PinRef("RB", 0))
        val stitched = LabEditorOps.deleteJunction(s5, js.id)
        assertEquals(1, stitched.wires.size)
        assertTrue(stitched.parts.none { it.id == js.id })
    }

    @Test
    fun crossingWiresDoNotConnectAndProduceHopArc() {
        var c = LabCircuit(name = "Crossing Test")
        c = LabEditorOps.addPart(c, "dc_source", -6, 0, id = "V1", params = mapOf("v" to 5.0)).first
        c = LabEditorOps.addPart(c, "resistor", 6, 0, id = "R1", params = mapOf("r" to 1000.0)).first
        c = LabEditorOps.addPart(c, "dc_source", 0, -6, id = "V2", params = mapOf("v" to 10.0)).first
        c = LabEditorOps.addPart(c, "resistor", 0, 6, id = "R2", params = mapOf("r" to 1000.0)).first
        c = LabEditorOps.addWire(c, PinRef("V1", 0), PinRef("R1", 0))
        c = LabEditorOps.addWire(c, PinRef("V2", 0), PinRef("R2", 0))

        val nets = NodeBuilder.build(c)
        assertTrue("Crossing wires must NOT share an electrical node", nets.nodeOf("V1", 0) != nets.nodeOf("V2", 0))

        val (_, hops) = WireRouter.routeAll(c)
        assertTrue("Crossing wires should produce a hop arc", hops.isNotEmpty())
    }

    @Test
    fun wireRouterIsDeterministicAndOrthogonal() {
        val c = LabExperiments.byId("voltage_divider")!!.build()
        val (r1, h1) = WireRouter.routeAll(c)
        val (r2, h2) = WireRouter.routeAll(c)
        assertEquals(r1, r2)
        assertEquals(h1, h2)
        for ((_, pts) in r1) {
            for (i in 0 until pts.lastIndex) {
                val dx = pts[i + 1].x - pts[i].x
                val dy = pts[i + 1].y - pts[i].y
                assertTrue("Segment must be orthogonal", dx == 0 || dy == 0)
            }
        }
    }

    @Test
    fun tiltMathDeadzoneLimitsSnapAndInverseProjection() {
        val flat = LabTiltMath.flat(enabled = true)
        // Inside 15% deadzone: spin must stay 0
        val centerDrag = LabTiltMath.applyOrbitDrag(flat, 505f, 505f, 20f, -20f, 500f, 500f, 400f)
        assertEquals(0f, centerDrag.spinDeg, 1e-4f)
        assertTrue(centerDrag.tiltXDeg != 0f || centerDrag.tiltYDeg != 0f)

        // Bottom-left swipe up turns clockwise (+spin); bottom-right opposite (-spin)
        val bl = LabTiltMath.applyOrbitDrag(flat, 300f, 700f, 0f, -40f, 500f, 500f, 400f)
        val br = LabTiltMath.applyOrbitDrag(flat, 700f, 700f, 0f, -40f, 500f, 500f, 400f)
        assertTrue(bl.spinDeg > 0f)
        assertTrue(br.spinDeg < 0f)

        // Soft stop limits
        var extreme = flat
        repeat(80) {
            extreme = LabTiltMath.applyOrbitDrag(extreme, 800f, 500f, 50f, 80f, 500f, 500f, 400f)
        }
        assertTrue(abs(extreme.tiltXDeg) <= LabTiltMath.MAX_TILT_DEG + 1e-3f)
        assertTrue(abs(extreme.tiltYDeg) <= LabTiltMath.MAX_TILT_DEG + 1e-3f)
        assertTrue(abs(extreme.spinDeg) <= LabTiltMath.MAX_SPIN_DEG + 1e-3f)

        // Snap flat within 4 deg
        val nearFlat = flat.copy(tiltXDeg = 3.5f, tiltYDeg = -2.0f, spinDeg = 3.9f)
        val snapped = LabTiltMath.snapFlatIfNear(nearFlat)
        assertTrue(snapped.isFlat)

        // Inverse projection round-trip
        val tilted = flat.copy(tiltXDeg = 18f, tiltYDeg = -14f, spinDeg = 22f)
        val p = LabTiltMath.project(120f, -85f, tilted, 500f, 500f)
        val back = LabTiltMath.unproject(p.x, p.y, tilted, 500f, 500f)
        assertEquals(120f, back.x, 0.5f)
        assertEquals(-85f, back.y, 0.5f)
    }

    @Test
    fun scopeEngineMeasuresSineAndPreservesPeaks() {
        val engine = LabScopeEngine(capacityPerChannel = 8192)
        val f = 1000.0
        val amp = 2.0
        val dt = 5e-6
        var t = 0.0
        while (t <= 0.005) {
            engine.record(0, t, amp * sin(2.0 * PI * f * t))
            t += dt
        }
        val cfg = ScopeConfig(timeDivSec = 5e-4, triggerMode = TriggerMode.AUTO, triggerEdge = TriggerEdge.RISING, triggerLevelV = 0.0)
        val start = engine.computeWindowStart(cfg)
        assertNotNull(start)
        val m = engine.measureChannel(0, start!!, cfg.windowSec)
        assertEquals(4.0, m.vpp, 0.05)
        assertEquals(1.414, m.rms, 0.05)
        assertEquals(0.0, m.vAvg, 0.08)
        assertEquals(1000.0, m.freqHz, 20.0)

        // Peak-detect captures narrow spike
        engine.clearChannel(1)
        for (i in 0..1000) {
            val v = if (i == 500) 9.0 else 0.0
            engine.record(1, i * 1e-6, v)
        }
        val mn = FloatArray(100); val mx = FloatArray(100); val has = BooleanArray(100)
        engine.extractChannelColumns(1, 0.0, 1e-3, 100, mn, mx, has)
        assertTrue("Narrow spike must survive peak-detect", mx.maxOrNull()!! >= 8.9f)

        // Dynamic dt bounds from 100 Hz to 1 MHz
        assertTrue(LabScopeEngine.recommendedDtSec(1e-3, 1e-2) <= 5e-6)
        assertTrue(LabScopeEngine.recommendedDtSec(1e-6, 1e-6) >= 1e-9)
    }

    @Test
    fun manualsCoverEveryCatalogPartAndInstruments() {
        val missing = PartCatalog.all.filter { LabManualCatalog.component(it.type) == null }.map { it.type }
        assertTrue("Missing manual entries for: $missing", missing.isEmpty())
        assertTrue(LabManualCatalog.allInstruments.size >= 5)
        assertNotNull(LabManualCatalog.instrument("inst_sine_reading"))
    }

    @Test
    fun all18WorkedExamplesSolveWithoutError() {
        assertEquals(18, LabExperiments.all.size)
        for (exp in LabExperiments.all) {
            val sim = Simulator(exp.build())
            assertNull("${exp.id} failed validation", sim.lastError)
            assertTrue("${exp.id} failed stepping", sim.step(10))
        }

        // Exact numerical checks on key examples from VIRTUAL_LAB_MASTER.md §6
        run {
            val sim = Simulator(LabExperiments.byId("voltage_divider")!!.build())
            sim.step(10)
            assertEquals(5.0, sim.pinVoltage("P1", 0), 0.02)
        }
        run {
            val sim = Simulator(LabExperiments.byId("parallel_currents")!!.build())
            sim.step(10)
            assertEquals(0.018, abs(sim.partCurrent("AM1")), 0.001)
        }
        run {
            val sim = Simulator(LabExperiments.byId("thevenin")!!.build())
            sim.step(10)
            assertEquals(6.0, sim.pinVoltage("P1", 0), 0.05)
        }
        run {
            val sim = Simulator(LabExperiments.byId("rc_charging")!!.build())
            sim.setTimeStep(2e-4)
            sim.step(500) // t = 0.1 s
            assertEquals(3.16, sim.pinVoltage("P1", 0), 0.08)
        }
        run {
            val sim = Simulator(LabExperiments.byId("rl_rise")!!.build())
            sim.setTimeStep(2e-5)
            sim.step(50) // t = 1 ms
            assertEquals(0.0632, abs(sim.partCurrent("L1")), 0.005)
        }
        run {
            val sim = Simulator(LabExperiments.byId("zener_regulator")!!.build())
            sim.step(20)
            assertEquals(0.0147, abs(sim.partCurrent("AM1")), 0.002)
            assertEquals(0.0051, abs(sim.partCurrent("RL")), 0.001)
        }
        run {
            val sim = Simulator(LabExperiments.byId("led_resistor")!!.build())
            sim.step(20)
            assertEquals(0.0091, abs(sim.partCurrent("AM1")), 0.0025)
        }
        run {
            val sim = Simulator(LabExperiments.byId("transistor_switch")!!.build())
            sim.step(20)
            assertTrue("NPN should saturate near 0 V", sim.pinVoltage("P1", 0) < 0.35)
        }
        run {
            val sim = Simulator(LabExperiments.byId("opamp_inverting")!!.build())
            sim.step(10)
            assertEquals(-5.0, sim.pinVoltage("P1", 0), 0.05)
        }
        run {
            val sim = Simulator(LabExperiments.byId("opamp_noninverting")!!.build())
            sim.step(10)
            assertEquals(5.5, sim.pinVoltage("P1", 0), 0.05)
        }
    }
}
