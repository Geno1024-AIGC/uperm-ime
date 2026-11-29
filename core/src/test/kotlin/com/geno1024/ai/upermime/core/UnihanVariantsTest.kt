package com.geno1024.ai.upermime.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UnihanVariantsTest {
    @Test
    fun turnsVariantFieldsIntoUniqueNavigableLinks() {
        val links = UnihanVariants.from(
            listOf(
                UnihanFieldValue("kDefinition", "central; center, middle"),
                UnihanFieldValue("kSimplifiedVariant", "U+4E2D"),
                UnihanFieldValue("kSemanticVariant", "U+4E00<kMatthews U+4E8C"),
                UnihanFieldValue("kJinmeiyoKanji", "2010"),
                UnihanFieldValue("kJoyoKanji", "2010:U+842C"),
                UnihanFieldValue("kSimplifiedVariant", "U+4E2D"),
            ),
        )

        assertEquals(4, links.size)
        assertEquals(
            listOf("语义异体", "语义异体", "简体", "常用汉字"),
            links.map { it.label },
        )
        assertEquals(listOf(0x4E00, 0x4E8C, 0x4E2D, 0x842C), links.map { it.codePoint })
        assertEquals("kSimplifiedVariant", links[2].field)
    }

    @Test
    fun exposesOnlyKnownVariantFieldLabels() {
        assertEquals("兼容变体", UnihanVariants.labelFor("kCompatibilityVariant"))
        assertEquals("易混淆异体", UnihanVariants.labelFor("kSpoofingVariant"))
        assertTrue(UnihanVariants.labelFor("kDefinition") == null)
        assertTrue(UnihanVariants.from(listOf(UnihanFieldValue("kDefinition", "U+4E2D"))).isEmpty())
    }
}
