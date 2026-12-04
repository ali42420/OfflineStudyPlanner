package com.example.offlinestudyplanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.offlinestudyplanner.data.local.AppDatabase
import com.example.offlinestudyplanner.data.remote.MockCourseRetrofit
import com.example.offlinestudyplanner.data.remote.RetrofitInstance
import com.example.offlinestudyplanner.data.repository.StudyRepository
import com.example.offlinestudyplanner.ui.screens.StudyPlannerApp
import com.example.offlinestudyplanner.ui.theme.OfflineStudyPlannerTheme
import com.example.offlinestudyplanner.ui.viewmodel.StudyViewModel
import com.example.offlinestudyplanner.ui.viewmodel.StudyViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getDatabase(applicationContext)
        val repository = StudyRepository(
            courseDao = database.courseDao(),
            studyTaskDao = database.studyTaskDao(),
            courseApiService = MockCourseRetrofit.api,
            quoteApiService = RetrofitInstance.api
        )
        val viewModelFactory = StudyViewModelFactory(repository)

        setContent {
            OfflineStudyPlannerTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        val viewModel: StudyViewModel = viewModel(factory = viewModelFactory)
                        StudyPlannerApp(viewModel = viewModel)
                    }
                }
            }
        }
    }
}