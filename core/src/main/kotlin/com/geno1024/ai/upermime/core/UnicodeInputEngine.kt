package com.geno1024.ai.upermime.core

/** What a platform view should render after the latest key. */
data class UnicodeInputState(
    /** Exactly what the user typed, prefix included. */
    val raw: String,
    /** The hex digits in [raw], without any prefix. */
    val hex: String,
    val result: UnicodeParseResult,
) {
    val character: String? get() = (result as? UnicodeParseResult.Success)?.character
    val codePoint: Int? get() = (result as? UnicodeParseResult.Success)?.codePoint
    val error: UnicodeParseError? get() = (result as? UnicodeParseResult.Failure)?.error
    val isEmpty: Boolean get() = raw.isEmpty()
    val canCommit: Boolean get() = character != null
}

/**
 * A tiny, side-effect-free state machine shared by every platform module.
 * Platform code handles keystrokes and commits; this class only owns the buffer.
 * It never touches Android or Windows APIs, so the same tests cover both.
 */
class UnicodeInputEngine(private val maxHexDigits: Int = 6) {
    private var raw: String = ""

    fun state(): UnicodeInputState = UnicodeInputState(raw, hexOf(raw), UnicodeParser.parse(raw))

    /** Returns false when the digit cap is reached; the buffer stays unchanged. */
    fun appendHexDigit(digit: Char): Boolean {
        require(UnicodeParser.isHexDigit(digit)) { "not a hex digit: $digit" }
        if (hexOf(raw).length >= maxHexDigits) return false
        raw += digit
        return true
    }

    /** A prefix replaces an unfinished code point instead of concatenating. */
    fun startPrefix(prefix: String) {
        require(prefix in PREFIXES) { "unsupported prefix: $prefix" }
        raw = prefix
    }

    fun backspace() {
        if (raw.isNotEmpty()) raw = raw.dropLast(1)
    }

    fun clear() {
        raw = ""
    }

    companion object {
        /** The three notations offered by the on-screen keyboard. */
        val PREFIXES = listOf("U+", "0x", "\\u")

        private fun hexOf(value: String): String {
            val body = if (PREFIXES.any(value::startsWith) ||
                setOf("u+", "0X", "\\U").any(value::startsWith)
            ) value.substring(2) else value
            return body.filter(Char::isHexDigit)
        }
    }
}
