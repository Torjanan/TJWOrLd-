package com.torjanan.tjchatt.data.repository

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.util.Log
import com.torjanan.tjchatt.BuildConfig
import com.torjanan.tjchatt.call.TurnCredentialProvider
import com.google.firebase.auth.FirebaseAuth
import com.torjanan.tjchatt.core.ImageUtils
import com.torjanan.tjchatt.core.VideoUploadState
import com.torjanan.tjchatt.core.VideoUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.ConnectionPool
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import java.io.IOException
import java.net.URLDecoder
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

data class CloudinaryUploadGrant(
    val cloudName: String,
    val apiKey: String,
    val timestamp: Long,
    val signature: String,
    val publicId: String,
    val resourceType: String,
    val uploadUrl: String,
    val maxVideoBytes: Long = VideoUtils.MAX_VIDEO_FILE_SIZE_BYTES,
    val maxImageBytes: Long = 10_485_760L,
    /**
     * Informational flag from the Worker indicating that direct-to-Cloudinary transfers
     * bypass the Worker and actual uploaded byte sizes are not enforced by the Worker.
     */
    val sizeLimitEnforcedByWorker: Boolean = false,
    /** Signed allowed_formats restriction; must be echoed in upload multipart. */
    val allowedFormats: String = ""
)

data class CloudinaryUploadedAsset(
    val secureUrl: String,
    val publicId: String,
    val bytes: Long,
    val durationSec: Double
)

class CloudinaryHttpException(
    val statusCode: Int,
    message: String
) : IllegalStateException(message)

/**
 * Signed direct-to-Cloudinary upload & owner-scoped delete client backed by the
 * free-tier TJ CHATT Cloudflare Worker (keeping CLOUDINARY_API_SECRET off the APK).
 */
class CloudinaryUploadClient(
    private val endpointProvider: () -> String = { BuildConfig.TURN_CREDENTIALS_ENDPOINT }
) {
    private val sharedConnectionPool: ConnectionPool by lazy {
        ConnectionPool(6, 5, TimeUnit.MINUTES)
    }

    private val signingHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            // Redirect lock: 307/308 par body (prompt/feedback/
            // signed upload) ajnabi host ko replay na ho; 3xx
            // fail-closed hai, asal route redirect par nahi chalta.
            .followRedirects(false)
            .followSslRedirects(false)
            .connectionPool(sharedConnectionPool)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .callTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private val mediaUploadHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            // Redirect lock: 307/308 par body (prompt/feedback/
            // signed upload) ajnabi host ko replay na ho; 3xx
            // fail-closed hai, asal route redirect par nahi chalta.
            .followRedirects(false)
            .followSslRedirects(false)
            .connectionPool(sharedConnectionPool)
            .protocols(listOf(Protocol.HTTP_1_1))
            .retryOnConnectionFailure(true)
            .connectTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .callTimeout(0, TimeUnit.SECONDS)
            .build()
    }

    suspend fun requestUploadSignature(
        firebaseIdToken: String,
        videoId: String,
        resourceType: String,
        fileSizeBytes: Long? = null
    ): CloudinaryUploadGrant = withContext(Dispatchers.IO) {
        if (fileSizeBytes != null) {
            if (fileSizeBytes <= 0L) {
                throw IllegalArgumentException("Unable to read selected file size.")
            }
            if (resourceType == "video" && fileSizeBytes > VideoUtils.MAX_VIDEO_FILE_SIZE_BYTES) {
                throw IllegalArgumentException(
                    "Video is ${VideoUtils.formatFileSizeMb(fileSizeBytes)}. Maximum allowed size is 100 MB."
                )
            }
            if (resourceType == "image" && fileSizeBytes > VideoUtils.MAX_THUMBNAIL_BYTES) {
                throw IllegalArgumentException("Thumbnail exceeds the 2 MB limit.")
            }
        }

        val signUrl = deriveCloudinarySignUploadUrl(endpointProvider())
        require(signUrl.isNotBlank()) {
            "Cloudflare Worker endpoint is not configured for video uploads."
        }

        val payloadJson = buildSignUploadPayloadJson(
            videoId = videoId,
            resourceType = resourceType,
            fileSizeBytes = fileSizeBytes
        )
        val request = Request.Builder()
            .url(signUrl)
            .post(payloadJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Authorization", "Bearer $firebaseIdToken")
            .header("Accept", "application/json")
            .build()

        signingHttpClient.newCall(request).execute().use { response ->
            val bodyText = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw CloudinaryHttpException(
                    statusCode = response.code,
                    message = mapHttpFailure(response.code, bodyText, stage = "signing")
                )
            }
            parseSignedUploadResponse(bodyText)
        }
    }

    suspend fun uploadBytes(
        grant: CloudinaryUploadGrant,
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
        onCallCreated: (Call?) -> Unit = {},
        stage: String = "upload"
    ): CloudinaryUploadedAsset = withContext(Dispatchers.IO) {
        require(isValidCloudinaryUploadUrl(grant.uploadUrl, grant.cloudName, grant.resourceType)) {
            "Upload URL must target Cloudinary's HTTPS upload endpoint."
        }
        val mediaType = mimeType.toMediaTypeOrNull() ?: "application/octet-stream".toMediaType()
        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", fileName, bytes.toRequestBody(mediaType))
            .addFormDataPart("api_key", grant.apiKey)
            .addFormDataPart("timestamp", grant.timestamp.toString())
            .addFormDataPart("signature", grant.signature)
            .addFormDataPart("public_id", grant.publicId)
            .addFormDataPart("overwrite", "true")
            .apply {
                if (grant.allowedFormats.isNotBlank()) {
                    addFormDataPart("allowed_formats", grant.allowedFormats)
                }
            }
            .build()

        val request = Request.Builder()
            .url(grant.uploadUrl)
            .post(multipart)
            .header("Accept", "application/json")
            .build()

        val call = mediaUploadHttpClient.newCall(request)
        onCallCreated(call)
        try {
            call.execute().use { response ->
                val bodyText = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw CloudinaryHttpException(
                        statusCode = response.code,
                        message = mapHttpFailure(response.code, bodyText, stage = stage)
                    )
                }
                parseCloudinaryUploadResponse(bodyText)
            }
        } finally {
            onCallCreated(null)
        }
    }

    suspend fun uploadContentUri(
        context: Context,
        grant: CloudinaryUploadGrant,
        contentUri: Uri,
        fileName: String,
        mimeType: String,
        expectedSizeBytes: Long,
        onCallCreated: (Call?) -> Unit = {},
        onProgress: (VideoUploadState.Uploading) -> Unit = {}
    ): CloudinaryUploadedAsset = withContext(Dispatchers.IO) {
        require(isValidCloudinaryUploadUrl(grant.uploadUrl, grant.cloudName, grant.resourceType)) {
            "Upload URL must target Cloudinary's HTTPS upload endpoint."
        }
        val maxAllowed = grant.maxVideoBytes
            .takeIf { it > 0L }
            ?.coerceAtMost(VideoUtils.MAX_VIDEO_FILE_SIZE_BYTES)
            ?: VideoUtils.MAX_VIDEO_FILE_SIZE_BYTES
        if (expectedSizeBytes <= 0L || expectedSizeBytes > maxAllowed) {
            throw IllegalArgumentException(
                "Video exceeds the ${VideoUtils.formatFileSizeMb(maxAllowed)} upload limit."
            )
        }

        val mediaType = mimeType.toMediaTypeOrNull() ?: "video/mp4".toMediaType()
        val streamingBody = StreamingUriRequestBody(
            contentResolver = context.contentResolver,
            uri = contentUri,
            contentType = mediaType,
            totalBytes = expectedSizeBytes,
            maxAllowedBytes = maxAllowed
        ) { transferred, total ->
            val safeTotal = total.coerceAtLeast(1L)
            val ratio = (transferred.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
            val scaledProgress = (0.08f + ratio * 0.87f).coerceIn(0.08f, 0.95f)
            onProgress(
                VideoUploadState.Uploading(
                    progress = scaledProgress,
                    bytesTransferred = transferred,
                    totalBytes = safeTotal,
                    stageLabel = "Uploading video..."
                )
            )
        }

        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", fileName, streamingBody)
            .addFormDataPart("api_key", grant.apiKey)
            .addFormDataPart("timestamp", grant.timestamp.toString())
            .addFormDataPart("signature", grant.signature)
            .addFormDataPart("public_id", grant.publicId)
            .addFormDataPart("overwrite", "true")
            .apply {
                if (grant.allowedFormats.isNotBlank()) {
                    addFormDataPart("allowed_formats", grant.allowedFormats)
                }
            }
            .build()

        val request = Request.Builder()
            .url(grant.uploadUrl)
            .post(multipart)
            .header("Accept", "application/json")
            .build()

        val call = mediaUploadHttpClient.newCall(request)
        onCallCreated(call)
        try {
            call.execute().use { response ->
                val bodyText = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw CloudinaryHttpException(
                        statusCode = response.code,
                        message = mapHttpFailure(response.code, bodyText, stage = "upload")
                    )
                }
                parseCloudinaryUploadResponse(bodyText)
            }
        } finally {
            onCallCreated(null)
        }
    }


    /**
     * Upload with retry on transient network failure (SSL handshake timeout,
     * connection reset, socket timeout — seen on Abdul's phone 2026-12-25).
     * Security: every attempt fetches a FRESH signed grant from the Worker;
     * a signature is never reused across retries. Backoff 1.5s then 4s,
     * max 3 attempts. Final network failure becomes a friendly Roman Urdu
     * message instead of the raw SSL error.
     */
    suspend fun uploadContentUriWithFreshGrant(
        context: Context,
        signGrant: suspend () -> CloudinaryUploadGrant,
        contentUri: Uri,
        fileName: String,
        mimeType: String,
        expectedSizeBytes: Long,
        onCallCreated: (Call?) -> Unit = {},
        onProgress: (VideoUploadState.Uploading) -> Unit = {}
    ): CloudinaryUploadedAsset = retryUpload {
        uploadContentUri(
            context = context,
            grant = signGrant(),
            contentUri = contentUri,
            fileName = fileName,
            mimeType = mimeType,
            expectedSizeBytes = expectedSizeBytes,
            onCallCreated = onCallCreated,
            onProgress = onProgress
        )
    }

    suspend fun uploadBytesWithFreshGrant(
        signGrant: suspend () -> CloudinaryUploadGrant,
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
        onCallCreated: (Call?) -> Unit = {},
        stage: String = "upload",
        firstGrant: CloudinaryUploadGrant? = null
    ): CloudinaryUploadedAsset {
        var pendingFirst = firstGrant
        return retryUpload {
        // First attempt reuses the already-issued grant (size check);
        // only retries mint a fresh signature.
        val grant = pendingFirst ?: signGrant()
        pendingFirst = null
        uploadBytes(
            grant = grant,
            bytes = bytes,
            fileName = fileName,
            mimeType = mimeType,
            onCallCreated = onCallCreated,
            stage = stage
        )
        }
    }

    private suspend fun <T> retryUpload(block: suspend () -> T): T {
        var lastError: Throwable? = null
        for (attempt in 0 until MAX_UPLOAD_ATTEMPTS) {
            try {
                return block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                lastError = e
                if (!isRetryableUploadError(e) || attempt == MAX_UPLOAD_ATTEMPTS - 1) break
                delay(UPLOAD_RETRY_DELAYS_MS[attempt])
            }
        }
        val err = lastError ?: IllegalStateException("Upload failed.")
        if (err is IOException) {
            throw IllegalStateException(friendlyNetworkErrorMessage(err), err)
        }
        throw err
    }

    /**
     * Signed grant for a standalone photo (post/story/avatar/chat), scoped by
     * the Worker to tj_chatt/images/<uid>/<imageId>. The request distinguishes
     * photos from video thumbnails by sending "resourceType":"image" plus
     * "imageId" (and no videoId); the video/thumbnail path is unchanged.
     */
    suspend fun requestImageUploadSignature(
        firebaseIdToken: String,
        imageId: String,
        fileSizeBytes: Long
    ): CloudinaryUploadGrant = withContext(Dispatchers.IO) {
        require(imageId.isNotBlank()) { "Image id is required." }
        if (fileSizeBytes <= 0L) {
            throw IllegalArgumentException("Unable to read selected photo size.")
        }
        if (fileSizeBytes > ImageUtils.MAX_CLOUDINARY_IMAGE_BYTES) {
            throw IllegalArgumentException("Photo exceeds the 10 MB upload limit.")
        }
        val signUrl = deriveCloudinarySignUploadUrl(endpointProvider())
        require(signUrl.isNotBlank()) {
            "Cloudflare Worker endpoint is not configured for photo uploads."
        }
        val payloadJson = buildImageSignUploadPayloadJson(
            imageId = imageId,
            fileSizeBytes = fileSizeBytes
        )
        val request = Request.Builder()
            .url(signUrl)
            .post(payloadJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Authorization", "Bearer $firebaseIdToken")
            .header("Accept", "application/json")
            .build()
        signingHttpClient.newCall(request).execute().use { response ->
            val bodyText = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw CloudinaryHttpException(
                    statusCode = response.code,
                    message = mapHttpFailure(response.code, bodyText, stage = "signing")
                )
            }
            val grant = parseSignedUploadResponse(bodyText)
            require(grant.resourceType == "image") {
                "Worker returned a non-image upload grant for a photo."
            }
            grant
        }
    }

    /** Uploads JPEG/PNG bytes as a photo; returns the Cloudinary secure URL. */
    suspend fun uploadImageBytes(
        firebaseIdToken: String,
        bytes: ByteArray,
        imageId: String = UUID.randomUUID().toString(),
        mimeType: String = "image/jpeg",
        onCallCreated: (Call?) -> Unit = {}
    ): String {
        require(bytes.isNotEmpty()) { "Photo is empty." }
        val grant = requestImageUploadSignature(
            firebaseIdToken = firebaseIdToken,
            imageId = imageId,
            fileSizeBytes = bytes.size.toLong()
        )
        val maxAllowed = grant.maxImageBytes
            .takeIf { it > 0L }
            ?.coerceAtMost(ImageUtils.MAX_CLOUDINARY_IMAGE_BYTES)
            ?: ImageUtils.MAX_CLOUDINARY_IMAGE_BYTES
        require(bytes.size.toLong() <= maxAllowed) {
            "Photo exceeds the ${maxAllowed / (1024 * 1024)} MB upload limit."
        }
        val extension = if (mimeType.contains("png", ignoreCase = true)) "png" else "jpg"
        return uploadBytesWithFreshGrant(
            signGrant = {
                requestImageUploadSignature(
                    firebaseIdToken = firebaseIdToken,
                    imageId = imageId,
                    fileSizeBytes = bytes.size.toLong()
                )
            },
            bytes = bytes,
            fileName = "$imageId.$extension",
            mimeType = mimeType,
            onCallCreated = onCallCreated,
            firstGrant = grant
        ).secureUrl
    }

    /**
     * Screen-facing photo flow: compress the picked [uri] to JPEG bytes,
     * fetch the signed-in user's Firebase ID token, upload to Cloudinary and
     * return the secure URL to store as photoUrl/avatarUrl. Throws with a
     * user-readable message on failure so the screen can show an honest
     * error + retry instead of silently falling back to Firestore base64.
     */
    suspend fun uploadImageUri(
        context: Context,
        uri: Uri,
        hd: Boolean = false,
        imageId: String = UUID.randomUUID().toString(),
        onCallCreated: (Call?) -> Unit = {}
    ): String {
        val bytes = ImageUtils.encodeUriToJpegBytes(context, uri, hd = hd)
            ?: throw IllegalStateException("Could not read that photo. Try another one.")
        return uploadImageBytesAuthed(bytes = bytes, imageId = imageId, onCallCreated = onCallCreated)
    }

    /**
     * Uploads already-encoded JPEG bytes (creator-photo avatar, legacy
     * base64 photo being shared/forwarded, legacy LIVE cover) for the
     * signed-in user and returns the Cloudinary secure URL. Same honest
     * failure contract as [uploadImageUri]: no Firestore base64 fallback.
     */
    suspend fun uploadImageBytesAuthed(
        bytes: ByteArray,
        imageId: String = UUID.randomUUID().toString(),
        onCallCreated: (Call?) -> Unit = {}
    ): String {
        val user = FirebaseAuth.getInstance().currentUser
            ?: throw IllegalStateException("Please sign in again before uploading a photo.")
        val token = user.getIdToken(false).await()?.token?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in again before uploading a photo.")
        return try {
            uploadImageBytes(firebaseIdToken = token, bytes = bytes, imageId = imageId, onCallCreated = onCallCreated)
        } catch (e: CloudinaryHttpException) {
            if (e.statusCode != 401) throw e
            // One forced-refresh retry for an expired ID token.
            val refreshed = user.getIdToken(true).await()?.token?.takeIf { it.isNotBlank() }
                ?: throw e
            uploadImageBytes(firebaseIdToken = refreshed, bytes = bytes, imageId = imageId, onCallCreated = onCallCreated)
        }
    }

    /**
     * Signed grant for a chat voice note (purpose:"voice"), scoped by the
     * Worker to tj_chatt/voice/<uid>/<voiceId> with an audio format lock,
     * 512 KB declared-size cap and daily caps. Cloudinary stores audio under
     * resource_type "video".
     */
    suspend fun requestVoiceUploadSignature(
        firebaseIdToken: String,
        voiceId: String,
        fileSizeBytes: Long
    ): CloudinaryUploadGrant = withContext(Dispatchers.IO) {
        require(voiceId.isNotBlank()) { "Voice id is required." }
        if (fileSizeBytes <= 0L) {
            throw IllegalArgumentException("Voice note file khali hai, dobara record karo.")
        }
        if (fileSizeBytes > MAX_VOICE_NOTE_BYTES) {
            throw IllegalArgumentException("Voice note bohat bari hai, choti recording bhejo.")
        }
        val signUrl = deriveCloudinarySignUploadUrl(endpointProvider())
        require(signUrl.isNotBlank()) {
            "Voice note upload service configure nahi hai. Baad mein dobara try karo."
        }
        val payloadJson = buildVoiceSignUploadPayloadJson(
            voiceId = voiceId,
            fileSizeBytes = fileSizeBytes
        )
        val request = Request.Builder()
            .url(signUrl)
            .post(payloadJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Authorization", "Bearer $firebaseIdToken")
            .header("Accept", "application/json")
            .build()
        signingHttpClient.newCall(request).execute().use { response ->
            val bodyText = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw CloudinaryHttpException(
                    statusCode = response.code,
                    message = mapHttpFailure(response.code, bodyText, stage = "voice-sign")
                )
            }
            val grant = parseSignedUploadResponse(bodyText)
            require(grant.resourceType == "video" && grant.publicId.startsWith("tj_chatt/voice/")) {
                "Voice note upload grant ghalat aya. Dobara try karo."
            }
            grant
        }
    }

    /**
     * Screen/repository-facing voice flow: fetch the signed-in user's
     * Firebase ID token, upload the recorded M4A bytes to Cloudinary with
     * fresh-grant retries, and return the secure URL to store as audioUrl.
     * Throws with an honest Roman Urdu message on failure — the caller must
     * surface it; there is deliberately no Firestore base64 fallback.
     */
    suspend fun uploadVoiceNote(
        bytes: ByteArray,
        voiceId: String = UUID.randomUUID().toString().replace("-", ""),
        onCallCreated: (Call?) -> Unit = {}
    ): String {
        require(bytes.isNotEmpty()) { "Voice note file khali hai, dobara record karo." }
        require(bytes.size.toLong() <= MAX_VOICE_NOTE_BYTES) {
            "Voice note bohat bari hai, choti recording bhejo."
        }
        val user = FirebaseAuth.getInstance().currentUser
            ?: throw IllegalStateException(
                "Voice note bhejne se pehle dobara Google se sign in karo."
            )
        suspend fun uploadWith(token: String): String = uploadBytesWithFreshGrant(
            signGrant = {
                requestVoiceUploadSignature(
                    firebaseIdToken = token,
                    voiceId = voiceId,
                    fileSizeBytes = bytes.size.toLong()
                )
            },
            bytes = bytes,
            fileName = "$voiceId.m4a",
            mimeType = "audio/mp4",
            onCallCreated = onCallCreated,
            stage = "voice-upload"
        ).secureUrl
        val token = user.getIdToken(false).await()?.token?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException(
                "Voice note bhejne se pehle dobara Google se sign in karo."
            )
        return try {
            uploadWith(token)
        } catch (e: CloudinaryHttpException) {
            if (e.statusCode != 401) throw e
            // One forced-refresh retry for an expired ID token.
            val refreshed = user.getIdToken(true).await()?.token?.takeIf { it.isNotBlank() }
                ?: throw e
            uploadWith(refreshed)
        }
    }

    suspend fun deleteVideoAssets(
        firebaseIdToken: String,
        videoId: String,
        resourceType: String = "both"
    ) = withContext(Dispatchers.IO) {
        val deleteUrl = deriveCloudinaryDeleteUrl(endpointProvider())
        require(deleteUrl.isNotBlank()) {
            "Cloudflare Worker endpoint is not configured for video deletion."
        }

        val payloadJson =
            "{\"videoId\":\"${escapeJson(videoId)}\",\"resourceType\":\"${escapeJson(resourceType)}\"}"
        val request = Request.Builder()
            .url(deleteUrl)
            .post(payloadJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Authorization", "Bearer $firebaseIdToken")
            .header("Accept", "application/json")
            .build()

        signingHttpClient.newCall(request).execute().use { response ->
            val bodyText = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw CloudinaryHttpException(
                    statusCode = response.code,
                    message = mapHttpFailure(response.code, bodyText, stage = "delete")
                )
            }
            Log.d(TAG, "Cloudinary delete succeeded for $videoId ($resourceType)")
        }
    }

    suspend fun deleteImageAsset(firebaseIdToken: String, imageId: String) =
        withContext(Dispatchers.IO) {
            val deleteUrl = deriveCloudinaryDeleteUrl(endpointProvider())
            require(deleteUrl.isNotBlank()) { "Worker endpoint not configured." }
            val payloadJson =
                "{\"purpose\":\"image\",\"imageId\":\"${escapeJson(imageId)}\"}"
            val request = Request.Builder()
                .url(deleteUrl)
                .post(payloadJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("Authorization", "Bearer $firebaseIdToken")
                .header("Accept", "application/json")
                .build()
            signingHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw CloudinaryHttpException(
                        statusCode = response.code,
                        message = mapHttpFailure(response.code, response.body?.string().orEmpty(), stage = "delete")
                    )
                }
            }
        }

    suspend fun deleteVoiceAsset(firebaseIdToken: String, voiceId: String) =
        withContext(Dispatchers.IO) {
            val deleteUrl = deriveCloudinaryDeleteUrl(endpointProvider())
            require(deleteUrl.isNotBlank()) { "Worker endpoint not configured." }
            val payloadJson =
                "{\"purpose\":\"voice\",\"voiceId\":\"${escapeJson(voiceId)}\"}"
            val request = Request.Builder()
                .url(deleteUrl)
                .post(payloadJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("Authorization", "Bearer $firebaseIdToken")
                .header("Accept", "application/json")
                .build()
            signingHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw CloudinaryHttpException(
                        statusCode = response.code,
                        message = mapHttpFailure(response.code, response.body?.string().orEmpty(), stage = "delete")
                    )
                }
            }
        }

    private class StreamingUriRequestBody(
        private val contentResolver: ContentResolver,
        private val uri: Uri,
        private val contentType: MediaType,
        private val totalBytes: Long,
        private val maxAllowedBytes: Long,
        private val onBytesWritten: (Long, Long) -> Unit
    ) : RequestBody() {
        override fun contentType(): MediaType = contentType

        override fun contentLength(): Long = totalBytes

        override fun writeTo(sink: BufferedSink) {
            val stream = contentResolver.openInputStream(uri)
                ?: throw IOException("Unable to open selected video stream.")
            stream.use { input ->
                val buffer = ByteArray(512 * 1024)
                var uploaded = 0L
                var lastNotified = 0L
                var lastNotifiedNs = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    uploaded += read
                    if (uploaded > maxAllowedBytes) {
                        throw IOException(
                            "Video exceeds the ${VideoUtils.formatFileSizeMb(maxAllowedBytes)} upload limit."
                        )
                    }
                    sink.write(buffer, 0, read)
                    val nowNs = System.nanoTime()
                    val reachedEnd = uploaded >= totalBytes
                    if (reachedEnd || (uploaded - lastNotified >= 512 * 1024 && nowNs - lastNotifiedNs >= 140_000_000L)) {
                        lastNotified = uploaded
                        lastNotifiedNs = nowNs
                        onBytesWritten(uploaded, totalBytes.coerceAtLeast(uploaded))
                    }
                }
                sink.flush()
            }
        }
    }

    companion object {
        private const val TAG = "CloudinaryUploadClient"
        internal const val MAX_UPLOAD_ATTEMPTS = 3
        internal val UPLOAD_RETRY_DELAYS_MS = listOf(1_500L, 4_000L)

        /** Transient network/server failures worth one more attempt. */
        internal fun isRetryableUploadError(error: Throwable): Boolean = when (error) {
            is CancellationException -> false
            is CloudinaryHttpException -> error.statusCode == 408 || error.statusCode in 500..599
            is IOException -> true
            else -> false
        }

        internal fun friendlyNetworkErrorMessage(error: Throwable): String =
            "Internet connection toot gaya, upload nahi ho saka. " +
                "Net check kar ke dobara try karo."

        internal fun deriveWorkerBaseUrl(rawTurnEndpoint: String): String {
            val trimmed = rawTurnEndpoint.trim()
            if (trimmed.isEmpty() || !TurnCredentialProvider.isValidTurnEndpointUrl(trimmed)) {
                return ""
            }
            val withoutTrailingSlash = trimmed.trimEnd('/')
            return when {
                withoutTrailingSlash.endsWith("/turn-credentials") ->
                    withoutTrailingSlash.removeSuffix("/turn-credentials")
                else -> withoutTrailingSlash
            }
        }

        fun deriveCloudinarySignUploadUrl(rawTurnEndpoint: String): String {
            val base = deriveWorkerBaseUrl(rawTurnEndpoint)
            return if (base.isEmpty()) "" else "$base/cloudinary/sign-upload"
        }

        fun deriveCloudinaryDeleteUrl(rawTurnEndpoint: String): String {
            val base = deriveWorkerBaseUrl(rawTurnEndpoint)
            return if (base.isEmpty()) "" else "$base/cloudinary/delete"
        }

        internal fun buildSignUploadPayloadJson(
            videoId: String,
            resourceType: String,
            fileSizeBytes: Long? = null
        ): String = buildString {
            append("{\"videoId\":\"")
            append(escapeJson(videoId))
            append("\",\"resourceType\":\"")
            append(escapeJson(resourceType))
            append('"')
            if (fileSizeBytes != null && fileSizeBytes > 0L) {
                append(",\"fileSizeBytes\":")
                append(fileSizeBytes)
            }
            append('}')
        }

        /** Matches the Worker voice sign cap (512 KB declared size). */
        internal const val MAX_VOICE_NOTE_BYTES = 524_288L

        /**
         * Voice sign request: purpose "voice" + voiceId tells the Worker
         * this is a chat voice note (tj_chatt/voice/<uid>/<voiceId>), with
         * the recorded format declared so the audio lock is explicit.
         */
        internal fun buildVoiceSignUploadPayloadJson(
            voiceId: String,
            fileSizeBytes: Long
        ): String = buildString {
            append("{\"purpose\":\"voice\",\"voiceId\":\"")
            append(escapeJson(voiceId))
            append("\",\"resourceType\":\"video\",\"format\":\"m4a\"")
            append(",\"fileSizeBytes\":")
            append(fileSizeBytes)
            append('}')
        }

        /**
         * Photo sign request: "resourceType":"image" + "imageId" tells the
         * Worker this is a standalone photo (tj_chatt/images/<uid>/<imageId>),
         * not a video thumbnail. No videoId field is sent.
         */
        internal fun buildImageSignUploadPayloadJson(
            imageId: String,
            fileSizeBytes: Long? = null
        ): String = buildString {
            append("{\"imageId\":\"")
            append(escapeJson(imageId))
            append("\",\"resourceType\":\"image\"")
            if (fileSizeBytes != null && fileSizeBytes > 0L) {
                append(",\"fileSizeBytes\":")
                append(fileSizeBytes)
            }
            append('}')
        }

        fun derivePushSendUrl(rawTurnEndpoint: String): String {
            val base = deriveWorkerBaseUrl(rawTurnEndpoint)
            return if (base.isEmpty()) "" else "$base/push/send"
        }

        internal fun isValidCloudinaryUploadUrl(
            rawUrl: String,
            cloudName: String,
            resourceType: String
        ): Boolean {
            val trimmed = rawUrl.trim()
            val cleanCloudName = cloudName.trim()
            val cleanResourceType = resourceType.trim().lowercase(Locale.US)
            if (cleanCloudName.isEmpty()) return false
            if (cleanResourceType != "video" && cleanResourceType != "image") return false
            if (!trimmed.startsWith("https://")) return false
            if (trimmed.any { it.isWhitespace() || it.code < 0x20 || it.code == 0x7f }) return false
            if ('?' in trimmed || '#' in trimmed || '\\' in trimmed) return false

            val afterScheme = trimmed.removePrefix("https://")
            val slashIndex = afterScheme.indexOf('/')
            if (slashIndex <= 0) return false

            val authority = afterScheme.substring(0, slashIndex)
            if ('@' in authority || ':' in authority) return false
            if (authority != "api.cloudinary.com") return false

            val path = afterScheme.substring(slashIndex)
            val segments = path.split('/')
            if (segments.size != 5) return false
            if (segments[0].isNotEmpty() || segments[1] != "v1_1") return false

            val rawCloudSegment = segments[2]
            if (rawCloudSegment.isEmpty() || rawCloudSegment == "." || rawCloudSegment == "..") {
                return false
            }
            val decodedCloudSegment = try {
                if ('+' in rawCloudSegment) rawCloudSegment else URLDecoder.decode(rawCloudSegment, "UTF-8")
            } catch (_: IllegalArgumentException) {
                return false
            }
            if (decodedCloudSegment != cleanCloudName && rawCloudSegment != cleanCloudName) {
                return false
            }
            if ('/' in decodedCloudSegment || decodedCloudSegment == "." || decodedCloudSegment == "..") {
                return false
            }

            return segments[3] == cleanResourceType && segments[4] == "upload"
        }

        internal fun parseSignedUploadResponse(jsonBody: String): CloudinaryUploadGrant {
            val root = MiniJsonParser(jsonBody).parseValue() as? Map<*, *>
                ?: throw IllegalArgumentException("Signing response must be a JSON object")

            val cloudName = (root["cloudName"] as? String).orEmpty().trim()
            val apiKey = (root["apiKey"] as? String).orEmpty().trim()
            val timestamp = (root["timestamp"] as? Number)?.toLong() ?: 0L
            val signature = (root["signature"] as? String).orEmpty().trim()
            val publicId = (root["publicId"] as? String).orEmpty().trim()
            val rawResourceType = (root["resourceType"] as? String).orEmpty().trim().lowercase(Locale.US)
            val resolvedResourceType = rawResourceType.ifBlank { "video" }
            val uploadUrl = (root["uploadUrl"] as? String).orEmpty().trim()
            val maxVideoBytes = (root["maxVideoBytes"] as? Number)?.toLong()
                ?: VideoUtils.MAX_VIDEO_FILE_SIZE_BYTES
            val maxImageBytes = (root["maxImageBytes"] as? Number)?.toLong()
                ?: 10_485_760L
            val sizeLimitEnforcedByWorker = (root["sizeLimitEnforcedByWorker"] as? Boolean) ?: false
            val allowedFormats = (root["allowedFormats"] as? String).orEmpty().trim()

            require(cloudName.isNotEmpty() && apiKey.isNotEmpty() && signature.isNotEmpty()) {
                "Incomplete upload signature response."
            }
            require(publicId.isNotEmpty() && timestamp > 0L) {
                "Invalid upload signature metadata."
            }
            require(resolvedResourceType == "video" || resolvedResourceType == "image") {
                "Unsupported Cloudinary upload resource type."
            }
            require(isValidCloudinaryUploadUrl(uploadUrl, cloudName, resolvedResourceType)) {
                "Upload URL must target https://api.cloudinary.com/v1_1/$cloudName/$resolvedResourceType/upload."
            }

            return CloudinaryUploadGrant(
                cloudName = cloudName,
                apiKey = apiKey,
                timestamp = timestamp,
                signature = signature,
                publicId = publicId,
                resourceType = resolvedResourceType,
                uploadUrl = uploadUrl,
                maxVideoBytes = maxVideoBytes,
                maxImageBytes = maxImageBytes,
                sizeLimitEnforcedByWorker = sizeLimitEnforcedByWorker,
                allowedFormats = allowedFormats
            )
        }

        internal fun parseCloudinaryUploadResponse(jsonBody: String): CloudinaryUploadedAsset {
            val root = MiniJsonParser(jsonBody).parseValue() as? Map<*, *>
                ?: throw IllegalArgumentException("Cloudinary response must be a JSON object")

            val secureRaw = (root["secure_url"] as? String).orEmpty().trim()
            val fallbackRaw = (root["url"] as? String).orEmpty().trim()
            val resolvedUrl = when {
                secureRaw.startsWith("https://") -> secureRaw
                fallbackRaw.startsWith("https://") -> fallbackRaw
                fallbackRaw.startsWith("http://") -> "https://" + fallbackRaw.removePrefix("http://")
                else -> ""
            }
            val publicId = (root["public_id"] as? String).orEmpty().trim()
            val bytes = (root["bytes"] as? Number)?.toLong() ?: 0L
            val durationSec = (root["duration"] as? Number)?.toDouble() ?: 0.0

            require(resolvedUrl.startsWith("https://") && publicId.isNotEmpty()) {
                "Cloudinary did not return a valid HTTPS media URL."
            }

            return CloudinaryUploadedAsset(
                secureUrl = resolvedUrl,
                publicId = publicId,
                bytes = bytes,
                durationSec = durationSec
            )
        }

        fun buildFallbackVideoThumbnailUrl(videoSecureUrl: String): String {
            val clean = videoSecureUrl.trim()
            if (!clean.startsWith("https://") || !clean.contains("/video/upload/")) {
                return ""
            }
            val withFrameTransform = clean.replaceFirst(
                "/video/upload/",
                "/video/upload/so_1,f_jpg/"
            )
            val withoutQuery = withFrameTransform.substringBefore("?")
            val lastSlash = withoutQuery.lastIndexOf('/')
            val lastDot = withoutQuery.lastIndexOf('.')
            return if (lastDot > lastSlash) {
                withoutQuery.substring(0, lastDot) + ".jpg"
            } else {
                "$withoutQuery.jpg"
            }
        }

        internal fun mapHttpFailure(code: Int, rawBody: String, stage: String): String {
            val extractedError = extractErrorMessage(rawBody)
            if (stage.startsWith("voice")) {
                return when (code) {
                    401 -> "Voice note bhejne se pehle dobara Google se sign in karo."
                    403 -> extractedError.ifBlank {
                        "Ye account abhi naya ya unverified hai, voice note abhi nahi bhej sakte."
                    }
                    413 -> "Voice note bohat bari hai, choti recording bhejo."
                    420, 429 -> "Aaj ki voice note limit khatam ho gayi hai. Kal dobara try karo."
                    503 -> "Voice note upload service abhi tayyar nahi hai. Baad mein dobara try karo."
                    in 500..599 -> "Voice note upload nahi ho saka. Thodi dair baad dobara try karo."
                    else -> extractedError.ifBlank {
                        "Voice note upload nahi ho saka (HTTP $code). Dobara try karo."
                    }
                }
            }
            return when (code) {
                403 -> extractedError.ifBlank {
                    "Ye account abhi naya ya unverified hai, ye feature abhi band hai."
                }
                401 -> if (stage == "delete") {
                    "Please sign in with Google again before deleting this video."
                } else {
                    "Please sign in with Google again before uploading."
                }
                413 -> "Video exceeds Cloudinary Free's 100 MB file size limit."
                420, 429 -> "Cloudinary Free monthly quota or rate limit was reached. Try again later or delete unused videos."
                503 -> extractedError.ifBlank {
                    "Cloudinary secrets are not configured on the Cloudflare Worker yet."
                }
                400 -> when {
                    extractedError.contains("File size too large", ignoreCase = true) ->
                        "Video exceeds Cloudinary Free's 100 MB upload limit."
                    extractedError.contains("Invalid Signature", ignoreCase = true) ->
                        "Upload signature verification failed. Check CLOUDINARY_API_SECRET on your Cloudflare Worker."
                    extractedError.isNotBlank() -> extractedError
                    else -> "Invalid $stage request (HTTP 400)."
                }
                in 500..599 -> "Media service temporarily unavailable (HTTP $code). Please try again."
                else -> extractedError.ifBlank { "Video $stage failed (HTTP $code)." }
            }
        }

        private fun extractErrorMessage(rawBody: String): String {
            if (rawBody.isBlank()) return ""
            return try {
                val root = MiniJsonParser(rawBody).parseValue() as? Map<*, *> ?: return ""
                when (val err = root["error"]) {
                    is String -> err.take(240)
                    is Map<*, *> -> (err["message"] as? String)?.take(240).orEmpty()
                    else -> ""
                }
            } catch (_: Throwable) {
                ""
            }
        }

        internal fun escapeJson(value: String): String = buildString(value.length) {
            for (ch in value) {
                when (ch) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> append(ch)
                }
            }
        }
    }

    private class MiniJsonParser(private val src: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) throw IllegalArgumentException("Unexpected end of JSON")
            return when (val ch = src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> expectLiteral("true", true)
                'f' -> expectLiteral("false", false)
                'n' -> expectLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected JSON char '$ch' at $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            pos++
            val map = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (peek('}')) {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                if (!peek('"')) throw IllegalArgumentException("Expected object key at $pos")
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                when {
                    peek(',') -> pos++
                    peek('}') -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            pos++
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (peek(']')) {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWhitespace()
                when {
                    peek(',') -> pos++
                    peek(']') -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at $pos")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) throw IllegalArgumentException("Unterminated escape")
                        when (val esc = src[pos++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) throw IllegalArgumentException("Invalid unicode escape")
                                val code = src.substring(pos, pos + 4).toInt(16)
                                sb.append(code.toChar())
                                pos += 4
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated JSON string")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (peek('-')) pos++
            while (pos < src.length && src[pos].isDigit()) pos++
            var isFloat = false
            if (pos < src.length && src[pos] == '.') {
                isFloat = true
                pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            val token = src.substring(start, pos)
            return if (isFloat) token.toDouble() else token.toLong()
        }

        private fun <T> expectLiteral(literal: String, value: T): T {
            if (!src.startsWith(literal, pos)) {
                throw IllegalArgumentException("Expected '$literal' at $pos")
            }
            pos += literal.length
            return value
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        private fun peek(c: Char): Boolean = pos < src.length && src[pos] == c

        private fun expect(c: Char) {
            if (pos >= src.length || src[pos] != c) {
                throw IllegalArgumentException("Expected '$c' at $pos")
            }
            pos++
        }
    }
}

/**
 * Fire-and-forget push trigger: POST {recipientUid, eventType, preview?} to
 * the Worker /push/send with the sender's Firebase ID token. The Worker owns
 * FCM credentials and device-token lookup; if its push secret is not
 * configured yet (or anything else fails) this fails silently — push must
 * never block or break the user action that triggered it.
 *
 * Event types: "message", "call", "friend_request", "live", "reaction",
 * "comment". For "live", recipientUid is the HOST's uid and the Worker is
 * expected to fan out to the host's friends/followers; every other event
 * type is skipped when recipient == sender.
 */
class PushNotifyClient(
    private val endpointProvider: () -> String = { BuildConfig.TURN_CREDENTIALS_ENDPOINT }
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            // Redirect lock: 307/308 par body (prompt/feedback/
            // signed upload) ajnabi host ko replay na ho; 3xx
            // fail-closed hai, asal route redirect par nahi chalta.
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    fun notify(recipientUid: String, eventType: String, preview: String? = null, callId: String? = null, conversationId: String? = null) {
        val recipient = recipientUid.trim()
        val type = eventType.trim()
        if (recipient.isEmpty() || type.isEmpty()) return
        scope.launch {
            try {
                // No client delay: the Worker verifies the real event
                // server-side and retries briefly if the Firestore doc
                // has not landed yet, so push fires at tap time.
                val user = FirebaseAuth.getInstance().currentUser ?: return@launch
                if (recipient == user.uid && type != EVENT_LIVE) return@launch
                val url = CloudinaryUploadClient.derivePushSendUrl(endpointProvider())
                if (url.isBlank()) return@launch
                val token = user.getIdToken(false).await()?.token
                    ?.takeIf { it.isNotBlank() } ?: return@launch
                val request = Request.Builder()
                    .url(url)
                    .post(
                        buildPushPayloadJson(recipient, type, preview, callId, conversationId)
                            .toRequestBody("application/json; charset=utf-8".toMediaType())
                    )
                    .header("Authorization", "Bearer $token")
                    .header("Accept", "application/json")
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    // Silent by design: 503 = push secret not configured yet,
                    // 404 = no device token, etc. Never surface to the user.
                    Log.d(TAG, "push/send $type -> HTTP ${response.code}")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.d(TAG, "push/send $type skipped: ${e.message}")
            }
        }
    }

    companion object {
        private const val TAG = "PushNotifyClient"
        const val EVENT_MESSAGE = "message"
        const val EVENT_CALL = "call"
        const val EVENT_FRIEND_REQUEST = "friend_request"
        const val EVENT_LIVE = "live"
        const val EVENT_REACTION = "reaction"
        const val EVENT_COMMENT = "comment"
        internal const val MAX_PREVIEW_CHARS = 140

        internal fun buildPushPayloadJson(
            recipientUid: String,
            eventType: String,
            preview: String? = null,
            callId: String? = null,
            conversationId: String? = null
        ): String = buildString {
            append("{\"recipientUid\":\"")
            append(CloudinaryUploadClient.escapeJson(recipientUid.trim()))
            append("\",\"eventType\":\"")
            append(CloudinaryUploadClient.escapeJson(eventType.trim()))
            append('"')
            val cleanPreview = preview?.trim()?.take(MAX_PREVIEW_CHARS).orEmpty()
            if (!callId.isNullOrBlank()) {
                append(",\"callId\":\"")
                append(CloudinaryUploadClient.escapeJson(callId.trim()))
                append('"')
            }
            if (!conversationId.isNullOrBlank()) {
                append(",\"conversationId\":\"")
                append(CloudinaryUploadClient.escapeJson(conversationId.trim()))
                append('"')
            }
            if (cleanPreview.isNotEmpty()) {
                append(",\"preview\":\"")
                append(CloudinaryUploadClient.escapeJson(cleanPreview))
                append('"')
            }
            append('}')
        }
    }
}

/** Shared instance for screen/component call sites. */
object TjPush {
    private val client = PushNotifyClient()
    fun notify(
        recipientUid: String,
        eventType: String,
        preview: String? = null,
        callId: String? = null,
        conversationId: String? = null
    ) = client.notify(recipientUid, eventType, preview, callId, conversationId)
}
