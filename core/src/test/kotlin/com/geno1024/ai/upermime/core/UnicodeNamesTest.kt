package com.geno1024.ai.upermime.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class UnicodeNamesTest {
    @Test
    fun skipsRangesAndUsesControlAliases() {
        val entries = UnicodeNames.buildIndex(
            """
            0000;<control>;Cc;0;BN;;;;;N;NULL;;;;
            0041;LATIN CAPITAL LETTER A;Lu;0;L;;;;;N;;;;0061;
            4E00;<CJK Ideograph, First>;Lo;0;L;;;;;N;;;;;
            4E01;<CJK Ideograph, Last>;Lo;0;L;;;;;N;;;;;
            1F600;GRINNING FACE;So;0;ON;;;;;N;;;;;
            D800;<surrogate>;Cs;0;L;;;;;N;;;;;
            nonsense;NOT A CODE POINT;Lo;0;L;;;;;N;;;;;
            """.trimIndent().lineSequence(),
        )

        assertEquals(
            listOf(
                UnicodeNameHit(0x0000, "NULL"),
                UnicodeNameHit(0x0041, "LATIN CAPITAL LETTER A"),
                UnicodeNameHit(0x1F600, "GRINNING FACE"),
            ),
            entries,
        )
    }

    @Test
    fun searchesCaseInsensitivelyAndWritesReadableIndex() {
        val dir = File(System.getProperty("java.io.tmpdir"), "unicode-names-test-${System.nanoTime()}")
        dir.mkdirs()
        val file = File(dir, "names.tsv")
        val entries = listOf(
            UnicodeNameHit(0x0041, "LATIN CAPITAL LETTER A"),
            UnicodeNameHit(0x1F600, "GRINNING FACE"),
        )
        UnicodeNames.writeIndex(entries, file)
        val index = UnicodeNames.readIndex(file)

        assertEquals(2, index.size)
        assertEquals(listOf(UnicodeNameHit(0x0041, "LATIN CAPITAL LETTER A")), index.search("latin capital"))
        assertEquals(listOf(UnicodeNameHit(0x1F600, "GRINNING FACE")), index.search("grinning"))
        assertEquals(listOf(UnicodeNameHit(0x1F600, "GRINNING FACE")), index.search("  GrInNiNg  "))
        assertEquals(emptyList<UnicodeNameHit>(), index.search(" "))
        assertTrue(file.readText(Charsets.UTF_8).startsWith("41\t"))
        file.delete()
        dir.delete()
    }
}
