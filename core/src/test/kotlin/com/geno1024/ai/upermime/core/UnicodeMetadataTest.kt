package com.geno1024.ai.upermime.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UnicodeMetadataTest {
    @Test
    fun describesIdeographs() {
        val info = UnicodeMetadata.of(0x4E2D)
        assertEquals("CJK UNIFIED IDEOGRAPHS", info.block)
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
        assertEquals("GRINNING FACE", emoji.name)

        val latin = UnicodeMetadata.of(0x41)
        assertEquals("BASIC LATIN", latin.block)
        assertEquals("LATIN CAPITAL LETTER A", latin.name)
    }
}
