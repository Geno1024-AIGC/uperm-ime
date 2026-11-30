package com.geno1024.ai.upermime.ui

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sign

/** Friction coefficient in 1/s: velocity decays as v(t) = v0 * exp(-k*t). */
internal const val FLING_FRICTION = 5.5f

/**
 * A release velocity in wheel steps per second (negative scrolls towards higher
 * code points) and the time needed to slow down under velocity-proportional
 * friction. This mirrors Android's `FlingAnimation` model without depending on
 * the platform, so it stays unit testable and reusable by a future Windows port.
 */
internal data class Fling(
    val velocity: Float,
    val durationMs: Long,
    /** Effective friction, so each user setting produces a self-consistent roll. */
    val friction: Float = FLING_FRICTION,
) {
    /** Signed steps travelled after [elapsedMs], monotonically decelerating. */
    fun offsetAt(elapsedMs: Long): Float {
        val t = elapsedMs.coerceIn(0L, durationMs).toFloat() / 1000f
        return velocity / friction * (1f - exp(-friction * t))
    }
}

/**
 * Turns the tail of a drag into an inertial fling. Works in characters rather
 * than pixels so the result is independent of screen density and touch-event
 * timing noise. A gentle swipe produces zero or one step; only a genuinely
 * fast flick rolls far.
 */
internal object FlingCalculator {
    /** Shorter spans make dx/dt explode when two events land 1-2 ms apart. */
    const val MIN_SAMPLE_SPAN_MS = 60L

    const val MIN_STEP_RATE = 8f // characters per second
    const val MAX_STEP_RATE = 55f // clamp release speed, like ViewConfiguration
    const val MIN_END_RATE = 2.5f // stop once the fling is this slow
    const val MAX_DURATION_MS = 500L
    const val MAX_RECENT_MULTIPLIER = 2f // no more than twice the finger's travel

    /**
     * [dx] is the horizontal travel over [dtMs], in the same pixel units as
     * [itemWidth]. Returns null when the release is too slow to fling.
     */
    fun fling(
        dx: Float,
        dtMs: Long,
        itemWidth: Float,
        friction: Float = FLING_FRICTION,
    ): Fling? {
        if (dtMs < MIN_SAMPLE_SPAN_MS || itemWidth <= 0f || dx == 0f) return null
        val effectiveFriction = friction.coerceAtLeast(0.1f)
        val recentSteps = abs(dx) / itemWidth
        val rate = recentSteps / (dtMs / 1000f)
        if (rate < MIN_STEP_RATE) return null

        val speed = minOf(
            rate,
            MAX_STEP_RATE,
            recentSteps * MAX_RECENT_MULTIPLIER * effectiveFriction,
        )
        val durationMs = (ln(speed / MIN_END_RATE) / effectiveFriction * 1000f)
            .toLong()
            .coerceAtMost(MAX_DURATION_MS)
        return Fling(
            velocity = speed * sign(dx),
            durationMs = durationMs,
            friction = effectiveFriction,
        )
    }
}
