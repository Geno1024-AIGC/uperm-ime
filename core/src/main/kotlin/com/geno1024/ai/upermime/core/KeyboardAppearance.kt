package com.geno1024.ai.upermime.core

import kotlin.math.roundToInt

/** Which palette the keyboard uses; SYSTEM follows the device's night mode. */
enum class KeyboardTheme {
    DARK,
    LIGHT,
    SYSTEM,
    ;

    companion object {
        fun parse(value: String?): KeyboardTheme =
            entries.firstOrNull { it.name == value } ?: DARK
    }
}

/**
 * Shared keyboard look: a palette choice and a single multiplier on every text
 * size. Pure Kotlin so the settings page, the IME and a future Windows port can
 * persist and interpret the same value.
 */
data class KeyboardAppearance(
    val theme: KeyboardTheme = KeyboardTheme.DARK,
    val textScale: Float = DEFAULT_TEXT_SCALE,
) {
    /** Keeps hand-edited or older stored values inside safe bounds. */
    fun normalized(): KeyboardAppearance = copy(
        textScale = textScale.coerceIn(MIN_TEXT_SCALE, MAX_TEXT_SCALE),
    )

    fun serialize(): String = "t=${theme.name};s=${(textScale * 100).roundToInt()}"

    companion object {
        const val MIN_TEXT_SCALE = 0.8f
        const val MAX_TEXT_SCALE = 1.5f
        const val DEFAULT_TEXT_SCALE = 1f

        fun parse(value: String?): KeyboardAppearance {
            val fields = value?.split(';')?.associate { part ->
                part.substringBefore('=') to part.substringAfter('=')
            }.orEmpty()
            return KeyboardAppearance(
                theme = KeyboardTheme.parse(fields["t"]),
                textScale = fields["s"]?.toFloatOrNull()?.div(100f) ?: DEFAULT_TEXT_SCALE,
            ).normalized()
        }
    }
}
