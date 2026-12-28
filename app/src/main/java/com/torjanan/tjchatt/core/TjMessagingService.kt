package com.torjanan.tjchatt.core

import com.torjanan.tjchatt.BuildConfig
import com.torjanan.tjchatt.R
import com.torjanan.tjchatt.data.repository.fcmTokenDocId
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Handles Firebase Cloud Messaging token refreshes and incoming pushes.
 *
 * Pushes are DATA-ONLY (no FCM notification payload), high priority: the
 * system never displays them itself, so killed/background/foreground all
 * go through [TjNotificationHelper] — grouping, MessagingStyle, Reply /
 * Mark-as-read, open-chat suppression and the one canonical dedup key
 * work identically in every app state.
 */
class TjMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val uid = Firebase.auth.currentUser?.uid ?: return
        val cleanToken = token.trim()
        if (cleanToken.length < 10) return

        try {
            val dbId = getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            val docId = fcmTokenDocId(cleanToken)
            db.collection("users").document(uid)
                .collection("fcm_tokens").document(docId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "token" to cleanToken.take(512),
                        "platform" to "android",
                        "appVersion" to BuildConfig.VERSION_NAME.take(32),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
        } catch (_: Throwable) {
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        if (data.isEmpty()) return

        // Account isolation: a push is only ever shown for the signed-in
        // account it was addressed to. Signed out / wrong account = drop.
        val signedInUid = Firebase.auth.currentUser?.uid
        if (signedInUid.isNullOrBlank()) return
        val recipientId = data["recipientId"].orEmpty()
        if (recipientId.isNotBlank() && recipientId != signedInUid) return

        // Respect the in-app notifications toggle even if a push was
        // already in flight when it was switched off.
        val prefsManager = PreferencesManager(applicationContext)
        val notificationsEnabled = prefsManager.notificationsEnabledMirror(signedInUid)
            ?: runBlocking(Dispatchers.IO) {
                withTimeoutOrNull(1500L) {
                    prefsManager.isNotificationsEnabledNow(signedInUid)
                }
            } ?: true
        if (!notificationsEnabled) return

        val type = data["type"].orEmpty().trim().lowercase().ifBlank { "message" }
        val title = data["title"].orEmpty().ifBlank { "TJ CHATT" }
        val body = data["body"].orEmpty()
        val senderId = data["senderId"].orEmpty()
        val senderName = data["senderName"].orEmpty()
        val dedupKey = data["dedupKey"].orEmpty().ifBlank {
            TjNotificationHelper.canonicalDedupKey(
                type = type,
                eventId = data["eventId"].orEmpty(),
                senderId = senderId,
                fallbackId = message.messageId?.let { "fcm_$it" }.orEmpty()
            )
        }

        if (type == "call") {
            TjNotificationHelper.showCallNotification(
                context = applicationContext,
                callId = data["callId"].orEmpty(),
                title = title,
                body = body,
                callerName = senderName,
                callerId = senderId.ifBlank { data["targetId"].orEmpty() },
                recipientId = recipientId.ifBlank { signedInUid },
                isVideoCall = data["callType"] == "video"
            )
            return
        }

        val conversationId = data["conversationId"].orEmpty()
        TjNotificationHelper.showAlertNotification(
            context = applicationContext,
            type = type,
            title = title,
            body = body,
            targetId = data["targetId"].orEmpty().ifBlank { conversationId },
            conversationId = conversationId,
            recipientId = recipientId.ifBlank { signedInUid },
            senderId = senderId,
            senderName = senderName,
            senderAvatarUrl = data["senderAvatarUrl"].orEmpty(),
            conversationTitle = data["conversationTitle"].orEmpty(),
            isGroup = data["isGroup"] == "true",
            eventId = data["eventId"].orEmpty(),
            dedupKey = dedupKey,
            sentAtMs = data["sentAt"].orEmpty().toLongOrNull() ?: 0L
        )
    }
}
