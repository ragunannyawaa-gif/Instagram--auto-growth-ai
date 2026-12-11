package com.ndri.igautogrowth.data

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

interface ApiService {
    @POST("api/auth/exchange")
    suspend fun exchangeCode(@Body req: AuthRequest): AuthResponse

    @GET("api/dashboard/{userId}")
    suspend fun getDashboard(@Path("userId") userId: String): DashboardResponse

    @POST("api/optimization/toggle")
    suspend fun toggleOptimization(@Body req: ToggleRequest): ToggleResponse

    @POST("api/ai/generate")
    suspend fun generateAi(@Body req: AiRequest): AiResponse

    @POST("api/content/schedule")
    suspend fun schedulePost(@Body req: ScheduleRequest): Map<String, Any>

    @POST("api/auth/revoke")
    suspend fun revokeAccess(@Body req: Map<String, String>): Map<String, String>

    companion object {
        private const val BASE_URL = "https://api.domain-anda.com/"
        fun create(): ApiService = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
