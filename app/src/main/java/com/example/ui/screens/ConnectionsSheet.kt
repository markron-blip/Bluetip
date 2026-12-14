package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.FollowerRef
import com.example.data.model.FollowingRef
import com.example.data.model.MediaType
import com.example.data.model.PublicProfile
import com.example.data.model.RankedPost
import com.example.data.model.UserProfile
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.PostMediaCanvas
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.SurfaceElevated

enum class ProfileConnectionTab(val title: String) {
    FOLLOWERS("Followers"),
    FOLLOWING("Following"),
    POSTS("Posts"),
    LIKES("Likes")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectionsSheet(
    initialTab: ProfileConnectionTab,
    profile: UserProfile,
    followersRefs: List<FollowerRef>,
    followingRefs: List<FollowingRef>,
    publicProfiles: List<PublicProfile>,
    myPosts: List<RankedPost>,
    likedPosts: List<RankedPost>,
    followersCount: Long,
    followingIds: Set<String>,
    pendingFollowIds: Set<String> = emptySet(),
    followErrorMessage: String? = null,
    onDismissFollowError: () -> Unit = {},
    onDismiss: () -> Unit,
    onToggleFollow: (targetUserId: String, targetHandle: String, currentlyFollowing: Boolean) -> Unit,
    onMessageCreator: (PublicProfile) -> Unit = {},
    onOpenCreatorProfile: (String) -> Unit,
    onOpenPost: (RankedPost) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var searchQuery by remember { mutableStateOf("") }

    val profileById = remember(publicProfiles) {
        publicProfiles.associateBy { it.userId }
    }
    val query = searchQuery.trim().lowercase()
    val totalLikesReceived = remember(myPosts) { myPosts.sumOf { it.post.likesCount } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "@${profile.handle}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${formatCompactCount(followersCount)} followers · ${followingRefs.size} following",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_connections_sheet_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close connections")
                }
            }

            ScrollableTabRow(
                selectedTabIndex = activeTab.ordinal,
                containerColor = Color.Transparent,
                contentColor = PulseCoral,
                edgePadding = 12.dp
            ) {
                ProfileConnectionTab.entries.forEach { tab ->
                    val countText = when (tab) {
                        ProfileConnectionTab.FOLLOWERS -> formatCompactCount(maxOf(followersCount, followersRefs.size.toLong()))
                        ProfileConnectionTab.FOLLOWING -> followingRefs.size.toString()
                        ProfileConnectionTab.POSTS -> myPosts.size.toString()
                        ProfileConnectionTab.LIKES -> likedPosts.size.toString()
                    }
                    Tab(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        text = { Text("${tab.title} ($countText)") },
                        modifier = Modifier.testTag("connections_tab_${tab.name.lowercase()}")
                    )
                }
            }

            HorizontalDivider(color = BorderSubtle)

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        when (activeTab) {
                            ProfileConnectionTab.FOLLOWERS -> "Search followers..."
                            ProfileConnectionTab.FOLLOWING -> "Search following..."
                            ProfileConnectionTab.POSTS -> "Search your posts..."
                            ProfileConnectionTab.LIKES -> "Search liked posts..."
                        }
                    )
                },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("connections_search_field")
            )

            if (!followErrorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("connections_follow_error_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = followErrorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDismissFollowError) {
                            Text("Dismiss", color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }
            }

            when (activeTab) {
                ProfileConnectionTab.FOLLOWERS -> {
                    val filtered = remember(followersRefs, profileById, query) {
                        followersRefs.filter { ref ->
                            val uid = ref.followerUserId.ifBlank { ref.id }
                            val pub = profileById[uid]
                            val handle = pub?.handle ?: ref.followerHandle
                            uid.isNotBlank() && (
                                query.isEmpty() ||
                                    handle.lowercase().contains(query) ||
                                    (pub?.displayName?.lowercase()?.contains(query) == true) ||
                                    (pub?.bio?.lowercase()?.contains(query) == true)
                                )
                        }
                    }
                    if (filtered.isEmpty()) {
                        ConnectionsEmptyState(
                            title = if (query.isEmpty()) "No followers yet" else "No matching followers",
                            subtitle = if (query.isEmpty()) {
                                "Share a reel or drop a creator pin on the Map so others can follow you."
                            } else {
                                "Try searching another @handle or name."
                            }
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filtered, key = { it.followerUserId.ifBlank { it.id } }) { ref ->
                                val followerUid = ref.followerUserId.ifBlank { ref.id }
                                val pub = profileById[followerUid]
                                val resolvedHandle = (pub?.handle ?: ref.followerHandle).ifBlank { "creator" }
                                val isFollowingBack = followerUid in followingIds
                                CreatorConnectionRow(
                                    userId = followerUid,
                                    isSelf = followerUid == profile.userId,
                                    handle = resolvedHandle,
                                    displayName = pub?.displayName ?: "@$resolvedHandle",
                                    bio = pub?.bio,
                                    avatarKey = pub?.avatarKey,
                                    avatarBase64 = pub?.avatarBase64,
                                    isFollowing = isFollowingBack,
                                    isPending = followerUid in pendingFollowIds,
                                    followLabel = if (isFollowingBack) "Following" else "Follow back",
                                    onRowClick = { onOpenCreatorProfile(followerUid) },
                                    onMessageClick = {
                                        onMessageCreator(
                                            pub ?: PublicProfile(
                                                userId = followerUid,
                                                handle = resolvedHandle,
                                                displayName = "@$resolvedHandle"
                                            )
                                        )
                                    },
                                    onFollowClick = {
                                        onToggleFollow(
                                            followerUid,
                                            resolvedHandle,
                                            isFollowingBack
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                ProfileConnectionTab.FOLLOWING -> {
                    val filtered = remember(followingRefs, profileById, query) {
                        followingRefs.filter { ref ->
                            val uid = ref.targetUserId.ifBlank { ref.id }
                            val pub = profileById[uid]
                            val handle = pub?.handle ?: ref.targetHandle
                            uid.isNotBlank() && (
                                query.isEmpty() ||
                                    handle.lowercase().contains(query) ||
                                    (pub?.displayName?.lowercase()?.contains(query) == true) ||
                                    (pub?.bio?.lowercase()?.contains(query) == true)
                                )
                        }
                    }
                    if (filtered.isEmpty()) {
                        ConnectionsEmptyState(
                            title = if (query.isEmpty()) "Not following anyone yet" else "No matching creators",
                            subtitle = if (query.isEmpty()) {
                                "Tap Follow on creators in Feed, Explore, or Map to keep up with their reels."
                            } else {
                                "Try searching another @handle or name."
                            }
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filtered, key = { it.targetUserId.ifBlank { it.id } }) { ref ->
                                val targetUid = ref.targetUserId.ifBlank { ref.id }
                                val pub = profileById[targetUid]
                                val resolvedHandle = (pub?.handle ?: ref.targetHandle).ifBlank { "creator" }
                                val currentlyFollowing = targetUid in followingIds
                                CreatorConnectionRow(
                                    userId = targetUid,
                                    isSelf = targetUid == profile.userId,
                                    handle = resolvedHandle,
                                    displayName = pub?.displayName ?: "@$resolvedHandle",
                                    bio = pub?.bio,
                                    avatarKey = pub?.avatarKey,
                                    avatarBase64 = pub?.avatarBase64,
                                    isFollowing = currentlyFollowing,
                                    isPending = targetUid in pendingFollowIds,
                                    followLabel = if (currentlyFollowing) "Following" else "Follow",
                                    onRowClick = { onOpenCreatorProfile(targetUid) },
                                    onMessageClick = {
                                        onMessageCreator(
                                            pub ?: PublicProfile(
                                                userId = targetUid,
                                                handle = resolvedHandle,
                                                displayName = "@$resolvedHandle"
                                            )
                                        )
                                    },
                                    onFollowClick = {
                                        onToggleFollow(
                                            targetUid,
                                            resolvedHandle,
                                            currentlyFollowing
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                ProfileConnectionTab.POSTS -> {
                    val filtered = remember(myPosts, query) {
                        myPosts.filter { item ->
                            query.isEmpty() ||
                                item.post.caption.lowercase().contains(query) ||
                                item.post.category.lowercase().contains(query)
                        }
                    }
                    if (filtered.isEmpty()) {
                        ConnectionsEmptyState(
                            title = if (query.isEmpty()) "No published posts yet" else "No matching posts",
                            subtitle = "Create a reel or photo post from the Create tab to track views and likes here."
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filtered, key = { "conn_post_${it.post.id}" }) { ranked ->
                                ConnectionPostRow(
                                    rankedPost = ranked,
                                    onClick = { onOpenPost(ranked) }
                                )
                            }
                        }
                    }
                }

                ProfileConnectionTab.LIKES -> {
                    val filtered = remember(likedPosts, query) {
                        likedPosts.filter { item ->
                            query.isEmpty() ||
                                item.post.caption.lowercase().contains(query) ||
                                item.post.authorHandle.lowercase().contains(query)
                        }
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SurfaceElevated,
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "${formatCompactCount(totalLikesReceived)} total likes received",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Across ${myPosts.size} published posts · ${likedPosts.size} posts you liked",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Filled.Favorite,
                                        contentDescription = null,
                                        tint = PulseCoral
                                    )
                                }
                            }
                        }
                        if (filtered.isEmpty()) {
                            item {
                                ConnectionsEmptyState(
                                    title = if (query.isEmpty()) "No liked posts yet" else "No matching liked posts",
                                    subtitle = "Double-tap reels on the feed to build your liked collection."
                                )
                            }
                        } else {
                            items(filtered, key = { "conn_like_${it.post.id}" }) { ranked ->
                                ConnectionPostRow(
                                    rankedPost = ranked,
                                    onClick = { onOpenPost(ranked) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreatorConnectionRow(
    userId: String,
    isSelf: Boolean,
    handle: String,
    displayName: String,
    bio: String?,
    avatarKey: String?,
    avatarBase64: String?,
    isFollowing: Boolean,
    isPending: Boolean,
    followLabel: String,
    onRowClick: () -> Unit,
    onMessageClick: () -> Unit,
    onFollowClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("connection_creator_row_$userId")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onRowClick)
                    .padding(vertical = 2.dp)
            ) {
                CreatorAvatar(
                    avatarKey = avatarKey,
                    displayName = displayName,
                    size = 46.dp,
                    avatarBase64 = avatarBase64
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "@$handle",
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!bio.isNullOrBlank()) {
                        Text(
                            text = bio,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (!isSelf) {
                IconButton(
                    onClick = onMessageClick,
                    modifier = Modifier.testTag("connection_message_btn_$userId")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ChatBubbleOutline,
                        contentDescription = "Message @$handle",
                        tint = NeonCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Button(
                    onClick = onFollowClick,
                    enabled = !isPending,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isFollowing) ObsidianBg else PulseCoral,
                        contentColor = Color.White,
                        disabledContainerColor = if (isFollowing) ObsidianBg.copy(alpha = 0.7f) else PulseCoral.copy(alpha = 0.7f),
                        disabledContentColor = Color.White
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("connection_follow_btn_$userId")
                ) {
                    if (isPending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(followLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ConnectionPostRow(
    rankedPost: RankedPost,
    onClick: () -> Unit
) {
    val post = rankedPost.post
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("connection_post_row_${post.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 58.dp, height = 74.dp)
                    .clip(RoundedCornerShape(10.dp))
            ) {
                PostMediaCanvas(post = post, interactive = false, modifier = Modifier.fillMaxSize())
                if (MediaType.fromWire(post.mediaType) == MediaType.REEL) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = post.caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "@${post.authorHandle} · ${post.category}",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricChip(Icons.Filled.Visibility, formatCompactCount(post.viewsCount), NeonCyan)
                    MetricChip(Icons.Filled.Favorite, formatCompactCount(post.likesCount), PulseCoral)
                    MetricChip(Icons.AutoMirrored.Filled.Comment, formatCompactCount(post.commentsCount), Color.White)
                }
            }
        }
    }
}

@Composable
private fun MetricChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
        Spacer(modifier = Modifier.width(3.dp))
        Text(text = text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ConnectionsEmptyState(title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Filled.Group,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
