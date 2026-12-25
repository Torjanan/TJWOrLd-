package com.torjanan.tjchatt.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

/** Which stored representation a photo/avatar should render from. */
enum class ImageSourceKind { URL, BASE64, NONE }

data class ResolvedImageSource(val kind: ImageSourceKind, val value: String = "")

data class PhotoEncodingProfile(
    val hd: Boolean,
    val maxDimensionPx: Int,
    val startQuality: Int
)

/** What a share/forward/replay of stored media must do with its photo. */
enum class LegacyMediaAction { USE_URL, REUPLOAD_BASE64, NONE }

/**
 * Photo helpers for the Cloudinary migration: picked photos are compressed
 * to JPEG bytes for signed upload (never Firestore base64), while legacy
 * base64 already stored in Firestore still decodes for display and can be
 * re-uploaded once when shared/forwarded so no new base64 copy is written.
 */
object ImageUtils {
    private const val MAX_DECODE_DIMENSION_PX = 1280

    /** Cloudinary photo cap mirrored by the Worker grant (10 MiB). */
    const val MAX_CLOUDINARY_IMAGE_BYTES = 10_485_760L

    /**
     * Pure display preference: a real http(s) URL (Cloudinary photoUrl /
     * avatarUrl) always wins; legacy Firestore base64 is only the fallback
     * for photos stored before the Cloudinary migration. Blank/garbage URLs
     * never shadow a usable base64 photo.
     */
    fun resolveImageSource(url: String?, base64: String?): ResolvedImageSource {
        val cleanUrl = url?.trim().orEmpty()
        if (cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://")) {
            return ResolvedImageSource(ImageSourceKind.URL, cleanUrl)
        }
        val cleanBase64 = base64?.trim().orEmpty()
        if (cleanBase64.isNotEmpty()) {
            return ResolvedImageSource(ImageSourceKind.BASE64, cleanBase64)
        }
        return ResolvedImageSource(ImageSourceKind.NONE)
    }

    internal fun encodingProfile(hd: Boolean): PhotoEncodingProfile = if (hd) {
        PhotoEncodingProfile(hd = true, maxDimensionPx = 1600, startQuality = 88)
    } else {
        PhotoEncodingProfile(hd = false, maxDimensionPx = 1080, startQuality = 82)
    }

    /**
     * Pure share/forward decision: an existing https URL is reused as-is;
     * legacy base64 with no URL must be re-uploaded to Cloudinary first
     * (never copied into a new Firestore doc); neither means no photo.
     */
    fun legacyMediaAction(url: String?, base64: String?): LegacyMediaAction {
        val cleanUrl = url?.trim().orEmpty()
        if (cleanUrl.startsWith("https://") && cleanUrl.none { it.isWhitespace() }) {
            return LegacyMediaAction.USE_URL
        }
        if (!base64.isNullOrBlank()) return LegacyMediaAction.REUPLOAD_BASE64
        return LegacyMediaAction.NONE
    }

    /** True only for our signed-upload Cloudinary image delivery shape. */
    fun isCloudinaryImageUrl(url: String?): Boolean {
        val clean = url?.trim().orEmpty()
        return clean.length in 9..2048 && clean.none { it.isWhitespace() } &&
            clean.startsWith("https://res.cloudinary.com/") &&
            "/image/upload/" in clean && "tj_chatt/images/" in clean
    }

    /** Raw bytes behind a legacy base64 photo/voice note, or null if corrupt. */
    fun decodeBase64ToBytes(base64: String?): ByteArray? {
        if (base64.isNullOrBlank()) return null
        return try {
            val clean = base64.substringAfter("base64,", base64).trim()
            Base64.decode(clean, Base64.DEFAULT)?.takeIf { it.isNotEmpty() }
        } catch (_: Throwable) {
            null
        }
    }

    private val bitmapCache: LruCache<String, Bitmap> by lazy {
        val maxKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt()
        val cacheKb = (maxKb / 10).coerceIn(2048, 8192)
        object : LruCache<String, Bitmap>(cacheKb) {
            override fun sizeOf(key: String, value: Bitmap): Int {
                return (value.byteCount / 1024).coerceAtLeast(1)
            }
        }
    }

    /**
     * JPEG bytes for direct Cloudinary upload: no Firestore size ceiling, so
     * keep more pixels/quality (HD 1600px q88,
     * standard 1080px q82), still capped at [MAX_CLOUDINARY_IMAGE_BYTES].
     * Returns null when the image cannot be decoded/compressed.
     */
    suspend fun encodeUriToJpegBytes(
        context: Context,
        uri: Uri,
        hd: Boolean = false
    ): ByteArray? = withContext(Dispatchers.IO) {
        try {
            val profile = encodingProfile(hd)
            val maxDim = profile.maxDimensionPx
            var quality = profile.startQuality
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val largest = max(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (largest / sampleSize > maxDim * 2) sampleSize *= 2
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize.coerceAtLeast(1)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null
            val working = scaleDownIfNeeded(rawBitmap, maxDim)
            if (working !== rawBitmap && !rawBitmap.isRecycled) rawBitmap.recycle()
            var bytes: ByteArray
            do {
                val out = ByteArrayOutputStream()
                working.compress(Bitmap.CompressFormat.JPEG, quality, out)
                bytes = out.toByteArray()
                quality -= 8
            } while (bytes.size > MAX_CLOUDINARY_IMAGE_BYTES && quality >= 40)
            if (!working.isRecycled) working.recycle()
            if (bytes.isEmpty() || bytes.size > MAX_CLOUDINARY_IMAGE_BYTES) null else bytes
        } catch (_: Throwable) {
            null
        }
    }

    fun decodeBase64ToBitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        val cacheKey = "${base64.length}_${base64.hashCode()}"
        bitmapCache.get(cacheKey)?.takeIf { !it.isRecycled }?.let { return it }

        return try {
            val clean = base64.substringAfter("base64,", base64)
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            if (bytes.isEmpty()) return null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val largest = max(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (largest / sampleSize > MAX_DECODE_DIMENSION_PX) {
                sampleSize *= 2
            }

            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize.coerceAtLeast(1)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            if (bmp != null) {
                bitmapCache.put(cacheKey, bmp)
            }
            bmp
        } catch (_: Throwable) {
            null
        }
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
