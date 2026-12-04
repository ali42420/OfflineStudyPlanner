package com.example.offlinestudyplanner.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.offlinestudyplanner.data.local.StudyTaskEntity
import com.example.offlinestudyplanner.data.repository.StudyRepository
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
class StudyViewModel(
    private val repository: StudyRepository
) : ViewModel() {

    private val _isLoading = MutableStateFlow(false)
    private val _lastSyncTime = MutableStateFlow(repository.getLastSyncTime())
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _simulateNetworkError = MutableStateFlow(false)
    private val _simulateServerUpdate = MutableStateFlow(false)
    private val _searchQuery = MutableStateFlow("")
    private val _onlyOpenTasks = MutableStateFlow(false)

    private val debouncedQuery = _searchQuery.debounce(300)

    val uiState: StateFlow<StudyUiState> = combine(
        repository.allCourses,
        repository.allTasks,
        _isLoading,
        _lastSyncTime,
        _errorMessage,
        _simulateNetworkError,
        _simulateServerUpdate,
        _searchQuery,
        debouncedQuery,
        _onlyOpenTasks
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val courses = values[0] as List<com.example.offlinestudyplanner.data.local.CourseEntity>
        @Suppress("UNCHECKED_CAST")
        val tasks = values[1] as List<StudyTaskEntity>
        val isLoading = values[2] as Boolean
        val lastSync = values[3] as String?
        val error = values[4] as String?
        val netErr = values[5] as Boolean
        val srvUpd = values[6] as Boolean
        val rawQuery = values[7] as String
        val query = values[8] as String
        val onlyOpen = values[9] as Boolean

        val filtered = tasks.filter { task ->
            val matchesQuery = query.isBlank() || task.title.contains(query.trim(), ignoreCase = true)
            val matchesOpen = !onlyOpen || !task.isCompleted
            matchesQuery && matchesOpen
        }

        StudyUiState(
            courses = courses,
            allTasks = tasks,
            filteredTasks = filtered,
            isLoading = isLoading,
            lastSyncTime = lastSync,
            errorMessage = error,
            simulateNetworkError = netErr,
            simulateServerUpdate = srvUpd,
            searchQuery = rawQuery,
            onlyOpenTasks = onlyOpen
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StudyUiState(lastSyncTime = repository.getLastSyncTime())
    )

    init {
        // همگام‌سازی خودکار فقط در نصب تازه انجام می‌شود
        if (!repository.hasCompletedInitialSync()) {
            manualSync()
        }
    }

    fun manualSync() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            repository.mockServer.simulateNetworkError = _simulateNetworkError.value
            repository.mockServer.simulateServerUpdate = _simulateServerUpdate.value

            val result = repository.syncCourses()
            result.onSuccess { syncTime ->
                _lastSyncTime.value = syncTime
            }.onFailure { err ->
                _errorMessage.value = err.message ?: "خطا در همگام‌سازی با سرور"
            }
            _isLoading.value = false
        }
    }

    fun setSimulateNetworkError(enabled: Boolean) {
        _simulateNetworkError.value = enabled
        repository.mockServer.simulateNetworkError = enabled
    }

    fun setSimulateServerUpdate(enabled: Boolean) {
        _simulateServerUpdate.value = enabled
        repository.mockServer.simulateServerUpdate = enabled
    }

    fun onSearchQueryChange(newQuery: String) {
        _searchQuery.value = newQuery
    }

    fun onOnlyOpenChange(onlyOpen: Boolean) {
        _onlyOpenTasks.value = onlyOpen
    }

    fun clearError() {
        _errorMessage.value = null
    }

    suspend fun tryAddTask(
        courseId: String,
        courseTitle: String,
        title: String,
        taskType: String,
        priority: String,
        durationMinutes: Int
    ): String? {
        if (title.isBlank()) return "عنوان کار نمی‌تواند خالی باشد."
        if (durationMinutes <= 0) return "مدت زمان باید بیشتر از صفر باشد."
        if (repository.isDuplicateTitleInCourse(courseId, title)) {
            return "عنوان «${title.trim()}» در این درس تکراری است."
        }
        repository.insertTask(
            StudyTaskEntity(
                courseId = courseId,
                title = title.trim(),
                subject = courseTitle,
                taskType = taskType,
                priority = priority,
                durationMinutes = durationMinutes
            )
        )
        return null
    }

    suspend fun tryEditTask(updatedTask: StudyTaskEntity): String? {
        if (updatedTask.title.isBlank()) return "عنوان کار نمی‌تواند خالی باشد."
        if (updatedTask.durationMinutes <= 0) return "مدت زمان باید بیشتر از صفر باشد."
        if (repository.isDuplicateTitleInCourse(updatedTask.courseId, updatedTask.title, updatedTask.id)) {
            return "عنوان «${updatedTask.title.trim()}» در این درس تکراری است."
        }
        repository.updateTask(updatedTask.copy(title = updatedTask.title.trim()))
        return null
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

    fun restoreDeletedTask(task: StudyTaskEntity) {
        viewModelScope.launch {
            // درج مجدد با همان id و createdAt قبلی تا دقیقاً در جای قبلی قرار گیرد
            repository.insertTask(task)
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