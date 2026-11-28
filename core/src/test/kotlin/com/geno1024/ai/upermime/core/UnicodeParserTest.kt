package com.geno1024.ai.upermime.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UnicodeParserTest {
    @Test
    fun parsesBareHexAndEverySupportedPrefix() {
        val notations = listOf("4E2D", "U+4E2D", "u+4e2d", "0x4E2D", "\\u4E2D", " 4e2d ")
        notations.forEach { notation ->
            val result = UnicodeParser.parse(notation)
            assertTrue("$notation should parse", result is UnicodeParseResult.Success)
            val success = result as UnicodeParseResult.Success
            assertEquals(0x4E2D, success.codePoint)
            assertEquals("中", success.character)
        }
    }

    @Test
    fun parsesSupplementaryPlaneAsASurrogatePair() {
        val result = UnicodeParser.parse("1F600")
        assertTrue(result is UnicodeParseResult.Success)
        val success = result as UnicodeParseResult.Success
        assertEquals(0x1F600, success.codePoint)
        assertEquals("😀", success.character)
        assertEquals(2, success.character.length)
    }

    @Test
    fun parsesBoundaryCodePoints() {
        assertEquals("\u0000", (UnicodeParser.parse("0") as UnicodeParseResult.Success).character)
        assertEquals("￿", (UnicodeParser.parse("FFFF") as UnicodeParseResult.Success).character)
        assertEquals("􏿿", (UnicodeParser.parse("10FFFF") as UnicodeParseResult.Success).character)
    }

    @Test
    fun rejectsInvalidInputWithASpecificReason() {
        assertEquals(UnicodeParseError.EMPTY, UnicodeParser.parse("").error())
        assertEquals(UnicodeParseError.EMPTY, UnicodeParser.parse("U+").error())
        assertEquals(UnicodeParseError.INVALID_HEX, UnicodeParser.parse("12G4").error())
        assertEquals(UnicodeParseError.TOO_MANY_DIGITS, UnicodeParser.parse("123456789").error())
        assertEquals(UnicodeParseError.OUT_OF_RANGE, UnicodeParser.parse("110000").error())
        assertEquals(UnicodeParseError.SURROGATE, UnicodeParser.parse("D800").error())
        assertEquals(UnicodeParseError.SURROGATE, UnicodeParser.parse("DFFF").error())
    }

    private fun UnicodeParseResult.error(): UnicodeParseError =
        (this as UnicodeParseResult.Failure).error
}
