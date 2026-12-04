package com.example.offlinestudyplanner.ui.viewmodel

import com.example.offlinestudyplanner.data.local.StudyTaskEntity
import com.example.offlinestudyplanner.data.remote.QuoteResponse

data class StudyUiState(
    val tasks: List<StudyTaskEntity> = emptyList(),
    val quote: QuoteResponse = QuoteResponse(
        content = "در حال بارگذاری جمله انگیزشی...",
        author = ""
    ),
    val isLoadingQuote: Boolean = false
) {
    val totalMinutes: Int
        get() = tasks.sumOf { it.durationMinutes }

    val completedMinutes: Int
        get() = tasks.filter { it.isCompleted }.sumOf { it.durationMinutes }
}