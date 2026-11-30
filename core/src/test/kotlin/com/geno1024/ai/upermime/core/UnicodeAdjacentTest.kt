package com.geno1024.ai.upermime.core

import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class UnicodeAdjacentTest {
    @Test
    fun stepsByOneCodePoint() {
        assertEquals(0x0040, UnicodeAdjacent.previous(0x0041))
        assertEquals(0x0042, UnicodeAdjacent.next(0x0041))
        assertEquals(0x00FE, UnicodeAdjacent.previous(0x00FF))
        assertEquals(0x1F601, UnicodeAdjacent.next(0x1F600))
    }

    @Test
    fun skipsSurrogateBlock() {
        assertEquals(0xD7FF, UnicodeAdjacent.next(0xD7FE))
        assertEquals(0xE000, UnicodeAdjacent.next(0xD7FF))
        assertEquals(0xD7FF, UnicodeAdjacent.previous(0xE000))
        assertEquals(0xE001, UnicodeAdjacent.next(0xE000))
    }

    @Test
    fun stopsAtUnicodeBounds() {
        assertEquals(null, UnicodeAdjacent.previous(0))
        assertEquals(null, UnicodeAdjacent.next(0x10FFFF))
    }

    @Test
    fun rejectsSurrogatesAndOutOfRangeValues() {
        listOf(-1, 0xD800, 0xDFFF, 0x110000).forEach { value ->
            try {
                UnicodeAdjacent.previous(value)
                UnicodeAdjacent.next(value)
                fail("Expected $value to be rejected")
            } catch (_: IllegalArgumentException) {
                // Expected.
            }
        }
    }
}
