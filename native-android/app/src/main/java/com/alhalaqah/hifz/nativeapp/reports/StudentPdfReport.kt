package com.alhalaqah.hifz.nativeapp.reports

import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.alhalaqah.hifz.nativeapp.data.LessonEntity
import com.alhalaqah.hifz.nativeapp.data.MarkEntity
import java.io.OutputStream

/** Writes an individual A4 progress PDF for one student to a SAF-selected stream. */
object StudentPdfReport {
    fun write(
        output: OutputStream,
        institutionName: String,
        teacherName: String,
        studentName: String,
        roll: String,
        fromDate: String,
        toDate: String,
        lessons: List<LessonEntity>,
        marks: List<MarkEntity>
    ) {
        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 42f
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF242424.toInt()
            textSize = 10.5f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        }
        val heading = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF075B46.toInt()
            textSize = 18f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF8A6A2E.toInt()
            textSize = 11f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        var pageNo = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNo).create())
        var canvas = page.canvas
        var y = 48f
        fun nextPage() {
            pdf.finishPage(page)
            pageNo++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNo).create())
            canvas = page.canvas
            y = 48f
            canvas.drawText(institutionName, margin, y, heading)
            y += 28f
        }
        canvas.drawText(institutionName.ifBlank { "Al-Halaqah — Hifz Quran" }, margin, y, heading)
        y += 30f
        canvas.drawText("HIFZ PROGRESS REPORT", margin, y, sub)
        y += 24f
        canvas.drawText("Student: " + studentName + "    Roll: " + roll, margin, y, body)
        y += 17f
        canvas.drawText("Teacher: " + teacherName, margin, y, body)
        y += 17f
        canvas.drawText("Period: " + fromDate + " — " + toDate, margin, y, body)
        y += 24f
        canvas.drawText("Lesson records (" + lessons.size + ")", margin, y, sub)
        y += 18f
        lessons.sortedWith(compareBy<LessonEntity> { it.lessonDate }.thenBy { it.createdAt }).forEach { lesson ->
            if (y > pageHeight - 65f) nextPage()
            val range = "Pages " + (lesson.fromPage ?: "—") + " to " + (lesson.toPage ?: "—")
            canvas.drawText((lesson.lessonDate + " | " + lesson.categoryLabel + " | " + range).take(100), margin, y, body)
            y += 15f
        }
        if (y > pageHeight - 90f) nextPage()
        y += 10f
        canvas.drawText("Assessment summary", margin, y, sub)
        y += 18f
        val ghalat = marks.count { it.type.equals("ghalat", true) }
        val tajweed = marks.count { it.type.equals("tajweed", true) }
        canvas.drawText("Ghalat marks: " + ghalat + "     Tajweed marks: " + tajweed, margin, y, body)
        y += 28f
        canvas.drawText("Teacher signature: __________________________", margin, y, body)
        pdf.finishPage(page)
        pdf.writeTo(output)
        pdf.close()
        output.flush()
    }
}
