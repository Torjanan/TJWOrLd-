package com.torjanan.tjchatt.core

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.app.RemoteInput
import com.torjanan.tjchatt.R
import com.torjanan.tjchatt.data.model.Conversation
import com.torjanan.tjchatt.data.repository.ChatAndCallRepository
import com.torjanan.tjchatt.data.repository.PushNotifyClient
import com.torjanan.tjchatt.data.repository.SocialRepository
import com.torjanan.tjchatt.data.repository.TjPush
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Handles WhatsApp-style notification actions without opening the app:
 * inline Reply (RemoteInput), Mark as read, and swipe-dismiss bookkeeping.
 *
 * Auth lock: every action carries the account id the notification was
 * posted for; if the signed-in account no longer matches (logout/account
 * switch), the action is dropped. Reply additionally re-reads the
 * conversation from Firestore and refuses unless the signed-in user is
 * still a participant — the intent extras alone are never trusted, and
 * Firestore rules enforce the same on the write itself.
 */
class TjMessageActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val appContext = context.applicationContext

        if (action == ACTION_SOCIAL_DISMISSED) {
            val tag = intent.getStringExtra(EXTRA_SOCIAL_TAG)?.trim().orEmpty()
            if (tag.isNotBlank()) {
                TjNotificationHelper.onSocialNotificationDismissed(appContext, tag)
            }
            return
        }

        val conversationId = intent.getStringExtra(EXTRA_CONVERSATION_ID)?.trim().orEmpty()
        val recipientId = intent.getStringExtra(EXTRA_RECIPIENT_ID)?.trim().orEmpty()
        if (conversationId.isBlank()) return

        if (action == ACTION_DISMISSED) {
            // Swipe-away: tray state clears, in-app unread badge remains.
            TjNotificationHelper.cancelConversationNotification(appContext, conversationId)
            return
        }

        if (action != ACTION_REPLY && action != ACTION_MARK_READ) return

        // Account isolation: never act for a different signed-in account.
        val signedInUid = Firebase.auth.currentUser?.uid
        if (signedInUid.isNullOrBlank() || recipientId.isBlank() || recipientId != signedInUid) {
            return
        }

        val replyText = if (action == ACTION_REPLY) {
            RemoteInput.getResultsFromIntent(intent)
                ?.getCharSequence(KEY_REPLY_TEXT)
                ?.toString()
                ?.trim()
                ?.take(MAX_REPLY_CHARS)
                .orEmpty()
        } else {
            ""
        }
        if (action == ACTION_REPLY && replyText.isBlank()) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val dbId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                val done = withTimeoutOrNull(ACTION_TIMEOUT_MS) {
                    when (action) {
                        ACTION_REPLY -> sendReply(
                            db = db,
                            uid = signedInUid,
                            conversationId = conversationId,
                            text = replyText
                        )
                        else -> markConversationRead(db, signedInUid, conversationId)
                    }
                } ?: false

                if (done) {
                    TjNotificationHelper.cancelConversationNotification(
                        appContext,
                        conversationId
                    )
                } else if (action == ACTION_REPLY) {
                    // Keep the notification so the user can retry in-app.
                    toast(appContext, "Couldn't send reply. Open TJ CHATT to try again.")
                }
            } catch (_: Throwable) {
                if (action == ACTION_REPLY) {
                    toast(appContext, "Couldn't send reply. Open TJ CHATT to try again.")
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun sendReply(
        db: FirebaseFirestore,
        uid: String,
        conversationId: String,
        text: String
    ): Boolean {
        // Re-verify participation from the server doc, never the intent.
        val conversation = fetchConversation(db, conversationId) ?: return false
        if (uid !in conversation.participantUids) return false

        val senderName = fetchDisplayName(db, uid)
        val repository = ChatAndCallRepository(
            db = db,
            socialRepository = SocialRepository(db)
        )
        val result = repository.sendMessage(
            conversation = conversation,
            senderName = senderName,
            text = text
        )
        if (result.isFailure) return false

        // Same push trigger the in-app composer fires; the Worker verifies
        // the real message doc before sending anything.
        conversation.participantUids
            .filter { it.isNotBlank() && it != uid }
            .forEach { recipient ->
                TjPush.notify(
                    recipient, PushNotifyClient.EVENT_MESSAGE, text.take(140),
                    conversationId = conversationId
                )
            }
        markConversationRead(db, uid, conversationId)
        return true
    }

    private suspend fun fetchConversation(
        db: FirebaseFirestore,
        conversationId: String
    ): Conversation? {
        val snapshot = db.collection("conversations").document(conversationId).get().await()
        if (!snapshot.exists()) return null
        val participants = (snapshot.get("participantUids") as? List<*>)
            ?.filterIsInstance<String>()
            ?.filter { it.isNotBlank() }
            .orEmpty()
        if (participants.isEmpty()) return null
        return Conversation(
            id = conversationId,
            title = snapshot.getString("title").orEmpty(),
            groupChat = snapshot.getBoolean("groupChat") == true,
            participantUids = participants
        )
    }

    private suspend fun fetchDisplayName(db: FirebaseFirestore, uid: String): String {
        val fromProfile = try {
            db.collection("public_profiles").document(uid).get().await()
                .getString("displayName")
                ?.trim()
                .orEmpty()
        } catch (_: Throwable) {
            ""
        }
        return fromProfile.ifBlank {
            Firebase.auth.currentUser?.displayName?.trim().orEmpty()
        }.ifBlank { "TJ User" }.take(60)
    }

    /**
     * Mark-as-read: seen ticks on recent incoming messages plus clearing
     * this chat's unread in-app notification docs so the badge drops.
     * Best-effort per document, mirroring the in-app mark-read path.
     */
    private suspend fun markConversationRead(
        db: FirebaseFirestore,
        uid: String,
        conversationId: String
    ): Boolean {
        try {
            val messages = db.collection("conversations").document(conversationId)
                .collection("messages")
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(20)
                .get().await()
            for (doc in messages.documents) {
                val senderId = doc.getString("senderId").orEmpty()
                val seenBy = (doc.get("seenBy") as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty()
                if (senderId.isNotBlank() && senderId != uid && uid !in seenBy) {
                    try {
                        doc.reference.update(
                            "seenBy",
                            FieldValue.arrayUnion(uid)
                        ).await()
                    } catch (_: Throwable) {
                    }
                }
            }
        } catch (_: Throwable) {
        }
        try {
            val notifications = db.collection("users").document(uid)
                .collection("notifications")
                .limit(50)
                .get().await()
            for (doc in notifications.documents) {
                val unread = doc.getBoolean("read") != true
                val isThisChat = doc.getString("type") == "message" &&
                    doc.getString("targetId") == conversationId
                if (unread && isThisChat) {
                    try {
                        doc.reference.update("read", true).await()
                    } catch (_: Throwable) {
                    }
                }
            }
        } catch (_: Throwable) {
        }
        // Tray clearing is still correct even if every doc was already read.
        return true
    }

    private fun toast(context: Context, text: String) {
        try {
            Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
        } catch (_: Throwable) {
        }
    }

    companion object {
        const val ACTION_REPLY = "com.torjanan.tjchatt.core.ACTION_MESSAGE_REPLY"
        const val ACTION_MARK_READ = "com.torjanan.tjchatt.core.ACTION_MESSAGE_MARK_READ"
        const val ACTION_DISMISSED = "com.torjanan.tjchatt.core.ACTION_MESSAGE_DISMISSED"
        const val ACTION_SOCIAL_DISMISSED = "com.torjanan.tjchatt.core.ACTION_SOCIAL_DISMISSED"
        const val EXTRA_CONVERSATION_ID = "extra_conversation_id"
        const val EXTRA_RECIPIENT_ID = "extra_recipient_id"
        const val EXTRA_SOCIAL_TAG = "extra_social_tag"
        const val KEY_REPLY_TEXT = "key_reply_text"
        private const val MAX_REPLY_CHARS = 2000
        private const val ACTION_TIMEOUT_MS = 15_000L
    }
}
