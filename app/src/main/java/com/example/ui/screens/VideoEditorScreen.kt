package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.transformer.Transformer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.data.model.StudioMediaPreset
import com.example.data.model.VideoFilterPreset
import com.example.editor.AudioCategory
import com.example.editor.AudioTrackOption
import com.example.editor.CaptionCue
import com.example.editor.DoodlePoint
import com.example.editor.DoodleStroke
import com.example.editor.EditorAudioSynthesizer
import com.example.editor.EditorEditableState
import com.example.editor.EditorProjectDraft
import com.example.editor.EditorProjectStore
import com.example.editor.ExportResolution
import com.example.editor.PipOverlayItem
import com.example.editor.PreviewSoundPlayer
import com.example.editor.SoundFxCue
import com.example.editor.StickerOverlayItem
import com.example.editor.TextFontStyle
import com.example.editor.TextOverlayItem
import com.example.editor.VideoClipSegment
import com.example.editor.VideoExportEngine
import com.example.editor.VoiceoverRecorder
import com.example.editor.toComposeColor
import com.example.ui.components.presetDrawableRes
import com.example.ui.editor.ActiveToolControlDeck
import com.example.ui.editor.AudioBrowserBottomSheet
import com.example.ui.editor.EditorBottomToolbar
import com.example.ui.editor.EditorTransportAndTimeline
import com.example.ui.editor.ProEditorTool
import com.example.ui.editor.TextOverlayEditorSheet
import com.example.ui.editor.formatEditorTime
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.SurfaceElevated
import com.example.util.ImageHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

data class EditedVideoOutput(
    val exportedUri: Uri,
    val thumbnailBase64: String?,
    val durationMs: Long,
    val summaryLabel: String,
    val audioTitle: String? = null
)

@OptIn(UnstableApi::class)
@Composable
fun VideoEditorScreen(
    sourceVideoUri: Uri?,
    sourcePreset: StudioMediaPreset?,
    initialProjectTitle: String = "New project",
    onCancel: () -> Unit,
    onExportComplete: (EditedVideoOutput) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val projectId = remember { UUID.randomUUID().toString() }

    val effectiveUri = remember(sourceVideoUri, sourcePreset) {
        sourceVideoUri ?: run {
            val resId = presetDrawableRes(sourcePreset?.key) ?: com.example.R.drawable.img_reel_neon_city_1796728817237
            Uri.parse("android.resource://${context.packageName}/$resId")
        }
    }
    val initialIsImage = sourceVideoUri == null

    var editorState by remember {
        mutableStateOf(
            EditorEditableState(
                projectTitle = initialProjectTitle,
                clips = listOf(
                    VideoClipSegment(
                        sourceUriString = effectiveUri.toString(),
                        isImageSource = initialIsImage,
                        sourceDurationMs = if (initialIsImage) 6_000L else 15_000L,
                        trimStartMs = 0L,
                        trimEndMs = if (initialIsImage) 6_000L else 15_000L,
                        label = if (initialIsImage) "Motion Clip" else "Clip 1"
                    )
                )
            )
        )
    }
    val undoStack = remember { mutableStateListOf<EditorEditableState>() }
    val redoStack = remember { mutableStateListOf<EditorEditableState>() }

    fun pushState(next: EditorEditableState, recordUndo: Boolean = true) {
        if (recordUndo && next != editorState) {
            undoStack.add(editorState)
            if (undoStack.size > 30) undoStack.removeAt(0)
            redoStack.clear()
        }
        editorState = next
    }

    var activeTool by remember { mutableStateOf(ProEditorTool.TEXT) }
    var isPlaying by remember { mutableStateOf(true) }
    var playheadMs by remember { mutableLongStateOf(0L) }

    var showAudioSheet by remember { mutableStateOf(false) }
    var editingTextItem by remember { mutableStateOf<TextOverlayItem?>(null) }
    var showTextSheet by remember { mutableStateOf(false) }
    var showTitleDialog by remember { mutableStateOf(false) }

    var doodleColorArgb by remember { mutableLongStateOf(0xFFFF3B6B) }
    var doodleWidthDp by remember { mutableFloatStateOf(6f) }
    var activeDoodlePoints by remember { mutableStateOf<List<DoodlePoint>>(emptyList()) }

    var isRecordingVoice by remember { mutableStateOf(false) }
    val voiceRecorder = remember(context) { VoiceoverRecorder(context) }
    val soundPlayer = remember { PreviewSoundPlayer() }
    var previewingTrackId by remember { mutableStateOf<String?>(null) }

    var isExporting by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableIntStateOf(0) }
    var exportError by remember { mutableStateOf<String?>(null) }
    var activeTransformer by remember { mutableStateOf<Transformer?>(null) }

    BackHandler {
        activeTransformer?.cancel()
        soundPlayer.stop()
        voiceRecorder.stopSilently()
        onCancel()
    }

    // Read real duration for picked video URI
    LaunchedEffect(sourceVideoUri) {
        if (sourceVideoUri != null) {
            val detected = ImageHelper.readVideoDurationMs(context, sourceVideoUri).coerceAtLeast(1500L)
            val updatedClip = editorState.clips.first().copy(
                sourceDurationMs = detected,
                trimStartMs = 0L,
                trimEndMs = detected
            )
            editorState = editorState.copy(clips = listOf(updatedClip))
        }
    }

    // Save project draft automatically on entry/changes
    LaunchedEffect(editorState.projectTitle, editorState.clips.size, editorState.selectedFilter, editorState.textOverlays.size) {
        val first = editorState.clips.firstOrNull() ?: return@LaunchedEffect
        val thumb = if (!first.isImageSource) {
            ImageHelper.extractVideoThumbnailBase64(context, Uri.parse(first.sourceUriString))
        } else null
        EditorProjectStore.saveDraft(
            context,
            EditorProjectDraft(
                id = projectId,
                title = editorState.projectTitle,
                sourceUriString = first.sourceUriString,
                isImageSource = first.isImageSource,
                durationMs = editorState.totalDurationMs,
                sizeLabel = if (first.isImageSource) "Studio" else EditorProjectStore.estimateUriSizeLabel(context, Uri.parse(first.sourceUriString)),
                updatedAtMs = System.currentTimeMillis(),
                thumbnailBase64 = thumb,
                filterId = editorState.selectedFilter.id,
                textCount = editorState.textOverlays.size,
                audioTitle = editorState.selectedAudio?.title
            )
        )
    }

    val hasVideoClip = remember(editorState.clips) { editorState.clips.any { !it.isImageSource } }
    val previewEffects = remember(editorState.selectedFilter, editorState.adjustments, editorState.rotationDegrees) {
        VideoExportEngine.buildPreviewVideoEffects(
            filterPreset = editorState.selectedFilter,
            adjustments = editorState.adjustments,
            rotationDegrees = editorState.rotationDegrees
        )
    }

    val exoPlayer = remember(context, hasVideoClip) {
        if (hasVideoClip) {
            ExoPlayer.Builder(context).build().apply {
                repeatMode = Player.REPEAT_MODE_ALL
                playWhenReady = true
            }
        } else null
    }

    LaunchedEffect(exoPlayer, editorState.clips, previewEffects) {
        if (exoPlayer != null && hasVideoClip) {
            val mediaItems = editorState.clips.filter { !it.isImageSource }.map { clip ->
                MediaItem.Builder()
                    .setUri(Uri.parse(clip.sourceUriString))
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(clip.trimStartMs)
                            .setEndPositionMs(clip.trimEndMs.coerceAtLeast(clip.trimStartMs + 500L))
                            .build()
                    )
                    .build()
            }
            exoPlayer.setVideoEffects(previewEffects)
            exoPlayer.setMediaItems(mediaItems)
            exoPlayer.prepare()
        }
    }

    LaunchedEffect(exoPlayer, editorState.isVideoMuted, editorState.playbackSpeed, isPlaying) {
        if (exoPlayer != null) {
            exoPlayer.volume = if (editorState.isVideoMuted) 0f else 1f
            exoPlayer.setPlaybackSpeed(editorState.playbackSpeed)
            exoPlayer.playWhenReady = isPlaying
        }
    }

    // Playhead ticker synced to ExoPlayer or virtual timeline for image motion clips
    LaunchedEffect(isPlaying, exoPlayer, editorState.totalDurationMs, editorState.playbackSpeed) {
        while (true) {
            delay(100L)
            if (exoPlayer != null && hasVideoClip) {
                var offset = 0L
                val idx = exoPlayer.currentMediaItemIndex
                val videoClips = editorState.clips.filter { !it.isImageSource }
                for (i in 0 until idx.coerceAtMost(videoClips.size)) {
                    offset += videoClips[i].durationMs
                }
                playheadMs = (offset + exoPlayer.currentPosition).coerceIn(0L, editorState.totalDurationMs)
            } else if (isPlaying) {
                val next = playheadMs + (100f * editorState.playbackSpeed).toLong()
                playheadMs = if (next >= editorState.totalDurationMs) 0L else next
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            exoPlayer?.release()
            activeTransformer?.cancel()
            soundPlayer.stop()
            voiceRecorder.stopSilently()
        }
    }

    // Launchers
    val addClipLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val dur = ImageHelper.readVideoDurationMs(context, uri).coerceAtLeast(1500L)
                val nextIndex = editorState.clips.size + 1
                val newClip = VideoClipSegment(
                    sourceUriString = uri.toString(),
                    isImageSource = false,
                    sourceDurationMs = dur,
                    trimStartMs = 0L,
                    trimEndMs = dur,
                    label = "Clip $nextIndex"
                )
                pushState(editorState.copy(clips = editorState.clips + newClip, selectedClipIndex = editorState.clips.size))
            }
        }
    }

    val overlayImageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            pushState(editorState.copy(pipOverlay = PipOverlayItem(uriString = uri.toString())))
        }
    }

    val pickAudioLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val customTrack = AudioTrackOption(
                id = "local_${System.currentTimeMillis()}",
                title = uri.lastPathSegment?.substringAfterLast('/') ?: "Imported Audio",
                artist = "Device Audio",
                durationLabel = formatEditorTime(editorState.totalDurationMs),
                category = AudioCategory.ORIGINAL,
                bpm = 110,
                baseFreqHz = 220f,
                localUriString = uri.toString()
            )
            pushState(editorState.copy(selectedAudio = customTrack, isMusicMuted = false))
            showAudioSheet = false
        }
    }

    val recordPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            voiceRecorder.start().onSuccess { isRecordingVoice = true }
                .onFailure { exportError = "Could not start microphone recording." }
        } else {
            exportError = "Microphone permission is needed to record a voiceover."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // 1. Top Header Bar (Close, Project Name, Resolution FHD/HD, Next/Export)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        activeTransformer?.cancel()
                        soundPlayer.stop()
                        voiceRecorder.stopSilently()
                        onCancel()
                    },
                    modifier = Modifier.testTag("editor_back_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close editor", tint = Color.White)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showTitleDialog = true }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = editorState.projectTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = "Rename project", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SurfaceElevated,
                    modifier = Modifier
                        .clickable {
                            val nextRes = if (editorState.exportResolution == ExportResolution.HD) ExportResolution.FHD else ExportResolution.HD
                            pushState(editorState.copy(exportResolution = nextRes), recordUndo = false)
                        }
                        .testTag("editor_resolution_toggle")
                ) {
                    Text(
                        text = editorState.exportResolution.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonCyan,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Button(
                    onClick = {
                        isExporting = true
                        exportProgress = 0
                        exportError = null
                        soundPlayer.stop()
                        VideoExportEngine.startExport(
                            context = context,
                            scope = scope,
                            state = editorState,
                            onTransformerCreated = { activeTransformer = it },
                            onProgress = { pct -> exportProgress = pct },
                            onSuccess = { exportedFile ->
                                activeTransformer = null
                                scope.launch {
                                    val exportedUri = Uri.fromFile(exportedFile)
                                    val thumb = ImageHelper.extractVideoThumbnailBase64(context, exportedUri)
                                    val duration = ImageHelper.readVideoDurationMs(context, exportedUri)
                                    isExporting = false
                                    onExportComplete(
                                        EditedVideoOutput(
                                            exportedUri = exportedUri,
                                            thumbnailBase64 = thumb,
                                            durationMs = duration,
                                            summaryLabel = buildProEditSummary(editorState, duration),
                                            audioTitle = editorState.selectedAudio?.title
                                        )
                                    )
                                }
                            },
                            onError = { msg ->
                                activeTransformer = null
                                isExporting = false
                                exportError = msg
                            }
                        )
                    },
                    enabled = !isExporting,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("editor_export_button")
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Export", fontWeight = FontWeight.Bold)
                }
            }
        }

        // 2. Interactive Preview Stage (Video + Draggable Text/Stickers/Overlay + Doodles + Captions)
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.Black)
                .border(1.dp, BorderSubtle, RoundedCornerShape(18.dp))
        ) {
            val density = LocalDensity.current
            val stageW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val stageH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(enabled = activeTool != ProEditorTool.DOODLES) { isPlaying = !isPlaying }
            ) {
                if (exoPlayer != null && hasVideoClip) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = exoPlayer
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            }
                        },
                        update = { view -> if (view.player != exoPlayer) view.player = exoPlayer },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    val presetRes = presetDrawableRes(sourcePreset?.key) ?: com.example.R.drawable.img_reel_neon_city_1796728817237
                    Image(
                        painter = painterResource(id = presetRes),
                        contentDescription = "Motion clip preview",
                        contentScale = ContentScale.Crop,
                        colorFilter = composePreviewColorFilter(editorState),
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { rotationZ = editorState.rotationDegrees }
                    )
                }

                // Vignette Preview
                if (editorState.adjustments.vignette > 0.01f) {
                    val vigAlpha = (editorState.adjustments.vignette * 0.78f).coerceIn(0f, 0.85f)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = vigAlpha)),
                                    radius = maxOf(stageW, stageH) * 0.7f
                                )
                            )
                    )
                }

                // PiP Photo Overlay (Draggable)
                editorState.pipOverlay?.let { pip ->
                    val boxSize = 100.dp
                    val halfPx = with(density) { (boxSize / 2).toPx() }
                    AsyncImage(
                        model = Uri.parse(pip.uriString),
                        contentDescription = "Photo overlay",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (pip.normX * stageW - halfPx).toInt(),
                                    (pip.normY * stageH - halfPx).toInt()
                                )
                            }
                            .size(boxSize)
                            .clip(RoundedCornerShape(12.dp))
                            .alpha(pip.alpha)
                            .border(1.5.dp, Color.White, RoundedCornerShape(12.dp))
                            .pointerInput(pip.uriString) {
                                detectDragGestures { change, drag ->
                                    change.consume()
                                    val nextX = (pip.normX + drag.x / stageW).coerceIn(0.1f, 0.9f)
                                    val nextY = (pip.normY + drag.y / stageH).coerceIn(0.1f, 0.9f)
                                    editorState = editorState.copy(pipOverlay = pip.copy(normX = nextX, normY = nextY))
                                }
                            }
                    )
                }

                // Freehand Doodle Drawing Layer
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (activeTool == ProEditorTool.DOODLES) {
                                Modifier.pointerInput(doodleColorArgb, doodleWidthDp) {
                                    detectDragGestures(
                                        onDragStart = { offset ->
                                            activeDoodlePoints = listOf(
                                                DoodlePoint((offset.x / stageW).coerceIn(0f, 1f), (offset.y / stageH).coerceIn(0f, 1f))
                                            )
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            val pt = DoodlePoint(
                                                (change.position.x / stageW).coerceIn(0f, 1f),
                                                (change.position.y / stageH).coerceIn(0f, 1f)
                                            )
                                            activeDoodlePoints = activeDoodlePoints + pt
                                        },
                                        onDragEnd = {
                                            if (activeDoodlePoints.size >= 2) {
                                                val stroke = DoodleStroke(
                                                    points = activeDoodlePoints,
                                                    colorArgb = doodleColorArgb,
                                                    strokeWidthDp = doodleWidthDp
                                                )
                                                pushState(editorState.copy(doodles = editorState.doodles + stroke))
                                            }
                                            activeDoodlePoints = emptyList()
                                        }
                                    )
                                }
                            } else Modifier
                        )
                ) {
                    val allStrokes = if (activeDoodlePoints.size >= 2) {
                        editorState.doodles + DoodleStroke(points = activeDoodlePoints, colorArgb = doodleColorArgb, strokeWidthDp = doodleWidthDp)
                    } else editorState.doodles

                    allStrokes.forEach { stroke ->
                        if (stroke.points.size >= 2) {
                            val path = Path()
                            stroke.points.forEachIndexed { idx, pt ->
                                val x = pt.normX * size.width
                                val y = pt.normY * size.height
                                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            drawPath(
                                path = path,
                                color = stroke.colorArgb.toComposeColor(),
                                style = Stroke(width = stroke.strokeWidthDp.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }
                }

                // Stickers (Draggable)
                editorState.stickers.forEach { sticker ->
                    Text(
                        text = sticker.emoji,
                        fontSize = (36f * sticker.scale).sp,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (sticker.normX * stageW - 40f).toInt(),
                                    (sticker.normY * stageH - 40f).toInt()
                                )
                            }
                            .pointerInput(sticker.id) {
                                detectDragGestures { change, drag ->
                                    change.consume()
                                    val updated = editorState.stickers.map {
                                        if (it.id == sticker.id) {
                                            it.copy(
                                                normX = (it.normX + drag.x / stageW).coerceIn(0.08f, 0.92f),
                                                normY = (it.normY + drag.y / stageH).coerceIn(0.08f, 0.92f)
                                            )
                                        } else it
                                    }
                                    editorState = editorState.copy(stickers = updated)
                                }
                            }
                    )
                }

                // Timed Text Overlays (Draggable & Tappable)
                editorState.textOverlays.filter { playheadMs in it.startMs..it.endMs }.forEach { item ->
                    val fontFamily = when (item.fontStyle) {
                        TextFontStyle.TYPEWRITER -> FontFamily.Monospace
                        TextFontStyle.CLASSIC -> FontFamily.Serif
                        else -> FontFamily.SansSerif
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (item.hasBackground) item.bgColorArgb.toComposeColor() else Color.Transparent,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (item.normX * stageW - 140f).toInt(),
                                    (item.normY * stageH - 36f).toInt()
                                )
                            }
                            .pointerInput(item.id) {
                                detectDragGestures { change, drag ->
                                    change.consume()
                                    val updated = editorState.textOverlays.map {
                                        if (it.id == item.id) {
                                            it.copy(
                                                normX = (it.normX + drag.x / stageW).coerceIn(0.1f, 0.9f),
                                                normY = (it.normY + drag.y / stageH).coerceIn(0.1f, 0.9f)
                                            )
                                        } else it
                                    }
                                    editorState = editorState.copy(textOverlays = updated)
                                }
                            }
                            .clickable {
                                editingTextItem = item
                                showTextSheet = true
                            }
                    ) {
                        Text(
                            text = item.text,
                            color = item.colorArgb.toComposeColor(),
                            fontSize = (20f * item.scale).sp,
                            fontFamily = fontFamily,
                            fontWeight = FontWeight.Bold,
                            fontStyle = if (item.fontStyle == TextFontStyle.NEON) FontStyle.Italic else FontStyle.Normal,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Active Caption Cue at Bottom Center
                editorState.captions.firstOrNull { playheadMs in it.startMs..it.endMs }?.let { cue ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.74f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp, start = 20.dp, end = 20.dp)
                    ) {
                        Text(
                            text = cue.text,
                            color = Color(0xFFFFE046),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                if (!isPlaying) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.52f),
                        modifier = Modifier.align(Alignment.Center).size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Play", tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                    }
                }

                if (isExporting) {
                    Box(
                        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.8f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp)
                        ) {
                            Text("Exporting ${editorState.exportResolution.label} MP4...", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { (exportProgress / 100f).coerceIn(0.05f, 1f) },
                                color = PulseCoral,
                                trackColor = SurfaceElevated,
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("$exportProgress%", color = NeonCyan, style = MaterialTheme.typography.labelLarge)
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(onClick = {
                                activeTransformer?.cancel()
                                activeTransformer = null
                                isExporting = false
                            }) {
                                Text("Cancel", color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        if (exportError != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = exportError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { exportError = null }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // 3. Transport + Multi-Track Timeline
        EditorTransportAndTimeline(
            state = editorState,
            playheadMs = playheadMs,
            isPlaying = isPlaying,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            onTogglePlay = { isPlaying = !isPlaying },
            onSeekMs = { targetMs ->
                playheadMs = targetMs
                if (exoPlayer != null && hasVideoClip) {
                    val videoClips = editorState.clips.filter { !it.isImageSource }
                    var acc = 0L
                    var targetIdx = 0
                    var localPos = targetMs
                    for ((idx, c) in videoClips.withIndex()) {
                        if (targetMs <= acc + c.durationMs || idx == videoClips.lastIndex) {
                            targetIdx = idx
                            localPos = (targetMs - acc).coerceIn(0L, c.durationMs)
                            break
                        }
                        acc += c.durationMs
                    }
                    exoPlayer.seekTo(targetIdx, localPos)
                }
            },
            onUndo = {
                if (undoStack.isNotEmpty()) {
                    redoStack.add(editorState)
                    editorState = undoStack.removeAt(undoStack.lastIndex)
                }
            },
            onRedo = {
                if (redoStack.isNotEmpty()) {
                    undoStack.add(editorState)
                    editorState = redoStack.removeAt(redoStack.lastIndex)
                }
            },
            onToggleVideoMute = { pushState(editorState.copy(isVideoMuted = !editorState.isVideoMuted)) },
            onToggleMusicMute = { pushState(editorState.copy(isMusicMuted = !editorState.isMusicMuted)) },
            onSelectClip = { idx ->
                editorState = editorState.copy(selectedClipIndex = idx)
                activeTool = ProEditorTool.TRIM_SPLIT
            },
            onSelectTextOverlay = { id ->
                editingTextItem = editorState.textOverlays.firstOrNull { it.id == id }
                showTextSheet = true
            },
            onAddClipClick = {
                addClipLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            },
            onOpenAudioSheet = { showAudioSheet = true }
        )

        // 4. Active Tool Controls Deck + Scrollable Bottom Tool Strip
        ActiveToolControlDeck(
            activeTool = activeTool,
            state = editorState,
            playheadMs = playheadMs,
            isRecordingVoice = isRecordingVoice,
            doodleColorArgb = doodleColorArgb,
            doodleWidthDp = doodleWidthDp,
            onOpenAudioSheet = { showAudioSheet = true },
            onClearAudio = { pushState(editorState.copy(selectedAudio = null)) },
            onOpenTextEditor = { item ->
                editingTextItem = item
                showTextSheet = true
            },
            onToggleVoiceRecord = {
                if (isRecordingVoice) {
                    val file = voiceRecorder.stop()
                    isRecordingVoice = false
                    if (file != null) {
                        scope.launch {
                            val dur = ImageHelper.readVideoDurationMs(context, Uri.fromFile(file))
                            pushState(
                                editorState.copy(
                                    voiceoverUriString = Uri.fromFile(file).toString(),
                                    voiceoverDurationMs = dur
                                )
                            )
                        }
                    }
                } else {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        voiceRecorder.start().onSuccess { isRecordingVoice = true }
                            .onFailure { exportError = "Could not start microphone." }
                    } else {
                        recordPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
            },
            onClearVoiceover = { pushState(editorState.copy(voiceoverUriString = null, voiceoverDurationMs = 0L)) },
            onAddCaption = { text ->
                val start = playheadMs.coerceIn(0L, (editorState.totalDurationMs - 800L).coerceAtLeast(0L))
                val end = (start + 2200L).coerceAtMost(editorState.totalDurationMs)
                pushState(editorState.copy(captions = editorState.captions + CaptionCue(text = text.trim(), startMs = start, endMs = end)))
            },
            onQuickSplitCaptions = { script ->
                val words = script.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
                val chunks = words.chunked(4).map { it.joinToString(" ") }
                val stepMs = (editorState.totalDurationMs / chunks.size.coerceAtLeast(1)).coerceAtLeast(1200L)
                val cues = chunks.mapIndexed { i, line ->
                    val s = i * stepMs
                    val e = ((i + 1) * stepMs).coerceAtMost(editorState.totalDurationMs)
                    CaptionCue(text = line, startMs = s, endMs = e.coerceAtLeast(s + 500L))
                }
                pushState(editorState.copy(captions = editorState.captions + cues))
            },
            onDeleteCaption = { id ->
                pushState(editorState.copy(captions = editorState.captions.filterNot { it.id == id }))
            },
            onDoodleColorChange = { doodleColorArgb = it },
            onDoodleWidthChange = { doodleWidthDp = it },
            onUndoDoodle = {
                if (editorState.doodles.isNotEmpty()) {
                    pushState(editorState.copy(doodles = editorState.doodles.dropLast(1)))
                }
            },
            onClearDoodles = { pushState(editorState.copy(doodles = emptyList())) },
            onAdjustmentsChange = { adj -> editorState = editorState.copy(adjustments = adj) },
            onSelectFilter = { f -> pushState(editorState.copy(selectedFilter = f)) },
            onPickOverlayPhoto = {
                overlayImageLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onUpdateOverlayAlpha = { alpha ->
                editorState.pipOverlay?.let { pip ->
                    editorState = editorState.copy(pipOverlay = pip.copy(alpha = alpha))
                }
            },
            onClearOverlayPhoto = { pushState(editorState.copy(pipOverlay = null)) },
            onTriggerSoundFx = { sfx ->
                scope.launch {
                    val file = EditorAudioSynthesizer.ensureSoundFxFile(context, sfx)
                    soundPlayer.playFile(file)
                }
                pushState(editorState.copy(soundFxCues = editorState.soundFxCues + SoundFxCue(preset = sfx, atMs = playheadMs)))
            },
            onClearSoundFx = { pushState(editorState.copy(soundFxCues = emptyList())) },
            onAddSticker = { emoji ->
                pushState(editorState.copy(stickers = editorState.stickers + StickerOverlayItem(emoji = emoji)))
            },
            onClearStickers = { pushState(editorState.copy(stickers = emptyList())) },
            onTrimClip = { startMs, endMs ->
                val updated = editorState.clips.mapIndexed { idx, clip ->
                    if (idx == editorState.selectedClipIndex) clip.copy(trimStartMs = startMs, trimEndMs = endMs)
                    else clip
                }
                editorState = editorState.copy(clips = updated)
            },
            onSplitClipAtPlayhead = {
                val clip = editorState.clips.getOrNull(editorState.selectedClipIndex) ?: return@ActiveToolControlDeck
                var acc = 0L
                for (i in 0 until editorState.selectedClipIndex) acc += editorState.clips[i].durationMs
                val splitPoint = clip.trimStartMs + (playheadMs - acc)
                if (splitPoint > clip.trimStartMs + 500L && splitPoint < clip.trimEndMs - 500L) {
                    val left = clip.copy(id = UUID.randomUUID().toString(), trimEndMs = splitPoint, label = "${clip.label} A")
                    val right = clip.copy(id = UUID.randomUUID().toString(), trimStartMs = splitPoint, label = "${clip.label} B")
                    val mutable = editorState.clips.toMutableList()
                    mutable.removeAt(editorState.selectedClipIndex)
                    mutable.add(editorState.selectedClipIndex, left)
                    mutable.add(editorState.selectedClipIndex + 1, right)
                    pushState(editorState.copy(clips = mutable))
                }
            },
            onDeleteSelectedClip = {
                if (editorState.clips.size > 1) {
                    val mutable = editorState.clips.toMutableList()
                    mutable.removeAt(editorState.selectedClipIndex)
                    pushState(editorState.copy(clips = mutable, selectedClipIndex = 0))
                }
            },
            onRotateClick = { pushState(editorState.copy(rotationDegrees = (editorState.rotationDegrees + 90f) % 360f)) },
            onSpeedSelect = { speed -> pushState(editorState.copy(playbackSpeed = speed)) }
        )

        EditorBottomToolbar(
            activeTool = activeTool,
            onSelectTool = { tool ->
                activeTool = tool
                if (tool == ProEditorTool.AUDIO && editorState.selectedAudio == null) {
                    showAudioSheet = true
                }
            }
        )
    }

    if (showAudioSheet) {
        AudioBrowserBottomSheet(
            selectedAudio = editorState.selectedAudio,
            previewingTrackId = previewingTrackId,
            onDismiss = {
                soundPlayer.stop()
                previewingTrackId = null
                showAudioSheet = false
            },
            onPreviewTrack = { track ->
                if (previewingTrackId == track.id) {
                    soundPlayer.stop()
                    previewingTrackId = null
                } else {
                    previewingTrackId = track.id
                    scope.launch {
                        val file = EditorAudioSynthesizer.ensureTrackAudioFile(context, track, 8_000L)
                        soundPlayer.playFile(file) { previewingTrackId = null }
                    }
                }
            },
            onSelectTrack = { track ->
                soundPlayer.stop()
                previewingTrackId = null
                pushState(editorState.copy(selectedAudio = track, isMusicMuted = false))
                showAudioSheet = false
            },
            onPickDeviceAudio = {
                soundPlayer.stop()
                previewingTrackId = null
                pickAudioLauncher.launch("audio/*")
            }
        )
    }

    if (showTextSheet) {
        TextOverlayEditorSheet(
            initialItem = editingTextItem,
            totalDurationMs = editorState.totalDurationMs,
            onDismiss = { showTextSheet = false },
            onSave = { saved ->
                val exists = editorState.textOverlays.any { it.id == saved.id }
                val updated = if (exists) {
                    editorState.textOverlays.map { if (it.id == saved.id) saved else it }
                } else {
                    editorState.textOverlays + saved
                }
                pushState(editorState.copy(textOverlays = updated))
                showTextSheet = false
            },
            onDelete = { id ->
                pushState(editorState.copy(textOverlays = editorState.textOverlays.filterNot { it.id == id }))
                showTextSheet = false
            }
        )
    }

    if (showTitleDialog) {
        var draftTitle by remember { mutableStateOf(editorState.projectTitle) }
        AlertDialog(
            onDismissRequest = { showTitleDialog = false },
            containerColor = SurfaceElevated,
            title = { Text("Rename Project") },
            text = {
                OutlinedTextField(
                    value = draftTitle,
                    onValueChange = { draftTitle = it.take(40) },
                    singleLine = true,
                    label = { Text("Project title") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (draftTitle.isNotBlank()) {
                        pushState(editorState.copy(projectTitle = draftTitle.trim()), recordUndo = false)
                    }
                    showTitleDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showTitleDialog = false }) { Text("Cancel") }
            }
        )
    }
}

private fun composePreviewColorFilter(state: EditorEditableState): ColorFilter? {
    val base = when (state.selectedFilter) {
        VideoFilterPreset.ORIGINAL -> ColorMatrix()
        VideoFilterPreset.NOIR -> ColorMatrix().apply { setToSaturation(0f) }
        VideoFilterPreset.VIVID -> ColorMatrix().apply { setToSaturation(1.45f) }
        VideoFilterPreset.WARM_SUNSET -> ColorMatrix(
            floatArrayOf(
                1.14f, 0f, 0f, 0f, 12f,
                0f, 1.02f, 0f, 0f, 4f,
                0f, 0f, 0.88f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        VideoFilterPreset.CYBER_COOL -> ColorMatrix(
            floatArrayOf(
                0.92f, 0f, 0f, 0f, 0f,
                0f, 1.05f, 0f, 0f, 6f,
                0f, 0f, 1.18f, 0f, 14f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }
    if (state.adjustments.isDefault && state.selectedFilter == VideoFilterPreset.ORIGINAL) return null
    val sat = (1f + state.adjustments.saturation).coerceIn(0f, 2f)
    val satMatrix = ColorMatrix().apply { setToSaturation(sat) }
    val c = (1f + state.adjustments.contrast).coerceIn(0.5f, 1.6f)
    val bOffset = state.adjustments.brightness * 120f
    val wOffset = state.adjustments.warmth * 45f
    val adjMatrix = ColorMatrix(
        floatArrayOf(
            c, 0f, 0f, 0f, bOffset + wOffset,
            0f, c, 0f, 0f, bOffset,
            0f, 0f, c, 0f, bOffset - wOffset,
            0f, 0f, 0f, 1f, 0f
        )
    )
    base.timesAssign(satMatrix)
    base.timesAssign(adjMatrix)
    return ColorFilter.colorMatrix(base)
}

private fun buildProEditSummary(state: EditorEditableState, durationMs: Long): String {
    val parts = mutableListOf(formatEditorTime(durationMs))
    if (state.clips.size > 1) parts.add("${state.clips.size} clips")
    if (state.selectedFilter != VideoFilterPreset.ORIGINAL) parts.add(state.selectedFilter.label)
    if (state.textOverlays.isNotEmpty()) parts.add("${state.textOverlays.size} text")
    if (state.captions.isNotEmpty()) parts.add("${state.captions.size} captions")
    if (state.selectedAudio != null) parts.add(state.selectedAudio.title)
    if (state.playbackSpeed != 1.0f) parts.add("${state.playbackSpeed}x")
    return parts.joinToString(" • ")
}
