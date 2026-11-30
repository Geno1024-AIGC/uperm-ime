package com.geno1024.ai.upermime.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UnihanFieldsTest {
    @Test
    fun explainsEveryUnicode18Field() {
        val names = UnihanFields.names
        assertEquals(99, names.size)
        names.forEach { name ->
            val info = UnihanFields.of(name)
            assertEquals(name, info.name)
            assertTrue("$name has a category", info.category.isNotBlank())
            assertTrue("$name has an introduction version", info.introduced.isNotBlank())
            assertTrue("$name has a description", info.description.isNotBlank())
        }
    }

    @Test
    fun explainsCommonFieldsAndFallsBackForUnknownOnes() {
        assertEquals("读音与释义", UnihanFields.of("kDefinition").category)
        assertTrue(UnihanFields.of("kTotalStrokes").description.contains("笔画"))
        assertTrue(UnihanFields.of("kRSUnicode").description.contains("部首"))
        assertEquals("未知字段", UnihanFields.of("kNoSuchField").category)
    }

    @Test
    fun filtersFieldNamesAndValuesCaseInsensitively() {
        val values = listOf(
            UnihanFieldValue("kDefinition", "central; center"),
            UnihanFieldValue("kMandarin", "zhōng zhòng"),
            UnihanFieldValue("kTotalStrokes", "4"),
        )
        assertEquals(values, UnihanFields.filter(values, "  "))
        assertEquals(listOf(values[1]), UnihanFields.filter(values, "MANDARIN"))
        assertEquals(listOf(values[1]), UnihanFields.filter(values, "zh"))
        assertEquals(emptyList<UnihanFieldValue>(), UnihanFields.filter(values, "missing"))
    }
}
