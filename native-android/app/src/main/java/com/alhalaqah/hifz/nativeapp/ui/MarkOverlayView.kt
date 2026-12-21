package com.alhalaqah.hifz.nativeapp.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

data class StrokePoint(val x: Float, val y: Float)
data class PencilStroke(val points: List<StrokePoint>, val color: Int, val width: Float, val erase: Boolean = false)

/** Transparent touch/stylus layer; normalized points survive page resize and rotation. */
class MarkOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {
    private val strokes = mutableListOf<PencilStroke>()
    private val active = mutableListOf<StrokePoint>()
    private var inkColor = 0xFFB3261E.toInt()
    private var inkWidth = 3.5f
    private var erasing = false
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    fun setTool(color: Int, width: Float, erase: Boolean) {
        inkColor = color
        inkWidth = width
        erasing = erase
    }

    fun setStrokes(value: List<PencilStroke>) {
        strokes.clear()
        strokes.addAll(value)
        invalidate()
    }

    fun snapshot(): List<PencilStroke> = strokes.toList()

    fun clearPage() {
        strokes.clear()
        active.clear()
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val all = strokes.toMutableList()
        if (active.isNotEmpty()) all += PencilStroke(active.toList(), inkColor, inkWidth, erasing)
        all.forEach { stroke ->
            if (stroke.points.isEmpty()) return@forEach
            paint.color = stroke.color
            paint.strokeWidth = stroke.width * resources.displayMetrics.density
            val path = Path()
            val first = stroke.points.first()
            path.moveTo(first.x * width, first.y * height)
            stroke.points.drop(1).forEach { path.lineTo(it.x * width, it.y * height) }
            canvas.drawPath(path, paint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val point = StrokePoint(
            (event.x / width.coerceAtLeast(1)).coerceIn(0f, 1f),
            (event.y / height.coerceAtLeast(1)).coerceIn(0f, 1f)
        )
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                active.clear()
                active += point
                parent?.requestDisallowInterceptTouchEvent(true)
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                active += point
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (active.isNotEmpty()) strokes += PencilStroke(active.toList(), inkColor, inkWidth, erasing)
                active.clear()
                invalidate()
                performClick()
                return true
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
