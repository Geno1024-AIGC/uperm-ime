package com.geno1024.ai.upermime.shortcuts

import android.content.Context
import androidx.core.content.edit
import com.geno1024.ai.upermime.core.CodePointShortcuts

/** Persists the compact shortcut string; [CodePointShortcuts] owns the meaning. */
class CodePointPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun load(): CodePointShortcuts = CodePointShortcuts.deserialize(prefs.getString(KEY, null))

    fun save(shortcuts: CodePointShortcuts) {
        prefs.edit { putString(KEY, shortcuts.serialize()) }
    }

    /** One-shot hand-off from the search page to the next input view. */
    var pendingCodePoint: Int?
        get() = prefs.getString(KEY_PENDING, null)?.toIntOrNull(16)
        set(value) = prefs.edit {
            if (value == null) {
                remove(KEY_PENDING)
            } else {
                putString(KEY_PENDING, value.toString(16).uppercase())
            }
        }

    fun consumePendingCodePoint(): Int? {
        val value = pendingCodePoint
        if (value != null) pendingCodePoint = null
        return value
    }

    private companion object {
        const val NAME = "uperm-ime-shortcuts"
        const val KEY = "codePoints"
        const val KEY_PENDING = "pendingCodePoint"
    }
}
