package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.CreatorStoryTray
import com.example.data.model.Story
import com.example.data.model.StoryBackgroundStyle
import com.example.data.model.StoryMediaType
import com.example.data.model.StoryView
import com.example.ui.components.CreatorAvatar
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.SurfaceElevated
import com.example.util.ImageHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryComposerSheet(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onPublishStory: (
        mediaType: StoryMediaType,
        caption: String,
        imageBase64: String?,
        backgroundStyle: StoryBackgroundStyle
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var mediaType by remember { mutableStateOf(StoryMediaType.TEXT) }
    var caption by remember { mutableStateOf("") }
    var selectedStyle by remember { mutableStateOf(StoryBackgroundStyle.CORAL_PULSE) }
    var selectedImageBase64 by remember { mutableStateOf<String?>(null) }
    var isProcessingPhoto by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isProcessingPhoto = true
                val encoded = ImageHelper.encodeUriToCompactBase64(context, uri)
                isProcessingPhoto = false
                if (encoded != null) {
                    selectedImageBase64 = encoded
                    mediaType = StoryMediaType.PHOTO
                }
            }
        }
    }

    val decodedPreview = remember(selectedImageBase64) {
        ImageHelper.decodeBase64ToImageBitmap(selectedImageBase64)
    }

    val canPublish = !isSubmitting && !isProcessingPhoto && when (mediaType) {
        StoryMediaType.TEXT -> caption.trim().isNotEmpty()
        StoryMediaType.PHOTO -> !selectedImageBase64.isNullOrBlank()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "New Story",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Visible in Chat for 24 hours",
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonCyan
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close story composer")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = mediaType == StoryMediaType.TEXT,
                    onClick = { mediaType = StoryMediaType.TEXT },
                    label = { Text("Text Note") },
                    leadingIcon = {
                        Icon(Icons.Filled.TextFields, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PulseCoral,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White
                    ),
                    modifier = Modifier.testTag("story_mode_text")
                )
                FilterChip(
                    selected = mediaType == StoryMediaType.PHOTO,
                    onClick = {
                        mediaType = StoryMediaType.PHOTO
                        if (selectedImageBase64 == null) {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    },
                    label = { Text("Photo Story") },
                    leadingIcon = {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PulseCoral,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White
                    ),
                    modifier = Modifier.testTag("story_mode_photo")
                )
            }

            // Live Story Card Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(selectedStyle.startHex), Color(selectedStyle.endHex))
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (mediaType == StoryMediaType.PHOTO && decodedPreview != null) {
                    Image(
                        bitmap = decodedPreview,
                        contentDescription = "Story photo preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.25f))
                    )
                }

                if (isProcessingPhoto) {
                    CircularProgressIndicator(color = Color.White)
                } else if (mediaType == StoryMediaType.PHOTO && decodedPreview == null) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                        modifier = Modifier.testTag("pick_story_photo_button")
                    ) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pick Photo from Phone", color = Color.White)
                    }
                } else {
                    Text(
                        text = caption.ifBlank {
                            if (mediaType == StoryMediaType.TEXT) "Type your update..." else ""
                        },
                        style = if (mediaType == StoryMediaType.TEXT) {
                            MaterialTheme.typography.headlineSmall
                        } else {
                            MaterialTheme.typography.titleMedium
                        },
                        color = Color.White.copy(alpha = if (caption.isBlank()) 0.65f else 1f),
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(if (mediaType == StoryMediaType.TEXT) Alignment.Center else Alignment.BottomCenter)
                            .padding(20.dp)
                    )
                }

                if (mediaType == StoryMediaType.PHOTO && decodedPreview != null) {
                    TextButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Text("Change photo", color = Color.White)
                    }
                }
            }

            if (mediaType == StoryMediaType.TEXT) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(StoryBackgroundStyle.entries) { style ->
                        val isSelected = style == selectedStyle
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(style.startHex), Color(style.endHex))
                                    )
                                )
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.25f),
                                    shape = CircleShape
                                )
                                .clickable { selectedStyle = style }
                                .testTag("story_bg_${style.key}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = style.label,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it.take(220) },
                placeholder = {
                    Text(
                        if (mediaType == StoryMediaType.TEXT) "Share what you're up to..."
                        else "Add an optional caption..."
                    )
                },
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("story_caption_input")
            )

            Button(
                onClick = {
                    onPublishStory(mediaType, caption, selectedImageBase64, selectedStyle)
                },
                enabled = canPublish,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PulseCoral),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("publish_story_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text("Share Story (24h)", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryViewerOverlay(
    trays: List<CreatorStoryTray>,
    initialAuthorId: String,
    currentUserId: String,
    storyViews: List<StoryView>,
    isMutating: Boolean,
    onMarkViewed: (Story) -> Unit,
    onOpenViews: (String?) -> Unit,
    onDeleteStory: (String) -> Unit,
    onReplyToStory: (Story, String) -> Unit,
    onOpenAuthorProfile: (String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    if (trays.isEmpty()) {
        LaunchedEffect(Unit) { onClose() }
        return
    }

    var trayIndex by remember(initialAuthorId) {
        mutableIntStateOf(trays.indexOfFirst { it.authorId == initialAuthorId }.coerceAtLeast(0))
    }
    var storyIndex by remember(initialAuthorId) { mutableIntStateOf(0) }
    var progress by remember { mutableFloatStateOf(0f) }
    var replyText by remember { mutableStateOf("") }
    var showViewersSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val safeTrayIndex = trayIndex.coerceIn(0, trays.lastIndex)
    val activeTray = trays[safeTrayIndex]
    val safeStoryIndex = storyIndex.coerceIn(0, activeTray.stories.lastIndex)
    val activeStory = activeTray.stories[safeStoryIndex]
    val isOwnStory = activeStory.authorId == currentUserId

    fun goNext() {
        if (safeStoryIndex < activeTray.stories.lastIndex) {
            storyIndex = safeStoryIndex + 1
            progress = 0f
        } else if (safeTrayIndex < trays.lastIndex) {
            trayIndex = safeTrayIndex + 1
            storyIndex = 0
            progress = 0f
        } else {
            onClose()
        }
    }

    fun goPrevious() {
        if (safeStoryIndex > 0) {
            storyIndex = safeStoryIndex - 1
            progress = 0f
        } else if (safeTrayIndex > 0) {
            val prevTray = trays[safeTrayIndex - 1]
            trayIndex = safeTrayIndex - 1
            storyIndex = prevTray.stories.lastIndex.coerceAtLeast(0)
            progress = 0f
        } else {
            progress = 0f
        }
    }

    LaunchedEffect(activeStory.id) {
        onMarkViewed(activeStory)
        progress = 0f
    }

    val isPaused = showViewersSheet || showDeleteConfirm || replyText.isNotEmpty()
    LaunchedEffect(activeStory.id, isPaused) {
        if (!isPaused) {
            val stepMs = 50L
            val totalMs = 5000L
            while (progress < 1f) {
                delay(stepMs)
                progress = (progress + stepMs.toFloat() / totalMs).coerceAtMost(1f)
            }
            goNext()
        }
    }

    val style = remember(activeStory.backgroundStyle) {
        StoryBackgroundStyle.fromKey(activeStory.backgroundStyle)
    }
    val decodedPhoto = remember(activeStory.imageBase64) {
        ImageHelper.decodeBase64ToImageBitmap(activeStory.imageBase64)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(Color(style.startHex), Color(style.endHex))
                )
            )
            .pointerInput(activeStory.id, trays.size) {
                detectTapGestures { offset ->
                    if (offset.x < size.width * 0.34f) goPrevious() else goNext()
                }
            }
            .testTag("story_viewer_overlay")
    ) {
        if (decodedPhoto != null && StoryMediaType.fromWire(activeStory.mediaType) == StoryMediaType.PHOTO) {
            Image(
                bitmap = decodedPhoto,
                contentDescription = "Story photo by @${activeTray.authorHandle}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.48f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.62f)
                            )
                        )
                    )
            )
        }

        // Caption content
        if (activeStory.caption.isNotBlank()) {
            val isTextOnly = StoryMediaType.fromWire(activeStory.mediaType) == StoryMediaType.TEXT || decodedPhoto == null
            Text(
                text = activeStory.caption,
                style = if (isTextOnly) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(if (isTextOnly) Alignment.Center else Alignment.BottomCenter)
                    .padding(
                        horizontal = 28.dp,
                        vertical = if (isTextOnly) 24.dp else 118.dp
                    )
            )
        }

        // Top segmented progress + author header
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                activeTray.stories.forEachIndexed { idx, _ ->
                    val segProgress = when {
                        idx < safeStoryIndex -> 1f
                        idx == safeStoryIndex -> progress
                        else -> 0f
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.30f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(segProgress.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .background(Color.White)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenAuthorProfile(activeTray.authorId) }
                        .padding(vertical = 2.dp)
                ) {
                    CreatorAvatar(
                        avatarKey = activeTray.authorAvatarKey,
                        displayName = activeTray.authorDisplayName,
                        size = 38.dp,
                        showStoryRing = false,
                        avatarBase64 = activeTray.authorAvatarBase64
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isOwnStory) "Your Story" else activeTray.authorDisplayName,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "@${activeTray.authorHandle} • ${formatRelativeTime(activeStory.createdAt?.toDate()?.time)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isOwnStory) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            enabled = !isMutating,
                            modifier = Modifier.testTag("delete_story_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Delete story",
                                tint = Color.White
                            )
                        }
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("close_story_viewer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close story",
                            tint = Color.White
                        )
                    }
                }
            }
        }

        // Bottom controls: Viewers count for author, or quick reply into Chat for peers
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isOwnStory) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.52f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .align(Alignment.Start)
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            onOpenViews(activeStory.id)
                            showViewersSheet = true
                        }
                        .testTag("story_views_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Visibility,
                            contentDescription = "Story viewers",
                            tint = NeonCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Viewers",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("❤️", "🔥", "😂", "👏")) { reaction ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onReplyToStory(activeStory, reaction) }
                        ) {
                            Text(
                                text = reaction,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it.take(300) },
                        placeholder = {
                            Text("Reply to @${activeTray.authorHandle}...", color = Color.White.copy(alpha = 0.7f))
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                            focusedContainerColor = Color.Black.copy(alpha = 0.45f),
                            unfocusedContainerColor = Color.Black.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("story_reply_input")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            val clean = replyText.trim()
                            if (clean.isNotEmpty()) {
                                onReplyToStory(activeStory, clean)
                                replyText = ""
                            }
                        },
                        enabled = replyText.trim().isNotEmpty(),
                        modifier = Modifier.testTag("send_story_reply_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send story reply",
                            tint = if (replyText.trim().isNotEmpty()) NeonCyan else Color.White.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete this story?") },
            text = { Text("This story will be removed immediately for everyone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteStory(activeStory.id)
                    }
                ) {
                    Text("Delete", color = PulseCoral, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showViewersSheet) {
        val viewsSheetState = rememberModalBottomSheetState()
        ModalBottomSheet(
            onDismissRequest = {
                showViewersSheet = false
                onOpenViews(null)
            },
            sheetState = viewsSheetState,
            containerColor = SurfaceElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Viewed by (${storyViews.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (storyViews.isEmpty()) {
                    Text(
                        text = "No viewers yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(storyViews, key = { it.viewerId }) { view ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "@${view.viewerHandle}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = NeonCyan,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = formatRelativeTime(view.viewedAt?.toDate()?.time),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

fun formatRelativeTime(millis: Long?): String {
    if (millis == null || millis <= 0L) return "Just now"
    val diffSec = ((System.currentTimeMillis() - millis) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Just now"
        diffSec < 3600L -> "${diffSec / 60L}m"
        diffSec < 86_400L -> "${diffSec / 3600L}h"
        else -> "${diffSec / 86_400L}d"
    }
}
