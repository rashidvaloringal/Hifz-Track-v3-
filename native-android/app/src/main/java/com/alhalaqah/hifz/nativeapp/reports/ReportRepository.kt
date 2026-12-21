package com.alhalaqah.hifz.nativeapp.reports

import android.content.ContentResolver
import android.net.Uri
import com.alhalaqah.hifz.nativeapp.data.HifzDao
import com.alhalaqah.hifz.nativeapp.data.StudentEntity
import java.text.SimpleDateFormat
import java.util.Locale

data class ReportPeriod(val fromInclusive: String?, val toInclusive: String?) {
    fun includes(date: String): Boolean =
        (fromInclusive == null || date >= fromInclusive) &&
            (toInclusive == null || date <= toInclusive)
}

data class StudentReportBundle(
    val student: StudentEntity,
    val lessons: List<com.alhalaqah.hifz.nativeapp.data.LessonEntity>,
    val marks: List<com.alhalaqah.hifz.nativeapp.data.MarkEntity>
)

/** "All students — separate files" means one create-document destination per student. */
class ReportRepository(private val dao: HifzDao) {
    suspend fun individualReports(period: ReportPeriod): List<StudentReportBundle> {
        val students = dao.allStudents()
        val lessons = dao.allLessons()
        val marks = dao.allMarks()
        return students.map { student ->
            val selectedLessons = lessons.filter { it.studentId == student.id && period.includes(it.lessonDate) }
            val lessonIds = selectedLessons.map { it.id }.toSet()
            val selectedMarks = marks.filter { it.studentId == student.id &&
                (period.fromInclusive == null || it.createdAt >= dateStart(period.fromInclusive)) &&
                (period.toInclusive == null || it.createdAt <= dateEnd(period.toInclusive)) }
            StudentReportBundle(student, selectedLessons, selectedMarks)
        }
    }

    private fun dateStart(date: String): Long = parse(date)
    private fun dateEnd(date: String): Long = parse(date) + 86_399_999L

    private fun parse(date: String): Long =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            .parse(date)?.time ?: throw IllegalArgumentException("Date must be yyyy-MM-dd")
}
