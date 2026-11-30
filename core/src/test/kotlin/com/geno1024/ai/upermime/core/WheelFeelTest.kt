package com.geno1024.ai.upermime.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WheelFeelTest {
    @Test
    fun roundTripsEverySetting() {
        val feel = WheelFeel(
            sensitivity = 1.35f,
            friction = 7.2f,
            snapDurationMs = 120L,
            reverse = true,
            haptics = false,
        )
        val restored = WheelFeel.parse(feel.serialize())
        assertEquals(feel.sensitivity, restored.sensitivity, 0.001f)
        assertEquals(feel.friction, restored.friction, 0.001f)
        assertEquals(feel.snapDurationMs, restored.snapDurationMs)
        assertEquals(feel.reverse, restored.reverse)
        assertEquals(feel.haptics, restored.haptics)
    }

    @Test
    fun fallsBackToDefaultsAndClampsStoredValues() {
        assertEquals(WheelFeel(), WheelFeel.parse(null))
        assertEquals(WheelFeel(), WheelFeel.parse("garbage"))

        val clamped = WheelFeel.parse("s=900;f=1;n=9999;r=1;h=0")
        assertEquals(WheelFeel.MAX_SENSITIVITY, clamped.sensitivity, 0f)
        assertEquals(WheelFeel.MIN_FRICTION, clamped.friction, 0f)
        assertEquals(WheelFeel.MAX_SNAP_MS, clamped.snapDurationMs)
        assertTrue(clamped.reverse)
        assertFalse(clamped.haptics)
    }
}
