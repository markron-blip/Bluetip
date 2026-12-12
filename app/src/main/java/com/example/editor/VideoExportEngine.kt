package com.example.editor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Brightness
import androidx.media3.effect.CanvasOverlay
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbFilter
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.effect.SpeedChangeEffect
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.example.data.model.VideoFilterPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@OptIn(UnstableApi::class)
object VideoExportEngine {

    fun buildPreviewVideoEffects(
        filterPreset: VideoFilterPreset,
        adjustments: ColorAdjustments,
        rotationDegrees: Float
    ): List<Effect> = buildCoreVideoEffects(
        filterPreset = filterPreset,
        adjustments = adjustments,
        rotationDegrees = rotationDegrees,
        playbackSpeed = 1.0f,
        includeSpeedEffect = false
    )

    private fun buildCoreVideoEffects(
        filterPreset: VideoFilterPreset,
        adjustments: ColorAdjustments,
        rotationDegrees: Float,
        playbackSpeed: Float,
        includeSpeedEffect: Boolean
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
                effects.add(HslAdjustment.Builder().adjustSaturation(38f).build())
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

        if (adjustments.brightness != 0f) {
            effects.add(Brightness(adjustments.brightness.coerceIn(-0.6f, 0.6f)))
        }
        if (adjustments.contrast != 0f) {
            effects.add(Contrast(adjustments.contrast.coerceIn(-0.5f, 0.7f)))
        }
        if (adjustments.saturation != 0f || adjustments.warmth != 0f) {
            val hsl = HslAdjustment.Builder()
            if (adjustments.saturation != 0f) {
                hsl.adjustSaturation((adjustments.saturation * 80f).coerceIn(-95f, 95f))
            }
            if (adjustments.warmth != 0f) {
                hsl.adjustHue((-adjustments.warmth * 24f).coerceIn(-30f, 30f))
            }
            effects.add(hsl.build())
        }
        if (includeSpeedEffect && playbackSpeed != 1.0f) {
            effects.add(SpeedChangeEffect(playbackSpeed))
        }
        return effects
    }

    fun startExport(
        context: Context,
        scope: CoroutineScope,
        state: EditorEditableState,
        onTransformerCreated: (Transformer) -> Unit,
        onProgress: (Int) -> Unit,
        onSuccess: (File) -> Unit,
        onError: (String) -> Unit
    ) {
        scope.launch {
            try {
                // Pre-materialize image inputs and decode PiP bitmap on IO thread
                val preparedClips = withContext(Dispatchers.IO) {
                    state.clips.mapIndexed { idx, clip ->
                        if (clip.isImageSource) {
                            val pngFile = materializeImageToSafePng(
                                context = context,
                                sourceUri = Uri.parse(clip.sourceUriString),
                                index = idx,
                                targetW = state.exportResolution.width,
                                targetH = state.exportResolution.height
                            )
                            clip.copy(sourceUriString = Uri.fromFile(pngFile).toString())
                        } else {
                            clip
                        }
                    }
                }

                val pipBitmap = withContext(Dispatchers.IO) {
                    state.pipOverlay?.let { pip ->
                        decodeScaledBitmap(context, Uri.parse(pip.uriString), 480)
                    }
                }

                val audioTrackFile = withContext(Dispatchers.IO) {
                    when {
                        !state.voiceoverUriString.isNullOrBlank() -> {
                            val f = File(Uri.parse(state.voiceoverUriString).path.orEmpty())
                            if (f.exists() && f.length() > 100L) f else null
                        }
                        state.selectedAudio != null && !state.isMusicMuted -> {
                            EditorAudioSynthesizer.ensureTrackAudioFile(
                                context = context,
                                track = state.selectedAudio,
                                durationMs = state.totalDurationMs
                            )
                        }
                        state.soundFxCues.isNotEmpty() && !state.isMusicMuted -> {
                            EditorAudioSynthesizer.ensureSoundFxFile(
                                context = context,
                                preset = state.soundFxCues.first().preset
                            )
                        }
                        else -> null
                    }
                }

                runAttempt(
                    context = context,
                    state = state,
                    preparedClips = preparedClips,
                    pipBitmap = pipBitmap,
                    audioTrackFile = audioTrackFile,
                    attemptLevel = 1,
                    onTransformerCreated = onTransformerCreated,
                    onProgress = onProgress,
                    onSuccess = { out ->
                        pipBitmap?.recycle()
                        onSuccess(out)
                    },
                    onError = { msg ->
                        pipBitmap?.recycle()
                        onError(msg)
                    }
                )
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Unable to prepare media for export.")
            }
        }
    }

    private fun runAttempt(
        context: Context,
        state: EditorEditableState,
        preparedClips: List<VideoClipSegment>,
        pipBitmap: Bitmap?,
        audioTrackFile: File?,
        attemptLevel: Int,
        onTransformerCreated: (Transformer) -> Unit,
        onProgress: (Int) -> Unit,
        onSuccess: (File) -> Unit,
        onError: (String) -> Unit
    ) {
        val outputFile = File(context.cacheDir, "bluetip_reel_${System.currentTimeMillis()}.mp4")
        val targetRes = if (attemptLevel == 1) state.exportResolution else ExportResolution.HD
        val useAudioMix = attemptLevel == 1 && audioTrackFile != null
        val forceRemoveAllAudio = attemptLevel >= 3
        val includeOverlays = attemptLevel <= 2
        val includeSpeed = attemptLevel == 1 && state.playbackSpeed != 1.0f

        val videoEffects = buildCoreVideoEffects(
            filterPreset = state.selectedFilter,
            adjustments = state.adjustments,
            rotationDegrees = state.rotationDegrees,
            playbackSpeed = state.playbackSpeed,
            includeSpeedEffect = includeSpeed
        ).toMutableList()

        if (includeOverlays && hasAnyCanvasOverlay(state)) {
            val overlay = EditorBurnInOverlay(state = state, pipBitmap = pipBitmap)
            videoEffects.add(OverlayEffect(listOf(overlay)))
        }

        videoEffects.add(
            Presentation.createForWidthAndHeight(
                targetRes.width,
                targetRes.height,
                Presentation.LAYOUT_SCALE_TO_FIT
            )
        )

        val audioProcessors = mutableListOf<AudioProcessor>()
        if (includeSpeed) {
            val sonic = SonicAudioProcessor().apply {
                setSpeed(state.playbackSpeed)
            }
            audioProcessors.add(sonic)
        }

        val videoItems = preparedClips.map { clip ->
            val mediaItem = if (clip.isImageSource) {
                MediaItem.Builder()
                    .setUri(Uri.parse(clip.sourceUriString))
                    .setMimeType(MimeTypes.IMAGE_PNG)
                    .setImageDurationMs(clip.durationMs)
                    .build()
            } else {
                MediaItem.Builder()
                    .setUri(Uri.parse(clip.sourceUriString))
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(clip.trimStartMs.coerceAtLeast(0L))
                            .setEndPositionMs(clip.trimEndMs.coerceAtLeast(clip.trimStartMs + 500L))
                            .build()
                    )
                    .build()
            }

            EditedMediaItem.Builder(mediaItem)
                .setRemoveAudio(forceRemoveAllAudio || state.isVideoMuted || clip.isImageSource)
                .setEffects(Effects(if (clip.isImageSource) emptyList() else audioProcessors, videoEffects))
                .apply {
                    if (clip.isImageSource) {
                        setFrameRate(30)
                    }
                }
                .build()
        }

        val sequences = mutableListOf<EditedMediaItemSequence>()
        sequences.add(EditedMediaItemSequence.Builder(videoItems).build())

        if (useAudioMix && audioTrackFile != null) {
            val musicMediaItem = MediaItem.Builder()
                .setUri(Uri.fromFile(audioTrackFile))
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(0L)
                        .setEndPositionMs(state.totalDurationMs.coerceAtLeast(1500L))
                        .build()
                )
                .build()
            val editedAudio = EditedMediaItem.Builder(musicMediaItem)
                .setRemoveVideo(true)
                .build()
            sequences.add(
                EditedMediaItemSequence.Builder(setOf(C.TRACK_TYPE_AUDIO))
                    .addItem(editedAudio)
                    .build()
            )
        }

        val composition = Composition.Builder(sequences).build()
        val mainHandler = Handler(Looper.getMainLooper())
        var finished = false

        val encoderFactory = DefaultEncoderFactory.Builder(context)
            .setEnableFallback(true)
            .setEnableFormatFallback(true)
            .build()

        val transformer = Transformer.Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .setEncoderFactory(encoderFactory)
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
                    if (attemptLevel < 3) {
                        runAttempt(
                            context = context,
                            state = state,
                            preparedClips = preparedClips,
                            pipBitmap = pipBitmap,
                            audioTrackFile = audioTrackFile,
                            attemptLevel = attemptLevel + 1,
                            onTransformerCreated = onTransformerCreated,
                            onProgress = onProgress,
                            onSuccess = onSuccess,
                            onError = onError
                        )
                    } else {
                        onError(exception.localizedMessage ?: "Export failed on this device codec.")
                    }
                }
            })
            .build()

        onTransformerCreated(transformer)
        transformer.start(composition, outputFile.absolutePath)

        val progressHolder = ProgressHolder()
        mainHandler.post(object : Runnable {
            override fun run() {
                if (finished) return
                val progressState = transformer.getProgress(progressHolder)
                if (progressState == Transformer.PROGRESS_STATE_AVAILABLE) {
                    onProgress(progressHolder.progress)
                }
                if (!finished && progressState != Transformer.PROGRESS_STATE_NOT_STARTED) {
                    mainHandler.postDelayed(this, 250L)
                }
            }
        })
    }

    private fun hasAnyCanvasOverlay(state: EditorEditableState): Boolean {
        return state.textOverlays.isNotEmpty() ||
            state.captions.isNotEmpty() ||
            state.stickers.isNotEmpty() ||
            state.doodles.isNotEmpty() ||
            state.pipOverlay != null ||
            state.adjustments.vignette > 0.01f
    }

    private fun materializeImageToSafePng(
        context: Context,
        sourceUri: Uri,
        index: Int,
        targetW: Int,
        targetH: Int
    ): File {
        val outFile = File(context.cacheDir, "editor_src_frame_${index}_${targetW}x${targetH}.png")
        val raw = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        } ?: Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888).apply {
            eraseColor(android.graphics.Color.rgb(18, 22, 36))
        }

        val canvasBitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(canvasBitmap)
        canvas.drawColor(android.graphics.Color.BLACK)

        val scale = maxOf(
            targetW.toFloat() / raw.width.coerceAtLeast(1),
            targetH.toFloat() / raw.height.coerceAtLeast(1)
        )
        val drawW = raw.width * scale
        val drawH = raw.height * scale
        val left = (targetW - drawW) / 2f
        val top = (targetH - drawH) / 2f
        val matrix = Matrix().apply {
            postScale(scale, scale)
            postTranslate(left, top)
        }
        canvas.drawBitmap(raw, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        if (!raw.isRecycled) raw.recycle()

        FileOutputStream(outFile).use { fos ->
            canvasBitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
        }
        canvasBitmap.recycle()
        return outFile
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sample = 1
            while (bounds.outWidth / sample > maxDim * 2 || bounds.outHeight / sample > maxDim * 2) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        } catch (_: Exception) {
            null
        }
    }
}

@OptIn(UnstableApi::class)
private class EditorBurnInOverlay(
    private val state: EditorEditableState,
    private val pipBitmap: Bitmap?
) : CanvasOverlay(true) {

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pipPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    override fun onDraw(canvas: Canvas, presentationTimeUs: Long) {
        canvas.drawColor(android.graphics.Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        val w = canvas.width.toFloat().coerceAtLeast(1f)
        val h = canvas.height.toFloat().coerceAtLeast(1f)
        val timeMs = presentationTimeUs / 1000L

        // 1. Vignette
        if (state.adjustments.vignette > 0.01f) {
            val alpha = (state.adjustments.vignette * 190).toInt().coerceIn(0, 210)
            val vigPaint = Paint().apply {
                shader = RadialGradient(
                    w / 2f,
                    h / 2f,
                    maxOf(w, h) * 0.68f,
                    intArrayOf(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.argb(alpha, 0, 0, 0)
                    ),
                    floatArrayOf(0.45f, 1.0f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w, h, vigPaint)
        }

        // 2. Picture-in-Picture Photo Overlay
        val pip = state.pipOverlay
        if (pip != null && pipBitmap != null && !pipBitmap.isRecycled) {
            val pipW = w * pip.sizeFraction
            val pipH = pipW * (pipBitmap.height.toFloat() / pipBitmap.width.coerceAtLeast(1))
            val cx = pip.normX * w
            val cy = pip.normY * h
            val rect = RectF(cx - pipW / 2f, cy - pipH / 2f, cx + pipW / 2f, cy + pipH / 2f)
            pipPaint.alpha = (pip.alpha * 255).toInt().coerceIn(0, 255)
            canvas.drawBitmap(pipBitmap, null, rect, pipPaint)
        }

        // 3. Freehand Doodles
        state.doodles.forEach { stroke ->
            if (stroke.points.size >= 2) {
                strokePaint.color = stroke.colorArgb.toInt()
                strokePaint.strokeWidth = stroke.strokeWidthDp * (w / 360f)
                val path = Path()
                stroke.points.forEachIndexed { idx, pt ->
                    val px = pt.normX * w
                    val py = pt.normY * h
                    if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                canvas.drawPath(path, strokePaint)
            }
        }

        // 4. Stickers
        state.stickers.forEach { sticker ->
            textPaint.typeface = Typeface.DEFAULT
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = (w * 0.11f) * sticker.scale
            textPaint.color = android.graphics.Color.WHITE
            canvas.drawText(sticker.emoji, sticker.normX * w, sticker.normY * h, textPaint)
        }

        // 5. Timed Text Overlays
        state.textOverlays.forEach { item ->
            if (timeMs in item.startMs..item.endMs && item.text.isNotBlank()) {
                val baseSize = (w * 0.058f) * item.scale
                textPaint.textSize = baseSize
                textPaint.typeface = when (item.fontStyle) {
                    TextFontStyle.IMPACT -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    TextFontStyle.CLASSIC -> Typeface.SERIF
                    TextFontStyle.NEON -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC)
                    TextFontStyle.TYPEWRITER -> Typeface.MONOSPACE
                }
                textPaint.textAlign = Paint.Align.CENTER
                val textW = textPaint.measureText(item.text)
                val fm = textPaint.fontMetrics
                val textH = fm.descent - fm.ascent
                val cx = item.normX * w
                val cy = item.normY * h

                if (item.hasBackground) {
                    val padX = baseSize * 0.5f
                    val padY = baseSize * 0.25f
                    val rect = RectF(
                        cx - textW / 2f - padX,
                        cy + fm.ascent - padY,
                        cx + textW / 2f + padX,
                        cy + fm.descent + padY
                    )
                    bgPaint.color = item.bgColorArgb.toInt()
                    canvas.drawRoundRect(rect, 18f, 18f, bgPaint)
                }
                textPaint.color = item.colorArgb.toInt()
                canvas.drawText(item.text, cx, cy, textPaint)
            }
        }

        // 6. Timed Captions at bottom center
        state.captions.firstOrNull { timeMs in it.startMs..it.endMs }?.let { cue ->
            if (cue.text.isNotBlank()) {
                val capSize = w * 0.048f
                textPaint.textSize = capSize
                textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textPaint.textAlign = Paint.Align.CENTER
                val textW = textPaint.measureText(cue.text)
                val fm = textPaint.fontMetrics
                val cx = w / 2f
                val cy = h * 0.84f
                val rect = RectF(
                    cx - textW / 2f - 24f,
                    cy + fm.ascent - 12f,
                    cx + textW / 2f + 24f,
                    cy + fm.descent + 12f
                )
                bgPaint.color = android.graphics.Color.argb(190, 10, 14, 24)
                canvas.drawRoundRect(rect, 16f, 16f, bgPaint)
                textPaint.color = android.graphics.Color.rgb(255, 224, 70)
                canvas.drawText(cue.text, cx, cy, textPaint)
            }
        }
    }
}
