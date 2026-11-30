package com.geno1024.ai.upermime.core

/** Numeric code-point neighbours, skipping the UTF-16 surrogate block. */
object UnicodeAdjacent {
    fun previous(codePoint: Int): Int? {
        requireValid(codePoint)
        var candidate = codePoint - 1
        while (candidate in 0xD800..0xDFFF) candidate--
        return candidate.takeIf { it >= 0 }
    }

    fun next(codePoint: Int): Int? {
        requireValid(codePoint)
        var candidate = codePoint + 1
        while (candidate in 0xD800..0xDFFF) candidate++
        return candidate.takeIf { it <= 0x10FFFF }
    }

    private fun requireValid(codePoint: Int) {
        require(codePoint in 0..0x10FFFF && codePoint !in 0xD800..0xDFFF) {
            "Not a standalone Unicode code point: $codePoint"
        }
    }
}
