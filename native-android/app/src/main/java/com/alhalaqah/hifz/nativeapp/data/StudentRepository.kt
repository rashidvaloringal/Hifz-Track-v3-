package com.alhalaqah.hifz.nativeapp.data

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction

object HifzDatabaseProvider {
    @Volatile private var instance: HifzDatabase? = null

    fun get(context: Context): HifzDatabase =
        instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                HifzDatabase::class.java,
                "alhalaqah_hifz_native.db"
            ).build().also { instance = it }
        }
}

class StudentRepository(private val database: HifzDatabase) {
    private val dao = database.dao()

    fun observeStudents() = dao.observeStudents()

    suspend fun save(student: StudentEntity) = dao.putStudent(student)

    suspend fun removeStudent(studentId: String) {
        database.withTransaction {
            dao.deleteAssignmentsFor(studentId)
            dao.deletePageStatesFor(studentId)
            dao.deleteLessonsFor(studentId)
            dao.deleteMarksFor(studentId)
            dao.deleteDrawingsFor(studentId)
            dao.deleteStudent(studentId)
        }
    }
}
