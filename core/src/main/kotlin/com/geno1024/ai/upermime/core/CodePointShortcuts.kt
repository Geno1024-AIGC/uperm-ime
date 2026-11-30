package com.geno1024.ai.upermime.core

/**
 * Recent and favourited code points shared by every platform module.
 * Storage is a flat string so Android SharedPreferences and a future Windows
 * settings file can use the same format without another dependency. Neither
 * list has a cap; the user decides when to clear them.
 */
class CodePointShortcuts {
    private val recent = ArrayDeque<Int>()
    private val favorites = LinkedHashSet<Int>()

    /** Most recently used first; duplicates move back to the front. */
    fun record(codePoint: Int) {
        if (!isValid(codePoint)) return
        recent.remove(codePoint)
        recent.addFirst(codePoint)
    }

    fun toggleFavorite(codePoint: Int): Boolean {
        if (!isValid(codePoint)) return false
        if (!favorites.add(codePoint)) {
            favorites.remove(codePoint)
            return false
        }
        return true
    }

    fun isFavorite(codePoint: Int): Boolean = codePoint in favorites

    fun recents(): List<Int> = recent.toList()

    fun favorites(): List<Int> = favorites.toList()

    /** e.g. `r:4E2D,1F600|f:4E00` */
    fun serialize(): String = listOf(
        RECENT_KEY + recent.joinToString(",") { hex(it) },
        FAVORITE_KEY + favorites.joinToString(",") { hex(it) },
    ).joinToString("|")

    /**
     * Portable, dependency-free backup of favourites only. Recents stay local:
     * they describe this device's history, not a collection worth sharing.
     */
    fun exportFavorites(): String =
        "{\"kind\":\"uperm-favorites\",\"version\":$BACKUP_VERSION,\"favorites\":[" +
            favorites.joinToString(",") { "\"${hex(it)}\"" } + "]}"

    /** Merges a backup into the existing collection; returns the number added. */
    fun importFavorites(json: String): Int {
        val kind = BACKUP_KIND_REGEX.find(json)?.groupValues?.get(1)
            ?: throw IllegalArgumentException("Not an uPerm favorites backup")
        require(kind == "uperm-favorites") { "Not an uPerm favorites backup" }
        val version = BACKUP_VERSION_REGEX.find(json)?.groupValues?.get(1)?.toIntOrNull()
            ?: throw IllegalArgumentException("Backup version is missing")
        require(version == BACKUP_VERSION) { "Unsupported favorites backup version: $version" }
        val body = BACKUP_FAVORITES_REGEX.find(json)?.groupValues?.get(1)
            ?: throw IllegalArgumentException("Backup has no favorites array")
        var added = 0
        BACKUP_CODE_REGEX.findAll(body).forEach { match ->
            val codePoint = match.groupValues[1].toIntOrNull(16) ?: return@forEach
            if (isValid(codePoint) && favorites.add(codePoint)) added++
        }
        return added
    }

    companion object {
        private const val RECENT_KEY = "r:"
        private const val FAVORITE_KEY = "f:"
        private const val BACKUP_VERSION = 1
        private val BACKUP_KIND_REGEX = Regex("\"kind\"\\s*:\\s*\"([^\"]+)\"")
        private val BACKUP_VERSION_REGEX = Regex("\"version\"\\s*:\\s*(\\d+)")
        private val BACKUP_FAVORITES_REGEX = Regex("\"favorites\"\\s*:\\s*\\[([^\\]]*)\\]")
        private val BACKUP_CODE_REGEX = Regex("\"([0-9A-Fa-f]{1,8})\"")

        fun deserialize(value: String?): CodePointShortcuts {
            val result = CodePointShortcuts()
            if (value.isNullOrBlank()) return result
            for (part in value.split('|')) {
                val isRecent = when {
                    part.startsWith(RECENT_KEY) -> true
                    part.startsWith(FAVORITE_KEY) -> false
                    else -> continue
                }
                val body = if (isRecent) part.removePrefix(RECENT_KEY) else part.removePrefix(FAVORITE_KEY)
                for (item in body.split(',')) {
                    val codePoint = item.toIntOrNull(16) ?: continue
                    if (isRecent) result.addRecent(codePoint) else result.addFavorite(codePoint)
                }
            }
            return result
        }

        private fun isValid(codePoint: Int): Boolean =
            codePoint in 0..0x10FFFF && codePoint !in 0xD800..0xDFFF

        private fun hex(codePoint: Int): String =
            codePoint.toString(16).uppercase().padStart(4, '0')

        /** Appends in serialized order, which is already most-recent-first. */
        private fun CodePointShortcuts.addRecent(codePoint: Int) {
            if (!isValid(codePoint)) return
            recent.remove(codePoint)
            recent.addLast(codePoint)
        }

        private fun CodePointShortcuts.addFavorite(codePoint: Int) {
            if (!isValid(codePoint)) return
            favorites.add(codePoint)
        }
    }
}
