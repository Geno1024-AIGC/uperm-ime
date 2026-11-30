package com.geno1024.ai.upermime.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.geno1024.ai.upermime.R

/** No launcher activity is needed to type, but one makes enabling the IME easy. */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTitle(R.string.app_name)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(32), dp(24), dp(24))
        }
        root.addView(
            TextView(this).apply {
                text = getString(R.string.setup_title)
                textSize = 22f
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, dp(16))
            },
        )
        root.addView(textBlock(getString(R.string.setup_intro)))
        root.addView(textBlock(getString(R.string.setup_steps)))
        root.addView(
            Button(this).apply {
                text = getString(R.string.setup_open_settings)
                setOnClickListener { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }
            },
        )
        root.addView(
            Button(this).apply {
                text = getString(R.string.setup_pick)
                setOnClickListener {
                    (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                        .showInputMethodPicker()
                }
            },
        )
        root.addView(
            Button(this).apply {
                text = getString(R.string.update_open)
                setOnClickListener { startActivity(Intent(this@MainActivity, UpdateActivity::class.java)) }
            },
        )
        root.addView(
            Button(this).apply {
                text = getString(R.string.unihan_open)
                setOnClickListener { startActivity(Intent(this@MainActivity, UnihanActivity::class.java)) }
            },
        )
        root.addView(
            Button(this).apply {
                text = getString(R.string.search_open)
                setOnClickListener { startActivity(Intent(this@MainActivity, UnihanSearchActivity::class.java)) }
            },
        )
        root.addView(
            Button(this).apply {
                text = getString(R.string.name_search_open)
                setOnClickListener { startActivity(Intent(this@MainActivity, NameSearchActivity::class.java)) }
            },
        )
        root.addView(
            Button(this).apply {
                text = getString(R.string.info_open)
                setOnClickListener { startActivity(Intent(this@MainActivity, CharacterInfoActivity::class.java)) }
            },
        )
        root.addView(
            Button(this).apply {
                text = getString(R.string.backup_open)
                setOnClickListener { startActivity(Intent(this@MainActivity, FavoritesBackupActivity::class.java)) }
            },
        )
        root.addView(
            Button(this).apply {
                text = getString(R.string.wheel_settings_open)
                setOnClickListener { startActivity(Intent(this@MainActivity, WheelSettingsActivity::class.java)) }
            },
        )
        root.addView(
            Button(this).apply {
                text = getString(R.string.appearance_settings_open)
                setOnClickListener {
                    startActivity(Intent(this@MainActivity, AppearanceSettingsActivity::class.java))
                }
            },
        )
        setContentView(root)
        root.applySystemBarInsets()
    }

    private fun textBlock(text: String) = TextView(this).apply {
        this.text = text
        textSize = 15f
        setPadding(0, 0, 0, dp(20))
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
