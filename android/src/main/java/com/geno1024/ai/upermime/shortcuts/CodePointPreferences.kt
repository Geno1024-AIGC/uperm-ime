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

    private companion object {
        const val NAME = "uperm-ime-shortcuts"
        const val KEY = "codePoints"
    }
}
