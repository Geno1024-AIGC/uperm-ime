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
import android.view.animation.LinearInterpolator
import com.geno1024.ai.upermime.R
import com.geno1024.ai.upermime.core.KeyboardAppearance
import com.geno1024.ai.upermime.core.WheelFeel
import com.geno1024.ai.upermime.settings.WheelSettings
import kotlin.math.abs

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
    private var itemWidth: Float = 0f
    private var baseTextSize: Float = 0f
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val settings = WheelSettings(context)
    private var activeFeel: WheelFeel = settings.load()

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.CENTER
    }
    private var foreground: Int = 0

    /** The code point that sits at `offset == 0` while a gesture is active. */
    private var anchor = 0
    private var offset = 0f
    private var lastX = 0f
    private var downX = 0f
    private var dragging = false
    /** The fling or the final snap; either one keeps the anchor pinned. */
    private var motionAnimator: ValueAnimator? = null

    /** Recent touch samples, used to estimate the velocity on release. */
    private val samples = ArrayDeque<Sample>()

    /** True for a drag or the inertia animation that follows it. */
    private val gestureActive: Boolean
        get() = dragging || motionAnimator?.isRunning == true

    private data class Sample(val time: Long, val x: Float)

    init {
        contentDescription = "Code point wheel"
        isClickable = true
        applyAppearance(KeyboardAppearance())
    }

    /** Applies the saved palette and text scale; callers may call it again. */
    fun applyAppearance(appearance: KeyboardAppearance) {
        val metrics = resources.displayMetrics
        val compact = resources.configuration.screenHeightDp < 600
        val scale = appearance.normalized().textScale
        itemWidth = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            if (compact) 46f else 54f,
            metrics,
        ) * scale
        baseTextSize = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            if (compact) 32f else 40f,
            metrics,
        ) * scale
        foreground = KeyboardColors.resolve(context, appearance.theme).character
        invalidate()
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
                // A new touch interrupts any inertia or snap still in flight.
                stopMotion()
                settleGesture()
                // Reload here so settings changed in another activity apply at once.
                activeFeel = settings.load()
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
                    offset += (event.x - lastX) * activeFeel.scale()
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
                stopMotion()
                settleGesture()
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }

            else -> return super.onTouchEvent(event)
        }
    }

    /** Scrolls with velocity-proportional friction, then snaps to one item. */
    private fun startFling() {
        val newest = samples.lastOrNull()
        if (newest == null) {
            startSnap()
            return
        }
        pruneSamples(newest.time)
        // Estimate over a real time span; a 1-2 ms pair of events makes dx/dt
        // explode. The calculation itself is pure and unit tested.
        val reference = samples.lastOrNull {
            newest.time - it.time >= FlingCalculator.MIN_SAMPLE_SPAN_MS
        } ?: samples.first()
        val fling = FlingCalculator.fling(
            dx = (newest.x - reference.x) * activeFeel.scale(),
            dtMs = newest.time - reference.time,
            itemWidth = itemWidth,
            friction = activeFeel.friction,
        )
        if (fling == null) {
            startSnap()
            return
        }

        val start = offset
        startMotion(
            fling.durationMs,
            onUpdate = { elapsedMs ->
                offset = start + fling.offsetAt(elapsedMs.toLong()) * itemWidth
                rebase()
                invalidate()
            },
            onEnd = ::startSnap,
        )
    }

    private fun startMotion(durationMs: Long, onUpdate: (Float) -> Unit, onEnd: () -> Unit) {
        val animator = ValueAnimator.ofFloat(0f, durationMs.toFloat()).apply {
            duration = durationMs
            interpolator = LinearInterpolator()
            addUpdateListener { onUpdate(it.animatedValue as Float) }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (motionAnimator == animation) {
                        motionAnimator = null
                        onEnd()
                    }
                }
            })
        }
        motionAnimator = animator
        animator.start()
    }

    /** Eases the leftover fraction into the visually nearest character. */
    private fun startSnap() {
        var residual = offset
        while (residual >= itemWidth / 2f) {
            val previous = previousCharacter(anchor)
            if (previous == anchor) break
            anchor = previous
            residual -= itemWidth
            stepFeedback()
        }
        while (residual <= -itemWidth / 2f) {
            val next = nextCharacter(anchor)
            if (next == anchor) break
            anchor = next
            residual += itemWidth
            stepFeedback()
        }
        offset = residual
        if (abs(residual) < 0.5f) {
            offset = 0f
            settleGesture()
            return
        }

        val animator = ValueAnimator.ofFloat(residual, 0f).apply {
            duration = activeFeel.snapDurationMs
            interpolator = DecelerateInterpolator(2f)
            addUpdateListener {
                offset = it.animatedValue as Float
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (motionAnimator == animation) {
                        motionAnimator = null
                        settleGesture()
                    }
                }
            })
        }
        motionAnimator = animator
        animator.start()
    }

    private fun stopMotion() {
        motionAnimator?.let { animator ->
            motionAnimator = null
            animator.removeAllUpdateListeners()
            animator.removeAllListeners()
            animator.cancel()
        }
    }

    /** Commits the final anchor and resets the wheel to a resting state. */
    private fun settleGesture() {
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
        if (activeFeel.haptics) {
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    private fun WheelFeel.scale(): Float =
        sensitivity * if (reverse) -1f else 1f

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
        const val SAMPLE_WINDOW_MS = 160L
    }
}
