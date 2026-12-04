package com.example.offlinestudyplanner.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.offlinestudyplanner.data.local.StudyTaskEntity
import com.example.offlinestudyplanner.data.repository.StudyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StudyViewModel(
    private val repository: StudyRepository
) : ViewModel() {

    private val _quoteState = MutableStateFlow(StudyUiState().quote)
    private val _isLoadingQuote = MutableStateFlow(false)

    val uiState: StateFlow<StudyUiState> = combine(
        repository.allCourses,
        repository.allTasks,
        _quoteState,
        _isLoadingQuote
    ) { courses, tasks, quote, isLoading ->
        StudyUiState(
            courses = courses,
            tasks = tasks,
            quote = quote,
            isLoadingQuote = isLoading
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StudyUiState()
    )

    init {
        viewModelScope.launch {
            repository.syncCoursesFromMockServer()
        }
        refreshQuote()
    }

    fun refreshCourses() {
        viewModelScope.launch {
            repository.syncCoursesFromMockServer()
        }
    }

    fun refreshQuote() {
        viewModelScope.launch {
            _isLoadingQuote.value = true
            _quoteState.value = repository.fetchDailyQuote()
            _isLoadingQuote.value = false
        }
    }

    fun addTask(
        courseId: Int,
        title: String,
        subject: String,
        taskType: String,
        priority: String,
        durationMinutes: Int
    ) {
        if (title.isBlank() || durationMinutes <= 0) return
        viewModelScope.launch {
            repository.insertTask(
                StudyTaskEntity(
                    courseId = courseId,
                    title = title.trim(),
                    subject = subject.trim(),
                    taskType = taskType,
                    priority = priority,
                    durationMinutes = durationMinutes
                )
            )
        }
    }

    fun editTask(updatedTask: StudyTaskEntity) {
        if (updatedTask.title.isBlank() || updatedTask.durationMinutes <= 0) return
        viewModelScope.launch {
            repository.updateTask(updatedTask)
        }
    }

    fun toggleTaskCompletion(task: StudyTaskEntity) {
        viewModelScope.launch {
            repository.updateTask(task.copy(isCompleted = !task.isCompleted))
        }
    }

    fun deleteTask(task: StudyTaskEntity) {
        viewModelScope.launch {
            repository.deleteTask(task)
        }
    }
}

class StudyViewModelFactory(
    private val repository: StudyRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(StudyViewModel::class.java)) {
            return StudyViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}