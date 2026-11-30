package com.geno1024.ai.upermime.core

/**
 * Tunable feel of the code-point wheel. Pure Kotlin so the Android settings
 * page, the wheel view and a future Windows TSF can share one definition and
 * one persistence format.
 */
data class WheelFeel(
    /** Multiplier on finger travel; 1 is one character per item width. */
    val sensitivity: Float = DEFAULT_SENSITIVITY,
    /** Exponential friction in 1/s; lower means a longer inertial roll. */
    val friction: Float = DEFAULT_FRICTION,
    /** Milliseconds used by the final one-character snap. */
    val snapDurationMs: Long = DEFAULT_SNAP_MS,
    /** Inverts the drag direction. */
    val reverse: Boolean = false,
    /** Emits a small haptic tick for every character crossed. */
    val haptics: Boolean = true,
) {
    /** Keeps hand-edited or older stored values inside safe bounds. */
    fun normalized(): WheelFeel = copy(
        sensitivity = sensitivity.coerceIn(MIN_SENSITIVITY, MAX_SENSITIVITY),
        friction = friction.coerceIn(MIN_FRICTION, MAX_FRICTION),
        snapDurationMs = snapDurationMs.coerceIn(MIN_SNAP_MS, MAX_SNAP_MS),
    )

    fun serialize(): String = listOf(
        "s=${(sensitivity * 100).toInt()}",
        "f=${(friction * 10).toInt()}",
        "n=$snapDurationMs",
        "r=${if (reverse) 1 else 0}",
        "h=${if (haptics) 1 else 0}",
    ).joinToString(";")

    companion object {
        const val MIN_SENSITIVITY = 0.5f
        const val MAX_SENSITIVITY = 2f
        const val MIN_FRICTION = 3f
        const val MAX_FRICTION = 10f
        const val MIN_SNAP_MS = 40L
        const val MAX_SNAP_MS = 180L
        const val DEFAULT_SENSITIVITY = 1f
        const val DEFAULT_FRICTION = 5.5f
        const val DEFAULT_SNAP_MS = 90L

        fun parse(value: String?): WheelFeel {
            val fields = value?.split(';')?.associate { part ->
                part.substringBefore('=') to part.substringAfter('=')
            }.orEmpty()
            return WheelFeel(
                sensitivity = fields["s"]?.toFloatOrNull()?.div(100f) ?: DEFAULT_SENSITIVITY,
                friction = fields["f"]?.toFloatOrNull()?.div(10f) ?: DEFAULT_FRICTION,
                snapDurationMs = fields["n"]?.toLongOrNull() ?: DEFAULT_SNAP_MS,
                reverse = fields["r"] == "1",
                haptics = fields["h"]?.toIntOrNull() != 0,
            ).normalized()
        }
    }
}
