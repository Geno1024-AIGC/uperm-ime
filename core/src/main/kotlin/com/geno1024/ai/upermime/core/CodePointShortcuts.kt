package com.geno1024.ai.upermime.core

/**
 * Recent and favourited code points shared by every platform module.
 * Storage is a flat string so Android SharedPreferences and a future Windows
 * settings file can use the same format without another dependency.
 */
class CodePointShortcuts(
    private val recentLimit: Int = 12,
    private val favoriteLimit: Int = 12,
) {
    private val recent = ArrayDeque<Int>()
    private val favorites = LinkedHashSet<Int>()

    /** Most recently used first; duplicates move back to the front. */
    fun record(codePoint: Int) {
        if (!isValid(codePoint)) return
        recent.remove(codePoint)
        recent.addFirst(codePoint)
        while (recent.size > recentLimit) recent.removeLast()
    }

    /** Appends in serialized order, which is already most-recent-first. */
    private fun addRecent(codePoint: Int) {
        if (!isValid(codePoint)) return
        recent.remove(codePoint)
        recent.addLast(codePoint)
        while (recent.size > recentLimit) recent.removeLast()
    }

    fun toggleFavorite(codePoint: Int): Boolean {
        if (!isValid(codePoint)) return false
        if (!favorites.add(codePoint)) {
            favorites.remove(codePoint)
            return false
        }
        trimFavorites()
        return true
    }

    private fun addFavorite(codePoint: Int) {
        if (!isValid(codePoint)) return
        favorites.add(codePoint)
        trimFavorites()
    }

    private fun trimFavorites() {
        while (favorites.size > favoriteLimit) {
            favorites.remove(favorites.first())
        }
    }

    fun isFavorite(codePoint: Int): Boolean = codePoint in favorites

    fun recents(): List<Int> = recent.toList()

    fun favorites(): List<Int> = favorites.toList()

    /** e.g. `r:4E2D,1F600|f:4E00` */
    fun serialize(): String = listOf(
        RECENT_KEY + recent.joinToString(",") { hex(it) },
        FAVORITE_KEY + favorites.joinToString(",") { hex(it) },
    ).joinToString("|")

    companion object {
        private const val RECENT_KEY = "r:"
        private const val FAVORITE_KEY = "f:"

        fun deserialize(value: String?): CodePointShortcuts {
            val result = CodePointShortcuts()
            if (value.isNullOrBlank()) return result
            for (part in value.split('|')) {
                val (key, body) = when {
                    part.startsWith(RECENT_KEY) -> true to part.removePrefix(RECENT_KEY)
                    part.startsWith(FAVORITE_KEY) -> false to part.removePrefix(FAVORITE_KEY)
                    else -> continue
                }
                for (item in body.split(',')) {
                    val codePoint = item.toIntOrNull(16) ?: continue
                    if (key) result.addRecent(codePoint) else result.addFavorite(codePoint)
                }
            }
            return result
        }

        private fun isValid(codePoint: Int): Boolean =
            codePoint in 0..0x10FFFF && codePoint !in 0xD800..0xDFFF

        private fun hex(codePoint: Int): String =
            codePoint.toString(16).uppercase().padStart(4, '0')
    }
}
