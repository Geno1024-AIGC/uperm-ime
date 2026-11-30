package com.geno1024.ai.upermime.names

import android.content.Context
import com.geno1024.ai.upermime.core.NameIndex
import com.geno1024.ai.upermime.core.UnicodeNames
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.DigestInputStream
import java.security.MessageDigest

/** Downloads the official UnicodeData.txt once and keeps a compact name index. */
object NameIndexRepository {
    const val VERSION = "18.0.0"
    const val SOURCE_URL = "https://www.unicode.org/Public/18.0.0/ucd/UnicodeData.txt"
    const val EXPECTED_BYTES = 2_243_593L
    const val EXPECTED_SHA256 =
        "0736451de439ae7baf1425136617da495e09ee5afbe6e394374db7009ea08950"

    private const val INDEX_FORMAT = UnicodeNames.INDEX_FORMAT
    private const val USER_AGENT = "uPerm-IME-Names/1.0"
    private const val DIR_NAME = "names"
    private const val SOURCE_NAME = "UnicodeData.txt"
    private const val INDEX_NAME = "names.tsv"
    private const val BUFFER_SIZE = 64 * 1024

    @Volatile
    private var cache: NameIndex? = null

    data class Status(
        val installed: Boolean,
        val version: String?,
        val entries: Int,
        val bytes: Long,
        val indexFormat: Int,
        val downloadedAt: Long,
        val sourceBytes: Long = EXPECTED_BYTES,
        val sourceSha256: String = EXPECTED_SHA256,
    )

    enum class Error { NETWORK, CHECKSUM, READ }

    class NameIndexException(val error: Error) : IOException(error.name)

    fun status(context: Context): Status {
        val settings = NameIndexSettings(context)
        val index = File(dir(context), INDEX_NAME)
        if (!index.isFile || settings.version != VERSION ||
            settings.indexFormat != INDEX_FORMAT || settings.entries <= 0 ||
            settings.bytes != index.length()
        ) {
            delete(context)
            return Status(false, null, 0, 0L, 0, 0L)
        }
        return Status(
            installed = true,
            version = settings.version,
            entries = settings.entries,
            bytes = index.length(),
            indexFormat = settings.indexFormat,
            downloadedAt = settings.downloadedAt,
        )
    }

    /** Returns the already-loaded index; disk I/O happens only in [preload]. */
    fun cachedIndex(): NameIndex? = cache

    fun preload(context: Context) {
        if (cache != null || !status(context).installed) return
        cache = UnicodeNames.readIndex(File(dir(context), INDEX_NAME))
    }

    /** Blocking; call from Dispatchers.IO. Progress is a whole percent. */
    fun download(context: Context, onProgress: (Int) -> Unit) {
        val directory = dir(context)
        directory.mkdirs()
        val part = File(directory, "$SOURCE_NAME.part")
        val source = File(directory, SOURCE_NAME)
        val index = File(directory, INDEX_NAME)
        val indexPart = File(directory, "$INDEX_NAME.part")

        try {
            downloadSource(part, onProgress)
            if (!part.renameTo(source)) throw NameIndexException(Error.READ)
            val entries = source.bufferedReader(Charsets.UTF_8).useLines { lines ->
                UnicodeNames.buildIndex(lines)
            }
            UnicodeNames.writeIndex(entries, indexPart)
            if (!indexPart.renameTo(index)) throw NameIndexException(Error.READ)

            val settings = NameIndexSettings(context)
            settings.version = VERSION
            settings.indexFormat = INDEX_FORMAT
            settings.entries = entries.size
            settings.bytes = index.length()
            settings.downloadedAt = System.currentTimeMillis()
            cache = UnicodeNames.readIndex(index)
            source.delete()
            onProgress(100)
        } catch (e: Exception) {
            source.delete()
            throw e
        } finally {
            part.delete()
            indexPart.delete()
        }
    }

    fun delete(context: Context) {
        cache = null
        val directory = dir(context)
        File(directory, SOURCE_NAME).delete()
        File(directory, "$SOURCE_NAME.part").delete()
        File(directory, INDEX_NAME).delete()
        File(directory, "$INDEX_NAME.part").delete()
        NameIndexSettings(context).clear()
    }

    private fun downloadSource(part: File, onProgress: (Int) -> Unit) {
        val connection = try {
            (URL(SOURCE_URL).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 60_000
                setRequestProperty("User-Agent", USER_AGENT)
            }
        } catch (_: IOException) {
            throw NameIndexException(Error.NETWORK)
        }
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw NameIndexException(Error.NETWORK)
            }
            val digest = MessageDigest.getInstance("SHA-256")
            var lastPercent = -1
            connection.inputStream.use { input ->
                DigestInputStream(input, digest).use { checked ->
                    FileOutputStream(part).use { output ->
                        val buffer = ByteArray(BUFFER_SIZE)
                        var total = 0L
                        while (true) {
                            val read = checked.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            total += read
                            val percent = (total * 100 / EXPECTED_BYTES).toInt().coerceAtMost(100)
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(percent)
                            }
                        }
                        if (total != EXPECTED_BYTES) throw NameIndexException(Error.CHECKSUM)
                    }
                }
            }
            val hash = digest.digest().joinToString("") { "%02x".format(it) }
            if (!hash.equals(EXPECTED_SHA256, ignoreCase = true)) {
                throw NameIndexException(Error.CHECKSUM)
            }
        } catch (e: NameIndexException) {
            throw e
        } catch (_: IOException) {
            throw NameIndexException(Error.NETWORK)
        } finally {
            connection.disconnect()
        }
    }

    private fun dir(context: Context): File = File(context.applicationContext.filesDir, DIR_NAME)
}
