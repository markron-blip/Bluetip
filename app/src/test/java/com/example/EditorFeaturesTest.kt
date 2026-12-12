package com.example

import com.example.data.model.VideoFilterPreset
import com.example.editor.CaptionCue
import com.example.editor.ColorAdjustments
import com.example.editor.EditorAudioCatalog
import com.example.editor.EditorEditableState
import com.example.editor.ExportResolution
import com.example.editor.SoundFxPreset
import com.example.editor.TextOverlayItem
import com.example.editor.VideoClipSegment
import com.example.editor.VideoExportEngine
import com.example.ui.editor.formatEditorTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorFeaturesTest {

    @Test
    fun editorEditableState_computesTotalDurationAcrossMultipleClips() {
        val state = EditorEditableState(
            clips = listOf(
                VideoClipSegment(sourceUriString = "file:///a.mp4", isImageSource = false, sourceDurationMs = 10_000L, trimStartMs = 1_000L, trimEndMs = 5_000L),
                VideoClipSegment(sourceUriString = "file:///b.mp4", isImageSource = false, sourceDurationMs = 8_000L, trimStartMs = 0L, trimEndMs = 6_500L)
            ),
            textOverlays = listOf(TextOverlayItem(text = "WAIT WHAT?!", startMs = 0L, endMs = 4_000L)),
            captions = listOf(CaptionCue(text = "5 STAR DOGFIGHT", startMs = 4_000L, endMs = 8_000L)),
            exportResolution = ExportResolution.FHD
        )
        assertEquals(10_500L, state.totalDurationMs)
        assertEquals(1088, state.exportResolution.width)
        assertEquals(1920, state.exportResolution.height)
    }

    @Test
    fun colorAdjustments_andOverlays_storeExpectedValues() {
        assertTrue(ColorAdjustments().isDefault)
        val tweaked = ColorAdjustments(brightness = 0.2f, contrast = 0.15f, saturation = 0.3f, warmth = -0.1f, vignette = 0.4f)
        assertFalse(tweaked.isDefault)
        val state = EditorEditableState(
            clips = listOf(VideoClipSegment(sourceUriString = "file:///a.mp4", isImageSource = false, sourceDurationMs = 5_000L)),
            adjustments = tweaked,
            selectedFilter = VideoFilterPreset.CYBER_COOL,
            playbackSpeed = 1.5f,
            rotationDegrees = 90f
        )
        assertEquals(VideoFilterPreset.CYBER_COOL, state.selectedFilter)
        assertEquals(1.5f, state.playbackSpeed, 0.001f)
        assertEquals(90f, state.rotationDegrees, 0.001f)
    }

    @Test
    fun audioCatalog_soundFx_andTimeFormatting_workCorrectly() {
        assertTrue(EditorAudioCatalog.builtInTracks.size >= 6)
        assertTrue(SoundFxPreset.entries.size >= 6)
        assertEquals("0:00.0", formatEditorTime(0L))
        assertEquals("0:15.2", formatEditorTime(15_200L))
    }
}
