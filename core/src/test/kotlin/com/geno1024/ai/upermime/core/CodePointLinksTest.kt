package com.geno1024.ai.upermime.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CodePointLinksTest {
    @Test
    fun findsEveryValidReferenceWithOffsets() {
        val value = "U+4E2D<kMatthews U+20000 u+4e00"
        val refs = CodePointLinks.find(value)

        assertEquals(3, refs.size)
        assertEquals("U+4E2D", value.substring(refs[0].start, refs[0].end))
        assertEquals(0x4E2D, refs[0].codePoint)
        assertEquals("U+20000", value.substring(refs[1].start, refs[1].end))
        assertEquals(0x20000, refs[1].codePoint)
        assertEquals("u+4e00", value.substring(refs[2].start, refs[2].end))
        assertEquals(0x4E00, refs[2].codePoint)
    }

    @Test
    fun ignoresShortOutOfRangeAndSurrogateReferences() {
        assertTrue(CodePointLinks.find("U+123 U+110000 U+1234567 U+D800 4E2D").isEmpty())
    }
}
