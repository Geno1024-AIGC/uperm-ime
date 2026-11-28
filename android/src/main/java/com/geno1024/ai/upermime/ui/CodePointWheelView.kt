package com.geno1024.ai.upermime.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.util.TypedValue
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.DecelerateInterpolator
import com.geno1024.ai.upermime.R
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * A horizontally draggable code-point wheel. Every item width of drag advances
 * one code point and rebases the offset, so a single gesture can scroll through
 * arbitrarily many characters. A quick flick is projected into an inertial
 * fling that keeps stepping after the finger lifts. Neighbours are drawn smaller
 * and more transparent the further they are from the centre.
 */
class CodePointWheelView(context: Context) : View(context) {
    var codePoint: Int? = null
        set(value) {
            field = value
            // A render may arrive mid-gesture (a fling included); keep the
            // gesture's own anchor instead of snapping back mid-scroll.
            if (!gestureActive) anchor = value ?: 0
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
    private var flingAnimator: ValueAnimator? = null

    /** Recent touch samples, used to estimate the velocity on release. */
    private val samples = ArrayDeque<Sample>()

    /** True for a drag or the inertia animation that follows it. */
    private val gestureActive: Boolean
        get() = dragging || flingAnimator?.isRunning == true

    private data class Sample(val time: Long, val x: Float)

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
    private fun centredCodePoint(): Int? = if (gestureActive) anchor else codePoint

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
                // A new touch interrupts any inertia still in flight.
                stopFling()
                settleGesture()
                downX = event.x
                lastX = event.x
                anchor = codePoint ?: 0
                offset = 0f
                dragging = false
                samples.clear()
                samples.addLast(Sample(event.eventTime, event.x))
                parent?.requestDisallowInterceptTouchEvent(true)
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                samples.addLast(Sample(event.eventTime, event.x))
                pruneSamples(event.eventTime)
                if (abs(event.x - downX) > touchSlop) dragging = true
                if (dragging) {
                    offset += event.x - lastX
                    lastX = event.x
                    rebase()
                    invalidate()
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                samples.addLast(Sample(event.eventTime, event.x))
                if (!dragging) {
                    performClick()
                } else {
                    startFling()
                }
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                stopFling()
                settleGesture()
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }

            else -> return super.onTouchEvent(event)
        }
    }

    /** Projects the release velocity into a decelerating multi-step scroll. */
    private fun startFling() {
        val newest = samples.lastOrNull()
        if (newest == null) {
            settleGesture()
            return
        }
        pruneSamples(newest.time)
        // Average over a span of at least 40 ms. Using the two most recent
        // samples made a 1-2 ms gap turn a tiny movement into a huge px/ms and
        // launched a 30+ step fling from a gentle swipe.
        val reference = samples.lastOrNull {
            newest.time - it.time >= MIN_FLING_SAMPLE_SPAN_MS
        } ?: samples.first()
        val dt = newest.time - reference.time
        if (dt < MIN_FLING_SAMPLE_SPAN_MS) {
            settleGesture()
            return
        }
        val velocity = ((newest.x - reference.x) / dt.toFloat())
            .coerceIn(-MAX_FLING_VELOCITY, MAX_FLING_VELOCITY)

        if (abs(velocity) < MIN_FLING_VELOCITY) {
            settleGesture()
            return
        }
        // A negative (leftward) velocity lowers the offset, which rebase()
        // turns into increasing code points — so the wheel follows the finger.
        val steps = (velocity * FLING_REACH_MS / itemWidth)
            .roundToInt()
            .coerceIn(-MAX_FLING_STEPS, MAX_FLING_STEPS)
        if (steps == 0) {
            settleGesture()
            return
        }

        val start = offset
        val end = start + steps * itemWidth
        val duration = (BASE_FLING_DURATION_MS + abs(steps) * MS_PER_STEP)
            .coerceAtMost(MAX_FLING_DURATION_MS)
            .toLong()
        val animator = ValueAnimator.ofFloat(start, end).apply {
            this.duration = duration
            interpolator = DecelerateInterpolator(DECELERATION)
            addUpdateListener { animation ->
                offset = animation.animatedValue as Float
                rebase()
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (flingAnimator == animation) {
                        flingAnimator = null
                        settleGesture()
                    }
                }
            })
        }
        flingAnimator = animator
        animator.start()
    }

    private fun stopFling() {
        flingAnimator?.let { animator ->
            flingAnimator = null
            animator.removeAllUpdateListeners()
            animator.removeAllListeners()
            animator.cancel()
        }
    }

    /** Commits the final anchor and resets the wheel to a resting state. */
    private fun settleGesture() {
        if (!gestureActive) return
        if (anchor != codePoint) onSelect?.invoke(anchor)
        offset = 0f
        dragging = false
        invalidate()
    }

    private fun pruneSamples(now: Long) {
        while (samples.size > 1 && now - samples.first().time > SAMPLE_WINDOW_MS) {
            samples.removeFirst()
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
        const val SAMPLE_WINDOW_MS = 120L
        /** Never derive velocity from a gap shorter than this. */
        const val MIN_FLING_SAMPLE_SPAN_MS = 40L
        /** Ignore slow drift; only a real flick starts an inertia scroll. */
        const val MIN_FLING_VELOCITY = 0.3f // px per ms
        /** A single gesture cannot exceed this speed, however fast the flick. */
        const val MAX_FLING_VELOCITY = 4f // px per ms
        /** How far the release velocity is projected, in milliseconds. */
        const val FLING_REACH_MS = 350f
        const val MAX_FLING_STEPS = 20
        const val BASE_FLING_DURATION_MS = 180
        const val MS_PER_STEP = 14
        const val MAX_FLING_DURATION_MS = 700
        const val DECELERATION = 1.6f
    }
}
