package com.geno1024.ai.upermime.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import com.geno1024.ai.upermime.R
import kotlin.math.abs
import kotlin.math.round

/**
 * A small horizontal wheel around the current code point. Neighbours are drawn
 * smaller and more transparent the further they are from the centre; dragging
 * snaps to the nearest one and reports it so the digits above can be rewritten.
 */
class CodePointWheelView(context: Context) : View(context) {
    var codePoint: Int? = null
        set(value) {
            field = value
            invalidate()
        }

    /** Called when a neighbour is scrolled into the centre. */
    var onSelect: ((Int) -> Unit)? = null

    /** A tap without a drag keeps the old "tap the character to commit" gesture. */
    var onTap: (() -> Unit)? = null

    private val radius = 3
    private val itemWidth: Float
    private val baseTextSize: Float
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.CENTER
    }
    private val foreground = context.getColor(R.color.ime_character)

    private var downX = 0f
    private var startOffset = 0f
    private var offset = 0f
    private var dragging = false

    init {
        val metrics = resources.displayMetrics
        val compact = resources.configuration.screenHeightDp < 600
        itemWidth = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            if (compact) 52f else 62f,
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

    override fun onDraw(canvas: Canvas) {
        val centre = codePoint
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
        for (distanceIndex in radius downTo -radius) {
            val target = centre + distanceIndex
            if (!isCharacter(target)) continue
            val shift = distanceIndex * itemWidth + offset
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
                startOffset = offset
                dragging = false
                parent?.requestDisallowInterceptTouchEvent(true)
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - downX
                if (abs(dx) > touchSlop) dragging = true
                if (dragging) {
                    offset = (startOffset + dx).coerceIn(-itemWidth * radius, itemWidth * radius)
                    invalidate()
                }
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (event.actionMasked == MotionEvent.ACTION_UP && !dragging) {
                    performClick()
                } else if (dragging) {
                    val current = codePoint
                    if (current != null) {
                        val steps = round(-offset / itemWidth).toInt()
                        val target = nearestCharacter(current + steps)
                        if (target != current) onSelect?.invoke(target)
                    }
                    offset = 0f
                    invalidate()
                }
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }

            else -> return super.onTouchEvent(event)
        }
    }

    /** Skips surrogates and out-of-range values, moving away from the block. */
    private fun nearestCharacter(target: Int): Int {
        var value = target.coerceIn(0, MAX_CODE_POINT)
        if (isCharacter(value)) return value
        val step = if (target > (codePoint ?: 0)) 1 else -1
        while (!isCharacter(value)) value += step
        return value
    }

    private fun isCharacter(candidate: Int): Boolean =
        candidate in 0..MAX_CODE_POINT && candidate !in 0xD800..0xDFFF

    private companion object {
        const val MAX_CODE_POINT = 0x10FFFF
    }
}
