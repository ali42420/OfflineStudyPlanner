package com.example.offlinestudyplanner.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyTaskDao {
    @Query("SELECT * FROM study_tasks ORDER BY createdAt ASC, id ASC")
    fun getAllTasks(): Flow<List<StudyTaskEntity>>

    @Query("SELECT COUNT(*) FROM study_tasks WHERE courseId = :courseId AND LOWER(TRIM(title)) = LOWER(TRIM(:title)) AND id != :excludeTaskId")
    suspend fun countDuplicateTitleInCourse(courseId: String, title: String, excludeTaskId: Int = -1): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: StudyTaskEntity)

    @Update
    suspend fun updateTask(task: StudyTaskEntity)

    @Delete
    suspend fun deleteTask(task: StudyTaskEntity)
}