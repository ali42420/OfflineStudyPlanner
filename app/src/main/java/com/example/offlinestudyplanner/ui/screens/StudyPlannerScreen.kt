package com.example.offlinestudyplanner.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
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
import androidx.compose.material.icons.filled.KeyboardArrowLeft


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
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowLeft,
                            contentDescription = "ورود",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "برنامه‌ریز درسی آفلاین",
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onManualSync, enabled = !uiState.isLoading) {
                        if (uiState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = "به‌روزرسانی")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == 0) Icons.Filled.Home else Icons.Outlined.Home,
                            contentDescription = "درس‌ها"
                        )
                    },
                    label = { Text("درس‌ها", fontWeight = FontWeight.SemiBold) }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == 1) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                            contentDescription = "کارها"
                        )
                    },
                    label = { Text("کارها", fontWeight = FontWeight.SemiBold) }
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
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "در حال دریافت فهرست درس‌ها...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
    val doneTasks = totalTasks - openTasks
    val overallProgress = if (totalTasks == 0) 0f else doneTasks.toFloat() / totalTasks.toFloat()
    var showServerControls by rememberSaveable { mutableStateOf(true) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // کارت داشبورد بالای صفحه
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "خلاصه وضعیت ترم",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                            )
                            Text(
                                text = "$openTasks کار باز از $totalTasks",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = "${(overallProgress * 100).toInt()}%",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { overallProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f),
                        strokeCap = StrokeCap.Round
                    )

                    Text(
                        text = "آخرین همگام‌سازی: ${uiState.lastSyncTime ?: "هنوز انجام نشده"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    )

                    if (uiState.errorMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = uiState.errorMessage,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // کارت کنترل‌های شبیه‌سازی شبکه و سرور
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "تنظیمات شبیه‌سازی سرور",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        TextButton(onClick = { showServerControls = !showServerControls }) {
                            Text(if (showServerControls) "بستن" else "باز کردن")
                        }
                    }

                    AnimatedVisibility(visible = showServerControls) {
                        Column(modifier = Modifier.padding(bottom = 6.dp)) {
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
            }
        }

        items(uiState.courses, key = { it.id }) { course ->
            val courseTasks = uiState.allTasks.filter { it.courseId == course.id }
            val courseOpen = courseTasks.count { !it.isCompleted }
            val courseTotal = courseTasks.size
            val courseDone = courseTotal - courseOpen
            val courseProgress = if (courseTotal == 0) 0f else courseDone.toFloat() / courseTotal.toFloat()

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onCourseClick(course.id) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = course.code,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = course.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${course.instructor} • ${course.credits} واحد",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "ورود",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$courseOpen کار باز از $courseTotal",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold
                        )
                        LinearProgressIndicator(
                            progress = { courseProgress },
                            modifier = Modifier
                                .width(120.dp)
                                .height(6.dp)
                                .clip(CircleShape),
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.secondaryContainer,
                            strokeCap = StrokeCap.Round
                        )
                    }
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
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "مدیریت یکپارچه کارها",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = "$openCount کار باز از $totalCount",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }

        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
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

        Row(verticalAlignment = Alignment.CenterVertically) {
            FilterChip(
                selected = uiState.onlyOpenTasks,
                onClick = { onOnlyOpenChange(!uiState.onlyOpenTasks) },
                shape = RoundedCornerShape(10.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                ),
                label = { Text("فقط کارهای باز", fontWeight = FontWeight.SemiBold) }
            )
        }

        if (uiState.filteredTasks.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "موردی مطابق جستجو یا فیلتر شما پیدا نشد.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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