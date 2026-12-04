package com.example.offlinestudyplanner.data.repository

import com.example.offlinestudyplanner.data.local.StudyTaskDao
import com.example.offlinestudyplanner.data.local.StudyTaskEntity
import com.example.offlinestudyplanner.data.remote.QuoteApiService
import com.example.offlinestudyplanner.data.remote.QuoteResponse
import kotlinx.coroutines.flow.Flow

class StudyRepository(
    private val studyTaskDao: StudyTaskDao,
    private val quoteApiService: QuoteApiService
) {
    val allTasks: Flow<List<StudyTaskEntity>> = studyTaskDao.getAllTasks()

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
        } catch (e: Exception) {
            QuoteResponse(
                content = "موفقیت حاصل جمع تلاش‌های کوچکی است که هر روز تکرار می‌شوند.",
                author = "حالت آفلاین"
            )
        }
    }
}