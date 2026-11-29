package com.geno1024.ai.upermime.core

/**
 * Why a typed Unicode notation cannot become a character. Platform modules map
 * these to their own localized messages; the parser itself has no UI strings.
 */
enum class UnicodeParseError {
    EMPTY,
    INVALID_HEX,
    TOO_MANY_DIGITS,
    OUT_OF_RANGE,
    SURROGATE,
}

sealed interface UnicodeParseResult {
    data class Success(val codePoint: Int, val character: String) : UnicodeParseResult

    data class Failure(val error: UnicodeParseError) : UnicodeParseResult
}

/**
 * The platform-independent half of the IME: text in, character out.
 *
 * Both Android and a future Windows TSF module feed the same notations here:
 * bare hex (`1F600`), `U+1F600`, `0x4E2D` and `\u4E2D`, case-insensitive.
 * Decimal input is deliberately not accepted: it would be ambiguous with hex.
 */
object UnicodeParser {
    private const val MAX_CODE_POINT = 0x10FFFF
    private const val MAX_HEX_DIGITS = 8
    private val PREFIXES = setOf("U+", "u+", "0x", "0X", "\\u", "\\U")

    fun parse(input: String): UnicodeParseResult {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return UnicodeParseResult.Failure(UnicodeParseError.EMPTY)

        val hex = if (PREFIXES.any(trimmed::startsWith)) trimmed.substring(2) else trimmed
        if (hex.isEmpty()) return UnicodeParseResult.Failure(UnicodeParseError.EMPTY)
        if (hex.length > MAX_HEX_DIGITS) {
            return UnicodeParseResult.Failure(UnicodeParseError.TOO_MANY_DIGITS)
        }
        if (hex.any { !it.isHexDigit() }) {
            return UnicodeParseResult.Failure(UnicodeParseError.INVALID_HEX)
        }

        val value = hex.toLong(16)
        if (value > MAX_CODE_POINT) return UnicodeParseResult.Failure(UnicodeParseError.OUT_OF_RANGE)
        val codePoint = value.toInt()
        // Surrogates are not characters on their own; they only exist inside a
        // UTF-16 pair, which this UI never produces.
        if (codePoint in 0xD800..0xDFFF) {
            return UnicodeParseResult.Failure(UnicodeParseError.SURROGATE)
        }
        return UnicodeParseResult.Success(codePoint, String(Character.toChars(codePoint)))
    }

    /**
     * Accepts either a literal character (`中`, `😀`) or a code-point notation.
     * Short hex-looking text such as `a` is treated as a character, so users can
     * inspect ASCII without it being mistaken for U+000A. Four-or-more hex
     * digits and all explicit prefixes still mean a code point.
     */
    fun parseAny(input: String): UnicodeParseResult {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return UnicodeParseResult.Failure(UnicodeParseError.EMPTY)
        val notation = PREFIXES.any(trimmed::startsWith) ||
            (trimmed.length >= 4 && trimmed.all(::isHexDigit))
        if (notation) return parse(trimmed)
        val codePoint = trimmed.codePointAt(0)
        if (codePoint in 0xD800..0xDFFF) {
            return UnicodeParseResult.Failure(UnicodeParseError.SURROGATE)
        }
        return UnicodeParseResult.Success(codePoint, String(Character.toChars(codePoint)))
    }

    fun isHexDigit(char: Char): Boolean = char in '0'..'9' || char in 'a'..'f' || char in 'A'..'F'
}

internal fun Char.isHexDigit(): Boolean = UnicodeParser.isHexDigit(this)
