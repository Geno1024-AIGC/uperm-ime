package com.geno1024.ai.upermime.core

import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class UnicodeEncodingsTest {
    @Test
    fun encodesBmpCharacter() {
        val values = UnicodeEncodings.of(0x4E2D).associateBy { it.format }
        assertEquals("E4 B8 AD", values.getValue(UnicodeEncodingFormat.UTF8).value)
        assertEquals("4E2D", values.getValue(UnicodeEncodingFormat.UTF16).value)
        assertEquals("&#20013;", values.getValue(UnicodeEncodingFormat.HTML_ENTITY).value)
        assertEquals("\\4E2D ", values.getValue(UnicodeEncodingFormat.CSS_ESCAPE).value)
        assertEquals("%E4%B8%AD", values.getValue(UnicodeEncodingFormat.URL_PERCENT).value)
    }

    @Test
    fun encodesSupplementaryPlaneWithSurrogatePair() {
        val values = UnicodeEncodings.of(0x1F600).associateBy { it.format }
        assertEquals("F0 9F 98 80", values.getValue(UnicodeEncodingFormat.UTF8).value)
        assertEquals("D83D DE00", values.getValue(UnicodeEncodingFormat.UTF16).value)
        assertEquals("&#128512;", values.getValue(UnicodeEncodingFormat.HTML_ENTITY).value)
        assertEquals("\\1F600 ", values.getValue(UnicodeEncodingFormat.CSS_ESCAPE).value)
        assertEquals("%F0%9F%98%80", values.getValue(UnicodeEncodingFormat.URL_PERCENT).value)
    }

    @Test
    fun rejectsInvalidCodePoints() {
        listOf(-1, 0x110000, 0xD800).forEach { value ->
            try {
                UnicodeEncodings.of(value)
                fail("Expected $value to be rejected")
            } catch (_: IllegalArgumentException) {
                // Expected.
            }
        }
    }
}
