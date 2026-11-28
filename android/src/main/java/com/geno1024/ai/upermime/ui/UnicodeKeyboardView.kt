package com.geno1024.ai.upermime.ui

import android.content.Context
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import com.geno1024.ai.upermime.R
import com.geno1024.ai.upermime.core.UnicodeInputState
import com.geno1024.ai.upermime.core.UnicodeParseError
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
    }

    fun interface Listener {
        fun onKey(action: KeyAction)
    }

    var listener: Listener? = null

    private val rawText = TextView(context)
    private val characterText = TextView(context)
    private val hintText = TextView(context)

    init {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(context.getColor(R.color.ime_background))
        layoutParams = LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        )

        addView(preview())
        addView(row(uKey(), hexKey(), backslashUKey(), clearKey(), backspaceKey()))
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

        characterText.setOnClickListener { listener?.onKey(KeyAction.Commit) }
    }

    fun render(state: UnicodeInputState) {
        rawText.text = state.raw.ifEmpty { "—" }
        characterText.text = state.character ?: "·"
        hintText.text = when {
            state.isEmpty -> getString(R.string.ime_empty)
            state.canCommit -> getString(R.string.ime_ready)
            else -> when (state.error) {
                UnicodeParseError.INVALID_HEX -> getString(R.string.ime_error_invalid_hex)
                UnicodeParseError.TOO_MANY_DIGITS -> getString(R.string.ime_error_too_many_digits)
                UnicodeParseError.OUT_OF_RANGE -> getString(R.string.ime_error_out_of_range)
                UnicodeParseError.SURROGATE -> getString(R.string.ime_error_surrogate)
                UnicodeParseError.EMPTY -> getString(R.string.ime_error_empty)
                null -> getString(R.string.ime_hint)
            }
        }
        hintText.setTextColor(
            context.getColor(
                if (state.error != null && !state.isEmpty) R.color.ime_error else R.color.ime_hint,
            ),
        )
    }

    private fun preview(): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(12), dp(8), dp(12), dp(4))
        addView(
            TextView(context).apply {
                text = getString(R.string.ime_hint)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setTextColor(context.getColor(R.color.ime_hint))
            },
        )
        rawText.apply {
            typeface = Typeface.MONOSPACE
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTextColor(context.getColor(R.color.ime_preview))
        }
        addView(rawText)
        characterText.apply {
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 44f)
            setTextColor(context.getColor(R.color.ime_character))
            isClickable = true
            minHeight = dp(56)
        }
        addView(characterText)
        hintText.apply {
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(context.getColor(R.color.ime_hint))
        }
        addView(hintText)
    }

    private fun row(vararg keys: Key): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        layoutParams = LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46))
        keys.forEach { key ->
            addView(
                TextView(context).apply {
                    text = key.label
                    gravity = Gravity.CENTER
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
                    setTextColor(context.getColor(R.color.ime_key_text))
                    setBackgroundResource(R.drawable.key_background)
                    isClickable = true
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        key.weight,
                    ).apply {
                        setMargins(dp(3), dp(3), dp(3), dp(3))
                    }
                    setOnClickListener { listener?.onKey(key.action) }
                },
            )
        }
    }

    private fun uKey() = Key(getString(R.string.ime_prefix_u), KeyAction.Prefix("U+"))

    private fun hexKey() = Key(getString(R.string.ime_prefix_hex), KeyAction.Prefix("0x"))

    private fun backslashUKey() = Key(getString(R.string.ime_prefix_backslash_u), KeyAction.Prefix("\\u"))

    private fun clearKey() = Key(getString(R.string.ime_clear), KeyAction.Clear)

    private fun backspaceKey() = Key(getString(R.string.ime_backspace), KeyAction.Backspace)

    private fun hexKey(digit: Char) = Key(digit.toString(), KeyAction.Hex(digit))

    private fun getString(resId: Int): String = context.getString(resId)

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics,
        ).roundToInt()

    private data class Key(val label: String, val action: KeyAction, val weight: Float = 1f)
}
