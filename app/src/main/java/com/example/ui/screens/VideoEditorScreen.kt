package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbFilter
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.model.StudioMediaPreset
import com.example.data.model.VideoFilterPreset
import com.example.ui.components.presetDrawableRes
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.SurfaceElevated
import com.example.util.ImageHelper
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

private enum class EditorTool(val label: String, val icon: ImageVector) {
    TRIM("Trim", Icons.Filled.ContentCut),
    FILTERS("Filters", Icons.Filled.AutoFixHigh),
    TRANSFORM("Adjust", Icons.Filled.Tune),
    TEXT("Text", Icons.Filled.TextFields),
    SPEED("Speed", Icons.Filled.Speed)
}

data class EditedVideoOutput(
    val exportedUri: Uri,
    val thumbnailBase64: String?,
    val durationMs: Long,
    val summaryLabel: String
)

@OptIn(UnstableApi::class)
@Composable
fun VideoEditorScreen(
    sourceVideoUri: Uri?,
    sourcePreset: StudioMediaPreset?,
    onCancel: () -> Unit,
    onExportComplete: (EditedVideoOutput) -> Unit
) {
    BackHandler(onBack = onCancel)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val isImageToVideo = sourceVideoUri == null
    val effectiveSourceUri = remember(sourceVideoUri, sourcePreset) {
        sourceVideoUri ?: run {
            val resId = presetDrawableRes(sourcePreset?.key) ?: com.example.R.drawable.img_reel_neon_city_1796728817237
            Uri.parse("android.resource://${context.packageName}/$resId")
        }
    }

    var totalDurationMs by remember { mutableLongStateOf(if (isImageToVideo) 8_000L else 15_000L) }
    var trimStartMs by remember { mutableLongStateOf(0L) }
    var trimEndMs by remember { mutableLongStateOf(if (isImageToVideo) 6_000L else 15_000L) }

    var selectedFilter by remember { mutableStateOf(VideoFilterPreset.ORIGINAL) }
    var rotationDegrees by remember { mutableFloatStateOf(0f) }
    var isMuted by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var overlayText by remember { mutableStateOf("") }
    var activeTool by remember { mutableStateOf(EditorTool.TRIM) }
    var isPlaying by remember { mutableStateOf(true) }

    var isExporting by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableIntStateOf(0) }
    var exportError by remember { mutableStateOf<String?>(null) }
    var activeTransformer by remember { mutableStateOf<Transformer?>(null) }

    LaunchedEffect(sourceVideoUri) {
        if (sourceVideoUri != null) {
            val detected = ImageHelper.readVideoDurationMs(context, sourceVideoUri).coerceAtLeast(1500L)
            totalDurationMs = detected
            trimStartMs = 0L
            trimEndMs = detected
        }
    }

    val media3Effects = remember(selectedFilter, rotationDegrees) {
        buildMedia3Effects(selectedFilter, rotationDegrees, includePresentation = false)
    }

    val exoPlayer = remember(context, sourceVideoUri) {
        if (sourceVideoUri != null) {
            ExoPlayer.Builder(context).build().apply {
                repeatMode = Player.REPEAT_MODE_ALL
                playWhenReady = true
            }
        } else {
            null
        }
    }

    LaunchedEffect(exoPlayer, effectiveSourceUri, trimStartMs, trimEndMs, media3Effects) {
        if (exoPlayer != null && sourceVideoUri != null) {
            val safeEnd = trimEndMs.coerceAtLeast(trimStartMs + 500L)
            val clippedItem = MediaItem.Builder()
                .setUri(effectiveSourceUri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(trimStartMs)
                        .setEndPositionMs(safeEnd)
                        .build()
                )
                .build()
            exoPlayer.setVideoEffects(media3Effects)
            exoPlayer.setMediaItem(clippedItem)
            exoPlayer.prepare()
        }
    }

    LaunchedEffect(exoPlayer, isMuted, playbackSpeed, isPlaying) {
        if (exoPlayer != null) {
            exoPlayer.volume = if (isMuted) 0f else 1f
            exoPlayer.setPlaybackSpeed(playbackSpeed)
            exoPlayer.playWhenReady = isPlaying
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            exoPlayer?.release()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activeTransformer?.cancel()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    activeTransformer?.cancel()
                    onCancel()
                },
                modifier = Modifier.testTag("editor_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Cancel editing", tint = Color.White)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Reel Studio",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isImageToVideo) "Motion Clip • ${formatMs(trimEndMs - trimStartMs)}"
                    else "Trimmed • ${formatMs(trimEndMs - trimStartMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan
                )
            }

            Button(
                onClick = {
                    isExporting = true
                    exportProgress = 0
                    exportError = null
                    exportEditedVideo(
                        context = context,
                        sourceUri = effectiveSourceUri,
                        isImageSource = isImageToVideo,
                        trimStartMs = trimStartMs,
                        trimEndMs = trimEndMs,
                        filterPreset = selectedFilter,
                        rotationDegrees = rotationDegrees,
                        isMuted = isMuted,
                        onTransformerCreated = { activeTransformer = it },
                        onProgress = { pct -> exportProgress = pct },
                        onSuccess = { exportedFile ->
                            activeTransformer = null
                            scope.launch {
                                val thumb = ImageHelper.extractVideoThumbnailBase64(context, Uri.fromFile(exportedFile))
                                val duration = ImageHelper.readVideoDurationMs(context, Uri.fromFile(exportedFile))
                                isExporting = false
                                onExportComplete(
                                    EditedVideoOutput(
                                        exportedUri = Uri.fromFile(exportedFile),
                                        thumbnailBase64 = thumb,
                                        durationMs = duration,
                                        summaryLabel = buildEditSummary(
                                            filter = selectedFilter,
                                            rotation = rotationDegrees,
                                            muted = isMuted,
                                            speed = playbackSpeed,
                                            durationMs = duration
                                        )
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
                colors = ButtonDefaults.buttonColors(containerColor = PulseCoral, contentColor = Color.White),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                modifier = Modifier.testTag("editor_export_button")
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Export", fontWeight = FontWeight.Bold)
            }
        }

        // Video Preview Stage
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color.Black)
                .border(1.dp, BorderSubtle, RoundedCornerShape(22.dp))
                .clickable { isPlaying = !isPlaying }
        ) {
            if (exoPlayer != null) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        }
                    },
                    update = { view ->
                        if (view.player != exoPlayer) view.player = exoPlayer
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                val presetRes = presetDrawableRes(sourcePreset?.key) ?: com.example.R.drawable.img_reel_neon_city_1796728817237
                Image(
                    painter = painterResource(id = presetRes),
                    contentDescription = "Studio reel preview",
                    contentScale = ContentScale.Crop,
                    colorFilter = composeColorFilterForPreset(selectedFilter),
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = rotationDegrees }
                )
            }

            if (overlayText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp)
                ) {
                    Text(
                        text = overlayText,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            // Play / Pause pill
            if (!isPlaying) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.58f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Play preview",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            } else {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.4f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = "Tap to pause",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Active status pills
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (selectedFilter != VideoFilterPreset.ORIGINAL) {
                    EditorPreviewBadge(selectedFilter.label, NeonCyan)
                }
                if (playbackSpeed != 1.0f) {
                    EditorPreviewBadge("${playbackSpeed}x", PulseCoral)
                }
                if (isMuted) {
                    EditorPreviewBadge("Muted", Color.White)
                }
            }

            // Export Progress Overlay
            if (isExporting) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.78f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp)
                    ) {
                        Text(
                            text = "Rendering MP4 with Media3...",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { (exportProgress / 100f).coerceIn(0.05f, 1f) },
                            color = PulseCoral,
                            trackColor = SurfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "$exportProgress%",
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonCyan
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedButton(
                            onClick = {
                                activeTransformer?.cancel()
                                activeTransformer = null
                                isExporting = false
                            }
                        ) {
                            Text("Cancel Export", color = Color.White)
                        }
                    }
                }
            }
        }

        if (exportError != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Text(
                    text = exportError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        // Tool Controls Panel
        Surface(
            color = MidnightSurface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp, bottom = 12.dp)
            ) {
                // Active Tool Body
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(112.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    when (activeTool) {
                        EditorTool.TRIM -> {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Start: ${formatMs(trimStartMs)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NeonCyan
                                    )
                                    Text(
                                        text = "End: ${formatMs(trimEndMs)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PulseCoral
                                    )
                                }
                                RangeSlider(
                                    value = trimStartMs.toFloat()..trimEndMs.toFloat(),
                                    onValueChange = { range ->
                                        val minSpan = 1000f
                                        val s = range.start.coerceIn(0f, totalDurationMs.toFloat() - minSpan)
                                        val e = range.endInclusive.coerceIn(s + minSpan, totalDurationMs.toFloat())
                                        trimStartMs = s.toLong()
                                        trimEndMs = e.toLong()
                                    },
                                    valueRange = 0f..totalDurationMs.toFloat().coerceAtLeast(1500f),
                                    colors = SliderDefaults.colors(
                                        thumbColor = PulseCoral,
                                        activeTrackColor = PulseCoral,
                                        inactiveTrackColor = SurfaceElevated
                                    ),
                                    modifier = Modifier.testTag("editor_trim_slider")
                                )
                            }
                        }

                        EditorTool.FILTERS -> {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(VideoFilterPreset.entries) { preset ->
                                    val selected = preset == selectedFilter
                                    FilterChip(
                                        selected = selected,
                                        onClick = { selectedFilter = preset },
                                        label = { Text(preset.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PulseCoral,
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier.testTag("editor_filter_${preset.id}")
                                    )
                                }
                            }
                        }

                        EditorTool.TRANSFORM -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { rotationDegrees = (rotationDegrees + 90f) % 360f },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("editor_rotate_button")
                                ) {
                                    Icon(Icons.Filled.RotateRight, contentDescription = null, tint = NeonCyan)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Rotate ${rotationDegrees.toInt()}°", color = Color.White)
                                }
                                OutlinedButton(
                                    onClick = { isMuted = !isMuted },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("editor_mute_button")
                                ) {
                                    Icon(
                                        imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = null,
                                        tint = if (isMuted) PulseCoral else NeonCyan
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isMuted) "Muted" else "Sound On", color = Color.White)
                                }
                            }
                        }

                        EditorTool.TEXT -> {
                            OutlinedTextField(
                                value = overlayText,
                                onValueChange = { overlayText = it.take(40) },
                                label = { Text("On-screen text sticker") },
                                placeholder = { Text("e.g., Night Walk in Tokyo") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("editor_text_overlay_input")
                            )
                        }

                        EditorTool.SPEED -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(0.5f, 1.0f, 1.5f, 2.0f).forEach { speed ->
                                    val selected = playbackSpeed == speed
                                    FilterChip(
                                        selected = selected,
                                        onClick = { playbackSpeed = speed },
                                        label = { Text("${speed}x") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NeonCyan,
                                            selectedLabelColor = Color(0xFF002022)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("editor_speed_${speed}")
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Bottom Tool Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    EditorTool.entries.forEach { tool ->
                        val selected = tool == activeTool
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { activeTool = tool }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("editor_tool_${tool.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = tool.icon,
                                contentDescription = tool.label,
                                tint = if (selected) PulseCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tool.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorPreviewBadge(text: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.Black.copy(alpha = 0.6f),
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.6f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@OptIn(UnstableApi::class)
private fun buildMedia3Effects(
    filterPreset: VideoFilterPreset,
    rotationDegrees: Float,
    includePresentation: Boolean
): List<Effect> {
    val effects = mutableListOf<Effect>()
    if (rotationDegrees != 0f) {
        effects.add(
            ScaleAndRotateTransformation.Builder()
                .setRotationDegrees(rotationDegrees)
                .build()
        )
    }
    when (filterPreset) {
        VideoFilterPreset.ORIGINAL -> Unit
        VideoFilterPreset.NOIR -> {
            effects.add(RgbFilter.createGrayscaleFilter())
            effects.add(Contrast(0.22f))
        }
        VideoFilterPreset.VIVID -> {
            effects.add(
                HslAdjustment.Builder()
                    .adjustSaturation(38f)
                    .build()
            )
            effects.add(Contrast(0.14f))
        }
        VideoFilterPreset.WARM_SUNSET -> {
            effects.add(
                HslAdjustment.Builder()
                    .adjustHue(-12f)
                    .adjustSaturation(22f)
                    .adjustLightness(4f)
                    .build()
            )
        }
        VideoFilterPreset.CYBER_COOL -> {
            effects.add(
                HslAdjustment.Builder()
                    .adjustHue(16f)
                    .adjustSaturation(28f)
                    .build()
            )
            effects.add(Contrast(0.18f))
        }
    }
    if (includePresentation) {
        effects.add(Presentation.createForHeight(720))
    }
    return effects
}

private fun composeColorFilterForPreset(preset: VideoFilterPreset): ColorFilter? {
    return when (preset) {
        VideoFilterPreset.ORIGINAL -> null
        VideoFilterPreset.NOIR -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        VideoFilterPreset.VIVID -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.45f) })
        VideoFilterPreset.WARM_SUNSET -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    1.14f, 0f, 0f, 0f, 12f,
                    0f, 1.02f, 0f, 0f, 4f,
                    0f, 0f, 0.88f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        VideoFilterPreset.CYBER_COOL -> ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    0.92f, 0f, 0f, 0f, 0f,
                    0f, 1.05f, 0f, 0f, 6f,
                    0f, 0f, 1.18f, 0f, 14f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }
}

@OptIn(UnstableApi::class)
private fun exportEditedVideo(
    context: Context,
    sourceUri: Uri,
    isImageSource: Boolean,
    trimStartMs: Long,
    trimEndMs: Long,
    filterPreset: VideoFilterPreset,
    rotationDegrees: Float,
    isMuted: Boolean,
    onTransformerCreated: (Transformer) -> Unit,
    onProgress: (Int) -> Unit,
    onSuccess: (File) -> Unit,
    onError: (String) -> Unit
) {
    val outputFile = File(context.cacheDir, "bluetip_reel_${System.currentTimeMillis()}.mp4")
    val durationMs = (trimEndMs - trimStartMs).coerceAtLeast(1500L)

    val mediaItem = if (isImageSource) {
        MediaItem.Builder()
            .setUri(sourceUri)
            .setImageDurationMs(durationMs)
            .build()
    } else {
        MediaItem.Builder()
            .setUri(sourceUri)
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(trimStartMs)
                    .setEndPositionMs(trimEndMs.coerceAtLeast(trimStartMs + 500L))
                    .build()
            )
            .build()
    }

    val videoEffects = buildMedia3Effects(filterPreset, rotationDegrees, includePresentation = true)
    val editedItemBuilder = EditedMediaItem.Builder(mediaItem)
        .setRemoveAudio(isMuted || isImageSource)
        .setEffects(Effects(emptyList(), videoEffects))

    if (isImageSource) {
        editedItemBuilder.setFrameRate(30)
    }

    val mainHandler = Handler(Looper.getMainLooper())
    var finished = false

    val transformer = Transformer.Builder(context)
        .setVideoMimeType(MimeTypes.VIDEO_H264)
        .addListener(object : Transformer.Listener {
            override fun onCompleted(composition: Composition, result: ExportResult) {
                finished = true
                onProgress(100)
                onSuccess(outputFile)
            }

            override fun onError(
                composition: Composition,
                result: ExportResult,
                exception: ExportException
            ) {
                finished = true
                outputFile.delete()
                onError(exception.localizedMessage ?: "Failed to export edited video.")
            }
        })
        .build()

    onTransformerCreated(transformer)
    transformer.start(editedItemBuilder.build(), outputFile.absolutePath)

    val progressHolder = ProgressHolder()
    mainHandler.post(object : Runnable {
        override fun run() {
            if (finished) return
            val state = transformer.getProgress(progressHolder)
            if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                onProgress(progressHolder.progress)
            }
            if (!finished && state != Transformer.PROGRESS_STATE_NOT_STARTED) {
                mainHandler.postDelayed(this, 250L)
            }
        }
    })
}

private fun formatMs(ms: Long): String {
    val totalTenths = (ms.coerceAtLeast(0L) / 100L)
    val tenths = totalTenths % 10
    val totalSeconds = totalTenths / 10
    val seconds = totalSeconds % 60
    val minutes = totalSeconds / 60
    return String.format(Locale.US, "%02d:%02d.%d", minutes, seconds, tenths)
}

private fun buildEditSummary(
    filter: VideoFilterPreset,
    rotation: Float,
    muted: Boolean,
    speed: Float,
    durationMs: Long
): String {
    val parts = mutableListOf(formatMs(durationMs))
    if (filter != VideoFilterPreset.ORIGINAL) parts.add(filter.label)
    if (rotation != 0f) parts.add("${rotation.toInt()}°")
    if (speed != 1.0f) parts.add("${speed}x")
    if (muted) parts.add("Muted")
    return parts.joinToString(" • ")
}
