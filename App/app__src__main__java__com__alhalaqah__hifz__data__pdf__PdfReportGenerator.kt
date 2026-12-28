package com.alhalaqah.hifz.data.pdf

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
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

            // Student metadata box
            val boxPaint = Paint().apply { color = Color.parseColor("#F7F7F4") }
            val borderPaint = Paint().apply { color = Color.parseColor("#DDDDDD"); style = Paint.Style.STROKE; strokeWidth = 1f }
            canvas.drawRoundRect(MARGIN_L, y, MARGIN_R, y + 66f, 6f, 6f, boxPaint)
            canvas.drawRoundRect(MARGIN_L, y, MARGIN_R, y + 66f, 6f, 6f, borderPaint)

            val mushafName = student?.let { QuranConstants.MUSHAFS[it.mushafId]?.name ?: it.mushafId } ?: "All"
            drawText(canvas, "Student: ${student?.name ?: "All Students"}    Roll: ${student?.roll?.ifBlank { "-" } ?: "All"}", y + 8f, 9.5f, dark, true)
            drawText(canvas, "Class: ${student?.className?.ifBlank { "-" } ?: "-"}    Mushaf: $mushafName", y + 26f, 9.5f, muted, false)
            drawText(canvas, "Period: $periodLabel    Generated: ${QuranConstants.formatDate(QuranConstants.todayIso(), settings.report.dateFormat)}", y + 44f, 9.5f, muted, false)
            y += 80f

            // Records header
            y = drawText(canvas, "LESSON RECORDS", y, 11f, emerald, true)
            y += 6f

            if (lessons.isEmpty()) {
                y = drawText(canvas, "No lesson records for this period.", y, 10f, muted, false)
            } else {
                for ((idx, l) in lessons.withIndex()) {
                    if (y + 62f > PAGE_H - 48f) {
                        drawFooter(canvas, pageNo)
                        doc.finishPage(page)
                        pageNo++
                        page = startPage(doc, pageNo)
                        canvas = page.canvas
                        y = 52f
                    }
                    val cardPaint = Paint().apply { color = if (idx % 2 == 0) Color.parseColor("#F5F8F6") else Color.parseColor("#FFFFFF") }
                    canvas.drawRoundRect(MARGIN_L, y, MARGIN_R, y + 54f, 5f, 5f, cardPaint)
                    canvas.drawRoundRect(MARGIN_L, y, MARGIN_R, y + 54f, 5f, 5f, borderPaint)

                    val dateStr = QuranConstants.formatDate(l.startedDate.ifBlank { l.lessonDate }, settings.report.dateFormat)
                    val fromStr = "${l.fromSurah.ifBlank { "-" }}${l.fromAyah?.let { " · $it" } ?: ""} (Page ${l.fromPage ?: "-"})"
                    val toStr = if (l.endedAt != null) {
                        "${l.toSurah.ifBlank { "-" }}${l.toAyah?.let { " · $it" } ?: ""} (Page ${l.toPage ?: "-"})"
                    } else "Not completed"
                    val status = if (l.endedAt != null) "Completed" else "In progress"

                    drawText(canvas, "${idx + 1}. $dateStr  |  ${l.categoryName} (${l.categoryLabel})  —  $status", y + 6f, 9f, emerald, true)
                    drawText(canvas, "From: $fromStr", y + 21f, 8.8f, dark, false)
                    drawText(canvas, "To: $toStr", y + 36f, 8.8f, muted, false)
                    y += 61f
                }
            }

            // Summary block
            if (y + 84f > PAGE_H - 48f) {
                drawFooter(canvas, pageNo)
                doc.finishPage(page)
                pageNo++
                page = startPage(doc, pageNo)
                canvas = page.canvas
                y = 52f
            }
            y += 10f
            y = drawText(canvas, "SUMMARY", y, 11f, emerald, true)
            y += 6f
            val tileW = (MARGIN_R - MARGIN_L - 18f) / 4f
            val metrics = listOf(
                "LESSONS" to summary.lessons.toString(),
                "PAGES" to summary.pages.toString(),
                "GHALAT" to summary.ghalat.toString(),
                "TAJWEED" to summary.tajweed.toString()
            )
            metrics.forEachIndexed { i, (label, value) ->
                val left = MARGIN_L + i * (tileW + 6f)
                canvas.drawRoundRect(left, y, left + tileW, y + 44f, 6f, 6f, boxPaint)
                canvas.drawRoundRect(left, y, left + tileW, y + 44f, 6f, 6f, borderPaint)
                val vp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = emerald; textSize = 15f; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD
                }
                val lp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = muted; textSize = 7.5f; textAlign = Paint.Align.CENTER
                }
                canvas.drawText(value, left + tileW / 2f, y + 21f, vp)
                canvas.drawText(label, left + tileW / 2f, y + 35f, lp)
            }
            y += 62f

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
        val info = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, number).create()
        val page = doc.startPage(info)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#174F3E")
            textSize = 8f
            typeface = Typeface.DEFAULT_BOLD
        }
        page.canvas.drawText("HIFZ TRACK — AL-HALAQAH", MARGIN_L, 24f, p)
        val line = Paint().apply { color = Color.parseColor("#DDDDDD"); strokeWidth = 0.8f }
        page.canvas.drawLine(MARGIN_L, 32f, MARGIN_R, 32f, line)
        return page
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
