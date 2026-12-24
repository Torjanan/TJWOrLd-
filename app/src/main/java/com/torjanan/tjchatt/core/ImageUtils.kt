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
    val startQuality: Int,
    val minQuality: Int,
    val qualityStep: Int,
    val maxBase64Length: Int,
    val useArgb8888: Boolean
)

/**
 * Compresses Photo Picker images into compact JPEG Base64 strings (< 156 KB)
 * supporting both Standard and HD quality profiles, and safely caches/downsamples
 * decoded Base64 bitmaps to prevent OutOfMemoryError crashes.
 */
object ImageUtils {
    private const val MAX_DECODE_DIMENSION_PX = 1280
    private const val FIRESTORE_SAFE_BASE64_LIMIT = 156_000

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
        PhotoEncodingProfile(
            hd = true,
            maxDimensionPx = 1280,
            startQuality = 92,
            minQuality = 44,
            qualityStep = 6,
            maxBase64Length = FIRESTORE_SAFE_BASE64_LIMIT,
            useArgb8888 = true
        )
    } else {
        PhotoEncodingProfile(
            hd = false,
            maxDimensionPx = 720,
            startQuality = 78,
            minQuality = 30,
            qualityStep = 12,
            maxBase64Length = 88_000,
            useArgb8888 = false
        )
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

    suspend fun encodeUriToCompactBase64(
        context: Context,
        uri: Uri,
        hd: Boolean = false
    ): String? = withContext(Dispatchers.IO) {
        try {
            val profile = encodingProfile(hd)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val largest = max(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (largest / sampleSize > profile.maxDimensionPx * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize.coerceAtLeast(1)
                inPreferredConfig = if (profile.useArgb8888) Bitmap.Config.ARGB_8888 else Bitmap.Config.RGB_565
            }
            val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            var workingBitmap = scaleDownIfNeeded(rawBitmap, profile.maxDimensionPx)
            if (workingBitmap !== rawBitmap && !rawBitmap.isRecycled) {
                rawBitmap.recycle()
            }

            var encoded = compressWithinLimit(
                bitmap = workingBitmap,
                startQuality = profile.startQuality,
                minQuality = profile.minQuality,
                step = profile.qualityStep,
                maxBase64Length = profile.maxBase64Length
            )

            // Safety fallback for very dense 1280px textures in HD mode: step down to 960px
            if (encoded == null && hd && max(workingBitmap.width, workingBitmap.height) > 960) {
                val fallbackBitmap = scaleDownIfNeeded(workingBitmap, 960)
                if (fallbackBitmap !== workingBitmap && !workingBitmap.isRecycled) {
                    workingBitmap.recycle()
                }
                workingBitmap = fallbackBitmap
                encoded = compressWithinLimit(
                    bitmap = workingBitmap,
                    startQuality = 88,
                    minQuality = 35,
                    step = 7,
                    maxBase64Length = FIRESTORE_SAFE_BASE64_LIMIT
                )
            }

            if (!workingBitmap.isRecycled) {
                workingBitmap.recycle()
            }
            encoded
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * JPEG bytes for direct Cloudinary upload: no Firestore size ceiling, so
     * keep more pixels/quality than the base64 profile (HD 1600px q88,
     * standard 1080px q82), still capped at [MAX_CLOUDINARY_IMAGE_BYTES].
     * Returns null when the image cannot be decoded/compressed.
     */
    suspend fun encodeUriToJpegBytes(
        context: Context,
        uri: Uri,
        hd: Boolean = false
    ): ByteArray? = withContext(Dispatchers.IO) {
        try {
            val maxDim = if (hd) 1600 else 1080
            var quality = if (hd) 88 else 82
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

    private fun compressWithinLimit(
        bitmap: Bitmap,
        startQuality: Int,
        minQuality: Int,
        step: Int,
        maxBase64Length: Int
    ): String? {
        var quality = startQuality
        var encoded: String
        do {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            quality -= step
        } while (encoded.length > maxBase64Length && quality >= minQuality)
        return if (encoded.length > maxBase64Length) null else encoded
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
