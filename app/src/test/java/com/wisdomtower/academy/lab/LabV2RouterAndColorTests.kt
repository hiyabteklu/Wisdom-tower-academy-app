package com.wisdomtower.academy.lab

import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.LabJsonCodec
import com.wisdomtower.academy.data.lab.board3d.ResistorColorBands
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.route.CircuitTidy
import com.wisdomtower.academy.data.lab.route.WireRouter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LabV2RouterAndColorTests {

    @Test
    fun resistorColorBandsMatchStandardEiaValues() {
        assertEquals(listOf("brown", "black", "red", "gold"), ResistorColorBands.bandNames4(1_000.0))
        assertEquals(listOf("yellow", "violet", "red", "gold"), ResistorColorBands.bandNames4(4_700.0))
        assertEquals(listOf("brown", "black", "orange", "gold"), ResistorColorBands.bandNames4(10_000.0))
        assertEquals(listOf("red", "red", "brown", "gold"), ResistorColorBands.bandNames4(220.0))
    }

    @Test
    fun routerIsDeterministicAndManhattanOnly() {
        var c = LabCircuit()
        c = LabEditorOps.addPart(c, "dc_source", -6, 0, id = "V1").first
        c = LabEditorOps.addPart(c, "resistor", 2, -2, id = "R1").first
        c = LabEditorOps.addPart(c, "ground", -6, 4, id = "G1").first
        c = LabEditorOps.addWire(c, PinRef("V1", 0), PinRef("R1", 0), id = "W1")
        c = LabEditorOps.addWire(c, PinRef("R1", 1), PinRef("G1", 0), id = "W2")

        val run1 = WireRouter.routeAll(c)
        val run2 = WireRouter.routeAll(c)
        assertEquals(run1, run2)

        for (rw in run1.values) {
            for (i in 0 until rw.points.size - 1) {
                val a = rw.points[i]; val b = rw.points[i + 1]
                assertTrue("Segment must be orthogonal: $a -> $b", a.x == b.x || a.y == b.y)
            }
        }
    }

    @Test
    fun tidyPlacesSuppliesLeftAndGroundBottom() {
        var c = LabCircuit()
        c = LabEditorOps.addPart(c, "dc_source", 10, -10, id = "V1").first
        c = LabEditorOps.addPart(c, "resistor", 0, 0, id = "R1").first
        c = LabEditorOps.addPart(c, "ground", 5, -8, id = "G1").first
        val t = CircuitTidy.tidy(c)
        val v1 = t.parts.first { it.id == "V1" }
        val r1 = t.parts.first { it.id == "R1" }
        val g1 = t.parts.first { it.id == "G1" }
        assertTrue("Source should be left of resistor", v1.x < r1.x)
        assertTrue("Ground should be below resistor", g1.y > r1.y)
    }

    @Test
    fun legacyVersion1JsonLoadsWithSafeDefaults() {
        val oldJson = """
            {"version":1,"name":"Legacy","settings":{"showVoltages":true,"timeStepSec":0.00001},"parts":[{"id":"R1","type":"resistor","x":0,"y":0,"rotation":0,"label":"","params":{"r":4700}}],"wires":[]}
        """.trimIndent()
        val decoded = LabJsonCodec.decode(oldJson)
        assertNotNull(decoded)
        assertEquals("Legacy", decoded!!.name)
        assertEquals(false, decoded.parts.first().flipped)
        assertEquals(true, decoded.settings.breadboardMode)
    }

    @Test
    fun wireColorPersistsThroughJsonCodec() {
        var c = LabCircuit()
        c = LabEditorOps.addPart(c, "dc_source", -4, 0, id = "V1").first
        c = LabEditorOps.addPart(c, "ground", -4, 4, id = "G1").first
        c = LabEditorOps.addWire(c, PinRef("V1", 1), PinRef("G1", 0), id = "W1")
        c = LabEditorOps.updateWireColor(c, "W1", "red")
        val decoded = LabJsonCodec.decode(LabJsonCodec.encode(c))!!
        assertEquals("red", decoded.wires.first().color)
    }
}
