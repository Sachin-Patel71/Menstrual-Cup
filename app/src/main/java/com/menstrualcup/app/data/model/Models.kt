package com.menstrualcup.app.data.model

data class LoginRequest(
    val email: String,
    val password: String
)

data class SignupRequest(
    val name: String,
    val email: String,
    val password: String,
    val age: Int,
    val lastPeriodDate: String,
    val cycleDuration: Int,
    val periodLength: Int = 5
)

data class UpdateProfileRequest(
    val name: String,
    val age: Int,
    val cycleDuration: Int
)

data class AuthResponse(
    val message: String,
    val token: String?,
    val user: User?
)

data class User(
    val id: String? = null,
    val name: String,
    val email: String,
    val age: Int,
    val lastPeriodDate: String,
    val cycleDuration: Int,
    val periodLength: Int = 5
)

data class ErrorResponse(
    val message: String
)


data class YouTubeSearchResponse(
    val items: List<YouTubeItem>?
)

data class YouTubeItem(
    val id: YouTubeVideoId,
    val snippet: YouTubeSnippet
)

data class YouTubeVideoId(
    val videoId: String?
)

data class YouTubeSnippet(
    val title: String,
    val description: String,
    val channelTitle: String,
    val thumbnails: YouTubeThumbnails?
)

data class YouTubeThumbnails(
    val high: YouTubeThumbnail?,
    val medium: YouTubeThumbnail?,
    val default: YouTubeThumbnail?
)

data class YouTubeThumbnail(
    val url: String?
)


data class TranscriptItem(
    val text: String,
    val start: Double,
    val duration: Double
)

data class TranscriptResponse(
    val transcript: List<TranscriptItem>?
)


data class VideoClip(
    val videoId: String,
    val videoTitle: String,
    val thumbnail: String,
    val channelTitle: String,
    val startSeconds: Int,
    val endSeconds: Int,
    val clipText: String,
    val relevanceScore: Int,
    val highlights: List<String> = emptyList()
) {
    val clipUrl: String
        get() = "https://www.youtube.com/watch?v=$videoId&t=$startSeconds"

    val timeRange: String
        get() {
            fun fmt(s: Int) = "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
            return "${fmt(startSeconds)} – ${fmt(endSeconds)}"
        }

    val formattedHighlights: String
        get() = if (highlights.isEmpty()) "" else highlights.joinToString("\n") { "• $it" }
}


data class LogPeriodRequest(
    val startDate: String,
    val expectedDate: String,
    val flow: String = "None",
    val symptoms: List<String> = emptyList()
)

data class LogSymptomRequest(
    val symptom: String
)

data class EndPeriodRequest(
    val endDate: String,
    val usedCup: Boolean = false
)

data class PeriodRecord(
    val _id: String,
    val startDate: String,
    val expectedDate: String,
    val status: String,
    val differenceDays: Int,
    val flow: String? = "None",
    val symptoms: List<String>? = emptyList(),
    val usedCup: Boolean? = false
)

data class PeriodHistoryResponse(
    val history: List<PeriodRecord>
)

data class PeriodStatsResponse(
    val totalPeriods: Int,
    val cupUsedCount: Int,
    val percentage: Int
)

data class CycleAnalysisResponse(
    val avgLength: Int?,
    val variation: String?,
    val status: String,
    val message: String,
    val cycleCount: Int?
)


data class ComposeRequest(
    val query: String,
    val lang: String = "en-US",
    val maxClips: Int = 5,
    val maxDurationSec: Int = 60
)

data class ComposeResponse(
    val jobId: String,
    val status: String
)

data class JobStatusResponse(
    val jobId: String,
    val status: String, 
    val progress: Int,
    val stage: String,
    val error: String? = null
)


data class CupFeedbackRequest(
    val periodId: String? = null,
    val usedCup: Boolean,
    val insertionEase: Int = 0,
    val removalEase: Int = 0,
    val comfortLevel: Int = 0,
    val otherIssues: String = ""
)

data class BadgeResponse(
    val currentBadge: String,
    val consecutiveCupMonths: Int,
    val cupStartDate: String?
)

data class ImpactResponse(
    val cupCycles: Int,
    val padsSaved: Int,
    val plasticSavedKg: Double,
    val moneySavedRs: Double
)

data class CupFeedbackRecord(
    val _id: String,
    val usedCup: Boolean,
    val insertionEase: Int,
    val removalEase: Int,
    val comfortLevel: Int,
    val otherIssues: String?,
    val createdAt: String
)

data class CupFeedbackHistoryResponse(
    val history: List<CupFeedbackRecord>
)


data class ForumPostRequest(
    val question: String,
    val category: String = "General",
    val isAnonymous: Boolean = true
)

data class ForumReplyRequest(
    val text: String,
    val isAnonymous: Boolean = true
)

data class ForumReply(
    val _id: String?,
    val text: String,
    val repliedBy: String?,
    val anonymousName: String,
    val createdAt: String
)

data class ForumPost(
    val _id: String,
    val question: String,
    val askedBy: String?,
    val anonymousName: String,
    val replies: List<ForumReply> = emptyList(),
    val category: String,
    val createdAt: String
)

data class ForumPostsResponse(
    val posts: List<ForumPost>
)

data class ModeratorResponse(
    val email: String,
    val phone: String,
    val hours: String
)

data class ForumSingleResponse(
    val message: String,
    val data: ForumPost
)
