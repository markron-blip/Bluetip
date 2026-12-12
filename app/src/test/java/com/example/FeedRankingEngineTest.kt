package com.example

import com.example.data.model.FeedMode
import com.example.data.model.LikedPostRef
import com.example.data.model.Post
import com.example.domain.FeedRankingEngine
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class FeedRankingEngineTest {

    @Test
    fun `for you feed prioritizes matching interests and liked affinity`() {
        val now = 1_700_000_000_000L
        val recentTs = Timestamp(Date(now - 600_000L))

        val genericPost = Post(
            id = "p_generic",
            authorId = "u1",
            category = "Comedy",
            tags = listOf("Funny"),
            likesCount = 15L,
            commentsCount = 2L,
            viewsCount = 100L,
            createdAt = recentTs
        )
        val interestPost = Post(
            id = "p_photo",
            authorId = "u2",
            category = "Photography",
            tags = listOf("Neon", "Street"),
            likesCount = 15L,
            commentsCount = 2L,
            viewsCount = 100L,
            createdAt = recentTs
        )

        val likedRefs = listOf(
            LikedPostRef(
                userId = "me",
                postId = "prev_photo",
                category = "Photography",
                tags = listOf("Neon")
            )
        )

        val ranked = FeedRankingEngine.rankPosts(
            posts = listOf(genericPost, interestPost),
            userInterests = listOf("Photography"),
            likedRefs = likedRefs,
            savedPostIds = emptySet(),
            followingIds = emptySet(),
            mode = FeedMode.FOR_YOU,
            nowMillis = now
        )

        assertEquals("p_photo", ranked.first().post.id)
        assertTrue(ranked.first().interestScore > 0.0)
        assertTrue(ranked.first().likeBoostScore > 0.0)
    }

    @Test
    fun `trending feed ranks higher-liked posts above lower-liked posts`() {
        val now = 1_700_000_000_000L
        val recentTs = Timestamp(Date(now - 600_000L))

        val lowLikes = Post(id = "low", likesCount = 5L, createdAt = recentTs)
        val highLikes = Post(id = "high", likesCount = 240L, createdAt = recentTs)

        val ranked = FeedRankingEngine.rankPosts(
            posts = listOf(lowLikes, highLikes),
            userInterests = emptyList(),
            likedRefs = emptyList(),
            savedPostIds = emptySet(),
            followingIds = emptySet(),
            mode = FeedMode.TRENDING,
            nowMillis = now
        )

        assertEquals("high", ranked.first().post.id)
    }
}
