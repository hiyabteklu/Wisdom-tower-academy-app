package com.wisdomtower.academy.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OtherResourcesMotionTest {

    @Test
    fun cardInsideFocalBandIsNeutralAndUpright() {
        val motion = computeSquareCardMotion(
            itemOffsetPx = 200f,
            itemSizePx = 200f,
            viewportStartPx = 0f,
            viewportEndPx = 1000f
        )
        assertEquals(1f, motion.scale, 0.0001f)
        assertEquals(1f, motion.alpha, 0.0001f)
        assertEquals(0f, motion.rotationYDeg, 0.0001f)
        assertEquals(0f, motion.translationYFraction, 0.0001f)
        assertEquals(0f, motion.parallaxFraction, 0.0001f)
    }

    @Test
    fun cardEnteringFromRightScalesDownAndTiltsNegatively() {
        val motion = computeSquareCardMotion(
            itemOffsetPx = 920f,
            itemSizePx = 200f,
            viewportStartPx = 0f,
            viewportEndPx = 1000f
        )
        assertTrue(motion.scale in 0.90f..0.99f)
        assertTrue(motion.alpha in 0.72f..0.99f)
        assertTrue(motion.rotationYDeg < 0f)
        assertTrue(motion.translationYFraction > 0f)
        assertTrue(motion.parallaxFraction > 0f)
    }

    @Test
    fun cardExitingLeftMirrorsRightEntry() {
        val right = computeSquareCardMotion(
            itemOffsetPx = 900f,
            itemSizePx = 200f,
            viewportStartPx = 0f,
            viewportEndPx = 1000f
        )
        val left = computeSquareCardMotion(
            itemOffsetPx = -100f,
            itemSizePx = 200f,
            viewportStartPx = 0f,
            viewportEndPx = 1000f
        )
        assertEquals(right.scale, left.scale, 0.001f)
        assertEquals(right.alpha, left.alpha, 0.001f)
        assertEquals(-right.rotationYDeg, left.rotationYDeg, 0.001f)
        assertEquals(right.translationYFraction, left.translationYFraction, 0.001f)
        assertEquals(-right.parallaxFraction, left.parallaxFraction, 0.001f)
    }

    @Test
    fun degenerateViewportReturnsNeutral() {
        val motion = computeSquareCardMotion(
            itemOffsetPx = 0f,
            itemSizePx = 0f,
            viewportStartPx = 0f,
            viewportEndPx = 0f
        )
        assertEquals(SquareCardMotion.Neutral, motion)
    }
}
