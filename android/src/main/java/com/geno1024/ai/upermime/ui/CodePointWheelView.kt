package com.geno1024.ai.upermime.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.util.TypedValue
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import com.geno1024.ai.upermime.R
import kotlin.math.abs

/**
 * A horizontally draggable code-point wheel. Every item width of drag advances
 * one code point and rebases the offset, so a single gesture can scroll through
 * arbitrarily many characters. Neighbours are drawn smaller and more
 * transparent the further they are from the centre.
 */
class CodePointWheelView(context: Context) : View(context) {
    var codePoint: Int? = null
        set(value) {
            field = value
            // A render may arrive mid-drag; keep the gesture's own anchor.
            if (!dragging) anchor = value ?: 0
            invalidate()
        }

    /** Called whenever the centred character changes, including during a drag. */
    var onSelect: ((Int) -> Unit)? = null

    /** A tap without a drag keeps the old "tap the character to commit" gesture. */
    var onTap: (() -> Unit)? = null

    private val radius = 4
    private val itemWidth: Float
    private val baseTextSize: Float
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.CENTER
    }
    private val foreground = context.getColor(R.color.ime_character)

    /** The code point that sits at `offset == 0` while a gesture is active. */
    private var anchor = 0
    private var offset = 0f
    private var lastX = 0f
    private var downX = 0f
    private var dragging = false

    init {
        val metrics = resources.displayMetrics
        val compact = resources.configuration.screenHeightDp < 600
        itemWidth = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            if (compact) 46f else 54f,
            metrics,
        )
        baseTextSize = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            if (compact) 32f else 40f,
            metrics,
        )
        contentDescription = "Code point wheel"
        isClickable = true
    }

    override fun performClick(): Boolean {
        super.performClick()
        onTap?.invoke()
        return true
    }

    /** The character currently nearest the centre of the wheel. */
    private fun centredCodePoint(): Int? = if (dragging) anchor else codePoint

    override fun onDraw(canvas: Canvas) {
        val centre = centredCodePoint()
        if (centre == null) {
            paint.color = foreground
            paint.alpha = 70
            paint.textSize = baseTextSize * 0.6f
            canvas.drawText("·", width / 2f, baseline(), paint)
            paint.alpha = 255
            return
        }

        val centreX = width / 2f
        // Draw the far neighbours first so the centre stays on top.
        for (index in radius downTo -radius) {
            val target = centre + index
            if (!isCharacter(target)) continue
            val shift = index * itemWidth + offset
            val x = centreX + shift
            if (x < -itemWidth || x > width + itemWidth) continue

            val distance = abs(shift) / itemWidth
            val scale = (1f - distance * 0.16f).coerceIn(0.45f, 1f)
            val alpha = (1f - distance * 0.28f).coerceIn(0.12f, 1f)
            paint.textSize = baseTextSize * scale
            paint.alpha = (alpha * 255).toInt()
            paint.color = foreground
            canvas.drawText(String(Character.toChars(target)), x, baseline(), paint)
        }
        paint.alpha = 255
    }

    private fun baseline(): Float {
        val metrics = paint.fontMetrics
        return height / 2f - (metrics.ascent + metrics.descent) / 2f
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                lastX = event.x
                anchor = codePoint ?: 0
                offset = 0f
                dragging = false
                parent?.requestDisallowInterceptTouchEvent(true)
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (abs(event.x - downX) > touchSlop) dragging = true
                if (dragging) {
                    offset += event.x - lastX
                    lastX = event.x
                    rebase()
                    invalidate()
                }
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (event.actionMasked == MotionEvent.ACTION_UP && !dragging) {
                    performClick()
                } else if (dragging) {
                    // Every step was already reported while scrolling; catch a
                    // possible remainder and settle the wheel on it.
                    if (anchor != codePoint) onSelect?.invoke(anchor)
                    offset = 0f
                    dragging = false
                    invalidate()
                }
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }

            else -> return super.onTouchEvent(event)
        }
    }

    /**
     * Turns whole item widths of drag into code-point steps and subtracts them
     * from [offset]. The visible character stays exactly where it was, so a
     * gesture can keep scrolling without ever hitting a three-step limit.
     */
    private fun rebase() {
        while (offset >= itemWidth) {
            val previous = previousCharacter(anchor)
            if (previous == anchor) {
                offset = itemWidth
                break
            }
            anchor = previous
            offset -= itemWidth
            stepFeedback()
        }
        while (offset <= -itemWidth) {
            val next = nextCharacter(anchor)
            if (next == anchor) {
                offset = -itemWidth
                break
            }
            anchor = next
            offset += itemWidth
            stepFeedback()
        }
    }

    private fun stepFeedback() {
        onSelect?.invoke(anchor)
        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    private fun previousCharacter(value: Int): Int {
        var candidate = (value - 1).coerceAtLeast(0)
        while (!isCharacter(candidate) && candidate > 0) candidate--
        return candidate
    }

    private fun nextCharacter(value: Int): Int {
        var candidate = (value + 1).coerceAtMost(MAX_CODE_POINT)
        while (!isCharacter(candidate) && candidate < MAX_CODE_POINT) candidate++
        return candidate
    }

    private fun isCharacter(candidate: Int): Boolean =
        candidate in 0..MAX_CODE_POINT && candidate !in 0xD800..0xDFFF

    private companion object {
        const val MAX_CODE_POINT = 0x10FFFF
    }
}
