package com.example

import com.example.data.model.Post
import com.example.domain.AnalyticsTimeframe
import com.example.domain.CreatorAnalyticsEngine
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CreatorAnalyticsTest {

    @Test
    fun `compute aggregates views likes comments engagement and category insights`() {
        val nowSec = 1_750_000_000L
        val posts = listOf(
            Post(
                id = "p1",
                authorId = "u1",
                caption = "Neon alley reel",
                category = "Photography",
                mediaType = "REEL",
                viewsCount = 2000L,
                likesCount = 150L,
                commentsCount = 50L,
                createdAt = Timestamp(nowSec - 2 * 86_400L, 0)
            ),
            Post(
                id = "p2",
                authorId = "u1",
                caption = "Alpine ridge sunrise",
                category = "Travel",
                mediaType = "PHOTO",
                viewsCount = 1000L,
                likesCount = 90L,
                commentsCount = 10L,
                createdAt = Timestamp(nowSec - 15 * 86_400L, 0)
            ),
            Post(
                id = "p3",
                authorId = "u1",
                caption = "Old vinyl beat",
                category = "Music",
                mediaType = "REEL",
                viewsCount = 500L,
                likesCount = 20L,
                commentsCount = 5L,
                createdAt = Timestamp(nowSec - 45 * 86_400L, 0)
            )
        )

        val allTime = CreatorAnalyticsEngine.compute(
            posts = posts,
            followersCount = 42L,
            followingCount = 11,
            timeframe = AnalyticsTimeframe.ALL_TIME,
            nowSeconds = nowSec
        )
        assertEquals(3, allTime.totalPosts)
        assertEquals(2, allTime.reelsCount)
        assertEquals(1, allTime.photosCount)
        assertEquals(3500L, allTime.totalViews)
        assertEquals(260L, allTime.totalLikes)
        assertEquals(65L, allTime.totalComments)
        assertEquals(42L, allTime.followersCount)
        assertEquals(11, allTime.followingCount)
        assertEquals("p1", allTime.topVideos.first().post.id)
        assertEquals(3, allTime.categoryInsights.size)
        assertTrue(allTime.engagementRatePercent in 9.0..9.5)

        val last7 = CreatorAnalyticsEngine.compute(
            posts = posts,
            followersCount = 42L,
            followingCount = 11,
            timeframe = AnalyticsTimeframe.LAST_7_DAYS,
            nowSeconds = nowSec
        )
        assertEquals(1, last7.totalPosts)
        assertEquals(2000L, last7.totalViews)

        val last28 = CreatorAnalyticsEngine.compute(
            posts = posts,
            followersCount = 42L,
            followingCount = 11,
            timeframe = AnalyticsTimeframe.LAST_28_DAYS,
            nowSeconds = nowSec
        )
        assertEquals(2, last28.totalPosts)
        assertEquals(3000L, last28.totalViews)
    }

    @Test
    fun `compute handles empty post list gracefully`() {
        val empty = CreatorAnalyticsEngine.compute(
            posts = emptyList(),
            followersCount = 0L,
            followingCount = 0,
            timeframe = AnalyticsTimeframe.ALL_TIME
        )
        assertEquals(0, empty.totalPosts)
        assertEquals(0L, empty.totalViews)
        assertEquals(0.0, empty.engagementRatePercent, 0.001)
        assertTrue(empty.topVideos.isEmpty())
        assertTrue(empty.categoryInsights.isEmpty())
    }
}
