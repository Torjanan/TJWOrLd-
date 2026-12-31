package com.torjanan.tjchatt.core

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/** Kind of TJ CHATT media being saved to the phone gallery / files. */
enum class TjDownloadKind { IMAGE, VIDEO, AUDIO }

data class TjDownloadResult(
    val success: Boolean,
    val uri: Uri? = null,
    val displayName: String = "",
    val mimeType: String = "",
    val message: String = ""
)

/**
 * Saves media the user can already see in TJ CHATT to the phone:
 * Pictures/TJ CHATT, Movies/TJ CHATT, Music/TJ CHATT.
 *
 * Security locks (SSRF / hostile-content):
 * - Remote downloads are https-only and host-allowlisted to the CDNs TJ
 *   CHATT media actually lives on (Cloudinary delivery + Google profile
 *   photos). A Firestore URL field pointing anywhere else (internal
 *   addresses, attacker hosts, http downgrade) is refused, and every
 *   redirect hop is re-validated against the same allowlist.
 * - No auth header / token is ever sent to the CDN.
 * - Response Content-Type must match the requested kind, size is capped
 *   while streaming (a lying/absent Content-Length cannot fill storage),
 *   and the file name is sanitized so it can never escape the TJ CHATT
 *   folder or carry a spoofed double extension.
 * - Legacy base64 media is size-capped and magic-byte sniffed; unknown
 *   payloads are refused instead of being saved with a guessed type.
 */
object MediaDownloadHelper {

    const val ALBUM_NAME = "TJ CHATT"

    private const val MAX_URL_LENGTH = 2048
    private const val MAX_REDIRECTS = 3
    private const val MAX_IMAGE_BYTES = 25L * 1024 * 1024
    private const val MAX_VIDEO_BYTES = 150L * 1024 * 1024
    private const val MAX_AUDIO_BYTES = 25L * 1024 * 1024

    /** Legacy base64 audio cap (~3 MiB decoded), same spirit as photos. */
    private const val MAX_BASE64_AUDIO_CHARS = 4_194_304

    private val downloadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val notificationIds = AtomicInteger(9100)

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            // Redirects are followed manually so each hop is re-checked
            // against the host allowlist (SSRF lock).
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }

    // ------------------------------------------------------------------
    // Pure validation / naming (unit-tested, no Android dependencies)
    // ------------------------------------------------------------------

    /**
     * True only for https URLs on TJ CHATT's media CDNs:
     * res.cloudinary.com (all uploaded photos/videos/voice notes) and
     * *.googleusercontent.com (Google account profile photos).
     */
    fun isAllowedDownloadUrl(url: String?): Boolean {
        val clean = url?.trim().orEmpty()
        if (clean.length !in 9..MAX_URL_LENGTH) return false
        if (clean.any { it.isWhitespace() || it.isISOControl() }) return false
        val uri = try {
            URI(clean)
        } catch (_: Throwable) {
            return false
        }
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        if (!uri.userInfo.isNullOrEmpty()) return false
        if (uri.port != -1 && uri.port != 443) return false
        val host = uri.host?.lowercase(Locale.US) ?: return false
        return host == "res.cloudinary.com" ||
            host == "googleusercontent.com" ||
            host.endsWith(".googleusercontent.com")
    }

    /**
     * Safe display name: keeps [A-Za-z0-9._-], collapses everything else
     * to '_', strips leading dots (hidden files / ".."), caps length, and
     * guarantees exactly one trailing [extension].
     */
    fun sanitizeFileName(rawName: String?, extension: String): String {
        val ext = extension.lowercase(Locale.US).filter { it.isLetterOrDigit() }
            .ifBlank { "bin" }
        var base = rawName.orEmpty().trim()
        // Drop any path the caller (or a hostile caption) smuggled in.
        base = base.substringAfterLast('/').substringAfterLast('\\')
        // Drop an existing extension; ours is appended once below.
        val dot = base.lastIndexOf('.')
        if (dot > 0) base = base.substring(0, dot)
        base = base.map { ch ->
            if (ch.isLetterOrDigit() || ch == '_' || ch == '-') ch else '_'
        }.joinToString("")
            .replace(Regex("_+"), "_")
            .trim('_', '-', '.')
            .take(60)
            .trim('_', '-', '.')
        if (base.isBlank()) base = "TJCHATT"
        return "$base.$ext"
    }

    /** Extension for a download, from Content-Type first, URL path second. */
    fun extensionFor(kind: TjDownloadKind, contentType: String?, url: String?): String {
        val mime = contentType?.substringBefore(';')?.trim()?.lowercase(Locale.US).orEmpty()
        val fromMime = when (mime) {
            "image/jpeg", "image/jpg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            "video/mp4" -> "mp4"
            "video/quicktime" -> "mov"
            "video/webm" -> "webm"
            "video/x-matroska" -> "mkv"
            "video/3gpp" -> "3gp"
            "audio/mp4", "audio/x-m4a", "audio/m4a" -> "m4a"
            "audio/mpeg" -> "mp3"
            "audio/ogg" -> "ogg"
            "audio/wav", "audio/x-wav" -> "wav"
            "audio/aac" -> "aac"
            "audio/webm" -> "webm"
            else -> ""
        }
        if (fromMime.isNotBlank()) return fromMime
        val pathExt = url?.substringBefore('?')?.substringBefore('#')
            ?.substringAfterLast('.', "")
            ?.lowercase(Locale.US)
            ?.filter { it.isLetterOrDigit() }
            .orEmpty()
        val allowed = when (kind) {
            TjDownloadKind.IMAGE -> setOf("jpg", "jpeg", "png", "webp", "gif")
            TjDownloadKind.VIDEO -> setOf("mp4", "mov", "webm", "mkv", "3gp")
            TjDownloadKind.AUDIO -> setOf("m4a", "mp3", "ogg", "wav", "aac", "webm")
        }
        if (pathExt in allowed) return if (pathExt == "jpeg") "jpg" else pathExt
        return when (kind) {
            TjDownloadKind.IMAGE -> "jpg"
            TjDownloadKind.VIDEO -> "mp4"
            TjDownloadKind.AUDIO -> "m4a"
        }
    }

    fun mimeTypeFor(kind: TjDownloadKind, extension: String): String =
        when (extension.lowercase(Locale.US)) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "mp4" -> if (kind == TjDownloadKind.AUDIO) "audio/mp4" else "video/mp4"
            "mov" -> "video/quicktime"
            "webm" -> if (kind == TjDownloadKind.AUDIO) "audio/webm" else "video/webm"
            "mkv" -> "video/x-matroska"
            "3gp" -> "video/3gpp"
            "m4a" -> "audio/mp4"
            "mp3" -> "audio/mpeg"
            "ogg" -> "audio/ogg"
            "wav" -> "audio/wav"
            "aac" -> "audio/aac"
            else -> when (kind) {
                TjDownloadKind.IMAGE -> "image/jpeg"
                TjDownloadKind.VIDEO -> "video/mp4"
                TjDownloadKind.AUDIO -> "audio/mp4"
            }
        }

    /** True when a response Content-Type is plausible for [kind]. */
    fun contentTypeMatches(kind: TjDownloadKind, contentType: String?): Boolean {
        val mime = contentType?.substringBefore(';')?.trim()?.lowercase(Locale.US).orEmpty()
        if (mime.isEmpty() || mime == "application/octet-stream") return true
        return when (kind) {
            TjDownloadKind.IMAGE -> mime.startsWith("image/")
            TjDownloadKind.VIDEO -> mime.startsWith("video/")
            TjDownloadKind.AUDIO -> mime.startsWith("audio/") || mime == "video/mp4"
        }
    }

    /** Magic-byte sniff for legacy base64 payloads; null = unknown/refuse. */
    fun sniffExtension(kind: TjDownloadKind, bytes: ByteArray): String? {
        if (bytes.size < 12) return null
        fun startsWith(vararg values: Int): Boolean =
            values.indices.all { (bytes[it].toInt() and 0xFF) == values[it] }
        fun asciiAt(offset: Int, text: String): Boolean =
            text.indices.all { bytes[offset + it].toInt().toChar() == text[it] }
        return when (kind) {
            TjDownloadKind.IMAGE -> when {
                startsWith(0xFF, 0xD8, 0xFF) -> "jpg"
                startsWith(0x89, 0x50, 0x4E, 0x47) -> "png"
                asciiAt(0, "RIFF") && asciiAt(8, "WEBP") -> "webp"
                asciiAt(0, "GIF8") -> "gif"
                else -> null
            }
            TjDownloadKind.VIDEO -> when {
                asciiAt(4, "ftyp") -> "mp4"
                startsWith(0x1A, 0x45, 0xDF, 0xA3) -> "webm"
                else -> null
            }
            TjDownloadKind.AUDIO -> when {
                asciiAt(4, "ftyp") -> "m4a"
                asciiAt(0, "ID3") || startsWith(0xFF, 0xFB) -> "mp3"
                asciiAt(0, "OggS") -> "ogg"
                asciiAt(0, "RIFF") && asciiAt(8, "WAVE") -> "wav"
                else -> null
            }
        }
    }

    private fun maxBytesFor(kind: TjDownloadKind): Long = when (kind) {
        TjDownloadKind.IMAGE -> MAX_IMAGE_BYTES
        TjDownloadKind.VIDEO -> MAX_VIDEO_BYTES
        TjDownloadKind.AUDIO -> MAX_AUDIO_BYTES
    }

    private fun defaultBaseName(kind: TjDownloadKind): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val prefix = when (kind) {
            TjDownloadKind.IMAGE -> "TJCHATT_IMG"
            TjDownloadKind.VIDEO -> "TJCHATT_VID"
            TjDownloadKind.AUDIO -> "TJCHATT_AUD"
        }
        return "${prefix}_$stamp"
    }

    // ------------------------------------------------------------------
    // Download-tap owner lock / privacy re-check (pure, unit-tested)
    // ------------------------------------------------------------------

    /** Collections whose docs carry the allowShare/visibility lock. */
    private val RECHECKABLE_COLLECTIONS = setOf("posts", "videos", "reels", "stories")

    /** True only for a known lock-carrying collection (no arbitrary reads). */
    fun isRecheckableCollection(collection: String?): Boolean =
        collection?.trim()?.lowercase(Locale.US) in RECHECKABLE_COLLECTIONS

    /**
     * Fresh download decision at tap time, from the source doc as it is
     * NOW (the owner may have locked it after the screen loaded):
     * - the owner can always save their own media;
     * - a deleted/missing doc fails closed for everyone else;
     * - don't-share (allowShare=false) fails; a missing field is the
     *   legacy default (allowShare=true in the models), so it passes;
     * - private visibility fails for non-owners;
     * - a doc whose authorId no longer matches the expected owner fails
     *   (identity mismatch, never download someone else's lock state).
     */
    fun recheckAllowsDownload(
        isOwner: Boolean,
        docExists: Boolean,
        allowShare: Boolean?,
        visibility: String?,
        docAuthorId: String?,
        expectedOwnerId: String?
    ): Boolean {
        if (isOwner) return true
        if (!docExists) return false
        if (allowShare == false) return false
        if (visibility?.trim().equals("private", ignoreCase = true)) return false
        val expected = expectedOwnerId?.trim().orEmpty()
        val actual = docAuthorId?.trim().orEmpty()
        if (expected.isNotEmpty() && actual.isNotEmpty() && actual != expected) return false
        return true
    }

    /** Pre-Android-10 gallery writes need the legacy storage permission. */
    fun needsLegacyStoragePermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) != PackageManager.PERMISSION_GRANTED

    // ------------------------------------------------------------------
    // Download entry points
    // ------------------------------------------------------------------

    /**
     * Fire-and-forget download with toast + Downloads-channel progress /
     * complete / failed notifications. Exactly one of [url] / [base64]
     * is used (URL wins, mirroring display preference).
     */
    fun downloadInBackground(
        context: Context,
        url: String?,
        base64: String?,
        kind: TjDownloadKind,
        suggestedName: String? = null
    ) {
        val appContext = context.applicationContext
        val cleanUrl = url?.trim().orEmpty()
        if (cleanUrl.isNotEmpty() && !isAllowedDownloadUrl(cleanUrl)) {
            toast(appContext, "This media can't be downloaded.")
            return
        }
        if (cleanUrl.isEmpty() && base64.isNullOrBlank()) {
            toast(appContext, "Nothing to download here.")
            return
        }
        val notifId = notificationIds.incrementAndGet()
        toast(appContext, "Downloading…")
        TjNotificationHelper.showDownloadProgress(appContext, notifId, kind, null)
        downloadScope.launch {
            val result = download(appContext, cleanUrl, base64, kind, suggestedName) { percent ->
                TjNotificationHelper.showDownloadProgress(appContext, notifId, kind, percent)
            }
            if (result.success) {
                TjNotificationHelper.showDownloadComplete(
                    appContext, notifId, result.displayName, result.uri, result.mimeType
                )
                withContext(Dispatchers.Main) {
                    toast(appContext, "Saved to $ALBUM_NAME: ${result.displayName}")
                }
            } else {
                TjNotificationHelper.showDownloadFailed(appContext, notifId, result.message)
                withContext(Dispatchers.Main) {
                    toast(appContext, result.message.ifBlank { "Download failed. Try again." })
                }
            }
        }
    }

    /** Saves an already-decoded bitmap (fullscreen legacy photo) as JPEG. */
    fun downloadBitmapInBackground(context: Context, bitmap: Bitmap, suggestedName: String? = null) {
        val appContext = context.applicationContext
        val notifId = notificationIds.incrementAndGet()
        toast(appContext, "Downloading…")
        TjNotificationHelper.showDownloadProgress(appContext, notifId, TjDownloadKind.IMAGE, null)
        downloadScope.launch {
            val result = try {
                val out = java.io.ByteArrayOutputStream()
                val ok = bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
                if (!ok || out.size() == 0) {
                    TjDownloadResult(false, message = "This photo couldn't be saved.")
                } else {
                    saveBytes(appContext, out.toByteArray(), TjDownloadKind.IMAGE, "jpg", suggestedName)
                }
            } catch (_: Throwable) {
                TjDownloadResult(false, message = "This photo couldn't be saved.")
            }
            if (result.success) {
                TjNotificationHelper.showDownloadComplete(
                    appContext, notifId, result.displayName, result.uri, result.mimeType
                )
                withContext(Dispatchers.Main) {
                    toast(appContext, "Saved to $ALBUM_NAME: ${result.displayName}")
                }
            } else {
                TjNotificationHelper.showDownloadFailed(appContext, notifId, result.message)
                withContext(Dispatchers.Main) { toast(appContext, result.message) }
            }
        }
    }

    suspend fun download(
        context: Context,
        url: String?,
        base64: String?,
        kind: TjDownloadKind,
        suggestedName: String? = null,
        onProgress: ((Int) -> Unit)? = null
    ): TjDownloadResult = withContext(Dispatchers.IO) {
        val cleanUrl = url?.trim().orEmpty()
        when {
            cleanUrl.isNotEmpty() -> downloadFromUrl(context, cleanUrl, kind, suggestedName, onProgress)
            !base64.isNullOrBlank() -> downloadFromBase64(context, base64, kind, suggestedName)
            else -> TjDownloadResult(false, message = "Nothing to download here.")
        }
    }

    private fun downloadFromBase64(
        context: Context,
        base64: String,
        kind: TjDownloadKind,
        suggestedName: String?
    ): TjDownloadResult {
        val cap = if (kind == TjDownloadKind.IMAGE) {
            ImageUtils.MAX_BASE64_DECODE_CHARS
        } else {
            MAX_BASE64_AUDIO_CHARS
        }
        val payload = base64.substringAfter("base64,", base64).trim()
        if (payload.isEmpty() || payload.length > cap) {
            return TjDownloadResult(false, message = "This media is too large to download.")
        }
        val bytes = try {
            Base64.decode(payload, Base64.DEFAULT)
        } catch (_: Throwable) {
            null
        } ?: return TjDownloadResult(false, message = "This media couldn't be read.")
        if (bytes.isEmpty() || bytes.size > maxBytesFor(kind)) {
            return TjDownloadResult(false, message = "This media is too large to download.")
        }
        val extension = sniffExtension(kind, bytes)
            ?: return TjDownloadResult(false, message = "This media can't be downloaded.")
        return saveBytes(context, bytes, kind, extension, suggestedName)
    }

    private fun downloadFromUrl(
        context: Context,
        startUrl: String,
        kind: TjDownloadKind,
        suggestedName: String?,
        onProgress: ((Int) -> Unit)?
    ): TjDownloadResult {
        if (!isAllowedDownloadUrl(startUrl)) {
            return TjDownloadResult(false, message = "This media can't be downloaded.")
        }
        var currentUrl = startUrl
        var redirects = 0
        while (true) {
            val request = Request.Builder()
                .url(currentUrl)
                .header("User-Agent", "TJ CHATT Android")
                .build()
            val response = try {
                httpClient.newCall(request).execute()
            } catch (_: Throwable) {
                return TjDownloadResult(false, message = "Download failed. Check your internet and try again.")
            }
            response.use { resp ->
                if (resp.code in 301..308) {
                    val location = resp.header("Location")?.trim().orEmpty()
                    // Resolve relative redirects, then re-validate the hop.
                    val next = try {
                        URI(currentUrl).resolve(location).toString()
                    } catch (_: Throwable) {
                        ""
                    }
                    if (redirects >= MAX_REDIRECTS || !isAllowedDownloadUrl(next)) {
                        return TjDownloadResult(false, message = "This media can't be downloaded.")
                    }
                    redirects++
                    currentUrl = next
                    return@use Unit
                }
                if (!resp.isSuccessful) {
                    return TjDownloadResult(false, message = "Download failed (server ${resp.code}). Try again.")
                }
                val contentType = resp.header("Content-Type")
                if (!contentTypeMatches(kind, contentType)) {
                    return TjDownloadResult(false, message = "This media can't be downloaded.")
                }
                val body = resp.body
                    ?: return TjDownloadResult(false, message = "Download failed. Try again.")
                val total = body.contentLength()
                if (total > maxBytesFor(kind)) {
                    return TjDownloadResult(false, message = "This media is too large to download.")
                }
                val extension = extensionFor(kind, contentType, currentUrl)
                return saveStream(
                    context = context,
                    input = body.byteStream(),
                    totalBytes = total,
                    kind = kind,
                    extension = extension,
                    suggestedName = suggestedName,
                    onProgress = onProgress
                )
            }
            // Only reached after a redirect hop; loop with the new URL.
        }
    }

    // ------------------------------------------------------------------
    // MediaStore / legacy file writing
    // ------------------------------------------------------------------

    private fun saveBytes(
        context: Context,
        bytes: ByteArray,
        kind: TjDownloadKind,
        extension: String,
        suggestedName: String?
    ): TjDownloadResult = saveStream(
        context = context,
        input = bytes.inputStream(),
        totalBytes = bytes.size.toLong(),
        kind = kind,
        extension = extension,
        suggestedName = suggestedName,
        onProgress = null
    )

    private fun saveStream(
        context: Context,
        input: InputStream,
        totalBytes: Long,
        kind: TjDownloadKind,
        extension: String,
        suggestedName: String?,
        onProgress: ((Int) -> Unit)?
    ): TjDownloadResult {
        val displayName = sanitizeFileName(
            suggestedName?.takeIf { it.isNotBlank() } ?: defaultBaseName(kind),
            extension
        )
        val mimeType = mimeTypeFor(kind, extension)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveViaMediaStore(context, input, totalBytes, kind, displayName, mimeType, onProgress)
        } else {
            saveViaLegacyFile(context, input, totalBytes, kind, displayName, mimeType, onProgress)
        }
    }

    private fun copyCapped(
        input: InputStream,
        output: OutputStream,
        totalBytes: Long,
        maxBytes: Long,
        onProgress: ((Int) -> Unit)?
    ): Boolean {
        val buffer = ByteArray(64 * 1024)
        var written = 0L
        var lastPercent = -1
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            written += read
            if (written > maxBytes) return false
            output.write(buffer, 0, read)
            if (onProgress != null && totalBytes > 0) {
                val percent = ((written * 100) / totalBytes).toInt().coerceIn(0, 100)
                if (percent != lastPercent) {
                    lastPercent = percent
                    onProgress(percent)
                }
            }
        }
        output.flush()
        return written > 0
    }

    private fun saveViaMediaStore(
        context: Context,
        input: InputStream,
        totalBytes: Long,
        kind: TjDownloadKind,
        displayName: String,
        mimeType: String,
        onProgress: ((Int) -> Unit)?
    ): TjDownloadResult {
        val resolver = context.contentResolver
        val collection = when (kind) {
            TjDownloadKind.IMAGE -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            TjDownloadKind.VIDEO -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            TjDownloadKind.AUDIO -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val relativePath = when (kind) {
            TjDownloadKind.IMAGE -> "${Environment.DIRECTORY_PICTURES}/$ALBUM_NAME"
            TjDownloadKind.VIDEO -> "${Environment.DIRECTORY_MOVIES}/$ALBUM_NAME"
            TjDownloadKind.AUDIO -> "${Environment.DIRECTORY_MUSIC}/$ALBUM_NAME"
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = try {
            resolver.insert(collection, values)
        } catch (_: Throwable) {
            null
        } ?: return TjDownloadResult(false, message = "Couldn't save to gallery. Try again.")

        val copied = try {
            resolver.openOutputStream(uri)?.use { output ->
                copyCapped(input, output, totalBytes, maxBytesFor(kind), onProgress)
            } ?: false
        } catch (_: Throwable) {
            false
        }
        if (!copied) {
            try {
                resolver.delete(uri, null, null)
            } catch (_: Throwable) {
            }
            return TjDownloadResult(false, message = "Download failed. Try again.")
        }
        val publish = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
        try {
            resolver.update(uri, publish, null, null)
        } catch (_: Throwable) {
        }
        return TjDownloadResult(true, uri = uri, displayName = displayName, mimeType = mimeType)
    }

    @Suppress("DEPRECATION")
    private fun saveViaLegacyFile(
        context: Context,
        input: InputStream,
        totalBytes: Long,
        kind: TjDownloadKind,
        displayName: String,
        mimeType: String,
        onProgress: ((Int) -> Unit)?
    ): TjDownloadResult {
        if (needsLegacyStoragePermission(context)) {
            return TjDownloadResult(
                false,
                message = "Storage permission is needed to save downloads."
            )
        }
        val publicDir = when (kind) {
            TjDownloadKind.IMAGE -> Environment.DIRECTORY_PICTURES
            TjDownloadKind.VIDEO -> Environment.DIRECTORY_MOVIES
            TjDownloadKind.AUDIO -> Environment.DIRECTORY_MUSIC
        }
        val albumDir = File(
            Environment.getExternalStoragePublicDirectory(publicDir),
            ALBUM_NAME
        )
        if (!albumDir.exists() && !albumDir.mkdirs()) {
            return TjDownloadResult(false, message = "Couldn't save to gallery. Try again.")
        }
        // Never overwrite an existing file on legacy storage.
        var target = File(albumDir, displayName)
        if (target.exists()) {
            val base = displayName.substringBeforeLast('.')
            val ext = displayName.substringAfterLast('.', "")
            var counter = 1
            while (target.exists() && counter < 1000) {
                target = File(albumDir, "${base}_$counter.$ext")
                counter++
            }
        }
        val copied = try {
            FileOutputStream(target).use { output ->
                copyCapped(input, output, totalBytes, maxBytesFor(kind), onProgress)
            }
        } catch (_: Throwable) {
            false
        }
        if (!copied) {
            try {
                target.delete()
            } catch (_: Throwable) {
            }
            return TjDownloadResult(false, message = "Download failed. Try again.")
        }
        MediaScannerConnection.scanFile(
            context,
            arrayOf(target.absolutePath),
            arrayOf(mimeType),
            null
        )
        // API 24-28 crash lock: a file:// Uri in a notification tap throws
        // FileUriExposedException. Hand out a FileProvider content:// Uri
        // (grant-scoped to the TJ CHATT album folders in file_paths.xml);
        // if the provider cannot map it, return no Uri so the tap is a
        // safe no-op instead of a crash.
        val safeUri = try {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
        } catch (_: Throwable) {
            null
        }
        return TjDownloadResult(
            true,
            uri = safeUri,
            displayName = target.name,
            mimeType = mimeType
        )
    }

    private fun toast(context: Context, text: String) {
        try {
            Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
        } catch (_: Throwable) {
        }
    }

    /**
     * Intent that opens a downloaded file in the gallery/player.
     * Defence in depth: a legacy file:// Uri is never handed to another
     * app (FileUriExposedException on API 24+); callers check
     * [isSafeViewUri] and skip the tap action for such Uris.
     */
    fun isSafeViewUri(uri: Uri?): Boolean = isSafeViewScheme(uri?.scheme)

    internal fun isSafeViewScheme(scheme: String?): Boolean =
        scheme != null && scheme != "file"

    fun viewIntent(uri: Uri, mimeType: String): Intent =
        Intent(Intent.ACTION_VIEW).apply {
            if (isSafeViewUri(uri)) {
                setDataAndType(uri, mimeType.ifBlank { "*/*" })
            } else {
                type = mimeType.ifBlank { "*/*" }
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
}
