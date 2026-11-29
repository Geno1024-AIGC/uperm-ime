package com.geno1024.ai.upermime.core

/** One `U+XXXX` reference inside a raw Unihan field value. */
data class CodePointRef(
    val start: Int,
    val end: Int,
    val codePoint: Int,
)

/** Extracts valid code-point references from Unihan values such as variant lists. */
object CodePointLinks {
    private val PATTERN = Regex("""[Uu]\+([0-9A-Fa-f]{4,6})(?![0-9A-Fa-f])""")

    /** Returns offsets into [value] plus the parsed, scalar code point. */
    fun find(value: String): List<CodePointRef> =
        PATTERN.findAll(value).mapNotNull { match ->
            val codePoint = match.groupValues[1].toIntOrNull(16) ?: return@mapNotNull null
            if (codePoint !in 0..0x10FFFF || codePoint in 0xD800..0xDFFF) {
                return@mapNotNull null
            }
            CodePointRef(match.range.first, match.range.last + 1, codePoint)
        }.toList()
}
