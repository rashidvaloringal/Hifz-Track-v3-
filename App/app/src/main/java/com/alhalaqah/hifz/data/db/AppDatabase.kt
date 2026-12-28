package com.alhalaqah.hifz.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.alhalaqah.hifz.data.model.AssignmentEntity
import com.alhalaqah.hifz.data.model.DrawingEntity
import com.alhalaqah.hifz.data.model.LessonEntity
import com.alhalaqah.hifz.data.model.MarkEntity
import com.alhalaqah.hifz.data.model.PageStateEntity
import com.alhalaqah.hifz.data.model.SettingsEntity
import com.alhalaqah.hifz.data.model.StudentEntity

@Database(
    entities = [
        StudentEntity::class,
        AssignmentEntity::class,
        PageStateEntity::class,
        LessonEntity::class,
        MarkEntity::class,
        DrawingEntity::class,
        SettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun studentDao(): StudentDao
    abstract fun assignmentDao(): AssignmentDao
    abstract fun pageStateDao(): PageStateDao
    abstract fun lessonDao(): LessonDao
    abstract fun markDao(): MarkDao
    abstract fun drawingDao(): DrawingDao
    abstract fun settingsDao(): SettingsDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "alhalaqah_user.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
