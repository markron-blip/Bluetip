package com.example.domain

import com.example.data.model.CreatorStoryTray
import com.example.data.model.PublicProfile
import com.example.data.model.Story
import com.example.data.model.UserProfile

object StoryTrayBuilder {

    fun buildTrays(
        stories: List<Story>,
        currentUserId: String,
        myProfile: UserProfile?,
        publicProfiles: List<PublicProfile>,
        viewedStoryIds: Set<String>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<CreatorStoryTray> {
        val activeStories = stories.filter { it.expiresAtMillis > nowMillis }
        if (activeStories.isEmpty()) return emptyList()

        val profileById = publicProfiles.associateBy { it.userId }
        val grouped = activeStories.groupBy { it.authorId }

        val trays = grouped.mapNotNull { (authorId, authorStories) ->
            if (authorId.isBlank()) return@mapNotNull null
            val orderedStories = authorStories.sortedWith(
                compareBy<Story>(
                    { it.createdAt?.seconds ?: Long.MAX_VALUE },
                    { it.expiresAtMillis },
                    { it.id }
                )
            )
            val latest = orderedStories.last()
            val pub = profileById[authorId]
            val isOwn = authorId == currentUserId

            val resolvedHandle = when {
                isOwn && myProfile != null && myProfile.handle.isNotBlank() -> myProfile.handle
                pub != null && pub.handle.isNotBlank() -> pub.handle
                else -> latest.authorHandle
            }
            val resolvedDisplayName = when {
                isOwn && myProfile != null && myProfile.displayName.isNotBlank() -> myProfile.displayName
                pub != null && pub.displayName.isNotBlank() -> pub.displayName
                else -> latest.authorDisplayName.ifBlank { "@$resolvedHandle" }
            }
            val resolvedAvatarKey = when {
                isOwn && myProfile != null -> myProfile.avatarKey
                pub != null -> pub.avatarKey
                else -> latest.authorAvatarKey
            }
            val resolvedAvatarBase64 = when {
                isOwn && myProfile != null && !myProfile.avatarBase64.isNullOrBlank() -> myProfile.avatarBase64
                pub != null && !pub.avatarBase64.isNullOrBlank() -> pub.avatarBase64
                else -> latest.authorAvatarBase64
            }

            CreatorStoryTray(
                authorId = authorId,
                authorHandle = resolvedHandle,
                authorDisplayName = resolvedDisplayName,
                authorAvatarKey = resolvedAvatarKey,
                authorAvatarBase64 = resolvedAvatarBase64,
                stories = orderedStories,
                isOwnStory = isOwn,
                hasUnviewed = orderedStories.any { it.id.isNotBlank() && it.id !in viewedStoryIds }
            )
        }

        return trays.sortedWith(
            compareByDescending<CreatorStoryTray> { it.isOwnStory }
                .thenByDescending { it.hasUnviewed }
                .thenByDescending { it.stories.lastOrNull()?.createdAt?.seconds ?: Long.MAX_VALUE }
        )
    }
}
