package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class FeedMode {
    FOR_YOU,
    TRENDING,
    FOLLOWING
}

enum class MediaType(val wireValue: String) {
    REEL("REEL"),
    PHOTO("PHOTO");

    companion object {
        fun fromWire(raw: String?): MediaType =
            entries.firstOrNull { it.wireValue == raw } ?: REEL
    }
}

object PulseTopics {
    val allCategories = listOf(
        "Photography",
        "Music",
        "Travel",
        "Food",
        "Streetwear",
        "Tech",
        "Fitness",
        "Art",
        "Comedy",
        "Gaming"
    )
}

enum class AvatarStyle(
    val key: String,
    val label: String,
    val emoji: String
) {
    CORAL("avatar_coral", "Coral Pulse", "🔥"),
    CYAN("avatar_cyan", "Neon Wave", "⚡"),
    AMBER("avatar_amber", "Golden Hour", "✨"),
    VIOLET("avatar_violet", "Prism", "🎧"),
    EMERALD("avatar_emerald", "Trailblazer", "🌿");

    companion object {
        fun fromKey(key: String?): AvatarStyle =
            entries.firstOrNull { it.key == key } ?: CORAL
    }
}

enum class StudioMediaPreset(
    val key: String,
    val title: String,
    val defaultAudio: String,
    val suggestedCategory: String
) {
    NEON_CITY(
        key = "preset:neon_city",
        title = "Midnight Neon Alley",
        defaultAudio = "Tokyo Rain • Synthwave Loop",
        suggestedCategory = "Photography"
    ),
    VINYL_STUDIO(
        key = "preset:vinyl_studio",
        title = "Golden Hour Synth",
        defaultAudio = "Warm Analog 88 BPM • Original",
        suggestedCategory = "Music"
    ),
    ALPINE_RIDGE(
        key = "preset:alpine_ridge",
        title = "Alpine Cloud Ridge",
        defaultAudio = "Summit Dawn • Ambient Mix",
        suggestedCategory = "Travel"
    ),
    ESPRESSO_ART(
        key = "preset:espresso_art",
        title = "Matcha Espresso Pour",
        defaultAudio = "Morning Cafe • Lo-Fi Beat",
        suggestedCategory = "Food"
    );

    companion object {
        fun fromKey(key: String?): StudioMediaPreset? =
            entries.firstOrNull { it.key == key }
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val handle: String = "",
    val displayName: String = "",
    val email: String? = null,
    val bio: String? = null,
    val avatarKey: String? = null,
    val avatarBase64: String? = null,
    val interests: List<String> = emptyList(),
    val postsCount: Long = 0L,
    val totalLikesReceived: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val handle: String = "",
    val displayName: String = "",
    val bio: String? = null,
    val avatarKey: String? = null,
    val avatarBase64: String? = null,
    val interests: List<String> = emptyList(),
    val postsCount: Long = 0L,
    val followersCount: Long = 0L,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class VideoFilterPreset(
    val id: String,
    val label: String
) {
    ORIGINAL("original", "Original"),
    NOIR("noir", "Noir B&W"),
    VIVID("vivid", "Vivid Pop"),
    WARM_SUNSET("warm_sunset", "Warm Glow"),
    CYBER_COOL("cyber_cool", "Cyber Cool")
}

@Keep
@IgnoreExtraProperties
data class Post(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorHandle: String = "",
    val authorDisplayName: String = "",
    val authorAvatarKey: String? = null,
    val caption: String = "",
    val category: String = "Photography",
    val tags: List<String> = emptyList(),
    val mediaType: String = "REEL",
    val mediaKey: String? = null,
    val imageBase64: String? = null,
    val localVideoUri: String? = null,
    val videoDurationMs: Long? = null,
    val audioTrack: String? = null,
    val visibility: String = "public",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val viewsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val postVisibility: String = "public",
    val authorId: String = "",
    val authorHandle: String = "",
    val authorAvatarKey: String? = null,
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LikedPostRef(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    val category: String = "",
    val tags: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedPostRef(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowingRef(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetUserId: String = "",
    val targetHandle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowerRef(
    @DocumentId val id: String = "",
    val userId: String = "",
    val followerUserId: String = "",
    val followerHandle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CreatorLocation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val handle: String = "",
    val displayName: String = "",
    val avatarKey: String? = null,
    val interests: List<String> = emptyList(),
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val cityLabel: String? = null,
    val statusMessage: String? = null,
    val approximateOnly: Boolean = false,
    val sharingLocation: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class RouteTravelMode(
    val apiValue: String,
    val mapsIntentMode: String,
    val label: String
) {
    WALK("WALK", "w", "Walk"),
    DRIVE("DRIVE", "d", "Drive"),
    TWO_WHEELER("TWO_WHEELER", "d", "Moto"),
    TRANSIT("TRANSIT", "r", "Transit")
}

data class RouteStep(
    val instruction: String,
    val distanceMeters: Int
)

data class ComputedRoute(
    val destinationUserId: String,
    val destinationHandle: String,
    val travelMode: RouteTravelMode,
    val distanceMeters: Int,
    val durationSeconds: Long,
    val points: List<Pair<Double, Double>>,
    val steps: List<RouteStep>
)

data class RankedPost(
    val post: Post,
    val totalScore: Double,
    val trendingScore: Double,
    val interestScore: Double,
    val likeBoostScore: Double,
    val matchReason: String,
    val likedByMe: Boolean,
    val savedByMe: Boolean,
    val followingAuthor: Boolean
)
