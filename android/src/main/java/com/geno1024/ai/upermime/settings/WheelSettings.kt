package com.geno1024.ai.upermime.settings

import android.content.Context
import androidx.core.content.edit
import com.geno1024.ai.upermime.core.WheelFeel

/** Persists the shared [WheelFeel] definition; no separate source of truth. */
class WheelSettings(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun load(): WheelFeel = WheelFeel.parse(prefs.getString(KEY, null))

    fun save(feel: WheelFeel) {
        prefs.edit { putString(KEY, feel.normalized().serialize()) }
    }

    private companion object {
        const val NAME = "uperm-ime-wheel"
        const val KEY = "feel"
    }
}
