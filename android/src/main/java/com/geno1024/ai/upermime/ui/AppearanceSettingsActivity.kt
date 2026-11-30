package com.geno1024.ai.upermime.ui

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.ComponentActivity
import com.geno1024.ai.upermime.R
import com.geno1024.ai.upermime.core.KeyboardAppearance
import com.geno1024.ai.upermime.core.KeyboardTheme
import com.geno1024.ai.upermime.settings.AppearanceSettings
import kotlin.math.roundToInt

/** Plain-View editor for the shared keyboard [KeyboardAppearance]. */
class AppearanceSettingsActivity : ComponentActivity() {
    private val settings by lazy { AppearanceSettings(this) }
    private var appearance: KeyboardAppearance = KeyboardAppearance()

    private lateinit var scaleValue: TextView
    private lateinit var scaleBar: SeekBar
    private lateinit var themeSpinner: Spinner

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTitle(R.string.appearance_settings_title)
        appearance = settings.load()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(24))
        }
        setContentView(root)
        root.applySystemBarInsets()

        root.addView(
            TextView(this).apply {
                text = getString(R.string.appearance_settings_hint)
                textSize = 14f
                setPadding(0, 0, 0, dp(12))
            },
        )
        root.addView(
            TextView(this).apply {
                text = getString(R.string.appearance_theme_label)
                textSize = 15f
            },
        )
        themeSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@AppearanceSettingsActivity,
                android.R.layout.simple_spinner_item,
                listOf(
                    getString(R.string.appearance_theme_dark),
                    getString(R.string.appearance_theme_light),
                    getString(R.string.appearance_theme_system),
                ),
            ).apply { setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                    val theme = KeyboardTheme.entries.getOrNull(position) ?: KeyboardTheme.DARK
                    if (theme == appearance.theme) return
                    appearance = appearance.copy(theme = theme)
                    save()
                }

                override fun onNothingSelected(parent: AdapterView<*>) = Unit
            }
        }
        root.addView(themeSpinner)

        scaleValue = TextView(this).apply {
            textSize = 15f
            setPadding(0, dp(12), 0, 0)
        }
        scaleBar = SeekBar(this).apply {
            max = ((KeyboardAppearance.MAX_TEXT_SCALE - KeyboardAppearance.MIN_TEXT_SCALE) * 100).toInt()
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    appearance = appearance.copy(
                        textScale = KeyboardAppearance.MIN_TEXT_SCALE + progress / 100f,
                    )
                    save()
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }
        root.addView(scaleValue)
        root.addView(scaleBar)
        root.addView(
            Button(this).apply {
                text = getString(R.string.appearance_reset)
                setOnClickListener {
                    appearance = KeyboardAppearance()
                    save()
                }
            },
        )

        populate()
    }

    private fun save() {
        appearance = appearance.normalized()
        settings.save(appearance)
        populate()
    }

    private fun populate() {
        themeSpinner.setSelection(appearance.theme.ordinal)
        scaleBar.progress =
            ((appearance.textScale - KeyboardAppearance.MIN_TEXT_SCALE) * 100).toInt()
        scaleValue.text = getString(
            R.string.appearance_scale_value,
            (appearance.textScale * 100).roundToInt(),
        )
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
