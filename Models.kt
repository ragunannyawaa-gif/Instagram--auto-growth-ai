package com.ndri.igautogrowth.data

data class AuthRequest(val code: String, val redirectUri: String)
data class AuthResponse(val user: UserInfo, val profile: IgProfile, val error: String?)
data class UserInfo(val id: String, val ig_user_id: String, val username: String, val is_optimization_active: Boolean)
data class IgProfile(
    val id: String,
    val username: String,
    val profile_picture_url: String?,
    val followers_count: Int,
    val follows_count: Int,
    val media_count: Int
)
data class DashboardResponse(
    val profile: IgProfile,
    val metrics: MetricsData,
    val recentMedia: List<MediaItem>,
    val growthHistory: List<GrowthPoint>,
    val isOptimizationActive: Boolean
)
data class MetricsData(val totalLikes: Int, val totalComments: Int, val totalInteractions: Int, val engagementRate: Double)
data class MediaItem(val id: String, val caption: String?, val media_url: String?, val permalink: String, val like_count: Int, val comments_count: Int)
data class GrowthPoint(val followers_count: Int, val engagement_rate: Double, val recorded_at: String)
data class ToggleRequest(val userId: String, val active: Boolean)
data class ToggleResponse(val isOptimizationActive: Boolean)
data class AiRequest(val type: String, val niche: String, val topic: String = "", val recentCaptions: List<String> = emptyList())
data class AiResponse(val captions: List<String>?, val hashtags: List<String>?, val bestTimes: List<String>?, val dailyIdeas: List<String>?, val targetCommunities: List<String>?)
data class ScheduleRequest(val userId: String, val imageUrl: String, val caption: String, val hashtags: String, val scheduledTime: String)
