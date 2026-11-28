package com.geno1024.ai.upermime.ui

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Turns the tail of a drag into extra wheel steps. Works in characters rather
 * than pixels so the result is independent of screen density and touch-event
 * timing noise. A gentle swipe produces zero or one step; only a genuinely
 * fast flick rolls far.
 */
internal object FlingCalculator {
    /** Shorter spans make dx/dt explode when two events land 1-2 ms apart. */
    const val MIN_SAMPLE_SPAN_MS = 60L

    private const val MIN_STEP_RATE = 8f // characters per second
    private const val PROJECTION_SECONDS = 0.15f
    private const val MAX_STEPS = 10
    private const val MAX_RECENT_MULTIPLIER = 2f

    /**
     * [dx] is the horizontal travel over [dtMs], in the same pixel units as
     * [itemWidth]. Returns the extra offset steps: negative for a left flick,
     * which scrolls towards higher code points.
     */
    fun steps(dx: Float, dtMs: Long, itemWidth: Float): Int {
        if (dtMs < MIN_SAMPLE_SPAN_MS || itemWidth <= 0f) return 0
        val recentSteps = abs(dx) / itemWidth
        val rate = recentSteps / (dtMs / 1000f)
        if (rate < MIN_STEP_RATE) return 0

        // Cap both the absolute fling and the extrapolation of what the finger
        // actually covered, so a single noisy sample cannot launch a long roll.
        val projected = minOf(
            rate * PROJECTION_SECONDS,
            recentSteps * MAX_RECENT_MULTIPLIER,
            MAX_STEPS.toFloat(),
        )
        val magnitude = projected.roundToInt()
        if (magnitude == 0) return 0
        return if (dx < 0f) -magnitude else magnitude
    }
}
