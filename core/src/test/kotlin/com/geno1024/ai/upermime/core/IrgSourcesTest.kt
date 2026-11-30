package com.geno1024.ai.upermime.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IrgSourcesTest {
    @Test
    fun explainsSourceCodesInIrgFields() {
        assertEquals(
            listOf("G0 = GB/T 2312-1980（原 GB 2312-80）"),
            IrgSources.describe("kIRG_GSource", "G0-2121"),
        )
        val multiple = IrgSources.describe("kIRG_GSource", "G0-2121 G1-1234")
        assertEquals(2, multiple.size)
        assertTrue(multiple[1].startsWith("G1 = "))

        assertTrue(IrgSources.describe("kIRG_JSource", "J0-1234").single().startsWith("J0 = "))
        assertTrue(IrgSources.describe("kIRG_KPSource", "KP0-1234").single().startsWith("KP0 = "))
        assertTrue(IrgSources.describe("kIRG_SSource", "12345").single().startsWith("S = "))
        assertTrue(IrgSources.describe("kIRG_UKSource", "UK-00001").single().startsWith("UK = "))
        assertTrue(IrgSources.describe("kIRG_USource", "UTC-00001").single().startsWith("UTC = "))
        assertTrue(IrgSources.describe("kIRG_VSource", "V0-1234").single().startsWith("V0 = "))
    }

    @Test
    fun explainsIrgSpecifiersAndIgnoresOtherFields() {
        assertTrue(IrgSources.describe("kIICore", "A:G").single().startsWith("G = "))
        val core = IrgSources.describe("kUnihanCore2020", "GHJ")
        assertEquals(3, core.size)
        assertTrue(core[1].startsWith("H = "))
        assertTrue(IrgSources.describe("kAlternateTotalStrokes", "4:GHJKPTV").size >= 7)
        assertTrue(IrgSources.describe("kDefinition", "central").isEmpty())
        assertTrue(IrgSources.describe("kIRG_GSource", "GZZ-1234").isEmpty())
    }

    @Test
    fun matchesBroadSourceGroups() {
        assertTrue(IrgSources.groups().any { it.first == "KP" })
        assertTrue(IrgSources.matches("G", "kIRG_GSource", "G0-2121"))
        assertTrue(IrgSources.matches("G", "kIICore", "A:G"))
        assertFalse(IrgSources.matches("G", "kIRG_JSource", "J0-1234"))
        assertTrue(IrgSources.matches("KP", "kIRG_KPSource", "KP0-1234"))
        assertFalse(IrgSources.matches("K", "kIRG_KPSource", "KP0-1234"))
        assertTrue(IrgSources.matches("K", "kIRG_KSource", "K0-1234"))
        assertTrue(IrgSources.matches("UK", "kIICore", "B"))
        assertTrue(IrgSources.matches("U", "kIRG_USource", "UTC-00001"))
        assertFalse(IrgSources.matches("V", "kDefinition", "central"))
    }
}
