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

/**
 * Handles Firebase Cloud Messaging token refreshes and incoming remote pushes
 * (calls, messages, friend requests, request acceptances) even when app UI is closed.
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
        val recipientId = data["recipientId"].orEmpty()
        val signedInUid = Firebase.auth.currentUser?.uid
        // Enforce strict account isolation: never display a push meant for a different Gmail account
        if (recipientId.isNotBlank() && signedInUid != null && recipientId != signedInUid) {
            return
        }

        val type = data["type"].orEmpty().ifBlank { "message" }
        val title = data["title"].orEmpty()
            .ifBlank { message.notification?.title.orEmpty() }
            .ifBlank { "TJ CHATT" }
        val body = data["body"].orEmpty()
            .ifBlank { message.notification?.body.orEmpty() }

        if (type == "call") {
            val callId = data["callId"].orEmpty()
            val callerId = data["senderId"].orEmpty().ifBlank { data["targetId"].orEmpty() }
            val callerName = data["senderName"].orEmpty()
            val isVideo = data["callType"] == "video"
            TjNotificationHelper.showCallNotification(
                context = applicationContext,
                callId = callId,
                title = title,
                body = body,
                callerName = callerName,
                callerId = callerId,
                recipientId = recipientId,
                isVideoCall = isVideo
            )
        } else {
            val conversationId = data["conversationId"].orEmpty()
            val targetId = data["targetId"].orEmpty().ifBlank { conversationId }
            val tag = when (type) {
                "message" -> "msg_${conversationId.ifBlank { targetId }}"
                "friend_request" -> "fr_${targetId.ifBlank { data["senderId"].orEmpty() }}"
                "friend_accepted" -> "fra_${targetId.ifBlank { data["senderId"].orEmpty() }}"
                else -> "notif_${message.messageId ?: targetId}"
            }
            TjNotificationHelper.showAlertNotification(
                context = applicationContext,
                type = type,
                title = title,
                body = body,
                targetId = targetId,
                conversationId = conversationId,
                recipientId = recipientId,
                tag = tag,
                dedupKey = message.messageId?.let { "fcm_$it" }
            )
        }
    }
}
