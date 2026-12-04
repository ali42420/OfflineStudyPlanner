package com.example.offlinestudyplanner.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.example.offlinestudyplanner.ui.viewmodel.StudyViewModel

@Composable
fun StudyPlannerApp(viewModel: StudyViewModel) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsState()

    NavHost(navController = navController, startDestination = "courses_list") {
        composable("courses_list") {
            CoursesListScreen(
                courses = uiState.courses,
                allTasksCount = { courseId ->
                    uiState.tasks.count { it.courseId == courseId }
                },
                completedTasksCount = { courseId ->
                    uiState.tasks.count { it.courseId == courseId && it.isCompleted }
                },
                totalMinutes = uiState.totalMinutes,
                completedMinutes = uiState.completedMinutes,
                onRefreshCourses = { viewModel.refreshCourses() },
                onCourseClick = { courseId ->
                    navController.navigate("course_detail/$courseId")
                }
            )
        }

        composable(
            route = "course_detail/{courseId}",
            arguments = listOf(navArgument("courseId") { type = NavType.IntType })
        ) { backStackEntry ->
            val courseId = backStackEntry.arguments?.getInt("courseId") ?: 1
            val course = uiState.courses.find { it.id == courseId }
                ?: CourseEntity(courseId, "درس", "", 3)
            val courseTasks = uiState.tasks.filter { it.courseId == courseId }

            CourseDetailScreen(
                course = course,
                tasks = courseTasks,
                onBack = { navController.popBackStack() },
                onAddTask = { title, type, minutes ->
                    viewModel.addTask(
                        courseId = course.id,
                        title = title,
                        subject = course.title,
                        taskType = type,
                        durationMinutes = minutes
                    )
                },
                onEditTask = { updatedTask ->
                    viewModel.editTask(updatedTask)
                },
                onToggleTask = { task ->
                    viewModel.toggleTaskCompletion(task)
                },
                onDeleteTask = { task ->
                    viewModel.deleteTask(task)
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoursesListScreen(
    courses: List<CourseEntity>,
    allTasksCount: (Int) -> Int,
    completedTasksCount: (Int) -> Int,
    totalMinutes: Int,
    completedMinutes: Int,
    onRefreshCourses: () -> Unit,
    onCourseClick: (Int) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("برنامه‌ریز درسی آفلاین") },
                actions = {
                    IconButton(onClick = onRefreshCourses) {
                        Icon(Icons.Default.Refresh, contentDescription = "دریافت مجدد درس‌ها")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // کارت خلاصه وضعیت کل درس‌ها (به‌روزرسانی خودکار با تغییر کارها)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "مجموع مطالعه انجام‌شده",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$completedMinutes از $totalMinutes دقیقه",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                text = "فهرست درس‌های ترم (برای مدیریت تمرین‌ها کلیک کنید):",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(courses, key = { it.id }) { course ->
                    val total = allTasksCount(course.id)
                    val done = completedTasksCount(course.id)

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
                                    text = course.title,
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
                                    text = "تکالیف و امتحانات: $done از $total انجام شده",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "ورود به درس"
                            )
                        }
                    }
                }
            }
        }
    }
}