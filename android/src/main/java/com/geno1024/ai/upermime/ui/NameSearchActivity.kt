package com.geno1024.ai.upermime.ui

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModelProvider
import com.geno1024.ai.upermime.R
import com.geno1024.ai.upermime.core.NameIndex
import com.geno1024.ai.upermime.core.UnicodeNameHit
import com.geno1024.ai.upermime.names.NameIndexRepository
import com.geno1024.ai.upermime.names.NameIndexViewModel
import com.geno1024.ai.upermime.names.NameSearchState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Plain-View page for the optional name index and the searches over it. */
class NameSearchActivity : ComponentActivity() {
    private lateinit var viewModel: NameIndexViewModel
    private lateinit var root: LinearLayout
    private var readyIndex: NameIndex? = null
    private var queryEdit: EditText? = null
    private var countText: TextView? = null
    private var resultAdapter: ResultAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTitle(R.string.name_search_title)
        viewModel = ViewModelProvider(this)[NameIndexViewModel::class.java]

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            setPadding(dp(16), dp(12), dp(16), dp(16))
        }
        setContentView(root)
        root.applySystemBarInsets()

        viewModel.state.observe(this) { render(it) }
    }

    private fun render(state: NameSearchState) {
        if (state is NameSearchState.Ready) {
            if (readyIndex !== state.index) {
                resetReadyViews()
                root.removeAllViews()
                addIntro()
                buildReadyViews(state)
            }
            resultAdapter?.submit(state.results)
            countText?.text = getString(R.string.name_search_count, state.results.size)
            return
        }

        resetReadyViews()
        root.removeAllViews()
        addIntro()
        when (state) {
            NameSearchState.Loading -> root.addView(message(R.string.name_search_loading))

            NameSearchState.NotInstalled -> {
                root.addView(message(R.string.name_search_not_installed))
                root.addView(message(R.string.name_search_not_installed_detail))
                root.addView(
                    Button(this).apply {
                        text = getString(R.string.name_download)
                        setOnClickListener { viewModel.download() }
                    },
                )
            }

            is NameSearchState.Downloading -> {
                root.addView(message(getString(R.string.name_downloading, state.percent)))
                root.addView(
                    ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                        max = 100
                        progress = state.percent
                        layoutParams = LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                        )
                    },
                )
            }

            is NameSearchState.Failed -> {
                val label = when (state.error) {
                    NameIndexRepository.Error.NETWORK -> R.string.name_error_network
                    NameIndexRepository.Error.CHECKSUM -> R.string.name_error_checksum
                    NameIndexRepository.Error.READ -> R.string.name_error_read
                }
                root.addView(message(label))
                root.addView(message(R.string.name_error_detail))
                root.addView(
                    Button(this).apply {
                        text = getString(R.string.name_retry)
                        setOnClickListener { viewModel.download() }
                    },
                )
            }

            is NameSearchState.Ready -> Unit
        }
    }

    private fun addIntro() {
        root.addView(
            TextView(this).apply {
                text = getString(R.string.name_search_intro)
                textSize = 14f
                setPadding(0, 0, 0, dp(12))
            },
        )
    }

    private fun resetReadyViews() {
        readyIndex = null
        queryEdit = null
        countText = null
        resultAdapter = null
    }

    private fun buildReadyViews(state: NameSearchState.Ready) {
        readyIndex = state.index
        root.addView(message(getString(R.string.name_installed)))
        root.addView(message(statusDetail(state.status)))
        root.addView(
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(
                    Button(this@NameSearchActivity).apply {
                        text = getString(R.string.name_redownload)
                        setOnClickListener { viewModel.download() }
                    },
                )
                addView(
                    Button(this@NameSearchActivity).apply {
                        text = getString(R.string.name_delete)
                        setOnClickListener { viewModel.delete() }
                    },
                )
            },
        )

        queryEdit = EditText(this).apply {
            hint = getString(R.string.name_search_hint)
            isSingleLine = true
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: Editable?) = viewModel.search(text.toString())
            })
        }
        countText = TextView(this).apply {
            textSize = 13f
            setPadding(0, dp(8), 0, dp(4))
        }
        val list = ListView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f,
            )
            dividerHeight = 0
        }
        resultAdapter = ResultAdapter().also { list.adapter = it }
        list.onItemClickListener = AdapterView.OnItemClickListener { _, _, _, id ->
            viewModel.select(id.toInt())
            Toast.makeText(this, getString(R.string.name_search_selected), Toast.LENGTH_SHORT).show()
            finish()
        }

        root.addView(queryEdit)
        root.addView(countText)
        root.addView(list)
    }

    private fun statusDetail(status: NameIndexRepository.Status): String = buildString {
        append(
            getString(
                R.string.name_installed_detail,
                status.version,
                status.entries,
                status.bytes / 1024,
                status.sourceBytes,
            ),
        )
        append('\n').append(getString(R.string.name_status_checksum, status.sourceSha256))
        append('\n').append(
            getString(
                R.string.name_status_downloaded,
                SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                    .format(Date(status.downloadedAt)),
            ),
        )
    }

    private fun message(text: CharSequence): TextView = TextView(this).apply {
        this.text = text
        textSize = 15f
        setPadding(0, 0, 0, dp(12))
    }

    private fun message(resId: Int): TextView = message(getString(resId))

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private class ResultAdapter : BaseAdapter() {
        private var items: List<UnicodeNameHit> = emptyList()

        fun submit(value: List<UnicodeNameHit>) {
            items = value
            notifyDataSetChanged()
        }

        override fun getCount(): Int = items.size

        override fun getItem(position: Int): UnicodeNameHit = items[position]

        override fun getItemId(position: Int): Long = items[position].codePoint.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val density = parent.context.resources.displayMetrics.density
            fun dp(value: Int) = (value * density).toInt()
            val view = (convertView as? TextView) ?: TextView(parent.context).apply {
                textSize = 15f
                setTextColor(context.getColor(R.color.search_result_text))
                setPadding(dp(12), dp(10), dp(12), dp(10))
                minimumHeight = dp(56)
            }
            val hit = getItem(position)
            val hex = hit.codePoint.toString(16).uppercase(Locale.ROOT).padStart(4, '0')
            view.text = parent.context.getString(
                R.string.name_search_hit,
                String(Character.toChars(hit.codePoint)),
                hex,
                hit.name,
            )
            return view
        }
    }
}
