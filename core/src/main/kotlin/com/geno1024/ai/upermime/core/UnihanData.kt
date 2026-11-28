package com.geno1024.ai.upermime.core

import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.util.zip.ZipFile

/** The small subset of Unihan fields this keyboard actually shows. */
data class UnihanEntry(
    val definition: String = "",
    val mandarin: String = "",
    val cantonese: String = "",
    val strokes: String = "",
    val radical: String = "",
)

/**
 * Pure-Kotlin Unihan subset: reads the official `Unihan.zip`, keeps five fields,
 * and stores them as one sorted TSV per code point. A future Windows TSF can
 * reuse both the parser and the on-disk format.
 */
object UnihanData {
    private const val READINGS = "Unihan_Readings.txt"
    private const val IRG_SOURCES = "Unihan_IRGSources.txt"

    private val fields = listOf(
        "kDefinition",
        "kMandarin",
        "kCantonese",
        "kTotalStrokes",
        "kRSUnicode",
    )

    /** Builds the compact index; the caller owns both files and may delete the zip. */
    fun buildIndex(zip: File, index: File): Map<Int, UnihanEntry> {
        val entries = parse(zip)
        val tmp = File(index.parentFile, "${index.name}.part")
        tmp.bufferedWriter(Charsets.UTF_8).use { writer ->
            for (codePoint in entries.keys.sorted()) {
                val entry = entries.getValue(codePoint)
                writer.write(
                    listOf(
                        codePoint.toString(16).uppercase().padStart(4, '0'),
                        entry.definition,
                        entry.mandarin,
                        entry.cantonese,
                        entry.strokes,
                        entry.radical,
                    ).joinToString("\t"),
                )
                writer.newLine()
            }
        }
        if (!tmp.renameTo(index)) throw IllegalStateException("Cannot promote Unihan index")
        return entries
    }

    fun readIndex(index: File): Map<Int, UnihanEntry> {
        val result = HashMap<Int, UnihanEntry>(110_000)
        index.bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines.forEach { line ->
                if (line.isBlank()) return@forEach
                val parts = line.split('\t')
                if (parts.size < 6) return@forEach
                val codePoint = parts[0].toIntOrNull(16) ?: return@forEach
                result[codePoint] = UnihanEntry(
                    definition = parts[1],
                    mandarin = parts[2],
                    cantonese = parts[3],
                    strokes = parts[4],
                    radical = parts[5],
                )
            }
        }
        return result
    }

    private fun parse(zip: File): Map<Int, UnihanEntry> {
        val result = HashMap<Int, UnihanEntry>(110_000)
        ZipFile(zip).use { archive ->
            for (name in listOf(READINGS, IRG_SOURCES)) {
                val entry = archive.getEntry(name) ?: throw IllegalArgumentException("Missing $name")
                archive.getInputStream(entry).use { stream ->
                    BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).useLines { lines ->
                        lines.forEach { line -> parseLine(line, result) }
                    }
                }
            }
        }
        return result
    }

    private fun parseLine(line: String, result: MutableMap<Int, UnihanEntry>) {
        if (line.isBlank() || line.startsWith('#') || !line.startsWith("U+")) return
        val parts = line.split('\t', limit = 3)
        if (parts.size < 3) return
        val codePoint = parts[0].removePrefix("U+").toIntOrNull(16) ?: return
        val fieldIndex = fields.indexOf(parts[1])
        if (fieldIndex < 0) return

        // A Unihan value can be several space-separated readings/indices. The
        // count fields use only the first; text fields keep them all.
        val raw = parts[2].replace('\t', ' ').replace('\r', ' ').trim()
        val value = if (fieldIndex >= 3) raw.split(Regex("\\s+")).firstOrNull().orEmpty() else raw
        if (value.isEmpty()) return

        val previous = result[codePoint] ?: UnihanEntry()
        result[codePoint] = when (parts[1]) {
            "kDefinition" -> previous.copy(definition = value)
            "kMandarin" -> previous.copy(mandarin = value)
            "kCantonese" -> previous.copy(cantonese = value)
            "kTotalStrokes" -> previous.copy(strokes = value)
            else -> previous.copy(radical = value)
        }
    }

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
}
