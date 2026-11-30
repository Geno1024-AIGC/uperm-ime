package com.geno1024.ai.upermime.core

import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.text.Normalizer
import java.util.TreeMap
import java.util.TreeSet
import java.util.zip.ZipFile

/** Five fields used by the compact `Han` row on the keyboard. */
data class UnihanEntry(
    val definition: String = "",
    val mandarin: String = "",
    val cantonese: String = "",
    val strokes: String = "",
    val radical: String = "",
)

/** One matching Unihan field; the field name is part of the result. */
data class UnihanHit(
    val codePoint: Int,
    val field: String,
    val value: String,
)

/** One Unihan field value, used by the full character-detail view. */
data class UnihanFieldValue(
    val field: String,
    val value: String,
)

/**
 * All Unihan fields for all code points, stored as one raw and one folded blob
 * per code point. Search stays case/tone insensitive and every hit carries the
 * official field name, e.g. `kHanyuPinyin`.
 */
class UnihanIndex internal constructor(
    val entries: Map<Int, UnihanEntry>,
    val fields: List<String>,
    private val records: Map<Int, String>,
    private val folded: Map<Int, String>,
) {
    private val codePoints = records.keys.sorted().toIntArray()

    /** Every Unihan field for one code point, sorted by official field name. */
    fun fieldsFor(codePoint: Int): List<UnihanFieldValue> {
        val record = records[codePoint] ?: return emptyList()
        return record.split(UnihanData.FIELD_SEPARATOR).mapNotNull { pair ->
            val equals = pair.indexOf('=')
            if (equals <= 0) {
                null
            } else {
                UnihanFieldValue(pair.substring(0, equals), pair.substring(equals + 1))
            }
        }.sortedBy { it.field }
    }

    /**
     * Searches values in every Unihan field, or only in [field] when given.
     * [source] keeps only hits whose IRG source id belongs to that group, and
     * [sort] chooses the visible ordering without changing what was found.
     */
    fun search(
        query: String,
        field: String? = null,
        source: String? = null,
        sort: UnihanSort = UnihanSort.CODE_POINT,
    ): List<UnihanHit> {
        val needle = UnihanData.fold(query).trim()
        if (needle.isEmpty()) return emptyList()
        val onlyField = field?.takeIf(String::isNotBlank)
        val onlySource = source?.takeIf(String::isNotBlank)
        val result = ArrayList<UnihanHit>()
        for (codePoint in codePoints) {
            val foldedBlob = folded[codePoint] ?: continue
            if (!foldedBlob.contains(needle)) continue
            val foldedParts = foldedBlob.split(UnihanData.FIELD_SEPARATOR)
            val rawParts = records.getValue(codePoint).split(UnihanData.FIELD_SEPARATOR)
            if (onlySource != null && !hasSource(onlySource, rawParts)) continue
            for (index in 0 until minOf(foldedParts.size, rawParts.size)) {
                if (!foldedParts[index].contains(needle)) continue
                val pair = rawParts[index]
                val equals = pair.indexOf('=')
                if (equals <= 0) continue
                val hitField = pair.substring(0, equals)
                if (onlyField != null && !hitField.equals(onlyField, ignoreCase = true)) continue
                result += UnihanHit(codePoint, hitField, pair.substring(equals + 1))
            }
        }
        return when (sort) {
            UnihanSort.CODE_POINT -> result
            UnihanSort.FIELD -> result.sortedWith(
                compareBy<UnihanHit> { it.field }.thenBy { it.codePoint }.thenBy { it.value },
            )
            UnihanSort.VALUE -> result.sortedWith(
                compareBy<UnihanHit> { UnihanData.fold(it.value) }
                    .thenBy { it.codePoint }
                    .thenBy { it.field },
            )
        }
    }

    /** Source filtering is a property of the character, not of the matching field. */
    private fun hasSource(group: String, parts: List<String>): Boolean = parts.any { pair ->
        val equals = pair.indexOf('=')
        equals > 0 && IrgSources.matches(
            group,
            pair.substring(0, equals),
            pair.substring(equals + 1),
        )
    }
}

/**
 * Pure-Kotlin Unihan reader: keeps every field of every `Unihan_*.txt` file and
 * stores one raw/folded TSV line per code point. A future Windows TSF can reuse
 * both the parser and the on-disk format.
 */
object UnihanData {
    internal const val FIELD_SEPARATOR = "\u001f"

    /** Builds the compact index; the caller owns both files and may delete the zip. */
    fun buildIndex(zip: File, index: File): UnihanIndex {
        val raw = TreeMap<Int, StringBuilder>()
        val folded = HashMap<Int, StringBuilder>(110_000)
        ZipFile(zip).use { archive ->
            val entries = archive.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                if (entry.isDirectory || !entry.name.startsWith("Unihan_") ||
                    !entry.name.endsWith(".txt")
                ) {
                    continue
                }
                archive.getInputStream(entry).use { stream ->
                    BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).useLines { lines ->
                        lines.forEach { line -> parseLine(line, raw, folded) }
                    }
                }
            }
        }
        if (raw.isEmpty()) throw IllegalArgumentException("No Unihan fields found")

        val tmp = File(index.parentFile, "${index.name}.part")
        tmp.bufferedWriter(Charsets.UTF_8).use { writer ->
            for ((codePoint, rawBlob) in raw) {
                writer.write(
                    listOf(
                        hex(codePoint),
                        rawBlob.toString(),
                        folded.getValue(codePoint).toString(),
                    ).joinToString("\t"),
                )
                writer.newLine()
            }
        }
        if (!tmp.renameTo(index)) throw IllegalStateException("Cannot promote Unihan index")
        return readIndex(index)
    }

    fun readIndex(index: File): UnihanIndex {
        val entries = HashMap<Int, UnihanEntry>(110_000)
        val records = HashMap<Int, String>(110_000)
        val folded = HashMap<Int, String>(110_000)
        val fieldNames = TreeSet<String>()
        index.bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines.forEach { line ->
                if (line.isBlank()) return@forEach
                val parts = line.split('\t', limit = 3)
                if (parts.size < 3) return@forEach
                val codePoint = parts[0].toIntOrNull(16) ?: return@forEach
                records[codePoint] = parts[1]
                folded[codePoint] = parts[2]
                entries[codePoint] = entryOf(parts[1], fieldNames)
            }
        }
        return UnihanIndex(entries, fieldNames.toList(), records, folded)
    }

    private fun parseLine(
        line: String,
        raw: MutableMap<Int, StringBuilder>,
        folded: MutableMap<Int, StringBuilder>,
    ) {
        if (line.isBlank() || line.startsWith('#') || !line.startsWith("U+")) return
        val parts = line.split('\t', limit = 3)
        if (parts.size < 3) return
        val codePoint = parts[0].removePrefix("U+").toIntOrNull(16) ?: return
        val field = parts[1].trim()
        if (field.isEmpty()) return
        val value = parts[2]
            .replace('\t', ' ')
            .replace('\r', ' ')
            .replace('\n', ' ')
            .replace(FIELD_SEPARATOR[0], ' ')
            .trim()
        if (value.isEmpty()) return

        appendSegment(raw.getOrPut(codePoint) { StringBuilder() }, "$field=$value")
        // kRSUnicode is stored as `2.3`; also fold the rendered Kangxi radical
        // so typing `⼁` finds the same field.
        val searchable = if (field == "kRSUnicode") "$value ${radicalDisplay(value)}" else value
        appendSegment(folded.getOrPut(codePoint) { StringBuilder() }, fold(searchable))
    }

    private fun appendSegment(target: StringBuilder, value: String) {
        if (target.isNotEmpty()) target.append(FIELD_SEPARATOR)
        target.append(value)
    }

    private fun entryOf(record: String, fieldNames: MutableSet<String>): UnihanEntry {
        var definition = ""
        var mandarin = ""
        var cantonese = ""
        var strokes = ""
        var radical = ""
        record.split(FIELD_SEPARATOR).forEach { pair ->
            val equals = pair.indexOf('=')
            if (equals <= 0) return@forEach
            val field = pair.substring(0, equals)
            val value = pair.substring(equals + 1)
            fieldNames.add(field)
            when (field) {
                "kDefinition" -> definition = joinValue(definition, value)
                "kMandarin" -> mandarin = joinValue(mandarin, value)
                "kCantonese" -> cantonese = joinValue(cantonese, value)
                "kTotalStrokes" -> strokes = firstToken(value)
                "kRSUnicode" -> radical = firstToken(value)
            }
        }
        return UnihanEntry(definition, mandarin, cantonese, strokes, radical)
    }

    private fun joinValue(current: String, value: String): String = when {
        value.isEmpty() -> current
        current.isEmpty() -> value
        else -> "$current $value"
    }

    private fun firstToken(value: String): String =
        value.split(Regex("\\s+")).firstOrNull().orEmpty()

    /** Renders `2.3` as `⼁+3` using the Kangxi Radical block at U+2F00. */
    fun radicalDisplay(value: String): String {
        if (value.isBlank()) return ""
        val dot = value.indexOf('.')
        val number = (if (dot >= 0) value.substring(0, dot) else value)
            .trim()
            .trimEnd('\'')
            .toIntOrNull()
            ?: return value
        if (number !in 1..214) return value
        val glyph = Character.toChars(0x2F00 + number - 1).concatToString()
        val residue = if (dot >= 0) value.substring(dot + 1) else "0"
        return "$glyph+$residue"
    }

    /** One compact line for the keyboard's `Han` row, English labels omitted. */
    fun summary(entry: UnihanEntry): String = buildList {
        entry.definition.takeIf(String::isNotBlank)?.let { definition ->
            add(definition.substringBefore(';').trim().ifEmpty { definition })
        }
        entry.mandarin.takeIf(String::isNotBlank)?.let(::add)
        entry.cantonese.takeIf(String::isNotBlank)?.let { add("yue:$it") }
        entry.strokes.takeIf(String::isNotBlank)?.let { add("$it strokes") }
        radicalDisplay(entry.radical).takeIf(String::isNotBlank)?.let(::add)
    }.joinToString(" · ")

    internal fun fold(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(MARKS, "")
            .lowercase()

    private fun hex(codePoint: Int): String =
        codePoint.toString(16).uppercase().padStart(4, '0')

    private val MARKS = Regex("\\p{M}")
}
