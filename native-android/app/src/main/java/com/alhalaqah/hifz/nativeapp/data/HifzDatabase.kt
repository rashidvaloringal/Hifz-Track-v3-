package com.alhalaqah.hifz.nativeapp.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey val id: String,
    val roll: String = "",
    val name: String,
    val className: String = "",
    val notes: String = "",
    val mushafId: String = "madani",
    val defaultCategoryId: String = "sabaq",
    val createdAt: Long
)

@Entity(tableName = "assignments", indices = [Index("studentId")])
data class AssignmentEntity(
    @PrimaryKey val id: String,
    val studentId: String,
    val mushafId: String,
    val primary: Boolean = false
)

@Entity(tableName = "page_states", indices = [Index(value = ["studentId", "mushafId"], unique = true)])
data class PageStateEntity(
    @PrimaryKey val id: String,
    val studentId: String,
    val mushafId: String,
    val page: Int
)

@Entity(tableName = "lessons", indices = [Index("studentId"), Index("lessonDate")])
data class LessonEntity(
    @PrimaryKey val id: String,
    val studentId: String,
    val mushafId: String,
    val categoryId: String,
    val categoryName: String,
    val categoryLabel: String,
    val lessonDate: String,
    val fromSurah: Int?,
    val fromAyah: Int?,
    val fromPage: Int?,
    val toSurah: Int?,
    val toAyah: Int?,
    val toPage: Int?,
    val startedAt: Long?,
    val endedAt: Long?,
    val createdAt: Long
)

@Entity(tableName = "marks", indices = [Index("studentId"), Index("lessonId"), Index(value = ["studentId", "mushafId", "page"])])
data class MarkEntity(
    @PrimaryKey val id: String,
    val studentId: String,
    val mushafId: String,
    val page: Int,
    val wordNumberAll: Int,
    val verseKey: String,
    val type: String,
    val lessonId: String?,
    val createdAt: Long,
    val updatedAt: Long? = null
)

@Entity(tableName = "drawings", indices = [Index(value = ["studentId", "mushafId", "page"])])
data class DrawingEntity(
    @PrimaryKey val id: String,
    val side: String,
    val studentId: String,
    val mushafId: String,
    val page: Int,
    val erase: Boolean,
    val color: Int,
    val width: Float,
    /** Compact JSON array of normalized canvas points; preserves tablet/phone scaling. */
    val pointsJson: String,
    val createdAt: Long
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: String = "app",
    /** Versioned JSON retains the legacy settings object without losing unknown future fields. */
    val valueJson: String
)

@Dao
interface HifzDao {
    @Query("SELECT * FROM students ORDER BY roll, name")
    suspend fun allStudents(): List<StudentEntity>

    @Query("SELECT * FROM assignments")
    suspend fun allAssignments(): List<AssignmentEntity>

    @Query("SELECT * FROM page_states")
    suspend fun allPageStates(): List<PageStateEntity>

    @Query("SELECT * FROM lessons ORDER BY lessonDate, createdAt")
    suspend fun allLessons(): List<LessonEntity>

    @Query("SELECT * FROM marks")
    suspend fun allMarks(): List<MarkEntity>

    @Query("SELECT * FROM drawings")
    suspend fun allDrawings(): List<DrawingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putStudents(items: List<StudentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putAssignments(items: List<AssignmentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putPageStates(items: List<PageStateEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putLessons(items: List<LessonEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putMarks(items: List<MarkEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putDrawings(items: List<DrawingEntity>)

    @Query("DELETE FROM students")
    suspend fun clearStudents()
    @Query("DELETE FROM assignments")
    suspend fun clearAssignments()
    @Query("DELETE FROM page_states")
    suspend fun clearPageStates()
    @Query("DELETE FROM lessons")
    suspend fun clearLessons()
    @Query("DELETE FROM marks")
    suspend fun clearMarks()
    @Query("DELETE FROM drawings")
    suspend fun clearDrawings()
    @Query("DELETE FROM app_settings")
    suspend fun clearSettings()

    @Query("SELECT * FROM students ORDER BY roll, name")
    fun observeStudents(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students WHERE id = :id LIMIT 1")
    suspend fun getStudent(id: String): StudentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putStudent(student: StudentEntity)

    @Query("DELETE FROM assignments WHERE studentId = :studentId")
    suspend fun deleteAssignmentsFor(studentId: String)

    @Query("DELETE FROM page_states WHERE studentId = :studentId")
    suspend fun deletePageStatesFor(studentId: String)

    @Query("DELETE FROM lessons WHERE studentId = :studentId")
    suspend fun deleteLessonsFor(studentId: String)

    @Query("DELETE FROM marks WHERE studentId = :studentId")
    suspend fun deleteMarksFor(studentId: String)

    @Query("DELETE FROM drawings WHERE studentId = :studentId")
    suspend fun deleteDrawingsFor(studentId: String)

    @Query("DELETE FROM students WHERE id = :id")
    suspend fun deleteStudent(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putAssignment(item: AssignmentEntity)

    @Query("SELECT * FROM assignments WHERE studentId = :studentId")
    suspend fun assignmentsFor(studentId: String): List<AssignmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putLesson(item: LessonEntity)

    @Query("SELECT * FROM lessons WHERE studentId = :studentId ORDER BY lessonDate DESC, createdAt DESC")
    fun observeLessons(studentId: String): Flow<List<LessonEntity>>

    @Query("SELECT * FROM lessons WHERE id = :id LIMIT 1")
    suspend fun getLesson(id: String): LessonEntity?

    @Query("SELECT * FROM marks WHERE studentId = :studentId AND mushafId = :mushafId AND page = :page")
    suspend fun getMarks(studentId: String, mushafId: String, page: Int): List<MarkEntity>

    @Query("DELETE FROM marks WHERE id = :id")
    suspend fun deleteMark(id: String)

    @Query("DELETE FROM marks WHERE studentId = :studentId AND mushafId = :mushafId AND page = :page")
    suspend fun clearMarksForPage(studentId: String, mushafId: String, page: Int)

    @Query("SELECT * FROM page_states WHERE studentId = :studentId AND mushafId = :mushafId LIMIT 1")
    suspend fun getPageState(studentId: String, mushafId: String): PageStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putPageState(item: PageStateEntity)


    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putMark(item: MarkEntity)

    @Query("SELECT * FROM marks WHERE studentId = :studentId AND mushafId = :mushafId AND page = :page")
    fun observeMarks(studentId: String, mushafId: String, page: Int): Flow<List<MarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putDrawing(item: DrawingEntity)

    @Query("SELECT * FROM drawings WHERE studentId = :studentId AND mushafId = :mushafId AND page = :page ORDER BY createdAt")
    fun observeDrawings(studentId: String, mushafId: String, page: Int): Flow<List<DrawingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSettings(settings: AppSettingsEntity)

    @Query("SELECT * FROM app_settings WHERE id = 'app' LIMIT 1")
    suspend fun getSettings(): AppSettingsEntity?
}

@Database(
    entities = [
        StudentEntity::class, AssignmentEntity::class, PageStateEntity::class,
        LessonEntity::class, MarkEntity::class, DrawingEntity::class, AppSettingsEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class HifzDatabase : RoomDatabase() {
    abstract fun dao(): HifzDao
}
