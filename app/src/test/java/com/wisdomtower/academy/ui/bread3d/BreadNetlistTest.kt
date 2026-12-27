package com.wisdomtower.academy.ui.bread3d

import com.wisdomtower.academy.data.lab.sim.Simulator
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BreadNetlistTest {
    private val plus = Hole.Rail(RailId.TOP_PLUS, 1)
    private val minus = Hole.Rail(RailId.TOP_MINUS, 1)
    private val supply = PlacedPart("v", "dc_source", listOf(plus, minus), mapOf("v" to 9.0))

    private fun main(row: Char, column: Int) = Hole.Main(row, column)

    @Test
    fun a1_ledWithResistorLights() {
        val board = BreadBoard()
            .place(supply)!!
            .connect(Hole.Rail(RailId.TOP_PLUS, 5), main('a', 5))!!
            .place(PlacedPart("r", "resistor", listOf(main('b', 5), main('b', 10)), mapOf("r" to 470.0)))!!
            .place(PlacedPart("d", "led", listOf(main('c', 10), main('c', 12))))!!
            .connect(main('a', 12), Hole.Rail(RailId.TOP_MINUS, 12))!!
        val sim = Simulator(board.toCircuit())
        assertTrue(sim.step(50))
        val current = abs(sim.partCurrent("d"))
        assertTrue("LED current was $current", current > 0.005 && current < 0.025)
    }

    @Test
    fun a5_dividerGivesHalfTheSupply() {
        val tenK = mapOf("r" to 10_000.0)
        val board = BreadBoard()
            .place(supply)!!
            .connect(Hole.Rail(RailId.TOP_PLUS, 5), main('a', 5))!!
            .place(PlacedPart("r1", "resistor", listOf(main('b', 5), main('b', 10)), tenK))!!
            .place(PlacedPart("r2", "resistor", listOf(main('c', 10), main('c', 15)), tenK))!!
            .connect(main('a', 15), Hole.Rail(RailId.TOP_MINUS, 15))!!
        val sim = Simulator(board.toCircuit())
        assertTrue(sim.step(10))
        assertEquals(4.5, sim.pinVoltage("r1", 1), 0.01)
    }

    @Test
    fun takenHoleIsRefused() {
        val board = BreadBoard().place(supply)!!
        assertNull(board.connect(plus, main('a', 1)))
    }
}
