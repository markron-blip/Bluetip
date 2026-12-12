package com.example.domain

import com.example.data.model.MediaType
import com.example.data.model.Post

enum class AnalyticsTimeframe(
    val label: String,
    val windowDays: Long?
) {
    LAST_7_DAYS("7 days", 7L),
    LAST_28_DAYS("28 days", 28L),
    ALL_TIME("All time", null)
}

data class VideoAnalyticsItem(
    val post: Post,
    val views: Long,
    val likes: Long,
    val comments: Long,
    val engagementRatePercent: Double
)

data class CategoryInsight(
    val category: String,
    val postsCount: Int,
    val totalViews: Long,
    val totalLikes: Long,
    val viewSharePercent: Double
)

data class CreatorAnalyticsSummary(
    val timeframe: AnalyticsTimeframe,
    val totalPosts: Int,
    val reelsCount: Int,
    val photosCount: Int,
    val totalViews: Long,
    val totalLikes: Long,
    val totalComments: Long,
    val engagementRatePercent: Double,
    val avgViewsPerPost: Long,
    val followersCount: Long,
    val followingCount: Int,
    val topVideos: List<VideoAnalyticsItem>,
    val categoryInsights: List<CategoryInsight>
)

object CreatorAnalyticsEngine {

    fun compute(
        posts: List<Post>,
        followersCount: Long,
        followingCount: Int,
        timeframe: AnalyticsTimeframe,
        nowSeconds: Long = System.currentTimeMillis() / 1000L
    ): CreatorAnalyticsSummary {
        val cutoffSeconds = timeframe.windowDays?.let { days ->
            nowSeconds - days * 86_400L
        }

        val filtered = if (cutoffSeconds == null) {
            posts
        } else {
            posts.filter { post ->
                val created = post.createdAt?.seconds
                created == null || created >= cutoffSeconds
            }
        }

        val videoItems = filtered.map { post ->
            val views = post.viewsCount.coerceAtLeast(1L)
            val interactions = post.likesCount + post.commentsCount
            val engagement = (interactions.toDouble() / views.toDouble()) * 100.0
            VideoAnalyticsItem(
                post = post,
                views = post.viewsCount.coerceAtLeast(0L),
                likes = post.likesCount.coerceAtLeast(0L),
                comments = post.commentsCount.coerceAtLeast(0L),
                engagementRatePercent = engagement
            )
        }.sortedWith(
            compareByDescending<VideoAnalyticsItem> { it.views }
                .thenByDescending { it.likes }
                .thenByDescending { it.comments }
        )

        val totalViews = videoItems.sumOf { it.views }
        val totalLikes = videoItems.sumOf { it.likes }
        val totalComments = videoItems.sumOf { it.comments }
        val totalPosts = videoItems.size
        val reelsCount = filtered.count { MediaType.fromWire(it.mediaType) == MediaType.REEL }
        val photosCount = totalPosts - reelsCount

        val overallEngagement = if (totalViews > 0L) {
            ((totalLikes + totalComments).toDouble() / totalViews.toDouble()) * 100.0
        } else {
            0.0
        }
        val avgViews = if (totalPosts > 0) totalViews / totalPosts else 0L

        val safeTotalViewsForShare = totalViews.coerceAtLeast(1L)
        val categories = filtered
            .groupBy { it.category.ifBlank { "General" } }
            .map { (cat, catPosts) ->
                val catViews = catPosts.sumOf { it.viewsCount.coerceAtLeast(0L) }
                val catLikes = catPosts.sumOf { it.likesCount.coerceAtLeast(0L) }
                CategoryInsight(
                    category = cat,
                    postsCount = catPosts.size,
                    totalViews = catViews,
                    totalLikes = catLikes,
                    viewSharePercent = if (totalViews > 0L) {
                        (catViews.toDouble() / safeTotalViewsForShare.toDouble()) * 100.0
                    } else {
                        (catPosts.size.toDouble() / totalPosts.coerceAtLeast(1).toDouble()) * 100.0
                    }
                )
            }
            .sortedByDescending { it.totalViews }

        return CreatorAnalyticsSummary(
            timeframe = timeframe,
            totalPosts = totalPosts,
            reelsCount = reelsCount,
            photosCount = photosCount,
            totalViews = totalViews,
            totalLikes = totalLikes,
            totalComments = totalComments,
            engagementRatePercent = overallEngagement,
            avgViewsPerPost = avgViews,
            followersCount = followersCount.coerceAtLeast(0L),
            followingCount = followingCount.coerceAtLeast(0),
            topVideos = videoItems,
            categoryInsights = categories
        )
    }
}
