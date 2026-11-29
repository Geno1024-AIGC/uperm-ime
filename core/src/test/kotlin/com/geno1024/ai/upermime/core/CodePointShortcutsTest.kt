package com.geno1024.ai.upermime.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CodePointShortcutsTest {
    @Test
    fun recordsMostRecentFirstWithoutDuplicates() {
        val shortcuts = CodePointShortcuts()
        shortcuts.record(0x4E2D)
        shortcuts.record(0x1F600)
        shortcuts.record(0x4E2D)

        assertEquals(listOf(0x4E2D, 0x1F600), shortcuts.recents())
    }

    @Test
    fun keepsEveryFavoriteUntilRemoved() {
        val shortcuts = CodePointShortcuts()
        val codePoints = (0..20).map { 0x4E00 + it }
        codePoints.forEach(shortcuts::toggleFavorite)

        assertEquals(codePoints, shortcuts.favorites())
        assertFalse(shortcuts.toggleFavorite(0x4E00))
        assertFalse(shortcuts.isFavorite(0x4E00))
        assertEquals(codePoints.drop(1), shortcuts.favorites())
    }

    @Test
    fun keepsEveryRecentCodePoint() {
        val shortcuts = CodePointShortcuts()
        val codePoints = (0..20).map { 0x4E00 + it }
        codePoints.forEach(shortcuts::record)

        assertEquals(codePoints.reversed(), shortcuts.recents())
    }

    @Test
    fun serializesAndDeserializes() {
        val shortcuts = CodePointShortcuts()
        shortcuts.record(0x4E2D)
        shortcuts.record(0x1F600)
        shortcuts.toggleFavorite(0x4E00)

        val restored = CodePointShortcuts.deserialize(shortcuts.serialize())
        assertEquals(shortcuts.recents(), restored.recents())
        assertEquals(shortcuts.favorites(), restored.favorites())
        assertTrue(restored.isFavorite(0x4E00))
    }

    @Test
    fun ignoresInvalidStoredValues() {
        val restored = CodePointShortcuts.deserialize(
            "r:4E2D,D800,110000,ZZZZ|f:4E00,DFFF",
        )
        assertEquals(listOf(0x4E2D), restored.recents())
        assertEquals(listOf(0x4E00), restored.favorites())
        assertEquals(emptyList<Int>(), CodePointShortcuts.deserialize(null).recents())
    }
}
