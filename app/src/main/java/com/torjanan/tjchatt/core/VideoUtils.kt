package com.torjanan.tjchatt.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.Locale
import kotlin.math.max

data class VideoMediaMetadata(
    val displayName: String,
    val mimeType: String,
    val fileExtension: String,
    val fileSizeBytes: Long,
    val durationMs: Long,
    val thumbnailBytes: ByteArray?,
    val widthPx: Int = 0,
    val heightPx: Int = 0
)

data class ChatVideoPayload(
    val hd: Boolean,
    val durationMs: Long,
    val thumbnailUrl: String,
    val videoUrl: String,
    val caption: String = ""
)

/**
 * Inspects gallery videos chosen through the Android Photo Picker, extracts duration/resolution
 * and a JPEG thumbnail, and enforces Storage/Firestore validation limits and chat video payloads.
 */
object VideoUtils {
    const val MAX_VIDEO_FILE_SIZE_BYTES = 104_857_600L // 100 MB
    const val MAX_VIDEO_DURATION_MS = 3_600_000L // 60 min
    const val MAX_REEL_DURATION_MS = 180_000L // 3 min short-video cap
    const val MAX_STORY_DURATION_MS = 180_000L // 3 min Story video cap
    const val MAX_THUMBNAIL_BYTES = 2_097_152 // 2 MB
    private const val MAX_THUMB_DIMENSION_PX = 720
    private const val MAX_HD_THUMB_DIMENSION_PX = 1280
    private const val CHAT_VIDEO_PREFIX = "[TJ_VIDEO]"

    fun encodeChatVideoText(
        videoUrl: String,
        thumbnailUrl: String = "",
        durationMs: Long = 0L,
        hd: Boolean = false,
        caption: String = ""
    ): String {
        val cleanUrl = videoUrl.trim().replace("|", "")
        val cleanThumb = thumbnailUrl.trim().replace("|", "")
        val cleanCaption = caption.trim()
            .replace("\r", " ")
            .replace("\n", " ")
            .replace("|", "/")
            .take(500)
        val hdFlag = if (hd) "1" else "0"
        val safeDuration = durationMs.coerceAtLeast(0L)
        return "$CHAT_VIDEO_PREFIX|$hdFlag|$safeDuration|$cleanThumb|$cleanUrl|$cleanCaption".take(2000)
    }

    // Security: a chat video card auto-loads its thumbnail and plays its
    // videoUrl, so both may only point at our own Cloudinary delivery
    // shape (signed upload under tj_chatt/videos/<uid>/..., thumbnail
    // derived as video/upload/so_1,f_jpg/... or an uploaded image thumb).
    // A foreign-host payload is not a video card at all: parse returns
    // null and the message renders as plain text, loading nothing.
    private val CHAT_VIDEO_URL_REGEX = Regex(
        "^https://res\\.cloudinary\\.com/[^/\\s|]+/video/upload/" +
            "(v[0-9]+/)?tj_chatt/videos/[^\\s|]+$"
    )
    private val CHAT_VIDEO_THUMB_REGEX = Regex(
        "^https://res\\.cloudinary\\.com/[^/\\s|]+/(image|video)/upload/" +
            "(so_1,f_jpg/)?(v[0-9]+/)?tj_chatt/videos/[^\\s|]+$"
    )

    fun parseChatVideoText(text: String?): ChatVideoPayload? {
        if (text.isNullOrBlank() || !text.startsWith("$CHAT_VIDEO_PREFIX|")) return null
        val parts = text.split('|', limit = 6)
        if (parts.size < 5) return null
        val hd = parts[1] == "1"
        val durationMs = parts[2].toLongOrNull()?.coerceAtLeast(0L) ?: 0L
        val thumbUrl = parts[3].trim()
        val videoUrl = parts[4].trim()
        if (!CHAT_VIDEO_URL_REGEX.matches(videoUrl)) return null
        if (thumbUrl.isNotEmpty() && !CHAT_VIDEO_THUMB_REGEX.matches(thumbUrl)) return null
        val caption = parts.getOrNull(5)?.trim().orEmpty()
        return ChatVideoPayload(
            hd = hd,
            durationMs = durationMs,
            thumbnailUrl = thumbUrl,
            videoUrl = videoUrl,
            caption = caption
        )
    }

    fun formatResolution(widthPx: Int, heightPx: Int): String {
        if (widthPx <= 0 || heightPx <= 0) return ""
        val minDim = minOf(widthPx, heightPx)
        return when {
            minDim >= 2160 -> "4K (${widthPx}×${heightPx})"
            minDim >= 1080 -> "1080p HD"
            minDim >= 720 -> "720p HD"
            else -> "${widthPx}×${heightPx}"
        }
    }

    fun mapMimeTypeToExtension(mimeType: String?): Pair<String, String> {
        val clean = mimeType?.trim()?.lowercase(Locale.US).orEmpty()
        return when (clean) {
            "video/mp4" -> "video/mp4" to "mp4"
            "video/quicktime" -> "video/quicktime" to "mov"
            "video/webm" -> "video/webm" to "webm"
            "video/x-matroska", "video/mkv" -> "video/x-matroska" to "mkv"
            "video/3gpp", "video/3gpp2" -> "video/3gpp" to "3gp"
            "video/x-m4v", "video/m4v" -> "video/x-m4v" to "m4v"
            else -> "video/mp4" to "mp4"
        }
    }

    private val SUPPORTED_VIDEO_EXTENSIONS = setOf(
        "mp4", "mov", "webm", "mkv", "3gp", "3gpp", "m4v", "avi", "ts"
    )

    fun validateReelVideoSelection(mimeType: String?, displayName: String? = null): String? {
        val cleanMime = mimeType?.trim()?.lowercase(Locale.US).orEmpty()
        if (cleanMime.isNotEmpty() && cleanMime != "application/octet-stream") {
            if (!cleanMime.startsWith("video/")) {
                return "Unsupported file format ($cleanMime). Please select a video file."
            }
            return null
        }

        val cleanName = displayName?.trim().orEmpty()
        val ext = cleanName.substringAfterLast('.', "").lowercase(Locale.US)
        if (cleanName.contains('.') && ext.isNotEmpty() && ext !in SUPPORTED_VIDEO_EXTENSIONS) {
            return "Unsupported file format (.$ext). Please select a video file (MP4, MOV, WebM, MKV, or 3GP)."
        }
        return null
    }

    fun validateVideoMetadata(fileSizeBytes: Long, durationMs: Long): String? {
        if (fileSizeBytes <= 0L) {
            return "Unable to read the selected video file."
        }
        if (fileSizeBytes > MAX_VIDEO_FILE_SIZE_BYTES) {
            return "Video is ${formatFileSizeMb(fileSizeBytes)}. Maximum allowed size is 100 MB."
        }
        if (durationMs < 0L || durationMs > MAX_VIDEO_DURATION_MS) {
            return "Video duration exceeds the 60 minute limit."
        }
        return null
    }

    fun validateReelMetadata(fileSizeBytes: Long, durationMs: Long): String? {
        if (fileSizeBytes <= 0L) {
            return "Unable to read the selected Reel video file."
        }
        if (fileSizeBytes > MAX_VIDEO_FILE_SIZE_BYTES) {
            return "Reel is ${formatFileSizeMb(fileSizeBytes)}. Maximum allowed size is 100 MB."
        }
        if (durationMs < 0L || durationMs > MAX_REEL_DURATION_MS) {
            return "Reels must be 3 minutes or shorter."
        }
        return null
    }

    fun validateStoryVideoMetadata(fileSizeBytes: Long, durationMs: Long): String? {
        if (fileSizeBytes <= 0L) {
            return "Unable to read the selected Story video file."
        }
        if (fileSizeBytes > MAX_VIDEO_FILE_SIZE_BYTES) {
            return "Story video is ${formatFileSizeMb(fileSizeBytes)}. Maximum allowed size is 100 MB."
        }
        if (durationMs < 0L || durationMs > MAX_STORY_DURATION_MS) {
            return "Story videos must be 3 minutes or shorter."
        }
        return null
    }

    fun formatVideoDuration(durationMs: Long): String {
        val safeSeconds = (durationMs.coerceAtLeast(0L) / 1000L)
        val hours = safeSeconds / 3600L
        val minutes = (safeSeconds % 3600L) / 60L
        val seconds = safeSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    fun formatFileSizeMb(bytes: Long): String {
        val mb = bytes.coerceAtLeast(0L) / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f MB", mb)
    }

    suspend fun inspectGalleryVideo(context: Context, uri: Uri): Result<VideoMediaMetadata> =
        inspectVideoInternal(context = context, uri = uri, enforceShortVideoLimits = false, isStory = false)

    suspend fun inspectReelVideo(context: Context, uri: Uri): Result<VideoMediaMetadata> =
        inspectVideoInternal(context = context, uri = uri, enforceShortVideoLimits = true, isStory = false)

    suspend fun inspectStoryVideo(context: Context, uri: Uri): Result<VideoMediaMetadata> =
        inspectVideoInternal(context = context, uri = uri, enforceShortVideoLimits = true, isStory = true)

    private suspend fun inspectVideoInternal(
        context: Context,
        uri: Uri,
        enforceShortVideoLimits: Boolean,
        isStory: Boolean
    ): Result<VideoMediaMetadata> =
        withContext(Dispatchers.IO) {
            try {
                var displayName = "video.mp4"
                var fileSize = -1L

                context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) {
                            displayName = cursor.getString(nameIdx)?.takeIf { it.isNotBlank() } ?: displayName
                        }
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                            fileSize = cursor.getLong(sizeIdx)
                        }
                    }
                }

                if (fileSize <= 0L) {
                    fileSize = context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                        afd.length
                    } ?: -1L
                }

                if (fileSize <= 0L) {
                    fileSize = context.contentResolver.openInputStream(uri)?.use { stream ->
                        countStreamBytesBounded(stream, MAX_VIDEO_FILE_SIZE_BYTES)
                    } ?: -1L
                }

                val resolverMime = context.contentResolver.getType(uri)
                if (enforceShortVideoLimits) {
                    validateReelVideoSelection(resolverMime, displayName)?.let { typeErr ->
                        return@withContext Result.failure(IllegalArgumentException(typeErr))
                    }
                }

                if (fileSize <= 0L || fileSize > MAX_VIDEO_FILE_SIZE_BYTES) {
                    val sizeError = when {
                        enforceShortVideoLimits && isStory -> validateStoryVideoMetadata(fileSize, 0L)
                        enforceShortVideoLimits -> validateReelMetadata(fileSize, 0L)
                        else -> validateVideoMetadata(fileSize, 0L)
                    } ?: "Video exceeds the 100 MB upload limit."
                    return@withContext Result.failure(IllegalArgumentException(sizeError))
                }

                val rawMime = resolverMime ?: guessMimeFromFilename(displayName)
                val (normalizedMime, ext) = mapMimeTypeToExtension(rawMime)

                var durationMs = 0L
                var thumbBytes: ByteArray? = null
                var widthPx = 0
                var heightPx = 0
                var hasVideoTrack = false
                var retrieverFailed = false
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    val durStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    durationMs = durStr?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                    hasVideoTrack = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO)
                        .equals("yes", ignoreCase = true)
                    val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                    val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                    val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                    if (rot == 90 || rot == 270) {
                        widthPx = rawH
                        heightPx = rawW
                    } else {
                        widthPx = rawW
                        heightPx = rawH
                    }

                    val frame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                        retriever.getScaledFrameAtTime(
                            0L,
                            MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                            MAX_THUMB_DIMENSION_PX,
                            MAX_THUMB_DIMENSION_PX
                        ) ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    } else {
                        retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    }
                    if (frame != null) {
                        thumbBytes = compressBitmapToJpegBytes(frame, MAX_THUMB_DIMENSION_PX, MAX_THUMBNAIL_BYTES)
                        if (!frame.isRecycled) frame.recycle()
                    }
                } catch (_: Throwable) {
                    retrieverFailed = true
                    // Fallback gracefully: thumbnail extraction can fail on exotic codecs
                } finally {
                    try {
                        retriever.release()
                    } catch (_: Throwable) {
                    }
                }

                if (enforceShortVideoLimits && (retrieverFailed || (!hasVideoTrack && durationMs <= 0L && thumbBytes == null))) {
                    return@withContext Result.failure(
                        IllegalArgumentException(
                            "Unsupported or unreadable video file. Please select a valid video (MP4, MOV, WebM, MKV, or 3GP)."
                        )
                    )
                }

                val validationError = when {
                    enforceShortVideoLimits && isStory -> validateStoryVideoMetadata(fileSize, durationMs)
                    enforceShortVideoLimits -> validateReelMetadata(fileSize, durationMs)
                    else -> validateVideoMetadata(fileSize, durationMs)
                }
                if (validationError != null) {
                    return@withContext Result.failure(IllegalArgumentException(validationError))
                }

                Result.success(
                    VideoMediaMetadata(
                        displayName = displayName,
                        mimeType = normalizedMime,
                        fileExtension = ext,
                        fileSizeBytes = fileSize,
                        durationMs = durationMs,
                        thumbnailBytes = thumbBytes,
                        widthPx = widthPx,
                        heightPx = heightPx
                    )
                )
            } catch (t: Throwable) {
                Result.failure(IllegalStateException(t.message ?: "Failed to inspect selected video.", t))
            }
        }

    suspend fun encodeCustomThumbnailJpeg(
        context: Context,
        uri: Uri,
        hd: Boolean = false
    ): ByteArray? =
        withContext(Dispatchers.IO) {
            try {
                val maxDim = if (hd) MAX_HD_THUMB_DIMENSION_PX else MAX_THUMB_DIMENSION_PX
                val startQuality = if (hd) 90 else 76
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                val largest = max(bounds.outWidth, bounds.outHeight)
                var sampleSize = 1
                while (largest / sampleSize > maxDim * 2) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize.coerceAtLeast(1)
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@withContext null

                val bytes = compressBitmapToJpegBytes(raw, maxDim, MAX_THUMBNAIL_BYTES, startQuality)
                if (!raw.isRecycled) raw.recycle()
                bytes
            } catch (_: Throwable) {
                null
            }
        }

    /**
     * Streams a URI without buffering it in RAM and stops reading immediately once
     * [maxBytes] (100 MB by default) is exceeded.
     */
    internal fun countStreamBytesBounded(
        inputStream: InputStream,
        maxBytes: Long = MAX_VIDEO_FILE_SIZE_BYTES
    ): Long {
        val buffer = ByteArray(256 * 1024)
        var total = 0L
        while (true) {
            val remainingToCap = (maxBytes + 1L) - total
            if (remainingToCap <= 0L) break
            val maxToRead = minOf(buffer.size.toLong(), remainingToCap).toInt()
            val read = inputStream.read(buffer, 0, maxToRead)
            if (read == -1) break
            total += read
            if (total > maxBytes) {
                break
            }
        }
        return total
    }

    private fun guessMimeFromFilename(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
        return when (ext) {
            "mov" -> "video/quicktime"
            "webm" -> "video/webm"
            "mkv" -> "video/x-matroska"
            "3gp" -> "video/3gpp"
            "m4v" -> "video/x-m4v"
            else -> "video/mp4"
        }
    }

    private fun compressBitmapToJpegBytes(
        bitmap: Bitmap,
        maxDim: Int,
        maxBytes: Int,
        startQuality: Int = 76
    ): ByteArray? {
        val scaled = scaleDownIfNeeded(bitmap, maxDim)
        var quality = startQuality
        var bytes: ByteArray
        do {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            bytes = out.toByteArray()
            quality -= 12
        } while (bytes.size > maxBytes && quality >= 30)

        if (scaled !== bitmap && !scaled.isRecycled) {
            scaled.recycle()
        }
        return if (bytes.size > maxBytes || bytes.isEmpty()) null else bytes
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDim && height <= maxDim) return bitmap
        val ratio = width.toFloat() / height.toFloat()
        val targetW: Int
        val targetH: Int
        if (width >= height) {
            targetW = maxDim
            targetH = (maxDim / ratio).toInt().coerceAtLeast(1)
        } else {
            targetH = maxDim
            targetW = (maxDim * ratio).toInt().coerceAtLeast(1)
        }
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
