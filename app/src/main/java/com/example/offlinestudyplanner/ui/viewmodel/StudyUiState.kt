package com.example.offlinestudyplanner.ui.viewmodel

import com.example.offlinestudyplanner.data.local.CourseEntity
import com.example.offlinestudyplanner.data.local.StudyTaskEntity

data class StudyUiState(
    val courses: List<CourseEntity> = emptyList(),
    val allTasks: List<StudyTaskEntity> = emptyList(),
    val filteredTasks: List<StudyTaskEntity> = emptyList(),
    val isLoading: Boolean = false,
    val lastSyncTime: String? = null,
    val errorMessage: String? = null,
    val simulateNetworkError: Boolean = false,
    val simulateServerUpdate: Boolean = false,
    val searchQuery: String = "",
    val onlyOpenTasks: Boolean = false
)