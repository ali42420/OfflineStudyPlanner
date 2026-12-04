package com.example.offlinestudyplanner.data.repository

import android.content.Context
import com.example.offlinestudyplanner.data.local.CourseDao
import com.example.offlinestudyplanner.data.local.CourseEntity
import com.example.offlinestudyplanner.data.local.StudyTaskDao
import com.example.offlinestudyplanner.data.local.StudyTaskEntity
import com.example.offlinestudyplanner.data.remote.MockCourseServer
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StudyRepository(
    context: Context,
    private val courseDao: CourseDao,
    private val studyTaskDao: StudyTaskDao,
    val mockServer: MockCourseServer = MockCourseServer()
) {
    private val prefs = context.getSharedPreferences("sync_prefs", Context.MODE_PRIVATE)

    val allCourses: Flow<List<CourseEntity>> = courseDao.getAllCourses()
    val allTasks: Flow<List<StudyTaskEntity>> = studyTaskDao.getAllTasks()

    fun hasCompletedInitialSync(): Boolean = prefs.getBoolean("initial_sync_done", false)

    fun getLastSyncTime(): String? = prefs.getString("last_sync_time", null)

    suspend fun syncCourses(): Result<String> {
        return try {
            val remoteCourses = mockServer.fetchCourses()
            val entities = remoteCourses.map {
                CourseEntity(
                    id = it.id,
                    code = it.code,
                    title = it.title,
                    instructor = it.instructor,
                    credits = it.credits
                )
            }
            courseDao.insertCourses(entities)
            val now = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            prefs.edit()
                .putBoolean("initial_sync_done", true)
                .putString("last_sync_time", now)
                .apply()
            Result.success(now)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun isDuplicateTitleInCourse(courseId: String, title: String, excludeTaskId: Int = -1): Boolean {
        return studyTaskDao.countDuplicateTitleInCourse(courseId, title, excludeTaskId) > 0
    }

    suspend fun insertTask(task: StudyTaskEntity) {
        studyTaskDao.insertTask(task)
    }

    suspend fun updateTask(task: StudyTaskEntity) {
        studyTaskDao.updateTask(task)
    }

    suspend fun deleteTask(task: StudyTaskEntity) {
        studyTaskDao.deleteTask(task)
    }
}