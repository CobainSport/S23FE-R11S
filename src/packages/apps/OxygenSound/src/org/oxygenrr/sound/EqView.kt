/*
 * SPDX-FileCopyrightText: 2026 OxygenRR Project (S23FE-R11S)
 * SPDX-License-Identifier: Apache-2.0
 */

package org.oxygenrr.sound

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.roundToInt

/** EQ curve on a dark card. Editable: drag a point up or down; 0.5 dB steps, ±12 dB. */
class EqView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    View(context, attrs) {

    var gains: FloatArray = FloatArray(Presets.FREQS.size)
        set(value) {
            field = value.copyOf()
            invalidate()
        }
    var editable = false
    var onChanged: ((FloatArray) -> Unit)? = null

    private val dp = resources.displayMetrics.density
    private val accent = TypedValue().let {
        context.theme.resolveAttribute(android.R.attr.colorAccent, it, true)
        it.data
    }
    private val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF282828.toInt()
        strokeWidth = dp
    }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accent
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * dp
        strokeJoin = Paint.Join.ROUND
    }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFA6A6A6.toInt()
        textSize = 10f * dp
        textAlign = Paint.Align.CENTER
    }
    private val path = Path()
    private var dragging = -1

    private val padX get() = 14f * dp
    private val padTop get() = 12f * dp
    private val padBottom get() = 22f * dp

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(w, (180 * dp).roundToInt())
    }

    private fun x(i: Int) = padX + i * (width - 2 * padX) / (gains.size - 1)

    private fun y(db: Float) = padTop + (12f - db) / 24f * (height - padTop - padBottom)

    private fun dbAt(py: Float) =
        (12f - (py - padTop) / (height - padTop - padBottom) * 24f).coerceIn(-12f, 12f)

    override fun onDraw(canvas: Canvas) {
        for (db in intArrayOf(-12, -6, 0, 6, 12)) {
            grid.alpha = if (db == 0) 255 else 110
            canvas.drawLine(padX, y(db.toFloat()), width - padX, y(db.toFloat()), grid)
        }
        path.reset()
        gains.forEachIndexed { i, g -> if (i == 0) path.moveTo(x(i), y(g)) else path.lineTo(x(i), y(g)) }
        canvas.drawPath(path, line)
        gains.forEachIndexed { i, g ->
            if (editable) canvas.drawCircle(x(i), y(g), if (i == dragging) 6f * dp else 3.5f * dp, dot)
            if (i % 2 == 0) canvas.drawText(freqLabel(Presets.FREQS[i]), x(i), height - 6f * dp, label)
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (!editable || !isEnabled) return false
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                dragging = gains.indices.minByOrNull { abs(x(it) - e.x) } ?: -1
                parent.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_MOVE -> if (dragging >= 0) {
                gains[dragging] = (dbAt(e.y) * 2).roundToInt() / 2f
                invalidate()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (dragging >= 0) onChanged?.invoke(gains.copyOf())
                dragging = -1
                parent.requestDisallowInterceptTouchEvent(false)
                invalidate()
            }
        }
        return true
    }

    private fun freqLabel(f: Float) = if (f >= 1000f) "${(f / 1000f).let { if (it % 1f == 0f) it.toInt().toString() else "%.1f".format(it) }}k" else f.toInt().toString()
}
