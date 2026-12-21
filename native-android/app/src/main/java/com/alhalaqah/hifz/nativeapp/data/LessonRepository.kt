package com.alhalaqah.hifz.nativeapp.data

import androidx.room.withTransaction
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/** Lesson lifecycle with stable startedAt retained when a lesson is ended. */
class LessonRepository(private val db: HifzDatabase) {
    private val dao = db.dao()

    suspend fun start(
        studentId: String,
        mushafId: String,
        categoryId: String,
        categoryName: String,
        categoryLabel: String,
        fromSurah: Int?,
        fromAyah: Int?,
        fromPage: Int?
    ): LessonEntity {
        val now = System.currentTimeMillis()
        val item = LessonEntity(
            id = UUID.randomUUID().toString(),
            studentId = studentId,
            mushafId = mushafId,
            categoryId = categoryId,
            categoryName = categoryName,
            categoryLabel = categoryLabel,
            lessonDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(now)),
            fromSurah = fromSurah,
            fromAyah = fromAyah,
            fromPage = fromPage,
            toSurah = null,
            toAyah = null,
            toPage = null,
            startedAt = now,
            endedAt = null,
            createdAt = now
        )
        dao.putLesson(item)
        return item
    }

    suspend fun finish(
        lessonId: String,
        toSurah: Int?,
        toAyah: Int?,
        toPage: Int?
    ): LessonEntity = db.withTransaction {
        val current = requireNotNull(dao.getLesson(lessonId)) { "Lesson not found" }
        val completed = current.copy(
            toSurah = toSurah,
            toAyah = toAyah,
            toPage = toPage,
            endedAt = System.currentTimeMillis()
        )
        dao.putLesson(completed)
        completed
    }

    suspend fun saveCompleted(item: LessonEntity) {
        require(item.studentId.isNotBlank())
        require(item.mushafId == "madani" || item.mushafId == "indopak")
        require(item.fromPage == null || item.fromPage in 1..610)
        require(item.toPage == null || item.toPage in 1..610)
        dao.putLesson(item)
    }
}
