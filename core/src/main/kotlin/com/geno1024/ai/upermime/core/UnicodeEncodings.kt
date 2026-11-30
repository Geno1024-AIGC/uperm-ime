package com.geno1024.ai.upermime.core

import java.util.Locale

/** One portable representation of a code point; labels belong to the UI. */
enum class UnicodeEncodingFormat {
    UTF8,
    UTF16,
    HTML_ENTITY,
    CSS_ESCAPE,
    URL_PERCENT,
    ;
}

data class UnicodeEncoding(
    val format: UnicodeEncodingFormat,
    val value: String,
)

/**
 * Common encodings of one code point, computed without any platform API so the
 * Android UI and a future Windows port show identical bytes and escapes.
 */
object UnicodeEncodings {
    fun of(codePoint: Int): List<UnicodeEncoding> {
        require(codePoint in 0..0x10FFFF && codePoint !in 0xD800..0xDFFF) {
            "Not a standalone Unicode code point: $codePoint"
        }
        val characters = String(Character.toChars(codePoint))
        val utf8 = characters.toByteArray(Charsets.UTF_8)
        val utf16 = characters.map { hex(it.code, 4) }
        return listOf(
            UnicodeEncoding(UnicodeEncodingFormat.UTF8, utf8.joinToString(" ") { hex(it.toInt() and 0xFF, 2) }),
            UnicodeEncoding(UnicodeEncodingFormat.UTF16, utf16.joinToString(" ")),
            UnicodeEncoding(UnicodeEncodingFormat.HTML_ENTITY, "&#$codePoint;"),
            // The trailing space terminates the escape when text follows it.
            UnicodeEncoding(UnicodeEncodingFormat.CSS_ESCAPE, "\\${hex(codePoint)} "),
            UnicodeEncoding(
                UnicodeEncodingFormat.URL_PERCENT,
                utf8.joinToString("") { "%${hex(it.toInt() and 0xFF, 2)}" },
            ),
        )
    }

    private fun hex(value: Int, digits: Int = 4): String =
        value.toString(16).uppercase(Locale.ROOT).padStart(digits, '0')
}
