package com.example.offlinestudyplanner.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [StudyTaskEntity::class, CourseEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun studyTaskDao(): StudyTaskDao
    abstract fun courseDao(): CourseDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `courses` (
                        `id` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `instructor` TEXT NOT NULL,
                        `credits` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("ALTER TABLE `study_tasks` ADD COLUMN `courseId` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `study_tasks` ADD COLUMN `taskType` TEXT NOT NULL DEFAULT 'تمرین'")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // تمام کارهایی که پیش از مهاجرت ثبت شده بودند اولویت «عادی» می‌گیرند
                db.execSQL("ALTER TABLE `study_tasks` ADD COLUMN `priority` TEXT NOT NULL DEFAULT 'عادی'")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "offline_study_planner_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}