package com.example.domain

import com.example.data.model.FeedMode
import com.example.data.model.LikedPostRef
import com.example.data.model.Post
import com.example.data.model.RankedPost
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Deterministic social feed ranking engine combining:
 * 1. Trending velocity (likes, comments, views with time-decay gravity)
 * 2. Explicit profile interest matching (category & tag overlap)
 * 3. Dynamic like-signal affinity (posts liked by the user boost similar categories & tags)
 */
object FeedRankingEngine {

    fun rankPosts(
        posts: List<Post>,
        userInterests: List<String>,
        likedRefs: List<LikedPostRef>,
        savedPostIds: Set<String>,
        followingIds: Set<String>,
        mode: FeedMode,
        nowMillis: Long = System.currentTimeMillis()
    ): List<RankedPost> {
        val normalizedInterests = userInterests.map { it.trim().lowercase() }.toSet()
        val likedPostIds = likedRefs.map { it.postId }.toSet()

        // Build affinity frequency maps from the user's liked history
        val likedCategoryCounts = mutableMapOf<String, Int>()
        val likedTagCounts = mutableMapOf<String, Int>()
        for (ref in likedRefs) {
            val cat = ref.category.trim().lowercase()
            if (cat.isNotEmpty()) {
                likedCategoryCounts[cat] = (likedCategoryCounts[cat] ?: 0) + 1
            }
            for (tag in ref.tags) {
                val cleanTag = tag.trim().lowercase()
                if (cleanTag.isNotEmpty()) {
                    likedTagCounts[cleanTag] = (likedTagCounts[cleanTag] ?: 0) + 1
                }
            }
        }

        val filtered = when (mode) {
            FeedMode.FOLLOWING -> posts.filter { it.authorId in followingIds }
            FeedMode.FOR_YOU, FeedMode.TRENDING -> posts
        }

        val scored = filtered.map { post ->
            val createdMs = post.createdAt?.toDate()?.time ?: nowMillis
            val ageHours = max(0.0, (nowMillis - createdMs) / 3_600_000.0)

            // 1. Trending score: Likes carry highest engagement weight, decayed gently by age
            val rawEngagement = (post.likesCount * 3.0) +
                (post.commentsCount * 2.0) +
                (post.viewsCount * 0.08)
            val gravity = (ageHours + 2.0).pow(1.15)
            val trendingScore = (rawEngagement / gravity) * 10.0

            // 2. Explicit profile interest score
            val postCategoryLower = post.category.trim().lowercase()
            val postTagsLower = post.tags.map { it.trim().lowercase() }
            val categoryMatched = postCategoryLower in normalizedInterests
            val matchingTagCount = postTagsLower.count { it in normalizedInterests }
            val interestScore = (if (categoryMatched) 26.0 else 0.0) + (matchingTagCount * 10.0)

            // 3. Dynamic Like-based affinity score (liking posts teaches the feed what you love)
            val catLikeCount = likedCategoryCounts[postCategoryLower] ?: 0
            val tagLikeScore = postTagsLower.sumOf { tag ->
                min(3, likedTagCounts[tag] ?: 0) * 4.5
            }
            val likeBoostScore = min(30.0, catLikeCount * 9.0) + min(24.0, tagLikeScore)

            // Slight freshness bump for brand new uploads (< 2 hours)
            val freshnessBonus = if (ageHours < 2.0) (2.0 - ageHours) * 6.0 else 0.0

            // Follow boost in For You
            val followBonus = if (post.authorId in followingIds) 12.0 else 0.0

            val totalScore = when (mode) {
                FeedMode.TRENDING -> trendingScore + freshnessBonus
                FeedMode.FOLLOWING -> (trendingScore * 0.5) + freshnessBonus + (post.createdAt?.seconds?.toDouble()?.div(1_000_000.0) ?: 0.0)
                FeedMode.FOR_YOU -> trendingScore + interestScore + likeBoostScore + freshnessBonus + followBonus
            }

            val reason = buildMatchReason(
                mode = mode,
                category = post.category,
                categoryMatched = categoryMatched,
                likeBoostScore = likeBoostScore,
                trendingScore = trendingScore,
                likesCount = post.likesCount
            )

            RankedPost(
                post = post,
                totalScore = totalScore,
                trendingScore = trendingScore,
                interestScore = interestScore,
                likeBoostScore = likeBoostScore,
                matchReason = reason,
                likedByMe = post.id in likedPostIds,
                savedByMe = post.id in savedPostIds,
                followingAuthor = post.authorId in followingIds
            )
        }

        return scored.sortedByDescending { it.totalScore }
    }

    fun filterExplorePosts(
        rankedPosts: List<RankedPost>,
        categoryFilter: String?,
        searchQuery: String
    ): List<RankedPost> {
        val rawQuery = searchQuery.trim().lowercase()
        val normalizedToken = rawQuery.removePrefix("@").removePrefix("#")
        return rankedPosts.filter { item ->
            val matchesCat = categoryFilter == null || item.post.category.equals(categoryFilter, ignoreCase = true)
            val matchesQuery = rawQuery.isEmpty() ||
                item.post.caption.lowercase().contains(rawQuery) ||
                item.post.authorHandle.lowercase().contains(normalizedToken) ||
                item.post.category.lowercase().contains(normalizedToken) ||
                item.post.tags.any { it.lowercase().contains(normalizedToken) }
            matchesCat && matchesQuery
        }
    }

    private fun buildMatchReason(
        mode: FeedMode,
        category: String,
        categoryMatched: Boolean,
        likeBoostScore: Double,
        trendingScore: Double,
        likesCount: Long
    ): String {
        return when {
            mode == FeedMode.TRENDING -> if (likesCount >= 50) "Hot • $likesCount likes" else "Rising in $category"
            likeBoostScore >= 12.0 -> "Boosted by your likes • $category"
            categoryMatched -> "Matches your interest • $category"
            trendingScore >= 40.0 -> "Trending now • $category"
            else -> "Discover • $category"
        }
    }
}
