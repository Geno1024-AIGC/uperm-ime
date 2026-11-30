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

    /** The release stream; canary is the default for existing installations. */
    var channel: UpdateChannel
        get() = UpdateChannel.parse(prefs.getString(KEY_CHANNEL, null))
        set(value) = prefs.edit { putString(KEY_CHANNEL, value.name) }

    /** Dismissals are per channel: ignoring a canary must not hide a stable build. */
    fun isDismissed(channel: UpdateChannel, base: String): Boolean =
        prefs.getString(dismissedKey(channel), null) == base

    fun setDismissed(channel: UpdateChannel, base: String) {
        prefs.edit { putString(dismissedKey(channel), base) }
    }

    /** Written when a check starts, so a failing endpoint is not hammered. */
    var lastCheckAt: Long
        get() = prefs.getLong(KEY_LAST_CHECK, 0L)
        set(value) = prefs.edit { putLong(KEY_LAST_CHECK, value) }

    // The old unqualified key is still the canary's dismissal, so upgrading
    // does not start reminding about a version the user already ignored.
    private fun dismissedKey(channel: UpdateChannel): String =
        if (channel == UpdateChannel.CANARY) KEY_DISMISSED else "$KEY_DISMISSED.stable"

    private companion object {
        const val NAME = "uperm-ime-updates"
        const val KEY_MIRROR = "mirror"
        const val KEY_CHANNEL = "channel"
        const val KEY_DISMISSED = "dismissed"
        const val KEY_LAST_CHECK = "lastCheckAt"
    }
}
