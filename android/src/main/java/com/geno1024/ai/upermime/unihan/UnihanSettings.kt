package com.geno1024.ai.upermime.unihan

import android.content.Context
import androidx.core.content.edit

/** Cached description of the locally generated Unihan index, not its truth. */
class UnihanSettings(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    var version: String?
        get() = prefs.getString(KEY_VERSION, null)
        set(value) = prefs.edit { putString(KEY_VERSION, value) }

    var indexFormat: Int
        get() = prefs.getInt(KEY_INDEX_FORMAT, 0)
        set(value) = prefs.edit { putInt(KEY_INDEX_FORMAT, value) }

    var bytes: Long
        get() = prefs.getLong(KEY_BYTES, 0L)
        set(value) = prefs.edit { putLong(KEY_BYTES, value) }

    var entries: Int
        get() = prefs.getInt(KEY_ENTRIES, 0)
        set(value) = prefs.edit { putInt(KEY_ENTRIES, value) }

    var fields: Int
        get() = prefs.getInt(KEY_FIELDS, 0)
        set(value) = prefs.edit { putInt(KEY_FIELDS, value) }

    var downloadedAt: Long
        get() = prefs.getLong(KEY_DOWNLOADED_AT, 0L)
        set(value) = prefs.edit { putLong(KEY_DOWNLOADED_AT, value) }

    fun clear() = prefs.edit { clear() }

    private companion object {
        const val NAME = "uperm-ime-unihan"
        const val KEY_VERSION = "version"
        const val KEY_INDEX_FORMAT = "indexFormat"
        const val KEY_BYTES = "bytes"
        const val KEY_ENTRIES = "entries"
        const val KEY_FIELDS = "fields"
        const val KEY_DOWNLOADED_AT = "downloadedAt"
    }
}
