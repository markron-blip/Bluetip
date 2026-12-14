package com.example

import com.example.data.model.ChatThread
import com.example.data.model.ChatUtils
import com.example.data.model.PublicProfile
import com.example.data.model.Story
import com.example.data.model.UserProfile
import com.example.domain.StoryTrayBuilder
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatAndStoriesTest {

    @Test
    fun `ChatUtils buildChatId is deterministic regardless of argument order`() {
        val id1 = ChatUtils.buildChatId("user_b", "user_a")
        val id2 = ChatUtils.buildChatId("user_a", "user_b")
        assertEquals("user_a_user_b", id1)
        assertEquals(id1, id2)
    }

    @Test
    fun `ChatUtils resolvePeer returns opposite participant profile`() {
        val thread = ChatThread(
            id = "u1_u2",
            participantIds = listOf("u1", "u2"),
            participantAId = "u1",
            participantAHandle = "alice",
            participantADisplayName = "Alice",
            participantAAvatarKey = "avatar_coral",
            participantBId = "u2",
            participantBHandle = "bob",
            participantBDisplayName = "Bob",
            participantBAvatarKey = "avatar_cyan"
        )

        val peerForU1 = ChatUtils.resolvePeer(thread, "u1")
        assertEquals("u2", peerForU1.userId)
        assertEquals("bob", peerForU1.handle)
        assertEquals("Bob", peerForU1.displayName)

        val peerForU2 = ChatUtils.resolvePeer(thread, "u2")
        assertEquals("u1", peerForU2.userId)
        assertEquals("alice", peerForU2.handle)
        assertEquals("Alice", peerForU2.displayName)
    }

    @Test
    fun `StoryTrayBuilder filters expired stories and prioritizes own story then unviewed creators`() {
        val now = 1_700_000_000_000L
        val myProfile = UserProfile(
            userId = "me",
            handle = "myhandle",
            displayName = "Me Creator",
            avatarKey = "avatar_coral",
            avatarBase64 = "my_custom_b64"
        )
        val publicProfiles = listOf(
            PublicProfile(userId = "c1", handle = "alex", displayName = "Alex", avatarKey = "avatar_cyan"),
            PublicProfile(userId = "c2", handle = "zoe", displayName = "Zoe", avatarKey = "avatar_amber")
        )
        val stories = listOf(
            Story(
                id = "expired_1",
                authorId = "c1",
                authorHandle = "alex",
                expiresAtMillis = now - 10_000L,
                createdAt = Timestamp(100, 0)
            ),
            Story(
                id = "c1_viewed",
                authorId = "c1",
                authorHandle = "alex",
                expiresAtMillis = now + 50_000L,
                createdAt = Timestamp(200, 0)
            ),
            Story(
                id = "c2_unviewed",
                authorId = "c2",
                authorHandle = "zoe",
                expiresAtMillis = now + 50_000L,
                createdAt = Timestamp(210, 0)
            ),
            Story(
                id = "me_story_2",
                authorId = "me",
                authorHandle = "oldhandle",
                expiresAtMillis = now + 50_000L,
                createdAt = Timestamp(220, 0)
            ),
            Story(
                id = "me_story_1",
                authorId = "me",
                authorHandle = "oldhandle",
                expiresAtMillis = now + 50_000L,
                createdAt = Timestamp(190, 0)
            )
        )

        val trays = StoryTrayBuilder.buildTrays(
            stories = stories,
            currentUserId = "me",
            myProfile = myProfile,
            publicProfiles = publicProfiles,
            viewedStoryIds = setOf("c1_viewed", "me_story_1", "me_story_2"),
            nowMillis = now
        )

        assertEquals(3, trays.size)

        // Own story tray comes first, preserves chronological order, uses fresh myProfile fields
        val ownTray = trays[0]
        assertTrue(ownTray.isOwnStory)
        assertEquals("me", ownTray.authorId)
        assertEquals("myhandle", ownTray.authorHandle)
        assertEquals("my_custom_b64", ownTray.authorAvatarBase64)
        assertEquals(listOf("me_story_1", "me_story_2"), ownTray.stories.map { it.id })

        // Unviewed creator comes before viewed creator
        val unviewedTray = trays[1]
        assertEquals("c2", unviewedTray.authorId)
        assertTrue(unviewedTray.hasUnviewed)

        val viewedTray = trays[2]
        assertEquals("c1", viewedTray.authorId)
        assertFalse(viewedTray.hasUnviewed)
        assertEquals(listOf("c1_viewed"), viewedTray.stories.map { it.id })
    }
}
