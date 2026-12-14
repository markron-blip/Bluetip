package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AvatarStyle
import com.example.data.model.MediaType
import com.example.data.model.PulseTopics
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
import com.example.util.ImageHelper
import kotlinx.coroutines.launch

private enum class ProfileGridTab {
    MY_POSTS,
    LIKED,
    SAVED
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profile: UserProfile,
    myPosts: List<RankedPost>,
    likedPosts: List<RankedPost>,
    savedPosts: List<RankedPost>,
    followingCount: Int,
    followersCount: Long,
    isMutating: Boolean,
    openEditSheetSignal: Int = 0,
    onUpdateProfile: (
        handle: String,
        displayName: String,
        bio: String,
        avatarKey: String,
        interests: List<String>,
        avatarBase64: String?,
        clearCustomAvatar: Boolean
    ) -> Unit,
    onPostClick: (RankedPost) -> Unit,
    onOpenConnections: (ProfileConnectionTab) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenChat: () -> Unit = {},
    hasUnviewedStories: Boolean = false
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableStateOf(ProfileGridTab.MY_POSTS) }
    var showEditSheet by remember { mutableStateOf(false) }
    var isProcessingPhoto by remember { mutableStateOf(false) }

    LaunchedEffect(openEditSheetSignal) {
        if (openEditSheetSignal > 0) {
            showEditSheet = true
        }
    }

    val quickAvatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isProcessingPhoto = true
                val encoded = ImageHelper.encodeAvatarToCompactBase64(context, uri)
                isProcessingPhoto = false
                if (encoded != null) {
                    onUpdateProfile(
                        profile.handle,
                        profile.displayName,
                        profile.bio.orEmpty(),
                        profile.avatarKey ?: AvatarStyle.CORAL.key,
                        profile.interests,
                        encoded,
                        false
                    )
                }
            }
        }
    }

    val displayedPosts = when (activeTab) {
        ProfileGridTab.MY_POSTS -> myPosts
        ProfileGridTab.LIKED -> likedPosts
        ProfileGridTab.SAVED -> savedPosts
    }
    val totalLikesReceived = remember(myPosts) { myPosts.sumOf { it.post.likesCount } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Top Bar (TikTok-inspired creator header with Analytics & Settings)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "@${profile.handle}",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onOpenChat,
                    modifier = Modifier.testTag("profile_open_chat_button")
                ) {
                    Box {
                        Icon(
                            imageVector = Icons.Filled.ChatBubbleOutline,
                            contentDescription = "Messages and Stories",
                            tint = if (hasUnviewedStories) NeonCyan else MaterialTheme.colorScheme.onBackground
                        )
                        if (hasUnviewedStories) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(PulseCoral)
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onOpenAnalytics,
                    modifier = Modifier.testTag("open_analytics_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Analytics,
                        contentDescription = "Video analytics",
                        tint = NeonCyan
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("open_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Settings and privacy",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(span = { GridItemSpan(3) }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Tappable Avatar with camera badge to pick any photo from phone
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !isProcessingPhoto && !isMutating) {
                                quickAvatarPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("profile_avatar_picker_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        CreatorAvatar(
                            avatarKey = profile.avatarKey,
                            displayName = profile.displayName,
                            size = 86.dp,
                            avatarBase64 = profile.avatarBase64
                        )
                        if (isProcessingPhoto) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.6f),
                                modifier = Modifier.size(86.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(
                                        color = NeonCyan,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = PulseCoral,
                                border = BorderStroke(2.dp, ObsidianBg),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.CameraAlt,
                                        contentDescription = "Change profile photo from phone",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (!profile.bio.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = profile.bio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!profile.email.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = profile.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Interactive Stats Row (Followers, Following, Posts, Likes)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ProfileStatColumn(
                                label = "Posts",
                                value = myPosts.size.toString(),
                                onClick = { onOpenConnections(ProfileConnectionTab.POSTS) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("stat_posts")
                            )
                            ProfileStatColumn(
                                label = "Followers",
                                value = formatCompactCount(followersCount),
                                onClick = { onOpenConnections(ProfileConnectionTab.FOLLOWERS) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("stat_followers")
                            )
                            ProfileStatColumn(
                                label = "Following",
                                value = followingCount.toString(),
                                onClick = { onOpenConnections(ProfileConnectionTab.FOLLOWING) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("stat_following")
                            )
                            ProfileStatColumn(
                                label = "Likes",
                                value = formatCompactCount(totalLikesReceived),
                                onClick = { onOpenConnections(ProfileConnectionTab.LIKES) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("stat_likes")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showEditSheet = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit Profile")
                        }
                        OutlinedButton(
                            onClick = onOpenAnalytics,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_analytics_pill_button")
                        ) {
                            Icon(
                                Icons.Filled.Analytics,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Analytics", color = NeonCyan)
                        }
                    }

                    if (profile.interests.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            profile.interests.forEach { interest ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = NeonCyan.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = interest,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    TabRow(
                        selectedTabIndex = activeTab.ordinal,
                        containerColor = Color.Transparent,
                        contentColor = PulseCoral
                    ) {
                        Tab(
                            selected = activeTab == ProfileGridTab.MY_POSTS,
                            onClick = { activeTab = ProfileGridTab.MY_POSTS },
                            icon = { Icon(Icons.Filled.GridOn, contentDescription = "My posts") },
                            text = { Text("Posts") },
                            modifier = Modifier.testTag("profile_tab_posts")
                        )
                        Tab(
                            selected = activeTab == ProfileGridTab.LIKED,
                            onClick = { activeTab = ProfileGridTab.LIKED },
                            icon = { Icon(Icons.Filled.Favorite, contentDescription = "Liked posts") },
                            text = { Text("Liked") },
                            modifier = Modifier.testTag("profile_tab_liked")
                        )
                        Tab(
                            selected = activeTab == ProfileGridTab.SAVED,
                            onClick = { activeTab = ProfileGridTab.SAVED },
                            icon = { Icon(Icons.Filled.Bookmark, contentDescription = "Saved posts") },
                            text = { Text("Saved") },
                            modifier = Modifier.testTag("profile_tab_saved")
                        )
                    }
                }
            }

            if (displayedPosts.isEmpty()) {
                item(span = { GridItemSpan(3) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when (activeTab) {
                                ProfileGridTab.MY_POSTS -> "You haven't uploaded any posts yet."
                                ProfileGridTab.LIKED -> "Posts you like appear here and tune your feed."
                                ProfileGridTab.SAVED -> "Bookmark reels to save them for later."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(displayedPosts, key = { "${activeTab.name}_${it.post.id}" }) { item ->
                    Box(
                        modifier = Modifier
                            .aspectRatio(0.76f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onPostClick(item) }
                            .testTag("profile_grid_post_${item.post.id}")
                    ) {
                        PostMediaCanvas(
                            post = item.post,
                            interactive = false,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (MediaType.fromWire(item.post.mediaType) == MediaType.REEL) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Reel",
                                tint = Color.White,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(18.dp)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = formatCompactCount(item.post.likesCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditSheet) {
        EditProfileModalSheet(
            profile = profile,
            isSaving = isMutating,
            onDismiss = { showEditSheet = false },
            onSave = { handle, displayName, bio, avatarKey, interests, avatarBase64, clearCustomAvatar ->
                onUpdateProfile(handle, displayName, bio, avatarKey, interests, avatarBase64, clearCustomAvatar)
                showEditSheet = false
            }
        )
    }
}

@Composable
private fun ProfileStatColumn(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .padding(vertical = 8.dp, horizontal = 4.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EditProfileModalSheet(
    profile: UserProfile,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, List<String>, String?, Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var displayName by remember { mutableStateOf(profile.displayName) }
    var handle by remember { mutableStateOf(profile.handle) }
    var bio by remember { mutableStateOf(profile.bio ?: "") }
    var selectedAvatar by remember { mutableStateOf(AvatarStyle.fromKey(profile.avatarKey)) }
    var customPhotoBase64 by remember { mutableStateOf(profile.avatarBase64) }
    var clearCustomPhoto by remember { mutableStateOf(false) }
    var isDecodingPhoto by remember { mutableStateOf(false) }
    val interests = remember { mutableStateListOf<String>().apply { addAll(profile.interests) } }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isDecodingPhoto = true
                val encoded = ImageHelper.encodeAvatarToCompactBase64(context, uri)
                isDecodingPhoto = false
                if (encoded != null) {
                    customPhotoBase64 = encoded
                    clearCustomPhoto = false
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text("Edit Profile & Interests", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(14.dp))

            // Custom Photo Picker Preview & Controls
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                CreatorAvatar(
                    avatarKey = selectedAvatar.key,
                    displayName = displayName,
                    size = 64.dp,
                    showStoryRing = true,
                    avatarBase64 = customPhotoBase64
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isDecodingPhoto,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("pick_profile_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isDecodingPhoto) "Preparing photo..." else "Choose Photo from Phone")
                    }
                    if (customPhotoBase64 != null) {
                        TextButton(
                            onClick = {
                                customPhotoBase64 = null
                                clearCustomPhoto = true
                            },
                            modifier = Modifier.testTag("remove_profile_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = null,
                                tint = PulseCoral,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Use preset avatar icon instead", color = PulseCoral)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Avatar Ring Style",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AvatarStyle.entries.forEach { style ->
                    val isSelected = style == selectedAvatar
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .border(2.dp, if (isSelected) NeonCyan else Color.Transparent, CircleShape)
                            .clickable { selectedAvatar = style }
                            .padding(3.dp)
                    ) {
                        CreatorAvatar(style.key, displayName, size = 44.dp, showStoryRing = isSelected)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it.take(40) },
                label = { Text("Display Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = handle,
                onValueChange = { handle = it.lowercase().replace(Regex("[^a-z0-9_]"), "").take(24) },
                label = { Text("Handle") },
                prefix = { Text("@") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it.take(160) },
                label = { Text("Bio") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text("Feed Interests", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PulseTopics.allCategories.forEach { topic ->
                    val selected = topic in interests
                    FilterChip(
                        selected = selected,
                        onClick = {
                            if (selected) interests.remove(topic)
                            else if (interests.size < 10) interests.add(topic)
                        },
                        label = { Text(topic) },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PulseCoral,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = {
                    if (handle.length >= 3 && displayName.trim().isNotEmpty()) {
                        val newPhotoToWrite = if (customPhotoBase64 != profile.avatarBase64) customPhotoBase64 else null
                        onSave(
                            handle,
                            displayName.trim(),
                            bio.trim(),
                            selectedAvatar.key,
                            interests.toList(),
                            newPhotoToWrite,
                            clearCustomPhoto && newPhotoToWrite == null
                        )
                    }
                },
                enabled = !isSaving && !isDecodingPhoto && handle.length >= 3 && displayName.trim().isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PulseCoral),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_profile_changes_button")
            ) {
                Text("Save Changes", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
