package com.geno1024.ai.upermime.core

import java.text.Normalizer

/** One extra, English-labelled property row for the character-detail page. */
data class UnicodeDetail(
    val label: String,
    val value: String,
)

/**
 * Platform-independent Unicode properties and encodings for one scalar value.
 * Names and values stay in Unicode's own English notation; only the surrounding
 * Android UI is localized. A future Windows TSF can reuse this verbatim.
 */
object UnicodeDetails {
    fun of(codePoint: Int): List<UnicodeDetail> {
        if (codePoint !in 0..0x10FFFF || codePoint in 0xD800..0xDFFF) return emptyList()
        val character = String(Character.toChars(codePoint))
        return listOf(
            UnicodeDetail("Decimal", codePoint.toString()),
            UnicodeDetail("General category", categoryName(Character.getType(codePoint))),
            UnicodeDetail("Script", Character.UnicodeScript.of(codePoint).name.replace('_', ' ')),
            UnicodeDetail("Bidi class", directionName(Character.getDirectionality(codePoint))),
            UnicodeDetail("UTF-8", bytes(character.toByteArray(Charsets.UTF_8))),
            UnicodeDetail("UTF-16", utf16(character)),
            UnicodeDetail("NFC", escaped(form(character, Normalizer.Form.NFC))),
            UnicodeDetail("NFD", escaped(form(character, Normalizer.Form.NFD))),
            UnicodeDetail("NFKC", escaped(form(character, Normalizer.Form.NFKC))),
            UnicodeDetail("NFKD", escaped(form(character, Normalizer.Form.NFKD))),
            UnicodeDetail("HTML", "&#x${hex(codePoint)};"),
            UnicodeDetail("JSON", character.map { "\\u%04X".format(it.code) }.joinToString("")),
            UnicodeDetail("Kotlin", kotlinEscape(codePoint)),
            UnicodeDetail("CSS", "\\${hex(codePoint)} "),
        )
    }

    private fun form(value: String, form: Normalizer.Form): String =
        Normalizer.normalize(value, form)

    /** Invisible combining marks are easier to compare as explicit code points. */
    private fun escaped(value: String): String =
        value.codePoints().toArray().joinToString(" ") { "U+${hex(it)}" }

    private fun bytes(value: ByteArray): String =
        value.joinToString(" ") { "%02X".format(it) }

    private fun utf16(value: String): String =
        value.map { "%04X".format(it.code) }.joinToString(" ")

    private fun kotlinEscape(codePoint: Int): String = if (codePoint <= 0xFFFF) {
        "\\u%04X".format(codePoint)
    } else {
        "\\U%08X".format(codePoint)
    }

    // Values match java.lang.Character's type constants, which are bytes on
    // Android and Int on the JVM; names are Unicode's General_Category aliases.
    private fun categoryName(type: Int): String = when (type) {
        1 -> "Lu"
        2 -> "Ll"
        3 -> "Lt"
        4 -> "Lm"
        5 -> "Lo"
        6 -> "Mn"
        7 -> "Me"
        8 -> "Mc"
        9 -> "Nd"
        10 -> "Nl"
        11 -> "No"
        12 -> "Zs"
        13 -> "Zl"
        14 -> "Zp"
        15 -> "Cc"
        16 -> "Cf"
        18 -> "Co"
        19 -> "Cs"
        20 -> "Pd"
        21 -> "Ps"
        22 -> "Pe"
        23 -> "Pc"
        24 -> "Po"
        25 -> "Sm"
        26 -> "Sc"
        27 -> "Sk"
        28 -> "So"
        29 -> "Pi"
        30 -> "Pf"
        else -> "Cn"
    }

    // Values match java.lang.Character's DIRECTIONALITY_* bytes; using the
    // numeric aliases keeps this file compiling identically on JVM and Android.
    private fun directionName(direction: Byte): String = when (direction.toInt()) {
        0 -> "L"
        1 -> "R"
        2 -> "AL"
        3 -> "EN"
        4 -> "ES"
        5 -> "ET"
        6 -> "AN"
        7 -> "CS"
        8 -> "NSM"
        9 -> "BN"
        10 -> "B"
        11 -> "S"
        12 -> "WS"
        13 -> "ON"
        14 -> "LRE"
        15 -> "LRO"
        16 -> "RLE"
        17 -> "RLO"
        18 -> "PDF"
        19 -> "LRI"
        20 -> "RLI"
        21 -> "FSI"
        22 -> "PDI"
        else -> "ON"
    }

    private fun hex(codePoint: Int): String =
        codePoint.toString(16).uppercase().padStart(4, '0')
}
