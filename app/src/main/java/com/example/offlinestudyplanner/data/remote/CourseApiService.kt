package com.example.offlinestudyplanner.data.remote

import kotlinx.coroutines.delay
import java.io.IOException

data class CourseDto(
    val id: String,
    val code: String,
    val title: String,
    val instructor: String,
    val credits: Int
)

class MockCourseServer {
    var simulateNetworkError: Boolean = false
    var simulateServerUpdate: Boolean = false

    suspend fun fetchCourses(): List<CourseDto> {
        delay(1000) // شبیه‌سازی تأخیر شبکه حدود ۱ ثانیه
        if (simulateNetworkError) {
            throw IOException("خطا در اتصال به سرور. لطفاً شبکه را بررسی کنید.")
        }

        val baseCourses = mutableListOf(
            CourseDto(
                id = "DB-310",
                code = "DB-310",
                title = if (simulateServerUpdate) "پایگاه‌داده‌های پیشرفته" else "پایگاه‌داده‌ها",
                instructor = "دکتر رضایی",
                credits = 3
            ),
            CourseDto(
                id = "SE-320",
                code = "SE-320",
                title = "مهندسی نرم‌افزار",
                instructor = "دکتر کریمی",
                credits = 3
            ),
            CourseDto(
                id = "OS-330",
                code = "OS-330",
                title = "سیستم‌های عامل",
                instructor = "دکتر محمدی",
                credits = 3
            ),
            CourseDto(
                id = "CN-335",
                code = "CN-335",
                title = "شبکه‌های کامپیوتری",
                instructor = "مهندس احمدی",
                credits = 3
            )
        )

        if (simulateServerUpdate) {
            baseCourses.add(
                CourseDto(
                    id = "AI-340",
                    code = "AI-340",
                    title = "هوش مصنوعی",
                    instructor = "دکتر علوی",
                    credits = 3
                )
            )
        }

        return baseCourses
    }
}