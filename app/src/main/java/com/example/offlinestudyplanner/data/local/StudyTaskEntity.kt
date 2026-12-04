package com.example.offlinestudyplanner.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "study_tasks")
data class StudyTaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val courseId: Int = 1,
    val title: String,
    val subject: String,
    val taskType: String = "تمرین",
    val priority: String = "عادی", // کم، عادی، زیاد
    val durationMinutes: Int,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)