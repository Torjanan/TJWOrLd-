package com.torjanan.tjchatt.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.WriteBatch
import kotlinx.coroutines.tasks.await

/**
 * Spam rate-limit marker writer. Firestore rules require every
 * content/comment/message create to bump
 * users/{uid}/rate_limits/{bucket} in the same batch, tied by lastId
 * to the exact new doc; the marker only moves count+1 inside its
 * 1-hour window or resets after it. This helper reads the current
 * marker (cache first, so offline sends still work) and adds the
 * correct transition to the caller's batch.
 */
object RateLimitMarker {
    const val BUCKET_CONTENT = "content"
    const val BUCKET_COMMENT = "comment"
    const val BUCKET_MESSAGE = "message"
    const val BUCKET_CALL = "call"
    const val BUCKET_FRIEND = "friend"
    const val BUCKET_GUEST = "guest"
    private const val WINDOW_MS = 60L * 60L * 1000L

    suspend fun addToBatch(
        db: FirebaseFirestore,
        batch: WriteBatch,
        uid: String,
        bucket: String,
        lastId: String
    ) {
        val ref = db.collection("users").document(uid)
            .collection("rate_limits").document(bucket)
        val snap = try {
            ref.get(Source.CACHE).await()
        } catch (_: Exception) {
            null
        } ?: try {
            ref.get().await()
        } catch (_: Exception) {
            null
        }
        val windowStartMs = (snap?.getTimestamp("windowStart") as? Timestamp)
            ?.toDate()?.time
        val nowMs = System.currentTimeMillis()
        val inWindow = snap != null && snap.exists() &&
            windowStartMs != null && windowStartMs > nowMs - WINDOW_MS
        if (inWindow) {
            batch.update(
                ref,
                mapOf(
                    "count" to FieldValue.increment(1L),
                    "lastId" to lastId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        } else if (snap != null && snap.exists()) {
            // Window expired: reset. Rules only allow this after 1 hour.
            batch.update(
                ref,
                mapOf(
                    "count" to 1L,
                    "lastId" to lastId,
                    "windowStart" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        } else {
            batch.set(
                ref,
                mapOf(
                    "userId" to uid,
                    "count" to 1L,
                    "lastId" to lastId,
                    "windowStart" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
    }
}
