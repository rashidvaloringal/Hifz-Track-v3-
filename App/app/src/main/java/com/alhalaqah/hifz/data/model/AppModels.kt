package com.alhalaqah.hifz.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/* ===== Static Quran data read from quran_static.db ===== */
data class PageLine(
    val mushaf: String,
    val page: Int,
    val line: Int,
    val type: String, // "surah_name", "basmallah", "ayah"
    val isCentered: Boolean,
    val start: Int?,
    val end: Int?
)

data class QuranWord(
    val id: Int,
    val surah: Int,
    val ayah: Int,
    val wordNumber: Int,
    val uthmani: String,
    val indopak: String,
    val dkIndopak: String,
    val qpcV1: String,
    val isAyahMarker: Boolean
) {
    val verseKey: String get() = "$surah:$ayah"
}

/* ===== Room Entities (user data) ===== */
@Serializable
@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey val id: String,
    val roll: String = "",
    val name: String,
    val className: String = "",
    val notes: String = "",
    val photoData: String = "",
    val mushafId: String = "madani",
    val defaultCategoryId: String? = "sabaq",
    val createdAt: String = ""
)

@Serializable
@Entity(tableName = "assignments", indices = [Index("studentId")])
data class AssignmentEntity(
    @PrimaryKey val id: String,
    val studentId: String,
    val mushafId: String,
    val primary: Boolean = false
)

@Serializable
@Entity(tableName = "page_states")
data class PageStateEntity(
    @PrimaryKey val id: String, // "${studentId}_${mushafId}"
    val studentId: String,
    val mushafId: String,
    val page: Int = 1,
    val updatedAt: String = ""
)

@Serializable
@Entity(tableName = "lessons", indices = [Index("studentId")])
data class LessonEntity(
    @PrimaryKey val id: String,
    val studentId: String,
    val mushafId: String = "madani",
    val categoryId: String = "sabaq",
    val categoryName: String = "سبق",
    val categoryLabel: String = "New Lesson",
    val lessonDate: String = "",
    val startedDate: String = "",
    val endedDate: String? = null,
    val fromSurah: String = "",
    val fromAyah: Int? = null,
    val fromPage: Int? = null,
    val toSurah: String = "",
    val toAyah: Int? = null,
    val toPage: Int? = null,
    val startedAt: String? = null,
    val endedAt: String? = null,
    val createdAt: String = ""
)

@Serializable
@Entity(tableName = "marks", indices = [Index("studentId", "mushafId", "page")])
data class MarkEntity(
    @PrimaryKey val id: String,
    val studentId: String,
    val mushafId: String,
    val page: Int,
    val wordNumberAll: Int,
    val verseKey: String,
    val type: String, // "underline", "highlight", "ghalat", "tajweed"
    val lessonId: String? = null,
    val createdAt: String = "",
    val updatedAt: String? = null
)

@Serializable
data class DrawPoint(val x: Float, val y: Float)

@Serializable
@Entity(tableName = "drawings", indices = [Index("studentId", "mushafId", "page")])
data class DrawingEntity(
    @PrimaryKey val id: String,
    val side: String, // "right" or "left"
    val studentId: String,
    val mushafId: String,
    val page: Int,
    val erase: Boolean = false,
    val color: String = "#2563eb",
    val width: Float = 3f,
    val pointsJson: String = "[]",
    val createdAt: String = ""
)

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: String = "app",
    val valueJson: String
)

/* ===== Settings Models (exact parity with DEFAULT_SETTINGS) ===== */
@Serializable
data class InstitutionSettings(
    val name: String = "NOORUL HIDAYA HIFZUL QURAN COLLEGE",
    val runBy: String = "Noorul Hidaya Islamic Center",
    val address: String = "",
    val phone: String = "",
    val teacher: String = "",
    val department: String = "Hifz Department"
)

@Serializable
data class ReaderSettings(
    val defaultMushaf: String = "madani",
    val defaultPage: Int = 1,
    val fontScale: Float = 1.18f,
    val zoomScale: Float = 1.0f
)

@Serializable
data class LessonBehaviourSettings(
    val start: String = "optional",
    val end: String = "required",
    val showBracketsForOtherCategories: Boolean = false
)

@Serializable
data class LessonCategory(
    val id: String,
    val name: String,
    val label: String
)

@Serializable
data class ReportSettings(
    val title: String = "HIFZ PROGRESS REPORT",
    val dateFormat: String = "DD-MM-YYYY",
    val teacherSignature: Boolean = true,
    // "modern" uses a spacious 2x2 summary; "classic" keeps four compact tiles in one row.
    val layoutStyle: String = "modern"
)

@Serializable
data class AudioSettings(
    val reciter: String = "Alafasy_128kbps",
    val enabled: Boolean = false
)

@Serializable
data class AppSettings(
    val institution: InstitutionSettings = InstitutionSettings(),
    val reader: ReaderSettings = ReaderSettings(),
    val lesson: LessonBehaviourSettings = LessonBehaviourSettings(),
    val categories: List<LessonCategory> = listOf(
        LessonCategory("sabaq", "سبق", "New Lesson"),
        LessonCategory("juz", "جزء سبق", "Juz"),
        LessonCategory("amokhta", "أموخته سبق", "Old Lesson")
    ),
    val report: ReportSettings = ReportSettings(),
    val audio: AudioSettings = AudioSettings(),
    val language: String = "en",
    val darkMode: Boolean = true
)

/* ===== Backup JSON Payload (100% compatible with legacy Al-Halaqah backups) ===== */
@Serializable
data class BackupDrawingDto(
    val id: String,
    val side: String = "right",
    val studentId: String,
    val mushafId: String,
    val page: Int,
    val erase: Boolean = false,
    val color: String = "#2563eb",
    val width: Float = 3f,
    val points: List<DrawPoint> = emptyList(),
    val createdAt: String = ""
)

@Serializable
data class BackupPayload(
    val app: String = "Al-Halaqah",
    val schemaVersion: Int = 1,
    val exportedAt: String = "",
    val settings: AppSettings? = null,
    val students: List<StudentEntity> = emptyList(),
    val assignments: List<AssignmentEntity> = emptyList(),
    val page_states: List<PageStateEntity> = emptyList(),
    val lessons: List<LessonEntity> = emptyList(),
    val marks: List<MarkEntity> = emptyList(),
    val drawings: List<BackupDrawingDto> = emptyList()
)

sealed class UndoAction {
    data class DeleteMark(val markId: String, val wordId: Int) : UndoAction()
    data class RestoreMark(val mark: MarkEntity) : UndoAction()
}

data class LessonBoundary(
    val surah: String,
    val ayah: Int,
    val page: Int
)

enum class MarkingTool(val id: String, val icon: String, val label: String) {
    UNDERLINE("underline", "_", "Underline"),
    HIGHLIGHT("highlight", "🖍", "Highlight"),
    GHALAT("ghalat", "🔴", "Ghalat"),
    TAJWEED("tajweed", "🟡", "Tajweed"),
    SELECT("select", "👆", "Select"),
    ERASER("eraser", "🧹", "Eraser"),
    PENCIL("pencil", "✏️", "Pencil")
}
