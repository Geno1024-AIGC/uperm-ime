package com.geno1024.ai.upermime.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UnicodeDetailsTest {
    @Test
    fun describesLatinCharacter() {
        val details = UnicodeDetails.of('A'.code).associate { it.label to it.value }

        assertEquals("65", details["Decimal"])
        assertEquals("Lu", details["General category"])
        assertEquals("LATIN", details["Script"])
        assertEquals("L", details["Bidi class"])
        assertEquals("41", details["UTF-8"])
        assertEquals("0041", details["UTF-16"])
        assertEquals("U+0041", details["NFC"])
        assertEquals("&#x0041;", details["HTML"])
        assertEquals("\\u0041", details["JSON"])
        assertEquals("\\u0041", details["Kotlin"])
        assertEquals("\\0041 ", details["CSS"])
    }

    @Test
    fun describesSupplementaryCharacterAndNormalization() {
        val emoji = UnicodeDetails.of(0x1F600).associate { it.label to it.value }
        assertEquals("D83D DE00", emoji["UTF-16"])
        assertEquals("F0 9F 98 80", emoji["UTF-8"])
        assertEquals("\\uD83D\\uDE00", emoji["JSON"])
        assertEquals("\\U0001F600", emoji["Kotlin"])

        val composed = UnicodeDetails.of("\u00E9".codePointAt(0)).associate { it.label to it.value }
        assertEquals("U+00E9", composed["NFC"])
        assertEquals("U+00E9", composed["NFKC"])
        assertEquals("U+0065 U+0301", composed["NFD"])
        assertEquals("U+0065 U+0301", composed["NFKD"])
    }

    @Test
    fun rejectsSurrogatesAndOutOfRangeValues() {
        assertTrue(UnicodeDetails.of(0xD800).isEmpty())
        assertTrue(UnicodeDetails.of(0x110000).isEmpty())
    }
}
