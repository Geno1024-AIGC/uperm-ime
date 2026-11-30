package com.geno1024.ai.upermime.ui

import android.os.Bundle
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.activity.ComponentActivity
import com.geno1024.ai.upermime.R
import com.geno1024.ai.upermime.core.WheelFeel
import com.geno1024.ai.upermime.settings.WheelSettings

/** Plain-View editor for the wheel's shared [WheelFeel] settings. */
class WheelSettingsActivity : ComponentActivity() {
    private val settings by lazy { WheelSettings(this) }
    private var feel: WheelFeel = WheelFeel()

    private lateinit var sensitivityValue: TextView
    private lateinit var frictionValue: TextView
    private lateinit var snapValue: TextView
    private lateinit var sensitivityBar: SeekBar
    private lateinit var frictionBar: SeekBar
    private lateinit var snapBar: SeekBar
    private lateinit var reverseBox: CheckBox
    private lateinit var hapticsBox: CheckBox

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTitle(R.string.wheel_settings_title)
        feel = settings.load()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(24))
        }
        setContentView(root)
        root.applySystemBarInsets()

        root.addView(
            TextView(this).apply {
                text = getString(R.string.wheel_settings_hint)
                textSize = 14f
                setPadding(0, 0, 0, dp(12))
            },
        )

        sensitivityValue = TextView(this).apply { textSize = 15f }
        sensitivityBar = bar(
            min = (WheelFeel.MIN_SENSITIVITY * 100).toInt(),
            max = (WheelFeel.MAX_SENSITIVITY * 100).toInt(),
        ) { feel = feel.copy(sensitivity = it / 100f) }
        root.addView(sensitivityValue)
        root.addView(sensitivityBar)

        frictionValue = TextView(this).apply {
            textSize = 15f
            setPadding(0, dp(10), 0, 0)
        }
        frictionBar = bar(
            min = (WheelFeel.MIN_FRICTION * 10).toInt(),
            max = (WheelFeel.MAX_FRICTION * 10).toInt(),
        ) { feel = feel.copy(friction = it / 10f) }
        root.addView(frictionValue)
        root.addView(frictionBar)

        snapValue = TextView(this).apply {
            textSize = 15f
            setPadding(0, dp(10), 0, 0)
        }
        snapBar = bar(
            min = WheelFeel.MIN_SNAP_MS.toInt(),
            max = WheelFeel.MAX_SNAP_MS.toInt(),
        ) { feel = feel.copy(snapDurationMs = it.toLong()) }
        root.addView(snapValue)
        root.addView(snapBar)

        reverseBox = CheckBox(this).apply {
            text = getString(R.string.wheel_settings_reverse)
            setOnCheckedChangeListener { _, checked -> feel = feel.copy(reverse = checked) }
        }
        hapticsBox = CheckBox(this).apply {
            text = getString(R.string.wheel_settings_haptics)
            setOnCheckedChangeListener { _, checked -> feel = feel.copy(haptics = checked) }
        }
        root.addView(reverseBox)
        root.addView(hapticsBox)
        root.addView(
            Button(this).apply {
                text = getString(R.string.wheel_settings_reset)
                setOnClickListener {
                    feel = WheelFeel()
                    settings.save(feel)
                    populate()
                }
            },
        )

        populate()
    }

    private fun bar(min: Int, max: Int, onChange: (Int) -> Unit): SeekBar {
        val range = max - min
        return SeekBar(this).apply {
            this.max = range
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    onChange(min + progress)
                    saveAndPopulate()
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }
    }

    private fun saveAndPopulate() {
        settings.save(feel)
        populate()
    }

    private fun populate() {
        feel = feel.normalized()
        sensitivityBar.progress = (feel.sensitivity * 100).toInt() -
            (WheelFeel.MIN_SENSITIVITY * 100).toInt()
        frictionBar.progress = (feel.friction * 10).toInt() -
            (WheelFeel.MIN_FRICTION * 10).toInt()
        snapBar.progress = feel.snapDurationMs.toInt() - WheelFeel.MIN_SNAP_MS.toInt()
        reverseBox.isChecked = feel.reverse
        hapticsBox.isChecked = feel.haptics
        sensitivityValue.text = getString(R.string.wheel_sensitivity_value, feel.sensitivity)
        frictionValue.text = getString(R.string.wheel_friction_value, feel.friction)
        snapValue.text = getString(R.string.wheel_snap_value, feel.snapDurationMs)
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
