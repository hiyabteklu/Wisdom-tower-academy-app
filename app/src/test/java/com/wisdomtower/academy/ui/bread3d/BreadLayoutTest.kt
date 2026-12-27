package com.wisdomtower.academy.ui.bread3d

import org.junit.Assert.assertEquals
import org.junit.Test

class BreadLayoutTest {
    @Test
    fun everyHoleHasItsOwnPlace() {
        val holes = allHoles()
        assertEquals(420, holes.size)
        assertEquals(420, holes.map { it.position() }.toSet().size)
    }
}
