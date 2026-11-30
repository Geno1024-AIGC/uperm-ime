package com.geno1024.ai.upermime.core

import org.junit.Assert.assertEquals
import org.junit.Test

class KeyboardAppearanceTest {
    @Test
    fun parsesRoundTripAndClampsBadValues() {
        val saved = KeyboardAppearance(KeyboardTheme.LIGHT, 1.25f).serialize()
        assertEquals(KeyboardAppearance(KeyboardTheme.LIGHT, 1.25f), KeyboardAppearance.parse(saved))

        assertEquals(
            KeyboardAppearance(KeyboardTheme.DARK, KeyboardAppearance.DEFAULT_TEXT_SCALE),
            KeyboardAppearance.parse(null),
        )
        assertEquals(
            KeyboardAppearance(KeyboardTheme.DARK, KeyboardAppearance.MIN_TEXT_SCALE),
            KeyboardAppearance.parse("t=NOPE;s=10"),
        )
        assertEquals(
            KeyboardAppearance(KeyboardTheme.SYSTEM, KeyboardAppearance.MAX_TEXT_SCALE),
            KeyboardAppearance.parse("t=SYSTEM;s=900"),
        )
    }
}
