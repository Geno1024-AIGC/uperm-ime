package com.geno1024.ai.upermime.ui

import android.content.Context
import android.graphics.Insets
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.icu.lang.UCharacter
import android.os.Build
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.geno1024.ai.upermime.R
import com.geno1024.ai.upermime.core.CodePointShortcuts
import com.geno1024.ai.upermime.core.KeyboardAppearance
import com.geno1024.ai.upermime.core.UnicodeInputState
import com.geno1024.ai.upermime.core.UnicodeMetadata
import com.geno1024.ai.upermime.core.UnicodeParseError
import com.geno1024.ai.upermime.core.UnicodeReleaseDates
import com.geno1024.ai.upermime.core.UnihanData
import com.geno1024.ai.upermime.core.UnihanEntry
import kotlin.math.roundToInt

/** The candidate strip and hex keypad, built without any AndroidX dependency. */
class UnicodeKeyboardView(context: Context) : LinearLayout(context) {
    sealed interface KeyAction {
        data class Hex(val digit: Char) : KeyAction

        data class Prefix(val value: String) : KeyAction

        data object Backspace : KeyAction

        data object Clear : KeyAction

        data object Commit : KeyAction

        data object Enter : KeyAction

        /** The wheel scrolled a neighbour into the centre. */
        data class SetCodePoint(val codePoint: Int) : KeyAction

        data object QuickPanel : KeyAction

        data object ShowActions : KeyAction

        data object ShowRecent : KeyAction

        data object ShowFavorites : KeyAction

        data object Paste : KeyAction

        data object CopyCodePoint : KeyAction

        data object ToggleFavorite : KeyAction

        data object SearchUnihan : KeyAction

        data object SearchNames : KeyAction

        data object ShowCharacterInfo : KeyAction

        data object BackupFavorites : KeyAction

        data object WheelSettings : KeyAction

        data object AppearanceSettings : KeyAction

        data class SelectCodePoint(val codePoint: Int) : KeyAction
    }

    fun interface Listener {
        fun onKey(action: KeyAction)
    }

    var listener: Listener? = null

    private val compact = resources.configuration.screenHeightDp < 600

    private val rawText = TextView(context)
    private val wheel = CodePointWheelView(context)

    /** Fixed left-aligned rows: block, name, Unicode age and optional Han data. */
    private val detailValues = Array(4) { TextView(context) }
    private lateinit var detailBox: LinearLayout

    private var shortcuts = CodePointShortcuts()
    private var currentCodePoint: Int? = null

    private var appearance: KeyboardAppearance = KeyboardAppearance()
    private var appliedAppearance: KeyboardAppearance? = null
    private var palette: KeyboardPalette = KeyboardColors.resolve(context, appearance.theme)
    private var keyDrawable: Drawable = keyBackground(palette)

    private enum class QuickMode { ACTIONS, RECENT, FAVORITES }

    private var quickMode: QuickMode? = null
    private lateinit var quickPanel: HorizontalScrollView
    private val quickRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }

    /** Nav-bar height delivered by insets; included in the total keyboard height. */
    private var navBarBottom = 0

    /** The detail rows add their own height so the keys never get squeezed. */
    private var detailVisible = false
    private val detailRowDp = if (compact) 14 else 16
    private val detailLineCount = detailValues.size

    init {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(context.getColor(R.color.ime_background))
        layoutParams = LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, keyboardHeightPx())

        // InputMethodService fits its window on every side *except* the bottom,
        // so the IME navigation bar (hide-keyboard / switch-IME buttons) would
        // otherwise cover our last row without ever appearing as an inset.
        // LAYOUT_HIDE_NAVIGATION makes WindowManager deliver that bottom inset,
        // as documented in AOSP's ThemedNavBarKeyboard sample.
        @Suppress("DEPRECATION")
        systemUiVisibility = systemUiVisibility or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE

        wheel.onSelect = { listener?.onKey(KeyAction.SetCodePoint(it)) }
        wheel.onTap = { listener?.onKey(KeyAction.Commit) }

        addView(preview())
        addView(keyArea())
        applyAppearance(appearance)
    }

    /** Applies the saved palette and text scale to every child and the wheel. */
    fun applyAppearance(value: KeyboardAppearance) {
        val normalized = value.normalized()
        if (appliedAppearance == normalized) return
        appliedAppearance = normalized
        appearance = normalized
        palette = KeyboardColors.resolve(context, appearance.theme)
        keyDrawable = keyBackground(palette)
        setBackgroundColor(palette.background)
        wheel.applyAppearance(appearance)
        applyStyles(this)
        layoutParams?.height = keyboardHeightPx()
        requestLayout()
    }

    private fun applyStyles(view: View) {
        val tag = view.tag as? String
        if (tag != null) {
            val parts = tag.split(':')
            val kind = parts[0]
            val size = parts.getOrNull(1)?.toFloatOrNull()
            when {
                kind == "key" && size != null -> {
                    view.background = keyDrawable
                    (view as? TextView)?.run {
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, size * appearance.textScale)
                        setTextColor(palette.keyText)
                    }
                }

                kind == "preview" && size != null -> (view as? TextView)?.setTextSize(
                    TypedValue.COMPLEX_UNIT_SP,
                    size * appearance.textScale,
                )

                kind == "detailLabel" && size != null -> (view as? TextView)?.run {
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, size * appearance.textScale)
                    setTextColor(palette.info)
                }

                kind == "detailValue" && size != null ->
                    (view as? TextView)?.setTextSize(
                        TypedValue.COMPLEX_UNIT_SP,
                        size * appearance.textScale,
                    )

                kind == "keyRow" && size != null -> view.layoutParams?.height =
                    dp((size * appearance.textScale).roundToInt())

                kind == "quickPanel" && size != null -> view.layoutParams?.height =
                    dp((size * appearance.textScale).roundToInt())

                kind == "wheel" && size != null -> view.layoutParams?.height =
                    dp((size * appearance.textScale).roundToInt())

                kind == "detailRow" && size != null -> view.layoutParams?.height =
                    dp((size * appearance.textScale).roundToInt())
            }
        }
        if (view is ViewGroup) {
            (0 until view.childCount).forEach { index -> applyStyles(view.getChildAt(index)) }
        }
    }

    private fun keyBackground(colors: KeyboardPalette): Drawable {
        fun shape(color: Int): GradientDrawable = GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(8).toFloat()
            setStroke(dp(1), colors.keyStroke)
        }
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), shape(colors.keyPressed))
            addState(intArrayOf(), shape(colors.keyBackground))
        }
    }

    /**
     * Reserves the three-button IME bar as bottom padding. The view itself is
     * laid out behind the bar (see the flags above), so the keys stay tappable
     * and the app behind is not pushed up twice. The total height grows by the
     * padding so the usable key area keeps its intended size.
     */
    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        val bottom = navBarBottom(insets)
        if (bottom != navBarBottom) {
            navBarBottom = bottom
            setPadding(paddingLeft, paddingTop, paddingRight, bottom)
            layoutParams?.height = keyboardHeightPx()
            requestLayout()
        }
        // We handled the bar ourselves; do not hand it to our children again.
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            insets.inset(Insets.of(0, 0, 0, bottom))
        } else {
            @Suppress("DEPRECATION")
            insets.replaceSystemWindowInsets(
                insets.systemWindowInsetLeft,
                insets.systemWindowInsetTop,
                insets.systemWindowInsetRight,
                0,
            )
        }
    }

    private fun navBarBottom(insets: WindowInsets): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bars = insets.getInsets(WindowInsets.Type.navigationBars()).bottom
            // Three-button navigation exposes its tappable IME bar here;
            // gesture navigation reports zero, so nothing is reserved.
            val tappable = insets.getInsets(WindowInsets.Type.tappableElement()).bottom
            maxOf(bars, tappable)
        } else {
            @Suppress("DEPRECATION") insets.systemWindowInsetBottom
        }

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        // The IME frame may offer a different height; keep ours stable.
        super.onMeasure(
            widthSpec,
            MeasureSpec.makeMeasureSpec(keyboardHeightPx(), MeasureSpec.EXACTLY),
        )
    }

    fun render(
        state: UnicodeInputState,
        unihan: Map<Int, UnihanEntry>? = null,
        shortcuts: CodePointShortcuts? = null,
    ) {
        if (shortcuts != null) this.shortcuts = shortcuts
        currentCodePoint = state.codePoint
        rawText.text = state.raw.ifEmpty { "—" }
        rawText.setTextColor(
            if (state.error != null && !state.isEmpty) palette.error else palette.preview,
        )
        wheel.codePoint = state.codePoint

        // Fixed rows keep labels at the same x position while typing, so
        // the text never jitters. Their combined height is added to the keyboard
        // so the keys stay the same size and the last row clears the IME bar.
        val error = state.error.takeIf { !state.isEmpty }
        val codePoint = state.codePoint
        when {
            error != null -> setDetail(
                listOf(
                    when (error) {
                        UnicodeParseError.INVALID_HEX -> getString(R.string.ime_error_invalid_hex)
                        UnicodeParseError.TOO_MANY_DIGITS -> getString(R.string.ime_error_too_many_digits)
                        UnicodeParseError.OUT_OF_RANGE -> getString(R.string.ime_error_out_of_range)
                        UnicodeParseError.SURROGATE -> getString(R.string.ime_error_surrogate)
                        UnicodeParseError.EMPTY -> getString(R.string.ime_error_empty)
                    },
                    null,
                    null,
                ),
                palette.error,
            )

            codePoint != null -> {
                val metadata = UnicodeMetadata.of(codePoint)
                val age = runCatching { UCharacter.getAge(codePoint)?.toString() }
                    .getOrNull()
                    ?.takeIf(String::isNotBlank)
                    ?.let { version ->
                        UnicodeReleaseDates.dateOf(version)?.let { date ->
                            "$version ($date)"
                        } ?: version
                    }
                setDetail(
                    listOf(
                        metadata.block?.let { block ->
                            metadata.blockRange?.let { range ->
                                "$block (${hex(range.first)}..${hex(range.last)})"
                            } ?: block
                        },
                        metadata.name,
                        age?.let { "Unicode $it" },
                        unihan?.get(codePoint)?.let(UnihanData::summary),
                    ),
                    palette.info,
                )
            }

            else -> setDetail(emptyList(), palette.info)
        }
        renderQuickPanel()
    }

    fun toggleQuickPanel() {
        quickMode = if (quickMode == null) QuickMode.ACTIONS else null
        applyQuickPanelVisibility()
    }

    fun showQuickActions() {
        quickMode = QuickMode.ACTIONS
        applyQuickPanelVisibility()
    }

    fun showRecent() {
        quickMode = QuickMode.RECENT
        applyQuickPanelVisibility()
    }

    fun showFavorites() {
        quickMode = QuickMode.FAVORITES
        applyQuickPanelVisibility()
    }

    fun closeQuickPanel() {
        quickMode = null
        applyQuickPanelVisibility()
    }

    private fun applyQuickPanelVisibility() {
        quickPanel.visibility = if (quickMode == null) View.GONE else View.VISIBLE
        layoutParams?.height = keyboardHeightPx()
        requestLayout()
    }

    private fun renderQuickPanel() {
        val mode = quickMode ?: return
        quickRow.removeAllViews()
        when (mode) {
            QuickMode.ACTIONS -> {
                quickChip(getString(R.string.quick_paste), KeyAction.Paste)
                quickChip(
                    getString(R.string.quick_copy),
                    KeyAction.CopyCodePoint,
                    currentCodePoint != null,
                )
                val favorite = currentCodePoint?.let(shortcuts::isFavorite) == true
                quickChip(
                    getString(if (favorite) R.string.quick_unfavorite else R.string.quick_favorite),
                    KeyAction.ToggleFavorite,
                    currentCodePoint != null,
                )
                quickChip(getString(R.string.quick_recent), KeyAction.ShowRecent)
                quickChip(getString(R.string.quick_favorites), KeyAction.ShowFavorites)
                quickChip(getString(R.string.quick_search), KeyAction.SearchUnihan)
                quickChip(getString(R.string.quick_name), KeyAction.SearchNames)
                quickChip(getString(R.string.quick_info), KeyAction.ShowCharacterInfo)
                quickChip(getString(R.string.quick_backup), KeyAction.BackupFavorites)
                quickChip(getString(R.string.quick_wheel), KeyAction.WheelSettings)
                quickChip(getString(R.string.quick_look), KeyAction.AppearanceSettings)
                quickChip(getString(R.string.quick_close), KeyAction.QuickPanel)
            }

            QuickMode.RECENT -> {
                quickChip(getString(R.string.quick_back), KeyAction.ShowActions)
                val items = shortcuts.recents()
                if (items.isEmpty()) {
                    quickChip(getString(R.string.quick_empty), enabled = false)
                } else {
                    items.forEach { quickChip(shortcutLabel(it), KeyAction.SelectCodePoint(it)) }
                }
            }

            QuickMode.FAVORITES -> {
                quickChip(getString(R.string.quick_back), KeyAction.ShowActions)
                val items = shortcuts.favorites()
                if (items.isEmpty()) {
                    quickChip(getString(R.string.quick_empty), enabled = false)
                } else {
                    items.forEach { quickChip(shortcutLabel(it), KeyAction.SelectCodePoint(it)) }
                }
            }
        }
    }

    private fun quickChip(label: String, action: KeyAction? = null, enabled: Boolean = true) {
        val chip = TextView(context).apply {
            text = label
            tag = "key:${if (compact) 11 else 12}"
            gravity = Gravity.CENTER
            setPadding(dp(8), 0, dp(8), 0)
            isEnabled = enabled
            isClickable = enabled && action != null
            alpha = if (enabled) 1f else 0.4f
            if (enabled && action != null) {
                setOnClickListener { listener?.onKey(action) }
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.MATCH_PARENT,
            ).apply { setMargins(0, 0, dp(6), 0) }
        }
        applyStyles(chip)
        quickRow.addView(chip)
    }

    private fun shortcutLabel(codePoint: Int): String =
        "${String(Character.toChars(codePoint))} ${hex(codePoint)}"

    private fun setDetail(values: List<String?>, color: Int) {
        detailValues.forEachIndexed { index, view ->
            val value = values.getOrNull(index)
            view.text = value.orEmpty()
            view.setTextColor(if (value == null) palette.info else color)
        }
        detailBox.visibility = if (values.isEmpty()) View.GONE else View.VISIBLE
        if (values.isNotEmpty() != detailVisible) {
            detailVisible = values.isNotEmpty()
            layoutParams?.height = keyboardHeightPx()
            requestLayout()
        }
    }

    /**
     * Height follows the screen so fixed dp rows never push the commit row under
     * the navigation bar. The key area scrolls only when even the compact
     * layout does not fit.
     */
    private fun keyboardHeightPx(): Int {
        val screenDp = resources.configuration.screenHeightDp
        val desiredDp = if (compact) {
            (screenDp * 0.5f).toInt().coerceIn(180, 220)
        } else {
            (screenDp * 0.38f).toInt().coerceIn(240, 320)
        }
        val scale = appearance.textScale
        val quickDp = if (quickMode == null) 0f else (if (compact) 34 else 38) * scale
        val detailDp = detailRowDp.toFloat() * scale * detailLineCount
        val totalDp = desiredDp.toFloat() + quickDp + if (detailVisible) detailDp else 0f
        return dp(totalDp.roundToInt()) + navBarBottom
    }

    /** Monospace digits, draggable wheel, quick panel and fixed metadata rows. */
    private fun preview(): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        )
        setPadding(dp(10), dp(if (compact) 2 else 6), dp(10), dp(6))

        rawText.apply {
            typeface = Typeface.MONOSPACE
            tag = "preview:15"
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        addView(rawText)

        wheel.tag = "wheel:${if (compact) 52 else 72}"
        wheel.layoutParams = LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(if (compact) 52 else 72),
        )
        addView(wheel)

        quickPanel = HorizontalScrollView(context).apply {
            tag = "quickPanel:${if (compact) 34 else 38}"
            layoutParams = LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(if (compact) 34 else 38),
            )
            visibility = View.GONE
            isHorizontalScrollBarEnabled = false
            setPadding(dp(6), 0, dp(6), 0)
            addView(
                quickRow.apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.MATCH_PARENT,
                    )
                },
            )
        }
        addView(quickPanel)

        detailBox = buildDetailBox()
        addView(detailBox)
    }

    private fun buildDetailBox(): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        )
        visibility = View.GONE
        listOf(
            R.string.ime_detail_block,
            R.string.ime_detail_name,
            R.string.ime_detail_unicode,
            R.string.ime_detail_han,
        ).forEachIndexed { index, labelRes ->
            addView(
                LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    tag = "detailRow:$detailRowDp"
                    layoutParams = LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(detailRowDp))
                    addView(
                        TextView(context).apply {
                            text = getString(labelRes)
                            tag = "detailLabel:${if (compact) 9 else 10}"
                            gravity = Gravity.START or Gravity.CENTER_VERTICAL
                            layoutParams = LinearLayout.LayoutParams(
                                dp(44),
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                        },
                    )
                    addView(
                        detailValues[index].apply {
                            tag = "detailValue:${if (compact) 10 else 11}"
                            gravity = Gravity.START or Gravity.CENTER_VERTICAL
                            maxLines = 1
                            ellipsize = TextUtils.TruncateAt.END
                            layoutParams = LinearLayout.LayoutParams(
                                0,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                1f,
                            )
                        },
                    )
                },
            )
        }
    }

    private fun keyArea(): ScrollView = ScrollView(context).apply {
        layoutParams = LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        isFillViewport = true
        addView(
            LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                )
                addView(row(uKey(), hexKey(), backslashUKey(), clearKey(), backspaceKey(), quickKey()))
                addView(row(hexKey('0'), hexKey('1'), hexKey('2'), hexKey('3')))
                addView(row(hexKey('4'), hexKey('5'), hexKey('6'), hexKey('7')))
                addView(row(hexKey('8'), hexKey('9'), hexKey('A'), hexKey('B')))
                addView(row(hexKey('C'), hexKey('D'), hexKey('E'), hexKey('F')))
                addView(
                    row(
                        Key(getString(R.string.ime_commit), KeyAction.Commit, 2f),
                        Key(getString(R.string.ime_enter), KeyAction.Enter, 1f),
                    ),
                )
            },
        )
    }

    private fun row(vararg keys: Key): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        tag = "keyRow:${if (compact) 30 else 36}"
        layoutParams = LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(if (compact) 30 else 36))
        keys.forEach { key ->
            val view = TextView(context).apply {
                text = key.label
                tag = "key:${if (compact) 14 else 16}"
                gravity = Gravity.CENTER
                isClickable = true
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    key.weight,
                ).apply {
                    setMargins(dp(2), dp(2), dp(2), dp(2))
                }
                setOnClickListener { listener?.onKey(key.action) }
            }
            applyStyles(view)
            addView(view)
        }
    }

    private fun uKey() = Key(getString(R.string.ime_prefix_u), KeyAction.Prefix("U+"))

    private fun hexKey() = Key(getString(R.string.ime_prefix_hex), KeyAction.Prefix("0x"))

    private fun backslashUKey() = Key(getString(R.string.ime_prefix_backslash_u), KeyAction.Prefix("\\u"))

    private fun clearKey() = Key(getString(R.string.ime_clear), KeyAction.Clear)

    private fun backspaceKey() = Key(getString(R.string.ime_backspace), KeyAction.Backspace)

    private fun quickKey() = Key(getString(R.string.ime_quick), KeyAction.QuickPanel)

    private fun hexKey(digit: Char) = Key(digit.toString(), KeyAction.Hex(digit))

    private fun hex(value: Int): String = value.toString(16).uppercase().padStart(4, '0')

    private fun getString(resId: Int): String = context.getString(resId)

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics,
        ).roundToInt()

    private data class Key(val label: String, val action: KeyAction, val weight: Float = 1f)
}
