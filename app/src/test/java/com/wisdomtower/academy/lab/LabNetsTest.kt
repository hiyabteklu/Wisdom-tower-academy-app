package com.wisdomtower.academy.lab

import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.LabNets
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.PinRef
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Unit tests for Virtual Lab V3 electrical net traversal helper [LabNets]. */
class LabNetsTest {
    private fun p(id: String, pin: Int) = PinRef(id, pin)

    @Test
    fun singleWireConnectsExactTwoPins() {
        var c = LabCircuit()
        c = LabEditorOps.addPart(c, "dc_source", -4, 0, id = "V1").first
        c = LabEditorOps.addPart(c, "resistor", 2, 0, id = "R1").first
        c = LabEditorOps.addWire(c, p("V1", 0), p("R1", 0), id = "W1")

        val net = LabNets.netForWire(c, "W1")
        assertNotNull(net)
        net!!
        assertEquals(setOf(p("V1", 0), p("R1", 0)), net.pins)
        assertEquals(setOf("W1"), net.wireIds)
        assertEquals(2, net.componentPinCount)
        assertTrue(net.junctionIds.isEmpty())
        assertFalse(net.hasGround)
    }

    @Test
    fun junctionJoinsMultipleBranchesAndExcludesJunctionFromComponentPinCount() {
        var c = LabCircuit()
        c = LabEditorOps.addPart(c, "dc_source", -6, 0, id = "V1").first
        c = LabEditorOps.addPart(c, "resistor", 0, -3, id = "R1").first
        c = LabEditorOps.addPart(c, "resistor", 0, 3, id = "R2").first
        c = LabEditorOps.addPart(c, "ground", -6, 6, id = "GND1").first

        // Join V1:0 to both R1:0 and R2:0 via a shared junction node
        c = LabEditorOps.addPart(c, "junction", -2, 0, id = "J1").first
        c = LabEditorOps.addWire(c, p("V1", 0), p("J1", 0), id = "W1")
        c = LabEditorOps.addWire(c, p("J1", 0), p("R1", 0), id = "W2")
        c = LabEditorOps.addWire(c, p("J1", 0), p("R2", 0), id = "W3")

        // Separate ground net
        c = LabEditorOps.addWire(c, p("V1", 1), p("GND1", 0), id = "W4")

        val topNet = LabNets.netForPin(c, p("R1", 0))!!
        assertEquals(setOf("W1", "W2", "W3"), topNet.wireIds)
        assertEquals(setOf("J1"), topNet.junctionIds)
        assertEquals(3, topNet.componentPinCount)
        assertFalse(topNet.hasGround)

        val gndNet = LabNets.netForWire(c, "W4")!!
        assertTrue(gndNet.hasGround)
        assertEquals(setOf("W4"), gndNet.wireIds)
        assertEquals(2, gndNet.componentPinCount)
    }

    @Test
    fun attachedWiresForPartReturnsOnlyDirectConnections() {
        var c = LabCircuit()
        c = LabEditorOps.addPart(c, "dc_source", -6, 0, id = "V1").first
        c = LabEditorOps.addPart(c, "resistor", 0, 0, id = "R1").first
        c = LabEditorOps.addPart(c, "resistor", 6, 0, id = "R2").first
        c = LabEditorOps.addWire(c, p("V1", 0), p("R1", 0), id = "W1")
        c = LabEditorOps.addWire(c, p("R1", 1), p("R2", 0), id = "W2")

        assertEquals(setOf("W1", "W2"), LabNets.attachedWiresForPart(c, "R1"))
        assertEquals(setOf("W1"), LabNets.attachedWiresForPart(c, "V1"))
        assertNull(LabNets.netForWire(c, "MISSING"))
        assertNull(LabNets.netForPin(c, p("MISSING", 0)))
    }
}
