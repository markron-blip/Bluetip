package com.example.ui.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Filter
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.VideoFilterPreset
import com.example.editor.AudioCategory
import com.example.editor.AudioTrackOption
import com.example.editor.CaptionCue
import com.example.editor.ColorAdjustments
import com.example.editor.EditorAudioCatalog
import com.example.editor.EditorEditableState
import com.example.editor.SoundFxPreset
import com.example.editor.TextAlignOption
import com.example.editor.TextFontStyle
import com.example.editor.TextOverlayItem
import com.example.editor.toComposeColor
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.SurfaceElevated

enum class ProEditorTool(val label: String, val icon: ImageVector) {
    AUDIO("Audio", Icons.Filled.MusicNote),
    TEXT("Text", Icons.Filled.TextFields),
    VOICE("Voice", Icons.Filled.Mic),
    CAPTIONS("Captions", Icons.Filled.ClosedCaption),
    DOODLES("Doodles", Icons.Filled.Brush),
    ADJUST("Adjust", Icons.Filled.Tune),
    FILTERS("Filters", Icons.Filled.Filter),
    OVERLAY("Overlay", Icons.Filled.Layers),
    SOUND_FX("Sound FX", Icons.Filled.SurroundSound),
    STICKER("Sticker", Icons.Filled.EmojiEmotions),
    TRIM_SPLIT("Trim/Split", Icons.Filled.ContentCut),
    SPEED("Speed", Icons.Filled.Speed)
}

@Composable
fun EditorBottomToolbar(
    activeTool: ProEditorTool,
    onSelectTool: (ProEditorTool) -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .background(MidnightSurface)
            .padding(vertical = 8.dp),
        contentPadding = PaddingValues(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(ProEditorTool.entries) { tool ->
            val selected = tool == activeTool
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) PulseCoral.copy(alpha = 0.16f) else Color.Transparent)
                    .clickable { onSelectTool(tool) }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("editor_tool_${tool.name.lowercase()}")
            ) {
                Icon(
                    imageVector = tool.icon,
                    contentDescription = tool.label,
                    tint = if (selected) PulseCoral else Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = tool.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) Color.White else Color.White.copy(alpha = 0.7f),
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
fun ActiveToolControlDeck(
    activeTool: ProEditorTool,
    state: EditorEditableState,
    playheadMs: Long,
    isRecordingVoice: Boolean,
    doodleColorArgb: Long,
    doodleWidthDp: Float,
    onOpenAudioSheet: () -> Unit,
    onClearAudio: () -> Unit,
    onOpenTextEditor: (TextOverlayItem?) -> Unit,
    onToggleVoiceRecord: () -> Unit,
    onClearVoiceover: () -> Unit,
    onAddCaption: (String) -> Unit,
    onQuickSplitCaptions: (String) -> Unit,
    onDeleteCaption: (String) -> Unit,
    onDoodleColorChange: (Long) -> Unit,
    onDoodleWidthChange: (Float) -> Unit,
    onUndoDoodle: () -> Unit,
    onClearDoodles: () -> Unit,
    onAdjustmentsChange: (ColorAdjustments) -> Unit,
    onSelectFilter: (VideoFilterPreset) -> Unit,
    onPickOverlayPhoto: () -> Unit,
    onUpdateOverlayAlpha: (Float) -> Unit,
    onClearOverlayPhoto: () -> Unit,
    onTriggerSoundFx: (SoundFxPreset) -> Unit,
    onClearSoundFx: () -> Unit,
    onAddSticker: (String) -> Unit,
    onClearStickers: () -> Unit,
    onTrimClip: (Long, Long) -> Unit,
    onSplitClipAtPlayhead: () -> Unit,
    onDeleteSelectedClip: () -> Unit,
    onRotateClick: () -> Unit,
    onSpeedSelect: (Float) -> Unit
) {
    Surface(
        color = ObsidianBg,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 104.dp, max = 148.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            when (activeTool) {
                ProEditorTool.AUDIO -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onOpenAudioSheet,
                            colors = ButtonDefaults.buttonColors(containerColor = PulseCoral),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).testTag("editor_browse_audio_button")
                        ) {
                            Icon(Icons.Filled.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(state.selectedAudio?.title ?: "Browse Audio Library", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (state.selectedAudio != null) {
                            OutlinedButton(onClick = onClearAudio, shape = RoundedCornerShape(14.dp)) {
                                Text("Remove", color = PulseCoral)
                            }
                        }
                    }
                }

                ProEditorTool.TEXT -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { onOpenTextEditor(null) },
                                colors = ButtonDefaults.buttonColors(containerColor = PulseCoral),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("editor_add_text_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Text")
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(state.textOverlays, key = { it.id }) { item ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { onOpenTextEditor(item) },
                                        label = { Text(item.text, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Tip: Drag text directly on the video preview to reposition.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                ProEditorTool.VOICE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onToggleVoiceRecord,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRecordingVoice) Color(0xFFE53935) else PulseCoral
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).testTag("editor_voice_record_button")
                        ) {
                            Icon(
                                imageVector = if (isRecordingVoice) Icons.Filled.Stop else Icons.Filled.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (isRecordingVoice) "Stop Voiceover"
                                else if (state.voiceoverUriString != null) "Re-record Voiceover"
                                else "Record Voiceover"
                            )
                        }
                        if (state.voiceoverUriString != null && !isRecordingVoice) {
                            OutlinedButton(onClick = onClearVoiceover, shape = RoundedCornerShape(14.dp)) {
                                Text("Clear", color = PulseCoral)
                            }
                        }
                    }
                }

                ProEditorTool.CAPTIONS -> {
                    var captionInput by remember { mutableStateOf("") }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = captionInput,
                                onValueChange = { captionInput = it.take(120) },
                                placeholder = { Text("Type caption or script line...") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("editor_caption_input")
                            )
                            Button(
                                onClick = {
                                    if (captionInput.isNotBlank()) {
                                        if (captionInput.split(" ").size >= 6) {
                                            onQuickSplitCaptions(captionInput)
                                        } else {
                                            onAddCaption(captionInput)
                                        }
                                        captionInput = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = Color.Black),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("editor_add_caption_button")
                            ) {
                                Text("Add", fontWeight = FontWeight.Bold)
                            }
                        }
                        if (state.captions.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(state.captions, key = { it.id }) { cue ->
                                    FilterChip(
                                        selected = playheadMs in cue.startMs..cue.endMs,
                                        onClick = { onDeleteCaption(cue.id) },
                                        label = { Text("${formatEditorTime(cue.startMs)}: ${cue.text}") },
                                        trailingIcon = { Icon(Icons.Filled.Close, contentDescription = "Remove caption", modifier = Modifier.size(14.dp)) }
                                    )
                                }
                            }
                        }
                    }
                }

                ProEditorTool.DOODLES -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                EditorAudioCatalog.textColorPalette.take(6).forEach { argb ->
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(argb.toComposeColor())
                                            .border(
                                                width = if (doodleColorArgb == argb) 2.5.dp else 1.dp,
                                                color = if (doodleColorArgb == argb) Color.White else BorderSubtle,
                                                shape = CircleShape
                                            )
                                            .clickable { onDoodleColorChange(argb) }
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = onUndoDoodle, enabled = state.doodles.isNotEmpty()) {
                                    Text("Undo Stroke", color = NeonCyan)
                                }
                                TextButton(onClick = onClearDoodles, enabled = state.doodles.isNotEmpty()) {
                                    Text("Clear", color = PulseCoral)
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Brush", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Slider(
                                value = doodleWidthDp,
                                onValueChange = onDoodleWidthChange,
                                valueRange = 2f..16f,
                                colors = SliderDefaults.colors(thumbColor = PulseCoral, activeTrackColor = PulseCoral),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                ProEditorTool.ADJUST -> {
                    var selectedMetric by remember { mutableStateOf("Brightness") }
                    val metrics = listOf("Brightness", "Contrast", "Saturation", "Warmth", "Vignette")
                    val adj = state.adjustments
                    val currentVal = when (selectedMetric) {
                        "Brightness" -> adj.brightness
                        "Contrast" -> adj.contrast
                        "Saturation" -> adj.saturation
                        "Warmth" -> adj.warmth
                        else -> adj.vignette
                    }
                    val valueRange = when (selectedMetric) {
                        "Brightness" -> -0.45f..0.45f
                        "Contrast" -> -0.35f..0.55f
                        "Saturation" -> -1f..1f
                        "Warmth" -> -0.45f..0.45f
                        else -> 0f..1f
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(metrics) { metric ->
                                FilterChip(
                                    selected = selectedMetric == metric,
                                    onClick = { selectedMetric = metric },
                                    label = { Text(metric) }
                                )
                            }
                            item {
                                TextButton(onClick = { onAdjustmentsChange(ColorAdjustments()) }) {
                                    Text("Reset", color = PulseCoral)
                                }
                            }
                        }
                        Slider(
                            value = currentVal,
                            onValueChange = { v ->
                                val next = when (selectedMetric) {
                                    "Brightness" -> adj.copy(brightness = v)
                                    "Contrast" -> adj.copy(contrast = v)
                                    "Saturation" -> adj.copy(saturation = v)
                                    "Warmth" -> adj.copy(warmth = v)
                                    else -> adj.copy(vignette = v)
                                }
                                onAdjustmentsChange(next)
                            },
                            valueRange = valueRange,
                            colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                        )
                    }
                }

                ProEditorTool.FILTERS -> {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(VideoFilterPreset.entries) { preset ->
                            FilterChip(
                                selected = preset == state.selectedFilter,
                                onClick = { onSelectFilter(preset) },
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

                ProEditorTool.OVERLAY -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onPickOverlayPhoto,
                            colors = ButtonDefaults.buttonColors(containerColor = PulseCoral),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("editor_pick_overlay_button")
                        ) {
                            Icon(Icons.Filled.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (state.pipOverlay == null) "Add Photo Overlay" else "Change Overlay")
                        }
                        if (state.pipOverlay != null) {
                            Slider(
                                value = state.pipOverlay.alpha,
                                onValueChange = onUpdateOverlayAlpha,
                                valueRange = 0.25f..1f,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onClearOverlayPhoto) {
                                Icon(Icons.Filled.Delete, contentDescription = "Remove overlay", tint = PulseCoral)
                            }
                        }
                    }
                }

                ProEditorTool.SOUND_FX -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(SoundFxPreset.entries) { sfx ->
                                FilterChip(
                                    selected = state.soundFxCues.any { it.preset == sfx },
                                    onClick = { onTriggerSoundFx(sfx) },
                                    label = { Text("${sfx.emoji} ${sfx.label}") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NeonCyan,
                                        selectedLabelColor = Color.Black
                                    ),
                                    modifier = Modifier.testTag("editor_sfx_${sfx.id}")
                                )
                            }
                            if (state.soundFxCues.isNotEmpty()) {
                                item {
                                    TextButton(onClick = onClearSoundFx) {
                                        Text("Clear (${state.soundFxCues.size})", color = PulseCoral)
                                    }
                                }
                            }
                        }
                        Text(
                            text = "Tap any Sound FX to preview and drop at playhead (${formatEditorTime(playheadMs)}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                ProEditorTool.STICKER -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LazyRow(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(EditorAudioCatalog.stickerChoices) { emoji ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SurfaceElevated,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clickable { onAddSticker(emoji) }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(emoji, fontSize = 22.sp)
                                    }
                                }
                            }
                        }
                        if (state.stickers.isNotEmpty()) {
                            TextButton(onClick = onClearStickers) {
                                Text("Clear", color = PulseCoral)
                            }
                        }
                    }
                }

                ProEditorTool.TRIM_SPLIT -> {
                    val clip = state.clips.getOrNull(state.selectedClipIndex)
                    if (clip != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${formatEditorTime(clip.trimStartMs)} – ${formatEditorTime(clip.trimEndMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = onSplitClipAtPlayhead,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp).testTag("editor_split_button")
                                    ) {
                                        Text("Split", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                    }
                                    OutlinedButton(
                                        onClick = onRotateClick,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp).testTag("editor_rotate_button")
                                    ) {
                                        Icon(Icons.Filled.RotateRight, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text("${state.rotationDegrees.toInt()}°", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                    }
                                    if (state.clips.size > 1) {
                                        IconButton(onClick = onDeleteSelectedClip, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete segment", tint = PulseCoral, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                            RangeSlider(
                                value = clip.trimStartMs.toFloat()..clip.trimEndMs.toFloat(),
                                onValueChange = { range ->
                                    val minSpan = 800f
                                    val maxDur = clip.sourceDurationMs.toFloat().coerceAtLeast(1500f)
                                    val s = range.start.coerceIn(0f, maxDur - minSpan)
                                    val e = range.endInclusive.coerceIn(s + minSpan, maxDur)
                                    onTrimClip(s.toLong(), e.toLong())
                                },
                                valueRange = 0f..clip.sourceDurationMs.toFloat().coerceAtLeast(1500f),
                                colors = SliderDefaults.colors(
                                    thumbColor = PulseCoral,
                                    activeTrackColor = PulseCoral,
                                    inactiveTrackColor = SurfaceElevated
                                )
                            )
                        }
                    }
                }

                ProEditorTool.SPEED -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                            FilterChip(
                                selected = state.playbackSpeed == speed,
                                onClick = { onSpeedSelect(speed) },
                                label = { Text("${speed}x") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan,
                                    selectedLabelColor = Color.Black
                                ),
                                modifier = Modifier.weight(1f).testTag("editor_speed_$speed")
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioBrowserBottomSheet(
    selectedAudio: AudioTrackOption?,
    previewingTrackId: String?,
    onDismiss: () -> Unit,
    onPreviewTrack: (AudioTrackOption) -> Unit,
    onSelectTrack: (AudioTrackOption) -> Unit,
    onPickDeviceAudio: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(AudioCategory.FOR_YOU) }

    val filtered = remember(search, selectedCategory) {
        EditorAudioCatalog.builtInTracks.filter { track ->
            val matchesQuery = search.isBlank() ||
                track.title.contains(search, ignoreCase = true) ||
                track.artist.contains(search, ignoreCase = true)
            val matchesCat = search.isNotBlank() || track.category == selectedCategory || selectedCategory == AudioCategory.FOR_YOU
            matchesQuery && matchesCat
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Audio Library", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                OutlinedButton(onClick = onPickDeviceAudio, shape = RoundedCornerShape(50)) {
                    Icon(Icons.Filled.AudioFile, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import Audio", color = NeonCyan)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text("Search tracks, beats, moods...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AudioCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color.White,
                            selectedLabelColor = Color.Black
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filtered, key = { it.id }) { track ->
                    val isSelected = selectedAudio?.id == track.id
                    val isPreviewing = previewingTrackId == track.id
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceElevated,
                        border = if (isSelected) BorderStroke(1.5.dp, NeonCyan) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectTrack(track) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onPreviewTrack(track) },
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(PulseCoral.copy(alpha = 0.2f))
                            ) {
                                Icon(
                                    imageVector = if (isPreviewing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = "Preview track",
                                    tint = PulseCoral
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                                Text("${track.artist} • ${track.bpm} BPM • ${track.durationLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(
                                onClick = { onSelectTrack(track) },
                                colors = ButtonDefaults.buttonColors(containerColor = if (isSelected) NeonCyan else PulseCoral, contentColor = if (isSelected) Color.Black else Color.White),
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(if (isSelected) "Using" else "Use")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextOverlayEditorSheet(
    initialItem: TextOverlayItem?,
    totalDurationMs: Long,
    onDismiss: () -> Unit,
    onSave: (TextOverlayItem) -> Unit,
    onDelete: ((String) -> Unit)?
) {
    var text by remember { mutableStateOf(initialItem?.text.orEmpty()) }
    var colorArgb by remember { mutableLongStateOf(initialItem?.colorArgb ?: 0xFFFFFFFF) }
    var hasBg by remember { mutableStateOf(initialItem?.hasBackground ?: true) }
    var fontStyle by remember { mutableStateOf(initialItem?.fontStyle ?: TextFontStyle.IMPACT) }
    var align by remember { mutableStateOf(initialItem?.align ?: TextAlignOption.CENTER) }
    var scale by remember { mutableFloatStateOf(initialItem?.scale ?: 1.0f) }
    var startMs by remember { mutableLongStateOf(initialItem?.startMs ?: 0L) }
    var endMs by remember { mutableLongStateOf((initialItem?.endMs ?: totalDurationMs).coerceAtMost(totalDurationMs)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MidnightSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Edit Text Layer", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (initialItem != null && onDelete != null) {
                        IconButton(onClick = { onDelete(initialItem.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete text", tint = PulseCoral)
                        }
                    }
                    Button(
                        onClick = {
                            if (text.isNotBlank()) {
                                val base = initialItem ?: TextOverlayItem(text = text.trim())
                                onSave(
                                    base.copy(
                                        text = text.trim(),
                                        colorArgb = colorArgb,
                                        hasBackground = hasBg,
                                        fontStyle = fontStyle,
                                        align = align,
                                        scale = scale,
                                        startMs = startMs,
                                        endMs = endMs.coerceAtLeast(startMs + 500L)
                                    )
                                )
                            }
                        },
                        enabled = text.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("editor_text_finished_button")
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Finished", fontWeight = FontWeight.Bold)
                    }
                }
            }

            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(80) },
                placeholder = { Text("Text...") },
                singleLine = false,
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("editor_text_sheet_input")
            )

            // Font style & background pill toggle
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = hasBg,
                        onClick = { hasBg = !hasBg },
                        label = { Text(if (hasBg) "Pill: On" else "Pill: Off") }
                    )
                }
                items(TextFontStyle.entries) { style ->
                    FilterChip(
                        selected = fontStyle == style,
                        onClick = { fontStyle = style },
                        label = { Text(style.label) }
                    )
                }
            }

            // Color palette
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(EditorAudioCatalog.textColorPalette) { argb ->
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(argb.toComposeColor())
                            .border(
                                width = if (colorArgb == argb) 2.5.dp else 1.dp,
                                color = if (colorArgb == argb) NeonCyan else BorderSubtle,
                                shape = CircleShape
                            )
                            .clickable { colorArgb = argb }
                    )
                }
            }

            // Size & Timing range
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Size", style = MaterialTheme.typography.labelSmall, color = Color.White)
                Spacer(modifier = Modifier.width(10.dp))
                Slider(
                    value = scale,
                    onValueChange = { scale = it },
                    valueRange = 0.6f..1.8f,
                    modifier = Modifier.weight(1f)
                )
            }

            Column {
                Text(
                    text = "Timing: ${formatEditorTime(startMs)} – ${formatEditorTime(endMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan
                )
                RangeSlider(
                    value = startMs.toFloat()..endMs.toFloat(),
                    onValueChange = { r ->
                        val maxMs = totalDurationMs.toFloat().coerceAtLeast(1500f)
                        val s = r.start.coerceIn(0f, maxMs - 500f)
                        val e = r.endInclusive.coerceIn(s + 500f, maxMs)
                        startMs = s.toLong()
                        endMs = e.toLong()
                    },
                    valueRange = 0f..totalDurationMs.toFloat().coerceAtLeast(1500f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
