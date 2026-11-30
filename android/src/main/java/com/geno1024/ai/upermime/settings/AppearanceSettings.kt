package com.geno1024.ai.upermime.settings

import android.content.Context
import androidx.core.content.edit
import com.geno1024.ai.upermime.core.KeyboardAppearance

/** Persists the shared [KeyboardAppearance]; no separate source of truth. */
class AppearanceSettings(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun load(): KeyboardAppearance = KeyboardAppearance.parse(prefs.getString(KEY, null))

    fun save(appearance: KeyboardAppearance) {
        prefs.edit { putString(KEY, appearance.normalized().serialize()) }
    }

    private companion object {
        const val NAME = "uperm-ime-appearance"
        const val KEY = "appearance"
    }
}
