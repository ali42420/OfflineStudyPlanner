package com.example.offlinestudyplanner.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.offlinestudyplanner.data.local.CourseEntity
import com.example.offlinestudyplanner.data.local.StudyTaskEntity
import com.example.offlinestudyplanner.ui.viewmodel.StudyUiState
import com.example.offlinestudyplanner.ui.viewmodel.StudyViewModel
import kotlinx.coroutines.launch

@Composable
fun StudyPlannerApp(viewModel: StudyViewModel) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsState()

    NavHost(navController = navController, startDestination = "main_tabs") {
        composable("main_tabs") {
            MainTabsScreen(
                uiState = uiState,
                onManualSync = { viewModel.manualSync() },
                onToggleNetworkError = { viewModel.setSimulateNetworkError(it) },
                onToggleServerUpdate = { viewModel.setSimulateServerUpdate(it) },
                onCourseClick = { courseId ->
                    navController.navigate("course_detail/$courseId")
                },
                onSearchChange = { viewModel.onSearchQueryChange(it) },
                onOnlyOpenChange = { viewModel.onOnlyOpenChange(it) },
                onToggleTask = { viewModel.toggleTaskCompletion(it) },
                onTryEditTask = { viewModel.tryEditTask(it) },
                onDeleteTask = { viewModel.deleteTask(it) },
                onRestoreTask = { viewModel.restoreDeletedTask(it) }
            )
        }

        composable(
            route = "course_detail/{courseId}",
            arguments = listOf(navArgument("courseId") { type = NavType.StringType })
        ) { backStackEntry ->
            val courseId = backStackEntry.arguments?.getString("courseId") ?: "DB-310"
            val course = uiState.courses.find { it.id == courseId }
                ?: CourseEntity(courseId, courseId, "درس", "", 3)
            val courseTasks = uiState.allTasks.filter { it.courseId == courseId }

            CourseDetailScreen(
                course = course,
                tasks = courseTasks,
                onBack = { navController.popBackStack() },
                onTryAddTask = { title, type, priority, minutes ->
                    viewModel.tryAddTask(
                        courseId = course.id,
                        courseTitle = course.title,
                        title = title,
                        taskType = type,
                        priority = priority,
                        durationMinutes = minutes
                    )
                },
                onTryEditTask = { updatedTask ->
                    viewModel.tryEditTask(updatedTask)
                },
                onToggleTask = { viewModel.toggleTaskCompletion(it) },
                onDeleteTask = { viewModel.deleteTask(it) },
                onRestoreTask = { viewModel.restoreDeletedTask(it) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainTabsScreen(
    uiState: StudyUiState,
    onManualSync: () -> Unit,
    onToggleNetworkError: (Boolean) -> Unit,
    onToggleServerUpdate: (Boolean) -> Unit,
    onCourseClick: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onOnlyOpenChange: (Boolean) -> Unit,
    onToggleTask: (StudyTaskEntity) -> Unit,
    onTryEditTask: suspend (StudyTaskEntity) -> String?,
    onDeleteTask: (StudyTaskEntity) -> Unit,
    onRestoreTask: (StudyTaskEntity) -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("برنامه‌ریز درسی آفلاین") },
                actions = {
                    IconButton(onClick = onManualSync, enabled = !uiState.isLoading) {
                        Icon(Icons.Default.Refresh, contentDescription = "به‌روزرسانی")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Text("📚") },
                    label = { Text("درس‌ها") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Text("✅") },
                    label = { Text("کارها") }
                )
            }
        }
    ) { innerPadding ->
        if (uiState.isLoading && uiState.courses.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("در حال بارگذاری فهرست درس‌ها...")
                }
            }
        } else {
            when (selectedTab) {
                0 -> CoursesTabContent(
                    modifier = Modifier.padding(innerPadding),
                    uiState = uiState,
                    onToggleNetworkError = onToggleNetworkError,
                    onToggleServerUpdate = onToggleServerUpdate,
                    onCourseClick = onCourseClick
                )
                1 -> TasksTabContent(
                    modifier = Modifier.padding(innerPadding),
                    uiState = uiState,
                    snackbarHostState = snackbarHostState,
                    onSearchChange = onSearchChange,
                    onOnlyOpenChange = onOnlyOpenChange,
                    onToggleTask = onToggleTask,
                    onTryEditTask = onTryEditTask,
                    onDeleteTask = onDeleteTask,
                    onRestoreTask = onRestoreTask
                )
            }
        }
    }
}

@Composable
private fun CoursesTabContent(
    modifier: Modifier = Modifier,
    uiState: StudyUiState,
    onToggleNetworkError: (Boolean) -> Unit,
    onToggleServerUpdate: (Boolean) -> Unit,
    onCourseClick: (String) -> Unit
) {
    val totalTasks = uiState.allTasks.size
    val openTasks = uiState.allTasks.count { !it.isCompleted }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // کارت وضعیت همگام‌سازی و خلاصه کلی
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "وضعیت کل: $openTasks کار باز از $totalTasks",
                            fontWeight = FontWeight.Bold
                        )
                        if (uiState.isLoading) {
                            Text("در حال به‌روزرسانی...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Text(
                        text = "زمان آخرین همگام‌سازی: ${uiState.lastSyncTime ?: "هنوز انجام نشده"}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (uiState.errorMessage != null) {
                        Text(
                            text = "خطا: ${uiState.errorMessage}",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // پنل شبیه‌سازی شرایط سرور و شبکه (برای تست بند ۵)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("خطای شبکه", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = uiState.simulateNetworkError,
                            onCheckedChange = onToggleNetworkError
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("به‌روزرسانی سرور", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = uiState.simulateServerUpdate,
                            onCheckedChange = onToggleServerUpdate
                        )
                    }
                }
            }
        }

        items(uiState.courses, key = { it.id }) { course ->
            val courseTasks = uiState.allTasks.filter { it.courseId == course.id }
            val courseOpen = courseTasks.count { !it.isCompleted }
            val courseTotal = courseTasks.size

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onCourseClick(course.id) },
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${course.code} — ${course.title}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${course.instructor} • ${course.credits} واحد",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "$courseOpen کار باز از $courseTotal",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "باز کردن درس"
                    )
                }
            }
        }
    }
}

@Composable
private fun TasksTabContent(
    modifier: Modifier = Modifier,
    uiState: StudyUiState,
    snackbarHostState: SnackbarHostState,
    onSearchChange: (String) -> Unit,
    onOnlyOpenChange: (Boolean) -> Unit,
    onToggleTask: (StudyTaskEntity) -> Unit,
    onTryEditTask: suspend (StudyTaskEntity) -> String?,
    onDeleteTask: (StudyTaskEntity) -> Unit,
    onRestoreTask: (StudyTaskEntity) -> Unit
) {
    var taskToEdit by remember { mutableStateOf<StudyTaskEntity?>(null) }
    val scope = rememberCoroutineScope()

    val totalCount = uiState.allTasks.size
    val openCount = uiState.allTasks.count { !it.isCompleted }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // خلاصه تب کارها
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("خلاصه کارها:", fontWeight = FontWeight.Bold)
                Text("$openCount کار باز از $totalCount", color = MaterialTheme.colorScheme.primary)
            }
        }

        // کادر جستجو با Debounce و فیلتر «فقط باز»
        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("جستجو در عنوان کارها...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "پاک کردن")
                    }
                }
            },
            singleLine = true
        )

        FilterChip(
            selected = uiState.onlyOpenTasks,
            onClick = { onOnlyOpenChange(!uiState.onlyOpenTasks) },
            label = { Text("فقط باز") }
        )

        if (uiState.filteredTasks.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("موردی برای نمایش وجود ندارد.")
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(uiState.filteredTasks, key = { it.id }) { task ->
                    val courseTitle = uiState.courses.find { it.id == task.courseId }?.title ?: task.subject
                    TaskCardItem(
                        task = task,
                        courseName = courseTitle,
                        onToggle = { onToggleTask(task) },
                        onEdit = { taskToEdit = task },
                        onDelete = {
                            onDeleteTask(task)
                            scope.launch {
                                val result = snackbarHostState.showSnackbar(
                                    message = "«${task.title}» حذف شد.",
                                    actionLabel = "بازگردانی",
                                    duration = SnackbarDuration.Long
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    onRestoreTask(task)
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    taskToEdit?.let { editingTask ->
        val courseTitle = uiState.courses.find { it.id == editingTask.courseId }?.title ?: editingTask.subject
        TaskFormDialog(
            courseTitle = courseTitle,
            existingTask = editingTask,
            onDismiss = { taskToEdit = null },
            onConfirm = { newTitle, newType, newPriority, newMinutes ->
                onTryEditTask(
                    editingTask.copy(
                        title = newTitle,
                        taskType = newType,
                        priority = newPriority,
                        durationMinutes = newMinutes
                    )
                )
            }
        )
    }
}