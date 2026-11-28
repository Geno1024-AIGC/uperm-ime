package com.geno1024.ai.upermime.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UnicodeReleaseDatesTest {
    @Test
    fun mapsKnownAges() {
        assertEquals("1993-06", UnicodeReleaseDates.dateOf("1.1"))
        assertEquals("2005-03-31", UnicodeReleaseDates.dateOf("4.1"))
        assertEquals("2023-09-12", UnicodeReleaseDates.dateOf("15.1"))
        assertEquals("2026-09-16", UnicodeReleaseDates.dateOf("18.0"))
    }

    @Test
    fun normalizesIcuVersionStrings() {
        assertEquals("2024-09-10", UnicodeReleaseDates.dateOf("16.0.0"))
        assertEquals("2003-04", UnicodeReleaseDates.dateOf(" 4.0.1 "))
    }

    @Test
    fun unknownAgeHasNoDate() {
        assertNull(UnicodeReleaseDates.dateOf("99.0"))
        assertNull(UnicodeReleaseDates.dateOf(""))
    }
}
