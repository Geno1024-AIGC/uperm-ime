package com.geno1024.ai.upermime.ui

import android.content.Context
import android.content.res.Configuration
import com.geno1024.ai.upermime.R
import com.geno1024.ai.upermime.core.KeyboardTheme

/** Concrete ARGB values for one resolved keyboard palette. */
internal data class KeyboardPalette(
    val background: Int,
    val preview: Int,
    val character: Int,
    val error: Int,
    val info: Int,
    val keyText: Int,
    val keyBackground: Int,
    val keyPressed: Int,
    val keyStroke: Int,
)

/** Resolves the shared theme choice against this device's night mode. */
internal object KeyboardColors {
    fun resolve(context: Context, theme: KeyboardTheme): KeyboardPalette {
        val resolved = if (theme == KeyboardTheme.SYSTEM) {
            val night = context.resources.configuration.uiMode and
                Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
            if (night) KeyboardTheme.DARK else KeyboardTheme.LIGHT
        } else {
            theme
        }
        return if (resolved == KeyboardTheme.DARK) dark(context) else light(context)
    }

    private fun dark(context: Context) = KeyboardPalette(
        background = context.getColor(R.color.ime_background),
        preview = context.getColor(R.color.ime_preview),
        character = context.getColor(R.color.ime_character),
        error = context.getColor(R.color.ime_error),
        info = context.getColor(R.color.ime_info),
        keyText = context.getColor(R.color.ime_key_text),
        keyBackground = context.getColor(R.color.ime_key_bg),
        keyPressed = context.getColor(R.color.ime_key_pressed),
        keyStroke = context.getColor(R.color.ime_key_stroke),
    )

    private fun light(context: Context) = KeyboardPalette(
        background = context.getColor(R.color.ime_background_light),
        preview = context.getColor(R.color.ime_preview_light),
        character = context.getColor(R.color.ime_character_light),
        error = context.getColor(R.color.ime_error_light),
        info = context.getColor(R.color.ime_info_light),
        keyText = context.getColor(R.color.ime_key_text_light),
        keyBackground = context.getColor(R.color.ime_key_bg_light),
        keyPressed = context.getColor(R.color.ime_key_pressed_light),
        keyStroke = context.getColor(R.color.ime_key_stroke_light),
    )
}
