package com.geno1024.ai.upermime.core

/**
 * English, platform-independent metadata for a code point. Both Android and a
 * future Windows TSF can show this without pulling in a Unicode data library.
 * The Unicode tables come from the host JVM/Android runtime.
 */
data class UnicodeCharacterInfo(
    /** Block name with underscores turned into spaces, e.g. "CJK UNIFIED IDEOGRAPHS". */
    val block: String?,
    /** Inclusive first and last code point of that block, e.g. 4E00..9FFF. */
    val blockRange: IntRange?,
    /** Official Unicode name, e.g. "CJK UNIFIED IDEOGRAPH-4E2D". Null if unassigned. */
    val name: String?,
)

object UnicodeMetadata {
    private const val MAX_CODE_POINT = 0x10FFFF

    fun of(codePoint: Int): UnicodeCharacterInfo {
        if (codePoint !in 0..MAX_CODE_POINT || codePoint in 0xD800..0xDFFF) {
            return UnicodeCharacterInfo(null, null, null)
        }
        val block = Character.UnicodeBlock.of(codePoint)
        return UnicodeCharacterInfo(
            block = block?.toString()?.replace('_', ' '),
            blockRange = block?.let { blockRange(codePoint, it) },
            name = Character.getName(codePoint),
        )
    }

    /**
     * `Character.UnicodeBlock` does not expose its start/end publicly. Blocks
     * are contiguous ranges, so two binary searches find the edges in O(log n)
     * without scanning a million code points or bundling a generated table.
     */
    private fun blockRange(codePoint: Int, block: Character.UnicodeBlock): IntRange {
        var low = 0
        var high = codePoint
        while (low < high) {
            val mid = (low + high) ushr 1
            if (block == Character.UnicodeBlock.of(mid)) high = mid else low = mid + 1
        }
        val first = low

        low = codePoint
        high = MAX_CODE_POINT
        while (low < high) {
            val mid = (low + high + 1) ushr 1
            if (block == Character.UnicodeBlock.of(mid)) low = mid else high = mid - 1
        }
        return first..low
    }
}
