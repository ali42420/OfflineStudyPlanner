package com.example.offlinestudyplanner.data.remote

import kotlinx.serialization.Serializable
import retrofit2.http.GET

@Serializable
data class QuoteResponse(
    val content: String,
    val author: String
)

interface QuoteApiService {
    @GET("random")
    suspend fun getRandomQuote(): QuoteResponse
}