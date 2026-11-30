package com.geno1024.ai.upermime.ui

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModelProvider
import com.geno1024.ai.upermime.R
import com.geno1024.ai.upermime.core.IrgSources
import com.geno1024.ai.upermime.core.UnihanHit
import com.geno1024.ai.upermime.core.UnihanIndex
import com.geno1024.ai.upermime.core.UnihanSort
import com.geno1024.ai.upermime.unihan.UnihanSearchState
import com.geno1024.ai.upermime.unihan.UnihanSearchViewModel

/** Plain-View search over every field of the optional local Unihan index. */
class UnihanSearchActivity : ComponentActivity() {
    private lateinit var viewModel: UnihanSearchViewModel
    private lateinit var root: LinearLayout
    private var readyIndex: UnihanIndex? = null
    private var queryEdit: EditText? = null
    private var fieldSpinner: Spinner? = null
    private var sourceSpinner: Spinner? = null
    private var sortSpinner: Spinner? = null
    private var countText: TextView? = null
    private var resultAdapter: ResultAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTitle(R.string.search_title)
        viewModel = ViewModelProvider(this)[UnihanSearchViewModel::class.java]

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

    private fun render(state: UnihanSearchState) {
        when (state) {
            UnihanSearchState.Loading -> {
                resetReadyViews()
                root.removeAllViews()
                root.addView(
                    TextView(this).apply {
                        text = getString(R.string.unihan_loading)
                        textSize = 16f
                    },
                )
            }

            UnihanSearchState.NoData -> {
                resetReadyViews()
                root.removeAllViews()
                root.addView(
                    TextView(this).apply {
                        text = getString(R.string.search_no_data)
                        textSize = 16f
                        setPadding(0, 0, 0, dp(16))
                    },
                )
                root.addView(
                    Button(this).apply {
                        text = getString(R.string.search_go_download)
                        setOnClickListener { startActivity(Intent(this@UnihanSearchActivity, UnihanActivity::class.java)) }
                    },
                )
            }

            is UnihanSearchState.Ready -> {
                if (readyIndex !== state.index) buildReadyViews(state.index)
                resultAdapter?.submit(state.results)
                countText?.text = getString(R.string.search_count, state.results.size)
            }
        }
    }

    private fun resetReadyViews() {
        readyIndex = null
        queryEdit = null
        fieldSpinner = null
        sourceSpinner = null
        sortSpinner = null
        countText = null
        resultAdapter = null
    }

    private fun buildReadyViews(index: UnihanIndex) {
        readyIndex = index
        root.removeAllViews()

        fieldSpinner = Spinner(this).apply {
            val labels = listOf(getString(R.string.search_field_all)) + index.fields
            adapter = ArrayAdapter(
                this@UnihanSearchActivity,
                android.R.layout.simple_spinner_item,
                labels,
            ).apply { setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) = doSearch()
                override fun onNothingSelected(parent: AdapterView<*>) = Unit
            }
        }
        sourceSpinner = spinner(
            listOf(getString(R.string.search_source_all)) + IrgSources.groups().map { it.second },
        )
        sortSpinner = spinner(
            listOf(
                getString(R.string.search_sort_code_point),
                getString(R.string.search_sort_field),
                getString(R.string.search_sort_value),
            ),
        )
        queryEdit = EditText(this).apply {
            hint = getString(R.string.search_hint)
            isSingleLine = true
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: Editable?) = doSearch()
            })
        }
        countText = TextView(this).apply {
            text = getString(R.string.search_count, 0)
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
            Toast.makeText(this, getString(R.string.search_selected), Toast.LENGTH_SHORT).show()
            finish()
        }

        root.addView(fieldSpinner)
        root.addView(sourceSpinner)
        root.addView(sortSpinner)
        root.addView(queryEdit)
        root.addView(countText)
        root.addView(list)
    }

    private fun spinner(labels: List<String>): Spinner = Spinner(this).apply {
        adapter = ArrayAdapter(
            this@UnihanSearchActivity,
            android.R.layout.simple_spinner_item,
            labels,
        ).apply { setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
        onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) =
                doSearch()

            override fun onNothingSelected(parent: AdapterView<*>) = Unit
        }
    }

    private fun doSearch() {
        val position = fieldSpinner?.selectedItemPosition ?: 0
        val field = if (position <= 0) null else readyIndex?.fields?.getOrNull(position - 1)
        val groups = IrgSources.groups()
        val sourcePosition = sourceSpinner?.selectedItemPosition ?: 0
        val source = groups.getOrNull(sourcePosition - 1)?.first
        val sort = UnihanSort.entries.getOrNull(sortSpinner?.selectedItemPosition ?: 0)
            ?: UnihanSort.CODE_POINT
        viewModel.search(queryEdit?.text?.toString().orEmpty(), field, source, sort)
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private class ResultAdapter : BaseAdapter() {
        private var items: List<UnihanHit> = emptyList()

        fun submit(value: List<UnihanHit>) {
            items = value
            notifyDataSetChanged()
        }

        override fun getCount(): Int = items.size

        override fun getItem(position: Int): UnihanHit = items[position]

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
            val hex = hit.codePoint.toString(16).uppercase().padStart(4, '0')
            view.text = parent.context.getString(
                R.string.search_hit,
                String(Character.toChars(hit.codePoint)),
                hex,
                hit.field,
                hit.value,
            )
            return view
        }
    }
}
