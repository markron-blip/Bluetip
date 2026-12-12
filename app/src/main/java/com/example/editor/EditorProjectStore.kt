package com.example.editor

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object EditorProjectStore {

    private const val DRAFTS_FILE = "bluetip_editor_drafts.json"

    suspend fun loadDrafts(context: Context): List<EditorProjectDraft> = withContext(Dispatchers.IO) {
        val file = File(context.filesDir, DRAFTS_FILE)
        if (!file.exists()) return@withContext emptyList()
        return@withContext try {
            val arr = JSONArray(file.readText())
            val list = mutableListOf<EditorProjectDraft>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                list.add(
                    EditorProjectDraft(
                        id = obj.optString("id"),
                        title = obj.optString("title", "Untitled"),
                        sourceUriString = obj.optString("sourceUriString"),
                        isImageSource = obj.optBoolean("isImageSource", false),
                        durationMs = obj.optLong("durationMs", 8000L),
                        sizeLabel = obj.optString("sizeLabel", "4.2 MB"),
                        updatedAtMs = obj.optLong("updatedAtMs", System.currentTimeMillis()),
                        thumbnailBase64 = obj.optString("thumbnailBase64").ifBlank { null },
                        filterId = obj.optString("filterId", "original"),
                        textCount = obj.optInt("textCount", 0),
                        audioTitle = obj.optString("audioTitle").ifBlank { null }
                    )
                )
            }
            list.sortedByDescending { it.updatedAtMs }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun saveDraft(context: Context, draft: EditorProjectDraft) = withContext(Dispatchers.IO) {
        val existing = loadDrafts(context).filterNot { it.id == draft.id }.toMutableList()
        existing.add(0, draft)
        val trimmed = existing.take(24)
        val arr = JSONArray()
        trimmed.forEach { d ->
            arr.put(
                JSONObject().apply {
                    put("id", d.id)
                    put("title", d.title)
                    put("sourceUriString", d.sourceUriString)
                    put("isImageSource", d.isImageSource)
                    put("durationMs", d.durationMs)
                    put("sizeLabel", d.sizeLabel)
                    put("updatedAtMs", d.updatedAtMs)
                    put("thumbnailBase64", d.thumbnailBase64.orEmpty())
                    put("filterId", d.filterId)
                    put("textCount", d.textCount)
                    put("audioTitle", d.audioTitle.orEmpty())
                }
            )
        }
        File(context.filesDir, DRAFTS_FILE).writeText(arr.toString())
    }

    suspend fun deleteDraft(context: Context, draftId: String) = withContext(Dispatchers.IO) {
        val remaining = loadDrafts(context).filterNot { it.id == draftId }
        val arr = JSONArray()
        remaining.forEach { d ->
            arr.put(
                JSONObject().apply {
                    put("id", d.id)
                    put("title", d.title)
                    put("sourceUriString", d.sourceUriString)
                    put("isImageSource", d.isImageSource)
                    put("durationMs", d.durationMs)
                    put("sizeLabel", d.sizeLabel)
                    put("updatedAtMs", d.updatedAtMs)
                    put("thumbnailBase64", d.thumbnailBase64.orEmpty())
                    put("filterId", d.filterId)
                    put("textCount", d.textCount)
                    put("audioTitle", d.audioTitle.orEmpty())
                }
            )
        }
        File(context.filesDir, DRAFTS_FILE).writeText(arr.toString())
    }

    fun estimateUriSizeLabel(context: Context, uri: Uri): String {
        return try {
            val pfd = context.contentResolver.openFileDescriptor(uri, "r")
            val bytes = pfd?.use { it.statSize } ?: -1L
            if (bytes <= 0L) "Studio Clip"
            else if (bytes < 1024L * 1024L) "${(bytes / 1024L).coerceAtLeast(1L)} KB"
            else String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        } catch (_: Exception) {
            "Studio Clip"
        }
    }
}

object EditorAudioSynthesizer {

    private const val SAMPLE_RATE = 44_100

    suspend fun ensureTrackAudioFile(
        context: Context,
        track: AudioTrackOption,
        durationMs: Long
    ): File = withContext(Dispatchers.IO) {
        if (track.localUriString != null) {
            val existing = File(Uri.parse(track.localUriString).path.orEmpty())
            if (existing.exists() && existing.length() > 100L) return@withContext existing
            val copied = File(context.cacheDir, "imported_audio_${track.id}.bin")
            try {
                context.contentResolver.openInputStream(Uri.parse(track.localUriString))?.use { input ->
                    FileOutputStream(copied).use { out -> input.copyTo(out) }
                }
                if (copied.exists() && copied.length() > 100L) return@withContext copied
            } catch (_: Exception) {
            }
        }

        val clampedMs = durationMs.coerceIn(2_000L, 60_000L)
        val outFile = File(context.cacheDir, "track_${track.id}_${clampedMs}.wav")
        if (outFile.exists() && outFile.length() > 1000L) return@withContext outFile

        val totalSamples = ((clampedMs / 1000.0) * SAMPLE_RATE).toInt().coerceAtLeast(SAMPLE_RATE)
        val pcm = ShortArray(totalSamples)
        val beatSec = 60.0 / track.bpm.coerceIn(70, 150)
        val scaleRatios = doubleArrayOf(1.0, 1.1892, 1.3348, 1.4983, 1.7818)

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val beatPos = t / beatSec
            val beatIdx = beatPos.toInt()
            val beatFrac = beatPos - beatIdx

            // Kick on every beat
            val kickEnv = exp(-beatFrac * 9.5)
            val kickFreq = 52.0 + 95.0 * exp(-beatFrac * 24.0)
            val kick = sin(2.0 * PI * kickFreq * t) * kickEnv * 0.42

            // Melodic synth pad / pluck
            val noteRatio = scaleRatios[beatIdx % scaleRatios.size]
            val f = track.baseFreqHz * noteRatio
            val env = exp(-beatFrac * 2.8)
            val pad = (sin(2.0 * PI * f * t) * 0.24 + sin(2.0 * PI * f * 1.5 * t) * 0.12) * env

            val sample = ((kick + pad) * Short.MAX_VALUE * 0.72)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            pcm[i] = sample.toShort()
        }

        writeMonoWav(outFile, pcm)
        outFile
    }

    suspend fun ensureSoundFxFile(context: Context, preset: SoundFxPreset): File = withContext(Dispatchers.IO) {
        val outFile = File(context.cacheDir, "sfx_${preset.id}.wav")
        if (outFile.exists() && outFile.length() > 500L) return@withContext outFile

        val totalSamples = ((preset.durationMs / 1000.0) * SAMPLE_RATE).toInt().coerceAtLeast(4410)
        val pcm = ShortArray(totalSamples)
        var rngState = 1337L

        for (i in 0 until totalSamples) {
            val p = i.toDouble() / totalSamples
            val t = i.toDouble() / SAMPLE_RATE
            val wave = when (preset) {
                SoundFxPreset.WHOOSH -> {
                    rngState = (rngState * 1103515245L + 12345L) and 0x7fffffffL
                    val noise = (rngState.toDouble() / 0x7fffffffL) * 2.0 - 1.0
                    val env = sin(PI * p)
                    (noise * 0.35 + sin(2.0 * PI * (120.0 + 480.0 * p) * t) * 0.35) * env
                }
                SoundFxPreset.POP -> {
                    val env = exp(-p * 10.0)
                    sin(2.0 * PI * (280.0 + 620.0 * p) * t) * env * 0.85
                }
                SoundFxPreset.BASS_DROP -> {
                    val env = exp(-p * 3.5)
                    sin(2.0 * PI * (130.0 * (1.0 - p * 0.68)) * t) * env * 0.9
                }
                SoundFxPreset.RISER -> {
                    val env = p
                    sin(2.0 * PI * (220.0 + 980.0 * p * p) * t) * env * 0.65
                }
                SoundFxPreset.SHUTTER -> {
                    rngState = (rngState * 1664525L + 1013904223L) and 0x7fffffffL
                    val noise = (rngState.toDouble() / 0x7fffffffL) * 2.0 - 1.0
                    val burst = if (p < 0.25 || (p in 0.45..0.7)) 1.0 else 0.1
                    noise * burst * 0.6
                }
                SoundFxPreset.DING -> {
                    val env = exp(-p * 5.0)
                    (sin(2.0 * PI * 880.0 * t) * 0.65 + sin(2.0 * PI * 1760.0 * t) * 0.25) * env
                }
            }
            pcm[i] = (wave * Short.MAX_VALUE * 0.8)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        writeMonoWav(outFile, pcm)
        outFile
    }

    private fun writeMonoWav(file: File, pcm: ShortArray) {
        val dataSize = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(1) // mono
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * 2)
            putShort(2) // block align
            putShort(16) // bits per sample
            put("data".toByteArray())
            putInt(dataSize)
        }.array()

        FileOutputStream(file).use { out ->
            out.write(header)
            val dataBuf = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
            pcm.forEach { dataBuf.putShort(it) }
            out.write(dataBuf.array())
        }
    }
}

class VoiceoverRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    var outputFile: File? = null
        private set

    fun start(): Result<File> {
        return try {
            stopSilently()
            val target = File(context.cacheDir, "bluetip_voiceover_${System.currentTimeMillis()}.m4a")
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioSamplingRate(44100)
            r.setAudioEncodingBitRate(128000)
            r.setOutputFile(target.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            outputFile = target
            Result.success(target)
        } catch (e: Exception) {
            stopSilently()
            Result.failure(e)
        }
    }

    fun stop(): File? {
        val file = outputFile
        try {
            recorder?.stop()
        } catch (_: Exception) {
        }
        try {
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
        return file?.takeIf { it.exists() && it.length() > 100L }
    }

    fun stopSilently() {
        try {
            recorder?.stop()
        } catch (_: Exception) {
        }
        try {
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
    }
}

class PreviewSoundPlayer {
    private var player: MediaPlayer? = null

    fun playFile(file: File, onComplete: () -> Unit = {}) {
        stop()
        try {
            player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    onComplete()
                }
                prepare()
                start()
            }
        } catch (_: Exception) {
            stop()
            onComplete()
        }
    }

    fun stop() {
        try {
            player?.stop()
        } catch (_: Exception) {
        }
        try {
            player?.release()
        } catch (_: Exception) {
        }
        player = null
    }
}
