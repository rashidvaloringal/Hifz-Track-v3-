package com.alhalaqah.hifz.nativeapp.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import kotlin.math.max

/**
 * Native Mushaf sheet surface. Data is supplied as 15 source-ordered lines.
 * Arabic glyph layout/font selection is deliberately injected by the Quran
 * repository so the page renderer never substitutes a generic Arabic font.
 */
class MushafPageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {
    private val paper = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFF9E9.toInt() }
    private val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFC8AE78.toInt()
        style = Paint.Style.STROKE
        strokeWidth = resources.displayMetrics.density
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF211D18.toInt()
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT
    }
    private val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF075B46.toInt()
        textAlign = Paint.Align.CENTER
        textSize = 13f * resources.displayMetrics.scaledDensity
        typeface = Typeface.DEFAULT_BOLD
    }
    private var pageLabel: String = ""
    private var lines: List<String> = emptyList()
    private var arabicTypeface: Typeface? = null

    fun submitPage(label: String, pageLines: List<String>, font: Typeface?) {
        pageLabel = label
        lines = pageLines.take(15)
        arabicTypeface = font
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val d = resources.displayMetrics.density
        val bounds = RectF(2f * d, 2f * d, width - 2f * d, height - 2f * d)
        canvas.drawRoundRect(bounds, 5f * d, 5f * d, paper)
        canvas.drawRoundRect(bounds, 5f * d, 5f * d, border)
        canvas.drawText(pageLabel, width / 2f, 24f * d, headerPaint)

        val top = 42f * d
        val bottom = height - 24f * d
        val lineHeight = max(1f, (bottom - top) / 15f)
        text.typeface = arabicTypeface ?: Typeface.DEFAULT
        text.textSize = minOf(width / 19f, lineHeight * 0.82f)
        lines.forEachIndexed { index, value ->
            val baseline = top + lineHeight * (index + 0.78f)
            canvas.drawText(value, width / 2f, baseline, text)
        }
        canvas.drawText(pageLabel, width / 2f, height - 9f * d, headerPaint)
    }
}
