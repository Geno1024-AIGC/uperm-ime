package com.geno1024.ai.upermime.ui

import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModelProvider
import com.geno1024.ai.upermime.R
import com.geno1024.ai.upermime.unihan.UnihanRepository
import com.geno1024.ai.upermime.unihan.UnihanState
import com.geno1024.ai.upermime.unihan.UnihanViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Plain-View settings page for the optional, manually downloaded Unihan data. */
class UnihanActivity : ComponentActivity() {
    private lateinit var viewModel: UnihanViewModel
    private lateinit var statusText: TextView
    private lateinit var detailText: TextView
    private lateinit var progress: ProgressBar
    private lateinit var downloadButton: Button
    private lateinit var deleteButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTitle(R.string.unihan_title)
        viewModel = ViewModelProvider(this)[UnihanViewModel::class.java]

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(24))
        }
        val scroll = ScrollView(this).apply { addView(root) }
        setContentView(scroll)
        scroll.applySystemBarInsets()

        root.addView(
            TextView(this).apply {
                text = getString(R.string.unihan_title)
                textSize = 20f
                setTypeface(null, Typeface.BOLD)
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, dp(12))
            },
        )
        root.addView(
            TextView(this).apply {
                text = getString(R.string.unihan_intro)
                textSize = 14f
                setPadding(0, 0, 0, dp(16))
            },
        )

        statusText = TextView(this).apply {
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 0, 0, dp(8))
        }
        detailText = TextView(this).apply {
            textSize = 14f
            setPadding(0, dp(4), 0, dp(12))
        }
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            isIndeterminate = false
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
        }
        downloadButton = Button(this)
        deleteButton = Button(this).apply { text = getString(R.string.unihan_delete) }

        root.addView(statusText)
        root.addView(detailText)
        root.addView(progress)
        root.addView(downloadButton)
        root.addView(deleteButton)

        viewModel.state.observe(this) { render(it) }
    }

    private fun render(state: UnihanState) {
        progress.visibility = View.GONE
        detailText.text = ""
        val busy = state is UnihanState.Loading || state is UnihanState.Downloading
        downloadButton.isEnabled = !busy
        deleteButton.isEnabled = !busy && state is UnihanState.Installed

        when (state) {
            UnihanState.Loading -> statusText.text = getString(R.string.unihan_loading)

            UnihanState.NotInstalled -> {
                statusText.text = getString(R.string.unihan_not_installed)
                detailText.text = getString(R.string.unihan_not_installed_detail)
                downloadButton.text = getString(R.string.unihan_download)
                downloadButton.setOnClickListener { viewModel.download() }
            }

            is UnihanState.Installed -> {
                val status = state.status
                statusText.text = getString(R.string.unihan_installed)
                detailText.text = buildString {
                    append(
                        getString(
                            R.string.unihan_installed_detail,
                            status.version,
                            status.entries,
                            status.fields,
                            status.bytes / 1024,
                        ),
                    )
                    append('\n').append(
                        getString(R.string.unihan_status_format, status.indexFormat),
                    )
                    append('\n').append(
                        getString(R.string.unihan_status_source, status.sourceBytes),
                    )
                    append('\n').append(
                        getString(R.string.unihan_status_checksum, status.sourceSha256),
                    )
                    append('\n').append(
                        getString(
                            R.string.unihan_status_downloaded,
                            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                                .format(Date(status.downloadedAt)),
                        ),
                    )
                }
                downloadButton.text = getString(R.string.unihan_redownload)
                downloadButton.setOnClickListener { viewModel.download() }
                deleteButton.setOnClickListener { viewModel.delete() }
            }

            is UnihanState.Downloading -> {
                statusText.text = getString(R.string.unihan_downloading, state.percent)
                progress.apply {
                    progress = state.percent
                    visibility = View.VISIBLE
                }
            }

            is UnihanState.Failed -> {
                statusText.text = getString(
                    when (state.error) {
                        UnihanRepository.Error.NETWORK -> R.string.unihan_error_network
                        UnihanRepository.Error.CHECKSUM -> R.string.unihan_error_checksum
                        UnihanRepository.Error.READ -> R.string.unihan_error_read
                    },
                )
                detailText.text = getString(R.string.unihan_error_detail)
                downloadButton.text = getString(R.string.unihan_retry)
                downloadButton.setOnClickListener { viewModel.download() }
            }
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
