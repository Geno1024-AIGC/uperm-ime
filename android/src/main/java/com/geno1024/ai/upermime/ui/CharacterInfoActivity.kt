package com.geno1024.ai.upermime.ui

import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.os.Bundle
import android.text.Editable
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.TextWatcher
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.text.style.LineBackgroundSpan
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.geno1024.ai.upermime.R
import com.geno1024.ai.upermime.character.CharacterInfoState
import com.geno1024.ai.upermime.character.CharacterInfoViewModel
import com.geno1024.ai.upermime.core.CodePointLinks
import com.geno1024.ai.upermime.core.CodePointRef
import com.geno1024.ai.upermime.core.IrgSources
import com.geno1024.ai.upermime.core.UnicodeDetails
import com.geno1024.ai.upermime.core.UnicodeEncoding
import com.geno1024.ai.upermime.core.UnicodeEncodingFormat
import com.geno1024.ai.upermime.core.UnicodeEncodings
import com.geno1024.ai.upermime.core.UnicodeParseError
import com.geno1024.ai.upermime.core.UnihanFieldValue
import com.geno1024.ai.upermime.core.UnihanFields
import com.geno1024.ai.upermime.core.UnihanVariants
import com.geno1024.ai.upermime.core.VariantLink
import com.geno1024.ai.upermime.shortcuts.CodePointPreferences
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Direct character/code-point lookup with every Unihan field shown. */
class CharacterInfoActivity : ComponentActivity() {
    companion object {
        const val EXTRA_CODE_POINT = "codePoint"
        private const val LOOKUP_DELAY_MS = 120L
    }

    private lateinit var viewModel: CharacterInfoViewModel
    private lateinit var scroll: ScrollView
    private lateinit var input: EditText
    private lateinit var previousButton: Button
    private lateinit var nextButton: Button
    private lateinit var message: TextView
    private lateinit var header: TextView
    private lateinit var unicodeLines: TextView
    private lateinit var detailsTitle: TextView
    private lateinit var details: LinearLayout
    private lateinit var variantsTitle: TextView
    private lateinit var variants: LinearLayout
    private lateinit var fieldFilter: EditText
    private lateinit var fieldsTitle: TextView
    private lateinit var fields: LinearLayout
    private lateinit var copyChar: Button
    private lateinit var copyCodePoint: Button
    private lateinit var copyReport: Button
    private lateinit var copyEncodings: Button
    private lateinit var favorite: Button
    private lateinit var handoff: Button

    private var lookupJob: Job? = null
    private var currentCodePoint: Int? = null
    private var currentCharacter: String? = null
    private var currentHex: String? = null
    private var currentState: CharacterInfoState.Ready? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTitle(R.string.info_title)
        viewModel = ViewModelProvider(this)[CharacterInfoViewModel::class.java]

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(24))
        }
        scroll = ScrollView(this).apply { addView(root) }
        setContentView(scroll)
        scroll.applySystemBarInsets()

        input = EditText(this).apply {
            hint = getString(R.string.info_hint)
            isSingleLine = true
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: Editable?) {
                    val text = s?.toString().orEmpty()
                    lookupJob?.cancel()
                    lookupJob = lifecycleScope.launch {
                        delay(LOOKUP_DELAY_MS)
                        viewModel.lookup(text)
                    }
                }
            })
        }
        previousButton = actionButton(R.string.info_previous_code_point) {
            viewModel.previous()?.let(::showInput)
        }
        nextButton = actionButton(R.string.info_next_code_point) {
            viewModel.next()?.let(::showInput)
        }
        message = TextView(this).apply {
            textSize = 14f
            setPadding(0, dp(8), 0, dp(4))
        }
        header = TextView(this).apply {
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(context.getColor(R.color.search_result_text))
            setPadding(0, dp(8), 0, dp(4))
        }
        unicodeLines = TextView(this).apply {
            textSize = 14f
            setTextColor(context.getColor(R.color.search_result_text))
            setPadding(0, 0, 0, dp(12))
        }
        detailsTitle = TextView(this).apply {
            text = getString(R.string.info_details_title)
            textSize = 16f
            setTextColor(context.getColor(R.color.search_result_text))
            setPadding(0, dp(4), 0, dp(4))
        }
        details = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        variantsTitle = TextView(this).apply {
            text = getString(R.string.info_variants_title)
            textSize = 16f
            setTextColor(context.getColor(R.color.search_result_text))
            setPadding(0, dp(4), 0, dp(4))
        }
        variants = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fieldFilter = EditText(this).apply {
            hint = getString(R.string.info_field_filter_hint)
            isSingleLine = true
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: Editable?) {
                    currentState?.let(::renderFields)
                }
            })
        }
        fieldsTitle = TextView(this).apply {
            textSize = 16f
            setTextColor(context.getColor(R.color.search_result_text))
            setPadding(0, dp(4), 0, dp(4))
        }
        fields = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        copyChar = actionButton(R.string.info_copy_char) { currentCharacter?.let(::copy) }
        copyCodePoint = actionButton(R.string.info_copy_code_point) { currentHex?.let(::copy) }
        copyReport = actionButton(R.string.info_copy_report) { copyCharacterReport() }
        copyEncodings = actionButton(R.string.info_copy_encodings) { showEncodings() }
        favorite = actionButton(R.string.info_favorite) { toggleFavorite() }
        handoff = actionButton(R.string.info_handoff) {
            val codePoint = currentCodePoint ?: return@actionButton
            CodePointPreferences(this).pendingCodePoint = codePoint
            toast(R.string.info_handoff_done)
        }

        root.addView(input)
        root.addView(
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(
                    previousButton.apply {
                        layoutParams = LinearLayout.LayoutParams(
                            0,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            1f,
                        )
                    },
                )
                addView(
                    nextButton.apply {
                        layoutParams = LinearLayout.LayoutParams(
                            0,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            1f,
                        ).apply {
                            setMargins(dp(8), 0, 0, 0)
                        }
                    },
                )
            },
        )
        root.addView(message)
        root.addView(header)
        root.addView(unicodeLines)
        root.addView(detailsTitle)
        root.addView(details)
        root.addView(variantsTitle)
        root.addView(variants)
        root.addView(fieldFilter)
        root.addView(fieldsTitle)
        root.addView(fields)
        root.addView(copyChar)
        root.addView(copyCodePoint)
        root.addView(copyReport)
        root.addView(copyEncodings)
        root.addView(favorite)
        root.addView(handoff)

        val initial = intent.getIntExtra(EXTRA_CODE_POINT, -1)
        if (initial in 0..0x10FFFF && initial !in 0xD800..0xDFFF) {
            showInput(hex(initial))
            viewModel.navigate(hex(initial))
        }

        viewModel.state.observe(this) { render(it) }
    }

    private fun render(state: CharacterInfoState) {
        when (state) {
            CharacterInfoState.Loading -> {
                message.text = getString(R.string.unihan_loading)
                setActionsEnabled(false)
                previousButton.isEnabled = false
                nextButton.isEnabled = false
                detailsTitle.visibility = View.GONE
                details.visibility = View.GONE
                variantsTitle.visibility = View.GONE
                variants.visibility = View.GONE
                fieldFilter.visibility = View.GONE
                fieldsTitle.visibility = View.GONE
                fields.visibility = View.GONE
            }

            is CharacterInfoState.Ready -> {
                currentState = state
                setActionsEnabled(state.codePoint != null)
                previousButton.isEnabled = state.canGoPrevious
                nextButton.isEnabled = state.canGoNext
                currentCodePoint = state.codePoint
                currentCharacter = state.character
                currentHex = state.codePoint?.let(::hex)
                message.text = messageFor(state)
                header.text = if (state.character != null && currentHex != null) {
                    getString(R.string.info_header, state.character, currentHex)
                } else {
                    ""
                }
                unicodeLines.text = getString(
                    R.string.info_unicode_lines,
                    state.block.orEmpty(),
                    state.name.orEmpty(),
                    state.age.orEmpty(),
                )
                val extraDetails = state.codePoint?.let(UnicodeDetails::of).orEmpty()
                detailsTitle.visibility =
                    if (extraDetails.isEmpty()) View.GONE else View.VISIBLE
                details.visibility = detailsTitle.visibility
                details.removeAllViews()
                extraDetails.forEach { detail ->
                    details.addView(
                        TextView(this).apply {
                            text = getString(R.string.info_detail, detail.label, detail.value)
                            textSize = 13f
                            setTextColor(context.getColor(R.color.search_result_text))
                            setPadding(dp(4), dp(1), dp(4), dp(1))
                        },
                        LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                        ),
                    )
                }
                variantsTitle.visibility =
                    if (state.variants.isEmpty()) View.GONE else View.VISIBLE
                variants.visibility = variantsTitle.visibility
                variants.removeAllViews()
                state.variants.forEach { link ->
                    variants.addView(
                        TextView(this).apply {
                            text = variantText(link)
                            movementMethod = LinkMovementMethod.getInstance()
                            linksClickable = true
                            textSize = 14f
                            setTextColor(context.getColor(R.color.search_result_text))
                            setPadding(dp(4), dp(2), dp(4), dp(2))
                        },
                        LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                        ),
                    )
                }
                fieldFilter.visibility = View.VISIBLE
                fieldsTitle.visibility = View.VISIBLE
                fields.visibility = View.VISIBLE
                renderFields(state)
                favorite.text = getString(
                    if (state.codePoint != null &&
                        CodePointPreferences(this).load().isFavorite(state.codePoint)
                    ) {
                        R.string.info_unfavorite
                    } else {
                        R.string.info_favorite
                    },
                )
            }
        }
    }

    /** Rebuilds only the field list so typing in the filter keeps its focus. */
    private fun renderFields(state: CharacterInfoState.Ready) {
        val query = fieldFilter.text.toString()
        val shown = UnihanFields.filter(state.fields, query)
        fieldsTitle.text = if (query.isBlank()) {
            getString(R.string.info_fields_title, shown.size)
        } else {
            getString(R.string.info_fields_filtered_title, shown.size, state.fields.size)
        }
        fields.removeAllViews()
        if (shown.isEmpty() && state.fields.isNotEmpty()) {
            fields.addView(
                TextView(this).apply {
                    text = getString(R.string.info_no_matching_fields)
                    textSize = 13f
                    setTextColor(context.getColor(R.color.search_result_text))
                    setPadding(dp(4), dp(4), dp(4), dp(4))
                },
            )
            return
        }
        shown.forEach { field ->
            val refs = if (UnihanVariants.labelFor(field.field) != null) {
                CodePointLinks.find(field.value)
            } else {
                emptyList()
            }
            fields.addView(
                TextView(this).apply {
                    text = fieldText(field, refs)
                    if (refs.isNotEmpty()) {
                        movementMethod = LinkMovementMethod.getInstance()
                        linksClickable = true
                    }
                    textSize = 14f
                    setTextColor(context.getColor(R.color.search_result_text))
                    setPadding(dp(4), dp(4), dp(4), dp(4))
                    isClickable = true
                    isFocusable = true
                    setOnClickListener { showFieldInfo(field) }
                },
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ),
            )
        }
    }

    private fun fieldText(field: UnihanFieldValue, refs: List<CodePointRef>): SpannableString {
        val text = SpannableString(getString(R.string.info_field, field.field, field.value))
        text.setSpan(
            DottedUnderlineSpan(
                this,
                resources.displayMetrics.density,
                field.field.length,
            ),
            0,
            text.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
        val valueStart = text.length - field.value.length
        refs.forEach { ref ->
            val start = valueStart + ref.start
            text.setSpan(
                CodePointSpan(ref.codePoint),
                start,
                start + ref.end - ref.start,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
        }
        return text
    }

    private fun variantText(link: VariantLink): SpannableString =
        SpannableString(
            getString(
                R.string.info_variant_link,
                link.label,
                hex(link.codePoint),
                String(Character.toChars(link.codePoint)),
            ),
        ).apply {
            setSpan(CodePointSpan(link.codePoint), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

    private fun showInput(value: String) {
        input.setText(value)
        input.setSelection(value.length)
        lookupJob?.cancel()
    }

    private fun openCodePoint(codePoint: Int) {
        if (codePoint !in 0..0x10FFFF || codePoint in 0xD800..0xDFFF) return
        val value = hex(codePoint)
        showInput(value)
        viewModel.navigate(value)
        scroll.smoothScrollTo(0, 0)
    }

    private inner class CodePointSpan(private val codePoint: Int) : ClickableSpan() {
        override fun onClick(widget: View) = openCodePoint(codePoint)

        override fun updateDrawState(ds: TextPaint) {
            super.updateDrawState(ds)
            ds.color = getColor(R.color.info_link)
            ds.isUnderlineText = true
        }
    }

    private fun showFieldInfo(field: UnihanFieldValue) {
        val info = UnihanFields.of(field.field)
        val message = buildString {
            append(
                getString(
                    R.string.info_field_dialog,
                    info.category,
                    info.introduced.takeIf(String::isNotBlank)?.let { "Unicode $it" } ?: "未知",
                    info.description,
                    field.value,
                ),
            )
            val sources = IrgSources.describe(field.field, field.value)
            if (sources.isNotEmpty()) {
                append("\n\n")
                append(getString(R.string.info_field_sources, sources.joinToString("；")))
            }
        }
        AlertDialog.Builder(this)
            .setTitle(field.field)
            .setMessage(message)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun messageFor(state: CharacterInfoState.Ready): String {
        val error = when (state.parseError) {
            UnicodeParseError.EMPTY -> R.string.info_error_empty
            UnicodeParseError.INVALID_HEX -> R.string.info_error_invalid_hex
            UnicodeParseError.TOO_MANY_DIGITS -> R.string.info_error_too_many_digits
            UnicodeParseError.OUT_OF_RANGE -> R.string.info_error_out_of_range
            UnicodeParseError.SURROGATE -> R.string.info_error_surrogate
            null -> null
        }
        if (error != null) return getString(error)
        if (state.codePoint == null) return ""
        if (!state.unihanInstalled) return getString(R.string.info_no_unihan)
        if (state.fields.isEmpty()) return getString(R.string.info_no_fields)
        return ""
    }

    private fun setActionsEnabled(enabled: Boolean) {
        copyChar.isEnabled = enabled
        copyCodePoint.isEnabled = enabled
        copyReport.isEnabled = enabled
        copyEncodings.isEnabled = enabled
        favorite.isEnabled = enabled
        handoff.isEnabled = enabled
    }

    private fun actionButton(label: Int, onClick: () -> Unit): Button = Button(this).apply {
        text = getString(label)
        isEnabled = false
        setOnClickListener { onClick() }
    }

    private fun toggleFavorite() {
        val codePoint = currentCodePoint ?: return
        val preferences = CodePointPreferences(this)
        val shortcuts = preferences.load()
        val added = shortcuts.toggleFavorite(codePoint)
        preferences.save(shortcuts)
        favorite.text = getString(if (added) R.string.info_unfavorite else R.string.info_favorite)
    }

    private fun copy(value: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Unicode character", value))
        toast(getString(R.string.info_copied, value))
    }

    private fun copyCharacterReport() {
        val state = currentState ?: return
        val codePoint = state.codePoint ?: return
        val report = buildString {
            append(
                getString(
                    R.string.info_report_header,
                    state.character.orEmpty(),
                    hex(codePoint),
                    state.name.orEmpty(),
                ),
            )
            listOfNotNull(state.block, state.age).forEach { append('\n').append(it) }
            append("\n\n").append(getString(R.string.info_details_title))
            UnicodeDetails.of(codePoint).forEach { detail ->
                append('\n').append(detail.label).append(": ").append(detail.value)
            }
            if (state.variants.isNotEmpty()) {
                append("\n\n").append(getString(R.string.info_variants_title))
                state.variants.forEach { link ->
                    append('\n').append(link.label).append(" -> U+").append(hex(link.codePoint))
                }
            }
            append("\n\n").append(getString(R.string.info_fields_title, state.fields.size))
            state.fields.forEach { field ->
                append('\n').append(field.field).append(": ").append(field.value)
                val sources = IrgSources.describe(field.field, field.value)
                if (sources.isNotEmpty()) {
                    append("\n  ").append(
                        getString(R.string.info_field_sources, sources.joinToString("；")),
                    )
                }
            }
        }
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Unicode character report", report))
        toast(R.string.info_report_copied)
    }

    private fun showEncodings() {
        val codePoint = currentCodePoint ?: return
        val encodings = UnicodeEncodings.of(codePoint)
        AlertDialog.Builder(this)
            .setTitle(R.string.info_encodings_title)
            .setItems(encodings.map(::encodingLine).toTypedArray()) { _, which ->
                copy(encodings[which].value)
            }
            .setNeutralButton(R.string.info_copy_all_encodings) { _, _ ->
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(
                    ClipData.newPlainText(
                        "Unicode encodings",
                        encodings.joinToString("\n", transform = ::encodingLine),
                    ),
                )
                toast(R.string.info_encodings_copied)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun encodingLine(encoding: UnicodeEncoding): String {
        val label = when (encoding.format) {
            UnicodeEncodingFormat.UTF8 -> R.string.info_encoding_utf8
            UnicodeEncodingFormat.UTF16 -> R.string.info_encoding_utf16
            UnicodeEncodingFormat.HTML_ENTITY -> R.string.info_encoding_html
            UnicodeEncodingFormat.CSS_ESCAPE -> R.string.info_encoding_css
            UnicodeEncodingFormat.URL_PERCENT -> R.string.info_encoding_url
        }
        return getString(R.string.info_encoding_item, getString(label), encoding.value)
    }

    private fun toast(resId: Int) = toast(getString(resId))

    private fun toast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    private fun hex(codePoint: Int): String =
        codePoint.toString(16).uppercase().padStart(4, '0')

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    /** Dotted underline under the field key only, never the colon or value. */
    private class DottedUnderlineSpan(
        private val context: Context,
        private val density: Float,
        private val keyEnd: Int,
    ) : LineBackgroundSpan {
        override fun drawBackground(
            canvas: Canvas,
            paint: Paint,
            left: Int,
            right: Int,
            top: Int,
            baseline: Int,
            bottom: Int,
            text: CharSequence,
            start: Int,
            end: Int,
            lineNumber: Int,
        ) {
            val keyStart = maxOf(start, 0)
            val keyStop = minOf(end, keyEnd)
            if (keyStart >= keyStop) return
            val endX = (left + paint.measureText(text.subSequence(keyStart, keyStop).toString()))
                .coerceAtMost(right.toFloat())
            if (endX <= left) return

            val color = paint.color
            val alpha = paint.alpha
            val style = paint.style
            val strokeWidth = paint.strokeWidth
            val pathEffect = paint.pathEffect
            try {
                paint.color = context.getColor(R.color.search_result_text)
                paint.alpha = 120
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = maxOf(1f, density)
                paint.pathEffect = DashPathEffect(floatArrayOf(2f * density, 2f * density), 0f)
                val y = (baseline + 2f * density).coerceAtMost(bottom - density)
                canvas.drawLine(left.toFloat(), y, endX, y, paint)
            } finally {
                paint.pathEffect = pathEffect
                paint.strokeWidth = strokeWidth
                paint.style = style
                paint.alpha = alpha
                paint.color = color
            }
        }
    }
}
