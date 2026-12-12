package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.VideoSettings
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.MediaType
import com.example.data.model.PulseTopics
import com.example.data.model.StudioMediaPreset
import com.example.ui.components.presetDrawableRes
import com.example.ui.editor.ProjectsHubScreen
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.SurfaceElevated
import com.example.util.ImageHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreatePostScreen(
    isPublishing: Boolean,
    onPublishPost: (
        caption: String,
        category: String,
        tags: List<String>,
        mediaType: MediaType,
        mediaKey: String?,
        imageBase64: String?,
        localVideoUri: String?,
        videoDurationMs: Long?,
        audioTrack: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedPreset by remember { mutableStateOf<StudioMediaPreset?>(StudioMediaPreset.NEON_CITY) }
    var pickedImageBase64 by remember { mutableStateOf<String?>(null) }
    var editedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var editedVideoDurationMs by remember { mutableStateOf<Long?>(null) }
    var editedVideoSummary by remember { mutableStateOf<String?>(null) }
    var isProcessingImage by remember { mutableStateOf(false) }

    // In-app Video Editor & Projects Hub overlay state
    var showProjectsHub by remember { mutableStateOf(false) }
    var showVideoEditor by remember { mutableStateOf(false) }
    var editorSourceVideoUri by remember { mutableStateOf<Uri?>(null) }
    var editorProjectTitle by remember { mutableStateOf("New project") }

    var mediaType by remember { mutableStateOf(MediaType.REEL) }
    var caption by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(StudioMediaPreset.NEON_CITY.suggestedCategory) }
    var tagsInput by remember { mutableStateOf("Vibes, Creator") }
    var audioTrack by remember { mutableStateOf(StudioMediaPreset.NEON_CITY.defaultAudio) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            errorMessage = null
            editorSourceVideoUri = uri
            editorProjectTitle = "New project"
            showVideoEditor = true
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isProcessingImage = true
            errorMessage = null
            scope.launch {
                val encoded = ImageHelper.encodeUriToCompactBase64(context, uri)
                isProcessingImage = false
                if (encoded != null) {
                    pickedImageBase64 = encoded
                    editedVideoUri = null
                    editedVideoDurationMs = null
                    editedVideoSummary = null
                    selectedPreset = null
                    mediaType = MediaType.PHOTO
                } else {
                    errorMessage = "Could not load selected image."
                }
            }
        }
    }

    if (showVideoEditor) {
        VideoEditorScreen(
            sourceVideoUri = editorSourceVideoUri,
            sourcePreset = if (editorSourceVideoUri == null) (selectedPreset ?: StudioMediaPreset.NEON_CITY) else null,
            initialProjectTitle = editorProjectTitle,
            onCancel = { showVideoEditor = false },
            onExportComplete = { result ->
                editedVideoUri = result.exportedUri
                editedVideoDurationMs = result.durationMs
                editedVideoSummary = result.summaryLabel
                pickedImageBase64 = result.thumbnailBase64
                result.audioTitle?.let { audioTrack = it }
                mediaType = MediaType.REEL
                showVideoEditor = false
                showProjectsHub = false
            }
        )
        return
    }

    if (showProjectsHub) {
        ProjectsHubScreen(
            onBack = { showProjectsHub = false },
            onOpenVideoUri = { uri, title ->
                editorSourceVideoUri = uri
                editorProjectTitle = title ?: "New project"
                showProjectsHub = false
                showVideoEditor = true
            },
            onOpenStudioPreset = { preset ->
                selectedPreset = preset
                editorSourceVideoUri = null
                editorProjectTitle = preset.title
                showProjectsHub = false
                showVideoEditor = true
            }
        )
        return
    }

    val decodedPreview = remember(pickedImageBase64) {
        ImageHelper.decodeBase64ToImageBitmap(pickedImageBase64)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 580.dp)) {
            Text(
                text = "Create Post",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Edit videos inside Bluetip Studio or upload a photo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Media Preview + Pick Video / Edit Studio / Pick Photo actions
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SurfaceElevated,
                    border = androidx.compose.foundation.BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier
                        .width(120.dp)
                        .aspectRatio(0.75f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        when {
                            isProcessingImage -> CircularProgressIndicator(color = PulseCoral)
                            decodedPreview != null -> Image(
                                bitmap = decodedPreview,
                                contentDescription = "Selected media preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            selectedPreset != null -> {
                                val resId = presetDrawableRes(selectedPreset!!.key)
                                if (resId != null) {
                                    Image(
                                        painter = painterResource(id = resId),
                                        contentDescription = selectedPreset!!.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }

                        if (editedVideoUri != null) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.Black.copy(alpha = 0.72f),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(6.dp)
                            ) {
                                Text(
                                    text = "MP4 Ready",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            videoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PulseCoral, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pick_video_edit_button")
                    ) {
                        Icon(Icons.Filled.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pick Video & Edit", fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = {
                            editorSourceVideoUri = editedVideoUri
                            editorProjectTitle = selectedPreset?.title ?: "Studio Project"
                            showVideoEditor = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_inapp_editor_button")
                    ) {
                        Icon(Icons.Filled.VideoSettings, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (editedVideoUri != null) "Re-open Video Editor" else "Open Studio Editor",
                            color = NeonCyan
                        )
                    }

                    OutlinedButton(
                        onClick = { showProjectsHub = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_projects_hub_button")
                    ) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Projects Drafts", color = Color.White)
                    }

                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pick_photo_button")
                    ) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pick Photo")
                    }
                }
            }

            if (editedVideoSummary != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NeonCyan.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Edited Video: $editedVideoSummary",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf(MediaType.REEL to "Reel", MediaType.PHOTO to "Photo").forEachIndexed { idx, (type, label) ->
                    SegmentedButton(
                        selected = mediaType == type,
                        onClick = { mediaType = type },
                        icon = {
                            Icon(
                                imageVector = if (type == MediaType.REEL) Icons.Filled.Movie else Icons.Filled.Photo,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        shape = SegmentedButtonDefaults.itemShape(idx, 2)
                    ) {
                        Text(label)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Or pick a Studio Visual Template",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(end = 8.dp)
            ) {
                items(StudioMediaPreset.entries) { preset ->
                    val isSelected = selectedPreset == preset && pickedImageBase64 == null && editedVideoUri == null
                    val resId = presetDrawableRes(preset.key)
                    Box(
                        modifier = Modifier
                            .width(86.dp)
                            .aspectRatio(0.75f)
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) PulseCoral else BorderSubtle,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                pickedImageBase64 = null
                                editedVideoUri = null
                                editedVideoDurationMs = null
                                editedVideoSummary = null
                                selectedPreset = preset
                                selectedCategory = preset.suggestedCategory
                                audioTrack = preset.defaultAudio
                            }
                            .testTag("studio_preset_${preset.name.lowercase()}")
                    ) {
                        if (resId != null) {
                            Image(
                                painter = painterResource(id = resId),
                                contentDescription = preset.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Selected",
                                tint = PulseCoral,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it.take(300); errorMessage = null },
                label = { Text("Caption") },
                placeholder = { Text("Write a hook or story for your post...") },
                minLines = 3,
                maxLines = 4,
                supportingText = { Text("${caption.length}/300") },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_caption_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Topic Category (powers feed ranking)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PulseTopics.allCategories.forEach { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        label = { Text(category) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PulseCoral,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("create_category_${category.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = tagsInput,
                onValueChange = { tagsInput = it.take(120) },
                label = { Text("Tags (comma separated)") },
                placeholder = { Text("Neon, Street, Cinematic") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_tags_input")
            )

            if (mediaType == MediaType.REEL) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = audioTrack,
                    onValueChange = { audioTrack = it.take(80) },
                    label = { Text("Audio Track") },
                    leadingIcon = { Icon(Icons.Filled.MusicNote, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_audio_input")
                )
            }

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage!!,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    val cleanCaption = caption.trim()
                    if (cleanCaption.isEmpty()) {
                        errorMessage = "Please add a caption before publishing."
                    } else {
                        val parsedTags = tagsInput
                            .split(",", " ")
                            .map { it.trim().removePrefix("#") }
                            .filter { it.isNotEmpty() }
                            .distinct()
                            .take(8)
                        onPublishPost(
                            cleanCaption,
                            selectedCategory,
                            parsedTags,
                            mediaType,
                            selectedPreset?.key,
                            pickedImageBase64,
                            editedVideoUri?.toString(),
                            editedVideoDurationMs,
                            if (mediaType == MediaType.REEL) audioTrack.trim().ifEmpty { null } else null
                        )
                    }
                },
                enabled = !isPublishing && !isProcessingImage,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PulseCoral, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("publish_post_button")
            ) {
                if (isPublishing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Publish to Feed", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
