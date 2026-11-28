package com.geno1024.ai.upermime.update

import android.content.Context
import androidx.core.content.edit

/** Small persisted preferences: none of them is a source of version truth. */
class UpdateSettings(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    /** The chosen APK source first; presets always remain as fallbacks. */
    var mirrorPrefix: String
        get() = prefs.getString(KEY_MIRROR, "").orEmpty()
        set(value) = prefs.edit { putString(KEY_MIRROR, value.trim()) }

    /** Whole five-part stamp whose reminder the user dismissed. */
    var dismissedVersion: String?
        get() = prefs.getString(KEY_DISMISSED, null)
        set(value) = prefs.edit { putString(KEY_DISMISSED, value) }

    /** Written when a check starts, so a failing endpoint is not hammered. */
    var lastCheckAt: Long
        get() = prefs.getLong(KEY_LAST_CHECK, 0L)
        set(value) = prefs.edit { putLong(KEY_LAST_CHECK, value) }

    private companion object {
        const val NAME = "uperm-ime-updates"
        const val KEY_MIRROR = "mirror"
        const val KEY_DISMISSED = "dismissed"
        const val KEY_LAST_CHECK = "lastCheckAt"
    }
}
