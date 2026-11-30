package com.geno1024.ai.upermime.core

import java.io.File
import java.util.Locale

/** One official Unicode character name and the code point it belongs to. */
data class UnicodeNameHit(
    val codePoint: Int,
    val name: String,
)

/**
 * A compact, case-insensitive index of official Unicode character names.
 * It is built from the fixed official UnicodeData.txt and kept on the device;
 * no network or platform API is involved in a search.
 */
class NameIndex internal constructor(
    private val hits: List<UnicodeNameHit>,
    private val foldedNames: List<String>,
) {
    val size: Int get() = hits.size

    /**
     * Finds names containing [query], folded for case-insensitive input.
     * Results stay in code-point order, the same order as the source file.
     * The default cap keeps broad queries such as "CJK" usable on a phone.
     */
    fun search(query: String, limit: Int = DEFAULT_LIMIT): List<UnicodeNameHit> {
        val needle = UnicodeNames.fold(query)
        if (needle.isEmpty()) return emptyList()
        val results = ArrayList<UnicodeNameHit>()
        for (index in hits.indices) {
            if (!foldedNames[index].contains(needle)) continue
            results += hits[index]
            if (results.size >= limit) break
        }
        return results
    }

    private companion object {
        const val DEFAULT_LIMIT = 500
    }
}

/** Parses UnicodeData.txt into a flat index; the raw data is not kept. */
object UnicodeNames {
    const val INDEX_FORMAT = 1

    fun fold(value: String): String = value.trim().lowercase(Locale.ROOT)

    /**
     * Ranges (for example `<CJK Ideograph, First>`) have no per-code-point name
     * in UnicodeData.txt and are skipped. Control characters store their real
     * name in the final field instead of the usual name field, so that alias
     * is used when present.
     */
    fun buildIndex(lines: Sequence<String>): List<UnicodeNameHit> = buildList {
        lines.forEach { line ->
            val fields = line.split(';')
            if (fields.size < 2) return@forEach
            val codePoint = fields[0].toIntOrNull(16) ?: return@forEach
            if (codePoint !in 0..0x10FFFF || codePoint in 0xD800..0xDFFF) return@forEach
            var name = fields[1]
            if (name == "<control>") name = fields.getOrNull(10).orEmpty()
            if (name.isEmpty() || name.startsWith('<')) return@forEach
            add(UnicodeNameHit(codePoint, name))
        }
    }

    fun writeIndex(entries: List<UnicodeNameHit>, file: File) {
        file.bufferedWriter(Charsets.UTF_8).use { out ->
            entries.forEach { hit ->
                out.write(hit.codePoint.toString(16).uppercase(Locale.ROOT))
                out.append('\t')
                out.write(hit.name)
                out.append('\n')
            }
        }
    }

    fun readIndex(file: File): NameIndex {
        val hits = ArrayList<UnicodeNameHit>()
        val foldedNames = ArrayList<String>()
        file.bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines.forEach { line ->
                val tab = line.indexOf('\t')
                if (tab <= 0) return@forEach
                val codePoint = line.substring(0, tab).toIntOrNull(16) ?: return@forEach
                val name = line.substring(tab + 1)
                hits += UnicodeNameHit(codePoint, name)
                foldedNames += fold(name)
            }
        }
        return NameIndex(hits, foldedNames)
    }
}
