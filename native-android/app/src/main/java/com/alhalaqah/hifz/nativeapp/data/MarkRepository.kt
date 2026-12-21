package com.alhalaqah.hifz.nativeapp.data

import androidx.room.withTransaction
import java.util.UUID

enum class MarkType(val legacyValue: String) {
    UNDERLINE("underline"),
    HIGHLIGHT("highlight"),
    GHALAT("ghalat"),
    TAJWEED("tajweed")
}

/** Word-level mark persistence, eraser, page clear, and reversible undo. */
class MarkRepository(private val db: HifzDatabase) {
    private val dao = db.dao()
    private val undo = ArrayDeque<MarkEntity>()

    suspend fun apply(
        studentId: String,
        mushafId: String,
        page: Int,
        wordNumberAll: Int,
        verseKey: String,
        type: MarkType,
        lessonId: String?
    ): MarkEntity {
        require(studentId.isNotBlank())
        require(mushafId == "madani" || mushafId == "indopak")
        require(page in 1..610)
        require(wordNumberAll > 0)
        val existing = dao.getMarks(studentId, mushafId, page)
            .firstOrNull { it.wordNumberAll == wordNumberAll }
        val now = System.currentTimeMillis()
        val mark = MarkEntity(
            id = existing?.id ?: UUID.randomUUID().toString(),
            studentId = studentId,
            mushafId = mushafId,
            page = page,
            wordNumberAll = wordNumberAll,
            verseKey = verseKey,
            type = type.legacyValue,
            lessonId = lessonId,
            createdAt = existing?.createdAt ?: now,
            updatedAt = if (existing == null) null else now
        )
        dao.putMark(mark)
        undo.addLast(mark)
        return mark
    }

    suspend fun eraseWord(studentId: String, mushafId: String, page: Int, wordNumberAll: Int) {
        val existing = dao.getMarks(studentId, mushafId, page)
            .firstOrNull { it.wordNumberAll == wordNumberAll } ?: return
        undo.addLast(existing)
        dao.deleteMark(existing.id)
    }

    suspend fun clearPage(studentId: String, mushafId: String, page: Int) {
        val existing = dao.getMarks(studentId, mushafId, page)
        db.withTransaction {
            existing.forEach { undo.addLast(it) }
            dao.clearMarksForPage(studentId, mushafId, page)
        }
    }

    suspend fun undoLast(): Boolean {
        val previous = undo.removeLastOrNull() ?: return false
        dao.putMark(previous)
        return true
    }
}
