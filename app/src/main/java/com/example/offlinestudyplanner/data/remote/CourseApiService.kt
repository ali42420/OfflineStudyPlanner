package com.example.offlinestudyplanner.data.remote

import kotlinx.serialization.Serializable
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import kotlinx.serialization.json.Json

@Serializable
data class CourseDto(
    val id: Int,
    val title: String,
    val instructor: String,
    val credits: Int
)

interface CourseApiService {
    @GET("courses")
    suspend fun getCourses(): List<CourseDto>
}

// سرور ساختگی (Mock Server) که پاسخ JSON لیست درس‌ها را شبیه‌سازی می‌کند
class MockCourseInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val mockJson = """
            [
              {"id": 1, "title": "مهندسی نرم‌افزار", "instructor": "دکتر رضایی", "credits": 3},
              {"id": 2, "title": "مدارهای الکتریکی", "instructor": "دکتر کریمی", "credits": 3},
              {"id": 3, "title": "هوش مصنوعی و محاسباتی", "instructor": "دکتر محمدی", "credits": 3},
              {"id": 4, "title": "برنامه‌سازی موبایل (اندروید)", "instructor": "مهندس احمدی", "credits": 2}
            ]
        """.trimIndent()

        return Response.Builder()
            .code(200)
            .message("OK")
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .body(mockJson.toResponseBody("application/json".toMediaType()))
            .build()
    }
}

object MockCourseRetrofit {
    private val json = Json { ignoreUnknownKeys = true }

    private val client = OkHttpClient.Builder()
        .addInterceptor(MockCourseInterceptor())
        .build()

    val api: CourseApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://mock.university.local/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(CourseApiService::class.java)
    }
}