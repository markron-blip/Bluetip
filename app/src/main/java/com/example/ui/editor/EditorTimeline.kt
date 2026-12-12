package com.example.ui.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay5
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.editor.EditorEditableState
import com.example.ui.theme.AmberSpark
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.SurfaceElevated
import java.util.Locale

@Composable
fun EditorTransportAndTimeline(
    state: EditorEditableState,
    playheadMs: Long,
    isPlaying: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    onTogglePlay: () -> Unit,
    onSeekMs: (Long) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onToggleVideoMute: () -> Unit,
    onToggleMusicMute: () -> Unit,
    onSelectClip: (Int) -> Unit,
    onSelectTextOverlay: (String) -> Unit,
    onAddClipClick: () -> Unit,
    onOpenAudioSheet: () -> Unit
) {
    val totalMs = state.totalDurationMs.coerceAtLeast(1500L)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MidnightSurface)
    ) {
        // Transport & Undo/Redo Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${formatEditorTime(playheadMs)} / ${formatEditorTime(totalMs)}",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                fontWeight = FontWeight.Medium
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onSeekMs((playheadMs - 1000L).coerceAtLeast(0L)) },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(Icons.Filled.Replay5, contentDescription = "Back 1s", tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onTogglePlay)
                        .testTag("editor_play_pause_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.White
                        )
                    }
                }
                IconButton(
                    onClick = { onSeekMs((playheadMs + 1000L).coerceAtMost(totalMs)) },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(Icons.Filled.Forward10, contentDescription = "Forward 1s", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onUndo,
                    enabled = canUndo,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("editor_undo_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Undo",
                        tint = if (canUndo) Color.White else Color.White.copy(alpha = 0.28f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onRedo,
                    enabled = canRedo,
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("editor_redo_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Redo,
                        contentDescription = "Redo",
                        tint = if (canRedo) Color.White else Color.White.copy(alpha = 0.28f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Multi-Track Scrubbing Timeline
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            val timelineScroll = rememberScrollState()
            val pxPerSecond = 34.dp
            val totalSeconds = (totalMs / 1000f).coerceAtLeast(2f)
            val trackWidthDp = maxOf(maxWidth - 44.dp, pxPerSecond * totalSeconds)
            val density = LocalDensity.current
            val trackWidthPx = with(density) { trackWidthDp.toPx() }.coerceAtLeast(1f)
            val playheadX = ((playheadMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f) * trackWidthPx).toInt()

            Row(modifier = Modifier.fillMaxWidth()) {
                // Left Track Mute Controls Column
                Column(
                    modifier = Modifier
                        .width(34.dp)
                        .padding(top = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    IconButton(
                        onClick = onToggleMusicMute,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = if (state.isMusicMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.Filled.MusicNote,
                            contentDescription = "Mute added audio",
                            tint = if (state.isMusicMuted) PulseCoral else Color(0xFFB388FF),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    IconButton(
                        onClick = onToggleVideoMute,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = if (state.isVideoMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Mute clip audio",
                            tint = if (state.isVideoMuted) PulseCoral else NeonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Scrollable Multi-Track Area + Playhead
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(timelineScroll)
                ) {
                    Box(
                        modifier = Modifier
                            .width(trackWidthDp + 44.dp)
                            .pointerInput(totalMs, trackWidthPx) {
                                detectTapGestures { offset ->
                                    val ratio = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                                    onSeekMs((ratio * totalMs).toLong())
                                }
                            }
                            .pointerInput(totalMs, trackWidthPx) {
                                detectHorizontalDragGestures { change, _ ->
                                    change.consume()
                                    val ratio = (change.position.x / trackWidthPx).coerceIn(0f, 1f)
                                    onSeekMs((ratio * totalMs).toLong())
                                }
                            }
                    ) {
                        Column(
                            modifier = Modifier.width(trackWidthDp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // 1. Time Ruler (0s, 2s, 4s...)
                            val stepSec = 2
                            val tickCount = (totalSeconds.toInt() / stepSec).coerceAtLeast(1)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                for (i in 0..tickCount) {
                                    Text(
                                        text = "${i * stepSec}s",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.5f)
                                    )
                                }
                            }

                            // 2. Audio / Voiceover Lane
                            val audioLabel = when {
                                !state.voiceoverUriString.isNullOrBlank() -> "🎙 Voiceover (${formatEditorTime(state.voiceoverDurationMs)})"
                                state.selectedAudio != null -> "🎵 ${state.selectedAudio.title} • ${state.selectedAudio.artist}"
                                state.soundFxCues.isNotEmpty() -> "🔊 ${state.soundFxCues.size} Sound FX cue(s)"
                                else -> "+ Add Audio or Voiceover"
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (state.selectedAudio != null || !state.voiceoverUriString.isNullOrBlank()) {
                                    Color(0xFF5A2EA6).copy(alpha = if (state.isMusicMuted) 0.35f else 0.85f)
                                } else {
                                    SurfaceElevated
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(24.dp)
                                    .clickable(onClick = onOpenAudioSheet)
                                    .testTag("timeline_audio_lane")
                            ) {
                                Box(
                                    contentAlignment = Alignment.CenterStart,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                ) {
                                    Text(
                                        text = audioLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // 3. Text & Captions Lane (when any exist)
                            if (state.textOverlays.isNotEmpty() || state.captions.isNotEmpty() || state.stickers.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(22.dp)
                                ) {
                                    state.textOverlays.forEach { overlay ->
                                        val startFrac = (overlay.startMs.toFloat() / totalMs).coerceIn(0f, 0.95f)
                                        val endFrac = (overlay.endMs.toFloat() / totalMs).coerceIn(startFrac + 0.08f, 1f)
                                        val widthDp = trackWidthDp * (endFrac - startFrac)
                                        val offsetDp = trackWidthDp * startFrac
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = AmberSpark.copy(alpha = 0.85f),
                                            modifier = Modifier
                                                .offset(x = offsetDp)
                                                .width(widthDp.coerceAtLeast(48.dp))
                                                .fillMaxHeight()
                                                .clickable { onSelectTextOverlay(overlay.id) }
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.CenterStart,
                                                modifier = Modifier.padding(horizontal = 6.dp)
                                            ) {
                                                Text(
                                                    text = overlay.text,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.Black,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    if (state.textOverlays.isEmpty() && state.captions.isNotEmpty()) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = NeonCyan.copy(alpha = 0.35f),
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.padding(horizontal = 8.dp)) {
                                                Text(
                                                    text = "CC ${state.captions.size} Timed Captions",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = NeonCyan
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 4. Video Clips Filmstrip Lane + '+' Append Button
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                state.clips.forEachIndexed { idx, clip ->
                                    val fraction = (clip.durationMs.toFloat() / totalMs).coerceIn(0.15f, 1f)
                                    val isSelected = idx == state.selectedClipIndex
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = SurfaceElevated,
                                        border = BorderStroke(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) Color.White else BorderSubtle
                                        ),
                                        modifier = Modifier
                                            .weight(fraction)
                                            .fillMaxHeight()
                                            .clickable { onSelectClip(idx) }
                                            .testTag("timeline_clip_$idx")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    if (clip.isImageSource) Color(0xFF1F2740)
                                                    else Color(0xFF21313D)
                                                )
                                                .padding(horizontal = 8.dp),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            Text(
                                                text = "${clip.label} • ${formatEditorTime(clip.durationMs)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // '+' Add Clip button on right end of video track
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SurfaceElevated,
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier
                                .offset(x = trackWidthDp + 6.dp)
                                .align(Alignment.BottomStart)
                                .size(width = 34.dp, height = 42.dp)
                                .clickable(onClick = onAddClipClick)
                                .testTag("timeline_add_clip_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Add, contentDescription = "Add clip", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }

                        // Centered White Playhead Line
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(playheadX, 0) }
                                .width(2.dp)
                                .height(if (state.textOverlays.isNotEmpty() || state.captions.isNotEmpty()) 114.dp else 90.dp)
                                .background(Color.White)
                        )
                    }
                }
            }
        }
    }
}

fun formatEditorTime(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val tenths = (safe / 100L) % 10L
    val secs = (safe / 1000L) % 60L
    val mins = safe / 60_000L
    return String.format(Locale.US, "%d:%02d.%d", mins, secs, tenths)
}
