package com.torjanan.tjchatt.ui.components

import android.content.Context
import android.net.Uri
import com.torjanan.tjchatt.data.repository.CloudinaryUploadClient
import kotlinx.coroutines.CancellationException

private val tjPhotoUploadClient = CloudinaryUploadClient()

/**
 * Uploads a picked photo to Cloudinary first and returns its secure URL for
 * photoUrl/avatarUrl. No silent base64 fallback: failure is a Result.failure
 * with a user-readable message so the screen shows an honest error + retry
 * and keeps the picked photo/composer state intact.
 */
suspend fun tjUploadPhoto(
    context: Context,
    uri: Uri,
    hd: Boolean = false,
    onCallCreated: (okhttp3.Call?) -> Unit = {}
): Result<String> = try {
    Result.success(
        tjPhotoUploadClient.uploadImageUri(
            context = context.applicationContext,
            uri = uri,
            hd = hd,
            onCallCreated = onCallCreated
        )
    )
} catch (e: CancellationException) {
    throw e
} catch (e: Throwable) {
    Result.failure(
        IllegalStateException(
            e.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Photo upload failed. Check your connection and tap retry."
        )
    )
}

/**
 * Uploads already-encoded photo bytes (creator-photo avatar, legacy base64
 * photo being shared/forwarded) and returns the Cloudinary URL. Failure is
 * a Result.failure with an honest message — never a base64 copy.
 */
suspend fun tjUploadPhotoBytes(bytes: ByteArray): Result<String> = try {
    Result.success(tjPhotoUploadClient.uploadImageBytesAuthed(bytes = bytes))
} catch (e: CancellationException) {
    throw e
} catch (e: Throwable) {
    Result.failure(
        IllegalStateException(
            e.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Photo upload failed. Check your connection and tap retry."
        )
    )
}

/** Same contract for forwarding a legacy base64 voice note as audioUrl. */
suspend fun tjUploadVoiceBytes(bytes: ByteArray): Result<String> = try {
    Result.success(tjPhotoUploadClient.uploadVoiceNote(bytes = bytes))
} catch (e: CancellationException) {
    throw e
} catch (e: Throwable) {
    Result.failure(
        IllegalStateException(
            e.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Voice note upload nahi hua. Dobara try karo."
        )
    )
}
