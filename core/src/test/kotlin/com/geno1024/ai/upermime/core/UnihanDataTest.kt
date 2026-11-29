package com.geno1024.ai.upermime.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class UnihanDataTest {
    @Test
    fun buildsAndReadsCompactIndex() {
        val dir = File(System.getProperty("java.io.tmpdir"), "unihan-test-${System.nanoTime()}")
        dir.mkdirs()
        val zip = File(dir, "Unihan.zip")
        ZipOutputStream(zip.outputStream()).use { out ->
            out.putNextEntry(ZipEntry("Unihan_Readings.txt"))
            out.write(
                """
                # Unihan test data
                U+4E2D	kDefinition	central; center, middle
                U+4E2D	kMandarin	zhōng zhòng
                U+4E2D	kCantonese	zung1
                """.trimIndent().toByteArray(Charsets.UTF_8),
            )
            out.closeEntry()
            out.putNextEntry(ZipEntry("Unihan_IRGSources.txt"))
            out.write(
                """
                U+4E2D	kTotalStrokes	4
                U+4E2D	kRSUnicode	2.3
                U+4E00	kDefinition	one
                """.trimIndent().toByteArray(Charsets.UTF_8),
            )
            out.closeEntry()
        }

        val index = File(dir, "index.tsv")
        UnihanData.buildIndex(zip, index)
        val entries = UnihanData.readIndex(index)

        assertEquals(2, entries.size)
        assertEquals("central; center, middle", entries.getValue(0x4E2D).definition)
        assertEquals("zhōng zhòng", entries.getValue(0x4E2D).mandarin)
        assertEquals("4", entries.getValue(0x4E2D).strokes)
        assertEquals("2.3", entries.getValue(0x4E2D).radical)
        assertEquals("one", entries.getValue(0x4E00).definition)

        val text = index.readText(Charsets.UTF_8)
        assertTrue(text.startsWith("4E00\t"))
        assertEquals("⼁+3", UnihanData.radicalDisplay("2.3"))
        assertEquals(
            "central · zhōng zhòng · yue:zung1 · 4 strokes · ⼁+3",
            UnihanData.summary(entries.getValue(0x4E2D)),
        )

        zip.delete()
        index.delete()
        dir.delete()
    }

    @Test
    fun emptyEntryRendersNoHanRow() {
        assertEquals("", UnihanData.summary(UnihanEntry()))
        assertEquals("", UnihanData.radicalDisplay(""))
        assertEquals("215.1", UnihanData.radicalDisplay("215.1"))
    }

    @Test
    fun searchesByEverySupportedField() {
        val entries = mapOf(
            0x4E2D to UnihanEntry(
                definition = "central; center, middle",
                mandarin = "zhōng zhòng",
                cantonese = "zung1",
                strokes = "4",
                radical = "2.3",
            ),
            0x4E00 to UnihanEntry("one", "yī", "jat1", "1", "1.0"),
        )

        assertEquals(listOf(0x4E2D), UnihanData.search(entries, "zhong", UnihanSearchField.MANDARIN))
        assertEquals(listOf(0x4E2D), UnihanData.search(entries, "ZUNG", UnihanSearchField.CANTONESE))
        assertEquals(listOf(0x4E2D), UnihanData.search(entries, "center", UnihanSearchField.DEFINITION))
        assertEquals(listOf(0x4E2D), UnihanData.search(entries, "2.3", UnihanSearchField.RADICAL))
        assertEquals(listOf(0x4E2D), UnihanData.search(entries, "⼁", UnihanSearchField.RADICAL))
        assertEquals(listOf(0x4E2D), UnihanData.search(entries, "4", UnihanSearchField.STROKES))
        assertEquals(listOf(0x4E00, 0x4E2D), UnihanData.search(entries, "o", UnihanSearchField.ALL))
        assertEquals(emptyList<Int>(), UnihanData.search(entries, "  ", UnihanSearchField.ALL))

        val index = UnihanData.buildSearchIndex(entries)
        assertEquals(listOf(0x4E2D), index.search("zhong", UnihanSearchField.MANDARIN))
        assertEquals(listOf(0x4E00, 0x4E2D), index.search("o", UnihanSearchField.ALL))
    }
}
