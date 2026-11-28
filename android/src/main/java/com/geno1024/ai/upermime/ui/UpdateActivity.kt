package com.geno1024.ai.upermime.ui

import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModelProvider
import com.geno1024.ai.upermime.R
import com.geno1024.ai.upermime.update.UpdateError
import com.geno1024.ai.upermime.update.UpdateState
import com.geno1024.ai.upermime.update.UpdateViewModel

/** A plain-View update page; the ViewModel owns checking, downloading and errors. */
class UpdateActivity : ComponentActivity() {
    private lateinit var viewModel: UpdateViewModel
    private lateinit var statusText: TextView
    private lateinit var detailText: TextView
    private lateinit var progress: ProgressBar
    private lateinit var checkButton: Button
    private lateinit var actionButton: Button
    private lateinit var dismissButton: Button
    private lateinit var mirrorEdit: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTitle(R.string.update_title)
        viewModel = ViewModelProvider(this)[UpdateViewModel::class.java]

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(24))
        }
        val scroll = ScrollView(this).apply { addView(root) }
        setContentView(scroll)
        scroll.applySystemBarInsets()

        statusText = TextView(this).apply {
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 0, 0, dp(8))
        }
        detailText = TextView(this).apply {
            textSize = 14f
            setPadding(0, dp(8), 0, dp(8))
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
        checkButton = Button(this).apply {
            text = getString(R.string.update_check_now)
            setOnClickListener { viewModel.check() }
        }
        actionButton = Button(this).apply { visibility = View.GONE }
        dismissButton = Button(this).apply {
            text = getString(R.string.update_dismiss)
            visibility = View.GONE
            setOnClickListener { viewModel.dismiss() }
        }
        mirrorEdit = EditText(this).apply {
            hint = getString(R.string.update_mirror_hint)
            setText(viewModel.mirrorPrefix)
            isSingleLine = true
        }
        val saveMirror = Button(this).apply {
            text = getString(R.string.update_mirror_save)
            setOnClickListener { viewModel.setMirrorPrefix(mirrorEdit.text.toString()) }
        }

        root.addView(statusText)
        root.addView(detailText)
        root.addView(progress)
        root.addView(checkButton)
        root.addView(actionButton)
        root.addView(dismissButton)
        root.addView(
            TextView(this).apply {
                text = getString(R.string.update_mirror_label)
                textSize = 13f
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(20), 0, dp(4))
            },
        )
        root.addView(mirrorEdit)
        root.addView(saveMirror)

        viewModel.state.observe(this) { render(it) }
    }

    override fun onResume() {
        super.onResume()
        // The ViewModel already checked in init; this is the 30-minute throttle.
        viewModel.recheckIfStale()
    }

    private fun render(state: UpdateState) {
        actionButton.visibility = View.GONE
        dismissButton.visibility = View.GONE
        progress.visibility = View.GONE
        detailText.text = ""
        checkButton.isEnabled = state !is UpdateState.Checking && state !is UpdateState.Downloading

        when (state) {
            UpdateState.Idle -> statusText.text = getString(R.string.update_idle)

            UpdateState.Checking -> statusText.text = getString(R.string.update_checking)

            is UpdateState.UpToDate -> statusText.text = getString(
                R.string.update_up_to_date,
                state.version?.base.orEmpty(),
            )

            is UpdateState.Available -> {
                statusText.text = getString(
                    if (state.dismissed) {
                        R.string.update_available_dismissed
                    } else {
                        R.string.update_available
                    },
                    state.release.version.base,
                )
                detailText.text = state.release.notes
                actionButton.apply {
                    text = getString(R.string.update_download)
                    visibility = View.VISIBLE
                    setOnClickListener { viewModel.download() }
                }
                if (!state.dismissed) dismissButton.visibility = View.VISIBLE
            }

            is UpdateState.Downloading -> {
                statusText.text = getString(R.string.update_downloading, state.percent)
                progress.apply {
                    progress = state.percent
                    visibility = View.VISIBLE
                }
            }

            is UpdateState.Ready -> {
                statusText.text = state.message ?: getString(R.string.update_ready)
                detailText.text = buildString {
                    append(state.release.version.base).append('\n').append(state.release.notes)
                    if (state.needsPermission) {
                        append('\n').append(getString(R.string.update_need_permission))
                    }
                }
                actionButton.apply {
                    text = getString(R.string.update_install)
                    visibility = View.VISIBLE
                    setOnClickListener { viewModel.install(this@UpdateActivity) }
                }
            }

            is UpdateState.Failed -> {
                statusText.text = errorText(state.error)
                actionButton.apply {
                    text = getString(R.string.update_retry)
                    visibility = View.VISIBLE
                    setOnClickListener {
                        viewModel.dismissError()
                        viewModel.check()
                    }
                }
            }
        }
    }

    private fun errorText(error: UpdateError): String = getString(
        when (error) {
            UpdateError.NETWORK -> R.string.update_error_network
            UpdateError.RATE_LIMIT -> R.string.update_error_rate_limit
            UpdateError.UNPUBLISHED -> R.string.update_error_unpublished
            UpdateError.UNREADABLE -> R.string.update_error_unreadable
            UpdateError.VERSION -> R.string.update_error_version
            UpdateError.DOWNLOAD -> R.string.update_error_download
            UpdateError.INSTALL -> R.string.update_error_install
        },
    )

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
