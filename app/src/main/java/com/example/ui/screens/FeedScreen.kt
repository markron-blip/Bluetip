package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.FeedMode
import com.example.data.model.MediaType
import com.example.data.model.RankedPost
import com.example.data.model.UiState
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.PostMediaCanvas
import com.example.ui.components.RankingInsightChip
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PulseCoral

@Composable
fun FeedScreen(
    feedState: UiState<List<RankedPost>>,
    feedMode: FeedMode,
    currentUserId: String,
    isMutating: Boolean,
    onSelectFeedMode: (FeedMode) -> Unit,
    onToggleLike: (RankedPost) -> Unit,
    onDoubleTapLike: (RankedPost) -> Unit,
    onToggleSave: (RankedPost) -> Unit,
    onOpenComments: (String) -> Unit,
    onOpenCreatorProfile: (String) -> Unit,
    onToggleFollow: (targetUserId: String, targetHandle: String, currentlyFollowing: Boolean) -> Unit,
    onDeletePost: (String) -> Unit = {},
    onCreatePostClick: () -> Unit,
    onSeedStarterPosts: () -> Unit,
    onOpenChat: () -> Unit = {},
    hasUnviewedStories: Boolean = false,
    avatarPhotoByUserId: Map<String, String> = emptyMap(),
    autoPlayReels: Boolean = true
) {
    val context = LocalContext.current
    var inspectedPost by remember { mutableStateOf<RankedPost?>(null) }
    var pendingDeletePost by remember { mutableStateOf<RankedPost?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        when (feedState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PulseCoral)
                }
            }
            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = feedState.message,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
            }
            is UiState.Success -> {
                val items = feedState.data
                if (items.isEmpty()) {
                    EmptyFeedState(
                        feedMode = feedMode,
                        isMutating = isMutating,
                        onCreatePostClick = onCreatePostClick,
                        onSeedStarterPosts = onSeedStarterPosts,
                        onSwitchToForYou = { onSelectFeedMode(FeedMode.FOR_YOU) }
                    )
                } else {
                    val pagerState = rememberPagerState(pageCount = { items.size })
                    VerticalPager(
                        state = pagerState,
                        key = { index -> items[index].post.id },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("vertical_feed_pager")
                    ) { page ->
                        val item = items[page]
                        ReelFeedPage(
                            rankedPost = item,
                            isOwnPost = item.post.authorId == currentUserId,
                            avatarPhotoBase64 = avatarPhotoByUserId[item.post.authorId],
                            autoPlayReels = autoPlayReels,
                            onLikeClick = { onToggleLike(item) },
                            onDoubleTapLike = { onDoubleTapLike(item) },
                            onSaveClick = { onToggleSave(item) },
                            onCommentClick = { onOpenComments(item.post.id) },
                            onCreatorClick = { onOpenCreatorProfile(item.post.authorId) },
                            onFollowClick = {
                                onToggleFollow(
                                    item.post.authorId,
                                    item.post.authorHandle,
                                    item.followingAuthor
                                )
                            },
                            onShareClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "@${item.post.authorHandle} on Bluetip: ${item.post.caption}"
                                    )
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share post"))
                            },
                            onDeleteClick = { pendingDeletePost = item },
                            onInspectRanking = { inspectedPost = item }
                        )
                    }
                }
            }
        }

        // Top floating Feed Mode Switcher + Messages/Stories launcher
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 10.dp, start = 12.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.size(44.dp))
            FeedModeTopBar(
                selectedMode = feedMode,
                onSelectMode = onSelectFeedMode
            )
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.48f),
                border = BorderStroke(
                    width = if (hasUnviewedStories) 1.5.dp else 1.dp,
                    color = if (hasUnviewedStories) NeonCyan else Color.White.copy(alpha = 0.14f)
                ),
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenChat)
                    .testTag("open_chat_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.ChatBubbleOutline,
                        contentDescription = "Messages and Stories",
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                    if (hasUnviewedStories) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(9.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(PulseCoral)
                        )
                    }
                }
            }
        }
    }

    inspectedPost?.let { post ->
        RankingBreakdownDialog(
            rankedPost = post,
            onDismiss = { inspectedPost = null }
        )
    }

    pendingDeletePost?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeletePost = null },
            title = { Text("Delete this post?") },
            text = { Text("This will permanently remove your post from the public feed.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePost(target.post.id)
                        pendingDeletePost = null
                    }
                ) {
                    Text("Delete", color = PulseCoral, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePost = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun FeedModeTopBar(
    selectedMode: FeedMode,
    onSelectMode: (FeedMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = Color.Black.copy(alpha = 0.48f),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                FeedMode.FOLLOWING to "Following",
                FeedMode.FOR_YOU to "For You",
                FeedMode.TRENDING to "Trending"
            ).forEach { (mode, label) ->
                val isSelected = selectedMode == mode
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) PulseCoral else Color.Transparent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onSelectMode(mode) }
                        .testTag("feed_tab_${mode.name.lowercase()}")
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.78f),
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReelFeedPage(
    rankedPost: RankedPost,
    isOwnPost: Boolean,
    avatarPhotoBase64: String? = null,
    autoPlayReels: Boolean = true,
    onLikeClick: () -> Unit,
    onDoubleTapLike: () -> Unit,
    onSaveClick: () -> Unit,
    onCommentClick: () -> Unit,
    onCreatorClick: () -> Unit,
    onFollowClick: () -> Unit,
    onShareClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onInspectRanking: () -> Unit
) {
    val post = rankedPost.post
    val likeColor by animateColorAsState(
        targetValue = if (rankedPost.likedByMe) PulseCoral else Color.White,
        animationSpec = spring(),
        label = "likeHeartColor"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        PostMediaCanvas(
            post = post,
            modifier = Modifier.fillMaxSize(),
            interactive = true,
            autoPlay = autoPlayReels,
            onDoubleTapLike = onDoubleTapLike
        )

        // Bottom metadata & right vertical engagement rail
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 12.dp, bottom = 18.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Ranking insight, Creator handle, caption, tags, audio
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RankingInsightChip(
                        reason = rankedPost.matchReason,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onInspectRanking)
                            .testTag("ranking_insight_${post.id}")
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.5f)
                    ) {
                        Text(
                            text = if (MediaType.fromWire(post.mediaType) == MediaType.REEL) "REEL" else "PHOTO",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }

                // Creator row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onCreatorClick)
                            .testTag("post_creator_${post.id}")
                    ) {
                        Text(
                            text = "@${post.authorHandle}",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (!isOwnPost) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (rankedPost.followingAuthor) Color.White.copy(alpha = 0.20f) else PulseCoral,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onFollowClick)
                                .testTag("feed_follow_${post.id}")
                        ) {
                            Text(
                                text = if (rankedPost.followingAuthor) "Following" else "Follow",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Text(
                    text = post.caption,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                if (post.tags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        post.tags.take(4).forEach { tag ->
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonCyan,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (!post.audioTrack.isNullOrBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.MusicNote,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = post.audioTrack,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Right: Vertical Social Engagement Action Rail
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    contentAlignment = Alignment.BottomCenter,
                    modifier = Modifier.padding(bottom = if (!isOwnPost && !rankedPost.followingAuthor) 8.dp else 0.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onCreatorClick)
                            .testTag("rail_avatar_${post.id}")
                    ) {
                        CreatorAvatar(
                            avatarKey = post.authorAvatarKey,
                            displayName = post.authorDisplayName,
                            size = 46.dp,
                            showStoryRing = true,
                            avatarBase64 = avatarPhotoBase64
                        )
                    }
                    if (!isOwnPost && !rankedPost.followingAuthor) {
                        Surface(
                            shape = CircleShape,
                            color = PulseCoral,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onFollowClick)
                                .testTag("rail_follow_badge_${post.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Quick follow creator",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                RailActionButton(
                    icon = if (rankedPost.likedByMe) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    label = formatCompactCount(post.likesCount),
                    tint = likeColor,
                    contentDescription = if (rankedPost.likedByMe) "Unlike post" else "Like post",
                    onClick = onLikeClick,
                    testTag = "like_button_${post.id}"
                )

                RailActionButton(
                    icon = Icons.AutoMirrored.Filled.Comment,
                    label = formatCompactCount(post.commentsCount),
                    tint = Color.White,
                    contentDescription = "Comments",
                    onClick = onCommentClick,
                    testTag = "comment_button_${post.id}"
                )

                RailActionButton(
                    icon = if (rankedPost.savedByMe) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    label = if (rankedPost.savedByMe) "Saved" else "Save",
                    tint = if (rankedPost.savedByMe) NeonCyan else Color.White,
                    contentDescription = if (rankedPost.savedByMe) "Unsave post" else "Save post",
                    onClick = onSaveClick,
                    testTag = "save_button_${post.id}"
                )

                RailActionButton(
                    icon = Icons.Filled.Share,
                    label = "Share",
                    tint = Color.White,
                    contentDescription = "Share post",
                    onClick = onShareClick,
                    testTag = "share_button_${post.id}"
                )

                if (isOwnPost) {
                    RailActionButton(
                        icon = Icons.Filled.DeleteOutline,
                        label = "Delete",
                        tint = PulseCoral,
                        contentDescription = "Delete post",
                        onClick = onDeleteClick,
                        testTag = "feed_delete_button_${post.id}"
                    )
                }
            }
        }
    }
}

@Composable
private fun RailActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.testTag(testTag)
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.36f))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun EmptyFeedState(
    feedMode: FeedMode,
    isMutating: Boolean,
    onCreatePostClick: () -> Unit,
    onSeedStarterPosts: () -> Unit,
    onSwitchToForYou: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = PulseCoral.copy(alpha = 0.16f),
            modifier = Modifier.size(88.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.VideoLibrary,
                    contentDescription = null,
                    tint = PulseCoral,
                    modifier = Modifier.size(42.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = if (feedMode == FeedMode.FOLLOWING) {
                "Not following anyone yet"
            } else {
                "Your feed is ready to roll"
            },
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (feedMode == FeedMode.FOLLOWING) {
                "Follow creators in For You or Explore to see their newest reels here."
            } else {
                "Upload your first reel or load starter community posts to test trending & interest ranking."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))

        if (feedMode == FeedMode.FOLLOWING) {
            Button(
                onClick = onSwitchToForYou,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PulseCoral)
            ) {
                Text("Browse For You")
            }
        } else {
            Button(
                onClick = onCreatePostClick,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PulseCoral),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("empty_create_post_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Create First Post", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onSeedStarterPosts,
                enabled = !isMutating,
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("seed_starter_posts_button")
            ) {
                if (isMutating) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = NeonCyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Load Starter Community Posts", color = NeonCyan)
                }
            }
        }
    }
}
