package com.wisdomtower.academy.lab

import com.wisdomtower.academy.data.lab.model.LabCircuit
import com.wisdomtower.academy.data.lab.model.LabPart
import com.wisdomtower.academy.data.lab.model.PinRef
import com.wisdomtower.academy.data.lab.model.Wire
import com.wisdomtower.academy.data.lab.route.WireRouter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WireRouterTests {

    @Test
    fun routesAroundAComponentInsteadOfThroughItsBody() {
        val circuit = LabCircuit(
            parts = listOf(
                LabPart(id = "R1", type = "resistor", x = 0, y = 0),
                LabPart(id = "R2", type = "resistor", x = 10, y = 0),
                LabPart(id = "BLOCK", type = "resistor", x = 5, y = 0)
            ),
            wires = listOf(
                Wire(
                    id = "W1",
                    from = PinRef("R1", 1),
                    to = PinRef("R2", 0)
                )
            )
        )

        val first = WireRouter.routeAll(circuit).first.getValue("W1")
        val second = WireRouter.routeAll(circuit).first.getValue("W1")

        assertEquals("Routing must be deterministic", first, second)
        assertTrue("Wire must detour around the blocking resistor", first.any { it.y < -1 || it.y > 1 })
        assertTrue(
            "Every segment must remain orthogonal",
            first.zipWithNext().all { (a, b) -> a.x == b.x || a.y == b.y }
        )
        assertTrue(
            "Route must not enter the blocking component clearance area",
            first.none { it.x in 4..6 && it.y in -1..1 }
        )
    }

    @Test
    fun provisionalRoutingCanUseFastOrthogonalFallback() {
        val circuit = LabCircuit(
            parts = listOf(
                LabPart(id = "R1", type = "resistor", x = 0, y = 0),
                LabPart(id = "R2", type = "resistor", x = 10, y = 4)
            ),
            wires = listOf(
                Wire("W1", PinRef("R1", 1), PinRef("R2", 0))
            )
        )

        val path = WireRouter.routeAll(circuit, useAStar = false).first.getValue("W1")
        assertEquals(2, path.first().x)
        assertEquals(8, path.last().x)
        assertTrue(path.zipWithNext().all { (a, b) -> a.x == b.x || a.y == b.y })
    }
}
