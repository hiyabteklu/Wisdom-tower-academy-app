package com.wisdomtower.academy.ui.bread3d

import com.wisdomtower.academy.data.lab.sim.Simulator
import org.junit.Assert.assertTrue
import org.junit.Test

class BreadCircuitsTest {
    @Test
    fun everyPremadeCircuitFitsTheBoardAndSolves() {
        BENCH_CIRCUITS.forEach { circuit ->
            val board = circuit.board()
            val source = PlacedPart(
                "src", circuit.wave ?: "dc_source", listOf(benchHole("+1"), benchHole("-1")),
                if (circuit.wave == null) mapOf("v" to 9.0) else mapOf("amp" to circuit.amp, "f" to circuit.freq)
            )
            val live = board.parts.map {
                if (it.type == "push_switch" || it.type == "spst_switch") it.copy(params = mapOf("closed" to 1.0)) else it
            }
            val sim = Simulator(board.copy(parts = listOf(source) + live).toCircuit())
            sim.setTimeStep(if (circuit.wave == null) 0.001 else 1.0 / circuit.freq / 200)
            for (step in 0 until 400) assertTrue(circuit.name, sim.stepSingle())
        }
    }
}
