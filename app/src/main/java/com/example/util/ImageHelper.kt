package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

object ImageHelper {

    suspend fun encodeUriToCompactBase64(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOptions)
                }

                val maxDimension = 540
                var sampleSize = 1
                while (
                    boundsOptions.outWidth / sampleSize > maxDimension * 2 ||
                    boundsOptions.outHeight / sampleSize > maxDimension * 2
                ) {
                    sampleSize *= 2
                }

                val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOptions)
                } ?: return@withContext null

                compressBitmapToBase64(decoded)
            } catch (_: Exception) {
                null
            }
        }

    suspend fun encodeAvatarToCompactBase64(context: Context, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOptions)
                }

                val targetMax = 256
                var sampleSize = 1
                while (
                    boundsOptions.outWidth / sampleSize > targetMax * 2 ||
                    boundsOptions.outHeight / sampleSize > targetMax * 2
                ) {
                    sampleSize *= 2
                }

                val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOptions)
                } ?: return@withContext null

                val rotationDegrees = try {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        when (
                            ExifInterface(stream).getAttributeInt(
                                ExifInterface.TAG_ORIENTATION,
                                ExifInterface.ORIENTATION_NORMAL
                            )
                        ) {
                            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                            else -> 0f
                        }
                    } ?: 0f
                } catch (_: Exception) {
                    0f
                }

                val oriented = if (rotationDegrees != 0f) {
                    val matrix = Matrix().apply { postRotate(rotationDegrees) }
                    Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                        if (it != decoded) decoded.recycle()
                    }
                } else {
                    decoded
                }

                // Center square crop for clean circular avatar
                val side = minOf(oriented.width, oriented.height).coerceAtLeast(1)
                val xOffset = ((oriented.width - side) / 2).coerceAtLeast(0)
                val yOffset = ((oriented.height - side) / 2).coerceAtLeast(0)
                val cropped = Bitmap.createBitmap(oriented, xOffset, yOffset, side, side).also {
                    if (it != oriented) oriented.recycle()
                }

                val scaled = if (side > targetMax) {
                    Bitmap.createScaledBitmap(cropped, targetMax, targetMax, true).also {
                        if (it != cropped) cropped.recycle()
                    }
                } else {
                    cropped
                }

                var quality = 80
                var bytes: ByteArray
                do {
                    val out = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    bytes = out.toByteArray()
                    quality -= 12
                } while (bytes.size > 70_000 && quality >= 30)

                scaled.recycle()
                Base64.encodeToString(bytes, Base64.NO_WRAP)
            } catch (_: Exception) {
                null
            }
        }

    suspend fun extractVideoThumbnailBase64(context: Context, videoUri: Uri): String? =
        withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, videoUri)
                val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: return@withContext null
                compressBitmapToBase64(frame)
            } catch (_: Exception) {
                null
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }
        }

    suspend fun readVideoDurationMs(context: Context, videoUri: Uri): Long =
        withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, videoUri)
                val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                durationStr?.toLongOrNull()?.coerceAtLeast(1000L) ?: 8000L
            } catch (_: Exception) {
                8000L
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }
        }

    private fun compressBitmapToBase64(source: Bitmap): String {
        val maxDimension = 540
        val scale = minOf(
            maxDimension.toFloat() / source.width.coerceAtLeast(1),
            maxDimension.toFloat() / source.height.coerceAtLeast(1),
            1f
        )
        val targetW = (source.width * scale).toInt().coerceAtLeast(1)
        val targetH = (source.height * scale).toInt().coerceAtLeast(1)
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(source, targetW, targetH, true).also {
                if (it != source) source.recycle()
            }
        } else {
            source
        }

        var quality = 75
        var bytes: ByteArray
        do {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            bytes = out.toByteArray()
            quality -= 12
        } while (bytes.size > 110_000 && quality >= 30)

        scaled.recycle()
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun decodeBase64ToImageBitmap(base64: String?): ImageBitmap? {
        if (base64.isNullOrBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    suspend fun computeCacheSizeBytes(context: Context): Long = withContext(Dispatchers.IO) {
        dirSize(context.cacheDir)
    }

    suspend fun clearAppCache(context: Context): Long = withContext(Dispatchers.IO) {
        val before = dirSize(context.cacheDir)
        context.cacheDir.listFiles()?.forEach { child ->
            runCatching { child.deleteRecursively() }
        }
        val after = dirSize(context.cacheDir)
        (before - after).coerceAtLeast(0L)
    }

    private fun dirSize(file: File?): Long {
        if (file == null || !file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { dirSize(it) } ?: 0L
    }
}
