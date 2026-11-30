package com.geno1024.ai.upermime.unihan

import android.content.Context
import com.geno1024.ai.upermime.core.UnihanData
import com.geno1024.ai.upermime.core.UnihanIndex
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.DigestInputStream
import java.security.MessageDigest

/** Downloads the official Unihan.zip once, then keeps a searchable local index. */
object UnihanRepository {
    const val VERSION = "18.0.0"
    const val SOURCE_URL = "https://www.unicode.org/Public/18.0.0/ucd/Unihan.zip"
    const val EXPECTED_BYTES = 8_340_649L
    const val EXPECTED_SHA256 =
        "4c93ea9c1f636451729a840978f1667a53886af37ba854fdcce109721c63d43e"
    private const val INDEX_FORMAT = 2
    private const val DOWNLOAD_URL = SOURCE_URL
    private const val USER_AGENT = "uPerm-IME-Unihan/1.0"
    private const val DIR_NAME = "unihan"
    private const val ZIP_NAME = "Unihan.zip"
    private const val INDEX_NAME = "index.tsv"
    private const val BUFFER_SIZE = 64 * 1024

    @Volatile
    private var cache: UnihanIndex? = null

    data class Status(
        val installed: Boolean,
        val version: String?,
        val entries: Int,
        val fields: Int,
        val bytes: Long,
        val indexFormat: Int,
        val downloadedAt: Long,
        val sourceBytes: Long = EXPECTED_BYTES,
        val sourceSha256: String = EXPECTED_SHA256,
    )

    enum class Error { NETWORK, CHECKSUM, READ }

    class UnihanException(val error: Error) : IOException(error.name)

    fun status(context: Context): Status {
        val settings = UnihanSettings(context)
        val index = File(dir(context), INDEX_NAME)
        if (!index.isFile || settings.version != VERSION ||
            settings.indexFormat != INDEX_FORMAT || settings.fields <= 0 ||
            settings.bytes != index.length()
        ) {
            delete(context)
            return Status(false, null, 0, 0, 0L, 0, 0L)
        }
        return Status(
            installed = true,
            version = settings.version,
            entries = settings.entries,
            fields = settings.fields,
            bytes = index.length(),
            indexFormat = settings.indexFormat,
            downloadedAt = settings.downloadedAt,
        )
    }

    /** Returns the already-loaded index; disk I/O happens only in [preload]. */
    fun cachedIndex(): UnihanIndex? = cache

    /** The compact five-field view used by the keyboard's `Han` row. */
    fun cachedEntries() = cache?.entries

    fun preload(context: Context) {
        if (cache != null || !status(context).installed) return
        cache = UnihanData.readIndex(File(dir(context), INDEX_NAME))
    }

    /** Blocking; call from Dispatchers.IO. Progress is a whole percent. */
    fun download(context: Context, onProgress: (Int) -> Unit) {
        val directory = dir(context)
        directory.mkdirs()
        val part = File(directory, "$ZIP_NAME.part")
        val zip = File(directory, ZIP_NAME)
        val index = File(directory, INDEX_NAME)
        val indexPart = File(directory, "$INDEX_NAME.part")

        try {
            downloadZip(part, onProgress)
            if (!part.renameTo(zip)) throw UnihanException(Error.READ)
            val loaded = UnihanData.buildIndex(zip, indexPart)
            if (!indexPart.renameTo(index)) throw UnihanException(Error.READ)

            val settings = UnihanSettings(context)
            settings.version = VERSION
            settings.indexFormat = INDEX_FORMAT
            settings.entries = loaded.entries.size
            settings.fields = loaded.fields.size
            settings.bytes = index.length()
            settings.downloadedAt = System.currentTimeMillis()
            cache = loaded
            zip.delete()
            onProgress(100)
        } catch (e: Exception) {
            zip.delete()
            throw e
        } finally {
            part.delete()
            indexPart.delete()
        }
    }

    fun delete(context: Context) {
        cache = null
        val directory = dir(context)
        File(directory, ZIP_NAME).delete()
        File(directory, "$ZIP_NAME.part").delete()
        File(directory, INDEX_NAME).delete()
        File(directory, "$INDEX_NAME.part").delete()
        UnihanSettings(context).clear()
    }

    private fun downloadZip(part: File, onProgress: (Int) -> Unit) {
        val connection = try {
            (URL(DOWNLOAD_URL).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 60_000
                setRequestProperty("User-Agent", USER_AGENT)
            }
        } catch (_: IOException) {
            throw UnihanException(Error.NETWORK)
        }
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw UnihanException(Error.NETWORK)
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
                        if (total != EXPECTED_BYTES) throw UnihanException(Error.CHECKSUM)
                    }
                }
            }
            val hash = digest.digest().joinToString("") { "%02x".format(it) }
            if (!hash.equals(EXPECTED_SHA256, ignoreCase = true)) {
                throw UnihanException(Error.CHECKSUM)
            }
        } catch (e: UnihanException) {
            throw e
        } catch (_: IOException) {
            throw UnihanException(Error.NETWORK)
        } finally {
            connection.disconnect()
        }
    }

    private fun dir(context: Context): File = File(context.applicationContext.filesDir, DIR_NAME)
}
