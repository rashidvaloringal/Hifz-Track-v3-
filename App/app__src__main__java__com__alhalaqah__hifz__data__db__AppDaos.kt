package com.alhalaqah.hifz.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.alhalaqah.hifz.data.model.AssignmentEntity
import com.alhalaqah.hifz.data.model.DrawingEntity
import com.alhalaqah.hifz.data.model.LessonEntity
import com.alhalaqah.hifz.data.model.MarkEntity
import com.alhalaqah.hifz.data.model.PageStateEntity
import com.alhalaqah.hifz.data.model.SettingsEntity
import com.alhalaqah.hifz.data.model.StudentEntity

@Dao
interface StudentDao {
    @Query("SELECT * FROM students ORDER BY createdAt ASC")
    suspend fun getAll(): List<StudentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(student: StudentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(students: List<StudentEntity>)

    @Query("DELETE FROM students WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM students")
    suspend fun clear()
}

@Dao
interface AssignmentDao {
    @Query("SELECT * FROM assignments")
    suspend fun getAll(): List<AssignmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<AssignmentEntity>)

    @Query("DELETE FROM assignments WHERE studentId = :studentId")
    suspend fun deleteByStudent(studentId: String)

    @Query("DELETE FROM assignments")
    suspend fun clear()
}

@Dao
interface PageStateDao {
    @Query("SELECT * FROM page_states")
    suspend fun getAll(): List<PageStateEntity>

    @Query("SELECT * FROM page_states WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PageStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: PageStateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(states: List<PageStateEntity>)

    @Query("DELETE FROM page_states WHERE studentId = :studentId")
    suspend fun deleteByStudent(studentId: String)

    @Query("DELETE FROM page_states")
    suspend fun clear()
}

@Dao
interface LessonDao {
    @Query("SELECT * FROM lessons ORDER BY lessonDate DESC, createdAt DESC")
    suspend fun getAll(): List<LessonEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(lesson: LessonEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(lessons: List<LessonEntity>)

    @Query("DELETE FROM lessons WHERE studentId = :studentId")
    suspend fun deleteByStudent(studentId: String)

    @Query("DELETE FROM lessons")
    suspend fun clear()
}

@Dao
interface MarkDao {
    @Query("SELECT * FROM marks")
    suspend fun getAll(): List<MarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(mark: MarkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(marks: List<MarkEntity>)

    @Query("DELETE FROM marks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM marks WHERE studentId = :studentId AND mushafId = :mushafId AND page = :page")
    suspend fun clearPage(studentId: String, mushafId: String, page: Int)

    @Query("DELETE FROM marks WHERE studentId = :studentId")
    suspend fun deleteByStudent(studentId: String)

    @Query("DELETE FROM marks")
    suspend fun clear()
}

@Dao
interface DrawingDao {
    @Query("SELECT * FROM drawings")
    suspend fun getAll(): List<DrawingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(drawing: DrawingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(drawings: List<DrawingEntity>)

    @Query("DELETE FROM drawings WHERE studentId = :studentId AND mushafId = :mushafId AND (page = :page1 OR page = :page2)")
    suspend fun clearPages(studentId: String, mushafId: String, page1: Int, page2: Int)

    @Query("DELETE FROM drawings WHERE studentId = :studentId")
    suspend fun deleteByStudent(studentId: String)

    @Query("DELETE FROM drawings")
    suspend fun clear()
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM settings WHERE id = 'app' LIMIT 1")
    suspend fun getAppSettings(): SettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(entity: SettingsEntity)
}
