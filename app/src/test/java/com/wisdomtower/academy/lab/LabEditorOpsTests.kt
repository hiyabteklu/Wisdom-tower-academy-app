package com.wisdomtower.academy.lab

import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.LabJsonCodec
import com.wisdomtower.academy.data.lab.LabUndoStack
import com.wisdomtower.academy.data.lab.PartCatalog
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.PinRef
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Covers P3 (editor ops), P6 (undo/redo & versioned JSON codec), and catalog integrity. */
class LabEditorOpsTests {
    @Test
    fun editRotateDuplicateDeleteAndJunction() {
        var c = LabCircuit(name = "EditTest")
        val r1Res = LabEditorOps.addPart(c, "resistor", 0, 0, id = "R1")
        c = r1Res.first
        val v1Res = LabEditorOps.addPart(c, "dc_source", -4, 0, id = "V1")
        c = v1Res.first
        c = LabEditorOps.movePart(c, "R1", 2, 0)
        assertEquals(2, c.parts.first { it.id == "R1" }.x)

        c = LabEditorOps.rotatePart(c, "R1", 90)
        assertEquals(90, c.parts.first { it.id == "R1" }.rotation)

        c = LabEditorOps.addWire(c, PinRef("V1", 0), PinRef("R1", 0), id = "W1")
        val jRes = LabEditorOps.addJunctionOnWire(c, "W1", -1, 0)
        c = jRes.first
        assertNotNull(jRes.second)
        assertEquals(2, c.wires.size)

        val dup = LabEditorOps.duplicatePart(c, "R1")
        c = dup.first
        assertNotNull(dup.second)
        assertEquals(4, c.parts.size)

        c = LabEditorOps.deletePart(c, "R1")
        assertTrue(c.parts.none { it.id == "R1" })
        assertTrue(c.wires.none { it.from.partId == "R1" || it.to.partId == "R1" })
    }

    @Test
    fun undoRedoAndJsonRoundTrip() {
        val undo = LabUndoStack()
        val c0 = LabCircuit(name = "Divider")
        undo.push(c0)
        val c1 = LabEditorOps.addPart(c0, "resistor", 0, 0, id = "R1", params = mapOf("r" to 4700.0)).first
        assertTrue(undo.canUndo)
        assertEquals(c0, undo.undo(c1))
        assertEquals(c1, undo.redo(c0))

        val json = LabJsonCodec.encode(c1)
        assertTrue(json.contains("\"version\":1"))
        val decoded = LabJsonCodec.decode(json)
        assertNotNull(decoded)
        assertEquals("Divider", decoded?.name)
        assertEquals(4700.0, decoded?.parts?.first()?.params?.get("r") ?: 0.0, 1e-9)
    }

    @Test
    fun catalogHasNoDuplicateTypes() {
        val types = PartCatalog.all.map { it.type }
        assertEquals(types.size, types.toSet().size)
    }
}
