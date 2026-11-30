package com.geno1024.ai.upermime.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class UnihanDataTest {
    @Test
    fun buildsReadsAndSearchesEveryField() {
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
                U+4E2D	kJapaneseKun	なか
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
            out.putNextEntry(ZipEntry("Unihan_Variants.txt"))
            out.write(
                """
                U+4E2D	kSemanticVariant	U+4E2D<kMatthews
                """.trimIndent().toByteArray(Charsets.UTF_8),
            )
            out.closeEntry()
        }

        val indexFile = File(dir, "index.tsv")
        val index = UnihanData.buildIndex(zip, indexFile)
        val reread = UnihanData.readIndex(indexFile)

        assertEquals(2, index.entries.size)
        assertTrue(index.fields.containsAll(
            listOf(
                "kDefinition",
                "kMandarin",
                "kCantonese",
                "kJapaneseKun",
                "kTotalStrokes",
                "kRSUnicode",
                "kSemanticVariant",
            ),
        ))
        assertEquals("central; center, middle", index.entries.getValue(0x4E2D).definition)
        assertEquals("zhōng zhòng", index.entries.getValue(0x4E2D).mandarin)
        assertEquals("zung1", index.entries.getValue(0x4E2D).cantonese)
        assertEquals("4", index.entries.getValue(0x4E2D).strokes)
        assertEquals("2.3", index.entries.getValue(0x4E2D).radical)
        assertEquals("one", index.entries.getValue(0x4E00).definition)

        val text = indexFile.readText(Charsets.UTF_8)
        assertTrue(text.startsWith("4E00\t"))
        assertEquals("⼁+3", UnihanData.radicalDisplay("2.3"))
        assertEquals(
            "central · zhōng zhòng · yue:zung1 · 4 strokes · ⼁+3",
            UnihanData.summary(index.entries.getValue(0x4E2D)),
        )

        assertEquals(listOf(UnihanHit(0x4E2D, "kDefinition", "central; center, middle")), index.search("central"))
        assertEquals(listOf(UnihanHit(0x4E2D, "kMandarin", "zhōng zhòng")), index.search("zhong"))
        assertEquals(listOf(UnihanHit(0x4E2D, "kCantonese", "zung1")), index.search("ZUNG"))
        assertEquals(listOf(UnihanHit(0x4E2D, "kJapaneseKun", "なか")), index.search("なか"))
        assertEquals(listOf(UnihanHit(0x4E2D, "kRSUnicode", "2.3")), index.search("2.3"))
        assertEquals(listOf(UnihanHit(0x4E2D, "kRSUnicode", "2.3")), index.search("⼁"))
        assertTrue(
            index.search("4").any { it.codePoint == 0x4E2D && it.field == "kTotalStrokes" },
        )
        assertTrue(
            index.search("matthews").any { it.field == "kSemanticVariant" },
        )
        assertEquals(emptyList<UnihanHit>(), index.search("  "))
        assertEquals(index.search("zhong"), reread.search("zhong"))

        assertEquals(
            listOf(UnihanHit(0x4E2D, "kJapaneseKun", "なか")),
            index.search("なか", "kJapaneseKun"),
        )
        assertEquals(emptyList<UnihanHit>(), index.search("なか", "kMandarin"))
        assertEquals(index.search("central"), index.search("central", "kdefinition"))
        assertEquals(index.search("central", "kDefinition"), reread.search("central", "kDefinition"))

        val allFields = index.fieldsFor(0x4E2D)
        assertEquals(7, allFields.size)
        assertEquals("kCantonese", allFields.first().field)
        assertEquals("なか", allFields.first { it.field == "kJapaneseKun" }.value)
        assertEquals(emptyList<UnihanFieldValue>(), index.fieldsFor(0x1F600))

        zip.delete()
        indexFile.delete()
        dir.delete()
    }

    @Test
    fun emptyEntryRendersNoHanRow() {
        assertEquals("", UnihanData.summary(UnihanEntry()))
        assertEquals("", UnihanData.radicalDisplay(""))
        assertEquals("215.1", UnihanData.radicalDisplay("215.1"))
    }

    @Test
    fun filtersByIrgSourceAndSortsResults() {
        val dir = File(System.getProperty("java.io.tmpdir"), "unihan-sort-test-${System.nanoTime()}")
        dir.mkdirs()
        val file = File(dir, "index.tsv")
        val separator = UnihanData.FIELD_SEPARATOR
        val rows = listOf(
            "4E2D" to listOf(
                "kDefinition=central; center",
                "kMandarin=zhong",
                "kIRG_GSource=G0-2121",
            ),
            "4E00" to listOf(
                "kDefinition=one",
                "kMandarin=yi",
                "kIRG_JSource=J0-1234",
            ),
            "4E8C" to listOf(
                "kDefinition=two",
                "kMandarin=er",
                "kIRG_GSource=G1-1234",
            ),
        )
        file.writeText(
            rows.joinToString("\n") { (codePoint, fields) ->
                listOf(
                    codePoint,
                    fields.joinToString(separator),
                    fields.joinToString(separator) { UnihanData.fold(it.substringAfter('=')) },
                ).joinToString("\t")
            } + "\n",
            Charsets.UTF_8,
        )
        val index = UnihanData.readIndex(file)

        assertEquals(
            listOf(UnihanHit(0x4E2D, "kDefinition", "central; center")),
            index.search("central", source = "G"),
        )
        assertEquals(emptyList<UnihanHit>(), index.search("central", source = "J"))
        assertEquals(
            listOf(UnihanHit(0x4E00, "kDefinition", "one")),
            index.search("one", source = "J"),
        )
        assertEquals(
            listOf(UnihanHit(0x4E8C, "kDefinition", "two")),
            index.search("two", source = "G"),
        )

        val byCodePoint = index.search("n")
        val byField = index.search("n", sort = UnihanSort.FIELD)
        assertEquals(
            listOf("4E00", "4E2D", "4E2D"),
            byCodePoint.map { it.codePoint.toString(16).uppercase() },
        )
        assertEquals(
            listOf("kDefinition", "kDefinition", "kMandarin"),
            byField.map { it.field },
        )
        assertEquals(
            byField.sortedBy { UnihanData.fold(it.value) }.map { it.value },
            index.search("n", sort = UnihanSort.VALUE).map { it.value },
        )

        file.delete()
        dir.delete()
    }
}
