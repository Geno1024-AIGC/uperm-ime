package com.geno1024.ai.upermime.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UnicodeInputEngineTest {
    @Test
    fun buildsACharacterOneHexDigitAtATime() {
        val engine = UnicodeInputEngine()
        assertTrue(engine.state().isEmpty)
        "4E2D".forEach(engine::appendHexDigit)
        assertEquals("4E2D", engine.state().raw)
        assertEquals("中", engine.state().character)
        assertTrue(engine.state().canCommit)
    }

    @Test
    fun prefixResetsTheBufferAndStillParses() {
        val engine = UnicodeInputEngine()
        "12".forEach(engine::appendHexDigit)
        engine.startPrefix("\\u")
        assertEquals("\\u", engine.state().raw)
        assertNull(engine.state().character)
        "4e2d".forEach(engine::appendHexDigit)
        assertEquals("\\u4e2d", engine.state().raw)
        assertEquals("中", engine.state().character)
    }

    @Test
    fun backspaceCanRemoveAPrefixAndClearEmptiesTheBuffer() {
        val engine = UnicodeInputEngine()
        engine.startPrefix("U+")
        engine.appendHexDigit('4')
        engine.backspace()
        assertEquals("U+", engine.state().raw)
        engine.backspace()
        assertEquals("U", engine.state().raw)
        engine.backspace()
        assertTrue(engine.state().isEmpty)
        "1F600".forEach(engine::appendHexDigit)
        engine.clear()
        assertTrue(engine.state().isEmpty)
    }

    @Test
    fun refusesToGrowPastSixHexDigits() {
        val engine = UnicodeInputEngine()
        "000000".forEach(engine::appendHexDigit)
        assertFalse(engine.appendHexDigit('1'))
        assertEquals("000000", engine.state().raw)
    }

    @Test
    fun rewritingACodePointKeepsTheNotationAndWidth() {
        val engine = UnicodeInputEngine()
        engine.startPrefix("U+")
        "4E2D".forEach(engine::appendHexDigit)

        engine.setCodePoint(0x4E2E)
        assertEquals("U+4E2E", engine.state().raw)
        assertEquals(0x4E2E, engine.state().codePoint)

        engine.setCodePoint(0x1F600)
        assertEquals("U+1F600", engine.state().raw)

        engine.clear()
        "0041".forEach(engine::appendHexDigit)
        engine.setCodePoint(0x42)
        assertEquals("0042", engine.state().raw)
    }

    @Test
    fun rewritingRejectsSurrogatesAndOutOfRangeValues() {
        val engine = UnicodeInputEngine()
        "41".forEach(engine::appendHexDigit)
        assertFalse(runCatching { engine.setCodePoint(0xD800) }.isSuccess)
        assertFalse(runCatching { engine.setCodePoint(0x110000) }.isSuccess)
        assertEquals("41", engine.state().raw)
    }
}
