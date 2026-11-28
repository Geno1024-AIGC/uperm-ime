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
}
