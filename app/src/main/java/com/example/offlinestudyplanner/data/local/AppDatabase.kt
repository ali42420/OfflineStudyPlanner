package com.example.offlinestudyplanner.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [StudyTaskEntity::class, CourseEntity::class],
    version = 4,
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
                db.execSQL("ALTER TABLE `study_tasks` ADD COLUMN `priority` TEXT NOT NULL DEFAULT 'عادی'")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `courses`")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `courses` (
                        `id` TEXT NOT NULL,
                        `code` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `instructor` TEXT NOT NULL,
                        `credits` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `study_tasks_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `courseId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `subject` TEXT NOT NULL,
                        `taskType` TEXT NOT NULL,
                        `priority` TEXT NOT NULL,
                        `durationMinutes` INTEGER NOT NULL,
                        `isCompleted` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `study_tasks_new` (`id`, `courseId`, `title`, `subject`, `taskType`, `priority`, `durationMinutes`, `isCompleted`, `createdAt`)
                    SELECT `id`,
                           CASE `courseId`
                               WHEN 1 THEN 'DB-310'
                               WHEN 2 THEN 'SE-320'
                               WHEN 3 THEN 'OS-330'
                               ELSE 'DB-310'
                           END,
                           `title`, `subject`, `taskType`, `priority`, `durationMinutes`, `isCompleted`, `createdAt`
                    FROM `study_tasks`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `study_tasks`")
                db.execSQL("ALTER TABLE `study_tasks_new` RENAME TO `study_tasks`")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "offline_study_planner_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}