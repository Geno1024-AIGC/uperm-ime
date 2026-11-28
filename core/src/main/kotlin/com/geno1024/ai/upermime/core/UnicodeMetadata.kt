package com.geno1024.ai.upermime.core

/**
 * English, platform-independent metadata for a code point. Both Android and a
 * future Windows TSF can show this without pulling in a Unicode data library.
 * The Unicode tables come from the host JVM/Android runtime.
 */
data class UnicodeCharacterInfo(
    /** Block name with underscores turned into spaces, e.g. "CJK UNIFIED IDEOGRAPHS". */
    val block: String?,
    /** Official Unicode name, e.g. "CJK UNIFIED IDEOGRAPH-4E2D". Null if unassigned. */
    val name: String?,
)

object UnicodeMetadata {
    fun of(codePoint: Int): UnicodeCharacterInfo = UnicodeCharacterInfo(
        block = Character.UnicodeBlock.of(codePoint)?.toString()?.replace('_', ' '),
        name = Character.getName(codePoint),
    )
}
