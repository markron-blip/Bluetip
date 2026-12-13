package com.example

import com.example.data.model.FeedMode
import com.example.data.model.FollowerRef
import com.example.data.model.FollowingRef
import com.example.data.model.LikedPostRef
import com.example.data.model.MediaType
import com.example.data.model.Post
import com.example.domain.FeedRankingEngine
import com.example.ui.components.formatCompactCount
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class SocialFeedAndProfileTest {

    @Test
    fun `following feed shows only followed creators and reflects follow back immediately`() {
        val now = 1_750_000_000_000L
        val ts = Timestamp(Date(now - 300_000L))
        val posts = listOf(
            Post(id = "p_alice", authorId = "alice", authorHandle = "alice_vibes", caption = "Sunset rooftop", likesCount = 20L, createdAt = ts),
            Post(id = "p_bob", authorId = "bob", authorHandle = "bob_beats", caption = "Studio drums", likesCount = 50L, createdAt = ts)
        )

        val beforeFollowBack = FeedRankingEngine.rankPosts(
            posts = posts,
            userInterests = emptyList(),
            likedRefs = emptyList(),
            savedPostIds = emptySet(),
            followingIds = setOf("alice"),
            mode = FeedMode.FOLLOWING,
            nowMillis = now
        )
        assertEquals(listOf("p_alice"), beforeFollowBack.map { it.post.id })

        val afterFollowBack = FeedRankingEngine.rankPosts(
            posts = posts,
            userInterests = emptyList(),
            likedRefs = emptyList(),
            savedPostIds = emptySet(),
            followingIds = setOf("alice", "bob"),
            mode = FeedMode.FOLLOWING,
            nowMillis = now
        )
        assertEquals(2, afterFollowBack.size)
        assertTrue(afterFollowBack.all { it.followingAuthor })
    }

    @Test
    fun `explore filtering supports handle and hashtag prefixes without mutating source list`() {
        val now = 1_750_000_000_000L
        val ts = Timestamp(Date(now - 600_000L))
        val allRanked = FeedRankingEngine.rankPosts(
            posts = listOf(
                Post(
                    id = "p1",
                    authorId = "u1",
                    authorHandle = "neon_maya",
                    caption = "Rainy street walk",
                    category = "Photography",
                    tags = listOf("Street", "Cyberpunk"),
                    mediaType = MediaType.REEL.wireValue,
                    createdAt = ts
                ),
                Post(
                    id = "p2",
                    authorId = "u2",
                    authorHandle = "chef_leo",
                    caption = "Crispy ramen bowl",
                    category = "Food",
                    tags = listOf("Ramen", "Dinner"),
                    mediaType = MediaType.PHOTO.wireValue,
                    createdAt = ts
                )
            ),
            userInterests = emptyList(),
            likedRefs = emptyList(),
            savedPostIds = setOf("p2"),
            followingIds = emptySet(),
            mode = FeedMode.FOR_YOU,
            nowMillis = now
        )

        val handleResults = FeedRankingEngine.filterExplorePosts(allRanked, categoryFilter = null, searchQuery = "@neon_maya")
        assertEquals(listOf("p1"), handleResults.map { it.post.id })

        val tagResults = FeedRankingEngine.filterExplorePosts(allRanked, categoryFilter = null, searchQuery = "#ramen")
        assertEquals(listOf("p2"), tagResults.map { it.post.id })

        val categoryResults = FeedRankingEngine.filterExplorePosts(allRanked, categoryFilter = "Photography", searchQuery = "")
        assertEquals(listOf("p1"), categoryResults.map { it.post.id })

        // Unfiltered source list for Profile / Analytics remains intact
        assertEquals(2, allRanked.size)
        assertFalse(allRanked.first { it.post.id == "p1" }.savedByMe)
        assertTrue(allRanked.first { it.post.id == "p2" }.savedByMe)
    }

    @Test
    fun `follower and following refs resolve ids safely when targetUserId or followerUserId is blank`() {
        val legacyFollower = FollowerRef(id = "doc_follower_1", userId = "me", followerUserId = "", followerHandle = "sam")
        val normalFollower = FollowerRef(id = "doc_follower_2", userId = "me", followerUserId = "uid_2", followerHandle = "zoe")
        val legacyFollowing = FollowingRef(id = "uid_2", userId = "me", targetUserId = "", targetHandle = "zoe")

        val resolvedFollowers = listOf(legacyFollower, normalFollower).map { it.followerUserId.ifBlank { it.id } }
        val resolvedFollowing = setOf(legacyFollowing).map { it.targetUserId.ifBlank { it.id } }.toSet()

        assertEquals(listOf("doc_follower_1", "uid_2"), resolvedFollowers)
        assertFalse("doc_follower_1" in resolvedFollowing) // shows "Follow back"
        assertTrue("uid_2" in resolvedFollowing) // shows "Following"
    }

    @Test
    fun `like affinity and compact counts match social feed expectations`() {
        val now = 1_750_000_000_000L
        val ts = Timestamp(Date(now - 900_000L))
        val musicPost = Post(id = "m1", authorId = "a1", category = "Music", tags = listOf("LoFi"), likesCount = 10L, createdAt = ts)
        val foodPost = Post(id = "f1", authorId = "a2", category = "Food", tags = listOf("Coffee"), likesCount = 10L, createdAt = ts)

        val ranked = FeedRankingEngine.rankPosts(
            posts = listOf(foodPost, musicPost),
            userInterests = emptyList(),
            likedRefs = listOf(LikedPostRef(userId = "me", postId = "m_prev", category = "Music", tags = listOf("LoFi"))),
            savedPostIds = emptySet(),
            followingIds = emptySet(),
            mode = FeedMode.FOR_YOU,
            nowMillis = now
        )
        assertEquals("m1", ranked.first().post.id)
        assertEquals("950", formatCompactCount(950L))
        assertEquals("2.8K", formatCompactCount(2840L))
        assertEquals("1.2M", formatCompactCount(1_200_000L))
    }
}
