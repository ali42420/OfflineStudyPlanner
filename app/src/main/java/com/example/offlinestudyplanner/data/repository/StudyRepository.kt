package com.example.offlinestudyplanner.data.repository

import com.example.offlinestudyplanner.data.local.CourseDao
import com.example.offlinestudyplanner.data.local.CourseEntity
import com.example.offlinestudyplanner.data.local.StudyTaskDao
import com.example.offlinestudyplanner.data.local.StudyTaskEntity
import com.example.offlinestudyplanner.data.remote.CourseApiService
import com.example.offlinestudyplanner.data.remote.QuoteApiService
import com.example.offlinestudyplanner.data.remote.QuoteResponse
import kotlinx.coroutines.flow.Flow

class StudyRepository(
    private val courseDao: CourseDao,
    private val studyTaskDao: StudyTaskDao,
    private val courseApiService: CourseApiService,
    private val quoteApiService: QuoteApiService
) {
    val allCourses: Flow<List<CourseEntity>> = courseDao.getAllCourses()
    val allTasks: Flow<List<StudyTaskEntity>> = studyTaskDao.getAllTasks()

    fun getTasksForCourse(courseId: Int): Flow<List<StudyTaskEntity>> {
        return studyTaskDao.getTasksForCourse(courseId)
    }

    suspend fun syncCoursesFromMockServer() {
        try {
            val remoteCourses = courseApiService.getCourses()
            val entities = remoteCourses.map {
                CourseEntity(
                    id = it.id,
                    title = it.title,
                    instructor = it.instructor,
                    credits = it.credits
                )
            }
            courseDao.insertCourses(entities)
        } catch (_: Exception) {
            // در صورت خطا، داده‌های کش‌شده قبلی در دیتابیس محلی نمایش داده می‌شوند
        }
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

    suspend fun fetchDailyQuote(): QuoteResponse {
        return try {
            quoteApiService.getRandomQuote()
        } catch (_: Exception) {
            QuoteResponse(
                content = "موفقیت حاصل جمع تلاش‌های کوچکی است که هر روز تکرار می‌شوند.",
                author = "حالت آفلاین"
            )
        }
    }
}