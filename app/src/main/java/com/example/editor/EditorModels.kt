package com.example.editor

import android.net.Uri
import androidx.compose.ui.graphics.Color
import com.example.data.model.VideoFilterPreset
import java.util.UUID

enum class ExportResolution(val label: String, val width: Int, val height: Int) {
    HD("HD", 720, 1280),
    FHD("FHD", 1088, 1920)
}

enum class TextFontStyle(val label: String) {
    IMPACT("Impact"),
    CLASSIC("Classic"),
    NEON("Neon"),
    TYPEWRITER("Mono")
}

enum class TextAlignOption(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}

data class ColorAdjustments(
    val brightness: Float = 0f,    // -0.5f .. +0.5f
    val contrast: Float = 0f,      // -0.4f .. +0.6f
    val saturation: Float = 0f,    // -1.0f .. +1.0f
    val warmth: Float = 0f,        // -0.5f .. +0.5f
    val vignette: Float = 0f       // 0f .. 1f
) {
    val isDefault: Boolean
        get() = brightness == 0f && contrast == 0f && saturation == 0f && warmth == 0f && vignette == 0f
}

data class VideoClipSegment(
    val id: String = UUID.randomUUID().toString(),
    val sourceUriString: String,
    val isImageSource: Boolean,
    val sourceDurationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = sourceDurationMs,
    val label: String = "Clip"
) {
    val durationMs: Long
        get() = (trimEndMs - trimStartMs).coerceAtLeast(500L)
}

data class TextOverlayItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val normX: Float = 0.5f,
    val normY: Float = 0.45f,
    val colorArgb: Long = 0xFFFFFFFF,
    val hasBackground: Boolean = true,
    val bgColorArgb: Long = 0xAA000000,
    val fontStyle: TextFontStyle = TextFontStyle.IMPACT,
    val align: TextAlignOption = TextAlignOption.CENTER,
    val scale: Float = 1.0f,
    val startMs: Long = 0L,
    val endMs: Long = 15_000L
)

data class CaptionCue(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val startMs: Long,
    val endMs: Long
)

data class StickerOverlayItem(
    val id: String = UUID.randomUUID().toString(),
    val emoji: String,
    val normX: Float = 0.72f,
    val normY: Float = 0.28f,
    val scale: Float = 1.0f
)

data class PipOverlayItem(
    val uriString: String,
    val normX: Float = 0.75f,
    val normY: Float = 0.22f,
    val sizeFraction: Float = 0.28f,
    val alpha: Float = 0.92f
)

data class DoodlePoint(val normX: Float, val normY: Float)

data class DoodleStroke(
    val id: String = UUID.randomUUID().toString(),
    val points: List<DoodlePoint>,
    val colorArgb: Long,
    val strokeWidthDp: Float
)

enum class SoundFxPreset(
    val id: String,
    val label: String,
    val emoji: String,
    val durationMs: Long
) {
    WHOOSH("whoosh", "Whoosh", "💨", 650L),
    POP("pop", "Pop", "🫧", 260L),
    BASS_DROP("bass_drop", "Bass Drop", "🔊", 900L),
    RISER("riser", "Riser", "📈", 1100L),
    SHUTTER("shutter", "Shutter", "📸", 220L),
    DING("ding", "Ding", "🔔", 550L)
}

data class SoundFxCue(
    val id: String = UUID.randomUUID().toString(),
    val preset: SoundFxPreset,
    val atMs: Long
)

enum class AudioCategory(val label: String) {
    FOR_YOU("For you"),
    TRENDING("Trending"),
    ORIGINAL("Original audio"),
    ROYALTY_FREE("Royalty-free")
}

data class AudioTrackOption(
    val id: String,
    val title: String,
    val artist: String,
    val durationLabel: String,
    val category: AudioCategory,
    val bpm: Int,
    val baseFreqHz: Float,
    val localUriString: String? = null
)

object EditorAudioCatalog {
    val builtInTracks: List<AudioTrackOption> = listOf(
        AudioTrackOption("trk_neon_pulse", "Neon Drift", "Aurex • Studio", "0:15", AudioCategory.FOR_YOU, 118, 220f),
        AudioTrackOption("trk_midnight_heist", "Midnight Skyline", "Kairo Beats", "0:18", AudioCategory.TRENDING, 126, 174.6f),
        AudioTrackOption("trk_tokyo_rain", "Tokyo Rain Loop", "Lo-Fi Lab", "0:16", AudioCategory.FOR_YOU, 92, 196f),
        AudioTrackOption("trk_golden_synth", "Golden Hour Synth", "Analog 88", "0:15", AudioCategory.ROYALTY_FREE, 104, 246.9f),
        AudioTrackOption("trk_bass_surge", "Velocity Surge", "Vexel", "0:14", AudioCategory.TRENDING, 134, 146.8f),
        AudioTrackOption("trk_ambient_summit", "Summit Dawn", "Alpine Mix", "0:20", AudioCategory.ROYALTY_FREE, 84, 261.6f),
        AudioTrackOption("trk_creator_room", "Creator Voice Bed", "Original Mix", "0:15", AudioCategory.ORIGINAL, 96, 185f)
    )

    val textColorPalette: List<Long> = listOf(
        0xFFFFFFFF, // White
        0xFFFFD400, // Yellow
        0xFFFF3B6B, // Pulse Coral
        0xFF00E5FF, // Neon Cyan
        0xFF39FF88, // Mint
        0xFFFF7A00, // Amber
        0xFFB56BFF, // Violet
        0xFF11131A  // Obsidian Black
    )

    val stickerChoices: List<String> = listOf(
        "🔥", "⚡", "🎬", "✨", "💯", "🎵", "📍", "🚀", "❤️", "👀", "🏆", "🎧"
    )
}

data class EditorEditableState(
    val projectTitle: String = "New project",
    val clips: List<VideoClipSegment>,
    val selectedClipIndex: Int = 0,
    val selectedFilter: VideoFilterPreset = VideoFilterPreset.ORIGINAL,
    val adjustments: ColorAdjustments = ColorAdjustments(),
    val rotationDegrees: Float = 0f,
    val playbackSpeed: Float = 1.0f,
    val isVideoMuted: Boolean = false,
    val isMusicMuted: Boolean = false,
    val musicVolume: Float = 0.7f,
    val selectedAudio: AudioTrackOption? = null,
    val voiceoverUriString: String? = null,
    val voiceoverDurationMs: Long = 0L,
    val textOverlays: List<TextOverlayItem> = emptyList(),
    val captions: List<CaptionCue> = emptyList(),
    val stickers: List<StickerOverlayItem> = emptyList(),
    val pipOverlay: PipOverlayItem? = null,
    val doodles: List<DoodleStroke> = emptyList(),
    val soundFxCues: List<SoundFxCue> = emptyList(),
    val exportResolution: ExportResolution = ExportResolution.HD
) {
    val totalDurationMs: Long
        get() = clips.sumOf { it.durationMs }.coerceAtLeast(1500L)
}

data class EditorProjectDraft(
    val id: String,
    val title: String,
    val sourceUriString: String,
    val isImageSource: Boolean,
    val durationMs: Long,
    val sizeLabel: String,
    val updatedAtMs: Long,
    val thumbnailBase64: String? = null,
    val filterId: String = VideoFilterPreset.ORIGINAL.id,
    val textCount: Int = 0,
    val audioTitle: String? = null
)

fun Long.toComposeColor(): Color = Color(this.toInt())
