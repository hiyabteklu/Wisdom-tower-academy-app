package com.wisdomtower.academy.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OtherResourcesMotionTest {

    @Test
    fun formatResourceCountHandlesZeroSingularAndPlural() {
        assertEquals("Guides", formatResourceCount(0, "guide", "guides", "Guides"))
        assertEquals("1 story", formatResourceCount(1, "story", "stories", "Student stories"))
        assertEquals("45 campuses", formatResourceCount(45, "campus", "campuses", "Directory"))
    }

    @Test
    fun pairResourceTilesProducesEvenRowsAndMarksTrailingItem() {
        val even = pairResourceTiles(listOf("a", "b", "c", "d"))
        assertEquals(2, even.size)
        assertEquals("a" to "b", even[0])
        assertEquals("c" to "d", even[1])

        val odd = pairResourceTiles(listOf("a", "b", "c"))
        assertEquals(2, odd.size)
        assertEquals("a" to "b", odd[0])
        assertEquals("c", odd[1].first)
        assertNull(odd[1].second)
    }

    @Test
    fun pairResourceTilesHandlesEmptyList() {
        assertEquals(emptyList<Pair<String, String?>>(), pairResourceTiles(emptyList<String>()))
    }
}
