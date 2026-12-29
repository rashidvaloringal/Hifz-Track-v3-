package com.alhalaqah.hifz.data.pdf

import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Base64
import com.alhalaqah.hifz.data.model.AppSettings
import com.alhalaqah.hifz.data.model.LessonEntity
import com.alhalaqah.hifz.data.model.StudentEntity
import com.alhalaqah.hifz.util.QuranConstants
import java.io.ByteArrayOutputStream

data class ReportSummaryData(
    val lessons: Int,
    val pages: Int,
    val ghalat: Int,
    val tajweed: Int
)

/**
 * Generates an A4 PDF progress report using Android PdfDocument + StaticLayout
 * (properly shapes Arabic, Malayalam, and English text).
 */
object PdfReportGenerator {
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN_L = 42f
    private const val MARGIN_R = 553f
    private const val CONTENT_W = (MARGIN_R - MARGIN_L).toInt()

    fun generate(
        settings: AppSettings,
        student: StudentEntity?,
        periodLabel: String,
        lessons: List<LessonEntity>,
        summary: ReportSummaryData
    ): ByteArray {
        val doc = PdfDocument()
        val out = ByteArrayOutputStream()
        var pageNo = 1
        var page = startPage(doc, pageNo)
        var canvas = page.canvas
        var y = 52f

        val emerald = Color.parseColor("#004D3A")
        val gold = Color.parseColor("#C5A059")
        val dark = Color.parseColor("#1A1A1A")
        val muted = Color.parseColor("#555555")

        try {
            // Header
            y = drawText(canvas, settings.institution.name.ifBlank { "Al-Halaqah" }, y, 17f, emerald, true, Layout.Alignment.ALIGN_CENTER)
            if (settings.institution.runBy.isNotBlank()) {
                y = drawText(canvas, "Run by: ${settings.institution.runBy}", y, 10f, muted, false, Layout.Alignment.ALIGN_CENTER)
            }
            if (settings.institution.department.isNotBlank()) {
                y = drawText(canvas, settings.institution.department, y, 9.5f, muted, false, Layout.Alignment.ALIGN_CENTER)
            }
            y += 4f
            y = drawText(canvas, settings.report.title.ifBlank { "HIFZ PROGRESS REPORT" }, y, 13f, dark, true, Layout.Alignment.ALIGN_CENTER)
            val dividerPaint = Paint().apply { color = gold; strokeWidth = 1.5f }
            canvas.drawLine(MARGIN_L, y + 2f, MARGIN_R, y + 2f, dividerPaint)
            y += 14f

            // Student details: same fields and optional photo as the web report.
            val boxPaint = Paint().apply { color = Color.parseColor("#F7F7F4") }
            val borderPaint = Paint().apply { color = Color.parseColor("#DDDDDD"); style = Paint.Style.STROKE; strokeWidth = 1f }
            canvas.drawRoundRect(MARGIN_L, y, MARGIN_R, y + 104f, 7f, 7f, boxPaint)
            canvas.drawRoundRect(MARGIN_L, y, MARGIN_R, y + 104f, 7f, 7f, borderPaint)
            val mushafName = student?.let { QuranConstants.MUSHAFS[it.mushafId]?.name ?: it.mushafId } ?: "All"
            val photo = student?.photoData?.takeIf { it.contains(",") }?.let { encoded ->
                runCatching {
                    val bytes = Base64.decode(encoded.substringAfter(","), Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }.getOrNull()
            }
            val textLeft = if (photo != null) {
                val dst = android.graphics.RectF(MARGIN_L + 10f, y + 10f, MARGIN_L + 82f, y + 82f)
                canvas.drawBitmap(photo, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                MARGIN_L + 94f
            } else MARGIN_L + 12f
            val textWidth = CONTENT_W - (textLeft - MARGIN_L) - 18f
            drawTextAt(canvas, "Roll No: ${student?.roll?.ifBlank { "-" } ?: "All"}", textLeft, y + 9f, textWidth, 9.5f, dark, true)
            drawTextAt(canvas, "Name: ${student?.name ?: "All Students"}", textLeft, y + 27f, textWidth, 9.5f, dark, false)
            drawTextAt(canvas, "Class: ${student?.className?.ifBlank { "-" } ?: "-"}", textLeft, y + 45f, textWidth, 9.5f, muted, false)
            drawTextAt(canvas, "Mushaf: $mushafName", textLeft, y + 63f, textWidth, 9.5f, muted, false)
            drawTextAt(canvas, "Period: $periodLabel", textLeft, y + 81f, textWidth, 8.5f, muted, false)
            drawTextAt(canvas, "Generated: ${QuranConstants.formatDate(QuranConstants.todayIso(), settings.report.dateFormat)}", textLeft, y + 93f, textWidth, 8f, muted, false)
            y += 116f

            // Web-parity report table: Date + one column per configured lesson category.
            val categories = settings.categories
            val dateWidth = 78f
            val catWidth = (CONTENT_W - dateWidth) / categories.size.coerceAtLeast(1)
            val headerHeight = 38f
            canvas.drawRect(MARGIN_L, y, MARGIN_R, y + headerHeight, Paint().apply { color = emerald })
            drawCellText(canvas, "Date", MARGIN_L, y, dateWidth, headerHeight, 8.5f, Color.WHITE, true)
            categories.forEachIndexed { index, category ->
                val left = MARGIN_L + dateWidth + index * catWidth
                drawCellText(canvas, category.name, left, y + 3f, catWidth, 17f, 10f, Color.WHITE, true)
                drawCellText(canvas, category.label, left, y + 19f, catWidth, 15f, 7.5f, Color.WHITE, false)
            }
            val gridPaint = Paint().apply { color = Color.parseColor("#CCCCCC"); style = Paint.Style.STROKE; strokeWidth = 0.7f }
            canvas.drawRect(MARGIN_L, y, MARGIN_R, y + headerHeight, gridPaint)
            categories.indices.forEach { index ->
                val x = MARGIN_L + dateWidth + index * catWidth
                canvas.drawLine(x, y, x, y + headerHeight, gridPaint)
            }
            y += headerHeight

            val grouped = lessons.groupBy { it.startedDate.ifBlank { it.lessonDate } }.toSortedMap()
            if (grouped.isEmpty()) {
                drawText(canvas, "No records.", y + 10f, 10f, muted, false)
                y += 32f
            } else {
                grouped.forEach { (date, dayLessons) ->
                    // Allocate a complete vertical slot for every lesson entry in the
                    // busiest category on this date. Fixed-height rows caused entries
                    // to overlap whenever a student had multiple lessons in one day.
                    val maxEntries = categories.maxOfOrNull { category ->
                        dayLessons.count { it.categoryId == category.id }
                    }?.coerceAtLeast(1) ?: 1
                    val entryHeight = 82f
                    val rowHeight = maxOf(88f, 12f + maxEntries * entryHeight)
                    if (y + rowHeight > PAGE_H - 48f) {
                        drawFooter(canvas, pageNo)
                        doc.finishPage(page)
                        pageNo++
                        page = startPage(doc, pageNo)
                        canvas = page.canvas
                        y = 52f
                    }
                    canvas.drawRect(MARGIN_L, y, MARGIN_R, y + rowHeight, Paint().apply { color = Color.WHITE })
                    drawCellText(canvas, QuranConstants.formatDate(date, settings.report.dateFormat), MARGIN_L, y, dateWidth, rowHeight, 8.5f, dark, false)
                    categories.forEachIndexed { index, category ->
                        val left = MARGIN_L + dateWidth + index * catWidth
                        val entries = dayLessons.filter { it.categoryId == category.id }
                        if (entries.isEmpty()) {
                            drawCellText(canvas, "—", left, y, catWidth, rowHeight, 9f, muted, false)
                        } else {
                            entries.forEachIndexed { entryIndex, lesson ->
                                val top = y + 5f + entryIndex * entryHeight
                                val from = lesson.fromSurah.ifBlank { "-" } + (lesson.fromAyah?.let { " · $it" } ?: "")
                                val to = if (lesson.endedAt != null) {
                                    lesson.toSurah.ifBlank { "-" } + (lesson.toAyah?.let { " · $it" } ?: "")
                                } else "Not completed"
                                // Give each line its own vertical breathing room. The old
                                // 66pt slot was too tight for Arabic category labels and
                                // caused the From/To entries to visually collide in PDF viewers.
                                drawCellText(canvas, "From", left, top, catWidth, 12f, 7.5f, emerald, true)
                                drawCellText(canvas, from, left, top + 12f, catWidth, 16f, 8.5f, dark, true)
                                drawCellText(canvas, "Page ${lesson.fromPage ?: "-"}", left, top + 28f, catWidth, 12f, 7.5f, emerald, false)
                                drawCellText(canvas, "To", left, top + 40f, catWidth, 12f, 7.5f, emerald, true)
                                drawCellText(canvas, to, left, top + 52f, catWidth, 16f, 8.5f, dark, false)
                                drawCellText(canvas, "Page ${if (lesson.endedAt != null) lesson.toPage ?: "-" else "-"}", left, top + 68f, catWidth, 12f, 7.2f, emerald, false)
                            }
                        }
                    }
                    canvas.drawRect(MARGIN_L, y, MARGIN_R, y + rowHeight, gridPaint)
                    categories.indices.forEach { index ->
                        val x = MARGIN_L + dateWidth + index * catWidth
                        canvas.drawLine(x, y, x, y + rowHeight, gridPaint)
                    }
                    y += rowHeight
                }
            }

            // Summary: use a clear two-column grid so labels remain legible
            // on phone PDF viewers and match the report preview hierarchy.
            if (y + 148f > PAGE_H - 48f) {
                drawFooter(canvas, pageNo)
                doc.finishPage(page)
                pageNo++
                page = startPage(doc, pageNo)
                canvas = page.canvas
                y = 52f
            }
            y += 12f
            y = drawText(canvas, "SUMMARY", y, 12f, emerald, true)
            y += 8f
            val metrics = listOf(
                "LESSONS" to summary.lessons.toString(),
                "PAGES" to summary.pages.toString(),
                "GHALAT" to summary.ghalat.toString(),
                "TAJWEED" to summary.tajweed.toString()
            )
            if (settings.report.layoutStyle == "classic") {
                val tileGap = 6f
                val tileW = (CONTENT_W - tileGap * 3f) / 4f
                metrics.forEachIndexed { i, (label, value) ->
                    val left = MARGIN_L + i * (tileW + tileGap)
                    canvas.drawRoundRect(left, y, left + tileW, y + 48f, 6f, 6f, boxPaint)
                    canvas.drawRoundRect(left, y, left + tileW, y + 48f, 6f, 6f, borderPaint)
                    val vp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = emerald; textSize = 16f; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD
                    }
                    val lp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = muted; textSize = 7.5f; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD
                    }
                    canvas.drawText(value, left + tileW / 2f, y + 23f, vp)
                    canvas.drawText(label, left + tileW / 2f, y + 39f, lp)
                }
                y += 62f
            } else {
                val tileGap = 10f
                val tileW = (CONTENT_W - tileGap) / 2f
                val tileH = 48f
                metrics.forEachIndexed { i, (label, value) ->
                    val col = i % 2
                    val row = i / 2
                    val left = MARGIN_L + col * (tileW + tileGap)
                    val top = y + row * (tileH + 8f)
                    canvas.drawRoundRect(left, top, left + tileW, top + tileH, 7f, 7f, boxPaint)
                    canvas.drawRoundRect(left, top, left + tileW, top + tileH, 7f, 7f, borderPaint)
                    val vp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = emerald; textSize = 18f; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD
                    }
                    val lp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = muted; textSize = 8.5f; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD
                    }
                    canvas.drawText(value, left + tileW / 2f, top + 23f, vp)
                    canvas.drawText(label, left + tileW / 2f, top + 39f, lp)
                }
                y += tileH * 2f + 20f
            }

            // Signature block
            if (settings.report.teacherSignature) {
                val signPaint = Paint().apply { color = muted; strokeWidth = 1f }
                canvas.drawLine(MARGIN_L, y + 20f, MARGIN_L + 190f, y + 20f, signPaint)
                canvas.drawLine(MARGIN_R - 190f, y + 20f, MARGIN_R, y + 20f, signPaint)
                drawText(canvas, "Teacher${settings.institution.teacher.takeIf { it.isNotBlank() }?.let { ": $it" } ?: ""}", y + 24f, 9f, muted, false)
                val deptPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = muted; textSize = 9f; textAlign = Paint.Align.RIGHT }
                canvas.drawText(settings.institution.department.ifBlank { "Hifz Department" }, MARGIN_R, y + 33f, deptPaint)
            }

            drawFooter(canvas, pageNo)
            doc.finishPage(page)
            doc.writeTo(out)
            return out.toByteArray()
        } finally {
            doc.close()
        }
    }

    private fun startPage(doc: PdfDocument, number: Int): PdfDocument.Page {
        // Keep the PDF visually consistent with the in-app report preview:
        // no extra app-brand header above the institution's own report heading.
        val info = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, number).create()
        return doc.startPage(info)
    }

    private fun drawTextAt(canvas: Canvas, text: String, x: Float, y: Float, width: Float, sizeSp: Float, color: Int, bold: Boolean) {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = sizeSp
            this.typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
        }
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, tp, width.toInt().coerceAtLeast(1))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(true)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawCellText(canvas: Canvas, text: String, x: Float, y: Float, width: Float, height: Float, sizeSp: Float, color: Int, bold: Boolean) {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = sizeSp
            this.typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
        }
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, tp, (width - 8f).toInt().coerceAtLeast(1))
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(true)
            .build()
        canvas.save()
        canvas.translate(x + 4f, y + ((height - layout.height) / 2f).coerceAtLeast(0f))
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawFooter(canvas: Canvas, number: Int) {
        val line = Paint().apply { color = Color.parseColor("#DDDDDD"); strokeWidth = 0.8f }
        canvas.drawLine(MARGIN_L, PAGE_H - 30f, MARGIN_R, PAGE_H - 30f, line)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#777777"); textSize = 8f; textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Page $number", PAGE_W / 2f, PAGE_H - 16f, p)
    }

    private fun drawText(
        canvas: Canvas,
        text: String,
        y: Float,
        sizeSp: Float,
        color: Int,
        bold: Boolean,
        align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ): Float {
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = sizeSp
            this.typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
        }
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, tp, CONTENT_W)
            .setAlignment(align)
            .setIncludePad(false)
            .build()
        canvas.save()
        canvas.translate(MARGIN_L, y)
        layout.draw(canvas)
        canvas.restore()
        return y + layout.height + 2f
    }
}
