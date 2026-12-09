package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserEntity::class,
        CourseEntity::class,
        MateriEntity::class,
        ProgressEntity::class,
        TaskEntity::class,
        SubmissionEntity::class,
        ExamEntity::class,
        ExamQuestionEntity::class,
        ExamAttemptEntity::class,
        ResultEntity::class,
        ThreadEntity::class,
        ReplyEntity::class,
        AnnouncementEntity::class,
        PendingActionEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
abstract class YahidaDatabase : RoomDatabase() {
    abstract fun yahidaDao(): YahidaDao

    companion object {
        @Volatile
        private var INSTANCE: YahidaDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE courses ADD COLUMN isActive INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE materi ADD COLUMN slideUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE materi ADD COLUMN imageUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE materi ADD COLUMN audioUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE materi ADD COLUMN isActive INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE exams ADD COLUMN isActive INTEGER NOT NULL DEFAULT 1")
            }
        }

        fun getInstance(context: Context): YahidaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    YahidaDatabase::class.java,
                    "yahida_lms.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
