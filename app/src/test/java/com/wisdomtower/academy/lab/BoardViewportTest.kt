package com.wisdomtower.academy.lab

import com.wisdomtower.academy.data.lab.LabEditorOps
import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.view.BoardViewport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Unit tests for Virtual Lab V3 pure-Kotlin camera & bounds controller [BoardViewport]. */
class BoardViewportTest {

    private fun simpleCircuit(): LabCircuit {
        var c = LabCircuit(name = "Simple")
        c = LabEditorOps.addPart(c, "dc_source", -6, 0, id = "V1", params = mapOf("v" to 5.0)).first
        c = LabEditorOps.addPart(c, "resistor", 0, 0, id = "R1", params = mapOf("r" to 1000.0)).first
        c = LabEditorOps.addPart(c, "ground", -6, 6, id = "GND1").first
        return c
    }

    @Test
    fun enforcesMinimumBoardSizeAndEightCellMargin() {
        val vp = BoardViewport()
        val small = simpleCircuit()
        vp.recomputeBoardBounds(small)
        assertTrue(vp.boardBounds.width >= BoardViewport.MIN_BOARD_WIDTH_CELLS)
        assertTrue(vp.boardBounds.height >= BoardViewport.MIN_BOARD_HEIGHT_CELLS)

        var wide = LabCircuit(name = "Wide")
        wide = LabEditorOps.addPart(wide, "resistor", -25, 0, id = "R1").first
        wide = LabEditorOps.addPart(wide, "resistor", 25, 0, id = "R2").first
        vp.recomputeBoardBounds(wide)
        assertTrue(vp.boardBounds.minX <= vp.circuitBounds.minX - BoardViewport.BOARD_MARGIN_CELLS)
        assertTrue(vp.boardBounds.maxX >= vp.circuitBounds.maxX + BoardViewport.BOARD_MARGIN_CELLS)
        assertTrue(vp.boardBounds.minY <= vp.circuitBounds.minY - BoardViewport.BOARD_MARGIN_CELLS)
        assertTrue(vp.boardBounds.maxY >= vp.circuitBounds.maxY + BoardViewport.BOARD_MARGIN_CELLS)
    }

    @Test
    fun fitCircuitCentersInFreeAreaWithinDefaultCellRange() {
        val density = 2f
        val safeTop = 120f
        val safeBottom = 180f
        val width = 1080f
        val height = 2200f
        val c = simpleCircuit()

        val vp = BoardViewport()
        vp.fitCircuit(c)
        vp.setViewport(width, height, safeTop, safeBottom, density, refit = true)

        assertTrue(
            "Expected default cell within 22..44 dp, got ${vp.defaultCellPx / density}",
            vp.defaultCellPx in (BoardViewport.MIN_DEFAULT_CELL_DP * density)..(BoardViewport.MAX_DEFAULT_CELL_DP * density)
        )
        assertEquals(vp.defaultCellPx.coerceIn(vp.minCellPx, vp.maxCellPx), vp.cellPx, 0.01f)

        val freeCenterY = safeTop + (height - safeTop - safeBottom) * 0.5f
        val screenCenterY = vp.gridToScreenY(vp.circuitBounds.centerY)
        // Either centered on the circuit or centered on the board when the board is shorter than the view.
        assertTrue(
            "Circuit center Y ($screenCenterY) should stay inside free area around $freeCenterY",
            kotlin.math.abs(screenCenterY - freeCenterY) < (vp.boardBounds.height * vp.cellPx)
        )
    }

    @Test
    fun zoomLimitsClampAndPinchKeepsCentroidFixed() {
        val vp = BoardViewport()
        val c = simpleCircuit()
        vp.fitCircuit(c)
        vp.setViewport(1080f, 1920f, 100f, 160f, density = 2f, refit = true)

        // Zoom way out clamps to minCellPx (whole board visible)
        vp.zoomAt(540f, 900f, 0.01f)
        assertEquals(vp.minCellPx, vp.cellPx, 0.01f)

        // Zoom way in clamps to 2x defaultCellPx
        vp.zoomAt(540f, 900f, 100f)
        assertEquals(vp.defaultCellPx * BoardViewport.MAX_ZOOM_FACTOR, vp.cellPx, 0.05f)

        // Mid-range pinch anchors grid coordinate under centroid
        vp.fitCircuit(c)
        val anchorX = 610f
        val anchorY = 820f
        val beforeGx = vp.screenToGridX(anchorX)
        val beforeGy = vp.screenToGridY(anchorY)
        vp.zoomAt(anchorX, anchorY, 1.35f)
        val afterSx = vp.gridToScreenX(beforeGx)
        val afterSy = vp.gridToScreenY(beforeGy)
        assertEquals(anchorX, afterSx, 1.5f)
        assertEquals(anchorY, afterSy, 1.5f)
    }

    @Test
    fun panCannotLoseBoardAndCentersSmallerAxis() {
        val vp = BoardViewport()
        val c = simpleCircuit()
        vp.fitCircuit(c)
        vp.setViewport(1080f, 1920f, 100f, 160f, density = 2f, refit = true)

        // At minimum zoom, entire board fits and must stay centered regardless of huge pan attempts.
        vp.zoomAt(540f, 960f, 0.01f)
        val centeredPanX = vp.panX
        val centeredPanY = vp.panY
        vp.panBy(100_000f, -100_000f)
        assertEquals(centeredPanX, vp.panX, 0.01f)
        assertEquals(centeredPanY, vp.panY, 0.01f)

        // At max zoom, board edges can never scroll past the view bounds.
        vp.zoomAt(540f, 960f, 100f)
        vp.panBy(100_000f, 100_000f)
        assertTrue(vp.gridToScreenX(vp.boardBounds.minX) <= 0.1f)
        assertTrue(vp.gridToScreenY(vp.boardBounds.minY) <= 100.1f)
        vp.panBy(-200_000f, -200_000f)
        assertTrue(vp.gridToScreenX(vp.boardBounds.maxX) >= 1079.9f)
        assertTrue(vp.gridToScreenY(vp.boardBounds.maxY) >= (1920f - 160f - 0.1f))
    }

    @Test
    fun findNearestFreeSpotAvoidsExistingPart() {
        val vp = BoardViewport()
        var c = LabCircuit()
        c = LabEditorOps.addPart(c, "resistor", 0, 0, id = "R1").first
        val (nx, ny) = vp.findNearestFreeSpot(c, "resistor", 0, 0)
        assertTrue("Expected a spot distinct from (0,0)", nx != 0 || ny != 0)
    }
}
