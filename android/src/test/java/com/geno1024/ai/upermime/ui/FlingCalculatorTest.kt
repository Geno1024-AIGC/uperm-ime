package com.geno1024.ai.upermime.ui

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FlingCalculatorTest {
    private val itemWidth = 100f

    @Test
    fun slowDragDoesNotFling() {
        assertNull(FlingCalculator.fling(-200f, 800L, itemWidth))
        assertNull(FlingCalculator.fling(-20f, 200L, itemWidth))
    }

    @Test
    fun tinyNoisySampleDoesNotFling() {
        assertNull(FlingCalculator.fling(-5f, 2L, itemWidth))
        assertNull(FlingCalculator.fling(-30f, 50L, itemWidth))
    }

    @Test
    fun lightSwipeOnlyScrollsOneOrTwoSteps() {
        // A leftward swipe produces a negative velocity, i.e. higher code
        // points. It must still be tiny; a one-character nudge does not fling.
        val fling = FlingCalculator.fling(-200f, 200L, itemWidth)
        assertNotNull(fling)
        assertTrue(fling!!.velocity < 0f)
        assertTrue(abs(fling.offsetAt(fling.durationMs)) in 1f..2f)
        assertNull(FlingCalculator.fling(-100f, 200L, itemWidth))
    }

    @Test
    fun fastFlickIsCappedAndDecelerates() {
        val fast = FlingCalculator.fling(-800f, 200L, itemWidth)!!
        assertTrue(abs(fast.offsetAt(fast.durationMs)) in 6f..7f)

        val fastest = FlingCalculator.fling(1_000f, 100L, itemWidth)!!
        assertEquals(FlingCalculator.MAX_STEP_RATE, fastest.velocity, 0f)
        assertTrue(fastest.offsetAt(fastest.durationMs) <= 10f)

        // Exponential decay: equal time slices cover less and less distance.
        val third = fastest.durationMs / 3f
        val first = fastest.offsetAt(third.toLong())
        val second = fastest.offsetAt((third * 2).toLong()) - first
        val last = fastest.offsetAt(fastest.durationMs) - fastest.offsetAt((third * 2).toLong())
        assertTrue(first > second && second > last)
    }

    @Test
    fun noFlingExceedsTwiceTheFingerTravel() {
        val fling = FlingCalculator.fling(-100f, 60L, itemWidth)!!
        assertTrue(abs(fling.offsetAt(fling.durationMs)) <= 2f)
    }

    @Test
    fun frictionSettingChangesRollLength() {
        val light = FlingCalculator.fling(-200f, 200L, itemWidth, friction = 3f)!!
        val heavy = FlingCalculator.fling(-200f, 200L, itemWidth, friction = 10f)!!
        assertTrue(light.durationMs > heavy.durationMs)
        assertTrue(abs(light.offsetAt(light.durationMs)) > abs(heavy.offsetAt(heavy.durationMs)))
    }
}
