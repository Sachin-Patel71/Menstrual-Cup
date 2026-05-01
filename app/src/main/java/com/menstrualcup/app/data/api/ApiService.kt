package com.menstrualcup.app.data.api

import com.menstrualcup.app.data.model.*
import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    @POST("api/auth/signup")
    suspend fun signup(@Body request: SignupRequest): Response<AuthResponse>

    @PUT("api/auth/update")
    suspend fun updateProfile(
        @Header("Authorization") token: String,
        @Body request: UpdateProfileRequest
    ): Response<AuthResponse>

    

    @GET("https://www.googleapis.com/youtube/v3/search")
    suspend fun searchYouTube(
        @Query("part") part: String = "snippet",
        @Query("q") query: String,
        @Query("type") type: String = "video",
        @Query("maxResults") maxResults: Int = 8,
        @Query("key") apiKey: String
    ): Response<YouTubeSearchResponse>

    
    @GET("api/transcript/{videoId}")
    suspend fun getTranscript(@Path("videoId") videoId: String): Response<TranscriptResponse>

    
    @POST("api/period/log")
    suspend fun logPeriod(
        @Header("Authorization") token: String,
        @Body request: LogPeriodRequest
    ): Response<Unit>

    @POST("api/period/symptom")
    suspend fun logSymptom(
        @Header("Authorization") token: String,
        @Body request: LogSymptomRequest
    ): Response<Unit>

    @GET("api/period/history")
    suspend fun getPeriodHistory(
        @Header("Authorization") token: String
    ): Response<PeriodHistoryResponse>

    @GET("api/period/stats")
    suspend fun getPeriodStats(
        @Header("Authorization") token: String
    ): Response<PeriodStatsResponse>

    @GET("api/period/analysis")
    suspend fun getCycleAnalysis(
        @Header("Authorization") token: String
    ): Response<CycleAnalysisResponse>

    @POST("api/period/end")
    suspend fun endPeriod(
        @Header("Authorization") token: String,
        @Body request: EndPeriodRequest
    ): Response<Unit>

    
    @POST("api/video/compose")
    suspend fun startComposeJob(@Body request: ComposeRequest): Response<ComposeResponse>

    @GET("api/video/status/{jobId}")
    suspend fun getJobStatus(@Path("jobId") jobId: String): Response<JobStatusResponse>

    
    @POST("api/feedback/submit")
    suspend fun submitFeedback(
        @Header("Authorization") token: String,
        @Body request: CupFeedbackRequest
    ): Response<Unit>

    @GET("api/feedback/impact")
    suspend fun getImpact(
        @Header("Authorization") token: String
    ): Response<ImpactResponse>

    @GET("api/feedback/badge")
    suspend fun getBadge(
        @Header("Authorization") token: String
    ): Response<BadgeResponse>

    @GET("api/feedback/history")
    suspend fun getCupFeedbackHistory(
        @Header("Authorization") token: String
    ): Response<CupFeedbackHistoryResponse>

    
    @GET("api/forum/posts")
    suspend fun getForumPosts(
        @Header("Authorization") token: String,
        @Query("category") category: String? = null
    ): Response<ForumPostsResponse>

    @POST("api/forum/post")
    suspend fun createForumPost(
        @Header("Authorization") token: String,
        @Body request: ForumPostRequest
    ): Response<ForumSingleResponse>

    @POST("api/forum/reply/{postId}")
    suspend fun addForumReply(
        @Header("Authorization") token: String,
        @Path("postId") postId: String,
        @Body request: ForumReplyRequest
    ): Response<ForumSingleResponse>

    @DELETE("api/forum/post/{postId}")
    suspend fun deleteForumPost(
        @Header("Authorization") token: String,
        @Path("postId") postId: String
    ): Response<Unit>

    @GET("api/forum/moderator")
    suspend fun getModeratorInfo(
        @Header("Authorization") token: String
    ): Response<ModeratorResponse>
}
