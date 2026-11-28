package com.geno1024.ai.upermime.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class FlingCalculatorTest {
    private val itemWidth = 100f

    @Test
    fun slowDragDoesNotFling() {
        assertEquals(0, FlingCalculator.steps(-200f, 800L, itemWidth))
        assertEquals(0, FlingCalculator.steps(-20f, 200L, itemWidth))
    }

    @Test
    fun tinyNoisySampleDoesNotFling() {
        assertEquals(0, FlingCalculator.steps(-5f, 2L, itemWidth))
        assertEquals(0, FlingCalculator.steps(-30f, 50L, itemWidth))
    }

    @Test
    fun lightSwipeOnlyScrollsOneOrTwoSteps() {
        // A leftward swipe produces a negative offset step, i.e. higher code
        // points. It must still be tiny; a one-character nudge does not fling.
        assertEquals(-2, FlingCalculator.steps(-200f, 200L, itemWidth))
        assertEquals(0, FlingCalculator.steps(-100f, 200L, itemWidth))
    }

    @Test
    fun fastFlickIsCappedAtTenSteps() {
        assertEquals(-6, FlingCalculator.steps(-800f, 200L, itemWidth))
        assertEquals(10, FlingCalculator.steps(1_000f, 100L, itemWidth))
    }
}
