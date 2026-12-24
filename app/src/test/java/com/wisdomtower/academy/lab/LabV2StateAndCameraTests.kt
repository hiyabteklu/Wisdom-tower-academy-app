package com.wisdomtower.academy.lab

import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.board3d.BoardCamera
import com.wisdomtower.academy.data.lab.board3d.BoardProjector
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.model.PinDef
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.model.pinGridPos
import com.wisdomtower.academy.data.lab.sim.Simulator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LabV2StateAndCameraTests {

    @Test
    fun capacitorVoltageAndTimeCarryOverAcrossValueEdit() {
        var c = LabCircuit()
        c = LabEditorOps.addPart(c, "dc_source", -4, 0, id = "V1", params = mapOf("v" to 5.0)).first
        c = LabEditorOps.addPart(c, "resistor", 0, -2, id = "R1", params = mapOf("r" to 1000.0)).first
        c = LabEditorOps.addPart(c, "capacitor", 4, 0, id = "C1", params = mapOf("c" to 100e-6)).first
        c = LabEditorOps.addPart(c, "ground", -4, 4, id = "G1").first
        c = LabEditorOps.addWire(c, PinRef("V1", 0), PinRef("R1", 0))
        c = LabEditorOps.addWire(c, PinRef("R1", 1), PinRef("C1", 0))
        c = LabEditorOps.addWire(c, PinRef("C1", 1), PinRef("G1", 0))
        c = LabEditorOps.addWire(c, PinRef("V1", 1), PinRef("G1", 0))

        val sim1 = Simulator(c)
        sim1.setTimeStep(2e-4)
        sim1.step(250) // t = 0.05 s -> capacitor partially charged
        val vcBefore = sim1.pinVoltage("C1", 0)
        val tBefore = sim1.timeSec
        assertTrue("Cap should have charged meaningfully", vcBefore > 1.0 && vcBefore < 4.5)

        val edited = LabEditorOps.updateParam(c, "R1", "r", 2000.0)
        val sim2 = Simulator(edited)
        sim2.carryStateFrom(sim1)
        assertEquals(tBefore, sim2.timeSec, 1e-9)
        sim2.setTimeStep(2e-4)
        sim2.step(1)
        val vcAfter = sim2.pinVoltage("C1", 0)
        assertEquals("Cap voltage preserved across resistor edit", vcBefore, vcAfter, 0.15)
    }

    @Test
    fun flipPartMirrorsHorizontalPinCoordinates() {
        val part = LabPart("R1", "resistor", x = 4, y = 2, rotation = 0, flipped = false)
        val pin0 = PinDef(0, "a", -2, 0)
        assertEquals(Pair(2, 2), pinGridPos(part, pin0))
        assertEquals(Pair(6, 2), pinGridPos(part.copy(flipped = true), pin0))
    }

    @Test
    fun boardProjectorRayPlaneRoundTripIsAccurate() {
        val projector = BoardProjector()
        projector.update(BoardCamera.ISO_3D, 1080f, 720f)
        val screen = FloatArray(2)
        val world = FloatArray(2)

        val wx = 3.5f
        val wy = -2.0f
        val depth = projector.project(wx, wy, 0f, screen)
        assertTrue(depth > 0f)
        assertTrue(projector.screenToBoardPlane(screen[0], screen[1], 0f, world))
        assertEquals(wx, world[0], 0.02f)
        assertEquals(wy, world[1], 0.02f)
    }
}
