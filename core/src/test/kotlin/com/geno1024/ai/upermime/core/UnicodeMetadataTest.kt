package com.geno1024.ai.upermime.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UnicodeMetadataTest {
    @Test
    fun describesIdeographs() {
        val info = UnicodeMetadata.of(0x4E2D)
        assertEquals("CJK UNIFIED IDEOGRAPHS", info.block)
        assertEquals(0x4E00..0x9FFF, info.blockRange)
        // JDK versions differ on "CJK UNIFIED IDEOGRAPH-4E2D" vs the older
        // "CJK UNIFIED IDEOGRAPH S 4E2D"; both are fine for display.
        val name = info.name.orEmpty()
        assertTrue(name.startsWith("CJK UNIFIED IDEOGRAPH"))
        assertTrue(name.contains("4E2D"))
    }

    @Test
    fun describesEmojiAndLatin() {
        val emoji = UnicodeMetadata.of(0x1F600)
        assertEquals("EMOTICONS", emoji.block)
        assertEquals(0x1F600..0x1F64F, emoji.blockRange)
        assertEquals("GRINNING FACE", emoji.name)

        val latin = UnicodeMetadata.of(0x41)
        assertEquals("BASIC LATIN", latin.block)
        assertEquals(0x0..0x7F, latin.blockRange)
        assertEquals("LATIN CAPITAL LETTER A", latin.name)
    }

    @Test
    fun invalidCodePointHasNoMetadata() {
        val surrogate = UnicodeMetadata.of(0xD800)
        assertEquals(null, surrogate.block)
        assertEquals(null, surrogate.blockRange)
        assertEquals(null, surrogate.name)
    }
}
