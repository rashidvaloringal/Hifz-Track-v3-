package com.alhalaqah.hifz.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.alhalaqah.hifz.data.db.AppDatabase
import com.alhalaqah.hifz.data.db.QuranStaticDatabase
import com.alhalaqah.hifz.data.model.AppSettings
import com.alhalaqah.hifz.data.model.AssignmentEntity
import com.alhalaqah.hifz.data.model.BackupDrawingDto
import com.alhalaqah.hifz.data.model.BackupPayload
import com.alhalaqah.hifz.data.model.DrawPoint
import com.alhalaqah.hifz.data.model.DrawingEntity
import com.alhalaqah.hifz.data.model.LessonEntity
import com.alhalaqah.hifz.data.model.MarkEntity
import com.alhalaqah.hifz.data.model.PageLine
import com.alhalaqah.hifz.data.model.PageStateEntity
import com.alhalaqah.hifz.data.model.QuranWord
import com.alhalaqah.hifz.data.model.SettingsEntity
import com.alhalaqah.hifz.data.model.StudentEntity
import com.alhalaqah.hifz.data.storage.PersistentStorageManager
import com.alhalaqah.hifz.data.storage.PhotoBackupItem
import com.alhalaqah.hifz.util.QuranConstants
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class HifzRepository(
    context: Context,
    val db: AppDatabase,
    val quranDb: QuranStaticDatabase,
    val storage: PersistentStorageManager
) {
    private val prefs = context.getSharedPreferences("alh_prefs", Context.MODE_PRIVATE)
    val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun getLastStudentId(): String? = prefs.getString("alh_student", null)
    fun setLastStudentId(id: String?) {
        prefs.edit().putString("alh_student", id).apply()
    }

    suspend fun loadSettings(): AppSettings {
        val raw = db.settingsDao().getAppSettings()?.valueJson ?: return AppSettings()
        return runCatching { json.decodeFromString<AppSettings>(raw) }.getOrDefault(AppSettings())
    }

    suspend fun saveSettings(settings: AppSettings) {
        db.settingsDao().save(SettingsEntity("app", json.encodeToString(settings)))
    }

    suspend fun getAllStudents(): List<StudentEntity> = db.studentDao().getAll()
    suspend fun getAllAssignments(): List<AssignmentEntity> = db.assignmentDao().getAll()
    suspend fun getAllLessons(): List<LessonEntity> = db.lessonDao().getAll()
    suspend fun getAllMarks(): List<MarkEntity> = db.markDao().getAll()
    suspend fun getAllDrawings(): List<DrawingEntity> = db.drawingDao().getAll()
    suspend fun getPageState(studentId: String, mushafId: String): PageStateEntity? =
        db.pageStateDao().getById("${studentId}_${mushafId}")

    suspend fun savePageState(studentId: String, mushafId: String, page: Int) {
        db.pageStateDao().upsert(
            PageStateEntity(
                id = "${studentId}_${mushafId}",
                studentId = studentId,
                mushafId = mushafId,
                page = page,
                updatedAt = QuranConstants.nowIso()
            )
        )
    }

    suspend fun saveStudent(student: StudentEntity, secondMushafId: String?) {
        db.withTransaction {
            db.studentDao().upsert(student)
            db.assignmentDao().deleteByStudent(student.id)
            val list = mutableListOf(
                AssignmentEntity("${student.id}_${student.mushafId}", student.id, student.mushafId, true)
            )
            if (!secondMushafId.isNullOrBlank() && secondMushafId != student.mushafId) {
                list.add(AssignmentEntity("${student.id}_${secondMushafId}", student.id, secondMushafId, false))
            }
            db.assignmentDao().upsertAll(list)
        }
    }

    suspend fun deleteStudentCascade(studentId: String) {
        db.withTransaction {
            db.studentDao().deleteById(studentId)
            db.assignmentDao().deleteByStudent(studentId)
            db.pageStateDao().deleteByStudent(studentId)
            db.lessonDao().deleteByStudent(studentId)
            db.markDao().deleteByStudent(studentId)
            db.drawingDao().deleteByStudent(studentId)
        }
    }

    suspend fun getPageData(mushaf: String, page: Int): List<Pair<PageLine, List<QuranWord>>> {
        val lines = quranDb.getPageLines(mushaf, page)
        val map = lines.associateBy { it.line }
        return (1..15).map { n ->
            val line = map[n] ?: PageLine(mushaf, page, n, "empty", false, null, null)
            val words = if (line.type == "ayah" && line.start != null && line.end != null) {
                quranDb.getWordsRange(line.start, line.end)
            } else {
                emptyList()
            }
            line to words
        }
    }

    suspend fun findPageForSurah(mushaf: String, surah: Int): Int =
        quranDb.findPageForAyah(mushaf, surah, 1)

    suspend fun findPageForJuz(mushaf: String, juz: Int): Int {
        val (surah, ayah) = QuranConstants.JUZ_STARTS.getOrElse(juz - 1) { 1 to 1 }
        return quranDb.findPageForAyah(mushaf, surah, ayah)
    }

    suspend fun buildBackupPayload(): BackupPayload {
        val settings = loadSettings()
        val drawings = db.drawingDao().getAll().map { d ->
            val pts = runCatching { json.decodeFromString<List<DrawPoint>>(d.pointsJson) }.getOrDefault(emptyList())
            BackupDrawingDto(
                id = d.id,
                side = d.side,
                studentId = d.studentId,
                mushafId = d.mushafId,
                page = d.page,
                erase = d.erase,
                color = d.color,
                width = d.width,
                points = pts,
                createdAt = d.createdAt
            )
        }
        return BackupPayload(
            app = "Al-Halaqah",
            schemaVersion = 1,
            exportedAt = QuranConstants.nowIso(),
            settings = settings,
            students = db.studentDao().getAll(),
            assignments = db.assignmentDao().getAll(),
            page_states = db.pageStateDao().getAll(),
            lessons = db.lessonDao().getAll(),
            marks = db.markDao().getAll(),
            drawings = drawings
        )
    }

    suspend fun exportBackupJson(): String = json.encodeToString(buildBackupPayload())

    suspend fun backupToSaf(): Result<Int> {
        val payload = buildBackupPayload()
        val raw = json.encodeToString(payload)
        val photos = payload.students
            .filter { it.photoData.isNotBlank() }
            .map { stu ->
                val safeId = stu.id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                PhotoBackupItem("student_$safeId.jpg", stu.photoData)
            }
        return storage.saveBackup(raw, photos)
    }

    suspend fun restoreFromJson(rawJson: String): Result<Unit> = runCatching {
        val payload = json.decodeFromString<BackupPayload>(rawJson)
        require(payload.app == "Al-Halaqah") { "Invalid backup format" }
        db.withTransaction {
            payload.settings?.let { saveSettings(it) }
            db.studentDao().clear()
            db.assignmentDao().clear()
            db.pageStateDao().clear()
            db.lessonDao().clear()
            db.markDao().clear()
            db.drawingDao().clear()

            if (payload.students.isNotEmpty()) db.studentDao().upsertAll(payload.students)
            if (payload.assignments.isNotEmpty()) db.assignmentDao().upsertAll(payload.assignments)
            if (payload.page_states.isNotEmpty()) db.pageStateDao().upsertAll(payload.page_states)
            if (payload.lessons.isNotEmpty()) db.lessonDao().upsertAll(payload.lessons)
            if (payload.marks.isNotEmpty()) db.markDao().upsertAll(payload.marks)
            if (payload.drawings.isNotEmpty()) {
                val entities = payload.drawings.map { d ->
                    DrawingEntity(
                        id = d.id,
                        side = d.side,
                        studentId = d.studentId,
                        mushafId = d.mushafId,
                        page = d.page,
                        erase = d.erase,
                        color = d.color,
                        width = d.width,
                        pointsJson = json.encodeToString(d.points),
                        createdAt = d.createdAt
                    )
                }
                db.drawingDao().upsertAll(entities)
            }
        }
    }

    suspend fun restoreFromSafIfEmpty(): Boolean {
        val students = db.studentDao().getAll()
        val hasRecords = db.lessonDao().getAll().isNotEmpty() ||
            db.markDao().getAll().isNotEmpty() ||
            db.drawingDao().getAll().isNotEmpty()
        val onlyDefault = students.size == 1 && students[0].id == "stu_default" && !hasRecords
        if (students.isNotEmpty() && !onlyDefault) return false
        val backupJson = storage.readLatestBackup() ?: return false
        return restoreFromJson(backupJson).isSuccess
    }
}
