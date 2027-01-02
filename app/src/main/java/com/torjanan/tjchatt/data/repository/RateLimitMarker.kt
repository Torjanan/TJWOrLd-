package com.torjanan.tjchatt.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.Transaction
import com.google.firebase.firestore.WriteBatch
import kotlinx.coroutines.tasks.await

/**
 * Spam rate-limit marker writer. Firestore rules require every
 * content/comment/message create to bump
 * users/{uid}/rate_limits/{bucket} in the same batch, tied by lastId
 * to the exact new doc AND its full place. Callers must pass the
 * SCOPED id rules expect: content "post/<id>" / "video/<id>" /
 * "reel/<id>" / "story/<id>", comment "<type>/<parentId>/<commentId>",
 * message "<conversationId>/<messageId>" (top-level buckets friend /
 * conversation / call / follow / live keep their unique doc id, guest
 * is "<streamId>_<uid>"). An unscoped id lets one batch mint the same
 * doc id in many places for a single count+1, so rules reject it.
 * The marker only moves count+1 inside its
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
    const val BUCKET_CONVERSATION = "conversation"
    const val BUCKET_LIVE = "live"
    const val BUCKET_FOLLOW = "follow"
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

    /**
     * Same marker transition inside a transaction (LIVE create).
     * The marker doc is read inside the transaction so a concurrent
     * create conflicts and retries instead of both writing count+1
     * off the same stale read.
     */
    fun addToTransaction(
        db: FirebaseFirestore,
        tx: Transaction,
        uid: String,
        bucket: String,
        lastId: String
    ) {
        val ref = db.collection("users").document(uid)
            .collection("rate_limits").document(bucket)
        val snap = tx.get(ref)
        val windowStartMs = (snap.getTimestamp("windowStart") as? Timestamp)
            ?.toDate()?.time
        val nowMs = System.currentTimeMillis()
        val inWindow = snap.exists() &&
            windowStartMs != null && windowStartMs > nowMs - WINDOW_MS
        when {
            inWindow -> tx.update(
                ref,
                mapOf(
                    "count" to FieldValue.increment(1L),
                    "lastId" to lastId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            snap.exists() -> tx.update(
                ref,
                mapOf(
                    "count" to 1L,
                    "lastId" to lastId,
                    "windowStart" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            else -> tx.set(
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
