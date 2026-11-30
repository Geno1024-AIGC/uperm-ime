package com.geno1024.ai.upermime.ui

import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.geno1024.ai.upermime.R
import com.geno1024.ai.upermime.shortcuts.CodePointPreferences

/** Exports and merges favourites through the system file picker (SAF). */
class FavoritesBackupActivity : ComponentActivity() {
    private val preferences by lazy { CodePointPreferences(this) }
    private lateinit var status: TextView

    private val exportLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri == null) return@registerForActivityResult
            try {
                contentResolver.openOutputStream(uri)?.use { output ->
                    output.write(preferences.load().exportFavorites().toByteArray(Charsets.UTF_8))
                } ?: throw IllegalStateException("No writable stream")
                toast(R.string.backup_exported)
            } catch (_: Exception) {
                toast(R.string.backup_error_write)
            }
        }

    private val importLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@registerForActivityResult
            try {
                val json = read(uri)
                val shortcuts = preferences.load()
                val added = shortcuts.importFavorites(json)
                preferences.save(shortcuts)
                renderStatus()
                toast(getString(R.string.backup_imported, added))
            } catch (_: Exception) {
                toast(R.string.backup_error_read)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTitle(R.string.backup_title)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(24))
        }
        setContentView(root)
        root.applySystemBarInsets()

        status = TextView(this).apply { textSize = 15f }
        root.addView(
            TextView(this).apply {
                text = getString(R.string.backup_intro)
                textSize = 14f
                setPadding(0, 0, 0, dp(12))
            },
        )
        root.addView(status)
        root.addView(
            Button(this).apply {
                text = getString(R.string.backup_export)
                setOnClickListener { exportLauncher.launch("uperm-favorites.json") }
            },
        )
        root.addView(
            Button(this).apply {
                text = getString(R.string.backup_import)
                setOnClickListener { importLauncher.launch(arrayOf("application/json", "*/*")) }
            },
        )
        renderStatus()
    }

    private fun renderStatus() {
        val shortcuts = preferences.load()
        status.text = getString(R.string.backup_status, shortcuts.favorites().size)
    }

    private fun read(uri: Uri): String =
        contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            ?: throw IllegalStateException("No readable stream")

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    private fun toast(resId: Int) = toast(getString(resId))

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
