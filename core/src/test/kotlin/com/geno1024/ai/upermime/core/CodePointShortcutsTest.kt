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

    @Test
    fun exportsAndMergesFavoritesBackup() {
        val source = CodePointShortcuts()
        source.record(0x4E2D)
        source.toggleFavorite(0x4E2D)
        source.toggleFavorite(0x1F600)
        val json = source.exportFavorites()
        assertTrue(json.contains("\"kind\":\"uperm-favorites\""))
        assertTrue(json.contains("\"4E2D\""))
        assertFalse(json.contains("\"r:\""))

        val target = CodePointShortcuts()
        target.toggleFavorite(0x4E00)
        assertEquals(2, target.importFavorites(json))
        assertEquals(listOf(0x4E00, 0x4E2D, 0x1F600), target.favorites())
        assertEquals(0, target.importFavorites(json))

        val ignored = CodePointShortcuts()
        assertEquals(0, ignored.importFavorites(
            "{\"kind\":\"uperm-favorites\",\"version\":1," +
                "\"favorites\":[\"D800\",\"110000\",\"ZZZZ\"]}",
        ))
        assertEquals(emptyList<Int>(), ignored.favorites())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsForeignBackup() {
        CodePointShortcuts().importFavorites("{\"kind\":\"other\",\"version\":1,\"favorites\":[]}")
    }
}
