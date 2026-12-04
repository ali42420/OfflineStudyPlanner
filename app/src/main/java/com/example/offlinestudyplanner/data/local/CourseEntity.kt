package com.example.offlinestudyplanner.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "courses")
data class CourseEntity(
    @PrimaryKey
    val id: String,
    val code: String,
    val title: String,
    val instructor: String,
    val credits: Int
)