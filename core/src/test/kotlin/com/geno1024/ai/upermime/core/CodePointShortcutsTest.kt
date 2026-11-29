package com.geno1024.ai.upermime.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CodePointShortcutsTest {
    @Test
    fun recordsMostRecentFirstWithoutDuplicates() {
        val shortcuts = CodePointShortcuts(recentLimit = 2)
        shortcuts.record(0x4E2D)
        shortcuts.record(0x1F600)
        shortcuts.record(0x4E2D)

        assertEquals(listOf(0x4E2D, 0x1F600), shortcuts.recents())
    }

    @Test
    fun togglesFavoritesAndKeepsTheLimit() {
        val shortcuts = CodePointShortcuts(favoriteLimit = 2)
        assertTrue(shortcuts.toggleFavorite(0x4E2D))
        assertTrue(shortcuts.toggleFavorite(0x4E00))
        assertTrue(shortcuts.toggleFavorite(0x1F600))
        assertEquals(listOf(0x4E00, 0x1F600), shortcuts.favorites())

        assertFalse(shortcuts.toggleFavorite(0x4E00))
        assertFalse(shortcuts.isFavorite(0x4E00))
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
